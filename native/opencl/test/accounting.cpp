#include <array>
#include <cstddef>
#include <cstdint>
#include <string>
#include <vector>

#include <CL/cl.h>
#include <CL/cl_ext.h>
#include <catch2/catch_test_macros.hpp>

#include <gemstone/process.hpp>
#include <gemstone/session_memory.hpp>
#include <gemstone/test_support.hpp>

#include <environment_keys.hpp>

namespace {

constexpr uint64_t MiB = uint64_t{1} << 20;

using Used = std::array<uint64_t, 2>;

struct Devices {
  gemstone::TemporaryDirectory directory{"gemstone-runtime-XXXXXX"};
  std::string path = directory.file("");
  gemstone_test::Environment runtime{"XDG_RUNTIME_DIR", path.c_str()};
  gemstone_test::Environment count{gemstone::environment::DeviceCount, "2"};
  std::array<cl_device_id, 2> devices{};
  cl_context context = nullptr;

  Devices() {
    cl_platform_id platform = nullptr;
    REQUIRE((clGetPlatformIDs(1, &platform, nullptr) == CL_SUCCESS));
    REQUIRE((clGetDeviceIDs(platform, CL_DEVICE_TYPE_GPU, 2, devices.data(), nullptr) == CL_SUCCESS));
    cl_int error = CL_SUCCESS;
    context = clCreateContext(nullptr, 2, devices.data(), nullptr, nullptr, &error);
    REQUIRE((context && error == CL_SUCCESS));
  }

  static Used used() { return {gemstone::session_memory::deviceUsed(0), gemstone::session_memory::deviceUsed(1)}; }

  cl_mem buffer(size_t size, cl_mem_flags flags = CL_MEM_READ_WRITE, void *host = nullptr) const {
    cl_int error = CL_SUCCESS;
    auto *result = clCreateBuffer(context, flags, size, host, &error);
    REQUIRE((result && error == CL_SUCCESS));
    return result;
  }
};

template <class F> F extension(const char *name) {
  cl_platform_id platform = nullptr;
  REQUIRE((clGetPlatformIDs(1, &platform, nullptr) == CL_SUCCESS));
  auto *const function = reinterpret_cast<F>(clGetExtensionFunctionAddressForPlatform(platform, name));
  REQUIRE(function != nullptr);
  return function;
}

} // namespace

TEST_CASE("OpenCL publishes the device memory of each allocation", "[opencl][memory]") {
  const Devices node;
  const auto deviceAlloc = extension<decltype(&clDeviceMemAllocINTEL)>("clDeviceMemAllocINTEL");
  const auto sharedAlloc = extension<decltype(&clSharedMemAllocINTEL)>("clSharedMemAllocINTEL");
  const auto hostAlloc = extension<decltype(&clHostMemAllocINTEL)>("clHostMemAllocINTEL");
  const auto usmFree = extension<decltype(&clMemBlockingFreeINTEL)>("clMemBlockingFreeINTEL");
  cl_int error = CL_SUCCESS;
  CHECK(Devices::used() == Used{0, 0});

  std::vector<uint8_t> host(MiB);
  auto *const buffer = node.buffer(8 * MiB);
  CHECK(Devices::used() == Used{8 * MiB, 0});
  const std::array hosted{node.buffer(MiB, CL_MEM_USE_HOST_PTR, host.data()), node.buffer(MiB, CL_MEM_ALLOC_HOST_PTR),
                          node.buffer(MiB, CL_MEM_COPY_HOST_PTR, host.data())};
  CHECK(Devices::used() == Used{11 * MiB, 0});
  const cl_buffer_region region{.origin = 0, .size = MiB};
  auto *const part = clCreateSubBuffer(buffer, 0, CL_BUFFER_CREATE_TYPE_REGION, &region, &error);
  REQUIRE((part && error == CL_SUCCESS));
  CHECK(Devices::used() == Used{11 * MiB, 0});

  const cl_image_format format{.image_channel_order = CL_RGBA, .image_channel_data_type = CL_UNSIGNED_INT8};
  cl_image_desc description{};
  description.image_type = CL_MEM_OBJECT_IMAGE2D;
  description.image_width = 1024;
  description.image_height = 1024;
  auto *const image = clCreateImage(node.context, CL_MEM_READ_WRITE, &format, &description, nullptr, &error);
  REQUIRE((image && error == CL_SUCCESS));
  CHECK(Devices::used() == Used{15 * MiB, 0});

  auto *const pipe = clCreatePipe(node.context, 0, 1024, 1024, nullptr, &error);
  REQUIRE((pipe && error == CL_SUCCESS));
  size_t pipeBytes = 0;
  REQUIRE((clGetMemObjectInfo(pipe, CL_MEM_SIZE, sizeof(pipeBytes), &pipeBytes, nullptr) == CL_SUCCESS));
  CHECK(Devices::used() == Used{(15 * MiB) + pipeBytes, 0});
  REQUIRE((clReleaseMemObject(pipe) == CL_SUCCESS));

  auto *const sampler = clCreateSamplerWithProperties(node.context, nullptr, &error);
  REQUIRE((sampler && error == CL_SUCCESS));
  CHECK(Devices::used() == Used{15 * MiB, 0});

  void *const svm = clSVMAlloc(node.context, CL_MEM_READ_WRITE, 2 * MiB, 0);
  REQUIRE(svm != nullptr);
  CHECK(Devices::used() == Used{17 * MiB, 0});
  auto *const aliasing = node.buffer(MiB, CL_MEM_USE_HOST_PTR, svm);
  CHECK(Devices::used() == Used{17 * MiB, 0});
  void *const device = deviceAlloc(node.context, node.devices[1], nullptr, 4 * MiB, 64, &error);
  REQUIRE((device && error == CL_SUCCESS));
  CHECK(Devices::used() == Used{17 * MiB, 4 * MiB});
  void *const shared = sharedAlloc(node.context, node.devices[1], nullptr, MiB, 64, &error);
  REQUIRE((shared && error == CL_SUCCESS));
  CHECK(Devices::used() == Used{17 * MiB, 5 * MiB});
  void *const onHost = hostAlloc(node.context, nullptr, MiB, 64, &error);
  REQUIRE((onHost && error == CL_SUCCESS));
  CHECK(Devices::used() == Used{17 * MiB, 5 * MiB});

  REQUIRE((usmFree(node.context, device) == CL_SUCCESS));
  REQUIRE((usmFree(node.context, shared) == CL_SUCCESS));
  REQUIRE((usmFree(node.context, onHost) == CL_SUCCESS));
  CHECK(Devices::used() == Used{17 * MiB, 0});
  REQUIRE((clReleaseMemObject(aliasing) == CL_SUCCESS));
  clSVMFree(node.context, svm);
  CHECK(Devices::used() == Used{15 * MiB, 0});
  REQUIRE((clReleaseSampler(sampler) == CL_SUCCESS));
  REQUIRE((clReleaseMemObject(image) == CL_SUCCESS));
  REQUIRE((clReleaseMemObject(part) == CL_SUCCESS));
  for (auto *const each : hosted)
    REQUIRE((clReleaseMemObject(each) == CL_SUCCESS));
  CHECK(Devices::used() == Used{8 * MiB, 0});
  REQUIRE((clReleaseMemObject(buffer) == CL_SUCCESS));
  CHECK(Devices::used() == Used{0, 0});
  REQUIRE((clReleaseContext(node.context) == CL_SUCCESS));
}

TEST_CASE("OpenCL counts allocations past the memory of the device", "[opencl][memory]") {
  const Devices node;
  const auto deviceAlloc = extension<decltype(&clDeviceMemAllocINTEL)>("clDeviceMemAllocINTEL");
  const auto sharedAlloc = extension<decltype(&clSharedMemAllocINTEL)>("clSharedMemAllocINTEL");
  const auto usmFree = extension<decltype(&clMemBlockingFreeINTEL)>("clMemBlockingFreeINTEL");
  cl_ulong total = 0;
  REQUIRE((clGetDeviceInfo(node.devices[0], CL_DEVICE_GLOBAL_MEM_SIZE, sizeof(total), &total, nullptr) == CL_SUCCESS));
  cl_int error = CL_SUCCESS;

  CHECK(clCreateBuffer(node.context, CL_MEM_READ_WRITE, total + 1, nullptr, &error) == nullptr);
  CHECK(error == CL_INVALID_BUFFER_SIZE);

  void *const most = clSVMAlloc(node.context, CL_MEM_READ_WRITE, total - MiB, 0);
  REQUIRE(most != nullptr);
  void *const more = clSVMAlloc(node.context, CL_MEM_READ_WRITE, 2 * MiB, 0);
  CHECK(more != nullptr);
  void *const device = deviceAlloc(node.context, node.devices[0], nullptr, 2 * MiB, 64, &error);
  CHECK((device && error == CL_SUCCESS));
  void *const shared = sharedAlloc(node.context, node.devices[0], nullptr, 2 * MiB, 64, &error);
  CHECK((shared && error == CL_SUCCESS));
  auto *const buffer = node.buffer(2 * MiB);
  CHECK(Devices::used() == Used{total + (7 * MiB), 0});

  REQUIRE((clReleaseMemObject(buffer) == CL_SUCCESS));
  REQUIRE((usmFree(node.context, shared) == CL_SUCCESS));
  REQUIRE((usmFree(node.context, device) == CL_SUCCESS));
  clSVMFree(node.context, more);
  clSVMFree(node.context, most);
  CHECK(Devices::used() == Used{0, 0});
  REQUIRE((clReleaseContext(node.context) == CL_SUCCESS));
}
