/* Generated from the Architecture table. Regenerate with: sbt codegen */
#pragma once
#include <cstdint>
#include <optional>
#include <string_view>

namespace gemstone {
struct TargetMemory {
  int32_t busWidthBits;
  int32_t l2Bytes;
  std::optional<int32_t> persistingL2Bytes = std::nullopt;
  std::optional<int32_t> persistingL2DefaultBytes = std::nullopt;
  std::optional<int32_t> l2FetchBytes = std::nullopt;
};

struct ChipIdentity {
  int32_t architectureId;
  int32_t implementation;
  int32_t revision;
};

inline std::optional<TargetMemory> targetMemory(std::string_view target) noexcept {
  if (target == "gfx1011") return TargetMemory{.busWidthBits = 2048, .l2Bytes = 4194304};
  if (target == "gfx1012") return TargetMemory{.busWidthBits = 128, .l2Bytes = 2097152};
  if (target == "gfx1030") return TargetMemory{.busWidthBits = 256, .l2Bytes = 4194304};
  if (target == "gfx1031") return TargetMemory{.busWidthBits = 192, .l2Bytes = 3145728};
  if (target == "gfx1036") return TargetMemory{.busWidthBits = 128, .l2Bytes = 262144};
  if (target == "gfx1100") return TargetMemory{.busWidthBits = 384, .l2Bytes = 6291456};
  if (target == "gfx1101") return TargetMemory{.busWidthBits = 256, .l2Bytes = 4194304};
  if (target == "gfx1102") return TargetMemory{.busWidthBits = 128, .l2Bytes = 2097152};
  if (target == "gfx1151") return TargetMemory{.busWidthBits = 256, .l2Bytes = 2097152};
  if (target == "gfx1200") return TargetMemory{.busWidthBits = 128, .l2Bytes = 4194304};
  if (target == "gfx1201") return TargetMemory{.busWidthBits = 256, .l2Bytes = 8388608};
  if (target == "gfx90a") return TargetMemory{.busWidthBits = 4096, .l2Bytes = 8388608};
  if (target == "gfx942") return TargetMemory{.busWidthBits = 8192, .l2Bytes = 33554432};
  if (target == "gfx950") return TargetMemory{.busWidthBits = 8192, .l2Bytes = 33554432};
  if (target == "sm_100") return TargetMemory{.busWidthBits = 8192, .l2Bytes = 62914560};
  if (target == "sm_120") return TargetMemory{.busWidthBits = 256, .l2Bytes = 67108864};
  if (target == "sm_35") return TargetMemory{.busWidthBits = 384, .l2Bytes = 1572864};
  if (target == "sm_52") return TargetMemory{.busWidthBits = 256, .l2Bytes = 2097152};
  if (target == "sm_61") return TargetMemory{.busWidthBits = 256, .l2Bytes = 2097152};
  if (target == "sm_70") return TargetMemory{.busWidthBits = 4096, .l2Bytes = 6291456};
  if (target == "sm_75") return TargetMemory{.busWidthBits = 256, .l2Bytes = 4194304};
  if (target == "sm_89") return TargetMemory{.busWidthBits = 128, .l2Bytes = 33554432, .persistingL2Bytes = 23068672, .persistingL2DefaultBytes = 6291456, .l2FetchBytes = 64};
  return std::nullopt;
}

inline std::optional<ChipIdentity> chipIdentity(std::string_view target) noexcept {
  if (target == "sm_100") return ChipIdentity{.architectureId = 416, .implementation = 0, .revision = 161};
  if (target == "sm_103") return ChipIdentity{.architectureId = 416, .implementation = 3, .revision = 161};
  if (target == "sm_120") return ChipIdentity{.architectureId = 432, .implementation = 3, .revision = 161};
  if (target == "sm_75") return ChipIdentity{.architectureId = 352, .implementation = 4, .revision = 161};
  if (target == "sm_80") return ChipIdentity{.architectureId = 368, .implementation = 0, .revision = 161};
  if (target == "sm_86") return ChipIdentity{.architectureId = 368, .implementation = 2, .revision = 161};
  if (target == "sm_87") return ChipIdentity{.architectureId = 368, .implementation = 11, .revision = 161};
  if (target == "sm_89") return ChipIdentity{.architectureId = 400, .implementation = 6, .revision = 161};
  if (target == "sm_90") return ChipIdentity{.architectureId = 384, .implementation = 0, .revision = 161};
  return std::nullopt;
}
} // namespace gemstone
