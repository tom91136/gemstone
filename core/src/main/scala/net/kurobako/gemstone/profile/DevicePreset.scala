package net.kurobako.gemstone.profile

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.profile.Architecture.Source
import net.kurobako.gemstone.profile.Architecture.Sourced

/** A graphics processing cluster: its hardware id, the mask of its enabled texture clusters by hardware position, and
  * the masks the CUDA driver answers under topology queries 4 and 8, whose units are not identified.
  */
case class GraphicsCluster(physical: Int, textureClusters: Int, mask4: Int, mask8: Int)

/** The shape of every cluster of a card without probed clusters. */
case class DerivedClusters(textureClusters: Int, mask4: Int, mask8: Int)

/** The framebuffer partitions of a card: the bus bits each serves, below `stackedFrom` bus bits and from there on, and
  * the masks the CUDA driver answers for each under partition queries 2, 3, 4 and 6, whose units are not identified.
  * Queries 14 and 15 are answered once for the card, also with meanings not identified.
  */
case class MemoryPartitions(
    busBits: Int,
    stackedBusBits: Int,
    stackedFrom: Int,
    mask2: Int,
    mask3: Int,
    mask4: Int,
    mask6: Int,
    query14: Long,
    query15: Int
)

case class PciIdentity(
    vendorId: Sourced[Int],
    vendorName: Sourced[String],
    deviceId: Sourced[Int],
    subsystemVendorId: Option[Sourced[Int]] = None,
    subsystemId: Option[Sourced[Int]] = None,
    revision: Option[Sourced[Int]] = None
)

case class VramIdentity(kind: Option[Sourced[String]] = None, vendor: Option[Sourced[String]] = None)

case class PcieLink(generation: Sourced[Int], width: Sourced[Int])

case class VbiosIdentity(
    name: Option[Sourced[String]] = None,
    version: Option[Sourced[String]] = None,
    partNumber: Option[Sourced[String]] = None,
    buildDate: Option[Sourced[String]] = None
)

/** A card a run can report as. A card without `clusters` derives them from its multiprocessors. */
case class DevicePreset(
    name: String,
    target: String,
    multiprocessors: Int,
    boostMhz: Int,
    memoryBytes: Long,
    memoryMTps: Int,
    busWidthBits: Int,
    l2Bytes: Int,
    clusters: Option[Sourced[Vec[GraphicsCluster]]] = None,
    pci: Option[PciIdentity] = None,
    vram: Option[VramIdentity] = None,
    pcie: Option[PcieLink] = None,
    vbios: Option[VbiosIdentity] = None
)

object DevicePreset {

  private def pciIds(entry: String): Source = Source.Documented(s"pci.ids 2026.10.31, $entry")

  private def amdgpuIds(entry: String): Source = Source.Documented(s"amdgpu.ids 1.0.0, $entry")

  private def wikipedia(article: String, card: String): Source = Source.Published(s"Wikipedia, $article", card)

  private def nvidiaPci(deviceId: Int, entry: String): Option[PciIdentity] = Some(
    PciIdentity(
      vendorId = Sourced(0x10de, pciIds("vendor 10de")),
      vendorName = Sourced("NVIDIA Corporation", pciIds("vendor 10de")),
      deviceId = Sourced(deviceId, pciIds(entry))
    )
  )

  /** The first compute capability, times ten, whose texture clusters hold two multiprocessors instead of one. */
  val pairedMultiprocessorsFrom: Sourced[Int] = Sourced(
    70,
    Source.Estimate("assumed from Volta on, as the probed sm_89 card reports; no other capability is probed")
  )

  val derivedClusters: Sourced[DerivedClusters] = Sourced(
    DerivedClusters(textureClusters = 6, mask4 = 0x7, mask8 = 0x3),
    Source.Estimate(
      "the widest cluster of the probed RTX 4060 Ti and its masks, which a probed RTX 3060 Laptop GPU also reports"
    )
  )

  /** The unit field topology query 5 writes, the same for every input unit on both probed cards. */
  val topologyQuery5: Sourced[Int] = Sourced(
    1,
    Source.Probed(
      "driver topology requests (table 41ae717d kind 4, slot 46, query 5)",
      "RTX 4060 Ti and RTX 3060 Laptop GPU",
      "NVIDIA 620.70.06 and 580.196.07",
      "CUDA 13.3"
    )
  )

  val memoryPartitions: Sourced[MemoryPartitions] = Sourced(
    MemoryPartitions(
      busBits = 64,
      stackedBusBits = 512,
      stackedFrom = 1024,
      mask2 = 0x3,
      mask3 = 0xff,
      mask4 = 0x1,
      mask6 = 0x3,
      query14 = 0x56,
      query15 = 0
    ),
    Source.Estimate(
      "64 bus bits a partition and its masks and the 0x56 and 0 words of queries 14 and 15 as the probed RTX 4060 Ti " +
        "reports; the RTX 3060 Laptop GPU answers query 14 the same and query 15 only for its first partition; " +
        "512 bits assumed for stacked memory, which no probed card has"
    )
  )

  private val ad106Clusters = Sourced(
    Vec(
      GraphicsCluster(0, 0x3e, 0x7, 0x3),
      GraphicsCluster(1, 0x3f, 0x7, 0x3),
      GraphicsCluster(2, 0x3f, 0x7, 0x3)
    ),
    Source.Probed(
      "driver topology requests (table 41ae717d kind 4, slot 46)",
      "RTX 4060 Ti, sm_89, 34 SMs",
      "NVIDIA 620.70.06",
      "CUDA 13.3"
    )
  )

  val all: Vec[DevicePreset] = Vec(
    DevicePreset(
      "GeForce GTX 980",
      "sm_52",
      multiprocessors = 16,
      boostMhz = 1216,
      memoryBytes = 4L << 30,
      memoryMTps = 7000,
      busWidthBits = 256,
      l2Bytes = 2 << 20,
      pci = nvidiaPci(0x13c0, "device 13c0")
    ),
    DevicePreset(
      "GeForce GTX 1080",
      "sm_61",
      multiprocessors = 20,
      boostMhz = 1733,
      memoryBytes = 8L << 30,
      memoryMTps = 10000,
      busWidthBits = 256,
      l2Bytes = 2 << 20,
      pci = nvidiaPci(0x1b80, "device 1b80")
    ),
    DevicePreset(
      "Quadro GV100",
      "sm_70",
      multiprocessors = 80,
      boostMhz = 1627,
      memoryBytes = 32L << 30,
      memoryMTps = 1696,
      busWidthBits = 4096,
      l2Bytes = 6 << 20,
      pci = nvidiaPci(0x1dba, "device 1dba")
    ),
    DevicePreset(
      "GeForce RTX 2080",
      "sm_75",
      multiprocessors = 46,
      boostMhz = 1710,
      memoryBytes = 8L << 30,
      memoryMTps = 14000,
      busWidthBits = 256,
      l2Bytes = 4 << 20,
      pci = nvidiaPci(0x1e82, "device 1e82")
    ),
    DevicePreset(
      "GeForce RTX 4060 Ti",
      "sm_89",
      multiprocessors = 34,
      boostMhz = 2535,
      memoryBytes = 16L << 30,
      memoryMTps = 18000,
      busWidthBits = 128,
      l2Bytes = 32 << 20,
      pci = nvidiaPci(0x2805, "device 2805"),
      clusters = Some(ad106Clusters)
    ),
    DevicePreset(
      "GeForce RTX 5080",
      "sm_120",
      multiprocessors = 84,
      boostMhz = 2617,
      memoryBytes = 16L << 30,
      memoryMTps = 30000,
      busWidthBits = 256,
      l2Bytes = 64 << 20,
      pci = nvidiaPci(0x2c02, "device 2c02")
    ),
    DevicePreset(
      "Radeon RX 6800",
      "gfx1030",
      multiprocessors = 60,
      boostMhz = 2105,
      memoryBytes = 16L << 30,
      memoryMTps = 16000,
      busWidthBits = 256,
      l2Bytes = 4 << 20,
      pci = Some(
        PciIdentity(
          vendorId = Sourced(0x1002, pciIds("vendor 1002")),
          vendorName = Sourced("Advanced Micro Devices, Inc. [AMD/ATI]", pciIds("vendor 1002")),
          deviceId = Sourced(0x73bf, pciIds("device 73bf")),
          revision = Some(Sourced(0xc3, amdgpuIds("73BF C3")))
        )
      ),
      vram = Some(VramIdentity(kind = Some(Sourced("GDDR6", wikipedia("Radeon RX 6000 series", "Radeon RX 6800"))))),
      pcie = Some(
        PcieLink(
          generation = Sourced(4, wikipedia("Radeon RX 6000 series", "Radeon RX 6800")),
          width = Sourced(16, wikipedia("Radeon RX 6000 series", "Radeon RX 6800"))
        )
      )
    ),
    DevicePreset(
      "Radeon RX 9070 XT",
      "gfx1201",
      multiprocessors = 64,
      boostMhz = 2970,
      memoryBytes = 16L << 30,
      memoryMTps = 20100,
      busWidthBits = 256,
      l2Bytes = 8 << 20,
      pci = Some(
        PciIdentity(
          vendorId = Sourced(0x1002, pciIds("vendor 1002")),
          vendorName = Sourced("Advanced Micro Devices, Inc. [AMD/ATI]", pciIds("vendor 1002")),
          deviceId = Sourced(0x7550, pciIds("device 7550")),
          revision = Some(Sourced(0xc0, amdgpuIds("7550 C0")))
        )
      ),
      vram = Some(VramIdentity(kind = Some(Sourced("GDDR6", wikipedia("Radeon RX 9000 series", "Radeon RX 9070 XT"))))),
      pcie = Some(
        PcieLink(
          generation = Sourced(5, wikipedia("Radeon RX 9000 series", "Radeon RX 9070 XT")),
          width = Sourced(16, wikipedia("Radeon RX 9000 series", "Radeon RX 9070 XT"))
        )
      )
    )
  )
}
