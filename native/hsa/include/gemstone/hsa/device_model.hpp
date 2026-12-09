#pragma once

#include <cstddef>
#include <cstdint>
#include <string_view>

#include <gemstone/amd_device.hpp>

namespace gemstone::hsa {

using DeviceModel = gemstone::amd_device::Model;

inline constexpr size_t GroupMemoryBytes = gemstone::amd_device::GroupMemoryBytes;
inline constexpr size_t GlobalMemoryBytes = gemstone::amd_device::GlobalMemoryBytes;
inline constexpr uint64_t TimestampHz = gemstone::amd_device::TimestampHz;
inline constexpr uint32_t EmulatedProcessors = gemstone::amd_device::EmulatedProcessors;

inline DeviceModel deviceModel(std::string_view target) { return gemstone::amd_device::model(target); }
inline DeviceModel deviceModel() { return gemstone::amd_device::model(); }

} // namespace gemstone::hsa
