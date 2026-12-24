#pragma once

#include <cstdint>
#include <optional>

#include <gemstone/devices.hpp>

namespace gemstone::hsa {

/** Holds `bytes` of the device's memory until the charge is destroyed, or nothing when less than that is left. */
std::optional<DeviceLedger::Charge> holdDeviceMemory(uint32_t device, uint64_t bytes);

} // namespace gemstone::hsa
