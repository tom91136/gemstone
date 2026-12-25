#include <algorithm>
#include <csignal>
#include <cstddef>
#include <cstdint>
#include <cstdio>
#include <cstring>
#include <filesystem>
#include <fstream>
#include <functional>
#include <ios>
#include <iterator>
#include <string>
#include <system_error>
#include <utility>
#include <vector>

#include <fcntl.h>
#include <nvml.h>
#include <unistd.h>

#include <CL/cl.h>
#include <CL/cl_ext.h>
#include <catch2/catch_test_macros.hpp>
#include <catch2/matchers/catch_matchers_string.hpp>
#include <cuda.h>
#include <hip/hip_runtime_api.h>
#include <ze_api.h>
#include <zes_api.h>

#include "gemstone/session_holder.hpp"
#include <gemstone/platform.hpp>
#include <gemstone/process.hpp>
#include <gemstone/session_memory.hpp>
#include <gemstone/test_support.hpp>

#include "../rpc/test/rpc_fixture.hpp"
#include <amd_smi/amdsmi.h>
#include <environment_keys.hpp>
#include <rocm_smi/rocm_smi.h>
#include <sys/file.h>
#include <sys/stat.h>
#include <sys/wait.h>
#include <vulkan/vulkan.h>

extern "C" CUresult cuCtxCreate_v2(CUcontext *context, unsigned flags, CUdevice device);

namespace {

using Catch::Matchers::ContainsSubstring;
namespace session_memory = gemstone::session_memory;
using session_memory::Record;
using session_memory::Usage;

constexpr uint64_t Held = uint64_t{64} << 20;
constexpr uint64_t contextCharge(uint64_t total) { return std::min<uint64_t>(uint64_t{120} << 20, total / 8); }
constexpr const char *RuntimeDirectory = "XDG_RUNTIME_DIR";

gemstone_test::RpcFixture fixture;
gemstone_test::RpcEnvironment rpc(fixture);

class PrivateRuntimeDirectory {
  gemstone::TemporaryDirectory directory{"gemstone-runtime-XXXXXX"};
  std::string path = directory.file("");
  gemstone_test::Environment environment{RuntimeDirectory, path.c_str()};

public:
  [[nodiscard]] std::string folder() const { return directory.file(std::string(session_memory::FolderName)); }
};

std::vector<std::string> filesIn(const std::string &folder) {
  std::vector<std::string> names;
  std::error_code error;
  for (const auto &entry : std::filesystem::directory_iterator(folder, error))
    names.push_back(entry.path().string());
  return names;
}

Usage usage(uint64_t first, uint64_t second = 0) {
  Usage used{};
  used[0] = first;
  used[1] = second;
  return used;
}

void awaitEnd(int descriptor) {
  char byte = 0;
  while (read(descriptor, &byte, 1) > 0) {
  }
}

void signalReady(int descriptor) {
  const char byte = 'r';
  if (write(descriptor, &byte, 1) != 1) _exit(1);
}

class Session {
  pid_t child = -1;
  int hold = -1;

public:
  explicit Session(const std::function<void(int ready, int hold)> &body) {
    int holding[2];
    int ready[2];
    REQUIRE(pipe(holding) == 0);
    REQUIRE(pipe(ready) == 0);
    child = fork();
    REQUIRE(child >= 0);
    if (child == 0) {
      close(holding[1]);
      close(ready[0]);
      body(ready[1], holding[0]);
      _exit(0);
    }
    close(holding[0]);
    close(ready[1]);
    hold = holding[1];
    char byte = 0;
    const auto count = read(ready[0], &byte, 1);
    close(ready[0]);
    REQUIRE(count == 1);
  }

  Session(const Session &) = delete;
  Session &operator=(const Session &) = delete;
  ~Session() {
    end();
    reap();
  }

  [[nodiscard]] uint32_t pid() const { return static_cast<uint32_t>(child); }

  void end() {
    if (hold >= 0) close(hold);
    hold = -1;
  }

  void reap() {
    if (child > 0) (void)waitpid(child, nullptr, 0);
    child = -1;
  }
};

std::function<void(int, int)> publishing(std::vector<Usage> ledgers) {
  return [ledgers = std::move(ledgers)](int ready, int hold) {
    std::vector<session_memory::Publication> publications(ledgers.size());
    for (size_t index = 0; index < ledgers.size(); ++index)
      publications[index].publish(ledgers[index]);
    signalReady(ready);
    awaitEnd(hold);
    _exit(0);
  };
}

std::vector<std::pair<uint32_t, uint64_t>> listed(uint32_t device) {
  std::vector<std::pair<uint32_t, uint64_t>> result;
  for (const auto &process : session_memory::deviceProcesses(device))
    result.emplace_back(process.pid, process.bytes);
  return result;
}

using Listing = std::vector<std::pair<uint32_t, uint64_t>>;

std::vector<char> contents(const std::string &path) {
  std::ifstream file(path, std::ios::binary);
  return {std::istreambuf_iterator<char>(file), std::istreambuf_iterator<char>()};
}

class LockedFile {
  int descriptor = -1;

public:
  LockedFile(const std::string &path, const std::vector<char> &bytes) : descriptor(open(path.c_str(), O_CREAT | O_RDWR | O_CLOEXEC, 0600)) {
    REQUIRE(descriptor >= 0);
    REQUIRE(static_cast<size_t>(write(descriptor, bytes.data(), bytes.size())) == bytes.size());
    REQUIRE(flock(descriptor, LOCK_EX | LOCK_NB) == 0);
  }
  LockedFile(const LockedFile &) = delete;
  LockedFile &operator=(const LockedFile &) = delete;
  ~LockedFile() { close(descriptor); }
};

template <class Field> std::vector<char> altered(std::vector<char> bytes, size_t offset, Field value) {
  std::memcpy(bytes.data() + offset, &value, sizeof(value));
  return bytes;
}

std::string executable() { return gemstone::platform::executablePath(); }

uint64_t cudaUsed() {
  size_t free = 0;
  size_t total = 0;
  REQUIRE(cuMemGetInfo_v2(&free, &total) == CUDA_SUCCESS);
  return total - free;
}

uint64_t hipUsed() {
  size_t free = 0;
  size_t total = 0;
  REQUIRE(hipMemGetInfo(&free, &total) == hipSuccess);
  return total - free;
}

nvmlDevice_t nvmlDevice(uint32_t index) {
  nvmlDevice_t device = nullptr;
  REQUIRE(nvmlDeviceGetHandleByIndex_v2(index, &device) == NVML_SUCCESS);
  return device;
}

uint64_t nvmlUsed(uint32_t index) {
  nvmlMemory_t memory{};
  REQUIRE(nvmlDeviceGetMemoryInfo(nvmlDevice(index), &memory) == NVML_SUCCESS);
  REQUIRE(memory.used + memory.free == memory.total);
  nvmlMemory_v2_t second{};
  second.version = nvmlMemory_v2;
  REQUIRE(nvmlDeviceGetMemoryInfo_v2(nvmlDevice(index), &second) == NVML_SUCCESS);
  REQUIRE(second.used == memory.used);
  REQUIRE(second.free == memory.free);
  return memory.used;
}

Listing nvmlProcesses(uint32_t index) {
  unsigned int count = 0;
  const auto sized = nvmlDeviceGetComputeRunningProcesses_v3(nvmlDevice(index), &count, nullptr);
  if (sized == NVML_SUCCESS) {
    REQUIRE(count == 0);
    return {};
  }
  REQUIRE(sized == NVML_ERROR_INSUFFICIENT_SIZE);
  std::vector<nvmlProcessInfo_t> processes(count);
  REQUIRE(nvmlDeviceGetComputeRunningProcesses_v3(nvmlDevice(index), &count, processes.data()) == NVML_SUCCESS);
  Listing result;
  for (unsigned int entry = 0; entry < count; ++entry)
    result.emplace_back(processes[entry].pid, processes[entry].usedGpuMemory);
  return result;
}

zes_device_handle_t sysmanDevice(uint32_t index) {
  REQUIRE(zesInit(0) == ZE_RESULT_SUCCESS);
  uint32_t drivers = 1;
  zes_driver_handle_t driver = nullptr;
  REQUIRE(zesDriverGet(&drivers, &driver) == ZE_RESULT_SUCCESS);
  uint32_t count = 0;
  REQUIRE(zesDeviceGet(driver, &count, nullptr) == ZE_RESULT_SUCCESS);
  REQUIRE(index < count);
  std::vector<zes_device_handle_t> devices(count);
  REQUIRE(zesDeviceGet(driver, &count, devices.data()) == ZE_RESULT_SUCCESS);
  return devices[index];
}

uint64_t sysmanUsed(uint32_t index) {
  uint32_t count = 1;
  zes_mem_handle_t module = nullptr;
  REQUIRE(zesDeviceEnumMemoryModules(sysmanDevice(index), &count, &module) == ZE_RESULT_SUCCESS);
  zes_mem_state_t state{};
  state.stype = ZES_STRUCTURE_TYPE_MEM_STATE;
  REQUIRE(zesMemoryGetState(module, &state) == ZE_RESULT_SUCCESS);
  return state.size - state.free;
}

Listing sysmanProcesses(uint32_t index) {
  uint32_t count = 0;
  REQUIRE(zesDeviceProcessesGetState(sysmanDevice(index), &count, nullptr) == ZE_RESULT_SUCCESS);
  std::vector<zes_process_state_t> processes(count);
  for (auto &process : processes)
    process.stype = ZES_STRUCTURE_TYPE_PROCESS_STATE;
  if (count != 0) REQUIRE(zesDeviceProcessesGetState(sysmanDevice(index), &count, processes.data()) == ZE_RESULT_SUCCESS);
  Listing result;
  for (const auto &process : processes)
    result.emplace_back(process.processId, process.memSize);
  return result;
}

void holdCuda(int ordinal) {
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  CUdevice device = 0;
  REQUIRE(cuDeviceGet(&device, ordinal) == CUDA_SUCCESS);
  CUcontext context = nullptr;
  REQUIRE(cuDevicePrimaryCtxRetain(&context, device) == CUDA_SUCCESS);
  REQUIRE(cuCtxSetCurrent(context) == CUDA_SUCCESS);
  CUdeviceptr memory = 0;
  REQUIRE(cuMemAlloc_v2(&memory, Held) == CUDA_SUCCESS);
  gemstone_test::holdUntilReleased(cudaUsed());
}

} // namespace

TEST_CASE("hold a CUDA context", "[.hold-cuda-context]") {
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  CUcontext context = nullptr;
  REQUIRE(cuCtxCreate_v2(&context, 0, 0) == CUDA_SUCCESS);
  gemstone_test::holdUntilReleased(cudaUsed());
}

TEST_CASE("hold a CUDA primary context", "[.hold-cuda-context]") {
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  CUcontext context = nullptr;
  REQUIRE(cuDevicePrimaryCtxRetain(&context, 0) == CUDA_SUCCESS);
  gemstone_test::holdUntilReleased(cudaUsed());
}

TEST_CASE("hold ended CUDA contexts", "[.hold-cuda-context]") {
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  CUcontext context = nullptr;
  REQUIRE(cuCtxCreate_v2(&context, 0, 0) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
  REQUIRE(cuDevicePrimaryCtxRetain(&context, 0) == CUDA_SUCCESS);
  REQUIRE(cuDevicePrimaryCtxRelease_v2(0) == CUDA_SUCCESS);
  REQUIRE(cuDevicePrimaryCtxRetain(&context, 0) == CUDA_SUCCESS);
  REQUIRE(cuDevicePrimaryCtxReset_v2(0) == CUDA_SUCCESS);
  gemstone_test::holdUntilReleased(0);
}

TEST_CASE("NVML lists a process that has a CUDA context and no allocation", "[session-memory][nvml]") {
  const PrivateRuntimeDirectory runtime;
  const gemstone_test::Environment preset(gemstone::environment::Device, "GeForce GTX 1080");
  const gemstone_test::Environment devices(gemstone::environment::DeviceCount, "2");
  REQUIRE(nvmlInit_v2() == NVML_SUCCESS);
  nvmlMemory_t memory{};
  REQUIRE(nvmlDeviceGetMemoryInfo(nvmlDevice(0), &memory) == NVML_SUCCESS);
  const auto charge = contextCharge(memory.total);
  for (const char *test : {"hold a CUDA context", "hold a CUDA primary context"}) {
    INFO(test);
    const auto before = nvmlUsed(0);
    gemstone_test::Holder holder(executable(), test);
    REQUIRE(holder.held() == charge);
    CHECK(nvmlProcesses(0) == Listing{{holder.pid(), charge}});
    CHECK(nvmlProcesses(1).empty());
    CHECK(nvmlUsed(0) == before + charge);
    CHECK(holder.release() == 0);
    CHECK(nvmlProcesses(0).empty());
  }
  gemstone_test::Holder ended(executable(), "hold ended CUDA contexts");
  CHECK(nvmlProcesses(0).empty());
  CHECK(ended.release() == 0);
  REQUIRE(nvmlShutdown() == NVML_SUCCESS);
}

TEST_CASE("hold CUDA memory", "[.hold-cuda]") { holdCuda(0); }
TEST_CASE("hold CUDA memory on the second device", "[.hold-cuda]") { holdCuda(1); }

TEST_CASE("hold HIP memory", "[.hold-hip]") {
  REQUIRE(hipSetDevice(0) == hipSuccess);
  void *memory = nullptr;
  REQUIRE(hipMalloc(&memory, Held) == hipSuccess);
  gemstone_test::holdUntilReleased(hipUsed());
}

TEST_CASE("hold Level Zero memory", "[.hold-level-zero]") {
  REQUIRE(zeInit(ZE_INIT_FLAG_GPU_ONLY) == ZE_RESULT_SUCCESS);
  uint32_t count = 1;
  ze_driver_handle_t driver = nullptr;
  REQUIRE(zeDriverGet(&count, &driver) == ZE_RESULT_SUCCESS);
  ze_device_handle_t device = nullptr;
  REQUIRE(zeDeviceGet(driver, &count, &device) == ZE_RESULT_SUCCESS);
  ze_context_desc_t contextDesc{};
  contextDesc.stype = ZE_STRUCTURE_TYPE_CONTEXT_DESC;
  ze_context_handle_t context = nullptr;
  REQUIRE(zeContextCreate(driver, &contextDesc, &context) == ZE_RESULT_SUCCESS);
  ze_device_mem_alloc_desc_t allocationDesc{};
  allocationDesc.stype = ZE_STRUCTURE_TYPE_DEVICE_MEM_ALLOC_DESC;
  void *memory = nullptr;
  REQUIRE(zeMemAllocDevice(context, &allocationDesc, Held, 64, device, &memory) == ZE_RESULT_SUCCESS);
  gemstone_test::holdUntilReleased(sysmanUsed(0));
}

TEST_CASE("hold OpenCL memory", "[.hold-opencl]") {
  cl_platform_id platform = nullptr;
  REQUIRE((clGetPlatformIDs(1, &platform, nullptr) == CL_SUCCESS));
  cl_device_id device = nullptr;
  REQUIRE((clGetDeviceIDs(platform, CL_DEVICE_TYPE_GPU, 1, &device, nullptr) == CL_SUCCESS));
  cl_int error = CL_SUCCESS;
  auto *const context = clCreateContext(nullptr, 1, &device, nullptr, nullptr, &error);
  REQUIRE((context && error == CL_SUCCESS));
  auto *const buffer = clCreateBuffer(context, CL_MEM_READ_WRITE, Held, nullptr, &error);
  REQUIRE((buffer && error == CL_SUCCESS));
  gemstone_test::holdUntilReleased(Held);
}

TEST_CASE("hold OpenCL memory past the device", "[.hold-opencl-past]") {
  const gemstone_test::Environment local(gemstone::environment::RpcEndpoint, nullptr);
  cl_platform_id platform = nullptr;
  REQUIRE((clGetPlatformIDs(1, &platform, nullptr) == CL_SUCCESS));
  cl_device_id device = nullptr;
  REQUIRE((clGetDeviceIDs(platform, CL_DEVICE_TYPE_GPU, 1, &device, nullptr) == CL_SUCCESS));
  cl_ulong total = 0;
  cl_ulong largest = 0;
  REQUIRE((clGetDeviceInfo(device, CL_DEVICE_GLOBAL_MEM_SIZE, sizeof(total), &total, nullptr) == CL_SUCCESS));
  REQUIRE((clGetDeviceInfo(device, CL_DEVICE_MAX_MEM_ALLOC_SIZE, sizeof(largest), &largest, nullptr) == CL_SUCCESS));
  cl_int error = CL_SUCCESS;
  auto *const context = clCreateContext(nullptr, 1, &device, nullptr, nullptr, &error);
  REQUIRE((context && error == CL_SUCCESS));
  uint64_t held = 0;
  for (; held <= total; held += largest)
    REQUIRE(clSVMAlloc(context, CL_MEM_READ_WRITE, largest, 0) != nullptr);
  gemstone_test::holdUntilReleased(held);
}

TEST_CASE("hold Vulkan memory", "[.hold-vulkan]") {
  VkInstanceCreateInfo instanceInfo{};
  instanceInfo.sType = VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO;
  VkInstance instance = VK_NULL_HANDLE;
  REQUIRE(vkCreateInstance(&instanceInfo, nullptr, &instance) == VK_SUCCESS);
  uint32_t count = 1;
  VkPhysicalDevice physical = VK_NULL_HANDLE;
  REQUIRE(vkEnumeratePhysicalDevices(instance, &count, &physical) >= VK_SUCCESS);
  const float priority = 1.0F;
  VkDeviceQueueCreateInfo queue{};
  queue.sType = VK_STRUCTURE_TYPE_DEVICE_QUEUE_CREATE_INFO;
  queue.queueCount = 1;
  queue.pQueuePriorities = &priority;
  VkDeviceCreateInfo deviceInfo{};
  deviceInfo.sType = VK_STRUCTURE_TYPE_DEVICE_CREATE_INFO;
  deviceInfo.queueCreateInfoCount = 1;
  deviceInfo.pQueueCreateInfos = &queue;
  VkDevice device = VK_NULL_HANDLE;
  REQUIRE(vkCreateDevice(physical, &deviceInfo, nullptr, &device) == VK_SUCCESS);
  VkMemoryAllocateInfo allocation{};
  allocation.sType = VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO;
  allocation.allocationSize = Held;
  VkDeviceMemory memory = VK_NULL_HANDLE;
  REQUIRE(vkAllocateMemory(device, &allocation, nullptr, &memory) == VK_SUCCESS);
  VkPhysicalDeviceMemoryBudgetPropertiesEXT budget{};
  budget.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_MEMORY_BUDGET_PROPERTIES_EXT;
  VkPhysicalDeviceMemoryProperties2 properties{};
  properties.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_MEMORY_PROPERTIES_2;
  properties.pNext = &budget;
  vkGetPhysicalDeviceMemoryProperties2(physical, &properties);
  gemstone_test::holdUntilReleased(budget.heapUsage[0]);
}

TEST_CASE("sessions are summed for each device and listed once each", "[session-memory]") {
  const PrivateRuntimeDirectory runtime;
  const Session first(publishing({usage(40, 1), usage(24)}));
  const Session second(publishing({usage(16)}));
  Listing expected{{first.pid(), 64}, {second.pid(), 16}};
  if (second.pid() < first.pid()) std::swap(expected[0], expected[1]);
  CHECK(listed(0) == expected);
  CHECK(listed(1) == Listing{{first.pid(), 1}});
  CHECK(listed(2).empty());
  CHECK(session_memory::deviceUsed(0) == 80);
  CHECK(session_memory::deviceUsed(1) == 1);
}

TEST_CASE("a later publication replaces the numbers of an earlier one", "[session-memory]") {
  const PrivateRuntimeDirectory runtime;
  const Session session([](int ready, int hold) {
    session_memory::Publication publication;
    publication.publish(usage(64));
    publication.publish(usage(32));
    signalReady(ready);
    awaitEnd(hold);
  });
  CHECK(listed(0) == Listing{{session.pid(), 32}});
}

TEST_CASE("the folder is private to the user", "[session-memory]") {
  const PrivateRuntimeDirectory runtime;
  const Session session(publishing({usage(64)}));
  struct stat status{};
  REQUIRE(stat(runtime.folder().c_str(), &status) == 0);
  CHECK((status.st_mode & 0777) == 0700);
  const auto files = filesIn(runtime.folder());
  REQUIRE(files.size() == 1);
  REQUIRE(stat(files[0].c_str(), &status) == 0);
  CHECK((status.st_mode & 0077) == 0);
}

TEST_CASE("a dead session never counts and its file is removed", "[session-memory]") {
  const PrivateRuntimeDirectory runtime;
  Session dead(publishing({usage(64)}));
  REQUIRE(session_memory::deviceUsed(0) == 64);
  dead.end();
  dead.reap();
  CHECK(listed(0).empty());
  CHECK(filesIn(runtime.folder()).size() == 1);
  const Session alive(publishing({usage(16)}));
  CHECK(listed(0) == Listing{{alive.pid(), 16}});
  CHECK(filesIn(runtime.folder()).size() == 1);
}

TEST_CASE("a killed session never counts, even before it is reaped", "[session-memory]") {
  const PrivateRuntimeDirectory runtime;
  const Session killed(publishing({usage(64)}));
  REQUIRE(kill(static_cast<pid_t>(killed.pid()), SIGKILL) == 0);
  siginfo_t information{};
  REQUIRE(waitid(P_PID, killed.pid(), &information, WEXITED | WNOWAIT) == 0);
  CHECK(listed(0).empty());
}

TEST_CASE("a forked child neither keeps its parent's session alive nor writes to it", "[session-memory]") {
  const PrivateRuntimeDirectory runtime;
  Session parent([](int ready, int hold) {
    session_memory::Publication publication;
    publication.publish(usage(64));
    if (fork() == 0) {
      publication.publish(usage(999));
      signalReady(ready);
      awaitEnd(hold);
      _exit(0);
    }
    (void)wait(nullptr);
  });
  CHECK(listed(0) == Listing{{parent.pid(), 64}});
  REQUIRE(kill(static_cast<pid_t>(parent.pid()), SIGKILL) == 0);
  parent.reap();
  CHECK(listed(0).empty());
  parent.end();
}

TEST_CASE("a session that replaces its program no longer counts", "[session-memory]") {
  const PrivateRuntimeDirectory runtime;
  const Session session([](int ready, int hold) {
    session_memory::Publication publication;
    publication.publish(usage(64));
    dup2(hold, STDIN_FILENO);
    dup2(ready, STDOUT_FILENO);
    execl("/bin/sh", "sh", "-c", "echo r; read line", static_cast<char *>(nullptr));
    _exit(1);
  });
  CHECK(listed(0).empty());
}

TEST_CASE("a malformed or foreign file is ignored", "[session-memory]") {
  const PrivateRuntimeDirectory runtime;
  const Session session(publishing({usage(64)}));
  const auto files = filesIn(runtime.folder());
  REQUIRE(files.size() == 1);
  const auto valid = contents(files[0]);
  REQUIRE(valid.size() == sizeof(Record));
  const auto other = altered(valid, offsetof(Record, pid), uint32_t{1});
  const auto file = [&](const char *name) { return runtime.folder() + "/" + name; };

  {
    const LockedFile copy(file("copy"), other);
    Listing expected{{1, 64}, {session.pid(), 64}};
    CHECK(listed(0) == expected);
  }
  CHECK(std::filesystem::remove(file("copy")));

  const LockedFile empty(file("empty"), {});
  const LockedFile truncated(file("truncated"), {other.begin(), other.end() - 1});
  std::vector<char> longer = other;
  longer.push_back(0);
  const LockedFile extended(file("extended"), longer);
  const LockedFile magic(file("magic"), altered(other, offsetof(Record, magic), 'X'));
  const LockedFile version(file("version"), altered(other, offsetof(Record, version), session_memory::Version + 1));
  const LockedFile writing(file("writing"), altered(other, offsetof(Record, sequence), uint64_t{1}));
  const LockedFile nobody(file("nobody"), altered(other, offsetof(Record, pid), uint32_t{0}));
  const LockedFile text(file("text"), {'n', 'o', 't', ' ', 'a', ' ', 'r', 'e', 'c', 'o', 'r', 'd'});
  REQUIRE(mkfifo(file("fifo").c_str(), 0600) == 0);
  REQUIRE(mkdir(file("directory").c_str(), 0700) == 0);
  REQUIRE(symlink(files[0].c_str(), file("link").c_str()) == 0);
  CHECK(listed(0) == Listing{{session.pid(), 64}});
}

TEST_CASE("without a private runtime directory nothing is published or read", "[session-memory]") {
  const PrivateRuntimeDirectory runtime;
  {
    const gemstone_test::Environment unset(RuntimeDirectory, nullptr);
    const Session session(publishing({usage(64)}));
    CHECK(listed(0).empty());
  }
  {
    const gemstone_test::Environment relative(RuntimeDirectory, ".");
    const Session session(publishing({usage(64)}));
    CHECK(listed(0).empty());
    CHECK_FALSE(std::filesystem::exists(session_memory::FolderName));
  }
  CHECK(filesIn(runtime.folder()).empty());
  const Session session(publishing({usage(64)}));
  REQUIRE(listed(0) == Listing{{session.pid(), 64}});
  REQUIRE(chmod(runtime.folder().c_str(), 0750) == 0);
  CHECK(listed(0).empty());
  const Session late(publishing({usage(16)}));
  CHECK(filesIn(runtime.folder()).size() == 1);
  REQUIRE(chmod(runtime.folder().c_str(), 0700) == 0);
  CHECK(listed(0) == Listing{{session.pid(), 64}});
}

TEST_CASE("NVML and Level Zero Sysman report what other processes allocate with CUDA", "[session-memory][nvml]") {
  const PrivateRuntimeDirectory runtime;
  const gemstone_test::Environment preset(gemstone::environment::Device, "GeForce GTX 1080");
  const gemstone_test::Environment devices(gemstone::environment::DeviceCount, "2");
  REQUIRE(nvmlInit_v2() == NVML_SUCCESS);
  nvmlMemory_t memory{};
  REQUIRE(nvmlDeviceGetMemoryInfo(nvmlDevice(0), &memory) == NVML_SUCCESS);
  CHECK(nvmlUsed(0) == 0);
  CHECK(nvmlProcesses(0).empty());
  {
    gemstone_test::Holder first(executable(), "hold CUDA memory");
    REQUIRE(first.held() == Held + contextCharge(memory.total));
    CHECK(nvmlUsed(0) == first.held());
    CHECK(nvmlUsed(1) == 0);
    CHECK(nvmlProcesses(0) == Listing{{first.pid(), first.held()}});
    CHECK(sysmanUsed(0) == first.held());
    CHECK(sysmanUsed(1) == 0);
    CHECK(sysmanProcesses(0) == Listing{{first.pid(), first.held()}});
    CHECK(sysmanProcesses(1).empty());
    char name[256]{};
    REQUIRE(nvmlSystemGetProcessName(first.pid(), name, sizeof(name)) == NVML_SUCCESS);
    CHECK_THAT(name, ContainsSubstring("gemstone_session_memory_test"));
    unsigned int isMig = 1;
    CHECK(nvmlDeviceIsMigDeviceHandle(nvmlDevice(0), &isMig) == NVML_SUCCESS);
    CHECK(isMig == 0);
    unsigned int graphics = 0;
    CHECK(nvmlDeviceGetGraphicsRunningProcesses_v3(nvmlDevice(0), &graphics, nullptr) == NVML_SUCCESS);
    CHECK(graphics == 0);

    const gemstone_test::Holder second(executable(), "hold CUDA memory on the second device");
    CHECK(nvmlUsed(0) == first.held());
    CHECK(nvmlUsed(1) == second.held());
    CHECK(nvmlProcesses(1) == Listing{{second.pid(), second.held()}});
    CHECK(sysmanUsed(1) == second.held());

    CHECK(first.release() == 0);
    CHECK(nvmlUsed(0) == 0);
    CHECK(nvmlProcesses(0).empty());
    CHECK(sysmanUsed(0) == 0);
    CHECK(sysmanProcesses(0).empty());
    CHECK(nvmlUsed(1) == second.held());
  }
  CHECK(nvmlUsed(1) == 0);
  REQUIRE(nvmlShutdown() == NVML_SUCCESS);
}

TEST_CASE("NVML and Level Zero Sysman report what other processes hold through the other APIs", "[session-memory][nvml]") {
  const PrivateRuntimeDirectory runtime;
  const gemstone_test::Environment preset(gemstone::environment::Device, "GeForce GTX 1080");
  REQUIRE(nvmlInit_v2() == NVML_SUCCESS);
  for (const char *test : {"hold Level Zero memory", "hold OpenCL memory", "hold Vulkan memory"}) {
    INFO(test);
    gemstone_test::Holder holder(executable(), test);
    REQUIRE(holder.held() == Held);
    CHECK(nvmlUsed(0) == Held);
    CHECK(nvmlProcesses(0) == Listing{{holder.pid(), Held}});
    CHECK(sysmanUsed(0) == Held);
    CHECK(sysmanProcesses(0) == Listing{{holder.pid(), Held}});
    CHECK(holder.release() == 0);
    CHECK(nvmlProcesses(0).empty());
  }
  REQUIRE(nvmlShutdown() == NVML_SUCCESS);
}

TEST_CASE("NVML and Level Zero Sysman cap what a process holds past the memory of the device", "[session-memory][nvml]") {
  const PrivateRuntimeDirectory runtime;
  const gemstone_test::Environment preset(gemstone::environment::Device, "GeForce GTX 980");
  REQUIRE(nvmlInit_v2() == NVML_SUCCESS);
  nvmlMemory_t memory{};
  REQUIRE(nvmlDeviceGetMemoryInfo(nvmlDevice(0), &memory) == NVML_SUCCESS);
  gemstone_test::Holder holder(executable(), "hold OpenCL memory past the device");
  REQUIRE(holder.held() > memory.total);
  CHECK(nvmlUsed(0) == memory.total);
  CHECK(nvmlProcesses(0) == Listing{{holder.pid(), holder.held()}});
  CHECK(sysmanUsed(0) == memory.total);
  CHECK(sysmanProcesses(0) == Listing{{holder.pid(), holder.held()}});
  CHECK(holder.release() == 0);
  REQUIRE(nvmlShutdown() == NVML_SUCCESS);
}

TEST_CASE("ROCm SMI and AMD SMI cap what a process holds past the memory of the device", "[session-memory][amd]") {
  const PrivateRuntimeDirectory runtime;
  const gemstone_test::Environment preset(gemstone::environment::Device, "Radeon RX 9070 XT");
  REQUIRE(rsmi_init(0) == RSMI_STATUS_SUCCESS);
  REQUIRE(amdsmi_init(0) == AMDSMI_STATUS_SUCCESS);
  auto *const handle = reinterpret_cast<amdsmi_processor_handle>(uintptr_t{1});
  uint64_t total = 0;
  REQUIRE(rsmi_dev_memory_total_get(0, RSMI_MEM_TYPE_VRAM, &total) == RSMI_STATUS_SUCCESS);
  const Session session(publishing({usage(2 * total)}));

  uint64_t used = 0;
  REQUIRE(rsmi_dev_memory_usage_get(0, RSMI_MEM_TYPE_VRAM, &used) == RSMI_STATUS_SUCCESS);
  CHECK(used == total);
  used = 0;
  REQUIRE(amdsmi_get_gpu_memory_usage(handle, AMDSMI_MEM_TYPE_VRAM, &used) == AMDSMI_STATUS_SUCCESS);
  CHECK(used == total);
  amdsmi_vram_usage_t vram{};
  REQUIRE(amdsmi_get_gpu_vram_usage(handle, &vram) == AMDSMI_STATUS_SUCCESS);
  CHECK(vram.vram_used == vram.vram_total);
  REQUIRE(amdsmi_shut_down() == AMDSMI_STATUS_SUCCESS);
  REQUIRE(rsmi_shut_down() == RSMI_STATUS_SUCCESS);
}

TEST_CASE("ROCm SMI and AMD SMI report what another process allocates with HIP", "[session-memory][amd]") {
  const PrivateRuntimeDirectory runtime;
  const gemstone_test::Environment preset(gemstone::environment::Device, "Radeon RX 9070 XT");
  REQUIRE(rsmi_init(0) == RSMI_STATUS_SUCCESS);
  REQUIRE(amdsmi_init(0) == AMDSMI_STATUS_SUCCESS);
  auto *const handle = reinterpret_cast<amdsmi_processor_handle>(uintptr_t{1});

  const auto rocmUsed = [] {
    uint64_t used = 0;
    REQUIRE(rsmi_dev_memory_usage_get(0, RSMI_MEM_TYPE_VRAM, &used) == RSMI_STATUS_SUCCESS);
    return used;
  };
  const auto rocmProcesses = [] {
    uint32_t count = 0;
    REQUIRE(rsmi_compute_process_info_get(nullptr, &count) == RSMI_STATUS_SUCCESS);
    std::vector<rsmi_process_info_t> processes(count);
    if (count != 0) REQUIRE(rsmi_compute_process_info_get(processes.data(), &count) == RSMI_STATUS_SUCCESS);
    Listing result;
    for (const auto &process : processes)
      result.emplace_back(process.process_id, process.vram_usage);
    return result;
  };
  const auto amdProcesses = [handle] {
    uint32_t count = 0;
    REQUIRE(amdsmi_get_gpu_process_list(handle, &count, nullptr) == AMDSMI_STATUS_SUCCESS);
    std::vector<amdsmi_proc_info_t> processes(count);
    if (count != 0) REQUIRE(amdsmi_get_gpu_process_list(handle, &count, processes.data()) == AMDSMI_STATUS_SUCCESS);
    Listing result;
    for (const auto &process : processes) {
      CHECK(process.memory_usage.vram_mem == process.mem);
      CHECK_THAT(process.name, ContainsSubstring("gemstone_session_memory_test"));
      result.emplace_back(process.pid, process.mem);
    }
    return result;
  };

  CHECK(rocmUsed() == 0);
  CHECK(rocmProcesses().empty());
  CHECK(amdProcesses().empty());
  {
    gemstone_test::Holder holder(executable(), "hold HIP memory");
    REQUIRE(holder.held() >= Held);
    const Listing expected{{holder.pid(), holder.held()}};
    CHECK(rocmUsed() == holder.held());
    CHECK(rocmProcesses() == expected);

    uint32_t devices = 0;
    REQUIRE(rsmi_compute_process_gpus_get(holder.pid(), nullptr, &devices) == RSMI_STATUS_SUCCESS);
    CHECK(devices == 1);
    uint32_t index = 7;
    REQUIRE(rsmi_compute_process_gpus_get(holder.pid(), &index, &devices) == RSMI_STATUS_SUCCESS);
    CHECK(index == 0);
    rsmi_process_info_t process{};
    REQUIRE(rsmi_compute_process_info_by_pid_get(holder.pid(), &process) == RSMI_STATUS_SUCCESS);
    CHECK(process.vram_usage == holder.held());
    process = {};
    REQUIRE(rsmi_compute_process_info_by_device_get(holder.pid(), 0, &process) == RSMI_STATUS_SUCCESS);
    CHECK(process.vram_usage == holder.held());

    uint64_t used = 0;
    REQUIRE(amdsmi_get_gpu_memory_usage(handle, AMDSMI_MEM_TYPE_VRAM, &used) == AMDSMI_STATUS_SUCCESS);
    CHECK(used == holder.held());
    amdsmi_vram_usage_t vram{};
    REQUIRE(amdsmi_get_gpu_vram_usage(handle, &vram) == AMDSMI_STATUS_SUCCESS);
    CHECK(vram.vram_used == holder.held() >> 20);
    CHECK(amdProcesses() == expected);
    uint32_t count = 1;
    amdsmi_process_info_t info{};
    REQUIRE(amdsmi_get_gpu_compute_process_info(&info, &count) == AMDSMI_STATUS_SUCCESS);
    CHECK(count == 1);
    CHECK(info.process_id == holder.pid());
    CHECK(info.vram_usage == holder.held() >> 20);

    CHECK(holder.release() == 0);
  }
  CHECK(rocmUsed() == 0);
  CHECK(rocmProcesses().empty());
  CHECK(amdProcesses().empty());
  rsmi_process_info_t gone{};
  CHECK(rsmi_compute_process_info_by_pid_get(1, &gone) == RSMI_STATUS_NOT_FOUND);
  REQUIRE(amdsmi_shut_down() == AMDSMI_STATUS_SUCCESS);
  REQUIRE(rsmi_shut_down() == RSMI_STATUS_SUCCESS);
}
