#pragma once

#include <cstddef>
#include <cstdint>
#include <expected>
#include <span>
#include <string>
#include <string_view>
#include <vector>

namespace gemstone::launcher {

inline constexpr size_t ImportDescriptorSize = 20;

struct Image {
  uint32_t imageSize;
  uint32_t headerSize;
  uint32_t importRva;
};

struct Rewrite {
  std::vector<std::byte> headers;
  std::vector<std::byte> block;
};

struct Invocation {
  std::vector<std::wstring> libraries;
  std::wstring command;
};

std::expected<Image, std::string> readImage(std::span<const std::byte> headers);

std::expected<Rewrite, std::string> addImports(std::span<const std::byte> headers, std::span<const std::byte> descriptors,
                                               uint32_t blockRva, std::span<const std::string> libraries);

std::expected<Invocation, std::string> readInvocation(std::wstring_view commandLine);

} // namespace gemstone::launcher
