#include <atomic>
#include <chrono>
#include <cstdint>
#include <future>
#include <string>
#include <thread>

#include <catch2/catch_test_macros.hpp>
#include <cuda.h>

#include <gemstone/test_support.hpp>

#include "../../rpc/test/rpc_fixture.hpp"
#include <environment_keys.hpp>

extern "C" CUresult cuCtxCreate_v2(CUcontext *context, unsigned flags, CUdevice device);

namespace {

gemstone_test::RpcFixture fixture;
const std::string Endpoint = fixture.endpoint();
const gemstone_test::Environment RpcEndpoint(gemstone::environment::RpcEndpoint, Endpoint.c_str());
const gemstone_test::Environment RpcClient(gemstone::environment::RpcClientId, "42");

CUcontext createContext() {
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  CUcontext context = nullptr;
  REQUIRE(cuCtxCreate_v2(&context, 0, 0) == CUDA_SUCCESS);
  return context;
}

constexpr char ProbeKernel[] = R"PTX(.version 8.4
.target sm_89
.address_size 64

.visible .entry probe(.param .u64 output, .param .u32 seed)
{
  ret;
}
)PTX";

CUfunction loadKernel(const char *image, const char *name) {
  CUmodule module = nullptr;
  REQUIRE(cuModuleLoadData(&module, image) == CUDA_SUCCESS);
  CUfunction function = nullptr;
  REQUIRE(cuModuleGetFunction(&function, module, name) == CUDA_SUCCESS);
  return function;
}

void launchHeld(CUfunction function, CUstream stream, CUdeviceptr output) {
  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0, .geometryOnly = true});
  fixture.pauseNextCompletion();
  uint32_t seed = 0;
  void *arguments[]{&output, &seed};
  REQUIRE(cuLaunchKernel(function, 1, 1, 1, 1, 1, 1, 0, stream, arguments, nullptr) == CUDA_SUCCESS);
  REQUIRE(gemstone_test::waitUntil([&] { return fixture.completionEntered.load(); }, std::chrono::seconds(10)));
}

void checkHeldWorkEvent(CUcontext context) {
  CUevent event = nullptr;
  REQUIRE(cuEventCreate(&event, 0) == CUDA_SUCCESS);
  REQUIRE(cuCtxRecordEvent(context, event) == CUDA_SUCCESS);
  const auto early = cuEventQuery(event);
  fixture.releasePausedCompletion();
  const auto finished = cuEventSynchronize(event);
  CHECK(early == CUDA_ERROR_NOT_READY);
  CHECK(finished == CUDA_SUCCESS);
  REQUIRE(cuEventDestroy_v2(event) == CUDA_SUCCESS);
}

struct Gate {
  std::promise<void> entered;
  std::shared_future<void> release;
};

void holdGate(void *data) {
  auto *const gate = static_cast<Gate *>(data);
  gate->entered.set_value();
  gate->release.wait();
}

void setFlag(void *data) { static_cast<std::atomic<bool> *>(data)->store(true); }

} // namespace

TEST_CASE("a context event covers a destroyed stream's pending launch", "[cuda][synchronise]") {
  auto *const context = createContext();
  auto *const function = loadKernel(ProbeKernel, "probe");
  CUdeviceptr output = 0;
  REQUIRE(cuMemAlloc_v2(&output, 16) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  launchHeld(function, stream, output);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  checkHeldWorkEvent(context);
  REQUIRE(cuMemFree_v2(output) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("a context event covers a pending graph launch", "[cuda][synchronise]") {
  auto *const context = createContext();
  auto *const function = loadKernel(ProbeKernel, "probe");
  CUdeviceptr output = 0;
  REQUIRE(cuMemAlloc_v2(&output, 16) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  uint32_t seed = 0;
  void *arguments[]{&output, &seed};
  CUDA_KERNEL_NODE_PARAMS params{};
  params.func = function;
  params.gridDimX = params.gridDimY = params.gridDimZ = 1;
  params.blockDimX = params.blockDimY = params.blockDimZ = 1;
  params.kernelParams = arguments;
  CUgraphNode node = nullptr;
  REQUIRE(cuGraphAddKernelNode(&node, graph, nullptr, 0, &params) == CUDA_SUCCESS);
  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, 0) == CUDA_SUCCESS);

  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0, .geometryOnly = true});
  fixture.pauseNextCompletion();
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(gemstone_test::waitUntil([&] { return fixture.completionEntered.load(); }, std::chrono::seconds(10)));
  checkHeldWorkEvent(context);

  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(output) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("a context event covers a pending host function", "[cuda][synchronise]") {
  auto *const context = createContext();
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  std::promise<void> release;
  Gate gate;
  gate.release = release.get_future().share();
  REQUIRE(cuLaunchHostFunc(stream, holdGate, &gate) == CUDA_SUCCESS);
  REQUIRE(gate.entered.get_future().wait_for(std::chrono::seconds(10)) == std::future_status::ready);
  CUevent event = nullptr;
  REQUIRE(cuEventCreate(&event, 0) == CUDA_SUCCESS);
  REQUIRE(cuCtxRecordEvent(context, event) == CUDA_SUCCESS);
  const auto early = cuEventQuery(event);
  release.set_value();
  const auto finished = cuEventSynchronize(event);
  CHECK(early == CUDA_ERROR_NOT_READY);
  CHECK(finished == CUDA_SUCCESS);
  REQUIRE(cuEventDestroy_v2(event) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("a context event covers a stream created on another thread", "[cuda][synchronise]") {
  auto *const context = createContext();
  auto *const function = loadKernel(ProbeKernel, "probe");
  CUdeviceptr output = 0;
  REQUIRE(cuMemAlloc_v2(&output, 16) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  bool ready = false;
  std::thread other([&] {
    ready = cuCtxSetCurrent(context) == CUDA_SUCCESS && cuStreamCreate(&stream, 0) == CUDA_SUCCESS;
    if (ready) launchHeld(function, stream, output);
  });
  other.join();
  REQUIRE(ready);
  checkHeldWorkEvent(context);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(output) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("a context event covers work on the legacy default stream", "[cuda][synchronise]") {
  auto *const context = createContext();
  auto *const function = loadKernel(ProbeKernel, "probe");
  CUdeviceptr output = 0;
  REQUIRE(cuMemAlloc_v2(&output, 16) == CUDA_SUCCESS);
  launchHeld(function, CU_STREAM_LEGACY, output);
  checkHeldWorkEvent(context);
  REQUIRE(cuMemFree_v2(output) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("a context event covers work on the calling thread's per-thread stream", "[cuda][synchronise]") {
  auto *const context = createContext();
  auto *const function = loadKernel(ProbeKernel, "probe");
  CUdeviceptr output = 0;
  REQUIRE(cuMemAlloc_v2(&output, 16) == CUDA_SUCCESS);
  launchHeld(function, CU_STREAM_PER_THREAD, output);
  checkHeldWorkEvent(context);
  REQUIRE(cuMemFree_v2(output) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("a per-thread stream of an ended thread does not order a later thread's work", "[cuda][synchronise]") {
  auto *const context = createContext();
  std::promise<void> release;
  Gate gate;
  gate.release = release.get_future().share();
  bool firstReady = false;
  std::thread first([&] {
    firstReady = cuCtxSetCurrent(context) == CUDA_SUCCESS && cuLaunchHostFunc(CU_STREAM_PER_THREAD, holdGate, &gate) == CUDA_SUCCESS;
  });
  first.join();
  REQUIRE(firstReady);
  REQUIRE(gate.entered.get_future().wait_for(std::chrono::seconds(10)) == std::future_status::ready);

  std::atomic<bool> ran{false};
  bool secondReady = false;
  std::thread second([&] {
    secondReady = cuCtxSetCurrent(context) == CUDA_SUCCESS && cuLaunchHostFunc(CU_STREAM_PER_THREAD, setFlag, &ran) == CUDA_SUCCESS;
  });
  second.join();
  REQUIRE(secondReady);
  const bool ordered = gemstone_test::waitUntil([&] { return ran.load(); }, std::chrono::seconds(10));
  release.set_value();
  CHECK(ordered);
  REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("a context event covers a per-thread stream used on another thread", "[cuda][synchronise]") {
  auto *const context = createContext();
  auto *const function = loadKernel(ProbeKernel, "probe");
  CUdeviceptr output = 0;
  REQUIRE(cuMemAlloc_v2(&output, 16) == CUDA_SUCCESS);
  bool ready = false;
  std::thread other([&] {
    ready = cuCtxSetCurrent(context) == CUDA_SUCCESS;
    if (ready) launchHeld(function, CU_STREAM_PER_THREAD, output);
  });
  other.join();
  REQUIRE(ready);
  checkHeldWorkEvent(context);
  REQUIRE(cuMemFree_v2(output) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}
