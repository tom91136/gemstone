#pragma once

#include <cstdint>
#include <string>
#include <string_view>
#include <vector>

#include <gemstone/hsa/target.hpp>

namespace gemstone::hip::test {

inline std::vector<uint8_t> offloadBundle(const std::vector<std::pair<std::string, std::vector<uint8_t>>> &images) {
  constexpr std::string_view magic = "__CLANG_OFFLOAD_BUNDLE__";
  std::vector<std::string> triples;
  triples.reserve(images.size());
  uint64_t header = magic.size() + sizeof(uint64_t);
  for (const auto &[architecture, _] : images) {
    triples.push_back(std::string("hipv4-amdgcn-amd-amdhsa--") + architecture);
    header += (3 * sizeof(uint64_t)) + triples.back().size();
  }
  std::vector<uint8_t> bundle(magic.begin(), magic.end());
  const auto append = [&](uint64_t value) {
    const auto *bytes = reinterpret_cast<const uint8_t *>(&value);
    bundle.insert(bundle.end(), bytes, bytes + sizeof(value));
  };
  append(images.size());
  uint64_t offset = header;
  for (size_t index = 0; index < images.size(); ++index) {
    append(offset);
    append(images[index].second.size());
    append(triples[index].size());
    bundle.insert(bundle.end(), triples[index].begin(), triples[index].end());
    offset += images[index].second.size();
  }
  for (const auto &[_, code] : images)
    bundle.insert(bundle.end(), code.begin(), code.end());
  return bundle;
}

inline std::vector<uint8_t> offloadBundle(const std::vector<uint8_t> &code, std::string_view architecture = {}) {
  const std::string owned = architecture.empty() ? std::string(gemstone::hsa::targetArch()) : std::string(architecture);
  return offloadBundle(std::vector<std::pair<std::string, std::vector<uint8_t>>>{{owned, code}});
}

} // namespace gemstone::hip::test
