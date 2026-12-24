#include <cstddef>
#include <cstdint>
#include <cstdio>
#include <cstring>
#include <string>
#include <vector>

#ifdef __linux__
  #include <fcntl.h>
  #include <unistd.h>
#endif

#include <catch2/catch_test_macros.hpp>
#include <cuda.h>

#include <gemstone/peer_test.hpp>
#include <gemstone/test_support.hpp>

#include "../../rpc/test/rpc_fixture.hpp"
#include "kernel_exchange.hpp"
#include <environment_keys.hpp>

extern "C" CUresult cuCtxCreate_v2(CUcontext *context, unsigned flags, CUdevice device);

#ifdef __linux__
namespace {

gemstone_test::RpcFixture fixture;
const std::string Endpoint = fixture.endpoint();
const gemstone_test::Environment RpcEndpoint(gemstone::environment::RpcEndpoint, Endpoint.c_str());
const gemstone_test::Environment RpcClient(gemstone::environment::RpcClientId, "42");

constexpr size_t Size = size_t{2} << 20;
constexpr auto FileDescriptor = CU_MEM_HANDLE_TYPE_POSIX_FILE_DESCRIPTOR;

struct Context {
  CUcontext context = nullptr;
  Context() {
    REQUIRE(cuInit(0) == CUDA_SUCCESS);
    REQUIRE(cuCtxCreate_v2(&context, 0, 0) == CUDA_SUCCESS);
  }
  ~Context() {
    if (context) (void)cuCtxDestroy_v2(context);
  }
  Context(const Context &) = delete;
  Context &operator=(const Context &) = delete;
};

CUmemAllocationProp deviceAllocation(CUmemAllocationHandleType handles = FileDescriptor) {
  CUmemAllocationProp prop{};
  prop.type = CU_MEM_ALLOCATION_TYPE_PINNED;
  prop.location.type = CU_MEM_LOCATION_TYPE_DEVICE;
  prop.location.id = 0;
  prop.requestedHandleTypes = handles;
  return prop;
}

CUmemGenericAllocationHandle create(CUmemAllocationHandleType handles = FileDescriptor) {
  CUmemGenericAllocationHandle handle = 0;
  const auto prop = deviceAllocation(handles);
  REQUIRE(cuMemCreate(&handle, Size, &prop, 0) == CUDA_SUCCESS);
  return handle;
}

CUdeviceptr mapped(CUmemGenericAllocationHandle handle) {
  CUdeviceptr address = 0;
  REQUIRE(cuMemAddressReserve(&address, Size, 0, 0, 0) == CUDA_SUCCESS);
  REQUIRE(cuMemMap(address, Size, 0, handle, 0) == CUDA_SUCCESS);
  const CUmemAccessDesc access{.location = {.type = CU_MEM_LOCATION_TYPE_DEVICE, .id = 0}, .flags = CU_MEM_ACCESS_FLAGS_PROT_READWRITE};
  REQUIRE(cuMemSetAccess(address, Size, &access, 1) == CUDA_SUCCESS);
  return address;
}

void unmap(CUdeviceptr address, CUmemGenericAllocationHandle handle) {
  REQUIRE(cuMemUnmap(address, Size) == CUDA_SUCCESS);
  REQUIRE(cuMemAddressFree(address, Size) == CUDA_SUCCESS);
  REQUIRE(cuMemRelease(handle) == CUDA_SUCCESS);
}

uint32_t word(CUdeviceptr address) {
  uint32_t value = 0;
  REQUIRE(cuMemcpyDtoH(&value, address, sizeof(value)) == CUDA_SUCCESS);
  return value;
}

void setWord(CUdeviceptr address, uint32_t value) { REQUIRE(cuMemcpyHtoD(address, &value, sizeof(value)) == CUDA_SUCCESS); }

int exported(CUmemGenericAllocationHandle handle) {
  int descriptor = -1;
  REQUIRE(cuMemExportToShareableHandle(&descriptor, handle, FileDescriptor, 0) == CUDA_SUCCESS);
  REQUIRE(descriptor >= 0);
  return descriptor;
}

CUresult import(CUmemGenericAllocationHandle *handle, int descriptor, CUmemAllocationHandleType type = FileDescriptor) {
  return cuMemImportFromShareableHandle(handle, reinterpret_cast<void *>(static_cast<uintptr_t>(descriptor)), type);
}

} // namespace

TEST_CASE("CUDA advertises file descriptor handles", "[cuda][sharing]") {
  const Context context;
  int supported = 0;
  REQUIRE(cuDeviceGetAttribute(&supported, CU_DEVICE_ATTRIBUTE_HANDLE_TYPE_POSIX_FILE_DESCRIPTOR_SUPPORTED, 0) == CUDA_SUCCESS);
  CHECK(supported == 1);
}

TEST_CASE("CUDA peer maps a shared physical allocation", "[.peer]") {
  const auto peer = gemstone_test::connectPeer();
  const Context context;
  int descriptor = -1;
  (void)peer.receive<char>(&descriptor);
  CUmemGenericAllocationHandle handle = 0;
  REQUIRE(import(&handle, descriptor) == CUDA_SUCCESS);
  REQUIRE(close(descriptor) == 0);
  CUmemAllocationProp properties{};
  REQUIRE(cuMemGetAllocationPropertiesFromHandle(&properties, handle) == CUDA_SUCCESS);
  CHECK(properties.type == CU_MEM_ALLOCATION_TYPE_PINNED);
  CHECK(properties.location.type == CU_MEM_LOCATION_TYPE_DEVICE);
  CHECK(properties.location.id == 0);
  const auto address = mapped(handle);

  CHECK(word(address) == 0xaaaa0001);
  gemstone_test::kernelExchange(fixture, address, 0xaaaa0001, 4, 0xbbbb0002);
  setWord(address + 8, 0xbbbb0003);
  peer.send('d');

  (void)peer.receive<char>();
  CHECK(word(address + 12) == 0xaaaa0004);
  CHECK(word(address + 16) == 0xaaaa0005);
  setWord(address, 0xbbbb0006);
  gemstone_test::kernelExchange(fixture, address, 0xbbbb0006, 20, 0xbbbb0007);
  CHECK(word(address + 20) == 0xbbbb0007);
  unmap(address, handle);
}

TEST_CASE("CUDA shares a physical allocation with a second process", "[cuda][sharing]") {
  const Context context;
  const auto handle = create();
  const auto address = mapped(handle);
  setWord(address, 0xaaaa0001);
  const int descriptor = exported(handle);

  gemstone_test::ChildPeer peer("CUDA peer maps a shared physical allocation");
  peer.send('m', descriptor);
  REQUIRE(close(descriptor) == 0);
  (void)peer.receive<char>();
  CHECK(word(address + 4) == 0xbbbb0002);
  CHECK(word(address + 8) == 0xbbbb0003);

  setWord(address + 12, 0xaaaa0004);
  gemstone_test::kernelExchange(fixture, address, 0xaaaa0001, 16, 0xaaaa0005);
  unmap(address, handle);
  peer.send('r');
  peer.finish();
}

TEST_CASE("CUDA imports its own shareable handle as a new handle", "[cuda][sharing]") {
  const Context context;
  const auto handle = create();
  const int first = exported(handle);
  const int second = exported(handle);
  CHECK(first != second);
  CHECK((fcntl(first, F_GETFD) & FD_CLOEXEC) != 0);

  CUmemGenericAllocationHandle imported = 0;
  CUmemGenericAllocationHandle again = 0;
  REQUIRE(import(&imported, first) == CUDA_SUCCESS);
  REQUIRE(import(&again, first) == CUDA_SUCCESS);
  CHECK(imported != handle);
  CHECK(again != imported);
  CHECK(fcntl(first, F_GETFD) >= 0);
  REQUIRE(close(first) == 0);
  REQUIRE(close(second) == 0);
  REQUIRE(cuMemRelease(again) == CUDA_SUCCESS);

  CUmemAllocationProp properties{};
  REQUIRE(cuMemGetAllocationPropertiesFromHandle(&properties, imported) == CUDA_SUCCESS);
  CHECK(properties.requestedHandleTypes == CU_MEM_HANDLE_TYPE_NONE);
  int refused = -1;
  CHECK(cuMemExportToShareableHandle(&refused, imported, FileDescriptor, 0) == CUDA_ERROR_INVALID_VALUE);

  const auto own = mapped(handle);
  REQUIRE(cuMemRelease(handle) == CUDA_SUCCESS);
  setWord(own, 0x12345678);
  REQUIRE(cuMemUnmap(own, Size) == CUDA_SUCCESS);
  REQUIRE(cuMemAddressFree(own, Size) == CUDA_SUCCESS);
  const auto view = mapped(imported);
  CHECK(word(view) == 0x12345678);
  unmap(view, imported);
  CHECK(cuMemRelease(imported) == CUDA_ERROR_INVALID_VALUE);
}

TEST_CASE("CUDA refuses shareable handles that cannot be exported or imported", "[cuda][sharing]") {
  const Context context;
  const auto plain = create(CU_MEM_HANDLE_TYPE_NONE);
  const auto handle = create();
  int descriptor = -1;
  CHECK(cuMemExportToShareableHandle(&descriptor, plain, FileDescriptor, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemExportToShareableHandle(&descriptor, handle, FileDescriptor, 1) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemExportToShareableHandle(&descriptor, handle, CU_MEM_HANDLE_TYPE_NONE, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemExportToShareableHandle(&descriptor, handle, CU_MEM_HANDLE_TYPE_WIN32, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemExportToShareableHandle(nullptr, handle, FileDescriptor, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemExportToShareableHandle(&descriptor, 0x12345, FileDescriptor, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(descriptor == -1);

  const int shared = exported(handle);
  CUmemGenericAllocationHandle imported = 0;
  CHECK(import(nullptr, shared) == CUDA_ERROR_INVALID_VALUE);
  CHECK(import(&imported, shared, CU_MEM_HANDLE_TYPE_NONE) == CUDA_ERROR_INVALID_VALUE);
  CHECK(import(&imported, shared, CU_MEM_HANDLE_TYPE_WIN32) == CUDA_ERROR_NOT_SUPPORTED);
  CHECK(import(&imported, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(import(&imported, 9999) == CUDA_ERROR_UNKNOWN);
  FILE *const file = tmpfile();
  REQUIRE(file != nullptr);
  REQUIRE(ftruncate(fileno(file), static_cast<off_t>(Size)) == 0);
  CHECK(import(&imported, fileno(file)) == CUDA_ERROR_UNKNOWN);
  REQUIRE(std::fclose(file) == 0);
  CHECK(imported == 0);

  REQUIRE(close(shared) == 0);
  REQUIRE(cuMemRelease(handle) == CUDA_SUCCESS);
  REQUIRE(cuMemRelease(plain) == CUDA_SUCCESS);
}
#endif
