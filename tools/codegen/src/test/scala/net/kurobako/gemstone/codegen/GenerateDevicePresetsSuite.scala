package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.profile.DevicePreset
import net.kurobako.gemstone.testing.*

class GenerateDevicePresetsSuite extends Suite {

  test("each preset renders its own multiprocessors, boost clock, bus width and L2 bytes") {
    val custom = DevicePreset(
      name = "Custom sm_52",
      target = "sm_52",
      multiprocessors = 24,
      boostMhz = 1500,
      memoryBytes = 6L << 30,
      memoryMTps = 8000,
      busWidthBits = 192,
      l2Bytes = 1536 * 1024
    )
    val rendered = GenerateDevicePresets.render(DevicePreset.all :+ custom)
    assert(
      rendered.contains(
        """"GeForce GTX 980", "sm_52", 16, 1216, 4294967296, 7000, 256, 2097152, {}, {{0x10de, "NVIDIA Corporation", 0x13c0, std::nullopt, std::nullopt, std::nullopt}}, std::nullopt, std::nullopt, std::nullopt},"""
      )
    )
    assert(
      rendered.contains(
        """"GeForce RTX 5080", "sm_120", 84, 2617, 17179869184, 30000, 256, 67108864, {}, {{0x10de, "NVIDIA Corporation", 0x2c02, std::nullopt, std::nullopt, std::nullopt}}, std::nullopt, std::nullopt, std::nullopt},"""
      )
    )
    assert(
      rendered.contains(""""Custom sm_52", "sm_52", 24, 1500, 6442450944, 8000, 192, 1572864},""")
    )
  }

  test("the RTX 4060 Ti preset renders the card's multiprocessors, memory, L2 and probed clusters") {
    val rendered = GenerateDevicePresets.render(DevicePreset.all)
    assert(
      rendered.contains(
        """"GeForce RTX 4060 Ti", "sm_89", 34, 2535, 17179869184, 18000, 128, 33554432, GraphicsClusters3, {{0x10de, "NVIDIA Corporation", 0x2805, std::nullopt, std::nullopt, std::nullopt}}, std::nullopt, std::nullopt, std::nullopt},"""
      )
    )
    assert(
      rendered.contains(
        "std::array<GraphicsCluster, 3> GraphicsClusters3{{{0, 62, 7, 3}, {1, 63, 7, 3}, {2, 63, 7, 3}}};"
      )
    )
  }

  test("the shape of derived clusters renders from the preset data") {
    val rendered = GenerateDevicePresets.render(DevicePreset.all)
    assert(rendered.contains("inline constexpr int PairedMultiprocessorsFrom = 70;"))
    assert(rendered.contains("inline constexpr uint32_t DerivedTextureClusters = 6;"))
    assert(rendered.contains("inline constexpr uint32_t DerivedClusterMask4 = 7;"))
    assert(rendered.contains("inline constexpr uint32_t DerivedClusterMask8 = 3;"))
  }

  test("the shape of memory partitions renders from the preset data") {
    val rendered = GenerateDevicePresets.render(DevicePreset.all)
    assert(rendered.contains("inline constexpr int PartitionBusBits = 64;"))
    assert(rendered.contains("inline constexpr int StackedPartitionBusBits = 512;"))
    assert(rendered.contains("inline constexpr int StackedBusBitsFrom = 1024;"))
    assert(rendered.contains("inline constexpr uint32_t PartitionMask2 = 3;"))
    assert(rendered.contains("inline constexpr uint32_t PartitionMask3 = 255;"))
    assert(rendered.contains("inline constexpr uint32_t PartitionMask4 = 1;"))
    assert(rendered.contains("inline constexpr uint32_t PartitionMask6 = 3;"))
  }

  test("the shape of topology and partition queries renders from the preset data") {
    val rendered = GenerateDevicePresets.render(DevicePreset.all)
    assert(rendered.contains("inline constexpr uint32_t TopologyQuery5 = 1;"))
    assert(rendered.contains("inline constexpr uint64_t PartitionQuery14 = 86;"))
    assert(rendered.contains("inline constexpr uint32_t PartitionQuery15 = 0;"))
  }

  test("the AMD presets render their sourced identity") {
    val rendered = GenerateDevicePresets.render(DevicePreset.all)
    assert(
      rendered.contains(
        """{"Radeon RX 6800", "gfx1030", 60, 2105, 17179869184, 16000, 256, 4194304, {}, {{0x1002, "Advanced Micro Devices, Inc. [AMD/ATI]", 0x73bf, std::nullopt, std::nullopt, 0x00c3}}, {{"GDDR6", std::nullopt}}, {{4, 16}}, std::nullopt},"""
      )
    )
    assert(
      rendered.contains(
        """{"Radeon RX 9070 XT", "gfx1201", 64, 2970, 17179869184, 20000, 256, 8388608, {}, {{0x1002, "Advanced Micro Devices, Inc. [AMD/ATI]", 0x7550, std::nullopt, std::nullopt, 0x00c0}}, {{"GDDR6", std::nullopt}}, {{5, 16}}, std::nullopt},"""
      )
    )
  }

  test("PCIe speed follows the link generation") {
    val rendered = GenerateDevicePresets.render(DevicePreset.all)
    assert(rendered.contains("constexpr uint32_t pcieSpeedMTs(int32_t generation) noexcept"))
    assert(rendered.contains("case 4: return 16000;"))
    assert(rendered.contains("case 5: return 32000;"))
  }

  test("a preset without identity renders only the capacity columns") {
    val custom = DevicePreset(
      name = "Custom sm_61",
      target = "sm_61",
      multiprocessors = 20,
      boostMhz = 1733,
      memoryBytes = 8L << 30,
      memoryMTps = 10000,
      busWidthBits = 256,
      l2Bytes = 2 << 20
    )
    val rendered = GenerateDevicePresets.render(Vec(custom))
    assert(rendered.contains("""{"Custom sm_61", "sm_61", 20, 1733, 8589934592, 10000, 256, 2097152},"""))
  }

  test("every preset is rendered exactly once") {
    val rendered = GenerateDevicePresets.render(DevicePreset.all)
    assertEquals(
      Vec.from(DevicePreset.all.map(preset => rendered.split(s""""${preset.name}", """, -1).length - 1).distinct),
      Vec(1)
    )
  }

  test("device UUID and PCI address derive from the device index in the generated header") {
    val rendered = GenerateDevicePresets.render(DevicePreset.all)
    assert(rendered.contains("constexpr PciAddress devicePciAddress(uint32_t ordinal) noexcept"))
    assert(rendered.contains("inline constexpr uint32_t EmulatedPciDomain = 0x7777;"))
    assert(rendered.contains("return {.domain = EmulatedPciDomain, .bus = ordinal, .device = 1, .function = 0};"))
    assert(rendered.contains("inline std::string devicePciBusId(uint32_t ordinal)"))
    assert(rendered.contains("constexpr std::array<uint8_t, 16> deviceUuid(uint32_t ordinal) noexcept"))
    assert(rendered.contains("inline std::string deviceHsaUuid(uint32_t ordinal)"))
  }
}
