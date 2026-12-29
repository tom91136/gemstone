#include <chrono>
#include <cstddef>
#include <cstdint>
#include <fstream>
#include <functional>
#include <map>
#include <optional>
#include <sstream>
#include <string>
#include <string_view>
#include <thread>
#include <vector>

#include <catch2/catch_test_macros.hpp>
#include <cuda.h>
#include <cuda_runtime.h>

#include <gemstone/test_support.hpp>

#include "../../rpc/test/rpc_fixture.hpp"
#include <environment_keys.hpp>

extern "C" CUresult cuCtxCreate_v2(CUcontext *context, unsigned flags, CUdevice device);
extern "C" cudaError_t __cudaLaunchKernel(cudaKernel_t kernel, dim3 grid, dim3 block, void **arguments, size_t sharedMemory,
                                          cudaStream_t stream);

namespace {

gemstone_test::RpcFixture fixture;
const std::string Endpoint = fixture.endpoint();
const gemstone_test::Environment RpcEndpoint(gemstone::environment::RpcEndpoint, Endpoint.c_str());
const gemstone_test::Environment RpcClient(gemstone::environment::RpcClientId, "42");

constexpr char ProbeKernel[] = R"PTX(.version 8.4
.target sm_89
.address_size 64

.visible .entry probe(.param .u64 output, .param .u32 seed)
{
  ret;
}
)PTX";

constexpr uintptr_t BadAddress = 0x1234;
const auto BadKind = static_cast<cudaMemcpyKind>(99);
constexpr std::string_view ThreadPrefix = "thread:";

void *bad() { return reinterpret_cast<void *>(BadAddress); }

CUdeviceptr deviceMemory(size_t size) {
  CUdeviceptr pointer = 0;
  REQUIRE(cuMemAlloc_v2(&pointer, size) == CUDA_SUCCESS);
  return pointer;
}

void *hostMemory(size_t size) {
  void *pointer = nullptr;
  REQUIRE(cudaHostAlloc(&pointer, size, 0) == cudaSuccess);
  return pointer;
}

int deviceMemset2D(size_t pitch, size_t width, size_t height) {
  const auto pointer = deviceMemory(256);
  const int status = cudaMemset2D(reinterpret_cast<void *>(pointer), pitch, 0, width, height);
  REQUIRE(cuMemFree_v2(pointer) == CUDA_SUCCESS);
  return status;
}

int badMemset2D(size_t pitch, size_t width, size_t height) { return cudaMemset2D(bad(), pitch, 0, width, height); }

CUfunction probeFunction() {
  static CUfunction function = [] {
    CUmodule module = nullptr;
    REQUIRE(cuModuleLoadData(&module, ProbeKernel) == CUDA_SUCCESS);
    CUfunction result = nullptr;
    REQUIRE(cuModuleGetFunction(&result, module, "probe") == CUDA_SUCCESS);
    return result;
  }();
  return function;
}

struct Session {
  cudaStream_t stream = nullptr;
  cudaEvent_t event = nullptr;
  CUdeviceptr buffer = 0;

  Session() { static_cast<void>(cudaGetLastError()); }
  Session(const Session &) = delete;
  Session &operator=(const Session &) = delete;
  Session(Session &&) = delete;
  Session &operator=(Session &&) = delete;

  ~Session() {
    fixture.releasePausedCompletion();
    if (stream) static_cast<void>(cudaStreamSynchronize(stream));
    if (event) static_cast<void>(cudaEventDestroy(event));
    if (stream) static_cast<void>(cudaStreamDestroy(stream));
    if (buffer) static_cast<void>(cuMemFree_v2(buffer));
  }

  CUdeviceptr allocation() {
    if (!buffer) REQUIRE(cuMemAlloc_v2(&buffer, 16) == CUDA_SUCCESS);
    return buffer;
  }

  void hold() {
    if (stream) return;
    REQUIRE(cudaStreamCreateWithFlags(&stream, 0) == cudaSuccess);
    REQUIRE(cudaEventCreateWithFlags(&event, cudaEventDisableTiming) == cudaSuccess);
    fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0, .geometryOnly = true});
    fixture.pauseNextCompletion();
    CUdeviceptr output = allocation();
    uint32_t seed = 0;
    void *arguments[]{&output, &seed};
    REQUIRE(cuLaunchKernel(probeFunction(), 1, 1, 1, 1, 1, 1, 0, stream, arguments, nullptr) == CUDA_SUCCESS);
    REQUIRE(gemstone_test::waitUntil([] { return fixture.completionEntered.load(); }, std::chrono::seconds(10)));
    REQUIRE(cudaEventRecord(event, stream) == cudaSuccess);
  }
};

using Call = std::function<int(Session &)>;

const std::map<std::string, Call, std::less<>> Calls{
    {"setdevice_bad", [](Session &) { return cudaSetDevice(7); }},
    {"setflags_bad", [](Session &) { return cudaSetDeviceFlags(3); }},
    {"initdevice_bad", [](Session &) { return cudaInitDevice(7, 0, 0); }},
    {"initdevice_badflags", [](Session &) { return cudaInitDevice(0, 3, 1); }},
    {"setvalid_bad",
     [](Session &) {
       int devices[]{7};
       return cudaSetValidDevices(devices, 1);
     }},
    {"setvalid_null", [](Session &) { return cudaSetValidDevices(nullptr, 1); }},
    {"getflags_null", [](Session &) { return cudaGetDeviceFlags(nullptr); }},
    {"getdevice_null", [](Session &) { return cudaGetDevice(nullptr); }},
    {"setflags_created",
     [](Session &) {
       CUcontext context = nullptr;
       REQUIRE(cuCtxCreate_v2(&context, 0, 0) == CUDA_SUCCESS);
       const int status = cudaSetDeviceFlags(4);
       static_cast<void>(cuCtxDestroy_v2(context));
       return status;
     }},
    {"malloc_huge",
     [](Session &) {
       void *pointer = nullptr;
       return cudaMalloc(&pointer, size_t{1} << 62);
     }},
    {"malloc_null", [](Session &) { return cudaMalloc(nullptr, 16); }},
    {"malloc_host_null", [](Session &) { return cudaMallocHost(nullptr, 16); }},
    {"free_bad", [](Session &) { return cudaFree(bad()); }},
    {"free_host_bad", [](Session &) { return cudaFreeHost(bad()); }},
    {"memcpy_bad_kind", [](Session &) { return cudaMemcpy(nullptr, nullptr, 16, BadKind); }},
    {"memcpy2d_bad_kind", [](Session &) { return cudaMemcpy2D(nullptr, 0, nullptr, 0, 16, 1, BadKind); }},
    {"memcpy3d_bad_kind",
     [](Session &) {
       cudaMemcpy3DParms parameters{};
       parameters.extent = make_cudaExtent(16, 1, 1);
       parameters.kind = BadKind;
       return cudaMemcpy3D(&parameters);
     }},
    {"memcpy_async_bad_kind", [](Session &) { return cudaMemcpyAsync(nullptr, nullptr, 16, BadKind, nullptr); }},
    {"memcpy2d_async_bad_kind", [](Session &) { return cudaMemcpy2DAsync(nullptr, 0, nullptr, 0, 16, 1, BadKind, nullptr); }},
    {"stream_create_null", [](Session &) { return cudaStreamCreateWithFlags(nullptr, 0); }},
    {"stream_create_badflags",
     [](Session &) {
       cudaStream_t stream = nullptr;
       return cudaStreamCreateWithFlags(&stream, 0xFF);
     }},
    {"stream_destroy_null", [](Session &) { return cudaStreamDestroy(nullptr); }},
    {"stream_sync_null", [](Session &) { return cudaStreamSynchronize(nullptr); }},
    {"stream_query_null", [](Session &) { return cudaStreamQuery(nullptr); }},
    {"stream_wait_null", [](Session &) { return cudaStreamWaitEvent(nullptr, nullptr, 0); }},
    {"event_create_badflags",
     [](Session &) {
       cudaEvent_t event = nullptr;
       return cudaEventCreateWithFlags(&event, 0xFF);
     }},
    {"event_create_null", [](Session &) { return cudaEventCreate(nullptr); }},
    {"event_destroy_null", [](Session &) { return cudaEventDestroy(nullptr); }},
    {"event_record_null", [](Session &) { return cudaEventRecord(nullptr, nullptr); }},
    {"event_query_null", [](Session &) { return cudaEventQuery(nullptr); }},
    {"event_sync_null", [](Session &) { return cudaEventSynchronize(nullptr); }},
    {"event_elapsed_null", [](Session &) { return cudaEventElapsedTime(nullptr, nullptr, nullptr); }},
    {"array_malloc_null", [](Session &) { return cudaMallocArray(nullptr, nullptr, 0, 0, 0); }},
    {"texture_create_null", [](Session &) { return cudaCreateTextureObject(nullptr, nullptr, nullptr, nullptr); }},
    {"pointer_attr_bad", [](Session &) { return cudaPointerGetAttributes(nullptr, bad()); }},
    {"host_device_ptr_bad", [](Session &) { return cudaHostGetDevicePointer(nullptr, bad(), 0); }},
    {"symbol_addr_null", [](Session &) { return cudaGetSymbolAddress(static_cast<void **>(nullptr), static_cast<const void *>(nullptr)); }},
    {"graph_create_badflags",
     [](Session &) {
       cudaGraph_t graph = nullptr;
       return cudaGraphCreate(&graph, 7);
     }},
    {"graph_destroy_null", [](Session &) { return cudaGraphDestroy(nullptr); }},
    {"graph_launch_null", [](Session &) { return cudaGraphLaunch(nullptr, nullptr); }},
    {"launch_null_func", [](Session &) { return cudaLaunchKernel(nullptr, dim3(1), dim3(1), nullptr, 0, nullptr); }},
    {"device_count_null", [](Session &) { return cudaGetDeviceCount(nullptr); }},
    {"device_attr_null", [](Session &) { return cudaDeviceGetAttribute(nullptr, cudaDevAttrMaxThreadsPerBlock, 0); }},
    {"device_attr_bad_enum",
     [](Session &) {
       int value = 0;
       return cudaDeviceGetAttribute(&value, static_cast<cudaDeviceAttr>(9999), 0);
     }},
    {"device_props_null", [](Session &) { return cudaGetDeviceProperties(nullptr, 0); }},
    {"driver_version_null", [](Session &) { return cudaDriverGetVersion(nullptr); }},
    {"set_limit_bad", [](Session &) { return cudaDeviceSetLimit(static_cast<cudaLimit>(9999), 0); }},
    {"get_device_count",
     [](Session &) {
       int count = 0;
       return cudaGetDeviceCount(&count);
     }},
    {"malloc",
     [](Session &) {
       void *pointer = nullptr;
       const int status = cudaMalloc(&pointer, 16);
       if (pointer) static_cast<void>(cudaFree(pointer));
       return status;
     }},
    {"stream_create",
     [](Session &) {
       cudaStream_t stream = nullptr;
       const int status = cudaStreamCreateWithFlags(&stream, 0);
       if (stream) static_cast<void>(cudaStreamDestroy(stream));
       return status;
     }},
    {"launch_success",
     [](Session &session) {
       fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0, .geometryOnly = true});
       CUdeviceptr output = session.allocation();
       uint32_t seed = 0;
       void *arguments[]{&output, &seed};
       return __cudaLaunchKernel(reinterpret_cast<cudaKernel_t>(probeFunction()), dim3(1), dim3(1), arguments, 0, nullptr);
     }},
    {"get_last_error", [](Session &) { return cudaGetLastError(); }},
    {"peek", [](Session &) { return cudaPeekAtLastError(); }},
    {"stream_query",
     [](Session &session) {
       session.hold();
       return cudaStreamQuery(session.stream);
     }},
    {"stream_query_done",
     [](Session &session) {
       fixture.releasePausedCompletion();
       static_cast<void>(cudaStreamSynchronize(session.stream));
       return cudaStreamQuery(session.stream);
     }},
    {"event_query",
     [](Session &session) {
       session.hold();
       return cudaEventQuery(session.event);
     }},
    {"event_query_done",
     [](Session &session) {
       fixture.releasePausedCompletion();
       static_cast<void>(cudaEventSynchronize(session.event));
       return cudaEventQuery(session.event);
     }},
    {"cu_stream_query",
     [](Session &session) {
       session.hold();
       return cuStreamQuery(session.stream);
     }},
    {"cu_event_query",
     [](Session &session) {
       session.hold();
       return cuEventQuery(session.event);
     }},
    {"cu_malloc", [](Session &) { return cuMemAlloc_v2(nullptr, 16); }},
    {"cu_free", [](Session &) { return cuMemFree_v2(static_cast<CUdeviceptr>(BadAddress)); }},
    {"cu_event_query_null", [](Session &) { return cuEventQuery(nullptr); }},
    {"memset_freed",
     [](Session &) {
       const auto pointer = deviceMemory(16);
       REQUIRE(cuMemFree_v2(pointer) == CUDA_SUCCESS);
       return cudaMemset(reinterpret_cast<void *>(pointer), 0, 16);
     }},
    {"memset_host",
     [](Session &) {
       void *const host = hostMemory(16);
       const int status = cudaMemset(host, 0, 16);
       REQUIRE(cudaFreeHost(host) == cudaSuccess);
       return status;
     }},
    {"memset_freed_host",
     [](Session &) {
       void *const host = hostMemory(16);
       REQUIRE(cudaFreeHost(host) == cudaSuccess);
       return cudaMemset(host, 0, 16);
     }},
    {"cu_memset_freed",
     [](Session &) {
       const auto pointer = deviceMemory(16);
       REQUIRE(cuMemFree_v2(pointer) == CUDA_SUCCESS);
       return cuMemsetD8_v2(pointer, 0, 16);
     }},
    {"cu_memset_host",
     [](Session &) {
       void *const host = hostMemory(16);
       const int status = cuMemsetD8_v2(reinterpret_cast<CUdeviceptr>(host), 0, 16);
       REQUIRE(cudaFreeHost(host) == cudaSuccess);
       return status;
     }},
    {"memset2d_freed",
     [](Session &) {
       const auto pointer = deviceMemory(256);
       REQUIRE(cuMemFree_v2(pointer) == CUDA_SUCCESS);
       return cudaMemset2D(reinterpret_cast<void *>(pointer), 0, 0, 16, 1);
     }},
    {"memset2d_host",
     [](Session &) {
       void *const host = hostMemory(256);
       const int status = cudaMemset2D(host, 0, 0, 16, 1);
       REQUIRE(cudaFreeHost(host) == cudaSuccess);
       return status;
     }},
    {"memset2d_freed_host",
     [](Session &) {
       void *const host = hostMemory(256);
       REQUIRE(cudaFreeHost(host) == cudaSuccess);
       return cudaMemset2D(host, 0, 0, 16, 1);
     }},
    {"memset2d_pitch0_w16_h1", [](Session &) { return deviceMemset2D(0, 16, 1); }},
    {"memset2d_pitch0_w32_h1", [](Session &) { return deviceMemset2D(0, 32, 1); }},
    {"memset2d_pitch0_w256_h1", [](Session &) { return deviceMemset2D(0, 256, 1); }},
    {"memset2d_pitch0_w16_h2", [](Session &) { return deviceMemset2D(0, 16, 2); }},
    {"memset2d_pitch0_w32_h2", [](Session &) { return deviceMemset2D(0, 32, 2); }},
    {"memset2d_pitch4_w8_h1", [](Session &) { return deviceMemset2D(4, 8, 1); }},
    {"memset2d_pitch4_w8_h2", [](Session &) { return deviceMemset2D(4, 8, 2); }},
    {"memset2d_pitch5_w6_h4", [](Session &) { return deviceMemset2D(5, 6, 4); }},
    {"memset2d_pitch16_w16_h2", [](Session &) { return deviceMemset2D(16, 16, 2); }},
    {"memset2d_pitch32_w16_h2", [](Session &) { return deviceMemset2D(32, 16, 2); }},
    {"memset2d_pitch0_bad_h1", [](Session &) { return badMemset2D(0, 16, 1); }},
    {"memset2d_pitch0_bad_h2", [](Session &) { return badMemset2D(0, 16, 2); }},
    {"memset2d_pitch4_bad_h1", [](Session &) { return badMemset2D(4, 8, 1); }},
    {"memset2d_pitch4_bad_h2", [](Session &) { return badMemset2D(4, 8, 2); }},
    {"memset2d_async_pitch0",
     [](Session &session) { return cudaMemset2DAsync(reinterpret_cast<void *>(session.allocation()), 0, 0, 16, 1, nullptr); }},
    {"device_sync", [](Session &) { return cudaDeviceSynchronize(); }},
    {"memset_async", [](Session &) { return cudaMemsetAsync(bad(), 0, 16, nullptr); }},
    {"memset_bad", [](Session &) { return cudaMemset(bad(), 0, 16); }},
    {"memset2d_bad", [](Session &) { return cudaMemset2D(bad(), 0, 0, 16, 1); }},
    {"cu_memset", [](Session &) { return cuMemsetD8_v2(static_cast<CUdeviceptr>(BadAddress), 0, 16); }},
};

int run(Session &session, std::string_view name) {
  const bool onThread = name.starts_with(ThreadPrefix);
  if (onThread) name.remove_prefix(ThreadPrefix.size());
  const auto entry = Calls.find(name);
  REQUIRE(entry != Calls.end());
  if (!onThread) return entry->second(session);
  int status = -1;
  std::thread worker([&] { status = entry->second(session); });
  worker.join();
  return status;
}

} // namespace

TEST_CASE("a failing CUDA runtime call is the last error the card reports", "[cuda][runtime-last-error]") {
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  REQUIRE(cudaFree(nullptr) == cudaSuccess);
  std::ifstream input(gemstone_test::dataPath(RUNTIME_LAST_ERROR_GOLDEN));
  REQUIRE(input);
  std::optional<Session> session;
  std::string current;
  std::string line;
  while (std::getline(input, line)) {
    if (line.empty() || line[0] == '#') continue;
    std::istringstream fields(line);
    std::vector<std::string> expected;
    for (std::string field; std::getline(fields, field, '\t');)
      expected.push_back(field);
    REQUIRE(expected.size() == 4);
    if (!session || expected[0] != current) {
      session.emplace();
      current = expected[0];
    }
    const int status = run(*session, expected[1]);
    const int peek = cudaPeekAtLastError();
    const std::vector<std::string> actual{expected[0], expected[1], std::to_string(status), std::to_string(peek)};
    CHECK(actual == expected);
  }
}

TEST_CASE("a failing async 2D memset reports at synchronisation", "[cuda][runtime-last-error]") {
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  REQUIRE(cudaFree(nullptr) == cudaSuccess);
  static_cast<void>(cudaGetLastError());
  CHECK(cudaMemset2DAsync(bad(), 0, 0, 16, 1, nullptr) == cudaSuccess);
  CHECK(cudaPeekAtLastError() == cudaSuccess);
  CHECK(cudaDeviceSynchronize() == cudaErrorIllegalAddress);
  CHECK(cudaPeekAtLastError() == cudaErrorIllegalAddress);
}
