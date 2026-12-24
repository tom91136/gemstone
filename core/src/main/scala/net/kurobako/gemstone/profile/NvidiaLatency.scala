package net.kurobako.gemstone.profile

// each row is a measurement of a different ptxas release
@SuppressWarnings(Array("bonsai:near-duplicate-code"))
object NvidiaLatency {

  enum Producer derives CanEqual {
    case Fadd32, Fmul32, Ffma32, Iadd32, Imul32, Lop32, Shl32, I2f32, F2i32, Fma64, Rcp32, Ldg32, Lds32, Isetp,
      S2rThread, S2rBlock, S2ur, LdgConstant, ShflDown, Shfl, Dmul64, Dadd64, Rcp64H, Brev, Flo, FloSh, Frnd, Popc,
      Mufu, Dsetp, Fchk, F2f, F2iWide, F2iDouble, Frnd64, FrndF16, S2rMask, Redux, R2ur, B2r, B2rPred, MatchAll,
      MatchAll64, Qspc, BmovClear, Movm, Ldc
  }

  import Producer.*

  private case class Harvest(ptxas: String, stalls: Map[Producer, Int])

  private val ptxas129 = "cuda_12.9.r12.9/compiler.36037853_0"
  private val ptxas133 = "cuda_13.3.r13.3/compiler.38244171_0"

  private val sixStalls129 =
    Harvest(ptxas129, Map(Fadd32 -> 6, Fmul32 -> 6, Ffma32 -> 6, Iadd32 -> 6, Lop32 -> 6))

  private val i2fStalls133 = Harvest(
    ptxas133,
    Map(Fadd32 -> 4, Fmul32 -> 4, Ffma32 -> 4, Iadd32 -> 4, Imul32 -> 4, Lop32 -> 4, I2f32 -> 5)
  )

  private val harvests: Map[Int, Harvest] = Map(
    50 -> sixStalls129,
    52 -> sixStalls129,
    53 -> sixStalls129,
    60 -> sixStalls129,
    61 -> sixStalls129,
    62 -> sixStalls129,
    70 -> Harvest(ptxas129, Map(Fadd32 -> 4, Fmul32 -> 4, Ffma32 -> 4, Iadd32 -> 4, Imul32 -> 4, Lop32 -> 4)),
    72 -> Harvest(ptxas129, Map(Fadd32 -> 4, Fmul32 -> 4, Ffma32 -> 4, Iadd32 -> 4, Imul32 -> 4, Lop32 -> 4)),
    75 -> Harvest(
      ptxas129,
      Map(Fadd32 -> 4, Fmul32 -> 4, Ffma32 -> 4, Iadd32 -> 4, Imul32 -> 4, Lop32 -> 4, Shl32 -> 4)
    ),
    80  -> Harvest(ptxas133, Map(Fadd32 -> 4, Fmul32 -> 4, Ffma32 -> 4, Iadd32 -> 4, Imul32 -> 4, Lop32 -> 4)),
    86  -> i2fStalls133,
    87  -> i2fStalls133,
    88  -> i2fStalls133,
    89  -> i2fStalls133,
    90  -> Harvest(ptxas133, Map(Shl32 -> 4, Fma64 -> 8, I2f32 -> 5)),
    100 -> Harvest(
      ptxas133,
      Map(Fadd32 -> 4, Fmul32 -> 4, Ffma32 -> 4, Iadd32 -> 4, Imul32 -> 4, Lop32 -> 4, Shl32 -> 4, I2f32 -> 5)
    ),
    101 -> Harvest(
      ptxas129,
      Map(Fadd32 -> 4, Fmul32 -> 4, Ffma32 -> 4, Iadd32 -> 4, Imul32 -> 4, Lop32 -> 4, Shl32 -> 4, I2f32 -> 5)
    ),
    103 -> Harvest(
      ptxas133,
      Map(Fadd32 -> 4, Fmul32 -> 4, Ffma32 -> 4, Iadd32 -> 4, Imul32 -> 4, Lop32 -> 4, Shl32 -> 4, I2f32 -> 5)
    ),
    110 -> Harvest(
      ptxas133,
      Map(Fadd32 -> 4, Fmul32 -> 4, Ffma32 -> 4, Iadd32 -> 4, Imul32 -> 4, Lop32 -> 4, Shl32 -> 4, I2f32 -> 5)
    ),
    120 -> Harvest(ptxas133, Map(Fadd32 -> 4, Fmul32 -> 4, Imul32 -> 4, Iadd32 -> 5, Lop32 -> 5, I2f32 -> 5)),
    121 -> Harvest(ptxas133, Map(Fadd32 -> 4, Fmul32 -> 4, Imul32 -> 4, Iadd32 -> 5, Lop32 -> 5, I2f32 -> 5))
  )

  private val mnemonics: Map[String, Producer] = Map(
    "FADD"           -> Fadd32,
    "FMUL"           -> Fmul32,
    "FFMA"           -> Ffma32,
    "IADD"           -> Iadd32,
    "IADD3"          -> Iadd32,
    "IMAD"           -> Imul32,
    "LOP3"           -> Lop32,
    "SHL"            -> Shl32,
    "I2F"            -> I2f32,
    "I2FP"           -> I2f32,
    "DFMA"           -> Fma64,
    "MUFU.RCP"       -> Rcp32,
    "MUFU"           -> Mufu,
    "LDG"            -> Ldg32,
    "LDS"            -> Lds32,
    "ISETP"          -> Isetp,
    "LDG.E.CONSTANT" -> LdgConstant,
    "SHFL.DOWN"      -> ShflDown,
    "SHFL"           -> Shfl,
    "DSETP"          -> Dsetp,
    "FCHK"           -> Fchk,
    "DMUL"           -> Dmul64,
    "DADD"           -> Dadd64,
    "MUFU.RCP64H"    -> Rcp64H,
    "BREV"           -> Brev,
    "FLO"            -> Flo,
    "POPC"           -> Popc,
    "QSPC.E.S"       -> Qspc,
    "QSPC.E.L"       -> Qspc,
    "QSPC.E.G"       -> Qspc,
    "REDUX"          -> Redux,
    "R2UR"           -> R2ur,
    "B2R.RESULT"     -> B2r,
    "MATCH.ALL"      -> MatchAll,
    "MATCH.ALL.U64"  -> MatchAll64,
    "BMOV.32.CLEAR"  -> BmovClear,
    "MOVM.16.MT88"   -> Movm,
    "LDC"            -> Ldc
  )

  private val specials: Map[(String, String), Producer] = Map(
    ("S2R", "SR_TID")    -> S2rThread,
    ("S2R", "SR_LANEID") -> S2rThread,
    ("S2R", "SR_LEMASK") -> S2rMask,
    ("S2R", "SR_LTMASK") -> S2rMask,
    ("S2R", "SR_GEMASK") -> S2rMask,
    ("S2R", "SR_CTAID")  -> S2rBlock,
    ("S2UR", "SR_CTAID") -> S2ur
  )

  private val specialRegister = """\bSR_[A-Z]+""".r

  private val wideF2iResult = Set("S64", "U64")

  private val predicateResult = """,\s*U?P\d""".r

  private def opcode(text: String): String =
    text.trim.split("\\s+").dropWhile(_.startsWith("@")).headOption.getOrElse("").stripSuffix(";")

  private val commitFloor = Architecture.Source.Estimate(
    "a lower bound: an asynchronous copy commit costs its planned issue cycles and the wait for its copies is not counted"
  )

  def floor(architecture: Architecture, text: String): Option[Architecture.Source] =
    Option.when(sm(architecture).contains(89) && opcode(text) == "LDGDEPBAR")(commitFloor)

  def producer(text: String): Option[Producer] = {
    val parts = opcode(text).split('.')
    specialRegister.findFirstIn(text).flatMap(register => specials.get(parts.head -> register))
      .orElse(mnemonics.get(parts.take(3).mkString(".")))
      .orElse(mnemonics.get(parts.take(2).mkString(".")))
      .orElse(Option.when(parts.head == "F2I")(f2i(parts.contains("F64"), parts.exists(wideF2iResult))))
      .orElse(Option.when(parts.head == "F2F")(F2f))
      .orElse(Option.when(parts.head == "FLO" && parts.contains("SH"))(FloSh))
      .orElse(Option.when(parts.head == "FRND" && !parts.contains("BF16"))(frnd(parts.toSet)))
      .orElse(mnemonics.get(parts.head))
      .map(found => if (found == B2r && predicateResult.findFirstIn(text).nonEmpty) B2rPred else found)
  }

  private def f2i(wideSource: Boolean, wideResult: Boolean): Producer =
    if (wideSource && wideResult) F2iDouble else if (wideSource || wideResult) F2iWide else F2i32

  private def frnd(parts: Set[String]): Producer = if (parts("F64")) Frnd64 else if (parts("F16")) FrndF16 else Frnd

  def sm(architecture: Architecture): Option[Int] =
    Option.when(architecture.name.startsWith("sm_"))(architecture.name.drop(3).toIntOption).flatten

  def fixed(sm: Int, producer: Producer): Option[Architecture.Sourced[Int]] =
    for {
      harvest <- harvests.get(sm)
      stall   <- harvest.stalls.get(producer)
    } yield Architecture.Sourced(stall, Architecture.Source.Compiled("ptxas", harvest.ptxas, s"sm_$sm"))

  private val probed = Architecture.Source.Probed(
    "clock64 dependent chain, median over 101 launches, one thread",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 620.70.06",
    "CUDA 13.3"
  )

  private val probedFma64 = Architecture.Source.Probed(
    "clock64 dependent fma.rn.f64 chain, median over 6000 launches, one thread, 2026-11-10",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 620.70.06",
    "CUDA 13.3"
  )

  private val probedIsetp = Architecture.Source.Probed(
    "clock64 loop_control, 4096 trips, median of 201 launches: 27.01 cycles per trip against 17 for the back-edge " +
      "of an FFMA loop, leaving 13 for the predicate after IADD3 and the 4-cycle integer result",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 620.70.06",
    "CUDA 13.3"
  )

  private val probedS2r = Architecture.Source.Probed(
    "hand-assembled cubin: CS2R.32 SR_CLOCKLO bracket of an S2R or S2UR and its first consumer, bracket subtracted " +
      "with a control run, median over 201 launches in each of 3 runs, 1 to 34 blocks of 1 to 128 threads",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 620.70.06",
    "CUDA 11.6 cuda.h, cuModuleLoadData"
  )

  private val probedLdgConstant = Architecture.Source.Probed(
    "hand-assembled cubin: CS2R.32 SR_CLOCKLO bracket of a repeated LDG.E.CONSTANT of one address (L1 hit) and its " +
      "first consumer, control run subtraction, median over 201 launches in each of 3 runs, a warp per multiprocessor",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 620.70.06",
    "CUDA 11.6 cuda.h, cuModuleLoadData"
  )

  private val probedShflDown = Architecture.Source.Probed(
    "hand-assembled cubin: CS2R.32 SR_CLOCKLO bracket of a SHFL.DOWN of a full warp and its first consumer, control " +
      "run subtraction, median over 201 launches in each of 3 runs, a warp per multiprocessor",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 620.70.06",
    "CUDA 11.6 cuda.h, cuModuleLoadData"
  )

  private val probedDmulDadd = Architecture.Source.Probed(
    "hand-assembled cubin: CS2R.32 SR_CLOCKLO bracket of a DMUL or DADD and its first consumer, control run " +
      "subtraction, median over 201 launches in each of 3 runs, a warp per multiprocessor (4 warps give 48 to 104)",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 620.70.06",
    "CUDA 11.6 cuda.h, cuModuleLoadData"
  )

  private val probedRcp64H = Architecture.Source.Probed(
    "hand-assembled cubin: CS2R.32 SR_CLOCKLO bracket of a MUFU.RCP64H and its first consumer, control run " +
      "subtraction, median over 201 launches in each of 3 runs, a warp per multiprocessor",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 620.70.06",
    "CUDA 11.6 cuda.h, cuModuleLoadData"
  )

  private val probedF2i = Architecture.Source.Probed(
    "hand-assembled cubin: CS2R.32 SR_CLOCKLO bracket of the F2I of bitPackKernel at 0x2e0 and its first consumer, " +
      "control run subtraction, median over 201 launches in each of 3 runs, a warp per multiprocessor",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 620.70.06",
    "CUDA 11.6 cuda.h, cuModuleLoadData"
  )

  private val probedSettle = Architecture.Source.Probed(
    "hand-assembled cubin: CS2R.32 SR_CLOCKLO bracket of a BREV, FLO, FRND or POPC and its first consumer, control " +
      "run subtraction, median over 201 launches in each of 3 runs, a warp per multiprocessor",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 620.70.06",
    "CUDA 11.6 cuda.h, cuModuleLoadData"
  )

  private val probedFloSh = Architecture.Source.Probed(
    "hand-assembled cubin: CS2R.32 SR_CLOCKLO bracket of a FLO.U32.SH and its first consumer, control run " +
      "subtraction, median over 201 launches in each of 3 runs, a warp per multiprocessor",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 620.70.06",
    "CUDA 11.6 cuda.h, cuModuleLoadData"
  )

  private val probedForm = Architecture.Source.Probed(
    "hand-assembled cubin: a loop of the instruction and its first consumer timed between S2R SR_CLOCKLO reads, the " +
      "cycles per trip less the 29 of the consumer and loop control, one warp, minimum of 20 launches in each of 2 runs",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 620.85.02",
    "repository SASS assembler"
  )

  private val probedWideConversionRate = Architecture.Source.Probed(
    "hand-assembled cubin: 128 independent F2I.F64 or FRND.F64 take 16 cycles each per multiprocessor at 4 to 32 " +
      "warps, and their cycles add to those of DADD when the two are interleaved",
    "RTX 4060 Ti, sm_89, 34 SMs",
    "NVIDIA 620.85.02",
    "repository SASS assembler"
  )

  private val measured89: Map[Producer, Architecture.Sourced[Double]] = Map(
    Lds32       -> Architecture.Sourced(24.00, probed),
    Rcp32       -> Architecture.Sourced(28.00, probed),
    Fma64       -> Architecture.Sourced(48.01, probedFma64),
    Isetp       -> Architecture.Sourced(13.00, probedIsetp),
    S2rThread   -> Architecture.Sourced(23.00, probedS2r),
    S2rBlock    -> Architecture.Sourced(26.00, probedS2r),
    S2ur        -> Architecture.Sourced(36.00, probedS2r),
    LdgConstant -> Architecture.Sourced(32.00, probedLdgConstant),
    ShflDown    -> Architecture.Sourced(25.00, probedShflDown),
    Dmul64      -> Architecture.Sourced(48.00, probedDmulDadd),
    Dadd64      -> Architecture.Sourced(48.00, probedDmulDadd),
    Rcp64H      -> Architecture.Sourced(17.00, probedRcp64H),
    F2i32       -> Architecture.Sourced(17.00, probedF2i),
    Brev        -> Architecture.Sourced(16.00, probedSettle),
    Flo         -> Architecture.Sourced(16.00, probedSettle),
    FloSh       -> Architecture.Sourced(17.00, probedFloSh),
    Frnd        -> Architecture.Sourced(16.00, probedSettle),
    Popc        -> Architecture.Sourced(16.00, probedSettle),
    F2iWide     -> Architecture.Sourced(42.00, probedForm),
    F2iDouble   -> Architecture.Sourced(44.00, probedForm),
    Frnd64      -> Architecture.Sourced(44.00, probedForm),
    FrndF16     -> Architecture.Sourced(17.00, probedForm),
    S2rMask     -> Architecture.Sourced(23.00, probedForm),
    Qspc        -> Architecture.Sourced(33.00, probedForm),
    Redux       -> Architecture.Sourced(38.00, probedForm),
    R2ur        -> Architecture.Sourced(38.00, probedForm),
    B2r         -> Architecture.Sourced(25.00, probedForm),
    B2rPred     -> Architecture.Sourced(31.00, probedForm),
    MatchAll    -> Architecture.Sourced(34.00, probedForm),
    MatchAll64  -> Architecture.Sourced(38.00, probedForm),
    BmovClear   -> Architecture.Sourced(18.00, probedForm),
    Movm        -> Architecture.Sourced(25.00, probedForm),
    Ldc         -> Architecture.Sourced(28.00, probedForm)
  )

  private val probedSm86 = Architecture.Source.Probed(
    "hand-assembled cubin: a loop of 8 and 16 dependent operations bracketed by S2R SR_CLOCKLO reads, the slope " +
      "between the two per-trip counts, minimum of 8 launches, one warp of one block",
    "RTX 3060 Laptop GPU, sm_86, 30 SMs",
    "NVIDIA 580.196.07",
    "CUDA 13.3 cuda.h, cuModuleLoadData"
  )

  private val measured86: Map[Producer, Architecture.Sourced[Double]] = Map(
    S2rThread   -> Architecture.Sourced(23.00, probedSm86),
    S2rBlock    -> Architecture.Sourced(26.00, probedSm86),
    S2ur        -> Architecture.Sourced(36.00, probedSm86),
    Dmul64      -> Architecture.Sourced(49.00, probedSm86),
    Dadd64      -> Architecture.Sourced(49.00, probedSm86),
    Rcp32       -> Architecture.Sourced(17.00, probedSm86),
    Rcp64H      -> Architecture.Sourced(17.00, probedSm86),
    F2i32       -> Architecture.Sourced(17.00, probedSm86),
    Brev        -> Architecture.Sourced(17.00, probedSm86),
    Flo         -> Architecture.Sourced(17.00, probedSm86),
    Popc        -> Architecture.Sourced(17.00, probedSm86),
    ShflDown    -> Architecture.Sourced(24.00, probedSm86),
    LdgConstant -> Architecture.Sourced(31.00, probedSm86),
    Mufu        -> Architecture.Sourced(17.00, probedSm86),
    Shfl        -> Architecture.Sourced(24.00, probedSm86),
    Dsetp       -> Architecture.Sourced(55.00, probedSm86),
    Fchk        -> Architecture.Sourced(26.00, probedSm86),
    F2f         -> Architecture.Sourced(43.00, probedSm86),
    Lds32       -> Architecture.Sourced(23.00, probedSm86),
    Fma64       -> Architecture.Sourced(55.00, probedSm86)
  )

  def measured(sm: Int, producer: Producer): Option[Architecture.Sourced[Double]] =
    if (sm == 89) measured89.get(producer)
    else if (sm == 86) measured86.get(producer)
    else if (sm == 120) measured120.get(producer)
    else if (sm == 70) measured70.get(producer)
    else None

  private val probed70 = Architecture.Source.Probed(
    "clock64 dependent chain in one warp, min of five launches: fmaf and fma on doubles, whose SASS is one FFMA" +
      " or DFMA between dependent operations",
    "Tesla V100-SXM2-16GB, sm_70, 80 SMs, sora-ac922",
    "NVIDIA 550.54.15",
    "CUDA 12.4"
  )

  private val measured70: Map[Producer, Architecture.Sourced[Double]] = Map(
    Ffma32 -> Architecture.Sourced(4.08, probed70),
    Fma64  -> Architecture.Sourced(8.09, probed70)
  )

  private val probed120 = Architecture.Source.Probed(
    "clock64 dependent chain, 16 unrolled operations per back-edge, min of five launches of 1024 and 2048 " +
      "operations, one warp",
    "RTX 5070 Laptop GPU, sm_120, sora-framework16",
    "NVIDIA 620.73.04",
    "CUDA 13.3"
  )

  private val measured120: Map[Producer, Architecture.Sourced[Double]] = Map(
    Ffma32 -> Architecture.Sourced(4.63, probed120),
    Fma64  -> Architecture.Sourced(63.12, probed120),
    Lds32  -> Architecture.Sourced(34.0, probed120),
    Mufu   -> Architecture.Sourced(19.82, probed120)
  )

  private val inherited89: Map[Producer, Architecture.Sourced[Double]] = Map(
    Shfl -> Architecture.Sourced(
      25.00,
      Architecture.Source.Inherited(
        "sm_89",
        "the SHFL.DOWN probe; the modes differ only in lane routing"
      )
    ),
    Dsetp -> Architecture.Sourced(
      48.00,
      Architecture.Source.Inherited(
        "sm_89",
        "the DMUL/DADD probe; DSETP is a 64-bit floating-point operation on the same FP64 datapath"
      )
    ),
    Fchk -> Architecture.Sourced(
      13.00,
      Architecture.Source.Inherited(
        "sm_89",
        "the ISETP probe; FCHK is a floating-point test that writes a predicate, as ISETP does"
      )
    ),
    F2f -> Architecture.Sourced(
      17.00,
      Architecture.Source.Inherited(
        "sm_89",
        "the F2I probe; F2F converts between floating formats on the same conversion datapath"
      )
    )
  )

  def inherited(sm: Int, producer: Producer): Option[Architecture.Sourced[Double]] =
    if (sm == 89) inherited89.get(producer) else None

  private val estimated89: Map[Producer, Architecture.Sourced[Double]] = Map(
    Mufu -> Architecture.Sourced(
      28.00,
      Architecture.Source.Estimate(
        "the MUFU.RCP probe is the only measured MUFU row and is assumed for the other operations; " +
          "MUFU.RCP64H was measured at 17 cycles, so the classes may differ"
      )
    )
  )

  def estimated(sm: Int, producer: Producer): Option[Architecture.Sourced[Double]] =
    if (sm == 89) estimated89.get(producer) else None

  def latency(sm: Int, producer: Producer): Option[Architecture.Sourced[Int]] =
    measured(sm, producer).map(rounded)
      .orElse(inherited(sm, producer).map(rounded))
      .orElse(estimated(sm, producer).map(rounded))
      .orElse(fixed(sm, producer))

  def latency(architecture: Architecture, producer: Producer): Option[Architecture.Sourced[Int]] =
    sm(architecture).flatMap(latency(_, producer))

  private def rounded(value: Architecture.Sourced[Double]): Architecture.Sourced[Int] =
    Architecture.Sourced(math.round(value.value).toInt, value.source)

  private def convertsOnFp64(architecture: Architecture, text: String): Boolean =
    sm(architecture).contains(89) && producer(text).exists(Set(F2iWide, F2iDouble, Frnd64))

  def operandPipe(architecture: Architecture, text: String): Option[Pipe] =
    Option.when(convertsOnFp64(architecture, text))(Pipe.Fp64)

  def operandRate(architecture: Architecture, text: String): Option[Architecture.Sourced[Double]] =
    architecture.formRate(text)
      .orElse(Option.when(convertsOnFp64(architecture, text))(Architecture.Sourced(2.0, probedWideConversionRate)))
      .orElse(
        Option.when(producer(text).contains(Fma64) && text.contains("c[0"))(
          architecture.throughput.fp64Constant
        ).flatten
      )
}
