#include <cstddef>
#include <cstdint>
#include <cstdio>
#include <cstring>
#include <vector>

#ifdef __linux__
  #include <unistd.h>
#endif

#include <catch2/catch_test_macros.hpp>
#include <hip/hip_runtime_api.h>

#include <gemstone/bytes.hpp>
#include <gemstone/peer_test.hpp>
#include <gemstone/test_support.hpp>

#include "../../rpc/test/rpc_fixture.hpp"
#include "kernel_exchange.hpp"

#ifdef __linux__
namespace {

constexpr size_t Size = size_t{2} << 20;
constexpr auto FileDescriptor = hipMemHandleTypePosixFileDescriptor;

hipMemGenericAllocationHandle_t create(hipMemAllocationHandleType handles = FileDescriptor) {
  hipMemAllocationProp prop{};
  prop.type = hipMemAllocationTypePinned;
  prop.location.type = hipMemLocationTypeDevice;
  prop.location.id = 0;
  prop.requestedHandleTypes = handles;
  hipMemGenericAllocationHandle_t handle = nullptr;
  REQUIRE((hipMemCreate(&handle, Size, &prop, 0) == hipSuccess));
  return handle;
}

uint32_t *mapped(hipMemGenericAllocationHandle_t handle) {
  void *address = nullptr;
  REQUIRE((hipMemAddressReserve(&address, Size, 0, nullptr, 0) == hipSuccess));
  REQUIRE((hipMemMap(address, Size, 0, handle, 0) == hipSuccess));
  const hipMemAccessDesc access{.location = {.type = hipMemLocationTypeDevice, .id = 0}, .flags = hipMemAccessFlagsProtReadWrite};
  REQUIRE((hipMemSetAccess(address, Size, &access, 1) == hipSuccess));
  return static_cast<uint32_t *>(address);
}

void unmap(uint32_t *address, hipMemGenericAllocationHandle_t handle) {
  REQUIRE((hipMemUnmap(address, Size) == hipSuccess));
  REQUIRE((hipMemAddressFree(address, Size) == hipSuccess));
  REQUIRE((hipMemRelease(handle) == hipSuccess));
}

uint32_t word(const uint32_t *address) {
  uint32_t value = 0;
  REQUIRE((hipMemcpy(&value, address, sizeof(value), hipMemcpyDeviceToHost) == hipSuccess));
  return value;
}

void setWord(uint32_t *address, uint32_t value) {
  REQUIRE((hipMemcpy(address, &value, sizeof(value), hipMemcpyHostToDevice) == hipSuccess));
}

int exported(hipMemGenericAllocationHandle_t handle) {
  int descriptor = -1;
  REQUIRE((hipMemExportToShareableHandle(&descriptor, handle, FileDescriptor, 0) == hipSuccess));
  REQUIRE(descriptor >= 0);
  return descriptor;
}

hipError_t import(hipMemGenericAllocationHandle_t *handle, int descriptor, hipMemAllocationHandleType type = FileDescriptor) {
  return hipMemImportFromShareableHandle(handle, reinterpret_cast<void *>(static_cast<uintptr_t>(descriptor)), type);
}

} // namespace

TEST_CASE("HIP peer maps a shared physical allocation", "[.peer]") {
  const auto peer = gemstone_test::connectPeer();
  gemstone_test::RpcFixture fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  gemstone_test::describeKernel(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  int descriptor = -1;
  (void)peer.receive<char>(&descriptor);
  hipMemGenericAllocationHandle_t handle = nullptr;
  REQUIRE((import(&handle, descriptor) == hipSuccess));
  REQUIRE(close(descriptor) == 0);
  hipMemAllocationProp properties{};
  REQUIRE((hipMemGetAllocationPropertiesFromHandle(&properties, handle) == hipSuccess));
  CHECK((properties.type == hipMemAllocationTypePinned));
  CHECK((properties.location.type == hipMemLocationTypeDevice));
  CHECK((properties.location.id == 0));
  auto *const address = mapped(handle);

  CHECK((word(address) == 0xaaaa0001));
  gemstone_test::kernelExchange(fixture, address, 0xaaaa0001, address + 1, 0xbbbb0002);
  setWord(address + 2, 0xbbbb0003);
  peer.send('d');

  (void)peer.receive<char>();
  CHECK((word(address + 3) == 0xaaaa0004));
  CHECK((word(address + 4) == 0xaaaa0005));
  setWord(address, 0xbbbb0006);
  gemstone_test::kernelExchange(fixture, address, 0xbbbb0006, address + 5, 0xbbbb0007);
  CHECK((word(address + 5) == 0xbbbb0007));
  unmap(address, handle);
}

TEST_CASE("HIP shares a physical allocation with a second process", "[hip][sharing]") {
  gemstone_test::RpcFixture fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  gemstone_test::describeKernel(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  const auto handle = create();
  auto *const address = mapped(handle);
  setWord(address, 0xaaaa0001);
  const int descriptor = exported(handle);

  gemstone_test::ChildPeer peer("HIP peer maps a shared physical allocation");
  peer.send('m', descriptor);
  REQUIRE(close(descriptor) == 0);
  (void)peer.receive<char>();
  CHECK((word(address + 1) == 0xbbbb0002));
  CHECK((word(address + 2) == 0xbbbb0003));

  setWord(address + 3, 0xaaaa0004);
  gemstone_test::kernelExchange(fixture, address, 0xaaaa0001, address + 4, 0xaaaa0005);
  unmap(address, handle);
  peer.send('r');
  peer.finish();
}

TEST_CASE("HIP refuses shareable handles that cannot be exported or imported", "[hip][sharing]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  const auto plain = create(hipMemHandleTypeNone);
  const auto handle = create();
  int descriptor = -1;
  CHECK((hipMemExportToShareableHandle(&descriptor, plain, FileDescriptor, 0) == hipErrorInvalidValue));
  CHECK((hipMemExportToShareableHandle(&descriptor, handle, FileDescriptor, 1) == hipErrorInvalidValue));
  CHECK((hipMemExportToShareableHandle(&descriptor, handle, hipMemHandleTypeNone, 0) == hipErrorInvalidValue));
  CHECK((hipMemExportToShareableHandle(nullptr, handle, FileDescriptor, 0) == hipErrorInvalidValue));
  CHECK((descriptor == -1));

  const int shared = exported(handle);
  hipMemGenericAllocationHandle_t imported = nullptr;
  CHECK((import(nullptr, shared) == hipErrorInvalidValue));
  CHECK((import(&imported, shared, hipMemHandleTypeNone) == hipErrorInvalidValue));
  CHECK((import(&imported, shared, hipMemHandleTypeWin32) == hipErrorNotSupported));
  CHECK((import(&imported, 0) == hipErrorInvalidValue));
  CHECK((import(&imported, 9999) == hipErrorUnknown));
  CHECK((imported == nullptr));
  REQUIRE((import(&imported, shared) == hipSuccess));
  CHECK((imported != handle));
  CHECK((hipMemExportToShareableHandle(&descriptor, imported, FileDescriptor, 0) == hipErrorInvalidValue));

  REQUIRE(close(shared) == 0);
  REQUIRE((hipMemRelease(imported) == hipSuccess));
  REQUIRE((hipMemRelease(handle) == hipSuccess));
  REQUIRE((hipMemRelease(plain) == hipSuccess));
}
#endif
