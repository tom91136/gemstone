#include <array>
#include <atomic>
#include <chrono>
#include <climits>
#include <cstddef>
#include <cstdint>
#include <cstring>
#include <filesystem>
#include <fstream>
#include <ios>
#include <iterator>
#include <string>
#include <string_view>
#include <thread>
#include <tuple>
#include <utility>
#include <vector>

#include <catch2/catch_test_macros.hpp>
#include <hip/hip_runtime_api.h>

#include <gemstone/peer_test.hpp>
#include <gemstone/platform.hpp>
#include <gemstone/test_support.hpp>

#include "../../hsa/test/code_object_fixture.hpp"
#include "../../rpc/test/rpc_fixture.hpp"
#include "offload_bundle.hpp"
#include <environment_keys.hpp>

extern "C" void **__hipRegisterFatBinary(const void *);
extern "C" void __hipRegisterFunction(void **, const void *, char *, const char *, unsigned int, void *, void *, void *, void *, int *);
extern "C" void __hipUnregisterFatBinary(void **);

namespace {

void addKernel() {}

class RegisteredKernel {
  std::vector<uint8_t> bundle = gemstone::hip::test::offloadBundle(gemstone::hsa::test::codeObjectFixture(1, true, true));
  std::array<const void *, 3> wrapper{nullptr, bundle.data(), nullptr};
  void **token = __hipRegisterFatBinary(wrapper.data());

public:
  const void *const address = reinterpret_cast<const void *>(&addKernel);
  RegisteredKernel() { __hipRegisterFunction(token, address, nullptr, "add", 0, nullptr, nullptr, nullptr, nullptr, nullptr); }
  RegisteredKernel(const RegisteredKernel &) = delete;
  RegisteredKernel &operator=(const RegisteredKernel &) = delete;
  ~RegisteredKernel() { __hipUnregisterFatBinary(token); }
};

uint32_t *allocate(size_t words) {
  void *device = nullptr;
  REQUIRE((hipMalloc(&device, words * sizeof(uint32_t)) == hipSuccess));
  REQUIRE((hipMemset(device, 0, words * sizeof(uint32_t)) == hipSuccess));
  return static_cast<uint32_t *>(device);
}

uint32_t word(const uint32_t *device) {
  uint32_t value = 0;
  REQUIRE((hipMemcpy(&value, device, sizeof(value), hipMemcpyDeviceToHost) == hipSuccess));
  return value;
}

hipStream_t createStream(unsigned flags = hipStreamDefault) {
  hipStream_t stream = nullptr;
  REQUIRE((hipStreamCreateWithFlags(&stream, flags) == hipSuccess));
  return stream;
}

hipEvent_t createEvent(unsigned flags = hipEventDefault) {
  hipEvent_t event = nullptr;
  REQUIRE((hipEventCreateWithFlags(&event, flags) == hipSuccess));
  return event;
}

hipGraph_t createGraph() {
  hipGraph_t graph = nullptr;
  REQUIRE((hipGraphCreate(&graph, 0) == hipSuccess));
  return graph;
}

hipGraphNode_t emptyNode(hipGraph_t graph, const std::vector<hipGraphNode_t> &dependencies = {}) {
  hipGraphNode_t node = nullptr;
  REQUIRE((hipGraphAddEmptyNode(&node, graph, dependencies.data(), dependencies.size()) == hipSuccess));
  return node;
}

std::vector<hipGraphNode_t> nodes(hipGraph_t graph) {
  size_t count = 0;
  REQUIRE((hipGraphGetNodes(graph, nullptr, &count) == hipSuccess));
  std::vector<hipGraphNode_t> result(count);
  if (count) REQUIRE((hipGraphGetNodes(graph, result.data(), &count) == hipSuccess));
  return result;
}

size_t dependencyCount(hipGraphNode_t node) {
  size_t count = 0;
  REQUIRE((hipGraphNodeGetDependencies(node, nullptr, &count) == hipSuccess));
  return count;
}

std::string contents(const std::filesystem::path &path) {
  std::ifstream file(path, std::ios::binary);
  return {std::istreambuf_iterator<char>(file), std::istreambuf_iterator<char>()};
}

std::string printed(hipGraph_t graph) {
  const auto directory = std::filesystem::path(gemstone::platform::createTemporaryDirectory("gsdot-XXXXXX"));
  REQUIRE((hipGraphDebugDotPrint(graph, (directory / "graph.dot").string().c_str(), 0) == hipSuccess));
  auto text = contents(directory / "graph.dot");
  std::filesystem::remove_all(directory);
  return text;
}

struct ErrorRow {
  int code;
  const char *name;
  const char *description;
  bool known;
};

constexpr ErrorRow Errors[] = {
    {.code = -1, .name = "hipErrorUnknown", .description = "unknown error", .known = false},
    {.code = 0, .name = "hipSuccess", .description = "no error", .known = true},
    {.code = 1, .name = "hipErrorInvalidValue", .description = "invalid argument", .known = true},
    {.code = 2, .name = "hipErrorOutOfMemory", .description = "out of memory", .known = true},
    {.code = 3, .name = "hipErrorNotInitialized", .description = "initialization error", .known = true},
    {.code = 4, .name = "hipErrorDeinitialized", .description = "driver shutting down", .known = true},
    {.code = 5, .name = "hipErrorProfilerDisabled", .description = "profiler disabled while using external profiling tool", .known = true},
    {.code = 6, .name = "hipErrorProfilerNotInitialized", .description = "profiler is not initialized", .known = true},
    {.code = 7, .name = "hipErrorProfilerAlreadyStarted", .description = "profiler already started", .known = true},
    {.code = 8, .name = "hipErrorProfilerAlreadyStopped", .description = "profiler already stopped", .known = true},
    {.code = 9, .name = "hipErrorInvalidConfiguration", .description = "invalid configuration argument", .known = true},
    {.code = 12, .name = "hipErrorInvalidPitchValue", .description = "invalid pitch argument", .known = true},
    {.code = 13, .name = "hipErrorInvalidSymbol", .description = "invalid device symbol", .known = true},
    {.code = 17, .name = "hipErrorInvalidDevicePointer", .description = "invalid device pointer", .known = true},
    {.code = 21, .name = "hipErrorInvalidMemcpyDirection", .description = "invalid copy direction for memcpy", .known = true},
    {.code = 35, .name = "hipErrorInsufficientDriver", .description = "driver version is insufficient for runtime version", .known = true},
    {.code = 52, .name = "hipErrorMissingConfiguration", .description = "__global__ function call is not configured", .known = true},
    {.code = 53, .name = "hipErrorPriorLaunchFailure", .description = "unspecified launch failure in prior launch", .known = true},
    {.code = 98, .name = "hipErrorInvalidDeviceFunction", .description = "invalid device function", .known = true},
    {.code = 100, .name = "hipErrorNoDevice", .description = "no ROCm-capable device is detected", .known = true},
    {.code = 101, .name = "hipErrorInvalidDevice", .description = "invalid device ordinal", .known = true},
    {.code = 200, .name = "hipErrorInvalidImage", .description = "device kernel image is invalid", .known = true},
    {.code = 201, .name = "hipErrorInvalidContext", .description = "invalid device context", .known = true},
    {.code = 202, .name = "hipErrorContextAlreadyCurrent", .description = "context is already current context", .known = true},
    {.code = 205, .name = "hipErrorMapFailed", .description = "mapping of buffer object failed", .known = true},
    {.code = 206, .name = "hipErrorUnmapFailed", .description = "unmapping of buffer object failed", .known = true},
    {.code = 207, .name = "hipErrorArrayIsMapped", .description = "array is mapped", .known = true},
    {.code = 208, .name = "hipErrorAlreadyMapped", .description = "resource already mapped", .known = true},
    {.code = 209,
     .name = "hipErrorNoBinaryForGpu",
     .description = "no kernel image is available for execution on the device",
     .known = true},
    {.code = 210, .name = "hipErrorAlreadyAcquired", .description = "resource already acquired", .known = true},
    {.code = 211, .name = "hipErrorNotMapped", .description = "resource not mapped", .known = true},
    {.code = 212, .name = "hipErrorNotMappedAsArray", .description = "resource not mapped as array", .known = true},
    {.code = 213, .name = "hipErrorNotMappedAsPointer", .description = "resource not mapped as pointer", .known = true},
    {.code = 214, .name = "hipErrorECCNotCorrectable", .description = "uncorrectable ECC error encountered", .known = true},
    {.code = 215, .name = "hipErrorUnsupportedLimit", .description = "limit is not supported on this architecture", .known = true},
    {.code = 216,
     .name = "hipErrorContextAlreadyInUse",
     .description = "exclusive-thread device already in use by a different thread",
     .known = true},
    {.code = 217,
     .name = "hipErrorPeerAccessUnsupported",
     .description = "peer access is not supported between these two devices",
     .known = true},
    {.code = 218, .name = "hipErrorInvalidKernelFile", .description = "invalid kernel file", .known = true},
    {.code = 219, .name = "hipErrorInvalidGraphicsContext", .description = "invalid OpenGL or DirectX context", .known = true},
    {.code = 300, .name = "hipErrorInvalidSource", .description = "device kernel image is invalid", .known = true},
    {.code = 301, .name = "hipErrorFileNotFound", .description = "file not found", .known = true},
    {.code = 302, .name = "hipErrorSharedObjectSymbolNotFound", .description = "shared object symbol not found", .known = true},
    {.code = 303, .name = "hipErrorSharedObjectInitFailed", .description = "shared object initialization failed", .known = true},
    {.code = 304, .name = "hipErrorOperatingSystem", .description = "OS call failed or operation not supported on this OS", .known = true},
    {.code = 400, .name = "hipErrorInvalidHandle", .description = "invalid resource handle", .known = true},
    {.code = 401, .name = "hipErrorIllegalState", .description = "the operation cannot be performed in the present state", .known = true},
    {.code = 500, .name = "hipErrorNotFound", .description = "named symbol not found", .known = true},
    {.code = 600, .name = "hipErrorNotReady", .description = "device not ready", .known = true},
    {.code = 700, .name = "hipErrorIllegalAddress", .description = "an illegal memory access was encountered", .known = true},
    {.code = 701, .name = "hipErrorLaunchOutOfResources", .description = "too many resources requested for launch", .known = true},
    {.code = 702, .name = "hipErrorLaunchTimeOut", .description = "the launch timed out and was terminated", .known = true},
    {.code = 704, .name = "hipErrorPeerAccessAlreadyEnabled", .description = "peer access is already enabled", .known = true},
    {.code = 705, .name = "hipErrorPeerAccessNotEnabled", .description = "peer access has not been enabled", .known = true},
    {.code = 708, .name = "hipErrorSetOnActiveProcess", .description = "cannot set while device is active in this process", .known = true},
    {.code = 709, .name = "hipErrorContextIsDestroyed", .description = "context is destroyed", .known = true},
    {.code = 710, .name = "hipErrorAssert", .description = "device-side assert triggered", .known = true},
    {.code = 712,
     .name = "hipErrorHostMemoryAlreadyRegistered",
     .description = "part or all of the requested memory range is already mapped",
     .known = true},
    {.code = 713,
     .name = "hipErrorHostMemoryNotRegistered",
     .description = "pointer does not correspond to a registered memory region",
     .known = true},
    {.code = 719, .name = "hipErrorLaunchFailure", .description = "unspecified launch failure", .known = true},
    {.code = 720, .name = "hipErrorCooperativeLaunchTooLarge", .description = "too many blocks in cooperative launch", .known = true},
    {.code = 801, .name = "hipErrorNotSupported", .description = "operation not supported", .known = true},
    {.code = 900,
     .name = "hipErrorStreamCaptureUnsupported",
     .description = "operation not permitted when stream is capturing",
     .known = true},
    {.code = 901,
     .name = "hipErrorStreamCaptureInvalidated",
     .description = "operation failed due to a previous error during capture",
     .known = true},
    {.code = 902,
     .name = "hipErrorStreamCaptureMerge",
     .description = "operation would result in a merge of separate capture sequences",
     .known = true},
    {.code = 903,
     .name = "hipErrorStreamCaptureUnmatched",
     .description = "capture was not ended in the same stream as it began",
     .known = true},
    {.code = 904, .name = "hipErrorStreamCaptureUnjoined", .description = "capturing stream has unjoined work", .known = true},
    {.code = 905,
     .name = "hipErrorStreamCaptureIsolation",
     .description = "dependency created on uncaptured work in another stream",
     .known = true},
    {.code = 906,
     .name = "hipErrorStreamCaptureImplicit",
     .description = "operation would make the legacy stream depend on a capturing blocking stream",
     .known = true},
    {.code = 907,
     .name = "hipErrorCapturedEvent",
     .description = "operation not permitted on an event last recorded in a capturing stream",
     .known = true},
    {.code = 908,
     .name = "hipErrorStreamCaptureWrongThread",
     .description = "attempt to terminate a thread-local capture sequence from another thread",
     .known = true},
    {.code = 910,
     .name = "hipErrorGraphExecUpdateFailure",
     .description =
         "the graph update was not performed because it included changes which violated constraints specific to instantiated graph update",
     .known = true},
    {.code = 999, .name = "hipErrorUnknown", .description = "unknown error", .known = true},
    {.code = 1052, .name = "hipErrorRuntimeMemory", .description = "runtime memory call returned error", .known = true},
    {.code = 1053, .name = "hipErrorRuntimeOther", .description = "runtime call other than memory returned error", .known = true},
    {.code = 1054, .name = "hipErrorTbd", .description = "unknown error", .known = false},
    {.code = 1100, .name = "hipErrorUnknown", .description = "unknown error", .known = false},
};

void countDestroy(void *data) { ++*static_cast<int *>(data); }

hipUserObject_t createObject(int &destroyed, unsigned references = 1) {
  hipUserObject_t object = nullptr;
  REQUIRE((hipUserObjectCreate(&object, &destroyed, countDestroy, references, hipUserObjectNoDestructorSync) == hipSuccess));
  return object;
}

void nothing(void *) {}

} // namespace

TEST_CASE("HIP names and describes each error code", "[hip][entry]") {
  for (const ErrorRow &row : Errors) {
    const auto code = static_cast<hipError_t>(row.code);
    CAPTURE(row.code);
    CHECK((std::string_view(hipGetErrorName(code)) == row.name));
    CHECK((std::string_view(hipGetErrorString(code)) == row.description));
    const char *description = nullptr;
    CHECK((hipDrvGetErrorString(code, &description) == (row.known ? hipSuccess : hipErrorInvalidValue)));
    REQUIRE((description != nullptr));
    CHECK((std::string_view(description) == row.description));
  }
  CHECK((hipDrvGetErrorString(hipErrorInvalidValue, nullptr) == hipErrorInvalidValue));
}

TEST_CASE("HIP device cache configuration accepts the listed values", "[hip][entry]") {
  for (const int config : {0, 1, 2, 3})
    CHECK((hipDeviceSetCacheConfig(static_cast<hipFuncCache_t>(config)) == hipSuccess));
  for (const int config : {4, 42, -1})
    CHECK((hipDeviceSetCacheConfig(static_cast<hipFuncCache_t>(config)) == hipErrorInvalidValue));
  auto *const stream = createStream();
  REQUIRE((hipStreamBeginCapture(stream, hipStreamCaptureModeGlobal) == hipSuccess));
  CHECK((hipDeviceSetCacheConfig(hipFuncCachePreferNone) == hipErrorStreamCaptureUnsupported));
  hipGraph_t graph = nullptr;
  REQUIRE((hipStreamEndCapture(stream, &graph) == hipSuccess));
  REQUIRE((hipGraphDestroy(graph) == hipSuccess));
  REQUIRE((hipStreamDestroy(stream) == hipSuccess));
}

TEST_CASE("HIP streams keep their CU mask", "[hip][entry]") {
  int units = 0;
  REQUIRE((hipDeviceGetAttribute(&units, hipDeviceAttributeMultiprocessorCount, 0) == hipSuccess));
  REQUIRE((units > 1));
  REQUIRE((units < 31));
  const uint32_t full = (1U << units) - 1;
  constexpr uint32_t untouchedWord = 0xabababab;
  const auto maskOf = [](hipStream_t stream) {
    std::array<uint32_t, 4> mask{untouchedWord, untouchedWord, untouchedWord, untouchedWord};
    REQUIRE((hipExtStreamGetCUMask(stream, 4, mask.data()) == hipSuccess));
    CHECK((mask[1] == untouchedWord));
    return mask[0];
  };

  const uint32_t some[] = {0x3};
  hipStream_t stream = nullptr;
  CHECK((hipExtStreamCreateWithCUMask(nullptr, 1, some) == hipErrorInvalidHandle));
  CHECK((hipExtStreamCreateWithCUMask(nullptr, 0, nullptr) == hipErrorInvalidHandle));
  CHECK((hipExtStreamCreateWithCUMask(&stream, 0, some) == hipErrorInvalidValue));
  CHECK((hipExtStreamCreateWithCUMask(&stream, 1, nullptr) == hipErrorInvalidValue));
  CHECK((stream == nullptr));
  uint32_t mask[1] = {};
  CHECK((hipExtStreamGetCUMask(nullptr, 1, nullptr) == hipErrorInvalidValue));
  CHECK((hipExtStreamGetCUMask(nullptr, 0, mask) == hipErrorInvalidValue));

  CHECK((maskOf(nullptr) == full));
  CHECK((maskOf(hipStreamPerThread) == full));
  auto *const plain = createStream();
  CHECK((maskOf(plain) == full));
  REQUIRE((hipStreamDestroy(plain) == hipSuccess));

  using Mask = std::pair<std::vector<uint32_t>, uint32_t>;
  for (const auto &[requested, effective] : {Mask{{0x3}, 0x3}, Mask{{0x80000003}, 0x3}, Mask{{0x0}, full}, Mask{{0x80000000}, full},
                                             Mask{{0xffffffff}, full}, Mask{{0, 0xffffffff}, full}, Mask{{0x1, 0xffffffff}, 0x1}}) {
    CAPTURE(requested);
    REQUIRE((hipExtStreamCreateWithCUMask(&stream, static_cast<uint32_t>(requested.size()), requested.data()) == hipSuccess));
    CHECK((maskOf(stream) == effective));
    int priority = -7;
    unsigned flags = 7;
    CHECK((hipStreamGetPriority(stream, &priority) == hipSuccess));
    CHECK((hipStreamGetFlags(stream, &flags) == hipSuccess));
    CHECK((priority == 0));
    CHECK((flags == 0));
    CHECK((hipStreamSynchronize(stream) == hipSuccess));
    REQUIRE((hipStreamDestroy(stream) == hipSuccess));
  }
}

TEST_CASE("HIP extended launch records its events and refuses bad launches", "[hip][entry]") {
  gemstone_test::RpcFixture fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const RegisteredKernel kernel;
  uint32_t *output = allocate(1);
  uint32_t seed = 1;
  void *arguments[] = {&output, &seed};
  auto *const start = createEvent();
  auto *const stop = createEvent();
  auto *const untimed = createEvent(hipEventDisableTiming);
  auto *const never = createEvent();
  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = seed});
  const auto launch = [&](hipEvent_t first, hipEvent_t last, int flags = 0) {
    return hipExtLaunchKernel(kernel.address, dim3(1), dim3(1), arguments, 0, nullptr, first, last, flags);
  };
  CHECK((launch(nullptr, nullptr) == hipSuccess));
  CHECK((launch(start, stop) == hipSuccess));
  REQUIRE((hipDeviceSynchronize() == hipSuccess));
  float elapsed = -1;
  CHECK((hipEventElapsedTime(&elapsed, start, stop) == hipSuccess));
  CHECK((elapsed >= 0));
  CHECK((launch(nullptr, stop) == hipSuccess));
  CHECK((launch(start, nullptr) == hipSuccess));
  CHECK((launch(untimed, stop) == hipSuccess));
  REQUIRE((hipDeviceSynchronize() == hipSuccess));
  CHECK((hipEventElapsedTime(&elapsed, untimed, stop) == hipErrorInvalidHandle));
  CHECK((launch(stop, stop) == hipSuccess));
  CHECK((launch(nullptr, nullptr, 1) == hipSuccess));
  CHECK((launch(nullptr, nullptr, 12345) == hipSuccess));
  REQUIRE((hipDeviceSynchronize() == hipSuccess));
  fixture.check();

  CHECK((hipExtLaunchKernel(nullptr, dim3(1), dim3(1), arguments, 0, nullptr, nullptr, nullptr, 0) == hipErrorInvalidDeviceFunction));
  CHECK((hipExtLaunchKernel(kernel.address, dim3(1), dim3(1), nullptr, 0, nullptr, nullptr, nullptr, 0) == hipErrorInvalidValue));
  CHECK((hipExtLaunchKernel(kernel.address, dim3(1), dim3(0), arguments, 0, nullptr, never, nullptr, 0) == hipErrorInvalidConfiguration));
  CHECK((hipExtLaunchKernel(kernel.address, dim3(0), dim3(1), arguments, 0, nullptr, nullptr, never, 0) == hipErrorInvalidConfiguration));
  CHECK(
      (hipExtLaunchKernel(kernel.address, dim3(1), dim3(2048), arguments, 0, nullptr, nullptr, never, 0) == hipErrorInvalidConfiguration));
  CHECK((hipEventQuery(never) == hipSuccess));
  CHECK((hipEventElapsedTime(&elapsed, never, never) == hipErrorInvalidHandle));
  REQUIRE((hipEventDestroy(never) == hipSuccess));
  CHECK((hipExtLaunchKernel(kernel.address, dim3(1), dim3(1), arguments, 0, nullptr, never, nullptr, 0) == hipErrorInvalidValue));
  for (auto *const event : {start, stop, untimed})
    REQUIRE((hipEventDestroy(event) == hipSuccess));
  REQUIRE((hipFree(output) == hipSuccess));
}

TEST_CASE("HIP launches from a configuration and refuses what the real library refuses", "[hip][entry]") {
  gemstone_test::RpcFixture fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const auto image = gemstone::hsa::test::codeObjectFixture(1, true, true);
  hipModule_t module = nullptr;
  hipFunction_t function = nullptr;
  REQUIRE((hipModuleLoadData(&module, image.data()) == hipSuccess));
  REQUIRE((hipModuleGetFunction(&function, module, "add") == hipSuccess));
  uint32_t *output = allocate(1);
  uint32_t seed = 1;
  void *arguments[] = {&output, &seed};
  HIP_LAUNCH_CONFIG good{};
  good.gridDimX = good.gridDimY = good.gridDimZ = 1;
  good.blockDimX = good.blockDimY = good.blockDimZ = 1;
  const auto launch = [&](const HIP_LAUNCH_CONFIG &config) { return hipDrvLaunchKernelEx(&config, function, arguments, nullptr); };
  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = seed});
  CHECK((launch(good) == hipSuccess));
  void *extra[] = {HIP_LAUNCH_PARAM_END};
  CHECK((hipDrvLaunchKernelEx(&good, function, arguments, extra) == hipSuccess));
  const auto unknown = static_cast<hipLaunchAttributeID>(999);
  std::array<hipLaunchAttribute, 2> attributes{};
  HIP_LAUNCH_CONFIG attributed = good;
  attributed.attrs = attributes.data();
  attributed.numAttrs = 1;
  attributes[0].id = hipLaunchAttributeCooperative;
  attributes[0].value.cooperative = 1;
  CHECK((launch(attributed) == hipSuccess));
  attributes[1] = attributes[0];
  attributes[0].id = unknown;
  attributed.numAttrs = 2;
  CHECK((launch(attributed) == hipSuccess));
  REQUIRE((hipDeviceSynchronize() == hipSuccess));
  fixture.check();

  attributed.numAttrs = 1;
  for (const auto id : {hipLaunchAttributeCooperative, hipLaunchAttributeAccessPolicyWindow, unknown}) {
    CAPTURE(id);
    attributes[0] = {};
    attributes[0].id = id;
    CHECK((launch(attributed) == hipErrorInvalidConfiguration));
  }
  CHECK((hipDrvLaunchKernelEx(nullptr, nullptr, arguments, nullptr) == hipErrorInvalidResourceHandle));
  CHECK((hipDrvLaunchKernelEx(&good, nullptr, arguments, nullptr) == hipErrorInvalidResourceHandle));
  CHECK((hipDrvLaunchKernelEx(nullptr, function, arguments, nullptr) == hipErrorInvalidValue));
  CHECK((hipDrvLaunchKernelEx(&good, function, nullptr, nullptr) == hipErrorInvalidValue));
  using Shape = std::pair<dim3, dim3>;
  for (const auto &[grid, block] : {Shape{dim3(0), dim3(1)}, Shape{dim3(1, 0), dim3(1)}, Shape{dim3(1, 1, 0), dim3(1)},
                                    Shape{dim3(1), dim3(0)}, Shape{dim3(1), dim3(1, 0)}, Shape{dim3(1), dim3(1, 1, 0)},
                                    Shape{dim3(1), dim3(2048)}, Shape{dim3(1), dim3(64, 32)}, Shape{dim3(0x80000000U), dim3(64)}}) {
    CAPTURE(grid.x, grid.y, grid.z, block.x, block.y, block.z);
    HIP_LAUNCH_CONFIG config = good;
    config.gridDimX = grid.x;
    config.gridDimY = grid.y;
    config.gridDimZ = grid.z;
    config.blockDimX = block.x;
    config.blockDimY = block.y;
    config.blockDimZ = block.z;
    CHECK((launch(config) == hipErrorInvalidConfiguration));
    config.attrs = attributes.data();
    config.numAttrs = 1;
    attributes[0].id = hipLaunchAttributeCooperative;
    attributes[0].value.cooperative = 1;
    CHECK((launch(config) == hipErrorInvalidConfiguration));
  }
  HIP_LAUNCH_CONFIG shared = good;
  shared.sharedMemBytes = 0x10000000U;
  CHECK((launch(shared) == hipErrorInvalidValue));
  HIP_LAUNCH_CONFIG streamed = good;
  streamed.hStream = createStream();
  REQUIRE((hipStreamDestroy(streamed.hStream) == hipSuccess));
  CHECK((launch(streamed) == hipErrorInvalidResourceHandle));
  REQUIRE((hipModuleUnload(module) == hipSuccess));
  REQUIRE((hipFree(output) == hipSuccess));
}

TEST_CASE("HIP capture records an extended launch with its events", "[hip][entry]") {
  gemstone_test::RpcFixture fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const RegisteredKernel kernel;
  uint32_t *output = allocate(1);
  uint32_t seed = 1;
  void *arguments[] = {&output, &seed};
  auto *const stream = createStream();
  auto *const start = createEvent();
  auto *const stop = createEvent();
  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = seed});
  REQUIRE((hipStreamBeginCapture(stream, hipStreamCaptureModeGlobal) == hipSuccess));
  REQUIRE((hipExtLaunchKernel(kernel.address, dim3(1), dim3(1), arguments, 0, stream, nullptr, nullptr, 0) == hipSuccess));
  REQUIRE((hipExtLaunchKernel(kernel.address, dim3(1), dim3(1), arguments, 0, stream, start, stop, 0) == hipSuccess));
  hipGraph_t graph = nullptr;
  REQUIRE((hipStreamEndCapture(stream, &graph) == hipSuccess));
  const auto captured = nodes(graph);
  REQUIRE((captured.size() == 3));
  const auto text = printed(graph);
  CHECK((text.contains("label=\"0\nadd\n\"")));
  CHECK((text.contains("label=\"1\nEVENT_RECORD\"")));
  CHECK((text.contains("label=\"2\nadd\n\"")));
  CHECK((text.contains("\"graph_0_node_0\" -> \"graph_0_node_1\"\n\"graph_0_node_1\" -> \"graph_0_node_2\"\n}")));
  CHECK((dependencyCount(captured[0]) == 0));
  CHECK((dependencyCount(captured[1]) == 1));
  CHECK((dependencyCount(captured[2]) == 1));
  float elapsed = -1;
  CHECK((hipEventElapsedTime(&elapsed, start, stop) == hipErrorInvalidHandle));

  hipGraphExec_t exec = nullptr;
  REQUIRE((hipGraphInstantiateWithFlags(&exec, graph, 0) == hipSuccess));
  REQUIRE((hipGraphLaunch(exec, stream) == hipSuccess));
  REQUIRE((hipStreamSynchronize(stream) == hipSuccess));
  CHECK((hipEventElapsedTime(&elapsed, start, stop) == hipSuccess));
  fixture.check();
  REQUIRE((hipGraphExecDestroy(exec) == hipSuccess));
  REQUIRE((hipGraphDestroy(graph) == hipSuccess));
  REQUIRE((hipEventDestroy(start) == hipSuccess));
  REQUIRE((hipEventDestroy(stop) == hipSuccess));
  REQUIRE((hipStreamDestroy(stream) == hipSuccess));
  REQUIRE((hipFree(output) == hipSuccess));
}

TEST_CASE("HIP graph event record nodes record their event when launched", "[hip][entry]") {
  auto *const graph = createGraph();
  auto *const other = createGraph();
  auto *const foreign = emptyNode(other);
  auto *const event = createEvent();
  auto *const before = createEvent();
  hipGraphNode_t node = nullptr;
  CHECK((hipGraphAddEventRecordNode(nullptr, graph, nullptr, 0, event) == hipErrorInvalidValue));
  CHECK((hipGraphAddEventRecordNode(&node, nullptr, nullptr, 0, event) == hipErrorInvalidValue));
  CHECK((hipGraphAddEventRecordNode(&node, graph, nullptr, 0, nullptr) == hipErrorInvalidValue));
  CHECK((hipGraphAddEventRecordNode(&node, graph, nullptr, 1, event) == hipErrorInvalidValue));
  CHECK((hipGraphAddEventRecordNode(&node, graph, &foreign, 1, event) == hipErrorInvalidValue));

  auto *const clean = createGraph();
  auto *const first = emptyNode(clean);
  REQUIRE((hipGraphAddEventRecordNode(&node, clean, &first, 1, event) == hipSuccess));
  CHECK((printed(clean).contains("label=\"1\nEVENT_RECORD\"")));
  hipGraphExec_t exec = nullptr;
  REQUIRE((hipGraphInstantiate(&exec, clean, nullptr, nullptr, 0) == hipSuccess));
  auto *const stream = createStream();
  REQUIRE((hipEventRecord(before, stream) == hipSuccess));
  float elapsed = -1;
  CHECK((hipEventElapsedTime(&elapsed, before, event) == hipErrorInvalidHandle));
  REQUIRE((hipGraphLaunch(exec, stream) == hipSuccess));
  REQUIRE((hipEventSynchronize(event) == hipSuccess));
  CHECK((hipEventElapsedTime(&elapsed, before, event) == hipSuccess));
  CHECK((elapsed >= 0));
  REQUIRE((hipEventDestroy(event) == hipSuccess));
  CHECK((hipGraphLaunch(exec, stream) == hipErrorInvalidHandle));
  CHECK((hipStreamSynchronize(stream) == hipSuccess));

  REQUIRE((hipGraphExecDestroy(exec) == hipSuccess));
  for (auto *const each : {graph, other, clean})
    REQUIRE((hipGraphDestroy(each) == hipSuccess));
  REQUIRE((hipEventDestroy(before) == hipSuccess));
  REQUIRE((hipStreamDestroy(stream) == hipSuccess));
}

TEST_CASE("HIP graphs print themselves in DOT form", "[hip][entry]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const RegisteredKernel kernel;
  const auto directory = std::filesystem::path(gemstone::platform::createTemporaryDirectory("gsdot-XXXXXX"));
  const auto path = (directory / "graph.dot").string();
  auto *const graph = createGraph();
  CHECK((hipGraphDebugDotPrint(nullptr, path.c_str(), 0) == hipErrorInvalidValue));
  CHECK((hipGraphDebugDotPrint(graph, nullptr, 0) == hipErrorInvalidValue));
  CHECK((hipGraphDebugDotPrint(graph, (directory / "missing" / "graph.dot").string().c_str(), 0) == hipErrorOperatingSystem));
  CHECK((hipGraphDebugDotPrint(graph, "", 0) == hipErrorOperatingSystem));
  REQUIRE((hipGraphDebugDotPrint(graph, path.c_str(), 0) == hipSuccess));
  CHECK((contents(path) == "digraph dot {\nsubgraph cluster_0 {\nlabel=\"graph_0\"graph[style=\"dashed\"];\n\n}\n}\n"));

  uint32_t *output = allocate(64);
  uint32_t seed = 7;
  void *arguments[] = {&output, &seed};
  hipKernelNodeParams params{};
  params.func = reinterpret_cast<void *>(&addKernel);
  params.gridDim = dim3(1);
  params.blockDim = dim3(1);
  params.kernelParams = arguments;
  std::array<hipGraphNode_t, 6> added{};
  REQUIRE((hipGraphAddKernelNode(added.data(), graph, nullptr, 0, &params) == hipSuccess));
  hipMemsetParams set{};
  set.dst = output;
  set.value = 1;
  set.elementSize = 4;
  set.width = 64;
  set.height = 1;
  REQUIRE((hipGraphAddMemsetNode(&added[1], graph, added.data(), 1, &set) == hipSuccess));
  static uint32_t host[64];
  REQUIRE((hipGraphAddMemcpyNode1D(&added[2], graph, &added[1], 1, host, output, sizeof(host), hipMemcpyDeviceToHost) == hipSuccess));
  const hipHostNodeParams hostParams{.fn = nothing, .userData = nullptr};
  REQUIRE((hipGraphAddHostNode(&added[3], graph, &added[2], 1, &hostParams) == hipSuccess));
  auto *const event = createEvent();
  REQUIRE((hipGraphAddEventRecordNode(&added[4], graph, &added[3], 1, event) == hipSuccess));
  added[5] = emptyNode(graph, {added[1], added[4]});
  REQUIRE((hipGraphDebugDotPrint(graph, path.c_str(), 0) == hipSuccess));
  CHECK((contents(path)
         == "digraph dot {\n"
            "subgraph cluster_0 {\n"
            "label=\"graph_0\"graph[style=\"dashed\"];\n"
            "\n"
            "\"graph_0_node_0\"[style=\"bold\"shape=\"octagon\"label=\"0\nadd\n\"];\n"
            "\n"
            "\"graph_0_node_1\"[style=\"solid\"shape=\"invtrapezium\"label=\"1\nMEMSET\n(1,256)\"];\n"
            "\n"
            "\"graph_0_node_2\"[style=\"solid\"shape=\"trapezium\"label=\"2\nMEMCPY\n(DtoH,256)\"];\n"
            "\n"
            "\"graph_0_node_3\"[style=\"solid\"shape=\"rectangle\"label=\"3\nHOST\"];\n"
            "\n"
            "\"graph_0_node_4\"[style=\"solid\"shape=\"rectangle\"label=\"4\nEVENT_RECORD\"];\n"
            "\n"
            "\"graph_0_node_5\"[style=\"solid\"shape=\"rectangle\"label=\"5\nEMPTY\"];\n"
            "\n"
            "\"graph_0_node_0\" -> \"graph_0_node_1\"\n"
            "\"graph_0_node_1\" -> \"graph_0_node_2\"\n"
            "\"graph_0_node_1\" -> \"graph_0_node_5\"\n"
            "\"graph_0_node_2\" -> \"graph_0_node_3\"\n"
            "\"graph_0_node_3\" -> \"graph_0_node_4\"\n"
            "\"graph_0_node_4\" -> \"graph_0_node_5\"\n"
            "}\n"
            "}\n"));
  CHECK((hipGraphDebugDotPrint(graph, path.c_str(), hipGraphDebugDotFlagsVerbose) == hipSuccess));
  CHECK((hipGraphDebugDotPrint(graph, path.c_str(), 0xffffffffU) == hipSuccess));
  REQUIRE((hipGraphDestroy(graph) == hipSuccess));
  REQUIRE((hipEventDestroy(event) == hipSuccess));
  REQUIRE((hipFree(output) == hipSuccess));
  std::filesystem::remove_all(directory);
}

TEST_CASE("HIP graph nodes list their dependencies", "[hip][entry]") {
  auto *const graph = createGraph();
  auto *const a = emptyNode(graph);
  auto *const b = emptyNode(graph);
  auto *const c = emptyNode(graph, {b, a});
  int junk = 0;
  size_t count = 77;
  CHECK((hipGraphNodeGetDependencies(nullptr, nullptr, &count) == hipErrorInvalidValue));
  CHECK((hipGraphNodeGetDependencies(c, nullptr, nullptr) == hipErrorInvalidValue));
  CHECK((hipGraphNodeGetDependencies(reinterpret_cast<hipGraphNode_t>(&junk), nullptr, &count) == hipErrorInvalidValue));
  CHECK((count == 77));
  CHECK((dependencyCount(a) == 0));
  CHECK((dependencyCount(c) == 2));

  auto *const untouched = reinterpret_cast<hipGraphNode_t>(&junk);
  using Listing = std::tuple<size_t, size_t, std::array<hipGraphNode_t, 4>>;
  for (const auto &[capacity, count, expected] :
       {Listing{0, 0, {untouched, untouched, untouched, untouched}}, Listing{1, 1, {b, untouched, untouched, untouched}},
        Listing{2, 2, {b, a, untouched, untouched}}, Listing{4, 2, {b, a, nullptr, nullptr}}}) {
    CAPTURE(capacity);
    std::array<hipGraphNode_t, 4> found{untouched, untouched, untouched, untouched};
    size_t size = capacity;
    CHECK((hipGraphNodeGetDependencies(c, found.data(), &size) == hipSuccess));
    CHECK((size == count));
    CHECK((found == expected));
  }
  REQUIRE((hipGraphDestroy(graph) == hipSuccess));
  std::array<hipGraphNode_t, 4> found{};
  size_t size = 4;
  CHECK((hipGraphNodeGetDependencies(c, found.data(), &size) == hipErrorInvalidValue));
}

TEST_CASE("HIP user objects run their destructor when the last reference goes", "[hip][entry]") {
  int destroyed = 0;
  hipUserObject_t object = nullptr;
  constexpr unsigned tooMany = unsigned{INT_MAX} + 1U;
  CHECK((hipUserObjectCreate(nullptr, &destroyed, countDestroy, 1, hipUserObjectNoDestructorSync) == hipErrorInvalidValue));
  CHECK((hipUserObjectCreate(&object, &destroyed, nullptr, 1, hipUserObjectNoDestructorSync) == hipErrorInvalidValue));
  CHECK((hipUserObjectCreate(&object, &destroyed, countDestroy, 0, hipUserObjectNoDestructorSync) == hipErrorInvalidValue));
  CHECK((hipUserObjectCreate(&object, &destroyed, countDestroy, tooMany, hipUserObjectNoDestructorSync) == hipErrorInvalidValue));
  for (const int flags : {0, 3})
    CHECK((hipUserObjectCreate(&object, &destroyed, countDestroy, 1, static_cast<hipUserObjectFlags>(flags)) == hipErrorInvalidValue));
  CHECK((object == nullptr));
  CHECK((hipUserObjectCreate(&object, nullptr, nothing, 1, hipUserObjectNoDestructorSync) == hipSuccess));
  CHECK((hipUserObjectRelease(object, 1) == hipSuccess));
  CHECK((hipUserObjectRelease(nullptr, 1) == hipErrorInvalidValue));
  CHECK((hipUserObjectRetain(nullptr, 1) == hipErrorInvalidValue));

  object = createObject(destroyed, 2);
  CHECK((hipUserObjectRelease(object, 0) == hipErrorInvalidValue));
  CHECK((hipUserObjectRetain(object, 0) == hipErrorInvalidValue));
  CHECK((hipUserObjectRetain(object, tooMany) == hipErrorInvalidValue));
  CHECK((hipUserObjectRelease(object, tooMany) == hipErrorInvalidValue));
  CHECK((hipUserObjectRelease(object, 3) == hipSuccess));
  CHECK((destroyed == 0));
  CHECK((hipUserObjectRelease(object, 2) == hipSuccess));
  CHECK((destroyed == 1));
  CHECK((hipUserObjectRelease(object, 1) == hipSuccess));
  CHECK((hipUserObjectRetain(object, 1) == hipSuccess));
  CHECK((destroyed == 1));
}

TEST_CASE("HIP graphs hold references to user objects", "[hip][entry]") {
  constexpr unsigned tooMany = unsigned{INT_MAX} + 1U;
  int destroyed = 0;
  hipGraph_t graph = createGraph();
  hipUserObject_t object = createObject(destroyed);
  CHECK((hipGraphRetainUserObject(nullptr, object, 1, 0) == hipErrorInvalidValue));
  CHECK((hipGraphRetainUserObject(graph, nullptr, 1, 0) == hipErrorInvalidValue));
  CHECK((hipGraphRetainUserObject(graph, object, 0, 0) == hipErrorInvalidValue));
  CHECK((hipGraphRetainUserObject(graph, object, tooMany, 0) == hipErrorInvalidValue));
  CHECK((hipGraphRetainUserObject(graph, object, 1, 2) == hipErrorInvalidValue));
  CHECK((hipGraphReleaseUserObject(nullptr, object, 1) == hipErrorInvalidValue));
  CHECK((hipGraphReleaseUserObject(graph, nullptr, 1) == hipErrorInvalidValue));
  CHECK((hipGraphReleaseUserObject(graph, object, 0) == hipErrorInvalidValue));
  CHECK((hipGraphReleaseUserObject(graph, object, 1) == hipSuccess));
  CHECK((destroyed == 0));

  REQUIRE((hipGraphRetainUserObject(graph, object, 1, hipGraphUserObjectMove) == hipSuccess));
  CHECK((destroyed == 0));
  REQUIRE((hipGraphDestroy(graph) == hipSuccess));
  CHECK((destroyed == 1));
  graph = createGraph();
  CHECK((hipGraphRetainUserObject(graph, object, 1, 0) == hipSuccess));
  CHECK((destroyed == 1));

  destroyed = 0;
  object = createObject(destroyed);
  REQUIRE((hipGraphRetainUserObject(graph, object, 1, 0) == hipSuccess));
  REQUIRE((hipUserObjectRelease(object, 1) == hipSuccess));
  CHECK((destroyed == 0));
  REQUIRE((hipGraphDestroy(graph) == hipSuccess));
  CHECK((destroyed == 1));

  destroyed = 0;
  object = createObject(destroyed);
  graph = createGraph();
  REQUIRE((hipGraphRetainUserObject(graph, object, 1, 0) == hipSuccess));
  REQUIRE((hipGraphDestroy(graph) == hipSuccess));
  CHECK((destroyed == 0));
  REQUIRE((hipUserObjectRelease(object, 1) == hipSuccess));
  CHECK((destroyed == 1));

  for (const bool clone : {false, true}) {
    CAPTURE(clone);
    destroyed = 0;
    object = createObject(destroyed);
    graph = createGraph();
    (void)emptyNode(graph);
    REQUIRE((hipGraphRetainUserObject(graph, object, 1, hipGraphUserObjectMove) == hipSuccess));
    hipGraphExec_t exec = nullptr;
    hipGraph_t copy = nullptr;
    if (clone) REQUIRE((hipGraphClone(&copy, graph) == hipSuccess));
    else REQUIRE((hipGraphInstantiate(&exec, graph, nullptr, nullptr, 0) == hipSuccess));
    REQUIRE((hipGraphDestroy(graph) == hipSuccess));
    CHECK((destroyed == 0));
    if (clone) REQUIRE((hipGraphDestroy(copy) == hipSuccess));
    else REQUIRE((hipGraphExecDestroy(exec) == hipSuccess));
    CHECK((destroyed == 1));
  }

  destroyed = 0;
  object = createObject(destroyed);
  graph = createGraph();
  REQUIRE((hipGraphRetainUserObject(graph, object, 1, hipGraphUserObjectMove) == hipSuccess));
  CHECK((hipGraphReleaseUserObject(graph, object, 1) == hipSuccess));
  CHECK((destroyed == 1));
  REQUIRE((hipGraphDestroy(graph) == hipSuccess));
  CHECK((destroyed == 1));
}

TEST_CASE("HIP kernel names come from the loaded kernel", "[hip][entry]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const RegisteredKernel kernel;
  const auto name = [](const char *text) { return std::string(text ? text : "(null)"); };
  CHECK((name(hipKernelNameRefByPtr(kernel.address, nullptr)) == "add"));
  auto *const stream = createStream();
  CHECK((name(hipKernelNameRefByPtr(kernel.address, stream)) == "add"));
  int unknown = 0;
  CHECK((hipKernelNameRefByPtr(nullptr, nullptr) == nullptr));
  CHECK((hipKernelNameRefByPtr(&unknown, nullptr) == nullptr));
  CHECK((hipKernelNameRef(nullptr) == nullptr));
  const auto image = gemstone::hsa::test::codeObjectFixture(1, true, true);
  hipModule_t module = nullptr;
  hipFunction_t function = nullptr;
  REQUIRE((hipModuleLoadData(&module, image.data()) == hipSuccess));
  REQUIRE((hipModuleGetFunction(&function, module, "add") == hipSuccess));
  CHECK((name(hipKernelNameRef(function)) == "add"));
  CHECK((hipGetLastError() == hipSuccess));
  REQUIRE((hipModuleUnload(module) == hipSuccess));
  REQUIRE((hipStreamDestroy(stream) == hipSuccess));
}

TEST_CASE("HIP reports the allocation around a pointer", "[hip][entry]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  void *device = nullptr;
  void *host = nullptr;
  void *managed = nullptr;
  REQUIRE((hipMalloc(&device, 4096) == hipSuccess));
  REQUIRE((hipHostMalloc(&host, 8192, 0) == hipSuccess));
  REQUIRE((hipMallocManaged(&managed, 8192, hipMemAttachGlobal) == hipSuccess));
  std::vector<char> heap(16384);
  REQUIRE((hipHostRegister(heap.data(), 8192, 0) == hipSuccess));
  char stack = 0;
  static char fixed = 0;
  const auto bytes = [](void *pointer) { return static_cast<char *>(pointer); };

  using Range = std::tuple<const char *, void *, void *, size_t>;
  for (const auto &[label, pointer, start, length] :
       {Range{"device", device, device, 4096}, Range{"interior", bytes(device) + 100, device, 4096},
        Range{"last", bytes(device) + 4095, device, 4096}, Range{"host", host, host, 8192},
        Range{"host interior", bytes(host) + 100, host, 8192}, Range{"managed", managed, managed, 8192},
        Range{"registered", heap.data() + 100, heap.data(), 8192}}) {
    CAPTURE(label);
    hipDeviceptr_t base = nullptr;
    size_t size = 0;
    CHECK((hipMemGetAddressRange(&base, &size, pointer) == hipSuccess));
    CHECK((base == start));
    CHECK((size == length));
    size = 0;
    CHECK((hipMemPtrGetInfo(pointer, &size) == hipSuccess));
    CHECK((size == length));
  }
  for (void *pointer : {static_cast<void *>(bytes(device) + 4096), static_cast<void *>(heap.data() + 8192), static_cast<void *>(&stack),
                        static_cast<void *>(&fixed)}) {
    hipDeviceptr_t base = &stack;
    size_t size = 77;
    CHECK((hipMemGetAddressRange(&base, &size, pointer) == hipErrorNotFound));
    CHECK((base == &stack));
    CHECK((size == 77));
    CHECK((hipMemPtrGetInfo(pointer, &size) == hipErrorInvalidValue));
    CHECK((size == 77));
  }
  hipDeviceptr_t base = nullptr;
  size_t size = 77;
  CHECK((hipMemGetAddressRange(&base, &size, nullptr) == hipErrorNotFound));
  CHECK((hipMemGetAddressRange(nullptr, &size, device) == hipErrorInvalidValue));
  CHECK((hipMemGetAddressRange(&base, nullptr, device) == hipErrorInvalidValue));
  CHECK((hipMemPtrGetInfo(device, nullptr) == hipErrorInvalidValue));
  CHECK((hipMemPtrGetInfo(nullptr, &size) == hipSuccess));
  CHECK((size == 0));

  REQUIRE((hipHostUnregister(heap.data()) == hipSuccess));
  REQUIRE((hipFree(managed) == hipSuccess));
  REQUIRE((hipHostFree(host) == hipSuccess));
  REQUIRE((hipFree(device) == hipSuccess));
  CHECK((hipMemGetAddressRange(&base, &size, device) == hipErrorNotFound));
  CHECK((hipMemPtrGetInfo(device, &size) == hipErrorInvalidValue));
}

TEST_CASE("HIP capture dependencies can be added to and replaced", "[hip][entry]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  uint32_t *device = allocate(4);
  auto *const stream = createStream();
  auto *const other = createStream();
  auto *const foreignGraph = createGraph();
  hipGraphNode_t foreign = emptyNode(foreignGraph);
  CHECK((hipStreamUpdateCaptureDependencies(stream, nullptr, 3, 9) == hipErrorIllegalState));
  REQUIRE((hipStreamBeginCapture(stream, hipStreamCaptureModeGlobal) == hipSuccess));
  hipGraph_t graph = nullptr;
  const auto frontier = [&] {
    hipStreamCaptureStatus status{};
    unsigned long long id = 0;
    const hipGraphNode_t *dependencies = nullptr;
    size_t count = 0;
    REQUIRE((hipStreamGetCaptureInfo_v2(stream, &status, &id, &graph, &dependencies, &count) == hipSuccess));
    CHECK((status == hipStreamCaptureStatusActive));
    return count;
  };
  const auto update = [&](hipGraphNode_t *list, size_t count, unsigned flags) {
    return hipStreamUpdateCaptureDependencies(stream, list, count, flags);
  };
  CHECK((frontier() == 0));
  CHECK((update(nullptr, 0, hipStreamAddCaptureDependencies) == hipSuccess));
  CHECK((update(nullptr, 0, hipStreamSetCaptureDependencies) == hipSuccess));
  CHECK((update(nullptr, 0, 2) == hipErrorInvalidValue));
  CHECK((update(nullptr, 1, hipStreamAddCaptureDependencies) == hipErrorInvalidValue));
  CHECK((update(&foreign, 1, hipStreamAddCaptureDependencies) == hipErrorInvalidValue));

  REQUIRE((hipMemsetAsync(device, 1, 4, stream) == hipSuccess));
  CHECK((frontier() == 1));
  REQUIRE((hipMemsetAsync(device, 2, 4, stream) == hipSuccess));
  CHECK((frontier() == 1));
  auto list = nodes(graph);
  REQUIRE((list.size() == 2));
  CHECK((printed(graph).contains("label=\"0\nMEMSET\n(1,4)\"")));
  CHECK((dependencyCount(list[0]) == 0));
  CHECK((dependencyCount(list[1]) == 1));
  hipGraphNode_t null = nullptr;
  CHECK((update(list.data(), 1, 2) == hipErrorInvalidValue));
  CHECK((update(list.data(), 3, hipStreamAddCaptureDependencies) == hipErrorInvalidValue));
  CHECK((update(&null, 1, hipStreamAddCaptureDependencies) == hipErrorInvalidValue));
  CHECK((frontier() == 1));
  CHECK((update(list.data(), 1, hipStreamAddCaptureDependencies) == hipSuccess));
  CHECK((frontier() == 2));
  CHECK((update(list.data(), 1, hipStreamAddCaptureDependencies) == hipSuccess));
  CHECK((frontier() == 2));
  hipGraphNode_t twice[] = {list[0], list[0]};
  CHECK((update(twice, 2, hipStreamSetCaptureDependencies) == hipSuccess));
  CHECK((frontier() == 1));
  CHECK((update(nullptr, 0, hipStreamAddCaptureDependencies) == hipSuccess));
  CHECK((frontier() == 1));
  CHECK((update(nullptr, 0, hipStreamSetCaptureDependencies) == hipSuccess));
  CHECK((frontier() == 0));
  REQUIRE((hipMemsetAsync(device, 3, 4, stream) == hipSuccess));
  list = nodes(graph);
  REQUIRE((list.size() == 3));
  CHECK((dependencyCount(list[2]) == 0));
  CHECK((hipStreamUpdateCaptureDependencies(other, nullptr, 0, 0) == hipErrorIllegalState));
  hipGraph_t captured = nullptr;
  REQUIRE((hipStreamEndCapture(stream, &captured) == hipSuccess));
  REQUIRE((hipGraphDestroy(captured) == hipSuccess));
  REQUIRE((hipGraphDestroy(foreignGraph) == hipSuccess));
  REQUIRE((hipStreamDestroy(stream) == hipSuccess));
  REQUIRE((hipStreamDestroy(other) == hipSuccess));
  REQUIRE((hipFree(device) == hipSuccess));
}

TEST_CASE("HIP streams write values to known memory in order", "[hip][entry]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  uint32_t *device = allocate(16);
  auto *const stream = createStream();
  uint32_t local = 0;
  std::vector<uint32_t> heap(4096);
  CHECK((hipStreamWriteValue32(stream, nullptr, 1, 0) == hipErrorInvalidValue));
  CHECK((hipStreamWriteValue32(stream, &local, 1, 0) == hipErrorInvalidValue));
  CHECK((hipStreamWriteValue32(stream, heap.data(), 1, 0) == hipErrorInvalidValue));
  CHECK((hipStreamWriteValue32(stream, device + 16, 1, 0) == hipErrorInvalidValue));
  CHECK((hipStreamWriteValue64(stream, nullptr, 1, 0) == hipErrorInvalidValue));
  CHECK((hipStreamWriteValue32(reinterpret_cast<hipStream_t>(&local), device, 1, 0) == hipErrorContextIsDestroyed));

  CHECK((hipStreamWriteValue32(stream, device, 5, 0) == hipSuccess));
  CHECK((hipStreamWriteValue32(stream, device + 1, 6, 12345) == hipSuccess));
  CHECK((hipStreamWriteValue32(stream, reinterpret_cast<char *>(device) + 9, 0x01020304, 0) == hipSuccess));
  CHECK((hipStreamWriteValue64(stream, device + 4, 0x100000002ULL, 0) == hipSuccess));
  REQUIRE((hipStreamSynchronize(stream) == hipSuccess));
  CHECK((word(device) == 5));
  CHECK((word(device + 1) == 6));
  CHECK((word(device + 2) == 0x02030400));
  CHECK((word(device + 3) == 1));
  CHECK((word(device + 4) == 2));
  CHECK((word(device + 5) == 1));

  uint32_t *host = nullptr;
  uint32_t *managed = nullptr;
  REQUIRE((hipHostMalloc(&host, 64, 0) == hipSuccess));
  REQUIRE((hipMallocManaged(&managed, 64, hipMemAttachGlobal) == hipSuccess));
  REQUIRE((hipHostRegister(heap.data(), 64, 0) == hipSuccess));
  CHECK((hipStreamWriteValue32(stream, host, 8, 0) == hipSuccess));
  CHECK((hipStreamWriteValue32(stream, managed, 9, 0) == hipSuccess));
  CHECK((hipStreamWriteValue32(stream, heap.data(), 10, 0) == hipSuccess));
  REQUIRE((hipStreamSynchronize(stream) == hipSuccess));
  CHECK((*host == 8));
  CHECK((*managed == 9));
  CHECK((heap[0] == 10));
  for (auto *const implicit : {static_cast<hipStream_t>(nullptr), hipStreamPerThread}) {
    CHECK((hipStreamWriteValue32(implicit, device, 11, 0) == hipSuccess));
    REQUIRE((hipDeviceSynchronize() == hipSuccess));
    CHECK((word(device) == 11));
  }

  REQUIRE((hipStreamBeginCapture(stream, hipStreamCaptureModeGlobal) == hipSuccess));
  CHECK((hipStreamWriteValue32(stream, device, 13, 0) == hipSuccess));
  CHECK((hipStreamWaitValue32(stream, device, 13, hipStreamWaitValueEq, 0xffffffff) == hipSuccess));
  hipStreamCaptureStatus status{};
  CHECK((hipStreamIsCapturing(stream, &status) == hipSuccess));
  CHECK((status == hipStreamCaptureStatusActive));
  hipGraph_t graph = nullptr;
  REQUIRE((hipStreamEndCapture(stream, &graph) == hipSuccess));
  CHECK((nodes(graph).empty()));
  REQUIRE((hipGraphDestroy(graph) == hipSuccess));
  REQUIRE((hipStreamSynchronize(stream) == hipSuccess));
  CHECK((word(device) == 13));

  REQUIRE((hipHostUnregister(heap.data()) == hipSuccess));
  REQUIRE((hipFree(managed) == hipSuccess));
  REQUIRE((hipHostFree(host) == hipSuccess));
  REQUIRE((hipStreamDestroy(stream) == hipSuccess));
  REQUIRE((hipFree(device) == hipSuccess));
}

TEST_CASE("HIP streams wait until a value meets the condition", "[hip][entry]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  uint32_t *device = allocate(16);
  uint32_t *done = device + 8;
  auto *const stream = createStream(hipStreamNonBlocking);
  auto *const writer = createStream(hipStreamNonBlocking);
  uint32_t local = 0;
  CHECK((hipStreamWaitValue32(stream, nullptr, 1, hipStreamWaitValueEq, 0xffffffff) == hipErrorInvalidValue));
  CHECK((hipStreamWaitValue32(stream, &local, 0, hipStreamWaitValueEq, 0xffffffff) == hipErrorInvalidValue));
  CHECK((hipStreamWaitValue32(stream, device, 0, 4, 0xffffffff) == hipErrorInvalidValue));
  CHECK((hipStreamWaitValue32(stream, device, 0, 12345, 0xffffffff) == hipErrorInvalidValue));
  CHECK((hipStreamWaitValue32(stream, device + 16, 0, hipStreamWaitValueEq, 0xffffffff) == hipErrorInvalidValue));
  CHECK((hipStreamWaitValue64(stream, nullptr, 1, hipStreamWaitValueEq, ~0ULL) == hipErrorInvalidValue));

  using Wait = std::tuple<const char *, unsigned, uint32_t, uint32_t, uint32_t, uint32_t>;
  uint32_t round = 0;
  for (const auto &[label, condition, initial, value, mask, release] :
       {Wait{"gte", hipStreamWaitValueGte, 4, 5, 0xffffffff, 7}, Wait{"gte high", hipStreamWaitValueGte, 0, 5, 0xffffffff, 0x80000000U},
        Wait{"gte masked", hipStreamWaitValueGte, 0xf0, 5, 0x0f, 0x07}, Wait{"eq", hipStreamWaitValueEq, 4, 5, 0xffffffff, 5},
        Wait{"eq masked", hipStreamWaitValueEq, 0x14, 0x05, 0x0f, 0x25}, Wait{"and", hipStreamWaitValueAnd, 2, 1, 0xffffffff, 3},
        Wait{"nor", hipStreamWaitValueNor, 0xfffffffe, 1, 0xffffffff, 0}}) {
    CAPTURE(label);
    ++round;
    REQUIRE((hipStreamWriteValue32(writer, device, initial, 0) == hipSuccess));
    REQUIRE((hipStreamSynchronize(writer) == hipSuccess));
    REQUIRE((hipStreamWaitValue32(stream, device, value, condition, mask) == hipSuccess));
    REQUIRE((hipStreamWriteValue32(stream, done, round, 0) == hipSuccess));
    std::this_thread::sleep_for(std::chrono::milliseconds(20));
    CHECK((hipStreamQuery(stream) == hipErrorNotReady));
    REQUIRE((hipStreamWriteValue32(writer, device, release, 0) == hipSuccess));
    REQUIRE((hipStreamSynchronize(stream) == hipSuccess));
    CHECK((word(done) == round));
  }

  uint64_t *wide = reinterpret_cast<uint64_t *>(device + 10);
  REQUIRE((hipStreamWaitValue64(stream, wide, 0x100000000ULL, hipStreamWaitValueGte, ~0ULL) == hipSuccess));
  std::this_thread::sleep_for(std::chrono::milliseconds(20));
  CHECK((hipStreamQuery(stream) == hipErrorNotReady));
  REQUIRE((hipStreamWriteValue64(writer, wide, 0x200000000ULL, 0) == hipSuccess));
  REQUIRE((hipStreamSynchronize(stream) == hipSuccess));
  REQUIRE((hipStreamDestroy(stream) == hipSuccess));
  REQUIRE((hipStreamDestroy(writer) == hipSuccess));
  REQUIRE((hipFree(device) == hipSuccess));
}

TEST_CASE("HIP answers the device attributes PyTorch reads", "[hip][entry]") {
  const auto attribute = [](hipDeviceAttribute_t which) {
    int value = -7;
    CHECK((hipDeviceGetAttribute(&value, which, 0) == hipSuccess));
    return value;
  };
  CHECK((attribute(hipDeviceAttributeCanUseStreamWaitValue) == 1));
  CHECK((attribute(hipDeviceAttributeFineGrainSupport) == 0));
  CHECK((attribute(hipDeviceAttributeHostRegisterSupported) == 1));
  CHECK((attribute(hipDeviceAttributeMaxAvailableVgprsPerThread) == 256));
  hipDeviceProp_t properties{};
  REQUIRE((hipGetDeviceProperties(&properties, 0) == hipSuccess));
  CHECK((properties.hostRegisterSupported == 1));
  for (const auto &[which, property] : {std::pair{hipDeviceAttributeHdpMemFlushCntl, properties.hdpMemFlushCntl},
                                        std::pair{hipDeviceAttributeHdpRegFlushCntl, properties.hdpRegFlushCntl}}) {
    unsigned int *flush = nullptr;
    CHECK((hipDeviceGetAttribute(reinterpret_cast<int *>(&flush), which, 0) == hipSuccess));
    REQUIRE((flush != nullptr));
    CHECK((flush == property));
    if (property) *property = 1;
  }
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "gfx90a");
  CHECK((attribute(hipDeviceAttributeMaxAvailableVgprsPerThread) == 512));
}

TEST_CASE("HIP event creation refuses flags it does not know", "[hip][entry]") {
  hipEvent_t event = nullptr;
  for (const unsigned flags :
       {unsigned{hipEventInterprocess}, 0x8000U, 0x8U, unsigned{hipEventReleaseToDevice} | hipEventReleaseToSystem}) {
    CAPTURE(flags);
    CHECK((hipEventCreateWithFlags(&event, flags) == hipErrorInvalidValue));
    CHECK((event == nullptr));
  }
  for (const unsigned flags :
       {unsigned{hipEventBlockingSync}, unsigned{hipEventReleaseToDevice}, hipEventReleaseToSystem, unsigned{hipEventDisableSystemFence}}) {
    CAPTURE(flags);
    CHECK((hipEventCreateWithFlags(&event, flags) == hipSuccess));
    CHECK((hipEventDestroy(event) == hipSuccess));
  }
}

#ifdef __linux__
TEST_CASE("HIP peer opens an interprocess event", "[.peer]") {
  const auto peer = gemstone_test::connectPeer();
  REQUIRE((hipInit(0) == hipSuccess));
  const auto handle = peer.receive<hipIpcEventHandle_t>();
  hipEvent_t event = nullptr;
  hipEvent_t again = nullptr;
  CHECK((hipIpcOpenEventHandle(&event, hipIpcEventHandle_t{}) == hipErrorInvalidValue));
  REQUIRE((hipIpcOpenEventHandle(&event, handle) == hipSuccess));
  REQUIRE((hipIpcOpenEventHandle(&again, handle) == hipSuccess));
  CHECK((hipEventQuery(event) == hipSuccess));
  peer.send('o');
  (void)peer.receive<char>();

  auto *const stream = createStream(hipStreamNonBlocking);
  CHECK((hipEventQuery(event) == hipErrorNotReady));
  REQUIRE((hipStreamWaitEvent(stream, event, 0) == hipSuccess));
  std::this_thread::sleep_for(std::chrono::milliseconds(20));
  CHECK((hipStreamQuery(stream) == hipErrorNotReady));
  float elapsed = 0;
  CHECK((hipEventElapsedTime(&elapsed, event, event) == hipErrorInvalidHandle));
  hipIpcEventHandle_t reexported{};
  CHECK((hipIpcGetEventHandle(&reexported, event) == hipSuccess));
  CHECK((std::memcmp(&reexported, &handle, sizeof(handle)) == 0));
  peer.send('w');
  CHECK((hipEventSynchronize(event) == hipSuccess));
  CHECK((hipStreamSynchronize(stream) == hipSuccess));
  CHECK((hipEventQuery(again) == hipSuccess));
  (void)peer.receive<char>();

  REQUIRE((hipEventRecord(event, stream) == hipSuccess));
  CHECK((hipEventSynchronize(event) == hipSuccess));
  CHECK((hipEventDestroy(event) == hipSuccess));
  CHECK((hipEventDestroy(again) == hipSuccess));
  REQUIRE((hipStreamDestroy(stream) == hipSuccess));
  peer.send('d');
}

TEST_CASE("HIP shares an event with a second process", "[hip][entry]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  auto *const shared = createEvent(hipEventInterprocess | hipEventDisableTiming);
  auto *const plain = createEvent();
  auto *const untimed = createEvent(hipEventDisableTiming);
  hipIpcEventHandle_t handle{};
  CHECK((hipIpcGetEventHandle(nullptr, shared) == hipErrorInvalidValue));
  CHECK((hipIpcGetEventHandle(&handle, nullptr) == hipErrorInvalidValue));
  CHECK((hipIpcGetEventHandle(&handle, plain) == hipErrorInvalidConfiguration));
  CHECK((hipIpcGetEventHandle(&handle, untimed) == hipErrorInvalidConfiguration));
  REQUIRE((hipIpcGetEventHandle(&handle, shared) == hipSuccess));
  CHECK((hipEventQuery(shared) == hipSuccess));
  CHECK((hipEventSynchronize(shared) == hipSuccess));
  hipEvent_t own = nullptr;
  CHECK((hipIpcOpenEventHandle(nullptr, handle) == hipErrorInvalidValue));
  CHECK((hipIpcOpenEventHandle(&own, handle) == hipErrorInvalidContext));
  CHECK((own == nullptr));
  auto *const stream = createStream(hipStreamNonBlocking);
  REQUIRE((hipEventRecord(shared, stream) == hipSuccess));
  CHECK((hipEventSynchronize(shared) == hipSuccess));
  REQUIRE((hipEventRecord(plain, stream) == hipSuccess));
  float elapsed = 0;
  CHECK((hipEventElapsedTime(&elapsed, plain, shared) == hipErrorInvalidHandle));
  REQUIRE((hipStreamWaitEvent(stream, shared, 0) == hipSuccess));
  REQUIRE((hipStreamSynchronize(stream) == hipSuccess));

  gemstone_test::ChildPeer peer("HIP peer opens an interprocess event");
  peer.send(handle);
  (void)peer.receive<char>();
  std::atomic<bool> release{false};
  REQUIRE((hipStreamAddCallback(
               stream,
               [](hipStream_t, hipError_t, void *data) {
                 while (!*static_cast<std::atomic<bool> *>(data))
                   std::this_thread::sleep_for(std::chrono::milliseconds(1));
               },
               &release, 0)
           == hipSuccess));
  REQUIRE((hipEventRecord(shared, stream) == hipSuccess));
  CHECK((hipEventQuery(shared) == hipErrorNotReady));
  peer.send('r');
  (void)peer.receive<char>();
  release = true;
  REQUIRE((hipStreamSynchronize(stream) == hipSuccess));
  peer.send('s');
  (void)peer.receive<char>();
  peer.finish();
  for (auto *const event : {shared, plain, untimed})
    REQUIRE((hipEventDestroy(event) == hipSuccess));
  REQUIRE((hipStreamDestroy(stream) == hipSuccess));
}
#endif
