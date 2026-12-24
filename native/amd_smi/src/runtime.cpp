#include <algorithm>
#include <cstdint>
#include <cstdio>
#include <cstring>
#include <limits>
#include <optional>
#include <string_view>
#include <vector>

#include "gemstone_amd_smi_api.h"
#include <gemstone/amd_device.hpp>
#include <gemstone/devices.hpp>
#include <gemstone/export.h>
#include <gemstone/session_memory.hpp>
#include <gemstone_device_presets.hpp>

#include <amd_smi/amdsmi.h>

namespace {

constexpr uintptr_t SocketHandleValue = 1;

bool validOrdinal(uint32_t ordinal) noexcept { return ordinal < gemstone::deviceCount(); }

bool validHandle(amdsmi_processor_handle handle) noexcept {
  if (!handle) return false;
  const auto value = reinterpret_cast<uintptr_t>(handle);
  return value > 0 && validOrdinal(static_cast<uint32_t>(value - 1));
}

uint32_t toOrdinal(amdsmi_processor_handle handle) noexcept { return static_cast<uint32_t>(reinterpret_cast<uintptr_t>(handle) - 1); }

amdsmi_vram_type_t vramType(std::string_view kind) noexcept {
  if (kind == "GDDR6") return AMDSMI_VRAM_TYPE_GDDR6;
  if (kind == "HBM2") return AMDSMI_VRAM_TYPE_HBM2;
  if (kind == "HBM3") return AMDSMI_VRAM_TYPE_HBM3;
  return AMDSMI_VRAM_TYPE_UNKNOWN;
}

uint64_t visibleVramBytes(uint64_t total) noexcept { return std::min<uint64_t>(total, 256ULL * 1024ULL * 1024ULL); }

uint32_t mebibytes(uint64_t bytes) noexcept { return static_cast<uint32_t>(bytes >> 20U); }

} // namespace

extern "C" {

amdsmi_status_t amdsmi_init(uint64_t /*init_flags*/) { return AMDSMI_STATUS_SUCCESS; }
amdsmi_status_t amdsmi_shut_down() { return AMDSMI_STATUS_SUCCESS; }

amdsmi_status_t amdsmi_get_socket_handles(uint32_t *socketCount, amdsmi_socket_handle *socketHandles) {
  if (!socketCount) return AMDSMI_STATUS_INVAL;
  if (!socketHandles) {
    *socketCount = 1;
    return AMDSMI_STATUS_SUCCESS;
  }
  if (*socketCount < 1) return AMDSMI_STATUS_INSUFFICIENT_SIZE;
  socketHandles[0] = reinterpret_cast<amdsmi_socket_handle>(SocketHandleValue);
  *socketCount = 1;
  return AMDSMI_STATUS_SUCCESS;
}

amdsmi_status_t amdsmi_get_socket_info(amdsmi_socket_handle socketHandle, size_t len, char *name) {
  if (!name || len == 0 || reinterpret_cast<uintptr_t>(socketHandle) != SocketHandleValue) return AMDSMI_STATUS_INVAL;
  std::snprintf(name, len, "Socket 0");
  return AMDSMI_STATUS_SUCCESS;
}

amdsmi_status_t amdsmi_get_processor_handles(amdsmi_socket_handle socketHandle, uint32_t *processorCount,
                                             amdsmi_processor_handle *processorHandles) {
  if (!processorCount || reinterpret_cast<uintptr_t>(socketHandle) != SocketHandleValue) return AMDSMI_STATUS_INVAL;
  const uint32_t count = gemstone::deviceCount();
  if (!processorHandles) {
    *processorCount = count;
    return AMDSMI_STATUS_SUCCESS;
  }
  if (*processorCount < count) return AMDSMI_STATUS_INSUFFICIENT_SIZE;
  for (uint32_t i = 0; i < count; ++i) {
    processorHandles[i] = reinterpret_cast<amdsmi_processor_handle>(static_cast<uintptr_t>(i + 1));
  }
  *processorCount = count;
  return AMDSMI_STATUS_SUCCESS;
}

amdsmi_status_t amdsmi_get_processor_handle_from_bdf(amdsmi_bdf_t bdf, amdsmi_processor_handle *processorHandle) {
  if (!processorHandle) return AMDSMI_STATUS_INVAL;
  for (uint32_t i = 0; i < gemstone::deviceCount(); ++i) {
    const auto addr = gemstone::devicePciAddress(i);
    if (addr.domain == bdf.bdf.domain_number && addr.bus == bdf.bdf.bus_number && addr.device == bdf.bdf.device_number
        && addr.function == bdf.bdf.function_number) {
      *processorHandle = reinterpret_cast<amdsmi_processor_handle>(static_cast<uintptr_t>(i + 1));
      return AMDSMI_STATUS_SUCCESS;
    }
  }
  return AMDSMI_STATUS_NOT_FOUND;
}

amdsmi_status_t amdsmi_get_processor_type(amdsmi_processor_handle processorHandle, processor_type_t *processorType) {
  if (!processorType || !validHandle(processorHandle)) return AMDSMI_STATUS_INVAL;
  *processorType = AMDSMI_PROCESSOR_TYPE_AMD_GPU;
  return AMDSMI_STATUS_SUCCESS;
}

amdsmi_status_t amdsmi_get_gpu_device_bdf(amdsmi_processor_handle processorHandle, amdsmi_bdf_t *bdf) {
  if (!bdf || !validHandle(processorHandle)) return AMDSMI_STATUS_INVAL;
  const uint32_t ordinal = toOrdinal(processorHandle);
  const auto addr = gemstone::devicePciAddress(ordinal);
  std::memset(bdf, 0, sizeof(*bdf));
  bdf->bdf.function_number = addr.function;
  bdf->bdf.device_number = addr.device;
  bdf->bdf.bus_number = addr.bus;
  bdf->bdf.domain_number = addr.domain;
  return AMDSMI_STATUS_SUCCESS;
}

amdsmi_status_t amdsmi_get_gpu_bdf_id(amdsmi_processor_handle processorHandle, uint64_t *bdfid) {
  if (!bdfid || !validHandle(processorHandle)) return AMDSMI_STATUS_INVAL;
  const uint32_t ordinal = toOrdinal(processorHandle);
  *bdfid = gemstone::devicePciAddress(ordinal).smiBdfid();
  return AMDSMI_STATUS_SUCCESS;
}

amdsmi_status_t amdsmi_get_gpu_device_uuid(amdsmi_processor_handle processorHandle, unsigned int *uuidLength, char *uuid) {
  if (!uuidLength || !validHandle(processorHandle)) return AMDSMI_STATUS_INVAL;
  const uint32_t ordinal = toOrdinal(processorHandle);
  const auto text = gemstone::deviceUuidText(ordinal);
  const auto len = static_cast<unsigned int>(text.size());
  if (!uuid) {
    *uuidLength = len + 1U;
    return AMDSMI_STATUS_SUCCESS;
  }
  if (*uuidLength < len + 1U) return AMDSMI_STATUS_INSUFFICIENT_SIZE;
  std::memcpy(uuid, text.c_str(), len + 1U);
  *uuidLength = len + 1U;
  return AMDSMI_STATUS_SUCCESS;
}

amdsmi_status_t amdsmi_get_gpu_kfd_info(amdsmi_processor_handle processorHandle, amdsmi_kfd_info_t *info) {
  if (!info || !validHandle(processorHandle)) return AMDSMI_STATUS_INVAL;
  const uint32_t ordinal = toOrdinal(processorHandle);
  std::memset(info, 0, sizeof(*info));
  info->kfd_id = 1000ULL + ordinal;
  info->node_id = 1U + ordinal;
  info->current_partition_id = 0;
  return AMDSMI_STATUS_SUCCESS;
}

amdsmi_status_t amdsmi_get_gpu_asic_info(amdsmi_processor_handle processorHandle, amdsmi_asic_info_t *info) {
  if (!info || !validHandle(processorHandle)) return AMDSMI_STATUS_INVAL;
  const auto model = gemstone::amd_device::model();
  const auto target = gemstone::amd_device::targetArch();
  const auto name = gemstone::amd_device::name(target);
  const auto device = gemstone::amd_device::preset();
  const gemstone::PciIdentity *pci = device && device->pci ? &*device->pci : nullptr;
  const uint32_t ordinal = toOrdinal(processorHandle);
  std::memset(info, 0, sizeof(*info));
  std::snprintf(info->market_name, sizeof(info->market_name), "%s", name.c_str());
  info->vendor_id = gemstone::amd_device::vendorId();
  std::snprintf(info->vendor_name, sizeof(info->vendor_name), "%s", std::string(gemstone::amd_device::vendorName()).c_str());
  info->subvendor_id = pci && pci->subsystemVendorId ? *pci->subsystemVendorId : std::numeric_limits<uint32_t>::max();
  info->device_id = pci ? pci->deviceId : std::numeric_limits<uint64_t>::max();
  info->rev_id = pci && pci->revision ? *pci->revision : std::numeric_limits<uint16_t>::max();
  std::snprintf(info->asic_serial, sizeof(info->asic_serial), "0x%016llx",
                static_cast<unsigned long long>(gemstone::deviceUniqueId(ordinal)));
  info->oam_id = std::numeric_limits<uint32_t>::max();
  info->num_of_compute_units = model.computeUnits;
  info->target_graphics_version = gemstone::graphicsVersion(target);
  info->subsystem_id = pci && pci->subsystemId ? *pci->subsystemId : std::numeric_limits<uint32_t>::max();
  return AMDSMI_STATUS_SUCCESS;
}

amdsmi_status_t amdsmi_get_gpu_board_info(amdsmi_processor_handle processorHandle, amdsmi_board_info_t *info) {
  if (!info || !validHandle(processorHandle)) return AMDSMI_STATUS_INVAL;
  std::memset(info, 0, sizeof(*info));
  std::snprintf(info->product_name, sizeof(info->product_name), "%s", gemstone::amd_device::name().c_str());
  std::snprintf(info->manufacturer_name, sizeof(info->manufacturer_name), "%s", std::string(gemstone::amd_device::vendorName()).c_str());
  return AMDSMI_STATUS_SUCCESS;
}

amdsmi_status_t amdsmi_get_gpu_vram_info(amdsmi_processor_handle processorHandle, amdsmi_vram_info_t *info) {
  if (!info || !validHandle(processorHandle)) return AMDSMI_STATUS_INVAL;
  const auto model = gemstone::amd_device::model();
  const auto device = gemstone::amd_device::preset();
  const auto vram = device ? device->vram : std::nullopt;
  std::memset(info, 0, sizeof(*info));
  info->vram_type = vram && vram->kind ? vramType(*vram->kind) : AMDSMI_VRAM_TYPE_UNKNOWN;
  std::snprintf(info->vram_vendor, sizeof(info->vram_vendor), "%s", vram && vram->vendor ? std::string(*vram->vendor).c_str() : "UNKNOWN");
  info->vram_size = static_cast<uint64_t>(model.globalMemoryBytes / (1024ULL * 1024ULL));
  info->vram_bit_width = static_cast<uint32_t>(model.busWidthBits);
  info->vram_max_bandwidth = 0;
  return AMDSMI_STATUS_SUCCESS;
}

amdsmi_status_t amdsmi_get_gpu_vram_usage(amdsmi_processor_handle processorHandle, amdsmi_vram_usage_t *vramUsage) {
  if (!vramUsage || !validHandle(processorHandle)) return AMDSMI_STATUS_INVAL;
  const auto model = gemstone::amd_device::model();
  std::memset(vramUsage, 0, sizeof(*vramUsage));
  vramUsage->vram_total = static_cast<uint32_t>(model.globalMemoryBytes / (1024ULL * 1024ULL));
  vramUsage->vram_used = mebibytes(gemstone::session_memory::deviceUsed(toOrdinal(processorHandle), model.globalMemoryBytes));
  return AMDSMI_STATUS_SUCCESS;
}

amdsmi_status_t amdsmi_get_gpu_memory_total(amdsmi_processor_handle processorHandle, amdsmi_memory_type_t memType, uint64_t *total) {
  if (!total || !validHandle(processorHandle)) return AMDSMI_STATUS_INVAL;
  const auto model = gemstone::amd_device::model();
  if (memType == AMDSMI_MEM_TYPE_VRAM) {
    *total = static_cast<uint64_t>(model.globalMemoryBytes);
    return AMDSMI_STATUS_SUCCESS;
  }
  if (memType == AMDSMI_MEM_TYPE_VIS_VRAM) {
    *total = visibleVramBytes(model.globalMemoryBytes);
    return AMDSMI_STATUS_SUCCESS;
  }
  if (memType == AMDSMI_MEM_TYPE_GTT) {
    *total = static_cast<uint64_t>(model.globalMemoryBytes);
    return AMDSMI_STATUS_SUCCESS;
  }
  return AMDSMI_STATUS_NOT_SUPPORTED;
}

amdsmi_status_t amdsmi_get_gpu_memory_usage(amdsmi_processor_handle processorHandle, amdsmi_memory_type_t memType, uint64_t *used) {
  if (!used || !validHandle(processorHandle)) return AMDSMI_STATUS_INVAL;
  const auto total = static_cast<uint64_t>(gemstone::amd_device::model().globalMemoryBytes);
  if (memType == AMDSMI_MEM_TYPE_VRAM || memType == AMDSMI_MEM_TYPE_VIS_VRAM) {
    const auto capacity = memType == AMDSMI_MEM_TYPE_VRAM ? total : visibleVramBytes(total);
    *used = gemstone::session_memory::deviceUsed(toOrdinal(processorHandle), capacity);
    return AMDSMI_STATUS_SUCCESS;
  }
  if (memType == AMDSMI_MEM_TYPE_GTT) {
    *used = 0;
    return AMDSMI_STATUS_SUCCESS;
  }
  return AMDSMI_STATUS_NOT_SUPPORTED;
}

amdsmi_status_t amdsmi_get_gpu_busy_percent(amdsmi_processor_handle processorHandle, uint32_t *busyPercent) {
  if (!busyPercent || !validHandle(processorHandle)) return AMDSMI_STATUS_INVAL;
  *busyPercent = 0;
  return AMDSMI_STATUS_SUCCESS;
}

amdsmi_status_t amdsmi_get_clock_info(amdsmi_processor_handle processorHandle, amdsmi_clk_type_t clkType, amdsmi_clk_info_t *info) {
  if (!info || !validHandle(processorHandle)) return AMDSMI_STATUS_INVAL;
  const auto model = gemstone::amd_device::model();
  std::memset(info, 0, sizeof(*info));
  if (clkType == AMDSMI_CLK_TYPE_SYS) {
    info->clk = model.clockMHz;
    info->max_clk = model.clockMHz;
    return AMDSMI_STATUS_SUCCESS;
  }
  if (clkType == AMDSMI_CLK_TYPE_MEM) {
    info->clk = model.memoryClockMHz;
    info->max_clk = model.memoryClockMHz;
    return AMDSMI_STATUS_SUCCESS;
  }
  return AMDSMI_STATUS_NOT_SUPPORTED;
}

amdsmi_status_t amdsmi_get_lib_version(amdsmi_version_t *version) {
  if (!version) return AMDSMI_STATUS_INVAL;
  version->major = 26;
  version->minor = 2;
  version->release = 0;
  version->build = "gemstone";
  return AMDSMI_STATUS_SUCCESS;
}

amdsmi_status_t amdsmi_status_code_to_string(amdsmi_status_t status, const char **statusString) {
  if (!statusString) return AMDSMI_STATUS_INVAL;
  switch (status) {
    case AMDSMI_STATUS_SUCCESS: *statusString = "AMDSMI_STATUS_SUCCESS"; return AMDSMI_STATUS_SUCCESS;
    case AMDSMI_STATUS_INVAL: *statusString = "AMDSMI_STATUS_INVAL"; return AMDSMI_STATUS_SUCCESS;
    case AMDSMI_STATUS_NOT_SUPPORTED: *statusString = "AMDSMI_STATUS_NOT_SUPPORTED"; return AMDSMI_STATUS_SUCCESS;
    case AMDSMI_STATUS_NOT_FOUND: *statusString = "AMDSMI_STATUS_NOT_FOUND"; return AMDSMI_STATUS_SUCCESS;
    case AMDSMI_STATUS_INSUFFICIENT_SIZE: *statusString = "AMDSMI_STATUS_INSUFFICIENT_SIZE"; return AMDSMI_STATUS_SUCCESS;
    default: *statusString = "AMDSMI_STATUS_UNKNOWN_ERROR"; return AMDSMI_STATUS_SUCCESS;
  }
}

amdsmi_status_t amdsmi_get_gpu_compute_process_info(amdsmi_process_info_t *procs, uint32_t *numAllocated) {
  if (!numAllocated) return AMDSMI_STATUS_INVAL;
  std::vector<amdsmi_process_info_t> processes;
  for (const auto &[pid, used] : gemstone::session_memory::snapshot()) {
    uint64_t held = 0;
    for (uint32_t device = 0; device < gemstone::deviceCount(); ++device)
      held += used[device];
    if (held != 0)
      processes.push_back(
          {.process_id = pid, .vram_usage = mebibytes(held), .sdma_usage = 0, .cu_occupancy = std::numeric_limits<uint32_t>::max()});
  }
  const auto written = procs ? std::min<size_t>(*numAllocated, processes.size()) : processes.size();
  if (procs) std::copy_n(processes.begin(), written, procs);
  *numAllocated = static_cast<uint32_t>(written);
  return AMDSMI_STATUS_SUCCESS;
}

amdsmi_status_t amdsmi_get_gpu_process_list(amdsmi_processor_handle processorHandle, uint32_t *numProcess, amdsmi_proc_info_t *procList) {
  if (!numProcess || !validHandle(processorHandle)) return AMDSMI_STATUS_INVAL;
  const auto processes = gemstone::session_memory::deviceProcesses(toOrdinal(processorHandle));
  const auto capacity = *numProcess;
  if (capacity != 0 && !procList) return AMDSMI_STATUS_INVAL;
  *numProcess = static_cast<uint32_t>(processes.size());
  if (capacity == 0) return AMDSMI_STATUS_SUCCESS;
  for (size_t index = 0; index < std::min<size_t>(capacity, processes.size()); ++index) {
    auto &info = procList[index];
    info = {};
    const auto program = gemstone::session_memory::processName(processes[index].pid);
    if (program) std::snprintf(info.name, sizeof(info.name), "%s", program->c_str());
    info.pid = processes[index].pid;
    info.mem = processes[index].bytes;
    info.memory_usage.vram_mem = processes[index].bytes;
    info.cu_occupancy = std::numeric_limits<uint32_t>::max();
  }
  return capacity < processes.size() ? AMDSMI_STATUS_OUT_OF_RESOURCES : AMDSMI_STATUS_SUCCESS;
}

amdsmi_status_t amdsmi_get_gpu_driver_info(amdsmi_processor_handle processorHandle, amdsmi_driver_info_t *info) {
  if (!info || !validHandle(processorHandle)) return AMDSMI_STATUS_INVAL;
  std::memset(info, 0, sizeof(*info));
  std::snprintf(info->driver_name, sizeof(info->driver_name), "amdgpu");
  std::snprintf(info->driver_version, sizeof(info->driver_version), "gemstone");
  return AMDSMI_STATUS_SUCCESS;
}

amdsmi_status_t amdsmi_get_gpu_vbios_info(amdsmi_processor_handle processorHandle, amdsmi_vbios_info_t *info) {
  if (!info || !validHandle(processorHandle)) return AMDSMI_STATUS_INVAL;
  const auto device = gemstone::amd_device::preset();
  const auto vbios = device ? device->vbios : std::nullopt;
  if (!vbios) return AMDSMI_STATUS_NOT_SUPPORTED;
  std::memset(info, 0, sizeof(*info));
  if (vbios->name) std::snprintf(info->name, sizeof(info->name), "%s", std::string(*vbios->name).c_str());
  if (vbios->version) std::snprintf(info->version, sizeof(info->version), "%s", std::string(*vbios->version).c_str());
  if (vbios->partNumber) std::snprintf(info->part_number, sizeof(info->part_number), "%s", std::string(*vbios->partNumber).c_str());
  if (vbios->buildDate) std::snprintf(info->build_date, sizeof(info->build_date), "%s", std::string(*vbios->buildDate).c_str());
  return AMDSMI_STATUS_SUCCESS;
}

amdsmi_status_t amdsmi_get_gpu_revision(amdsmi_processor_handle processorHandle, uint16_t *revision) {
  if (!revision || !validHandle(processorHandle)) return AMDSMI_STATUS_INVAL;
  const auto device = gemstone::amd_device::preset();
  if (!device || !device->pci || !device->pci->revision) return AMDSMI_STATUS_NOT_SUPPORTED;
  *revision = *device->pci->revision;
  return AMDSMI_STATUS_SUCCESS;
}

amdsmi_status_t amdsmi_get_gpu_subsystem_id(amdsmi_processor_handle processorHandle, uint16_t *id) {
  if (!id || !validHandle(processorHandle)) return AMDSMI_STATUS_INVAL;
  const auto device = gemstone::amd_device::preset();
  if (!device || !device->pci || !device->pci->subsystemId) return AMDSMI_STATUS_NOT_SUPPORTED;
  *id = *device->pci->subsystemId;
  return AMDSMI_STATUS_SUCCESS;
}

amdsmi_status_t amdsmi_get_gpu_pci_bandwidth(amdsmi_processor_handle processorHandle, amdsmi_pcie_bandwidth_t *bandwidth) {
  if (!validHandle(processorHandle)) return AMDSMI_STATUS_INVAL;
  const auto device = gemstone::amd_device::preset();
  if (!device || !device->pcie) return AMDSMI_STATUS_NOT_SUPPORTED;
  if (!bandwidth) return AMDSMI_STATUS_INVAL;
  bandwidth->transfer_rate.num_supported = 1;
  bandwidth->transfer_rate.current = 0;
  bandwidth->transfer_rate.frequency[0] = static_cast<uint64_t>(gemstone::pcieSpeedMTs(device->pcie->generation)) * 1000000ULL;
  bandwidth->lanes[0] = static_cast<uint32_t>(device->pcie->width);
  return AMDSMI_STATUS_SUCCESS;
}

amdsmi_status_t amdsmi_get_pcie_info(amdsmi_processor_handle processorHandle, amdsmi_pcie_info_t *info) {
  if (!info || !validHandle(processorHandle)) return AMDSMI_STATUS_INVAL;
  const auto device = gemstone::amd_device::preset();
  if (!device || !device->pcie) return AMDSMI_STATUS_NOT_SUPPORTED;
  const uint32_t speed = gemstone::pcieSpeedMTs(device->pcie->generation);
  std::memset(info, 0, sizeof(*info));
  info->pcie_static.max_pcie_width = static_cast<uint16_t>(device->pcie->width);
  info->pcie_static.max_pcie_speed = speed;
  info->pcie_static.pcie_interface_version = static_cast<uint32_t>(device->pcie->generation);
  info->pcie_static.max_pcie_interface_version = static_cast<uint32_t>(device->pcie->generation);
  info->pcie_static.slot_type = AMDSMI_CARD_FORM_FACTOR_PCIE;
  info->pcie_metric.pcie_width = static_cast<uint16_t>(device->pcie->width);
  info->pcie_metric.pcie_speed = speed;
  info->pcie_metric.pcie_bandwidth = 0;
  return AMDSMI_STATUS_SUCCESS;
}

amdsmi_status_t amdsmi_get_power_info(amdsmi_processor_handle processorHandle, amdsmi_power_info_t * /*info*/) {
  if (!validHandle(processorHandle)) return AMDSMI_STATUS_INVAL;
  return AMDSMI_STATUS_NOT_SUPPORTED;
}

amdsmi_status_t amdsmi_get_temp_metric(amdsmi_processor_handle processorHandle, amdsmi_temperature_type_t /*type*/,
                                       amdsmi_temperature_metric_t /*metric*/, int64_t * /*temperature*/) {
  if (!validHandle(processorHandle)) return AMDSMI_STATUS_INVAL;
  return AMDSMI_STATUS_NOT_SUPPORTED;
}

GEMSTONE_PUBLIC_API void amdsmi_free_name_value_pairs(void * /*ptr*/) {}

} // extern "C"
