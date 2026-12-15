#include <array>
#include <cstdint>
#include <cstdio>
#include <cstring>
#include <fstream>
#include <map>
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
constexpr uint32_t LaunchDomain = 3;
constexpr uint32_t LaunchBeginCallback = 1;
constexpr uint32_t LaunchEndCallback = 9;

struct Delivery {
  uint32_t domain;
  uint32_t callback;
  std::vector<unsigned char> bytes;
  std::vector<uint64_t> recordWords;

  [[nodiscard]] uint64_t word(size_t index) const {
    REQUIRE(bytes.size() >= (index + 1) * sizeof(uint64_t));
    uint64_t value = 0;
    std::memcpy(&value, bytes.data() + (index * sizeof(uint64_t)), sizeof(value));
    return value;
  }
};

void record(void *argument, uint32_t domain, uint32_t callback, const void *params) {
  uint32_t size = 0;
  std::memcpy(&size, params, sizeof(size));
  const size_t length = domain == LaunchDomain && callback == LaunchEndCallback ? 0x70 : size;
  const auto *const bytes = static_cast<const unsigned char *>(params);
  Delivery delivery{.domain = domain, .callback = callback, .bytes = {bytes, bytes + length}, .recordWords = {}};
  if (domain == LaunchDomain && callback == LaunchBeginCallback) {
    if (const auto *const record = reinterpret_cast<const uint64_t *>(reinterpret_cast<const uint64_t *>(params)[11]))
      delivery.recordWords.assign(record, record + 128);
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
  std::string launch;
  std::string callback;
  std::array<std::string, 32> words;
};

struct RecordRow {
  std::string launch;
  size_t index;
  std::string value;
};

struct Golden {
  std::vector<GoldenRow> deliveries;
  std::vector<RecordRow> records;
};

Golden goldenRows() {
  std::ifstream input(gemstone_test::dataPath(LAUNCH_DOMAIN_GOLDEN));
  REQUIRE(input.good());
  Golden golden;
  std::string line;
  while (std::getline(input, line)) {
    if (line.empty() || line[0] == '#') continue;
    const auto fields = split(line);
    if (fields.size() < 4 || fields[0] == "launch") continue;
    if (fields[1] == "begin" || fields[1] == "end") {
      REQUIRE(fields.size() <= 34);
      GoldenRow row{.launch = fields[0], .callback = fields[1], .words = {}};
      row.words.fill("?");
      for (size_t index = 0; index + 2 < fields.size(); ++index)
        row.words[index] = fields[index + 2];
      golden.deliveries.push_back(row);
    } else if (fields[1] == "B") {
      golden.records.push_back(RecordRow{.launch = fields[0], .index = std::stoull(fields[2]), .value = fields[3]});
    }
  }
  return golden;
}

struct DeliveryRef {
  const Delivery *delivery;
  uint64_t descriptorA;
  uint64_t descriptorB;
  uint64_t launch;
};

} // namespace

TEST_CASE("CUDA launch domain reports the words the real driver recorded", "[cuda][tools-launch-domain]") {
  const auto golden = goldenRows();
  auto *const context = createContext();
  const auto cubin = cubinOf("kernel");
  CUmodule module = nullptr;
  REQUIRE(cuModuleLoadData(&module, cubin.data()) == CUDA_SUCCESS);
  CUfunction function = nullptr;
  REQUIRE(cuModuleGetFunction(&function, module, "kernel") == CUDA_SUCCESS);
  Subscriber subscriber;
  subscriber.enable(LaunchDomain, LaunchBeginCallback);
  subscriber.enable(LaunchDomain, LaunchEndCallback);

  CUdeviceptr allocation = 0;
  REQUIRE(cuMemAlloc_v2(&allocation, 1024) == CUDA_SUCCESS);
  uint32_t seed = 0;
  void *arguments[]{&allocation, &seed};
  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0, .geometryOnly = true});
  REQUIRE(cuLaunchKernel(function, 1, 1, 1, 1, 1, 1, 0, nullptr, arguments, nullptr) == CUDA_SUCCESS);
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  fixture.expect({.local = 5,
                  .groups = 2,
                  .global = 10,
                  .offset = 0,
                  .seed = 0,
                  .localYz = {6, 7},
                  .groupsYz = {3, 4},
                  .globalYz = {18, 28},
                  .geometryOnly = true});
  REQUIRE(cuLaunchKernel(function, 2, 3, 4, 5, 6, 7, 128, stream, arguments, nullptr) == CUDA_SUCCESS);
  CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);

  REQUIRE(subscriber.deliveries.size() == golden.deliveries.size());
  std::map<std::string, DeliveryRef> byLaunch;
  for (size_t index = 0; index < golden.deliveries.size(); ++index) {
    const auto &row = golden.deliveries[index];
    const auto &delivery = subscriber.deliveries[index];
    CAPTURE(row.launch, row.callback);
    CHECK(delivery.domain == LaunchDomain);
    CHECK(delivery.callback == (row.callback == "begin" ? LaunchBeginCallback : LaunchEndCallback));
    for (size_t word = 0; word < row.words.size(); ++word) {
      const auto &expected = row.words[word];
      CAPTURE(word, expected);
      if (expected == "?") continue;
      if (expected == "<context>") {
        CHECK(delivery.word(word) == reinterpret_cast<uint64_t>(context));
      } else if (expected == "<stream>") {
        CHECK(delivery.word(word) == reinterpret_cast<uint64_t>(stream));
      } else if (expected == "<default-stream>") {
        CHECK(delivery.word(word) != 0);
      } else if (expected == "<module>") {
        CHECK(delivery.word(word) == reinterpret_cast<uint64_t>(module));
      } else if (expected == "<function>") {
        CHECK(delivery.word(word) == reinterpret_cast<uint64_t>(function));
      } else if (expected == "<launch>") {
        CHECK(delivery.word(word) != 0);
      } else if (expected == "<descriptorA>" || expected == "<descriptorB>") {
        CHECK(delivery.word(word) != 0);
      } else {
        CHECK(delivery.word(word) == std::stoull(expected, nullptr, 16));
      }
    }
    if (row.callback == "begin") {
      byLaunch[row.launch] =
          DeliveryRef{.delivery = &delivery, .descriptorA = delivery.word(9), .descriptorB = delivery.word(11), .launch = delivery.word(8)};
    } else {
      REQUIRE(byLaunch.contains(row.launch));
      const auto &begin = byLaunch[row.launch];
      CHECK(delivery.word(5) == begin.launch);
      CHECK(delivery.word(7) == begin.launch);
      CHECK(delivery.word(9) == begin.descriptorA);
      CHECK(delivery.word(6) == begin.descriptorB);
      CHECK(delivery.word(8) == begin.descriptorB);
      CHECK(delivery.word(11) == begin.descriptorB);
    }
  }

  for (const auto &row : golden.records) {
    CAPTURE(row.launch, row.index);
    const auto &begin = byLaunch.at(row.launch);
    REQUIRE(begin.delivery->recordWords.size() == 128);
    if (row.value == "<launch>") {
      CHECK(begin.delivery->recordWords[row.index] == begin.launch);
    } else {
      CHECK(begin.delivery->recordWords[row.index] == std::stoull(row.value, nullptr, 16));
    }
  }

  CHECK(cuStreamDestroy(stream) == CUDA_SUCCESS);
  CHECK(cuModuleUnload(module) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}
