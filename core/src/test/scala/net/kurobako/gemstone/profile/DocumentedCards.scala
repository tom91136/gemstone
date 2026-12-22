package net.kurobako.gemstone.profile

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.profile.Architecture.Source
import net.kurobako.gemstone.profile.Architecture.Sourced

/** The vendor documentation behind one card a device preset can report, column by column. A `Published` source is a
  * third-party measurement and a `Probed` source a measurement on the card itself, for a value the vendor does not
  * document.
  */
case class DocumentedCard(
    name: String,
    target: String,
    multiprocessors: Sourced[Int],
    boostMhz: Sourced[Int],
    memoryBytes: Sourced[Long],
    memoryMTps: Sourced[Int],
    busWidthBits: Sourced[Int],
    l2KiB: Sourced[Long],
    bandwidthGBs: Sourced[Double]
)

object DocumentedCards {

  private def documented[A](value: A, document: String): Sourced[A] =
    Sourced(value, Source.Documented(document))

  private def published[A](value: A, citation: String, measured: String): Sourced[A] =
    Sourced(value, Source.Published(citation, measured))

  /** Measured on the RTX 4060 Ti in this workstation on 2026-12-22, under driver 620.85.02. */
  private def probed[A](value: A, reading: String): Sourced[A] =
    Sourced(
      value,
      Source.Probed(reading, "RTX 4060 Ti, sm_89, 34 SMs", "NVIDIA 620.85.02", "CUDA 13.3 runtime, CUDA UMD 13.5")
    )

  private val maxwell     = "NVIDIA GeForce GTX 980 whitepaper v1.1, GM204 specification table"
  private val pascal      = "NVIDIA GeForce GTX 1080 whitepaper, GP104 specification table"
  private val gv100       = "NVIDIA Quadro GV100 datasheet"
  private val volta       = "NVIDIA Volta architecture whitepaper WP-08608-001_v1.1"
  private val turing      = "NVIDIA Turing GPU architecture whitepaper WP-09183-001_v01, table 4"
  private val ada         = "NVIDIA GeForce RTX 4060 Ti product page"
  private val blackwell   = "NVIDIA RTX Blackwell GPU architecture whitepaper, appendix B table 4"
  private val rdna2       = "AMD Radeon RX 6800 product page"
  private val rdna2Docs   = "AMD ROCm 6.4 GPU architecture specifications"
  private val rdna4       = "AMD Radeon RX 9070 XT product page"
  private val rdna4Docs   = "AMD ROCm GPU architecture specifications"
  private val techPowerUp = "TechPowerUp GPU database"

  /** NVIDIA publishes 870 GB/s for the Quadro GV100 but no memory clock; the clock is the rate that bandwidth gives. */
  val gv100DataRate: Int = math.round(870.0 * 8000.0 / 4096.0).toInt

  val all: Vec[DocumentedCard] = Vec(
    DocumentedCard(
      "GeForce GTX 980",
      "sm_52",
      multiprocessors = documented(16, maxwell),
      boostMhz = documented(1216, maxwell),
      memoryBytes = documented(4L << 30, maxwell),
      memoryMTps = documented(7000, maxwell),
      busWidthBits = documented(256, maxwell),
      l2KiB = documented(2048L, maxwell),
      bandwidthGBs = documented(224.0, maxwell)
    ),
    DocumentedCard(
      "GeForce GTX 1080",
      "sm_61",
      multiprocessors = documented(20, pascal),
      boostMhz = documented(1733, pascal),
      memoryBytes = documented(8L << 30, pascal),
      memoryMTps = documented(10000, pascal),
      busWidthBits = documented(256, pascal),
      l2KiB = documented(2048L, pascal),
      bandwidthGBs = documented(320.0, pascal)
    ),
    DocumentedCard(
      "Quadro GV100",
      "sm_70",
      multiprocessors = documented(80, s"$gv100, 5120 CUDA cores of 64 per SM"),
      boostMhz = published(1627, techPowerUp, "Quadro GV100"),
      memoryBytes = documented(32L << 30, gv100),
      memoryMTps = documented(gv100DataRate, s"$gv100, 870 GB/s over a 4096-bit interface"),
      busWidthBits = documented(4096, gv100),
      l2KiB = documented(6144L, volta),
      bandwidthGBs = documented(870.0, gv100)
    ),
    DocumentedCard(
      "GeForce RTX 2080",
      "sm_75",
      multiprocessors = documented(46, turing),
      boostMhz = documented(1710, turing),
      memoryBytes = documented(8L << 30, turing),
      memoryMTps = documented(14000, turing),
      busWidthBits = documented(256, turing),
      l2KiB = documented(4096L, turing),
      bandwidthGBs = documented(448.0, turing)
    ),
    DocumentedCard(
      "GeForce RTX 4060 Ti",
      "sm_89",
      multiprocessors = documented(34, s"$ada, 4352 CUDA cores of 128 per SM"),
      boostMhz = published(2535, techPowerUp, "GeForce RTX 4060 Ti"),
      memoryBytes = documented(16L << 30, s"$ada, 16 GB GDDR6"),
      memoryMTps = probed(
        18000,
        "cudaDevAttrMemoryClockRate 9001 MHz, two transfers per clock, 18002 MT/s, the 18000 rating within" +
          " the 1 MHz readout"
      ),
      busWidthBits = documented(128, ada),
      l2KiB = probed(32768L, "cudaDevAttrL2CacheSize 33554432 bytes"),
      bandwidthGBs = probed(288.0, "the 18000 MT/s rating over the 128-bit bus the card reports")
    ),
    DocumentedCard(
      "GeForce RTX 5080",
      "sm_120",
      multiprocessors = documented(84, blackwell),
      boostMhz = documented(2617, blackwell),
      memoryBytes = documented(16L << 30, blackwell),
      memoryMTps = documented(30000, blackwell),
      busWidthBits = documented(256, blackwell),
      l2KiB = documented(65536L, blackwell),
      bandwidthGBs = documented(960.0, blackwell)
    ),
    DocumentedCard(
      "Radeon RX 6800",
      "gfx1030",
      multiprocessors = documented(60, rdna2),
      boostMhz = documented(2105, rdna2),
      memoryBytes = documented(16L << 30, rdna2),
      memoryMTps = documented(16000, rdna2),
      busWidthBits = documented(256, rdna2),
      l2KiB = documented(4096L, rdna2Docs),
      bandwidthGBs = documented(512.0, rdna2)
    ),
    DocumentedCard(
      "Radeon RX 9070 XT",
      "gfx1201",
      multiprocessors = documented(64, rdna4),
      boostMhz = documented(2970, rdna4),
      memoryBytes = documented(16L << 30, rdna4),
      memoryMTps = documented(20000, rdna4),
      busWidthBits = documented(256, rdna4),
      l2KiB = documented(8192L, rdna4Docs),
      bandwidthGBs = documented(640.0, rdna4)
    )
  )

  def byName(name: String): DocumentedCard =
    all.find(_.name == name).getOrElse(throw IllegalArgumentException(s"no documented card $name"))
}
