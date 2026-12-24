#include <algorithm>
#include <cstdint>
#include <cstdio>
#include <cstring>
#include <limits>
#include <optional>
#include <string_view>
#include <vector>

#include "gemstone_rocm_smi_api.h"
#include <gemstone/amd_device.hpp>
#include <gemstone/devices.hpp>
#include <gemstone/session_memory.hpp>
#include <gemstone_device_presets.hpp>

#include <rocm_smi/rocm_smi.h>

namespace {

bool validOrdinal(uint32_t ordinal) noexcept { return ordinal < gemstone::deviceCount(); }

uint64_t visibleVramBytes(uint64_t total) noexcept { return std::min<uint64_t>(total, 256ULL * 1024ULL * 1024ULL); }

rsmi_process_info_t processInfo(uint32_t pid, uint64_t vram) noexcept {
  return {.process_id = pid, .pasid = 0, .vram_usage = vram, .sdma_usage = 0, .cu_occupancy = std::numeric_limits<uint32_t>::max()};
}

uint64_t heldBytes(const gemstone::session_memory::Usage &used) noexcept {
  uint64_t total = 0;
  for (uint32_t device = 0; device < gemstone::deviceCount(); ++device)
    total += used[device];
  return total;
}

std::vector<rsmi_process_info_t> computeProcesses() {
  std::vector<rsmi_process_info_t> processes;
  for (const auto &[pid, used] : gemstone::session_memory::snapshot())
    if (const auto held = heldBytes(used); held != 0) processes.push_back(processInfo(pid, held));
  return processes;
}

template <class T> rsmi_status_t copyOut(const std::vector<T> &values, T *destination, uint32_t *count) {
  if (!destination) {
    *count = static_cast<uint32_t>(values.size());
    return RSMI_STATUS_SUCCESS;
  }
  const auto written = std::min<size_t>(*count, values.size());
  std::copy_n(values.begin(), written, destination);
  *count = static_cast<uint32_t>(written);
  return written < values.size() ? RSMI_STATUS_INSUFFICIENT_SIZE : RSMI_STATUS_SUCCESS;
}

std::optional<gemstone::PciIdentity> pciIdentity() {
  const auto device = gemstone::amd_device::preset();
  return device ? device->pci : std::nullopt;
}

std::optional<gemstone::PcieLink> pcieLink() {
  const auto device = gemstone::amd_device::preset();
  return device ? device->pcie : std::nullopt;
}

std::optional<gemstone::VbiosIdentity> vbiosIdentity() {
  const auto device = gemstone::amd_device::preset();
  return device ? device->vbios : std::nullopt;
}

rsmi_status_t copyString(char *destination, size_t length, std::string_view source) noexcept {
  if (!destination || length == 0) return RSMI_STATUS_INVALID_ARGS;
  if (length <= source.size()) return RSMI_STATUS_INSUFFICIENT_SIZE;
  std::memcpy(destination, source.data(), source.size());
  destination[source.size()] = '\0';
  return RSMI_STATUS_SUCCESS;
}

} // namespace

extern "C" {

rsmi_status_t rsmi_init(uint64_t /*flags*/) { return RSMI_STATUS_SUCCESS; }

rsmi_status_t rsmi_shut_down() { return RSMI_STATUS_SUCCESS; }

rsmi_status_t rsmi_num_monitor_devices(uint32_t *numDevices) {
  if (!numDevices) return RSMI_STATUS_INVALID_ARGS;
  *numDevices = gemstone::deviceCount();
  return RSMI_STATUS_SUCCESS;
}

rsmi_status_t rsmi_dev_id_get(uint32_t dvInd, uint16_t *id) {
  const auto pci = pciIdentity();
  if (!id) return pci ? RSMI_STATUS_INVALID_ARGS : RSMI_STATUS_NOT_SUPPORTED;
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  if (!pci) return RSMI_STATUS_NOT_SUPPORTED;
  *id = pci->deviceId;
  return RSMI_STATUS_SUCCESS;
}

rsmi_status_t rsmi_dev_sku_get(uint32_t dvInd, uint16_t *sku) {
  if (!sku) return RSMI_STATUS_INVALID_ARGS;
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  return RSMI_STATUS_NOT_SUPPORTED;
}

rsmi_status_t rsmi_dev_vendor_id_get(uint32_t dvInd, uint16_t *id) {
  if (!id) return RSMI_STATUS_INVALID_ARGS;
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  *id = gemstone::amd_device::vendorId();
  return RSMI_STATUS_SUCCESS;
}

rsmi_status_t rsmi_dev_subsystem_id_get(uint32_t dvInd, uint16_t *id) {
  const auto pci = pciIdentity();
  const bool hasSubsystem = pci && pci->subsystemId;
  if (!id) return hasSubsystem ? RSMI_STATUS_INVALID_ARGS : RSMI_STATUS_NOT_SUPPORTED;
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  if (!hasSubsystem) return RSMI_STATUS_NOT_SUPPORTED;
  *id = *pci->subsystemId;
  return RSMI_STATUS_SUCCESS;
}

rsmi_status_t rsmi_dev_subsystem_vendor_id_get(uint32_t dvInd, uint16_t *id) {
  const auto pci = pciIdentity();
  const bool hasSubvendor = pci && pci->subsystemVendorId;
  if (!id) return hasSubvendor ? RSMI_STATUS_INVALID_ARGS : RSMI_STATUS_NOT_SUPPORTED;
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  if (!hasSubvendor) return RSMI_STATUS_NOT_SUPPORTED;
  *id = *pci->subsystemVendorId;
  return RSMI_STATUS_SUCCESS;
}

rsmi_status_t rsmi_dev_vendor_name_get(uint32_t dvInd, char *name, size_t len) {
  if (!name || len == 0) return RSMI_STATUS_INVALID_ARGS;
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  return copyString(name, len, gemstone::amd_device::vendorName());
}

rsmi_status_t rsmi_dev_subsystem_name_get(uint32_t dvInd, char * /*name*/, size_t /*len*/) {
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  return RSMI_STATUS_NOT_SUPPORTED;
}

rsmi_status_t rsmi_dev_name_get(uint32_t dvInd, char *name, size_t len) {
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  return copyString(name, len, gemstone::amd_device::name());
}

rsmi_status_t rsmi_dev_brand_get(uint32_t dvInd, char *brand, uint32_t len) {
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  return copyString(brand, len, "AMD");
}

rsmi_status_t rsmi_dev_market_name_get(uint32_t dvInd, char *name, uint32_t len) {
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  return copyString(name, len, gemstone::amd_device::name());
}

rsmi_status_t rsmi_dev_pci_id_get(uint32_t dvInd, uint64_t *bdfid) {
  if (!bdfid) return RSMI_STATUS_INVALID_ARGS;
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  *bdfid = gemstone::devicePciAddress(dvInd).smiBdfid();
  return RSMI_STATUS_SUCCESS;
}

rsmi_status_t rsmi_dev_pci_bandwidth_get(uint32_t dvInd, rsmi_pcie_bandwidth_t *bandwidth) {
  const auto link = pcieLink();
  if (!bandwidth) return link ? RSMI_STATUS_INVALID_ARGS : RSMI_STATUS_NOT_SUPPORTED;
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  if (!link) return RSMI_STATUS_NOT_SUPPORTED;
  bandwidth->transfer_rate.num_supported = 1;
  bandwidth->transfer_rate.current = 0;
  bandwidth->transfer_rate.frequency[0] = static_cast<uint64_t>(gemstone::pcieSpeedMTs(link->generation)) * 1000000ULL;
  bandwidth->lanes[0] = static_cast<uint32_t>(link->width);
  return RSMI_STATUS_SUCCESS;
}

rsmi_status_t rsmi_dev_unique_id_get(uint32_t dvInd, uint64_t *id) {
  if (!id) return RSMI_STATUS_INVALID_ARGS;
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  *id = gemstone::deviceUniqueId(dvInd);
  return RSMI_STATUS_SUCCESS;
}

rsmi_status_t rsmi_dev_guid_get(uint32_t dvInd, uint64_t *guid) {
  if (!guid) return RSMI_STATUS_INVALID_ARGS;
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  *guid = 1000ULL + dvInd;
  return RSMI_STATUS_SUCCESS;
}

rsmi_status_t rsmi_dev_node_id_get(uint32_t dvInd, uint32_t *nodeId) {
  if (!nodeId) return RSMI_STATUS_INVALID_ARGS;
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  *nodeId = 1U + dvInd;
  return RSMI_STATUS_SUCCESS;
}

rsmi_status_t rsmi_dev_partition_id_get(uint32_t dvInd, uint32_t *partitionId) {
  if (!partitionId) return RSMI_STATUS_INVALID_ARGS;
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  *partitionId = 0;
  return RSMI_STATUS_SUCCESS;
}

rsmi_status_t rsmi_dev_target_graphics_version_get(uint32_t dvInd, uint64_t *targetVersion) {
  if (!targetVersion) return RSMI_STATUS_INVALID_ARGS;
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  *targetVersion = gemstone::graphicsVersion(gemstone::amd_device::targetArch());
  return RSMI_STATUS_SUCCESS;
}

rsmi_status_t rsmi_dev_drm_render_minor_get(uint32_t dvInd, uint32_t *minor) {
  if (!minor) return RSMI_STATUS_INVALID_ARGS;
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  *minor = 128U + dvInd;
  return RSMI_STATUS_SUCCESS;
}

rsmi_status_t rsmi_dev_revision_get(uint32_t dvInd, uint16_t *revision) {
  const auto pci = pciIdentity();
  const bool hasRevision = pci && pci->revision;
  if (!revision) return hasRevision ? RSMI_STATUS_INVALID_ARGS : RSMI_STATUS_NOT_SUPPORTED;
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  if (!hasRevision) return RSMI_STATUS_NOT_SUPPORTED;
  *revision = *pci->revision;
  return RSMI_STATUS_SUCCESS;
}

rsmi_status_t rsmi_dev_vbios_version_get(uint32_t dvInd, char *vbios, uint32_t len) {
  const auto identity = vbiosIdentity();
  const auto version = identity ? identity->version : std::nullopt;
  if (!vbios || len == 0) return version ? RSMI_STATUS_INVALID_ARGS : RSMI_STATUS_NOT_SUPPORTED;
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  if (!version) return RSMI_STATUS_NOT_SUPPORTED;
  return copyString(vbios, len, *version);
}

rsmi_status_t rsmi_dev_memory_total_get(uint32_t dvInd, rsmi_memory_type_t memType, uint64_t *total) {
  if (!total) return RSMI_STATUS_INVALID_ARGS;
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  const auto model = gemstone::amd_device::model();
  if (memType == RSMI_MEM_TYPE_VRAM) {
    *total = static_cast<uint64_t>(model.globalMemoryBytes);
    return RSMI_STATUS_SUCCESS;
  }
  if (memType == RSMI_MEM_TYPE_VIS_VRAM) {
    *total = visibleVramBytes(model.globalMemoryBytes);
    return RSMI_STATUS_SUCCESS;
  }
  if (memType == RSMI_MEM_TYPE_GTT) {
    *total = static_cast<uint64_t>(model.globalMemoryBytes);
    return RSMI_STATUS_SUCCESS;
  }
  return RSMI_STATUS_NOT_SUPPORTED;
}

rsmi_status_t rsmi_dev_memory_usage_get(uint32_t dvInd, rsmi_memory_type_t memType, uint64_t *used) {
  if (!used) return RSMI_STATUS_INVALID_ARGS;
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  const auto total = static_cast<uint64_t>(gemstone::amd_device::model().globalMemoryBytes);
  if (memType == RSMI_MEM_TYPE_VRAM || memType == RSMI_MEM_TYPE_VIS_VRAM) {
    const auto capacity = memType == RSMI_MEM_TYPE_VRAM ? total : visibleVramBytes(total);
    *used = gemstone::session_memory::deviceUsed(dvInd, capacity);
    return RSMI_STATUS_SUCCESS;
  }
  if (memType == RSMI_MEM_TYPE_GTT) {
    *used = 0;
    return RSMI_STATUS_SUCCESS;
  }
  return RSMI_STATUS_NOT_SUPPORTED;
}

rsmi_status_t rsmi_dev_memory_busy_percent_get(uint32_t dvInd, uint32_t *busyPercent) {
  if (!busyPercent) return RSMI_STATUS_INVALID_ARGS;
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  *busyPercent = 0;
  return RSMI_STATUS_SUCCESS;
}

rsmi_status_t rsmi_dev_busy_percent_get(uint32_t dvInd, uint32_t *busyPercent) {
  if (!busyPercent) return RSMI_STATUS_INVALID_ARGS;
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  *busyPercent = 0;
  return RSMI_STATUS_SUCCESS;
}

rsmi_status_t rsmi_dev_gpu_clk_freq_get(uint32_t dvInd, rsmi_clk_type_t clkType, rsmi_frequencies_t *f) {
  if (!f) return RSMI_STATUS_INVALID_ARGS;
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  const auto model = gemstone::amd_device::model();
  f->num_supported = 1;
  f->current = 0;
  if (clkType == RSMI_CLK_TYPE_SYS) {
    f->frequency[0] = static_cast<uint64_t>(model.clockMHz) * 1000000ULL;
    return RSMI_STATUS_SUCCESS;
  }
  if (clkType == RSMI_CLK_TYPE_MEM) {
    f->frequency[0] = static_cast<uint64_t>(model.memoryClockMHz) * 1000000ULL;
    return RSMI_STATUS_SUCCESS;
  }
  return RSMI_STATUS_NOT_SUPPORTED;
}

rsmi_status_t rsmi_compute_process_info_get(rsmi_process_info_t *procs, uint32_t *numAllocated) {
  if (!numAllocated) return RSMI_STATUS_INVALID_ARGS;
  return copyOut(computeProcesses(), procs, numAllocated);
}

rsmi_status_t rsmi_compute_process_gpus_get(uint32_t pid, uint32_t *deviceIndices, uint32_t *numDevices) {
  if (!numDevices) return RSMI_STATUS_INVALID_ARGS;
  const auto processes = gemstone::session_memory::snapshot();
  const auto found = processes.find(pid);
  std::vector<uint32_t> devices;
  for (uint32_t device = 0; found != processes.end() && device < gemstone::deviceCount(); ++device)
    if (found->second[device] != 0) devices.push_back(device);
  if (devices.empty()) return RSMI_STATUS_NOT_FOUND;
  return copyOut(devices, deviceIndices, numDevices);
}

rsmi_status_t rsmi_compute_process_info_by_device_get(uint32_t pid, uint32_t dvInd, rsmi_process_info_t *proc) {
  if (!proc) return RSMI_STATUS_INVALID_ARGS;
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  const auto processes = gemstone::session_memory::snapshot();
  const auto found = processes.find(pid);
  if (found == processes.end() || found->second[dvInd] == 0) return RSMI_STATUS_NOT_FOUND;
  *proc = processInfo(pid, found->second[dvInd]);
  return RSMI_STATUS_SUCCESS;
}

rsmi_status_t rsmi_compute_process_info_by_pid_get(uint32_t pid, rsmi_process_info_t *proc) {
  if (!proc) return RSMI_STATUS_INVALID_ARGS;
  const auto processes = gemstone::session_memory::snapshot();
  const auto found = processes.find(pid);
  const auto held = found == processes.end() ? 0 : heldBytes(found->second);
  if (held == 0) return RSMI_STATUS_NOT_FOUND;
  *proc = processInfo(pid, held);
  return RSMI_STATUS_SUCCESS;
}

rsmi_status_t rsmi_dev_power_get(uint32_t dvInd, uint64_t * /*power*/, RSMI_POWER_TYPE * /*type*/) {
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  return RSMI_STATUS_NOT_SUPPORTED;
}

rsmi_status_t rsmi_dev_temp_metric_get(uint32_t dvInd, uint32_t /*sensor_type*/, rsmi_temperature_metric_t /*metric*/,
                                       int64_t * /*temperature*/) {
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  return RSMI_STATUS_NOT_SUPPORTED;
}

rsmi_status_t rsmi_dev_volt_metric_get(uint32_t dvInd, rsmi_voltage_type_t /*sensor_type*/, rsmi_voltage_metric_t /*metric*/,
                                       int64_t * /*voltage*/) {
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  return RSMI_STATUS_NOT_SUPPORTED;
}

rsmi_status_t rsmi_dev_fan_speed_get(uint32_t dvInd, uint32_t /*sensor_idx*/, int64_t * /*speed*/) {
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  return RSMI_STATUS_NOT_SUPPORTED;
}

rsmi_status_t rsmi_dev_xgmi_error_status(uint32_t dvInd, rsmi_xgmi_status_t * /*status*/) {
  if (!validOrdinal(dvInd)) return RSMI_STATUS_INPUT_OUT_OF_BOUNDS;
  return RSMI_STATUS_NOT_SUPPORTED;
}

rsmi_status_t rsmi_version_get(rsmi_version_t *version) {
  if (!version) return RSMI_STATUS_INVALID_ARGS;
  version->major = 7;
  version->minor = 8;
  version->patch = 0;
  version->build = "gemstone";
  return RSMI_STATUS_SUCCESS;
}

rsmi_status_t rsmi_version_str_get(rsmi_sw_component_t /*component*/, char *versionStr, uint32_t len) {
  return copyString(versionStr, len, "7.1.1");
}

rsmi_status_t rsmi_status_string(rsmi_status_t status, const char **statusString) {
  if (!statusString) return RSMI_STATUS_INVALID_ARGS;
  switch (status) {
    case RSMI_STATUS_SUCCESS: *statusString = "RSMI_STATUS_SUCCESS"; return RSMI_STATUS_SUCCESS;
    case RSMI_STATUS_INVALID_ARGS: *statusString = "RSMI_STATUS_INVALID_ARGS"; return RSMI_STATUS_SUCCESS;
    case RSMI_STATUS_NOT_SUPPORTED: *statusString = "RSMI_STATUS_NOT_SUPPORTED"; return RSMI_STATUS_SUCCESS;
    case RSMI_STATUS_INPUT_OUT_OF_BOUNDS: *statusString = "RSMI_STATUS_INPUT_OUT_OF_BOUNDS"; return RSMI_STATUS_SUCCESS;
    case RSMI_STATUS_NOT_FOUND: *statusString = "RSMI_STATUS_NOT_FOUND"; return RSMI_STATUS_SUCCESS;
    case RSMI_STATUS_INSUFFICIENT_SIZE: *statusString = "RSMI_STATUS_INSUFFICIENT_SIZE"; return RSMI_STATUS_SUCCESS;
    default: *statusString = "RSMI_STATUS_UNKNOWN_ERROR"; return RSMI_STATUS_SUCCESS;
  }
}

} // extern "C"
