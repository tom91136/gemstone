#include <array>
#include <chrono>
#include <cstdint>
#include <cstring>
#include <fstream>
#include <string>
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
constexpr ExportId LaunchDriverId{0x6e, 0x16, 0x3f, 0xbe, 0xb9, 0x58, 0x44, 0x4d, 0x83, 0x5c, 0xe1, 0x82, 0xaf, 0xf1, 0x99, 0x1e};
constexpr ExportId TimestampDriverId{0x35, 0x77, 0x0f, 0x1b, 0x09, 0x2e, 0x03, 0x48, 0xa4, 0x8e, 0x05, 0x6f, 0xc4, 0x23, 0x96, 0x8d};
constexpr ExportId DeviceDriverId{0x41, 0xae, 0x71, 0x7d, 0xa9, 0xeb, 0xa6, 0x4f, 0x99, 0x9b, 0xe3, 0xc2, 0x7f, 0x3c, 0x14, 0x0f};

constexpr size_t SubscriberRegisterSlot = 11;
constexpr size_t SubscriberReleaseSlot = 4;
constexpr size_t SubscriberEnableSlot = 6;
constexpr size_t LaunchRecordBeginSlot = 68;
constexpr uint32_t LaunchDomain = 3;
constexpr uint32_t LaunchBeginCallback = 1;
constexpr uint32_t LaunchEndCallback = 9;

using DriverCallback = void (*)(void *, uint32_t, uint32_t, const void *);
using SubscriberRegister = CUresult (*)(uint32_t *, DriverCallback, void *);
using SubscriberRelease = CUresult (*)(uint32_t);
using SubscriberEnable = CUresult (*)(int, uint32_t, uint32_t, uint32_t);
using DriverSlot = CUresult (*)(uint64_t, uint64_t, uint64_t, uint64_t, uint64_t, uint64_t);

const void *table(const ExportId &id) {
  const void *table = nullptr;
  REQUIRE(cuGetExportTable(&table, reinterpret_cast<const CUuuid *>(id.data())) == CUDA_SUCCESS);
  return table;
}

template <class Function> Function slot(const ExportId &id, size_t index) {
  return reinterpret_cast<Function>(reinterpret_cast<uintptr_t>(static_cast<const void *const *>(table(id))[index]));
}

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

ExportId exportId(const std::string &hex) {
  ExportId id{};
  for (size_t index = 0; index < id.size(); ++index)
    id[index] = static_cast<unsigned char>(std::stoul(hex.substr(2 * index, 2), nullptr, 16));
  return id;
}

struct Row {
  std::string phase;
  ExportId table;
  size_t slot;
  std::array<std::string, 6> arguments;
  CUresult result;
};

std::vector<Row> goldenRows() {
  std::ifstream input(gemstone_test::dataPath(LAUNCH_DRIVER_GOLDEN));
  REQUIRE(input.good());
  std::vector<Row> rows;
  std::string line;
  while (std::getline(input, line)) {
    if (line.empty() || line[0] == '#') continue;
    std::vector<std::string> fields;
    for (size_t begin = 0, at = 0; at <= line.size(); ++at) {
      if (at == line.size() || line[at] == '\t') {
        fields.push_back(line.substr(begin, at - begin));
        begin = at + 1;
      }
    }
    REQUIRE(fields.size() == 10);
    Row row{.phase = fields[0], .table = exportId(fields[1]), .slot = std::stoull(fields[2]), .arguments = {}, .result = {}};
    for (size_t index = 0; index < row.arguments.size(); ++index)
      row.arguments[index] = fields[3 + index];
    row.result = static_cast<CUresult>(std::stoul(fields[9]));
    rows.push_back(row);
  }
  return rows;
}

struct Launch {
  CUcontext context = nullptr;
  CUmodule module = nullptr;
  CUfunction function = nullptr;
  CUstream stream = nullptr;
  uint64_t record[128]{};
  uint64_t out54[4]{};
  uint64_t out85[4]{};
  uint64_t out20[4]{};
  uint64_t out8[8]{};
  uint64_t info[0xb8 / 8]{};
  uint32_t word = 0;
  std::vector<Row> rows;
  size_t next = 0;
  bool recordCaptured = false;

  uint64_t resolve(const std::string &token, const uint64_t *params) {
    if (token == "<context>") return reinterpret_cast<uint64_t>(context);
    if (token == "<module>") return reinterpret_cast<uint64_t>(module);
    if (token == "<function>") return reinterpret_cast<uint64_t>(function);
    if (token == "<stream>") return reinterpret_cast<uint64_t>(stream);
    if (token == "<record>") return params[11];
    if (token == "<out54>") return reinterpret_cast<uint64_t>(out54);
    if (token == "<out85>") return reinterpret_cast<uint64_t>(out85);
    if (token == "<out20>") return reinterpret_cast<uint64_t>(out20);
    if (token == "<info>") return reinterpret_cast<uint64_t>(info);
    if (token == "<word>") return reinterpret_cast<uint64_t>(&word);
    if (token == "<out8>") return reinterpret_cast<uint64_t>(out8);
    if (token == "?") return 0;
    return std::stoull(token, nullptr, 16);
  }

  void replay(bool begin, const uint64_t *params) {
    while (next < rows.size()) {
      const Row &row = rows[next];
      if (row.phase == "end-unserved") {
        ++next;
        continue;
      }
      if (row.phase == "after") break;
      if ((row.phase == "begin") != begin) break;
      CAPTURE(row.phase, row.slot);
      const DriverSlot entry = slot<DriverSlot>(row.table, row.slot);
      std::array<uint64_t, 6> arguments{};
      for (size_t index = 0; index < arguments.size(); ++index)
        arguments[index] = resolve(row.arguments[index], params);
      CHECK(entry(arguments[0], arguments[1], arguments[2], arguments[3], arguments[4], arguments[5]) == row.result);
      ++next;
    }
  }

  void replayAfter() {
    while (next < rows.size()) {
      const Row &row = rows[next];
      if (row.phase != "after") break;
      CAPTURE(row.phase, row.slot);
      const DriverSlot entry = slot<DriverSlot>(row.table, row.slot);
      std::array<uint64_t, 6> arguments{};
      for (size_t index = 0; index < arguments.size(); ++index)
        arguments[index] = resolve(row.arguments[index], nullptr);
      CHECK(entry(arguments[0], arguments[1], arguments[2], arguments[3], arguments[4], arguments[5]) == row.result);
      ++next;
    }
  }
};

Launch launch;

void observe(void *argument, uint32_t domain, uint32_t callback, const void *params) {
  if (domain != LaunchDomain || (callback != LaunchBeginCallback && callback != LaunchEndCallback)) return;
  const auto *const words = static_cast<const uint64_t *>(params);
  static_cast<Launch *>(argument)->replay(callback == LaunchBeginCallback, words);
  if (callback == LaunchBeginCallback && !launch.recordCaptured) {
    std::memcpy(launch.record, reinterpret_cast<const void *>(words[11]), sizeof launch.record);
    launch.recordCaptured = true;
  }
}

class Subscriber {
  uint32_t id = 0;

public:
  Subscriber() : Subscriber(observe, &launch) {}
  Subscriber(DriverCallback callback, void *argument) {
    REQUIRE(slot<SubscriberRegister>(SubscriberId, SubscriberRegisterSlot)(&id, callback, argument) == CUDA_SUCCESS);
  }
  Subscriber(const Subscriber &) = delete;
  Subscriber &operator=(const Subscriber &) = delete;
  ~Subscriber() {
    if (id != 0) CHECK(slot<SubscriberRelease>(SubscriberId, SubscriberReleaseSlot)(id) == CUDA_SUCCESS);
  }
  void enable(uint32_t domain, uint32_t callback) const {
    REQUIRE(slot<SubscriberEnable>(SubscriberId, SubscriberEnableSlot)(1, id, domain, callback) == CUDA_SUCCESS);
  }
};

struct BeginObserver {
  DriverSlot recordBegin = nullptr;
  bool active = true;
};

void observeBegin(void *argument, uint32_t domain, uint32_t callback, const void *params) {
  const auto *const state = static_cast<const BeginObserver *>(argument);
  if (!state->active || domain != LaunchDomain || callback != LaunchBeginCallback) return;
  const auto *const words = static_cast<const uint64_t *>(params);
  CHECK(state->recordBegin(words[11], words[4], words[2], 0, 8, 0) == CUDA_SUCCESS);
}

} // namespace

TEST_CASE("CUDA launch driver slots report the record the real driver recorded", "[cuda][tools-launch-driver]") {
  launch.rows = goldenRows();
  launch.context = createContext();
  const auto cubin = cubinOf("kernel");
  REQUIRE(cuModuleLoadData(&launch.module, cubin.data()) == CUDA_SUCCESS);
  REQUIRE(cuModuleGetFunction(&launch.function, launch.module, "kernel") == CUDA_SUCCESS);
  REQUIRE(cuStreamCreate(&launch.stream, 0) == CUDA_SUCCESS);

  CUdeviceptr allocation = 0;
  REQUIRE(cuMemAlloc_v2(&allocation, 1024) == CUDA_SUCCESS);
  uint32_t seed = 0;
  void *arguments[]{&allocation, &seed};
  const DriverSlot timestamps = slot<DriverSlot>(TimestampDriverId, 8);
  uint64_t unobserved[8]{};
  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0, .geometryOnly = true});
  REQUIRE(cuLaunchKernel(launch.function, 1, 1, 1, 1, 1, 1, 0, nullptr, arguments, nullptr) == CUDA_SUCCESS);
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
  CHECK(timestamps(0, 0, 0, 0, reinterpret_cast<uint64_t>(unobserved), 0x40) == CUDA_SUCCESS);
  for (const uint64_t word : unobserved)
    CHECK(word == 0);

  const Subscriber subscriber;
  subscriber.enable(LaunchDomain, LaunchBeginCallback);
  subscriber.enable(LaunchDomain, LaunchEndCallback);
  fixture.expect({.local = 5,
                  .groups = 2,
                  .global = 10,
                  .offset = 0,
                  .seed = 0,
                  .localYz = {6, 7},
                  .groupsYz = {3, 4},
                  .globalYz = {18, 28},
                  .geometryOnly = true});
  const auto wallNow = [] {
    return static_cast<uint64_t>(
        std::chrono::duration_cast<std::chrono::nanoseconds>(std::chrono::system_clock::now().time_since_epoch()).count());
  };
  const uint64_t apiStart = wallNow();
  REQUIRE(cuLaunchKernel(launch.function, 2, 3, 4, 5, 6, 7, 128, launch.stream, arguments, nullptr) == CUDA_SUCCESS);
  CHECK(cuStreamSynchronize(launch.stream) == CUDA_SUCCESS);
  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0, .geometryOnly = true});
  REQUIRE(cuLaunchKernel(launch.function, 1, 1, 1, 1, 1, 1, 0, nullptr, arguments, nullptr) == CUDA_SUCCESS);
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
  const uint64_t syncEnd = wallNow();
  launch.replayAfter();

  CHECK(launch.next == launch.rows.size());
  for (size_t pair = 0; pair < 2; ++pair) {
    CHECK(launch.out8[4 * pair] >= apiStart);
    CHECK(launch.out8[4 * pair] < launch.out8[(4 * pair) + 3]);
    CHECK(launch.out8[(4 * pair) + 3] <= syncEnd);
  }
  using KindLookup = const void *const *(*)(int);
  const auto kindLookup = slot<KindLookup>(DeviceDriverId, 1);
  const void *const *const deviceTable = kindLookup(4);
  REQUIRE(deviceTable != nullptr);
  using ClockSlot = CUresult (*)(uint64_t *, uint64_t, uint64_t, uint64_t);
  const auto clock = reinterpret_cast<ClockSlot>(reinterpret_cast<uintptr_t>(deviceTable[29]));
  uint64_t times[2]{};
  struct {
    uint32_t size;
    uint32_t kind;
    uint64_t *times;
    uint64_t count;
    uint64_t handle;
  } request{.size = sizeof request, .kind = 2, .times = times, .count = 1, .handle = 0x1234};
  const uint64_t gpuTimestamp = 0x1234;
  CHECK(clock(reinterpret_cast<uint64_t *>(&request), 1, 0x81, gpuTimestamp) == CUDA_SUCCESS);
  CHECK(times[0] == gpuTimestamp);
  CHECK(times[1] != 0);

  uint64_t recent[4]{};
  CHECK(timestamps(0, 0, 0, 0, reinterpret_cast<uint64_t>(recent), 0x20) == CUDA_SUCCESS);
  CHECK(recent[0] == launch.out8[4]);
  CHECK(recent[3] == launch.out8[7]);
  uint64_t repeated[8]{};
  CHECK(timestamps(0, 0, 0, 0, reinterpret_cast<uint64_t>(repeated), 0x40) == CUDA_SUCCESS);
  CHECK(std::memcmp(repeated, launch.out8, sizeof repeated) == 0);
  CHECK(launch.record[59] == 0x80000);
  CHECK(launch.record[60] != 0);
  CHECK(launch.out20[0] == reinterpret_cast<uint64_t>(launch.context));
  const uint64_t blockXY = uint64_t{5} | (uint64_t{6} << 32);
  const uint64_t blockZGridX = uint64_t{7} | (uint64_t{2} << 32);
  const uint64_t gridYZ = uint64_t{3} | (uint64_t{4} << 32);
  CHECK(launch.info[7] == blockXY);
  CHECK(launch.info[8] == blockZGridX);
  CHECK(launch.info[9] == gridYZ);
  CHECK(launch.info[20] == blockXY);
  CHECK(launch.info[21] == blockZGridX);
  CHECK(launch.info[22] == gridYZ);

  CHECK(cuStreamDestroy(launch.stream) == CUDA_SUCCESS);
  CHECK(cuModuleUnload(launch.module) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(launch.context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA launch timings keep positive durations when batch sizes grow across flushes", "[cuda][tools-launch-driver]") {
  auto *const context = createContext();
  const auto cubin = cubinOf("kernel");
  CUmodule module = nullptr;
  REQUIRE(cuModuleLoadData(&module, cubin.data()) == CUDA_SUCCESS);
  CUfunction function = nullptr;
  REQUIRE(cuModuleGetFunction(&function, module, "kernel") == CUDA_SUCCESS);
  CUdeviceptr allocation = 0;
  REQUIRE(cuMemAlloc_v2(&allocation, 1024) == CUDA_SUCCESS);
  uint32_t seed = 0;
  void *arguments[]{&allocation, &seed};

  const DriverSlot timestamps = slot<DriverSlot>(TimestampDriverId, 8);
  BeginObserver observer{.recordBegin = slot<DriverSlot>(LaunchDriverId, LaunchRecordBeginSlot), .active = true};
  const Subscriber subscriber(observeBegin, &observer);
  subscriber.enable(LaunchDomain, LaunchBeginCallback);
  subscriber.enable(LaunchDomain, LaunchEndCallback);

  const auto runLaunches = [&](size_t count) {
    for (size_t index = 0; index < count; ++index) {
      fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0, .geometryOnly = true});
      REQUIRE(cuLaunchKernel(function, 1, 1, 1, 1, 1, 1, 0, nullptr, arguments, nullptr) == CUDA_SUCCESS);
      REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS);
    }
  };

  const auto contextWord = reinterpret_cast<uint64_t>(context);
  for (const size_t batch : {size_t{1}, size_t{10}, size_t{32}, size_t{1}}) {
    runLaunches(batch);
    std::vector<uint64_t> out(4 * batch, 0);
    REQUIRE(timestamps(contextWord, 0, 0, 0, reinterpret_cast<uint64_t>(out.data()), out.size() * sizeof(uint64_t)) == CUDA_SUCCESS);
    for (size_t index = 0; index < batch; ++index) {
      CAPTURE(batch, index);
      CHECK(out[4 * index] > 0);
      CHECK(out[(4 * index) + 3] > out[4 * index]);
      if (index > 0) CHECK(out[4 * index] >= out[4 * (index - 1)]);
    }
  }

  observer.active = false;
  runLaunches(4);
  const auto wallNow = [] {
    return static_cast<uint64_t>(
        std::chrono::duration_cast<std::chrono::nanoseconds>(std::chrono::system_clock::now().time_since_epoch()).count());
  };
  const uint64_t beforeProfiled = wallNow();
  observer.active = true;
  runLaunches(1);
  const uint64_t afterProfiled = wallNow();
  uint64_t single[4]{};
  REQUIRE(timestamps(contextWord, 0, 0, 0, reinterpret_cast<uint64_t>(single), sizeof single) == CUDA_SUCCESS);
  CHECK(single[0] >= beforeProfiled);
  CHECK(single[3] > single[0]);
  CHECK(single[3] <= afterProfiled);

  runLaunches(6);
  uint64_t head[8]{};
  uint64_t tail[16]{};
  REQUIRE(timestamps(contextWord, 0, 0, 0x80, reinterpret_cast<uint64_t>(head), sizeof head) == CUDA_SUCCESS);
  REQUIRE(timestamps(contextWord, 0, 0, 0, reinterpret_cast<uint64_t>(tail), sizeof tail) == CUDA_SUCCESS);
  for (size_t index = 0; index < 2; ++index) {
    CHECK(head[4 * index] > 0);
    CHECK(head[(4 * index) + 3] > head[4 * index]);
  }
  for (size_t index = 0; index < 4; ++index) {
    CHECK(tail[4 * index] > 0);
    CHECK(tail[(4 * index) + 3] > tail[4 * index]);
  }
  CHECK(head[4] <= tail[0]);

  for (size_t round = 0; round < 50; ++round) {
    runLaunches(1);
    uint64_t one[4]{};
    REQUIRE(timestamps(contextWord, 0, 0, 0, reinterpret_cast<uint64_t>(one), sizeof one) == CUDA_SUCCESS);
    CAPTURE(round);
    CHECK(one[0] > 0);
    CHECK(one[3] > one[0]);
  }

  CHECK(cuMemFree_v2(allocation) == CUDA_SUCCESS);
  CHECK(cuModuleUnload(module) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}
