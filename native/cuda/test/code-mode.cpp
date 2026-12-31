#include <algorithm>
#include <array>
#include <atomic>
#include <chrono>
#include <cstddef>
#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <filesystem>
#include <fstream>
#include <functional>
#include <ios>
#include <optional>
#include <string>
#include <thread>
#include <tuple>
#include <utility>
#include <vector>

#include <catch2/catch_test_macros.hpp>
#include <catch2/generators/catch_generators.hpp>
#include <cuda.h>
#include <cuda_runtime_api.h>

#include <gemstone/child_test.hpp>
#include <gemstone/environment.hpp>
#include <gemstone/process.hpp>
#include <gemstone/test_support.hpp>
#include <gemstone_target_limits.hpp>

#include "../../generated/rpc/gemstone_execution_rpc.hpp"
#include "../../rpc/test/rpc_fixture.hpp"
#include <environment_keys.hpp>

extern "C" CUresult cuCtxCreate_v2(CUcontext *context, unsigned flags, CUdevice device);
extern "C" cudaError_t __cudaGetKernel(cudaKernel_t *kernel, const void *hostFunction);
extern "C" cudaError_t __cudaLaunchKernel(cudaKernel_t kernel, dim3 grid, dim3 block, void **arguments, size_t sharedMemory,
                                          cudaStream_t stream);
#undef cuLinkCreate
#undef cuLinkAddData
extern "C" CUresult cuLinkCreate(unsigned, CUjit_option *, void **, CUlinkState *);
extern "C" CUresult cuLinkAddData(CUlinkState, CUjitInputType, void *, size_t, const char *, unsigned, CUjit_option *, void **);
extern "C" void **__cudaRegisterFatBinary(void *image);
extern "C" void __cudaUnregisterFatBinary(void **handle);
extern "C" void __cudaRegisterFunction(void **handle, const char *hostFunction, char *, const char *deviceName, int, uint3 *, uint3 *,
                                       dim3 *, dim3 *, int *);
extern "C" void __cudaRegisterVar(void **handle, const char *hostVariable, char *, const char *deviceName, int, size_t size, int, int);
extern "C" void __cudaRegisterManagedVar(void **handle, void **hostVarPtrAddress, char *deviceAddress, const char *deviceName, int,
                                         size_t size, int, int);
extern "C" char __cudaInitModule(void **handle);

namespace {

constexpr char FakeNvJitLinkLibrary[] = FAKE_NVJITLINK_LIBRARY;
constexpr char Ptx[] = ".version 8.0\n.target sm_89\n.address_size 64\n.visible .entry probe() { ret; }\n";

void store16(std::vector<uint8_t> &bytes, size_t offset, uint16_t value) { std::memcpy(bytes.data() + offset, &value, sizeof(value)); }

void store32(std::vector<uint8_t> &bytes, size_t offset, uint32_t value) { std::memcpy(bytes.data() + offset, &value, sizeof(value)); }

void store64(std::vector<uint8_t> &bytes, size_t offset, uint64_t value) { std::memcpy(bytes.data() + offset, &value, sizeof(value)); }

std::vector<uint8_t> minimalCubin() {
  std::vector<uint8_t> image(128);
  constexpr uint8_t magic[]{0x7f, 'E', 'L', 'F', 2, 1};
  std::copy(std::begin(magic), std::end(magic), image.begin());
  store16(image, 18, 190);
  store16(image, 52, 64);
  store64(image, 40, 64);
  store16(image, 58, 64);
  store16(image, 60, 1);
  return image;
}

void appendFatbinEntry(std::vector<uint8_t> &fatbin, uint16_t kind, int32_t target, const uint8_t *data, size_t size) {
  const auto entry = fatbin.size();
  fatbin.resize(entry + 64 + size);
  store16(fatbin, entry, kind);
  store32(fatbin, entry + 4, 64);
  store32(fatbin, entry + 8, static_cast<uint32_t>(size));
  store32(fatbin, entry + 16, static_cast<uint32_t>(size));
  store32(fatbin, entry + 28, static_cast<uint32_t>(target));
  std::copy(data, data + size, fatbin.data() + entry + 64);
}

std::vector<uint8_t> executableCubin() {
  auto image = minimalCubin();
  store64(image, 64 + 8, 6);
  store64(image, 64 + 32, 4);
  return image;
}

std::vector<uint8_t> mixedFatbin(const std::vector<uint8_t> &cubin) {
  std::vector<uint8_t> fatbin(16);
  store32(fatbin, 0, 0xba55ed50);
  store16(fatbin, 6, 16);
  appendFatbinEntry(fatbin, 1, 0, reinterpret_cast<const uint8_t *>(Ptx), sizeof(Ptx) - 1);
  appendFatbinEntry(fatbin, 2, 89, cubin.data(), cubin.size());
  store64(fatbin, 8, fatbin.size() - 16);
  return fatbin;
}

std::vector<uint8_t> metadataFatbin(const std::vector<uint8_t> &cubin) {
  std::vector<uint8_t> fatbin(16);
  store32(fatbin, 0, 0xba55ed50);
  store16(fatbin, 6, 16);
  appendFatbinEntry(fatbin, 2, 89, cubin.data(), cubin.size());
  store64(fatbin, 8, fatbin.size() - 16);
  return fatbin;
}

std::vector<uint8_t> cubinFatbin(int32_t target, const std::vector<uint8_t> &cubin) {
  std::vector<uint8_t> fatbin(16);
  store32(fatbin, 0, 0xba55ed50);
  store16(fatbin, 6, 16);
  appendFatbinEntry(fatbin, 2, target, cubin.data(), cubin.size());
  store64(fatbin, 8, fatbin.size() - 16);
  return fatbin;
}

std::vector<uint8_t> ptxFatbin(const char *text = Ptx) {
  std::vector<uint8_t> fatbin(16);
  store32(fatbin, 0, 0xba55ed50);
  store16(fatbin, 6, 16);
  appendFatbinEntry(fatbin, 1, 0, reinterpret_cast<const uint8_t *>(text), std::strlen(text));
  store64(fatbin, 8, fatbin.size() - 16);
  return fatbin;
}

// A fixture-backed context with one loaded module whose kernel takes a single allocation parameter.
class FailureSession {
public:
  explicit FailureSession(int device = 0, const char *target = "compute_89")
      : endpoint(fixture.endpoint()), rpcEndpoint(gemstone::environment::RpcEndpoint, endpoint.c_str()),
        rpcClient(gemstone::environment::RpcClientId, "42"), targetArch(gemstone::environment::TargetArch, target) {
    REQUIRE(cuInit(0) == CUDA_SUCCESS);
    REQUIRE(cuCtxCreate_v2(&context, 0, device) == CUDA_SUCCESS);
    REQUIRE(cuMemAlloc_v2(&allocation, 16) == CUDA_SUCCESS);
    fixture.kernelMetadata(8, 1, {{.width = 8, .offset = 0, .kind = 2, .containsPointers = 0}});
    fixture.expectAllocationArguments({{.alias = 0, .offset = 0}});
  }

  CUresult load(const void *image) { return cuModuleLoadData(&module, image); }

  void loadKernel(const void *image) {
    REQUIRE(load(image) == CUDA_SUCCESS);
    REQUIRE(cuModuleGetFunction(&function, module, "probe") == CUDA_SUCCESS);
  }

  CUresult launch() {
    fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0});
    void *arguments[]{&allocation};
    return cuLaunchKernel(function, 1, 1, 1, 1, 1, 1, 0, nullptr, arguments, nullptr);
  }

  gemstone_test::RpcFixture fixture;
  std::string endpoint;
  gemstone_test::Environment rpcEndpoint;
  gemstone_test::Environment rpcClient;
  gemstone_test::Environment targetArch;
  CUcontext context = nullptr;
  CUdeviceptr allocation = 0;
  CUmodule module = nullptr;
  CUfunction function = nullptr;
};

// Points the runtime at a stand-in nvJitLink that links up to the given number of PTX inputs into the executable cubin.
class FakeNvJitLink {
public:
  explicit FakeNvJitLink(const char *inputs)
      : directory("gemstone-nvjitlink-XXXXXX"), inputCount("FAKE_NVJITLINK_INPUTS", inputs),
        library(gemstone::environment::CudaNvjitlinkLibraryFile, FakeNvJitLinkLibrary) {
    REQUIRE(directory);
    const auto cubin = executableCubin();
    const auto cubinPath = directory.file("probe.cubin");
    REQUIRE(gemstone::writeFile(cubinPath, cubin.data(), cubin.size()));
    cubinFile.emplace("FAKE_NVJITLINK_CUBIN", cubinPath.c_str());
  }

private:
  gemstone::TemporaryDirectory directory;
  gemstone_test::Environment inputCount;
  gemstone_test::Environment library;
  std::optional<gemstone_test::Environment> cubinFile;
};

constexpr std::array<unsigned char, 16> RuntimeInterfaceId{0x6b, 0xd5, 0xfb, 0x6c, 0x5b, 0xf4, 0xe7, 0x4a,
                                                           0x89, 0x87, 0xd9, 0x39, 0x12, 0xfd, 0x9d, 0xf9};

CUresult loadAsStaticRuntime(CUmodule *module, const std::vector<uint8_t> &fatbin) {
  const void *table = nullptr;
  REQUIRE(cuGetExportTable(&table, reinterpret_cast<const CUuuid *>(RuntimeInterfaceId.data())) == CUDA_SUCCESS);
  struct {
    uint32_t magic;
    uint32_t version;
    const void *data;
    const void *prelinked;
  } const wrapper{.magic = 0x466243b1, .version = 1, .data = fatbin.data(), .prelinked = nullptr};
  return reinterpret_cast<CUresult (*)(CUmodule *, const void *)>(static_cast<void *const *>(table)[1])(module, &wrapper);
}

std::vector<uint8_t> cubinOfArch(uint8_t arch) {
  auto image = executableCubin();
  image[48] = arch;
  return image;
}

std::vector<uint8_t> managedCubin() {
  std::vector<uint8_t> image(344);
  constexpr uint8_t magic[]{0x7f, 'E', 'L', 'F', 2, 1};
  constexpr char names[] = "\0value\0plain";
  std::copy(std::begin(magic), std::end(magic), image.begin());
  store16(image, 18, 190);
  image[48] = 89;
  store16(image, 52, 64);
  store64(image, 40, 64);
  store16(image, 58, 64);
  store16(image, 60, 3);
  store32(image, 128 + 4, 3);
  store64(image, 128 + 24, 256);
  store64(image, 128 + 32, sizeof(names));
  store32(image, 192 + 4, 2);
  store64(image, 192 + 24, 272);
  store64(image, 192 + 32, 72);
  store32(image, 192 + 40, 1);
  store64(image, 192 + 56, 24);
  std::memcpy(image.data() + 256, names, sizeof(names));
  store32(image, 296, 1);
  image[300] = 1;
  image[301] = 4;
  store32(image, 320, 7);
  image[324] = 1;
  return image;
}

constexpr char ModuleManagedPtx[] = ".version 8.0\n.target sm_89\n.address_size 64\n"
                                    ".global .attribute(.managed) .align 4 .u32 value = 7;\n.global .align 4 .u32 plain = 3;\n"
                                    ".visible .entry probe() { ret; }\n";

void describeModuleManaged(gemstone_test::RpcFixture &fixture) {
  fixture.programCatalogue({{.name = "probe", .linkageName = "probe"}},
                           {{.name = "value", .virtualAddress = 0x100, .size = 4, .pointerOffsets = {}},
                            {.name = "plain", .virtualAddress = 0x104, .size = 4, .pointerOffsets = {}}});
  fixture.describeGlobal("value", 4, {7, 0, 0, 0});
  fixture.describeGlobal("plain", 4, {3, 0, 0, 0});
  fixture.expectGlobalBinding("value", 0, {});
  fixture.expectGlobalBinding("plain", 0, {});
}

template <class T> T pointerAttribute(CUpointer_attribute attribute, CUdeviceptr pointer) {
  T value{};
  CAPTURE(static_cast<int>(attribute));
  REQUIRE(cuPointerGetAttribute(&value, attribute, pointer) == CUDA_SUCCESS);
  return value;
}

void checkModuleManagedPointer(CUdeviceptr pointer, size_t size) {
  CHECK(pointerAttribute<unsigned>(CU_POINTER_ATTRIBUTE_IS_MANAGED, pointer) == 1);
  CHECK(pointerAttribute<unsigned>(CU_POINTER_ATTRIBUTE_MEMORY_TYPE, pointer) == CU_MEMORYTYPE_DEVICE);
  CHECK(pointerAttribute<CUcontext>(CU_POINTER_ATTRIBUTE_CONTEXT, pointer) == nullptr);
  CHECK(pointerAttribute<int>(CU_POINTER_ATTRIBUTE_DEVICE_ORDINAL, pointer) == 0);
  CHECK(pointerAttribute<CUdeviceptr>(CU_POINTER_ATTRIBUTE_DEVICE_POINTER, pointer) == pointer);
  CHECK(pointerAttribute<CUdeviceptr>(CU_POINTER_ATTRIBUTE_HOST_POINTER, pointer) == pointer);
  CHECK(pointerAttribute<CUdeviceptr>(CU_POINTER_ATTRIBUTE_RANGE_START_ADDR, pointer) == pointer);
  CHECK(pointerAttribute<size_t>(CU_POINTER_ATTRIBUTE_RANGE_SIZE, pointer) == size);
  CHECK(pointerAttribute<unsigned>(CU_POINTER_ATTRIBUTE_MAPPED, pointer) == 1);
  CHECK(pointerAttribute<unsigned>(CU_POINTER_ATTRIBUTE_SYNC_MEMOPS, pointer) == 1);
  CHECK(cuMemFree_v2(pointer) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemFreeHost(reinterpret_cast<void *>(pointer)) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemHostUnregister(reinterpret_cast<void *>(pointer)) == CUDA_ERROR_INVALID_VALUE);
}

std::pair<unsigned, int> primaryState() {
  unsigned flags = 99;
  int active = -1;
  REQUIRE(cuDevicePrimaryCtxGetState(0, &flags, &active) == CUDA_SUCCESS);
  return {flags, active};
}

int primaryReferences() {
  int released = 0;
  while (released < 8 && cuDevicePrimaryCtxRelease_v2(0) == CUDA_SUCCESS)
    ++released;
  return released;
}

CUcontext currentContextNow() {
  CUcontext context = nullptr;
  REQUIRE(cuCtxGetCurrent(&context) == CUDA_SUCCESS);
  return context;
}

CUcontext retainedPrimary() {
  CUcontext context = nullptr;
  REQUIRE(cuDevicePrimaryCtxRetain(&context, 0) == CUDA_SUCCESS);
  return context;
}

void *runtimeAllocation() {
  void *pointer = nullptr;
  REQUIRE(cudaMalloc(&pointer, 64) == cudaSuccess);
  return pointer;
}

void delayedHostFunction(void *ran) {
  std::this_thread::sleep_for(std::chrono::milliseconds(200));
  static_cast<std::atomic<bool> *>(ran)->store(true);
}

constexpr uint8_t Relocatable = 1;
constexpr uint8_t Executable = 2;

std::vector<uint8_t> linkerCubin(uint8_t arch, uint8_t type) {
  auto image = cubinOfArch(arch);
  image[16] = type;
  return image;
}

std::vector<uint8_t> newerPtxFatbin() {
  auto fatbin = ptxFatbin(".version 9.3\n.target sm_120\n.address_size 64\n.visible .entry probe() { ret; }\n");
  store32(fatbin, 16 + 28, 120);
  return fatbin;
}

std::vector<uint8_t> withCubin(std::vector<uint8_t> fatbin, uint8_t arch, const std::vector<uint8_t> &cubin) {
  appendFatbinEntry(fatbin, 2, arch, cubin.data(), cubin.size());
  store64(fatbin, 8, fatbin.size() - 16);
  return fatbin;
}

struct DeviceBinaries {
  const char *target;
  std::vector<uint8_t> runs;
  std::vector<uint8_t> refused;
};

constexpr char ManagedPtx[] = ".version 8.0\n.target sm_89\n.address_size 64\n.global .align 4 .u32 managed_counter;\n"
                              ".visible .entry probe() { ret; }\n";

void describeManagedCounter(gemstone_test::RpcFixture &fixture) {
  fixture.programCatalogue({{.name = "probe", .linkageName = "probe"}},
                           {{.name = "managed_counter", .virtualAddress = 0x100, .size = 4, .pointerOffsets = {}}});
  fixture.describeGlobal("managed_counter", 4, {7, 0, 0, 0});
  fixture.expectGlobalBinding("managed_counter", 0, {});
}

constexpr char ExitCaseVariable[] = "CUDA_TEST_EXIT_CASE";
enum class ContextAtExit { Live, Reset, Destroyed };
void **exitFatBinary = nullptr;
void unregisterAtExit() { __cudaUnregisterFatBinary(exitFatBinary); }

void registerFatBinaryUntilExit(bool registeredFirst, ContextAtExit ending) {
  static gemstone_test::RpcFixture fixture;
  static const std::string endpoint = fixture.endpoint();
  static const gemstone_test::Environment rpcEndpoint(gemstone::environment::RpcEndpoint, endpoint.c_str());
  static const gemstone_test::Environment rpcClient(gemstone::environment::RpcClientId, "42");
  static const gemstone_test::Environment targetArch(gemstone::environment::TargetArch, "compute_89");
  static auto fatbin = ptxFatbin(ManagedPtx);
  static int *hostPointer = nullptr;
  static char hostProbe = 0;
  exitFatBinary = __cudaRegisterFatBinary(fatbin.data());
  __cudaRegisterManagedVar(exitFatBinary, reinterpret_cast<void **>(&hostPointer), nullptr, "managed_counter", 0, sizeof(int), 0, 0);
  __cudaRegisterFunction(exitFatBinary, &hostProbe, nullptr, "probe", 0, nullptr, nullptr, nullptr, nullptr, nullptr);
  if (registeredFirst) REQUIRE(std::atexit(unregisterAtExit) == 0);
  CUcontext owner = nullptr;
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  if (ending == ContextAtExit::Destroyed) REQUIRE(cuCtxCreate_v2(&owner, 0, 0) == CUDA_SUCCESS);
  describeManagedCounter(fixture);
  cudaFuncAttributes attributes{};
  REQUIRE(cudaFuncGetAttributes(&attributes, &hostProbe) == cudaSuccess);
  REQUIRE(hostPointer != nullptr);
  if (!registeredFirst) REQUIRE(std::atexit(unregisterAtExit) == 0);
  if (ending == ContextAtExit::Reset) REQUIRE(cuDevicePrimaryCtxReset_v2(0) == CUDA_SUCCESS);
  if (ending == ContextAtExit::Destroyed) REQUIRE(cuCtxDestroy_v2(owner) == CUDA_SUCCESS);
}

// cuda.h spells these as C-style casts of integers
void *const LaunchParamBufferPointer = reinterpret_cast<void *>(uintptr_t{0x1});
void *const LaunchParamBufferSize = reinterpret_cast<void *>(uintptr_t{0x2});

} // namespace

TEST_CASE("CUDA legacy linker symbols preserve every PTX input", "[cuda][code-mode]") {
  const gemstone_test::Environment codeMode(gemstone::environment::CudaCodeMode, "ptx");
  CUlinkState state = nullptr;
  REQUIRE(cuLinkCreate(0, nullptr, nullptr, &state) == CUDA_SUCCESS);
  std::string first(Ptx);
  std::string second = ".visible .entry second() { ret; }\n";
  REQUIRE(cuLinkAddData(state, CU_JIT_INPUT_PTX, first.data(), first.size() + 1, nullptr, 0, nullptr, nullptr) == CUDA_SUCCESS);
  REQUIRE(cuLinkAddData_v2(state, CU_JIT_INPUT_PTX, second.data(), second.size() + 1, nullptr, 0, nullptr, nullptr) == CUDA_SUCCESS);
  void *image = nullptr;
  size_t size = 0;
  REQUIRE(cuLinkComplete(state, &image, &size) == CUDA_SUCCESS);
  const auto expected = first + '\n' + second;
  CHECK(std::string(static_cast<const char *>(image)) == expected);
  CHECK(size == expected.size());
  CHECK(cuLinkDestroy(state) == CUDA_SUCCESS);
}

TEST_CASE("CUDA legacy linker fatbin PTX inputs keep their text", "[cuda][code-mode]") {
  const gemstone_test::Environment codeMode(gemstone::environment::CudaCodeMode, "ptx");
  CUlinkState state = nullptr;
  REQUIRE(cuLinkCreate(0, nullptr, nullptr, &state) == CUDA_SUCCESS);
  auto fatbin = ptxFatbin();
  REQUIRE(cuLinkAddData(state, CU_JIT_INPUT_FATBINARY, fatbin.data(), fatbin.size(), nullptr, 0, nullptr, nullptr) == CUDA_SUCCESS);
  void *image = nullptr;
  size_t size = 0;
  REQUIRE(cuLinkComplete(state, &image, &size) == CUDA_SUCCESS);
  CHECK(std::string(static_cast<const char *>(image)) == Ptx);
  CHECK(size == std::strlen(Ptx));
  CHECK(cuLinkDestroy(state) == CUDA_SUCCESS);
}

TEST_CASE("CUDA SASS routes compile PTX modules with nvJitLink", "[cuda][code-mode]") {
  const FakeNvJitLink jit("1");
  const gemstone_test::Environment codeMode(gemstone::environment::CudaCodeMode, "sass");
  FailureSession session;
  session.loadKernel(Ptx);
  CHECK(session.fixture.lastProgramImage() == executableCubin());
  CHECK(session.launch() == CUDA_SUCCESS);
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
  CHECK(session.fixture.launches.load() == 1);
}

TEST_CASE("CUDA SASS routes compile PTX older than the relocatable compile floor", "[cuda][code-mode]") {
  const FakeNvJitLink jit("1");
  const gemstone_test::Environment codeMode(gemstone::environment::CudaCodeMode, "sass");
  FailureSession session;
  session.loadKernel(".version 3.0\n.target sm_20\n.address_size 64\n.visible .entry probe() { ret; }\n");
  CHECK(session.fixture.lastProgramImage() == executableCubin());
  CHECK(session.load(".version 1.4\n.target sm_10, map_f64_to_f32\n.entry probe() { ret; }\n") == CUDA_SUCCESS);
  CHECK(session.launch() == CUDA_SUCCESS);
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
}

TEST_CASE("CUDA SASS routes link one PTX input into a cubin", "[cuda][code-mode]") {
  const FakeNvJitLink jit("1");
  const gemstone_test::Environment codeMode(gemstone::environment::CudaCodeMode, "sass");
  FailureSession session;
  CUlinkState state = nullptr;
  REQUIRE(cuLinkCreate(0, nullptr, nullptr, &state) == CUDA_SUCCESS);
  std::string ptx(Ptx);
  REQUIRE(cuLinkAddData(state, CU_JIT_INPUT_PTX, ptx.data(), ptx.size() + 1, nullptr, 0, nullptr, nullptr) == CUDA_SUCCESS);
  void *image = nullptr;
  size_t size = 0;
  REQUIRE(cuLinkComplete(state, &image, &size) == CUDA_SUCCESS);
  const auto cubin = executableCubin();
  REQUIRE(size == cubin.size());
  CHECK(std::equal(cubin.begin(), cubin.end(), static_cast<const uint8_t *>(image)));
  session.loadKernel(image);
  CHECK(session.launch() == CUDA_SUCCESS);
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
  CHECK(cuLinkDestroy(state) == CUDA_SUCCESS);
}

TEST_CASE("CUDA SASS routes link several PTX inputs into a cubin", "[cuda][code-mode]") {
  const FakeNvJitLink jit("2");
  const gemstone_test::Environment codeMode(gemstone::environment::CudaCodeMode, "sass");
  FailureSession session;
  CUlinkState state = nullptr;
  REQUIRE(cuLinkCreate(0, nullptr, nullptr, &state) == CUDA_SUCCESS);
  std::string ptx(Ptx);
  REQUIRE(cuLinkAddData(state, CU_JIT_INPUT_PTX, ptx.data(), ptx.size() + 1, nullptr, 0, nullptr, nullptr) == CUDA_SUCCESS);
  std::string second = ".version 8.0\n.target sm_89\n.address_size 64\n.visible .entry second() { ret; }\n";
  REQUIRE(cuLinkAddData(state, CU_JIT_INPUT_PTX, second.data(), second.size() + 1, nullptr, 0, nullptr, nullptr) == CUDA_SUCCESS);
  void *image = nullptr;
  size_t size = 0;
  REQUIRE(cuLinkComplete(state, &image, &size) == CUDA_SUCCESS);
  const auto cubin = executableCubin();
  REQUIRE(size == cubin.size());
  CHECK(std::equal(cubin.begin(), cubin.end(), static_cast<const uint8_t *>(image)));
  session.loadKernel(image);
  CHECK(session.launch() == CUDA_SUCCESS);
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
  CHECK(cuLinkDestroy(state) == CUDA_SUCCESS);
}

TEST_CASE("CUDA SASS routes reject a PTX target above the device when adding link data", "[cuda][code-mode]") {
  const FakeNvJitLink jit("1");
  const gemstone_test::Environment codeMode(gemstone::environment::CudaCodeMode, "sass");
  FailureSession session;
  const gemstone_test::Environment unsupported(gemstone::environment::TargetArch, "sm_70");
  const auto loads = session.fixture.programLoads.load();
  CHECK(session.load(Ptx) == CUDA_ERROR_NO_BINARY_FOR_GPU);
  std::vector<char> log(4096);
  log[0] = 0;
  CUjit_option options[] = {CU_JIT_ERROR_LOG_BUFFER, CU_JIT_ERROR_LOG_BUFFER_SIZE_BYTES};
  void *values[] = {log.data(), reinterpret_cast<void *>(log.size())};
  CUlinkState state = nullptr;
  REQUIRE(cuLinkCreate_v2(2, options, values, &state) == CUDA_SUCCESS);
  std::string ptx(Ptx);
  CHECK(cuLinkAddData(state, CU_JIT_INPUT_PTX, ptx.data(), ptx.size() + 1, nullptr, 0, nullptr, nullptr) == CUDA_ERROR_INVALID_PTX);
  CHECK(std::string(log.data()) == "ptxas fatal   : SM version specified by .target is higher than default SM version assumed\n");
  CHECK(session.fixture.programLoads.load() == loads);
  CHECK(cuLinkDestroy(state) == CUDA_SUCCESS);
}

TEST_CASE("CUDA module loads fill both JIT logs and report their lengths", "[cuda][code-mode]") {
  const FailureSession session;
  const auto cubin = executableCubin();
  struct Logs {
    std::array<char, 64> info{};
    std::array<char, 64> error{};
    size_t infoSize = 0;
    size_t errorSize = 0;
    CUresult status = CUDA_SUCCESS;
  };
  const auto load = [](const void *image, size_t capacity) {
    Logs logs;
    logs.info.fill('x');
    logs.error.fill('x');
    CUjit_option options[] = {CU_JIT_INFO_LOG_BUFFER_SIZE_BYTES, CU_JIT_INFO_LOG_BUFFER, CU_JIT_ERROR_LOG_BUFFER,
                              CU_JIT_ERROR_LOG_BUFFER_SIZE_BYTES};
    void *values[] = {reinterpret_cast<void *>(capacity), logs.info.data(), logs.error.data(), reinterpret_cast<void *>(capacity)};
    CUmodule module = nullptr;
    logs.status = cuModuleLoadDataEx(&module, image, 4, options, values);
    logs.infoSize = reinterpret_cast<size_t>(values[0]);
    logs.errorSize = reinterpret_cast<size_t>(values[3]);
    if (logs.status == CUDA_SUCCESS) CHECK(cuModuleUnload(module) == CUDA_SUCCESS);
    return logs;
  };

  for (const void *image : {static_cast<const void *>(Ptx), static_cast<const void *>(cubin.data())}) {
    for (const size_t capacity : {size_t{64}, size_t{1}}) {
      const auto logs = load(image, capacity);
      REQUIRE(logs.status == CUDA_SUCCESS);
      CHECK(logs.info[0] == '\0');
      CHECK(logs.info[1] == 'x');
      CHECK(logs.error[0] == '\0');
      CHECK(logs.error[1] == 'x');
      CHECK(logs.infoSize == 0);
      CHECK(logs.errorSize == 0);
    }
    const auto logs = load(image, 0);
    CHECK(logs.info[0] == 'x');
    CHECK(logs.error[0] == 'x');
    CHECK(logs.infoSize == 0);
    CHECK(logs.errorSize == 0);
  }

  constexpr char invalid[] = ".version 3.1\n.target sm_999\n.address_size 64";
  for (const size_t capacity : {size_t{64}, size_t{8}}) {
    const auto logs = load(invalid, capacity);
    CHECK(logs.status == CUDA_ERROR_INVALID_PTX);
    CHECK(logs.info[0] == '\0');
    CHECK(logs.infoSize == 0);
    CHECK(logs.errorSize == capacity - 1);
    CHECK(logs.error[capacity - 1] == '\0');
  }
}

TEST_CASE("CUDA SASS routes reject an invalid PTX target when adding link data", "[cuda][code-mode]") {
  const gemstone_test::Environment codeMode(gemstone::environment::CudaCodeMode, "sass");
  const FailureSession session;
  const auto add = [&](const char *target, const char *expected) {
    std::vector<char> log(4096);
    log[0] = 0;
    CUjit_option options[] = {CU_JIT_ERROR_LOG_BUFFER, CU_JIT_ERROR_LOG_BUFFER_SIZE_BYTES};
    void *values[] = {log.data(), reinterpret_cast<void *>(log.size())};
    std::string ptx = std::string(".version 3.1\n.target ") + target + "\n.address_size 64";
    CUlinkState state = nullptr;
    REQUIRE(cuLinkCreate_v2(2, options, values, &state) == CUDA_SUCCESS);
    CHECK(cuLinkAddData_v2(state, CU_JIT_INPUT_PTX, ptx.data(), ptx.size(), "dummy", 0, nullptr, nullptr) == CUDA_ERROR_INVALID_PTX);
    CHECK(std::string(log.data()) == expected);
    CHECK(cuLinkDestroy(state) == CUDA_SUCCESS);
  };
  add("sm_999",
      "ptxas application ptx input, line 2; fatal   : Unsupported .target 'sm_999'\nptxas fatal   : Ptx assembly aborted due to errors\n");
  add("sm_90", "ptxas fatal   : SM version specified by .target is higher than default SM version assumed\n");
}

TEST_CASE("CUDA SASS routes map nvJitLink compile failures to driver errors", "[cuda][code-mode]") {
  const gemstone_test::Environment codeMode(gemstone::environment::CudaCodeMode, "sass");
  const FakeNvJitLink jit("1");
  FailureSession session;
  CHECK(session.load(".version 99.0\n.target sm_89\n.address_size 64\n.visible .entry probe() { ret; }\n")
        == CUDA_ERROR_UNSUPPORTED_PTX_VERSION);
  CHECK(session.load(".version 8.0\n.target sm_89\n.address_size 64\n.visible .func probe() { ret; }\n") == CUDA_ERROR_INVALID_PTX);
}

TEST_CASE("CUDA functions from a cubin report the architecture of that cubin", "[cuda][code-mode]") {
  const gemstone_test::Environment codeMode(gemstone::environment::CudaCodeMode, GENERATE("ptx", "sass"));
  FailureSession session;
  const gemstone_test::Environment device(gemstone::environment::TargetArch, "sm_87");
  const auto fatbin = cubinFatbin(86, executableCubin());
  session.loadKernel(fatbin.data());
  int version = 0;
  REQUIRE(cuFuncGetAttribute(&version, CU_FUNC_ATTRIBUTE_BINARY_VERSION, session.function) == CUDA_SUCCESS);
  CHECK(version == 86);
  REQUIRE(cuFuncGetAttribute(&version, CU_FUNC_ATTRIBUTE_PTX_VERSION, session.function) == CUDA_SUCCESS);
  CHECK(version == 86);
}

TEST_CASE("CUDA SASS routes without nvJitLink report a missing JIT compiler", "[cuda][code-mode]") {
  const gemstone_test::Environment codeMode(gemstone::environment::CudaCodeMode, "sass");
  const gemstone_test::Environment compiler(gemstone::environment::CudaNvjitlinkLibraryFile, nullptr);
  FailureSession session;
  CHECK(session.load(Ptx) == CUDA_ERROR_JIT_COMPILER_NOT_FOUND);
  CUlinkState state = nullptr;
  REQUIRE(cuLinkCreate(0, nullptr, nullptr, &state) == CUDA_SUCCESS);
  std::string ptx(Ptx);
  REQUIRE(cuLinkAddData(state, CU_JIT_INPUT_PTX, ptx.data(), ptx.size() + 1, nullptr, 0, nullptr, nullptr) == CUDA_SUCCESS);
  void *image = nullptr;
  size_t size = 0;
  CHECK(cuLinkComplete(state, &image, &size) == CUDA_ERROR_JIT_COMPILER_NOT_FOUND);
  CHECK(cuLinkDestroy(state) == CUDA_SUCCESS);
}

TEST_CASE("CUDA linked-binary wrappers keep an executable cubin over metadata stubs", "[cuda][code-mode]") {
  gemstone_test::RpcFixture fixture;
  const auto endpoint = fixture.endpoint();
  const gemstone_test::Environment rpcEndpoint(gemstone::environment::RpcEndpoint, endpoint.c_str());
  const gemstone_test::Environment rpcClient(gemstone::environment::RpcClientId, "42");
  const gemstone_test::Environment targetArch(gemstone::environment::TargetArch, "compute_89");
  const gemstone_test::Environment codeMode(gemstone::environment::CudaCodeMode, "sass");
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  CUcontext context = nullptr;
  REQUIRE(cuCtxCreate_v2(&context, 0, 0) == CUDA_SUCCESS);

  const auto executable = executableCubin();
  const auto linked = metadataFatbin(executable);
  const auto stub = metadataFatbin(minimalCubin());
  const void *prelinked[]{stub.data(), nullptr};
  struct {
    int32_t magic;
    int32_t version;
    const void *data;
    const void *const *prelinked;
  } wrapper{.magic = 0x466243b1, .version = 2, .data = linked.data(), .prelinked = prelinked};
  CUmodule module = nullptr;
  REQUIRE(cuModuleLoadData(&module, &wrapper) == CUDA_SUCCESS);
  CHECK(fixture.lastProgramImage() == executable);
  REQUIRE(cuModuleUnload(module) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA loads a module from a cubin file", "[cuda][code-mode]") {
  gemstone_test::RpcFixture fixture;
  const auto endpoint = fixture.endpoint();
  const gemstone_test::Environment rpcEndpoint(gemstone::environment::RpcEndpoint, endpoint.c_str());
  const gemstone_test::Environment rpcClient(gemstone::environment::RpcClientId, "42");
  const gemstone_test::Environment targetArch(gemstone::environment::TargetArch, "compute_89");
  const gemstone_test::Environment codeMode(gemstone::environment::CudaCodeMode, "sass");
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  CUcontext context = nullptr;
  REQUIRE(cuCtxCreate_v2(&context, 0, 0) == CUDA_SUCCESS);

  const auto cubin = executableCubin();
  const auto path = std::filesystem::temp_directory_path() / "gemstone-cuda-module-load.cubin";
  {
    std::ofstream file(path, std::ios::binary);
    file.write(reinterpret_cast<const char *>(cubin.data()), static_cast<std::streamsize>(cubin.size()));
  }
  CUmodule module = nullptr;
  REQUIRE(cuModuleLoad(&module, path.string().c_str()) == CUDA_SUCCESS);
  CHECK(fixture.lastProgramImage() == cubin);
  REQUIRE(cuModuleUnload(module) == CUDA_SUCCESS);
  std::filesystem::remove(path);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA PTX routes run the device cubin when a fatbin carries only newer PTX", "[cuda][code-mode]") {
  gemstone_test::RpcFixture fixture;
  const auto endpoint = fixture.endpoint();
  const gemstone_test::Environment rpcEndpoint(gemstone::environment::RpcEndpoint, endpoint.c_str());
  const gemstone_test::Environment rpcClient(gemstone::environment::RpcClientId, "42");
  const gemstone_test::Environment targetArch(gemstone::environment::TargetArch, "compute_89");
  const gemstone_test::Environment codeMode(gemstone::environment::CudaCodeMode, "ptx");
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  CUcontext context = nullptr;
  REQUIRE(cuCtxCreate_v2(&context, 0, 0) == CUDA_SUCCESS);

  constexpr char newerPtx[] = ".version 9.3\n.target sm_120\n.address_size 64\n.visible .entry newer() { ret; }\n";
  const auto cubin = executableCubin();
  const auto fatbinOf = [&](int cubinTarget, bool compatiblePtx) {
    std::vector<uint8_t> fatbin(16);
    store32(fatbin, 0, 0xba55ed50);
    store16(fatbin, 6, 16);
    if (compatiblePtx) appendFatbinEntry(fatbin, 1, 89, reinterpret_cast<const uint8_t *>(Ptx), sizeof(Ptx) - 1);
    appendFatbinEntry(fatbin, 1, 120, reinterpret_cast<const uint8_t *>(newerPtx), sizeof(newerPtx) - 1);
    appendFatbinEntry(fatbin, 2, cubinTarget, cubin.data(), cubin.size());
    store64(fatbin, 8, fatbin.size() - 16);
    return fatbin;
  };
  const auto loaded = [&](const std::vector<uint8_t> &fatbin) {
    CUmodule module = nullptr;
    REQUIRE(cuModuleLoadData(&module, fatbin.data()) == CUDA_SUCCESS);
    auto image = fixture.lastProgramImage();
    REQUIRE(cuModuleUnload(module) == CUDA_SUCCESS);
    return image;
  };
  const auto text = [](std::string_view ptx) { return std::vector<uint8_t>(ptx.begin(), ptx.end()); };

  CHECK(loaded(fatbinOf(89, false)) == cubin);
  CHECK(loaded(fatbinOf(86, false)) == cubin);
  CHECK(loaded(fatbinOf(89, true)) == text(Ptx));
  CUmodule rejected = nullptr;
  CHECK(cuModuleLoadData(&rejected, fatbinOf(75, false).data()) == CUDA_ERROR_NO_BINARY_FOR_GPU);
  CHECK(cuModuleLoadData(&rejected, fatbinOf(90, false).data()) == CUDA_ERROR_NO_BINARY_FOR_GPU);
  CHECK(cuModuleLoadData(&rejected, newerPtxFatbin().data()) == CUDA_ERROR_NO_BINARY_FOR_GPU);
  CHECK(loadAsStaticRuntime(&rejected, newerPtxFatbin()) == CUDA_ERROR_NO_BINARY_FOR_GPU);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA strict code modes reject wrong kinds and select matching fatbin images", "[cuda][code-mode]") {
  gemstone_test::RpcFixture fixture;
  const auto endpoint = fixture.endpoint();
  const gemstone_test::Environment rpcEndpoint(gemstone::environment::RpcEndpoint, endpoint.c_str());
  const gemstone_test::Environment rpcClient(gemstone::environment::RpcClientId, "42");
  const gemstone_test::Environment targetArch(gemstone::environment::TargetArch, "compute_89");
  std::optional<gemstone_test::Environment> codeMode;
  const auto setCodeMode = [&](const char *mode) { codeMode.emplace(gemstone::environment::CudaCodeMode, mode); };

  setCodeMode("cubin");
  CHECK((cuInit(0) == CUDA_ERROR_NOT_INITIALIZED));
  setCodeMode(nullptr);
  REQUIRE((cuInit(0) == CUDA_SUCCESS));
  CUcontext context = nullptr;
  REQUIRE((cuCtxCreate_v2(&context, 0, 0) == CUDA_SUCCESS));

  CUdeviceptr allocation = 0;
  constexpr size_t bytes = 37;
  REQUIRE(cuMemAlloc_v2(&allocation, bytes) == CUDA_SUCCESS);
  CUdeviceptr base = 0;
  size_t size = 0;
  REQUIRE(cuMemGetAddressRange_v2(&base, &size, allocation + bytes - 1) == CUDA_SUCCESS);
  CHECK(base == allocation);
  CHECK(size == bytes);
  CHECK(cuMemGetAddressRange_v2(nullptr, &size, allocation) == CUDA_SUCCESS);
  CHECK(cuMemGetAddressRange_v2(&base, nullptr, allocation) == CUDA_SUCCESS);
  CHECK(cuMemGetAddressRange_v2(nullptr, nullptr, allocation) == CUDA_SUCCESS);
  CHECK(cuMemGetAddressRange_v2(&base, &size, allocation + bytes) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuMemFree_v2(allocation) == CUDA_SUCCESS);
  CHECK(cuMemGetAddressRange_v2(&base, &size, allocation) == CUDA_ERROR_INVALID_VALUE);

  const auto cubin = minimalCubin();
  const auto fatbin = mixedFatbin(cubin);
  const auto metadataOnlyFatbin = metadataFatbin(cubin);
  std::string const ptx(Ptx);
  const auto loadsBefore = fixture.programLoads.load();

  setCodeMode("sass");
  CUmodule module = nullptr;
  CHECK((cuModuleLoadData(&module, ptx.c_str()) == CUDA_ERROR_JIT_COMPILER_NOT_FOUND));
  CHECK((module == nullptr));
  CHECK(fixture.programLoads.load() == loadsBefore);

  setCodeMode("ptx");
  module = nullptr;
  REQUIRE((cuModuleLoadData(&module, cubin.data()) == CUDA_SUCCESS));
  CHECK((module != nullptr));
  CHECK(fixture.lastProgramImage().front() == 0x7f);
  REQUIRE((cuModuleUnload(module) == CUDA_SUCCESS));

  module = nullptr;
  REQUIRE((cuModuleLoadData(&module, ptx.c_str()) == CUDA_SUCCESS));
  CHECK((module != nullptr));
  CHECK(fixture.lastProgramImage().front() == static_cast<uint8_t>('.'));
  REQUIRE((cuModuleUnload(module) == CUDA_SUCCESS));

  setCodeMode("sass");
  module = nullptr;
  REQUIRE((cuModuleLoadData(&module, cubin.data()) == CUDA_SUCCESS));
  CHECK((module != nullptr));
  CHECK(fixture.lastProgramImage().front() == 0x7f);
  REQUIRE((cuModuleUnload(module) == CUDA_SUCCESS));

  module = nullptr;
  CHECK((cuModuleLoadData(&module, ptx.c_str()) == CUDA_ERROR_JIT_COMPILER_NOT_FOUND));
  CHECK((module == nullptr));

  setCodeMode("ptx");
  module = nullptr;
  REQUIRE((cuModuleLoadFatBinary(&module, fatbin.data()) == CUDA_SUCCESS));
  CHECK((module != nullptr));
  CHECK(fixture.lastProgramImage().front() == static_cast<uint8_t>('.'));
  REQUIRE((cuModuleUnload(module) == CUDA_SUCCESS));

  setCodeMode("sass");
  module = nullptr;
  REQUIRE((cuModuleLoadFatBinary(&module, fatbin.data()) == CUDA_SUCCESS));
  CHECK((module != nullptr));
  CHECK(fixture.lastProgramImage().front() == 0x7f);
  REQUIRE((cuModuleUnload(module) == CUDA_SUCCESS));

  const auto loadsBeforeMetadata = fixture.programLoads.load();
  module = nullptr;
  REQUIRE((cuModuleLoadFatBinary(&module, metadataOnlyFatbin.data()) == CUDA_SUCCESS));
  CHECK((module != nullptr));
  const auto metadataImage = fixture.lastProgramImage();
  CHECK(std::string(metadataImage.begin(), metadataImage.end()) == ".version 9.3\n.target sm_89\n.address_size 64\n");
  REQUIRE((cuModuleUnload(module) == CUDA_SUCCESS));

  module = nullptr;
  CHECK((cuModuleLoadData(&module, ptx.c_str()) == CUDA_ERROR_JIT_COMPILER_NOT_FOUND));
  CHECK((module == nullptr));
  CHECK(fixture.programLoads.load() == loadsBeforeMetadata + 1);

  CUlibrary metadataLibrary = nullptr;
  REQUIRE((cuLibraryLoadData(&metadataLibrary, metadataOnlyFatbin.data(), nullptr, nullptr, 0, nullptr, nullptr, 0) == CUDA_SUCCESS));
  const auto metadataLibraryImage = fixture.lastProgramImage();
  CHECK(std::string(metadataLibraryImage.begin(), metadataLibraryImage.end()) == ".version 9.3\n.target sm_89\n.address_size 64\n");
  REQUIRE((cuLibraryUnload(metadataLibrary) == CUDA_SUCCESS));

  setCodeMode("ptx");
  module = nullptr;
  REQUIRE((cuModuleLoadDataEx(&module, fatbin.data(), 0, nullptr, nullptr) == CUDA_SUCCESS));
  CHECK(fixture.lastProgramImage().front() == static_cast<uint8_t>('.'));
  REQUIRE((cuModuleUnload(module) == CUDA_SUCCESS));

  setCodeMode("sass");
  module = nullptr;
  REQUIRE((cuModuleLoadDataEx(&module, fatbin.data(), 0, nullptr, nullptr) == CUDA_SUCCESS));
  CHECK(fixture.lastProgramImage().front() == 0x7f);
  REQUIRE((cuModuleUnload(module) == CUDA_SUCCESS));

  CUlibrary library = nullptr;
  CHECK((cuLibraryLoadData(&library, nullptr, nullptr, nullptr, 0, nullptr, nullptr, 0) == CUDA_ERROR_INVALID_VALUE));
  CHECK((library == nullptr));

  setCodeMode("ptx");
  library = nullptr;
  REQUIRE((cuLibraryLoadData(&library, fatbin.data(), nullptr, nullptr, 0, nullptr, nullptr, 0) == CUDA_SUCCESS));
  CHECK(fixture.lastProgramImage().front() == static_cast<uint8_t>('.'));
  REQUIRE((cuLibraryUnload(library) == CUDA_SUCCESS));

  setCodeMode("sass");
  library = nullptr;
  REQUIRE((cuLibraryLoadData(&library, fatbin.data(), nullptr, nullptr, 0, nullptr, nullptr, 0) == CUDA_SUCCESS));
  CHECK(fixture.lastProgramImage().front() == 0x7f);
  REQUIRE((cuLibraryUnload(library) == CUDA_SUCCESS));

  library = nullptr;
  CHECK((cuLibraryLoadData(&library, ptx.c_str(), nullptr, nullptr, 0, nullptr, nullptr, 0) == CUDA_ERROR_JIT_COMPILER_NOT_FOUND));
  CHECK((library == nullptr));

  setCodeMode("ptx");
  REQUIRE((cuModuleLoadData(&module, ptx.c_str()) == CUDA_SUCCESS));
  CUfunction clustered = nullptr;
  REQUIRE((cuModuleGetFunction(&clustered, module, "probe") == CUDA_SUCCESS));
  CHECK((cuFuncSetAttribute(clustered, CU_FUNC_ATTRIBUTE_REQUIRED_CLUSTER_WIDTH, 17) == CUDA_SUCCESS));
  CHECK((cuFuncSetAttribute(clustered, CU_FUNC_ATTRIBUTE_REQUIRED_CLUSTER_WIDTH, 2) == CUDA_SUCCESS));
  REQUIRE((cuFuncSetAttribute(clustered, CU_FUNC_ATTRIBUTE_REQUIRED_CLUSTER_WIDTH, 1) == CUDA_SUCCESS));
  int clusterWidth = -1;
  REQUIRE((cuFuncGetAttribute(&clusterWidth, CU_FUNC_ATTRIBUTE_REQUIRED_CLUSTER_WIDTH, clustered) == CUDA_SUCCESS));
  CHECK(clusterWidth == 1);
  CUlaunchAttribute attribute{};
  attribute.id = CU_LAUNCH_ATTRIBUTE_CLUSTER_DIMENSION;
  attribute.value.clusterDim = {.x = 2, .y = 1, .z = 1};
  CUlaunchConfig config{};
  config.gridDimX = 2;
  config.gridDimY = config.gridDimZ = config.blockDimX = config.blockDimY = config.blockDimZ = 1;
  config.attrs = &attribute;
  config.numAttrs = 1;
  size_t sharedForOne = 0;
  size_t sharedForTwo = 0;
  REQUIRE((cuOccupancyAvailableDynamicSMemPerBlock(&sharedForOne, clustered, 1, 256) == CUDA_SUCCESS));
  REQUIRE((cuOccupancyAvailableDynamicSMemPerBlock(&sharedForTwo, clustered, 2, 256) == CUDA_SUCCESS));
  CHECK(sharedForTwo < sharedForOne);
  CHECK((cuOccupancyAvailableDynamicSMemPerBlock(&sharedForOne, clustered, 0, 256) == CUDA_ERROR_INVALID_VALUE));
  CHECK((cuOccupancyAvailableDynamicSMemPerBlock(&sharedForOne, clustered, 2, 1024) == CUDA_ERROR_INVALID_VALUE));
  config.gridDimX = 3;
  CHECK((cuLaunchKernelEx(&config, clustered, nullptr, nullptr) == CUDA_ERROR_INVALID_CLUSTER_SIZE));
  attribute.value.clusterDim = {.x = 17, .y = 1, .z = 1};
  config.gridDimX = 17;
  CHECK((cuLaunchKernelEx(&config, clustered, nullptr, nullptr) == CUDA_ERROR_INVALID_CLUSTER_SIZE));
  REQUIRE((cuFuncSetAttribute(clustered, CU_FUNC_ATTRIBUTE_REQUIRED_CLUSTER_WIDTH, 0) == CUDA_SUCCESS));
  attribute.value.clusterDim = {.x = 3, .y = 1, .z = 1};
  config.gridDimX = 3;
  config.gridDimY = 1024;
  config.blockDimX = 128;
  config.sharedMemBytes = 98304; // Exact cuBLAS Hopper catalogue capacity probe.
  int activeClusters = -1;
  CHECK((cuOccupancyMaxActiveClusters(&activeClusters, clustered, &config) == CUDA_ERROR_INVALID_CLUSTER_SIZE));
  attribute.value.clusterDim = {.x = 1, .y = 1, .z = 1};
  CHECK((cuOccupancyMaxActiveClusters(&activeClusters, clustered, &config) == CUDA_ERROR_INVALID_CLUSTER_SIZE));
  attribute.value.clusterDim = {.x = 2, .y = 1, .z = 1};
  CHECK((cuOccupancyMaxActiveClusters(&activeClusters, clustered, &config) == CUDA_ERROR_INVALID_CLUSTER_SIZE));
  attribute.value.clusterDim = {.x = 0, .y = 1, .z = 1};
  CHECK((cuLaunchKernelEx(&config, clustered, nullptr, nullptr) == CUDA_ERROR_INVALID_CLUSTER_SIZE));
  config.attrs = nullptr;
  CHECK((cuLaunchKernelEx(&config, clustered, nullptr, nullptr) == CUDA_ERROR_INVALID_VALUE));
  REQUIRE((cuModuleUnload(module) == CUDA_SUCCESS));

  setCodeMode("ptx");
  library = nullptr;
  REQUIRE((cuLibraryLoadData(&library, cubin.data(), nullptr, nullptr, 0, nullptr, nullptr, 0) == CUDA_SUCCESS));
  CUkernel kernel = nullptr;
  REQUIRE((cuLibraryGetKernel(&kernel, library, "probe") == CUDA_SUCCESS));
  CUfunction function = nullptr;
  REQUIRE((cuKernelGetFunction(&function, kernel) == CUDA_SUCCESS));
  CHECK((function != nullptr));
  REQUIRE((cuLibraryGetModule(&module, library) == CUDA_SUCCESS));
  REQUIRE((cuModuleGetFunction(&function, module, "probe") == CUDA_SUCCESS));
  CHECK((function != nullptr));
  void *arguments[]{nullptr};
  config.attrs = nullptr;
  config.numAttrs = 0;
  REQUIRE((cuLibraryUnload(library) == CUDA_SUCCESS));

  // The fixture uses kind 2 for allocation parameters; the gap checks ABI offsets.
  fixture.kernelMetadata(
      24, 2, {{.width = 8, .offset = 0, .kind = 2, .containsPointers = 0}, {.width = 8, .offset = 16, .kind = 2, .containsPointers = 0}});
  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0});
  fixture.expectAllocationArguments({{.alias = 0, .offset = 0}, {.alias = 0, .offset = 4}});
  REQUIRE(cuModuleLoadData(&module, ptx.c_str()) == CUDA_SUCCESS);
  REQUIRE(cuModuleGetFunction(&function, module, "probe") == CUDA_SUCCESS);
  REQUIRE(cuMemAlloc_v2(&allocation, bytes) == CUDA_SUCCESS);
  std::vector<uint8_t> packed(24, 0xff);
  store64(packed, 0, allocation);
  store64(packed, 16, allocation + 4);
  size_t packedSize = packed.size();
  void *extra[]{LaunchParamBufferSize, &packedSize, LaunchParamBufferPointer, packed.data(), CU_LAUNCH_PARAM_END};
  const auto launches = fixture.launches.load();
  CHECK(cuLaunchKernel(function, 1, 1, 1, 1, 1, 1, 0, nullptr, arguments, extra) == CUDA_ERROR_INVALID_VALUE);
  --packedSize;
  CHECK(cuLaunchKernel(function, 1, 1, 1, 1, 1, 1, 0, nullptr, nullptr, extra) == CUDA_ERROR_INVALID_VALUE);
  CHECK(fixture.launches.load() == launches);
  ++packedSize;
  REQUIRE(cuLaunchKernel(function, 1, 1, 1, 1, 1, 1, 0, nullptr, nullptr, extra) == CUDA_SUCCESS);
  REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS);
  CHECK(fixture.launches.load() == launches + 1);
  REQUIRE(cuMemFree_v2(allocation) == CUDA_SUCCESS);
  REQUIRE(cuModuleUnload(module) == CUDA_SUCCESS);

  CHECK((cuCtxDestroy_v2(context) == CUDA_SUCCESS));
}

TEST_CASE("CUDA architecture- and family-specific targets report their compute capability", "[cuda][code-mode]") {
  gemstone_test::RpcFixture const fixture;
  const auto endpoint = fixture.endpoint();
  const gemstone_test::Environment rpcEndpoint(gemstone::environment::RpcEndpoint, endpoint.c_str());
  const gemstone_test::Environment rpcClient(gemstone::environment::RpcClientId, "42");
  for (const auto &[target, major, minor] :
       {std::tuple{"sm_90a", 9, 0}, std::tuple{"sm_100f", 10, 0}, std::tuple{"sm_103a", 10, 3}, std::tuple{"compute_120f", 12, 0}}) {
    const gemstone_test::Environment targetArch(gemstone::environment::TargetArch, target);
    REQUIRE((cuInit(0) == CUDA_SUCCESS));
    int value = 0;
    REQUIRE((cuDeviceGetAttribute(&value, CU_DEVICE_ATTRIBUTE_COMPUTE_CAPABILITY_MAJOR, 0) == CUDA_SUCCESS));
    CHECK(value == major);
    REQUIRE((cuDeviceGetAttribute(&value, CU_DEVICE_ATTRIBUTE_COMPUTE_CAPABILITY_MINOR, 0) == CUDA_SUCCESS));
    CHECK(value == minor);
  }
}

alignas(8) static uint8_t loadedObjectFatbin[1024];

TEST_CASE("CUDA libraries in loaded objects upload on first lookup", "[cuda][code-mode]") {
  FailureSession const session;
  const auto image = ptxFatbin();
  REQUIRE(image.size() <= sizeof(loadedObjectFatbin));
  std::copy(image.begin(), image.end(), loadedObjectFatbin);
  const auto loadsBefore = session.fixture.programLoads.load();

  CUlibrary unused = nullptr;
  REQUIRE((cuLibraryLoadData(&unused, loadedObjectFatbin, nullptr, nullptr, 0, nullptr, nullptr, 0) == CUDA_SUCCESS));
  CHECK(session.fixture.programLoads.load() == loadsBefore);
  REQUIRE((cuLibraryUnload(unused) == CUDA_SUCCESS));
  CHECK(session.fixture.programLoads.load() == loadsBefore);

  CUlibrary library = nullptr;
  REQUIRE((cuLibraryLoadData(&library, loadedObjectFatbin, nullptr, nullptr, 0, nullptr, nullptr, 0) == CUDA_SUCCESS));
  CUkernel kernel = nullptr;
  REQUIRE((cuLibraryGetKernel(&kernel, library, "probe") == CUDA_SUCCESS));
  CHECK(session.fixture.programLoads.load() == loadsBefore + 1);
  CHECK((cuLibraryUnload(library) == CUDA_SUCCESS));
}

TEST_CASE("CUDA host shadows absent from the device image do not block function attributes", "[cuda][code-mode]") {
  FailureSession session;
  auto fatbin = ptxFatbin();
  void **handle = __cudaRegisterFatBinary(fatbin.data());
  REQUIRE(handle != nullptr);
  char shadow[16]{};
  char hostProbe = 0;
  __cudaRegisterVar(handle, shadow, nullptr, "missing_shadow", 0, sizeof(shadow), 0, 0);
  __cudaRegisterFunction(handle, &hostProbe, nullptr, "probe", 0, nullptr, nullptr, nullptr, nullptr, nullptr);
  session.fixture.rejectNext(gemstone::execution::operation::DescribeGlobal, gemstone::execution::FailureKind::NotFound);
  cudaFuncAttributes attributes{};
  CHECK(cudaFuncGetAttributes(&attributes, &hostProbe) == cudaSuccess);
  CHECK(attributes.ptxVersion == 89);
  CHECK(attributes.binaryVersion == 89);
  __cudaUnregisterFatBinary(handle);
}

TEST_CASE("CUDA symbol queries and copies reach a registered device variable", "[cuda][code-mode]") {
  FailureSession session;
  auto fatbin = ptxFatbin();
  void **handle = __cudaRegisterFatBinary(fatbin.data());
  REQUIRE(handle != nullptr);
  alignas(16) int hostShadow[4]{};
  __cudaRegisterVar(handle, reinterpret_cast<const char *>(hostShadow), nullptr, "device_values", 0, sizeof(hostShadow), 0, 0);
  session.fixture.describeGlobal("device_values", sizeof(hostShadow));
  session.fixture.expectGlobalBinding("device_values", 0, {});

  void *address = nullptr;
  REQUIRE(cudaGetSymbolAddress(&address, hostShadow) == cudaSuccess);
  CHECK(address != nullptr);
  size_t size = 0;
  REQUIRE(cudaGetSymbolSize(&size, hostShadow) == cudaSuccess);
  const size_t shadowBytes = sizeof(hostShadow);
  CHECK(size == shadowBytes);

  alignas(16) int source[4] = {1, -2, 3, -4};
  REQUIRE(cudaMemcpyToSymbol(hostShadow, source, sizeof(source), 0, cudaMemcpyHostToDevice) == cudaSuccess);
  alignas(16) int destination[4]{};
  REQUIRE(cudaMemcpyFromSymbol(destination, hostShadow, sizeof(destination), 0, cudaMemcpyDeviceToHost) == cudaSuccess);
  for (int i = 0; i < 4; i++)
    CHECK(destination[i] == source[i]);

  alignas(16) int partial[2]{};
  REQUIRE(cudaMemcpyFromSymbol(partial, hostShadow, sizeof(partial), 2 * sizeof(int), cudaMemcpyDeviceToHost) == cudaSuccess);
  CHECK(partial[0] == source[2]);
  CHECK(partial[1] == source[3]);

  CHECK(cudaMemcpyFromSymbol(destination, hostShadow, sizeof(destination), 8, cudaMemcpyDeviceToHost) == cudaErrorInvalidValue);

  int *managed = nullptr;
  REQUIRE(cudaMallocManaged(reinterpret_cast<void **>(&managed), sizeof(source), cudaMemAttachGlobal) == cudaSuccess);
  cudaStream_t stream = nullptr;
  REQUIRE(cudaStreamCreate(&stream) == cudaSuccess);
  std::atomic_bool open{false};
  const auto hold = [](void *state) {
    const auto deadline = std::chrono::steady_clock::now() + gemstone_test::scaled(std::chrono::seconds(5));
    while (!static_cast<std::atomic_bool *>(state)->load() && std::chrono::steady_clock::now() < deadline)
      std::this_thread::sleep_for(std::chrono::milliseconds(1));
  };

  std::fill_n(managed, 4, 5);
  REQUIRE(cudaLaunchHostFunc(stream, hold, &open) == cudaSuccess);
  REQUIRE(cudaMemcpyToSymbolAsync(hostShadow, managed, sizeof(source), 0, cudaMemcpyDefault, stream) == cudaSuccess);
  CHECK(cudaStreamQuery(stream) == cudaErrorNotReady);
  std::fill_n(managed, 4, 6);
  open = true;
  REQUIRE(cudaStreamSynchronize(stream) == cudaSuccess);
  REQUIRE(cudaMemcpyFromSymbol(destination, hostShadow, sizeof(destination), 0, cudaMemcpyDeviceToHost) == cudaSuccess);
  CHECK(std::all_of(destination, destination + 4, [](int value) { return value == 6; }));

  std::fill_n(managed, 4, 0);
  open = false;
  REQUIRE(cudaLaunchHostFunc(stream, hold, &open) == cudaSuccess);
  REQUIRE(cudaMemcpyFromSymbolAsync(managed, hostShadow, sizeof(source), 0, cudaMemcpyDefault, stream) == cudaSuccess);
  CHECK(cudaStreamQuery(stream) == cudaErrorNotReady);
  open = true;
  REQUIRE(cudaStreamSynchronize(stream) == cudaSuccess);
  CHECK(std::all_of(managed, managed + 4, [](int value) { return value == 6; }));

  REQUIRE(cudaStreamDestroy(stream) == cudaSuccess);
  REQUIRE(cudaFree(managed) == cudaSuccess);
  __cudaUnregisterFatBinary(handle);
}

TEST_CASE("CUDA symbol async copies validate addresses and symbols at call time, as on an RTX 4060 Ti", "[cuda][code-mode]") {
  FailureSession session;
  auto fatbin = ptxFatbin();
  void **handle = __cudaRegisterFatBinary(fatbin.data());
  REQUIRE(handle != nullptr);
  alignas(16) int hostShadow[4]{};
  alignas(16) int host[4] = {1, -2, 3, -4};
  alignas(16) int unregistered[4]{};
  __cudaRegisterVar(handle, reinterpret_cast<const char *>(hostShadow), nullptr, "device_values", 0, sizeof(hostShadow), 0, 0);
  session.fixture.describeGlobal("device_values", sizeof(hostShadow));
  session.fixture.expectGlobalBinding("device_values", 0, {});
  cudaStream_t stream = nullptr;
  REQUIRE(cudaStreamCreate(&stream) == cudaSuccess);
  void *const device = reinterpret_cast<void *>(session.allocation);
  const auto checkTo = [&](const void *source, cudaMemcpyKind kind) {
    CHECK(cudaMemcpyToSymbolAsync(hostShadow, source, 16, 0, kind, stream) == cudaSuccess);
    CHECK(cudaStreamSynchronize(stream) == cudaSuccess);
    CHECK(cudaMemcpyToSymbolAsync(hostShadow, nullptr, 16, 0, kind, stream) == cudaErrorInvalidValue);
    CHECK(cudaStreamSynchronize(stream) == cudaSuccess);
    CHECK(cudaMemcpyToSymbolAsync(hostShadow, source, 0, 0, kind, stream) == cudaSuccess);
    CHECK(cudaStreamSynchronize(stream) == cudaSuccess);
    CHECK(cudaMemcpyToSymbolAsync(hostShadow, nullptr, 0, 0, kind, stream) == cudaSuccess);
    CHECK(cudaStreamSynchronize(stream) == cudaSuccess);
  };
  const auto checkFrom = [&](void *destination, cudaMemcpyKind kind) {
    CHECK(cudaMemcpyFromSymbolAsync(destination, hostShadow, 16, 0, kind, stream) == cudaSuccess);
    CHECK(cudaStreamSynchronize(stream) == cudaSuccess);
    CHECK(cudaMemcpyFromSymbolAsync(nullptr, hostShadow, 16, 0, kind, stream) == cudaErrorInvalidValue);
    CHECK(cudaStreamSynchronize(stream) == cudaSuccess);
    CHECK(cudaMemcpyFromSymbolAsync(destination, hostShadow, 0, 0, kind, stream) == cudaSuccess);
    CHECK(cudaStreamSynchronize(stream) == cudaSuccess);
    CHECK(cudaMemcpyFromSymbolAsync(nullptr, hostShadow, 0, 0, kind, stream) == cudaSuccess);
    CHECK(cudaStreamSynchronize(stream) == cudaSuccess);
  };
  checkTo(host, cudaMemcpyHostToDevice);
  checkTo(device, cudaMemcpyDeviceToDevice);
  checkTo(host, cudaMemcpyDefault);
  checkFrom(host, cudaMemcpyDeviceToHost);
  checkFrom(device, cudaMemcpyDeviceToDevice);
  checkFrom(host, cudaMemcpyDefault);
  for (const cudaMemcpyKind kind : {cudaMemcpyHostToDevice, cudaMemcpyDeviceToDevice, cudaMemcpyDefault}) {
    CHECK(cudaMemcpyToSymbolAsync(nullptr, host, 16, 0, kind, stream) == cudaErrorInvalidSymbol);
    CHECK(cudaMemcpyToSymbolAsync(unregistered, host, 16, 0, kind, stream) == cudaErrorInvalidSymbol);
    CHECK(cudaMemcpyToSymbolAsync(nullptr, nullptr, 16, 0, kind, stream) == cudaErrorInvalidSymbol);
    CHECK(cudaMemcpyToSymbolAsync(nullptr, host, 0, 0, kind, stream) == cudaSuccess);
    CHECK(cudaStreamSynchronize(stream) == cudaSuccess);
    CHECK(cudaMemcpyToSymbolAsync(unregistered, host, 0, 0, kind, stream) == cudaSuccess);
    CHECK(cudaStreamSynchronize(stream) == cudaSuccess);
    CHECK(cudaMemcpyToSymbolAsync(hostShadow, host, 0, 64, kind, stream) == cudaSuccess);
    CHECK(cudaStreamSynchronize(stream) == cudaSuccess);
  }
  for (const cudaMemcpyKind kind : {cudaMemcpyDeviceToHost, cudaMemcpyDeviceToDevice, cudaMemcpyDefault}) {
    CHECK(cudaMemcpyFromSymbolAsync(host, nullptr, 16, 0, kind, stream) == cudaErrorInvalidSymbol);
    CHECK(cudaMemcpyFromSymbolAsync(host, unregistered, 16, 0, kind, stream) == cudaErrorInvalidSymbol);
    CHECK(cudaMemcpyFromSymbolAsync(nullptr, nullptr, 16, 0, kind, stream) == cudaErrorInvalidSymbol);
    CHECK(cudaMemcpyFromSymbolAsync(host, nullptr, 0, 0, kind, stream) == cudaSuccess);
    CHECK(cudaStreamSynchronize(stream) == cudaSuccess);
    CHECK(cudaMemcpyFromSymbolAsync(host, unregistered, 0, 0, kind, stream) == cudaSuccess);
    CHECK(cudaStreamSynchronize(stream) == cudaSuccess);
    CHECK(cudaMemcpyFromSymbolAsync(host, hostShadow, 0, 64, kind, stream) == cudaSuccess);
    CHECK(cudaStreamSynchronize(stream) == cudaSuccess);
  }
  CHECK(cudaStreamDestroy(stream) == cudaSuccess);
  __cudaUnregisterFatBinary(handle);
}

TEST_CASE("CUDA symbol sync copies validate addresses and symbols at call time, as on an RTX 4060 Ti", "[cuda][code-mode]") {
  FailureSession session;
  auto fatbin = ptxFatbin();
  void **handle = __cudaRegisterFatBinary(fatbin.data());
  REQUIRE(handle != nullptr);
  alignas(16) int hostShadow[4]{};
  alignas(16) int host[4] = {1, -2, 3, -4};
  alignas(16) int unregistered[4]{};
  __cudaRegisterVar(handle, reinterpret_cast<const char *>(hostShadow), nullptr, "device_values", 0, sizeof(hostShadow), 0, 0);
  session.fixture.describeGlobal("device_values", sizeof(hostShadow));
  session.fixture.expectGlobalBinding("device_values", 0, {});
  void *const device = reinterpret_cast<void *>(session.allocation);
  for (const cudaMemcpyKind kind : {cudaMemcpyHostToDevice, cudaMemcpyDeviceToDevice, cudaMemcpyDefault}) {
    const void *const source = kind == cudaMemcpyDeviceToDevice ? device : host;
    CHECK(cudaMemcpyToSymbol(hostShadow, source, 16, 0, kind) == cudaSuccess);
    CHECK(cudaMemcpyToSymbol(hostShadow, nullptr, 16, 0, kind) == cudaErrorInvalidValue);
    CHECK(cudaMemcpyToSymbol(hostShadow, source, 0, 0, kind) == cudaSuccess);
    CHECK(cudaMemcpyToSymbol(hostShadow, nullptr, 0, 0, kind) == cudaSuccess);
    CHECK(cudaMemcpyToSymbol(hostShadow, source, 0, 64, kind) == cudaSuccess);
    CHECK(cudaMemcpyToSymbol(nullptr, source, 16, 0, kind) == cudaErrorInvalidSymbol);
    CHECK(cudaMemcpyToSymbol(unregistered, source, 16, 0, kind) == cudaErrorInvalidSymbol);
    CHECK(cudaMemcpyToSymbol(nullptr, nullptr, 16, 0, kind) == cudaErrorInvalidSymbol);
    CHECK(cudaMemcpyToSymbol(nullptr, source, 0, 0, kind) == cudaSuccess);
    CHECK(cudaMemcpyToSymbol(unregistered, source, 0, 0, kind) == cudaSuccess);
  }
  for (const cudaMemcpyKind kind : {cudaMemcpyDeviceToHost, cudaMemcpyDeviceToDevice, cudaMemcpyDefault}) {
    void *const destination = kind == cudaMemcpyDeviceToDevice ? device : host;
    CHECK(cudaMemcpyFromSymbol(destination, hostShadow, 16, 0, kind) == cudaSuccess);
    CHECK(cudaMemcpyFromSymbol(nullptr, hostShadow, 16, 0, kind) == cudaErrorInvalidValue);
    CHECK(cudaMemcpyFromSymbol(destination, hostShadow, 0, 0, kind) == cudaSuccess);
    CHECK(cudaMemcpyFromSymbol(nullptr, hostShadow, 0, 0, kind) == cudaSuccess);
    CHECK(cudaMemcpyFromSymbol(destination, hostShadow, 0, 64, kind) == cudaSuccess);
    CHECK(cudaMemcpyFromSymbol(destination, nullptr, 16, 0, kind) == cudaErrorInvalidSymbol);
    CHECK(cudaMemcpyFromSymbol(destination, unregistered, 16, 0, kind) == cudaErrorInvalidSymbol);
    CHECK(cudaMemcpyFromSymbol(nullptr, nullptr, 16, 0, kind) == cudaErrorInvalidSymbol);
    CHECK(cudaMemcpyFromSymbol(destination, nullptr, 0, 0, kind) == cudaSuccess);
    CHECK(cudaMemcpyFromSymbol(destination, unregistered, 0, 0, kind) == cudaSuccess);
  }
  CHECK(cudaMemcpyToSymbol(hostShadow, host, 32, 0, cudaMemcpyHostToDevice) == cudaErrorInvalidValue);
  CHECK(cudaMemcpyToSymbol(hostShadow, host, 16, 64, cudaMemcpyHostToDevice) == cudaErrorInvalidValue);
  CHECK(cudaMemcpyFromSymbol(host, hostShadow, 32, 0, cudaMemcpyDeviceToHost) == cudaErrorInvalidValue);
  CHECK(cudaMemcpyFromSymbol(host, hostShadow, 16, 64, cudaMemcpyDeviceToHost) == cudaErrorInvalidValue);
  __cudaUnregisterFatBinary(handle);
}

TEST_CASE("CUDA registered variables keep the initialiser of the device image", "[cuda][code-mode]") {
  FailureSession session;
  constexpr char constantPtx[] = ".version 8.0\n.target sm_89\n.address_size 64\n.visible .const .align 4 .u32 weight = 7;\n"
                                 ".visible .entry probe() { ret; }\n";
  auto fatbin = ptxFatbin(constantPtx);
  void **handle = __cudaRegisterFatBinary(fatbin.data());
  REQUIRE(handle != nullptr);
  session.fixture.programCatalogue({{.name = "probe", .linkageName = "probe"}},
                                   {{.name = "weight", .virtualAddress = 0x100, .size = 4, .pointerOffsets = {}}});
  session.fixture.describeGlobal("weight", 4, {7, 0, 0, 0});
  session.fixture.expectGlobalBinding("weight", 0, {});
  unsigned hostShadow = 0;
  __cudaRegisterVar(handle, reinterpret_cast<const char *>(&hostShadow), nullptr, "weight", 0, sizeof(hostShadow), 1, 0);

  unsigned copied = 0;
  REQUIRE(cudaMemcpyFromSymbol(&copied, &hostShadow, sizeof(copied), 0, cudaMemcpyDeviceToHost) == cudaSuccess);
  CHECK(copied == 7);
  __cudaUnregisterFatBinary(handle);
}

TEST_CASE("CUDA runtime launches of a kernel absent from the device image report a missing symbol", "[cuda][code-mode]") {
  FailureSession session;
  session.fixture.missingKernel("absent");
  auto fatbin = ptxFatbin();
  void **handle = __cudaRegisterFatBinary(fatbin.data());
  REQUIRE(handle != nullptr);
  char hostProbe = 0;
  __cudaRegisterFunction(handle, &hostProbe, nullptr, "absent", 0, nullptr, nullptr, nullptr, nullptr, nullptr);
  cudaKernel_t kernel = nullptr;
  CHECK(__cudaGetKernel(&kernel, &hostProbe) == cudaErrorSymbolNotFound);
  CHECK(__cudaLaunchKernel(kernel, dim3(1), dim3(1), nullptr, 0, nullptr) == cudaErrorSymbolNotFound);
  CHECK(cudaGetLastError() == cudaErrorSymbolNotFound);
  __cudaUnregisterFatBinary(handle);
}

TEST_CASE("CUDA refused allocations report exhausted memory and clear the caller's pointer", "[cuda][code-mode]") {
  FailureSession session;
  constexpr size_t beyondDevice = size_t{1} << 40;
  constexpr size_t beyondHost = size_t{1} << 50;
  CUdeviceptr driver = session.allocation;
  CHECK(cuMemAlloc_v2(&driver, beyondDevice) == CUDA_ERROR_OUT_OF_MEMORY);
  CHECK(driver == 0);

  void *pointer = &session;
  session.fixture.rejectNext(gemstone::execution::operation::RegisterAllocationAddress, gemstone::execution::FailureKind::OutOfResources);
  CHECK(cudaMalloc(&pointer, 4096) == cudaErrorMemoryAllocation);
  CHECK(pointer == nullptr);

  pointer = &session;
  size_t pitch = 0;
  CHECK(cudaMallocPitch(&pointer, &pitch, 1U << 20, 1U << 20) == cudaErrorMemoryAllocation);
  CHECK(pointer == nullptr);
  CHECK(pitch == size_t{1} << 20);

  pointer = &session;
  CHECK(cudaMallocAsync(&pointer, beyondDevice, nullptr) == cudaErrorMemoryAllocation);
  CHECK(pointer == nullptr);

  pointer = &session;
  CHECK(cudaMallocManaged(&pointer, beyondHost, cudaMemAttachGlobal) == cudaErrorMemoryAllocation);
  CHECK(pointer == nullptr);
}

TEST_CASE("CUDA allocations stop at the server's device memory budget", "[cuda][code-mode]") {
  const gemstone_test::Environment budget(gemstone::environment::DeviceMemoryBytes, "16777216");
  const FailureSession session;
  size_t total = 0;
  REQUIRE(cuDeviceTotalMem_v2(&total, 0) == CUDA_SUCCESS);
  CHECK((total == (size_t{16} << 20)));
  CUdeviceptr first = 0;
  CUdeviceptr second = 0;
  REQUIRE(cuMemAlloc_v2(&first, size_t{10} << 20) == CUDA_SUCCESS);
  CHECK(cuMemAlloc_v2(&second, size_t{10} << 20) == CUDA_ERROR_OUT_OF_MEMORY);
  CHECK(second == 0);
  REQUIRE(cuMemFree_v2(first) == CUDA_SUCCESS);
}

TEST_CASE("CUDA transfers report the server's exhausted memory with its reason", "[cuda][code-mode]") {
  namespace operation = gemstone::execution::operation;
  FailureSession session;
  std::array<uint32_t, 16> host{};
  const auto refused = [&](auto rejected, auto &&transfer) {
    session.fixture.rejectNext(rejected, gemstone::execution::FailureKind::OutOfResources);
    gemstone_test::StandardErrorCapture capture;
    const auto status = transfer();
    const auto printed = capture.restore();
    CHECK((status == CUDA_ERROR_OUT_OF_MEMORY));
    CHECK((printed.contains(" rejected")));
  };
  CUdeviceptr device = 0;
  CUdeviceptr peer = 0;
  REQUIRE((cuMemAlloc_v2(&device, sizeof(host)) == CUDA_SUCCESS));
  REQUIRE((cuMemAlloc_v2(&peer, sizeof(host)) == CUDA_SUCCESS));
  refused(operation::WriteAllocation, [&] { return cuMemcpyHtoD_v2(device, host.data(), sizeof(host)); });
  refused(operation::WriteAllocation, [&] { return cuMemsetD32_v2(device, 1, host.size()); });
  refused(operation::WriteAllocation, [&] { return cuMemcpyDtoD_v2(peer, device, sizeof(host)); });
  refused(operation::ReadAllocation, [&] { return cuMemcpyDtoH_v2(host.data(), device, sizeof(host)); });
  CUDA_MEMCPY2D rows{};
  rows.srcMemoryType = CU_MEMORYTYPE_HOST;
  rows.srcHost = host.data();
  rows.srcPitch = 32;
  rows.dstMemoryType = CU_MEMORYTYPE_DEVICE;
  rows.dstDevice = device;
  rows.dstPitch = 32;
  rows.WidthInBytes = 16;
  rows.Height = 2;
  refused(operation::WriteAllocationRectangle, [&] { return cuMemcpy2D_v2(&rows); });
  rows.srcMemoryType = CU_MEMORYTYPE_DEVICE;
  rows.srcDevice = device;
  rows.dstMemoryType = CU_MEMORYTYPE_HOST;
  rows.dstHost = host.data();
  refused(operation::ReadAllocationRectangle, [&] { return cuMemcpy2D_v2(&rows); });
  REQUIRE((cuMemFree_v2(peer) == CUDA_SUCCESS));
  REQUIRE((cuMemFree_v2(device) == CUDA_SUCCESS));
}

TEST_CASE("CUDA host stubs launch through the runtime entry point", "[cuda][code-mode]") {
  FailureSession session;
  auto fatbin = ptxFatbin();
  void **handle = __cudaRegisterFatBinary(fatbin.data());
  REQUIRE(handle != nullptr);
  char hostProbe = 0;
  __cudaRegisterFunction(handle, &hostProbe, nullptr, "probe", 0, nullptr, nullptr, nullptr, nullptr, nullptr);
  session.fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0});
  void *arguments[]{&session.allocation};
  CHECK(cudaLaunchKernel(&hostProbe, dim3(1), dim3(1), arguments, 0, nullptr) == cudaSuccess);
  CHECK(cudaDeviceSynchronize() == cudaSuccess);
  CHECK(session.fixture.kernelBuilds == 1);
  char unregistered = 0;
  CHECK(cudaLaunchKernel(&unregistered, dim3(1), dim3(1), arguments, 0, nullptr) == cudaErrorInvalidValue);

  session.fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0});
  cudaLaunchConfig_t config{};
  config.gridDim = dim3(1);
  config.blockDim = dim3(1);
  CHECK(cudaLaunchKernelExC(&config, &hostProbe, arguments) == cudaSuccess);
  CHECK(cudaDeviceSynchronize() == cudaSuccess);
  CHECK(session.fixture.kernelBuilds == 1);
  CHECK(cudaLaunchKernelExC(&config, &unregistered, arguments) == cudaErrorInvalidValue);
  __cudaUnregisterFatBinary(handle);
}

TEST_CASE("CUDA function parameter queries follow the kernel metadata", "[cuda][code-mode]") {
  FailureSession session;
  session.loadKernel(Ptx);
  size_t count = 0;
  REQUIRE(cuFuncGetParamCount(session.function, &count) == CUDA_SUCCESS);
  CHECK(count == 1);
  size_t offset = 1;
  size_t size = 0;
  REQUIRE(cuFuncGetParamInfo(session.function, 0, &offset, &size) == CUDA_SUCCESS);
  CHECK(offset == 0);
  CHECK(size == 8);
  CHECK(cuFuncGetParamInfo(session.function, 1, &offset, &size) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuFuncGetParamCount(nullptr, &count) == CUDA_ERROR_INVALID_VALUE);
}

TEST_CASE("CUDA runtime copies of the default kind infer their direction from the pointers", "[cuda][code-mode]") {
  FailureSession const session;
  char host[8]{};
  auto *const device = reinterpret_cast<void *>(session.allocation);
  CHECK(cudaMemcpy(device, host, sizeof(host), cudaMemcpyDefault) == cudaSuccess);
  CHECK(cudaMemcpy(host, device, sizeof(host), cudaMemcpyDefault) == cudaSuccess);
  CHECK(cudaMemcpy(device, device, sizeof(host), cudaMemcpyDefault) == cudaSuccess);
}

TEST_CASE("CUDA module and kernel lookup failures follow the failure kind and image kind", "[cuda][code-mode]") {
  using gemstone::execution::FailureKind;
  FailureSession session;
  const auto cubin = minimalCubin();
  const std::string ptx(Ptx);

  const auto rejects = [&](const void *image, FailureKind kind) {
    session.fixture.rejectNext(gemstone::execution::operation::LoadProgram, kind);
    session.module = nullptr;
    return session.load(image);
  };
  CHECK(rejects(ptx.c_str(), FailureKind::InvalidProgram) == CUDA_ERROR_INVALID_PTX);
  CHECK(rejects(cubin.data(), FailureKind::InvalidProgram) == CUDA_ERROR_INVALID_IMAGE);
  CHECK(rejects(ptx.c_str(), FailureKind::Unsupported) == CUDA_ERROR_NOT_SUPPORTED);
  CHECK(rejects(ptx.c_str(), FailureKind::InvalidRequest) == CUDA_ERROR_INVALID_VALUE);
  CHECK(rejects(ptx.c_str(), FailureKind::Failed) == CUDA_ERROR_UNKNOWN);
  CHECK(session.module == nullptr);

  REQUIRE(session.load(ptx.c_str()) == CUDA_SUCCESS);
  const auto lookup = [&](FailureKind kind) {
    session.fixture.rejectNext(gemstone::execution::operation::DescribeKernel, kind);
    return cuModuleGetFunction(&session.function, session.module, "probe");
  };
  CHECK(lookup(FailureKind::InvalidProgram) == CUDA_ERROR_INVALID_PTX);
  CHECK(lookup(FailureKind::NotFound) == CUDA_ERROR_NOT_FOUND);
  CHECK(lookup(FailureKind::Failed) == CUDA_ERROR_NOT_FOUND);
  CHECK(cuModuleUnload(session.module) == CUDA_SUCCESS);
}

TEST_CASE("CUDA dispatch failures that leave the context usable are reported once", "[cuda][code-mode]") {
  using gemstone::execution::FailureKind;
  FailureSession session;
  const auto cubin = minimalCubin();
  const std::string ptx(Ptx);
  const struct {
    FailureKind kind;
    bool cubinModule;
    CUresult expected;
  } cases[]{
      {.kind = FailureKind::OutOfResources, .cubinModule = false, .expected = CUDA_ERROR_LAUNCH_OUT_OF_RESOURCES},
      {.kind = FailureKind::InvalidProgram, .cubinModule = false, .expected = CUDA_ERROR_INVALID_PTX},
      {.kind = FailureKind::Unsupported, .cubinModule = false, .expected = CUDA_ERROR_NOT_SUPPORTED},
      {.kind = FailureKind::InvalidRequest, .cubinModule = false, .expected = CUDA_ERROR_INVALID_VALUE},
      {.kind = FailureKind::NotFound, .cubinModule = false, .expected = CUDA_ERROR_NOT_FOUND},
  };
  for (const auto &[kind, cubinModule, expected] : cases) {
    CAPTURE(static_cast<int>(kind), cubinModule);
    session.loadKernel(cubinModule ? static_cast<const void *>(cubin.data()) : ptx.c_str());
    session.fixture.failNextCompletion(kind);
    REQUIRE(session.launch() == CUDA_SUCCESS);
    CHECK(cuCtxSynchronize() == expected);
    CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
    CHECK(cuStreamQuery(nullptr) == CUDA_SUCCESS);
    CHECK(cudaGetLastError() == cudaSuccess);
    REQUIRE(session.launch() == CUDA_SUCCESS);
    CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
    REQUIRE(cuModuleUnload(session.module) == CUDA_SUCCESS);
  }
}

TEST_CASE("CUDA kernels that fail to load fail their launch, leaving the following synchronisation clean", "[cuda][code-mode]") {
  using gemstone::execution::FailureKind;
  FailureSession session;
  const auto cubin = minimalCubin();
  const std::string ptx(Ptx);
  const struct {
    bool cubinModule;
    CUresult driver;
    cudaError_t runtime;
  } cases[]{
      {.cubinModule = false, .driver = CUDA_ERROR_INVALID_PTX, .runtime = cudaErrorInvalidPtx},
      {.cubinModule = true, .driver = CUDA_ERROR_INVALID_IMAGE, .runtime = cudaErrorInvalidKernelImage},
  };
  for (const auto &[cubinModule, driver, runtime] : cases) {
    CAPTURE(cubinModule);
    session.loadKernel(cubinModule ? static_cast<const void *>(cubin.data()) : ptx.c_str());
    session.fixture.rejectNext(gemstone::execution::operation::BuildKernel, FailureKind::InvalidProgram);
    void *arguments[]{&session.allocation};
    CHECK(__cudaLaunchKernel(reinterpret_cast<cudaKernel_t>(session.function), dim3(1), dim3(1), arguments, 0, nullptr) == runtime);
    CHECK(cudaGetLastError() == runtime);
    CHECK(cudaDeviceSynchronize() == cudaSuccess);
    CHECK(cudaGetLastError() == cudaSuccess);

    session.fixture.rejectNext(gemstone::execution::operation::BuildKernel, FailureKind::InvalidProgram);
    CHECK(session.launch() == driver);
    CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
    CHECK(session.fixture.kernelBuilds == 0);
    REQUIRE(cuModuleUnload(session.module) == CUDA_SUCCESS);
  }
}

TEST_CASE("CUDA kernels build on their first successful launch only", "[cuda][code-mode]") {
  FailureSession session;
  const std::string ptx(Ptx);
  session.loadKernel(ptx.c_str());
  CHECK(session.fixture.kernelBuilds == 0);
  for (int launch = 0; launch < 3; ++launch) {
    REQUIRE(session.launch() == CUDA_SUCCESS);
    CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
    CHECK(session.fixture.kernelBuilds == 1);
  }
}

TEST_CASE("CUDA kernels build again after a rejected build, then stop", "[cuda][code-mode]") {
  using gemstone::execution::FailureKind;
  FailureSession session;
  const std::string ptx(Ptx);
  session.loadKernel(ptx.c_str());
  session.fixture.rejectNext(gemstone::execution::operation::BuildKernel, FailureKind::InvalidProgram);
  CHECK(session.launch() == CUDA_ERROR_INVALID_PTX);
  CHECK(session.fixture.kernelBuilds == 0);
  for (int launch = 0; launch < 3; ++launch) {
    REQUIRE(session.launch() == CUDA_SUCCESS);
    CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
    CHECK(session.fixture.kernelBuilds == 1);
  }
}

TEST_CASE("CUDA kernels build again after a global is bound", "[cuda][code-mode]") {
  using gemstone::execution::FailureKind;
  FailureSession session;
  const std::string ptx(Ptx);
  session.loadKernel(ptx.c_str());
  REQUIRE(session.launch() == CUDA_SUCCESS);
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
  CHECK(session.fixture.kernelBuilds == 1);

  session.fixture.describeGlobal("counter", 8);
  session.fixture.expectGlobalBinding("counter", 0, {});
  CUdeviceptr address = 0;
  size_t bytes = 0;
  REQUIRE(cuModuleGetGlobal_v2(&address, &bytes, session.module, "counter") == CUDA_SUCCESS);

  session.fixture.rejectNext(gemstone::execution::operation::BuildKernel, FailureKind::InvalidProgram);
  CHECK(session.launch() == CUDA_ERROR_INVALID_PTX);
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
  REQUIRE(session.launch() == CUDA_SUCCESS);
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
  CHECK(session.fixture.kernelBuilds == 2);
  REQUIRE(session.launch() == CUDA_SUCCESS);
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
  CHECK(session.fixture.kernelBuilds == 2);
}

TEST_CASE("CUDA racing first launches of one kernel leave it built", "[cuda][code-mode]") {
  FailureSession session;
  const std::string ptx(Ptx);
  session.loadKernel(ptx.c_str());
  session.fixture.opaqueLaunches();
  std::atomic<unsigned> succeeded{0};
  const auto first = [&] {
    if (cuCtxSetCurrent(session.context) != CUDA_SUCCESS) return;
    void *arguments[]{&session.allocation};
    if (cuLaunchKernel(session.function, 1, 1, 1, 1, 1, 1, 0, nullptr, arguments, nullptr) == CUDA_SUCCESS) ++succeeded;
  };
  std::thread left(first);
  std::thread right(first);
  left.join();
  right.join();
  CHECK(succeeded == 2);
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
  const auto builds = session.fixture.kernelBuilds.load();
  CHECK((builds == 1 || builds == 2));
  void *arguments[]{&session.allocation};
  REQUIRE(cuLaunchKernel(session.function, 1, 1, 1, 1, 1, 1, 0, nullptr, arguments, nullptr) == CUDA_SUCCESS);
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
  CHECK(session.fixture.kernelBuilds == builds);
}

namespace {

// A context-corrupting failure outlives its launch, so each kind runs in a process of its own.
void checkStickyFailure(gemstone::execution::FailureKind kind, CUresult expected) {
  FailureSession session;
  const std::string ptx(Ptx);
  session.loadKernel(ptx.c_str());

  session.fixture.failNextCompletion(kind);
  REQUIRE(session.launch() == CUDA_SUCCESS);
  CHECK(cuCtxSynchronize() == expected);
  CHECK(cuCtxSynchronize() == expected);
  CHECK(cuStreamQuery(nullptr) == expected);
  CHECK(session.launch() == expected);
  CHECK(cudaPeekAtLastError() == static_cast<cudaError_t>(expected));
  CHECK(cudaGetLastError() == static_cast<cudaError_t>(expected));
  CHECK(cudaGetLastError() == static_cast<cudaError_t>(expected));
  CHECK(cuDevicePrimaryCtxReset(0) == CUDA_SUCCESS);
  CHECK(cuCtxSynchronize() == expected);
  CUcontext other = nullptr;
  CHECK(cuCtxCreate_v2(&other, 0, 0) == expected);
  CHECK(cuDevicePrimaryCtxRetain(&other, 0) == expected);
  CHECK(cuCtxDestroy_v2(session.context) == CUDA_SUCCESS);
}

// A build the service could not answer or classify fails like a dispatch that did, so the context stays failed
void checkStickyBuildFailure(const std::function<void(FailureSession &)> &arm) {
  FailureSession session;
  const std::string ptx(Ptx);
  session.loadKernel(ptx.c_str());
  arm(session);
  CHECK(session.launch() == CUDA_ERROR_LAUNCH_FAILED);
  CHECK(cuCtxSynchronize() == CUDA_ERROR_LAUNCH_FAILED);
  CHECK(cuStreamQuery(nullptr) == CUDA_ERROR_LAUNCH_FAILED);
  CHECK(session.launch() == CUDA_ERROR_LAUNCH_FAILED);
}

} // namespace

TEST_CASE("CUDA illegal addresses persist", "[cuda][code-mode]") {
  checkStickyFailure(gemstone::execution::FailureKind::IllegalAddress, CUDA_ERROR_ILLEGAL_ADDRESS);
}

TEST_CASE("CUDA misaligned addresses persist", "[cuda][code-mode]") {
  checkStickyFailure(gemstone::execution::FailureKind::MisalignedAddress, CUDA_ERROR_MISALIGNED_ADDRESS);
}

TEST_CASE("CUDA illegal instructions persist", "[cuda][code-mode]") {
  checkStickyFailure(gemstone::execution::FailureKind::IllegalInstruction, CUDA_ERROR_ILLEGAL_INSTRUCTION);
}

TEST_CASE("CUDA traps persist as launch failures", "[cuda][code-mode]") {
  checkStickyFailure(gemstone::execution::FailureKind::Trapped, CUDA_ERROR_LAUNCH_FAILED);
}

TEST_CASE("CUDA failed assertions persist", "[cuda][code-mode]") {
  checkStickyFailure(gemstone::execution::FailureKind::AssertionFailed, CUDA_ERROR_ASSERT);
}

namespace {

void assertionLaunch() {
  FailureSession session;
  const std::string ptx(Ptx);
  session.loadKernel(ptx.c_str());
  session.fixture.failNextCompletion(gemstone::execution::FailureKind::AssertionFailed);
  REQUIRE(session.launch() == CUDA_SUCCESS);
  std::fprintf(stderr, "synchronise=%d\n", static_cast<int>(cuCtxSynchronize()));
  std::fflush(stderr);
}

} // namespace

TEST_CASE("CUDA assertion child", "[.]") { assertionLaunch(); }

TEST_CASE("CUDA failed assertions print the execution failure", "[cuda][code-mode]") {
  const auto outcome = gemstone_test::runChildTest("CUDA assertion child");
  CHECK(outcome.signal == 0);
  CHECK(outcome.exitCode == 0);
  CHECK(outcome.output.contains("completion failed"));
  CHECK(outcome.output.contains("synchronise=710"));
}

namespace {

void timeoutLaunch() {
  FailureSession session;
  const std::string ptx(Ptx);
  session.loadKernel(ptx.c_str());
  session.fixture.failNextCompletion(gemstone::execution::FailureKind::TimedOut);
  REQUIRE(session.launch() == CUDA_SUCCESS);
  std::fprintf(stderr, "synchronise=%d\n", static_cast<int>(cuCtxSynchronize()));
  std::fflush(stderr);
}

} // namespace

TEST_CASE("CUDA launch timeout child", "[.]") { timeoutLaunch(); }

TEST_CASE("CUDA launch timeouts print the execution failure", "[cuda][code-mode]") {
  const auto outcome = gemstone_test::runChildTest("CUDA launch timeout child");
  CHECK(outcome.signal == 0);
  CHECK(outcome.exitCode == 0);
  CHECK(outcome.output.contains("completion failed"));
  CHECK(outcome.output.contains("synchronise=702"));
}

TEST_CASE("CUDA launch timeouts persist", "[cuda][code-mode]") {
  checkStickyFailure(gemstone::execution::FailureKind::TimedOut, CUDA_ERROR_LAUNCH_TIMEOUT);
}

TEST_CASE("CUDA unclassified dispatch failures persist as launch failures", "[cuda][code-mode]") {
  checkStickyFailure(gemstone::execution::FailureKind::Failed, CUDA_ERROR_LAUNCH_FAILED);
}

TEST_CASE("CUDA unclassified build failures persist as launch failures", "[cuda][code-mode]") {
  checkStickyBuildFailure([](FailureSession &session) {
    session.fixture.rejectNext(gemstone::execution::operation::BuildKernel, gemstone::execution::FailureKind::Failed);
  });
}

TEST_CASE("CUDA build transport failures persist as launch failures", "[cuda][code-mode]") {
  checkStickyBuildFailure([](FailureSession &session) { session.fixture.dropNext(gemstone::execution::operation::BuildKernel); });
}

TEST_CASE("CUDA launch configurations outside the device limits are invalid configurations", "[cuda][code-mode]") {
  FailureSession session;
  const std::string ptx(Ptx);
  session.loadKernel(ptx.c_str());
  void *arguments[]{&session.allocation};
  const struct {
    unsigned gridY, blockX, blockY, blockZ;
  } limits[]{
      {.gridY = 1, .blockX = 1025, .blockY = 1, .blockZ = 1},  {.gridY = 1, .blockX = 1, .blockY = 1025, .blockZ = 1},
      {.gridY = 1, .blockX = 1, .blockY = 1, .blockZ = 65},    {.gridY = 1, .blockX = 33, .blockY = 32, .blockZ = 1},
      {.gridY = 65536, .blockX = 1, .blockY = 1, .blockZ = 1}, {.gridY = 0, .blockX = 1, .blockY = 1, .blockZ = 1},
      {.gridY = 1, .blockX = 0, .blockY = 1, .blockZ = 1},
  };
  for (const auto &[gridY, blockX, blockY, blockZ] : limits) {
    CAPTURE(gridY, blockX, blockY, blockZ);
    CHECK(cuLaunchKernel(session.function, 1, gridY, 1, blockX, blockY, blockZ, 0, nullptr, arguments, nullptr)
          == CUDA_ERROR_INVALID_VALUE);
    CHECK(__cudaLaunchKernel(reinterpret_cast<cudaKernel_t>(session.function), dim3(1, gridY, 1), dim3(blockX, blockY, blockZ), arguments,
                             0, nullptr)
          == cudaErrorInvalidConfiguration);
    CHECK(cudaGetLastError() == cudaErrorInvalidConfiguration);
    CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
  }
}

TEST_CASE("CUDA names every error the facade reports", "[cuda][code-mode]") {
  const auto [driver, runtime, driverName, runtimeName] = GENERATE(table<CUresult, cudaError_t, const char *, const char *>({
      {CUDA_ERROR_INVALID_IMAGE, cudaErrorInvalidKernelImage, "CUDA_ERROR_INVALID_IMAGE", "cudaErrorInvalidKernelImage"},
      {CUDA_ERROR_NO_BINARY_FOR_GPU, cudaErrorNoKernelImageForDevice, "CUDA_ERROR_NO_BINARY_FOR_GPU", "cudaErrorNoKernelImageForDevice"},
      {CUDA_ERROR_INVALID_PTX, cudaErrorInvalidPtx, "CUDA_ERROR_INVALID_PTX", "cudaErrorInvalidPtx"},
      {CUDA_ERROR_ILLEGAL_ADDRESS, cudaErrorIllegalAddress, "CUDA_ERROR_ILLEGAL_ADDRESS", "cudaErrorIllegalAddress"},
      {CUDA_ERROR_LAUNCH_OUT_OF_RESOURCES, cudaErrorLaunchOutOfResources, "CUDA_ERROR_LAUNCH_OUT_OF_RESOURCES",
       "cudaErrorLaunchOutOfResources"},
      {CUDA_ERROR_LAUNCH_TIMEOUT, cudaErrorLaunchTimeout, "CUDA_ERROR_LAUNCH_TIMEOUT", "cudaErrorLaunchTimeout"},
      {CUDA_ERROR_ASSERT, cudaErrorAssert, "CUDA_ERROR_ASSERT", "cudaErrorAssert"},
      {CUDA_ERROR_ILLEGAL_INSTRUCTION, cudaErrorIllegalInstruction, "CUDA_ERROR_ILLEGAL_INSTRUCTION", "cudaErrorIllegalInstruction"},
      {CUDA_ERROR_MISALIGNED_ADDRESS, cudaErrorMisalignedAddress, "CUDA_ERROR_MISALIGNED_ADDRESS", "cudaErrorMisalignedAddress"},
      {CUDA_ERROR_LAUNCH_FAILED, cudaErrorLaunchFailure, "CUDA_ERROR_LAUNCH_FAILED", "cudaErrorLaunchFailure"},
  }));
  CHECK(static_cast<int>(driver) == static_cast<int>(runtime));
  const char *name = nullptr;
  REQUIRE(cuGetErrorName(driver, &name) == CUDA_SUCCESS);
  CHECK(std::string(name) == driverName);
  CHECK(std::string(cudaGetErrorName(runtime)) == runtimeName);
  CHECK(std::string(cudaGetErrorName(cudaErrorInvalidConfiguration)) == "cudaErrorInvalidConfiguration");
  CHECK(cuGetErrorName(static_cast<CUresult>(cudaErrorInvalidConfiguration), &name) == CUDA_ERROR_INVALID_VALUE);
}

TEST_CASE("CUDA cooperative launches mark the dispatch", "[cuda][code-mode]") {
  FailureSession session;
  session.loadKernel(Ptx);
  void *arguments[]{&session.allocation};
  const auto launched = [&](const std::function<CUresult()> &launch) {
    session.fixture.expect({.local = 4, .groups = 3, .global = 12, .offset = 0, .seed = 0});
    REQUIRE(launch() == CUDA_SUCCESS);
    REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS);
    return session.fixture.lastLaunch().cooperative;
  };
  CHECK_FALSE(launched([&] { return cuLaunchKernel(session.function, 3, 1, 1, 4, 1, 1, 0, nullptr, arguments, nullptr); }));
  CHECK(launched([&] { return cuLaunchCooperativeKernel(session.function, 3, 1, 1, 4, 1, 1, 0, nullptr, arguments); }));
  CUlaunchAttribute attribute{};
  attribute.id = CU_LAUNCH_ATTRIBUTE_COOPERATIVE;
  attribute.value.cooperative = 1;
  CUlaunchConfig config{};
  config.gridDimX = 3;
  config.gridDimY = config.gridDimZ = config.blockDimY = config.blockDimZ = 1;
  config.blockDimX = 4;
  config.attrs = &attribute;
  config.numAttrs = 1;
  CHECK(launched([&] { return cuLaunchKernelEx(&config, session.function, arguments, nullptr); }));
  attribute.value.cooperative = 0;
  CHECK_FALSE(launched([&] { return cuLaunchKernelEx(&config, session.function, arguments, nullptr); }));
}

TEST_CASE("CUDA cooperative launches are bounded by the resident blocks", "[cuda][code-mode]") {
  FailureSession session;
  session.loadKernel(Ptx);
  void *arguments[]{&session.allocation};
  constexpr unsigned blockSize = 1024;
  int perMultiprocessor = 0;
  REQUIRE(cuOccupancyMaxActiveBlocksPerMultiprocessor(&perMultiprocessor, session.function, blockSize, 0) == CUDA_SUCCESS);
  int multiprocessors = 0;
  REQUIRE(cuDeviceGetAttribute(&multiprocessors, CU_DEVICE_ATTRIBUTE_MULTIPROCESSOR_COUNT, 0) == CUDA_SUCCESS);
  const auto resident = static_cast<unsigned>(perMultiprocessor * multiprocessors);
  REQUIRE(resident > 0);

  CHECK(cuLaunchCooperativeKernel(session.function, resident + 1, 1, 1, blockSize, 1, 1, 0, nullptr, arguments)
        == CUDA_ERROR_COOPERATIVE_LAUNCH_TOO_LARGE);
  CHECK(cuLaunchCooperativeKernel(session.function, 1, resident + 1, 1, blockSize, 1, 1, 0, nullptr, arguments)
        == CUDA_ERROR_COOPERATIVE_LAUNCH_TOO_LARGE);
  CUlaunchAttribute attribute{};
  attribute.id = CU_LAUNCH_ATTRIBUTE_COOPERATIVE;
  attribute.value.cooperative = 1;
  CUlaunchConfig config{};
  config.gridDimX = resident + 1;
  config.gridDimY = config.gridDimZ = config.blockDimY = config.blockDimZ = 1;
  config.blockDimX = blockSize;
  config.attrs = &attribute;
  config.numAttrs = 1;
  CHECK(cuLaunchKernelEx(&config, session.function, arguments, nullptr) == CUDA_ERROR_COOPERATIVE_LAUNCH_TOO_LARGE);
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);

  session.fixture.expect(
      {.local = blockSize, .groups = resident, .global = blockSize * resident, .offset = 0, .seed = 0, .geometryOnly = true});
  CHECK(cuLaunchCooperativeKernel(session.function, resident, 1, 1, blockSize, 1, 1, 0, nullptr, arguments) == CUDA_SUCCESS);
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
  CHECK(session.fixture.lastLaunch().cooperative);
}

TEST_CASE("CUDA runtime cooperative launches go through the registered host stub", "[cuda][code-mode]") {
  FailureSession session;
  auto fatbin = ptxFatbin();
  void **handle = __cudaRegisterFatBinary(fatbin.data());
  REQUIRE(handle != nullptr);
  char hostProbe = 0;
  __cudaRegisterFunction(handle, &hostProbe, nullptr, "probe", 0, nullptr, nullptr, nullptr, nullptr, nullptr);
  void *arguments[]{&session.allocation};
  session.fixture.expect({.local = 4, .groups = 3, .global = 12, .offset = 0, .seed = 0});
  CHECK(cudaLaunchCooperativeKernel(&hostProbe, dim3(3), dim3(4), arguments, 0, nullptr) == cudaSuccess);
  CHECK(cudaDeviceSynchronize() == cudaSuccess);
  CHECK(session.fixture.lastLaunch().cooperative);
  CHECK(cudaLaunchCooperativeKernel(&hostProbe, dim3(1U << 20), dim3(1024), arguments, 0, nullptr) == cudaErrorCooperativeLaunchTooLarge);
  char unregistered = 0;
  CHECK(cudaLaunchCooperativeKernel(&unregistered, dim3(1), dim3(1), arguments, 0, nullptr) == cudaErrorInvalidValue);
  __cudaUnregisterFatBinary(handle);
}

TEST_CASE("CUDA launches name the device of their context", "[cuda][multi-device]") {
  const gemstone_test::Environment deviceCount(gemstone::environment::DeviceCount, "2");
  FailureSession session(1);
  auto fatbin = ptxFatbin();
  void **handle = __cudaRegisterFatBinary(fatbin.data());
  REQUIRE(handle != nullptr);
  char hostProbe = 0;
  __cudaRegisterFunction(handle, &hostProbe, nullptr, "probe", 0, nullptr, nullptr, nullptr, nullptr, nullptr);
  void *arguments[]{&session.allocation};
  session.fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0});
  CHECK(cudaLaunchKernel(&hostProbe, dim3(1), dim3(1), arguments, 0, nullptr) == cudaSuccess);
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
  CHECK(session.fixture.lastLaunch().device.value == 1);
  __cudaUnregisterFatBinary(handle);
}

TEST_CASE("CUDA dynamic shared memory reported as available keeps that many blocks active on every target", "[cuda][code-mode]") {
  FailureSession session;
  session.loadKernel(Ptx);
  for (int version = 0; version < 200; ++version) {
    const auto target = "sm_" + std::to_string(version);
    if (!gemstone::targetLimits(target)) continue;
    const gemstone_test::Environment targetArch(gemstone::environment::TargetArch, target.c_str());
    for (const int blockSize : {1, 128, 1024}) {
      for (const int blocks : {1, 2, 4, 8}) {
        size_t available = 0;
        const auto status = cuOccupancyAvailableDynamicSMemPerBlock(&available, session.function, blocks, blockSize);
        CAPTURE(target, blockSize, blocks, available);
        if (blocks == 1 && blockSize == 1) REQUIRE(status == CUDA_SUCCESS);
        if (status != CUDA_SUCCESS) continue;
        int active = 0;
        REQUIRE(cuOccupancyMaxActiveBlocksPerMultiprocessor(&active, session.function, blockSize, available) == CUDA_SUCCESS);
        CHECK(active >= blocks);
      }
    }
  }
}

TEST_CASE("CUDA managed variable registration shares one address between host and device", "[cuda][code-mode]") {
  FailureSession session;
  constexpr char managedPtx[] = ".version 8.0\n.target sm_89\n.address_size 64\n.global .align 4 .u32 managed_counter;\n"
                                ".visible .entry probe() { ret; }\n";
  auto fatbin = ptxFatbin(managedPtx);
  void **handle = __cudaRegisterFatBinary(fatbin.data());
  REQUIRE(handle != nullptr);
  session.fixture.programCatalogue({{.name = "probe", .linkageName = "probe"}},
                                   {{.name = "managed_counter", .virtualAddress = 0x100, .size = 4, .pointerOffsets = {}}});
  session.fixture.describeGlobal("managed_counter", 4, {7, 0, 0, 0});
  session.fixture.expectGlobalBinding("managed_counter", 0, {});
  int *hostPointer = nullptr;
  __cudaRegisterManagedVar(handle, reinterpret_cast<void **>(&hostPointer), nullptr, "managed_counter", 0, sizeof(int), 0, 0);
  REQUIRE(hostPointer == nullptr);
  REQUIRE(__cudaInitModule(handle) != 0);
  REQUIRE(hostPointer != nullptr);
  CHECK(*hostPointer == 7);

  void *address = nullptr;
  REQUIRE(cudaGetSymbolAddress(&address, hostPointer) == cudaSuccess);
  CHECK(address == hostPointer);
  size_t size = 0;
  REQUIRE(cudaGetSymbolSize(&size, hostPointer) == cudaSuccess);
  CHECK(size == sizeof(int));

  *hostPointer = 11;
  int copied = 0;
  REQUIRE(cudaMemcpyFromSymbol(&copied, hostPointer, sizeof(copied), 0, cudaMemcpyDeviceToHost) == cudaSuccess);
  CHECK(copied == 11);
  const int source = 13;
  REQUIRE(cudaMemcpyToSymbol(hostPointer, &source, sizeof(source), 0, cudaMemcpyHostToDevice) == cudaSuccess);
  CHECK(*hostPointer == 13);
  session.fixture.checkGlobalBindings();
  __cudaUnregisterFatBinary(handle);
}

TEST_CASE("CUDA modules unload with the context that loaded them", "[cuda][code-mode]") {
  FailureSession session;
  auto fatbin = ptxFatbin();
  const auto programs = [&] { return session.fixture.programLoads.load() - session.fixture.programUnloads.load(); };
  const auto loaded = programs();
  const auto allocations = session.fixture.allocationCount();
  for (int round = 0; round < 3; ++round) {
    CAPTURE(round);
    CUcontext owner = nullptr;
    REQUIRE(cuCtxCreate_v2(&owner, 0, 0) == CUDA_SUCCESS);
    session.fixture.programCatalogue({{.name = "probe", .linkageName = "probe"}},
                                     {{.name = "weight", .virtualAddress = 0x100, .size = 4, .pointerOffsets = {}}});
    session.fixture.describeGlobal("weight", 4, {7, 0, 0, 0});
    session.fixture.expectGlobalBinding("weight", 0, {});
    CUmodule module = nullptr;
    REQUIRE(cuModuleLoadData(&module, fatbin.data()) == CUDA_SUCCESS);
    CUdeviceptr weight = 0;
    size_t bytes = 0;
    REQUIRE(cuModuleGetGlobal_v2(&weight, &bytes, module, "weight") == CUDA_SUCCESS);
    REQUIRE(cuCtxDestroy_v2(owner) == CUDA_SUCCESS);
    CHECK(programs() == loaded);
    CHECK(session.fixture.allocationCount() == allocations);
  }
}

TEST_CASE("CUDA libraries outlive the context they were first used in", "[cuda][code-mode]") {
  FailureSession session;
  auto fatbin = ptxFatbin();
  CUcontext owner = nullptr;
  REQUIRE(cuCtxCreate_v2(&owner, 0, 0) == CUDA_SUCCESS);
  session.fixture.programCatalogue({{.name = "probe", .linkageName = "probe"}},
                                   {{.name = "weight", .virtualAddress = 0x100, .size = 4, .pointerOffsets = {}}});
  session.fixture.describeGlobal("weight", 4, {7, 0, 0, 0});
  session.fixture.expectGlobalBinding("weight", 0, {});
  CUlibrary library = nullptr;
  REQUIRE(cuLibraryLoadData(&library, fatbin.data(), nullptr, nullptr, 0, nullptr, nullptr, 0) == CUDA_SUCCESS);
  CUdeviceptr weight = 0;
  size_t bytes = 0;
  REQUIRE(cuLibraryGetGlobal(&weight, &bytes, library, "weight") == CUDA_SUCCESS);
  const auto unloads = session.fixture.programUnloads.load();
  REQUIRE(cuCtxDestroy_v2(owner) == CUDA_SUCCESS);

  CHECK(session.fixture.programUnloads.load() == unloads);
  unsigned copied = 0;
  CHECK(cuMemcpyDtoH_v2(&copied, weight, sizeof(copied)) == CUDA_SUCCESS);
  CHECK(copied == 7);
  CUkernel kernel = nullptr;
  CHECK(cuLibraryGetKernel(&kernel, library, "probe") == CUDA_SUCCESS);
  REQUIRE(cuLibraryUnload(library) == CUDA_SUCCESS);
  CHECK(session.fixture.programUnloads.load() == unloads + 1);
}

TEST_CASE("CUDA runtime launches again after a primary context reset", "[cuda][code-mode]") {
  FailureSession session;
  REQUIRE(cuCtxSetCurrent(nullptr) == CUDA_SUCCESS);
  auto fatbin = ptxFatbin(ManagedPtx);
  void **handle = __cudaRegisterFatBinary(fatbin.data());
  REQUIRE(handle != nullptr);
  int *hostPointer = nullptr;
  __cudaRegisterManagedVar(handle, reinterpret_cast<void **>(&hostPointer), nullptr, "managed_counter", 0, sizeof(int), 0, 0);
  char hostProbe = 0;
  __cudaRegisterFunction(handle, &hostProbe, nullptr, "probe", 0, nullptr, nullptr, nullptr, nullptr, nullptr);
  const auto allocations = session.fixture.allocationCount();
  const auto programs = [&] { return session.fixture.programLoads.load() - session.fixture.programUnloads.load(); };
  const auto loaded = programs();
  void *arguments[]{&session.allocation};
  int *first = nullptr;
  for (int round = 0; round < 3; ++round) {
    CAPTURE(round);
    describeManagedCounter(session.fixture);
    session.fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0});
    REQUIRE(cudaLaunchKernel(&hostProbe, dim3(1), dim3(1), arguments, 0, nullptr) == cudaSuccess);
    REQUIRE(cudaDeviceSynchronize() == cudaSuccess);
    REQUIRE(hostPointer != nullptr);
    if (round == 0) {
      CHECK(*hostPointer == 7);
      *hostPointer = 100;
      first = hostPointer;
    }
    REQUIRE(cuDevicePrimaryCtxReset_v2(0) == CUDA_SUCCESS);
    CHECK(programs() == loaded);
    CHECK(session.fixture.allocationCount() == allocations + 1);
    REQUIRE(hostPointer == first);
    CHECK(*hostPointer == 100);
  }
  __cudaUnregisterFatBinary(handle);
  CHECK(session.fixture.allocationCount() == allocations);
}

TEST_CASE("CUDA primary context references outlast a reset", "[cuda][code-mode]") {
  const FailureSession session;
  CHECK(cuDevicePrimaryCtxRelease_v2(0) == CUDA_ERROR_INVALID_CONTEXT);
  CHECK(cuDevicePrimaryCtxReset_v2(0) == CUDA_SUCCESS);
  auto *const first = retainedPrimary();
  CHECK(retainedPrimary() == first);
  REQUIRE(cuCtxSetCurrent(first) == CUDA_SUCCESS);
  REQUIRE(cuDevicePrimaryCtxReset_v2(0) == CUDA_SUCCESS);
  CHECK(primaryState() == std::pair{0U, 0});
  CHECK(currentContextNow() == first);
  CHECK(retainedPrimary() == first);
  CHECK(primaryState() == std::pair{0U, 1});
  CUdeviceptr memory = 0;
  CHECK(cuMemAlloc_v2(&memory, 64) == CUDA_SUCCESS);
  CHECK(primaryReferences() == 3);
  CHECK(primaryState() == std::pair{0U, 0});
  CHECK(cuDevicePrimaryCtxRelease_v2(0) == CUDA_ERROR_INVALID_CONTEXT);

  retainedPrimary();
  REQUIRE(cuDevicePrimaryCtxReset_v2(0) == CUDA_SUCCESS);
  CHECK(primaryReferences() == 1);

  REQUIRE(cuDevicePrimaryCtxSetFlags_v2(0, CU_CTX_SCHED_BLOCKING_SYNC) == CUDA_SUCCESS);
  CHECK(primaryState() == std::pair{static_cast<unsigned>(CU_CTX_SCHED_BLOCKING_SYNC), 0});
  retainedPrimary();
  REQUIRE(cuDevicePrimaryCtxReset_v2(0) == CUDA_SUCCESS);
  CHECK(primaryState() == std::pair{0U, 0});
  CHECK(primaryReferences() == 1);
  REQUIRE(cuDevicePrimaryCtxSetFlags_v2(0, CU_CTX_SCHED_SPIN) == CUDA_SUCCESS);
  REQUIRE(cuDevicePrimaryCtxReset_v2(0) == CUDA_SUCCESS);
  CHECK(primaryState() == std::pair{0U, 0});

  CUcontext context = nullptr;
  unsigned flags = 0;
  int active = 0;
  CHECK(cuDevicePrimaryCtxRelease_v2(7) == CUDA_ERROR_INVALID_DEVICE);
  CHECK(cuDevicePrimaryCtxReset_v2(7) == CUDA_ERROR_INVALID_DEVICE);
  CHECK(cuDevicePrimaryCtxRetain(&context, 7) == CUDA_ERROR_INVALID_DEVICE);
  CHECK(cuDevicePrimaryCtxRetain(&context, -1) == CUDA_ERROR_INVALID_DEVICE);
  CHECK(cuDevicePrimaryCtxRetain(nullptr, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuDevicePrimaryCtxGetState(7, &flags, &active) == CUDA_ERROR_INVALID_DEVICE);
  CHECK(cuDevicePrimaryCtxSetFlags_v2(7, 0) == CUDA_ERROR_INVALID_DEVICE);
}

TEST_CASE("CUDA calls in a reset or released primary context report it destroyed", "[cuda][code-mode]") {
  const FailureSession session;
  auto fatbin = ptxFatbin();
  for (const bool released : {false, true}) {
    CAPTURE(released);
    auto *const primary = retainedPrimary();
    REQUIRE(cuCtxSetCurrent(primary) == CUDA_SUCCESS);
    CUstream stream = nullptr;
    REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
    CUevent event = nullptr;
    REQUIRE(cuEventCreate(&event, 0) == CUDA_SUCCESS);
    REQUIRE((released ? cuDevicePrimaryCtxRelease_v2(0) : cuDevicePrimaryCtxReset_v2(0)) == CUDA_SUCCESS);

    CUdeviceptr memory = 0;
    CHECK(cuMemAlloc_v2(&memory, 64) == CUDA_ERROR_CONTEXT_IS_DESTROYED);
    CHECK(cuCtxSynchronize() == CUDA_ERROR_CONTEXT_IS_DESTROYED);
    CUstream another = nullptr;
    CHECK(cuStreamCreate(&another, 0) == CUDA_ERROR_CONTEXT_IS_DESTROYED);
    CUevent next = nullptr;
    CHECK(cuEventCreate(&next, 0) == CUDA_ERROR_CONTEXT_IS_DESTROYED);
    CUmodule module = nullptr;
    CHECK(cuModuleLoadData(&module, fatbin.data()) == CUDA_ERROR_CONTEXT_IS_DESTROYED);
    CHECK(cuStreamSynchronize(nullptr) == CUDA_ERROR_CONTEXT_IS_DESTROYED);
    CHECK(cuStreamQuery(nullptr) == CUDA_ERROR_CONTEXT_IS_DESTROYED);
    void *host = nullptr;
    CHECK(cuMemHostAlloc(&host, 4096, 0) == CUDA_ERROR_CONTEXT_IS_DESTROYED);
    CHECK(cuMemFree_v2(0x1000) == CUDA_ERROR_CONTEXT_IS_DESTROYED);
    size_t available = 0;
    size_t total = 0;
    CHECK(cuMemGetInfo_v2(&available, &total) == CUDA_ERROR_CONTEXT_IS_DESTROYED);
    CHECK(cuStreamSynchronize(stream) == CUDA_ERROR_CONTEXT_IS_DESTROYED);
    CHECK(cuStreamQuery(stream) == CUDA_ERROR_CONTEXT_IS_DESTROYED);
    CHECK(cuStreamDestroy_v2(stream) == CUDA_ERROR_CONTEXT_IS_DESTROYED);
    unsigned flags = 0;
    CHECK(cuStreamGetFlags(stream, &flags) == CUDA_ERROR_INVALID_HANDLE);
    CHECK(cuEventQuery(event) == CUDA_ERROR_INVALID_HANDLE);
    CUdevice device = -1;
    CHECK(cuCtxGetDevice(&device) == CUDA_SUCCESS);
    CHECK(device == 0);
    CHECK(cuCtxPushCurrent_v2(primary) == CUDA_SUCCESS);
    CUcontext popped = nullptr;
    CHECK(cuCtxPopCurrent_v2(&popped) == CUDA_SUCCESS);
    CHECK(cuCtxSetCurrent(primary) == CUDA_SUCCESS);

    CHECK(retainedPrimary() == primary);
    CHECK(cuStreamQuery(stream) == CUDA_ERROR_INVALID_HANDLE);
    CHECK(cuStreamSynchronize(stream) == CUDA_ERROR_INVALID_HANDLE);
    CHECK(primaryReferences() == (released ? 1 : 2));
    REQUIRE(cuCtxSetCurrent(session.context) == CUDA_SUCCESS);
  }
}

TEST_CASE("CUDA refuses to destroy a primary context", "[cuda][code-mode]") {
  const FailureSession session;
  auto *const primary = retainedPrimary();
  retainedPrimary();
  REQUIRE(cuCtxSetCurrent(primary) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(primary) == CUDA_ERROR_INVALID_CONTEXT);
  CHECK(primaryState() == std::pair{0U, 1});
  CUdeviceptr memory = 0;
  CHECK(cuMemAlloc_v2(&memory, 64) == CUDA_SUCCESS);
  CHECK(primaryReferences() == 2);
}

TEST_CASE("CUDA host unregistration reports memory that was never registered", "[cuda][code-mode]") {
  const FailureSession session;
  alignas(4096) static std::array<char, 1 << 16> block{};
  alignas(4096) static std::array<char, 4096> other{};
  REQUIRE(cuCtxSetCurrent(nullptr) == CUDA_SUCCESS);
  CHECK(cuMemHostUnregister(other.data()) == CUDA_ERROR_HOST_MEMORY_NOT_REGISTERED);
  REQUIRE(cuCtxSetCurrent(session.context) == CUDA_SUCCESS);
  CHECK(cuMemHostUnregister(nullptr) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemHostUnregister(other.data()) == CUDA_ERROR_HOST_MEMORY_NOT_REGISTERED);
  REQUIRE(cuMemHostRegister_v2(block.data(), block.size(), 0) == CUDA_SUCCESS);
  CHECK(cuMemHostUnregister(block.data() + 4096) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemHostUnregister(block.data() + 1) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemHostUnregister(other.data()) == CUDA_ERROR_HOST_MEMORY_NOT_REGISTERED);
  CHECK(cuMemHostUnregister(block.data()) == CUDA_SUCCESS);
  CHECK(cuMemHostUnregister(block.data()) == CUDA_ERROR_HOST_MEMORY_NOT_REGISTERED);
  void *pinned = nullptr;
  REQUIRE(cuMemHostAlloc(&pinned, 4096, 0) == CUDA_SUCCESS);
  CHECK(cuMemHostUnregister(pinned) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuMemFreeHost(pinned) == CUDA_SUCCESS);
  CHECK(cuMemHostUnregister(pinned) == CUDA_ERROR_HOST_MEMORY_NOT_REGISTERED);
  CHECK(cuMemHostUnregister(reinterpret_cast<void *>(session.allocation)) == CUDA_ERROR_INVALID_VALUE);
  CUdeviceptr managed = 0;
  REQUIRE(cuMemAllocManaged(&managed, 4096, CU_MEM_ATTACH_GLOBAL) == CUDA_SUCCESS);
  CHECK(cuMemHostUnregister(reinterpret_cast<void *>(managed)) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemFreeHost(other.data()) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuMemHostRegister_v2(block.data(), block.size(), 0) == CUDA_SUCCESS);
  CHECK(cuMemFreeHost(block.data()) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemHostUnregister(block.data()) == CUDA_SUCCESS);
  CHECK(cudaHostUnregister(other.data()) == cudaErrorHostMemoryNotRegistered);
  CHECK(cudaHostUnregister(nullptr) == cudaErrorInvalidValue);

  auto *const primary = retainedPrimary();
  REQUIRE(cuCtxSetCurrent(primary) == CUDA_SUCCESS);
  REQUIRE(cuMemHostRegister_v2(block.data(), block.size(), 0) == CUDA_SUCCESS);
  REQUIRE(cuDevicePrimaryCtxReset_v2(0) == CUDA_SUCCESS);
  CHECK(cuMemHostUnregister(block.data()) == CUDA_ERROR_CONTEXT_IS_DESTROYED);
  retainedPrimary();
  CHECK(cuMemHostUnregister(block.data()) == CUDA_ERROR_HOST_MEMORY_NOT_REGISTERED);
  CHECK(cuMemHostRegister_v2(block.data(), block.size(), 0) == CUDA_SUCCESS);
  CHECK(cuMemHostUnregister(block.data()) == CUDA_SUCCESS);
}

TEST_CASE("cudaDeviceReset releases what the runtime holds in the primary context", "[cuda][code-mode]") {
  FailureSession session;
  REQUIRE(cuCtxSetCurrent(nullptr) == CUDA_SUCCESS);
  auto fatbin = ptxFatbin(ManagedPtx);
  void **handle = __cudaRegisterFatBinary(fatbin.data());
  REQUIRE(handle != nullptr);
  int *hostPointer = nullptr;
  __cudaRegisterManagedVar(handle, reinterpret_cast<void **>(&hostPointer), nullptr, "managed_counter", 0, sizeof(int), 0, 0);
  char hostProbe = 0;
  __cudaRegisterFunction(handle, &hostProbe, nullptr, "probe", 0, nullptr, nullptr, nullptr, nullptr, nullptr);
  CHECK(cudaDeviceReset() == cudaSuccess);
  CHECK(primaryState().second == 0);

  void *arguments[]{&session.allocation};
  const auto launch = [&](cudaStream_t stream) { return cudaLaunchKernel(&hostProbe, dim3(1), dim3(1), arguments, 0, stream); };
  describeManagedCounter(session.fixture);
  session.fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0});
  REQUIRE(launch(nullptr) == cudaSuccess);
  REQUIRE(cudaDeviceSynchronize() == cudaSuccess);
  REQUIRE(hostPointer != nullptr);
  *hostPointer = 100;
  auto *const counter = reinterpret_cast<void *>(hostPointer);
  checkModuleManagedPointer(reinterpret_cast<CUdeviceptr>(counter), sizeof(int));
  CHECK(cudaFree(counter) == cudaErrorInvalidValue);
  CHECK(cudaHostUnregister(counter) == cudaErrorInvalidValue);
  static_cast<void>(cudaGetLastError());

  void *device = runtimeAllocation();
  void *pinned = nullptr;
  REQUIRE(cudaMallocHost(&pinned, 4096) == cudaSuccess);
  alignas(4096) static std::array<char, 1 << 16> registered{};
  REQUIRE(cudaHostRegister(registered.data(), registered.size(), 0) == cudaSuccess);
  void *managed = nullptr;
  REQUIRE(cudaMallocManaged(&managed, 4096, cudaMemAttachGlobal) == cudaSuccess);
  CHECK(pointerAttribute<unsigned>(CU_POINTER_ATTRIBUTE_SYNC_MEMOPS, reinterpret_cast<CUdeviceptr>(managed)) == 1);
  CHECK(pointerAttribute<CUcontext>(CU_POINTER_ATTRIBUTE_CONTEXT, reinterpret_cast<CUdeviceptr>(managed)) == currentContextNow());
  CHECK(pointerAttribute<unsigned>(CU_POINTER_ATTRIBUTE_SYNC_MEMOPS, reinterpret_cast<CUdeviceptr>(device)) == 0);
  cudaStream_t stream = nullptr;
  REQUIRE(cudaStreamCreate(&stream) == cudaSuccess);
  cudaEvent_t event = nullptr;
  REQUIRE(cudaEventCreate(&event) == cudaSuccess);
  REQUIRE(cudaEventRecord(event, stream) == cudaSuccess);
  std::atomic<bool> ran{false};
  REQUIRE(cudaLaunchHostFunc(stream, delayedHostFunction, &ran) == cudaSuccess);
  auto *const primary = currentContextNow();

  REQUIRE(cudaDeviceReset() == cudaSuccess);
  CHECK(ran.load());
  CHECK(primaryState() == std::pair{0U, 0});
  CHECK(currentContextNow() == primary);
  CHECK(cudaPeekAtLastError() == cudaSuccess);
  CHECK(cudaStreamQuery(stream) == cudaErrorContextIsDestroyed);
  CHECK(cudaStreamSynchronize(stream) == cudaErrorContextIsDestroyed);
  CHECK(cudaStreamDestroy(stream) == cudaErrorContextIsDestroyed);
  unsigned flags = 0;
  CHECK(cudaStreamGetFlags(stream, &flags) == cudaErrorInvalidResourceHandle);
  CHECK(launch(stream) == cudaErrorContextIsDestroyed);
  CHECK(cudaFree(device) == cudaErrorInvalidValue);
  CHECK(primaryState().second == 1);
  CHECK(cudaFreeHost(pinned) == cudaErrorInvalidValue);
  CHECK(cudaHostUnregister(registered.data()) == cudaErrorHostMemoryNotRegistered);
  CHECK(cudaFree(managed) == cudaErrorInvalidValue);
  CHECK(cudaStreamQuery(stream) == cudaErrorInvalidResourceHandle);
  CHECK(cudaEventQuery(event) == cudaErrorInvalidResourceHandle);
  CHECK(cudaHostRegister(registered.data(), registered.size(), 0) == cudaSuccess);
  CHECK(cudaHostUnregister(registered.data()) == cudaSuccess);
  CHECK(reinterpret_cast<void *>(hostPointer) == counter);
  CHECK(*hostPointer == 100);
  describeManagedCounter(session.fixture);
  session.fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0});
  CHECK(launch(nullptr) == cudaSuccess);
  CHECK(cudaDeviceSynchronize() == cudaSuccess);
  CHECK(*hostPointer == 100);
  CHECK(primaryReferences() == 1);
  __cudaUnregisterFatBinary(handle);
}

TEST_CASE("cudaDeviceReset resets only a primary context that is current", "[cuda][code-mode]") {
  const FailureSession session;
  REQUIRE(cuCtxSetCurrent(nullptr) == CUDA_SUCCESS);
  auto *const primary = retainedPrimary();
  CHECK(cudaDeviceReset() == cudaSuccess);
  CHECK(primaryState().second == 1);
  REQUIRE(cuCtxSetCurrent(primary) == CUDA_SUCCESS);
  CHECK(cudaDeviceReset() == cudaSuccess);
  CHECK(primaryState().second == 0);
  CHECK(primaryReferences() == 1);

  retainedPrimary();
  runtimeAllocation();
  CHECK(primaryReferences() == 2);
  retainedPrimary();
  runtimeAllocation();
  CHECK(cudaDeviceReset() == cudaSuccess);
  CHECK(primaryReferences() == 1);

  REQUIRE(cuCtxSetCurrent(nullptr) == CUDA_SUCCESS);
  runtimeAllocation();
  REQUIRE(cuCtxSetCurrent(session.context) == CUDA_SUCCESS);
  CHECK(cudaDeviceReset() == cudaSuccess);
  CHECK(primaryState().second == 1);
  REQUIRE(cuCtxSetCurrent(nullptr) == CUDA_SUCCESS);
  CHECK(cudaDeviceReset() == cudaSuccess);
  CHECK(primaryState().second == 1);
  CHECK(primaryReferences() == 1);

  runtimeAllocation();
  CHECK(cudaDeviceReset() == cudaSuccess);
  CHECK(cudaDeviceReset() == cudaSuccess);
  CHECK(primaryReferences() == 0);

  runtimeAllocation();
  REQUIRE(cuDevicePrimaryCtxReset_v2(0) == CUDA_SUCCESS);
  CHECK(cudaDeviceReset() == cudaSuccess);
  CHECK(primaryReferences() == 1);

  runtimeAllocation();
  CHECK(primaryReferences() == 1);
  runtimeAllocation();
  std::thread([] {
    void *pointer = nullptr;
    CHECK(cudaMalloc(&pointer, 64) == cudaSuccess);
  }).join();
  CHECK(primaryReferences() == 1);

  runtimeAllocation();
  CHECK(cudaDeviceReset() == cudaSuccess);
  CHECK(cudaSetDevice(0) == cudaSuccess);
  CHECK(primaryState().second == 1);
  CHECK(primaryReferences() == 1);
}

TEST_CASE("CUDA runtime calls bring a reset primary context back", "[cuda][code-mode]") {
  const FailureSession session;
  REQUIRE(cuCtxSetCurrent(nullptr) == CUDA_SUCCESS);
  CHECK(cudaDeviceSynchronize() == cudaSuccess);
  cudaStream_t stream = nullptr;
  const std::array<std::function<cudaError_t()>, 4> reviving{[] { return cudaFree(nullptr); }, [] { return cudaDeviceSynchronize(); },
                                                             [&] { return cudaStreamCreate(&stream); },
                                                             [] { return cudaStreamQuery(nullptr); }};
  for (size_t index = 0; index < reviving.size(); ++index) {
    CAPTURE(index);
    runtimeAllocation();
    REQUIRE(cudaDeviceReset() == cudaSuccess);
    REQUIRE(primaryState().second == 0);
    CHECK(reviving[index]() == cudaSuccess);
    CHECK(primaryState().second == 1);
  }
  REQUIRE(cudaDeviceReset() == cudaSuccess);
  int device = -1;
  CHECK(cudaGetDevice(&device) == cudaSuccess);
  CHECK(cudaGetDeviceCount(&device) == cudaSuccess);
  CHECK(cudaPeekAtLastError() == cudaSuccess);
  CHECK(primaryState().second == 0);
}

TEST_CASE("CUDA a failed primary context cannot be made again", "[cuda][code-mode]") {
  FailureSession session;
  auto *const primary = retainedPrimary();
  REQUIRE(cuCtxSetCurrent(primary) == CUDA_SUCCESS);
  const std::string ptx(Ptx);
  session.loadKernel(ptx.c_str());
  session.fixture.failNextCompletion(gemstone::execution::FailureKind::IllegalAddress);
  REQUIRE(session.launch() == CUDA_SUCCESS);
  CHECK(cuCtxSynchronize() == CUDA_ERROR_ILLEGAL_ADDRESS);
  CHECK(retainedPrimary() == primary);
  REQUIRE(cuDevicePrimaryCtxReset_v2(0) == CUDA_SUCCESS);
  CUcontext context = nullptr;
  CHECK(cuDevicePrimaryCtxRetain(&context, 0) == CUDA_ERROR_ILLEGAL_ADDRESS);
  CUdeviceptr memory = 0;
  CHECK(cuMemAlloc_v2(&memory, 64) == CUDA_ERROR_CONTEXT_IS_DESTROYED);
  CHECK(primaryReferences() == 2);
  CHECK(cuDevicePrimaryCtxRetain(&context, 0) == CUDA_ERROR_ILLEGAL_ADDRESS);
  CHECK(cuCtxCreate_v2(&context, 0, 0) == CUDA_ERROR_ILLEGAL_ADDRESS);
  void *pointer = nullptr;
  CHECK(cudaMalloc(&pointer, 64) == cudaErrorDevicesUnavailable);
  CHECK(cudaDeviceReset() == cudaSuccess);
  CHECK(cudaMalloc(&pointer, 64) == cudaErrorDevicesUnavailable);
  CHECK(cudaFree(nullptr) == cudaErrorDevicesUnavailable);
}

TEST_CASE("CUDA managed globals of a module loaded through the driver are managed memory", "[cuda][code-mode]") {
  FailureSession session;
  const std::string text(ModuleManagedPtx);
  const auto fatbin = ptxFatbin(ModuleManagedPtx);
  const auto cubin = managedCubin();
  for (const void *image :
       {static_cast<const void *>(text.c_str()), static_cast<const void *>(fatbin.data()), static_cast<const void *>(cubin.data())}) {
    const auto allocations = session.fixture.allocationCount();
    describeModuleManaged(session.fixture);
    CUmodule module = nullptr;
    REQUIRE(cuModuleLoadData(&module, image) == CUDA_SUCCESS);
    CUdeviceptr value = 0;
    CUdeviceptr plain = 0;
    size_t bytes = 0;
    REQUIRE(cuModuleGetGlobal_v2(&value, &bytes, module, "value") == CUDA_SUCCESS);
    REQUIRE(cuModuleGetGlobal_v2(&plain, nullptr, module, "plain") == CUDA_SUCCESS);
    CHECK(bytes == 4);
    CHECK(pointerAttribute<unsigned>(CU_POINTER_ATTRIBUTE_IS_MANAGED, plain) == 0);
    CHECK(pointerAttribute<CUcontext>(CU_POINTER_ATTRIBUTE_CONTEXT, plain) == session.context);
    checkModuleManagedPointer(value, 4);
    auto *const host = reinterpret_cast<uint32_t *>(value);
    CHECK(*host == 7);
    *host = 40;
    uint32_t copied = 0;
    REQUIRE(cuMemcpyDtoH_v2(&copied, value, sizeof(copied)) == CUDA_SUCCESS);
    CHECK(copied == 40);
    REQUIRE(cuCtxSetCurrent(nullptr) == CUDA_SUCCESS);
    CHECK(*host == 40);
    REQUIRE(cuCtxSetCurrent(session.context) == CUDA_SUCCESS);

    describeModuleManaged(session.fixture);
    CUmodule second = nullptr;
    REQUIRE(cuModuleLoadData(&second, image) == CUDA_SUCCESS);
    CUdeviceptr again = 0;
    REQUIRE(cuModuleGetGlobal_v2(&again, nullptr, second, "value") == CUDA_SUCCESS);
    CHECK(again != value);
    CHECK(*reinterpret_cast<uint32_t *>(again) == 7);
    REQUIRE(cuModuleUnload(module) == CUDA_SUCCESS);
    REQUIRE(cuModuleUnload(second) == CUDA_SUCCESS);
    unsigned managed = 0;
    CHECK(cuPointerGetAttribute(&managed, CU_POINTER_ATTRIBUTE_IS_MANAGED, value) == CUDA_ERROR_INVALID_VALUE);
    CHECK(session.fixture.allocationCount() == allocations);
  }

  const auto allocations = session.fixture.allocationCount();
  CUcontext owner = nullptr;
  REQUIRE(cuCtxCreate_v2(&owner, 0, 0) == CUDA_SUCCESS);
  describeModuleManaged(session.fixture);
  CUmodule module = nullptr;
  REQUIRE(cuModuleLoadData(&module, fatbin.data()) == CUDA_SUCCESS);
  CUdeviceptr value = 0;
  REQUIRE(cuModuleGetGlobal_v2(&value, nullptr, module, "value") == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(owner) == CUDA_SUCCESS);
  unsigned managed = 0;
  CHECK(cuPointerGetAttribute(&managed, CU_POINTER_ATTRIBUTE_IS_MANAGED, value) == CUDA_ERROR_INVALID_VALUE);
  CHECK(session.fixture.allocationCount() == allocations);
}

TEST_CASE("CUDA libraries give their managed variables", "[cuda][code-mode]") {
  FailureSession session;
  auto fatbin = ptxFatbin(ModuleManagedPtx);
  describeModuleManaged(session.fixture);
  CUlibrary library = nullptr;
  REQUIRE(cuLibraryLoadData(&library, fatbin.data(), nullptr, nullptr, 0, nullptr, nullptr, 0) == CUDA_SUCCESS);
  CUdeviceptr managed = 0;
  size_t bytes = 0;
  REQUIRE(cuLibraryGetManaged(&managed, &bytes, library, "value") == CUDA_SUCCESS);
  CHECK(bytes == 4);
  CHECK(*reinterpret_cast<uint32_t *>(managed) == 7);
  checkModuleManagedPointer(managed, 4);
  CUdeviceptr global = 0;
  REQUIRE(cuLibraryGetGlobal(&global, &bytes, library, "value") == CUDA_SUCCESS);
  CHECK(global == managed);
  CHECK(cuLibraryGetManaged(&global, &bytes, library, "plain") == CUDA_ERROR_NOT_FOUND);
  CHECK(cuLibraryGetManaged(&global, &bytes, library, "absent") == CUDA_ERROR_NOT_FOUND);
  REQUIRE(cuLibraryUnload(library) == CUDA_SUCCESS);
}

TEST_CASE("CUDA fat binary exit child", "[.]") {
  const int variant = std::stoi(gemstone::environment::value(ExitCaseVariable).value_or("0"));
  registerFatBinaryUntilExit(variant % 2 == 0, static_cast<ContextAtExit>(variant / 2));
}

TEST_CASE("CUDA fat binaries unregister at process exit", "[cuda][code-mode]") {
  for (int variant = 0; variant < 6; ++variant) {
    CAPTURE(variant);
    const gemstone_test::Environment selected(ExitCaseVariable, std::to_string(variant).c_str());
    const auto outcome = gemstone_test::runChildTest("CUDA fat binary exit child");
    CAPTURE(outcome.output);
    CHECK(outcome.signal == 0);
    CHECK(outcome.exitCode == 0);
  }
}

TEST_CASE("CUDA managed variable registration clears a pointer from a failed load", "[cuda][code-mode]") {
  FailureSession session;
  constexpr char managedPtx[] = ".version 8.0\n.target sm_89\n.address_size 64\n.global .align 4 .u32 managed_counter;\n"
                                ".global .align 4 .u32 unbound_counter;\n"
                                ".visible .entry probe() { ret; }\n";
  auto fatbin = ptxFatbin(managedPtx);
  void **handle = __cudaRegisterFatBinary(fatbin.data());
  REQUIRE(handle != nullptr);
  session.fixture.programCatalogue({{.name = "probe", .linkageName = "probe"}},
                                   {{.name = "managed_counter", .virtualAddress = 0x100, .size = 4, .pointerOffsets = {}},
                                    {.name = "unbound_counter", .virtualAddress = 0x104, .size = 4, .pointerOffsets = {}}});
  session.fixture.describeGlobal("managed_counter", 4, {7, 0, 0, 0});
  session.fixture.describeGlobal("unbound_counter", 4);
  session.fixture.expectGlobalBinding("managed_counter", 0, {});
  int *hostPointer = nullptr;
  __cudaRegisterManagedVar(handle, reinterpret_cast<void **>(&hostPointer), nullptr, "managed_counter", 0, sizeof(int), 0, 0);
  CHECK(__cudaInitModule(handle) == 0);
  CHECK(hostPointer == nullptr);
  __cudaUnregisterFatBinary(handle);
}

TEST_CASE("CUDA occupancy calculator suggests potential block sizes and queries stream priority", "[cuda][code-mode]") {
  FailureSession session;
  session.loadKernel(Ptx);
  int minGridSize = 0;
  int blockSize = 0;
  REQUIRE(cuOccupancyMaxPotentialBlockSize(&minGridSize, &blockSize, session.function, nullptr, 0, 0) == CUDA_SUCCESS);
  CHECK(blockSize > 0);
  CHECK(minGridSize > 0);

  int blockSizeWithFlags = 0;
  int minGridSizeWithFlags = 0;
  REQUIRE(cuOccupancyMaxPotentialBlockSizeWithFlags(&minGridSizeWithFlags, &blockSizeWithFlags, session.function, nullptr, 0, 0, 0)
          == CUDA_SUCCESS);
  CHECK(blockSizeWithFlags == blockSize);
  CHECK(minGridSizeWithFlags == minGridSize);

  CUstream stream = nullptr;
  REQUIRE(cuStreamCreateWithPriority(&stream, 0, -1) == CUDA_SUCCESS);
  int priority = 0;
  REQUIRE(cuStreamGetPriority(stream, &priority) == CUDA_SUCCESS);
  CHECK(priority == -1);
  int defaultPriority = -1;
  REQUIRE(cuStreamGetPriority(nullptr, &defaultPriority) == CUDA_SUCCESS);
  CHECK(defaultPriority == 0);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);

  cudaStream_t runtimeStream = nullptr;
  REQUIRE(cudaStreamCreateWithPriority(&runtimeStream, 0, -2) == cudaSuccess);
  int runtimePriority = 0;
  REQUIRE(cudaStreamGetPriority(runtimeStream, &runtimePriority) == cudaSuccess);
  CHECK(runtimePriority == -2);
  REQUIRE(cudaStreamDestroy(runtimeStream) == cudaSuccess);
}

TEST_CASE("CUDA SASS routes link for the newest target nvJitLink knows when no device was chosen", "[cuda][code-mode]") {
  const gemstone_test::Environment newest("FAKE_NVJITLINK_NEWEST", GENERATE("89", "121"));
  const FakeNvJitLink jit("1");
  const gemstone_test::Environment codeMode(gemstone::environment::CudaCodeMode, "sass");
  FailureSession session(0, nullptr);
  session.loadKernel(Ptx);
  CHECK(session.fixture.lastProgramImage() == executableCubin());

  std::array<char, 256> log{};
  CUjit_option options[] = {CU_JIT_ERROR_LOG_BUFFER, CU_JIT_ERROR_LOG_BUFFER_SIZE_BYTES};
  void *values[] = {log.data(), reinterpret_cast<void *>(uintptr_t{log.size()})};
  CUlinkState state = nullptr;
  REQUIRE(cuLinkCreate(2, options, values, &state) == CUDA_SUCCESS);
  std::string ptx(Ptx);
  REQUIRE(cuLinkAddData(state, CU_JIT_INPUT_PTX, ptx.data(), ptx.size() + 1, nullptr, 0, nullptr, nullptr) == CUDA_SUCCESS);
  void *image = nullptr;
  size_t size = 0;
  CHECK(cuLinkComplete(state, &image, &size) == CUDA_SUCCESS);
  CHECK(std::string(log.data()).empty());
  CHECK(cuLinkDestroy(state) == CUDA_SUCCESS);
}

TEST_CASE("CUDA SASS routes try one nvJitLink target for a chosen device or without any usable one", "[cuda][code-mode]") {
  const auto [target, known] =
      GENERATE(std::pair<const char *, const char *>{"compute_89", "80"}, std::pair<const char *, const char *>{nullptr, "0"});
  const gemstone_test::Environment newest("FAKE_NVJITLINK_NEWEST", known);
  const FakeNvJitLink jit("1");
  const gemstone_test::Environment codeMode(gemstone::environment::CudaCodeMode, "sass");
  FailureSession session(0, target);
  CHECK(session.load(".version 8.0\n.target sm_50\n.address_size 64\n.visible .entry probe() { ret; }\n") == CUDA_ERROR_NO_BINARY_FOR_GPU);
}

TEST_CASE("CUDA loads a cubin of any architecture when no device was chosen", "[cuda][code-mode]") {
  const gemstone_test::Environment codeMode(gemstone::environment::CudaCodeMode, GENERATE("ptx", "sass"));
  FailureSession session(0, nullptr);
  const auto cubin = cubinOfArch(GENERATE(uint8_t{75}, uint8_t{89}, uint8_t{120}, uint8_t{121}));
  session.loadKernel(cubin.data());
  CHECK(session.fixture.lastProgramImage() == cubin);
}

TEST_CASE("CUDA fatbins without PTX need SASS of the default target's major version", "[cuda][code-mode]") {
  FailureSession session(0, nullptr);
  CUmodule module = nullptr;
  for (const auto arch : {75, 89}) {
    INFO("sm_" << arch);
    const auto fatbin = cubinFatbin(arch, cubinOfArch(static_cast<uint8_t>(arch)));
    CHECK(session.load(fatbin.data()) == CUDA_ERROR_NOT_SUPPORTED);
    CHECK(loadAsStaticRuntime(&module, fatbin) == CUDA_ERROR_NOT_SUPPORTED);
  }
  for (const auto arch : {120, 121}) {
    INFO("sm_" << arch);
    const auto cubin = cubinOfArch(static_cast<uint8_t>(arch));
    const auto fatbin = cubinFatbin(arch, cubin);
    CHECK(session.load(fatbin.data()) == CUDA_SUCCESS);
    CHECK(session.fixture.lastProgramImage() == cubin);
    CHECK(loadAsStaticRuntime(&module, fatbin) == CUDA_SUCCESS);
  }
}

TEST_CASE("CUDA fatbins with PTX and SASS load in every code mode when no device was chosen", "[cuda][code-mode]") {
  const auto *const mode = GENERATE("", "ptx", "sass");
  const gemstone_test::Environment codeMode(gemstone::environment::CudaCodeMode, *mode ? mode : nullptr);
  FailureSession session(0, nullptr);
  const auto cubin = cubinOfArch(120);
  auto fatbin = ptxFatbin();
  appendFatbinEntry(fatbin, 2, 120, cubin.data(), cubin.size());
  store64(fatbin, 8, fatbin.size() - 16);
  CHECK(session.load(fatbin.data()) == CUDA_SUCCESS);
  const bool sass = std::string_view(mode) == "sass";
  CHECK(session.fixture.lastProgramImage() == (sass ? cubin : std::vector<uint8_t>(Ptx, Ptx + std::strlen(Ptx))));
}

TEST_CASE("CUDA empty modules name the reported target when no device was chosen", "[cuda][code-mode]") {
  FailureSession session(0, nullptr);
  int major = 0;
  int minor = 0;
  REQUIRE(cuDeviceGetAttribute(&major, CU_DEVICE_ATTRIBUTE_COMPUTE_CAPABILITY_MAJOR, 0) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGetAttribute(&minor, CU_DEVICE_ATTRIBUTE_COMPUTE_CAPABILITY_MINOR, 0) == CUDA_SUCCESS);
  const auto fatbin = metadataFatbin(minimalCubin());
  REQUIRE(session.load(fatbin.data()) == CUDA_SUCCESS);
  const auto image = session.fixture.lastProgramImage();
  CHECK(std::string(image.begin(), image.end()).contains(".target sm_" + std::to_string((major * 10) + minor) + "\n"));
}

TEST_CASE("CUDA functions from PTX report the reported target when no device was chosen", "[cuda][code-mode]") {
  const gemstone_test::Environment codeMode(gemstone::environment::CudaCodeMode, "ptx");
  FailureSession session(0, nullptr);
  int major = 0;
  int minor = 0;
  REQUIRE(cuDeviceGetAttribute(&major, CU_DEVICE_ATTRIBUTE_COMPUTE_CAPABILITY_MAJOR, 0) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGetAttribute(&minor, CU_DEVICE_ATTRIBUTE_COMPUTE_CAPABILITY_MINOR, 0) == CUDA_SUCCESS);
  session.loadKernel(Ptx);
  int version = 0;
  REQUIRE(cuFuncGetAttribute(&version, CU_FUNC_ATTRIBUTE_BINARY_VERSION, session.function) == CUDA_SUCCESS);
  CHECK(version == (major * 10) + minor);
}

TEST_CASE("CUDA loads only machine code a chosen device runs", "[cuda][code-mode]") {
  const gemstone_test::Environment codeMode(gemstone::environment::CudaCodeMode, GENERATE("ptx", "sass"));
  const auto device = GENERATE(DeviceBinaries{.target = "compute_89", .runs = {80, 86, 89}, .refused = {75, 90, 120}},
                               DeviceBinaries{.target = "sm_86", .runs = {80, 86}, .refused = {75, 89, 90}},
                               DeviceBinaries{.target = "sm_120", .runs = {120}, .refused = {75, 89, 121}});
  FailureSession session(0, device.target);
  CUmodule module = nullptr;
  for (const auto arch : device.refused) {
    INFO(device.target << " refuses sm_" << int{arch});
    const auto cubin = cubinOfArch(arch);
    const auto fatbin = cubinFatbin(arch, cubin);
    for (const auto &image : {cubin, fatbin}) {
      CHECK(session.load(image.data()) == CUDA_ERROR_NO_BINARY_FOR_GPU);
      CHECK(cuModuleLoadDataEx(&module, image.data(), 0, nullptr, nullptr) == CUDA_ERROR_NO_BINARY_FOR_GPU);
      CHECK(cuModuleLoadFatBinary(&module, image.data()) == CUDA_ERROR_NO_BINARY_FOR_GPU);
    }
    CHECK(loadAsStaticRuntime(&module, fatbin) == CUDA_ERROR_NO_BINARY_FOR_GPU);
  }
  for (const auto arch : device.runs) {
    INFO(device.target << " runs sm_" << int{arch});
    const auto cubin = cubinOfArch(arch);
    const auto fatbin = cubinFatbin(arch, cubin);
    for (const auto &image : {cubin, fatbin}) {
      REQUIRE(session.load(image.data()) == CUDA_SUCCESS);
      CHECK(session.fixture.lastProgramImage() == cubin);
    }
    CHECK(loadAsStaticRuntime(&module, fatbin) == CUDA_SUCCESS);
  }
}

TEST_CASE("CUDA runtime launches report machine code the chosen device cannot run", "[cuda][code-mode]") {
  const FailureSession session;
  auto fatbin = cubinFatbin(75, cubinOfArch(75));
  char hostProbe = 0;
  void **const handle = __cudaRegisterFatBinary(fatbin.data());
  __cudaRegisterFunction(handle, &hostProbe, nullptr, "probe", 0, nullptr, nullptr, nullptr, nullptr, nullptr);
  cudaFuncAttributes attributes{};
  CHECK(cudaFuncGetAttributes(&attributes, &hostProbe) == cudaErrorNoKernelImageForDevice);
  __cudaUnregisterFatBinary(handle);
}

TEST_CASE("CUDA chosen devices compile PTX when a fatbin's SASS cannot run there", "[cuda][code-mode]") {
  const FakeNvJitLink jit("1");
  const gemstone_test::Environment codeMode(gemstone::environment::CudaCodeMode, "sass");
  FailureSession session;
  const auto arch = GENERATE(uint8_t{75}, uint8_t{90});
  const auto fatbin = withCubin(ptxFatbin(), arch, cubinOfArch(arch));
  REQUIRE(session.load(fatbin.data()) == CUDA_SUCCESS);
  CHECK(session.fixture.lastProgramImage() == executableCubin());
  REQUIRE(cuModuleLoadFatBinary(&session.module, fatbin.data()) == CUDA_SUCCESS);
  CHECK(session.fixture.lastProgramImage() == executableCubin());
  CUmodule module = nullptr;
  REQUIRE(loadAsStaticRuntime(&module, fatbin) == CUDA_SUCCESS);
  CHECK(session.fixture.lastProgramImage() == executableCubin());
}

TEST_CASE("CUDA SASS routes compile a PTX-only fatbin for a chosen device", "[cuda][code-mode]") {
  const FakeNvJitLink jit("1");
  const gemstone_test::Environment codeMode(gemstone::environment::CudaCodeMode, "sass");
  FailureSession session;
  const auto fatbin = ptxFatbin();
  session.loadKernel(fatbin.data());
  CHECK(session.fixture.lastProgramImage() == executableCubin());
  CHECK(session.launch() == CUDA_SUCCESS);
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
  CHECK(session.fixture.launches.load() == 1);
}

TEST_CASE("CUDA links only machine code a chosen device runs", "[cuda][code-mode]") {
  const gemstone_test::Environment codeMode(gemstone::environment::CudaCodeMode, GENERATE("ptx", "sass"));
  FailureSession session;
  const auto link = [](CUjitInputType type, std::vector<uint8_t> input) {
    CUlinkState state = nullptr;
    REQUIRE(cuLinkCreate(0, nullptr, nullptr, &state) == CUDA_SUCCESS);
    REQUIRE(cuLinkAddData(state, type, input.data(), input.size(), nullptr, 0, nullptr, nullptr) == CUDA_SUCCESS);
    void *image = nullptr;
    size_t size = 0;
    const auto status = cuLinkComplete(state, &image, &size);
    std::vector<uint8_t> linked;
    if (status == CUDA_SUCCESS) linked.assign(static_cast<const uint8_t *>(image), static_cast<const uint8_t *>(image) + size);
    CHECK(cuLinkDestroy(state) == CUDA_SUCCESS);
    return std::pair{status, linked};
  };
  for (const auto arch : {uint8_t{86}, uint8_t{89}}) {
    INFO("sm_" << int{arch});
    const auto cubin = linkerCubin(arch, Relocatable);
    CHECK(link(CU_JIT_INPUT_CUBIN, cubin) == std::pair{CUDA_SUCCESS, cubin});
    const auto [status, linked] = link(CU_JIT_INPUT_FATBINARY, cubinFatbin(arch, cubin));
    REQUIRE(status == CUDA_SUCCESS);
    REQUIRE(session.load(linked.data()) == CUDA_SUCCESS);
    CHECK(session.fixture.lastProgramImage() == cubin);
  }
  for (const auto arch : {uint8_t{75}, uint8_t{90}, uint8_t{120}}) {
    INFO("sm_" << int{arch});
    CHECK(link(CU_JIT_INPUT_CUBIN, linkerCubin(arch, Relocatable)).first == CUDA_ERROR_NO_BINARY_FOR_GPU);
  }
  CHECK(link(CU_JIT_INPUT_CUBIN, linkerCubin(89, Executable)).first == CUDA_ERROR_NO_BINARY_FOR_GPU);
  CHECK(link(CU_JIT_INPUT_FATBINARY, cubinFatbin(89, linkerCubin(89, Executable))).first == CUDA_ERROR_NO_BINARY_FOR_GPU);
  for (const auto &skipped :
       {cubinFatbin(75, linkerCubin(75, Relocatable)), cubinFatbin(90, linkerCubin(90, Executable)), newerPtxFatbin()}) {
    const auto [status, linked] = link(CU_JIT_INPUT_FATBINARY, skipped);
    CHECK(status == CUDA_SUCCESS);
    const std::string text(linked.begin(), linked.end());
    CHECK(text.contains(".target sm_89"));
    CHECK_FALSE(text.contains(".entry"));
  }
}

TEST_CASE("CUDA libraries report an unusable image at first use", "[cuda][code-mode]") {
  const FailureSession session;
  const auto text = [](std::string_view source) {
    std::vector<uint8_t> bytes(source.begin(), source.end());
    bytes.push_back(0);
    return bytes;
  };
  std::vector<uint8_t> header(200);
  std::memcpy(header.data(), "\177ELF", 4);
  const std::array<std::pair<std::vector<uint8_t>, CUresult>, 6> images{
      {{cubinOfArch(90), CUDA_ERROR_NO_BINARY_FOR_GPU},
       {cubinFatbin(90, cubinOfArch(90)), CUDA_ERROR_NO_BINARY_FOR_GPU},
       {newerPtxFatbin(), CUDA_ERROR_NO_BINARY_FOR_GPU},
       {text(".version 9.3\n.target sm_120\n.address_size 64\n.visible .entry probe() { ret; }\n"), CUDA_ERROR_INVALID_PTX},
       {text("not an image"), CUDA_ERROR_INVALID_IMAGE},
       {header, CUDA_ERROR_INVALID_IMAGE}}};
  const auto loads = session.fixture.programLoads.load();
  for (size_t index = 0; index < images.size(); ++index) {
    CAPTURE(index);
    const auto &[image, status] = images[index];
    CUlibrary library = nullptr;
    REQUIRE(cuLibraryLoadData(&library, image.data(), nullptr, nullptr, 0, nullptr, nullptr, 0) == CUDA_SUCCESS);
    CUmodule module = nullptr;
    CUkernel kernel = nullptr;
    CUdeviceptr global = 0;
    size_t bytes = 0;
    CHECK(cuLibraryGetModule(&module, library) == status);
    CHECK(cuLibraryGetKernel(&kernel, library, "probe") == status);
    CHECK(cuLibraryGetKernel(&kernel, library, "absent") == status);
    CHECK(cuLibraryGetGlobal(&global, &bytes, library, "absent") == status);
    CHECK(cuLibraryGetManaged(&global, &bytes, library, "absent") == status);
    CHECK(cuLibraryUnload(library) == CUDA_SUCCESS);
  }
  CHECK(session.fixture.programLoads.load() == loads);

  std::vector<uint8_t> truncated(64);
  std::memcpy(truncated.data(), "\x50\xed\x55\xba", 4);
  for (const auto &image : {text("not an image"), std::vector<uint8_t>(64), header, truncated}) {
    CUmodule refused = nullptr;
    CHECK(cuModuleLoadData(&refused, image.data()) == CUDA_ERROR_INVALID_IMAGE);
  }

  alignas(8) static uint8_t loaded[1024];
  const auto foreign = cubinFatbin(90, cubinOfArch(90));
  REQUIRE(foreign.size() <= sizeof(loaded));
  std::copy(foreign.begin(), foreign.end(), loaded);
  CUlibrary library = nullptr;
  REQUIRE(cuLibraryLoadData(&library, loaded, nullptr, nullptr, 0, nullptr, nullptr, 0) == CUDA_SUCCESS);
  CUmodule module = nullptr;
  CHECK(cuLibraryGetModule(&module, library) == CUDA_ERROR_NO_BINARY_FOR_GPU);
  CHECK(cuLibraryUnload(library) == CUDA_SUCCESS);
}

TEST_CASE("CUDA links ignore a raw cubin passed as a host object", "[cuda][code-mode]") {
  const gemstone_test::Environment codeMode(gemstone::environment::CudaCodeMode, "ptx");
  const FailureSession session;
  struct Input {
    CUjitInputType type;
    std::vector<uint8_t> data;
    CUresult status;
  };
  const auto link = [](std::vector<Input> inputs) {
    CUlinkState state = nullptr;
    REQUIRE(cuLinkCreate(0, nullptr, nullptr, &state) == CUDA_SUCCESS);
    for (auto &input : inputs)
      CHECK(cuLinkAddData(state, input.type, input.data.data(), input.data.size(), nullptr, 0, nullptr, nullptr) == input.status);
    void *image = nullptr;
    size_t size = 0;
    REQUIRE(cuLinkComplete(state, &image, &size) == CUDA_SUCCESS);
    const std::string linked(static_cast<const char *>(image), size);
    CHECK(cuLinkDestroy(state) == CUDA_SUCCESS);
    return linked;
  };
  const std::string source(Ptx);
  const Input ptx{.type = CU_JIT_INPUT_PTX, .data = {source.c_str(), source.c_str() + source.size() + 1}, .status = CUDA_SUCCESS};
  const Input invalid{.type = CU_JIT_INPUT_PTX,
                      .data = {'.', 't', 'a', 'r', 'g', 'e', 't', ' ', 's', 'm', '_', '1', '2', '0', 0},
                      .status = CUDA_ERROR_INVALID_PTX};
  const auto alone = link({ptx});
  const auto empty = link({});
  CHECK(empty.contains(".target sm_89"));
  CHECK_FALSE(empty.contains(".entry"));
  for (const auto arch : {uint8_t{89}, uint8_t{90}})
    for (const auto type : {Relocatable, Executable}) {
      CAPTURE(int{arch}, int{type});
      const Input object{.type = CU_JIT_INPUT_OBJECT, .data = linkerCubin(arch, type), .status = CUDA_SUCCESS};
      CHECK(link({object}) == empty);
      CHECK(link({object, ptx}) == alone);
      CHECK(link({ptx, object}) == alone);
    }
  for (const auto &refused :
       {cubinFatbin(89, linkerCubin(89, Relocatable)), std::vector<uint8_t>(source.begin(), source.end()), std::vector<uint8_t>(20, 'x')}) {
    const Input object{.type = CU_JIT_INPUT_OBJECT, .data = refused, .status = CUDA_ERROR_UNKNOWN};
    CHECK(link({object}) == empty);
    CHECK(link({object, ptx}) == alone);
  }
  CHECK(link({invalid}) == empty);
  CHECK(link({invalid, ptx}) == alone);
  CHECK(link({ptx, invalid}) == alone);
}

TEST_CASE("CUDA links a cubin of any kind and architecture when no device was chosen", "[cuda][code-mode]") {
  const FailureSession session(0, nullptr);
  const auto cubin = linkerCubin(75, Executable);
  CUlinkState state = nullptr;
  REQUIRE(cuLinkCreate(0, nullptr, nullptr, &state) == CUDA_SUCCESS);
  auto input = cubin;
  REQUIRE(cuLinkAddData(state, CU_JIT_INPUT_CUBIN, input.data(), input.size(), nullptr, 0, nullptr, nullptr) == CUDA_SUCCESS);
  void *image = nullptr;
  size_t size = 0;
  REQUIRE(cuLinkComplete(state, &image, &size) == CUDA_SUCCESS);
  CHECK(std::vector<uint8_t>(static_cast<const uint8_t *>(image), static_cast<const uint8_t *>(image) + size) == cubin);
  CHECK(cuLinkDestroy(state) == CUDA_SUCCESS);
}
