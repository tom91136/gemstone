#include <array>
#include <cstddef>
#include <fstream>
#include <functional>
#include <map>
#include <sstream>
#include <string>
#include <thread>
#include <utility>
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

CUcontext current() {
  CUcontext context = nullptr;
  REQUIRE(cuCtxGetCurrent(&context) == CUDA_SUCCESS);
  return context;
}

cudaError_t allocate() {
  void *pointer = nullptr;
  return cudaMalloc(&pointer, 64);
}

CUcontext retain() {
  CUcontext context = nullptr;
  REQUIRE(cuDevicePrimaryCtxRetain(&context, 0) == CUDA_SUCCESS);
  return context;
}

int releaseAll() {
  int references = 0;
  while (references < 16 && cuDevicePrimaryCtxRelease_v2(0) == CUDA_SUCCESS)
    ++references;
  return references;
}

std::pair<int, unsigned> primaryState() {
  unsigned flags = 0;
  int active = 0;
  REQUIRE(cuDevicePrimaryCtxGetState(0, &flags, &active) == CUDA_SUCCESS);
  return {active, flags};
}

std::string contextFlags() {
  unsigned flags = 0;
  const auto status = cuCtxGetFlags(&flags);
  return status == CUDA_SUCCESS ? std::to_string(flags) : "err" + std::to_string(status);
}

struct Session {
  std::map<CUcontext, std::string> names;
  std::vector<CUcontext> created;

  CUcontext primary() {
    auto *const context = retain();
    names[context] = "P";
    return context;
  }
  CUcontext create(const std::string &name, unsigned flags = 0) {
    CUcontext context = nullptr;
    REQUIRE(cuCtxCreate_v2(&context, flags, 0) == CUDA_SUCCESS);
    names[context] = name;
    created.push_back(context);
    return context;
  }
  static std::vector<CUcontext> stack() {
    std::vector<CUcontext> held;
    CUcontext context = nullptr;
    while (current() && cuCtxPopCurrent_v2(&context) == CUDA_SUCCESS)
      held.push_back(context);
    for (auto entry = held.rbegin(); entry != held.rend(); ++entry)
      REQUIRE(cuCtxPushCurrent_v2(*entry) == CUDA_SUCCESS);
    return held;
  }
  std::string name(CUcontext context) {
    const auto found = names.find(context);
    if (found != names.end()) return found->second;
    auto *const primary = retain();
    REQUIRE(cuDevicePrimaryCtxRelease_v2(0) == CUDA_SUCCESS);
    return context == primary ? "P" : "?";
  }
  std::vector<std::string> state() {
    const auto [active, flags] = primaryState();
    const auto own = contextFlags();
    std::string joined;
    for (auto *const context : stack())
      joined += (joined.empty() ? "" : ",") + name(context);
    return {joined.empty() ? "-" : joined, std::to_string(active), std::to_string(flags), own};
  }
  void finish() {
    CUcontext context = nullptr;
    while (current())
      REQUIRE(cuCtxPopCurrent_v2(&context) == CUDA_SUCCESS);
    for (auto *const entry : created)
      REQUIRE(cuCtxDestroy_v2(entry) == CUDA_SUCCESS);
    releaseAll();
    REQUIRE(cuDevicePrimaryCtxSetFlags_v2(0, 0) == CUDA_SUCCESS);
    static_cast<void>(cudaGetLastError());
  }
};

void start(Session &session, const std::string &state) {
  if (state == "active") {
    session.primary();
  } else if (state == "primary") {
    REQUIRE(cuCtxSetCurrent(session.primary()) == CUDA_SUCCESS);
  } else if (state == "runtime" || state == "thread") {
    REQUIRE(allocate() == cudaSuccess);
  } else if (state == "created" || state == "thread_created") {
    session.create("A");
  } else if (state == "created_active") {
    session.primary();
    session.create("A");
  } else if (state == "two") {
    session.create("A");
    session.create("B");
  } else if (state == "p_a") {
    REQUIRE(cuCtxSetCurrent(session.primary()) == CUDA_SUCCESS);
    session.create("A");
  } else if (state == "a_p") {
    auto *const primary = session.primary();
    session.create("A");
    REQUIRE(cuCtxPushCurrent_v2(primary) == CUDA_SUCCESS);
  } else if (state == "reset") {
    REQUIRE(cuCtxSetCurrent(session.primary()) == CUDA_SUCCESS);
    REQUIRE(cuDevicePrimaryCtxReset_v2(0) == CUDA_SUCCESS);
  } else if (state == "rtreset") {
    REQUIRE(allocate() == cudaSuccess);
    REQUIRE(cuDevicePrimaryCtxReset_v2(0) == CUDA_SUCCESS);
  } else if (state == "after_runtime") {
    REQUIRE(allocate() == cudaSuccess);
    session.create("A");
  } else {
    REQUIRE(state == "none");
  }
}

std::string call(const std::string &name) {
  const auto text = [](cudaError_t status) { return std::to_string(status); };
  if (name == "setdevice") return text(cudaSetDevice(0));
  if (name == "setdevice_bad") return text(cudaSetDevice(7));
  if (name == "initdevice") return text(cudaInitDevice(0, 0, 0));
  if (name == "initdevice_flags") return text(cudaInitDevice(0, cudaDeviceScheduleBlockingSync, cudaInitDeviceFlagsAreValid));
  if (name == "initdevice_bad") return text(cudaInitDevice(7, 0, 0));
  if (name == "setflags") return text(cudaSetDeviceFlags(cudaDeviceScheduleBlockingSync));
  if (name == "setflags_bad") return text(cudaSetDeviceFlags(0x1000));
  if (name == "setvalid") {
    int device = 0;
    return text(cudaSetValidDevices(&device, 1));
  }
  if (name == "setvalid_none") return text(cudaSetValidDevices(nullptr, 0));
  if (name == "getdevice") {
    int device = -7;
    const auto status = cudaGetDevice(&device);
    return text(status) + ":" + std::to_string(device);
  }
  if (name == "getflags") {
    unsigned flags = 99;
    const auto status = cudaGetDeviceFlags(&flags);
    return text(status) + ":" + std::to_string(flags);
  }
  if (name == "reset") return text(cudaDeviceReset());
  if (name == "sync") return text(cudaDeviceSynchronize());
  if (name == "malloc") return text(allocate());
  REQUIRE(name == "stream");
  cudaStream_t stream = nullptr;
  return text(cudaStreamCreate(&stream));
}

std::vector<std::string> replay(const std::string &begin, const std::string &operation) {
  std::vector<std::string> row{begin, operation};
  std::thread([&] {
    Session session;
    start(session, begin);
    const auto measure = [&] {
      row.push_back(call(operation));
      for (auto &field : session.state())
        row.push_back(std::move(field));
      row.push_back(std::to_string(allocate()));
      for (auto &field : session.state())
        row.push_back(std::move(field));
    };
    if (begin == "thread" || begin == "thread_created") std::thread(measure).join();
    else measure();
    CUcontext context = nullptr;
    while (current())
      REQUIRE(cuCtxPopCurrent_v2(&context) == CUDA_SUCCESS);
    row.push_back(std::to_string(releaseAll()));
    session.finish();
  }).join();
  return row;
}

std::string joined(const std::vector<std::string> &row) {
  std::string line;
  for (const auto &field : row)
    line += (line.empty() ? "" : " ") + field;
  return line;
}

struct Initialised {
  Initialised() { REQUIRE(cuInit(0) == CUDA_SUCCESS); }
};

} // namespace

TEST_CASE("CUDA runtime calls leave the current context as the card does", "[cuda][runtime-context]") {
  const Initialised initialised;
  std::ifstream input(gemstone_test::dataPath(RUNTIME_CONTEXT_GOLDEN));
  REQUIRE(input);
  std::string line;
  size_t rows = 0;
  while (std::getline(input, line)) {
    if (line.empty() || line[0] == '#') continue;
    std::istringstream fields(line);
    std::vector<std::string> expected;
    for (std::string field; fields >> field;)
      expected.push_back(field);
    REQUIRE(expected.size() == 13);
    CHECK(joined(replay(expected[0], expected[1])) == joined(expected));
    ++rows;
  }
  CHECK(rows == 210);
}

TEST_CASE("CUDA context and primary flags follow the card", "[cuda][runtime-context]") {
  const Initialised initialised;
  Session session;
  for (const unsigned flags : {0U, 1U, 2U, 4U, 8U, 0x10U, 0x20U, 0x40U, 0x80U, 0x84U}) {
    CAPTURE(flags);
    const auto kept = flags & ~unsigned{cudaDeviceMapHost};
    const auto reported = (flags & ~0x60U) | cudaDeviceMapHost;
    REQUIRE(cudaSetDeviceFlags(flags) == cudaSuccess);
    CHECK(primaryState() == std::pair{1, kept});
    CHECK(contextFlags() == std::to_string(reported));
    unsigned device = 99;
    CHECK(cudaGetDeviceFlags(&device) == cudaSuccess);
    CHECK(device == reported);
    session.finish();
  }
  for (const unsigned flags : {0U, 1U, 2U, 4U, 8U, 0x10U, 0x80U, 0x84U}) {
    CAPTURE(flags);
    session.create("A", flags);
    CHECK(contextFlags() == std::to_string(flags));
    unsigned device = 99;
    CHECK(cudaGetDeviceFlags(&device) == cudaSuccess);
    CHECK(device == flags);
    CHECK(primaryState() == std::pair{0, 0U});
    session.finish();
    session.created.clear();
  }
  for (const unsigned flags : {1U, 4U, 0x10U, 0x80U}) {
    CAPTURE(flags);
    REQUIRE(cuDevicePrimaryCtxSetFlags_v2(0, flags) == CUDA_SUCCESS);
    CHECK(primaryState() == std::pair{0, flags});
    CHECK(contextFlags() == "err201");
    unsigned device = 99;
    CHECK(cudaGetDeviceFlags(&device) == cudaSuccess);
    CHECK(device == (flags | cudaDeviceMapHost));
    session.finish();
  }
  CHECK(cuDevicePrimaryCtxSetFlags_v2(0, CU_CTX_MAP_HOST) == CUDA_ERROR_INVALID_VALUE);
  for (const unsigned flags : {3U, 5U, 6U, 7U, 0x1fU, 0x100U, 0x1000U}) {
    CAPTURE(flags);
    CHECK(cudaSetDeviceFlags(flags) == cudaErrorInvalidValue);
    CHECK(cuDevicePrimaryCtxSetFlags_v2(0, flags) == CUDA_ERROR_INVALID_VALUE);
    CUcontext context = nullptr;
    CHECK(cuCtxCreate_v2(&context, flags, 0) == CUDA_ERROR_INVALID_VALUE);
    CHECK(current() == nullptr);
    CHECK(primaryState() == std::pair{0, 0U});
  }
}

TEST_CASE("cudaInitDevice applies flags it is told are valid", "[cuda][runtime-context]") {
  const Initialised initialised;
  Session session;
  struct Row {
    unsigned deviceFlags, flags;
    cudaError_t status;
    unsigned primary;
    bool left;
  };
  for (const auto &row :
       std::array<Row, 10>{{{.deviceFlags = 0, .flags = 0, .status = cudaSuccess, .primary = 0, .left = false},
                            {.deviceFlags = 4, .flags = 0, .status = cudaSuccess, .primary = 0, .left = false},
                            {.deviceFlags = 4, .flags = 1, .status = cudaSuccess, .primary = 4, .left = false},
                            {.deviceFlags = 0, .flags = 1, .status = cudaSuccess, .primary = 0, .left = false},
                            {.deviceFlags = 3, .flags = 1, .status = cudaErrorInvalidValue, .primary = 0, .left = true},
                            {.deviceFlags = 0x20, .flags = 1, .status = cudaSuccess, .primary = 0x20, .left = false},
                            {.deviceFlags = 0x1000, .flags = 1, .status = cudaErrorInvalidValue, .primary = 0, .left = true},
                            {.deviceFlags = 4, .flags = 2, .status = cudaSuccess, .primary = 0, .left = false},
                            {.deviceFlags = 4, .flags = 3, .status = cudaSuccess, .primary = 4, .left = false},
                            {.deviceFlags = 0x1000, .flags = 0, .status = cudaSuccess, .primary = 0, .left = false}}}) {
    CAPTURE(row.deviceFlags, row.flags);
    CHECK(cudaInitDevice(0, row.deviceFlags, row.flags) == row.status);
    CHECK(primaryState() == std::pair{1, row.primary});
    CHECK((current() != nullptr) == row.left);
    CHECK(cudaGetLastError() == row.status);
    session.finish();
  }
  for (const auto &[deviceFlags, valid, kept] : {std::array{0U, 0U, 4U}, std::array{0U, 1U, 0U}, std::array{1U, 0U, 4U}}) {
    REQUIRE(cudaSetDeviceFlags(4) == cudaSuccess);
    CHECK(cudaInitDevice(0, deviceFlags, valid) == cudaSuccess);
    CHECK(primaryState() == std::pair{1, kept});
    session.finish();
  }
  auto *const lower = session.create("A");
  CHECK(cudaInitDevice(0, 3, 1) == cudaErrorInvalidValue);
  CHECK(current() != lower);
  CUcontext top = nullptr;
  REQUIRE(cuCtxPopCurrent_v2(&top) == CUDA_SUCCESS);
  CHECK(current() == lower);
}

TEST_CASE("cudaSetValidDevices checks its list before it clears the current context", "[cuda][runtime-context]") {
  const Initialised initialised;
  Session session;
  int first = 0;
  int outside = 7;
  int negative = -1;
  std::array<int, 5> many{};
  struct Row {
    int *devices;
    int length;
    cudaError_t status;
  };
  for (const auto &row : std::array<Row, 11>{{{.devices = &first, .length = 0, .status = cudaSuccess},
                                              {.devices = &first, .length = 1, .status = cudaSuccess},
                                              {.devices = &outside, .length = 1, .status = cudaErrorInvalidDevice},
                                              {.devices = nullptr, .length = 1, .status = cudaErrorInvalidValue},
                                              {.devices = &negative, .length = 1, .status = cudaErrorInvalidDevice},
                                              {.devices = many.data(), .length = 2, .status = cudaErrorInvalidValue},
                                              {.devices = nullptr, .length = 0, .status = cudaSuccess},
                                              {.devices = &outside, .length = 0, .status = cudaSuccess},
                                              {.devices = &first, .length = -1, .status = cudaErrorInvalidValue},
                                              {.devices = nullptr, .length = -1, .status = cudaErrorInvalidValue},
                                              {.devices = many.data(), .length = 5, .status = cudaErrorInvalidValue}}}) {
    CAPTURE(row.length, row.status);
    auto *const primary = session.primary();
    REQUIRE(cuCtxSetCurrent(primary) == CUDA_SUCCESS);
    CHECK(cudaSetValidDevices(row.devices, row.length) == row.status);
    CHECK(current() == (row.status == cudaSuccess ? nullptr : primary));
    CHECK(cudaGetLastError() == row.status);
    session.finish();
  }
  auto *const lower = session.create("A");
  session.create("B");
  CHECK(cudaSetValidDevices(&first, 1) == cudaSuccess);
  CHECK(current() == lower);
  CHECK(cudaSetValidDevices(&first, 1) == cudaSuccess);
  CHECK(current() == nullptr);
  CHECK(cudaSetValidDevices(&first, 1) == cudaSuccess);
  CHECK(current() == nullptr);
}

TEST_CASE("a failing runtime device call is the last error", "[cuda][runtime-context]") {
  const Initialised initialised;
  Session session;
  const std::array<std::pair<std::function<cudaError_t()>, cudaError_t>, 5> calls{
      {{[] { return cudaSetDevice(7); }, cudaErrorInvalidDevice},
       {[] { return cudaSetDeviceFlags(3); }, cudaErrorInvalidValue},
       {[] { return cudaInitDevice(7, 0, 0); }, cudaErrorInvalidDevice},
       {[] { return cudaGetDeviceFlags(nullptr); }, cudaErrorInvalidValue},
       {[] { return cudaGetDevice(nullptr); }, cudaErrorInvalidValue}}};
  for (const auto &[operation, status] : calls) {
    CHECK(operation() == status);
    CHECK(cudaPeekAtLastError() == status);
    CHECK(cudaGetLastError() == status);
  }
  session.create("A");
  CHECK(cudaSetDeviceFlags(4) == cudaErrorIncompatibleDriverContext);
  CHECK(cudaGetLastError() == cudaErrorIncompatibleDriverContext);
}

TEST_CASE("cudaDeviceReset drops the reference of the runtime alone", "[cuda][runtime-context]") {
  const Initialised initialised;
  Session session;
  REQUIRE(allocate() == cudaSuccess);
  CHECK(cudaDeviceReset() == cudaSuccess);
  CHECK(releaseAll() == 0);
  session.finish();
  REQUIRE(cuCtxSetCurrent(session.primary()) == CUDA_SUCCESS);
  CHECK(cudaDeviceReset() == cudaSuccess);
  CHECK(releaseAll() == 1);
  session.finish();
  REQUIRE(allocate() == cudaSuccess);
  CHECK(releaseAll() == 1);
  CHECK(primaryState() == std::pair{0, 0U});
  CHECK(contextFlags() == "0");
  REQUIRE(allocate() == cudaSuccess);
  CHECK(releaseAll() == 1);
}
