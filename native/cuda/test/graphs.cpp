#include <algorithm>
#include <atomic>
#include <chrono>
#include <cstddef>
#include <cstdint>
#include <cstdio>
#include <fstream>
#include <functional>
#include <iterator>
#include <string>
#include <thread>
#include <vector>

#include <catch2/catch_test_macros.hpp>
#include <cuda.h>

#include <gemstone/test_support.hpp>

#include "../../rpc/test/rpc_fixture.hpp"
#include <environment_keys.hpp>

extern "C" CUresult cuCtxCreate_v2(CUcontext *context, unsigned flags, CUdevice device);
#undef cuGraphExecUpdate
extern "C" CUresult cuGraphExecUpdate(CUgraphExec, CUgraph, CUgraphNode *, CUgraphExecUpdateResult *);
#undef cuGraphInstantiate
extern "C" CUresult cuGraphInstantiate(CUgraphExec *, CUgraph, CUgraphNode *, char *, size_t);
extern "C" CUresult cuGraphInstantiate_v2(CUgraphExec *, CUgraph, CUgraphNode *, char *, size_t);

namespace {

// The facade connects to the execution service once per process, so every case shares this fixture.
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

CUdeviceptr allocate(size_t size) {
  CUdeviceptr device = 0;
  REQUIRE(cuMemAlloc_v2(&device, size) == CUDA_SUCCESS);
  return device;
}

std::vector<uint8_t> readDevice(CUdeviceptr device, size_t size) {
  std::vector<uint8_t> bytes(size);
  REQUIRE(cuMemcpyDtoH_v2(bytes.data(), device, size) == CUDA_SUCCESS);
  return bytes;
}

uint32_t readUInt(CUdeviceptr device) {
  uint32_t value = 0;
  REQUIRE(cuMemcpyDtoH_v2(&value, device, sizeof(value)) == CUDA_SUCCESS);
  return value;
}

CUDA_MEMSET_NODE_PARAMS fill(CUdeviceptr device, unsigned value, size_t size) {
  return CUDA_MEMSET_NODE_PARAMS{.dst = device, .pitch = 0, .value = value, .elementSize = 1, .width = size, .height = 1};
}

CUDA_MEMCPY3D copyDevice(CUdeviceptr source, CUdeviceptr target, size_t size) {
  CUDA_MEMCPY3D copy{};
  copy.srcMemoryType = CU_MEMORYTYPE_DEVICE;
  copy.srcDevice = source;
  copy.dstMemoryType = CU_MEMORYTYPE_DEVICE;
  copy.dstDevice = target;
  copy.srcPitch = 0;
  copy.dstPitch = 0;
  copy.WidthInBytes = size;
  copy.Height = 1;
  copy.Depth = 1;
  return copy;
}

void countCall(void *userData) { ++*static_cast<std::atomic<int> *>(userData); }

constexpr char EmptyKernel[] = R"PTX(.version 8.4
.target sm_89
.address_size 64

.visible .entry noop()
{
  ret;
}
)PTX";

constexpr char ParameterKernel[] = R"PTX(.version 8.4
.target sm_89
.address_size 64

.visible .entry with_param(.param .u32 value)
{
  ret;
}
)PTX";

constexpr char SetConditionalKernel[] = R"PTX(.version 8.4
.target sm_89
.address_size 64

.extern .func cudaGraphSetConditional
(
  .param .b64 cudaGraphSetConditional_param_0,
  .param .b32 cudaGraphSetConditional_param_1
);

.visible .entry set_conditional(.param .u64 handle, .param .u64 value)
{
  .reg .b32 %r<2>;
  .reg .b64 %rd<3>;
  ld.param.u64 %rd1, [handle];
  ld.param.u64 %rd2, [value];
  ld.global.u32 %r1, [%rd2];
  {
    .param .b64 param0;
    st.param.b64 [param0+0], %rd1;
    .param .b32 param1;
    st.param.b32 [param1+0], %r1;
    call.uni cudaGraphSetConditional, (param0, param1);
  }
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

CUgraphNodeType nodeType(CUgraphNode node) {
  CUgraphNodeType type{};
  CHECK(cuGraphNodeGetType(node, &type) == CUDA_SUCCESS);
  return type;
}

struct CaptureProbeRow {
  int status{};
  int nodeType{};
  size_t bytesize{};
};

CaptureProbeRow captureProbeRow(const char *call, const char *stream) {
  std::ifstream input(gemstone_test::dataPath(GRAPH_CAPTURE_GOLDEN));
  REQUIRE(input.good());
  std::string line;
  while (std::getline(input, line)) {
    if (line.empty() || line[0] == '#') continue;
    std::vector<std::string> fields;
    size_t begin = 0;
    for (size_t at = 0; at <= line.size(); ++at) {
      if (at == line.size() || line[at] == '\t') {
        fields.push_back(line.substr(begin, at - begin));
        begin = at + 1;
      }
    }
    if (fields.size() < 3 || fields[0] != call || fields[1] != stream) continue;
    CaptureProbeRow row;
    row.status = std::stoi(fields[2]);
    if (fields.size() > 3 && !fields[3].empty()) row.nodeType = std::stoi(fields[3]);
    if (fields.size() > 4 && !fields[4].empty()) row.bytesize = static_cast<size_t>(std::stoull(fields[4]));
    return row;
  }
  FAIL("no recorded probe row for " << call << " on " << stream);
  return {};
}

} // namespace

TEST_CASE("stream capture records async memset and copy without running them", "[cuda][graph][capture]") {
  auto *const context = createContext();
  constexpr size_t size = 64;
  const auto source = allocate(size);
  const auto target = allocate(size);
  REQUIRE(cuMemsetD8_v2(source, 0, size) == CUDA_SUCCESS);
  REQUIRE(cuMemsetD8_v2(target, 0, size) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);

  REQUIRE(cuStreamBeginCapture_v2(stream, CU_STREAM_CAPTURE_MODE_GLOBAL) == CUDA_SUCCESS);
  CUstreamCaptureStatus status = CU_STREAM_CAPTURE_STATUS_NONE;
  REQUIRE(cuStreamIsCapturing(stream, &status) == CUDA_SUCCESS);
  CHECK(status == CU_STREAM_CAPTURE_STATUS_ACTIVE);
  REQUIRE(cuMemsetD8Async(source, 0x11, size, stream) == CUDA_SUCCESS);
  REQUIRE(cuMemcpyAsync(target, source, size, stream) == CUDA_SUCCESS);

  CUgraph graph = nullptr;
  REQUIRE(cuStreamEndCapture(stream, &graph) == CUDA_SUCCESS);
  REQUIRE(graph != nullptr);
  REQUIRE(cuStreamIsCapturing(stream, &status) == CUDA_SUCCESS);
  CHECK(status == CU_STREAM_CAPTURE_STATUS_NONE);
  CHECK(readDevice(source, size) == std::vector<uint8_t>(size, 0));
  CHECK(readDevice(target, size) == std::vector<uint8_t>(size, 0));

  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(readDevice(target, size) == std::vector<uint8_t>(size, 0x11));

  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(source) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(target) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("stream capture forks and joins through events", "[cuda][graph][capture]") {
  auto *const context = createContext();
  constexpr size_t size = 32;
  const auto firstBuffer = allocate(size);
  const auto secondBuffer = allocate(size);
  const auto thirdBuffer = allocate(size);
  REQUIRE(cuMemsetD8_v2(thirdBuffer, 0, size) == CUDA_SUCCESS);
  CUstream first = nullptr;
  CUstream second = nullptr;
  REQUIRE(cuStreamCreate(&first, 0) == CUDA_SUCCESS);
  REQUIRE(cuStreamCreate(&second, 0) == CUDA_SUCCESS);
  CUevent fork = nullptr;
  CUevent join = nullptr;
  REQUIRE(cuEventCreate(&fork, 0) == CUDA_SUCCESS);
  REQUIRE(cuEventCreate(&join, 0) == CUDA_SUCCESS);

  REQUIRE(cuStreamBeginCapture_v2(first, CU_STREAM_CAPTURE_MODE_GLOBAL) == CUDA_SUCCESS);
  REQUIRE(cuMemsetD8Async(firstBuffer, 0x10, size, first) == CUDA_SUCCESS);
  REQUIRE(cuEventRecord(fork, first) == CUDA_SUCCESS);
  REQUIRE(cuStreamWaitEvent(second, fork, 0) == CUDA_SUCCESS);
  CUstreamCaptureStatus status = CU_STREAM_CAPTURE_STATUS_NONE;
  REQUIRE(cuStreamIsCapturing(second, &status) == CUDA_SUCCESS);
  CHECK(status == CU_STREAM_CAPTURE_STATUS_ACTIVE);
  REQUIRE(cuMemsetD8Async(secondBuffer, 0x20, size, second) == CUDA_SUCCESS);
  REQUIRE(cuEventRecord(join, second) == CUDA_SUCCESS);
  REQUIRE(cuStreamWaitEvent(first, join, 0) == CUDA_SUCCESS);
  REQUIRE(cuMemcpyAsync(thirdBuffer, firstBuffer, size, first) == CUDA_SUCCESS);

  CUgraph graph = nullptr;
  REQUIRE(cuStreamEndCapture(first, &graph) == CUDA_SUCCESS);
  REQUIRE(cuStreamIsCapturing(second, &status) == CUDA_SUCCESS);
  CHECK(status == CU_STREAM_CAPTURE_STATUS_NONE);

  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(exec, first) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(first) == CUDA_SUCCESS);
  CHECK(readDevice(firstBuffer, size) == std::vector<uint8_t>(size, 0x10));
  CHECK(readDevice(secondBuffer, size) == std::vector<uint8_t>(size, 0x20));
  CHECK(readDevice(thirdBuffer, size) == std::vector<uint8_t>(size, 0x10));

  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuEventDestroy_v2(fork) == CUDA_SUCCESS);
  REQUIRE(cuEventDestroy_v2(join) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(first) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(second) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(firstBuffer) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(secondBuffer) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(thirdBuffer) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("explicit graph runs nodes in dependency order", "[cuda][graph][explicit]") {
  auto *const context = createContext();
  constexpr size_t size = 48;
  const auto source = allocate(size);
  const auto target = allocate(size);
  REQUIRE(cuMemsetD8_v2(source, 0, size) == CUDA_SUCCESS);
  REQUIRE(cuMemsetD8_v2(target, 0, size) == CUDA_SUCCESS);

  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  CUgraphNode nodes[3] = {};
  const auto firstSet = fill(source, 0x22, size);
  REQUIRE(cuGraphAddMemsetNode(&nodes[0], graph, nullptr, 0, &firstSet, nullptr) == CUDA_SUCCESS);
  const auto copy = copyDevice(source, target, size);
  REQUIRE(cuGraphAddMemcpyNode(&nodes[1], graph, &nodes[0], 1, &copy, nullptr) == CUDA_SUCCESS);
  const auto secondSet = fill(source, 0x44, size);
  REQUIRE(cuGraphAddMemsetNode(&nodes[2], graph, &nodes[1], 1, &secondSet, nullptr) == CUDA_SUCCESS);

  CUgraphNode roots[4] = {};
  size_t rootCount = 4;
  REQUIRE(cuGraphGetRootNodes(graph, roots, &rootCount) == CUDA_SUCCESS);
  CHECK(rootCount == 1);
  CHECK(roots[0] == nodes[0]);

  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, 0) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(readDevice(source, size) == std::vector<uint8_t>(size, 0x44));
  CHECK(readDevice(target, size) == std::vector<uint8_t>(size, 0x22));

  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(source) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(target) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("graph dependencies reject cycles, self edges and foreign nodes", "[cuda][graph][dependencies]") {
  auto *const context = createContext();
  CUgraph graph = nullptr;
  CUgraph other = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphCreate(&other, 0) == CUDA_SUCCESS);
  CUgraphNode first = nullptr;
  CUgraphNode second = nullptr;
  CUgraphNode foreign = nullptr;
  REQUIRE(cuGraphAddEmptyNode(&first, graph, nullptr, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphAddEmptyNode(&second, graph, nullptr, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphAddEmptyNode(&foreign, other, nullptr, 0) == CUDA_SUCCESS);

  const CUgraphEdgeData edge{};
  CHECK(cuGraphAddDependencies_v2(graph, &first, &second, &edge, 1) == CUDA_ERROR_NOT_SUPPORTED);
  REQUIRE(cuGraphAddDependencies_v2(graph, &first, &second, nullptr, 1) == CUDA_SUCCESS);
  CHECK(cuGraphAddDependencies_v2(graph, &second, &first, nullptr, 1) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuGraphAddDependencies_v2(graph, &first, &first, nullptr, 1) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuGraphAddDependencies_v2(graph, &foreign, &second, nullptr, 1) == CUDA_ERROR_INVALID_HANDLE);

  CUgraphNode roots[4] = {};
  size_t rootCount = 4;
  REQUIRE(cuGraphGetRootNodes(graph, roots, &rootCount) == CUDA_SUCCESS);
  CHECK(rootCount == 1);
  CHECK(roots[0] == first);

  REQUIRE(cuGraphDestroy(other) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("host node runs its callback on each launch", "[cuda][graph][host]") {
  auto *const context = createContext();
  std::atomic<int> calls = 0;
  CUDA_HOST_NODE_PARAMS params{};
  params.fn = countCall;
  params.userData = &calls;

  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  CUgraphNode node = nullptr;
  REQUIRE(cuGraphAddHostNode(&node, graph, nullptr, 0, &params) == CUDA_SUCCESS);
  const CUDA_HOST_NODE_PARAMS empty{};
  CHECK(cuGraphAddHostNode(&node, graph, nullptr, 0, &empty) == CUDA_ERROR_INVALID_VALUE);

  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, 0) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(calls.load() == 2);

  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("graph instantiates with auto free on launch and relaunches", "[cuda][graph][instantiate]") {
  auto *const context = createContext();
  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  CUgraphNode node = nullptr;
  REQUIRE(cuGraphAddEmptyNode(&node, graph, nullptr, 0) == CUDA_SUCCESS);

  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, CUDA_GRAPH_INSTANTIATE_FLAG_AUTO_FREE_ON_LAUNCH) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);

  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("graph node type reports the kind of each explicit node", "[cuda][graph][node-type]") {
  auto *const context = createContext();
  constexpr size_t size = 16;
  const auto buffer = allocate(size);
  const auto other = allocate(size);
  fixture.kernelMetadata(0, 0, {});
  auto *const function = loadKernel(EmptyKernel, "noop");
  std::atomic<int> calls = 0;

  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  CUDA_HOST_NODE_PARAMS hostParams{};
  hostParams.fn = countCall;
  hostParams.userData = &calls;
  CUgraphNode host = nullptr;
  REQUIRE(cuGraphAddHostNode(&host, graph, nullptr, 0, &hostParams) == CUDA_SUCCESS);
  CUgraphNode empty = nullptr;
  REQUIRE(cuGraphAddEmptyNode(&empty, graph, nullptr, 0) == CUDA_SUCCESS);
  CUDA_KERNEL_NODE_PARAMS kernelParams{};
  kernelParams.func = function;
  kernelParams.gridDimX = 1;
  kernelParams.gridDimY = 1;
  kernelParams.gridDimZ = 1;
  kernelParams.blockDimX = 1;
  kernelParams.blockDimY = 1;
  kernelParams.blockDimZ = 1;
  CUgraphNode kernel = nullptr;
  REQUIRE(cuGraphAddKernelNode(&kernel, graph, nullptr, 0, &kernelParams) == CUDA_SUCCESS);
  const auto set = fill(buffer, 0x7, size);
  CUgraphNode setNode = nullptr;
  REQUIRE(cuGraphAddMemsetNode(&setNode, graph, nullptr, 0, &set, nullptr) == CUDA_SUCCESS);
  const auto copy = copyDevice(buffer, other, size);
  CUgraphNode copyNode = nullptr;
  REQUIRE(cuGraphAddMemcpyNode(&copyNode, graph, nullptr, 0, &copy, nullptr) == CUDA_SUCCESS);

  CHECK(nodeType(host) == CU_GRAPH_NODE_TYPE_HOST);
  CHECK(nodeType(empty) == CU_GRAPH_NODE_TYPE_EMPTY);
  CHECK(nodeType(kernel) == CU_GRAPH_NODE_TYPE_KERNEL);
  CHECK(nodeType(setNode) == CU_GRAPH_NODE_TYPE_MEMSET);
  CHECK(nodeType(copyNode) == CU_GRAPH_NODE_TYPE_MEMCPY);
  CUgraphNodeType type = CU_GRAPH_NODE_TYPE_EMPTY;
  CHECK(cuGraphNodeGetType(nullptr, &type) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuGraphNodeGetType(empty, nullptr) == CUDA_ERROR_INVALID_VALUE);

  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(buffer) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(other) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("captured nodes keep their memset and memcpy kinds", "[cuda][graph][capture][node-type]") {
  auto *const context = createContext();
  constexpr size_t size = 32;
  const auto source = allocate(size);
  const auto target = allocate(size);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);

  REQUIRE(cuStreamBeginCapture_v2(stream, CU_STREAM_CAPTURE_MODE_GLOBAL) == CUDA_SUCCESS);
  REQUIRE(cuMemsetD8Async(source, 0x11, size, stream) == CUDA_SUCCESS);
  REQUIRE(cuMemcpyAsync(target, source, size, stream) == CUDA_SUCCESS);
  CUgraph graph = nullptr;
  REQUIRE(cuStreamEndCapture(stream, &graph) == CUDA_SUCCESS);

  size_t count = 0;
  REQUIRE(cuGraphGetNodes(graph, nullptr, &count) == CUDA_SUCCESS);
  REQUIRE(count == 2);
  std::vector<CUgraphNode> nodes(count);
  REQUIRE(cuGraphGetNodes(graph, nodes.data(), &count) == CUDA_SUCCESS);
  std::vector<CUgraphNodeType> types;
  types.reserve(nodes.size());
  for (auto *const node : nodes)
    types.push_back(nodeType(node));
  CHECK(std::count(types.begin(), types.end(), CU_GRAPH_NODE_TYPE_MEMSET) == 1);
  CHECK(std::count(types.begin(), types.end(), CU_GRAPH_NODE_TYPE_MEMCPY) == 1);

  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(source) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(target) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("captured async allocation is a memory allocation node", "[cuda][graph][capture][memory]") {
  const auto recorded = captureProbeRow("cuMemAllocAsync", "capture");
  auto *const context = createContext();
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  CUdeviceptr ptr = 0;

  REQUIRE(cuStreamBeginCapture_v2(stream, CU_STREAM_CAPTURE_MODE_GLOBAL) == CUDA_SUCCESS);
  CHECK(cuMemAllocAsync(&ptr, recorded.bytesize, stream) == static_cast<CUresult>(recorded.status));
  CUgraph graph = nullptr;
  REQUIRE(cuStreamEndCapture(stream, &graph) == CUDA_SUCCESS);

  size_t count = 0;
  REQUIRE(cuGraphGetNodes(graph, nullptr, &count) == CUDA_SUCCESS);
  REQUIRE(count == 1);
  CUgraphNode node = nullptr;
  REQUIRE(cuGraphGetNodes(graph, &node, &count) == CUDA_SUCCESS);
  CHECK(static_cast<int>(nodeType(node)) == recorded.nodeType);
  CUDA_MEM_ALLOC_NODE_PARAMS params{};
  REQUIRE(cuGraphMemAllocNodeGetParams(node, &params) == CUDA_SUCCESS);
  CHECK(params.dptr == ptr);
  CHECK(params.bytesize == recorded.bytesize);

  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuMemFreeAsync(ptr, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("captured async allocation keeps its address across auto-freed relaunches", "[cuda][graph][capture][memory]") {
  auto *const context = createContext();
  constexpr size_t size = 8192;
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  CUmemoryPool pool = nullptr;
  REQUIRE(cuDeviceGetDefaultMemPool(&pool, 0) == CUDA_SUCCESS);
  cuuint64_t retain = UINT64_MAX;
  REQUIRE(cuMemPoolSetAttribute(pool, CU_MEMPOOL_ATTR_RELEASE_THRESHOLD, &retain) == CUDA_SUCCESS);
  const auto target = allocate(size);
  CUdeviceptr ptr = 0;

  REQUIRE(cuStreamBeginCapture_v2(stream, CU_STREAM_CAPTURE_MODE_GLOBAL) == CUDA_SUCCESS);
  REQUIRE(cuMemAllocAsync(&ptr, size, stream) == CUDA_SUCCESS);
  REQUIRE(cuMemsetD8Async(ptr, 0x5a, size, stream) == CUDA_SUCCESS);
  REQUIRE(cuMemcpyDtoDAsync_v2(target, ptr, size, stream) == CUDA_SUCCESS);
  CUgraph graph = nullptr;
  REQUIRE(cuStreamEndCapture(stream, &graph) == CUDA_SUCCESS);
  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, CUDA_GRAPH_INSTANTIATE_FLAG_AUTO_FREE_ON_LAUNCH) == CUDA_SUCCESS);

  CUdeviceptr parked = 0;
  REQUIRE(cuMemAllocAsync(&parked, size, stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFreeAsync(parked, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);

  for (int launch = 0; launch < 2; ++launch) {
    REQUIRE(cuMemsetD8Async(target, 0, size, stream) == CUDA_SUCCESS);
    REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
    REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
    CHECK(readDevice(target, size) == std::vector<uint8_t>(size, 0x5a));
  }

  REQUIRE(cuMemFree_v2(ptr) == CUDA_SUCCESS);
  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGraphMemTrim(0) == CUDA_SUCCESS);
  cuuint64_t release = 0;
  REQUIRE(cuMemPoolSetAttribute(pool, CU_MEMPOOL_ATTR_RELEASE_THRESHOLD, &release) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(target) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("auto free keeps a captured allocation readable until the next launch", "[cuda][graph][capture][memory]") {
  auto *const context = createContext();
  constexpr size_t size = 4096;
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  CUdeviceptr ptr = 0;

  REQUIRE(cuStreamBeginCapture_v2(stream, CU_STREAM_CAPTURE_MODE_GLOBAL) == CUDA_SUCCESS);
  REQUIRE(cuMemAllocAsync(&ptr, size, stream) == CUDA_SUCCESS);
  REQUIRE(cuMemsetD8Async(ptr, 0x2a, size, stream) == CUDA_SUCCESS);
  CUgraph graph = nullptr;
  REQUIRE(cuStreamEndCapture(stream, &graph) == CUDA_SUCCESS);
  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, CUDA_GRAPH_INSTANTIATE_FLAG_AUTO_FREE_ON_LAUNCH) == CUDA_SUCCESS);

  for (int launch = 0; launch < 2; ++launch) {
    REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
    REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
    CHECK(readDevice(ptr, size) == std::vector<uint8_t>(size, 0x2a));
  }

  REQUIRE(cuMemFree_v2(ptr) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGraphMemTrim(0) == CUDA_SUCCESS);
  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("graph exec update accepts same topology and rejects a changed one", "[cuda][graph][update]") {
  auto *const context = createContext();
  constexpr size_t size = 16;
  const auto buffer = allocate(size);
  REQUIRE(cuMemsetD8_v2(buffer, 0, size) == CUDA_SUCCESS);

  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  CUgraphNode node = nullptr;
  const auto initial = fill(buffer, 0x31, size);
  REQUIRE(cuGraphAddMemsetNode(&node, graph, nullptr, 0, &initial, nullptr) == CUDA_SUCCESS);
  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, 0) == CUDA_SUCCESS);

  CUgraph updated = nullptr;
  REQUIRE(cuGraphCreate(&updated, 0) == CUDA_SUCCESS);
  const auto replacement = fill(buffer, 0x52, size);
  REQUIRE(cuGraphAddMemsetNode(&node, updated, nullptr, 0, &replacement, nullptr) == CUDA_SUCCESS);
  CUgraphExecUpdateResultInfo info{};
  REQUIRE(cuGraphExecUpdate_v2(exec, updated, &info) == CUDA_SUCCESS);
  CHECK(info.result == CU_GRAPH_EXEC_UPDATE_SUCCESS);

  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(readDevice(buffer, size) == std::vector<uint8_t>(size, 0x52));

  CUgraph reshaped = nullptr;
  REQUIRE(cuGraphCreate(&reshaped, 0) == CUDA_SUCCESS);
  CUgraphNode extra = nullptr;
  REQUIRE(cuGraphAddEmptyNode(&extra, reshaped, nullptr, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphAddMemsetNode(&node, reshaped, nullptr, 0, &replacement, nullptr) == CUDA_SUCCESS);
  CUgraphExecUpdateResultInfo rejected{};
  CHECK(cuGraphExecUpdate_v2(exec, reshaped, &rejected) == CUDA_ERROR_GRAPH_EXEC_UPDATE_FAILURE);
  CHECK(rejected.result == CU_GRAPH_EXEC_UPDATE_ERROR_TOPOLOGY_CHANGED);
  CUgraphNode legacyNode = extra;
  CUgraphExecUpdateResult legacy = CU_GRAPH_EXEC_UPDATE_SUCCESS;
  CHECK(cuGraphExecUpdate(exec, reshaped, &legacyNode, &legacy) == CUDA_ERROR_GRAPH_EXEC_UPDATE_FAILURE);
  CHECK(legacy == CU_GRAPH_EXEC_UPDATE_ERROR_TOPOLOGY_CHANGED);
  CHECK(legacyNode == nullptr);

  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(updated) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(reshaped) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(buffer) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("capture misuse and invalid arguments return driver errors", "[cuda][graph][capture][errors]") {
  auto *const context = createContext();
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  CUgraph graph = nullptr;

  CHECK(cuStreamBeginCapture_v2(stream, static_cast<CUstreamCaptureMode>(99)) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuStreamBeginCapture_v2(CU_STREAM_LEGACY, CU_STREAM_CAPTURE_MODE_GLOBAL) == CUDA_ERROR_STREAM_CAPTURE_UNSUPPORTED);
  CHECK(cuStreamEndCapture(stream, &graph) == CUDA_ERROR_ILLEGAL_STATE);

  REQUIRE(cuStreamBeginCapture_v2(stream, CU_STREAM_CAPTURE_MODE_THREAD_LOCAL) == CUDA_SUCCESS);
  CHECK(cuStreamBeginCapture_v2(stream, CU_STREAM_CAPTURE_MODE_GLOBAL) == CUDA_ERROR_STREAM_CAPTURE_UNSUPPORTED);
  CHECK(cuStreamEndCapture(stream, nullptr) == CUDA_SUCCESS);
  CUstreamCaptureStatus status = CU_STREAM_CAPTURE_STATUS_ACTIVE;
  CHECK(cuStreamIsCapturing(stream, &status) == CUDA_SUCCESS);
  CHECK(status == CU_STREAM_CAPTURE_STATUS_NONE);
  CHECK(cuStreamEndCapture(stream, &graph) == CUDA_ERROR_ILLEGAL_STATE);
  CHECK(graph == nullptr);

  graph = nullptr;
  REQUIRE(cuStreamBeginCapture_v2(stream, CU_STREAM_CAPTURE_MODE_RELAXED) == CUDA_SUCCESS);
  REQUIRE(cuStreamEndCapture(stream, &graph) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);

  CHECK(cuGraphInstantiateWithFlags(nullptr, nullptr, 0) == CUDA_ERROR_INVALID_VALUE);
  CUgraph empty = nullptr;
  REQUIRE(cuGraphCreate(&empty, 0) == CUDA_SUCCESS);
  CUgraphExec exec = nullptr;
  CHECK(cuGraphInstantiateWithFlags(&exec, empty, CUDA_GRAPH_INSTANTIATE_FLAG_UPLOAD) == CUDA_ERROR_NOT_SUPPORTED);
  REQUIRE(cuGraphDestroy(empty) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("ending a joined stream invalidates the origin capture", "[cuda][graph][capture][errors]") {
  auto *const context = createContext();
  constexpr size_t size = 32;
  const auto buffer = allocate(size);
  CUstream origin = nullptr;
  CUstream joined = nullptr;
  REQUIRE(cuStreamCreate(&origin, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  REQUIRE(cuStreamCreate(&joined, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  CUevent fork = nullptr;
  REQUIRE(cuEventCreate(&fork, 0) == CUDA_SUCCESS);

  REQUIRE(cuStreamBeginCapture_v2(origin, CU_STREAM_CAPTURE_MODE_GLOBAL) == CUDA_SUCCESS);
  CUgraph graph = nullptr;
  CHECK(cuStreamEndCapture(joined, &graph) == CUDA_ERROR_ILLEGAL_STATE);
  CUstreamCaptureStatus status = CU_STREAM_CAPTURE_STATUS_NONE;
  REQUIRE(cuStreamIsCapturing(origin, &status) == CUDA_SUCCESS);
  CHECK(status == CU_STREAM_CAPTURE_STATUS_ACTIVE);

  REQUIRE(cuEventRecord(fork, origin) == CUDA_SUCCESS);
  REQUIRE(cuStreamWaitEvent(joined, fork, 0) == CUDA_SUCCESS);
  REQUIRE(cuMemsetD8Async(buffer, 0x10, size, joined) == CUDA_SUCCESS);
  CHECK(cuStreamEndCapture(joined, &graph) == CUDA_ERROR_STREAM_CAPTURE_UNMATCHED);
  CHECK(graph == nullptr);
  REQUIRE(cuStreamIsCapturing(origin, &status) == CUDA_SUCCESS);
  CHECK(status == CU_STREAM_CAPTURE_STATUS_INVALIDATED);
  REQUIRE(cuStreamIsCapturing(joined, &status) == CUDA_SUCCESS);
  CHECK(status == CU_STREAM_CAPTURE_STATUS_INVALIDATED);

  CHECK(cuStreamEndCapture(origin, &graph) == CUDA_ERROR_STREAM_CAPTURE_INVALIDATED);
  CHECK(graph == nullptr);
  REQUIRE(cuStreamIsCapturing(origin, &status) == CUDA_SUCCESS);
  CHECK(status == CU_STREAM_CAPTURE_STATUS_NONE);
  REQUIRE(cuStreamIsCapturing(joined, &status) == CUDA_SUCCESS);
  CHECK(status == CU_STREAM_CAPTURE_STATUS_NONE);

  REQUIRE(cuEventDestroy_v2(fork) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(origin) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(joined) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(buffer) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("joined stream work must be joined back before the origin ends", "[cuda][graph][capture][errors]") {
  auto *const context = createContext();
  constexpr size_t size = 32;
  const auto buffer = allocate(size);
  CUstream origin = nullptr;
  CUstream joined = nullptr;
  REQUIRE(cuStreamCreate(&origin, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  REQUIRE(cuStreamCreate(&joined, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  CUevent fork = nullptr;
  REQUIRE(cuEventCreate(&fork, 0) == CUDA_SUCCESS);

  REQUIRE(cuStreamBeginCapture_v2(origin, CU_STREAM_CAPTURE_MODE_GLOBAL) == CUDA_SUCCESS);
  REQUIRE(cuEventRecord(fork, origin) == CUDA_SUCCESS);
  REQUIRE(cuStreamWaitEvent(joined, fork, 0) == CUDA_SUCCESS);
  SECTION("joined stream with work") {
    REQUIRE(cuMemsetD8Async(buffer, 0x10, size, joined) == CUDA_SUCCESS);
    CUgraph graph = nullptr;
    CHECK(cuStreamEndCapture(origin, &graph) == CUDA_ERROR_STREAM_CAPTURE_UNJOINED);
    CHECK(graph == nullptr);
  }
  SECTION("joined stream without work") {
    CUgraph graph = nullptr;
    REQUIRE(cuStreamEndCapture(origin, &graph) == CUDA_SUCCESS);
    REQUIRE(graph != nullptr);
    REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  }
  CUstreamCaptureStatus status = CU_STREAM_CAPTURE_STATUS_ACTIVE;
  REQUIRE(cuStreamIsCapturing(origin, &status) == CUDA_SUCCESS);
  CHECK(status == CU_STREAM_CAPTURE_STATUS_NONE);
  REQUIRE(cuStreamIsCapturing(joined, &status) == CUDA_SUCCESS);
  CHECK(status == CU_STREAM_CAPTURE_STATUS_NONE);

  REQUIRE(cuEventDestroy_v2(fork) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(origin) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(joined) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(buffer) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("querying an event recorded in a capture invalidates it by record flag", "[cuda][graph][capture][event]") {
  auto *const context = createContext();
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  CUevent event = nullptr;
  REQUIRE(cuEventCreate(&event, 0) == CUDA_SUCCESS);
  REQUIRE(cuStreamBeginCapture_v2(stream, CU_STREAM_CAPTURE_MODE_GLOBAL) == CUDA_SUCCESS);

  SECTION("external record") {
    REQUIRE(cuEventRecordWithFlags(event, stream, CU_EVENT_RECORD_EXTERNAL) == CUDA_SUCCESS);
    CHECK(cuEventQuery(event) == CUDA_ERROR_STREAM_CAPTURE_UNSUPPORTED);
  }
  SECTION("default record") {
    REQUIRE(cuEventRecordWithFlags(event, stream, 0) == CUDA_SUCCESS);
    CHECK(cuEventQuery(event) == CUDA_ERROR_CAPTURED_EVENT);
  }

  CUstreamCaptureStatus status = CU_STREAM_CAPTURE_STATUS_ACTIVE;
  REQUIRE(cuStreamIsCapturing(stream, &status) == CUDA_SUCCESS);
  CHECK(status == CU_STREAM_CAPTURE_STATUS_INVALIDATED);
  CUgraph graph = nullptr;
  CHECK(cuStreamEndCapture(stream, &graph) == CUDA_ERROR_STREAM_CAPTURE_INVALIDATED);
  CHECK(graph == nullptr);

  REQUIRE(cuEventDestroy_v2(event) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("graph events recorded with the external flag time a launched graph", "[cuda][graph][capture][event]") {
  auto *const context = createContext();
  constexpr size_t size = 64;
  const auto buffer = allocate(size);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  CUevent start = nullptr;
  CUevent end = nullptr;
  REQUIRE(cuEventCreate(&start, 0) == CUDA_SUCCESS);
  REQUIRE(cuEventCreate(&end, 0) == CUDA_SUCCESS);

  REQUIRE(cuStreamBeginCapture_v2(stream, CU_STREAM_CAPTURE_MODE_GLOBAL) == CUDA_SUCCESS);
  REQUIRE(cuEventRecordWithFlags(start, stream, CU_EVENT_RECORD_EXTERNAL) == CUDA_SUCCESS);
  REQUIRE(cuMemsetD8Async(buffer, 0x11, size, stream) == CUDA_SUCCESS);
  REQUIRE(cuEventRecordWithFlags(end, stream, CU_EVENT_RECORD_EXTERNAL) == CUDA_SUCCESS);
  CUgraph graph = nullptr;
  REQUIRE(cuStreamEndCapture(stream, &graph) == CUDA_SUCCESS);
  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, 0) == CUDA_SUCCESS);

  float milliseconds = 0;
  SECTION("launched") {
    REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
    REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
    CHECK(cuEventElapsedTime_v2(&milliseconds, start, end) == CUDA_SUCCESS);
    CHECK(milliseconds >= 0);
  }
  SECTION("never launched") { CHECK(cuEventElapsedTime_v2(&milliseconds, start, end) == CUDA_ERROR_INVALID_HANDLE); }

  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuEventDestroy_v2(start) == CUDA_SUCCESS);
  REQUIRE(cuEventDestroy_v2(end) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(buffer) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("graph clone copies nodes and dependencies independently of the original", "[cuda][graph][clone]") {
  auto *const context = createContext();
  constexpr size_t size = 32;
  const auto source = allocate(size);
  const auto target = allocate(size);
  REQUIRE(cuMemsetD8_v2(source, 0, size) == CUDA_SUCCESS);
  REQUIRE(cuMemsetD8_v2(target, 0, size) == CUDA_SUCCESS);

  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  CUgraphNode nodes[3] = {};
  const auto firstSet = fill(source, 0x33, size);
  REQUIRE(cuGraphAddMemsetNode(&nodes[0], graph, nullptr, 0, &firstSet, nullptr) == CUDA_SUCCESS);
  const auto copy = copyDevice(source, target, size);
  REQUIRE(cuGraphAddMemcpyNode(&nodes[1], graph, &nodes[0], 1, &copy, nullptr) == CUDA_SUCCESS);
  REQUIRE(cuGraphAddEmptyNode(&nodes[2], graph, &nodes[1], 1) == CUDA_SUCCESS);

  CUgraph clone = nullptr;
  CHECK(cuGraphClone(nullptr, graph) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuGraphClone(&clone, nullptr) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuGraphClone(&clone, graph) == CUDA_SUCCESS);
  REQUIRE(clone != nullptr);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);

  CUgraphNode roots[4] = {};
  size_t rootCount = 4;
  REQUIRE(cuGraphGetRootNodes(clone, roots, &rootCount) == CUDA_SUCCESS);
  CHECK(rootCount == 1);

  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&exec, clone, 0) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(readDevice(target, size) == std::vector<uint8_t>(size, 0x33));

  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(clone) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(source) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(target) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("legacy instantiate entry points forward to graph instantiation", "[cuda][graph][instantiate]") {
  auto *const context = createContext();
  constexpr size_t size = 16;
  const auto target = allocate(size);
  REQUIRE(cuMemsetD8_v2(target, 0, size) == CUDA_SUCCESS);

  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  CUgraphNode node = nullptr;
  const auto set = fill(target, 0x55, size);
  REQUIRE(cuGraphAddMemsetNode(&node, graph, nullptr, 0, &set, nullptr) == CUDA_SUCCESS);

  char log[64] = {};
  CUgraphNode errorNode = nullptr;
  CUgraphExec exec = nullptr;
  CHECK(cuGraphInstantiate(nullptr, nullptr, &errorNode, log, sizeof log) == CUDA_ERROR_INVALID_VALUE);
  CHECK(log[0] == '\0');
  CHECK(errorNode == nullptr);

  log[0] = 'x';
  REQUIRE(cuGraphInstantiate(&exec, graph, &errorNode, log, sizeof log) == CUDA_SUCCESS);
  CHECK(errorNode == nullptr);
  CUgraphExec second = nullptr;
  REQUIRE(cuGraphInstantiate_v2(&second, graph, nullptr, nullptr, 0) == CUDA_SUCCESS);

  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(readDevice(target, size) == std::vector<uint8_t>(size, 0x55));

  REQUIRE(cuGraphExecDestroy(second) == CUDA_SUCCESS);
  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(target) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("thread capture mode exchange returns the previous mode and starts as global", "[cuda][graph][capture][mode]") {
  auto *const context = createContext();
  CHECK(cuThreadExchangeStreamCaptureMode(nullptr) == CUDA_ERROR_INVALID_VALUE);
  auto mode = CU_STREAM_CAPTURE_MODE_RELAXED;
  REQUIRE(cuThreadExchangeStreamCaptureMode(&mode) == CUDA_SUCCESS);
  CHECK(mode == CU_STREAM_CAPTURE_MODE_GLOBAL);
  mode = CU_STREAM_CAPTURE_MODE_THREAD_LOCAL;
  REQUIRE(cuThreadExchangeStreamCaptureMode(&mode) == CUDA_SUCCESS);
  CHECK(mode == CU_STREAM_CAPTURE_MODE_RELAXED);

  CUstreamCaptureMode other = CU_STREAM_CAPTURE_MODE_THREAD_LOCAL;
  CUresult exchanged = CUDA_ERROR_UNKNOWN;
  std::thread([&] { exchanged = cuThreadExchangeStreamCaptureMode(&other); }).join();
  CHECK(exchanged == CUDA_SUCCESS);
  CHECK(other == CU_STREAM_CAPTURE_MODE_GLOBAL);

  mode = CU_STREAM_CAPTURE_MODE_GLOBAL;
  REQUIRE(cuThreadExchangeStreamCaptureMode(&mode) == CUDA_SUCCESS);
  CHECK(mode == CU_STREAM_CAPTURE_MODE_THREAD_LOCAL);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

namespace {

struct UnsafeCalls {
  CUresult allocate = CUDA_SUCCESS;
  CUresult free = CUDA_SUCCESS;
  CUresult allocateHost = CUDA_SUCCESS;
};

UnsafeCalls callUnsafe(CUcontext context, CUstreamCaptureMode threadMode, CUdeviceptr victim) {
  (void)cuCtxSetCurrent(context);
  (void)cuThreadExchangeStreamCaptureMode(&threadMode);
  UnsafeCalls result;
  CUdeviceptr device = 0;
  result.allocate = cuMemAlloc_v2(&device, 256);
  if (result.allocate == CUDA_SUCCESS) (void)cuMemFree_v2(device);
  result.free = cuMemFree_v2(victim);
  void *host = nullptr;
  result.allocateHost = cuMemAllocHost_v2(&host, 256);
  if (result.allocateHost == CUDA_SUCCESS) (void)cuMemFreeHost(host);
  return result;
}

} // namespace

TEST_CASE("capture modes decide which threads may make capture-unsafe calls", "[cuda][graph][capture][mode]") {
  auto *const context = createContext();
  constexpr auto global = CU_STREAM_CAPTURE_MODE_GLOBAL;
  constexpr auto threadLocal = CU_STREAM_CAPTURE_MODE_THREAD_LOCAL;
  constexpr auto relaxed = CU_STREAM_CAPTURE_MODE_RELAXED;
  struct Row {
    CUstreamCaptureMode capture;
    CUstreamCaptureMode thread;
    bool sameThread;
    bool prohibited;
  };
  // measured on a CUDA 13.5 driver: cuMemAlloc, cuMemFree and cuMemAllocHost all return CUDA_ERROR_STREAM_CAPTURE_UNSUPPORTED
  const auto make = [](CUstreamCaptureMode owner, CUstreamCaptureMode caller, bool sameThread, bool prohibited) {
    return Row{.capture = owner, .thread = caller, .sameThread = sameThread, .prohibited = prohibited};
  };
  const Row rows[] = {
      make(global, global, true, true),        make(global, threadLocal, true, true),        make(global, relaxed, true, false),
      make(threadLocal, global, true, true),   make(threadLocal, threadLocal, true, true),   make(threadLocal, relaxed, true, false),
      make(relaxed, global, true, false),      make(relaxed, threadLocal, true, false),      make(relaxed, relaxed, true, false),
      make(global, global, false, true),       make(global, threadLocal, false, false),      make(global, relaxed, false, false),
      make(threadLocal, global, false, false), make(threadLocal, threadLocal, false, false), make(threadLocal, relaxed, false, false),
      make(relaxed, global, false, false),     make(relaxed, threadLocal, false, false),     make(relaxed, relaxed, false, false),
  };
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  for (const auto &row : rows) {
    DYNAMIC_SECTION("capture " << row.capture << " thread " << row.thread << (row.sameThread ? " same" : " other")) {
      const auto victim = allocate(256);
      REQUIRE(cuStreamBeginCapture_v2(stream, row.capture) == CUDA_SUCCESS);
      UnsafeCalls calls;
      if (row.sameThread) calls = callUnsafe(context, row.thread, victim);
      else std::thread([&] { calls = callUnsafe(context, row.thread, victim); }).join();
      const auto expected = row.prohibited ? CUDA_ERROR_STREAM_CAPTURE_UNSUPPORTED : CUDA_SUCCESS;
      CHECK(calls.allocate == expected);
      CHECK(calls.free == expected);
      CHECK(calls.allocateHost == expected);
      CUgraph graph = nullptr;
      CHECK(cuStreamEndCapture(stream, &graph) == (row.prohibited ? CUDA_ERROR_STREAM_CAPTURE_INVALIDATED : CUDA_SUCCESS));
      if (graph) REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
      if (row.sameThread) {
        CUstreamCaptureMode restore = CU_STREAM_CAPTURE_MODE_GLOBAL;
        REQUIRE(cuThreadExchangeStreamCaptureMode(&restore) == CUDA_SUCCESS);
      }
      if (calls.free != CUDA_SUCCESS) REQUIRE(cuMemFree_v2(victim) == CUDA_SUCCESS);
    }
  }
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("graph instantiates with explicit parameters and optional upload", "[cuda][graph][instantiate]") {
  auto *const context = createContext();
  constexpr size_t size = 16;
  const auto target = allocate(size);
  REQUIRE(cuMemsetD8_v2(target, 0, size) == CUDA_SUCCESS);

  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  CUgraphNode node = nullptr;
  const auto set = fill(target, 0x63, size);
  REQUIRE(cuGraphAddMemsetNode(&node, graph, nullptr, 0, &set, nullptr) == CUDA_SUCCESS);

  CUstream upload = nullptr;
  REQUIRE(cuStreamCreate(&upload, 0) == CUDA_SUCCESS);
  CUDA_GRAPH_INSTANTIATE_PARAMS params{};
  params.hUploadStream = upload;
  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiateWithParams(&exec, graph, &params) == CUDA_SUCCESS);
  CHECK(params.result_out == CUDA_GRAPH_INSTANTIATE_SUCCESS);
  CHECK(params.hErrNode_out == nullptr);

  CUgraphExec uploaded = nullptr;
  params.flags = CUDA_GRAPH_INSTANTIATE_FLAG_UPLOAD;
  REQUIRE(cuGraphInstantiateWithParams(&uploaded, graph, &params) == CUDA_SUCCESS);
  CHECK(params.result_out == CUDA_GRAPH_INSTANTIATE_SUCCESS);
  CHECK(params.hErrNode_out == nullptr);

  CUgraphExec prioritised = nullptr;
  params.flags = CUDA_GRAPH_INSTANTIATE_FLAG_USE_NODE_PRIORITY;
  REQUIRE(cuGraphInstantiateWithParams(&prioritised, graph, &params) == CUDA_SUCCESS);
  CHECK(params.result_out == CUDA_GRAPH_INSTANTIATE_SUCCESS);
  REQUIRE(cuGraphExecDestroy(prioritised) == CUDA_SUCCESS);
  REQUIRE(cuGraphInstantiateWithFlags(&prioritised, graph, CUDA_GRAPH_INSTANTIATE_FLAG_USE_NODE_PRIORITY) == CUDA_SUCCESS);
  REQUIRE(cuGraphExecDestroy(prioritised) == CUDA_SUCCESS);

  CHECK(cuGraphInstantiateWithParams(nullptr, graph, &params) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuGraphInstantiateWithParams(&exec, nullptr, &params) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuGraphInstantiateWithParams(&exec, graph, nullptr) == CUDA_ERROR_INVALID_VALUE);

  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(readDevice(target, size) == std::vector<uint8_t>(size, 0x63));

  REQUIRE(cuGraphExecDestroy(uploaded) == CUDA_SUCCESS);
  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(upload) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(target) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("stream capture appends to an existing graph with dependencies", "[cuda][graph][capture]") {
  auto *const context = createContext();
  constexpr size_t size = 16;
  const auto target = allocate(size);
  REQUIRE(cuMemsetD8_v2(target, 0, size) == CUDA_SUCCESS);

  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  CUgraphNode root = nullptr;
  REQUIRE(cuGraphAddEmptyNode(&root, graph, nullptr, 0) == CUDA_SUCCESS);

  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  REQUIRE(cuStreamBeginCaptureToGraph(stream, graph, &root, nullptr, 1, CU_STREAM_CAPTURE_MODE_GLOBAL) == CUDA_SUCCESS);
  CHECK(cuStreamBeginCaptureToGraph(stream, graph, nullptr, nullptr, 0, CU_STREAM_CAPTURE_MODE_GLOBAL)
        == CUDA_ERROR_STREAM_CAPTURE_UNSUPPORTED);
  REQUIRE(cuMemsetD8Async(target, 0x71, size, stream) == CUDA_SUCCESS);
  CUgraph returned = nullptr;
  REQUIRE(cuStreamEndCapture(stream, &returned) == CUDA_SUCCESS);
  CHECK(returned == graph);

  size_t count = 0;
  REQUIRE(cuGraphGetNodes(graph, nullptr, &count) == CUDA_SUCCESS);
  CHECK(count == 2);
  std::vector<CUgraphNode> nodes(count);
  REQUIRE(cuGraphGetNodes(graph, nodes.data(), &count) == CUDA_SUCCESS);
  CHECK(nodes[0] == root);
  size_t roots = 0;
  REQUIRE(cuGraphGetRootNodes(graph, nullptr, &roots) == CUDA_SUCCESS);
  CHECK(roots == 1);

  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(readDevice(target, size) == std::vector<uint8_t>(size, 0x71));

  CHECK(cuStreamBeginCaptureToGraph(stream, graph, nullptr, nullptr, 0, static_cast<CUstreamCaptureMode>(99)) == CUDA_ERROR_INVALID_VALUE);
  CUgraphNode foreign = nullptr;
  CUgraph other = nullptr;
  REQUIRE(cuGraphCreate(&other, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphAddEmptyNode(&foreign, other, nullptr, 0) == CUDA_SUCCESS);
  CHECK(cuStreamBeginCaptureToGraph(stream, graph, &foreign, nullptr, 1, CU_STREAM_CAPTURE_MODE_GLOBAL) == CUDA_ERROR_INVALID_HANDLE);

  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(other) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(target) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("graph upload validates its arguments", "[cuda][graph][upload]") {
  auto *const context = createContext();
  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  CUgraphNode node = nullptr;
  REQUIRE(cuGraphAddEmptyNode(&node, graph, nullptr, 0) == CUDA_SUCCESS);
  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, 0) == CUDA_SUCCESS);

  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphUpload(exec, stream) == CUDA_SUCCESS);
  CHECK(cuGraphUpload(nullptr, stream) == CUDA_ERROR_INVALID_VALUE);

  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("graph memory attributes report no graph allocations", "[cuda][graph][memory]") {
  auto *const context = createContext();
  CUdevice device = 0;
  REQUIRE(cuDeviceGet(&device, 0) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGraphMemTrim(device) == CUDA_SUCCESS);
  cuuint64_t zero = 0;
  REQUIRE(cuDeviceSetGraphMemAttribute(device, CU_GRAPH_MEM_ATTR_USED_MEM_HIGH, &zero) == CUDA_SUCCESS);
  REQUIRE(cuDeviceSetGraphMemAttribute(device, CU_GRAPH_MEM_ATTR_RESERVED_MEM_HIGH, &zero) == CUDA_SUCCESS);
  for (const auto attribute : {CU_GRAPH_MEM_ATTR_USED_MEM_CURRENT, CU_GRAPH_MEM_ATTR_USED_MEM_HIGH, CU_GRAPH_MEM_ATTR_RESERVED_MEM_CURRENT,
                               CU_GRAPH_MEM_ATTR_RESERVED_MEM_HIGH}) {
    cuuint64_t value = 42;
    REQUIRE(cuDeviceGetGraphMemAttribute(device, attribute, &value) == CUDA_SUCCESS);
    CHECK(value == 0);
  }
  cuuint64_t value = 42;
  CHECK(cuDeviceGetGraphMemAttribute(device, CU_GRAPH_MEM_ATTR_USED_MEM_CURRENT, nullptr) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuDeviceGetGraphMemAttribute(-1, CU_GRAPH_MEM_ATTR_USED_MEM_CURRENT, &value) == CUDA_ERROR_INVALID_DEVICE);
  CHECK(cuDeviceGetGraphMemAttribute(device, static_cast<CUgraphMem_attribute>(99), &value) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("graph debug print writes a DOT description", "[cuda][graph][debug]") {
  auto *const context = createContext();
  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  CUgraphNode first = nullptr;
  CUgraphNode second = nullptr;
  REQUIRE(cuGraphAddEmptyNode(&first, graph, nullptr, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphAddEmptyNode(&second, graph, &first, 1) == CUDA_SUCCESS);

  const char path[] = "gemstone-graph-debug.dot";
  REQUIRE(cuGraphDebugDotPrint(graph, path, 0) == CUDA_SUCCESS);
  std::ifstream output(path);
  const std::string content((std::istreambuf_iterator<char>(output)), std::istreambuf_iterator<char>());
  CHECK(content.contains("digraph"));
  CHECK(content.contains('}'));
  REQUIRE(cuGraphDebugDotPrint(graph, path, CU_GRAPH_DEBUG_DOT_FLAGS_VERBOSE) == CUDA_SUCCESS);
  CHECK(cuGraphDebugDotPrint(graph, nullptr, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuGraphDebugDotPrint(nullptr, path, 0) == CUDA_ERROR_INVALID_VALUE);
  std::remove(path);

  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("graph debug print names kernel nodes and differs in verbose mode", "[cuda][graph][debug]") {
  auto *const context = createContext();
  fixture.kernelMetadata(0, 0, {});
  auto *const function = loadKernel(EmptyKernel, "noop");
  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  CUDA_KERNEL_NODE_PARAMS kernelParams{};
  kernelParams.func = function;
  kernelParams.gridDimX = 1;
  kernelParams.gridDimY = 1;
  kernelParams.gridDimZ = 1;
  kernelParams.blockDimX = 1;
  kernelParams.blockDimY = 1;
  kernelParams.blockDimZ = 1;
  CUgraphNode kernel = nullptr;
  REQUIRE(cuGraphAddKernelNode(&kernel, graph, nullptr, 0, &kernelParams) == CUDA_SUCCESS);

  const char path[] = "gemstone-graph-debug-kernel.dot";
  REQUIRE(cuGraphDebugDotPrint(graph, path, 0) == CUDA_SUCCESS);
  std::ifstream plainOutput(path);
  const std::string plain((std::istreambuf_iterator<char>(plainOutput)), std::istreambuf_iterator<char>());
  REQUIRE(cuGraphDebugDotPrint(graph, path, CU_GRAPH_DEBUG_DOT_FLAGS_VERBOSE) == CUDA_SUCCESS);
  std::ifstream verboseOutput(path);
  const std::string verbose((std::istreambuf_iterator<char>(verboseOutput)), std::istreambuf_iterator<char>());
  std::remove(path);

  CHECK(plain.contains("noop"));
  CHECK(verbose.contains("noop"));
  CHECK(plain != verbose);

  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("stream callbacks are rejected during capture while host functions are recorded", "[cuda][graph][capture][host]") {
  auto *const context = createContext();
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  std::atomic<int> calls{0};

  REQUIRE(cuStreamBeginCapture_v2(stream, CU_STREAM_CAPTURE_MODE_GLOBAL) == CUDA_SUCCESS);
  CHECK(cuLaunchHostFunc(stream, countCall, &calls) == CUDA_SUCCESS);
  CHECK(cuStreamAddCallback(
            stream, [](CUstream, CUresult, void *data) { ++*static_cast<std::atomic<int> *>(data); }, &calls, 0)
        == CUDA_ERROR_STREAM_CAPTURE_UNSUPPORTED);
  CUgraph graph = nullptr;
  REQUIRE(cuStreamEndCapture(stream, &graph) == CUDA_SUCCESS);

  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiate(&exec, graph, nullptr, nullptr, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(calls.load() == 1);

  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("event synchronization invalidates a capture", "[cuda][graph][capture][event]") {
  auto *const context = createContext();
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  CUevent event = nullptr;
  REQUIRE(cuEventCreate(&event, 0) == CUDA_SUCCESS);

  REQUIRE(cuStreamBeginCapture_v2(stream, CU_STREAM_CAPTURE_MODE_GLOBAL) == CUDA_SUCCESS);
  REQUIRE(cuEventRecord(event, stream) == CUDA_SUCCESS);
  CHECK(cuEventSynchronize(event) == CUDA_ERROR_STREAM_CAPTURE_UNSUPPORTED);
  CUgraph graph = nullptr;
  CHECK(cuStreamEndCapture(stream, &graph) == CUDA_ERROR_STREAM_CAPTURE_INVALIDATED);

  CUstreamCaptureStatus status = CU_STREAM_CAPTURE_STATUS_ACTIVE;
  REQUIRE(cuStreamIsCapturing(stream, &status) == CUDA_SUCCESS);
  CHECK(status == CU_STREAM_CAPTURE_STATUS_NONE);

  REQUIRE(cuEventDestroy_v2(event) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("event synchronization invalidates a relaxed capture", "[cuda][graph][capture][event]") {
  auto *const context = createContext();
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  CUevent event = nullptr;
  REQUIRE(cuEventCreate(&event, 0) == CUDA_SUCCESS);

  REQUIRE(cuStreamBeginCapture_v2(stream, CU_STREAM_CAPTURE_MODE_RELAXED) == CUDA_SUCCESS);
  REQUIRE(cuEventRecord(event, stream) == CUDA_SUCCESS);
  CHECK(cuEventSynchronize(event) == CUDA_ERROR_STREAM_CAPTURE_UNSUPPORTED);
  CUgraph graph = nullptr;
  CHECK(cuStreamEndCapture(stream, &graph) == CUDA_ERROR_STREAM_CAPTURE_INVALIDATED);

  CUstreamCaptureStatus status = CU_STREAM_CAPTURE_STATUS_ACTIVE;
  REQUIRE(cuStreamIsCapturing(stream, &status) == CUDA_SUCCESS);
  CHECK(status == CU_STREAM_CAPTURE_STATUS_NONE);

  REQUIRE(cuEventDestroy_v2(event) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("kernel nodes keep their launch parameters", "[cuda][graph][kernel-params]") {
  auto *const context = createContext();
  fixture.kernelMetadata(4, 1, {{.width = 4, .offset = 0, .kind = 1, .containsPointers = 0}});
  auto *const function = loadKernel(ParameterKernel, "with_param");
  int argument = 42;
  void *arguments[] = {&argument};

  CUDA_KERNEL_NODE_PARAMS params{};
  params.func = function;
  params.gridDimX = 2;
  params.gridDimY = 3;
  params.gridDimZ = 4;
  params.blockDimX = 5;
  params.blockDimY = 6;
  params.blockDimZ = 7;
  params.sharedMemBytes = 16;
  params.kernelParams = arguments;

  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  CUgraphNode node = nullptr;
  REQUIRE(cuGraphAddKernelNode(&node, graph, nullptr, 0, &params) == CUDA_SUCCESS);

  CUDA_KERNEL_NODE_PARAMS readback{};
  REQUIRE(cuGraphKernelNodeGetParams_v2(node, &readback) == CUDA_SUCCESS);
  CHECK(readback.func == function);
  CHECK(readback.gridDimX == 2);
  CHECK(readback.gridDimY == 3);
  CHECK(readback.gridDimZ == 4);
  CHECK(readback.blockDimX == 5);
  CHECK(readback.blockDimY == 6);
  CHECK(readback.blockDimZ == 7);
  CHECK(readback.sharedMemBytes == 16);
  REQUIRE(readback.kernelParams != nullptr);
  CHECK(*static_cast<int *>(readback.kernelParams[0]) == 42);

  argument = 7;
  REQUIRE(cuGraphKernelNodeGetParams_v2(node, &readback) == CUDA_SUCCESS);
  CHECK(*static_cast<int *>(readback.kernelParams[0]) == 42);
  CHECK(cuGraphKernelNodeGetParams_v2(nullptr, &readback) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuGraphKernelNodeGetParams_v2(node, nullptr) == CUDA_ERROR_INVALID_VALUE);

  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  REQUIRE(cuStreamBeginCapture_v2(stream, CU_STREAM_CAPTURE_MODE_GLOBAL) == CUDA_SUCCESS);
  argument = 42;
  REQUIRE(cuLaunchKernel(function, 3, 1, 1, 4, 1, 1, 8, stream, arguments, nullptr) == CUDA_SUCCESS);
  CUgraph captured = nullptr;
  REQUIRE(cuStreamEndCapture(stream, &captured) == CUDA_SUCCESS);
  size_t count = 0;
  REQUIRE(cuGraphGetNodes(captured, nullptr, &count) == CUDA_SUCCESS);
  REQUIRE(count == 1);
  CUgraphNode capturedNode = nullptr;
  REQUIRE(cuGraphGetNodes(captured, &capturedNode, &count) == CUDA_SUCCESS);
  REQUIRE(cuGraphKernelNodeGetParams_v2(capturedNode, &readback) == CUDA_SUCCESS);
  CHECK(readback.gridDimX == 3);
  CHECK(readback.blockDimX == 4);
  CHECK(readback.sharedMemBytes == 8);
  CHECK(*static_cast<int *>(readback.kernelParams[0]) == 42);

  REQUIRE(cuGraphDestroy(captured) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

namespace {
CUDA_MEM_ALLOC_NODE_PARAMS memoryNodeParams(size_t bytesize, int device = 0) {
  CUDA_MEM_ALLOC_NODE_PARAMS params{};
  params.poolProps.allocType = CU_MEM_ALLOCATION_TYPE_PINNED;
  params.poolProps.handleTypes = CU_MEM_HANDLE_TYPE_NONE;
  params.poolProps.location.type = CU_MEM_LOCATION_TYPE_DEVICE;
  params.poolProps.location.id = device;
  params.bytesize = bytesize;
  return params;
}
} // namespace

TEST_CASE("graph memory nodes allocate a fixed address that the graph frees", "[cuda][graph][memory]") {
  auto *const context = createContext();
  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  auto params = memoryNodeParams(4096);
  CUgraphNode allocNode = nullptr;
  REQUIRE(cuGraphAddMemAllocNode(&allocNode, graph, nullptr, 0, &params) == CUDA_SUCCESS);
  const CUdeviceptr allocated = params.dptr;
  REQUIRE(allocated != 0);
  CHECK(nodeType(allocNode) == CU_GRAPH_NODE_TYPE_MEM_ALLOC);
  CUDA_MEM_ALLOC_NODE_PARAMS readback{};
  REQUIRE(cuGraphMemAllocNodeGetParams(allocNode, &readback) == CUDA_SUCCESS);
  CHECK(readback.dptr == allocated);
  CHECK(readback.bytesize == 4096);
  CHECK(readback.poolProps.allocType == CU_MEM_ALLOCATION_TYPE_PINNED);
  CHECK(readback.poolProps.location.type == CU_MEM_LOCATION_TYPE_DEVICE);
  CHECK(readback.poolProps.location.id == 0);

  const auto target = allocate(64);
  REQUIRE(cuMemsetD8_v2(target, 0, 64) == CUDA_SUCCESS);
  const auto set = fill(allocated, 0x5a, 64);
  CUgraphNode setNode = nullptr;
  REQUIRE(cuGraphAddMemsetNode(&setNode, graph, &allocNode, 1, &set, nullptr) == CUDA_SUCCESS);
  const auto copy = copyDevice(allocated, target, 64);
  CUgraphNode copyNode = nullptr;
  REQUIRE(cuGraphAddMemcpyNode(&copyNode, graph, &setNode, 1, &copy, nullptr) == CUDA_SUCCESS);
  CUgraphNode freeNode = nullptr;
  REQUIRE(cuGraphAddMemFreeNode(&freeNode, graph, &copyNode, 1, allocated) == CUDA_SUCCESS);
  CHECK(nodeType(freeNode) == CU_GRAPH_NODE_TYPE_MEM_FREE);
  CUdeviceptr freed = 0;
  REQUIRE(cuGraphMemFreeNodeGetParams(freeNode, &freed) == CUDA_SUCCESS);
  CHECK(freed == allocated);

  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, 0) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  for (int launch = 0; launch < 2; ++launch) {
    REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
    REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
    CHECK(readDevice(target, 64) == std::vector<uint8_t>(64, 0x5a));
  }
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);

  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(target) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGraphMemTrim(0) == CUDA_SUCCESS);
  cuuint64_t graphMemoryZero = 0;
  REQUIRE(cuDeviceSetGraphMemAttribute(0, CU_GRAPH_MEM_ATTR_USED_MEM_HIGH, &graphMemoryZero) == CUDA_SUCCESS);
  REQUIRE(cuDeviceSetGraphMemAttribute(0, CU_GRAPH_MEM_ATTR_RESERVED_MEM_HIGH, &graphMemoryZero) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("graph memory outlives the context that launched its graph", "[cuda][graph][memory]") {
  auto *const context = createContext();
  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  auto params = memoryNodeParams(4096);
  CUgraphNode allocNode = nullptr;
  REQUIRE(cuGraphAddMemAllocNode(&allocNode, graph, nullptr, 0, &params) == CUDA_SUCCESS);
  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, 0) == CUDA_SUCCESS);
  auto *const launcher = createContext();
  REQUIRE(cuGraphLaunch(exec, nullptr) == CUDA_SUCCESS);
  REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS);
  const std::vector<uint8_t> image(4096, 0x5A);
  REQUIRE(cuMemcpyHtoD_v2(params.dptr, image.data(), image.size()) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(launcher) == CUDA_SUCCESS);
  REQUIRE(cuCtxSetCurrent(context) == CUDA_SUCCESS);

  std::vector<uint8_t> read(image.size());
  CHECK(cuMemcpyDtoH_v2(read.data(), params.dptr, read.size()) == CUDA_SUCCESS);
  CHECK(read == image);
  CUcontext owner = launcher;
  CHECK(cuPointerGetAttribute(&owner, CU_POINTER_ATTRIBUTE_CONTEXT, params.dptr) == CUDA_SUCCESS);
  CHECK(owner == nullptr);
  CHECK(cuMemFreeAsync(params.dptr, nullptr) == CUDA_SUCCESS);
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
  CHECK(cuGraphLaunch(exec, nullptr) == CUDA_SUCCESS);
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
  CHECK(cuMemFreeAsync(params.dptr, nullptr) == CUDA_SUCCESS);
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);

  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("an unfreed graph allocation rejects the next launch until it is freed", "[cuda][graph][memory]") {
  auto *const context = createContext();
  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  auto params = memoryNodeParams(8192);
  CUgraphNode allocNode = nullptr;
  REQUIRE(cuGraphAddMemAllocNode(&allocNode, graph, nullptr, 0, &params) == CUDA_SUCCESS);
  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, 0) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  CHECK(cuGraphLaunch(exec, stream) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(cuGraphLaunch(exec, stream) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuMemFree_v2(params.dptr) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(params.dptr) == CUDA_SUCCESS);
  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGraphMemTrim(0) == CUDA_SUCCESS);
  cuuint64_t graphMemoryZero = 0;
  REQUIRE(cuDeviceSetGraphMemAttribute(0, CU_GRAPH_MEM_ATTR_USED_MEM_HIGH, &graphMemoryZero) == CUDA_SUCCESS);
  REQUIRE(cuDeviceSetGraphMemAttribute(0, CU_GRAPH_MEM_ATTR_RESERVED_MEM_HIGH, &graphMemoryZero) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("auto free on launch lets a graph allocation relaunch", "[cuda][graph][memory]") {
  auto *const context = createContext();
  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  auto params = memoryNodeParams(8192);
  CUgraphNode allocNode = nullptr;
  REQUIRE(cuGraphAddMemAllocNode(&allocNode, graph, nullptr, 0, &params) == CUDA_SUCCESS);
  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, CUDA_GRAPH_INSTANTIATE_FLAG_AUTO_FREE_ON_LAUNCH) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  for (int launch = 0; launch < 2; ++launch) {
    REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
    REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  }
  REQUIRE(cuMemFree_v2(params.dptr) == CUDA_SUCCESS);
  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGraphMemTrim(0) == CUDA_SUCCESS);
  cuuint64_t graphMemoryZero = 0;
  REQUIRE(cuDeviceSetGraphMemAttribute(0, CU_GRAPH_MEM_ATTR_USED_MEM_HIGH, &graphMemoryZero) == CUDA_SUCCESS);
  REQUIRE(cuDeviceSetGraphMemAttribute(0, CU_GRAPH_MEM_ATTR_RESERVED_MEM_HIGH, &graphMemoryZero) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("a graph allocation after a free node reuses the virtual address", "[cuda][graph][memory]") {
  auto *const context = createContext();
  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  auto first = memoryNodeParams(16384);
  CUgraphNode firstNode = nullptr;
  REQUIRE(cuGraphAddMemAllocNode(&firstNode, graph, nullptr, 0, &first) == CUDA_SUCCESS);
  CUgraphNode freeNode = nullptr;
  REQUIRE(cuGraphAddMemFreeNode(&freeNode, graph, &firstNode, 1, first.dptr) == CUDA_SUCCESS);
  auto second = memoryNodeParams(16384);
  CUgraphNode secondNode = nullptr;
  REQUIRE(cuGraphAddMemAllocNode(&secondNode, graph, &freeNode, 1, &second) == CUDA_SUCCESS);
  CHECK(second.dptr == first.dptr);
  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, 0) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(second.dptr) == CUDA_SUCCESS);
  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGraphMemTrim(0) == CUDA_SUCCESS);
  cuuint64_t graphMemoryZero = 0;
  REQUIRE(cuDeviceSetGraphMemAttribute(0, CU_GRAPH_MEM_ATTR_USED_MEM_HIGH, &graphMemoryZero) == CUDA_SUCCESS);
  REQUIRE(cuDeviceSetGraphMemAttribute(0, CU_GRAPH_MEM_ATTR_RESERVED_MEM_HIGH, &graphMemoryZero) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("graph memory nodes can be freed from another graph and block cloning", "[cuda][graph][memory]") {
  auto *const context = createContext();
  CUgraph owner = nullptr;
  CUgraph other = nullptr;
  REQUIRE(cuGraphCreate(&owner, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphCreate(&other, 0) == CUDA_SUCCESS);
  auto params = memoryNodeParams(4096);
  CUgraphNode allocNode = nullptr;
  REQUIRE(cuGraphAddMemAllocNode(&allocNode, owner, nullptr, 0, &params) == CUDA_SUCCESS);
  CUgraphNode freeNode = nullptr;
  REQUIRE(cuGraphAddMemFreeNode(&freeNode, other, nullptr, 0, params.dptr) == CUDA_SUCCESS);
  CHECK(cuGraphAddMemFreeNode(&freeNode, owner, &allocNode, 1, params.dptr) == CUDA_ERROR_INVALID_VALUE);
  CUgraph clone = nullptr;
  CHECK(cuGraphClone(&clone, owner) == CUDA_ERROR_NOT_SUPPORTED);
  CHECK(cuGraphClone(&clone, other) == CUDA_ERROR_NOT_SUPPORTED);
  REQUIRE(cuGraphDestroy(other) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(owner) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGraphMemTrim(0) == CUDA_SUCCESS);
  cuuint64_t graphMemoryZero = 0;
  REQUIRE(cuDeviceSetGraphMemAttribute(0, CU_GRAPH_MEM_ATTR_USED_MEM_HIGH, &graphMemoryZero) == CUDA_SUCCESS);
  REQUIRE(cuDeviceSetGraphMemAttribute(0, CU_GRAPH_MEM_ATTR_RESERVED_MEM_HIGH, &graphMemoryZero) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("graph memory node arguments are validated", "[cuda][graph][memory]") {
  auto *const context = createContext();
  CUgraph graph = nullptr;
  CUgraph foreign = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphCreate(&foreign, 0) == CUDA_SUCCESS);
  CUgraphNode foreignNode = nullptr;
  REQUIRE(cuGraphAddEmptyNode(&foreignNode, foreign, nullptr, 0) == CUDA_SUCCESS);
  auto params = memoryNodeParams(4096);
  CUgraphNode node = nullptr;
  CHECK(cuGraphAddMemAllocNode(nullptr, graph, nullptr, 0, &params) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuGraphAddMemAllocNode(&node, nullptr, nullptr, 0, &params) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuGraphAddMemAllocNode(&node, graph, nullptr, 0, nullptr) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuGraphAddMemAllocNode(&node, graph, nullptr, 1, &params) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuGraphAddMemAllocNode(&node, graph, &foreignNode, 1, &params) == CUDA_ERROR_INVALID_VALUE);
  auto badType = memoryNodeParams(4096);
  badType.poolProps.allocType = static_cast<CUmemAllocationType>(42);
  CHECK(cuGraphAddMemAllocNode(&node, graph, nullptr, 0, &badType) == CUDA_ERROR_INVALID_VALUE);
  auto badHandle = memoryNodeParams(4096);
  badHandle.poolProps.handleTypes = CU_MEM_HANDLE_TYPE_POSIX_FILE_DESCRIPTOR;
  CHECK(cuGraphAddMemAllocNode(&node, graph, nullptr, 0, &badHandle) == CUDA_ERROR_NOT_SUPPORTED);
  auto badLocation = memoryNodeParams(4096, 42);
  CHECK(cuGraphAddMemAllocNode(&node, graph, nullptr, 0, &badLocation) == CUDA_ERROR_INVALID_VALUE);
  auto badLocationType = memoryNodeParams(4096);
  badLocationType.poolProps.location.type = static_cast<CUmemLocationType>(42);
  CHECK(cuGraphAddMemAllocNode(&node, graph, nullptr, 0, &badLocationType) == CUDA_ERROR_INVALID_VALUE);
  auto badAccess = memoryNodeParams(4096);
  badAccess.accessDescCount = 1;
  CHECK(cuGraphAddMemAllocNode(&node, graph, nullptr, 0, &badAccess) == CUDA_ERROR_INVALID_VALUE);
  CUmemAccessDesc descriptor{};
  descriptor.location.type = CU_MEM_LOCATION_TYPE_DEVICE;
  descriptor.location.id = 0;
  auto described = memoryNodeParams(4096);
  described.accessDescs = &descriptor;
  described.accessDescCount = 1;
  descriptor.flags = CU_MEM_ACCESS_FLAGS_PROT_READ;
  CHECK(cuGraphAddMemAllocNode(&node, graph, nullptr, 0, &described) == CUDA_ERROR_NOT_SUPPORTED);
  descriptor.flags = CU_MEM_ACCESS_FLAGS_PROT_NONE;
  CHECK(cuGraphAddMemAllocNode(&node, graph, nullptr, 0, &described) == CUDA_ERROR_NOT_SUPPORTED);
  descriptor.flags = static_cast<CUmemAccess_flags>(42);
  CHECK(cuGraphAddMemAllocNode(&node, graph, nullptr, 0, &described) == CUDA_ERROR_INVALID_VALUE);
  descriptor.flags = CU_MEM_ACCESS_FLAGS_PROT_READWRITE;
  REQUIRE(cuGraphAddMemAllocNode(&node, graph, nullptr, 0, &described) == CUDA_SUCCESS);
  auto zeroSize = memoryNodeParams(0);
  CHECK(cuGraphAddMemAllocNode(&node, graph, nullptr, 0, &zeroSize) == CUDA_ERROR_INVALID_VALUE);
  auto kept = memoryNodeParams(4096);
  CUgraphNode keptNode = nullptr;
  REQUIRE(cuGraphAddMemAllocNode(&keptNode, graph, nullptr, 0, &kept) == CUDA_SUCCESS);
  const CUgraphNode duplicates[] = {keptNode, keptNode};
  CHECK(cuGraphAddMemAllocNode(&node, graph, duplicates, 2, &params) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuGraphAddMemFreeNode(nullptr, graph, nullptr, 0, kept.dptr) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuGraphAddMemFreeNode(&node, nullptr, nullptr, 0, kept.dptr) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuGraphAddMemFreeNode(&node, graph, nullptr, 0, 0) == CUDA_ERROR_INVALID_VALUE);
  const auto plain = allocate(4096);
  CHECK(cuGraphAddMemFreeNode(&node, graph, nullptr, 0, plain) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuGraphAddMemFreeNode(&node, graph, nullptr, 0, kept.dptr) == CUDA_SUCCESS);
  CHECK(cuGraphAddMemFreeNode(&node, graph, nullptr, 0, kept.dptr) == CUDA_ERROR_INVALID_VALUE);
  CUDA_MEM_ALLOC_NODE_PARAMS wrongKind{};
  CHECK(cuGraphMemAllocNodeGetParams(node, &wrongKind) == CUDA_ERROR_INVALID_VALUE);
  CUdeviceptr wrongPointer = 0;
  CHECK(cuGraphMemFreeNodeGetParams(keptNode, &wrongPointer) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuGraphMemAllocNodeGetParams(nullptr, &wrongKind) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuGraphMemAllocNodeGetParams(keptNode, nullptr) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuGraphMemFreeNodeGetParams(nullptr, &wrongPointer) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuGraphMemFreeNodeGetParams(node, nullptr) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuMemFree_v2(plain) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(foreign) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGraphMemTrim(0) == CUDA_SUCCESS);
  cuuint64_t graphMemoryZero = 0;
  REQUIRE(cuDeviceSetGraphMemAttribute(0, CU_GRAPH_MEM_ATTR_USED_MEM_HIGH, &graphMemoryZero) == CUDA_SUCCESS);
  REQUIRE(cuDeviceSetGraphMemAttribute(0, CU_GRAPH_MEM_ATTR_RESERVED_MEM_HIGH, &graphMemoryZero) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("graph memory attributes count launched allocations and reset only high watermarks", "[cuda][graph][memory]") {
  auto *const context = createContext();
  CUdevice device = 0;
  REQUIRE(cuDeviceGet(&device, 0) == CUDA_SUCCESS);
  cuuint64_t currentBefore = 0;
  cuuint64_t highBefore = 0;
  REQUIRE(cuDeviceGetGraphMemAttribute(device, CU_GRAPH_MEM_ATTR_USED_MEM_CURRENT, &currentBefore) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGetGraphMemAttribute(device, CU_GRAPH_MEM_ATTR_USED_MEM_HIGH, &highBefore) == CUDA_SUCCESS);
  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  auto params = memoryNodeParams(1 << 20);
  CUgraphNode allocNode = nullptr;
  REQUIRE(cuGraphAddMemAllocNode(&allocNode, graph, nullptr, 0, &params) == CUDA_SUCCESS);
  CUgraphNode freeNode = nullptr;
  REQUIRE(cuGraphAddMemFreeNode(&freeNode, graph, &allocNode, 1, params.dptr) == CUDA_SUCCESS);
  cuuint64_t duringAdd = 0;
  REQUIRE(cuDeviceGetGraphMemAttribute(device, CU_GRAPH_MEM_ATTR_USED_MEM_CURRENT, &duringAdd) == CUDA_SUCCESS);
  CHECK(duringAdd == currentBefore);
  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, 0) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  cuuint64_t currentAfter = 0;
  cuuint64_t highAfter = 0;
  cuuint64_t reservedAfter = 0;
  REQUIRE(cuDeviceGetGraphMemAttribute(device, CU_GRAPH_MEM_ATTR_USED_MEM_CURRENT, &currentAfter) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGetGraphMemAttribute(device, CU_GRAPH_MEM_ATTR_USED_MEM_HIGH, &highAfter) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGetGraphMemAttribute(device, CU_GRAPH_MEM_ATTR_RESERVED_MEM_CURRENT, &reservedAfter) == CUDA_SUCCESS);
  CHECK(highAfter >= highBefore);
  CHECK(highAfter >= currentAfter);
  CHECK(reservedAfter >= currentAfter);
  cuuint64_t zero = 0;
  REQUIRE(cuDeviceSetGraphMemAttribute(device, CU_GRAPH_MEM_ATTR_USED_MEM_HIGH, &zero) == CUDA_SUCCESS);
  REQUIRE(cuDeviceSetGraphMemAttribute(device, CU_GRAPH_MEM_ATTR_RESERVED_MEM_HIGH, &zero) == CUDA_SUCCESS);
  cuuint64_t highReset = 0;
  REQUIRE(cuDeviceGetGraphMemAttribute(device, CU_GRAPH_MEM_ATTR_USED_MEM_HIGH, &highReset) == CUDA_SUCCESS);
  CHECK(highReset >= currentAfter);
  cuuint64_t nonzero = 1;
  CHECK(cuDeviceSetGraphMemAttribute(device, CU_GRAPH_MEM_ATTR_USED_MEM_HIGH, &nonzero) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuDeviceSetGraphMemAttribute(device, CU_GRAPH_MEM_ATTR_USED_MEM_CURRENT, &zero) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuDeviceSetGraphMemAttribute(device, CU_GRAPH_MEM_ATTR_USED_MEM_HIGH, nullptr) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuDeviceSetGraphMemAttribute(device, static_cast<CUgraphMem_attribute>(99), &zero) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuDeviceSetGraphMemAttribute(-1, CU_GRAPH_MEM_ATTR_USED_MEM_HIGH, &zero) == CUDA_ERROR_INVALID_DEVICE);
  REQUIRE(cuDeviceGraphMemTrim(device) == CUDA_SUCCESS);
  cuuint64_t reservedTrimmed = 0;
  REQUIRE(cuDeviceGetGraphMemAttribute(device, CU_GRAPH_MEM_ATTR_RESERVED_MEM_CURRENT, &reservedTrimmed) == CUDA_SUCCESS);
  CHECK(reservedTrimmed <= reservedAfter);
  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGraphMemTrim(0) == CUDA_SUCCESS);
  cuuint64_t graphMemoryZero = 0;
  REQUIRE(cuDeviceSetGraphMemAttribute(0, CU_GRAPH_MEM_ATTR_USED_MEM_HIGH, &graphMemoryZero) == CUDA_SUCCESS);
  REQUIRE(cuDeviceSetGraphMemAttribute(0, CU_GRAPH_MEM_ATTR_RESERVED_MEM_HIGH, &graphMemoryZero) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("graph memory attributes keep allocations until a trim", "[cuda][graph][memory]") {
  auto *const context = createContext();
  CUdevice device = 0;
  REQUIRE(cuDeviceGet(&device, 0) == CUDA_SUCCESS);
  constexpr size_t bytes = 64 << 20;
  const auto attribute = [&](CUgraphMem_attribute which) {
    cuuint64_t value = 0;
    REQUIRE(cuDeviceGetGraphMemAttribute(device, which, &value) == CUDA_SUCCESS);
    return value;
  };
  const auto resetHigh = [&] {
    cuuint64_t zero = 0;
    REQUIRE(cuDeviceSetGraphMemAttribute(device, CU_GRAPH_MEM_ATTR_USED_MEM_HIGH, &zero) == CUDA_SUCCESS);
    REQUIRE(cuDeviceSetGraphMemAttribute(device, CU_GRAPH_MEM_ATTR_RESERVED_MEM_HIGH, &zero) == CUDA_SUCCESS);
  };
  const auto expectCurrent = [&](uint64_t expected) {
    CHECK(attribute(CU_GRAPH_MEM_ATTR_USED_MEM_CURRENT) == expected);
    CHECK(attribute(CU_GRAPH_MEM_ATTR_RESERVED_MEM_CURRENT) == expected);
  };
  REQUIRE(cuDeviceGraphMemTrim(device) == CUDA_SUCCESS);
  resetHigh();
  expectCurrent(0);

  CUgraph first = nullptr;
  REQUIRE(cuGraphCreate(&first, 0) == CUDA_SUCCESS);
  auto firstParams = memoryNodeParams(bytes);
  CUgraphNode firstAlloc = nullptr;
  REQUIRE(cuGraphAddMemAllocNode(&firstAlloc, first, nullptr, 0, &firstParams) == CUDA_SUCCESS);
  CUgraphNode firstFree = nullptr;
  REQUIRE(cuGraphAddMemFreeNode(&firstFree, first, &firstAlloc, 1, firstParams.dptr) == CUDA_SUCCESS);
  CUgraphExec firstExec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&firstExec, first, 0) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  expectCurrent(0);
  REQUIRE(cuGraphLaunch(firstExec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  expectCurrent(bytes);
  CHECK(attribute(CU_GRAPH_MEM_ATTR_USED_MEM_HIGH) == bytes);
  CHECK(attribute(CU_GRAPH_MEM_ATTR_RESERVED_MEM_HIGH) == bytes);
  REQUIRE(cuGraphLaunch(firstExec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  expectCurrent(bytes);

  CUgraph second = nullptr;
  REQUIRE(cuGraphCreate(&second, 0) == CUDA_SUCCESS);
  auto secondParams = memoryNodeParams(bytes);
  CUgraphNode secondAlloc = nullptr;
  REQUIRE(cuGraphAddMemAllocNode(&secondAlloc, second, nullptr, 0, &secondParams) == CUDA_SUCCESS);
  CUgraphNode secondFree = nullptr;
  REQUIRE(cuGraphAddMemFreeNode(&secondFree, second, &secondAlloc, 1, secondParams.dptr) == CUDA_SUCCESS);
  CUgraphExec secondExec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&secondExec, second, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(secondExec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  expectCurrent(bytes);

  REQUIRE(cuGraphExecDestroy(firstExec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(first) == CUDA_SUCCESS);
  REQUIRE(cuGraphExecDestroy(secondExec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(second) == CUDA_SUCCESS);
  expectCurrent(bytes);

  REQUIRE(cuDeviceGraphMemTrim(device) == CUDA_SUCCESS);
  expectCurrent(0);

  CUgraph leaked = nullptr;
  REQUIRE(cuGraphCreate(&leaked, 0) == CUDA_SUCCESS);
  auto leakedParams = memoryNodeParams(bytes);
  CUgraphNode leakedAlloc = nullptr;
  REQUIRE(cuGraphAddMemAllocNode(&leakedAlloc, leaked, nullptr, 0, &leakedParams) == CUDA_SUCCESS);
  CUgraphExec leakedExec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&leakedExec, leaked, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(leakedExec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  expectCurrent(bytes);
  CHECK(cuGraphLaunch(leakedExec, stream) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuMemFree_v2(leakedParams.dptr) == CUDA_SUCCESS);
  expectCurrent(bytes);
  REQUIRE(cuDeviceGraphMemTrim(device) == CUDA_SUCCESS);
  expectCurrent(0);

  REQUIRE(cuGraphExecDestroy(leakedExec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(leaked) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  resetHigh();
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("graph memory footprint of separate graphs stays until trim", "[cuda][graph][memory]") {
  auto *const context = createContext();
  CUdevice device = 0;
  REQUIRE(cuDeviceGet(&device, 0) == CUDA_SUCCESS);
  constexpr size_t bytes = 64 << 20;
  const auto used = [&] {
    cuuint64_t value = 0;
    REQUIRE(cuDeviceGetGraphMemAttribute(device, CU_GRAPH_MEM_ATTR_USED_MEM_CURRENT, &value) == CUDA_SUCCESS);
    return value;
  };
  REQUIRE(cuDeviceGraphMemTrim(device) == CUDA_SUCCESS);
  cuuint64_t zero = 0;
  REQUIRE(cuDeviceSetGraphMemAttribute(device, CU_GRAPH_MEM_ATTR_USED_MEM_HIGH, &zero) == CUDA_SUCCESS);
  REQUIRE(cuDeviceSetGraphMemAttribute(device, CU_GRAPH_MEM_ATTR_RESERVED_MEM_HIGH, &zero) == CUDA_SUCCESS);
  REQUIRE(used() == 0);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  constexpr int count = 8;
  CUgraph graphs[count] = {};
  CUgraphExec execs[count] = {};
  CUdeviceptr pointers[count] = {};
  for (int index = 0; index < count; ++index) {
    auto params = memoryNodeParams(bytes);
    CUgraphNode node = nullptr;
    REQUIRE(cuGraphCreate(&graphs[index], 0) == CUDA_SUCCESS);
    REQUIRE(cuGraphAddMemAllocNode(&node, graphs[index], nullptr, 0, &params) == CUDA_SUCCESS);
    pointers[index] = params.dptr;
    REQUIRE(cuGraphInstantiateWithFlags(&execs[index], graphs[index], 0) == CUDA_SUCCESS);
    REQUIRE(cuGraphDestroy(graphs[index]) == CUDA_SUCCESS);
    graphs[index] = nullptr;
    REQUIRE(cuGraphLaunch(execs[index], stream) == CUDA_SUCCESS);
    CHECK(used() == static_cast<uint64_t>(index + 1) * bytes);
  }
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGraphMemTrim(device) == CUDA_SUCCESS);
  CHECK(used() == static_cast<uint64_t>(count) * bytes);
  for (const auto pointer : pointers)
    REQUIRE(cuMemFree_v2(pointer) == CUDA_SUCCESS);
  CHECK(used() == static_cast<uint64_t>(count) * bytes);
  REQUIRE(cuDeviceGraphMemTrim(device) == CUDA_SUCCESS);
  CHECK(used() == 0);
  for (auto *const exec : execs)
    REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  cuuint64_t graphMemoryZero = 0;
  REQUIRE(cuDeviceSetGraphMemAttribute(device, CU_GRAPH_MEM_ATTR_USED_MEM_HIGH, &graphMemoryZero) == CUDA_SUCCESS);
  REQUIRE(cuDeviceSetGraphMemAttribute(device, CU_GRAPH_MEM_ATTR_RESERVED_MEM_HIGH, &graphMemoryZero) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("a shared graph address tracks each allocation node", "[cuda][graph][memory]") {
  auto *const context = createContext();
  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  auto first = memoryNodeParams(4096);
  CUgraphNode firstAlloc = nullptr;
  REQUIRE(cuGraphAddMemAllocNode(&firstAlloc, graph, nullptr, 0, &first) == CUDA_SUCCESS);
  CUgraphNode firstFree = nullptr;
  REQUIRE(cuGraphAddMemFreeNode(&firstFree, graph, &firstAlloc, 1, first.dptr) == CUDA_SUCCESS);
  auto second = memoryNodeParams(4096);
  CUgraphNode secondAlloc = nullptr;
  REQUIRE(cuGraphAddMemAllocNode(&secondAlloc, graph, &firstFree, 1, &second) == CUDA_SUCCESS);
  REQUIRE(second.dptr == first.dptr);
  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, 0) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(cuGraphLaunch(exec, stream) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuMemFree_v2(second.dptr) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(second.dptr) == CUDA_SUCCESS);
  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGraphMemTrim(0) == CUDA_SUCCESS);
  cuuint64_t graphMemoryZero = 0;
  REQUIRE(cuDeviceSetGraphMemAttribute(0, CU_GRAPH_MEM_ATTR_USED_MEM_HIGH, &graphMemoryZero) == CUDA_SUCCESS);
  REQUIRE(cuDeviceSetGraphMemAttribute(0, CU_GRAPH_MEM_ATTR_RESERVED_MEM_HIGH, &graphMemoryZero) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("a captured allocation without a free launches once", "[cuda][graph][capture][memory]") {
  auto *const context = createContext();
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  REQUIRE(cuStreamBeginCapture_v2(stream, CU_STREAM_CAPTURE_MODE_GLOBAL) == CUDA_SUCCESS);
  CUdeviceptr pointer = 0;
  REQUIRE(cuMemAllocAsync(&pointer, 4096, stream) == CUDA_SUCCESS);
  CUgraph graph = nullptr;
  REQUIRE(cuStreamEndCapture(stream, &graph) == CUDA_SUCCESS);
  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(cuGraphLaunch(exec, stream) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuMemFreeAsync(pointer, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);

  REQUIRE(cuStreamBeginCapture_v2(stream, CU_STREAM_CAPTURE_MODE_GLOBAL) == CUDA_SUCCESS);
  REQUIRE(cuMemAllocAsync(&pointer, 4096, stream) == CUDA_SUCCESS);
  graph = nullptr;
  REQUIRE(cuStreamEndCapture(stream, &graph) == CUDA_SUCCESS);
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, CUDA_GRAPH_INSTANTIATE_FLAG_AUTO_FREE_ON_LAUNCH) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(pointer) == CUDA_SUCCESS);
  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGraphMemTrim(0) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

namespace {
struct LaunchGate {
  std::atomic_bool open{false};
};
void CUDA_CB waitAtGate(void *data) {
  const auto &gate = *static_cast<LaunchGate *>(data);
  while (!gate.open)
    std::this_thread::yield();
}
} // namespace

TEST_CASE("a graph allocation outlives its graph handle", "[cuda][graph][memory]") {
  auto *const context = createContext();
  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  auto params = memoryNodeParams(4096);
  CUgraphNode allocNode = nullptr;
  REQUIRE(cuGraphAddMemAllocNode(&allocNode, graph, nullptr, 0, &params) == CUDA_SUCCESS);
  const CUdeviceptr allocated = params.dptr;
  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(allocated) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  const uint32_t written = 0xabcdef01;
  uint32_t read = 0;
  const auto wrote = cuMemcpyHtoD_v2(allocated, &written, sizeof(written));
  const auto readBack = wrote == CUDA_SUCCESS ? cuMemcpyDtoH_v2(&read, allocated, sizeof(read)) : wrote;
  CHECK(wrote == CUDA_SUCCESS);
  CHECK(readBack == CUDA_SUCCESS);
  CHECK(read == written);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(allocated) == CUDA_SUCCESS);
  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGraphMemTrim(0) == CUDA_SUCCESS);
  cuuint64_t graphMemoryZero = 0;
  REQUIRE(cuDeviceSetGraphMemAttribute(0, CU_GRAPH_MEM_ATTR_USED_MEM_HIGH, &graphMemoryZero) == CUDA_SUCCESS);
  REQUIRE(cuDeviceSetGraphMemAttribute(0, CU_GRAPH_MEM_ATTR_RESERVED_MEM_HIGH, &graphMemoryZero) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("a graph allocation is mapped when the graph launches", "[cuda][graph][memory]") {
  auto *const context = createContext();
  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  auto params = memoryNodeParams(4096);
  CUgraphNode allocNode = nullptr;
  REQUIRE(cuGraphAddMemAllocNode(&allocNode, graph, nullptr, 0, &params) == CUDA_SUCCESS);
  const CUdeviceptr allocated = params.dptr;
  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, 0) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  CUstream other = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  REQUIRE(cuStreamCreate(&other, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  LaunchGate gate;
  REQUIRE(cuLaunchHostFunc(stream, waitAtGate, &gate) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  const uint32_t written = 0x12345678;
  uint32_t read = 0;
  const auto wrote = cuMemcpyHtoDAsync_v2(allocated, &written, sizeof(written), other);
  const auto readBack = wrote == CUDA_SUCCESS ? cuMemcpyDtoHAsync_v2(&read, allocated, sizeof(read), other) : wrote;
  const auto synced = readBack == CUDA_SUCCESS ? cuStreamSynchronize(other) : readBack;
  gate.open = true;
  CHECK(wrote == CUDA_SUCCESS);
  CHECK(readBack == CUDA_SUCCESS);
  CHECK(synced == CUDA_SUCCESS);
  CHECK(read == written);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFreeAsync(allocated, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(other) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGraphMemTrim(0) == CUDA_SUCCESS);
  cuuint64_t graphMemoryZero = 0;
  REQUIRE(cuDeviceSetGraphMemAttribute(0, CU_GRAPH_MEM_ATTR_USED_MEM_HIGH, &graphMemoryZero) == CUDA_SUCCESS);
  REQUIRE(cuDeviceSetGraphMemAttribute(0, CU_GRAPH_MEM_ATTR_RESERVED_MEM_HIGH, &graphMemoryZero) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("a graph allocation frees once and only after its launch", "[cuda][graph][memory]") {
  auto *const context = createContext();
  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  auto params = memoryNodeParams(4096);
  CUgraphNode allocNode = nullptr;
  REQUIRE(cuGraphAddMemAllocNode(&allocNode, graph, nullptr, 0, &params) == CUDA_SUCCESS);
  CHECK(cuMemFree_v2(params.dptr) == CUDA_ERROR_INVALID_VALUE);
  CUgraphNode freeNode = nullptr;
  REQUIRE(cuGraphAddMemFreeNode(&freeNode, graph, &allocNode, 1, params.dptr) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGraphMemTrim(0) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("a graph allocation frees once after a launch", "[cuda][graph][memory]") {
  auto *const context = createContext();
  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  auto params = memoryNodeParams(4096);
  CUgraphNode allocNode = nullptr;
  REQUIRE(cuGraphAddMemAllocNode(&allocNode, graph, nullptr, 0, &params) == CUDA_SUCCESS);
  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, 0) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(params.dptr) == CUDA_SUCCESS);
  CHECK(cuMemFree_v2(params.dptr) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGraphMemTrim(0) == CUDA_SUCCESS);
  cuuint64_t graphMemoryZero = 0;
  REQUIRE(cuDeviceSetGraphMemAttribute(0, CU_GRAPH_MEM_ATTR_USED_MEM_HIGH, &graphMemoryZero) == CUDA_SUCCESS);
  REQUIRE(cuDeviceSetGraphMemAttribute(0, CU_GRAPH_MEM_ATTR_RESERVED_MEM_HIGH, &graphMemoryZero) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("a graph memory trim leaves a later launch working", "[cuda][graph][memory]") {
  auto *const context = createContext();
  const auto target = allocate(64);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  auto params = memoryNodeParams(4096);
  CUgraphNode allocNode = nullptr;
  REQUIRE(cuGraphAddMemAllocNode(&allocNode, graph, nullptr, 0, &params) == CUDA_SUCCESS);
  const auto set = fill(params.dptr, 0x5a, 64);
  CUgraphNode setNode = nullptr;
  REQUIRE(cuGraphAddMemsetNode(&setNode, graph, &allocNode, 1, &set, nullptr) == CUDA_SUCCESS);
  const auto copy = copyDevice(params.dptr, target, 64);
  CUgraphNode copyNode = nullptr;
  REQUIRE(cuGraphAddMemcpyNode(&copyNode, graph, &setNode, 1, &copy, nullptr) == CUDA_SUCCESS);
  CUgraphNode freeNode = nullptr;
  REQUIRE(cuGraphAddMemFreeNode(&freeNode, graph, &copyNode, 1, params.dptr) == CUDA_SUCCESS);
  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGraphMemTrim(0) == CUDA_SUCCESS);
  REQUIRE(cuMemsetD8_v2(target, 0, 64) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(readDevice(target, 64) == std::vector<uint8_t>(64, 0x5a));

  CUgraph second = nullptr;
  REQUIRE(cuGraphCreate(&second, 0) == CUDA_SUCCESS);
  auto secondParams = memoryNodeParams(4096);
  CUgraphNode secondAlloc = nullptr;
  REQUIRE(cuGraphAddMemAllocNode(&secondAlloc, second, nullptr, 0, &secondParams) == CUDA_SUCCESS);
  const auto secondSet = fill(secondParams.dptr, 0x33, 64);
  CUgraphNode secondSetNode = nullptr;
  REQUIRE(cuGraphAddMemsetNode(&secondSetNode, second, &secondAlloc, 1, &secondSet, nullptr) == CUDA_SUCCESS);
  const auto secondCopy = copyDevice(secondParams.dptr, target, 64);
  CUgraphNode secondCopyNode = nullptr;
  REQUIRE(cuGraphAddMemcpyNode(&secondCopyNode, second, &secondSetNode, 1, &secondCopy, nullptr) == CUDA_SUCCESS);
  CUgraphNode secondFree = nullptr;
  REQUIRE(cuGraphAddMemFreeNode(&secondFree, second, &secondCopyNode, 1, secondParams.dptr) == CUDA_SUCCESS);
  CUgraphExec secondExec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&secondExec, second, 0) == CUDA_SUCCESS);
  REQUIRE(cuMemsetD8_v2(target, 0, 64) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGraphMemTrim(0) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(secondExec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(readDevice(target, 64) == std::vector<uint8_t>(64, 0x33));

  REQUIRE(cuGraphExecDestroy(secondExec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(second) == CUDA_SUCCESS);
  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(target) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGraphMemTrim(0) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}
TEST_CASE("a graph with memory nodes instantiates once at a time", "[cuda][graph][memory]") {
  auto *const context = createContext();
  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  auto params = memoryNodeParams(4096);
  CUgraphNode allocNode = nullptr;
  REQUIRE(cuGraphAddMemAllocNode(&allocNode, graph, nullptr, 0, &params) == CUDA_SUCCESS);
  CUgraphExec first = nullptr;
  CUgraphExec second = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&first, graph, 0) == CUDA_SUCCESS);
  CHECK(cuGraphInstantiateWithFlags(&second, graph, 0) == CUDA_ERROR_NOT_SUPPORTED);
  REQUIRE(cuGraphExecDestroy(first) == CUDA_SUCCESS);
  REQUIRE(cuGraphInstantiateWithFlags(&second, graph, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphExecDestroy(second) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("driver user objects and node dependencies follow the graph", "[cuda][graph][user-object]") {
  auto *const context = createContext();
  static std::atomic<int> destroyed{0};
  CUuserObject object = nullptr;
  REQUIRE(cuUserObjectCreate(&object, nullptr, [](void *) { ++destroyed; }, 1, CU_USER_OBJECT_NO_DESTRUCTOR_SYNC) == CUDA_SUCCESS);
  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphRetainUserObject(graph, object, 1, CU_GRAPH_USER_OBJECT_MOVE) == CUDA_SUCCESS);
  CUgraphNode parent = nullptr;
  CUgraphNode child = nullptr;
  REQUIRE(cuGraphAddEmptyNode(&parent, graph, nullptr, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphAddEmptyNode(&child, graph, &parent, 1) == CUDA_SUCCESS);
  CUgraphNode found = nullptr;
  CUgraphEdgeData edge{.from_port = 1, .to_port = 1, .type = 1, .reserved = {}};
  size_t count = 1;
  REQUIRE(cuGraphNodeGetDependencies_v2(child, &found, &edge, &count) == CUDA_SUCCESS);
  REQUIRE(count == 1);
  REQUIRE(found == parent);
  REQUIRE(edge.from_port == 0);
  REQUIRE(cuUserObjectRelease(object, 0) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(destroyed.load() == 0);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  for (int attempt = 0; attempt < 200 && destroyed.load() == 0; ++attempt)
    std::this_thread::sleep_for(std::chrono::milliseconds(10));
  REQUIRE(destroyed.load() == 1);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("synchronising or querying during a capture follows the thread capture mode", "[cuda][graph][capture]") {
  auto *const context = createContext();
  CUstream captured = nullptr;
  CUstream other = nullptr;
  CUevent event = nullptr;
  REQUIRE(cuStreamCreate(&captured, 0) == CUDA_SUCCESS);
  REQUIRE(cuStreamCreate(&other, 0) == CUDA_SUCCESS);
  REQUIRE(cuEventCreate(&event, 0) == CUDA_SUCCESS);
  REQUIRE(cuEventRecord(event, other) == CUDA_SUCCESS);
  REQUIRE(cuEventSynchronize(event) == CUDA_SUCCESS);
  struct Call {
    const char *name;
    std::function<CUresult()> run;
    bool touchesCapture;
  };
  const Call calls[] = {
      {.name = "captured stream synchronise", .run = [&] { return cuStreamSynchronize(captured); }, .touchesCapture = true},
      {.name = "captured stream query", .run = [&] { return cuStreamQuery(captured); }, .touchesCapture = true},
      {.name = "context synchronise", .run = [] { return cuCtxSynchronize(); }, .touchesCapture = true},
      {.name = "other stream synchronise", .run = [&] { return cuStreamSynchronize(other); }, .touchesCapture = false},
      {.name = "other stream query", .run = [&] { return cuStreamQuery(other); }, .touchesCapture = false},
      {.name = "per-thread stream synchronise", .run = [] { return cuStreamSynchronize(CU_STREAM_PER_THREAD); }, .touchesCapture = false},
      {.name = "other event query", .run = [&] { return cuEventQuery(event); }, .touchesCapture = false},
  };
  for (const auto mode : {CU_STREAM_CAPTURE_MODE_GLOBAL, CU_STREAM_CAPTURE_MODE_THREAD_LOCAL, CU_STREAM_CAPTURE_MODE_RELAXED}) {
    for (const auto &call : calls) {
      DYNAMIC_SECTION(call.name << " in capture mode " << mode) {
        const bool refused = call.touchesCapture || mode != CU_STREAM_CAPTURE_MODE_RELAXED;
        REQUIRE(cuStreamBeginCapture_v2(captured, mode) == CUDA_SUCCESS);
        CHECK(call.run() == (refused ? CUDA_ERROR_STREAM_CAPTURE_UNSUPPORTED : CUDA_SUCCESS));
        CUgraph graph = nullptr;
        CHECK(cuStreamEndCapture(captured, &graph) == (refused ? CUDA_ERROR_STREAM_CAPTURE_INVALIDATED : CUDA_SUCCESS));
        if (graph) REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
      }
    }
    DYNAMIC_SECTION("captured event query in capture mode " << mode) {
      CUevent recorded = nullptr;
      REQUIRE(cuEventCreate(&recorded, 0) == CUDA_SUCCESS);
      REQUIRE(cuStreamBeginCapture_v2(captured, mode) == CUDA_SUCCESS);
      REQUIRE(cuEventRecord(recorded, captured) == CUDA_SUCCESS);
      CHECK(cuEventQuery(recorded) == CUDA_ERROR_CAPTURED_EVENT);
      CUgraph graph = nullptr;
      CHECK(cuStreamEndCapture(captured, &graph) == CUDA_ERROR_STREAM_CAPTURE_INVALIDATED);
      REQUIRE(cuEventDestroy_v2(recorded) == CUDA_SUCCESS);
    }
  }
  REQUIRE(cuEventDestroy_v2(event) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(other) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(captured) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("graph executables report only the auto free flag", "[cuda][graph][instantiate]") {
  auto *const context = createContext();
  CUgraph graph = nullptr;
  CUgraphNode node = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphAddEmptyNode(&node, graph, nullptr, 0) == CUDA_SUCCESS);
  const auto reported = [](CUgraphExec exec) {
    cuuint64_t flags = 0x5a5a;
    REQUIRE(cuGraphExecGetFlags(exec, &flags) == CUDA_SUCCESS);
    REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
    return flags;
  };
  constexpr cuuint64_t autoFree = CUDA_GRAPH_INSTANTIATE_FLAG_AUTO_FREE_ON_LAUNCH;
  constexpr cuuint64_t upload = CUDA_GRAPH_INSTANTIATE_FLAG_UPLOAD;
  constexpr cuuint64_t priority = CUDA_GRAPH_INSTANTIATE_FLAG_USE_NODE_PRIORITY;
  for (const auto requested : {cuuint64_t{0}, autoFree, priority, autoFree | priority}) {
    CUgraphExec exec = nullptr;
    REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, requested) == CUDA_SUCCESS);
    REQUIRE(reported(exec) == (requested & autoFree));
  }
  for (const auto requested : {upload, upload | autoFree}) {
    CUgraphExec exec = nullptr;
    CUDA_GRAPH_INSTANTIATE_PARAMS params{};
    params.flags = requested;
    REQUIRE(cuGraphInstantiateWithParams(&exec, graph, &params) == CUDA_SUCCESS);
    REQUIRE(reported(exec) == (requested & autoFree));
  }
  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, autoFree) == CUDA_SUCCESS);
  cuuint64_t flags = 0;
  REQUIRE(cuGraphExecGetFlags(exec, nullptr) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuGraphExecGetFlags(nullptr, &flags) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("legacy and null handles report an implicit capture of a blocking stream", "[cuda][graph][capture]") {
  auto *const context = createContext();
  CUstream blocking = nullptr;
  CUstream nonBlocking = nullptr;
  REQUIRE(cuStreamCreate(&blocking, 0) == CUDA_SUCCESS);
  REQUIRE(cuStreamCreate(&nonBlocking, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  CUstreamCaptureStatus status = CU_STREAM_CAPTURE_STATUS_NONE;
  CUgraph graph = nullptr;

  REQUIRE(cuStreamBeginCapture_v2(blocking, CU_STREAM_CAPTURE_MODE_GLOBAL) == CUDA_SUCCESS);
  CHECK(cuStreamIsCapturing(nullptr, &status) == CUDA_ERROR_STREAM_CAPTURE_IMPLICIT);
  CHECK(cuStreamIsCapturing(CU_STREAM_LEGACY, &status) == CUDA_ERROR_STREAM_CAPTURE_IMPLICIT);
  CHECK(cuStreamIsCapturing(CU_STREAM_PER_THREAD, &status) == CUDA_SUCCESS);
  CHECK(status == CU_STREAM_CAPTURE_STATUS_NONE);
  CHECK(cuStreamIsCapturing(blocking, &status) == CUDA_SUCCESS);
  CHECK(status == CU_STREAM_CAPTURE_STATUS_ACTIVE);
  REQUIRE(cuStreamEndCapture(blocking, &graph) == CUDA_SUCCESS);
  CHECK(cuStreamIsCapturing(nullptr, &status) == CUDA_SUCCESS);
  CHECK(status == CU_STREAM_CAPTURE_STATUS_NONE);
  REQUIRE(graph != nullptr);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);

  REQUIRE(cuStreamBeginCapture_v2(nonBlocking, CU_STREAM_CAPTURE_MODE_GLOBAL) == CUDA_SUCCESS);
  CHECK(cuStreamIsCapturing(nullptr, &status) == CUDA_SUCCESS);
  CHECK(status == CU_STREAM_CAPTURE_STATUS_NONE);
  CHECK(cuStreamIsCapturing(CU_STREAM_LEGACY, &status) == CUDA_SUCCESS);
  CHECK(status == CU_STREAM_CAPTURE_STATUS_NONE);
  CHECK(cuStreamIsCapturing(CU_STREAM_PER_THREAD, &status) == CUDA_SUCCESS);
  CHECK(status == CU_STREAM_CAPTURE_STATUS_NONE);
  REQUIRE(cuStreamEndCapture(nonBlocking, &graph) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);

  REQUIRE(cuStreamDestroy_v2(blocking) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(nonBlocking) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("conditional graph nodes run the selected if branch with real handles", "[cuda][graph][conditional]") {
  auto *const context = createContext();
  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0});
  fixture.kernelMetadata(
      16, 2, {{.width = 8, .offset = 0, .kind = 2, .containsPointers = 0}, {.width = 8, .offset = 8, .kind = 2, .containsPointers = 0}});
  auto *const setConditional = loadKernel(SetConditionalKernel, "set_conditional");
  const auto trueCount = allocate(4);
  const auto falseCount = allocate(4);
  const auto otherCount = allocate(4);
  REQUIRE(cuMemsetD8_v2(trueCount, 0, 4) == CUDA_SUCCESS);
  REQUIRE(cuMemsetD8_v2(falseCount, 0, 4) == CUDA_SUCCESS);
  REQUIRE(cuMemsetD8_v2(otherCount, 0, 4) == CUDA_SUCCESS);

  const auto addMark = [&](CUgraph body, CUdeviceptr counter) {
    CUgraphNode node = nullptr;
    const auto set = fill(counter, 1, 1);
    REQUIRE(cuGraphAddMemsetNode(&node, body, nullptr, 0, &set, nullptr) == CUDA_SUCCESS);
    return node;
  };
  const auto resetCounters = [&] {
    REQUIRE(cuMemsetD8_v2(trueCount, 0, 4) == CUDA_SUCCESS);
    REQUIRE(cuMemsetD8_v2(falseCount, 0, 4) == CUDA_SUCCESS);
    REQUIRE(cuMemsetD8_v2(otherCount, 0, 4) == CUDA_SUCCESS);
  };

  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  CUgraphConditionalHandle enabled = 0;
  REQUIRE(cuGraphConditionalHandleCreate(&enabled, graph, context, 1, CU_GRAPH_COND_ASSIGN_DEFAULT) == CUDA_SUCCESS);
  CUgraphNodeParams params{};
  params.type = CU_GRAPH_NODE_TYPE_CONDITIONAL;
  params.conditional.handle = enabled;
  params.conditional.type = CU_GRAPH_COND_TYPE_IF;
  params.conditional.size = 2;
  params.conditional.ctx = context;
  CUgraphNode condition = nullptr;
  REQUIRE(cuGraphAddNode(&condition, graph, nullptr, nullptr, 0, &params) == CUDA_SUCCESS);
  REQUIRE(params.conditional.phGraph_out != nullptr);
  addMark(params.conditional.phGraph_out[0], trueCount);
  addMark(params.conditional.phGraph_out[1], falseCount);

  CUgraphNodeType type = CU_GRAPH_NODE_TYPE_EMPTY;
  REQUIRE(cuGraphNodeGetType(condition, &type) == CUDA_SUCCESS);
  REQUIRE(type == CU_GRAPH_NODE_TYPE_CONDITIONAL);
  CUgraphNodeParams readback{};
  REQUIRE(cuGraphNodeGetParams(condition, &readback) == CUDA_SUCCESS);
  CHECK(readback.type == CU_GRAPH_NODE_TYPE_CONDITIONAL);
  CHECK(readback.conditional.handle == enabled);
  CHECK(readback.conditional.type == CU_GRAPH_COND_TYPE_IF);
  CHECK(readback.conditional.size == 2);
  CHECK(readback.conditional.phGraph_out == params.conditional.phGraph_out);
  CHECK(readback.conditional.ctx == context);

  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  CUgraphExec exec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, 0) == CUDA_SUCCESS);
  for (int launch = 0; launch < 2; ++launch) {
    resetCounters();
    REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
    REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
    CHECK(readUInt(trueCount) == 1);
    CHECK(readUInt(falseCount) == 0);
  }
  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);

  graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphConditionalHandleCreate(&enabled, graph, context, 0, CU_GRAPH_COND_ASSIGN_DEFAULT) == CUDA_SUCCESS);
  params = {};
  params.type = CU_GRAPH_NODE_TYPE_CONDITIONAL;
  params.conditional.handle = enabled;
  params.conditional.type = CU_GRAPH_COND_TYPE_IF;
  params.conditional.size = 2;
  params.conditional.ctx = context;
  condition = nullptr;
  REQUIRE(cuGraphAddNode(&condition, graph, nullptr, nullptr, 0, &params) == CUDA_SUCCESS);
  addMark(params.conditional.phGraph_out[0], trueCount);
  addMark(params.conditional.phGraph_out[1], falseCount);
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, 0) == CUDA_SUCCESS);
  resetCounters();
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(readUInt(trueCount) == 0);
  CHECK(readUInt(falseCount) == 1);
  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);

  graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphConditionalHandleCreate(&enabled, graph, context, 0, 0) == CUDA_SUCCESS);
  auto valueBuffer = allocate(4);
  fixture.expectAllocationArguments({{.alias = 0, .offset = 0}, {.alias = 1, .offset = 0}});
  fixture.writeAllocationArgument(0, 0, {1, 0, 0, 0});
  CUDA_KERNEL_NODE_PARAMS setterParams{};
  void *setterArguments[] = {&enabled, &valueBuffer};
  setterParams.func = setConditional;
  setterParams.gridDimX = 1;
  setterParams.gridDimY = 1;
  setterParams.gridDimZ = 1;
  setterParams.blockDimX = 1;
  setterParams.blockDimY = 1;
  setterParams.blockDimZ = 1;
  setterParams.kernelParams = setterArguments;
  CUgraphNode setter = nullptr;
  REQUIRE(cuGraphAddKernelNode(&setter, graph, nullptr, 0, &setterParams) == CUDA_SUCCESS);
  params = {};
  params.type = CU_GRAPH_NODE_TYPE_CONDITIONAL;
  params.conditional.handle = enabled;
  params.conditional.type = CU_GRAPH_COND_TYPE_IF;
  params.conditional.size = 2;
  params.conditional.ctx = context;
  condition = nullptr;
  REQUIRE(cuGraphAddNode(&condition, graph, &setter, nullptr, 1, &params) == CUDA_SUCCESS);
  addMark(params.conditional.phGraph_out[0], trueCount);
  addMark(params.conditional.phGraph_out[1], falseCount);
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, 0) == CUDA_SUCCESS);
  resetCounters();
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(readUInt(trueCount) == 1);
  CHECK(readUInt(falseCount) == 0);
  fixture.writeAllocationArgument(0, 0, {0, 0, 0, 0});
  resetCounters();
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(readUInt(trueCount) == 0);
  CHECK(readUInt(falseCount) == 1);
  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(valueBuffer) == CUDA_SUCCESS);

  graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphConditionalHandleCreate(&enabled, graph, context, 2, CU_GRAPH_COND_ASSIGN_DEFAULT) == CUDA_SUCCESS);
  params = {};
  params.type = CU_GRAPH_NODE_TYPE_CONDITIONAL;
  params.conditional.handle = enabled;
  params.conditional.type = CU_GRAPH_COND_TYPE_SWITCH;
  params.conditional.size = 3;
  params.conditional.ctx = context;
  condition = nullptr;
  REQUIRE(cuGraphAddNode(&condition, graph, nullptr, nullptr, 0, &params) == CUDA_SUCCESS);
  addMark(params.conditional.phGraph_out[0], trueCount);
  addMark(params.conditional.phGraph_out[1], falseCount);
  addMark(params.conditional.phGraph_out[2], otherCount);
  REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, 0) == CUDA_SUCCESS);
  resetCounters();
  REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(readUInt(trueCount) == 0);
  CHECK(readUInt(falseCount) == 0);
  CHECK(readUInt(otherCount) == 1);
  REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(trueCount) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(falseCount) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(otherCount) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("conditional handle creation and node parameters follow the card", "[cuda][graph][conditional]") {
  auto *const context = createContext();
  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  CUgraphConditionalHandle handle = 0;
  CHECK(cuGraphConditionalHandleCreate(nullptr, graph, context, 0, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuGraphConditionalHandleCreate(&handle, nullptr, context, 0, 0) == CUDA_ERROR_INVALID_VALUE);
  handle = 0;
  CHECK(cuGraphConditionalHandleCreate(&handle, graph, nullptr, 0, 0) == CUDA_ERROR_INVALID_CONTEXT);
  CHECK(handle == 0);
  handle = 0;
  CHECK(cuGraphConditionalHandleCreate(&handle, graph, context, 7, 2) == CUDA_ERROR_INVALID_VALUE);
  CHECK(handle == 0);
  REQUIRE(cuGraphConditionalHandleCreate(&handle, graph, context, 0, 0) == CUDA_SUCCESS);
  CHECK(handle != 0);
  CUgraphConditionalHandle second = 0;
  REQUIRE(cuGraphConditionalHandleCreate(&second, graph, context, 0, CU_GRAPH_COND_ASSIGN_DEFAULT) == CUDA_SUCCESS);
  CHECK(second != 0);
  CHECK(second != handle);

  const auto addConditional = [&](CUgraph target, CUgraphConditionalHandle use, CUgraphNodeParams *out, CUgraphNode *node) {
    CUgraphNodeParams params{};
    params.type = CU_GRAPH_NODE_TYPE_CONDITIONAL;
    params.conditional.handle = use;
    params.conditional.type = CU_GRAPH_COND_TYPE_IF;
    params.conditional.size = 1;
    params.conditional.ctx = context;
    *node = nullptr;
    const auto status = cuGraphAddNode(node, target, nullptr, nullptr, 0, &params);
    if (out) *out = params;
    return status;
  };
  CUgraphNodeParams params{};
  CUgraphNode node = nullptr;
  CHECK(addConditional(graph, 0, &params, &node) == CUDA_ERROR_INVALID_VALUE);
  CHECK(addConditional(graph, 0x12345678, &params, &node) == CUDA_ERROR_INVALID_VALUE);
  params.conditional.ctx = nullptr;
  REQUIRE(cuGraphAddNode(&node, graph, nullptr, nullptr, 0, &params) == CUDA_ERROR_INVALID_CONTEXT);
  params.conditional.ctx = context;
  params.conditional.handle = handle;
  CUgraphNode unnoded = nullptr;
  REQUIRE(cuGraphAddNode(&unnoded, graph, nullptr, nullptr, 0, &params) == CUDA_SUCCESS);
  REQUIRE(cuGraphAddNode(&unnoded, graph, nullptr, nullptr, 0, &params) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuGraphAddNode(&unnoded, graph, nullptr, nullptr, 0, &params) == CUDA_ERROR_INVALID_VALUE);
  params = {};
  params.type = CU_GRAPH_NODE_TYPE_CONDITIONAL;
  params.conditional.handle = second;
  params.conditional.type = CU_GRAPH_COND_TYPE_IF;
  params.conditional.size = 1;
  params.conditional.ctx = context;
  CUgraph provided = nullptr;
  REQUIRE(cuGraphCreate(&provided, 0) == CUDA_SUCCESS);
  CUgraph *providedArray = new CUgraph[1]{provided};
  params.conditional.phGraph_out = providedArray;
  REQUIRE(cuGraphAddNode(&node, graph, nullptr, nullptr, 0, &params) == CUDA_SUCCESS);
  CHECK(params.conditional.phGraph_out != providedArray);
  REQUIRE(params.conditional.phGraph_out != nullptr);
  CHECK(params.conditional.phGraph_out[0] != provided);
  delete[] providedArray;
  REQUIRE(cuGraphDestroy(provided) == CUDA_SUCCESS);

  struct Case {
    CUgraphConditionalNodeType type;
    unsigned size;
    bool valid;
  };
  const Case cases[] = {
      {.type = CU_GRAPH_COND_TYPE_IF, .size = 1, .valid = true},     {.type = CU_GRAPH_COND_TYPE_IF, .size = 2, .valid = true},
      {.type = CU_GRAPH_COND_TYPE_IF, .size = 0, .valid = false},    {.type = CU_GRAPH_COND_TYPE_IF, .size = 3, .valid = false},
      {.type = CU_GRAPH_COND_TYPE_WHILE, .size = 1, .valid = true},  {.type = CU_GRAPH_COND_TYPE_WHILE, .size = 2, .valid = false},
      {.type = CU_GRAPH_COND_TYPE_SWITCH, .size = 1, .valid = true}, {.type = CU_GRAPH_COND_TYPE_SWITCH, .size = 3, .valid = true},
      {.type = CU_GRAPH_COND_TYPE_SWITCH, .size = 0, .valid = false}};
  for (const auto &entry : cases) {
    CUgraphConditionalHandle each = 0;
    REQUIRE(cuGraphConditionalHandleCreate(&each, graph, context, 0, 0) == CUDA_SUCCESS);
    CUgraphNodeParams candidate{};
    candidate.type = CU_GRAPH_NODE_TYPE_CONDITIONAL;
    candidate.conditional.handle = each;
    candidate.conditional.type = entry.type;
    candidate.conditional.size = entry.size;
    candidate.conditional.ctx = context;
    CUgraphNode added = nullptr;
    const auto status = cuGraphAddNode(&added, graph, nullptr, nullptr, 0, &candidate);
    CHECK(status == (entry.valid ? CUDA_SUCCESS : CUDA_ERROR_INVALID_VALUE));
    if (entry.valid) {
      REQUIRE(candidate.conditional.phGraph_out != nullptr);
      for (unsigned index = 0; index < entry.size; ++index)
        CHECK(candidate.conditional.phGraph_out[index] != nullptr);
    }
  }
  {
    CUgraphConditionalHandle each = 0;
    REQUIRE(cuGraphConditionalHandleCreate(&each, graph, context, 0, 0) == CUDA_SUCCESS);
    CUgraphNodeParams candidate{};
    candidate.type = CU_GRAPH_NODE_TYPE_CONDITIONAL;
    candidate.conditional.handle = each;
    candidate.conditional.type = static_cast<CUgraphConditionalNodeType>(99);
    candidate.conditional.size = 1;
    candidate.conditional.ctx = context;
    CUgraphNode added = nullptr;
    CHECK(cuGraphAddNode(&added, graph, nullptr, nullptr, 0, &candidate) == CUDA_ERROR_INVALID_VALUE);
  }
  {
    CUgraph other = nullptr;
    REQUIRE(cuGraphCreate(&other, 0) == CUDA_SUCCESS);
    CUgraphConditionalHandle each = 0;
    REQUIRE(cuGraphConditionalHandleCreate(&each, other, context, 0, 0) == CUDA_SUCCESS);
    CUgraphNodeParams candidate{};
    candidate.type = CU_GRAPH_NODE_TYPE_CONDITIONAL;
    candidate.conditional.handle = each;
    candidate.conditional.type = CU_GRAPH_COND_TYPE_IF;
    candidate.conditional.size = 1;
    candidate.conditional.ctx = context;
    CUgraphNode added = nullptr;
    CHECK(cuGraphAddNode(&added, graph, nullptr, nullptr, 0, &candidate) == CUDA_ERROR_INVALID_VALUE);
    REQUIRE(cuGraphDestroy(other) == CUDA_SUCCESS);
  }

  CUgraph clone = nullptr;
  REQUIRE(cuGraphClone(&clone, graph) == CUDA_ERROR_NOT_SUPPORTED);
  CUgraphExec firstExec = nullptr;
  CUgraphExec secondExec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&firstExec, graph, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphInstantiateWithFlags(&secondExec, graph, 0) == CUDA_ERROR_NOT_SUPPORTED);
  REQUIRE(cuGraphExecDestroy(firstExec) == CUDA_SUCCESS);
  REQUIRE(cuGraphInstantiateWithFlags(&secondExec, graph, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphExecDestroy(secondExec) == CUDA_SUCCESS);

  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  CHECK(cuStreamUpdateCaptureDependencies(stream, &node, nullptr, 1, 0) == CUDA_ERROR_ILLEGAL_STATE);
  REQUIRE(cuStreamBeginCaptureToGraph(stream, graph, nullptr, nullptr, 0, CU_STREAM_CAPTURE_MODE_GLOBAL) == CUDA_SUCCESS);
  CHECK(cuStreamUpdateCaptureDependencies(stream, &node, nullptr, 1, 2) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuStreamUpdateCaptureDependencies(stream, nullptr, nullptr, 1, 1) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuStreamUpdateCaptureDependencies(stream, &node, nullptr, 1, CU_STREAM_SET_CAPTURE_DEPENDENCIES) == CUDA_SUCCESS);
  REQUIRE(cuStreamUpdateCaptureDependencies(stream, nullptr, nullptr, 0, CU_STREAM_SET_CAPTURE_DEPENDENCIES) == CUDA_SUCCESS);
  CUgraph captured = nullptr;
  REQUIRE(cuStreamEndCapture(stream, &captured) == CUDA_SUCCESS);
  CHECK(captured == graph);
  REQUIRE(cuStreamBeginCaptureToGraph(stream, graph, nullptr, nullptr, 0, CU_STREAM_CAPTURE_MODE_GLOBAL) == CUDA_SUCCESS);
  REQUIRE(cuStreamEndCapture(stream, nullptr) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("conditional graph while, defaults and many nodes follow the card", "[cuda][graph][conditional]") {
  auto *const context = createContext();
  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0});
  fixture.kernelMetadata(
      16, 2, {{.width = 8, .offset = 0, .kind = 2, .containsPointers = 0}, {.width = 8, .offset = 8, .kind = 2, .containsPointers = 0}});
  auto *const setConditional = loadKernel(SetConditionalKernel, "set_conditional");
  const auto counter = allocate(4);
  auto valueBuffer = allocate(4);
  REQUIRE(cuMemsetD8_v2(counter, 0, 4) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  fixture.expectAllocationArguments({{.alias = 0, .offset = 0}, {.alias = 1, .offset = 0}});
  fixture.writeAllocationArgument(0, 0, {0, 0, 0, 0});

  CUgraph whileGraph = nullptr;
  REQUIRE(cuGraphCreate(&whileGraph, 0) == CUDA_SUCCESS);
  CUgraphConditionalHandle whileHandle = 0;
  REQUIRE(cuGraphConditionalHandleCreate(&whileHandle, whileGraph, context, 1, CU_GRAPH_COND_ASSIGN_DEFAULT) == CUDA_SUCCESS);
  CUgraphNodeParams whileParams{};
  whileParams.type = CU_GRAPH_NODE_TYPE_CONDITIONAL;
  whileParams.conditional.handle = whileHandle;
  whileParams.conditional.type = CU_GRAPH_COND_TYPE_WHILE;
  whileParams.conditional.size = 1;
  whileParams.conditional.ctx = context;
  CUgraphNode whileNode = nullptr;
  REQUIRE(cuGraphAddNode(&whileNode, whileGraph, nullptr, nullptr, 0, &whileParams) == CUDA_SUCCESS);
  CUgraph body = whileParams.conditional.phGraph_out[0];
  CUDA_KERNEL_NODE_PARAMS setterParams{};
  void *setterArguments[] = {&whileHandle, &valueBuffer};
  setterParams.func = setConditional;
  setterParams.gridDimX = 1;
  setterParams.gridDimY = 1;
  setterParams.gridDimZ = 1;
  setterParams.blockDimX = 1;
  setterParams.blockDimY = 1;
  setterParams.blockDimZ = 1;
  setterParams.kernelParams = setterArguments;
  CUgraphNode setter = nullptr;
  REQUIRE(cuGraphAddKernelNode(&setter, body, nullptr, 0, &setterParams) == CUDA_SUCCESS);
  const auto mark = fill(counter, 1, 1);
  CUgraphNode markNode = nullptr;
  REQUIRE(cuGraphAddMemsetNode(&markNode, body, &setter, 1, &mark, nullptr) == CUDA_SUCCESS);
  CUgraphExec whileExec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&whileExec, whileGraph, 0) == CUDA_SUCCESS);
  for (int launch = 0; launch < 2; ++launch) {
    REQUIRE(cuMemsetD8_v2(counter, 0, 4) == CUDA_SUCCESS);
    REQUIRE(cuGraphLaunch(whileExec, stream) == CUDA_SUCCESS);
    REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
    CHECK(readUInt(counter) == 1);
  }
  REQUIRE(cuGraphExecDestroy(whileExec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(whileGraph) == CUDA_SUCCESS);

  CUgraph ignoredGraph = nullptr;
  REQUIRE(cuGraphCreate(&ignoredGraph, 0) == CUDA_SUCCESS);
  CUgraphConditionalHandle ignoredHandle = 0;
  REQUIRE(cuGraphConditionalHandleCreate(&ignoredHandle, ignoredGraph, context, 1, 0) == CUDA_SUCCESS);
  CUgraphNodeParams ignoredParams{};
  ignoredParams.type = CU_GRAPH_NODE_TYPE_CONDITIONAL;
  ignoredParams.conditional.handle = ignoredHandle;
  ignoredParams.conditional.type = CU_GRAPH_COND_TYPE_IF;
  ignoredParams.conditional.size = 2;
  ignoredParams.conditional.ctx = context;
  CUgraphNode ignoredNode = nullptr;
  REQUIRE(cuGraphAddNode(&ignoredNode, ignoredGraph, nullptr, nullptr, 0, &ignoredParams) == CUDA_SUCCESS);
  const auto trueMark = fill(counter, 1, 1);
  CUgraphNode trueNode = nullptr;
  REQUIRE(cuGraphAddMemsetNode(&trueNode, ignoredParams.conditional.phGraph_out[0], nullptr, 0, &trueMark, nullptr) == CUDA_SUCCESS);
  const auto falseMark = fill(counter, 2, 1);
  CUgraphNode falseNode = nullptr;
  REQUIRE(cuGraphAddMemsetNode(&falseNode, ignoredParams.conditional.phGraph_out[1], nullptr, 0, &falseMark, nullptr) == CUDA_SUCCESS);
  CUgraphExec ignoredExec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&ignoredExec, ignoredGraph, 0) == CUDA_SUCCESS);
  REQUIRE(cuMemsetD8_v2(counter, 0, 4) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(ignoredExec, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(readUInt(counter) == 2);
  REQUIRE(cuGraphExecDestroy(ignoredExec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(ignoredGraph) == CUDA_SUCCESS);

  CUgraph many = nullptr;
  REQUIRE(cuGraphCreate(&many, 0) == CUDA_SUCCESS);
  CUgraphConditionalHandle firstHandle = 0;
  CUgraphConditionalHandle secondHandle = 0;
  REQUIRE(cuGraphConditionalHandleCreate(&firstHandle, many, context, 1, CU_GRAPH_COND_ASSIGN_DEFAULT) == CUDA_SUCCESS);
  REQUIRE(cuGraphConditionalHandleCreate(&secondHandle, many, context, 0, CU_GRAPH_COND_ASSIGN_DEFAULT) == CUDA_SUCCESS);
  CUgraphNodeParams firstParams{};
  firstParams.type = CU_GRAPH_NODE_TYPE_CONDITIONAL;
  firstParams.conditional.handle = firstHandle;
  firstParams.conditional.type = CU_GRAPH_COND_TYPE_IF;
  firstParams.conditional.size = 2;
  firstParams.conditional.ctx = context;
  CUgraphNode firstNode = nullptr;
  REQUIRE(cuGraphAddNode(&firstNode, many, nullptr, nullptr, 0, &firstParams) == CUDA_SUCCESS);
  const auto oneMark = fill(counter, 1, 1);
  const auto twoMark = fill(counter, 2, 1);
  CUgraphNode firstTrue = nullptr;
  CUgraphNode firstFalse = nullptr;
  REQUIRE(cuGraphAddMemsetNode(&firstTrue, firstParams.conditional.phGraph_out[0], nullptr, 0, &oneMark, nullptr) == CUDA_SUCCESS);
  REQUIRE(cuGraphAddMemsetNode(&firstFalse, firstParams.conditional.phGraph_out[1], nullptr, 0, &twoMark, nullptr) == CUDA_SUCCESS);
  CUgraphNodeParams secondParams{};
  secondParams.type = CU_GRAPH_NODE_TYPE_CONDITIONAL;
  secondParams.conditional.handle = secondHandle;
  secondParams.conditional.type = CU_GRAPH_COND_TYPE_IF;
  secondParams.conditional.size = 2;
  secondParams.conditional.ctx = context;
  CUgraphNode secondNode = nullptr;
  REQUIRE(cuGraphAddNode(&secondNode, many, nullptr, nullptr, 0, &secondParams) == CUDA_SUCCESS);
  const auto threeMark = fill(counter, 3, 1);
  const auto fourMark = fill(counter, 4, 1);
  CUgraphNode secondTrue = nullptr;
  CUgraphNode secondFalse = nullptr;
  REQUIRE(cuGraphAddMemsetNode(&secondTrue, secondParams.conditional.phGraph_out[0], nullptr, 0, &threeMark, nullptr) == CUDA_SUCCESS);
  REQUIRE(cuGraphAddMemsetNode(&secondFalse, secondParams.conditional.phGraph_out[1], nullptr, 0, &fourMark, nullptr) == CUDA_SUCCESS);
  CUgraphExec manyExec = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&manyExec, many, 0) == CUDA_SUCCESS);
  for (int launch = 1; launch <= 2; ++launch) {
    REQUIRE(cuMemsetD8_v2(counter, 0, 4) == CUDA_SUCCESS);
    REQUIRE(cuGraphLaunch(manyExec, stream) == CUDA_SUCCESS);
    REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
    CHECK(readUInt(counter) == 4);
  }
  REQUIRE(cuGraphExecDestroy(manyExec) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(many) == CUDA_SUCCESS);

  for (int index = 0; index < 40; ++index) {
    CUgraph graph = nullptr;
    REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
    CUgraphConditionalHandle handle = 0;
    REQUIRE(cuGraphConditionalHandleCreate(&handle, graph, context, static_cast<unsigned>(index % 2), CU_GRAPH_COND_ASSIGN_DEFAULT)
            == CUDA_SUCCESS);
    CUgraphNodeParams params{};
    params.type = CU_GRAPH_NODE_TYPE_CONDITIONAL;
    params.conditional.handle = handle;
    params.conditional.type = CU_GRAPH_COND_TYPE_IF;
    params.conditional.size = 2;
    params.conditional.ctx = context;
    CUgraphNode node = nullptr;
    REQUIRE(cuGraphAddNode(&node, graph, nullptr, nullptr, 0, &params) == CUDA_SUCCESS);
    const auto markOne = fill(counter, 1, 1);
    CUgraphNode markNode = nullptr;
    REQUIRE(cuGraphAddMemsetNode(&markNode, params.conditional.phGraph_out[0], nullptr, 0, &markOne, nullptr) == CUDA_SUCCESS);
    CUgraphExec exec = nullptr;
    REQUIRE(cuGraphInstantiateWithFlags(&exec, graph, 0) == CUDA_SUCCESS);
    REQUIRE(cuMemsetD8_v2(counter, 0, 4) == CUDA_SUCCESS);
    REQUIRE(cuGraphLaunch(exec, stream) == CUDA_SUCCESS);
    REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
    CHECK(readUInt(counter) == static_cast<uint32_t>(index % 2));
    REQUIRE(cuGraphExecDestroy(exec) == CUDA_SUCCESS);
    REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  }

  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(counter) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(valueBuffer) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("destroying a conditional graph invalidates its handles", "[cuda][graph][conditional]") {
  auto *const context = createContext();
  CUgraph graph = nullptr;
  REQUIRE(cuGraphCreate(&graph, 0) == CUDA_SUCCESS);
  CUgraphConditionalHandle handle = 0;
  REQUIRE(cuGraphConditionalHandleCreate(&handle, graph, context, 0, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  CUgraph fresh = nullptr;
  REQUIRE(cuGraphCreate(&fresh, 0) == CUDA_SUCCESS);
  CUgraphNodeParams params{};
  params.type = CU_GRAPH_NODE_TYPE_CONDITIONAL;
  params.conditional.handle = handle;
  params.conditional.type = CU_GRAPH_COND_TYPE_IF;
  params.conditional.size = 1;
  params.conditional.ctx = context;
  CUgraphNode node = nullptr;
  CHECK(cuGraphAddNode(&node, fresh, nullptr, nullptr, 0, &params) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuGraphDestroy(fresh) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}
