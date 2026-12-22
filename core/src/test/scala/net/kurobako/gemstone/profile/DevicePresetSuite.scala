package net.kurobako.gemstone.profile

import net.kurobako.gemstone.collection.*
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

  test("every preset and its card match the documented source table") {
    val mismatches = DevicePreset.all.flatMap { preset =>
      val documented = DocumentedCards.byName(preset.name)
      val card       = Architecture.named(preset.target).flatMap(_.card).getOrElse(fail(s"${preset.name} has no card"))
      def check[A](column: String, actual: A, expected: A)(using CanEqual[A, A]): Vec[String] =
        if actual == expected then Vec.empty else Vec(s"${preset.name} $column: $actual != $expected")
      Vec(
        check("target", preset.target, documented.target),
        check("card name", card.name, preset.name),
        check("card multiprocessors", card.multiprocessors, Some(documented.multiprocessors.value)),
        check("card boost MHz", card.boostMhz, Some(documented.boostMhz.value)),
        check("card bus width", card.busWidthBits, documented.busWidthBits.value),
        check("card L2", card.l2KiB, documented.l2KiB.value),
        check("card bandwidth", card.bandwidthGBs, Some(documented.bandwidthGBs.value)),
        check("multiprocessors", preset.multiprocessors, documented.multiprocessors.value),
        check("boost MHz", preset.boostMhz, documented.boostMhz.value),
        check("memory", preset.memoryBytes, documented.memoryBytes.value),
        check("memory data rate", preset.memoryMTps, documented.memoryMTps.value),
        check("bus width", preset.busWidthBits, documented.busWidthBits.value),
        check("L2", preset.l2Bytes, (documented.l2KiB.value * 1024L).toInt)
      ).flatten
    }
    assertEquals(mismatches, Vec.empty[String])
  }

  test("the RTX 4060 Ti row matches the card readings") {
    val card = DocumentedCards.byName("GeForce RTX 4060 Ti")
    assertEquals(card.multiprocessors.value, Rtx4060Ti.multiprocessors)
    assertEquals(card.busWidthBits.value, Rtx4060Ti.busWidthBits)
    assertEquals(card.l2KiB.value, Rtx4060Ti.l2Bytes / 1024)
    assertEquals(card.l2KiB.source.kind, "probed")
    // GDDR6 transfers twice per memory clock: 9001 MHz is 18002 MT/s, the 18000 rating within the driver's
    // 1 MHz readout.
    assertEqualsDouble(card.memoryMTps.value.toDouble, Rtx4060Ti.dataRateMTps.toDouble, 2.0)
    assertEquals(card.memoryMTps.source.kind, "probed")
    assertEqualsDouble(
      card.bandwidthGBs.value,
      Rtx4060Ti.dataRateMTps.toDouble * Rtx4060Ti.busWidthBits / 8000.0,
      0.05
    )
    assertEquals(card.bandwidthGBs.source.kind, "probed")
    // The boost clock has no single reading, so the row keeps the published 2535 MHz.
    assertEquals(card.boostMhz.source.kind, "published")
    assert(
      Vec(Rtx4060Ti.cudaClockRateMhz, Rtx4060Ti.maxSmClockMhz, Rtx4060Ti.loadedSmClockMhz)
        .forall(_ != card.boostMhz.value)
    )
    assert(Rtx4060Ti.currentSmClockMhz < Rtx4060Ti.loadedSmClockMhz)
  }

  test("every documented card value cites a vendor, published or probed source") {
    DocumentedCards.all.foreach { card =>
      val sources = Vec(
        card.multiprocessors.source,
        card.boostMhz.source,
        card.memoryBytes.source,
        card.memoryMTps.source,
        card.busWidthBits.source,
        card.l2KiB.source,
        card.bandwidthGBs.source
      )
      sources.foreach { source =>
        assert(source.detail.nonEmpty, card.name)
        assert(
          source.kind == "documented" || source.kind == "published" || source.kind == "probed",
          s"${card.name}: ${source.detail}"
        )
      }
      assertEqualsDouble(
        card.bandwidthGBs.value,
        card.memoryMTps.value.toDouble * card.busWidthBits.value / 8000.0,
        card.busWidthBits.value / 8000.0,
        card.name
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

  /** Raw readings of the RTX 4060 Ti in this workstation, 2026-12-22: `cudaGetDeviceProperties` and
    * `cudaDeviceGetAttribute` through the CUDA 13.3 runtime (driver 620.85.02, CUDA UMD 13.5), and `nvidia-smi -q -d
    * CLOCK`. `currentSmClockMhz` is idle, `loadedSmClockMhz` the clock held under a spin kernel. GDDR6 transfers twice
    * per memory clock.
    */
  private object Rtx4060Ti {
    val multiprocessors: Int   = 34
    val busWidthBits: Int      = 128
    val l2Bytes: Long          = 33554432L
    val memoryClockMhz: Int    = 9001
    val dataRateMTps: Int      = memoryClockMhz * 2
    val cudaClockRateMhz: Int  = 2610
    val currentSmClockMhz: Int = 360
    val maxSmClockMhz: Int     = 3105
    val loadedSmClockMhz: Int  = 2775
  }
}
