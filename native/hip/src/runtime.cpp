#undef __noinline__

#include <algorithm>
#include <any>
#include <array>
#include <atomic>
#include <bit>
#include <chrono>
#include <cstddef>
#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <fstream>
#include <functional>
#include <ios>
#include <iterator>
#include <limits>
#include <map>
#include <memory>
#include <mutex>
#include <new>
#include <optional>
#include <ostream>
#include <random>
#include <set>
#include <source_location>
#include <string>
#include <string_view>
#include <thread>
#include <type_traits>
#include <unordered_map>
#include <utility>
#include <vector>

#include <elf.h>
#include <hsa.h>
#include <hsa_ext_amd.h>

#include <aspartame/array.hpp>
#include <aspartame/string.hpp>
#include <aspartame/string_view.hpp>
#include <aspartame/unordered_map.hpp>
#include <aspartame/vector.hpp>
#include <aspartame/view.hpp>
#include <hip/hip_ext.h>
#include <hip/hip_runtime_api.h>
#include <hip/hip_version.h>

#include "gemstone/amd_device.hpp"
#include "gemstone/devices.hpp"
#include "gemstone/environment.hpp"
#include "gemstone/hsa/access.hpp"
#include "gemstone/hsa/aql_execution.hpp"
#include "gemstone/hsa/device_heap.hpp"
#include "gemstone/hsa/device_memory.hpp"
#include "gemstone/hsa/device_model.hpp"
#include "gemstone/hsa/executable_metadata.hpp"
#include "gemstone/hsa/fault.hpp"
#include "gemstone/hsa/global.hpp"
#include "gemstone/hsa/hostcall.hpp"
#include "gemstone/hsa/images.hpp"
#include "gemstone/hsa/memory_copy.hpp"
#include "gemstone/hsa/target.hpp"
#include "gemstone_device_presets.hpp"
#include "gemstone_execution_rpc.hpp"
#include "gemstone_hip_api.h"
#include <gemstone/bytes.hpp>
#include <gemstone/command_queue.hpp>
#include <gemstone/elf.hpp>
#include <gemstone/export.h>
#include <gemstone/graph.hpp>
#include <gemstone/memory.hpp>
#include <gemstone/platform.hpp>
#include <gemstone/shared_handle.hpp>
#include <gemstone/trace.hpp>
#include <gemstone/virtual_memory.hpp>
#include <gemstone/zstd.hpp>

#include <amdgpu_generic_families.hpp>
#include <bundle_families.hpp>
#include <environment_keys.hpp>

namespace {

using namespace aspartame;
using gemstone::readNative;

std::atomic<bool> executionShuttingDown{false};
std::array<std::atomic<bool>, gemstone::MaximumDeviceCount> activeDevices{};

int streamDevice(hipStream_t stream);

void markDeviceActive(int device) { activeDevices[static_cast<size_t>(device)] = true; }

gemstone::CommandQueue &commands() {
  static struct Owner {
    gemstone::CommandQueue queue{hipErrorUnknown};
    ~Owner() { executionShuttingDown.store(true); }
  } owner;
  return owner.queue;
}

// A device fault leaves the device unusable for the life of the process, as on an RX 6550M.
std::atomic<hipError_t> stickyError{hipSuccess};

hipError_t stickyStatus(hipError_t status) {
  const auto latched = stickyError.load();
  return latched != hipSuccess ? latched : status;
}

hipError_t latchStatus(hipError_t status) {
  if (status == hipErrorLaunchFailure || status == hipErrorIllegalAddress) {
    auto expected = hipSuccess;
    stickyError.compare_exchange_strong(expected, status);
  }
  return status;
}

hipError_t waitCommands() { return stickyStatus(static_cast<hipError_t>(commands().waitAll())); }

gemstone::graph::Captures<hipStream_t, hipEvent_t> captures;

hipError_t graphResult(gemstone::graph::Outcome outcome) {
  switch (outcome) {
    case gemstone::graph::Outcome::Ok: return hipSuccess;
    case gemstone::graph::Outcome::InvalidValue: return hipErrorInvalidValue;
    case gemstone::graph::Outcome::InvalidHandle: return hipErrorInvalidHandle;
    case gemstone::graph::Outcome::Unsupported: return hipErrorStreamCaptureUnsupported;
    case gemstone::graph::Outcome::Isolation: return hipErrorStreamCaptureIsolation;
    case gemstone::graph::Outcome::Unmatched: return hipErrorStreamCaptureUnmatched;
    case gemstone::graph::Outcome::TopologyChanged: return hipErrorGraphExecUpdateFailure;
    case gemstone::graph::Outcome::Invalidated: return hipErrorStreamCaptureInvalidated;
  }
  return hipErrorUnknown;
}

struct IpcEventState {
  static constexpr uint32_t Magic = 0x47534556;
  std::atomic<uint32_t> magic;
  uint32_t owner;
  std::atomic<uint64_t> recorded;
  std::atomic<uint64_t> completed;
};
static_assert(std::atomic<uint64_t>::is_always_lock_free);

struct IpcEvent {
  std::string name;
  std::shared_ptr<IpcEventState> state;
};

class IpcEvents {
  std::mutex mutex;
  std::unordered_map<hipEvent_t, IpcEvent> events;

public:
  std::optional<IpcEvent> find(hipEvent_t event) {
    std::scoped_lock const guard(mutex);
    const auto found = events.find(event);
    return found == events.end() ? std::nullopt : std::optional(found->second);
  }
  void add(hipEvent_t event, IpcEvent shared) {
    std::scoped_lock const guard(mutex);
    events.insert_or_assign(event, std::move(shared));
  }
  void erase(hipEvent_t event) {
    std::scoped_lock const guard(mutex);
    events.erase(event);
  }
};

IpcEvents &ipcEvents() {
  static IpcEvents value;
  return value;
}

constexpr std::string_view IpcEventPrefix = "gs-hipev-";

std::shared_ptr<IpcEventState> mapIpcEvent(gemstone::platform::SharedMemory memory, const std::string &owned) {
  const auto size = gemstone::platform::allocationGranularity();
  const auto address = gemstone::platform::reserveAny(size);
  const bool mapped = address && gemstone::platform::mapSharedMemory(memory, address, size, 0, gemstone::platform::Protection::ReadWrite);
  gemstone::platform::closeSharedMemory(memory);
  const auto release = [address, size, owned] {
    if (address) gemstone::platform::unmapRange(address, size);
    if (!owned.empty()) gemstone::platform::removeNamedSharedMemory(owned);
  };
  if (!mapped) {
    release();
    return {};
  }
  return {reinterpret_cast<IpcEventState *>(address), [release](IpcEventState *) { release(); }};
}

bool shareEvent(hipEvent_t event) {
  static std::atomic<unsigned> counter{0};
  for (int attempt = 0; attempt < 16; ++attempt) {
    std::array<char, 32> name{};
    std::snprintf(name.data(), name.size(), "%.*s%x-%x", static_cast<int>(IpcEventPrefix.size()), IpcEventPrefix.data(),
                  gemstone::platform::processId(), counter++);
    const auto memory = gemstone::platform::createNamedSharedMemory(name.data(), gemstone::platform::allocationGranularity());
    if (memory == gemstone::platform::InvalidSharedMemory) continue;
    const auto shared = mapIpcEvent(memory, name.data());
    if (!shared) return false;
    shared->owner = gemstone::platform::processId();
    shared->magic = IpcEventState::Magic;
    ipcEvents().add(event, {.name = name.data(), .state = shared});
    return true;
  }
  return false;
}

template <class Poll> void pollUntil(const Poll &poll) {
  for (auto pause = std::chrono::microseconds(1); !executionShuttingDown.load() && !poll();
       pause = std::min(pause * 2, std::chrono::microseconds(1000)))
    std::this_thread::sleep_for(pause);
}

void awaitCompletion(const IpcEventState &shared, uint64_t sequence) {
  pollUntil([&] { return shared.completed.load() >= sequence; });
}

bool recordStreamEvent(hipEvent_t event, hipStream_t stream) {
  markDeviceActive(streamDevice(stream));
  const auto shared = ipcEvents().find(event);
  if (!shared) return commands().recordEvent(event, stream);
  const auto sequence = shared->state->recorded.fetch_add(1) + 1;
  return commands().recordEvent(event, stream, [state = shared->state, sequence] {
    auto completed = state->completed.load();
    while (completed < sequence && !state->completed.compare_exchange_weak(completed, sequence)) {
    }
    return 0;
  });
}

void recordStartEvent(hipEvent_t event, hipStream_t stream) {
  gemstone::graph::Work none = [] { return int32_t{0}; };
  if (!captures.record(stream, gemstone::graph::Kind::EventRecord, none, event)) recordStreamEvent(event, stream);
}

struct KernelNodeParameters {
  std::string name;
  hipEvent_t stop = nullptr;
};

struct MemcpyNodeParameters {
  const void *destination = nullptr;
  const void *source = nullptr;
  std::optional<size_t> bytes;
};

struct MemsetNodeParameters {
  unsigned value = 0;
  size_t bytes = 0;
};

hipError_t enqueueCommand(hipStream_t stream, std::function<int32_t()> work, gemstone::graph::Kind kind = gemstone::graph::Kind::Work,
                          std::any parameters = {}) {
  if (const auto latched = stickyStatus(hipSuccess); latched != hipSuccess) return latched;
  if (gemstone::graph::divert(work) || captures.record(stream, kind, work, std::move(parameters))) return hipSuccess;
  try {
    markDeviceActive(streamDevice(stream));
    commands().submit(stream, std::move(work));
    return hipSuccess;
  } catch (...) {
    return hipErrorOutOfMemory;
  }
}

constexpr int RuntimeVersion = (HIP_VERSION_MAJOR * 10000000) + (HIP_VERSION_MINOR * 100000) + HIP_VERSION_PATCH;
constexpr uint32_t MaxBlockThreads = 1024;
constexpr size_t MultigridRecordBytes = 48;
constexpr uint32_t MaxGridDimension = std::numeric_limits<int32_t>::max();
constexpr uint32_t MaxGridDimensionYZ = std::numeric_limits<uint16_t>::max() + 1U;
constexpr int MaxTexture2DGatherDimension = 32768;
constexpr size_t DeviceSharedMemoryPerBlock = gemstone::hsa::GroupMemoryBytes;

bool traceHip(std::string_view category) { return gemstone::traceEnabled("hip", category); }

constexpr uint16_t dispatchDimensions(dim3 grid, dim3 block) {
  if (grid.z > 1 || block.z > 1) return 3;
  if (grid.y > 1 || block.y > 1) return 2;
  return 1;
}

// hip_runtime_api.h spells these sentinels as C-style casts
constexpr uintptr_t LaunchParamBufferPointer = 0x01;
constexpr uintptr_t LaunchParamBufferSize = 0x02;
constexpr uintptr_t LaunchParamEnd = 0x03;
constexpr uintptr_t StreamLegacy = 1;
constexpr uintptr_t StreamPerThread = 2;

bool sentinelStream(hipStream_t stream) {
  const auto value = std::bit_cast<uintptr_t>(stream);
  return value == StreamLegacy || value == StreamPerThread;
}

struct LaunchBuffer {
  const void *data = nullptr;
  size_t size = 0;

  bool copyTo(void *destination, size_t capacity, size_t required) const {
    if (required > capacity || size < required || (size != 0 && !data)) return false;
    // HIP consumes the declared kernargs, not unused bytes at the end of a caller's packed buffer.
    // Tensile can append a four-byte trailer to an otherwise complete argument record.
    if (required != 0) std::memcpy(destination, data, required);
    return true;
  }
};

bool parseLaunchBuffer(void **extra, LaunchBuffer &buffer) {
  buffer = {};
  if (!extra) return true;
  bool foundPointer = false;
  bool foundSize = false;
  size_t index = 0;
  while (index < 16) {
    const auto tag = std::bit_cast<uintptr_t>(extra[index++]);
    if (tag == LaunchParamEnd) return foundPointer && foundSize;
    if (index >= 16 || extra[index] == nullptr) return false;
    if (tag == LaunchParamBufferPointer) {
      if (foundPointer) return false;
      buffer.data = extra[index++];
      foundPointer = true;
    } else if (tag == LaunchParamBufferSize) {
      if (foundSize) return false;
      buffer.size = *static_cast<const size_t *>(extra[index++]);
      foundSize = true;
    } else {
      return false;
    }
  }
  return false;
}

// Blocks of `threads` work-items with `shared` dynamic LDS bytes each that one multiprocessor holds at once: the wave slots
// of its SIMDs and its LDS bound them, as in ROCclr.
int residentBlocks(uint64_t threads, size_t shared) {
  if (threads == 0 || threads > MaxBlockThreads || shared > DeviceSharedMemoryPerBlock) return 0;
  const auto model = gemstone::hsa::deviceModel();
  const uint64_t wavesPerBlock = (threads + model.waveSize - 1) / model.waveSize;
  uint64_t blocks = static_cast<uint64_t>(model.computeUnitsPerProcessor * model.wavesPerComputeUnit()) / wavesPerBlock;
  if (shared != 0) blocks = std::min<uint64_t>(blocks, model.groupMemoryPerProcessor() / shared);
  return static_cast<int>(blocks);
}

bool oversizedBlock(dim3 block) {
  return block.x > MaxBlockThreads || block.y > MaxBlockThreads || block.z > MaxBlockThreads
         || static_cast<uint64_t>(block.x) * block.y * block.z > MaxBlockThreads;
}

bool validBlock(dim3 block) { return block.x != 0 && block.y != 0 && block.z != 0 && !oversizedBlock(block); }

constexpr char BundleMagic[] = "__CLANG_OFFLOAD_BUNDLE__";
constexpr size_t BundleMagicSize = sizeof(BundleMagic) - 1U;
constexpr char CompressedBundleMagic[] = "CCOB";
constexpr size_t CompressedBundleMagicSize = sizeof(CompressedBundleMagic) - 1U;
constexpr size_t CompressedBundleHeaderV3Size = 32;
constexpr uint64_t MaximumBundleCount = 64;

struct Kernel {
  std::string name;
  uint64_t object = 0;
  gemstone::hsa::KernelLayout layout;
  std::atomic<bool> built{false};
  size_t dynamicSharedBytes = 0;
};

uint32_t kernelBlockLimit(const Kernel &kernel) {
  return std::min<uint32_t>(kernel.layout.maxThreadsPerWorkGroup.value_or(MaxBlockThreads), MaxBlockThreads);
}

struct Module;

struct Variable {
  void *host = nullptr;
  std::string deviceName;
  size_t size = 0;
  std::shared_ptr<Module> module;
};

struct ModuleInstance {
  hsa_code_object_reader_t reader{};
  hsa_executable_t executable{};
  bool loaded = false;
  std::unordered_map<std::string, std::shared_ptr<Kernel>> kernels;

  void reset() {
    if (executable.handle != 0) hsa_executable_destroy(executable);
    if (reader.handle != 0) hsa_code_object_reader_destroy(reader);
    executable = {};
    reader = {};
    kernels.clear();
    loaded = false;
  }
};

struct ManagedVariable {
  std::string name;
  void *host = nullptr;
  void *base = nullptr;
};

struct Module {
  std::mutex lock;
  // The address of this member is the opaque value passed back to the HIP
  // compiler's registration callbacks.
  void *token = nullptr;
  const void *fatbin = nullptr;
  const void *image = nullptr;
  size_t imageSize = 0;
  std::array<ModuleInstance, gemstone::MaximumDeviceCount> instances;
  bool loaded = false;
  std::string error;
  hipError_t refusal = hipErrorInvalidImage;
  std::vector<uint8_t> decompressedImage;
  std::vector<uint8_t> fileImage;
  std::vector<gemstone::hsa::ExecutableKernelMetadata> metadata;
  std::vector<const void *> variables;
  std::vector<ManagedVariable> managedVariables;

  void reset() {
    for (auto &instance : instances)
      instance.reset();
    metadata.clear();
    loaded = false;
  }
  ~Module() { reset(); }
};

struct FunctionBinding {
  std::shared_ptr<Module> module;
  std::string name;
  std::array<std::shared_ptr<Kernel>, gemstone::MaximumDeviceCount> kernels;
};

struct ModuleHandle {
  std::shared_ptr<Module> module;
};

struct FunctionHandle {
  std::shared_ptr<Module> module;
  std::shared_ptr<Kernel> kernel;
};

struct Gpu {
  hsa_agent_t agent{};
  hsa_region_t deviceRegion{};
};

struct DeviceAllocation {
  size_t size = 0;
  int device = 0;
  hipMemPool_t pool = nullptr;
  std::weak_ptr<void> graphOwner;
  uint64_t graphSerial = 0;
  bool usedReturned = false;
};

struct MemoryPool {
  int device = 0;
  uint64_t releaseThreshold = 0;
  uint64_t reserved = 0;
  uint64_t used = 0;
  uint64_t reservedHigh = 0;
  uint64_t usedHigh = 0;
  bool eventDependencies = true;
  bool opportunistic = true;
  bool internalDependencies = true;
  std::map<int, hipMemAccessFlags> access;
  hipMemAllocationHandleType handleTypes = hipMemHandleTypeNone;
  uint64_t identity = 0;
  unsigned imports = 0;
};

constexpr size_t PoolExportKeyBytes = sizeof(hsa_amd_ipc_memory_t::handle);
using PoolExportKey = std::array<uint8_t, PoolExportKeyBytes>;

struct IpcMemHandle {
  hsa_amd_ipc_memory_t memory{};
  uint64_t size = 0;
  uint64_t offset = 0;
  uint64_t process = 0;
};
static_assert(sizeof(IpcMemHandle) <= sizeof(hipIpcMemHandle_t));

struct ImportedBlock {
  hipMemPool_t pool = nullptr;
  PoolExportKey key{};
  unsigned references = 0;
};

struct State {
  std::mutex lock;
  bool initialised = false;
  std::array<MemoryPool, gemstone::MaximumDeviceCount> defaultPools;
  std::array<hipMemPool_t, gemstone::MaximumDeviceCount> currentPools{};
  std::unordered_map<hipMemPool_t, std::unique_ptr<MemoryPool>> pools;
  bool atexitRegistered = false;
  std::vector<Gpu> gpus;
  hsa_region_t kernargRegion{};
  gemstone::PeerAccess peers;
  std::unordered_map<hipStream_t, int> streamDevices;
  std::unordered_map<hipStream_t, int> streamPriorities;
  std::unordered_map<hipStream_t, unsigned int> streamFlags;
  std::unordered_map<hipStream_t, hipLaunchAttributeValue> streamAttributes;
  std::unordered_map<hipStream_t, std::vector<uint32_t>> streamCuMasks;
  hipLaunchAttributeValue defaultStreamAttributes{};
  std::unordered_map<void **, std::shared_ptr<Module>> modules;
  std::vector<std::weak_ptr<Module>> driverModules;
  std::unordered_map<const void *, FunctionBinding> kernels;
  std::unordered_map<const void *, Variable> variables;
  gemstone::MemoryRegistrations hostRegistrations;
  std::unordered_map<void *, size_t> managedAllocations;
  std::unordered_map<void *, DeviceAllocation> deviceAllocations;
  std::unordered_map<void *, ImportedBlock> importedBlocks;
  // MGSyncInfo records of completed cooperative launches, for the next to reuse
  std::array<std::vector<void *>, gemstone::MaximumDeviceCount> syncRecords;
  uint64_t resets = 0;
};

struct LaunchConfiguration {
  dim3 grid{1, 1, 1};
  dim3 block{1, 1, 1};
  size_t shared = 0;
  hipStream_t stream = nullptr;
};

bool traceModules();

State &state() {
  static State *value = new State();
  return *value;
}

bool validStream(hipStream_t stream) { return commands().hasStream(stream); }

thread_local hipError_t lastError = hipSuccess;
thread_local int currentDevice = 0;
thread_local hipStreamCaptureMode threadCaptureMode = hipStreamCaptureModeGlobal;
thread_local LaunchConfiguration launchConfiguration;

// Queued work reports through its completion; the synchronising caller records that status as its own error.
hipError_t remember(hipError_t error, std::source_location where = std::source_location::current()) {
  static const bool traced = traceHip("errors");
  error = stickyStatus(error);
  if (traced && error != hipSuccess)
    std::fprintf(stderr, "Gemstone HIP %s returned error %d\n", where.function_name(), static_cast<int>(error));
  if (!commands().onWorker()) lastError = error;
  return error;
}

hipError_t mapHsa(hsa_status_t status) {
  if (status == HSA_STATUS_SUCCESS) return hipSuccess;
  switch (status) {
    case HSA_STATUS_ERROR_NOT_INITIALIZED: return hipErrorNotInitialized;
    case HSA_STATUS_ERROR_INVALID_ARGUMENT: return hipErrorInvalidValue;
    case HSA_STATUS_ERROR_INVALID_AGENT: return hipErrorInvalidDevice;
    case HSA_STATUS_ERROR_INVALID_ALLOCATION: return hipErrorInvalidDevicePointer;
    case HSA_STATUS_ERROR_OUT_OF_RESOURCES: return hipErrorOutOfMemory;
    case HSA_STATUS_ERROR_INVALID_CODE_OBJECT:
    case HSA_STATUS_ERROR_INVALID_CODE_OBJECT_READER: return hipErrorInvalidImage;
    default: return hipErrorUnknown;
  }
}

hipError_t mapPointer(hsa_status_t status) { return status == HSA_STATUS_ERROR_INVALID_ALLOCATION ? hipErrorInvalidValue : mapHsa(status); }

// The error a launch reports when the service cannot build its kernel.
hipError_t buildError(gemstone::execution::FailureKind kind) {
  using gemstone::execution::FailureKind;
  switch (kind) {
    case FailureKind::InvalidProgram: return hipErrorInvalidImage;
    case FailureKind::Unsupported: return hipErrorNotSupported;
    case FailureKind::InvalidRequest: return hipErrorInvalidValue;
    case FailureKind::NotFound: return hipErrorNotFound;
    case FailureKind::InvalidConfiguration: return hipErrorInvalidConfiguration;
    case FailureKind::OutOfResources: return hipErrorLaunchOutOfResources;
    default: return hipErrorLaunchFailure;
  }
}

hsa_status_t collectGpus(hsa_agent_t agent, void *opaque) {
  hsa_device_type_t type{};
  if (hsa_agent_get_info(agent, HSA_AGENT_INFO_DEVICE, &type) != HSA_STATUS_SUCCESS) return HSA_STATUS_ERROR;
  if (type == HSA_DEVICE_TYPE_GPU) static_cast<std::vector<Gpu> *>(opaque)->push_back(Gpu{.agent = agent});
  return HSA_STATUS_SUCCESS;
}

template <hsa_device_type_t Type> hsa_status_t findAgent(hsa_agent_t agent, void *opaque) {
  hsa_device_type_t type{};
  if (hsa_agent_get_info(agent, HSA_AGENT_INFO_DEVICE, &type) != HSA_STATUS_SUCCESS) return HSA_STATUS_ERROR;
  if (type == Type) {
    *static_cast<hsa_agent_t *>(opaque) = agent;
    return HSA_STATUS_INFO_BREAK;
  }
  return HSA_STATUS_SUCCESS;
}

template <hsa_region_global_flag_t Flag> hsa_status_t findRegion(hsa_region_t region, void *opaque) {
  hsa_region_segment_t segment{};
  auto status = hsa_region_get_info(region, HSA_REGION_INFO_SEGMENT, &segment);
  if (status != HSA_STATUS_SUCCESS) return status;
  if (segment != HSA_REGION_SEGMENT_GLOBAL) return HSA_STATUS_SUCCESS;
  uint32_t flags = 0;
  status = hsa_region_get_info(region, HSA_REGION_INFO_GLOBAL_FLAGS, &flags);
  if (status != HSA_STATUS_SUCCESS) return status;
  if ((flags & Flag) == 0) return HSA_STATUS_SUCCESS;
  *static_cast<hsa_region_t *>(opaque) = region;
  return HSA_STATUS_INFO_BREAK;
}

// property queries answer without initialising, so they check the environment hsa_init would
bool environmentAccepted() { return gemstone::environment::accepted(gemstone::hsa::invalidEnvironment()); }

void onDispatchError(hsa_status_t status, hsa_queue_t *queue, void *fault);

void reportKernelFault() { std::fprintf(stderr, "Gemstone HIP kernel fault: %s\n", gemstone::hsa::faultDetail()); }

hsa_status_t onSystemEvent(const hsa_amd_event_t *event, void *) {
  if (event->event_type != HSA_AMD_GPU_MEMORY_FAULT_EVENT) return HSA_STATUS_ERROR;
  reportKernelFault();
  (void)latchStatus(hipErrorIllegalAddress);
  if (auto *raised = static_cast<std::atomic<hipError_t> *>(gemstone::hsa::faultData(onDispatchError)))
    raised->store(hipErrorIllegalAddress);
  return HSA_STATUS_SUCCESS;
}

bool ensureInitialised() {
  (void)commands();
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  if (runtime.initialised) return true;
  const hsa_status_t init = hsa_init();
  const hsa_status_t agents = init == HSA_STATUS_SUCCESS ? hsa_iterate_agents(collectGpus, &runtime.gpus) : HSA_STATUS_ERROR;
  const hsa_status_t kernargs =
      agents == HSA_STATUS_SUCCESS && !runtime.gpus.empty()
          ? hsa_agent_iterate_regions(runtime.gpus.front().agent, findRegion<HSA_REGION_GLOBAL_FLAG_KERNARG>, &runtime.kernargRegion)
          : HSA_STATUS_ERROR;
  bool devices = kernargs == HSA_STATUS_INFO_BREAK && runtime.kernargRegion.handle != 0;
  for (auto &gpu : runtime.gpus)
    devices = devices
              && hsa_agent_iterate_regions(gpu.agent, findRegion<HSA_REGION_GLOBAL_FLAG_COARSE_GRAINED>, &gpu.deviceRegion)
                     == HSA_STATUS_INFO_BREAK
              && gpu.deviceRegion.handle != 0;
  if (init != HSA_STATUS_SUCCESS || !devices) {
    hsa_shut_down();
    runtime.gpus.clear();
    runtime.kernargRegion = {};
    return false;
  }
  (void)hsa_amd_register_system_event_handler(onSystemEvent, nullptr);
  runtime.initialised = true;
  if (!runtime.atexitRegistered) {
    // Runtime cleanup also drains commands when no compiler fatbinary was registered.
    runtime.atexitRegistered = true;
    std::atexit([] {
      (void)waitCommands();
      auto &value = state();
      std::scoped_lock const exitGuard(value.lock);
      if (value.initialised) {
        hsa_shut_down();
        value.initialised = false;
      }
    });
  }
  return true;
}

bool validDevice(int device) { return device >= 0 && static_cast<uint32_t>(device) < gemstone::deviceCount(); }

namespace {

hipMemPool_t defaultMemoryPool(State &runtime, int device) {
  auto &pool = runtime.defaultPools[static_cast<size_t>(device)];
  pool.device = device;
  return reinterpret_cast<hipMemPool_t>(&pool);
}

MemoryPool *memoryPool(State &runtime, hipMemPool_t handle) {
  for (int device = 0; validDevice(device); ++device)
    if (handle == defaultMemoryPool(runtime, device)) return &runtime.defaultPools[static_cast<size_t>(device)];
  const auto found = runtime.pools.find(handle);
  return found == runtime.pools.end() ? nullptr : found->second.get();
}

hipMemPool_t currentMemoryPool(State &runtime, int device) {
  return runtime.currentPools[static_cast<size_t>(device)] ? runtime.currentPools[static_cast<size_t>(device)]
                                                           : defaultMemoryPool(runtime, device);
}

void accountPoolAllocation(MemoryPool &pool, size_t size) {
  pool.used += size;
  pool.reserved += size;
  pool.usedHigh = std::max(pool.usedHigh, pool.used);
  pool.reservedHigh = std::max(pool.reservedHigh, pool.reserved);
}

void accountPoolRelease(MemoryPool &pool, size_t size) { pool.used -= std::min<uint64_t>(pool.used, size); }

void clearPoolUsage(MemoryPool &pool) { pool.reserved = pool.used = pool.reservedHigh = pool.usedHigh = 0; }

} // namespace

int streamDevice(hipStream_t stream) {
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  const auto found = runtime.streamDevices.find(stream);
  return found == runtime.streamDevices.end() ? currentDevice : found->second;
}

hsa_agent_t gpuAgent(int device) { return state().gpus[static_cast<size_t>(device)].agent; }
hsa_region_t gpuRegion(int device) { return state().gpus[static_cast<size_t>(device)].deviceRegion; }

int deviceOfAgent(hsa_agent_t agent) {
  const auto &gpus = state().gpus;
  const auto found = std::find_if(gpus.begin(), gpus.end(), [&](const Gpu &gpu) { return gpu.agent.handle == agent.handle; });
  return found == gpus.end() ? 0 : static_cast<int>(found - gpus.begin());
}

hipError_t allocateHost(void **pointer, size_t size, unsigned flags = 0) {
  if (!pointer) return remember(hipErrorInvalidValue);
  if (size == 0) {
    *pointer = nullptr;
    return remember(hipSuccess);
  }
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  void *memory = std::calloc(1, size);
  if (!memory) return remember(hipErrorOutOfMemory);
  const hsa_status_t status = hsa_memory_register(memory, size);
  if (status != HSA_STATUS_SUCCESS) {
    std::free(memory);
    return remember(mapHsa(status));
  }
  markDeviceActive(currentDevice);
  {
    std::scoped_lock const guard(state().lock);
    state().hostRegistrations.add({.base = reinterpret_cast<uintptr_t>(memory), .size = size}, gemstone::MemoryOwnership::Owned, flags);
  }
  *pointer = memory;
  return remember(hipSuccess);
}

hipError_t deregisterHost(void *pointer, gemstone::MemoryOwnership ownership, hipError_t missing) {
  std::scoped_lock const guard(state().lock);
  const auto *const found = state().hostRegistrations.exact(reinterpret_cast<uintptr_t>(pointer));
  if (!found || found->ownership != ownership) return remember(missing);
  const hsa_status_t status = hsa_memory_deregister(pointer, found->range.size);
  if (status == HSA_STATUS_SUCCESS) state().hostRegistrations.remove(reinterpret_cast<uintptr_t>(pointer), ownership);
  return remember(mapHsa(status));
}

hipError_t releaseHost(void *pointer) {
  if (const auto pending = waitCommands(); pending != hipSuccess) return remember(pending);
  if (!pointer) return remember(hipSuccess);
  if (const auto status = deregisterHost(pointer, gemstone::MemoryOwnership::Owned, hipErrorInvalidValue); status != hipSuccess)
    return status;
  std::free(pointer);
  return remember(hipSuccess);
}

bool readNativeU64(const uint8_t *bytes, size_t size, size_t &cursor, uint64_t &value) {
  if (cursor > size || size - cursor < sizeof(value)) return false;
  value = readNative<uint64_t>(bytes, cursor);
  cursor += sizeof(value);
  return true;
}

bool decompressBundle(const uint8_t *compressed, std::vector<uint8_t> &decompressed) {
  if (!compressed || std::memcmp(compressed, CompressedBundleMagic, CompressedBundleMagicSize) != 0) return false;
  const auto version = readNative<uint16_t>(compressed, 4);
  const auto format = readNative<uint16_t>(compressed, 6);
  if (version != 3 || format != 1) return false;
  const auto fileSize = readNative<uint64_t>(compressed, 8);
  const auto uncompressedSize = readNative<uint64_t>(compressed, 16);
  if (fileSize < CompressedBundleHeaderV3Size || uncompressedSize == 0 || fileSize > std::numeric_limits<size_t>::max()
      || uncompressedSize > std::numeric_limits<size_t>::max())
    return false;
  const auto compressedSize = static_cast<size_t>(fileSize) - CompressedBundleHeaderV3Size;
  const auto outputSize = static_cast<size_t>(uncompressedSize);
  return gemstone::decompressZstd(decompressed, compressed + CompressedBundleHeaderV3Size, compressedSize, outputSize);
}

int bundleTargetRank(const std::string &triple);

// HIP fat binaries may contain several AMDGPU images, and the host ROCr agent
// is not necessarily the agent represented by this provider, so selection
// follows the provider's advertised target rather than bundle order.
bool selectBundle(const void *fatbin, const void **image, size_t *imageSize, std::vector<uint8_t> *decompressed = nullptr) {
  if (!fatbin || !image || !imageSize) return false;
  const auto *bytes = static_cast<const uint8_t *>(fatbin);
  const auto *bundle =
      (std::memcmp(bytes, BundleMagic, BundleMagicSize) == 0 || std::memcmp(bytes, CompressedBundleMagic, CompressedBundleMagicSize) == 0)
          ? bytes
          : static_cast<const uint8_t *>(static_cast<const void *const *>(fatbin)[1]);
  if (!bundle) return false;
  if (std::memcmp(bundle, CompressedBundleMagic, CompressedBundleMagicSize) == 0) {
    if (!decompressed || !decompressBundle(bundle, *decompressed)) return false;
    bundle = decompressed->data();
  }
  if (std::memcmp(bundle, BundleMagic, BundleMagicSize) != 0) return false;
  size_t cursor = BundleMagicSize;
  uint64_t count = 0;
  if (!readNativeU64(bundle, std::numeric_limits<size_t>::max(), cursor, count) || count == 0 || count > MaximumBundleCount) return false;
  struct Entry {
    uint64_t offset;
    uint64_t size;
    std::string triple;
  };
  std::vector<Entry> entries;
  entries.reserve(static_cast<size_t>(count));
  // The bundle is embedded in a process image and does not carry a total
  // length. Descriptor and triple lengths are bounded before advancing so a
  // malformed registration cannot walk arbitrary memory.
  for (uint64_t index = 0; index < count; ++index) {
    uint64_t offset = 0;
    uint64_t size = 0;
    uint64_t tripleSize = 0;
    if (!readNativeU64(bundle, std::numeric_limits<size_t>::max(), cursor, offset)
        || !readNativeU64(bundle, std::numeric_limits<size_t>::max(), cursor, size)
        || !readNativeU64(bundle, std::numeric_limits<size_t>::max(), cursor, tripleSize) || tripleSize == 0 || tripleSize > 4096)
      return false;
    const auto *triple = reinterpret_cast<const char *>(bundle + cursor);
    entries.push_back(Entry{.offset = offset, .size = size, .triple = std::string(triple, static_cast<size_t>(tripleSize))});
    cursor += static_cast<size_t>(tripleSize);
  }
  const Entry *target = nullptr;
  int bestRank = -1;
  for (const auto &entry : entries) {
    if (!(entry.triple ^ contains_slice("amdgcn")) && !(entry.triple ^ contains_slice("amdhsa"))) continue;
    if (entry.offset == 0 || entry.size == 0 || entry.offset > std::numeric_limits<size_t>::max()
        || entry.size > std::numeric_limits<size_t>::max() - static_cast<size_t>(entry.offset))
      return false;
    const int rank = bundleTargetRank(entry.triple);
    if (rank >= 0 && rank >= bestRank) {
      target = &entry;
      bestRank = rank;
    }
  }
  // Never run an image for a different virtual target. A fallback would make
  // a matrix case appear to work while executing another generation's ISA.
  if (!target) return false;
  *image = bundle + static_cast<size_t>(target->offset);
  *imageSize = static_cast<size_t>(target->size);
  return true;
}

bool imageIsElf(const void *image) {
  if (!image) return false;
  const auto *bytes = static_cast<const uint8_t *>(image);
  return bytes[EI_MAG0] == ELFMAG0 && bytes[EI_MAG1] == ELFMAG1 && bytes[EI_MAG2] == ELFMAG2 && bytes[EI_MAG3] == ELFMAG3;
}

// HIP fatbinaries emitted by ROCm use the first target in an ISA family for
// host-side registration (for example gfx1030), even when the virtual agent
// is exposed as a later ASIC variant (gfx1036).  These variants share the
// decoder/execution profile; accept the canonical family image while still
// rejecting a genuinely different generation.
int bundleTargetRank(const std::string &triple) {
  const std::string target = gemstone::hsa::targetArch();
  if (triple ^ contains_slice(target)) return 2;
  const std::string generic(gemstone::amdgpu::genericName(target));
  if (!generic.empty() && (triple ^ contains_slice(generic))) return 1;
  return gemstone::hip::bundleFamilies ^ exists([&](const gemstone::hip::BundleFamily &family) {
           return (target ^ starts_with(family.prefix)) && (triple ^ contains_slice(family.canonical));
         })
             ? 0
             : -1;
}

std::shared_ptr<Module> findModule(void **token) {
  auto &runtime = state();
  const auto found = runtime.modules.find(token);
  return found == runtime.modules.end() ? std::shared_ptr<Module>{} : found->second;
}

bool loadModule(Module &module, int device) {
  auto &instance = module.instances[static_cast<size_t>(device)];
  if (instance.loaded) return true;
  if (!module.image && module.fatbin && !selectBundle(module.fatbin, &module.image, &module.imageSize, &module.decompressedImage)) {
    module.error = std::string("HIP fatbinary has no ") + gemstone::hsa::targetArch() + " bundle";
    return false;
  }
  if (!module.image || module.imageSize == 0) {
    module.error = "HIP fatbinary has no AMDGPU code object";
    return false;
  }
  const hsa_status_t reader = hsa_code_object_reader_create_from_memory(module.image, module.imageSize, &instance.reader);
  const hsa_status_t executable =
      reader == HSA_STATUS_SUCCESS
          ? hsa_executable_create_alt(HSA_PROFILE_BASE, HSA_DEFAULT_FLOAT_ROUNDING_MODE_DEFAULT, nullptr, &instance.executable)
          : HSA_STATUS_ERROR;
  const hsa_status_t load = executable == HSA_STATUS_SUCCESS ? hsa_executable_load_agent_code_object(instance.executable, gpuAgent(device),
                                                                                                     instance.reader, nullptr, nullptr)
                                                             : HSA_STATUS_ERROR;
  const hsa_status_t readerDestroy = instance.reader.handle == 0 ? HSA_STATUS_SUCCESS : hsa_code_object_reader_destroy(instance.reader);
  instance.reader = {};
  const hsa_status_t freeze = load == HSA_STATUS_SUCCESS ? hsa_executable_freeze(instance.executable, nullptr) : HSA_STATUS_ERROR;
  if (reader != HSA_STATUS_SUCCESS || executable != HSA_STATUS_SUCCESS || load != HSA_STATUS_SUCCESS || readerDestroy != HSA_STATUS_SUCCESS
      || freeze != HSA_STATUS_SUCCESS) {
    module.error = "public HSA rejected the HIP code object";
    if (instance.executable.handle != 0) hsa_executable_destroy(instance.executable);
    instance.executable = {};
    return false;
  }
  if (module.metadata.empty() && !gemstone::hsa::copyExecutableKernelMetadata(instance.executable, module.metadata)) {
    module.error = "public HSA returned no AMDGPU kernel metadata";
    hsa_executable_destroy(instance.executable);
    instance.executable = {};
    return false;
  }
  for (const auto &managed : module.managedVariables) {
    void *host = managed.host;
    if (gemstone_hsa_executable_write_global(instance.executable, managed.name.c_str(), &host, sizeof(host), 0) != HSA_STATUS_SUCCESS) {
      module.error = "public HSA rejected a managed variable";
      hsa_executable_destroy(instance.executable);
      instance.executable = {};
      return false;
    }
  }
  instance.loaded = true;
  module.loaded = true;
  return true;
}

std::shared_ptr<Kernel> resolveModuleKernel(Module &module, const std::string &name, int device) {
  std::scoped_lock const guard(module.lock);
  if (!loadModule(module, device)) return {};
  auto &instance = module.instances[static_cast<size_t>(device)];
  if (const auto cached = instance.kernels.find(name); cached != instance.kernels.end()) return cached->second;
  gemstone::hsa::ExecutableKernelMetadata metadata;
  if (!gemstone::hsa::copyExecutableKernelMetadata(instance.executable, name, metadata)) return {};
  hsa_executable_symbol_t symbol{};
  if (hsa_executable_get_symbol_by_name(instance.executable, metadata.symbol.c_str(), &state().gpus[static_cast<size_t>(device)].agent,
                                        &symbol)
      != HSA_STATUS_SUCCESS)
    return {};
  uint64_t object = 0;
  if (hsa_executable_symbol_get_info(symbol, HSA_EXECUTABLE_SYMBOL_INFO_KERNEL_OBJECT, &object) != HSA_STATUS_SUCCESS) return {};
  auto kernel = std::make_shared<Kernel>();
  kernel->name = metadata.name;
  kernel->object = object;
  kernel->layout = metadata.layout;
  instance.kernels.emplace(metadata.name, kernel);
  instance.kernels.emplace(metadata.symbol, kernel);
  if (metadata.symbol.size() > 3 && (metadata.symbol ^ ends_with(".kd")))
    instance.kernels.emplace(metadata.symbol ^ strip_suffix(".kd"), kernel);
  return kernel;
}

bool ensureModuleLoaded(const std::shared_ptr<Module> &module, int device) {
  if (!module || !ensureInitialised()) return false;
  std::scoped_lock const guard(module->lock);
  return loadModule(*module, device);
}

std::shared_ptr<Kernel> resolveKernel(const void *functionAddress, int device) {
  auto &runtime = state();
  FunctionBinding binding;
  {
    std::scoped_lock const guard(runtime.lock);
    const auto found = runtime.kernels.find(functionAddress);
    if (found == runtime.kernels.end()) return {};
    binding = found->second;
  }
  if (const auto &cached = binding.kernels[static_cast<size_t>(device)]) return cached;
  if (!ensureModuleLoaded(binding.module, device)) {
    if (traceModules())
      std::fprintf(stderr, "Gemstone HIP kernel load failed name=%s error=%s\n", binding.name.c_str(), binding.module->error.c_str());
    return {};
  }
  auto kernel = resolveModuleKernel(*binding.module, binding.name, device);
  if (!kernel) return {};
  {
    std::scoped_lock const guard(runtime.lock);
    const auto found = runtime.kernels.find(functionAddress);
    if (found != runtime.kernels.end() && found->second.module == binding.module && found->second.name == binding.name)
      found->second.kernels[static_cast<size_t>(device)] = kernel;
  }
  return kernel;
}

/** A device record for HIP's MGSyncInfo: one a completed cooperative launch released, or a fresh one. */
hsa_status_t acquireSyncRecord(void **record, int device) {
  {
    std::scoped_lock const guard(state().lock);
    auto &released = state().syncRecords[static_cast<size_t>(device)];
    if (!released.empty()) {
      *record = released.back();
      released.pop_back();
      return HSA_STATUS_SUCCESS;
    }
  }
  return hsa_memory_allocate(gpuRegion(device), MultigridRecordBytes, record);
}

void releaseSyncRecord(void *record, int device) {
  std::scoped_lock const guard(state().lock);
  state().syncRecords[static_cast<size_t>(device)].push_back(record);
}

struct LaunchEvents {
  hipEvent_t start = nullptr;
  hipEvent_t stop = nullptr;
};

void onDispatchError(hsa_status_t status, hsa_queue_t *queue, void *fault) {
  auto &raised = *static_cast<std::atomic<hipError_t> *>(fault);
  switch (static_cast<int>(status)) {
    case HSA_STATUS_ERROR_EXCEPTION:
    case HSA_STATUS_ERROR_MEMORY_APERTURE_VIOLATION:
      reportKernelFault();
      raised.store(static_cast<int>(status) == HSA_STATUS_ERROR_EXCEPTION ? hipErrorLaunchFailure : hipErrorIllegalAddress);
      return;
    case HSA_STATUS_ERROR_MEMORY_FAULT:
    case HSA_STATUS_ERROR_ILLEGAL_INSTRUCTION: return;
    default: break;
  }
  const char *enabled = std::getenv("HSA_ENABLE_QUEUE_FAULT_MESSAGE");
  if (!enabled || std::strcmp(enabled, "0") != 0) {
    const char *message = "UNKNOWN ERROR";
    (void)hsa_status_string(status, &message);
    std::fprintf(stderr, "Queue at %p inactivated due to async error:\n\t%s\n", static_cast<void *>(queue), message);
    std::fflush(stderr);
  }
  std::abort();
}

hipError_t dispatchKernel(const std::shared_ptr<Kernel> &kernel, dim3 grid, dim3 block, void **args, size_t shared, hipStream_t stream,
                          const LaunchBuffer &launchBuffer = {}, const dim3 *globalWorkItems = nullptr, bool cooperative = false,
                          LaunchEvents events = {}) {
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  if (!validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  if (!kernel || (!args && !launchBuffer.data && kernel->layout.explicitArgumentCount != 0)) {
    if (traceModules())
      std::fprintf(stderr, "Gemstone HIP dispatch rejected kernel=%p args=%p\n", static_cast<const void *>(kernel.get()),
                   static_cast<void *>(args));
    return remember(hipErrorInvalidDeviceFunction);
  }
  if (traceModules())
    std::fprintf(stderr, "Gemstone HIP dispatch kernel=%p object=%llu explicit=%u kernarg=%u shared=%zu\n",
                 static_cast<const void *>(kernel.get()), static_cast<unsigned long long>(kernel->object),
                 kernel->layout.explicitArgumentCount, kernel->layout.kernargSize, shared);
  if (grid.x == 0 || grid.y == 0 || grid.z == 0 || grid.x > MaxGridDimension || grid.y > MaxGridDimension || grid.z > MaxGridDimension
      || !validBlock(block)
      || (!globalWorkItems
          && (grid.x > std::numeric_limits<uint32_t>::max() / block.x || grid.y > std::numeric_limits<uint32_t>::max() / block.y
              || grid.z > std::numeric_limits<uint32_t>::max() / block.z))
      || shared > std::numeric_limits<uint32_t>::max())
    return remember(hipErrorInvalidConfiguration);
  if (static_cast<uint64_t>(block.x) * block.y * block.z > kernelBlockLimit(*kernel)) return remember(hipErrorLaunchFailure);
  const dim3 global = !globalWorkItems ? dim3(grid.x * block.x, grid.y * block.y, grid.z * block.z) : *globalWorkItems;
  if (global.x < block.x || global.y < block.y || global.z < block.z) return remember(hipErrorInvalidConfiguration);
  // A kernel is built on its first launch, which reports a build failure the way a lazily loaded module does.
  if (!kernel->built.load()) {
    if (const auto failure = gemstone::hsa::buildExecutableKernel(kernel->object)) {
      if (traceModules()) std::fprintf(stderr, "Gemstone HIP kernel build failed: %s\n", failure->detail.c_str());
      return remember(buildError(failure->kind));
    }
    kernel->built.store(true);
  }
  const int launchDevice = streamDevice(stream);
  void *kernarg = nullptr;
  hsa_status_t status = kernel->layout.kernargSize == 0 ? HSA_STATUS_SUCCESS
                                                        : hsa_memory_allocate(state().kernargRegion, kernel->layout.kernargSize, &kernarg);
  if (status != HSA_STATUS_SUCCESS) return remember(mapHsa(status));
  if (kernel->layout.kernargSize != 0) std::memset(kernarg, 0, kernel->layout.kernargSize);
  if (launchBuffer.data) {
    size_t required = 0;
    for (size_t argument = 0; argument < kernel->layout.explicitArgumentCount; ++argument) {
      const auto &field = kernel->layout.fields[argument];
      required = std::max(required, static_cast<size_t>(field.offset) + field.size);
    }
    if (!launchBuffer.copyTo(kernarg, kernel->layout.kernargSize, required)) {
      hsa_memory_free(kernarg);
      return remember(hipErrorInvalidValue);
    }
  } else {
    size_t argument = 0;
    for (const auto &field : kernel->layout.fields) {
      if (argument >= kernel->layout.explicitArgumentCount) break;
      if (field.offset > kernel->layout.kernargSize || field.size > kernel->layout.kernargSize - field.offset) {
        hsa_memory_free(kernarg);
        return remember(hipErrorInvalidValue);
      }
      if (args[argument] != nullptr) std::memcpy(static_cast<uint8_t *>(kernarg) + field.offset, args[argument], field.size);
      ++argument;
    }
  }
  const auto overlapsExplicit = [&](uint32_t offset, uint32_t size) {
    size_t explicitFields = 0;
    for (const auto &field : kernel->layout.fields) {
      if (explicitFields >= kernel->layout.explicitArgumentCount) break;
      ++explicitFields;
      if (field.offset < offset + size && offset < field.offset + field.size) return true;
    }
    return false;
  };
  const auto hasHiddenField = [&](uint32_t offset, uint32_t size) {
    for (size_t index = kernel->layout.explicitArgumentCount; index < kernel->layout.fields.size(); ++index) {
      const auto &field = kernel->layout.fields[index];
      if (field.offset == offset && field.size == size) return true;
    }
    return false;
  };
  const auto writeU16 = [&](uint32_t offset, uint32_t value) {
    if (!overlapsExplicit(offset, sizeof(uint16_t)) && offset + sizeof(uint16_t) <= kernel->layout.kernargSize) {
      const auto narrowed = static_cast<uint16_t>(value);
      std::memcpy(static_cast<uint8_t *>(kernarg) + offset, &narrowed, sizeof(narrowed));
    }
  };
  const auto writeU32 = [&](uint32_t offset, uint32_t value) {
    if (!overlapsExplicit(offset, sizeof(uint32_t)) && offset + sizeof(uint32_t) <= kernel->layout.kernargSize)
      std::memcpy(static_cast<uint8_t *>(kernarg) + offset, &value, sizeof(value));
  };
  void *syncInfo = nullptr;
  // Code object V5 lays out the implicit dispatch arguments immediately
  // after the explicit arguments: block counts, group sizes, remainders,
  // reserved words, global offsets, and finally the grid dimensionality.
  // Older V4 objects use a different all-64-bit implicit layout; their slots
  // are already zeroed above, which is the only offset configuration this
  // virtual device currently exposes.
  if (kernel->layout.explicitArgumentCount < kernel->layout.fields.size()) {
    const auto &firstHidden = kernel->layout.fields[kernel->layout.explicitArgumentCount];
    if (firstHidden.size == sizeof(uint32_t)) {
      const uint32_t hidden = firstHidden.offset;
      // V5 counts complete groups separately from the work-items in a partial final group.
      writeU32(hidden + 0, global.x / block.x);
      writeU32(hidden + 4, global.y / block.y);
      writeU32(hidden + 8, global.z / block.z);
      writeU16(hidden + 12, block.x);
      writeU16(hidden + 14, block.y);
      writeU16(hidden + 16, block.z);
      writeU16(hidden + 18, global.x % block.x);
      writeU16(hidden + 20, global.y % block.y);
      writeU16(hidden + 22, global.z % block.z);
      writeU16(hidden + 64, dispatchDimensions(grid, block));
      // hidden_hostcall_buffer: the device library's printf and assert packets
      const uint32_t hostcall = hidden + 80;
      if (hasHiddenField(hostcall, sizeof(uint64_t)) && !overlapsExplicit(hostcall, sizeof(uint64_t))) {
        const auto buffer = reinterpret_cast<uint64_t>(gemstone::hsa::hostcallBuffer());
        if (buffer == 0) {
          hsa_memory_free(kernarg);
          return remember(hipErrorOutOfMemory);
        }
        std::memcpy(static_cast<uint8_t *>(kernarg) + hostcall, &buffer, sizeof(buffer));
      }
      // hidden_multigrid_sync_arg: grid.sync() on targets without GWS counts workgroup arrivals in HIP's MGSyncInfo
      // {mgs, grid_id, num_grids, prev_sum, all_sum, the grid's two sync words, num_wg}
      const uint32_t multigrid = hidden + 88;
      if (cooperative && !overlapsExplicit(multigrid, sizeof(uint64_t)) && multigrid + sizeof(uint64_t) <= kernel->layout.kernargSize) {
        const uint64_t groups = static_cast<uint64_t>(grid.x) * grid.y * grid.z;
        std::array<uint8_t, MultigridRecordBytes> record{};
        const uint32_t grids = 1;
        const uint32_t workgroups = static_cast<uint32_t>(groups);
        std::memcpy(record.data() + 12, &grids, sizeof(grids));
        std::memcpy(record.data() + 24, &groups, sizeof(groups));
        std::memcpy(record.data() + 40, &workgroups, sizeof(workgroups));
        status = acquireSyncRecord(&syncInfo, launchDevice);
        if (status == HSA_STATUS_SUCCESS) status = hsa_memory_copy(syncInfo, record.data(), record.size());
        if (status != HSA_STATUS_SUCCESS) {
          if (syncInfo) releaseSyncRecord(syncInfo, launchDevice);
          hsa_memory_free(kernarg);
          return remember(mapHsa(status));
        }
        const auto address = reinterpret_cast<uint64_t>(syncInfo);
        std::memcpy(static_cast<uint8_t *>(kernarg) + multigrid, &address, sizeof(address));
      }
    }
  }
  auto owned = std::shared_ptr<void>(kernarg, [](void *memory) {
    if (memory) (void)hsa_memory_free(memory);
  });
  auto ownedSyncInfo = std::shared_ptr<void>(syncInfo, [launchDevice](void *memory) {
    if (memory) releaseSyncRecord(memory, launchDevice);
  });
  if (events.start) recordStartEvent(events.start, stream);
  const bool capturing = captures.capturing(stream);
  const auto queued = enqueueCommand(
      stream,
      [=] mutable -> int32_t {
        hsa_queue_t *dispatchQueue{};
        std::atomic<hipError_t> fault{hipSuccess};
        if (hsa_queue_create(gpuAgent(launchDevice), 64, cooperative ? HSA_QUEUE_TYPE_COOPERATIVE : HSA_QUEUE_TYPE_MULTI, onDispatchError,
                             &fault, UINT32_MAX, UINT32_MAX, &dispatchQueue)
            != HSA_STATUS_SUCCESS)
          return hipErrorOutOfMemory;
        auto queueOwner = std::shared_ptr<hsa_queue_t>(dispatchQueue, [](hsa_queue_t *queue) { (void)hsa_queue_destroy(queue); });
        hsa_signal_t completion{};
        hipError_t const dispatchError = hipErrorLaunchFailure;
        int64_t completionValue = 1;
        hsa_status_t status = hsa_signal_create(1, 0, nullptr, &completion);
        if (status == HSA_STATUS_SUCCESS) {
          const uint64_t index = hsa_queue_add_write_index_relaxed(dispatchQueue, 1);
          auto *packet = &static_cast<hsa_kernel_dispatch_packet_t *>(dispatchQueue->base_address)[index & (dispatchQueue->size - 1U)];
          // Keep the slot unpublished while its body is rebuilt.  Clearing the
          // header with memset after publishing the write index briefly turns the
          // slot into a vendor-specific (type 0) packet, which the doorbell worker
          // is allowed to consume before the final dispatch header is released.
          std::memset(reinterpret_cast<uint8_t *>(packet) + sizeof(packet->header), 0, sizeof(*packet) - sizeof(packet->header));
          packet->setup = dispatchDimensions(grid, block) << HSA_KERNEL_DISPATCH_PACKET_SETUP_DIMENSIONS;
          packet->workgroup_size_x = static_cast<uint16_t>(block.x);
          packet->workgroup_size_y = static_cast<uint16_t>(block.y);
          packet->workgroup_size_z = static_cast<uint16_t>(block.z);
          packet->grid_size_x = global.x;
          packet->grid_size_y = global.y;
          packet->grid_size_z = global.z;
          packet->group_segment_size = static_cast<uint32_t>(shared);
          packet->kernel_object = kernel->object;
          packet->kernarg_address = kernarg;
          packet->completion_signal = completion;
          const uint16_t header = HSA_PACKET_TYPE_KERNEL_DISPATCH << HSA_PACKET_HEADER_TYPE;
          __atomic_store_n(&packet->header, header, __ATOMIC_RELEASE);
          hsa_signal_store_screlease(dispatchQueue->doorbell_signal, static_cast<hsa_signal_value_t>(index));
          while (hsa_signal_load_scacquire(completion) == 1 && fault.load() == hipSuccess)
            std::this_thread::yield();
          completionValue = hsa_signal_load_scacquire(completion);
          // The queue read index advances after the HSA worker mirrors pageable
          // writes back to host memory. Wait for that handoff before returning to a
          // caller that may immediately read or free a captured host pointer.
          if (status == HSA_STATUS_SUCCESS && fault.load() == hipSuccess) {
            const auto deadline = std::chrono::steady_clock::now() + std::chrono::hours(1);
            while (hsa_queue_load_read_index_scacquire(dispatchQueue) <= index) {
              if (std::chrono::steady_clock::now() >= deadline) {
                status = HSA_STATUS_ERROR;
                break;
              }
              std::this_thread::yield();
            }
          }
        }
        const auto raised = fault.load();
        if (raised != hipSuccess) queueOwner.reset();
        owned.reset();
        ownedSyncInfo.reset();
        const hsa_status_t destroyed = hsa_signal_destroy(completion);
        if (raised != hipSuccess) return latchStatus(raised);
        if (status != HSA_STATUS_SUCCESS) {
          if (traceModules()) std::fprintf(stderr, "Gemstone HIP dispatch HSA status=%d\n", static_cast<int>(status));
          return dispatchError;
        }
        if (completionValue == static_cast<int64_t>(gemstone::hsa::PacketFailure::AssertionFailed))
          return latchStatus(hipErrorLaunchFailure);
        return mapHsa(destroyed);
      },
      gemstone::graph::Kind::Kernel, KernelNodeParameters{.name = kernel->name, .stop = events.stop});
  if (events.stop && !capturing && queued == hipSuccess) recordStreamEvent(events.stop, stream);
  return remember(queued);
}

// Every block of a cooperative launch must fit on the device at once.
hipError_t dispatchCooperative(const std::shared_ptr<Kernel> &kernel, dim3 grid, dim3 block, void **args, size_t shared,
                               hipStream_t stream) {
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  if (!kernel) return remember(hipErrorInvalidDeviceFunction);
  const uint64_t blocks = static_cast<uint64_t>(grid.x) * grid.y * grid.z;
  const uint64_t resident = static_cast<uint64_t>(residentBlocks(static_cast<uint64_t>(block.x) * block.y * block.z, shared))
                            * gemstone::hsa::deviceModel().processors();
  if (blocks != 0 && validBlock(block) && blocks > resident) return remember(hipErrorCooperativeLaunchTooLarge);
  return dispatchKernel(kernel, grid, block, args, shared, stream, {}, nullptr, true);
}

hipError_t dispatch(const void *functionAddress, dim3 grid, dim3 block, void **args, size_t shared, hipStream_t stream) {
  const auto kernel = resolveKernel(functionAddress, streamDevice(stream));
  if (traceModules())
    std::fprintf(stderr, "Gemstone HIP direct launch host=%p kernel=%p\n", functionAddress, static_cast<const void *>(kernel.get()));
  return dispatchKernel(kernel, grid, block, args, shared, stream);
}

FunctionHandle *functionHandle(hipFunction_t function) { return reinterpret_cast<FunctionHandle *>(function); }

ModuleHandle *moduleHandle(hipModule_t module) { return reinterpret_cast<ModuleHandle *>(module); }

bool traceModules() {
  static const bool enabled = traceHip("modules");
  return enabled;
}

std::string_view codeObjectTarget(const void *image, size_t size) {
  constexpr std::string_view prefix = "amdgcn-amd-amdhsa--";
  const std::string_view bytes(static_cast<const char *>(image), size);
  const auto start = bytes.find(prefix);
  if (start == std::string_view::npos) return {};
  return bytes.substr(start, bytes.find_first_not_of("abcdefghijklmnopqrstuvwxyz0123456789-", start + prefix.size()) - start);
}

bool selectImage(Module &module, const void *input, size_t maximumSize = SIZE_MAX) {
  if (imageIsElf(input)) {
    const auto size = gemstone::elfImageSize(input, maximumSize);
    if (!size) {
      module.error = "invalid ELF64 AMDGPU code object";
      return false;
    }
    if (const auto target = codeObjectTarget(input, *size); !target.empty() && bundleTargetRank(std::string(target)) < 0) {
      module.error = std::string("HIP code object is not for ") + gemstone::hsa::targetArch();
      module.refusal = hipErrorNoBinaryForGpu;
      return false;
    }
    module.image = input;
    module.imageSize = *size;
    return true;
  }
  if (!selectBundle(input, &module.image, &module.imageSize, &module.decompressedImage)) {
    module.error = std::string("HIP module has no ") + gemstone::hsa::targetArch() + " code object";
    return false;
  }
  module.refusal = hipErrorInvalidKernelFile;
  return true;
}

std::shared_ptr<Module> createModule(const void *input) {
  auto module = std::make_shared<Module>();
  if (selectImage(*module, input)) loadModule(*module, currentDevice);
  return module;
}

hipError_t publishModule(std::shared_ptr<Module> loaded, hipModule_t *module) {
  if (!loaded->loaded) return loaded->refusal;
  auto *handle = new (std::nothrow) ModuleHandle{std::move(loaded)};
  if (!handle) return hipErrorOutOfMemory;
  {
    std::scoped_lock const guard(state().lock);
    state().driverModules.push_back(handle->module);
  }
  *module = reinterpret_cast<hipModule_t>(handle);
  return hipSuccess;
}

uint32_t workgroupCount(uint32_t global, uint32_t local) { return local == 0 ? 0 : (global / local) + (global % local == 0 ? 0 : 1); }

} // namespace

extern "C" hipError_t hipInit(unsigned int flags) {
  if (flags != 0) return remember(hipErrorInvalidValue);
  return remember(ensureInitialised() ? hipSuccess : hipErrorNoDevice);
}

extern "C" hipError_t hipDriverGetVersion(int *version) {
  if (!version) return remember(hipErrorInvalidValue);
  *version = RuntimeVersion;
  return remember(hipSuccess);
}

extern "C" hipError_t hipRuntimeGetVersion(int *version) { return hipDriverGetVersion(version); }

namespace {
constexpr int VersionedRevisionVersion = 600;
constexpr char VersionedRevisionSuffix[] = "R0600";
} // namespace

extern "C" hipError_t hipGetProcAddress(const char *symbol, void **pfn, int hipVersion, uint64_t,
                                        hipDriverProcAddressQueryResult *symbolStatus) {
  if (!symbol || !pfn) return remember(hipErrorInvalidValue);
  *pfn = nullptr;
  if (symbolStatus) *symbolStatus = HIP_GET_PROC_ADDRESS_SYMBOL_NOT_FOUND;
  auto *const library = gemstone::platform::ownLibrary();
  if (!library) return remember(hipErrorNotFound);
  void *address = nullptr;
  if (hipVersion >= VersionedRevisionVersion)
    address = gemstone::platform::librarySymbol(library, std::string(symbol) + VersionedRevisionSuffix);
  if (!address) address = gemstone::platform::librarySymbol(library, symbol);
  if (!address) return remember(hipErrorNotFound);
  *pfn = address;
  if (symbolStatus) *symbolStatus = HIP_GET_PROC_ADDRESS_SUCCESS;
  return remember(hipSuccess);
}

extern "C" hipError_t hipGetDeviceCount(int *count) {
  if (!count) return remember(hipErrorInvalidValue);
  *count = ensureInitialised() ? static_cast<int>(state().gpus.size()) : 0;
  return remember(*count != 0 ? hipSuccess : hipErrorNoDevice);
}

extern "C" hipError_t hipGetDevice(int *device) {
  if (!device) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  *device = currentDevice;
  return remember(hipSuccess);
}

extern "C" hipError_t hipSetDevice(int device) {
  if (!validDevice(device) || !ensureInitialised()) return remember(hipErrorInvalidDevice);
  currentDevice = device;
  return remember(hipSuccess);
}

namespace {
std::array<unsigned char, gemstone::MaximumDeviceCount> primaryContextTokens;
thread_local hipCtx_t currentContext = nullptr;
thread_local std::vector<hipCtx_t> contextStack;

hipCtx_t primaryContext(int device) { return reinterpret_cast<hipCtx_t>(&primaryContextTokens[static_cast<size_t>(device)]); }

std::optional<int> contextDevice(hipCtx_t context) {
  for (int device = 0; validDevice(device); ++device)
    if (context == primaryContext(device)) return device;
  return std::nullopt;
}
} // namespace

extern "C" hipError_t hipCtxCreate(hipCtx_t *ctx, unsigned int flags, hipDevice_t device) {
  (void)flags;
  if (!ctx) return remember(hipErrorInvalidValue);
  if (!validDevice(device)) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  hipCtx_t created = primaryContext(device);
  try {
    contextStack.push_back(currentContext);
  } catch (...) {
    return remember(hipErrorOutOfMemory);
  }
  currentContext = created;
  currentDevice = device;
  *ctx = created;
  return remember(hipSuccess);
}

extern "C" hipError_t hipCtxGetCurrent(hipCtx_t *ctx) {
  if (!ctx) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  *ctx = primaryContext(currentDevice);
  return remember(hipSuccess);
}

extern "C" hipError_t hipCtxSetCurrent(hipCtx_t context) {
  if (!context) {
    if (!contextStack.empty()) {
      contextStack.pop_back();
    }
    return remember(hipSuccess);
  }
  const auto device = contextDevice(context);
  if (!device) return remember(hipErrorInvalidContext);
  currentDevice = *device;
  currentContext = context;
  if (!contextStack.empty()) contextStack.pop_back();
  contextStack.push_back(context);
  return remember(hipSuccess);
}

extern "C" hipError_t hipDevicePrimaryCtxRetain(hipCtx_t *context, hipDevice_t device) {
  if (!validDevice(device)) return remember(hipErrorInvalidDevice);
  if (!context) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  *context = primaryContext(device);
  return remember(hipSuccess);
}

extern "C" hipError_t hipDevicePrimaryCtxRelease(hipDevice_t device) {
  return remember(validDevice(device) ? hipSuccess : hipErrorInvalidDevice);
}

extern "C" hipError_t hipDevicePrimaryCtxReset(hipDevice_t) { return remember(hipSuccess); }

extern "C" hipError_t hipDevicePrimaryCtxSetFlags(hipDevice_t device, unsigned int) {
  return remember(validDevice(device) ? hipErrorContextAlreadyInUse : hipErrorInvalidDevice);
}

extern "C" hipError_t hipDevicePrimaryCtxGetState(hipDevice_t device, unsigned int *flags, int *active) {
  if (!validDevice(device)) return remember(hipErrorInvalidDevice);
  if (flags) *flags = 0;
  if (active) *active = activeDevices[static_cast<size_t>(device)] ? 1 : 0;
  return remember(hipSuccess);
}

extern "C" hipError_t hipCtxDestroy(hipCtx_t context) {
  if (!context) return remember(hipErrorInvalidValue);
  if (context == currentContext && !contextStack.empty()) {
    currentContext = contextStack.back();
    contextStack.pop_back();
  }
  return remember(hipSuccess);
}

extern "C" hipError_t hipCtxGetDevice(hipDevice_t *device) {
  if (!device) return remember(hipErrorInvalidValue);
  *device = currentDevice;
  return remember(hipSuccess);
}

namespace {
constexpr int StreamPriorityHigh = -1;
constexpr int StreamPriorityLow = 1;
} // namespace

extern "C" hipError_t hipDeviceGetStreamPriorityRange(int *leastPriority, int *greatestPriority) {
  if (leastPriority) *leastPriority = StreamPriorityLow;
  if (greatestPriority) *greatestPriority = StreamPriorityHigh;
  return remember(hipSuccess);
}

extern "C" hipError_t hipCtxPushCurrent(hipCtx_t context) {
  const auto device = contextDevice(context);
  if (!device) return remember(hipErrorInvalidContext);
  try {
    contextStack.push_back(currentContext);
  } catch (...) {
    return remember(hipErrorOutOfMemory);
  }
  currentContext = context;
  currentDevice = *device;
  return remember(hipSuccess);
}

extern "C" hipError_t hipCtxPopCurrent(hipCtx_t *context) {
  if (!context || contextStack.empty()) return remember(hipErrorInvalidContext);
  *context = currentContext;
  currentContext = contextStack.back();
  contextStack.pop_back();
  if (const auto device = contextDevice(currentContext)) currentDevice = *device;
  return remember(hipSuccess);
}

extern "C" hipError_t hipDeviceGet(hipDevice_t *device, int ordinal) {
  if (!device) return remember(hipErrorInvalidValue);
  if (!validDevice(ordinal) || !ensureInitialised()) return remember(hipErrorInvalidDevice);
  *device = ordinal;
  return remember(hipSuccess);
}

extern "C" hipError_t hipDeviceCanAccessPeer(int *canAccess, int device, int peer) {
  if (!canAccess) return remember(hipErrorInvalidValue);
  if (!validDevice(device) || !validDevice(peer)) return remember(hipErrorInvalidDevice);
  *canAccess = device != peer ? 1 : 0;
  return remember(hipSuccess);
}

extern "C" hipError_t hipDeviceEnablePeerAccess(int peer, unsigned flags) {
  if (flags != 0) return remember(hipErrorInvalidValue);
  if (!validDevice(peer) || peer == currentDevice) return remember(hipErrorInvalidDevice);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  if (!runtime.peers.enable(static_cast<uint32_t>(currentDevice), static_cast<uint32_t>(peer)))
    return remember(hipErrorPeerAccessAlreadyEnabled);
  const hsa_agent_t agent = gpuAgent(currentDevice);
  for (const auto &[pointer, allocation] : runtime.deviceAllocations)
    if (allocation.device == peer) (void)hsa_amd_agents_allow_access(1, &agent, nullptr, pointer);
  return remember(hipSuccess);
}

extern "C" hipError_t hipDeviceDisablePeerAccess(int peer) {
  if (!validDevice(peer) || peer == currentDevice) return remember(hipErrorInvalidDevice);
  auto &runtime = state();
  if (!runtime.peers.disable(static_cast<uint32_t>(currentDevice), static_cast<uint32_t>(peer)))
    return remember(hipErrorPeerAccessNotEnabled);
  std::scoped_lock const guard(runtime.lock);
  for (const auto &[pointer, allocation] : runtime.deviceAllocations)
    if (allocation.device == peer) (void)gemstone_hsa_revoke_allocation_access(pointer, uint32_t{1} << currentDevice);
  return remember(hipSuccess);
}

extern "C" hipError_t hipDeviceGetP2PAttribute(int *value, hipDeviceP2PAttr attribute, int source, int destination) {
  if (!value) return remember(hipErrorInvalidValue);
  if (!validDevice(source) || !validDevice(destination) || source == destination) return remember(hipErrorInvalidDevice);
  switch (attribute) {
    case hipDevP2PAttrPerformanceRank: *value = 0; break;
    case hipDevP2PAttrAccessSupported:
    case hipDevP2PAttrNativeAtomicSupported:
    case hipDevP2PAttrHipArrayAccessSupported: *value = 1; break;
    default: return remember(hipErrorInvalidValue);
  }
  return remember(hipSuccess);
}

extern "C" hipError_t hipMemcpyPeer(void *destination, int destinationDevice, const void *source, int sourceDevice, size_t size) {
  if (!validDevice(destinationDevice) || !validDevice(sourceDevice)) return remember(hipErrorInvalidDevice);
  return hipMemcpy(destination, source, size, hipMemcpyDeviceToDevice);
}

extern "C" hipError_t hipMemcpyPeerAsync(void *destination, int destinationDevice, const void *source, int sourceDevice, size_t size,
                                         hipStream_t stream) {
  if (!validDevice(destinationDevice) || !validDevice(sourceDevice)) return remember(hipErrorInvalidDevice);
  return hipMemcpyAsync(destination, source, size, hipMemcpyDeviceToDevice, stream);
}

extern "C" hipError_t hipDeviceGetPCIBusId(char *busId, int length, int device) {
  if (!busId || length <= 0 || !validDevice(device)) return remember(hipErrorInvalidValue);
  const auto text = gemstone::devicePciBusId(static_cast<uint32_t>(device));
  if (text.size() >= static_cast<size_t>(length)) return remember(hipErrorInvalidValue);
  std::memcpy(busId, text.c_str(), text.size() + 1U);
  return remember(hipSuccess);
}

extern "C" hipError_t hipDeviceGetByPCIBusId(int *device, const char *busId) {
  if (!device || !busId) return remember(hipErrorInvalidValue);
  for (int ordinal = 0; validDevice(ordinal); ++ordinal)
    if (gemstone::devicePciBusId(static_cast<uint32_t>(ordinal)) == busId) {
      *device = ordinal;
      return remember(hipSuccess);
    }
  return remember(hipErrorInvalidValue);
}

extern "C" hipError_t hipDeviceGetUuid(hipUUID *uuid, hipDevice_t device) {
  if (!uuid || !validDevice(device)) return remember(hipErrorInvalidValue);
  const auto bytes = gemstone::deviceUuid(static_cast<uint32_t>(device));
  std::memcpy(uuid->bytes, bytes.data(), bytes.size());
  return remember(hipSuccess);
}

extern "C" hipError_t hipDeviceSynchronize() { return remember(ensureInitialised() ? waitCommands() : hipErrorNoDevice); }
extern "C" hipError_t hipDeviceGetLimit(size_t *value, hipLimit_t limit) {
  if (!value || limit >= hipLimitRange) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  if (limit != hipLimitMallocHeapSize) return remember(hipErrorUnsupportedLimit);
  *value = gemstone::hsa::deviceHeapLimit();
  return remember(hipSuccess);
}

extern "C" hipError_t hipDeviceSetLimit(hipLimit_t limit, size_t value) {
  if (limit >= hipLimitRange) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  if (limit != hipLimitMallocHeapSize) return remember(hipErrorUnsupportedLimit);
  if (value >= gemstone::hsa::deviceModel().globalMemoryBytes) return remember(hipErrorInvalidValue);
  gemstone::hsa::setDeviceHeapLimit(value);
  return remember(hipSuccess);
}

namespace {
inline size_t hipVirtualGranularity() { return gemstone::platform::allocationGranularity(); }

struct HipPhysical {
  hipMemAllocationProp properties;
  gemstone::DeviceLedger::Charge charge;
};

std::mutex hipVirtualMutex;
gemstone::vm::Registry hipVirtualMemory;
std::map<uint64_t, HipPhysical> hipVirtualPhysicals;
std::map<uintptr_t, size_t> hipVirtualRegistrations;

hipMemGenericAllocationHandle_t hipVirtualHandle(uint64_t id) {
  return reinterpret_cast<hipMemGenericAllocationHandle_t>(static_cast<uintptr_t>(id));
}

uint64_t hipVirtualId(hipMemGenericAllocationHandle_t handle) { return static_cast<uint64_t>(reinterpret_cast<uintptr_t>(handle)); }

uintptr_t hipVirtualOwner() { return 0; }

hipError_t registerHipVirtual(uintptr_t address, size_t size) {
  if (const auto status = hsa_memory_register(reinterpret_cast<void *>(address), size); status != HSA_STATUS_SUCCESS) return mapHsa(status);
  hipVirtualRegistrations[address] = size;
  return hipSuccess;
}

hipError_t unregisterHipVirtual(uintptr_t address) {
  const auto found = hipVirtualRegistrations.find(address);
  if (found == hipVirtualRegistrations.end()) return hipSuccess;
  const auto status = hsa_memory_deregister(reinterpret_cast<void *>(address), found->second);
  hipVirtualRegistrations.erase(found);
  return status == HSA_STATUS_SUCCESS ? hipSuccess : mapHsa(status);
}

void releaseHipVirtualMemory() {
  std::scoped_lock const guard{hipVirtualMutex};
  for (auto &[address, size] : hipVirtualRegistrations)
    (void)hsa_memory_deregister(reinterpret_cast<void *>(address), size);
  hipVirtualRegistrations.clear();
  for (auto &[address, reservation] : hipVirtualMemory.reservations)
    gemstone::platform::unmapRange(address, reservation.size);
  hipVirtualMemory.reservations.clear();
  hipVirtualMemory.physicals.clear();
  hipVirtualPhysicals.clear();
}
} // namespace

extern "C" hipError_t hipMemAddressReserve(void **ptr, size_t size, size_t alignment, void *addr, unsigned long long flags) {
  if (!ptr || flags != 0) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  if (size == 0 || size % hipVirtualGranularity() != 0 || (alignment & (alignment - 1)) != 0) return remember(hipErrorInvalidValue);
  const size_t placement = std::max(alignment, hipVirtualGranularity());
  std::scoped_lock const guard{hipVirtualMutex};
  uintptr_t address = 0;
  auto status = hipVirtualMemory.reserve(&address, size, placement, reinterpret_cast<uintptr_t>(addr), hipVirtualOwner(), 0);
  if (status != gemstone::vm::Status::Success && addr != nullptr)
    status = hipVirtualMemory.reserve(&address, size, placement, 0, hipVirtualOwner(), 0);
  if (status == gemstone::vm::Status::OutOfMemory) return remember(hipErrorOutOfMemory);
  if (status != gemstone::vm::Status::Success) return remember(hipErrorInvalidValue);
  *ptr = reinterpret_cast<void *>(address);
  return remember(hipSuccess);
}

extern "C" hipError_t hipMemAddressFree(void *devPtr, size_t) {
  if (!devPtr) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  if (const auto pending = waitCommands(); pending != hipSuccess) return remember(pending);
  std::scoped_lock const guard{hipVirtualMutex};
  const auto *reservation = hipVirtualMemory.reservationAt(reinterpret_cast<uintptr_t>(devPtr));
  if (!reservation || reservation->owner != hipVirtualOwner()) return remember(hipErrorInvalidValue);
  const auto status = hipVirtualMemory.addressFree(hipVirtualOwner(), reinterpret_cast<uintptr_t>(devPtr), reservation->size);
  return remember(status == gemstone::vm::Status::Success ? hipSuccess : hipErrorInvalidValue);
}

extern "C" hipError_t hipMemCreate(hipMemGenericAllocationHandle_t *handle, size_t size, const hipMemAllocationProp *prop,
                                   unsigned long long flags) {
  if (!handle || !prop || flags != 0) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  if (prop->type != hipMemAllocationTypePinned) return remember(hipErrorInvalidValue);
  if (prop->location.type != hipMemLocationTypeDevice || !validDevice(prop->location.id)) return remember(hipErrorInvalidValue);
  if (prop->requestedHandleTypes != hipMemHandleTypeNone && prop->requestedHandleTypes != hipMemHandleTypePosixFileDescriptor)
    return remember(hipErrorInvalidValue);
  if (prop->win32HandleMetaData != nullptr) return remember(hipErrorInvalidValue);
  if (size == 0 || size % hipVirtualGranularity() != 0) return remember(hipErrorInvalidValue);
  const bool exportable = prop->requestedHandleTypes == hipMemHandleTypePosixFileDescriptor;
  if (exportable && !gemstone::platform::shareableSharedMemory()) return remember(hipErrorNotSupported);
  auto charge = gemstone::hsa::holdDeviceMemory(static_cast<uint32_t>(prop->location.id), size);
  if (!charge) return remember(hipErrorOutOfMemory);
  std::scoped_lock const guard{hipVirtualMutex};
  uint64_t id = 0;
  const auto status = exportable ? hipVirtualMemory.adopt(gemstone::shared::create("gemstone-hip-physical", gemstone::shared::Kind::Memory,
                                                                                   prop->location.id, size),
                                                          size, hipVirtualOwner(), &id)
                                 : hipVirtualMemory.create("gemstone-hip-physical", size, hipVirtualOwner(), &id);
  if (status != gemstone::vm::Status::Success) return remember(hipErrorOutOfMemory);
  hipVirtualPhysicals.emplace(id, HipPhysical{.properties = *prop, .charge = std::move(*charge)});
  *handle = hipVirtualHandle(id);
  return remember(hipSuccess);
}

extern "C" hipError_t hipMemRelease(hipMemGenericAllocationHandle_t handle) {
  std::scoped_lock const guard{hipVirtualMutex};
  bool last = false;
  if (hipVirtualMemory.release(hipVirtualId(handle), &last) != gemstone::vm::Status::Success) return remember(hipErrorInvalidValue);
  if (last) hipVirtualPhysicals.erase(hipVirtualId(handle));
  return remember(hipSuccess);
}

extern "C" hipError_t hipMemExportToShareableHandle(void *shareableHandle, hipMemGenericAllocationHandle_t handle,
                                                    hipMemAllocationHandleType handleType, unsigned long long flags) {
  if (!shareableHandle || flags != 0 || handleType != hipMemHandleTypePosixFileDescriptor) return remember(hipErrorInvalidValue);
  if (!gemstone::platform::shareableSharedMemory()) return remember(hipErrorNotSupported);
  std::scoped_lock const guard{hipVirtualMutex};
  const auto found = hipVirtualPhysicals.find(hipVirtualId(handle));
  const auto *record = hipVirtualMemory.physical(hipVirtualId(handle));
  if (found == hipVirtualPhysicals.end() || !record || record->references == 0
      || found->second.properties.requestedHandleTypes != hipMemHandleTypePosixFileDescriptor)
    return remember(hipErrorInvalidValue);
  const auto descriptor = gemstone::platform::duplicateSharedMemory(record->descriptor);
  if (descriptor == gemstone::platform::InvalidSharedMemory) return remember(hipErrorOperatingSystem);
  *static_cast<int *>(shareableHandle) = static_cast<int>(descriptor);
  return remember(hipSuccess);
}

extern "C" hipError_t hipMemImportFromShareableHandle(hipMemGenericAllocationHandle_t *handle, void *osHandle,
                                                      hipMemAllocationHandleType handleType) {
  if (!handle) return remember(hipErrorInvalidValue);
  if (handleType == hipMemHandleTypeWin32 || handleType == hipMemHandleTypeWin32Kmt) return remember(hipErrorNotSupported);
  if (handleType != hipMemHandleTypePosixFileDescriptor || !osHandle) return remember(hipErrorInvalidValue);
  if (!gemstone::platform::shareableSharedMemory()) return remember(hipErrorNotSupported);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  const auto source = static_cast<gemstone::platform::SharedMemory>(reinterpret_cast<intptr_t>(osHandle));
  const auto header = gemstone::shared::inspect(source);
  if (!header) return remember(hipErrorUnknown);
  if (header->kind != gemstone::shared::Kind::Memory) return remember(hipErrorNotSupported);
  if (!validDevice(header->device)) return remember(hipErrorInvalidDevice);
  hipMemAllocationProp properties{};
  properties.type = hipMemAllocationTypePinned;
  properties.location.type = hipMemLocationTypeDevice;
  properties.location.id = header->device;
  std::scoped_lock const guard{hipVirtualMutex};
  uint64_t id = 0;
  if (hipVirtualMemory.adopt(gemstone::platform::duplicateSharedMemory(source), header->size, hipVirtualOwner(), &id)
      != gemstone::vm::Status::Success)
    return remember(hipErrorOperatingSystem);
  hipVirtualPhysicals.emplace(id, HipPhysical{.properties = properties, .charge = {}});
  *handle = hipVirtualHandle(id);
  return remember(hipSuccess);
}

namespace {
struct ExternalMemory {
  gemstone::platform::SharedMemory memory;
  size_t size;
};
struct ExternalBuffer {
  uintptr_t mapping;
  size_t length;
  size_t size;
};
std::mutex externalMutex;
std::map<hipExternalMemory_t, ExternalMemory> externalMemories;
std::map<void *, ExternalBuffer> externalBuffers;
std::map<hipExternalSemaphore_t, std::shared_ptr<gemstone::shared::Counter>> externalSemaphores;
uintptr_t nextExternalHandle = 0x10;
constexpr std::chrono::microseconds SemaphorePollInterval{100};

hipError_t discardExternalBuffer(void *pointer, const ExternalBuffer &buffer) {
  const auto status = hsa_memory_deregister(pointer, buffer.size);
  gemstone::shared::unmap(buffer.mapping, buffer.length);
  return status == HSA_STATUS_SUCCESS ? hipSuccess : mapHsa(status);
}

std::optional<hipError_t> releaseExternalBuffer(void *pointer) {
  std::scoped_lock const guard{externalMutex};
  const auto found = externalBuffers.find(pointer);
  if (found == externalBuffers.end()) return std::nullopt;
  const auto status = discardExternalBuffer(pointer, found->second);
  externalBuffers.erase(found);
  return status;
}

void releaseExternalResources() {
  std::scoped_lock const guard{externalMutex};
  for (const auto &[pointer, buffer] : externalBuffers)
    (void)discardExternalBuffer(pointer, buffer);
  externalBuffers.clear();
  for (const auto &[handle, external] : externalMemories)
    gemstone::platform::closeSharedMemory(external.memory);
  externalMemories.clear();
  externalSemaphores.clear();
}

std::shared_ptr<gemstone::shared::Counter> externalCounter(hipExternalSemaphore_t semaphore) {
  std::scoped_lock const guard{externalMutex};
  const auto found = externalSemaphores.find(semaphore);
  return found == externalSemaphores.end() ? nullptr : found->second;
}
} // namespace

extern "C" hipError_t hipImportExternalMemory(hipExternalMemory_t *memory, const hipExternalMemoryHandleDesc *desc) {
  if (!memory || !desc) return remember(hipErrorInvalidValue);
  if (desc->type != hipExternalMemoryHandleTypeOpaqueFd)
    return remember(desc->type > 0 && desc->type <= hipExternalMemoryHandleTypeNvSciBuf ? hipErrorNotSupported : hipErrorInvalidValue);
  if (desc->size == 0 || (desc->flags & ~unsigned{hipExternalMemoryDedicated})) return remember(hipErrorInvalidValue);
  if (!gemstone::platform::shareableSharedMemory()) return remember(hipErrorNotSupported);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  const auto source = static_cast<gemstone::platform::SharedMemory>(desc->handle.fd);
  const auto header = gemstone::shared::inspect(source);
  if (!header || header->kind != gemstone::shared::Kind::Memory) return remember(hipErrorUnknown);
  if (!validDevice(header->device)) return remember(hipErrorInvalidDevice);
  const auto held = gemstone::platform::duplicateSharedMemory(source);
  if (held == gemstone::platform::InvalidSharedMemory) return remember(hipErrorOperatingSystem);
  gemstone::platform::closeSharedMemory(source);
  std::scoped_lock const guard{externalMutex};
  *memory = reinterpret_cast<hipExternalMemory_t>(nextExternalHandle);
  nextExternalHandle += 0x10;
  externalMemories.emplace(*memory,
                           ExternalMemory{.memory = held, .size = static_cast<size_t>(std::min<uint64_t>(desc->size, header->size))});
  return remember(hipSuccess);
}

extern "C" hipError_t hipExternalMemoryGetMappedBuffer(void **pointer, hipExternalMemory_t memory,
                                                       const hipExternalMemoryBufferDesc *desc) {
  if (!pointer || !desc || desc->flags != 0 || desc->size == 0) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  std::scoped_lock const guard{externalMutex};
  const auto found = externalMemories.find(memory);
  if (found == externalMemories.end()) return remember(hipErrorInvalidHandle);
  if (desc->offset > found->second.size || desc->size > found->second.size - desc->offset) return remember(hipErrorInvalidValue);
  const size_t within = desc->offset % gemstone::platform::pageSize();
  const size_t length = within + desc->size;
  const auto mapping = gemstone::shared::map(found->second.memory, desc->offset - within, length);
  if (mapping == 0) return remember(hipErrorOutOfMemory);
  auto *const address = reinterpret_cast<void *>(mapping + within);
  if (const auto status = hsa_memory_register(address, desc->size); status != HSA_STATUS_SUCCESS) {
    gemstone::shared::unmap(mapping, length);
    return remember(mapHsa(status));
  }
  externalBuffers.emplace(address, ExternalBuffer{.mapping = mapping, .length = length, .size = desc->size});
  *pointer = address;
  return remember(hipSuccess);
}

extern "C" hipError_t hipExternalMemoryGetMappedMipmappedArray(hipMipmappedArray_t *mipmap, hipExternalMemory_t memory,
                                                               const hipExternalMemoryMipmappedArrayDesc *desc) {
  if (!mipmap || !desc) return remember(hipErrorInvalidValue);
  std::scoped_lock const guard{externalMutex};
  return remember(externalMemories.contains(memory) ? hipErrorNotSupported : hipErrorInvalidHandle);
}

extern "C" hipError_t hipDestroyExternalMemory(hipExternalMemory_t memory) {
  std::scoped_lock const guard{externalMutex};
  const auto found = externalMemories.find(memory);
  if (found == externalMemories.end()) return remember(hipErrorInvalidHandle);
  gemstone::platform::closeSharedMemory(found->second.memory);
  externalMemories.erase(found);
  return remember(hipSuccess);
}

extern "C" hipError_t hipImportExternalSemaphore(hipExternalSemaphore_t *semaphore, const hipExternalSemaphoreHandleDesc *desc) {
  if (!semaphore || !desc) return remember(hipErrorInvalidValue);
  const bool timeline = desc->type == hipExternalSemaphoreHandleTypeTimelineSemaphoreFd;
  if (!timeline && desc->type != hipExternalSemaphoreHandleTypeOpaqueFd)
    return remember(desc->type > 0 && desc->type <= hipExternalSemaphoreHandleTypeTimelineSemaphoreWin32 ? hipErrorNotSupported
                                                                                                         : hipErrorInvalidValue);
  if (desc->flags != 0) return remember(hipErrorInvalidValue);
  if (!gemstone::platform::shareableSharedMemory()) return remember(hipErrorNotSupported);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  const auto source = static_cast<gemstone::platform::SharedMemory>(desc->handle.fd);
  auto counter = gemstone::shared::Counter::open(gemstone::platform::duplicateSharedMemory(source));
  if (!counter || (timeline && !counter->timeline())) return remember(hipErrorUnknown);
  gemstone::platform::closeSharedMemory(source);
  std::scoped_lock const guard{externalMutex};
  *semaphore = reinterpret_cast<hipExternalSemaphore_t>(nextExternalHandle);
  nextExternalHandle += 0x10;
  externalSemaphores.emplace(*semaphore, std::move(counter));
  return remember(hipSuccess);
}

extern "C" hipError_t hipSignalExternalSemaphoresAsync(const hipExternalSemaphore_t *semaphores,
                                                       const hipExternalSemaphoreSignalParams *params, unsigned count, hipStream_t stream) {
  if (!semaphores || !params || count == 0) return remember(hipErrorInvalidValue);
  if (!validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  std::vector<std::pair<std::shared_ptr<gemstone::shared::Counter>, uint64_t>> points;
  for (unsigned i = 0; i < count; ++i) {
    if (params[i].flags != 0) return remember(hipErrorInvalidValue);
    auto counter = externalCounter(semaphores[i]);
    if (!counter) return remember(hipErrorInvalidHandle);
    points.emplace_back(std::move(counter), params[i].params.fence.value);
  }
  return remember(enqueueCommand(stream, [points = std::move(points)] {
    for (const auto &[counter, value] : points)
      counter->signal(value);
    return hipSuccess;
  }));
}

extern "C" hipError_t hipWaitExternalSemaphoresAsync(const hipExternalSemaphore_t *semaphores, const hipExternalSemaphoreWaitParams *params,
                                                     unsigned count, hipStream_t stream) {
  if (!semaphores || !params || count == 0) return remember(hipErrorInvalidValue);
  if (!validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  std::vector<std::pair<std::shared_ptr<gemstone::shared::Counter>, uint64_t>> points;
  for (unsigned i = 0; i < count; ++i) {
    if (params[i].flags != 0) return remember(hipErrorInvalidValue);
    auto counter = externalCounter(semaphores[i]);
    if (!counter) return remember(hipErrorInvalidHandle);
    points.emplace_back(std::move(counter), params[i].params.fence.value);
  }
  return remember(enqueueCommand(stream, [points = std::move(points)] {
    return commands().blocking([&] {
      for (const auto &[counter, value] : points)
        while (!counter->consume(value)) {
          if (executionShuttingDown.load()) return hipErrorDeinitialized;
          std::this_thread::sleep_for(SemaphorePollInterval);
        }
      return hipSuccess;
    });
  }));
}

extern "C" hipError_t hipDestroyExternalSemaphore(hipExternalSemaphore_t semaphore) {
  std::scoped_lock const guard{externalMutex};
  return remember(externalSemaphores.erase(semaphore) != 0 ? hipSuccess : hipErrorInvalidHandle);
}

extern "C" hipError_t hipMemMap(void *ptr, size_t size, size_t offset, hipMemGenericAllocationHandle_t handle, unsigned long long flags) {
  if (!ptr || flags != 0) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  if (reinterpret_cast<uintptr_t>(ptr) % hipVirtualGranularity() != 0) return remember(hipErrorInvalidValue);
  std::scoped_lock const guard{hipVirtualMutex};
  const auto *record = hipVirtualMemory.physical(hipVirtualId(handle));
  if (!record || record->owner != hipVirtualOwner()) return remember(hipErrorInvalidValue);
  if (offset != 0 || size != record->size) return remember(hipErrorNotSupported);
  if (const auto *existing = hipVirtualMemory.mappingAt(reinterpret_cast<uintptr_t>(ptr));
      existing && existing->size == size && existing->physical == hipVirtualId(handle))
    return remember(hipSuccess);
  const auto status = hipVirtualMemory.map(hipVirtualOwner(), reinterpret_cast<uintptr_t>(ptr), size, hipVirtualId(handle), offset,
                                           hipVirtualGranularity());
  return remember(status == gemstone::vm::Status::Success ? hipSuccess : hipErrorInvalidValue);
}

extern "C" hipError_t hipMemUnmap(void *ptr, size_t size) {
  if (!ptr) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  if (const auto pending = waitCommands(); pending != hipSuccess) return remember(pending);
  std::scoped_lock const guard{hipVirtualMutex};
  const auto [reservationBase, reservation] = hipVirtualMemory.reservationEntry(reinterpret_cast<uintptr_t>(ptr));
  if (!reservation || reservation->owner != hipVirtualOwner()) return remember(hipErrorInvalidValue);
  const auto *mapping = hipVirtualMemory.mappingAt(reinterpret_cast<uintptr_t>(ptr));
  if (!mapping) {
    const auto offset = reinterpret_cast<uintptr_t>(ptr) - reservationBase;
    return remember(offset <= reservation->size && size <= reservation->size - offset ? hipSuccess : hipErrorInvalidValue);
  }
  if (mapping->size != size) return remember(hipErrorInvalidValue);
  if (const auto unregistered = unregisterHipVirtual(reinterpret_cast<uintptr_t>(ptr)); unregistered != hipSuccess)
    return remember(unregistered);
  uint64_t physical = 0;
  if (hipVirtualMemory.unmap(hipVirtualOwner(), reinterpret_cast<uintptr_t>(ptr), size, &physical) != gemstone::vm::Status::Success)
    return remember(hipErrorInvalidValue);
  if (!hipVirtualMemory.physical(physical)) hipVirtualPhysicals.erase(physical);
  return remember(hipSuccess);
}

extern "C" hipError_t hipMemSetAccess(void *ptr, size_t size, const hipMemAccessDesc *desc, size_t count) {
  if (!ptr || !desc || count == 0) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  if (const auto pending = waitCommands(); pending != hipSuccess) return remember(pending);
  for (size_t index = 0; index < count; ++index) {
    if (desc[index].location.type != hipMemLocationTypeDevice || !validDevice(desc[index].location.id))
      return remember(hipErrorInvalidValue);
    if (desc[index].flags != hipMemAccessFlagsProtNone && desc[index].flags != hipMemAccessFlagsProtRead
        && desc[index].flags != hipMemAccessFlagsProtReadWrite)
      return remember(hipErrorInvalidValue);
  }
  std::scoped_lock const guard{hipVirtualMutex};
  for (size_t index = 0; index < count; ++index)
    if (hipVirtualMemory.setAccess(hipVirtualOwner(), reinterpret_cast<uintptr_t>(ptr), size, desc[index].flags, hipVirtualGranularity())
        != gemstone::vm::Status::Success)
      return remember(hipErrorInvalidValue);
  const auto *reservation = hipVirtualMemory.reservationAt(reinterpret_cast<uintptr_t>(ptr));
  auto entry = reservation->mappings.upper_bound(reinterpret_cast<uintptr_t>(ptr));
  if (entry != reservation->mappings.begin()) --entry;
  const uintptr_t end = reinterpret_cast<uintptr_t>(ptr) + size;
  for (; entry != reservation->mappings.end() && entry->first < end; ++entry) {
    const uintptr_t mappingEnd = entry->first + entry->second.size;
    bool accessible = false;
    for (const auto &[accessAddress, access] : reservation->accesses)
      if (access.value != 0 && accessAddress < mappingEnd && entry->first < accessAddress + access.size) {
        accessible = true;
        break;
      }
    const bool registered = hipVirtualRegistrations.contains(entry->first);
    if (accessible && !registered) {
      if (const auto status = registerHipVirtual(entry->first, entry->second.size); status != hipSuccess) return remember(status);
    } else if (!accessible && registered) {
      if (const auto status = unregisterHipVirtual(entry->first); status != hipSuccess) return remember(status);
    }
  }
  return remember(hipSuccess);
}

extern "C" hipError_t hipMemGetAccess(unsigned long long *flags, const hipMemLocation *location, void *ptr) {
  if (!flags || !location || !ptr) return remember(hipErrorInvalidValue);
  if (location->type != hipMemLocationTypeDevice || !validDevice(location->id)) return remember(hipErrorInvalidValue);
  std::scoped_lock const guard{hipVirtualMutex};
  uint32_t access = 0;
  if (hipVirtualMemory.getAccess(hipVirtualOwner(), reinterpret_cast<uintptr_t>(ptr), &access, nullptr) != gemstone::vm::Status::Success)
    return remember(hipErrorInvalidValue);
  *flags = access;
  return remember(hipSuccess);
}

extern "C" hipError_t hipMemGetAllocationGranularity(size_t *granularity, const hipMemAllocationProp *prop,
                                                     hipMemAllocationGranularity_flags option) {
  if (!granularity || !prop) return remember(hipErrorInvalidValue);
  if (option != hipMemAllocationGranularityMinimum && option != hipMemAllocationGranularityRecommended)
    return remember(hipErrorInvalidValue);
  if (prop->type != hipMemAllocationTypePinned || prop->location.type != hipMemLocationTypeDevice || !validDevice(prop->location.id))
    return remember(hipErrorInvalidValue);
  *granularity = hipVirtualGranularity();
  return remember(hipSuccess);
}

extern "C" hipError_t hipMemGetAllocationPropertiesFromHandle(hipMemAllocationProp *prop, hipMemGenericAllocationHandle_t handle) {
  if (!prop) return remember(hipErrorInvalidValue);
  std::scoped_lock const guard{hipVirtualMutex};
  const auto found = hipVirtualPhysicals.find(hipVirtualId(handle));
  if (found == hipVirtualPhysicals.end()) return remember(hipErrorInvalidValue);
  *prop = found->second.properties;
  return remember(hipSuccess);
}

extern "C" hipError_t hipMemRetainAllocationHandle(hipMemGenericAllocationHandle_t *handle, void *addr) {
  if (!handle || !addr) return remember(hipErrorInvalidValue);
  std::scoped_lock const guard{hipVirtualMutex};
  const auto *mapping = hipVirtualMemory.mappingAt(reinterpret_cast<uintptr_t>(addr));
  if (!mapping) return remember(hipErrorInvalidValue);
  if (hipVirtualMemory.retain(mapping->physical) != gemstone::vm::Status::Success) return remember(hipErrorInvalidValue);
  *handle = hipVirtualHandle(mapping->physical);
  return remember(hipSuccess);
}

extern "C" hipError_t hipDeviceReset() {
  lastError = hipSuccess;
  const auto pending = static_cast<hipError_t>(commands().waitAll());
  if (const auto latched = stickyStatus(hipSuccess); latched != hipSuccess) return remember(latched);
  if (pending != hipSuccess && pending != hipErrorLaunchFailure) return remember(pending);
  releaseHipVirtualMemory();
  releaseExternalResources();
  auto &runtime = state();
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  std::scoped_lock const guard(runtime.lock);
  for (const auto &[pointer, allocation] : runtime.deviceAllocations)
    (void)hsa_memory_free(pointer);
  runtime.deviceAllocations.clear();
  for (const auto range : runtime.hostRegistrations.ranges()) {
    const auto ownership = runtime.hostRegistrations.exact(range.base, range.size)->ownership;
    auto *const memory = reinterpret_cast<void *>(range.base);
    (void)hsa_memory_deregister(memory, range.size);
    runtime.hostRegistrations.remove(range.base, ownership, range.size);
    if (ownership == gemstone::MemoryOwnership::Owned) std::free(memory);
  }
  for (auto &pool : runtime.defaultPools)
    clearPoolUsage(pool);
  for (auto &[_, pool] : runtime.pools)
    clearPoolUsage(*pool);
  ++runtime.resets;
  runtime.importedBlocks.clear();
  runtime.managedAllocations.clear();
  runtime.peers.clear(static_cast<uint32_t>(currentDevice));
  for (auto &records : runtime.syncRecords) {
    for (auto *record : records)
      (void)hsa_memory_free(record);
    records.clear();
  }
  commands().destroyStreams();
  commands().forgetCompleted();
  return remember(hipSuccess);
}

extern "C" hipError_t hipDeviceComputeCapability(int *major, int *minor, hipDevice_t device) {
  if (!major || !minor || !validDevice(device)) return remember(hipErrorInvalidValue);
  const auto version = gemstone::hsa::targetVersion();
  *major = static_cast<int>(version.major);
  *minor = static_cast<int>(version.minor);
  return remember(hipSuccess);
}

extern "C" hipError_t hipDeviceGetName(char *name, int length, hipDevice_t device) {
  if (!name || length <= 0 || !validDevice(device)) return remember(hipErrorInvalidValue);
  const std::string value = gemstone::amd_device::name();
  std::strncpy(name, value.c_str(), static_cast<size_t>(length));
  name[length - 1] = '\0';
  return remember(hipSuccess);
}

extern "C" hipError_t hipDeviceTotalMem(size_t *bytes, hipDevice_t device) {
  if (!bytes || !validDevice(device)) return remember(hipErrorInvalidValue);
  *bytes = gemstone::hsa::deviceModel().globalMemoryBytes;
  return remember(hipSuccess);
}

extern "C" hipError_t hipMemGetInfo(size_t *free, size_t *total) {
  if (!free || !total) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  uint64_t available = 0;
  if (hsa_agent_get_info(gpuAgent(currentDevice), static_cast<hsa_agent_info_t>(HSA_AMD_AGENT_INFO_MEMORY_AVAIL), &available)
      != HSA_STATUS_SUCCESS)
    return remember(hipErrorInvalidDevice);
  *total = gemstone::hsa::deviceModel().globalMemoryBytes;
  *free = available;
  return remember(hipSuccess);
}

static hipError_t allocateDeviceMemory(void **pointer, size_t size, int device, hipMemPool_t poolHandle);
static hipError_t releaseDeviceMemory(void *pointer, uint64_t graphSerial = 0);

extern "C" hipError_t hipDeviceGetDefaultMemPool(hipMemPool_t *pool, int device) {
  if (!pool) return remember(hipErrorInvalidValue);
  if (!validDevice(device)) return remember(hipErrorInvalidDevice);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  *pool = defaultMemoryPool(runtime, device);
  return remember(hipSuccess);
}

extern "C" hipError_t hipDeviceGetMemPool(hipMemPool_t *pool, int device) {
  if (!pool || !validDevice(device)) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  *pool = currentMemoryPool(runtime, device);
  return remember(hipSuccess);
}

extern "C" hipError_t hipDeviceSetMemPool(int device, hipMemPool_t pool) {
  if (!pool || !validDevice(device)) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  const auto *value = memoryPool(runtime, pool);
  if (!value || value->imports != 0) return remember(hipErrorInvalidValue);
  if (value->device != device) return remember(hipErrorInvalidDevice);
  runtime.currentPools[static_cast<size_t>(device)] = pool;
  return remember(hipSuccess);
}

extern "C" hipError_t hipMemPoolCreate(hipMemPool_t *pool, const hipMemPoolProps *properties) {
  if (!pool || !properties) return remember(hipErrorInvalidValue);
  if (properties->allocType != hipMemAllocationTypePinned) return remember(hipErrorInvalidValue);
  if (properties->location.type != hipMemLocationTypeDevice || !validDevice(properties->location.id)) return remember(hipErrorInvalidValue);
  if (properties->handleTypes != hipMemHandleTypeNone) {
    if (properties->handleTypes != hipMemHandleTypePosixFileDescriptor) return remember(hipErrorInvalidValue);
    if (!gemstone::platform::shareableSharedMemory()) return remember(hipErrorNotSupported);
  }
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  auto value = std::make_unique<MemoryPool>();
  value->handleTypes = properties->handleTypes;
  value->device = properties->location.id;
  value->releaseThreshold = 0;
  *pool = reinterpret_cast<hipMemPool_t>(value.get());
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  runtime.pools.emplace(*pool, std::move(value));
  return remember(hipSuccess);
}

extern "C" hipError_t hipMemPoolDestroy(hipMemPool_t pool) {
  if (!pool) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  const auto found = runtime.pools.find(pool);
  if (found == runtime.pools.end()) return remember(hipErrorInvalidValue);
  if (auto &imports = found->second->imports; imports != 0) {
    const auto live = [pool](const auto &entry) { return entry.second.pool == pool; };
    if (imports == 1 && std::any_of(runtime.importedBlocks.begin(), runtime.importedBlocks.end(), live))
      return remember(hipErrorInvalidValue);
    if (--imports == 0) runtime.pools.erase(found);
    return remember(hipSuccess);
  }
  for (auto &current : runtime.currentPools)
    if (current == pool) current = nullptr;
  for (auto &[_, allocation] : runtime.deviceAllocations)
    if (allocation.pool == pool) allocation.pool = nullptr;
  runtime.pools.erase(found);
  return remember(hipSuccess);
}
extern "C" hipError_t hipMemPoolExportToShareableHandle(void *shareableHandle, hipMemPool_t pool, hipMemAllocationHandleType handleType,
                                                        unsigned int flags) {
  if (!shareableHandle || !pool || flags != 0 || handleType != hipMemHandleTypePosixFileDescriptor) return remember(hipErrorInvalidValue);
  if (!gemstone::platform::shareableSharedMemory()) return remember(hipErrorNotSupported);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  auto *found = memoryPool(runtime, pool);
  if (!found || found->handleTypes != handleType || found->imports != 0) return remember(hipErrorInvalidValue);
  if (found->identity == 0) {
    std::random_device random;
    found->identity = (static_cast<uint64_t>(random()) << 32) | random() | 1;
  }
  const auto descriptor =
      gemstone::shared::create("gemstone-hip-pool", gemstone::shared::Kind::MemoryPool, found->device, 0, found->identity);
  if (descriptor == gemstone::platform::InvalidSharedMemory) return remember(hipErrorOperatingSystem);
  *static_cast<int *>(shareableHandle) = static_cast<int>(descriptor);
  return remember(hipSuccess);
}

extern "C" hipError_t hipMemPoolImportFromShareableHandle(hipMemPool_t *pool, void *handle, hipMemAllocationHandleType handleType,
                                                          unsigned int flags) {
  if (!pool || flags != 0) return remember(hipErrorInvalidValue);
  if (handleType == hipMemHandleTypeWin32 || handleType == hipMemHandleTypeWin32Kmt) return remember(hipErrorNotSupported);
  if (handleType != hipMemHandleTypePosixFileDescriptor || !handle) return remember(hipErrorInvalidValue);
  if (!gemstone::platform::shareableSharedMemory()) return remember(hipErrorNotSupported);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  const auto source = static_cast<gemstone::platform::SharedMemory>(reinterpret_cast<intptr_t>(handle));
  const auto header = gemstone::shared::inspect(source);
  if (!header) return remember(hipErrorUnknown);
  if (header->kind != gemstone::shared::Kind::MemoryPool) return remember(hipErrorNotSupported);
  if (!validDevice(header->device)) return remember(hipErrorInvalidDevice);
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  for (auto &[existing, value] : runtime.pools)
    if (value->imports != 0 && value->identity == header->identity) {
      ++value->imports;
      *pool = existing;
      return remember(hipSuccess);
    }
  auto value = std::make_unique<MemoryPool>();
  value->device = header->device;
  value->handleTypes = handleType;
  value->identity = header->identity;
  value->imports = 1;
  *pool = reinterpret_cast<hipMemPool_t>(value.get());
  runtime.pools.emplace(*pool, std::move(value));
  return remember(hipSuccess);
}

extern "C" hipError_t hipMemPoolExportPointer(hipMemPoolPtrExportData *data, void *pointer) {
  if (!data || !pointer) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  uint64_t identity = 0;
  uint64_t size = 0;
  {
    auto &runtime = state();
    std::scoped_lock const guard(runtime.lock);
    const auto found = runtime.deviceAllocations.find(pointer);
    if (found == runtime.deviceAllocations.end() || !found->second.pool || runtime.importedBlocks.contains(pointer))
      return remember(hipErrorInvalidValue);
    const auto *pool = memoryPool(runtime, found->second.pool);
    if (!pool || pool->identity == 0) return remember(hipErrorInvalidValue);
    identity = pool->identity;
    size = found->second.size;
  }
  hsa_amd_ipc_memory_t exported{};
  if (const auto status = hsa_amd_ipc_memory_create(pointer, size, &exported); status != HSA_STATUS_SUCCESS)
    return remember(mapHsa(status));
  std::memset(data, 0, sizeof(*data));
  std::memcpy(data->reserved, exported.handle, PoolExportKeyBytes);
  std::memcpy(data->reserved + PoolExportKeyBytes, &identity, sizeof(identity));
  std::memcpy(data->reserved + PoolExportKeyBytes + sizeof(identity), &size, sizeof(size));
  return remember(hipSuccess);
}

static hsa_status_t attachBlock(hipMemPool_t pool, const PoolExportKey &key, size_t size, int device, void **pointer) {
  auto &runtime = state();
  {
    std::scoped_lock const guard(runtime.lock);
    for (auto &[address, block] : runtime.importedBlocks)
      if (block.pool == pool && block.key == key) {
        ++block.references;
        *pointer = address;
        return HSA_STATUS_SUCCESS;
      }
  }
  hsa_amd_ipc_memory_t exported{};
  std::memcpy(exported.handle, key.data(), key.size());
  const hsa_agent_t agent = gpuAgent(device);
  void *attached = nullptr;
  if (const auto status = hsa_amd_ipc_memory_attach(&exported, size, 1, &agent, &attached); status != HSA_STATUS_SUCCESS) return status;
  std::scoped_lock const guard(runtime.lock);
  runtime.deviceAllocations.emplace(attached, DeviceAllocation{.size = size, .device = device, .pool = pool, .graphOwner = {}});
  runtime.importedBlocks.emplace(attached, ImportedBlock{.pool = pool, .key = key, .references = 1});
  *pointer = attached;
  return HSA_STATUS_SUCCESS;
}

extern "C" hipError_t hipMemPoolImportPointer(void **pointer, hipMemPool_t pool, hipMemPoolPtrExportData *data) {
  if (!pointer || !pool || !data) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  uint64_t identity = 0;
  uint64_t size = 0;
  PoolExportKey key;
  std::memcpy(key.data(), data->reserved, key.size());
  std::memcpy(&identity, data->reserved + PoolExportKeyBytes, sizeof(identity));
  std::memcpy(&size, data->reserved + PoolExportKeyBytes + sizeof(identity), sizeof(size));
  int device = 0;
  {
    auto &runtime = state();
    std::scoped_lock const guard(runtime.lock);
    const auto *found = memoryPool(runtime, pool);
    if (!found || found->imports == 0 || found->identity != identity) return remember(hipErrorInvalidValue);
    device = found->device;
  }
  const auto status = attachBlock(pool, key, size, device, pointer);
  return remember(status == HSA_STATUS_ERROR_INVALID_ARGUMENT ? hipErrorInvalidValue : mapHsa(status));
}

extern "C" hipError_t hipMemPoolGetAttribute(hipMemPool_t pool, hipMemPoolAttr attribute, void *value) {
  if (!pool || !value) return remember(hipErrorInvalidValue);
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  const auto *found = memoryPool(runtime, pool);
  if (!found || found->imports != 0) return remember(hipErrorInvalidValue);
  switch (attribute) {
    case hipMemPoolReuseFollowEventDependencies: *static_cast<int *>(value) = found->eventDependencies ? 1 : 0; break;
    case hipMemPoolReuseAllowOpportunistic: *static_cast<int *>(value) = found->opportunistic ? 1 : 0; break;
    case hipMemPoolReuseAllowInternalDependencies: *static_cast<int *>(value) = found->internalDependencies ? 1 : 0; break;
    case hipMemPoolAttrReleaseThreshold: *static_cast<uint64_t *>(value) = found->releaseThreshold; break;
    case hipMemPoolAttrReservedMemCurrent: *static_cast<uint64_t *>(value) = found->reserved; break;
    case hipMemPoolAttrReservedMemHigh: *static_cast<uint64_t *>(value) = found->reservedHigh; break;
    case hipMemPoolAttrUsedMemCurrent: *static_cast<uint64_t *>(value) = found->used; break;
    case hipMemPoolAttrUsedMemHigh: *static_cast<uint64_t *>(value) = found->usedHigh; break;
    default: return remember(hipErrorInvalidValue);
  }
  return remember(hipSuccess);
}

extern "C" hipError_t hipMemPoolSetAttribute(hipMemPool_t pool, hipMemPoolAttr attribute, void *value) {
  if (!pool || !value) return remember(hipErrorInvalidValue);
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  auto *found = memoryPool(runtime, pool);
  if (!found || found->imports != 0) return remember(hipErrorInvalidValue);
  switch (attribute) {
    case hipMemPoolReuseFollowEventDependencies: found->eventDependencies = *static_cast<int *>(value) != 0; break;
    case hipMemPoolReuseAllowOpportunistic: found->opportunistic = *static_cast<int *>(value) != 0; break;
    case hipMemPoolReuseAllowInternalDependencies: found->internalDependencies = *static_cast<int *>(value) != 0; break;
    case hipMemPoolAttrReleaseThreshold: found->releaseThreshold = *static_cast<uint64_t *>(value); break;
    case hipMemPoolAttrReservedMemHigh:
      if (*static_cast<uint64_t *>(value) != 0) return remember(hipErrorInvalidValue);
      found->reservedHigh = 0;
      break;
    case hipMemPoolAttrUsedMemHigh:
      if (*static_cast<uint64_t *>(value) != 0) return remember(hipErrorInvalidValue);
      found->usedHigh = 0;
      break;
    default: return remember(hipErrorInvalidValue);
  }
  return remember(hipSuccess);
}

static hipError_t allocateStreamMemory(void **pointer, size_t size, int device, hipMemPool_t pool, hipStream_t stream) {
  const auto status = allocateDeviceMemory(pointer, size, device, pool);
  if (status != hipSuccess || !*pointer || !captures.capturing(stream)) return status;
  static std::atomic<uint64_t> serials{0};
  const uint64_t serial = ++serials;
  std::shared_ptr<void> owner(*pointer, [serial](void *held) { (void)releaseDeviceMemory(held, serial); });
  {
    auto &runtime = state();
    std::scoped_lock const guard(runtime.lock);
    auto &allocation = runtime.deviceAllocations.at(*pointer);
    allocation.graphOwner = owner;
    allocation.graphSerial = serial;
  }
  return remember(enqueueCommand(stream, [owner = std::move(owner)] { return int32_t{0}; }));
}

extern "C" hipError_t hipMallocAsync(void **pointer, size_t size, hipStream_t stream) {
  if (!pointer) return remember(hipErrorInvalidValue);
  if (!validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  const int device = streamDevice(stream);
  auto &runtime = state();
  hipMemPool_t pool = nullptr;
  {
    std::scoped_lock const guard(runtime.lock);
    pool = currentMemoryPool(runtime, device);
  }
  return allocateStreamMemory(pointer, size, device, pool, stream);
}

extern "C" hipError_t hipMallocFromPoolAsync(void **pointer, size_t size, hipMemPool_t pool, hipStream_t stream) {
  if (!pointer || !pool) return remember(hipErrorInvalidValue);
  if (!validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  auto &runtime = state();
  int device = -1;
  {
    std::scoped_lock const guard(runtime.lock);
    const auto *found = memoryPool(runtime, pool);
    if (!found || found->imports != 0) return remember(hipErrorInvalidValue);
    device = found->device;
  }
  return allocateStreamMemory(pointer, size, device, pool, stream);
}

extern "C" hipError_t hipFreeAsync(void *pointer, hipStream_t stream) {
  if (!validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  if (captures.capturing(stream)) {
    std::shared_ptr<void> owner;
    {
      auto &runtime = state();
      std::scoped_lock const guard(runtime.lock);
      if (const auto found = runtime.deviceAllocations.find(pointer); found != runtime.deviceAllocations.end())
        owner = found->second.graphOwner.lock();
    }
    if (owner) return remember(enqueueCommand(stream, [owner = std::move(owner)] { return int32_t{0}; }));
  } else {
    auto &runtime = state();
    std::scoped_lock const guard(runtime.lock);
    if (const auto found = runtime.deviceAllocations.find(pointer);
        found != runtime.deviceAllocations.end() && found->second.pool && !found->second.usedReturned)
      if (auto *pool = memoryPool(runtime, found->second.pool)) {
        accountPoolRelease(*pool, found->second.size);
        found->second.usedReturned = true;
      }
  }
  return remember(enqueueCommand(stream, [=] { return hipFree(pointer); }));
}

extern "C" hipError_t hipMemPoolTrimTo(hipMemPool_t pool, size_t minBytesToKeep) {
  if (!pool) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  auto *found = memoryPool(runtime, pool);
  if (!found || found->imports != 0) return remember(hipErrorInvalidValue);
  found->reserved = std::min<uint64_t>(found->reserved, std::max<uint64_t>(found->used, minBytesToKeep));
  return remember(hipSuccess);
}

extern "C" hipError_t hipMemPoolGetAccess(hipMemAccessFlags *flags, hipMemPool_t pool, hipMemLocation *location) {
  if (!flags || !pool || !location) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  const auto *found = memoryPool(runtime, pool);
  if (!found) return remember(hipErrorInvalidValue);
  if (location->type != hipMemLocationTypeDevice || !validDevice(location->id)) return remember(hipErrorInvalidValue);
  if (const auto entry = found->access.find(location->id); entry != found->access.end()) {
    *flags = entry->second;
    return remember(hipSuccess);
  }
  *flags = location->id == found->device ? hipMemAccessFlagsProtReadWrite : hipMemAccessFlagsProtNone;
  return remember(hipSuccess);
}

extern "C" hipError_t hipMemPoolSetAccess(hipMemPool_t pool, const hipMemAccessDesc *descList, size_t count) {
  if (!pool || !descList || count == 0) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  auto *found = memoryPool(runtime, pool);
  if (!found) return remember(hipErrorInvalidValue);
  for (size_t index = 0; index < count; ++index) {
    if (descList[index].flags != hipMemAccessFlagsProtNone && descList[index].flags != hipMemAccessFlagsProtRead
        && descList[index].flags != hipMemAccessFlagsProtReadWrite)
      return remember(hipErrorInvalidValue);
    if (descList[index].location.type != hipMemLocationTypeDevice || !validDevice(descList[index].location.id))
      return remember(hipErrorInvalidValue);
    if (descList[index].location.id != found->device) return remember(hipErrorNotSupported);
  }
  for (size_t index = 0; index < count; ++index) {
    if (descList[index].flags == hipMemAccessFlagsProtNone) return remember(hipErrorInvalidDevice);
    if (descList[index].flags == hipMemAccessFlagsProtReadWrite) found->access[descList[index].location.id] = descList[index].flags;
  }
  return remember(hipSuccess);
}

namespace {

void describeDevice(hipDeviceProp_tR0600 &properties, int device) {
  std::memset(&properties, 0, sizeof(properties));
  const auto model = gemstone::hsa::deviceModel();
  const std::string target = gemstone::hsa::targetArch();
  const std::string archName =
      gemstone::amd_device::targetId(target, gemstone::environment::enabled(gemstone::environment::SystemPagingOn));
  const std::string name = gemstone::amd_device::name(target);
  std::strncpy(properties.name, name.c_str(), sizeof(properties.name) - 1U);
  std::strncpy(properties.gcnArchName, archName.c_str(), sizeof(properties.gcnArchName) - 1U);
  properties.totalGlobalMem = model.globalMemoryBytes;
  properties.sharedMemPerBlock = DeviceSharedMemoryPerBlock;
  properties.sharedMemPerBlockOptin = DeviceSharedMemoryPerBlock;
  properties.regsPerBlock = static_cast<int>(model.registersPerProcessor());
  properties.warpSize = static_cast<int>(gemstone::hsa::waveSize());
  properties.maxThreadsPerBlock = MaxBlockThreads;
  properties.maxThreadsPerMultiProcessor = static_cast<int>(model.threadsPerProcessor());
  properties.maxSharedMemoryPerMultiProcessor = model.groupMemoryPerProcessor();
  properties.regsPerMultiprocessor = static_cast<int>(model.registersPerProcessor());
  properties.maxThreadsDim[0] = MaxBlockThreads;
  properties.maxThreadsDim[1] = MaxBlockThreads;
  properties.maxThreadsDim[2] = MaxBlockThreads;
  properties.maxGridSize[0] = MaxGridDimension;
  properties.maxGridSize[1] = MaxGridDimensionYZ;
  properties.maxGridSize[2] = MaxGridDimensionYZ;
  properties.clockRate = static_cast<int>(model.clockMHz * 1000U);
  properties.memoryClockRate = static_cast<int>(model.memoryClockMHz * 1000U);
  const auto version = gemstone::hsa::targetVersion(target);
  properties.major = static_cast<int>(version.major);
  properties.minor = static_cast<int>(version.minor);
  properties.multiProcessorCount = static_cast<int>(model.processors());
  static std::array<std::array<unsigned, 2>, gemstone::MaximumDeviceCount> hdpFlush{};
  properties.hdpMemFlushCntl = hdpFlush[static_cast<size_t>(device)].data();
  properties.hdpRegFlushCntl = hdpFlush[static_cast<size_t>(device)].data() + 1;
  properties.hostRegisterSupported = 1;
  properties.memoryBusWidth = model.busWidthBits;
  properties.l2CacheSize = model.l2Bytes;
  const auto pci = gemstone::devicePciAddress(static_cast<uint32_t>(device));
  properties.pciDomainID = static_cast<int>(pci.domain);
  properties.pciBusID = static_cast<int>(pci.bus);
  properties.pciDeviceID = static_cast<int>(pci.device);
  properties.cooperativeLaunch = 1;
  properties.unifiedAddressing = 1;
  properties.canMapHostMemory = 1;
  properties.managedMemory = 1;
  properties.hostNativeAtomicSupported = 1;
  properties.concurrentManagedAccess = 1;
  properties.pageableMemoryAccess = gemstone::environment::enabled(gemstone::environment::SystemPagingOn) ? 1 : 0;
  properties.memoryPoolsSupported = 1;
  properties.memoryPoolSupportedHandleTypes = gemstone::platform::shareableSharedMemory() ? hipMemHandleTypePosixFileDescriptor : 0;
  properties.maxBlocksPerMultiProcessor = properties.maxThreadsPerMultiProcessor / properties.warpSize;
  properties.persistingL2CacheMaxSize = properties.l2CacheSize;
  properties.sharedMemPerMultiprocessor = properties.maxSharedMemoryPerMultiProcessor;
}

} // namespace

extern "C" hipError_t hipDeviceGetAttribute(int *value, hipDeviceAttribute_t attribute, int device) {
  if (!environmentAccepted()) return remember(hipErrorNotInitialized);
  if (!value || !validDevice(device)) return remember(hipErrorInvalidValue);
  hipDeviceProp_tR0600 properties;
  describeDevice(properties, device);
  const auto model = gemstone::hsa::deviceModel();
  switch (attribute) {
    case hipDeviceAttributeCanUseStreamWaitValue: *value = 1; break;
    case hipDeviceAttributeFineGrainSupport: *value = 0; break;
    case hipDeviceAttributeHostRegisterSupported: *value = properties.hostRegisterSupported; break;
    case hipDeviceAttributeMaxAvailableVgprsPerThread: *value = static_cast<int>(model.addressableVgprs); break;
    case hipDeviceAttributeHdpMemFlushCntl: std::memcpy(value, &properties.hdpMemFlushCntl, sizeof(unsigned *)); break;
    case hipDeviceAttributeHdpRegFlushCntl: std::memcpy(value, &properties.hdpRegFlushCntl, sizeof(unsigned *)); break;
    case hipDeviceAttributeMaxThreadsPerBlock: *value = properties.maxThreadsPerBlock; break;
    case hipDeviceAttributeMaxBlockDimX: *value = properties.maxThreadsDim[0]; break;
    case hipDeviceAttributeMaxBlockDimY: *value = properties.maxThreadsDim[1]; break;
    case hipDeviceAttributeMaxBlockDimZ: *value = properties.maxThreadsDim[2]; break;
    case hipDeviceAttributeMaxGridDimX: *value = properties.maxGridSize[0]; break;
    case hipDeviceAttributeMaxGridDimY: *value = properties.maxGridSize[1]; break;
    case hipDeviceAttributeMaxGridDimZ: *value = properties.maxGridSize[2]; break;
    case hipDeviceAttributePciDomainId: *value = properties.pciDomainID; break;
    case hipDeviceAttributePciBusId: *value = properties.pciBusID; break;
    case hipDeviceAttributePciDeviceId: *value = properties.pciDeviceID; break;
    case hipDeviceAttributeComputeCapabilityMajor: *value = properties.major; break;
    case hipDeviceAttributeComputeCapabilityMinor: *value = properties.minor; break;
    case hipDeviceAttributeWarpSize: *value = properties.warpSize; break;
    case hipDeviceAttributeClockRate: *value = properties.clockRate; break;
    case hipDeviceAttributeMemoryClockRate: *value = properties.memoryClockRate; break;
    case hipDeviceAttributeMemoryBusWidth: *value = properties.memoryBusWidth; break;
    case hipDeviceAttributeL2CacheSize: *value = properties.l2CacheSize; break;
    case hipDeviceAttributeMultiprocessorCount: *value = properties.multiProcessorCount; break;
    case hipDeviceAttributeMaxThreadsPerMultiProcessor: *value = properties.maxThreadsPerMultiProcessor; break;
    case hipDeviceAttributeMaxRegistersPerBlock: *value = properties.regsPerBlock; break;
    case hipDeviceAttributeMaxRegistersPerMultiprocessor: *value = properties.regsPerMultiprocessor; break;
    case hipDeviceAttributeMaxSharedMemoryPerBlock: *value = static_cast<int>(properties.sharedMemPerBlock); break;
    case hipDeviceAttributeSharedMemPerBlockOptin: *value = static_cast<int>(properties.sharedMemPerBlockOptin); break;
    case hipDeviceAttributeMaxSharedMemoryPerMultiprocessor: *value = static_cast<int>(properties.maxSharedMemoryPerMultiProcessor); break;
    case hipDeviceAttributeTotalGlobalMem:
      *value = static_cast<int>(std::min<size_t>(properties.totalGlobalMem, std::numeric_limits<int>::max()));
      break;
    case hipDeviceAttributeUnifiedAddressing: *value = properties.unifiedAddressing; break;
    case hipDeviceAttributeCanMapHostMemory: *value = properties.canMapHostMemory; break;
    case hipDeviceAttributeHostNativeAtomicSupported: *value = properties.hostNativeAtomicSupported; break;
    case hipDeviceAttributeConcurrentManagedAccess: *value = properties.concurrentManagedAccess; break;
    case hipDeviceAttributeManagedMemory: *value = properties.managedMemory; break;
    case hipDeviceAttributeCooperativeLaunch: *value = properties.cooperativeLaunch; break;
    case hipDeviceAttributePageableMemoryAccess: *value = properties.pageableMemoryAccess; break;
    case hipDeviceAttributeWallClockRate: *value = static_cast<int>(gemstone::hsa::TimestampHz / 1000U); break;
    case hipDeviceAttributeImageSupport: *value = model.imageInstructions ? 1 : 0; break;
    case hipDeviceAttributeMaxTexture2DGather: *value = model.imageGatherLod ? MaxTexture2DGatherDimension : 0; break;
    case hipDeviceAttributeVirtualMemoryManagementSupported: *value = 1; break;
    case hipDeviceAttributeMemoryPoolsSupported: *value = properties.memoryPoolsSupported; break;
    case hipDeviceAttributeMemoryPoolSupportedHandleTypes: *value = static_cast<int>(properties.memoryPoolSupportedHandleTypes); break;
    case hipDeviceAttributeAccessPolicyMaxWindowSize: *value = properties.accessPolicyMaxWindowSize; break;
    case hipDeviceAttributeAsicRevision: *value = properties.asicRevision; break;
    case hipDeviceAttributeAsyncEngineCount: *value = properties.asyncEngineCount; break;
    case hipDeviceAttributeCanUseHostPointerForRegisteredMem: *value = properties.canUseHostPointerForRegisteredMem; break;
    case hipDeviceAttributeComputeMode: *value = properties.computeMode; break;
    case hipDeviceAttributeComputePreemptionSupported: *value = properties.computePreemptionSupported; break;
    case hipDeviceAttributeConcurrentKernels: *value = properties.concurrentKernels; break;
    case hipDeviceAttributeCooperativeMultiDeviceLaunch: *value = properties.cooperativeMultiDeviceLaunch; break;
    case hipDeviceAttributeCooperativeMultiDeviceUnmatchedFunc: *value = properties.cooperativeMultiDeviceUnmatchedFunc; break;
    case hipDeviceAttributeCooperativeMultiDeviceUnmatchedGridDim: *value = properties.cooperativeMultiDeviceUnmatchedGridDim; break;
    case hipDeviceAttributeCooperativeMultiDeviceUnmatchedBlockDim: *value = properties.cooperativeMultiDeviceUnmatchedBlockDim; break;
    case hipDeviceAttributeCooperativeMultiDeviceUnmatchedSharedMem: *value = properties.cooperativeMultiDeviceUnmatchedSharedMem; break;
    case hipDeviceAttributeDeviceOverlap: *value = properties.asyncEngineCount > 0 ? 1 : 0; break;
    case hipDeviceAttributeDirectManagedMemAccessFromHost: *value = properties.directManagedMemAccessFromHost; break;
    case hipDeviceAttributeEccEnabled: *value = properties.ECCEnabled; break;
    case hipDeviceAttributeGlobalL1CacheSupported: *value = properties.globalL1CacheSupported; break;
    case hipDeviceAttributeIntegrated: *value = properties.integrated; break;
    case hipDeviceAttributeIsLargeBar: *value = properties.isLargeBar; break;
    case hipDeviceAttributeIsMultiGpuBoard: *value = properties.isMultiGpuBoard; break;
    case hipDeviceAttributeKernelExecTimeout: *value = properties.kernelExecTimeoutEnabled; break;
    case hipDeviceAttributeLocalL1CacheSupported: *value = properties.localL1CacheSupported; break;
    case hipDeviceAttributeLuidDeviceNodeMask: *value = static_cast<int>(properties.luidDeviceNodeMask); break;
    case hipDeviceAttributeMaxBlocksPerMultiProcessor: *value = properties.maxBlocksPerMultiProcessor; break;
    case hipDeviceAttributeMaxPitch: *value = static_cast<int>(properties.memPitch); break;
    case hipDeviceAttributeMaxSurface1D: *value = properties.maxSurface1D; break;
    case hipDeviceAttributeMaxTexture1DLinear: *value = properties.maxTexture1DLinear; break;
    case hipDeviceAttributeMaxTexture1DMipmap: *value = properties.maxTexture1DMipmap; break;
    case hipDeviceAttributeMaxTexture1DWidth: *value = properties.maxTexture1D; break;
    case hipDeviceAttributeMaxTexture2DHeight: *value = properties.maxTexture2D[1]; break;
    case hipDeviceAttributeMaxTexture2DWidth: *value = properties.maxTexture2D[0]; break;
    case hipDeviceAttributeMaxTexture3DDepth: *value = properties.maxTexture3D[2]; break;
    case hipDeviceAttributeMaxTexture3DHeight: *value = properties.maxTexture3D[1]; break;
    case hipDeviceAttributeMaxTexture3DWidth: *value = properties.maxTexture3D[0]; break;
    case hipDeviceAttributeMaxTextureCubemap: *value = properties.maxTextureCubemap; break;
    case hipDeviceAttributeMultiGpuBoardGroupID: *value = properties.multiGpuBoardGroupID; break;
    case hipDeviceAttributePageableMemoryAccessUsesHostPageTables: *value = properties.pageableMemoryAccessUsesHostPageTables; break;
    case hipDeviceAttributePersistingL2CacheMaxSize: *value = properties.persistingL2CacheMaxSize; break;
    case hipDeviceAttributeReservedSharedMemPerBlock: *value = static_cast<int>(properties.reservedSharedMemPerBlock); break;
    case hipDeviceAttributeSharedMemPerMultiprocessor: *value = static_cast<int>(properties.sharedMemPerMultiprocessor); break;
    case hipDeviceAttributeStreamPrioritiesSupported: *value = properties.streamPrioritiesSupported; break;
    case hipDeviceAttributeSurfaceAlignment: *value = static_cast<int>(properties.surfaceAlignment); break;
    case hipDeviceAttributeTextureAlignment: *value = static_cast<int>(properties.textureAlignment); break;
    case hipDeviceAttributeTexturePitchAlignment: *value = static_cast<int>(properties.texturePitchAlignment); break;
    case hipDeviceAttributeTotalConstantMemory: *value = static_cast<int>(properties.totalConstMem); break;
    case hipDeviceAttributePhysicalMultiProcessorCount: *value = static_cast<int>(model.computeUnits); break;
    case hipDeviceAttributeNumberOfXccs: *value = 1; break;
    case hipDeviceAttributePciChipId: {
      const auto preset = gemstone::amd_device::preset();
      *value = preset && preset->pci ? preset->pci->deviceId : 0;
      break;
    }
    default: return remember(hipErrorInvalidValue);
  }
  return remember(hipSuccess);
}

extern "C" hipError_t hipGetDevicePropertiesR0600(hipDeviceProp_tR0600 *properties, int device) {
  if (!environmentAccepted()) return remember(hipErrorNotInitialized);
  if (!properties || !validDevice(device)) return remember(hipErrorInvalidValue);
  describeDevice(*properties, device);
  return remember(hipSuccess);
}

// The unversioned entry point uses the older 792-byte hipDeviceProp_t ABI.
// Its field offsets differ from hipDeviceProp_tR0600, so forwarding directly
// to the versioned implementation would corrupt the caller's properties. The
// pinned headers alias hipDeviceProp_t to hipDeviceProp_tR0600, so the legacy
// layout is reproduced here by explicit offset and pinned by the tests.
namespace legacy_properties {
constexpr size_t Name = 0;
constexpr size_t NameSize = 256;
constexpr size_t TotalGlobalMem = 256;
constexpr size_t SharedMemPerBlock = 264;
constexpr size_t WarpSize = 276;
constexpr size_t MaxThreadsPerBlock = 280;
constexpr size_t MaxThreadsDim = 284;
constexpr size_t MaxGridSize = 296;
constexpr size_t Major = 328;
constexpr size_t Minor = 332;
constexpr size_t MultiProcessorCount = 336;
constexpr size_t Arch = 356;
constexpr size_t MaxSharedMemoryPerMultiProcessor = 376;
constexpr size_t GcnArch = 392;
constexpr size_t ArchName = 396;
constexpr size_t CooperativeLaunch = 656;
constexpr size_t ManagedMemory = 772;
constexpr size_t ConcurrentManagedAccess = 780;
constexpr size_t PageableMemoryAccess = 784;
constexpr size_t Size = 792;
static_assert(Name + NameSize <= TotalGlobalMem, "legacy name overlaps totalGlobalMem");
static_assert(MaxGridSize + (3 * sizeof(int)) <= Major, "legacy layout overlap");
static_assert(MaxSharedMemoryPerMultiProcessor + sizeof(size_t) <= GcnArch, "legacy layout overlap");
static_assert(ArchName + 256 <= CooperativeLaunch, "legacy layout overlap");
static_assert(PageableMemoryAccess + sizeof(int) <= Size, "legacy layout out of bounds");
} // namespace legacy_properties

#undef hipGetDeviceProperties
extern "C" GEMSTONE_PUBLIC_API hipError_t hipGetDeviceProperties(void *properties, int device) {
  using namespace legacy_properties;
  if (!environmentAccepted()) return remember(hipErrorNotInitialized);
  if (!properties || !validDevice(device)) return remember(hipErrorInvalidValue);
  if (sizeof(size_t) != 8) return remember(hipErrorNotSupported);
  auto *bytes = static_cast<unsigned char *>(properties);
  std::memset(bytes, 0, Size);
  const auto model = gemstone::hsa::deviceModel();
  const std::string target = gemstone::hsa::targetArch();
  const std::string archName =
      gemstone::amd_device::targetId(target, gemstone::environment::enabled(gemstone::environment::SystemPagingOn));
  const std::string name = gemstone::amd_device::name(target);
  std::strncpy(reinterpret_cast<char *>(bytes + Name), name.c_str(), NameSize - 1);
  std::strncpy(reinterpret_cast<char *>(bytes + ArchName), archName.c_str(), 255);
  const auto write = [bytes](size_t offset, auto value) { std::memcpy(bytes + offset, &value, sizeof(value)); };
  write(TotalGlobalMem, model.globalMemoryBytes);
  write(SharedMemPerBlock, DeviceSharedMemoryPerBlock);
  write(WarpSize, static_cast<int>(gemstone::hsa::waveSize()));
  write(MaxThreadsPerBlock, int(MaxBlockThreads));
  for (size_t axis = 0; axis < 3; ++axis) {
    write(MaxThreadsDim + (axis * sizeof(int)), int(MaxBlockThreads));
    write(MaxGridSize + (axis * sizeof(int)), int(axis == 0 ? MaxGridDimension : MaxGridDimensionYZ));
  }
  const auto version = gemstone::hsa::targetVersion(target);
  write(Major, int(version.major));
  write(Minor, int(version.minor));
  write(MultiProcessorCount, int(model.processors()));
  write(Arch, uint32_t((1U << 5) | (1U << 7))); // global int64 atomics and doubles
  write(MaxSharedMemoryPerMultiProcessor, model.groupMemoryPerProcessor());
  write(GcnArch, int((version.major * 100) + (version.minor * 10) + version.stepping));
  write(CooperativeLaunch, 1);
  write(ManagedMemory, 1);
  write(ConcurrentManagedAccess, 1);
  write(PageableMemoryAccess, (gemstone::environment::enabled(gemstone::environment::SystemPagingOn) ? 1 : 0));
  return remember(hipSuccess);
}

static hipError_t allocateDeviceMemory(void **pointer, size_t size, int device, hipMemPool_t poolHandle) {
  if (!pointer) return remember(hipErrorInvalidValue);
  if (size == 0) {
    *pointer = nullptr;
    return remember(hipSuccess);
  }
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  const hsa_status_t status = hsa_memory_allocate(gpuRegion(device), size, pointer);
  if (traceHip("allocations"))
    std::fprintf(stderr, "Gemstone HIP malloc size=%zu status=%d pointer=%p\n", size, static_cast<int>(status),
                 !pointer ? nullptr : *pointer);
  if (status == HSA_STATUS_SUCCESS) {
    auto &runtime = state();
    std::scoped_lock const guard(runtime.lock);
    markDeviceActive(device);
    runtime.deviceAllocations.emplace(*pointer, DeviceAllocation{.size = size, .device = device, .pool = poolHandle, .graphOwner = {}});
    if (poolHandle)
      if (auto *pool = memoryPool(runtime, poolHandle)) accountPoolAllocation(*pool, size);
    for (int peer = 0; validDevice(peer); ++peer)
      if (peer != device && runtime.peers.enabled(static_cast<uint32_t>(peer), static_cast<uint32_t>(device))) {
        const hsa_agent_t agent = gpuAgent(peer);
        (void)hsa_amd_agents_allow_access(1, &agent, nullptr, *pointer);
      }
  }
  return remember(mapHsa(status));
}

extern "C" hipError_t hipMalloc(void **pointer, size_t size) {
  if (!pointer) return remember(hipErrorInvalidValue);
  if (size == 0) {
    *pointer = nullptr;
    return remember(hipSuccess);
  }
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  return allocateDeviceMemory(pointer, size, currentDevice, nullptr);
}

extern "C" hipError_t hipMallocPitch(void **pointer, size_t *pitch, size_t width, size_t height) {
  if (!pointer || !pitch) return remember(hipErrorInvalidValue);
  constexpr size_t alignment = 256;
  if (width > std::numeric_limits<size_t>::max() - (alignment - 1)) return remember(hipErrorInvalidValue);
  const size_t aligned = (width + alignment - 1) / alignment * alignment;
  if (height != 0 && aligned > std::numeric_limits<size_t>::max() / height) return remember(hipErrorInvalidValue);
  if (const auto status = hipMalloc(pointer, aligned * height); status != hipSuccess) return status;
  *pitch = aligned;
  return remember(hipSuccess);
}

extern "C" hipError_t hipMalloc3D(hipPitchedPtr *pitchedDevPtr, hipExtent extent) {
  if (!pitchedDevPtr) return remember(hipErrorInvalidValue);
  if (extent.depth != 0 && extent.height > std::numeric_limits<size_t>::max() / extent.depth) return remember(hipErrorInvalidValue);
  size_t pitch = 0;
  if (const auto status = hipMallocPitch(&pitchedDevPtr->ptr, &pitch, extent.width, extent.height * extent.depth); status != hipSuccess)
    return status;
  pitchedDevPtr->pitch = pitch;
  pitchedDevPtr->xsize = extent.width;
  pitchedDevPtr->ysize = extent.height;
  return remember(hipSuccess);
}

extern "C" hipError_t hipExtMallocWithFlags(void **pointer, size_t sizeBytes, unsigned int flags) {
  switch (flags) {
    case hipDeviceMallocDefault:
    case hipDeviceMallocFinegrained:
    case hipMallocSignalMemory: return hipMalloc(pointer, sizeBytes);
    default: return remember(hipErrorInvalidValue);
  }
}

namespace {
std::optional<hipError_t> hipGraphMemoryFree(void *pointer);
}

extern "C" hipError_t hipFree(void *pointer) {
  if (const auto pending = waitCommands(); pending != hipSuccess) return remember(pending);
  if (const auto graph = hipGraphMemoryFree(pointer)) return remember(*graph);
  return releaseDeviceMemory(pointer);
}

static std::optional<hipError_t> releaseImportedBlock(void *pointer, bool ipc) {
  auto &runtime = state();
  {
    std::scoped_lock const guard(runtime.lock);
    const auto found = runtime.importedBlocks.find(pointer);
    if (found == runtime.importedBlocks.end()) return std::nullopt;
    if ((found->second.pool == nullptr) != ipc) return hipErrorInvalidValue;
    if (found->second.references > 1) {
      --found->second.references;
      return hipSuccess;
    }
  }
  if (const auto status = hsa_amd_ipc_memory_detach(pointer); status != HSA_STATUS_SUCCESS) return mapHsa(status);
  std::scoped_lock const guard(runtime.lock);
  runtime.importedBlocks.erase(pointer);
  runtime.deviceAllocations.erase(pointer);
  return hipSuccess;
}

static hipError_t releaseDeviceMemory(void *pointer, uint64_t graphSerial) {
  if (!pointer) return remember(hipSuccess);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  if (graphSerial != 0) {
    auto &runtime = state();
    std::scoped_lock const guard(runtime.lock);
    const auto found = runtime.deviceAllocations.find(pointer);
    if (found == runtime.deviceAllocations.end() || found->second.graphSerial != graphSerial) return remember(hipSuccess);
  }
  if (const auto imported = releaseImportedBlock(pointer, false)) return remember(*imported);
  if (const auto external = releaseExternalBuffer(pointer)) return remember(*external);
  const hsa_status_t status = hsa_memory_free(pointer);
  if (status == HSA_STATUS_ERROR_INVALID_ALLOCATION) return releaseHost(pointer);
  if (status == HSA_STATUS_SUCCESS) {
    auto &runtime = state();
    std::scoped_lock const guard(runtime.lock);
    runtime.managedAllocations.erase(pointer);
    const auto found = runtime.deviceAllocations.find(pointer);
    if (found != runtime.deviceAllocations.end()) {
      if (found->second.pool && !found->second.usedReturned)
        if (auto *pool = memoryPool(runtime, found->second.pool)) accountPoolRelease(*pool, found->second.size);
      runtime.deviceAllocations.erase(found);
    }
  }
  return remember(mapHsa(status));
}

static uint64_t ipcProcess() {
  static const uint64_t identity = std::random_device{}();
  return identity;
}

template <class Allocations> static auto containingAllocation(Allocations &allocations, const void *pointer) {
  const auto address = reinterpret_cast<uintptr_t>(pointer);
  return std::find_if(allocations.begin(), allocations.end(),
                      [address](const auto &entry) { return address - reinterpret_cast<uintptr_t>(entry.first) < entry.second.size; });
}

extern "C" hipError_t hipIpcGetMemHandle(hipIpcMemHandle_t *handle, void *pointer) {
  if (!handle || !pointer) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  IpcMemHandle exported{.process = ipcProcess()};
  void *base = nullptr;
  {
    auto &runtime = state();
    std::scoped_lock const guard(runtime.lock);
    const auto found = containingAllocation(runtime.deviceAllocations, pointer);
    if (found == runtime.deviceAllocations.end()) return remember(hipErrorInvalidValue);
    base = found->first;
    exported.size = found->second.size;
  }
  exported.offset = static_cast<uint64_t>(static_cast<uint8_t *>(pointer) - static_cast<uint8_t *>(base));
  if (const auto status = hsa_amd_ipc_memory_create(base, exported.size, &exported.memory); status != HSA_STATUS_SUCCESS)
    return remember(mapHsa(status));
  std::memset(handle, 0, sizeof(*handle));
  std::memcpy(handle->reserved, &exported, sizeof(exported));
  return remember(hipSuccess);
}

extern "C" hipError_t hipIpcOpenMemHandle(void **pointer, hipIpcMemHandle_t handle, unsigned int flags) {
  if (!pointer || flags != hipIpcMemLazyEnablePeerAccess) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  IpcMemHandle exported;
  std::memcpy(&exported, handle.reserved, sizeof(exported));
  if (exported.offset >= exported.size) return remember(hipErrorInvalidValue);
  if (exported.process == ipcProcess()) return remember(hipErrorInvalidContext);
  PoolExportKey key;
  std::memcpy(key.data(), exported.memory.handle, key.size());
  void *base = nullptr;
  if (attachBlock(nullptr, key, exported.size, currentDevice, &base) != HSA_STATUS_SUCCESS) return remember(hipErrorInvalidDevicePointer);
  *pointer = static_cast<uint8_t *>(base) + exported.offset;
  return remember(hipSuccess);
}

extern "C" hipError_t hipIpcCloseMemHandle(void *pointer) {
  if (const auto pending = waitCommands(); pending != hipSuccess) return remember(pending);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  void *base = nullptr;
  {
    auto &runtime = state();
    std::scoped_lock const guard(runtime.lock);
    const auto found = containingAllocation(runtime.deviceAllocations, pointer);
    if (found != runtime.deviceAllocations.end()) base = found->first;
  }
  return remember(releaseImportedBlock(base, true).value_or(hipErrorInvalidValue));
}

namespace {

bool plainHost(const void *pointer) {
  hsa_amd_pointer_info_t info{};
  info.size = sizeof(info);
  if (hsa_amd_pointer_info(pointer, &info, nullptr, nullptr, nullptr) == HSA_STATUS_SUCCESS && info.type != HSA_EXT_POINTER_TYPE_UNKNOWN)
    return false;
  std::scoped_lock const guard(state().lock);
  return !state().hostRegistrations.find(reinterpret_cast<uintptr_t>(pointer));
}

bool directionWithoutAllocation(const void *destination, const void *source, size_t size, hipMemcpyKind kind) {
  const bool deviceSided = kind == hipMemcpyHostToDevice || kind == hipMemcpyDeviceToHost || kind == hipMemcpyDeviceToDevice;
  return size != 0 && deviceSided && ensureInitialised() && plainHost(destination) && plainHost(source);
}

} // namespace

extern "C" hipError_t hipMemcpy(void *destination, const void *source, size_t size, hipMemcpyKind kind) {
  if (const auto pending = waitCommands(); pending != hipSuccess) return remember(pending);
  if (size == 0) return remember(hipSuccess);
  if (!destination || !source || directionWithoutAllocation(destination, source, size, kind)) return remember(hipErrorInvalidValue);
  if (kind == hipMemcpyHostToHost && !ensureInitialised()) {
    std::memmove(destination, source, size);
    return remember(hipSuccess);
  }
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  const hsa_status_t status = hsa_memory_copy(destination, source, size);
  return remember(mapHsa(status));
}

static hipError_t copySymbol(const void *symbol, const void *source, size_t size, size_t offset) {
  if (const auto pending = waitCommands(); pending != hipSuccess) return remember(pending);
  if ((!symbol || !source) && size != 0) return remember(hipErrorInvalidValue);
  std::shared_ptr<Module> module;
  std::string deviceName;
  {
    std::scoped_lock const guard(state().lock);
    const auto found = state().variables.find(symbol);
    if (found == state().variables.end() || offset > found->second.size || size > found->second.size - offset)
      return remember(hipErrorInvalidSymbol);
    if (size != 0) std::memcpy(static_cast<unsigned char *>(found->second.host) + offset, source, size);
    module = found->second.module;
    deviceName = found->second.deviceName;
  }
  if (!ensureModuleLoaded(module, currentDevice)) return remember(hipErrorInvalidImage);
  hsa_executable_t executable{};
  {
    std::scoped_lock const guard(module->lock);
    executable = module->instances[static_cast<size_t>(currentDevice)].executable;
  }
  if (executable.handle == 0) return remember(hipErrorInvalidSymbol);
  const hsa_status_t status = gemstone_hsa_executable_write_global(executable, deviceName.c_str(), source, size, offset);
  return remember(mapHsa(status));
}

static hipError_t deviceVariable(const void *symbol, void **address, size_t *size) {
  std::shared_ptr<Module> module;
  std::string deviceName;
  {
    std::scoped_lock const guard(state().lock);
    const auto found = state().variables.find(symbol);
    if (found == state().variables.end()) return hipErrorInvalidSymbol;
    module = found->second.module;
    deviceName = found->second.deviceName;
    *size = found->second.size;
  }
  if (!ensureInitialised()) return hipErrorNoDevice;
  if (!ensureModuleLoaded(module, currentDevice)) return hipErrorInvalidImage;
  hsa_executable_t executable{};
  {
    std::scoped_lock const guard(module->lock);
    executable = module->instances[static_cast<size_t>(currentDevice)].executable;
  }
  hsa_executable_symbol_t variable{};
  const hsa_agent_t agent = gpuAgent(currentDevice);
  if (hsa_executable_get_symbol_by_name(executable, deviceName.c_str(), &agent, &variable) != HSA_STATUS_SUCCESS)
    return hipErrorInvalidSymbol;
  uint64_t value = 0;
  if (hsa_executable_symbol_get_info(variable, HSA_EXECUTABLE_SYMBOL_INFO_VARIABLE_ADDRESS, &value) != HSA_STATUS_SUCCESS)
    return hipErrorInvalidSymbol;
  *address = reinterpret_cast<void *>(value);
  return hipSuccess;
}

static hipError_t symbolSource(const void *symbol, size_t size, size_t offset, const void *&source) {
  if (!symbol && size != 0) return hipErrorInvalidValue;
  void *address = nullptr;
  size_t variableSize = 0;
  if (const auto error = deviceVariable(symbol, &address, &variableSize); error != hipSuccess) return error;
  if (offset > variableSize || size > variableSize - offset) return hipErrorInvalidSymbol;
  source = static_cast<const unsigned char *>(address) + offset;
  return hipSuccess;
}

extern "C" hipError_t hipGetSymbolAddress(void **address, const void *symbol) {
  if (!address || !symbol) return remember(hipErrorInvalidValue);
  void *device = nullptr;
  size_t size = 0;
  if (const auto error = deviceVariable(symbol, &device, &size); error != hipSuccess) return remember(error);
  *address = device;
  return remember(hipSuccess);
}

extern "C" hipError_t hipGetSymbolSize(size_t *size, const void *symbol) {
  if (!size || !symbol) return remember(hipErrorInvalidValue);
  std::scoped_lock const guard(state().lock);
  const auto found = state().variables.find(symbol);
  if (found == state().variables.end()) return remember(hipErrorInvalidSymbol);
  *size = found->second.size;
  return remember(hipSuccess);
}

extern "C" hipError_t hipMemcpyToSymbol(const void *symbol, const void *source, size_t size, size_t offset, hipMemcpyKind) {
  return copySymbol(symbol, source, size, offset);
}

extern "C" hipError_t hipMemcpyFromSymbol(void *destination, const void *symbol, size_t size, size_t offset, hipMemcpyKind kind) {
  const void *source = nullptr;
  if (const auto error = symbolSource(symbol, size, offset, source); error != hipSuccess) return remember(error);
  return hipMemcpy(destination, source, size, kind);
}

namespace {

bool deviceMemory(const void *pointer) {
  hsa_amd_pointer_info_t info{};
  info.size = sizeof(info);
  if (hsa_amd_pointer_info(pointer, &info, nullptr, nullptr, nullptr) != HSA_STATUS_SUCCESS) return false;
  if (info.type == HSA_EXT_POINTER_TYPE_UNKNOWN) return false;
  hsa_device_type_t owner{};
  return hsa_agent_get_info(info.agentOwner, HSA_AGENT_INFO_DEVICE, &owner) == HSA_STATUS_SUCCESS && owner != HSA_DEVICE_TYPE_CPU;
}

bool pageableHost(const void *pointer, size_t size) {
  if (deviceMemory(pointer)) return false;
  std::scoped_lock const guard(state().lock);
  return !state().hostRegistrations.find(reinterpret_cast<uintptr_t>(pointer), size);
}

bool synchronousCopy(hipMemcpyKind kind, const void *destination, const void *source, size_t size) {
  if (kind == hipMemcpyHostToHost) return true;
  if (kind == hipMemcpyDefault && !deviceMemory(source) && !deviceMemory(destination)) return true;
  const auto fromDevice = kind == hipMemcpyDeviceToHost || (kind == hipMemcpyDefault && deviceMemory(source));
  return fromDevice && pageableHost(destination, size);
}

bool streamDeferred(hipStream_t stream) { return gemstone::graph::recordSink || captures.capturing(stream); }

hipError_t awaitHostCopy(hipStream_t stream, hipError_t queued, bool synchronous) {
  if (queued != hipSuccess || !synchronous || streamDeferred(stream)) return remember(queued);
  return hipStreamSynchronize(stream);
}

std::optional<std::shared_ptr<const void>> linearSource(const void *source, size_t size, bool consume) {
  if (!consume || !source || size == 0 || !plainHost(source)) return std::shared_ptr<const void>{std::shared_ptr<void>{}, source};
  try {
    const auto *const first = static_cast<const uint8_t *>(source);
    const auto staged = std::make_shared<const std::vector<uint8_t>>(first, first + size);
    return std::shared_ptr<const void>{staged, staged->data()};
  } catch (...) {
    return std::nullopt;
  }
}

} // namespace

extern "C" hipError_t hipMemcpyToSymbolAsync(const void *symbol, const void *source, size_t size, size_t offset, hipMemcpyKind kind,
                                             hipStream_t stream) {
  if (!validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  const auto from = linearSource(source, size, !streamDeferred(stream));
  if (!from) return remember(hipErrorOutOfMemory);
  return remember(enqueueCommand(stream, [=, bytes = *from] { return hipMemcpyToSymbol(symbol, bytes.get(), size, offset, kind); }));
}

extern "C" hipError_t hipMemcpyFromSymbolAsync(void *destination, const void *symbol, size_t size, size_t offset, hipMemcpyKind kind,
                                               hipStream_t stream) {
  if (!validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  const auto queued = enqueueCommand(stream, [=] { return hipMemcpyFromSymbol(destination, symbol, size, offset, kind); });
  return awaitHostCopy(stream, queued, pageableHost(destination, size));
}

extern "C" hipError_t hipMemcpyAsync(void *destination, const void *source, size_t size, hipMemcpyKind kind, hipStream_t stream) {
  if (!validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  if (directionWithoutAllocation(destination, source, size, kind)) return remember(hipErrorInvalidValue);
  const bool synchronous = synchronousCopy(kind, destination, source, size);
  const auto from = linearSource(source, size, !synchronous && !streamDeferred(stream));
  if (!from) return remember(hipErrorOutOfMemory);
  const auto queued = enqueueCommand(
      stream, [=, bytes = *from] { return hipMemcpy(destination, bytes.get(), size, kind); }, gemstone::graph::Kind::Memcpy,
      MemcpyNodeParameters{.destination = destination, .source = source, .bytes = size});
  return awaitHostCopy(stream, queued, synchronous);
}
namespace {

/** `slices` slices of `rows` rows of `width` bytes between pitched layouts, as one copy rather than one per row. */
hipError_t copyPitched(void *destination, size_t destinationPitch, size_t destinationSlicePitch, const void *source, size_t sourcePitch,
                       size_t sourceSlicePitch, size_t width, size_t rows, size_t slices, hipMemcpyKind kind) {
  if (const auto pending = waitCommands(); pending != hipSuccess) return pending;
  if (width == 0 || rows == 0 || slices == 0) return hipSuccess;
  if (!destination || !source) return hipErrorInvalidValue;
  if (kind == hipMemcpyHostToHost) {
    for (size_t z = 0; z < slices; ++z)
      for (size_t y = 0; y < rows; ++y)
        std::memmove(static_cast<unsigned char *>(destination) + (z * destinationSlicePitch) + (y * destinationPitch),
                     static_cast<const unsigned char *>(source) + (z * sourceSlicePitch) + (y * sourcePitch), width);
    return hipSuccess;
  }
  if (!ensureInitialised()) return hipErrorNoDevice;
  const auto status = gemstone_hsa_memory_copy_pitched(destination, destinationPitch, destinationSlicePitch, source, sourcePitch,
                                                       sourceSlicePitch, width, rows, slices);
  return status == HSA_STATUS_ERROR_INVALID_ALLOCATION ? hipErrorInvalidValue : mapHsa(status);
}

} // namespace

extern "C" hipError_t hipMemcpy2D(void *destination, size_t destinationPitch, const void *source, size_t sourcePitch, size_t width,
                                  size_t height, hipMemcpyKind kind) {
  return remember(copyPitched(destination, destinationPitch, 0, source, sourcePitch, 0, width, height, 1, kind));
}
extern "C" hipError_t hipMemcpy2DAsync(void *destination, size_t destinationPitch, const void *source, size_t sourcePitch, size_t width,
                                       size_t height, hipMemcpyKind kind, hipStream_t stream) {
  if (!validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  const auto queued = enqueueCommand(
      stream, [=] { return hipMemcpy2D(destination, destinationPitch, source, sourcePitch, width, height, kind); },
      gemstone::graph::Kind::Memcpy, MemcpyNodeParameters{.destination = destination, .source = source, .bytes = width * height});
  const auto span = height == 0 ? 0 : (destinationPitch * (height - 1)) + width;
  return awaitHostCopy(stream, queued, synchronousCopy(kind, destination, source, span));
}
extern "C" hipError_t hipMemcpyWithStream(void *destination, const void *source, size_t size, hipMemcpyKind kind, hipStream_t stream) {
  return validStream(stream) ? hipMemcpy(destination, source, size, kind) : remember(hipErrorInvalidResourceHandle);
}
extern "C" hipError_t hipMemcpyHtoD(hipDeviceptr_t destination, const void *source, size_t size) {
  return hipMemcpy(reinterpret_cast<void *>(destination), source, size, hipMemcpyHostToDevice);
}
extern "C" hipError_t hipMemcpyDtoH(void *destination, hipDeviceptr_t source, size_t size) {
  return hipMemcpy(destination, reinterpret_cast<const void *>(source), size, hipMemcpyDeviceToHost);
}
extern "C" hipError_t hipMemcpyDtoD(hipDeviceptr_t destination, hipDeviceptr_t source, size_t size) {
  return hipMemcpy(reinterpret_cast<void *>(destination), reinterpret_cast<const void *>(source), size, hipMemcpyDeviceToDevice);
}
extern "C" hipError_t hipMemcpyHtoDAsync(hipDeviceptr_t destination, const void *source, size_t size, hipStream_t stream) {
  if (!validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  if (size != 0 && (!destination || !source)) return remember(hipErrorInvalidValue);
  return hipMemcpyAsync(reinterpret_cast<void *>(destination), source, size, hipMemcpyHostToDevice, stream);
}
extern "C" hipError_t hipMemcpyDtoHAsync(void *destination, hipDeviceptr_t source, size_t size, hipStream_t stream) {
  return validStream(stream) ? hipMemcpyDtoH(destination, source, size) : remember(hipErrorInvalidResourceHandle);
}
extern "C" hipError_t hipMemcpyDtoDAsync(hipDeviceptr_t destination, hipDeviceptr_t source, size_t size, hipStream_t stream) {
  return validStream(stream) ? hipMemcpyDtoD(destination, source, size) : remember(hipErrorInvalidResourceHandle);
}

extern "C" hipError_t hipMallocManaged(void **pointer, size_t size, unsigned int) {
  if (!pointer) return remember(hipErrorInvalidValue);
  *pointer = nullptr;
  if (size == 0) return remember(hipSuccess);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  hsa_agent_t cpu{};
  hsa_region_t region{};
  if (hsa_iterate_agents(findAgent<HSA_DEVICE_TYPE_CPU>, &cpu) != HSA_STATUS_INFO_BREAK
      || hsa_agent_iterate_regions(cpu, findRegion<HSA_REGION_GLOBAL_FLAG_FINE_GRAINED>, &region) != HSA_STATUS_INFO_BREAK)
    return remember(hipErrorNoDevice);
  const auto status = hsa_memory_allocate(region, size, pointer);
  if (status != HSA_STATUS_SUCCESS) return remember(mapHsa(status));
  try {
    std::scoped_lock const guard(state().lock);
    state().deviceAllocations.emplace(*pointer, DeviceAllocation{.size = size, .device = currentDevice, .graphOwner = {}});
    state().managedAllocations.emplace(*pointer, size);
  } catch (...) {
    (void)hipFree(*pointer);
    *pointer = nullptr;
    return remember(hipErrorOutOfMemory);
  }
  return remember(hipSuccess);
}

extern "C" hipError_t hipMemAdvise(const void *pointer, size_t size, hipMemoryAdvise advice, int device) {
  if ((!pointer && size != 0) || !validDevice(device)) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);

  // HIP's StdPar allocator obtains ordinary host pages and then marks them
  // as device-accessible with SetAccessedBy.  The emulator must register
  // those pages with the HSA facade before an AQL dispatch can resolve the
  // pointer.  The matching unset advice is issued before the allocator
  // returns the pages to libc; deregister it first so the facade never keeps
  // a dangling host allocation.
  switch (advice) {
    case hipMemAdviseSetAccessedBy: {
      if (!pointer || size == 0) return remember(hipErrorInvalidValue);
      const hsa_status_t status = hsa_memory_register(gemstone::apiAddress(pointer), size);
      return remember(status == HSA_STATUS_ERROR_INVALID_ALLOCATION ? hipSuccess : mapHsa(status));
    }
    case hipMemAdviseUnsetAccessedBy: {
      if (const auto pending = waitCommands(); pending != hipSuccess) return remember(pending);
      if (!pointer) return remember(hipErrorInvalidValue);
      const hsa_status_t status = hsa_memory_deregister(gemstone::apiAddress(pointer), 0);
      return remember(status == HSA_STATUS_ERROR_INVALID_ALLOCATION ? hipSuccess : mapHsa(status));
    }
    default: return remember(hipSuccess);
  }
}
extern "C" hipError_t hipMallocHost(void **pointer, size_t size) { return allocateHost(pointer, size); }
extern "C" hipError_t hipHostMalloc(void **pointer, size_t size, unsigned int flags) { return allocateHost(pointer, size, flags); }

extern "C" hipError_t hipHostAlloc(void **pointer, size_t size, unsigned int flags) { return hipHostMalloc(pointer, size, flags); }
extern "C" hipError_t hipFreeHost(void *pointer) { return releaseHost(pointer); }
extern "C" hipError_t hipHostFree(void *pointer) { return hipFreeHost(pointer); }

extern "C" hipError_t hipHostRegister(void *pointer, size_t size, unsigned int flags) {
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  const gemstone::MemoryRange range{.base = reinterpret_cast<uintptr_t>(pointer), .size = size};
  if (!range.valid() || (flags & ~(hipHostRegisterPortable | hipHostRegisterMapped | hipHostRegisterIoMemory | hipHostRegisterReadOnly)))
    return remember(hipErrorInvalidValue);
  std::scoped_lock const guard(state().lock);
  if (state().hostRegistrations.overlaps(range)) return remember(hipErrorHostMemoryAlreadyRegistered);
  const auto status = hsa_memory_register(pointer, size);
  if (status == HSA_STATUS_SUCCESS) state().hostRegistrations.add(range, gemstone::MemoryOwnership::Borrowed, flags);
  return remember(mapHsa(status));
}
extern "C" hipError_t hipHostUnregister(void *pointer) {
  if (const auto pending = waitCommands(); pending != hipSuccess) return remember(pending);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  return deregisterHost(pointer, gemstone::MemoryOwnership::Borrowed, hipErrorHostMemoryNotRegistered);
}
extern "C" hipError_t hipHostGetDevicePointer(void **device, void *host, unsigned flags) {
  if (!device || !host || flags != 0) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  std::scoped_lock const guard(state().lock);
  if (!state().hostRegistrations.find(reinterpret_cast<uintptr_t>(host))) return remember(hipErrorInvalidValue);
  *device = host;
  return remember(hipSuccess);
}
extern "C" hipError_t hipHostGetFlags(unsigned *flags, void *host) {
  if (!flags || !host) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  std::scoped_lock const guard(state().lock);
  const auto *const found = state().hostRegistrations.find(reinterpret_cast<uintptr_t>(host));
  if (!found) return remember(hipErrorInvalidValue);
  *flags = static_cast<unsigned>(found->flags);
  return remember(hipSuccess);
}

extern "C" hipError_t hipPointerGetAttributes(hipPointerAttribute_t *attributes, const void *pointer) {
  if (!attributes || !pointer) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  {
    std::scoped_lock const guard{hipVirtualMutex};
    if (hipVirtualMemory.mappingAt(reinterpret_cast<uintptr_t>(pointer)) != nullptr) {
      std::memset(attributes, 0, sizeof(*attributes));
      attributes->type = hipMemoryTypeDevice;
      attributes->device = currentDevice;
      attributes->devicePointer = gemstone::apiAddress(pointer);
      return remember(hipSuccess);
    }
  }
  hsa_amd_pointer_info_t info{};
  info.size = sizeof(info);
  const auto status = hsa_amd_pointer_info(pointer, &info, nullptr, nullptr, nullptr);
  if (status != HSA_STATUS_SUCCESS) return remember(mapHsa(status));
  if (info.type == HSA_EXT_POINTER_TYPE_UNKNOWN) {
    std::memset(attributes, 0, sizeof(*attributes));
    attributes->type = hipMemoryTypeUnregistered;
    attributes->device = hipInvalidDeviceId;
    return remember(hipSuccess);
  }
  hsa_device_type_t owner{};
  if (hsa_agent_get_info(info.agentOwner, HSA_AGENT_INFO_DEVICE, &owner) != HSA_STATUS_SUCCESS) return remember(hipErrorInvalidDevice);
  std::memset(attributes, 0, sizeof(*attributes));
  attributes->type = owner == HSA_DEVICE_TYPE_CPU ? hipMemoryTypeHost : hipMemoryTypeDevice;
  attributes->device = owner == HSA_DEVICE_TYPE_CPU ? currentDevice : deviceOfAgent(info.agentOwner);
  attributes->devicePointer = gemstone::apiAddress(pointer);
  attributes->hostPointer = owner == HSA_DEVICE_TYPE_CPU ? gemstone::apiAddress(pointer) : nullptr;
  {
    std::scoped_lock const guard(state().lock);
    const auto address = reinterpret_cast<uintptr_t>(pointer);
    const auto managed = state().managedAllocations ^ exists([&](void *base, size_t size) {
                           const auto begin = reinterpret_cast<uintptr_t>(base);
                           return address >= begin && address - begin < size;
                         });
    if (managed) {
      attributes->isManaged = 1;
      attributes->type = hipMemoryTypeManaged;
      attributes->hostPointer = gemstone::apiAddress(pointer);
    }
  }
  return remember(hipSuccess);
}

extern "C" hipError_t hipPointerGetAttribute(void *data, hipPointer_attribute attribute, hipDeviceptr_t pointer) {
  if (!data) return remember(hipErrorInvalidValue);
  hipPointerAttribute_t found{};
  if (const auto status = hipPointerGetAttributes(&found, pointer); status != hipSuccess) return status;
  const bool known = found.type != hipMemoryTypeUnregistered;
  const auto answer = [data](auto value, bool valid) {
    *static_cast<decltype(value) *>(data) = value;
    return remember(valid ? hipSuccess : hipErrorInvalidValue);
  };
  switch (attribute) {
    case HIP_POINTER_ATTRIBUTE_MEMORY_TYPE: return answer(static_cast<uint32_t>(found.isManaged ? hipMemoryTypeHost : found.type), known);
    case HIP_POINTER_ATTRIBUTE_DEVICE_POINTER: return answer(found.devicePointer, known);
    case HIP_POINTER_ATTRIBUTE_HOST_POINTER: return answer(found.hostPointer, found.hostPointer != nullptr);
    case HIP_POINTER_ATTRIBUTE_IS_MANAGED: return answer(found.isManaged != 0, known);
    case HIP_POINTER_ATTRIBUTE_DEVICE_ORDINAL: return answer(found.device, known);
    case HIP_POINTER_ATTRIBUTE_MAPPED: return answer(known, known);
    default: return remember(hipErrorNotSupported);
  }
}

extern "C" hipError_t hipMemset(void *destination, int value, size_t size) {
  if (const auto pending = waitCommands(); pending != hipSuccess) return remember(pending);
  if (size == 0) return remember(hipSuccess);
  if (!destination) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  const unsigned char byte = static_cast<unsigned char>(value);
  if (size % 4U == 0) return remember(mapPointer(hsa_amd_memory_fill(destination, uint32_t(byte) * 0x01010101U, size / 4U)));
  std::vector<unsigned char> bytes(size, byte);
  return hipMemcpy(destination, bytes.data(), size, hipMemcpyHostToDevice);
}
extern "C" hipError_t hipMemsetD8(hipDeviceptr_t destination, unsigned char value, size_t count) {
  return hipMemset(reinterpret_cast<void *>(destination), value, count);
}
extern "C" hipError_t hipMemsetD32(hipDeviceptr_t destination, int value, size_t count) {
  if (count == 0) return remember(hipSuccess);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  return remember(mapPointer(hsa_amd_memory_fill(reinterpret_cast<void *>(destination), static_cast<uint32_t>(value), count)));
}
extern "C" hipError_t hipMemsetAsync(void *destination, int value, size_t size, hipStream_t stream) {
  if (!validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  return remember(enqueueCommand(
      stream, [=] { return hipMemset(destination, value, size); }, gemstone::graph::Kind::Memset,
      MemsetNodeParameters{.value = static_cast<unsigned>(value), .bytes = size}));
}

namespace {
hipError_t fill16(hipDeviceptr_t destination, unsigned short value, size_t count) {
  if (!destination && count != 0) return hipErrorInvalidValue;
  if (count == 0) return hipSuccess;
  if (!ensureInitialised()) return hipErrorNoDevice;
  const uint32_t pair = static_cast<uint32_t>(value) * 0x00010001U;
  if (count % 2 == 0) return mapPointer(hsa_amd_memory_fill(destination, pair, count / 2));
  if (count > 1)
    if (const auto status = mapPointer(hsa_amd_memory_fill(destination, pair, (count - 1) / 2)); status != hipSuccess) return status;
  auto *last = static_cast<unsigned char *>(destination) + ((count - 1) * sizeof(value));
  return hipMemcpy(last, &value, sizeof(value), hipMemcpyHostToDevice);
}
} // namespace

extern "C" hipError_t hipMemsetD16(hipDeviceptr_t destination, unsigned short value, size_t count) {
  if (const auto pending = waitCommands(); pending != hipSuccess) return remember(pending);
  return remember(fill16(destination, value, count));
}
extern "C" hipError_t hipMemsetD8Async(hipDeviceptr_t destination, unsigned char value, size_t count, hipStream_t stream) {
  if (!validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  return remember(enqueueCommand(
      stream, [=] { return hipMemsetD8(destination, value, count); }, gemstone::graph::Kind::Memset,
      MemsetNodeParameters{.value = value, .bytes = count}));
}
extern "C" hipError_t hipMemsetD16Async(hipDeviceptr_t destination, unsigned short value, size_t count, hipStream_t stream) {
  if (!validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  return remember(enqueueCommand(
      stream, [=] { return fill16(destination, value, count); }, gemstone::graph::Kind::Memset,
      MemsetNodeParameters{.value = value, .bytes = count * sizeof(uint16_t)}));
}
extern "C" hipError_t hipMemsetD32Async(hipDeviceptr_t destination, int value, size_t count, hipStream_t stream) {
  if (!validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  return remember(enqueueCommand(
      stream, [=] { return hipMemsetD32(destination, value, count); }, gemstone::graph::Kind::Memset,
      MemsetNodeParameters{.value = static_cast<unsigned>(value), .bytes = count * sizeof(uint32_t)}));
}

extern "C" GEMSTONE_PUBLIC_API hipError_t __hipPushCallConfiguration(dim3 grid, dim3 block, size_t shared, hipStream_t stream) {
  launchConfiguration = LaunchConfiguration{.grid = grid, .block = block, .shared = shared, .stream = stream};
  return remember(hipSuccess);
}
extern "C" GEMSTONE_PUBLIC_API hipError_t __hipPopCallConfiguration(dim3 *grid, dim3 *block, size_t *shared, hipStream_t *stream) {
  if (!grid || !block || !shared || !stream) return remember(hipErrorInvalidValue);
  *grid = launchConfiguration.grid;
  *block = launchConfiguration.block;
  *shared = launchConfiguration.shared;
  *stream = launchConfiguration.stream;
  return remember(hipSuccess);
}
extern "C" hipError_t hipLaunchKernel(const void *functionAddress, dim3 grid, dim3 block, void **args, size_t shared, hipStream_t stream) {
  return dispatch(functionAddress, grid, block, args, shared, stream);
}
extern "C" hipError_t hipLaunchCooperativeKernel(const void *functionAddress, dim3 grid, dim3 block, void **args, unsigned int shared,
                                                 hipStream_t stream) {
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  return dispatchCooperative(resolveKernel(functionAddress, streamDevice(stream)), grid, block, args, shared, stream);
}
extern "C" hipError_t hipOccupancyMaxActiveBlocksPerMultiprocessorWithFlags(int *blocks, const void *functionAddress, int blockSize,
                                                                            size_t shared, unsigned int) {
  if (!blocks || !functionAddress || blockSize <= 0) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  if (!resolveKernel(functionAddress, currentDevice)) return remember(hipErrorInvalidDeviceFunction);
  *blocks = residentBlocks(static_cast<uint64_t>(blockSize), shared);
  return remember(hipSuccess);
}
extern "C" hipError_t hipOccupancyMaxActiveBlocksPerMultiprocessor(int *blocks, const void *functionAddress, int blockSize, size_t shared) {
  return hipOccupancyMaxActiveBlocksPerMultiprocessorWithFlags(blocks, functionAddress, blockSize, shared, 0);
}

namespace {
hipError_t potentialBlockSize(int *minGridSize, int *blockSize, const Kernel &kernel, size_t shared, int blockSizeLimit) {
  const uint32_t kernelLimit = kernelBlockLimit(kernel);
  uint32_t limit = kernelLimit;
  if (blockSizeLimit > 0) {
    const uint64_t wave = gemstone::hsa::waveSize();
    const uint64_t rounded = ((static_cast<uint64_t>(blockSizeLimit) + wave - 1) / wave) * wave;
    limit = static_cast<uint32_t>(std::min<uint64_t>(rounded, kernelLimit));
  }
  uint32_t best = 0;
  for (uint32_t threads = limit; threads >= 1; --threads) {
    if (residentBlocks(threads, shared) > 0) {
      best = threads;
      break;
    }
  }
  if (best == 0) return hipErrorLaunchOutOfResources;
  *blockSize = static_cast<int>(best);
  *minGridSize = residentBlocks(best, shared) * static_cast<int>(gemstone::hsa::deviceModel().processors());
  return hipSuccess;
}
} // namespace

extern "C" hipError_t hipOccupancyMaxPotentialBlockSize(int *minGridSize, int *blockSize, const void *functionAddress, size_t shared,
                                                        int blockSizeLimit) {
  if (!minGridSize || !blockSize || !functionAddress) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  const auto kernel = resolveKernel(functionAddress, currentDevice);
  if (!kernel) return remember(hipErrorInvalidDeviceFunction);
  return remember(potentialBlockSize(minGridSize, blockSize, *kernel, shared, blockSizeLimit));
}

extern "C" hipError_t hipFuncGetAttributes(struct hipFuncAttributes *attributes, const void *functionAddress) {
  if (!attributes || !functionAddress) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  const auto kernel = resolveKernel(functionAddress, currentDevice);
  if (!kernel) return remember(hipErrorInvalidDeviceFunction);
  std::memset(attributes, 0, sizeof(*attributes));
  attributes->binaryVersion = 900;
  attributes->maxThreadsPerBlock = static_cast<int>(kernelBlockLimit(*kernel));
  attributes->maxDynamicSharedSizeBytes =
      static_cast<int>(kernel->dynamicSharedBytes == 0 ? DeviceSharedMemoryPerBlock : kernel->dynamicSharedBytes);
  return remember(hipSuccess);
}

extern "C" hipError_t hipFuncSetAttribute(const void *functionAddress, hipFuncAttribute attribute, int value) {
  if (!functionAddress) return remember(hipErrorInvalidDeviceFunction);
  if (attribute < 0 || attribute > hipFuncAttributeMax) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  const auto kernel = resolveKernel(functionAddress, currentDevice);
  if (!kernel) return remember(hipErrorInvalidDeviceFunction);
  switch (attribute) {
    case hipFuncAttributeMaxDynamicSharedMemorySize:
      if (value < 0 || std::cmp_greater(value, DeviceSharedMemoryPerBlock)) return remember(hipErrorInvalidValue);
      kernel->dynamicSharedBytes = static_cast<size_t>(value);
      return remember(hipSuccess);
    case hipFuncAttributePreferredSharedMemoryCarveout: return remember(value >= -1 && value <= 100 ? hipSuccess : hipErrorInvalidValue);
    default: return remember(hipSuccess);
  }
}

extern "C" hipError_t hipFuncSetCacheConfig(const void *functionAddress, hipFuncCache_t config) {
  if (!functionAddress) return remember(hipErrorInvalidDeviceFunction);
  if (config != hipFuncCachePreferNone && config != hipFuncCachePreferShared && config != hipFuncCachePreferL1
      && config != hipFuncCachePreferEqual)
    return remember(hipErrorInvalidValue);
  return remember(hipSuccess);
}

extern "C" hipError_t hipFuncSetSharedMemConfig(const void *functionAddress, hipSharedMemConfig config) {
  if (!functionAddress) return remember(hipErrorInvalidDeviceFunction);
  if (config != hipSharedMemBankSizeDefault && config != hipSharedMemBankSizeFourByte && config != hipSharedMemBankSizeEightByte)
    return remember(hipErrorInvalidValue);
  return remember(hipSuccess);
}

extern "C" hipError_t hipFuncGetAttribute(int *value, hipFunction_attribute attribute, hipFunction_t function) {
  if (!value || !function) return remember(hipErrorInvalidValue);
  auto *handle = functionHandle(function);
  if (!handle->kernel || !handle->module->loaded) return remember(hipErrorInvalidDeviceFunction);
  switch (attribute) {
    case HIP_FUNC_ATTRIBUTE_MAX_THREADS_PER_BLOCK: *value = static_cast<int>(kernelBlockLimit(*handle->kernel)); break;
    case HIP_FUNC_ATTRIBUTE_SHARED_SIZE_BYTES:
    case HIP_FUNC_ATTRIBUTE_CONST_SIZE_BYTES:
    case HIP_FUNC_ATTRIBUTE_LOCAL_SIZE_BYTES:
    case HIP_FUNC_ATTRIBUTE_NUM_REGS:
    case HIP_FUNC_ATTRIBUTE_PTX_VERSION:
    case HIP_FUNC_ATTRIBUTE_CACHE_MODE_CA:
    case HIP_FUNC_ATTRIBUTE_PREFERRED_SHARED_MEMORY_CARVEOUT: *value = 0; break;
    case HIP_FUNC_ATTRIBUTE_BINARY_VERSION: *value = 900; break;
    case HIP_FUNC_ATTRIBUTE_MAX_DYNAMIC_SHARED_SIZE_BYTES: *value = static_cast<int>(DeviceSharedMemoryPerBlock); break;
    default: return remember(hipErrorInvalidValue);
  }
  return remember(hipSuccess);
}

extern "C" hipError_t hipGetLastError() {
  const hipError_t result = stickyStatus(lastError);
  lastError = hipSuccess;
  return result;
}
extern "C" hipError_t hipExtGetLastError() { return hipGetLastError(); }
extern "C" hipError_t hipPeekAtLastError() { return stickyStatus(lastError); }
namespace {
struct ErrorText {
  hipError_t code;
  const char *name;
  const char *description;
};

#define HIP_ERROR_TEXT(value, text)                                                                                                        \
  ErrorText { .code = (value), .name = #value, .description = (text) }
constexpr ErrorText ErrorTexts[] = {
    HIP_ERROR_TEXT(hipSuccess, "no error"),
    HIP_ERROR_TEXT(hipErrorInvalidValue, "invalid argument"),
    HIP_ERROR_TEXT(hipErrorOutOfMemory, "out of memory"),
    HIP_ERROR_TEXT(hipErrorNotInitialized, "initialization error"),
    HIP_ERROR_TEXT(hipErrorDeinitialized, "driver shutting down"),
    HIP_ERROR_TEXT(hipErrorProfilerDisabled, "profiler disabled while using external profiling tool"),
    HIP_ERROR_TEXT(hipErrorProfilerNotInitialized, "profiler is not initialized"),
    HIP_ERROR_TEXT(hipErrorProfilerAlreadyStarted, "profiler already started"),
    HIP_ERROR_TEXT(hipErrorProfilerAlreadyStopped, "profiler already stopped"),
    HIP_ERROR_TEXT(hipErrorInvalidConfiguration, "invalid configuration argument"),
    HIP_ERROR_TEXT(hipErrorInvalidPitchValue, "invalid pitch argument"),
    HIP_ERROR_TEXT(hipErrorInvalidSymbol, "invalid device symbol"),
    HIP_ERROR_TEXT(hipErrorInvalidDevicePointer, "invalid device pointer"),
    HIP_ERROR_TEXT(hipErrorInvalidMemcpyDirection, "invalid copy direction for memcpy"),
    HIP_ERROR_TEXT(hipErrorInsufficientDriver, "driver version is insufficient for runtime version"),
    HIP_ERROR_TEXT(hipErrorMissingConfiguration, "__global__ function call is not configured"),
    HIP_ERROR_TEXT(hipErrorPriorLaunchFailure, "unspecified launch failure in prior launch"),
    HIP_ERROR_TEXT(hipErrorInvalidDeviceFunction, "invalid device function"),
    HIP_ERROR_TEXT(hipErrorNoDevice, "no ROCm-capable device is detected"),
    HIP_ERROR_TEXT(hipErrorInvalidDevice, "invalid device ordinal"),
    HIP_ERROR_TEXT(hipErrorInvalidImage, "device kernel image is invalid"),
    HIP_ERROR_TEXT(hipErrorInvalidContext, "invalid device context"),
    HIP_ERROR_TEXT(hipErrorContextAlreadyCurrent, "context is already current context"),
    HIP_ERROR_TEXT(hipErrorMapFailed, "mapping of buffer object failed"),
    HIP_ERROR_TEXT(hipErrorUnmapFailed, "unmapping of buffer object failed"),
    HIP_ERROR_TEXT(hipErrorArrayIsMapped, "array is mapped"),
    HIP_ERROR_TEXT(hipErrorAlreadyMapped, "resource already mapped"),
    HIP_ERROR_TEXT(hipErrorNoBinaryForGpu, "no kernel image is available for execution on the device"),
    HIP_ERROR_TEXT(hipErrorAlreadyAcquired, "resource already acquired"),
    HIP_ERROR_TEXT(hipErrorNotMapped, "resource not mapped"),
    HIP_ERROR_TEXT(hipErrorNotMappedAsArray, "resource not mapped as array"),
    HIP_ERROR_TEXT(hipErrorNotMappedAsPointer, "resource not mapped as pointer"),
    HIP_ERROR_TEXT(hipErrorECCNotCorrectable, "uncorrectable ECC error encountered"),
    HIP_ERROR_TEXT(hipErrorUnsupportedLimit, "limit is not supported on this architecture"),
    HIP_ERROR_TEXT(hipErrorContextAlreadyInUse, "exclusive-thread device already in use by a different thread"),
    HIP_ERROR_TEXT(hipErrorPeerAccessUnsupported, "peer access is not supported between these two devices"),
    HIP_ERROR_TEXT(hipErrorInvalidKernelFile, "invalid kernel file"),
    HIP_ERROR_TEXT(hipErrorInvalidGraphicsContext, "invalid OpenGL or DirectX context"),
    HIP_ERROR_TEXT(hipErrorInvalidSource, "device kernel image is invalid"),
    HIP_ERROR_TEXT(hipErrorFileNotFound, "file not found"),
    HIP_ERROR_TEXT(hipErrorSharedObjectSymbolNotFound, "shared object symbol not found"),
    HIP_ERROR_TEXT(hipErrorSharedObjectInitFailed, "shared object initialization failed"),
    HIP_ERROR_TEXT(hipErrorOperatingSystem, "OS call failed or operation not supported on this OS"),
    HIP_ERROR_TEXT(hipErrorInvalidHandle, "invalid resource handle"),
    HIP_ERROR_TEXT(hipErrorIllegalState, "the operation cannot be performed in the present state"),
    HIP_ERROR_TEXT(hipErrorNotFound, "named symbol not found"),
    HIP_ERROR_TEXT(hipErrorNotReady, "device not ready"),
    HIP_ERROR_TEXT(hipErrorIllegalAddress, "an illegal memory access was encountered"),
    HIP_ERROR_TEXT(hipErrorLaunchOutOfResources, "too many resources requested for launch"),
    HIP_ERROR_TEXT(hipErrorLaunchTimeOut, "the launch timed out and was terminated"),
    HIP_ERROR_TEXT(hipErrorPeerAccessAlreadyEnabled, "peer access is already enabled"),
    HIP_ERROR_TEXT(hipErrorPeerAccessNotEnabled, "peer access has not been enabled"),
    HIP_ERROR_TEXT(hipErrorSetOnActiveProcess, "cannot set while device is active in this process"),
    HIP_ERROR_TEXT(hipErrorContextIsDestroyed, "context is destroyed"),
    HIP_ERROR_TEXT(hipErrorAssert, "device-side assert triggered"),
    HIP_ERROR_TEXT(hipErrorHostMemoryAlreadyRegistered, "part or all of the requested memory range is already mapped"),
    HIP_ERROR_TEXT(hipErrorHostMemoryNotRegistered, "pointer does not correspond to a registered memory region"),
    HIP_ERROR_TEXT(hipErrorLaunchFailure, "unspecified launch failure"),
    HIP_ERROR_TEXT(hipErrorCooperativeLaunchTooLarge, "too many blocks in cooperative launch"),
    HIP_ERROR_TEXT(hipErrorNotSupported, "operation not supported"),
    HIP_ERROR_TEXT(hipErrorStreamCaptureUnsupported, "operation not permitted when stream is capturing"),
    HIP_ERROR_TEXT(hipErrorStreamCaptureInvalidated, "operation failed due to a previous error during capture"),
    HIP_ERROR_TEXT(hipErrorStreamCaptureMerge, "operation would result in a merge of separate capture sequences"),
    HIP_ERROR_TEXT(hipErrorStreamCaptureUnmatched, "capture was not ended in the same stream as it began"),
    HIP_ERROR_TEXT(hipErrorStreamCaptureUnjoined, "capturing stream has unjoined work"),
    HIP_ERROR_TEXT(hipErrorStreamCaptureIsolation, "dependency created on uncaptured work in another stream"),
    HIP_ERROR_TEXT(hipErrorStreamCaptureImplicit, "operation would make the legacy stream depend on a capturing blocking stream"),
    HIP_ERROR_TEXT(hipErrorCapturedEvent, "operation not permitted on an event last recorded in a capturing stream"),
    HIP_ERROR_TEXT(hipErrorStreamCaptureWrongThread, "attempt to terminate a thread-local capture sequence from another thread"),
    HIP_ERROR_TEXT(
        hipErrorGraphExecUpdateFailure,
        "the graph update was not performed because it included changes which violated constraints specific to instantiated graph update"),
    HIP_ERROR_TEXT(hipErrorUnknown, "unknown error"),
    HIP_ERROR_TEXT(hipErrorRuntimeMemory, "runtime memory call returned error"),
    HIP_ERROR_TEXT(hipErrorRuntimeOther, "runtime call other than memory returned error"),
    HIP_ERROR_TEXT(hipErrorTbd, "unknown error"),
};
#undef HIP_ERROR_TEXT

ErrorText errorText(hipError_t error) {
  const auto *const found =
      std::find_if(std::begin(ErrorTexts), std::end(ErrorTexts), [&](const ErrorText &each) { return each.code == error; });
  return found == std::end(ErrorTexts) ? ErrorText{.code = error, .name = "hipErrorUnknown", .description = "unknown error"} : *found;
}
} // namespace

extern "C" const char *hipGetErrorName(hipError_t error) { return errorText(error).name; }
extern "C" const char *hipGetErrorString(hipError_t error) { return errorText(error).description; }
extern "C" hipError_t hipDrvGetErrorString(hipError_t error, const char **description) {
  if (!description) return hipErrorInvalidValue;
  *description = errorText(error).description;
  return error == hipErrorUnknown || std::string_view(*description) != "unknown error" ? hipSuccess : hipErrorInvalidValue;
}

namespace {
hipError_t createStream(hipStream_t *stream, unsigned int flags, int priority) {
  if (!stream) return remember(hipErrorInvalidValue);
  auto *const created = static_cast<hipStream_t>(commands().createStream((flags & hipStreamNonBlocking) != 0));
  {
    std::scoped_lock const guard(state().lock);
    state().streamDevices.emplace(created, currentDevice);
    state().streamPriorities.emplace(created, std::clamp(priority, StreamPriorityHigh, StreamPriorityLow));
    state().streamFlags.emplace(created, flags & hipStreamNonBlocking);
  }
  *stream = created;
  return remember(hipSuccess);
}
} // namespace

extern "C" hipError_t hipStreamCreateWithFlags(hipStream_t *stream, unsigned int flags) { return createStream(stream, flags, 0); }
extern "C" hipError_t hipStreamCreate(hipStream_t *stream) { return createStream(stream, 0, 0); }
extern "C" hipError_t hipStreamCreateWithPriority(hipStream_t *stream, unsigned int flags, int priority) {
  return createStream(stream, flags, priority);
}
extern "C" hipError_t hipStreamDestroy(hipStream_t stream) {
  const auto work = commands().snapshot(stream);
  const bool unfinished = !commands().ready(work);
  const bool created = stream && !sentinelStream(stream);
  if (created && !commands().destroyStream(stream)) return remember(hipErrorInvalidResourceHandle);
  if (unfinished && !created) {
    const auto status = static_cast<hipError_t>(commands().wait(work));
    if (status != hipSuccess) return remember(status);
  }
  if (created) {
    std::scoped_lock const guard(state().lock);
    state().streamDevices.erase(stream);
    state().streamPriorities.erase(stream);
    state().streamFlags.erase(stream);
    state().streamAttributes.erase(stream);
    state().streamCuMasks.erase(stream);
  }
  return remember(hipSuccess);
}
extern "C" hipError_t hipStreamSynchronize(hipStream_t stream) {
  if (!validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  return remember(stickyStatus(static_cast<hipError_t>(commands().wait(commands().snapshot(stream)))));
}
extern "C" hipError_t hipStreamQuery(hipStream_t stream) {
  if (!validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  return remember(stickyStatus(static_cast<hipError_t>(commands().query(commands().snapshot(stream), hipErrorNotReady))));
}
extern "C" hipError_t hipStreamAddCallback(hipStream_t stream, hipStreamCallback_t callback, void *data, unsigned int flags) {
  if (!callback || flags != 0) return remember(hipErrorInvalidValue);
  if (!validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  return remember(enqueueCommand(stream, [=] {
    callback(stream, hipSuccess, data);
    return hipSuccess;
  }));
}
extern "C" hipError_t hipStreamWaitEvent(hipStream_t stream, hipEvent_t event, unsigned int) {
  if (!validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  if (const auto captured = captures.waitEvent(stream, event)) return remember(graphResult(*captured));
  if (const auto shared = ipcEvents().find(event)) {
    commands().submit(stream, [state = shared->state, target = shared->state->recorded.load()] {
      commands().blocking([&] { awaitCompletion(*state, target); });
      return 0;
    });
    return remember(hipSuccess);
  }
  return remember(commands().waitEvent(stream, event) ? hipSuccess : hipErrorInvalidResourceHandle);
}
extern "C" hipError_t hipStreamGetDevice(hipStream_t stream, hipDevice_t *device) {
  if (!device) return remember(hipErrorInvalidValue);
  if (sentinelStream(stream) || !validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  *device = streamDevice(stream);
  return remember(hipSuccess);
}
namespace {
template <class T> hipError_t streamSetting(hipStream_t stream, T *value, std::unordered_map<hipStream_t, T> State::*field, T fallback) {
  if (!value) return remember(hipErrorInvalidValue);
  if (!stream || sentinelStream(stream)) {
    *value = fallback;
    return remember(hipSuccess);
  }
  if (!validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  std::scoped_lock const guard(state().lock);
  const auto found = (state().*field).find(stream);
  *value = found == (state().*field).end() ? fallback : found->second;
  return remember(hipSuccess);
}
} // namespace
extern "C" hipError_t hipStreamGetPriority(hipStream_t stream, int *priority) {
  return streamSetting(stream, priority, &State::streamPriorities, 0);
}
extern "C" hipError_t hipStreamGetFlags(hipStream_t stream, unsigned int *flags) {
  return streamSetting(stream, flags, &State::streamFlags, unsigned{hipStreamDefault});
}
extern "C" int hipGetStreamDeviceId(hipStream_t stream) { return stream && !sentinelStream(stream) ? streamDevice(stream) : currentDevice; }

extern "C" hipError_t hipStreamGetAttribute(hipStream_t stream, hipStreamAttrID attr, hipStreamAttrValue *valueOut) {
  if (!valueOut) return remember(hipErrorInvalidValue);
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  if (stream && !sentinelStream(stream) && !validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  const auto found = stream && !sentinelStream(stream) ? runtime.streamAttributes.find(stream) : runtime.streamAttributes.end();
  const auto &attributes = found == runtime.streamAttributes.end() ? runtime.defaultStreamAttributes : found->second;
  switch (attr) {
    case hipLaunchAttributeSynchronizationPolicy: valueOut->syncPolicy = attributes.syncPolicy; return remember(hipSuccess);
    case hipLaunchAttributeAccessPolicyWindow: valueOut->accessPolicyWindow = attributes.accessPolicyWindow; return remember(hipSuccess);
    case hipLaunchAttributePriority: valueOut->priority = attributes.priority; return remember(hipSuccess);
    default: return remember(hipErrorInvalidValue);
  }
}

extern "C" hipError_t hipStreamSetAttribute(hipStream_t stream, hipStreamAttrID attr, const hipStreamAttrValue *value) {
  if (!value) return remember(hipErrorInvalidValue);
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  if (stream && !sentinelStream(stream) && !validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  if (attr != hipLaunchAttributeSynchronizationPolicy && attr != hipLaunchAttributeAccessPolicyWindow && attr != hipLaunchAttributePriority)
    return remember(hipErrorInvalidValue);
  auto &attributes = stream && !sentinelStream(stream) ? runtime.streamAttributes[stream] : runtime.defaultStreamAttributes;
  switch (attr) {
    case hipLaunchAttributeSynchronizationPolicy:
      if (value->syncPolicy != hipSyncPolicyAuto && value->syncPolicy != hipSyncPolicySpin && value->syncPolicy != hipSyncPolicyYield
          && value->syncPolicy != hipSyncPolicyBlockingSync)
        return remember(hipErrorInvalidValue);
      attributes.syncPolicy = value->syncPolicy;
      return remember(hipSuccess);
    case hipLaunchAttributeAccessPolicyWindow: {
      const auto &window = value->accessPolicyWindow;
      if (window.hitRatio < 0.0F || window.hitRatio > 1.0F) return remember(hipErrorInvalidValue);
      attributes.accessPolicyWindow = window;
      return remember(hipSuccess);
    }
    case hipLaunchAttributePriority: attributes.priority = value->priority; return remember(hipSuccess);
    default: return remember(hipErrorInvalidValue);
  }
}

namespace {

using gemstone::graph::Kind;
using gemstone::graph::Outcome;

class UserObjects {
  struct Object {
    void *data;
    hipHostFn_t destroy;
    uint64_t references;
  };

  std::mutex mutex;
  std::map<hipUserObject_t, Object> live;
  std::map<const void *, std::map<hipUserObject_t, uint64_t>> holders;
  uintptr_t next = 1;

  void releaseLocked(hipUserObject_t object, uint64_t count, std::vector<Object> &dead) {
    const auto found = live.find(object);
    if (found == live.end() || count > found->second.references) return;
    found->second.references -= count;
    if (found->second.references != 0) return;
    dead.push_back(found->second);
    live.erase(found);
    for (auto &[_, held] : holders)
      held.erase(object);
  }

  static void destroy(const std::vector<Object> &dead) {
    for (const auto &object : dead)
      object.destroy(object.data);
  }

public:
  hipUserObject_t create(void *data, hipHostFn_t destructor, unsigned references) {
    std::scoped_lock const guard(mutex);
    auto *const object = reinterpret_cast<hipUserObject_t>(next++);
    live.emplace(object, Object{.data = data, .destroy = destructor, .references = references});
    return object;
  }

  void retain(hipUserObject_t object, unsigned count) {
    std::scoped_lock const guard(mutex);
    if (const auto found = live.find(object); found != live.end()) found->second.references += count;
  }

  void release(hipUserObject_t object, unsigned count) {
    std::vector<Object> dead;
    {
      std::scoped_lock const guard(mutex);
      releaseLocked(object, count, dead);
    }
    destroy(dead);
  }

  void hold(const void *holder, hipUserObject_t object, unsigned count, bool owned) {
    std::scoped_lock const guard(mutex);
    const auto found = live.find(object);
    if (found == live.end()) return;
    if (!owned) found->second.references += count;
    holders[holder][object] += count;
  }

  void drop(const void *holder, hipUserObject_t object, unsigned count) {
    std::vector<Object> dead;
    {
      std::scoped_lock const guard(mutex);
      const auto held = holders[holder].find(object);
      const auto found = live.find(object);
      if (held == holders[holder].end() || found == live.end() || count > found->second.references) return;
      held->second -= std::min<uint64_t>(held->second, count);
      if (held->second == 0) holders[holder].erase(held);
      releaseLocked(object, count, dead);
    }
    destroy(dead);
  }

  void releaseHolder(const void *holder) {
    std::vector<Object> dead;
    {
      std::scoped_lock const guard(mutex);
      const auto held = holders.extract(holder);
      if (held.empty()) return;
      for (const auto &[object, count] : held.mapped())
        releaseLocked(object, count, dead);
    }
    destroy(dead);
  }

  void shareHolder(const void *original, const void *copy) {
    std::scoped_lock const guard(mutex);
    const auto held = holders.find(original);
    if (held == holders.end()) return;
    for (const auto &[object, count] : held->second)
      if (const auto found = live.find(object); found != live.end()) {
        ++found->second.references;
        holders[copy][object] = 1;
      }
  }
};

UserObjects &userObjects() {
  static auto *const value = new UserObjects();
  return *value;
}

std::optional<std::pair<uintptr_t, size_t>> knownAllocation(const void *pointer) {
  const auto address = reinterpret_cast<uintptr_t>(pointer);
  {
    std::scoped_lock const guard{hipVirtualMutex};
    if (const auto [base, mapping] = hipVirtualMemory.mappingEntry(address); mapping) return std::pair{base, mapping->size};
  }
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  if (const auto found = containingAllocation(runtime.deviceAllocations, pointer); found != runtime.deviceAllocations.end())
    return std::pair{reinterpret_cast<uintptr_t>(found->first), found->second.size};
  for (const auto &[base, size] : runtime.managedAllocations)
    if (address - reinterpret_cast<uintptr_t>(base) < size) return std::pair{reinterpret_cast<uintptr_t>(base), size};
  if (const auto *const view = runtime.hostRegistrations.find(address)) return std::pair{view->range.base, view->range.size};
  return std::nullopt;
}

struct DotNode {
  std::string_view style = "solid";
  std::string_view shape = "rectangle";
  std::string label;
};

DotNode dotNode(const gemstone::graph::Node &node) {
  switch (node.kind) {
    case Kind::Kernel: {
      const auto *const kernel = std::any_cast<KernelNodeParameters>(&node.parameters);
      return {.style = "bold", .shape = "octagon", .label = (kernel ? kernel->name : std::string()) + "\n"};
    }
    case Kind::Memcpy: {
      const auto *const copy = std::any_cast<MemcpyNodeParameters>(&node.parameters);
      if (!copy) return {.shape = "trapezium", .label = "MEMCPY"};
      const auto side = [](const void *pointer) { return knownAllocation(pointer) ? "D" : "H"; };
      auto label = std::string("MEMCPY\n(") + side(copy->source) + "to" + side(copy->destination);
      if (copy->bytes) label += "," + std::to_string(*copy->bytes);
      return {.shape = "trapezium", .label = label + ")"};
    }
    case Kind::Memset: {
      const auto *const set = std::any_cast<MemsetNodeParameters>(&node.parameters);
      if (!set) return {.shape = "invtrapezium", .label = "MEMSET"};
      return {.shape = "invtrapezium", .label = "MEMSET\n(" + std::to_string(set->value) + "," + std::to_string(set->bytes) + ")"};
    }
    case Kind::Host: return {.label = "HOST"};
    case Kind::Empty: return {.label = "EMPTY"};
    case Kind::Work: return {.label = "WORK"};
    case Kind::MemAlloc: return {.label = "MEM_ALLOC"};
    case Kind::MemFree: return {.label = "MEM_FREE"};
    case Kind::EventRecord: return {.label = "EVENT_RECORD"};
  }
  return {};
}

void writeDot(std::ostream &out, const gemstone::graph::Graph &graph) {
  const auto name = [](size_t index) { return "\"graph_0_node_" + std::to_string(index) + "\""; };
  out << "digraph dot {\nsubgraph cluster_0 {\nlabel=\"graph_0\"graph[style=\"dashed\"];\n\n";
  for (size_t index = 0; index < graph.nodes.size(); ++index) {
    const auto node = dotNode(*graph.nodes[index]);
    out << name(index) << "[style=\"" << node.style << "\"shape=\"" << node.shape << "\"label=\"" << index << '\n'
        << node.label << "\"];\n\n";
  }
  for (size_t from = 0; from < graph.nodes.size(); ++from)
    for (size_t to = 0; to < graph.nodes.size(); ++to) {
      const auto &parents = graph.nodes[to]->dependencies;
      if (std::find(parents.begin(), parents.end(), graph.nodes[from].get()) != parents.end())
        out << name(from) << " -> " << name(to) << '\n';
    }
  out << "}\n}\n";
}

hipEvent_t nodeEvent(Kind kind, const std::any &parameters) {
  if (kind == Kind::EventRecord) return std::any_cast<hipEvent_t>(parameters);
  const auto *const kernel = std::any_cast<KernelNodeParameters>(&parameters);
  return kernel ? kernel->stop : nullptr;
}

gemstone::graph::Graph *graphOf(hipGraph_t graph) { return reinterpret_cast<gemstone::graph::Graph *>(graph); }

gemstone::graph::Exec *execOf(hipGraphExec_t exec) { return reinterpret_cast<gemstone::graph::Exec *>(exec); }

hipError_t addNode(hipGraph_t graph, hipGraphNode_t *node, Kind kind, const hipGraphNode_t *dependencies, size_t count,
                   gemstone::graph::Work work, std::any parameters = {}) {
  return graphResult(gemstone::graph::add(graphOf(graph), node, kind, dependencies, count, std::move(work), std::move(parameters)));
}

hipError_t recordKernel(const hipKernelNodeParams &params, gemstone::graph::Work &work, std::string *name = nullptr) {
  if (!params.func) return hipErrorInvalidDeviceFunction;
  LaunchBuffer launchBuffer;
  if (!parseLaunchBuffer(params.extra, launchBuffer)) return hipErrorInvalidValue;
  const auto kernel = resolveKernel(params.func, currentDevice);
  if (kernel && name) *name = kernel->name;
  gemstone::graph::Recording const recording(work);
  return dispatchKernel(kernel, params.gridDim, params.blockDim, params.kernelParams, params.sharedMemBytes, nullptr, launchBuffer);
}

hipError_t memsetRows(void *destination, size_t pitch, unsigned element, unsigned value, size_t width, size_t height) {
  if (width == 0 || height == 0) return hipSuccess;
  if (!destination || (height > 1 && pitch < width * element)) return hipErrorInvalidValue;
  std::vector<unsigned char> row(width * element);
  for (size_t index = 0; index < width; ++index)
    std::memcpy(row.data() + (index * element), &value, element);
  for (size_t y = 0; y < height; ++y)
    if (const auto status =
            hipMemcpy(static_cast<unsigned char *>(destination) + (y * pitch), row.data(), row.size(), hipMemcpyHostToDevice);
        status != hipSuccess)
      return status;
  return hipSuccess;
}

hipError_t captureInfo(hipStream_t stream, hipStreamCaptureStatus *status, unsigned long long *id, hipGraph_t *graph,
                       const hipGraphNode_t **dependencies, size_t *count) {
  if (!status) return hipErrorInvalidValue;
  const auto capture = captures.info(stream);
  if (!capture) {
    *status = hipStreamCaptureStatusNone;
    return hipSuccess;
  }
  *status = hipStreamCaptureStatusActive;
  if (id) *id = capture->id;
  if (graph) *graph = reinterpret_cast<hipGraph_t>(capture->graph);
  if (dependencies || count) {
    thread_local std::vector<hipGraphNode_t> frontier;
    frontier.clear();
    for (auto *node : capture->frontier)
      frontier.push_back(reinterpret_cast<hipGraphNode_t>(node));
    if (dependencies) *dependencies = frontier.data();
    if (count) *count = frontier.size();
  }
  return hipSuccess;
}

struct HipGraphAllocation {
  void *pointer{};
  size_t bytesize{};
  int device{};
  hipGraph_t graph{};
  hipGraphNode_t node{};
  bool live{};
  bool pendingLive{};
  bool hasFreeNode{};
  bool released{};
  bool cached{};
  hipMemPoolProps poolProps{};
  std::vector<hipMemAccessDesc> accessDescs;
};

struct HipMemAllocNodeParameters {
  void *pointer{};
  size_t bytesize{};
  hipMemPoolProps poolProps{};
  std::vector<hipMemAccessDesc> accessDescs;
  std::shared_ptr<HipGraphAllocation> allocation;
};

struct HipMemFreeNodeParameters {
  void *pointer{};
  std::shared_ptr<HipGraphAllocation> allocation;
};

struct HipGraphAccounting {
  uint64_t usedCurrent{};
  uint64_t usedHigh{};
  uint64_t reservedHigh{};
  uint64_t deferredCurrent{};
};

std::mutex hipGraphMemoryMutex;
std::map<void *, std::shared_ptr<HipGraphAllocation>> hipGraphMemoryAllocations;
std::map<hipGraphExec_t, bool> hipGraphExecAutoFree;
std::set<hipGraph_t> hipGraphHandles;
std::array<HipGraphAccounting, gemstone::MaximumDeviceCount> hipGraphAccounting;

HipGraphAccounting &hipGraphAccount(int device) {
  return hipGraphAccounting[static_cast<size_t>(std::clamp(device, 0, static_cast<int>(gemstone::MaximumDeviceCount) - 1))];
}

void hipRegisterGraph(hipGraph_t graph) {
  std::scoped_lock const guard{hipGraphMemoryMutex};
  hipGraphHandles.insert(graph);
}

std::set<const HipGraphAllocation *> hipGraphReachable() {
  std::set<const HipGraphAllocation *> reachable;
  for (auto *const graph : hipGraphHandles)
    for (const auto &node : graphOf(graph)->nodes) {
      const auto *parameters = std::any_cast<std::shared_ptr<HipMemAllocNodeParameters>>(&node->parameters);
      if (parameters && *parameters && (*parameters)->allocation) reachable.insert((*parameters)->allocation.get());
    }
  for (const auto &[exec, autoFree] : hipGraphExecAutoFree)
    for (const auto &step : execOf(exec)->steps) {
      const auto *parameters = std::any_cast<std::shared_ptr<HipMemAllocNodeParameters>>(&step.parameters);
      if (parameters && *parameters && (*parameters)->allocation) reachable.insert((*parameters)->allocation.get());
    }
  return reachable;
}

void hipGraphReleaseUnreachable() {
  std::vector<std::shared_ptr<HipGraphAllocation>> releasable;
  {
    std::scoped_lock const guard{hipGraphMemoryMutex};
    const auto reachable = hipGraphReachable();
    for (auto &[pointer, allocation] : hipGraphMemoryAllocations)
      if (allocation->cached && !allocation->live && !allocation->released && !reachable.contains(allocation.get()))
        releasable.push_back(allocation);
  }
  for (const auto &allocation : releasable) {
    (void)releaseDeviceMemory(allocation->pointer);
    std::scoped_lock const guard{hipGraphMemoryMutex};
    allocation->released = true;
    if (const auto found = hipGraphMemoryAllocations.find(allocation->pointer);
        found != hipGraphMemoryAllocations.end() && found->second == allocation)
      hipGraphMemoryAllocations.erase(found);
  }
}

hipError_t hipGraphMemoryAllocateStep(const std::shared_ptr<HipGraphAllocation> &allocation) {
  std::scoped_lock const guard{hipGraphMemoryMutex};
  if (allocation->live) return hipErrorInvalidValue;
  allocation->live = true;
  allocation->cached = false;
  auto &account = hipGraphAccount(allocation->device);
  account.usedCurrent += allocation->bytesize;
  account.usedHigh = std::max(account.usedHigh, account.usedCurrent);
  account.reservedHigh = std::max(account.reservedHigh, account.usedCurrent + account.deferredCurrent);
  return hipSuccess;
}

hipError_t hipGraphMemoryFreeStep(const std::shared_ptr<HipGraphAllocation> &allocation) {
  std::scoped_lock const guard{hipGraphMemoryMutex};
  if (allocation->live) hipGraphAccount(allocation->device).usedCurrent -= allocation->bytesize;
  allocation->live = false;
  allocation->pendingLive = false;
  allocation->cached = true;
  return hipSuccess;
}

std::optional<hipError_t> hipGraphMemoryFree(void *pointer) {
  std::shared_ptr<HipGraphAllocation> allocation;
  {
    std::scoped_lock const guard{hipGraphMemoryMutex};
    const auto found = hipGraphMemoryAllocations.find(pointer);
    if (found == hipGraphMemoryAllocations.end()) return std::nullopt;
    if (found->second->hasFreeNode) return hipErrorInvalidValue;
    allocation = found->second;
    auto &account = hipGraphAccount(allocation->device);
    if (allocation->live) account.usedCurrent -= allocation->bytesize;
    allocation->live = false;
    allocation->pendingLive = false;
    account.deferredCurrent += allocation->bytesize;
    account.reservedHigh = std::max(account.reservedHigh, account.usedCurrent + account.deferredCurrent);
  }
  const auto status = releaseDeviceMemory(pointer);
  if (status != hipSuccess) return status;
  std::scoped_lock const guard{hipGraphMemoryMutex};
  allocation->released = true;
  if (const auto found = hipGraphMemoryAllocations.find(pointer); found != hipGraphMemoryAllocations.end() && found->second == allocation)
    hipGraphMemoryAllocations.erase(found);
  return hipSuccess;
}

} // namespace

extern "C" hipError_t hipStreamBeginCapture(hipStream_t stream, hipStreamCaptureMode mode) {
  if (!stream || sentinelStream(stream)) return remember(hipErrorStreamCaptureUnsupported);
  if (mode != hipStreamCaptureModeGlobal && mode != hipStreamCaptureModeThreadLocal && mode != hipStreamCaptureModeRelaxed)
    return remember(hipErrorInvalidValue);
  if (!validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  return remember(graphResult(captures.begin(stream, static_cast<gemstone::graph::CaptureMode>(mode))));
}
extern "C" hipError_t hipStreamEndCapture(hipStream_t stream, hipGraph_t *graph) {
  if (!graph) return remember(hipErrorInvalidValue);
  gemstone::graph::Graph *captured = nullptr;
  if (const auto outcome = captures.end(stream, captured); outcome != Outcome::Ok) return remember(graphResult(outcome));
  *graph = reinterpret_cast<hipGraph_t>(captured);
  hipRegisterGraph(*graph);
  return remember(hipSuccess);
}
extern "C" hipError_t hipStreamIsCapturing(hipStream_t stream, hipStreamCaptureStatus *status) {
  return remember(captureInfo(stream, status, nullptr, nullptr, nullptr, nullptr));
}
extern "C" hipError_t hipStreamGetCaptureInfo(hipStream_t stream, hipStreamCaptureStatus *status, unsigned long long *id) {
  return remember(captureInfo(stream, status, id, nullptr, nullptr, nullptr));
}
extern "C" hipError_t hipStreamGetCaptureInfo_v2(hipStream_t stream, hipStreamCaptureStatus *status, unsigned long long *id,
                                                 hipGraph_t *graph, const hipGraphNode_t **dependencies, size_t *count) {
  return remember(captureInfo(stream, status, id, graph, dependencies, count));
}
extern "C" hipError_t hipThreadExchangeStreamCaptureMode(hipStreamCaptureMode *mode) {
  if (!mode) return remember(hipErrorInvalidValue);
  std::swap(threadCaptureMode, *mode);
  return remember(hipSuccess);
}
extern "C" hipError_t hipLaunchHostFunc(hipStream_t stream, hipHostFn_t fn, void *userData) {
  if (!fn) return remember(hipErrorInvalidValue);
  if (!validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  return remember(enqueueCommand(stream, [=] {
    fn(userData);
    return hipSuccess;
  }));
}

extern "C" hipError_t hipGraphCreate(hipGraph_t *graph, unsigned int flags) {
  if (!graph || flags != 0) return remember(hipErrorInvalidValue);
  *graph = reinterpret_cast<hipGraph_t>(std::make_unique<gemstone::graph::Graph>().release());
  hipRegisterGraph(*graph);
  return remember(hipSuccess);
}
extern "C" hipError_t hipGraphDestroy(hipGraph_t graph) {
  {
    std::scoped_lock const guard{hipGraphMemoryMutex};
    hipGraphHandles.erase(graph);
  }
  userObjects().releaseHolder(graph);
  delete graphOf(graph);
  hipGraphReleaseUnreachable();
  return remember(hipSuccess);
}
extern "C" hipError_t hipGraphClone(hipGraph_t *clone, hipGraph_t original) {
  if (!clone || !original) return remember(hipErrorInvalidValue);
  for (const auto &node : graphOf(original)->nodes)
    if (node->kind == Kind::MemAlloc || node->kind == Kind::MemFree) return remember(hipErrorNotSupported);
  *clone = reinterpret_cast<hipGraph_t>(std::make_unique<gemstone::graph::Graph>(graphOf(original)->clone()).release());
  hipRegisterGraph(*clone);
  userObjects().shareHolder(original, *clone);
  return remember(hipSuccess);
}
extern "C" hipError_t hipGraphAddKernelNode(hipGraphNode_t *node, hipGraph_t graph, const hipGraphNode_t *dependencies, size_t count,
                                            const hipKernelNodeParams *params) {
  if (!params) return remember(hipErrorInvalidValue);
  gemstone::graph::Work work;
  std::string name;
  if (const auto status = recordKernel(*params, work, &name); status != hipSuccess) return remember(status);
  return remember(addNode(graph, node, Kind::Kernel, dependencies, count, std::move(work), KernelNodeParameters{.name = std::move(name)}));
}
extern "C" hipError_t hipGraphAddMemcpyNode(hipGraphNode_t *node, hipGraph_t graph, const hipGraphNode_t *dependencies, size_t count,
                                            const hipMemcpy3DParms *params) {
  if (!params) return remember(hipErrorInvalidValue);
  return remember(addNode(
      graph, node, Kind::Memcpy, dependencies, count, [copy = *params] { return hipMemcpy3D(&copy); },
      MemcpyNodeParameters{.destination = params->dstPtr.ptr, .source = params->srcPtr.ptr, .bytes = std::nullopt}));
}
extern "C" hipError_t hipGraphAddMemcpyNode1D(hipGraphNode_t *node, hipGraph_t graph, const hipGraphNode_t *dependencies, size_t count,
                                              void *destination, const void *source, size_t size, hipMemcpyKind kind) {
  return remember(addNode(
      graph, node, Kind::Memcpy, dependencies, count, [=] { return hipMemcpy(destination, source, size, kind); },
      MemcpyNodeParameters{.destination = destination, .source = source, .bytes = size}));
}
extern "C" hipError_t hipGraphAddMemsetNode(hipGraphNode_t *node, hipGraph_t graph, const hipGraphNode_t *dependencies, size_t count,
                                            const hipMemsetParams *params) {
  if (!params || (params->elementSize != 1 && params->elementSize != 2 && params->elementSize != 4)) return remember(hipErrorInvalidValue);
  auto *const destination = params->dst;
  const auto element = params->elementSize;
  const auto value = params->value;
  const auto width = params->width;
  const auto height = params->height;
  const auto pitch = height == 1 ? width * element : params->pitch;
  return remember(addNode(
      graph, node, Kind::Memset, dependencies, count, [=] { return memsetRows(destination, pitch, element, value, width, height); },
      MemsetNodeParameters{.value = value, .bytes = width * element * height}));
}
extern "C" hipError_t hipGraphAddHostNode(hipGraphNode_t *node, hipGraph_t graph, const hipGraphNode_t *dependencies, size_t count,
                                          const hipHostNodeParams *params) {
  if (!params || !params->fn) return remember(hipErrorInvalidValue);
  return remember(addNode(graph, node, Kind::Host, dependencies, count, [fn = params->fn, userData = params->userData] {
    fn(userData);
    return hipSuccess;
  }));
}
extern "C" hipError_t hipGraphAddEmptyNode(hipGraphNode_t *node, hipGraph_t graph, const hipGraphNode_t *dependencies, size_t count) {
  return remember(addNode(graph, node, Kind::Empty, dependencies, count, [] { return hipSuccess; }));
}
extern "C" hipError_t hipGraphAddMemAllocNode(hipGraphNode_t *pGraphNode, hipGraph_t graph, const hipGraphNode_t *pDependencies,
                                              size_t numDependencies, hipMemAllocNodeParams *pNodeParams) {
  if (!pGraphNode || !graph || !pNodeParams) return remember(hipErrorInvalidValue);
  if (numDependencies && !pDependencies) return remember(hipErrorInvalidValue);
  if (pNodeParams->poolProps.allocType != hipMemAllocationTypePinned) return remember(hipErrorInvalidValue);
  if (pNodeParams->poolProps.location.type != hipMemLocationTypeDevice || !validDevice(pNodeParams->poolProps.location.id))
    return remember(hipErrorInvalidValue);
  if (pNodeParams->bytesize == 0) return remember(hipErrorInvalidValue);
  const auto parameters = std::make_shared<HipMemAllocNodeParameters>();
  parameters->bytesize = pNodeParams->bytesize;
  parameters->poolProps = pNodeParams->poolProps;
  if (pNodeParams->accessDescCount && pNodeParams->accessDescs)
    parameters->accessDescs.assign(pNodeParams->accessDescs, pNodeParams->accessDescs + pNodeParams->accessDescCount);
  const auto allocation = std::make_shared<HipGraphAllocation>();
  allocation->bytesize = pNodeParams->bytesize;
  allocation->device = pNodeParams->poolProps.location.id;
  allocation->graph = graph;
  allocation->poolProps = pNodeParams->poolProps;
  allocation->accessDescs = parameters->accessDescs;
  if (const auto status = allocateDeviceMemory(&allocation->pointer, allocation->bytesize, allocation->device, nullptr);
      status != hipSuccess)
    return remember(status);
  {
    std::scoped_lock const guard{hipGraphMemoryMutex};
    hipGraphMemoryAllocations[allocation->pointer] = allocation;
  }
  parameters->allocation = allocation;
  parameters->pointer = allocation->pointer;
  const auto work = [allocation] { return hipGraphMemoryAllocateStep(allocation); };
  if (const auto status = addNode(graph, pGraphNode, Kind::MemAlloc, pDependencies, numDependencies, work, parameters);
      status != hipSuccess) {
    {
      std::scoped_lock const guard{hipGraphMemoryMutex};
      if (const auto found = hipGraphMemoryAllocations.find(allocation->pointer);
          found != hipGraphMemoryAllocations.end() && found->second == allocation)
        hipGraphMemoryAllocations.erase(found);
    }
    (void)releaseDeviceMemory(allocation->pointer);
    return remember(status);
  }
  allocation->node = *pGraphNode;
  pNodeParams->dptr = allocation->pointer;
  return remember(hipSuccess);
}
extern "C" hipError_t hipGraphMemAllocNodeGetParams(hipGraphNode_t node, hipMemAllocNodeParams *pNodeParams) {
  if (!node || !pNodeParams) return remember(hipErrorInvalidValue);
  const auto *target = reinterpret_cast<gemstone::graph::Node *>(node);
  if (target->kind != Kind::MemAlloc) return remember(hipErrorInvalidValue);
  const auto *kept = std::any_cast<std::shared_ptr<HipMemAllocNodeParameters>>(&target->parameters);
  if (!kept || !*kept) return remember(hipErrorInvalidValue);
  *pNodeParams = {};
  pNodeParams->bytesize = (*kept)->bytesize;
  pNodeParams->dptr = (*kept)->pointer;
  pNodeParams->poolProps = (*kept)->poolProps;
  pNodeParams->accessDescs = (*kept)->accessDescs.data();
  pNodeParams->accessDescCount = (*kept)->accessDescs.size();
  return remember(hipSuccess);
}
extern "C" hipError_t hipGraphAddMemFreeNode(hipGraphNode_t *pGraphNode, hipGraph_t graph, const hipGraphNode_t *pDependencies,
                                             size_t numDependencies, void *devPtr) {
  if (!pGraphNode || !graph) return remember(hipErrorInvalidValue);
  if (numDependencies && !pDependencies) return remember(hipErrorInvalidValue);
  std::shared_ptr<HipGraphAllocation> allocation;
  {
    std::scoped_lock const guard{hipGraphMemoryMutex};
    const auto found = hipGraphMemoryAllocations.find(devPtr);
    if (found == hipGraphMemoryAllocations.end()) return remember(hipErrorInvalidValue);
    allocation = found->second;
    if (allocation->hasFreeNode || allocation->released) return remember(hipErrorInvalidValue);
  }
  const auto parameters = std::make_shared<HipMemFreeNodeParameters>();
  parameters->pointer = devPtr;
  parameters->allocation = allocation;
  const auto work = [allocation] { return hipGraphMemoryFreeStep(allocation); };
  if (const auto status = addNode(graph, pGraphNode, Kind::MemFree, pDependencies, numDependencies, work, parameters); status != hipSuccess)
    return remember(status);
  std::scoped_lock const guard{hipGraphMemoryMutex};
  allocation->hasFreeNode = true;
  return remember(hipSuccess);
}
extern "C" hipError_t hipGraphMemFreeNodeGetParams(hipGraphNode_t node, void *devPtr) {
  if (!node || !devPtr) return remember(hipErrorInvalidValue);
  const auto *target = reinterpret_cast<gemstone::graph::Node *>(node);
  if (target->kind != Kind::MemFree) return remember(hipErrorInvalidValue);
  const auto *kept = std::any_cast<std::shared_ptr<HipMemFreeNodeParameters>>(&target->parameters);
  if (!kept || !*kept) return remember(hipErrorInvalidValue);
  *static_cast<void **>(devPtr) = (*kept)->pointer;
  return remember(hipSuccess);
}
extern "C" hipError_t hipDeviceGetGraphMemAttribute(int device, hipGraphMemAttributeType attr, void *value) {
  if (!value) return remember(hipErrorInvalidValue);
  if (!validDevice(device)) return remember(hipErrorInvalidDevice);
  std::scoped_lock const guard{hipGraphMemoryMutex};
  const auto &account = hipGraphAccount(device);
  switch (attr) {
    case hipGraphMemAttrUsedMemCurrent: *static_cast<uint64_t *>(value) = account.usedCurrent; break;
    case hipGraphMemAttrReservedMemCurrent: *static_cast<uint64_t *>(value) = account.usedCurrent + account.deferredCurrent; break;
    case hipGraphMemAttrUsedMemHigh: *static_cast<uint64_t *>(value) = account.usedHigh; break;
    case hipGraphMemAttrReservedMemHigh: *static_cast<uint64_t *>(value) = account.reservedHigh; break;
    default: return remember(hipErrorInvalidValue);
  }
  return remember(hipSuccess);
}
extern "C" hipError_t hipDeviceSetGraphMemAttribute(int device, hipGraphMemAttributeType attr, void *value) {
  if (!value) return remember(hipErrorInvalidValue);
  if (!validDevice(device)) return remember(hipErrorInvalidDevice);
  if (*static_cast<uint64_t *>(value) != 0) return remember(hipErrorInvalidValue);
  std::scoped_lock const guard{hipGraphMemoryMutex};
  auto &account = hipGraphAccount(device);
  switch (attr) {
    case hipGraphMemAttrUsedMemHigh: account.usedHigh = 0; break;
    case hipGraphMemAttrReservedMemHigh: account.reservedHigh = 0; break;
    default: return remember(hipErrorInvalidValue);
  }
  return remember(hipSuccess);
}
extern "C" hipError_t hipDeviceGraphMemTrim(int device) {
  if (!validDevice(device)) return remember(hipErrorInvalidDevice);
  if (const auto pending = waitCommands(); pending != hipSuccess) return remember(pending);
  {
    std::scoped_lock const guard{hipGraphMemoryMutex};
    hipGraphAccount(device).deferredCurrent = 0;
  }
  hipGraphReleaseUnreachable();
  return remember(hipSuccess);
}
extern "C" hipError_t hipGraphAddDependencies(hipGraph_t graph, const hipGraphNode_t *from, const hipGraphNode_t *to, size_t count) {
  return remember(graphResult(gemstone::graph::connect(graphOf(graph), from, to, count)));
}
extern "C" hipError_t hipGraphGetNodes(hipGraph_t graph, hipGraphNode_t *nodes, size_t *count) {
  if (!graph) return remember(hipErrorInvalidValue);
  return remember(graphResult(gemstone::graph::list(*graphOf(graph), nodes, count, false)));
}
extern "C" hipError_t hipGraphGetRootNodes(hipGraph_t graph, hipGraphNode_t *nodes, size_t *count) {
  if (!graph) return remember(hipErrorInvalidValue);
  return remember(graphResult(gemstone::graph::list(*graphOf(graph), nodes, count, true)));
}
extern "C" hipError_t hipGraphInstantiateWithFlags(hipGraphExec_t *exec, hipGraph_t graph, unsigned long long flags) {
  if (!exec || !graph) return remember(hipErrorInvalidValue);
  constexpr unsigned long long inert =
      hipGraphInstantiateFlagAutoFreeOnLaunch | hipGraphInstantiateFlagUpload | hipGraphInstantiateFlagUseNodePriority;
  if ((flags & ~inert) != 0) return remember(hipErrorNotSupported);
  *exec = reinterpret_cast<hipGraphExec_t>(
      std::make_unique<gemstone::graph::Exec>(gemstone::graph::Exec::instantiate(*graphOf(graph))).release());
  userObjects().shareHolder(graph, *exec);
  {
    std::scoped_lock const guard{hipGraphMemoryMutex};
    hipGraphExecAutoFree.emplace(*exec, (flags & hipGraphInstantiateFlagAutoFreeOnLaunch) != 0);
  }
  return remember(hipSuccess);
}
extern "C" hipError_t hipGraphInstantiate(hipGraphExec_t *exec, hipGraph_t graph, hipGraphNode_t *errorNode, char *log, size_t logSize) {
  const auto status = hipGraphInstantiateWithFlags(exec, graph, 0);
  if (status != hipSuccess) {
    if (errorNode) *errorNode = nullptr;
    if (log && logSize) log[0] = '\0';
  }
  return status;
}
extern "C" hipError_t hipGraphLaunch(hipGraphExec_t exec, hipStream_t stream) {
  if (!exec) return remember(hipErrorInvalidValue);
  if (!validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  bool autoFree = false;
  {
    std::scoped_lock const guard{hipGraphMemoryMutex};
    const auto found = hipGraphExecAutoFree.find(exec);
    autoFree = found != hipGraphExecAutoFree.end() && found->second;
  }
  const auto &steps = execOf(exec)->steps;
  for (const auto &step : steps)
    if (auto *const event = nodeEvent(step.kind, step.parameters); event && !commands().eventTicket(event))
      return remember(hipErrorInvalidResourceHandle);
  std::set<void *> freedInExec;
  for (const auto &step : steps)
    if (step.kind == Kind::MemFree)
      if (const auto *parameters = std::any_cast<std::shared_ptr<HipMemFreeNodeParameters>>(&step.parameters); parameters && *parameters)
        freedInExec.insert((*parameters)->pointer);
  {
    std::scoped_lock const guard{hipGraphMemoryMutex};
    for (const auto &step : steps) {
      if (step.kind != Kind::MemAlloc) continue;
      const auto *parameters = std::any_cast<std::shared_ptr<HipMemAllocNodeParameters>>(&step.parameters);
      if (!parameters || !*parameters) continue;
      const auto &allocated = **parameters;
      if (!allocated.allocation) continue;
      const bool freed = freedInExec.contains(allocated.pointer);
      if (!freed && (allocated.allocation->pendingLive || allocated.allocation->released)) return remember(hipErrorInvalidValue);
      if (!freed) allocated.allocation->pendingLive = true;
    }
  }
  for (const auto &step : steps) {
    if (step.kind != Kind::EventRecord)
      if (const auto status = enqueueCommand(stream, step.work, step.kind, step.parameters); status != hipSuccess) return remember(status);
    if (auto *const event = nodeEvent(step.kind, step.parameters))
      if (const auto status = hipEventRecord(event, stream); status != hipSuccess) return remember(status);
  }
  if (!autoFree) return remember(hipSuccess);
  for (const auto &step : steps) {
    if (step.kind != Kind::MemAlloc) continue;
    const auto *parameters = std::any_cast<std::shared_ptr<HipMemAllocNodeParameters>>(&step.parameters);
    if (!parameters || !*parameters) continue;
    const auto &allocated = **parameters;
    if (!allocated.allocation) continue;
    {
      std::scoped_lock const guard{hipGraphMemoryMutex};
      if (freedInExec.contains(allocated.pointer)) continue;
      if (!allocated.allocation->pendingLive) continue;
      allocated.allocation->pendingLive = false;
    }
    const auto allocation = allocated.allocation;
    if (const auto status = enqueueCommand(stream, [allocation] { return hipGraphMemoryFreeStep(allocation); }); status != hipSuccess)
      return remember(status);
  }
  return remember(hipSuccess);
}
extern "C" hipError_t hipGraphExecDestroy(hipGraphExec_t exec) {
  {
    std::scoped_lock const guard{hipGraphMemoryMutex};
    hipGraphExecAutoFree.erase(exec);
  }
  userObjects().releaseHolder(exec);
  delete execOf(exec);
  hipGraphReleaseUnreachable();
  return remember(hipSuccess);
}
extern "C" hipError_t hipGraphExecKernelNodeSetParams(hipGraphExec_t exec, hipGraphNode_t node, const hipKernelNodeParams *params) {
  if (!exec || !params) return remember(hipErrorInvalidValue);
  gemstone::graph::Work work;
  if (const auto status = recordKernel(*params, work); status != hipSuccess) return remember(status);
  return remember(graphResult(execOf(exec)->replaceKernel(reinterpret_cast<gemstone::graph::Node *>(node), std::move(work))));
}
extern "C" hipError_t hipGraphExecUpdate(hipGraphExec_t exec, hipGraph_t graph, hipGraphNode_t *errorNode,
                                         hipGraphExecUpdateResult *result) {
  if (!exec || !graph) return remember(hipErrorInvalidValue);
  const auto outcome = execOf(exec)->update(*graphOf(graph));
  if (errorNode) *errorNode = nullptr;
  if (result) *result = outcome == Outcome::Ok ? hipGraphExecUpdateSuccess : hipGraphExecUpdateErrorTopologyChanged;
  return remember(graphResult(outcome));
}

extern "C" hipError_t hipModuleLoadData(hipModule_t *module, const void *image) {
  if (!module || !image) return remember(hipErrorInvalidValue);
  *module = nullptr;
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  auto loaded = createModule(image);
  if (traceModules())
    std::fprintf(stderr, "Gemstone HIP module load image=%p loaded=%d error=%s\n", image, loaded->loaded ? 1 : 0, loaded->error.c_str());
  return remember(publishModule(std::move(loaded), module));
}

extern "C" hipError_t hipModuleLoad(hipModule_t *module, const char *fname) {
  if (!module || !fname) return remember(hipErrorInvalidValue);
  *module = nullptr;
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  std::ifstream file(fname, std::ios::binary);
  if (!file) return remember(hipErrorFileNotFound);
  auto loaded = std::make_shared<Module>();
  loaded->fileImage.assign(std::istreambuf_iterator<char>(file), std::istreambuf_iterator<char>());
  if (loaded->fileImage.size() < EI_NIDENT) return remember(hipErrorInvalidImage);
  if (selectImage(*loaded, loaded->fileImage.data(), loaded->fileImage.size())) loadModule(*loaded, currentDevice);
  return remember(publishModule(std::move(loaded), module));
}

extern "C" hipError_t hipModuleLoadDataEx(hipModule_t *module, const void *image, unsigned int, hipJitOption *, void **) {
  return hipModuleLoadData(module, image);
}

extern "C" hipError_t hipModuleLoadFatBinary(hipModule_t *module, const void *fatbin) { return hipModuleLoadData(module, fatbin); }

extern "C" hipError_t hipModuleUnload(hipModule_t module) {
  if (const auto pending = waitCommands(); pending != hipSuccess) return remember(pending);
  if (!module) return remember(hipErrorInvalidValue);
  delete moduleHandle(module);
  return remember(hipSuccess);
}

extern "C" hipError_t hipModuleGetFunction(hipFunction_t *function, hipModule_t module, const char *name) {
  if (!function || !module || !name) return remember(hipErrorInvalidValue);
  *function = nullptr;
  auto *handle = moduleHandle(module);
  if (!handle->module || !handle->module->loaded) return remember(hipErrorInvalidResourceHandle);
  std::shared_ptr<Module> selected = handle->module;
  auto kernel = resolveModuleKernel(*selected, name, currentDevice);
  if (!kernel) {
    std::vector<std::weak_ptr<Module>> candidates;
    {
      std::scoped_lock const guard(state().lock);
      candidates = state().driverModules;
    }
    std::vector<std::weak_ptr<Module>> live;
    for (const auto &candidate : candidates) {
      const auto module = candidate.lock();
      if (!module) continue;
      live.push_back(candidate);
      const auto global = resolveModuleKernel(*module, name, currentDevice);
      if (global && !kernel) {
        selected = module;
        kernel = global;
      }
    }
    {
      std::scoped_lock const guard(state().lock);
      // Keep modules registered while this thread was resolving.
      for (const auto &entry : state().driverModules) {
        const bool present = live ^ exists([&](const auto &kept) { return !kept.owner_before(entry) && !entry.owner_before(kept); });
        if (!present) live.push_back(entry);
      }
      state().driverModules = std::move(live);
    }
  }
  if (traceModules())
    std::fprintf(stderr, "Gemstone HIP module function module=%p name=%s found=%d\n", static_cast<void *>(handle), name, kernel ? 1 : 0);
  if (traceModules() && !kernel) {
    const std::string requested(name);
    const size_t separator = requested.find("_FSSC");
    const std::string prefix = requested.substr(0, separator);
    selected->metadata | filter([&](const auto &candidate) { return candidate.name ^ starts_with(prefix); }) | take(8)
        | for_each([](const auto &candidate) { std::fprintf(stderr, "Gemstone HIP nearby module function=%s\n", candidate.name.c_str()); });
  }
  if (!kernel) return remember(hipErrorNotFound);
  auto *result = new (std::nothrow) FunctionHandle{.module = std::move(selected), .kernel = std::move(kernel)};
  if (!result) return remember(hipErrorOutOfMemory);
  *function = reinterpret_cast<hipFunction_t>(result);
  return remember(hipSuccess);
}

extern "C" hipError_t hipModuleGetGlobal(hipDeviceptr_t *dptr, size_t *bytes, hipModule_t module, const char *name) {
  if (!module || !name) return remember(hipErrorInvalidValue);
  auto *handle = moduleHandle(module);
  if (!handle->module || !handle->module->loaded) return remember(hipErrorInvalidResourceHandle);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  if (!ensureModuleLoaded(handle->module, currentDevice)) return remember(hipErrorInvalidImage);
  hsa_executable_t executable{};
  {
    std::scoped_lock const guard(handle->module->lock);
    executable = handle->module->instances[static_cast<size_t>(currentDevice)].executable;
  }
  if (executable.handle == 0) return remember(hipErrorInvalidResourceHandle);
  hsa_executable_symbol_t symbol{};
  const hsa_agent_t agent = gpuAgent(currentDevice);
  if (hsa_executable_get_symbol_by_name(executable, name, &agent, &symbol) != HSA_STATUS_SUCCESS) return remember(hipErrorNotFound);
  hsa_symbol_kind_t kind{};
  uint32_t size = 0;
  uint64_t address = 0;
  if (hsa_executable_symbol_get_info(symbol, HSA_EXECUTABLE_SYMBOL_INFO_TYPE, &kind) != HSA_STATUS_SUCCESS
      || kind != HSA_SYMBOL_KIND_VARIABLE
      || hsa_executable_symbol_get_info(symbol, HSA_EXECUTABLE_SYMBOL_INFO_VARIABLE_SIZE, &size) != HSA_STATUS_SUCCESS
      || hsa_executable_symbol_get_info(symbol, HSA_EXECUTABLE_SYMBOL_INFO_VARIABLE_ADDRESS, &address) != HSA_STATUS_SUCCESS)
    return remember(hipErrorNotFound);
  if (dptr) *dptr = reinterpret_cast<hipDeviceptr_t>(address);
  if (bytes) *bytes = size;
  return remember(hipSuccess);
}

extern "C" hipError_t hipModuleLaunchKernel(hipFunction_t function, unsigned int gridX, unsigned int gridY, unsigned int gridZ,
                                            unsigned int blockX, unsigned int blockY, unsigned int blockZ, unsigned int shared,
                                            hipStream_t stream, void **args, void **extra) {
  if (!function) return remember(hipErrorInvalidDeviceFunction);
  auto *functionState = functionHandle(function);
  if (!functionState->module || !functionState->module->loaded) return remember(hipErrorInvalidResourceHandle);
  LaunchBuffer launchBuffer;
  if (!parseLaunchBuffer(extra, launchBuffer)) return remember(hipErrorInvalidValue);
  if (traceModules())
    std::fprintf(stderr, "Gemstone HIP module launch f=%p grid=%u,%u,%u block=%u,%u,%u args=%p\n", static_cast<void *>(function), gridX,
                 gridY, gridZ, blockX, blockY, blockZ, static_cast<void *>(args));
  if (oversizedBlock(dim3(blockX, blockY, blockZ))) return remember(hipErrorInvalidValue);
  return dispatchKernel(functionState->kernel, dim3(gridX, gridY, gridZ), dim3(blockX, blockY, blockZ), args, shared, stream, launchBuffer);
}

extern "C" hipError_t hipModuleGetFunctionCount(unsigned int *count, hipModule_t module) {
  if (!count || !module) return remember(hipErrorInvalidValue);
  auto *handle = moduleHandle(module);
  if (!handle->module) return remember(hipErrorInvalidResourceHandle);
  *count = static_cast<unsigned int>(handle->module->metadata.size());
  return remember(hipSuccess);
}

extern "C" hipError_t hipModuleOccupancyMaxActiveBlocksPerMultiprocessor(int *blocks, hipFunction_t function, int blockSize,
                                                                         size_t shared) {
  if (!blocks || !function || blockSize <= 0) return remember(hipErrorInvalidValue);
  if (!functionHandle(function)->kernel || !functionHandle(function)->module->loaded) return remember(hipErrorInvalidDeviceFunction);
  *blocks = residentBlocks(static_cast<uint64_t>(blockSize), shared);
  return remember(hipSuccess);
}
extern "C" hipError_t hipModuleOccupancyMaxPotentialBlockSize(int *minGridSize, int *blockSize, hipFunction_t function, size_t shared,
                                                              int blockSizeLimit) {
  if (!minGridSize || !blockSize || !function) return remember(hipErrorInvalidValue);
  if (!functionHandle(function)->kernel || !functionHandle(function)->module->loaded) return remember(hipErrorInvalidDeviceFunction);
  return remember(potentialBlockSize(minGridSize, blockSize, *functionHandle(function)->kernel, shared, blockSizeLimit));
}
extern "C" hipError_t hipModuleLaunchCooperativeKernel(hipFunction_t function, unsigned int gridX, unsigned int gridY, unsigned int gridZ,
                                                       unsigned int blockX, unsigned int blockY, unsigned int blockZ, unsigned int shared,
                                                       hipStream_t stream, void **args) {
  if (!function) return remember(hipErrorInvalidDeviceFunction);
  auto *functionState = functionHandle(function);
  if (!functionState->module || !functionState->module->loaded) return remember(hipErrorInvalidResourceHandle);
  return dispatchCooperative(functionState->kernel, dim3(gridX, gridY, gridZ), dim3(blockX, blockY, blockZ), args, shared, stream);
}
extern "C" GEMSTONE_PUBLIC_API hipError_t hipExtModuleLaunchKernel(hipFunction_t function, uint32_t globalX, uint32_t globalY,
                                                                   uint32_t globalZ, uint32_t localX, uint32_t localY, uint32_t localZ,
                                                                   size_t shared, hipStream_t stream, void **args, void **extra,
                                                                   hipEvent_t start, hipEvent_t stop, uint32_t) {
  if (!function) return remember(hipErrorInvalidDeviceFunction);
  auto *functionState = functionHandle(function);
  if (!functionState->module || !functionState->module->loaded) return remember(hipErrorInvalidResourceHandle);
  if (globalX == 0 || globalY == 0 || globalZ == 0 || globalX > MaxGridDimension || globalY > MaxGridDimension || globalZ > MaxGridDimension
      || !validBlock(dim3(localX, localY, localZ)))
    return remember(hipErrorInvalidConfiguration);
  LaunchBuffer launchBuffer;
  if (!parseLaunchBuffer(extra, launchBuffer)) return remember(hipErrorInvalidValue);
  if (traceModules())
    std::fprintf(stderr, "Gemstone HIP ext module launch f=%p global=%u,%u,%u local=%u,%u,%u args=%p\n", static_cast<void *>(function),
                 globalX, globalY, globalZ, localX, localY, localZ, static_cast<void *>(args));
  const dim3 global(globalX, globalY, globalZ);
  // Like the vendor extended launch path, fit a nominal workgroup inside a smaller whole grid.
  const dim3 local(std::min(localX, globalX), std::min(localY, globalY), std::min(localZ, globalZ));
  if (start && !recordStreamEvent(start, stream)) return remember(hipErrorInvalidResourceHandle);
  const hipError_t status = dispatchKernel(
      functionState->kernel, dim3(workgroupCount(globalX, local.x), workgroupCount(globalY, local.y), workgroupCount(globalZ, local.z)),
      local, args, shared, stream, launchBuffer, &global);
  if (stop && !recordStreamEvent(stop, stream)) return remember(hipErrorInvalidResourceHandle);
  return status;
}

extern "C" hipError_t hipEventCreateWithFlags(hipEvent_t *event, unsigned int flags) {
  constexpr unsigned releaseScopes = hipEventReleaseToDevice | hipEventReleaseToSystem | hipEventDisableSystemFence;
  constexpr unsigned supported = hipEventBlockingSync | hipEventDisableTiming | hipEventInterprocess | releaseScopes;
  const bool interprocess = (flags & hipEventInterprocess) != 0;
  if (!event || (flags & ~supported) != 0 || std::popcount(flags & releaseScopes) > 1
      || (interprocess && (flags & hipEventDisableTiming) == 0))
    return remember(hipErrorInvalidValue);
  auto *const created = static_cast<hipEvent_t>(commands().createEvent((flags & hipEventDisableTiming) == 0));
  if (interprocess && !shareEvent(created)) {
    commands().destroyEvent(created);
    return remember(hipErrorOutOfMemory);
  }
  *event = created;
  return remember(hipSuccess);
}
extern "C" hipError_t hipEventCreate(hipEvent_t *event) { return hipEventCreateWithFlags(event, 0); }
extern "C" hipError_t hipEventDestroy(hipEvent_t event) {
  ipcEvents().erase(event);
  return remember(commands().destroyEvent(event) ? hipSuccess : hipErrorInvalidResourceHandle);
}
extern "C" hipError_t hipEventRecordWithFlags(hipEvent_t event, hipStream_t stream, unsigned int) {
  if (!validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  if (const auto captured = captures.recordEvent(event, stream)) return remember(graphResult(*captured));
  return remember(recordStreamEvent(event, stream) ? hipSuccess : hipErrorInvalidResourceHandle);
}
extern "C" hipError_t hipEventRecord(hipEvent_t event, hipStream_t stream) { return hipEventRecordWithFlags(event, stream, 0); }
extern "C" hipError_t hipEventSynchronize(hipEvent_t event) {
  const auto ticket = commands().eventTicket(event);
  if (!ticket) return remember(hipErrorInvalidResourceHandle);
  if (const auto shared = ipcEvents().find(event)) {
    commands().blocking([&] { awaitCompletion(*shared->state, shared->state->recorded.load()); });
    return remember(hipSuccess);
  }
  return remember(static_cast<hipError_t>(commands().wait(*ticket)));
}
extern "C" hipError_t hipEventQuery(hipEvent_t event) {
  const auto ticket = commands().eventTicket(event);
  if (!ticket) return remember(hipErrorInvalidResourceHandle);
  if (const auto shared = ipcEvents().find(event))
    return remember(shared->state->completed.load() >= shared->state->recorded.load() ? hipSuccess : hipErrorNotReady);
  return remember(static_cast<hipError_t>(commands().query(*ticket, hipErrorNotReady)));
}
extern "C" hipError_t hipEventElapsedTime(float *milliseconds, hipEvent_t start, hipEvent_t stop) {
  if (!milliseconds) return remember(hipErrorInvalidValue);
  const auto interval = commands().elapsed(start, stop);
  if (!interval) return remember(hipErrorInvalidResourceHandle);
  switch (interval->state) {
    case gemstone::CommandQueue::Elapsed::Measured: *milliseconds = interval->milliseconds; return remember(hipSuccess);
    case gemstone::CommandQueue::Elapsed::Pending: return remember(hipErrorNotReady);
    case gemstone::CommandQueue::Elapsed::Unusable: return remember(hipErrorInvalidResourceHandle);
  }
  return remember(hipErrorInvalidResourceHandle);
}

extern "C" GEMSTONE_PUBLIC_API void **__hipRegisterFatBinary(const void *fatbin) {
  // Compiler-generated unregister callbacks are registered after this call.
  // Construct the queue first so its destructor runs after those callbacks.
  (void)commands();
  auto module = std::make_shared<Module>();
  module->fatbin = fatbin;
  void **token = &module->token;
  {
    auto &runtime = state();
    std::scoped_lock const guard(runtime.lock);
    runtime.modules.emplace(token, module);
  }
  if (traceModules()) std::fprintf(stderr, "Gemstone HIP fatbinary=%p registered lazily\n", fatbin);
  return token;
}

extern "C" GEMSTONE_PUBLIC_API void __hipRegisterFunction(void **modules, const void *hostFunction, char *, const char *deviceName,
                                                          unsigned int, uint3 *, uint3 *, dim3 *, dim3 *, int *) {
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  const auto module = findModule(modules);
  if (!module || !hostFunction || !deviceName) return;
  runtime.kernels.insert_or_assign(hostFunction, FunctionBinding{.module = module, .name = deviceName, .kernels = {}});
}

extern "C" GEMSTONE_PUBLIC_API void __hipRegisterVar(void **modules, void *var, char *, char *deviceName, int, size_t size, int, int) {
  if (!modules || !var || size == 0) return;
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  const auto module = findModule(modules);
  if (!module) return;
  const auto [iterator, inserted] = runtime.variables.insert_or_assign(
      var, Variable{.host = var, .deviceName = !deviceName ? std::string{} : std::string(deviceName), .size = size, .module = module});
  (void)iterator;
  if (inserted) module->variables.push_back(var);
}

extern "C" GEMSTONE_PUBLIC_API void __hipRegisterManagedVar(void *modules, void **pointer, void *initValue, const char *name, size_t size,
                                                            unsigned align) {
  if (!modules || !pointer || !name || size == 0) return;
  std::shared_ptr<Module> module;
  {
    auto &runtime = state();
    std::scoped_lock const guard(runtime.lock);
    const auto found = runtime.modules.find(static_cast<void **>(modules));
    if (found == runtime.modules.end()) {
      std::fprintf(stderr, "Gemstone HIP cannot register managed variable %s: unknown module\n", name);
      return;
    }
    module = found->second;
  }
  hsa_agent_t cpu{};
  hsa_region_t region{};
  if (!ensureInitialised() || hsa_iterate_agents(findAgent<HSA_DEVICE_TYPE_CPU>, &cpu) != HSA_STATUS_INFO_BREAK
      || hsa_agent_iterate_regions(cpu, findRegion<HSA_REGION_GLOBAL_FLAG_FINE_GRAINED>, &region) != HSA_STATUS_INFO_BREAK) {
    std::fprintf(stderr, "Gemstone HIP cannot register managed variable %s: no host memory region\n", name);
    return;
  }
  const size_t alignment = align == 0 ? 1 : align;
  if (size > SIZE_MAX - alignment) {
    std::fprintf(stderr, "Gemstone HIP cannot register managed variable %s: size overflows\n", name);
    return;
  }
  void *base = nullptr;
  if (hsa_memory_allocate(region, size + alignment, &base) != HSA_STATUS_SUCCESS) {
    std::fprintf(stderr, "Gemstone HIP cannot register managed variable %s: allocation failed\n", name);
    return;
  }
  void *host = reinterpret_cast<void *>((reinterpret_cast<uintptr_t>(base) + alignment - 1) & ~(static_cast<uintptr_t>(alignment) - 1));
  if (initValue) std::memcpy(host, initValue, size);
  else std::memset(host, 0, size);
  {
    std::scoped_lock const guard(module->lock);
    module->managedVariables.push_back({.name = name, .host = host, .base = base});
    std::vector<hsa_executable_t> written;
    for (const auto &instance : module->instances) {
      if (instance.executable.handle == 0) continue;
      if (gemstone_hsa_executable_write_global(instance.executable, name, &host, sizeof(host), 0) != HSA_STATUS_SUCCESS) {
        const void *cleared = nullptr;
        for (const auto executable : written)
          (void)gemstone_hsa_executable_write_global(executable, name, &cleared, sizeof(cleared), 0);
        module->managedVariables.pop_back();
        (void)hsa_memory_free(base);
        *pointer = nullptr;
        std::fprintf(stderr, "Gemstone HIP cannot register managed variable %s: device slot rejected it\n", name);
        return;
      }
      written.push_back(instance.executable);
    }
  }
  *pointer = host;
}

extern "C" GEMSTONE_PUBLIC_API void __hipUnregisterFatBinary(void **modules) {
  (void)waitCommands();
  auto &runtime = state();
  std::shared_ptr<Module> module;
  std::vector<ManagedVariable> managed;
  {
    std::scoped_lock const guard(runtime.lock);
    const auto found = runtime.modules.find(modules);
    if (found == runtime.modules.end()) return;
    module = found->second;
    runtime.modules.erase(found);
    if (module) {
      for (auto iterator = runtime.kernels.begin(); iterator != runtime.kernels.end();) {
        if (iterator->second.module == module) iterator = runtime.kernels.erase(iterator);
        else ++iterator;
      }
      for (const void *variable : module->variables)
        runtime.variables.erase(variable);
      managed = std::move(module->managedVariables);
      module->managedVariables.clear();
    }
  }
  for (const auto &variable : managed)
    (void)hsa_memory_free(variable.base);
}

/** A linear image in device memory, 256-byte aligned as image descriptors address it, its mip levels as images::level
 * places them. A level view of a GFX9 mipmapped array keeps the array it views.
 */
struct hipArray {
  void *allocation = nullptr;
  void *data = nullptr;
  hipChannelFormatDesc desc{};
  gemstone::hsa::images::Format format{};
  gemstone::hsa::images::ImageType type{};
  size_t width = 0, height = 0, depth = 0, pitch = 0, sliceRows = 0;
  unsigned flags = 0;
  uint32_t levels = 1;
  const hipArray *chain = nullptr;
  uint32_t level = 0;
  uint64_t resets = 0;
};

namespace {

/** The image a mipmapped array's data points at, which owns the allocation, and a view of each of its levels. */
struct MipmappedImage {
  hipArray image;
  std::vector<std::unique_ptr<hipArray>> levels;
};

uint64_t resetCount() {
  std::scoped_lock const guard(state().lock);
  return state().resets;
}

hipError_t releaseImage(const hipArray &image) { return image.resets == resetCount() ? hipFree(image.allocation) : hipSuccess; }

const hipArray *mipmapBase(hipMipmappedArray_const_t mipmappedArray) {
  if (!mipmappedArray || !mipmappedArray->data) return nullptr;
  return &static_cast<const MipmappedImage *>(mipmappedArray->data)->image;
}

namespace images = gemstone::hsa::images;

images::Generation imageGeneration() { return images::generation(gemstone::hsa::targetArch()); }

std::optional<images::Format> imageFormat(const hipChannelFormatDesc &desc, bool normalised) {
  images::Kind kind{};
  switch (desc.f) {
    case hipChannelFormatKindSigned: kind = images::Kind::Signed; break;
    case hipChannelFormatKindUnsigned: kind = images::Kind::Unsigned; break;
    case hipChannelFormatKindFloat: kind = images::Kind::Float; break;
    default: return std::nullopt;
  }
  return images::format(images::Channels{.x = desc.x, .y = desc.y, .z = desc.z, .w = desc.w, .kind = kind}, normalised);
}

/** Allocates `image`'s levels, its fields but its storage set. */
hipError_t allocateImage(hipArray &image) {
  const auto generation = imageGeneration();
  const size_t bytes = images::bytes(generation, image.format, image.type, image.width, image.height, image.depth, image.levels);
  if (const auto status = hipMalloc(&image.allocation, bytes + images::RowAlignment); status != hipSuccess) return status;
  const auto address = reinterpret_cast<uintptr_t>(image.allocation);
  image.data = reinterpret_cast<void *>((address + images::RowAlignment - 1) / images::RowAlignment * images::RowAlignment);
  const auto base = images::level(generation, image.format, image.type, image.width, image.height, image.depth, image.levels, 0);
  image.pitch = base.pitch;
  image.sliceRows = base.sliceRows;
  return hipSuccess;
}

std::optional<hipArray> describeArray(const hipChannelFormatDesc *desc, images::ImageType type, size_t width, size_t height, size_t depth,
                                      unsigned flags) {
  if (!desc || width == 0) return std::nullopt;
  const auto format = imageFormat(*desc, false);
  if (!format) return std::nullopt;
  hipArray described{};
  described.desc = *desc;
  described.format = *format;
  described.type = type;
  described.width = width;
  described.height = height;
  described.depth = depth;
  described.flags = flags;
  return described;
}

hipError_t allocateArray(hipArray_t *array, const hipChannelFormatDesc *desc, images::ImageType type, size_t width, size_t height,
                         size_t depth, unsigned flags) {
  auto described = describeArray(desc, type, width, height, depth, flags);
  if (!array || !described) return hipErrorInvalidValue;
  if (const auto status = allocateImage(*described); status != hipSuccess) return status;
  described->resets = resetCount();
  *array = new hipArray(*described);
  return hipSuccess;
}

/** The array type an extent and flags name, as hipMalloc3DArray takes them. */
std::optional<images::ImageType> arrayType(const hipExtent &extent, unsigned flags) {
  const bool layered = (flags & hipArrayLayered) != 0;
  if (layered && extent.depth == 0) return std::nullopt;
  if (layered) return extent.height == 0 ? images::ImageType::Lines : images::ImageType::Planes;
  if (extent.depth != 0) return images::ImageType::Volume;
  return extent.height != 0 ? images::ImageType::Plane : images::ImageType::Line;
}

template <typename Byte>
hipError_t copySlices(hipArray_const_t array, size_t x, size_t y, Byte *memory, size_t memoryPitch, size_t width, size_t rows,
                      hipMemcpyKind kind) {
  for (;;) {
    const size_t row = y % array->height;
    const size_t run = array->sliceRows == array->height ? rows : std::min(rows, array->height - row);
    auto *image = static_cast<unsigned char *>(array->data) + ((((y / array->height) * array->sliceRows) + row) * array->pitch) + x;
    hipError_t status{};
    if constexpr (std::is_const_v<Byte>) status = copyPitched(image, array->pitch, 0, memory, memoryPitch, 0, width, run, 1, kind);
    else status = copyPitched(memory, memoryPitch, 0, image, array->pitch, 0, width, run, 1, kind);
    if (status != hipSuccess) return status;
    y += run;
    memory += run * memoryPitch;
    rows -= run;
    if (rows == 0) return hipSuccess;
  }
}

/** Copies `bytes` row-major into `array` from const memory, or out of it otherwise, from byte `x` of row `y`, wrapping at
 * the end of each row: a partial first row, the whole rows, then a partial last row.
 */
template <typename Byte> hipError_t copyRows(hipArray_const_t array, size_t x, size_t y, Byte *other, size_t bytes, hipMemcpyKind kind) {
  const size_t rowBytes = array ? array->width * array->format.bytes : 0;
  if (!array || (!other && bytes != 0) || x >= rowBytes) return hipErrorInvalidValue;
  const size_t head = std::min(bytes, rowBytes - x);
  const size_t whole = (bytes - head) / rowBytes;
  const size_t tail = (bytes - head) % rowBytes;
  if (bytes != 0 && y + 1 + whole + (tail != 0 ? 1 : 0) > array->height * array->depth) return hipErrorInvalidValue;
  if (const auto status = copySlices(array, x, y, other, head, head, 1, kind); status != hipSuccess) return status;
  if (const auto status = copySlices(array, 0, y + 1, other + head, rowBytes, rowBytes, whole, kind); status != hipSuccess) return status;
  return copySlices(array, 0, y + 1 + whole, other + head + (whole * rowBytes), tail, tail, 1, kind);
}

/** A device copy of `words`, the object handle HIP's device functions read descriptors through. */
template <size_t N> hipError_t deviceObject(const std::array<uint32_t, N> &words, void **object) {
  if (const auto status = hipMalloc(object, sizeof(words)); status != hipSuccess) return status;
  // no queued work can read a fresh object, so the write need not wait for it
  return remember(mapHsa(hsa_memory_copy(*object, words.data(), sizeof(words))));
}

images::AddressMode addressMode(hipTextureAddressMode mode) {
  switch (mode) {
    case hipAddressModeClamp: return images::AddressMode::ClampLastTexel;
    case hipAddressModeMirror: return images::AddressMode::Mirror;
    case hipAddressModeBorder: return images::AddressMode::ClampBorder;
    default: return images::AddressMode::Wrap;
  }
}

/** The sampler a texture description asks for over an image of `levels` mip levels; without a description, point sampling clamped. */
images::Sampler samplerOf(const hipTextureDesc *desc, uint32_t levels) {
  if (!desc)
    return images::Sampler{
        .address = {images::AddressMode::ClampLastTexel, images::AddressMode::ClampLastTexel, images::AddressMode::ClampLastTexel},
        .filter = images::Filter::Point,
        .mip = images::MipFilter::None,
        .normalised = false,
        .minLod = 0.0F,
        .maxLod = 0.0F,
        .lodBias = 0.0F};
  const auto mip = [&] {
    if (levels <= 1) return images::MipFilter::None;
    if (desc->mipmapFilterMode == hipFilterModeLinear) return images::MipFilter::Linear;
    return images::MipFilter::Point;
  }();
  return images::Sampler{
      .address = {addressMode(desc->addressMode[0]), addressMode(desc->addressMode[1]), addressMode(desc->addressMode[2])},
      .filter = desc->filterMode == hipFilterModeLinear ? images::Filter::Linear : images::Filter::Point,
      .mip = mip,
      .normalised = desc->normalizedCoords != 0,
      .minLod = desc->minMipmapLevelClamp,
      .maxLod = desc->maxMipmapLevelClamp,
      .lodBias = desc->mipmapLevelBias};
}

/** An image object: the descriptor, then the channel type, channel order and width the device libraries read back, then the sampler. */
std::array<uint32_t, HIP_TEXTURE_OBJECT_SIZE_DWORD> arrayObject(const hipArray &array, const hipTextureDesc *texture = nullptr) {
  const hipArray &image = array.chain ? *array.chain : array;
  const auto only = array.chain ? std::optional(array.level) : std::nullopt;
  const auto descriptor = images::image(imageGeneration(), reinterpret_cast<uint64_t>(image.data), array.format, image.type, image.width,
                                        image.height, image.depth, image.pitch, image.levels, only);
  std::array<uint32_t, HIP_TEXTURE_OBJECT_SIZE_DWORD> words{};
  std::copy(descriptor.begin(), descriptor.end(), words.begin());
  words[8] = array.format.channelType;
  words[9] = array.format.channelOrder;
  words[10] = static_cast<uint32_t>(array.width);
  const auto sampler = images::sampler(imageGeneration(), samplerOf(texture, array.levels));
  std::copy(sampler.begin(), sampler.end(), words.begin() + HIP_SAMPLER_OBJECT_OFFSET_DWORD);
  return words;
}

} // namespace

extern "C" struct hipChannelFormatDesc hipCreateChannelDesc(int x, int y, int z, int w, enum hipChannelFormatKind f) {
  return hipChannelFormatDesc{.x = x, .y = y, .z = z, .w = w, .f = f};
}

extern "C" hipError_t hipMallocArray(hipArray_t *array, const hipChannelFormatDesc *desc, size_t width, size_t height, unsigned int flags) {
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  return remember(allocateArray(array, desc, height == 0 ? images::ImageType::Line : images::ImageType::Plane, width,
                                std::max<size_t>(height, 1), 1, flags));
}

extern "C" hipError_t hipMalloc3DArray(hipArray_t *array, const struct hipChannelFormatDesc *desc, struct hipExtent extent,
                                       unsigned int flags) {
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  const auto type = arrayType(extent, flags);
  if (!type) return remember(hipErrorInvalidValue);
  return remember(
      allocateArray(array, desc, *type, extent.width, std::max<size_t>(extent.height, 1), std::max<size_t>(extent.depth, 1), flags));
}

extern "C" hipError_t hipMallocMipmappedArray(hipMipmappedArray_t *mipmappedArray, const struct hipChannelFormatDesc *desc,
                                              struct hipExtent extent, unsigned int numLevels, unsigned int flags) {
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  const auto type = arrayType(extent, flags);
  if (!mipmappedArray || !type) return remember(hipErrorInvalidValue);
  const size_t height = std::max<size_t>(extent.height, 1);
  const size_t depth = std::max<size_t>(extent.depth, 1);
  auto described = describeArray(desc, *type, extent.width, height, depth, flags);
  if (!described) return remember(hipErrorInvalidValue);
  described->levels = std::clamp(numLevels, 1U, images::levels(*type, extent.width, height, depth));
  auto image = std::make_unique<MipmappedImage>();
  described->resets = resetCount();
  image->image = *described;
  if (const auto status = allocateImage(image->image); status != hipSuccess) return remember(status);
  for (uint32_t index = 0; index < image->image.levels; ++index) {
    const auto found =
        images::level(imageGeneration(), image->image.format, *type, extent.width, height, depth, image->image.levels, index);
    auto view = std::make_unique<hipArray>(image->image);
    view->allocation = nullptr;
    view->data = static_cast<unsigned char *>(image->image.data) + found.offset;
    view->width = found.width;
    view->height = found.height;
    view->depth = found.depth;
    view->pitch = found.pitch;
    view->sliceRows = found.sliceRows;
    view->levels = 1;
    if (imageGeneration() == images::Generation::GFX9) {
      view->chain = &image->image;
      view->level = index;
    }
    image->levels.push_back(std::move(view));
  }
  auto *created = new hipMipmappedArray{};
  created->desc = *desc;
  created->type = static_cast<unsigned>(*type);
  created->width = static_cast<unsigned>(extent.width);
  created->height = static_cast<unsigned>(extent.height);
  created->depth = static_cast<unsigned>(extent.depth);
  created->max_mipmap_level = image->image.levels - 1;
  created->flags = flags;
  created->num_channels = image->image.format.channels;
  created->data = image.release();
  *mipmappedArray = created;
  return remember(hipSuccess);
}

extern "C" hipError_t hipGetMipmappedArrayLevel(hipArray_t *levelArray, hipMipmappedArray_const_t mipmappedArray, unsigned int level) {
  if (!levelArray || !mipmappedArray || !mipmappedArray->data) return remember(hipErrorInvalidValue);
  const auto *image = static_cast<const MipmappedImage *>(mipmappedArray->data);
  if (level >= image->levels.size()) return remember(hipErrorInvalidValue);
  *levelArray = image->levels[level].get();
  return remember(hipSuccess);
}

extern "C" hipError_t hipFreeMipmappedArray(hipMipmappedArray_t mipmappedArray) {
  if (!mipmappedArray || !mipmappedArray->data) return remember(hipErrorInvalidValue);
  std::unique_ptr<MipmappedImage> image(static_cast<MipmappedImage *>(mipmappedArray->data));
  delete mipmappedArray;
  return remember(releaseImage(image->image));
}

extern "C" hipError_t hipFreeArray(hipArray_t array) {
  if (!array) return remember(hipErrorInvalidValue);
  const auto status = releaseImage(*array);
  delete array;
  return remember(status);
}

extern "C" hipError_t hipGetChannelDesc(hipChannelFormatDesc *desc, hipArray_const_t array) {
  if (!desc || !array) return remember(hipErrorInvalidValue);
  *desc = array->desc;
  return remember(hipSuccess);
}

extern "C" hipError_t hipArrayGetInfo(hipChannelFormatDesc *desc, hipExtent *extent, unsigned int *flags, hipArray_t array) {
  if (!array) return remember(hipErrorInvalidValue);
  if (desc) *desc = array->desc;
  if (extent) {
    const bool line = array->type == images::ImageType::Line || array->type == images::ImageType::Lines;
    const bool flat = array->type == images::ImageType::Line || array->type == images::ImageType::Plane;
    *extent = hipExtent{.width = array->width, .height = line ? 0 : array->height, .depth = flat ? 0 : array->depth};
  }
  if (flags) *flags = array->flags;
  return remember(hipSuccess);
}

extern "C" hipError_t hipMemcpy2DToArray(hipArray_t dst, size_t wOffset, size_t hOffset, const void *src, size_t spitch, size_t width,
                                         size_t height, hipMemcpyKind kind) {
  if (!dst || wOffset + width > dst->pitch || hOffset + height > dst->height * dst->depth) return remember(hipErrorInvalidValue);
  return remember(copySlices(dst, wOffset, hOffset, static_cast<const unsigned char *>(src), spitch, width, height, kind));
}

extern "C" hipError_t hipMemcpy2DToArrayAsync(hipArray_t dst, size_t wOffset, size_t hOffset, const void *src, size_t spitch, size_t width,
                                              size_t height, hipMemcpyKind kind, hipStream_t stream) {
  if (!validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  return remember(enqueueCommand(stream, [=] { return hipMemcpy2DToArray(dst, wOffset, hOffset, src, spitch, width, height, kind); }));
}

extern "C" hipError_t hipMemcpy2DFromArray(void *dst, size_t dpitch, hipArray_const_t src, size_t wOffset, size_t hOffset, size_t width,
                                           size_t height, hipMemcpyKind kind) {
  if (!src || wOffset + width > src->pitch || hOffset + height > src->height * src->depth) return remember(hipErrorInvalidValue);
  return remember(copySlices(src, wOffset, hOffset, static_cast<unsigned char *>(dst), dpitch, width, height, kind));
}

extern "C" hipError_t hipMemcpy2DFromArrayAsync(void *dst, size_t dpitch, hipArray_const_t src, size_t wOffset, size_t hOffset,
                                                size_t width, size_t height, hipMemcpyKind kind, hipStream_t stream) {
  if (!validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  const auto queued = enqueueCommand(stream, [=] { return hipMemcpy2DFromArray(dst, dpitch, src, wOffset, hOffset, width, height, kind); });
  const auto span = height == 0 ? 0 : (dpitch * (height - 1)) + width;
  return awaitHostCopy(stream, queued, synchronousCopy(kind, dst, src ? src->data : nullptr, span));
}

extern "C" hipError_t hipMemcpyToArray(hipArray_t dst, size_t wOffset, size_t hOffset, const void *src, size_t count, hipMemcpyKind kind) {
  return remember(copyRows(dst, wOffset, hOffset, static_cast<const unsigned char *>(src), count, kind));
}

extern "C" hipError_t hipMemcpyFromArray(void *dst, hipArray_const_t srcArray, size_t wOffset, size_t hOffset, size_t count,
                                         hipMemcpyKind kind) {
  return remember(copyRows(srcArray, wOffset, hOffset, static_cast<unsigned char *>(dst), count, kind));
}

extern "C" hipError_t hipMemcpyHtoA(hipArray_t dstArray, size_t dstOffset, const void *srcHost, size_t count) {
  const size_t row = dstArray ? dstArray->width * dstArray->format.bytes : 1;
  return remember(
      copyRows(dstArray, dstOffset % row, dstOffset / row, static_cast<const unsigned char *>(srcHost), count, hipMemcpyHostToDevice));
}

extern "C" hipError_t hipMemcpyAtoH(void *dst, hipArray_t srcArray, size_t srcOffset, size_t count) {
  const size_t row = srcArray ? srcArray->width * srcArray->format.bytes : 1;
  return remember(copyRows(srcArray, srcOffset % row, srcOffset / row, static_cast<unsigned char *>(dst), count, hipMemcpyDeviceToHost));
}

namespace {

/** One side of a 3D copy: an array, addressed in its elements, or pitched memory, addressed in bytes. */
struct CopySide {
  unsigned char *base;
  size_t pitch, slice, element;
};

std::optional<CopySide> copySide(hipArray_t array, const hipPos &position, const hipPitchedPtr &pointer) {
  if (array) {
    const size_t element = array->format.bytes;
    return CopySide{.base = static_cast<unsigned char *>(array->data) + (position.z * array->pitch * array->sliceRows)
                            + (position.y * array->pitch) + (position.x * element),
                    .pitch = array->pitch,
                    .slice = array->pitch * array->sliceRows,
                    .element = element};
  }
  if (!pointer.ptr) return std::nullopt;
  return CopySide{.base = static_cast<unsigned char *>(pointer.ptr) + (position.z * pointer.pitch * pointer.ysize)
                          + (position.y * pointer.pitch) + position.x,
                  .pitch = pointer.pitch,
                  .slice = pointer.pitch * pointer.ysize,
                  .element = 1};
}

struct Copy3D {
  CopySide source, destination;
  size_t width, rows, slices;
};

std::optional<Copy3D> layout3D(const hipMemcpy3DParms &p) {
  const auto source = copySide(p.srcArray, p.srcPos, p.srcPtr);
  const auto destination = copySide(p.dstArray, p.dstPos, p.dstPtr);
  if (!source || !destination) return std::nullopt;
  // an array participating counts the width in its elements
  const size_t width = p.extent.width * (p.srcArray ? source->element : destination->element);
  return Copy3D{.source = *source,
                .destination = *destination,
                .width = width,
                .rows = std::max<size_t>(p.extent.height, 1),
                .slices = std::max<size_t>(p.extent.depth, 1)};
}

size_t destinationSpan(const Copy3D &copy) {
  return (copy.destination.slice * (copy.slices - 1)) + (copy.destination.pitch * (copy.rows - 1)) + copy.width;
}

} // namespace

extern "C" hipError_t hipMemcpy3D(const struct hipMemcpy3DParms *p) {
  if (!p) return remember(hipErrorInvalidValue);
  const auto copy = layout3D(*p);
  if (!copy) return remember(hipErrorInvalidValue);
  return remember(copyPitched(copy->destination.base, copy->destination.pitch, copy->destination.slice, copy->source.base,
                              copy->source.pitch, copy->source.slice, copy->width, copy->rows, copy->slices, p->kind));
}

extern "C" hipError_t hipMemcpy3DAsync(const struct hipMemcpy3DParms *p, hipStream_t stream) {
  if (!p) return remember(hipErrorInvalidValue);
  if (!validStream(stream)) return remember(hipErrorInvalidResourceHandle);
  const hipMemcpy3DParms copied = *p;
  const auto queued = enqueueCommand(
      stream, [=] { return hipMemcpy3D(&copied); }, gemstone::graph::Kind::Memcpy,
      MemcpyNodeParameters{.destination = p->dstPtr.ptr, .source = p->srcPtr.ptr, .bytes = std::nullopt});
  const auto copy = layout3D(copied);
  const bool synchronous = copy && synchronousCopy(copied.kind, copy->destination.base, copy->source.base, destinationSpan(*copy));
  return awaitHostCopy(stream, queued, synchronous);
}

extern "C" hipError_t hipCreateSurfaceObject(hipSurfaceObject_t *pSurfObject, const hipResourceDesc *pResDesc) {
  if (!pSurfObject || !pResDesc || pResDesc->resType != hipResourceTypeArray || !pResDesc->res.array.array)
    return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  void *object = nullptr;
  const auto status = deviceObject(arrayObject(*pResDesc->res.array.array), &object);
  if (status == hipSuccess) *pSurfObject = static_cast<hipSurfaceObject_t>(object);
  return remember(status);
}

extern "C" hipError_t hipDestroySurfaceObject(hipSurfaceObject_t surfaceObject) { return hipFree(surfaceObject); }

extern "C" hipError_t hipCreateTextureObject(hipTextureObject_t *pTexObject, const hipResourceDesc *pResDesc,
                                             const hipTextureDesc *pTexDesc, const struct hipResourceViewDesc *) {
  if (!pTexObject || !pResDesc) return remember(hipErrorInvalidValue);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  const bool normalised = pTexDesc && pTexDesc->readMode == hipReadModeNormalizedFloat;
  std::array<uint32_t, HIP_TEXTURE_OBJECT_SIZE_DWORD> words{};
  switch (pResDesc->resType) {
    case hipResourceTypeArray:
    case hipResourceTypeMipmappedArray: {
      const hipArray *source =
          pResDesc->resType == hipResourceTypeArray ? pResDesc->res.array.array : mipmapBase(pResDesc->res.mipmap.mipmap);
      if (!source) return remember(hipErrorInvalidValue);
      hipArray array = *source;
      const auto format = imageFormat(array.desc, normalised);
      if (!format) return remember(hipErrorInvalidValue);
      array.format = *format;
      words = arrayObject(array, pTexDesc);
      break;
    }
    case hipResourceTypeLinear: {
      const auto &linear = pResDesc->res.linear;
      const auto format = imageFormat(linear.desc, normalised);
      if (!linear.devPtr || !format) return remember(hipErrorInvalidValue);
      const auto descriptor =
          images::buffer(imageGeneration(), reinterpret_cast<uint64_t>(linear.devPtr), *format, linear.sizeInBytes / format->bytes);
      std::copy(descriptor.begin(), descriptor.end(), words.begin());
      words[8] = format->channelType;
      words[9] = format->channelOrder;
      words[10] = static_cast<uint32_t>(linear.sizeInBytes / format->bytes);
      break;
    }
    case hipResourceTypePitch2D: {
      const auto &pitched = pResDesc->res.pitch2D;
      const auto format = imageFormat(pitched.desc, normalised);
      if (!pitched.devPtr || !format || reinterpret_cast<uintptr_t>(pitched.devPtr) % images::RowAlignment != 0
          || pitched.pitchInBytes % images::RowAlignment != 0 || pitched.width * format->bytes > pitched.pitchInBytes)
        return remember(hipErrorInvalidValue);
      hipArray array{};
      array.data = pitched.devPtr;
      array.format = *format;
      array.type = images::ImageType::Plane;
      array.width = pitched.width;
      array.height = pitched.height;
      array.depth = 1;
      array.pitch = pitched.pitchInBytes;
      words = arrayObject(array, pTexDesc);
      break;
    }
    default: return remember(hipErrorNotSupported);
  }
  void *object = nullptr;
  const auto status = deviceObject(words, &object);
  if (status == hipSuccess) *pTexObject = static_cast<hipTextureObject_t>(object);
  return remember(status);
}

extern "C" hipError_t hipDestroyTextureObject(hipTextureObject_t textureObject) { return hipFree(textureObject); }

extern "C" hipError_t hipDeviceSetCacheConfig(hipFuncCache_t config) {
  if (config != hipFuncCachePreferNone && config != hipFuncCachePreferShared && config != hipFuncCachePreferL1
      && config != hipFuncCachePreferEqual)
    return remember(hipErrorInvalidValue);
  return remember(captures.active() ? hipErrorStreamCaptureUnsupported : hipSuccess);
}

namespace {
std::vector<uint32_t> fullCuMask() {
  const auto units = gemstone::hsa::deviceModel().processors();
  std::vector<uint32_t> mask((units + 31) / 32, ~0U);
  if (units % 32 != 0) mask.back() = (1U << (units % 32)) - 1;
  return mask;
}
} // namespace

extern "C" hipError_t hipExtStreamCreateWithCUMask(hipStream_t *stream, uint32_t cuMaskSize, const uint32_t *cuMask) {
  if (!stream) return remember(hipErrorInvalidHandle);
  if (cuMaskSize == 0 || !cuMask) return remember(hipErrorInvalidValue);
  auto mask = fullCuMask();
  for (size_t word = 0; word < mask.size(); ++word)
    mask[word] &= word < cuMaskSize ? cuMask[word] : 0U;
  if (std::all_of(mask.begin(), mask.end(), [](uint32_t word) { return word == 0; })) mask = fullCuMask();
  if (const auto status = createStream(stream, hipStreamDefault, 0); status != hipSuccess) return status;
  std::scoped_lock const guard(state().lock);
  state().streamCuMasks.insert_or_assign(*stream, std::move(mask));
  return remember(hipSuccess);
}

extern "C" hipError_t hipExtStreamGetCUMask(hipStream_t stream, uint32_t cuMaskSize, uint32_t *cuMask) {
  auto mask = fullCuMask();
  if (!cuMask || cuMaskSize < mask.size()) return remember(hipErrorInvalidValue);
  if (stream && !sentinelStream(stream)) {
    if (!validStream(stream)) return remember(hipErrorInvalidResourceHandle);
    std::scoped_lock const guard(state().lock);
    if (const auto found = state().streamCuMasks.find(stream); found != state().streamCuMasks.end()) mask = found->second;
  }
  std::copy(mask.begin(), mask.end(), cuMask);
  return remember(hipSuccess);
}

extern "C" hipError_t hipExtLaunchKernel(const void *functionAddress, dim3 grid, dim3 block, void **args, size_t shared, hipStream_t stream,
                                         hipEvent_t start, hipEvent_t stop, int) {
  if (!functionAddress) return remember(hipErrorInvalidDeviceFunction);
  if (!ensureInitialised()) return remember(hipErrorNoDevice);
  const auto kernel = resolveKernel(functionAddress, streamDevice(stream));
  if (!kernel) return remember(hipErrorInvalidDeviceFunction);
  if (!args && kernel->layout.explicitArgumentCount != 0) return remember(hipErrorInvalidValue);
  for (auto *const event : {start, stop})
    if (event && !commands().eventTicket(event)) return remember(hipErrorInvalidValue);
  return dispatchKernel(kernel, grid, block, args, shared, stream, {}, nullptr, false, {.start = start, .stop = stop});
}

extern "C" hipError_t hipDrvLaunchKernelEx(const HIP_LAUNCH_CONFIG *config, hipFunction_t function, void **args, void **) {
  if (!function) return remember(hipErrorInvalidResourceHandle);
  if (!config) return remember(hipErrorInvalidValue);
  const auto *const target = functionHandle(function);
  if (!target->module || !target->module->loaded || !target->kernel) return remember(hipErrorInvalidResourceHandle);
  const dim3 grid(config->gridDimX, config->gridDimY, config->gridDimZ);
  const dim3 block(config->blockDimX, config->blockDimY, config->blockDimZ);
  const auto fits = [](uint32_t blocks, uint32_t threads) {
    return blocks != 0 && blocks <= std::numeric_limits<uint32_t>::max() / threads;
  };
  if (!validBlock(block) || !fits(grid.x, block.x) || !fits(grid.y, block.y) || !fits(grid.z, block.z))
    return remember(hipErrorInvalidConfiguration);
  if (config->sharedMemBytes > DeviceSharedMemoryPerBlock || (!args && target->kernel->layout.explicitArgumentCount != 0))
    return remember(hipErrorInvalidValue);
  const bool cooperative = std::any_of(config->attrs, config->attrs + config->numAttrs, [](const hipLaunchAttribute &attribute) {
    return attribute.id == hipLaunchAttributeCooperative && attribute.value.cooperative != 0;
  });
  if (cooperative) return dispatchCooperative(target->kernel, grid, block, args, config->sharedMemBytes, config->hStream);
  if (config->numAttrs != 0) return remember(hipErrorInvalidConfiguration);
  return dispatchKernel(target->kernel, grid, block, args, config->sharedMemBytes, config->hStream);
}

extern "C" const char *hipKernelNameRef(hipFunction_t function) {
  if (!function) return nullptr;
  const auto &kernel = functionHandle(function)->kernel;
  return kernel ? kernel->name.c_str() : nullptr;
}

extern "C" const char *hipKernelNameRefByPtr(const void *hostFunction, hipStream_t stream) {
  if (!hostFunction || !ensureInitialised() || !validStream(stream)) return nullptr;
  const auto kernel = resolveKernel(hostFunction, streamDevice(stream));
  return kernel ? kernel->name.c_str() : nullptr;
}

extern "C" hipError_t hipMemGetAddressRange(hipDeviceptr_t *base, size_t *size, hipDeviceptr_t pointer) {
  if (!base || !size) return remember(hipErrorInvalidValue);
  const auto found = knownAllocation(pointer);
  if (!found) return remember(hipErrorNotFound);
  *base = reinterpret_cast<hipDeviceptr_t>(found->first);
  *size = found->second;
  return remember(hipSuccess);
}

extern "C" hipError_t hipMemPtrGetInfo(void *pointer, size_t *size) {
  if (!size) return remember(hipErrorInvalidValue);
  if (!pointer) {
    *size = 0;
    return remember(hipSuccess);
  }
  const auto found = knownAllocation(pointer);
  if (!found) return remember(hipErrorInvalidValue);
  *size = found->second;
  return remember(hipSuccess);
}

extern "C" hipError_t hipGraphAddEventRecordNode(hipGraphNode_t *node, hipGraph_t graph, const hipGraphNode_t *dependencies, size_t count,
                                                 hipEvent_t event) {
  if (!event || !commands().eventTicket(event)) return remember(hipErrorInvalidValue);
  const auto outcome =
      gemstone::graph::add(graphOf(graph), node, Kind::EventRecord, dependencies, count, [] { return int32_t{0}; }, std::any(event));
  return remember(outcome == Outcome::InvalidHandle ? hipErrorInvalidValue : graphResult(outcome));
}

extern "C" hipError_t hipGraphNodeGetDependencies(hipGraphNode_t node, hipGraphNode_t *dependencies, size_t *count) {
  if (!node || !count) return remember(hipErrorInvalidValue);
  const auto *const target = reinterpret_cast<gemstone::graph::Node *>(node);
  bool known = captures.owns(target);
  if (!known) {
    std::scoped_lock const guard{hipGraphMemoryMutex};
    known = std::any_of(hipGraphHandles.begin(), hipGraphHandles.end(), [&](hipGraph_t graph) { return graphOf(graph)->owns(target); });
  }
  if (!known) return remember(hipErrorInvalidValue);
  const auto total = target->dependencies.size();
  if (!dependencies) {
    *count = total;
    return remember(hipSuccess);
  }
  for (size_t index = 0; index < *count; ++index)
    dependencies[index] = index < total ? reinterpret_cast<hipGraphNode_t>(target->dependencies[index]) : nullptr;
  *count = std::min(*count, total);
  return remember(hipSuccess);
}

extern "C" hipError_t hipGraphDebugDotPrint(hipGraph_t graph, const char *path, unsigned int) {
  if (!graph || !path) return remember(hipErrorInvalidValue);
  std::ofstream file(path);
  if (!file) return remember(hipErrorOperatingSystem);
  writeDot(file, *graphOf(graph));
  return remember(file.flush() ? hipSuccess : hipErrorOperatingSystem);
}

extern "C" hipError_t hipStreamUpdateCaptureDependencies(hipStream_t stream, hipGraphNode_t *dependencies, size_t count,
                                                         unsigned int flags) {
  if (!validStream(stream)) return remember(hipErrorContextIsDestroyed);
  if (!captures.capturing(stream)) return remember(hipErrorIllegalState);
  if (flags != hipStreamAddCaptureDependencies && flags != hipStreamSetCaptureDependencies) return remember(hipErrorInvalidValue);
  const auto outcome = captures.updateDependencies(stream, reinterpret_cast<gemstone::graph::Node *const *>(dependencies), count,
                                                   flags == hipStreamSetCaptureDependencies);
  return remember(outcome ? graphResult(*outcome) : hipErrorIllegalState);
}

namespace {
bool validReferenceCount(unsigned count) { return count != 0 && count <= static_cast<unsigned>(std::numeric_limits<int>::max()); }
} // namespace

extern "C" hipError_t hipUserObjectCreate(hipUserObject_t *object, void *data, hipHostFn_t destroy, unsigned int references,
                                          unsigned int flags) {
  if (!object || !destroy || !validReferenceCount(references) || flags != hipUserObjectNoDestructorSync)
    return remember(hipErrorInvalidValue);
  *object = userObjects().create(data, destroy, references);
  return remember(hipSuccess);
}

extern "C" hipError_t hipUserObjectRetain(hipUserObject_t object, unsigned int count) {
  if (!object || !validReferenceCount(count)) return remember(hipErrorInvalidValue);
  userObjects().retain(object, count);
  return remember(hipSuccess);
}

extern "C" hipError_t hipUserObjectRelease(hipUserObject_t object, unsigned int count) {
  if (!object || !validReferenceCount(count)) return remember(hipErrorInvalidValue);
  userObjects().release(object, count);
  return remember(hipSuccess);
}

extern "C" hipError_t hipGraphRetainUserObject(hipGraph_t graph, hipUserObject_t object, unsigned int count, unsigned int flags) {
  if (!graph || !object || !validReferenceCount(count) || (flags != 0 && flags != hipGraphUserObjectMove))
    return remember(hipErrorInvalidValue);
  userObjects().hold(graph, object, count, flags == hipGraphUserObjectMove);
  return remember(hipSuccess);
}

extern "C" hipError_t hipGraphReleaseUserObject(hipGraph_t graph, hipUserObject_t object, unsigned int count) {
  if (!graph || !object || !validReferenceCount(count)) return remember(hipErrorInvalidValue);
  userObjects().drop(graph, object, count);
  return remember(hipSuccess);
}

extern "C" hipError_t hipIpcGetEventHandle(hipIpcEventHandle_t *handle, hipEvent_t event) {
  if (!handle || !event || !commands().eventTicket(event)) return remember(hipErrorInvalidValue);
  const auto shared = ipcEvents().find(event);
  if (!shared) return remember(hipErrorInvalidConfiguration);
  std::memset(handle, 0, sizeof(*handle));
  shared->name.copy(handle->reserved, sizeof(handle->reserved) - 1);
  return remember(hipSuccess);
}

extern "C" hipError_t hipIpcOpenEventHandle(hipEvent_t *event, hipIpcEventHandle_t handle) {
  if (!event) return remember(hipErrorInvalidValue);
  const std::string_view reserved(handle.reserved, sizeof(handle.reserved));
  const auto length = reserved.find('\0');
  if (length == std::string_view::npos || !reserved.starts_with(IpcEventPrefix)) return remember(hipErrorInvalidValue);
  const std::string name(reserved.substr(0, length));
  const auto memory = gemstone::platform::openNamedSharedMemory(name);
  if (memory == gemstone::platform::InvalidSharedMemory) return remember(hipErrorInvalidValue);
  const auto shared = mapIpcEvent(memory, {});
  if (!shared || shared->magic != IpcEventState::Magic) return remember(hipErrorInvalidValue);
  if (shared->owner == gemstone::platform::processId()) return remember(hipErrorInvalidContext);
  auto *const opened = static_cast<hipEvent_t>(commands().createEvent(false));
  ipcEvents().add(opened, {.name = name, .state = shared});
  *event = opened;
  return remember(hipSuccess);
}

namespace {
hipError_t checkStreamValue(hipStream_t stream, const void *pointer, size_t width) {
  if (!ensureInitialised()) return hipErrorNoDevice;
  if (!validStream(stream)) return hipErrorContextIsDestroyed;
  const auto found = knownAllocation(pointer);
  if (!found || reinterpret_cast<uintptr_t>(pointer) - found->first + width > found->second) return hipErrorInvalidValue;
  return hipSuccess;
}

template <class Value> hipError_t writeStreamValue(hipStream_t stream, void *pointer, Value value) {
  if (const auto status = checkStreamValue(stream, pointer, sizeof(value)); status != hipSuccess) return remember(status);
  commands().submit(stream, [pointer, value] { return hipMemcpy(pointer, &value, sizeof(value), hipMemcpyDefault); });
  return remember(hipSuccess);
}

template <class Value> hipError_t waitStreamValue(hipStream_t stream, void *pointer, Value value, unsigned int condition, Value mask) {
  if (const auto status = checkStreamValue(stream, pointer, sizeof(value)); status != hipSuccess) return remember(status);
  if (condition > hipStreamWaitValueNor) return remember(hipErrorInvalidValue);
  commands().submit(stream, [=] {
    int32_t status = hipSuccess;
    commands().blocking([&] {
      pollUntil([&] {
        Value read{};
        status = hipMemcpy(&read, pointer, sizeof(read), hipMemcpyDefault);
        if (status != hipSuccess) return true;
        switch (condition) {
          case hipStreamWaitValueGte: return static_cast<Value>(read & mask) >= value;
          case hipStreamWaitValueEq: return static_cast<Value>(read & mask) == value;
          case hipStreamWaitValueAnd: return static_cast<Value>(read & value & mask) != 0;
          default: return static_cast<Value>(~(read | value) & mask) != 0;
        }
      });
    });
    return status;
  });
  return remember(hipSuccess);
}
} // namespace

extern "C" hipError_t hipStreamWriteValue32(hipStream_t stream, void *pointer, uint32_t value, unsigned int) {
  return writeStreamValue(stream, pointer, value);
}
extern "C" hipError_t hipStreamWriteValue64(hipStream_t stream, void *pointer, uint64_t value, unsigned int) {
  return writeStreamValue(stream, pointer, value);
}
extern "C" hipError_t hipStreamWaitValue32(hipStream_t stream, void *pointer, uint32_t value, unsigned int flags, uint32_t mask) {
  return waitStreamValue(stream, pointer, value, flags, mask);
}
extern "C" hipError_t hipStreamWaitValue64(hipStream_t stream, void *pointer, uint64_t value, unsigned int flags, uint64_t mask) {
  return waitStreamValue(stream, pointer, value, flags, mask);
}
