#include <algorithm>
#include <array>
#include <chrono>
#include <cstddef>
#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <memory>
#include <stdexcept>
#include <string>
#include <vector>

#include <catch2/catch_test_macros.hpp>
#include <cuda.h>
#include <cuda_runtime_api.h>

#include <gemstone/environment.hpp>
#include <gemstone/platform.hpp>
#include <gemstone/test_support.hpp>

#include "../../rpc/test/queued_lifetime.hpp"
#include <environment_keys.hpp>

namespace {

std::string cudaLibraryPath() {
  const auto configured = gemstone::environment::value(gemstone::environment::TestCudaLibraryFile);
  return configured ? *configured : std::string(GEMSTONE_CUDA_SHIM_LIBRARY);
}

// CUDA 11.8 callers allocate only these leading fields of cudaPointerAttributes.
struct LegacyPointerAttributes {
  cudaMemoryType type;
  int device;
  void *devicePointer;
  void *hostPointer;
};
static_assert(offsetof(cudaPointerAttributes, devicePointer) == offsetof(LegacyPointerAttributes, devicePointer));
static_assert(offsetof(cudaPointerAttributes, hostPointer) == offsetof(LegacyPointerAttributes, hostPointer));
static_assert(sizeof(LegacyPointerAttributes) == 24);

// Standalone native Driver API client; MUnit supplies the emulator endpoint and client identity.
constexpr char Source[] = ".version 8.0\n"
                          ".target sm_90\n"
                          ".address_size 64\n"
                          ".global .align 4 .u32 metadata_probe[4];\n"
                          ".global .align 4 .b8 switch_table[4] = {42, 0, 0, 0};\n"
                          ".visible .entry read_switch(.param .u64 output) {\n"
                          "    .reg .u64 %rd<3>; .reg .u32 %r0;\n"
                          "    ld.param.u64 %rd0, [output];\n"
                          "    mov.b64 %rd1, switch_table;\n"
                          "    griddepcontrol.wait;\n"
                          "    ld.global.nc.b32 %r0, [%rd1];\n"
                          "    griddepcontrol.launch_dependents;\n"
                          "    st.global.u32 [%rd0], %r0;\n"
                          "    ret;\n"
                          "  }\n"
                          ".visible .entry compact(\n"
                          "    .param .u64 descriptors, .param .u64 output, .param .u32 count) {\n"
                          "    .reg .pred %p<4>;\n"
                          "    .reg .u32 %r<12>;\n"
                          "    .reg .u64 %rd<7>;\n"
                          "    mov.u32 %r0, %tid.x;\n"
                          "    setp.ne.u32 %p0, %r0, 0;\n"
                          "    @%p0 ret;\n"
                          "    ld.param.u64 %rd0, [descriptors];\n"
                          "    ld.param.u64 %rd1, [output];\n"
                          "    ld.param.u32 %r1, [count];\n"
                          "    mov.u32 %r2, %ctaid.x;\n"
                          "    mov.u32 %r3, %ntid.x;\n"
                          "    mul.lo.u32 %r4, %r2, %r3;\n"
                          "    add.u32 %r5, %r4, %r3;\n"
                          "    min.u32 %r5, %r5, %r1;\n"
                          "    mul.wide.u32 %rd2, %r2, 8;\n"
                          "    add.u64 %rd2, %rd2, %rd0;\n"
                          "    mov.u32 %r6, 0;\n"
                          "    setp.eq.u32 %p1, %r2, 0;\n"
                          "    @%p1 bra select;\n"
                          "  predecessor:\n"
                          "    ld.acquire.gpu.v2.u32 {%r7, %r6}, [%rd2-8];\n"
                          "    setp.ne.u32 %p1, %r7, 101;\n"
                          "    @%p1 bra predecessor;\n"
                          "  select:\n"
                          "    setp.ge.u32 %p2, %r4, %r5;\n"
                          "    @%p2 bra publish;\n"
                          "    and.b32 %r8, %r4, 1;\n"
                          "    setp.ne.u32 %p3, %r8, 0;\n"
                          "    @%p3 bra next;\n"
                          "    mul.wide.u32 %rd3, %r6, 4;\n"
                          "    add.u64 %rd3, %rd3, %rd1;\n"
                          "    st.global.u32 [%rd3], %r4;\n"
                          "    add.u32 %r6, %r6, 1;\n"
                          "  next:\n"
                          "    add.u32 %r4, %r4, 1;\n"
                          "    bra select;\n"
                          "  publish:\n"
                          "    mov.u32 %r7, 101;\n"
                          "    st.release.gpu.v2.u32 [%rd2], {%r7, %r6};\n"
                          "    ret;\n"
                          "  }\n"
                          ".visible .entry count(.param .u64 output, .param .u32 size, .param .u32 epoch) {\n"
                          ".reg .pred %p; .reg .u32 %r<7>; .reg .u64 %rd<3>;\n"
                          "ld.param.u64 %rd0, [output]; ld.param.u32 %r0, [size]; ld.param.u32 %r6, [epoch];\n"
                          "mov.u32 %r1, %ctaid.x; mov.u32 %r2, %ntid.x; mov.u32 %r3, %tid.x;\n"
                          "mad.lo.u32 %r4, %r1, %r2, %r3;\n"
                          "setp.ge.u32 %p, %r4, %r0; @%p ret;\n"
                          "atom.global.add.u32 %r5, [%rd0], 1;\n"
                          "mul.wide.u32 %rd1, %r4, 4; add.u64 %rd1, %rd1, %rd0;\n"
                          "add.u32 %r4, %r4, %r6; st.global.u32 [%rd1+8], %r4;\n"
                          "ret;\n"
                          "}\n"
                          "\n"
                          ".visible .entry publish(.param .u64 memory) {\n"
                          "    .reg .pred %p<2>;\n"
                          "    .reg .u32 %r<3>;\n"
                          "    .reg .u64 %rd<7>;\n"
                          "    mov.u32 %r0, %tid.x;\n"
                          "    setp.ne.u32 %p0, %r0, 0;\n"
                          "    @%p0 ret;\n"
                          "    ld.param.u64 %rd0, [memory];\n"
                          "    mov.u32 %r1, %ctaid.x;\n"
                          "    setp.ne.u32 %p0, %r1, 0;\n"
                          "    @%p0 bra observe;\n"
                          "    mov.u64 %rd1, 0x1122334455667788;\n"
                          "    mov.u64 %rd2, 0x1020304050607080;\n"
                          "    st.global.v2.u64 [%rd0], {%rd1, %rd2};\n"
                          "    mov.u32 %r2, 1;\n"
                          "    st.release.gpu.u32 [%rd0+16], %r2;\n"
                          "  observe:\n"
                          "    ld.acquire.gpu.u32 %r2, [%rd0+16];\n"
                          "    setp.eq.u32 %p1, %r2, 0;\n"
                          "    @%p1 bra observe;\n"
                          "    ld.global.v2.u64 {%rd3, %rd4}, [%rd0];\n"
                          "    mul.wide.u32 %rd6, %r1, 16;\n"
                          "    add.u64 %rd6, %rd6, %rd0;\n"
                          "    st.global.u64 [%rd6+24], %rd3;\n"
                          "    st.global.u64 [%rd6+32], %rd4;\n"
                          "    ret;\n"
                          "  }\n";

class SharedLibrary {
public:
  explicit SharedLibrary(const char *path) : handle(gemstone::platform::openLibrary(path)) {
    if (!handle) throw std::runtime_error(gemstone::platform::libraryError());
  }

  SharedLibrary(const SharedLibrary &) = delete;
  SharedLibrary &operator=(const SharedLibrary &) = delete;
  ~SharedLibrary() { gemstone::platform::closeLibrary(handle); }

  template <typename Function> Function load(const char *name) const {
    void *symbol = gemstone::platform::librarySymbol(handle, name);
    if (!symbol) throw std::runtime_error(std::string("cannot load ") + name + ": " + gemstone::platform::libraryError());
    return reinterpret_cast<Function>(symbol);
  }

private:
  gemstone::platform::Library handle;
};

void check(CUresult status) {
  CAPTURE(status);
  REQUIRE((status == CUDA_SUCCESS));
}

CUdeviceptr devicePointer(const void *pointer) { return reinterpret_cast<CUdeviceptr>(pointer); }

void run() {
  const SharedLibrary library{cudaLibraryPath().c_str()};
  const auto init = library.load<CUresult (*)(unsigned)>("cuInit");
  const auto primaryContextRetain = library.load<CUresult (*)(CUcontext *, CUdevice)>("cuDevicePrimaryCtxRetain");
  const auto primaryContextRelease = library.load<CUresult (*)(CUdevice)>("cuDevicePrimaryCtxRelease");
  const auto contextCreate = library.load<CUresult (*)(CUcontext *, unsigned, CUdevice)>("cuCtxCreate_v2");
  const auto contextDestroy = library.load<CUresult (*)(CUcontext)>("cuCtxDestroy_v2");
  const auto contextSetCurrent = library.load<CUresult (*)(CUcontext)>("cuCtxSetCurrent");
  const auto contextGetCurrent = library.load<CUresult (*)(CUcontext *)>("cuCtxGetCurrent");
  const auto moduleLoadData = library.load<CUresult (*)(CUmodule *, const void *)>("cuModuleLoadData");
  const auto moduleGetFunction = library.load<CUresult (*)(CUfunction *, CUmodule, const char *)>("cuModuleGetFunction");
  const auto moduleUnload = library.load<CUresult (*)(CUmodule)>("cuModuleUnload");
  const auto moduleGetGlobal = library.load<CUresult (*)(CUdeviceptr *, size_t *, CUmodule, const char *)>("cuModuleGetGlobal_v2");
  const auto memoryAllocate = library.load<CUresult (*)(CUdeviceptr *, size_t)>("cuMemAlloc_v2");
  const auto memoryFree = library.load<CUresult (*)(CUdeviceptr)>("cuMemFree_v2");
  const auto pointerGetAttribute = library.load<CUresult (*)(void *, CUpointer_attribute, CUdeviceptr)>("cuPointerGetAttribute");
  const auto pointerGetAttributes =
      library.load<CUresult (*)(unsigned, CUpointer_attribute *, void **, CUdeviceptr)>("cuPointerGetAttributes");
  const auto managedAllocate = library.load<CUresult (*)(CUdeviceptr *, size_t, unsigned)>("cuMemAllocManaged");
  const auto hostAllocate = library.load<CUresult (*)(void **, size_t, unsigned)>("cuMemHostAlloc");
  const auto hostFree = library.load<CUresult (*)(void *)>("cuMemFreeHost");
  const auto copyHostToDevice = library.load<CUresult (*)(CUdeviceptr, const void *, size_t)>("cuMemcpyHtoD_v2");
  const auto copyDeviceToHost = library.load<CUresult (*)(void *, CUdeviceptr, size_t)>("cuMemcpyDtoH_v2");
  const auto copy = library.load<CUresult (*)(CUdeviceptr, CUdeviceptr, size_t)>("cuMemcpy");
  const auto copyAsync = library.load<CUresult (*)(CUdeviceptr, CUdeviceptr, size_t, CUstream)>("cuMemcpyAsync");
  const auto launch =
      library
          .load<CUresult (*)(CUfunction, unsigned, unsigned, unsigned, unsigned, unsigned, unsigned, unsigned, CUstream, void **, void **)>(
              "cuLaunchKernel");

  check(init(0));
  CUcontext primary = nullptr;
  check(primaryContextRetain(&primary, 0));
  CUdeviceptr primaryMemory = 0;
  check(memoryAllocate(&primaryMemory, sizeof(uint32_t)));
  check(memoryFree(primaryMemory));
  check(primaryContextRelease(0));
  CUcontext context = nullptr;
  CUmodule module = nullptr;
  CUfunction compact = nullptr;
  CUfunction count = nullptr;
  CUfunction publish = nullptr;
  CUfunction readSwitch = nullptr;
  check(contextCreate(&context, 0, 0));
  check(moduleLoadData(&module, Source));
  check(moduleGetFunction(&compact, module, "compact"));
  check(moduleGetFunction(&count, module, "count"));
  check(moduleGetFunction(&publish, module, "publish"));
  check(moduleGetFunction(&readSwitch, module, "read_switch"));
  const auto kernelSetAttribute = library.load<CUresult (*)(CUfunction_attribute, int, CUkernel, CUdevice)>("cuKernelSetAttribute");
  const auto kernelGetAttribute = library.load<CUresult (*)(int *, CUfunction_attribute, CUkernel, CUdevice)>("cuKernelGetAttribute");
  check(kernelSetAttribute(CU_FUNC_ATTRIBUTE_MAX_DYNAMIC_SHARED_SIZE_BYTES, 1024, reinterpret_cast<CUkernel>(publish), 0));
  int maximumThreads = 0;
  check(kernelGetAttribute(&maximumThreads, CU_FUNC_ATTRIBUTE_MAX_THREADS_PER_BLOCK, reinterpret_cast<CUkernel>(publish), 0));
  REQUIRE((maximumThreads > 0));
  REQUIRE((kernelSetAttribute(CU_FUNC_ATTRIBUTE_MAX_DYNAMIC_SHARED_SIZE_BYTES, 1024, reinterpret_cast<CUkernel>(publish), 1)
           == CUDA_ERROR_INVALID_DEVICE));
  REQUIRE((kernelSetAttribute(CU_FUNC_ATTRIBUTE_MAX_DYNAMIC_SHARED_SIZE_BYTES, 1024, nullptr, 0) == CUDA_ERROR_INVALID_VALUE));
  CUdeviceptr memory = 0;
  std::array<uint32_t, 1024> host{};
  check(memoryAllocate(&memory, sizeof(host)));
  std::array<void *, 1> switchArguments{&memory};
  check(launch(readSwitch, 1, 1, 1, 1, 1, 1, 0, nullptr, switchArguments.data(), nullptr));
  uint32_t switchValue = 0;
  check(copyDeviceToHost(&switchValue, memory, sizeof(switchValue)));
  REQUIRE((switchValue == 42));
  const auto runtimePointerAttributes = library.load<cudaError_t (*)(void *, const void *)>("cudaPointerGetAttributes");
  cudaPointerAttributes runtimeAttributes{};
  REQUIRE((runtimePointerAttributes(nullptr, reinterpret_cast<const void *>(memory)) == cudaErrorInvalidValue));
  REQUIRE((runtimePointerAttributes(&runtimeAttributes, reinterpret_cast<const void *>(memory)) == cudaSuccess));
  REQUIRE((runtimeAttributes.type == cudaMemoryTypeDevice));
  REQUIRE((runtimeAttributes.device == 0));
  REQUIRE((runtimeAttributes.devicePointer == reinterpret_cast<void *>(memory)));
  REQUIRE((runtimeAttributes.hostPointer == nullptr));
  struct GuardedLegacyAttributes {
    LegacyPointerAttributes value{};
    uint64_t guard = 0x7a6b5c4d3e2f1908;
  } guardedLegacyAttributes;
  REQUIRE((runtimePointerAttributes(&guardedLegacyAttributes.value, reinterpret_cast<const void *>(memory)) == cudaSuccess));
  REQUIRE((guardedLegacyAttributes.value.type == cudaMemoryTypeDevice));
  REQUIRE((guardedLegacyAttributes.guard == 0x7a6b5c4d3e2f1908));
  std::array<std::byte, 64> ordinaryHeap{};
  const std::array<const void *, 3> unregisteredPointers{host.data(), ordinaryHeap.data(), nullptr};
  for (const void *pointer : unregisteredPointers) {
    runtimeAttributes = {};
    REQUIRE((runtimePointerAttributes(&runtimeAttributes, pointer) == cudaSuccess));
    REQUIRE((runtimeAttributes.type == cudaMemoryTypeUnregistered));
    REQUIRE((runtimeAttributes.device == -1));
    REQUIRE((runtimeAttributes.devicePointer == nullptr));
    REQUIRE((runtimeAttributes.hostPointer == pointer));
  }
  unsigned memoryType = 99;
  unsigned managed = 99;
  CUdeviceptr pointerValue = 0;
  size_t rangeSize = 0;
  uint64_t bufferId = 0;
  const std::array unregistered{devicePointer(host.data()), devicePointer(ordinaryHeap.data()), CUdeviceptr{0}};
  for (const auto pointer : unregistered) {
    REQUIRE((pointerGetAttribute(&memoryType, CU_POINTER_ATTRIBUTE_MEMORY_TYPE, pointer) == CUDA_ERROR_INVALID_VALUE));
    std::array attributes{CU_POINTER_ATTRIBUTE_MEMORY_TYPE, CU_POINTER_ATTRIBUTE_DEVICE_POINTER, CU_POINTER_ATTRIBUTE_IS_MANAGED};
    std::array<void *, 3> values{&memoryType, &pointerValue, &managed};
    memoryType = managed = 99;
    pointerValue = 99;
    check(pointerGetAttributes(attributes.size(), attributes.data(), values.data(), pointer));
    REQUIRE((memoryType == 0 && pointerValue == 0 && managed == 0));
  }
  check(pointerGetAttribute(&memoryType, CU_POINTER_ATTRIBUTE_MEMORY_TYPE, memory + 4));
  REQUIRE((memoryType == CU_MEMORYTYPE_DEVICE));
  runtimeAttributes = {};
  REQUIRE((runtimePointerAttributes(&runtimeAttributes, reinterpret_cast<const void *>(memory + 4)) == cudaSuccess));
  REQUIRE((runtimeAttributes.type == cudaMemoryTypeDevice));
  REQUIRE((runtimeAttributes.devicePointer == reinterpret_cast<void *>(memory + 4)));
  REQUIRE((runtimeAttributes.hostPointer == nullptr));
  check(pointerGetAttribute(&pointerValue, CU_POINTER_ATTRIBUTE_RANGE_START_ADDR, memory + 4));
  REQUIRE((pointerValue == memory));
  check(pointerGetAttribute(&rangeSize, CU_POINTER_ATTRIBUTE_RANGE_SIZE, memory + 4));
  REQUIRE((rangeSize == sizeof(host)));
  check(pointerGetAttribute(&bufferId, CU_POINTER_ATTRIBUTE_BUFFER_ID, memory));
  REQUIRE((bufferId != 0));
  REQUIRE((pointerGetAttribute(&pointerValue, CU_POINTER_ATTRIBUTE_HOST_POINTER, memory) == CUDA_ERROR_INVALID_VALUE));
  uint32_t sample = 0x12345678;
  uint32_t copied = 0;
  check(copy(memory + 4, devicePointer(&sample), sizeof(sample)));
  check(copyAsync(devicePointer(&copied), memory + 4, sizeof(copied), nullptr));
  check(library.load<CUresult (*)()>("cuCtxSynchronize")());
  REQUIRE((copied == sample));
  CUdeviceptr unified = 0;
  check(managedAllocate(&unified, 64, CU_MEM_ATTACH_GLOBAL));
  runtimeAttributes = {};
  REQUIRE((runtimePointerAttributes(&runtimeAttributes, reinterpret_cast<const void *>(unified + 8)) == cudaSuccess));
  REQUIRE((runtimeAttributes.type == cudaMemoryTypeManaged));
  REQUIRE((runtimeAttributes.devicePointer == reinterpret_cast<void *>(unified + 8)));
  REQUIRE((runtimeAttributes.hostPointer == reinterpret_cast<void *>(unified + 8)));
  check(pointerGetAttribute(&managed, CU_POINTER_ATTRIBUTE_IS_MANAGED, unified + 8));
  REQUIRE((managed == 1));
  check(pointerGetAttribute(&pointerValue, CU_POINTER_ATTRIBUTE_HOST_POINTER, unified + 8));
  REQUIRE((pointerValue == unified + 8));
  copied = 0;
  check(copy(unified + 8, devicePointer(&sample), sizeof(sample)));
  check(copy(devicePointer(&copied), unified + 8, sizeof(copied)));
  REQUIRE((copied == sample));
  check(memoryFree(unified));
  REQUIRE((pointerGetAttribute(&managed, CU_POINTER_ATTRIBUTE_IS_MANAGED, unified) == CUDA_ERROR_INVALID_VALUE));
  void *pinned = nullptr;
  check(hostAllocate(&pinned, 64, 0));
  runtimeAttributes = {};
  REQUIRE((runtimePointerAttributes(&runtimeAttributes, pinned) == cudaSuccess));
  REQUIRE((runtimeAttributes.type == cudaMemoryTypeHost));
  REQUIRE((runtimeAttributes.device == 0));
  REQUIRE((runtimeAttributes.devicePointer == pinned));
  REQUIRE((runtimeAttributes.hostPointer == pinned));
  check(pointerGetAttribute(&memoryType, CU_POINTER_ATTRIBUTE_MEMORY_TYPE, devicePointer(pinned)));
  REQUIRE((memoryType == CU_MEMORYTYPE_HOST));
  check(pointerGetAttribute(&managed, CU_POINTER_ATTRIBUTE_IS_MANAGED, devicePointer(pinned)));
  REQUIRE((managed == 0));
  check(hostFree(pinned));
  REQUIRE((pointerGetAttribute(&memoryType, CU_POINTER_ATTRIBUTE_MEMORY_TYPE, devicePointer(pinned)) == CUDA_ERROR_INVALID_VALUE));
  CUcontext allocationContext = nullptr;
  CUcontext otherContext = nullptr;
  check(contextCreate(&otherContext, 0, 0));
  REQUIRE((otherContext != context));
  CUdeviceptr otherMemory = 0;
  check(memoryAllocate(&otherMemory, sizeof(uint32_t)));
  const uint32_t otherValue = 99;
  check(copyHostToDevice(otherMemory, &otherValue, sizeof(otherValue)));
  check(pointerGetAttribute(&allocationContext, CU_POINTER_ATTRIBUTE_CONTEXT, memory));
  REQUIRE((allocationContext == context));
  check(contextDestroy(otherContext));
  REQUIRE((copyHostToDevice(otherMemory, &otherValue, sizeof(otherValue)) != CUDA_SUCCESS));
  for (CUcontext current = context; current;) {
    check(contextSetCurrent(nullptr));
    check(contextGetCurrent(&current));
  }
  REQUIRE((pointerGetAttribute(&pointerValue, CU_POINTER_ATTRIBUTE_DEVICE_POINTER, memory) == CUDA_ERROR_INVALID_CONTEXT));
  check(pointerGetAttribute(&allocationContext, CU_POINTER_ATTRIBUTE_CONTEXT, memory));
  REQUIRE((allocationContext == context));
  check(contextSetCurrent(context));
  CUdeviceptr global = 0;
  size_t globalSize = 0;
  check(moduleGetGlobal(&global, &globalSize, module, "metadata_probe"));
  REQUIRE((globalSize == 16));
  check(pointerGetAttribute(&rangeSize, CU_POINTER_ATTRIBUTE_RANGE_SIZE, global + 4));
  REQUIRE((rangeSize == 16));
  constexpr std::array groups{1U, 2U, 3U, 5U, 9U};
  constexpr std::array widths{31U, 32U, 33U, 64U, 65U};
  unsigned launches = 0;
  std::array<void *, 1> streamProbeArguments{&memory};
  check(launch(publish, 1, 1, 1, 1, 1, 1, 0, reinterpret_cast<CUstream>(uintptr_t{1}), streamProbeArguments.data(), nullptr));
  for (const unsigned groupCount : groups) {
    for (const unsigned width : widths) {
      unsigned n = (groupCount * width) - (width / 2);
      for (unsigned repeat = 0; repeat < 2; ++repeat) {
        host.fill(0);
        check(copyHostToDevice(memory, host.data(), sizeof(host)));
        std::array<void *, 1> publicationArguments{&memory};
        check(launch(publish, groupCount, 1, 1, width, 1, 1, 0, nullptr, publicationArguments.data(), nullptr));
        ++launches;
        check(copyDeviceToHost(host.data(), memory, sizeof(host)));
        for (unsigned block = 0; block < groupCount; ++block) {
          const uint64_t first = host[6 + (block * 4)] | (static_cast<uint64_t>(host[7 + (block * 4)]) << 32);
          const uint64_t second = host[8 + (block * 4)] | (static_cast<uint64_t>(host[9 + (block * 4)]) << 32);
          REQUIRE((first == uint64_t{0x1122334455667788}));
          REQUIRE((second == uint64_t{0x1020304050607080}));
        }
        host.fill(0);
        check(copyHostToDevice(memory, host.data(), sizeof(host)));
        CUdeviceptr output = memory + (static_cast<CUdeviceptr>(groupCount) * 8);
        std::array<void *, 3> arguments{&memory, &output, &n};
        check(launch(compact, groupCount, 1, 1, width, 1, 1, 0, nullptr, arguments.data(), nullptr));
        ++launches;
        check(copyDeviceToHost(host.data(), memory, sizeof(host)));
        CAPTURE(groupCount, width, repeat, n, host[0], host[1]);
        REQUIRE((host[(2 * groupCount) - 1] == (n + 1) / 2));
        for (unsigned block = 0; block < groupCount; ++block) {
          unsigned end = (block + 1) * width;
          end = std::min(end, n);
          REQUIRE((host[2 * static_cast<size_t>(block)] == 101));
          REQUIRE((host[(2 * block) + 1] == (end + 1) / 2));
        }
        for (unsigned i = 0; i < (n + 1) / 2; ++i)
          REQUIRE((host[(2 * groupCount) + i] == 2 * i));
      }
      host.fill(0);
      check(copyHostToDevice(memory, host.data(), sizeof(host)));
      for (unsigned repeat = 1; repeat <= 2; ++repeat) {
        unsigned epoch = repeat * 1000;
        std::array<void *, 3> arguments{&memory, &n, &epoch};
        check(launch(count, groupCount, 1, 1, width, 1, 1, 0, nullptr, arguments.data(), nullptr));
        ++launches;
        check(copyDeviceToHost(host.data(), memory, sizeof(host)));
        REQUIRE((host[0] == repeat * n));
        for (unsigned i = 0; i < n; ++i)
          REQUIRE((host[2 + i] == epoch + i));
      }
    }
  }
  check(memoryFree(memory));
  REQUIRE((pointerGetAttribute(&memoryType, CU_POINTER_ATTRIBUTE_MEMORY_TYPE, memory) == CUDA_ERROR_INVALID_VALUE));
  check(moduleUnload(module));
  REQUIRE((pointerGetAttribute(&memoryType, CU_POINTER_ATTRIBUTE_MEMORY_TYPE, global) == CUDA_ERROR_INVALID_VALUE));
  check(memoryAllocate(&memory, 32));
  uint64_t newId = 0;
  check(pointerGetAttribute(&newId, CU_POINTER_ATTRIBUTE_BUFFER_ID, memory));
  REQUIRE((newId != bufferId));
  check(contextDestroy(context));
  REQUIRE((pointerGetAttribute(&memoryType, CU_POINTER_ATTRIBUTE_MEMORY_TYPE, memory) == CUDA_ERROR_INVALID_VALUE));
  std::printf("CUDA cross-workgroup: %u checked launches, groups 1/2/3/5/9, lanes 31/32/33/64/65\n", launches);
}

void runStreamCallbacks() {
  // Synchronisation publishes callback effects to the calling thread.
  const SharedLibrary library{cudaLibraryPath().c_str()};
  const auto init = library.load<CUresult (*)(unsigned)>("cuInit");
  const auto contextCreate = library.load<CUresult (*)(CUcontext *, unsigned, CUdevice)>("cuCtxCreate_v2");
  const auto contextDestroy = library.load<CUresult (*)(CUcontext)>("cuCtxDestroy_v2");
  const auto streamCreate = library.load<CUresult (*)(CUstream *, unsigned)>("cuStreamCreate");
  const auto streamDestroy = library.load<CUresult (*)(CUstream)>("cuStreamDestroy_v2");
  const auto streamSynchronise = library.load<CUresult (*)(CUstream)>("cuStreamSynchronize");
  const auto streamAddCallback = library.load<CUresult (*)(CUstream, CUstreamCallback, void *, unsigned)>("cuStreamAddCallback");

  check(init(0));
  CUcontext context = nullptr;
  check(contextCreate(&context, 0, 0));
  CUstream first = nullptr;
  CUstream second = nullptr;
  check(streamCreate(&first, 0));
  check(streamCreate(&second, 0));
  const auto isCapturing = library.load<CUresult (*)(CUstream, CUstreamCaptureStatus *)>("cuStreamIsCapturing");
  const auto captureInfo = library.load<CUresult (*)(CUstream, CUstreamCaptureStatus *, cuuint64_t *)>("cuStreamGetCaptureInfo");
  const auto captureInfoV2 =
      library.load<CUresult (*)(CUstream, CUstreamCaptureStatus *, cuuint64_t *, CUgraph *, const CUgraphNode **, size_t *)>(
          "cuStreamGetCaptureInfo_v2");
  const auto captureInfoV3 = library.load<CUresult (*)(CUstream, CUstreamCaptureStatus *, cuuint64_t *, CUgraph *, const CUgraphNode **,
                                                       const CUgraphEdgeData **, size_t *)>("cuStreamGetCaptureInfo_v3");
  const auto getProc = library.load<CUresult (*)(const char *, void **, int, cuuint64_t, int *)>("cuGetProcAddress_v2");
  for (CUstream stream : {CUstream{nullptr}, first, second}) {
    CUstreamCaptureStatus capture = CU_STREAM_CAPTURE_STATUS_ACTIVE;
    check(isCapturing(stream, &capture));
    REQUIRE(capture == CU_STREAM_CAPTURE_STATUS_NONE);
    cuuint64_t id = 0x123456789abcdef0ULL;
    capture = CU_STREAM_CAPTURE_STATUS_ACTIVE;
    check(captureInfo(stream, &capture, &id));
    REQUIRE(capture == CU_STREAM_CAPTURE_STATUS_NONE);
    check(captureInfoV2(stream, &capture, nullptr, nullptr, nullptr, nullptr));
    REQUIRE(capture == CU_STREAM_CAPTURE_STATUS_NONE);
    check(captureInfoV3(stream, &capture, nullptr, nullptr, nullptr, nullptr, nullptr));
    REQUIRE(capture == CU_STREAM_CAPTURE_STATUS_NONE);
    REQUIRE(captureInfo(stream, nullptr, nullptr) == CUDA_ERROR_INVALID_VALUE);
  }
  for (const int version : {10010, 11030, 12030}) {
    void *function = nullptr;
    int queryStatus = -1;
    check(getProc("cuStreamGetCaptureInfo", &function, version, 0, &queryStatus));
    REQUIRE(queryStatus == 0);
    REQUIRE(function
            == (version == 10010   ? reinterpret_cast<void *>(captureInfo)
                : version == 11030 ? reinterpret_cast<void *>(captureInfoV2)
                                   : reinterpret_cast<void *>(captureInfoV3)));
  }
  void *unavailable = reinterpret_cast<void *>(uintptr_t{0x1234});
  int unavailableStatus = -1;
  check(getProc("cuStreamGetCaptureInfo", &unavailable, 10000, 0, &unavailableStatus));
  REQUIRE(unavailable == nullptr);
  REQUIRE(unavailableStatus == 2);
  const auto legacyLookup = library.load<CUresult (*)(const char *, void **, int, cuuint64_t)>("cuGetProcAddress");
  unavailable = reinterpret_cast<void *>(uintptr_t{0x1234});
  REQUIRE(legacyLookup("cuStreamGetCaptureInfo", &unavailable, 10000, 0) == CUDA_ERROR_NOT_FOUND);
  REQUIRE(unavailable == reinterpret_cast<void *>(uintptr_t{0x1234}));
  const CUgraphEdgeData *edges = nullptr;
  CUstreamCaptureStatus capture = CU_STREAM_CAPTURE_STATUS_ACTIVE;
  check(captureInfoV3(first, &capture, nullptr, nullptr, nullptr, &edges, nullptr));
  REQUIRE(capture == CU_STREAM_CAPTURE_STATUS_NONE);
  const auto runtimeCaptureInfo =
      library.load<cudaError_t (*)(cudaStream_t, cudaStreamCaptureStatus *, unsigned long long *)>("cudaStreamGetCaptureInfo");
  cudaStreamCaptureStatus runtimeCapture = cudaStreamCaptureStatusActive;
  REQUIRE(runtimeCaptureInfo(nullptr, &runtimeCapture, nullptr) == cudaSuccess);
  REQUIRE(runtimeCapture == cudaStreamCaptureStatusNone);
  struct Observed {
    CUstream expected{};
    int calls = 0;
    bool valid = true;
  } observed{.expected = first};
  check(streamAddCallback(
      first,
      [](CUstream stream, CUresult status, void *data) {
        auto &value = *static_cast<Observed *>(data);
        ++value.calls;
        value.valid = value.valid && stream == value.expected && status == CUDA_SUCCESS;
      },
      &observed, 0));
  check(streamSynchronise(second));
  check(streamSynchronise(first));
  REQUIRE((observed.calls == 1));
  REQUIRE(observed.valid);
  check(streamDestroy(second));
  check(streamDestroy(first));
  check(contextDestroy(context));
}

void runSystemPaging() {
  constexpr char kernel[] = ".version 8.0\n"
                            ".target sm_80\n"
                            ".address_size 64\n"
                            ".visible .entry increment_host(.param .u64 .ptr .global ptr) {\n"
                            "  .reg .u64 %rd; .reg .u32 %r<2>;\n"
                            "  ld.param.u64 %rd, [ptr];\n"
                            "  ld.global.u32 %r0, [%rd];\n"
                            "  add.u32 %r1, %r0, 1;\n"
                            "  st.global.u32 [%rd], %r1;\n"
                            "  ret;\n"
                            "}\n"
                            ".visible .entry increment_indirect(.param .u64 .ptr .global root) {\n"
                            "  .reg .u64 %rd<2>; .reg .u32 %r<2>;\n"
                            "  ld.param.u64 %rd0, [root];\n"
                            "  ld.global.u64 %rd1, [%rd0];\n"
                            "  ld.global.u32 %r0, [%rd1];\n"
                            "  add.u32 %r1, %r0, 1;\n"
                            "  st.global.u32 [%rd1], %r1;\n"
                            "  ret;\n"
                            "}\n";
  const SharedLibrary library{cudaLibraryPath().c_str()};
  const auto init = library.load<CUresult (*)(unsigned)>("cuInit");
  const auto attribute = library.load<CUresult (*)(int *, CUdevice_attribute, CUdevice)>("cuDeviceGetAttribute");
  const auto contextCreate = library.load<CUresult (*)(CUcontext *, unsigned, CUdevice)>("cuCtxCreate_v2");
  const auto contextDestroy = library.load<CUresult (*)(CUcontext)>("cuCtxDestroy_v2");
  const auto moduleLoad = library.load<CUresult (*)(CUmodule *, const void *)>("cuModuleLoadData");
  const auto moduleGetFunction = library.load<CUresult (*)(CUfunction *, CUmodule, const char *)>("cuModuleGetFunction");
  const auto moduleUnload = library.load<CUresult (*)(CUmodule)>("cuModuleUnload");
  const auto managedAllocate = library.load<CUresult (*)(CUdeviceptr *, size_t, unsigned)>("cuMemAllocManaged");
  const auto memoryFree = library.load<CUresult (*)(CUdeviceptr)>("cuMemFree_v2");
  const auto launch =
      library
          .load<CUresult (*)(CUfunction, unsigned, unsigned, unsigned, unsigned, unsigned, unsigned, unsigned, CUstream, void **, void **)>(
              "cuLaunchKernel");
  check(init(0));
  int pageable = 0;
  check(attribute(&pageable, CU_DEVICE_ATTRIBUTE_PAGEABLE_MEMORY_ACCESS, 0));
  // The opt-in demand path does not claim full system-memory atomic coherence.
  REQUIRE((pageable == 0));
  CUcontext context = nullptr;
  check(contextCreate(&context, 0, 0));
  CUmodule module = nullptr;
  check(moduleLoad(&module, kernel));
  CUfunction function = nullptr;
  check(moduleGetFunction(&function, module, "increment_host"));
  unsigned value = 41;
  CUdeviceptr pointer = devicePointer(&value);
  void *arguments[] = {&pointer};
  check(launch(function, 1, 1, 1, 1, 1, 1, 0, nullptr, arguments, nullptr));
  check(library.load<CUresult (*)()>("cuCtxSynchronize")());
  REQUIRE((value == 42));
  check(moduleGetFunction(&function, module, "increment_indirect"));
  const auto target = std::make_unique<unsigned>(20);
  CUdeviceptr indirect = devicePointer(target.get());
  pointer = devicePointer(&indirect);
  check(launch(function, 1, 1, 1, 1, 1, 1, 0, nullptr, arguments, nullptr));
  check(library.load<CUresult (*)()>("cuCtxSynchronize")());
  REQUIRE((*target == 21));
  CUdeviceptr managed = 0;
  check(managedAllocate(&managed, sizeof(unsigned), CU_MEM_ATTACH_GLOBAL));
  const auto heap = std::make_unique<unsigned>(30);
  pointer = devicePointer(heap.get());
  check(moduleGetFunction(&function, module, "increment_host"));
  check(launch(function, 1, 1, 1, 1, 1, 1, 0, nullptr, arguments, nullptr));
  check(library.load<CUresult (*)()>("cuCtxSynchronize")());
  REQUIRE((*heap == 31));
  check(memoryFree(managed));
  check(moduleUnload(module));
  check(contextDestroy(context));
}

void runManagedRuntime() {
  const SharedLibrary library{cudaLibraryPath().c_str()};
  const auto mallocManaged = library.load<int32_t (*)(void **, size_t, unsigned)>("cudaMallocManaged");
  const auto malloc = library.load<int32_t (*)(void **, size_t)>("cudaMalloc");
  const auto free = library.load<int32_t (*)(void *)>("cudaFree");
  const auto copy = library.load<int32_t (*)(void *, const void *, size_t, int32_t)>("cudaMemcpy");
  const auto deviceSynchronise = library.load<int32_t (*)()>("cudaDeviceSynchronize");

  constexpr int32_t success = 0;
  constexpr int32_t hostToDevice = 1;
  constexpr int32_t deviceToHost = 2;
  constexpr unsigned attachGlobal = 1;
  constexpr size_t bytes = 64 * sizeof(uint32_t);

  void *managed = nullptr;
  REQUIRE((mallocManaged(&managed, bytes, attachGlobal) == success));
  if (!managed) FAIL("managed allocation returned null");
  void *device = nullptr;
  REQUIRE((malloc(&device, bytes) == success));

  // Host writes reach the device directly, since the managed allocation is the host buffer.
  auto *words = static_cast<uint32_t *>(managed);
  for (unsigned index = 0; index < 64; ++index)
    words[index] = (index * 7U) + 1U;
  REQUIRE((copy(device, managed, bytes, hostToDevice) == success));

  // Device writes copied back land in the same host buffer the caller already holds.
  std::array<uint32_t, 64> replacement{};
  for (unsigned index = 0; index < replacement.size(); ++index)
    replacement[index] = 0xdead0000U | index;
  REQUIRE((copy(device, replacement.data(), bytes, hostToDevice) == success));
  REQUIRE((copy(managed, device, bytes, deviceToHost) == success));
  for (unsigned index = 0; index < replacement.size(); ++index)
    REQUIRE((words[index] == replacement[index]));

  REQUIRE((deviceSynchronise() == success));
  REQUIRE((copy(managed, device, bytes, deviceToHost) == success));
  for (unsigned index = 0; index < replacement.size(); ++index)
    REQUIRE((words[index] == replacement[index]));

  REQUIRE((free(managed) == success));
  REQUIRE((free(managed) != success));
  REQUIRE((free(device) == success));
}

void runCrossDeviceCopyOrdering() {
  constexpr char kernel[] = ".version 8.0\n"
                            ".target sm_90\n"
                            ".address_size 64\n"
                            ".visible .entry wait_then_store(.param .u64 flag, .param .u64 output) {\n"
                            "  .reg .pred %p; .reg .b32 %v; .reg .b64 %rd<4>;\n"
                            "  ld.param.u64 %rd0, [flag]; ld.param.u64 %rd1, [output];\n"
                            "  mov.u64 %rd2, %globaltimer; add.u64 %rd2, %rd2, 30000000000;\n"
                            "wait:\n"
                            "  ld.volatile.global.u32 %v, [%rd0];\n"
                            "  setp.ne.u32 %p, %v, 0; @%p bra store;\n"
                            "  mov.u64 %rd3, %globaltimer; setp.lt.u64 %p, %rd3, %rd2; @%p bra wait;\n"
                            "store:\n"
                            "  mov.u32 %v, 42; st.global.u32 [%rd1], %v;\n"
                            "  ret; }\n";
  const SharedLibrary library{cudaLibraryPath().c_str()};
  const auto init = library.load<CUresult (*)(unsigned)>("cuInit");
  const auto deviceCount = library.load<CUresult (*)(int *)>("cuDeviceGetCount");
  const auto contextCreate = library.load<CUresult (*)(CUcontext *, unsigned, CUdevice)>("cuCtxCreate_v2");
  const auto contextDestroy = library.load<CUresult (*)(CUcontext)>("cuCtxDestroy_v2");
  const auto contextSet = library.load<CUresult (*)(CUcontext)>("cuCtxSetCurrent");
  const auto contextSynchronise = library.load<CUresult (*)()>("cuCtxSynchronize");
  const auto peerAccess = library.load<CUresult (*)(CUcontext, unsigned)>("cuCtxEnablePeerAccess");
  const auto moduleLoad = library.load<CUresult (*)(CUmodule *, const void *)>("cuModuleLoadData");
  const auto moduleGetFunction = library.load<CUresult (*)(CUfunction *, CUmodule, const char *)>("cuModuleGetFunction");
  const auto hostAllocate = library.load<CUresult (*)(void **, size_t, unsigned)>("cuMemHostAlloc");
  const auto hostDevicePointer = library.load<CUresult (*)(CUdeviceptr *, void *, unsigned)>("cuMemHostGetDevicePointer_v2");
  const auto hostFree = library.load<CUresult (*)(void *)>("cuMemFreeHost");
  const auto memoryAllocate = library.load<CUresult (*)(CUdeviceptr *, size_t)>("cuMemAlloc_v2");
  const auto memoryFree = library.load<CUresult (*)(CUdeviceptr)>("cuMemFree_v2");
  const auto memorySet = library.load<CUresult (*)(CUdeviceptr, unsigned, size_t)>("cuMemsetD32_v2");
  const auto copyAsync = library.load<CUresult (*)(CUdeviceptr, CUdeviceptr, size_t, CUstream)>("cuMemcpyAsync");
  const auto copyToHost = library.load<CUresult (*)(void *, CUdeviceptr, size_t)>("cuMemcpyDtoH_v2");
  const auto streamCreate = library.load<CUresult (*)(CUstream *, unsigned)>("cuStreamCreate");
  const auto streamDestroy = library.load<CUresult (*)(CUstream)>("cuStreamDestroy_v2");
  const auto streamQuery = library.load<CUresult (*)(CUstream)>("cuStreamQuery");
  const auto launch =
      library
          .load<CUresult (*)(CUfunction, unsigned, unsigned, unsigned, unsigned, unsigned, unsigned, unsigned, CUstream, void **, void **)>(
              "cuLaunchKernel");

  check(init(0));
  int devices = 0;
  check(deviceCount(&devices));
  REQUIRE((devices >= 2));
  CUcontext destination = nullptr;
  CUcontext source = nullptr;
  check(contextCreate(&destination, 0, 0));
  check(contextCreate(&source, 0, 1));
  CUmodule module = nullptr;
  check(moduleLoad(&module, kernel));
  CUfunction function = nullptr;
  check(moduleGetFunction(&function, module, "wait_then_store"));
  void *flag = nullptr;
  check(hostAllocate(&flag, sizeof(uint32_t), CU_MEMHOSTALLOC_DEVICEMAP | CU_MEMHOSTALLOC_PORTABLE));
  CUdeviceptr flagPointer = 0;
  check(hostDevicePointer(&flagPointer, flag, 0));
  CUdeviceptr value = 0;
  check(memoryAllocate(&value, sizeof(uint32_t)));
  check(contextSet(destination));
  CUdeviceptr result = 0;
  check(memoryAllocate(&result, sizeof(uint32_t)));
  std::array<void *, 2> arguments{&flagPointer, &value};

  enum class CopyOn { BlockingStream, NonBlockingStream, NullStream, KernelStream, NullKernel };
  struct Order {
    CopyOn copy;
    bool overtakesKernel;
  };
  constexpr std::array orders{
      Order{.copy = CopyOn::BlockingStream, .overtakesKernel = true}, Order{.copy = CopyOn::NonBlockingStream, .overtakesKernel = true},
      Order{.copy = CopyOn::NullStream, .overtakesKernel = false}, Order{.copy = CopyOn::KernelStream, .overtakesKernel = false},
      Order{.copy = CopyOn::NullKernel, .overtakesKernel = true}};

  for (const bool peer : {false, true}) {
    if (peer) {
      check(contextSet(source));
      check(peerAccess(destination, 0));
      check(contextSet(destination));
      check(peerAccess(source, 0));
    }
    for (const auto &[copy, overtakesKernel] : orders) {
      CAPTURE(peer, static_cast<int>(copy));
      *static_cast<volatile uint32_t *>(flag) = 0;
      CUstream kernelStream = nullptr;
      CUstream copyStream = nullptr;
      check(contextSet(source));
      check(memorySet(value, 0, 1));
      check(contextSynchronise());
      if (copy != CopyOn::NullKernel) check(streamCreate(&kernelStream, CU_STREAM_DEFAULT));
      check(contextSet(destination));
      check(memorySet(result, 0, 1));
      check(contextSynchronise());
      if (copy == CopyOn::BlockingStream || copy == CopyOn::NullKernel) check(streamCreate(&copyStream, CU_STREAM_DEFAULT));
      if (copy == CopyOn::NonBlockingStream) check(streamCreate(&copyStream, CU_STREAM_NON_BLOCKING));
      if (copy == CopyOn::KernelStream) copyStream = kernelStream;

      check(contextSet(source));
      check(launch(function, 1, 1, 1, 1, 1, 1, 0, kernelStream, arguments.data(), nullptr));
      check(contextSet(destination));
      check(copyAsync(result, value, sizeof(uint32_t), copyStream));
      const auto deadline = std::chrono::steady_clock::now()
                            + (overtakesKernel ? gemstone_test::scaled(std::chrono::seconds(20)) : std::chrono::milliseconds(500));
      auto status = CUDA_ERROR_NOT_READY;
      while (status == CUDA_ERROR_NOT_READY && std::chrono::steady_clock::now() < deadline)
        status = streamQuery(copyStream);
      *static_cast<volatile uint32_t *>(flag) = 1;
      CHECK((status == (overtakesKernel ? CUDA_SUCCESS : CUDA_ERROR_NOT_READY)));
      check(contextSynchronise());
      check(contextSet(source));
      check(contextSynchronise());
      check(contextSet(destination));
      uint32_t copied = 0;
      check(copyToHost(&copied, result, sizeof(copied)));
      CHECK((copied == (overtakesKernel ? 0U : 42U)));

      if (copyStream && copyStream != kernelStream) check(streamDestroy(copyStream));
      if (kernelStream) check(streamDestroy(kernelStream));
    }
  }

  check(memoryFree(result));
  check(memoryFree(value));
  check(hostFree(flag));
  check(contextDestroy(source));
  check(contextDestroy(destination));
}

} // namespace

TEST_CASE("CUDA cross-workgroup execution", "[cuda][integration]") { run(); }

TEST_CASE("CUDA callbacks complete once before stream synchronisation", "[cuda][integration]") { runStreamCallbacks(); }

TEST_CASE("CUDA cross-device copies are ordered as on the card", "[cuda][integration][multi-device]") { runCrossDeviceCopyOrdering(); }

TEST_CASE("CUDA system paging reaches a plain host pointer", "[cuda][integration]") { runSystemPaging(); }

TEST_CASE("CUDA accepts metadata-only cubins but rejects malformed executable images", "[cuda][integration]") {
  const SharedLibrary library{cudaLibraryPath().c_str()};
  check(library.load<CUresult (*)(unsigned)>("cuInit")(0));
  CUcontext context = nullptr;
  check(library.load<CUresult (*)(CUcontext *, unsigned, CUdevice)>("cuCtxCreate_v2")(&context, 0, 0));
  const auto load = library.load<CUresult (*)(CUmodule *, const void *)>("cuModuleLoadData");
  const auto unload = library.load<CUresult (*)(CUmodule)>("cuModuleUnload");
  std::array<uint8_t, 280> image{};
  const auto put = [&](size_t offset, uint64_t value, size_t bytes) {
    for (size_t i = 0; i < bytes; ++i)
      image[offset + i] = static_cast<uint8_t>(value >> (i * 8));
  };
  put(0, 0xba55ed50, 4);
  put(4, 1, 2);
  put(6, 16, 2);
  put(8, image.size() - 16, 8);
  put(16, 2, 2);
  put(20, 64, 4);
  put(24, 200, 4);
  put(44, 80, 4);
  constexpr size_t elf = 80;
  put(elf, 0x00010102464c457f, 8);
  put(elf + 16, 2, 2);
  put(elf + 18, 190, 2);
  put(elf + 20, 1, 4);
  put(elf + 40, 64, 8);
  put(elf + 52, 64, 2);
  put(elf + 58, 64, 2);
  put(elf + 60, 2, 2);
  put(elf + 128 + 4, 7, 4); // SHT_NOTE metadata section
  put(elf + 128 + 24, 192, 8);
  put(elf + 128 + 32, 8, 8);
  CUmodule module = nullptr;
  check(load(&module, image.data()));
  CUfunction function = nullptr;
  REQUIRE(library.load<CUresult (*)(CUfunction *, CUmodule, const char *)>("cuModuleGetFunction")(&function, module, "absent")
          == CUDA_ERROR_NOT_FOUND);
  check(unload(module));
  // CUDA 11.8 uses the runtime export table to register a header-only catalogue.
  const std::array<unsigned char, 16> runtimeId{0x6b, 0xd5, 0xfb, 0x6c, 0x5b, 0xf4, 0xe7, 0x4a,
                                                0x89, 0x87, 0xd9, 0x39, 0x12, 0xfd, 0x9d, 0xf9};
  const void *runtimeTable = nullptr;
  check(library.load<CUresult (*)(const void **, const void *)>("cuGetExportTable")(&runtimeTable, runtimeId.data()));
  const auto *const entries = static_cast<const void *const *>(runtimeTable);
  const auto loadCatalogue =
      reinterpret_cast<CUresult (*)(void **, const void *, void *, void *, uint32_t)>(reinterpret_cast<uintptr_t>(entries[6]));
  put(8, 0, 8);
  void *catalogue = nullptr;
  check(loadCatalogue(&catalogue, image.data(), nullptr, nullptr, 0));
  check(unload(static_cast<CUmodule>(catalogue)));
  put(8, image.size() - 16, 8);
  // A runtime may register cubin records for architectures newer than the
  // configured target. Report the ordinary no-binary result instead of
  // sending an incompatible executable image to the backend.
  put(44, 999, 4);
  put(elf + 128 + 8, 6, 8);
  catalogue = nullptr;
  REQUIRE(loadCatalogue(&catalogue, image.data(), nullptr, nullptr, 0) == CUDA_ERROR_NO_BINARY_FOR_GPU);
  REQUIRE(catalogue == nullptr);
  put(44, 80, 4);
  put(elf + 128 + 8, 0, 8);
  put(0, 0x12345678, 4);
  REQUIRE(loadCatalogue(&catalogue, image.data(), nullptr, nullptr, 0) == CUDA_ERROR_NOT_SUPPORTED);
  put(0, 0xba55ed50, 4);
  put(elf + 40, 1000, 8);
  REQUIRE(loadCatalogue(&catalogue, image.data(), nullptr, nullptr, 0) == CUDA_ERROR_NOT_SUPPORTED);
  put(elf + 40, 64, 8);
  put(24, 64, 4);
  put(8, 128, 8);
  REQUIRE(loadCatalogue(&catalogue, image.data(), nullptr, nullptr, 0) == CUDA_ERROR_NOT_SUPPORTED);
  put(24, 200, 4);
  put(8, image.size() - 16, 8);
  for (const uint64_t flags : {2U, 4U, 6U}) {
    put(elf + 128 + 8, flags, 8);
    REQUIRE(load(&module, image.data()) != CUDA_SUCCESS);
  }
  put(elf + 128 + 8, 0, 8);
  put(elf + 40, 1000, 8); // Out-of-range section table must not become an empty module.
  REQUIRE(load(&module, image.data()) != CUDA_SUCCESS);
  check(library.load<CUresult (*)(CUcontext)>("cuCtxDestroy_v2")(context));
}

namespace {
// Exercise actual PTX execution and synchronisation through the existing server.
struct UnifiedMemoryClient {
  SharedLibrary library{cudaLibraryPath().c_str()};
  CUcontext context = nullptr;
  CUmodule module = nullptr;
  decltype(&cuMemAllocManaged) managed = library.load<decltype(&cuMemAllocManaged)>("cuMemAllocManaged");
  decltype(&cuMemFree) free = library.load<decltype(&cuMemFree)>("cuMemFree_v2");
  decltype(&cuMemHostAlloc) hostAlloc = library.load<decltype(&cuMemHostAlloc)>("cuMemHostAlloc");
  decltype(&cuMemFreeHost) hostFree = library.load<decltype(&cuMemFreeHost)>("cuMemFreeHost");
  decltype(&cuMemHostRegister) hostRegister = library.load<decltype(&cuMemHostRegister)>("cuMemHostRegister_v2");
  decltype(&cuMemHostUnregister) hostUnregister = library.load<decltype(&cuMemHostUnregister)>("cuMemHostUnregister");
  decltype(&cuMemHostGetDevicePointer) hostDevicePointer =
      library.load<decltype(&cuMemHostGetDevicePointer)>("cuMemHostGetDevicePointer_v2");
  decltype(&cuLaunchKernel) launch = library.load<decltype(&cuLaunchKernel)>("cuLaunchKernel");
  decltype(&cuCtxSynchronize) synchronise = library.load<decltype(&cuCtxSynchronize)>("cuCtxSynchronize");
  decltype(&cuModuleGetFunction) function = library.load<decltype(&cuModuleGetFunction)>("cuModuleGetFunction");
  decltype(&cuModuleUnload) moduleUnload = library.load<decltype(&cuModuleUnload)>("cuModuleUnload");
  decltype(&cuCtxDestroy) contextDestroy = library.load<decltype(&cuCtxDestroy)>("cuCtxDestroy_v2");
  UnifiedMemoryClient() {
    check(library.load<CUresult (*)(unsigned)>("cuInit")(0));
    check(library.load<CUresult (*)(CUcontext *, unsigned, CUdevice)>("cuCtxCreate_v2")(&context, CU_CTX_MAP_HOST, 0));
    constexpr char source[] = ".version 8.0\n.target sm_80\n.address_size 64\n"
                              ".visible .entry alias_increment(.param .u64 first, .param .u64 second) {\n"
                              ".reg .u64 %p, %q; .reg .u32 %v;\n"
                              "ld.param.u64 %p, [first]; ld.param.u64 %q, [second];\n"
                              "ld.global.u32 %v, [%p]; add.u32 %v, %v, 1; st.global.u32 [%p], %v;\n"
                              "ld.global.u32 %v, [%q]; add.u32 %v, %v, 1; st.global.u32 [%q], %v; ret; }\n"
                              ".visible .entry publish_pointer(.param .u64 output, .param .u64 target) {\n"
                              ".reg .u64 %p, %q; ld.param.u64 %p, [output]; ld.param.u64 %q, [target];\n"
                              "st.global.u64 [%p], %q; ret; }\n"
                              ".visible .entry indirect_increment(.param .u64 table) {\n"
                              ".reg .u64 %p, %q; .reg .u32 %v;\n"
                              "ld.param.u64 %p, [table]; ld.global.u64 %q, [%p];\n"
                              "ld.global.u32 %v, [%q]; add.u32 %v, %v, 1; st.global.u32 [%q], %v; ret; }\n";
    check(library.load<CUresult (*)(CUmodule *, const void *)>("cuModuleLoadData")(&module, source));
  }
  ~UnifiedMemoryClient() {
    if (module) (void)moduleUnload(module);
    if (context) (void)contextDestroy(context);
  }
  void increment(CUdeviceptr address) const {
    CUfunction kernel = nullptr;
    check(function(&kernel, module, "alias_increment"));
    void *args[] = {&address, &address};
    check(launch(kernel, 1, 1, 1, 1, 1, 1, 0, nullptr, args, nullptr));
    check(synchronise());
  }
};
} // namespace

TEST_CASE("CUDA managed interior aliases preserve host edits between launches", "[cuda][integration][unified-memory]") {
  const UnifiedMemoryClient api;
  CUdeviceptr allocation = 0;
  check(api.managed(&allocation, 64, CU_MEM_ATTACH_GLOBAL));
  auto *host = reinterpret_cast<uint32_t *>(allocation);
  for (uint32_t const seed : {11U, 91U, 123U}) {
    std::fill_n(host, 16, 0xa5a5a5a5U);
    host[3] = seed;
    api.increment(allocation + (3 * sizeof(uint32_t)));
    CHECK((host[3] == seed + 2));
    for (unsigned index = 0; index < 16; ++index)
      if (index != 3) CHECK((host[index] == 0xa5a5a5a5U));
  }
  check(api.free(allocation));
}

TEST_CASE("CUDA pinned interior aliases preserve host edits between launches", "[cuda][integration][unified-memory]") {
  const UnifiedMemoryClient api;
  void *allocation = nullptr;
  check(api.hostAlloc(&allocation, 64, CU_MEMHOSTALLOC_DEVICEMAP));
  CUdeviceptr device = 0;
  check(api.hostDevicePointer(&device, allocation, 0));
  auto *host = static_cast<uint32_t *>(allocation);
  for (uint32_t const seed : {11U, 91U}) {
    std::fill_n(host, 16, 0xa5a5a5a5U);
    host[3] = seed;
    api.increment(device + (3 * sizeof(uint32_t)));
    CHECK((host[3] == seed + 2));
    CHECK((host[2] == 0xa5a5a5a5U && host[4] == 0xa5a5a5a5U));
  }
  check(api.hostFree(allocation));
}

TEST_CASE("CUDA registered stack subrange supports kernels and unregister", "[cuda][integration][unified-memory]") {
  const UnifiedMemoryClient api;
  std::array<uint32_t, 16> host{};
  auto *registered = host.data() + 2;
  for (uint32_t const seed : {11U, 91U}) {
    host.fill(0xa5a5a5a5U);
    host[3] = seed;
    check(api.hostRegister(registered, 8 * sizeof(uint32_t), CU_MEMHOSTREGISTER_DEVICEMAP));
    CUdeviceptr device = 0;
    check(api.hostDevicePointer(&device, registered, 0));
    api.increment(device + sizeof(uint32_t));
    CHECK((host[3] == seed + 2));
    check(api.hostUnregister(registered));
    CHECK((host[2] == 0xa5a5a5a5U && host[10] == 0xa5a5a5a5U));
  }
}

TEST_CASE("CUDA registered heap subrange supports kernels and unregister", "[cuda][integration][unified-memory]") {
  const UnifiedMemoryClient api;
  const auto host = std::make_unique<uint32_t[]>(16);
  std::fill_n(host.get(), 16, 11U);
  check(api.hostRegister(host.get() + 2, 8 * sizeof(uint32_t), CU_MEMHOSTREGISTER_DEVICEMAP));
  CUdeviceptr device = 0;
  check(api.hostDevicePointer(&device, host.get() + 2, 0));
  api.increment(device + sizeof(uint32_t));
  CHECK((host[3] == 13));
  check(api.hostUnregister(host.get() + 2));
  host[3] = 71;
  CHECK((host[3] == 71));
}

TEST_CASE("CUDA managed pointer graph preserves interior targets and pointer bytes", "[cuda][integration][unified-memory]") {
  UnifiedMemoryClient const api;
  CUdeviceptr allocation = 0;
  CUdeviceptr table = 0;
  check(api.managed(&allocation, 64, CU_MEM_ATTACH_GLOBAL));
  check(api.managed(&table, sizeof(CUdeviceptr), CU_MEM_ATTACH_GLOBAL));
  auto *host = reinterpret_cast<uint32_t *>(allocation);
  CUfunction kernel = nullptr;
  check(api.function(&kernel, api.module, "indirect_increment"));
  for (unsigned const offset : {1U, 7U, 14U}) {
    std::fill_n(host, 16, 41U);
    *reinterpret_cast<CUdeviceptr *>(table) = allocation + (offset * sizeof(uint32_t));
    void *args[] = {&table};
    check(api.launch(kernel, 1, 1, 1, 1, 1, 1, 0, nullptr, args, nullptr));
    check(api.synchronise());
    CHECK((host[offset] == 42));
    CHECK((*reinterpret_cast<CUdeviceptr *>(table) == allocation + (offset * sizeof(uint32_t))));
    CHECK((host[offset - 1] == 41 && host[offset + 1] == 41));
  }
  check(api.free(table));
  check(api.free(allocation));
}

TEST_CASE("CUDA managed device pointer publication preserves host addresses", "[cuda][integration][unified-memory]") {
  UnifiedMemoryClient const api;
  CUdeviceptr allocation = 0;
  CUdeviceptr table = 0;
  check(api.managed(&allocation, 64, CU_MEM_ATTACH_GLOBAL));
  check(api.managed(&table, sizeof(CUdeviceptr), CU_MEM_ATTACH_GLOBAL));
  CUfunction kernel = nullptr;
  check(api.function(&kernel, api.module, "publish_pointer"));
  for (unsigned const offset : {1U, 7U, 15U}) {
    *reinterpret_cast<CUdeviceptr *>(table) = 0;
    CUdeviceptr target = allocation + (offset * sizeof(uint32_t));
    void *args[] = {&table, &target};
    check(api.launch(kernel, 1, 1, 1, 1, 1, 1, 0, nullptr, args, nullptr));
    check(api.synchronise());
    CHECK((*reinterpret_cast<CUdeviceptr *>(table) == target));
  }
  check(api.free(table));
  check(api.free(allocation));
}

TEST_CASE("CUDA runtime host registration supports a borrowed stack range", "[cuda][integration][unified-memory]") {
  const UnifiedMemoryClient api;
  const auto registerHost = api.library.load<int (*)(void *, size_t, unsigned)>("cudaHostRegister");
  const auto unregisterHost = api.library.load<int (*)(void *)>("cudaHostUnregister");
  const auto devicePointer = api.library.load<int (*)(void **, void *, unsigned)>("cudaHostGetDevicePointer");
  std::array<uint32_t, 16> host{};
  host[3] = 61;
  const int registered = registerHost(host.data() + 2, 8 * sizeof(uint32_t), 2 /* cudaHostRegisterMapped */);
  REQUIRE((registered == 0));
  void *device = nullptr;
  const int mapped = devicePointer(&device, host.data() + 2, 0);
  CHECK((mapped == 0));
  if (mapped == 0) {
    api.increment(reinterpret_cast<CUdeviceptr>(device) + sizeof(uint32_t));
    CHECK((host[3] == 63));
  }
  CHECK((unregisterHost(host.data() + 2) == 0));
}

TEST_CASE("CUDA free waits for queued memory uses", "[cuda][integration]") {
  const SharedLibrary library{cudaLibraryPath().c_str()};
  check(library.load<decltype(&cuInit)>("cuInit")(0));
  CUcontext context{};
  check(library.load<CUresult (*)(CUcontext *, unsigned, CUdevice)>("cuCtxCreate_v2")(&context, 0, 0));
  gemstone_test::queuedLifetime(
      [&](size_t size) {
        CUdeviceptr p{};
        check(library.load<decltype(&cuMemAlloc_v2)>("cuMemAlloc_v2")(&p, size));
        return reinterpret_cast<void *>(p);
      },
      [&](size_t size) {
        void *p{};
        check(library.load<decltype(&cuMemAllocHost_v2)>("cuMemAllocHost_v2")(&p, size));
        return std::shared_ptr<void>(
            p, [freeHost = library.load<decltype(&cuMemFreeHost)>("cuMemFreeHost")](void *q) { CHECK(freeHost(q) == CUDA_SUCCESS); });
      },
      [&](void *dst, const void *src, size_t size, bool upload) {
        if (upload) check(library.load<decltype(&cuMemcpyHtoDAsync_v2)>("cuMemcpyHtoDAsync_v2")(devicePointer(dst), src, size, nullptr));
        else check(library.load<decltype(&cuMemcpyDtoHAsync_v2)>("cuMemcpyDtoHAsync_v2")(dst, devicePointer(src), size, nullptr));
      },
      [&](void (*callback)(void *), void *data) {
        check(library.load<decltype(&cuLaunchHostFunc)>("cuLaunchHostFunc")(nullptr, callback, data));
      },
      [&](void *p) { return library.load<decltype(&cuMemFree_v2)>("cuMemFree_v2")(devicePointer(p)); });
  check(library.load<decltype(&cuCtxDestroy_v2)>("cuCtxDestroy_v2")(context));
}

TEST_CASE("CUDA device allocations past 2 GiB reach both ends and every power-of-two boundary", "[cuda][integration][large-memory]") {
  const SharedLibrary library{cudaLibraryPath().c_str()};
  check(library.load<decltype(&cuInit)>("cuInit")(0));
  CUcontext context{};
  check(library.load<CUresult (*)(CUcontext *, unsigned, CUdevice)>("cuCtxCreate_v2")(&context, 0, 0));
  const auto allocate = library.load<decltype(&cuMemAlloc_v2)>("cuMemAlloc_v2");
  const auto upload = library.load<decltype(&cuMemcpyHtoD_v2)>("cuMemcpyHtoD_v2");
  const auto download = library.load<decltype(&cuMemcpyDtoH_v2)>("cuMemcpyDtoH_v2");

  constexpr size_t size = (size_t{1} << 31) + 4096;
  CUdeviceptr base{};
  check(allocate(&base, size));

  std::vector<size_t> offsets{0, size - 16};
  for (size_t boundary = size_t{1} << 20; boundary < size; boundary <<= 1)
    offsets.push_back(boundary - 8);
  const auto pattern = [](size_t index) {
    std::vector<uint8_t> bytes(16);
    for (size_t at = 0; at < bytes.size(); ++at)
      bytes[at] = static_cast<uint8_t>((index * 16) + at + 1);
    return bytes;
  };
  for (size_t index = 0; index < offsets.size(); ++index) {
    const auto bytes = pattern(index);
    check(upload(base + offsets[index], bytes.data(), bytes.size()));
  }
  for (size_t index = 0; index < offsets.size(); ++index) {
    std::vector<uint8_t> bytes(16);
    check(download(bytes.data(), base + offsets[index], bytes.size()));
    CHECK(bytes == pattern(index));
  }
  check(library.load<decltype(&cuMemFree_v2)>("cuMemFree_v2")(base));
  check(library.load<decltype(&cuCtxDestroy_v2)>("cuCtxDestroy_v2")(context));
}

TEST_CASE("CUDA host-backed allocations past 2 GiB accept accesses at both ends", "[cuda][integration][large-memory]") {
  const SharedLibrary library{cudaLibraryPath().c_str()};
  check(library.load<decltype(&cuInit)>("cuInit")(0));
  CUcontext context{};
  check(library.load<CUresult (*)(CUcontext *, unsigned, CUdevice)>("cuCtxCreate_v2")(&context, 0, 0));
  constexpr size_t size = size_t{1} << 31;

  CUdeviceptr managed{};
  check(library.load<decltype(&cuMemAllocManaged)>("cuMemAllocManaged")(&managed, size, CU_MEM_ATTACH_GLOBAL));
  auto *const managedBytes = reinterpret_cast<uint8_t *>(managed);
  managedBytes[0] = 1;
  managedBytes[size / 2] = 2;
  managedBytes[size - 1] = 3;
  CHECK(managedBytes[0] == 1);
  CHECK(managedBytes[size / 2] == 2);
  CHECK(managedBytes[size - 1] == 3);
  check(library.load<decltype(&cuMemFree)>("cuMemFree_v2")(managed));
  void *pinned = nullptr;
  check(library.load<decltype(&cuMemHostAlloc)>("cuMemHostAlloc")(&pinned, size, 0));
  REQUIRE(pinned != nullptr);
  auto *const bytes = static_cast<uint8_t *>(pinned);
  bytes[0] = 1;
  bytes[(size / 2) - 1] = 2;
  bytes[size / 2] = 3;
  bytes[size - 1] = 4;
  CHECK(bytes[0] == 1);
  CHECK(bytes[(size / 2) - 1] == 2);
  CHECK(bytes[size / 2] == 3);
  CHECK(bytes[size - 1] == 4);
  check(library.load<decltype(&cuMemFreeHost)>("cuMemFreeHost")(pinned));
  check(library.load<decltype(&cuCtxDestroy_v2)>("cuCtxDestroy_v2")(context));
}

TEST_CASE("CUDA managed runtime allocation round-trips host and device", "[cuda][integration]") { runManagedRuntime(); }

TEST_CASE("CUDA driver lookup exposes known unsupported APIs and ordinary stream context", "[cuda][integration]") {
  const SharedLibrary library{cudaLibraryPath().c_str()};
  check(library.load<CUresult (*)(unsigned)>("cuInit")(0));
  CUcontext context = nullptr;
  check(library.load<CUresult (*)(CUcontext *, unsigned, CUdevice)>("cuCtxCreate_v2")(&context, 0, 0));
  const auto lookup = library.load<CUresult (*)(const char *, void **, int, uint64_t, int *)>("cuGetProcAddress_v2");
  void *function = nullptr;
  int status = -1;
  check(lookup("cuArrayGetPlane", &function, 12000, 0, &status));
  REQUIRE(function != nullptr);
  REQUIRE(status == 0);
  void *canary = reinterpret_cast<void *>(uintptr_t{0x1234});
  REQUIRE(reinterpret_cast<CUresult (*)(void **, void *, void *)>(function)(&canary, nullptr, nullptr) == CUDA_ERROR_NOT_SUPPORTED);
  REQUIRE(canary == reinterpret_cast<void *>(uintptr_t{0x1234}));
  check(lookup("cuGemstoneUnknownSymbol", &function, 13030, 0, &status));
  REQUIRE(status == 1);
  REQUIRE(function == nullptr);
  check(lookup("cuLinkCreate", &function, 12000, 0, &status));
  void *link = nullptr;
  check(reinterpret_cast<CUresult (*)(unsigned, void *, void *, void **)>(function)(0, nullptr, nullptr, &link));
  check(library.load<CUresult (*)(void *)>("cuLinkDestroy")(link));
  void *green = canary;
  check(library.load<CUresult (*)(void *, void **)>("cuStreamGetGreenCtx")(nullptr, &green));
  REQUIRE(green == nullptr);
  const std::array<unsigned char, 16> metadataId{0x21, 0x31, 0x8c, 0x60, 0x97, 0x14, 0x32, 0x48,
                                                 0x8c, 0xa6, 0x41, 0xff, 0x73, 0x24, 0xc8, 0xf2};
  const void *table = nullptr;
  check(library.load<CUresult (*)(const void **, const void *)>("cuGetExportTable")(&table, metadataId.data()));
  const auto *const entries = static_cast<const void *const *>(table);
  const auto streamHandle = reinterpret_cast<CUresult (*)(void *, void *, void **, int)>(reinterpret_cast<uintptr_t>(entries[51]));
  const auto streamId = reinterpret_cast<CUresult (*)(void *, void *, uint64_t *)>(reinterpret_cast<uintptr_t>(entries[39]));
  void *normalised = canary;
  check(streamHandle(context, reinterpret_cast<void *>(uintptr_t{1}), &normalised, 0));
  REQUIRE(normalised == nullptr);
  uint64_t legacyId = 1;
  uint64_t threadId = 0;
  check(streamId(context, normalised, &legacyId));
  check(streamHandle(context, nullptr, &normalised, 1));
  check(streamId(context, normalised, &threadId));
  REQUIRE(legacyId == 0);
  REQUIRE(threadId != legacyId);
  check(library.load<CUresult (*)(CUcontext)>("cuCtxDestroy_v2")(context));
}

TEST_CASE("CUDA tools driver-state table reports an initialised driver", "[cuda][integration]") {
  const SharedLibrary library{cudaLibraryPath().c_str()};
  check(library.load<CUresult (*)(unsigned)>("cuInit")(0));
  const std::array<unsigned char, 16> driverStateId{0xd7, 0xbd, 0x8a, 0xf8, 0xe7, 0xac, 0xca, 0x4a,
                                                    0xbd, 0xbc, 0xfb, 0x1f, 0x1b, 0x3f, 0xcf, 0x33};
  const void *table = nullptr;
  check(library.load<CUresult (*)(const void **, const void *)>("cuGetExportTable")(&table, driverStateId.data()));
  const auto *const entries = static_cast<const void *const *>(table);
  const auto driverState = reinterpret_cast<CUresult (*)(int *)>(reinterpret_cast<uintptr_t>(entries[3]));
  int state = -1;
  check(driverState(&state));
  REQUIRE(state == 0);
}

static std::vector<uint8_t> decodeHex(const char *text) {
  const auto nibble = [](char digit) { return digit <= '9' ? digit - '0' : digit - 'a' + 10; };
  std::vector<uint8_t> bytes;
  for (size_t at = 0; text[at]; at += 2)
    bytes.push_back(static_cast<uint8_t>((nibble(text[at]) * 16) + nibble(text[at + 1])));
  return bytes;
}

TEST_CASE("CUDA driver reports the shared size declared by a cubin", "[cuda][integration]") {
  constexpr char withReserveHex[] = "7f454c460201014108000000000000000200be00010000000000000000000000580e000000000000180a000000000000"
                                    "045a0006400038000500400011000100002e7368737472746162002e737472746162002e73796d746162002e73796d74"
                                    "61625f73686e6478002e6e6f74652e6e762e746b696e666f002e6e6f74652e6e762e6375696e666f002e6e762e696e66"
                                    "6f002e6e762e636f6d706174002e746578742e6b5f70726f6265002e6e762e696e666f2e6b5f70726f6265002e6e762e"
                                    "7368617265642e6b5f70726f6265002e6e762e7368617265642e72657365727665642e30002e72656c2e746578742e6b"
                                    "5f70726f6265002e72656c612e746578742e6b5f70726f6265002e64656275675f6672616d65002e72656c2e64656275"
                                    "675f6672616d65002e72656c612e64656275675f6672616d65002e6e762e63616c6c6772617068002e6e762e70726f74"
                                    "6f74797065002e6e762e636f6e7374616e74302e6b5f70726f6265000000000000000000000000000000000000000000"
                                    "00000000000000000000000000000000000000002e7368737472746162002e737472746162002e73796d746162002e73"
                                    "796d7461625f73686e6478002e6e6f74652e6e762e746b696e666f002e6e6f74652e6e762e6375696e666f002e6e762e"
                                    "696e666f002e6e762e636f6d706174002e746578742e6b5f70726f6265002e6e762e696e666f2e6b5f70726f6265002e"
                                    "6e762e7368617265642e6b5f70726f6265002e6e762e7265736572766564536d656d2e6f666673657430002e6e762e73"
                                    "68617265642e72657365727665642e30005f5f6e765f7265736572766564534d454d5f6f66667365745f305f616c6961"
                                    "73000000000000000000000000000000000000000000002e72656c2e746578742e6b5f70726f6265002e72656c612e74"
                                    "6578742e6b5f70726f6265002e64656275675f6672616d65002e72656c2e64656275675f6672616d65002e72656c612e"
                                    "64656275675f6672616d65002e6e762e63616c6c6772617068002e6e762e70726f746f74797065006b5f70726f626500"
                                    "2e6e762e636f6e7374616e74302e6b5f70726f6265000000000000000000000000000000000000000000000000000000"
                                    "290000000300050000000000000000000000000000000000390000000300060000000000000000000000000000000000"
                                    "5d00000003000d00000000000000000000000000000000007c00000003000e0000000000000000000000000000000000"
                                    "8f0000002100000000000000000000000400000000000000be00000020a00f0000000000000000000000000000000000"
                                    "000000000001000000000000000000000000000000000000190100000300040000000000000000000000000000000000"
                                    "4901000003000a00000000000000000000000000000000006501000012100d0000000000000000008001000000000000"
                                    "6d0100000300100000000000000000000000000000000000ffffffff2400000000000000ffffffffffffffff0300047c"
                                    "ffffffff0f0c818080280008ff8180280881808028000000ffffffff2c00000000000000000000000000000000000000"
                                    "000000008001000000000000042800000004040000000c8180802800000000000c00000088000000d00700004e564944"
                                    "494120436f727000020000000000000001000000070000003600000060000000007074786173004375646120636f6d70"
                                    "696c6174696f6e20746f6f6c732c2072656c656173652031332e332c205631332e332e3733004275696c642063756461"
                                    "5f31332e332e7231332e332f636f6d70696c65722e33383234343137315f30002d6172636820736d5f39302000000000"
                                    "0c00000008000000e80300004e564944494120436f72700002005a0085000000042f08000a0000000800000004110800"
                                    "0a00000000000000041208000a000000000000000209000002020100030d010102030000040b08000000000000000000"
                                    "0466040003000000043704008500000004170c00000000000000000000f0210003500000031bff00035f0101041c0400"
                                    "a000000003190800040a08000b000000100208000436040008000000036b010000000000ffffffff00000000feffffff"
                                    "00000000fdffffff00000000fcffffff4400000000000000020000000a00000000000000000000000000000000000000"
                                    "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
                                    "0000000000000000000000000000000000000000000000000000000000000000827b01ff000a00000008000000f00f00"
                                    "c3790500000000000088000000220e0082780400000400000000000000e20f00357405ff07000000ff01000000e20f00"
                                    "0278000007000000000f000000e20f00b97a060000820000000a000000c80f00827b02ff00840000000a000000620e00"
                                    "91720405040000003fc08e0f00e21f0086790002050000000619100c00f02f00887900ff000400000408000800e20f00"
                                    "4d790000000000000000800300ea0f004779fc00fcffffffffff830300c00f0018790000000000000000000000c00f00"
                                    "18790000000000000000000000c00f0018790000000000000000000000c00f0018790000000000000000000000c00f00"
                                    "18790000000000000000000000c00f0018790000000000000000000000c00f0018790000000000000000000000c00f00"
                                    "18790000000000000000000000c00f0018790000000000000000000000c00f0018790000000000000000000000c00f00"
                                    "18790000000000000000000000c00f0018790000000000000000000000c00f0000000000000000000000000000000000"
                                    "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
                                    "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
                                    "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
                                    "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
                                    "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
                                    "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
                                    "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
                                    "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
                                    "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
                                    "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
                                    "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
                                    "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
                                    "000000000000000001000000030000000000000000000000000000000000000040000000000000002c01000000000000"
                                    "0000000000000000010000000000000000000000000000000b0000000300000000000000000000000000000000000000"
                                    "930100000000000083010000000000000000000000000000010000000000000000000000000000001300000002000000"
                                    "0000000000000000000000000000000018030000000000002001000000000000020000000c0000000800000000000000"
                                    "1800000000000000ca000000010000000000000000000000000000000000000038040000000000006800000000000000"
                                    "000000000000000001000000000000000000000000000000290000000700000000000002000000000000000000000000"
                                    "a004000000000000a0000000000000000000000000000000040000000000000000000000000000003900000007000000"
                                    "400000010000000000000000000000004005000000000000200000000000000005000000080000000400000000000000"
                                    "000000000000000049000000000000700000000000000000000000000000000060050000000000002400000000000000"
                                    "030000000000000004000000000000000000000000000000520000008600007000000000000000000000000000000000"
                                    "84050000000000001c000000000000000000000000000000040000000000000000000000000000006b00000000000070"
                                    "40000000000000000000000000000000a0050000000000005000000000000000030000000d0000000400000000000000"
                                    "0000000000000000fa0000000100007000000000000000000000000000000000f0050000000000002000000000000000"
                                    "030000000000000004000000000000000800000000000000b70000000400000040000000000000000000000000000000"
                                    "10060000000000000000000000000000030000000d00000008000000000000001800000000000000e800000004000000"
                                    "400000000000000000000000000000001006000000000000180000000000000003000000040000000800000000000000"
                                    "18000000000000005d000000010000000600000000000000000000000000000080060000000000008001000000000000"
                                    "030000000a000000800000000000000000000000000000007c0000000800000043000000000000000000000000000000"
                                    "00080000000000009005000000000000000000000d000000040000000000000000000000000000008f00000008000000"
                                    "030000000000000000000000000000000008000000000000000000000000000000000000000000000100000000000000"
                                    "000000000000000016010000010000004200000000000000000000000000000000080000000000001802000000000000"
                                    "000000000d000000040000000000000000000000000000000600000004000000580e0000000000000000000000000000"
                                    "00000000000000001801000000000000180100000000000008000000000000000100000004000000580e000000000000"
                                    "000000000000000000000000000000001801000000000000180100000000000008000000000000000100000005000000"
                                    "800600000000000000000000000000000000000000000000800100000000000080010000000000000800000000000000"
                                    "010000000600000000080000000000000000000000000000000000000000000000000000000000009005000000000000"
                                    "080000000000000001000000040000000008000000000000000000000000000000000000000000001802000000000000"
                                    "18020000000000000800000000000000";
  constexpr char withoutReserveHex[] = "7f454c460201014108000000000000000200be00010000000000000000000000400c0000000000008008000000000000"
                                       "0459000640003800040040000f000100002e7368737472746162002e737472746162002e73796d746162002e73796d74"
                                       "61625f73686e6478002e6e6f74652e6e762e746b696e666f002e6e6f74652e6e762e6375696e666f002e6e762e696e66"
                                       "6f002e746578742e6b5f70726f6265002e6e762e696e666f2e6b5f70726f6265002e6e762e7368617265642e6b5f7072"
                                       "6f6265002e6e762e636f6e7374616e74302e6b5f70726f6265002e72656c2e6e762e636f6e7374616e74302e6b5f7072"
                                       "6f6265002e64656275675f6672616d65002e72656c2e64656275675f6672616d65002e72656c612e64656275675f6672"
                                       "616d65002e6e762e63616c6c6772617068002e6e762e70726f746f74797065002e6e762e72656c2e616374696f6e0000"
                                       "2e7368737472746162002e737472746162002e73796d746162002e73796d7461625f73686e6478002e6e6f74652e6e76"
                                       "2e746b696e666f002e6e6f74652e6e762e6375696e666f002e6e762e696e666f002e746578742e6b5f70726f6265002e"
                                       "6e762e696e666f2e6b5f70726f6265002e6e762e7368617265642e6b5f70726f6265002e72656c2e6e762e636f6e7374"
                                       "616e74302e6b5f70726f6265002e6e762e636f6e7374616e74302e6b5f70726f6265002e64656275675f6672616d6500"
                                       "2e72656c2e64656275675f6672616d65002e72656c612e64656275675f6672616d65002e6e762e63616c6c6772617068"
                                       "002e6e762e70726f746f74797065002e6e762e72656c2e616374696f6e006b5f70726f62650000000000000000000000"
                                       "000000000000000000000000000000002900000003000500000000000000000000000000000000003900000003000600"
                                       "000000000000000000000000000000005200000003000d00000000000000000000000000000000007100000003000e00"
                                       "000000000000000000000000000000009e00000003000c0000000000000000000000000000000000b400000003000400"
                                       "00000000000000000000000000000000e400000003000900000000000000000000000000000000000001000003000a00"
                                       "000000000000000000000000000000000f01000012100d0000000000000000008001000000000000ffffffff24000000"
                                       "00000000ffffffffffffffff0300047cffffffff0f0c818080280008ff8180280881808028000000ffffffff34000000"
                                       "00000000000000000000000000000000000000008001000000000000040400000004200000000c818080280004fcffff"
                                       "3f000000000000000c00000088000000d00700004e564944494120436f72700002000000000000000100000007000000"
                                       "3600000060000000007074786173004375646120636f6d70696c6174696f6e20746f6f6c732c2072656c656173652031"
                                       "332e332c205631332e332e3733004275696c6420637564615f31332e332e7231332e332f636f6d70696c65722e333832"
                                       "34343137315f30002d6172636820736d5f383920000000000c00000008000000e80300004e564944494120436f727000"
                                       "0200590085000000042f0800090000000800000004110800090000000000000004120800090000000000000004660400"
                                       "030000000437040085000000040a080005000000600108000319080004170c00000000000000000000f02100031bff00"
                                       "035f0000041c04008000000000000000ffffffff00000000feffffff00000000fdffffff00000000fcffffff00000000"
                                       "730000000000000000000011250005364400000000000000020000000900000000000000000000000000000000000000"
                                       "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
                                       "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
                                       "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
                                       "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
                                       "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
                                       "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
                                       "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
                                       "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
                                       "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
                                       "00000000000000000000000000000000027a0100000a0000000f000000e40f000278050007000000000f000000e20f00"
                                       "247602ff00580000ff008e0700e20f00027a030000590000000f000000e20f00247400ff07000000ff008e0700e20f00"
                                       "b97a040000460000000a000000c60f0086790002050000000419100c00e80f00887300ff000400000008000000e20f00"
                                       "4d790000000000000000800300ea0f0047790000f0ffffffffff830300c00f0018790000000000000000000000c00f00"
                                       "18790000000000000000000000c00f0018790000000000000000000000c00f0018790000000000000000000000c00f00"
                                       "18790000000000000000000000c00f0018790000000000000000000000c00f0018790000000000000000000000c00f00"
                                       "18790000000000000000000000c00f0018790000000000000000000000c00f0018790000000000000000000000c00f00"
                                       "18790000000000000000000000c00f0018790000000000000000000000c00f0018790000000000000000000000c00f00"
                                       "18790000000000000000000000c00f000000000000000000000000000000000000000000000000000000000000000000"
                                       "000000000000000000000000000000000000000000000000000000000000000001000000030000000000000000000000"
                                       "000000000000000040000000000000000f01000000000000000000000000000001000000000000000000000000000000"
                                       "0b00000003000000000000000000000000000000000000004f0100000000000017010000000000000000000000000000"
                                       "010000000000000000000000000000001300000002000000000000000000000000000000000000006802000000000000"
                                       "f000000000000000020000000900000008000000000000001800000000000000b4000000010000000000000000000000"
                                       "000000000000000058030000000000007000000000000000000000000000000001000000000000000000000000000000"
                                       "290000000700000000000002000000000000000000000000c803000000000000a0000000000000000000000000000000"
                                       "040000000000000000000000000000003900000007000000000000010000000000000000000000006804000000000000"
                                       "200000000000000005000000000000000400000000000000000000000000000049000000000000700000000000000000"
                                       "000000000000000088040000000000002400000000000000030000000000000004000000000000000000000000000000"
                                       "600000000000007040000000000000000000000000000000ac040000000000004000000000000000030000000d000000"
                                       "04000000000000000000000000000000e40000000100007000000000000000000000000000000000ec04000000000000"
                                       "2000000000000000030000000000000004000000000000000800000000000000000100000b0000700000000000000000"
                                       "000000000000000010050000000000001000000000000000000000000000000008000000000000000800000000000000"
                                       "c10000000900000040000000000000000000000000000000200500000000000010000000000000000300000004000000"
                                       "080000000000000010000000000000008400000001000000420000000000000000000000000000003005000000000000"
                                       "6801000000000000000000000d0000000400000000000000000000000000000052000000010000000600000000000000"
                                       "000000000000000000070000000000008001000000000000030000000900000880000000000000000000000000000000"
                                       "71000000080000004300000000000000000000000000000080080000000000009001000000000000000000000d000000"
                                       "040000000000000000000000000000000600000005000000400c00000000000000000000000000000000000000000000"
                                       "e000000000000000e0000000000000000800000000000000010000000500000030050000000000000000000000000000"
                                       "000000000000000050030000000000005003000000000000080000000000000001000000060000008008000000000000"
                                       "000000000000000000000000000000000000000000000000900100000000000008000000000000000100000005000000"
                                       "400c00000000000000000000000000000000000000000000e000000000000000e0000000000000000800000000000000";
  const auto sharedSize = [](const char *hex, const char *architecture) {
    const auto image = decodeHex(hex);
    const gemstone_test::Environment target(gemstone::environment::TargetArch, architecture);
    const SharedLibrary library{cudaLibraryPath().c_str()};
    check(library.load<CUresult (*)(unsigned)>("cuInit")(0));
    CUcontext context = nullptr;
    check(library.load<CUresult (*)(CUcontext *, unsigned, CUdevice)>("cuCtxCreate_v2")(&context, 0, 0));
    CUmodule module = nullptr;
    check(library.load<CUresult (*)(CUmodule *, const void *)>("cuModuleLoadData")(&module, image.data()));
    CUfunction function = nullptr;
    check(library.load<CUresult (*)(CUfunction *, CUmodule, const char *)>("cuModuleGetFunction")(&function, module, "k_probe"));
    int shared = -1;
    check(library.load<CUresult (*)(int *, CUfunction_attribute, CUfunction)>("cuFuncGetAttribute")(
        &shared, CU_FUNC_ATTRIBUTE_SHARED_SIZE_BYTES, function));
    check(library.load<CUresult (*)(CUmodule)>("cuModuleUnload")(module));
    check(library.load<CUresult (*)(CUcontext)>("cuCtxDestroy_v2")(context));
    return shared;
  };
  CHECK(sharedSize(withReserveHex, "sm_90") == 400);
  CHECK(sharedSize(withoutReserveHex, "sm_89") == 400);
}
