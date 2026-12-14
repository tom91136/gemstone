package net.kurobako.gemstone.profile

import net.kurobako.gemstone.testing.*

class DevicePresetSuite extends Suite {
  test("every preset matches the sourced card of its target") {
    DevicePreset.all.foreach { preset =>
      val card = Architecture.named(preset.target).flatMap(_.card)
      assertEquals(card.map(_.name), Some(preset.name), preset.name)
      assertEquals(card.flatMap(_.multiprocessors), Some(preset.multiprocessors), preset.name)
      assertEquals(card.flatMap(_.boostMhz), Some(preset.boostMhz), preset.name)
      assertEquals(card.map(_.busWidthBits), Some(preset.busWidthBits), preset.name)
      assertEquals(card.map(_.l2KiB * 1024L), Some(preset.l2Bytes.toLong), preset.name)
      assert(preset.memoryBytes > 0L, preset.name)
      assert(preset.memoryMTps > 0, preset.name)
      val bandwidthGBs = card.flatMap(_.bandwidthGBs).getOrElse(fail(s"${preset.name} has no bandwidth"))
      assertEqualsDouble(
        preset.memoryMTps.toDouble * preset.busWidthBits / 8000.0,
        bandwidthGBs,
        bandwidthGBs * 0.01,
        preset.name
      )
    }
  }

  test("probed clusters hold exactly the preset's multiprocessors") {
    DevicePreset.all.foreach { preset =>
      preset.clusters.foreach { sourced =>
        val textureClusters = sourced.value.map(cluster => Integer.bitCount(cluster.textureClusters)).sum
        assertEquals(textureClusters * 2, preset.multiprocessors, preset.name)
      }
    }
  }

  test("every AMD preset carries a sourced PCI, memory and link identity") {
    val amd = DevicePreset.all.filter(_.target.startsWith("gfx"))
    assertEquals(amd.map(_.name).toSet, Set("Radeon RX 6800", "Radeon RX 9070 XT"))
    amd.foreach { preset =>
      val pci = preset.pci.getOrElse(fail(s"${preset.name} has no PCI identity"))
      assert(pci.vendorId.value != 0, preset.name)
      assert(pci.deviceId.value != 0, preset.name)
      assert(pci.vendorName.value.nonEmpty, preset.name)
      assert(preset.vram.exists(_.kind.nonEmpty), preset.name)
      assert(preset.pcie.nonEmpty, preset.name)
      val sources =
        Vector(pci.vendorId.source, pci.vendorName.source, pci.deviceId.source) ++
          pci.revision.toVector.map(_.source) ++
          preset.vram.toVector.flatMap(identity => identity.kind.toVector.map(_.source)) ++
          preset.pcie.toVector.flatMap(link => Vector(link.generation.source, link.width.source))
      sources.foreach(source => assert(source.kind != "estimate", s"${preset.name}: ${source.detail}"))
    }
  }

  test("every preset carries a sourced PCI identity") {
    DevicePreset.all.foreach { preset =>
      val pci = preset.pci.getOrElse(fail(s"${preset.name} has no PCI identity"))
      assert(pci.vendorId.value != 0, preset.name)
      assert(pci.deviceId.value != 0, preset.name)
      assert(pci.vendorName.value.nonEmpty, preset.name)
      Vector(pci.vendorId.source, pci.vendorName.source, pci.deviceId.source)
        .foreach(source => assert(source.kind != "estimate", s"${preset.name}: ${source.detail}"))
    }
  }

  test("the AMD presets carry the ids of their cards") {
    val expected = Map(
      "Radeon RX 6800"    -> (0x73bf, 0xc3, 4, "GDDR6"),
      "Radeon RX 9070 XT" -> (0x7550, 0xc0, 5, "GDDR6")
    )
    DevicePreset.all.filter(_.target.startsWith("gfx")).foreach { preset =>
      val (deviceId, revision, generation, kind) = expected(preset.name)
      assertEquals(preset.pci.map(_.vendorId.value), Some(0x1002), preset.name)
      assertEquals(preset.pci.map(_.deviceId.value), Some(deviceId), preset.name)
      assertEquals(preset.pci.flatMap(_.revision).map(_.value), Some(revision), preset.name)
      assertEquals(preset.pci.flatMap(_.subsystemId), Option.empty[Architecture.Sourced[Int]], preset.name)
      assertEquals(preset.pcie.map(_.generation.value), Some(generation), preset.name)
      assertEquals(preset.pcie.map(_.width.value), Some(16), preset.name)
      assertEquals(preset.vram.flatMap(_.kind).map(_.value), Some(kind), preset.name)
    }
  }
}
