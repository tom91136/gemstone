#pragma once

#include <charconv>
#include <cstddef>
#include <cstdint>
#include <optional>
#include <string>
#include <string_view>

#include <gemstone/environment.hpp>
#include <gemstone_amdgpu_target.hpp>
#include <gemstone_device_presets.hpp>
#include <gemstone_target_memory.hpp>

namespace gemstone::amd_device {

inline constexpr char DefaultTarget[] = "gfx900";
inline constexpr char GfxVersionOverride[] = "HSA_OVERRIDE_GFX_VERSION";

inline std::optional<std::string> targetOfVersion(std::string_view version) {
  unsigned part[3] = {};
  const char *at = version.data();
  const char *const end = at + version.size();
  for (size_t index = 0; index < 3; ++index) {
    if (index != 0) {
      if (at == end || *at != '.') return std::nullopt;
      ++at;
    }
    const auto parsed = std::from_chars(at, end, part[index]);
    if (parsed.ec != std::errc{}) return std::nullopt;
    at = parsed.ptr;
  }
  const auto [major, minor, stepping] = part;
  if (at != end || major == 0 || major > 99 || minor > 15 || stepping > 15) return std::nullopt;
  constexpr std::string_view digits = "0123456789abcdef";
  return std::string("gfx").append(std::to_string(major)).append(1, digits[minor]).append(1, digits[stepping]);
}

inline std::string cardArch() { return gemstone::environment::targetArch().value_or(DefaultTarget); }

/** The target presented by the virtual AMD providers. */
inline std::string targetArch() {
  if (const auto version = gemstone::environment::value(GfxVersionOverride))
    if (const auto target = targetOfVersion(*version)) return *target;
  return cardArch();
}

/** The selected device preset when it is the card of `target`. */
inline std::optional<DevicePreset> targetPreset(std::string_view target) {
  const auto device = gemstone::environment::selectedDevicePreset();
  if (device && device->target == target) return device;
  return std::nullopt;
}

inline std::optional<DevicePreset> preset() { return targetPreset(cardArch()); }

inline constexpr uint16_t AmdVendorId = 0x1002;
inline constexpr std::string_view AmdVendorName = "Advanced Micro Devices, Inc. [AMD/ATI]";

inline uint16_t vendorId() {
  const auto device = preset();
  return device && device->pci ? device->pci->vendorId : AmdVendorId;
}

inline std::string_view vendorName() {
  const auto device = preset();
  return device && device->pci ? std::string_view(device->pci->vendorName) : AmdVendorName;
}

struct TargetVersion {
  unsigned major = 0;
  unsigned minor = 0;
  unsigned stepping = 0;
};

/**
 * Return the display version used by HIP's major/minor fields and hsakmt's
 * engine version. This is intentionally a small presentation helper; code
 * object compatibility is determined by the ELF target and the ISA decoder.
 */
inline TargetVersion targetVersion(std::string_view target) noexcept {
  if (target.size() < 4 || target[0] != 'g' || target[1] != 'f' || target[2] != 'x' || target[3] < '0' || target[3] > '9') return {};
  const auto digit = [&](size_t index) -> unsigned {
    if (index >= target.size()) return 0;
    const char character = target[index];
    if (character >= '0' && character <= '9') return static_cast<unsigned>(character - '0');
    if (character >= 'a' && character <= 'f') return static_cast<unsigned>(character - 'a' + 10);
    return 0;
  };

  const unsigned first = static_cast<unsigned>(target[3] - '0');
  if ((first == 1U || first == 2U) && target.size() > 4 && target[4] >= '0' && target[4] <= '9')
    return TargetVersion{.major = (first * 10U) + static_cast<unsigned>(target[4] - '0'), .minor = digit(5), .stepping = digit(6)};
  return TargetVersion{.major = first, .minor = digit(4), .stepping = digit(5)};
}

inline TargetVersion targetVersion() { return targetVersion(targetArch()); }

inline unsigned waveSize() { return gemstone::amdgpu::defaultWaveSize(targetArch()); }

/** The target ID feature suffix real ROCm reports: SRAMECC when the target supports it, then XNACK's mode. */
inline std::string targetIdFeatures(std::string_view target, bool xnackEnabled) {
  std::string features;
  if (gemstone::amdgpu::supportsSramecc(target)) features.append(":sramecc+");
  if (gemstone::amdgpu::supportsXnack(target)) features.append(xnackEnabled ? ":xnack+" : ":xnack-");
  return features;
}

/** The LLVM target ID for the target, which ROCm reports as `gfxNNN[:sramecc+][:xnack±]`. */
inline std::string targetId(std::string_view target, bool xnackEnabled) {
  return std::string(target).append(targetIdFeatures(target, xnackEnabled));
}

inline constexpr size_t GroupMemoryBytes = size_t{64} * 1024;
inline constexpr size_t GlobalMemoryBytes = size_t{1} << 30U;
inline constexpr uint64_t TimestampHz = 1'000'000'000;
inline constexpr uint32_t EmulatedProcessors = 4;

struct Model {
  uint32_t waveSize;
  uint32_t simdsPerComputeUnit;
  uint32_t wavesPerSimd;
  uint32_t registersPerSimd;
  uint32_t computeUnitsPerProcessor;
  uint32_t computeUnits;
  uint32_t clockMHz;
  uint32_t memoryClockMHz;
  int32_t busWidthBits;
  int32_t l2Bytes;
  size_t globalMemoryBytes;
  bool imageInstructions;
  bool imageGatherLod;
  uint32_t addressableVgprs;

  [[nodiscard]] uint32_t wavesPerComputeUnit() const { return simdsPerComputeUnit * wavesPerSimd; }
  [[nodiscard]] uint32_t processors() const { return computeUnits / computeUnitsPerProcessor; }
  [[nodiscard]] uint32_t threadsPerProcessor() const { return computeUnitsPerProcessor * wavesPerComputeUnit() * waveSize; }
  [[nodiscard]] uint32_t registersPerProcessor() const { return computeUnitsPerProcessor * simdsPerComputeUnit * registersPerSimd; }
  [[nodiscard]] size_t groupMemoryPerProcessor() const { return computeUnitsPerProcessor * GroupMemoryBytes; }
};

// RDNA workgroups run on a pair of compute units (WGP mode).
inline Model model(std::string_view target) {
  const unsigned wave = gemstone::amdgpu::defaultWaveSize(target);
  const bool rdna = wave == 32;
  const bool unifiedRegisters = target.starts_with("gfx90a") || target.starts_with("gfx94") || target.starts_with("gfx95");
  const bool rdna1 = target.starts_with("gfx101") || target.starts_with("gfx10-1");
  const uint32_t simds = rdna ? 2U : 4U;
  const uint32_t waves = [&] {
    if (unifiedRegisters) return 8U;
    if (!rdna) return 10U;
    if (rdna1) return 20U;
    return 16U;
  }();
  const uint32_t registers = [&] {
    if (rdna) return 1024U;
    if (unifiedRegisters) return 512U;
    return 256U;
  }();
  const auto device = targetPreset(target);
  const auto memory = gemstone::targetMemory(target).value_or(gemstone::TargetMemory{});
  // a preset counts compute units, so each one is a processor
  const uint32_t perProcessor = rdna && !device ? 2U : 1U;
  return Model{
      .waveSize = wave,
      .simdsPerComputeUnit = simds,
      .wavesPerSimd = waves,
      .registersPerSimd = registers * wave,
      .computeUnitsPerProcessor = perProcessor,
      .computeUnits = device ? static_cast<uint32_t>(device->multiprocessors) : EmulatedProcessors * perProcessor,
      .clockMHz = device ? static_cast<uint32_t>(device->boostMhz) : static_cast<uint32_t>(TimestampHz / 1'000'000),
      .memoryClockMHz = device ? static_cast<uint32_t>(device->memoryMTps / 2) : 0U,
      .busWidthBits = device ? device->busWidthBits : memory.busWidthBits,
      .l2Bytes = device ? device->l2Bytes : memory.l2Bytes,
      .globalMemoryBytes = static_cast<size_t>(
          gemstone::environment::budgetedDeviceMemory(device ? static_cast<uint64_t>(device->memoryBytes) : GlobalMemoryBytes)),
      .imageInstructions = !target.starts_with("gfx94") && !target.starts_with("gfx95"),
      .imageGatherLod = !target.starts_with("gfx90a") && !target.starts_with("gfx94") && !target.starts_with("gfx95"),
      .addressableVgprs = unifiedRegisters ? 512U : 256U,
  };
}

inline Model model() { return model(cardArch()); }

inline std::string name(std::string_view target) {
  if (const auto device = targetPreset(target)) return std::string(device->name);
  return std::string("Gemstone ").append(target);
}

inline std::string name() { return name(cardArch()); }

} // namespace gemstone::amd_device
