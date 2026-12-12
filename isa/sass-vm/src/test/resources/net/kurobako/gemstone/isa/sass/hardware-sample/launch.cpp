#include <cuda.h>

#include <chrono>
#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <fstream>
#include <iterator>
#include <thread>
#include <vector>

// usage: launch <cubin> <kernel> <warps> <trips> <shared bytes> <repeats>
// The kernel takes (unsigned long long *out, unsigned int trips), is launched as <warps> blocks of one warp, and
// writes the end clock, the start clock and the trips to out at 16-byte strides. The output buffer is 16 MiB with the
// kernel pointer at its middle, so wide immediate offsets of the loop body stay mapped. Prints
// "warp <w> repeat <r> end <u32> start <u32> trips <u32>" for every repeat.

static void check(CUresult r, const char *what) {
  if (r != CUDA_SUCCESS) {
    const char *name = nullptr;
    cuGetErrorName(r, &name);
    std::printf("error %s %s\n", what, name ? name : "?");
    std::fflush(stdout);
    std::_Exit(4);
  }
}

int main(int argc, char **argv) {
  if (argc != 7 && argc != 8) return std::fprintf(stderr, "usage\n"), 2;
  std::ifstream file(argv[1], std::ios::binary);
  std::vector<char> image((std::istreambuf_iterator<char>(file)), {});
  const char *kernel = argv[2];
  unsigned warps     = std::atoi(argv[3]);
  unsigned trips     = std::atoi(argv[4]);
  unsigned shared    = std::atoi(argv[5]);
  int repeats        = std::atoi(argv[6]);
  unsigned perBlock  = argc == 8 ? std::atoi(argv[7]) : 1;
  if (perBlock == 0 || warps % perBlock != 0) return std::fprintf(stderr, "warps must divide by warps per block\n"), 2;

  check(cuInit(0), "init");
  CUdevice device;
  check(cuDeviceGet(&device, 0), "device");
  CUcontext context;
  check(cuDevicePrimaryCtxRetain(&context, device), "context");
  check(cuCtxSetCurrent(context), "current");
  CUmodule module;
  check(cuModuleLoadData(&module, image.data()), "load");
  CUfunction function;
  check(cuModuleGetFunction(&function, module, kernel), "function");
  CUstream stream;
  check(cuStreamCreate(&stream, CU_STREAM_DEFAULT), "stream");

  const size_t size = 16u << 20;
  CUdeviceptr buffer;
  check(cuMemAlloc(&buffer, size), "alloc");
  check(cuMemsetD8(buffer, 0, size), "clear");
  CUdeviceptr out = buffer + size / 2;

  if (shared > 48u * 1024u)
    check(cuFuncSetAttribute(function, CU_FUNC_ATTRIBUTE_MAX_DYNAMIC_SHARED_SIZE_BYTES, shared), "shared attribute");
  // The carrier kernel declares its own parameter bank, so give every declared slot a zeroed value: slot 0 is the
  // output pointer and slot 1 the trip count.
  unsigned long long pointer = out;
  unsigned long long count   = trips;
  std::vector<std::vector<unsigned char>> storage(32, std::vector<unsigned char>(256, 0));
  std::memcpy(storage[0].data(), &pointer, sizeof pointer);
  std::memcpy(storage[1].data(), &count, sizeof count);
  std::vector<void *> params(storage.size());
  for (size_t i = 0; i < storage.size(); i++) params[i] = storage[i].data();

  auto wait = [&stream] {
    auto deadline = std::chrono::steady_clock::now() + std::chrono::seconds(10);
    CUresult q;
    while ((q = cuStreamQuery(stream)) == CUDA_ERROR_NOT_READY) {
      if (std::chrono::steady_clock::now() > deadline) {
        std::printf("timeout\n");
        std::fflush(stdout);
        std::_Exit(3);
      }
      std::this_thread::sleep_for(std::chrono::microseconds(50));
    }
    check(q, "run");
  };
  check(cuLaunchKernel(function, warps / perBlock, 1, 1, 32 * perBlock, 1, 1, shared, stream, params.data(), nullptr), "warmup");
  wait();
  for (int repeat = 0; repeat < repeats; repeat++) {
    check(cuMemsetD8(out, 0, warps * 16), "clear out");
    check(cuLaunchKernel(function, warps / perBlock, 1, 1, 32 * perBlock, 1, 1, shared, stream, params.data(), nullptr), "launch");
    wait();
    std::vector<uint32_t> values(warps * 4);
    check(cuMemcpyDtoH(values.data(), out, warps * 16), "read");
    for (unsigned warp = 0; warp < warps; warp++)
      std::printf("warp %u repeat %d end %u start %u trips %u\n", warp, repeat, values[warp * 4],
                  values[warp * 4 + 1], values[warp * 4 + 2]);
  }
  std::fflush(stdout);
  return 0;
}
