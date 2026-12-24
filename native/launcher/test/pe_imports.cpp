#include "../pe_imports.hpp"

#include <array>
#include <cstddef>
#include <cstdint>
#include <cstring>
#include <string>
#include <vector>

#include <catch2/catch_test_macros.hpp>

using gemstone::launcher::addImports;
using gemstone::launcher::readImage;
using gemstone::launcher::readInvocation;

namespace {

constexpr size_t NtOffset = 0x80;
constexpr size_t OptionalOffset = NtOffset + 24;
constexpr size_t OptionalSize = 240;
constexpr size_t SectionOffset = OptionalOffset + OptionalSize;
constexpr size_t HeaderSize = 0x400;
constexpr uint32_t ImportRva = 0x2100;
constexpr uint32_t BlockRva = 0x20000;
constexpr size_t Descriptor = 20;
constexpr size_t Import = 1;
constexpr size_t BoundImport = 11;
constexpr size_t AddressTable = 12;

using Bytes = std::vector<std::byte>;

template <typename T> void store(Bytes &bytes, size_t offset, T value) { std::memcpy(bytes.data() + offset, &value, sizeof(value)); }

template <typename T> T load(const Bytes &bytes, size_t offset) {
  T value{};
  REQUIRE((offset + sizeof(value) <= bytes.size()));
  std::memcpy(&value, bytes.data() + offset, sizeof(value));
  return value;
}

size_t directory(size_t index) { return OptionalOffset + 112 + (index * 8); }

Bytes image() {
  Bytes bytes(HeaderSize);
  store<uint16_t>(bytes, 0, 0x5a4d);
  store<uint32_t>(bytes, 0x3c, NtOffset);
  store<uint32_t>(bytes, NtOffset, 0x4550);
  store<uint16_t>(bytes, NtOffset + 4, 0x8664);
  store<uint16_t>(bytes, NtOffset + 6, 2);
  store<uint16_t>(bytes, NtOffset + 20, OptionalSize);
  store<uint16_t>(bytes, OptionalOffset, 0x20b);
  store<uint32_t>(bytes, OptionalOffset + 56, 0x4000);
  store<uint32_t>(bytes, OptionalOffset + 60, HeaderSize);
  store<uint32_t>(bytes, OptionalOffset + 108, 16);
  store<uint32_t>(bytes, directory(Import), ImportRva);
  store<uint32_t>(bytes, directory(Import) + 4, 3 * Descriptor);
  store<uint32_t>(bytes, directory(BoundImport), 0x300);
  store<uint32_t>(bytes, directory(BoundImport) + 4, 0x40);
  store<uint32_t>(bytes, directory(AddressTable), 0x2000);
  store<uint32_t>(bytes, directory(AddressTable) + 4, 0x80);
  const std::array<std::array<uint32_t, 2>, 2> sections{{{0x1000, 0x900}, {0x2000, 0x1800}}};
  for (size_t index = 0; index < sections.size(); ++index) {
    store<uint32_t>(bytes, SectionOffset + (index * 40) + 8, sections[index][1]);
    store<uint32_t>(bytes, SectionOffset + (index * 40) + 12, sections[index][0]);
  }
  return bytes;
}

Bytes originals() {
  Bytes bytes(2 * Descriptor);
  for (size_t index = 0; index < bytes.size() / 4; ++index)
    store<uint32_t>(bytes, index * 4, 0x2200 + static_cast<uint32_t>(index));
  return bytes;
}

const std::vector<std::string> Libraries{R"(C:\gemstone\nvcuda.dll)", R"(C:\gemstone\vulkan\vulkan-1.dll)"};

std::string name(const Bytes &block, uint32_t rva) {
  REQUIRE((rva >= BlockRva && rva - BlockRva < block.size()));
  return reinterpret_cast<const char *>(block.data() + (rva - BlockRva));
}

} // namespace

TEST_CASE("an image reports where its imports are", "[launcher]") {
  const auto found = readImage(image());
  REQUIRE(found.has_value());
  CHECK((found->importRva == ImportRva));
  CHECK((found->imageSize == 0x4000));
  CHECK((found->headerSize == HeaderSize));
}

TEST_CASE("added libraries are imported before the program's own", "[launcher]") {
  const auto rewrite = addImports(image(), originals(), BlockRva, Libraries);
  REQUIRE(rewrite.has_value());
  const auto &block = rewrite->block;
  for (size_t index = 0; index < Libraries.size(); ++index) {
    const auto descriptor = index * Descriptor;
    CHECK((name(block, load<uint32_t>(block, descriptor + 12)) == Libraries[index]));
    for (const auto table : {load<uint32_t>(block, descriptor), load<uint32_t>(block, descriptor + 16)}) {
      REQUIRE((table >= BlockRva && table % 8 == 0));
      CHECK((load<uint64_t>(block, table - BlockRva) == (0x8000000000000000ULL | 1)));
      CHECK((load<uint64_t>(block, table - BlockRva + 8) == 0));
    }
    CHECK((load<uint32_t>(block, descriptor) != load<uint32_t>(block, descriptor + 16)));
  }
  const auto kept = originals();
  CHECK((std::memcmp(block.data() + (Libraries.size() * Descriptor), kept.data(), kept.size()) == 0));
  const auto end = (Libraries.size() + 2) * Descriptor;
  for (size_t offset = end; offset < end + Descriptor; offset += 4)
    CHECK((load<uint32_t>(block, offset) == 0));
}

TEST_CASE("the headers point the loader at the new imports", "[launcher]") {
  const auto rewrite = addImports(image(), originals(), BlockRva, Libraries);
  REQUIRE(rewrite.has_value());
  const auto &headers = rewrite->headers;
  REQUIRE((headers.size() == HeaderSize));
  CHECK((load<uint32_t>(headers, directory(Import)) == BlockRva));
  CHECK((load<uint32_t>(headers, directory(Import) + 4) == 5 * Descriptor));
  CHECK((load<uint64_t>(headers, directory(BoundImport)) == 0));
  CHECK((load<uint32_t>(headers, directory(AddressTable)) == 0x2000));
  CHECK((load<uint32_t>(headers, directory(AddressTable) + 4) == 0x80));
}

TEST_CASE("an image without an address table keeps its import section writable for the loader", "[launcher]") {
  auto bytes = image();
  store<uint64_t>(bytes, directory(AddressTable), 0);
  const auto rewrite = addImports(bytes, originals(), BlockRva, Libraries);
  REQUIRE(rewrite.has_value());
  CHECK((load<uint32_t>(rewrite->headers, directory(AddressTable)) == 0x2000));
  CHECK((load<uint32_t>(rewrite->headers, directory(AddressTable) + 4) == 0x1800));
}

TEST_CASE("an image without imports gets only the added ones", "[launcher]") {
  auto bytes = image();
  store<uint64_t>(bytes, directory(Import), 0);
  store<uint64_t>(bytes, directory(AddressTable), 0);
  const auto rewrite = addImports(bytes, {}, BlockRva, Libraries);
  REQUIRE(rewrite.has_value());
  CHECK((load<uint32_t>(rewrite->headers, directory(Import) + 4) == 3 * Descriptor));
  CHECK((load<uint64_t>(rewrite->headers, directory(AddressTable)) == 0));
}

TEST_CASE("images that cannot be treated are reported", "[launcher]") {
  const auto message = [](const Bytes &bytes) {
    const auto found = readImage(bytes);
    REQUIRE((!found.has_value()));
    REQUIRE((!addImports(bytes, {}, BlockRva, Libraries).has_value()));
    return found.error();
  };
  auto narrow = image();
  store<uint16_t>(narrow, NtOffset + 4, 0x14c);
  store<uint16_t>(narrow, OptionalOffset, 0x10b);
  CHECK((message(narrow) == "it is not a 64-bit x86 program"));
  auto arm = image();
  store<uint16_t>(arm, NtOffset + 4, 0xaa64);
  CHECK((message(arm) == "it is not a 64-bit x86 program"));
  auto text = image();
  store<uint16_t>(text, 0, 0x2123);
  CHECK((message(text) == "its image headers are not valid"));
  auto cut = image();
  cut.resize(OptionalOffset);
  CHECK((message(cut) == "its image headers are not valid"));
  auto far = image();
  store<uint32_t>(far, 0x3c, 0xffffffff);
  CHECK((message(far) == "its image headers are not valid"));
  auto few = image();
  store<uint32_t>(few, OptionalOffset + 108, 2);
  CHECK((message(few) == "its image headers are not valid"));
}

TEST_CASE("the invocation keeps the program's command line as it was written", "[launcher]") {
  const auto found = readInvocation(
      LR"("C:\gs files\gemstone_launch.exe" "C:\gs files\nvcuda.dll" C:\gs\vulkan-1.dll --  "C:\a b\app.exe"  "say \"hi\"" "" tail\ )");
  REQUIRE(found.has_value());
  CHECK((found->libraries == std::vector<std::wstring>{LR"(C:\gs files\nvcuda.dll)", LR"(C:\gs\vulkan-1.dll)"}));
  CHECK((found->command == LR"("C:\a b\app.exe"  "say \"hi\"" "" tail\ )"));
  const auto plain = readInvocation(L"gemstone_launch one.dll -- app -- --");
  REQUIRE(plain.has_value());
  CHECK((plain->command == L"app -- --"));
}

TEST_CASE("an incomplete invocation is reported", "[launcher]") {
  for (const auto *line : {L"gemstone_launch", L"gemstone_launch -- app", L"gemstone_launch one.dll", L"gemstone_launch one.dll --",
                           L"gemstone_launch one.dll --   "}) {
    const auto found = readInvocation(line);
    REQUIRE((!found.has_value()));
    CHECK((found.error() == "usage: gemstone_launch <library>... -- <command>"));
  }
}
