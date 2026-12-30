#include <algorithm>
#include <atomic>
#include <chrono>
#include <cstddef>
#include <cstdint>
#include <cstring>
#include <string>
#include <thread>
#include <vector>

#include <catch2/catch_test_macros.hpp>
#include <cuda.h>
#include <cuda_runtime.h>
#ifdef __linux__
  #include <dlfcn.h>
#endif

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
  REQUIRE(cudaSetDeviceFlags(cudaDeviceMapHost | cudaDeviceScheduleSpin) == cudaErrorIncompatibleDriverContext);
  REQUIRE(cuCtxSetCurrent(nullptr) == CUDA_SUCCESS);
  REQUIRE(cudaSetDeviceFlags(cudaDeviceMapHost | cudaDeviceScheduleSpin) == cudaSuccess);
  unsigned flags = 0;
  int active = 0;
  REQUIRE(cuDevicePrimaryCtxGetState(0, &flags, &active) == CUDA_SUCCESS);
  REQUIRE(active == 1);
  REQUIRE(flags == static_cast<unsigned>(CU_CTX_SCHED_SPIN));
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

  cudaArray_t oneDimensional = nullptr;
  REQUIRE(cudaMallocArray(&oneDimensional, &desc, 4, 0) == cudaSuccess);
  REQUIRE(oneDimensional != nullptr);
  REQUIRE(cudaFreeArray(oneDimensional) == cudaSuccess);
  cudaArray_t zero = nullptr;
  REQUIRE(cudaMallocArray(&zero, &desc, 0, 4) == cudaErrorInvalidValue);
  REQUIRE(zero == nullptr);
  REQUIRE(cudaMalloc3DArray(&zero, &desc, make_cudaExtent(0, 4, 1)) == cudaErrorInvalidValue);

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
  REQUIRE(cudaMemcpy2DFromArray(read.data(), 0, destination, 0, 0, width * sizeof(float), 1, cudaMemcpyDeviceToHost) == cudaSuccess);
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

TEST_CASE("3D copies scale array positions and extents by the element size") {
  auto *const context = createContext();
  constexpr size_t width = 8;
  constexpr size_t height = 4;
  for (const unsigned channels : {1U, 4U}) {
    const cudaChannelFormatDesc desc =
        channels == 1 ? cudaCreateChannelDesc<float>() : cudaCreateChannelDesc(32, 32, 32, 32, cudaChannelFormatKindFloat);
    const size_t element = size_t{4} * channels;
    cudaArray_t source = nullptr;
    cudaArray_t destination = nullptr;
    REQUIRE(cudaMallocArray(&source, &desc, width, height) == cudaSuccess);
    REQUIRE(cudaMallocArray(&destination, &desc, width, height) == cudaSuccess);
    std::vector<unsigned char> image(width * height * element);
    for (size_t i = 0; i < image.size(); ++i)
      image[i] = static_cast<unsigned char>(i + 1);
    REQUIRE(cudaMemcpy2DToArray(source, 0, 0, image.data(), width * element, width * element, height, cudaMemcpyHostToDevice)
            == cudaSuccess);

    std::vector<unsigned char> host(width * height * element);
    for (size_t i = 0; i < host.size(); ++i)
      host[i] = static_cast<unsigned char>((i * 7) + 3);
    cudaMemcpy3DParms copy{};
    copy.extent = make_cudaExtent(3, 2, 1);
    copy.kind = cudaMemcpyHostToDevice;
    copy.srcPos = make_cudaPos(2, 0, 0);
    copy.dstPos = make_cudaPos(2, 1, 0);
    copy.srcPtr = make_cudaPitchedPtr(host.data(), width * element, width, height);
    copy.dstArray = destination;
    REQUIRE(cudaMemcpy3D(&copy) == cudaSuccess);
    std::vector<unsigned char> read(width * height * element, 0);
    REQUIRE(cudaMemcpy2DFromArray(read.data(), width * element, destination, 0, 0, width * element, height, cudaMemcpyDeviceToHost)
            == cudaSuccess);
    for (size_t row = 0; row < 2; ++row)
      for (size_t column = 0; column < 3; ++column)
        for (size_t byte = 0; byte < element; ++byte)
          REQUIRE(read[((((1 + row) * width) + 2 + column) * element) + byte] == host[(((row * width) + 2 + column) * element) + byte]);
    for (size_t byte = 0; byte < element; ++byte)
      REQUIRE(read[(((1 * width) + 5) * element) + byte] == 0);

    host.assign(width * height * element, 0);
    copy = {};
    copy.extent = make_cudaExtent(3, 2, 1);
    copy.kind = cudaMemcpyDeviceToHost;
    copy.srcArray = source;
    copy.srcPos = make_cudaPos(1, 1, 0);
    copy.dstPtr = make_cudaPitchedPtr(host.data(), width * element, width, height);
    copy.dstPos = make_cudaPos(2, 0, 0);
    REQUIRE(cudaMemcpy3D(&copy) == cudaSuccess);
    for (size_t row = 0; row < 2; ++row)
      for (size_t column = 0; column < 3; ++column)
        for (size_t byte = 0; byte < element; ++byte)
          REQUIRE(host[(((row * width) + 2 + column) * element) + byte] == image[((((1 + row) * width) + 1 + column) * element) + byte]);

    read.assign(width * height * element, 0);
    copy = {};
    copy.extent = make_cudaExtent(3, 2, 1);
    copy.kind = cudaMemcpyDeviceToDevice;
    copy.srcArray = source;
    copy.srcPos = make_cudaPos(1, 0, 0);
    copy.dstArray = destination;
    copy.dstPos = make_cudaPos(0, 2, 0);
    REQUIRE(cudaMemcpy3D(&copy) == cudaSuccess);
    REQUIRE(cudaMemcpy2DFromArray(read.data(), width * element, destination, 0, 0, width * element, height, cudaMemcpyDeviceToHost)
            == cudaSuccess);
    for (size_t row = 0; row < 2; ++row)
      for (size_t column = 0; column < 3; ++column)
        for (size_t byte = 0; byte < element; ++byte)
          REQUIRE(read[((((2 + row) * width) + column) * element) + byte] == image[(((row * width) + 1 + column) * element) + byte]);
    REQUIRE(cudaFreeArray(source) == cudaSuccess);
    REQUIRE(cudaFreeArray(destination) == cudaSuccess);
  }
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("cudaMemcpyToArray continues in the next row") {
  auto *const context = createContext();
  constexpr size_t width = 8;
  constexpr size_t height = 3;
  const cudaChannelFormatDesc desc = cudaCreateChannelDesc<float>();
  cudaArray_t array = nullptr;
  REQUIRE(cudaMallocArray(&array, &desc, width, height) == cudaSuccess);
  std::vector<float> whole(width * height);
  for (size_t i = 0; i < whole.size(); ++i)
    whole[i] = static_cast<float>(i + 1);
  REQUIRE(cudaMemcpyToArray(array, 0, 0, whole.data(), whole.size() * sizeof(float), cudaMemcpyHostToDevice) == cudaSuccess);
  std::vector<float> read(width * height, -1.0F);
  REQUIRE(cudaMemcpy2DFromArray(read.data(), width * sizeof(float), array, 0, 0, width * sizeof(float), height, cudaMemcpyDeviceToHost)
          == cudaSuccess);
  REQUIRE(read == whole);

  std::vector<float> inside(width * height);
  for (size_t i = 0; i < inside.size(); ++i)
    inside[i] = static_cast<float>(100 + i);
  REQUIRE(cudaMemcpyToArray(array, 2 * sizeof(float), 1, inside.data(), 10 * sizeof(float), cudaMemcpyHostToDevice) == cudaSuccess);
  REQUIRE(cudaMemcpy2DFromArray(read.data(), width * sizeof(float), array, 0, 0, width * sizeof(float), height, cudaMemcpyDeviceToHost)
          == cudaSuccess);
  const std::vector<float> expected{1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 100, 101, 102, 103, 104, 105, 106, 107, 108, 109, 21, 22, 23, 24};
  REQUIRE(read == expected);
  REQUIRE(cudaFreeArray(array) == cudaSuccess);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("2D copies refuse a pitch below the width") {
  auto *const context = createContext();
  void *pitched = nullptr;
  size_t pitch = 0;
  REQUIRE(cudaMallocPitch(&pitched, &pitch, 64, 8) == cudaSuccess);
  REQUIRE(cudaMemcpy2D(pitched, pitch - 1, pitched, pitch, pitch, 2, cudaMemcpyDeviceToDevice) == cudaErrorInvalidPitchValue);
  REQUIRE(cudaMemcpy2D(pitched, pitch, pitched, pitch - 1, pitch, 2, cudaMemcpyDeviceToDevice) == cudaErrorInvalidPitchValue);
  REQUIRE(cudaMemcpy2D(pitched, pitch, pitched, pitch, pitch, 2, cudaMemcpyDeviceToDevice) == cudaSuccess);
  std::vector<float> host(size_t{64} * 8, 1.0F);
  cudaArray_t array = nullptr;
  const cudaChannelFormatDesc desc = cudaCreateChannelDesc<float>();
  REQUIRE(cudaMallocArray(&array, &desc, 8, 4) == cudaSuccess);
  REQUIRE(cudaMemcpy2DToArray(array, 0, 0, host.data(), 8, 16, 2, cudaMemcpyHostToDevice) == cudaErrorInvalidPitchValue);
  REQUIRE(cudaMemcpy2DFromArray(host.data(), 8, array, 0, 0, 16, 2, cudaMemcpyDeviceToHost) == cudaErrorInvalidPitchValue);
  REQUIRE(cudaFreeArray(array) == cudaSuccess);
  REQUIRE(cudaFree(pitched) == cudaSuccess);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("cudaMemcpy3D wants exactly one of array and pointer on each side") {
  auto *const context = createContext();
  const cudaChannelFormatDesc desc = cudaCreateChannelDesc<float>();
  cudaArray_t array = nullptr;
  REQUIRE(cudaMallocArray(&array, &desc, 8, 4) == cudaSuccess);
  void *buffer = nullptr;
  REQUIRE(cudaMalloc(&buffer, 4096) == cudaSuccess);
  std::vector<float> host(1024, 1.0F);
  cudaMemcpy3DParms copy{};
  copy.extent = make_cudaExtent(2, 2, 1);
  copy.kind = cudaMemcpyHostToDevice;
  copy.srcPtr = make_cudaPitchedPtr(host.data(), 32, 8, 4);
  copy.dstArray = array;
  REQUIRE(cudaMemcpy3D(&copy) == cudaSuccess);
  copy.dstPtr = make_cudaPitchedPtr(buffer, 64, 8, 8);
  REQUIRE(cudaMemcpy3D(&copy) == cudaErrorInvalidValue);
  copy.dstArray = nullptr;
  copy.dstPtr.ptr = nullptr;
  REQUIRE(cudaMemcpy3D(&copy) == cudaErrorInvalidValue);
  copy.dstPtr.ptr = buffer;
  copy.srcPtr.ptr = nullptr;
  REQUIRE(cudaMemcpy3D(&copy) == cudaErrorInvalidValue);
  copy.srcArray = array;
  REQUIRE(cudaMemcpy3D(&copy) == cudaSuccess);
  copy.srcArray = nullptr;
  copy.srcPtr = make_cudaPitchedPtr(host.data(), 32, 8, 4);
  copy.dstArray = array;
  copy.dstPtr.ptr = nullptr;
  REQUIRE(cudaMemcpy3D(&copy) == cudaSuccess);
  REQUIRE(cudaFreeArray(array) == cudaSuccess);
  REQUIRE(cudaFree(buffer) == cudaSuccess);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("device attribute queries report a bad device before a bad attribute, as on an RTX 4060 Ti") {
  int count = 0;
  REQUIRE(cudaGetDeviceCount(&count) == cudaSuccess);
  for (const int device : {count, -1, 1000}) {
    CAPTURE(device);
    int value = -7;
    CHECK(cudaDeviceGetAttribute(&value, cudaDevAttrMaxThreadsPerBlock, device) == cudaErrorInvalidDevice);
    CHECK(cudaDeviceGetAttribute(&value, static_cast<cudaDeviceAttr>(0), device) == cudaErrorInvalidDevice);
    CHECK(cudaDeviceGetAttribute(nullptr, cudaDevAttrMaxThreadsPerBlock, device) == cudaErrorInvalidValue);
    CHECK(value == -7);
  }
  int value = -7;
  CHECK(cudaDeviceGetAttribute(&value, static_cast<cudaDeviceAttr>(0), 0) == cudaErrorInvalidValue);
}

TEST_CASE("3D allocation returns a pitched pointer and accepts empty extents") {
  auto *const context = createContext();
  cudaPitchedPtr pitched{};
  REQUIRE(cudaMalloc3D(&pitched, make_cudaExtent(256, 3, 2)) == cudaSuccess);
  REQUIRE(pitched.ptr != nullptr);
  REQUIRE(pitched.pitch >= 256);
  REQUIRE(pitched.xsize == 256);
  REQUIRE(pitched.ysize == 3);
  std::vector<unsigned char> volume(pitched.pitch * 3 * 2, 7);
  REQUIRE(cudaMemcpy(pitched.ptr, volume.data(), volume.size(), cudaMemcpyHostToDevice) == cudaSuccess);
  REQUIRE(cudaFree(pitched.ptr) == cudaSuccess);
  for (const auto extent : {make_cudaExtent(0, 3, 2), make_cudaExtent(64, 0, 2), make_cudaExtent(64, 3, 0)}) {
    cudaPitchedPtr empty{.ptr = volume.data(), .pitch = 1, .xsize = 1, .ysize = 1};
    REQUIRE(cudaMalloc3D(&empty, extent) == cudaSuccess);
    REQUIRE(empty.ptr == nullptr);
    REQUIRE(empty.pitch == 0);
    REQUIRE(empty.xsize == extent.width);
    REQUIRE(empty.ysize == extent.height);
  }
  cudaPitchedPtr oversized{.ptr = volume.data(), .pitch = 1, .xsize = 222, .ysize = 333};
  REQUIRE(cudaMalloc3D(&oversized, make_cudaExtent(MiB, MiB, 64)) == cudaErrorMemoryAllocation);
  REQUIRE(oversized.ptr == nullptr);
  REQUIRE(oversized.xsize == 222);
  REQUIRE(oversized.ysize == 333);
  REQUIRE(cudaMalloc3D(nullptr, make_cudaExtent(1, 1, 1)) == cudaErrorInvalidValue);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("the runtime exchanges the thread capture mode") {
  auto *const context = createContext();
  auto mode = static_cast<cudaStreamCaptureMode>(7);
  REQUIRE(cudaThreadExchangeStreamCaptureMode(&mode) == cudaSuccess);
  REQUIRE(mode == cudaStreamCaptureModeGlobal);
  mode = cudaStreamCaptureModeRelaxed;
  REQUIRE(cudaThreadExchangeStreamCaptureMode(&mode) == cudaSuccess);
  REQUIRE(static_cast<int>(mode) == 7);
  mode = cudaStreamCaptureModeGlobal;
  REQUIRE(cudaThreadExchangeStreamCaptureMode(&mode) == cudaSuccess);
  REQUIRE(mode == cudaStreamCaptureModeRelaxed);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

namespace {

std::atomic<int> destroyed{0};
void countDestroyed(void *) { ++destroyed; }

int settledDestroyed(int expected) {
  for (int attempt = 0; attempt < 200 && destroyed.load() < expected; ++attempt)
    std::this_thread::sleep_for(std::chrono::milliseconds(10));
  return destroyed.load();
}

cudaUserObject_t userObject() {
  cudaUserObject_t object = nullptr;
  REQUIRE(cudaUserObjectCreate(&object, nullptr, countDestroyed, 1, cudaUserObjectNoDestructorSync) == cudaSuccess);
  return object;
}

} // namespace

TEST_CASE("user objects are destroyed once their last reference is gone") {
  auto *const context = createContext();
  cudaUserObject_t object = nullptr;
  REQUIRE(cudaUserObjectCreate(&object, nullptr, countDestroyed, 1, 0) == cudaErrorInvalidValue);
  REQUIRE(cudaUserObjectCreate(&object, nullptr, countDestroyed, 1, 2) == cudaErrorInvalidValue);
  REQUIRE(cudaUserObjectCreate(&object, nullptr, countDestroyed, 0, 1) == cudaErrorInvalidValue);
  REQUIRE(cudaUserObjectCreate(&object, nullptr, nullptr, 1, 1) == cudaErrorInvalidValue);
  REQUIRE(cudaUserObjectCreate(nullptr, nullptr, countDestroyed, 1, 1) == cudaErrorInvalidValue);

  destroyed = 0;
  object = userObject();
  cudaGraph_t graph = nullptr;
  REQUIRE(cudaGraphCreate(&graph, 0) == cudaSuccess);
  REQUIRE(cudaGraphRetainUserObject(nullptr, object, 1, 0) == cudaErrorInvalidValue);
  REQUIRE(cudaGraphRetainUserObject(graph, nullptr, 1, 0) == cudaErrorInvalidValue);
  REQUIRE(cudaGraphRetainUserObject(graph, object, 0, 0) == cudaErrorInvalidValue);
  REQUIRE(cudaGraphRetainUserObject(graph, object, 1, 2) == cudaErrorInvalidValue);
  REQUIRE(cudaUserObjectRelease(object, 0) == cudaErrorInvalidValue);
  REQUIRE(cudaUserObjectRelease(nullptr, 1) == cudaErrorInvalidValue);
  REQUIRE(cudaGraphRetainUserObject(graph, object, 1, cudaGraphUserObjectMove) == cudaSuccess);
  REQUIRE(destroyed.load() == 0);
  REQUIRE(cudaGraphDestroy(graph) == cudaSuccess);
  REQUIRE(settledDestroyed(1) == 1);

  destroyed = 0;
  object = userObject();
  REQUIRE(cudaGraphCreate(&graph, 0) == cudaSuccess);
  REQUIRE(cudaGraphRetainUserObject(graph, object, 1, 0) == cudaSuccess);
  REQUIRE(cudaUserObjectRelease(object, 1) == cudaSuccess);
  cudaGraph_t clone = nullptr;
  REQUIRE(cudaGraphClone(&clone, graph) == cudaSuccess);
  cudaGraphExec_t exec = nullptr;
  REQUIRE(cudaGraphInstantiate(&exec, graph, 0) == cudaSuccess);
  REQUIRE(cudaGraphDestroy(graph) == cudaSuccess);
  REQUIRE(cudaGraphDestroy(clone) == cudaSuccess);
  REQUIRE(destroyed.load() == 0);
  REQUIRE(cudaGraphExecDestroy(exec) == cudaSuccess);
  REQUIRE(settledDestroyed(1) == 1);

  destroyed = 0;
  object = userObject();
  REQUIRE(cudaUserObjectRelease(object, 1) == cudaSuccess);
  REQUIRE(settledDestroyed(1) == 1);

  destroyed = 0;
  object = userObject();
  REQUIRE(cudaGraphCreate(&graph, 0) == cudaSuccess);
  REQUIRE(cudaGraphRetainUserObject(graph, object, 1, cudaGraphUserObjectMove) == cudaSuccess);
  REQUIRE(cudaUserObjectRelease(object, 1) == cudaSuccess);
  REQUIRE(settledDestroyed(1) == 1);
  REQUIRE(cudaGraphDestroy(graph) == cudaSuccess);
  REQUIRE(destroyed.load() == 1);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("node dependencies are reported with empty edge data") {
  auto *const context = createContext();
  cudaGraph_t graph = nullptr;
  REQUIRE(cudaGraphCreate(&graph, 0) == cudaSuccess);
  cudaGraphNode_t first = nullptr;
  cudaGraphNode_t second = nullptr;
  cudaGraphNode_t join = nullptr;
  REQUIRE(cudaGraphAddEmptyNode(&first, graph, nullptr, 0) == cudaSuccess);
  REQUIRE(cudaGraphAddEmptyNode(&second, graph, nullptr, 0) == cudaSuccess);
  const cudaGraphNode_t parents[] = {first, second};
  REQUIRE(cudaGraphAddEmptyNode(&join, graph, parents, 2) == cudaSuccess);

  size_t count = 99;
  REQUIRE(cudaGraphNodeGetDependencies(join, nullptr, nullptr, &count) == cudaSuccess);
  REQUIRE(count == 2);
  auto *const poison = reinterpret_cast<cudaGraphNode_t>(&count);
  std::vector<cudaGraphNode_t> found(4, poison);
  std::vector<cudaGraphEdgeData> edges(4, cudaGraphEdgeData{.from_port = 9, .to_port = 9, .type = 9, .reserved = {}});
  count = 4;
  REQUIRE(cudaGraphNodeGetDependencies(join, found.data(), edges.data(), &count) == cudaSuccess);
  REQUIRE(count == 2);
  REQUIRE(found == std::vector<cudaGraphNode_t>{first, second, nullptr, nullptr});
  REQUIRE(edges[0].from_port == 0);
  REQUIRE(edges[1].type == 0);
  REQUIRE(edges[2].type == 9);
  found.assign(4, poison);
  count = 1;
  REQUIRE(cudaGraphNodeGetDependencies(join, found.data(), nullptr, &count) == cudaSuccess);
  REQUIRE(count == 1);
  REQUIRE(found == std::vector<cudaGraphNode_t>{first, poison, poison, poison});
  count = 0;
  REQUIRE(cudaGraphNodeGetDependencies(join, found.data(), nullptr, &count) == cudaErrorInvalidValue);
  count = 2;
  REQUIRE(cudaGraphNodeGetDependencies(first, found.data(), nullptr, &count) == cudaSuccess);
  REQUIRE(count == 0);
  REQUIRE(found[0] == nullptr);
  REQUIRE(found[1] == nullptr);
  count = 2;
  REQUIRE(cudaGraphNodeGetDependencies(join, found.data(), nullptr, nullptr) == cudaErrorInvalidValue);
  REQUIRE(cudaGraphNodeGetDependencies(nullptr, found.data(), nullptr, &count) == cudaErrorInvalidValue);
  REQUIRE(cudaGraphNodeGetDependencies(join, nullptr, edges.data(), &count) == cudaErrorInvalidValue);
  REQUIRE(cudaGraphDestroy(graph) == cudaSuccess);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("the PCI bus id is truncated and rejected when the buffer is short") {
  auto *const context = createContext();
  char full[32] = {};
  REQUIRE(cudaDeviceGetPCIBusId(full, sizeof(full), 0) == cudaSuccess);
  const std::string id = full;
  REQUIRE(id.size() == 12);
  for (const int length : {1, 5, 12}) {
    char partial[32];
    std::memset(partial, 'Z', sizeof(partial));
    REQUIRE(cudaDeviceGetPCIBusId(partial, length, 0) == cudaErrorInvalidValue);
    REQUIRE(std::string(partial) == id.substr(0, static_cast<size_t>(length) - 1));
  }
  REQUIRE(cudaDeviceGetPCIBusId(full, 13, 0) == cudaSuccess);
  REQUIRE(cudaDeviceGetPCIBusId(full, 0, 0) == cudaErrorInvalidValue);
  REQUIRE(cudaDeviceGetPCIBusId(full, sizeof(full), 9) == cudaErrorInvalidDevice);
  REQUIRE(cudaDeviceGetPCIBusId(nullptr, sizeof(full), 0) == cudaErrorInvalidValue);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("the driver PCI bus id reports a short buffer and an unknown device") {
  auto *const context = createContext();
  char id[32] = {};
  REQUIRE(cuDeviceGetPCIBusId(id, 12, 0) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(std::strlen(id) == 11);
  REQUIRE(cuDeviceGetPCIBusId(id, 13, 0) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGetPCIBusId(id, sizeof(id), 9) == CUDA_ERROR_INVALID_DEVICE);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

#ifdef __linux__
TEST_CASE("cudart 11 and 12 node dependencies take no edge data") {
  auto *const context = createContext();
  cudaGraph_t graph = nullptr;
  REQUIRE(cudaGraphCreate(&graph, 0) == cudaSuccess);
  cudaGraphNode_t parent = nullptr;
  cudaGraphNode_t child = nullptr;
  REQUIRE(cudaGraphAddEmptyNode(&parent, graph, nullptr, 0) == cudaSuccess);
  REQUIRE(cudaGraphAddEmptyNode(&child, graph, &parent, 1) == cudaSuccess);
  using Query = cudaError_t (*)(cudaGraphNode_t, cudaGraphNode_t *, size_t *);
  for (const char *version : {"libcudart.so.11.0", "libcudart.so.12"}) {
    const auto query = reinterpret_cast<Query>(dlvsym(RTLD_DEFAULT, "cudaGraphNodeGetDependencies", version));
    REQUIRE(query != nullptr);
    cudaGraphNode_t found = nullptr;
    size_t count = 1;
    REQUIRE(query(child, &found, &count) == cudaSuccess);
    REQUIRE(count == 1);
    REQUIRE(found == parent);
  }
  REQUIRE(cudaGraphDestroy(graph) == cudaSuccess);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}
#endif

TEST_CASE("runtime conditional handles add nodes and report their parameters") {
  auto *const context = createContext();
  cudaGraph_t graph = nullptr;
  REQUIRE(cudaGraphCreate(&graph, 0) == cudaSuccess);
  cudaGraphConditionalHandle handle = 0;
  CHECK(cudaGraphConditionalHandleCreate(nullptr, graph, 0, 0) == cudaErrorInvalidValue);
  CHECK(cudaGraphConditionalHandleCreate(&handle, nullptr, 0, 0) == cudaErrorInvalidValue);
  handle = 0;
  CHECK(cudaGraphConditionalHandleCreate(&handle, graph, 0, 2) == cudaErrorInvalidValue);
  CHECK(handle == 0);
  REQUIRE(cudaGraphConditionalHandleCreate(&handle, graph, 0, cudaGraphCondAssignDefault) == cudaSuccess);
  CHECK(handle != 0);
  cudaGraphConditionalHandle v2Handle = 0;
  REQUIRE(cudaGraphConditionalHandleCreate_v2(&v2Handle, graph, nullptr, 0, 0) == cudaSuccess);
  CHECK(v2Handle != 0);
  CHECK(v2Handle != handle);

  cudaGraphNodeParams params{};
  params.type = cudaGraphNodeTypeConditional;
  params.conditional.handle = handle;
  params.conditional.type = cudaGraphCondTypeIf;
  params.conditional.size = 2;
  cudaGraphNode_t node = nullptr;
  REQUIRE(cudaGraphAddNode(&node, graph, nullptr, nullptr, 0, &params) == cudaSuccess);
  REQUIRE(params.conditional.phGraph_out != nullptr);
  REQUIRE(params.conditional.phGraph_out[0] != nullptr);
  REQUIRE(params.conditional.phGraph_out[1] != nullptr);
  cudaGraphNodeType type = cudaGraphNodeTypeEmpty;
  REQUIRE(cudaGraphNodeGetType(node, &type) == cudaSuccess);
  CHECK(type == cudaGraphNodeTypeConditional);
  cudaGraphNodeParams readback{};
  REQUIRE(cudaGraphNodeGetParams(node, &readback) == cudaSuccess);
  CHECK(readback.type == cudaGraphNodeTypeConditional);
  CHECK(readback.conditional.handle == handle);
  CHECK(readback.conditional.type == cudaGraphCondTypeIf);
  CHECK(readback.conditional.size == 2);
  CHECK(readback.conditional.phGraph_out == params.conditional.phGraph_out);
  CHECK(readback.conditional.ctx != nullptr);
  size_t childNodes = 99;
  REQUIRE(cuGraphGetNodes(reinterpret_cast<CUgraph>(params.conditional.phGraph_out[0]), nullptr, &childNodes) == CUDA_SUCCESS);
  CHECK(childNodes == 0);

  cudaGraph_t clone = nullptr;
  CHECK(cudaGraphClone(&clone, graph) == cudaErrorNotSupported);
  cudaGraphExec_t first = nullptr;
  cudaGraphExec_t second = nullptr;
  REQUIRE(cudaGraphInstantiateWithFlags(&first, graph, 0) == cudaSuccess);
  CHECK(cudaGraphInstantiateWithFlags(&second, graph, 0) == cudaErrorNotSupported);
  REQUIRE(cudaGraphExecDestroy(first) == cudaSuccess);
  REQUIRE(cudaGraphInstantiateWithFlags(&second, graph, 0) == cudaSuccess);
  REQUIRE(cudaGraphExecDestroy(second) == cudaSuccess);
  REQUIRE(cudaGraphDestroy(graph) == cudaSuccess);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("conditional capture flow keeps parent and child captures separate") {
  auto *const context = createContext();
  void *parentBuffer = nullptr;
  void *childBuffer = nullptr;
  REQUIRE(cudaMalloc(&parentBuffer, 16) == cudaSuccess);
  REQUIRE(cudaMalloc(&childBuffer, 16) == cudaSuccess);
  REQUIRE(cudaMemset(parentBuffer, 0, 16) == cudaSuccess);
  REQUIRE(cudaMemset(childBuffer, 0, 16) == cudaSuccess);
  cudaStream_t parent = nullptr;
  cudaStream_t child = nullptr;
  REQUIRE(cudaStreamCreateWithFlags(&parent, cudaStreamNonBlocking) == cudaSuccess);
  REQUIRE(cudaStreamCreateWithFlags(&child, cudaStreamNonBlocking) == cudaSuccess);

  REQUIRE(cudaStreamBeginCapture(parent, cudaStreamCaptureModeGlobal) == cudaSuccess);
  cudaStreamCaptureStatus status = cudaStreamCaptureStatusNone;
  cudaGraph_t graph = nullptr;
  REQUIRE(cudaStreamGetCaptureInfo(parent, &status, nullptr, &graph) == cudaSuccess);
  CHECK(status == cudaStreamCaptureStatusActive);
  REQUIRE(graph != nullptr);
  cudaGraphConditionalHandle handle = 0;
  REQUIRE(cudaGraphConditionalHandleCreate(&handle, graph, 1, cudaGraphCondAssignDefault) == cudaSuccess);
  REQUIRE(cudaMemsetAsync(parentBuffer, 0x2a, 16, parent) == cudaSuccess);

  const cudaGraphNode_t *dependencies = nullptr;
  const cudaGraphEdgeData *edges = nullptr;
  size_t count = 0;
  REQUIRE(cudaStreamGetCaptureInfo(parent, &status, nullptr, &graph, &dependencies, &edges, &count) == cudaSuccess);
  CHECK(status == cudaStreamCaptureStatusActive);
  CHECK(count == 1);
  REQUIRE(dependencies != nullptr);
  cudaGraphNodeParams params{};
  params.type = cudaGraphNodeTypeConditional;
  params.conditional.handle = handle;
  params.conditional.type = cudaGraphCondTypeIf;
  params.conditional.size = 1;
  cudaGraphNode_t condition = nullptr;
  REQUIRE(cudaGraphAddNode(&condition, graph, dependencies, edges, count, &params) == cudaSuccess);
  REQUIRE(params.conditional.phGraph_out != nullptr);
  cudaGraph_t body = params.conditional.phGraph_out[0];
  REQUIRE(cudaStreamUpdateCaptureDependencies(parent, &condition, nullptr, 1, cudaStreamSetCaptureDependencies) == cudaSuccess);

  REQUIRE(cudaStreamBeginCaptureToGraph(child, body, nullptr, nullptr, 0, cudaStreamCaptureModeGlobal) == cudaSuccess);
  REQUIRE(cudaMemsetAsync(childBuffer, 0x5c, 16, child) == cudaSuccess);
  REQUIRE(cudaStreamEndCapture(child, nullptr) == cudaSuccess);
  cudaStreamCaptureStatus childStatus = cudaStreamCaptureStatusActive;
  REQUIRE(cudaStreamIsCapturing(child, &childStatus) == cudaSuccess);
  CHECK(childStatus == cudaStreamCaptureStatusNone);
  cudaGraph_t captured = nullptr;
  REQUIRE(cudaStreamEndCapture(parent, &captured) == cudaSuccess);
  CHECK(captured == graph);

  size_t parentNodes = 0;
  REQUIRE(cuGraphGetNodes(reinterpret_cast<CUgraph>(graph), nullptr, &parentNodes) == CUDA_SUCCESS);
  CHECK(parentNodes == 2);
  size_t childNodes = 0;
  REQUIRE(cuGraphGetNodes(reinterpret_cast<CUgraph>(body), nullptr, &childNodes) == CUDA_SUCCESS);
  CHECK(childNodes == 1);

  cudaGraphExec_t exec = nullptr;
  REQUIRE(cudaGraphInstantiateWithFlags(&exec, graph, 0) == cudaSuccess);
  cudaStream_t launch = nullptr;
  REQUIRE(cudaStreamCreateWithFlags(&launch, cudaStreamNonBlocking) == cudaSuccess);
  for (int iteration = 0; iteration < 2; ++iteration) {
    REQUIRE(cudaGraphLaunch(exec, launch) == cudaSuccess);
    REQUIRE(cudaStreamSynchronize(launch) == cudaSuccess);
    unsigned char parentBytes[16] = {};
    unsigned char childBytes[16] = {};
    REQUIRE(cudaMemcpy(parentBytes, parentBuffer, 16, cudaMemcpyDeviceToHost) == cudaSuccess);
    REQUIRE(cudaMemcpy(childBytes, childBuffer, 16, cudaMemcpyDeviceToHost) == cudaSuccess);
    for (const unsigned char byte : parentBytes)
      CHECK(byte == 0x2a);
    for (const unsigned char byte : childBytes)
      CHECK(byte == 0x5c);
  }
  REQUIRE(cudaGraphExecDestroy(exec) == cudaSuccess);
  REQUIRE(cudaGraphDestroy(graph) == cudaSuccess);
  REQUIRE(cudaStreamDestroy(parent) == cudaSuccess);
  REQUIRE(cudaStreamDestroy(child) == cudaSuccess);
  REQUIRE(cudaStreamDestroy(launch) == cudaSuccess);
  REQUIRE(cudaFree(parentBuffer) == cudaSuccess);
  REQUIRE(cudaFree(childBuffer) == cudaSuccess);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("runtime capture dependency updates report errors like the card") {
  auto *const context = createContext();
  cudaStream_t stream = nullptr;
  REQUIRE(cudaStreamCreateWithFlags(&stream, cudaStreamNonBlocking) == cudaSuccess);
  cudaGraph_t graph = nullptr;
  REQUIRE(cudaGraphCreate(&graph, 0) == cudaSuccess);
  cudaGraphNode_t node = nullptr;
  REQUIRE(cudaGraphAddEmptyNode(&node, graph, nullptr, 0) == cudaSuccess);
  CHECK(cudaStreamUpdateCaptureDependencies(stream, &node, nullptr, 1, 0) == cudaErrorIllegalState);
  REQUIRE(cudaStreamBeginCaptureToGraph(stream, graph, nullptr, nullptr, 0, cudaStreamCaptureModeGlobal) == cudaSuccess);
  CHECK(cudaStreamUpdateCaptureDependencies(stream, &node, nullptr, 1, 2) == cudaErrorInvalidValue);
  CHECK(cudaStreamUpdateCaptureDependencies(stream, nullptr, nullptr, 1, 1) == cudaErrorInvalidValue);
  REQUIRE(cudaStreamUpdateCaptureDependencies(stream, &node, nullptr, 1, 1) == cudaSuccess);
  cudaGraph_t other = nullptr;
  REQUIRE(cudaGraphCreate(&other, 0) == cudaSuccess);
  cudaGraphNode_t foreign = nullptr;
  REQUIRE(cudaGraphAddEmptyNode(&foreign, other, nullptr, 0) == cudaSuccess);
  CHECK(cudaStreamUpdateCaptureDependencies(stream, &foreign, nullptr, 1, 1) == cudaErrorInvalidValue);
  cudaGraph_t captured = nullptr;
  REQUIRE(cudaStreamEndCapture(stream, &captured) == cudaSuccess);
  CHECK(captured == graph);
  REQUIRE(cudaGraphDestroy(other) == cudaSuccess);
  REQUIRE(cudaGraphDestroy(graph) == cudaSuccess);
  REQUIRE(cudaStreamDestroy(stream) == cudaSuccess);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("runtime stream and event handles keep pointer alignment") {
  auto *const context = createContext();
  cudaStream_t stream = nullptr;
  REQUIRE(cudaStreamCreateWithFlags(&stream, cudaStreamNonBlocking) == cudaSuccess);
  CHECK((reinterpret_cast<uintptr_t>(stream) & 1) == 0);
  cudaEvent_t event = nullptr;
  REQUIRE(cudaEventCreate(&event) == cudaSuccess);
  CHECK((reinterpret_cast<uintptr_t>(event) & 1) == 0);
  REQUIRE(cudaEventDestroy(event) == cudaSuccess);
  REQUIRE(cudaStreamDestroy(stream) == cudaSuccess);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}
