package net.kurobako.gemstone.profile

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.string.*
import net.kurobako.gemstone.vm.LaunchObserver.WaitCounter

// each row pins a distinct chip with its own limits and citation; the shared column is a published measurement
@SuppressWarnings(Array("bonsai:near-duplicate-code", "bonsai:constant-argument"))
object Architecture {

  /** How a partition's scheduler picks among its ready waves. */
  enum IssueOrder derives CanEqual {

    /** Each ready wave takes its turn, so equal waves progress together. */
    case RoundRobin

    /** The oldest ready wave issues first; younger waves take the slots it cannot use. */
    case OldestFirst
  }

  object Source {

    given Ordering[Source] = Ordering.by(_.ordinal)

    /** The least trusted of the sources given. */
    def weakest(first: Source, rest: Source*): Source = (first +: rest).max
  }

  /** Where a table value comes from. The cases are declared strongest first, and `Ordering[Source]` follows that
    * declaration order.
    */
  enum Source derives CanEqual {

    /** Measured by a probe on `card`, with the driver and toolkit it ran under. */
    case Probed(probe: String, card: String, driver: String, toolkit: String)

    /** Stated in the vendor's documentation, named by `document`. */
    case Documented(document: String)

    /** Measured by a third party: `citation` names the publication, `measured` the hardware it measured. */
    case Published(citation: String, measured: String)

    /** Read from the schedule that `compiler` `version` wrote for `target`, such as the stall counts of ptxas. */
    case Compiled(compiler: String, version: String, target: String)

    /** Measured or documented for the target `from`, carried over here for the reason in `basis`. */
    case Inherited(from: String, basis: String)

    /** Neither documented nor measured; `basis` says what the value rests on. */
    case Estimate(basis: String)

    def kind: String = productPrefix.toLowerCaseRoot

    def detail: String = this match {
      case Probed(probe, card, driver, toolkit) => s"$probe on $card, driver $driver, $toolkit"
      case Documented(document)                 => document
      case Published(citation, measured)        => s"$citation, measured on $measured"
      case Compiled(compiler, version, target)  => s"$compiler $version, target $target"
      case Inherited(from, basis)               => s"from $from, $basis"
      case Estimate(basis)                      => basis
    }
  }

  /** A table value and where it comes from. */
  case class Sourced[A](value: A, source: Source) derives CanEqual

  case class InstructionForm(latency: Option[Sourced[Int]] = None, rate: Option[Sourced[Double]] = None)
      derives CanEqual

  /** How lane addresses to device memory become transactions. `lineBytes` and `sectorBytes` describe the first-level
    * cache that serves global loads: the vector L1 on AMD, the L1 on NVIDIA.
    */
  case class Global(sectorBytes: Sourced[Int], lineBytes: Sourced[Int]) derives CanEqual

  /** How shared memory or LDS serves a request: banks of `bankBytes` each, one word per bank per wavefront. */
  case class Banks(count: Sourced[Int], bankBytes: Sourced[Int]) derives CanEqual

  /** How a taken back-edge waits for instruction fetch: the loop trip is cut into `block`-byte windows aligned to that
    * size, and every window the trip runs past stalls `max(0, cycles - cost)` cycles, where `cost` is the sum of the
    * issue cycles of the instructions lying wholly inside that window.
    */
  case class Fetch(block: Sourced[Int], cycles: Sourced[Int]) derives CanEqual {

    /** Cycles the fetch stalls for instructions with extents `(start, end)` in bytes and issue cycles. */
    def stall(instructions: Vec[(Long, Long, Long)]): Long =
      if (instructions.isEmpty) 0L
      else {
        val size  = block.value.toLong
        val need  = cycles.value.toLong
        val start = instructions.map(_._1).min
        val end   = instructions.map(_._2).max
        val edges = Iterator.iterate((start / size + 1L) * size)(_ + size).takeWhile(_ < end)
        edges.map { edge =>
          val low  = edge - size
          val cost = instructions.foldLeft(0L) { case (sum, (from, to, issue)) =>
            if (from >= low && to <= edge) sum + issue else sum
          }
          math.max(0L, need - cost)
        }.sum
      }
  }

  /** What one multiprocessor (an SM, a WGP, or a CU) serves per cycle, which turns the waste of a profile into cycles
    * the resource spends on it. `issues` counts subgroup instructions issued across its schedulers or SIMDs. The
    * compute pipes count lane results per cycle: `fma` for FP32 multiply-add, `alu` for 32-bit integer and logic,
    * `mufu` for transcendentals, `fp64` for double-precision multiply-add, and `tensor` for dense 16-bit
    * multiply-accumulates of the matrix units, zero where there are none. `loadStore` counts global sectors through the
    * L1 or L0 path and `shared` counts shared memory or LDS wavefronts, both reached with 8-byte full-warp loads.
    * `loads` counts warp load instructions per cycle for loads of up to 8 bytes per lane. 16-byte loads take 4 clocks
    * at any lane count on sm_89, so at 16 active lanes the bound understates them. These are throughput bounds of an
    * otherwise idle multiprocessor, not timing.
    */
  case class Throughput(
      issues: Sourced[Double],
      fma: Sourced[Double],
      alu: Sourced[Double],
      mufu: Sourced[Double],
      fp64: Sourced[Double],
      tensor: Sourced[Double],
      loadStore: Sourced[Double],
      shared: Sourced[Double],
      loads: Option[Sourced[Double]] = None,
      dram: Option[Sourced[Double]] = None,
      fp64Constant: Option[Sourced[Double]] = None
  ) derives CanEqual {
    def rate(pipe: Pipe): Sourced[Double] = pipe match {
      case Pipe.Fma    => fma
      case Pipe.Alu    => alu
      case Pipe.Mufu   => mufu
      case Pipe.Fp64   => fp64
      case Pipe.Tensor => tensor
    }
  }

  /** Load-to-use cycles of a dependent chain at each memory tier. A tier is absent when no source gives its cycles.
    * `l2` and `dram` describe one named card; a sibling of that card carries an estimate naming it.
    */
  case class Latency(
      shared: Sourced[Double],
      l1: Option[Sourced[Double]],
      l2: Option[Sourced[Double]],
      dram: Sourced[Double],
      scalar: Option[Sourced[Double]] = None
  ) derives CanEqual {

    /** The cycles of the nearest tier global loads are served from, and that tier. */
    def global: (Sourced[Double], ProfileReport.Tier) =
      l1.map((_, ProfileReport.Tier.L1))
        .orElse(l2.map((_, ProfileReport.Tier.L2)))
        .getOrElse((dram, ProfileReport.Tier.Dram))
  }

  /** L2 controls a runtime reports: persisting size and default window, and L2 fetch granularity. */
  case class L2Control(
      persistingBytes: Sourced[Long],
      persistingDefaultBytes: Sourced[Long],
      fetchBytes: Sourced[Int]
  ) derives CanEqual

  /** The device memory of the reference card a target's values describe, as the device reports it. `l1Bytes` is the
    * per-multiprocessor data cache a global access first checks, where the target's table has one.
    */
  case class Memory(
      busWidthBits: Sourced[Int],
      l2Bytes: Sourced[Long],
      l2Control: Option[L2Control],
      l1Bytes: Option[Sourced[Long]] = None
  ) derives CanEqual

  /** The ids a driver reports for the silicon of the reference card: the architecture family, the chip implementation
    * within it, and the chip revision. The chip id is the family and the implementation together.
    */
  case class Identity(architectureId: Sourced[Int], implementation: Sourced[Int], revision: Sourced[Int])
      derives CanEqual {
    def chipId: Int = architectureId.value | implementation.value
  }

  enum WorkgroupCap derives CanEqual {
    case AllWorkgroups, MultiSubgroupWorkgroups
  }

  /** What one multiprocessor (an SM, a WGP, or a CU) holds at once. Its register file is split into `partitions`, one
    * per scheduler, and a subgroup takes registers in lane-register granules. `shared` is the addressable size of
    * shared memory or LDS, not necessarily the physical array. Shared memory is allocated per workgroup in granules,
    * after a reservation the runtime makes for every workgroup. `workgroups` caps resident workgroups, and
    * `workgroupCap` says which: NVIDIA caps every workgroup, while AMD caps only workgroups of more than one subgroup,
    * since a single wave needs no barrier (LLVM's `getMaxWorkGroupsPerCU`).
    */
  case class Limits(
      subgroups: Sourced[Int],
      workgroups: Sourced[Int],
      workgroupCap: WorkgroupCap,
      workgroupLanes: Sourced[Int],
      partitions: Sourced[Int],
      partitionRegisters: Sourced[Int],
      registerGranule: Sourced[Int],
      laneRegisters: Sourced[Int],
      workgroupRegisters: Option[Sourced[Int]],
      clusterLaunch: Option[Sourced[Boolean]],
      shared: Sourced[Int],
      workgroupShared: Sourced[Int],
      reservedShared: Sourced[Int],
      sharedGranule: Sourced[Int]
  ) derives CanEqual

  private def guideLimits(cc: String) =
    Source.Documented(s"CUDA C++ Programming Guide 13, technical specifications for compute capability $cc")
  private def guideRates(cc: String) =
    Source.Documented(s"CUDA C++ Programming Guide 13, throughput of native arithmetic instructions for $cc")
  private val occupancyHeader = Source.Documented("cuda_occupancy.h, CUDA 13.3")
  private val sectors         = Source.Documented(
    "CUDA C++ Best Practices Guide 13, coalesced access to global memory: 32-byte sectors in 128-byte segments, " +
      "unchanged from Maxwell to Blackwell"
  )
  private val banks = Source.Documented(
    "CUDA C++ Programming Guide 13, shared memory: 32 banks of 4 bytes, unchanged from Maxwell to Blackwell"
  )
  private val keplerSectors = Source.Estimate(
    "32-byte L2 line of K80 in the same table; the Kepler tuning guide caches global loads in L2 only by default, " +
      "so the 128-byte L1 load granularity is not used"
  )
  private val keplerBanks = Source.Documented(
    "CUDA C++ Programming Guide 11.8, appendix K.3.3 shared memory: 32 banks, with two addressing modes"
  )
  private val assumedL1 = Source.Estimate(
    "one 128-byte line (4 sectors) per cycle as probed on sm_89; no cited L1 rate for this multiprocessor"
  )
  private val sharedRate = Source.Documented(
    "CUDA C++ Programming Guide 13, shared memory: one 4-byte word per bank per cycle, so one wavefront per cycle"
  )
  private val noTensor =
    Source.Documented("CUDA C++ Programming Guide 13: matrix units first appear at compute capability 7.0")
  private val clusterGuide = Source.Documented(
    "CUDA C++ Programming Guide 13, thread block clusters: compute capability 9.0 and higher"
  )

  private def chip(die: String, architectureId: Int, implementation: Int) = {
    val ids = Source.Documented(
      s"NVIDIA open-gpu-kernel-modules a4b95f6a, ctrl2080mc.h: architecture and implementation ids of $die"
    )
    val stepping = Source.Estimate("the A1 stepping the probed AD106 reports; no cited revision for this chip")
    Identity(Sourced(architectureId, ids), Sourced(implementation, ids), Sourced(0xa1, stepping))
  }

  private def limits(
      cc: String,
      warps: Int,
      blocks: Int,
      registers: Int,
      blockRegisters: Int,
      partitions: Int,
      shared: Int,
      blockShared: Int,
      reserved: Int,
      granule: Int
  ): Limits = {
    val guide = guideLimits(cc)
    Limits(
      subgroups = Sourced(warps, guide),
      workgroups = Sourced(blocks, occupancyHeader),
      workgroupCap = WorkgroupCap.AllWorkgroups,
      workgroupLanes = Sourced(1024, guide),
      partitions = Sourced(partitions, occupancyHeader),
      partitionRegisters = Sourced(registers / partitions, guide),
      registerGranule = Sourced(256, occupancyHeader),
      laneRegisters = Sourced(255, guide),
      workgroupRegisters = Some(Sourced(blockRegisters, guide)),
      clusterLaunch = Some(Sourced(cc.toDouble >= 9.0, clusterGuide)),
      shared = Sourced(shared, guide),
      workgroupShared = Sourced(blockShared, guide),
      reservedShared = Sourced(reserved, if (reserved == 0) occupancyHeader else guide),
      sharedGranule = Sourced(granule, occupancyHeader)
    )
  }

  private def kib(n: Int): Int = n * 1024

  private def guideTable3(cc: String) =
    Source.Documented(s"CUDA C++ Programming Guide 11.8, Table 3, throughput of native arithmetic instructions for $cc")
  private def bestPracticesTable5(column: String) =
    Source.Documented(
      s"CUDA C++ Best Practices Guide 13, Table 5, throughput of native arithmetic instructions for $column"
    )
  private def guided(cc: String)(value: Double): Sourced[Double]     = Sourced(value, guideRates(cc))
  private def table3(cc: String)(value: Double): Sourced[Double]     = Sourced(value, guideTable3(cc))
  private def table5(column: String)(value: Double): Sourced[Double] = Sourced(value, bestPracticesTable5(column))
  private def rates(
      issues: Sourced[Double],
      fma: Sourced[Double],
      alu: Sourced[Double],
      mufu: Sourced[Double],
      fp64: Sourced[Double],
      tensor: Sourced[Double],
      loadStore: Sourced[Double] = Sourced(4.0, assumedL1)
  ): Throughput = Throughput(issues, fma, alu, mufu, fp64, tensor, loadStore, Sourced(1.0, sharedRate))

  private def schedulers(cc: String, count: Int): Sourced[Double] = Sourced(
    count.toDouble,
    Source.Documented(
      s"CUDA C++ Programming Guide 13, compute capability $cc: $count warp schedulers, each dispatching one " +
        "instruction per cycle"
    )
  )

  private def published(citation: String, measured: String)(value: Double) =
    Sourced(value, Source.Published(citation, measured))

  private val jiaTuring =
    "Jia et al., Dissecting the NVidia Turing T4 GPU via Microbenchmarking, arXiv:1903.07486, 2019"
  private val jiaVolta =
    "Jia et al., Dissecting the NVIDIA Volta GPU Architecture via Microbenchmarking, arXiv:1804.06826, 2018"
  private val meiChu = "Mei and Chu, Dissecting GPU Memory Hierarchy through Microbenchmarking, IEEE TPDS 2017"
  private val luo = "Luo et al., Benchmarking and Dissecting the Nvidia Hopper GPU Architecture, arXiv:2402.13499, 2024"
  private val mt4g     = "MT4G, arXiv:2511.05958, 2025"
  private val jarmusch = "Jarmusch et al., arXiv:2507.10789, 2025"

  private val keplerLine = Sourced(128, Source.Published(s"$jiaVolta, Table 3.1, L1 line size", "Tesla K80, GK210"))
  private val gk110Dram  = published(s"$meiChu, Figure 14, pattern P4", "GTX 780, GK110")(339)

  private def jia(measured: String, shared: Double, l1: Double, l2: Double, dram: Sourced[Double]) = Latency(
    published(s"$jiaTuring, Table 3.1", measured)(shared),
    Some(published(s"$jiaTuring, Table 3.1", measured)(l1)),
    Some(published(s"$jiaTuring, Table 3.1", measured)(l2)),
    dram
  )

  private def luoLatency(measured: String, shared: Double, l1: Double, l2: Double, dram: Double) = {
    def cited(value: Double) = published(s"$luo, Table IV", measured)(value)
    Latency(cited(shared), Some(cited(l1)), Some(cited(l2)), cited(dram))
  }

  private def estimatedLatency(basis: String, shared: Double, l1: Double, l2: Double, dram: Double) = {
    val source = Source.Estimate(basis)
    Latency(Sourced(shared, source), Some(Sourced(l1, source)), Some(Sourced(l2, source)), Sourced(dram, source))
  }

  private val nearestDramEstimate = Source.Estimate(
    "no DRAM latency for this chip in the cited tables; the GTX 980 figure of Mei and Chu (Figure 14, pattern P4 " +
      "with L1 off) as the nearest measured value"
  )

  private val keplerBankWidth = Source.Documented(
    "CUDA C++ Programming Guide 11.8, appendix K.3: 64 bits per bank for compute capability 3.x; " +
      "Jia et al., arXiv:1903.07486, Table 3.1 gives 8 bytes for Tesla K80, GK210"
  )

  val sm37: Architecture = Architecture(
    "sm_37",
    Global(Sourced(32, keplerSectors), keplerLine),
    Banks(Sourced(32, keplerBanks), Sourced(8, keplerBankWidth)),
    limits(
      "3.7",
      warps = 64,
      blocks = 16,
      registers = 131072,
      blockRegisters = 65536,
      partitions = 4,
      shared = kib(112),
      blockShared = kib(48),
      reserved = 0,
      granule = 256
    ),
    rates(
      Sourced(
        8.0,
        Source.Documented(
          "NVIDIA Kepler GK110/210 architecture whitepaper v1.1: four warp schedulers and eight instruction " +
            "dispatch units per SMX"
        )
      ),
      fma = table3("3.5 and 3.7")(192),
      alu = table3("3.5 and 3.7")(160),
      mufu = table3("3.5 and 3.7")(32),
      fp64 = table3("3.5 and 3.7")(64),
      tensor = Sourced(0.0, noTensor)
    ),
    jia(
      "Tesla K80, GK210",
      26,
      35,
      200,
      gk110Dram.copy(source =
        Source.Inherited("sm_35", "K80 DRAM latency is not in the cited tables; GK210 is a GK110 revision")
      )
    )
  )

  val sm35: Architecture = {
    val base = sm37.derived(
      "sm_35",
      "GK110 and GK210 share the Kepler SMX and its memory path; only register file and shared memory differ"
    )
    base.copy(
      limits = limits("3.5", 64, 16, 65536, 65536, 4, kib(48), kib(48), 0, 256),
      latency = base.latency.copy(
        l2 = Some(published(s"$meiChu, Figure 14, pattern P1 (L2 hit)", "GTX 780, GK110")(198)),
        dram = gk110Dram
      )
    )
  }.on(Card("GeForce GTX 780", 384, 1536L, Some(288.4), Some(12), Some(902)))

  val sm52: Architecture = Architecture(
    "sm_52",
    Global(Sourced(32, sectors), Sourced(128, sectors)),
    Banks(Sourced(32, banks), Sourced(4, banks)),
    limits(
      "5.2",
      warps = 64,
      blocks = 32,
      registers = 65536,
      blockRegisters = 65536,
      partitions = 4,
      shared = kib(96),
      blockShared = kib(48),
      reserved = 0,
      granule = 256
    ),
    rates(
      schedulers("5.2", count = 4),
      fma = table3("5.0, 5.2 and 5.3")(128),
      alu = table3("5.0, 5.2 and 5.3")(128),
      mufu = table3("5.0, 5.2 and 5.3")(32),
      fp64 = table3("5.0, 5.2 and 5.3")(4),
      tensor = Sourced(0.0, noTensor)
    ),
    jia(
      "Tesla M60, GM204",
      23,
      82,
      207,
      published(s"$meiChu, Figure 14, pattern P4 with L1 off", "GTX 980, GM204")(383)
    )
  ).on(Card("GeForce GTX 980", 256, 2048L, Some(224.0), Some(16), Some(1216)))

  val sm50: Architecture = sm52
    .derived("sm_50", "GM107 and GM204 are the same Maxwell SMM; only the shared memory size differs")
    .copy(limits = limits("5.0", 64, 32, 65536, 65536, 4, kib(64), kib(48), 0, 256))

  val sm53: Architecture = sm52
    .derived("sm_53", "Tegra X1 uses the Maxwell SMM of GM204 with smaller shared memory")
    .copy(limits = limits("5.3", 64, 32, 65536, 32768, 4, kib(64), kib(48), 0, 256))

  val sm60: Architecture = Architecture(
    "sm_60",
    Global(Sourced(32, sectors), Sourced(128, sectors)),
    Banks(Sourced(32, banks), Sourced(4, banks)),
    limits(
      "6.0",
      warps = 64,
      blocks = 32,
      registers = 65536,
      blockRegisters = 65536,
      partitions = 2,
      shared = kib(64),
      blockShared = kib(48),
      reserved = 0,
      granule = 256
    ),
    rates(
      schedulers("6.0", count = 2),
      fma = table3("6.0")(64),
      alu = table3("6.0")(64),
      mufu = table3("6.0")(16),
      fp64 = table3("6.0")(32),
      tensor = Sourced(0.0, noTensor)
    ),
    jia("Tesla P100, GP100", 24, 82, 234, Sourced(383.0, nearestDramEstimate))
  )

  val sm61: Architecture = Architecture(
    "sm_61",
    Global(Sourced(32, sectors), Sourced(128, sectors)),
    Banks(Sourced(32, banks), Sourced(4, banks)),
    limits(
      "6.1",
      warps = 64,
      blocks = 32,
      registers = 65536,
      blockRegisters = 65536,
      partitions = 4,
      shared = kib(96),
      blockShared = kib(48),
      reserved = 0,
      granule = 256
    ),
    rates(
      schedulers("6.1", count = 4),
      fma = table3("6.1 and 6.2")(128),
      alu = table3("6.1 and 6.2")(128),
      mufu = table3("6.1 and 6.2")(32),
      fp64 = table3("6.1 and 6.2")(4),
      tensor = Sourced(0.0, noTensor)
    ),
    jia("Tesla P4, GP104", 23, 82, 216, Sourced(383.0, nearestDramEstimate))
  ).on(Card("GeForce GTX 1080", 256, 2048L, Some(320.0), Some(20), Some(1733)))

  val sm62: Architecture = sm61
    .derived("sm_62", "Parker's GP10B is a GP10x SM with smaller shared memory")
    .copy(limits = limits("6.2", 64, 32, 65536, 32768, 4, kib(64), kib(48), 0, 256))

  private val voltaTensor = Source.Documented(
    "NVIDIA Tesla V100 GPU architecture whitepaper, 2017: 8 tensor cores per SM, 64 FP16 multiply-accumulates " +
      "per cycle each"
  )
  private val turingTensor = Source.Documented(
    "NVIDIA Turing GPU architecture whitepaper, 2018: 8 tensor cores per SM, 64 FP16 multiply-accumulates " +
      "per cycle each"
  )
  private val a100Tensor = Source.Documented(
    "NVIDIA A100 tensor core GPU architecture whitepaper, 2020: 4 tensor cores per SM, 256 dense FP16 " +
      "multiply-accumulates per cycle each"
  )
  private val hopperTensor = Source.Documented(
    "NVIDIA H100 tensor core GPU architecture whitepaper, 2022: twice the dense MMA rate of the A100 SM, " +
      "clock for clock"
  )

  val sm70: Architecture = Architecture(
    "sm_70",
    Global(Sourced(32, sectors), Sourced(128, sectors)),
    Banks(Sourced(32, banks), Sourced(4, banks)),
    limits(
      "7.0",
      warps = 64,
      blocks = 32,
      registers = 65536,
      blockRegisters = 65536,
      partitions = 4,
      shared = kib(96),
      blockShared = kib(96),
      reserved = 0,
      granule = 256
    ),
    rates(
      schedulers("7.0", count = 4),
      fma = table3("7.x")(64),
      alu = table3("7.x to 9.0")(64),
      mufu = guided("7.0")(16),
      fp64 = table3("7.x")(32),
      tensor = Sourced(512.0, voltaTensor)
    ),
    Latency(
      published(s"$jiaTuring, Table 3.1", "Tesla V100, GV100")(19),
      Some(published(s"$jiaTuring, Table 3.1", "Tesla V100, GV100")(28)),
      Some(published(s"$jiaTuring, Table 3.1", "Tesla V100, GV100")(193)),
      published(s"$jiaVolta, Figure 3.2 (L2 miss, TLB hit)", "Tesla V100, GV100")(375)
    )
  ).on(Card("Quadro GV100", 4096, 6144L, Some(870.0), Some(80), Some(1627)))

  val sm72: Architecture = {
    val base = sm70.derived("sm_72", "Xavier's GV10B is a Volta SM")
    base.copy(throughput = base.throughput.copy(fp64 = table3("7.x")(32.0)))
  }

  val sm75: Architecture = Architecture(
    "sm_75",
    Global(Sourced(32, sectors), Sourced(128, sectors)),
    Banks(Sourced(32, banks), Sourced(4, banks)),
    limits(
      "7.5",
      warps = 32,
      blocks = 16,
      registers = 65536,
      blockRegisters = 65536,
      partitions = 4,
      shared = kib(64),
      blockShared = kib(64),
      reserved = 0,
      granule = 256
    ),
    rates(
      schedulers("7.5", count = 4),
      fma = table3("7.x")(64),
      alu = guided("7.5")(64),
      mufu = guided("7.5")(16),
      fp64 = table3("7.5")(2),
      tensor = Sourced(512.0, turingTensor)
    ),
    Latency(
      published(s"$jiaTuring, Table 3.1", "Tesla T4, TU104")(19),
      Some(published(s"$jiaTuring, Table 3.1", "Tesla T4, TU104")(32)),
      Some(published(s"$jiaTuring, Table 3.1", "Tesla T4, TU104")(188)),
      published(s"$jiaTuring, Figure 3.5 (L2 miss, TLB hit)", "Tesla T4, TU104")(296)
    )
  ).on(Card("GeForce RTX 2080", 256, 4096L, Some(448.0), Some(46), Some(1710)))
    .copy(identity = Some(chip("TU104", 0x160, 0x4)))

  val sm80: Architecture = Architecture(
    "sm_80",
    Global(Sourced(32, sectors), Sourced(128, sectors)),
    Banks(Sourced(32, banks), Sourced(4, banks)),
    limits(
      "8.0",
      warps = 64,
      blocks = 32,
      registers = 65536,
      blockRegisters = 65536,
      partitions = 4,
      shared = kib(164),
      blockShared = kib(163),
      reserved = 1024,
      granule = 128
    ),
    rates(
      schedulers("8.0", count = 4),
      fma = table3("8.0")(64),
      alu = guided("8.0")(64),
      mufu = table3("8.0 to 9.0")(16),
      fp64 = table3("8.0")(32),
      tensor = Sourced(1024.0, a100Tensor)
    ),
    luoLatency("A100 PCIe", 29.0, 37.9, 261.5, 466.3)
  ).copy(identity = Some(chip("GA100", 0x170, 0x0)))

  private val adaPeak = Source.Probed(
    "ncu peak_sustained of lsu data-stage wavefronts (4 sectors each, global and shared) and of sm instructions " +
      "issued, one profile_memory launch (Nextcloud probe kit)",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 615.78.08",
    "CUDA 13.3, ncu 2026.2.1"
  )
  private val adaIdentity = Source.Probed(
    "driver tools device-info request (table 41ae717d kind 4, slot 9) and CUPTI private attributes 0x20000001 and 0x20000002",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 620.70.06",
    "CUDA 13.5, CUPTI 2026.3.1"
  )
  private val cudaGuide89        = Source.Documented("CUDA C++ Programming Guide 13, technical specifications for 8.9")
  private val cudaBestPractice89 =
    Source.Documented("CUDA C++ Best Practices Guide 13, coalesced access to global memory")

  private val adaRate = Source.Probed(
    "ffma, mufu, dfma and hmma rate kernels, 34 blocks of 256 threads, median of 10 repeats (Nextcloud probe kit)",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 615.78.08",
    "CUDA 13.3"
  )
  private val adaLatency = Source.Probed(
    "dependent chains timed with clock64, median of 10 launches (Nextcloud probe kit)",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 615.78.08",
    "CUDA 13.3"
  )
  private val adaLoads = Source.Probed(
    "sweep3 warp load width sweep (Nextcloud probe kit profile-soraws-uk-sm_89-rate)",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 615.78.08",
    "CUDA 13.3, nvcc"
  )

  private val adaFp64Constant = Source.Probed(
    "loop_stream_dfma sweep timed with clock64: 19.00 cycles per DFMA with a constant-bank addend at 8 and 16 " +
      "DFMA per trip (2026-11-11, median of 201 launches); the register form was then probed at 19.00 by the " +
      "straight-line SASS bracket, revising the earlier 16.00 estimate from a loop intercept",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 620.70.06",
    "CUDA 13.3"
  )

  private val adaFp64Rate = Source.Probed(
    "straight-line hand-assembled SASS probe of independent DMUL and DADD: 19.00 cycles per op from the slope of " +
      "8, 12 and 16 op blocks on the RTX 4060 Ti (sm_89, median of three launches)",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 620.70.06",
    "CUDA 13.3, repository SASS assembler"
  )

  private val adaSharedFp64 = Source.Probed(
    "stream_dfma loop timed with clock64: one warp reaches 1.5 lanes per cycle, three times the 0.5 of one " +
      "partition's quarter of the 2 per multiprocessor (HardwareLoops stream_dfma, 2026-11-10)",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 620.70.06",
    "CUDA 13.3"
  )

  private val adaFp64Restart = Source.Probed(
    "lone-warp register DFMA loop timed with clock64: the 38-cycle per-trip intercept at N=8 and 16 is 21 above " +
      "the 17-cycle turn-around of the one-warp FFMA stream, the drain of the FP64 pipe at the back edge " +
      "(2026-11-13 probe, median of 201 launches)",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 620.70.06",
    "CUDA 13.3"
  )

  private val adaRedirect = Source.Probed(
    "FFMA loop sweep timed with clock64: 17.02 cycles per trip beyond the FFMA issues, of which 7 are " +
      "loop-control holds, leaving 10 for the taken back-edge (2026-11-10); " +
      "cubin stall patching confirms the 10 cycles run from the branch's issue: its own stall of 1, 5 or 15 changes " +
      "nothing and a body stall raised by s adds s (2026-11-20)",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 620.70.06",
    "CUDA 13.3"
  )

  private val adaL2 = Source.Probed(
    "cuCtxGetLimit over limit ids 0 to 9 on a fresh context",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 620.70.06",
    "CUDA UMD 13.5"
  )

  private val adaBarrierDrain = Source.Probed(
    "clock64 bracket of a BAR.SYNC followed by an LDS with 0, 1 or 4 ALU ops in between, 4096 trips, 40 repeats: " +
      "61 cycles whatever the gap, 5 more than the barrier completion alone; a store after a barrier measures 55",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 620.85.02",
    "CUDA 13.3 ptxas loop bodies, Gemstone SASS assembler, regenerated control words"
  )

  private val adaBarrierSkew = Source.Probed(
    "clock64 bracket of loops of 1, 2, 4 and 8 BAR.SYNC with hand-written SASS bodies, 4096 trips, 40 repeats: " +
      "2 cycles per warp sharing the block beyond the first, measured as wall time and divided by the active partitions",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 620.85.02",
    "CUDA 13.3 ptxas loop bodies, Gemstone SASS assembler, regenerated control words"
  )

  private val adaBarrierSync = Source.Probed(
    "clock64 bracket of loops of 1, 2, 4 and 8 BAR.SYNC with hand-written SASS bodies, 4096 trips, 8 repeats: " +
      "24 cycles per barrier at one warp per block, 2 more for each extra warp in the block",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 620.85.02",
    "CUDA 13.3 ptxas loop bodies, Gemstone SASS assembler, regenerated control words"
  )

  private val adaBarrierBlock = Source.Probed(
    "clock64 bracket of loops of 1, 2, 4 and 8 BAR.SYNC at 1 to 32 warps per block and 1 to 24 blocks per SM, " +
      "4096 trips: every warp of a block waits the sync cost plus the skew once, and the SM spends the larger of " +
      "7 cycles and the skew per warp on each block's barrier",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 620.85.02",
    "CUDA 13.3 nvdisasm listings, Gemstone SASS assembler, regenerated control words"
  )

  private val adaPersistingL2 = Source.Probed(
    "cuDeviceGetAttribute of CU_DEVICE_ATTRIBUTE_MAX_PERSISTING_L2_CACHE_SIZE, confirmed by the cuCtxSetLimit " +
      "and cuCtxGetLimit sweep of that limit on fresh contexts",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 620.70.06",
    "CUDA UMD 13.5"
  )

  val sm89: Architecture = Architecture(
    "sm_89",
    Global(Sourced(32, cudaBestPractice89), Sourced(128, cudaBestPractice89)),
    Banks(Sourced(32, cudaGuide89), Sourced(4, cudaGuide89)),
    limits(
      "8.9",
      warps = 48,
      blocks = 24,
      registers = 65536,
      blockRegisters = 65536,
      partitions = 4,
      shared = 102400,
      blockShared = 101376,
      reserved = 1024,
      granule = 128
    ),
    rates(
      Sourced(4.0, adaPeak),
      fma = guided("8.9")(128),
      alu = guided("8.9")(64),
      mufu = guided("8.9")(16),
      fp64 = guided("8.9")(2),
      tensor = Sourced(512.0, adaRate),
      loadStore = Sourced(4.0, adaPeak)
    ).copy(
      shared = Sourced(1.0, adaPeak),
      mufu = Sourced(16.0, adaRate),
      loads = Some(Sourced(0.5, adaLoads)),
      fp64 = Sourced(32.0 / 19.0, adaFp64Rate),
      fp64Constant = Some(Sourced(32.0 / 19.0, adaFp64Constant))
    ),
    Latency(
      Sourced(24.00, adaLatency),
      Some(Sourced(39.97, adaLatency)),
      Some(Sourced(269.46, adaLatency)),
      Sourced(628.29, adaLatency)
    ),
    sharedPipes = Map(Pipe.Fp64 -> adaSharedFp64),
    branchRedirect = Some(Sourced(10, adaRedirect)),
    barrierSync = Some(Sourced(24, adaBarrierSync)),
    barrierSkew = Some(Sourced(2, adaBarrierSkew)),
    barrierDrain = Some(Sourced(5, adaBarrierDrain)),
    barrierBlock = Some(Sourced(7, adaBarrierBlock)),
    pipeRestart = Map(Pipe.Fp64 -> Sourced(21, adaFp64Restart))
  ).on(
    Card("GeForce RTX 4060 Ti", 128, 32768L, Some(288.0), Some(34), Some(2535)),
    Some(
      L2Control(
        Sourced(23068672L, adaPersistingL2),
        Sourced(6291456L, adaL2),
        Sourced(64, adaL2)
      )
    ),
    Some(Sourced(131072L, cudaGuide89))
  ).copy(identity = Some(Identity(Sourced(0x190, adaIdentity), Sourced(0x6, adaIdentity), Sourced(0xa1, adaIdentity))))

  private val sm86FrontEnd = Source.Probed(
    "front-end probe on the RTX 3060 Laptop GPU: compiled FFMA loops of 1, 12, 16 and 32 bodies with the loop top " +
      "moved in 16-byte steps by bar.warp.sync padding, clock64 around a 4096-trip loop on one warp, min of 21 " +
      "launches after 5 warm-ups (2026-12-15): a taken back-edge costs 10 cycles from the issue of the branch, the " +
      "1-body loop taking 27.01 cycles with 17 of them in the SASS control fields, and a loop top in the last half " +
      "of the 128-byte line moves the trip by at most 2 cycles, so fetchLine and lineRedirect stay unset",
    "NVIDIA GeForce RTX 3060 Laptop GPU, sm_86, 30 SMs",
    "Linux, NVIDIA driver of sora-ci-xps9710",
    "CUDA 11.6.124, nvcc 11.6 device code"
  )

  private val sm86IssueOrder = Source.Probed(
    "same-SMSP wave placements timed with clock64: warps 0 and 4 of a block share SMSP 0 and agree within 0.02 " +
      "cycles per trip for a MUFU loop, so the youngest wave keeps the oldest's rate (min of 21 launches)",
    "NVIDIA GeForce RTX 3060 Laptop GPU, sm_86, 30 SMs",
    "Linux, NVIDIA driver of sora-ci-xps9710",
    "CUDA 11.6.124, nvcc 11.6 device code"
  )

  val sm86: Architecture = sm89
    .derived(
      "sm_86",
      "GA10x and AD10x share the 128 KiB L1 and shared memory, 128 FP32 lanes per SM and GDDR memory system"
    )
    .copy(
      limits = limits("8.6", 48, 16, 65536, 65536, 4, 102400, 101376, 1024, 128),
      identity = Some(chip("GA102", 0x170, 0x2)),
      barrierBlock = None,
      branchRedirect = Some(Sourced(10, sm86FrontEnd)),
      issueOrder = Some(Sourced(Architecture.IssueOrder.RoundRobin, sm86IssueOrder))
    )

  val sm87: Architecture = sm86
    .derived("sm_87", "Orin's GA10B is a GA10x SM")
    .copy(limits = limits("8.7", 48, 16, 65536, 65536, 4, kib(164), kib(163), 1024, 128))
    .copy(
      latency = estimatedLatency(
        "no published Orin measurement; the A100 row of Luo et al. as an Ampere order of magnitude",
        29.0,
        37.9,
        261.5,
        466.3
      ),
      identity = Some(chip("GA10B", 0x170, 0xb))
    )

  val sm88: Architecture = sm87
    .derived("sm_88", "sm_88 has no published specification; the neighbouring Ampere-class Tegra part is assumed")

  private val hopperRates = rates(
    schedulers("9.0", count = 4),
    fma = table3("8.6 to 9.0")(128),
    alu = guided("9.0")(64),
    mufu = table3("8.0 to 9.0")(16),
    fp64 = table3("9.0")(64),
    tensor = Sourced(2048.0, hopperTensor)
  )

  val sm90: Architecture = Architecture(
    "sm_90",
    Global(Sourced(32, sectors), Sourced(128, sectors)),
    Banks(Sourced(32, banks), Sourced(4, banks)),
    limits(
      "9.0",
      warps = 64,
      blocks = 32,
      registers = 65536,
      blockRegisters = 65536,
      partitions = 4,
      shared = kib(228),
      blockShared = kib(227),
      reserved = 1024,
      granule = 128
    ),
    hopperRates,
    luoLatency("H800 PCIe", 29.0, 40.7, 263.0, 478.8)
  ).copy(identity = Some(chip("GH100", 0x180, 0x0)))

  private val blackwellTensor = Source.Documented(
    "NVIDIA Blackwell Architecture Technical Brief V2.1, Table 3 (HGX B200, per GPU): FP16/BF16 tensor core " +
      "2.2 petaFLOPS dense and 4.5 with sparsity; 4096 is the rounded per-SM rate over 148 SMs at about 1.85 GHz"
  )

  val sm100: Architecture = {
    val base =
      sm90.derived("sm_100", "the Blackwell SM keeps the Hopper pipe widths and arithmetic throughput table row")
    base.copy(
      limits = limits("10.0", 64, 32, 65536, 65536, 4, kib(228), kib(227), 1024, 128),
      throughput = rates(
        schedulers("10.0", 4),
        fma = table5("9.0 and 10.0")(128),
        alu = guided("10.0")(64),
        mufu = table5("7.5 to 12.1")(16),
        fp64 = table5("10.0")(64),
        tensor = Sourced(4096.0, blackwellTensor)
      ),
      latency = estimatedLatency(
        "no published Blackwell measurement; the H800 row of Luo et al. as a Hopper-class order of magnitude",
        29.0,
        40.7,
        263.0,
        478.8
      )
    )
  }.on(Card("B200", 8192, 61440L)).copy(identity = Some(chip("GB100", 0x1a0, 0x0)))

  val sm101: Architecture = sm100
    .derived("sm_101", "same Blackwell SM; the resident block limit differs per cuda_occupancy.h")
    .copy(limits = limits("10.1", 64, 24, 65536, 65536, 4, kib(228), kib(227), 1024, 128))

  val sm103: Architecture = {
    val base = sm100.derived("sm_103", "same Blackwell SM")
    base.copy(
      limits = limits("10.3", 64, 32, 65536, 65536, 4, kib(228), kib(227), 1024, 128),
      throughput = base.throughput.copy(
        fp64 = Sourced(2.0, bestPracticesTable5("10.3"))
      ),
      identity = Some(chip("GB110", 0x1a0, 0x3))
    )
  }

  val sm110: Architecture = {
    val base = sm101.derived("sm_110", "sm_101 was renamed sm_110 in CUDA 13, the same SM")
    base.copy(
      limits = limits("11.0", 64, 24, 65536, 65536, 4, kib(228), kib(227), 1024, 128),
      throughput = base.throughput.copy(fp64 = Sourced(2.0, bestPracticesTable5("10.3 to 12.1")))
    )
  }

  private val consumerBlackwellTensor = Source.Documented(
    "NVIDIA RTX Blackwell GPU Architecture whitepaper v1.1, Table 4: RTX 5080 peak FP16 tensor 225.1 TFLOPS with " +
      "FP16 accumulate over 84 SMs at 2617 MHz, 512 multiply-accumulates per SM per cycle"
  )

  private val consumerBlackwellLatency = {
    val probed = Source.Probed(
      "profile_timing.cu, one warp: dependent LDS read chain and a cache-resident global load, min of 5 launches, " +
        "2026-12-12: 34.00 LDS cycles at stride 1, 43.97 cycles for one global load. The same probe's chase on the " +
        "same card, warmed over the set before timing, reads L2 339.2 from 256 KiB to 16 MiB (half of its 32 MiB L2), " +
        "396 at 32 MiB and DRAM 961.9 at 64 MiB at a steady 2.83 GHz SM clock; those are the laptop card's values, " +
        "not the RTX 5080's rows below",
      "RTX 5070 Laptop GPU, sm_120, sora-framework16",
      "NVIDIA 620.73.04",
      "CUDA 13.3, nvcc"
    )
    def cited(value: Double) = published(jarmusch, "GeForce RTX 5080")(value)
    Latency(Sourced(34.0, probed), Some(Sourced(43.97, probed)), Some(cited(358)), cited(876.7))
  }

  private val consumerBlackwellRedirect = Source.Probed(
    "FFMA loop sweep timed with clock64, one warp, 4096 trips, min of 21 launches: 12-FMA, 16-FMA and 32-FMA " +
      "loops take the sum of ptxas's encoded stalls before the branch plus 10 cycles, and a 1-FMA loop the same, " +
      "so the taken back-edge costs 10 after its issue whatever the branch's own stall (2026-12-14)",
    "RTX 5070 Laptop GPU, sm_120, sora-framework16",
    "NVIDIA 620.73.04",
    "CUDA 13.2, nvcc"
  )

  private val consumerBlackwellIssueOrder = Source.Probed(
    "two warps made to share one SMSP (warps 0 and 4 of a block, confirmed by the 5-warp run where only those two " +
      "halve their rate): equal per-warp spans for an FFMA pair and a MUFU pair, and the same equality with " +
      "warp 4 starting 2 us late, so no warp has priority and the partition serves them round robin (2026-12-14)",
    "RTX 5070 Laptop GPU, sm_120, sora-framework16",
    "NVIDIA 620.73.04",
    "CUDA 13.2, nvcc"
  )

  val sm120: Architecture = Architecture(
    "sm_120",
    Global(Sourced(32, sectors), Sourced(128, sectors)),
    Banks(Sourced(32, banks), Sourced(4, banks)),
    limits(
      "12.0",
      warps = 48,
      blocks = 24,
      registers = 65536,
      blockRegisters = 65536,
      partitions = 4,
      shared = 102400,
      blockShared = 101376,
      reserved = 1024,
      granule = 128
    ),
    rates(
      schedulers("12.0", count = 4),
      fma = table5("8.6 to 12.1")(128),
      alu = guided("12.0")(64),
      mufu = table5("7.5 to 12.1")(16),
      fp64 = table5("10.3 to 12.1")(2),
      tensor = Sourced(512.0, consumerBlackwellTensor)
    ),
    consumerBlackwellLatency
  ).on(Card("GeForce RTX 5080", 256, 65536L, Some(960.0), Some(84), Some(2617)))
    .copy(
      identity = Some(chip("GB203", 0x1b0, 0x3)),
      branchRedirect = Some(Sourced(10, consumerBlackwellRedirect)),
      issueOrder = Some(Sourced(IssueOrder.RoundRobin, consumerBlackwellIssueOrder))
    )

  val sm121: Architecture = sm120
    .derived("sm_121", "sm_121 is the same SM as sm_120 in a different package")

  private val nvidiaAll: Vec[Architecture] = Vec(
    sm35,
    sm37,
    sm50,
    sm52,
    sm53,
    sm60,
    sm61,
    sm62,
    sm70,
    sm72,
    sm75,
    sm80,
    sm86,
    sm87,
    sm88,
    sm89,
    sm90,
    sm100,
    sm101,
    sm103,
    sm110,
    sm120,
    sm121
  )

  private def llvm(what: String)         = Source.Documented(s"LLVM 23.1.0 AMDGPUBaseInfo and AMDGPU.td, $what")
  private def amdgpuTd(what: String)     = Source.Documented(s"LLVM 23.1.0 AMDGPU.td, $what")
  private def recalled(document: String) = Source.Estimate(s"recalled from $document; not read")
  private val rdna2Isa                   = "AMD RDNA2 Instruction Set Architecture reference guide, 2020"
  private val rdna1Isa = "AMD RDNA 1.0 Instruction Set Architecture reference guide, 25 September 2020"
  private val rdna1Lds = Source.Documented(
    s"$rdna1Isa, section 2.3.1: 128 kB of LDS per WGP in two sets of 32 banks of 4-byte entries, one set per " +
      "pair of SIMD32s, each bank a 1R/1W per clock RAM"
  )
  private val rdna2Lds = Source.Documented(
    s"$rdna2Isa, section 2.3.1: 128 kB of LDS per WGP in two sets of 32 banks of 4-byte entries, one set per " +
      "pair of SIMD32s, each bank a 1R/1W per clock RAM"
  )
  private val rdna1Issue = Source.Documented(
    s"$rdna1Isa, New Features of RDNA Devices: single-cycle instruction issue, one instruction per wave per " +
      "cycle, so one per SIMD32 across the four SIMD32s of a WGP"
  )
  private val rdnaWhitepaper = "AMD RDNA architecture whitepaper, 2019"
  private val rdnaSimdRate   = Source.Documented(
    s"$rdnaWhitepaper: four SIMD32s per dual compute unit, each a 32-lane vector ALU, 256 FLOPs per cycle"
  )
  private val rdnaIssue = Source.Documented(
    s"$rdnaWhitepaper: each SIMD32 decodes and issues an instruction every clock"
  )
  private val rdnaMufu = Source.Documented(
    s"$rdnaWhitepaper: 8-lane transcendental unit per SIMD32, a wavefront in four clock cycles"
  )
  private val gcnWhitepaper = "AMD Graphics Core Next architecture whitepaper, 2012"
  private val gcnIsa        = "AMD Graphics Core Next 3 Instruction Set Architecture reference guide, 2016"
  private val siIsa         = "AMD Southern Islands Series Instruction Set Architecture, 2012"
  private val gcn3Lds       = Source.Documented(s"$gcnIsa, lines 920-924: 32 banks of 4 bytes")
  private val gcn3Lines     = Source.Documented(s"$gcnIsa, lines 3645-3646: 64-byte L1 cache lines")
  private val siLds         = Source.Documented(
    s"$siIsa, section 9.3: 32 banks of 4-byte dwords, each bank 1R/1W per clock"
  )
  private val gcnFmaRate = Source.Documented(
    s"$gcnWhitepaper, compute unit: four SIMD16s, 128 floating-point operations per clock"
  )
  private val gcnAluRate = Source.Documented(
    s"$gcnWhitepaper, compute unit: four SIMD16s, one operation per work item per clock"
  )
  private val volcanicLds = amdgpuTd("FeatureAddressableLocalMemorySize65536 in FeatureVolcanicIslands, line 1501")
  private val rdna2Timing = Source.Probed(
    "profile_timing.hip, s_memtime around dependent chains on one wave32 (Nextcloud probe kit)",
    "Ryzen 9 9950X3D integrated GPU, gfx1036, run as gfx1030",
    "amdgpu, ROCm 7.1.1 runtime",
    "ROCm 7.1.1 hipcc"
  )

  private val mi210Latency = {
    def cited(value: Double) = published(s"$mt4g, Table III", "AMD Instinct MI210")(value)
    Latency(cited(55), Some(cited(125)), Some(cited(310)), cited(748))
  }

  private def rdnaProbeLatency(source: Source) = Latency(
    Sourced(54.0034, source),
    Some(Sourced(114.0037, source)),
    Some(Sourced(232.0237, source)),
    Sourced(595.7363, source)
  )

  private def gcnLimits(
      waves: Int,
      registers: Int,
      granule: Int,
      lds: Int,
      ldsGranule: Int,
      ldsSource: Source
  ): Limits = Limits(
    subgroups = Sourced(waves, llvm("getMaxWavesPerEU times getEUsPerCU")),
    workgroups = Sourced(16, llvm("getMaxWorkGroupsPerCU, the barrier limit of a CU")),
    workgroupCap = WorkgroupCap.MultiSubgroupWorkgroups,
    workgroupLanes = Sourced(1024, llvm("getMaxFlatWorkGroupSize")),
    partitions = Sourced(4, llvm("getEUsPerCU, lines 1196-1214, four SIMDs per CU")),
    partitionRegisters = Sourced(
      registers,
      llvm("getTotalNumVGPRs, lines 1429-1438, architectural VGPRs only, 256 per lane before gfx90a")
    ),
    registerGranule = Sourced(granule, llvm("getVGPRAllocGranule times the wavefront size")),
    laneRegisters = Sourced(registers / 64, llvm("getAddressableNumVGPRs")),
    workgroupRegisters = None,
    clusterLaunch = None,
    shared = Sourced(lds, ldsSource),
    workgroupShared = Sourced(lds, ldsSource),
    reservedShared = Sourced(0, llvm("no per-workgroup LDS reservation")),
    sharedGranule = Sourced(ldsGranule, llvm(s"getLdsDwGranularity, the $lds-byte LDS row"))
  )

  private def gcnThroughput(fp64: Sourced[Double], tensor: Sourced[Double]) = Throughput(
    issues = Sourced(
      1.0,
      Source.Estimate("the GCN whitepaper gives five issues per CU per cycle, not a per-SIMD slot count; 1 kept")
    ),
    fma = Sourced(64.0, gcnFmaRate),
    alu = Sourced(64.0, gcnAluRate),
    mufu = Sourced(
      16.0,
      Source.Estimate("assumed quarter rate of FP32 for transcendental VALU operations; no rate is cited")
    ),
    fp64 = fp64,
    tensor = tensor,
    loadStore = Sourced(
      1.0,
      Source.Estimate("the GCN whitepaper gives a full 64B L1D line read per hit but no sustained sector rate; 1 kept")
    ),
    shared = Sourced(
      1.0,
      Source.Estimate("the GCN3 ISA gives 32 banks of 4-byte dwords at 1R/1W per clock but no wavefront rate; 1 kept")
    )
  )

  private val noMatrix = Source.Documented("the ISA reference guide of this generation defines no matrix instructions")

  private def fp64Ratio(ratio: Int, basis: String) = Sourced(64.0 / ratio, Source.Estimate(basis))

  private val gcnSectors = Source.Documented(
    s"$gcnWhitepaper, vector memory: 64B L1 data and L2 cache lines, a full line read per hit"
  )

  private val radeonViiLatency = Source.Probed(
    "latency_tiers.hip, one lane pointer chase over a Fisher-Yates permutation of cache lines (64-byte lines), " +
      "the whole cycle walked once before the clock starts so every timed hop is warm, 4096 timed hops, min of 5: " +
      "L1 163.9 at 4 to 16 KiB; L2 plateau 293 to 299 from 32 KiB to 4 MiB, row 297.6 at 2 MiB; the step to 501 at " +
      "8 MiB shows an effective L2 of 4 MiB even though the runtime reports 8 MiB; DRAM 664 at 64 MiB, the final " +
      "plateau (662 to 664 from 16 MiB on). The dependent LDS read chain reads 60.00 cycles at stride 1 " +
      "(profile_timing.hip form) at a 1801 MHz clock; the chase row's clock reads 71.6 cycles per s_memrealtime " +
      "tick, the same ratio as the LDS row's 72.0",
    "AMD Radeon VII, gfx906",
    "amdgpu, Linux 7.3.8",
    "HIP 7.1.52802, clang 20.0.0.rocm"
  )

  private val radeonViiChain = Source.Probed(
    "t421_probe.hip dependent chains with 16 unrolled operations per back-edge, min of five launches of 1024 and " +
      "2048 operations on one wave: v_fma_f32 7.03, v_fma_f64 18.83 and v_exp_f32 39.04 cycles per operation",
    "AMD Radeon VII, gfx906",
    "amdgpu, Linux 7.3.8",
    "HIP 7.1.52802, clang 20.0.0.rocm"
  )

  private val radeonViiScalar = Source.Probed(
    "chain_sload, dependent s_load chain over a 2 KiB constant working set, 16 unrolled hops per back-edge, min of " +
      "five launches of 1024 and 2048 hops (2026-12-12)",
    "AMD Radeon VII, gfx906",
    "amdgpu, Linux 7.3.8",
    "HIP 7.1.52802, clang 20.0.0.rocm"
  )

  private val gfx906FrontEnd = Source.Probed(
    "front-end and offset probes: inline asm loops of 16 v_fma_f32, 4 v_fma_f64 or 8 v_rcp_f32 with the control " +
      "ahead of, after or through the body, and 48 kernels of 2 to 16 v_fma_f32 padded in 4-byte steps over 64 " +
      "bytes, timed with clock64 or s_memtime on one wave (1024 trips, median of 101 launches). On all 147 loop rows " +
      "every instruction issues for 4 cycles, or 16 for FP64 and MUFU from the throughput table; a taken back-edge " +
      "costs 16 cycles after the branch's own 4-cycle issue plus max(0, 16 - cost) for each 32-byte window the trip " +
      "runs past; a branch waits 8 cycles after the op that wrote its condition. 115 rows fit within 0.2 cycles and " +
      "32 offset-probe rows measure 2.0 to 2.1 cycles more",
    "AMD Radeon VII, gfx906",
    "amdgpu, Linux 7.3.8",
    "HIP 7.2.53211, clang 22.0.0.rocm"
  )

  private val gfx906IssueOrder = Source.Probed(
    "same-SIMD wave placements timed with clock64: with 8 and 16 waves of one workgroup the waves that report one " +
      "hw_id run successively 1.0, 1.7, 2.5 and 3.3 times the first group's time for a MUFU loop, and a FMA loop " +
      "steps the same way, so the oldest wave keeps its rate (median of 101 launches)",
    "AMD Radeon VII, gfx906",
    "amdgpu, Linux 7.3.8",
    "HIP 7.2.53211, clang 22.0.0.rocm"
  )

  private val gfx906WaveIssue = Source.Probed(
    "front-end probe: two extra independent s_add after a 16 v_fma_f32 body cost 8 cycles per trip and eight extra " +
      "cost 32, 4 cycles per scalar op, the same as a v_fma on a 16-lane SIMD with a wave64",
    "AMD Radeon VII, gfx906",
    "amdgpu, Linux 7.3.8",
    "HIP 7.2.53211, clang 22.0.0.rocm"
  )

  val gfx906: Architecture = Architecture(
    "gfx906",
    Global(Sourced(64, gcnSectors), Sourced(64, gcnSectors)),
    Banks(Sourced(32, llvm("FeatureLDSBankCount32 of ISA version 9.0")), Sourced(4, gcn3Lds)),
    gcnLimits(
      waves = 40,
      registers = 16384,
      granule = 256,
      lds = 65536,
      ldsGranule = 512,
      ldsSource = amdgpuTd("FeatureAddressableLocalMemorySize65536 in FeatureISAVersion9_0_Common, line 1735")
    ),
    gcnThroughput(
      Sourced(
        16.0,
        Source.Probed(
          "one-wave v_fma_f64 loops of 1, 2, 4 and 6 operations timed with clock64: 16 cycles per operation, " +
            "which is 64 lanes at 4 lanes per cycle, a quarter of the FP32 rate; the Radeon VII's 3.46 TFLOPS of " +
            "FP64 at 1.8 GHz over 60 CUs gives the same 16 lanes per cycle",
          "AMD Radeon VII, gfx906",
          "amdgpu, Linux 7.3.8",
          "HIP 7.2.53211, clang 22.0.0.rocm"
        )
      ),
      Sourced(0.0, noMatrix)
    ),
    Latency(
      Sourced(60.0, radeonViiLatency),
      Some(Sourced(163.88, radeonViiLatency)),
      Some(Sourced(297.55, radeonViiLatency)),
      Sourced(664.08, radeonViiLatency),
      Some(Sourced(61.7, radeonViiScalar))
    ),
    pipeLatency = Map(
      Pipe.Fma  -> Sourced(7, radeonViiChain),
      Pipe.Fp64 -> Sourced(19, radeonViiChain),
      Pipe.Mufu -> Sourced(39, radeonViiChain)
    ),
    branchRedirect = Some(Sourced(20, gfx906FrontEnd)),
    issueOrder = Some(Sourced(Architecture.IssueOrder.OldestFirst, gfx906IssueOrder)),
    waveIssueCycles = Some(Sourced(4.0, gfx906WaveIssue)),
    vectorIssueHold = Some(Sourced(true, gfx906FrontEnd)),
    fetch = Some(Fetch(Sourced(32, gfx906FrontEnd), Sourced(16, gfx906FrontEnd))),
    conditionLatency = Some(Sourced(8, gfx906FrontEnd))
  )

  private val gfx6Basis = "GFX6 keeps the GCN CU of four SIMD16s; only the LDS addressing and register file differ"

  private val gfx6Limits = gcnLimits(
    waves = 40,
    registers = 16384,
    granule = 256,
    lds = 32768,
    ldsGranule = 256,
    ldsSource = amdgpuTd("FeatureAddressableLocalMemorySize32768 in FeatureSouthernIslands, line 1467")
  )

  private def gfx6(name: String, ratio: Int, basis: String): Architecture =
    gfx906.derived(name, gfx6Basis).copy(
      limits = gfx6Limits,
      throughput = gfx906.throughput.copy(fp64 = fp64Ratio(ratio, basis)),
      shared = Banks(Sourced(32, llvm("FeatureLDSBankCount32 of ISA version 6.0")), Sourced(4, siLds))
    )

  private val consumerGcn = "consumer GCN parts run FP64 at 1/16 of FP32; the compute parts of this family are faster"

  val gfx600: Architecture = gfx6("gfx600", 4, "Tahiti runs FP64 at 1/4 of FP32")
  val gfx601: Architecture = gfx6("gfx601", 16, consumerGcn)
  val gfx602: Architecture = gfx6("gfx602", 16, consumerGcn)

  private val gfx7Limits = gcnLimits(
    waves = 40,
    registers = 16384,
    granule = 256,
    lds = 65536,
    ldsGranule = 512,
    ldsSource = amdgpuTd("FeatureAddressableLocalMemorySize65536 in FeatureSeaIslands, line 1483")
  )

  private def gfx7(name: String, banks: Int, ratio: Int, basis: String): Architecture =
    gfx906.derived(name, "GFX7 keeps the GCN CU of four SIMD16s; only LDS size and instruction set differ").copy(
      limits = gfx7Limits,
      throughput = gfx906.throughput.copy(fp64 = fp64Ratio(ratio, basis)),
      shared = Banks(
        Sourced(banks, llvm(s"FeatureLDSBankCount$banks of the ISA version of $name")),
        Sourced(4, gcn3Lds)
      )
    )

  val gfx700: Architecture = gfx7("gfx700", banks = 32, ratio = 16, basis = consumerGcn)
  val gfx701: Architecture =
    gfx7(
      "gfx701",
      banks = 32,
      ratio = 8,
      basis = "Hawaii runs FP64 at 1/8 of FP32 on consumer boards and 1/2 on compute boards"
    )
  val gfx702: Architecture = gfx7("gfx702", banks = 16, ratio = 16, basis = consumerGcn)
  val gfx703: Architecture = gfx7("gfx703", banks = 16, ratio = 16, basis = consumerGcn)
  val gfx704: Architecture = gfx7("gfx704", banks = 32, ratio = 16, basis = consumerGcn)
  val gfx705: Architecture = gfx7("gfx705", banks = 16, ratio = 16, basis = consumerGcn)

  private def gfx8(name: String, banks: Int): Architecture = {
    val base = gfx906.derived(name, "GFX8 keeps the GCN CU of four SIMD16s with 64 KiB of LDS")
    base.copy(
      limits = base.limits.copy(
        shared = Sourced(65536, volcanicLds),
        workgroupShared = Sourced(65536, volcanicLds)
      ),
      global = base.global.copy(lineBytes = Sourced(64, gcn3Lines)),
      throughput = gfx906.throughput.copy(fp64 = fp64Ratio(16, consumerGcn)),
      shared = Banks(
        Sourced(banks, llvm(s"FeatureLDSBankCount$banks of the ISA version of $name")),
        Sourced(4, gcn3Lds)
      )
    )
  }

  private val rx550Tiers = Source.Probed(
    "probe.cl on one lane: a warmed line-granular chase over a full permutation cycle (64-byte lines, the whole " +
      "cycle walked once before s_memtime), min of 15 launches of 8192 hops: L1 185.3 at 4 to 16 KiB; a second " +
      "plateau of 260.1 from 32 to 256 KiB; the L2 capacity lies between 256 and 512 KiB (512 KiB reads 580 to " +
      "600, 1 MiB 968); DRAM 957.2 at 64 MiB (917.0 at 16 and 32 MiB, the TLB cost of the larger set). The " +
      "dependent LDS read chain reads 60.02 cycles at stride 1. s_memtime reads 42.42 cycles per s_memrealtime " +
      "tick whether the card reports 734 or 1071 MHz, so it is a fixed domain; the shader clock was forced high " +
      "(1071 MHz) for these runs",
    "AMD Radeon RX 550, gfx803, 8 compute units",
    "amdgpu, Linux 7.3.8",
    "clang 23.1.6, ROCr 5.7.1 (plain HSA dispatch)"
  )

  private val rx550Chain = Source.Probed(
    "probe2.cl dependent chains, 16 unrolled operations per back-edge, one wave, min of launches: v_mul_f32 4.98 " +
      "and its VOP3 form v_mul_f32_e64 5.88, v_add_f32 4.98 and v_add_f32_e64 5.87, v_mad_f32 5.87, v_mul_f32 " +
      "plus v_exp_f32 21.8, v_fma_f32 16.99 and v_fma_f64 64.97 cycles per operation. The VOP3 encodings cost " +
      "about one cycle more than their VOP2 forms, so the 17 of v_fma_f32 is not an encoding cost but a quarter rate: " +
      "LLVM gives gfx803 no FeatureFastFMAF32 (AMDGPU.td line 75; FeatureISAVersion8_0_3 at line 1718 adds it " +
      "nowhere, while FeatureISAVersion8_0_1 at line 1708 sets it)",
    "AMD Radeon RX 550, gfx803, 8 compute units",
    "amdgpu, Linux 7.3.8",
    "clang 23.1.6, ROCr 5.7.1 (plain HSA dispatch)"
  )

  private val rx550Scalar = Source.Probed(
    "probe.cl chain over a 2 KiB constant working set (index = in[index & 511]), 16 unrolled hops per back-edge, " +
      "one wave: 36.8 cycles per hop. The same kernel on the Radeon VII reads 48.5",
    "AMD Radeon RX 550, gfx803, 8 compute units",
    "amdgpu, Linux 7.3.8",
    "clang 23.1.6, ROCr 5.7.1 (plain HSA dispatch)"
  )

  private val rx550Rates = Source.Probed(
    "probe2.cl peak rate kernels at 128 waves, s_memtime around 16000 operations per wave: v_mul_f32 487.2 lane " +
      "results per cycle over the card, 60.9 per CU of the eight; v_mul_f32_e64 478.1 (59.8); v_add_f32 487.2 " +
      "(60.9); v_add_f32_e64 478.1 (59.8); v_mad_f32 478.1 (59.8); v_xor_b32 486.7 (60.8); v_exp_f32 127.1 " +
      "(15.9); v_fma_f32 126.4 (15.8), a quarter of the other FP32 forms. v_fma_f64 reaches 4.0 per CU by 64 waves; " +
      "a sweep at 96 to 256 waves does not raise it, and the larger counts only report one wave's window rather " +
      "than the whole kernel's, so they are not a rate",
    "AMD Radeon RX 550, gfx803, 8 compute units",
    "amdgpu, Linux 7.3.8",
    "clang 23.1.6, ROCr 5.7.1 (plain HSA dispatch)"
  )

  private val rx550FmaF32 = Source.Probed(
    "probe2.cl dependent chains and peak rate kernels (card left the 7950x on 2026-12-08, probe committed " +
      "2026-12-14): v_fma_f32 16.99 cycles in a dependent chain and 15.8 lane results per CU per cycle at 128 " +
      "waves, against 59.8 for v_mad_f32",
    "AMD Radeon RX 550, gfx803, 8 compute units",
    "amdgpu, Linux 7.3.8",
    "clang 23.1.6, ROCr 5.7.1 (plain HSA dispatch)"
  )

  val gfx801: Architecture = gfx8("gfx801", banks = 32)
  val gfx802: Architecture = gfx8("gfx802", banks = 32)
  val gfx803: Architecture = {
    val base = gfx8("gfx803", banks = 32)
    base.copy(
      throughput = base.throughput.copy(
        fma = Sourced(59.8, rx550Rates),
        alu = Sourced(60.8, rx550Rates),
        mufu = Sourced(15.9, rx550Rates)
      ),
      latency = Latency(
        Sourced(60.02, rx550Tiers),
        Some(Sourced(185.28, rx550Tiers)),
        Some(Sourced(260.08, rx550Tiers)),
        Sourced(957.2, rx550Tiers),
        Some(Sourced(36.8, rx550Scalar))
      ),
      pipeLatency = Map(
        Pipe.Fma  -> Sourced(6, rx550Chain),
        Pipe.Fp64 -> Sourced(65, rx550Chain),
        Pipe.Mufu -> Sourced(22, rx550Chain)
      ),
      instructionForms = Map(
        "v_fma_f32" -> InstructionForm(
          latency = Some(Sourced(17, rx550FmaF32)),
          rate = Some(Sourced(15.8, rx550FmaF32))
        )
      )
    )
  }
  val gfx805: Architecture = gfx802.derived(
    "gfx805",
    "LLVM gives gfx805 the feature set of gfx802 (GCNProcessors.td 143); the CU is assumed to match, not checked"
  )
  val gfx810: Architecture = gfx8("gfx810", banks = 16)

  private def gfx9(name: String): Architecture =
    gfx906.derived(name, "Vega parts share the GFX9 CU; FP64 runs at 1/16 of FP32 outside gfx906").copy(
      throughput = gfx906.throughput.copy(fp64 = fp64Ratio(16, consumerGcn))
    )

  val gfx900: Architecture = gfx9("gfx900")
  val gfx902: Architecture = gfx900.derived(
    "gfx902",
    "LLVM gives gfx902 the feature set of gfx900 (GCNProcessors.td 167); the CU is assumed to match, not checked"
  )
  val gfx904: Architecture = gfx9("gfx904")
  val gfx909: Architecture = gfx900.derived(
    "gfx909",
    "LLVM gives gfx909 the feature set of gfx900 (GCNProcessors.td 183); the CU is assumed to match, not checked"
  )
  val gfx90c: Architecture = gfx9("gfx90c")

  private val mi100Doc = "AMD Instinct MI100 microarchitecture, ROCm 10.2.0 documentation"
  private val mi250Doc = "AMD Instinct MI250 microarchitecture, ROCm 10.2.0 documentation"
  private val mi300Doc = "AMD Instinct MI300 microarchitecture, ROCm 10.2.0 documentation"
  private val mi350Doc = "AMD Instinct MI350 microarchitecture, ROCm 10.2.0 documentation"

  private val mi100Tensor = Source.Documented(
    s"$mi100Doc: Matrix FP16 1024 FLOPS/clock/CU, 184.6 TFLOPS peak"
  )
  private val mi200Tensor = Source.Documented(
    s"$mi250Doc: Matrix FP16 1024 FLOPS/clock/CU, 362.1 TFLOPS peak"
  )
  private val mi300Tensor = Source.Documented(
    s"$mi300Doc: Matrix FP16 2048 FLOPS/clock/CU, 1307.4 TFLOPS peak"
  )
  private val mi350Tensor = Source.Documented(
    s"$mi350Doc: 16-bit matrix execution resources are twice CDNA3's, so 4096 FLOPS/clock/CU from the 2048 of MI300"
  )

  val gfx908: Architecture = gfx906
    .derived("gfx908", "CDNA1 keeps the GFX9 CU and adds matrix cores")
    .copy(
      throughput = gfx906.throughput.copy(
        fp64 = Sourced(
          32.0,
          Source.Documented(
            s"$mi100Doc: Vector FP64 64 FLOPS/clock/CU against 128 for FP32, 11.5 TFLOPS peak"
          )
        ),
        tensor = Sourced(512.0, mi100Tensor)
      )
    )

  private val cdna2Limits = gcnLimits(
    waves = 32,
    registers = 32768,
    granule = 512,
    lds = 65536,
    ldsGranule = 512,
    ldsSource = llvm("getLocalMemorySize")
  )
    .copy(laneRegisters = Sourced(512, llvm("getTotalNumVGPRs, 512 unified VGPRs and AGPRs on gfx90a")))

  val gfx90a: Architecture = gfx908
    .derived("gfx90a", "CDNA2 keeps the CDNA1 CU with a unified 512-entry register file and eight waves per SIMD")
    .copy(
      limits = cdna2Limits,
      throughput = gfx908.throughput.copy(
        fp64 = Sourced(
          64.0,
          Source.Documented(
            s"$mi250Doc: Vector FP64 128 FLOPS/clock/CU, equal to vector FP32; the MI250X peak is 47.9 TFLOPS"
          )
        ),
        tensor = Sourced(512.0, mi200Tensor)
      ),
      latency = mi210Latency
    )
    .on(Card("Instinct MI210", 4096, 8192L))

  private val cdna3Lines = recalled("AMD CDNA 3 architecture whitepaper, 2023: 128-byte vector L1 cache lines")

  val gfx942: Architecture = gfx90a
    .derived("gfx942", "CDNA3 keeps the CDNA2 CU, register file and wave limits")
    .copy(
      global = Global(Sourced(128, cdna3Lines), Sourced(128, cdna3Lines)),
      throughput = gfx90a.throughput.copy(
        fp64 = Sourced(
          64.0,
          Source.Documented(s"$mi300Doc: Vector FP64 128 FLOPS/clock/CU, 81.7 TFLOPS peak")
        ),
        tensor = Sourced(1024.0, mi300Tensor)
      )
    )
    .on(Card("Instinct MI300X", 8192, 32768L))

  private val gfx940Basis =
    "values are those of gfx942; LLVM dropped this processor between llvmorg-20-init and 22.1.8, " +
      "and the decoder keeps it for older code objects"

  val gfx940: Architecture = gfx942.derived("gfx940", gfx940Basis)
  val gfx941: Architecture = gfx942.derived("gfx941", gfx940Basis)

  val gfx950: Architecture = gfx942
    .derived("gfx950", "CDNA4 keeps the CDNA3 CU and register file; LDS, matrix rate and LDS bandwidth grow")
    .copy(
      limits = cdna2Limits.copy(
        shared = Sourced(163840, llvm("FeatureAddressableLocalMemorySize163840")),
        workgroupShared = Sourced(163840, llvm("FeatureAddressableLocalMemorySize163840")),
        sharedGranule = Sourced(1280, llvm("getLdsDwGranularity, 320 dwords"))
      ),
      throughput = gfx942.throughput.copy(
        fp64 = Sourced(
          64.0,
          Source.Estimate(
            s"$mi350Doc gives MI355X vector FP64 78.6 TFLOPS but no per-clock rate or clock; 64 kept from CDNA3"
          )
        ),
        tensor = Sourced(2048.0, mi350Tensor),
        shared = Sourced(
          2.0,
          Source.Documented(s"$mi350Doc: the CDNA4 LDS doubles the read bandwidth of the prior generation")
        )
      )
    )
    .on(Card("Instinct MI350X", 8192, 32768L))

  private def rdnaLimits(
      waves: Int,
      registers: Int,
      granule: Int,
      generation: String
  ): Limits = Limits(
    subgroups = Sourced(waves, llvm(s"getMaxWavesPerEU times four SIMDs of a WGP, $generation")),
    workgroups = Sourced(32, llvm("getMaxWorkGroupsPerCU, the barrier limit of a WGP")),
    workgroupCap = WorkgroupCap.MultiSubgroupWorkgroups,
    workgroupLanes = Sourced(1024, llvm("getMaxFlatWorkGroupSize")),
    partitions = Sourced(4, llvm("getEUsPerCU, lines 1196-1214")),
    partitionRegisters = Sourced(registers, llvm(s"getTotalNumVGPRs times the wave32 size, $generation")),
    registerGranule = Sourced(granule, llvm(s"getVGPRAllocGranule times the wave32 size, $generation")),
    laneRegisters = Sourced(256, llvm("getAddressableNumVGPRs")),
    workgroupRegisters = None,
    clusterLaunch = None,
    shared = Sourced(131072, llvm("getLocalMemorySize, 131072 in WGP mode, lines 1172-1182")),
    workgroupShared = Sourced(65536, llvm("getAddressableLocalMemorySize")),
    reservedShared = Sourced(0, llvm("no per-workgroup LDS reservation")),
    sharedGranule = Sourced(512, llvm("getLdsDwGranularity"))
  )

  private val rdna2Base: Architecture = Architecture(
    "gfx1030",
    Global(
      Sourced(
        128,
        Source.Estimate(
          "the RDNA whitepaper gives a 128-byte L0 line read in full; no separate sector size is stated, so 128 kept"
        )
      ),
      Sourced(
        128,
        Source.Estimate("the RDNA2 ISA reference gives no cache line size; 128 kept from the RDNA whitepaper's L0 line")
      )
    ),
    Banks(Sourced(32, rdna2Timing), Sourced(4, rdna2Lds)),
    rdnaLimits(waves = 64, registers = 32768, granule = 512, generation = "gfx10.3"),
    Throughput(
      issues = Sourced(4.0, rdnaIssue),
      fma = Sourced(128.0, rdnaSimdRate),
      alu = Sourced(128.0, rdnaSimdRate),
      mufu = Sourced(32.0, rdnaMufu),
      fp64 = Sourced(
        8.0,
        recalled(
          "AMD Radeon RX 6900 XT specification: FP64 at 1/16 of the FP32 rate; " +
            "1.44 TFLOPS over 40 WGPs at 2.25 GHz gives 8 per WGP"
        )
      ),
      tensor = Sourced(0.0, amdgpuTd("FeatureISAVersion10_3_0, lines 1970-1981 (partial read), has no WMMA feature")),
      loadStore = Sourced(
        2.0,
        Source.Estimate(
          "the RDNA whitepaper gives one 128-byte L0 line per SIMD per clock; the sector count it covers is not " +
            "stated, so 2 kept"
        )
      ),
      shared = Sourced(
        2.0,
        rdna2Lds
      )
    ),
    rdnaProbeLatency(Source.Estimate("gfx1036 probe on the Ryzen 9 9950X3D integrated GPU; gfx1030 not probed")),
    addressLanes = Some(Sourced(32, Source.Estimate("gfx1036 probe of loads and LDS reads; gfx1030 not probed")))
  )

  val gfx1030: Architecture = rdna2Base.on(Card("Radeon RX 6800", 256, 4096L, Some(512.0), Some(60), Some(2105)))

  private val gfx1036Rate = Source.Probed(
    "fma_f64 rate kernel, 8 chains, 1024 threads per WGP, median of 10 launches (Nextcloud probe kit)",
    "Ryzen 9 9950X3D integrated GPU, gfx1036, one WGP",
    "amdgpu, ROCm 7.1.1 runtime",
    "HIP 7.1.52802, clang 20.0.0.rocm"
  )
  private val gfx1036Latency = Source.Probed(
    "dependent chains timed with clock64 over 4096 hops, median of 10 launches (Nextcloud probe kit)",
    "Ryzen 9 9950X3D integrated GPU, gfx1036, one WGP",
    "amdgpu, ROCm 7.1.1 runtime",
    "HIP 7.1.52802, clang 20.0.0.rocm"
  )

  private val gfx1036Chain = Source.Probed(
    "dependent v_fma_f32 chains of 16, 32 and 64 timed with clock64 on one wave: 5.00 cycles per dependent op " +
      "(2026-11-10, median of 201 launches each)",
    "Ryzen 9 9950X3D integrated GPU, gfx1036, one WGP",
    "Linux 7.2.15 amdgpu",
    "ROCm 7.2 hipcc"
  )

  private val gfx1036Redirect = Source.Probed(
    "taken s_cbranch back-edge of a loop crossing a 64-byte line, fitted with the other front-end constants to the " +
      "360 calibration cells of the 2026-11-15 layout, loop-control and back-edge probes: mean error 1.69 cycles, " +
      "worst 9.0, 96 further layout cells held out with mean error 1.85 and worst 7.1",
    "Ryzen 9 9950X3D integrated GPU, gfx1036, one WGP",
    "Linux 7.3.3 amdgpu",
    "ROCm 7.2 hipcc"
  )

  private val gfx1036FrontEnd = Source.Probed(
    "385 inline asm loops of 4 to 16 v_fma_f32, 4 v_fma_f64 or 8 v_rcp_f32 with the control ahead of, after or " +
      "through the body at loop-top offsets of 0 to 124 bytes, whose cycles per trip step by 12 where the loop " +
      "crosses a 64-byte line, with the loop-control and back-edge probes; line redirect 11, condition latency 11, " +
      "scalar op after a v_fma 3 and one-op pipe queues fitted to the 360 calibration cells " +
      "(2026-11-15)",
    "Ryzen 9 9950X3D integrated GPU, gfx1036, one WGP",
    "Linux 7.3.3 amdgpu",
    "ROCm 7.2 hipcc"
  )

  private val gfx1036Issue = Source.Probed(
    "independent v_fma_f32 chains of 16, 32 and 64 timed with clock64 on one wave, " +
      "linear fit over chain count gives 1.00 cycle per FMA (2026-11-10, median of 202 launches each)",
    "Ryzen 9 9950X3D integrated GPU, gfx1036, one WGP",
    "Linux 7.2.15 amdgpu",
    "ROCm 7.2 hipcc"
  )

  private val gfx1036IssueOrder = Source.Probed(
    "same-SIMD wave placements with clock64: the oldest of 2, 4 and 8 waves keeps its lone MUFU, DFMA and FFMA " +
      "rate while the youngest is 1.5 to 5.5 times slower, and delayed starts are not equalised " +
      "(2026-11-13, median of 201 launches each)",
    "Ryzen 9 9950X3D integrated GPU, gfx1036, one WGP",
    "Linux 7.2.15 amdgpu",
    "ROCm 7.2 hipcc"
  )

  private val gfx1036Cache = Source.Probed(
    "rocminfo cache info of the integrated GPU: L1 16 KB, L2 256 KB, 128-byte cache line",
    "Ryzen 9 9950X3D integrated GPU, gfx1036, one WGP",
    "amdgpu, ROCm 7.2 runtime",
    "rocminfo, 2026-12-10"
  )

  private val gfx1036Scalar = Source.Probed(
    "dependent s_load chain over a 2 KiB constant working set, 16 unrolled hops per back-edge, min of five launches " +
      "(2026-12-12)",
    "Ryzen 9 9950X3D integrated GPU, gfx1036, one WGP",
    "amdgpu, ROCm 7.2 runtime",
    "HIP 7.2 hipcc"
  )

  private val gfx1036AddressPass = Source.Probed(
    "64 independent global_load_dword or ds_read_b32 per loop, 1 to 16 waves on one SIMD: a wave32 instruction takes " +
      "1.02 to 1.06 cycles and a wave64 one 2.03 to 2.09 with 16 waves (2026-12-24, median of 201 launches)",
    "Ryzen 9 7950X integrated GPU, gfx1036, one WGP",
    "amdgpu, ROCm 7.1.1 runtime",
    "HIP 7.1.52802, clang 20"
  )

  private val gfx1036SharedReadIssue = Source.Probed(
    "64 ds_read_b32 and 64 s_add_u32 interleaved, 1 to 8 waves on one SIMD: 2 waves each end after 192 cycles per " +
      "trip, as 1 wave does, so 264 instructions issue in 192 cycles (2026-12-24, median of 201 launches)",
    "Ryzen 9 7950X integrated GPU, gfx1036, one WGP",
    "amdgpu, ROCm 7.1.1 runtime",
    "HIP 7.1.52802, clang 20"
  )

  val gfx1036: Architecture = rdna2Base.copy(
    name = "gfx1036",
    throughput = rdna2Base.throughput.copy(fp64 = Sourced(8.0, gfx1036Rate)),
    latency = rdnaProbeLatency(gfx1036Latency).copy(scalar = Some(Sourced(46.9, gfx1036Scalar))),
    memory = Some(
      Architecture.Memory(
        Architecture.Sourced(128, Architecture.Source.Estimate("the 9950X3D's dual-channel DDR5 interface")),
        Architecture.Sourced(262144L, gfx1036Cache),
        None,
        Some(Architecture.Sourced(16384L, gfx1036Cache))
      )
    ),
    pipeLatency = Map(Pipe.Fma -> Sourced(5, gfx1036Chain)),
    waveIssueCycles = Some(Sourced(1.0, gfx1036Issue)),
    branchRedirect = Some(Sourced(23, gfx1036Redirect)),
    issueOrder = Some(Sourced(Architecture.IssueOrder.OldestFirst, gfx1036IssueOrder)),
    fetchLine = Some(Sourced(64, gfx1036FrontEnd)),
    lineRedirect = Some(Sourced(11, gfx1036FrontEnd)),
    conditionLatency = Some(Sourced(11, gfx1036FrontEnd)),
    scalarAfter = Map(Pipe.Fma -> Sourced(3, gfx1036FrontEnd)),
    pipeQueue = Map(Pipe.Fp64 -> Sourced(1, gfx1036FrontEnd), Pipe.Mufu -> Sourced(1, gfx1036FrontEnd)),
    addressLanes = Some(Sourced(32, gfx1036AddressPass)),
    sharedReadBesideScalar = Some(Sourced(true, gfx1036SharedReadIssue))
  )

  private def rdna2(name: String): Architecture =
    gfx1030.derived(
      name,
      "RDNA2 parts share the gfx1030 WGP, L0 cache and LDS design and differ in WGP count; " +
        "chip mapping recalled from the Wikipedia Radeon RX 6000 series page, not read"
    )

  val gfx1031: Architecture =
    rdna2("gfx1031").on(Card("Radeon RX 6700 XT", 192, 3072L, Some(384.0), Some(40), Some(2581)))
  val gfx1032: Architecture = rdna2("gfx1032")
  val gfx1033: Architecture = rdna2("gfx1033")
  private val z16Gfx1034Lds = Source.Probed(
    "profile_timing.hip on one wave32: dependent LDS read chain over 4096 hops, min of 5 launches, 2026-12-11: " +
      "49.00 cycles at stride 1 and 33, 79.99 at stride 32 (32 banks)",
    "AMD Radeon RX 6550M, gfx1034, 16 compute units",
    "amdgpu, Linux 7.3.8",
    "HIP 7.2.53211, clang 22.0.0.rocm"
  )

  private val z16Gfx1034Tiers = Source.Probed(
    "latency_tiers.hip, one lane pointer chase over a Fisher-Yates permutation of 128-byte cache lines, the whole " +
      "cycle walked once before the clock starts so every timed hop is warm, 4096 timed hops, min of 5: L1 104.8 " +
      "at 4 to 16 KiB; L2 plateau 227 to 230 from 256 KiB to 1 MiB, row 228.5 at 512 KiB, half of the 1 MiB L2; " +
      "438 to 441 from 2 to 16 MiB, the 16 MiB infinity cache the model does not have; DRAM 814.5 at 64 MiB, the " +
      "plateau from 32 MiB. The first-touch chase this replaces measured memory at every size above 64 KiB, so its " +
      "L2 301.93 was a mix and its DRAM 657.51 fell between the infinity cache and DRAM",
    "AMD Radeon RX 6550M, gfx1034, 16 compute units",
    "amdgpu, Linux 7.3.8",
    "HIP 7.1.52802, clang 20.0.0.rocm"
  )

  private val gfx1034FrontEnd = Source.Probed(
    "front-end probe of 2026-12-15: 16 v_fma_f32, 4 v_fma_f64 or 8 v_rcp_f32 inline asm loops with the control " +
      "ahead of, after or through the body and the loop top moved in 4-byte steps by s_nop padding, timed with " +
      "clock64 on one wave (1024 trips, median of 101 launches); fitted to 39 loop rows: fetch line 64, line " +
      "redirect 13, branch redirect 25 and condition latency 8 (mean 2.3 percent, worst 7.6 percent); holding out " +
      "the layout rows and fitting the control rows alone gives the same line redirect and condition latency, with " +
      "a branch redirect of 24, and the layout rows then score 3.0 percent mean and 8.3 percent worst",
    "AMD Radeon RX 6550M, gfx1034, 16 compute units",
    "amdgpu, Linux 7.3.8",
    "HIP 7.2.53211, clang 22.0.0.rocm"
  )

  private val gfx1034IssueOrder = Source.Probed(
    "same-SIMD wave placements timed with clock64: 2, 4 and 8 waves agree within 4 percent for a MUFU loop, so " +
      "the youngest keeps the oldest's rate (min of 21 launches)",
    "AMD Radeon RX 6550M, gfx1034, 16 compute units",
    "amdgpu, Linux 7.3.8",
    "HIP 7.2.53211, clang 22.0.0.rocm"
  )

  val gfx1034: Architecture = {
    val base = rdna2("gfx1034")
    base.copy(
      latency = Latency(
        Sourced(49.0, z16Gfx1034Lds),
        Some(Sourced(104.81, z16Gfx1034Tiers)),
        Some(Sourced(228.54, z16Gfx1034Tiers)),
        Sourced(814.45, z16Gfx1034Tiers)
      ),
      branchRedirect = Some(Sourced(25, gfx1034FrontEnd)),
      issueOrder = Some(Sourced(Architecture.IssueOrder.RoundRobin, gfx1034IssueOrder)),
      fetchLine = Some(Sourced(64, gfx1034FrontEnd)),
      lineRedirect = Some(Sourced(13, gfx1034FrontEnd)),
      conditionLatency = Some(Sourced(8, gfx1034FrontEnd))
    )
  }
  val gfx1035: Architecture = rdna2("gfx1035")

  private val bc250Lds = Source.Probed(
    "profile_timing.hip on one wave32: dependent LDS read chain over 4096 hops, min of 5 launches, 2026-12-11: " +
      "52.02 cycles at stride 1 and 33, 83.00 at stride 32 (32 banks)",
    "AMD BC-250, gfx1010, 40 compute units",
    "amdgpu, Linux 7.3.8",
    "HIP 7.2.53211, clang 22.0.0.rocm"
  )

  private val bc250Tiers = Source.Probed(
    "latency_tiers.hip, one lane pointer chase over a Fisher-Yates permutation of 128-byte cache lines, the whole " +
      "cycle walked once before the clock starts so every timed hop is warm, 4096 timed hops, min of 5: L1 124.7 at " +
      "4 to 16 KiB; L2 plateau 238 to 253 from 256 KiB to 2 MiB, row 253.3 at 2 MiB, half of the 4 MiB L2; 335 at " +
      "4 MiB; DRAM 393.6 at 64 MiB, the plateau from 8 MiB (394 to 397). The clock is steady (clock64 over " +
      "s_memrealtime: 10.007 cycles per tick for an LDS chain, 10.009 for the chase). The device reports gfx1013 " +
      "under ROCm 7.1.1, where the earlier round's runtime reported gfx1010; the row is the gfx1010 family's",
    "AMD BC-250, 40 compute units",
    "amdgpu, Linux 7.3.8",
    "HIP 7.1.52802, clang 20.0.0.rocm"
  )

  val gfx1010: Architecture = {
    val base = gfx1030
      .derived("gfx1010", "RDNA1 shares the WGP, 128-byte L0 line, and LDS design with RDNA2")
    base.copy(
      limits = rdnaLimits(80, 32768, 256, "gfx10.1"),
      shared = Banks(Sourced(32, rdna1Lds), Sourced(4, rdna1Lds)),
      throughput = rdna2Base.throughput.copy(
        issues = Sourced(4.0, rdna1Issue),
        shared = Sourced(2.0, rdna1Lds),
        fp64 = Sourced(
          8.0,
          recalled(
            "Wikipedia Radeon RX 5700 XT row: FP64 of 609.6 GFLOPS at 1.905 GHz over 20 WGPs gives 8 per WGP"
          )
        )
      ),
      latency = Latency(
        Sourced(52.02, bc250Lds),
        Some(Sourced(124.67, bc250Tiers)),
        Some(Sourced(253.26, bc250Tiers)),
        Sourced(393.59, bc250Tiers)
      )
    )
  }

  private def rdna1(name: String): Architecture = gfx1010.derived(name, "same RDNA1 WGP as gfx1010")

  val gfx1011: Architecture =
    rdna1("gfx1011").on(Card("Radeon Pro 5600M", 2048, 4096L, Some(394.0), Some(40), Some(1035)))
  private val rx5500Latency = Source.Probed(
    "latency_tiers.hip, one lane pointer chase over a Fisher-Yates permutation of cache lines (128-byte lines), " +
      "the whole cycle walked once before the clock starts so every timed hop is warm, 4096 timed hops, min of 5: " +
      "L1 124.8 at 4 to 16 KiB; L2 plateau 231 to 233 from 256 KiB to 1 MiB, row 232 at 1 MiB, half of the 2 MiB " +
      "L2 (the 2 MiB point reads 424, the step at capacity); DRAM 571 at 64 MiB, the plateau from 8 MiB on " +
      "(571 to 580). The dependent LDS read chain reads 52.08 cycles at stride 1 (profile_timing.hip form) at a " +
      "1900 MHz clock",
    "AMD Radeon RX 5500 XT, gfx1012",
    "amdgpu, Linux 7.3.8",
    "HIP 7.1.52802, clang 20.0.0.rocm"
  )

  private val rx5500Chain = Source.Probed(
    "t421_probe.hip dependent chains with 16 unrolled operations per back-edge, min of five launches of 1024 and " +
      "2048 operations on one wave: v_fma_f32 6.91, v_fma_f64 22.73 and v_exp_f32 28.04 cycles per operation",
    "AMD Radeon RX 5500 XT, gfx1012",
    "amdgpu, Linux 7.3.8",
    "HIP 7.1.52802, clang 20.0.0.rocm"
  )

  private val rx5500Scalar = Source.Probed(
    "chain_sload, dependent s_load chain over a 2 KiB constant working set, 16 unrolled hops per back-edge, min of " +
      "five launches of 1024 and 2048 hops (2026-12-12)",
    "AMD Radeon RX 5500 XT, gfx1012",
    "amdgpu, Linux 7.3.8",
    "HIP 7.1.52802, clang 20.0.0.rocm"
  )

  private val gfx1012FrontEnd = Source.Probed(
    "front-end probe: 16 v_fma_f32, 4 v_fma_f64 or 8 v_rcp_f32 inline asm loops with the control ahead of, after " +
      "or through the body and the loop top moved in 4-byte steps by s_nop padding, timed with clock64 on one wave " +
      "(1024 trips, median of 101 launches); fitted to 35 loop rows: fetch line 64, line redirect 7, branch " +
      "redirect 20, condition latency 12 and a scalar op 2 cycles after a v_fma (mean 1.9 percent, worst 9.6 percent)",
    "AMD Radeon RX 5500 XT, gfx1012",
    "amdgpu, Linux 7.3.8",
    "HIP 7.2.53211, clang 22.0.0.rocm"
  )

  private val gfx1012IssueOrder = Source.Probed(
    "same-SIMD wave placements timed with clock64: with 8 and 16 waves of one workgroup the waves that share a " +
      "hw_id run successively 1.0, 1.5, 2.1 and 2.7 times the first group's time for a MUFU loop, so the oldest " +
      "wave keeps its rate (median of 101 launches)",
    "AMD Radeon RX 5500 XT, gfx1012",
    "amdgpu, Linux 7.3.8",
    "HIP 7.2.53211, clang 22.0.0.rocm"
  )

  val gfx1012: Architecture =
    rdna1("gfx1012")
      .on(Card("Radeon RX 5500 XT", 128, 2048L, Some(224.0), Some(22), Some(1845)))
      .copy(
        latency = Latency(
          Sourced(52.08, rx5500Latency),
          Some(Sourced(124.75, rx5500Latency)),
          Some(Sourced(232.2, rx5500Latency)),
          Sourced(571.12, rx5500Latency),
          Some(Sourced(51.7, rx5500Scalar))
        ),
        pipeLatency = Map(
          Pipe.Fma  -> Sourced(7, rx5500Chain),
          Pipe.Fp64 -> Sourced(23, rx5500Chain),
          Pipe.Mufu -> Sourced(28, rx5500Chain)
        ),
        branchRedirect = Some(Sourced(20, gfx1012FrontEnd)),
        issueOrder = Some(Sourced(Architecture.IssueOrder.OldestFirst, gfx1012IssueOrder)),
        fetchLine = Some(Sourced(64, gfx1012FrontEnd)),
        lineRedirect = Some(Sourced(7, gfx1012FrontEnd)),
        conditionLatency = Some(Sourced(12, gfx1012FrontEnd)),
        scalarAfter = Map(Pipe.Fma -> Sourced(2, gfx1012FrontEnd))
      )
  val gfx1013: Architecture = rdna1("gfx1013")

  private val rdna3Tensor = Source.Estimate(
    "WMMA on the vector ALUs; dense FP16 peak of the RX 7900 XTX (gfx1100), 122.8 TFLOPS over 96 CUs at 2.5 GHz " +
      "(recalled and not checked), 256 multiply-accumulates per CU per cycle, 512 per WGP"
  )

  private def rdna3Limits(registers: Int, granule: Int, generation: String) =
    rdnaLimits(64, registers, granule, generation)

  private val gfx1150Timing = Source.Probed(
    "profile_timing.hip on one wave32: dependent LDS reads 49.03 cycles at stride 1 and 33, 80.02 at stride 32 " +
      "(32 banks); one-lane pointer chase by working set (latency-tiers.hip, min of 3 launches, median of 3 runs, " +
      "with L1 32 KiB and L2 2 MiB from the device): 112 cycles at 32 KiB (all of L1), 228 at 512 KiB (a quarter " +
      "of L2), 263 at 2 MiB, 449 at 4 MiB and 773 at 32 MiB, where the curve plateaus (768 to 795 from 32 to " +
      "512 MiB). A dependent global load on one line is 101.31 (profile_timing.hip)",
    "AMD Radeon 890M (gfx1150) in the Ryzen AI 9 HX 370, sora-framework16, one WGP",
    "Linux 7.3.8 amdgpu",
    "HIP 7.2.53211, clang 22.0.0.rocm"
  )

  private val gfx1150Chain = Source.Probed(
    "pipe_probe.hip dependent v_fma_f32 and v_fma_f64 chains at 16 and 32 operations, latency 2*c32 - c16 to cancel " +
      "loop control: 5.05 cycles for f32 and 38.02 for f64 (best of 21 launches)",
    "AMD Radeon 890M (gfx1150) in the Ryzen AI 9 HX 370, sora-framework16, one WGP",
    "Linux 7.3.8 amdgpu",
    "HIP 7.2.53211, clang 22.0.0.rocm"
  )

  private val gfx1150Rate = Source.Probed(
    "pipe_probe.hip with eight independent chains per lane in 1024 threads on one WGP (the device reports 8 " +
      "multiprocessors, which are the chip's 8 WGPs), median of 3 runs: 127.25 fma, 4.2 dfma and 32.6 mufu lane " +
      "results per cycle. The fma value is the single-issue limit of the probe's unpaired v_fma_f32 stream; the " +
      "FP32 pipe is dual issue (two 32-lane ops per SIMD), so the table keeps its 254.5 width",
    "AMD Radeon 890M (gfx1150) in the Ryzen AI 9 HX 370, sora-framework16, one WGP",
    "Linux 7.3.8 amdgpu",
    "HIP 7.2.53211, clang 22.0.0.rocm"
  )

  private val gfx1150FrontEnd = Source.Probed(
    "front-end probe: 16 v_fma_f32, 4 v_fma_f64 or 8 v_rcp_f32 inline asm loops with the control ahead of, after or " +
      "through the body and the loop top moved in 4-byte steps by s_nop padding, timed with clock64 on one wave " +
      "(1024 trips, median of 101 launches); fitted to 40 loop rows: fetch line 32, line redirect 8, " +
      "branch redirect 10 and condition latency 10 (mean 0.84 percent, worst 3.5 percent)",
    "AMD Radeon 890M (gfx1150) in the Ryzen AI 9 HX 370, sora-framework16, one WGP",
    "Linux 7.3.8 amdgpu",
    "HIP 7.2.53211, clang 22.0.0.rocm"
  )

  private val gfx1150IssueOrder = Source.Probed(
    "same-SIMD wave placements timed with clock64: waves that share a SIMD agree within 4 percent at 2, 4 and 16 " +
      "waves for MUFU, FMA and FP64 loops, so the youngest keeps the oldest's rate (median of 101 launches)",
    "AMD Radeon 890M (gfx1150) in the Ryzen AI 9 HX 370, sora-framework16, one WGP",
    "Linux 7.3.8 amdgpu",
    "HIP 7.2.53211, clang 22.0.0.rocm"
  )

  val gfx1150: Architecture = gfx1030
    .derived("gfx1150", "RDNA3.5 keeps the RDNA2 WGP, L0 line, and LDS; dual-issue FP32 and WMMA are added")
    .copy(
      shared = rdna2Base.shared.copy(count = Sourced(32, gfx1150Timing)),
      limits = rdna3Limits(registers = 32768, granule = 512, generation = "gfx11.5"),
      throughput = rdna2Base.throughput.copy(
        fma = Sourced(254.5, gfx1150Rate),
        mufu = Sourced(32.6, gfx1150Rate),
        fp64 = Sourced(4.2, gfx1150Rate),
        tensor = Sourced(512.0, rdna3Tensor)
      ),
      latency = Latency(
        Sourced(49.03, gfx1150Timing),
        Some(Sourced(112.0, gfx1150Timing)),
        Some(Sourced(228.0, gfx1150Timing)),
        Sourced(773.0, gfx1150Timing)
      ),
      pipeLatency = Map(Pipe.Fma -> Sourced(5, gfx1150Chain), Pipe.Fp64 -> Sourced(38, gfx1150Chain)),
      branchRedirect = Some(Sourced(10, gfx1150FrontEnd)),
      issueOrder = Some(Sourced(Architecture.IssueOrder.RoundRobin, gfx1150IssueOrder)),
      fetchLine = Some(Sourced(32, gfx1150FrontEnd)),
      lineRedirect = Some(Sourced(8, gfx1150FrontEnd)),
      conditionLatency = Some(Sourced(10, gfx1150FrontEnd))
    )

  private def rdna3(name: String, registers: Int, granule: Int, generation: String): Architecture =
    gfx1150.derived(name, "same RDNA3 family WGP as gfx1150").copy(limits = rdna3Limits(registers, granule, generation))

  val gfx1100: Architecture = rdna3(
    "gfx1100",
    registers = 49152,
    granule = 768,
    generation = "gfx11.0 with Feature1536VGPRs"
  ).on(Card("Radeon RX 7900 XTX", 384, 6144L, Some(960.0), Some(96), Some(2500)))
  val gfx1101: Architecture = rdna3(
    "gfx1101",
    registers = 49152,
    granule = 768,
    generation = "gfx11.0 with Feature1536VGPRs"
  ).on(Card("Radeon RX 7800 XT", 256, 4096L, Some(624.0), Some(60), Some(2430)))
  val gfx1102: Architecture = rdna3(
    "gfx1102",
    registers = 32768,
    granule = 512,
    generation = "gfx11.0"
  ).on(Card("Radeon RX 7600", 128, 2048L, Some(288.0), Some(32), Some(2655)))
  private val z16Gfx1103Lds = Source.Probed(
    "profile_timing.hip on one wave32: dependent LDS read chain over 4096 hops, min of 5 launches, 2026-12-11: " +
      "49.03 cycles at stride 1 and 33, 80.02 at stride 32 (32 banks)",
    "AMD Radeon 780M Graphics in the Ryzen 7 PRO 7840HS, gfx1103, 12 compute units",
    "amdgpu, Linux 7.3.8",
    "HIP 7.2.53211, clang 22.0.0.rocm"
  )

  private val gfx1103FrontEnd = Source.Probed(
    "front-end probe of 2026-12-15: 16 v_fma_f32, 4 v_fma_f64 or 8 v_rcp_f32 inline asm loops with the control " +
      "ahead of, after or through the body and the loop top moved in 4-byte steps by s_nop padding, timed with " +
      "clock64 on one wave (1024 trips, median of 101 launches); fitted to 39 loop rows: fetch line 64, line " +
      "redirect 16, branch redirect 33 and condition latency 4 (mean 3.3 percent, worst 13.5 percent); holding out " +
      "the layout rows and fitting the control rows alone gives line redirect 11, branch redirect 28 and " +
      "condition latency 9, and the layout rows then score 2.8 percent mean and 6.3 percent worst",
    "AMD Radeon 780M Graphics in the Ryzen 7 PRO 7840HS, gfx1103, 12 compute units",
    "amdgpu, Linux 7.3.8",
    "HIP 7.2.53211, clang 22.0.0.rocm"
  )

  private val gfx1103IssueOrder = Source.Probed(
    "same-SIMD wave placements timed with clock64: 2, 4 and 8 waves agree within 0.05 percent for a MUFU loop, so " +
      "the youngest keeps the oldest's rate (median of 21 launches)",
    "AMD Radeon 780M Graphics in the Ryzen 7 PRO 7840HS, gfx1103, 12 compute units",
    "amdgpu, Linux 7.3.8",
    "HIP 7.2.53211, clang 22.0.0.rocm"
  )

  val gfx1103: Architecture = {
    val base = rdna3("gfx1103", registers = 32768, granule = 512, generation = "gfx11.0")
    base.copy(
      latency = base.latency.copy(shared = Sourced(49.03, z16Gfx1103Lds)),
      branchRedirect = Some(Sourced(33, gfx1103FrontEnd)),
      issueOrder = Some(Sourced(Architecture.IssueOrder.RoundRobin, gfx1103IssueOrder)),
      fetchLine = Some(Sourced(64, gfx1103FrontEnd)),
      lineRedirect = Some(Sourced(16, gfx1103FrontEnd)),
      conditionLatency = Some(Sourced(4, gfx1103FrontEnd))
    )
  }
  val gfx1151: Architecture =
    rdna3("gfx1151", registers = 49152, granule = 768, generation = "gfx11.5 with Feature1536VGPRs")
      .on(Card("Ryzen AI Max+ PRO 395", 256, 2048L))
  val gfx1152: Architecture = rdna3("gfx1152", registers = 32768, granule = 512, generation = "gfx11.5")
  val gfx1153: Architecture = rdna3("gfx1153", registers = 32768, granule = 512, generation = "gfx11.5")
  val gfx1154: Architecture = gfx1153.derived(
    "gfx1154",
    "LLVM gives gfx1154 the feature set of gfx1153 (GCNProcessors.td 307); the CU is assumed to match, not checked"
  )

  val gfx1170: Architecture = gfx1150.derived(
    "gfx1170",
    "LLVM 23.1.0 accepts gfx1170 (GCNProcessors.td 311); its RDNA3.5 WGP is assumed to match gfx1150, not checked"
  )
  val gfx1171: Architecture = gfx1170.derived(
    "gfx1171",
    "LLVM gives gfx1171 the feature set of gfx1170 (GCNProcessors.td 315); the CU is assumed to match, not checked"
  )
  val gfx1172: Architecture = gfx1170.derived(
    "gfx1172",
    "LLVM gives gfx1172 the feature set of gfx1170 (GCNProcessors.td 319); the CU is assumed to match, not checked"
  )

  private val rdna4Tensor = Source.Estimate(
    "dense FP16 matrix peak of the RX 9070 XT, 389 TFLOPS over 64 CUs at 2.97 GHz (recalled and not checked), " +
      "1024 multiply-accumulates per CU per cycle, 2048 per WGP"
  )

  private val unsourcedFp64 =
    Source.Estimate(
      "the RDNA4 ISA reference gives no FP64 rate for this part; 8.0 is the RDNA2 value carried over, not checked"
    )

  private val gfx12ScalarCounter = Source.Estimate(
    "GFX12's scalar memory waits on s_wait_kmcnt; s_wait_dscnt covers LDS"
  )

  val gfx1200: Architecture = gfx1150
    .derived("gfx1200", "RDNA4 keeps the RDNA3 WGP, L0 line, and LDS; the VGPR file grows 1.5x and WMMA doubles")
    .copy(
      limits = rdnaLimits(64, 49152, 768, "gfx12"),
      scalarCounter = Some(Sourced(WaitCounter.Km, gfx12ScalarCounter)),
      throughput = gfx1150.throughput.copy(
        fp64 = Sourced(8.0, unsourcedFp64),
        tensor = Sourced(
          2048.0,
          Source.Estimate(
            "same per-WGP rate as gfx1201, which carries the RX 9070 XT figure (recalled, not checked)"
          )
        )
      )
    )
    .on(Card("Radeon RX 9060 XT", 128, 4096L, Some(320.0), Some(32), Some(3130)))

  val gfx1201: Architecture = gfx1200
    .derived("gfx1201", "same RDNA4 WGP as gfx1200")
    .copy(throughput = gfx1200.throughput.copy(tensor = Sourced(2048.0, rdna4Tensor)))
    .on(Card("Radeon RX 9070 XT", 256, 8192L, Some(640.0), Some(64), Some(2970)))

  private val gfx1250Estimate = Source.Estimate(
    "per multiprocessor (one CU of four SIMD32s): no published per-CU rates for this part; " +
      "fma takes four SIMD32s, tensor takes the CDNA4 dense rate per CU, " +
      "and loadStore and shared take one per cycle each"
  )

  private val gfx125xLines = Source.Estimate(
    "assumed 128-byte sector and line as on RDNA; the RDNA4 ISA reference and LLVM both give no data cache line size"
  )

  val gfx1250: Architecture = gfx1150
    .derived("gfx1250", "gfx1250 is wave32 like RDNA but organised as a CU with four SIMD32s")
    .copy(
      global = Global(Sourced(128, gfx125xLines), Sourced(128, gfx125xLines)),
      limits = Limits(
        subgroups = Sourced(64, llvm("getMaxWavesPerEU times getEUsPerCU, four SIMDs of a CU")),
        workgroups = Sourced(16, llvm("getMaxWorkGroupsPerCU, the barrier limit of a CU")),
        workgroupCap = WorkgroupCap.MultiSubgroupWorkgroups,
        workgroupLanes = Sourced(1024, llvm("getMaxFlatWorkGroupSize")),
        partitions = Sourced(4, llvm("getEUsPerCU, lines 1196-1214, four SIMDs per CU")),
        partitionRegisters = Sourced(32768, llvm("getTotalNumVGPRs times the wave32 size")),
        registerGranule = Sourced(512, llvm("getVGPRAllocGranule times the wave32 size")),
        laneRegisters = Sourced(1024, amdgpuTd("Feature1024AddressableVGPRs in the gfx125x set, line 2165")),
        workgroupRegisters = None,
        clusterLaunch = None,
        shared = Sourced(327680, llvm("FeatureAddressableLocalMemorySize327680")),
        workgroupShared = Sourced(327680, llvm("FeatureAddressableLocalMemorySize327680")),
        reservedShared = Sourced(0, llvm("no per-workgroup LDS reservation")),
        sharedGranule = Sourced(2048, llvm("getLdsDwGranularity, 512 dwords"))
      ),
      scalarCounter = Some(Sourced(WaitCounter.Km, gfx12ScalarCounter)),
      throughput = gfx1150.throughput.copy(
        fp64 = Sourced(8.0, unsourcedFp64),
        fma = Sourced(128.0, gfx1250Estimate),
        tensor = Sourced(2048.0, gfx1250Estimate),
        loadStore = Sourced(1.0, gfx1250Estimate),
        shared = Sourced(1.0, gfx1250Estimate)
      )
    )

  val gfx1251: Architecture = gfx1250.derived("gfx1251", "same gfx125x CU as gfx1250")

  private val amdgpuAll: Vec[Architecture] = Vec(
    gfx600,
    gfx601,
    gfx602,
    gfx700,
    gfx701,
    gfx702,
    gfx703,
    gfx704,
    gfx705,
    gfx801,
    gfx802,
    gfx803,
    gfx805,
    gfx810,
    gfx900,
    gfx902,
    gfx904,
    gfx906,
    gfx909,
    gfx90c,
    gfx908,
    gfx90a,
    gfx940,
    gfx941,
    gfx942,
    gfx950,
    gfx1250,
    gfx1251,
    gfx1010,
    gfx1011,
    gfx1012,
    gfx1013,
    gfx1030,
    gfx1031,
    gfx1032,
    gfx1033,
    gfx1034,
    gfx1035,
    gfx1036,
    gfx1100,
    gfx1101,
    gfx1102,
    gfx1103,
    gfx1150,
    gfx1151,
    gfx1152,
    gfx1153,
    gfx1154,
    gfx1170,
    gfx1171,
    gfx1172,
    gfx1200,
    gfx1201
  )

  val aliases: Map[String, String] = Map(
    "tahiti"   -> "gfx600",
    "verde"    -> "gfx601",
    "pitcairn" -> "gfx601",
    "oland"    -> "gfx602",
    "hainan"   -> "gfx602",
    "kaveri"   -> "gfx700",
    "hawaii"   -> "gfx701",
    "kabini"   -> "gfx703",
    "mullins"  -> "gfx703",
    "bonaire"  -> "gfx704",
    "carrizo"  -> "gfx801",
    "iceland"  -> "gfx802",
    "tonga"    -> "gfx802",
    "fiji"     -> "gfx803",
    "stoney"   -> "gfx810",
    "gfx9"     -> "gfx900",
    "gfx12"    -> "gfx1200"
  ) ++ AmdgpuGeneric.table.map((generic, members) => generic -> members.head)

  /** One shipping card of a target's own silicon. A target without one has no device memory values. */
  case class Card(
      name: String,
      busWidthBits: Int,
      l2KiB: Long,
      bandwidthGBs: Option[Double] = None,
      multiprocessors: Option[Int] = None,
      boostMhz: Option[Int] = None
  )

  val all: Vec[Architecture] = nvidiaAll ++ amdgpuAll

  /** What profiles NVIDIA programs unless another architecture is chosen: the probed RTX 4060 Ti. */
  val nvidiaDefault: Architecture = sm89

  /** What profiles AMDGPU programs unless another architecture is chosen: the probed gfx1036. */
  val amdgpuDefault: Architecture = gfx1036

  private[profile] def mnemonic(text: String): String = {
    val opcode = text.trim.split("\\s+").dropWhile(_.startsWith("@")).headOption.getOrElse("")
    opcode.takeWhile(character => character != ';' && character != '.')
  }

  /** The architecture of a table name or of an LLVM processor alias, such as `tahiti` for `gfx600`. */
  def named(name: String): Option[Architecture] =
    all.find(_.name == name).orElse(aliases.get(name).flatMap(named(_)))
}

/** What a profile needs to know about one GPU architecture, each value with its provenance. */
case class Architecture(
    name: String,
    global: Architecture.Global,
    shared: Architecture.Banks,
    limits: Architecture.Limits,
    throughput: Architecture.Throughput,
    latency: Architecture.Latency,
    memory: Option[Architecture.Memory] = None,
    card: Option[Architecture.Card] = None,
    pipeLatency: Map[Pipe, Architecture.Sourced[Int]] = Map.empty,
    instructionForms: Map[String, Architecture.InstructionForm] = Map.empty,
    sharedPipes: Map[Pipe, Architecture.Source] = Map.empty,
    waveIssueCycles: Option[Architecture.Sourced[Double]] = None,
    /** Whether a wave's next instruction waits for its previous vector instruction's issue cycles, taken from the
      * arithmetic demand of its pipe in the throughput table, with a vector op's result ready after those cycles.
      */
    vectorIssueHold: Option[Architecture.Sourced[Boolean]] = None,
    /** Whether an LDS read of one wave issues in the same cycle as a scalar instruction of another. */
    sharedReadBesideScalar: Option[Architecture.Sourced[Boolean]] = None,
    branchRedirect: Option[Architecture.Sourced[Int]] = None,
    issueOrder: Option[Architecture.Sourced[Architecture.IssueOrder]] = None,
    /** The wait counter a scalar memory access increments, where it is not LGKM: GFX12's scalar memory waits on
      * `s_wait_kmcnt`.
      */
    scalarCounter: Option[Architecture.Sourced[WaitCounter]] = None,
    /** Cycles a pipe cannot start a loop trip after its first result, when one warp per partition is resident; the
      * partitions sharing the pipe split it.
      */
    pipeRestart: Map[Pipe, Architecture.Sourced[Int]] = Map.empty,
    /** Bytes of one instruction fetch line. A loop that sits within one line stays in the wave's instruction buffer. */
    fetchLine: Option[Architecture.Sourced[Int]] = None,
    /** Cycles a taken back-edge costs when its loop sits within one fetch line, in place of `branchRedirect`, which a
      * loop crossing a line boundary pays.
      */
    lineRedirect: Option[Architecture.Sourced[Int]] = None,
    /** The refetch a taken back-edge waits for, where the target's place in its fetch block adds to the redirect. */
    fetch: Option[Architecture.Fetch] = None,
    /** Cycles after the op that wrote a back-edge's condition before the back-edge can issue. */
    conditionLatency: Option[Architecture.Sourced[Int]] = None,
    barrierSync: Option[Architecture.Sourced[Int]] = None,
    barrierSkew: Option[Architecture.Sourced[Int]] = None,
    barrierDrain: Option[Architecture.Sourced[Int]] = None,
    /** Cycles one block's barrier occupies the SM at the least, where a barrier costs every warp of the block the same
      * instead of each warp holding the shared pipe for it.
      */
    barrierBlock: Option[Architecture.Sourced[Int]] = None,
    /** Cycles an op without a pipe waits after an op issued to the given pipe. */
    scalarAfter: Map[Pipe, Architecture.Sourced[Int]] = Map.empty,
    /** Ops a pipe holds in its input queue besides the one it runs. A queued op starts when the pipe frees and its
      * result counts from then. The wave's next op for a vector pipe waits one cycle short of the pipe's interval.
      */
    pipeQueue: Map[Pipe, Architecture.Sourced[Int]] = Map.empty,
    identity: Option[Architecture.Identity] = None,
    /** Lanes one address pass of a vector memory or LDS instruction covers on a partition. */
    addressLanes: Option[Architecture.Sourced[Int]] = None
) derives CanEqual {

  /** The same architecture under `name`, every value carried over from this one for the reason in `basis`. */
  def derived(name: String, basis: String): Architecture = {
    def inherit[A](value: Architecture.Sourced[A]): Architecture.Sourced[A] =
      value.copy(source = Architecture.Source.Inherited(this.name, basis))
    def sibling(value: Architecture.Sourced[Double]): Architecture.Sourced[Double] =
      value.copy(source = Architecture.Source.Estimate(value.source.detail))
    Architecture(
      name,
      Architecture.Global(inherit(global.sectorBytes), inherit(global.lineBytes)),
      Architecture.Banks(inherit(shared.count), inherit(shared.bankBytes)),
      Architecture.Limits(
        subgroups = inherit(limits.subgroups),
        workgroups = inherit(limits.workgroups),
        workgroupCap = limits.workgroupCap,
        workgroupLanes = inherit(limits.workgroupLanes),
        partitions = inherit(limits.partitions),
        partitionRegisters = inherit(limits.partitionRegisters),
        registerGranule = inherit(limits.registerGranule),
        laneRegisters = inherit(limits.laneRegisters),
        workgroupRegisters = limits.workgroupRegisters.map(inherit(_)),
        clusterLaunch = limits.clusterLaunch.map(inherit(_)),
        shared = inherit(limits.shared),
        workgroupShared = inherit(limits.workgroupShared),
        reservedShared = inherit(limits.reservedShared),
        sharedGranule = inherit(limits.sharedGranule)
      ),
      Architecture.Throughput(
        issues = inherit(throughput.issues),
        fma = inherit(throughput.fma),
        alu = inherit(throughput.alu),
        mufu = inherit(throughput.mufu),
        fp64 = inherit(throughput.fp64),
        tensor = inherit(throughput.tensor),
        loadStore = inherit(throughput.loadStore),
        shared = inherit(throughput.shared),
        loads = throughput.loads.map(inherit(_)),
        fp64Constant = throughput.fp64Constant.map(inherit(_))
      ),
      Architecture.Latency(
        inherit(latency.shared),
        latency.l1.map(inherit(_)),
        latency.l2.map(sibling(_)),
        sibling(latency.dram),
        latency.scalar.map(inherit(_))
      ),
      pipeLatency = pipeLatency.view.mapValues(inherit(_)).toMap,
      instructionForms = instructionForms.view.mapValues(form =>
        Architecture.InstructionForm(form.latency.map(inherit(_)), form.rate.map(inherit(_)))
      ).toMap,
      sharedPipes = sharedPipes.view.mapValues(_ => Architecture.Source.Inherited(this.name, basis)).toMap,
      waveIssueCycles = waveIssueCycles.map(inherit(_)),
      vectorIssueHold = None,
      sharedReadBesideScalar = None,
      branchRedirect = branchRedirect.map(inherit(_)),
      barrierSync = barrierSync.map(inherit(_)),
      barrierSkew = barrierSkew.map(inherit(_)),
      barrierDrain = barrierDrain.map(inherit(_)),
      barrierBlock = barrierBlock.map(inherit(_)),
      issueOrder = issueOrder.map(inherit(_)),
      scalarCounter = scalarCounter.map(inherit(_)),
      pipeRestart = pipeRestart.view.mapValues(inherit(_)).toMap,
      fetchLine = fetchLine.map(inherit(_)),
      lineRedirect = lineRedirect.map(inherit(_)),
      fetch = fetch.map(value => Architecture.Fetch(inherit(value.block), inherit(value.cycles))),
      conditionLatency = conditionLatency.map(inherit(_)),
      scalarAfter = scalarAfter.view.mapValues(inherit(_)).toMap,
      pipeQueue = pipeQueue.view.mapValues(inherit(_)).toMap,
      addressLanes = addressLanes.map(inherit(_))
    )
  }

  def issuePort(text: String): PipelineSimulator.Port =
    if (!sharedReadBesideScalar.exists(_.value)) PipelineSimulator.Port.Both
    else if (text.startsWith("ds_read")) PipelineSimulator.Port.SharedRead
    else if (text.startsWith("s_")) PipelineSimulator.Port.Scalar
    else PipelineSimulator.Port.Both

  def addressPasses(lanes: Int): Int =
    addressLanes.fold(1)(width => math.max(1, (lanes + width.value - 1) / width.value))

  private def form(text: String): Option[Architecture.InstructionForm] =
    if (instructionForms.isEmpty) None else instructionForms.get(Architecture.mnemonic(text))

  def formLatency(text: String): Option[Architecture.Sourced[Int]] = form(text).flatMap(_.latency)
  def formRate(text: String): Option[Architecture.Sourced[Double]] = form(text).flatMap(_.rate)

  def backEdgeRedirect(
      target: Long,
      end: Option[Long],
      instructions: Vec[(Long, Long, Long)] = Vec.empty
  ): Option[Architecture.Sourced[Int]] =
    branchRedirect.map { crossing =>
      val placed = for {
        line   <- fetchLine
        inside <- lineRedirect
        extent <- end
      } yield {
        val chosen = if (target / line.value == (extent - 1) / line.value) inside else crossing
        chosen.copy(source = Architecture.Source.weakest(chosen.source, line.source))
      }
      val base    = placed.getOrElse(crossing)
      val extra   = fetch.fold(0L)(_.stall(instructions))
      val sources = fetch.toVector.flatMap(value => Vector(value.block.source, value.cycles.source))
      base.copy(
        value = base.value + extra.toInt,
        source = Architecture.Source.weakest(base.source, sources*)
      )
    }

  private def on(
      card: Architecture.Card,
      l2Control: Option[Architecture.L2Control] = None,
      l1Bytes: Option[Architecture.Sourced[Long]] = None
  ): Architecture = {
    val dram = for {
      bandwidth <- card.bandwidthGBs
      count     <- card.multiprocessors
      clock     <- card.boostMhz
    } yield Architecture.Sourced(
      bandwidth * 1000.0 / (count * clock),
      Architecture.Source.Estimate(s"${card.name}: $bandwidth GB/s over $count multiprocessors at $clock MHz")
    )
    val source = Architecture.Source.Estimate(card.name)
    copy(
      card = Some(card),
      throughput = throughput.copy(dram = dram),
      memory = Some(
        Architecture.Memory(
          Architecture.Sourced(card.busWidthBits, source),
          Architecture.Sourced(card.l2KiB * 1024L, source),
          l2Control,
          l1Bytes
        )
      )
    )
  }
}
