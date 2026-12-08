#include <array>
#include <cstdint>
#include <cstring>
#include <string>
#include <utility>
#include <vector>

#include <elf.h>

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
const gemstone_test::Environment Target(gemstone::environment::TargetArch, "sm_89");

using ExportId = std::array<unsigned char, 16>;

constexpr ExportId SubscriberId{0x2c, 0x8e, 0x0a, 0xd8, 0x07, 0x10, 0xab, 0x4e, 0x90, 0xdd, 0x54, 0x71, 0x9f, 0xe5, 0xf7, 0x4b};

constexpr size_t SubscriberReleaseSlot = 4;
constexpr size_t SubscriberEnableSlot = 6;
constexpr size_t SubscriberRegisterSlot = 11;
constexpr uint32_t DriverApiDomain = 6;
constexpr uint32_t CuCtxSynchronizeCallback = 17;
constexpr uint32_t CuLaunchKernelCallback = 307;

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
};

void record(void *argument, uint32_t domain, uint32_t callback, const void *params) {
  uint32_t size = 0;
  std::memcpy(&size, params, sizeof(size));
  const auto *const bytes = static_cast<const unsigned char *>(params);
  Delivery delivery{.domain = domain, .callback = callback, .bytes = {bytes, bytes + size}, .returnValue = CUDA_SUCCESS, .params = {}};
  if (domain == DriverApiDomain) {
    const auto header = *static_cast<const DriverApi *>(params);
    if (header.functionReturnValue) delivery.returnValue = *static_cast<const CUresult *>(header.functionReturnValue);
    if (callback == CuLaunchKernelCallback && header.functionParams)
      delivery.params.assign(static_cast<const unsigned char *>(header.functionParams),
                             static_cast<const unsigned char *>(header.functionParams) + sizeof(LaunchKernel));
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

uint32_t contextUid(CUcontext context) { return static_cast<uint32_t>(reinterpret_cast<uintptr_t>(context)); }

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

} // namespace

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
  CHECK(enter.contextUid == contextUid(context));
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

TEST_CASE("CUDA driver tools subscriber reports the current context and its uid", "[cuda][tools-driver-api]") {
  auto *const first = createContext();
  Subscriber subscriber;
  subscriber.enable(DriverApiDomain, CuCtxSynchronizeCallback);

  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
  auto *const second = createContext();
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
  CHECK(cuCtxSetCurrent(first) == CUDA_SUCCESS);
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);

  REQUIRE(subscriber.deliveries.size() == 6);
  CHECK(subscriber.deliveries[0].as<DriverApi>().contextUid == contextUid(first));
  CHECK(subscriber.deliveries[0].as<DriverApi>().context == first);
  CHECK(subscriber.deliveries[2].as<DriverApi>().contextUid == contextUid(second));
  CHECK(subscriber.deliveries[2].as<DriverApi>().context == second);
  CHECK(subscriber.deliveries[4].as<DriverApi>().contextUid == contextUid(first));
  CHECK(subscriber.deliveries[4].as<DriverApi>().context == first);

  CHECK(cuCtxDestroy_v2(first) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(second) == CUDA_SUCCESS);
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
