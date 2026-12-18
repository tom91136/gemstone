#include <cstdint>
#include <filesystem>
#include <string>
#include <string_view>

#include <catch2/catch_test_macros.hpp>

#include <gemstone/platform.hpp>

namespace {
void marker() {}

std::filesystem::path fromUtf8(std::string_view text) {
  const auto *begin = reinterpret_cast<const char8_t *>(text.data());
  return {std::u8string(begin, begin + text.size())};
}
} // namespace

TEST_CASE("the platform layer finds its own loaded image", "[rpc]") {
  CHECK(gemstone::platform::ownLibrary() != gemstone::platform::InvalidLibrary);
  CHECK_FALSE(gemstone::platform::libraryPath(reinterpret_cast<const void *>(&marker)).empty());
}

TEST_CASE("a missing library reports an error", "[rpc]") {
  auto *const library = gemstone::platform::openLibrary("gemstone-missing-library");
  CHECK(library == gemstone::platform::InvalidLibrary);
  CHECK_FALSE(gemstone::platform::libraryError().empty());
}

TEST_CASE("the platform layer knows which addresses belong to a loaded image", "[rpc]") {
  CHECK(gemstone::platform::addressInLoadedImage(reinterpret_cast<uintptr_t>(&marker)));
  CHECK_FALSE(gemstone::platform::addressInLoadedImage(uintptr_t{1}));
}

TEST_CASE("aligned allocation honours the requested alignment", "[rpc]") {
  void *memory = gemstone::platform::alignedAllocate(64, 128);
  REQUIRE(memory != nullptr);
  CHECK(reinterpret_cast<uintptr_t>(memory) % 64 == 0);
  gemstone::platform::alignedFree(memory);
}

TEST_CASE("the executable itself counts as an executable file", "[rpc]") {
  CHECK(gemstone::platform::executableFile(gemstone::platform::executablePath()));
  CHECK_FALSE(gemstone::platform::executableFile("gemstone-missing-executable"));
}

TEST_CASE("a library loads from a directory with a non-ASCII name", "[rpc]") {
  const auto directory = gemstone::platform::createTemporaryDirectory("gemstone-\xC3\xBCml-\xE2\x9C\x93-XXXXXX");
  REQUIRE_FALSE(directory.empty());
  const auto source = std::filesystem::path(gemstone::platform::executablePath()).parent_path() / GEMSTONE_PLATFORM_TEST_LIBRARY_NAME;
  const auto copy = directory + "/" + GEMSTONE_PLATFORM_TEST_LIBRARY_NAME;
  const bool copied = gemstone::platform::copyFile(source.string(), copy);
  const auto error = gemstone::platform::libraryError();
  INFO(source.string());
  INFO(copy);
  INFO(error);
  REQUIRE(copied);
  auto *const library = gemstone::platform::openLibrary(copy);
  CHECK(library != gemstone::platform::InvalidLibrary);
  if (library != gemstone::platform::InvalidLibrary) {
    CHECK(gemstone::platform::librarySymbol(library, "gemstone_platform_test_value") != nullptr);
    gemstone::platform::closeLibrary(library);
  }
  std::filesystem::remove_all(fromUtf8(directory));
}
