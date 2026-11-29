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
  */
case class MemoryPartitions(
    busBits: Int,
    stackedBusBits: Int,
    stackedFrom: Int,
    mask2: Int,
    mask3: Int,
    mask4: Int,
    mask6: Int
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
    clusters: Option[Sourced[Vec[GraphicsCluster]]] = None
)

object DevicePreset {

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

  val memoryPartitions: Sourced[MemoryPartitions] = Sourced(
    MemoryPartitions(
      busBits = 64,
      stackedBusBits = 512,
      stackedFrom = 1024,
      mask2 = 0x3,
      mask3 = 0xff,
      mask4 = 0x1,
      mask6 = 0x3
    ),
    Source.Estimate(
      "64 bus bits a partition and its masks as the probed RTX 4060 Ti and RTX 3060 Laptop GPUs report; " +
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
      l2Bytes = 2 << 20
    ),
    DevicePreset(
      "GeForce GTX 1080",
      "sm_61",
      multiprocessors = 20,
      boostMhz = 1733,
      memoryBytes = 8L << 30,
      memoryMTps = 10000,
      busWidthBits = 256,
      l2Bytes = 2 << 20
    ),
    DevicePreset(
      "Quadro GV100",
      "sm_70",
      multiprocessors = 80,
      boostMhz = 1627,
      memoryBytes = 32L << 30,
      memoryMTps = 1696,
      busWidthBits = 4096,
      l2Bytes = 6 << 20
    ),
    DevicePreset(
      "GeForce RTX 2080",
      "sm_75",
      multiprocessors = 46,
      boostMhz = 1710,
      memoryBytes = 8L << 30,
      memoryMTps = 14000,
      busWidthBits = 256,
      l2Bytes = 4 << 20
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
      l2Bytes = 64 << 20
    ),
    DevicePreset(
      "Radeon RX 9070 XT",
      "gfx1201",
      multiprocessors = 64,
      boostMhz = 2970,
      memoryBytes = 16L << 30,
      memoryMTps = 20100,
      busWidthBits = 256,
      l2Bytes = 8 << 20
    )
  )
}
