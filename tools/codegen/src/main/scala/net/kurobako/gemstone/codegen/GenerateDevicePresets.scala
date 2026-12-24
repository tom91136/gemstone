package net.kurobako.gemstone.codegen

import java.nio.file.Path
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.profile.DevicePreset
import net.kurobako.gemstone.profile.PciIdentity
import net.kurobako.gemstone.profile.PcieLink
import net.kurobako.gemstone.profile.VbiosIdentity
import net.kurobako.gemstone.profile.VramIdentity

/** Renders the device presets for the native runtimes to report. */
object GenerateDevicePresets {

  private val EmulatedPciDomain = 0x7777

  private def hex16(value: Int): String = f"0x$value%04x"

  private def optional[A](value: Option[A])(render: A => String): String = value.fold("std::nullopt")(render)

  private def text(value: String): String = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

  private def pci(identity: Option[PciIdentity]): String =
    identity.fold("std::nullopt") { value =>
      s"{{${hex16(value.vendorId.value)}, ${text(value.vendorName.value)}, ${hex16(value.deviceId.value)}, " +
        s"${optional(value.subsystemVendorId)(id => hex16(id.value))}, " +
        s"${optional(value.subsystemId)(id => hex16(id.value))}, " +
        s"${optional(value.revision)(revision => hex16(revision.value))}}}"
    }

  private def vram(identity: Option[VramIdentity]): String =
    identity.fold("std::nullopt")(value =>
      s"{{${optional(value.kind)(kind => text(kind.value))}, ${optional(value.vendor)(vendor => text(vendor.value))}}}"
    )

  private def pcie(link: Option[PcieLink]): String =
    link.fold("std::nullopt")(value => s"{{${value.generation.value}, ${value.width.value}}}")

  private def vbios(identity: Option[VbiosIdentity]): String =
    identity.fold("std::nullopt")(value =>
      s"{{${optional(value.name)(v => text(v.value))}, ${optional(value.version)(v => text(v.value))}, " +
        s"${optional(value.partNumber)(v => text(v.value))}, ${optional(value.buildDate)(v => text(v.value))}}}"
    )

  def render(presets: Vec[DevicePreset]): String = {
    val sorted = presets.sortBy(_.name)
    val rows   = sorted.zipWithIndex.map { (preset, index) =>
      val identity =
        if (preset.pci.isEmpty && preset.vram.isEmpty && preset.pcie.isEmpty && preset.vbios.isEmpty) ""
        else s", ${pci(preset.pci)}, ${vram(preset.vram)}, ${pcie(preset.pcie)}, ${vbios(preset.vbios)}"
      val clusters = preset.clusters.fold(if (identity.isEmpty) "" else ", {}")(_ => s", GraphicsClusters$index")
      s"""    {"${preset.name}", "${preset.target}", ${preset.multiprocessors}, ${preset.boostMhz}, ${preset.memoryBytes}, ${preset.memoryMTps}, ${preset.busWidthBits}, ${preset.l2Bytes}$clusters$identity},"""
    }
    val clusters = sorted.zipWithIndex.flatMap { (preset, index) =>
      preset.clusters.toList.map { sourced =>
        val rows = sourced.value.map(c => s"{${c.physical}, ${c.textureClusters}, ${c.mask4}, ${c.mask8}}")
        s"inline constexpr std::array<GraphicsCluster, ${rows.size}> GraphicsClusters$index{{${rows.mkString(", ")}}};"
      }
    }
    val derived    = DevicePreset.derivedClusters.value
    val partitions = DevicePreset.memoryPartitions.value
    GeneratedHeader.cpp("from the device presets") +
      s"""#pragma once
         |#include <array>
         |#include <cstdint>
         |#include <cstdio>
         |#include <optional>
         |#include <span>
         |#include <string>
         |#include <string_view>
         |
         |namespace gemstone {
         |struct GraphicsCluster {
         |  uint32_t physical;
         |  uint32_t textureClusters;
         |  uint32_t mask4;
         |  uint32_t mask8;
         |};
         |
         |inline constexpr int PairedMultiprocessorsFrom = ${DevicePreset.pairedMultiprocessorsFrom.value};
         |inline constexpr uint32_t DerivedTextureClusters = ${derived.textureClusters};
         |inline constexpr uint32_t DerivedClusterMask4 = ${derived.mask4};
         |inline constexpr uint32_t DerivedClusterMask8 = ${derived.mask8};
         |inline constexpr uint32_t TopologyQuery5 = ${DevicePreset.topologyQuery5.value};
         |
         |inline constexpr int PartitionBusBits = ${partitions.busBits};
         |inline constexpr int StackedPartitionBusBits = ${partitions.stackedBusBits};
         |inline constexpr int StackedBusBitsFrom = ${partitions.stackedFrom};
         |inline constexpr uint32_t PartitionMask2 = ${partitions.mask2};
         |inline constexpr uint32_t PartitionMask3 = ${partitions.mask3};
         |inline constexpr uint32_t PartitionMask4 = ${partitions.mask4};
         |inline constexpr uint32_t PartitionMask6 = ${partitions.mask6};
         |inline constexpr uint64_t PartitionQuery14 = ${partitions.query14};
         |inline constexpr uint32_t PartitionQuery15 = ${partitions.query15};
         |
         |struct VramIdentity {
         |  std::optional<std::string_view> kind;
         |  std::optional<std::string_view> vendor;
         |};
         |
         |struct PcieLink {
         |  int32_t generation;
         |  int32_t width;
         |};
         |
         |struct VbiosIdentity {
         |  std::optional<std::string_view> name;
         |  std::optional<std::string_view> version;
         |  std::optional<std::string_view> partNumber;
         |  std::optional<std::string_view> buildDate;
         |};
         |
         |struct PciIdentity {
         |  uint16_t vendorId;
         |  std::string_view vendorName;
         |  uint16_t deviceId;
         |  std::optional<uint16_t> subsystemVendorId;
         |  std::optional<uint16_t> subsystemId;
         |  std::optional<uint16_t> revision;
         |};
         |
         |struct DevicePreset {
         |  std::string_view name;
         |  std::string_view target;
         |  int32_t multiprocessors;
         |  int32_t boostMhz;
         |  int64_t memoryBytes;
         |  int32_t memoryMTps;
         |  int32_t busWidthBits;
         |  int32_t l2Bytes;
         |  std::span<const GraphicsCluster> graphicsClusters{};
         |  std::optional<PciIdentity> pci{};
         |  std::optional<VramIdentity> vram{};
         |  std::optional<PcieLink> pcie{};
         |  std::optional<VbiosIdentity> vbios{};
         |};
         |
         |struct PciAddress {
         |  uint32_t domain;
         |  uint32_t bus;
         |  uint32_t device;
         |  uint32_t function;
         |  constexpr uint32_t bdfid() const noexcept { return ((bus & 0xffU) << 8U) | ((device & 0x1fU) << 3U) | (function & 0x7U); }
         |  constexpr uint64_t smiBdfid() const noexcept { return (uint64_t{domain} << 32U) | bdfid(); }
         |};
         |
         |inline constexpr uint32_t EmulatedPciDomain = ${hex16(EmulatedPciDomain)};
         |
         |constexpr PciAddress devicePciAddress(uint32_t ordinal) noexcept {
         |  return {.domain = EmulatedPciDomain, .bus = ordinal, .device = 1, .function = 0};
         |}
         |
         |inline std::string devicePciBusId(uint32_t ordinal) {
         |  const auto address = devicePciAddress(ordinal);
         |  char buffer[32];
         |  std::snprintf(buffer, sizeof(buffer), "%04x:%02x:%02x.%u", address.domain, address.bus, address.device, address.function);
         |  return buffer;
         |}
         |
         |constexpr std::array<uint8_t, 16> deviceUuid(uint32_t ordinal) noexcept {
         |  std::array<uint8_t, 16> uuid{};
         |  for (size_t index = 0; index < uuid.size(); ++index)
         |    uuid[index] = static_cast<uint8_t>(0x47U + index);
         |  uuid.back() = static_cast<uint8_t>(uuid.back() + ordinal);
         |  return uuid;
         |}
         |
         |constexpr uint64_t deviceUniqueId(uint32_t ordinal) noexcept {
         |  const auto bytes = deviceUuid(ordinal);
         |  uint64_t unique = 0;
         |  for (size_t index = 8; index < 16; ++index)
         |    unique = (unique << 8U) | bytes[index];
         |  return unique;
         |}
         |
         |inline std::string deviceHsaUuid(uint32_t ordinal) {
         |  char buffer[24];
         |  std::snprintf(buffer, sizeof(buffer), "GPU-%016llx", static_cast<unsigned long long>(deviceUniqueId(ordinal)));
         |  return buffer;
         |}
         |
         |constexpr uint32_t graphicsVersion(std::string_view target) noexcept {
         |  uint32_t version = 0;
         |  bool started = false;
         |  for (const char character : target) {
         |    if (!started) {
         |      if (character < '0' || character > '9') continue;
         |      started = true;
         |    }
         |    if (character >= '0' && character <= '9') version = (version << 4U) | static_cast<uint32_t>(character - '0');
         |    else if (character >= 'a' && character <= 'f') version = (version << 4U) | static_cast<uint32_t>(character - 'a' + 10);
         |    else break;
         |  }
         |  return version;
         |}
         |
         |constexpr uint32_t pcieSpeedMTs(int32_t generation) noexcept {
         |  switch (generation) {
         |    case 1: return 2500;
         |    case 2: return 5000;
         |    case 3: return 8000;
         |    case 4: return 16000;
         |    case 5: return 32000;
         |    case 6: return 64000;
         |    default: return 0;
         |  }
         |}
         |
         |${clusters.mkString("\n")}
         |
         |inline constexpr DevicePreset devicePresets[] = {
         |${rows.mkString("\n")}
         |};
         |
         |inline std::optional<DevicePreset> devicePreset(std::string_view name) noexcept {
         |  for (const auto &preset : devicePresets) {
         |    if (preset.name == name) return preset;
         |  }
         |  return std::nullopt;
         |}
         |} // namespace gemstone
         |""".stripMargin
  }

  def main(arguments: Array[String]): Unit =
    GeneratedFiles.write(Path.of(arguments(0)).resolve("gemstone_device_presets.hpp"), render(DevicePreset.all))
}
