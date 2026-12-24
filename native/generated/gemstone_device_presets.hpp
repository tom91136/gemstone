/* Generated from the device presets. Regenerate with: sbt codegen */
#pragma once
#include <array>
#include <cstdint>
#include <cstdio>
#include <optional>
#include <span>
#include <string>
#include <string_view>

namespace gemstone {
struct GraphicsCluster {
  uint32_t physical;
  uint32_t textureClusters;
  uint32_t mask4;
  uint32_t mask8;
};

inline constexpr int PairedMultiprocessorsFrom = 70;
inline constexpr uint32_t DerivedTextureClusters = 6;
inline constexpr uint32_t DerivedClusterMask4 = 7;
inline constexpr uint32_t DerivedClusterMask8 = 3;
inline constexpr uint32_t TopologyQuery5 = 1;

inline constexpr int PartitionBusBits = 64;
inline constexpr int StackedPartitionBusBits = 512;
inline constexpr int StackedBusBitsFrom = 1024;
inline constexpr uint32_t PartitionMask2 = 3;
inline constexpr uint32_t PartitionMask3 = 255;
inline constexpr uint32_t PartitionMask4 = 1;
inline constexpr uint32_t PartitionMask6 = 3;
inline constexpr uint64_t PartitionQuery14 = 86;
inline constexpr uint32_t PartitionQuery15 = 0;

struct VramIdentity {
  std::optional<std::string_view> kind;
  std::optional<std::string_view> vendor;
};

struct PcieLink {
  int32_t generation;
  int32_t width;
};

struct VbiosIdentity {
  std::optional<std::string_view> name;
  std::optional<std::string_view> version;
  std::optional<std::string_view> partNumber;
  std::optional<std::string_view> buildDate;
};

struct PciIdentity {
  uint16_t vendorId;
  std::string_view vendorName;
  uint16_t deviceId;
  std::optional<uint16_t> subsystemVendorId;
  std::optional<uint16_t> subsystemId;
  std::optional<uint16_t> revision;
};

struct DevicePreset {
  std::string_view name;
  std::string_view target;
  int32_t multiprocessors;
  int32_t boostMhz;
  int64_t memoryBytes;
  int32_t memoryMTps;
  int32_t busWidthBits;
  int32_t l2Bytes;
  std::span<const GraphicsCluster> graphicsClusters{};
  std::optional<PciIdentity> pci{};
  std::optional<VramIdentity> vram{};
  std::optional<PcieLink> pcie{};
  std::optional<VbiosIdentity> vbios{};
};

struct PciAddress {
  uint32_t domain;
  uint32_t bus;
  uint32_t device;
  uint32_t function;
  constexpr uint32_t bdfid() const noexcept { return ((bus & 0xffU) << 8U) | ((device & 0x1fU) << 3U) | (function & 0x7U); }
  constexpr uint64_t smiBdfid() const noexcept { return (uint64_t{domain} << 32U) | bdfid(); }
};

inline constexpr uint32_t EmulatedPciDomain = 0x7777;

constexpr PciAddress devicePciAddress(uint32_t ordinal) noexcept {
  return {.domain = EmulatedPciDomain, .bus = ordinal, .device = 1, .function = 0};
}

inline std::string devicePciBusId(uint32_t ordinal) {
  const auto address = devicePciAddress(ordinal);
  char buffer[32];
  std::snprintf(buffer, sizeof(buffer), "%04x:%02x:%02x.%u", address.domain, address.bus, address.device, address.function);
  return buffer;
}

constexpr std::array<uint8_t, 16> deviceUuid(uint32_t ordinal) noexcept {
  std::array<uint8_t, 16> uuid{};
  for (size_t index = 0; index < uuid.size(); ++index)
    uuid[index] = static_cast<uint8_t>(0x47U + index);
  uuid.back() = static_cast<uint8_t>(uuid.back() + ordinal);
  return uuid;
}

constexpr uint64_t deviceUniqueId(uint32_t ordinal) noexcept {
  const auto bytes = deviceUuid(ordinal);
  uint64_t unique = 0;
  for (size_t index = 8; index < 16; ++index)
    unique = (unique << 8U) | bytes[index];
  return unique;
}

inline std::string deviceHsaUuid(uint32_t ordinal) {
  char buffer[24];
  std::snprintf(buffer, sizeof(buffer), "GPU-%016llx", static_cast<unsigned long long>(deviceUniqueId(ordinal)));
  return buffer;
}

constexpr uint32_t graphicsVersion(std::string_view target) noexcept {
  uint32_t version = 0;
  bool started = false;
  for (const char character : target) {
    if (!started) {
      if (character < '0' || character > '9') continue;
      started = true;
    }
    if (character >= '0' && character <= '9') version = (version << 4U) | static_cast<uint32_t>(character - '0');
    else if (character >= 'a' && character <= 'f') version = (version << 4U) | static_cast<uint32_t>(character - 'a' + 10);
    else break;
  }
  return version;
}

constexpr uint32_t pcieSpeedMTs(int32_t generation) noexcept {
  switch (generation) {
    case 1: return 2500;
    case 2: return 5000;
    case 3: return 8000;
    case 4: return 16000;
    case 5: return 32000;
    case 6: return 64000;
    default: return 0;
  }
}

inline constexpr std::array<GraphicsCluster, 3> GraphicsClusters3{{{0, 62, 7, 3}, {1, 63, 7, 3}, {2, 63, 7, 3}}};

inline constexpr DevicePreset devicePresets[] = {
    {"GeForce GTX 1080", "sm_61", 20, 1733, 8589934592, 10000, 256, 2097152, {}, {{0x10de, "NVIDIA Corporation", 0x1b80, std::nullopt, std::nullopt, std::nullopt}}, std::nullopt, std::nullopt, std::nullopt},
    {"GeForce GTX 980", "sm_52", 16, 1216, 4294967296, 7000, 256, 2097152, {}, {{0x10de, "NVIDIA Corporation", 0x13c0, std::nullopt, std::nullopt, std::nullopt}}, std::nullopt, std::nullopt, std::nullopt},
    {"GeForce RTX 2080", "sm_75", 46, 1710, 8589934592, 14000, 256, 4194304, {}, {{0x10de, "NVIDIA Corporation", 0x1e82, std::nullopt, std::nullopt, std::nullopt}}, std::nullopt, std::nullopt, std::nullopt},
    {"GeForce RTX 4060 Ti", "sm_89", 34, 2535, 17179869184, 18000, 128, 33554432, GraphicsClusters3, {{0x10de, "NVIDIA Corporation", 0x2805, std::nullopt, std::nullopt, std::nullopt}}, std::nullopt, std::nullopt, std::nullopt},
    {"GeForce RTX 5080", "sm_120", 84, 2617, 17179869184, 30000, 256, 67108864, {}, {{0x10de, "NVIDIA Corporation", 0x2c02, std::nullopt, std::nullopt, std::nullopt}}, std::nullopt, std::nullopt, std::nullopt},
    {"Quadro GV100", "sm_70", 80, 1627, 34359738368, 1699, 4096, 6291456, {}, {{0x10de, "NVIDIA Corporation", 0x1dba, std::nullopt, std::nullopt, std::nullopt}}, std::nullopt, std::nullopt, std::nullopt},
    {"Radeon RX 6800", "gfx1030", 60, 2105, 17179869184, 16000, 256, 4194304, {}, {{0x1002, "Advanced Micro Devices, Inc. [AMD/ATI]", 0x73bf, std::nullopt, std::nullopt, 0x00c3}}, {{"GDDR6", std::nullopt}}, {{4, 16}}, std::nullopt},
    {"Radeon RX 9070 XT", "gfx1201", 64, 2970, 17179869184, 20000, 256, 8388608, {}, {{0x1002, "Advanced Micro Devices, Inc. [AMD/ATI]", 0x7550, std::nullopt, std::nullopt, 0x00c0}}, {{"GDDR6", std::nullopt}}, {{5, 16}}, std::nullopt},
};

inline std::optional<DevicePreset> devicePreset(std::string_view name) noexcept {
  for (const auto &preset : devicePresets) {
    if (preset.name == name) return preset;
  }
  return std::nullopt;
}
} // namespace gemstone
