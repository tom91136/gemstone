#include <array>
#include <cstdint>
#include <cstdio>
#include <cstring>
#include <fstream>
#include <string>
#include <utility>
#include <vector>

#include <elf.h>

#include <catch2/catch_test_macros.hpp>
#include <cuda.h>

#include <gemstone/test_support.hpp>

#include "../../rpc/test/rpc_fixture.hpp"
#include "cupti/gemstone_cupti_callbacks.hpp"
#include <environment_keys.hpp>

extern "C" CUresult cuCtxCreate_v2(CUcontext *context, unsigned flags, CUdevice device);
extern "C" CUresult cuLaunchKernel_ptsz(CUfunction, unsigned, unsigned, unsigned, unsigned, unsigned, unsigned, unsigned, CUstream, void **,
                                        void **);
extern "C" CUresult cuMemcpyHtoDAsync_v2_ptsz(CUdeviceptr, const void *, size_t, CUstream);

namespace {

gemstone_test::RpcFixture fixture;
const std::string Endpoint = fixture.endpoint();
const gemstone_test::Environment RpcEndpoint(gemstone::environment::RpcEndpoint, Endpoint.c_str());
const gemstone_test::Environment RpcClient(gemstone::environment::RpcClientId, "42");
const gemstone_test::Environment Target(gemstone::environment::TargetArch, "sm_89");

using ExportId = std::array<unsigned char, 16>;

constexpr ExportId SubscriberId{0x2c, 0x8e, 0x0a, 0xd8, 0x07, 0x10, 0xab, 0x4e, 0x90, 0xdd, 0x54, 0x71, 0x9f, 0xe5, 0xf7, 0x4b};
constexpr ExportId ProfilingId{0x7c, 0xb6, 0x3f, 0x9b, 0x9c, 0xa4, 0x8e, 0x42, 0xa4, 0x84, 0xbe, 0xb6, 0x6e, 0x6a, 0xed, 0x7f};

constexpr size_t SubscriberReleaseSlot = 4;
constexpr size_t SubscriberEnableSlot = 6;
constexpr size_t SubscriberRegisterSlot = 11;
constexpr size_t ProfilingTeardownSlot = 68;
constexpr uint32_t DriverApiDomain = 6;
constexpr uint32_t CuCtxSynchronizeCallback = 17;
constexpr uint32_t CuLaunchKernelCallback = 307;
constexpr uint32_t CuCtxSynchronizeV2Callback = 800;
constexpr uint32_t CuLaunchKernelPtszCallback = 442;
constexpr uint32_t CuCtxGetCurrentCallback = 304;
constexpr uint32_t CuTensorMapEncodeIm2colWideCallback = 781;
constexpr uint32_t CuMemcpyHtoDAsyncV2PtszCallback = 421;

struct DriverApi {
  uint32_t size;
  uint32_t reserved0;
  uint32_t contextUid;
  uint32_t reserved1;
  uint64_t reserved2;
  uint64_t reserved3;
  uint64_t correlationData;
  void *functionReturnValue;
  const char *functionName;
  const void *functionParams;
  CUcontext context;
  uint64_t reserved9;
  uint64_t phaseCallbackId;
  uint64_t reserved11;
  uint64_t reserved12;
};

struct LaunchKernel {
  CUfunction function;
  unsigned gridX;
  unsigned gridY;
  unsigned gridZ;
  unsigned blockX;
  unsigned blockY;
  unsigned blockZ;
  unsigned sharedMemoryBytes;
  CUstream stream;
  void **kernelParams;
  void **extra;
};

struct Delivery {
  uint32_t domain;
  uint32_t callback;
  std::string name;
  std::vector<unsigned char> bytes;
  CUresult returnValue;
  std::vector<unsigned char> params;

  template <class Params> [[nodiscard]] Params as() const {
    REQUIRE(bytes.size() >= sizeof(Params));
    Params value{};
    std::memcpy(&value, bytes.data(), sizeof(Params));
    return value;
  }

  template <class Params> [[nodiscard]] Params arguments() const {
    REQUIRE(params.size() >= sizeof(Params));
    Params value{};
    std::memcpy(&value, params.data(), sizeof(Params));
    return value;
  }

  [[nodiscard]] uint64_t word(size_t index) const {
    REQUIRE(bytes.size() >= (index + 1) * sizeof(uint64_t));
    uint64_t value = 0;
    std::memcpy(&value, bytes.data() + (index * sizeof(uint64_t)), sizeof(value));
    return value;
  }

  [[nodiscard]] uint32_t phase() const { return static_cast<uint32_t>(word(10) >> 32); }
};

size_t paramsSize(uint32_t callback) {
  if (callback == CuLaunchKernelCallback) return sizeof(LaunchKernel);
  if (callback == CuCtxGetCurrentCallback) return sizeof(gemstone::cuda::cupti::cuCtxGetCurrent_params);
  if (callback == CuTensorMapEncodeIm2colWideCallback) return sizeof(gemstone::cuda::cupti::cuTensorMapEncodeIm2colWide_params);
  if (callback == CuMemcpyHtoDAsyncV2PtszCallback) return sizeof(gemstone::cuda::cupti::cuMemcpyHtoDAsync_v2_ptsz_params);
  return 0;
}

void record(void *argument, uint32_t domain, uint32_t callback, const void *params) {
  uint32_t size = 0;
  std::memcpy(&size, params, sizeof(size));
  const auto *const bytes = static_cast<const unsigned char *>(params);
  Delivery delivery{
      .domain = domain, .callback = callback, .name = {}, .bytes = {bytes, bytes + size}, .returnValue = CUDA_SUCCESS, .params = {}};
  if (domain == DriverApiDomain) {
    const auto header = *static_cast<const DriverApi *>(params);
    delivery.name = header.functionName ? header.functionName : "";
    if (header.functionReturnValue) delivery.returnValue = *static_cast<const CUresult *>(header.functionReturnValue);
    if (header.functionParams) {
      const auto size = paramsSize(callback);
      delivery.params.assign(static_cast<const unsigned char *>(header.functionParams),
                             static_cast<const unsigned char *>(header.functionParams) + size);
    }
  }
  static_cast<std::vector<Delivery> *>(argument)->push_back(std::move(delivery));
}

template <class Function> Function slot(const ExportId &id, size_t index) {
  const void *table = nullptr;
  REQUIRE(cuGetExportTable(&table, reinterpret_cast<const CUuuid *>(id.data())) == CUDA_SUCCESS);
  return reinterpret_cast<Function>(reinterpret_cast<uintptr_t>(static_cast<const void *const *>(table)[index]));
}

using DriverCallback = void (*)(void *, uint32_t, uint32_t, const void *);
using SubscriberRegister = CUresult (*)(uint32_t *, DriverCallback, void *);
using SubscriberRelease = CUresult (*)(uint32_t);
using SubscriberEnable = CUresult (*)(int, uint32_t, uint32_t, uint32_t);

class Subscriber {
  uint32_t id = 0;

public:
  mutable std::vector<Delivery> deliveries;

  Subscriber() { REQUIRE(slot<SubscriberRegister>(SubscriberId, SubscriberRegisterSlot)(&id, record, &deliveries) == CUDA_SUCCESS); }
  Subscriber(const Subscriber &) = delete;
  Subscriber &operator=(const Subscriber &) = delete;
  ~Subscriber() { release(); }

  void enable(uint32_t domain, uint32_t callback, bool on = true) const {
    REQUIRE(slot<SubscriberEnable>(SubscriberId, SubscriberEnableSlot)(on ? 1 : 0, id, domain, callback) == CUDA_SUCCESS);
  }

  void release() {
    if (id != 0) CHECK(slot<SubscriberRelease>(SubscriberId, SubscriberReleaseSlot)(id) == CUDA_SUCCESS);
    id = 0;
  }
};

CUcontext createContext() {
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  CUcontext context = nullptr;
  REQUIRE(cuCtxCreate_v2(&context, 0, 0) == CUDA_SUCCESS);
  return context;
}

std::vector<unsigned char> cubinOf(const std::string &function) {
  const std::string strings = std::string(1, '\0') + function + std::string(1, '\0');
  const Elf64_Sym symbols[2]{
      {}, {.st_name = 1, .st_info = ELF64_ST_INFO(STB_LOCAL, STT_FUNC), .st_other = 0, .st_shndx = 0, .st_value = 0, .st_size = 0}};
  const auto stringsOffset = sizeof(Elf64_Ehdr);
  const auto symbolsOffset = (stringsOffset + strings.size() + 7) & ~size_t{7};
  const auto sectionsOffset = symbolsOffset + sizeof(symbols);
  Elf64_Shdr sections[3]{};
  Elf64_Shdr &symbolTable = sections[1];
  symbolTable.sh_type = SHT_SYMTAB;
  symbolTable.sh_offset = symbolsOffset;
  symbolTable.sh_size = sizeof(symbols);
  symbolTable.sh_link = 2;
  symbolTable.sh_entsize = sizeof(Elf64_Sym);
  Elf64_Shdr &stringTable = sections[2];
  stringTable.sh_type = SHT_STRTAB;
  stringTable.sh_offset = stringsOffset;
  stringTable.sh_size = strings.size();
  Elf64_Ehdr header{};
  std::memcpy(header.e_ident, ELFMAG, SELFMAG);
  header.e_ident[EI_CLASS] = ELFCLASS64;
  header.e_ident[EI_DATA] = ELFDATA2LSB;
  header.e_ident[EI_VERSION] = EV_CURRENT;
  header.e_type = ET_REL;
  header.e_machine = EM_CUDA;
  header.e_version = EV_CURRENT;
  header.e_shoff = sectionsOffset;
  header.e_ehsize = sizeof(Elf64_Ehdr);
  header.e_shentsize = sizeof(Elf64_Shdr);
  header.e_shnum = 3;
  std::vector<unsigned char> image(sectionsOffset + sizeof(sections));
  std::memcpy(image.data(), &header, sizeof(header));
  std::memcpy(image.data() + stringsOffset, strings.data(), strings.size());
  std::memcpy(image.data() + symbolsOffset, symbols, sizeof(symbols));
  std::memcpy(image.data() + sectionsOffset, sections, sizeof(sections));
  return image;
}

std::vector<std::string> split(const std::string &line) {
  std::vector<std::string> fields;
  for (size_t begin = 0, at = 0; at <= line.size(); ++at) {
    if (at == line.size() || line[at] == '\t') {
      fields.push_back(line.substr(begin, at - begin));
      begin = at + 1;
    }
  }
  return fields;
}

struct GoldenRow {
  std::string call;
  uint32_t phase;
  std::array<std::string, 13> words;
};

std::vector<GoldenRow> goldenRows() {
  std::ifstream input(gemstone_test::dataPath(DRIVER_API_GOLDEN));
  REQUIRE(input.good());
  std::vector<GoldenRow> rows;
  std::string line;
  while (std::getline(input, line)) {
    if (line.empty() || line[0] == '#') continue;
    const auto fields = split(line);
    if (fields.size() < 15 || fields[0] == "call") continue;
    REQUIRE((fields[1] == "enter" || fields[1] == "exit"));
    GoldenRow row{.call = fields[0], .phase = fields[1] == "exit" ? 1U : 0U, .words = {}};
    for (size_t index = 0; index < row.words.size(); ++index)
      row.words[index] = fields[index + 2];
    rows.push_back(row);
  }
  return rows;
}

void checkGolden(const Delivery &delivery, const GoldenRow &row, CUcontext context) {
  CAPTURE(row.call, row.phase);
  CHECK(delivery.name == row.call);
  CHECK(delivery.phase() == row.phase);
  for (size_t index = 0; index < row.words.size(); ++index) {
    const auto &expected = row.words[index];
    CAPTURE(index, expected);
    if (expected == "?") continue;
    if (expected == "<context>") {
      CHECK(delivery.word(index) == reinterpret_cast<uint64_t>(context));
      continue;
    }
    if (index == 6) {
      CHECK(delivery.name == expected);
      continue;
    }
    CHECK(delivery.word(index) == std::stoull(expected, nullptr, 16));
  }
}

} // namespace

TEST_CASE("CUDA driver tools subscriber reports the words the real driver recorded", "[cuda][tools-driver-api]") {
  const auto golden = goldenRows();
  auto *const first = createContext();
  auto *const second = createContext();
  REQUIRE(first != second);

  Subscriber subscriber;
  subscriber.enable(DriverApiDomain, CuCtxSynchronizeCallback);
  subscriber.enable(DriverApiDomain, CuLaunchKernelCallback);
  REQUIRE(cuCtxSetCurrent(first) == CUDA_SUCCESS);
  REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS);
  REQUIRE(cuCtxSetCurrent(second) == CUDA_SUCCESS);
  REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS);

  const auto cubin = cubinOf("kernel");
  CUmodule module = nullptr;
  REQUIRE(cuModuleLoadData(&module, cubin.data()) == CUDA_SUCCESS);
  CUfunction function = nullptr;
  REQUIRE(cuModuleGetFunction(&function, module, "kernel") == CUDA_SUCCESS);
  CUdeviceptr allocation = 0;
  REQUIRE(cuMemAlloc_v2(&allocation, 1024) == CUDA_SUCCESS);
  uint32_t seed = 0;
  void *arguments[]{&allocation, &seed};
  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0, .geometryOnly = true});
  REQUIRE(cuLaunchKernel(function, 1, 1, 1, 1, 1, 1, 0, nullptr, arguments, nullptr) == CUDA_SUCCESS);
  REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS);

  REQUIRE(subscriber.deliveries.size() == 8);
  CHECK(subscriber.deliveries[0].word(1) == 1);
  CHECK(subscriber.deliveries[2].word(1) == 2);
  REQUIRE(golden.size() == 4);
  for (size_t index = 0; index < golden.size(); ++index)
    checkGolden(subscriber.deliveries[index + 2], golden[index], second);

  CHECK(cuMemFree_v2(allocation) == CUDA_SUCCESS);
  CHECK(cuModuleUnload(module) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(first) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(second) == CUDA_SUCCESS);
}

TEST_CASE("CUDA driver tools subscriber hears both phases of a driver API call", "[cuda][tools-driver-api]") {
  auto *const context = createContext();
  Subscriber subscriber;
  subscriber.enable(DriverApiDomain, CuCtxSynchronizeCallback);

  REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS);
  REQUIRE(subscriber.deliveries.size() == 2);

  const auto enter = subscriber.deliveries[0].as<DriverApi>();
  CHECK(subscriber.deliveries[0].domain == DriverApiDomain);
  CHECK(subscriber.deliveries[0].callback == CuCtxSynchronizeCallback);
  CHECK(enter.size == 0x68);
  CHECK(enter.context == context);
  CHECK(std::string(enter.functionName) == "cuCtxSynchronize");
  CHECK(enter.functionParams == nullptr);
  CHECK(enter.phaseCallbackId == CuCtxSynchronizeCallback);
  CHECK(subscriber.deliveries[0].returnValue == CUDA_SUCCESS);

  const auto exit = subscriber.deliveries[1].as<DriverApi>();
  CHECK(subscriber.deliveries[1].callback == CuCtxSynchronizeCallback);
  CHECK(exit.phaseCallbackId == (uint64_t{1} << 32 | CuCtxSynchronizeCallback));
  CHECK(subscriber.deliveries[1].returnValue == CUDA_SUCCESS);

  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA driver tools subscriber reports the arguments of a kernel launch", "[cuda][tools-driver-api]") {
  auto *const context = createContext();
  const auto cubin = cubinOf("kernel");
  CUmodule module = nullptr;
  REQUIRE(cuModuleLoadData(&module, cubin.data()) == CUDA_SUCCESS);
  CUfunction function = nullptr;
  REQUIRE(cuModuleGetFunction(&function, module, "kernel") == CUDA_SUCCESS);
  CUdeviceptr allocation = 0;
  REQUIRE(cuMemAlloc_v2(&allocation, 1024) == CUDA_SUCCESS);

  Subscriber subscriber;
  subscriber.enable(DriverApiDomain, CuLaunchKernelCallback);
  uint32_t seed = 0;
  void *arguments[]{&allocation, &seed};
  CUstream stream = nullptr;
  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0, .geometryOnly = true});
  REQUIRE(cuLaunchKernel(function, 1, 1, 1, 1, 1, 1, 0, stream, arguments, nullptr) == CUDA_SUCCESS);
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);

  REQUIRE(subscriber.deliveries.size() == 2);
  const auto enter = subscriber.deliveries[0].as<DriverApi>();
  CHECK(enter.phaseCallbackId == CuLaunchKernelCallback);
  CHECK(std::string(enter.functionName) == "cuLaunchKernel");
  const auto launch = subscriber.deliveries[0].arguments<LaunchKernel>();
  CHECK(launch.function == function);
  CHECK(launch.gridX == 1);
  CHECK(launch.gridY == 1);
  CHECK(launch.gridZ == 1);
  CHECK(launch.blockX == 1);
  CHECK(launch.blockY == 1);
  CHECK(launch.blockZ == 1);
  CHECK(launch.sharedMemoryBytes == 0);
  CHECK(launch.stream == stream);
  CHECK(launch.kernelParams == arguments);
  CHECK(launch.extra == nullptr);
  const auto exit = subscriber.deliveries[1].as<DriverApi>();
  CHECK(exit.phaseCallbackId == (uint64_t{1} << 32 | CuLaunchKernelCallback));
  CHECK(subscriber.deliveries[1].returnValue == CUDA_SUCCESS);

  CHECK(cuMemFree_v2(allocation) == CUDA_SUCCESS);
  CHECK(cuModuleUnload(module) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA driver tools subscriber only hears the callbacks it enabled", "[cuda][tools-driver-api]") {
  auto *const context = createContext();
  const Subscriber subscriber;
  subscriber.enable(DriverApiDomain, CuLaunchKernelCallback);

  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
  CHECK(subscriber.deliveries.empty());

  subscriber.enable(DriverApiDomain, CuCtxSynchronizeCallback);
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
  CHECK(subscriber.deliveries.size() == 2);

  subscriber.enable(DriverApiDomain, CuCtxSynchronizeCallback, false);
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
  CHECK(subscriber.deliveries.size() == 2);

  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA driver tools subscriber hears aliased entry points under their own ids", "[cuda][tools-driver-api]") {
  auto *const context = createContext();
  Subscriber subscriber;
  subscriber.enable(DriverApiDomain, CuCtxSynchronizeV2Callback);

  REQUIRE(cuCtxSynchronize_v2(context) == CUDA_SUCCESS);
  REQUIRE(subscriber.deliveries.size() == 2);
  CHECK(subscriber.deliveries[0].callback == CuCtxSynchronizeV2Callback);
  CHECK(subscriber.deliveries[0].phase() == 0);
  CHECK(subscriber.deliveries[1].callback == CuCtxSynchronizeV2Callback);
  CHECK(subscriber.deliveries[1].phase() == 1);

  subscriber.enable(DriverApiDomain, CuCtxSynchronizeV2Callback, false);
  subscriber.enable(DriverApiDomain, CuCtxSynchronizeCallback);
  CHECK(cuCtxSynchronize_v2(context) == CUDA_SUCCESS);
  CHECK(subscriber.deliveries.size() == 2);
  subscriber.enable(DriverApiDomain, CuCtxSynchronizeCallback, false);

  const auto cubin = cubinOf("kernel");
  CUmodule module = nullptr;
  REQUIRE(cuModuleLoadData(&module, cubin.data()) == CUDA_SUCCESS);
  CUfunction function = nullptr;
  REQUIRE(cuModuleGetFunction(&function, module, "kernel") == CUDA_SUCCESS);
  CUdeviceptr allocation = 0;
  REQUIRE(cuMemAlloc_v2(&allocation, 1024) == CUDA_SUCCESS);
  uint32_t seed = 0;
  void *arguments[]{&allocation, &seed};
  subscriber.enable(DriverApiDomain, CuLaunchKernelPtszCallback);
  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0, .geometryOnly = true});
  REQUIRE(cuLaunchKernel_ptsz(function, 1, 1, 1, 1, 1, 1, 0, nullptr, arguments, nullptr) == CUDA_SUCCESS);
  REQUIRE(subscriber.deliveries.size() == 4);
  CHECK(subscriber.deliveries[2].callback == CuLaunchKernelPtszCallback);
  CHECK(subscriber.deliveries[2].phase() == 0);
  CHECK(subscriber.deliveries[3].callback == CuLaunchKernelPtszCallback);
  CHECK(subscriber.deliveries[3].phase() == 1);

  CHECK(cuMemFree_v2(allocation) == CUDA_SUCCESS);
  CHECK(cuModuleUnload(module) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA driver tools subscriber hears the generated wrappers of driver entry points", "[cuda][tools-driver-api]") {
  auto *const context = createContext();
  Subscriber subscriber;

  subscriber.enable(DriverApiDomain, CuCtxGetCurrentCallback);
  CUcontext current = nullptr;
  REQUIRE(cuCtxGetCurrent(&current) == CUDA_SUCCESS);
  REQUIRE(subscriber.deliveries.size() == 2);
  {
    const auto enter = subscriber.deliveries[0].as<DriverApi>();
    CHECK(enter.phaseCallbackId == CuCtxGetCurrentCallback);
    CHECK(std::string(enter.functionName) == "cuCtxGetCurrent");
    const auto arguments = subscriber.deliveries[0].arguments<gemstone::cuda::cupti::cuCtxGetCurrent_params>();
    CHECK(arguments.pctx == &current);
    const auto exit = subscriber.deliveries[1].as<DriverApi>();
    CHECK(exit.phaseCallbackId == (uint64_t{1} << 32 | CuCtxGetCurrentCallback));
    CHECK(subscriber.deliveries[1].returnValue == CUDA_SUCCESS);
  }

  subscriber.enable(DriverApiDomain, CuCtxGetCurrentCallback, false);
  CUdeviceptr allocation = 0;
  REQUIRE(cuMemAlloc_v2(&allocation, 1024) == CUDA_SUCCESS);
  CHECK(subscriber.deliveries.size() == 2);
  CHECK(cuMemFree_v2(allocation) == CUDA_SUCCESS);

  subscriber.enable(DriverApiDomain, CuTensorMapEncodeIm2colWideCallback);
  CUtensorMap map{};
  const cuuint64_t dimensions[1]{8};
  const cuuint64_t strides[1]{8};
  const cuuint32_t elementStrides[1]{1};
  const auto status =
      cuTensorMapEncodeIm2colWide(&map, CU_TENSOR_MAP_DATA_TYPE_UINT8, 1, &map, dimensions, strides, 0, 0, 1, 1, elementStrides,
                                  CU_TENSOR_MAP_INTERLEAVE_NONE, static_cast<CUtensorMapIm2ColWideMode>(99), CU_TENSOR_MAP_SWIZZLE_NONE,
                                  CU_TENSOR_MAP_L2_PROMOTION_NONE, CU_TENSOR_MAP_FLOAT_OOB_FILL_NONE);
  CHECK(status == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(subscriber.deliveries.size() == 4);
  {
    const auto arguments = subscriber.deliveries[2].arguments<gemstone::cuda::cupti::cuTensorMapEncodeIm2colWide_params>();
    CHECK(arguments.tensorMap == &map);
    CHECK(arguments.tensorDataType == CU_TENSOR_MAP_DATA_TYPE_UINT8);
    CHECK(arguments.tensorRank == 1);
    CHECK(arguments.globalAddress == &map);
    CHECK(arguments.globalDim == dimensions);
    CHECK(arguments.globalStrides == strides);
    CHECK(arguments.pixelBoxLowerCornerWidth == 0);
    CHECK(arguments.pixelBoxUpperCornerWidth == 0);
    CHECK(arguments.channelsPerPixel == 1);
    CHECK(arguments.pixelsPerColumn == 1);
    CHECK(arguments.elementStrides == elementStrides);
    CHECK(arguments.interleave == CU_TENSOR_MAP_INTERLEAVE_NONE);
    CHECK(arguments.mode == static_cast<CUtensorMapIm2ColWideMode>(99));
    CHECK(arguments.swizzle == CU_TENSOR_MAP_SWIZZLE_NONE);
    CHECK(arguments.l2Promotion == CU_TENSOR_MAP_L2_PROMOTION_NONE);
    CHECK(arguments.oobFill == CU_TENSOR_MAP_FLOAT_OOB_FILL_NONE);
    CHECK(subscriber.deliveries[3].returnValue == CUDA_ERROR_INVALID_VALUE);
  }
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA driver tools subscriber hears an aliased entry point under its own generated id", "[cuda][tools-driver-api]") {
  auto *const context = createContext();
  Subscriber subscriber;
  subscriber.enable(DriverApiDomain, CuMemcpyHtoDAsyncV2PtszCallback);

  CUdeviceptr allocation = 0;
  REQUIRE(cuMemAlloc_v2(&allocation, 64) == CUDA_SUCCESS);
  uint32_t value = 7;
  REQUIRE(cuMemcpyHtoDAsync_v2_ptsz(allocation, &value, sizeof(value), nullptr) == CUDA_SUCCESS);
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);

  REQUIRE(subscriber.deliveries.size() == 2);
  CHECK(subscriber.deliveries[0].callback == CuMemcpyHtoDAsyncV2PtszCallback);
  CHECK(subscriber.deliveries[0].phase() == 0);
  const auto arguments = subscriber.deliveries[0].arguments<gemstone::cuda::cupti::cuMemcpyHtoDAsync_v2_ptsz_params>();
  CHECK(arguments.dstDevice == allocation);
  CHECK(arguments.srcHost == &value);
  CHECK(arguments.ByteCount == sizeof(value));
  CHECK(arguments.hStream == nullptr);
  CHECK(subscriber.deliveries[1].callback == CuMemcpyHtoDAsyncV2PtszCallback);
  CHECK(subscriber.deliveries[1].phase() == 1);
  CHECK(subscriber.deliveries[1].returnValue == CUDA_SUCCESS);

  CHECK(cuMemFree_v2(allocation) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA driver tools subscriber names callbacks only within the header's range", "[cuda][tools-driver-api]") {
  using gemstone::cuda::cupti::DriverCallbackCount;
  using gemstone::cuda::cupti::driverCallbackName;
  CHECK(DriverCallbackCount <= 877);
  CHECK(std::string(driverCallbackName(17)) == "cuCtxSynchronize");
  CHECK(std::string(driverCallbackName(307)) == "cuLaunchKernel");
  CHECK(std::string(driverCallbackName(DriverCallbackCount)).empty());
  CHECK(std::string(driverCallbackName(876)).empty());

  auto *const context = createContext();
  const Subscriber subscriber;
  subscriber.enable(DriverApiDomain, 876);
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
  CHECK(subscriber.deliveries.empty());
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA tools profiling teardown slot accepts the real driver's call", "[cuda][tools-driver-api]") {
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  using Teardown = CUresult (*)(uint64_t, uint64_t, uint64_t, uint64_t, uint64_t, uint64_t);
  const auto teardown = slot<Teardown>(ProfilingId, ProfilingTeardownSlot);
  CHECK(teardown(0, 0, 0, 0, 0, 0) == CUDA_SUCCESS);
}
