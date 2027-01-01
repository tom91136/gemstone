#pragma once

#include <optional>
#include <string>
#include <string_view>

#include <gemstone/amd_device.hpp>

namespace gemstone::hsa {

using gemstone::amd_device::cardArch;
using gemstone::amd_device::DefaultTarget;
using gemstone::amd_device::targetArch;
using gemstone::amd_device::targetPreset;
using gemstone::amd_device::TargetVersion;
using gemstone::amd_device::targetVersion;
using gemstone::amd_device::waveSize;

inline constexpr std::string_view CodeObjectTriplePrefix = "amdgcn-amd-amdhsa--";

/** The `amdgcn-amd-amdhsa--<processor>` triple an AMDGPU code object records in its metadata, or empty. */
inline std::string_view codeObjectTarget(std::string_view image) {
  const auto start = image.find(CodeObjectTriplePrefix);
  if (start == std::string_view::npos) return {};
  const auto end = image.find_first_not_of("abcdefghijklmnopqrstuvwxyz0123456789-", start + CodeObjectTriplePrefix.size());
  return image.substr(start, end - start);
}

inline std::optional<std::string> invalidEnvironment() {
  if (auto problem = gemstone::environment::invalid()) return problem;
  using gemstone::amd_device::GfxVersionOverride;
  if (const auto version = gemstone::environment::value(GfxVersionOverride); version && !gemstone::amd_device::targetOfVersion(*version))
    return gemstone::environment::rejected(GfxVersionOverride, *version, "major.minor.stepping");
  if (targetVersion(targetArch()).major != 0) return std::nullopt;
  if (const auto target = gemstone::environment::value(gemstone::environment::TargetArch))
    return gemstone::environment::rejected(gemstone::environment::TargetArch, *target, "a gfxNNN target");
  if (const auto device = gemstone::environment::value(gemstone::environment::Device))
    return gemstone::environment::rejected(gemstone::environment::Device, *device, "a device preset with a gfxNNN target");
  return std::nullopt;
}

} // namespace gemstone::hsa
