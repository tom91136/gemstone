#include <array>
#include <cstdint>
#include <cstdlib>

#include <cuda.h>

#include <gemstone/platform.hpp>

namespace {
using ExportTableQuery = CUresult (*)(const void **, const void *);
using InterfaceSlot = CUresult (*)();

constexpr std::array<unsigned char, 16> CuptiInterfaceId{0x17, 0x34, 0xdc, 0x26, 0x80, 0x0d, 0x47, 0x45,
                                                         0x87, 0x26, 0xc0, 0xf1, 0xe7, 0xdd, 0x8b, 0xca};
constexpr size_t SubscribedSlot = 4;
} // namespace

int main() {
  void *const driver = gemstone::platform::openLibrary(GEMSTONE_CUDA_SHIM_LIBRARY);
  if (!driver) return EXIT_FAILURE;
  const auto query = reinterpret_cast<ExportTableQuery>(gemstone::platform::librarySymbol(driver, "cuGetExportTable"));
  if (!query) return EXIT_FAILURE;
  const void *table = nullptr;
  if (query(&table, CuptiInterfaceId.data()) != CUDA_SUCCESS || !table) return EXIT_FAILURE;
  const auto slot = reinterpret_cast<InterfaceSlot>(reinterpret_cast<uintptr_t>(static_cast<const void *const *>(table)[SubscribedSlot]));
  return slot && slot() == CUDA_ERROR_NOT_SUPPORTED ? EXIT_SUCCESS : EXIT_FAILURE;
}
