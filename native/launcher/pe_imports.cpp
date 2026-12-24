#include "pe_imports.hpp"

#include <algorithm>
#include <cstddef>
#include <cstdint>
#include <cstring>
#include <expected>
#include <span>
#include <string>
#include <string_view>
#include <utility>
#include <vector>

namespace gemstone::launcher {

namespace {

constexpr uint16_t DosSignature = 0x5a4d;
constexpr uint32_t NtSignature = 0x4550;
constexpr uint16_t Amd64 = 0x8664;
constexpr uint16_t Pe32Plus = 0x20b;
constexpr uint64_t ByOrdinal = 0x8000000000000000ULL;
constexpr uint64_t FirstOrdinal = 1;
constexpr size_t ImportDirectory = 1;
constexpr size_t BoundImportDirectory = 11;
constexpr size_t AddressTableDirectory = 12;
constexpr size_t SectionSize = 40;
constexpr auto Invalid = "its image headers are not valid";

struct Layout {
  size_t optional;
  size_t sections;
  uint16_t sectionCount;

  [[nodiscard]] size_t directory(size_t index) const { return optional + 112 + (index * 8); }
};

template <typename T> T load(std::span<const std::byte> bytes, size_t offset) {
  T value{};
  std::memcpy(&value, bytes.data() + offset, sizeof(value));
  return value;
}

template <typename T> void store(std::vector<std::byte> &bytes, size_t offset, T value) {
  std::memcpy(bytes.data() + offset, &value, sizeof(value));
}

std::expected<Layout, std::string> layout(std::span<const std::byte> headers) {
  if (headers.size() < 0x40 || load<uint16_t>(headers, 0) != DosSignature) return std::unexpected(Invalid);
  const size_t nt = load<uint32_t>(headers, 0x3c);
  if (nt > headers.size() || headers.size() - nt < 26 || load<uint32_t>(headers, nt) != NtSignature) return std::unexpected(Invalid);
  const auto optional = nt + 24;
  if (load<uint16_t>(headers, nt + 4) != Amd64 || load<uint16_t>(headers, optional) != Pe32Plus)
    return std::unexpected("it is not a 64-bit x86 program");
  const Layout found{
      .optional = optional, .sections = optional + load<uint16_t>(headers, nt + 20), .sectionCount = load<uint16_t>(headers, nt + 6)};
  if (headers.size() < found.directory(AddressTableDirectory + 1) || load<uint32_t>(headers, optional + 108) <= AddressTableDirectory)
    return std::unexpected(Invalid);
  return found;
}

} // namespace

std::expected<Image, std::string> readImage(std::span<const std::byte> headers) {
  return layout(headers).transform([&](const Layout &at) {
    return Image{.imageSize = load<uint32_t>(headers, at.optional + 56),
                 .headerSize = load<uint32_t>(headers, at.optional + 60),
                 .importRva = load<uint32_t>(headers, at.directory(ImportDirectory))};
  });
}

std::expected<Rewrite, std::string> addImports(std::span<const std::byte> headers, std::span<const std::byte> descriptors,
                                               uint32_t blockRva, std::span<const std::string> libraries) {
  const auto at = layout(headers);
  if (!at) return std::unexpected(at.error());
  const auto descriptorBytes = (libraries.size() * ImportDescriptorSize) + descriptors.size() + ImportDescriptorSize;
  const auto tables = (descriptorBytes + 7) / 8 * 8;
  auto names = tables + (libraries.size() * 32);
  auto size = names;
  for (const auto &library : libraries)
    size += library.size() + 1;

  Rewrite rewrite{.headers = {headers.begin(), headers.end()}, .block = std::vector<std::byte>(size)};
  auto &block = rewrite.block;
  for (size_t index = 0; index < libraries.size(); ++index) {
    const auto lookup = tables + (index * 32);
    const auto address = lookup + 16;
    const auto descriptor = index * ImportDescriptorSize;
    store(block, descriptor, static_cast<uint32_t>(blockRva + lookup));
    store(block, descriptor + 12, static_cast<uint32_t>(blockRva + names));
    store(block, descriptor + 16, static_cast<uint32_t>(blockRva + address));
    store(block, lookup, ByOrdinal | FirstOrdinal);
    store(block, address, ByOrdinal | FirstOrdinal);
    std::memcpy(block.data() + names, libraries[index].c_str(), libraries[index].size() + 1);
    names += libraries[index].size() + 1;
  }
  std::copy(descriptors.begin(), descriptors.end(), block.begin() + static_cast<ptrdiff_t>(libraries.size() * ImportDescriptorSize));

  auto &patched = rewrite.headers;
  const auto importRva = load<uint32_t>(headers, at->directory(ImportDirectory));
  store(patched, at->directory(ImportDirectory), blockRva);
  store(patched, at->directory(ImportDirectory) + 4, static_cast<uint32_t>(descriptorBytes));
  store(patched, at->directory(BoundImportDirectory), uint64_t{0});
  if (load<uint32_t>(headers, at->directory(AddressTableDirectory)) != 0 || importRva == 0) return rewrite;
  for (size_t index = 0; index < at->sectionCount; ++index) {
    const auto section = at->sections + (index * SectionSize);
    if (section + SectionSize > headers.size()) return std::unexpected(Invalid);
    const auto size = load<uint32_t>(headers, section + 8);
    const auto start = load<uint32_t>(headers, section + 12);
    if (importRva < start || importRva - start >= size) continue;
    store(patched, at->directory(AddressTableDirectory), start);
    store(patched, at->directory(AddressTableDirectory) + 4, size);
    return rewrite;
  }
  return std::unexpected(Invalid);
}

std::expected<Invocation, std::string> readInvocation(std::wstring_view commandLine) {
  constexpr auto usage = "usage: gemstone_launch <library>... -- <command>";
  constexpr std::wstring_view blank = L" \t";
  size_t at = 0;
  const auto token = [&] {
    std::wstring result;
    bool quoted = false;
    for (; at < commandLine.size() && (quoted || !blank.contains(commandLine[at])); ++at)
      if (commandLine[at] == L'"') quoted = !quoted;
      else result += commandLine[at];
    return result;
  };
  const auto skip = [&] { at = std::min(commandLine.find_first_not_of(blank, at), commandLine.size()); };

  Invocation invocation;
  token();
  for (skip(); at < commandLine.size(); skip()) {
    const auto start = at;
    auto library = token();
    if (commandLine.substr(start, at - start) != L"--") {
      invocation.libraries.push_back(std::move(library));
      continue;
    }
    skip();
    invocation.command = commandLine.substr(at);
    break;
  }
  if (invocation.libraries.empty() || invocation.command.empty()) return std::unexpected(usage);
  return invocation;
}

} // namespace gemstone::launcher
