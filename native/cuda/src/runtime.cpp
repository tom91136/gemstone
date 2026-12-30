#include <cstddef>
#include <exception>
#include <system_error>

#include "gemstone/environment.hpp"
#include "gemstone/vector.hpp"
#include "gemstone_target_memory.hpp"

// Declares the legacy and per-thread-stream spellings this library defines next to the current entry points.
#define __CUDA_API_VERSION_INTERNAL 1

#include <algorithm>
#include <any>
#include <array>
#include <atomic>
#include <bit>
#include <cctype>
#include <charconv>
#include <chrono>
#include <cstddef>
#include <cstdint>
#include <cstdio>
#include <cstring>
#include <ctime>
#include <deque>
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
#include <random>
#include <set>
#include <string>
#include <string_view>
#include <thread>
#include <tuple>
#include <type_traits>
#include <utility>
#include <vector>

#include <elf.h>
#include <pthread.h>

#include <aspartame/array.hpp>
#include <aspartame/optional.hpp>
#include <aspartame/string_view.hpp>
#include <aspartame/vector.hpp>
#include <aspartame/view.hpp>
#include <cuda.h>
#include <cuda_runtime_api.h>

#include "gemstone_cuda_entry_points.hpp"
#include "gemstone_cuda_guards.hpp"
#include "gemstone_device_presets.hpp"
#include "gemstone_execution_rpc.hpp"
#include "gemstone_target_limits.hpp"
#include "gemstone_texture_layout.hpp"
#include <gemstone/bytes.hpp>
#include <gemstone/command_queue.hpp>
#include <gemstone/cudart_handshake.hpp>
#include <gemstone/device_identity.hpp>
#include <gemstone/devices.hpp>
#include <gemstone/elf.hpp>
#include <gemstone/export.h>
#include <gemstone/graph.hpp>
#include <gemstone/lz4.hpp>
#include <gemstone/memory.hpp>
#include <gemstone/platform.hpp>
#include <gemstone/shared_handle.hpp>
#include <gemstone/trace.hpp>
#include <gemstone/virtual_memory.hpp>
#include <gemstone/zstd.hpp>
#include <gemstone_cuda_error_texts.hpp>

#include "client.hpp"
#include "completion.hpp"
#include "cupti/gemstone_cupti_callbacks.hpp"
#include "transfer.hpp"
#include <environment_keys.hpp>

extern "C" GEMSTONE_INTERNAL_API CUresult gemstone_cuda_unsupported_driver();

using namespace aspartame;
using namespace gemstone::execution;
namespace cupti = gemstone::cuda::cupti;
using gemstone::readNative;

struct CUlogsCallbackEntry_st {
  CUlogsCallback callback;
  void *data;
};

namespace {
struct PendingManagedGlobal {
  const char *name;
  size_t size;
  void **hostPointerAddress;
};
} // namespace

extern "C" CUresult moduleGlobal(CUdeviceptr *pointer, size_t *bytes, CUmodule module, const char *name,
                                 const std::vector<PendingManagedGlobal> *managedGlobals);

extern "C" void releaseExternalResources(CUcontext context);
extern "C" bool releaseExternalBuffer(CUdeviceptr pointer);
extern "C" bool ownsExternalBuffer(CUdeviceptr pointer);
extern "C" bool virtualMappingAccess(CUdeviceptr pointer, uint32_t *access);

namespace {

constexpr size_t MaximumImageSize = size_t{64} * 1024 * 1024;
// CUDA 11's library can register compressed catalogues containing a valid 75 MB sm_90 image
// while running on an older target; inspect those entries without passing them through RPC.
constexpr size_t MaximumCubinValidationSize = size_t{128} * 1024 * 1024;
constexpr size_t ContextCapacity = 64;
constexpr uint64_t ContextMemoryBytes = uint64_t{120} << 20;
constexpr uint32_t FatbinMagic = 0xba55ed50;
constexpr int FatbinWrapperMagic = 0x466243b1;
constexpr uintptr_t DefaultMemoryPool = 0x300000000;
// cuda.h spells these handles as C-style casts of integers
const auto LegacyStream = reinterpret_cast<CUstream>(uintptr_t{0x1});
const auto PerThreadStream = reinterpret_cast<CUstream>(uintptr_t{0x2});
const auto LaunchParamBufferPointer = reinterpret_cast<void *>(uintptr_t{0x1});
const auto LaunchParamBufferSize = reinterpret_cast<void *>(uintptr_t{0x2});

// The emulator exposes one synthetic device. These are the limits it enforces;
// both the attribute and property queries read from this one definition so the
// two views cannot drift apart.
namespace device_limits {
constexpr int32_t MaxThreadsPerBlock = 1024;
constexpr int32_t MaxBlockDimX = 1024;
constexpr int32_t MaxBlockDimY = 1024;
constexpr int32_t MaxBlockDimZ = 64;
constexpr int32_t MaxGridDimX = std::numeric_limits<int32_t>::max();
constexpr int32_t MaxGridDimY = 65535;
constexpr int32_t MaxGridDimZ = 65535;
constexpr int32_t MaxPitch = std::numeric_limits<int32_t>::max();
constexpr int32_t MaxSharedMemoryPerBlock = 49152;
constexpr int32_t TotalConstantMemory = 65536;
constexpr int32_t WarpSize = 32;
constexpr int32_t MaxRegistersPerBlock = 65536;
constexpr int32_t MaxRegistersPerMultiprocessor = 65536;
// This is virtual launch capacity, independent of CPU worker count. Libraries
// use it to size launch grids; a one-SM device also falls outside some host-side
// launch heuristics' supported configurations. Workgroups still run through the generic scheduler.
constexpr int32_t GlobalMemoryBusWidth = 128;
constexpr int32_t L2CacheSize = 4194304;
constexpr int32_t MaxPersistingL2CacheSize = L2CacheSize;
constexpr size_t PersistingL2CacheGranularity = size_t{2} << 20;
constexpr size_t MinDevicePendingLaunchCount = 32;
constexpr size_t MaxDevicePendingLaunchCount = 599186;
constexpr int32_t MaxAccessPolicyWindowSize = 4096;
constexpr int32_t TextureAlignment = 256;
constexpr int32_t TexturePitchAlignment = 32;
constexpr int32_t SurfaceAlignment = 256;
constexpr int32_t SingleToDoublePrecisionPerfRatio = 32;
constexpr int32_t AsyncEngineCount = 2;
constexpr int32_t MaxTexture1DWidth = 131072;
constexpr int32_t MaxTexture2DWidth = 131072;
constexpr int32_t MaxTexture2DHeight = 65536;
constexpr int32_t MaxTexture3DWidth = 16384;
constexpr int32_t MaxTexture3DHeight = 16384;
constexpr int32_t MaxTexture3DDepth = 16384;
constexpr int32_t MaxTexture2DLayeredWidth = 32768;
constexpr int32_t MaxTexture2DLayeredHeight = 32768;
constexpr int32_t MaxTexture2DLayeredLayers = 2048;
constexpr int32_t MaxTexture1DLayeredWidth = 32768;
constexpr int32_t MaxTexture1DLayeredLayers = 2048;
constexpr int32_t MaxTexture2DGatherWidth = 32768;
constexpr int32_t MaxTexture2DGatherHeight = 32768;
constexpr int32_t MaxTextureCubemapWidth = 32768;
constexpr int32_t MaxTextureCubemapLayeredWidth = 32768;
constexpr int32_t MaxTextureCubemapLayeredLayers = 2048;
constexpr int32_t MaxTexture1DLinearWidth = 134217728;
constexpr int32_t MaxTexture2DLinearWidth = 131072;
constexpr int32_t MaxTexture2DLinearHeight = 65536;
constexpr int32_t MaxTexture2DLinearPitch = std::numeric_limits<int32_t>::max();
constexpr int32_t MaxTexture2DMipmappedWidth = 32768;
constexpr int32_t MaxTexture2DMipmappedHeight = 32768;
constexpr int32_t MaxTexture1DMipmappedWidth = 32768;
constexpr int32_t MaxSurface1DWidth = 16384;
constexpr int32_t MaxSurface2DWidth = 16384;
constexpr int32_t MaxSurface2DHeight = 16384;
constexpr int32_t MaxSurface3DWidth = 16384;
constexpr int32_t MaxSurface3DHeight = 16384;
constexpr int32_t MaxSurface3DDepth = 16384;
constexpr int32_t MaxSurface1DLayeredWidth = 16384;
constexpr int32_t MaxSurface1DLayeredLayers = 2048;
constexpr int32_t MaxSurface2DLayeredWidth = 16384;
constexpr int32_t MaxSurface2DLayeredHeight = 16384;
constexpr int32_t MaxSurface2DLayeredLayers = 2048;
constexpr int32_t MaxSurfaceCubemapWidth = 32768;
constexpr int32_t MaxSurfaceCubemapLayeredWidth = 32768;
constexpr int32_t MaxSurfaceCubemapLayeredLayers = 2048;
} // namespace device_limits

// Driver and runtime status enumerations share their numeric values.
cudaError_t runtimeStatus(CUresult status) { return static_cast<cudaError_t>(status); }
CUresult driverStatus(cudaError_t status) { return static_cast<CUresult>(status); }
// A launch configuration the runtime API reports as cudaErrorInvalidConfiguration and the driver API as an invalid value.
constexpr auto InvalidConfiguration = static_cast<CUresult>(cudaErrorInvalidConfiguration);

CUresult driverLaunchStatus(CUresult status) { return status == InvalidConfiguration ? CUDA_ERROR_INVALID_VALUE : status; }

// These leave the context unusable: every later call reports the first one until the process exits.
bool stickyStatus(CUresult status) {
  switch (status) {
    case CUDA_ERROR_ILLEGAL_ADDRESS:
    case CUDA_ERROR_MISALIGNED_ADDRESS:
    case CUDA_ERROR_ILLEGAL_INSTRUCTION:
    case CUDA_ERROR_ASSERT:
    case CUDA_ERROR_LAUNCH_FAILED:
    case CUDA_ERROR_LAUNCH_TIMEOUT: return true;
    default: return false;
  }
}

std::atomic<CUresult> stickyError{CUDA_SUCCESS};

CUresult latchStatus(CUresult status) {
  if (stickyStatus(status)) {
    auto expected = CUDA_SUCCESS;
    stickyError.compare_exchange_strong(expected, status);
  }
  return status;
}

CUresult queueStatus(int32_t status) {
  const auto latched = stickyError.load();
  return latched != CUDA_SUCCESS ? latched : latchStatus(static_cast<CUresult>(status));
}

// The status a failed program load, kernel lookup or dispatch reports; `otherwise` covers failures with no closer code.
CUresult failureStatus(gemstone::execution::FailureKind kind, ProgramEncoding encoding, CUresult otherwise) {
  using gemstone::execution::FailureKind;
  switch (kind) {
    case FailureKind::InvalidRequest:
    case FailureKind::InvalidConfiguration: return CUDA_ERROR_INVALID_VALUE;
    case FailureKind::NotFound: return CUDA_ERROR_NOT_FOUND;
    case FailureKind::Unsupported: return CUDA_ERROR_NOT_SUPPORTED;
    case FailureKind::InvalidProgram: return encoding == ProgramEncoding::PTXText ? CUDA_ERROR_INVALID_PTX : CUDA_ERROR_INVALID_IMAGE;
    case FailureKind::OutOfResources: return CUDA_ERROR_LAUNCH_OUT_OF_RESOURCES;
    case FailureKind::IllegalAddress: return CUDA_ERROR_ILLEGAL_ADDRESS;
    case FailureKind::MisalignedAddress: return CUDA_ERROR_MISALIGNED_ADDRESS;
    case FailureKind::IllegalInstruction: return CUDA_ERROR_ILLEGAL_INSTRUCTION;
    case FailureKind::Trapped: return CUDA_ERROR_LAUNCH_FAILED;
    case FailureKind::AssertionFailed: return CUDA_ERROR_ASSERT;
    case FailureKind::TimedOut: return CUDA_ERROR_LAUNCH_TIMEOUT;
    case FailureKind::Failed:
    case FailureKind::Transport: return otherwise;
  }
  return otherwise;
}

std::atomic<bool> executionShuttingDown{false};
std::atomic<bool> driverInitialised{false};
gemstone::CommandQueue &commands();

CUresult waitCommands() { return executionShuttingDown.load() ? CUDA_ERROR_DEINITIALIZED : queueStatus(commands().waitAll()); }

using gemstone::graph::Kind;
using gemstone::graph::Outcome;

gemstone::graph::Captures<CUstream, CUevent> captures;
thread_local CUstreamCaptureMode threadCaptureMode = CU_STREAM_CAPTURE_MODE_GLOBAL;

gemstone::graph::UserObjects<CUuserObject, CUhostFn> &userObjects() {
  static auto *const value = new gemstone::graph::UserObjects<CUuserObject, CUhostFn>();
  return *value;
}

CUresult unlessCaptureProhibits() {
  return captures.prohibit(static_cast<gemstone::graph::CaptureMode>(threadCaptureMode)) ? CUDA_ERROR_STREAM_CAPTURE_UNSUPPORTED
                                                                                         : CUDA_SUCCESS;
}

CUresult unlessCaptureObserved(const std::vector<CUstream> &streams) {
  const auto prohibited = unlessCaptureProhibits();
  return captures.invalidate(streams) ? CUDA_ERROR_STREAM_CAPTURE_UNSUPPORTED : prohibited;
}

CUresult graphResult(Outcome outcome) {
  switch (outcome) {
    case Outcome::Ok: return CUDA_SUCCESS;
    case Outcome::InvalidValue: return CUDA_ERROR_INVALID_VALUE;
    case Outcome::InvalidHandle: return CUDA_ERROR_INVALID_HANDLE;
    case Outcome::Unsupported: return CUDA_ERROR_STREAM_CAPTURE_UNSUPPORTED;
    case Outcome::Isolation: return CUDA_ERROR_STREAM_CAPTURE_ISOLATION;
    case Outcome::Unmatched: return CUDA_ERROR_STREAM_CAPTURE_UNMATCHED;
    case Outcome::TopologyChanged: return CUDA_ERROR_GRAPH_EXEC_UPDATE_FAILURE;
    case Outcome::Invalidated: return CUDA_ERROR_STREAM_CAPTURE_INVALIDATED;
    case Outcome::NotCapturing: return CUDA_ERROR_ILLEGAL_STATE;
    case Outcome::Unjoined: return CUDA_ERROR_STREAM_CAPTURE_UNJOINED;
    case Outcome::CapturedEvent: return CUDA_ERROR_CAPTURED_EVENT;
  }
  return CUDA_ERROR_UNKNOWN;
}

void registerPerThreadStream(CUstream stream);

std::optional<CUresult> droppedStream(CUstream stream);
CUresult unloadModule(CUmodule module);
CUcontext activeContext();

std::mutex legacyMutex;
std::map<CUcontext, CUstream> legacyStreams;

CUstream legacyStreamOf(CUcontext context) {
  if (!context) return nullptr;
  std::scoped_lock const lock{legacyMutex};
  auto &stream = legacyStreams[context];
  if (!stream) stream = static_cast<CUstream>(commands().createLegacy());
  return stream;
}

CUstream commandKey(CUstream stream, CUcontext context) { return stream && stream != CU_STREAM_LEGACY ? stream : legacyStreamOf(context); }

void *createStreamIn(CUcontext context, bool nonblocking) { return commands().createStream(nonblocking, legacyStreamOf(context)); }

CUresult enqueueCommand(CUstream stream, Kind kind, std::function<int32_t()> work, std::any parameters = {}) {
  if (const auto dropped = droppedStream(stream)) return *dropped;
  if (gemstone::graph::divert(work) || captures.record(stream, kind, work, std::move(parameters))) return CUDA_SUCCESS;
  if (const auto latched = stickyError.load(); latched != CUDA_SUCCESS) return latched;
  registerPerThreadStream(stream);
  try {
    commands().submit(commandKey(stream, activeContext()), std::move(work));
    return CUDA_SUCCESS;
  } catch (...) {
    return CUDA_ERROR_UNKNOWN;
  }
}

std::optional<int> parsePtxTarget(std::string_view target) { return gemstone::device_identity::targetVersion(target); }

std::optional<std::string> ptxTargetError(std::string_view ptx) {
  const auto at = ptx.find(".target");
  if (at == std::string_view::npos) return std::nullopt;
  const auto begin = ptx.find_first_not_of(" \t", at + sizeof(".target") - 1);
  if (begin == std::string_view::npos) return std::nullopt;
  const auto end = ptx.find_first_of(" \t\r\n,", begin);
  const auto name = ptx.substr(begin, end == std::string_view::npos ? end : end - begin);
  const auto version = parsePtxTarget(name);
  const bool known = gemstone::targetLimits(name) || (version && *version <= gemstone::device_identity::newestTarget().first);
  if (version && *version <= gemstone::device_identity::effectiveTargetVersion()) return std::nullopt;
  if (known) return std::string("ptxas fatal   : SM version specified by .target is higher than default SM version assumed\n");
  const size_t line = 1 + static_cast<size_t>(std::count(ptx.begin(), ptx.begin() + static_cast<ptrdiff_t>(at), '\n'));
  return "ptxas application ptx input, line " + std::to_string(line) + "; fatal   : Unsupported .target '" + std::string(name)
         + "'\nptxas fatal   : Ptx assembly aborted due to errors\n";
}

size_t writeLog(char *buffer, size_t capacity, const std::string &message) {
  if (!buffer || capacity == 0) return 0;
  const size_t bytes = std::min(capacity - 1, message.size());
  std::memcpy(buffer, message.data(), bytes);
  buffer[bytes] = '\0';
  return bytes;
}

void writeJitLog(CUjit_option *options, void **values, unsigned count, CUjit_option bufferOption, CUjit_option sizeOption,
                 const std::string &message) {
  char *buffer = nullptr;
  void **size = nullptr;
  for (unsigned index = 0; index < count; ++index) {
    if (options[index] == bufferOption) buffer = static_cast<char *>(values[index]);
    if (options[index] == sizeOption) size = &values[index];
  }
  if (buffer && size) *size = std::bit_cast<void *>(writeLog(buffer, std::bit_cast<size_t>(*size), message));
}

std::optional<int> configuredPtxVersion() {
  const auto target = gemstone::environment::targetArch();
  return target ? gemstone::device_identity::targetVersion(*target) : std::nullopt;
}

std::string describedTarget() {
  if (const auto device = gemstone::environment::selectedDevicePreset()) return std::string(device->target);
  return "sm_" + std::to_string(gemstone::device_identity::effectiveTargetVersion());
}

std::optional<gemstone::TargetMemory> describedTargetMemory() { return gemstone::targetMemory(describedTarget()); }

std::optional<gemstone::ChipIdentity> describedChipIdentity() { return gemstone::chipIdentity(describedTarget()); }

gemstone::TargetMemory targetMemory() {
  auto memory = describedTargetMemory().value_or(
      gemstone::TargetMemory{.busWidthBits = device_limits::GlobalMemoryBusWidth, .l2Bytes = device_limits::L2CacheSize});
  if (const auto device = gemstone::environment::selectedDevicePreset()) {
    memory.busWidthBits = device->busWidthBits;
    memory.l2Bytes = device->l2Bytes;
  }
  return memory;
}

std::string_view deviceName() { return gemstone::device_identity::name(); }

bool codeRequired(std::string_view mode) {
  const auto value = gemstone::environment::value(gemstone::environment::CudaCodeMode);
  return value && mode == *value;
}

bool sassCodeRequired() { return codeRequired("sass"); }

bool environmentAccepted() {
  using namespace gemstone::environment;
  auto problem = invalid();
  if (!problem && targetArch() && !configuredPtxVersion()) {
    if (const auto target = value(TargetArch)) problem = rejected(TargetArch, *target, "a compute_NN or sm_NN target");
    else if (const auto device = value(Device)) problem = rejected(Device, *device, "a device preset with a compute_NN or sm_NN target");
  }
  return accepted(problem);
}

std::pair<int, int> computeCapability() { return gemstone::device_identity::computeCapability(); }

gemstone::device_identity::Spec deviceSpec() { return gemstone::device_identity::spec(); }

bool keplerDevice() { return computeCapability().first == 3; }

bool deviceChosen() { return gemstone::environment::targetArch().has_value(); }

bool binaryRuns(int architecture, int target) { return architecture / 10 == target / 10 && architecture <= target; }

std::string emptyPtx() {
  return ".version 9.3\n.target sm_" + std::to_string(gemstone::device_identity::effectiveTargetVersion()) + "\n.address_size 64\n";
}

bool ptxText(const void *image) {
  const auto first = *static_cast<const unsigned char *>(image);
  return first == '.' || first == '/' || first == ' ' || first == '\n' || first == '\t' || first == '\r';
}

// nvJitLink's C interface, bound at run time from the library the environment names
struct NvJitLink {
  using Handle = void *;
  int (*create)(Handle *, uint32_t, const char **) = nullptr;
  int (*destroy)(Handle *) = nullptr;
  int (*addData)(Handle, int, const void *, size_t, const char *) = nullptr;
  int (*complete)(Handle) = nullptr;
  int (*cubinSize)(Handle, size_t *) = nullptr;
  int (*cubin)(Handle, void *) = nullptr;
  int (*errorLogSize)(Handle, size_t *) = nullptr;
  int (*errorLog)(Handle, char *) = nullptr;

  static constexpr int InputPtx = 2;
  static constexpr int UnrecognisedArch = 16;
  static constexpr int UnsupportedArch = 17;

  static std::optional<NvJitLink> open(const std::string &path) {
    auto *const library = gemstone::platform::openLibrary(path);
    if (!library) return std::nullopt;
    NvJitLink link;
    const auto bind = [&](auto &function, const char *name) {
      function = reinterpret_cast<std::remove_reference_t<decltype(function)>>(gemstone::platform::librarySymbol(library, name));
      return function != nullptr;
    };
    const bool bound = bind(link.create, "nvJitLinkCreate") && bind(link.destroy, "nvJitLinkDestroy")
                       && bind(link.addData, "nvJitLinkAddData") && bind(link.complete, "nvJitLinkComplete")
                       && bind(link.cubinSize, "nvJitLinkGetLinkedCubinSize") && bind(link.cubin, "nvJitLinkGetLinkedCubin")
                       && bind(link.errorLogSize, "nvJitLinkGetErrorLogSize") && bind(link.errorLog, "nvJitLinkGetErrorLog");
    return bound ? std::optional{link} : std::nullopt;
  }
};

CUresult jitFailureStatus(int result, std::string_view log) {
  if (result == NvJitLink::UnrecognisedArch || result == NvJitLink::UnsupportedArch) return CUDA_ERROR_NO_BINARY_FOR_GPU;
  if (log.contains("Unsupported .version")) return CUDA_ERROR_UNSUPPORTED_PTX_VERSION;
  return CUDA_ERROR_INVALID_PTX;
}

// nvJitLink compiles relocatably and ptxas refuses that below ISA 3.1, where the driver's own JIT takes any version
std::string liftPtxVersion(std::string ptx) {
  constexpr std::string_view directive = ".version";
  const char *const end = ptx.data() + ptx.size();
  for (auto at = ptx.find(directive); at != std::string::npos; at = ptx.find(directive, at + 1)) {
    const auto head = std::string_view(ptx).substr(0, at);
    if (head.substr(head.find_last_of('\n') + 1).find_first_not_of(" \t\r") != std::string_view::npos) continue;
    const char *begin = ptx.data() + at + directive.size();
    while (begin != end && (*begin == ' ' || *begin == '\t'))
      ++begin;
    int major = 0;
    int minor = 0;
    const auto [dot, majorError] = std::from_chars(begin, end, major);
    if (majorError != std::errc{} || dot == end || *dot != '.') return ptx;
    const auto [stop, minorError] = std::from_chars(dot + 1, end, minor);
    if (minorError != std::errc{} || major > 3 || (major == 3 && minor >= 1)) return ptx;
    ptx.replace(static_cast<size_t>(begin - ptx.data()), static_cast<size_t>(stop - begin), "3.1");
    return ptx;
  }
  return ptx;
}

bool linksFor(const NvJitLink &link, const std::string &architecture) {
  const auto option = "-arch=" + architecture;
  const char *options[]{option.c_str()};
  NvJitLink::Handle handle = nullptr;
  constexpr char emptyModule[] = ".version 3.1\n.target sm_50\n.address_size 64\n";
  const bool linked = link.create(&handle, 1, options) == 0
                      && link.addData(handle, NvJitLink::InputPtx, emptyModule, sizeof(emptyModule), "empty") == 0
                      && link.complete(handle) == 0;
  if (handle) (void)link.destroy(&handle);
  return linked;
}

std::string newestLinkedArchitecture(const NvJitLink &link) {
  for (int version = gemstone::device_identity::newestTarget().first; version > 0; --version) {
    const auto architecture = "sm_" + std::to_string(version);
    if (gemstone::targetLimits(architecture) && linksFor(link, architecture)) return architecture;
  }
  return "sm_" + std::to_string(gemstone::device_identity::newestTarget().first);
}

std::string jitArchitecture(const NvJitLink &link) {
  if (const auto target = gemstone::environment::targetArch())
    return *target ^ starts_with("compute_") ? "sm_" + target->substr(sizeof("compute_") - 1) : *target;
  static const std::string newest = newestLinkedArchitecture(link);
  return newest;
}

CUresult compilePtx(const std::vector<std::string> &modules, std::vector<uint8_t> &cubin) {
  const auto path = gemstone::environment::value(gemstone::environment::CudaNvjitlinkLibraryFile);
  if (!path) {
    std::fprintf(stderr, "Gemstone: compiling PTX in the sass code mode needs %s to name libnvJitLink\n",
                 gemstone::environment::CudaNvjitlinkLibraryFile);
    return CUDA_ERROR_JIT_COMPILER_NOT_FOUND;
  }
  const auto link = NvJitLink::open(*path);
  if (!link) {
    std::fprintf(stderr, "Gemstone: cannot load nvJitLink from %s\n", path->c_str());
    return CUDA_ERROR_JIT_COMPILER_NOT_FOUND;
  }
  const auto architecture = "-arch=" + jitArchitecture(*link);
  const char *options[]{architecture.c_str()};
  NvJitLink::Handle handle = nullptr;
  int result = link->create(&handle, 1, options);
  for (size_t index = 0; result == 0 && index < modules.size(); ++index) {
    const auto ptx = liftPtxVersion(modules[index]);
    result = link->addData(handle, NvJitLink::InputPtx, ptx.c_str(), ptx.size() + 1, ("module" + std::to_string(index)).c_str());
  }
  if (result == 0) result = link->complete(handle);
  size_t size = 0;
  if (result == 0) result = link->cubinSize(handle, &size);
  if (result == 0) {
    cubin.resize(size);
    result = link->cubin(handle, cubin.data());
  }
  if (result == 0) {
    (void)link->destroy(&handle);
    return cubin.empty() ? CUDA_ERROR_UNKNOWN : CUDA_SUCCESS;
  }
  std::string log;
  size_t logSize = 0;
  if (handle && link->errorLogSize(handle, &logSize) == 0 && logSize != 0) {
    log.resize(logSize);
    if (link->errorLog(handle, log.data()) != 0) log.clear();
  }
  std::fprintf(stderr, "Gemstone: nvJitLink failed with result %d for %s: %s\n", result, architecture.c_str(), log.c_str());
  if (handle) (void)link->destroy(&handle);
  return jitFailureStatus(result, log);
}

std::optional<size_t> cubinImageSize(const void *image, size_t maximumSize = MaximumImageSize) {
  return gemstone::elfImageSize(image, maximumSize, EM_CUDA);
}

struct FatbinWrapper {
  int magic;
  int version;
  const void *data;
  const void *const *prelinked;
};

struct Fatbin {
  std::string ptx;
  std::string newerPtx;
  std::vector<uint8_t> cubin;
  int cubinTarget = 0;
  int selectedCubinTarget = -1;
  bool selectedCubinEmpty = true;
  bool metadataOnly = true;
  bool entriesValid = true;
  bool incompatibleExecutable = false;
  bool compatibleExecutable = false;
  bool devicePtx = false;
};

bool noBinaryForDevice(const Fatbin &fatbin) {
  return deviceChosen() && !fatbin.compatibleExecutable && !fatbin.devicePtx && (fatbin.incompatibleExecutable || !fatbin.newerPtx.empty());
}

bool isPtxHeader(std::string_view line) {
  const auto directive = line ^ trim_leading();
  return directive ^ starts_with(".version") || directive ^ starts_with(".target") || directive ^ starts_with(".address_size");
}

bool appendPtx(std::string &combined, std::string_view source) {
  try {
    const bool first = combined.empty();
    const std::string text =
        first ? std::string(source) : source ^ lines() ^ filter([](std::string_view line) { return !isPtxHeader(line); }) ^ mk_string("\n");
    const size_t separator = first || text.empty() ? 0 : 1;
    if (combined.size() > MaximumImageSize - separator || text.size() > MaximumImageSize - separator - combined.size()) return false;
    if (separator) combined.push_back('\n');
    combined += text;
    return true;
  } catch (const std::exception &) {
    return false;
  }
}

std::optional<std::string_view> findPtxText(std::string_view payload) {
  const auto search = payload ^ take(128);
  const auto prefix = search.find(".version");
  if (prefix == std::string_view::npos) return std::nullopt;
  const size_t after = prefix + sizeof(".version") - 1;
  if (after < payload.size() && payload[after] != ' ' && payload[after] != '\t' && payload[after] != '\r' && payload[after] != '\n')
    return std::nullopt;
  const auto text = payload.substr(prefix);
  return text.substr(0, text.find('\0'));
}

int cubinArchitecture(std::string_view content) {
  if (content.size() < sizeof(Elf64_Ehdr) || content.substr(0, 6) != std::string_view("\177ELF\2\1", 6)) return 0;
  const auto header = readNative<Elf64_Ehdr>(content.data());
  return static_cast<int>(header.e_ident[EI_ABIVERSION] >= 8 ? (header.e_flags >> 8) & 0xffU : header.e_flags & 0xffU);
}

// Libraries also contain metadata-only CUDA ELF images. They have no device storage or instructions to execute,
// and can be loaded as empty modules. Never treat an executable cubin as an empty PTX module.
bool metadataOnlyCubin(std::string_view content) {
  if (content.size() < sizeof(Elf64_Ehdr) || content.substr(0, 6) != std::string_view("\177ELF\2\1", 6)) return false;
  const auto header = readNative<Elf64_Ehdr>(content.data());
  if (header.e_machine != EM_CUDA || header.e_shnum == 0 || header.e_shentsize < sizeof(Elf64_Shdr) || header.e_shoff > content.size()
      || static_cast<uint64_t>(header.e_shnum) * header.e_shentsize > content.size() - header.e_shoff)
    return false;
  for (uint16_t index = 0; index < header.e_shnum; ++index) {
    const auto section = readNative<Elf64_Shdr>(content.data(), header.e_shoff + (static_cast<uint64_t>(index) * header.e_shentsize));
    if (section.sh_size != 0 && (section.sh_flags & (SHF_ALLOC | SHF_EXECINSTR)) != 0) return false;
  }
  return true;
}

bool appendFatbin(Fatbin &fatbin, const uint8_t *data, bool validating) {
  if (!data || readNative<uint32_t>(data) != FatbinMagic) return false;
  const uint16_t outerHeaderSize = readNative<uint16_t>(data + 6);
  const uint64_t contentSize = readNative<uint64_t>(data + 8);
  if (outerHeaderSize < 16 || contentSize > MaximumImageSize) return false;
  uint64_t totalSize = static_cast<uint64_t>(outerHeaderSize) + contentSize;
  uint64_t offset = outerHeaderSize;
  bool onlyEmptyCubins = true;
  bool sawCubin = false;
  const int target = gemstone::device_identity::effectiveTargetVersion();
  // nvcc can wrap the fatbin in an empty outer header followed by an inner header carrying the payload size.
  if (contentSize == 0 && readNative<uint32_t>(data + offset) == FatbinMagic) {
    const uint16_t innerHeaderSize = readNative<uint16_t>(data + offset + 6);
    const uint64_t innerContentSize = readNative<uint64_t>(data + offset + 8);
    if (innerHeaderSize < 16 || innerContentSize > MaximumImageSize) return false;
    offset += innerHeaderSize;
    totalSize = offset + innerContentSize;
  }
  while (offset <= totalSize && totalSize - offset >= 64) {
    const uint8_t *entry = data + offset;
    const uint16_t kind = readNative<uint16_t>(entry);
    const uint32_t headerSize = readNative<uint32_t>(entry + 4);
    const uint32_t payloadSize = readNative<uint32_t>(entry + 8);
    const uint32_t compressedSize = readNative<uint32_t>(entry + 16);
    const uint64_t flags = readNative<uint64_t>(entry + 40);
    const uint64_t uncompressedPayload = readNative<uint64_t>(entry + 56);
    const uint32_t storedSize = std::max(payloadSize, compressedSize);
    if (headerSize < 64 || static_cast<uint64_t>(headerSize) > totalSize - offset
        || static_cast<uint64_t>(storedSize) > totalSize - offset - headerSize)
      return false;
    const auto payload = std::string_view(reinterpret_cast<const char *>(entry + headerSize), storedSize);
    const int cubinTarget = static_cast<int>(readNative<uint32_t>(entry + 28));
    const bool cubin = (kind & 2U) != 0;
    std::vector<char> decompressed;
    const auto decompressedView = [&](std::optional<size_t> size) {
      return size ? std::optional{std::string_view(decompressed.data(), *size)} : std::nullopt;
    };
    std::optional<std::string_view> content = payload;
    if ((flags & 0x2000) != 0) {
      const size_t limit = validating && cubin && cubinTarget > target ? MaximumCubinValidationSize : MaximumImageSize;
      const size_t expanded = uncompressedPayload == 0 ? payloadSize : static_cast<size_t>(uncompressedPayload);
      content = expanded > limit ? std::nullopt
                                 : decompressedView(gemstone::decompressLz4(decompressed, payload.data(), compressedSize, expanded));
    } else if ((flags & 0x8000) != 0) {
      content = decompressedView(gemstone::decompressZstdFrame(decompressed, payload.data(), compressedSize, MaximumImageSize));
    }
    if (validating && !content) fatbin.entriesValid = false;
    if ((kind & 1U) != 0 && content)
      if (const auto ptx = findPtxText(*content)) {
        fatbin.metadataOnly = false;
        fatbin.devicePtx = fatbin.devicePtx || cubinTarget <= target;
        if (!appendPtx(cubinTarget > target ? fatbin.newerPtx : fatbin.ptx, *ptx)) return false;
      }
    if (cubin) {
      sawCubin = true;
      const bool empty = content && metadataOnlyCubin(*content);
      onlyEmptyCubins = onlyEmptyCubins && empty;
      fatbin.metadataOnly = fatbin.metadataOnly && empty;
      if (validating && (!content || !cubinImageSize(content->data(), std::min(MaximumCubinValidationSize, content->size())))) {
        fatbin.entriesValid = false;
      } else if (content && !empty) {
        const bool runs = deviceChosen() ? binaryRuns(cubinTarget, target) : cubinTarget <= target;
        (runs ? fatbin.compatibleExecutable : fatbin.incompatibleExecutable) = true;
      }
      // Prefer the newest image at or below the configured target. Libraries
      // also register catalogues containing only newer architectures; retain
      // their real ELF metadata and let the backend reject unsupported execution.
      // A device-link wrapper registers its linked image before the per-object
      // images it was linked from, so an executable at a target already chosen
      // keeps it against the metadata-only stubs that follow.
      const bool prefer = fatbin.selectedCubinTarget < 0
                          || (cubinTarget <= target && (fatbin.selectedCubinTarget > target || cubinTarget > fatbin.selectedCubinTarget))
                          || (cubinTarget > target && fatbin.selectedCubinTarget > target && cubinTarget < fatbin.selectedCubinTarget)
                          || (cubinTarget == fatbin.selectedCubinTarget && fatbin.selectedCubinEmpty && !empty);
      if (prefer && cubinTarget >= 35) {
        fatbin.selectedCubinTarget = cubinTarget;
        fatbin.selectedCubinEmpty = empty;
        fatbin.cubinTarget = cubinTarget;
        if (content) fatbin.cubin.assign(content->begin(), content->end());
        else fatbin.cubin.clear();
      }
    }
    offset += static_cast<uint64_t>(headerSize) + storedSize;
  }
  while (offset < totalSize)
    if (data[offset++] != 0) return false;
  if (fatbin.ptx.empty() && fatbin.newerPtx.empty() && sawCubin
      && (fatbin.selectedCubinTarget >= 0 ? fatbin.selectedCubinEmpty : onlyEmptyCubins))
    return appendPtx(fatbin.ptx, emptyPtx());
  return true;
}

std::vector<uint8_t> deviceCubin(const Fatbin &fatbin) {
  const int target = gemstone::device_identity::effectiveTargetVersion();
  if (fatbin.selectedCubinEmpty || !binaryRuns(fatbin.selectedCubinTarget, target)) return {};
  return fatbin.cubin;
}

// Validation additionally decompresses oversized cubins for newer targets so their headers can be checked.
std::optional<Fatbin> parseFatbin(const void *image, bool validating = false) {
  if (!image) return std::nullopt;
  const auto *wrapper = static_cast<const FatbinWrapper *>(image);
  const bool wrapped = wrapper->magic == FatbinWrapperMagic;
  const auto *data = static_cast<const uint8_t *>(wrapped ? wrapper->data : image);
  if (!data || readNative<uint32_t>(data) != FatbinMagic) return std::nullopt;
  Fatbin fatbin;
  if (!appendFatbin(fatbin, data, validating)) return std::nullopt;
  // Relocatable device code registers only stubs in the ordinary image; the entry points live in the
  // wrapper's null-terminated array of prelinked fatbins.
  if (wrapped && wrapper->version >= 2 && wrapper->prelinked)
    for (size_t index = 0; index < 64 && wrapper->prelinked[index]; ++index)
      if (!appendFatbin(fatbin, static_cast<const uint8_t *>(wrapper->prelinked[index]), validating)) return std::nullopt;
  if (fatbin.ptx.empty() && deviceCubin(fatbin).empty() && !noBinaryForDevice(fatbin)) fatbin.ptx = std::move(fatbin.newerPtx);
  if (!gemstone::environment::targetArch()) fatbin.cubin = deviceCubin(fatbin);
  return fatbin;
}

// PTX the selected code mode may execute; null when only the selected cubin applies.
const char *executablePtx(const std::optional<Fatbin> &fatbin) {
  if (!fatbin || fatbin->ptx.empty()) return nullptr;
  const bool jit = fatbin->metadataOnly
                   || (deviceChosen() && !fatbin->compatibleExecutable
                       && (fatbin->incompatibleExecutable || (fatbin->devicePtx && fatbin->selectedCubinTarget < 0)));
  return sassCodeRequired() && !jit ? nullptr : fatbin->ptx.c_str();
}

thread_local CUcontext currentContext = nullptr;
thread_local CUcontext contextStack[ContextCapacity];
thread_local size_t contextStackSize = 0;
struct ContextLimits {
  size_t stackSize = 1024;
  size_t printfFifoSize = 1671168;
  size_t deviceRuntimeSyncDepth = 2;
  size_t devicePendingLaunchCount = 2048;
  size_t l2FetchGranularity = 64;
  size_t persistingL2CacheSize = 6291456;
};
ContextLimits defaultContextLimits() {
  auto limits = ContextLimits{};
  const auto memory = targetMemory();
  if (memory.l2FetchBytes) limits.l2FetchGranularity = static_cast<size_t>(*memory.l2FetchBytes);
  if (memory.persistingL2DefaultBytes) limits.persistingL2CacheSize = static_cast<size_t>(*memory.persistingL2DefaultBytes);
  return limits;
}
std::mutex contextMutex;
std::map<CUcontext, int> contexts;
std::map<CUcontext, uint32_t> contextUids;
std::atomic<uint32_t> nextContextUid{1};
std::set<CUcontext> retiredContexts;
std::map<CUcontext, int> primaryHandles;
std::map<CUcontext, CUfunc_cache> cacheConfigs;
std::map<CUcontext, ContextLimits> contextLimits;
std::map<CUcontext, unsigned> createdContextFlags;
bool validContextFlags(unsigned flags) { return (flags & ~CU_CTX_FLAGS_MASK) == 0 && std::popcount(flags & CU_CTX_SCHED_MASK) <= 1; }
std::atomic<uint64_t> nextContext{1};
ContextLimits &contextLimitsOf(CUcontext context) { return contextLimits.try_emplace(context, defaultContextLimits()).first->second; }
struct PrimaryContext {
  CUcontext context = nullptr;
  uint32_t references = 0;
  unsigned flags = 0;
  bool runtimeReference = false;
};
std::mutex primaryContextMutex;
PrimaryContext primaryContexts[gemstone::MaximumDeviceCount];
std::atomic<CUcontext> implicitContext{nullptr};
std::atomic<int> defaultRuntimeDevice{0};
thread_local std::optional<int> runtimeDevice;
int chosenDevice() { return runtimeDevice ? *runtimeDevice : defaultRuntimeDevice.load(); }
gemstone::DeviceLedger deviceLedger;
std::map<CUcontext, gemstone::DeviceLedger::Charge> contextCharges;
gemstone::PeerAccess peerAccess;

std::vector<uint32_t> visibleDevices() {
  const auto configured = gemstone::deviceCount();
  const auto raw = gemstone::environment::text("CUDA_VISIBLE_DEVICES");
  if (!raw) {
    std::vector<uint32_t> visible;
    visible.reserve(configured);
    for (uint32_t ordinal = 0; ordinal < configured; ++ordinal)
      visible.push_back(ordinal);
    return visible;
  }
  if (raw->empty() || *raw == "-1") return {};
  std::vector<uint32_t> visible;
  for (std::string_view remaining(*raw); !remaining.empty();) {
    const auto comma = remaining.find(',');
    const auto token = remaining.substr(0, comma);
    remaining = (comma == std::string_view::npos) ? std::string_view{} : remaining.substr(comma + 1);
    if (token.empty()) break;
    uint32_t ordinal = 0;
    const auto parsed = std::from_chars(token.data(), token.data() + token.size(), ordinal);
    if (parsed.ec == std::errc{} && parsed.ptr == token.data() + token.size()) {
      if (ordinal >= configured) break;
      visible.push_back(ordinal);
      continue;
    }
    bool matched = false;
    for (uint32_t p = 0; p < configured; ++p) {
      if (token == gemstone::deviceHsaUuid(p)) {
        visible.push_back(p);
        matched = true;
        break;
      }
      const auto fullUuid = gemstone::deviceUuidText(p, "GPU-");
      if (token == fullUuid || token == gemstone::deviceUuidText(p)) {
        visible.push_back(p);
        matched = true;
        break;
      }
    }
    if (!matched) break;
  }
  return visible;
}

uint32_t physicalDevice(int device) {
  const auto visible = visibleDevices();
  if (device >= 0 && static_cast<size_t>(device) < visible.size()) return visible[static_cast<size_t>(device)];
  return static_cast<uint32_t>(std::max(device, 0));
}

int deviceCountValue() { return static_cast<int>(visibleDevices().size()); }
bool validDevice(int device) { return device >= 0 && device < deviceCountValue(); }

// The heap behind device-side malloc belongs to the context and lives in a region of its device memory, laid out by the VM's ContextHeap.
constexpr size_t DeviceHeapDefaultLimit = size_t{8} << 20;
constexpr size_t DeviceHeapHeaderBytes = 64;
constexpr size_t DeviceHeapMaximumLimit = size_t{std::numeric_limits<int32_t>::max()} - DeviceHeapHeaderBytes;

struct DeviceHeapState {
  size_t limit = DeviceHeapDefaultLimit;
  CUdeviceptr region = 0;
};

std::mutex deviceHeapMutex;
std::map<CUcontext, DeviceHeapState> deviceHeaps;

CUcontext activeContext() { return currentContext ? currentContext : implicitContext.load(std::memory_order_acquire); }

bool contextIsLive(CUcontext context) {
  if (!context) return false;
  std::scoped_lock const lock{contextMutex};
  return contexts.contains(context);
}

bool contextRetired(CUcontext context) {
  if (!context) return false;
  std::scoped_lock const lock{contextMutex};
  return retiredContexts.contains(context);
}

int contextDeviceLocked(CUcontext context) {
  const auto found = contexts.find(context);
  return found == contexts.end() ? -1 : found->second;
}

int contextDevice(CUcontext context) {
  std::scoped_lock const lock{contextMutex};
  return contextDeviceLocked(context);
}

std::optional<int> primaryDeviceOf(CUcontext context) {
  std::scoped_lock const lock{contextMutex};
  const auto found = primaryHandles.find(context);
  return found == primaryHandles.end() ? std::nullopt : std::optional{found->second};
}

bool knownContext(CUcontext context) { return contextIsLive(context) || primaryDeviceOf(context).has_value(); }

CUresult liveContext(CUresult missing = CUDA_ERROR_INVALID_CONTEXT) {
  auto *const context = activeContext();
  std::scoped_lock const lock{contextMutex};
  if (context && contexts.contains(context)) return CUDA_SUCCESS;
  return primaryHandles.contains(context) ? CUDA_ERROR_CONTEXT_IS_DESTROYED : missing;
}

int deviceOfContextOrChosen(CUcontext context) {
  if (const auto device = contextDevice(context); device >= 0) return device;
  return primaryDeviceOf(context).value_or(chosenDevice());
}

int activeDevice() { return deviceOfContextOrChosen(activeContext()); }

void publishContextDevices() {
  uint64_t held = 0;
  for (const auto &[_, device] : contexts)
    held |= uint64_t{1} << physicalDevice(device);
  deviceLedger.holdContexts(held);
}

CUresult trackContext(CUcontext context, int device) {
  std::scoped_lock const lock{contextMutex};
  if (contexts.contains(context)) return CUDA_ERROR_INVALID_VALUE;
  const auto total = deviceSpec().totalGlobalMemoryBytes;
  auto charge = deviceLedger.tryHold(physicalDevice(device), std::min<uint64_t>(ContextMemoryBytes, total / 8), total);
  if (!charge) return CUDA_ERROR_OUT_OF_MEMORY;
  try {
    contexts.emplace(context, device);
    contextUids.emplace(context, nextContextUid.fetch_add(1));
    contextCharges.emplace(context, std::move(*charge));
  } catch (const std::exception &) {
    return CUDA_ERROR_UNKNOWN;
  }
  retiredContexts.erase(context);
  publishContextDevices();
  return CUDA_SUCCESS;
}

uint32_t contextUidOf(CUcontext context) {
  if (!context) return 0;
  std::scoped_lock const lock{contextMutex};
  const auto found = contextUids.find(context);
  return found == contextUids.end() ? 0 : found->second;
}

// Allocation metadata is populated by successful driver RPC lifecycle hooks and
// local managed/host allocation paths, never inferred from virtual addresses.
enum class AllocationKind { Device, Host, Managed, Imported, Shared, Virtual };

struct PointerMetadata {
  CUdeviceptr base;
  uint64_t size;
  uint64_t id;
  CUcontext context;
  const void *module;
  AllocationKind kind;
  int device;
  [[nodiscard]] bool host() const { return kind == AllocationKind::Host; }
  [[nodiscard]] bool managed() const { return kind == AllocationKind::Managed; }
  [[nodiscard]] bool imported() const { return kind == AllocationKind::Imported; }
};
std::mutex pointerMutex;
std::vector<PointerMetadata> pointers;
std::map<CUdeviceptr, uint64_t> freedRanges;

bool deviceScoped(AllocationKind kind) { return kind == AllocationKind::Device; }

void clearFreedRanges(CUdeviceptr pointer, uint64_t size) {
  auto found = freedRanges.lower_bound(pointer);
  if (found != freedRanges.begin()) {
    const auto previous = std::prev(found);
    if (previous->first + previous->second > pointer) freedRanges.erase(previous);
  }
  while (found != freedRanges.end() && found->first < pointer + size)
    found = freedRanges.erase(found);
}

CUresult trackPointer(CUdeviceptr pointer, size_t size, uint64_t allocationId, const void *module, AllocationKind kind) {
  if (pointer == 0 || size == 0 || allocationId == 0 || size > UINT64_MAX - pointer) return CUDA_ERROR_INVALID_VALUE;
  std::scoped_lock const lock{pointerMutex};
  for (const auto &p : pointers) {
    if (p.base == pointer && p.size == size && p.module == module) return CUDA_SUCCESS;
    if (pointer < p.base + p.size && p.base < pointer + size) return CUDA_ERROR_INVALID_VALUE;
  }
  clearFreedRanges(pointer, size);
  const auto device = std::max(activeDevice(), 0);
  const bool charged = deviceScoped(kind);
  if (charged && !deviceLedger.tryCharge(physicalDevice(device), size, deviceSpec().totalGlobalMemoryBytes))
    return CUDA_ERROR_OUT_OF_MEMORY;
  try {
    pointers.push_back(PointerMetadata{
        .base = pointer, .size = size, .id = allocationId, .context = activeContext(), .module = module, .kind = kind, .device = device});
  } catch (const std::exception &) {
    if (charged) deviceLedger.refund(physicalDevice(device), size);
    return CUDA_ERROR_UNKNOWN;
  }
  return CUDA_SUCCESS;
}

template <class Predicate> void untrackPointers(Predicate predicate, bool remember = false) {
  std::scoped_lock const lock{pointerMutex};
  std::erase_if(pointers, [&](const PointerMetadata &p) {
    if (!predicate(p)) return false;
    if (remember) freedRanges[p.base] = p.size;
    if (deviceScoped(p.kind)) deviceLedger.refund(physicalDevice(p.device), p.size);
    return true;
  });
}

void untrackDevice(CUdeviceptr pointer) {
  untrackPointers([pointer](const PointerMetadata &p) { return p.base == pointer; }, true);
}

void detachFromContext(CUdeviceptr pointer) {
  std::scoped_lock const lock{pointerMutex};
  for (auto &p : pointers)
    if (p.base == pointer) p.context = nullptr;
}

void forgetLaunchTimings(CUcontext context);
void releaseContextModules(CUcontext context);
void releaseContextMemory(CUcontext context);

void retireContext(CUcontext context) {
  releaseExternalResources(context);
  {
    std::scoped_lock const lock{deviceHeapMutex};
    deviceHeaps.erase(context);
  }
  releaseContextModules(context);
  releaseContextMemory(context);
  {
    std::scoped_lock const lock{contextMutex};
    contexts.erase(context);
    publishContextDevices();
    contextUids.erase(context);
    contextCharges.erase(context);
    retiredContexts.insert(context);
    cacheConfigs.erase(context);
    contextLimits.erase(context);
    createdContextFlags.erase(context);
  }
  forgetLaunchTimings(context);
}

void uncoverContext() { currentContext = contextStackSize == 0 ? nullptr : contextStack[--contextStackSize]; }

void untrackContext(CUcontext context) {
  retireContext(context);
  size_t output = 0;
  for (size_t index = 0; index < contextStackSize; ++index)
    if (contextStack[index] != context) contextStack[output++] = contextStack[index];
  contextStackSize = output;
  if (currentContext == context) uncoverContext();
}

std::optional<PointerMetadata> pointerMetadata(CUdeviceptr pointer) {
  std::scoped_lock const lock{pointerMutex};
  return pointers | find([pointer](const PointerMetadata &p) { return pointer >= p.base && pointer - p.base < p.size; });
}

struct PointerBinding {
  uint64_t allocation;
  uint64_t offset;
  uint64_t remaining;
};

std::optional<PointerBinding> pointerBinding(CUdeviceptr pointer) {
  return pointerMetadata(pointer) ^ map([pointer](const PointerMetadata &metadata) {
           const auto offset = pointer - metadata.base;
           return PointerBinding{.allocation = metadata.id, .offset = offset, .remaining = metadata.size - offset};
         });
}

struct FreedBinding {
  uint64_t remaining;
};

std::optional<FreedBinding> freedBinding(CUdeviceptr pointer) {
  std::scoped_lock const lock{pointerMutex};
  const auto found = freedRanges.upper_bound(pointer);
  if (found == freedRanges.begin()) return std::nullopt;
  const auto range = std::prev(found);
  if (pointer - range->first >= range->second) return std::nullopt;
  return FreedBinding{.remaining = range->second - (pointer - range->first)};
}

bool devicePointer(CUdeviceptr pointer) {
  const auto metadata = pointerMetadata(pointer);
  return metadata && !metadata->host();
}

ClientManager executionManager;
Client *client = nullptr;
std::atomic<bool> forkedChild{false};

CUresult executionReady() noexcept {
  if (executionShuttingDown.load()) return CUDA_ERROR_DEINITIALIZED;
  if (forkedChild.load()) return CUDA_ERROR_NOT_INITIALIZED;
  try {
    if (!environmentAccepted()) return CUDA_ERROR_NOT_INITIALIZED;
    client = executionManager.ready() ? executionManager.client() : nullptr;
    if (client) {
      static const int registered = pthread_atfork(nullptr, nullptr, [] { forkedChild.store(true); });
      (void)registered;
    }
    return client ? CUDA_SUCCESS : CUDA_ERROR_NOT_INITIALIZED;
  } catch (...) {
    return CUDA_ERROR_NOT_INITIALIZED;
  }
}

std::mutex peerAccessMutex;
std::map<CUcontext, std::set<CUcontext>> contextPeerGrants;

uint32_t peerDevicesLocked(int device) {
  uint32_t devices = peerAccess.mask(static_cast<uint32_t>(device));
  {
    std::scoped_lock const lock{contextMutex};
    for (const auto &[from, peers] : contextPeerGrants) {
      const auto fromDevice = contextDeviceLocked(from);
      if (fromDevice < 0) continue;
      for (auto *const to : peers) {
        const auto toDevice = contextDeviceLocked(to);
        if (toDevice >= 0 && physicalDevice(toDevice) == static_cast<uint32_t>(device))
          devices |= uint32_t{1} << physicalDevice(fromDevice);
      }
    }
  }
  return devices;
}

uint32_t peerDevices(int device) {
  std::scoped_lock const guard{peerAccessMutex};
  return peerDevicesLocked(device);
}

uint32_t allocationDevices(AllocationKind kind, uint32_t device) {
  return deviceScoped(kind) ? peerDevices(static_cast<int>(device)) : AllDevices;
}

std::optional<uint64_t> bindAllocation(size_t size, uintptr_t address, bool hostBacked, AllocationKind kind,
                                       gemstone::execution::Error *failure = nullptr) noexcept {
  try {
    const auto owner = physicalDevice(std::max(activeDevice(), 0));
    if (const auto id =
            registerAllocation(*client, size, reinterpret_cast<const void *>(address), hostBacked, allocationDevices(kind, owner), failure))
      return static_cast<uint64_t>(id->value);
    return std::nullopt;
  } catch (...) {
    return std::nullopt;
  }
}

void refreshPeerDevicesLocked(uint32_t device) {
  if (!client) return;
  std::vector<uint64_t> allocations;
  {
    std::scoped_lock const lock{pointerMutex};
    for (const auto &pointer : pointers)
      if (deviceScoped(pointer.kind) && physicalDevice(pointer.device) == device) allocations.push_back(pointer.id);
  }
  const auto devices = peerDevicesLocked(static_cast<int>(device));
  for (const auto id : allocations)
    (void)client->call(
        SetAllocationDevices{.allocation = AllocationId{static_cast<int64_t>(id)}, .devices = static_cast<int32_t>(devices)});
}

CUresult enablePeerAccess(int from, int to) {
  std::scoped_lock const guard{peerAccessMutex};
  if (!peerAccess.enable(physicalDevice(from), physicalDevice(to))) return CUDA_ERROR_PEER_ACCESS_ALREADY_ENABLED;
  refreshPeerDevicesLocked(physicalDevice(to));
  return CUDA_SUCCESS;
}

CUresult disablePeerAccess(int from, int to) {
  std::scoped_lock const guard{peerAccessMutex};
  if (!peerAccess.disable(physicalDevice(from), physicalDevice(to))) return CUDA_ERROR_PEER_ACCESS_NOT_ENABLED;
  refreshPeerDevicesLocked(physicalDevice(to));
  return CUDA_SUCCESS;
}

void clearPeerAccess(uint32_t device) {
  std::scoped_lock const guard{peerAccessMutex};
  peerAccess.clear(device);
  for (int other = 0; other < deviceCountValue(); ++other)
    refreshPeerDevicesLocked(physicalDevice(other));
}

void clearContextPeerAccess(CUcontext context) {
  std::scoped_lock const guard{peerAccessMutex};
  for (auto entry = contextPeerGrants.begin(); entry != contextPeerGrants.end();) {
    entry->second.erase(context);
    if (entry->first == context || entry->second.empty()) entry = contextPeerGrants.erase(entry);
    else ++entry;
  }
  for (int other = 0; other < deviceCountValue(); ++other)
    refreshPeerDevicesLocked(physicalDevice(other));
}

CUresult enableContextPeerAccess(CUcontext from, CUcontext to) {
  std::scoped_lock const guard{peerAccessMutex};
  if (!contextPeerGrants[from].insert(to).second) return CUDA_ERROR_PEER_ACCESS_ALREADY_ENABLED;
  if (const auto device = contextDevice(to); device >= 0) refreshPeerDevicesLocked(physicalDevice(device));
  return CUDA_SUCCESS;
}

CUresult disableContextPeerAccess(CUcontext from, CUcontext to) {
  std::scoped_lock const guard{peerAccessMutex};
  const auto found = contextPeerGrants.find(from);
  if (found == contextPeerGrants.end() || found->second.erase(to) == 0) return CUDA_ERROR_PEER_ACCESS_NOT_ENABLED;
  if (found->second.empty()) contextPeerGrants.erase(found);
  if (const auto device = contextDevice(to); device >= 0) refreshPeerDevicesLocked(physicalDevice(device));
  return CUDA_SUCCESS;
}

bool releaseAllocation(uint64_t id) noexcept {
  try {
    return static_cast<bool>(client->call(ReleaseAllocation{AllocationId{static_cast<int64_t>(id)}}));
  } catch (...) {
    return false;
  }
}

bool unloadProgram(uint64_t program) noexcept {
  try {
    return static_cast<bool>(client->call(UnloadProgram{ProgramId{static_cast<int64_t>(program)}}));
  } catch (...) {
    return false;
  }
}

CUresult transferred(bool succeeded, const gemstone::execution::Error &failure) {
  if (succeeded) return CUDA_SUCCESS;
  std::fprintf(stderr, "Gemstone CUDA transfer failed: %s\n", failure.detail.c_str());
  return failure.kind == FailureKind::OutOfResources ? CUDA_ERROR_OUT_OF_MEMORY : CUDA_ERROR_UNKNOWN;
}

CUresult upload(const PointerBinding &binding, const void *bytes, size_t size) noexcept {
  try {
    gemstone::execution::Error failure;
    return transferred(uploadAllocation(*client, AllocationId{static_cast<int64_t>(binding.allocation)}, binding.offset, bytes, size,
                                        TransferChunk, &failure),
                       failure);
  } catch (...) {
    return CUDA_ERROR_UNKNOWN;
  }
}

CUresult download(const PointerBinding &binding, void *bytes, size_t size) noexcept {
  try {
    gemstone::execution::Error failure;
    return transferred(downloadAllocation(*client, AllocationId{static_cast<int64_t>(binding.allocation)}, binding.offset, bytes, size,
                                          TransferChunk, &failure),
                       failure);
  } catch (...) {
    return CUDA_ERROR_UNKNOWN;
  }
}

struct RemoteVolume {
  AllocationId allocation;
  Rectangle rectangle;
};

CUresult uploadVolume(const RemoteVolume &volume, const void *bytes, size_t rowPitch, size_t slicePitch) noexcept {
  try {
    gemstone::execution::Error failure;
    return transferred(uploadRectangle(*client, volume.allocation, volume.rectangle, bytes, rowPitch, slicePitch, TransferChunk, &failure),
                       failure);
  } catch (...) {
    return CUDA_ERROR_UNKNOWN;
  }
}

CUresult downloadVolume(const RemoteVolume &volume, void *bytes, size_t rowPitch, size_t slicePitch) noexcept {
  try {
    gemstone::execution::Error failure;
    return transferred(
        downloadRectangle(*client, volume.allocation, volume.rectangle, bytes, rowPitch, slicePitch, TransferChunk, &failure), failure);
  } catch (...) {
    return CUDA_ERROR_UNKNOWN;
  }
}

bool systemPagingEnabled() { return gemstone::environment::enabled(gemstone::environment::SystemPagingOn); }

std::mutex stateMutex;
CUdeviceptr nextDeviceAddress = 0;

CUresult reserveDeviceAddress(size_t bytes, CUdeviceptr *address, uint64_t *span) {
  if (bytes > UINT64_MAX - 255) return CUDA_ERROR_INVALID_VALUE;
  const uint64_t aligned = (static_cast<uint64_t>(bytes) + 255) & ~uint64_t{255};
  std::scoped_lock const lock(stateMutex);
  if (nextDeviceAddress == 0) nextDeviceAddress = keplerDevice() ? 0x0000008000000000 : 0x0000400000000000;
  if (nextDeviceAddress > static_cast<uint64_t>(std::numeric_limits<int64_t>::max()) - aligned) return CUDA_ERROR_UNKNOWN;
  *address = nextDeviceAddress;
  nextDeviceAddress += aligned;
  if (span) *span = aligned;
  return CUDA_SUCCESS;
}

CUresult bindDeviceMemory(CUdeviceptr address, size_t bytes, const void *module) {
  const uint64_t span = (static_cast<uint64_t>(bytes) + 255) & ~uint64_t{255};
  gemstone::execution::Error failure;
  auto id = bindAllocation(span, address, false, AllocationKind::Device, &failure);
  if (!id && span != bytes) id = bindAllocation(bytes, address, false, AllocationKind::Device, &failure);
  if (!id) return failure.kind == FailureKind::OutOfResources ? CUDA_ERROR_OUT_OF_MEMORY : CUDA_ERROR_UNKNOWN;
  const auto status = trackPointer(address, bytes, *id, module, AllocationKind::Device);
  if (status != CUDA_SUCCESS) (void)releaseAllocation(*id);
  return status;
}

CUresult allocate(CUdeviceptr *pointer, size_t size, const void *module) {
  if (!pointer) return CUDA_ERROR_INVALID_VALUE;
  if (const auto status = liveContext(CUDA_ERROR_INVALID_VALUE); status != CUDA_SUCCESS) return status;
  if (executionReady() != CUDA_SUCCESS) return CUDA_ERROR_NOT_INITIALIZED;
  *pointer = 0;
  const size_t bytes = size == 0 ? 1 : size;
  const auto owner = physicalDevice(std::max(activeDevice(), 0));
  if (!deviceLedger.fits(owner, bytes, deviceSpec().totalGlobalMemoryBytes)) return CUDA_ERROR_OUT_OF_MEMORY;
  CUdeviceptr address = 0;
  if (const auto status = reserveDeviceAddress(bytes, &address, nullptr); status != CUDA_SUCCESS) return status;
  if (const auto status = bindDeviceMemory(address, bytes, module); status != CUDA_SUCCESS) return status;
  *pointer = address;
  return CUDA_SUCCESS;
}

// Host-backed allocations are registered with the service so kernels reach the host bytes directly.
CUresult registerMirror(uintptr_t pointer, size_t size, bool hostMemory) {
  if (pointer == 0 || size == 0 || executionReady() != CUDA_SUCCESS) return CUDA_ERROR_INVALID_VALUE;
  gemstone::execution::Error failure;
  const auto kind = hostMemory ? AllocationKind::Host : AllocationKind::Managed;
  const auto id = bindAllocation(size, pointer, true, kind, &failure);
  if (!id) return failure.kind == FailureKind::OutOfResources ? CUDA_ERROR_OUT_OF_MEMORY : CUDA_ERROR_UNKNOWN;
  const auto status = trackPointer(pointer, size, *id, nullptr, kind);
  if (status != CUDA_SUCCESS) (void)releaseAllocation(*id);
  return status;
}

CUresult unregisterMirror(uintptr_t pointer) {
  const auto binding = pointerBinding(pointer);
  if (!binding || binding->offset != 0) return CUDA_ERROR_INVALID_VALUE;
  return releaseAllocation(binding->allocation) ? CUDA_SUCCESS : CUDA_ERROR_UNKNOWN;
}

std::mutex mirrorMutex;
gemstone::MemoryRegistrations mirrors;
struct UnmapPages {
  size_t length;
  void operator()(void *base) const { gemstone::platform::unmapRange(reinterpret_cast<uintptr_t>(base), length); }
};
using MirrorPages = std::unique_ptr<void, UnmapPages>;
std::map<uintptr_t, MirrorPages> mirrorStorage;

CUresult mirroredAllocate(void **pointer, size_t size, bool hostMemory, unsigned flags = 0,
                          gemstone::MemoryOwnership ownership = gemstone::MemoryOwnership::Owned) {
  if (!pointer) return CUDA_ERROR_INVALID_VALUE;
  if (const auto status = liveContext(CUDA_SUCCESS); status != CUDA_SUCCESS) return status;
  const size_t bytes = size == 0 ? 1 : size;
  const auto page = gemstone::platform::pageSize();
  const size_t length = (bytes + page - 1) & ~(page - 1);
  // mapped rather than malloc'd: a non-PIE host keeps its break heap below the 4 GiB window the NVIDIA machine reads as thread-local
  const uintptr_t mapped = gemstone::platform::reserveAny(length);
  if (mapped == 0 || !gemstone::platform::commitRange(mapped, length, gemstone::platform::Protection::ReadWrite)) {
    if (mapped != 0) gemstone::platform::unmapRange(mapped, length);
    return CUDA_ERROR_OUT_OF_MEMORY;
  }
  MirrorPages storage{reinterpret_cast<void *>(mapped), UnmapPages{length}};
  const auto address = mapped;
  if (const auto status = registerMirror(address, bytes, hostMemory); status != CUDA_SUCCESS) return status;
  std::scoped_lock const lock{mirrorMutex};
  try {
    auto &slot = mirrorStorage[address];
    mirrors.add({.base = address, .size = bytes}, ownership, flags);
    slot = std::move(storage);
  } catch (const std::exception &) {
    mirrorStorage.erase(address);
    (void)unregisterMirror(address);
    return CUDA_ERROR_UNKNOWN;
  }
  *pointer = reinterpret_cast<void *>(address);
  return CUDA_SUCCESS;
}

// Empty when the pointer starts no host-backed registration.
std::optional<CUresult> freeMirror(uintptr_t pointer, gemstone::MemoryOwnership ownership = gemstone::MemoryOwnership::Owned) {
  MirrorPages storage;
  {
    std::scoped_lock const lock{mirrorMutex};
    const auto *view = mirrors.exact(pointer);
    if (!view) return std::nullopt;
    if (view->ownership != ownership) return CUDA_ERROR_INVALID_VALUE;
    if (const auto status = unregisterMirror(pointer); status != CUDA_SUCCESS) return status;
    mirrors.remove(pointer, ownership);
    if (const auto found = mirrorStorage.find(pointer); found != mirrorStorage.end()) {
      storage = std::move(found->second);
      mirrorStorage.erase(found);
    }
  }
  untrackDevice(pointer);
  return CUDA_SUCCESS;
}

void discardMirror(uintptr_t pointer) {
  std::optional<gemstone::MemoryOwnership> ownership;
  {
    std::scoped_lock const lock{mirrorMutex};
    if (const auto *view = mirrors.exact(pointer)) ownership = view->ownership;
  }
  if (ownership) (void)freeMirror(pointer, *ownership);
}

void releaseContextMemory(CUcontext context) {
  const auto owned = [context](const PointerMetadata &p) { return p.context == context && !p.module && p.kind != AllocationKind::Virtual; };
  std::vector<PointerMetadata> released;
  {
    std::scoped_lock const lock{pointerMutex};
    released = pointers | filter(owned) | to_vector();
  }
  for (const auto &p : released) {
    if (p.host() || p.managed()) discardMirror(p.base);
    else if (p.imported()) (void)client->call(CloseImportedAllocation{AllocationId{static_cast<int64_t>(p.id)}});
    else (void)releaseAllocation(p.id);
  }
  untrackPointers(owned);
}

bool pageableHost(const void *pointer, size_t size) {
  std::scoped_lock const lock{mirrorMutex};
  return !mirrors.find(reinterpret_cast<uintptr_t>(pointer), size);
}

bool managedHost(const void *pointer) {
  const auto metadata = pointerMetadata(reinterpret_cast<uintptr_t>(pointer));
  return metadata && metadata->managed();
}

bool unlockedHost(const void *pointer, size_t size) { return pageableHost(pointer, size) || managedHost(pointer); }

bool streamDeferred(CUstream stream) { return gemstone::graph::recordSink || captures.capturing(stream); }

CUresult drainStream(CUstream stream);

CUresult awaitHostCopy(CUstream stream, CUresult queued, bool synchronous) {
  if (queued != CUDA_SUCCESS || !synchronous || streamDeferred(stream)) return queued;
  return drainStream(stream);
}

// Host-backed bytes are the allocation itself; false when `pointer` is not inside one registration.
bool copyMirrored(void *destination, const void *source, uintptr_t pointer, size_t size) {
  std::scoped_lock const lock{mirrorMutex};
  if (!mirrors.find(pointer, size)) return false;
  if (size != 0) std::memmove(destination, source, size);
  return true;
}

struct CudaArray {
  CUdeviceptr device;
  size_t width;
  size_t height;
  size_t depth;
  size_t pitch;
  CUarray_format format;
  unsigned channels;
  unsigned flags;
  unsigned dimensions;
};

CudaArray *arrayOf(CUarray handle) { return reinterpret_cast<CudaArray *>(handle); }

bool sizeAdd(size_t left, size_t right, size_t *result) {
  if (right > SIZE_MAX - left) return false;
  *result = left + right;
  return true;
}

bool sizeMul(size_t left, size_t right, size_t *result) {
  if (left != 0 && right > SIZE_MAX / left) return false;
  *result = left * right;
  return true;
}

size_t formatBytes(CUarray_format format) {
  switch (format) {
    case CU_AD_FORMAT_UNSIGNED_INT8:
    case CU_AD_FORMAT_SIGNED_INT8: return 1;
    case CU_AD_FORMAT_UNSIGNED_INT16:
    case CU_AD_FORMAT_SIGNED_INT16:
    case CU_AD_FORMAT_HALF: return 2;
    case CU_AD_FORMAT_UNSIGNED_INT32:
    case CU_AD_FORMAT_SIGNED_INT32:
    case CU_AD_FORMAT_FLOAT: return 4;
    default: return 0;
  }
}

constexpr size_t KeplerRowAlignment = gemstone::texture::Layout::Kepler::Alignment;

bool keplerSurfaceArray(unsigned flags, size_t height) { return keplerDevice() && (flags & CUDA_ARRAY3D_SURFACE_LDST) && height != 0; }

struct ArrayLayout {
  size_t pitch;
  size_t bytes;
};

std::optional<ArrayLayout> arrayLayout(size_t width, size_t height, size_t depth, CUarray_format format, unsigned channels,
                                       unsigned flags) {
  if (depth != 0 && height == 0) return std::nullopt;
  const size_t actualHeight = height == 0 ? 1 : height;
  const size_t actualDepth = depth == 0 ? 1 : depth;
  const size_t elementBytes = formatBytes(format);
  size_t pitch = 0;
  size_t rows = 0;
  size_t bytes = 0;
  if (width == 0 || channels == 0 || elementBytes == 0 || !sizeMul(width, elementBytes, &pitch) || !sizeMul(pitch, channels, &pitch)
      || !sizeMul(actualDepth, actualHeight, &rows))
    return std::nullopt;
  if (keplerSurfaceArray(flags, height) && pitch > SIZE_MAX - (KeplerRowAlignment - 1)) return std::nullopt;
  if (keplerSurfaceArray(flags, height)) pitch = (pitch + KeplerRowAlignment - 1) / KeplerRowAlignment * KeplerRowAlignment;
  if (!sizeMul(pitch, rows, &bytes)) return std::nullopt;
  return ArrayLayout{.pitch = pitch, .bytes = bytes};
}

std::unique_ptr<CudaArray> describedArray(size_t width, size_t height, size_t depth, CUarray_format format, unsigned channels,
                                          unsigned flags, const ArrayLayout &layout, CUdeviceptr device) {
  std::unique_ptr<CudaArray> array{new (std::nothrow) CudaArray{}};
  if (!array) return nullptr;
  array->device = device;
  array->width = width;
  array->height = height == 0 ? 1 : height;
  array->depth = depth == 0 ? 1 : depth;
  array->pitch = layout.pitch;
  array->format = format;
  array->channels = channels;
  array->flags = flags;
  array->dimensions = 1;
  if (height != 0) array->dimensions = 2;
  if (depth != 0) array->dimensions = 3;
  return array;
}

CUresult arrayCreate(CUarray *handle, size_t width, size_t height, size_t depth, CUarray_format format, unsigned channels, unsigned flags) {
  if (!handle) return CUDA_ERROR_INVALID_VALUE;
  const auto layout = arrayLayout(width, height, depth, format, channels, flags);
  if (!layout) return CUDA_ERROR_INVALID_VALUE;
  CUdeviceptr device = 0;
  if (const auto status = cuMemAlloc_v2(&device, layout->bytes); status != CUDA_SUCCESS) return status;
  auto array = describedArray(width, height, depth, format, channels, flags, *layout, device);
  if (!array) {
    (void)cuMemFree_v2(device);
    return CUDA_ERROR_UNKNOWN;
  }
  *handle = reinterpret_cast<CUarray>(array.release());
  return CUDA_SUCCESS;
}

std::optional<CUdeviceptr> arrayAddress(CUarray handle, size_t offset, size_t count) {
  const auto *array = arrayOf(handle);
  if (!array) return std::nullopt;
  if (count == 0) return array->device;
  size_t end = 0;
  if (!sizeAdd(offset, count, &end) || end > array->pitch) return std::nullopt;
  return array->device + offset;
}

struct CudaMipmappedArray {
  CUdeviceptr device;
  std::vector<std::unique_ptr<CudaArray>> levels;
};

size_t levelExtent(size_t extent, unsigned level) { return std::max<size_t>(1, extent >> level); }

unsigned maximumLevels(size_t width, size_t height, size_t depth) {
  unsigned levels = 1;
  for (size_t largest = std::max({width, height, depth}); largest > 1; largest >>= 1)
    ++levels;
  return levels;
}

CUresult mipmappedArrayCreate(CUmipmappedArray *handle, const CUDA_ARRAY3D_DESCRIPTOR *descriptor, unsigned levels) {
  if (!handle || !descriptor) return CUDA_ERROR_INVALID_VALUE;
  const size_t width = descriptor->Width;
  const size_t height = descriptor->Height;
  const size_t depth = descriptor->Depth;
  const auto format = descriptor->Format;
  const auto channels = descriptor->NumChannels;
  const auto flags = descriptor->Flags;
  if (levels == 0 || levels > maximumLevels(width, height, depth)) return CUDA_ERROR_INVALID_VALUE;
  const bool layered = (flags & (CUDA_ARRAY3D_LAYERED | CUDA_ARRAY3D_CUBEMAP)) != 0;
  struct Level {
    size_t width, height, depth;
    ArrayLayout layout;
    size_t offset;
  };
  std::vector<Level> shapes;
  size_t total = 0;
  for (unsigned level = 0; level < levels; ++level) {
    const size_t levelHeight = height == 0 ? 0 : levelExtent(height, level);
    size_t levelDepth = 0;
    if (depth != 0) levelDepth = layered ? depth : levelExtent(depth, level);
    const auto layout = arrayLayout(levelExtent(width, level), levelHeight, levelDepth, format, channels, flags);
    size_t offset = 0;
    if (!layout || !sizeAdd(total, KeplerRowAlignment - 1, &offset)) return CUDA_ERROR_INVALID_VALUE;
    offset = offset / KeplerRowAlignment * KeplerRowAlignment;
    if (!sizeAdd(offset, layout->bytes, &total)) return CUDA_ERROR_INVALID_VALUE;
    shapes.push_back(
        Level{.width = levelExtent(width, level), .height = levelHeight, .depth = levelDepth, .layout = *layout, .offset = offset});
  }
  auto mipmapped = std::unique_ptr<CudaMipmappedArray>{new (std::nothrow) CudaMipmappedArray{}};
  if (!mipmapped) return CUDA_ERROR_UNKNOWN;
  if (const auto status = cuMemAlloc_v2(&mipmapped->device, total); status != CUDA_SUCCESS) return status;
  for (const auto &shape : shapes) {
    auto array =
        describedArray(shape.width, shape.height, shape.depth, format, channels, flags, shape.layout, mipmapped->device + shape.offset);
    if (!array) {
      (void)cuMemFree_v2(mipmapped->device);
      return CUDA_ERROR_UNKNOWN;
    }
    mipmapped->levels.push_back(std::move(array));
  }
  *handle = reinterpret_cast<CUmipmappedArray>(mipmapped.release());
  return CUDA_SUCCESS;
}

template <class Descriptor> CUresult createArray(CUarray *handle, const Descriptor *descriptor) {
  if (!descriptor) return CUDA_ERROR_INVALID_VALUE;
  if constexpr (requires { descriptor->Depth; })
    return arrayCreate(handle, descriptor->Width, descriptor->Height, descriptor->Depth, descriptor->Format, descriptor->NumChannels,
                       descriptor->Flags);
  else return arrayCreate(handle, descriptor->Width, descriptor->Height, 0, descriptor->Format, descriptor->NumChannels, 0);
}

template <class Descriptor> CUresult describeArray(Descriptor *descriptor, CUarray handle) {
  if (!descriptor || !handle) return CUDA_ERROR_INVALID_VALUE;
  const auto *array = arrayOf(handle);
  using Extent = decltype(descriptor->Width);
  constexpr bool volume = requires { descriptor->Depth; };
  constexpr auto maximum = std::numeric_limits<Extent>::max();
  if (array->width > maximum || array->height > maximum || (volume && array->depth > maximum)) return CUDA_ERROR_NOT_SUPPORTED;
  descriptor->Width = static_cast<Extent>(array->width);
  descriptor->Height = array->dimensions > 1 ? static_cast<Extent>(array->height) : 0;
  descriptor->Format = array->format;
  descriptor->NumChannels = array->channels;
  if constexpr (volume) {
    descriptor->Depth = array->dimensions > 2 ? static_cast<Extent>(array->depth) : 0;
    descriptor->Flags = array->flags;
  }
  return CUDA_SUCCESS;
}

template <class Pointer> void resolveUnified(CUmemorytype &type, CUdeviceptr device, Pointer &host) {
  if (type != CU_MEMORYTYPE_UNIFIED || !device) return;
  if (devicePointer(device)) {
    type = CU_MEMORYTYPE_DEVICE;
  } else {
    type = CU_MEMORYTYPE_HOST;
    host = reinterpret_cast<Pointer>(device);
  }
}

// Every copy shape runs as a one-slice-or-more volume; legacy descriptors widen into the current layout.
template <class Copy> CUDA_MEMCPY3D volumeCopy(const Copy &copy) {
  CUDA_MEMCPY3D volume{};
  volume.srcXInBytes = copy.srcXInBytes;
  volume.srcY = copy.srcY;
  volume.srcMemoryType = copy.srcMemoryType;
  volume.srcHost = copy.srcHost;
  volume.srcDevice = copy.srcDevice;
  volume.srcArray = copy.srcArray;
  volume.srcPitch = copy.srcPitch;
  volume.dstXInBytes = copy.dstXInBytes;
  volume.dstY = copy.dstY;
  volume.dstMemoryType = copy.dstMemoryType;
  volume.dstHost = copy.dstHost;
  volume.dstDevice = copy.dstDevice;
  volume.dstArray = copy.dstArray;
  volume.dstPitch = copy.dstPitch;
  volume.WidthInBytes = copy.WidthInBytes;
  volume.Height = copy.Height;
  if constexpr (requires { copy.Depth; }) {
    volume.srcZ = copy.srcZ;
    volume.srcLOD = copy.srcLOD;
    volume.reserved0 = copy.reserved0;
    volume.srcHeight = copy.srcHeight;
    volume.dstZ = copy.dstZ;
    volume.dstLOD = copy.dstLOD;
    volume.reserved1 = copy.reserved1;
    volume.dstHeight = copy.dstHeight;
    volume.Depth = copy.Depth;
  } else {
    volume.Depth = 1;
  }
  resolveUnified(volume.srcMemoryType, volume.srcDevice, volume.srcHost);
  resolveUnified(volume.dstMemoryType, volume.dstDevice, volume.dstHost);
  return volume;
}

bool volumeOffset(size_t z, size_t y, size_t slicePitch, size_t rowPitch, size_t x, size_t *offset) {
  return sizeMul(z, slicePitch, offset) && sizeMul(y, rowPitch, &slicePitch) && sizeAdd(*offset, slicePitch, offset)
         && sizeAdd(*offset, x, offset);
}

bool volumeBounds(size_t x, size_t y, size_t z, size_t rowPitch, size_t slicePitch, size_t width, size_t height, size_t depth,
                  size_t *base) {
  size_t end = 0;
  if (rowPitch < x || !sizeAdd(x, width, &end) || end > rowPitch || !volumeOffset(z, y, slicePitch, rowPitch, x, &end)) return false;
  if (depth > 0
      && (!sizeAdd(z, depth - 1, &end) || !sizeMul(end, slicePitch, &end) || !sizeAdd(end, y, &end) || !sizeMul(end, rowPitch, &end)
          || !sizeAdd(end, x, &end) || !sizeAdd(end, width, &end)))
    return false;
  if (height > 0
      && (!sizeAdd(y, height - 1, &end) || !sizeMul(end, rowPitch, &end) || !sizeAdd(end, x, &end) || !sizeAdd(end, width, &end)))
    return false;
  return volumeOffset(z, y, slicePitch, rowPitch, x, base);
}

bool volumeArrayBounds(const CudaArray *array, size_t x, size_t y, size_t z, size_t width, size_t height, size_t depth, size_t *base) {
  size_t end = 0;
  size_t slicePitch = 0;
  return sizeAdd(x, width, &end) && end <= array->pitch && sizeAdd(y, height, &end) && end <= array->height && sizeAdd(z, depth, &end)
         && end <= array->depth && sizeMul(array->pitch, array->height, &slicePitch)
         && volumeOffset(z, y, slicePitch, array->pitch, x, base);
}

struct CopySide {
  size_t rowPitch = 0;
  size_t slicePitch = 0;
  size_t base = 0;
};

std::optional<CopySide> copySide(CUmemorytype type, const CudaArray *array, size_t x, size_t y, size_t z, size_t pitch, size_t height,
                                 const CUDA_MEMCPY3D &copy) {
  CopySide side;
  if (type == CU_MEMORYTYPE_ARRAY) {
    if (!array || !volumeArrayBounds(array, x, y, z, copy.WidthInBytes, copy.Height, copy.Depth, &side.base)
        || !sizeMul(array->pitch, array->height, &side.slicePitch))
      return std::nullopt;
    side.rowPitch = array->pitch;
    return side;
  }
  if (type != CU_MEMORYTYPE_HOST && type != CU_MEMORYTYPE_DEVICE) return std::nullopt;
  // a single row ignores its pitch, as graph memcpy nodes built from 1D copies leave it zero
  if (pitch == 0 && copy.Height == 1 && copy.Depth == 1 && y == 0 && z == 0 && !sizeAdd(x, copy.WidthInBytes, &pitch)) return std::nullopt;
  side.rowPitch = pitch;
  size_t rows = 0;
  if (copy.Depth > 1 && height != 0 && (!sizeAdd(y, copy.Height, &rows) || rows > height)) return std::nullopt;
  if (!sizeMul(pitch, height == 0 ? copy.Height : height, &side.slicePitch)
      || !volumeBounds(x, y, z, pitch, side.slicePitch, copy.WidthInBytes, copy.Height, copy.Depth, &side.base))
    return std::nullopt;
  return side;
}

std::optional<size_t> volumeSpan(const CUDA_MEMCPY3D &copy, const CopySide &side) {
  size_t rows = 0;
  size_t slices = 0;
  size_t span = 0;
  if (!sizeMul(copy.Height - 1, side.rowPitch, &rows) || !sizeMul(copy.Depth - 1, side.slicePitch, &slices)
      || !sizeAdd(copy.WidthInBytes, rows, &span) || !sizeAdd(span, slices, &span))
    return std::nullopt;
  return span;
}

std::optional<RemoteVolume> remoteVolume(CUdeviceptr device, const CopySide &side, const CUDA_MEMCPY3D &copy) {
  const auto span = volumeSpan(copy, side);
  if (!span) return std::nullopt;
  const auto start = device + side.base;
  const auto binding = pointerBinding(start);
  if (!binding || binding->remaining < *span) return std::nullopt;
  {
    std::scoped_lock const lock{mirrorMutex};
    // host-backed mirrors are copied locally by copyMirrored, never over RPC
    if (mirrors.find(start, *span)) return std::nullopt;
  }
  return RemoteVolume{.allocation = AllocationId{static_cast<int64_t>(binding->allocation)},
                      .rectangle = {.offset = binding->offset,
                                    .rowBytes = copy.WidthInBytes,
                                    .rowCount = copy.Height,
                                    .sliceCount = copy.Depth,
                                    .rowPitch = side.rowPitch,
                                    .slicePitch = side.slicePitch}};
}

// nullopt leaves the copy to the row-by-row path, which also reports any error; otherwise the value is the transfer result
std::optional<CUresult> copyVolumeRectangles(const CUDA_MEMCPY3D &copy, const CopySide &source, const CopySide &destination,
                                             const CudaArray *srcArray, const CudaArray *dstArray) {
  const bool fromHost = copy.srcMemoryType == CU_MEMORYTYPE_HOST;
  const bool toHost = copy.dstMemoryType == CU_MEMORYTYPE_HOST;
  if (fromHost && toHost) return std::nullopt;
  const auto origin =
      fromHost ? std::nullopt : remoteVolume(copy.srcMemoryType == CU_MEMORYTYPE_ARRAY ? srcArray->device : copy.srcDevice, source, copy);
  const auto target = toHost
                          ? std::nullopt
                          : remoteVolume(copy.dstMemoryType == CU_MEMORYTYPE_ARRAY ? dstArray->device : copy.dstDevice, destination, copy);
  if ((!fromHost && !origin) || (!toHost && !target)) return std::nullopt;
  if (fromHost) {
    if (!copy.srcHost) return std::nullopt;
    return uploadVolume(*target, static_cast<const unsigned char *>(copy.srcHost) + source.base, source.rowPitch, source.slicePitch);
  }
  if (toHost) {
    if (!copy.dstHost) return std::nullopt;
    return downloadVolume(*origin, static_cast<unsigned char *>(copy.dstHost) + destination.base, destination.rowPitch,
                          destination.slicePitch);
  }
  size_t packedSlice = 0;
  size_t packedBytes = 0;
  if (!sizeMul(copy.WidthInBytes, copy.Height, &packedSlice) || !sizeMul(packedSlice, copy.Depth, &packedBytes)) return std::nullopt;
  const std::unique_ptr<unsigned char[]> staging{new (std::nothrow) unsigned char[packedBytes]};
  if (!staging) return std::nullopt;
  const auto status = downloadVolume(*origin, staging.get(), copy.WidthInBytes, packedSlice);
  return status == CUDA_SUCCESS ? uploadVolume(*target, staging.get(), copy.WidthInBytes, packedSlice) : status;
}

CUresult copyVolume(const CUDA_MEMCPY3D &copy) {
  if (const auto pending = waitCommands(); pending != CUDA_SUCCESS) return pending;
  if (copy.WidthInBytes == 0 || copy.Height == 0 || copy.Depth == 0) return CUDA_SUCCESS;
  const auto *srcArray = arrayOf(copy.srcArray);
  const auto *dstArray = arrayOf(copy.dstArray);
  const auto source = copySide(copy.srcMemoryType, srcArray, copy.srcXInBytes, copy.srcY, copy.srcZ, copy.srcPitch, copy.srcHeight, copy);
  const auto destination =
      copySide(copy.dstMemoryType, dstArray, copy.dstXInBytes, copy.dstY, copy.dstZ, copy.dstPitch, copy.dstHeight, copy);
  if (!source || !destination) return CUDA_ERROR_INVALID_VALUE;
  if (const auto status = copyVolumeRectangles(copy, *source, *destination, srcArray, dstArray)) return *status;

  const auto row = std::unique_ptr<unsigned char[]>{new (std::nothrow) unsigned char[copy.WidthInBytes]};
  if (!row) return CUDA_ERROR_UNKNOWN;
  for (size_t z = 0; z < copy.Depth; ++z) {
    for (size_t y = 0; y < copy.Height; ++y) {
      size_t sourceOffset = 0;
      size_t destinationOffset = 0;
      if (!volumeOffset(z, y, source->slicePitch, source->rowPitch, source->base, &sourceOffset)
          || !volumeOffset(z, y, destination->slicePitch, destination->rowPitch, destination->base, &destinationOffset))
        return CUDA_ERROR_INVALID_VALUE;
      if (copy.srcMemoryType == CU_MEMORYTYPE_HOST) {
        if (!copy.srcHost) return CUDA_ERROR_INVALID_VALUE;
        std::memcpy(row.get(), static_cast<const unsigned char *>(copy.srcHost) + sourceOffset, copy.WidthInBytes);
      } else {
        const CUdeviceptr device = copy.srcMemoryType == CU_MEMORYTYPE_ARRAY ? srcArray->device : copy.srcDevice;
        if (const auto status = cuMemcpyDtoH_v2(row.get(), device + sourceOffset, copy.WidthInBytes); status != CUDA_SUCCESS) return status;
      }
      if (copy.dstMemoryType == CU_MEMORYTYPE_HOST) {
        if (!copy.dstHost) return CUDA_ERROR_INVALID_VALUE;
        std::memcpy(static_cast<unsigned char *>(copy.dstHost) + destinationOffset, row.get(), copy.WidthInBytes);
      } else {
        const CUdeviceptr device = copy.dstMemoryType == CU_MEMORYTYPE_ARRAY ? dstArray->device : copy.dstDevice;
        if (const auto status = cuMemcpyHtoD_v2(device + destinationOffset, row.get(), copy.WidthInBytes); status != CUDA_SUCCESS)
          return status;
      }
    }
  }
  return CUDA_SUCCESS;
}

template <class Copy> CUresult copyNow(const Copy *copy) { return copy ? copyVolume(volumeCopy(*copy)) : CUDA_ERROR_INVALID_VALUE; }

std::optional<CopySide> hostSource(const CUDA_MEMCPY3D &copy) {
  if (copy.srcMemoryType != CU_MEMORYTYPE_HOST || !copy.srcHost) return std::nullopt;
  return copySide(CU_MEMORYTYPE_HOST, nullptr, copy.srcXInBytes, copy.srcY, copy.srcZ, copy.srcPitch, copy.srcHeight, copy);
}

bool awaitsHost(const CUDA_MEMCPY3D &copy) {
  if (copy.WidthInBytes == 0 || copy.Height == 0 || copy.Depth == 0) return false;
  if (copy.dstMemoryType != CU_MEMORYTYPE_HOST) {
    const auto source = hostSource(copy);
    return source && managedHost(static_cast<const unsigned char *>(copy.srcHost) + source->base);
  }
  if (copy.srcMemoryType == CU_MEMORYTYPE_HOST) return true;
  const auto destination =
      copySide(CU_MEMORYTYPE_HOST, nullptr, copy.dstXInBytes, copy.dstY, copy.dstZ, copy.dstPitch, copy.dstHeight, copy);
  if (!destination || !copy.dstHost) return false;
  const auto span = volumeSpan(copy, *destination);
  return span && unlockedHost(static_cast<const unsigned char *>(copy.dstHost) + destination->base, *span);
}

std::shared_ptr<const std::vector<uint8_t>> stagePageableSource(CUDA_MEMCPY3D &copy) {
  if (copy.WidthInBytes == 0 || copy.Height == 0 || copy.Depth == 0) return nullptr;
  const auto side = hostSource(copy);
  if (!side) return nullptr;
  const auto span = volumeSpan(copy, *side);
  const auto *const first = static_cast<const uint8_t *>(copy.srcHost) + side->base;
  if (!span || !pageableHost(first, *span)) return nullptr;
  auto staged = std::make_shared<std::vector<uint8_t>>();
  staged->reserve(copy.WidthInBytes * copy.Height * copy.Depth);
  for (size_t z = 0; z < copy.Depth; ++z)
    for (size_t y = 0; y < copy.Height; ++y) {
      const auto *const row = first + (z * side->slicePitch) + (y * side->rowPitch);
      staged->insert(staged->end(), row, row + copy.WidthInBytes);
    }
  copy.srcHost = staged->data();
  copy.srcXInBytes = copy.srcY = copy.srcZ = 0;
  copy.srcPitch = copy.WidthInBytes;
  copy.srcHeight = copy.Height;
  return staged;
}

bool nullSource(const CUDA_MEMCPY3D &copy) {
  if (copy.WidthInBytes == 0 || copy.Height == 0 || copy.Depth == 0) return false;
  if (copy.srcMemoryType == CU_MEMORYTYPE_HOST) return !copy.srcHost;
  if (copy.srcMemoryType == CU_MEMORYTYPE_DEVICE || copy.srcMemoryType == CU_MEMORYTYPE_UNIFIED) return copy.srcDevice == 0;
  return false;
}

bool nullDestination(const CUDA_MEMCPY3D &copy) {
  if (copy.WidthInBytes == 0 || copy.Height == 0 || copy.Depth == 0) return false;
  if (copy.dstMemoryType == CU_MEMORYTYPE_HOST) return !copy.dstHost;
  if (copy.dstMemoryType == CU_MEMORYTYPE_DEVICE || copy.dstMemoryType == CU_MEMORYTYPE_UNIFIED) return copy.dstDevice == 0;
  return false;
}

bool knownMemoryType(CUmemorytype type) {
  return type == CU_MEMORYTYPE_HOST || type == CU_MEMORYTYPE_DEVICE || type == CU_MEMORYTYPE_ARRAY || type == CU_MEMORYTYPE_UNIFIED;
}

template <class Copy> CUresult copyAsync(const Copy *copy, CUstream stream) {
  if (!copy) return CUDA_ERROR_INVALID_VALUE;
  auto volume = volumeCopy(*copy);
  if (volume.WidthInBytes != 0 && volume.Height != 0 && volume.Depth != 0
      && (!knownMemoryType(volume.srcMemoryType) || !knownMemoryType(volume.dstMemoryType)))
    return CUDA_ERROR_INVALID_VALUE;
  if (nullSource(volume) || nullDestination(volume)) return CUDA_ERROR_INVALID_VALUE;
  const bool awaited = awaitsHost(volume);
  std::shared_ptr<const std::vector<uint8_t>> staged;
  if (!awaited && !streamDeferred(stream)) {
    try {
      staged = stagePageableSource(volume);
    } catch (...) {
      return CUDA_ERROR_OUT_OF_MEMORY;
    }
  }
  return awaitHostCopy(stream, enqueueCommand(stream, Kind::Memcpy, [volume, staged] { return copyVolume(volume); }), awaited);
}

template <class T> CUresult memsetNow(CUdeviceptr destination, T value, size_t count) {
  if (destination % sizeof(T) != 0) return CUDA_ERROR_INVALID_VALUE;
  if (count > std::numeric_limits<size_t>::max() / sizeof(T)) return CUDA_ERROR_INVALID_VALUE;
  if (const size_t bytes = count * sizeof(T); bytes != 0) {
    if (const auto binding = pointerBinding(destination)) {
      if (bytes > binding->remaining) return CUDA_ERROR_INVALID_VALUE;
    } else if (const auto freed = freedBinding(destination)) {
      if (bytes > freed->remaining) return CUDA_ERROR_INVALID_VALUE;
      return CUDA_SUCCESS;
    } else {
      return destination == 0 ? CUDA_ERROR_INVALID_VALUE : CUDA_ERROR_ILLEGAL_ADDRESS;
    }
  }
  constexpr size_t chunkBytes = size_t{4} << 20;
  const size_t chunk = std::max<size_t>(1, chunkBytes / sizeof(T));
  try {
    const std::vector<T> buffer(std::min(count, chunk), value);
    while (count > 0) {
      const size_t elements = std::min(count, buffer.size());
      if (const auto status = cuMemcpyHtoD_v2(destination, buffer.data(), elements * sizeof(T)); status != CUDA_SUCCESS) return status;
      destination += elements * sizeof(T);
      count -= elements;
    }
    return CUDA_SUCCESS;
  } catch (...) {
    return CUDA_ERROR_UNKNOWN;
  }
}

template <class T> CUresult memset2D(CUdeviceptr destination, size_t pitch, T value, size_t width, size_t height) {
  if (width == 0 || height == 0) return CUDA_SUCCESS;
  if (height > 1 && width > pitch / sizeof(T)) return CUDA_ERROR_INVALID_VALUE;
  for (size_t row = 0; row < height; ++row)
    if (const auto status = memsetNow(destination + (row * pitch), value, width); status != CUDA_SUCCESS) return status;
  return CUDA_SUCCESS;
}

struct Global {
  std::string name;
  CUdeviceptr address{};
  size_t size{};
  bool registered{};
};

struct GlobalRegion {
  CUdeviceptr address{};
  uint64_t allocation{};
  size_t size{};
  size_t used{};
};

std::atomic<uint32_t> moduleSerials{0};

struct Module {
  CUcontext context = activeContext();
  uint32_t serial = ++moduleSerials;
  bool loadedByTools = false;
  bool library = false;
  uint64_t program{};
  ProgramEncoding encoding = ProgramEncoding::PTXText;
  const void *deferredImage = nullptr;
  CUresult loadError = CUDA_SUCCESS;
  std::vector<uint8_t> ptxImage;
  std::vector<uint8_t> cubin;
  int binaryVersion = 0;
  std::recursive_mutex loadMutex;
  std::mutex mutex;
  std::vector<std::unique_ptr<Global>> globals;
  std::vector<GlobalRegion> globalRegions;
};

constexpr size_t GlobalRegionBytes = 1 << 16;
constexpr size_t GlobalAlignment = 256;

CUresult allocateGlobal(Module &owner, size_t size, CUdeviceptr *address, size_t *offset, size_t *regionIndex) {
  const size_t aligned = (size + GlobalAlignment - 1) & ~(GlobalAlignment - 1);
  for (size_t index = 0; index < owner.globalRegions.size(); ++index) {
    auto &region = owner.globalRegions[index];
    if (region.size - region.used < aligned) continue;
    *address = region.address + region.used;
    *offset = region.used;
    *regionIndex = index;
    region.used += aligned;
    return CUDA_SUCCESS;
  }
  GlobalRegion region;
  region.size = std::max(GlobalRegionBytes, aligned);
  if (const auto status = allocate(&region.address, region.size, &owner); status != CUDA_SUCCESS) return status;
  const auto binding = pointerBinding(region.address);
  if (!binding) {
    (void)cuMemFree_v2(region.address);
    return CUDA_ERROR_UNKNOWN;
  }
  region.allocation = binding->allocation;
  region.used = aligned;
  *address = region.address;
  *offset = 0;
  *regionIndex = owner.globalRegions.size();
  owner.globalRegions.push_back(region);
  return CUDA_SUCCESS;
}

struct Function {
  // PTX has virtual registers; use one synthetic allocation unit when no
  // physical register count is present. Cubins report their compiler metadata.
  int registerCount = 1;
  int sharedSizeBytes = 0;
  int constSizeBytes = 0;
  int localSizeBytes = 0;
  int maxThreadsPerBlock = device_limits::MaxThreadsPerBlock;
  std::optional<int> dynamicSharedLimit;
  std::optional<int> preferredCarveout;
  std::array<int, 3> clusterDimensions{};
  Module *module{};
  std::string name;
  bool device = false;
  std::vector<Parameter> parameters;
  std::atomic<bool> built{false};
};

std::vector<std::unique_ptr<Module>> modules;

std::optional<std::pair<CUdeviceptr, size_t>> moduleGlobalRange(CUdeviceptr pointer) {
  std::vector<Module *> snapshot;
  {
    const std::scoped_lock lock(stateMutex);
    for (const auto &module : modules)
      snapshot.push_back(module.get());
  }
  for (auto *module : snapshot) {
    const std::scoped_lock lock(module->mutex);
    if (const auto global = module->globals | find_cref([pointer](const auto &value) {
                              return pointer >= value->address && pointer - value->address < value->size;
                            }))
      return std::pair{global->get()->address, global->get()->size};
  }
  return std::nullopt;
}

std::vector<std::unique_ptr<Function>> functions;

constexpr std::array<uint16_t, 33> ToolsDomainCallbackCounts{0, 8,  105, 18, 5,  5, 877, 1024, 13, 4, 3,  4, 8, 11, 3,  14, 7,
                                                             5, 11, 30,  6,  22, 4, 2,   13,   4,  4, 10, 7, 5, 2,  15, 2};

using ToolsCallback = void (*)(void *argument, uint32_t domain, uint32_t callback, const void *params);

struct ToolsSubscriber {
  ToolsCallback callback;
  void *argument;
  std::set<std::pair<uint32_t, uint32_t>> enabled;
};

std::mutex toolsSubscriberMutex;
std::optional<ToolsSubscriber> toolsSubscriber;
std::array<std::atomic<bool>, ToolsDomainCallbackCounts.size()> toolsDomainEnabled{};

void toolsPublishEnabled() {
  std::array<bool, ToolsDomainCallbackCounts.size()> enabled{};
  if (toolsSubscriber)
    for (const auto &entry : toolsSubscriber->enabled)
      enabled[entry.first] = true;
  for (size_t domain = 0; domain < enabled.size(); ++domain)
    toolsDomainEnabled[domain].store(enabled[domain], std::memory_order_release);
}

constexpr uint32_t ToolsModuleDomain = 2;
constexpr uint32_t ToolsModuleLoaded = 17;
constexpr uint32_t ToolsModuleUnloading = 18;
constexpr uint32_t ToolsLaunchDomain = 3;
constexpr uint32_t ToolsLaunchBegin = 1;
constexpr uint32_t ToolsLaunchEnd = 9;
constexpr uint32_t ToolsModuleOriginDriver = 0;
constexpr uint32_t ToolsModuleOriginTools = 5;
constexpr uint32_t ToolsModuleFlavour = 2;

struct ToolsModuleLoadedParams {
  uint32_t size = sizeof(ToolsModuleLoadedParams);
  CUcontext context{};
  CUmodule module{};
  uint64_t reserved = 0;
  const void *image{};
  uint64_t imageBytes{};
  const char *api = "cuModuleLoadDataEx";
  uint32_t flavour = ToolsModuleFlavour;
  uint32_t reservedFlavour = 0;
  uint32_t origin{};
  std::array<uint64_t, 6> reservedWords{};
  std::array<uint64_t, 2> absent{~uint64_t{0}, ~uint64_t{0}};
};
static_assert(sizeof(ToolsModuleLoadedParams) == 0x88);

struct ToolsModuleUnloadingParams {
  uint32_t size = sizeof(ToolsModuleUnloadingParams);
  CUcontext context{};
  CUmodule module{};
  std::array<uint64_t, 2> reserved{};
};
static_assert(sizeof(ToolsModuleUnloadingParams) == 0x28);

struct ToolsLaunchRecord {
  std::array<uint64_t, 128> words{};
};

struct ToolsLaunchTail {
  uint64_t reportable = 1;
  std::array<uint64_t, 3> reserved{};
  uint64_t flag = uint64_t{1} << 32;
  std::array<uint64_t, 9> reserved2{};
  uint64_t gridXHigh{};
  uint64_t gridYZ{};
  uint64_t reserved3{};
  uint64_t gridXHighAgain{};
  uint64_t gridYZAgain{};
};

struct ToolsLaunchBeginParams {
  uint32_t size = 0x100;
  uint32_t reserved0{};
  CUcontext context{};
  CUstream stream{};
  CUmodule module{};
  CUfunction function{};
  uint64_t grid{};
  uint64_t block{};
  uint64_t depths{};
  uint64_t launch{};
  uint64_t descriptorA{};
  uint64_t reserved10{};
  uint64_t descriptorB{};
  uint64_t reserved12{};
  ToolsLaunchTail tail{};
};
static_assert(sizeof(ToolsLaunchBeginParams) == 0x100);

struct ToolsLaunchEndParams {
  uint32_t size = 0x40;
  uint32_t reserved0{};
  CUcontext context{};
  CUstream stream{};
  CUmodule module{};
  CUfunction function{};
  uint64_t launch{};
  uint64_t descriptorB{};
  uint64_t launchAgain{};
  uint64_t descriptorBAgain{};
  uint64_t descriptorA{};
  uint64_t reserved10{};
  uint64_t descriptorBAgain2{};
  uint64_t reserved12{};
  ToolsLaunchTail tail{};
};
static_assert(sizeof(ToolsLaunchEndParams) == 0x100);

constexpr uint32_t ToolsDriverDomain = 6;
static_assert(cupti::DriverCallbackCount <= ToolsDomainCallbackCounts[ToolsDriverDomain]);

struct ToolsDriverApiParams {
  uint32_t size = sizeof(ToolsDriverApiParams);
  uint32_t reserved0{};
  uint32_t contextUid{};
  uint32_t reserved1{};
  uint64_t reserved2{};
  uint64_t reserved3{};
  uint64_t correlationData{};
  void *functionReturnValue{};
  const char *functionName{};
  const void *functionParams{};
  CUcontext context{};
  uint64_t reserved9{};
  uint64_t phaseCallbackId{};
  uint64_t reserved11{};
  uint64_t reserved12{};
};
static_assert(sizeof(ToolsDriverApiParams) == 0x68);

std::atomic<uint64_t> toolsLaunches{0};

void fillLaunchRecord(ToolsLaunchRecord &record, uint64_t launch, std::array<unsigned, 3> grid, std::array<unsigned, 3> block,
                      unsigned shared) {
  auto &words = record.words;
  words[4] = launch;
  words[18] = (uint64_t{grid[1]} << 32) | grid[0];
  words[19] = (uint64_t{grid[0]} << 32) | grid[2];
  words[20] = (uint64_t{grid[2]} << 32) | grid[1];
  words[21] = (uint64_t{block[1]} << 32) | block[0];
  words[22] = block[2];
  words[40] = uint64_t{shared} << 32;
  words[72] = grid[1];
  words[73] = grid[2];
  words[74] = block[0];
  words[78] = block[2];
  words[79] = shared;
  words[86] = grid[0];
  words[88] = block[2];
  words[89] = shared;
  words[102] = block[1];
  words[103] = block[2];
  words[104] = shared;
}

template <class Params> void toolsNotify(uint32_t domain, uint32_t callback, const Params &params) {
  ToolsCallback deliver = nullptr;
  void *argument = nullptr;
  {
    const std::scoped_lock lock(toolsSubscriberMutex);
    if (!toolsSubscriber || !toolsSubscriber->enabled.contains({domain, callback})) return;
    deliver = toolsSubscriber->callback;
    argument = toolsSubscriber->argument;
  }
  deliver(argument, domain, callback, &params);
}

bool toolsCallbackEnabled(uint32_t domain, uint32_t callback) {
  if (!toolsDomainEnabled[domain].load(std::memory_order_acquire)) return false;
  const std::scoped_lock lock(toolsSubscriberMutex);
  return toolsSubscriber && toolsSubscriber->enabled.contains({domain, callback});
}

void toolsNotifyDriverPhase(uint32_t callback, uint32_t phase, const void *params, void *returnValue) {
  if (!toolsCallbackEnabled(ToolsDriverDomain, callback)) return;
  auto *const context = activeContext();
  toolsNotify(ToolsDriverDomain, callback,
              ToolsDriverApiParams{.contextUid = contextUidOf(context),
                                   .functionReturnValue = returnValue,
                                   .functionName = cupti::driverCallbackName(callback),
                                   .functionParams = params,
                                   .context = context,
                                   .phaseCallbackId = (uint64_t{phase} << 32) | callback});
}

const void *moduleImage(const Module &entry, size_t &size) {
  if (!entry.cubin.empty()) {
    size = entry.cubin.size();
    return entry.cubin.data();
  }
  size = entry.ptxImage.size();
  return entry.ptxImage.empty() ? nullptr : entry.ptxImage.data();
}

void toolsNotifyModuleLoaded(CUmodule handle, const Module &entry) {
  size_t size = 0;
  const void *image = moduleImage(entry, size);
  if (!image) return;
  toolsNotify(ToolsModuleDomain, ToolsModuleLoaded,
              ToolsModuleLoadedParams{.context = entry.context,
                                      .module = handle,
                                      .image = image,
                                      .imageBytes = size,
                                      .origin = entry.loadedByTools ? ToolsModuleOriginTools : ToolsModuleOriginDriver});
}

Module *findModule(const void *handle) {
  const std::scoped_lock lock(stateMutex);
  const auto entry = modules | find_cref([handle](const auto &module) { return module.get() == handle; });
  return entry ? entry->get().get() : nullptr;
}

Function *registeredFunction(const void *handle) {
  const auto entry = functions | find_cref([handle](const auto &function) { return function.get() == handle; });
  return entry ? entry->get().get() : nullptr;
}

Function *findFunction(const void *handle) {
  const std::scoped_lock lock(stateMutex);
  return registeredFunction(handle);
}

// A function and the cluster shape its attributes require, read under one lock.
std::pair<Function *, std::array<int, 3>> findLaunchFunction(const void *handle) {
  const std::scoped_lock lock(stateMutex);
  auto *entry = registeredFunction(handle);
  return {entry, entry ? entry->clusterDimensions : std::array<int, 3>{}};
}

struct KernelNodeParameters {
  CUDA_KERNEL_NODE_PARAMS params{};
  std::vector<std::vector<uint8_t>> arguments;
  std::vector<void *> pointers;
};

std::any keepKernelParameters(CUfunction function, unsigned gridX, unsigned gridY, unsigned gridZ, unsigned blockX, unsigned blockY,
                              unsigned blockZ, unsigned sharedMemoryBytes, void **kernelParams, void **extra) {
  auto kept = std::make_shared<KernelNodeParameters>();
  kept->params = {.func = function,
                  .gridDimX = gridX,
                  .gridDimY = gridY,
                  .gridDimZ = gridZ,
                  .blockDimX = blockX,
                  .blockDimY = blockY,
                  .blockDimZ = blockZ,
                  .sharedMemBytes = sharedMemoryBytes,
                  .kernelParams = kernelParams,
                  .extra = extra,
                  .kern = nullptr,
                  .ctx = nullptr};
  const auto [entry, required] = findLaunchFunction(function);
  if (entry && kernelParams) {
    for (size_t index = 0; index < entry->parameters.size(); ++index) {
      const auto *bytes = static_cast<const uint8_t *>(kernelParams[index]);
      if (!bytes) return kept;
      const auto width = static_cast<size_t>(entry->parameters[index].width.value);
      kept->arguments.emplace_back(bytes, bytes + width);
    }
    kept->pointers.reserve(kept->arguments.size());
    for (auto &argument : kept->arguments)
      kept->pointers.push_back(argument.data());
    kept->params.kernelParams = kept->pointers.data();
  }
  return kept;
}

// A kernel is built on its first launch, which reports a build failure the way a lazily loaded module does.
CUresult buildFunction(Function &function) {
  if (function.built.load()) return CUDA_SUCCESS;
  const auto built =
      client->call(BuildKernel{.program = ProgramId{static_cast<int64_t>(function.module->program)}, .kernelName = {function.name}});
  if (!built) {
    if (gemstone::traceEnabled("cuda")) std::fprintf(stderr, "Gemstone CUDA kernel build failed: %s\n", built.error().detail.c_str());
    return latchStatus(failureStatus(built.error().kind, function.module->encoding, CUDA_ERROR_LAUNCH_FAILED));
  }
  function.built.store(true);
  return CUDA_SUCCESS;
}

// Binding a global discards the kernels the service compiled for the module, so each builds again on its next launch.
void invalidateBuilds(const Module &module) {
  const std::scoped_lock lock(stateMutex);
  for (const auto &function : functions)
    if (function->module == &module) function->built.store(false);
}

size_t clusterAxis(CUfunction_attribute attribute) {
  if (attribute == CU_FUNC_ATTRIBUTE_REQUIRED_CLUSTER_WIDTH) return 0;
  if (attribute == CU_FUNC_ATTRIBUTE_REQUIRED_CLUSTER_HEIGHT) return 1;
  return 2;
}

CUresult functionClusterAttribute(CUfunction function, CUfunction_attribute attribute, int *value, bool write) {
  auto *const entry = findFunction(function);
  if (!entry) return CUDA_ERROR_INVALID_HANDLE;
  const size_t axis = clusterAxis(attribute);
  const std::scoped_lock lock(stateMutex);
  if (write) entry->clusterDimensions[axis] = *value;
  else *value = entry->clusterDimensions[axis];
  return CUDA_SUCCESS;
}

// The loaded object a module image came from, when the pointer lives in a mapped library or executable.
std::optional<std::string> imageModule(const void *image) {
  auto path = gemstone::platform::libraryPath(image);
  if (!path.empty()) return path;
  return std::nullopt;
}

// Fills in an unregistered or deferred module from its image and uploads it; the program is unloaded again on failure.
CUresult initialiseModule(Module &entry, const void *image, bool allowMetadataOnly) {
  const auto source = imageModule(image);
  auto encoding = ProgramEncoding::PTXText;
  std::optional<size_t> binarySize;
  std::optional<Fatbin> fatbin;
  std::vector<uint8_t> compiled;
  if (!ptxText(image)) {
    if (*static_cast<const unsigned char *>(image) == 0x7f) {
      binarySize = cubinImageSize(image);
      if (!binarySize) return CUDA_ERROR_INVALID_IMAGE;
      const int architecture = cubinArchitecture({static_cast<const char *>(image), *binarySize});
      if (deviceChosen() && architecture >= 35 && !binaryRuns(architecture, gemstone::device_identity::effectiveTargetVersion()))
        return CUDA_ERROR_NO_BINARY_FOR_GPU;
      encoding = ProgramEncoding::CUDACubin;
    } else {
      fatbin = parseFatbin(image);
      if (fatbin && noBinaryForDevice(*fatbin)) return CUDA_ERROR_NO_BINARY_FOR_GPU;
      image = executablePtx(fatbin);
      if (!image && fatbin && !fatbin->cubin.empty()) {
        image = fatbin->cubin.data();
        binarySize = fatbin->cubin.size();
        encoding = ProgramEncoding::CUDACubin;
      }
    }
    if (!image) {
      if (gemstone::traceEnabled("cuda")) std::fprintf(stderr, "Gemstone CUDA module has neither PTX nor a compatible cubin\n");
      return fatbin ? CUDA_ERROR_NOT_SUPPORTED : CUDA_ERROR_INVALID_IMAGE;
    }
  }
  const bool compileText =
      encoding == ProgramEncoding::PTXText && sassCodeRequired() && (fatbin ? !fatbin->metadataOnly : !allowMetadataOnly);

  const auto *imageText = static_cast<const char *>(image);
  auto size = binarySize ? *binarySize : static_cast<size_t>(std::find(imageText, imageText + MaximumPayload, '\0') - imageText);
  if (size == MaximumPayload || size > std::numeric_limits<uint32_t>::max()) return CUDA_ERROR_INVALID_VALUE;
  if (encoding == ProgramEncoding::PTXText && !sassCodeRequired()) {
    if (const auto error = ptxTargetError({imageText, size})) {
      if (gemstone::traceEnabled("cuda")) std::fprintf(stderr, "Gemstone CUDA module load failed: %s\n", error->c_str());
      return CUDA_ERROR_INVALID_PTX;
    }
  }
  if (compileText) {
    if (const auto status = compilePtx({std::string(imageText, size)}, compiled); status != CUDA_SUCCESS) return status;
    imageText = reinterpret_cast<const char *>(compiled.data());
    size = compiled.size();
    encoding = ProgramEncoding::CUDACubin;
  }

  entry.encoding = encoding;
  if (encoding == ProgramEncoding::CUDACubin) {
    const int architecture = cubinArchitecture({imageText, size});
    if (architecture >= 35) entry.binaryVersion = architecture;
    else if (fatbin && !compileText) entry.binaryVersion = fatbin->cubinTarget;
  }
  const auto *imageBytes = reinterpret_cast<const uint8_t *>(imageText);
  LoadProgram request{.encoding = encoding, .image = std::vector<uint8_t>(imageBytes, imageBytes + size), .source = source};
  auto loaded = client->call(request);
  if (!loaded) {
    if (gemstone::traceEnabled("cuda")) std::fprintf(stderr, "Gemstone CUDA module load failed: %s\n", loaded.error().detail.c_str());
    return failureStatus(loaded.error().kind, encoding, CUDA_ERROR_UNKNOWN);
  }
  entry.program = static_cast<uint64_t>(loaded.value().value);
  if (encoding == ProgramEncoding::CUDACubin) {
    entry.cubin = std::move(request.image);
  } else {
    entry.ptxImage.assign(imageBytes, imageBytes + size);
    if (fatbin) entry.cubin = deviceCubin(*fatbin);
  }
  return CUDA_SUCCESS;
}

// Compiler-generated tables can be referenced by kernels without a host cuModuleGetGlobal call. Bind every declared
// global before any launch.
CUresult bindDeclaredGlobals(CUmodule handle, const Module &entry, const std::vector<PendingManagedGlobal> *managedGlobals) {
  auto catalogue = client->call(DescribeProgram{ProgramId{static_cast<int64_t>(entry.program)}});
  if (!catalogue) return failureStatus(catalogue.error().kind, entry.encoding, CUDA_ERROR_UNKNOWN);
  for (const auto &symbol : catalogue.value().globals) {
    CUdeviceptr address = 0;
    if (const auto status = moduleGlobal(&address, nullptr, handle, symbol.name.value.c_str(), managedGlobals); status != CUDA_SUCCESS)
      return status;
  }
  return CUDA_SUCCESS;
}

CUresult loadModule(CUmodule *module, const void *image, bool allowMetadataOnly, bool byTools = false, std::vector<uint8_t> cubin = {},
                    const std::vector<PendingManagedGlobal> *managedGlobals = nullptr) noexcept {
  std::optional<uint64_t> loadedProgram;
  try {
    if (!module || !image) return CUDA_ERROR_INVALID_VALUE;
    if (const auto status = liveContext(CUDA_ERROR_INVALID_VALUE); status != CUDA_SUCCESS) return status;
    if (executionReady() != CUDA_SUCCESS) return CUDA_ERROR_NOT_INITIALIZED;

    auto entry = std::make_unique<Module>();
    entry->loadedByTools = byTools;
    if (const auto status = initialiseModule(*entry, image, allowMetadataOnly); status != CUDA_SUCCESS) return status;
    loadedProgram = entry->program;
    if (entry->cubin.empty()) entry->cubin = std::move(cubin);
    auto *const raw = entry.get();
    auto *const handle = reinterpret_cast<CUmodule>(raw);
    {
      const std::scoped_lock lock(stateMutex);
      modules.push_back(std::move(entry));
    }
    if (const auto status = bindDeclaredGlobals(handle, *raw, managedGlobals); status != CUDA_SUCCESS) {
      (void)cuModuleUnload(handle);
      return status;
    }
    *module = handle;
    toolsNotifyModuleLoaded(handle, *raw);
    return CUDA_SUCCESS;
  } catch (...) {
    if (loadedProgram) (void)unloadProgram(*loadedProgram);
    return CUDA_ERROR_UNKNOWN;
  }
}

bool inLoadedObject(const void *address) { return gemstone::platform::addressInLoadedImage(reinterpret_cast<uintptr_t>(address)); }

// A library's fatbin that lives in a loaded object outlives the library, so its parse and upload can wait for the first
// kernel or global lookup. Anything else is read now, as the caller may free it.
bool deferrableLibraryImage(const void *image) {
  const auto magic = *static_cast<const uint32_t *>(image);
  if (magic == FatbinMagic) return inLoadedObject(image);
  if (static_cast<int>(magic) != FatbinWrapperMagic) return false;
  const auto *wrapper = static_cast<const FatbinWrapper *>(image);
  return inLoadedObject(image) && wrapper->data && !wrapper->prelinked && inLoadedObject(wrapper->data);
}

CUresult loadModuleImage(CUmodule *module, const void *image, bool byTools = false);

CUresult loadLibraryImage(CUmodule *module, const void *image) noexcept {
  if (!module || !image) return CUDA_ERROR_INVALID_VALUE;
  try {
    CUresult refused = CUDA_SUCCESS;
    const bool deferred = deferrableLibraryImage(image);
    if (!deferred) {
      refused = loadModuleImage(module, image);
      if (refused == CUDA_SUCCESS) findModule(*module)->library = true;
      if (refused != CUDA_ERROR_NO_BINARY_FOR_GPU && refused != CUDA_ERROR_INVALID_PTX && refused != CUDA_ERROR_INVALID_IMAGE)
        return refused;
    }
    if (const auto status = liveContext(CUDA_ERROR_INVALID_VALUE); status != CUDA_SUCCESS) return status;
    if (executionReady() != CUDA_SUCCESS) return CUDA_ERROR_NOT_INITIALIZED;
    auto entry = std::make_unique<Module>();
    entry->deferredImage = deferred ? image : nullptr;
    entry->loadError = refused;
    entry->library = true;
    *module = reinterpret_cast<CUmodule>(entry.get());
    const std::scoped_lock lock(stateMutex);
    modules.push_back(std::move(entry));
    return CUDA_SUCCESS;
  } catch (...) {
    return CUDA_ERROR_UNKNOWN;
  }
}

// Uploads a deferred library on first use.
CUresult materialiseModule(CUmodule handle, Module &entry) noexcept {
  try {
    CUresult status = CUDA_SUCCESS;
    {
      const std::scoped_lock lock(entry.loadMutex);
      if (!entry.deferredImage) return entry.loadError;
      status = initialiseModule(entry, entry.deferredImage, true);
      if (status != CUDA_SUCCESS) return status;
      entry.deferredImage = nullptr;
      status = bindDeclaredGlobals(handle, entry, nullptr);
    }
    if (status != CUDA_SUCCESS) (void)cuModuleUnload(handle);
    else toolsNotifyModuleLoaded(handle, entry);
    return status;
  } catch (...) {
    return CUDA_ERROR_UNKNOWN;
  }
}

// Fatbins hand their executable PTX to the module loader; images without one fall back to their selected cubin.
CUresult loadModuleImage(CUmodule *module, const void *image, bool byTools) {
  if (!module || !image) return CUDA_ERROR_INVALID_VALUE;
  const auto fatbin = parseFatbin(image);
  if (!fatbin) return loadModule(module, image, false, byTools);
  const char *ptx = executablePtx(fatbin);
  return loadModule(module, ptx ? ptx : image, ptx && sassCodeRequired() && fatbin->metadataOnly, byTools,
                    ptx ? deviceCubin(*fatbin) : std::vector<uint8_t>{});
}

template <class Reference> CUresult moduleReference(Reference *reference, CUmodule module, const char *name) {
  if (!reference || !module || !name) return CUDA_ERROR_INVALID_VALUE;
  *reference = reinterpret_cast<Reference>(module);
  return CUDA_SUCCESS;
}

struct LinkState {
  std::vector<char> image;
  size_t size = 0;
  std::vector<std::string> modules;
  std::vector<uint8_t> cubin;
  char *errorLog = nullptr;
  size_t errorLogCapacity = 0;
  bool noBinary = false;
};

bool linksOnDevice(std::string_view cubin) {
  if (cubin.size() < sizeof(Elf64_Ehdr) || cubin.substr(0, 4) != std::string_view("\177ELF", 4)) return true;
  const int architecture = cubinArchitecture(cubin);
  return readNative<Elf64_Ehdr>(cubin.data()).e_type != ET_EXEC
         && (architecture < 35 || binaryRuns(architecture, gemstone::device_identity::effectiveTargetVersion()));
}

bool linkAppend(LinkState *state, const char *source, size_t sourceSize) {
  const size_t separator = state->size == 0 ? 0 : 1;
  if (state->size > MaximumImageSize - 1 - separator || sourceSize > MaximumImageSize - 1 - separator - state->size) return false;
  const size_t nextSize = state->size + separator + sourceSize;
  if (!gemstone::tryResize(state->image, nextSize + 1)) return false;
  if (separator != 0) state->image[state->size] = '\n';
  std::memcpy(state->image.data() + state->size + separator, source, sourceSize);
  state->image[nextSize] = '\0';
  state->size = nextSize;
  return true;
}

struct FatBinary {
  void *token = nullptr;
  CUmodule module = nullptr;
  std::string ptx;
  std::vector<uint8_t> cubin;
  std::optional<int> ptxVersion;
  bool noBinary = false;
};

struct RegisteredVariable {
  const void *hostVariable = nullptr;
  void **hostPointerAddress = nullptr;
  std::string deviceName;
  size_t size = 0;
  FatBinary *fatBinary = nullptr;
  bool managed = false;
};

struct RegisteredFunction {
  const void *hostFunction = nullptr;
  CUfunction deviceFunction = nullptr;
  std::string deviceName;
  FatBinary *fatBinary = nullptr;
};

struct LaunchConfiguration {
  dim3 grid;
  dim3 block;
  size_t sharedMemory = 0;
  cudaStream_t stream = nullptr;
  bool valid = false;
};

std::mutex registrationMutex;
std::vector<std::unique_ptr<FatBinary>> fatBinaries;
std::vector<std::unique_ptr<RegisteredFunction>> registeredFunctions;
std::vector<std::unique_ptr<RegisteredVariable>> registeredVariables;
thread_local LaunchConfiguration launchConfiguration{};
thread_local cudaError_t lastError = cudaSuccess;

extern "C" cudaError_t gemstone_cuda_record_error(cudaError_t status) noexcept {
  if (status != cudaSuccess) lastError = status;
  return status;
}

CUresult resolveManagedGlobal(RegisteredVariable &variable) {
  if (variable.hostPointerAddress && *variable.hostPointerAddress) {
    variable.hostVariable = *variable.hostPointerAddress;
    return CUDA_SUCCESS;
  }
  const std::vector<PendingManagedGlobal> managedGlobals{
      {.name = variable.deviceName.c_str(), .size = variable.size, .hostPointerAddress = variable.hostPointerAddress}};
  CUdeviceptr address = 0;
  size_t bytes = 0;
  auto status = moduleGlobal(&address, &bytes, variable.fatBinary->module, variable.deviceName.c_str(), &managedGlobals);
  if (status == CUDA_SUCCESS) {
    const auto metadata = pointerMetadata(address);
    if (metadata && metadata->managed()) variable.hostVariable = *variable.hostPointerAddress;
    else status = CUDA_ERROR_INVALID_VALUE;
  }
  return status;
}

CUresult activatePrimary(PrimaryContext &primary, int device) {
  if (contextIsLive(primary.context)) return CUDA_SUCCESS;
  if (const auto latched = stickyError.load(); latched != CUDA_SUCCESS) return latched;
  if (!primary.context) {
    const uint64_t handle = nextContext.fetch_add(1);
    if (handle == 0) return CUDA_ERROR_UNKNOWN;
    primary.context = reinterpret_cast<CUcontext>(static_cast<uintptr_t>(handle));
    std::scoped_lock const lock{contextMutex};
    primaryHandles.emplace(primary.context, device);
  }
  return trackContext(primary.context, device);
}

CUresult retainRuntimePrimary(int device, CUcontext &context) {
  if (executionShuttingDown.load()) return CUDA_ERROR_DEINITIALIZED;
  if (!validDevice(device)) return CUDA_ERROR_INVALID_DEVICE;
  std::scoped_lock const lock{primaryContextMutex};
  auto &primary = primaryContexts[device];
  if (const auto status = activatePrimary(primary, device); status != CUDA_SUCCESS)
    return stickyStatus(status) ? CUDA_ERROR_DEVICE_UNAVAILABLE : status;
  if (!std::exchange(primary.runtimeReference, true)) ++primary.references;
  context = primary.context;
  return CUDA_SUCCESS;
}

CUresult retainRuntimeContext(int device) {
  CUcontext context = nullptr;
  if (const auto status = retainRuntimePrimary(device, context); status != CUDA_SUCCESS) return status;
  implicitContext.store(context, std::memory_order_release);
  currentContext = context;
  return CUDA_SUCCESS;
}

CUresult ensureRuntimeContext() {
  const auto primary = primaryDeviceOf(currentContext);
  if (currentContext && !primary) return CUDA_SUCCESS;
  return retainRuntimeContext(primary ? *primary : chosenDevice());
}

CUresult runtimeStreamContext(CUstream stream) {
  if (const auto dropped = droppedStream(stream)) return *dropped;
  return ensureRuntimeContext();
}

// Callers hold registrationMutex.
CUresult loadFatBinary(FatBinary &fat) {
  if (fat.module) return CUDA_SUCCESS;
  if (const auto status = ensureRuntimeContext(); status != CUDA_SUCCESS) return status;
  if (fat.noBinary) return CUDA_ERROR_NO_BINARY_FOR_GPU;
  if (fat.ptx.empty() && fat.cubin.empty()) return CUDA_ERROR_NOT_SUPPORTED;

  std::vector<PendingManagedGlobal> managedGlobals;
  for (const auto &variable : registeredVariables)
    if (variable->fatBinary == &fat && variable->managed)
      managedGlobals.push_back(
          {.name = variable->deviceName.c_str(), .size = variable->size, .hostPointerAddress = variable->hostPointerAddress});
  auto status = loadModule(&fat.module, fat.ptx.empty() ? static_cast<const void *>(fat.cubin.data()) : fat.ptx.c_str(), false, false,
                           fat.cubin, &managedGlobals);
  if (status == CUDA_SUCCESS) {
    for (const auto &variable : registeredVariables) {
      if (variable->fatBinary != &fat || !variable->managed) continue;
      status = resolveManagedGlobal(*variable);
      if (status != CUDA_SUCCESS) {
        if (gemstone::traceEnabled("cuda"))
          std::fprintf(stderr, "Gemstone CUDA managed global %s failed: %d\n", variable->deviceName.c_str(), static_cast<int>(status));
        break;
      }
    }
  }
  if (status != CUDA_SUCCESS) {
    if (gemstone::traceEnabled("cuda")) std::fprintf(stderr, "Gemstone CUDA fatbinary load failed: %d\n", static_cast<int>(status));
    for (const auto &variable : registeredVariables)
      if (variable->fatBinary == &fat && variable->managed) {
        if (variable->hostPointerAddress) *variable->hostPointerAddress = nullptr;
        variable->hostVariable = nullptr;
      }
    (void)cuModuleUnload(fat.module);
    fat.module = nullptr;
  }
  return status;
}

void releaseContextModules(CUcontext context) {
  std::vector<CUmodule> owned;
  {
    const std::scoped_lock lock(stateMutex);
    for (const auto &module : modules)
      if (module->context == context && !module->library) owned.push_back(reinterpret_cast<CUmodule>(module.get()));
  }
  if (owned.empty()) return;
  {
    std::scoped_lock const lock{registrationMutex};
    for (const auto &fat : fatBinaries)
      if (std::find(owned.begin(), owned.end(), fat->module) != owned.end()) fat->module = nullptr;
    for (const auto &function : registeredFunctions)
      if (!function->fatBinary->module) function->deviceFunction = nullptr;
  }
  for (auto *const module : owned) {
    std::erase_if(findModule(module)->globals, [](const auto &global) { return global->registered; });
    (void)unloadModule(module);
  }
}

std::optional<int> registeredPtxVersion(const void *function) {
  std::scoped_lock const lock{registrationMutex};
  std::optional<int> version;
  for (const auto &entry : registeredFunctions) {
    if (entry->hostFunction == function || entry->deviceFunction == function) {
      version = entry->fatBinary->ptxVersion;
      break;
    }
  }
  if (!version) version = configuredPtxVersion();
  if (!version && !fatBinaries.empty()) version = fatBinaries.front()->ptxVersion;
  return version ? version : std::optional{gemstone::device_identity::effectiveTargetVersion()};
}

// Resolves a host stub registered by __cudaRegisterFunction, loading its fatbin on first use; empty when unregistered.
std::optional<CUresult> registeredKernel(const void *hostFunction, CUfunction *kernel) {
  std::scoped_lock const lock{registrationMutex};
  const auto found = registeredFunctions | find_cref([hostFunction](const auto &entry) { return entry->hostFunction == hostFunction; });
  if (!found) return std::nullopt;
  auto &entry = *found->get();
  auto status = loadFatBinary(*entry.fatBinary);
  if (status == CUDA_SUCCESS && !entry.deviceFunction)
    status = cuModuleGetFunction(&entry.deviceFunction, entry.fatBinary->module, entry.deviceName.c_str());
  if (status == CUDA_SUCCESS) *kernel = entry.deviceFunction;
  return status;
}

CUresult functionAttributeTarget(const void *handle, Function **entry) {
  CUfunction kernel = nullptr;
  const auto registered = registeredKernel(handle, &kernel);
  if (registered && *registered != CUDA_SUCCESS) return *registered;
  *entry = findFunction(registered ? kernel : handle);
  return *entry ? CUDA_SUCCESS : CUDA_ERROR_INVALID_HANDLE;
}

CUresult functionField(const void *function, int Function::*field, int *value) {
  Function *entry = nullptr;
  if (const auto status = functionAttributeTarget(function, &entry); status != CUDA_SUCCESS) return status;
  *value = entry->*field;
  return CUDA_SUCCESS;
}

std::optional<int> functionVersion(const void *function) {
  CUfunction kernel = nullptr;
  const auto status = registeredKernel(function, &kernel);
  if (status && *status != CUDA_SUCCESS) return std::nullopt;
  const auto *const entry = findFunction(status ? kernel : function);
  if (entry && entry->module && entry->module->binaryVersion > 0) return entry->module->binaryVersion;
  return registeredPtxVersion(function);
}

gemstone::TargetLimits activeTargetLimits() {
  if (const auto device = gemstone::environment::selectedDevicePreset()) {
    if (const auto limits = gemstone::targetLimits(device->target)) return *limits;
  }
  const auto version = gemstone::device_identity::effectiveTargetVersion();
  return gemstone::targetLimits("sm_" + std::to_string(version)).value_or(gemstone::device_identity::newestTarget().second);
}

int activeMultiprocessorCount() { return deviceSpec().multiprocessors; }

CUresult occupancyMaxBlocks(int *blocks, int blockSize) {
  if (!blocks || blockSize <= 0) return CUDA_ERROR_INVALID_VALUE;
  const auto limits = activeTargetLimits();
  if (blockSize > limits.maxThreadsPerBlock) return CUDA_ERROR_INVALID_VALUE;
  const int warps = (blockSize + 31) / 32;
  *blocks = std::max(1, std::min(limits.maxBlocksPerMultiprocessor, limits.maxWarpsPerMultiprocessor / warps));
  return CUDA_SUCCESS;
}

int64_t registerAllocationPerSubgroup(const gemstone::TargetLimits &limits, int registers) {
  const int64_t bytes = static_cast<int64_t>(registers) * device_limits::WarpSize;
  return ((bytes + limits.registerGranule - 1) / limits.registerGranule) * limits.registerGranule;
}

int registerBlockLimit(const gemstone::TargetLimits &limits, int registers) {
  if (registers <= 0) return limits.maxThreadsPerBlock;
  const int64_t warps = limits.maxRegistersPerBlock / registerAllocationPerSubgroup(limits, registers);
  const int64_t aligned = warps / limits.partitions * limits.partitions;
  return static_cast<int>(std::min<int64_t>(limits.maxThreadsPerBlock, aligned * device_limits::WarpSize));
}

CUresult functionMaxThreads(const void *function, int *value) {
  int registers = 0;
  int maxThreads = 0;
  if (const auto status = functionField(function, &Function::registerCount, &registers); status != CUDA_SUCCESS) return status;
  if (const auto status = functionField(function, &Function::maxThreadsPerBlock, &maxThreads); status != CUDA_SUCCESS) return status;
  *value = std::min(maxThreads, registerBlockLimit(activeTargetLimits(), registers));
  return CUDA_SUCCESS;
}

int effectiveMaxDynamicShared(const Function &function) {
  const std::scoped_lock lock{stateMutex};
  return function.dynamicSharedLimit.value_or(std::max(0, device_limits::MaxSharedMemoryPerBlock - function.sharedSizeBytes));
}

CUresult setFunctionDynamicSharedLimit(Function &function, int value) {
  if (value < 0) return CUDA_ERROR_INVALID_VALUE;
  const auto limits = activeTargetLimits();
  if (static_cast<int64_t>(value) + function.sharedSizeBytes > limits.maxSharedMemoryPerBlock) return CUDA_ERROR_INVALID_VALUE;
  function.dynamicSharedLimit = value;
  return CUDA_SUCCESS;
}

CUresult setFunctionAttribute(Function &entry, CUfunction_attribute attribute, int value) {
  const std::scoped_lock lock{stateMutex};
  switch (attribute) {
    case CU_FUNC_ATTRIBUTE_MAX_DYNAMIC_SHARED_SIZE_BYTES: return setFunctionDynamicSharedLimit(entry, value);
    case CU_FUNC_ATTRIBUTE_PREFERRED_SHARED_MEMORY_CARVEOUT:
      if (value < CU_SHAREDMEM_CARVEOUT_DEFAULT || value > CU_SHAREDMEM_CARVEOUT_MAX_SHARED) return CUDA_ERROR_INVALID_VALUE;
      entry.preferredCarveout = value;
      return CUDA_SUCCESS;
    case CU_FUNC_ATTRIBUTE_REQUIRED_CLUSTER_WIDTH:
    case CU_FUNC_ATTRIBUTE_REQUIRED_CLUSTER_HEIGHT:
    case CU_FUNC_ATTRIBUTE_REQUIRED_CLUSTER_DEPTH: {
      if (value < 0) return CUDA_ERROR_INVALID_VALUE;
      if (value > 16 && activeTargetLimits().clusterLaunch) return CUDA_ERROR_INVALID_CLUSTER_SIZE;
      const size_t axis = clusterAxis(attribute);
      entry.clusterDimensions[axis] = value;
      return CUDA_SUCCESS;
    }
    default: return CUDA_SUCCESS;
  }
}

std::array<uint32_t, 3> clusterDimension(const CUlaunchAttribute &attribute) {
  return {attribute.value.clusterDim.x, attribute.value.clusterDim.y, attribute.value.clusterDim.z};
}

CUresult copyString(char *destination, int length, std::string_view source) {
  if (!destination || length <= 0) return CUDA_ERROR_INVALID_VALUE;
  const size_t size = std::min(source.size(), static_cast<size_t>(length) - 1);
  std::memcpy(destination, source.data(), size);
  destination[size] = '\0';
  return CUDA_SUCCESS;
}

const CudaErrorText *errorText(int status) {
  const auto found = ErrorTextRows | find_cref([status](const auto &text) { return text.value == status; });
  return found ? &found->get() : nullptr;
}

CUresult describeError(CUresult status, const char **text, const char *CudaErrorText::*field) {
  if (!text) return CUDA_ERROR_INVALID_VALUE;
  const auto *found = errorText(status);
  if (!found || !(found->*field)) return CUDA_ERROR_INVALID_VALUE;
  *text = found->*field;
  return CUDA_SUCCESS;
}

std::string timestamp() {
  const auto now = std::chrono::system_clock::now();
  const auto seconds = std::chrono::system_clock::to_time_t(now);
  const auto millis = std::chrono::duration_cast<std::chrono::milliseconds>(now.time_since_epoch()).count() % 1000;
  std::tm local{};
#ifdef _WIN32
  localtime_s(&local, &seconds);
#else
  localtime_r(&seconds, &local);
#endif
  char text[32];
  std::snprintf(text, sizeof text, "[%02d:%02d:%02d.%03d]", local.tm_hour, local.tm_min, local.tm_sec, static_cast<int>(millis));
  return text;
}

constexpr size_t DriverLogCapacity = 25600;

struct LogLine {
  CUlogIterator sequence;
  std::string text;
};

struct DriverLog {
  std::mutex mutex;
  std::deque<LogLine> lines;
  size_t bytes = 0;
  CUlogIterator next = 0;
  std::vector<std::unique_ptr<CUlogsCallbackEntry_st>> callbacks;
};

DriverLog driverLog;

void logMessage(const std::string &message) {
  std::vector<std::pair<CUlogsCallback, void *>> subscribers;
  {
    std::scoped_lock const lock(driverLog.mutex);
    std::string text = timestamp() + "[" + std::to_string(gemstone::platform::processId()) + "][CUDA][E] " + message + "\n";
    driverLog.bytes += text.size();
    driverLog.lines.push_back({.sequence = driverLog.next++, .text = std::move(text)});
    while (driverLog.bytes > DriverLogCapacity) {
      driverLog.bytes -= driverLog.lines.front().text.size();
      driverLog.lines.pop_front();
    }
    for (const auto &entry : driverLog.callbacks)
      subscribers.emplace_back(entry->callback, entry->data);
  }
  for (const auto &[callback, data] : subscribers) {
    std::string bare = message;
    callback(data, CU_LOG_LEVEL_ERROR, bare.data(), bare.size());
  }
}

CUresult reportFailure(CUresult status, const char *function) {
  logMessage("Returning " + std::to_string(status) + " (" + errorText(status)->driverName + ") from " + function);
  return status;
}

CUresult cudartLoadModuleImage(CUmodule *module, const void *image, bool allowEmpty) {
  const auto fatbin = parseFatbin(image, true);
  if (!fatbin || !fatbin->entriesValid) return CUDA_ERROR_NOT_SUPPORTED;
  if (noBinaryForDevice(*fatbin)) return CUDA_ERROR_NO_BINARY_FOR_GPU;
  const char *ptx = executablePtx(fatbin);
  if (ptx) return loadModule(module, ptx, sassCodeRequired() && fatbin->metadataOnly, false, deviceCubin(*fatbin));
  if (fatbin->incompatibleExecutable && !fatbin->compatibleExecutable) return CUDA_ERROR_NO_BINARY_FOR_GPU;
  if (!fatbin->cubin.empty()) return loadModule(module, fatbin->cubin.data(), false);
  if (!allowEmpty || !fatbin->metadataOnly) return CUDA_ERROR_NOT_SUPPORTED;
  return loadModule(module, emptyPtx().c_str(), true);
}

CUresult cudartGetModuleFromCubin(CUmodule *module, const void *fatbinWrapper) {
  if (!module) return CUDA_ERROR_NOT_SUPPORTED;
  return cudartLoadModuleImage(module, fatbinWrapper, false);
}

// The runtime asks the driver to materialise header-only fatbin records while bootstrapping libraries; they
// load as empty modules so a later lookup reports the ordinary missing-entry result.
CUresult cudartGetModuleFromCubinExt1(CUmodule *module, const void *fatbinWrapper, void *, void *, unsigned) {
  if (!module) return CUDA_ERROR_INVALID_VALUE;
  return cudartLoadModuleImage(module, fatbinWrapper, true);
}

void cudartInterfaceFn7(uintptr_t) {}

CUresult cudartGetModuleFromCubinExt2(const void *fatbinHeader, CUmodule *module, void *, void *, unsigned) {
  if (!module) return CUDA_ERROR_NOT_SUPPORTED;
  return cudartLoadModuleImage(module, fatbinHeader, false);
}

CUresult cudartLoadCompilers() { return CUDA_SUCCESS; }

const unsigned char CudartInterfaceId[16] = {0x6b, 0xd5, 0xfb, 0x6c, 0x5b, 0xf4, 0xe7, 0x4a,
                                             0x89, 0x87, 0xd9, 0x39, 0x12, 0xfd, 0x9d, 0xf9};
const unsigned char CudartLoggingId[16] = {0xf8, 0xcf, 0xf9, 0x51, 0x21, 0x46, 0x8b, 0x4e, 0xb9, 0xe2, 0xfb, 0x46, 0x9e, 0x7c, 0x0d, 0xd9};
const unsigned char CudartHandshakeCheckId[16] = {0xd4, 0x08, 0x20, 0x55, 0xbd, 0xe6, 0x70, 0x4b,
                                                  0x8d, 0x34, 0xba, 0x12, 0x3c, 0x66, 0xe1, 0xf2};
const unsigned char ToolsRuntimeCallbackHooksId[16] = {0xa0, 0x94, 0x79, 0x8c, 0x2e, 0x74, 0x2e, 0x74,
                                                       0x93, 0xf2, 0x08, 0x00, 0x20, 0x0c, 0x0a, 0x66};
const unsigned char ToolsTlsId[16] = {0x42, 0xd8, 0x5a, 0x81, 0x23, 0xf6, 0xcb, 0x47, 0x82, 0x98, 0xf6, 0xe7, 0x8a, 0x3a, 0xec, 0xdc};
const unsigned char ContextLocalStorageId[16] = {0xc6, 0x93, 0x33, 0x6e, 0x11, 0x21, 0xdf, 0x11,
                                                 0xa8, 0xc3, 0x68, 0xf3, 0x55, 0xd8, 0x95, 0x93};
const unsigned char ContextChecksId[16] = {0x26, 0x3e, 0x88, 0x60, 0x7c, 0xd2, 0x61, 0x43, 0x92, 0xf6, 0xbb, 0xd5, 0x00, 0x6d, 0xfa, 0x7e};
const unsigned char CuptiInterfaceId[16] = {0x17, 0x34, 0xdc, 0x26, 0x80, 0x0d, 0x47, 0x45, 0x87, 0x26, 0xc0, 0xf1, 0xe7, 0xdd, 0x8b, 0xca};

// Buffer sizes are fixed by the CUDA tools-runtime callback ABI.
constexpr size_t ToolsRuntimeCallbackBuffer1Words = 1024;
constexpr size_t ToolsRuntimeCallbackBuffer2Words = 14;

uint32_t toolsRuntimeCallbackBuffer1[ToolsRuntimeCallbackBuffer1Words];
uint32_t toolsRuntimeCallbackBuffer2[ToolsRuntimeCallbackBuffer2Words];

void toolsRuntimeCallbackGetBuffer1(void **pointer, size_t *size) {
  if (pointer) *pointer = toolsRuntimeCallbackBuffer1;
  if (size) *size = ToolsRuntimeCallbackBuffer1Words;
}

void toolsRuntimeCallbackGetBuffer2(void **pointer, size_t *size) {
  if (pointer) *pointer = toolsRuntimeCallbackBuffer2;
  if (size) *size = ToolsRuntimeCallbackBuffer2Words;
}

const void *cudartInterfaceTable[13] = {reinterpret_cast<const void *>(static_cast<uintptr_t>(13 * sizeof(void *))),
                                        reinterpret_cast<const void *>(gemstone::boundary::guarded<&cudartGetModuleFromCubin>()),
                                        reinterpret_cast<const void *>(gemstone_boundary_cuDevicePrimaryCtxRetain),
                                        nullptr,
                                        nullptr,
                                        nullptr,
                                        reinterpret_cast<const void *>(gemstone::boundary::guarded<&cudartGetModuleFromCubinExt1>()),
                                        reinterpret_cast<const void *>(cudartInterfaceFn7),
                                        reinterpret_cast<const void *>(gemstone::boundary::guarded<&cudartGetModuleFromCubinExt2>()),
                                        nullptr,
                                        nullptr,
                                        nullptr,
                                        reinterpret_cast<const void *>(cudartLoadCompilers)};

void cudartLog(const void *, int, const char *, void *) {}

void cudartSetLogMode(unsigned) {}

const void *cudartLoggingTable[3] = {reinterpret_cast<const void *>(static_cast<uintptr_t>(3 * sizeof(void *))),
                                     reinterpret_cast<const void *>(cudartLog), reinterpret_cast<const void *>(cudartSetLogMode)};

// CUDA libraries use this private table for a small typed query on their opaque driver metadata.
CUresult driverMetadataQuery(void *object, uint64_t *result) {
  if (!result) return CUDA_ERROR_UNKNOWN;
  *result = 0;
  if (!object) return CUDA_SUCCESS;
  if (contextIsLive(static_cast<CUcontext>(object))) {
    unsigned long long id = 0;
    const auto status = cuCtxGetId(static_cast<CUcontext>(object), &id);
    *result = id;
    return status;
  }
  const auto kind = readNative<uint32_t>(object);
  if (kind == 0) *result = readNative<uint32_t>(object, 0x60);
  else if (kind == 1) *result = readNative<uint64_t>(object, 0x60);
  return CUDA_SUCCESS;
}

// Private driver stream queries used for per-context workspace bookkeeping.
// The facade has no separate internal stream object; its public handle is the
// canonical identity, with CUDA's special streams normalised consistently.
CUresult driverStreamHandle(void *, CUstream stream, CUstream *result, int perThread) {
  if (!result) return CUDA_ERROR_INVALID_VALUE;
  if (stream == LegacyStream) stream = nullptr;
  if (!stream && perThread) stream = PerThreadStream;
  *result = stream;
  return CUDA_SUCCESS;
}

std::mutex toolsStreamMutex;
std::map<CUstream, CUcontext> toolsStreams;

std::optional<CUcontext> toolsStreamOwner(CUstream stream) {
  const std::scoped_lock lock(toolsStreamMutex);
  const auto found = toolsStreams.find(stream);
  return found == toolsStreams.end() ? std::nullopt : std::optional{found->second};
}

CUresult driverStreamId(void *context, CUstream stream, uint64_t *result) {
  if (!result) return CUDA_ERROR_INVALID_VALUE;
  if (const auto owner = toolsStreamOwner(stream)) {
    if (*owner != context) return CUDA_ERROR_INVALID_VALUE;
    const auto assigned = commands().streamId(stream);
    if (!assigned) return CUDA_ERROR_INVALID_HANDLE;
    *result = *assigned;
    return CUDA_SUCCESS;
  }
  static thread_local const unsigned char perThread = 0;
  if (stream == LegacyStream) *result = 0;
  else if (stream == PerThreadStream) *result = reinterpret_cast<uintptr_t>(&perThread);
  else *result = reinterpret_cast<uintptr_t>(stream);
  return CUDA_SUCCESS;
}

extern const void *cudartHandshakeCheckTable[3];

void cudartHandshakeTransform(uint32_t version, uint64_t unixSeconds, const void *handshakeFunction, uint8_t output[16]) {
  const gemstone::cuda::CudartHandshakeInput input = {.driverVersion = CUDA_VERSION,
                                                      .version = version,
                                                      .currentProcess = gemstone::platform::processId(),
                                                      .currentThread = gemstone::platform::currentThreadId(),
                                                      .cudartTable = cudartInterfaceTable,
                                                      .handshakeTable = cudartHandshakeCheckTable,
                                                      .handshakeFunction = handshakeFunction,
                                                      .unixSeconds = unixSeconds};
  std::vector<gemstone::cuda::CudartHandshakeDevice> devices;
  for (int ordinal = 0; ordinal < deviceCountValue(); ++ordinal) {
    gemstone::cuda::CudartHandshakeDevice device{};
    const auto physical = physicalDevice(ordinal);
    const auto uuid = gemstone::deviceUuid(physical);
    const auto pci = gemstone::devicePciAddress(physical);
    std::memcpy(device.uuid, uuid.data(), uuid.size());
    device.pciDomain = static_cast<int32_t>(pci.domain);
    device.pciBus = static_cast<int32_t>(pci.bus);
    device.pciDevice = static_cast<int32_t>(pci.device);
    devices.push_back(device);
  }
  gemstone::cuda::cudartHandshakeTransform(input, devices, output);
}

CUresult cudartHandshakeCheck(uint32_t version, uint64_t unixSeconds, uint64_t *result) {
  if (!result) return CUDA_ERROR_INVALID_VALUE;
  if (version % 10 == 0) {
    result[0] = uint64_t{0x3341181c03cb675c};
    result[1] = uint64_t{0x8ed383aa1f4cd1e8};
    return CUDA_SUCCESS;
  }
  if (version % 10 == 1) {
    result[0] = uint64_t{0x1841181c03cb675c};
    result[1] = uint64_t{0x8ed383aa1f4cd1e8};
    return CUDA_SUCCESS;
  }
  cudartHandshakeTransform(version, unixSeconds, reinterpret_cast<const void *>(cudartHandshakeCheck), reinterpret_cast<uint8_t *>(result));
  return CUDA_SUCCESS;
}

const void *cudartHandshakeCheckTable[3] = {reinterpret_cast<const void *>(static_cast<uintptr_t>(3 * sizeof(void *))),
                                            reinterpret_cast<const void *>(cudartHandshakeCheck), nullptr};

const void *toolsRuntimeCallbackHooksTable[7] = {reinterpret_cast<const void *>(static_cast<uintptr_t>(7 * sizeof(void *))),
                                                 nullptr,
                                                 reinterpret_cast<const void *>(toolsRuntimeCallbackGetBuffer1),
                                                 nullptr,
                                                 nullptr,
                                                 nullptr,
                                                 reinterpret_cast<const void *>(toolsRuntimeCallbackGetBuffer2)};

CUresult toolsTlsGet(void **value, void *, const void *, void *, void *, void *) {
  if (!value) return CUDA_ERROR_UNKNOWN;
  *value = nullptr;
  return CUDA_SUCCESS;
}

const void *toolsTlsTable[4] = {reinterpret_cast<const void *>(static_cast<uintptr_t>(4 * sizeof(void *))), nullptr,
                                reinterpret_cast<const void *>(toolsTlsGet), nullptr};

using ContextStorageDestructor = void (*)(void *, void *, void *);
struct ContextStorage {
  CUcontext context;
  void *key;
  void *value;
  ContextStorageDestructor destructor;
};
ContextStorage contextStorage[ContextCapacity];

ContextStorage *findContextStorage(CUcontext context, const void *key) {
  for (auto &entry : contextStorage)
    if (entry.context == context && entry.key == key) return &entry;
  return nullptr;
}

CUresult contextLocalStoragePut(CUcontext context, void *key, void *value, ContextStorageDestructor destructor) {
  context = context ? context : currentContext;
  if (!context || !key) return CUDA_ERROR_INVALID_VALUE;
  auto *entry = findContextStorage(context, key);
  if (!entry) entry = findContextStorage(nullptr, nullptr);
  if (!entry) return CUDA_ERROR_UNKNOWN;
  *entry = {.context = context, .key = key, .value = value, .destructor = destructor};
  return CUDA_SUCCESS;
}

CUresult contextLocalStorageDelete(CUcontext context, void *key) {
  context = context ? context : currentContext;
  if (!context || !key) return CUDA_ERROR_INVALID_VALUE;
  if (auto *entry = findContextStorage(context, key)) *entry = {};
  return CUDA_SUCCESS;
}

CUresult contextLocalStorageGet(void **value, CUcontext context, void *key) {
  context = context ? context : currentContext;
  if (!value || !key) return CUDA_ERROR_INVALID_VALUE;
  if (!context) return CUDA_ERROR_INVALID_CONTEXT;
  const auto *entry = findContextStorage(context, key);
  if (!entry) return CUDA_ERROR_INVALID_HANDLE;
  *value = entry->value;
  return CUDA_SUCCESS;
}

const void *contextLocalStorageTable[4] = {reinterpret_cast<const void *>(contextLocalStoragePut),
                                           reinterpret_cast<const void *>(contextLocalStorageDelete),
                                           reinterpret_cast<const void *>(contextLocalStorageGet), nullptr};

CUresult contextCheck(CUcontext, unsigned *result, const void **) {
  if (!result) return CUDA_ERROR_INVALID_VALUE;
  *result = 0;
  return CUDA_SUCCESS;
}

unsigned contextCheckFn3() { return 0; }

const void *contextChecksTable[4] = {reinterpret_cast<const void *>(static_cast<uintptr_t>(4 * sizeof(void *))), nullptr,
                                     reinterpret_cast<const void *>(contextCheck), reinterpret_cast<const void *>(contextCheckFn3)};

using ModuleEnumerationCallback = void (*)(void *user, void *function, void *aux);

// Calls back with each kernel of a module, returning how many; -1 for an unknown module.
int moduleEnumerateFunctions(const void *, CUmodule module, ModuleEnumerationCallback callback, void *user) {
  try {
    Module *owner = findModule(module);
    if (!owner) return -1;
    if (materialiseModule(module, *owner) != CUDA_SUCCESS) return -1;
    auto symbols = client->call(DescribeProgram{ProgramId{static_cast<int64_t>(owner->program)}});
    if (!symbols) return -1;
    int count = 0;
    for (const auto &kernel : symbols.value().kernels) {
      CUfunction function = nullptr;
      if (cuModuleGetFunction(&function, module, kernel.name.value.c_str()) != CUDA_SUCCESS) return -1;
      if (callback) callback(user, function, nullptr);
      ++count;
    }
    return count;
  } catch (...) {
    return -1;
  }
}

constexpr uint32_t ToolsModuleInfoSize = 0x28;
constexpr uint32_t ToolsModuleInfoVersion = 2;

class ContextBinding {
  CUcontext previous = currentContext;

public:
  explicit ContextBinding(CUcontext context) { currentContext = context; }
  ContextBinding(const ContextBinding &) = delete;
  ContextBinding &operator=(const ContextBinding &) = delete;
  ~ContextBinding() { currentContext = previous; }
};

template <class Visit> void forEachCubinSymbol(const std::vector<uint8_t> &cubin, const Visit &visit) {
  const void *const image = cubin.data();
  if (cubin.empty() || !cubinImageSize(image, cubin.size())) return;
  const auto header = readNative<Elf64_Ehdr>(image);
  const auto section = [&](uint64_t index) { return readNative<Elf64_Shdr>(image, header.e_shoff + (index * header.e_shentsize)); };
  for (uint16_t index = 0; index < header.e_shnum; ++index) {
    const auto table = section(index);
    if (table.sh_type != SHT_SYMTAB || table.sh_link >= header.e_shnum || table.sh_entsize < sizeof(Elf64_Sym)) continue;
    const auto strings = section(table.sh_link);
    for (uint64_t offset = 0; offset + sizeof(Elf64_Sym) <= table.sh_size; offset += table.sh_entsize) {
      const auto symbol = readNative<Elf64_Sym>(image, table.sh_offset + offset);
      if (symbol.st_name >= strings.sh_size) continue;
      const std::string_view text{static_cast<const char *>(image) + strings.sh_offset + symbol.st_name,
                                  static_cast<size_t>(strings.sh_size - symbol.st_name)};
      visit(offset / table.sh_entsize, symbol, text.substr(0, text.find('\0')));
    }
  }
}

constexpr unsigned char CudaSymbolManaged = 0x4;

bool declaredManaged(const Module &module, std::string_view name) {
  bool managed = false;
  if (module.ptxImage.empty()) {
    forEachCubinSymbol(module.cubin, [&](uint64_t, const Elf64_Sym &symbol, std::string_view candidate) {
      managed |= candidate == name && ELF64_ST_TYPE(symbol.st_info) == STT_OBJECT && (symbol.st_other & CudaSymbolManaged) != 0;
    });
    return managed;
  }
  const std::string_view text{reinterpret_cast<const char *>(module.ptxImage.data()), module.ptxImage.size()};
  constexpr std::string_view attribute = ".attribute(.managed)";
  for (auto at = text.find(attribute); at != std::string_view::npos && !managed; at = text.find(attribute, at + 1)) {
    auto declaration = text.substr(at + attribute.size());
    declaration = declaration.substr(0, declaration.find_first_of("[=;"));
    declaration = declaration.substr(0, declaration.find_last_not_of(" \t\r\n") + 1);
    managed = declaration.substr(declaration.find_last_of(" \t\r\n") + 1) == name;
  }
  return managed;
}

std::vector<std::pair<uint64_t, std::string>> cubinFunctions(const std::vector<uint8_t> &cubin) {
  std::vector<std::pair<uint64_t, std::string>> names;
  forEachCubinSymbol(cubin, [&](uint64_t index, const Elf64_Sym &symbol, std::string_view name) {
    if (ELF64_ST_TYPE(symbol.st_info) == STT_FUNC) names.emplace_back(index, name);
  });
  return names;
}

CUresult toolsModuleLoad(CUcontext context, CUmodule *module, const void *image, uint64_t, uint64_t, uint64_t) {
  if (!contextIsLive(context)) return CUDA_ERROR_INVALID_CONTEXT;
  if (!module) return CUDA_ERROR_INVALID_VALUE;
  if (!image) return CUDA_ERROR_INVALID_IMAGE;
  const ContextBinding binding(context);
  return loadModuleImage(module, image, true);
}

CUfunction deviceFunction(Module &owner, const std::string &name) {
  const std::scoped_lock lock(stateMutex);
  if (const auto existing =
          functions | find_cref([&](const auto &entry) { return entry->module == &owner && entry->name == name && entry->device; }))
    return reinterpret_cast<CUfunction>(existing->get().get());
  auto entry = std::make_unique<Function>();
  entry->module = &owner;
  entry->name = name;
  entry->device = true;
  auto *const handle = reinterpret_cast<CUfunction>(entry.get());
  functions.push_back(std::move(entry));
  return handle;
}

CUresult toolsModuleFunction(CUcontext, CUmodule module, const char *name, CUfunction *function) {
  if (!module || !name || !function) return CUDA_ERROR_INVALID_VALUE;
  *function = nullptr;
  const auto status = cuModuleGetFunction(function, module, name);
  auto *const owner = findModule(module);
  if (status != CUDA_ERROR_NOT_FOUND || !owner || !owner->loadedByTools) return status;
  if (!(cubinFunctions(owner->cubin) ^ exists([name](const auto &declared) { return declared.second == name; }))) return status;
  *function = deviceFunction(*owner, name);
  return CUDA_SUCCESS;
}

CUresult toolsFunctionAddress(CUfunction function, uint64_t *address) {
  if (!address) return CUDA_ERROR_INVALID_VALUE;
  if (!findFunction(function)) return CUDA_ERROR_INVALID_HANDLE;
  *address = reinterpret_cast<uintptr_t>(function);
  return CUDA_SUCCESS;
}

template <class Read> CUresult toolsModuleWord(CUmodule module, uint32_t *word, CUresult failure, Read read) {
  const auto *const found = findModule(module);
  if (!found || !word) return failure;
  *word = read(*found);
  return CUDA_SUCCESS;
}

CUresult toolsModuleOrigin(CUmodule module, uint32_t *origin) {
  return toolsModuleWord(module, origin, CUDA_ERROR_INVALID_VALUE,
                         [](const Module &found) { return found.loadedByTools ? ToolsModuleOriginTools : ToolsModuleOriginDriver; });
}

CUresult toolsModuleSerial(CUmodule module, uint32_t *serial) {
  return toolsModuleWord(module, serial, CUDA_ERROR_UNKNOWN, [](const Module &found) { return found.serial; });
}

CUresult toolsModuleFlavour(CUmodule module, uint32_t *flavour) {
  return toolsModuleWord(module, flavour, CUDA_ERROR_UNKNOWN, [](const Module &) { return ToolsModuleFlavour; });
}

CUresult toolsModuleImage(CUmodule module, const void **image, size_t *size) {
  auto *const found = findModule(module);
  if (!found || !image || !size) return CUDA_ERROR_INVALID_VALUE;
  if (const auto status = materialiseModule(module, *found); status != CUDA_SUCCESS) return status;
  size_t bytes = 0;
  const void *content = moduleImage(*found, bytes);
  if (!content) return CUDA_ERROR_NOT_SUPPORTED;
  *image = content;
  *size = bytes;
  return CUDA_SUCCESS;
}

CUresult toolsFunctionName(CUcontext, CUfunction function, const char **name) {
  const auto *const entry = findFunction(function);
  if (!entry || !name) return CUDA_ERROR_INVALID_VALUE;
  *name = entry->name.c_str();
  return CUDA_SUCCESS;
}

CUresult toolsFunctionSymbol(CUfunction function, uint64_t *index) {
  const auto *const entry = findFunction(function);
  if (!entry || !index) return CUDA_ERROR_UNKNOWN;
  const auto symbols = cubinFunctions(entry->module->cubin);
  const auto symbol = symbols ^ find([entry](const auto &declared) { return declared.second == entry->name; });
  if (!symbol) return CUDA_ERROR_NOT_SUPPORTED;
  *index = symbol->first;
  return CUDA_SUCCESS;
}

constexpr uint64_t ToolsLaunchRecordFlag = 0x80000;

CUresult toolsLaunchAccept(CUfunction function, uint64_t *out, uint32_t, uint32_t, uint32_t, uint64_t) {
  if (!findFunction(function)) return CUDA_ERROR_INVALID_HANDLE;
  if (!out) return CUDA_ERROR_INVALID_VALUE;
  return CUDA_SUCCESS;
}

CUresult toolsLaunchRecordBegin(uint64_t *record, CUfunction function, CUstream, uint32_t, uint32_t, uint32_t) {
  if (!findFunction(function)) return CUDA_ERROR_INVALID_HANDLE;
  if (!record) return CUDA_ERROR_INVALID_VALUE;
  record[59] = ToolsLaunchRecordFlag;
  record[60] = reinterpret_cast<uintptr_t>(record);
  return CUDA_SUCCESS;
}

CUresult toolsLaunchRecordInfo(uint64_t *record, CUfunction function, uint64_t *info, uint32_t, uint32_t, uint32_t) {
  if (!findFunction(function)) return CUDA_ERROR_INVALID_HANDLE;
  if (!record || !info) return CUDA_ERROR_INVALID_VALUE;
  const uint64_t gridX = record[18] & 0xffffffff;
  const uint64_t gridY = record[18] >> 32;
  const uint64_t gridZ = record[19] & 0xffffffff;
  const uint64_t blockX = record[21] & 0xffffffff;
  const uint64_t blockY = record[21] >> 32;
  const uint64_t blockZ = record[22];
  info[7] = blockX | (blockY << 32);
  info[8] = blockZ | (gridX << 32);
  info[9] = gridY | (gridZ << 32);
  info[20] = info[7];
  info[21] = info[8];
  info[22] = info[9];
  return CUDA_SUCCESS;
}

CUresult toolsStreamContext(CUstream stream, uint64_t *out, uint64_t, uint64_t, uint64_t, uint64_t) {
  if (!out) return CUDA_ERROR_INVALID_VALUE;
  CUcontext context = nullptr;
  if (const auto owner = toolsStreamOwner(stream)) context = *owner;
  else context = activeContext();
  if (!contextIsLive(context)) return CUDA_ERROR_INVALID_CONTEXT;
  *out = reinterpret_cast<uintptr_t>(context);
  return CUDA_SUCCESS;
}

struct ToolsLaunchTiming {
  uint64_t start;
  uint64_t end;
};

struct ToolsLaunchHistory {
  std::deque<ToolsLaunchTiming> timings;
  size_t unread = 0;
  size_t window = 0;
  bool sawBegin = false;
};

std::mutex toolsLaunchTimingMutex;
std::map<CUcontext, ToolsLaunchHistory> toolsLaunchTimings;
std::optional<CUcontext> toolsLastLaunchContext;

uint64_t hostNanoseconds() {
  return static_cast<uint64_t>(
      std::chrono::duration_cast<std::chrono::nanoseconds>(std::chrono::system_clock::now().time_since_epoch()).count());
}

void recordLaunchTiming(CUcontext context, uint64_t start, uint64_t end, bool began) {
  const std::scoped_lock lock(toolsLaunchTimingMutex);
  auto &history = toolsLaunchTimings[context];
  if (history.sawBegin && history.window > 0 && !began) return;
  if (began && !history.sawBegin) {
    history.sawBegin = true;
    history.timings.clear();
    history.unread = 0;
  }
  history.timings.push_back(ToolsLaunchTiming{.start = start, .end = end});
  ++history.unread;
  toolsLastLaunchContext = context;
  const size_t keep = std::max(history.unread, history.window);
  while (history.timings.size() > keep)
    history.timings.pop_front();
}

void forgetLaunchTimings(CUcontext context) {
  const std::scoped_lock lock(toolsLaunchTimingMutex);
  toolsLaunchTimings.erase(context);
  if (toolsLastLaunchContext == context) toolsLastLaunchContext.reset();
}

CUresult toolsLaunchTimingsQuery(CUcontext requestedContext, uint64_t, uint64_t, uint64_t offset, uint64_t *out, size_t bytes) {
  if (!out) return CUDA_ERROR_INVALID_VALUE;
  const size_t capacity = bytes / (4 * sizeof(uint64_t));
  if (capacity == 0) return CUDA_SUCCESS;
  const std::scoped_lock lock(toolsLaunchTimingMutex);
  auto found = requestedContext ? toolsLaunchTimings.find(requestedContext) : toolsLaunchTimings.end();
  if (found == toolsLaunchTimings.end() && toolsLastLaunchContext) found = toolsLaunchTimings.find(*toolsLastLaunchContext);
  if (found == toolsLaunchTimings.end()) return CUDA_SUCCESS;
  auto &history = found->second;
  auto &timings = history.timings;
  const size_t count = std::min(capacity, timings.size());
  const bool chunked = offset != 0 && history.unread > capacity;
  const size_t first = chunked ? timings.size() - history.unread : timings.size() - count;
  for (size_t index = 0; index < count; ++index) {
    out[4 * index] = timings[first + index].start;
    out[(4 * index) + 3] = timings[first + index].end;
  }
  if (chunked) {
    history.unread -= count;
    history.window = std::max(history.window, timings.size());
  } else if (history.unread > 0) {
    history.window = capacity;
    history.unread = 0;
  } else {
    history.window = std::max(history.window, capacity);
  }
  const size_t keep = std::max(history.unread, history.window);
  while (timings.size() > keep)
    timings.pop_front();
  return CUDA_SUCCESS;
}

struct ToolsModuleInfo {
  uint32_t size;
  uint32_t version;
  CUmodule module;
  const void *image;
  uint64_t imageBytes;
  uint64_t reserved;
};

struct ToolsModuleVisit {
  uint64_t reserved;
  CUcontext context;
  void (*callback)(void *argument, const ToolsModuleInfo *info);
  void *argument;
};

CUresult toolsContextModules(ToolsModuleVisit *visit) {
  if (!visit) return CUDA_ERROR_INVALID_VALUE;
  if (!contextIsLive(visit->context)) return CUDA_ERROR_INVALID_CONTEXT;
  std::vector<CUmodule> owned;
  {
    const std::scoped_lock lock(stateMutex);
    for (auto module = modules.rbegin(); module != modules.rend(); ++module)
      if ((*module)->context == visit->context) owned.push_back(reinterpret_cast<CUmodule>(module->get()));
  }
  if (visit->callback)
    for (auto *const module : owned) {
      const auto *const found = findModule(module);
      if (!found) continue;
      size_t imageBytes = 0;
      const void *image = moduleImage(*found, imageBytes);
      const ToolsModuleInfo info{.size = ToolsModuleInfoSize,
                                 .version = ToolsModuleInfoVersion,
                                 .module = module,
                                 .image = image,
                                 .imageBytes = imageBytes,
                                 .reserved = 0};
      visit->callback(visit->argument, &info);
    }
  return CUDA_SUCCESS;
}

constexpr uint32_t ToolsStreamNonBlocking = 1;

CUresult toolsStreamCreate(CUcontext context, uint32_t mode, uint32_t, uint64_t *handle) {
  if (!context || !handle || mode > ToolsStreamNonBlocking) return CUDA_ERROR_INVALID_VALUE;
  if (!contextIsLive(context)) return CUDA_ERROR_INVALID_CONTEXT;
  auto *const stream = static_cast<CUstream>(createStreamIn(context, (mode & ToolsStreamNonBlocking) != 0));
  {
    const std::scoped_lock lock(toolsStreamMutex);
    toolsStreams.emplace(stream, context);
  }
  *handle = reinterpret_cast<uintptr_t>(stream);
  return CUDA_SUCCESS;
}

CUresult toolsStreamWait(CUcontext, uint64_t handle) {
  if (!handle) return CUDA_ERROR_INVALID_VALUE;
  auto *const stream = reinterpret_cast<CUstream>(handle);
  if (!toolsStreamOwner(stream)) return CUDA_ERROR_INVALID_HANDLE;
  return queueStatus(commands().wait(commands().snapshot(stream)));
}

struct ToolsAllocation {
  CUdeviceptr device;
  size_t bytes;
};

std::mutex toolsAllocationMutex;
std::map<const void *, std::unique_ptr<ToolsAllocation>> toolsAllocations;

CUresult toolsAllocate(CUcontext context, size_t size, uint64_t *device, void **allocation) {
  if (!contextIsLive(context)) return CUDA_ERROR_INVALID_CONTEXT;
  if (!device) return CUDA_ERROR_UNKNOWN;
  CUdeviceptr pointer = 0;
  {
    const ContextBinding binding(context);
    if (const auto status = allocate(&pointer, size, nullptr); status != CUDA_SUCCESS) return status;
  }
  if (allocation) {
    auto record = std::make_unique<ToolsAllocation>(ToolsAllocation{.device = pointer, .bytes = size});
    *allocation = record.get();
    const std::scoped_lock lock(toolsAllocationMutex);
    toolsAllocations.emplace(record.get(), std::move(record));
  }
  *device = pointer;
  return CUDA_SUCCESS;
}

CUresult toolsCopyIn(CUcontext context, uint64_t handle, void *allocation, uint64_t offset, const void *source, size_t size) {
  if (!contextIsLive(context)) return CUDA_ERROR_INVALID_CONTEXT;
  if (!handle || (size != 0 && !source)) return CUDA_ERROR_INVALID_VALUE;
  auto *const stream = reinterpret_cast<CUstream>(handle);
  if (!toolsStreamOwner(stream)) return CUDA_ERROR_INVALID_HANDLE;
  ToolsAllocation target{};
  {
    const std::scoped_lock lock(toolsAllocationMutex);
    const auto found = toolsAllocations.find(allocation);
    if (found == toolsAllocations.end()) return CUDA_ERROR_INVALID_HANDLE;
    target = *found->second;
  }
  if (offset > target.bytes || size > target.bytes - offset) return CUDA_ERROR_INVALID_VALUE;
  if (size == 0) return CUDA_SUCCESS;
  return cuMemcpyHtoDAsync_v2(target.device + offset, source, size, stream);
}

constexpr size_t ToolsFillWords = 13;
constexpr uint32_t ToolsFillTag = 0x6c6c6966;

CUresult toolsEncodeFill(uint32_t **cursor, CUcontext context, uint64_t device, uint64_t value, uint64_t, size_t size, uint64_t) {
  if (!cursor || !*cursor) return CUDA_ERROR_INVALID_VALUE;
  if (!contextIsLive(context)) return CUDA_ERROR_INVALID_CONTEXT;
  uint32_t *const words = *cursor;
  std::fill_n(words, ToolsFillWords, uint32_t{0});
  words[0] = ToolsFillTag;
  words[1] = static_cast<uint32_t>(device);
  words[2] = static_cast<uint32_t>(device >> 32);
  words[3] = static_cast<uint32_t>(size);
  words[4] = static_cast<uint32_t>(static_cast<uint64_t>(size) >> 32);
  words[5] = static_cast<uint32_t>(value);
  *cursor = words + ToolsFillWords;
  return CUDA_SUCCESS;
}

CUresult toolsSubmitCommands(CUcontext context, uint32_t, uint64_t handle, const uint32_t *words, uint64_t count) {
  if (!contextIsLive(context)) return CUDA_ERROR_INVALID_CONTEXT;
  if (!handle || (count != 0 && !words)) return CUDA_ERROR_INVALID_VALUE;
  auto *const stream = reinterpret_cast<CUstream>(handle);
  if (!toolsStreamOwner(stream)) return CUDA_ERROR_INVALID_HANDLE;
  if (count == 0) return CUDA_SUCCESS;
  if (count != ToolsFillWords || words[0] != ToolsFillTag) return CUDA_ERROR_INVALID_VALUE;
  const CUdeviceptr device = (static_cast<uint64_t>(words[2]) << 32) | words[1];
  const size_t size = (static_cast<uint64_t>(words[4]) << 32) | words[3];
  return cuMemsetD8Async(device, static_cast<unsigned char>(words[5]), size, stream);
}

constexpr int ToolsDriverInitialised = 0;
constexpr int ToolsDriverDeinitialised = 1;
constexpr int ToolsDriverUninitialised = 2;

CUresult toolsDriverState(int *state) {
  if (!state) return CUDA_ERROR_INVALID_VALUE;
  if (executionShuttingDown.load()) *state = ToolsDriverDeinitialised;
  else *state = driverInitialised.load() ? ToolsDriverInitialised : ToolsDriverUninitialised;
  return CUDA_SUCCESS;
}

struct ToolsContextInfo {
  uint64_t size;
  CUcontext context;
  uint64_t reserved;
};

struct ToolsRunRequest {
  uint64_t first;
  int (*function)(void *, const ToolsContextInfo *);
  void *argument;
  uint64_t second;
  uint64_t third;
  uint64_t status;
};

CUresult toolsDriverVersion(int *version) { return cuDriverGetVersion(version); }

CUresult toolsDriverRun(ToolsRunRequest *request) {
  if (!request || !request->function) return CUDA_ERROR_INVALID_VALUE;
  if (auto *const context = activeContext()) {
    const ToolsContextInfo info{.size = sizeof(ToolsContextInfo), .context = context, .reserved = 0};
    request->function(request->argument, &info);
  }
  return CUDA_SUCCESS;
}

std::mutex toolsCallbackRegistryMutex;
void **toolsCallbacks = nullptr;
unsigned toolsCallbackCount = 0;

// The first caller's table and count stay registered for the process; later calls index into them.
CUresult toolsCallbackSlot(void **callback, void **callbacks, unsigned index, unsigned count) {
  if (!callback || !callbacks) return CUDA_ERROR_INVALID_HANDLE;
  std::scoped_lock const lock{toolsCallbackRegistryMutex};
  if (!toolsCallbacks) {
    toolsCallbacks = callbacks;
    toolsCallbackCount = count;
  }
  const bool present = index < toolsCallbackCount;
  *callback = present ? toolsCallbacks[index] : nullptr;
  return present ? CUDA_SUCCESS : CUDA_ERROR_INVALID_VALUE;
}

CUresult toolsProfilingTeardown(uint64_t, uint64_t, uint64_t, uint64_t, uint64_t, uint64_t) { return CUDA_SUCCESS; }

constexpr CUresult ToolsSubscriberLimitReached = static_cast<CUresult>(210);
constexpr uint32_t ToolsSubscriberFeatureCount = 23;
constexpr uint32_t ToolsSubscriberFirstId = 1;

CUresult toolsSubscriberWords(uint64_t *first, uint64_t *second, unsigned) {
  if (!first || !second) return CUDA_ERROR_INVALID_VALUE;
  *first = 0x21;
  *second = 0;
  return CUDA_SUCCESS;
}

CUresult toolsSubscriberCallbackCount(uint64_t *count, void **list, unsigned domain) {
  if (!count || !list) return CUDA_ERROR_INVALID_VALUE;
  *count = domain < ToolsDomainCallbackCounts.size() ? ToolsDomainCallbackCounts[domain] : 0;
  return CUDA_SUCCESS;
}

CUresult toolsSubscriberFeatureLimit(uint32_t *count) {
  if (!count) return CUDA_ERROR_INVALID_VALUE;
  *count = ToolsSubscriberFeatureCount;
  return CUDA_SUCCESS;
}

CUresult toolsSubscriberRegister(uint32_t *id, void *callback, void *argument) {
  if (!id || !callback) return CUDA_ERROR_INVALID_VALUE;
  std::scoped_lock const lock{toolsSubscriberMutex};
  if (toolsSubscriber) return ToolsSubscriberLimitReached;
  toolsSubscriber.emplace(ToolsSubscriber{.callback = reinterpret_cast<ToolsCallback>(callback), .argument = argument, .enabled = {}});
  toolsPublishEnabled();
  *id = ToolsSubscriberFirstId;
  return CUDA_SUCCESS;
}

CUresult toolsSubscriberRelease(uint32_t id) {
  std::scoped_lock const lock{toolsSubscriberMutex};
  if (!toolsSubscriber || id != ToolsSubscriberFirstId) return CUDA_ERROR_UNKNOWN;
  toolsSubscriber.reset();
  toolsPublishEnabled();
  return CUDA_SUCCESS;
}

void toolsSubscriberSelect(bool enable, uint32_t domain, uint32_t callback) {
  if (!toolsSubscriber) return;
  if (enable) toolsSubscriber->enabled.emplace(domain, callback);
  else toolsSubscriber->enabled.erase({domain, callback});
}

void toolsSubscriberSelectDomain(bool enable, uint32_t domain) {
  for (uint32_t callback = 0; callback < ToolsDomainCallbackCounts[domain]; ++callback)
    toolsSubscriberSelect(enable, domain, callback);
}

CUresult toolsSubscriberEnableAll(int enable, uint32_t id) {
  if (id != ToolsSubscriberFirstId) return CUDA_ERROR_INVALID_VALUE;
  std::scoped_lock const lock{toolsSubscriberMutex};
  for (uint32_t domain = 1; domain < ToolsDomainCallbackCounts.size(); ++domain)
    toolsSubscriberSelectDomain(enable != 0, domain);
  toolsPublishEnabled();
  return CUDA_SUCCESS;
}

CUresult toolsSubscriberEnableDomain(int enable, uint32_t id, uint32_t domain) {
  if (id != ToolsSubscriberFirstId || domain >= ToolsDomainCallbackCounts.size()) return CUDA_ERROR_INVALID_VALUE;
  std::scoped_lock const lock{toolsSubscriberMutex};
  toolsSubscriberSelectDomain(enable != 0, domain);
  toolsPublishEnabled();
  return CUDA_SUCCESS;
}

CUresult toolsSubscriberEnableCallback(int enable, uint32_t id, uint32_t domain, uint32_t callback) {
  const bool known = domain >= 1 && domain < ToolsDomainCallbackCounts.size() && callback < ToolsDomainCallbackCounts[domain];
  if (id != ToolsSubscriberFirstId || !known) return CUDA_ERROR_INVALID_VALUE;
  std::scoped_lock const lock{toolsSubscriberMutex};
  toolsSubscriberSelect(enable != 0, domain, callback);
  toolsPublishEnabled();
  return CUDA_SUCCESS;
}

CUresult toolsSubscriberEnableFeature(int, uint32_t id, uint32_t feature) {
  if (id != ToolsSubscriberFirstId) return CUDA_ERROR_INVALID_HANDLE;
  return feature < ToolsSubscriberFeatureCount ? CUDA_SUCCESS : CUDA_ERROR_INVALID_VALUE;
}

struct ToolsTableSpec {
  std::string_view id;
  size_t bytes;
  bool refusedAfterTeardown = false;
  const char *label = nullptr;
  uint64_t header = 0;
  bool exported = true;

  [[nodiscard]] constexpr std::string_view name() const { return label ? std::string_view{label} : id.substr(0, 8); }
  [[nodiscard]] constexpr std::string_view key() const { return label ? std::string_view{label} : id; }
  [[nodiscard]] constexpr uint64_t firstWord() const { return header ? header : bytes; }
};

constexpr std::array ToolsTableSpecs{
    ToolsTableSpec{.id = "2c8e0ad80710ab4e90dd54719fe5f74b", .bytes = 96},
    ToolsTableSpec{.id = "6e163fbeb958444d835ce182aff1991e", .bytes = 968},
    ToolsTableSpec{.id = "d7bd8af8e7acca4abdbcfb1f1b3fcf33", .bytes = 112, .refusedAfterTeardown = true},
    ToolsTableSpec{.id = "7cb63f9b9ca48e42a484beb66e6aed7f", .bytes = 560, .refusedAfterTeardown = true},
    ToolsTableSpec{.id = "21318c60971432488ca641ff7324c8f2", .bytes = 768},
    ToolsTableSpec{.id = "41ae717da9eba64f999be3c27f3c140f", .bytes = 16},
    ToolsTableSpec{.id = "41ae717da9eba64f999be3c27f3c140f",
                   .bytes = 768,
                   .label = "41ae717d kind 4",
                   .header = 0x0000000400000300,
                   .exported = false},
    ToolsTableSpec{.id = "fc58ac1a057c444fa97772ee9aefdb89", .bytes = 56},
    ToolsTableSpec{.id = "b10541e1f7c7c74a9f64f223be99f1e2", .bytes = 272},
    ToolsTableSpec{.id = "c98d1afaf2275b42b12dcd81b5f21ec1", .bytes = 40},
    ToolsTableSpec{.id = "c2db37e3c4754247b3a8a079f37202ec", .bytes = 744},
    ToolsTableSpec{.id = "b127870b49d29b44a1c1a118e26f1c14", .bytes = 48},
    ToolsTableSpec{.id = "b9fd53270628c24f87a9988cddf73089", .bytes = 88},
    ToolsTableSpec{.id = "35770f1b092e0348a48e056fc423968d", .bytes = 80},
    ToolsTableSpec{.id = "ff9ab8ee28d40e4cb3b7fd724a6277a8", .bytes = 16},
    ToolsTableSpec{.id = "bfdb432dbf3c5a4a945eb34029e81e75", .bytes = 488},
    ToolsTableSpec{.id = "a6b1ff99ecc4c94f92f91928663d5585", .bytes = 256},
    ToolsTableSpec{.id = "127d4831ee3357449742b8447b7a2364", .bytes = 88},
    ToolsTableSpec{.id = "c83963f617f7e241a5749143314dff9f", .bytes = 96},
    ToolsTableSpec{.id = "cc529e945c4e9d46837c9625868334e4", .bytes = 184},
    ToolsTableSpec{.id = "12458358a7c21e592177ef3556188709", .bytes = 32},
    ToolsTableSpec{.id = "6fbd4b79aa8c8e46baf3c103b6d18e3c", .bytes = 48},
    ToolsTableSpec{.id = "1406180d72d6cb47ab6eb963e51bf4c6", .bytes = 360},
    ToolsTableSpec{.id = "06ac4921c9a9e61180f576304dec7eb7", .bytes = 288},
    ToolsTableSpec{.id = "a259cffb1846e8488957bfc72ceb58b8", .bytes = 160},
    ToolsTableSpec{.id = "fe605bbf8542924ca91268bee10b29e7", .bytes = 56},
    ToolsTableSpec{.id = "a5987389dd8f6b4bbddbc24bf650aa18", .bytes = 7016},
    ToolsTableSpec{.id = "36b889606158f543bbd9ac633878b6b1", .bytes = 40},
    ToolsTableSpec{.id = "bd91fa4d185f964a8b17f3805601413f", .bytes = 272},
    ToolsTableSpec{.id = "7a7125c2f716ea118d71362b9e155667", .bytes = 296},
    ToolsTableSpec{.id = "32683f42be9652459950838b1c3de155", .bytes = 184},
    ToolsTableSpec{.id = "dccdd90889660045bb1f77598aca1133", .bytes = 152},
    ToolsTableSpec{.id = "5b618f5a1202684781e4a7765ac9f359", .bytes = 144},
    ToolsTableSpec{.id = "f6d3f4d92de380409f0c058cf1b2906b", .bytes = 24},
    ToolsTableSpec{.id = "0e7af9b33460794470edf020433b7ef9", .bytes = 48},
    ToolsTableSpec{.id = "e9ff28a90c61b4499c09e567201b05f0", .bytes = 24},
    ToolsTableSpec{.id = "1ad5eede0290c64eba8100f425b38aa5", .bytes = 40},
    ToolsTableSpec{.id = "e01b33cec3b7ce4dbe3caba233b1a9cc", .bytes = 32},
};

std::array<unsigned char, 16> exportTableId(std::string_view hex) {
  std::array<unsigned char, 16> id{};
  for (size_t i = 0; i < id.size(); ++i)
    std::from_chars(hex.data() + (2 * i), hex.data() + (2 * i) + 2, id[i], 16);
  return id;
}

const void *toolsInterfaceOfKind(int kind);

constexpr uint32_t ToolsDeviceToken = 0x100;
constexpr CUresult ToolsStatusBadToken = static_cast<CUresult>(2);
constexpr CUresult ToolsStatusBadParameter = static_cast<CUresult>(5);
constexpr CUresult ToolsStatusBadDevice = static_cast<CUresult>(7);
constexpr CUresult ToolsStatusUnsupported = static_cast<CUresult>(12);
constexpr uint32_t ToolsClockKind = 2;
constexpr uint32_t ToolsDeviceListKind = 1;

struct ToolsDeviceInfo {
  uint32_t size;
  uint32_t architecture;
  uint32_t implementation;
  uint32_t revision;
  uint32_t major;
  uint32_t minor;
  uint32_t reserved;
  uint32_t token;
};

struct ToolsDeviceInfoRequest {
  uint32_t size;
  uint32_t token;
  uint64_t reserved;
  ToolsDeviceInfo *info;
};

struct ToolsHandleRequest {
  uint32_t size;
  uint32_t device;
  uint64_t reserved[2];
  uint64_t handle;
};

struct ToolsClockRequest {
  uint32_t size;
  uint32_t kind;
  uint64_t *times;
  uint64_t count;
  uint64_t handle;
};

struct ToolsDeviceListRequest {
  uint32_t size;
  uint32_t kind;
  uint32_t capacity;
  uint32_t count;
  uint32_t *tokens;
};

struct ToolsDeviceNameRequest {
  uint32_t token;
  uint32_t capacity;
};

struct ToolsDeviceUuidRequest {
  uint32_t size;
  uint32_t token;
  CUuuid uuid;
};

constexpr uint32_t ToolsEntryAnswered = 0;
constexpr uint32_t ToolsEntryUnsupported = 6;
constexpr uint32_t ToolsEntryAbsent = 7;

struct ToolsTopologyEntry {
  uint32_t query;
  uint32_t status;
  uint32_t unit;
  uint32_t value;
  uint32_t reserved[4];
};

struct ToolsTopologyRequest {
  uint32_t size;
  uint32_t reserved;
  uint64_t handle;
  uint64_t count;
  ToolsTopologyEntry *entries;
};

struct ToolsPlacementRequest {
  uint32_t size;
  uint32_t reserved;
  uint64_t handle;
  uint32_t count;
  uint32_t stride;
  std::byte *entries;
};

std::optional<int> toolsTokenDevice(uint32_t token) {
  const int device = static_cast<int>(token - ToolsDeviceToken);
  if (token < ToolsDeviceToken || !validDevice(device)) return std::nullopt;
  return device;
}

CUresult toolsDeviceList(ToolsDeviceListRequest *request) {
  if (!request) return CUDA_ERROR_INVALID_VALUE;
  if (request->kind != ToolsDeviceListKind) return ToolsStatusBadParameter;
  request->count = static_cast<uint32_t>(deviceCountValue());
  if (request->tokens)
    for (uint32_t device = 0; device < std::min(request->capacity, request->count); ++device)
      request->tokens[device] = ToolsDeviceToken + device;
  return CUDA_SUCCESS;
}

CUresult toolsDeviceName(ToolsDeviceNameRequest *request) {
  if (!request) return CUDA_ERROR_INVALID_VALUE;
  if (!toolsTokenDevice(request->token)) return ToolsStatusBadToken;
  if (request->capacity == 0) return ToolsStatusBadParameter;
  const auto name = deviceName();
  const size_t copied = std::min<size_t>(name.size(), request->capacity - 1);
  auto *const out = reinterpret_cast<char *>(request + 1);
  std::memcpy(out, name.data(), copied);
  std::memset(out + copied, 0, request->capacity - copied);
  return CUDA_SUCCESS;
}

CUresult toolsDeviceUuid(ToolsDeviceUuidRequest *request) {
  if (!request) return CUDA_ERROR_INVALID_VALUE;
  const auto device = toolsTokenDevice(request->token);
  return device ? cuDeviceGetUuid_v2(&request->uuid, *device) : ToolsStatusBadDevice;
}

CUresult toolsDeviceInfo(ToolsDeviceInfoRequest *request) {
  if (!request) return CUDA_ERROR_INVALID_VALUE;
  if (request->size <= offsetof(ToolsDeviceInfoRequest, info)) return ToolsStatusBadParameter;
  if (!toolsTokenDevice(request->token)) return ToolsStatusBadToken;
  auto *const info = request->info;
  if (!info) return CUDA_SUCCESS;
  if (info->size <= offsetof(ToolsDeviceInfo, token)) return ToolsStatusBadParameter;
  const auto identity = describedChipIdentity();
  const auto [major, minor] = computeCapability();
  if (!identity) return reportFailure(CUDA_ERROR_NOT_SUPPORTED, "tools device info of a target without a chip identity");
  *info = {.size = info->size,
           .architecture = static_cast<uint32_t>(identity->architectureId),
           .implementation = static_cast<uint32_t>(identity->implementation),
           .revision = static_cast<uint32_t>(identity->revision),
           .major = static_cast<uint32_t>(major),
           .minor = static_cast<uint32_t>(minor),
           .reserved = 0,
           .token = request->token};
  return CUDA_SUCCESS;
}

std::mutex toolsHandleMutex;

struct alignas(256) ToolsDeviceObject {
  std::array<uint32_t, 9> header{};
  uint32_t profilingClass = 0;
  std::array<uint32_t, 4> reserved{};
  uint32_t deviceId = 0;
  std::array<uint32_t, 3> tail{};
  bool prepared = false;
};
static_assert(offsetof(ToolsDeviceObject, profilingClass) == 36);
static_assert(offsetof(ToolsDeviceObject, deviceId) == 56);

std::deque<ToolsDeviceObject> toolsDeviceObjects;

CUresult toolsDeviceHandle(ToolsHandleRequest *request) {
  if (!request) return CUDA_ERROR_INVALID_VALUE;
  if (!validDevice(static_cast<int>(request->device))) return ToolsStatusBadDevice;
  std::scoped_lock const lock{toolsHandleMutex};
  request->handle = reinterpret_cast<uintptr_t>(&toolsDeviceObjects.emplace_back());
  return CUDA_SUCCESS;
}

CUresult toolsHandleStatus(uint64_t handle) {
  if (!handle) return ToolsStatusBadParameter;
  std::scoped_lock const lock{toolsHandleMutex};
  for (const auto &known : toolsDeviceObjects)
    if (reinterpret_cast<uintptr_t>(&known) == handle) return CUDA_SUCCESS;
  return ToolsStatusBadDevice;
}

ToolsDeviceObject *toolsDeviceObject(uint64_t handle) {
  if (!handle) return nullptr;
  std::scoped_lock const lock{toolsHandleMutex};
  for (auto &known : toolsDeviceObjects)
    if (reinterpret_cast<uintptr_t>(&known) == handle) return &known;
  return nullptr;
}

constexpr uint32_t ToolsProfilingClass = 0xc0000006;
constexpr uint32_t ToolsProfilingDevice = 0xb2cc;

struct ToolsDeviceRequest {
  uint32_t size;
  uint32_t flag;
  uint64_t object;
};

CUresult toolsDeviceProfilingSetup(ToolsDeviceRequest *request) {
  if (!request) return CUDA_ERROR_INVALID_VALUE;
  auto *const object = toolsDeviceObject(request->object);
  if (!object) return ToolsStatusBadParameter;
  if (object->profilingClass || object->deviceId) return ToolsStatusBadParameter;
  if (object->prepared) return ToolsStatusBadDevice;
  object->profilingClass = ToolsProfilingClass;
  object->deviceId = ToolsProfilingDevice;
  object->prepared = true;
  return CUDA_SUCCESS;
}

CUresult toolsDeviceProfilingState(ToolsDeviceRequest *request) {
  if (!request) return CUDA_ERROR_INVALID_VALUE;
  const auto *const object = toolsDeviceObject(request->object);
  if (!object) return ToolsStatusBadParameter;
  const bool prepared = object->prepared && object->profilingClass == ToolsProfilingClass && object->deviceId == ToolsProfilingDevice;
  return prepared ? ToolsStatusUnsupported : ToolsStatusBadDevice;
}

struct ToolsDeviceQuery {
  uint32_t size;
  uint32_t reserved;
  uint64_t object;
  uint64_t answer;
};

CUresult toolsDeviceQueryHandle(ToolsDeviceQuery *request) {
  if (!request) return CUDA_ERROR_INVALID_VALUE;
  if (request->size < sizeof(ToolsDeviceQuery)) return ToolsStatusBadParameter;
  auto *const object = toolsDeviceObject(request->object);
  if (!object) return ToolsStatusBadParameter;
  request->answer = reinterpret_cast<uintptr_t>(object);
  return CUDA_SUCCESS;
}

CUresult toolsDeviceQueryValue(ToolsDeviceQuery *request) {
  if (!request) return CUDA_ERROR_INVALID_VALUE;
  if (request->size < sizeof(ToolsDeviceQuery)) return ToolsStatusBadParameter;
  if (!toolsDeviceObject(request->object)) return ToolsStatusBadParameter;
  request->answer = 0;
  return CUDA_SUCCESS;
}

struct TextureCluster {
  uint32_t cluster;
  uint32_t index;
};

std::vector<gemstone::GraphicsCluster> derivedGraphicsClusters(uint32_t textureClusters) {
  const uint32_t count = (textureClusters + gemstone::DerivedTextureClusters - 1) / gemstone::DerivedTextureClusters;
  std::vector<gemstone::GraphicsCluster> clusters;
  for (uint32_t cluster = 0; cluster < count; ++cluster) {
    const uint32_t size = (textureClusters / count) + (cluster < textureClusters % count ? 1 : 0);
    clusters.push_back({.physical = cluster,
                        .textureClusters = (1U << size) - 1,
                        .mask4 = gemstone::DerivedClusterMask4,
                        .mask8 = gemstone::DerivedClusterMask8});
  }
  return clusters;
}

uint32_t textureClusterMultiprocessors(const std::pair<int, int> &capability) {
  return (capability.first * 10) + capability.second >= gemstone::PairedMultiprocessorsFrom ? 2 : 1;
}

std::vector<gemstone::GraphicsCluster> deviceGraphicsClusters() {
  if (const auto preset = gemstone::environment::selectedDevicePreset(); preset && !preset->graphicsClusters.empty())
    return std::vector<gemstone::GraphicsCluster>{preset->graphicsClusters.begin(), preset->graphicsClusters.end()};
  const auto each = textureClusterMultiprocessors(computeCapability());
  return derivedGraphicsClusters((static_cast<uint32_t>(activeMultiprocessorCount()) + each - 1) / each);
}

std::vector<TextureCluster> numberedTextureClusters(const std::vector<gemstone::GraphicsCluster> &clusters) {
  std::vector<TextureCluster> numbered;
  for (const uint32_t parity : {0U, 1U})
    for (uint32_t position = parity; position < 32; position += 2)
      for (uint32_t cluster = 0; cluster < clusters.size(); ++cluster) {
        const uint32_t mask = clusters[cluster].textureClusters;
        if (mask & (1U << position))
          numbered.push_back({.cluster = cluster, .index = static_cast<uint32_t>(std::popcount(mask & ((1U << position) - 1)))});
      }
  return numbered;
}

template <class Answer> CUresult toolsEntries(ToolsTopologyRequest *request, const Answer &answer) {
  if (!request) return CUDA_ERROR_INVALID_VALUE;
  if (const auto status = toolsHandleStatus(request->handle); status != CUDA_SUCCESS) return status;
  if (request->count && !request->entries) return CUDA_ERROR_INVALID_VALUE;
  for (uint64_t i = 0; i < request->count; ++i)
    if (const CUresult status = answer(request->entries[i]); status != CUDA_SUCCESS) return status;
  return CUDA_SUCCESS;
}

CUresult toolsTopology(ToolsTopologyRequest *request) {
  return toolsEntries(request, [clusters = deviceGraphicsClusters()](ToolsTopologyEntry &entry) {
    const auto answer = [&](uint32_t gemstone::GraphicsCluster::*field) {
      const bool present = entry.unit < clusters.size();
      if (present) entry.value = clusters[entry.unit].*field;
      entry.status = present ? ToolsEntryAnswered : ToolsEntryAbsent;
    };
    switch (entry.query) {
      case 1:
        entry.unit = static_cast<uint32_t>(clusters.size());
        entry.status = ToolsEntryAnswered;
        break;
      case 2: answer(&gemstone::GraphicsCluster::physical); break;
      case 3: answer(&gemstone::GraphicsCluster::textureClusters); break;
      case 4: answer(&gemstone::GraphicsCluster::mask4); break;
      case 5:
        entry.unit = gemstone::TopologyQuery5;
        entry.status = ToolsEntryAnswered;
        break;
      case 8: answer(&gemstone::GraphicsCluster::mask8); break;
      case 6:
      case 7: return reportFailure(CUDA_ERROR_NOT_SUPPORTED, "tools topology query of an unobserved meaning");
      default: entry.status = ToolsEntryAbsent; break;
    }
    return CUDA_SUCCESS;
  });
}

uint32_t deviceMemoryPartitions() {
  const int bus = targetMemory().busWidthBits;
  const int each = bus >= gemstone::StackedBusBitsFrom ? gemstone::StackedPartitionBusBits : gemstone::PartitionBusBits;
  return static_cast<uint32_t>(std::max(1, bus / each));
}

CUresult toolsMemoryPartitions(ToolsTopologyRequest *request) {
  const auto partitions = deviceMemoryPartitions();
  return toolsEntries(request, [&](ToolsTopologyEntry &entry) {
    const auto answer = [&](uint32_t value) {
      entry.value = entry.unit < partitions ? value : 0;
      entry.status = ToolsEntryAnswered;
    };
    switch (entry.query) {
      case 1:
        entry.unit = (1U << partitions) - 1;
        entry.value = 0;
        entry.status = ToolsEntryAnswered;
        break;
      case 2: answer(gemstone::PartitionMask2); break;
      case 3: answer(gemstone::PartitionMask3); break;
      case 4: answer(gemstone::PartitionMask4); break;
      case 6: answer(gemstone::PartitionMask6); break;
      case 13: answer(entry.unit); break;
      case 14:
        std::memcpy(entry.reserved, &gemstone::PartitionQuery14, sizeof(gemstone::PartitionQuery14));
        entry.status = ToolsEntryAnswered;
        break;
      case 15: answer(gemstone::PartitionQuery15); break;
      case 16:
        entry.reserved[0] = 0;
        entry.reserved[1] = 0;
        entry.status = ToolsEntryUnsupported;
        break;
      case 12: return reportFailure(CUDA_ERROR_NOT_SUPPORTED, "tools memory partition query of an unobserved meaning");
      default: entry.status = ToolsEntryUnsupported; break;
    }
    return CUDA_SUCCESS;
  });
}

struct ToolsReleaseRequest {
  uint64_t size;
  uint64_t object;
};

CUresult toolsDeviceRelease(ToolsReleaseRequest *request) {
  if (!request) return CUDA_ERROR_INVALID_VALUE;
  if (request->size < sizeof(ToolsReleaseRequest)) return ToolsStatusBadParameter;
  return toolsHandleStatus(request->object);
}

struct ToolsRegisterOp {
  uint8_t operation;
  uint8_t space;
  uint8_t status;
  uint8_t flags;
  uint32_t groupMask;
  uint32_t subGroupMask;
  uint32_t offset;
  uint32_t valueHi;
  uint32_t valueLo;
  uint32_t andNMaskHi;
  uint32_t andNMaskLo;
};
static_assert(sizeof(ToolsRegisterOp) == 32);

struct ToolsRegisterOpsRequest {
  uint64_t size;
  uint64_t object;
  ToolsRegisterOp *ops;
  uint64_t count;
};

constexpr uint32_t FuseOptFbio = 0x14;
constexpr uint32_t FuseOptGpc = 0x1c;
constexpr uint32_t FuseOptTpcGpcBase = 0x38;
constexpr uint32_t FuseOptFbp = 0x138;
constexpr uint32_t FuseOptRopL2FbpBase = 0x170;
constexpr uint32_t FuseOptPesGpcBase = 0x1bc;
constexpr uint32_t PtopScalNumGpcs = 0x22430;
constexpr uint32_t PtopScalNumTpcPerGpc = 0x22434;
constexpr uint32_t PtopScalNumFbps = 0x22438;
constexpr uint32_t PtopScalNumFbpas = 0x2243c;
constexpr uint32_t PtopScalNumPesPerGpc = 0x22460;
constexpr uint32_t FloorsweepFbpaPerFbp = 1;
constexpr uint32_t FloorsweepMaxGpcCount = 12;
constexpr uint32_t FloorsweepMaxFbpCount = 16;

struct FloorsweepLayout {
  int32_t architectureId;
  uint32_t fuseBase;
  bool scalability;
};

constexpr std::array FloorsweepLayouts{FloorsweepLayout{.architectureId = 0x160, .fuseBase = 0x21c00, .scalability = true},
                                       FloorsweepLayout{.architectureId = 0x170, .fuseBase = 0x820c00, .scalability = false}};

std::optional<FloorsweepLayout> floorsweepLayout(int32_t architectureId) {
  for (const auto &layout : FloorsweepLayouts)
    if (layout.architectureId == architectureId) return layout;
  return std::nullopt;
}

std::optional<uint32_t> registerIndex(uint32_t offset, uint32_t base, uint32_t count) {
  if (offset < base || (offset - base) % 4 != 0 || (offset - base) / 4 >= count) return std::nullopt;
  return (offset - base) / 4;
}

uint32_t widestClusterField(const std::vector<gemstone::GraphicsCluster> &clusters, uint32_t gemstone::GraphicsCluster::*field) {
  uint32_t width = 0;
  for (const auto &cluster : clusters)
    width = std::max(width, static_cast<uint32_t>(std::bit_width(cluster.*field)));
  return width;
}

std::optional<uint32_t> scalabilityRegister(uint32_t offset, const std::vector<gemstone::GraphicsCluster> &clusters, uint32_t partitions) {
  switch (offset) {
    case PtopScalNumGpcs: {
      uint32_t count = 0;
      for (const auto &cluster : clusters)
        count = std::max(count, cluster.physical + 1);
      return count;
    }
    case PtopScalNumTpcPerGpc: return widestClusterField(clusters, &gemstone::GraphicsCluster::textureClusters);
    case PtopScalNumFbps: return partitions;
    case PtopScalNumFbpas: return partitions * FloorsweepFbpaPerFbp;
    case PtopScalNumPesPerGpc: return widestClusterField(clusters, &gemstone::GraphicsCluster::mask4);
    default: return std::nullopt;
  }
}

std::optional<uint32_t> floorsweepRegister(const FloorsweepLayout &layout, uint32_t offset,
                                           const std::vector<gemstone::GraphicsCluster> &clusters, uint32_t partitions) {
  if (layout.scalability)
    if (const auto value = scalabilityRegister(offset, clusters, partitions)) return value;
  if (offset < layout.fuseBase) return std::nullopt;
  const uint32_t fuse = offset - layout.fuseBase;
  const auto clusterMask = [&](uint32_t physical, uint32_t gemstone::GraphicsCluster::*field) {
    for (const auto &cluster : clusters)
      if (cluster.physical == physical) return cluster.*field;
    return uint32_t{0};
  };
  const uint32_t partitionMask = partitions >= 32 ? ~uint32_t{0} : (uint32_t{1} << partitions) - 1;
  if (fuse == FuseOptGpc) {
    uint32_t gpcMask = 0;
    for (const auto &cluster : clusters)
      if (cluster.physical < 32) gpcMask |= uint32_t{1} << cluster.physical;
    return ~gpcMask;
  }
  if (const auto gpc = registerIndex(fuse, FuseOptTpcGpcBase, FloorsweepMaxGpcCount))
    return ~clusterMask(*gpc, &gemstone::GraphicsCluster::textureClusters);
  if (const auto gpc = registerIndex(fuse, FuseOptPesGpcBase, FloorsweepMaxGpcCount))
    return ~clusterMask(*gpc, &gemstone::GraphicsCluster::mask4);
  if (fuse == FuseOptFbio || fuse == FuseOptFbp) return ~partitionMask;
  if (const auto fbp = registerIndex(fuse, FuseOptRopL2FbpBase, FloorsweepMaxFbpCount))
    return ~(*fbp < partitions ? gemstone::PartitionMask2 : uint32_t{0});
  return std::nullopt;
}

CUresult toolsDeviceRegisterOps(ToolsRegisterOpsRequest *request) {
  if (!request) return CUDA_ERROR_INVALID_VALUE;
  if (request->size < sizeof(ToolsRegisterOpsRequest)) return ToolsStatusBadParameter;
  if (const auto status = toolsHandleStatus(request->object); status != CUDA_SUCCESS) return status;
  if (request->count && !request->ops) return CUDA_ERROR_INVALID_VALUE;
  if (request->count == 0) return CUDA_SUCCESS;
  const auto identity = describedChipIdentity();
  const auto clusters = deviceGraphicsClusters();
  const auto layout = identity ? floorsweepLayout(identity->architectureId) : std::nullopt;
  if (!layout) return reportFailure(CUDA_ERROR_NOT_SUPPORTED, "tools register ops of an unsupported target");
  const uint32_t partitions = deviceMemoryPartitions();
  for (uint64_t i = 0; i < request->count; ++i) {
    auto &op = request->ops[i];
    if (op.operation != 0 || op.space != 0) return reportFailure(CUDA_ERROR_NOT_SUPPORTED, "tools register op of an unsupported kind");
    const auto value = floorsweepRegister(*layout, op.offset, clusters, partitions);
    if (!value) return reportFailure(CUDA_ERROR_NOT_SUPPORTED, "tools register read of an unobserved offset");
    op.status = 0;
    op.valueHi = 0;
    op.valueLo = *value;
  }
  return CUDA_SUCCESS;
}

CUresult toolsMultiprocessorPlacement(ToolsPlacementRequest *request) {
  if (!request) return CUDA_ERROR_INVALID_VALUE;
  if (const auto status = toolsHandleStatus(request->handle); status != CUDA_SUCCESS) return status;
  const auto clusters = deviceGraphicsClusters();
  request->count = static_cast<uint32_t>(activeMultiprocessorCount());
  if (!request->entries) return CUDA_SUCCESS;
  const auto numbered = numberedTextureClusters(clusters);
  const auto each = textureClusterMultiprocessors(computeCapability());
  for (uint32_t i = 0; i < request->count; ++i)
    std::memcpy(request->entries + (size_t{i} * request->stride), &numbered[i / each], sizeof(TextureCluster));
  return CUDA_SUCCESS;
}

template <class Clock> uint64_t nanoseconds() {
  return static_cast<uint64_t>(std::chrono::duration_cast<std::chrono::nanoseconds>(Clock::now().time_since_epoch()).count());
}

CUresult toolsClock(ToolsClockRequest *request, uint64_t, uint64_t, uint64_t gpuTimestamp) {
  if (!request || !request->times) return CUDA_ERROR_INVALID_VALUE;
  if (request->kind != ToolsClockKind) return reportFailure(CUDA_ERROR_NOT_SUPPORTED, "tools clock request of an unobserved kind");
  request->times[0] = gpuTimestamp;
  request->times[1] = hostNanoseconds();
  return CUDA_SUCCESS;
}

CUresult toolsRequestAccepted(void *) { return CUDA_SUCCESS; }

CUresult toolsRequestUnsupported(void *) { return ToolsStatusUnsupported; }

constexpr CUresult ToolsInvalidDevice = CUDA_ERROR_INVALID_DEVICE;
constexpr uint32_t ToolsAttributeLastDriver = 0x7f;

enum class ToolsAttributeType : uint32_t { Int = 1, Word = 2, Double = 4 };

struct ToolsAttribute {
  ToolsAttributeType type;
  uint32_t reserved;
  uint64_t value;
};

CUresult toolsDeviceCount(uint32_t *count) {
  if (!count) return CUDA_ERROR_INVALID_VALUE;
  *count = static_cast<uint32_t>(deviceCountValue());
  return CUDA_SUCCESS;
}

CUresult toolsDeviceToken(uint32_t *token, int device) {
  if (!token) return CUDA_ERROR_INVALID_VALUE;
  if (!validDevice(device)) return ToolsInvalidDevice;
  *token = ToolsDeviceToken + static_cast<uint32_t>(device);
  return CUDA_SUCCESS;
}

CUresult toolsDeviceNumber(uint32_t *number, int device) {
  if (!number) return CUDA_ERROR_INVALID_VALUE;
  if (!validDevice(device)) return ToolsInvalidDevice;
  *number = static_cast<uint32_t>(device);
  return CUDA_SUCCESS;
}

CUresult toolsDevicePresent(uint32_t *present, int device) {
  if (!present) return CUDA_ERROR_INVALID_VALUE;
  if (!validDevice(device)) return ToolsInvalidDevice;
  *present = 1;
  return CUDA_SUCCESS;
}

CUresult toolsClearFlag(uint32_t *flag) {
  if (!flag) return CUDA_ERROR_UNKNOWN;
  *flag = 0;
  return CUDA_SUCCESS;
}

CUresult toolsDeviceAttribute(int device, uint32_t key, int, ToolsAttribute *out) {
  if (!out) return CUDA_ERROR_INVALID_VALUE;
  if (!validDevice(device)) return ToolsInvalidDevice;
  const auto word = [out](uint64_t value) {
    *out = {.type = ToolsAttributeType::Word, .reserved = 0, .value = value};
    return CUDA_SUCCESS;
  };
  const auto identity = describedChipIdentity();
  const auto unavailable = [] { return reportFailure(CUDA_ERROR_NOT_SUPPORTED, "tools attribute of a target without a chip identity"); };
  switch (key) {
    case 0x10000001:
    case 0x10000002: {
      const auto [major, minor] = computeCapability();
      return word(key == 0x10000001 ? major : minor);
    }
    case 0x10000003: return word(deviceSpec().totalGlobalMemoryBytes);
    case 0x20000001: return identity ? word(identity->architectureId) : unavailable();
    case 0x20000002: return identity ? word(identity->architectureId | identity->implementation) : unavailable();
    case 0x2000000c: *out = {.type = ToolsAttributeType::Double, .reserved = 0, .value = 0}; return CUDA_SUCCESS;
    case 0x2000000d:
    case 0x2000000e: return word(0);
    default: break;
  }
  if (key == 0 || key > ToolsAttributeLastDriver) return CUDA_ERROR_INVALID_VALUE;
  int value = 0;
  if (cuDeviceGetAttribute(&value, static_cast<CUdevice_attribute>(key), device) != CUDA_SUCCESS) return CUDA_ERROR_INVALID_VALUE;
  *out = {.type = ToolsAttributeType::Int, .reserved = 0, .value = static_cast<uint32_t>(value)};
  return CUDA_SUCCESS;
}

struct ToolsDeviceRecord {
  uint32_t size;
  uint8_t flag4;
  uint8_t reserved5[3];
  uint64_t identifier;
  uint8_t flag16;
  uint8_t reserved17[7];
  CUuuid uuid;
};
static_assert(sizeof(ToolsDeviceRecord) == 40);

CUresult toolsDeviceRecord(void *out, int device) {
  if (!out) return CUDA_ERROR_INVALID_VALUE;
  uint32_t requested = 0;
  std::memcpy(&requested, out, sizeof(requested));
  if (!requested) return CUDA_ERROR_INVALID_VALUE;
  if (!validDevice(device)) return ToolsInvalidDevice;
  ToolsDeviceRecord record{};
  record.size = std::min<uint32_t>(requested, sizeof(record));
  record.identifier = std::numeric_limits<uint64_t>::max();
  std::memcpy(out, &record, record.size);
  return CUDA_SUCCESS;
}

CUresult toolsFeatureEnable(int) { return CUDA_SUCCESS; }

CUresult toolsArchitectureFlag(uint32_t architecture, uint32_t, uint32_t *flag) {
  if (!flag) return CUDA_ERROR_INVALID_VALUE;
  *flag = architecture == 0x160 || architecture == 0x170 || architecture == 0x180 ? 1 : 0;
  return CUDA_SUCCESS;
}

CUresult toolsDeviceModes(int device, uint32_t *first, uint32_t *second) {
  if (!first || !second) return CUDA_ERROR_INVALID_VALUE;
  if (!validDevice(device)) return ToolsInvalidDevice;
  *first = 0;
  *second = 0;
  return CUDA_SUCCESS;
}

CUresult toolsContextCheck(CUcontext context) { return contextIsLive(context) ? CUDA_SUCCESS : CUDA_ERROR_INVALID_CONTEXT; }

CUresult toolsContextSelf(CUcontext context, CUcontext *out) {
  if (!context) return CUDA_ERROR_INVALID_CONTEXT;
  if (!out) return CUDA_ERROR_INVALID_VALUE;
  if (const auto status = toolsContextCheck(context); status != CUDA_SUCCESS) return status;
  *out = context;
  return CUDA_SUCCESS;
}

CUresult toolsContextDevice(CUcontext context, uint32_t *device) {
  if (const auto status = toolsContextCheck(context); status != CUDA_SUCCESS) return status;
  if (!device) return CUDA_ERROR_INVALID_VALUE;
  *device = static_cast<uint32_t>(contextDevice(context));
  return CUDA_SUCCESS;
}

uint32_t toolsContextLevel(CUcontext, uint32_t *level) {
  if (level) *level = 1;
  return 1;
}

CUresult toolsContextReserved(CUcontext context, uint64_t *reserved) {
  if (!context || !reserved) return CUDA_ERROR_INVALID_VALUE;
  *reserved = 0;
  return CUDA_SUCCESS;
}

CUresult toolsContextNotify(CUcontext context, void *target) {
  if (!context || !target) return CUDA_ERROR_INVALID_VALUE;
  return toolsContextCheck(context);
}

struct ToolsContextObject {
  uint64_t reserved = 0;
};

std::mutex toolsContextObjectMutex;
std::deque<ToolsContextObject> toolsContextObjects;
std::map<CUcontext, ToolsContextObject *> toolsContextObjectByContext;

CUresult toolsContextProfilingObject(CUcontext context, uint64_t *object) {
  if (!object) return CUDA_ERROR_INVALID_VALUE;
  if (!context) return CUDA_ERROR_INVALID_CONTEXT;
  if (!contextIsLive(context)) {
    if (!contextRetired(context)) return CUDA_ERROR_INVALID_CONTEXT;
    *object = 0;
    return CUDA_SUCCESS;
  }
  std::scoped_lock const lock{toolsContextObjectMutex};
  auto &known = toolsContextObjectByContext[context];
  if (!known) known = &toolsContextObjects.emplace_back();
  *object = reinterpret_cast<uintptr_t>(known);
  return CUDA_SUCCESS;
}

using ToolsContextCallback = void (*)(void *);

CUresult toolsContextRun(CUcontext context, ToolsContextCallback callback, void *argument) {
  if (!context || !callback) return CUDA_ERROR_INVALID_VALUE;
  if (const auto status = toolsContextCheck(context); status != CUDA_SUCCESS) return status;
  callback(argument);
  return CUDA_SUCCESS;
}

template <class Function> const void *slotFunction(Function function) { return reinterpret_cast<const void *>(function); }

const std::map<std::string_view, std::vector<std::pair<size_t, const void *>>> ToolsSlotOverrides{
    {"2c8e0ad80710ab4e90dd54719fe5f74b",
     {{1, slotFunction(toolsSubscriberWords)},
      {2, slotFunction(toolsSubscriberCallbackCount)},
      {4, slotFunction(toolsSubscriberRelease)},
      {6, slotFunction(toolsSubscriberEnableCallback)},
      {7, slotFunction(toolsSubscriberEnableDomain)},
      {8, slotFunction(toolsSubscriberEnableAll)},
      {9, slotFunction(toolsSubscriberEnableFeature)},
      {10, slotFunction(toolsSubscriberFeatureLimit)},
      {11, slotFunction(toolsSubscriberRegister)}}},
    {"d7bd8af8e7acca4abdbcfb1f1b3fcf33",
     {{2, slotFunction(toolsDriverVersion)},
      {3, slotFunction(toolsDriverState)},
      {4, slotFunction(toolsDriverRun)},
      {7, slotFunction(toolsArchitectureFlag)}}},
    {"7cb63f9b9ca48e42a484beb66e6aed7f", {{67, slotFunction(toolsCallbackSlot)}, {68, slotFunction(toolsProfilingTeardown)}}},
    {"6e163fbeb958444d835ce182aff1991e",
     {{5, slotFunction(toolsFunctionName)},
      {6, slotFunction(toolsModuleFunction)},
      {7, slotFunction(moduleEnumerateFunctions)},
      {11, slotFunction(toolsModuleSerial)},
      {27, slotFunction(toolsModuleFlavour)},
      {28, slotFunction(toolsModuleLoad)},
      {39, slotFunction(toolsFunctionAddress)},
      {54, slotFunction(toolsLaunchAccept)},
      {55, slotFunction(toolsFunctionSymbol)},
      {62, slotFunction(toolsModuleImage)},
      {65, slotFunction(toolsModuleOrigin)},
      {67, slotFunction(toolsLaunchRecordInfo)},
      {68, slotFunction(toolsLaunchRecordBegin)},
      {85, slotFunction(toolsLaunchAccept)}}},
    {"21318c60971432488ca641ff7324c8f2",
     {{3, slotFunction(toolsContextDevice)},
      {4, slotFunction(driverMetadataQuery)},
      {8, slotFunction(toolsContextLevel)},
      {20, slotFunction(toolsStreamContext)},
      {30, slotFunction(toolsContextProfilingObject)},
      {35, slotFunction(toolsContextModules)},
      {1, slotFunction(toolsStreamWait)},
      {38, slotFunction(toolsStreamCreate)},
      {39, slotFunction(driverStreamId)},
      {40, slotFunction(toolsContextReserved)},
      {47, slotFunction(toolsContextRun)},
      {51, slotFunction(driverStreamHandle)},
      {82, slotFunction(toolsContextSelf)}}},
    {"a6b1ff99ecc4c94f92f91928663d5585", {{27, slotFunction(toolsSubmitCommands)}, {28, slotFunction(toolsEncodeFill)}}},
    {"c98d1afaf2275b42b12dcd81b5f21ec1", {{1, slotFunction(toolsContextNotify)}}},
    {"bfdb432dbf3c5a4a945eb34029e81e75", {{10, slotFunction(toolsAllocate)}, {47, slotFunction(toolsAllocate)}}},
    {"41ae717da9eba64f999be3c27f3c140f", {{1, slotFunction(toolsInterfaceOfKind)}}},
    {"b10541e1f7c7c74a9f64f223be99f1e2",
     {{1, slotFunction(toolsDeviceNumber)},
      {2, slotFunction(toolsDeviceCount)},
      {5, slotFunction(toolsDeviceAttribute)},
      {7, slotFunction(toolsDeviceToken)},
      {8, slotFunction(toolsDevicePresent)},
      {16, slotFunction(toolsDeviceRecord)},
      {21, slotFunction(toolsClearFlag)}}},
    {"35770f1b092e0348a48e056fc423968d",
     {{1, slotFunction(toolsCopyIn)}, {8, slotFunction(toolsLaunchTimingsQuery)}, {9, slotFunction(toolsFeatureEnable)}}},
    {"f6d3f4d92de380409f0c058cf1b2906b", {{2, slotFunction(toolsDeviceModes)}}},
    {"41ae717d kind 4",
     {{4, slotFunction(toolsDeviceHandle)},
      {5, slotFunction(toolsDeviceRelease)},
      {6, slotFunction(toolsDeviceRegisterOps)},
      {8, slotFunction(toolsDeviceList)},
      {9, slotFunction(toolsDeviceInfo)},
      {10, slotFunction(toolsDeviceName)},
      {12, slotFunction(toolsRequestUnsupported)},
      {29, slotFunction(toolsClock)},
      {33, slotFunction(toolsDeviceUuid)},
      {37, slotFunction(toolsDeviceProfilingSetup)},
      {39, slotFunction(toolsDeviceProfilingState)},
      {46, slotFunction(toolsTopology)},
      {48, slotFunction(toolsDeviceQueryHandle)},
      {55, slotFunction(toolsMultiprocessorPlacement)},
      {56, slotFunction(toolsDeviceQueryValue)},
      {58, slotFunction(toolsMemoryPartitions)},
      {62, slotFunction(toolsRequestAccepted)},
      {65, slotFunction(toolsRequestAccepted)},
      {72, slotFunction(toolsRequestAccepted)}}},
};

template <size_t Table, size_t Slot> CUresult refusedToolsSlot() {
  const std::string where = "tools table " + std::string{ToolsTableSpecs[Table].name()} + " slot " + std::to_string(Slot);
  std::fprintf(stderr, "REFUSED %s\n", where.c_str());
  return reportFailure(CUDA_ERROR_NOT_SUPPORTED, where.c_str());
}

template <size_t Table, size_t... Slots> std::vector<const void *> refusingSlots(std::index_sequence<Slots...>) {
  return {reinterpret_cast<const void *>(ToolsTableSpecs[Table].firstWord()),
          reinterpret_cast<const void *>(&refusedToolsSlot<Table, Slots + 1>)...};
}

struct ToolsTable {
  std::array<unsigned char, 16> id;
  std::vector<const void *> slots;
};

template <size_t... Tables> std::vector<ToolsTable> buildToolsTables(std::index_sequence<Tables...>) {
  std::vector<ToolsTable> tables;
  (tables.push_back({.id = exportTableId(ToolsTableSpecs[Tables].id),
                     .slots = refusingSlots<Tables>(std::make_index_sequence<(ToolsTableSpecs[Tables].bytes / sizeof(void *)) - 1>{})}),
   ...);
  for (size_t i = 0; i < tables.size(); ++i)
    if (const auto found = ToolsSlotOverrides.find(ToolsTableSpecs[i].key()); found != ToolsSlotOverrides.end())
      for (const auto &[slot, function] : found->second)
        tables[i].slots[slot] = function;
  return tables;
}

const std::vector<ToolsTable> &toolsTables =
    *new const std::vector<ToolsTable>(buildToolsTables(std::make_index_sequence<ToolsTableSpecs.size()>{}));

constexpr size_t toolsTableIndex(std::string_view key) {
  size_t index = 0;
  while (ToolsTableSpecs[index].key() != key)
    ++index;
  return index;
}

const void *toolsInterfaceOfKind(int kind) {
  constexpr auto device = toolsTableIndex("41ae717d kind 4");
  return kind == 4 ? toolsTables[device].slots.data() : nullptr;
}

template <size_t Slot> CUresult refusedCuptiInterfaceSlot() {
  const std::string where = "CUPTI interface slot " + std::to_string(Slot);
  std::fprintf(stderr, "REFUSED %s\n", where.c_str());
  return reportFailure(CUDA_ERROR_NOT_SUPPORTED, where.c_str());
}

template <size_t... Slots> std::vector<const void *> refusingCuptiInterfaceSlots(std::index_sequence<Slots...>) {
  return {reinterpret_cast<const void *>(&refusedCuptiInterfaceSlot<Slots>)...};
}

const std::vector<const void *> CuptiInterfaceTable = refusingCuptiInterfaceSlots(std::make_index_sequence<256>{});

struct ExportTable {
  const unsigned char *id = nullptr;
  const void *table = nullptr;
  bool refusedAfterTeardown = false;
};

const std::vector<ExportTable> &exportTables = *new const std::vector<ExportTable>([] {
  std::vector<ExportTable> tables{
      ExportTable{.id = CudartLoggingId, .table = cudartLoggingTable},
      ExportTable{.id = CudartInterfaceId, .table = cudartInterfaceTable},
      ExportTable{.id = CudartHandshakeCheckId, .table = cudartHandshakeCheckTable},
      ExportTable{.id = ToolsRuntimeCallbackHooksId, .table = toolsRuntimeCallbackHooksTable},
      ExportTable{.id = ToolsTlsId, .table = toolsTlsTable},
      ExportTable{.id = ContextLocalStorageId, .table = contextLocalStorageTable},
      ExportTable{.id = ContextChecksId, .table = contextChecksTable},
      ExportTable{.id = CuptiInterfaceId, .table = CuptiInterfaceTable.data()},
  };
  for (size_t i = 0; i < toolsTables.size(); ++i)
    if (ToolsTableSpecs[i].exported)
      tables.push_back({.id = toolsTables[i].id.data(),
                        .table = toolsTables[i].slots.data(),
                        .refusedAfterTeardown = ToolsTableSpecs[i].refusedAfterTeardown});
  return tables;
}());

void *libraryHandle() {
  static auto *const handle = gemstone::platform::ownLibrary();
  return handle;
}

void *exported(const std::string &name) { return gemstone::platform::librarySymbol(libraryHandle(), name); }

bool explicitRevision(std::string_view symbol) {
  const auto suffix = symbol.rfind("_v");
  return suffix != std::string_view::npos && suffix + 2 < symbol.size()
         && symbol.substr(suffix + 2).find_first_not_of("0123456789") == std::string_view::npos;
}

struct EntryPoint {
  void *function;
  CUdriverProcAddressQueryResult status;
};

// Driver lookups resolve exported symbols, so lookup and dlsym callers share one implementation. A base name
// selects the revision introduced by `version`. Revisions differ in ABI, so another revision never stands in for
// it: a known revision without an export resolves as unsupported. A function without a vendor history selects
// its newest export. Per-thread-stream spellings without their own export resolve as the base entry point.
EntryPoint resolveEntryPoint(std::string_view symbol, int version) {
  constexpr EntryPoint missing{.function = nullptr, .status = CU_GET_PROC_ADDRESS_SYMBOL_NOT_FOUND};
  if (symbol.size() < 3 || !symbol.starts_with("cu") || !std::isupper(static_cast<unsigned char>(symbol[2]))) return missing;
  auto *const unsupported = reinterpret_cast<void *>(&gemstone_cuda_unsupported_driver);
  if (symbol.ends_with("_ptds") || symbol.ends_with("_ptsz")) {
    if (void *function = exported(std::string(symbol))) return {.function = function, .status = CU_GET_PROC_ADDRESS_SUCCESS};
    return resolveEntryPoint(symbol.substr(0, symbol.size() - 5), version);
  }
  if (explicitRevision(symbol)) {
    void *function = exported(std::string(symbol));
    return function ? EntryPoint{.function = function, .status = CU_GET_PROC_ADDRESS_SUCCESS} : missing;
  }
  using gemstone::cuda::EntryPointHistories;
  const auto *const history =
      std::lower_bound(EntryPointHistories.begin(), EntryPointHistories.end(), symbol,
                       [](const gemstone::cuda::EntryPointHistory &entry, std::string_view name) { return entry.name < name; });
  const bool listed = history != EntryPointHistories.end() && history->name == symbol;
  const int revisions = listed ? static_cast<int>(history->revisions.size()) : 4;
  const int effective = version > 0 ? version : std::numeric_limits<int>::max();
  if (listed && effective < history->revisions[0]) return {.function = nullptr, .status = CU_GET_PROC_ADDRESS_VERSION_NOT_SUFFICIENT};
  int requested = listed ? 1 : revisions;
  for (int revision = 2; listed && revision <= revisions; ++revision) {
    const int since = history->revisions[revision - 1];
    if (since != 0 && since <= effective) requested = revision;
  }
  const auto revisionExport = [symbol](int revision) {
    return exported(revision == 1 ? std::string(symbol) : std::string(symbol) + "_v" + std::to_string(revision));
  };
  for (int revision = requested; revision >= 1; --revision) {
    if (void *function = revisionExport(revision)) return {.function = function, .status = CU_GET_PROC_ADDRESS_SUCCESS};
    if (listed) break;
  }
  for (int revision = 1; revision <= revisions; ++revision)
    if (revisionExport(revision)) return {.function = unsupported, .status = CU_GET_PROC_ADDRESS_SUCCESS};
  return missing;
}

// Defined after every other registry so that its workers are joined first at exit, and initialised with the
// library, before libcudart registers the exit handlers that unload its modules through this queue.
struct CommandQueueOwner {
  std::unique_ptr<gemstone::CommandQueue> queue;
  ~CommandQueueOwner() { executionShuttingDown.store(true); }
} commandQueue;
std::once_flag commandQueueOnce;

gemstone::CommandQueue &commands() {
  std::call_once(commandQueueOnce, [] { commandQueue.queue = std::make_unique<gemstone::CommandQueue>(CUDA_ERROR_UNKNOWN); });
  return *commandQueue.queue;
}

// Tensor maps in the layout the VM decodes. Fields tensormap.replace reaches sit where ptxas writes them; the mode,
// L2 promotion and im2col fields follow from byte 0x40.
namespace tensor_map {
constexpr size_t Bytes = 128;
constexpr uint32_t RankShift = 4;
constexpr uint32_t ElementShift = 7;
constexpr uint32_t InterleaveShift = 11;
constexpr uint32_t SwizzleShift = 13;
constexpr uint32_t NaNFillBit = 1U << 15;
constexpr uint32_t TF32Bit = 1U << 16;
constexpr uint32_t AtomicityShift = 19;
constexpr uint32_t SwizzleHighBit = 1U << 22;

enum class Mode : uint32_t { Tile = 0, Im2col = 1, Im2colWide = 2, Im2colWide128 = 3 };

// Packed types move in units of `values` elements, `bytes` of them in global memory and `stored` in shared memory.
struct Element {
  uint32_t code;
  uint32_t bytes;
  bool tf32;
  bool floating;
  uint32_t values = 1;
  uint32_t stored = 0;

  [[nodiscard]] bool padded() const { return stored != 0 && stored != bytes; }
  // The shared memory bytes of `count` elements.
  [[nodiscard]] uint64_t shared(uint64_t count) const { return count / values * (stored != 0 ? stored : bytes); }
};

// The hardware element codes for CUtensorMapDataType.
std::optional<Element> element(CUtensorMapDataType type) {
  switch (type) {
    case CU_TENSOR_MAP_DATA_TYPE_UINT8: return Element{.code = 0, .bytes = 1, .tf32 = false, .floating = false};
    case CU_TENSOR_MAP_DATA_TYPE_UINT16: return Element{.code = 1, .bytes = 2, .tf32 = false, .floating = false};
    case CU_TENSOR_MAP_DATA_TYPE_UINT32: return Element{.code = 2, .bytes = 4, .tf32 = false, .floating = false};
    case CU_TENSOR_MAP_DATA_TYPE_INT32: return Element{.code = 3, .bytes = 4, .tf32 = false, .floating = false};
    case CU_TENSOR_MAP_DATA_TYPE_UINT64: return Element{.code = 4, .bytes = 8, .tf32 = false, .floating = false};
    case CU_TENSOR_MAP_DATA_TYPE_INT64: return Element{.code = 5, .bytes = 8, .tf32 = false, .floating = false};
    case CU_TENSOR_MAP_DATA_TYPE_FLOAT16: return Element{.code = 6, .bytes = 2, .tf32 = false, .floating = true};
    case CU_TENSOR_MAP_DATA_TYPE_FLOAT32: return Element{.code = 7, .bytes = 4, .tf32 = false, .floating = true};
    case CU_TENSOR_MAP_DATA_TYPE_FLOAT32_FTZ: return Element{.code = 8, .bytes = 4, .tf32 = false, .floating = true};
    case CU_TENSOR_MAP_DATA_TYPE_FLOAT64: return Element{.code = 9, .bytes = 8, .tf32 = false, .floating = true};
    case CU_TENSOR_MAP_DATA_TYPE_BFLOAT16: return Element{.code = 10, .bytes = 2, .tf32 = false, .floating = true};
    case CU_TENSOR_MAP_DATA_TYPE_TFLOAT32: return Element{.code = 7, .bytes = 4, .tf32 = true, .floating = true};
    case CU_TENSOR_MAP_DATA_TYPE_TFLOAT32_FTZ: return Element{.code = 8, .bytes = 4, .tf32 = true, .floating = true};
    case CU_TENSOR_MAP_DATA_TYPE_16U4_ALIGN8B:
      return Element{.code = 11, .bytes = 1, .tf32 = false, .floating = false, .values = 2, .stored = 1};
    case CU_TENSOR_MAP_DATA_TYPE_16U4_ALIGN16B:
      return Element{.code = 12, .bytes = 8, .tf32 = false, .floating = false, .values = 16, .stored = 16};
    case CU_TENSOR_MAP_DATA_TYPE_16U6_ALIGN16B:
      return Element{.code = 13, .bytes = 12, .tf32 = false, .floating = false, .values = 16, .stored = 16};
    default: return std::nullopt;
  }
}

struct Swizzle {
  uint32_t mode;
  uint32_t atomicity;
  uint32_t span;
};

std::optional<Swizzle> swizzle(CUtensorMapSwizzle value) {
  switch (value) {
    case CU_TENSOR_MAP_SWIZZLE_NONE: return Swizzle{.mode = 0, .atomicity = 0, .span = 0};
    case CU_TENSOR_MAP_SWIZZLE_32B: return Swizzle{.mode = 1, .atomicity = 0, .span = 32};
    case CU_TENSOR_MAP_SWIZZLE_64B: return Swizzle{.mode = 2, .atomicity = 0, .span = 64};
    case CU_TENSOR_MAP_SWIZZLE_128B: return Swizzle{.mode = 3, .atomicity = 0, .span = 128};
    case CU_TENSOR_MAP_SWIZZLE_128B_ATOM_32B: return Swizzle{.mode = 3, .atomicity = 1, .span = 128};
    case CU_TENSOR_MAP_SWIZZLE_128B_ATOM_32B_FLIP_8B: return Swizzle{.mode = 3, .atomicity = 2, .span = 128};
    case CU_TENSOR_MAP_SWIZZLE_128B_ATOM_64B: return Swizzle{.mode = 3, .atomicity = 3, .span = 128};
    default: return std::nullopt;
  }
}

void put32(uint8_t *bytes, size_t offset, uint32_t value) { std::memcpy(bytes + offset, &value, sizeof(value)); }
uint32_t get32(const uint8_t *bytes, size_t offset) {
  uint32_t value = 0;
  std::memcpy(&value, bytes + offset, sizeof(value));
  return value;
}

struct Common {
  CUtensorMapDataType type;
  uint32_t rank;
  void *address;
  const cuuint64_t *dimensions;
  const cuuint64_t *strides;
  const cuuint32_t *traversal;
  CUtensorMapInterleave interleave;
  CUtensorMapSwizzle swizzle;
  CUtensorMapL2promotion promotion;
  CUtensorMapFloatOOBfill fill;
};

// Validates and writes the fields every mode shares, as cuTensorMapEncodeTiled documents their limits.
CUresult encodeCommon(CUtensorMap *map, const Common &common, uint32_t minimumRank, Mode mode, Element &chosen, Swizzle &layout) {
  if (!map || reinterpret_cast<uintptr_t>(map) % 64 != 0 || !common.address || !common.dimensions || !common.traversal)
    return CUDA_ERROR_INVALID_VALUE;
  const auto type = element(common.type);
  const auto arrangement = swizzle(common.swizzle);
  if (!type) return CUDA_ERROR_INVALID_VALUE;
  if (!arrangement || common.rank < minimumRank || common.rank > 5 || common.interleave > CU_TENSOR_MAP_INTERLEAVE_32B
      || common.promotion > CU_TENSOR_MAP_L2_PROMOTION_L2_256B || common.fill > CU_TENSOR_MAP_FLOAT_OOB_FILL_NAN_REQUEST_ZERO_FMA)
    return CUDA_ERROR_INVALID_VALUE;
  if (common.interleave != CU_TENSOR_MAP_INTERLEAVE_NONE && common.rank < 3) return CUDA_ERROR_INVALID_VALUE;
  if (common.interleave == CU_TENSOR_MAP_INTERLEAVE_32B && common.swizzle != CU_TENSOR_MAP_SWIZZLE_32B) return CUDA_ERROR_INVALID_VALUE;
  if (common.fill == CU_TENSOR_MAP_FLOAT_OOB_FILL_NAN_REQUEST_ZERO_FMA && !type->floating) return CUDA_ERROR_INVALID_VALUE;
  if (common.type == CU_TENSOR_MAP_DATA_TYPE_16U6_ALIGN16B && common.interleave != CU_TENSOR_MAP_INTERLEAVE_NONE)
    return CUDA_ERROR_INVALID_VALUE;
  const uint64_t alignment = common.interleave == CU_TENSOR_MAP_INTERLEAVE_32B || type->padded() ? 32 : 16;
  const auto address = reinterpret_cast<uint64_t>(common.address);
  if (address % alignment != 0) return CUDA_ERROR_INVALID_VALUE;
  if (!common.strides) return CUDA_ERROR_INVALID_VALUE;
  if (common.dimensions[0] % (type->padded() ? 128 : type->values) != 0) return CUDA_ERROR_INVALID_VALUE;
  for (uint32_t index = 0; index < common.rank; ++index) {
    if (common.dimensions[index] == 0 || common.dimensions[index] > (uint64_t{1} << 32)) return CUDA_ERROR_INVALID_VALUE;
    if (common.traversal[index] == 0 || common.traversal[index] > 8) return CUDA_ERROR_INVALID_VALUE;
  }
  for (uint32_t index = 0; index + 1 < common.rank; ++index)
    if (common.strides[index] % alignment != 0 || common.strides[index] >= (uint64_t{1} << 40)) return CUDA_ERROR_INVALID_VALUE;
  auto *bytes = reinterpret_cast<uint8_t *>(map);
  std::memset(bytes, 0, Bytes);
  std::memcpy(bytes, &address, sizeof(address));
  put32(bytes, 8,
        ((common.rank - 1) << RankShift) | (type->code << ElementShift) | (static_cast<uint32_t>(common.interleave) << InterleaveShift)
            | ((arrangement->mode & 3) << SwizzleShift) | (common.fill != CU_TENSOR_MAP_FLOAT_OOB_FILL_NONE ? NaNFillBit : 0)
            | (type->tf32 ? TF32Bit : 0) | (arrangement->atomicity << AtomicityShift) | (arrangement->mode > 3 ? SwizzleHighBit : 0));
  uint32_t high = 0;
  for (uint32_t index = 0; index + 1 < common.rank; ++index) {
    const uint64_t units = common.strides[index] >> 4;
    put32(bytes, 0x0c + (index * 4), static_cast<uint32_t>(units));
    high |= static_cast<uint32_t>(units >> 32) << (index * 4);
  }
  put32(bytes, 0x1c, high);
  uint32_t traversal = 0;
  for (uint32_t index = 0; index < common.rank; ++index) {
    put32(bytes, 0x20 + (index * 4), static_cast<uint32_t>(common.dimensions[index] - 1));
    traversal |= (common.traversal[index] - 1) << (index * 3);
  }
  put32(bytes, 0x34, traversal);
  put32(bytes, 0x40, static_cast<uint32_t>(mode));
  put32(bytes, 0x44, static_cast<uint32_t>(common.promotion));
  chosen = *type;
  layout = *arrangement;
  return CUDA_SUCCESS;
}
} // namespace tensor_map

} // namespace

namespace {
CUresult releaseDeviceMemory(CUdeviceptr pointer) {
  const auto binding = pointerBinding(pointer);
  if (!binding || binding->offset != 0) return CUDA_ERROR_INVALID_VALUE;
  if (!releaseAllocation(binding->allocation)) return CUDA_ERROR_UNKNOWN;
  untrackDevice(pointer);
  return CUDA_SUCCESS;
}

bool releaseToPool(CUdeviceptr pointer);
CUresult allocateFromPool(CUdeviceptr *pointer, size_t size, uintptr_t handle, std::optional<CUstream> stream = std::nullopt);

struct GraphMemoryAllocation {
  CUdeviceptr address{};
  size_t bytesize{};
  uint64_t span{};
  int device{};
  CUgraph graph{};
  CUgraphNode node{};
  CUgraphNode freeNode{};
  bool accounted{};
  bool pendingLive{};
  bool hasFreeNode{};
  bool everLaunched{};
  bool freedByMemFree{};
  bool addressHandedOver{};
  bool captured{};
  CUmemPoolProps poolProps{};
  std::vector<CUmemAccessDesc> accessDescs;
};

struct MemAllocNodeParameters {
  CUdeviceptr pointer{};
  size_t bytesize{};
  CUmemPoolProps poolProps{};
  std::vector<CUmemAccessDesc> accessDescs;
  std::shared_ptr<GraphMemoryAllocation> allocation;
};

struct MemFreeNodeParameters {
  CUdeviceptr pointer{};
  std::shared_ptr<GraphMemoryAllocation> allocation;
};

struct GraphMemoryAccounting {
  uint64_t usedCurrent{};
  uint64_t usedHigh{};
  uint64_t reservedHigh{};
};

std::mutex graphMemoryMutex;
std::map<CUdeviceptr, std::shared_ptr<GraphMemoryAllocation>> graphMemoryAllocations;
std::set<CUdeviceptr> graphMemoryMapped;
std::map<int, std::map<uint64_t, int>> graphMemoryBlocks;
std::array<GraphMemoryAccounting, gemstone::MaximumDeviceCount> graphMemoryAccounting;
std::map<CUgraphExec, bool> graphExecAutoFree;
std::map<CUgraph, CUgraphExec> graphExecOwners;

GraphMemoryAccounting &graphMemoryAccount(int device) {
  return graphMemoryAccounting[static_cast<size_t>(std::clamp(device, 0, static_cast<int>(gemstone::MaximumDeviceCount) - 1))];
}

CUresult graphMemoryBind(const std::shared_ptr<GraphMemoryAllocation> &allocation) {
  gemstone::execution::Error failure;
  auto id = bindAllocation(allocation->span, allocation->address, false, AllocationKind::Device, &failure);
  if (!id && allocation->span != allocation->bytesize)
    id = bindAllocation(allocation->bytesize, allocation->address, false, AllocationKind::Device, &failure);
  if (!id) return failure.kind == FailureKind::OutOfResources ? CUDA_ERROR_OUT_OF_MEMORY : CUDA_ERROR_UNKNOWN;
  if (const auto status = trackPointer(allocation->address, allocation->bytesize, *id, nullptr, AllocationKind::Device);
      status != CUDA_SUCCESS) {
    (void)releaseAllocation(*id);
    return status;
  }
  detachFromContext(allocation->address);
  graphMemoryMapped.insert(allocation->address);
  return CUDA_SUCCESS;
}

void graphMemoryRelease(const std::shared_ptr<GraphMemoryAllocation> &allocation) {
  if (!graphMemoryMapped.contains(allocation->address)) return;
  (void)releaseDeviceMemory(allocation->address);
  graphMemoryMapped.erase(allocation->address);
}

CUresult graphMemoryAllocate(size_t bytesize, CUdeviceptr *address, uint64_t *span) {
  return reserveDeviceAddress(bytesize, address, span);
}

void graphMemoryAccountAllocate(const std::shared_ptr<GraphMemoryAllocation> &allocation) {
  std::scoped_lock const lock{graphMemoryMutex};
  if (allocation->accounted) return;
  auto &blocks = graphMemoryBlocks[allocation->device];
  const auto found = blocks.find(allocation->span);
  if (found != blocks.end() && found->second > 0) {
    if (--found->second == 0) blocks.erase(found);
  } else {
    auto &account = graphMemoryAccount(allocation->device);
    account.usedCurrent += allocation->span;
    account.usedHigh = std::max(account.usedHigh, account.usedCurrent);
    account.reservedHigh = std::max(account.reservedHigh, account.usedCurrent);
  }
  allocation->accounted = true;
}

void graphMemoryAccountFree(const std::shared_ptr<GraphMemoryAllocation> &allocation) {
  std::scoped_lock const lock{graphMemoryMutex};
  if (!allocation->accounted) return;
  allocation->accounted = false;
  ++graphMemoryBlocks[allocation->device][allocation->span];
}

CUresult graphMemoryAllocateStep(const std::shared_ptr<GraphMemoryAllocation> &allocation) {
  std::scoped_lock const lock{graphMemoryMutex};
  return graphMemoryMapped.contains(allocation->address) ? CUDA_SUCCESS : graphMemoryBind(allocation);
}

CUresult graphMemoryFreeStep(const std::shared_ptr<GraphMemoryAllocation> &allocation) {
  std::scoped_lock const lock{graphMemoryMutex};
  graphMemoryRelease(allocation);
  allocation->pendingLive = false;
  return CUDA_SUCCESS;
}

std::optional<CUresult> graphMemoryFree(CUdeviceptr pointer) {
  std::shared_ptr<GraphMemoryAllocation> allocation;
  {
    std::scoped_lock const lock{graphMemoryMutex};
    const auto found = graphMemoryAllocations.find(pointer);
    if (found == graphMemoryAllocations.end()) return std::nullopt;
    if (found->second->hasFreeNode || (!found->second->everLaunched && !found->second->captured) || found->second->freedByMemFree)
      return CUDA_ERROR_INVALID_VALUE;
    graphMemoryRelease(found->second);
    found->second->freedByMemFree = true;
    found->second->pendingLive = false;
    allocation = found->second;
  }
  graphMemoryAccountFree(allocation);
  return CUDA_SUCCESS;
}

struct PoolBlock {
  CUdeviceptr pointer;
  size_t size;
  const void *stream;
  uint64_t order;
  bool queued;
  bool held;
};

struct PoolGhost {
  CUdeviceptr pointer;
  size_t size;
  uint64_t flags;
};

struct MemoryPool {
  int device = -1;
  CUmemAllocationType allocType = CU_MEM_ALLOCATION_TYPE_PINNED;
  CUmemLocationType locationType = CU_MEM_LOCATION_TYPE_DEVICE;
  int locationId = 0;
  uint64_t reservedCurrent = 0;
  uint64_t reservedHigh = 0;
  uint64_t liveBytes = 0;
  uint64_t idleBytes = 0;
  uint64_t usedCurrent = 0;
  uint64_t usedHigh = 0;
  uint64_t releaseThreshold = 0;
  bool destroyed = false;
  CUmemAllocationHandleType handleTypes = CU_MEM_HANDLE_TYPE_NONE;
  uint64_t identity = 0;
  unsigned imports = 0;
  std::vector<PoolBlock> idle;
  std::vector<PoolGhost> ghosts;
  std::map<int, CUmemAccess_flags> access;
  [[nodiscard]] bool managed() const { return allocType == CU_MEM_ALLOCATION_TYPE_MANAGED; }
};

struct PoolAllocation {
  uintptr_t pool;
  size_t size;
};

constexpr size_t PoolExportKeyBytes = 32;
using PoolExportKey = std::array<uint8_t, PoolExportKeyBytes>;

struct ImportedBlock {
  uintptr_t pool;
  PoolExportKey key;
  unsigned references;
};

std::mutex poolMutex;
std::map<uintptr_t, MemoryPool> memoryPools{{DefaultMemoryPool, MemoryPool{}}};
std::map<CUdeviceptr, ImportedBlock> importedBlocks;
std::map<CUdeviceptr, PoolAllocation> poolAllocations;
uintptr_t nextMemoryPool = DefaultMemoryPool + 0x10;
uint64_t lastPoolFree = 0;
std::map<CUevent, std::pair<const void *, uint64_t>> poolEventMarks;
std::vector<uintptr_t> currentMemoryPools(gemstone::MaximumDeviceCount, DefaultMemoryPool);

constexpr uint64_t PoolReservationQuantum = uint64_t{32} << 20;
constexpr size_t MaximumPoolGhosts = 64;

uint64_t poolReservationFor(uint64_t bytes) {
  if (bytes == 0) return 0;
  return ((bytes + PoolReservationQuantum - 1) / PoolReservationQuantum) * PoolReservationQuantum;
}

size_t poolMappingLength(size_t size) {
  const auto granularity = gemstone::platform::allocationGranularity();
  const auto bytes = size == 0 ? size_t{1} : size;
  return (bytes + granularity - 1) & ~(granularity - 1);
}

void setPoolReserved(MemoryPool &pool, uint64_t bytes) {
  pool.reservedCurrent = bytes;
  pool.reservedHigh = std::max(pool.reservedHigh, bytes);
}

void refreshPoolReservation(MemoryPool &pool) { setPoolReserved(pool, poolReservationFor(pool.liveBytes + pool.idleBytes)); }

void releasePoolBlock(const MemoryPool &pool, CUdeviceptr pointer) {
  if (pool.managed()) {
    (void)freeMirror(pointer);
    return;
  }
  (void)releaseDeviceMemory(pointer);
}

CUresult detachPoolMirror(CUdeviceptr pointer, uint64_t *flags);

void discardPoolGhost(const MemoryPool &pool, const PoolGhost &ghost) {
  if (!pool.managed()) return;
  std::scoped_lock const lock{mirrorMutex};
  mirrorStorage.erase(ghost.pointer);
}

void addPoolGhost(MemoryPool &pool, PoolGhost ghost) {
  if (pool.managed()
      && !gemstone::platform::replaceRange(ghost.pointer, poolMappingLength(ghost.size), gemstone::platform::Protection::None)) {
    std::scoped_lock const lock{mirrorMutex};
    mirrorStorage.erase(ghost.pointer);
    return;
  }
  if (pool.ghosts.size() >= MaximumPoolGhosts) {
    discardPoolGhost(pool, pool.ghosts.front());
    pool.ghosts.erase(pool.ghosts.begin());
  }
  pool.ghosts.push_back(ghost);
}

void releaseIdleBlock(MemoryPool &pool, size_t index) {
  const auto block = pool.idle[index];
  pool.idle.erase(pool.idle.begin() + static_cast<ptrdiff_t>(index));
  pool.idleBytes -= block.size;
  uint64_t flags = 0;
  if (pool.managed()) {
    (void)detachPoolMirror(block.pointer, &flags);
  } else {
    (void)releaseDeviceMemory(block.pointer);
  }
  addPoolGhost(pool, PoolGhost{.pointer = block.pointer, .size = block.size, .flags = flags});
  refreshPoolReservation(pool);
}

void trimPool(MemoryPool &pool, uint64_t keep) {
  for (size_t index = pool.idle.size(); index-- > 0;) {
    const auto current = poolReservationFor(pool.liveBytes + pool.idleBytes);
    if (current <= keep || poolReservationFor(pool.liveBytes) == current) break;
    if (!pool.idle[index].queued && !pool.idle[index].held) releaseIdleBlock(pool, index);
  }
  refreshPoolReservation(pool);
}

auto livePool(uintptr_t handle) -> std::map<uintptr_t, MemoryPool>::iterator {
  const auto found = memoryPools.find(handle);
  return found == memoryPools.end() || found->second.destroyed ? memoryPools.end() : found;
}

void reclaimPool(std::map<uintptr_t, MemoryPool>::iterator found) {
  auto &pool = found->second;
  std::erase_if(pool.idle, [&pool](const PoolBlock &block) {
    if (block.queued) return false;
    releasePoolBlock(pool, block.pointer);
    pool.idleBytes -= block.size;
    return true;
  });
  for (const auto &ghost : pool.ghosts)
    discardPoolGhost(pool, ghost);
  pool.ghosts.clear();
  pool.reservedCurrent = 0;
  if (pool.liveBytes == 0 && pool.idle.empty()) memoryPools.erase(found);
}

CUresult rebindPoolBlock(CUdeviceptr pointer) {
  const auto device = std::max(activeDevice(), 0);
  const auto physical = physicalDevice(device);
  std::vector<uint64_t> ids;
  uint64_t size = 0;
  uint32_t previous = physical;
  {
    std::scoped_lock const lock{pointerMutex};
    for (const auto &p : pointers)
      if (p.base == pointer && deviceScoped(p.kind)) {
        ids.push_back(p.id);
        size = p.size;
        previous = physicalDevice(p.device);
      }
  }
  if (ids.empty()) return CUDA_SUCCESS;
  if (previous != physical) {
    if (!deviceLedger.tryCharge(physical, size, deviceSpec().totalGlobalMemoryBytes)) return CUDA_ERROR_OUT_OF_MEMORY;
    deviceLedger.refund(previous, size);
  }
  {
    std::scoped_lock const lock{pointerMutex};
    for (auto &p : pointers)
      if (p.base == pointer && deviceScoped(p.kind)) p.device = device;
  }
  const auto devices = peerDevices(static_cast<int>(physical));
  for (const auto id : ids)
    if (!client->call(SetAllocationDevices{.allocation = AllocationId{static_cast<int64_t>(id)}, .devices = static_cast<int32_t>(devices)}))
      return CUDA_ERROR_UNKNOWN;
  return CUDA_SUCCESS;
}

CUresult detachPoolMirror(CUdeviceptr pointer, uint64_t *flags) {
  uint64_t kept = 0;
  {
    std::scoped_lock const lock{mirrorMutex};
    const auto *view = mirrors.exact(pointer);
    if (!view || view->ownership != gemstone::MemoryOwnership::Owned) return CUDA_ERROR_INVALID_VALUE;
    kept = view->flags;
    if (const auto status = unregisterMirror(pointer); status != CUDA_SUCCESS) return status;
    mirrors.remove(pointer, gemstone::MemoryOwnership::Owned);
  }
  untrackDevice(pointer);
  *flags = kept;
  return CUDA_SUCCESS;
}

CUresult reattachPoolMirror(CUdeviceptr pointer, size_t size, uint64_t flags) {
  if (!gemstone::platform::commitRange(pointer, poolMappingLength(size), gemstone::platform::Protection::ReadWrite))
    return CUDA_ERROR_OUT_OF_MEMORY;
  if (const auto status = registerMirror(pointer, size, false); status != CUDA_SUCCESS) return status;
  bool added = false;
  {
    std::scoped_lock const lock{mirrorMutex};
    added = mirrors.add({.base = pointer, .size = size}, gemstone::MemoryOwnership::Owned, flags);
  }
  if (added) return CUDA_SUCCESS;
  if (const auto status = unregisterMirror(pointer); status != CUDA_SUCCESS) return status;
  untrackDevice(pointer);
  return CUDA_ERROR_INVALID_VALUE;
}

CUresult allocateDeviceAt(CUdeviceptr pointer, size_t size) {
  if (const auto status = liveContext(CUDA_ERROR_INVALID_VALUE); status != CUDA_SUCCESS) return status;
  if (executionReady() != CUDA_SUCCESS) return CUDA_ERROR_NOT_INITIALIZED;
  if (!deviceLedger.fits(physicalDevice(std::max(activeDevice(), 0)), size, deviceSpec().totalGlobalMemoryBytes))
    return CUDA_ERROR_OUT_OF_MEMORY;
  return bindDeviceMemory(pointer, size, nullptr);
}

const void *poolStreamKey(CUstream stream) {
  if (!stream || stream == CU_STREAM_LEGACY) return nullptr;
  return stream == CU_STREAM_PER_THREAD ? gemstone::CommandQueue::perThreadStreamKey() : static_cast<const void *>(stream);
}

bool poolStreamCovers(const void *synchronised, const void *freed) {
  return synchronised == freed || (!synchronised && !commands().isNonBlocking(freed));
}

bool reusablePoolBlock(const PoolBlock &block, size_t size, std::optional<CUstream> stream) {
  return block.size == size && (!block.queued || (stream && block.stream == poolStreamKey(*stream)));
}

CUresult makePoolRoom(uintptr_t handle, size_t size, std::optional<CUstream> stream) {
  const auto fits = [size] {
    return deviceLedger.fits(physicalDevice(std::max(activeDevice(), 0)), size, deviceSpec().totalGlobalMemoryBytes);
  };
  std::optional<CUstream> freeing;
  {
    std::scoped_lock const lock{poolMutex};
    const auto found = livePool(handle);
    if (found == memoryPools.end() || found->second.managed() || fits()) return CUDA_SUCCESS;
    for (const auto &block : found->second.idle) {
      if (reusablePoolBlock(block, size, stream)) return CUDA_SUCCESS;
      if (stream && block.queued && block.stream == poolStreamKey(*stream)) freeing = stream;
    }
  }
  if (freeing)
    if (const auto status = queueStatus(commands().wait(commands().snapshot(*freeing))); status != CUDA_SUCCESS) return status;
  std::scoped_lock const lock{poolMutex};
  const auto found = livePool(handle);
  if (found == memoryPools.end()) return CUDA_SUCCESS;
  for (size_t index = found->second.idle.size(); index-- > 0 && !fits();)
    if (!found->second.idle[index].queued) releaseIdleBlock(found->second, index);
  return CUDA_SUCCESS;
}

void reclaimSynchronisedPoolMemory() {
  std::scoped_lock const lock{poolMutex};
  for (auto &[_, pool] : memoryPools)
    if (!pool.managed()) trimPool(pool, 0);
}

template <class Covers> void synchronisePools(Covers covers) {
  std::scoped_lock const lock{poolMutex};
  for (auto &[_, pool] : memoryPools) {
    bool released = false;
    for (auto &block : pool.idle)
      if (block.held && covers(block)) {
        block.held = false;
        released = true;
      }
    if (released && !pool.destroyed) trimPool(pool, pool.releaseThreshold);
  }
}

CUresult drainStream(CUstream stream) {
  if (const auto status = liveContext(CUDA_ERROR_INVALID_CONTEXT); status != CUDA_SUCCESS) return status;
  if (const auto dropped = droppedStream(stream)) return *dropped;
  const auto status = queueStatus(commands().wait(commands().snapshot(stream)));
  synchronisePools([key = poolStreamKey(stream)](const PoolBlock &block) { return !block.queued && poolStreamCovers(key, block.stream); });
  return status;
}

CUresult allocateFromPool(CUdeviceptr *pointer, size_t size, uintptr_t handle, std::optional<CUstream> stream) {
  if (!pointer) return CUDA_ERROR_INVALID_VALUE;
  if (const auto status = makePoolRoom(handle, size, stream); status != CUDA_SUCCESS) return status;
  std::scoped_lock const lock{poolMutex};
  const auto found = livePool(handle);
  if (found == memoryPools.end()) return CUDA_ERROR_INVALID_HANDLE;
  auto &pool = found->second;
  if (pool.imports != 0) return CUDA_ERROR_INVALID_VALUE;
  CUdeviceptr address = 0;
  auto reusable = pool.idle.begin();
  while (reusable != pool.idle.end() && !reusablePoolBlock(*reusable, size, stream))
    ++reusable;
  if (reusable != pool.idle.end()) {
    address = reusable->pointer;
    if (!pool.managed())
      if (const auto status = rebindPoolBlock(address); status != CUDA_SUCCESS) return status;
    pool.idle.erase(reusable);
    pool.idleBytes -= size;
  } else {
    auto ghost = pool.ghosts.begin();
    while (ghost != pool.ghosts.end() && ghost->size != size)
      ++ghost;
    if (ghost != pool.ghosts.end()) {
      address = ghost->pointer;
      const auto status = pool.managed() ? reattachPoolMirror(address, size, ghost->flags) : allocateDeviceAt(address, size);
      if (status != CUDA_SUCCESS) return status;
      pool.ghosts.erase(ghost);
    } else {
      if (pool.managed()) {
        void *host = nullptr;
        const auto status = mirroredAllocate(&host, size, false);
        if (status != CUDA_SUCCESS) return status;
        address = reinterpret_cast<CUdeviceptr>(host);
      } else if (const auto status = allocate(&address, size, nullptr); status != CUDA_SUCCESS) {
        return status;
      }
    }
  }
  pool.liveBytes += size;
  pool.usedCurrent += size;
  pool.usedHigh = std::max(pool.usedHigh, pool.usedCurrent);
  detachFromContext(address);
  poolAllocations.emplace(address, PoolAllocation{.pool = handle, .size = size});
  refreshPoolReservation(pool);
  *pointer = address;
  return CUDA_SUCCESS;
}

std::optional<uint64_t> freeToPool(CUdeviceptr pointer, const void *stream) {
  std::scoped_lock const lock{poolMutex};
  const auto allocation = poolAllocations.find(pointer);
  if (allocation == poolAllocations.end()) return std::nullopt;
  const auto size = allocation->second.size;
  auto &pool = memoryPools.find(allocation->second.pool)->second;
  pool.usedCurrent -= size;
  pool.liveBytes -= size;
  poolAllocations.erase(allocation);
  const auto order = ++lastPoolFree;
  pool.idle.push_back({.pointer = pointer, .size = size, .stream = stream, .order = order, .queued = true, .held = true});
  pool.idleBytes += size;
  refreshPoolReservation(pool);
  return order;
}

void finishPoolFree(uint64_t order) {
  std::scoped_lock const lock{poolMutex};
  for (auto found = memoryPools.begin(); found != memoryPools.end(); ++found) {
    auto &pool = found->second;
    for (auto &block : pool.idle) {
      if (block.order != order) continue;
      block.queued = false;
      if (pool.destroyed) reclaimPool(found);
      else if (!block.held) trimPool(pool, pool.releaseThreshold);
      return;
    }
  }
}

bool releaseToPool(CUdeviceptr pointer) {
  const auto order = freeToPool(pointer, nullptr);
  if (order) finishPoolFree(*order);
  return order.has_value();
}

bool poolIdles(CUdeviceptr pointer) {
  for (const auto &[_, pool] : memoryPools)
    for (const auto &block : pool.idle)
      if (block.pointer == pointer) return true;
  return false;
}

std::optional<CUresult> legacyFreePoolBlock(CUdeviceptr pointer) {
  std::scoped_lock const lock{poolMutex};
  const auto allocation = poolAllocations.find(pointer);
  if (allocation == poolAllocations.end()) {
    if (poolIdles(pointer)) return CUDA_ERROR_INVALID_VALUE;
    return std::nullopt;
  }
  const auto handle = allocation->second.pool;
  const auto size = allocation->second.size;
  const auto found = memoryPools.find(handle);
  if (found == memoryPools.end()) return CUDA_ERROR_INVALID_VALUE;
  auto &pool = found->second;
  uint64_t flags = 0;
  if (pool.managed()) {
    if (const auto status = detachPoolMirror(pointer, &flags); status != CUDA_SUCCESS) return status;
  } else if (const auto status = releaseDeviceMemory(pointer); status != CUDA_SUCCESS) {
    return status;
  }
  poolAllocations.erase(allocation);
  pool.liveBytes -= size;
  if (pool.destroyed) {
    const PoolGhost ghost{.pointer = pointer, .size = size, .flags = flags};
    discardPoolGhost(pool, ghost);
    reclaimPool(found);
  } else {
    addPoolGhost(pool, PoolGhost{.pointer = pointer, .size = size, .flags = flags});
    refreshPoolReservation(pool);
  }
  return CUDA_SUCCESS;
}

bool poolAlreadyFreed(CUdeviceptr pointer) {
  std::scoped_lock const lock{poolMutex};
  if (poolIdles(pointer)) return true;
  for (const auto &[handle, pool] : memoryPools)
    for (const auto &ghost : pool.ghosts)
      if (ghost.pointer == pointer) return true;
  return false;
}

std::optional<bool> poolBlockManaged(CUdeviceptr pointer) {
  std::scoped_lock const lock{poolMutex};
  const auto allocation = poolAllocations.find(pointer);
  if (allocation == poolAllocations.end()) return std::nullopt;
  const auto found = memoryPools.find(allocation->second.pool);
  if (found == memoryPools.end()) return std::nullopt;
  return found->second.managed();
}

CUresult poolAdviceStatus(CUdeviceptr pointer, bool managed) {
  const auto poolBlock = poolBlockManaged(pointer);
  if (poolBlock && *poolBlock) return CUDA_ERROR_NOT_SUPPORTED;
  if (managed) return CUDA_SUCCESS;
  return CUDA_ERROR_INVALID_VALUE;
}

CUmemoryPool poolHandleOf(CUdeviceptr pointer) {
  std::scoped_lock const lock{poolMutex};
  if (const auto imported = importedBlocks.find(pointer); imported != importedBlocks.end())
    return reinterpret_cast<CUmemoryPool>(imported->second.pool);
  const auto found = poolAllocations.find(pointer);
  return found == poolAllocations.end() ? nullptr : reinterpret_cast<CUmemoryPool>(found->second.pool);
}

CUmemAllocationHandleType poolHandleTypes(CUdeviceptr pointer) {
  std::scoped_lock const lock{poolMutex};
  const auto found = poolAllocations.find(pointer);
  return found == poolAllocations.end() ? CU_MEM_HANDLE_TYPE_NONE : memoryPools.at(found->second.pool).handleTypes;
}

void pruneImportedBlocks() {
  std::erase_if(importedBlocks, [](const auto &entry) {
    const auto metadata = pointerMetadata(entry.first);
    return !metadata || metadata->base != entry.first || !metadata->imported();
  });
}

bool importedFromPool(CUdeviceptr pointer) {
  std::scoped_lock const lock{poolMutex};
  return importedBlocks.contains(pointer);
}

std::optional<CUresult> releaseImportedBlock(CUdeviceptr pointer) {
  std::scoped_lock const lock{poolMutex};
  pruneImportedBlocks();
  const auto found = importedBlocks.find(pointer);
  if (found == importedBlocks.end()) return std::nullopt;
  if (found->second.references > 1) {
    --found->second.references;
    return CUDA_SUCCESS;
  }
  const auto allocation = pointerMetadata(pointer);
  if (!allocation) return CUDA_ERROR_INVALID_VALUE;
  if (!client->call(CloseImportedAllocation{AllocationId{static_cast<int64_t>(allocation->id)}})) return CUDA_ERROR_UNKNOWN;
  untrackDevice(pointer);
  importedBlocks.erase(found);
  return CUDA_SUCCESS;
}
} // namespace

namespace {
struct StreamAttributes {
  CUsynchronizationPolicy syncPolicy = CU_SYNC_POLICY_AUTO;
  CUaccessPolicyWindow accessPolicyWindow{};
  int priority = 0;
};

struct StreamRegistration {
  CUcontext context;
  int priority;
  bool destroyed = false;
  StreamAttributes attributes;
};
std::mutex streamContextMutex;
std::map<CUstream, StreamRegistration> streamContexts;
std::map<CUevent, CUcontext> eventContexts;
std::map<CUcontext, std::vector<gemstone::CommandQueue::Ticket>> contextWaits;
std::map<CUcontext, std::set<const void *>> contextPerThreadStreams;
StreamAttributes legacyStreamAttributes;

StreamAttributes *attributesOf(CUstream stream) {
  if (!stream || stream == CU_STREAM_LEGACY || stream == CU_STREAM_PER_THREAD) return &legacyStreamAttributes;
  const auto found = streamContexts.find(stream);
  if (found == streamContexts.end() || found->second.destroyed) return nullptr;
  return &found->second.attributes;
}

void registerPerThreadStream(CUstream stream) {
  if (stream != CU_STREAM_PER_THREAD) return;
  std::scoped_lock const lock{streamContextMutex};
  contextPerThreadStreams[activeContext()].insert(gemstone::CommandQueue::perThreadStreamKey());
}

std::vector<CUstream> contextStreamsLocked(CUcontext context) {
  std::vector<CUstream> streams;
  for (auto entry = streamContexts.begin(); entry != streamContexts.end();) {
    const auto &[stream, registration] = *entry;
    if (registration.context != context) {
      ++entry;
      continue;
    }
    if (registration.destroyed && commands().ready(commands().snapshot(stream))) {
      entry = streamContexts.erase(entry);
      continue;
    }
    streams.push_back(stream);
    ++entry;
  }
  if (activeContext() == context) {
    streams.push_back(CU_STREAM_LEGACY);
    streams.push_back(CU_STREAM_PER_THREAD);
  }
  return streams;
}

std::vector<gemstone::CommandQueue::Ticket> &pendingWaitsLocked(CUcontext context) {
  auto &waits = contextWaits[context];
  std::erase_if(waits, [](const auto &ticket) { return commands().ready(ticket); });
  return waits;
}

void registerStream(CUstream created, int priority) {
  std::vector<gemstone::CommandQueue::Ticket> waits;
  {
    std::scoped_lock const lock{streamContextMutex};
    streamContexts.try_emplace(created, StreamRegistration{.context = activeContext(), .priority = priority, .attributes = {}});
    waits = pendingWaitsLocked(activeContext());
  }
  if (!waits.empty()) commands().submit(created, [] { return 0; }, std::move(waits));
}

std::set<CUstream> droppedStreams;

void dropContextHandles(CUcontext context) {
  std::scoped_lock const lock{streamContextMutex};
  for (auto entry = streamContexts.begin(); entry != streamContexts.end();) {
    const auto &[stream, registration] = *entry;
    if (registration.context != context) {
      ++entry;
      continue;
    }
    if (!registration.destroyed) {
      (void)commands().destroyStream(stream);
      droppedStreams.insert(stream);
    }
    entry = streamContexts.erase(entry);
  }
  std::erase_if(eventContexts, [context](const auto &entry) {
    if (entry.second != context) return false;
    (void)commands().destroyEvent(entry.first);
    captures.forget(entry.first);
    return true;
  });
  contextWaits.erase(context);
  contextPerThreadStreams.erase(context);
  std::scoped_lock const legacy{legacyMutex};
  if (const auto entry = legacyStreams.find(context); entry != legacyStreams.end()) {
    (void)commands().destroyStream(entry->second);
    legacyStreams.erase(entry);
  }
}

std::optional<CUresult> droppedStream(CUstream stream) {
  {
    std::scoped_lock const lock{streamContextMutex};
    if (!droppedStreams.contains(stream)) return std::nullopt;
  }
  const auto status = liveContext(CUDA_ERROR_INVALID_HANDLE);
  return status == CUDA_SUCCESS ? CUDA_ERROR_INVALID_HANDLE : status;
}

void deactivatePrimary(int device, CUcontext context) {
  if (!contextIsLive(context)) return;
  (void)waitCommands();
  CUcontext implicit = context;
  implicitContext.compare_exchange_strong(implicit, nullptr, std::memory_order_acq_rel);
  clearPeerAccess(physicalDevice(device));
  clearContextPeerAccess(context);
  retireContext(context);
  dropContextHandles(context);
}

int streamDevice(CUstream stream) {
  CUcontext context = nullptr;
  {
    std::scoped_lock const lock{streamContextMutex};
    if (const auto found = streamContexts.find(stream); found != streamContexts.end()) context = found->second.context;
  }
  return context ? std::max(contextDevice(context), 0) : std::max(activeDevice(), 0);
}
} // namespace

extern "C" {

CUresult cuInit(unsigned flags) {
  if (flags != 0) return CUDA_ERROR_INVALID_VALUE;
  if (deviceCountValue() == 0) return CUDA_ERROR_NO_DEVICE;
  const auto ready = executionReady();
  if (ready == CUDA_SUCCESS) driverInitialised.store(true);
  return ready;
}

CUresult cuDriverGetVersion(int *version) {
  if (!version) return CUDA_ERROR_INVALID_VALUE;
  *version = CUDA_VERSION;
  return CUDA_SUCCESS;
}

CUresult cuDeviceGetCount(int *count) {
  if (!count) return CUDA_ERROR_INVALID_VALUE;
  *count = deviceCountValue();
  return CUDA_SUCCESS;
}

CUresult cuDeviceGet(CUdevice *device, int ordinal) {
  if (!device) return reportFailure(CUDA_ERROR_INVALID_VALUE, "cuDeviceGet");
  if (!validDevice(ordinal)) return reportFailure(CUDA_ERROR_INVALID_DEVICE, "cuDeviceGet");
  *device = ordinal;
  return CUDA_SUCCESS;
}

CUresult cuDeviceGetAttribute(int *value, CUdevice_attribute attribute, CUdevice device) {
  return driverStatus(cudaDeviceGetAttribute(value, static_cast<cudaDeviceAttr>(attribute), device));
}

CUresult cuDeviceGetName(char *name, int length, CUdevice device) {
  return validDevice(device) ? copyString(name, length, deviceName()) : CUDA_ERROR_INVALID_VALUE;
}

CUresult cuDeviceGetPCIBusId(char *busId, int length, CUdevice device) {
  if (!validDevice(device)) return CUDA_ERROR_INVALID_DEVICE;
  const auto id = gemstone::devicePciBusId(physicalDevice(device));
  const auto status = copyString(busId, length, id);
  return status == CUDA_SUCCESS && id.size() >= static_cast<size_t>(length) ? CUDA_ERROR_INVALID_VALUE : status;
}

CUresult cuDeviceGetByPCIBusId(CUdevice *device, const char *busId) {
  if (!device || !busId) return CUDA_ERROR_INVALID_VALUE;
  for (int ordinal = 0; ordinal < deviceCountValue(); ++ordinal)
    if (gemstone::devicePciBusId(physicalDevice(ordinal)) == busId) {
      *device = ordinal;
      return CUDA_SUCCESS;
    }
  return CUDA_ERROR_INVALID_VALUE;
}

CUresult cuDeviceTotalMem_v2(size_t *bytes, CUdevice device) {
  if (!bytes || !validDevice(device)) return CUDA_ERROR_INVALID_VALUE;
  *bytes = deviceSpec().totalGlobalMemoryBytes;
  return CUDA_SUCCESS;
}

CUresult cuDeviceTotalMem(unsigned *bytes, CUdevice device) {
  if (!bytes || !validDevice(device)) return CUDA_ERROR_INVALID_VALUE;
  *bytes = UINT32_MAX;
  return CUDA_SUCCESS;
}

CUresult cuDeviceComputeCapability(int *major, int *minor, CUdevice device) {
  if (!major || !minor || !validDevice(device)) return CUDA_ERROR_INVALID_VALUE;
  std::tie(*major, *minor) = computeCapability();
  return CUDA_SUCCESS;
}

CUresult cuDeviceGetProperties(CUdevprop *properties, CUdevice device) {
  if (!properties || !validDevice(device)) return CUDA_ERROR_INVALID_VALUE;
  properties->maxThreadsPerBlock = device_limits::MaxThreadsPerBlock;
  properties->maxThreadsDim[0] = device_limits::MaxBlockDimX;
  properties->maxThreadsDim[1] = device_limits::MaxBlockDimY;
  properties->maxThreadsDim[2] = device_limits::MaxBlockDimZ;
  properties->maxGridSize[0] = device_limits::MaxGridDimX;
  properties->maxGridSize[1] = device_limits::MaxGridDimY;
  properties->maxGridSize[2] = device_limits::MaxGridDimZ;
  properties->sharedMemPerBlock = device_limits::MaxSharedMemoryPerBlock;
  properties->totalConstantMemory = device_limits::TotalConstantMemory;
  properties->SIMDWidth = device_limits::WarpSize;
  properties->memPitch = device_limits::MaxPitch;
  properties->regsPerBlock = device_limits::MaxRegistersPerBlock;
  properties->clockRate = deviceSpec().clockRateKhz;
  properties->textureAlign = device_limits::TextureAlignment;
  return CUDA_SUCCESS;
}

CUresult cuDeviceGetUuid_v2(CUuuid *uuid, CUdevice device) {
  if (!uuid || !validDevice(device)) return CUDA_ERROR_INVALID_VALUE;
  const auto bytes = gemstone::deviceUuid(physicalDevice(device));
  std::memcpy(uuid->bytes, bytes.data(), bytes.size());
  return CUDA_SUCCESS;
}

CUresult cuDeviceGetLuid([[maybe_unused]] char *luid, [[maybe_unused]] unsigned int *deviceNodeMask, [[maybe_unused]] CUdevice device) {
#ifdef _WIN32
  if (!luid || !deviceNodeMask || !validDevice(device)) return CUDA_ERROR_INVALID_VALUE;
  const auto uuid = gemstone::deviceUuid(physicalDevice(device));
  std::memcpy(luid, uuid.data(), 8);
  *deviceNodeMask = 1;
  return CUDA_SUCCESS;
#else
  return CUDA_ERROR_NOT_SUPPORTED;
#endif
}

CUresult cuDeviceGetTexture1DLinearMaxWidth(size_t *width, CUarray_format, unsigned, CUdevice device) {
  if (!width || !validDevice(device)) return CUDA_ERROR_INVALID_VALUE;
  *width = device_limits::MaxTexture1DLinearWidth;
  return CUDA_SUCCESS;
}

CUresult cuDeviceGetP2PAttribute(int *value, CUdevice_P2PAttribute attribute, CUdevice source, CUdevice destination) {
  if (!value || !validDevice(source) || !validDevice(destination)) return CUDA_ERROR_INVALID_VALUE;
  const bool distinct = source != destination;
  switch (attribute) {
    case CU_DEVICE_P2P_ATTRIBUTE_PERFORMANCE_RANK: *value = 1; break;
    case CU_DEVICE_P2P_ATTRIBUTE_ACCESS_SUPPORTED:
    case CU_DEVICE_P2P_ATTRIBUTE_NATIVE_ATOMIC_SUPPORTED:
    case CU_DEVICE_P2P_ATTRIBUTE_CUDA_ARRAY_ACCESS_SUPPORTED: *value = distinct ? 1 : 0; break;
    default: *value = 0;
  }
  return CUDA_SUCCESS;
}

CUresult cuDeviceCanAccessPeer(int *value, CUdevice source, CUdevice destination) {
  if (!value || !validDevice(source) || !validDevice(destination)) return CUDA_ERROR_INVALID_VALUE;
  *value = source != destination ? 1 : 0;
  return CUDA_SUCCESS;
}

// Libraries probe these while building dispatch tables; no atomic operation is advertised, but the query succeeds
// so the consumer makes that decision rather than treating the driver as uninitialised.
CUresult cuDeviceGetHostAtomicCapabilities(unsigned *capabilities, const CUatomicOperation *, unsigned count, CUdevice device) {
  if (!capabilities || !validDevice(device)) return CUDA_ERROR_INVALID_VALUE;
  std::fill_n(capabilities, count, 0U);
  return CUDA_SUCCESS;
}

CUresult cuDeviceGetP2PAtomicCapabilities(unsigned *capabilities, const CUatomicOperation *, unsigned count, CUdevice source,
                                          CUdevice destination) {
  if (!capabilities || !validDevice(source) || !validDevice(destination)) return CUDA_ERROR_INVALID_VALUE;
  std::fill_n(capabilities, count, 0U);
  return CUDA_SUCCESS;
}

CUresult cuDeviceGetDefaultMemPool(CUmemoryPool *pool, CUdevice device) {
  if (!pool || !validDevice(device)) return CUDA_ERROR_INVALID_VALUE;
  *pool = reinterpret_cast<CUmemoryPool>(DefaultMemoryPool);
  return CUDA_SUCCESS;
}

CUresult cuDeviceGetMemPool(CUmemoryPool *pool, CUdevice device) {
  if (!pool || !validDevice(device)) return CUDA_ERROR_INVALID_VALUE;
  std::scoped_lock const lock{poolMutex};
  *pool = reinterpret_cast<CUmemoryPool>(currentMemoryPools[device]);
  return CUDA_SUCCESS;
}

CUresult cuDeviceSetMemPool(CUdevice device, CUmemoryPool pool) {
  if (!validDevice(device)) return CUDA_ERROR_INVALID_VALUE;
  const auto handle = reinterpret_cast<uintptr_t>(pool);
  std::scoped_lock const lock{poolMutex};
  if (handle != DefaultMemoryPool && !memoryPools.contains(handle)) return CUDA_ERROR_INVALID_HANDLE;
  if (handle != DefaultMemoryPool && memoryPools.at(handle).imports != 0) return CUDA_ERROR_INVALID_VALUE;
  currentMemoryPools[device] = handle;
  return CUDA_SUCCESS;
}

CUresult cuDeviceGraphMemTrim(CUdevice device) {
  if (!validDevice(device)) return CUDA_ERROR_INVALID_DEVICE;
  if (const auto pending = waitCommands(); pending != CUDA_SUCCESS) return pending;
  std::scoped_lock const lock{graphMemoryMutex};
  auto &blocks = graphMemoryBlocks[device];
  auto &account = graphMemoryAccount(device);
  for (const auto &[span, count] : blocks)
    account.usedCurrent -= span * static_cast<uint64_t>(count);
  blocks.clear();
  return CUDA_SUCCESS;
}

CUresult cuDeviceGetGraphMemAttribute(CUdevice device, CUgraphMem_attribute attribute, void *value) {
  if (!value) return CUDA_ERROR_INVALID_VALUE;
  if (!validDevice(device)) return CUDA_ERROR_INVALID_DEVICE;
  std::scoped_lock const lock{graphMemoryMutex};
  auto &account = graphMemoryAccount(device);
  account.usedHigh = std::max(account.usedHigh, account.usedCurrent);
  account.reservedHigh = std::max(account.reservedHigh, account.usedCurrent);
  switch (attribute) {
    case CU_GRAPH_MEM_ATTR_USED_MEM_CURRENT:
    case CU_GRAPH_MEM_ATTR_RESERVED_MEM_CURRENT: *static_cast<cuuint64_t *>(value) = account.usedCurrent; return CUDA_SUCCESS;
    case CU_GRAPH_MEM_ATTR_USED_MEM_HIGH: *static_cast<cuuint64_t *>(value) = account.usedHigh; return CUDA_SUCCESS;
    case CU_GRAPH_MEM_ATTR_RESERVED_MEM_HIGH: *static_cast<cuuint64_t *>(value) = account.reservedHigh; return CUDA_SUCCESS;
    default: return CUDA_ERROR_INVALID_VALUE;
  }
}

CUresult cuDeviceSetGraphMemAttribute(CUdevice device, CUgraphMem_attribute attribute, void *value) {
  if (!value) return CUDA_ERROR_INVALID_VALUE;
  if (!validDevice(device)) return CUDA_ERROR_INVALID_DEVICE;
  if (*static_cast<cuuint64_t *>(value) != 0) return CUDA_ERROR_INVALID_VALUE;
  std::scoped_lock const lock{graphMemoryMutex};
  auto &account = graphMemoryAccount(device);
  switch (attribute) {
    case CU_GRAPH_MEM_ATTR_USED_MEM_HIGH: account.usedHigh = account.usedCurrent; return CUDA_SUCCESS;
    case CU_GRAPH_MEM_ATTR_RESERVED_MEM_HIGH: account.reservedHigh = account.usedCurrent; return CUDA_SUCCESS;
    default: return CUDA_ERROR_INVALID_VALUE;
  }
}

CUresult cuCtxCreate_v2(CUcontext *context, unsigned flags, CUdevice device) {
  if (!context || !validDevice(device) || !validContextFlags(flags)) return CUDA_ERROR_INVALID_VALUE;
  if (const auto latched = stickyError.load(); latched != CUDA_SUCCESS) return latched;
  const uint64_t handle = nextContext.fetch_add(1);
  if (handle == 0) return CUDA_ERROR_UNKNOWN;
  *context = reinterpret_cast<CUcontext>(static_cast<uintptr_t>(handle));
  auto status = trackContext(*context, device);
  if (status == CUDA_SUCCESS) status = cuCtxPushCurrent_v2(*context);
  if (status != CUDA_SUCCESS) {
    untrackContext(*context);
    *context = nullptr;
    return status;
  }
  std::scoped_lock const lock{contextMutex};
  createdContextFlags.emplace(*context, flags);
  return CUDA_SUCCESS;
}

// CUDA 13 headers omit this revision, but callers built against CUDA 11.4 to 12.4 still resolve it.
CUresult cuCtxCreate_v3(CUcontext *context, CUexecAffinityParam *, int, unsigned flags, CUdevice device) {
  return cuCtxCreate_v2(context, flags, device);
}

CUresult cuCtxCreate_v4(CUcontext *context, CUctxCreateParams *, unsigned flags, CUdevice device) {
  return cuCtxCreate_v2(context, flags, device);
}

CUresult cuCtxEnablePeerAccess(CUcontext peerContext, unsigned flags) {
  const auto peer = contextDevice(peerContext);
  const auto device = activeDevice();
  if (flags != 0) return CUDA_ERROR_INVALID_VALUE;
  if (peer < 0 || !contextIsLive(activeContext()) || peer == device) return CUDA_ERROR_INVALID_DEVICE;
  return enableContextPeerAccess(activeContext(), peerContext);
}

CUresult cuCtxDisablePeerAccess(CUcontext peerContext) {
  const auto peer = contextDevice(peerContext);
  const auto device = activeDevice();
  if (peer < 0 || !contextIsLive(activeContext()) || peer == device) return CUDA_ERROR_INVALID_DEVICE;
  return disableContextPeerAccess(activeContext(), peerContext);
}

CUresult cuMemcpyPeer(CUdeviceptr destination, CUcontext destinationContext, CUdeviceptr source, CUcontext sourceContext, size_t size) {
  if (!contextIsLive(destinationContext) || !contextIsLive(sourceContext)) return CUDA_ERROR_INVALID_CONTEXT;
  return cuMemcpyDtoD_v2(destination, source, size);
}

CUresult cuMemcpyPeerAsync(CUdeviceptr destination, CUcontext destinationContext, CUdeviceptr source, CUcontext sourceContext, size_t size,
                           CUstream stream) {
  if (!contextIsLive(destinationContext) || !contextIsLive(sourceContext)) return CUDA_ERROR_INVALID_CONTEXT;
  return cuMemcpyDtoDAsync_v2(destination, source, size, stream);
}

CUresult cuCtxDestroy_v2(CUcontext context) {
  if (executionShuttingDown.load()) return CUDA_ERROR_DEINITIALIZED;
  if (!contextIsLive(context) || primaryDeviceOf(context)) return CUDA_ERROR_INVALID_CONTEXT;
  (void)waitCommands();
  clearContextPeerAccess(context);
  untrackContext(context);
  std::scoped_lock const lock{streamContextMutex};
  contextWaits.erase(context);
  contextPerThreadStreams.erase(context);
  return CUDA_SUCCESS;
}

namespace {
CUresult synchronizeDriver() {
  if (const auto status = liveContext(); status != CUDA_SUCCESS) return status;
  std::vector<CUstream> streams;
  {
    std::scoped_lock const lock{streamContextMutex};
    streams = contextStreamsLocked(activeContext());
  }
  if (const auto observed = unlessCaptureObserved(streams); observed != CUDA_SUCCESS) return observed;
  const auto status = waitCommands();
  synchronisePools([](const PoolBlock &block) { return !block.queued; });
  return status;
}
} // namespace

CUresult cuCtxSynchronize() { return synchronizeDriver(); }

CUresult cuCtxSynchronize_v2(CUcontext) { return synchronizeDriver(); }

CUresult cuCtxRecordEvent(CUcontext context, CUevent event) {
  if (!contextIsLive(context)) return CUDA_ERROR_INVALID_CONTEXT;
  std::scoped_lock const lock{streamContextMutex};
  const auto owner = eventContexts.find(event);
  if (owner == eventContexts.end() || owner->second != context) return CUDA_ERROR_INVALID_HANDLE;
  const auto streams = contextStreamsLocked(context);
  if (captures.invalidate(streams)) return CUDA_ERROR_STREAM_CAPTURE_UNSUPPORTED;
  const auto &threads = contextPerThreadStreams[context];
  std::vector<const void *> targets;
  targets.reserve(streams.size() + threads.size());
  for (auto *const stream : streams)
    targets.push_back(commandKey(stream, context));
  for (const auto *perThread : threads)
    targets.push_back(perThread);
  if (!commands().recordContextEvent(event, targets)) return CUDA_ERROR_INVALID_HANDLE;
  captures.forget(event);
  return CUDA_SUCCESS;
}

CUresult cuCtxWaitEvent(CUcontext context, CUevent event) {
  if (!contextIsLive(context)) return CUDA_ERROR_INVALID_CONTEXT;
  std::vector<CUstream> streams;
  std::vector<const void *> perThread;
  {
    std::scoped_lock const lock{streamContextMutex};
    const auto ticket = commands().eventTicket(event);
    if (!ticket) return CUDA_ERROR_INVALID_HANDLE;
    streams = contextStreamsLocked(context);
    if (captures.invalidate(streams, event)) return CUDA_ERROR_STREAM_CAPTURE_UNSUPPORTED;
    pendingWaitsLocked(context).push_back(*ticket);
    const auto &threads = contextPerThreadStreams[context];
    perThread.assign(threads.begin(), threads.end());
  }
  for (auto *const stream : streams)
    commands().waitEvent(commandKey(stream, context), event);
  for (const auto *key : perThread)
    commands().waitEvent(key, event);
  return CUDA_SUCCESS;
}

CUresult cuCtxGetCurrent(CUcontext *context) {
  if (!context) return CUDA_ERROR_INVALID_VALUE;
  *context = currentContext;
  return CUDA_SUCCESS;
}

CUresult cuCtxSetCurrent(CUcontext context) {
  if (context && !knownContext(context)) return CUDA_ERROR_INVALID_VALUE;
  if (context) currentContext = context;
  else uncoverContext();
  return CUDA_SUCCESS;
}

CUresult cuCtxPushCurrent_v2(CUcontext context) {
  if (!knownContext(context)) return CUDA_ERROR_INVALID_VALUE;
  if (contextStackSize == ContextCapacity) return CUDA_ERROR_UNKNOWN;
  contextStack[contextStackSize++] = currentContext;
  currentContext = context;
  return CUDA_SUCCESS;
}

CUresult cuCtxPopCurrent_v2(CUcontext *context) {
  if (!currentContext) return CUDA_ERROR_INVALID_CONTEXT;
  if (context) *context = currentContext;
  uncoverContext();
  return CUDA_SUCCESS;
}

CUresult cuCtxGetDevice(CUdevice *device) {
  if (!device) return CUDA_ERROR_INVALID_VALUE;
  if (!knownContext(currentContext)) return CUDA_ERROR_INVALID_CONTEXT;
  *device = primaryDeviceOf(currentContext).value_or(contextDevice(currentContext));
  return CUDA_SUCCESS;
}

CUresult cuCtxGetDevice_v2(CUdevice *device, CUcontext context) {
  if (!device) return CUDA_ERROR_INVALID_VALUE;
  context = context ? context : currentContext;
  if (!contextIsLive(context)) return CUDA_ERROR_INVALID_CONTEXT;
  *device = contextDevice(context);
  return CUDA_SUCCESS;
}

CUresult cuCtxGetCacheConfig(CUfunc_cache *config) {
  if (!config) return CUDA_ERROR_INVALID_VALUE;
  auto *const context = activeContext();
  if (!contextIsLive(context)) return CUDA_ERROR_INVALID_CONTEXT;
  std::scoped_lock const lock{contextMutex};
  const auto found = cacheConfigs.find(context);
  *config = found == cacheConfigs.end() ? CU_FUNC_CACHE_PREFER_NONE : found->second;
  return CUDA_SUCCESS;
}

CUresult cuCtxSetCacheConfig(CUfunc_cache config) {
  if (config < CU_FUNC_CACHE_PREFER_NONE || config > CU_FUNC_CACHE_PREFER_EQUAL) return CUDA_ERROR_INVALID_VALUE;
  auto *const context = activeContext();
  if (!contextIsLive(context)) return CUDA_ERROR_INVALID_CONTEXT;
  std::scoped_lock const lock{contextMutex};
  cacheConfigs[context] = config;
  return CUDA_SUCCESS;
}

CUresult cuCtxGetSharedMemConfig(CUsharedconfig *config) {
  if (!config) return CUDA_ERROR_INVALID_VALUE;
  *config = CU_SHARED_MEM_CONFIG_FOUR_BYTE_BANK_SIZE;
  return CUDA_SUCCESS;
}

CUresult cuCtxSetSharedMemConfig(CUsharedconfig config) {
  const auto value = static_cast<int>(config);
  if (value < CU_SHARED_MEM_CONFIG_DEFAULT_BANK_SIZE || value > CU_SHARED_MEM_CONFIG_EIGHT_BYTE_BANK_SIZE) return CUDA_ERROR_INVALID_VALUE;
  return CUDA_SUCCESS;
}

CUresult cuCtxGetStreamPriorityRange(int *least, int *greatest) {
  if (least) *least = 0;
  if (greatest) *greatest = -5;
  return CUDA_SUCCESS;
}

CUresult cuCtxResetPersistingL2Cache() { return CUDA_SUCCESS; }

CUresult cuCtxGetId(CUcontext context, unsigned long long *id) {
  if (!id) return CUDA_ERROR_INVALID_VALUE;
  if (!context) context = activeContext();
  const auto uid = contextUidOf(context);
  if (uid == 0) return contextRetired(context) ? CUDA_ERROR_CONTEXT_IS_DESTROYED : CUDA_ERROR_INVALID_CONTEXT;
  *id = uid;
  return CUDA_SUCCESS;
}

CUresult cuCtxGetFlags(unsigned *flags) {
  if (!flags) return CUDA_ERROR_INVALID_VALUE;
  if (!currentContext) return CUDA_ERROR_INVALID_CONTEXT;
  if (const auto device = primaryDeviceOf(currentContext)) {
    constexpr unsigned hidden = CU_CTX_COREDUMP_ENABLE | CU_CTX_USER_COREDUMP_ENABLE;
    std::scoped_lock const lock{primaryContextMutex};
    *flags = contextIsLive(currentContext) ? (primaryContexts[*device].flags & ~hidden) | CU_CTX_MAP_HOST : 0;
    return CUDA_SUCCESS;
  }
  std::scoped_lock const lock{contextMutex};
  const auto found = createdContextFlags.find(currentContext);
  if (found == createdContextFlags.end())
    return retiredContexts.contains(currentContext) ? CUDA_ERROR_CONTEXT_IS_DESTROYED : CUDA_ERROR_INVALID_CONTEXT;
  *flags = found->second;
  return CUDA_SUCCESS;
}

CUresult cuCtxGetApiVersion(CUcontext, unsigned *version) {
  if (!version) return CUDA_ERROR_INVALID_VALUE;
  *version = CUDA_VERSION;
  return CUDA_SUCCESS;
}

namespace {
// Whether a device-side malloc or free has reached the heap, which its first word records.
bool deviceHeapUsed(CUdeviceptr region) {
  const auto binding = pointerBinding(region);
  uint64_t first = 0;
  return !binding || download(*binding, &first, sizeof(first)) != CUDA_SUCCESS || first != 0;
}

// The heap region of the active context, reserved on first use at the context's limit.
CUresult deviceHeapFor(std::optional<DeviceHeap> &heap) {
  auto *const context = activeContext();
  if (!contextIsLive(context)) return CUDA_ERROR_INVALID_CONTEXT;
  std::scoped_lock const lock{deviceHeapMutex};
  auto &state = deviceHeaps[context];
  const auto size = state.limit + DeviceHeapHeaderBytes;
  if (state.region == 0)
    if (const auto status = allocate(&state.region, size, nullptr); status != CUDA_SUCCESS) return status;
  const auto binding = pointerBinding(state.region);
  if (!binding) return CUDA_ERROR_UNKNOWN;
  heap = DeviceHeap{.region = AllocationId{static_cast<int64_t>(binding->allocation)}, .offset = {0}, .size = {static_cast<int64_t>(size)}};
  return CUDA_SUCCESS;
}

size_t *contextLimitField(ContextLimits &limits, CUlimit limit) {
  switch (limit) {
    case CU_LIMIT_STACK_SIZE: return &limits.stackSize;
    case CU_LIMIT_PRINTF_FIFO_SIZE: return &limits.printfFifoSize;
    case CU_LIMIT_DEV_RUNTIME_SYNC_DEPTH: return &limits.deviceRuntimeSyncDepth;
    case CU_LIMIT_DEV_RUNTIME_PENDING_LAUNCH_COUNT: return &limits.devicePendingLaunchCount;
    case CU_LIMIT_MAX_L2_FETCH_GRANULARITY: return &limits.l2FetchGranularity;
    case CU_LIMIT_PERSISTING_L2_CACHE_SIZE: return &limits.persistingL2CacheSize;
    default: return nullptr;
  }
}

bool reportedLimit(CUlimit limit, size_t *value) {
  switch (limit) {
    case CU_LIMIT_SHMEM_SIZE: *value = static_cast<size_t>(activeTargetLimits().maxSharedMemoryPerBlock); return true;
    case CU_LIMIT_CIG_ENABLED: *value = 0; return true;
    default: return false;
  }
}

CUresult rejectedLimit(CUlimit limit) {
  switch (limit) {
    case CU_LIMIT_SHMEM_SIZE:
    case CU_LIMIT_CIG_ENABLED: return CUDA_ERROR_NOT_PERMITTED;
    case CU_LIMIT_CIG_SHMEM_FALLBACK_ENABLED: return CUDA_ERROR_UNSUPPORTED_LIMIT;
    default: return CUDA_ERROR_INVALID_VALUE;
  }
}
} // namespace

CUresult cuCtxGetLimit(size_t *value, CUlimit limit) {
  if (!value) return CUDA_ERROR_INVALID_VALUE;
  auto *const context = activeContext();
  if (!contextIsLive(context)) return CUDA_ERROR_INVALID_CONTEXT;
  if (limit == CU_LIMIT_MALLOC_HEAP_SIZE) {
    std::scoped_lock const lock{deviceHeapMutex};
    const auto found = deviceHeaps.find(context);
    *value = found == deviceHeaps.end() ? DeviceHeapDefaultLimit : found->second.limit;
    return CUDA_SUCCESS;
  }
  if (reportedLimit(limit, value)) return CUDA_SUCCESS;
  std::scoped_lock const lock{contextMutex};
  auto *const field = contextLimitField(contextLimitsOf(context), limit);
  if (!field) return rejectedLimit(limit);
  *value = *field;
  return CUDA_SUCCESS;
}

CUresult cuCtxSetLimit(CUlimit limit, size_t value) {
  auto *const context = activeContext();
  if (!contextIsLive(context)) return CUDA_ERROR_INVALID_CONTEXT;
  if (limit != CU_LIMIT_MALLOC_HEAP_SIZE) {
    std::scoped_lock const lock{contextMutex};
    auto *const field = contextLimitField(contextLimitsOf(context), limit);
    if (!field) return rejectedLimit(limit);
    if (limit == CU_LIMIT_PERSISTING_L2_CACHE_SIZE) {
      const auto maximum = static_cast<size_t>(targetMemory().persistingL2Bytes.value_or(device_limits::MaxPersistingL2CacheSize));
      if (value > maximum) return CUDA_ERROR_INVALID_VALUE;
      const auto granularity = device_limits::PersistingL2CacheGranularity;
      *field = value == 0 ? 0 : (value + granularity - 1) / granularity * granularity;
      return CUDA_SUCCESS;
    }
    *field = limit == CU_LIMIT_DEV_RUNTIME_PENDING_LAUNCH_COUNT
                 ? std::clamp(value, device_limits::MinDevicePendingLaunchCount, device_limits::MaxDevicePendingLaunchCount)
                 : value;
    return CUDA_SUCCESS;
  }
  if (value > DeviceHeapMaximumLimit) return CUDA_ERROR_OUT_OF_MEMORY;
  if (const auto pending = waitCommands(); pending != CUDA_SUCCESS) return pending;
  std::scoped_lock const lock{deviceHeapMutex};
  auto &heap = deviceHeaps[context];
  if (heap.region != 0) {
    if (deviceHeapUsed(heap.region)) return CUDA_ERROR_INVALID_VALUE;
    if (const auto status = releaseDeviceMemory(heap.region); status != CUDA_SUCCESS) return status;
    heap.region = 0;
  }
  heap.limit = value;
  return CUDA_SUCCESS;
}

CUresult cuDevicePrimaryCtxRetain(CUcontext *context, CUdevice device) {
  if (!context) return CUDA_ERROR_INVALID_VALUE;
  if (!validDevice(device)) return CUDA_ERROR_INVALID_DEVICE;
  std::scoped_lock const lock{primaryContextMutex};
  auto &primary = primaryContexts[device];
  if (const auto status = activatePrimary(primary, device); status != CUDA_SUCCESS) return status;
  if (primary.references == UINT32_MAX) return CUDA_ERROR_UNKNOWN;
  ++primary.references;
  *context = primary.context;
  implicitContext.store(primary.context, std::memory_order_release);
  return CUDA_SUCCESS;
}

CUresult cuDevicePrimaryCtxRelease_v2(CUdevice device) {
  if (executionShuttingDown.load()) return CUDA_ERROR_DEINITIALIZED;
  if (!validDevice(device)) return CUDA_ERROR_INVALID_DEVICE;
  CUcontext context = nullptr;
  {
    std::scoped_lock const lock{primaryContextMutex};
    auto &primary = primaryContexts[device];
    if (primary.references == 0) return CUDA_ERROR_INVALID_CONTEXT;
    if (--primary.references != 0) return CUDA_SUCCESS;
    primary.runtimeReference = false;
    context = primary.context;
  }
  deactivatePrimary(device, context);
  return CUDA_SUCCESS;
}

CUresult cuDevicePrimaryCtxGetState(CUdevice device, unsigned *flags, int *active) {
  if (!validDevice(device)) return CUDA_ERROR_INVALID_DEVICE;
  if (!flags || !active) return CUDA_ERROR_INVALID_VALUE;
  std::scoped_lock const lock{primaryContextMutex};
  *flags = primaryContexts[device].flags;
  *active = contextIsLive(primaryContexts[device].context) ? 1 : 0;
  return CUDA_SUCCESS;
}

CUresult cuDevicePrimaryCtxSetFlags_v2(CUdevice device, unsigned flags) {
  if (!validDevice(device)) return CUDA_ERROR_INVALID_DEVICE;
  if (!validContextFlags(flags) || (flags & CU_CTX_MAP_HOST)) return CUDA_ERROR_INVALID_VALUE;
  std::scoped_lock const lock{primaryContextMutex};
  primaryContexts[device].flags = flags;
  return CUDA_SUCCESS;
}

CUresult cuDevicePrimaryCtxReset_v2(CUdevice device) {
  if (executionShuttingDown.load()) return CUDA_ERROR_DEINITIALIZED;
  if (!validDevice(device)) return CUDA_ERROR_INVALID_DEVICE;
  CUcontext context = nullptr;
  {
    std::scoped_lock const lock{primaryContextMutex};
    primaryContexts[device].flags = 0;
    context = primaryContexts[device].context;
  }
  deactivatePrimary(device, context);
  return CUDA_SUCCESS;
}

CUresult cuLogsRegisterCallback(CUlogsCallback callbackFunc, void *userData, CUlogsCallbackHandle *callbackOut) {
  if (!callbackFunc) {
    logMessage("callbackFunc cannot be NULL");
    return reportFailure(CUDA_ERROR_INVALID_VALUE, "cuLogsRegisterCallback");
  }
  auto entry = std::make_unique<CUlogsCallbackEntry_st>(CUlogsCallbackEntry_st{.callback = callbackFunc, .data = userData});
  if (callbackOut) *callbackOut = entry.get();
  std::scoped_lock const lock(driverLog.mutex);
  driverLog.callbacks.push_back(std::move(entry));
  return CUDA_SUCCESS;
}

CUresult cuLogsUnregisterCallback(CUlogsCallbackHandle callback) {
  if (!callback) {
    logMessage("Callback handle cannot be NULL");
    return reportFailure(CUDA_ERROR_INVALID_VALUE, "cuLogsUnregisterCallback");
  }
  {
    std::scoped_lock const lock(driverLog.mutex);
    const auto found = std::find_if(driverLog.callbacks.begin(), driverLog.callbacks.end(),
                                    [callback](const auto &entry) { return entry.get() == callback; });
    if (found != driverLog.callbacks.end()) {
      driverLog.callbacks.erase(found);
      return CUDA_SUCCESS;
    }
  }
  return reportFailure(CUDA_ERROR_INVALID_VALUE, "cuLogsUnregisterCallback");
}

CUresult cuLogsCurrent(CUlogIterator *iteratorOut, unsigned int flags) {
  if (!iteratorOut || flags) return reportFailure(CUDA_ERROR_INVALID_VALUE, "cuLogsCurrent");
  std::scoped_lock const lock(driverLog.mutex);
  *iteratorOut = driverLog.next;
  return CUDA_SUCCESS;
}

CUresult cuLogsDumpToMemory(CUlogIterator *iterator, char *buffer, size_t *size, unsigned int flags) {
  if (!buffer || !size || flags) return reportFailure(CUDA_ERROR_INVALID_VALUE, "cuLogsDumpToMemory");
  const auto capacity = *size ? *size - 1 : 0;
  const auto from = iterator ? *iterator : 0;
  std::string dump;
  CUlogIterator end = from;
  bool pending = false;
  {
    std::scoped_lock const lock(driverLog.mutex);
    pending = from < driverLog.next;
    for (const auto &line : driverLog.lines) {
      if (line.sequence < from) continue;
      if (dump.size() + line.text.size() > capacity) break;
      dump += line.text;
      end = line.sequence + 1;
    }
  }
  if (pending && dump.empty()) {
    *size = 0;
    logMessage("Provided buffer");
    return reportFailure(CUDA_ERROR_INVALID_VALUE, "cuLogsDumpToMemory");
  }
  if (*size) {
    std::memcpy(buffer, dump.data(), dump.size());
    buffer[dump.size()] = '\0';
  }
  *size = dump.size();
  if (iterator) *iterator = end;
  return CUDA_SUCCESS;
}

CUresult cuMemAlloc_v2(CUdeviceptr *pointer, size_t size) {
  if (const auto status = unlessCaptureProhibits(); status != CUDA_SUCCESS) return status;
  if (size == 0) {
    logMessage("Requested 0 byte allocation");
    return reportFailure(CUDA_ERROR_INVALID_VALUE, "cuMemAlloc_v2");
  }
  if (!deviceLedger.fits(physicalDevice(std::max(activeDevice(), 0)), size, deviceSpec().totalGlobalMemoryBytes))
    reclaimSynchronisedPoolMemory();
  return allocate(pointer, size, nullptr);
}

CUresult cuMemFree_v2(CUdeviceptr pointer) {
  if (const auto status = unlessCaptureProhibits(); status != CUDA_SUCCESS) return status;
  if (const auto status = liveContext(CUDA_SUCCESS); status != CUDA_SUCCESS) return status;
  if (const auto pending = waitCommands(); pending != CUDA_SUCCESS) return pending;
  if (pointer == 0) return CUDA_SUCCESS;
  if (const auto imported = releaseImportedBlock(pointer)) return *imported;
  if (releaseExternalBuffer(pointer)) return CUDA_SUCCESS;
  if (const auto pool = legacyFreePoolBlock(pointer)) return *pool;
  if (const auto mirrored = freeMirror(pointer)) return *mirrored;
  if (const auto graph = graphMemoryFree(pointer)) return *graph;
  return releaseDeviceMemory(pointer);
}

CUresult cuMemAllocManaged(CUdeviceptr *pointer, size_t size, unsigned) {
  if (!pointer) return CUDA_ERROR_INVALID_VALUE;
  void *host = nullptr;
  const auto status = mirroredAllocate(&host, size, false);
  if (status == CUDA_SUCCESS) *pointer = reinterpret_cast<uintptr_t>(host);
  return status;
}

CUresult cuMemAdvise(CUdeviceptr devPtr, size_t, CUmem_advise advice, CUdevice device) {
  const auto found = pointerMetadata(devPtr);
  if (!found) return CUDA_ERROR_INVALID_VALUE;
  const auto supported = [&] { return poolAdviceStatus(devPtr, found->managed()); };
  switch (advice) {
    case CU_MEM_ADVISE_SET_READ_MOSTLY:
    case CU_MEM_ADVISE_UNSET_READ_MOSTLY:
    case CU_MEM_ADVISE_UNSET_PREFERRED_LOCATION: return supported();
    case CU_MEM_ADVISE_SET_PREFERRED_LOCATION:
    case CU_MEM_ADVISE_SET_ACCESSED_BY:
    case CU_MEM_ADVISE_UNSET_ACCESSED_BY:
      if (device != CU_DEVICE_CPU && !validDevice(device)) return CUDA_ERROR_INVALID_DEVICE;
      return supported();
    default: return CUDA_ERROR_INVALID_VALUE;
  }
}

CUresult cuMemAdvise_v2(CUdeviceptr devPtr, size_t, CUmem_advise advice, CUmemLocation location) {
  const bool addressed = location.type == CU_MEM_LOCATION_TYPE_DEVICE || location.type == CU_MEM_LOCATION_TYPE_HOST;
  if (!addressed && location.type != CU_MEM_LOCATION_TYPE_HOST_NUMA && location.type != CU_MEM_LOCATION_TYPE_HOST_NUMA_CURRENT)
    return CUDA_ERROR_INVALID_VALUE;
  if (advice < CU_MEM_ADVISE_SET_READ_MOSTLY || advice > CU_MEM_ADVISE_UNSET_ACCESSED_BY) return CUDA_ERROR_INVALID_VALUE;
  if (!addressed)
    return advice == CU_MEM_ADVISE_SET_ACCESSED_BY || advice == CU_MEM_ADVISE_UNSET_ACCESSED_BY ? CUDA_ERROR_INVALID_VALUE : CUDA_SUCCESS;
  const auto found = pointerMetadata(devPtr);
  if (!found) return CUDA_ERROR_INVALID_VALUE;
  const auto supported = [&] { return poolAdviceStatus(devPtr, found->managed()); };
  switch (advice) {
    case CU_MEM_ADVISE_SET_READ_MOSTLY:
    case CU_MEM_ADVISE_UNSET_READ_MOSTLY:
    case CU_MEM_ADVISE_UNSET_PREFERRED_LOCATION: return supported();
    case CU_MEM_ADVISE_SET_PREFERRED_LOCATION:
    case CU_MEM_ADVISE_SET_ACCESSED_BY:
    case CU_MEM_ADVISE_UNSET_ACCESSED_BY:
      if (location.type == CU_MEM_LOCATION_TYPE_DEVICE && !validDevice(location.id)) return CUDA_ERROR_INVALID_VALUE;
      return supported();
    default: return CUDA_ERROR_INVALID_VALUE;
  }
}

CUresult cuMemPrefetchAsync(CUdeviceptr devPtr, size_t, CUdevice device, CUstream stream) {
  if (device != CU_DEVICE_CPU && !validDevice(device)) return CUDA_ERROR_INVALID_DEVICE;
  const auto found = pointerMetadata(devPtr);
  if (!found || !found->managed()) return CUDA_ERROR_INVALID_VALUE;
  return enqueueCommand(stream, Kind::Empty, [] { return CUDA_SUCCESS; });
}

CUresult cuMemPrefetchAsync_v2(CUdeviceptr devPtr, size_t size, CUmemLocation location, unsigned flags, CUstream stream) {
  if (flags != 0) return CUDA_ERROR_INVALID_VALUE;
  if (location.type != CU_MEM_LOCATION_TYPE_DEVICE && location.type != CU_MEM_LOCATION_TYPE_HOST) return CUDA_ERROR_INVALID_VALUE;
  return cuMemPrefetchAsync(devPtr, size, location.type == CU_MEM_LOCATION_TYPE_HOST ? CU_DEVICE_CPU : location.id, stream);
}

CUresult cuMemAllocHost_v2(void **pointer, size_t size) {
  if (const auto status = unlessCaptureProhibits(); status != CUDA_SUCCESS) return status;
  return mirroredAllocate(pointer, size, true);
}

CUresult cuMemAllocHost(void **pointer, unsigned size) { return cuMemAllocHost_v2(pointer, size); }

CUresult cuMemHostAlloc(void **pointer, size_t size, unsigned flags) {
  if (flags & ~(CU_MEMHOSTALLOC_PORTABLE | CU_MEMHOSTALLOC_DEVICEMAP | CU_MEMHOSTALLOC_WRITECOMBINED)) return CUDA_ERROR_INVALID_VALUE;
  return mirroredAllocate(pointer, size, true, flags);
}

CUresult cuMemFreeHost(void *pointer) {
  if (const auto status = liveContext(CUDA_SUCCESS); status != CUDA_SUCCESS) return status;
  if (const auto pending = waitCommands(); pending != CUDA_SUCCESS) return pending;
  if (!pointer) return CUDA_SUCCESS;
  return freeMirror(reinterpret_cast<uintptr_t>(pointer)).value_or(CUDA_ERROR_INVALID_VALUE);
}

CUresult cuMemHostGetDevicePointer_v2(CUdeviceptr *pointer, void *host, unsigned flags) {
  if (flags != 0 || !pointer || !host) return CUDA_ERROR_INVALID_VALUE;
  std::scoped_lock const lock{mirrorMutex};
  if (!mirrors.find(reinterpret_cast<uintptr_t>(host))) return CUDA_ERROR_INVALID_VALUE;
  *pointer = reinterpret_cast<uintptr_t>(host);
  return CUDA_SUCCESS;
}

CUresult cuMemHostGetFlags(unsigned *flags, void *host) {
  if (!flags || !host) return CUDA_ERROR_INVALID_VALUE;
  std::scoped_lock const lock{mirrorMutex};
  const auto *view = mirrors.find(reinterpret_cast<uintptr_t>(host));
  if (!view) return CUDA_ERROR_INVALID_VALUE;
  *flags = static_cast<unsigned>(view->flags);
  return CUDA_SUCCESS;
}

CUresult cuMemHostRegister_v2(void *pointer, size_t size, unsigned flags) {
  if (const auto status = liveContext(CUDA_SUCCESS); status != CUDA_SUCCESS) return status;
  const gemstone::MemoryRange range{.base = reinterpret_cast<uintptr_t>(pointer), .size = size};
  if (!range.valid() || (flags & ~15U)) return CUDA_ERROR_INVALID_VALUE;
  std::scoped_lock const lock{mirrorMutex};
  if (mirrors.overlaps(range)) return CUDA_ERROR_HOST_MEMORY_ALREADY_REGISTERED;
  if (const auto status = registerMirror(range.base, size, true); status != CUDA_SUCCESS) return status;
  mirrors.add(range, gemstone::MemoryOwnership::Borrowed, flags);
  return CUDA_SUCCESS;
}

CUresult cuMemHostUnregister(void *pointer) {
  if (!pointer) return CUDA_ERROR_INVALID_VALUE;
  if (const auto status = liveContext(CUDA_SUCCESS); status != CUDA_SUCCESS) return status;
  if (const auto pending = waitCommands(); pending != CUDA_SUCCESS) return pending;
  const auto address = reinterpret_cast<uintptr_t>(pointer);
  if (ownsExternalBuffer(address)) return CUDA_ERROR_INVALID_VALUE;
  if (const auto released = freeMirror(address, gemstone::MemoryOwnership::Borrowed)) return *released;
  return pointerMetadata(address) ? CUDA_ERROR_INVALID_VALUE : CUDA_ERROR_HOST_MEMORY_NOT_REGISTERED;
}

constexpr size_t VirtualMemoryGranularity = size_t{2} << 20;
constexpr uint32_t VirtualAccessWrite = 2;

struct VirtualPhysical {
  CUmemAllocationProp properties;
  int device;
  int physical;
  size_t charged;
};

struct VirtualRegistration {
  size_t size;
  uint64_t allocation;
};

std::mutex virtualMemoryMutex;
gemstone::vm::Registry virtualMemory;
std::map<uint64_t, VirtualPhysical> virtualPhysicalRecords;
std::map<uintptr_t, VirtualRegistration> virtualRegistrations;

void detachVirtualRegistrations(const gemstone::vm::Reservation &reservation, uintptr_t begin, uintptr_t end);

constexpr uintptr_t ProcessOwner = 0;

CUresult virtualStatus(gemstone::vm::Status status) {
  using gemstone::vm::Status;
  switch (status) {
    case Status::Success: return CUDA_SUCCESS;
    case Status::InvalidHandle: return CUDA_ERROR_INVALID_HANDLE;
    case Status::OutOfMemory: return CUDA_ERROR_OUT_OF_MEMORY;
    case Status::Busy:
    case Status::NotMapped:
    case Status::InvalidValue: return CUDA_ERROR_INVALID_VALUE;
  }
  return CUDA_ERROR_INVALID_VALUE;
}

void refundVirtualPhysical(uint64_t handle) {
  const auto found = virtualPhysicalRecords.find(handle);
  if (found == virtualPhysicalRecords.end()) return;
  deviceLedger.refund(static_cast<uint32_t>(found->second.physical), found->second.charged);
  virtualPhysicalRecords.erase(found);
}

CUresult reserveVirtualAddress(CUdeviceptr *pointer, size_t size, size_t alignment, CUdeviceptr requested) {
  if (!pointer) return CUDA_ERROR_INVALID_VALUE;
  if (const auto ready = executionReady(); ready != CUDA_SUCCESS) return ready;
  if (size == 0 || size % VirtualMemoryGranularity != 0) return CUDA_ERROR_INVALID_VALUE;
  if (requested != 0 && requested % gemstone::vm::pageSize() != 0) return CUDA_ERROR_INVALID_VALUE;
  if (alignment & (alignment - 1)) return CUDA_ERROR_INVALID_VALUE;
  const size_t placement = std::max(alignment, VirtualMemoryGranularity);
  std::scoped_lock const lock{virtualMemoryMutex};
  uintptr_t address = 0;
  if (requested != 0 && virtualMemory.reserve(&address, size, placement, requested, ProcessOwner, 0) == gemstone::vm::Status::Success) {
    *pointer = address;
    return CUDA_SUCCESS;
  }
  for (;;) {
    uintptr_t candidate = 0;
    {
      std::scoped_lock const stateLock{stateMutex};
      if (nextDeviceAddress == 0) nextDeviceAddress = keplerDevice() ? 0x0000008000000000 : 0x0000400000000000;
      candidate = (static_cast<uintptr_t>(nextDeviceAddress) + placement - 1) & ~static_cast<uintptr_t>(placement - 1);
      nextDeviceAddress = candidate + size;
    }
    const auto status = virtualMemory.reserve(&address, size, placement, 0, ProcessOwner, candidate);
    if (status == gemstone::vm::Status::Success) {
      *pointer = address;
      return CUDA_SUCCESS;
    }
    if (status != gemstone::vm::Status::InvalidValue) return virtualStatus(status);
  }
}

CUresult attachVirtualMapping(uintptr_t address, size_t size, uint64_t *registration) {
  gemstone::execution::Error failure;
  const auto id = bindAllocation(size, address, true, AllocationKind::Virtual, &failure);
  if (!id) return failure.kind == FailureKind::OutOfResources ? CUDA_ERROR_OUT_OF_MEMORY : CUDA_ERROR_UNKNOWN;
  if (const auto tracked = trackPointer(address, size, *id, nullptr, AllocationKind::Virtual); tracked != CUDA_SUCCESS) {
    (void)releaseAllocation(*id);
    return tracked;
  }
  {
    std::scoped_lock const mirrorLock{mirrorMutex};
    if (!mirrors.add({.base = address, .size = size}, gemstone::MemoryOwnership::Borrowed, 0)) {
      untrackDevice(address);
      (void)releaseAllocation(*id);
      return CUDA_ERROR_UNKNOWN;
    }
  }
  *registration = *id;
  return CUDA_SUCCESS;
}

void detachVirtualMapping(uintptr_t address, size_t size, uint64_t registration) {
  {
    std::scoped_lock const mirrorLock{mirrorMutex};
    mirrors.remove(address, gemstone::MemoryOwnership::Borrowed, size);
  }
  untrackDevice(address);
  if (registration) (void)releaseAllocation(registration);
}

void detachVirtualRegistrations(const gemstone::vm::Reservation &reservation, uintptr_t begin, uintptr_t end) {
  const uintptr_t low = reservation.base;
  const uintptr_t high = reservation.base + reservation.size;
  auto entry = virtualRegistrations.lower_bound(begin);
  if (entry != virtualRegistrations.begin()) {
    const auto previous = std::prev(entry);
    if (previous->first >= low && previous->first + previous->second.size >= begin) entry = previous;
  }
  while (entry != virtualRegistrations.end() && entry->first <= end && entry->first < high) {
    detachVirtualMapping(entry->first, entry->second.size, entry->second.allocation);
    entry = virtualRegistrations.erase(entry);
  }
}

CUresult attachVirtualRegistration(uintptr_t begin, uintptr_t end) {
  uint64_t registration = 0;
  if (const auto status = attachVirtualMapping(begin, end - begin, &registration); status != CUDA_SUCCESS) return status;
  virtualRegistrations.emplace(begin, VirtualRegistration{.size = end - begin, .allocation = registration});
  return CUDA_SUCCESS;
}

CUresult refreshVirtualRegistrations(const gemstone::vm::Reservation &reservation, uintptr_t begin, uintptr_t end) {
  detachVirtualRegistrations(reservation, begin, end);
  std::vector<uintptr_t> boundaries;
  for (const auto &[address, mapping] : reservation.mappings) {
    boundaries.push_back(address);
    boundaries.push_back(address + mapping.size);
  }
  for (const auto &[address, access] : reservation.accesses) {
    boundaries.push_back(address);
    boundaries.push_back(address + access.size);
  }
  std::sort(boundaries.begin(), boundaries.end());
  boundaries.erase(std::unique(boundaries.begin(), boundaries.end()), boundaries.end());
  if (boundaries.empty()) return CUDA_SUCCESS;
  uintptr_t runStart = 0;
  bool running = false;
  for (size_t index = 0; index + 1 < boundaries.size(); ++index) {
    const uintptr_t at = boundaries[index];
    const bool accessible = virtualMemory.mappingAt(at) != nullptr && gemstone::vm::Registry::accessAt(reservation, at) != 0;
    if (accessible && !running) {
      runStart = at;
      running = true;
    } else if (!accessible && running) {
      running = false;
      if (runStart <= end && begin <= at)
        if (const auto status = attachVirtualRegistration(runStart, at); status != CUDA_SUCCESS) return status;
    }
  }
  if (running && runStart <= end && begin <= boundaries.back())
    if (const auto status = attachVirtualRegistration(runStart, boundaries.back()); status != CUDA_SUCCESS) return status;
  return CUDA_SUCCESS;
}

CUresult mapVirtual(CUdeviceptr address, size_t size, size_t offset, uint64_t handle) {
  if (const auto ready = executionReady(); ready != CUDA_SUCCESS) return ready;
  if (size == 0 || address % VirtualMemoryGranularity != 0) return CUDA_ERROR_INVALID_VALUE;
  if (const auto pending = waitCommands(); pending != CUDA_SUCCESS) return pending;
  std::scoped_lock const lock{virtualMemoryMutex};
  const auto *record = virtualMemory.physical(handle);
  if (!record) return CUDA_ERROR_INVALID_VALUE;
  if (offset != 0 || size != record->size) return CUDA_ERROR_NOT_SUPPORTED;
  return virtualStatus(virtualMemory.map(ProcessOwner, address, size, handle, offset, VirtualMemoryGranularity));
}

CUresult unmapVirtual(CUdeviceptr address, size_t size) {
  if (const auto ready = executionReady(); ready != CUDA_SUCCESS) return ready;
  if (const auto pending = waitCommands(); pending != CUDA_SUCCESS) return pending;
  std::scoped_lock const lock{virtualMemoryMutex};
  const auto [reservationBase, reservation] = virtualMemory.reservationEntry(address);
  if (!reservation) return CUDA_ERROR_INVALID_VALUE;
  const auto *mapping = virtualMemory.mappingAt(address);
  if (!mapping) {
    if (size == 0 || address - reservationBase > reservation->size || size > reservation->size - (address - reservationBase))
      return CUDA_ERROR_INVALID_VALUE;
    const auto next = reservation->mappings.lower_bound(address);
    return next != reservation->mappings.end() && next->first < address + size ? CUDA_ERROR_INVALID_VALUE : CUDA_SUCCESS;
  }
  if (mapping->size != size) return CUDA_ERROR_INVALID_VALUE;
  uint64_t handle = 0;
  if (virtualMemory.unmap(ProcessOwner, address, size, &handle) != gemstone::vm::Status::Success) return CUDA_ERROR_INVALID_VALUE;
  if (!virtualMemory.physical(handle)) refundVirtualPhysical(handle);
  return refreshVirtualRegistrations(*virtualMemory.reservationAt(address), address, address + size);
}

struct VirtualPointer {
  uintptr_t reservationBase;
  size_t reservationSize;
  uintptr_t mappingBase;
  size_t mappingSize;
  uint32_t access;
  uint64_t physical;
  int device;
};

bool virtualPointer(CUdeviceptr pointer, VirtualPointer *metadata) {
  std::scoped_lock const lock{virtualMemoryMutex};
  const auto [base, reservation] = virtualMemory.reservationEntry(pointer);
  if (!reservation) return false;
  *metadata = VirtualPointer{.reservationBase = base,
                             .reservationSize = reservation->size,
                             .mappingBase = 0,
                             .mappingSize = 0,
                             .access = gemstone::vm::Registry::accessAt(*reservation, pointer),
                             .physical = 0,
                             .device = 0};
  if (const auto [mappingBase, mapping] = virtualMemory.mappingEntry(pointer); mapping) {
    metadata->mappingBase = mappingBase;
    metadata->mappingSize = mapping->size;
    metadata->physical = mapping->physical;
    if (const auto found = virtualPhysicalRecords.find(mapping->physical); found != virtualPhysicalRecords.end())
      metadata->device = found->second.device;
  }
  return true;
}

bool virtualMappingAccess(CUdeviceptr pointer, uint32_t *access) {
  std::scoped_lock const lock{virtualMemoryMutex};
  const auto [base, reservation] = virtualMemory.reservationEntry(pointer);
  if (!reservation) return false;
  if (!virtualMemory.mappingEntry(pointer).second) return false;
  *access = gemstone::vm::Registry::accessAt(*reservation, pointer);
  return true;
}
CUresult cuMemAddressReserve(CUdeviceptr *ptr, size_t size, size_t alignment, CUdeviceptr addr, unsigned long long flags) {
  if (flags != 0) return CUDA_ERROR_INVALID_VALUE;
  return reserveVirtualAddress(ptr, size, alignment, addr);
}

CUresult cuMemAddressFree(CUdeviceptr ptr, size_t size) {
  if (const auto ready = executionReady(); ready != CUDA_SUCCESS) return ready;
  if (const auto pending = waitCommands(); pending != CUDA_SUCCESS) return pending;
  std::scoped_lock const lock{virtualMemoryMutex};
  const auto [base, reservation] = virtualMemory.reservationEntry(ptr);
  if (!reservation) return CUDA_ERROR_INVALID_VALUE;
  if (!reservation->mappings.empty()) return CUDA_ERROR_INVALID_VALUE;
  detachVirtualRegistrations(*reservation, ptr, ptr + size);
  return virtualStatus(virtualMemory.addressFree(ProcessOwner, ptr, size));
}

CUresult cuMemCreate(CUmemGenericAllocationHandle *handle, size_t size, const CUmemAllocationProp *prop, unsigned long long flags) {
  if (!handle || !prop || flags != 0) return CUDA_ERROR_INVALID_VALUE;
  if (const auto ready = executionReady(); ready != CUDA_SUCCESS) return ready;
  if (prop->type != CU_MEM_ALLOCATION_TYPE_PINNED) return CUDA_ERROR_INVALID_VALUE;
  if (prop->location.type != CU_MEM_LOCATION_TYPE_DEVICE) return CUDA_ERROR_INVALID_VALUE;
  if (!validDevice(prop->location.id)) return CUDA_ERROR_INVALID_DEVICE;
  if (prop->requestedHandleTypes != CU_MEM_HANDLE_TYPE_NONE && prop->requestedHandleTypes != CU_MEM_HANDLE_TYPE_POSIX_FILE_DESCRIPTOR)
    return CUDA_ERROR_INVALID_VALUE;
  if (prop->win32HandleMetaData != nullptr) return CUDA_ERROR_INVALID_VALUE;
  if (prop->allocFlags.compressionType != CU_MEM_ALLOCATION_COMP_NONE || prop->allocFlags.gpuDirectRDMACapable != 0
      || prop->allocFlags.usage != 0)
    return CUDA_ERROR_INVALID_VALUE;
  if (size == 0 || size % VirtualMemoryGranularity != 0) return CUDA_ERROR_INVALID_VALUE;
  if (prop->requestedHandleTypes == CU_MEM_HANDLE_TYPE_POSIX_FILE_DESCRIPTOR && !gemstone::platform::shareableSharedMemory())
    return CUDA_ERROR_NOT_SUPPORTED;
  const int device = prop->location.id;
  const auto physical = physicalDevice(device);
  if (!deviceLedger.tryCharge(physical, size, deviceSpec().totalGlobalMemoryBytes)) return CUDA_ERROR_OUT_OF_MEMORY;
  std::scoped_lock const lock{virtualMemoryMutex};
  uint64_t id = 0;
  const bool exportable = prop->requestedHandleTypes == CU_MEM_HANDLE_TYPE_POSIX_FILE_DESCRIPTOR;
  const auto status = exportable ? virtualMemory.adopt(gemstone::shared::create("gemstone-cuda-physical", gemstone::shared::Kind::Memory,
                                                                                static_cast<int32_t>(physical), size),
                                                       size, ProcessOwner, &id)
                                 : virtualMemory.create("gemstone-cuda-physical", size, ProcessOwner, &id);
  if (status != gemstone::vm::Status::Success) {
    deviceLedger.refund(physical, size);
    return CUDA_ERROR_OUT_OF_MEMORY;
  }
  virtualPhysicalRecords.emplace(
      id, VirtualPhysical{.properties = *prop, .device = device, .physical = static_cast<int>(physical), .charged = size});
  *handle = id;
  return CUDA_SUCCESS;
}

CUresult cuMemRelease(CUmemGenericAllocationHandle handle) {
  if (const auto ready = executionReady(); ready != CUDA_SUCCESS) return ready;
  std::scoped_lock const lock{virtualMemoryMutex};
  bool freed = false;
  if (virtualMemory.release(handle, &freed) != gemstone::vm::Status::Success) return CUDA_ERROR_INVALID_VALUE;
  if (freed) refundVirtualPhysical(handle);
  return CUDA_SUCCESS;
}

CUresult cuMemExportToShareableHandle(void *shareableHandle, CUmemGenericAllocationHandle handle, CUmemAllocationHandleType handleType,
                                      unsigned long long flags) {
  if (!shareableHandle || flags != 0 || handleType != CU_MEM_HANDLE_TYPE_POSIX_FILE_DESCRIPTOR) return CUDA_ERROR_INVALID_VALUE;
  if (!gemstone::platform::shareableSharedMemory()) return CUDA_ERROR_NOT_SUPPORTED;
  std::scoped_lock const lock{virtualMemoryMutex};
  const auto found = virtualPhysicalRecords.find(handle);
  const auto *record = virtualMemory.physical(handle);
  if (found == virtualPhysicalRecords.end() || !record || record->references == 0
      || found->second.properties.requestedHandleTypes != CU_MEM_HANDLE_TYPE_POSIX_FILE_DESCRIPTOR)
    return CUDA_ERROR_INVALID_VALUE;
  const auto descriptor = gemstone::platform::duplicateSharedMemory(record->descriptor);
  if (descriptor == gemstone::platform::InvalidSharedMemory) return CUDA_ERROR_OPERATING_SYSTEM;
  *static_cast<int *>(shareableHandle) = static_cast<int>(descriptor);
  return CUDA_SUCCESS;
}

CUresult cuMemImportFromShareableHandle(CUmemGenericAllocationHandle *handle, void *osHandle, CUmemAllocationHandleType handleType) {
  if (!handle) return CUDA_ERROR_INVALID_VALUE;
  if (handleType == CU_MEM_HANDLE_TYPE_WIN32 || handleType == CU_MEM_HANDLE_TYPE_WIN32_KMT) return CUDA_ERROR_NOT_SUPPORTED;
  if (handleType != CU_MEM_HANDLE_TYPE_POSIX_FILE_DESCRIPTOR || !osHandle) return CUDA_ERROR_INVALID_VALUE;
  if (!gemstone::platform::shareableSharedMemory()) return CUDA_ERROR_NOT_SUPPORTED;
  if (const auto ready = executionReady(); ready != CUDA_SUCCESS) return ready;
  const auto source = static_cast<gemstone::platform::SharedMemory>(reinterpret_cast<intptr_t>(osHandle));
  const auto header = gemstone::shared::inspect(source);
  if (!header) return CUDA_ERROR_UNKNOWN;
  if (header->kind != gemstone::shared::Kind::Memory) return CUDA_ERROR_NOT_SUPPORTED;
  const auto visible = visibleDevices();
  const auto ordinal = std::find(visible.begin(), visible.end(), static_cast<uint32_t>(header->device));
  if (ordinal == visible.end()) return CUDA_ERROR_INVALID_DEVICE;
  CUmemAllocationProp properties{};
  properties.type = CU_MEM_ALLOCATION_TYPE_PINNED;
  properties.location.type = CU_MEM_LOCATION_TYPE_DEVICE;
  properties.location.id = static_cast<int>(ordinal - visible.begin());
  std::scoped_lock const lock{virtualMemoryMutex};
  uint64_t id = 0;
  if (virtualMemory.adopt(gemstone::platform::duplicateSharedMemory(source), header->size, ProcessOwner, &id)
      != gemstone::vm::Status::Success)
    return CUDA_ERROR_OPERATING_SYSTEM;
  virtualPhysicalRecords.emplace(
      id, VirtualPhysical{.properties = properties, .device = properties.location.id, .physical = header->device, .charged = 0});
  *handle = id;
  return CUDA_SUCCESS;
}

extern "C++" {
namespace {
struct ExternalMemory {
  gemstone::platform::SharedMemory memory;
  size_t size;
  CUcontext context;
};
struct ExternalBuffer {
  uintptr_t mapping;
  size_t length;
  size_t size;
  uint64_t registration;
  CUcontext context;
};
struct ExternalSemaphore {
  std::shared_ptr<gemstone::shared::Counter> counter;
  CUcontext context;
};
std::mutex externalMutex;
std::map<CUexternalMemory, ExternalMemory> externalMemories;
std::map<CUdeviceptr, ExternalBuffer> externalBuffers;
std::map<CUexternalSemaphore, ExternalSemaphore> externalSemaphores;
uintptr_t nextExternalHandle = 0x10;
constexpr std::chrono::microseconds SemaphorePollInterval{100};

void discardExternalBuffer(CUdeviceptr pointer, const ExternalBuffer &buffer) {
  detachVirtualMapping(pointer, buffer.size, buffer.registration);
  gemstone::shared::unmap(buffer.mapping, buffer.length);
}

std::shared_ptr<gemstone::shared::Counter> externalCounter(CUexternalSemaphore semaphore) {
  std::scoped_lock const lock{externalMutex};
  const auto found = externalSemaphores.find(semaphore);
  return found == externalSemaphores.end() ? nullptr : found->second.counter;
}
} // namespace
} // extern "C++"

bool releaseExternalBuffer(CUdeviceptr pointer) {
  std::scoped_lock const lock{externalMutex};
  const auto found = externalBuffers.find(pointer);
  if (found == externalBuffers.end()) return false;
  discardExternalBuffer(pointer, found->second);
  externalBuffers.erase(found);
  return true;
}

bool ownsExternalBuffer(CUdeviceptr pointer) {
  std::scoped_lock const lock{externalMutex};
  return externalBuffers.contains(pointer);
}

void releaseExternalResources(CUcontext context) {
  std::scoped_lock const lock{externalMutex};
  std::erase_if(externalBuffers, [=](const auto &entry) {
    if (entry.second.context != context) return false;
    discardExternalBuffer(entry.first, entry.second);
    return true;
  });
  std::erase_if(externalMemories, [=](const auto &entry) {
    if (entry.second.context != context) return false;
    gemstone::platform::closeSharedMemory(entry.second.memory);
    return true;
  });
  std::erase_if(externalSemaphores, [=](const auto &entry) { return entry.second.context == context; });
}

CUresult cuImportExternalMemory(CUexternalMemory *memory, const CUDA_EXTERNAL_MEMORY_HANDLE_DESC *desc) {
  if (!memory || !desc) return CUDA_ERROR_INVALID_VALUE;
  if (desc->type != CU_EXTERNAL_MEMORY_HANDLE_TYPE_OPAQUE_FD)
    return desc->type > 0 && desc->type <= CU_EXTERNAL_MEMORY_HANDLE_TYPE_NVSCIBUF ? CUDA_ERROR_NOT_SUPPORTED : CUDA_ERROR_INVALID_VALUE;
  if (desc->size == 0 || (desc->flags & ~unsigned{CUDA_EXTERNAL_MEMORY_DEDICATED})) return CUDA_ERROR_INVALID_VALUE;
  if (!gemstone::platform::shareableSharedMemory()) return CUDA_ERROR_NOT_SUPPORTED;
  if (const auto status = liveContext(CUDA_ERROR_INVALID_CONTEXT); status != CUDA_SUCCESS) return status;
  const auto source = static_cast<gemstone::platform::SharedMemory>(desc->handle.fd);
  const auto header = gemstone::shared::inspect(source);
  if (!header || header->kind != gemstone::shared::Kind::Memory) return CUDA_ERROR_UNKNOWN;
  const auto visible = visibleDevices();
  if (std::find(visible.begin(), visible.end(), static_cast<uint32_t>(header->device)) == visible.end()) return CUDA_ERROR_INVALID_DEVICE;
  const auto held = gemstone::platform::duplicateSharedMemory(source);
  if (held == gemstone::platform::InvalidSharedMemory) return CUDA_ERROR_OPERATING_SYSTEM;
  gemstone::platform::closeSharedMemory(source);
  std::scoped_lock const lock{externalMutex};
  *memory = reinterpret_cast<CUexternalMemory>(nextExternalHandle);
  nextExternalHandle += 0x10;
  externalMemories.emplace(*memory, ExternalMemory{.memory = held,
                                                   .size = static_cast<size_t>(std::min<uint64_t>(desc->size, header->size)),
                                                   .context = activeContext()});
  return CUDA_SUCCESS;
}

CUresult cuExternalMemoryGetMappedBuffer(CUdeviceptr *pointer, CUexternalMemory memory, const CUDA_EXTERNAL_MEMORY_BUFFER_DESC *desc) {
  if (!pointer || !desc || desc->flags != 0 || desc->size == 0) return CUDA_ERROR_INVALID_VALUE;
  if (executionReady() != CUDA_SUCCESS) return CUDA_ERROR_NOT_INITIALIZED;
  std::scoped_lock const lock{externalMutex};
  const auto found = externalMemories.find(memory);
  if (found == externalMemories.end()) return CUDA_ERROR_INVALID_HANDLE;
  if (desc->offset > found->second.size || desc->size > found->second.size - desc->offset) return CUDA_ERROR_INVALID_VALUE;
  const size_t within = desc->offset % gemstone::platform::pageSize();
  const size_t length = within + desc->size;
  const auto mapping = gemstone::shared::map(found->second.memory, desc->offset - within, length);
  if (mapping == 0) return CUDA_ERROR_OUT_OF_MEMORY;
  uint64_t registration = 0;
  if (const auto status = attachVirtualMapping(mapping + within, desc->size, &registration); status != CUDA_SUCCESS) {
    gemstone::shared::unmap(mapping, length);
    return status;
  }
  *pointer = mapping + within;
  externalBuffers.emplace(
      *pointer,
      ExternalBuffer{
          .mapping = mapping, .length = length, .size = desc->size, .registration = registration, .context = found->second.context});
  return CUDA_SUCCESS;
}

CUresult cuExternalMemoryGetMappedMipmappedArray(CUmipmappedArray *mipmap, CUexternalMemory memory,
                                                 const CUDA_EXTERNAL_MEMORY_MIPMAPPED_ARRAY_DESC *desc) {
  if (!mipmap || !desc) return CUDA_ERROR_INVALID_VALUE;
  std::scoped_lock const lock{externalMutex};
  return externalMemories.contains(memory) ? CUDA_ERROR_NOT_SUPPORTED : CUDA_ERROR_INVALID_HANDLE;
}

CUresult cuDestroyExternalMemory(CUexternalMemory memory) {
  std::scoped_lock const lock{externalMutex};
  const auto found = externalMemories.find(memory);
  if (found == externalMemories.end()) return CUDA_ERROR_INVALID_HANDLE;
  gemstone::platform::closeSharedMemory(found->second.memory);
  externalMemories.erase(found);
  return CUDA_SUCCESS;
}

CUresult cuImportExternalSemaphore(CUexternalSemaphore *semaphore, const CUDA_EXTERNAL_SEMAPHORE_HANDLE_DESC *desc) {
  if (!semaphore || !desc) return CUDA_ERROR_INVALID_VALUE;
  const bool timeline = desc->type == CU_EXTERNAL_SEMAPHORE_HANDLE_TYPE_TIMELINE_SEMAPHORE_FD;
  if (!timeline && desc->type != CU_EXTERNAL_SEMAPHORE_HANDLE_TYPE_OPAQUE_FD)
    return desc->type > 0 && desc->type <= CU_EXTERNAL_SEMAPHORE_HANDLE_TYPE_TIMELINE_SEMAPHORE_WIN32 ? CUDA_ERROR_NOT_SUPPORTED
                                                                                                      : CUDA_ERROR_INVALID_VALUE;
  if (desc->flags != 0) return CUDA_ERROR_INVALID_VALUE;
  if (!gemstone::platform::shareableSharedMemory()) return CUDA_ERROR_NOT_SUPPORTED;
  if (const auto status = liveContext(CUDA_ERROR_INVALID_CONTEXT); status != CUDA_SUCCESS) return status;
  const auto source = static_cast<gemstone::platform::SharedMemory>(desc->handle.fd);
  auto counter = gemstone::shared::Counter::open(gemstone::platform::duplicateSharedMemory(source));
  if (!counter || (timeline && !counter->timeline())) return CUDA_ERROR_UNKNOWN;
  gemstone::platform::closeSharedMemory(source);
  std::scoped_lock const lock{externalMutex};
  *semaphore = reinterpret_cast<CUexternalSemaphore>(nextExternalHandle);
  nextExternalHandle += 0x10;
  externalSemaphores.emplace(*semaphore, ExternalSemaphore{.counter = std::move(counter), .context = activeContext()});
  return CUDA_SUCCESS;
}

CUresult cuSignalExternalSemaphoresAsync(const CUexternalSemaphore *semaphores, const CUDA_EXTERNAL_SEMAPHORE_SIGNAL_PARAMS *params,
                                         unsigned count, CUstream stream) {
  if (!semaphores || !params || count == 0) return CUDA_ERROR_INVALID_VALUE;
  std::vector<std::pair<std::shared_ptr<gemstone::shared::Counter>, uint64_t>> points;
  for (unsigned i = 0; i < count; ++i) {
    if (params[i].flags & ~unsigned{CUDA_EXTERNAL_SEMAPHORE_SIGNAL_SKIP_NVSCIBUF_MEMSYNC}) return CUDA_ERROR_INVALID_VALUE;
    auto counter = externalCounter(semaphores[i]);
    if (!counter) return CUDA_ERROR_INVALID_HANDLE;
    points.emplace_back(std::move(counter), params[i].params.fence.value);
  }
  return enqueueCommand(stream, Kind::Work, [points = std::move(points)] {
    for (const auto &[counter, value] : points)
      counter->signal(value);
    return CUDA_SUCCESS;
  });
}

CUresult cuWaitExternalSemaphoresAsync(const CUexternalSemaphore *semaphores, const CUDA_EXTERNAL_SEMAPHORE_WAIT_PARAMS *params,
                                       unsigned count, CUstream stream) {
  if (!semaphores || !params || count == 0) return CUDA_ERROR_INVALID_VALUE;
  std::vector<std::pair<std::shared_ptr<gemstone::shared::Counter>, uint64_t>> points;
  for (unsigned i = 0; i < count; ++i) {
    if (params[i].flags & ~unsigned{CUDA_EXTERNAL_SEMAPHORE_WAIT_SKIP_NVSCIBUF_MEMSYNC}) return CUDA_ERROR_INVALID_VALUE;
    auto counter = externalCounter(semaphores[i]);
    if (!counter) return CUDA_ERROR_INVALID_HANDLE;
    points.emplace_back(std::move(counter), params[i].params.fence.value);
  }
  return enqueueCommand(stream, Kind::Work, [points = std::move(points)] {
    return commands().blocking([&] {
      for (const auto &[counter, value] : points)
        while (!counter->consume(value)) {
          if (executionShuttingDown.load()) return CUDA_ERROR_DEINITIALIZED;
          std::this_thread::sleep_for(SemaphorePollInterval);
        }
      return CUDA_SUCCESS;
    });
  });
}

CUresult cuDestroyExternalSemaphore(CUexternalSemaphore semaphore) {
  std::scoped_lock const lock{externalMutex};
  return externalSemaphores.erase(semaphore) != 0 ? CUDA_SUCCESS : CUDA_ERROR_INVALID_HANDLE;
}

CUresult cuMemMap(CUdeviceptr ptr, size_t size, size_t offset, CUmemGenericAllocationHandle handle, unsigned long long flags) {
  if (flags != 0) return CUDA_ERROR_INVALID_VALUE;
  return mapVirtual(ptr, size, offset, handle);
}

CUresult cuMemUnmap(CUdeviceptr ptr, size_t size) { return unmapVirtual(ptr, size); }

CUresult cuMemSetAccess(CUdeviceptr ptr, size_t size, const CUmemAccessDesc *desc, size_t count) {
  if (!desc || count == 0) return CUDA_ERROR_INVALID_VALUE;
  if (executionReady() != CUDA_SUCCESS) return CUDA_ERROR_NOT_INITIALIZED;
  for (size_t index = 0; index < count; ++index) {
    if (desc[index].location.type != CU_MEM_LOCATION_TYPE_DEVICE || !validDevice(desc[index].location.id)) return CUDA_ERROR_INVALID_VALUE;
    if (desc[index].flags != CU_MEM_ACCESS_FLAGS_PROT_NONE && desc[index].flags != CU_MEM_ACCESS_FLAGS_PROT_READ
        && desc[index].flags != CU_MEM_ACCESS_FLAGS_PROT_READWRITE)
      return CUDA_ERROR_INVALID_VALUE;
  }
  if (const auto pending = waitCommands(); pending != CUDA_SUCCESS) return pending;
  std::scoped_lock const lock{virtualMemoryMutex};
  for (size_t index = 0; index < count; ++index)
    if (virtualMemory.setAccess(ProcessOwner, ptr, size, desc[index].flags, VirtualMemoryGranularity) != gemstone::vm::Status::Success)
      return CUDA_ERROR_INVALID_VALUE;
  return refreshVirtualRegistrations(*virtualMemory.reservationAt(ptr), ptr, ptr + size);
}

CUresult cuMemGetAccess(unsigned long long *flags, const CUmemLocation *location, CUdeviceptr ptr) {
  if (!flags || !location) return CUDA_ERROR_INVALID_VALUE;
  if (location->type != CU_MEM_LOCATION_TYPE_DEVICE || !validDevice(location->id)) return CUDA_ERROR_INVALID_VALUE;
  std::scoped_lock const lock{virtualMemoryMutex};
  uint32_t access = 0;
  if (virtualMemory.getAccess(ProcessOwner, ptr, &access, nullptr) != gemstone::vm::Status::Success) return CUDA_ERROR_INVALID_VALUE;
  *flags = access;
  return CUDA_SUCCESS;
}

CUresult cuMemGetAllocationPropertiesFromHandle(CUmemAllocationProp *prop, CUmemGenericAllocationHandle handle) {
  if (!prop) return CUDA_ERROR_INVALID_VALUE;
  std::scoped_lock const lock{virtualMemoryMutex};
  const auto found = virtualPhysicalRecords.find(handle);
  if (found == virtualPhysicalRecords.end()) return CUDA_ERROR_INVALID_VALUE;
  *prop = found->second.properties;
  return CUDA_SUCCESS;
}

CUresult cuMemRetainAllocationHandle(CUmemGenericAllocationHandle *handle, void *addr) {
  if (!handle || !addr) return CUDA_ERROR_INVALID_VALUE;
  std::scoped_lock const lock{virtualMemoryMutex};
  const auto *mapping = virtualMemory.mappingAt(reinterpret_cast<uintptr_t>(addr));
  if (!mapping) return CUDA_ERROR_INVALID_VALUE;
  if (virtualMemory.retain(mapping->physical) != gemstone::vm::Status::Success) return CUDA_ERROR_INVALID_VALUE;
  *handle = mapping->physical;
  return CUDA_SUCCESS;
}

CUresult cuMemGetAllocationGranularity(size_t *granularity, const CUmemAllocationProp *prop, CUmemAllocationGranularity_flags option) {
  if (!granularity || !prop) return CUDA_ERROR_INVALID_VALUE;
  if (option != CU_MEM_ALLOC_GRANULARITY_MINIMUM && option != CU_MEM_ALLOC_GRANULARITY_RECOMMENDED) return CUDA_ERROR_INVALID_VALUE;
  if (prop->type != CU_MEM_ALLOCATION_TYPE_PINNED || prop->location.type != CU_MEM_LOCATION_TYPE_DEVICE || !validDevice(prop->location.id))
    return CUDA_ERROR_INVALID_VALUE;
  *granularity = size_t{2} << 20;
  return CUDA_SUCCESS;
}

CUresult cuMemGetInfo_v2(size_t *freeBytes, size_t *totalBytes) {
  if (const auto status = liveContext(CUDA_SUCCESS); status != CUDA_SUCCESS) return status;
  if (!freeBytes || !totalBytes) return CUDA_ERROR_INVALID_VALUE;
  *totalBytes = deviceSpec().totalGlobalMemoryBytes;
  *freeBytes = *totalBytes - std::min<uint64_t>(deviceLedger.used(physicalDevice(activeDevice())), *totalBytes);
  return CUDA_SUCCESS;
}

CUresult cuMemGetInfo(unsigned int *freeBytes, unsigned int *totalBytes) {
  if (!freeBytes || !totalBytes) return CUDA_ERROR_INVALID_VALUE;
  size_t free = 0;
  size_t total = 0;
  if (const auto status = cuMemGetInfo_v2(&free, &total); status != CUDA_SUCCESS) return status;
  constexpr size_t limit = std::numeric_limits<unsigned int>::max();
  *freeBytes = static_cast<unsigned int>(std::min(free, limit));
  *totalBytes = static_cast<unsigned int>(std::min(total, limit));
  return CUDA_SUCCESS;
}

CUresult cuMemGetAddressRange_v2(CUdeviceptr *base, size_t *size, CUdeviceptr pointer) {
  VirtualPointer virtualRange{};
  if (virtualPointer(pointer, &virtualRange)) {
    const auto mapped = virtualRange.mappingSize != 0;
    if (base) *base = mapped ? virtualRange.mappingBase : virtualRange.reservationBase;
    if (size) *size = mapped ? virtualRange.mappingSize : virtualRange.reservationSize;
    return mapped ? CUDA_SUCCESS : CUDA_ERROR_NOT_FOUND;
  }
  if (const auto global = moduleGlobalRange(pointer)) {
    if (base) *base = global->first;
    if (size) *size = global->second;
    return CUDA_SUCCESS;
  }
  const auto allocation = pointerMetadata(pointer);
  if (!allocation) return CUDA_ERROR_INVALID_VALUE;
  if (base) *base = allocation->base;
  if (size) *size = allocation->size;
  return CUDA_SUCCESS;
}

CUresult openImportedAllocation(CUdeviceptr *pointer, std::vector<uint8_t> handle) {
  const auto imported = client->call(ImportAllocation{std::move(handle)});
  if (!imported) return CUDA_ERROR_INVALID_VALUE;
  const auto id = static_cast<uint64_t>(imported.value().allocation.value);
  const auto bytes = static_cast<uint64_t>(imported.value().size.value);
  const auto abandon = [&] { (void)client->call(CloseImportedAllocation{imported.value().allocation}); };
  CUdeviceptr address = 0;
  {
    const std::scoped_lock lock(stateMutex);
    if (nextDeviceAddress == 0) nextDeviceAddress = keplerDevice() ? 0x0000008000000000 : 0x0000400000000000;
    const uint64_t span = (bytes + 255) & ~uint64_t{255};
    if (nextDeviceAddress > static_cast<uint64_t>(std::numeric_limits<int64_t>::max()) - span) return abandon(), CUDA_ERROR_UNKNOWN;
    address = nextDeviceAddress;
    nextDeviceAddress += span;
  }
  if (!client->call(RegisterAllocationAddress{
          .allocation = imported.value().allocation, .nativeBase = {static_cast<int64_t>(address)}, .hostBacked = false, .devices = -1}))
    return abandon(), CUDA_ERROR_UNKNOWN;
  if (const auto status = trackPointer(address, bytes, id, nullptr, AllocationKind::Imported); status != CUDA_SUCCESS)
    return abandon(), status;
  *pointer = address;
  return CUDA_SUCCESS;
}

CUresult cuIpcGetMemHandle(CUipcMemHandle *handle, CUdeviceptr pointer) {
  if (!handle) return CUDA_ERROR_INVALID_VALUE;
  const auto allocation = pointerMetadata(pointer);
  if (!allocation || allocation->base != pointer || allocation->host() || allocation->managed() || allocation->imported())
    return CUDA_ERROR_INVALID_VALUE;
  if (executionReady() != CUDA_SUCCESS) return CUDA_ERROR_NOT_INITIALIZED;
  const auto exported = client->call(ExportAllocation{AllocationId{static_cast<int64_t>(allocation->id)}});
  if (!exported || exported.value().size() != sizeof(handle->reserved)) return CUDA_ERROR_INVALID_VALUE;
  std::memcpy(handle->reserved, exported.value().data(), sizeof(handle->reserved));
  return CUDA_SUCCESS;
}

CUresult cuIpcOpenMemHandle_v2(CUdeviceptr *pointer, CUipcMemHandle handle, unsigned flags) {
  if (!pointer || flags != CU_IPC_MEM_LAZY_ENABLE_PEER_ACCESS) return CUDA_ERROR_INVALID_VALUE;
  if (const auto status = liveContext(CUDA_ERROR_INVALID_VALUE); status != CUDA_SUCCESS) return status;
  if (executionReady() != CUDA_SUCCESS) return CUDA_ERROR_NOT_INITIALIZED;
  return openImportedAllocation(pointer, {handle.reserved, handle.reserved + sizeof(handle.reserved)});
}

CUresult cuIpcCloseMemHandle(CUdeviceptr pointer) {
  const auto allocation = pointerMetadata(pointer);
  if (!allocation || allocation->base != pointer || !allocation->imported() || importedFromPool(pointer)) return CUDA_ERROR_INVALID_VALUE;
  if (const auto pending = waitCommands(); pending != CUDA_SUCCESS) return pending;
  if (!client->call(CloseImportedAllocation{AllocationId{static_cast<int64_t>(allocation->id)}})) return CUDA_ERROR_UNKNOWN;
  untrackDevice(pointer);
  return CUDA_SUCCESS;
}

CUresult cuMemAllocPitch_v2(CUdeviceptr *pointer, size_t *pitch, size_t width, size_t height, unsigned) {
  constexpr size_t alignment = device_limits::TextureAlignment;
  if (!pointer || !pitch || width == 0 || height == 0 || width > SIZE_MAX - (alignment - 1)) return CUDA_ERROR_INVALID_VALUE;
  const size_t aligned = (width + alignment - 1) / alignment * alignment;
  if (height > SIZE_MAX / aligned) return CUDA_ERROR_INVALID_VALUE;
  *pitch = aligned;
  return cuMemAlloc_v2(pointer, aligned * height);
}

CUresult cuMemAllocAsync(CUdeviceptr *pointer, size_t size, CUstream stream) {
  if (captures.capturing(stream)) {
    const auto allocation = std::make_shared<GraphMemoryAllocation>();
    allocation->bytesize = std::max<size_t>(size, 1);
    allocation->device = streamDevice(stream);
    allocation->captured = true;
    if (const auto status = graphMemoryAllocate(allocation->bytesize, &allocation->address, &allocation->span); status != CUDA_SUCCESS)
      return status;
    const auto parameters = std::make_shared<MemAllocNodeParameters>();
    parameters->pointer = allocation->address;
    parameters->bytesize = size;
    parameters->allocation = allocation;
    {
      std::scoped_lock const lock{graphMemoryMutex};
      graphMemoryAllocations[allocation->address] = allocation;
    }
    gemstone::graph::Work work = [allocation] { return graphMemoryAllocateStep(allocation); };
    captures.record(stream, Kind::MemAlloc, work, parameters);
    *pointer = allocation->address;
    return CUDA_SUCCESS;
  }
  uintptr_t pool = 0;
  {
    std::scoped_lock const lock{poolMutex};
    pool = currentMemoryPools[streamDevice(stream)];
  }
  return allocateFromPool(pointer, size, pool, stream);
}

CUresult cuMemAllocFromPoolAsync(CUdeviceptr *pointer, size_t size, CUmemoryPool pool, CUstream stream) {
  return allocateFromPool(pointer, size, reinterpret_cast<uintptr_t>(pool), stream);
}

CUresult cuMemFreeAsync(CUdeviceptr pointer, CUstream stream) {
  if (pointer == 0) return CUDA_SUCCESS;
  if (poolAlreadyFreed(pointer)) return CUDA_ERROR_INVALID_VALUE;
  std::shared_ptr<GraphMemoryAllocation> allocation;
  if (const auto capture = captures.info(stream))
    for (const auto &node : capture->graph->nodes) {
      const auto *parameters = std::any_cast<std::shared_ptr<MemAllocNodeParameters>>(&node->parameters);
      if (parameters && *parameters && (*parameters)->pointer == pointer) {
        allocation = (*parameters)->allocation;
        break;
      }
    }
  if (allocation) {
    {
      std::scoped_lock const lock{graphMemoryMutex};
      if (allocation->hasFreeNode || allocation->freedByMemFree) return CUDA_ERROR_INVALID_VALUE;
      allocation->hasFreeNode = true;
    }
    const auto parameters = std::make_shared<MemFreeNodeParameters>();
    parameters->pointer = pointer;
    parameters->allocation = allocation;
    gemstone::graph::Work work = [allocation] { return graphMemoryFreeStep(allocation); };
    captures.record(stream, Kind::MemFree, work, parameters);
    return CUDA_SUCCESS;
  }
  const auto freed = captures.capturing(stream) ? std::nullopt : freeToPool(pointer, poolStreamKey(stream));
  const auto status = enqueueCommand(stream, Kind::Work, [=] {
    if (freed) {
      finishPoolFree(*freed);
      return CUDA_SUCCESS;
    }
    if (releaseToPool(pointer)) return CUDA_SUCCESS;
    if (const auto imported = releaseImportedBlock(pointer)) return *imported;
    if (releaseExternalBuffer(pointer)) return CUDA_SUCCESS;
    if (const auto mirrored = freeMirror(pointer)) return *mirrored;
    if (const auto graph = graphMemoryFree(pointer)) return *graph;
    return releaseDeviceMemory(pointer);
  });
  if (freed && status != CUDA_SUCCESS) finishPoolFree(*freed);
  return status;
}

CUresult cuMemPoolCreate(CUmemoryPool *pool, const CUmemPoolProps *properties) {
  if (!pool) return CUDA_ERROR_INVALID_VALUE;
  if (properties && properties->allocType != CU_MEM_ALLOCATION_TYPE_PINNED && properties->allocType != CU_MEM_ALLOCATION_TYPE_MANAGED)
    return CUDA_ERROR_INVALID_VALUE;
  const auto handleTypes = properties ? properties->handleTypes : CU_MEM_HANDLE_TYPE_NONE;
  if (handleTypes != CU_MEM_HANDLE_TYPE_NONE) {
    if (handleTypes != CU_MEM_HANDLE_TYPE_POSIX_FILE_DESCRIPTOR || properties->allocType != CU_MEM_ALLOCATION_TYPE_PINNED
        || properties->location.type != CU_MEM_LOCATION_TYPE_DEVICE || !validDevice(properties->location.id))
      return CUDA_ERROR_INVALID_VALUE;
    if (!gemstone::platform::shareableSharedMemory()) return CUDA_ERROR_NOT_SUPPORTED;
  }
  std::scoped_lock const lock{poolMutex};
  const auto handle = nextMemoryPool;
  nextMemoryPool += 0x10;
  MemoryPool created;
  created.handleTypes = handleTypes;
  if (properties) {
    created.allocType = properties->allocType;
    created.locationType = properties->location.type;
    created.locationId = properties->location.id;
    if (properties->location.type == CU_MEM_LOCATION_TYPE_DEVICE) created.device = properties->location.id;
  }
  memoryPools.emplace(handle, std::move(created));
  *pool = reinterpret_cast<CUmemoryPool>(handle);
  return CUDA_SUCCESS;
}

CUresult cuMemPoolExportToShareableHandle(void *shareableHandle, CUmemoryPool pool, CUmemAllocationHandleType handleType,
                                          unsigned long long flags) {
  if (!shareableHandle || flags != 0 || handleType != CU_MEM_HANDLE_TYPE_POSIX_FILE_DESCRIPTOR) return CUDA_ERROR_INVALID_VALUE;
  if (!gemstone::platform::shareableSharedMemory()) return CUDA_ERROR_NOT_SUPPORTED;
  std::scoped_lock const lock{poolMutex};
  const auto found = livePool(reinterpret_cast<uintptr_t>(pool));
  if (found == memoryPools.end() || found->second.handleTypes != handleType || found->second.imports != 0) return CUDA_ERROR_INVALID_VALUE;
  auto &identity = found->second.identity;
  if (identity == 0) {
    std::random_device random;
    identity = (static_cast<uint64_t>(random()) << 32) | random() | 1;
  }
  const auto descriptor = gemstone::shared::create("gemstone-cuda-pool", gemstone::shared::Kind::MemoryPool,
                                                   static_cast<int32_t>(physicalDevice(found->second.device)), 0, identity);
  if (descriptor == gemstone::platform::InvalidSharedMemory) return CUDA_ERROR_OPERATING_SYSTEM;
  *static_cast<int *>(shareableHandle) = static_cast<int>(descriptor);
  return CUDA_SUCCESS;
}

CUresult cuMemPoolImportFromShareableHandle(CUmemoryPool *pool, void *handle, CUmemAllocationHandleType handleType,
                                            unsigned long long flags) {
  if (!pool || flags != 0) return CUDA_ERROR_INVALID_VALUE;
  if (handleType == CU_MEM_HANDLE_TYPE_WIN32 || handleType == CU_MEM_HANDLE_TYPE_WIN32_KMT) return CUDA_ERROR_NOT_SUPPORTED;
  if (handleType != CU_MEM_HANDLE_TYPE_POSIX_FILE_DESCRIPTOR || !handle) return CUDA_ERROR_INVALID_VALUE;
  if (!gemstone::platform::shareableSharedMemory()) return CUDA_ERROR_NOT_SUPPORTED;
  const auto source = static_cast<gemstone::platform::SharedMemory>(reinterpret_cast<intptr_t>(handle));
  const auto header = gemstone::shared::inspect(source);
  if (!header) return CUDA_ERROR_UNKNOWN;
  if (header->kind != gemstone::shared::Kind::MemoryPool) return CUDA_ERROR_NOT_SUPPORTED;
  const auto visible = visibleDevices();
  const auto ordinal = std::find(visible.begin(), visible.end(), static_cast<uint32_t>(header->device));
  if (ordinal == visible.end()) return CUDA_ERROR_INVALID_DEVICE;
  std::scoped_lock const lock{poolMutex};
  for (auto &[existing, memoryPool] : memoryPools)
    if (memoryPool.imports != 0 && memoryPool.identity == header->identity) {
      ++memoryPool.imports;
      *pool = reinterpret_cast<CUmemoryPool>(existing);
      return CUDA_SUCCESS;
    }
  const auto created = nextMemoryPool;
  nextMemoryPool += 0x10;
  MemoryPool imported;
  imported.device = imported.locationId = static_cast<int>(ordinal - visible.begin());
  imported.handleTypes = handleType;
  imported.identity = header->identity;
  imported.imports = 1;
  memoryPools.emplace(created, std::move(imported));
  *pool = reinterpret_cast<CUmemoryPool>(created);
  return CUDA_SUCCESS;
}

CUresult cuMemPoolExportPointer(CUmemPoolPtrExportData *data, CUdeviceptr pointer) {
  if (!data) return CUDA_ERROR_INVALID_VALUE;
  if (executionReady() != CUDA_SUCCESS) return CUDA_ERROR_NOT_INITIALIZED;
  std::scoped_lock const lock{poolMutex};
  const auto allocation = poolAllocations.find(pointer);
  if (allocation == poolAllocations.end()) return CUDA_ERROR_INVALID_VALUE;
  const auto identity = memoryPools.at(allocation->second.pool).identity;
  const auto metadata = pointerMetadata(pointer);
  if (identity == 0 || !metadata) return CUDA_ERROR_INVALID_VALUE;
  const auto exported = client->call(ExportAllocation{AllocationId{static_cast<int64_t>(metadata->id)}});
  if (!exported || exported.value().size() != sizeof(data->reserved)) return CUDA_ERROR_INVALID_VALUE;
  std::memcpy(data->reserved, exported.value().data(), sizeof(data->reserved));
  std::memcpy(data->reserved + PoolExportKeyBytes, &identity, sizeof(identity));
  return CUDA_SUCCESS;
}

CUresult cuMemPoolImportPointer(CUdeviceptr *pointer, CUmemoryPool pool, CUmemPoolPtrExportData *data) {
  if (!pointer || !data) return CUDA_ERROR_INVALID_VALUE;
  if (const auto status = liveContext(CUDA_ERROR_INVALID_VALUE); status != CUDA_SUCCESS) return status;
  if (executionReady() != CUDA_SUCCESS) return CUDA_ERROR_NOT_INITIALIZED;
  const auto handle = reinterpret_cast<uintptr_t>(pool);
  std::scoped_lock const lock{poolMutex};
  const auto found = livePool(handle);
  if (found == memoryPools.end() || found->second.imports == 0) return CUDA_ERROR_INVALID_VALUE;
  uint64_t identity = 0;
  std::memcpy(&identity, data->reserved + PoolExportKeyBytes, sizeof(identity));
  if (identity != found->second.identity) return CUDA_ERROR_INVALID_VALUE;
  PoolExportKey key;
  std::memcpy(key.data(), data->reserved, key.size());
  pruneImportedBlocks();
  for (auto &[address, block] : importedBlocks)
    if (block.pool == handle && block.key == key) {
      ++block.references;
      *pointer = address;
      return CUDA_SUCCESS;
    }
  std::vector<uint8_t> exported(data->reserved, data->reserved + sizeof(data->reserved));
  std::fill_n(exported.begin() + PoolExportKeyBytes, sizeof(identity), uint8_t{0});
  CUdeviceptr address = 0;
  if (const auto status = openImportedAllocation(&address, std::move(exported)); status != CUDA_SUCCESS) return status;
  detachFromContext(address);
  importedBlocks.emplace(address, ImportedBlock{.pool = handle, .key = key, .references = 1});
  *pointer = address;
  return CUDA_SUCCESS;
}

CUresult cuMemPoolDestroy(CUmemoryPool pool) {
  const auto handle = reinterpret_cast<uintptr_t>(pool);
  std::scoped_lock const lock{poolMutex};
  if (handle == DefaultMemoryPool) return CUDA_ERROR_INVALID_VALUE;
  const auto found = livePool(handle);
  if (found == memoryPools.end()) return CUDA_ERROR_INVALID_HANDLE;
  if (auto &imports = found->second.imports; imports != 0) {
    pruneImportedBlocks();
    const auto live = [handle](const auto &entry) { return entry.second.pool == handle; };
    if (imports == 1 && std::any_of(importedBlocks.begin(), importedBlocks.end(), live)) return CUDA_ERROR_INVALID_VALUE;
    if (--imports == 0) memoryPools.erase(found);
    return CUDA_SUCCESS;
  }
  found->second.destroyed = true;
  reclaimPool(found);
  for (auto &current : currentMemoryPools)
    if (current == handle) current = DefaultMemoryPool;
  return CUDA_SUCCESS;
}

CUresult cuMemPoolGetAttribute(CUmemoryPool pool, CUmemPool_attribute attribute, void *value) {
  if (!value) return CUDA_ERROR_INVALID_VALUE;
  std::scoped_lock const lock{poolMutex};
  const auto found = livePool(reinterpret_cast<uintptr_t>(pool));
  if (found == memoryPools.end()) return CUDA_ERROR_INVALID_HANDLE;
  if (found->second.imports != 0) return CUDA_ERROR_INVALID_VALUE;
  const auto &memoryPool = found->second;
  switch (attribute) {
    case CU_MEMPOOL_ATTR_RELEASE_THRESHOLD: *static_cast<cuuint64_t *>(value) = memoryPool.releaseThreshold; return CUDA_SUCCESS;
    case CU_MEMPOOL_ATTR_RESERVED_MEM_CURRENT: *static_cast<cuuint64_t *>(value) = memoryPool.reservedCurrent; return CUDA_SUCCESS;
    case CU_MEMPOOL_ATTR_RESERVED_MEM_HIGH: *static_cast<cuuint64_t *>(value) = memoryPool.reservedHigh; return CUDA_SUCCESS;
    case CU_MEMPOOL_ATTR_USED_MEM_CURRENT: *static_cast<cuuint64_t *>(value) = memoryPool.usedCurrent; return CUDA_SUCCESS;
    case CU_MEMPOOL_ATTR_USED_MEM_HIGH: *static_cast<cuuint64_t *>(value) = memoryPool.usedHigh; return CUDA_SUCCESS;
    case CU_MEMPOOL_ATTR_REUSE_FOLLOW_EVENT_DEPENDENCIES:
    case CU_MEMPOOL_ATTR_REUSE_ALLOW_OPPORTUNISTIC:
    case CU_MEMPOOL_ATTR_REUSE_ALLOW_INTERNAL_DEPENDENCIES: *static_cast<int *>(value) = 1; return CUDA_SUCCESS;
    case CU_MEMPOOL_ATTR_ALLOCATION_TYPE: *static_cast<int *>(value) = static_cast<int>(memoryPool.allocType); return CUDA_SUCCESS;
    case CU_MEMPOOL_ATTR_EXPORT_HANDLE_TYPES: *static_cast<int *>(value) = memoryPool.handleTypes; return CUDA_SUCCESS;
    case CU_MEMPOOL_ATTR_LOCATION_ID:
      *static_cast<int *>(value) = memoryPool.locationType == CU_MEM_LOCATION_TYPE_DEVICE && memoryPool.device < 0
                                       ? std::max(activeDevice(), 0)
                                       : memoryPool.locationId;
      return CUDA_SUCCESS;
    case CU_MEMPOOL_ATTR_LOCATION_TYPE: *static_cast<int *>(value) = static_cast<int>(memoryPool.locationType); return CUDA_SUCCESS;
    case CU_MEMPOOL_ATTR_MAX_POOL_SIZE: *static_cast<cuuint64_t *>(value) = 0; return CUDA_SUCCESS;
    case CU_MEMPOOL_ATTR_HW_DECOMPRESS_ENABLED: *static_cast<int *>(value) = 0; return CUDA_SUCCESS;
    default: return CUDA_ERROR_INVALID_VALUE;
  }
}

CUresult cuMemPoolSetAttribute(CUmemoryPool pool, CUmemPool_attribute attribute, void *value) {
  if (!value) return CUDA_ERROR_INVALID_VALUE;
  std::scoped_lock const lock{poolMutex};
  const auto found = livePool(reinterpret_cast<uintptr_t>(pool));
  if (found == memoryPools.end()) return CUDA_ERROR_INVALID_HANDLE;
  if (found->second.imports != 0) return CUDA_ERROR_INVALID_VALUE;
  switch (attribute) {
    case CU_MEMPOOL_ATTR_RELEASE_THRESHOLD: found->second.releaseThreshold = *static_cast<const cuuint64_t *>(value); return CUDA_SUCCESS;
    case CU_MEMPOOL_ATTR_REUSE_FOLLOW_EVENT_DEPENDENCIES:
    case CU_MEMPOOL_ATTR_REUSE_ALLOW_OPPORTUNISTIC:
    case CU_MEMPOOL_ATTR_REUSE_ALLOW_INTERNAL_DEPENDENCIES:
    case CU_MEMPOOL_ATTR_MAX_POOL_SIZE: return CUDA_SUCCESS;
    case CU_MEMPOOL_ATTR_RESERVED_MEM_HIGH:
      if (*static_cast<const cuuint64_t *>(value) != 0) return CUDA_ERROR_INVALID_VALUE;
      found->second.reservedHigh = 0;
      return CUDA_SUCCESS;
    case CU_MEMPOOL_ATTR_USED_MEM_HIGH:
      if (*static_cast<const cuuint64_t *>(value) != 0) return CUDA_ERROR_INVALID_VALUE;
      found->second.usedHigh = 0;
      return CUDA_SUCCESS;
    default: return CUDA_ERROR_INVALID_VALUE;
  }
}

CUresult cuMemPoolTrimTo(CUmemoryPool pool, size_t keep) {
  if (const auto pending = waitCommands(); pending != CUDA_SUCCESS) return pending;
  std::scoped_lock const lock{poolMutex};
  const auto found = livePool(reinterpret_cast<uintptr_t>(pool));
  if (found == memoryPools.end()) return CUDA_ERROR_INVALID_HANDLE;
  if (found->second.imports != 0) return CUDA_ERROR_INVALID_VALUE;
  trimPool(found->second, keep);
  return CUDA_SUCCESS;
}

CUresult cuMemPoolGetAccess(CUmemAccess_flags *flags, CUmemoryPool pool, CUmemLocation *location) {
  if (!flags || !location) return CUDA_ERROR_INVALID_VALUE;
  std::scoped_lock const lock{poolMutex};
  const auto found = livePool(reinterpret_cast<uintptr_t>(pool));
  if (found == memoryPools.end()) return CUDA_ERROR_INVALID_VALUE;
  if (location->type != CU_MEM_LOCATION_TYPE_DEVICE || !validDevice(location->id)) return CUDA_ERROR_INVALID_VALUE;
  if (const auto entry = found->second.access.find(location->id); entry != found->second.access.end()) {
    *flags = entry->second;
    return CUDA_SUCCESS;
  }
  const int owner = found->second.device >= 0 ? found->second.device : std::max(activeDevice(), 0);
  *flags = location->id == owner ? CU_MEM_ACCESS_FLAGS_PROT_READWRITE : CU_MEM_ACCESS_FLAGS_PROT_NONE;
  return CUDA_SUCCESS;
}

CUresult cuMemPoolSetAccess(CUmemoryPool pool, const CUmemAccessDesc *map, size_t count) {
  if (!map) return CUDA_ERROR_INVALID_VALUE;
  std::scoped_lock const lock{poolMutex};
  const auto found = livePool(reinterpret_cast<uintptr_t>(pool));
  if (found == memoryPools.end()) return CUDA_ERROR_INVALID_VALUE;
  if (count == 0) return CUDA_ERROR_INVALID_VALUE;
  for (size_t index = 0; index < count; ++index) {
    if (map[index].flags != CU_MEM_ACCESS_FLAGS_PROT_NONE && map[index].flags != CU_MEM_ACCESS_FLAGS_PROT_READ
        && map[index].flags != CU_MEM_ACCESS_FLAGS_PROT_READWRITE)
      return CUDA_ERROR_INVALID_VALUE;
  }
  const int owner = found->second.device >= 0 ? found->second.device : std::max(activeDevice(), 0);
  if (count > 1 || map[0].location.type != CU_MEM_LOCATION_TYPE_DEVICE || !validDevice(map[0].location.id) || map[0].location.id != owner)
    return CUDA_ERROR_NOT_SUPPORTED;
  switch (map[0].flags) {
    case CU_MEM_ACCESS_FLAGS_PROT_READWRITE: found->second.access[owner] = map[0].flags; return CUDA_SUCCESS;
    case CU_MEM_ACCESS_FLAGS_PROT_READ: return CUDA_ERROR_NOT_SUPPORTED;
    default: return CUDA_ERROR_INVALID_DEVICE;
  }
}

CUresult cuMemGetDefaultMemPool(CUmemoryPool *pool, CUmemLocation *, CUmemAllocationType) {
  if (!pool) return CUDA_ERROR_INVALID_VALUE;
  *pool = reinterpret_cast<CUmemoryPool>(DefaultMemoryPool);
  return CUDA_SUCCESS;
}

CUresult cuMemSetMemPool(CUmemLocation *, CUmemAllocationType, CUmemoryPool) { return CUDA_SUCCESS; }

CUresult cuPointerGetAttribute(void *data, CUpointer_attribute attribute, CUdeviceptr pointer) {
  if (!data || pointer == 0) return CUDA_ERROR_INVALID_VALUE;
  VirtualPointer virtualRange{};
  if (virtualPointer(pointer, &virtualRange)) {
    if (virtualRange.mappingSize == 0) return CUDA_ERROR_INVALID_VALUE;
    switch (attribute) {
      case CU_POINTER_ATTRIBUTE_CONTEXT: *static_cast<CUcontext *>(data) = nullptr; return CUDA_SUCCESS;
      case CU_POINTER_ATTRIBUTE_MEMORY_TYPE: *static_cast<unsigned *>(data) = CU_MEMORYTYPE_DEVICE; return CUDA_SUCCESS;
      case CU_POINTER_ATTRIBUTE_DEVICE_POINTER:
        if (!currentContext) return CUDA_ERROR_INVALID_CONTEXT;
        *static_cast<CUdeviceptr *>(data) = pointer;
        return CUDA_SUCCESS;
      case CU_POINTER_ATTRIBUTE_HOST_POINTER: return CUDA_ERROR_INVALID_VALUE;
      case CU_POINTER_ATTRIBUTE_DEVICE_ORDINAL: *static_cast<int *>(data) = virtualRange.device; return CUDA_SUCCESS;
      case CU_POINTER_ATTRIBUTE_SYNC_MEMOPS:
      case CU_POINTER_ATTRIBUTE_ALLOWED_HANDLE_TYPES:
      case CU_POINTER_ATTRIBUTE_IS_HW_DECOMPRESS_CAPABLE: *static_cast<unsigned *>(data) = 0; return CUDA_SUCCESS;
      case CU_POINTER_ATTRIBUTE_MAPPED: *static_cast<unsigned *>(data) = virtualRange.mappingSize != 0; return CUDA_SUCCESS;
      case CU_POINTER_ATTRIBUTE_IS_MANAGED: *static_cast<unsigned *>(data) = 0; return CUDA_SUCCESS;
      case CU_POINTER_ATTRIBUTE_ACCESS_FLAGS: *static_cast<unsigned *>(data) = virtualRange.access; return CUDA_SUCCESS;
      case CU_POINTER_ATTRIBUTE_RANGE_START_ADDR: *static_cast<uint64_t *>(data) = virtualRange.reservationBase; return CUDA_SUCCESS;
      case CU_POINTER_ATTRIBUTE_RANGE_SIZE: *static_cast<uint64_t *>(data) = virtualRange.reservationSize; return CUDA_SUCCESS;
      case CU_POINTER_ATTRIBUTE_MAPPING_BASE_ADDR: *static_cast<uint64_t *>(data) = virtualRange.mappingBase; return CUDA_SUCCESS;
      case CU_POINTER_ATTRIBUTE_MAPPING_SIZE: *static_cast<uint64_t *>(data) = virtualRange.mappingSize; return CUDA_SUCCESS;
      case CU_POINTER_ATTRIBUTE_BUFFER_ID:
      case CU_POINTER_ATTRIBUTE_MEMORY_BLOCK_ID: *static_cast<uint64_t *>(data) = virtualRange.physical; return CUDA_SUCCESS;
      case CU_POINTER_ATTRIBUTE_MEMPOOL_HANDLE: *static_cast<CUmemoryPool *>(data) = nullptr; return CUDA_SUCCESS;
      default: return CUDA_ERROR_INVALID_VALUE;
    }
  }
  const auto found = pointerMetadata(pointer);
  if (!found) return CUDA_ERROR_INVALID_VALUE;
  const auto &metadata = *found;
  switch (attribute) {
    case CU_POINTER_ATTRIBUTE_CONTEXT: *static_cast<CUcontext *>(data) = metadata.context; return CUDA_SUCCESS;
    case CU_POINTER_ATTRIBUTE_MEMORY_TYPE:
      *static_cast<unsigned *>(data) = metadata.host() ? CU_MEMORYTYPE_HOST : CU_MEMORYTYPE_DEVICE;
      return CUDA_SUCCESS;
    case CU_POINTER_ATTRIBUTE_DEVICE_POINTER:
      if (!currentContext) return CUDA_ERROR_INVALID_CONTEXT;
      *static_cast<CUdeviceptr *>(data) = pointer;
      return CUDA_SUCCESS;
    case CU_POINTER_ATTRIBUTE_HOST_POINTER:
      if (!metadata.host() && !metadata.managed()) return CUDA_ERROR_INVALID_VALUE;
      *static_cast<CUdeviceptr *>(data) = pointer;
      return CUDA_SUCCESS;
    case CU_POINTER_ATTRIBUTE_DEVICE_ORDINAL: *static_cast<int *>(data) = metadata.device; return CUDA_SUCCESS;
    case CU_POINTER_ATTRIBUTE_ALLOWED_HANDLE_TYPES:
      *static_cast<unsigned *>(data) = static_cast<unsigned>(poolHandleTypes(metadata.base));
      return CUDA_SUCCESS;
    case CU_POINTER_ATTRIBUTE_SYNC_MEMOPS: *static_cast<unsigned *>(data) = metadata.managed(); return CUDA_SUCCESS;
    case CU_POINTER_ATTRIBUTE_IS_HW_DECOMPRESS_CAPABLE: *static_cast<unsigned *>(data) = 0; return CUDA_SUCCESS;
    case CU_POINTER_ATTRIBUTE_MAPPED: *static_cast<unsigned *>(data) = 1; return CUDA_SUCCESS;
    case CU_POINTER_ATTRIBUTE_IS_MANAGED: *static_cast<unsigned *>(data) = metadata.managed(); return CUDA_SUCCESS;
    case CU_POINTER_ATTRIBUTE_ACCESS_FLAGS:
      *static_cast<unsigned *>(data) = CU_POINTER_ATTRIBUTE_ACCESS_FLAG_READWRITE;
      return CUDA_SUCCESS;
    case CU_POINTER_ATTRIBUTE_RANGE_START_ADDR: {
      const auto global = moduleGlobalRange(pointer);
      *static_cast<uint64_t *>(data) = global ? global->first : metadata.base;
      return CUDA_SUCCESS;
    }
    case CU_POINTER_ATTRIBUTE_RANGE_SIZE: {
      const auto global = moduleGlobalRange(pointer);
      *static_cast<uint64_t *>(data) = global ? global->second : metadata.size;
      return CUDA_SUCCESS;
    }
    case CU_POINTER_ATTRIBUTE_MAPPING_BASE_ADDR: *static_cast<uint64_t *>(data) = metadata.base; return CUDA_SUCCESS;
    case CU_POINTER_ATTRIBUTE_MAPPING_SIZE: *static_cast<uint64_t *>(data) = metadata.size; return CUDA_SUCCESS;
    case CU_POINTER_ATTRIBUTE_BUFFER_ID:
    case CU_POINTER_ATTRIBUTE_MEMORY_BLOCK_ID: *static_cast<uint64_t *>(data) = metadata.id; return CUDA_SUCCESS;
    case CU_POINTER_ATTRIBUTE_MEMPOOL_HANDLE: *static_cast<CUmemoryPool *>(data) = poolHandleOf(pointer); return CUDA_SUCCESS;
    default: return CUDA_ERROR_INVALID_VALUE;
  }
}

CUresult cuPointerSetAttribute(const void *value, CUpointer_attribute attribute, CUdeviceptr ptr) {
  if (!value) return CUDA_ERROR_INVALID_VALUE;
  if (attribute != CU_POINTER_ATTRIBUTE_SYNC_MEMOPS) return CUDA_ERROR_NOT_SUPPORTED;
  if (!pointerMetadata(ptr)) return CUDA_ERROR_INVALID_VALUE;
  return CUDA_SUCCESS;
}

CUresult cuPointerGetAttributes(unsigned count, CUpointer_attribute *attributes, void **data, CUdeviceptr pointer) {
  if (count != 0 && (!attributes || !data)) return CUDA_ERROR_INVALID_VALUE;
  const auto found = pointerMetadata(pointer);
  VirtualPointer reservedRange{};
  const bool reserved = !found && pointer != 0 && virtualPointer(pointer, &reservedRange);
  for (unsigned index = 0; index < count; ++index) {
    if (!data[index]) return CUDA_ERROR_INVALID_VALUE;
    if (reserved) {
      if (attributes[index] == CU_POINTER_ATTRIBUTE_HOST_POINTER) {
        *static_cast<void **>(data[index]) = nullptr;
        continue;
      }
      if (const auto status = cuPointerGetAttribute(data[index], attributes[index], pointer); status != CUDA_SUCCESS) return status;
      continue;
    }
    if (!found || (attributes[index] == CU_POINTER_ATTRIBUTE_HOST_POINTER && !found->host() && !found->managed())) {
      switch (attributes[index]) {
        case CU_POINTER_ATTRIBUTE_CONTEXT:
        case CU_POINTER_ATTRIBUTE_HOST_POINTER:
        case CU_POINTER_ATTRIBUTE_MEMPOOL_HANDLE: *static_cast<void **>(data[index]) = nullptr; break;
        case CU_POINTER_ATTRIBUTE_DEVICE_POINTER:
        case CU_POINTER_ATTRIBUTE_BUFFER_ID:
        case CU_POINTER_ATTRIBUTE_RANGE_START_ADDR:
        case CU_POINTER_ATTRIBUTE_RANGE_SIZE:
        case CU_POINTER_ATTRIBUTE_MAPPING_SIZE:
        case CU_POINTER_ATTRIBUTE_MAPPING_BASE_ADDR:
        case CU_POINTER_ATTRIBUTE_MEMORY_BLOCK_ID: *static_cast<uint64_t *>(data[index]) = 0; break;
        case CU_POINTER_ATTRIBUTE_MEMORY_TYPE:
        case CU_POINTER_ATTRIBUTE_SYNC_MEMOPS:
        case CU_POINTER_ATTRIBUTE_IS_MANAGED:
        case CU_POINTER_ATTRIBUTE_DEVICE_ORDINAL:
        case CU_POINTER_ATTRIBUTE_MAPPED:
        case CU_POINTER_ATTRIBUTE_ALLOWED_HANDLE_TYPES:
        case CU_POINTER_ATTRIBUTE_ACCESS_FLAGS:
        case CU_POINTER_ATTRIBUTE_IS_HW_DECOMPRESS_CAPABLE: *static_cast<unsigned *>(data[index]) = 0; break;
        default: return CUDA_ERROR_INVALID_VALUE;
      }
      continue;
    }
    if (const auto status = cuPointerGetAttribute(data[index], attributes[index], pointer); status != CUDA_SUCCESS) return status;
  }
  return CUDA_SUCCESS;
}

CUresult cuFlushGPUDirectRDMAWrites(CUflushGPUDirectRDMAWritesTarget, CUflushGPUDirectRDMAWritesScope) { return CUDA_SUCCESS; }

CUresult cuMemcpyHtoD_v2(CUdeviceptr destination, const void *source, size_t size) {
  if (const auto pending = waitCommands(); pending != CUDA_SUCCESS) return pending;
  if (size == 0) return CUDA_SUCCESS;
  if (!source) return CUDA_ERROR_INVALID_VALUE;
  const auto binding = pointerBinding(destination);
  if (!binding || size > binding->remaining) return CUDA_ERROR_INVALID_VALUE;
  uint32_t access = 0;
  if (virtualMappingAccess(destination, &access) && (access & VirtualAccessWrite) == 0) return CUDA_ERROR_INVALID_VALUE;
  if (copyMirrored(reinterpret_cast<void *>(destination), source, destination, size)) return CUDA_SUCCESS;
  return upload(*binding, source, size);
}

CUresult cuMemcpyDtoH_v2(void *destination, CUdeviceptr source, size_t size) {
  if (const auto pending = waitCommands(); pending != CUDA_SUCCESS) return pending;
  if (size == 0) return CUDA_SUCCESS;
  if (!destination) return CUDA_ERROR_INVALID_VALUE;
  uint32_t access = 0;
  if (virtualMappingAccess(source, &access) && (access & CU_MEM_ACCESS_FLAGS_PROT_READ) == 0) return CUDA_ERROR_INVALID_VALUE;
  if (copyMirrored(destination, reinterpret_cast<const void *>(source), source, size)) return CUDA_SUCCESS;
  const auto binding = pointerBinding(source);
  if (!binding || size > binding->remaining) return CUDA_ERROR_INVALID_VALUE;
  return download(*binding, destination, size);
}

CUresult cuMemcpyDtoD_v2(CUdeviceptr destination, CUdeviceptr source, size_t size) {
  try {
    std::vector<uint8_t> buffer(size == 0 ? 1 : size);
    auto status = cuMemcpyDtoH_v2(buffer.data(), source, size);
    if (status == CUDA_SUCCESS) status = cuMemcpyHtoD_v2(destination, buffer.data(), size);
    return status;
  } catch (...) {
    return CUDA_ERROR_UNKNOWN;
  }
}

CUresult cuMemsetD8_v2(CUdeviceptr destination, unsigned char value, size_t count) { return memsetNow(destination, value, count); }
CUresult cuMemsetD16_v2(CUdeviceptr destination, unsigned short value, size_t count) { return memsetNow(destination, value, count); }
CUresult cuMemsetD32_v2(CUdeviceptr destination, unsigned int value, size_t count) { return memsetNow(destination, value, count); }

CUresult cuMemcpy(CUdeviceptr destination, CUdeviceptr source, size_t size) {
  const bool toDevice = devicePointer(destination);
  const bool fromDevice = devicePointer(source);
  if (!toDevice && !fromDevice) {
    if (size == 0) return CUDA_SUCCESS;
    if (!destination || !source) return CUDA_ERROR_INVALID_VALUE;
    if (const auto pending = waitCommands(); pending != CUDA_SUCCESS) return pending;
    std::memcpy(reinterpret_cast<void *>(destination), reinterpret_cast<const void *>(source), size);
    return CUDA_SUCCESS;
  }
  if (toDevice && !fromDevice) return cuMemcpyHtoD_v2(destination, reinterpret_cast<const void *>(source), size);
  if (!toDevice && fromDevice) return cuMemcpyDtoH_v2(reinterpret_cast<void *>(destination), source, size);
  return cuMemcpyDtoD_v2(destination, source, size);
}

CUresult cuMemcpyAsync(CUdeviceptr destination, CUdeviceptr source, size_t size, CUstream stream) {
  if (size != 0 && (destination == 0 || source == 0)) return CUDA_ERROR_INVALID_VALUE;
  const bool toDevice = devicePointer(destination);
  const bool fromDevice = devicePointer(source);
  if (toDevice && !fromDevice) return cuMemcpyHtoDAsync_v2(destination, reinterpret_cast<const void *>(source), size, stream);
  if (!toDevice && fromDevice) return cuMemcpyDtoHAsync_v2(reinterpret_cast<void *>(destination), source, size, stream);
  const auto queued = enqueueCommand(stream, Kind::Memcpy, [=] { return cuMemcpy(destination, source, size); });
  return awaitHostCopy(stream, queued, !toDevice && !fromDevice);
}

// Pageable sources are staged before returning, as the driver does, so callers may reuse them immediately.
CUresult cuMemcpyHtoDAsync_v2(CUdeviceptr destination, const void *source, size_t size, CUstream stream) {
  if (size != 0 && (destination == 0 || !source)) return CUDA_ERROR_INVALID_VALUE;
  if (source && size != 0 && pageableHost(source, size) && !streamDeferred(stream)) {
    try {
      const auto staged =
          std::make_shared<std::vector<uint8_t>>(static_cast<const uint8_t *>(source), static_cast<const uint8_t *>(source) + size);
      return enqueueCommand(stream, Kind::Memcpy, [=] { return cuMemcpyHtoD_v2(destination, staged->data(), size); });
    } catch (...) {
      return CUDA_ERROR_OUT_OF_MEMORY;
    }
  }
  const auto queued = enqueueCommand(stream, Kind::Memcpy, [=] { return cuMemcpyHtoD_v2(destination, source, size); });
  return awaitHostCopy(stream, queued, source != nullptr && size != 0 && managedHost(source));
}

// Copies into memory that is not page-locked complete before returning, as the driver does.
CUresult cuMemcpyDtoHAsync_v2(void *destination, CUdeviceptr source, size_t size, CUstream stream) {
  if (size != 0 && (!destination || source == 0)) return CUDA_ERROR_INVALID_VALUE;
  const auto queued = enqueueCommand(stream, Kind::Memcpy, [=] { return cuMemcpyDtoH_v2(destination, source, size); });
  return awaitHostCopy(stream, queued, destination != nullptr && size != 0 && unlockedHost(destination, size));
}

CUresult cuMemcpyHtoA_v2(CUarray destination, size_t offset, const void *source, size_t count) {
  const auto device = arrayAddress(destination, offset, count);
  return device ? cuMemcpyHtoD_v2(*device, source, count) : CUDA_ERROR_INVALID_VALUE;
}

CUresult cuMemcpyAtoH_v2(void *destination, CUarray source, size_t offset, size_t count) {
  const auto device = arrayAddress(source, offset, count);
  return device ? cuMemcpyDtoH_v2(destination, *device, count) : CUDA_ERROR_INVALID_VALUE;
}

CUresult cuMemcpyHtoAAsync_v2(CUarray destination, size_t offset, const void *source, size_t count, CUstream stream) {
  const auto device = arrayAddress(destination, offset, count);
  return device ? cuMemcpyHtoDAsync_v2(*device, source, count, stream) : CUDA_ERROR_INVALID_VALUE;
}

CUresult cuMemcpyAtoHAsync_v2(void *destination, CUarray source, size_t offset, size_t count, CUstream stream) {
  const auto device = arrayAddress(source, offset, count);
  return device ? cuMemcpyDtoHAsync_v2(destination, *device, count, stream) : CUDA_ERROR_INVALID_VALUE;
}

CUresult cuMemcpyDtoDAsync_v2(CUdeviceptr destination, CUdeviceptr source, size_t size, CUstream stream) {
  if (size != 0 && (destination == 0 || source == 0)) return CUDA_ERROR_INVALID_VALUE;
  return enqueueCommand(stream, Kind::Memcpy, [=] { return cuMemcpyDtoD_v2(destination, source, size); });
}

CUresult cuMemsetD8Async(CUdeviceptr destination, unsigned char value, size_t count, CUstream stream) {
  return enqueueCommand(stream, Kind::Memset, [=] { return cuMemsetD8_v2(destination, value, count); });
}

CUresult cuMemsetD16Async(CUdeviceptr destination, unsigned short value, size_t count, CUstream stream) {
  return enqueueCommand(stream, Kind::Memset, [=] { return cuMemsetD16_v2(destination, value, count); });
}

CUresult cuMemsetD32Async(CUdeviceptr destination, unsigned int value, size_t count, CUstream stream) {
  return enqueueCommand(stream, Kind::Memset, [=] { return cuMemsetD32_v2(destination, value, count); });
}

CUresult cuMemsetD2D8_v2(CUdeviceptr destination, size_t pitch, unsigned char value, size_t width, size_t height) {
  return memset2D(destination, pitch, value, width, height);
}

CUresult cuMemsetD2D16_v2(CUdeviceptr destination, size_t pitch, unsigned short value, size_t width, size_t height) {
  return memset2D(destination, pitch, value, width, height);
}

CUresult cuMemsetD2D32_v2(CUdeviceptr destination, size_t pitch, unsigned int value, size_t width, size_t height) {
  return memset2D(destination, pitch, value, width, height);
}

CUresult cuMemsetD2D8Async(CUdeviceptr destination, size_t pitch, unsigned char value, size_t width, size_t height, CUstream stream) {
  return enqueueCommand(stream, Kind::Memset, [=] { return cuMemsetD2D8_v2(destination, pitch, value, width, height); });
}

CUresult cuMemsetD2D16Async(CUdeviceptr destination, size_t pitch, unsigned short value, size_t width, size_t height, CUstream stream) {
  return enqueueCommand(stream, Kind::Memset, [=] { return cuMemsetD2D16_v2(destination, pitch, value, width, height); });
}

CUresult cuMemsetD2D32Async(CUdeviceptr destination, size_t pitch, unsigned int value, size_t width, size_t height, CUstream stream) {
  return enqueueCommand(stream, Kind::Memset, [=] { return cuMemsetD2D32_v2(destination, pitch, value, width, height); });
}

CUresult cuMemcpy2D_v2(const CUDA_MEMCPY2D *copy) { return copyNow(copy); }

CUresult cuMemcpy2DAsync_v2(const CUDA_MEMCPY2D *copy, CUstream stream) { return copyAsync(copy, stream); }

CUresult cuMemcpy3D_v2(const CUDA_MEMCPY3D *copy) { return copyNow(copy); }

CUresult cuMemcpy3DAsync_v2(const CUDA_MEMCPY3D *copy, CUstream stream) { return copyAsync(copy, stream); }

CUresult cuMemcpy2D(const CUDA_MEMCPY2D_v1 *copy) { return copyNow(copy); }

CUresult cuMemcpy2DAsync(const CUDA_MEMCPY2D_v1 *copy, CUstream stream) { return copyAsync(copy, stream); }

CUresult cuMemcpy3D(const CUDA_MEMCPY3D_v1 *copy) { return copyNow(copy); }

CUresult cuMemcpy3DAsync(const CUDA_MEMCPY3D_v1 *copy, CUstream stream) { return copyAsync(copy, stream); }

CUresult cuArrayCreate_v2(CUarray *handle, const CUDA_ARRAY_DESCRIPTOR *descriptor) { return createArray(handle, descriptor); }

CUresult cuArray3DCreate_v2(CUarray *handle, const CUDA_ARRAY3D_DESCRIPTOR *descriptor) { return createArray(handle, descriptor); }

CUresult cuArrayCreate(CUarray *handle, const CUDA_ARRAY_DESCRIPTOR_v1 *descriptor) { return createArray(handle, descriptor); }

CUresult cuArray3DCreate(CUarray *handle, const CUDA_ARRAY3D_DESCRIPTOR_v1 *descriptor) { return createArray(handle, descriptor); }

CUresult cuArrayGetDescriptor_v2(CUDA_ARRAY_DESCRIPTOR *descriptor, CUarray handle) { return describeArray(descriptor, handle); }

CUresult cuArray3DGetDescriptor_v2(CUDA_ARRAY3D_DESCRIPTOR *descriptor, CUarray handle) { return describeArray(descriptor, handle); }

CUresult cuArrayGetDescriptor(CUDA_ARRAY_DESCRIPTOR_v1 *descriptor, CUarray handle) { return describeArray(descriptor, handle); }

CUresult cuArray3DGetDescriptor(CUDA_ARRAY3D_DESCRIPTOR_v1 *descriptor, CUarray handle) { return describeArray(descriptor, handle); }

CUresult cuArrayDestroy(CUarray handle) {
  if (!handle) return CUDA_ERROR_INVALID_VALUE;
  auto *array = arrayOf(handle);
  const auto status = cuMemFree_v2(array->device);
  if (status == CUDA_SUCCESS) delete array;
  return status;
}

CUresult cuMipmappedArrayCreate(CUmipmappedArray *handle, const CUDA_ARRAY3D_DESCRIPTOR *descriptor, unsigned int numMipmapLevels) {
  return mipmappedArrayCreate(handle, descriptor, numMipmapLevels);
}

CUresult cuMipmappedArrayGetLevel(CUarray *levelArray, CUmipmappedArray handle, unsigned int level) {
  if (!levelArray || !handle) return CUDA_ERROR_INVALID_VALUE;
  const auto *mipmapped = reinterpret_cast<const CudaMipmappedArray *>(handle);
  if (level >= mipmapped->levels.size()) return CUDA_ERROR_INVALID_VALUE;
  *levelArray = reinterpret_cast<CUarray>(mipmapped->levels[level].get());
  return CUDA_SUCCESS;
}

CUresult cuMipmappedArrayDestroy(CUmipmappedArray handle) {
  if (!handle) return CUDA_ERROR_INVALID_VALUE;
  auto *mipmapped = reinterpret_cast<CudaMipmappedArray *>(handle);
  const auto status = cuMemFree_v2(mipmapped->device);
  if (status == CUDA_SUCCESS) delete mipmapped;
  return status;
}

extern "C++" {
namespace { namespace texture_objects {
namespace layout = gemstone::texture::Layout;

constexpr uint32_t PitchAlignment = 32;

struct Slot {
  uint32_t object;
  CUDA_RESOURCE_DESC resource;
  CUDA_TEXTURE_DESC texture;
  CUDA_RESOURCE_VIEW_DESC view;
  CUdeviceptr levelTable;
};

struct ChannelFormat {
  uint32_t kind;
  uint32_t bits;
  uint32_t channels;
};

struct Geometry {
  uint64_t base;
  uint64_t pitch;
  uint64_t slicePitch;
  uint32_t width;
  uint32_t height;
  uint32_t depth;
  uint32_t dimensions;
  uint32_t resource;
  ChannelFormat format;
  const CudaMipmappedArray *chain;
};

using Entry = std::array<unsigned char, layout::Table::EntryBytes>;

std::mutex mutex;
std::map<uint32_t, Slot> slots;
std::set<uint32_t> retiring;
std::optional<uint64_t> tableAllocation;
std::optional<uint64_t> keplerAllocation;

template <class T, class Record, class U> void put(Record &entry, uint32_t offset, U value) {
  const auto narrowed = static_cast<T>(value);
  std::memcpy(entry.data() + offset, &narrowed, sizeof(T));
}

std::optional<ChannelFormat> channelFormat(CUarray_format format, unsigned channels) {
  if (channels != 1 && channels != 2 && channels != 4) return std::nullopt;
  switch (format) {
    case CU_AD_FORMAT_UNSIGNED_INT8: return ChannelFormat{.kind = layout::Channel::Unsigned, .bits = 8, .channels = channels};
    case CU_AD_FORMAT_UNSIGNED_INT16: return ChannelFormat{.kind = layout::Channel::Unsigned, .bits = 16, .channels = channels};
    case CU_AD_FORMAT_UNSIGNED_INT32: return ChannelFormat{.kind = layout::Channel::Unsigned, .bits = 32, .channels = channels};
    case CU_AD_FORMAT_SIGNED_INT8: return ChannelFormat{.kind = layout::Channel::Signed, .bits = 8, .channels = channels};
    case CU_AD_FORMAT_SIGNED_INT16: return ChannelFormat{.kind = layout::Channel::Signed, .bits = 16, .channels = channels};
    case CU_AD_FORMAT_SIGNED_INT32: return ChannelFormat{.kind = layout::Channel::Signed, .bits = 32, .channels = channels};
    case CU_AD_FORMAT_HALF: return ChannelFormat{.kind = layout::Channel::Float, .bits = 16, .channels = channels};
    case CU_AD_FORMAT_FLOAT: return ChannelFormat{.kind = layout::Channel::Float, .bits = 32, .channels = channels};
    default: return std::nullopt;
  }
}

bool narrowInteger(const ChannelFormat &format) {
  return format.bits <= 16 && (format.kind == layout::Channel::Unsigned || format.kind == layout::Channel::Signed);
}

bool fitsInt(size_t value) { return value <= std::numeric_limits<uint32_t>::max(); }

CUresult geometryOf(const CUDA_RESOURCE_DESC &resource, Geometry *geometry) {
  switch (resource.resType) {
    case CU_RESOURCE_TYPE_ARRAY: {
      if (!resource.res.array.hArray) return CUDA_ERROR_INVALID_VALUE;
      const auto *array = arrayOf(resource.res.array.hArray);
      const auto format = channelFormat(array->format, array->channels);
      size_t slice = 0;
      if (!format || !fitsInt(array->width) || !fitsInt(array->height) || !fitsInt(array->depth)
          || !sizeMul(array->pitch, array->height, &slice))
        return CUDA_ERROR_INVALID_VALUE;
      *geometry = {.base = array->device,
                   .pitch = array->pitch,
                   .slicePitch = slice,
                   .width = static_cast<uint32_t>(array->width),
                   .height = static_cast<uint32_t>(array->height),
                   .depth = static_cast<uint32_t>(array->depth),
                   .dimensions = array->dimensions,
                   .resource = CU_RESOURCE_TYPE_ARRAY,
                   .format = *format,
                   .chain = nullptr};
      return CUDA_SUCCESS;
    }
    case CU_RESOURCE_TYPE_LINEAR: {
      const auto &linear = resource.res.linear;
      const auto format = channelFormat(linear.format, linear.numChannels);
      if (!format || !linear.devPtr || linear.devPtr % device_limits::TextureAlignment != 0) return CUDA_ERROR_INVALID_VALUE;
      const size_t texelBytes = static_cast<size_t>(format->bits / 8) * format->channels;
      if (!fitsInt(linear.sizeInBytes / texelBytes)) return CUDA_ERROR_INVALID_VALUE;
      *geometry = {.base = linear.devPtr,
                   .pitch = linear.sizeInBytes,
                   .slicePitch = linear.sizeInBytes,
                   .width = static_cast<uint32_t>(linear.sizeInBytes / texelBytes),
                   .height = 1,
                   .depth = 1,
                   .dimensions = 1,
                   .resource = CU_RESOURCE_TYPE_LINEAR,
                   .format = *format,
                   .chain = nullptr};
      return CUDA_SUCCESS;
    }
    case CU_RESOURCE_TYPE_PITCH2D: {
      const auto &pitched = resource.res.pitch2D;
      const auto format = channelFormat(pitched.format, pitched.numChannels);
      size_t slice = 0;
      if (!format || !pitched.devPtr || pitched.devPtr % device_limits::TextureAlignment != 0
          || (pitched.pitchInBytes % PitchAlignment) != 0 || !fitsInt(pitched.width) || !fitsInt(pitched.height)
          || !sizeMul(pitched.pitchInBytes, pitched.height, &slice))
        return CUDA_ERROR_INVALID_VALUE;
      *geometry = {.base = pitched.devPtr,
                   .pitch = pitched.pitchInBytes,
                   .slicePitch = slice,
                   .width = static_cast<uint32_t>(pitched.width),
                   .height = static_cast<uint32_t>(pitched.height),
                   .depth = 1,
                   .dimensions = 2,
                   .resource = CU_RESOURCE_TYPE_PITCH2D,
                   .format = *format,
                   .chain = nullptr};
      return CUDA_SUCCESS;
    }
    case CU_RESOURCE_TYPE_MIPMAPPED_ARRAY: {
      if (!resource.res.mipmap.hMipmappedArray) return CUDA_ERROR_INVALID_VALUE;
      const auto *chain = reinterpret_cast<const CudaMipmappedArray *>(resource.res.mipmap.hMipmappedArray);
      CUDA_RESOURCE_DESC base{};
      base.resType = CU_RESOURCE_TYPE_ARRAY;
      base.res.array.hArray = reinterpret_cast<CUarray>(chain->levels.front().get());
      const auto status = geometryOf(base, geometry);
      geometry->resource = CU_RESOURCE_TYPE_MIPMAPPED_ARRAY;
      geometry->chain = chain;
      return status;
    }
    default: return CUDA_ERROR_INVALID_VALUE;
  }
}

constexpr unsigned KnownTextureFlags = CU_TRSF_READ_AS_INTEGER | CU_TRSF_NORMALIZED_COORDINATES | CU_TRSF_SRGB
                                       | CU_TRSF_DISABLE_TRILINEAR_OPTIMIZATION | CU_TRSF_SEAMLESS_CUBEMAP;

bool validTexture(const CUDA_TEXTURE_DESC &texture) {
  const auto address = [](CUaddress_mode mode) { return mode >= CU_TR_ADDRESS_MODE_WRAP && mode <= CU_TR_ADDRESS_MODE_BORDER; };
  return (texture.flags & ~KnownTextureFlags) == 0 && address(texture.addressMode[0]) && address(texture.addressMode[1])
         && address(texture.addressMode[2])
         && (texture.filterMode == CU_TR_FILTER_MODE_POINT || texture.filterMode == CU_TR_FILTER_MODE_LINEAR);
}

Entry encode(uint32_t object, const Geometry &geometry, const CUDA_TEXTURE_DESC *texture, CUdeviceptr levelTable) {
  Entry entry{};
  put<uint64_t>(entry, layout::Field::Base, geometry.base);
  put<uint64_t>(entry, layout::Field::Pitch, geometry.pitch);
  put<uint64_t>(entry, layout::Field::SlicePitch, geometry.slicePitch);
  put<uint32_t>(entry, layout::Field::Width, geometry.width);
  put<uint32_t>(entry, layout::Field::Height, geometry.height);
  put<uint32_t>(entry, layout::Field::Depth, geometry.depth);
  put<uint8_t>(entry, layout::Field::Object, object);
  put<uint8_t>(entry, layout::Field::Dimensions, geometry.dimensions);
  put<uint8_t>(entry, layout::Field::ChannelKind, geometry.format.kind);
  const std::array bits{layout::Field::BitsX, layout::Field::BitsY, layout::Field::BitsZ, layout::Field::BitsW};
  for (uint32_t channel = 0; channel < geometry.format.channels; ++channel)
    put<uint8_t>(entry, bits[channel], geometry.format.bits);
  uint32_t flags = (geometry.resource & layout::Flag::ResourceMask) << layout::Flag::ResourceShift;
  const std::array modes{layout::Field::AddressX, layout::Field::AddressY, layout::Field::AddressZ};
  const std::array colour{layout::Field::BorderX, layout::Field::BorderY, layout::Field::BorderZ, layout::Field::BorderW};
  const bool linearMemory = geometry.resource == CU_RESOURCE_TYPE_LINEAR;
  for (uint32_t axis = 0; axis < modes.size(); ++axis) {
    uint32_t mode = layout::Address::Clamp;
    if (texture) mode = static_cast<uint32_t>(texture->addressMode[axis]);
    if (linearMemory) mode = layout::Address::Border;
    put<uint8_t>(entry, modes[axis], mode);
  }
  if (texture) {
    const bool normalisedRead = (texture->flags & CU_TRSF_READ_AS_INTEGER) == 0;
    if (texture->filterMode == CU_TR_FILTER_MODE_LINEAR) put<uint8_t>(entry, layout::Field::Filter, layout::Filter::Linear);
    if (texture->flags & CU_TRSF_NORMALIZED_COORDINATES) flags |= layout::Flag::NormalisedCoordinates;
    if (normalisedRead) flags |= layout::Flag::NormalisedRead;
    if ((texture->flags & CU_TRSF_SRGB) && normalisedRead && geometry.format.kind == layout::Channel::Unsigned && geometry.format.bits == 8)
      flags |= layout::Flag::Srgb;
    if (!linearMemory)
      for (uint32_t lane = 0; lane < colour.size(); ++lane)
        put<float>(entry, colour[lane], texture->borderColor[lane]);
    if (geometry.chain) {
      put<uint64_t>(entry, layout::Field::LevelTable, levelTable);
      put<uint32_t>(entry, layout::Field::Levels, geometry.chain->levels.size());
      put<uint8_t>(entry, layout::Field::MipFilter,
                   texture->mipmapFilterMode == CU_TR_FILTER_MODE_LINEAR ? layout::Filter::Linear : layout::Filter::Point);
      put<float>(entry, layout::Field::MinLod, texture->minMipmapLevelClamp);
      put<float>(entry, layout::Field::MaxLod, texture->maxMipmapLevelClamp);
      put<float>(entry, layout::Field::LodBias, texture->mipmapLevelBias);
    }
  }
  put<uint8_t>(entry, layout::Field::Flags, flags);
  return entry;
}

uint32_t slotIndex(unsigned long long handle) {
  if (handle < layout::KeplerTable::BaseAddress)
    return handle < layout::Table::Entries ? static_cast<uint32_t>(handle) : layout::Table::Entries;
  const auto offset = handle - layout::KeplerTable::BaseAddress;
  const bool aligned = offset % layout::Kepler::Bytes == 0 && offset / layout::Kepler::Bytes < layout::Table::Entries;
  return aligned ? static_cast<uint32_t>(offset / layout::Kepler::Bytes) : layout::Table::Entries;
}

using KeplerRecord = std::array<unsigned char, layout::Kepler::Bytes>;

CUresult encodeKepler(const Geometry &geometry, KeplerRecord *entry) {
  namespace kepler = layout::Kepler;
  const uint64_t texelBytes = static_cast<uint64_t>(geometry.format.bits / 8) * geometry.format.channels;
  const uint64_t widthBytes = geometry.width * texelBytes;
  const uint64_t rows = static_cast<uint64_t>(geometry.height) * geometry.depth;
  const bool addressable = geometry.dimensions == 1 || (geometry.pitch % kepler::Alignment == 0 && geometry.pitch <= kepler::MaxPitch);
  if (!addressable) return CUDA_ERROR_INVALID_VALUE;
  if (geometry.base % kepler::Alignment != 0 || widthBytes > kepler::MaxBytes || rows > kepler::MaxRows) return CUDA_ERROR_NOT_SUPPORTED;
  const uint32_t format = (geometry.format.kind << 16) | (geometry.format.channels << 8) | geometry.format.bits;
  put<uint32_t>(*entry, kepler::Base, geometry.base / kepler::Alignment);
  put<uint32_t>(*entry, kepler::Format, format);
  put<uint32_t>(*entry, kepler::LimitX, widthBytes - 1);
  put<uint32_t>(*entry, kepler::Pitch, geometry.pitch);
  put<uint32_t>(*entry, kepler::LimitY, geometry.height - 1);
  put<uint32_t>(*entry, kepler::LimitZ, geometry.depth - 1);
  put<uint32_t>(*entry, kepler::Height, geometry.height);
  return CUDA_SUCCESS;
}

CUresult writeLevels(const CudaMipmappedArray &chain, CUdeviceptr *table) {
  std::vector<unsigned char> records(chain.levels.size() * layout::Level::Bytes);
  for (size_t level = 0; level < chain.levels.size(); ++level) {
    const auto &array = *chain.levels[level];
    size_t slice = 0;
    if (!fitsInt(array.width) || !fitsInt(array.height) || !fitsInt(array.depth) || !sizeMul(array.pitch, array.height, &slice))
      return CUDA_ERROR_INVALID_VALUE;
    const auto offset = static_cast<uint32_t>(level * layout::Level::Bytes);
    put<uint64_t>(records, offset + layout::Level::Base, array.device);
    put<uint64_t>(records, offset + layout::Level::Pitch, array.pitch);
    put<uint64_t>(records, offset + layout::Level::SlicePitch, slice);
    put<uint32_t>(records, offset + layout::Level::Width, array.width);
    put<uint32_t>(records, offset + layout::Level::Height, array.height);
    put<uint32_t>(records, offset + layout::Level::Depth, array.depth);
  }
  if (const auto status = cuMemAlloc_v2(table, records.size()); status != CUDA_SUCCESS) return status;
  if (const auto status = cuMemcpyHtoD_v2(*table, records.data(), records.size()); status != CUDA_SUCCESS) {
    (void)cuMemFree_v2(*table);
    return status;
  }
  return CUDA_SUCCESS;
}

CUresult writeEntry(uint32_t index, const Entry &entry) {
  if (!tableAllocation) return CUDA_ERROR_UNKNOWN;
  const PointerBinding binding{.allocation = *tableAllocation, .offset = index * layout::Table::EntryBytes, .remaining = entry.size()};
  return upload(binding, entry.data(), entry.size());
}

CUresult clearEntry(uint32_t index, bool kepler) {
  if (!kepler) return writeEntry(index, Entry{});
  if (!keplerAllocation) return CUDA_ERROR_UNKNOWN;
  const KeplerRecord record{};
  const PointerBinding binding{
      .allocation = *keplerAllocation, .offset = static_cast<uint64_t>(index * layout::Kepler::Bytes), .remaining = record.size()};
  return upload(binding, record.data(), record.size());
}

CUresult create(uint32_t object, unsigned long long *handle, const CUDA_RESOURCE_DESC *resource, const CUDA_TEXTURE_DESC *texture,
                const CUDA_RESOURCE_VIEW_DESC *view) {
  if (!handle || !resource || (object == layout::Object::Texture && !texture)) return CUDA_ERROR_INVALID_VALUE;
  if (resource->flags != 0 || (texture && !validTexture(*texture))) return CUDA_ERROR_INVALID_VALUE;
  if (object == layout::Object::Surface && resource->resType != CU_RESOURCE_TYPE_ARRAY) return CUDA_ERROR_INVALID_VALUE;
  if (view
      && (view->format != CU_RES_VIEW_FORMAT_NONE || view->firstMipmapLevel != 0 || view->lastMipmapLevel != 0 || view->firstLayer != 0
          || view->lastLayer != 0))
    return CUDA_ERROR_NOT_SUPPORTED;
  if (const auto status = liveContext(CUDA_ERROR_INVALID_CONTEXT); status != CUDA_SUCCESS) return status;
  Geometry geometry{};
  if (const auto status = geometryOf(*resource, &geometry); status != CUDA_SUCCESS) return status;
  if (executionReady() != CUDA_SUCCESS) return CUDA_ERROR_NOT_INITIALIZED;
  std::scoped_lock const lock{mutex};
  if (!tableAllocation) {
    tableAllocation =
        bindAllocation(layout::Table::Entries * layout::Table::EntryBytes, layout::Table::BaseAddress, false, AllocationKind::Shared);
    if (!tableAllocation) return CUDA_ERROR_UNKNOWN;
  }
  uint32_t index = 1;
  while (slots.contains(index) || retiring.contains(index))
    ++index;
  if (index >= layout::Table::Entries) return CUDA_ERROR_OUT_OF_MEMORY;
  const bool kepler = object == layout::Object::Surface && keplerDevice();
  CUdeviceptr levelTable = 0;
  if (geometry.chain)
    if (const auto status = writeLevels(*geometry.chain, &levelTable); status != CUDA_SUCCESS) return status;
  if (kepler) {
    KeplerRecord record{};
    if (const auto status = encodeKepler(geometry, &record); status != CUDA_SUCCESS) return status;
    if (!keplerAllocation) {
      keplerAllocation =
          bindAllocation(layout::Table::Entries * layout::Kepler::Bytes, layout::KeplerTable::BaseAddress, false, AllocationKind::Shared);
      if (!keplerAllocation) return CUDA_ERROR_UNKNOWN;
    }
    const PointerBinding binding{
        .allocation = *keplerAllocation, .offset = static_cast<uint64_t>(index * layout::Kepler::Bytes), .remaining = record.size()};
    if (const auto status = upload(binding, record.data(), record.size()); status != CUDA_SUCCESS) return status;
  } else if (const auto status = writeEntry(index, encode(object, geometry, texture, levelTable)); status != CUDA_SUCCESS) {
    if (levelTable) (void)cuMemFree_v2(levelTable);
    return status;
  }
  Slot slot{.object = object,
            .resource = *resource,
            .texture = texture ? *texture : CUDA_TEXTURE_DESC{},
            .view = view ? *view : CUDA_RESOURCE_VIEW_DESC{},
            .levelTable = levelTable};
  slots.emplace(index, slot);
  *handle = kepler ? layout::KeplerTable::BaseAddress + (static_cast<uint64_t>(index) * layout::Kepler::Bytes) : index;
  return CUDA_SUCCESS;
}

CUresult destroy(uint32_t object, unsigned long long handle) {
  const uint32_t index = slotIndex(handle);
  const bool kepler = handle >= layout::KeplerTable::BaseAddress;
  const auto reached = commands().snapshotAll();
  const bool queued = reached && !commands().ready(reached);
  Slot slot{};
  {
    std::scoped_lock const lock{mutex};
    const auto found = slots.find(index);
    if (found == slots.end() || found->second.object != object) return CUDA_SUCCESS;
    if (kepler && !keplerAllocation) return CUDA_ERROR_UNKNOWN;
    slot = found->second;
    slots.erase(found);
    if (queued) {
      retiring.insert(index);
    } else {
      const auto status = clearEntry(index, kepler);
      if (status != CUDA_SUCCESS) {
        slots.emplace(index, slot);
        return status;
      }
    }
  }
  const auto levelTable = slot.levelTable;
  if (!queued) return levelTable ? cuMemFree_v2(levelTable) : CUDA_SUCCESS;
  return enqueueCommand(nullptr, Kind::Work, [index, kepler, levelTable] {
    CUresult status = CUDA_SUCCESS;
    {
      std::scoped_lock const lock{mutex};
      status = clearEntry(index, kepler);
      retiring.erase(index);
    }
    if (levelTable) (void)cuMemFree_v2(levelTable);
    return static_cast<int32_t>(status);
  });
}

template <class Read> CUresult query(uint32_t object, unsigned long long handle, Read read) {
  std::scoped_lock const lock{mutex};
  const auto found = slots.find(slotIndex(handle));
  if (found == slots.end() || found->second.object != object) return CUDA_ERROR_INVALID_VALUE;
  read(found->second);
  return CUDA_SUCCESS;
}

cudaChannelFormatDesc channelDescOf(CUarray_format format, unsigned channels) {
  const auto described = channelFormat(format, channels);
  if (!described) return {.x = 0, .y = 0, .z = 0, .w = 0, .f = cudaChannelFormatKindNone};
  const int bits = static_cast<int>(described->bits);
  const auto kind = [&] {
    if (described->kind == layout::Channel::Float) return cudaChannelFormatKindFloat;
    if (described->kind == layout::Channel::Unsigned) return cudaChannelFormatKindUnsigned;
    return cudaChannelFormatKindSigned;
  }();
  return {.x = bits, .y = channels > 1 ? bits : 0, .z = channels > 2 ? bits : 0, .w = channels > 3 ? bits : 0, .f = kind};
}

std::optional<std::pair<CUarray_format, unsigned>> driverFormatOf(const cudaChannelFormatDesc &desc) {
  const std::array widths{desc.x, desc.y, desc.z, desc.w};
  const auto channels = static_cast<unsigned>(std::find(widths.begin(), widths.end(), 0) - widths.begin());
  const bool packed = std::all_of(widths.begin() + channels, widths.end(), [](int width) { return width == 0; });
  if ((channels != 1 && channels != 2 && channels != 4) || !packed
      || std::any_of(widths.begin(), widths.begin() + channels, [&](int width) { return width != desc.x; }))
    return std::nullopt;
  switch (desc.f) {
    case cudaChannelFormatKindUnsigned:
      if (desc.x == 8) return std::pair{CU_AD_FORMAT_UNSIGNED_INT8, channels};
      if (desc.x == 16) return std::pair{CU_AD_FORMAT_UNSIGNED_INT16, channels};
      if (desc.x == 32) return std::pair{CU_AD_FORMAT_UNSIGNED_INT32, channels};
      return std::nullopt;
    case cudaChannelFormatKindSigned:
      if (desc.x == 8) return std::pair{CU_AD_FORMAT_SIGNED_INT8, channels};
      if (desc.x == 16) return std::pair{CU_AD_FORMAT_SIGNED_INT16, channels};
      if (desc.x == 32) return std::pair{CU_AD_FORMAT_SIGNED_INT32, channels};
      return std::nullopt;
    case cudaChannelFormatKindFloat:
      if (desc.x == 16) return std::pair{CU_AD_FORMAT_HALF, channels};
      if (desc.x == 32) return std::pair{CU_AD_FORMAT_FLOAT, channels};
      return std::nullopt;
    default: return std::nullopt;
  }
}

cudaError_t driverResource(const cudaResourceDesc &desc, CUDA_RESOURCE_DESC *resource) {
  *resource = {};
  resource->resType = static_cast<CUresourcetype>(desc.resType);
  switch (desc.resType) {
    case cudaResourceTypeArray:
      if (!desc.res.array.array) return cudaErrorInvalidResourceHandle;
      resource->res.array.hArray = reinterpret_cast<CUarray>(desc.res.array.array);
      return cudaSuccess;
    case cudaResourceTypeMipmappedArray:
      if (!desc.res.mipmap.mipmap) return cudaErrorInvalidResourceHandle;
      resource->res.mipmap.hMipmappedArray = reinterpret_cast<CUmipmappedArray>(desc.res.mipmap.mipmap);
      return cudaSuccess;
    case cudaResourceTypeLinear: {
      if (!desc.res.linear.devPtr) return cudaErrorInvalidValue;
      const auto format = driverFormatOf(desc.res.linear.desc);
      if (!format) return cudaErrorInvalidChannelDescriptor;
      resource->res.linear = {.devPtr = reinterpret_cast<CUdeviceptr>(desc.res.linear.devPtr),
                              .format = format->first,
                              .numChannels = format->second,
                              .sizeInBytes = desc.res.linear.sizeInBytes};
      return cudaSuccess;
    }
    case cudaResourceTypePitch2D: {
      if (!desc.res.pitch2D.devPtr) return cudaErrorInvalidValue;
      const auto format = driverFormatOf(desc.res.pitch2D.desc);
      if (!format) return cudaErrorInvalidChannelDescriptor;
      const size_t rowBytes = desc.res.pitch2D.width * (desc.res.pitch2D.desc.x / 8) * format->second;
      if (desc.res.pitch2D.pitchInBytes != 0 && desc.res.pitch2D.pitchInBytes < rowBytes) return cudaErrorInvalidValue;
      resource->res.pitch2D = {.devPtr = reinterpret_cast<CUdeviceptr>(desc.res.pitch2D.devPtr),
                               .format = format->first,
                               .numChannels = format->second,
                               .width = desc.res.pitch2D.width,
                               .height = desc.res.pitch2D.height,
                               .pitchInBytes = desc.res.pitch2D.pitchInBytes};
      return cudaSuccess;
    }
    default: return cudaErrorInvalidValue;
  }
}

cudaError_t driverTexture(const cudaTextureDesc &desc, const CUDA_RESOURCE_DESC &resource, CUDA_TEXTURE_DESC *texture) {
  Geometry geometry{};
  if (const auto status = geometryOf(resource, &geometry); status != CUDA_SUCCESS) return static_cast<cudaError_t>(status);
  const bool normalised = desc.readMode == cudaReadModeNormalizedFloat;
  const bool integer = geometry.format.kind != layout::Channel::Float;
  const auto address = [](cudaTextureAddressMode mode) { return mode >= cudaAddressModeWrap && mode <= cudaAddressModeBorder; };
  if (!address(desc.addressMode[0]) || !address(desc.addressMode[1]) || !address(desc.addressMode[2])
      || (desc.filterMode != cudaFilterModePoint && desc.filterMode != cudaFilterModeLinear))
    return cudaErrorInvalidValue;
  if ((normalised && !narrowInteger(geometry.format))
      || (desc.sRGB && (geometry.format.kind != layout::Channel::Unsigned || geometry.format.bits != 8)))
    return cudaErrorInvalidNormSetting;
  if (desc.filterMode == cudaFilterModeLinear && !normalised && integer) return cudaErrorInvalidFilterSetting;
  *texture = {};
  for (int axis = 0; axis < 3; ++axis)
    texture->addressMode[axis] = static_cast<CUaddress_mode>(desc.addressMode[axis]);
  texture->filterMode = static_cast<CUfilter_mode>(desc.filterMode);
  texture->flags = (normalised ? 0 : CU_TRSF_READ_AS_INTEGER) | (desc.normalizedCoords ? CU_TRSF_NORMALIZED_COORDINATES : 0)
                   | (desc.sRGB ? CU_TRSF_SRGB : 0) | (desc.disableTrilinearOptimization ? CU_TRSF_DISABLE_TRILINEAR_OPTIMIZATION : 0)
                   | (desc.seamlessCubemap ? CU_TRSF_SEAMLESS_CUBEMAP : 0);
  texture->maxAnisotropy = desc.maxAnisotropy;
  texture->mipmapFilterMode = static_cast<CUfilter_mode>(desc.mipmapFilterMode);
  texture->mipmapLevelBias = desc.mipmapLevelBias;
  texture->minMipmapLevelClamp = desc.minMipmapLevelClamp;
  texture->maxMipmapLevelClamp = desc.maxMipmapLevelClamp;
  std::copy(std::begin(desc.borderColor), std::end(desc.borderColor), texture->borderColor);
  return cudaSuccess;
}

void runtimeResource(const CUDA_RESOURCE_DESC &resource, cudaResourceDesc *desc) {
  *desc = {};
  desc->resType = static_cast<cudaResourceType>(resource.resType);
  switch (resource.resType) {
    case CU_RESOURCE_TYPE_ARRAY: desc->res.array.array = reinterpret_cast<cudaArray_t>(resource.res.array.hArray); break;
    case CU_RESOURCE_TYPE_MIPMAPPED_ARRAY:
      desc->res.mipmap.mipmap = reinterpret_cast<cudaMipmappedArray_t>(resource.res.mipmap.hMipmappedArray);
      break;
    case CU_RESOURCE_TYPE_LINEAR:
      desc->res.linear.devPtr = reinterpret_cast<void *>(resource.res.linear.devPtr);
      desc->res.linear.desc = channelDescOf(resource.res.linear.format, resource.res.linear.numChannels);
      desc->res.linear.sizeInBytes = resource.res.linear.sizeInBytes;
      break;
    case CU_RESOURCE_TYPE_PITCH2D:
      desc->res.pitch2D.devPtr = reinterpret_cast<void *>(resource.res.pitch2D.devPtr);
      desc->res.pitch2D.desc = channelDescOf(resource.res.pitch2D.format, resource.res.pitch2D.numChannels);
      desc->res.pitch2D.width = resource.res.pitch2D.width;
      desc->res.pitch2D.height = resource.res.pitch2D.height;
      desc->res.pitch2D.pitchInBytes = resource.res.pitch2D.pitchInBytes;
      break;
    default: break;
  }
}

void runtimeTexture(const CUDA_TEXTURE_DESC &texture, cudaTextureDesc *desc) {
  *desc = {};
  for (int axis = 0; axis < 3; ++axis)
    desc->addressMode[axis] = static_cast<cudaTextureAddressMode>(texture.addressMode[axis]);
  desc->filterMode = static_cast<cudaTextureFilterMode>(texture.filterMode);
  desc->readMode = (texture.flags & CU_TRSF_READ_AS_INTEGER) ? cudaReadModeElementType : cudaReadModeNormalizedFloat;
  desc->sRGB = (texture.flags & CU_TRSF_SRGB) != 0;
  std::copy(std::begin(texture.borderColor), std::end(texture.borderColor), desc->borderColor);
  desc->normalizedCoords = (texture.flags & CU_TRSF_NORMALIZED_COORDINATES) != 0;
  desc->maxAnisotropy = texture.maxAnisotropy;
  desc->mipmapFilterMode = static_cast<cudaTextureFilterMode>(texture.mipmapFilterMode);
  desc->mipmapLevelBias = texture.mipmapLevelBias;
  desc->minMipmapLevelClamp = texture.minMipmapLevelClamp;
  desc->maxMipmapLevelClamp = texture.maxMipmapLevelClamp;
  desc->disableTrilinearOptimization = (texture.flags & CU_TRSF_DISABLE_TRILINEAR_OPTIMIZATION) != 0;
  desc->seamlessCubemap = (texture.flags & CU_TRSF_SEAMLESS_CUBEMAP) != 0;
}

}} // namespace ::texture_objects
} // extern "C++"

CUresult cuTexObjectCreate(CUtexObject *handle, const CUDA_RESOURCE_DESC *resource, const CUDA_TEXTURE_DESC *texture,
                           const CUDA_RESOURCE_VIEW_DESC *view) {
  return texture_objects::create(gemstone::texture::Layout::Object::Texture, handle, resource, texture, view);
}

CUresult cuTexObjectDestroy(CUtexObject handle) { return texture_objects::destroy(gemstone::texture::Layout::Object::Texture, handle); }

CUresult cuTexObjectGetResourceDesc(CUDA_RESOURCE_DESC *resource, CUtexObject handle) {
  if (!resource) return CUDA_ERROR_INVALID_VALUE;
  return texture_objects::query(gemstone::texture::Layout::Object::Texture, handle, [&](const auto &slot) { *resource = slot.resource; });
}

CUresult cuTexObjectGetTextureDesc(CUDA_TEXTURE_DESC *texture, CUtexObject handle) {
  if (!texture) return CUDA_ERROR_INVALID_VALUE;
  return texture_objects::query(gemstone::texture::Layout::Object::Texture, handle, [&](const auto &slot) { *texture = slot.texture; });
}

CUresult cuTexObjectGetResourceViewDesc(CUDA_RESOURCE_VIEW_DESC *view, CUtexObject handle) {
  if (!view) return CUDA_ERROR_INVALID_VALUE;
  return texture_objects::query(gemstone::texture::Layout::Object::Texture, handle, [&](const auto &slot) { *view = slot.view; });
}

CUresult cuSurfObjectCreate(CUsurfObject *handle, const CUDA_RESOURCE_DESC *resource) {
  return texture_objects::create(gemstone::texture::Layout::Object::Surface, handle, resource, nullptr, nullptr);
}

CUresult cuSurfObjectDestroy(CUsurfObject handle) { return texture_objects::destroy(gemstone::texture::Layout::Object::Surface, handle); }

CUresult cuSurfObjectGetResourceDesc(CUDA_RESOURCE_DESC *resource, CUsurfObject handle) {
  if (!resource) return CUDA_ERROR_INVALID_VALUE;
  return texture_objects::query(gemstone::texture::Layout::Object::Surface, handle, [&](const auto &slot) { *resource = slot.resource; });
}

cudaError_t cudaCreateTextureObject(cudaTextureObject_t *handle, const cudaResourceDesc *resource, const cudaTextureDesc *texture,
                                    const cudaResourceViewDesc *view) {
  if (!handle || !resource) return cudaErrorInvalidValue;
  if (const auto status = ensureRuntimeContext(); status != CUDA_SUCCESS) return runtimeStatus(status);
  CUDA_RESOURCE_DESC driverResource;
  if (const auto status = texture_objects::driverResource(*resource, &driverResource); status != cudaSuccess) return status;
  if (!texture) return cudaErrorInvalidResourceHandle;
  CUDA_TEXTURE_DESC driverTexture;
  if (const auto status = texture_objects::driverTexture(*texture, driverResource, &driverTexture); status != cudaSuccess) return status;
  CUDA_RESOURCE_VIEW_DESC driverView{};
  if (view) {
    driverView.width = view->width;
    driverView.height = view->height;
    driverView.depth = view->depth;
    driverView.firstMipmapLevel = view->firstMipmapLevel;
    driverView.lastMipmapLevel = view->lastMipmapLevel;
    driverView.firstLayer = view->firstLayer;
    driverView.lastLayer = view->lastLayer;
    driverView.format = static_cast<CUresourceViewFormat>(view->format);
  }
  return runtimeStatus(texture_objects::create(gemstone::texture::Layout::Object::Texture, handle, &driverResource, &driverTexture,
                                               view ? &driverView : nullptr));
}

cudaError_t cudaDestroyTextureObject(cudaTextureObject_t handle) { return runtimeStatus(cuTexObjectDestroy(handle)); }

cudaError_t cudaGetTextureObjectResourceDesc(cudaResourceDesc *resource, cudaTextureObject_t handle) {
  if (!resource) return cudaErrorInvalidValue;
  CUDA_RESOURCE_DESC driver{};
  if (const auto status = cuTexObjectGetResourceDesc(&driver, handle); status != CUDA_SUCCESS) return runtimeStatus(status);
  texture_objects::runtimeResource(driver, resource);
  return cudaSuccess;
}

cudaError_t cudaGetTextureObjectTextureDesc(cudaTextureDesc *texture, cudaTextureObject_t handle) {
  if (!texture) return cudaErrorInvalidResourceHandle;
  CUDA_TEXTURE_DESC driver{};
  if (const auto status = cuTexObjectGetTextureDesc(&driver, handle); status != CUDA_SUCCESS) return runtimeStatus(status);
  texture_objects::runtimeTexture(driver, texture);
  return cudaSuccess;
}

cudaError_t cudaCreateSurfaceObject(cudaSurfaceObject_t *handle, const cudaResourceDesc *resource) {
  if (!handle || !resource || resource->resType != cudaResourceTypeArray) return cudaErrorInvalidValue;
  if (const auto status = ensureRuntimeContext(); status != CUDA_SUCCESS) return runtimeStatus(status);
  CUDA_RESOURCE_DESC driverResource;
  if (const auto status = texture_objects::driverResource(*resource, &driverResource); status != cudaSuccess) return status;
  return runtimeStatus(cuSurfObjectCreate(handle, &driverResource));
}

cudaError_t cudaDestroySurfaceObject(cudaSurfaceObject_t handle) { return runtimeStatus(cuSurfObjectDestroy(handle)); }

cudaError_t cudaGetSurfaceObjectResourceDesc(cudaResourceDesc *resource, cudaSurfaceObject_t handle) {
  if (!resource) return cudaErrorInvalidDevice;
  CUDA_RESOURCE_DESC driver{};
  if (const auto status = cuSurfObjectGetResourceDesc(&driver, handle); status != CUDA_SUCCESS) return runtimeStatus(status);
  texture_objects::runtimeResource(driver, resource);
  return cudaSuccess;
}

cudaError_t cudaGetChannelDesc(cudaChannelFormatDesc *desc, cudaArray_const_t array) {
  if (!desc) return cudaErrorInvalidValue;
  if (!array) return cudaErrorInvalidResourceHandle;
  const auto *entry = reinterpret_cast<const CudaArray *>(array);
  *desc = texture_objects::channelDescOf(entry->format, entry->channels);
  return cudaSuccess;
}

cudaError_t cudaMallocArray(cudaArray_t *array, const cudaChannelFormatDesc *desc, size_t width, size_t height, unsigned flags) {
  if (!array || !desc) return cudaErrorInvalidValue;
  const auto format = texture_objects::driverFormatOf(*desc);
  if (!format) return cudaErrorInvalidChannelDescriptor;
  if (flags == 0) {
    const CUDA_ARRAY_DESCRIPTOR driver{.Width = width, .Height = height, .Format = format->first, .NumChannels = format->second};
    return runtimeStatus(cuArrayCreate_v2(reinterpret_cast<CUarray *>(array), &driver));
  }
  const CUDA_ARRAY3D_DESCRIPTOR driver{
      .Width = width, .Height = height, .Depth = 0, .Format = format->first, .NumChannels = format->second, .Flags = flags};
  return runtimeStatus(cuArray3DCreate_v2(reinterpret_cast<CUarray *>(array), &driver));
}

cudaError_t cudaFreeArray(cudaArray_t array) { return runtimeStatus(cuArrayDestroy(reinterpret_cast<CUarray>(array))); }

cudaError_t cudaMalloc3DArray(cudaArray_t *array, const cudaChannelFormatDesc *desc, cudaExtent extent, unsigned int flags) {
  if (!array || !desc) return cudaErrorInvalidValue;
  const auto format = texture_objects::driverFormatOf(*desc);
  if (!format) return cudaErrorInvalidChannelDescriptor;
  const CUDA_ARRAY3D_DESCRIPTOR driver{.Width = extent.width,
                                       .Height = extent.height,
                                       .Depth = extent.depth,
                                       .Format = format->first,
                                       .NumChannels = format->second,
                                       .Flags = flags};
  return runtimeStatus(cuArray3DCreate_v2(reinterpret_cast<CUarray *>(array), &driver));
}

cudaError_t cudaMallocMipmappedArray(cudaMipmappedArray_t *mipmappedArray, const cudaChannelFormatDesc *desc, cudaExtent extent,
                                     unsigned int numLevels, unsigned int flags) {
  if (!mipmappedArray || !desc) return cudaErrorInvalidValue;
  const auto format = texture_objects::driverFormatOf(*desc);
  if (!format) return cudaErrorInvalidChannelDescriptor;
  const CUDA_ARRAY3D_DESCRIPTOR driver{.Width = extent.width,
                                       .Height = extent.height,
                                       .Depth = extent.depth,
                                       .Format = format->first,
                                       .NumChannels = format->second,
                                       .Flags = flags};
  return runtimeStatus(cuMipmappedArrayCreate(reinterpret_cast<CUmipmappedArray *>(mipmappedArray), &driver, numLevels));
}

cudaError_t cudaGetMipmappedArrayLevel(cudaArray_t *levelArray, cudaMipmappedArray_const_t mipmappedArray, unsigned int level) {
  if (!levelArray) return cudaErrorInvalidValue;
  return runtimeStatus(cuMipmappedArrayGetLevel(reinterpret_cast<CUarray *>(levelArray),
                                                reinterpret_cast<CUmipmappedArray>(gemstone::apiAddress(mipmappedArray)), level));
}

cudaError_t cudaFreeMipmappedArray(cudaMipmappedArray_t mipmappedArray) {
  return runtimeStatus(cuMipmappedArrayDestroy(reinterpret_cast<CUmipmappedArray>(mipmappedArray)));
}

CUresult cuModuleLoad(CUmodule *module, const char *fname) {
  if (!module || !fname) return CUDA_ERROR_INVALID_VALUE;
  std::ifstream file(fname, std::ios::binary | std::ios::ate);
  if (!file) return CUDA_ERROR_FILE_NOT_FOUND;
  const auto size = static_cast<std::streamsize>(file.tellg());
  if (size <= 0) return CUDA_ERROR_INVALID_IMAGE;
  std::vector<char> image(static_cast<size_t>(size) + 1);
  file.seekg(0);
  if (!file.read(image.data(), size)) return CUDA_ERROR_UNKNOWN;
  return loadModuleImage(module, image.data());
}

CUresult cuModuleLoadData(CUmodule *module, const void *image) { return loadModule(module, image, false); }

CUresult cuModuleLoadDataEx(CUmodule *module, const void *image, unsigned count, CUjit_option *options, void **values) {
  const auto status = loadModuleImage(module, image);
  std::string error;
  if (status != CUDA_SUCCESS && ptxText(image)) error = ptxTargetError(static_cast<const char *>(image)).value_or("");
  writeJitLog(options, values, count, CU_JIT_INFO_LOG_BUFFER, CU_JIT_INFO_LOG_BUFFER_SIZE_BYTES, {});
  writeJitLog(options, values, count, CU_JIT_ERROR_LOG_BUFFER, CU_JIT_ERROR_LOG_BUFFER_SIZE_BYTES, error);
  return status;
}

CUresult cuModuleLoadFatBinary(CUmodule *module, const void *image) { return loadModuleImage(module, image); }

CUresult cuModuleGetFunction(CUfunction *function, CUmodule module, const char *name) {
  try {
    if (!function || !name) return CUDA_ERROR_INVALID_VALUE;
    Module *owner = findModule(module);
    if (!owner) return CUDA_ERROR_INVALID_CONTEXT;
    if (const auto status = materialiseModule(module, *owner); status != CUDA_SUCCESS) return status;
    {
      const std::scoped_lock lock(stateMutex);
      const auto existing = functions | find_cref([owner, name](const auto &entry) {
                              return entry->module == owner && entry->name == name && !entry->device;
                            });
      if (existing) {
        *function = reinterpret_cast<CUfunction>(existing->get().get());
        return CUDA_SUCCESS;
      }
    }

    auto described = client->call(DescribeKernel{.program = ProgramId{static_cast<int64_t>(owner->program)}, .name = {name}});
    if (!described) {
      if (gemstone::traceEnabled("cuda"))
        std::fprintf(stderr, "Gemstone CUDA kernel lookup failed for %s: %s\n", name, described.error().detail.c_str());
      return failureStatus(described.error().kind, owner->encoding, CUDA_ERROR_NOT_FOUND);
    }

    auto entry = std::make_unique<Function>();
    entry->module = owner;
    entry->name = name;
    const auto &kernel = described.value();
    if (kernel.registerCount) entry->registerCount = kernel.registerCount->value;
    if (kernel.sharedSizeBytes) entry->sharedSizeBytes = kernel.sharedSizeBytes->value;
    if (kernel.constSizeBytes) entry->constSizeBytes = kernel.constSizeBytes->value;
    if (kernel.localSizeBytes) entry->localSizeBytes = kernel.localSizeBytes->value;
    if (kernel.maxThreadsPerWorkGroup)
      entry->maxThreadsPerBlock = std::min<int>(kernel.maxThreadsPerWorkGroup->value, device_limits::MaxThreadsPerBlock);
    entry->parameters = kernel.parameters;
    auto *const handle = reinterpret_cast<CUfunction>(entry.get());
    {
      const std::scoped_lock lock(stateMutex);
      functions.push_back(std::move(entry));
    }
    *function = handle;
    return CUDA_SUCCESS;
  } catch (...) {
    return CUDA_ERROR_UNKNOWN;
  }
}

namespace {

void rollbackGlobal(Module *owner, size_t regionIndex, size_t regionOffset, CUdeviceptr address, void *mirror) {
  if (mirror) {
    discardMirror(reinterpret_cast<uintptr_t>(mirror));
    return;
  }
  if (address == 0 || !owner) return;
  auto &region = owner->globalRegions[regionIndex];
  region.used = regionOffset;
  if (region.used != 0) return;
  (void)releaseAllocation(region.allocation);
  owner->globalRegions.erase(owner->globalRegions.begin() + static_cast<ptrdiff_t>(regionIndex));
}

extern "C++" CUresult unloadModule(CUmodule module) {
  try {
    Module *owner = findModule(module);
    if (!owner) return CUDA_ERROR_INVALID_VALUE;
    size_t imageBytes = 0;
    if (moduleImage(*owner, imageBytes))
      toolsNotify(ToolsModuleDomain, ToolsModuleUnloading, ToolsModuleUnloadingParams{.context = owner->context, .module = module});
    const bool uploaded = !owner->deferredImage && owner->loadError == CUDA_SUCCESS;
    if (uploaded && !client->call(UnloadProgram{ProgramId{static_cast<int64_t>(owner->program)}})) return CUDA_ERROR_UNKNOWN;

    std::unique_ptr<Module> removed;
    {
      const std::scoped_lock lock(stateMutex);
      std::erase_if(functions, [owner](const auto &entry) { return entry->module == owner; });
      if (const auto index = modules ^ index_where_maybe([owner](const auto &candidate) { return candidate.get() == owner; })) {
        removed = std::move(modules[*index]);
        modules.erase(modules.begin() + static_cast<ptrdiff_t>(*index));
      }
    }
    if (!removed) return CUDA_ERROR_INVALID_VALUE;

    untrackPointers([owner](const PointerMetadata &p) { return p.module == owner; });
    for (const auto &global : removed->globals)
      discardMirror(global->address);
    for (const auto &region : removed->globalRegions)
      (void)releaseAllocation(region.allocation);
    return CUDA_SUCCESS;
  } catch (...) {
    return CUDA_ERROR_UNKNOWN;
  }
}

} // namespace

CUresult moduleGlobal(CUdeviceptr *pointer, size_t *bytes, CUmodule module, const char *name,
                      const std::vector<PendingManagedGlobal> *managedGlobals) {
  CUdeviceptr address = 0;
  Module *owner = nullptr;
  void *managedHost = nullptr;
  size_t regionOffset = 0;
  size_t regionIndex = 0;
  try {
    if ((!pointer && !bytes) || !name) return CUDA_ERROR_INVALID_VALUE;
    owner = findModule(module);
    if (!owner) return CUDA_ERROR_INVALID_CONTEXT;
    if (const auto status = materialiseModule(module, *owner); status != CUDA_SUCCESS) return status;

    std::unique_lock lock(owner->mutex);
    const auto existing = owner->globals | find_cref([name](const auto &global) { return global->name == name; });
    if (existing) {
      if (pointer) *pointer = existing->get()->address;
      if (bytes) *bytes = existing->get()->size;
      return CUDA_SUCCESS;
    }

    auto described = client->call(DescribeGlobal{.program = ProgramId{static_cast<int64_t>(owner->program)}, .name = {name}});
    if (!described) {
      if (gemstone::traceEnabled("cuda"))
        std::fprintf(stderr, "Gemstone CUDA global %s is not described: %s\n", name, described.error().detail.c_str());
      return CUDA_ERROR_NOT_FOUND;
    }

    const auto &description = described.value();
    const auto size = static_cast<uint64_t>(description.size.value);
    if (description.alias) {
      const auto &alias = *description.alias;
      if (alias.name.value == name || alias.offset.value < 0) return CUDA_ERROR_INVALID_VALUE;
      const std::string canonicalName = alias.name.value;
      const auto offset = static_cast<uint64_t>(alias.offset.value);
      lock.unlock();

      CUdeviceptr canonicalAddress = 0;
      size_t canonicalSize = 0;
      if (const auto status = moduleGlobal(&canonicalAddress, &canonicalSize, module, canonicalName.c_str(), managedGlobals);
          status != CUDA_SUCCESS)
        return status;
      if (offset > canonicalSize || size > canonicalSize - offset || offset > std::numeric_limits<uint64_t>::max() - canonicalAddress)
        return CUDA_ERROR_INVALID_VALUE;

      if (pointer) *pointer = canonicalAddress + offset;
      if (bytes) *bytes = static_cast<size_t>(size);
      return CUDA_SUCCESS;
    }

    const auto &initial = description.initial;
    auto global = std::make_unique<Global>();
    global->name = name;

    const PendingManagedGlobal *managed = nullptr;
    if (managedGlobals)
      if (const auto found = *managedGlobals | find_cref([name](const auto &entry) { return std::strcmp(entry.name, name) == 0; }))
        managed = &found->get();
    void *const held = managed ? *managed->hostPointerAddress : nullptr;
    auto status = CUDA_SUCCESS;
    if (managed || declaredManaged(*owner, name)) {
      if (managed && managed->size > size) status = CUDA_ERROR_INVALID_VALUE;
      else if (!held) status = mirroredAllocate(&managedHost, static_cast<size_t>(size), false, 0, gemstone::MemoryOwnership::Program);
      address = reinterpret_cast<CUdeviceptr>(held ? held : managedHost);
      detachFromContext(address);
    } else {
      status = allocateGlobal(*owner, static_cast<size_t>(size), &address, &regionOffset, &regionIndex);
    }
    if (status == CUDA_SUCCESS && !held && !initial.empty()) status = cuMemcpyHtoD_v2(address, initial.data(), initial.size());

    const auto binding = status == CUDA_SUCCESS ? pointerBinding(address) : std::nullopt;
    const bool bound = binding
                       && client->call(BindProgramGlobal{.program = ProgramId{static_cast<int64_t>(owner->program)},
                                                         .name = {name},
                                                         .allocation = AllocationId{static_cast<int64_t>(binding->allocation)},
                                                         .offset = {static_cast<int64_t>(regionOffset)}});
    if (binding) invalidateBuilds(*owner);
    if (!bound) {
      rollbackGlobal(owner, regionIndex, regionOffset, address, managedHost);
      return status == CUDA_SUCCESS ? CUDA_ERROR_UNKNOWN : status;
    }

    global->address = address;
    global->size = static_cast<size_t>(size);
    global->registered = managed != nullptr;
    owner->globals.push_back(std::move(global));
    if (managed && !held) *managed->hostPointerAddress = managedHost;
    if (pointer) *pointer = address;
    if (bytes) *bytes = static_cast<size_t>(size);
    return CUDA_SUCCESS;
  } catch (...) {
    rollbackGlobal(owner, regionIndex, regionOffset, address, managedHost);
    return CUDA_ERROR_UNKNOWN;
  }
}

CUresult cuModuleGetGlobal_v2(CUdeviceptr *pointer, size_t *bytes, CUmodule module, const char *name) {
  return moduleGlobal(pointer, bytes, module, name, nullptr);
}

CUresult cuModuleGetGlobal(CUdeviceptr_v1 *pointer, unsigned *bytes, CUmodule module, const char *name) {
  if (!pointer) return CUDA_ERROR_INVALID_VALUE;
  CUdeviceptr address = 0;
  size_t size = 0;
  if (const auto status = cuModuleGetGlobal_v2(&address, &size, module, name); status != CUDA_SUCCESS) return status;
  if (address > UINT32_MAX || size > UINT32_MAX) return CUDA_ERROR_NOT_SUPPORTED;
  *pointer = static_cast<CUdeviceptr_v1>(address);
  if (bytes) *bytes = static_cast<unsigned>(size);
  return CUDA_SUCCESS;
}

CUresult cuModuleUnload(CUmodule module) {
  if (executionShuttingDown.load()) return CUDA_ERROR_DEINITIALIZED;
  if (const auto pending = waitCommands(); pending != CUDA_SUCCESS) return pending;
  return unloadModule(module);
}

CUresult cuModuleGetTexRef(CUtexref *reference, CUmodule module, const char *name) { return moduleReference(reference, module, name); }

CUresult cuModuleGetSurfRef(CUsurfref *reference, CUmodule module, const char *name) { return moduleReference(reference, module, name); }

CUresult cuModuleGetLoadingMode(CUmoduleLoadingMode *mode) {
  if (!mode) return CUDA_ERROR_INVALID_VALUE;
  *mode = CU_MODULE_EAGER_LOADING;
  return CUDA_SUCCESS;
}

CUresult cuLibraryLoadData(CUlibrary *library, const void *code, CUjit_option *, void **, unsigned, CUlibraryOption *, void **, unsigned) {
  if (!library) return CUDA_ERROR_INVALID_VALUE;
  CUmodule module = nullptr;
  const auto status = loadLibraryImage(&module, code);
  if (status == CUDA_SUCCESS) *library = reinterpret_cast<CUlibrary>(module);
  return status;
}

CUresult cuLibraryGetKernel(CUkernel *kernel, CUlibrary library, const char *name) {
  if (!kernel) return CUDA_ERROR_INVALID_VALUE;
  CUfunction function = nullptr;
  const auto status = cuModuleGetFunction(&function, reinterpret_cast<CUmodule>(library), name);
  if (status == CUDA_SUCCESS) *kernel = reinterpret_cast<CUkernel>(function);
  return status;
}

CUresult cuLibraryGetModule(CUmodule *module, CUlibrary library) {
  if (!module || !library) return CUDA_ERROR_INVALID_VALUE;
  auto *const handle = reinterpret_cast<CUmodule>(library);
  if (auto *const owner = findModule(handle))
    if (const auto status = materialiseModule(handle, *owner); status != CUDA_SUCCESS) return status;
  *module = handle;
  return CUDA_SUCCESS;
}

CUresult cuLibraryUnload(CUlibrary library) { return cuModuleUnload(reinterpret_cast<CUmodule>(library)); }

CUresult cuLibraryGetGlobal(CUdeviceptr *pointer, size_t *bytes, CUlibrary library, const char *name) {
  return cuModuleGetGlobal_v2(pointer, bytes, reinterpret_cast<CUmodule>(library), name);
}

// cuBLAS probes every library for managed globals while building its dispatch catalogue; a miss is an ordinary
// NOT_FOUND, whereas NOT_SUPPORTED aborts the catalogue with CUDA_ERROR_SYSTEM_DRIVER_MISMATCH.
CUresult cuLibraryGetManaged(CUdeviceptr *pointer, size_t *bytes, CUlibrary library, const char *name) {
  if (!pointer || !bytes || !name) return CUDA_ERROR_INVALID_VALUE;
  *pointer = 0;
  *bytes = 0;
  auto *const module = reinterpret_cast<CUmodule>(library);
  auto *const owner = findModule(module);
  if (!owner) return CUDA_ERROR_NOT_FOUND;
  if (const auto status = materialiseModule(module, *owner); status != CUDA_SUCCESS) return status;
  return declaredManaged(*owner, name) ? cuModuleGetGlobal_v2(pointer, bytes, module, name) : CUDA_ERROR_NOT_FOUND;
}

CUresult cuKernelGetFunction(CUfunction *function, CUkernel kernel) {
  if (!function || !kernel) return CUDA_ERROR_INVALID_VALUE;
  *function = reinterpret_cast<CUfunction>(kernel);
  return CUDA_SUCCESS;
}

CUresult cuKernelGetAttribute(int *value, CUfunction_attribute attribute, CUkernel kernel, CUdevice) {
  return cuFuncGetAttribute(value, attribute, reinterpret_cast<CUfunction>(kernel));
}

CUresult cuKernelSetAttribute(CUfunction_attribute attribute, int value, CUkernel kernel, CUdevice device) {
  if (!validDevice(device)) return CUDA_ERROR_INVALID_DEVICE;
  return cuFuncSetAttribute(reinterpret_cast<CUfunction>(kernel), attribute, value);
}

CUresult cuLinkCreate_v2(unsigned count, CUjit_option *options, void **values, CUlinkState *state) {
  if (!state) return CUDA_ERROR_INVALID_VALUE;
  auto *link = new (std::nothrow) LinkState;
  if (!link) return CUDA_ERROR_UNKNOWN;
  for (unsigned index = 0; index < count; ++index) {
    if (options[index] == CU_JIT_ERROR_LOG_BUFFER) link->errorLog = static_cast<char *>(values[index]);
    if (options[index] == CU_JIT_ERROR_LOG_BUFFER_SIZE_BYTES) link->errorLogCapacity = reinterpret_cast<size_t>(values[index]);
  }
  *state = reinterpret_cast<CUlinkState>(link);
  return CUDA_SUCCESS;
}

CUresult cuLinkAddData_v2(CUlinkState state, CUjitInputType type, void *data, size_t size, const char *, unsigned, CUjit_option *,
                          void **) {
  if (!state || !data) return CUDA_ERROR_INVALID_VALUE;
  auto *link = reinterpret_cast<LinkState *>(state);
  if (type == CU_JIT_INPUT_PTX) {
    if (size == 0 || size > MaximumImageSize) return CUDA_ERROR_INVALID_VALUE;
    const auto *source = static_cast<const char *>(data);
    const auto *end = static_cast<const char *>(std::memchr(source, '\0', size));
    const size_t sourceSize = end ? static_cast<size_t>(end - source) : size;
    if (sourceSize == 0) return CUDA_ERROR_INVALID_VALUE;
    if (const auto error = ptxTargetError({source, sourceSize})) {
      writeLog(link->errorLog, link->errorLogCapacity, *error);
      return CUDA_ERROR_INVALID_PTX;
    }
    if (!linkAppend(link, source, sourceSize)) return CUDA_ERROR_UNKNOWN;
    if (sassCodeRequired()) link->modules.emplace_back(source, sourceSize);
    return CUDA_SUCCESS;
  }
  if (type == CU_JIT_INPUT_OBJECT) {
    const auto *const object = static_cast<const char *>(data);
    if (size < sizeof(Elf64_Ehdr) || std::string_view(object, SELFMAG) != ELFMAG) return CUDA_ERROR_UNKNOWN;
    if (readNative<Elf64_Ehdr>(object).e_machine == EM_CUDA) return CUDA_SUCCESS;
  }
  const auto fatbin = parseFatbin(data);
  if (fatbin && noBinaryForDevice(*fatbin)) return CUDA_SUCCESS;
  if (const char *ptx = executablePtx(fatbin)) return linkAppend(link, ptx, std::strlen(ptx)) ? CUDA_SUCCESS : CUDA_ERROR_UNKNOWN;
  if (size == 0 || size > MaximumImageSize) return CUDA_ERROR_NOT_SUPPORTED;
  if (deviceChosen()) {
    const auto binary = fatbin ? deviceCubin(*fatbin) : std::vector<uint8_t>{};
    const auto *const bytes = fatbin ? binary.data() : static_cast<const uint8_t *>(data);
    const std::string_view cubin(reinterpret_cast<const char *>(bytes), fatbin ? binary.size() : size);
    if ((fatbin || type == CU_JIT_INPUT_CUBIN) && !linksOnDevice(cubin)) {
      link->noBinary = true;
      return CUDA_SUCCESS;
    }
  }
  return linkAppend(link, static_cast<const char *>(data), size) ? CUDA_SUCCESS : CUDA_ERROR_UNKNOWN;
}

CUresult cuLinkAddFile_v2(CUlinkState state, CUjitInputType type, const char *path, unsigned, CUjit_option *, void **) {
  if (!state || !path) return CUDA_ERROR_INVALID_VALUE;
  std::ifstream file(path, std::ios::binary | std::ios::ate);
  if (!file) return CUDA_ERROR_FILE_NOT_FOUND;
  const std::streamoff length = file.tellg();
  if (length < 0) return CUDA_ERROR_INVALID_VALUE;
  const auto size = static_cast<size_t>(length);
  if (size > MaximumImageSize) return CUDA_ERROR_INVALID_VALUE;
  std::vector<char> contents(size);
  file.seekg(0);
  if (!file.read(contents.data(), static_cast<std::streamsize>(contents.size()))) return CUDA_ERROR_UNKNOWN;
  return cuLinkAddData_v2(state, type, contents.data(), contents.size(), nullptr, 0, nullptr, nullptr);
}

CUresult cuLinkComplete(CUlinkState state, void **image, size_t *size) {
  if (!state || !image || !size) return CUDA_ERROR_INVALID_VALUE;
  auto *link = reinterpret_cast<LinkState *>(state);
  if (link->noBinary) return CUDA_ERROR_NO_BINARY_FOR_GPU;
  if (link->size == 0) {
    const auto empty = emptyPtx();
    if (!linkAppend(link, empty.data(), empty.size())) return CUDA_ERROR_UNKNOWN;
  }
  if (sassCodeRequired() && !link->modules.empty()) {
    if (link->cubin.empty())
      if (const auto status = compilePtx(link->modules, link->cubin); status != CUDA_SUCCESS) return status;
    *image = link->cubin.data();
    *size = link->cubin.size();
    return CUDA_SUCCESS;
  }
  *image = link->image.data();
  *size = link->size;
  return CUDA_SUCCESS;
}

CUresult cuLinkDestroy(CUlinkState state) {
  if (!state) return CUDA_ERROR_INVALID_VALUE;
  delete reinterpret_cast<LinkState *>(state);
  return CUDA_SUCCESS;
}

CUresult cuFuncGetParamCount(CUfunction function, size_t *count) {
  const auto *entry = findFunction(function);
  if (!entry || !count) return CUDA_ERROR_INVALID_VALUE;
  *count = entry->parameters.size();
  return CUDA_SUCCESS;
}

CUresult cuFuncGetParamInfo(CUfunction function, size_t index, size_t *offset, size_t *size) {
  const auto *entry = findFunction(function);
  if (!entry || index >= entry->parameters.size()) return CUDA_ERROR_INVALID_VALUE;
  const auto &parameter = entry->parameters[index];
  if (offset) *offset = static_cast<size_t>(parameter.offset.value);
  if (size) *size = static_cast<size_t>(parameter.width.value);
  return CUDA_SUCCESS;
}

CUresult cuFuncGetAttribute(int *value, CUfunction_attribute attribute, CUfunction function) {
  if (!value || !function) return CUDA_ERROR_INVALID_VALUE;
  switch (attribute) {
    case CU_FUNC_ATTRIBUTE_NUM_REGS: return functionField(function, &Function::registerCount, value);
    case CU_FUNC_ATTRIBUTE_MAX_THREADS_PER_BLOCK: return functionMaxThreads(function, value);
    case CU_FUNC_ATTRIBUTE_PTX_VERSION:
    case CU_FUNC_ATTRIBUTE_BINARY_VERSION: {
      const auto version = functionVersion(function);
      if (!version) return CUDA_ERROR_NOT_FOUND;
      *value = *version;
      return CUDA_SUCCESS;
    }
    case CU_FUNC_ATTRIBUTE_MAX_DYNAMIC_SHARED_SIZE_BYTES: {
      Function *entry = nullptr;
      if (const auto status = functionAttributeTarget(function, &entry); status != CUDA_SUCCESS) return status;
      *value = effectiveMaxDynamicShared(*entry);
      return CUDA_SUCCESS;
    }
    case CU_FUNC_ATTRIBUTE_SHARED_SIZE_BYTES: return functionField(function, &Function::sharedSizeBytes, value);
    case CU_FUNC_ATTRIBUTE_CONST_SIZE_BYTES: return functionField(function, &Function::constSizeBytes, value);
    case CU_FUNC_ATTRIBUTE_LOCAL_SIZE_BYTES: return functionField(function, &Function::localSizeBytes, value);
    case CU_FUNC_ATTRIBUTE_PREFERRED_SHARED_MEMORY_CARVEOUT: {
      Function *entry = nullptr;
      if (const auto status = functionAttributeTarget(function, &entry); status != CUDA_SUCCESS) return status;
      const std::scoped_lock lock{stateMutex};
      *value = entry->preferredCarveout.value_or(CU_SHAREDMEM_CARVEOUT_DEFAULT);
      return CUDA_SUCCESS;
    }
    case CU_FUNC_ATTRIBUTE_CACHE_MODE_CA:
    case CU_FUNC_ATTRIBUTE_CLUSTER_SIZE_MUST_BE_SET:
    case CU_FUNC_ATTRIBUTE_NON_PORTABLE_CLUSTER_SIZE_ALLOWED:
    case CU_FUNC_ATTRIBUTE_CLUSTER_SCHEDULING_POLICY_PREFERENCE:
    case CU_FUNC_ATTRIBUTE_DEVICE_NODE_UPDATE_SUPPORTED: *value = 0; return CUDA_SUCCESS;
    case CU_FUNC_ATTRIBUTE_REQUIRED_CLUSTER_WIDTH:
    case CU_FUNC_ATTRIBUTE_REQUIRED_CLUSTER_HEIGHT:
    case CU_FUNC_ATTRIBUTE_REQUIRED_CLUSTER_DEPTH: return functionClusterAttribute(function, attribute, value, false);
    default: return CUDA_ERROR_INVALID_VALUE;
  }
}

// Cluster dimensions affect execution; cache and scheduling preferences are advisory.
CUresult cuFuncSetAttribute(CUfunction function, CUfunction_attribute attribute, int value) {
  if (!function) return CUDA_ERROR_INVALID_VALUE;
  Function *entry = nullptr;
  if (const auto status = functionAttributeTarget(function, &entry); status != CUDA_SUCCESS) return status;
  return setFunctionAttribute(*entry, attribute, value);
}

CUresult cuFuncSetCacheConfig(CUfunction function, CUfunc_cache config) {
  if (!function) return CUDA_ERROR_INVALID_HANDLE;
  if (config != CU_FUNC_CACHE_PREFER_NONE && config != CU_FUNC_CACHE_PREFER_SHARED && config != CU_FUNC_CACHE_PREFER_L1
      && config != CU_FUNC_CACHE_PREFER_EQUAL)
    return CUDA_ERROR_INVALID_VALUE;
  return CUDA_SUCCESS;
}

CUresult cuKernelSetCacheConfig(CUkernel kernel, CUfunc_cache, CUdevice) { return kernel ? CUDA_SUCCESS : CUDA_ERROR_INVALID_VALUE; }

CUresult cuFuncSetSharedMemConfig(CUfunction function, CUsharedconfig) { return function ? CUDA_SUCCESS : CUDA_ERROR_INVALID_VALUE; }

CUresult occupancyActiveBlocks(int *blocks, CUfunction function, int blockSize, size_t dynamicSMemSize) {
  if (!blocks || blockSize <= 0) return CUDA_ERROR_INVALID_VALUE;
  const auto limits = activeTargetLimits();
  if (blockSize > limits.maxThreadsPerBlock) {
    *blocks = 0;
    return CUDA_SUCCESS;
  }
  int numRegs = 1;
  int staticShared = 0;
  if (function) {
    if (const auto status = cuFuncGetAttribute(&numRegs, CU_FUNC_ATTRIBUTE_NUM_REGS, function); status != CUDA_SUCCESS) return status;
    if (const auto status = cuFuncGetAttribute(&staticShared, CU_FUNC_ATTRIBUTE_SHARED_SIZE_BYTES, function); status != CUDA_SUCCESS)
      return status;
  }

  const int64_t subgroupSize = 32;
  const int64_t perWorkgroup = ((blockSize + subgroupSize) - 1) / subgroupSize;
  const int64_t bySubgroups = limits.maxWarpsPerMultiprocessor / perWorkgroup;
  const int64_t byWorkgroups = limits.maxBlocksPerMultiprocessor;

  int64_t byRegisters = std::numeric_limits<int64_t>::max();
  if (numRegs > 0) {
    const int64_t perSubgroup = registerAllocationPerSubgroup(limits, numRegs);
    const int64_t warpsAligned = (((perWorkgroup + limits.partitions) - 1) / limits.partitions) * limits.partitions;
    const bool tooMany =
        (perSubgroup * warpsAligned > limits.maxRegistersPerBlock) || (perSubgroup * perWorkgroup > limits.maxRegistersPerBlock);
    if (numRegs > limits.maxRegistersPerThread || tooMany) {
      byRegisters = 0;
    } else if (perSubgroup == 0) {
      byRegisters = std::numeric_limits<int64_t>::max();
    } else {
      byRegisters = (limits.partitionRegisters / perSubgroup) * limits.partitions / perWorkgroup;
    }
  }

  const int64_t totalShared = static_cast<int64_t>(staticShared) + static_cast<int64_t>(dynamicSMemSize);
  const int64_t reserved = limits.reservedSharedMemoryPerBlock;
  const int64_t allocated =
      ((((totalShared + reserved) + limits.sharedMemoryGranule) - 1) / limits.sharedMemoryGranule) * limits.sharedMemoryGranule;
  int64_t byShared = std::numeric_limits<int64_t>::max();
  if (allocated > limits.maxSharedMemoryPerBlock + reserved) {
    byShared = 0;
  } else if (allocated == 0) {
    byShared = std::numeric_limits<int64_t>::max();
  } else {
    byShared = limits.maxSharedMemoryPerMultiprocessor / allocated;
  }

  const int64_t active = std::min({bySubgroups, byWorkgroups, byRegisters, byShared});
  *blocks = static_cast<int>(std::max<int64_t>(0, active));
  return CUDA_SUCCESS;
}

CUresult cuOccupancyMaxActiveBlocksPerMultiprocessor(int *blocks, CUfunction function, int blockSize, size_t dynamicSMemSize) {
  if (!function || !blocks || blockSize <= 0) return CUDA_ERROR_INVALID_VALUE;
  return occupancyActiveBlocks(blocks, function, blockSize, dynamicSMemSize);
}

CUresult cuOccupancyMaxActiveBlocksPerMultiprocessorWithFlags(int *blocks, CUfunction function, int blockSize, size_t dynamicSMemSize,
                                                              unsigned) {
  if (!function || !blocks || blockSize <= 0) return CUDA_ERROR_INVALID_VALUE;
  return occupancyActiveBlocks(blocks, function, blockSize, dynamicSMemSize);
}

CUresult cuOccupancyAvailableDynamicSMemPerBlock(size_t *bytes, CUfunction function, int blocks, int blockSize) {
  if (!bytes || !function || blocks <= 0) return CUDA_ERROR_INVALID_VALUE;
  const auto limits = activeTargetLimits();
  if (blocks > limits.maxBlocksPerMultiprocessor) return CUDA_ERROR_INVALID_VALUE;
  int maximumBlocks = 0;
  if (occupancyActiveBlocks(&maximumBlocks, function, blockSize, 0) != CUDA_SUCCESS || blocks > maximumBlocks)
    return CUDA_ERROR_INVALID_VALUE;
  int staticBytes = 0;
  if (const auto status = cuFuncGetAttribute(&staticBytes, CU_FUNC_ATTRIBUTE_SHARED_SIZE_BYTES, function); status != CUDA_SUCCESS)
    return status;
  const int granule = limits.sharedMemoryGranule;
  const int perBlock = (limits.maxSharedMemoryPerMultiprocessor / blocks / granule * granule) - limits.reservedSharedMemoryPerBlock;
  *bytes = static_cast<size_t>(std::max(0, std::min(perBlock, limits.maxSharedMemoryPerBlock) - staticBytes));
  return CUDA_SUCCESS;
}

CUresult cuOccupancyMaxPotentialBlockSize(int *minGridSize, int *blockSize, CUfunction function,
                                          CUoccupancyB2DSize blockSizeToDynamicSMemSize, size_t dynamicSMemSize, int blockSizeLimit) {
  return cuOccupancyMaxPotentialBlockSizeWithFlags(minGridSize, blockSize, function, blockSizeToDynamicSMemSize, dynamicSMemSize,
                                                   blockSizeLimit, 0);
}

CUresult cuOccupancyMaxPotentialBlockSizeWithFlags(int *minGridSize, int *blockSize, CUfunction function,
                                                   CUoccupancyB2DSize blockSizeToDynamicSMemSize, size_t dynamicSMemSize,
                                                   int blockSizeLimit, unsigned) {
  if (!minGridSize || !blockSize || !function) return CUDA_ERROR_INVALID_VALUE;
  const auto limits = activeTargetLimits();
  const int limit = blockSizeLimit > 0 ? std::min(blockSizeLimit, limits.maxThreadsPerBlock) : limits.maxThreadsPerBlock;
  const int limitAligned = ((limit + 31) / 32) * 32;
  const int occupancyLimit = limits.maxWarpsPerMultiprocessor * 32;

  int maxBlockSize = 0;
  int numBlocks = 0;
  int maxOccupancy = 0;

  for (int blockSizeToTryAligned = limitAligned; blockSizeToTryAligned > 0; blockSizeToTryAligned -= 32) {
    const int blockSizeToTry = std::min(limit, blockSizeToTryAligned);
    const size_t dynamicSMem = blockSizeToDynamicSMemSize ? blockSizeToDynamicSMemSize(blockSizeToTry) : dynamicSMemSize;
    int activeBlocks = 0;
    if (occupancyActiveBlocks(&activeBlocks, function, blockSizeToTry, dynamicSMem) != CUDA_SUCCESS) return CUDA_ERROR_INVALID_VALUE;
    const int occupancyInThreads = blockSizeToTry * activeBlocks;
    if (occupancyInThreads > maxOccupancy) {
      maxBlockSize = blockSizeToTry;
      numBlocks = activeBlocks;
      maxOccupancy = occupancyInThreads;
    }
    if (occupancyLimit == maxOccupancy) break;
  }

  if (maxBlockSize == 0) {
    *minGridSize = 0;
    *blockSize = 0;
    return CUDA_ERROR_INVALID_VALUE;
  }

  *minGridSize = numBlocks * activeMultiprocessorCount();
  *blockSize = maxBlockSize;
  return CUDA_SUCCESS;
}

namespace {

CUresult requiredClusterDimensions(CUfunction function, std::array<uint32_t, 3> &required) {
  constexpr std::array attributes{CU_FUNC_ATTRIBUTE_REQUIRED_CLUSTER_WIDTH, CU_FUNC_ATTRIBUTE_REQUIRED_CLUSTER_HEIGHT,
                                  CU_FUNC_ATTRIBUTE_REQUIRED_CLUSTER_DEPTH};
  for (size_t axis = 0; axis < required.size(); ++axis) {
    int dimension = 0;
    if (const auto status = cuFuncGetAttribute(&dimension, attributes[axis], function); status != CUDA_SUCCESS) return status;
    required[axis] = static_cast<uint32_t>(dimension);
  }
  return CUDA_SUCCESS;
}

} // namespace

CUresult cuOccupancyMaxPotentialClusterSize(int *clusterSize, CUfunction function, const CUlaunchConfig *config) {
  if (!clusterSize || !function || !config) return CUDA_ERROR_INVALID_VALUE;
  const auto threads = static_cast<uint64_t>(config->blockDimX) * config->blockDimY * config->blockDimZ;
  const auto limits = activeTargetLimits();
  if (threads == 0 || std::cmp_greater(threads, limits.maxThreadsPerBlock)) return CUDA_ERROR_INVALID_VALUE;
  int blocks = 0;
  if (const auto status = occupancyActiveBlocks(&blocks, function, static_cast<int>(threads), config->sharedMemBytes);
      status != CUDA_SUCCESS)
    return status;
  if (blocks <= 0) {
    *clusterSize = 0;
    return CUDA_SUCCESS;
  }
  std::array<uint32_t, 3> required{};
  if (const auto status = requiredClusterDimensions(function, required); status != CUDA_SUCCESS) return status;
  const bool hasRequired = required ^ exists([](auto size) { return size != 0; });
  if (hasRequired) {
    *clusterSize = static_cast<int>(required[0] * required[1] * required[2]);
    return CUDA_SUCCESS;
  }
  const int maxPossible = std::min(8, blocks * activeMultiprocessorCount());
  *clusterSize = std::max(1, maxPossible);
  return CUDA_SUCCESS;
}

CUresult cuOccupancyMaxActiveClusters(int *clusters, CUfunction function, const CUlaunchConfig *config) {
  if (!clusters || !config || (config->numAttrs != 0 && !config->attrs) || config->blockDimX == 0 || config->blockDimY == 0
      || config->blockDimZ == 0 || config->blockDimX > device_limits::MaxBlockDimX || config->blockDimY > device_limits::MaxBlockDimY
      || config->blockDimZ > device_limits::MaxBlockDimZ)
    return CUDA_ERROR_INVALID_VALUE;
  const auto threads = static_cast<uint64_t>(config->blockDimX) * config->blockDimY * config->blockDimZ;
  const auto limits = activeTargetLimits();
  if (std::cmp_greater(threads, limits.maxThreadsPerBlock)) return CUDA_ERROR_INVALID_VALUE;
  std::array<uint32_t, 3> required{};
  if (const auto status = requiredClusterDimensions(function, required); status != CUDA_SUCCESS) return status;
  const bool hasRequired = required ^ exists([](auto size) { return size != 0; });
  std::optional<std::array<uint32_t, 3>> dimensions;
  if (hasRequired) dimensions = required;
  bool hasAttribute = false;
  for (unsigned index = 0; index < config->numAttrs; ++index) {
    const auto &attribute = config->attrs[index];
    if (attribute.id != CU_LAUNCH_ATTRIBUTE_CLUSTER_DIMENSION) continue;
    if (hasAttribute) return CUDA_ERROR_INVALID_VALUE;
    hasAttribute = true;
    const auto requested = clusterDimension(attribute);
    if (hasRequired && requested != required) return CUDA_ERROR_INVALID_CLUSTER_SIZE;
    dimensions = requested;
  }
  if (!dimensions) return CUDA_ERROR_INVALID_VALUE;
  if (!limits.clusterLaunch) return CUDA_ERROR_INVALID_CLUSTER_SIZE;
  const std::array grid{config->gridDimX, config->gridDimY, config->gridDimZ};
  for (size_t axis = 0; axis < grid.size(); ++axis)
    if (grid[axis] == 0 || (*dimensions)[axis] == 0 || grid[axis] % (*dimensions)[axis] != 0) return CUDA_ERROR_INVALID_CLUSTER_SIZE;
  const uint64_t volume = static_cast<uint64_t>((*dimensions)[0]) * (*dimensions)[1] * (*dimensions)[2];
  if (volume > 16) return CUDA_ERROR_INVALID_CLUSTER_SIZE;
  int blocks = 0;
  if (const auto status = occupancyActiveBlocks(&blocks, function, static_cast<int>(threads), config->sharedMemBytes);
      status != CUDA_SUCCESS)
    return status;
  *clusters = static_cast<int>(static_cast<uint64_t>(blocks) * activeMultiprocessorCount() / volume);
  return CUDA_SUCCESS;
}

namespace {
using ClusterShape = std::array<uint32_t, 3>;
// The non-portable cluster size limit that cudaFuncAttributeNonPortableClusterSizeAllowed unlocks.
constexpr uint64_t MaximumClusterSize = 16;

CUresult launchKernel(CUfunction function, unsigned gridX, unsigned gridY, unsigned gridZ, unsigned blockX, unsigned blockY,
                      unsigned blockZ, unsigned sharedMemoryBytes, CUstream stream, void **kernelParams, void **extra,
                      std::optional<ClusterShape> cluster, bool cooperative = false, std::any *parameters = nullptr) {
  try {
    if (const auto latched = stickyError.load(); latched != CUDA_SUCCESS) return latched;
    if (!function || (extra && kernelParams)) return CUDA_ERROR_INVALID_VALUE;
    if (gridX == 0 || gridY == 0 || gridZ == 0 || blockX == 0 || blockY == 0 || blockZ == 0
        || blockX > static_cast<unsigned>(device_limits::MaxBlockDimX) || blockY > static_cast<unsigned>(device_limits::MaxBlockDimY)
        || blockZ > static_cast<unsigned>(device_limits::MaxBlockDimZ) || gridY > static_cast<unsigned>(device_limits::MaxGridDimY)
        || gridZ > static_cast<unsigned>(device_limits::MaxGridDimZ)
        || static_cast<uint64_t>(blockX) * blockY * blockZ > static_cast<uint64_t>(device_limits::MaxThreadsPerBlock))
      return InvalidConfiguration;
    if (cooperative) {
      int residentPerMultiprocessor = 0;
      if (const auto status = occupancyMaxBlocks(&residentPerMultiprocessor, static_cast<int>(blockX * blockY * blockZ));
          status != CUDA_SUCCESS)
        return status;
      const auto resident = static_cast<uint64_t>(residentPerMultiprocessor) * deviceSpec().multiprocessors;
      if (static_cast<uint64_t>(gridX) * gridY * gridZ > resident) return CUDA_ERROR_COOPERATIVE_LAUNCH_TOO_LARGE;
    }
    const uint64_t globalX = static_cast<uint64_t>(gridX) * blockX;
    const uint64_t globalY = static_cast<uint64_t>(gridY) * blockY;
    const uint64_t globalZ = static_cast<uint64_t>(gridZ) * blockZ;
    constexpr auto maximumDimension = static_cast<uint64_t>(std::numeric_limits<int32_t>::max());
    constexpr auto maximumGlobal = static_cast<uint64_t>(std::numeric_limits<int64_t>::max());
    if (gridX > maximumDimension || gridY > maximumDimension || gridZ > maximumDimension || blockX > maximumDimension
        || blockY > maximumDimension || blockZ > maximumDimension || globalX > maximumGlobal || globalY > maximumGlobal
        || globalZ > maximumGlobal || sharedMemoryBytes > maximumDimension)
      return CUDA_ERROR_INVALID_VALUE;

    const auto [entry, required] = findLaunchFunction(function);
    if (!entry) return CUDA_ERROR_INVALID_VALUE;
    if (std::cmp_greater(sharedMemoryBytes, effectiveMaxDynamicShared(*entry))) return CUDA_ERROR_INVALID_VALUE;
    auto kept = keepKernelParameters(function, gridX, gridY, gridZ, blockX, blockY, blockZ, sharedMemoryBytes, kernelParams, extra);
    if (parameters) *parameters = kept;
    if (static_cast<uint64_t>(blockX) * blockY * blockZ > static_cast<uint64_t>(entry->maxThreadsPerBlock)) return CUDA_ERROR_INVALID_VALUE;
    const auto registerThreads = registerBlockLimit(activeTargetLimits(), entry->registerCount);
    if (static_cast<uint64_t>(blockX) * blockY * blockZ > static_cast<uint64_t>(registerThreads)) return CUDA_ERROR_LAUNCH_OUT_OF_RESOURCES;
    std::vector<void *> packedParameters;
    if (extra) {
      uint8_t *buffer = nullptr;
      size_t size = 0;
      bool hasBuffer = false;
      bool hasSize = false;
      for (size_t index = 0; extra[index] != CU_LAUNCH_PARAM_END; index += 2) {
        if (extra[index] == LaunchParamBufferPointer && !hasBuffer) {
          buffer = static_cast<uint8_t *>(extra[index + 1]);
          hasBuffer = true;
        } else if (extra[index] == LaunchParamBufferSize && !hasSize && extra[index + 1]) {
          std::memcpy(&size, extra[index + 1], sizeof(size));
          hasSize = true;
        } else {
          return CUDA_ERROR_INVALID_VALUE;
        }
      }
      if (size != 0 && !buffer) return CUDA_ERROR_INVALID_VALUE;
      packedParameters.reserve(entry->parameters.size());
      for (const auto &parameter : entry->parameters) {
        const auto offset = static_cast<size_t>(parameter.offset.value);
        const auto width = static_cast<size_t>(parameter.width.value);
        if (!buffer || offset > size || width > size - offset) return CUDA_ERROR_INVALID_VALUE;
        packedParameters.push_back(buffer + offset);
      }
      kernelParams = packedParameters.data();
    }
    if (!entry->parameters.empty() && !kernelParams) return CUDA_ERROR_INVALID_VALUE;

    std::vector<Argument> arguments;
    arguments.reserve(entry->parameters.size());
    if (systemPagingEnabled() && !client->call(EnableHostMemory{})) return CUDA_ERROR_UNKNOWN;
    for (size_t index = 0; index < entry->parameters.size(); ++index) {
      const auto &parameter = entry->parameters[index];
      const auto width = static_cast<uint32_t>(parameter.width.value);
      if (!kernelParams[index]) return CUDA_ERROR_INVALID_VALUE;
      CUdeviceptr pointer = 0;
      if (parameter.kind == ParameterKind::Allocation && width == sizeof(pointer))
        std::memcpy(&pointer, kernelParams[index], sizeof(pointer));
      const auto binding = parameter.kind == ParameterKind::Allocation ? pointerBinding(pointer) : std::nullopt;
      VirtualPointer virtualRange{};
      if (parameter.kind == ParameterKind::Allocation && width == sizeof(pointer) && pointer != 0 && !binding
          && virtualPointer(pointer, &virtualRange))
        return latchStatus(CUDA_ERROR_ILLEGAL_ADDRESS);
      if (width == sizeof(pointer) && binding) {
        arguments.emplace_back(ArgumentMemory{.region = AllocationId{static_cast<int64_t>(binding->allocation)},
                                              .offset = {static_cast<int64_t>(binding->offset)}});
      } else {
        const auto *bytes = static_cast<const uint8_t *>(kernelParams[index]);
        arguments.emplace_back(ArgumentScalar{std::vector<uint8_t>(bytes, bytes + width)});
      }
    }

    size_t stackBytes = 0;
    {
      std::scoped_lock const lock{contextMutex};
      stackBytes = std::clamp<size_t>(contextLimitsOf(entry->module->context).stackSize, 1, size_t{16} << 20);
    }
    auto launch = Launch{
        .program = ProgramId{static_cast<int64_t>(entry->module->program)},
        .kernelName = {entry->name},
        .groupSize =
            Dimensions{.x = {static_cast<int32_t>(blockX)}, .y = {static_cast<int32_t>(blockY)}, .z = {static_cast<int32_t>(blockZ)}},
        .groupCount =
            Dimensions{.x = {static_cast<int32_t>(gridX)}, .y = {static_cast<int32_t>(gridY)}, .z = {static_cast<int32_t>(gridZ)}},
        .globalSize = GlobalDimensions{.x = {static_cast<int64_t>(globalX)},
                                       .y = {static_cast<int64_t>(globalY)},
                                       .z = {static_cast<int64_t>(globalZ)}},
        .workDim = {3},
        .globalOffset = Coordinates{},
        .privateSegmentBytes = {static_cast<int32_t>(stackBytes)},
        .groupSegmentBytes = {static_cast<int32_t>(sharedMemoryBytes)},
        .arguments = std::move(arguments)};
    if (!cluster && required ^ exists([](int size) { return size != 0; }))
      cluster = ClusterShape{static_cast<uint32_t>(std::max(1, required[0])), static_cast<uint32_t>(std::max(1, required[1])),
                             static_cast<uint32_t>(std::max(1, required[2]))};
    launch.cooperative = cooperative;
    if (cluster) {
      const auto [x, y, z] = *cluster;
      if (gridX % x != 0 || gridY % y != 0 || gridZ % z != 0) return CUDA_ERROR_INVALID_CLUSTER_SIZE;
      launch.clusterSize = Dimensions{.x = {static_cast<int32_t>(x)}, .y = {static_cast<int32_t>(y)}, .z = {static_cast<int32_t>(z)}};
    }
    if (const auto status = deviceHeapFor(launch.deviceHeap); status != CUDA_SUCCESS) return status;
    launch.device = IntInterval0To15{static_cast<int32_t>(physicalDevice(std::max(contextDevice(entry->module->context), 0)))};
    if (const auto status = buildFunction(*entry); status != CUDA_SUCCESS) return status;
    const bool observed = !entry->module->cubin.empty() || !entry->module->ptxImage.empty();
    const bool instrumented = observed && toolsCallbackEnabled(ToolsLaunchDomain, ToolsLaunchBegin);
    const auto number = ++toolsLaunches;
    auto *const context = entry->module->context;
    auto *const module = reinterpret_cast<CUmodule>(entry->module);
    CUstream reported = stream ? stream : reinterpret_cast<CUstream>(&commands());
    const std::array<unsigned, 3> grid{gridX, gridY, gridZ};
    const std::array<unsigned, 3> block{blockX, blockY, blockZ};
    const ToolsLaunchTail tail{.gridXHigh = uint64_t{gridX} << 32,
                               .gridYZ = (uint64_t{gridZ} << 32) | gridY,
                               .gridXHighAgain = uint64_t{gridX} << 32,
                               .gridYZAgain = (uint64_t{gridZ} << 32) | gridY};
    ToolsLaunchRecord record{};
    std::array<uint64_t, 2> descriptorA{};
    uint64_t descriptorB = 0;
    if (observed) {
      fillLaunchRecord(record, number, grid, block, sharedMemoryBytes);
      descriptorB = reinterpret_cast<uint64_t>(&record);
      toolsNotify(ToolsLaunchDomain, ToolsLaunchBegin,
                  ToolsLaunchBeginParams{.context = context,
                                         .stream = reported,
                                         .module = module,
                                         .function = function,
                                         .grid = (uint64_t{gridY} << 32) | gridX,
                                         .block = (uint64_t{blockY} << 32) | blockX,
                                         .depths = (uint64_t{gridZ} << 32) | blockZ,
                                         .launch = number,
                                         .descriptorA = reinterpret_cast<uint64_t>(&descriptorA),
                                         .descriptorB = descriptorB,
                                         .tail = tail});
    }
    const bool began = observed && record.words[59] == ToolsLaunchRecordFlag;
    const auto queued = enqueueCommand(
        stream, Kind::Kernel,
        [launch = std::move(launch), encoding = entry->module->encoding, context, instrumented, began] -> int32_t {
          std::string error;
          CompletionResult result;
          const uint64_t executionStart = hostNanoseconds();
          const auto monotonicStart = std::chrono::steady_clock::now();
          const bool launched = launchAndCollect(launch, result, error);
          if (instrumented) {
            const auto elapsed =
                std::chrono::duration_cast<std::chrono::nanoseconds>(std::chrono::steady_clock::now() - monotonicStart).count();
            const uint64_t rawEnd = hostNanoseconds();
            const uint64_t executionEnd =
                rawEnd > executionStart ? rawEnd : executionStart + static_cast<uint64_t>(std::max<decltype(elapsed)>(elapsed, 1));
            recordLaunchTiming(context, executionStart, executionEnd, began);
          }
          if (launched) return CUDA_SUCCESS;
          if (result.failure == gemstone::execution::FailureKind::AssertionFailed
              || result.failure == gemstone::execution::FailureKind::TimedOut)
            std::fprintf(stderr, "%s\n", error.c_str());
          if (gemstone::traceEnabled("cuda")) std::fprintf(stderr, "Gemstone CUDA launch failed: %s\n", error.c_str());
          return latchStatus(failureStatus(result.failure, encoding, CUDA_ERROR_LAUNCH_FAILED));
        },
        std::move(kept));
    if (observed) {
      toolsNotify(ToolsLaunchDomain, ToolsLaunchEnd,
                  ToolsLaunchEndParams{.context = context,
                                       .stream = reported,
                                       .module = module,
                                       .function = function,
                                       .launch = number,
                                       .descriptorB = descriptorB,
                                       .launchAgain = number,
                                       .descriptorBAgain = descriptorB,
                                       .descriptorA = reinterpret_cast<uint64_t>(&descriptorA),
                                       .reserved10 = stream ? uint64_t{1} : uint64_t{0},
                                       .descriptorBAgain2 = descriptorB,
                                       .tail = tail});
    }
    return queued;
  } catch (...) {
    return CUDA_ERROR_UNKNOWN;
  }
}

} // namespace

CUresult cuLaunchKernel(CUfunction function, unsigned gridX, unsigned gridY, unsigned gridZ, unsigned blockX, unsigned blockY,
                        unsigned blockZ, unsigned sharedMemoryBytes, CUstream stream, void **kernelParams, void **extra) {
  return driverLaunchStatus(
      launchKernel(function, gridX, gridY, gridZ, blockX, blockY, blockZ, sharedMemoryBytes, stream, kernelParams, extra, std::nullopt));
}

CUresult cuLaunchKernel_ptsz(CUfunction function, unsigned gridX, unsigned gridY, unsigned gridZ, unsigned blockX, unsigned blockY,
                             unsigned blockZ, unsigned sharedMemoryBytes, CUstream stream, void **kernelParams, void **extra) {
  return driverLaunchStatus(
      launchKernel(function, gridX, gridY, gridZ, blockX, blockY, blockZ, sharedMemoryBytes, stream, kernelParams, extra, std::nullopt));
}

CUresult cuLaunchKernelEx(const CUlaunchConfig *config, CUfunction function, void **kernelParams, void **extra) {
  if (!config || (config->numAttrs != 0 && !config->attrs)) return CUDA_ERROR_INVALID_VALUE;
  std::optional<ClusterShape> cluster;
  bool cooperative = false;
  for (unsigned index = 0; index < config->numAttrs; ++index) {
    const auto &attribute = config->attrs[index];
    switch (attribute.id) {
      // A preferred shape is a scheduling hint over the required one, which the VM always honours.
      case CU_LAUNCH_ATTRIBUTE_PREFERRED_CLUSTER_DIMENSION: break;
      case CU_LAUNCH_ATTRIBUTE_CLUSTER_DIMENSION: {
        if (!activeTargetLimits().clusterLaunch) return CUDA_ERROR_INVALID_CLUSTER_SIZE;
        const auto [x, y, z] = clusterDimension(attribute);
        if (x == 0 || y == 0 || z == 0 || config->gridDimX % x != 0 || config->gridDimY % y != 0 || config->gridDimZ % z != 0)
          return CUDA_ERROR_INVALID_VALUE;
        if (static_cast<uint64_t>(x) * y * z > MaximumClusterSize) return CUDA_ERROR_INVALID_CLUSTER_SIZE;
        cluster = ClusterShape{x, y, z};
        break;
      }
      case CU_LAUNCH_ATTRIBUTE_COOPERATIVE: cooperative = attribute.value.cooperative != 0; break;
      case CU_LAUNCH_ATTRIBUTE_IGNORE:
      case CU_LAUNCH_ATTRIBUTE_ACCESS_POLICY_WINDOW:
      case CU_LAUNCH_ATTRIBUTE_CLUSTER_SCHEDULING_POLICY_PREFERENCE:
      case CU_LAUNCH_ATTRIBUTE_PROGRAMMATIC_STREAM_SERIALIZATION:
      case CU_LAUNCH_ATTRIBUTE_PRIORITY:
      case CU_LAUNCH_ATTRIBUTE_MEM_SYNC_DOMAIN_MAP:
      case CU_LAUNCH_ATTRIBUTE_MEM_SYNC_DOMAIN:
      case CU_LAUNCH_ATTRIBUTE_PREFERRED_SHARED_MEMORY_CARVEOUT:
        // Scheduling and cache hints preserve the interpreter's serial stream ordering.
        break;
      default: return CUDA_ERROR_NOT_SUPPORTED;
    }
  }
  return driverLaunchStatus(launchKernel(function, config->gridDimX, config->gridDimY, config->gridDimZ, config->blockDimX,
                                         config->blockDimY, config->blockDimZ, config->sharedMemBytes, config->hStream, kernelParams, extra,
                                         cluster, cooperative));
}

CUresult cuLaunchCooperativeKernel(CUfunction function, unsigned gridX, unsigned gridY, unsigned gridZ, unsigned blockX, unsigned blockY,
                                   unsigned blockZ, unsigned sharedMemoryBytes, CUstream stream, void **kernelParams) {
  return driverLaunchStatus(launchKernel(function, gridX, gridY, gridZ, blockX, blockY, blockZ, sharedMemoryBytes, stream, kernelParams,
                                         nullptr, std::nullopt, true));
}

CUresult cuTensorMapEncodeTiled(CUtensorMap *tensorMap, CUtensorMapDataType tensorDataType, cuuint32_t tensorRank, void *globalAddress,
                                const cuuint64_t *globalDim, const cuuint64_t *globalStrides, const cuuint32_t *boxDim,
                                const cuuint32_t *elementStrides, CUtensorMapInterleave interleave, CUtensorMapSwizzle swizzle,
                                CUtensorMapL2promotion l2Promotion, CUtensorMapFloatOOBfill oobFill) {
  if (!boxDim) return CUDA_ERROR_INVALID_VALUE;
  tensor_map::Element element{};
  tensor_map::Swizzle layout{};
  const tensor_map::Common common{.type = tensorDataType,
                                  .rank = tensorRank,
                                  .address = globalAddress,
                                  .dimensions = globalDim,
                                  .strides = globalStrides,
                                  .traversal = elementStrides,
                                  .interleave = interleave,
                                  .swizzle = swizzle,
                                  .promotion = l2Promotion,
                                  .fill = oobFill};
  if (const auto status = tensor_map::encodeCommon(tensorMap, common, 1, tensor_map::Mode::Tile, element, layout); status != CUDA_SUCCESS)
    return status;
  for (cuuint32_t index = 0; index < tensorRank; ++index)
    if (boxDim[index] == 0 || boxDim[index] > 256) return CUDA_ERROR_INVALID_VALUE;
  if (element.padded() && boxDim[0] != 128) return CUDA_ERROR_INVALID_VALUE;
  const uint64_t inner = element.shared(boxDim[0]);
  if (interleave == CU_TENSOR_MAP_INTERLEAVE_NONE && (inner % 16 != 0 || (layout.span != 0 && inner > layout.span)))
    return CUDA_ERROR_INVALID_VALUE;
  auto *bytes = reinterpret_cast<uint8_t *>(tensorMap);
  uint32_t lower = 0;
  for (cuuint32_t index = 1; index < tensorRank; ++index)
    lower |= (boxDim[index] - 1) << ((index - 1) * 8);
  tensor_map::put32(bytes, 0x34, tensor_map::get32(bytes, 0x34) | ((boxDim[0] - 1) << 24));
  tensor_map::put32(bytes, 0x38, lower);
  return CUDA_SUCCESS;
}

namespace {
// Corners are signed and narrow as the rank grows: 16, 8 and 5 bits for 3D, 4D and 5D maps.
int cornerBits(uint32_t rank) {
  if (rank == 3) return 16;
  if (rank == 4) return 8;
  return 5;
}

CUresult encodeColumns(CUtensorMap *tensorMap, const tensor_map::Common &common, tensor_map::Mode mode, const int *lower, const int *upper,
                       cuuint32_t channelsPerPixel, cuuint32_t pixelsPerColumn) {
  tensor_map::Element element{};
  tensor_map::Swizzle layout{};
  if (const auto status = tensor_map::encodeCommon(tensorMap, common, 3, mode, element, layout); status != CUDA_SUCCESS) return status;
  const int bits = cornerBits(common.rank);
  const int spatial = mode == tensor_map::Mode::Im2col ? static_cast<int>(common.rank) - 2 : 1;
  for (int index = 0; index < spatial; ++index)
    if (lower[index] < -(1 << (bits - 1)) || lower[index] >= (1 << (bits - 1)) || upper[index] < -(1 << (bits - 1))
        || upper[index] >= (1 << (bits - 1)))
      return CUDA_ERROR_INVALID_VALUE;
  const uint64_t inner = element.shared(channelsPerPixel);
  if (channelsPerPixel == 0 || channelsPerPixel > 256 || pixelsPerColumn == 0 || pixelsPerColumn > 1024 || inner % 16 != 0
      || (layout.span != 0 && inner > layout.span) || (element.padded() && channelsPerPixel != 128)
      || channelsPerPixel % element.values != 0)
    return CUDA_ERROR_INVALID_VALUE;
  auto *bytes = reinterpret_cast<uint8_t *>(tensorMap);
  tensor_map::put32(bytes, 0x48, channelsPerPixel);
  tensor_map::put32(bytes, 0x4c, pixelsPerColumn);
  for (int index = 0; index < spatial; ++index) {
    tensor_map::put32(bytes, 0x50 + (index * 4), static_cast<uint32_t>(lower[index]));
    tensor_map::put32(bytes, 0x5c + (index * 4), static_cast<uint32_t>(upper[index]));
  }
  return CUDA_SUCCESS;
}
} // namespace

CUresult cuTensorMapEncodeIm2col(CUtensorMap *tensorMap, CUtensorMapDataType tensorDataType, cuuint32_t tensorRank, void *globalAddress,
                                 const cuuint64_t *globalDim, const cuuint64_t *globalStrides, const int *pixelBoxLowerCorner,
                                 const int *pixelBoxUpperCorner, cuuint32_t channelsPerPixel, cuuint32_t pixelsPerColumn,
                                 const cuuint32_t *elementStrides, CUtensorMapInterleave interleave, CUtensorMapSwizzle swizzle,
                                 CUtensorMapL2promotion l2Promotion, CUtensorMapFloatOOBfill oobFill) {
  if (!pixelBoxLowerCorner || !pixelBoxUpperCorner) return CUDA_ERROR_INVALID_VALUE;
  const tensor_map::Common common{.type = tensorDataType,
                                  .rank = tensorRank,
                                  .address = globalAddress,
                                  .dimensions = globalDim,
                                  .strides = globalStrides,
                                  .traversal = elementStrides,
                                  .interleave = interleave,
                                  .swizzle = swizzle,
                                  .promotion = l2Promotion,
                                  .fill = oobFill};
  return encodeColumns(tensorMap, common, tensor_map::Mode::Im2col, pixelBoxLowerCorner, pixelBoxUpperCorner, channelsPerPixel,
                       pixelsPerColumn);
}

CUresult cuTensorMapEncodeIm2colWide(CUtensorMap *tensorMap, CUtensorMapDataType tensorDataType, cuuint32_t tensorRank, void *globalAddress,
                                     const cuuint64_t *globalDim, const cuuint64_t *globalStrides, int pixelBoxLowerCornerWidth,
                                     int pixelBoxUpperCornerWidth, cuuint32_t channelsPerPixel, cuuint32_t pixelsPerColumn,
                                     const cuuint32_t *elementStrides, CUtensorMapInterleave interleave, CUtensorMapIm2ColWideMode mode,
                                     CUtensorMapSwizzle swizzle, CUtensorMapL2promotion l2Promotion, CUtensorMapFloatOOBfill oobFill) {
  if (mode > CU_TENSOR_MAP_IM2COL_WIDE_MODE_W128) return CUDA_ERROR_INVALID_VALUE;
  const tensor_map::Common common{.type = tensorDataType,
                                  .rank = tensorRank,
                                  .address = globalAddress,
                                  .dimensions = globalDim,
                                  .strides = globalStrides,
                                  .traversal = elementStrides,
                                  .interleave = interleave,
                                  .swizzle = swizzle,
                                  .promotion = l2Promotion,
                                  .fill = oobFill};
  return encodeColumns(tensorMap, common,
                       mode == CU_TENSOR_MAP_IM2COL_WIDE_MODE_W128 ? tensor_map::Mode::Im2colWide128 : tensor_map::Mode::Im2colWide,
                       &pixelBoxLowerCornerWidth, &pixelBoxUpperCornerWidth, channelsPerPixel, pixelsPerColumn);
}

CUresult cuTensorMapReplaceAddress(CUtensorMap *tensorMap, void *globalAddress) {
  if (!tensorMap || reinterpret_cast<uintptr_t>(tensorMap) % 64 != 0 || !globalAddress) return CUDA_ERROR_INVALID_VALUE;
  const auto address = reinterpret_cast<uint64_t>(globalAddress);
  const auto interleave = (tensor_map::get32(reinterpret_cast<const uint8_t *>(tensorMap), 8) >> tensor_map::InterleaveShift) & 3;
  if (address % (interleave == CU_TENSOR_MAP_INTERLEAVE_32B ? 32 : 16) != 0) return CUDA_ERROR_INVALID_VALUE;
  std::memcpy(tensorMap, &address, sizeof(address));
  return CUDA_SUCCESS;
}

CUresult cuLaunchHostFunc(CUstream stream, CUhostFn callback, void *userData) {
  if (!callback) return CUDA_ERROR_INVALID_VALUE;
  if (const auto status = liveContext(CUDA_ERROR_INVALID_VALUE); status != CUDA_SUCCESS) return status;
  return enqueueCommand(stream, Kind::Host, [=] {
    callback(userData);
    return CUDA_SUCCESS;
  });
}

CUresult cuLaunchHostFunc_v2(CUstream stream, CUhostFn callback, void *userData, unsigned) {
  return cuLaunchHostFunc(stream, callback, userData);
}

CUresult cuStreamAddCallback(CUstream stream, CUstreamCallback callback, void *userData, unsigned flags) {
  if (flags != 0 || !callback) return CUDA_ERROR_INVALID_VALUE;
  if (const auto status = liveContext(CUDA_ERROR_INVALID_VALUE); status != CUDA_SUCCESS) return status;
  if (captures.capturing(stream)) return CUDA_ERROR_STREAM_CAPTURE_UNSUPPORTED;
  return enqueueCommand(stream, Kind::Host, [=] {
    callback(stream, CUDA_SUCCESS, userData);
    return CUDA_SUCCESS;
  });
}

CUresult cuStreamCreate(CUstream *stream, unsigned flags) {
  if (const auto status = liveContext(CUDA_SUCCESS); status != CUDA_SUCCESS) return status;
  if (!stream) return CUDA_ERROR_INVALID_VALUE;
  auto *const created = static_cast<CUstream>(createStreamIn(activeContext(), (flags & CU_STREAM_NON_BLOCKING) != 0));
  registerStream(created, 0);
  *stream = created;
  return CUDA_SUCCESS;
}

CUresult cuStreamCreateWithPriority(CUstream *stream, unsigned flags, int priority) {
  if (const auto status = liveContext(CUDA_SUCCESS); status != CUDA_SUCCESS) return status;
  if (!stream) return CUDA_ERROR_INVALID_VALUE;
  auto *const created = static_cast<CUstream>(createStreamIn(activeContext(), (flags & CU_STREAM_NON_BLOCKING) != 0));
  registerStream(created, priority);
  *stream = created;
  return CUDA_SUCCESS;
}

CUresult cuStreamGetPriority(CUstream stream, int *priority) {
  if (!priority) return CUDA_ERROR_INVALID_VALUE;
  if (executionShuttingDown.load()) return CUDA_ERROR_DEINITIALIZED;
  if (const auto status = liveContext(CUDA_ERROR_INVALID_CONTEXT); status != CUDA_SUCCESS) return status;
  if (stream == nullptr || stream == CU_STREAM_LEGACY || stream == CU_STREAM_PER_THREAD) {
    *priority = 0;
    return CUDA_SUCCESS;
  }
  std::scoped_lock const lock{streamContextMutex};
  const auto found = streamContexts.find(stream);
  if (found == streamContexts.end() || found->second.destroyed) return CUDA_ERROR_INVALID_HANDLE;
  *priority = found->second.priority;
  return CUDA_SUCCESS;
}

// Pending work of a created stream completes after the call. Handles this queue did not create are drained like any
// stream but leave the registry untouched.
CUresult cuStreamDestroy_v2(CUstream stream) {
  if (const auto status = liveContext(CUDA_SUCCESS); status != CUDA_SUCCESS) return status;
  if (!stream) return CUDA_ERROR_INVALID_HANDLE;
  if (const auto dropped = droppedStream(stream)) return *dropped;
  const auto work = commands().snapshot(stream);
  const bool unfinished = !commands().ready(work);
  const bool owned = commands().destroyStream(stream);
  if (owned) synchronisePools([key = poolStreamKey(stream)](const PoolBlock &block) { return block.stream == key; });
  const auto status = owned && unfinished ? CUDA_SUCCESS : queueStatus(commands().wait(work));
  std::scoped_lock const lock{streamContextMutex};
  const auto found = streamContexts.find(stream);
  if (found == streamContexts.end()) return status;
  if (unfinished) found->second.destroyed = true;
  else streamContexts.erase(found);
  return status;
}

CUresult cuStreamSynchronize(CUstream stream) {
  const auto observed = unlessCaptureObserved({stream});
  return observed == CUDA_SUCCESS ? drainStream(stream) : observed;
}

CUresult cuStreamQuery(CUstream stream) {
  if (const auto status = unlessCaptureObserved({stream}); status != CUDA_SUCCESS) return status;
  if (const auto status = liveContext(CUDA_SUCCESS); status != CUDA_SUCCESS) return status;
  if (const auto dropped = droppedStream(stream)) return *dropped;
  return queueStatus(commands().query(commands().snapshot(stream), CUDA_ERROR_NOT_READY));
}

CUresult cuStreamAttachMemAsync(CUstream stream, CUdeviceptr, size_t, unsigned int flags) {
  if (flags != CU_MEM_ATTACH_GLOBAL && flags != CU_MEM_ATTACH_HOST && flags != CU_MEM_ATTACH_SINGLE) return CUDA_ERROR_INVALID_VALUE;
  if (const auto status = liveContext(CUDA_ERROR_INVALID_CONTEXT); status != CUDA_SUCCESS) return status;
  return enqueueCommand(stream, Kind::Empty, [] { return CUDA_SUCCESS; });
}

CUresult cuProfilerStart() { return CUDA_SUCCESS; }

CUresult cuProfilerStop() { return CUDA_SUCCESS; }

} // extern "C"

namespace {

gemstone::graph::Graph *graphOf(CUgraph graph) { return reinterpret_cast<gemstone::graph::Graph *>(graph); }

gemstone::graph::Exec *execOf(CUgraphExec exec) { return reinterpret_cast<gemstone::graph::Exec *>(exec); }

struct ConditionalExtension {
  std::shared_ptr<CUgraph[]> graphs;
  CUcontext context = nullptr;
};

struct ConditionalHandleState {
  CUdeviceptr address = 0;
  CUgraph graph = nullptr;
  CUcontext context = nullptr;
  unsigned defaultLaunchValue = 0;
  unsigned flags = 0;
  bool attached = false;
  ConditionalHandleState() = default;
  ConditionalHandleState(const ConditionalHandleState &) = delete;
  ConditionalHandleState &operator=(const ConditionalHandleState &) = delete;
  ConditionalHandleState(ConditionalHandleState &&) = delete;
  ConditionalHandleState &operator=(ConditionalHandleState &&) = delete;
  ~ConditionalHandleState() noexcept {
    try {
      if (address) (void)releaseDeviceMemory(address);
    } catch (...) {
      std::terminate();
    }
  }
};

std::mutex conditionalStateMutex;
std::map<CUgraphConditionalHandle, std::shared_ptr<ConditionalHandleState>> conditionalStates;

const char *graphNodeKind(Kind kind) {
  switch (kind) {
    case Kind::Kernel: return "kernel";
    case Kind::Memcpy: return "memcpy";
    case Kind::Memset: return "memset";
    case Kind::Host: return "host";
    case Kind::Empty: return "empty";
    case Kind::Work: return "work";
    case Kind::MemAlloc: return "memalloc";
    case Kind::MemFree: return "memfree";
    case Kind::EventRecord: return "eventrecord";
    case Kind::Conditional: return "conditional";
  }
  return "empty";
}

std::string debugDotLabel(const gemstone::graph::Node &node, bool verbose) {
  std::string kind = graphNodeKind(node.kind);
  const auto *kernel = std::any_cast<std::shared_ptr<KernelNodeParameters>>(&node.parameters);
  if (!kernel) return kind;
  const auto &params = (*kernel)->params;
  const auto *function = findFunction(params.func);
  std::string name = function ? function->name : kind;
  if (!verbose) return name;
  const auto dims = [](unsigned x, unsigned y, unsigned z) {
    return std::to_string(x) + "," + std::to_string(y) + "," + std::to_string(z);
  };
  return kind + "\\n" + name + "\\n<<<" + dims(params.gridDimX, params.gridDimY, params.gridDimZ) + " | "
         + dims(params.blockDimX, params.blockDimY, params.blockDimZ) + " | " + std::to_string(params.sharedMemBytes) + ">>>";
}

CUresult addNode(CUgraph graph, CUgraphNode *node, Kind kind, const CUgraphNode *dependencies, size_t count, gemstone::graph::Work work,
                 std::any parameters = {}) {
  return graphResult(gemstone::graph::add(graphOf(graph), node, kind, dependencies, count, std::move(work), std::move(parameters)));
}

bool validDependencies(CUgraph graph, const CUgraphNode *dependencies, size_t count) {
  std::set<gemstone::graph::Node *> seen;
  for (size_t index = 0; index < count; ++index) {
    auto *const node = reinterpret_cast<gemstone::graph::Node *>(dependencies[index]);
    if (!node || !graphOf(graph)->owns(node) || !seen.insert(node).second) return false;
  }
  return true;
}

std::shared_ptr<GraphMemoryAllocation> reusableAllocation(gemstone::graph::Graph *graph, const CUgraphNode *dependencies, size_t count,
                                                          uint64_t span) {
  std::set<const gemstone::graph::Node *> visited;
  std::vector<const gemstone::graph::Node *> pending;
  pending.reserve(count);
  for (size_t index = 0; index < count; ++index)
    pending.push_back(reinterpret_cast<const gemstone::graph::Node *>(dependencies[index]));
  while (!pending.empty()) {
    const auto *node = pending.back();
    pending.pop_back();
    if (!node || !graph->owns(node) || !visited.insert(node).second) continue;
    if (node->kind == Kind::MemFree) {
      const auto *parameters = std::any_cast<std::shared_ptr<MemFreeNodeParameters>>(&node->parameters);
      if (parameters && *parameters && (*parameters)->allocation->span == span && !(*parameters)->allocation->addressHandedOver)
        return (*parameters)->allocation;
    }
    pending.insert(pending.end(), node->dependencies.begin(), node->dependencies.end());
  }
  return nullptr;
}

CUresult recordKernel(const CUDA_KERNEL_NODE_PARAMS &params, gemstone::graph::Work &work, std::any *parameters = nullptr) {
  CUfunction function = params.func;
  if (!function && params.kern)
    if (const auto status = cuKernelGetFunction(&function, params.kern); status != CUDA_SUCCESS) return status;
  gemstone::graph::Recording const recording(work);
  return launchKernel(function, params.gridDimX, params.gridDimY, params.gridDimZ, params.blockDimX, params.blockDimY, params.blockDimZ,
                      params.sharedMemBytes, nullptr, params.kernelParams, params.extra, std::nullopt, false, parameters);
}

CUresult captureInfo(CUstream stream, CUstreamCaptureStatus *status, cuuint64_t *id, CUgraph *graph, const CUgraphNode **dependencies,
                     const CUgraphEdgeData **edgeData, size_t *count) {
  if (!status) return CUDA_ERROR_INVALID_VALUE;
  if (executionShuttingDown.load()) return CUDA_ERROR_DEINITIALIZED;
  if (const auto status = liveContext(CUDA_ERROR_INVALID_CONTEXT); status != CUDA_SUCCESS) return status;
  if ((stream == nullptr || stream == CU_STREAM_LEGACY) && captures.implicitlyCapturing()) return CUDA_ERROR_STREAM_CAPTURE_IMPLICIT;
  const auto capture = captures.info(stream);
  if (!capture) {
    *status = CU_STREAM_CAPTURE_STATUS_NONE;
    return CUDA_SUCCESS;
  }
  *status = capture->invalidated ? CU_STREAM_CAPTURE_STATUS_INVALIDATED : CU_STREAM_CAPTURE_STATUS_ACTIVE;
  if (id) *id = capture->id;
  if (graph) *graph = reinterpret_cast<CUgraph>(capture->graph);
  if (edgeData) *edgeData = nullptr;
  if (dependencies || count) {
    thread_local std::vector<CUgraphNode> frontier;
    frontier.clear();
    for (auto *node : capture->frontier)
      frontier.push_back(reinterpret_cast<CUgraphNode>(node));
    if (dependencies) *dependencies = frontier.data();
    if (count) *count = frontier.size();
  }
  return CUDA_SUCCESS;
}

struct DeviceProperties12 {
  char name[256];
  cudaUUID_t uuid;
  char luid[8];
  unsigned int luidDeviceNodeMask;
  size_t totalGlobalMem;
  size_t sharedMemPerBlock;
  int regsPerBlock;
  int warpSize;
  size_t memPitch;
  int maxThreadsPerBlock;
  int maxThreadsDim[3];
  int maxGridSize[3];
  int clockRate;
  size_t totalConstMem;
  int major;
  int minor;
  size_t textureAlignment;
  size_t texturePitchAlignment;
  int deviceOverlap;
  int multiProcessorCount;
  int kernelExecTimeoutEnabled;
  int integrated;
  int canMapHostMemory;
  int computeMode;
  int maxTexture1D;
  int maxTexture1DMipmap;
  int maxTexture1DLinear;
  int maxTexture2D[2];
  int maxTexture2DMipmap[2];
  int maxTexture2DLinear[3];
  int maxTexture2DGather[2];
  int maxTexture3D[3];
  int maxTexture3DAlt[3];
  int maxTextureCubemap;
  int maxTexture1DLayered[2];
  int maxTexture2DLayered[3];
  int maxTextureCubemapLayered[2];
  int maxSurface1D;
  int maxSurface2D[2];
  int maxSurface3D[3];
  int maxSurface1DLayered[2];
  int maxSurface2DLayered[3];
  int maxSurfaceCubemap;
  int maxSurfaceCubemapLayered[2];
  size_t surfaceAlignment;
  int concurrentKernels;
  int eccEnabled;
  int pciBusID;
  int pciDeviceID;
  int pciDomainID;
  int tccDriver;
  int asyncEngineCount;
  int unifiedAddressing;
  int memoryClockRate;
  int memoryBusWidth;
  int l2CacheSize;
  int persistingL2CacheMaxSize;
  int maxThreadsPerMultiProcessor;
  int streamPrioritiesSupported;
  int globalL1CacheSupported;
  int localL1CacheSupported;
  size_t sharedMemPerMultiprocessor;
  int regsPerMultiprocessor;
  int managedMemory;
  int isMultiGpuBoard;
  int multiGpuBoardGroupID;
  int hostNativeAtomicSupported;
  int singleToDoublePrecisionPerfRatio;
  int pageableMemoryAccess;
  int concurrentManagedAccess;
  int computePreemptionSupported;
  int canUseHostPointerForRegisteredMem;
  int cooperativeLaunch;
  int cooperativeMultiDeviceLaunch;
  size_t sharedMemPerBlockOptin;
  int pageableMemoryAccessUsesHostPageTables;
  int directManagedMemAccessFromHost;
  int maxBlocksPerMultiProcessor;
  int accessPolicyMaxWindowSize;
  size_t reservedSharedMemPerBlock;
  int hostRegisterSupported;
  int sparseCudaArraySupported;
  int hostRegisterReadOnlySupported;
  int timelineSemaphoreInteropSupported;
  int memoryPoolsSupported;
  int gpuDirectRDMASupported;
  unsigned int gpuDirectRDMAFlushWritesOptions;
  int gpuDirectRDMAWritesOrdering;
  unsigned int memoryPoolSupportedHandleTypes;
  int deferredMappingCudaArraySupported;
  int ipcEventSupported;
  int clusterLaunch;
  int unifiedFunctionPointers;
  int reserved[63];
};
static_assert(sizeof(DeviceProperties12) == 1032);
static_assert(offsetof(DeviceProperties12, maxThreadsPerMultiProcessor) == 624);
static_assert(offsetof(DeviceProperties12, hostRegisterSupported) == 728);

DeviceProperties12 legacyDeviceProperties12(const cudaDeviceProp &filled) {
  const auto spec = deviceSpec();
  DeviceProperties12 legacy{};
  std::memcpy(legacy.name, filled.name, sizeof legacy.name);
  legacy.uuid = filled.uuid;
  std::memcpy(legacy.luid, filled.luid, sizeof legacy.luid);
  legacy.luidDeviceNodeMask = filled.luidDeviceNodeMask;
  legacy.totalGlobalMem = filled.totalGlobalMem;
  legacy.sharedMemPerBlock = filled.sharedMemPerBlock;
  legacy.regsPerBlock = filled.regsPerBlock;
  legacy.warpSize = filled.warpSize;
  legacy.memPitch = filled.memPitch;
  legacy.maxThreadsPerBlock = filled.maxThreadsPerBlock;
  std::copy(filled.maxThreadsDim, filled.maxThreadsDim + 3, legacy.maxThreadsDim);
  std::copy(filled.maxGridSize, filled.maxGridSize + 3, legacy.maxGridSize);
  legacy.clockRate = spec.clockRateKhz;
  legacy.totalConstMem = filled.totalConstMem;
  legacy.major = filled.major;
  legacy.minor = filled.minor;
  legacy.textureAlignment = filled.textureAlignment;
  legacy.texturePitchAlignment = filled.texturePitchAlignment;
  legacy.deviceOverlap = 1;
  legacy.multiProcessorCount = filled.multiProcessorCount;
  legacy.kernelExecTimeoutEnabled = 0;
  legacy.integrated = filled.integrated;
  legacy.canMapHostMemory = filled.canMapHostMemory;
  legacy.computeMode = 0;
  legacy.maxTexture1D = filled.maxTexture1D;
  legacy.maxTexture1DMipmap = filled.maxTexture1DMipmap;
  legacy.maxTexture1DLinear = device_limits::MaxTexture1DLinearWidth;
  std::copy(filled.maxTexture2D, filled.maxTexture2D + 2, legacy.maxTexture2D);
  std::copy(filled.maxTexture2DMipmap, filled.maxTexture2DMipmap + 2, legacy.maxTexture2DMipmap);
  std::copy(filled.maxTexture2DLinear, filled.maxTexture2DLinear + 3, legacy.maxTexture2DLinear);
  std::copy(filled.maxTexture2DGather, filled.maxTexture2DGather + 2, legacy.maxTexture2DGather);
  std::copy(filled.maxTexture3D, filled.maxTexture3D + 3, legacy.maxTexture3D);
  std::copy(filled.maxTexture3DAlt, filled.maxTexture3DAlt + 3, legacy.maxTexture3DAlt);
  legacy.maxTextureCubemap = filled.maxTextureCubemap;
  std::copy(filled.maxTexture1DLayered, filled.maxTexture1DLayered + 2, legacy.maxTexture1DLayered);
  std::copy(filled.maxTexture2DLayered, filled.maxTexture2DLayered + 3, legacy.maxTexture2DLayered);
  std::copy(filled.maxTextureCubemapLayered, filled.maxTextureCubemapLayered + 2, legacy.maxTextureCubemapLayered);
  legacy.maxSurface1D = filled.maxSurface1D;
  std::copy(filled.maxSurface2D, filled.maxSurface2D + 2, legacy.maxSurface2D);
  std::copy(filled.maxSurface3D, filled.maxSurface3D + 3, legacy.maxSurface3D);
  std::copy(filled.maxSurface1DLayered, filled.maxSurface1DLayered + 2, legacy.maxSurface1DLayered);
  std::copy(filled.maxSurface2DLayered, filled.maxSurface2DLayered + 3, legacy.maxSurface2DLayered);
  legacy.maxSurfaceCubemap = filled.maxSurfaceCubemap;
  std::copy(filled.maxSurfaceCubemapLayered, filled.maxSurfaceCubemapLayered + 2, legacy.maxSurfaceCubemapLayered);
  legacy.surfaceAlignment = filled.surfaceAlignment;
  legacy.concurrentKernels = filled.concurrentKernels;
  legacy.eccEnabled = filled.ECCEnabled;
  legacy.pciBusID = filled.pciBusID;
  legacy.pciDeviceID = filled.pciDeviceID;
  legacy.pciDomainID = filled.pciDomainID;
  legacy.tccDriver = filled.tccDriver;
  legacy.asyncEngineCount = filled.asyncEngineCount;
  legacy.unifiedAddressing = filled.unifiedAddressing;
  legacy.memoryClockRate = spec.memoryClockRateKhz;
  legacy.memoryBusWidth = filled.memoryBusWidth;
  legacy.l2CacheSize = filled.l2CacheSize;
  legacy.persistingL2CacheMaxSize = filled.persistingL2CacheMaxSize;
  legacy.maxThreadsPerMultiProcessor = filled.maxThreadsPerMultiProcessor;
  legacy.streamPrioritiesSupported = filled.streamPrioritiesSupported;
  legacy.globalL1CacheSupported = filled.globalL1CacheSupported;
  legacy.localL1CacheSupported = filled.localL1CacheSupported;
  legacy.sharedMemPerMultiprocessor = filled.sharedMemPerMultiprocessor;
  legacy.regsPerMultiprocessor = filled.regsPerMultiprocessor;
  legacy.managedMemory = filled.managedMemory;
  legacy.isMultiGpuBoard = filled.isMultiGpuBoard;
  legacy.multiGpuBoardGroupID = filled.multiGpuBoardGroupID;
  legacy.hostNativeAtomicSupported = filled.hostNativeAtomicSupported;
  legacy.singleToDoublePrecisionPerfRatio = device_limits::SingleToDoublePrecisionPerfRatio;
  legacy.pageableMemoryAccess = filled.pageableMemoryAccess;
  legacy.concurrentManagedAccess = filled.concurrentManagedAccess;
  legacy.computePreemptionSupported = filled.computePreemptionSupported;
  legacy.canUseHostPointerForRegisteredMem = filled.canUseHostPointerForRegisteredMem;
  legacy.cooperativeLaunch = filled.cooperativeLaunch;
  legacy.cooperativeMultiDeviceLaunch = 0;
  legacy.sharedMemPerBlockOptin = filled.sharedMemPerBlockOptin;
  legacy.pageableMemoryAccessUsesHostPageTables = filled.pageableMemoryAccessUsesHostPageTables;
  legacy.directManagedMemAccessFromHost = filled.directManagedMemAccessFromHost;
  legacy.maxBlocksPerMultiProcessor = filled.maxBlocksPerMultiProcessor;
  legacy.accessPolicyMaxWindowSize = filled.accessPolicyMaxWindowSize;
  legacy.reservedSharedMemPerBlock = filled.reservedSharedMemPerBlock;
  legacy.hostRegisterSupported = filled.hostRegisterSupported;
  legacy.sparseCudaArraySupported = filled.sparseCudaArraySupported;
  legacy.hostRegisterReadOnlySupported = filled.hostRegisterReadOnlySupported;
  legacy.timelineSemaphoreInteropSupported = filled.timelineSemaphoreInteropSupported;
  legacy.memoryPoolsSupported = filled.memoryPoolsSupported;
  legacy.gpuDirectRDMASupported = filled.gpuDirectRDMASupported;
  legacy.gpuDirectRDMAFlushWritesOptions = filled.gpuDirectRDMAFlushWritesOptions;
  legacy.gpuDirectRDMAWritesOrdering = filled.gpuDirectRDMAWritesOrdering;
  legacy.memoryPoolSupportedHandleTypes = filled.memoryPoolSupportedHandleTypes;
  legacy.deferredMappingCudaArraySupported = filled.deferredMappingCudaArraySupported;
  legacy.ipcEventSupported = filled.ipcEventSupported;
  legacy.clusterLaunch = filled.clusterLaunch;
  legacy.unifiedFunctionPointers = filled.unifiedFunctionPointers;
  return legacy;
}

} // namespace

extern "C" {

CUresult cuStreamBeginCapture_v2(CUstream stream, CUstreamCaptureMode mode) {
  if (!stream || stream == CU_STREAM_LEGACY || stream == CU_STREAM_PER_THREAD) return CUDA_ERROR_STREAM_CAPTURE_UNSUPPORTED;
  if (mode != CU_STREAM_CAPTURE_MODE_GLOBAL && mode != CU_STREAM_CAPTURE_MODE_THREAD_LOCAL && mode != CU_STREAM_CAPTURE_MODE_RELAXED)
    return CUDA_ERROR_INVALID_VALUE;
  if (executionShuttingDown.load()) return CUDA_ERROR_DEINITIALIZED;
  if (const auto status = liveContext(CUDA_ERROR_INVALID_CONTEXT); status != CUDA_SUCCESS) return status;
  return graphResult(captures.begin(stream, static_cast<gemstone::graph::CaptureMode>(mode), !commands().isNonBlocking(stream)));
}

CUresult cuStreamBeginCaptureToGraph(CUstream stream, CUgraph graph, const CUgraphNode *dependencies, const CUgraphEdgeData *edgeData,
                                     size_t count, CUstreamCaptureMode mode) {
  if (!stream || stream == CU_STREAM_LEGACY || stream == CU_STREAM_PER_THREAD || !graph) return CUDA_ERROR_INVALID_VALUE;
  if (mode != CU_STREAM_CAPTURE_MODE_GLOBAL && mode != CU_STREAM_CAPTURE_MODE_THREAD_LOCAL && mode != CU_STREAM_CAPTURE_MODE_RELAXED)
    return CUDA_ERROR_INVALID_VALUE;
  if (edgeData) return CUDA_ERROR_NOT_SUPPORTED;
  if (count && !dependencies) return CUDA_ERROR_INVALID_VALUE;
  if (executionShuttingDown.load()) return CUDA_ERROR_DEINITIALIZED;
  if (const auto status = liveContext(CUDA_ERROR_INVALID_CONTEXT); status != CUDA_SUCCESS) return status;
  return graphResult(captures.begin(stream, static_cast<gemstone::graph::CaptureMode>(mode), !commands().isNonBlocking(stream),
                                    graphOf(graph), reinterpret_cast<gemstone::graph::Node *const *>(dependencies), count));
}

CUresult cuStreamUpdateCaptureDependencies_v2(CUstream stream, CUgraphNode *dependencies, const CUgraphEdgeData *edgeData, size_t count,
                                              unsigned flags) {
  if (!stream) return CUDA_ERROR_INVALID_VALUE;
  if (flags != 0 && flags != 1) return CUDA_ERROR_INVALID_VALUE;
  if (count && !dependencies) return CUDA_ERROR_INVALID_VALUE;
  if (edgeData) return CUDA_ERROR_NOT_SUPPORTED;
  if (executionShuttingDown.load()) return CUDA_ERROR_DEINITIALIZED;
  if (const auto status = liveContext(CUDA_ERROR_INVALID_CONTEXT); status != CUDA_SUCCESS) return status;
  const auto outcome =
      captures.updateDependencies(stream, reinterpret_cast<gemstone::graph::Node *const *>(dependencies), count, flags == 1);
  return graphResult(outcome.value_or(Outcome::NotCapturing));
}

CUresult cuThreadExchangeStreamCaptureMode(CUstreamCaptureMode *mode) {
  if (!mode) return CUDA_ERROR_INVALID_VALUE;
  std::swap(threadCaptureMode, *mode);
  return CUDA_SUCCESS;
}

CUresult cuStreamEndCapture(CUstream stream, CUgraph *graph) {
  gemstone::graph::Graph *captured = nullptr;
  if (const auto outcome = captures.end(stream, captured); outcome != Outcome::Ok) return graphResult(outcome);
  if (graph) *graph = reinterpret_cast<CUgraph>(captured);
  return CUDA_SUCCESS;
}

CUresult cuGraphCreate(CUgraph *graph, unsigned flags) {
  if (!graph || flags != 0) return CUDA_ERROR_INVALID_VALUE;
  *graph = reinterpret_cast<CUgraph>(std::make_unique<gemstone::graph::Graph>().release());
  return CUDA_SUCCESS;
}

CUresult cuGraphDestroy(CUgraph graph) {
  if (!graph) return CUDA_ERROR_INVALID_VALUE;
  {
    std::scoped_lock const lock{graphMemoryMutex};
    std::erase_if(graphExecOwners, [&](const auto &entry) { return entry.first == graph; });
  }
  userObjects().releaseHolder(graph);
  delete reinterpret_cast<gemstone::graph::Graph *>(graph);
  return CUDA_SUCCESS;
}

CUresult cuGraphAddKernelNode_v2(CUgraphNode *node, CUgraph graph, const CUgraphNode *dependencies, size_t count,
                                 const CUDA_KERNEL_NODE_PARAMS *params) {
  if (!params) return CUDA_ERROR_INVALID_VALUE;
  gemstone::graph::Work work;
  std::any parameters;
  if (const auto status = recordKernel(*params, work, &parameters); status != CUDA_SUCCESS) return status;
  return addNode(graph, node, Kind::Kernel, dependencies, count, std::move(work), std::move(parameters));
}

CUresult cuGraphAddMemcpyNode(CUgraphNode *node, CUgraph graph, const CUgraphNode *dependencies, size_t count, const CUDA_MEMCPY3D *copy,
                              CUcontext) {
  if (!copy) return CUDA_ERROR_INVALID_VALUE;
  return addNode(graph, node, Kind::Memcpy, dependencies, count, [volume = volumeCopy(*copy)] { return copyVolume(volume); });
}

CUresult cuGraphAddMemsetNode(CUgraphNode *node, CUgraph graph, const CUgraphNode *dependencies, size_t count,
                              const CUDA_MEMSET_NODE_PARAMS *params, CUcontext) {
  if (!params) return CUDA_ERROR_INVALID_VALUE;
  const auto destination = params->dst;
  const auto value = params->value;
  const auto width = params->width;
  const auto height = params->height;
  const auto pitch = height == 1 ? width * params->elementSize : params->pitch;
  gemstone::graph::Work work;
  switch (params->elementSize) {
    case 1: work = [=] { return cuMemsetD2D8_v2(destination, pitch, static_cast<unsigned char>(value), width, height); }; break;
    case 2: work = [=] { return cuMemsetD2D16_v2(destination, pitch, static_cast<unsigned short>(value), width, height); }; break;
    case 4: work = [=] { return cuMemsetD2D32_v2(destination, pitch, value, width, height); }; break;
    default: return CUDA_ERROR_INVALID_VALUE;
  }
  return addNode(graph, node, Kind::Memset, dependencies, count, std::move(work));
}

CUresult cuGraphAddHostNode(CUgraphNode *node, CUgraph graph, const CUgraphNode *dependencies, size_t count,
                            const CUDA_HOST_NODE_PARAMS *params) {
  if (!params || !params->fn) return CUDA_ERROR_INVALID_VALUE;
  return addNode(graph, node, Kind::Host, dependencies, count, [fn = params->fn, userData = params->userData] {
    fn(userData);
    return CUDA_SUCCESS;
  });
}

CUresult cuGraphAddEmptyNode(CUgraphNode *node, CUgraph graph, const CUgraphNode *dependencies, size_t count) {
  return addNode(graph, node, Kind::Empty, dependencies, count, [] { return CUDA_SUCCESS; });
}

CUresult cuGraphAddDependencies_v2(CUgraph graph, const CUgraphNode *from, const CUgraphNode *to, const CUgraphEdgeData *edgeData,
                                   size_t count) {
  if (edgeData) return CUDA_ERROR_NOT_SUPPORTED;
  return graphResult(gemstone::graph::connect(graphOf(graph), from, to, count));
}

CUresult cuGraphGetNodes(CUgraph graph, CUgraphNode *nodes, size_t *count) {
  if (!graph) return CUDA_ERROR_INVALID_VALUE;
  return graphResult(gemstone::graph::list(*graphOf(graph), nodes, count, false));
}

CUresult cuGraphGetRootNodes(CUgraph graph, CUgraphNode *nodes, size_t *count) {
  if (!graph) return CUDA_ERROR_INVALID_VALUE;
  return graphResult(gemstone::graph::list(*graphOf(graph), nodes, count, true));
}

CUresult cuGraphNodeGetType(CUgraphNode node, CUgraphNodeType *type) {
  if (!node || !type) return CUDA_ERROR_INVALID_VALUE;
  switch (reinterpret_cast<gemstone::graph::Node *>(node)->kind) {
    case Kind::Kernel: *type = CU_GRAPH_NODE_TYPE_KERNEL; break;
    case Kind::Memcpy: *type = CU_GRAPH_NODE_TYPE_MEMCPY; break;
    case Kind::Memset: *type = CU_GRAPH_NODE_TYPE_MEMSET; break;
    case Kind::Host: *type = CU_GRAPH_NODE_TYPE_HOST; break;
    case Kind::Empty: *type = CU_GRAPH_NODE_TYPE_EMPTY; break;
    case Kind::Work: return CUDA_ERROR_NOT_SUPPORTED;
    case Kind::MemAlloc: *type = CU_GRAPH_NODE_TYPE_MEM_ALLOC; break;
    case Kind::MemFree: *type = CU_GRAPH_NODE_TYPE_MEM_FREE; break;
    case Kind::EventRecord: *type = CU_GRAPH_NODE_TYPE_EVENT_RECORD; break;
    case Kind::Conditional: *type = CU_GRAPH_NODE_TYPE_CONDITIONAL; break;
  }
  return CUDA_SUCCESS;
}

CUresult cuGraphConditionalHandleCreate(CUgraphConditionalHandle *handle, CUgraph graph, CUcontext context, unsigned defaultLaunchValue,
                                        unsigned flags) {
  if (!handle || !graph) return CUDA_ERROR_INVALID_VALUE;
  if (!context || !contextIsLive(context)) return CUDA_ERROR_INVALID_CONTEXT;
  if (flags != 0 && flags != CU_GRAPH_COND_ASSIGN_DEFAULT) return CUDA_ERROR_INVALID_VALUE;
  CUdeviceptr address = 0;
  if (const auto status = allocate(&address, sizeof(uint32_t), nullptr); status != CUDA_SUCCESS) return status;
  const auto binding = pointerBinding(address);
  if (!binding) {
    (void)releaseDeviceMemory(address);
    return CUDA_ERROR_INVALID_VALUE;
  }
  uint32_t initial = 0;
  if (const auto status = upload(*binding, &initial, sizeof(initial)); status != CUDA_SUCCESS) {
    (void)releaseDeviceMemory(address);
    return status;
  }
  const auto state = std::make_shared<ConditionalHandleState>();
  state->address = address;
  state->graph = graph;
  state->context = context;
  state->defaultLaunchValue = defaultLaunchValue;
  state->flags = flags;
  const auto token = static_cast<CUgraphConditionalHandle>(address);
  {
    std::scoped_lock const lock{conditionalStateMutex};
    conditionalStates[token] = state;
  }
  graphOf(graph)->cleanup.emplace_back([token] {
    std::scoped_lock const lock{conditionalStateMutex};
    conditionalStates.erase(token);
  });
  *handle = token;
  return CUDA_SUCCESS;
}

CUresult cuGraphNodeGetParams(CUgraphNode node, CUgraphNodeParams *params) {
  if (!node || !params) return CUDA_ERROR_INVALID_VALUE;
  const auto *target = reinterpret_cast<gemstone::graph::Node *>(node);
  if (target->kind != Kind::Conditional) return CUDA_ERROR_NOT_SUPPORTED;
  const auto *conditional = std::any_cast<std::shared_ptr<gemstone::graph::Conditional>>(&target->parameters);
  if (!conditional || !*conditional) return CUDA_ERROR_INVALID_VALUE;
  const auto *extension = std::any_cast<std::shared_ptr<ConditionalExtension>>(&(*conditional)->extension);
  if (!extension || !*extension) return CUDA_ERROR_INVALID_VALUE;
  std::memset(params, 0, sizeof(*params));
  params->type = CU_GRAPH_NODE_TYPE_CONDITIONAL;
  params->conditional.handle = (*conditional)->handle;
  switch ((*conditional)->type) {
    case gemstone::graph::ConditionalType::If: params->conditional.type = CU_GRAPH_COND_TYPE_IF; break;
    case gemstone::graph::ConditionalType::While: params->conditional.type = CU_GRAPH_COND_TYPE_WHILE; break;
    case gemstone::graph::ConditionalType::Switch: params->conditional.type = CU_GRAPH_COND_TYPE_SWITCH; break;
  }
  params->conditional.size = static_cast<unsigned>((*conditional)->bodies.size());
  params->conditional.phGraph_out = (*extension)->graphs.get();
  params->conditional.ctx = (*extension)->context;
  return CUDA_SUCCESS;
}

CUresult cuGraphAddNode_v2(CUgraphNode *node, CUgraph graph, const CUgraphNode *dependencies, const CUgraphEdgeData *edgeData, size_t count,
                           CUgraphNodeParams *params) {
  if (!node || !graph || !params) return CUDA_ERROR_INVALID_VALUE;
  if (count && !dependencies) return CUDA_ERROR_INVALID_VALUE;
  (void)edgeData;
  if (params->type != CU_GRAPH_NODE_TYPE_CONDITIONAL) return CUDA_ERROR_NOT_SUPPORTED;
  auto *const graphPointer = graphOf(graph);
  if (!params->conditional.ctx || !contextIsLive(params->conditional.ctx)) return CUDA_ERROR_INVALID_CONTEXT;
  std::shared_ptr<ConditionalHandleState> state;
  {
    std::scoped_lock const lock{conditionalStateMutex};
    const auto found = conditionalStates.find(params->conditional.handle);
    if (found != conditionalStates.end()) state = found->second;
  }
  if (!state || state->graph != graph || state->attached) return CUDA_ERROR_INVALID_VALUE;
  if (state->context != params->conditional.ctx) return CUDA_ERROR_INVALID_CONTEXT;
  const unsigned size = params->conditional.size;
  auto type = gemstone::graph::ConditionalType::If;
  switch (params->conditional.type) {
    case CU_GRAPH_COND_TYPE_IF:
      if (size != 1 && size != 2) return CUDA_ERROR_INVALID_VALUE;
      type = gemstone::graph::ConditionalType::If;
      break;
    case CU_GRAPH_COND_TYPE_WHILE:
      if (size != 1) return CUDA_ERROR_INVALID_VALUE;
      type = gemstone::graph::ConditionalType::While;
      break;
    case CU_GRAPH_COND_TYPE_SWITCH:
      if (size == 0) return CUDA_ERROR_INVALID_VALUE;
      type = gemstone::graph::ConditionalType::Switch;
      break;
    default: return CUDA_ERROR_INVALID_VALUE;
  }
  const auto conditional = std::make_shared<gemstone::graph::Conditional>();
  conditional->type = type;
  conditional->handle = params->conditional.handle;
  conditional->defaultValue = state->defaultLaunchValue;
  conditional->assignDefault = (state->flags & CU_GRAPH_COND_ASSIGN_DEFAULT) != 0;
  conditional->bodies.reserve(size);
  for (unsigned index = 0; index < size; ++index)
    conditional->bodies.push_back(std::make_unique<gemstone::graph::Graph>());
  const auto extension = std::make_shared<ConditionalExtension>();
  extension->graphs = std::shared_ptr<CUgraph[]>(new CUgraph[size]);
  extension->context = state->context;
  for (unsigned index = 0; index < size; ++index)
    extension->graphs[index] = reinterpret_cast<CUgraph>(conditional->bodies[index].get());
  const auto conditionalState = state;
  conditional->read = [conditionalState](uint32_t &value) -> int32_t {
    const auto binding = pointerBinding(conditionalState->address);
    if (!binding) return CUDA_ERROR_INVALID_VALUE;
    return static_cast<int32_t>(download(*binding, &value, sizeof(value)));
  };
  conditional->write = [conditionalState](uint32_t value) -> int32_t {
    const auto binding = pointerBinding(conditionalState->address);
    if (!binding) return CUDA_ERROR_INVALID_VALUE;
    return static_cast<int32_t>(upload(*binding, &value, sizeof(value)));
  };
  conditional->extension = extension;
  if (const auto outcome = gemstone::graph::add(graphPointer, node, Kind::Conditional, dependencies, count, {}, conditional);
      outcome != Outcome::Ok)
    return graphResult(outcome);
  state->attached = true;
  params->conditional.phGraph_out = extension->graphs.get();
  return CUDA_SUCCESS;
}

CUresult cuGraphNodeGetDependencies_v2(CUgraphNode node, CUgraphNode *dependencies, CUgraphEdgeData *edgeData, size_t *count) {
  if (!node || !count || (edgeData && !dependencies) || (dependencies && *count == 0)) return CUDA_ERROR_INVALID_VALUE;
  const auto &target = *reinterpret_cast<gemstone::graph::Node *>(node);
  if (edgeData) std::fill_n(edgeData, std::min(*count, target.dependencies.size()), CUgraphEdgeData{});
  gemstone::graph::listDependencies(target, dependencies, count);
  return CUDA_SUCCESS;
}

CUresult cuUserObjectCreate(CUuserObject *object, void *data, CUhostFn destroy, unsigned references, unsigned flags) {
  if (!object || !destroy || references == 0 || flags != CU_USER_OBJECT_NO_DESTRUCTOR_SYNC) return CUDA_ERROR_INVALID_VALUE;
  *object = userObjects().create(data, destroy, references);
  return CUDA_SUCCESS;
}

CUresult cuUserObjectRelease(CUuserObject object, unsigned count) {
  if (!object || count == 0) return CUDA_ERROR_INVALID_VALUE;
  userObjects().release(object, count);
  return CUDA_SUCCESS;
}

CUresult cuGraphRetainUserObject(CUgraph graph, CUuserObject object, unsigned count, unsigned flags) {
  if (!graph || !object || count == 0 || (flags != 0 && flags != CU_GRAPH_USER_OBJECT_MOVE)) return CUDA_ERROR_INVALID_VALUE;
  userObjects().hold(graph, object, count, flags == CU_GRAPH_USER_OBJECT_MOVE);
  return CUDA_SUCCESS;
}

CUresult cuGraphAddMemAllocNode(CUgraphNode *node, CUgraph graph, const CUgraphNode *dependencies, size_t count,
                                CUDA_MEM_ALLOC_NODE_PARAMS *params) {
  if (!node || !graph || !params) return CUDA_ERROR_INVALID_VALUE;
  if (count && (!dependencies || !validDependencies(graph, dependencies, count))) return CUDA_ERROR_INVALID_VALUE;
  if (params->poolProps.allocType != CU_MEM_ALLOCATION_TYPE_PINNED) return CUDA_ERROR_INVALID_VALUE;
  if (params->poolProps.handleTypes != CU_MEM_HANDLE_TYPE_NONE) return CUDA_ERROR_NOT_SUPPORTED;
  if (params->poolProps.location.type != CU_MEM_LOCATION_TYPE_DEVICE || !validDevice(params->poolProps.location.id))
    return CUDA_ERROR_INVALID_VALUE;
  if (params->bytesize == 0) return CUDA_ERROR_INVALID_VALUE;
  if (params->accessDescCount && !params->accessDescs) return CUDA_ERROR_INVALID_VALUE;
  for (size_t index = 0; index < params->accessDescCount; ++index) {
    const auto &descriptor = params->accessDescs[index];
    if (descriptor.flags != CU_MEM_ACCESS_FLAGS_PROT_NONE && descriptor.flags != CU_MEM_ACCESS_FLAGS_PROT_READ
        && descriptor.flags != CU_MEM_ACCESS_FLAGS_PROT_READWRITE)
      return CUDA_ERROR_INVALID_VALUE;
    if (descriptor.location.type != CU_MEM_LOCATION_TYPE_DEVICE || !validDevice(descriptor.location.id)) return CUDA_ERROR_INVALID_VALUE;
    if (descriptor.flags != CU_MEM_ACCESS_FLAGS_PROT_READWRITE) return CUDA_ERROR_NOT_SUPPORTED;
  }
  if (const auto status = liveContext(CUDA_ERROR_INVALID_CONTEXT); status != CUDA_SUCCESS) return status;
  const auto parameters = std::make_shared<MemAllocNodeParameters>();
  parameters->bytesize = params->bytesize;
  parameters->poolProps = params->poolProps;
  if (params->accessDescCount) parameters->accessDescs.assign(params->accessDescs, params->accessDescs + params->accessDescCount);
  const auto allocation = std::make_shared<GraphMemoryAllocation>();
  allocation->bytesize = params->bytesize;
  allocation->device = params->poolProps.location.id;
  allocation->graph = graph;
  allocation->poolProps = params->poolProps;
  allocation->accessDescs = parameters->accessDescs;
  const uint64_t aligned = (static_cast<uint64_t>(allocation->bytesize) + 255) & ~uint64_t{255};
  {
    std::scoped_lock const lock{graphMemoryMutex};
    if (const auto reused = reusableAllocation(graphOf(graph), dependencies, count, aligned)) {
      allocation->address = reused->address;
      allocation->span = reused->span;
      reused->addressHandedOver = true;
    }
  }
  if (allocation->address == 0) {
    if (const auto status = graphMemoryAllocate(allocation->bytesize, &allocation->address, &allocation->span); status != CUDA_SUCCESS)
      return status;
  }
  parameters->allocation = allocation;
  parameters->pointer = allocation->address;
  const auto work = [allocation] { return graphMemoryAllocateStep(allocation); };
  const auto outcome = gemstone::graph::add(graphOf(graph), node, Kind::MemAlloc, dependencies, count, work, parameters);
  if (outcome != Outcome::Ok) return graphResult(outcome);
  allocation->node = *node;
  {
    std::scoped_lock const lock{graphMemoryMutex};
    graphMemoryAllocations[allocation->address] = allocation;
  }
  params->dptr = allocation->address;
  return CUDA_SUCCESS;
}

CUresult cuGraphAddMemFreeNode(CUgraphNode *node, CUgraph graph, const CUgraphNode *dependencies, size_t count, CUdeviceptr pointer) {
  if (!node || !graph) return CUDA_ERROR_INVALID_VALUE;
  if (count && (!dependencies || !validDependencies(graph, dependencies, count))) return CUDA_ERROR_INVALID_VALUE;
  std::shared_ptr<GraphMemoryAllocation> allocation;
  {
    std::scoped_lock const lock{graphMemoryMutex};
    const auto found = graphMemoryAllocations.find(pointer);
    if (found == graphMemoryAllocations.end()) return CUDA_ERROR_INVALID_VALUE;
    allocation = found->second;
    if (allocation->hasFreeNode || allocation->freedByMemFree) return CUDA_ERROR_INVALID_VALUE;
  }
  const auto parameters = std::make_shared<MemFreeNodeParameters>();
  parameters->pointer = pointer;
  parameters->allocation = allocation;
  const auto work = [allocation] { return graphMemoryFreeStep(allocation); };
  const auto outcome = gemstone::graph::add(graphOf(graph), node, Kind::MemFree, dependencies, count, work, parameters);
  if (outcome != Outcome::Ok) return graphResult(outcome);
  std::scoped_lock const lock{graphMemoryMutex};
  allocation->hasFreeNode = true;
  allocation->freeNode = *node;
  return CUDA_SUCCESS;
}

CUresult cuGraphMemAllocNodeGetParams(CUgraphNode node, CUDA_MEM_ALLOC_NODE_PARAMS *params) {
  if (!node || !params) return CUDA_ERROR_INVALID_VALUE;
  const auto *target = reinterpret_cast<gemstone::graph::Node *>(node);
  if (target->kind != Kind::MemAlloc) return CUDA_ERROR_INVALID_VALUE;
  const auto *kept = std::any_cast<std::shared_ptr<MemAllocNodeParameters>>(&target->parameters);
  if (!kept || !*kept) return CUDA_ERROR_INVALID_VALUE;
  *params = {};
  params->bytesize = (*kept)->bytesize;
  params->dptr = (*kept)->pointer;
  params->poolProps = (*kept)->poolProps;
  params->accessDescs = (*kept)->accessDescs.data();
  params->accessDescCount = (*kept)->accessDescs.size();
  return CUDA_SUCCESS;
}

CUresult cuGraphMemFreeNodeGetParams(CUgraphNode node, CUdeviceptr *pointer) {
  if (!node || !pointer) return CUDA_ERROR_INVALID_VALUE;
  const auto *target = reinterpret_cast<gemstone::graph::Node *>(node);
  if (target->kind != Kind::MemFree) return CUDA_ERROR_INVALID_VALUE;
  const auto *kept = std::any_cast<std::shared_ptr<MemFreeNodeParameters>>(&target->parameters);
  if (!kept || !*kept) return CUDA_ERROR_INVALID_VALUE;
  *pointer = (*kept)->pointer;
  return CUDA_SUCCESS;
}

CUresult cuGraphKernelNodeGetParams_v2(CUgraphNode node, CUDA_KERNEL_NODE_PARAMS *params) {
  if (!node || !params) return CUDA_ERROR_INVALID_VALUE;
  const auto *target = reinterpret_cast<gemstone::graph::Node *>(node);
  if (target->kind != Kind::Kernel) return CUDA_ERROR_INVALID_HANDLE;
  const auto *kept = std::any_cast<std::shared_ptr<KernelNodeParameters>>(&target->parameters);
  if (!kept || !*kept) return CUDA_ERROR_INVALID_HANDLE;
  *params = (*kept)->params;
  return CUDA_SUCCESS;
}

CUresult cuGraphClone(CUgraph *clone, CUgraph original) {
  if (!clone || !original) return CUDA_ERROR_INVALID_VALUE;
  for (const auto &node : graphOf(original)->nodes)
    if (node->kind == Kind::MemAlloc || node->kind == Kind::MemFree || node->kind == Kind::Conditional) return CUDA_ERROR_NOT_SUPPORTED;
  *clone = reinterpret_cast<CUgraph>(std::make_unique<gemstone::graph::Graph>(graphOf(original)->clone()).release());
  userObjects().shareHolder(original, *clone);
  return CUDA_SUCCESS;
}

CUresult cuGraphUpload(CUgraphExec exec, CUstream) {
  if (!exec) return CUDA_ERROR_INVALID_VALUE;
  return CUDA_SUCCESS;
}

CUresult cuGraphInstantiateWithFlags(CUgraphExec *exec, CUgraph graph, unsigned long long flags) {
  if (!exec || !graph) return CUDA_ERROR_INVALID_VALUE;
  constexpr auto supported = static_cast<unsigned long long>(CUDA_GRAPH_INSTANTIATE_FLAG_AUTO_FREE_ON_LAUNCH)
                             | static_cast<unsigned long long>(CUDA_GRAPH_INSTANTIATE_FLAG_USE_NODE_PRIORITY);
  if (flags & ~supported) return CUDA_ERROR_NOT_SUPPORTED;
  const bool memoryNodes = std::any_of(graphOf(graph)->nodes.begin(), graphOf(graph)->nodes.end(),
                                       [](const auto &node) { return node->kind == Kind::MemAlloc || node->kind == Kind::MemFree; });
  const bool conditionalNodes = std::any_of(graphOf(graph)->nodes.begin(), graphOf(graph)->nodes.end(),
                                            [](const auto &node) { return node->kind == Kind::Conditional; });
  {
    std::scoped_lock const lock{graphMemoryMutex};
    if ((memoryNodes || conditionalNodes) && graphExecOwners.contains(graph)) return CUDA_ERROR_NOT_SUPPORTED;
  }
  *exec =
      reinterpret_cast<CUgraphExec>(std::make_unique<gemstone::graph::Exec>(gemstone::graph::Exec::instantiate(*graphOf(graph))).release());
  {
    std::scoped_lock const lock{graphMemoryMutex};
    graphExecAutoFree[*exec] = (flags & CUDA_GRAPH_INSTANTIATE_FLAG_AUTO_FREE_ON_LAUNCH) != 0;
    if (memoryNodes || conditionalNodes) graphExecOwners[graph] = *exec;
  }
  userObjects().shareHolder(graph, *exec);
  return CUDA_SUCCESS;
}

CUresult cuGraphInstantiate_v2(CUgraphExec *exec, CUgraph graph, CUgraphNode *errorNode, char *logBuffer, size_t bufferSize) {
  const auto status = cuGraphInstantiateWithFlags(exec, graph, 0);
  if (status != CUDA_SUCCESS) {
    if (errorNode) *errorNode = nullptr;
    if (logBuffer && bufferSize) logBuffer[0] = '\0';
  }
  return status;
}

CUresult cuGraphInstantiate(CUgraphExec *exec, CUgraph graph, CUgraphNode *errorNode, char *logBuffer, size_t bufferSize) {
  return cuGraphInstantiate_v2(exec, graph, errorNode, logBuffer, bufferSize);
}

CUresult cuGraphInstantiateWithParams(CUgraphExec *exec, CUgraph graph, CUDA_GRAPH_INSTANTIATE_PARAMS *params) {
  if (!exec || !graph || !params) return CUDA_ERROR_INVALID_VALUE;
  const auto status =
      cuGraphInstantiateWithFlags(exec, graph, params->flags & ~static_cast<cuuint64_t>(CUDA_GRAPH_INSTANTIATE_FLAG_UPLOAD));
  params->hErrNode_out = nullptr;
  params->result_out = status == CUDA_SUCCESS ? CUDA_GRAPH_INSTANTIATE_SUCCESS : CUDA_GRAPH_INSTANTIATE_ERROR;
  if (status != CUDA_SUCCESS) return status;
  if (params->flags & CUDA_GRAPH_INSTANTIATE_FLAG_UPLOAD) return cuGraphUpload(*exec, params->hUploadStream);
  return CUDA_SUCCESS;
}

static CUresult recordEventExternal(CUevent event, CUstream stream, bool external);

CUresult cuGraphLaunch(CUgraphExec exec, CUstream stream) {
  if (!exec) return CUDA_ERROR_INVALID_VALUE;
  bool autoFree = false;
  {
    std::scoped_lock const lock{graphMemoryMutex};
    const auto found = graphExecAutoFree.find(exec);
    autoFree = found != graphExecAutoFree.end() && found->second;
  }
  const auto &graphExec = *execOf(exec);
  const auto &steps = graphExec.steps;
  for (const auto &reset : graphExec.resets)
    if (const auto status = enqueueCommand(stream, Kind::Work, reset); status != CUDA_SUCCESS) return status;
  std::set<const void *> freedInExec;
  for (const auto &step : steps)
    if (step.kind == Kind::MemFree)
      if (const auto *parameters = std::any_cast<std::shared_ptr<MemFreeNodeParameters>>(&step.parameters); parameters && *parameters)
        freedInExec.insert((*parameters)->allocation.get());
  for (const auto &step : steps) {
    if (step.kind == Kind::EventRecord) {
      if (const auto status = recordEventExternal(std::any_cast<CUevent>(step.parameters), stream, true); status != CUDA_SUCCESS)
        return status;
      continue;
    }
    if (step.kind == Kind::MemAlloc)
      if (const auto *parameters = std::any_cast<std::shared_ptr<MemAllocNodeParameters>>(&step.parameters); parameters && *parameters) {
        const auto &allocation = (*parameters)->allocation;
        const bool freed = freedInExec.contains(allocation.get());
        bool released = false;
        {
          std::scoped_lock const lock{graphMemoryMutex};
          if (allocation->pendingLive && !freed) {
            if (!autoFree) return CUDA_ERROR_INVALID_VALUE;
            graphMemoryRelease(allocation);
            released = true;
          }
          allocation->pendingLive = !freed;
          allocation->everLaunched = true;
          allocation->freedByMemFree = false;
        }
        if (released) graphMemoryAccountFree(allocation);
        graphMemoryAccountAllocate(allocation);
        CUresult bound = CUDA_SUCCESS;
        {
          std::scoped_lock const lock{graphMemoryMutex};
          if (!graphMemoryMapped.contains(allocation->address) && !pointerMetadata(allocation->address))
            bound = graphMemoryBind(allocation);
        }
        if (bound != CUDA_SUCCESS) {
          graphMemoryAccountFree(allocation);
          std::scoped_lock const lock{graphMemoryMutex};
          allocation->pendingLive = false;
          return bound;
        }
      }
    if (step.kind == Kind::MemFree)
      if (const auto *parameters = std::any_cast<std::shared_ptr<MemFreeNodeParameters>>(&step.parameters); parameters && *parameters)
        graphMemoryAccountFree((*parameters)->allocation);
    if (const auto status = enqueueCommand(stream, step.kind, step.work); status != CUDA_SUCCESS) return status;
  }
  return CUDA_SUCCESS;
}

CUresult cuGraphExecGetFlags(CUgraphExec exec, cuuint64_t *flags) {
  if (!exec || !flags) return CUDA_ERROR_INVALID_VALUE;
  std::scoped_lock const lock{graphMemoryMutex};
  const auto found = graphExecAutoFree.find(exec);
  if (found == graphExecAutoFree.end()) return CUDA_ERROR_INVALID_VALUE;
  *flags = found->second ? CUDA_GRAPH_INSTANTIATE_FLAG_AUTO_FREE_ON_LAUNCH : 0;
  return CUDA_SUCCESS;
}

CUresult cuGraphExecDestroy(CUgraphExec exec) {
  {
    std::scoped_lock const lock{graphMemoryMutex};
    graphExecAutoFree.erase(exec);
    std::erase_if(graphExecOwners, [&](const auto &entry) { return entry.second == exec; });
  }
  userObjects().releaseHolder(exec);
  delete execOf(exec);
  return CUDA_SUCCESS;
}

CUresult cuGraphExecKernelNodeSetParams_v2(CUgraphExec exec, CUgraphNode node, const CUDA_KERNEL_NODE_PARAMS *params) {
  if (!exec || !params) return CUDA_ERROR_INVALID_VALUE;
  gemstone::graph::Work work;
  if (const auto status = recordKernel(*params, work); status != CUDA_SUCCESS) return status;
  return graphResult(execOf(exec)->replaceKernel(reinterpret_cast<gemstone::graph::Node *>(node), std::move(work)));
}

CUresult cuGraphExecUpdate_v2(CUgraphExec exec, CUgraph graph, CUgraphExecUpdateResultInfo *info) {
  if (!exec || !graph) return CUDA_ERROR_INVALID_VALUE;
  const auto outcome = execOf(exec)->update(*graphOf(graph));
  if (info) {
    info->result = outcome == Outcome::Ok ? CU_GRAPH_EXEC_UPDATE_SUCCESS : CU_GRAPH_EXEC_UPDATE_ERROR_TOPOLOGY_CHANGED;
    info->errorNode = nullptr;
    info->errorFromNode = nullptr;
  }
  return graphResult(outcome);
}

CUDA_KERNEL_NODE_PARAMS kernelNodeParams(const CUDA_KERNEL_NODE_PARAMS_v1 &params) {
  return {.func = params.func,
          .gridDimX = params.gridDimX,
          .gridDimY = params.gridDimY,
          .gridDimZ = params.gridDimZ,
          .blockDimX = params.blockDimX,
          .blockDimY = params.blockDimY,
          .blockDimZ = params.blockDimZ,
          .sharedMemBytes = params.sharedMemBytes,
          .kernelParams = params.kernelParams,
          .extra = params.extra,
          .kern = nullptr,
          .ctx = nullptr};
}

CUresult cuGraphAddKernelNode(CUgraphNode *node, CUgraph graph, const CUgraphNode *dependencies, size_t count,
                              const CUDA_KERNEL_NODE_PARAMS_v1 *params) {
  if (!params) return CUDA_ERROR_INVALID_VALUE;
  const auto converted = kernelNodeParams(*params);
  return cuGraphAddKernelNode_v2(node, graph, dependencies, count, &converted);
}

CUresult cuGraphExecKernelNodeSetParams(CUgraphExec exec, CUgraphNode node, const CUDA_KERNEL_NODE_PARAMS_v1 *params) {
  if (!params) return CUDA_ERROR_INVALID_VALUE;
  const auto converted = kernelNodeParams(*params);
  return cuGraphExecKernelNodeSetParams_v2(exec, node, &converted);
}

CUresult cuGraphExecUpdate(CUgraphExec exec, CUgraph graph, CUgraphNode *errorNode, CUgraphExecUpdateResult *result) {
  CUgraphExecUpdateResultInfo info{};
  const auto status = cuGraphExecUpdate_v2(exec, graph, &info);
  if (errorNode) *errorNode = info.errorNode;
  if (result) *result = info.result;
  return status;
}

CUresult cuGraphDebugDotPrint(CUgraph graph, const char *path, unsigned int flags) {
  if (!graph || !path) return CUDA_ERROR_INVALID_VALUE;
  const auto &nodes = graphOf(graph)->nodes;
  const bool verbose = (flags & CU_GRAPH_DEBUG_DOT_FLAGS_VERBOSE) != 0;
  std::map<const gemstone::graph::Node *, size_t> positions;
  std::ofstream output(path);
  if (!output) return CUDA_ERROR_OPERATING_SYSTEM;
  output << "digraph {\n";
  for (size_t index = 0; index < nodes.size(); ++index) {
    const auto *node = nodes[index].get();
    positions[node] = index;
    output << "  " << index << " [label=\"" << index << "\\n" << debugDotLabel(*node, verbose) << "\"];\n";
  }
  for (size_t index = 0; index < nodes.size(); ++index)
    for (const auto *parent : nodes[index]->dependencies)
      if (const auto found = positions.find(parent); found != positions.end()) output << "  " << found->second << " -> " << index << ";\n";
  output << "}\n";
  return output.good() ? CUDA_SUCCESS : CUDA_ERROR_OPERATING_SYSTEM;
}

CUresult cuStreamWaitEvent(CUstream stream, CUevent event, unsigned flags) {
  if (flags != 0) return CUDA_ERROR_INVALID_VALUE;
  registerPerThreadStream(stream);
  if (const auto captured = captures.waitEvent(stream, event)) return graphResult(*captured);
  return commands().waitEvent(commandKey(stream, activeContext()), event) ? CUDA_SUCCESS : CUDA_ERROR_INVALID_HANDLE;
}

// The default and per-thread streams belong to whichever context is current on the calling thread.
CUresult cuStreamGetCtx(CUstream stream, CUcontext *context) {
  if (!context) return CUDA_ERROR_INVALID_VALUE;
  if (executionShuttingDown.load()) return CUDA_ERROR_DEINITIALIZED;
  CUcontext owner = activeContext();
  if (stream != nullptr && stream != CU_STREAM_LEGACY && stream != CU_STREAM_PER_THREAD) {
    std::scoped_lock const lock{streamContextMutex};
    const auto found = streamContexts.find(stream);
    if (found == streamContexts.end() || found->second.destroyed) return CUDA_ERROR_INVALID_HANDLE;
    owner = found->second.context;
  }
  if (!contextIsLive(owner)) return CUDA_ERROR_INVALID_CONTEXT;
  *context = owner;
  return CUDA_SUCCESS;
}

CUresult cuStreamGetCtx_v2(CUstream stream, CUcontext *context, CUgreenCtx *green) {
  if (green) *green = nullptr;
  return cuStreamGetCtx(stream, context);
}

CUresult cuStreamGetFlags(CUstream stream, unsigned int *flags) {
  if (!flags) return CUDA_ERROR_INVALID_VALUE;
  if (executionShuttingDown.load()) return CUDA_ERROR_DEINITIALIZED;
  if (!commands().hasStream(stream)) return CUDA_ERROR_INVALID_HANDLE;
  *flags = commands().isNonBlocking(stream) ? CU_STREAM_NON_BLOCKING : 0;
  return CUDA_SUCCESS;
}

CUresult cuStreamGetAttribute(CUstream stream, CUstreamAttrID attribute, CUstreamAttrValue *value) {
  if (!value) return CUDA_ERROR_INVALID_VALUE;
  std::scoped_lock const lock{streamContextMutex};
  const auto *attributes = attributesOf(stream);
  if (!attributes) return CUDA_ERROR_INVALID_HANDLE;
  switch (attribute) {
    case CU_STREAM_ATTRIBUTE_SYNCHRONIZATION_POLICY: value->syncPolicy = attributes->syncPolicy; return CUDA_SUCCESS;
    case CU_STREAM_ATTRIBUTE_ACCESS_POLICY_WINDOW: value->accessPolicyWindow = attributes->accessPolicyWindow; return CUDA_SUCCESS;
    case CU_STREAM_ATTRIBUTE_PRIORITY: value->priority = attributes->priority; return CUDA_SUCCESS;
    default: return CUDA_ERROR_INVALID_VALUE;
  }
}

CUresult cuStreamSetAttribute(CUstream stream, CUstreamAttrID attribute, const CUstreamAttrValue *value) {
  if (!value) return CUDA_ERROR_INVALID_VALUE;
  std::scoped_lock const lock{streamContextMutex};
  auto *attributes = attributesOf(stream);
  if (!attributes) return CUDA_ERROR_INVALID_HANDLE;
  switch (attribute) {
    case CU_STREAM_ATTRIBUTE_SYNCHRONIZATION_POLICY:
      if (value->syncPolicy != CU_SYNC_POLICY_AUTO && value->syncPolicy != CU_SYNC_POLICY_SPIN && value->syncPolicy != CU_SYNC_POLICY_YIELD
          && value->syncPolicy != CU_SYNC_POLICY_BLOCKING_SYNC)
        return CUDA_ERROR_INVALID_VALUE;
      attributes->syncPolicy = value->syncPolicy;
      return CUDA_SUCCESS;
    case CU_STREAM_ATTRIBUTE_ACCESS_POLICY_WINDOW: {
      const auto &window = value->accessPolicyWindow;
      if (window.hitRatio < 0.0F || window.hitRatio > 1.0F) return CUDA_ERROR_INVALID_VALUE;
      if (window.hitProp != CU_ACCESS_PROPERTY_NORMAL && window.hitProp != CU_ACCESS_PROPERTY_STREAMING
          && window.hitProp != CU_ACCESS_PROPERTY_PERSISTING)
        return CUDA_ERROR_INVALID_VALUE;
      if (window.missProp != CU_ACCESS_PROPERTY_NORMAL && window.missProp != CU_ACCESS_PROPERTY_STREAMING) return CUDA_ERROR_INVALID_VALUE;
      attributes->accessPolicyWindow = window;
      return CUDA_SUCCESS;
    }
    case CU_STREAM_ATTRIBUTE_PRIORITY: attributes->priority = 0; return CUDA_SUCCESS;
    default: return CUDA_ERROR_INVALID_VALUE;
  }
}

CUresult cuStreamCopyAttributes(CUstream destination, CUstream source) {
  std::scoped_lock const lock{streamContextMutex};
  const auto *from = attributesOf(source);
  auto *to = attributesOf(destination);
  if (!from || !to) return CUDA_ERROR_INVALID_HANDLE;
  *to = *from;
  return CUDA_SUCCESS;
}

CUresult cuStreamGetId(CUstream stream, unsigned long long *id) {
  if (!id) return CUDA_ERROR_INVALID_VALUE;
  if (executionShuttingDown.load()) return CUDA_ERROR_DEINITIALIZED;
  if (!stream || stream == CU_STREAM_LEGACY) {
    *id = 7;
    return CUDA_SUCCESS;
  }
  const auto assigned = commands().streamId(stream);
  if (!assigned) return CUDA_ERROR_INVALID_HANDLE;
  *id = *assigned;
  return CUDA_SUCCESS;
}

// Green-context creation is unsupported, so every stream has an ordinary context.
CUresult cuStreamGetGreenCtx(CUstream, CUgreenCtx *context) {
  if (!context) return CUDA_ERROR_INVALID_VALUE;
  if (executionShuttingDown.load()) return CUDA_ERROR_DEINITIALIZED;
  if (!currentContext) return CUDA_ERROR_INVALID_CONTEXT;
  *context = nullptr;
  return CUDA_SUCCESS;
}

CUresult cuStreamIsCapturing(CUstream stream, CUstreamCaptureStatus *status) {
  return captureInfo(stream, status, nullptr, nullptr, nullptr, nullptr, nullptr);
}

CUresult cuStreamGetCaptureInfo(CUstream stream, CUstreamCaptureStatus *status, cuuint64_t *id) {
  return captureInfo(stream, status, id, nullptr, nullptr, nullptr, nullptr);
}

CUresult cuStreamGetCaptureInfo_v2(CUstream stream, CUstreamCaptureStatus *status, cuuint64_t *id, CUgraph *graph,
                                   const CUgraphNode **dependencies, size_t *count) {
  return captureInfo(stream, status, id, graph, dependencies, nullptr, count);
}

CUresult cuStreamGetCaptureInfo_v3(CUstream stream, CUstreamCaptureStatus *status, cuuint64_t *id, CUgraph *graph,
                                   const CUgraphNode **dependencies, const CUgraphEdgeData **edgeData, size_t *count) {
  return captureInfo(stream, status, id, graph, dependencies, edgeData, count);
}

CUresult cuEventCreate(CUevent *event, unsigned flags) {
  if (const auto status = liveContext(CUDA_SUCCESS); status != CUDA_SUCCESS) return status;
  if (!event) return CUDA_ERROR_INVALID_VALUE;
  constexpr unsigned knownEventFlags = CU_EVENT_BLOCKING_SYNC | CU_EVENT_DISABLE_TIMING | CU_EVENT_INTERPROCESS;
  if ((flags & ~knownEventFlags) != 0) return CUDA_ERROR_INVALID_VALUE;
  if ((flags & CU_EVENT_INTERPROCESS) != 0 && (flags & CU_EVENT_DISABLE_TIMING) == 0) return CUDA_ERROR_INVALID_VALUE;
  auto *const created = static_cast<CUevent>(commands().createEvent((flags & CU_EVENT_DISABLE_TIMING) == 0));
  {
    std::scoped_lock const lock{streamContextMutex};
    eventContexts.emplace(created, activeContext());
  }
  *event = created;
  return CUDA_SUCCESS;
}

CUresult cuEventDestroy_v2(CUevent event) {
  if (!commands().destroyEvent(event)) return CUDA_ERROR_INVALID_HANDLE;
  {
    std::scoped_lock const lock{poolMutex};
    poolEventMarks.erase(event);
  }
  std::scoped_lock const lock{streamContextMutex};
  eventContexts.erase(event);
  return CUDA_SUCCESS;
}

CUresult cuEventElapsedTime_v2(float *milliseconds, CUevent start, CUevent end) {
  if (!milliseconds) return CUDA_ERROR_INVALID_VALUE;
  const auto interval = commands().elapsed(start, end);
  if (!interval) return CUDA_ERROR_INVALID_HANDLE;
  switch (interval->state) {
    case gemstone::CommandQueue::Elapsed::Measured: *milliseconds = interval->milliseconds; return CUDA_SUCCESS;
    case gemstone::CommandQueue::Elapsed::Pending: return CUDA_ERROR_NOT_READY;
    case gemstone::CommandQueue::Elapsed::Unusable: return CUDA_ERROR_INVALID_HANDLE;
  }
  return CUDA_ERROR_INVALID_HANDLE;
}

CUresult cuEventQuery(CUevent event) {
  if (const auto captured = captures.invalidateEvent(event)) return graphResult(*captured);
  if (const auto status = unlessCaptureProhibits(); status != CUDA_SUCCESS) return status;
  const auto ticket = commands().eventTicket(event);
  return ticket ? queueStatus(commands().query(*ticket, CUDA_ERROR_NOT_READY)) : CUDA_ERROR_INVALID_HANDLE;
}

static CUresult recordEventExternal(CUevent event, CUstream stream, bool external) {
  if (const auto captured = captures.recordEvent(event, stream, external)) return graphResult(*captured);
  if (!commands().recordEvent(event, commandKey(stream, activeContext()))) return CUDA_ERROR_INVALID_HANDLE;
  std::scoped_lock const lock{poolMutex};
  poolEventMarks[event] = {poolStreamKey(stream), lastPoolFree};
  return CUDA_SUCCESS;
}

CUresult cuEventRecord(CUevent event, CUstream stream) { return recordEventExternal(event, stream, false); }

CUresult cuEventRecordWithFlags(CUevent event, CUstream stream, unsigned flags) {
  return recordEventExternal(event, stream, (flags & CU_EVENT_RECORD_EXTERNAL) != 0);
}

CUresult cuEventSynchronize(CUevent event) {
  if (const auto status = unlessCaptureProhibits(); status != CUDA_SUCCESS) return status;
  if (captures.invalidateEvent(event)) return CUDA_ERROR_STREAM_CAPTURE_UNSUPPORTED;
  const auto ticket = commands().eventTicket(event);
  if (!ticket) return CUDA_ERROR_INVALID_HANDLE;
  std::pair<const void *, uint64_t> mark{nullptr, 0};
  {
    std::scoped_lock const lock{poolMutex};
    if (const auto found = poolEventMarks.find(event); found != poolEventMarks.end()) mark = found->second;
  }
  const auto status = queueStatus(commands().wait(*ticket));
  synchronisePools(
      [mark](const PoolBlock &block) { return !block.queued && block.order <= mark.second && poolStreamCovers(mark.first, block.stream); });
  return status;
}

CUresult cuGetErrorString(CUresult status, const char **message) { return describeError(status, message, &CudaErrorText::driverMessage); }

CUresult cuGetErrorName(CUresult status, const char **name) { return describeError(status, name, &CudaErrorText::driverName); }

CUresult cuGetExportTable(const void **table, const CUuuid *id) {
  if (!table || !id) return CUDA_ERROR_INVALID_VALUE;
  for (const auto &entry : exportTables)
    if (std::memcmp(id, entry.id, sizeof(CUuuid)) == 0) {
      if (entry.refusedAfterTeardown && executionShuttingDown.load()) return CUDA_ERROR_DEINITIALIZED;
      *table = entry.table;
      return CUDA_SUCCESS;
    }
  return CUDA_ERROR_INVALID_VALUE;
}

CUresult cuGetProcAddress_v2(const char *symbol, void **function, int cudaVersion, cuuint64_t, CUdriverProcAddressQueryResult *status) {
  if (!symbol || !function) return CUDA_ERROR_INVALID_VALUE;
  const auto entryPoint = resolveEntryPoint(symbol, cudaVersion);
  *function = entryPoint.function;
  if (status) *status = entryPoint.status;
  if (entryPoint.status == CU_GET_PROC_ADDRESS_SYMBOL_NOT_FOUND && *symbol != '\0' && gemstone::traceEnabled("cuda"))
    std::fprintf(stderr, "Gemstone CUDA driver symbol unavailable: %s (version %d)\n", symbol, cudaVersion);
  return CUDA_SUCCESS;
}

CUresult cuGetProcAddress(const char *symbol, void **function, int cudaVersion, cuuint64_t flags) {
  if (!symbol || !function) return CUDA_ERROR_INVALID_VALUE;
  void *resolved = nullptr;
  CUdriverProcAddressQueryResult status{};
  if (const auto result = cuGetProcAddress_v2(symbol, &resolved, cudaVersion, flags, &status); result != CUDA_SUCCESS) return result;
  if (status != CU_GET_PROC_ADDRESS_SUCCESS) return CUDA_ERROR_NOT_FOUND;
  *function = resolved;
  return CUDA_SUCCESS;
}

namespace {

cudaDriverEntryPointQueryResult runtimeEntryPointStatus(CUdriverProcAddressQueryResult status) {
  switch (status) {
    case CU_GET_PROC_ADDRESS_VERSION_NOT_SUFFICIENT: return cudaDriverEntryPointVersionNotSufficent;
    case CU_GET_PROC_ADDRESS_SYMBOL_NOT_FOUND: return cudaDriverEntryPointSymbolNotFound;
    default: return cudaDriverEntryPointSuccess;
  }
}

} // namespace

cudaError_t cudaGetDriverEntryPointByVersion(const char *symbol, void **function, unsigned int cudaVersion, unsigned long long flags,
                                             cudaDriverEntryPointQueryResult *driverStatus) {
  if (!symbol || !function) return cudaErrorInvalidValue;
  if (flags & ~static_cast<unsigned long long>(cudaEnableLegacyStream | cudaEnablePerThreadDefaultStream)) return cudaErrorInvalidValue;
  cuuint64_t addressFlags = 0;
  if (flags & cudaEnableLegacyStream) addressFlags |= CU_GET_PROC_ADDRESS_LEGACY_STREAM;
  if (flags & cudaEnablePerThreadDefaultStream) addressFlags |= CU_GET_PROC_ADDRESS_PER_THREAD_DEFAULT_STREAM;
  CUdriverProcAddressQueryResult status{};
  if (const auto result = cuGetProcAddress_v2(symbol, function, static_cast<int>(cudaVersion), addressFlags, &status);
      result != CUDA_SUCCESS)
    return runtimeStatus(result);
  if (driverStatus) *driverStatus = runtimeEntryPointStatus(status);
  return cudaSuccess;
}

cudaError_t cudaGetDriverEntryPoint(const char *symbol, void **function, unsigned long long flags,
                                    cudaDriverEntryPointQueryResult *driverStatus) {
  return cudaGetDriverEntryPointByVersion(symbol, function, CUDA_VERSION, flags, driverStatus);
}

cudaError_t cudaGetDeviceCount(int *count) {
  if (!count) return cudaErrorInvalidValue;
  *count = deviceCountValue();
  return *count == 0 ? cudaErrorNoDevice : cudaSuccess;
}

cudaError_t cudaGetDevice(int *device) {
  if (!device) return cudaErrorInvalidValue;
  *device = deviceOfContextOrChosen(currentContext);
  return cudaSuccess;
}

cudaError_t cudaSetDevice(int device) {
  if (!validDevice(device)) return cudaErrorInvalidDevice;
  runtimeDevice = device;
  return runtimeStatus(retainRuntimeContext(device));
}

cudaError_t cudaInitDevice(int device, unsigned deviceFlags, unsigned flags) {
  CUcontext context = nullptr;
  if (const auto status = retainRuntimePrimary(device, context); status != CUDA_SUCCESS) return runtimeStatus(status);
  if (!(flags & cudaInitDeviceFlagsAreValid)) return cudaSuccess;
  if (validContextFlags(deviceFlags)) return runtimeStatus(cuDevicePrimaryCtxSetFlags_v2(device, deviceFlags & ~cudaDeviceMapHost));
  (void)cuCtxPushCurrent_v2(context);
  return cudaErrorInvalidValue;
}

cudaError_t cudaSetValidDevices(int *devices, int length) {
  if (length < 0 || length > deviceCountValue() || (length > 0 && !devices)) return cudaErrorInvalidValue;
  if (!std::all_of(devices, devices + length, validDevice)) return cudaErrorInvalidDevice;
  defaultRuntimeDevice.store(length > 0 ? devices[0] : 0);
  runtimeDevice.reset();
  uncoverContext();
  return cudaSuccess;
}

cudaError_t cudaSetDeviceFlags(unsigned flags) {
  if (!validContextFlags(flags)) return cudaErrorInvalidValue;
  const auto primary = primaryDeviceOf(currentContext);
  if (currentContext && !primary) return cudaErrorIncompatibleDriverContext;
  const auto device = primary ? *primary : chosenDevice();
  if (const auto status = retainRuntimeContext(device); status != CUDA_SUCCESS) return runtimeStatus(status);
  return runtimeStatus(cuDevicePrimaryCtxSetFlags_v2(device, flags & ~cudaDeviceMapHost));
}

cudaError_t cudaGetDeviceFlags(unsigned *flags) {
  if (!flags) return cudaErrorInvalidValue;
  if (currentContext) return runtimeStatus(cuCtxGetFlags(flags));
  const auto device = chosenDevice();
  if (!validDevice(device)) return cudaErrorNoDevice;
  std::scoped_lock const lock{primaryContextMutex};
  *flags = primaryContexts[device].flags | cudaDeviceMapHost;
  return cudaSuccess;
}

cudaError_t cudaDeviceCanAccessPeer(int *value, int device, int peer) { return runtimeStatus(cuDeviceCanAccessPeer(value, device, peer)); }

cudaError_t cudaDeviceEnablePeerAccess(int peer, unsigned flags) {
  if (flags != 0) return cudaErrorInvalidValue;
  const auto device = activeDevice();
  if (!validDevice(peer) || peer == device) return cudaErrorInvalidDevice;
  return runtimeStatus(enablePeerAccess(device, peer));
}

cudaError_t cudaDeviceDisablePeerAccess(int peer) {
  const auto device = activeDevice();
  if (!validDevice(peer) || peer == device) return cudaErrorInvalidDevice;
  return runtimeStatus(disablePeerAccess(device, peer));
}

cudaError_t cudaMemcpyPeer(void *destination, int destinationDevice, const void *source, int sourceDevice, size_t size) {
  if (!validDevice(destinationDevice) || !validDevice(sourceDevice)) return cudaErrorInvalidDevice;
  return runtimeStatus(cuMemcpyDtoD_v2(reinterpret_cast<CUdeviceptr>(destination), reinterpret_cast<CUdeviceptr>(source), size));
}

cudaError_t cudaMemcpyPeerAsync(void *destination, int destinationDevice, const void *source, int sourceDevice, size_t size,
                                cudaStream_t stream) {
  if (!validDevice(destinationDevice) || !validDevice(sourceDevice)) return cudaErrorInvalidDevice;
  return runtimeStatus(
      cuMemcpyDtoDAsync_v2(reinterpret_cast<CUdeviceptr>(destination), reinterpret_cast<CUdeviceptr>(source), size, stream));
}

cudaError_t cudaDriverGetVersion(int *version) { return runtimeStatus(cuDriverGetVersion(version)); }

cudaError_t cudaRuntimeGetVersion(int *version) { return runtimeStatus(cuDriverGetVersion(version)); }

cudaError_t cudaDeviceSynchronize() {
  const auto status = ensureRuntimeContext();
  return runtimeStatus(status == CUDA_SUCCESS ? cuCtxSynchronize() : status);
}

cudaError_t cudaDeviceReset() {
  const auto device = primaryDeviceOf(currentContext);
  if (!device || !contextIsLive(currentContext)) return cudaSuccess;
  {
    std::scoped_lock const lock{primaryContextMutex};
    auto &primary = primaryContexts[*device];
    if (std::exchange(primary.runtimeReference, false)) --primary.references;
    primary.flags = 0;
  }
  deactivatePrimary(*device, currentContext);
  return cudaSuccess;
}

cudaError_t cudaDeviceSetLimit(cudaLimit limit, size_t value) {
  if (const auto status = ensureRuntimeContext(); status != CUDA_SUCCESS) return runtimeStatus(status);
  return runtimeStatus(cuCtxSetLimit(static_cast<CUlimit>(limit), value));
}

cudaError_t cudaDeviceGetLimit(size_t *value, cudaLimit limit) {
  if (const auto status = ensureRuntimeContext(); status != CUDA_SUCCESS) return runtimeStatus(status);
  return runtimeStatus(cuCtxGetLimit(value, static_cast<CUlimit>(limit)));
}

cudaError_t cudaDeviceGetStreamPriorityRange(int *leastPriority, int *greatestPriority) {
  if (!leastPriority || !greatestPriority) return cudaErrorInvalidValue;
  if (const auto status = ensureRuntimeContext(); status != CUDA_SUCCESS) return runtimeStatus(status);
  return runtimeStatus(cuCtxGetStreamPriorityRange(leastPriority, greatestPriority));
}

cudaError_t cudaDeviceGetAttribute(int *value, cudaDeviceAttr attribute, int device) {
  if (!value) return cudaErrorInvalidValue;
  if (!validDevice(device)) return cudaErrorInvalidDevice;
  constexpr int lastDriverAttribute = 161;
  if (static_cast<int>(attribute) <= 0 || static_cast<int>(attribute) > lastDriverAttribute) return cudaErrorInvalidValue;
  if (static_cast<int>(attribute) == 102) {
    *value = 1;
    return cudaSuccess;
  }
  if (static_cast<int>(attribute) == CU_DEVICE_ATTRIBUTE_HANDLE_TYPE_POSIX_FILE_DESCRIPTOR_SUPPORTED) {
    *value = gemstone::platform::shareableSharedMemory() ? 1 : 0;
    return cudaSuccess;
  }
  using namespace device_limits;
  const auto spec = deviceSpec();
  switch (attribute) {
    case cudaDevAttrMaxThreadsPerBlock: *value = MaxThreadsPerBlock; break;
    case cudaDevAttrMaxBlockDimX: *value = MaxBlockDimX; break;
    case cudaDevAttrMaxBlockDimY: *value = MaxBlockDimY; break;
    case cudaDevAttrMaxBlockDimZ: *value = MaxBlockDimZ; break;
    case cudaDevAttrMaxGridDimX: *value = MaxGridDimX; break;
    case cudaDevAttrMaxGridDimY: *value = MaxGridDimY; break;
    case cudaDevAttrMaxGridDimZ: *value = MaxGridDimZ; break;
    case cudaDevAttrMaxSharedMemoryPerBlock: *value = MaxSharedMemoryPerBlock; break;
    case cudaDevAttrTotalConstantMemory: *value = TotalConstantMemory; break;
    case cudaDevAttrWarpSize: *value = WarpSize; break;
    case cudaDevAttrMaxPitch: *value = MaxPitch; break;
    case cudaDevAttrMaxRegistersPerBlock: *value = MaxRegistersPerBlock; break;
    case cudaDevAttrClockRate: *value = spec.clockRateKhz; break;
    case cudaDevAttrTextureAlignment: *value = TextureAlignment; break;
    case cudaDevAttrGpuOverlap: *value = 1; break;
    case cudaDevAttrMultiProcessorCount: *value = spec.multiprocessors; break;
    case cudaDevAttrKernelExecTimeout: *value = 0; break;
    case cudaDevAttrIntegrated: *value = 0; break;
    case cudaDevAttrCanMapHostMemory: *value = 1; break;
    case cudaDevAttrComputeMode: *value = 0; break;
    case cudaDevAttrMaxTexture1DWidth: *value = MaxTexture1DWidth; break;
    case cudaDevAttrMaxTexture2DWidth: *value = MaxTexture2DWidth; break;
    case cudaDevAttrMaxTexture2DHeight: *value = MaxTexture2DHeight; break;
    case cudaDevAttrMaxTexture3DWidth: *value = MaxTexture3DWidth; break;
    case cudaDevAttrMaxTexture3DHeight: *value = MaxTexture3DHeight; break;
    case cudaDevAttrMaxTexture3DDepth: *value = MaxTexture3DDepth; break;
    case cudaDevAttrMaxTexture2DLayeredWidth: *value = MaxTexture2DLayeredWidth; break;
    case cudaDevAttrMaxTexture2DLayeredHeight: *value = MaxTexture2DLayeredHeight; break;
    case cudaDevAttrMaxTexture2DLayeredLayers: *value = MaxTexture2DLayeredLayers; break;
    case cudaDevAttrSurfaceAlignment: *value = SurfaceAlignment; break;
    case cudaDevAttrConcurrentKernels: *value = 1; break;
    case cudaDevAttrEccEnabled: *value = 0; break;
    case cudaDevAttrPciBusId: *value = static_cast<int>(gemstone::devicePciAddress(physicalDevice(device)).bus); break;
    case cudaDevAttrPciDeviceId: *value = static_cast<int>(gemstone::devicePciAddress(physicalDevice(device)).device); break;
    case cudaDevAttrTccDriver: *value = 0; break;
    case cudaDevAttrMemoryClockRate: *value = spec.memoryClockRateKhz; break;
    case cudaDevAttrGlobalMemoryBusWidth: *value = targetMemory().busWidthBits; break;
    case cudaDevAttrL2CacheSize: *value = targetMemory().l2Bytes; break;
    case cudaDevAttrMaxThreadsPerMultiProcessor: *value = activeTargetLimits().maxWarpsPerMultiprocessor * WarpSize; break;
    case cudaDevAttrAsyncEngineCount: *value = AsyncEngineCount; break;
    case cudaDevAttrUnifiedAddressing: *value = 1; break;
    case cudaDevAttrMaxTexture1DLayeredWidth: *value = MaxTexture1DLayeredWidth; break;
    case cudaDevAttrMaxTexture1DLayeredLayers: *value = MaxTexture1DLayeredLayers; break;
    case cudaDevAttrMaxTexture2DGatherWidth: *value = MaxTexture2DGatherWidth; break;
    case cudaDevAttrMaxTexture2DGatherHeight: *value = MaxTexture2DGatherHeight; break;
    case cudaDevAttrMaxTexture3DWidthAlt: *value = MaxTexture3DWidth; break;
    case cudaDevAttrMaxTexture3DHeightAlt: *value = MaxTexture3DHeight; break;
    case cudaDevAttrMaxTexture3DDepthAlt: *value = MaxTexture3DDepth; break;
    case cudaDevAttrPciDomainId: *value = static_cast<int>(gemstone::devicePciAddress(physicalDevice(device)).domain); break;
    case cudaDevAttrTexturePitchAlignment: *value = TexturePitchAlignment; break;
    case cudaDevAttrMaxTextureCubemapWidth: *value = MaxTextureCubemapWidth; break;
    case cudaDevAttrMaxTextureCubemapLayeredWidth: *value = MaxTextureCubemapLayeredWidth; break;
    case cudaDevAttrMaxTextureCubemapLayeredLayers: *value = MaxTextureCubemapLayeredLayers; break;
    case cudaDevAttrMaxSurface1DWidth: *value = MaxSurface1DWidth; break;
    case cudaDevAttrMaxSurface2DWidth: *value = MaxSurface2DWidth; break;
    case cudaDevAttrMaxSurface2DHeight: *value = MaxSurface2DHeight; break;
    case cudaDevAttrMaxSurface3DWidth: *value = MaxSurface3DWidth; break;
    case cudaDevAttrMaxSurface3DHeight: *value = MaxSurface3DHeight; break;
    case cudaDevAttrMaxSurface3DDepth: *value = MaxSurface3DDepth; break;
    case cudaDevAttrMaxSurface1DLayeredWidth: *value = MaxSurface1DLayeredWidth; break;
    case cudaDevAttrMaxSurface1DLayeredLayers: *value = MaxSurface1DLayeredLayers; break;
    case cudaDevAttrMaxSurface2DLayeredWidth: *value = MaxSurface2DLayeredWidth; break;
    case cudaDevAttrMaxSurface2DLayeredHeight: *value = MaxSurface2DLayeredHeight; break;
    case cudaDevAttrMaxSurface2DLayeredLayers: *value = MaxSurface2DLayeredLayers; break;
    case cudaDevAttrMaxSurfaceCubemapWidth: *value = MaxSurfaceCubemapWidth; break;
    case cudaDevAttrMaxSurfaceCubemapLayeredWidth: *value = MaxSurfaceCubemapLayeredWidth; break;
    case cudaDevAttrMaxSurfaceCubemapLayeredLayers: *value = MaxSurfaceCubemapLayeredLayers; break;
    case cudaDevAttrMaxTexture1DLinearWidth: *value = MaxTexture1DLinearWidth; break;
    case cudaDevAttrMaxTexture2DLinearWidth: *value = MaxTexture2DLinearWidth; break;
    case cudaDevAttrMaxTexture2DLinearHeight: *value = MaxTexture2DLinearHeight; break;
    case cudaDevAttrMaxTexture2DLinearPitch: *value = MaxTexture2DLinearPitch; break;
    case cudaDevAttrMaxTexture2DMipmappedWidth: *value = MaxTexture2DMipmappedWidth; break;
    case cudaDevAttrMaxTexture2DMipmappedHeight: *value = MaxTexture2DMipmappedHeight; break;
    case cudaDevAttrComputeCapabilityMajor: *value = computeCapability().first; break;
    case cudaDevAttrComputeCapabilityMinor: *value = computeCapability().second; break;
    case cudaDevAttrMaxTexture1DMipmappedWidth: *value = MaxTexture1DMipmappedWidth; break;
    case cudaDevAttrStreamPrioritiesSupported: *value = 1; break;
    case cudaDevAttrGlobalL1CacheSupported: *value = 1; break;
    case cudaDevAttrLocalL1CacheSupported: *value = 1; break;
    case cudaDevAttrMaxSharedMemoryPerMultiprocessor: *value = activeTargetLimits().maxSharedMemoryPerMultiprocessor; break;
    case cudaDevAttrMaxRegistersPerMultiprocessor: *value = MaxRegistersPerMultiprocessor; break;
    case cudaDevAttrManagedMemory: *value = 1; break;
    case cudaDevAttrIsMultiGpuBoard: *value = 0; break;
    case cudaDevAttrMultiGpuBoardGroupID: *value = 0; break;
    case cudaDevAttrHostNativeAtomicSupported: *value = 1; break;
    case cudaDevAttrSingleToDoublePrecisionPerfRatio: *value = SingleToDoublePrecisionPerfRatio; break;
    // Managed, pinned and registered allocations share the native atomic path.
    // Ordinary pageable memory is an experimental opt-in through GEMSTONE_SYSTEM_PAGING_ON.
    case cudaDevAttrPageableMemoryAccess: *value = 0; break;
    case cudaDevAttrConcurrentManagedAccess: *value = 1; break;
    case cudaDevAttrComputePreemptionSupported: *value = 1; break;
    case cudaDevAttrCanUseHostPointerForRegisteredMem: *value = 1; break;
    case cudaDevAttrCooperativeLaunch: *value = 1; break;
    case cudaDevAttrReserved96: *value = 0; break;
    case cudaDevAttrMaxSharedMemoryPerBlockOptin: *value = activeTargetLimits().maxSharedMemoryPerBlock; break;
    case cudaDevAttrPageableMemoryAccessUsesHostPageTables: *value = 0; break;
    case cudaDevAttrDirectManagedMemAccessFromHost: *value = 0; break;
    case cudaDevAttrMaxPersistingL2CacheSize: *value = targetMemory().persistingL2Bytes.value_or(MaxPersistingL2CacheSize); break;
    case cudaDevAttrMaxAccessPolicyWindowSize: *value = MaxAccessPolicyWindowSize; break;
    case cudaDevAttrMemoryPoolsSupported: *value = 1; break;
    case cudaDevAttrMemoryPoolSupportedHandleTypes:
      *value = gemstone::platform::shareableSharedMemory() ? cudaMemHandleTypePosixFileDescriptor : 0;
      break;
    case cudaDevAttrMaxBlocksPerMultiprocessor: *value = activeTargetLimits().maxBlocksPerMultiprocessor; break;
    case cudaDevAttrReservedSharedMemoryPerBlock: *value = activeTargetLimits().reservedSharedMemoryPerBlock; break;
    case cudaDevAttrClusterLaunch: *value = activeTargetLimits().clusterLaunch ? 1 : 0; break;
    case cudaDevAttrHostRegisterSupported: *value = 1; break;
    default: *value = 0; break;
  }
  return cudaSuccess;
}

cudaError_t cudaGetDeviceProperties(cudaDeviceProp *properties, int device) {
  if (!properties || !validDevice(device)) return cudaErrorInvalidValue;
  const auto spec = deviceSpec();
  const auto attribute = [device](cudaDeviceAttr which) {
    int value = 0;
    (void)cudaDeviceGetAttribute(&value, which, device);
    return value;
  };
  std::memset(properties, 0, sizeof(*properties));
  const auto name = deviceName();
  std::memcpy(properties->name, name.data(), std::min(name.size(), sizeof(properties->name) - 1));
  const auto uuid = gemstone::deviceUuid(physicalDevice(device));
  std::memcpy(properties->uuid.bytes, uuid.data(), std::min(uuid.size(), sizeof(properties->uuid.bytes)));
  properties->totalGlobalMem = spec.totalGlobalMemoryBytes;
  properties->sharedMemPerBlock = attribute(cudaDevAttrMaxSharedMemoryPerBlock);
  properties->regsPerBlock = attribute(cudaDevAttrMaxRegistersPerBlock);
  properties->warpSize = attribute(cudaDevAttrWarpSize);
  properties->memPitch = attribute(cudaDevAttrMaxPitch);
  properties->maxThreadsPerBlock = attribute(cudaDevAttrMaxThreadsPerBlock);
  properties->maxThreadsDim[0] = attribute(cudaDevAttrMaxBlockDimX);
  properties->maxThreadsDim[1] = attribute(cudaDevAttrMaxBlockDimY);
  properties->maxThreadsDim[2] = attribute(cudaDevAttrMaxBlockDimZ);
  properties->maxGridSize[0] = attribute(cudaDevAttrMaxGridDimX);
  properties->maxGridSize[1] = attribute(cudaDevAttrMaxGridDimY);
  properties->maxGridSize[2] = attribute(cudaDevAttrMaxGridDimZ);
  properties->totalConstMem = attribute(cudaDevAttrTotalConstantMemory);
  std::tie(properties->major, properties->minor) = computeCapability();
  properties->textureAlignment = attribute(cudaDevAttrTextureAlignment);
  properties->texturePitchAlignment = attribute(cudaDevAttrTexturePitchAlignment);
  properties->multiProcessorCount = spec.multiprocessors;
  properties->integrated = attribute(cudaDevAttrIntegrated);
  properties->canMapHostMemory = attribute(cudaDevAttrCanMapHostMemory);
  properties->maxTexture1D = attribute(cudaDevAttrMaxTexture1DWidth);
  properties->maxTexture1DMipmap = attribute(cudaDevAttrMaxTexture1DMipmappedWidth);
  properties->maxTexture2D[0] = attribute(cudaDevAttrMaxTexture2DWidth);
  properties->maxTexture2D[1] = attribute(cudaDevAttrMaxTexture2DHeight);
  properties->maxTexture2DMipmap[0] = attribute(cudaDevAttrMaxTexture2DMipmappedWidth);
  properties->maxTexture2DMipmap[1] = attribute(cudaDevAttrMaxTexture2DMipmappedHeight);
  properties->maxTexture2DLinear[0] = attribute(cudaDevAttrMaxTexture2DLinearWidth);
  properties->maxTexture2DLinear[1] = attribute(cudaDevAttrMaxTexture2DLinearHeight);
  properties->maxTexture2DLinear[2] = attribute(cudaDevAttrMaxTexture2DLinearPitch);
  properties->maxTexture2DGather[0] = attribute(cudaDevAttrMaxTexture2DGatherWidth);
  properties->maxTexture2DGather[1] = attribute(cudaDevAttrMaxTexture2DGatherHeight);
  properties->maxTexture3D[0] = attribute(cudaDevAttrMaxTexture3DWidth);
  properties->maxTexture3D[1] = attribute(cudaDevAttrMaxTexture3DHeight);
  properties->maxTexture3D[2] = attribute(cudaDevAttrMaxTexture3DDepth);
  properties->maxTexture3DAlt[0] = attribute(cudaDevAttrMaxTexture3DWidthAlt);
  properties->maxTexture3DAlt[1] = attribute(cudaDevAttrMaxTexture3DHeightAlt);
  properties->maxTexture3DAlt[2] = attribute(cudaDevAttrMaxTexture3DDepthAlt);
  properties->maxTextureCubemap = attribute(cudaDevAttrMaxTextureCubemapWidth);
  properties->maxTexture1DLayered[0] = attribute(cudaDevAttrMaxTexture1DLayeredWidth);
  properties->maxTexture1DLayered[1] = attribute(cudaDevAttrMaxTexture1DLayeredLayers);
  properties->maxTexture2DLayered[0] = attribute(cudaDevAttrMaxTexture2DLayeredWidth);
  properties->maxTexture2DLayered[1] = attribute(cudaDevAttrMaxTexture2DLayeredHeight);
  properties->maxTexture2DLayered[2] = attribute(cudaDevAttrMaxTexture2DLayeredLayers);
  properties->maxTextureCubemapLayered[0] = attribute(cudaDevAttrMaxTextureCubemapLayeredWidth);
  properties->maxTextureCubemapLayered[1] = attribute(cudaDevAttrMaxTextureCubemapLayeredLayers);
  properties->maxSurface1D = attribute(cudaDevAttrMaxSurface1DWidth);
  properties->maxSurface2D[0] = attribute(cudaDevAttrMaxSurface2DWidth);
  properties->maxSurface2D[1] = attribute(cudaDevAttrMaxSurface2DHeight);
  properties->maxSurface3D[0] = attribute(cudaDevAttrMaxSurface3DWidth);
  properties->maxSurface3D[1] = attribute(cudaDevAttrMaxSurface3DHeight);
  properties->maxSurface3D[2] = attribute(cudaDevAttrMaxSurface3DDepth);
  properties->maxSurface1DLayered[0] = attribute(cudaDevAttrMaxSurface1DLayeredWidth);
  properties->maxSurface1DLayered[1] = attribute(cudaDevAttrMaxSurface1DLayeredLayers);
  properties->maxSurface2DLayered[0] = attribute(cudaDevAttrMaxSurface2DLayeredWidth);
  properties->maxSurface2DLayered[1] = attribute(cudaDevAttrMaxSurface2DLayeredHeight);
  properties->maxSurface2DLayered[2] = attribute(cudaDevAttrMaxSurface2DLayeredLayers);
  properties->maxSurfaceCubemap = attribute(cudaDevAttrMaxSurfaceCubemapWidth);
  properties->maxSurfaceCubemapLayered[0] = attribute(cudaDevAttrMaxSurfaceCubemapLayeredWidth);
  properties->maxSurfaceCubemapLayered[1] = attribute(cudaDevAttrMaxSurfaceCubemapLayeredLayers);
  properties->surfaceAlignment = attribute(cudaDevAttrSurfaceAlignment);
  properties->concurrentKernels = attribute(cudaDevAttrConcurrentKernels);
  properties->ECCEnabled = attribute(cudaDevAttrEccEnabled);
  properties->pciBusID = attribute(cudaDevAttrPciBusId);
  properties->pciDeviceID = attribute(cudaDevAttrPciDeviceId);
  properties->pciDomainID = attribute(cudaDevAttrPciDomainId);
  properties->tccDriver = attribute(cudaDevAttrTccDriver);
  properties->asyncEngineCount = attribute(cudaDevAttrAsyncEngineCount);
  properties->unifiedAddressing = attribute(cudaDevAttrUnifiedAddressing);
  properties->memoryBusWidth = attribute(cudaDevAttrGlobalMemoryBusWidth);
  properties->l2CacheSize = attribute(cudaDevAttrL2CacheSize);
  properties->persistingL2CacheMaxSize = attribute(cudaDevAttrMaxPersistingL2CacheSize);
  properties->maxThreadsPerMultiProcessor = attribute(cudaDevAttrMaxThreadsPerMultiProcessor);
  properties->streamPrioritiesSupported = attribute(cudaDevAttrStreamPrioritiesSupported);
  properties->globalL1CacheSupported = attribute(cudaDevAttrGlobalL1CacheSupported);
  properties->localL1CacheSupported = attribute(cudaDevAttrLocalL1CacheSupported);
  properties->sharedMemPerMultiprocessor = attribute(cudaDevAttrMaxSharedMemoryPerMultiprocessor);
  properties->regsPerMultiprocessor = attribute(cudaDevAttrMaxRegistersPerMultiprocessor);
  properties->managedMemory = attribute(cudaDevAttrManagedMemory);
  properties->isMultiGpuBoard = attribute(cudaDevAttrIsMultiGpuBoard);
  properties->multiGpuBoardGroupID = attribute(cudaDevAttrMultiGpuBoardGroupID);
  properties->hostNativeAtomicSupported = attribute(cudaDevAttrHostNativeAtomicSupported);
  properties->pageableMemoryAccess = attribute(cudaDevAttrPageableMemoryAccess);
  properties->concurrentManagedAccess = attribute(cudaDevAttrConcurrentManagedAccess);
  properties->computePreemptionSupported = attribute(cudaDevAttrComputePreemptionSupported);
  properties->canUseHostPointerForRegisteredMem = attribute(cudaDevAttrCanUseHostPointerForRegisteredMem);
  properties->cooperativeLaunch = attribute(cudaDevAttrCooperativeLaunch);
  properties->sharedMemPerBlockOptin = attribute(cudaDevAttrMaxSharedMemoryPerBlockOptin);
  properties->pageableMemoryAccessUsesHostPageTables = attribute(cudaDevAttrPageableMemoryAccessUsesHostPageTables);
  properties->directManagedMemAccessFromHost = attribute(cudaDevAttrDirectManagedMemAccessFromHost);
  properties->maxBlocksPerMultiProcessor = attribute(cudaDevAttrMaxBlocksPerMultiprocessor);
  properties->accessPolicyMaxWindowSize = attribute(cudaDevAttrMaxAccessPolicyWindowSize);
  properties->reservedSharedMemPerBlock = attribute(cudaDevAttrReservedSharedMemoryPerBlock);
  properties->hostRegisterSupported = attribute(cudaDevAttrHostRegisterSupported);
  properties->sparseCudaArraySupported = attribute(cudaDevAttrSparseCudaArraySupported);
  properties->hostRegisterReadOnlySupported = attribute(cudaDevAttrHostRegisterReadOnlySupported);
  properties->timelineSemaphoreInteropSupported = attribute(cudaDevAttrTimelineSemaphoreInteropSupported);
  properties->memoryPoolsSupported = attribute(cudaDevAttrMemoryPoolsSupported);
  properties->memoryPoolSupportedHandleTypes = attribute(cudaDevAttrMemoryPoolSupportedHandleTypes);
  properties->deferredMappingCudaArraySupported = attribute(cudaDevAttrDeferredMappingCudaArraySupported);
  properties->ipcEventSupported = attribute(cudaDevAttrIpcEventSupport);
  properties->clusterLaunch = attribute(cudaDevAttrClusterLaunch);
  properties->mpsEnabled = attribute(cudaDevAttrMpsEnabled);
  properties->hostNumaId = attribute(cudaDevAttrHostNumaId);
  properties->hostNumaMultinodeIpcSupported = attribute(cudaDevAttrHostNumaMultinodeIpcSupported);
  return cudaSuccess;
}

__attribute__((visibility("hidden"))) cudaError_t cudaGetDeviceProperties11(void *properties, int device) {
  if (!properties || !validDevice(device)) return cudaErrorInvalidValue;
  cudaDeviceProp filled{};
  if (const auto status = cudaGetDeviceProperties(&filled, device); status != cudaSuccess) return status;
  const auto legacy = legacyDeviceProperties12(filled);
  std::memcpy(properties, &legacy, offsetof(DeviceProperties12, hostRegisterSupported));
  return cudaSuccess;
}

__attribute__((visibility("hidden"))) cudaError_t cudaGetDevicePropertiesV2(void *properties, int device) {
  if (!properties || !validDevice(device)) return cudaErrorInvalidValue;
  cudaDeviceProp filled{};
  if (const auto status = cudaGetDeviceProperties(&filled, device); status != cudaSuccess) return status;
  const auto legacy = legacyDeviceProperties12(filled);
  std::memcpy(properties, &legacy, sizeof legacy);
  return cudaSuccess;
}

__attribute__((visibility("hidden"))) cudaError_t cudaGraphNodeGetDependencies11(cudaGraphNode_t node, cudaGraphNode_t *dependencies,
                                                                                 size_t *count) {
  return runtimeStatus(cuGraphNodeGetDependencies_v2(node, dependencies, nullptr, count));
}

cudaError_t cudaFuncSetAttribute(const void *function, cudaFuncAttribute attribute, int value) {
  if (!function || attribute >= cudaFuncAttributeMax) return cudaErrorInvalidValue;
  Function *entry = nullptr;
  if (const auto status = functionAttributeTarget(function, &entry); status != CUDA_SUCCESS) return runtimeStatus(status);
  return runtimeStatus(setFunctionAttribute(*entry, static_cast<CUfunction_attribute>(attribute), value));
}

cudaError_t cudaFuncSetCacheConfig(const void *function, cudaFuncCache config) {
  if (!function) return cudaErrorInvalidDeviceFunction;
  if (config != cudaFuncCachePreferNone && config != cudaFuncCachePreferShared && config != cudaFuncCachePreferL1
      && config != cudaFuncCachePreferEqual)
    return cudaErrorInvalidValue;
  return cudaSuccess;
}

// Unversioned like cudaGetDeviceProperties; the leading fields are common to every runtime generation.
cudaError_t cudaFuncGetAttributes(cudaFuncAttributes *attributes, const void *function) {
  if (!attributes || !function) return cudaErrorInvalidValue;
  std::memset(attributes, 0, offsetof(cudaFuncAttributes, preferredShmemCarveout) + sizeof(attributes->preferredShmemCarveout));
  CUfunction kernel = nullptr;
  const auto registered = registeredKernel(function, &kernel);
  if (registered && *registered != CUDA_SUCCESS) return runtimeStatus(*registered);
  const auto *const entry = findFunction(registered ? kernel : function);
  if (!entry) return cudaErrorInvalidDeviceFunction;
  if (const auto status = functionMaxThreads(function, &attributes->maxThreadsPerBlock); status != CUDA_SUCCESS)
    return runtimeStatus(status);
  if (const auto status = functionField(function, &Function::registerCount, &attributes->numRegs); status != CUDA_SUCCESS)
    return runtimeStatus(status);
  const auto version = functionVersion(function);
  if (!version) return cudaErrorSymbolNotFound;
  attributes->ptxVersion = *version;
  attributes->binaryVersion = *version;
  attributes->maxDynamicSharedSizeBytes = effectiveMaxDynamicShared(*entry);
  {
    const std::scoped_lock lock{stateMutex};
    attributes->preferredShmemCarveout = entry->preferredCarveout.value_or(cudaSharedmemCarveoutDefault);
  }
  return cudaSuccess;
}

cudaError_t cudaOccupancyMaxActiveBlocksPerMultiprocessor(int *blocks, const void *function, int blockSize, size_t dynamicShared) {
  if (!blocks || !function || blockSize <= 0) return cudaErrorInvalidValue;
  CUfunction kernel = nullptr;
  const auto status = registeredKernel(function, &kernel);
  if (!status) return cudaErrorInvalidDeviceFunction;
  if (*status != CUDA_SUCCESS) return runtimeStatus(*status);
  return runtimeStatus(cuOccupancyMaxActiveBlocksPerMultiprocessor(blocks, kernel, blockSize, dynamicShared));
}

cudaError_t cudaOccupancyMaxActiveBlocksPerMultiprocessorWithFlags(int *blocks, const void *function, int blockSize, size_t dynamicShared,
                                                                   unsigned flags) {
  if (!blocks || !function || blockSize <= 0) return cudaErrorInvalidValue;
  CUfunction kernel = nullptr;
  const auto status = registeredKernel(function, &kernel);
  if (!status) return cudaErrorInvalidDeviceFunction;
  if (*status != CUDA_SUCCESS) return runtimeStatus(*status);
  return runtimeStatus(cuOccupancyMaxActiveBlocksPerMultiprocessorWithFlags(blocks, kernel, blockSize, dynamicShared, flags));
}

cudaError_t cudaOccupancyAvailableDynamicSMemPerBlock(size_t *bytes, const void *function, int blocks, int blockSize) {
  if (!bytes || !function || blocks <= 0 || blockSize <= 0) return cudaErrorInvalidValue;
  CUfunction kernel = nullptr;
  const auto status = registeredKernel(function, &kernel);
  if (!status) return cudaErrorInvalidDeviceFunction;
  if (*status != CUDA_SUCCESS) return runtimeStatus(*status);
  return runtimeStatus(cuOccupancyAvailableDynamicSMemPerBlock(bytes, kernel, blocks, blockSize));
}

namespace {

CUlaunchConfig driverLaunchConfig(const cudaLaunchConfig_t &config) {
  return {.gridDimX = config.gridDim.x,
          .gridDimY = config.gridDim.y,
          .gridDimZ = config.gridDim.z,
          .blockDimX = config.blockDim.x,
          .blockDimY = config.blockDim.y,
          .blockDimZ = config.blockDim.z,
          .sharedMemBytes = static_cast<unsigned>(config.dynamicSmemBytes),
          .hStream = config.stream,
          .attrs = reinterpret_cast<CUlaunchAttribute *>(config.attrs),
          .numAttrs = config.numAttrs};
}

} // namespace

cudaError_t cudaOccupancyMaxActiveClusters(int *clusters, const void *function, const cudaLaunchConfig_t *config) {
  if (!clusters || !function || !config) return cudaErrorInvalidValue;
  CUfunction kernel = nullptr;
  const auto status = registeredKernel(function, &kernel);
  if (!status) return cudaErrorInvalidDeviceFunction;
  if (*status != CUDA_SUCCESS) return runtimeStatus(*status);
  const CUlaunchConfig driver = driverLaunchConfig(*config);
  return runtimeStatus(cuOccupancyMaxActiveClusters(clusters, kernel, &driver));
}

cudaError_t cudaOccupancyMaxPotentialClusterSize(int *clusterSize, const void *function, const cudaLaunchConfig_t *config) {
  if (!clusterSize || !function || !config) return cudaErrorInvalidValue;
  CUfunction kernel = nullptr;
  const auto status = registeredKernel(function, &kernel);
  if (!status) return cudaErrorInvalidDeviceFunction;
  if (*status != CUDA_SUCCESS) return runtimeStatus(*status);
  const CUlaunchConfig driver = driverLaunchConfig(*config);
  return runtimeStatus(cuOccupancyMaxPotentialClusterSize(clusterSize, kernel, &driver));
}

cudaError_t cudaMalloc(void **pointer, size_t size) {
  if (!pointer) return cudaErrorInvalidValue;
  if (const auto status = ensureRuntimeContext(); status != CUDA_SUCCESS) return runtimeStatus(status);
  CUdeviceptr device = 0;
  const auto status = size == 0 ? CUDA_SUCCESS : cuMemAlloc_v2(&device, size);
  *pointer = reinterpret_cast<void *>(device);
  return runtimeStatus(status);
}

cudaError_t cudaFree(void *pointer) {
  const auto status = ensureRuntimeContext();
  return runtimeStatus(status == CUDA_SUCCESS ? cuMemFree_v2(reinterpret_cast<uintptr_t>(pointer)) : status);
}

cudaError_t cudaMallocPitch(void **pointer, size_t *pitch, size_t width, size_t height) {
  if (!pointer || !pitch) return cudaErrorInvalidValue;
  if (const auto status = ensureRuntimeContext(); status != CUDA_SUCCESS) return runtimeStatus(status);
  CUdeviceptr device = 0;
  const auto status = cuMemAllocPitch_v2(&device, pitch, width, height, 0);
  *pointer = reinterpret_cast<void *>(device);
  return runtimeStatus(status);
}

cudaError_t cudaMemGetInfo(size_t *freeBytes, size_t *totalBytes) {
  const auto status = ensureRuntimeContext();
  return runtimeStatus(status == CUDA_SUCCESS ? cuMemGetInfo_v2(freeBytes, totalBytes) : status);
}

cudaError_t cudaMalloc3D(cudaPitchedPtr *pitched, cudaExtent extent) {
  if (!pitched) return cudaErrorInvalidValue;
  if (extent.width == 0 || extent.height == 0 || extent.depth == 0) {
    *pitched = {.ptr = nullptr, .pitch = 0, .xsize = extent.width, .ysize = extent.height};
    return cudaSuccess;
  }
  if (const auto status = ensureRuntimeContext(); status != CUDA_SUCCESS) return runtimeStatus(status);
  CUdeviceptr device = 0;
  size_t pitch = 0;
  const auto status = extent.height > SIZE_MAX / extent.depth
                          ? CUDA_ERROR_OUT_OF_MEMORY
                          : cuMemAllocPitch_v2(&device, &pitch, extent.width, extent.height * extent.depth, 0);
  pitched->ptr = reinterpret_cast<void *>(device);
  pitched->pitch = status == CUDA_SUCCESS ? pitch : extent.width;
  if (status == CUDA_SUCCESS) {
    pitched->xsize = extent.width;
    pitched->ysize = extent.height;
  }
  return runtimeStatus(status);
}

cudaError_t cudaMallocAsync(void **pointer, size_t size, cudaStream_t stream) {
  if (!pointer) return cudaErrorInvalidValue;
  if (const auto status = ensureRuntimeContext(); status != CUDA_SUCCESS) return runtimeStatus(status);
  CUdeviceptr device = 0;
  const auto status = cuMemAllocAsync(&device, size, stream);
  *pointer = reinterpret_cast<void *>(device);
  return runtimeStatus(status);
}

cudaError_t cudaFreeAsync(void *pointer, cudaStream_t stream) {
  return runtimeStatus(cuMemFreeAsync(reinterpret_cast<uintptr_t>(pointer), stream));
}

cudaError_t cudaMallocFromPoolAsync(void **pointer, size_t size, cudaMemPool_t pool, cudaStream_t stream) {
  if (!pointer) return cudaErrorInvalidValue;
  if (const auto status = ensureRuntimeContext(); status != CUDA_SUCCESS) return runtimeStatus(status);
  CUdeviceptr device = 0;
  const auto status = cuMemAllocFromPoolAsync(&device, size, reinterpret_cast<CUmemoryPool>(pool), stream);
  if (status == CUDA_SUCCESS) *pointer = reinterpret_cast<void *>(device);
  return runtimeStatus(status);
}

cudaError_t cudaMemPoolCreate(cudaMemPool_t *pool, const cudaMemPoolProps *properties) {
  if (!properties) return cudaErrorInvalidValue;
  const auto status = ensureRuntimeContext();
  return runtimeStatus(status == CUDA_SUCCESS
                           ? cuMemPoolCreate(reinterpret_cast<CUmemoryPool *>(pool), reinterpret_cast<const CUmemPoolProps *>(properties))
                           : status);
}

cudaError_t cudaMemPoolDestroy(cudaMemPool_t pool) {
  const auto status = cuMemPoolDestroy(reinterpret_cast<CUmemoryPool>(pool));
  return status == CUDA_ERROR_INVALID_HANDLE ? cudaErrorInvalidValue : runtimeStatus(status);
}

cudaError_t cudaMemPoolExportToShareableHandle(void *shareableHandle, cudaMemPool_t pool, cudaMemAllocationHandleType handleType,
                                               unsigned flags) {
  return runtimeStatus(cuMemPoolExportToShareableHandle(shareableHandle, reinterpret_cast<CUmemoryPool>(pool),
                                                        static_cast<CUmemAllocationHandleType>(handleType), flags));
}

cudaError_t cudaMemPoolImportFromShareableHandle(cudaMemPool_t *pool, void *shareableHandle, cudaMemAllocationHandleType handleType,
                                                 unsigned flags) {
  const auto status = ensureRuntimeContext();
  return runtimeStatus(status == CUDA_SUCCESS
                           ? cuMemPoolImportFromShareableHandle(reinterpret_cast<CUmemoryPool *>(pool), shareableHandle,
                                                                static_cast<CUmemAllocationHandleType>(handleType), flags)
                           : status);
}

cudaError_t cudaMemPoolExportPointer(cudaMemPoolPtrExportData *data, void *pointer) {
  return runtimeStatus(cuMemPoolExportPointer(reinterpret_cast<CUmemPoolPtrExportData *>(data), reinterpret_cast<uintptr_t>(pointer)));
}

cudaError_t cudaMemPoolImportPointer(void **pointer, cudaMemPool_t pool, cudaMemPoolPtrExportData *data) {
  if (!pointer) return cudaErrorInvalidValue;
  if (const auto status = ensureRuntimeContext(); status != CUDA_SUCCESS) return runtimeStatus(status);
  CUdeviceptr device = 0;
  const auto status =
      cuMemPoolImportPointer(&device, reinterpret_cast<CUmemoryPool>(pool), reinterpret_cast<CUmemPoolPtrExportData *>(data));
  if (status == CUDA_SUCCESS) *pointer = reinterpret_cast<void *>(device);
  return runtimeStatus(status);
}

cudaError_t cudaImportExternalMemory(cudaExternalMemory_t *memory, const cudaExternalMemoryHandleDesc *desc) {
  if (!memory || !desc) return cudaErrorInvalidValue;
  if (const auto status = ensureRuntimeContext(); status != CUDA_SUCCESS) return runtimeStatus(status);
  CUDA_EXTERNAL_MEMORY_HANDLE_DESC driver{};
  driver.type = static_cast<CUexternalMemoryHandleType>(desc->type);
  driver.handle.fd = desc->handle.fd;
  driver.size = desc->size;
  driver.flags = desc->flags;
  return runtimeStatus(cuImportExternalMemory(reinterpret_cast<CUexternalMemory *>(memory), &driver));
}

cudaError_t cudaExternalMemoryGetMappedBuffer(void **pointer, cudaExternalMemory_t memory, const cudaExternalMemoryBufferDesc *desc) {
  if (!pointer || !desc) return cudaErrorInvalidValue;
  if (const auto status = ensureRuntimeContext(); status != CUDA_SUCCESS) return runtimeStatus(status);
  CUDA_EXTERNAL_MEMORY_BUFFER_DESC driver{};
  driver.offset = desc->offset;
  driver.size = desc->size;
  driver.flags = desc->flags;
  CUdeviceptr device = 0;
  const auto status = cuExternalMemoryGetMappedBuffer(&device, reinterpret_cast<CUexternalMemory>(memory), &driver);
  if (status == CUDA_SUCCESS) *pointer = reinterpret_cast<void *>(device);
  return runtimeStatus(status);
}

cudaError_t cudaDestroyExternalMemory(cudaExternalMemory_t memory) {
  return runtimeStatus(cuDestroyExternalMemory(reinterpret_cast<CUexternalMemory>(memory)));
}

cudaError_t cudaImportExternalSemaphore(cudaExternalSemaphore_t *semaphore, const cudaExternalSemaphoreHandleDesc *desc) {
  if (!semaphore || !desc) return cudaErrorInvalidValue;
  if (const auto status = ensureRuntimeContext(); status != CUDA_SUCCESS) return runtimeStatus(status);
  CUDA_EXTERNAL_SEMAPHORE_HANDLE_DESC driver{};
  driver.type = static_cast<CUexternalSemaphoreHandleType>(desc->type);
  driver.handle.fd = desc->handle.fd;
  driver.flags = desc->flags;
  return runtimeStatus(cuImportExternalSemaphore(reinterpret_cast<CUexternalSemaphore *>(semaphore), &driver));
}

cudaError_t cudaSignalExternalSemaphoresAsync(const cudaExternalSemaphore_t *semaphores, const cudaExternalSemaphoreSignalParams *params,
                                              unsigned count, cudaStream_t stream) {
  static_assert(sizeof(cudaExternalSemaphoreSignalParams) == sizeof(CUDA_EXTERNAL_SEMAPHORE_SIGNAL_PARAMS));
  if (const auto status = ensureRuntimeContext(); status != CUDA_SUCCESS) return runtimeStatus(status);
  return runtimeStatus(cuSignalExternalSemaphoresAsync(reinterpret_cast<const CUexternalSemaphore *>(semaphores),
                                                       reinterpret_cast<const CUDA_EXTERNAL_SEMAPHORE_SIGNAL_PARAMS *>(params), count,
                                                       stream));
}

cudaError_t cudaWaitExternalSemaphoresAsync(const cudaExternalSemaphore_t *semaphores, const cudaExternalSemaphoreWaitParams *params,
                                            unsigned count, cudaStream_t stream) {
  static_assert(sizeof(cudaExternalSemaphoreWaitParams) == sizeof(CUDA_EXTERNAL_SEMAPHORE_WAIT_PARAMS));
  if (const auto status = ensureRuntimeContext(); status != CUDA_SUCCESS) return runtimeStatus(status);
  return runtimeStatus(cuWaitExternalSemaphoresAsync(reinterpret_cast<const CUexternalSemaphore *>(semaphores),
                                                     reinterpret_cast<const CUDA_EXTERNAL_SEMAPHORE_WAIT_PARAMS *>(params), count, stream));
}

cudaError_t cudaDestroyExternalSemaphore(cudaExternalSemaphore_t semaphore) {
  return runtimeStatus(cuDestroyExternalSemaphore(reinterpret_cast<CUexternalSemaphore>(semaphore)));
}

cudaError_t cudaDeviceGetDefaultMemPool(cudaMemPool_t *pool, int device) {
  return runtimeStatus(cuDeviceGetDefaultMemPool(reinterpret_cast<CUmemoryPool *>(pool), device));
}

cudaError_t cudaDeviceGetMemPool(cudaMemPool_t *pool, int device) {
  return runtimeStatus(cuDeviceGetMemPool(reinterpret_cast<CUmemoryPool *>(pool), device));
}

cudaError_t cudaDeviceSetMemPool(int device, cudaMemPool_t pool) {
  const auto status = cuDeviceSetMemPool(device, reinterpret_cast<CUmemoryPool>(pool));
  return status == CUDA_ERROR_INVALID_HANDLE ? cudaErrorInvalidValue : runtimeStatus(status);
}

cudaError_t cudaMemPoolSetAttribute(cudaMemPool_t pool, cudaMemPoolAttr attribute, void *value) {
  const auto status = cuMemPoolSetAttribute(reinterpret_cast<CUmemoryPool>(pool), static_cast<CUmemPool_attribute>(attribute), value);
  return status == CUDA_ERROR_INVALID_HANDLE ? cudaErrorInvalidValue : runtimeStatus(status);
}

cudaError_t cudaMemPoolGetAttribute(cudaMemPool_t pool, cudaMemPoolAttr attribute, void *value) {
  const auto status = cuMemPoolGetAttribute(reinterpret_cast<CUmemoryPool>(pool), static_cast<CUmemPool_attribute>(attribute), value);
  return status == CUDA_ERROR_INVALID_HANDLE ? cudaErrorInvalidValue : runtimeStatus(status);
}

cudaError_t cudaMemPoolTrimTo(cudaMemPool_t pool, size_t minimumBytesToKeep) {
  const auto status = cuMemPoolTrimTo(reinterpret_cast<CUmemoryPool>(pool), minimumBytesToKeep);
  return status == CUDA_ERROR_INVALID_HANDLE ? cudaErrorInvalidValue : runtimeStatus(status);
}

cudaError_t cudaMemPoolGetAccess(cudaMemAccessFlags *flags, cudaMemPool_t pool, cudaMemLocation *location) {
  return runtimeStatus(cuMemPoolGetAccess(reinterpret_cast<CUmemAccess_flags *>(flags), reinterpret_cast<CUmemoryPool>(pool),
                                          reinterpret_cast<CUmemLocation *>(location)));
}

cudaError_t cudaMemPoolSetAccess(cudaMemPool_t pool, const cudaMemAccessDesc *descList, size_t count) {
  if (!descList && count == 0) return cudaSuccess;
  return runtimeStatus(
      cuMemPoolSetAccess(reinterpret_cast<CUmemoryPool>(pool), reinterpret_cast<const CUmemAccessDesc *>(descList), count));
}

cudaError_t cudaMallocHost(void **pointer, size_t size) {
  const auto status = ensureRuntimeContext();
  return runtimeStatus(status == CUDA_SUCCESS ? cuMemAllocHost_v2(pointer, size) : status);
}

cudaError_t cudaHostAlloc(void **pointer, size_t size, unsigned flags) {
  const auto status = ensureRuntimeContext();
  return runtimeStatus(status == CUDA_SUCCESS ? cuMemHostAlloc(pointer, size, flags) : status);
}

cudaError_t cudaFreeHost(void *pointer) {
  const auto status = ensureRuntimeContext();
  return runtimeStatus(status == CUDA_SUCCESS ? cuMemFreeHost(pointer) : status);
}

cudaError_t cudaMallocManaged(void **pointer, size_t size, unsigned) {
  if (pointer) *pointer = nullptr;
  const auto status = ensureRuntimeContext();
  return runtimeStatus(status == CUDA_SUCCESS ? mirroredAllocate(pointer, size, false) : status);
}

cudaError_t cudaMemAdvise(const void *pointer, size_t count, cudaMemoryAdvise advice, cudaMemLocation location) {
  if (!pointer) return cudaErrorInvalidValue;
  const CUmemLocation driver{.type = static_cast<CUmemLocationType>(location.type), .id = location.id};
  return runtimeStatus(cuMemAdvise_v2(reinterpret_cast<uintptr_t>(pointer), count, static_cast<CUmem_advise>(advice), driver));
}

cudaError_t cudaMemPrefetchAsync(const void *pointer, size_t count, cudaMemLocation location, unsigned flags, cudaStream_t stream) {
  if (!pointer) return cudaErrorInvalidValue;
  const CUmemLocation driver{.type = static_cast<CUmemLocationType>(location.type), .id = location.id};
  return runtimeStatus(cuMemPrefetchAsync_v2(reinterpret_cast<uintptr_t>(pointer), count, driver, flags, stream));
}

cudaError_t cudaHostRegister(void *pointer, size_t size, unsigned flags) {
  const auto status = ensureRuntimeContext();
  return runtimeStatus(status == CUDA_SUCCESS ? cuMemHostRegister_v2(pointer, size, flags) : status);
}

cudaError_t cudaHostUnregister(void *pointer) {
  const auto status = ensureRuntimeContext();
  return runtimeStatus(status == CUDA_SUCCESS ? cuMemHostUnregister(pointer) : status);
}

cudaError_t cudaHostGetDevicePointer(void **pointer, void *host, unsigned flags) {
  if (!pointer) return cudaErrorInvalidValue;
  CUdeviceptr device = 0;
  const auto status = cuMemHostGetDevicePointer_v2(&device, host, flags);
  if (status == CUDA_SUCCESS) *pointer = reinterpret_cast<void *>(device);
  return runtimeStatus(status);
}

cudaError_t cudaHostGetFlags(unsigned *flags, void *host) { return runtimeStatus(cuMemHostGetFlags(flags, host)); }

cudaError_t cudaIpcGetMemHandle(cudaIpcMemHandle_t *handle, void *devicePointer) {
  if (!handle) return cudaErrorInvalidValue;
  CUipcMemHandle driver{};
  const auto status = cuIpcGetMemHandle(&driver, reinterpret_cast<uintptr_t>(devicePointer));
  if (status == CUDA_SUCCESS) std::memcpy(handle, &driver, sizeof(*handle));
  return runtimeStatus(status);
}

cudaError_t cudaIpcOpenMemHandle(void **devicePointer, cudaIpcMemHandle_t handle, unsigned flags) {
  if (!devicePointer) return cudaErrorInvalidValue;
  CUipcMemHandle driver{};
  std::memcpy(&driver, &handle, sizeof(handle));
  CUdeviceptr pointer = 0;
  const auto status = cuIpcOpenMemHandle_v2(&pointer, driver, flags);
  if (status == CUDA_SUCCESS) *devicePointer = reinterpret_cast<void *>(pointer);
  return runtimeStatus(status);
}

cudaError_t cudaIpcCloseMemHandle(void *devicePointer) {
  return runtimeStatus(cuIpcCloseMemHandle(reinterpret_cast<uintptr_t>(devicePointer)));
}

// The symbol is unversioned: CUDA 11.8 callers allocate the 24-byte common
// prefix, while 13.3 appends reserved fields. Only write the shared prefix.
cudaError_t cudaPointerGetAttributes(cudaPointerAttributes *attributes, const void *pointer) {
  if (!attributes) return cudaErrorInvalidValue;
  const auto metadata = pointer ? pointerMetadata(reinterpret_cast<uintptr_t>(pointer)) : std::nullopt;
  if (!metadata) {
    attributes->type = cudaMemoryTypeUnregistered;
    attributes->device = -1;
    attributes->devicePointer = nullptr;
    attributes->hostPointer = gemstone::apiAddress(pointer);
    return cudaSuccess;
  }
  if (metadata->managed()) attributes->type = cudaMemoryTypeManaged;
  else if (metadata->host()) attributes->type = cudaMemoryTypeHost;
  else attributes->type = cudaMemoryTypeDevice;
  attributes->device = metadata->host() || metadata->managed() ? 0 : metadata->device;
  attributes->devicePointer = gemstone::apiAddress(pointer);
  attributes->hostPointer = metadata->host() || metadata->managed() ? gemstone::apiAddress(pointer) : nullptr;
  return cudaSuccess;
}

namespace {

bool validMemcpyKind(cudaMemcpyKind kind) { return kind >= cudaMemcpyHostToHost && kind <= cudaMemcpyDefault; }

CUresult copyMemory(void *destination, const void *source, size_t size, cudaMemcpyKind kind) {
  switch (kind) {
    case cudaMemcpyHostToDevice: return cuMemcpyHtoD_v2(reinterpret_cast<uintptr_t>(destination), source, size);
    case cudaMemcpyDeviceToHost: return cuMemcpyDtoH_v2(destination, reinterpret_cast<uintptr_t>(source), size);
    case cudaMemcpyDeviceToDevice:
      return cuMemcpyDtoD_v2(reinterpret_cast<uintptr_t>(destination), reinterpret_cast<uintptr_t>(source), size);
    case cudaMemcpyHostToHost:
      if (size == 0) return CUDA_SUCCESS;
      if (!destination || !source) return CUDA_ERROR_INVALID_VALUE;
      std::memcpy(destination, source, size);
      return CUDA_SUCCESS;
    case cudaMemcpyDefault: return cuMemcpy(reinterpret_cast<uintptr_t>(destination), reinterpret_cast<uintptr_t>(source), size);
    default: return CUDA_ERROR_INVALID_VALUE;
  }
}

bool copyMemoryTypes(cudaMemcpyKind kind, const void *source, const void *destination, CUmemorytype *sourceType,
                     CUmemorytype *destinationType) {
  const auto type = [](const void *pointer) {
    const auto metadata = pointerMetadata(reinterpret_cast<uintptr_t>(pointer));
    return !metadata || metadata->host() ? CU_MEMORYTYPE_HOST : CU_MEMORYTYPE_DEVICE;
  };
  switch (kind) {
    case cudaMemcpyHostToHost:
      *sourceType = CU_MEMORYTYPE_HOST;
      *destinationType = CU_MEMORYTYPE_HOST;
      return true;
    case cudaMemcpyHostToDevice:
      *sourceType = CU_MEMORYTYPE_HOST;
      *destinationType = CU_MEMORYTYPE_DEVICE;
      return true;
    case cudaMemcpyDeviceToHost:
      *sourceType = CU_MEMORYTYPE_DEVICE;
      *destinationType = CU_MEMORYTYPE_HOST;
      return true;
    case cudaMemcpyDeviceToDevice:
      *sourceType = CU_MEMORYTYPE_DEVICE;
      *destinationType = CU_MEMORYTYPE_DEVICE;
      return true;
    case cudaMemcpyDefault:
      *sourceType = type(source);
      *destinationType = type(destination);
      return true;
    default: return false;
  }
}

bool copyTo2D(cudaMemcpyKind kind, const void *source, void *destination, size_t sourcePitch, size_t destinationPitch, size_t width,
              size_t height, CUDA_MEMCPY2D *copy) {
  CUmemorytype sourceType = CU_MEMORYTYPE_HOST;
  CUmemorytype destinationType = CU_MEMORYTYPE_HOST;
  if (!copyMemoryTypes(kind, source, destination, &sourceType, &destinationType)) return false;
  *copy = {};
  copy->srcMemoryType = sourceType;
  copy->srcHost = source;
  copy->srcDevice = reinterpret_cast<CUdeviceptr>(source);
  copy->srcPitch = sourcePitch;
  copy->dstMemoryType = destinationType;
  copy->dstHost = destination;
  copy->dstDevice = reinterpret_cast<CUdeviceptr>(destination);
  copy->dstPitch = destinationPitch;
  copy->WidthInBytes = width;
  copy->Height = height;
  return true;
}

cudaError_t copyTo3D(const cudaMemcpy3DParms &params, CUDA_MEMCPY3D *copy) {
  if (!validMemcpyKind(params.kind)) return cudaErrorInvalidMemcpyDirection;
  const bool sourceArray = params.srcArray != nullptr;
  const bool destinationArray = params.dstArray != nullptr;
  if (sourceArray == (params.srcPtr.ptr != nullptr) || destinationArray == (params.dstPtr.ptr != nullptr)) return cudaErrorInvalidValue;
  size_t elementBytes = 1;
  if (sourceArray) {
    const auto *array = arrayOf(reinterpret_cast<CUarray>(params.srcArray));
    if (!array) return cudaErrorInvalidValue;
    elementBytes = formatBytes(array->format) * array->channels;
  } else if (destinationArray) {
    const auto *array = arrayOf(reinterpret_cast<CUarray>(params.dstArray));
    if (!array) return cudaErrorInvalidValue;
    elementBytes = formatBytes(array->format) * array->channels;
  }
  CUmemorytype sourceType = sourceArray ? CU_MEMORYTYPE_ARRAY : CU_MEMORYTYPE_HOST;
  CUmemorytype destinationType = destinationArray ? CU_MEMORYTYPE_ARRAY : CU_MEMORYTYPE_HOST;
  if (!sourceArray || !destinationArray) {
    CUmemorytype typedSource = CU_MEMORYTYPE_HOST;
    CUmemorytype typedDestination = CU_MEMORYTYPE_HOST;
    if (!copyMemoryTypes(params.kind, params.srcPtr.ptr, params.dstPtr.ptr, &typedSource, &typedDestination))
      return cudaErrorInvalidMemcpyDirection;
    if (!sourceArray) sourceType = typedSource;
    if (!destinationArray) destinationType = typedDestination;
  }
  *copy = {};
  if (!sizeMul(params.srcPos.x, elementBytes, &copy->srcXInBytes) || !sizeMul(params.dstPos.x, elementBytes, &copy->dstXInBytes)
      || !sizeMul(params.extent.width, elementBytes, &copy->WidthInBytes))
    return cudaErrorInvalidValue;
  copy->srcY = params.srcPos.y;
  copy->srcZ = params.srcPos.z;
  copy->srcMemoryType = sourceType;
  copy->srcHost = params.srcPtr.ptr;
  copy->srcDevice = reinterpret_cast<CUdeviceptr>(params.srcPtr.ptr);
  copy->srcArray = reinterpret_cast<CUarray>(params.srcArray);
  copy->srcPitch = params.srcPtr.pitch;
  copy->srcHeight = params.srcPtr.ysize;
  copy->dstY = params.dstPos.y;
  copy->dstZ = params.dstPos.z;
  copy->dstMemoryType = destinationType;
  copy->dstHost = params.dstPtr.ptr;
  copy->dstDevice = reinterpret_cast<CUdeviceptr>(params.dstPtr.ptr);
  copy->dstArray = reinterpret_cast<CUarray>(params.dstArray);
  copy->dstPitch = params.dstPtr.pitch;
  copy->dstHeight = params.dstPtr.ysize;
  copy->Height = params.extent.height;
  copy->Depth = params.extent.depth;
  return cudaSuccess;
}

cudaError_t driverKernelNodeParams(const cudaKernelNodeParams &params, CUDA_KERNEL_NODE_PARAMS &driver) {
  CUfunction function = nullptr;
  const auto status = registeredKernel(params.func, &function);
  if (!status) return cudaErrorInvalidDeviceFunction;
  if (*status != CUDA_SUCCESS) return runtimeStatus(*status);
  driver = {.func = function,
            .gridDimX = params.gridDim.x,
            .gridDimY = params.gridDim.y,
            .gridDimZ = params.gridDim.z,
            .blockDimX = params.blockDim.x,
            .blockDimY = params.blockDim.y,
            .blockDimZ = params.blockDim.z,
            .sharedMemBytes = params.sharedMemBytes,
            .kernelParams = params.kernelParams,
            .extra = params.extra,
            .kern = nullptr,
            .ctx = nullptr};
  return cudaSuccess;
}

} // namespace

cudaError_t cudaMemcpy(void *destination, const void *source, size_t size, cudaMemcpyKind kind) {
  if (!validMemcpyKind(kind)) return cudaErrorInvalidMemcpyDirection;
  if (const auto pending = waitCommands(); pending != CUDA_SUCCESS) return runtimeStatus(pending);
  return runtimeStatus(copyMemory(destination, source, size, kind));
}

cudaError_t cudaMemcpyAsync(void *destination, const void *source, size_t size, cudaMemcpyKind kind, cudaStream_t stream) {
  if (!validMemcpyKind(kind)) return cudaErrorInvalidMemcpyDirection;
  switch (kind) {
    case cudaMemcpyHostToDevice: return runtimeStatus(cuMemcpyHtoDAsync_v2(reinterpret_cast<uintptr_t>(destination), source, size, stream));
    case cudaMemcpyDeviceToHost: return runtimeStatus(cuMemcpyDtoHAsync_v2(destination, reinterpret_cast<uintptr_t>(source), size, stream));
    case cudaMemcpyDeviceToDevice:
      return runtimeStatus(
          cuMemcpyDtoDAsync_v2(reinterpret_cast<uintptr_t>(destination), reinterpret_cast<uintptr_t>(source), size, stream));
    case cudaMemcpyDefault:
      return runtimeStatus(cuMemcpyAsync(reinterpret_cast<uintptr_t>(destination), reinterpret_cast<uintptr_t>(source), size, stream));
    case cudaMemcpyHostToHost: {
      if (size != 0 && (!destination || !source)) return cudaErrorInvalidValue;
      const auto queued = enqueueCommand(stream, Kind::Memcpy, [=] { return copyMemory(destination, source, size, kind); });
      return runtimeStatus(awaitHostCopy(stream, queued, true));
    }
    default: return runtimeStatus(enqueueCommand(stream, Kind::Memcpy, [=] { return cudaMemcpy(destination, source, size, kind); }));
  }
}

cudaError_t cudaMemcpy2D(void *destination, size_t destinationPitch, const void *source, size_t sourcePitch, size_t width, size_t height,
                         cudaMemcpyKind kind) {
  if (height > 1 && (sourcePitch < width || destinationPitch < width)) return cudaErrorInvalidPitchValue;
  CUDA_MEMCPY2D copy{};
  if (!copyTo2D(kind, source, destination, sourcePitch, destinationPitch, width, height, &copy)) return cudaErrorInvalidMemcpyDirection;
  return runtimeStatus(cuMemcpy2D_v2(&copy));
}

cudaError_t cudaMemcpy2DAsync(void *destination, size_t destinationPitch, const void *source, size_t sourcePitch, size_t width,
                              size_t height, cudaMemcpyKind kind, cudaStream_t stream) {
  if (height > 1 && (sourcePitch < width || destinationPitch < width)) return cudaErrorInvalidPitchValue;
  CUDA_MEMCPY2D copy{};
  if (!copyTo2D(kind, source, destination, sourcePitch, destinationPitch, width, height, &copy)) return cudaErrorInvalidMemcpyDirection;
  return runtimeStatus(cuMemcpy2DAsync_v2(&copy, stream));
}

cudaError_t cudaMemcpy2DToArray(cudaArray_t destination, size_t widthOffset, size_t heightOffset, const void *source, size_t sourcePitch,
                                size_t width, size_t height, cudaMemcpyKind kind) {
  if (height > 1 && sourcePitch < width) return cudaErrorInvalidPitchValue;
  CUDA_MEMCPY2D copy{};
  if (!copyTo2D(kind, source, nullptr, sourcePitch, 0, width, height, &copy)) return cudaErrorInvalidMemcpyDirection;
  copy.dstMemoryType = CU_MEMORYTYPE_ARRAY;
  copy.dstArray = reinterpret_cast<CUarray>(destination);
  copy.dstXInBytes = widthOffset;
  copy.dstY = heightOffset;
  return runtimeStatus(cuMemcpy2D_v2(&copy));
}

cudaError_t cudaMemcpy2DToArrayAsync(cudaArray_t destination, size_t widthOffset, size_t heightOffset, const void *source,
                                     size_t sourcePitch, size_t width, size_t height, cudaMemcpyKind kind, cudaStream_t stream) {
  if (height > 1 && sourcePitch < width) return cudaErrorInvalidPitchValue;
  CUDA_MEMCPY2D copy{};
  if (!copyTo2D(kind, source, nullptr, sourcePitch, 0, width, height, &copy)) return cudaErrorInvalidMemcpyDirection;
  copy.dstMemoryType = CU_MEMORYTYPE_ARRAY;
  copy.dstArray = reinterpret_cast<CUarray>(destination);
  copy.dstXInBytes = widthOffset;
  copy.dstY = heightOffset;
  return runtimeStatus(cuMemcpy2DAsync_v2(&copy, stream));
}

cudaError_t cudaMemcpyToArray(cudaArray_t destination, size_t widthOffset, size_t heightOffset, const void *source, size_t count,
                              cudaMemcpyKind kind) {
  const auto *array = arrayOf(reinterpret_cast<CUarray>(destination));
  if (!array || (!source && count != 0)) return cudaErrorInvalidValue;
  if (count == 0) return cudaSuccess;
  const size_t elementBytes = formatBytes(array->format) * array->channels;
  if (elementBytes == 0 || array->width > std::numeric_limits<size_t>::max() / elementBytes) return cudaErrorInvalidValue;
  const size_t rowBytes = array->width * elementBytes;
  if (array->dimensions <= 1) return cudaMemcpy2DToArray(destination, widthOffset, 0, source, count, count, 1, kind);
  if (widthOffset > rowBytes) return cudaErrorInvalidValue;
  const auto *bytes = static_cast<const unsigned char *>(source);
  size_t remaining = count;
  size_t row = heightOffset;
  if (widthOffset != 0) {
    const size_t chunk = std::min(remaining, rowBytes - widthOffset);
    if (const auto status = cudaMemcpy2DToArray(destination, widthOffset, row, bytes, chunk, chunk, 1, kind); status != cudaSuccess)
      return status;
    bytes += chunk;
    remaining -= chunk;
    ++row;
  }
  if (remaining >= rowBytes) {
    const size_t rows = remaining / rowBytes;
    if (const auto status = cudaMemcpy2DToArray(destination, 0, row, bytes, rowBytes, rowBytes, rows, kind); status != cudaSuccess)
      return status;
    bytes += rows * rowBytes;
    remaining -= rows * rowBytes;
    row += rows;
  }
  if (remaining != 0) return cudaMemcpy2DToArray(destination, 0, row, bytes, remaining, remaining, 1, kind);
  return cudaSuccess;
}

cudaError_t cudaMemcpy2DFromArray(void *destination, size_t destinationPitch, cudaArray_const_t source, size_t widthOffset,
                                  size_t heightOffset, size_t width, size_t height, cudaMemcpyKind kind) {
  if (height > 1 && destinationPitch < width) return cudaErrorInvalidPitchValue;
  CUDA_MEMCPY2D copy{};
  if (!copyTo2D(kind, nullptr, destination, 0, destinationPitch, width, height, &copy)) return cudaErrorInvalidMemcpyDirection;
  copy.srcMemoryType = CU_MEMORYTYPE_ARRAY;
  copy.srcArray = reinterpret_cast<CUarray>(gemstone::apiAddress(source));
  copy.srcXInBytes = widthOffset;
  copy.srcY = heightOffset;
  return runtimeStatus(cuMemcpy2D_v2(&copy));
}

cudaError_t cudaMemcpy2DArrayToArray(cudaArray_t destination, size_t widthOffsetDestination, size_t heightOffsetDestination,
                                     cudaArray_const_t source, size_t widthOffsetSource, size_t heightOffsetSource, size_t width,
                                     size_t height, cudaMemcpyKind kind) {
  if (kind != cudaMemcpyDeviceToDevice && kind != cudaMemcpyDefault) return cudaErrorInvalidMemcpyDirection;
  CUDA_MEMCPY2D copy{};
  copy.srcMemoryType = CU_MEMORYTYPE_ARRAY;
  copy.srcArray = reinterpret_cast<CUarray>(gemstone::apiAddress(source));
  copy.srcXInBytes = widthOffsetSource;
  copy.srcY = heightOffsetSource;
  copy.dstMemoryType = CU_MEMORYTYPE_ARRAY;
  copy.dstArray = reinterpret_cast<CUarray>(destination);
  copy.dstXInBytes = widthOffsetDestination;
  copy.dstY = heightOffsetDestination;
  copy.WidthInBytes = width;
  copy.Height = height;
  return runtimeStatus(cuMemcpy2D_v2(&copy));
}

cudaError_t cudaMemcpy3D(const cudaMemcpy3DParms *params) {
  if (!params) return cudaErrorInvalidValue;
  CUDA_MEMCPY3D copy{};
  if (const auto status = copyTo3D(*params, &copy); status != cudaSuccess) return status;
  return runtimeStatus(cuMemcpy3D_v2(&copy));
}

cudaError_t cudaMemcpy3DAsync(const cudaMemcpy3DParms *params, cudaStream_t stream) {
  if (!params) return cudaErrorInvalidValue;
  CUDA_MEMCPY3D copy{};
  if (const auto status = copyTo3D(*params, &copy); status != cudaSuccess) return status;
  return runtimeStatus(cuMemcpy3DAsync_v2(&copy, stream));
}

cudaError_t cudaMemset(void *device, int value, size_t size) {
  return runtimeStatus(cuMemsetD8_v2(reinterpret_cast<uintptr_t>(device), static_cast<unsigned char>(value), size));
}

cudaError_t cudaMemsetAsync(void *device, int value, size_t size, cudaStream_t stream) {
  return runtimeStatus(cuMemsetD8Async(reinterpret_cast<uintptr_t>(device), static_cast<unsigned char>(value), size, stream));
}

namespace {

CUresult registeredVariable(const void *symbol, CUdeviceptr *address, size_t *size, bool *found) {
  std::scoped_lock const lock{registrationMutex};
  const auto existing = registeredVariables | find_cref([symbol](const auto &entry) { return entry->hostVariable == symbol; });
  *found = existing.has_value();
  if (!*found) return CUDA_SUCCESS;
  const auto &entry = *existing->get();
  auto status = loadFatBinary(*entry.fatBinary);
  if (status == CUDA_SUCCESS) status = cuModuleGetGlobal_v2(address, size, entry.fatBinary->module, entry.deviceName.c_str());
  return status;
}

CUresult symbolRange(const void *symbol, size_t offset, size_t count, CUdeviceptr *address, bool *found = nullptr) {
  CUdeviceptr pointer = 0;
  size_t size = 0;
  bool registered = false;
  const auto status = registeredVariable(symbol, &pointer, &size, &registered);
  if (found) *found = registered;
  if (!registered) return CUDA_ERROR_INVALID_VALUE;
  if (status != CUDA_SUCCESS) return status;
  if (offset > size || count > size - offset) return CUDA_ERROR_INVALID_VALUE;
  *address = pointer + offset;
  return CUDA_SUCCESS;
}

} // namespace

cudaError_t cudaGetSymbolAddress(void **address, const void *symbol) {
  CUdeviceptr pointer = 0;
  size_t size = 0;
  bool found = false;
  const auto status = registeredVariable(symbol, &pointer, &size, &found);
  if (!found) return cudaErrorInvalidSymbol;
  if (!address) return cudaErrorInvalidValue;
  if (status != CUDA_SUCCESS) return runtimeStatus(status);
  *address = reinterpret_cast<void *>(pointer);
  return cudaSuccess;
}

cudaError_t cudaGetSymbolSize(size_t *size, const void *symbol) {
  if (!size) return cudaErrorInvalidValue;
  CUdeviceptr pointer = 0;
  bool found = false;
  const auto status = registeredVariable(symbol, &pointer, size, &found);
  if (!found) return cudaErrorInvalidSymbol;
  return runtimeStatus(status);
}

cudaError_t cudaMemcpyToSymbol(const void *symbol, const void *source, size_t count, size_t offset, cudaMemcpyKind kind) {
  CUdeviceptr address = 0;
  if (const auto status = symbolRange(symbol, offset, count, &address); status != CUDA_SUCCESS) return runtimeStatus(status);
  if (const auto pending = waitCommands(); pending != CUDA_SUCCESS) return runtimeStatus(pending);
  switch (kind) {
    case cudaMemcpyHostToDevice:
    case cudaMemcpyDefault: return runtimeStatus(cuMemcpyHtoD_v2(address, source, count));
    case cudaMemcpyDeviceToDevice: return runtimeStatus(cuMemcpyDtoD_v2(address, reinterpret_cast<uintptr_t>(source), count));
    default: return cudaErrorInvalidMemcpyDirection;
  }
}

cudaError_t cudaMemcpyToSymbolAsync(const void *symbol, const void *source, size_t count, size_t offset, cudaMemcpyKind kind,
                                    cudaStream_t stream) {
  CUdeviceptr address = 0;
  if (count != 0) {
    bool found = false;
    const auto status = symbolRange(symbol, offset, count, &address, &found);
    if (!found) return cudaErrorInvalidSymbol;
    if (status != CUDA_SUCCESS) return runtimeStatus(status);
  }
  switch (kind) {
    case cudaMemcpyHostToDevice: return runtimeStatus(cuMemcpyHtoDAsync_v2(address, source, count, stream));
    case cudaMemcpyDefault: return runtimeStatus(cuMemcpyAsync(address, reinterpret_cast<uintptr_t>(source), count, stream));
    case cudaMemcpyDeviceToDevice: return runtimeStatus(cuMemcpyDtoDAsync_v2(address, reinterpret_cast<uintptr_t>(source), count, stream));
    default: return cudaErrorInvalidMemcpyDirection;
  }
}

cudaError_t cudaMemcpyFromSymbol(void *destination, const void *symbol, size_t count, size_t offset, cudaMemcpyKind kind) {
  CUdeviceptr address = 0;
  if (const auto status = symbolRange(symbol, offset, count, &address); status != CUDA_SUCCESS) return runtimeStatus(status);
  if (const auto pending = waitCommands(); pending != CUDA_SUCCESS) return runtimeStatus(pending);
  switch (kind) {
    case cudaMemcpyDeviceToHost:
    case cudaMemcpyDefault: return runtimeStatus(cuMemcpyDtoH_v2(destination, address, count));
    case cudaMemcpyDeviceToDevice: return runtimeStatus(cuMemcpyDtoD_v2(reinterpret_cast<uintptr_t>(destination), address, count));
    default: return cudaErrorInvalidMemcpyDirection;
  }
}

cudaError_t cudaMemcpyFromSymbolAsync(void *destination, const void *symbol, size_t count, size_t offset, cudaMemcpyKind kind,
                                      cudaStream_t stream) {
  CUdeviceptr address = 0;
  if (count != 0) {
    bool found = false;
    const auto status = symbolRange(symbol, offset, count, &address, &found);
    if (!found) return cudaErrorInvalidSymbol;
    if (status != CUDA_SUCCESS) return runtimeStatus(status);
  }
  switch (kind) {
    case cudaMemcpyDeviceToHost: return runtimeStatus(cuMemcpyDtoHAsync_v2(destination, address, count, stream));
    case cudaMemcpyDefault: return runtimeStatus(cuMemcpyAsync(reinterpret_cast<uintptr_t>(destination), address, count, stream));
    case cudaMemcpyDeviceToDevice:
      return runtimeStatus(cuMemcpyDtoDAsync_v2(reinterpret_cast<uintptr_t>(destination), address, count, stream));
    default: return cudaErrorInvalidMemcpyDirection;
  }
}

cudaError_t cudaMemset2D(void *device, size_t pitch, int value, size_t width, size_t height) {
  return runtimeStatus(cuMemsetD2D8_v2(reinterpret_cast<uintptr_t>(device), pitch, static_cast<unsigned char>(value), width, height));
}

cudaError_t cudaMemset2DAsync(void *device, size_t pitch, int value, size_t width, size_t height, cudaStream_t stream) {
  return runtimeStatus(
      cuMemsetD2D8Async(reinterpret_cast<uintptr_t>(device), pitch, static_cast<unsigned char>(value), width, height, stream));
}

const char *cudaGetErrorString(cudaError_t status) {
  const auto *text = errorText(status);
  return text ? text->runtimeMessage : "unrecognized error code";
}

const char *cudaGetErrorName(cudaError_t status) {
  const auto *text = errorText(status);
  return text ? text->runtimeName : "unrecognized error code";
}

cudaError_t cudaPeekAtLastError() {
  const auto latched = stickyError.load();
  return latched != CUDA_SUCCESS ? runtimeStatus(latched) : lastError;
}

cudaError_t cudaGetLastError() {
  const auto latched = stickyError.load();
  return latched != CUDA_SUCCESS ? runtimeStatus(latched) : std::exchange(lastError, cudaSuccess);
}

cudaError_t cudaStreamCreate(cudaStream_t *stream) {
  const auto status = ensureRuntimeContext();
  return runtimeStatus(status == CUDA_SUCCESS ? cuStreamCreate(stream, 0) : status);
}

cudaError_t cudaStreamCreateWithFlags(cudaStream_t *stream, unsigned flags) {
  if ((flags & ~cudaStreamNonBlocking) != 0) return cudaErrorInvalidValue;
  const auto status = ensureRuntimeContext();
  return runtimeStatus(status == CUDA_SUCCESS ? cuStreamCreate(stream, flags) : status);
}

cudaError_t cudaStreamGetFlags(cudaStream_t stream, unsigned *flags) { return runtimeStatus(cuStreamGetFlags(stream, flags)); }

cudaError_t cudaStreamAddCallback(cudaStream_t stream, cudaStreamCallback_t callback, void *userData, unsigned flags) {
  if (!callback || flags != 0) return cudaErrorInvalidValue;
  if (const auto status = runtimeStreamContext(stream); status != CUDA_SUCCESS) return runtimeStatus(status);
  return runtimeStatus(cuStreamAddCallback(stream, reinterpret_cast<CUstreamCallback>(callback), userData, flags));
}

cudaError_t cudaLaunchHostFunc(cudaStream_t stream, cudaHostFn_t function, void *userData) {
  if (!function) return cudaErrorInvalidValue;
  if (const auto status = runtimeStreamContext(stream); status != CUDA_SUCCESS) return runtimeStatus(status);
  return runtimeStatus(cuLaunchHostFunc(stream, function, userData));
}

cudaError_t cudaStreamCreateWithPriority(cudaStream_t *stream, unsigned flags, int priority) {
  if ((flags & ~cudaStreamNonBlocking) != 0) return cudaErrorInvalidValue;
  const auto status = ensureRuntimeContext();
  return runtimeStatus(status == CUDA_SUCCESS ? cuStreamCreateWithPriority(stream, flags, priority) : status);
}

cudaError_t cudaStreamGetPriority(cudaStream_t stream, int *priority) {
  return runtimeStatus(cuStreamGetPriority(reinterpret_cast<CUstream>(stream), priority));
}

cudaError_t cudaStreamDestroy(cudaStream_t stream) { return runtimeStatus(cuStreamDestroy_v2(stream)); }

cudaError_t cudaStreamSynchronize(cudaStream_t stream) {
  const auto status = runtimeStreamContext(stream);
  return runtimeStatus(status == CUDA_SUCCESS ? cuStreamSynchronize(stream) : status);
}

cudaError_t cudaStreamQuery(cudaStream_t stream) {
  const auto status = runtimeStreamContext(stream);
  return runtimeStatus(status == CUDA_SUCCESS ? cuStreamQuery(stream) : status);
}

cudaError_t cudaStreamWaitEvent(cudaStream_t stream, cudaEvent_t event, unsigned flags) {
  return runtimeStatus(cuStreamWaitEvent(stream, event, flags));
}

cudaError_t cudaStreamAttachMemAsync(cudaStream_t stream, void *devPtr, size_t length, unsigned flags) {
  return runtimeStatus(cuStreamAttachMemAsync(stream, reinterpret_cast<CUdeviceptr>(devPtr), length, flags));
}

cudaError_t cudaStreamIsCapturing(cudaStream_t stream, cudaStreamCaptureStatus *status) {
  const auto initialised = ensureRuntimeContext();
  return runtimeStatus(initialised == CUDA_SUCCESS ? cuStreamIsCapturing(stream, reinterpret_cast<CUstreamCaptureStatus *>(status))
                                                   : initialised);
}

cudaError_t cudaStreamGetCaptureInfo(cudaStream_t stream, cudaStreamCaptureStatus *status, unsigned long long *id, cudaGraph_t *graph,
                                     const cudaGraphNode_t **dependencies, const cudaGraphEdgeData **edgeData, size_t *count) {
  if (const auto initialised = ensureRuntimeContext(); initialised != CUDA_SUCCESS) return runtimeStatus(initialised);
  return runtimeStatus(cuStreamGetCaptureInfo_v3(stream, reinterpret_cast<CUstreamCaptureStatus *>(status),
                                                 reinterpret_cast<cuuint64_t *>(id), graph, dependencies,
                                                 reinterpret_cast<const CUgraphEdgeData **>(edgeData), count));
}

cudaError_t cudaEventCreate(cudaEvent_t *event) {
  const auto status = ensureRuntimeContext();
  return runtimeStatus(status == CUDA_SUCCESS ? cuEventCreate(event, 0) : status);
}

cudaError_t cudaEventCreateWithFlags(cudaEvent_t *event, unsigned flags) {
  const auto status = ensureRuntimeContext();
  return runtimeStatus(status == CUDA_SUCCESS ? cuEventCreate(event, flags) : status);
}

cudaError_t cudaEventDestroy(cudaEvent_t event) { return runtimeStatus(cuEventDestroy_v2(event)); }

cudaError_t cudaEventElapsedTime(float *milliseconds, cudaEvent_t start, cudaEvent_t end) {
  return runtimeStatus(cuEventElapsedTime_v2(milliseconds, start, end));
}

cudaError_t cudaEventQuery(cudaEvent_t event) { return runtimeStatus(cuEventQuery(event)); }

cudaError_t cudaEventRecord(cudaEvent_t event, cudaStream_t stream) { return runtimeStatus(cuEventRecord(event, stream)); }

cudaError_t cudaEventRecordWithFlags(cudaEvent_t event, cudaStream_t stream, unsigned flags) {
  return runtimeStatus(cuEventRecordWithFlags(event, stream, flags));
}

cudaError_t cudaEventSynchronize(cudaEvent_t event) { return runtimeStatus(cuEventSynchronize(event)); }

cudaError_t cudaGraphCreate(cudaGraph_t *graph, unsigned flags) { return runtimeStatus(cuGraphCreate(graph, flags)); }

cudaError_t cudaGraphDestroy(cudaGraph_t graph) { return runtimeStatus(cuGraphDestroy(graph)); }

cudaError_t cudaGraphClone(cudaGraph_t *graphClone, cudaGraph_t originalGraph) {
  return runtimeStatus(cuGraphClone(graphClone, originalGraph));
}

cudaError_t cudaGraphConditionalHandleCreate(cudaGraphConditionalHandle *handle, cudaGraph_t graph, unsigned defaultLaunchValue,
                                             unsigned flags) {
  if (const auto initialised = ensureRuntimeContext(); initialised != CUDA_SUCCESS) return runtimeStatus(initialised);
  return runtimeStatus(cuGraphConditionalHandleCreate(reinterpret_cast<CUgraphConditionalHandle *>(handle), graph, activeContext(),
                                                      defaultLaunchValue, flags));
}

cudaError_t cudaGraphConditionalHandleCreate_v2(cudaGraphConditionalHandle *handle, cudaGraph_t graph, cudaExecutionContext_t ctx,
                                                unsigned defaultLaunchValue, unsigned flags) {
  if (const auto initialised = ensureRuntimeContext(); initialised != CUDA_SUCCESS) return runtimeStatus(initialised);
  (void)ctx;
  return runtimeStatus(cuGraphConditionalHandleCreate(reinterpret_cast<CUgraphConditionalHandle *>(handle), graph, activeContext(),
                                                      defaultLaunchValue, flags));
}

cudaError_t cudaGraphAddNode(cudaGraphNode_t *node, cudaGraph_t graph, const cudaGraphNode_t *dependencies,
                             const cudaGraphEdgeData *dependencyData, size_t numDependencies, cudaGraphNodeParams *nodeParams) {
  if (const auto initialised = ensureRuntimeContext(); initialised != CUDA_SUCCESS) return runtimeStatus(initialised);
  const auto *const edges = reinterpret_cast<const CUgraphEdgeData *>(dependencyData);
  if (!nodeParams) return runtimeStatus(cuGraphAddNode_v2(node, graph, dependencies, edges, numDependencies, nullptr));
  CUgraphNodeParams driver{};
  std::memcpy(static_cast<void *>(&driver), static_cast<const void *>(nodeParams), sizeof(driver));
  if (driver.type == CU_GRAPH_NODE_TYPE_CONDITIONAL && !driver.conditional.ctx) driver.conditional.ctx = activeContext();
  const auto status = cuGraphAddNode_v2(node, graph, dependencies, edges, numDependencies, &driver);
  if (status == CUDA_SUCCESS && nodeParams->type == cudaGraphNodeTypeConditional)
    nodeParams->conditional.phGraph_out = reinterpret_cast<cudaGraph_t *>(driver.conditional.phGraph_out);
  return runtimeStatus(status);
}

cudaError_t cudaGraphNodeGetParams(cudaGraphNode_t node, cudaGraphNodeParams *params) {
  if (const auto initialised = ensureRuntimeContext(); initialised != CUDA_SUCCESS) return runtimeStatus(initialised);
  if (!params) return runtimeStatus(cuGraphNodeGetParams(node, nullptr));
  CUgraphNodeParams driver{};
  const auto status = cuGraphNodeGetParams(node, &driver);
  if (status == CUDA_SUCCESS) std::memcpy(static_cast<void *>(params), static_cast<const void *>(&driver), sizeof(driver));
  return runtimeStatus(status);
}

cudaError_t cudaGraphNodeGetType(cudaGraphNode_t node, cudaGraphNodeType *type) {
  if (const auto initialised = ensureRuntimeContext(); initialised != CUDA_SUCCESS) return runtimeStatus(initialised);
  return runtimeStatus(cuGraphNodeGetType(node, reinterpret_cast<CUgraphNodeType *>(type)));
}

cudaError_t cudaGraphAddKernelNode(cudaGraphNode_t *node, cudaGraph_t graph, const cudaGraphNode_t *dependencies, size_t numDependencies,
                                   const cudaKernelNodeParams *params) {
  CUDA_KERNEL_NODE_PARAMS driver{};
  if (const auto status = driverKernelNodeParams(*params, driver); status != cudaSuccess) return status;
  return runtimeStatus(cuGraphAddKernelNode_v2(node, graph, dependencies, numDependencies, &driver));
}

cudaError_t cudaGraphAddMemcpyNode1D(cudaGraphNode_t *node, cudaGraph_t graph, const cudaGraphNode_t *dependencies, size_t numDependencies,
                                     void *destination, const void *source, size_t size, cudaMemcpyKind kind) {
  return runtimeStatus(
      addNode(graph, node, Kind::Memcpy, dependencies, numDependencies, [=] { return copyMemory(destination, source, size, kind); }));
}

cudaError_t cudaGraphAddMemcpyNode(cudaGraphNode_t *node, cudaGraph_t graph, const cudaGraphNode_t *dependencies, size_t numDependencies,
                                   const cudaMemcpy3DParms *params) {
  if (!params) return cudaErrorInvalidValue;
  CUDA_MEMCPY3D copy{};
  if (const auto status = copyTo3D(*params, &copy); status != cudaSuccess) return status;
  return runtimeStatus(cuGraphAddMemcpyNode(node, graph, dependencies, numDependencies, &copy, nullptr));
}

cudaError_t cudaGraphAddMemsetNode(cudaGraphNode_t *node, cudaGraph_t graph, const cudaGraphNode_t *dependencies, size_t numDependencies,
                                   const cudaMemsetParams *params) {
  const CUDA_MEMSET_NODE_PARAMS driver{.dst = reinterpret_cast<uintptr_t>(params->dst),
                                       .pitch = params->pitch,
                                       .value = params->value,
                                       .elementSize = params->elementSize,
                                       .width = params->width,
                                       .height = params->height};
  return runtimeStatus(cuGraphAddMemsetNode(node, graph, dependencies, numDependencies, &driver, nullptr));
}

cudaError_t cudaGraphAddHostNode(cudaGraphNode_t *node, cudaGraph_t graph, const cudaGraphNode_t *dependencies, size_t numDependencies,
                                 const cudaHostNodeParams *params) {
  const CUDA_HOST_NODE_PARAMS driver{.fn = params->fn, .userData = params->userData};
  return runtimeStatus(cuGraphAddHostNode(node, graph, dependencies, numDependencies, &driver));
}

cudaError_t cudaGraphAddEmptyNode(cudaGraphNode_t *node, cudaGraph_t graph, const cudaGraphNode_t *dependencies, size_t numDependencies) {
  return runtimeStatus(cuGraphAddEmptyNode(node, graph, dependencies, numDependencies));
}

cudaError_t cudaGraphAddMemAllocNode(cudaGraphNode_t *node, cudaGraph_t graph, const cudaGraphNode_t *dependencies, size_t numDependencies,
                                     cudaMemAllocNodeParams *params) {
  return runtimeStatus(
      cuGraphAddMemAllocNode(node, graph, dependencies, numDependencies, reinterpret_cast<CUDA_MEM_ALLOC_NODE_PARAMS *>(params)));
}

cudaError_t cudaGraphMemAllocNodeGetParams(cudaGraphNode_t node, cudaMemAllocNodeParams *params) {
  return runtimeStatus(cuGraphMemAllocNodeGetParams(node, reinterpret_cast<CUDA_MEM_ALLOC_NODE_PARAMS *>(params)));
}

cudaError_t cudaGraphAddMemFreeNode(cudaGraphNode_t *node, cudaGraph_t graph, const cudaGraphNode_t *dependencies, size_t numDependencies,
                                    void *dptr) {
  return runtimeStatus(cuGraphAddMemFreeNode(node, graph, dependencies, numDependencies, reinterpret_cast<CUdeviceptr>(dptr)));
}

cudaError_t cudaGraphMemFreeNodeGetParams(cudaGraphNode_t node, void *dptr) {
  CUdeviceptr pointer = 0;
  if (const auto status = cuGraphMemFreeNodeGetParams(node, &pointer); status != CUDA_SUCCESS) return runtimeStatus(status);
  if (!dptr) return cudaErrorInvalidValue;
  *static_cast<void **>(dptr) = reinterpret_cast<void *>(pointer);
  return cudaSuccess;
}

cudaError_t cudaDeviceGetGraphMemAttribute(int device, cudaGraphMemAttributeType attribute, void *value) {
  return runtimeStatus(cuDeviceGetGraphMemAttribute(device, static_cast<CUgraphMem_attribute>(attribute), value));
}

cudaError_t cudaDeviceSetGraphMemAttribute(int device, cudaGraphMemAttributeType attribute, void *value) {
  return runtimeStatus(cuDeviceSetGraphMemAttribute(device, static_cast<CUgraphMem_attribute>(attribute), value));
}

cudaError_t cudaDeviceGraphMemTrim(int device) { return runtimeStatus(cuDeviceGraphMemTrim(device)); }

cudaError_t cudaGraphAddDependencies(cudaGraph_t graph, const cudaGraphNode_t *from, const cudaGraphNode_t *to,
                                     const cudaGraphEdgeData *edgeData, size_t numDependencies) {
  return runtimeStatus(cuGraphAddDependencies_v2(graph, from, to, reinterpret_cast<const CUgraphEdgeData *>(edgeData), numDependencies));
}

cudaError_t cudaGraphGetNodes(cudaGraph_t graph, cudaGraphNode_t *nodes, size_t *numNodes) {
  return runtimeStatus(cuGraphGetNodes(graph, nodes, numNodes));
}

cudaError_t cudaGraphGetRootNodes(cudaGraph_t graph, cudaGraphNode_t *rootNodes, size_t *numRootNodes) {
  return runtimeStatus(cuGraphGetRootNodes(graph, rootNodes, numRootNodes));
}

cudaError_t cudaGraphInstantiateWithFlags(cudaGraphExec_t *exec, cudaGraph_t graph, unsigned long long flags) {
  return runtimeStatus(cuGraphInstantiateWithFlags(exec, graph, flags));
}

cudaError_t cudaGraphInstantiate(cudaGraphExec_t *exec, cudaGraph_t graph, unsigned long long flags) {
  return cudaGraphInstantiateWithFlags(exec, graph, flags);
}

cudaError_t cudaGraphLaunch(cudaGraphExec_t exec, cudaStream_t stream) { return runtimeStatus(cuGraphLaunch(exec, stream)); }

cudaError_t cudaGraphExecDestroy(cudaGraphExec_t exec) { return runtimeStatus(cuGraphExecDestroy(exec)); }

cudaError_t cudaGraphNodeGetDependencies(cudaGraphNode_t node, cudaGraphNode_t *dependencies, cudaGraphEdgeData *edgeData, size_t *count) {
  return runtimeStatus(cuGraphNodeGetDependencies_v2(node, dependencies, reinterpret_cast<CUgraphEdgeData *>(edgeData), count));
}

cudaError_t cudaUserObjectCreate(cudaUserObject_t *object, void *data, cudaHostFn_t destroy, unsigned references, unsigned flags) {
  return runtimeStatus(cuUserObjectCreate(object, data, destroy, references, flags));
}

cudaError_t cudaUserObjectRelease(cudaUserObject_t object, unsigned count) { return runtimeStatus(cuUserObjectRelease(object, count)); }

cudaError_t cudaGraphRetainUserObject(cudaGraph_t graph, cudaUserObject_t object, unsigned count, unsigned flags) {
  return runtimeStatus(cuGraphRetainUserObject(graph, object, count, flags));
}

cudaError_t cudaThreadExchangeStreamCaptureMode(cudaStreamCaptureMode *mode) {
  return runtimeStatus(cuThreadExchangeStreamCaptureMode(reinterpret_cast<CUstreamCaptureMode *>(mode)));
}

cudaError_t cudaDeviceGetPCIBusId(char *busId, int length, int device) { return runtimeStatus(cuDeviceGetPCIBusId(busId, length, device)); }

cudaError_t cudaGraphExecKernelNodeSetParams(cudaGraphExec_t exec, cudaGraphNode_t node, const cudaKernelNodeParams *params) {
  CUDA_KERNEL_NODE_PARAMS driver{};
  if (const auto status = driverKernelNodeParams(*params, driver); status != cudaSuccess) return status;
  return runtimeStatus(cuGraphExecKernelNodeSetParams_v2(exec, node, &driver));
}

cudaError_t cudaGraphExecUpdate(cudaGraphExec_t exec, cudaGraph_t graph, cudaGraphExecUpdateResultInfo *info) {
  CUgraphExecUpdateResultInfo driver{};
  const auto status = cuGraphExecUpdate_v2(exec, graph, &driver);
  if (info) {
    *info = {.result = static_cast<cudaGraphExecUpdateResult>(driver.result),
             .errorNode = driver.errorNode,
             .errorFromNode = driver.errorFromNode};
  }
  return runtimeStatus(status);
}

cudaError_t cudaStreamBeginCapture(cudaStream_t stream, cudaStreamCaptureMode mode) {
  if (const auto initialised = ensureRuntimeContext(); initialised != CUDA_SUCCESS) return runtimeStatus(initialised);
  return runtimeStatus(cuStreamBeginCapture_v2(stream, static_cast<CUstreamCaptureMode>(mode)));
}

cudaError_t cudaStreamBeginCaptureToGraph(cudaStream_t stream, cudaGraph_t graph, const cudaGraphNode_t *dependencies,
                                          const cudaGraphEdgeData *dependencyData, size_t numDependencies, cudaStreamCaptureMode mode) {
  if (const auto initialised = ensureRuntimeContext(); initialised != CUDA_SUCCESS) return runtimeStatus(initialised);
  return runtimeStatus(cuStreamBeginCaptureToGraph(stream, graph, dependencies, reinterpret_cast<const CUgraphEdgeData *>(dependencyData),
                                                   numDependencies, static_cast<CUstreamCaptureMode>(mode)));
}

cudaError_t cudaStreamUpdateCaptureDependencies(cudaStream_t stream, cudaGraphNode_t *dependencies, const cudaGraphEdgeData *dependencyData,
                                                size_t numDependencies, unsigned flags) {
  if (const auto initialised = ensureRuntimeContext(); initialised != CUDA_SUCCESS) return runtimeStatus(initialised);
  return runtimeStatus(cuStreamUpdateCaptureDependencies_v2(stream, dependencies, reinterpret_cast<const CUgraphEdgeData *>(dependencyData),
                                                            numDependencies, flags));
}

cudaError_t cudaStreamEndCapture(cudaStream_t stream, cudaGraph_t *graph) { return runtimeStatus(cuStreamEndCapture(stream, graph)); }

cudaError_t cudaStreamGetAttribute(cudaStream_t stream, cudaStreamAttrID attribute, cudaStreamAttrValue *value) {
  return runtimeStatus(cuStreamGetAttribute(stream, static_cast<CUstreamAttrID>(attribute), reinterpret_cast<CUstreamAttrValue *>(value)));
}

cudaError_t cudaStreamSetAttribute(cudaStream_t stream, cudaStreamAttrID attribute, const cudaStreamAttrValue *value) {
  return runtimeStatus(
      cuStreamSetAttribute(stream, static_cast<CUstreamAttrID>(attribute), reinterpret_cast<const CUstreamAttrValue *>(value)));
}

cudaError_t cudaStreamCopyAttributes(cudaStream_t destination, cudaStream_t source) {
  return runtimeStatus(cuStreamCopyAttributes(destination, source));
}

cudaChannelFormatDesc cudaCreateChannelDesc(int x, int y, int z, int w, cudaChannelFormatKind format) {
  return {.x = x, .y = y, .z = z, .w = w, .f = format};
}

void **__cudaRegisterFatBinary(void *image) {
  try {
    auto entry = std::make_unique<FatBinary>();
    entry->token = entry.get();
    const auto fatbin = parseFatbin(image);
    if (fatbin && noBinaryForDevice(*fatbin)) {
      entry->noBinary = true;
    } else if (const char *ptx = executablePtx(fatbin)) {
      entry->ptx = ptx;
      entry->ptxVersion = std::string_view{ptx} ^ split(".target") ^ drop(1) ^ collect_first(parsePtxTarget);
      if (fatbin) entry->cubin = deviceCubin(*fatbin);
    } else if (fatbin) {
      entry->cubin = fatbin->cubin;
      if (!entry->cubin.empty()) entry->ptxVersion = fatbin->cubinTarget;
    }
    void **token = &entry->token;
    std::scoped_lock const lock{registrationMutex};
    fatBinaries.push_back(std::move(entry));
    return token;
  } catch (const std::exception &) {
    return nullptr;
  }
}

void __cudaRegisterFatBinaryEnd(void **) {}

void __cudaRegisterFunction(void **handle, const char *hostFunction, char *, const char *deviceName, int, uint3 *, uint3 *, dim3 *, dim3 *,
                            int *) {
  if (!handle || !*handle || !hostFunction || !deviceName) return;
  try {
    auto entry = std::make_unique<RegisteredFunction>();
    entry->hostFunction = hostFunction;
    entry->deviceName = deviceName;
    entry->fatBinary = static_cast<FatBinary *>(*handle);
    std::scoped_lock const lock{registrationMutex};
    registeredFunctions.push_back(std::move(entry));
  } catch (const std::exception &) {
    std::fprintf(stderr, "Gemstone CUDA cannot register function %s\n", deviceName);
  }
}

void __cudaRegisterVar(void **handle, const char *hostVariable, char *, const char *deviceName, int, size_t size, int, int) {
  if (!handle || !*handle || !deviceName || size == 0) return;
  try {
    auto entry = std::make_unique<RegisteredVariable>();
    entry->hostVariable = hostVariable;
    entry->deviceName = deviceName;
    entry->size = size;
    entry->fatBinary = static_cast<FatBinary *>(*handle);
    std::scoped_lock const lock{registrationMutex};
    registeredVariables.push_back(std::move(entry));
  } catch (const std::exception &) {
    std::fprintf(stderr, "Gemstone CUDA cannot register variable %s\n", deviceName);
  }
}

extern "C" void __cudaRegisterManagedVar(void **handle, void **hostVarPtrAddress, char *, const char *deviceName, int, size_t size, int,
                                         int) {
  if (!handle || !*handle || !hostVarPtrAddress || !deviceName || size == 0) return;
  try {
    auto *fat = static_cast<FatBinary *>(*handle);
    auto entry = std::make_unique<RegisteredVariable>();
    entry->hostPointerAddress = hostVarPtrAddress;
    entry->deviceName = deviceName;
    entry->size = size;
    entry->fatBinary = fat;
    entry->managed = true;
    std::scoped_lock const lock{registrationMutex};
    if (!(fatBinaries ^ exists([fat](const auto &candidate) { return candidate.get() == fat; }))) return;
    auto *registered = entry.get();
    registeredVariables.push_back(std::move(entry));
    if (fat->module && resolveManagedGlobal(*registered) != CUDA_SUCCESS)
      std::fprintf(stderr, "Gemstone CUDA cannot register managed variable %s\n", deviceName);
  } catch (const std::exception &) {
    std::fprintf(stderr, "Gemstone CUDA cannot register managed variable %s\n", deviceName);
  }
}

extern "C" char __cudaInitModule(void **handle) {
  if (!handle || !*handle) return 0;
  auto *fat = static_cast<FatBinary *>(*handle);
  try {
    std::scoped_lock const lock{registrationMutex};
    if (!(fatBinaries ^ exists([fat](const auto &candidate) { return candidate.get() == fat; }))) return 0;
    const auto status = loadFatBinary(*fat);
    if (status != CUDA_SUCCESS) std::fprintf(stderr, "Gemstone CUDA cannot initialise the managed runtime: %d\n", static_cast<int>(status));
    return status == CUDA_SUCCESS ? 1 : 0;
  } catch (...) {
    return 0;
  }
}

void __cudaUnregisterFatBinary(void **handle) {
  if (!handle || !*handle) return;
  auto *fat = static_cast<FatBinary *>(*handle);
  std::unique_ptr<FatBinary> removed;
  std::vector<uintptr_t> managed;
  {
    std::scoped_lock const lock{registrationMutex};
    for (const auto &variable : registeredVariables)
      if (variable->fatBinary == fat && variable->managed && variable->hostPointerAddress && *variable->hostPointerAddress)
        managed.push_back(reinterpret_cast<uintptr_t>(*variable->hostPointerAddress));
    std::erase_if(registeredFunctions, [fat](const auto &entry) { return entry->fatBinary == fat; });
    std::erase_if(registeredVariables, [fat](const auto &entry) { return entry->fatBinary == fat; });
    const auto index = fatBinaries ^ index_where_maybe([fat](const auto &entry) { return entry.get() == fat; });
    if (!index) return;
    removed = std::move(fatBinaries[*index]);
    fatBinaries.erase(fatBinaries.begin() + static_cast<ptrdiff_t>(*index));
  }
  if (removed->module) (void)cuModuleUnload(removed->module);
  else if (!executionShuttingDown.load())
    for (const auto pointer : managed)
      discardMirror(pointer);
  removed->token = nullptr;
}

cudaError_t __cudaGetKernel(cudaKernel_t *kernel, const void *hostFunction) {
  if (!kernel) return cudaErrorInvalidValue;
  if (!hostFunction) return cudaErrorInvalidDeviceFunction;
  CUfunction function = nullptr;
  const auto registered = registeredKernel(hostFunction, &function);
  const auto status = registered.value_or(CUDA_ERROR_INVALID_VALUE);
  if (status == CUDA_SUCCESS) *kernel = reinterpret_cast<cudaKernel_t>(function);
  else if (registered) *kernel = reinterpret_cast<cudaKernel_t>(reinterpret_cast<uintptr_t>(hostFunction));
  return runtimeStatus(status);
}

unsigned __cudaPushCallConfiguration(dim3 grid, dim3 block, size_t sharedMemory, CUstream_st *stream) {
  launchConfiguration = {.grid = grid, .block = block, .sharedMemory = sharedMemory, .stream = stream, .valid = true};
  return 0;
}

cudaError_t __cudaPopCallConfiguration(dim3 *grid, dim3 *block, size_t *sharedMemory, void *stream) {
  if (!launchConfiguration.valid || !grid || !block || !sharedMemory || !stream) return cudaErrorInvalidValue;
  *grid = launchConfiguration.grid;
  *block = launchConfiguration.block;
  *sharedMemory = launchConfiguration.sharedMemory;
  *static_cast<cudaStream_t *>(stream) = launchConfiguration.stream;
  launchConfiguration.valid = false;
  return cudaSuccess;
}

cudaError_t __cudaLaunchKernel(cudaKernel_t kernel, dim3 grid, dim3 block, void **arguments, size_t sharedMemory, cudaStream_t stream) {
  if (const auto status = runtimeStreamContext(stream); status != CUDA_SUCCESS) return runtimeStatus(status);
  auto status = launchKernel(reinterpret_cast<CUfunction>(kernel), grid.x, grid.y, grid.z, block.x, block.y, block.z,
                             static_cast<unsigned>(sharedMemory), stream, arguments, nullptr, std::nullopt);
  if (status != CUDA_SUCCESS) {
    CUfunction resolved = nullptr;
    status = registeredKernel(kernel, &resolved).value_or(status);
  }
  return runtimeStatus(status);
}

cudaError_t cudaLaunchKernel(const void *function, dim3 grid, dim3 block, void **arguments, size_t sharedMemory, cudaStream_t stream) {
  if (const auto status = runtimeStreamContext(stream); status != CUDA_SUCCESS) return runtimeStatus(status);
  cudaKernel_t kernel = nullptr;
  if (const auto status = __cudaGetKernel(&kernel, function); status != cudaSuccess) return status;
  return __cudaLaunchKernel(kernel, grid, block, arguments, sharedMemory, stream);
}

cudaError_t cudaLaunchCooperativeKernel(const void *function, dim3 grid, dim3 block, void **arguments, size_t sharedMemory,
                                        cudaStream_t stream) {
  if (const auto status = runtimeStreamContext(stream); status != CUDA_SUCCESS) return runtimeStatus(status);
  cudaKernel_t kernel = nullptr;
  if (const auto status = __cudaGetKernel(&kernel, function); status != cudaSuccess) return status;
  return runtimeStatus(cuLaunchCooperativeKernel(reinterpret_cast<CUfunction>(kernel), grid.x, grid.y, grid.z, block.x, block.y, block.z,
                                                 static_cast<unsigned>(sharedMemory), stream, arguments));
}

static_assert(sizeof(cudaLaunchAttribute) == sizeof(CUlaunchAttribute)
              && offsetof(cudaLaunchAttribute, val) == offsetof(CUlaunchAttribute, value));

cudaError_t cudaLaunchKernelExC(const cudaLaunchConfig_t *config, const void *function, void **arguments) {
  if (!config) return cudaErrorInvalidValue;
  if (const auto status = runtimeStreamContext(config->stream); status != CUDA_SUCCESS) return runtimeStatus(status);
  cudaKernel_t kernel = nullptr;
  if (const auto status = __cudaGetKernel(&kernel, function); status != cudaSuccess) return status;
  const CUlaunchConfig driver = driverLaunchConfig(*config);
  return runtimeStatus(cuLaunchKernelEx(&driver, reinterpret_cast<CUfunction>(kernel), arguments, nullptr));
}

GEMSTONE_INTERNAL_API void gemstone_cupti_driver_phase(uint32_t callback, uint32_t phase, const void *params, void *returnValue) {
  toolsNotifyDriverPhase(callback, phase, params, returnValue);
}

} // extern "C"
