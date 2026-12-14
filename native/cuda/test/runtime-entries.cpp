// Native checks for the CUDA runtime entry points the shim implements on top of the driver.
#include <algorithm>
#include <cstddef>
#include <cstring>
#include <string>
#include <vector>

#include <catch2/catch_test_macros.hpp>
#include <cuda.h>
#include <cuda_runtime.h>

#include <gemstone/test_support.hpp>

#include "../../rpc/test/rpc_fixture.hpp"
#include <environment_keys.hpp>

extern "C" CUresult cuCtxCreate_v2(CUcontext *context, unsigned flags, CUdevice device);

namespace {

gemstone_test::RpcFixture fixture;
const std::string Endpoint = fixture.endpoint();
const gemstone_test::Environment RpcEndpoint(gemstone::environment::RpcEndpoint, Endpoint.c_str());
const gemstone_test::Environment RpcClient(gemstone::environment::RpcClientId, "42");

constexpr size_t MiB = size_t{1} << 20;

CUcontext createContext() {
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  CUcontext context = nullptr;
  REQUIRE(cuCtxCreate_v2(&context, 0, 0) == CUDA_SUCCESS);
  return context;
}

} // namespace

TEST_CASE("device flags reach the primary context") {
  auto *const context = createContext();
  REQUIRE(cudaSetDeviceFlags(cudaDeviceMapHost | cudaDeviceScheduleSpin) == cudaSuccess);
  unsigned flags = 0;
  int active = 0;
  REQUIRE(cuDevicePrimaryCtxGetState(0, &flags, &active) == CUDA_SUCCESS);
  REQUIRE(flags == static_cast<unsigned>(CU_CTX_MAP_HOST | CU_CTX_SCHED_SPIN));
  REQUIRE(cudaSetDeviceFlags(0x80000000U) == cudaErrorInvalidValue);
  REQUIRE(cuDevicePrimaryCtxSetFlags_v2(0, 0) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("memory info reports the device total and follows allocations") {
  auto *const context = createContext();
  size_t freeBefore = 0;
  size_t total = 0;
  REQUIRE(cudaMemGetInfo(&freeBefore, &total) == cudaSuccess);
  REQUIRE(total > 0);
  REQUIRE(freeBefore <= total);
  void *block = nullptr;
  REQUIRE(cudaMalloc(&block, MiB) == cudaSuccess);
  size_t freeAfter = 0;
  size_t totalAfter = 0;
  REQUIRE(cudaMemGetInfo(&freeAfter, &totalAfter) == cudaSuccess);
  REQUIRE(totalAfter == total);
  REQUIRE(freeAfter + MiB <= freeBefore);
  REQUIRE(cudaFree(block) == cudaSuccess);
  size_t freeEnd = 0;
  size_t totalEnd = 0;
  REQUIRE(cudaMemGetInfo(&freeEnd, &totalEnd) == cudaSuccess);
  REQUIRE(freeEnd == freeBefore);
  REQUIRE(totalEnd == total);
  REQUIRE(cudaMemGetInfo(nullptr, &total) == cudaErrorInvalidValue);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("pitched allocation rounds the pitch up to the texture alignment") {
  auto *const context = createContext();
  void *pointer = nullptr;
  size_t pitch = 0;
  REQUIRE(cudaMallocPitch(&pointer, &pitch, 100, 7) == cudaSuccess);
  REQUIRE(pointer != nullptr);
  REQUIRE(pitch >= 100);
  std::vector<unsigned char> rows(pitch * 7);
  for (size_t i = 0; i < rows.size(); ++i)
    rows[i] = static_cast<unsigned char>((i * 31) + 7);
  REQUIRE(cudaMemcpy2D(pointer, pitch, rows.data(), pitch, 100, 7, cudaMemcpyHostToDevice) == cudaSuccess);
  std::vector<unsigned char> read(pitch * 7, 0);
  REQUIRE(cudaMemcpy2D(read.data(), pitch, pointer, pitch, 100, 7, cudaMemcpyDeviceToHost) == cudaSuccess);
  for (size_t y = 0; y < 7; ++y)
    for (size_t x = 0; x < 100; ++x)
      REQUIRE(read[(y * pitch) + x] == rows[(y * pitch) + x]);
  REQUIRE(cudaFree(pointer) == cudaSuccess);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("2D copies move each row by its own pitch") {
  auto *const context = createContext();
  constexpr size_t width = 64;
  constexpr size_t height = 8;
  void *source = nullptr;
  void *destination = nullptr;
  size_t sourcePitch = 0;
  size_t destinationPitch = 0;
  REQUIRE(cudaMallocPitch(&source, &sourcePitch, width, height) == cudaSuccess);
  REQUIRE(cudaMallocPitch(&destination, &destinationPitch, width, height) == cudaSuccess);
  std::vector<unsigned char> host(width * height);
  for (size_t i = 0; i < host.size(); ++i)
    host[i] = static_cast<unsigned char>((i * 7) + 3);
  REQUIRE(cudaMemcpy2D(source, sourcePitch, host.data(), width, width, height, cudaMemcpyHostToDevice) == cudaSuccess);
  REQUIRE(cudaMemcpy2D(destination, destinationPitch, source, sourcePitch, width, height, cudaMemcpyDeviceToDevice) == cudaSuccess);
  std::vector<unsigned char> read(width * height, 0);
  REQUIRE(cudaMemcpy2D(read.data(), width, destination, destinationPitch, width, height, cudaMemcpyDeviceToHost) == cudaSuccess);
  REQUIRE(read == host);

  cudaStream_t stream = nullptr;
  REQUIRE(cudaStreamCreate(&stream) == cudaSuccess);
  std::fill(host.begin(), host.end(), 0x5a);
  REQUIRE(cudaMemcpy2DAsync(source, sourcePitch, host.data(), width, width, height, cudaMemcpyHostToDevice, stream) == cudaSuccess);
  REQUIRE(cudaMemcpy2DAsync(destination, destinationPitch, source, sourcePitch, width, height, cudaMemcpyDeviceToDevice, stream)
          == cudaSuccess);
  REQUIRE(cudaMemcpy2DAsync(read.data(), width, destination, destinationPitch, width, height, cudaMemcpyDeviceToHost, stream)
          == cudaSuccess);
  REQUIRE(cudaStreamSynchronize(stream) == cudaSuccess);
  REQUIRE(read == host);
  REQUIRE(cudaStreamDestroy(stream) == cudaSuccess);
  REQUIRE(cudaFree(source) == cudaSuccess);
  REQUIRE(cudaFree(destination) == cudaSuccess);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("3D copies move a volume") {
  auto *const context = createContext();
  constexpr size_t width = 32;
  constexpr size_t height = 4;
  constexpr size_t depth = 3;
  void *source = nullptr;
  void *destination = nullptr;
  size_t sourcePitch = 0;
  size_t destinationPitch = 0;
  REQUIRE(cudaMallocPitch(&source, &sourcePitch, width, height * depth) == cudaSuccess);
  REQUIRE(cudaMallocPitch(&destination, &destinationPitch, width, height * depth) == cudaSuccess);
  std::vector<unsigned char> host(width * height * depth);
  for (size_t i = 0; i < host.size(); ++i)
    host[i] = static_cast<unsigned char>((i * 13) + 1);
  REQUIRE(cudaMemcpy2D(source, sourcePitch, host.data(), width, width, height * depth, cudaMemcpyHostToDevice) == cudaSuccess);
  cudaMemcpy3DParms params{};
  params.srcPtr = make_cudaPitchedPtr(source, sourcePitch, width, height);
  params.dstPtr = make_cudaPitchedPtr(destination, destinationPitch, width, height);
  params.extent = make_cudaExtent(width, height, depth);
  params.kind = cudaMemcpyDeviceToDevice;
  REQUIRE(cudaMemcpy3D(&params) == cudaSuccess);
  std::vector<unsigned char> read(width * height * depth, 0);
  REQUIRE(cudaMemcpy2D(read.data(), width, destination, destinationPitch, width, height * depth, cudaMemcpyDeviceToHost) == cudaSuccess);
  REQUIRE(read == host);
  REQUIRE(cudaFree(source) == cudaSuccess);
  REQUIRE(cudaFree(destination) == cudaSuccess);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("stream flags report how the stream was created") {
  auto *const context = createContext();
  cudaStream_t blocking = nullptr;
  cudaStream_t nonBlocking = nullptr;
  REQUIRE(cudaStreamCreate(&blocking) == cudaSuccess);
  REQUIRE(cudaStreamCreateWithFlags(&nonBlocking, cudaStreamNonBlocking) == cudaSuccess);
  unsigned flags = 1;
  REQUIRE(cudaStreamGetFlags(blocking, &flags) == cudaSuccess);
  REQUIRE(flags == 0);
  REQUIRE(cudaStreamGetFlags(nonBlocking, &flags) == cudaSuccess);
  REQUIRE(flags == cudaStreamNonBlocking);
  REQUIRE(cudaStreamDestroy(blocking) == cudaSuccess);
  REQUIRE(cudaStreamDestroy(nonBlocking) == cudaSuccess);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("stream callbacks and host functions run in order") {
  auto *const context = createContext();
  cudaStream_t stream = nullptr;
  REQUIRE(cudaStreamCreate(&stream) == cudaSuccess);
  std::vector<int> order;
  REQUIRE(cudaStreamAddCallback(
              stream,
              [](cudaStream_t, cudaError_t status, void *data) {
                REQUIRE(status == cudaSuccess);
                static_cast<std::vector<int> *>(data)->push_back(1);
              },
              &order, 0)
          == cudaSuccess);
  REQUIRE(cudaLaunchHostFunc(stream, [](void *data) { static_cast<std::vector<int> *>(data)->push_back(2); }, &order) == cudaSuccess);
  REQUIRE(cudaStreamSynchronize(stream) == cudaSuccess);
  REQUIRE(order == std::vector<int>{1, 2});
  REQUIRE(cudaStreamDestroy(stream) == cudaSuccess);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("an IPC handle round trip shares the allocation") {
  auto *const context = createContext();
  void *original = nullptr;
  REQUIRE(cudaMalloc(&original, 4096) == cudaSuccess);
  std::vector<unsigned char> written(4096);
  for (size_t i = 0; i < written.size(); ++i)
    written[i] = static_cast<unsigned char>((i * 3) + 1);
  REQUIRE(cudaMemcpy(original, written.data(), written.size(), cudaMemcpyHostToDevice) == cudaSuccess);
  cudaIpcMemHandle_t handle{};
  REQUIRE(cudaIpcGetMemHandle(&handle, original) == cudaSuccess);
  void *imported = nullptr;
  REQUIRE(cudaIpcOpenMemHandle(&imported, handle, cudaIpcMemLazyEnablePeerAccess) == cudaSuccess);
  REQUIRE(imported != nullptr);
  std::vector<unsigned char> read(written.size(), 0);
  REQUIRE(cudaMemcpy(read.data(), imported, read.size(), cudaMemcpyDeviceToHost) == cudaSuccess);
  REQUIRE(read == written);
  REQUIRE(cudaIpcCloseMemHandle(imported) == cudaSuccess);
  REQUIRE(cudaFree(original) == cudaSuccess);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("graph instantiate produces an executable graph") {
  auto *const context = createContext();
  void *buffer = nullptr;
  REQUIRE(cudaMalloc(&buffer, 256) == cudaSuccess);
  cudaGraph_t graph = nullptr;
  REQUIRE(cudaGraphCreate(&graph, 0) == cudaSuccess);
  cudaMemcpy3DParms params{};
  params.srcPtr = make_cudaPitchedPtr(buffer, 256, 256, 1);
  params.dstPtr = make_cudaPitchedPtr(buffer, 256, 256, 1);
  params.extent = make_cudaExtent(256, 1, 1);
  params.kind = cudaMemcpyDeviceToDevice;
  cudaGraphNode_t node = nullptr;
  REQUIRE(cudaGraphAddMemcpyNode(&node, graph, nullptr, 0, &params) == cudaSuccess);
  REQUIRE(node != nullptr);
  cudaGraphExec_t exec = nullptr;
  REQUIRE(cudaGraphInstantiate(&exec, graph, 0) == cudaSuccess);
  REQUIRE(exec != nullptr);
  REQUIRE(cudaGraphExecDestroy(exec) == cudaSuccess);
  REQUIRE(cudaGraphDestroy(graph) == cudaSuccess);
  REQUIRE(cudaFree(buffer) == cudaSuccess);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("memory advise applies to a managed range") {
  auto *const context = createContext();
  void *managed = nullptr;
  REQUIRE(cudaMallocManaged(&managed, 4096, cudaMemAttachGlobal) == cudaSuccess);
  cudaMemLocation location{};
  location.type = cudaMemLocationTypeDevice;
  location.id = 0;
  REQUIRE(cudaMemAdvise(managed, 4096, cudaMemAdviseSetReadMostly, location) == cudaSuccess);
  REQUIRE(cudaMemAdvise(managed, 4096, cudaMemAdviseUnsetReadMostly, location) == cudaSuccess);
  REQUIRE(cudaMemAdvise(nullptr, 4096, cudaMemAdviseSetReadMostly, location) == cudaErrorInvalidValue);
  REQUIRE(cudaFree(managed) == cudaSuccess);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("array copies round trip through the channel descriptor") {
  auto *const context = createContext();
  constexpr size_t width = 16;
  constexpr size_t height = 4;
  const cudaChannelFormatDesc desc = cudaCreateChannelDesc<float>();
  cudaArray_t array = nullptr;
  REQUIRE(cudaMallocArray(&array, &desc, width, height) == cudaSuccess);
  REQUIRE(array != nullptr);
  cudaChannelFormatDesc readDesc{};
  REQUIRE(cudaGetChannelDesc(&readDesc, array) == cudaSuccess);
  REQUIRE(readDesc.x == desc.x);
  REQUIRE(readDesc.y == desc.y);
  REQUIRE(readDesc.f == desc.f);

  std::vector<float> host(width * height);
  for (size_t i = 0; i < host.size(); ++i)
    host[i] = static_cast<float>(i) * 0.5F;
  REQUIRE(cudaMemcpy2DToArray(array, 0, 0, host.data(), width * sizeof(float), width * sizeof(float), height, cudaMemcpyHostToDevice)
          == cudaSuccess);
  std::vector<float> read(width * height, 0);
  REQUIRE(cudaMemcpy2DFromArray(read.data(), width * sizeof(float), array, 0, 0, width * sizeof(float), height, cudaMemcpyDeviceToHost)
          == cudaSuccess);
  REQUIRE(read == host);

  std::fill(host.begin(), host.end(), 2.5F);
  REQUIRE(cudaMemcpyToArray(array, 0, 0, host.data(), width * sizeof(float), cudaMemcpyHostToDevice) == cudaSuccess);
  std::fill(read.begin(), read.end(), 0);
  REQUIRE(cudaMemcpy2DFromArray(read.data(), width * sizeof(float), array, 0, 0, width * sizeof(float), 1, cudaMemcpyDeviceToHost)
          == cudaSuccess);
  for (size_t x = 0; x < width; ++x)
    REQUIRE(read[x] == 2.5F);
  REQUIRE(cudaFreeArray(array) == cudaSuccess);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("mipmapped arrays expose their levels") {
  auto *const context = createContext();
  const cudaChannelFormatDesc desc = cudaCreateChannelDesc<float>();
  cudaMipmappedArray_t mipmapped = nullptr;
  REQUIRE(cudaMallocMipmappedArray(&mipmapped, &desc, make_cudaExtent(16, 8, 1), 2) == cudaSuccess);
  cudaArray_t level0 = nullptr;
  cudaArray_t level1 = nullptr;
  REQUIRE(cudaGetMipmappedArrayLevel(&level0, mipmapped, 0) == cudaSuccess);
  REQUIRE(cudaGetMipmappedArrayLevel(&level1, mipmapped, 1) == cudaSuccess);
  REQUIRE(level0 != nullptr);
  REQUIRE(level1 != nullptr);
  REQUIRE(level0 != level1);
  cudaArray_t missing = nullptr;
  REQUIRE(cudaGetMipmappedArrayLevel(&missing, mipmapped, 2) == cudaErrorInvalidValue);
  REQUIRE(cudaFreeMipmappedArray(mipmapped) == cudaSuccess);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("3D array allocation reports its descriptor") {
  auto *const context = createContext();
  const cudaChannelFormatDesc desc = cudaCreateChannelDesc<float>();
  cudaArray_t array = nullptr;
  REQUIRE(cudaMalloc3DArray(&array, &desc, make_cudaExtent(16, 4, 2)) == cudaSuccess);
  REQUIRE(array != nullptr);
  cudaChannelFormatDesc read{};
  REQUIRE(cudaGetChannelDesc(&read, array) == cudaSuccess);
  REQUIRE(read.x == desc.x);
  REQUIRE(read.f == desc.f);
  REQUIRE(cudaFreeArray(array) == cudaSuccess);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("array to array copies keep the rows") {
  auto *const context = createContext();
  constexpr size_t width = 8;
  constexpr size_t height = 3;
  const cudaChannelFormatDesc desc = cudaCreateChannelDesc<float>();
  cudaArray_t source = nullptr;
  cudaArray_t destination = nullptr;
  REQUIRE(cudaMallocArray(&source, &desc, width, height) == cudaSuccess);
  REQUIRE(cudaMallocArray(&destination, &desc, width, height) == cudaSuccess);
  std::vector<float> host(width * height);
  for (size_t i = 0; i < host.size(); ++i)
    host[i] = static_cast<float>(i) + 0.25F;
  REQUIRE(cudaMemcpy2DToArray(source, 0, 0, host.data(), width * sizeof(float), width * sizeof(float), height, cudaMemcpyHostToDevice)
          == cudaSuccess);
  REQUIRE(cudaMemcpy2DArrayToArray(destination, 0, 0, source, 0, 0, width * sizeof(float), height, cudaMemcpyDeviceToDevice)
          == cudaSuccess);
  std::vector<float> read(width * height, 0);
  REQUIRE(
      cudaMemcpy2DFromArray(read.data(), width * sizeof(float), destination, 0, 0, width * sizeof(float), height, cudaMemcpyDeviceToHost)
      == cudaSuccess);
  REQUIRE(read == host);
  REQUIRE(cudaFreeArray(source) == cudaSuccess);
  REQUIRE(cudaFreeArray(destination) == cudaSuccess);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("prefetch reaches the managed range") {
  auto *const context = createContext();
  void *managed = nullptr;
  REQUIRE(cudaMallocManaged(&managed, 4096, cudaMemAttachGlobal) == cudaSuccess);
  cudaMemLocation device{};
  device.type = cudaMemLocationTypeDevice;
  device.id = 0;
  REQUIRE(cudaMemPrefetchAsync(managed, 4096, device, 0, nullptr) == cudaSuccess);
  cudaMemLocation host{};
  host.type = cudaMemLocationTypeHost;
  host.id = 0;
  REQUIRE(cudaMemPrefetchAsync(managed, 4096, host, 0, nullptr) == cudaSuccess);
  REQUIRE(cudaMemPrefetchAsync(nullptr, 4096, device, 0, nullptr) == cudaErrorInvalidValue);
  void *plain = nullptr;
  REQUIRE(cudaMalloc(&plain, 4096) == cudaSuccess);
  REQUIRE(cudaMemPrefetchAsync(plain, 4096, device, 0, nullptr) == cudaErrorInvalidValue);
  REQUIRE(cudaFree(plain) == cudaSuccess);
  REQUIRE(cudaFree(managed) == cudaSuccess);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}
