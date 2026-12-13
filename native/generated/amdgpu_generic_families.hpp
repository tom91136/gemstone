/* Generated from the AMDGPU generic processor table. Regenerate with: sbt codegen */
#pragma once
#include <array>
#include <string_view>

namespace gemstone::amdgpu {

struct GenericMember {
  std::string_view generic;
  std::string_view member;
};

inline constexpr std::array<GenericMember, 33> genericMembers{{
    {"gfx9-generic", "gfx900"},
    {"gfx9-generic", "gfx902"},
    {"gfx9-generic", "gfx904"},
    {"gfx9-generic", "gfx906"},
    {"gfx9-generic", "gfx909"},
    {"gfx9-generic", "gfx90c"},
    {"gfx9-4-generic", "gfx942"},
    {"gfx9-4-generic", "gfx950"},
    {"gfx10-1-generic", "gfx1010"},
    {"gfx10-1-generic", "gfx1011"},
    {"gfx10-1-generic", "gfx1012"},
    {"gfx10-1-generic", "gfx1013"},
    {"gfx10-3-generic", "gfx1030"},
    {"gfx10-3-generic", "gfx1031"},
    {"gfx10-3-generic", "gfx1032"},
    {"gfx10-3-generic", "gfx1033"},
    {"gfx10-3-generic", "gfx1034"},
    {"gfx10-3-generic", "gfx1035"},
    {"gfx10-3-generic", "gfx1036"},
    {"gfx11-generic", "gfx1100"},
    {"gfx11-generic", "gfx1101"},
    {"gfx11-generic", "gfx1102"},
    {"gfx11-generic", "gfx1103"},
    {"gfx11-generic", "gfx1150"},
    {"gfx11-generic", "gfx1151"},
    {"gfx11-generic", "gfx1152"},
    {"gfx11-generic", "gfx1153"},
    {"gfx11-generic", "gfx1154"},
    {"gfx11-7-generic", "gfx1170"},
    {"gfx11-7-generic", "gfx1171"},
    {"gfx11-7-generic", "gfx1172"},
    {"gfx12-generic", "gfx1200"},
    {"gfx12-generic", "gfx1201"},
}};

inline std::string_view genericName(std::string_view target) noexcept {
  const auto base = target.substr(0, target.find(':'));
  for (const auto &entry : genericMembers)
    if (entry.member == base) return entry.generic;
  return {};
}

inline bool isGenericMember(std::string_view generic, std::string_view target) noexcept {
  return !generic.empty() && genericName(target) == generic;
}

} // namespace gemstone::amdgpu
