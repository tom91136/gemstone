#include <algorithm>
#include <array>
#include <atomic>
#include <chrono>
#include <condition_variable>
#include <cstddef>
#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <functional>
#include <limits>
#include <memory>
#include <mutex>
#include <optional>
#include <string>
#include <thread>
#include <type_traits>
#include <unordered_map>
#include <utility>
#include <vector>

#include <fcntl.h>
#include <hsa.h>
#include <hsa_ext_amd.h>
#include <hsa_ext_image.h>
#include <unistd.h>

#include <aspartame/optional.hpp>
#include <aspartame/string.hpp>
#include <aspartame/unordered_map.hpp>
#include <aspartame/vector.hpp>
#include <aspartame/view.hpp>

#include "gemstone/amd_device.hpp"
#include "gemstone/devices.hpp"
#include "gemstone/environment.hpp"
#include "gemstone/hsa/aql.hpp"
#include "gemstone/hsa/aql_execution.hpp"
#include "gemstone/hsa/device_heap.hpp"
#include "gemstone/hsa/device_memory.hpp"
#include "gemstone/hsa/device_model.hpp"
#include "gemstone/hsa/doorbell_monitor.hpp"
#include "gemstone/hsa/executable_metadata.hpp"
#include "gemstone/hsa/fault.hpp"
#include "gemstone/hsa/host_path.hpp"
#include "gemstone/hsa/hostcall.hpp"
#include "gemstone/hsa/images.hpp"
#include "gemstone/hsa/target.hpp"
#include "gemstone_device_presets.hpp"
#include "gemstone_execution_rpc.hpp"
#include <gemstone/bytes.hpp>
#include <gemstone/memory.hpp>
#include <gemstone/platform.hpp>
#include <gemstone/trace.hpp>

#include "connection.hpp"
#include "transfer.hpp"
#include <address_layout.hpp>
#include <amdgpu_generic_families.hpp>
#include <environment_keys.hpp>
#include <sys/stat.h>

#ifdef _WIN32
  #include <io.h>
#endif

namespace {

using namespace aspartame;
using namespace gemstone::execution;
using gemstone::readNative;
using gemstone::hsa::AqlQueue;
using gemstone::hsa::AqlRuntime;
using gemstone::hsa::DoorbellMonitor;
using gemstone::hsa::PacketResult;

constexpr uint64_t CpuAgent = 1;
constexpr uint64_t GpuAgent = 2;
constexpr uint64_t HandleKindMask = 0xff;
constexpr unsigned HandleOrdinalShift = 8;
constexpr uint64_t GpuIsa = 1;
constexpr uint64_t CpuRegion = 1;
constexpr uint64_t GpuRegion = 2;
constexpr uint64_t CpuPool = 1;
constexpr uint64_t GpuPool = 2;
constexpr uint64_t GroupPool = 3;
constexpr uint32_t QueueMinimum = 1;
constexpr uint32_t QueueMaximum = 4096;
uint64_t deviceMemoryBytes() { return gemstone::hsa::deviceModel().globalMemoryBytes; }
constexpr uint32_t AllocationGranule = 4096;

constexpr uint32_t TransferBatch = 64U * 1024U;
// GCC stack spills form many short dirty intervals; bound extra reads between them.
constexpr uint64_t DirtyReadMaximumGap = 256;

struct Signal {
  uint64_t kind = 0;
  alignas(8) int64_t value = 0;
  uint64_t *doorbell = nullptr;
  std::atomic_bool live{true};
};
static_assert(offsetof(Signal, value) == 8);

// Device code dereferences a signal handle as an amd_signal_t, so user signals live in registered 64-byte slots
constexpr uint64_t SignalKindUser = 1;
constexpr size_t SignalSlotBytes = 64;
constexpr size_t SignalSlabBytes = 4096;
static_assert(sizeof(Signal) <= SignalSlotBytes);

struct Allocation {
  void *base = nullptr;
  size_t size = 0;
  // The address the allocation was handed out at, which may follow a leading guard within [base, base + size).
  void *start = nullptr;
  uint64_t id = 0;
  uint64_t pool = 0;
  bool owned = false;
  bool imported = false;
  uint32_t device = 0;
  uint64_t charged = 0;
  uint32_t accessMask = 0;
  // Transfers borrow native storage while free or deregistration retires it.
  std::recursive_mutex transferLock;
  bool retired = false;
  bool freeing = false;

  Allocation(void *baseValue, size_t sizeValue, void *startValue, uint64_t idValue, uint64_t poolValue, bool ownedValue,
             uint32_t deviceValue, uint64_t chargedValue)
      : base(baseValue), size(sizeValue), start(startValue), id(idValue), pool(poolValue), owned(ownedValue), device(deviceValue),
        charged(chargedValue), accessMask(1U << deviceValue) {}
};
using AllocationRef = std::shared_ptr<Allocation>;

struct Reader {
  std::vector<uint8_t> bytes;
  bool legacy = false;
  std::optional<std::string> source;
};

struct Kernel {
  uint64_t object = 0;
  gemstone::hsa::ExecutableKernelMetadata metadata;
};
using KernelRef = std::shared_ptr<Kernel>;

struct GlobalStorage {
  AllocationRef allocation;
  uint64_t elfAddress = 0;
  size_t size = 0;
  uint64_t program = 0;
  std::vector<size_t> pointerOffsets;
};
using GlobalStorageRef = std::shared_ptr<GlobalStorage>;

struct Global {
  uint64_t object = 0;
  std::string name;
  uint32_t size = 0;
  void *address = nullptr;
  GlobalStorageRef storage;
};
using GlobalRef = std::shared_ptr<Global>;

struct CatalogueGlobal {
  std::string name;
  uint64_t address = 0;
  uint32_t size = 0;
  std::vector<uint32_t> pointerOffsets;
};

struct Executable {
  uint64_t handle = 0;
  bool frozen = false;
  std::vector<KernelRef> kernels;
  std::unordered_map<std::string, KernelRef> kernelNames;
  std::vector<GlobalRef> globals;
  std::vector<GlobalStorageRef> globalStorage;
  std::vector<ProgramId> programs;
};
using ExecutableRef = std::shared_ptr<Executable>;

struct Queue {
  hsa_queue_t value{};
  std::unique_ptr<AqlQueue> aql;
  uint32_t device = 0;
  void *ring = nullptr;
  size_t ringBytes = 0;
  std::shared_ptr<Signal> doorbell;
  void (*callback)(hsa_status_t, hsa_queue_t *, void *) = nullptr;
  void *callbackData = nullptr;
  bool errorHandlerRunning = false;

  ~Queue() {
    aql.reset();
    gemstone::platform::alignedFree(ring);
  }
};
using QueueRef = std::shared_ptr<Queue>;

struct AsyncHandler {
  std::shared_ptr<Signal> signal;
  hsa_signal_condition_t condition;
  hsa_signal_value_t compare;
  hsa_amd_signal_handler handler;
  void *argument;
};

struct QueueError {
  QueueRef queue;
  gemstone::hsa::PacketFailure failure;
  std::string detail;
};

// The heap behind device-side malloc belongs to the device and lives in a region of its memory, laid out by the VM's
// ContextHeap. As in the CLR, the limit sizes it only until the first dispatch reserves it, rounded up to 2 MiB.
constexpr size_t DeviceHeapDefaultLimit = size_t{8} << 20;
constexpr size_t DeviceHeapGranule = size_t{2} << 20;
constexpr size_t DeviceHeapHeaderBytes = 64;

struct RuntimeState {
  std::mutex lock;
  std::mutex mirrorLock;
  bool traceMemoryEnabled = false;
  uint32_t references = 0;
  uint64_t nextHandle = 1;
  uint64_t nextKernel = uint64_t{0x10000};
  std::unique_ptr<Client> client;
  std::unique_ptr<AqlRuntime> aql;
  std::unique_ptr<DoorbellMonitor> monitor;
  std::unordered_map<uint64_t, std::shared_ptr<Signal>> signals;
  std::mutex signalSlotLock;
  std::vector<void *> signalSlabs;
  std::vector<void *> freeSignalSlots;
  size_t signalSlotsInUse = 0;
  std::unordered_map<const hsa_queue_t *, QueueRef> queues;
  std::unordered_map<void *, AllocationRef> allocations;
  std::unordered_map<uint64_t, AllocationRef> allocationIds;
  std::mutex registrationLock;
  gemstone::MemoryRegistrations registrations;
  std::unordered_map<uint64_t, std::shared_ptr<Reader>> readers;
  std::unordered_map<uint64_t, ExecutableRef> executables;
  std::unordered_map<uint64_t, KernelRef> kernels;
  std::unordered_map<uint64_t, GlobalRef> globals;
  std::unordered_map<uint64_t, GlobalStorageRef> globalStorage;
  std::condition_variable asyncChanged;
  std::vector<std::shared_ptr<AsyncHandler>> asyncHandlers;
  std::vector<QueueError> queueErrors;
  std::vector<std::pair<hsa_amd_system_event_callback_t, void *>> systemEventHandlers;
  std::vector<std::thread> asyncWorkers;
  bool asyncStopping = false;
  std::mutex deviceHeapMutex;
  size_t deviceHeapLimit = DeviceHeapDefaultLimit;
  void *deviceHeap = nullptr;
  std::mutex hostcallMutex;
  void *hostcall = nullptr;
  gemstone::DeviceLedger ledger;
};

struct DeferredSignalCompletion {
  uint64_t handle = 0;
  int32_t error = 0;
  bool failed = false;
};

thread_local DeferredSignalCompletion *activeSignalCompletion = nullptr;
thread_local bool runningQueueError = false;

struct SignalCompletionScope {
  DeferredSignalCompletion *previous;
  explicit SignalCompletionScope(DeferredSignalCompletion &completion) : previous(std::exchange(activeSignalCompletion, &completion)) {}
  SignalCompletionScope(const SignalCompletionScope &) = delete;
  SignalCompletionScope &operator=(const SignalCompletionScope &) = delete;
  ~SignalCompletionScope() { activeSignalCompletion = previous; }
};

RuntimeState &state() {
  // Reachable from DSO finalizers, so the state lives until process termination.
  static auto *value = new RuntimeState();
  return *value;
}

bool traceMemory() { return gemstone::traceEnabled("hsa", "memory"); }

bool tracePackets() { return gemstone::traceEnabled("hsa", "packets"); }

hsa_status_t requireInitialised(const RuntimeState &runtime) {
  if (runtime.references == 0 || !runtime.client || !runtime.aql) return HSA_STATUS_ERROR_NOT_INITIALIZED;
  runtime.aql->setSystemPaging(gemstone::environment::enabled(gemstone::environment::SystemPagingOn));
  return HSA_STATUS_SUCCESS;
}

uint32_t gpuCount() {
  static const uint32_t count = gemstone::deviceCount();
  return count;
}

uint64_t handleKind(uint64_t handle) { return handle & HandleKindMask; }
uint32_t handleOrdinal(uint64_t handle) { return static_cast<uint32_t>(handle >> HandleOrdinalShift); }
uint64_t deviceHandle(uint64_t kind, uint32_t ordinal) { return kind | (uint64_t{ordinal} << HandleOrdinalShift); }
bool validGpuHandle(uint64_t handle, uint64_t kind) { return handleKind(handle) == kind && handleOrdinal(handle) < gpuCount(); }

bool validGpu(hsa_agent_t agent) { return validGpuHandle(agent.handle, GpuAgent); }
bool validAgent(hsa_agent_t agent) { return agent.handle == CpuAgent || validGpu(agent); }
bool validIsa(hsa_isa_t isa) { return isa.handle == GpuIsa; }
bool validRegion(hsa_region_t region) { return region.handle == CpuRegion || validGpuHandle(region.handle, GpuRegion); }
bool validPool(hsa_amd_memory_pool_t pool) {
  return pool.handle == CpuPool || validGpuHandle(pool.handle, GpuPool) || validGpuHandle(pool.handle, GroupPool);
}

template <typename T> hsa_status_t copyStatus(void *destination, const T &value) {
  if (!destination) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  std::memcpy(destination, &value, sizeof(value));
  return HSA_STATUS_SUCCESS;
}

void copyName(void *destination, const char *name) {
  std::memset(destination, 0, 64);
  std::memcpy(destination, name, std::min<size_t>(std::strlen(name), 63));
}

bool traceApi() {
  static const bool enabled = gemstone::traceEnabled("hsa", "api");
  return enabled;
}

void traceApiCall(const char *name, uint64_t first = 0, uint64_t second = 0) {
  if (!traceApi()) return;
  std::fprintf(stderr, "[gemstone-hsa] %s(%llu,%llu)\n", name, static_cast<unsigned long long>(first),
               static_cast<unsigned long long>(second));
}

void traceApiResult(const char *name, hsa_status_t status) {
  if (!traceApi()) return;
  std::fprintf(stderr, "[gemstone-hsa] %s -> %d\n", name, static_cast<int>(status));
}

void traceApiText(const char *name, const std::string &value) {
  if (!traceApi()) return;
  std::fprintf(stderr, "[gemstone-hsa] %s = %s\n", name, value.c_str());
}

bool traceLoaders() {
  static const bool enabled = gemstone::traceEnabled("hsa", "loaders");
  return enabled;
}

void traceLoader(const char *operation, uint64_t handle, size_t size = 0) {
  if (!traceLoaders()) return;
  std::fprintf(stderr, "[gemstone-hsa] loader %s handle=%llu size=%zu\n", operation, static_cast<unsigned long long>(handle), size);
}

void traceLoaderSymbol(const char *operation, uint64_t executable, const char *name) {
  if (!traceLoaders()) return;
  std::fprintf(stderr, "[gemstone-hsa] loader %s executable=%llu name=%s\n", operation, static_cast<unsigned long long>(executable),
               name ? name : "<null>");
}

bool isRequestedIsa(const char *name) {
  if (!name) return false;
  const std::string requested(name);
  const std::string base = requested.substr(0, requested.find(':'));
  const std::string target = gemstone::hsa::targetArch();
  const std::string hsaPrefix = "amdgcn-amd-amdhsa--";
  if (base == hsaPrefix + target || base == std::string("AMD:AMDGPU:") + target || base == std::string("AMD:") + target) return true;
  return base.starts_with(hsaPrefix) && gemstone::amdgpu::isGenericMember(std::string_view(base).substr(hsaPrefix.size()), target);
}

std::shared_ptr<Signal> findSignal(RuntimeState &runtime, hsa_signal_t signal) {
  if (signal.handle == 0) return {};
  const auto found = runtime.signals.find(signal.handle);
  return found == runtime.signals.end() ? std::shared_ptr<Signal>{} : found->second;
}

std::shared_ptr<Signal> findSignal(RuntimeState &runtime, uint64_t handle) {
  std::scoped_lock const guard(runtime.lock);
  return findSignal(runtime, hsa_signal_t{handle});
}

bool releaseDeferredSignal(RuntimeState &runtime, uint64_t handle) {
  const auto signal = findSignal(runtime, handle);
  if (!signal) return false;
  __atomic_fetch_sub(&signal->value, int64_t{1}, __ATOMIC_RELEASE);
  runtime.asyncChanged.notify_all();
  return true;
}

// Completions are deferred until consume has mirrored dirty ranges back into host memory.
class PublicSignals final : public gemstone::hsa::Signals {
public:
  explicit PublicSignals(RuntimeState &runtime) : runtime(&runtime) {}

  bool load(uint64_t handle, int64_t &value) override {
    const auto signal = findSignal(*runtime, handle);
    if (!signal) return false;
    value = __atomic_load_n(&signal->value, __ATOMIC_ACQUIRE);
    return true;
  }
  bool complete(uint64_t handle) override {
    if (!activeSignalCompletion || activeSignalCompletion->handle != 0 || !findSignal(*runtime, handle)) return false;
    activeSignalCompletion->handle = handle;
    return true;
  }
  bool fail(uint64_t handle, int32_t code) override {
    if (!activeSignalCompletion) return false;
    activeSignalCompletion->failed = true;
    activeSignalCompletion->error = code;
    return handle != 0;
  }
  bool report(uint64_t handle, int32_t code) override {
    const auto signal = findSignal(*runtime, handle);
    if (!signal) return false;
    __atomic_store_n(&signal->value, static_cast<int64_t>(code), __ATOMIC_RELEASE);
    runtime->asyncChanged.notify_all();
    return true;
  }

private:
  RuntimeState *runtime;
};

AllocationRef findAllocation(RuntimeState const &runtime, const void *pointer, size_t size = 0) {
  const auto address = reinterpret_cast<uintptr_t>(pointer);
  AllocationRef endpoint;
  for (const auto &[_, allocation] : runtime.allocations) {
    const auto base = reinterpret_cast<uintptr_t>(allocation->base);
    if (address < base || address - base > allocation->size) continue;
    if (size > allocation->size - (address - base)) continue;
    if (address - base < allocation->size) return allocation;
    endpoint = allocation;
  }
  return endpoint;
}

AllocationRef findAllocationById(RuntimeState &runtime, uint64_t id) {
  const auto found = runtime.allocationIds.find(id);
  return found == runtime.allocationIds.end() ? AllocationRef{} : found->second;
}

uint64_t nativeGlobalPointer(RuntimeState &runtime, const GlobalStorage &storage, uint64_t pointer) {
  const auto target = runtime.globalStorage ^ find_cref([&](uint64_t, const GlobalStorageRef &candidate) {
                        return candidate->program == storage.program && pointer >= candidate->elfAddress
                               && pointer - candidate->elfAddress <= candidate->size;
                      });
  if (target) return reinterpret_cast<uint64_t>(target->get().second->allocation->base) + pointer - target->get().second->elfAddress;
  constexpr uint64_t base = gemstone::address::AllocationBase;
  constexpr uint64_t span = gemstone::address::AllocationStride;
  if (pointer >= base && pointer < gemstone::address::AllocationLimit) {
    const uint64_t id = ((pointer - base) / span) + 1;
    const uint64_t offset = (pointer - base) % span;
    const auto allocation = findAllocationById(runtime, id);
    if (allocation && offset <= allocation->size) return reinterpret_cast<uint64_t>(allocation->base) + offset;
  }
  return pointer;
}

void restoreGlobalPointers(RuntimeState &runtime, const AllocationRef &allocation, size_t offset, size_t size) {
  std::scoped_lock const guard(runtime.lock);
  const auto found = runtime.globalStorage.find(allocation->id);
  if (found == runtime.globalStorage.end()) return;
  for (size_t const position : found->second->pointerOffsets) {
    if (position < offset || position - offset > size || size - (position - offset) < sizeof(uint64_t)) continue;
    auto *address = static_cast<uint8_t *>(allocation->base) + position;
    auto pointer = readNative<uint64_t>(address);
    pointer = nativeGlobalPointer(runtime, *found->second, pointer);
    std::memcpy(address, &pointer, sizeof(pointer));
  }
}

bool holdsGlobal(RuntimeState &runtime, const AllocationRef &allocation) {
  std::scoped_lock const guard(runtime.lock);
  return runtime.globalStorage.contains(allocation->id);
}

void encodeGlobalPointers(RuntimeState &runtime, const AllocationRef &allocation, size_t offset, uint8_t *bytes, size_t size) {
  std::scoped_lock const guard(runtime.lock);
  const auto global = runtime.globalStorage.find(allocation->id);
  if (global == runtime.globalStorage.end()) return;
  for (size_t position = 0; position + sizeof(uint64_t) <= size; ++position) {
    const auto pointer = readNative<uint64_t>(bytes, position);
    const auto target = findAllocation(runtime, reinterpret_cast<void *>(pointer));
    if (!target) continue;
    const uint64_t relative = pointer - reinterpret_cast<uint64_t>(target->base);
    const auto bound = runtime.globalStorage.find(target->id);
    // Ordinary allocations retain their registered native address, matching typed kernel arguments.
    const uint64_t encoded =
        bound != runtime.globalStorage.end() && bound->second->program == global->second->program && relative <= bound->second->size
            ? bound->second->elfAddress + relative
            : pointer;
    std::memcpy(bytes + position, &encoded, sizeof(encoded));
    auto &fields = global->second->pointerOffsets;
    if (!(fields ^ contains(offset + position))) fields.push_back(offset + position);
    position += sizeof(uint64_t) - 1;
  }
}

hsa_status_t transferStatus(const gemstone::execution::Error &failure) {
  std::fprintf(stderr, "Gemstone HSA transfer failed: %s\n", failure.detail.c_str());
  return failure.kind == gemstone::execution::FailureKind::OutOfResources ? HSA_STATUS_ERROR_OUT_OF_RESOURCES : HSA_STATUS_ERROR;
}

hsa_status_t upload(RuntimeState &runtime, const AllocationRef &allocation, size_t offset, size_t size) {
  std::scoped_lock const transfer(allocation->transferLock);
  if (allocation->retired) return HSA_STATUS_ERROR;
  if (allocation->pool == CpuPool) return HSA_STATUS_SUCCESS;
  const bool trace = traceMemory();
  if (trace) {
    std::fprintf(stderr,
                 "Gemstone HSA upload begin allocation=%llu offset=%zu size=%zu sample=", static_cast<unsigned long long>(allocation->id),
                 offset, size);
    const auto *sample = static_cast<const uint8_t *>(allocation->base) + offset;
    for (size_t index = 0; index < std::min<size_t>(16, size); ++index)
      std::fprintf(stderr, "%02x", sample[index]);
    std::fprintf(stderr, "\n");
  }
  const auto *source = static_cast<const uint8_t *>(allocation->base) + offset;
  std::vector<uint8_t> relocated;
  if (holdsGlobal(runtime, allocation)) {
    relocated.assign(source, source + size);
    encodeGlobalPointers(runtime, allocation, offset, relocated.data(), size);
    source = relocated.data();
  }
  gemstone::execution::Error failure;
  if (!uploadAllocation(*runtime.client, AllocationId{static_cast<int64_t>(allocation->id)}, offset, source, size, TransferBatch,
                        &failure)) {
    if (trace)
      std::fprintf(stderr, "Gemstone HSA upload failed allocation=%llu offset=%zu size=%zu error=%s\n",
                   static_cast<unsigned long long>(allocation->id), offset, size, runtime.client->error().c_str());
    return transferStatus(failure);
  }
  if (trace)
    std::fprintf(stderr, "Gemstone HSA upload end allocation=%llu offset=%zu size=%zu\n", static_cast<unsigned long long>(allocation->id),
                 offset, size);
  return HSA_STATUS_SUCCESS;
}

hsa_status_t download(RuntimeState &runtime, const AllocationRef &allocation, size_t offset, size_t size) {
  if (allocation->pool == CpuPool) return HSA_STATUS_SUCCESS;
  std::scoped_lock const transfer(allocation->transferLock);
  if (allocation->retired) return HSA_STATUS_ERROR;
  const bool trace = traceMemory();
  if (trace)
    std::fprintf(stderr, "Gemstone HSA download begin allocation=%llu offset=%zu size=%zu\n",
                 static_cast<unsigned long long>(allocation->id), offset, size);
  gemstone::execution::Error failure;
  if (!downloadAllocation(*runtime.client, AllocationId{static_cast<int64_t>(allocation->id)}, offset,
                          static_cast<uint8_t *>(allocation->base) + offset, size, TransferBatch, &failure))
    return transferStatus(failure);
  restoreGlobalPointers(runtime, allocation, offset, size);
  if (trace) {
    const auto *sample = static_cast<const uint8_t *>(allocation->base) + offset;
    std::fprintf(stderr, "Gemstone HSA download end allocation=%llu sample=", static_cast<unsigned long long>(allocation->id));
    for (size_t index = 0; index < std::min<size_t>(16, size); ++index)
      std::fprintf(stderr, "%02x", sample[index]);
    std::fprintf(stderr, "\n");
  }
  return HSA_STATUS_SUCCESS;
}

hsa_status_t downloadRows(RuntimeState &runtime, const AllocationRef &allocation, const Rectangle &rectangle, uint8_t *host,
                          size_t hostRowPitch, size_t hostSlicePitch) {
  std::scoped_lock const transfer(allocation->transferLock);
  if (allocation->retired) return HSA_STATUS_ERROR;
  gemstone::execution::Error failure;
  if (!downloadRectangle(*runtime.client, AllocationId{static_cast<int64_t>(allocation->id)}, rectangle, host, hostRowPitch, hostSlicePitch,
                         TransferBatch, &failure))
    return transferStatus(failure);
  for (size_t slice = 0; slice < rectangle.sliceCount; ++slice)
    for (size_t row = 0; row < rectangle.rowCount; ++row)
      restoreGlobalPointers(runtime, allocation, rectangle.offset + (slice * rectangle.slicePitch) + (row * rectangle.rowPitch),
                            rectangle.rowBytes);
  return HSA_STATUS_SUCCESS;
}

hsa_status_t uploadRows(RuntimeState &runtime, const AllocationRef &allocation, const Rectangle &rectangle, const uint8_t *host,
                        size_t hostRowPitch, size_t hostSlicePitch) {
  std::scoped_lock const transfer(allocation->transferLock);
  if (allocation->retired) return HSA_STATUS_ERROR;
  std::vector<uint8_t> packed;
  if (holdsGlobal(runtime, allocation)) {
    packed.resize(rectangle.sliceCount * rectangle.rowCount * rectangle.rowBytes);
    auto *target = packed.data();
    for (size_t slice = 0; slice < rectangle.sliceCount; ++slice)
      for (size_t row = 0; row < rectangle.rowCount; ++row, target += rectangle.rowBytes) {
        std::memcpy(target, host + (slice * hostSlicePitch) + (row * hostRowPitch), rectangle.rowBytes);
        encodeGlobalPointers(runtime, allocation, rectangle.offset + (slice * rectangle.slicePitch) + (row * rectangle.rowPitch), target,
                             rectangle.rowBytes);
      }
    host = packed.data();
    hostRowPitch = rectangle.rowBytes;
    hostSlicePitch = rectangle.rowBytes * rectangle.rowCount;
  }
  gemstone::execution::Error failure;
  if (!uploadRectangle(*runtime.client, AllocationId{static_cast<int64_t>(allocation->id)}, rectangle, host, hostRowPitch, hostSlicePitch,
                       TransferBatch, &failure))
    return transferStatus(failure);
  return HSA_STATUS_SUCCESS;
}

std::vector<gemstone::MemoryRange> liveTransferRanges(RuntimeState &runtime, const AllocationRef &allocation, size_t offset, size_t size) {
  const gemstone::MemoryRange requested{.base = reinterpret_cast<uintptr_t>(allocation->base) + offset, .size = size};
  if (allocation->owned) return {requested};
  std::scoped_lock const guard(runtime.lock);
  return gemstone::coveredMemoryRanges(requested, runtime.registrations.ranges());
}

int mirrorBack(RuntimeState &runtime) {
  // A completion may drain several queues' dirty ranges. Serialise the entire
  // drain and copy-back so every queue publishes its signal after those writes.
  std::scoped_lock const mirrorGuard(runtime.mirrorLock);
  auto ranges = runtime.aql->takeDirtyRanges();
  if (runtime.traceMemoryEnabled) std::fprintf(stderr, "Gemstone HSA mirror query count=%zu\n", ranges.size());
  ranges ^= sort_by([](const auto &range) { return std::pair{range.allocation.value, range.offset.value}; });
  for (size_t begin = 0; begin < ranges.size();) {
    size_t end = begin + 1;
    while (end < ranges.size() && ranges[end].allocation.value == ranges[begin].allocation.value)
      ++end;
    AllocationRef allocation;
    {
      std::scoped_lock const guard(runtime.lock);
      allocation = findAllocationById(runtime, static_cast<uint64_t>(ranges[begin].allocation.value));
    }
    if (!allocation) return -1;
    const std::vector<DirtyRange> dirty(ranges.begin() + static_cast<ptrdiff_t>(begin), ranges.begin() + static_cast<ptrdiff_t>(end));
    for (const auto &range : dirty)
      if (std::cmp_greater(range.offset.value, allocation->size)
          || static_cast<uint64_t>(range.size.value) > allocation->size - static_cast<uint64_t>(range.offset.value))
        return -1;
    if (allocation->owned && allocation->pool == GpuPool) {
      std::scoped_lock const transfer(allocation->transferLock);
      if (allocation->retired) return -1;
      if (!readDirtyRanges(
              *runtime.client, dirty,
              [&](const DirtyRange &range, const uint8_t *bytes) {
                const auto offset = static_cast<size_t>(range.offset.value);
                const auto size = static_cast<size_t>(range.size.value);
                std::memcpy(static_cast<uint8_t *>(allocation->base) + offset, bytes, size);
                restoreGlobalPointers(runtime, allocation, offset, size);
                return true;
              },
              DirtyReadMaximumGap, TransferBatch))
        return -1;
    } else {
      for (const auto &range : dirty)
        for (const auto live : liveTransferRanges(runtime, allocation, range.offset.value, range.size.value))
          if (download(runtime, allocation, live.base - reinterpret_cast<uintptr_t>(allocation->base), live.size) != 0) return -1;
    }
    begin = end;
  }
  return 0;
}

void stopAsyncWorkers(RuntimeState &runtime, std::unique_lock<std::mutex> &guard) {
  runtime.asyncStopping = true;
  runtime.asyncChanged.notify_all();
  guard.unlock();
  for (auto &worker : runtime.asyncWorkers)
    if (worker.joinable()) worker.join();
  runtime.asyncWorkers.clear();
  guard.lock();
}

hsa_status_t queueStatus(int32_t code) {
  using gemstone::hsa::PacketFailure;
  switch (static_cast<PacketFailure>(code)) {
    case PacketFailure::KernelNotInstalled: return HSA_STATUS_ERROR_INVALID_CODE_OBJECT;
    case PacketFailure::ExecutionFailed: return HSA_STATUS_ERROR_EXCEPTION;
    case PacketFailure::UnreadableDependency:
    case PacketFailure::MalformedPacket: return HSA_STATUS_ERROR_INVALID_PACKET_FORMAT;
    case PacketFailure::InvalidMemoryReference:
    case PacketFailure::MisalignedAccess: return static_cast<hsa_status_t>(HSA_STATUS_ERROR_MEMORY_APERTURE_VIOLATION);
    case PacketFailure::InvalidDimensions: return HSA_STATUS_ERROR_INCOMPATIBLE_ARGUMENTS;
    case PacketFailure::InvalidGrid: return HSA_STATUS_ERROR_INVALID_ARGUMENT;
    case PacketFailure::IllegalInstruction: return static_cast<hsa_status_t>(HSA_STATUS_ERROR_ILLEGAL_INSTRUCTION);
    case PacketFailure::OutOfResources: return HSA_STATUS_ERROR_OUT_OF_RESOURCES;
    case PacketFailure::InvalidCodeObject: return HSA_STATUS_ERROR_INVALID_CODE_OBJECT;
    case PacketFailure::AssertionFailed:
    case PacketFailure::Trapped: return HSA_STATUS_ERROR_EXCEPTION;
  }
  return HSA_STATUS_ERROR_EXCEPTION;
}

void reportQueueError(RuntimeState &runtime, uint64_t queueId, gemstone::hsa::PacketFailure failure, std::string detail) {
  std::scoped_lock const guard(runtime.lock);
  const auto found = runtime.queues ^ find_cref([&](const hsa_queue_t *, const QueueRef &queue) { return queue->value.id == queueId; });
  if (!found) return;
  runtime.queueErrors.push_back(QueueError{.queue = found->get().second, .failure = failure, .detail = std::move(detail)});
  runtime.asyncChanged.notify_all();
}

bool isExecutionFault(hsa_status_t status) {
  switch (static_cast<int>(status)) {
    case HSA_STATUS_ERROR_MEMORY_APERTURE_VIOLATION:
    case HSA_STATUS_ERROR_MEMORY_FAULT:
    case HSA_STATUS_ERROR_ILLEGAL_INSTRUCTION:
    case HSA_STATUS_ERROR_EXCEPTION: return true;
    default: return false;
  }
}

// A queue without a callback aborts on any error, as ROCr's default handler does. As on an RX 6550M, traps and
// misaligned atomics leave the process running after the callback, and a page fault reaches the system event handlers
// instead. The other execution faults abort even after a callback.
[[noreturn]] void abortOnQueueFault(hsa_status_t status, hsa_queue_t *queue, const std::string &detail) {
  const char *enabled = std::getenv("HSA_ENABLE_QUEUE_FAULT_MESSAGE");
  if (!enabled || std::strcmp(enabled, "0") != 0) {
    const char *message = "UNKNOWN ERROR";
    hsa_status_string(status, &message);
    std::fprintf(stderr, "Queue at %p inactivated due to async error:\n\t%s\n", static_cast<void *>(queue), message);
    if (!detail.empty()) std::fprintf(stderr, "\t%s\n", detail.c_str());
    std::fflush(stderr);
  }
  std::abort();
}

bool ensureDeviceHeap(RuntimeState &runtime);

PacketResult consume(RuntimeState &runtime, uint64_t queueId, const void *packet, bool cooperative, uint32_t device) {
  if (!ensureDeviceHeap(runtime)) return PacketResult::Fatal;
  // A queue producer may recycle a ring slot as soon as it observes the
  // consumer's read index. Keep one immutable packet image for the whole
  // execute/failure path; otherwise a concurrent header update can make the
  // two decodes disagree.
  std::array<uint8_t, gemstone::hsa::AqlPacketSize> stable{};
  std::memcpy(stable.data(), packet, stable.size());
  // Device allocations remain remote-authoritative. Explicit copy/fill APIs
  // publish host changes; a dispatch must not re-upload stale shadow bytes over
  // another queue's in-flight device writes. CPU pools use exact host demand.
  DeferredSignalCompletion completion;
  const auto result = [&] {
    const SignalCompletionScope scope(completion);
    return runtime.aql->consume(stable.data(), cooperative, device);
  }();
  if (result == PacketResult::Retry) return result;
  // A failed packet leaves its completion signal untouched and halts the queue, as the ROCr packet processor does.
  const auto halt = [&](int32_t code) {
    reportQueueError(runtime, queueId, static_cast<gemstone::hsa::PacketFailure>(code), runtime.aql->lastError());
    return PacketResult::Fatal;
  };
  if (completion.failed) return halt(completion.error);
  if (result != PacketResult::Accepted) return halt(static_cast<int32_t>(gemstone::hsa::PacketFailure::ExecutionFailed));
  // Host-demand writes and allocation copy-back must precede the completion signal.
  if (mirrorBack(runtime) != 0) return halt(static_cast<int32_t>(gemstone::hsa::PacketFailure::ExecutionFailed));
  if (completion.handle != 0 && !releaseDeferredSignal(runtime, completion.handle))
    return halt(static_cast<int32_t>(gemstone::hsa::PacketFailure::ExecutionFailed));
  return result;
}

bool signalCondition(int64_t value, hsa_signal_condition_t condition, int64_t compare) {
  switch (condition) {
    case HSA_SIGNAL_CONDITION_EQ: return value == compare;
    case HSA_SIGNAL_CONDITION_NE: return value != compare;
    case HSA_SIGNAL_CONDITION_LT: return value < compare;
    case HSA_SIGNAL_CONDITION_GTE: return value >= compare;
  }
  return false;
}

thread_local const char *currentFaultDetail = "";
thread_local const Queue *currentFaultQueue = nullptr;

bool systemHandlersTake(const Queue &queue, const std::vector<std::pair<hsa_amd_system_event_callback_t, void *>> &handlers) {
  hsa_amd_event_t event{};
  event.event_type = HSA_AMD_GPU_MEMORY_FAULT_EVENT;
  event.memory_fault.agent = hsa_agent_t{deviceHandle(GpuAgent, queue.device)};
  event.memory_fault.fault_reason_mask = HSA_AMD_MEMORY_FAULT_PAGE_NOT_PRESENT;
  bool taken = false;
  for (const auto &[callback, data] : handlers)
    taken = callback(&event, data) == HSA_STATUS_SUCCESS || taken;
  return taken;
}

void handleQueueError(Queue &queue, gemstone::hsa::PacketFailure failure, const std::string &detail,
                      const std::vector<std::pair<hsa_amd_system_event_callback_t, void *>> &handlers) {
  using gemstone::hsa::PacketFailure;
  currentFaultDetail = detail.c_str();
  currentFaultQueue = &queue;
  const auto status = queueStatus(static_cast<int32_t>(failure));
  if (failure == PacketFailure::InvalidMemoryReference) {
    if (!systemHandlersTake(queue, handlers)) abortOnQueueFault(status, &queue.value, detail);
    return;
  }
  if (queue.callback) queue.callback(status, &queue.value, queue.callbackData);
  const bool survivable = failure == PacketFailure::Trapped || failure == PacketFailure::MisalignedAccess;
  if (!queue.callback || (isExecutionFault(status) && !survivable)) abortOnQueueFault(status, &queue.value, detail);
}

void runAsyncHandlers(RuntimeState &runtime) {
  std::unique_lock<std::mutex> lock(runtime.lock);
  while (!runtime.asyncStopping) {
    runtime.asyncChanged.wait_for(lock, std::chrono::microseconds(100));
    if (runtime.asyncStopping) break;
    if (!runtime.queueErrors.empty()) {
      auto [queue, failure, detail] = std::move(runtime.queueErrors.front());
      runtime.queueErrors.erase(runtime.queueErrors.begin());
      const auto handlers = runtime.systemEventHandlers;
      queue->errorHandlerRunning = true;
      runningQueueError = true;
      lock.unlock();
      // Queue callbacks may re-enter the runtime or destroy their queue. Run on
      // the notification pool, never on the queue consumer or under its locks.
      handleQueueError(*queue, failure, detail, handlers);
      currentFaultDetail = "";
      currentFaultQueue = nullptr;
      lock.lock();
      runningQueueError = false;
      queue->errorHandlerRunning = false;
      queue.reset();
      runtime.asyncChanged.notify_all();
      continue;
    }
    const auto ready =
        runtime.asyncHandlers ^ index_where_maybe([](const auto &entry) {
          const auto current = __atomic_load_n(&entry->signal->value, __ATOMIC_ACQUIRE);
          return entry->signal->live.load(std::memory_order_acquire) && signalCondition(current, entry->condition, entry->compare);
        });
    if (!ready) continue;
    const auto position = runtime.asyncHandlers.begin() + static_cast<ptrdiff_t>(*ready);
    const auto entry = std::move(*position);
    runtime.asyncHandlers.erase(position);
    lock.unlock();
    const auto current = __atomic_load_n(&entry->signal->value, __ATOMIC_ACQUIRE);
    const bool keep = entry->handler(current, entry->argument);
    lock.lock();
    if (keep && !runtime.asyncStopping && entry->signal->live.load(std::memory_order_acquire)) runtime.asyncHandlers.push_back(entry);
    runtime.asyncChanged.notify_all();
  }
}

bool timedOut(std::chrono::steady_clock::time_point start, uint64_t timeoutHint) {
  if (timeoutHint == UINT64_MAX) return false;
  const auto elapsed = std::chrono::duration_cast<std::chrono::nanoseconds>(std::chrono::steady_clock::now() - start);
  return elapsed.count() >= 0 && std::cmp_greater_equal(elapsed.count(), timeoutHint);
}

hsa_signal_value_t waitSignal(hsa_signal_t signal, hsa_signal_condition_t condition, hsa_signal_value_t compare, uint64_t timeoutHint) {
  auto &runtime = state();
  std::shared_ptr<Signal> value;
  {
    std::scoped_lock const guard(runtime.lock);
    value = findSignal(runtime, signal);
  }
  if (!value) return 0;
  const auto start = std::chrono::steady_clock::now();
  for (;;) {
    const int64_t current = __atomic_load_n(&value->value, __ATOMIC_ACQUIRE);
    if (signalCondition(current, condition, compare) || timedOut(start, timeoutHint)) return current;
    std::this_thread::yield();
  }
}

int completeSignal(hsa_signal_t signal) {
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  const auto value = findSignal(runtime, signal);
  if (!value) return -1;
  __atomic_fetch_sub(&value->value, int64_t{1}, __ATOMIC_RELEASE);
  return 0;
}

// progress or a server heartbeat within the RPC window keeps a long dispatch alive
bool silentPastWindow(std::chrono::steady_clock::time_point progress) {
  const auto lastSign = std::max(progress, gemstone::execution::lastHeartbeat());
  return std::chrono::steady_clock::now() - lastSign >= std::chrono::seconds(gemstone::environment::rpcTimeoutSeconds());
}

bool awaitQueuedDispatches(RuntimeState &runtime) {
  std::vector<std::pair<QueueRef, uint64_t>> pending;
  {
    std::scoped_lock const guard(runtime.lock);
    pending = runtime.queues | values() | filter([](const QueueRef &queue) { return queue->aql->active(); })
              | map([](const QueueRef &queue) { return std::pair{queue, __atomic_load_n(queue->aql->writeIndex(), __ATOMIC_ACQUIRE)}; })
              | to_vector();
  }
  // a barrier on a host signal sends no heartbeat, so the wait must be bounded by the RPC window
  return pending ^ forall([&](const QueueRef &queue, uint64_t target) {
           auto observed = __atomic_load_n(queue->aql->readIndex(), __ATOMIC_ACQUIRE);
           auto progress = std::chrono::steady_clock::now();
           while (queue->aql->active() && observed < target) {
             if (silentPastWindow(progress)) {
               if (traceMemory())
                 std::fprintf(stderr, "Gemstone HSA queue drain timed out waiting for packet %lu\n", static_cast<unsigned long>(target));
               return false;
             }
             std::this_thread::sleep_for(std::chrono::milliseconds(1));
             const auto current = __atomic_load_n(queue->aql->readIndex(), __ATOMIC_ACQUIRE);
             if (current != observed) {
               observed = current;
               progress = std::chrono::steady_clock::now();
             }
           }
           return true;
         });
}

/** Admits the registered remote allocation `id` for `[base, base + size)`, handed out at `start`, running `releaseRemote`
 * on failure.
 */
hsa_status_t admitAllocation(RuntimeState &runtime, void *base, size_t size, void *start, uint64_t id, uint64_t pool, bool owned,
                             bool imported, uint32_t device, uint64_t charged, const std::function<void()> &releaseRemote) {
  if (!runtime.aql->registerAllocation(reinterpret_cast<uint64_t>(base), size, id)) {
    releaseRemote();
    return HSA_STATUS_ERROR_OUT_OF_RESOURCES;
  }
  const bool admitted = [&] {
    try {
      auto allocation = std::make_shared<Allocation>(base, size, start, id, pool, owned, device, charged);
      allocation->imported = imported;
      std::scoped_lock const guard(runtime.lock);
      runtime.allocations.emplace(start, allocation);
      runtime.allocationIds.emplace(id, allocation);
      if (runtime.ledger.tryCharge(device, charged, deviceMemoryBytes())) return true;
      runtime.allocations.erase(start);
      runtime.allocationIds.erase(id);
      return false;
    } catch (...) {
      return false;
    }
  }();
  if (admitted) return HSA_STATUS_SUCCESS;
  runtime.aql->unregisterAllocation(reinterpret_cast<uint64_t>(base));
  releaseRemote();
  return HSA_STATUS_ERROR_OUT_OF_RESOURCES;
}

/** Registers a remote allocation for `[base, base + size)`, handed out at `start`, rolling back the registration and
 * running `release` on failure.
 */
hsa_status_t registerRemoteAllocation(RuntimeState &runtime, void *base, size_t size, void *start, uint64_t pool, bool owned,
                                      bool hostBacked, uint32_t device, uint64_t charged, const std::function<void()> &release) {
  const uint32_t devices = pool == CpuPool ? gemstone::execution::AllDevices : uint32_t{1} << device;
  const auto registered = registerAllocation(*runtime.client, size, base, hostBacked, devices);
  if (!registered) {
    release();
    return HSA_STATUS_ERROR_OUT_OF_RESOURCES;
  }
  const auto id = static_cast<uint64_t>(registered->value);
  return admitAllocation(runtime, base, size, start, id, pool, owned, false, device, charged, [&] {
    if (traceMemory()) std::fprintf(stderr, "Gemstone HSA release request allocation=%llu\n", static_cast<unsigned long long>(id));
    (void)runtime.client->call(ReleaseAllocation{*registered});
    release();
  });
}

// ROCr allocations are page-granular and several vendor kernels use the
// following granule for private algorithmic scratch even when the logical
// user range ends exactly at the previous page boundary.
// Keep two trailing granules. Vendor algorithm kernels commonly perform a
// masked vector load at the first address beyond a logical allocation; the
// hardware allocator's page-granular mapping makes that harmless, while
// the emulator's checked view needs the same padding explicitly. A leading
// granule does the same for Tensile's GEMMs, which shift a matrix's buffer
// base back by a vector and read the bytes before it.
std::optional<size_t> guardedSize(size_t requested) {
  if (requested > std::numeric_limits<size_t>::max() - (AllocationGranule - 1U)) return std::nullopt;
  const size_t rounded = (requested + AllocationGranule - 1U) & ~(static_cast<size_t>(AllocationGranule) - 1U);
  if (rounded > std::numeric_limits<size_t>::max() - (size_t{3} * AllocationGranule)) return std::nullopt;
  return AllocationGranule + rounded + (size_t{2} * AllocationGranule);
}

hsa_status_t allocate(RuntimeState &runtime, uint64_t pool, size_t requested, void **result, bool owned, uint32_t device = 0) {
  if (!result || requested == 0) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  if (owned && pool == GpuPool && !runtime.ledger.fits(device, requested, deviceMemoryBytes())) return HSA_STATUS_ERROR_OUT_OF_RESOURCES;
  const auto guarded = guardedSize(requested);
  if (!guarded) return HSA_STATUS_ERROR_OUT_OF_RESOURCES;
  const size_t size = *guarded;
  void *memory = nullptr;
  memory = gemstone::platform::alignedAllocate(AllocationGranule, size);
  if (!memory) return HSA_STATUS_ERROR_OUT_OF_RESOURCES;
  std::memset(memory, 0, size);
  void *start = static_cast<uint8_t *>(memory) + AllocationGranule;
  const uint64_t charged = owned && pool == GpuPool ? requested : 0;
  const auto status = registerRemoteAllocation(runtime, memory, size, start, pool, owned, pool == CpuPool, device, charged,
                                               [memory] { gemstone::platform::alignedFree(memory); });
  if (status != HSA_STATUS_SUCCESS) {
    if (traceMemory())
      std::fprintf(stderr, "Gemstone HSA allocation alias failed size=%zu error=%s\n", size, runtime.client->error().c_str());
    return status;
  }
  *result = start;
  return HSA_STATUS_SUCCESS;
}

bool shareWithAllDevices(RuntimeState &runtime, void *pointer) {
  std::scoped_lock const guard(runtime.lock);
  const auto allocation = findAllocation(runtime, pointer);
  allocation->accessMask = (uint32_t{1} << gpuCount()) - 1U;
  return setAllocationDevices(*runtime.client, AllocationId{static_cast<int64_t>(allocation->id)}, allocation->accessMask);
}

bool ensureDeviceHeap(RuntimeState &runtime) {
  std::scoped_lock const guard(runtime.deviceHeapMutex);
  if (runtime.deviceHeap) return true;
  const size_t limit = (runtime.deviceHeapLimit + DeviceHeapGranule - 1U) & ~(DeviceHeapGranule - 1U);
  const size_t size = limit + DeviceHeapHeaderBytes;
  void *region = nullptr;
  if (allocate(runtime, GpuPool, size, &region, true) != HSA_STATUS_SUCCESS) return false;
  if (!shareWithAllDevices(runtime, region)) return false;
  runtime.deviceHeapLimit = limit;
  runtime.deviceHeap = region;
  runtime.aql->setDeviceHeap(reinterpret_cast<uint64_t>(region), size);
  return true;
}

hsa_status_t freeAllocation(RuntimeState &runtime, void *pointer, bool requireOwned) {
  if (!pointer) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  AllocationRef allocation;
  {
    std::scoped_lock const guard(runtime.lock);
    const auto found = runtime.allocations.find(pointer);
    if (found == runtime.allocations.end() || (requireOwned && (!found->second->owned || found->second->imported)))
      return HSA_STATUS_ERROR_INVALID_ALLOCATION;
    allocation = found->second;
    if (runtime.globalStorage.contains(allocation->id)) return HSA_STATUS_ERROR_INVALID_ALLOCATION;
  }
  {
    std::scoped_lock const transfer(allocation->transferLock);
    if (allocation->retired || allocation->freeing) return HSA_STATUS_ERROR_INVALID_ALLOCATION;
    allocation->freeing = true;
  }
  // mirror-back needs transferLock to finish, so wait for it without holding the lock
  const auto waitStart = std::chrono::steady_clock::now();
  for (;;) {
    const AllocationId id{static_cast<int64_t>(allocation->id)};
    const auto released =
        allocation->imported ? runtime.client->call(CloseImportedAllocation{id}) : runtime.client->call(ReleaseAllocation{id});
    if (released) break;
    if (!released.error().detail.contains("retained by completion") || silentPastWindow(waitStart)) {
      std::scoped_lock const transfer(allocation->transferLock);
      allocation->freeing = false;
      if (traceMemory())
        std::fprintf(stderr, "Gemstone HSA release allocation=%llu failed: %s\n", static_cast<unsigned long long>(allocation->id),
                     released.error().detail.c_str());
      return HSA_STATUS_ERROR;
    }
    std::this_thread::sleep_for(std::chrono::milliseconds(1));
  }
  {
    std::scoped_lock const transfer(allocation->transferLock);
    allocation->retired = true;
  }
  {
    std::scoped_lock const guard(runtime.lock);
    runtime.allocations.erase(pointer);
    runtime.allocationIds.erase(allocation->id);
    runtime.ledger.refund(allocation->device, allocation->charged);
  }
  runtime.aql->unregisterAllocation(reinterpret_cast<uint64_t>(allocation->base));
  if (allocation->owned) gemstone::platform::alignedFree(allocation->base);
  return HSA_STATUS_SUCCESS;
}

bool validPowerOfTwo(uint32_t value) { return value >= QueueMinimum && value <= QueueMaximum && (value & (value - 1U)) == 0; }

std::shared_ptr<Reader> reader(RuntimeState &runtime, hsa_code_object_reader_t handle) {
  const auto found = runtime.readers.find(handle.handle);
  return found == runtime.readers.end() ? std::shared_ptr<Reader>{} : found->second;
}

ExecutableRef executable(RuntimeState &runtime, hsa_executable_t handle) {
  const auto found = runtime.executables.find(handle.handle);
  return found == runtime.executables.end() ? ExecutableRef{} : found->second;
}

} // namespace

extern "C" hsa_status_t hsa_status_string(hsa_status_t status, const char **statusString) {
  if (!statusString) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  if (static_cast<int>(status) == HSA_STATUS_ERROR_MEMORY_APERTURE_VIOLATION) {
    *statusString = "memory aperture violation";
    return HSA_STATUS_SUCCESS;
  }
  if (static_cast<int>(status) == HSA_STATUS_ERROR_ILLEGAL_INSTRUCTION) {
    *statusString = "illegal instruction";
    return HSA_STATUS_SUCCESS;
  }
  switch (status) {
    case HSA_STATUS_SUCCESS: *statusString = "success"; return HSA_STATUS_SUCCESS;
    case HSA_STATUS_INFO_BREAK: *statusString = "information break"; return HSA_STATUS_SUCCESS;
    case HSA_STATUS_ERROR_NOT_INITIALIZED:
      *statusString = "HSA_STATUS_ERROR_NOT_INITIALIZED: An API other than hsa_init has been invoked while the reference count of the HSA "
                      "runtime is zero.";
      return HSA_STATUS_SUCCESS;
    case HSA_STATUS_ERROR_INVALID_ARGUMENT: *statusString = "invalid argument"; return HSA_STATUS_SUCCESS;
    case HSA_STATUS_ERROR_INVALID_AGENT: *statusString = "invalid agent"; return HSA_STATUS_SUCCESS;
    case HSA_STATUS_ERROR_INVALID_REGION: *statusString = "invalid region"; return HSA_STATUS_SUCCESS;
    case HSA_STATUS_ERROR_INVALID_SIGNAL: *statusString = "invalid signal"; return HSA_STATUS_SUCCESS;
    case HSA_STATUS_ERROR_INVALID_QUEUE: *statusString = "invalid queue"; return HSA_STATUS_SUCCESS;
    case HSA_STATUS_ERROR_INVALID_EXECUTABLE: *statusString = "invalid executable"; return HSA_STATUS_SUCCESS;
    case HSA_STATUS_ERROR_INVALID_CODE_OBJECT_READER: *statusString = "invalid code object reader"; return HSA_STATUS_SUCCESS;
    case HSA_STATUS_ERROR_INVALID_SYMBOL_NAME: *statusString = "invalid symbol name"; return HSA_STATUS_SUCCESS;
    case HSA_STATUS_ERROR_FROZEN_EXECUTABLE: *statusString = "frozen executable"; return HSA_STATUS_SUCCESS;
    case HSA_STATUS_ERROR_INCOMPATIBLE_ARGUMENTS: *statusString = "incompatible arguments"; return HSA_STATUS_SUCCESS;
    case HSA_STATUS_ERROR_INVALID_PACKET_FORMAT: *statusString = "invalid packet format"; return HSA_STATUS_SUCCESS;
    case HSA_STATUS_ERROR_INVALID_CODE_OBJECT: *statusString = "invalid code object"; return HSA_STATUS_SUCCESS;
    case HSA_STATUS_ERROR_EXCEPTION: *statusString = "hardware exception"; return HSA_STATUS_SUCCESS;
    default: *statusString = "HSA error"; return HSA_STATUS_SUCCESS;
  }
}

namespace {
/** Samplers are not provided; the images extension's table answers so for them. */
constexpr auto NoSamplers = static_cast<hsa_status_t>(HSA_STATUS_ERROR_NOT_SUPPORTED);

/** The extensions the GPU agent supports, as a bitmask by extension identifier: the images extension. */
hsa_status_t extensionMask(void *value) {
  std::memset(value, 0, 128);
  static_cast<uint8_t *>(value)[HSA_EXTENSION_IMAGES / 8] |= static_cast<uint8_t>(1U << (HSA_EXTENSION_IMAGES % 8));
  return HSA_STATUS_SUCCESS;
}
} // namespace

extern "C" hsa_status_t hsa_system_get_info(hsa_system_info_t attribute, void *value) {
  const auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!value) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  switch (attribute) {
    case HSA_SYSTEM_INFO_VERSION_MAJOR: return copyStatus(value, uint16_t(1));
    case HSA_SYSTEM_INFO_VERSION_MINOR: return copyStatus(value, uint16_t(0));
    case HSA_SYSTEM_INFO_TIMESTAMP: {
      const auto now = std::chrono::duration_cast<std::chrono::microseconds>(std::chrono::steady_clock::now().time_since_epoch()).count();
      return copyStatus(value, static_cast<uint64_t>(now));
    }
    case HSA_SYSTEM_INFO_TIMESTAMP_FREQUENCY: return copyStatus(value, uint64_t(1000000));
    case HSA_SYSTEM_INFO_SIGNAL_MAX_WAIT: return copyStatus(value, UINT64_MAX);
    case HSA_SYSTEM_INFO_ENDIANNESS: return copyStatus(value, HSA_ENDIANNESS_LITTLE);
    case HSA_SYSTEM_INFO_MACHINE_MODEL: return copyStatus(value, HSA_MACHINE_MODEL_LARGE);
    case HSA_SYSTEM_INFO_EXTENSIONS: return extensionMask(value);
    case HSA_AMD_SYSTEM_INFO_SVM_SUPPORTED: return copyStatus(value, false);
    case HSA_AMD_SYSTEM_INFO_SVM_ACCESSIBLE_BY_DEFAULT: return copyStatus(value, false);
    case HSA_AMD_SYSTEM_INFO_EXT_VERSION_MAJOR: return copyStatus(value, uint16_t(HSA_AMD_INTERFACE_VERSION_MAJOR));
    case HSA_AMD_SYSTEM_INFO_EXT_VERSION_MINOR: return copyStatus(value, uint16_t(HSA_AMD_INTERFACE_VERSION_MINOR));
    case HSA_AMD_SYSTEM_INFO_MWAITX_ENABLED: return copyStatus(value, false);
    case HSA_AMD_SYSTEM_INFO_DMABUF_SUPPORTED: return copyStatus(value, false);
    case HSA_AMD_SYSTEM_INFO_XNACK_ENABLED: return copyStatus(value, gemstone::environment::enabled(gemstone::environment::SystemPagingOn));
    case HSA_AMD_SYSTEM_INFO_VIRTUAL_MEM_API_SUPPORTED: return copyStatus(value, false);
    default: return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  }
}

#ifdef GEMSTONE_HSA_RUNTIME_LIBRARY
  #define GEMSTONE_EXPORTED(name) gemstone_boundary_##name
#else
  #define GEMSTONE_EXPORTED(name) name
#endif

// The images extension is the one public table; others are rejected rather than published as null functions.
extern "C" hsa_status_t hsa_system_get_major_extension_table(uint16_t extension, uint16_t versionMajor, size_t size, void *table) {
  traceApiCall("hsa_system_get_major_extension_table", extension, versionMajor);
  if (const auto status = requireInitialised(state()); status != HSA_STATUS_SUCCESS) return status;
  if (extension != HSA_EXTENSION_IMAGES || versionMajor != 1 || !table) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  hsa_ext_images_1_pfn_t images{};
  images.hsa_ext_image_get_capability = GEMSTONE_EXPORTED(hsa_ext_image_get_capability);
  images.hsa_ext_image_data_get_info = GEMSTONE_EXPORTED(hsa_ext_image_data_get_info);
  images.hsa_ext_image_create = GEMSTONE_EXPORTED(hsa_ext_image_create);
  images.hsa_ext_image_destroy = GEMSTONE_EXPORTED(hsa_ext_image_destroy);
  images.hsa_ext_image_copy = GEMSTONE_EXPORTED(hsa_ext_image_copy);
  images.hsa_ext_image_import = GEMSTONE_EXPORTED(hsa_ext_image_import);
  images.hsa_ext_image_export = GEMSTONE_EXPORTED(hsa_ext_image_export);
  images.hsa_ext_image_clear = GEMSTONE_EXPORTED(hsa_ext_image_clear);
  images.hsa_ext_sampler_create = [](hsa_agent_t, const hsa_ext_sampler_descriptor_t *, hsa_ext_sampler_t *) { return NoSamplers; };
  images.hsa_ext_sampler_destroy = [](hsa_agent_t, hsa_ext_sampler_t) { return NoSamplers; };
  images.hsa_ext_image_get_capability_with_layout = GEMSTONE_EXPORTED(hsa_ext_image_get_capability_with_layout);
  images.hsa_ext_image_data_get_info_with_layout = GEMSTONE_EXPORTED(hsa_ext_image_data_get_info_with_layout);
  images.hsa_ext_image_create_with_layout = GEMSTONE_EXPORTED(hsa_ext_image_create_with_layout);
  images.hsa_ext_sampler_create_v2 = [](hsa_agent_t, const hsa_ext_sampler_descriptor_v2_t *, hsa_ext_sampler_t *) { return NoSamplers; };
  std::memcpy(table, &images, std::min(size, sizeof(images)));
  return HSA_STATUS_SUCCESS;
}

extern "C" hsa_status_t hsa_system_major_extension_supported(uint16_t extension, uint16_t versionMajor, uint16_t *versionMinor,
                                                             bool *result) {
  if (const auto status = requireInitialised(state()); status != HSA_STATUS_SUCCESS) return status;
  if (!versionMinor || !result) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  *result = extension == HSA_EXTENSION_IMAGES && versionMajor == 1;
  *versionMinor = 0;
  return HSA_STATUS_SUCCESS;
}

extern "C" hsa_status_t hsa_system_extension_supported(uint16_t extension, uint16_t versionMajor, uint16_t versionMinor, bool *result) {
  uint16_t supportedMinor = 0;
  const auto status = hsa_system_major_extension_supported(extension, versionMajor, &supportedMinor, result);
  if (status == HSA_STATUS_SUCCESS) *result = *result && versionMinor <= supportedMinor;
  return status;
}

extern "C" hsa_status_t hsa_agent_major_extension_supported(uint16_t extension, hsa_agent_t agent, uint16_t versionMajor,
                                                            uint16_t *versionMinor, bool *result) {
  if (!validAgent(agent)) return HSA_STATUS_ERROR_INVALID_AGENT;
  const auto status = hsa_system_major_extension_supported(extension, versionMajor, versionMinor, result);
  if (status == HSA_STATUS_SUCCESS) *result = *result && validGpu(agent);
  return status;
}

extern "C" hsa_status_t hsa_agent_extension_supported(uint16_t extension, hsa_agent_t agent, uint16_t versionMajor, uint16_t versionMinor,
                                                      bool *result) {
  uint16_t supportedMinor = 0;
  const auto status = hsa_agent_major_extension_supported(extension, agent, versionMajor, &supportedMinor, result);
  if (status == HSA_STATUS_SUCCESS) *result = *result && versionMinor <= supportedMinor;
  return status;
}

extern "C" hsa_status_t hsa_init() {
  traceApiCall("hsa_init");
  auto &runtime = state();
  std::unique_lock<std::mutex> guard(runtime.lock);
  if (runtime.references == std::numeric_limits<uint32_t>::max()) return HSA_STATUS_ERROR_REFCOUNT_OVERFLOW;
  if (runtime.references++ != 0) return HSA_STATUS_SUCCESS;
  const auto reset = [&](hsa_status_t status) {
    runtime.monitor.reset();
    runtime.aql.reset();
    runtime.client.reset();
    runtime.references = 0;
    traceApiResult("hsa_init", status);
    return status;
  };
  if (!gemstone::environment::accepted(gemstone::hsa::invalidEnvironment())) return reset(HSA_STATUS_ERROR_NOT_INITIALIZED);
  runtime.client = Client::fromEnvironment();
  runtime.aql = AqlRuntime::fromEnvironment(std::make_unique<PublicSignals>(runtime));
  if (!runtime.client || !runtime.aql || !runtime.client->call(Ping{})) return reset(HSA_STATUS_ERROR_NOT_INITIALIZED);
  runtime.asyncStopping = false;
  runtime.traceMemoryEnabled = traceMemory();
  try {
    runtime.monitor = std::make_unique<DoorbellMonitor>();
    for (size_t index = 0; index < 4; ++index)
      runtime.asyncWorkers.emplace_back(runAsyncHandlers, std::ref(runtime));
  } catch (...) {
    stopAsyncWorkers(runtime, guard);
    return reset(HSA_STATUS_ERROR_OUT_OF_RESOURCES);
  }
  traceApiResult("hsa_init", HSA_STATUS_SUCCESS);
  return HSA_STATUS_SUCCESS;
}

namespace {
void releaseSignalSlabs(RuntimeState &runtime);
}

extern "C" hsa_status_t hsa_shut_down() {
  auto &runtime = state();
  void *heap = nullptr;
  void *hostcall = nullptr;
  bool lastReference = false;
  {
    std::scoped_lock const guard(runtime.deviceHeapMutex, runtime.hostcallMutex, runtime.lock);
    lastReference = runtime.references == 1;
    if (lastReference) {
      heap = std::exchange(runtime.deviceHeap, nullptr);
      hostcall = std::exchange(runtime.hostcall, nullptr);
    }
  }
  if (heap) freeAllocation(runtime, heap, true);
  if (hostcall) freeAllocation(runtime, hostcall, true);
  if (lastReference) releaseSignalSlabs(runtime);
  std::unique_lock<std::mutex> guard(runtime.lock);
  if (runtime.references == 0) return HSA_STATUS_ERROR_NOT_INITIALIZED;
  if (runtime.references > 1) {
    --runtime.references;
    return HSA_STATUS_SUCCESS;
  }
  if (!runtime.queues.empty() || !runtime.allocations.empty() || !runtime.signals.empty() || !runtime.readers.empty()
      || !runtime.executables.empty())
    return HSA_STATUS_ERROR_INVALID_RUNTIME_STATE;
  stopAsyncWorkers(runtime, guard);
  runtime.monitor.reset();
  runtime.aql.reset();
  runtime.client.reset();
  runtime.systemEventHandlers.clear();
  runtime.references = 0;
  return HSA_STATUS_SUCCESS;
}

extern "C" hsa_status_t hsa_iterate_agents(hsa_status_t (*callback)(hsa_agent_t, void *), void *data) {
  traceApiCall("hsa_iterate_agents");
  auto &runtime = state();
  {
    std::scoped_lock const guard(runtime.lock);
    if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
    if (!callback) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  }
  const auto cpu = callback(hsa_agent_t{CpuAgent}, data);
  traceApiResult("hsa_iterate_agents.cpu", cpu);
  if (cpu != HSA_STATUS_SUCCESS) return cpu;
  for (uint32_t ordinal = 0; ordinal < gpuCount(); ++ordinal) {
    const auto gpu = callback(hsa_agent_t{deviceHandle(GpuAgent, ordinal)}, data);
    traceApiResult("hsa_iterate_agents.gpu", gpu);
    if (gpu != HSA_STATUS_SUCCESS) return gpu;
  }
  return HSA_STATUS_SUCCESS;
}

extern "C" hsa_status_t hsa_agent_get_info(hsa_agent_t agent, hsa_agent_info_t attribute, void *value) {
  traceApiCall("hsa_agent_get_info", agent.handle, attribute);
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!validAgent(agent)) return HSA_STATUS_ERROR_INVALID_AGENT;
  if (!value) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  const bool gpu = validGpu(agent);
  const uint32_t ordinal = handleOrdinal(agent.handle);
  const auto device = gemstone::amd_device::preset();
  const gemstone::PciIdentity *pci = device && device->pci ? &*device->pci : nullptr;
  switch (static_cast<int>(attribute)) {
    // Software agents have no physical PCI identity, HDP registers, or device and VRAM clocks. ROCclr queries these
    // properties during discovery even when it does not use them.
    case HSA_AMD_AGENT_INFO_CHIP_ID: return copyStatus(value, gpu && pci ? uint32_t(pci->deviceId) : uint32_t(0));
    case HSA_AMD_AGENT_INFO_ASIC_REVISION: return copyStatus(value, uint32_t(0));
    case HSA_AMD_AGENT_INFO_DOMAIN: return copyStatus(value, gpu ? gemstone::devicePciAddress(ordinal).domain : uint32_t(0));
    case HSA_AMD_AGENT_INFO_MEMORY_WIDTH:
      return copyStatus(value, gpu ? static_cast<uint32_t>(gemstone::hsa::deviceModel().busWidthBits) : uint32_t(0));
    case HSA_AMD_AGENT_INFO_MEMORY_MAX_FREQUENCY: return copyStatus(value, gpu ? gemstone::hsa::deviceModel().memoryClockMHz : uint32_t(0));
    case HSA_AMD_AGENT_INFO_BDFID: return copyStatus(value, gpu ? gemstone::devicePciAddress(ordinal).bdfid() : uint32_t(0));
    case HSA_AMD_AGENT_INFO_UUID: {
      copyName(value, gpu ? gemstone::deviceHsaUuid(ordinal).c_str() : "CPU-XX");
      return HSA_STATUS_SUCCESS;
    }
    case HSA_AMD_AGENT_INFO_MEMORY_AVAIL: {
      const uint64_t total = deviceMemoryBytes();
      return copyStatus(value, uint64_t(gpu ? total - std::min<uint64_t>(runtime.ledger.used(ordinal), total) : 0));
    }
    case HSA_AMD_AGENT_INFO_MAX_CLOCK_FREQUENCY: return copyStatus(value, gpu ? gemstone::hsa::deviceModel().clockMHz : uint32_t(0));
    // A cooperative queue's dispatches keep every workgroup resident, with GWS resources where the ISA has them.
    case HSA_AMD_AGENT_INFO_COOPERATIVE_QUEUES: return copyStatus(value, gpu);
    case HSA_AMD_AGENT_INFO_HDP_FLUSH:
      return copyStatus(value, hsa_amd_hdp_flush_t{.HDP_MEM_FLUSH_CNTL = nullptr, .HDP_REG_FLUSH_CNTL = nullptr});
    case HSA_AMD_AGENT_INFO_PRODUCT_NAME: {
      if (!gpu) {
        copyName(value, "Gemstone CPU");
        return HSA_STATUS_SUCCESS;
      }
      const auto name = gemstone::amd_device::name();
      copyName(value, name.c_str());
      return HSA_STATUS_SUCCESS;
    }
    case HSA_AMD_AGENT_INFO_TIMESTAMP_FREQUENCY: return copyStatus(value, gemstone::hsa::TimestampHz);
    case HSA_AMD_AGENT_INFO_CACHELINE_SIZE: return copyStatus(value, uint32_t(64));
    case HSA_AMD_AGENT_INFO_DRIVER_NODE_ID: return copyStatus(value, gpu ? 1 + ordinal : 0);
    case HSA_AMD_AGENT_INFO_SCRATCH_LIMIT_MAX: return copyStatus(value, uint64_t(0));
    case HSA_AMD_AGENT_INFO_MEMORY_PROPERTIES: std::memset(value, 0, 8); return HSA_STATUS_SUCCESS;
    case HSA_AMD_AGENT_INFO_COMPUTE_UNIT_COUNT:
    case HSA_AMD_AGENT_INFO_COOPERATIVE_COMPUTE_UNIT_COUNT:
      return copyStatus(value, gpu ? gemstone::hsa::deviceModel().computeUnits : uint32_t{0});
    case HSA_AMD_AGENT_INFO_NUM_SIMDS_PER_CU:
      return copyStatus(value, gpu ? gemstone::hsa::deviceModel().simdsPerComputeUnit : uint32_t{0});
    case HSA_AMD_AGENT_INFO_MAX_WAVES_PER_CU:
      return copyStatus(value, gpu ? gemstone::hsa::deviceModel().wavesPerComputeUnit() : uint32_t{0});
    case HSA_AMD_AGENT_INFO_NUM_SDMA_ENG: return copyStatus(value, uint32_t(gpu ? 1 : 0));
    case HSA_AMD_AGENT_INFO_NUM_SDMA_XGMI_ENG: return copyStatus(value, uint32_t(0));
    case HSA_AMD_AGENT_INFO_MAX_ADDRESS_WATCH_POINTS: return copyStatus(value, uint32_t(gpu ? 1 : 0));
    case HSA_AMD_AGENT_INFO_NUM_SHADER_ENGINES: return copyStatus(value, uint32_t(gpu ? 1 : 0));
    case HSA_AMD_AGENT_INFO_NUM_SHADER_ARRAYS_PER_SE: return copyStatus(value, uint32_t(gpu ? 1 : 0));
    case HSA_AMD_AGENT_INFO_SVM_DIRECT_HOST_ACCESS: return copyStatus(value, false);
    case HSA_AMD_AGENT_INFO_UCODE_VERSION: return copyStatus(value, uint32_t(0));
    case HSA_AMD_AGENT_INFO_SDMA_UCODE_VERSION: return copyStatus(value, uint32_t(0));
    case HSA_AMD_AGENT_INFO_IOMMU_SUPPORT: return copyStatus(value, HSA_IOMMU_SUPPORT_NONE);
    case HSA_AGENT_INFO_NAME: {
      const std::string name = gpu ? gemstone::hsa::targetArch() : std::string("host");
      copyName(value, name.c_str());
      traceApiText("hsa_agent_get_info.name", name);
      return HSA_STATUS_SUCCESS;
    }
    case HSA_AGENT_INFO_VENDOR_NAME: copyName(value, "Gemstone"); return HSA_STATUS_SUCCESS;
    case HSA_AGENT_INFO_FEATURE: return copyStatus(value, gpu ? HSA_AGENT_FEATURE_KERNEL_DISPATCH : hsa_agent_feature_t(0));
    case HSA_AGENT_INFO_MACHINE_MODEL: return copyStatus(value, HSA_MACHINE_MODEL_LARGE);
    // Device pointers must be registered; arbitrary host pointers are not
    // executable memory, so advertising the full profile would bypass registration.
    case HSA_AGENT_INFO_PROFILE: return copyStatus(value, HSA_PROFILE_BASE);
    case HSA_AGENT_INFO_DEFAULT_FLOAT_ROUNDING_MODE: return copyStatus(value, HSA_DEFAULT_FLOAT_ROUNDING_MODE_NEAR);
    case HSA_AGENT_INFO_WAVEFRONT_SIZE: return copyStatus(value, uint32_t(gpu ? gemstone::hsa::waveSize() : 1));
    case HSA_AGENT_INFO_WORKGROUP_MAX_DIM: return copyStatus(value, std::array<uint16_t, 3>{1024, 1024, 1024});
    case HSA_AGENT_INFO_WORKGROUP_MAX_SIZE: return copyStatus(value, uint32_t(gpu ? 1024 : 1));
    case HSA_AGENT_INFO_GRID_MAX_DIM: return copyStatus(value, hsa_dim3_t{.x = UINT32_MAX, .y = UINT32_MAX, .z = UINT32_MAX});
    case HSA_AGENT_INFO_GRID_MAX_SIZE: return copyStatus(value, uint32_t(UINT32_MAX));
    case HSA_AGENT_INFO_FBARRIER_MAX_SIZE: return copyStatus(value, uint32_t(gpu ? 32 : 0));
    case HSA_AGENT_INFO_QUEUES_MAX: return copyStatus(value, uint32_t(gpu ? 128 : 0));
    case HSA_AGENT_INFO_QUEUE_MIN_SIZE: return copyStatus(value, uint32_t(1));
    case HSA_AGENT_INFO_QUEUE_MAX_SIZE: return copyStatus(value, (gpu ? QueueMaximum : 0));
    case HSA_AGENT_INFO_QUEUE_TYPE: return copyStatus(value, hsa_queue_type32_t(HSA_QUEUE_TYPE_MULTI));
    case HSA_AGENT_INFO_FAST_F16_OPERATION: return copyStatus(value, gpu);
    case HSA_AGENT_INFO_NODE: return copyStatus(value, gpu ? 1 + ordinal : 0);
    case HSA_AGENT_INFO_DEVICE: return copyStatus(value, gpu ? HSA_DEVICE_TYPE_GPU : HSA_DEVICE_TYPE_CPU);
    case HSA_AGENT_INFO_CACHE_SIZE:
      return copyStatus(value, std::array<uint32_t, 4>{gpu ? 16U * 1024U : 32U * 1024U,
                                                       gpu ? static_cast<uint32_t>(gemstone::hsa::deviceModel().l2Bytes) : 0U, 0, 0});
    case HSA_AGENT_INFO_ISA: return copyStatus(value, hsa_isa_t{(gpu ? GpuIsa : 0)});
    case HSA_AGENT_INFO_EXTENSIONS:
      if (gpu) return extensionMask(value);
      std::memset(value, 0, 128);
      return HSA_STATUS_SUCCESS;
    case HSA_AGENT_INFO_VERSION_MAJOR: return copyStatus(value, uint16_t(1));
    case HSA_AGENT_INFO_VERSION_MINOR: return copyStatus(value, uint16_t(0));
    case HSA_EXT_AGENT_INFO_IMAGE_1D_MAX_ELEMENTS:
    case HSA_EXT_AGENT_INFO_IMAGE_1DA_MAX_ELEMENTS: return gpu ? copyStatus(value, uint32_t(16384)) : HSA_STATUS_ERROR_INVALID_ARGUMENT;
    case HSA_EXT_AGENT_INFO_IMAGE_1DB_MAX_ELEMENTS:
      return gpu ? copyStatus(value, uint32_t(UINT32_MAX)) : HSA_STATUS_ERROR_INVALID_ARGUMENT;
    case HSA_EXT_AGENT_INFO_IMAGE_2D_MAX_ELEMENTS:
    case HSA_EXT_AGENT_INFO_IMAGE_2DA_MAX_ELEMENTS:
    case HSA_EXT_AGENT_INFO_IMAGE_2DDEPTH_MAX_ELEMENTS:
    case HSA_EXT_AGENT_INFO_IMAGE_2DADEPTH_MAX_ELEMENTS:
      return gpu ? copyStatus(value, std::array<uint32_t, 2>{16384, 16384}) : HSA_STATUS_ERROR_INVALID_ARGUMENT;
    case HSA_EXT_AGENT_INFO_IMAGE_3D_MAX_ELEMENTS:
      return gpu ? copyStatus(value, std::array<uint32_t, 3>{16384, 16384, 8192}) : HSA_STATUS_ERROR_INVALID_ARGUMENT;
    case HSA_EXT_AGENT_INFO_IMAGE_ARRAY_MAX_LAYERS: return gpu ? copyStatus(value, uint32_t(8192)) : HSA_STATUS_ERROR_INVALID_ARGUMENT;
    case HSA_EXT_AGENT_INFO_MAX_IMAGE_RD_HANDLES: return gpu ? copyStatus(value, uint32_t(128)) : HSA_STATUS_ERROR_INVALID_ARGUMENT;
    case HSA_EXT_AGENT_INFO_MAX_IMAGE_RORW_HANDLES: return gpu ? copyStatus(value, uint32_t(64)) : HSA_STATUS_ERROR_INVALID_ARGUMENT;
    case HSA_EXT_AGENT_INFO_MAX_SAMPLER_HANDLERS: return gpu ? copyStatus(value, uint32_t(16)) : HSA_STATUS_ERROR_INVALID_ARGUMENT;
    default: return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  }
}

extern "C" hsa_status_t hsa_isa_from_name(const char *name, hsa_isa_t *isa) {
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!name || !isa) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  if (!isRequestedIsa(name)) return HSA_STATUS_ERROR_INVALID_ISA_NAME;
  *isa = hsa_isa_t{GpuIsa};
  return HSA_STATUS_SUCCESS;
}

extern "C" hsa_status_t hsa_agent_iterate_isas(hsa_agent_t agent, hsa_status_t (*callback)(hsa_isa_t, void *), void *data) {
  traceApiCall("hsa_agent_iterate_isas", agent.handle);
  auto &runtime = state();
  {
    std::scoped_lock const guard(runtime.lock);
    if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
    if (!validAgent(agent)) return HSA_STATUS_ERROR_INVALID_AGENT;
    if (!callback) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  }
  const auto status = validGpu(agent) ? callback(hsa_isa_t{GpuIsa}, data) : HSA_STATUS_SUCCESS;
  traceApiResult("hsa_agent_iterate_isas", status);
  return status;
}

extern "C" hsa_status_t hsa_isa_get_info_alt(hsa_isa_t isa, hsa_isa_info_t attribute, void *value) {
  traceApiCall("hsa_isa_get_info_alt", isa.handle, attribute);
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!validIsa(isa)) return HSA_STATUS_ERROR_INVALID_ISA;
  if (!value) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  // LLVM's AMDGPU offload plugin consumes the HSA ISA name as an LLVM target
  // triple, rather than the older human-readable AMD:AMDGPU spelling.
  const std::string name =
      std::string("amdgcn-amd-amdhsa--")
      + gemstone::amd_device::targetId(gemstone::hsa::targetArch(), gemstone::environment::enabled(gemstone::environment::SystemPagingOn));
  switch (attribute) {
    case HSA_ISA_INFO_NAME_LENGTH: return copyStatus(value, static_cast<uint32_t>(name.size() + 1));
    case HSA_ISA_INFO_NAME:
      std::memcpy(value, name.c_str(), name.size() + 1);
      traceApiText("hsa_isa_get_info_alt.name", name);
      return HSA_STATUS_SUCCESS;
    case HSA_ISA_INFO_CALL_CONVENTION_COUNT: return copyStatus(value, uint32_t(1));
    case HSA_ISA_INFO_CALL_CONVENTION_INFO_WAVEFRONT_SIZE: return copyStatus(value, uint32_t(64));
    case HSA_ISA_INFO_CALL_CONVENTION_INFO_WAVEFRONTS_PER_COMPUTE_UNIT: return copyStatus(value, uint32_t(10));
    case HSA_ISA_INFO_MACHINE_MODELS: return copyStatus(value, std::array<bool, 2>{false, true});
    case HSA_ISA_INFO_PROFILES: return copyStatus(value, std::array<bool, 2>{true, true});
    case HSA_ISA_INFO_DEFAULT_FLOAT_ROUNDING_MODES:
    case HSA_ISA_INFO_BASE_PROFILE_DEFAULT_FLOAT_ROUNDING_MODES: return copyStatus(value, std::array<bool, 3>{false, false, true});
    case HSA_ISA_INFO_FAST_F16_OPERATION: return copyStatus(value, true);
    case HSA_ISA_INFO_WORKGROUP_MAX_DIM: return copyStatus(value, std::array<uint16_t, 3>{1024, 1024, 1024});
    case HSA_ISA_INFO_WORKGROUP_MAX_SIZE: return copyStatus(value, uint32_t(1024));
    case HSA_ISA_INFO_GRID_MAX_DIM: return copyStatus(value, hsa_dim3_t{.x = UINT32_MAX, .y = UINT32_MAX, .z = UINT32_MAX});
    case HSA_ISA_INFO_GRID_MAX_SIZE: return copyStatus(value, uint64_t(UINT64_MAX));
    case HSA_ISA_INFO_FBARRIER_MAX_SIZE: return copyStatus(value, uint32_t(32));
    default: return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  }
}

extern "C" hsa_status_t hsa_isa_get_info(hsa_isa_t isa, hsa_isa_info_t attribute, uint32_t index, void *value) {
  if ((attribute == HSA_ISA_INFO_CALL_CONVENTION_INFO_WAVEFRONT_SIZE
       || attribute == HSA_ISA_INFO_CALL_CONVENTION_INFO_WAVEFRONTS_PER_COMPUTE_UNIT)
      && index != 0)
    return HSA_STATUS_ERROR_INVALID_INDEX;
  return hsa_isa_get_info_alt(isa, attribute, value);
}

extern "C" hsa_status_t hsa_isa_compatible(hsa_isa_t codeObjectIsa, hsa_isa_t agentIsa, bool *result) {
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!validIsa(codeObjectIsa) || !validIsa(agentIsa)) return HSA_STATUS_ERROR_INVALID_ISA;
  if (!result) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  *result = codeObjectIsa.handle == agentIsa.handle;
  return HSA_STATUS_SUCCESS;
}

extern "C" hsa_status_t hsa_agent_iterate_regions(hsa_agent_t agent, hsa_status_t (*callback)(hsa_region_t, void *), void *data) {
  traceApiCall("hsa_agent_iterate_regions", agent.handle);
  auto &runtime = state();
  {
    std::scoped_lock const guard(runtime.lock);
    if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
    if (!validAgent(agent)) return HSA_STATUS_ERROR_INVALID_AGENT;
    if (!callback) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  }
  auto status = callback(hsa_region_t{CpuRegion}, data);
  if (status == HSA_STATUS_SUCCESS && validGpu(agent))
    status = callback(hsa_region_t{deviceHandle(GpuRegion, handleOrdinal(agent.handle))}, data);
  traceApiResult("hsa_agent_iterate_regions", status);
  return status;
}

extern "C" hsa_status_t hsa_region_get_info(hsa_region_t region, hsa_region_info_t attribute, void *value) {
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!validRegion(region)) return HSA_STATUS_ERROR_INVALID_REGION;
  if (!value) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  const uint32_t flags = region.handle == CpuRegion ? HSA_REGION_GLOBAL_FLAG_KERNARG | HSA_REGION_GLOBAL_FLAG_FINE_GRAINED
                                                    : HSA_REGION_GLOBAL_FLAG_COARSE_GRAINED;
  switch (attribute) {
    case HSA_REGION_INFO_SEGMENT: return copyStatus(value, HSA_REGION_SEGMENT_GLOBAL);
    case HSA_REGION_INFO_GLOBAL_FLAGS: return copyStatus(value, flags);
    case HSA_REGION_INFO_SIZE: return copyStatus(value, size_t(deviceMemoryBytes()));
    case HSA_REGION_INFO_ALLOC_MAX_SIZE: return copyStatus(value, size_t(deviceMemoryBytes()));
    case HSA_REGION_INFO_RUNTIME_ALLOC_ALLOWED: return copyStatus(value, true);
    case HSA_REGION_INFO_RUNTIME_ALLOC_GRANULE: return copyStatus(value, size_t(AllocationGranule));
    case HSA_REGION_INFO_RUNTIME_ALLOC_ALIGNMENT: return copyStatus(value, size_t(AllocationGranule));
    default: return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  }
}

extern "C" hsa_status_t hsa_memory_allocate(hsa_region_t region, size_t size, void **ptr) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!validRegion(region)) return HSA_STATUS_ERROR_INVALID_REGION;
  return allocate(runtime, region.handle == CpuRegion ? CpuPool : GpuPool, size, ptr, true, handleOrdinal(region.handle));
}

extern "C" hsa_status_t hsa_memory_free(void *ptr) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!ptr) return HSA_STATUS_SUCCESS;
  return freeAllocation(runtime, ptr, true);
}

namespace {

/** One side of a pitched copy: its first byte and the distances between its rows and between its slices. */
template <typename Byte> struct Pitched {
  Byte *base;
  size_t rowPitch, slicePitch;
};

bool untracked(RuntimeState &runtime, const gemstone::MemoryRange &input, const gemstone::MemoryRange &output) {
  const auto tracked = [&](const gemstone::MemoryRange &range) {
    return findAllocation(runtime, reinterpret_cast<void *>(range.base)) || runtime.registrations.find(range.base, range.size);
  };
  return !tracked(input) && !tracked(output);
}

size_t leadIn(const RuntimeState &runtime, const gemstone::MemoryRange &range) {
  size_t lead = range.size;
  if (const auto owner = findAllocation(runtime, reinterpret_cast<void *>(range.base)); owner && owner->pool == GpuPool) return lead;
  for (const auto &[_, allocation] : runtime.allocations) {
    const auto base = reinterpret_cast<uintptr_t>(allocation->base);
    if (allocation->pool == GpuPool && range.base < base) lead = std::min(lead, static_cast<size_t>(base - range.base));
  }
  return lead;
}

/** Copies `slices` slices of `rows` rows of `row` bytes between pitched layouts, each in order. A device side moves only its
 * rows, once in each direction. */
hsa_status_t copyPitched(RuntimeState &runtime, Pitched<unsigned char> to, Pitched<const unsigned char> from, size_t row, size_t rows,
                         size_t slices) {
  if (row == 0 || rows == 0 || slices == 0) return HSA_STATUS_SUCCESS;
  if (!to.base || !from.base) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  const auto span = [&](const auto &side) { return ((slices - 1) * side.slicePitch) + ((rows - 1) * side.rowPitch) + row; };
  const gemstone::MemoryRange input{.base = reinterpret_cast<uintptr_t>(from.base), .size = span(from)};
  const gemstone::MemoryRange output{.base = reinterpret_cast<uintptr_t>(to.base), .size = span(to)};
  if (!input.valid() || !output.valid()) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  AllocationRef source;
  AllocationRef destination;
  {
    std::scoped_lock const guard(runtime.lock);
    if (untracked(runtime, input, output)) return HSA_STATUS_ERROR_INVALID_ALLOCATION;
    const auto deviceSide = [&](const gemstone::MemoryRange &range, AllocationRef &side) {
      for (const auto &[_, allocation] : runtime.allocations) {
        const gemstone::MemoryRange backing{.base = reinterpret_cast<uintptr_t>(allocation->base), .size = allocation->size};
        if (allocation->pool != GpuPool || range.base < backing.base || range.base >= backing.end()) continue;
        if (range.end() > backing.end()) return false;
        side = allocation;
      }
      return true;
    };
    if (!deviceSide(input, source) || !deviceSide(output, destination)) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  }
  const auto rectangleOf = [&](const AllocationRef &allocation, const unsigned char *base, size_t rowPitch, size_t slicePitch) {
    return Rectangle{.offset = reinterpret_cast<uintptr_t>(base) - reinterpret_cast<uintptr_t>(allocation->base),
                     .rowBytes = row,
                     .rowCount = rows,
                     .sliceCount = slices,
                     .rowPitch = rowPitch,
                     .slicePitch = slicePitch};
  };
  // source rows are current before destination rows are written; the bytes between rows never travel
  if (source) {
    const auto rectangle = rectangleOf(source, from.base, from.rowPitch, from.slicePitch);
    if (const auto status = downloadRows(runtime, source, rectangle, static_cast<uint8_t *>(source->base) + rectangle.offset, from.rowPitch,
                                         from.slicePitch);
        status != HSA_STATUS_SUCCESS)
      return status;
  }
  const auto staging = destination ? std::unique_lock(destination->transferLock) : std::unique_lock<std::recursive_mutex>();
  for (size_t z = 0; z < slices; ++z)
    for (size_t y = 0; y < rows; ++y)
      std::memmove(to.base + (z * to.slicePitch) + (y * to.rowPitch), from.base + (z * from.slicePitch) + (y * from.rowPitch), row);
  if (destination) {
    const auto rectangle = rectangleOf(destination, to.base, to.rowPitch, to.slicePitch);
    if (const auto status = uploadRows(runtime, destination, rectangle, to.base, to.rowPitch, to.slicePitch); status != HSA_STATUS_SUCCESS)
      return status;
  }
  return HSA_STATUS_SUCCESS;
}

} // namespace

extern "C" hsa_status_t hsa_memory_copy(void *dst, const void *src, size_t size) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if ((!dst || !src) && size != 0) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  const gemstone::MemoryRange input{.base = reinterpret_cast<uintptr_t>(src), .size = size};
  const gemstone::MemoryRange output{.base = reinterpret_cast<uintptr_t>(dst), .size = size};
  if (size != 0 && input.valid() && output.valid()) {
    bool host = false;
    size_t head = 0;
    {
      std::scoped_lock const guard(runtime.lock);
      head = std::min(leadIn(runtime, input), leadIn(runtime, output));
      host = head >= size && untracked(runtime, input, output);
    }
    if (head < size) {
      if (const auto status = hsa_memory_copy(dst, src, head); status != HSA_STATUS_SUCCESS) return status;
      return hsa_memory_copy(static_cast<uint8_t *>(dst) + head, static_cast<const uint8_t *>(src) + head, size - head);
    }
    if (host) {
      std::memmove(dst, src, size);
      return HSA_STATUS_SUCCESS;
    }
  }
  return copyPitched(runtime, {.base = static_cast<unsigned char *>(dst), .rowPitch = size, .slicePitch = size},
                     {.base = static_cast<const unsigned char *>(src), .rowPitch = size, .slicePitch = size}, size, 1, 1);
}

namespace {
hsa_status_t registerHostSegment(void *ptr, size_t size) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!ptr || size == 0) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  {
    std::scoped_lock const guard(runtime.lock);
    if (findAllocation(runtime, ptr, size) != nullptr) return HSA_STATUS_ERROR_INVALID_ALLOCATION;
  }
  return registerRemoteAllocation(runtime, ptr, size, ptr, CpuPool, false, true, 0, 0, [] {});
}

hsa_status_t registerHostView(RuntimeState &runtime, void *ptr, size_t size, bool allowOverlap) {
  const gemstone::MemoryRange range{.base = reinterpret_cast<uintptr_t>(ptr), .size = size};
  if (!range.valid()) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  std::scoped_lock const transaction(runtime.registrationLock);
  std::vector<gemstone::MemoryRange> covered;
  {
    std::scoped_lock const guard(runtime.lock);
    if (!allowOverlap && runtime.registrations.overlaps(range)) return HSA_STATUS_ERROR_INVALID_ALLOCATION;
    covered = runtime.allocations | values() | map([](const AllocationRef &allocation) {
                return gemstone::MemoryRange{.base = reinterpret_cast<uintptr_t>(allocation->base), .size = allocation->size};
              })
              | to_vector();
  }
  std::vector<void *> created;
  for (const auto missing : gemstone::missingMemoryRanges(range, covered)) {
    auto *base = reinterpret_cast<void *>(missing.base);
    const auto status = registerHostSegment(base, missing.size);
    if (status != HSA_STATUS_SUCCESS) {
      for (auto *rollback : created)
        (void)freeAllocation(runtime, rollback, false);
      return status;
    }
    created.push_back(base);
  }
  {
    std::scoped_lock const guard(runtime.lock);
    runtime.registrations.add(range, gemstone::MemoryOwnership::Borrowed, 0, true);
  }
  return HSA_STATUS_SUCCESS;
}

hsa_status_t releaseHostView(RuntimeState &runtime, void *ptr, size_t size) {
  std::scoped_lock const transaction(runtime.registrationLock);
  std::vector<void *> unused;
  {
    std::scoped_lock const guard(runtime.lock);
    const auto *const view = runtime.registrations.exact(reinterpret_cast<uintptr_t>(ptr), size);
    if (!view || (size && view->range.size != size)) return HSA_STATUS_ERROR_INVALID_ALLOCATION;
    runtime.registrations.remove(reinterpret_cast<uintptr_t>(ptr), gemstone::MemoryOwnership::Borrowed, size);
    for (const auto &[start, allocation] : runtime.allocations)
      if (!allocation->owned
          && !runtime.registrations.overlaps({.base = reinterpret_cast<uintptr_t>(allocation->base), .size = allocation->size}))
        unused.push_back(start);
  }
  for (auto *base : unused) {
    const auto status = freeAllocation(runtime, base, false);
    if (status != HSA_STATUS_SUCCESS) return status;
  }
  return HSA_STATUS_SUCCESS;
}
} // namespace

extern "C" hsa_status_t hsa_memory_register(void *ptr, size_t size) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  return registerHostView(runtime, ptr, size, false);
}
extern "C" hsa_status_t hsa_memory_deregister(void *ptr, size_t size) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  return releaseHostView(runtime, ptr, size);
}

extern "C" hsa_status_t hsa_memory_assign_agent(void *ptr, hsa_agent_t agent, hsa_access_permission_t access) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!validAgent(agent) || !ptr || access > HSA_ACCESS_PERMISSION_RW) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  std::scoped_lock const guard(runtime.lock);
  return findAllocation(runtime, ptr) ? HSA_STATUS_SUCCESS : HSA_STATUS_ERROR_INVALID_ALLOCATION;
}

namespace {

void *acquireSignalSlot(RuntimeState &runtime) {
  {
    std::scoped_lock const guard(runtime.signalSlotLock);
    if (!runtime.freeSignalSlots.empty()) {
      auto *slot = runtime.freeSignalSlots.back();
      runtime.freeSignalSlots.pop_back();
      ++runtime.signalSlotsInUse;
      return slot;
    }
  }
  auto *slab = gemstone::platform::alignedAllocate(SignalSlabBytes, SignalSlabBytes);
  if (!slab) return nullptr;
  std::memset(slab, 0, SignalSlabBytes);
  if (registerHostView(runtime, slab, SignalSlabBytes, false) != HSA_STATUS_SUCCESS) {
    gemstone::platform::alignedFree(slab);
    return nullptr;
  }
  std::scoped_lock const guard(runtime.signalSlotLock);
  runtime.signalSlabs.push_back(slab);
  for (size_t offset = SignalSlotBytes; offset < SignalSlabBytes; offset += SignalSlotBytes)
    runtime.freeSignalSlots.push_back(static_cast<uint8_t *>(slab) + offset);
  ++runtime.signalSlotsInUse;
  return slab;
}

void releaseSignalSlot(RuntimeState &runtime, Signal *signal) {
  signal->~Signal();
  std::memset(static_cast<void *>(signal), 0, SignalSlotBytes);
  std::scoped_lock const guard(runtime.signalSlotLock);
  runtime.freeSignalSlots.push_back(signal);
  --runtime.signalSlotsInUse;
}

void releaseSignalSlabs(RuntimeState &runtime) {
  std::vector<void *> slabs;
  {
    std::scoped_lock const guard(runtime.signalSlotLock);
    if (runtime.signalSlotsInUse != 0) return;
    slabs = std::exchange(runtime.signalSlabs, {});
    runtime.freeSignalSlots.clear();
  }
  for (auto *slab : slabs) {
    (void)releaseHostView(runtime, slab, SignalSlabBytes);
    gemstone::platform::alignedFree(slab);
  }
}

} // namespace

extern "C" hsa_status_t hsa_signal_create(hsa_signal_value_t initialValue, uint32_t numConsumers, const hsa_agent_t *consumers,
                                          hsa_signal_t *signal) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!signal || (numConsumers != 0 && !consumers)) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  for (uint32_t index = 0; index < numConsumers; ++index)
    if (!validAgent(consumers[index])) return HSA_STATUS_ERROR_INVALID_AGENT;
  auto *slot = acquireSignalSlot(runtime);
  if (!slot) return HSA_STATUS_ERROR_OUT_OF_RESOURCES;
  auto *raw = new (slot) Signal;
  raw->kind = SignalKindUser;
  raw->value = initialValue;
  std::shared_ptr<Signal> const value(raw, [&runtime](Signal *released) { releaseSignalSlot(runtime, released); });
  try {
    std::scoped_lock const guard(runtime.lock);
    const auto handle = reinterpret_cast<uint64_t>(raw);
    runtime.signals.emplace(handle, value);
    signal->handle = handle;
    return HSA_STATUS_SUCCESS;
  } catch (...) {
    return HSA_STATUS_ERROR_OUT_OF_RESOURCES;
  }
}

extern "C" hsa_status_t hsa_amd_signal_create(hsa_signal_value_t initialValue, uint32_t numConsumers, const hsa_agent_t *consumers,
                                              uint64_t, hsa_signal_t *signal) {
  return hsa_signal_create(initialValue, numConsumers, consumers, signal);
}

extern "C" hsa_status_t hsa_signal_destroy(hsa_signal_t signal) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  std::scoped_lock const guard(runtime.lock);
  const auto found = runtime.signals.find(signal.handle);
  if (found == runtime.signals.end() || found->second->doorbell) return HSA_STATUS_ERROR_INVALID_SIGNAL;
  const auto value = found->second;
  value->live.store(false, std::memory_order_release);
  runtime.signals.erase(found);
  runtime.asyncHandlers ^= filter([&](const auto &entry) { return entry->signal != value; });
  runtime.asyncChanged.notify_all();
  return HSA_STATUS_SUCCESS;
}

extern "C" hsa_signal_value_t hsa_signal_load_scacquire(hsa_signal_t signal) {
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  const auto value = findSignal(runtime, signal);
  return value ? __atomic_load_n(&value->value, __ATOMIC_ACQUIRE) : 0;
}

extern "C" hsa_status_t hsa_amd_signal_value_pointer(hsa_signal_t signal, volatile hsa_signal_value_t **valuePtr) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!valuePtr) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  std::scoped_lock const guard(runtime.lock);
  const auto value = findSignal(runtime, signal);
  if (!value) return HSA_STATUS_ERROR_INVALID_SIGNAL;
  *valuePtr = &value->value;
  return HSA_STATUS_SUCCESS;
}

extern "C" hsa_signal_value_t hsa_signal_load_relaxed(hsa_signal_t signal) { return hsa_signal_load_scacquire(signal); }
extern "C" hsa_signal_value_t hsa_signal_load_acquire(hsa_signal_t signal) { return hsa_signal_load_scacquire(signal); }

namespace {

enum class SignalUpdate { Add, And, Or, Xor };

void publishSignal(RuntimeState &runtime, const Signal &signal, hsa_signal_value_t value) {
  if (signal.doorbell) __atomic_store_n(signal.doorbell, static_cast<uint64_t>(value), __ATOMIC_RELEASE);
  runtime.asyncChanged.notify_all();
}

hsa_signal_value_t updateSignal(hsa_signal_t signal, hsa_signal_value_t value, SignalUpdate operation) {
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  const auto target = findSignal(runtime, signal);
  if (!target) return 0;
  hsa_signal_value_t previous = 0;
  switch (operation) {
    case SignalUpdate::Add: previous = __atomic_fetch_add(&target->value, value, __ATOMIC_SEQ_CST); break;
    case SignalUpdate::And: previous = __atomic_fetch_and(&target->value, value, __ATOMIC_SEQ_CST); break;
    case SignalUpdate::Or: previous = __atomic_fetch_or(&target->value, value, __ATOMIC_SEQ_CST); break;
    case SignalUpdate::Xor: previous = __atomic_fetch_xor(&target->value, value, __ATOMIC_SEQ_CST); break;
  }
  const auto current = __atomic_load_n(&target->value, __ATOMIC_RELAXED);
  publishSignal(runtime, *target, current);
  return previous;
}

hsa_signal_value_t compareExchangeSignal(hsa_signal_t signal, hsa_signal_value_t expected, hsa_signal_value_t value) {
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  const auto target = findSignal(runtime, signal);
  if (!target) return 0;
  auto observed = expected;
  __atomic_compare_exchange_n(&target->value, &observed, value, false, __ATOMIC_SEQ_CST, __ATOMIC_SEQ_CST);
  const auto current = __atomic_load_n(&target->value, __ATOMIC_RELAXED);
  publishSignal(runtime, *target, current);
  return observed;
}

hsa_signal_value_t exchangeSignal(hsa_signal_t signal, hsa_signal_value_t value) {
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  const auto target = findSignal(runtime, signal);
  if (!target) return 0;
  const auto previous = __atomic_exchange_n(&target->value, value, __ATOMIC_SEQ_CST);
  publishSignal(runtime, *target, value);
  return previous;
}

} // namespace

#define GEMSTONE_SIGNAL_UPDATE_VARIANTS(operation, kind)                                                                                   \
  extern "C" void hsa_signal_##operation##_relaxed(hsa_signal_t signal, hsa_signal_value_t value) {                                        \
    (void)updateSignal(signal, value, SignalUpdate::kind);                                                                                 \
  }                                                                                                                                        \
  extern "C" void hsa_signal_##operation##_acquire(hsa_signal_t signal, hsa_signal_value_t value) {                                        \
    (void)updateSignal(signal, value, SignalUpdate::kind);                                                                                 \
  }                                                                                                                                        \
  extern "C" void hsa_signal_##operation##_release(hsa_signal_t signal, hsa_signal_value_t value) {                                        \
    (void)updateSignal(signal, value, SignalUpdate::kind);                                                                                 \
  }                                                                                                                                        \
  extern "C" void hsa_signal_##operation##_acq_rel(hsa_signal_t signal, hsa_signal_value_t value) {                                        \
    (void)updateSignal(signal, value, SignalUpdate::kind);                                                                                 \
  }                                                                                                                                        \
  extern "C" void hsa_signal_##operation##_scacquire(hsa_signal_t signal, hsa_signal_value_t value) {                                      \
    (void)updateSignal(signal, value, SignalUpdate::kind);                                                                                 \
  }                                                                                                                                        \
  extern "C" void hsa_signal_##operation##_screlease(hsa_signal_t signal, hsa_signal_value_t value) {                                      \
    (void)updateSignal(signal, value, SignalUpdate::kind);                                                                                 \
  }                                                                                                                                        \
  extern "C" void hsa_signal_##operation##_scacq_screl(hsa_signal_t signal, hsa_signal_value_t value) {                                    \
    (void)updateSignal(signal, value, SignalUpdate::kind);                                                                                 \
  }

GEMSTONE_SIGNAL_UPDATE_VARIANTS(add, Add)
GEMSTONE_SIGNAL_UPDATE_VARIANTS(and, And)
GEMSTONE_SIGNAL_UPDATE_VARIANTS(or, Or)
GEMSTONE_SIGNAL_UPDATE_VARIANTS(xor, Xor)

#undef GEMSTONE_SIGNAL_UPDATE_VARIANTS

#define GEMSTONE_SIGNAL_CAS(name)                                                                                                          \
  extern "C" hsa_signal_value_t hsa_signal_cas_##name(hsa_signal_t signal, hsa_signal_value_t expected, hsa_signal_value_t value) {        \
    return compareExchangeSignal(signal, expected, value);                                                                                 \
  }

GEMSTONE_SIGNAL_CAS(relaxed)
GEMSTONE_SIGNAL_CAS(acquire)
GEMSTONE_SIGNAL_CAS(release)
GEMSTONE_SIGNAL_CAS(acq_rel)
GEMSTONE_SIGNAL_CAS(scacquire)
GEMSTONE_SIGNAL_CAS(screlease)
GEMSTONE_SIGNAL_CAS(scacq_screl)

#undef GEMSTONE_SIGNAL_CAS

#define GEMSTONE_SIGNAL_EXCHANGE(name)                                                                                                     \
  extern "C" hsa_signal_value_t hsa_signal_exchange_##name(hsa_signal_t signal, hsa_signal_value_t value) {                                \
    return exchangeSignal(signal, value);                                                                                                  \
  }

GEMSTONE_SIGNAL_EXCHANGE(relaxed)
GEMSTONE_SIGNAL_EXCHANGE(acquire)
GEMSTONE_SIGNAL_EXCHANGE(release)
GEMSTONE_SIGNAL_EXCHANGE(acq_rel)
GEMSTONE_SIGNAL_EXCHANGE(scacquire)
GEMSTONE_SIGNAL_EXCHANGE(screlease)
GEMSTONE_SIGNAL_EXCHANGE(scacq_screl)

#undef GEMSTONE_SIGNAL_EXCHANGE

extern "C" void hsa_signal_store_relaxed(hsa_signal_t signal, hsa_signal_value_t value) {
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  const auto target = findSignal(runtime, signal);
  if (!target) return;
  __atomic_store_n(&target->value, value, __ATOMIC_RELAXED);
  publishSignal(runtime, *target, value);
}

extern "C" void hsa_signal_store_screlease(hsa_signal_t signal, hsa_signal_value_t value) {
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  const auto target = findSignal(runtime, signal);
  if (tracePackets())
    std::fprintf(stderr, "Gemstone HSA signal store handle=%llu value=%lld found=%d doorbell=%p\n",
                 static_cast<unsigned long long>(signal.handle), static_cast<long long>(static_cast<int64_t>(value)), target ? 1 : 0,
                 target ? static_cast<void *>(target->doorbell) : nullptr);
  if (!target) return;
  __atomic_store_n(&target->value, value, __ATOMIC_RELEASE);
  publishSignal(runtime, *target, value);
}

extern "C" void hsa_signal_subtract_screlease(hsa_signal_t signal, hsa_signal_value_t value) {
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  const auto target = findSignal(runtime, signal);
  if (!target) return;
  const auto result = __atomic_fetch_sub(&target->value, value, __ATOMIC_RELEASE) - value;
  publishSignal(runtime, *target, result);
}

#define GEMSTONE_SIGNAL_SUBTRACT(name)                                                                                                     \
  extern "C" void hsa_signal_subtract_##name(hsa_signal_t signal, hsa_signal_value_t value) {                                              \
    hsa_signal_subtract_screlease(signal, value);                                                                                          \
  }

GEMSTONE_SIGNAL_SUBTRACT(relaxed)
GEMSTONE_SIGNAL_SUBTRACT(acquire)
GEMSTONE_SIGNAL_SUBTRACT(release)
GEMSTONE_SIGNAL_SUBTRACT(acq_rel)
GEMSTONE_SIGNAL_SUBTRACT(scacquire)
GEMSTONE_SIGNAL_SUBTRACT(scacq_screl)

#undef GEMSTONE_SIGNAL_SUBTRACT

// Silent stores may notify waiters; the software signal implementation uses the
// same polling mechanism for both forms and preserves the specified ordering.
extern "C" void hsa_signal_silent_store_relaxed(hsa_signal_t signal, hsa_signal_value_t value) { hsa_signal_store_relaxed(signal, value); }
extern "C" void hsa_signal_silent_store_screlease(hsa_signal_t signal, hsa_signal_value_t value) {
  hsa_signal_store_screlease(signal, value);
}

extern "C" void hsa_signal_store_release(hsa_signal_t signal, hsa_signal_value_t value) { hsa_signal_store_screlease(signal, value); }

extern "C" hsa_signal_value_t hsa_signal_wait_scacquire(hsa_signal_t signal, hsa_signal_condition_t condition, hsa_signal_value_t compare,
                                                        uint64_t timeoutHint, hsa_wait_state_t) {
  return waitSignal(signal, condition, compare, timeoutHint);
}
extern "C" hsa_signal_value_t hsa_signal_wait_relaxed(hsa_signal_t signal, hsa_signal_condition_t condition, hsa_signal_value_t compare,
                                                      uint64_t timeoutHint, hsa_wait_state_t stateHint) {
  return hsa_signal_wait_scacquire(signal, condition, compare, timeoutHint, stateHint);
}
extern "C" hsa_signal_value_t hsa_signal_wait_acquire(hsa_signal_t signal, hsa_signal_condition_t condition, hsa_signal_value_t compare,
                                                      uint64_t timeoutHint, hsa_wait_state_t stateHint) {
  return hsa_signal_wait_scacquire(signal, condition, compare, timeoutHint, stateHint);
}

extern "C" uint32_t hsa_amd_signal_wait_all(uint32_t count, hsa_signal_t *signals, hsa_signal_condition_t *conditions,
                                            hsa_signal_value_t *compares, uint64_t timeoutHint, hsa_wait_state_t,
                                            hsa_signal_value_t *satisfyingValues) {
  if (!signals || !conditions || !compares) return UINT32_MAX;
  const auto start = std::chrono::steady_clock::now();
  for (;;) {
    bool satisfied = true;
    for (uint32_t index = 0; index < count; ++index) {
      const auto current = hsa_signal_load_scacquire(signals[index]);
      if (satisfyingValues) satisfyingValues[index] = current;
      if (!signalCondition(current, conditions[index], compares[index])) satisfied = false;
    }
    if (satisfied) return 0;
    if (timedOut(start, timeoutHint)) return UINT32_MAX;
    std::this_thread::yield();
  }
}

extern "C" uint32_t hsa_amd_signal_wait_any(uint32_t count, hsa_signal_t *signals, hsa_signal_condition_t *conditions,
                                            hsa_signal_value_t *compares, uint64_t timeoutHint, hsa_wait_state_t,
                                            hsa_signal_value_t *satisfyingValue) {
  if (!signals || !conditions || !compares) return UINT32_MAX;
  const auto start = std::chrono::steady_clock::now();
  for (;;) {
    bool valid = false;
    for (uint32_t index = 0; index < count; ++index) {
      auto &runtime = state();
      std::shared_ptr<Signal> signal;
      {
        std::scoped_lock const guard(runtime.lock);
        signal = findSignal(runtime, signals[index]);
      }
      if (!signal) continue;
      valid = true;
      const auto current = __atomic_load_n(&signal->value, __ATOMIC_ACQUIRE);
      if (signalCondition(current, conditions[index], compares[index])) {
        if (satisfyingValue) *satisfyingValue = current;
        return index;
      }
    }
    if (!valid || timedOut(start, timeoutHint)) return UINT32_MAX;
    std::this_thread::yield();
  }
}

extern "C" hsa_status_t hsa_amd_signal_async_handler(hsa_signal_t signal, hsa_signal_condition_t condition, hsa_signal_value_t compare,
                                                     hsa_amd_signal_handler handler, void *arg) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!handler) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  std::shared_ptr<Signal> value;
  {
    std::scoped_lock const guard(runtime.lock);
    value = findSignal(runtime, signal);
  }
  if (!value) return HSA_STATUS_ERROR_INVALID_SIGNAL;
  try {
    auto entry = std::make_shared<AsyncHandler>(
        AsyncHandler{.signal = std::move(value), .condition = condition, .compare = compare, .handler = handler, .argument = arg});
    std::scoped_lock const guard(runtime.lock);
    runtime.asyncHandlers.push_back(std::move(entry));
    runtime.asyncChanged.notify_all();
  } catch (...) {
    return HSA_STATUS_ERROR_OUT_OF_RESOURCES;
  }
  return HSA_STATUS_SUCCESS;
}

extern "C" hsa_status_t hsa_queue_create(hsa_agent_t agent, uint32_t size, hsa_queue_type32_t type,
                                         void (*callback)(hsa_status_t, hsa_queue_t *, void *), void *data, uint32_t, uint32_t,
                                         hsa_queue_t **result) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!validGpu(agent)) return HSA_STATUS_ERROR_INVALID_AGENT;
  if (!result || !validPowerOfTwo(size)
      || (type != HSA_QUEUE_TYPE_MULTI && type != HSA_QUEUE_TYPE_SINGLE && type != HSA_QUEUE_TYPE_COOPERATIVE))
    return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  const bool cooperative = type == HSA_QUEUE_TYPE_COOPERATIVE;
  try {
    const auto queue = std::make_shared<Queue>();
    queue->ringBytes = static_cast<size_t>(size) * gemstone::hsa::AqlPacketSize;
    queue->ring = gemstone::platform::alignedAllocate(64, queue->ringBytes);
    if (!queue->ring) return HSA_STATUS_ERROR_OUT_OF_RESOURCES;
    std::memset(queue->ring, 0, queue->ringBytes);
    for (uint32_t index = 0; index < size; ++index)
      *reinterpret_cast<uint16_t *>(static_cast<uint8_t *>(queue->ring) + (static_cast<size_t>(index) * gemstone::hsa::AqlPacketSize)) =
          HSA_PACKET_TYPE_INVALID;
    {
      std::scoped_lock const guard(runtime.lock);
      queue->device = handleOrdinal(agent.handle);
      queue->aql = runtime.monitor->registerQueue(
          queue->ring, size, [&runtime, cooperative, device = queue->device](uint64_t id, uint64_t, const void *packet) {
            return consume(runtime, id, packet, cooperative, device);
          });
      if (!queue->aql) return HSA_STATUS_ERROR_OUT_OF_RESOURCES;
      queue->doorbell = std::make_shared<Signal>();
      queue->doorbell->doorbell = queue->aql->doorbell();
      const uint64_t signalHandle = runtime.nextHandle++;
      runtime.signals.emplace(signalHandle, queue->doorbell);
      queue->value.type = type;
      queue->value.features = HSA_QUEUE_FEATURE_KERNEL_DISPATCH;
      queue->value.base_address = queue->ring;
      queue->value.doorbell_signal = hsa_signal_t{signalHandle};
      queue->value.size = size;
      queue->value.id = queue->aql->id();
      queue->callback = callback;
      queue->callbackData = data;
      runtime.queues.emplace(&queue->value, queue);
      *result = &queue->value;
      if (tracePackets())
        std::fprintf(stderr, "Gemstone HSA queue create queue=%p id=%llu ring=%p read=%p write=%p doorbell=%p signal=%llu\n",
                     static_cast<void *>(&queue->value), static_cast<unsigned long long>(queue->aql->id()), queue->ring,
                     static_cast<void *>(queue->aql->readIndex()), static_cast<void *>(queue->aql->writeIndex()),
                     static_cast<void *>(queue->aql->doorbell()), static_cast<unsigned long long>(signalHandle));
    }
    return HSA_STATUS_SUCCESS;
  } catch (...) {
    return HSA_STATUS_ERROR_OUT_OF_RESOURCES;
  }
}

extern "C" hsa_status_t hsa_queue_destroy(hsa_queue_t *queue) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!queue) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  QueueRef value;
  {
    std::unique_lock<std::mutex> guard(runtime.lock);
    const auto found = runtime.queues.find(queue);
    if (found == runtime.queues.end()) return HSA_STATUS_ERROR_INVALID_QUEUE;
    value = found->second;
    value->doorbell->doorbell = nullptr;
    runtime.signals.erase(value->value.doorbell_signal.handle);
    runtime.queues.erase(found);
    runtime.queueErrors ^= filter([&](const auto &entry) { return entry.queue != value; });
    // An error callback never outlives its queue unless an error callback destroys it; waiting there could deadlock
    // with the queue's own callback or with one destroying the caller's queue in turn.
    if (!runningQueueError) runtime.asyncChanged.wait(guard, [&] { return !value->errorHandlerRunning; });
  }
  return HSA_STATUS_SUCCESS;
}

extern "C" hsa_status_t hsa_queue_inactivate(hsa_queue_t *queue) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  std::scoped_lock const guard(runtime.lock);
  const auto found = runtime.queues.find(queue);
  if (found == runtime.queues.end()) return HSA_STATUS_ERROR_INVALID_QUEUE;
  found->second->aql->inactivate();
  return HSA_STATUS_SUCCESS;
}

extern "C" uint64_t hsa_queue_load_read_index_scacquire(const hsa_queue_t *queue) {
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  const auto found = runtime.queues.find(queue);
  return found == runtime.queues.end() ? 0 : __atomic_load_n(found->second->aql->readIndex(), __ATOMIC_ACQUIRE);
}
extern "C" uint64_t hsa_queue_load_read_index_relaxed(const hsa_queue_t *queue) { return hsa_queue_load_read_index_scacquire(queue); }
extern "C" uint64_t hsa_queue_load_read_index_acquire(const hsa_queue_t *queue) { return hsa_queue_load_read_index_scacquire(queue); }
extern "C" uint64_t hsa_queue_load_write_index_scacquire(const hsa_queue_t *queue) {
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  const auto found = runtime.queues.find(queue);
  return found == runtime.queues.end() ? 0 : __atomic_load_n(found->second->aql->writeIndex(), __ATOMIC_ACQUIRE);
}
extern "C" uint64_t hsa_queue_load_write_index_relaxed(const hsa_queue_t *queue) { return hsa_queue_load_write_index_scacquire(queue); }
extern "C" uint64_t hsa_queue_load_write_index_acquire(const hsa_queue_t *queue) { return hsa_queue_load_write_index_scacquire(queue); }

extern "C" uint64_t hsa_queue_add_write_index_relaxed(const hsa_queue_t *queue, uint64_t value) {
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  const auto found = runtime.queues.find(queue);
  if (found == runtime.queues.end()) {
    if (tracePackets())
      std::fprintf(stderr, "Gemstone HSA queue reserve queue=%p found=0 increment=%llu\n", static_cast<const void *>(queue),
                   static_cast<unsigned long long>(value));
    return 0;
  }
  const uint64_t previous = __atomic_fetch_add(found->second->aql->writeIndex(), value, __ATOMIC_RELAXED);
  if (tracePackets())
    std::fprintf(stderr, "Gemstone HSA queue reserve queue=%p found=1 previous=%llu next=%llu write=%p\n", static_cast<const void *>(queue),
                 static_cast<unsigned long long>(previous),
                 static_cast<unsigned long long>(previous) + static_cast<unsigned long long>(value),
                 static_cast<void *>(found->second->aql->writeIndex()));
  return previous;
}
extern "C" uint64_t hsa_queue_add_write_index_scacquire(const hsa_queue_t *queue, uint64_t value) {
  return hsa_queue_add_write_index_relaxed(queue, value);
}
extern "C" uint64_t hsa_queue_add_write_index_scacq_screl(const hsa_queue_t *queue, uint64_t value) {
  return hsa_queue_add_write_index_relaxed(queue, value);
}
extern "C" uint64_t hsa_queue_add_write_index_acquire(const hsa_queue_t *queue, uint64_t value) {
  return hsa_queue_add_write_index_relaxed(queue, value);
}
extern "C" uint64_t hsa_queue_add_write_index_acq_rel(const hsa_queue_t *queue, uint64_t value) {
  return hsa_queue_add_write_index_relaxed(queue, value);
}
extern "C" uint64_t hsa_queue_add_write_index_screlease(const hsa_queue_t *queue, uint64_t value) {
  return hsa_queue_add_write_index_relaxed(queue, value);
}
extern "C" uint64_t hsa_queue_add_write_index_release(const hsa_queue_t *queue, uint64_t value) {
  return hsa_queue_add_write_index_relaxed(queue, value);
}

namespace {

uint64_t queueCompareExchange(const hsa_queue_t *queue, uint64_t expected, uint64_t value) {
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  const auto found = runtime.queues.find(queue);
  if (found == runtime.queues.end()) return 0;
  auto observed = expected;
  __atomic_compare_exchange_n(found->second->aql->writeIndex(), &observed, value, false, __ATOMIC_SEQ_CST, __ATOMIC_SEQ_CST);
  return observed;
}

} // namespace

#define GEMSTONE_QUEUE_CAS(name)                                                                                                           \
  extern "C" uint64_t hsa_queue_cas_write_index_##name(const hsa_queue_t *queue, uint64_t expected, uint64_t value) {                      \
    return queueCompareExchange(queue, expected, value);                                                                                   \
  }

GEMSTONE_QUEUE_CAS(relaxed)
GEMSTONE_QUEUE_CAS(acquire)
GEMSTONE_QUEUE_CAS(release)
GEMSTONE_QUEUE_CAS(acq_rel)
GEMSTONE_QUEUE_CAS(scacquire)
GEMSTONE_QUEUE_CAS(screlease)
GEMSTONE_QUEUE_CAS(scacq_screl)

#undef GEMSTONE_QUEUE_CAS

extern "C" void hsa_queue_store_read_index_relaxed(const hsa_queue_t *queue, uint64_t value) {
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  const auto found = runtime.queues.find(queue);
  if (found != runtime.queues.end()) __atomic_store_n(found->second->aql->readIndex(), value, __ATOMIC_RELAXED);
}
extern "C" void hsa_queue_store_read_index_release(const hsa_queue_t *queue, uint64_t value) {
  hsa_queue_store_read_index_relaxed(queue, value);
}
extern "C" void hsa_queue_store_read_index_screlease(const hsa_queue_t *queue, uint64_t value) {
  hsa_queue_store_read_index_relaxed(queue, value);
}
extern "C" void hsa_queue_store_write_index_relaxed(const hsa_queue_t *queue, uint64_t value) {
  auto &runtime = state();
  std::scoped_lock const guard(runtime.lock);
  const auto found = runtime.queues.find(queue);
  if (found != runtime.queues.end()) __atomic_store_n(found->second->aql->writeIndex(), value, __ATOMIC_RELAXED);
}
extern "C" void hsa_queue_store_write_index_release(const hsa_queue_t *queue, uint64_t value) {
  hsa_queue_store_write_index_relaxed(queue, value);
}
extern "C" void hsa_queue_store_write_index_screlease(const hsa_queue_t *queue, uint64_t value) {
  hsa_queue_store_write_index_relaxed(queue, value);
}

namespace {

std::optional<std::string> imageModule(const void *image) {
  const auto path = gemstone::platform::libraryPath(image);
  return path.empty() ? std::nullopt : std::make_optional(path);
}

std::optional<std::string> fileSource(int file) {
#ifdef __APPLE__
  std::array<char, 4096> path{};
  if (fcntl(file, F_GETPATH, path.data()) != 0) return std::nullopt;
  return std::string(path.data());
#elifdef _WIN32
  return gemstone::hsa::hostFilePath(file);
#else
  std::array<char, 4096> path{};
  const auto length = readlink(("/proc/self/fd/" + std::to_string(file)).c_str(), path.data(), path.size() - 1);
  if (length <= 0) return std::nullopt;
  return std::string(path.data(), static_cast<size_t>(length));
#endif
}

hsa_status_t createCodeObject(const void *object, size_t size, uint64_t *result, bool legacy,
                              std::optional<std::string> source = std::nullopt) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!object || size == 0 || !result) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  try {
    auto reader = std::make_shared<Reader>();
    reader->legacy = legacy;
    reader->source = std::move(source);
    reader->bytes.assign(static_cast<const uint8_t *>(object), static_cast<const uint8_t *>(object) + size);
    std::scoped_lock const guard(runtime.lock);
    const uint64_t handle = runtime.nextHandle++;
    runtime.readers.emplace(handle, reader);
    *result = handle;
    traceLoader("reader", handle, size);
    return HSA_STATUS_SUCCESS;
  } catch (...) {
    return HSA_STATUS_ERROR_OUT_OF_RESOURCES;
  }
}

} // namespace

extern "C" hsa_status_t hsa_code_object_reader_create_from_memory(const void *object, size_t size, hsa_code_object_reader_t *result) {
  return createCodeObject(object, size, result ? &result->handle : nullptr, false, imageModule(object));
}

extern "C" hsa_status_t hsa_code_object_deserialize(void *object, size_t size, const char *, hsa_code_object_t *result) {
  return createCodeObject(object, size, result ? &result->handle : nullptr, true, imageModule(object));
}

extern "C" hsa_status_t hsa_code_object_reader_create_from_file(hsa_file_t file, hsa_code_object_reader_t *result) {
  if (!result || file < 0) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  struct stat info{};
  if (fstat(file, &info) != 0 || info.st_size <= 0) return HSA_STATUS_ERROR_INVALID_FILE;
  if (static_cast<uint64_t>(info.st_size) > std::numeric_limits<size_t>::max()) return HSA_STATUS_ERROR_INVALID_FILE;
  std::vector<uint8_t> bytes(static_cast<size_t>(info.st_size));
  size_t offset = 0;
  while (offset != bytes.size()) {
#ifdef _WIN32
    const auto read = _read(file, bytes.data() + offset,
                            static_cast<unsigned>(std::min<size_t>(bytes.size() - offset, std::numeric_limits<unsigned>::max())));
#else
    const auto read = pread(file, bytes.data() + offset, bytes.size() - offset, static_cast<int64_t>(offset));
#endif
    if (read <= 0) return HSA_STATUS_ERROR_INVALID_FILE;
    offset += static_cast<size_t>(read);
  }
  return createCodeObject(bytes.data(), bytes.size(), result ? &result->handle : nullptr, false, fileSource(file));
}

namespace {

hsa_status_t destroyCodeObject(uint64_t handle, bool legacy) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  std::scoped_lock const guard(runtime.lock);
  const auto found = runtime.readers.find(handle);
  if (found == runtime.readers.end() || found->second->legacy != legacy)
    return legacy ? HSA_STATUS_ERROR_INVALID_CODE_OBJECT : HSA_STATUS_ERROR_INVALID_CODE_OBJECT_READER;
  runtime.readers.erase(found);
  return HSA_STATUS_SUCCESS;
}

} // namespace

extern "C" hsa_status_t hsa_code_object_reader_destroy(hsa_code_object_reader_t handle) { return destroyCodeObject(handle.handle, false); }

extern "C" hsa_status_t hsa_code_object_destroy(hsa_code_object_t handle) { return destroyCodeObject(handle.handle, true); }

extern "C" hsa_status_t hsa_executable_create_alt(hsa_profile_t profile, hsa_default_float_rounding_mode_t, const char *,
                                                  hsa_executable_t *result) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if ((profile != HSA_PROFILE_BASE && profile != HSA_PROFILE_FULL) || !result) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  try {
    auto executable = std::make_shared<Executable>();
    std::scoped_lock const guard(runtime.lock);
    executable->handle = runtime.nextHandle++;
    runtime.executables.emplace(executable->handle, executable);
    result->handle = executable->handle;
    traceLoader("create", executable->handle);
    return HSA_STATUS_SUCCESS;
  } catch (...) {
    return HSA_STATUS_ERROR_OUT_OF_RESOURCES;
  }
}

extern "C" hsa_status_t hsa_executable_create(hsa_profile_t profile, hsa_executable_state_t executableState, const char *options,
                                              hsa_executable_t *result) {
  if (executableState != HSA_EXECUTABLE_STATE_UNFROZEN) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  return hsa_executable_create_alt(profile, HSA_DEFAULT_FLOAT_ROUNDING_MODE_NEAR, options, result);
}

namespace {

hsa_status_t loadCodeObject(hsa_executable_t executableHandle, hsa_agent_t agent, hsa_code_object_reader_t readerHandle,
                            hsa_loaded_code_object_t *loaded, bool legacy) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!validGpu(agent)) return HSA_STATUS_ERROR_INVALID_AGENT;
  ExecutableRef executableValue;
  std::shared_ptr<Reader> readerValue;
  {
    std::scoped_lock const guard(runtime.lock);
    executableValue = executable(runtime, executableHandle);
    readerValue = reader(runtime, readerHandle);
    if (!executableValue) return HSA_STATUS_ERROR_INVALID_EXECUTABLE;
    if (!readerValue || readerValue->legacy != legacy)
      return legacy ? HSA_STATUS_ERROR_INVALID_CODE_OBJECT : HSA_STATUS_ERROR_INVALID_CODE_OBJECT_READER;
    if (executableValue->frozen) return HSA_STATUS_ERROR_FROZEN_EXECUTABLE;
  }

  traceLoader("load", executableHandle.handle, readerValue->bytes.size());

  const auto triple =
      gemstone::hsa::codeObjectTarget({reinterpret_cast<const char *>(readerValue->bytes.data()), readerValue->bytes.size()});
  if (!triple.empty()) {
    const auto processor = triple.substr(gemstone::hsa::CodeObjectTriplePrefix.size());
    const std::string target = gemstone::hsa::targetArch();
    if (processor != target && !gemstone::amdgpu::isGenericMember(processor, target)) return HSA_STATUS_ERROR_INCOMPATIBLE_ARGUMENTS;
  }

  auto loadedProgram = runtime.client->call(
      LoadProgram{.encoding = ProgramEncoding::HSACodeObject, .image = readerValue->bytes, .source = readerValue->source});
  if (!loadedProgram) {
    if (traceLoaders()) std::fprintf(stderr, "Gemstone HSA module load failed: %s\n", loadedProgram.error().detail.c_str());
    return HSA_STATUS_ERROR_INVALID_CODE_OBJECT;
  }
  const uint64_t programId = static_cast<uint64_t>(loadedProgram.value().value);
  struct LoadedProgramGuard {
    Client *client;
    uint64_t program;
    LoadedProgramGuard(Client *client, uint64_t program) : client(client), program(program) {}
    LoadedProgramGuard(const LoadedProgramGuard &) = delete;
    LoadedProgramGuard &operator=(const LoadedProgramGuard &) = delete;
    ~LoadedProgramGuard() {
      if (program != 0) (void)client->call(UnloadProgram{ProgramId{static_cast<int64_t>(program)}});
    }
  } programGuard(runtime.client.get(), programId);
  auto described = runtime.client->call(DescribeProgram{ProgramId{static_cast<int64_t>(programId)}});
  if (!described) {
    if (traceLoaders()) std::fprintf(stderr, "Gemstone HSA module description failed: %s\n", described.error().detail.c_str());
    return HSA_STATUS_ERROR_INVALID_CODE_OBJECT;
  }
  std::vector<gemstone::hsa::ExecutableKernelMetadata> metadata;
  std::vector<CatalogueGlobal> variables;
  try {
    metadata.reserve(described.value().kernels.size());
    for (auto &source : described.value().kernels) {
      gemstone::hsa::ExecutableKernelMetadata kernel;
      kernel.name = std::move(source.name.value);
      kernel.symbol = std::move(source.linkageName.value);
      metadata.push_back(std::move(kernel));
    }
    variables.reserve(described.value().globals.size());
    for (auto &source : described.value().globals) {
      if (!source.virtualAddress || std::cmp_greater(source.size.value, UINT32_MAX)) return HSA_STATUS_ERROR_INVALID_CODE_OBJECT;
      CatalogueGlobal global;
      global.name = std::move(source.name.value);
      global.address = static_cast<uint64_t>(source.virtualAddress->value);
      global.size = static_cast<uint32_t>(source.size.value);
      global.pointerOffsets = source.pointerOffsets ^ map([](const auto &offset) { return static_cast<uint32_t>(offset.value); });
      variables.push_back(std::move(global));
    }
  } catch (...) {
    return HSA_STATUS_ERROR_OUT_OF_RESOURCES;
  }
  {
    std::scoped_lock const guard(runtime.lock);
    if (variables ^ exists([&](const CatalogueGlobal &variable) {
          return executableValue->globals ^ exists([&](const GlobalRef &global) { return global->name == variable.name; });
        }))
      return HSA_STATUS_ERROR_VARIABLE_ALREADY_DEFINED;
  }
  std::vector<KernelRef> kernels;
  std::vector<gemstone::hsa::KernelSymbol> symbols;
  try {
    kernels.reserve(metadata.size());
    symbols.reserve(metadata.size());
    for (auto &item : metadata) {
      const auto kernel = std::make_shared<Kernel>();
      kernel->metadata = std::move(item);
      {
        std::scoped_lock const guard(runtime.lock);
        kernel->object = runtime.nextKernel++;
      }
      kernels.push_back(kernel);
      symbols.push_back({.object = kernel->object, .name = kernel->metadata.name});
    }
  } catch (...) {
    return HSA_STATUS_ERROR_OUT_OF_RESOURCES;
  }
  programGuard.program = 0;
  if (!runtime.aql->installLoadedProgram(loadedProgram.value(), symbols)) {
    std::fprintf(stderr, "hsa install failed: %s\n", runtime.aql->lastError().c_str());
    return HSA_STATUS_ERROR_INVALID_CODE_OBJECT;
  }
  const auto removeKernels = [&] {
    for (const auto &kernel : kernels)
      (void)runtime.aql->removeKernel(kernel->object);
    (void)runtime.aql->releaseProgram(loadedProgram.value());
  };
  for (const auto &kernel : kernels) {
    auto layout = runtime.aql->layout(kernel->object);
    if (!layout) {
      removeKernels();
      return HSA_STATUS_ERROR_INVALID_CODE_OBJECT;
    }
    kernel->metadata.layout = std::move(*layout);
  }
  std::vector<GlobalStorageRef> globalStorage;
  std::vector<GlobalRef> globals;
  const auto rollback = [&] {
    removeKernels();
    for (const auto &storage : globalStorage) {
      {
        std::scoped_lock const guard(runtime.lock);
        runtime.globalStorage.erase(storage->allocation->id);
      }
      (void)freeAllocation(runtime, storage->allocation->start, true);
    }
  };
  try {
    variables ^= sort_by([](const auto &variable) { return variable.address; });
    std::vector<std::pair<uint64_t, uint64_t>> ranges;
    for (const auto &variable : variables) {
      if (variable.size == 0) continue;
      if (variable.address > UINT64_MAX - variable.size) {
        rollback();
        return HSA_STATUS_ERROR_INVALID_CODE_OBJECT;
      }
      const uint64_t end = variable.address + variable.size;
      if (ranges.empty() || variable.address > ranges.back().second) ranges.emplace_back(variable.address, end);
      else ranges.back().second = std::max(ranges.back().second, end);
    }
    for (const auto &[begin, end] : ranges) {
      void *address = nullptr;
      if (end - begin > deviceMemoryBytes()
          || allocate(runtime, GpuPool, end - begin, &address, true, handleOrdinal(agent.handle)) != HSA_STATUS_SUCCESS) {
        rollback();
        return HSA_STATUS_ERROR_OUT_OF_RESOURCES;
      }
      auto storage = std::make_shared<GlobalStorage>();
      {
        std::scoped_lock const guard(runtime.lock);
        storage->allocation = findAllocation(runtime, address);
      }
      storage->elfAddress = begin;
      storage->size = end - begin;
      storage->program = programId;
      globalStorage.push_back(storage);
      {
        std::scoped_lock const guard(runtime.lock);
        runtime.globalStorage.emplace(storage->allocation->id, storage);
      }
    }
    for (const auto &variable : variables) {
      const auto global = std::make_shared<Global>();
      {
        std::scoped_lock const guard(runtime.lock);
        global->object = runtime.nextKernel++;
      }
      global->name = variable.name;
      global->size = variable.size;
      if (variable.size != 0) {
        const auto found = globalStorage ^ find([&](const GlobalStorageRef &storage) {
                             return variable.address >= storage->elfAddress && variable.address - storage->elfAddress < storage->size;
                           });
        if (!found) {
          rollback();
          return HSA_STATUS_ERROR_INVALID_CODE_OBJECT;
        }
        global->storage = *found;
        const auto relative = variable.address - global->storage->elfAddress;
        global->address = static_cast<uint8_t *>(global->storage->allocation->base) + relative;
        for (uint32_t const offset : variable.pointerOffsets) {
          auto &fields = global->storage->pointerOffsets;
          if (!(fields ^ contains(relative + offset))) fields.push_back(relative + offset);
        }
        if (!runtime.aql->bindGlobal(loadedProgram.value(), variable.name, global->storage->allocation->id, relative)) {
          std::fprintf(stderr, "hsa global binding failed: %s\n", runtime.aql->lastError().c_str());
          rollback();
          return HSA_STATUS_ERROR_INVALID_CODE_OBJECT;
        }
      }
      globals.push_back(global);
    }
    // Bind initialises from the server's relocated linked image. All aliases
    // share one allocation, so host and kernel writes cannot diverge.
    for (const auto &storage : globalStorage)
      if (const auto status = download(runtime, storage->allocation, 0, storage->size); status != HSA_STATUS_SUCCESS) {
        rollback();
        return status;
      }
  } catch (...) {
    rollback();
    return HSA_STATUS_ERROR_OUT_OF_RESOURCES;
  }
  {
    std::scoped_lock const guard(runtime.lock);
    for (const auto &kernel : kernels) {
      if (runtime.kernels.contains(kernel->object)) return HSA_STATUS_ERROR_INVALID_CODE_OBJECT;
      runtime.kernels.emplace(kernel->object, kernel);
    }
    executableValue->kernels.insert(executableValue->kernels.end(), kernels.begin(), kernels.end());
    for (const auto &kernel : kernels)
      executableValue->kernelNames.emplace(kernel->metadata.symbol, kernel);
    executableValue->globals.insert(executableValue->globals.end(), globals.begin(), globals.end());
    executableValue->globalStorage.insert(executableValue->globalStorage.end(), globalStorage.begin(), globalStorage.end());
    executableValue->programs.push_back(loadedProgram.value());
    for (const auto &global : globals)
      runtime.globals.emplace(global->object, global);
  }
  if (loaded) loaded->handle = executableHandle.handle;
  if (traceLoaders())
    std::fprintf(stderr, "[gemstone-hsa] loader loaded executable=%llu program=%llu kernels=%zu globals=%zu\n",
                 static_cast<unsigned long long>(executableHandle.handle), static_cast<unsigned long long>(programId), kernels.size(),
                 globals.size());
  return HSA_STATUS_SUCCESS;
}

} // namespace

extern "C" hsa_status_t hsa_executable_load_agent_code_object(hsa_executable_t executable, hsa_agent_t agent,
                                                              hsa_code_object_reader_t reader, const char *,
                                                              hsa_loaded_code_object_t *loaded) {
  return loadCodeObject(executable, agent, reader, loaded, false);
}

extern "C" hsa_status_t hsa_executable_load_code_object(hsa_executable_t executable, hsa_agent_t agent, hsa_code_object_t object,
                                                        const char *) {
  return loadCodeObject(executable, agent, hsa_code_object_reader_t{object.handle}, nullptr, true);
}

extern "C" hsa_status_t hsa_executable_load_program_code_object(hsa_executable_t executable, hsa_code_object_reader_t reader,
                                                                const char *options, hsa_loaded_code_object_t *loaded) {
  return hsa_executable_load_agent_code_object(executable, hsa_agent_t{GpuAgent}, reader, options, loaded);
}

extern "C" hsa_status_t hsa_executable_freeze(hsa_executable_t executableHandle, const char *) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  std::scoped_lock const guard(runtime.lock);
  const auto value = executable(runtime, executableHandle);
  if (!value) return HSA_STATUS_ERROR_INVALID_EXECUTABLE;
  if (value->frozen) return HSA_STATUS_ERROR_FROZEN_EXECUTABLE;
  value->frozen = true;
  traceLoader("freeze", executableHandle.handle, value->kernels.size());
  return HSA_STATUS_SUCCESS;
}

extern "C" hsa_status_t hsa_executable_validate(hsa_executable_t executableHandle, uint32_t *result) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!result) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  std::scoped_lock const guard(runtime.lock);
  const auto value = executable(runtime, executableHandle);
  if (!value || !value->frozen) return HSA_STATUS_ERROR_INVALID_EXECUTABLE;
  *result = 0;
  return HSA_STATUS_SUCCESS;
}

extern "C" hsa_status_t hsa_executable_destroy(hsa_executable_t executableHandle) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  ExecutableRef value;
  std::vector<GlobalRef> globals;
  {
    std::scoped_lock const guard(runtime.lock);
    const auto found = runtime.executables.find(executableHandle.handle);
    if (found == runtime.executables.end()) return HSA_STATUS_ERROR_INVALID_EXECUTABLE;
    value = found->second;
    runtime.executables.erase(found);
    for (const auto &kernel : value->kernels)
      runtime.kernels.erase(kernel->object);
    globals = value->globals;
    for (const auto &global : globals)
      runtime.globals.erase(global->object);
  }
  for (const auto &kernel : value->kernels)
    if (!runtime.aql->removeKernel(kernel->object)) return HSA_STATUS_ERROR;
  for (const auto &program : value->programs)
    if (!runtime.aql->releaseProgram(program)) return HSA_STATUS_ERROR;
  for (const auto &storage : value->globalStorage) {
    {
      std::scoped_lock const guard(runtime.lock);
      runtime.globalStorage.erase(storage->allocation->id);
    }
    if (freeAllocation(runtime, storage->allocation->start, true) != HSA_STATUS_SUCCESS) return HSA_STATUS_ERROR;
  }
  return HSA_STATUS_SUCCESS;
}

namespace gemstone::hsa {
const char *faultDetail() { return currentFaultDetail; }

void *faultData(QueueErrorCallback callback) {
  return currentFaultQueue && currentFaultQueue->callback == callback ? currentFaultQueue->callbackData : nullptr;
}
} // namespace gemstone::hsa

#ifdef GEMSTONE_HSA_RUNTIME_LIBRARY
  #include <gemstone/export.h>
  #define GEMSTONE_HSA_EXTENSION_API GEMSTONE_PUBLIC_API
#else
  #define GEMSTONE_HSA_EXTENSION_API
#endif

extern "C" GEMSTONE_HSA_EXTENSION_API hsa_status_t gemstone_hsa_memory_copy_pitched(void *destination, size_t destinationPitch,
                                                                                    size_t destinationSlicePitch, const void *source,
                                                                                    size_t sourcePitch, size_t sourceSlicePitch, size_t row,
                                                                                    size_t rows, size_t slices) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  return copyPitched(
      runtime, {.base = static_cast<unsigned char *>(destination), .rowPitch = destinationPitch, .slicePitch = destinationSlicePitch},
      {.base = static_cast<const unsigned char *>(source), .rowPitch = sourcePitch, .slicePitch = sourceSlicePitch}, row, rows, slices);
}

extern "C" GEMSTONE_HSA_EXTENSION_API hsa_status_t gemstone_hsa_executable_write_global(hsa_executable_t executableHandle, const char *name,
                                                                                        const void *bytes, size_t size, size_t offset) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!name || name[0] == '\0' || (size != 0 && !bytes) || size > UINT32_MAX) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  GlobalRef global;
  {
    std::scoped_lock const guard(runtime.lock);
    const auto value = executable(runtime, executableHandle);
    if (!value) return HSA_STATUS_ERROR_INVALID_EXECUTABLE;
    if (!value->frozen) return HSA_STATUS_ERROR_INVALID_EXECUTABLE_SYMBOL;
    global = value->globals ^ find([&](const GlobalRef &candidate) { return candidate->name == name; }) ^ get_or_else(GlobalRef{});
  }
  if (!global) return HSA_STATUS_ERROR_INVALID_SYMBOL_NAME;
  if (offset > global->size || size > global->size - offset) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  if (size == 0) return HSA_STATUS_SUCCESS;
  std::scoped_lock const staging(global->storage->allocation->transferLock);
  // This extension is explicitly a host-to-device copy. Registered host
  // buffers may have been modified since their last upload; downloading the
  // source here would erase the caller's newly written bytes.
  std::memmove(static_cast<uint8_t *>(global->address) + offset, bytes, size);
  const auto relative = static_cast<uint8_t *>(global->address) - static_cast<uint8_t *>(global->storage->allocation->base) + offset;
  return upload(runtime, global->storage->allocation, relative, size);
}

extern "C" GEMSTONE_HSA_EXTENSION_API hsa_status_t gemstone_hsa_revoke_allocation_access(void *pointer, uint32_t devices) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  std::scoped_lock const guard(runtime.lock);
  const auto allocation = findAllocation(runtime, pointer);
  if (!allocation) return HSA_STATUS_ERROR_INVALID_ALLOCATION;
  if (allocation->pool == CpuPool) return HSA_STATUS_SUCCESS;
  allocation->accessMask &= ~devices;
  return setAllocationDevices(*runtime.client, AllocationId{static_cast<int64_t>(allocation->id)}, allocation->accessMask)
             ? HSA_STATUS_SUCCESS
             : HSA_STATUS_ERROR;
}

extern "C" hsa_status_t hsa_executable_get_symbol_by_name(hsa_executable_t executableHandle, const char *name, const hsa_agent_t *agent,
                                                          hsa_executable_symbol_t *symbol) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!name || !symbol) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  if (agent && !validGpu(*agent)) return HSA_STATUS_ERROR_INVALID_AGENT;
  const std::string requested(name);
  ExecutableRef value;
  {
    std::scoped_lock const guard(runtime.lock);
    value = executable(runtime, executableHandle);
    if (!value) return HSA_STATUS_ERROR_INVALID_EXECUTABLE;
    if (!value->frozen) return HSA_STATUS_ERROR_INVALID_EXECUTABLE_SYMBOL;
    const auto kernel = value->kernelNames.find(requested);
    if (kernel != value->kernelNames.end()) {
      symbol->handle = kernel->second->object;
      return HSA_STATUS_SUCCESS;
    }
    if (const auto global = value->globals ^ find([&](const GlobalRef &candidate) { return candidate->name == requested; })) {
      symbol->handle = (*global)->object;
      return HSA_STATUS_SUCCESS;
    }
  }

  traceLoaderSymbol("missing", executableHandle.handle, name);
  return HSA_STATUS_ERROR_INVALID_SYMBOL_NAME;
}

extern "C" hsa_status_t hsa_executable_get_symbol(hsa_executable_t executable, const char *module, const char *name, hsa_agent_t agent,
                                                  int32_t, hsa_executable_symbol_t *symbol) {
  if (module) return static_cast<hsa_status_t>(HSA_STATUS_ERROR_NOT_SUPPORTED);
  return hsa_executable_get_symbol_by_name(executable, name, agent.handle == 0 ? nullptr : &agent, symbol);
}

extern "C" hsa_status_t hsa_executable_symbol_get_info(hsa_executable_symbol_t symbolHandle, hsa_executable_symbol_info_t attribute,
                                                       void *value) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!value) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  std::scoped_lock const guard(runtime.lock);
  const auto kernel = runtime.kernels.find(symbolHandle.handle);
  if (kernel != runtime.kernels.end()) {
    switch (attribute) {
      case HSA_EXECUTABLE_SYMBOL_INFO_TYPE: return copyStatus(value, HSA_SYMBOL_KIND_KERNEL);
      case HSA_EXECUTABLE_SYMBOL_INFO_KERNEL_OBJECT: return copyStatus(value, kernel->second->object);
      case HSA_EXECUTABLE_SYMBOL_INFO_KERNEL_KERNARG_SEGMENT_SIZE: return copyStatus(value, kernel->second->metadata.layout.kernargSize);
      case HSA_EXECUTABLE_SYMBOL_INFO_KERNEL_KERNARG_SEGMENT_ALIGNMENT: return copyStatus(value, uint32_t(16));
      case HSA_EXECUTABLE_SYMBOL_INFO_KERNEL_GROUP_SEGMENT_SIZE:
      case HSA_EXECUTABLE_SYMBOL_INFO_KERNEL_PRIVATE_SEGMENT_SIZE: return copyStatus(value, uint32_t(0));
      case HSA_EXECUTABLE_SYMBOL_INFO_KERNEL_DYNAMIC_CALLSTACK: return copyStatus(value, false);
      case HSA_EXECUTABLE_SYMBOL_INFO_KERNEL_CALL_CONVENTION: return copyStatus(value, uint32_t(0));
      default: return HSA_STATUS_ERROR_INVALID_ARGUMENT;
    }
  }
  const auto global = runtime.globals.find(symbolHandle.handle);
  if (global == runtime.globals.end()) return HSA_STATUS_ERROR_INVALID_EXECUTABLE_SYMBOL;
  switch (attribute) {
    case HSA_EXECUTABLE_SYMBOL_INFO_TYPE: return copyStatus(value, HSA_SYMBOL_KIND_VARIABLE);
    case HSA_EXECUTABLE_SYMBOL_INFO_VARIABLE_ADDRESS: return copyStatus(value, reinterpret_cast<uint64_t>(global->second->address));
    case HSA_EXECUTABLE_SYMBOL_INFO_VARIABLE_SIZE: return copyStatus(value, global->second->size);
    default: return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  }
}

bool gemstone::hsa::copyExecutableKernelMetadata(hsa_executable_t executableHandle, std::string_view name,
                                                 ExecutableKernelMetadata &metadata) {
  auto &runtime = state();
  if (requireInitialised(runtime) != HSA_STATUS_SUCCESS || name.empty()) return false;
  std::scoped_lock const guard(runtime.lock);
  const auto executableValue = executable(runtime, executableHandle);
  if (!executableValue) return false;
  const auto found = executableValue->kernels
                     ^ find([&](const KernelRef &kernel) { return kernel->metadata.name == name || kernel->metadata.symbol == name; });
  if (!found) return false;
  metadata = (*found)->metadata;
  return true;
}

bool gemstone::hsa::copyExecutableKernelMetadata(hsa_executable_t executableHandle, std::vector<ExecutableKernelMetadata> &metadata) {
  auto &runtime = state();
  if (requireInitialised(runtime) != HSA_STATUS_SUCCESS) return false;
  std::scoped_lock const guard(runtime.lock);
  const auto executableValue = executable(runtime, executableHandle);
  if (!executableValue) return false;
  metadata = executableValue->kernels ^ map([](const KernelRef &kernel) { return kernel->metadata; });
  return true;
}

std::optional<gemstone::execution::Error> gemstone::hsa::buildExecutableKernel(uint64_t kernelObject) {
  auto &runtime = state();
  if (requireInitialised(runtime) != HSA_STATUS_SUCCESS) return gemstone::execution::Error{.detail = "HSA is not initialised"};
  return runtime.aql->build(kernelObject);
}

extern "C" hsa_status_t hsa_amd_agent_iterate_memory_pools(hsa_agent_t agent, hsa_status_t (*callback)(hsa_amd_memory_pool_t, void *),
                                                           void *data) {
  traceApiCall("hsa_amd_agent_iterate_memory_pools", agent.handle);
  const auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!validAgent(agent)) return HSA_STATUS_ERROR_INVALID_AGENT;
  if (!callback) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  const auto ordinal = handleOrdinal(agent.handle);
  auto status = callback(hsa_amd_memory_pool_t{agent.handle == CpuAgent ? CpuPool : deviceHandle(GpuPool, ordinal)}, data);
  if (status == HSA_STATUS_SUCCESS && validGpu(agent)) status = callback(hsa_amd_memory_pool_t{deviceHandle(GroupPool, ordinal)}, data);
  traceApiResult("hsa_amd_agent_iterate_memory_pools", status);
  return status;
}

extern "C" hsa_status_t hsa_amd_memory_pool_get_info(hsa_amd_memory_pool_t pool, hsa_amd_memory_pool_info_t attribute, void *value) {
  traceApiCall("hsa_amd_memory_pool_get_info", pool.handle, attribute);
  const auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!validPool(pool)) return static_cast<hsa_status_t>(HSA_STATUS_ERROR_INVALID_MEMORY_POOL);
  if (!value) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  // LDS is allocated per workgroup by the executor, never by the host allocator.
  if (handleKind(pool.handle) == GroupPool) {
    switch (attribute) {
      case HSA_AMD_MEMORY_POOL_INFO_SEGMENT: return copyStatus(value, HSA_AMD_SEGMENT_GROUP);
      // ROCr returns a zero mask for non-global pools. LLVM queries this
      // property before deciding whether to retain a pool for allocation.
      case HSA_AMD_MEMORY_POOL_INFO_GLOBAL_FLAGS: return copyStatus(value, uint32_t(0));
      case HSA_AMD_MEMORY_POOL_INFO_SIZE: return copyStatus(value, gemstone::hsa::GroupMemoryBytes);
      case HSA_AMD_MEMORY_POOL_INFO_RUNTIME_ALLOC_ALLOWED:
      case HSA_AMD_MEMORY_POOL_INFO_ACCESSIBLE_BY_ALL: return copyStatus(value, false);
      case HSA_AMD_MEMORY_POOL_INFO_RUNTIME_ALLOC_GRANULE:
      case HSA_AMD_MEMORY_POOL_INFO_RUNTIME_ALLOC_ALIGNMENT:
      case HSA_AMD_MEMORY_POOL_INFO_RUNTIME_ALLOC_REC_GRANULE: return copyStatus(value, size_t(4));
      case HSA_AMD_MEMORY_POOL_INFO_ALLOC_MAX_SIZE: return copyStatus(value, gemstone::hsa::GroupMemoryBytes);
      default: return HSA_STATUS_ERROR_INVALID_ARGUMENT;
    }
  }
  const uint32_t flags =
      HSA_AMD_MEMORY_POOL_GLOBAL_FLAG_KERNARG_INIT
      | (pool.handle == CpuPool ? HSA_AMD_MEMORY_POOL_GLOBAL_FLAG_FINE_GRAINED : HSA_AMD_MEMORY_POOL_GLOBAL_FLAG_COARSE_GRAINED);
  switch (attribute) {
    case HSA_AMD_MEMORY_POOL_INFO_SEGMENT: return copyStatus(value, HSA_AMD_SEGMENT_GLOBAL);
    case HSA_AMD_MEMORY_POOL_INFO_GLOBAL_FLAGS: return copyStatus(value, flags);
    case HSA_AMD_MEMORY_POOL_INFO_SIZE: return copyStatus(value, size_t(deviceMemoryBytes()));
    case HSA_AMD_MEMORY_POOL_INFO_RUNTIME_ALLOC_ALLOWED: return copyStatus(value, true);
    case HSA_AMD_MEMORY_POOL_INFO_RUNTIME_ALLOC_GRANULE:
    case HSA_AMD_MEMORY_POOL_INFO_RUNTIME_ALLOC_ALIGNMENT:
    case HSA_AMD_MEMORY_POOL_INFO_RUNTIME_ALLOC_REC_GRANULE: return copyStatus(value, size_t(AllocationGranule));
    case HSA_AMD_MEMORY_POOL_INFO_ACCESSIBLE_BY_ALL: return copyStatus(value, pool.handle == CpuPool);
    case HSA_AMD_MEMORY_POOL_INFO_ALLOC_MAX_SIZE: return copyStatus(value, size_t(deviceMemoryBytes()));
    case HSA_AMD_MEMORY_POOL_INFO_LOCATION:
      return copyStatus(value, pool.handle == CpuPool ? HSA_AMD_MEMORY_POOL_LOCATION_CPU : HSA_AMD_MEMORY_POOL_LOCATION_GPU);
    default: return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  }
}

extern "C" hsa_status_t hsa_amd_memory_pool_allocate(hsa_amd_memory_pool_t pool, size_t size, uint32_t flags, void **ptr) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!validPool(pool)) return static_cast<hsa_status_t>(HSA_STATUS_ERROR_INVALID_MEMORY_POOL);
  // Executable means device code; the interpreter never executes host pages.
  if ((flags & ~uint32_t(HSA_AMD_MEMORY_POOL_EXECUTABLE_FLAG)) != 0) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  if (handleKind(pool.handle) == GroupPool) return HSA_STATUS_ERROR_INVALID_ALLOCATION;
  return allocate(runtime, handleKind(pool.handle), size, ptr, true, handleOrdinal(pool.handle));
}

extern "C" hsa_status_t hsa_amd_memory_pool_free(void *ptr) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  return freeAllocation(runtime, ptr, true);
}

extern "C" hsa_status_t hsa_amd_ipc_memory_create(void *ptr, size_t len, hsa_amd_ipc_memory_t *handle) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!ptr || !handle || len == 0) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  AllocationRef allocation;
  {
    std::scoped_lock const guard(runtime.lock);
    const auto found = runtime.allocations.find(ptr);
    if (found == runtime.allocations.end() || !found->second->owned || found->second->imported || found->second->pool != GpuPool)
      return HSA_STATUS_ERROR_INVALID_ARGUMENT;
    allocation = found->second;
  }
  if (guardedSize(len) != allocation->size) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  const auto exported = runtime.client->call(ExportAllocation{AllocationId{static_cast<int64_t>(allocation->id)}});
  if (!exported || exported.value().size() < sizeof(handle->handle)) return HSA_STATUS_ERROR;
  std::memcpy(handle->handle, exported.value().data(), sizeof(handle->handle));
  return HSA_STATUS_SUCCESS;
}

extern "C" hsa_status_t hsa_amd_ipc_memory_attach(const hsa_amd_ipc_memory_t *handle, size_t len, uint32_t numAgents,
                                                  const hsa_agent_t *mappingAgents, void **mapped) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!handle || !mapped || len == 0 || (numAgents != 0 && !mappingAgents)) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  for (uint32_t index = 0; index < numAgents; ++index)
    if (!validAgent(mappingAgents[index])) return HSA_STATUS_ERROR_INVALID_AGENT;
  std::vector<uint8_t> exported(2 * sizeof(handle->handle));
  std::memcpy(exported.data(), handle->handle, sizeof(handle->handle));
  const auto imported = runtime.client->call(ImportAllocation{std::move(exported)});
  if (!imported) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  const auto allocation = imported.value().allocation;
  const auto size = static_cast<size_t>(imported.value().size.value);
  const auto close = [&] { (void)runtime.client->call(CloseImportedAllocation{allocation}); };
  if (guardedSize(len) != size) return close(), HSA_STATUS_ERROR_INVALID_ARGUMENT;
  void *const memory = gemstone::platform::alignedAllocate(AllocationGranule, size);
  if (!memory) return close(), HSA_STATUS_ERROR_OUT_OF_RESOURCES;
  std::memset(memory, 0, size);
  void *const start = static_cast<uint8_t *>(memory) + AllocationGranule;
  const auto release = [&] {
    close();
    gemstone::platform::alignedFree(memory);
  };
  if (!runtime.client->call(RegisterAllocationAddress{.allocation = allocation,
                                                      .nativeBase = {static_cast<int64_t>(reinterpret_cast<uintptr_t>(memory))},
                                                      .hostBacked = false,
                                                      .devices = static_cast<int32_t>(gemstone::execution::AllDevices)}))
    return release(), HSA_STATUS_ERROR_OUT_OF_RESOURCES;
  const auto status =
      admitAllocation(runtime, memory, size, start, static_cast<uint64_t>(allocation.value), GpuPool, true, true, 0, 0, release);
  if (status == HSA_STATUS_SUCCESS) *mapped = start;
  return status;
}

extern "C" hsa_status_t hsa_amd_ipc_memory_detach(void *mapped) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  {
    std::scoped_lock const guard(runtime.lock);
    const auto found = runtime.allocations.find(mapped);
    if (found == runtime.allocations.end() || !found->second->imported) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  }
  return freeAllocation(runtime, mapped, false);
}

extern "C" hsa_status_t hsa_amd_agents_allow_access(uint32_t count, const hsa_agent_t *agents, const uint32_t *flags, const void *ptr) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (count == 0 || !agents || flags || !ptr) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  std::scoped_lock const guard(runtime.lock);
  for (uint32_t index = 0; index < count; ++index)
    if (!validAgent(agents[index])) return HSA_STATUS_ERROR_INVALID_AGENT;
  const auto allocation = findAllocation(runtime, ptr);
  if (!allocation) return HSA_STATUS_ERROR_INVALID_ALLOCATION;
  for (uint32_t index = 0; index < count; ++index)
    if (validGpu(agents[index])) allocation->accessMask |= 1U << handleOrdinal(agents[index].handle);
  if (allocation->pool != CpuPool
      && !setAllocationDevices(*runtime.client, AllocationId{static_cast<int64_t>(allocation->id)}, allocation->accessMask))
    return HSA_STATUS_ERROR;
  return HSA_STATUS_SUCCESS;
}

extern "C" hsa_status_t hsa_amd_memory_fill(void *ptr, uint32_t value, size_t count) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!ptr || (reinterpret_cast<uintptr_t>(ptr) & 3U) != 0 || count > std::numeric_limits<size_t>::max() / 4U)
    return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  const size_t bytes = count * 4U;
  const gemstone::MemoryRange range{.base = reinterpret_cast<uintptr_t>(ptr), .size = bytes};
  if (bytes != 0 && !range.valid()) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  std::vector<AllocationRef> fragments;
  {
    std::scoped_lock const guard(runtime.lock);
    if (!findAllocation(runtime, ptr, bytes) && !runtime.registrations.find(range.base, bytes)) return HSA_STATUS_ERROR_INVALID_ALLOCATION;
    fragments =
        runtime.allocations | values() | filter([&](const AllocationRef &allocation) {
          return gemstone::MemoryRange{.base = reinterpret_cast<uintptr_t>(allocation->base), .size = allocation->size}.overlaps(range);
        })
        | to_vector();
  }
  std::vector<std::unique_lock<std::recursive_mutex>> staging;
  staging.reserve(fragments.size());
  for (const auto &allocation : fragments)
    staging.emplace_back(allocation->transferLock);
  std::fill_n(static_cast<uint32_t *>(ptr), count, value);
  for (const auto &allocation : fragments) {
    const auto base = reinterpret_cast<uintptr_t>(allocation->base);
    const auto begin = std::max(base, range.base);
    const auto end = std::min(base + allocation->size, range.end());
    if (const auto status = upload(runtime, allocation, begin - base, end - begin); status != HSA_STATUS_SUCCESS) return status;
  }
  return HSA_STATUS_SUCCESS;
}

extern "C" hsa_status_t hsa_amd_memory_async_copy(void *dst, hsa_agent_t dstAgent, const void *src, hsa_agent_t srcAgent, size_t size,
                                                  uint32_t dependencyCount, const hsa_signal_t *dependencies, hsa_signal_t completion) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!validAgent(dstAgent) || !validAgent(srcAgent) || completion.handle == 0 || (dependencyCount != 0 && !dependencies)
      || (size != 0 && (!dst || !src)))
    return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  for (uint32_t index = 0; index < dependencyCount; ++index)
    waitSignal(dependencies[index], HSA_SIGNAL_CONDITION_LT, 1, UINT64_MAX);
  AllocationRef destination;
  AllocationRef sourceAllocation;
  bool sourceRegistered = false;
  {
    std::scoped_lock const guard(runtime.lock);
    sourceAllocation = findAllocation(runtime, src, size);
    destination = findAllocation(runtime, dst, size);
    sourceRegistered = sourceAllocation || runtime.registrations.find(reinterpret_cast<uintptr_t>(src), size);
    if (size != 0 && !sourceRegistered && !destination && !runtime.registrations.find(reinterpret_cast<uintptr_t>(dst), size))
      return HSA_STATUS_ERROR_INVALID_ALLOCATION;
    if (!findSignal(runtime, completion)) return HSA_STATUS_ERROR_INVALID_SIGNAL;
  }
  if (traceMemory())
    std::fprintf(stderr, "Gemstone HSA async copy dst=%p src=%p size=%zu dst_alloc=%llu src_alloc=%llu dst_agent=%llu src_agent=%llu\n",
                 dst, src, size, static_cast<unsigned long long>(destination ? destination->id : 0),
                 static_cast<unsigned long long>(sourceAllocation ? sourceAllocation->id : 0),
                 static_cast<unsigned long long>(dstAgent.handle), static_cast<unsigned long long>(srcAgent.handle));
  // A device-to-host copy may be submitted while an earlier dispatch is still
  // executing. The queue's read index advances only after its writes have
  // been mirrored into native storage.
  if (size != 0 && validGpu(srcAgent) && sourceRegistered && !awaitQueuedDispatches(runtime)) return HSA_STATUS_ERROR;
  const auto copied = hsa_memory_copy(dst, src, size);
  if (copied != HSA_STATUS_SUCCESS) return copied;
  return completeSignal(completion) == 0 ? HSA_STATUS_SUCCESS : HSA_STATUS_ERROR_INVALID_SIGNAL;
}

extern "C" hsa_status_t hsa_amd_memory_copy_engine_status(hsa_agent_t dstAgent, hsa_agent_t srcAgent, uint32_t *engineIdsMask) {
  const auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!validAgent(dstAgent) || !validAgent(srcAgent)) return HSA_STATUS_ERROR_INVALID_AGENT;
  if (!engineIdsMask) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  // One software copy engine, implemented by memory_async_copy_on_engine.
  *engineIdsMask = HSA_AMD_SDMA_ENGINE_0;
  return HSA_STATUS_SUCCESS;
}

extern "C" hsa_status_t hsa_amd_memory_get_preferred_copy_engine(hsa_agent_t dstAgent, hsa_agent_t srcAgent, uint32_t *recommendedIdsMask) {
  return hsa_amd_memory_copy_engine_status(dstAgent, srcAgent, recommendedIdsMask);
}

extern "C" hsa_status_t hsa_amd_memory_async_copy_on_engine(void *dst, hsa_agent_t dstAgent, const void *src, hsa_agent_t srcAgent,
                                                            size_t size, uint32_t dependencyCount, const hsa_signal_t *dependencies,
                                                            hsa_signal_t completion, hsa_amd_sdma_engine_id_t, bool) {
  return hsa_amd_memory_async_copy(dst, dstAgent, src, srcAgent, size, dependencyCount, dependencies, completion);
}

extern "C" hsa_status_t hsa_amd_agent_memory_pool_get_info(hsa_agent_t agent, hsa_amd_memory_pool_t pool,
                                                           hsa_amd_agent_memory_pool_info_t attribute, void *value) {
  const auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!validAgent(agent) || !validPool(pool)) return HSA_STATUS_ERROR_INVALID_AGENT;
  if (!value) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  const bool peer = validGpu(agent) && handleKind(pool.handle) == GpuPool && handleOrdinal(pool.handle) != handleOrdinal(agent.handle);
  switch (attribute) {
    case HSA_AMD_AGENT_MEMORY_POOL_INFO_ACCESS:
      if (handleKind(pool.handle) == GroupPool && (!validGpu(agent) || handleOrdinal(pool.handle) != handleOrdinal(agent.handle)))
        return copyStatus(value, HSA_AMD_MEMORY_POOL_ACCESS_NEVER_ALLOWED);
      return copyStatus(value, peer ? HSA_AMD_MEMORY_POOL_ACCESS_DISALLOWED_BY_DEFAULT : HSA_AMD_MEMORY_POOL_ACCESS_ALLOWED_BY_DEFAULT);
    case HSA_AMD_AGENT_MEMORY_POOL_INFO_NUM_LINK_HOPS: return copyStatus(value, uint32_t(peer ? 1 : 0));
    default: return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  }
}

extern "C" hsa_status_t hsa_amd_memory_lock(void *hostPtr, size_t size, hsa_agent_t *agents, int numAgent, void **agentPtr) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!hostPtr || size == 0 || !agentPtr || numAgent < 0 || (numAgent == 0 && agents) || (numAgent != 0 && !agents))
    return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  for (int index = 0; index < numAgent; ++index)
    if (!validAgent(agents[index])) return HSA_STATUS_ERROR_INVALID_AGENT;
  const auto status = registerHostView(runtime, hostPtr, size, true);
  if (status != HSA_STATUS_SUCCESS) return status;
  *agentPtr = hostPtr;
  return HSA_STATUS_SUCCESS;
}

extern "C" hsa_status_t hsa_amd_memory_lock_to_pool(void *hostPtr, size_t size, hsa_agent_t *agents, int numAgent,
                                                    hsa_amd_memory_pool_t pool, uint32_t flags, void **agentPtr) {
  if (!validPool(pool) || pool.handle != CpuPool) return static_cast<hsa_status_t>(HSA_STATUS_ERROR_INVALID_MEMORY_POOL);
  if (flags != 0) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  return hsa_amd_memory_lock(hostPtr, size, agents, numAgent, agentPtr);
}

extern "C" hsa_status_t hsa_amd_memory_unlock(void *hostPtr) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  return releaseHostView(runtime, hostPtr, 0);
}

extern "C" hsa_status_t hsa_amd_pointer_info(const void *ptr, hsa_amd_pointer_info_t *info, void *(*alloc)(size_t),
                                             uint32_t *numAgentsAccessible, hsa_agent_t **accessible) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!ptr || !info) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  const uint32_t requestedSize = info->size;
  if (requestedSize == 0) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  AllocationRef allocation;
  uint32_t accessMask = 0;
  std::optional<gemstone::MemoryRegistrations::View> view;
  {
    std::scoped_lock const guard(runtime.lock);
    allocation = findAllocation(runtime, ptr);
    if (allocation) accessMask = allocation->accessMask;
    if (const auto *const found = runtime.registrations.find(reinterpret_cast<uintptr_t>(ptr))) view = *found;
    if (allocation && !allocation->owned && !view) allocation.reset();
  }
  const uint32_t supportedSize = static_cast<uint32_t>(sizeof(hsa_amd_pointer_info_t));
  std::memset(info, 0, std::min<uint32_t>(requestedSize, supportedSize));
  info->size = std::min<uint32_t>(requestedSize, supportedSize);
  if (!allocation) {
    info->type = HSA_EXT_POINTER_TYPE_UNKNOWN;
    return HSA_STATUS_SUCCESS;
  }
  info->type = allocation->owned ? HSA_EXT_POINTER_TYPE_HSA : HSA_EXT_POINTER_TYPE_LOCKED;
  if (allocation->imported) info->type = HSA_EXT_POINTER_TYPE_IPC;
  info->agentBaseAddress = view ? reinterpret_cast<void *>(view->range.base) : allocation->start;
  info->hostBaseAddress = info->agentBaseAddress;
  info->sizeInBytes =
      view ? view->range.size
           : allocation->size - static_cast<size_t>(static_cast<uint8_t *>(allocation->start) - static_cast<uint8_t *>(allocation->base));
  info->agentOwner = hsa_agent_t{allocation->pool == GpuPool ? deviceHandle(GpuAgent, allocation->device) : CpuAgent};
  info->global_flags = HSA_AMD_MEMORY_POOL_GLOBAL_FLAG_FINE_GRAINED;
  info->registered = true;
  std::vector<hsa_agent_t> reachable{hsa_agent_t{CpuAgent}};
  for (uint32_t ordinal = 0; ordinal < gpuCount(); ++ordinal)
    if (allocation->pool == CpuPool || (accessMask & (1U << ordinal)) != 0)
      reachable.push_back(hsa_agent_t{deviceHandle(GpuAgent, ordinal)});
  if (numAgentsAccessible) *numAgentsAccessible = static_cast<uint32_t>(reachable.size());
  if (accessible) {
    if (!alloc) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
    auto *agents = static_cast<hsa_agent_t *>(alloc(reachable.size() * sizeof(hsa_agent_t)));
    if (!agents) return HSA_STATUS_ERROR_OUT_OF_RESOURCES;
    std::copy(reachable.begin(), reachable.end(), agents);
    *accessible = agents;
  }
  return HSA_STATUS_SUCCESS;
}

extern "C" hsa_status_t hsa_amd_profiling_set_profiler_enabled(hsa_queue_t *queue, int) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!queue) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  std::scoped_lock const guard(runtime.lock);
  return runtime.queues.count(queue) == 1 ? HSA_STATUS_SUCCESS : HSA_STATUS_ERROR_INVALID_QUEUE;
}

extern "C" hsa_status_t hsa_amd_profiling_async_copy_enable(bool) {
  const auto &runtime = state();
  return requireInitialised(runtime);
}

extern "C" hsa_status_t hsa_amd_profiling_get_dispatch_time(hsa_agent_t agent, hsa_signal_t signal,
                                                            hsa_amd_profiling_dispatch_time_t *time) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!validAgent(agent)) return HSA_STATUS_ERROR_INVALID_AGENT;
  if (!time) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  std::scoped_lock const guard(runtime.lock);
  if (!findSignal(runtime, signal)) return HSA_STATUS_ERROR_INVALID_SIGNAL;
  time->start = 0;
  time->end = 0;
  return HSA_STATUS_SUCCESS;
}

extern "C" hsa_status_t hsa_amd_profiling_get_async_copy_time(hsa_signal_t signal, hsa_amd_profiling_async_copy_time_t *time) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!time) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  std::scoped_lock const guard(runtime.lock);
  if (!findSignal(runtime, signal)) return HSA_STATUS_ERROR_INVALID_SIGNAL;
  time->start = 0;
  time->end = 0;
  return HSA_STATUS_SUCCESS;
}

extern "C" hsa_status_t hsa_amd_svm_attributes_set(void *ptr, size_t size, hsa_amd_svm_attribute_pair_t *, size_t) {
  const auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!ptr || size == 0) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  return HSA_STATUS_SUCCESS;
}

extern "C" hsa_status_t hsa_amd_register_system_event_handler(hsa_amd_system_event_callback_t callback, void *data) {
  auto &runtime = state();
  if (const auto status = requireInitialised(runtime); status != HSA_STATUS_SUCCESS) return status;
  if (!callback) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  std::scoped_lock const guard(runtime.lock);
  runtime.systemEventHandlers.emplace_back(callback, data);
  return HSA_STATUS_SUCCESS;
}

// Images are linear, as the VM and the HIP provider lay them out: a 256-byte aligned base, 256-byte aligned rows and
// slices one after another. An image object is its descriptor followed by the channel type, channel order and width,
// which the device libraries read back as ROCr places them; samplers are not provided.
namespace {

namespace images = gemstone::hsa::images;

struct Image {
  void *data = nullptr;
  images::Format format{};
  hsa_ext_image_geometry_t geometry{};
  size_t width = 0, height = 0, depth = 0, pitch = 0;
};

struct Images {
  std::mutex lock;
  std::unordered_map<uint64_t, Image> objects;
};

Images &imageObjects() {
  static Images objects;
  return objects;
}

std::optional<images::ImageType> imageType(hsa_ext_image_geometry_t geometry) {
  switch (geometry) {
    case HSA_EXT_IMAGE_GEOMETRY_1D: return images::ImageType::Line;
    case HSA_EXT_IMAGE_GEOMETRY_2D: return images::ImageType::Plane;
    case HSA_EXT_IMAGE_GEOMETRY_3D: return images::ImageType::Volume;
    case HSA_EXT_IMAGE_GEOMETRY_1DA: return images::ImageType::Lines;
    case HSA_EXT_IMAGE_GEOMETRY_2DA: return images::ImageType::Planes;
    default: return std::nullopt;
  }
}

/** The image a descriptor describes, without its data, or why the agent cannot hold it. */
hsa_status_t describe(hsa_agent_t agent, const hsa_ext_image_descriptor_t *descriptor, Image &image) {
  if (const auto status = requireInitialised(state()); status != HSA_STATUS_SUCCESS) return status;
  if (!validAgent(agent)) return HSA_STATUS_ERROR_INVALID_AGENT;
  if (!descriptor) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  const auto format = images::format(descriptor->format.channel_type, descriptor->format.channel_order);
  if (!validGpu(agent) || !format) return static_cast<hsa_status_t>(HSA_EXT_STATUS_ERROR_IMAGE_FORMAT_UNSUPPORTED);
  const bool buffer = descriptor->geometry == HSA_EXT_IMAGE_GEOMETRY_1DB;
  const auto type = imageType(descriptor->geometry);
  if ((!buffer && !type) || descriptor->width == 0) return static_cast<hsa_status_t>(HSA_EXT_STATUS_ERROR_IMAGE_SIZE_UNSUPPORTED);
  const bool layered = descriptor->geometry == HSA_EXT_IMAGE_GEOMETRY_1DA || descriptor->geometry == HSA_EXT_IMAGE_GEOMETRY_2DA;
  if (layered && descriptor->array_size == 0) return static_cast<hsa_status_t>(HSA_EXT_STATUS_ERROR_IMAGE_SIZE_UNSUPPORTED);
  image.format = *format;
  image.geometry = descriptor->geometry;
  image.width = descriptor->width;
  image.height = buffer || descriptor->geometry == HSA_EXT_IMAGE_GEOMETRY_1D || descriptor->geometry == HSA_EXT_IMAGE_GEOMETRY_1DA
                     ? 1
                     : std::max<size_t>(descriptor->height, 1);
  image.depth = 1;
  if (layered) image.depth = descriptor->array_size;
  else if (descriptor->geometry == HSA_EXT_IMAGE_GEOMETRY_3D) image.depth = std::max<size_t>(descriptor->depth, 1);
  image.pitch = buffer ? image.width * format->bytes : images::rowPitch(image.width, format->bytes);
  return HSA_STATUS_SUCCESS;
}

/** The bytes an image spans: its rows, or a buffer's elements. */
size_t imageBytes(const Image &image) {
  const auto type = imageType(image.geometry);
  if (!type) return image.pitch;
  return images::bytes(images::generation(gemstone::hsa::targetArch()), image.format, *type, image.width, image.height, image.depth, 1);
}

/** The descriptor words of an image object, then its channel type and order. */
std::array<uint32_t, 12> imageObject(const Image &image) {
  const auto generation = images::generation(gemstone::hsa::targetArch());
  std::array<uint32_t, 12> words{};
  if (const auto type = imageType(image.geometry)) {
    const auto descriptor = images::image(generation, reinterpret_cast<uint64_t>(image.data), image.format, *type, image.width,
                                          image.height, image.depth, image.pitch);
    std::copy(descriptor.begin(), descriptor.end(), words.begin());
  } else {
    const auto descriptor = images::buffer(generation, reinterpret_cast<uint64_t>(image.data), image.format, image.width);
    std::copy(descriptor.begin(), descriptor.end(), words.begin());
  }
  words[8] = image.format.channelType;
  words[9] = image.format.channelOrder;
  words[10] = static_cast<uint32_t>(image.width);
  return words;
}

std::optional<Image> findImage(hsa_ext_image_t image) {
  auto &objects = imageObjects();
  std::scoped_lock const guard(objects.lock);
  const auto found = objects.objects.find(image.handle);
  if (found == objects.objects.end()) return std::nullopt;
  return found->second;
}

/** The address of texel (`x`, `y`, `z`) of an image, `z` its slice or layer and `y` a 1D array's layer. */
unsigned char *texelAt(const Image &image, size_t x, size_t y, size_t z) {
  return static_cast<unsigned char *>(image.data) + (((z * image.height) + y) * image.pitch) + (x * image.format.bytes);
}

bool inside(const Image &image, const hsa_dim3_t &offset, const hsa_dim3_t &range) {
  const size_t rows = image.geometry == HSA_EXT_IMAGE_GEOMETRY_1DA ? image.depth : image.height;
  const size_t slices = image.geometry == HSA_EXT_IMAGE_GEOMETRY_1DA ? 1 : image.depth;
  return static_cast<size_t>(offset.x) + range.x <= image.width && static_cast<size_t>(offset.y) + range.y <= rows
         && static_cast<size_t>(offset.z) + range.z <= slices;
}

/** Copies the rows of `region` between an image and memory `rowPitch` and `slicePitch` apart, the image's when zero: into the
 * image from const memory, out of it otherwise.
 */
template <typename Byte>
hsa_status_t copyRegion(const Image &image, Byte *memory, size_t rowPitch, size_t slicePitch, const hsa_ext_image_region_t &region) {
  if (!inside(image, region.offset, region.range)) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  const size_t row = static_cast<size_t>(region.range.x) * image.format.bytes;
  const size_t rows = rowPitch != 0 ? rowPitch : row;
  auto *texels = texelAt(image, region.offset.x, region.offset.y, region.offset.z);
  const size_t texelSlice = image.pitch * image.height;
  const Pitched<Byte> other{.base = memory, .rowPitch = rows, .slicePitch = slicePitch != 0 ? slicePitch : rows * region.range.y};
  if constexpr (std::is_const_v<Byte>)
    return copyPitched(state(), {.base = texels, .rowPitch = image.pitch, .slicePitch = texelSlice}, other, row, region.range.y,
                       region.range.z);
  else
    return copyPitched(state(), other, {.base = texels, .rowPitch = image.pitch, .slicePitch = texelSlice}, row, region.range.y,
                       region.range.z);
}

/** Whether a linear layout's pitches are those the image takes: its own, or zero to take them. */
bool linearPitches(hsa_ext_image_data_layout_t layout, size_t rowPitch, size_t slicePitch, const Image &image) {
  return layout == HSA_EXT_IMAGE_DATA_LAYOUT_LINEAR && (rowPitch == 0 || rowPitch == image.pitch)
         && (slicePitch == 0 || slicePitch == image.pitch * image.height);
}

} // namespace

extern "C" hsa_status_t hsa_ext_image_get_capability(hsa_agent_t agent, hsa_ext_image_geometry_t geometry,
                                                     const hsa_ext_image_format_t *imageFormat, uint32_t *capabilityMask) {
  if (const auto status = requireInitialised(state()); status != HSA_STATUS_SUCCESS) return status;
  if (!validAgent(agent)) return HSA_STATUS_ERROR_INVALID_AGENT;
  if (!imageFormat || !capabilityMask) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  // CDNA3 (gfx94x, gfx95x) has no image instructions.
  const bool supported = validGpu(agent) && gemstone::hsa::deviceModel().imageInstructions
                         && images::format(imageFormat->channel_type, imageFormat->channel_order)
                         && (geometry == HSA_EXT_IMAGE_GEOMETRY_1DB || imageType(geometry));
  *capabilityMask = supported
                        ? HSA_EXT_IMAGE_CAPABILITY_READ_ONLY | HSA_EXT_IMAGE_CAPABILITY_WRITE_ONLY | HSA_EXT_IMAGE_CAPABILITY_READ_WRITE
                              | HSA_EXT_IMAGE_CAPABILITY_READ_MODIFY_WRITE | HSA_EXT_IMAGE_CAPABILITY_ACCESS_INVARIANT_DATA_LAYOUT
                        : HSA_EXT_IMAGE_CAPABILITY_NOT_SUPPORTED;
  return HSA_STATUS_SUCCESS;
}

extern "C" hsa_status_t hsa_ext_image_get_capability_with_layout(hsa_agent_t agent, hsa_ext_image_geometry_t geometry,
                                                                 const hsa_ext_image_format_t *imageFormat,
                                                                 hsa_ext_image_data_layout_t layout, uint32_t *capabilityMask) {
  if (layout != HSA_EXT_IMAGE_DATA_LAYOUT_LINEAR) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  const auto status = hsa_ext_image_get_capability(agent, geometry, imageFormat, capabilityMask);
  if (status == HSA_STATUS_SUCCESS) *capabilityMask &= ~uint32_t(HSA_EXT_IMAGE_CAPABILITY_ACCESS_INVARIANT_DATA_LAYOUT);
  return status;
}

extern "C" hsa_status_t hsa_ext_image_data_get_info(hsa_agent_t agent, const hsa_ext_image_descriptor_t *descriptor,
                                                    hsa_access_permission_t, hsa_ext_image_data_info_t *info) {
  Image image;
  if (const auto status = describe(agent, descriptor, image); status != HSA_STATUS_SUCCESS) return status;
  if (!info) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  info->size = imageBytes(image);
  info->alignment = images::RowAlignment;
  return HSA_STATUS_SUCCESS;
}

extern "C" hsa_status_t hsa_ext_image_data_get_info_with_layout(hsa_agent_t agent, const hsa_ext_image_descriptor_t *descriptor,
                                                                hsa_access_permission_t access, hsa_ext_image_data_layout_t layout,
                                                                size_t rowPitch, size_t slicePitch, hsa_ext_image_data_info_t *info) {
  Image image;
  if (const auto status = describe(agent, descriptor, image); status != HSA_STATUS_SUCCESS) return status;
  if (!linearPitches(layout, rowPitch, slicePitch, image)) return static_cast<hsa_status_t>(HSA_EXT_STATUS_ERROR_IMAGE_PITCH_UNSUPPORTED);
  return hsa_ext_image_data_get_info(agent, descriptor, access, info);
}

extern "C" hsa_status_t hsa_ext_image_create(hsa_agent_t agent, const hsa_ext_image_descriptor_t *descriptor, const void *imageData,
                                             hsa_access_permission_t access, hsa_ext_image_t *image) {
  traceApiCall("hsa_ext_image_create", agent.handle, access);
  Image created;
  if (const auto status = describe(agent, descriptor, created); status != HSA_STATUS_SUCCESS) return status;
  if (!imageData || !image || reinterpret_cast<uintptr_t>(imageData) % images::RowAlignment != 0) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  created.data = gemstone::apiAddress(imageData);
  const auto words = imageObject(created);
  void *object = nullptr;
  if (const auto status = allocate(state(), GpuPool, sizeof(words), &object, true, handleOrdinal(agent.handle));
      status != HSA_STATUS_SUCCESS)
    return status;
  if (const auto status = hsa_memory_copy(object, words.data(), sizeof(words)); status != HSA_STATUS_SUCCESS) {
    (void)freeAllocation(state(), object, true);
    return status;
  }
  auto &objects = imageObjects();
  std::scoped_lock const guard(objects.lock);
  objects.objects.emplace(reinterpret_cast<uint64_t>(object), created);
  image->handle = reinterpret_cast<uint64_t>(object);
  return HSA_STATUS_SUCCESS;
}

extern "C" hsa_status_t hsa_ext_image_create_with_layout(hsa_agent_t agent, const hsa_ext_image_descriptor_t *descriptor,
                                                         const void *imageData, hsa_access_permission_t access,
                                                         hsa_ext_image_data_layout_t layout, size_t rowPitch, size_t slicePitch,
                                                         hsa_ext_image_t *image) {
  Image described;
  if (const auto status = describe(agent, descriptor, described); status != HSA_STATUS_SUCCESS) return status;
  if (!linearPitches(layout, rowPitch, slicePitch, described))
    return static_cast<hsa_status_t>(HSA_EXT_STATUS_ERROR_IMAGE_PITCH_UNSUPPORTED);
  return hsa_ext_image_create(agent, descriptor, imageData, access, image);
}

extern "C" hsa_status_t hsa_ext_image_destroy(hsa_agent_t agent, hsa_ext_image_t image) {
  if (const auto status = requireInitialised(state()); status != HSA_STATUS_SUCCESS) return status;
  if (!validAgent(agent)) return HSA_STATUS_ERROR_INVALID_AGENT;
  {
    auto &objects = imageObjects();
    std::scoped_lock const guard(objects.lock);
    if (objects.objects.erase(image.handle) == 0) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  }
  return freeAllocation(state(), reinterpret_cast<void *>(image.handle), true);
}

extern "C" hsa_status_t hsa_ext_image_import(hsa_agent_t agent, const void *sourceMemory, size_t sourceRowPitch, size_t sourceSlicePitch,
                                             hsa_ext_image_t destination, const hsa_ext_image_region_t *region) {
  if (const auto status = requireInitialised(state()); status != HSA_STATUS_SUCCESS) return status;
  if (!validAgent(agent)) return HSA_STATUS_ERROR_INVALID_AGENT;
  const auto image = findImage(destination);
  if (!image || !sourceMemory || !region) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  return copyRegion(*image, static_cast<const unsigned char *>(sourceMemory), sourceRowPitch, sourceSlicePitch, *region);
}

extern "C" hsa_status_t hsa_ext_image_export(hsa_agent_t agent, hsa_ext_image_t source, void *destinationMemory, size_t destinationRowPitch,
                                             size_t destinationSlicePitch, const hsa_ext_image_region_t *region) {
  if (const auto status = requireInitialised(state()); status != HSA_STATUS_SUCCESS) return status;
  if (!validAgent(agent)) return HSA_STATUS_ERROR_INVALID_AGENT;
  const auto image = findImage(source);
  if (!image || !destinationMemory || !region) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  return copyRegion(*image, static_cast<unsigned char *>(destinationMemory), destinationRowPitch, destinationSlicePitch, *region);
}

extern "C" hsa_status_t hsa_ext_image_copy(hsa_agent_t agent, hsa_ext_image_t source, const hsa_dim3_t *sourceOffset,
                                           hsa_ext_image_t destination, const hsa_dim3_t *destinationOffset, const hsa_dim3_t *range) {
  if (const auto status = requireInitialised(state()); status != HSA_STATUS_SUCCESS) return status;
  if (!validAgent(agent)) return HSA_STATUS_ERROR_INVALID_AGENT;
  const auto from = findImage(source);
  const auto to = findImage(destination);
  if (!from || !to || !sourceOffset || !destinationOffset || !range || from->format.bytes != to->format.bytes
      || !inside(*from, *sourceOffset, *range) || !inside(*to, *destinationOffset, *range))
    return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  return copyPitched(state(),
                     {.base = texelAt(*to, destinationOffset->x, destinationOffset->y, destinationOffset->z),
                      .rowPitch = to->pitch,
                      .slicePitch = to->pitch * to->height},
                     {.base = texelAt(*from, sourceOffset->x, sourceOffset->y, sourceOffset->z),
                      .rowPitch = from->pitch,
                      .slicePitch = from->pitch * from->height},
                     size_t(range->x) * from->format.bytes, range->y, range->z);
}

extern "C" hsa_status_t hsa_ext_image_clear(hsa_agent_t agent, hsa_ext_image_t image, const void *data,
                                            const hsa_ext_image_region_t *region) {
  if (const auto status = requireInitialised(state()); status != HSA_STATUS_SUCCESS) return status;
  if (!validAgent(agent)) return HSA_STATUS_ERROR_INVALID_AGENT;
  const auto found = findImage(image);
  if (!found || !data || !region) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  std::array<uint32_t, 4> components{};
  std::memcpy(components.data(), data, sizeof(components));
  const auto texel = images::texel(found->format, components);
  std::vector<unsigned char> row(size_t(region->range.x) * found->format.bytes);
  for (size_t x = 0; x < region->range.x; ++x)
    std::memcpy(row.data() + (x * found->format.bytes), texel.data(), found->format.bytes);
  if (!inside(*found, region->offset, region->range)) return HSA_STATUS_ERROR_INVALID_ARGUMENT;
  return copyPitched(state(),
                     {.base = texelAt(*found, region->offset.x, region->offset.y, region->offset.z),
                      .rowPitch = found->pitch,
                      .slicePitch = found->pitch * found->height},
                     {.base = row.data(), .rowPitch = 0, .slicePitch = 0}, row.size(), region->range.y, region->range.z);
}

namespace gemstone::hsa {

size_t deviceHeapLimit() {
  auto &runtime = state();
  std::scoped_lock const guard(runtime.deviceHeapMutex);
  return runtime.deviceHeapLimit;
}

void setDeviceHeapLimit(size_t limit) {
  auto &runtime = state();
  std::scoped_lock const guard(runtime.deviceHeapMutex);
  runtime.deviceHeapLimit = limit;
}

std::optional<gemstone::DeviceLedger::Charge> holdDeviceMemory(uint32_t device, uint64_t bytes) {
  return state().ledger.tryHold(device, bytes, deviceMemoryBytes());
}

void *hostcallBuffer() {
  auto &runtime = state();
  std::scoped_lock const guard(runtime.hostcallMutex);
  if (runtime.hostcall) return runtime.hostcall;
  void *region = nullptr;
  if (allocate(runtime, GpuPool, hostcallLayout().bytes, &region, true) != HSA_STATUS_SUCCESS) return nullptr;
  const auto image = hostcallImage(reinterpret_cast<uint64_t>(region));
  if (hsa_memory_copy(region, image.data(), image.size()) != HSA_STATUS_SUCCESS) {
    freeAllocation(runtime, region, true);
    return nullptr;
  }
  if (!shareWithAllDevices(runtime, region)) {
    freeAllocation(runtime, region, true);
    return nullptr;
  }
  runtime.hostcall = region;
  return region;
}

} // namespace gemstone::hsa
