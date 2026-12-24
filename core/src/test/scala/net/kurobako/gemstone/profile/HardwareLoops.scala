package net.kurobako.gemstone.profile

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.flow.*
import net.kurobako.gemstone.semantics.*
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchObserver.*
import scala.collection.immutable.ArraySeq

/** The loop bodies of the hardware validation kernels as compiled for each card: SASS from nvcc 13.3 for sm_89 and
  * AMDGPU code from hipcc 7.2 (clang 22) for gfx1036. Pipe, schedule and text are what the VM profiles on the compiled
  * code object; reads and writes follow the operands of each instruction.
  *
  * A row's address is the instruction's address in the binary that was timed, read back from that binary with
  * `cuobjdump` (sm_89) or `llvm-objdump` (gfx1036): the 2026-11-11 sweep kernels (the sm_89 sweep was rebuilt from its
  * source, and its SASS matches the recorded listing), the 2026-11-13 placement kernels and the 2026-11-15 loop control
  * and layout probes. The `_wide` loops are the placement kernels, which the compiler laid out differently from the
  * sweep kernels of the same body. The binary of the 2026-11-10 loops (`chain_ffma`, `stream_ffma`, `stream_mufu`,
  * `stream_dfma`, `mixed_ldg` and `reduce_tree`) was not kept, so those of sm_89 and the gfx1036 `stream_mufu` have no
  * address. The other five gfx1036 loops are the 2026-12-24 inline asm rebuild of the recorded instructions.
  */
object HardwareLoops {
  case class Row(
      text: String,
      pipe: Option[Pipe],
      reads: Vec[String],
      writes: Vec[String],
      schedule: Schedule,
      address: Option[Long] = None,
      data: Option[Long] = None
  )

  private def enc(stall: Int, barrier: Boolean): Schedule =
    Schedule.Encoded(stall.unsafe[Int in 0 ~ 15], Option.when(barrier)(0.unsafe[Int in 0 ~ 5]))

  private def est(cycles: Int): Schedule = Schedule.Estimated(cycles.unsafe[Int >= 0])

  private def row(text: String, pipe: String, reads: String, writes: String, schedule: Schedule): Row =
    Row(
      text,
      Pipe.values.find(_.toString.equalsIgnoreCase(pipe)),
      Vec.from(reads.split(' ').filter(_.nonEmpty)),
      Vec.from(writes.split(' ').filter(_.nonEmpty)),
      schedule
    )

  private def row(address: Long, text: String, pipe: String, reads: String, writes: String, schedule: Schedule): Row =
    row(text, pipe, reads, writes, schedule).copy(address = Some(address))

  private val iterations = 4

  def loads(row: Row): Boolean =
    row.text.startsWith("LDG") || row.text.startsWith("global_load") || row.text.startsWith("ds_read")

  /** The stream of `warps` warps per workgroup running the loop `rows` four times between an entry and an exit
    * instruction, `branchBytes` away from the loop when the rows carry addresses. `wave` is the lanes of a wave, 32 on
    * RDNA and 64 on GCN, so each row's pipe demand is the wave's.
    */
  def stream(
      rows: Vec[Row],
      warps: Int,
      shared: Long,
      branchBytes: Long,
      wave: Int = 32
  ): Either[String, ProfileStream] = {
    val last  = rows.size + 1
    val graph = ControlFlowGraph(
      Vec(Some(Vec(1))) ++
        Vec.tabulate(rows.size)(i => if i == rows.size - 1 then Some(Vec(1, last)) else Some(Vec(i + 2))) :+
        None,
      0
    )
    val entry   = Row("entry", None, Vec.empty, Vec.empty, Schedule.Estimated(1.unsafe[Int >= 0]))
    val exit    = Row("exit", None, Vec.empty, Vec.empty, Schedule.Estimated(1.unsafe[Int >= 0]))
    val all     = entry +: rows :+ exit
    val placed  = rows.flatMap(_.address)
    val offsets =
      if (placed.isEmpty) Right(Vec.tabulate(all.size)(i => 0x10L * (i + 1)))
      else if (placed.size == rows.size) Right((placed.head - branchBytes) +: placed :+ (placed.last + branchBytes))
      else Left(s"no address for ${rows.find(_.address.isEmpty).fold("")(_.text)}")
    def static(offsets: Vec[Long]) = all.zipWithIndex.map { (row, index) =>
      val accesses =
        if (loads(row)) {
          val (space, start) =
            if (row.text.startsWith("ds_read")) (Space.Shared, 0L) else (Space.Global, 0x100000L)
          val base = start + row.data.getOrElse(0x1000L * index)
          Vec.tabulate(wave)(lane =>
            StaticProfile.Access(lane.unsafe, space, AccessKind.Read, base + 4L * lane, 4.unsafe)
          )
        } else Vec.empty[StaticProfile.Access]
      StaticProfile.Row(
        offsets(index),
        row.text,
        row.pipe,
        Some(row.schedule),
        RegisterUse(row.reads, row.writes),
        accesses
      )
    }
    val order = Vec(0) ++ Vec.fill(iterations)(Vec.tabulate(rows.size)(_ + 1)).flatten :+ last
    offsets.flatMap(found =>
      StaticProfile.stream(
        "k",
        graph,
        static(found),
        order,
        KernelResources((wave * warps).unsafe, wave.unsafe[Int > 0], None, shared.unsafe)
      )
    )
  }

  val sm89: Map[String, Vec[Row]] = Map(
    "chain_ffma" -> Vec(
      row("FFMA R9, R9, R0, c[0][0x180];", "fma", "R9 R0", "R9", enc(1, false)),
      row("IADD3 R4, R4, 0x1, RZ;", "alu", "R4", "R4", enc(3, false)),
      row("FFMA R9, R9, R0, c[0][0x180];", "fma", "R9 R0", "R9", enc(1, false)),
      row("ISETP.GE.AND P0, PT, R4, c[0][0x178], PT;", "alu", "R4", "P0", enc(3, false)),
      row("FFMA R9, R9, R0, c[0][0x180];", "fma", "R9 R0", "R9", enc(4, false)),
      row("FFMA R9, R9, R0, c[0][0x180];", "fma", "R9 R0", "R9", enc(4, false)),
      row("FFMA R9, R9, R0, c[0][0x180];", "fma", "R9 R0", "R9", enc(4, false)),
      row("FFMA R9, R9, R0, c[0][0x180];", "fma", "R9 R0", "R9", enc(4, false)),
      row("FFMA R9, R9, R0, c[0][0x180];", "fma", "R9 R0", "R9", enc(4, false)),
      row("FFMA R9, R9, R0, c[0][0x180];", "fma", "R9 R0", "R9", enc(1, false)),
      row("@!P0 BRA 0xc0;", "-", "P0", "", enc(5, false))
    ),
    "stream_ffma" -> Vec(
      row("IADD3 R21, R21, 0x1, RZ;", "alu", "R21", "R21", enc(2, false)),
      row("MOV R20, c[0][0x17c];", "-", "", "R20", enc(2, false)),
      row("ISETP.GE.AND P0, PT, R21, c[0][0x178], PT;", "alu", "R21", "P0", enc(3, false)),
      row("FFMA R10, R10, R20, c[0][0x180];", "fma", "R10 R20", "R10", enc(1, false)),
      row("FFMA R11, R11, R20, c[0][0x180];", "fma", "R11 R20", "R11", enc(1, false)),
      row("FFMA R12, R12, R20, c[0][0x180];", "fma", "R12 R20", "R12", enc(1, false)),
      row("FFMA R13, R13, R20, c[0][0x180];", "fma", "R13 R20", "R13", enc(1, false)),
      row("FFMA R14, R14, R20, c[0][0x180];", "fma", "R14 R20", "R14", enc(1, false)),
      row("FFMA R15, R15, R20, c[0][0x180];", "fma", "R15 R20", "R15", enc(1, false)),
      row("FFMA R16, R16, R20, c[0][0x180];", "fma", "R16 R20", "R16", enc(1, false)),
      row("FFMA R17, R17, R20, c[0][0x180];", "fma", "R17 R20", "R17", enc(1, false)),
      row("FFMA R18, R18, R20, c[0][0x180];", "fma", "R18 R20", "R18", enc(1, false)),
      row("FFMA R19, R19, R20, c[0][0x180];", "fma", "R19 R20", "R19", enc(1, false)),
      row("FFMA R7, R7, R20, c[0][0x180];", "fma", "R7 R20", "R7", enc(1, false)),
      row("FFMA R6, R6, R20, c[0][0x180];", "fma", "R6 R20", "R6", enc(1, false)),
      row("FFMA R9, R9, R20, c[0][0x180];", "fma", "R9 R20", "R9", enc(1, false)),
      row("FFMA R8, R8, R20, c[0][0x180];", "fma", "R8 R20", "R8", enc(1, false)),
      row("FFMA R5, R5, R20, c[0][0x180];", "fma", "R5 R20", "R5", enc(1, false)),
      row("FFMA R4, R4, R20, c[0][0x180];", "fma", "R4 R20", "R4", enc(1, false)),
      row("@!P0 BRA 0x1b0;", "-", "P0", "", enc(5, false))
    ),
    "stream_mufu" -> Vec(
      row("IADD3 R11, R11, 0x1, RZ;", "alu", "R11", "R11", enc(1, false)),
      row("MUFU.RCP R8, R8;", "mufu", "R8", "R8", enc(3, true)),
      row("ISETP.GE.AND P0, PT, R11, c[0][0x178], PT;", "alu", "R11", "P0", enc(5, false)),
      row("MUFU.RCP R9, R9;", "mufu", "R9", "R9", enc(8, true)),
      row("MUFU.RCP R10, R10;", "mufu", "R10", "R10", enc(8, true)),
      row("MUFU.RCP R0, R0;", "mufu", "R0", "R0", enc(8, true)),
      row("MUFU.RCP R4, R4;", "mufu", "R4", "R4", enc(8, true)),
      row("MUFU.RCP R5, R5;", "mufu", "R5", "R5", enc(8, true)),
      row("MUFU.RCP R6, R6;", "mufu", "R6", "R6", enc(8, true)),
      row("MUFU.RCP R7, R7;", "mufu", "R7", "R7", enc(1, true)),
      row("@!P0 BRA 0x140;", "-", "P0", "", enc(5, false))
    ),
    "stream_dfma" -> Vec(
      row("IADD3 R24, R24, 0x1, RZ;", "alu", "R24", "R24", enc(1, false)),
      row("DFMA R16, R20, R16, R22;", "fp64", "R20 R21 R16 R17 R22 R23", "R16 R17", enc(3, true)),
      row("ISETP.GE.AND P0, PT, R24, c[0][0x178], PT;", "alu", "R24", "P0", enc(1, false)),
      row("DFMA R2, R20, R2, R22;", "fp64", "R20 R21 R2 R3 R22 R23", "R2 R3", enc(4, true)),
      row("DFMA R4, R20, R4, R22;", "fp64", "R20 R21 R4 R5 R22 R23", "R4 R5", enc(4, true)),
      row("DFMA R6, R20, R6, R22;", "fp64", "R20 R21 R6 R7 R22 R23", "R6 R7", enc(4, true)),
      row("DFMA R8, R20, R8, R22;", "fp64", "R20 R21 R8 R9 R22 R23", "R8 R9", enc(4, true)),
      row("DFMA R10, R20, R10, R22;", "fp64", "R20 R21 R10 R11 R22 R23", "R10 R11", enc(4, true)),
      row("DFMA R12, R20, R12, R22;", "fp64", "R20 R21 R12 R13 R22 R23", "R12 R13", enc(4, true)),
      row("DFMA R14, R20, R14, R22;", "fp64", "R20 R21 R14 R15 R22 R23", "R14 R15", enc(1, true)),
      row("@!P0 BRA 0x160;", "-", "P0", "", enc(5, false))
    ),
    "mixed_ldg" -> Vec(
      row("IMAD.U32 R4, R12, 0x4, RZ;", "fma", "R12", "R4", enc(5, false)),
      row("LOP3.LUT R10, R4, 0xffc, RZ, 0xc0, !PT;", "alu", "R4", "R10", enc(4, false)),
      row("IADD3 R4, P1, R10, c[0][0x170], RZ;", "alu", "R10", "R4 P1", enc(2, false)),
      row("LOP3.LUT R6, R10, 0x200, RZ, 0x3c, !PT;", "alu", "R10", "R6", enc(2, false)),
      row("LOP3.LUT R8, R10, 0x400, RZ, 0x3c, !PT;", "alu", "R10", "R8", enc(1, false)),
      row("IMAD.X R5, RZ, RZ, c[0][0x174], P1;", "fma", "P1", "R5", enc(1, false)),
      row("IADD3 R6, P0, R6, c[0][0x170], RZ;", "alu", "R6", "R6 P0", enc(2, false)),
      row("LOP3.LUT R10, R10, 0x800, RZ, 0x3c, !PT;", "alu", "R10", "R10", enc(2, false)),
      row("IADD3 R8, P1, R8, c[0][0x170], RZ;", "alu", "R8", "R8 P1", enc(1, false)),
      row("LDG.E R4, [R4.64];", "-", "R4 R5", "R4", enc(1, true)),
      row("IADD3.X R7, RZ, c[0][0x174], RZ, P0, !PT;", "alu", "P0", "R7", enc(2, false)),
      row("IADD3 R10, P0, R10, c[0][0x170], RZ;", "alu", "R10", "R10 P0", enc(1, false)),
      row("IMAD.X R9, RZ, RZ, c[0][0x174], P1;", "fma", "P1", "R9", enc(2, false)),
      row("LDG.E R6, [R6.64];", "-", "R6 R7", "R6", enc(2, true)),
      row("IMAD.X R11, RZ, RZ, c[0][0x174], P0;", "fma", "P0", "R11", enc(2, false)),
      row("LDG.E R8, [R8.64];", "-", "R8 R9", "R8", enc(4, true)),
      row("LDG.E R10, [R10.64];", "-", "R10 R11", "R10", enc(1, true)),
      row("IADD3 R0, R0, 0x1, RZ;", "alu", "R0", "R0", enc(4, false)),
      row("ISETP.GE.AND P0, PT, R0, c[0][0x178], PT;", "alu", "R0", "P0", enc(2, false)),
      row("IADD3 R12, R12, 0x20, RZ;", "alu", "R12", "R12", enc(1, false)),
      row("FFMA R13, R4, c[0][0x17c], R13;", "fma", "R4 R13", "R13", enc(4, false)),
      row("FFMA R13, R6, c[0][0x180], R13;", "fma", "R6 R13", "R13", enc(4, false)),
      row("FFMA R13, R8, c[0][0x17c], R13;", "fma", "R8 R13", "R13", enc(4, false)),
      row("FFMA R13, R10, c[0][0x180], R13;", "fma", "R10 R13", "R13", enc(1, false)),
      row("@!P0 BRA 0xc0;", "-", "P0", "", enc(5, false))
    ),
    "reduce_tree" -> Vec(
      row("MOV R0, c[0][0x17c];", "-", "", "R0", enc(2, false)),
      row("IADD3 R16, R16, 0x1, RZ;", "alu", "R16", "R16", enc(3, false)),
      row("FFMA R10, R10, R0, c[0][0x180];", "fma", "R10 R0", "R10", enc(1, false)),
      row("FFMA R13, R13, R0, c[0][0x180];", "fma", "R13 R0", "R13", enc(1, false)),
      row("FFMA R8, R8, R0, c[0][0x180];", "fma", "R8 R0", "R8", enc(1, false)),
      row("FFMA R11, R11, R0, c[0][0x180];", "fma", "R11 R0", "R11", enc(1, false)),
      row("FFMA R6, R6, R0, c[0][0x180];", "fma", "R6 R0", "R6", enc(1, false)),
      row("FFMA R7, R7, R0, c[0][0x180];", "fma", "R7 R0", "R7", enc(1, false)),
      row("FFMA R4, R4, R0, c[0][0x180];", "fma", "R4 R0", "R4", enc(1, false)),
      row("FFMA R5, R5, R0, c[0][0x180];", "fma", "R5 R0", "R5", enc(1, false)),
      row("ISETP.GE.AND P0, PT, R16, c[0][0x178], PT;", "alu", "R16", "P0", enc(1, false)),
      row("FADD R0, R10, R13;", "fma", "R10 R13", "R0", enc(1, false)),
      row("FADD R15, R8, R11;", "fma", "R8 R11", "R15", enc(1, false)),
      row("FADD R12, R6, R7;", "fma", "R6 R7", "R12", enc(1, false)),
      row("FADD R17, R4, R5;", "fma", "R4 R5", "R17", enc(2, false)),
      row("FADD R0, R0, R15;", "fma", "R0 R15", "R0", enc(2, false)),
      row("FADD R17, R12, R17;", "fma", "R12 R17", "R17", enc(4, false)),
      row("FADD R0, R0, R17;", "fma", "R0 R17", "R0", enc(4, false)),
      row("FADD R9, R0, R9;", "fma", "R0 R9", "R9", enc(1, false)),
      row("@!P0 BRA 0x150;", "-", "P0", "", enc(5, false))
    ),
    "stream_ffma_1" -> Vec(
      row(0xd0L, "IADD3 R6, R6, 0x1, RZ", "alu", "R6", "R6", enc(1, false)),
      row(0xe0L, "FFMA R0, R0, R3, c[0x0][0x168]", "fma", "R0 R3", "R0", enc(3, false)),
      row(0xf0L, "ISETP.GE.AND P0, PT, R6, c[0x0][0x160], PT", "alu", "R6", "P0", enc(13, false)),
      row(0x100L, "@!P0 BRA 0xd0", "-", "P0", "", enc(5, false))
    ),
    "stream_ffma_8" -> Vec(
      row(0x140L, "IADD3 R4, R4, 0x1, RZ", "alu", "R4", "R4", enc(1, false)),
      row(0x150L, "FFMA R0, R0, R5, c[0x0][0x168]", "fma", "R0 R5", "R0", enc(1, false)),
      row(0x160L, "FFMA R6, R6, R5, c[0x0][0x168]", "fma", "R6 R5", "R6", enc(1, false)),
      row(0x170L, "FFMA R9, R9, R5, c[0x0][0x168]", "fma", "R9 R5", "R9", enc(1, false)),
      row(0x180L, "ISETP.GE.AND P0, PT, R4, c[0x0][0x160], PT", "alu", "R4", "P0", enc(1, false)),
      row(0x190L, "FFMA R10, R10, R5, c[0x0][0x168]", "fma", "R10 R5", "R10", enc(1, false)),
      row(0x1a0L, "FFMA R11, R11, R5, c[0x0][0x168]", "fma", "R11 R5", "R11", enc(1, false)),
      row(0x1b0L, "FFMA R12, R12, R5, c[0x0][0x168]", "fma", "R12 R5", "R12", enc(1, false)),
      row(0x1c0L, "FFMA R13, R13, R5, c[0x0][0x168]", "fma", "R13 R5", "R13", enc(1, false)),
      row(0x1d0L, "FFMA R14, R14, R5, c[0x0][0x168]", "fma", "R14 R5", "R14", enc(8, false)),
      row(0x1e0L, "@!P0 BRA 0x140", "-", "P0", "", enc(5, false))
    ),
    "stream_ffma_64" -> Vec(
      row(0x4b0L, "IADD3 R4, R4, 0x1, RZ", "alu", "R4", "R4", enc(2, false)),
      row(0x4c0L, "MOV R5, c[0x0][0x164]", "-", "", "R5", enc(2, false)),
      row(0x4d0L, "ISETP.GE.AND P0, PT, R4, c[0x0][0x160], PT", "alu", "R4", "P0", enc(3, false)),
      row(0x4e0L, "FFMA R64, R64, R5, c[0x0][0x168]", "fma", "R64 R5", "R64", enc(1, false)),
      row(0x4f0L, "FFMA R65, R65, R5, c[0x0][0x168]", "fma", "R65 R5", "R65", enc(1, false)),
      row(0x500L, "FFMA R66, R66, R5, c[0x0][0x168]", "fma", "R66 R5", "R66", enc(1, false)),
      row(0x510L, "FFMA R67, R67, R5, c[0x0][0x168]", "fma", "R67 R5", "R67", enc(1, false)),
      row(0x520L, "FFMA R68, R68, R5, c[0x0][0x168]", "fma", "R68 R5", "R68", enc(1, false)),
      row(0x530L, "FFMA R69, R69, R5, c[0x0][0x168]", "fma", "R69 R5", "R69", enc(1, false)),
      row(0x540L, "FFMA R63, R63, R5, c[0x0][0x168]", "fma", "R63 R5", "R63", enc(1, false)),
      row(0x550L, "FFMA R62, R62, R5, c[0x0][0x168]", "fma", "R62 R5", "R62", enc(1, false)),
      row(0x560L, "FFMA R61, R61, R5, c[0x0][0x168]", "fma", "R61 R5", "R61", enc(1, false)),
      row(0x570L, "FFMA R60, R60, R5, c[0x0][0x168]", "fma", "R60 R5", "R60", enc(1, false)),
      row(0x580L, "FFMA R59, R59, R5, c[0x0][0x168]", "fma", "R59 R5", "R59", enc(1, false)),
      row(0x590L, "FFMA R58, R58, R5, c[0x0][0x168]", "fma", "R58 R5", "R58", enc(1, false)),
      row(0x5a0L, "FFMA R57, R57, R5, c[0x0][0x168]", "fma", "R57 R5", "R57", enc(1, false)),
      row(0x5b0L, "FFMA R56, R56, R5, c[0x0][0x168]", "fma", "R56 R5", "R56", enc(1, false)),
      row(0x5c0L, "FFMA R55, R55, R5, c[0x0][0x168]", "fma", "R55 R5", "R55", enc(1, false)),
      row(0x5d0L, "FFMA R54, R54, R5, c[0x0][0x168]", "fma", "R54 R5", "R54", enc(1, false)),
      row(0x5e0L, "FFMA R53, R53, R5, c[0x0][0x168]", "fma", "R53 R5", "R53", enc(1, false)),
      row(0x5f0L, "FFMA R52, R52, R5, c[0x0][0x168]", "fma", "R52 R5", "R52", enc(1, false)),
      row(0x600L, "FFMA R51, R51, R5, c[0x0][0x168]", "fma", "R51 R5", "R51", enc(1, false)),
      row(0x610L, "FFMA R50, R50, R5, c[0x0][0x168]", "fma", "R50 R5", "R50", enc(1, false)),
      row(0x620L, "FFMA R49, R49, R5, c[0x0][0x168]", "fma", "R49 R5", "R49", enc(1, false)),
      row(0x630L, "FFMA R48, R48, R5, c[0x0][0x168]", "fma", "R48 R5", "R48", enc(1, false)),
      row(0x640L, "FFMA R47, R47, R5, c[0x0][0x168]", "fma", "R47 R5", "R47", enc(1, false)),
      row(0x650L, "FFMA R46, R46, R5, c[0x0][0x168]", "fma", "R46 R5", "R46", enc(1, false)),
      row(0x660L, "FFMA R45, R45, R5, c[0x0][0x168]", "fma", "R45 R5", "R45", enc(1, false)),
      row(0x670L, "FFMA R44, R44, R5, c[0x0][0x168]", "fma", "R44 R5", "R44", enc(1, false)),
      row(0x680L, "FFMA R43, R43, R5, c[0x0][0x168]", "fma", "R43 R5", "R43", enc(1, false)),
      row(0x690L, "FFMA R42, R42, R5, c[0x0][0x168]", "fma", "R42 R5", "R42", enc(1, false)),
      row(0x6a0L, "FFMA R41, R41, R5, c[0x0][0x168]", "fma", "R41 R5", "R41", enc(1, false)),
      row(0x6b0L, "FFMA R40, R40, R5, c[0x0][0x168]", "fma", "R40 R5", "R40", enc(1, false)),
      row(0x6c0L, "FFMA R39, R39, R5, c[0x0][0x168]", "fma", "R39 R5", "R39", enc(1, false)),
      row(0x6d0L, "FFMA R38, R38, R5, c[0x0][0x168]", "fma", "R38 R5", "R38", enc(1, false)),
      row(0x6e0L, "FFMA R37, R37, R5, c[0x0][0x168]", "fma", "R37 R5", "R37", enc(1, false)),
      row(0x6f0L, "FFMA R36, R36, R5, c[0x0][0x168]", "fma", "R36 R5", "R36", enc(1, false)),
      row(0x700L, "FFMA R35, R35, R5, c[0x0][0x168]", "fma", "R35 R5", "R35", enc(1, false)),
      row(0x710L, "FFMA R34, R34, R5, c[0x0][0x168]", "fma", "R34 R5", "R34", enc(1, false)),
      row(0x720L, "FFMA R33, R33, R5, c[0x0][0x168]", "fma", "R33 R5", "R33", enc(1, false)),
      row(0x730L, "FFMA R32, R32, R5, c[0x0][0x168]", "fma", "R32 R5", "R32", enc(1, false)),
      row(0x740L, "FFMA R31, R31, R5, c[0x0][0x168]", "fma", "R31 R5", "R31", enc(1, false)),
      row(0x750L, "FFMA R30, R30, R5, c[0x0][0x168]", "fma", "R30 R5", "R30", enc(1, false)),
      row(0x760L, "FFMA R29, R29, R5, c[0x0][0x168]", "fma", "R29 R5", "R29", enc(1, false)),
      row(0x770L, "FFMA R28, R28, R5, c[0x0][0x168]", "fma", "R28 R5", "R28", enc(1, false)),
      row(0x780L, "FFMA R27, R27, R5, c[0x0][0x168]", "fma", "R27 R5", "R27", enc(1, false)),
      row(0x790L, "FFMA R26, R26, R5, c[0x0][0x168]", "fma", "R26 R5", "R26", enc(1, false)),
      row(0x7a0L, "FFMA R25, R25, R5, c[0x0][0x168]", "fma", "R25 R5", "R25", enc(1, false)),
      row(0x7b0L, "FFMA R24, R24, R5, c[0x0][0x168]", "fma", "R24 R5", "R24", enc(1, false)),
      row(0x7c0L, "FFMA R23, R23, R5, c[0x0][0x168]", "fma", "R23 R5", "R23", enc(1, false)),
      row(0x7d0L, "FFMA R22, R22, R5, c[0x0][0x168]", "fma", "R22 R5", "R22", enc(1, false)),
      row(0x7e0L, "FFMA R21, R21, R5, c[0x0][0x168]", "fma", "R21 R5", "R21", enc(1, false)),
      row(0x7f0L, "FFMA R20, R20, R5, c[0x0][0x168]", "fma", "R20 R5", "R20", enc(1, false)),
      row(0x800L, "FFMA R19, R19, R5, c[0x0][0x168]", "fma", "R19 R5", "R19", enc(1, false)),
      row(0x810L, "FFMA R18, R18, R5, c[0x0][0x168]", "fma", "R18 R5", "R18", enc(1, false)),
      row(0x820L, "FFMA R17, R17, R5, c[0x0][0x168]", "fma", "R17 R5", "R17", enc(1, false)),
      row(0x830L, "FFMA R16, R16, R5, c[0x0][0x168]", "fma", "R16 R5", "R16", enc(1, false)),
      row(0x840L, "FFMA R12, R12, R5, c[0x0][0x168]", "fma", "R12 R5", "R12", enc(1, false)),
      row(0x850L, "FFMA R15, R15, R5, c[0x0][0x168]", "fma", "R15 R5", "R15", enc(1, false)),
      row(0x860L, "FFMA R14, R14, R5, c[0x0][0x168]", "fma", "R14 R5", "R14", enc(1, false)),
      row(0x870L, "FFMA R8, R8, R5, c[0x0][0x168]", "fma", "R8 R5", "R8", enc(1, false)),
      row(0x880L, "FFMA R13, R13, R5, c[0x0][0x168]", "fma", "R13 R5", "R13", enc(1, false)),
      row(0x890L, "FFMA R10, R10, R5, c[0x0][0x168]", "fma", "R10 R5", "R10", enc(1, false)),
      row(0x8a0L, "FFMA R9, R9, R5, c[0x0][0x168]", "fma", "R9 R5", "R9", enc(1, false)),
      row(0x8b0L, "FFMA R7, R7, R5, c[0x0][0x168]", "fma", "R7 R5", "R7", enc(1, false)),
      row(0x8c0L, "FFMA R6, R6, R5, c[0x0][0x168]", "fma", "R6 R5", "R6", enc(1, false)),
      row(0x8d0L, "FFMA R0, R0, R5, c[0x0][0x168]", "fma", "R0 R5", "R0", enc(1, false)),
      row(0x8e0L, "@!P0 BRA 0x4b0", "-", "P0", "", enc(5, false))
    ),
    "stream_dfma_1" -> Vec(
      row(0xf0L, "IADD3 R8, R8, 0x1, RZ", "alu", "R8", "R8", enc(1, false)),
      row(0x100L, "DFMA R2, R2, R4, c[0x0][0x178]", "fp64", "R2 R3 R4 R5", "R2 R3", enc(3, true)),
      row(0x110L, "ISETP.GE.AND P0, PT, R8, c[0x0][0x160], PT", "alu", "R8", "P0", enc(13, false)),
      row(0x120L, "@!P0 BRA 0xf0", "-", "P0", "", enc(5, false))
    ),
    "stream_dfma_8" -> Vec(
      row(0x1b0L, "IADD3 R22, R22, 0x1, RZ", "alu", "R22", "R22", enc(1, false)),
      row(0x1c0L, "IMAD.MOV.U32 R6, RZ, RZ, c[0x0][0x170]", "-", "", "R6", enc(1, false)),
      row(0x1d0L, "MOV R7, c[0x0][0x174]", "-", "", "R7", enc(2, false)),
      row(0x1e0L, "ISETP.GE.AND P0, PT, R22, c[0x0][0x160], PT", "alu", "R22", "P0", enc(4, false)),
      row(0x1f0L, "DFMA R14, R14, R6, c[0x0][0x178]", "fp64", "R14 R15 R6 R7", "R14 R15", enc(4, true)),
      row(0x200L, "DFMA R16, R16, R6, c[0x0][0x178]", "fp64", "R16 R17 R6 R7", "R16 R17", enc(4, true)),
      row(0x210L, "DFMA R18, R18, R6, c[0x0][0x178]", "fp64", "R18 R19 R6 R7", "R18 R19", enc(4, true)),
      row(0x220L, "DFMA R20, R20, R6, c[0x0][0x178]", "fp64", "R20 R21 R6 R7", "R20 R21", enc(4, true)),
      row(0x230L, "DFMA R12, R12, R6, c[0x0][0x178]", "fp64", "R12 R13 R6 R7", "R12 R13", enc(4, true)),
      row(0x240L, "DFMA R10, R10, R6, c[0x0][0x178]", "fp64", "R10 R11 R6 R7", "R10 R11", enc(4, true)),
      row(0x250L, "DFMA R8, R8, R6, c[0x0][0x178]", "fp64", "R8 R9 R6 R7", "R8 R9", enc(4, true)),
      row(0x260L, "DFMA R2, R2, R6, c[0x0][0x178]", "fp64", "R2 R3 R6 R7", "R2 R3", enc(1, true)),
      row(0x270L, "@!P0 BRA 0x1b0", "-", "P0", "", enc(5, false))
    ),
    "stream_dfma_16" -> Vec(
      row(0x2b0L, "IADD3 R39, R39, 0x1, RZ", "alu", "R39", "R39", enc(1, false)),
      row(0x2c0L, "IMAD.MOV.U32 R30, RZ, RZ, c[0x0][0x170]", "-", "", "R30", enc(1, false)),
      row(0x2d0L, "MOV R31, c[0x0][0x174]", "-", "", "R31", enc(2, false)),
      row(0x2e0L, "ISETP.GE.AND P0, PT, R39, c[0x0][0x160], PT", "alu", "R39", "P0", enc(4, false)),
      row(0x2f0L, "DFMA R36, R36, R30, c[0x0][0x178]", "fp64", "R36 R37 R30 R31", "R36 R37", enc(4, true)),
      row(0x300L, "DFMA R34, R34, R30, c[0x0][0x178]", "fp64", "R34 R35 R30 R31", "R34 R35", enc(4, true)),
      row(0x310L, "DFMA R32, R32, R30, c[0x0][0x178]", "fp64", "R32 R33 R30 R31", "R32 R33", enc(4, true)),
      row(0x320L, "DFMA R4, R4, R30, c[0x0][0x178]", "fp64", "R4 R5 R30 R31", "R4 R5", enc(4, true)),
      row(0x330L, "DFMA R6, R6, R30, c[0x0][0x178]", "fp64", "R6 R7 R30 R31", "R6 R7", enc(4, true)),
      row(0x340L, "DFMA R8, R8, R30, c[0x0][0x178]", "fp64", "R8 R9 R30 R31", "R8 R9", enc(4, true)),
      row(0x350L, "DFMA R10, R10, R30, c[0x0][0x178]", "fp64", "R10 R11 R30 R31", "R10 R11", enc(4, true)),
      row(0x360L, "DFMA R12, R12, R30, c[0x0][0x178]", "fp64", "R12 R13 R30 R31", "R12 R13", enc(4, true)),
      row(0x370L, "DFMA R14, R14, R30, c[0x0][0x178]", "fp64", "R14 R15 R30 R31", "R14 R15", enc(4, true)),
      row(0x380L, "DFMA R16, R16, R30, c[0x0][0x178]", "fp64", "R16 R17 R30 R31", "R16 R17", enc(4, true)),
      row(0x390L, "DFMA R18, R18, R30, c[0x0][0x178]", "fp64", "R18 R19 R30 R31", "R18 R19", enc(4, true)),
      row(0x3a0L, "DFMA R20, R20, R30, c[0x0][0x178]", "fp64", "R20 R21 R30 R31", "R20 R21", enc(4, true)),
      row(0x3b0L, "DFMA R22, R22, R30, c[0x0][0x178]", "fp64", "R22 R23 R30 R31", "R22 R23", enc(4, true)),
      row(0x3c0L, "DFMA R24, R24, R30, c[0x0][0x178]", "fp64", "R24 R25 R30 R31", "R24 R25", enc(4, true)),
      row(0x3d0L, "DFMA R26, R26, R30, c[0x0][0x178]", "fp64", "R26 R27 R30 R31", "R26 R27", enc(4, true)),
      row(0x3e0L, "DFMA R28, R28, R30, c[0x0][0x178]", "fp64", "R28 R29 R30 R31", "R28 R29", enc(1, true)),
      row(0x3f0L, "@!P0 BRA 0x2b0", "-", "P0", "", enc(5, false))
    ),
    "stream_dfma_reg_1" -> Vec(
      row(0x120L, "IADD3 R10, R10, 0x1, RZ", "alu", "R10", "R10", enc(1, false)),
      row(0x130L, "DFMA R6, R4, R6, R2", "fp64", "R4 R5 R6 R7 R2 R3", "R6 R7", enc(3, true)),
      row(0x140L, "ISETP.GE.AND P0, PT, R10, c[0x0][0x160], PT", "alu", "R10", "P0", enc(13, false)),
      row(0x150L, "@!P0 BRA 0x120", "-", "P0", "", enc(5, false))
    ),
    "stream_dfma_reg_8" -> Vec(
      row(0x200L, "IADD3 R24, R24, 0x1, RZ", "alu", "R24", "R24", enc(1, false)),
      row(0x210L, "DFMA R20, R18, R20, R10", "fp64", "R18 R19 R20 R21 R10 R11", "R20 R21", enc(3, true)),
      row(0x220L, "ISETP.GE.AND P0, PT, R24, c[0x0][0x160], PT", "alu", "R24", "P0", enc(1, false)),
      row(0x230L, "DFMA R22, R18, R22, R10", "fp64", "R18 R19 R22 R23 R10 R11", "R22 R23", enc(4, true)),
      row(0x240L, "DFMA R16, R18, R16, R10", "fp64", "R18 R19 R16 R17 R10 R11", "R16 R17", enc(4, true)),
      row(0x250L, "DFMA R14, R18, R14, R10", "fp64", "R18 R19 R14 R15 R10 R11", "R14 R15", enc(4, true)),
      row(0x260L, "DFMA R12, R18, R12, R10", "fp64", "R18 R19 R12 R13 R10 R11", "R12 R13", enc(4, true)),
      row(0x270L, "DFMA R2, R18, R2, R10", "fp64", "R18 R19 R2 R3 R10 R11", "R2 R3", enc(4, true)),
      row(0x280L, "DFMA R8, R18, R8, R10", "fp64", "R18 R19 R8 R9 R10 R11", "R8 R9", enc(4, true)),
      row(0x290L, "DFMA R4, R18, R4, R10", "fp64", "R18 R19 R4 R5 R10 R11", "R4 R5", enc(1, true)),
      row(0x2a0L, "@!P0 BRA 0x200", "-", "P0", "", enc(5, false))
    ),
    "stream_dfma_reg_16" -> Vec(
      row(0x300L, "IADD3 R37, R37, 0x1, RZ", "alu", "R37", "R37", enc(1, false)),
      row(0x310L, "DFMA R32, R38, R32, R40", "fp64", "R38 R39 R32 R33 R40 R41", "R32 R33", enc(3, true)),
      row(0x320L, "ISETP.GE.AND P0, PT, R37, c[0x0][0x160], PT", "alu", "R37", "P0", enc(1, false)),
      row(0x330L, "DFMA R30, R38, R30, R40", "fp64", "R38 R39 R30 R31 R40 R41", "R30 R31", enc(4, true)),
      row(0x340L, "DFMA R28, R38, R28, R40", "fp64", "R38 R39 R28 R29 R40 R41", "R28 R29", enc(4, true)),
      row(0x350L, "DFMA R26, R38, R26, R40", "fp64", "R38 R39 R26 R27 R40 R41", "R26 R27", enc(4, true)),
      row(0x360L, "DFMA R24, R38, R24, R40", "fp64", "R38 R39 R24 R25 R40 R41", "R24 R25", enc(4, true)),
      row(0x370L, "DFMA R22, R38, R22, R40", "fp64", "R38 R39 R22 R23 R40 R41", "R22 R23", enc(4, true)),
      row(0x380L, "DFMA R20, R38, R20, R40", "fp64", "R38 R39 R20 R21 R40 R41", "R20 R21", enc(4, true)),
      row(0x390L, "DFMA R18, R38, R18, R40", "fp64", "R38 R39 R18 R19 R40 R41", "R18 R19", enc(4, true)),
      row(0x3a0L, "DFMA R16, R38, R16, R40", "fp64", "R38 R39 R16 R17 R40 R41", "R16 R17", enc(4, true)),
      row(0x3b0L, "DFMA R14, R38, R14, R40", "fp64", "R38 R39 R14 R15 R40 R41", "R14 R15", enc(4, true)),
      row(0x3c0L, "DFMA R12, R38, R12, R40", "fp64", "R38 R39 R12 R13 R40 R41", "R12 R13", enc(4, true)),
      row(0x3d0L, "DFMA R10, R38, R10, R40", "fp64", "R38 R39 R10 R11 R40 R41", "R10 R11", enc(4, true)),
      row(0x3e0L, "DFMA R8, R38, R8, R40", "fp64", "R38 R39 R8 R9 R40 R41", "R8 R9", enc(4, true)),
      row(0x3f0L, "DFMA R6, R38, R6, R40", "fp64", "R38 R39 R6 R7 R40 R41", "R6 R7", enc(4, true)),
      row(0x400L, "DFMA R4, R38, R4, R40", "fp64", "R38 R39 R4 R5 R40 R41", "R4 R5", enc(4, true)),
      row(0x410L, "DFMA R2, R38, R2, R40", "fp64", "R38 R39 R2 R3 R40 R41", "R2 R3", enc(1, true)),
      row(0x420L, "@!P0 BRA 0x300", "-", "P0", "", enc(5, false))
    ),
    "chain_ffma_1" -> Vec(
      row(0xd0L, "IADD3 R3, R3, 0x1, RZ", "alu", "R3", "R3", enc(1, false)),
      row(0xe0L, "FFMA R9, R9, R0, c[0x0][0x168]", "fma", "R9 R0", "R9", enc(3, false)),
      row(0xf0L, "ISETP.GE.AND P0, PT, R3, c[0x0][0x160], PT", "alu", "R3", "P0", enc(13, false)),
      row(0x100L, "@!P0 BRA 0xd0", "-", "P0", "", enc(5, false))
    ),
    "chain_ffma_16" -> Vec(
      row(0xd0L, "FFMA R9, R9, R0, c[0x0][0x168]", "fma", "R9 R0", "R9", enc(1, false)),
      row(0xe0L, "IADD3 R5, R5, 0x1, RZ", "alu", "R5", "R5", enc(3, false)),
      row(0xf0L, "FFMA R9, R9, R0, c[0x0][0x168]", "fma", "R9 R0", "R9", enc(1, false)),
      row(0x100L, "ISETP.GE.AND P0, PT, R5, c[0x0][0x160], PT", "alu", "R5", "P0", enc(3, false)),
      row(0x110L, "FFMA R9, R9, R0, c[0x0][0x168]", "fma", "R9 R0", "R9", enc(4, false)),
      row(0x120L, "FFMA R9, R9, R0, c[0x0][0x168]", "fma", "R9 R0", "R9", enc(4, false)),
      row(0x130L, "FFMA R9, R9, R0, c[0x0][0x168]", "fma", "R9 R0", "R9", enc(4, false)),
      row(0x140L, "FFMA R9, R9, R0, c[0x0][0x168]", "fma", "R9 R0", "R9", enc(4, false)),
      row(0x150L, "FFMA R9, R9, R0, c[0x0][0x168]", "fma", "R9 R0", "R9", enc(4, false)),
      row(0x160L, "FFMA R9, R9, R0, c[0x0][0x168]", "fma", "R9 R0", "R9", enc(4, false)),
      row(0x170L, "FFMA R9, R9, R0, c[0x0][0x168]", "fma", "R9 R0", "R9", enc(4, false)),
      row(0x180L, "FFMA R9, R9, R0, c[0x0][0x168]", "fma", "R9 R0", "R9", enc(4, false)),
      row(0x190L, "FFMA R9, R9, R0, c[0x0][0x168]", "fma", "R9 R0", "R9", enc(4, false)),
      row(0x1a0L, "FFMA R9, R9, R0, c[0x0][0x168]", "fma", "R9 R0", "R9", enc(4, false)),
      row(0x1b0L, "FFMA R9, R9, R0, c[0x0][0x168]", "fma", "R9 R0", "R9", enc(4, false)),
      row(0x1c0L, "FFMA R9, R9, R0, c[0x0][0x168]", "fma", "R9 R0", "R9", enc(4, false)),
      row(0x1d0L, "FFMA R9, R9, R0, c[0x0][0x168]", "fma", "R9 R0", "R9", enc(4, false)),
      row(0x1e0L, "FFMA R9, R9, R0, c[0x0][0x168]", "fma", "R9 R0", "R9", enc(1, false)),
      row(0x1f0L, "@!P0 BRA 0xd0", "-", "P0", "", enc(5, false))
    ),
    "chain_dfma_1" -> Vec(
      row(0xf0L, "IADD3 R8, R8, 0x1, RZ", "alu", "R8", "R8", enc(1, false)),
      row(0x100L, "DFMA R2, R2, R4, c[0x0][0x178]", "fp64", "R2 R3 R4 R5", "R2 R3", enc(3, true)),
      row(0x110L, "ISETP.GE.AND P0, PT, R8, c[0x0][0x160], PT", "alu", "R8", "P0", enc(13, false)),
      row(0x120L, "@!P0 BRA 0xf0", "-", "P0", "", enc(5, false))
    ),
    "chain_dfma_8" -> Vec(
      row(0xd0L, "MOV R6, c[0x0][0x170]", "-", "", "R6", enc(1, false)),
      row(0xe0L, "IMAD.MOV.U32 R7, RZ, RZ, c[0x0][0x174]", "-", "", "R7", enc(1, false)),
      row(0xf0L, "IADD3 R8, R8, 0x1, RZ", "alu", "R8", "R8", enc(4, false)),
      row(0x100L, "ISETP.GE.AND P0, PT, R8, c[0x0][0x160], PT", "alu", "R8", "P0", enc(1, false)),
      row(0x110L, "DFMA R4, R4, R6, c[0x0][0x178]", "fp64", "R4 R5 R6 R7", "R4 R5", enc(6, true)),
      row(0x120L, "DFMA R4, R4, R6, c[0x0][0x178]", "fp64", "R4 R5 R6 R7", "R4 R5", enc(6, true)),
      row(0x130L, "DFMA R4, R4, R6, c[0x0][0x178]", "fp64", "R4 R5 R6 R7", "R4 R5", enc(6, true)),
      row(0x140L, "DFMA R4, R4, R6, c[0x0][0x178]", "fp64", "R4 R5 R6 R7", "R4 R5", enc(6, true)),
      row(0x150L, "DFMA R4, R4, R6, c[0x0][0x178]", "fp64", "R4 R5 R6 R7", "R4 R5", enc(6, true)),
      row(0x160L, "DFMA R4, R4, R6, c[0x0][0x178]", "fp64", "R4 R5 R6 R7", "R4 R5", enc(6, true)),
      row(0x170L, "DFMA R4, R4, R6, c[0x0][0x178]", "fp64", "R4 R5 R6 R7", "R4 R5", enc(6, true)),
      row(0x180L, "DFMA R4, R4, R6, c[0x0][0x178]", "fp64", "R4 R5 R6 R7", "R4 R5", enc(1, true)),
      row(0x190L, "@!P0 BRA 0xd0", "-", "P0", "", enc(5, false))
    ),
    "chain_dfma_16" -> Vec(
      row(0xd0L, "MOV R4, c[0x0][0x170]", "-", "", "R4", enc(1, false)),
      row(0xe0L, "IMAD.MOV.U32 R5, RZ, RZ, c[0x0][0x174]", "-", "", "R5", enc(1, false)),
      row(0xf0L, "IADD3 R9, R9, 0x1, RZ", "alu", "R9", "R9", enc(4, false)),
      row(0x100L, "ISETP.GE.AND P0, PT, R9, c[0x0][0x160], PT", "alu", "R9", "P0", enc(1, false)),
      row(0x110L, "DFMA R6, R6, R4, c[0x0][0x178]", "fp64", "R6 R7 R4 R5", "R6 R7", enc(6, true)),
      row(0x120L, "DFMA R6, R6, R4, c[0x0][0x178]", "fp64", "R6 R7 R4 R5", "R6 R7", enc(6, true)),
      row(0x130L, "DFMA R6, R6, R4, c[0x0][0x178]", "fp64", "R6 R7 R4 R5", "R6 R7", enc(6, true)),
      row(0x140L, "DFMA R6, R6, R4, c[0x0][0x178]", "fp64", "R6 R7 R4 R5", "R6 R7", enc(6, true)),
      row(0x150L, "DFMA R6, R6, R4, c[0x0][0x178]", "fp64", "R6 R7 R4 R5", "R6 R7", enc(6, true)),
      row(0x160L, "DFMA R6, R6, R4, c[0x0][0x178]", "fp64", "R6 R7 R4 R5", "R6 R7", enc(6, true)),
      row(0x170L, "DFMA R6, R6, R4, c[0x0][0x178]", "fp64", "R6 R7 R4 R5", "R6 R7", enc(6, true)),
      row(0x180L, "DFMA R6, R6, R4, c[0x0][0x178]", "fp64", "R6 R7 R4 R5", "R6 R7", enc(6, true)),
      row(0x190L, "DFMA R6, R6, R4, c[0x0][0x178]", "fp64", "R6 R7 R4 R5", "R6 R7", enc(6, true)),
      row(0x1a0L, "DFMA R6, R6, R4, c[0x0][0x178]", "fp64", "R6 R7 R4 R5", "R6 R7", enc(6, true)),
      row(0x1b0L, "DFMA R6, R6, R4, c[0x0][0x178]", "fp64", "R6 R7 R4 R5", "R6 R7", enc(6, true)),
      row(0x1c0L, "DFMA R6, R6, R4, c[0x0][0x178]", "fp64", "R6 R7 R4 R5", "R6 R7", enc(6, true)),
      row(0x1d0L, "DFMA R6, R6, R4, c[0x0][0x178]", "fp64", "R6 R7 R4 R5", "R6 R7", enc(6, true)),
      row(0x1e0L, "DFMA R6, R6, R4, c[0x0][0x178]", "fp64", "R6 R7 R4 R5", "R6 R7", enc(6, true)),
      row(0x1f0L, "DFMA R6, R6, R4, c[0x0][0x178]", "fp64", "R6 R7 R4 R5", "R6 R7", enc(6, true)),
      row(0x200L, "DFMA R6, R6, R4, c[0x0][0x178]", "fp64", "R6 R7 R4 R5", "R6 R7", enc(1, true)),
      row(0x210L, "@!P0 BRA 0xd0", "-", "P0", "", enc(5, false))
    ),
    "stream_mufu_1" -> Vec(
      row(0xc0L, "IADD3 R3, R3, 0x1, RZ", "alu", "R3", "R3", enc(1, false)),
      row(0xd0L, "MUFU.RSQ R0, R0", "mufu", "R0", "R0", enc(3, false)),
      row(0xe0L, "ISETP.GE.AND P0, PT, R3, c[0x0][0x160], PT", "alu", "R3", "P0", enc(13, false)),
      row(0xf0L, "@!P0 BRA 0xc0", "-", "P0", "", enc(5, false))
    ),
    "stream_mufu_4" -> Vec(
      row(0x100L, "IADD3 R6, R6, 0x1, RZ", "alu", "R6", "R6", enc(1, false)),
      row(0x110L, "MUFU.RSQ R0, R0", "mufu", "R0", "R0", enc(3, false)),
      row(0x120L, "ISETP.GE.AND P0, PT, R6, c[0x0][0x160], PT", "alu", "R6", "P0", enc(5, false)),
      row(0x130L, "MUFU.RSQ R5, R5", "mufu", "R5", "R5", enc(8, false)),
      row(0x140L, "MUFU.RSQ R8, R8", "mufu", "R8", "R8", enc(8, false)),
      row(0x150L, "MUFU.RSQ R9, R9", "mufu", "R9", "R9", enc(1, false)),
      row(0x160L, "@!P0 BRA 0x100", "-", "P0", "", enc(5, false))
    ),
    "stream_mufu_16" -> Vec(
      row(0x1c0L, "IADD3 R4, R4, 0x1, RZ", "alu", "R4", "R4", enc(1, false)),
      row(0x1d0L, "MUFU.RSQ R9, R9", "mufu", "R9", "R9", enc(3, false)),
      row(0x1e0L, "ISETP.GE.AND P0, PT, R4, c[0x0][0x160], PT", "alu", "R4", "P0", enc(5, false)),
      row(0x1f0L, "MUFU.RSQ R12, R12", "mufu", "R12", "R12", enc(8, false)),
      row(0x200L, "MUFU.RSQ R13, R13", "mufu", "R13", "R13", enc(8, false)),
      row(0x210L, "MUFU.RSQ R14, R14", "mufu", "R14", "R14", enc(8, false)),
      row(0x220L, "MUFU.RSQ R15, R15", "mufu", "R15", "R15", enc(8, false)),
      row(0x230L, "MUFU.RSQ R16, R16", "mufu", "R16", "R16", enc(8, false)),
      row(0x240L, "MUFU.RSQ R17, R17", "mufu", "R17", "R17", enc(8, false)),
      row(0x250L, "MUFU.RSQ R18, R18", "mufu", "R18", "R18", enc(8, false)),
      row(0x260L, "MUFU.RSQ R19, R19", "mufu", "R19", "R19", enc(8, false)),
      row(0x270L, "MUFU.RSQ R20, R20", "mufu", "R20", "R20", enc(8, false)),
      row(0x280L, "MUFU.RSQ R21, R21", "mufu", "R21", "R21", enc(8, false)),
      row(0x290L, "MUFU.RSQ R11, R11", "mufu", "R11", "R11", enc(8, false)),
      row(0x2a0L, "MUFU.RSQ R10, R10", "mufu", "R10", "R10", enc(8, false)),
      row(0x2b0L, "MUFU.RSQ R7, R7", "mufu", "R7", "R7", enc(8, false)),
      row(0x2c0L, "MUFU.RSQ R6, R6", "mufu", "R6", "R6", enc(8, false)),
      row(0x2d0L, "MUFU.RSQ R0, R0", "mufu", "R0", "R0", enc(1, false)),
      row(0x2e0L, "@!P0 BRA 0x1c0", "-", "P0", "", enc(5, false))
    ),
    "stream_mufu_24" -> Vec(
      row(0x220L, "IADD3 R4, R4, 0x1, RZ", "alu", "R4", "R4", enc(1, false)),
      row(0x230L, "MUFU.RCP R24, R24", "mufu", "R24", "R24", enc(3, false)),
      row(0x240L, "ISETP.GE.AND P0, PT, R4, c[0x0][0x160], PT", "alu", "R4", "P0", enc(5, false)),
      row(0x250L, "MUFU.RCP R25, R25", "mufu", "R25", "R25", enc(8, false)),
      row(0x260L, "MUFU.RCP R26, R26", "mufu", "R26", "R26", enc(8, false)),
      row(0x270L, "MUFU.RCP R27, R27", "mufu", "R27", "R27", enc(8, false)),
      row(0x280L, "MUFU.RCP R28, R28", "mufu", "R28", "R28", enc(8, false)),
      row(0x290L, "MUFU.RCP R23, R23", "mufu", "R23", "R23", enc(8, false)),
      row(0x2a0L, "MUFU.RCP R22, R22", "mufu", "R22", "R22", enc(8, false)),
      row(0x2b0L, "MUFU.RCP R21, R21", "mufu", "R21", "R21", enc(8, false)),
      row(0x2c0L, "MUFU.RCP R20, R20", "mufu", "R20", "R20", enc(8, false)),
      row(0x2d0L, "MUFU.RCP R19, R19", "mufu", "R19", "R19", enc(8, false)),
      row(0x2e0L, "MUFU.RCP R18, R18", "mufu", "R18", "R18", enc(8, false)),
      row(0x2f0L, "MUFU.RCP R17, R17", "mufu", "R17", "R17", enc(8, false)),
      row(0x300L, "MUFU.RCP R16, R16", "mufu", "R16", "R16", enc(8, false)),
      row(0x310L, "MUFU.RCP R15, R15", "mufu", "R15", "R15", enc(8, false)),
      row(0x320L, "MUFU.RCP R14, R14", "mufu", "R14", "R14", enc(8, false)),
      row(0x330L, "MUFU.RCP R13, R13", "mufu", "R13", "R13", enc(8, false)),
      row(0x340L, "MUFU.RCP R12, R12", "mufu", "R12", "R12", enc(8, false)),
      row(0x350L, "MUFU.RCP R11, R11", "mufu", "R11", "R11", enc(8, false)),
      row(0x360L, "MUFU.RCP R10, R10", "mufu", "R10", "R10", enc(8, false)),
      row(0x370L, "MUFU.RCP R9, R9", "mufu", "R9", "R9", enc(8, false)),
      row(0x380L, "MUFU.RCP R8, R8", "mufu", "R8", "R8", enc(8, false)),
      row(0x390L, "MUFU.RCP R7, R7", "mufu", "R7", "R7", enc(8, false)),
      row(0x3a0L, "MUFU.RCP R6, R6", "mufu", "R6", "R6", enc(8, false)),
      row(0x3b0L, "MUFU.RCP R0, R0", "mufu", "R0", "R0", enc(1, false)),
      row(0x3c0L, "@!P0 BRA 0x220", "-", "P0", "", enc(5, false))
    ),
    "stream_mufu_32" -> Vec(
      row(0x2a0L, "UIADD3 UR4, UR4, 0x1, URZ", "-", "UR4", "UR4", enc(1, false)),
      row(0x2b0L, "MUFU.RCP R36, R36", "mufu", "R36", "R36", enc(1, false)),
      row(0x2c0L, "ULDC UR5, c[0x0][0x160]", "-", "", "UR5", enc(2, false)),
      row(0x2d0L, "UISETP.GE.AND UP0, UPT, UR4, UR5, UPT", "-", "UR4 UR5", "UP0", enc(5, false)),
      row(0x2e0L, "MUFU.RCP R35, R35", "mufu", "R35", "R35", enc(1, false)),
      row(0x2f0L, "PLOP3.LUT P0, PT, PT, PT, UP0, 0x80, 0x0", "-", "UP0", "P0", enc(7, false)),
      row(0x300L, "MUFU.RCP R34, R34", "mufu", "R34", "R34", enc(8, false)),
      row(0x310L, "MUFU.RCP R33, R33", "mufu", "R33", "R33", enc(8, false)),
      row(0x320L, "MUFU.RCP R32, R32", "mufu", "R32", "R32", enc(8, false)),
      row(0x330L, "MUFU.RCP R31, R31", "mufu", "R31", "R31", enc(8, false)),
      row(0x340L, "MUFU.RCP R30, R30", "mufu", "R30", "R30", enc(8, false)),
      row(0x350L, "MUFU.RCP R29, R29", "mufu", "R29", "R29", enc(8, false)),
      row(0x360L, "MUFU.RCP R28, R28", "mufu", "R28", "R28", enc(8, false)),
      row(0x370L, "MUFU.RCP R27, R27", "mufu", "R27", "R27", enc(8, false)),
      row(0x380L, "MUFU.RCP R26, R26", "mufu", "R26", "R26", enc(8, false)),
      row(0x390L, "MUFU.RCP R25, R25", "mufu", "R25", "R25", enc(8, false)),
      row(0x3a0L, "MUFU.RCP R24, R24", "mufu", "R24", "R24", enc(8, false)),
      row(0x3b0L, "MUFU.RCP R23, R23", "mufu", "R23", "R23", enc(8, false)),
      row(0x3c0L, "MUFU.RCP R22, R22", "mufu", "R22", "R22", enc(8, false)),
      row(0x3d0L, "MUFU.RCP R21, R21", "mufu", "R21", "R21", enc(8, false)),
      row(0x3e0L, "MUFU.RCP R20, R20", "mufu", "R20", "R20", enc(8, false)),
      row(0x3f0L, "MUFU.RCP R19, R19", "mufu", "R19", "R19", enc(8, false)),
      row(0x400L, "MUFU.RCP R18, R18", "mufu", "R18", "R18", enc(8, false)),
      row(0x410L, "MUFU.RCP R17, R17", "mufu", "R17", "R17", enc(8, false)),
      row(0x420L, "MUFU.RCP R16, R16", "mufu", "R16", "R16", enc(8, false)),
      row(0x430L, "MUFU.RCP R15, R15", "mufu", "R15", "R15", enc(8, false)),
      row(0x440L, "MUFU.RCP R14, R14", "mufu", "R14", "R14", enc(8, false)),
      row(0x450L, "MUFU.RCP R13, R13", "mufu", "R13", "R13", enc(8, false)),
      row(0x460L, "MUFU.RCP R12, R12", "mufu", "R12", "R12", enc(8, false)),
      row(0x470L, "MUFU.RCP R11, R11", "mufu", "R11", "R11", enc(8, false)),
      row(0x480L, "MUFU.RCP R10, R10", "mufu", "R10", "R10", enc(8, false)),
      row(0x490L, "MUFU.RCP R9, R9", "mufu", "R9", "R9", enc(8, false)),
      row(0x4a0L, "MUFU.RCP R8, R8", "mufu", "R8", "R8", enc(8, false)),
      row(0x4b0L, "MUFU.RCP R7, R7", "mufu", "R7", "R7", enc(8, false)),
      row(0x4c0L, "MUFU.RCP R6, R6", "mufu", "R6", "R6", enc(8, false)),
      row(0x4d0L, "MUFU.RCP R0, R0", "mufu", "R0", "R0", enc(1, false)),
      row(0x4e0L, "@!P0 BRA 0x2a0", "-", "P0", "", enc(5, false))
    ),
    "stream_dfma_reg_2" -> Vec(
      row(0x340L, "IADD3 R0, R0, 0x1, RZ", "alu", "R0", "R0", enc(1, false)),
      row(0x350L, "DFMA R12, R8, R12, R10", "fp64", "R8 R9 R12 R13 R10 R11", "R12 R13", enc(4, true)),
      row(0x360L, "ISETP.GE.AND P0, PT, R0, c[0x0][0x160], PT", "alu", "R0", "P0", enc(4, false)),
      row(0x370L, "DFMA R14, R8, R14, R10", "fp64", "R8 R9 R14 R15 R10 R11", "R14 R15", enc(1, true)),
      row(0x380L, "@!P0 BRA 0x340", "-", "P0", "", enc(5, false))
    ),
    "stream_dfma_reg_4" -> Vec(
      row(0x3c0L, "IADD3 R3, R3, 0x1, RZ", "alu", "R3", "R3", enc(1, false)),
      row(0x3d0L, "DFMA R16, R8, R16, R12", "fp64", "R8 R9 R16 R17 R12 R13", "R16 R17", enc(4, true)),
      row(0x3e0L, "ISETP.GE.AND P0, PT, R3, c[0x0][0x160], PT", "alu", "R3", "P0", enc(4, false)),
      row(0x3f0L, "DFMA R18, R8, R18, R12", "fp64", "R8 R9 R18 R19 R12 R13", "R18 R19", enc(4, true)),
      row(0x400L, "DFMA R20, R8, R20, R12", "fp64", "R8 R9 R20 R21 R12 R13", "R20 R21", enc(4, true)),
      row(0x410L, "DFMA R14, R8, R14, R12", "fp64", "R8 R9 R14 R15 R12 R13", "R14 R15", enc(1, true)),
      row(0x420L, "@!P0 BRA 0x3c0", "-", "P0", "", enc(5, false))
    ),
    "loop_control" -> Vec(
      row(0x2b0L, "IADD3 R0, R0, 0x1, RZ", "alu", "R0", "R0", enc(1, false)),
      row(0x2c0L, "@!P0 STG.E [R6.64], R3", "-", "P0 R6 R7 R3", "", enc(3, false)),
      row(0x2d0L, "ISETP.GE.AND P1, PT, R0, c[0x0][0x160], PT", "alu", "R0", "P1", enc(13, false)),
      row(0x2e0L, "@!P1 BRA 0x2b0", "-", "P1", "", enc(5, false))
    ),
    "chain_ffma_8" -> Vec(
      row(0x2a0L, "FFMA R0, R0, R3, c[0x0][0x174]", "fma", "R0 R3", "R0", enc(1, false)),
      row(0x2b0L, "IADD3 R11, R11, 0x1, RZ", "alu", "R11", "R11", enc(3, false)),
      row(0x2c0L, "FFMA R0, R0, R3, c[0x0][0x174]", "fma", "R0 R3", "R0", enc(1, false)),
      row(0x2d0L, "ISETP.GE.AND P0, PT, R11, c[0x0][0x160], PT", "alu", "R11", "P0", enc(3, false)),
      row(0x2e0L, "FFMA R0, R0, R3, c[0x0][0x174]", "fma", "R0 R3", "R0", enc(4, false)),
      row(0x2f0L, "FFMA R0, R0, R3, c[0x0][0x174]", "fma", "R0 R3", "R0", enc(4, false)),
      row(0x300L, "FFMA R0, R0, R3, c[0x0][0x174]", "fma", "R0 R3", "R0", enc(4, false)),
      row(0x310L, "FFMA R0, R0, R3, c[0x0][0x174]", "fma", "R0 R3", "R0", enc(4, false)),
      row(0x320L, "FFMA R0, R0, R3, c[0x0][0x174]", "fma", "R0 R3", "R0", enc(4, false)),
      row(0x330L, "FFMA R0, R0, R3, c[0x0][0x174]", "fma", "R0 R3", "R0", enc(1, false)),
      row(0x340L, "@!P0 BRA 0x2a0", "-", "P0", "", enc(5, false))
    ),
    "stream_ffma_8_wide" -> Vec(
      row(0x380L, "IADD3 R11, R11, 0x1, RZ", "alu", "R11", "R11", enc(1, false)),
      row(0x390L, "FFMA R17, R17, R10, c[0x0][0x174]", "fma", "R17 R10", "R17", enc(1, false)),
      row(0x3a0L, "FFMA R16, R16, R10, c[0x0][0x174]", "fma", "R16 R10", "R16", enc(1, false)),
      row(0x3b0L, "FFMA R13, R13, R10, c[0x0][0x174]", "fma", "R13 R10", "R13", enc(1, false)),
      row(0x3c0L, "ISETP.GE.AND P0, PT, R11, c[0x0][0x160], PT", "alu", "R11", "P0", enc(1, false)),
      row(0x3d0L, "FFMA R12, R12, R10, c[0x0][0x174]", "fma", "R12 R10", "R12", enc(1, false)),
      row(0x3e0L, "FFMA R15, R15, R10, c[0x0][0x174]", "fma", "R15 R10", "R15", enc(1, false)),
      row(0x3f0L, "FFMA R3, R3, R10, c[0x0][0x174]", "fma", "R3 R10", "R3", enc(1, false)),
      row(0x400L, "FFMA R14, R14, R10, c[0x0][0x174]", "fma", "R14 R10", "R14", enc(1, false)),
      row(0x410L, "FFMA R0, R0, R10, c[0x0][0x174]", "fma", "R0 R10", "R0", enc(8, false)),
      row(0x420L, "@!P0 BRA 0x380", "-", "P0", "", enc(5, false))
    ),
    "stream_mufu_16_wide" -> Vec(
      row(0x470L, "IADD3 R10, R10, 0x1, RZ", "alu", "R10", "R10", enc(1, false)),
      row(0x480L, "MUFU.RSQ R25, R25", "mufu", "R25", "R25", enc(3, false)),
      row(0x490L, "ISETP.GE.AND P0, PT, R10, c[0x0][0x160], PT", "alu", "R10", "P0", enc(5, false)),
      row(0x4a0L, "MUFU.RSQ R24, R24", "mufu", "R24", "R24", enc(8, false)),
      row(0x4b0L, "MUFU.RSQ R23, R23", "mufu", "R23", "R23", enc(8, false)),
      row(0x4c0L, "MUFU.RSQ R22, R22", "mufu", "R22", "R22", enc(8, false)),
      row(0x4d0L, "MUFU.RSQ R21, R21", "mufu", "R21", "R21", enc(8, false)),
      row(0x4e0L, "MUFU.RSQ R20, R20", "mufu", "R20", "R20", enc(8, false)),
      row(0x4f0L, "MUFU.RSQ R19, R19", "mufu", "R19", "R19", enc(8, false)),
      row(0x500L, "MUFU.RSQ R18, R18", "mufu", "R18", "R18", enc(8, false)),
      row(0x510L, "MUFU.RSQ R17, R17", "mufu", "R17", "R17", enc(8, false)),
      row(0x520L, "MUFU.RSQ R16, R16", "mufu", "R16", "R16", enc(8, false)),
      row(0x530L, "MUFU.RSQ R15, R15", "mufu", "R15", "R15", enc(8, false)),
      row(0x540L, "MUFU.RSQ R3, R3", "mufu", "R3", "R3", enc(8, false)),
      row(0x550L, "MUFU.RSQ R14, R14", "mufu", "R14", "R14", enc(8, false)),
      row(0x560L, "MUFU.RSQ R13, R13", "mufu", "R13", "R13", enc(8, false)),
      row(0x570L, "MUFU.RSQ R12, R12", "mufu", "R12", "R12", enc(8, false)),
      row(0x580L, "MUFU.RSQ R0, R0", "mufu", "R0", "R0", enc(1, false)),
      row(0x590L, "@!P0 BRA 0x470", "-", "P0", "", enc(5, false))
    ),
    "layout_f12_o40" -> Vec(
      row(0x1c0L, "IADD3 R5, R5, 0x1, RZ", "alu", "R5", "R5", enc(1, false)),
      row(0x1d0L, "IMAD.MOV.U32 R4, RZ, RZ, c[0x0][0x164]", "-", "", "R4", enc(3, false)),
      row(0x1e0L, "ISETP.GE.AND P0, PT, R5, c[0x0][0x160], PT", "alu", "R5", "P0", enc(1, false)),
      row(0x1f0L, "FFMA R6, R6, R4, c[0x0][0x168]", "fma", "R6 R4", "R6", enc(1, false)),
      row(0x200L, "FFMA R7, R7, R4, c[0x0][0x168]", "fma", "R7 R4", "R7", enc(1, false)),
      row(0x210L, "FFMA R11, R11, R4, c[0x0][0x168]", "fma", "R11 R4", "R11", enc(1, false)),
      row(0x220L, "FFMA R12, R12, R4, c[0x0][0x168]", "fma", "R12 R4", "R12", enc(1, false)),
      row(0x230L, "FFMA R13, R13, R4, c[0x0][0x168]", "fma", "R13 R4", "R13", enc(1, false)),
      row(0x240L, "FFMA R14, R14, R4, c[0x0][0x168]", "fma", "R14 R4", "R14", enc(1, false)),
      row(0x250L, "FFMA R15, R15, R4, c[0x0][0x168]", "fma", "R15 R4", "R15", enc(1, false)),
      row(0x260L, "FFMA R16, R16, R4, c[0x0][0x168]", "fma", "R16 R4", "R16", enc(1, false)),
      row(0x270L, "FFMA R17, R17, R4, c[0x0][0x168]", "fma", "R17 R4", "R17", enc(1, false)),
      row(0x280L, "FFMA R18, R18, R4, c[0x0][0x168]", "fma", "R18 R4", "R18", enc(1, false)),
      row(0x290L, "FFMA R9, R9, R4, c[0x0][0x168]", "fma", "R9 R4", "R9", enc(1, false)),
      row(0x2a0L, "FFMA R0, R0, R4, c[0x0][0x168]", "fma", "R0 R4", "R0", enc(1, false)),
      row(0x2b0L, "@!P0 BRA 0x1c0", "-", "P0", "", enc(5, false))
    ),
    "layout_f12_o70" -> Vec(
      row(0x170L, "IADD3 R5, R5, 0x1, RZ", "alu", "R5", "R5", enc(1, false)),
      row(0x180L, "IMAD.MOV.U32 R4, RZ, RZ, c[0x0][0x164]", "-", "", "R4", enc(3, false)),
      row(0x190L, "ISETP.GE.AND P0, PT, R5, c[0x0][0x160], PT", "alu", "R5", "P0", enc(1, false)),
      row(0x1a0L, "FFMA R6, R6, R4, c[0x0][0x168]", "fma", "R6 R4", "R6", enc(1, false)),
      row(0x1b0L, "FFMA R7, R7, R4, c[0x0][0x168]", "fma", "R7 R4", "R7", enc(1, false)),
      row(0x1c0L, "FFMA R11, R11, R4, c[0x0][0x168]", "fma", "R11 R4", "R11", enc(1, false)),
      row(0x1d0L, "FFMA R12, R12, R4, c[0x0][0x168]", "fma", "R12 R4", "R12", enc(1, false)),
      row(0x1e0L, "FFMA R13, R13, R4, c[0x0][0x168]", "fma", "R13 R4", "R13", enc(1, false)),
      row(0x1f0L, "FFMA R14, R14, R4, c[0x0][0x168]", "fma", "R14 R4", "R14", enc(1, false)),
      row(0x200L, "FFMA R15, R15, R4, c[0x0][0x168]", "fma", "R15 R4", "R15", enc(1, false)),
      row(0x210L, "FFMA R16, R16, R4, c[0x0][0x168]", "fma", "R16 R4", "R16", enc(1, false)),
      row(0x220L, "FFMA R17, R17, R4, c[0x0][0x168]", "fma", "R17 R4", "R17", enc(1, false)),
      row(0x230L, "FFMA R18, R18, R4, c[0x0][0x168]", "fma", "R18 R4", "R18", enc(1, false)),
      row(0x240L, "FFMA R9, R9, R4, c[0x0][0x168]", "fma", "R9 R4", "R9", enc(1, false)),
      row(0x250L, "FFMA R0, R0, R4, c[0x0][0x168]", "fma", "R0 R4", "R0", enc(1, false)),
      row(0x260L, "@!P0 BRA 0x170", "-", "P0", "", enc(5, false))
    ),
    "layout_f12_hold8" -> Vec(
      row(0x1c0L, "IADD3 R5, R5, 0x1, RZ", "alu", "R5", "R5", enc(1, false)),
      row(0x1d0L, "IMAD.MOV.U32 R4, RZ, RZ, c[0x0][0x164]", "-", "", "R4", enc(3, false)),
      row(0x1e0L, "ISETP.GE.AND P0, PT, R5, c[0x0][0x160], PT", "alu", "R5", "P0", enc(1, false)),
      row(0x1f0L, "FFMA R6, R6, R4, c[0x0][0x168]", "fma", "R6 R4", "R6", enc(1, false)),
      row(0x200L, "FFMA R7, R7, R4, c[0x0][0x168]", "fma", "R7 R4", "R7", enc(1, false)),
      row(0x210L, "FFMA R11, R11, R4, c[0x0][0x168]", "fma", "R11 R4", "R11", enc(1, false)),
      row(0x220L, "FFMA R12, R12, R4, c[0x0][0x168]", "fma", "R12 R4", "R12", enc(1, false)),
      row(0x230L, "FFMA R13, R13, R4, c[0x0][0x168]", "fma", "R13 R4", "R13", enc(1, false)),
      row(0x240L, "FFMA R14, R14, R4, c[0x0][0x168]", "fma", "R14 R4", "R14", enc(1, false)),
      row(0x250L, "FFMA R15, R15, R4, c[0x0][0x168]", "fma", "R15 R4", "R15", enc(1, false)),
      row(0x260L, "FFMA R16, R16, R4, c[0x0][0x168]", "fma", "R16 R4", "R16", enc(1, false)),
      row(0x270L, "FFMA R17, R17, R4, c[0x0][0x168]", "fma", "R17 R4", "R17", enc(1, false)),
      row(0x280L, "FFMA R18, R18, R4, c[0x0][0x168]", "fma", "R18 R4", "R18", enc(1, false)),
      row(0x290L, "FFMA R9, R9, R4, c[0x0][0x168]", "fma", "R9 R4", "R9", enc(1, false)),
      row(0x2a0L, "FFMA R0, R0, R4, c[0x0][0x168]", "fma", "R0 R4", "R0", enc(8, false)),
      row(0x2b0L, "@!P0 BRA 0x1c0", "-", "P0", "", enc(5, false))
    ),
    "layout_f12_bra1" -> Vec(
      row(0x1c0L, "IADD3 R5, R5, 0x1, RZ", "alu", "R5", "R5", enc(1, false)),
      row(0x1d0L, "IMAD.MOV.U32 R4, RZ, RZ, c[0x0][0x164]", "-", "", "R4", enc(3, false)),
      row(0x1e0L, "ISETP.GE.AND P0, PT, R5, c[0x0][0x160], PT", "alu", "R5", "P0", enc(1, false)),
      row(0x1f0L, "FFMA R6, R6, R4, c[0x0][0x168]", "fma", "R6 R4", "R6", enc(1, false)),
      row(0x200L, "FFMA R7, R7, R4, c[0x0][0x168]", "fma", "R7 R4", "R7", enc(1, false)),
      row(0x210L, "FFMA R11, R11, R4, c[0x0][0x168]", "fma", "R11 R4", "R11", enc(1, false)),
      row(0x220L, "FFMA R12, R12, R4, c[0x0][0x168]", "fma", "R12 R4", "R12", enc(1, false)),
      row(0x230L, "FFMA R13, R13, R4, c[0x0][0x168]", "fma", "R13 R4", "R13", enc(1, false)),
      row(0x240L, "FFMA R14, R14, R4, c[0x0][0x168]", "fma", "R14 R4", "R14", enc(1, false)),
      row(0x250L, "FFMA R15, R15, R4, c[0x0][0x168]", "fma", "R15 R4", "R15", enc(1, false)),
      row(0x260L, "FFMA R16, R16, R4, c[0x0][0x168]", "fma", "R16 R4", "R16", enc(1, false)),
      row(0x270L, "FFMA R17, R17, R4, c[0x0][0x168]", "fma", "R17 R4", "R17", enc(1, false)),
      row(0x280L, "FFMA R18, R18, R4, c[0x0][0x168]", "fma", "R18 R4", "R18", enc(1, false)),
      row(0x290L, "FFMA R9, R9, R4, c[0x0][0x168]", "fma", "R9 R4", "R9", enc(1, false)),
      row(0x2a0L, "FFMA R0, R0, R4, c[0x0][0x168]", "fma", "R0 R4", "R0", enc(1, false)),
      row(0x2b0L, "@!P0 BRA 0x1c0", "-", "P0", "", enc(1, false))
    ),
    "layout_f1_o70" -> Vec(
      row(0xf0L, "IADD3 R6, R6, 0x1, RZ", "alu", "R6", "R6", enc(1, false)),
      row(0x100L, "FFMA R0, R0, R3, c[0x0][0x168]", "fma", "R0 R3", "R0", enc(3, false)),
      row(0x110L, "ISETP.GE.AND P0, PT, R6, c[0x0][0x160], PT", "alu", "R6", "P0", enc(13, false)),
      row(0x120L, "@!P0 BRA 0xf0", "-", "P0", "", enc(5, false))
    ),
    "layout_f1_o00" -> Vec(
      row(0x100L, "IADD3 R6, R6, 0x1, RZ", "alu", "R6", "R6", enc(1, false)),
      row(0x110L, "FFMA R0, R0, R3, c[0x0][0x168]", "fma", "R0 R3", "R0", enc(3, false)),
      row(0x120L, "ISETP.GE.AND P0, PT, R6, c[0x0][0x160], PT", "alu", "R6", "P0", enc(13, false)),
      row(0x130L, "@!P0 BRA 0x100", "-", "P0", "", enc(5, false))
    ),
    "layout_f8_o60" -> Vec(
      row(0x160L, "IADD3 R4, R4, 0x1, RZ", "alu", "R4", "R4", enc(1, false)),
      row(0x170L, "FFMA R0, R0, R5, c[0x0][0x168]", "fma", "R0 R5", "R0", enc(1, false)),
      row(0x180L, "FFMA R6, R6, R5, c[0x0][0x168]", "fma", "R6 R5", "R6", enc(1, false)),
      row(0x190L, "FFMA R9, R9, R5, c[0x0][0x168]", "fma", "R9 R5", "R9", enc(1, false)),
      row(0x1a0L, "ISETP.GE.AND P0, PT, R4, c[0x0][0x160], PT", "alu", "R4", "P0", enc(1, false)),
      row(0x1b0L, "FFMA R10, R10, R5, c[0x0][0x168]", "fma", "R10 R5", "R10", enc(1, false)),
      row(0x1c0L, "FFMA R11, R11, R5, c[0x0][0x168]", "fma", "R11 R5", "R11", enc(1, false)),
      row(0x1d0L, "FFMA R12, R12, R5, c[0x0][0x168]", "fma", "R12 R5", "R12", enc(1, false)),
      row(0x1e0L, "FFMA R13, R13, R5, c[0x0][0x168]", "fma", "R13 R5", "R13", enc(1, false)),
      row(0x1f0L, "FFMA R14, R14, R5, c[0x0][0x168]", "fma", "R14 R5", "R14", enc(8, false)),
      row(0x200L, "@!P0 BRA 0x160", "-", "P0", "", enc(5, false))
    )
  )

  val sm120: Map[String, Vec[Row]] = Map(
    "loop_f1_p0" -> Vec(
      row(0xe0L, "UIADD3 UR4, UPT, UPT, UR4, 0x1, URZ;", "alu", "UR4", "UR4", enc(1, false)),
      row(0xf0L, "FFMA R15, R0, R15, 0.5;", "fma", "R0 R15", "R15", enc(3, false)),
      row(0x100L, "UISETP.NE.U32.AND UP0, UPT, UR4, URZ, UPT;", "alu", "UR4", "UP0", enc(9, false)),
      row(0x110L, "BRA.U UP0, 0xe0;", "-", "UP0", "", enc(5, false))
    ),
    "loop_f12_p0" -> Vec(
      row(0x240L, "UIADD3 UR4, UPT, UPT, UR4, 0x1, URZ;", "alu", "UR4", "UR4", enc(1, false)),
      row(0x250L, "FFMA R15, R6.reuse, R15, 0.5;", "fma", "R6 R15", "R15", enc(1, false)),
      row(0x260L, "FFMA R16, R6.reuse, R16, 0.5;", "fma", "R6 R16", "R16", enc(1, false)),
      row(0x270L, "FFMA R17, R6.reuse, R17, 0.5;", "fma", "R6 R17", "R17", enc(1, false)),
      row(0x280L, "UISETP.NE.U32.AND UP0, UPT, UR4, URZ, UPT;", "alu", "UR4", "UP0", enc(1, false)),
      row(0x290L, "FFMA R19, R6.reuse, R19, 0.5;", "fma", "R6 R19", "R19", enc(1, false)),
      row(0x2a0L, "FFMA R7, R6.reuse, R7, 0.5;", "fma", "R6 R7", "R7", enc(1, false)),
      row(0x2b0L, "FFMA R21, R6.reuse, R21, 0.5;", "fma", "R6 R21", "R21", enc(1, false)),
      row(0x2c0L, "FFMA R9, R6.reuse, R9, 0.5;", "fma", "R6 R9", "R9", enc(1, false)),
      row(0x2d0L, "FFMA R23, R6.reuse, R23, 0.5;", "fma", "R6 R23", "R23", enc(1, false)),
      row(0x2e0L, "FFMA R11, R6.reuse, R11, 0.5;", "fma", "R6 R11", "R11", enc(1, false)),
      row(0x2f0L, "FFMA R25, R6.reuse, R25, 0.5;", "fma", "R6 R25", "R25", enc(1, false)),
      row(0x300L, "FFMA R13, R6.reuse, R13, 0.5;", "fma", "R6 R13", "R13", enc(1, false)),
      row(0x310L, "FFMA R27, R6, R27, 0.5;", "fma", "R6 R27", "R27", enc(1, false)),
      row(0x320L, "BRA.U UP0, 0x240;", "-", "UP0", "", enc(6, false))
    ),
    "loop_f12_p2" -> Vec(
      row(0x260L, "UIADD3 UR4, UPT, UPT, UR4, 0x1, URZ;", "alu", "UR4", "UR4", enc(1, false)),
      row(0x270L, "FFMA R15, R6.reuse, R15, 0.5;", "fma", "R6 R15", "R15", enc(1, false)),
      row(0x280L, "FFMA R16, R6.reuse, R16, 0.5;", "fma", "R6 R16", "R16", enc(1, false)),
      row(0x290L, "FFMA R17, R6.reuse, R17, 0.5;", "fma", "R6 R17", "R17", enc(1, false)),
      row(0x2a0L, "UISETP.NE.U32.AND UP0, UPT, UR4, URZ, UPT;", "alu", "UR4", "UP0", enc(1, false)),
      row(0x2b0L, "FFMA R19, R6.reuse, R19, 0.5;", "fma", "R6 R19", "R19", enc(1, false)),
      row(0x2c0L, "FFMA R7, R6.reuse, R7, 0.5;", "fma", "R6 R7", "R7", enc(1, false)),
      row(0x2d0L, "FFMA R21, R6.reuse, R21, 0.5;", "fma", "R6 R21", "R21", enc(1, false)),
      row(0x2e0L, "FFMA R9, R6.reuse, R9, 0.5;", "fma", "R6 R9", "R9", enc(1, false)),
      row(0x2f0L, "FFMA R23, R6.reuse, R23, 0.5;", "fma", "R6 R23", "R23", enc(1, false)),
      row(0x300L, "FFMA R11, R6.reuse, R11, 0.5;", "fma", "R6 R11", "R11", enc(1, false)),
      row(0x310L, "FFMA R25, R6.reuse, R25, 0.5;", "fma", "R6 R25", "R25", enc(1, false)),
      row(0x320L, "FFMA R13, R6.reuse, R13, 0.5;", "fma", "R6 R13", "R13", enc(1, false)),
      row(0x330L, "FFMA R27, R6, R27, 0.5;", "fma", "R6 R27", "R27", enc(1, false)),
      row(0x340L, "BRA.U UP0, 0x260;", "-", "UP0", "", enc(6, false))
    ),
    "chain_f16" -> Vec(
      row(0xc0L, "FFMA R0, R0, R7, 0.5;", "fma", "R0 R7", "R0", enc(1, false)),
      row(0xd0L, "UIADD3 UR4, UPT, UPT, UR4, 0x1, URZ;", "alu", "UR4", "UR4", enc(3, false)),
      row(0xe0L, "FFMA R0, R0, R7, 0.5;", "fma", "R0 R7", "R0", enc(1, false)),
      row(0xf0L, "UISETP.NE.U32.AND UP0, UPT, UR4, URZ, UPT;", "alu", "UR4", "UP0", enc(3, false)),
      row(0x100L, "FFMA R0, R0, R7, 0.5;", "fma", "R0 R7", "R0", enc(4, false)),
      row(0x110L, "FFMA R0, R0, R7, 0.5;", "fma", "R0 R7", "R0", enc(4, false)),
      row(0x120L, "FFMA R0, R0, R7, 0.5;", "fma", "R0 R7", "R0", enc(4, false)),
      row(0x130L, "FFMA R0, R0, R7, 0.5;", "fma", "R0 R7", "R0", enc(4, false)),
      row(0x140L, "FFMA R0, R0, R7, 0.5;", "fma", "R0 R7", "R0", enc(4, false)),
      row(0x150L, "FFMA R0, R0, R7, 0.5;", "fma", "R0 R7", "R0", enc(4, false)),
      row(0x160L, "FFMA R0, R0, R7, 0.5;", "fma", "R0 R7", "R0", enc(4, false)),
      row(0x170L, "FFMA R0, R0, R7, 0.5;", "fma", "R0 R7", "R0", enc(4, false)),
      row(0x180L, "FFMA R0, R0, R7, 0.5;", "fma", "R0 R7", "R0", enc(4, false)),
      row(0x190L, "FFMA R0, R0, R7, 0.5;", "fma", "R0 R7", "R0", enc(4, false)),
      row(0x1a0L, "FFMA R0, R0, R7, 0.5;", "fma", "R0 R7", "R0", enc(4, false)),
      row(0x1b0L, "FFMA R0, R0, R7, 0.5;", "fma", "R0 R7", "R0", enc(4, false)),
      row(0x1c0L, "FFMA R0, R0, R7, 0.5;", "fma", "R0 R7", "R0", enc(4, false)),
      row(0x1d0L, "FFMA R0, R0, R7, 0.5;", "fma", "R0 R7", "R0", enc(1, false)),
      row(0x1e0L, "BRA.U UP0, 0xc0;", "-", "UP0", "", enc(6, false))
    )
  )

  val gfx1036: Map[String, Vec[Row]] = Map(
    "chain_ffma" -> Vec(
      row(0x5580L, "v_fma_f32 v1, v3, s1, s2 e64", "fma", "v3 s1 s2", "v1", est(1)),
      row(0x5588L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x558cL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x5590L, "v_fma_f32 v1, v1, s1, s2 e64", "fma", "v1 s1 s2", "v1", est(1)),
      row(0x5598L, "v_fma_f32 v1, v1, s1, s2 e64", "fma", "v1 s1 s2", "v1", est(1)),
      row(0x55a0L, "v_fma_f32 v1, v1, s1, s2 e64", "fma", "v1 s1 s2", "v1", est(1)),
      row(0x55a8L, "v_fma_f32 v1, v1, s1, s2 e64", "fma", "v1 s1 s2", "v1", est(1)),
      row(0x55b0L, "v_fma_f32 v1, v1, s1, s2 e64", "fma", "v1 s1 s2", "v1", est(1)),
      row(0x55b8L, "v_fma_f32 v1, v1, s1, s2 e64", "fma", "v1 s1 s2", "v1", est(1)),
      row(0x55c0L, "v_fma_f32 v3, v1, s1, s2 e64", "fma", "v1 s1 s2", "v3", est(1)),
      row(0x55c8L, "s_cbranch_scc1 -19", "-", "scc", "", est(1))
    ),
    "stream_ffma" -> Vec(
      row(0x59c0L, "v_fma_f32 v16, v16, s1, s2 e64", "fma", "v16 s1 s2", "v16", est(1)),
      row(0x59c8L, "v_fma_f32 v15, v15, s1, s2 e64", "fma", "v15 s1 s2", "v15", est(1)),
      row(0x59d0L, "v_fma_f32 v14, v14, s1, s2 e64", "fma", "v14 s1 s2", "v14", est(1)),
      row(0x59d8L, "v_fma_f32 v13, v13, s1, s2 e64", "fma", "v13 s1 s2", "v13", est(1)),
      row(0x59e0L, "v_fma_f32 v12, v12, s1, s2 e64", "fma", "v12 s1 s2", "v12", est(1)),
      row(0x59e8L, "v_fma_f32 v11, v11, s1, s2 e64", "fma", "v11 s1 s2", "v11", est(1)),
      row(0x59f0L, "v_fma_f32 v10, v10, s1, s2 e64", "fma", "v10 s1 s2", "v10", est(1)),
      row(0x59f8L, "v_fma_f32 v9, v9, s1, s2 e64", "fma", "v9 s1 s2", "v9", est(1)),
      row(0x5a00L, "v_fma_f32 v8, v8, s1, s2 e64", "fma", "v8 s1 s2", "v8", est(1)),
      row(0x5a08L, "v_fma_f32 v7, v7, s1, s2 e64", "fma", "v7 s1 s2", "v7", est(1)),
      row(0x5a10L, "v_fma_f32 v6, v6, s1, s2 e64", "fma", "v6 s1 s2", "v6", est(1)),
      row(0x5a18L, "v_fma_f32 v2, v2, s1, s2 e64", "fma", "v2 s1 s2", "v2", est(1)),
      row(0x5a20L, "v_fma_f32 v1, v1, s1, s2 e64", "fma", "v1 s1 s2", "v1", est(1)),
      row(0x5a28L, "v_fma_f32 v5, v5, s1, s2 e64", "fma", "v5 s1 s2", "v5", est(1)),
      row(0x5a30L, "v_fma_f32 v4, v4, s1, s2 e64", "fma", "v4 s1 s2", "v4", est(1)),
      row(0x5a38L, "v_fma_f32 v3, v3, s1, s2 e64", "fma", "v3 s1 s2", "v3", est(1)),
      row(0x5a40L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x5a44L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x5a48L, "s_cbranch_scc1 -35", "-", "scc", "", est(1))
    ),
    "stream_mufu" -> Vec(
      row("v_rcp_f32 v8, v8", "mufu", "v8", "v8", est(1)),
      row("v_rcp_f32 v7, v7", "mufu", "v7", "v7", est(1)),
      row("v_rcp_f32 v6, v6", "mufu", "v6", "v6", est(1)),
      row("v_rcp_f32 v2, v2", "mufu", "v2", "v2", est(1)),
      row("v_rcp_f32 v1, v1", "mufu", "v1", "v1", est(1)),
      row("v_rcp_f32 v5, v5", "mufu", "v5", "v5", est(1)),
      row("v_rcp_f32 v4, v4", "mufu", "v4", "v4", est(1)),
      row("v_rcp_f32 v3, v3", "mufu", "v3", "v3", est(1)),
      row("s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row("s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row("s_cbranch_scc1 -11", "-", "scc", "", est(1))
    ),
    "stream_dfma" -> Vec(
      row(
        0x63c0L,
        "v_fma_f64 v[15:16], v[15:16], v[17:18], v[19:20] e64",
        "fp64",
        "v15 v16 v17 v18 v19 v20",
        "v15 v16",
        est(1)
      ),
      row(
        0x63c8L,
        "v_fma_f64 v[13:14], v[13:14], v[17:18], v[19:20] e64",
        "fp64",
        "v13 v14 v17 v18 v19 v20",
        "v13 v14",
        est(1)
      ),
      row(
        0x63d0L,
        "v_fma_f64 v[11:12], v[11:12], v[17:18], v[19:20] e64",
        "fp64",
        "v11 v12 v17 v18 v19 v20",
        "v11 v12",
        est(1)
      ),
      row(
        0x63d8L,
        "v_fma_f64 v[9:10], v[9:10], v[17:18], v[19:20] e64",
        "fp64",
        "v9 v10 v17 v18 v19 v20",
        "v9 v10",
        est(1)
      ),
      row(
        0x63e0L,
        "v_fma_f64 v[7:8], v[7:8], v[17:18], v[19:20] e64",
        "fp64",
        "v7 v8 v17 v18 v19 v20",
        "v7 v8",
        est(1)
      ),
      row(
        0x63e8L,
        "v_fma_f64 v[5:6], v[5:6], v[17:18], v[19:20] e64",
        "fp64",
        "v5 v6 v17 v18 v19 v20",
        "v5 v6",
        est(1)
      ),
      row(
        0x63f0L,
        "v_fma_f64 v[3:4], v[3:4], v[17:18], v[19:20] e64",
        "fp64",
        "v3 v4 v17 v18 v19 v20",
        "v3 v4",
        est(1)
      ),
      row(
        0x63f8L,
        "v_fma_f64 v[1:2], v[1:2], v[17:18], v[19:20] e64",
        "fp64",
        "v1 v2 v17 v18 v19 v20",
        "v1 v2",
        est(1)
      ),
      row(0x6400L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x6404L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x6408L, "s_cbranch_scc1 -19", "-", "scc", "", est(1))
    ),
    "mixed_ldg" -> Vec(
      row(0x6780L, "v_and_b32 v2, lit(0x3ff), v1", "alu", "v1", "v2", est(1)),
      row(0x6788L, "v_add_nc_u32 v1, 32, v1", "alu", "v1", "v1", est(1)),
      row(0x678cL, "s_add_i32 s8, s8, -1", "-", "s8", "s8 scc", est(1)),
      row(0x6790L, "s_cmp_eq_u32 s8, 0", "-", "s8", "scc", est(1)),
      row(0x6794L, "v_lshlrev_b32 v4, 2, v2", "alu", "v2", "v4", est(1)),
      row(0x6798L, "v_xor_b32 v5, lit(0x80), v2", "alu", "v2", "v5", est(1)),
      row(0x67a0L, "v_xor_b32 v6, lit(0x100), v2", "alu", "v2", "v6", est(1)),
      row(0x67a8L, "v_xor_b32 v2, lit(0x200), v2", "alu", "v2", "v2", est(1)),
      row(0x67b0L, "global_load_dword v4, v4, s[14:15]", "-", "v4 s14 s15", "v4", est(1)),
      row(0x67b8L, "v_lshlrev_b32 v5, 2, v5", "alu", "v5", "v5", est(1)),
      row(0x67bcL, "v_lshlrev_b32 v6, 2, v6", "alu", "v6", "v6", est(1)),
      row(0x67c0L, "v_lshlrev_b32 v2, 2, v2", "alu", "v2", "v2", est(1)),
      row(0x67c4L, "s_clause 2", "-", "", "", est(1)),
      row(0x67c8L, "global_load_dword v5, v5, s[14:15]", "-", "v5 s14 s15", "v5", est(1)),
      row(0x67d0L, "global_load_dword v6, v6, s[14:15]", "-", "v6 s14 s15", "v6", est(1)),
      row(0x67d8L, "global_load_dword v2, v2, s[14:15]", "-", "v2 s14 s15", "v2", est(1)),
      row(0x67e0L, "s_waitcnt 16243", "-", "", "", est(1)),
      row(0x67e4L, "v_fmac_f32 v3, s9, v4", "fma", "s9 v4 v3", "v3", est(1)),
      row(0x67e8L, "s_waitcnt 16242", "-", "", "", est(1)),
      row(0x67ecL, "v_fmac_f32 v3, s10, v5", "fma", "s10 v5 v3", "v3", est(1)),
      row(0x67f0L, "s_waitcnt 16241", "-", "", "", est(1)),
      row(0x67f4L, "v_fmac_f32 v3, s9, v6", "fma", "s9 v6 v3", "v3", est(1)),
      row(0x67f8L, "s_waitcnt 16240", "-", "", "", est(1)),
      row(0x67fcL, "v_fmac_f32 v3, s10, v2", "fma", "s10 v2 v3", "v3", est(1)),
      row(0x6800L, "s_cbranch_scc0 -33", "-", "scc", "", est(1))
    ),
    "reduce_tree" -> Vec(
      row(0x6bc0L, "v_fma_f32 v1, v1, s1, s2 e64", "fma", "v1 s1 s2", "v1", est(1)),
      row(0x6bc8L, "v_fma_f32 v2, v2, s1, s2 e64", "fma", "v2 s1 s2", "v2", est(1)),
      row(0x6bd0L, "v_fma_f32 v4, v4, s1, s2 e64", "fma", "v4 s1 s2", "v4", est(1)),
      row(0x6bd8L, "v_fma_f32 v5, v5, s1, s2 e64", "fma", "v5 s1 s2", "v5", est(1)),
      row(0x6be0L, "v_fma_f32 v6, v6, s1, s2 e64", "fma", "v6 s1 s2", "v6", est(1)),
      row(0x6be8L, "v_fma_f32 v7, v7, s1, s2 e64", "fma", "v7 s1 s2", "v7", est(1)),
      row(0x6bf0L, "v_fma_f32 v8, v8, s1, s2 e64", "fma", "v8 s1 s2", "v8", est(1)),
      row(0x6bf8L, "v_fma_f32 v9, v9, s1, s2 e64", "fma", "v9 s1 s2", "v9", est(1)),
      row(0x6c00L, "v_add_f32 v10, v1, v2", "fma", "v1 v2", "v10", est(1)),
      row(0x6c04L, "v_add_f32 v11, v4, v5", "fma", "v4 v5", "v11", est(1)),
      row(0x6c08L, "v_add_f32 v12, v6, v7", "fma", "v6 v7", "v12", est(1)),
      row(0x6c0cL, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x6c10L, "v_add_f32 v13, v8, v9", "fma", "v8 v9", "v13", est(1)),
      row(0x6c14L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x6c18L, "v_add_f32 v10, v10, v11", "fma", "v10 v11", "v10", est(1)),
      row(0x6c1cL, "v_add_f32 v11, v12, v13", "fma", "v12 v13", "v11", est(1)),
      row(0x6c20L, "v_add_f32 v10, v10, v11", "fma", "v10 v11", "v10", est(1)),
      row(0x6c24L, "v_add_f32 v3, v3, v10", "fma", "v3 v10", "v3", est(1)),
      row(0x6c28L, "s_cbranch_scc1 -27", "-", "scc", "", est(1))
    ),
    "stream_ffma_1" -> Vec(
      row(0xe054L, "v_fma_f32 v1, v1, s1, s2", "fma", "v1 s1 s2", "v1", est(1)),
      row(0xe05cL, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xe060L, "s_cmp_eq_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xe064L, "s_cbranch_scc0 -5", "-", "scc", "", est(1))
    ),
    "stream_ffma_8" -> Vec(
      row(0xe700L, "v_fma_f32 v2, v2, s1, s2", "fma", "v2 s1 s2", "v2", est(1)),
      row(0xe708L, "v_fma_f32 v3, v3, s1, s2", "fma", "v3 s1 s2", "v3", est(1)),
      row(0xe710L, "v_fma_f32 v4, v4, s1, s2", "fma", "v4 s1 s2", "v4", est(1)),
      row(0xe718L, "v_fma_f32 v9, v9, s1, s2", "fma", "v9 s1 s2", "v9", est(1)),
      row(0xe720L, "v_fma_f32 v7, v7, s1, s2", "fma", "v7 s1 s2", "v7", est(1)),
      row(0xe728L, "v_fma_f32 v8, v8, s1, s2", "fma", "v8 s1 s2", "v8", est(1)),
      row(0xe730L, "v_fma_f32 v6, v6, s1, s2", "fma", "v6 s1 s2", "v6", est(1)),
      row(0xe738L, "v_fma_f32 v5, v5, s1, s2", "fma", "v5 s1 s2", "v5", est(1)),
      row(0xe740L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xe744L, "s_cmp_eq_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xe748L, "s_cbranch_scc0 -19", "-", "scc", "", est(1))
    ),
    "stream_ffma_64" -> Vec(
      row(0xf640L, "v_fma_f32 v2, v2, s1, s2", "fma", "v2 s1 s2", "v2", est(1)),
      row(0xf648L, "v_fma_f32 v3, v3, s1, s2", "fma", "v3 s1 s2", "v3", est(1)),
      row(0xf650L, "v_fma_f32 v4, v4, s1, s2", "fma", "v4 s1 s2", "v4", est(1)),
      row(0xf658L, "v_fma_f32 v5, v5, s1, s2", "fma", "v5 s1 s2", "v5", est(1)),
      row(0xf660L, "v_fma_f32 v6, v6, s1, s2", "fma", "v6 s1 s2", "v6", est(1)),
      row(0xf668L, "v_fma_f32 v7, v7, s1, s2", "fma", "v7 s1 s2", "v7", est(1)),
      row(0xf670L, "v_fma_f32 v8, v8, s1, s2", "fma", "v8 s1 s2", "v8", est(1)),
      row(0xf678L, "v_fma_f32 v9, v9, s1, s2", "fma", "v9 s1 s2", "v9", est(1)),
      row(0xf680L, "v_fma_f32 v10, v10, s1, s2", "fma", "v10 s1 s2", "v10", est(1)),
      row(0xf688L, "v_fma_f32 v11, v11, s1, s2", "fma", "v11 s1 s2", "v11", est(1)),
      row(0xf690L, "v_fma_f32 v12, v12, s1, s2", "fma", "v12 s1 s2", "v12", est(1)),
      row(0xf698L, "v_fma_f32 v13, v13, s1, s2", "fma", "v13 s1 s2", "v13", est(1)),
      row(0xf6a0L, "v_fma_f32 v14, v14, s1, s2", "fma", "v14 s1 s2", "v14", est(1)),
      row(0xf6a8L, "v_fma_f32 v15, v15, s1, s2", "fma", "v15 s1 s2", "v15", est(1)),
      row(0xf6b0L, "v_fma_f32 v16, v16, s1, s2", "fma", "v16 s1 s2", "v16", est(1)),
      row(0xf6b8L, "v_fma_f32 v17, v17, s1, s2", "fma", "v17 s1 s2", "v17", est(1)),
      row(0xf6c0L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0xf6c8L, "v_fma_f32 v19, v19, s1, s2", "fma", "v19 s1 s2", "v19", est(1)),
      row(0xf6d0L, "v_fma_f32 v20, v20, s1, s2", "fma", "v20 s1 s2", "v20", est(1)),
      row(0xf6d8L, "v_fma_f32 v21, v21, s1, s2", "fma", "v21 s1 s2", "v21", est(1)),
      row(0xf6e0L, "v_fma_f32 v22, v22, s1, s2", "fma", "v22 s1 s2", "v22", est(1)),
      row(0xf6e8L, "v_fma_f32 v23, v23, s1, s2", "fma", "v23 s1 s2", "v23", est(1)),
      row(0xf6f0L, "v_fma_f32 v24, v24, s1, s2", "fma", "v24 s1 s2", "v24", est(1)),
      row(0xf6f8L, "v_fma_f32 v25, v25, s1, s2", "fma", "v25 s1 s2", "v25", est(1)),
      row(0xf700L, "v_fma_f32 v26, v26, s1, s2", "fma", "v26 s1 s2", "v26", est(1)),
      row(0xf708L, "v_fma_f32 v27, v27, s1, s2", "fma", "v27 s1 s2", "v27", est(1)),
      row(0xf710L, "v_fma_f32 v28, v28, s1, s2", "fma", "v28 s1 s2", "v28", est(1)),
      row(0xf718L, "v_fma_f32 v29, v29, s1, s2", "fma", "v29 s1 s2", "v29", est(1)),
      row(0xf720L, "v_fma_f32 v30, v30, s1, s2", "fma", "v30 s1 s2", "v30", est(1)),
      row(0xf728L, "v_fma_f32 v31, v31, s1, s2", "fma", "v31 s1 s2", "v31", est(1)),
      row(0xf730L, "v_fma_f32 v32, v32, s1, s2", "fma", "v32 s1 s2", "v32", est(1)),
      row(0xf738L, "v_fma_f32 v33, v33, s1, s2", "fma", "v33 s1 s2", "v33", est(1)),
      row(0xf740L, "v_fma_f32 v34, v34, s1, s2", "fma", "v34 s1 s2", "v34", est(1)),
      row(0xf748L, "v_fma_f32 v35, v35, s1, s2", "fma", "v35 s1 s2", "v35", est(1)),
      row(0xf750L, "v_fma_f32 v36, v36, s1, s2", "fma", "v36 s1 s2", "v36", est(1)),
      row(0xf758L, "v_fma_f32 v37, v37, s1, s2", "fma", "v37 s1 s2", "v37", est(1)),
      row(0xf760L, "v_fma_f32 v38, v38, s1, s2", "fma", "v38 s1 s2", "v38", est(1)),
      row(0xf768L, "v_fma_f32 v39, v39, s1, s2", "fma", "v39 s1 s2", "v39", est(1)),
      row(0xf770L, "v_fma_f32 v40, v40, s1, s2", "fma", "v40 s1 s2", "v40", est(1)),
      row(0xf778L, "v_fma_f32 v41, v41, s1, s2", "fma", "v41 s1 s2", "v41", est(1)),
      row(0xf780L, "v_fma_f32 v42, v42, s1, s2", "fma", "v42 s1 s2", "v42", est(1)),
      row(0xf788L, "v_fma_f32 v43, v43, s1, s2", "fma", "v43 s1 s2", "v43", est(1)),
      row(0xf790L, "v_fma_f32 v44, v44, s1, s2", "fma", "v44 s1 s2", "v44", est(1)),
      row(0xf798L, "v_fma_f32 v45, v45, s1, s2", "fma", "v45 s1 s2", "v45", est(1)),
      row(0xf7a0L, "v_fma_f32 v46, v46, s1, s2", "fma", "v46 s1 s2", "v46", est(1)),
      row(0xf7a8L, "v_fma_f32 v47, v47, s1, s2", "fma", "v47 s1 s2", "v47", est(1)),
      row(0xf7b0L, "v_fma_f32 v48, v48, s1, s2", "fma", "v48 s1 s2", "v48", est(1)),
      row(0xf7b8L, "v_fma_f32 v49, v49, s1, s2", "fma", "v49 s1 s2", "v49", est(1)),
      row(0xf7c0L, "v_fma_f32 v50, v50, s1, s2", "fma", "v50 s1 s2", "v50", est(1)),
      row(0xf7c8L, "v_fma_f32 v51, v51, s1, s2", "fma", "v51 s1 s2", "v51", est(1)),
      row(0xf7d0L, "v_fma_f32 v52, v52, s1, s2", "fma", "v52 s1 s2", "v52", est(1)),
      row(0xf7d8L, "v_fma_f32 v53, v53, s1, s2", "fma", "v53 s1 s2", "v53", est(1)),
      row(0xf7e0L, "v_fma_f32 v54, v54, s1, s2", "fma", "v54 s1 s2", "v54", est(1)),
      row(0xf7e8L, "v_fma_f32 v55, v55, s1, s2", "fma", "v55 s1 s2", "v55", est(1)),
      row(0xf7f0L, "v_fma_f32 v56, v56, s1, s2", "fma", "v56 s1 s2", "v56", est(1)),
      row(0xf7f8L, "v_fma_f32 v57, v57, s1, s2", "fma", "v57 s1 s2", "v57", est(1)),
      row(0xf800L, "v_fma_f32 v58, v58, s1, s2", "fma", "v58 s1 s2", "v58", est(1)),
      row(0xf808L, "v_fma_f32 v59, v59, s1, s2", "fma", "v59 s1 s2", "v59", est(1)),
      row(0xf810L, "v_fma_f32 v60, v60, s1, s2", "fma", "v60 s1 s2", "v60", est(1)),
      row(0xf818L, "v_fma_f32 v65, v65, s1, s2", "fma", "v65 s1 s2", "v65", est(1)),
      row(0xf820L, "v_fma_f32 v63, v63, s1, s2", "fma", "v63 s1 s2", "v63", est(1)),
      row(0xf828L, "v_fma_f32 v64, v64, s1, s2", "fma", "v64 s1 s2", "v64", est(1)),
      row(0xf830L, "v_fma_f32 v62, v62, s1, s2", "fma", "v62 s1 s2", "v62", est(1)),
      row(0xf838L, "v_fma_f32 v61, v61, s1, s2", "fma", "v61 s1 s2", "v61", est(1)),
      row(0xf840L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xf844L, "s_cmp_eq_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xf848L, "s_cbranch_scc0 -131", "-", "scc", "", est(1))
    ),
    "chain_ffma_1" -> Vec(
      row(0xfa54L, "v_fma_f32 v1, v1, s1, s2", "fma", "v1 s1 s2", "v1", est(1)),
      row(0xfa5cL, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xfa60L, "s_cmp_eq_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xfa64L, "s_cbranch_scc0 -5", "-", "scc", "", est(1))
    ),
    "chain_ffma_64" -> Vec(
      row(0x11040L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11048L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x1104cL, "s_cmp_eq_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x11050L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11058L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11060L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11068L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11070L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11078L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11080L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11088L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11090L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11098L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x110a0L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x110a8L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x110b0L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x110b8L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x110c0L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x110c8L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x110d0L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x110d8L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x110e0L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x110e8L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x110f0L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x110f8L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11100L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11108L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11110L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11118L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11120L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11128L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11130L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11138L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11140L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11148L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11150L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11158L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11160L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11168L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11170L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11178L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11180L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11188L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11190L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11198L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x111a0L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x111a8L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x111b0L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x111b8L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x111c0L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x111c8L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x111d0L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x111d8L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x111e0L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x111e8L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x111f0L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x111f8L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11200L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11208L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11210L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11218L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11220L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11228L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11230L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11238L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11240L, "v_fma_f32 v18, v18, s1, s2", "fma", "v18 s1 s2", "v18", est(1)),
      row(0x11248L, "s_cbranch_scc0 -131", "-", "scc", "", est(1))
    ),
    "stream_mufu_1" -> Vec(
      row(0x11454L, "v_rcp_f32 v1, v1", "mufu", "v1", "v1", est(1)),
      row(0x11458L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x1145cL, "s_cmp_eq_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x11460L, "s_cbranch_scc0 -4", "-", "scc", "", est(1))
    ),
    "stream_mufu_8" -> Vec(
      row(0x11ae0L, "v_rcp_f32 v2, v2", "mufu", "v2", "v2", est(1)),
      row(0x11ae4L, "v_rcp_f32 v3, v3", "mufu", "v3", "v3", est(1)),
      row(0x11ae8L, "v_rcp_f32 v4, v4", "mufu", "v4", "v4", est(1)),
      row(0x11aecL, "v_rcp_f32 v9, v9", "mufu", "v9", "v9", est(1)),
      row(0x11af0L, "v_rcp_f32 v7, v7", "mufu", "v7", "v7", est(1)),
      row(0x11af4L, "v_rcp_f32 v8, v8", "mufu", "v8", "v8", est(1)),
      row(0x11af8L, "v_rcp_f32 v6, v6", "mufu", "v6", "v6", est(1)),
      row(0x11afcL, "v_rcp_f32 v5, v5", "mufu", "v5", "v5", est(1)),
      row(0x11b00L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x11b04L, "s_cmp_eq_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x11b08L, "s_cbranch_scc0 -11", "-", "scc", "", est(1))
    ),
    "stream_mufu_16" -> Vec(
      row(0x11d80L, "v_rcp_f32 v2, v2", "mufu", "v2", "v2", est(1)),
      row(0x11d84L, "v_rcp_f32 v3, v3", "mufu", "v3", "v3", est(1)),
      row(0x11d88L, "v_rcp_f32 v4, v4", "mufu", "v4", "v4", est(1)),
      row(0x11d8cL, "v_rcp_f32 v5, v5", "mufu", "v5", "v5", est(1)),
      row(0x11d90L, "v_rcp_f32 v6, v6", "mufu", "v6", "v6", est(1)),
      row(0x11d94L, "v_rcp_f32 v7, v7", "mufu", "v7", "v7", est(1)),
      row(0x11d98L, "v_rcp_f32 v8, v8", "mufu", "v8", "v8", est(1)),
      row(0x11d9cL, "v_rcp_f32 v9, v9", "mufu", "v9", "v9", est(1)),
      row(0x11da0L, "v_rcp_f32 v10, v10", "mufu", "v10", "v10", est(1)),
      row(0x11da4L, "v_rcp_f32 v11, v11", "mufu", "v11", "v11", est(1)),
      row(0x11da8L, "v_rcp_f32 v12, v12", "mufu", "v12", "v12", est(1)),
      row(0x11dacL, "v_rcp_f32 v17, v17", "mufu", "v17", "v17", est(1)),
      row(0x11db0L, "v_rcp_f32 v15, v15", "mufu", "v15", "v15", est(1)),
      row(0x11db4L, "v_rcp_f32 v16, v16", "mufu", "v16", "v16", est(1)),
      row(0x11db8L, "v_rcp_f32 v14, v14", "mufu", "v14", "v14", est(1)),
      row(0x11dbcL, "v_rcp_f32 v13, v13", "mufu", "v13", "v13", est(1)),
      row(0x11dc0L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x11dc4L, "s_cmp_eq_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x11dc8L, "s_cbranch_scc0 -19", "-", "scc", "", est(1))
    ),
    "stream_dfma_1" -> Vec(
      row(0x12c60L, "v_fma_f64 v[1:2], v[1:2], v[3:4], v[5:6]", "fp64", "v1 v2 v3 v4 v5 v6", "v1 v2", est(1)),
      row(0x12c68L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x12c6cL, "s_cmp_eq_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x12c70L, "s_cbranch_scc0 -5", "-", "scc", "", est(1))
    ),
    "stream_dfma_4" -> Vec(
      row(0x130a8L, "v_fma_f64 v[1:2], v[1:2], v[9:10], v[11:12]", "fp64", "v1 v2 v9 v10 v11 v12", "v1 v2", est(1)),
      row(0x130b0L, "v_fma_f64 v[3:4], v[3:4], v[9:10], v[11:12]", "fp64", "v3 v4 v9 v10 v11 v12", "v3 v4", est(1)),
      row(0x130b8L, "v_fma_f64 v[5:6], v[5:6], v[9:10], v[11:12]", "fp64", "v5 v6 v9 v10 v11 v12", "v5 v6", est(1)),
      row(0x130c0L, "v_fma_f64 v[7:8], v[7:8], v[9:10], v[11:12]", "fp64", "v7 v8 v9 v10 v11 v12", "v7 v8", est(1)),
      row(0x130c8L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x130ccL, "s_cmp_eq_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x130d0L, "s_cbranch_scc0 -11", "-", "scc", "", est(1))
    ),
    "stream_dfma_16" -> Vec(
      row(0x13700L, "v_fma_f64 v[1:2], v[1:2], v[33:34], v[35:36]", "fp64", "v1 v2 v33 v34 v35 v36", "v1 v2", est(1)),
      row(0x13708L, "v_fma_f64 v[3:4], v[3:4], v[33:34], v[35:36]", "fp64", "v3 v4 v33 v34 v35 v36", "v3 v4", est(1)),
      row(0x13710L, "v_fma_f64 v[5:6], v[5:6], v[33:34], v[35:36]", "fp64", "v5 v6 v33 v34 v35 v36", "v5 v6", est(1)),
      row(0x13718L, "v_fma_f64 v[7:8], v[7:8], v[33:34], v[35:36]", "fp64", "v7 v8 v33 v34 v35 v36", "v7 v8", est(1)),
      row(
        0x13720L,
        "v_fma_f64 v[9:10], v[9:10], v[33:34], v[35:36]",
        "fp64",
        "v9 v10 v33 v34 v35 v36",
        "v9 v10",
        est(1)
      ),
      row(
        0x13728L,
        "v_fma_f64 v[11:12], v[11:12], v[33:34], v[35:36]",
        "fp64",
        "v11 v12 v33 v34 v35 v36",
        "v11 v12",
        est(1)
      ),
      row(
        0x13730L,
        "v_fma_f64 v[13:14], v[13:14], v[33:34], v[35:36]",
        "fp64",
        "v13 v14 v33 v34 v35 v36",
        "v13 v14",
        est(1)
      ),
      row(
        0x13738L,
        "v_fma_f64 v[15:16], v[15:16], v[33:34], v[35:36]",
        "fp64",
        "v15 v16 v33 v34 v35 v36",
        "v15 v16",
        est(1)
      ),
      row(
        0x13740L,
        "v_fma_f64 v[17:18], v[17:18], v[33:34], v[35:36]",
        "fp64",
        "v17 v18 v33 v34 v35 v36",
        "v17 v18",
        est(1)
      ),
      row(
        0x13748L,
        "v_fma_f64 v[19:20], v[19:20], v[33:34], v[35:36]",
        "fp64",
        "v19 v20 v33 v34 v35 v36",
        "v19 v20",
        est(1)
      ),
      row(
        0x13750L,
        "v_fma_f64 v[21:22], v[21:22], v[33:34], v[35:36]",
        "fp64",
        "v21 v22 v33 v34 v35 v36",
        "v21 v22",
        est(1)
      ),
      row(
        0x13758L,
        "v_fma_f64 v[23:24], v[23:24], v[33:34], v[35:36]",
        "fp64",
        "v23 v24 v33 v34 v35 v36",
        "v23 v24",
        est(1)
      ),
      row(
        0x13760L,
        "v_fma_f64 v[25:26], v[25:26], v[33:34], v[35:36]",
        "fp64",
        "v25 v26 v33 v34 v35 v36",
        "v25 v26",
        est(1)
      ),
      row(
        0x13768L,
        "v_fma_f64 v[27:28], v[27:28], v[33:34], v[35:36]",
        "fp64",
        "v27 v28 v33 v34 v35 v36",
        "v27 v28",
        est(1)
      ),
      row(
        0x13770L,
        "v_fma_f64 v[29:30], v[29:30], v[33:34], v[35:36]",
        "fp64",
        "v29 v30 v33 v34 v35 v36",
        "v29 v30",
        est(1)
      ),
      row(
        0x13778L,
        "v_fma_f64 v[31:32], v[31:32], v[33:34], v[35:36]",
        "fp64",
        "v31 v32 v33 v34 v35 v36",
        "v31 v32",
        est(1)
      ),
      row(0x13780L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x13784L, "s_cmp_eq_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x13788L, "s_cbranch_scc0 -35", "-", "scc", "", est(1))
    ),
    "stream_dfma_16_wide" -> Vec(
      row(0x7510L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(
        0x7514L,
        "v_fma_f64 v[34:35], v[34:35], v[36:37], v[38:39]",
        "fp64",
        "v34 v35 v36 v37 v38 v39",
        "v34 v35",
        est(1)
      ),
      row(0x751cL, "s_cmp_eq_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(
        0x7520L,
        "v_fma_f64 v[32:33], v[32:33], v[36:37], v[38:39]",
        "fp64",
        "v32 v33 v36 v37 v38 v39",
        "v32 v33",
        est(1)
      ),
      row(
        0x7528L,
        "v_fma_f64 v[30:31], v[30:31], v[36:37], v[38:39]",
        "fp64",
        "v30 v31 v36 v37 v38 v39",
        "v30 v31",
        est(1)
      ),
      row(
        0x7530L,
        "v_fma_f64 v[28:29], v[28:29], v[36:37], v[38:39]",
        "fp64",
        "v28 v29 v36 v37 v38 v39",
        "v28 v29",
        est(1)
      ),
      row(
        0x7538L,
        "v_fma_f64 v[26:27], v[26:27], v[36:37], v[38:39]",
        "fp64",
        "v26 v27 v36 v37 v38 v39",
        "v26 v27",
        est(1)
      ),
      row(
        0x7540L,
        "v_fma_f64 v[24:25], v[24:25], v[36:37], v[38:39]",
        "fp64",
        "v24 v25 v36 v37 v38 v39",
        "v24 v25",
        est(1)
      ),
      row(
        0x7548L,
        "v_fma_f64 v[22:23], v[22:23], v[36:37], v[38:39]",
        "fp64",
        "v22 v23 v36 v37 v38 v39",
        "v22 v23",
        est(1)
      ),
      row(
        0x7550L,
        "v_fma_f64 v[20:21], v[20:21], v[36:37], v[38:39]",
        "fp64",
        "v20 v21 v36 v37 v38 v39",
        "v20 v21",
        est(1)
      ),
      row(
        0x7558L,
        "v_fma_f64 v[18:19], v[18:19], v[36:37], v[38:39]",
        "fp64",
        "v18 v19 v36 v37 v38 v39",
        "v18 v19",
        est(1)
      ),
      row(
        0x7560L,
        "v_fma_f64 v[16:17], v[16:17], v[36:37], v[38:39]",
        "fp64",
        "v16 v17 v36 v37 v38 v39",
        "v16 v17",
        est(1)
      ),
      row(
        0x7568L,
        "v_fma_f64 v[14:15], v[14:15], v[36:37], v[38:39]",
        "fp64",
        "v14 v15 v36 v37 v38 v39",
        "v14 v15",
        est(1)
      ),
      row(
        0x7570L,
        "v_fma_f64 v[12:13], v[12:13], v[36:37], v[38:39]",
        "fp64",
        "v12 v13 v36 v37 v38 v39",
        "v12 v13",
        est(1)
      ),
      row(
        0x7578L,
        "v_fma_f64 v[10:11], v[10:11], v[36:37], v[38:39]",
        "fp64",
        "v10 v11 v36 v37 v38 v39",
        "v10 v11",
        est(1)
      ),
      row(0x7580L, "v_fma_f64 v[8:9], v[8:9], v[36:37], v[38:39]", "fp64", "v8 v9 v36 v37 v38 v39", "v8 v9", est(1)),
      row(0x7588L, "v_fma_f64 v[6:7], v[6:7], v[36:37], v[38:39]", "fp64", "v6 v7 v36 v37 v38 v39", "v6 v7", est(1)),
      row(0x7590L, "v_fma_f64 v[4:5], v[4:5], v[36:37], v[38:39]", "fp64", "v4 v5 v36 v37 v38 v39", "v4 v5", est(1)),
      row(0x7598L, "s_cbranch_scc0 -35", "-", "scc", "", est(1))
    ),
    "stream_dfma_rate" -> Vec(
      row(0x7a80L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(
        0x7a84L,
        "v_fma_f64 v[10:11], v[10:11], v[12:13], v[14:15]",
        "fp64",
        "v10 v11 v12 v13 v14 v15",
        "v10 v11",
        est(1)
      ),
      row(0x7a8cL, "s_cmp_eq_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x7a90L, "v_fma_f64 v[8:9], v[8:9], v[12:13], v[14:15]", "fp64", "v8 v9 v12 v13 v14 v15", "v8 v9", est(1)),
      row(0x7a98L, "v_fma_f64 v[6:7], v[6:7], v[12:13], v[14:15]", "fp64", "v6 v7 v12 v13 v14 v15", "v6 v7", est(1)),
      row(0x7aa0L, "v_fma_f64 v[4:5], v[4:5], v[12:13], v[14:15]", "fp64", "v4 v5 v12 v13 v14 v15", "v4 v5", est(1)),
      row(0x7aa8L, "s_cbranch_scc0 -11", "-", "scc", "", est(1))
    ),
    "stream_mufu_16_wide" -> Vec(
      row(0x6980L, "v_rcp_f32 v36, v36", "mufu", "v36", "v36", est(1)),
      row(0x6984L, "v_rcp_f32 v37, v37", "mufu", "v37", "v37", est(1)),
      row(0x6988L, "v_rcp_f32 v38, v38", "mufu", "v38", "v38", est(1)),
      row(0x698cL, "v_rcp_f32 v31, v31", "mufu", "v31", "v31", est(1)),
      row(0x6990L, "v_rcp_f32 v32, v32", "mufu", "v32", "v32", est(1)),
      row(0x6994L, "v_rcp_f32 v33, v33", "mufu", "v33", "v33", est(1)),
      row(0x6998L, "v_rcp_f32 v34, v34", "mufu", "v34", "v34", est(1)),
      row(0x699cL, "v_rcp_f32 v35, v35", "mufu", "v35", "v35", est(1)),
      row(0x69a0L, "v_rcp_f32 v28, v28", "mufu", "v28", "v28", est(1)),
      row(0x69a4L, "v_rcp_f32 v29, v29", "mufu", "v29", "v29", est(1)),
      row(0x69a8L, "v_rcp_f32 v30, v30", "mufu", "v30", "v30", est(1)),
      row(0x69acL, "v_rcp_f32 v27, v27", "mufu", "v27", "v27", est(1)),
      row(0x69b0L, "v_rcp_f32 v26, v26", "mufu", "v26", "v26", est(1)),
      row(0x69b4L, "v_rcp_f32 v24, v24", "mufu", "v24", "v24", est(1)),
      row(0x69b8L, "v_rcp_f32 v25, v25", "mufu", "v25", "v25", est(1)),
      row(0x69bcL, "v_rcp_f32 v22, v22", "mufu", "v22", "v22", est(1)),
      row(0x69c0L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x69c4L, "s_cmp_eq_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x69c8L, "s_cbranch_scc0 -19", "-", "scc", "", est(1))
    ),
    "ctl_f16_tail" -> Vec(
      row(0x129c0L, "v_fma_f32 v3, v3, s5, s6", "fma", "v3 s5 s6", "v3", est(1)),
      row(0x129c8L, "v_fma_f32 v4, v4, s5, s6", "fma", "v4 s5 s6", "v4", est(1)),
      row(0x129d0L, "v_fma_f32 v5, v5, s5, s6", "fma", "v5 s5 s6", "v5", est(1)),
      row(0x129d8L, "v_fma_f32 v6, v6, s5, s6", "fma", "v6 s5 s6", "v6", est(1)),
      row(0x129e0L, "v_fma_f32 v7, v7, s5, s6", "fma", "v7 s5 s6", "v7", est(1)),
      row(0x129e8L, "v_fma_f32 v8, v8, s5, s6", "fma", "v8 s5 s6", "v8", est(1)),
      row(0x129f0L, "v_fma_f32 v9, v9, s5, s6", "fma", "v9 s5 s6", "v9", est(1)),
      row(0x129f8L, "v_fma_f32 v10, v10, s5, s6", "fma", "v10 s5 s6", "v10", est(1)),
      row(0x12a00L, "v_fma_f32 v11, v11, s5, s6", "fma", "v11 s5 s6", "v11", est(1)),
      row(0x12a08L, "v_fma_f32 v12, v12, s5, s6", "fma", "v12 s5 s6", "v12", est(1)),
      row(0x12a10L, "v_fma_f32 v13, v13, s5, s6", "fma", "v13 s5 s6", "v13", est(1)),
      row(0x12a18L, "v_fma_f32 v18, v18, s5, s6", "fma", "v18 s5 s6", "v18", est(1)),
      row(0x12a20L, "v_fma_f32 v17, v17, s5, s6", "fma", "v17 s5 s6", "v17", est(1)),
      row(0x12a28L, "v_fma_f32 v16, v16, s5, s6", "fma", "v16 s5 s6", "v16", est(1)),
      row(0x12a30L, "v_fma_f32 v15, v15, s5, s6", "fma", "v15 s5 s6", "v15", est(1)),
      row(0x12a38L, "v_fma_f32 v14, v14, s5, s6", "fma", "v14 s5 s6", "v14", est(1)),
      row(0x12a40L, "s_add_i32 s17, s17, -1", "-", "s17", "s17 scc", est(1)),
      row(0x12a44L, "s_cmp_lg_u32 s17, 0", "-", "s17", "scc", est(1)),
      row(0x12a48L, "s_cbranch_scc1 -35", "-", "scc", "", est(1))
    ),
    "ctl_f16_head" -> Vec(
      row(0x13dc0L, "s_add_i32 s17, s17, -1", "-", "s17", "s17 scc", est(1)),
      row(0x13dc4L, "s_cmp_lg_u32 s17, 0", "-", "s17", "scc", est(1)),
      row(0x13dc8L, "v_fma_f32 v3, v3, s5, s6", "fma", "v3 s5 s6", "v3", est(1)),
      row(0x13dd0L, "v_fma_f32 v4, v4, s5, s6", "fma", "v4 s5 s6", "v4", est(1)),
      row(0x13dd8L, "v_fma_f32 v5, v5, s5, s6", "fma", "v5 s5 s6", "v5", est(1)),
      row(0x13de0L, "v_fma_f32 v6, v6, s5, s6", "fma", "v6 s5 s6", "v6", est(1)),
      row(0x13de8L, "v_fma_f32 v7, v7, s5, s6", "fma", "v7 s5 s6", "v7", est(1)),
      row(0x13df0L, "v_fma_f32 v8, v8, s5, s6", "fma", "v8 s5 s6", "v8", est(1)),
      row(0x13df8L, "v_fma_f32 v9, v9, s5, s6", "fma", "v9 s5 s6", "v9", est(1)),
      row(0x13e00L, "v_fma_f32 v10, v10, s5, s6", "fma", "v10 s5 s6", "v10", est(1)),
      row(0x13e08L, "v_fma_f32 v11, v11, s5, s6", "fma", "v11 s5 s6", "v11", est(1)),
      row(0x13e10L, "v_fma_f32 v12, v12, s5, s6", "fma", "v12 s5 s6", "v12", est(1)),
      row(0x13e18L, "v_fma_f32 v13, v13, s5, s6", "fma", "v13 s5 s6", "v13", est(1)),
      row(0x13e20L, "v_fma_f32 v18, v18, s5, s6", "fma", "v18 s5 s6", "v18", est(1)),
      row(0x13e28L, "v_fma_f32 v17, v17, s5, s6", "fma", "v17 s5 s6", "v17", est(1)),
      row(0x13e30L, "v_fma_f32 v16, v16, s5, s6", "fma", "v16 s5 s6", "v16", est(1)),
      row(0x13e38L, "v_fma_f32 v15, v15, s5, s6", "fma", "v15 s5 s6", "v15", est(1)),
      row(0x13e40L, "v_fma_f32 v14, v14, s5, s6", "fma", "v14 s5 s6", "v14", est(1)),
      row(0x13e48L, "s_cbranch_scc1 -35", "-", "scc", "", est(1))
    ),
    "ctl_f16_head1" -> Vec(
      row(0x183c0L, "s_sub_u32 s17, s17, 1", "-", "s17", "s17 scc", est(1)),
      row(0x183c4L, "v_fma_f32 v3, v3, s5, s6", "fma", "v3 s5 s6", "v3", est(1)),
      row(0x183ccL, "v_fma_f32 v4, v4, s5, s6", "fma", "v4 s5 s6", "v4", est(1)),
      row(0x183d4L, "v_fma_f32 v5, v5, s5, s6", "fma", "v5 s5 s6", "v5", est(1)),
      row(0x183dcL, "v_fma_f32 v6, v6, s5, s6", "fma", "v6 s5 s6", "v6", est(1)),
      row(0x183e4L, "v_fma_f32 v7, v7, s5, s6", "fma", "v7 s5 s6", "v7", est(1)),
      row(0x183ecL, "v_fma_f32 v8, v8, s5, s6", "fma", "v8 s5 s6", "v8", est(1)),
      row(0x183f4L, "v_fma_f32 v9, v9, s5, s6", "fma", "v9 s5 s6", "v9", est(1)),
      row(0x183fcL, "v_fma_f32 v10, v10, s5, s6", "fma", "v10 s5 s6", "v10", est(1)),
      row(0x18404L, "v_fma_f32 v11, v11, s5, s6", "fma", "v11 s5 s6", "v11", est(1)),
      row(0x1840cL, "v_fma_f32 v12, v12, s5, s6", "fma", "v12 s5 s6", "v12", est(1)),
      row(0x18414L, "v_fma_f32 v13, v13, s5, s6", "fma", "v13 s5 s6", "v13", est(1)),
      row(0x1841cL, "v_fma_f32 v18, v18, s5, s6", "fma", "v18 s5 s6", "v18", est(1)),
      row(0x18424L, "v_fma_f32 v17, v17, s5, s6", "fma", "v17 s5 s6", "v17", est(1)),
      row(0x1842cL, "v_fma_f32 v16, v16, s5, s6", "fma", "v16 s5 s6", "v16", est(1)),
      row(0x18434L, "v_fma_f32 v15, v15, s5, s6", "fma", "v15 s5 s6", "v15", est(1)),
      row(0x1843cL, "v_fma_f32 v14, v14, s5, s6", "fma", "v14 s5 s6", "v14", est(1)),
      row(0x18444L, "s_cbranch_scc0 -34", "-", "scc", "", est(1))
    ),
    "ctl_f16_tail1" -> Vec(
      row(0x187c0L, "v_fma_f32 v3, v3, s5, s6", "fma", "v3 s5 s6", "v3", est(1)),
      row(0x187c8L, "v_fma_f32 v4, v4, s5, s6", "fma", "v4 s5 s6", "v4", est(1)),
      row(0x187d0L, "v_fma_f32 v5, v5, s5, s6", "fma", "v5 s5 s6", "v5", est(1)),
      row(0x187d8L, "v_fma_f32 v6, v6, s5, s6", "fma", "v6 s5 s6", "v6", est(1)),
      row(0x187e0L, "v_fma_f32 v7, v7, s5, s6", "fma", "v7 s5 s6", "v7", est(1)),
      row(0x187e8L, "v_fma_f32 v8, v8, s5, s6", "fma", "v8 s5 s6", "v8", est(1)),
      row(0x187f0L, "v_fma_f32 v9, v9, s5, s6", "fma", "v9 s5 s6", "v9", est(1)),
      row(0x187f8L, "v_fma_f32 v10, v10, s5, s6", "fma", "v10 s5 s6", "v10", est(1)),
      row(0x18800L, "v_fma_f32 v11, v11, s5, s6", "fma", "v11 s5 s6", "v11", est(1)),
      row(0x18808L, "v_fma_f32 v12, v12, s5, s6", "fma", "v12 s5 s6", "v12", est(1)),
      row(0x18810L, "v_fma_f32 v13, v13, s5, s6", "fma", "v13 s5 s6", "v13", est(1)),
      row(0x18818L, "v_fma_f32 v18, v18, s5, s6", "fma", "v18 s5 s6", "v18", est(1)),
      row(0x18820L, "v_fma_f32 v17, v17, s5, s6", "fma", "v17 s5 s6", "v17", est(1)),
      row(0x18828L, "v_fma_f32 v16, v16, s5, s6", "fma", "v16 s5 s6", "v16", est(1)),
      row(0x18830L, "v_fma_f32 v15, v15, s5, s6", "fma", "v15 s5 s6", "v15", est(1)),
      row(0x18838L, "v_fma_f32 v14, v14, s5, s6", "fma", "v14 s5 s6", "v14", est(1)),
      row(0x18840L, "s_sub_u32 s17, s17, 1", "-", "s17", "s17 scc", est(1)),
      row(0x18844L, "s_cbranch_scc0 -34", "-", "scc", "", est(1))
    ),
    "ctl_f16_tail_add2" -> Vec(
      row(0x145c0L, "v_fma_f32 v3, v3, s5, s6", "fma", "v3 s5 s6", "v3", est(1)),
      row(0x145c8L, "v_fma_f32 v4, v4, s5, s6", "fma", "v4 s5 s6", "v4", est(1)),
      row(0x145d0L, "v_fma_f32 v5, v5, s5, s6", "fma", "v5 s5 s6", "v5", est(1)),
      row(0x145d8L, "v_fma_f32 v6, v6, s5, s6", "fma", "v6 s5 s6", "v6", est(1)),
      row(0x145e0L, "v_fma_f32 v7, v7, s5, s6", "fma", "v7 s5 s6", "v7", est(1)),
      row(0x145e8L, "v_fma_f32 v8, v8, s5, s6", "fma", "v8 s5 s6", "v8", est(1)),
      row(0x145f0L, "v_fma_f32 v9, v9, s5, s6", "fma", "v9 s5 s6", "v9", est(1)),
      row(0x145f8L, "v_fma_f32 v10, v10, s5, s6", "fma", "v10 s5 s6", "v10", est(1)),
      row(0x14600L, "v_fma_f32 v11, v11, s5, s6", "fma", "v11 s5 s6", "v11", est(1)),
      row(0x14608L, "v_fma_f32 v12, v12, s5, s6", "fma", "v12 s5 s6", "v12", est(1)),
      row(0x14610L, "v_fma_f32 v13, v13, s5, s6", "fma", "v13 s5 s6", "v13", est(1)),
      row(0x14618L, "v_fma_f32 v18, v18, s5, s6", "fma", "v18 s5 s6", "v18", est(1)),
      row(0x14620L, "v_fma_f32 v17, v17, s5, s6", "fma", "v17 s5 s6", "v17", est(1)),
      row(0x14628L, "v_fma_f32 v16, v16, s5, s6", "fma", "v16 s5 s6", "v16", est(1)),
      row(0x14630L, "v_fma_f32 v15, v15, s5, s6", "fma", "v15 s5 s6", "v15", est(1)),
      row(0x14638L, "v_fma_f32 v14, v14, s5, s6", "fma", "v14 s5 s6", "v14", est(1)),
      row(0x14640L, "s_add_i32 s4, s4, 1", "-", "s4", "s4 scc", est(1)),
      row(0x14644L, "s_add_i32 s16, s16, 1", "-", "s16", "s16 scc", est(1)),
      row(0x14648L, "s_add_i32 s17, s17, -1", "-", "s17", "s17 scc", est(1)),
      row(0x1464cL, "s_cmp_lg_u32 s17, 0", "-", "s17", "scc", est(1)),
      row(0x14650L, "s_cbranch_scc1 -37", "-", "scc", "", est(1))
    ),
    "ctl_f16_tail_add8" -> Vec(
      row(0x14dc0L, "v_fma_f32 v3, v3, s5, s6", "fma", "v3 s5 s6", "v3", est(1)),
      row(0x14dc8L, "v_fma_f32 v4, v4, s5, s6", "fma", "v4 s5 s6", "v4", est(1)),
      row(0x14dd0L, "v_fma_f32 v5, v5, s5, s6", "fma", "v5 s5 s6", "v5", est(1)),
      row(0x14dd8L, "v_fma_f32 v6, v6, s5, s6", "fma", "v6 s5 s6", "v6", est(1)),
      row(0x14de0L, "v_fma_f32 v7, v7, s5, s6", "fma", "v7 s5 s6", "v7", est(1)),
      row(0x14de8L, "v_fma_f32 v8, v8, s5, s6", "fma", "v8 s5 s6", "v8", est(1)),
      row(0x14df0L, "v_fma_f32 v9, v9, s5, s6", "fma", "v9 s5 s6", "v9", est(1)),
      row(0x14df8L, "v_fma_f32 v10, v10, s5, s6", "fma", "v10 s5 s6", "v10", est(1)),
      row(0x14e00L, "v_fma_f32 v11, v11, s5, s6", "fma", "v11 s5 s6", "v11", est(1)),
      row(0x14e08L, "v_fma_f32 v12, v12, s5, s6", "fma", "v12 s5 s6", "v12", est(1)),
      row(0x14e10L, "v_fma_f32 v13, v13, s5, s6", "fma", "v13 s5 s6", "v13", est(1)),
      row(0x14e18L, "v_fma_f32 v18, v18, s5, s6", "fma", "v18 s5 s6", "v18", est(1)),
      row(0x14e20L, "v_fma_f32 v17, v17, s5, s6", "fma", "v17 s5 s6", "v17", est(1)),
      row(0x14e28L, "v_fma_f32 v16, v16, s5, s6", "fma", "v16 s5 s6", "v16", est(1)),
      row(0x14e30L, "v_fma_f32 v15, v15, s5, s6", "fma", "v15 s5 s6", "v15", est(1)),
      row(0x14e38L, "v_fma_f32 v14, v14, s5, s6", "fma", "v14 s5 s6", "v14", est(1)),
      row(0x14e40L, "s_add_i32 s4, s4, 1", "-", "s4", "s4 scc", est(1)),
      row(0x14e44L, "s_add_i32 s16, s16, 1", "-", "s16", "s16 scc", est(1)),
      row(0x14e48L, "s_add_i32 s10, s10, 1", "-", "s10", "s10 scc", est(1)),
      row(0x14e4cL, "s_add_i32 s13, s13, 1", "-", "s13", "s13 scc", est(1)),
      row(0x14e50L, "s_add_i32 s11, s11, 1", "-", "s11", "s11 scc", est(1)),
      row(0x14e54L, "s_add_i32 s14, s14, 1", "-", "s14", "s14 scc", est(1)),
      row(0x14e58L, "s_add_i32 s12, s12, 1", "-", "s12", "s12 scc", est(1)),
      row(0x14e5cL, "s_add_i32 s15, s15, 1", "-", "s15", "s15 scc", est(1)),
      row(0x14e60L, "s_add_i32 s17, s17, -1", "-", "s17", "s17 scc", est(1)),
      row(0x14e64L, "s_cmp_lg_u32 s17, 0", "-", "s17", "scc", est(1)),
      row(0x14e68L, "s_cbranch_scc1 -43", "-", "scc", "", est(1))
    ),
    "ctl_f16_mid" -> Vec(
      row(0x141c0L, "v_fma_f32 v3, v3, s5, s6", "fma", "v3 s5 s6", "v3", est(1)),
      row(0x141c8L, "v_fma_f32 v4, v4, s5, s6", "fma", "v4 s5 s6", "v4", est(1)),
      row(0x141d0L, "v_fma_f32 v5, v5, s5, s6", "fma", "v5 s5 s6", "v5", est(1)),
      row(0x141d8L, "v_fma_f32 v6, v6, s5, s6", "fma", "v6 s5 s6", "v6", est(1)),
      row(0x141e0L, "s_add_i32 s17, s17, -1", "-", "s17", "s17 scc", est(1)),
      row(0x141e4L, "v_fma_f32 v7, v7, s5, s6", "fma", "v7 s5 s6", "v7", est(1)),
      row(0x141ecL, "v_fma_f32 v8, v8, s5, s6", "fma", "v8 s5 s6", "v8", est(1)),
      row(0x141f4L, "v_fma_f32 v9, v9, s5, s6", "fma", "v9 s5 s6", "v9", est(1)),
      row(0x141fcL, "v_fma_f32 v10, v10, s5, s6", "fma", "v10 s5 s6", "v10", est(1)),
      row(0x14204L, "v_fma_f32 v11, v11, s5, s6", "fma", "v11 s5 s6", "v11", est(1)),
      row(0x1420cL, "v_fma_f32 v12, v12, s5, s6", "fma", "v12 s5 s6", "v12", est(1)),
      row(0x14214L, "v_fma_f32 v13, v13, s5, s6", "fma", "v13 s5 s6", "v13", est(1)),
      row(0x1421cL, "v_fma_f32 v18, v18, s5, s6", "fma", "v18 s5 s6", "v18", est(1)),
      row(0x14224L, "s_cmp_lg_u32 s17, 0", "-", "s17", "scc", est(1)),
      row(0x14228L, "v_fma_f32 v17, v17, s5, s6", "fma", "v17 s5 s6", "v17", est(1)),
      row(0x14230L, "v_fma_f32 v16, v16, s5, s6", "fma", "v16 s5 s6", "v16", est(1)),
      row(0x14238L, "v_fma_f32 v15, v15, s5, s6", "fma", "v15 s5 s6", "v15", est(1)),
      row(0x14240L, "v_fma_f32 v14, v14, s5, s6", "fma", "v14 s5 s6", "v14", est(1)),
      row(0x14248L, "s_cbranch_scc1 -35", "-", "scc", "", est(1))
    ),
    "ctl_f16_unroll2" -> Vec(
      row(0x15dc0L, "v_fma_f32 v3, v3, s5, s6", "fma", "v3 s5 s6", "v3", est(1)),
      row(0x15dc8L, "v_fma_f32 v4, v4, s5, s6", "fma", "v4 s5 s6", "v4", est(1)),
      row(0x15dd0L, "v_fma_f32 v5, v5, s5, s6", "fma", "v5 s5 s6", "v5", est(1)),
      row(0x15dd8L, "v_fma_f32 v6, v6, s5, s6", "fma", "v6 s5 s6", "v6", est(1)),
      row(0x15de0L, "v_fma_f32 v7, v7, s5, s6", "fma", "v7 s5 s6", "v7", est(1)),
      row(0x15de8L, "v_fma_f32 v8, v8, s5, s6", "fma", "v8 s5 s6", "v8", est(1)),
      row(0x15df0L, "v_fma_f32 v9, v9, s5, s6", "fma", "v9 s5 s6", "v9", est(1)),
      row(0x15df8L, "v_fma_f32 v10, v10, s5, s6", "fma", "v10 s5 s6", "v10", est(1)),
      row(0x15e00L, "v_fma_f32 v11, v11, s5, s6", "fma", "v11 s5 s6", "v11", est(1)),
      row(0x15e08L, "v_fma_f32 v12, v12, s5, s6", "fma", "v12 s5 s6", "v12", est(1)),
      row(0x15e10L, "v_fma_f32 v13, v13, s5, s6", "fma", "v13 s5 s6", "v13", est(1)),
      row(0x15e18L, "v_fma_f32 v18, v18, s5, s6", "fma", "v18 s5 s6", "v18", est(1)),
      row(0x15e20L, "v_fma_f32 v17, v17, s5, s6", "fma", "v17 s5 s6", "v17", est(1)),
      row(0x15e28L, "v_fma_f32 v16, v16, s5, s6", "fma", "v16 s5 s6", "v16", est(1)),
      row(0x15e30L, "v_fma_f32 v15, v15, s5, s6", "fma", "v15 s5 s6", "v15", est(1)),
      row(0x15e38L, "v_fma_f32 v14, v14, s5, s6", "fma", "v14 s5 s6", "v14", est(1)),
      row(0x15e40L, "v_fma_f32 v3, v3, s5, s6", "fma", "v3 s5 s6", "v3", est(1)),
      row(0x15e48L, "v_fma_f32 v4, v4, s5, s6", "fma", "v4 s5 s6", "v4", est(1)),
      row(0x15e50L, "v_fma_f32 v5, v5, s5, s6", "fma", "v5 s5 s6", "v5", est(1)),
      row(0x15e58L, "v_fma_f32 v6, v6, s5, s6", "fma", "v6 s5 s6", "v6", est(1)),
      row(0x15e60L, "v_fma_f32 v7, v7, s5, s6", "fma", "v7 s5 s6", "v7", est(1)),
      row(0x15e68L, "v_fma_f32 v8, v8, s5, s6", "fma", "v8 s5 s6", "v8", est(1)),
      row(0x15e70L, "v_fma_f32 v9, v9, s5, s6", "fma", "v9 s5 s6", "v9", est(1)),
      row(0x15e78L, "v_fma_f32 v10, v10, s5, s6", "fma", "v10 s5 s6", "v10", est(1)),
      row(0x15e80L, "v_fma_f32 v11, v11, s5, s6", "fma", "v11 s5 s6", "v11", est(1)),
      row(0x15e88L, "v_fma_f32 v12, v12, s5, s6", "fma", "v12 s5 s6", "v12", est(1)),
      row(0x15e90L, "v_fma_f32 v13, v13, s5, s6", "fma", "v13 s5 s6", "v13", est(1)),
      row(0x15e98L, "v_fma_f32 v18, v18, s5, s6", "fma", "v18 s5 s6", "v18", est(1)),
      row(0x15ea0L, "v_fma_f32 v17, v17, s5, s6", "fma", "v17 s5 s6", "v17", est(1)),
      row(0x15ea8L, "v_fma_f32 v16, v16, s5, s6", "fma", "v16 s5 s6", "v16", est(1)),
      row(0x15eb0L, "v_fma_f32 v15, v15, s5, s6", "fma", "v15 s5 s6", "v15", est(1)),
      row(0x15eb8L, "v_fma_f32 v14, v14, s5, s6", "fma", "v14 s5 s6", "v14", est(1)),
      row(0x15ec0L, "s_add_i32 s17, s17, -1", "-", "s17", "s17 scc", est(1)),
      row(0x15ec4L, "s_cmp_lg_u32 s17, 0", "-", "s17", "scc", est(1)),
      row(0x15ec8L, "s_cbranch_scc1 -67", "-", "scc", "", est(1))
    ),
    "ctl_dfma4_tail" -> Vec(
      row(0x16ac0L, "v_fma_f64 v[1:2], v[1:2], v[11:12], v[13:14]", "fp64", "v1 v2 v11 v12 v13 v14", "v1 v2", est(1)),
      row(0x16ac8L, "v_fma_f64 v[3:4], v[3:4], v[11:12], v[13:14]", "fp64", "v3 v4 v11 v12 v13 v14", "v3 v4", est(1)),
      row(0x16ad0L, "v_fma_f64 v[5:6], v[5:6], v[11:12], v[13:14]", "fp64", "v5 v6 v11 v12 v13 v14", "v5 v6", est(1)),
      row(0x16ad8L, "v_fma_f64 v[7:8], v[7:8], v[11:12], v[13:14]", "fp64", "v7 v8 v11 v12 v13 v14", "v7 v8", est(1)),
      row(0x16ae0L, "s_add_i32 s16, s16, -1", "-", "s16", "s16 scc", est(1)),
      row(0x16ae4L, "s_cmp_lg_u32 s16, 0", "-", "s16", "scc", est(1)),
      row(0x16ae8L, "s_cbranch_scc1 -11", "-", "scc", "", est(1))
    ),
    "ctl_dfma4_head" -> Vec(
      row(0x16cc0L, "s_add_i32 s16, s16, -1", "-", "s16", "s16 scc", est(1)),
      row(0x16cc4L, "s_cmp_lg_u32 s16, 0", "-", "s16", "scc", est(1)),
      row(0x16cc8L, "v_fma_f64 v[1:2], v[1:2], v[11:12], v[13:14]", "fp64", "v1 v2 v11 v12 v13 v14", "v1 v2", est(1)),
      row(0x16cd0L, "v_fma_f64 v[3:4], v[3:4], v[11:12], v[13:14]", "fp64", "v3 v4 v11 v12 v13 v14", "v3 v4", est(1)),
      row(0x16cd8L, "v_fma_f64 v[5:6], v[5:6], v[11:12], v[13:14]", "fp64", "v5 v6 v11 v12 v13 v14", "v5 v6", est(1)),
      row(0x16ce0L, "v_fma_f64 v[7:8], v[7:8], v[11:12], v[13:14]", "fp64", "v7 v8 v11 v12 v13 v14", "v7 v8", est(1)),
      row(0x16ce8L, "s_cbranch_scc1 -11", "-", "scc", "", est(1))
    ),
    "ctl_dfma4_tail_add4" -> Vec(
      row(0x16ec0L, "v_fma_f64 v[1:2], v[1:2], v[11:12], v[13:14]", "fp64", "v1 v2 v11 v12 v13 v14", "v1 v2", est(1)),
      row(0x16ec8L, "v_fma_f64 v[3:4], v[3:4], v[11:12], v[13:14]", "fp64", "v3 v4 v11 v12 v13 v14", "v3 v4", est(1)),
      row(0x16ed0L, "v_fma_f64 v[5:6], v[5:6], v[11:12], v[13:14]", "fp64", "v5 v6 v11 v12 v13 v14", "v5 v6", est(1)),
      row(0x16ed8L, "v_fma_f64 v[7:8], v[7:8], v[11:12], v[13:14]", "fp64", "v7 v8 v11 v12 v13 v14", "v7 v8", est(1)),
      row(0x16ee0L, "s_add_i32 s4, s4, 1", "-", "s4", "s4 scc", est(1)),
      row(0x16ee4L, "s_add_i32 s10, s10, 1", "-", "s10", "s10 scc", est(1)),
      row(0x16ee8L, "s_add_i32 s5, s5, 1", "-", "s5", "s5 scc", est(1)),
      row(0x16eecL, "s_add_i32 s11, s11, 1", "-", "s11", "s11 scc", est(1)),
      row(0x16ef0L, "s_add_i32 s16, s16, -1", "-", "s16", "s16 scc", est(1)),
      row(0x16ef4L, "s_cmp_lg_u32 s16, 0", "-", "s16", "scc", est(1)),
      row(0x16ef8L, "s_cbranch_scc1 -15", "-", "scc", "", est(1))
    ),
    "ctl_dfma4_unroll2" -> Vec(
      row(0x172c0L, "v_fma_f64 v[1:2], v[1:2], v[11:12], v[13:14]", "fp64", "v1 v2 v11 v12 v13 v14", "v1 v2", est(1)),
      row(0x172c8L, "v_fma_f64 v[3:4], v[3:4], v[11:12], v[13:14]", "fp64", "v3 v4 v11 v12 v13 v14", "v3 v4", est(1)),
      row(0x172d0L, "v_fma_f64 v[5:6], v[5:6], v[11:12], v[13:14]", "fp64", "v5 v6 v11 v12 v13 v14", "v5 v6", est(1)),
      row(0x172d8L, "v_fma_f64 v[7:8], v[7:8], v[11:12], v[13:14]", "fp64", "v7 v8 v11 v12 v13 v14", "v7 v8", est(1)),
      row(0x172e0L, "v_fma_f64 v[1:2], v[1:2], v[11:12], v[13:14]", "fp64", "v1 v2 v11 v12 v13 v14", "v1 v2", est(1)),
      row(0x172e8L, "v_fma_f64 v[3:4], v[3:4], v[11:12], v[13:14]", "fp64", "v3 v4 v11 v12 v13 v14", "v3 v4", est(1)),
      row(0x172f0L, "v_fma_f64 v[5:6], v[5:6], v[11:12], v[13:14]", "fp64", "v5 v6 v11 v12 v13 v14", "v5 v6", est(1)),
      row(0x172f8L, "v_fma_f64 v[7:8], v[7:8], v[11:12], v[13:14]", "fp64", "v7 v8 v11 v12 v13 v14", "v7 v8", est(1)),
      row(0x17300L, "s_add_i32 s16, s16, -1", "-", "s16", "s16 scc", est(1)),
      row(0x17304L, "s_cmp_lg_u32 s16, 0", "-", "s16", "scc", est(1)),
      row(0x17308L, "s_cbranch_scc1 -19", "-", "scc", "", est(1))
    ),
    "ctl_mufu8_tail" -> Vec(
      row(0x17700L, "v_rcp_f32 v3, v3", "mufu", "v3", "v3", est(1)),
      row(0x17704L, "v_rcp_f32 v4, v4", "mufu", "v4", "v4", est(1)),
      row(0x17708L, "v_rcp_f32 v5, v5", "mufu", "v5", "v5", est(1)),
      row(0x1770cL, "v_rcp_f32 v10, v10", "mufu", "v10", "v10", est(1)),
      row(0x17710L, "v_rcp_f32 v9, v9", "mufu", "v9", "v9", est(1)),
      row(0x17714L, "v_rcp_f32 v8, v8", "mufu", "v8", "v8", est(1)),
      row(0x17718L, "v_rcp_f32 v7, v7", "mufu", "v7", "v7", est(1)),
      row(0x1771cL, "v_rcp_f32 v6, v6", "mufu", "v6", "v6", est(1)),
      row(0x17720L, "s_add_i32 s16, s16, -1", "-", "s16", "s16 scc", est(1)),
      row(0x17724L, "s_cmp_lg_u32 s16, 0", "-", "s16", "scc", est(1)),
      row(0x17728L, "s_cbranch_scc1 -11", "-", "scc", "", est(1))
    ),
    "ctl_mufu8_head" -> Vec(
      row(0x17900L, "s_add_i32 s16, s16, -1", "-", "s16", "s16 scc", est(1)),
      row(0x17904L, "s_cmp_lg_u32 s16, 0", "-", "s16", "scc", est(1)),
      row(0x17908L, "v_rcp_f32 v3, v3", "mufu", "v3", "v3", est(1)),
      row(0x1790cL, "v_rcp_f32 v4, v4", "mufu", "v4", "v4", est(1)),
      row(0x17910L, "v_rcp_f32 v5, v5", "mufu", "v5", "v5", est(1)),
      row(0x17914L, "v_rcp_f32 v10, v10", "mufu", "v10", "v10", est(1)),
      row(0x17918L, "v_rcp_f32 v9, v9", "mufu", "v9", "v9", est(1)),
      row(0x1791cL, "v_rcp_f32 v8, v8", "mufu", "v8", "v8", est(1)),
      row(0x17920L, "v_rcp_f32 v7, v7", "mufu", "v7", "v7", est(1)),
      row(0x17924L, "v_rcp_f32 v6, v6", "mufu", "v6", "v6", est(1)),
      row(0x17928L, "s_cbranch_scc1 -11", "-", "scc", "", est(1))
    ),
    "stream_ffma_8_wide" -> Vec(
      row(0x60c0L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x60c4L, "v_fma_f32 v7, v7, v1, v3", "fma", "v7 v1 v3", "v7", est(1)),
      row(0x60ccL, "s_cmp_eq_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x60d0L, "v_fma_f32 v9, v9, v1, v3", "fma", "v9 v1 v3", "v9", est(1)),
      row(0x60d8L, "v_fma_f32 v10, v10, v1, v3", "fma", "v10 v1 v3", "v10", est(1)),
      row(0x60e0L, "v_fma_f32 v14, v14, v1, v3", "fma", "v14 v1 v3", "v14", est(1)),
      row(0x60e8L, "v_fma_f32 v13, v13, v1, v3", "fma", "v13 v1 v3", "v13", est(1)),
      row(0x60f0L, "v_fma_f32 v11, v11, v1, v3", "fma", "v11 v1 v3", "v11", est(1)),
      row(0x60f8L, "v_fma_f32 v12, v12, v1, v3", "fma", "v12 v1 v3", "v12", est(1)),
      row(0x6100L, "v_fma_f32 v6, v6, v1, v3", "fma", "v6 v1 v3", "v6", est(1)),
      row(0x6108L, "s_cbranch_scc0 -19", "-", "scc", "", est(1))
    ),
    "ctl_f4_tail" -> Vec(
      row(0x13ac0L, "v_fma_f32 v6, v6, s5, s6", "fma", "v6 s5 s6", "v6", est(1)),
      row(0x13ac8L, "v_fma_f32 v5, v5, s5, s6", "fma", "v5 s5 s6", "v5", est(1)),
      row(0x13ad0L, "v_fma_f32 v4, v4, s5, s6", "fma", "v4 s5 s6", "v4", est(1)),
      row(0x13ad8L, "v_fma_f32 v3, v3, s5, s6", "fma", "v3 s5 s6", "v3", est(1)),
      row(0x13ae0L, "s_add_i32 s17, s17, -1", "-", "s17", "s17 scc", est(1)),
      row(0x13ae4L, "s_cmp_lg_u32 s17, 0", "-", "s17", "scc", est(1)),
      row(0x13ae8L, "s_cbranch_scc1 -11", "-", "scc", "", est(1))
    ),
    "ctl_f4_head" -> Vec(
      row(0x18ac0L, "s_add_i32 s17, s17, -1", "-", "s17", "s17 scc", est(1)),
      row(0x18ac4L, "s_cmp_lg_u32 s17, 0", "-", "s17", "scc", est(1)),
      row(0x18ac8L, "v_fma_f32 v6, v6, s5, s6", "fma", "v6 s5 s6", "v6", est(1)),
      row(0x18ad0L, "v_fma_f32 v5, v5, s5, s6", "fma", "v5 s5 s6", "v5", est(1)),
      row(0x18ad8L, "v_fma_f32 v4, v4, s5, s6", "fma", "v4 s5 s6", "v4", est(1)),
      row(0x18ae0L, "v_fma_f32 v3, v3, s5, s6", "fma", "v3 s5 s6", "v3", est(1)),
      row(0x18ae8L, "s_cbranch_scc1 -11", "-", "scc", "", est(1))
    ),
    "ctl_dfma1_tail" -> Vec(
      row(0x19e80L, "v_fma_f64 v[1:2], v[1:2], v[5:6], v[7:8]", "fp64", "v1 v2 v5 v6 v7 v8", "v1 v2", est(1)),
      row(0x19e88L, "s_add_i32 s16, s16, -1", "-", "s16", "s16 scc", est(1)),
      row(0x19e8cL, "s_cmp_lg_u32 s16, 0", "-", "s16", "scc", est(1)),
      row(0x19e90L, "s_cbranch_scc1 -5", "-", "scc", "", est(1))
    ),
    "ctl_dfma2_tail" -> Vec(
      row(0x1a0c0L, "v_fma_f64 v[1:2], v[1:2], v[7:8], v[9:10]", "fp64", "v1 v2 v7 v8 v9 v10", "v1 v2", est(1)),
      row(0x1a0c8L, "v_fma_f64 v[3:4], v[3:4], v[7:8], v[9:10]", "fp64", "v3 v4 v7 v8 v9 v10", "v3 v4", est(1)),
      row(0x1a0d0L, "s_add_i32 s16, s16, -1", "-", "s16", "s16 scc", est(1)),
      row(0x1a0d4L, "s_cmp_lg_u32 s16, 0", "-", "s16", "scc", est(1)),
      row(0x1a0d8L, "s_cbranch_scc1 -7", "-", "scc", "", est(1))
    ),
    "ctl_dfma6_tail" -> Vec(
      row(0x1a500L, "v_fma_f64 v[1:2], v[1:2], v[15:16], v[17:18]", "fp64", "v1 v2 v15 v16 v17 v18", "v1 v2", est(1)),
      row(0x1a508L, "v_fma_f64 v[3:4], v[3:4], v[15:16], v[17:18]", "fp64", "v3 v4 v15 v16 v17 v18", "v3 v4", est(1)),
      row(0x1a510L, "v_fma_f64 v[5:6], v[5:6], v[15:16], v[17:18]", "fp64", "v5 v6 v15 v16 v17 v18", "v5 v6", est(1)),
      row(0x1a518L, "v_fma_f64 v[7:8], v[7:8], v[15:16], v[17:18]", "fp64", "v7 v8 v15 v16 v17 v18", "v7 v8", est(1)),
      row(
        0x1a520L,
        "v_fma_f64 v[9:10], v[9:10], v[15:16], v[17:18]",
        "fp64",
        "v9 v10 v15 v16 v17 v18",
        "v9 v10",
        est(1)
      ),
      row(
        0x1a528L,
        "v_fma_f64 v[11:12], v[11:12], v[15:16], v[17:18]",
        "fp64",
        "v11 v12 v15 v16 v17 v18",
        "v11 v12",
        est(1)
      ),
      row(0x1a530L, "s_add_i32 s16, s16, -1", "-", "s16", "s16 scc", est(1)),
      row(0x1a534L, "s_cmp_lg_u32 s16, 0", "-", "s16", "scc", est(1)),
      row(0x1a538L, "s_cbranch_scc1 -15", "-", "scc", "", est(1))
    ),
    "layout_f4_tail_a24" -> Vec(
      row(0x527d8L, "v_fma_f32 v6, v6, s5, s6", "fma", "v6 s5 s6", "v6", est(1)),
      row(0x527e0L, "v_fma_f32 v5, v5, s5, s6", "fma", "v5 s5 s6", "v5", est(1)),
      row(0x527e8L, "v_fma_f32 v4, v4, s5, s6", "fma", "v4 s5 s6", "v4", est(1)),
      row(0x527f0L, "v_fma_f32 v3, v3, s5, s6", "fma", "v3 s5 s6", "v3", est(1)),
      row(0x527f8L, "s_add_i32 s17, s17, -1", "-", "s17", "s17 scc", est(1)),
      row(0x527fcL, "s_cmp_lg_u32 s17, 0", "-", "s17", "scc", est(1)),
      row(0x52800L, "s_cbranch_scc1 -11", "-", "scc", "", est(1))
    ),
    "layout_f4_head_a24" -> Vec(
      row(0x567d8L, "s_add_i32 s17, s17, -1", "-", "s17", "s17 scc", est(1)),
      row(0x567dcL, "s_cmp_lg_u32 s17, 0", "-", "s17", "scc", est(1)),
      row(0x567e0L, "v_fma_f32 v6, v6, s5, s6", "fma", "v6 s5 s6", "v6", est(1)),
      row(0x567e8L, "v_fma_f32 v5, v5, s5, s6", "fma", "v5 s5 s6", "v5", est(1)),
      row(0x567f0L, "v_fma_f32 v4, v4, s5, s6", "fma", "v4 s5 s6", "v4", est(1)),
      row(0x567f8L, "v_fma_f32 v3, v3, s5, s6", "fma", "v3 s5 s6", "v3", est(1)),
      row(0x56800L, "s_cbranch_scc1 -11", "-", "scc", "", est(1))
    ),
    "layout_f8_head_a0" -> Vec(
      row(0x60600L, "s_add_i32 s17, s17, -1", "-", "s17", "s17 scc", est(1)),
      row(0x60604L, "s_cmp_lg_u32 s17, 0", "-", "s17", "scc", est(1)),
      row(0x60608L, "v_fma_f32 v3, v3, s5, s6", "fma", "v3 s5 s6", "v3", est(1)),
      row(0x60610L, "v_fma_f32 v4, v4, s5, s6", "fma", "v4 s5 s6", "v4", est(1)),
      row(0x60618L, "v_fma_f32 v5, v5, s5, s6", "fma", "v5 s5 s6", "v5", est(1)),
      row(0x60620L, "v_fma_f32 v10, v10, s5, s6", "fma", "v10 s5 s6", "v10", est(1)),
      row(0x60628L, "v_fma_f32 v9, v9, s5, s6", "fma", "v9 s5 s6", "v9", est(1)),
      row(0x60630L, "v_fma_f32 v8, v8, s5, s6", "fma", "v8 s5 s6", "v8", est(1)),
      row(0x60638L, "v_fma_f32 v7, v7, s5, s6", "fma", "v7 s5 s6", "v7", est(1)),
      row(0x60640L, "v_fma_f32 v6, v6, s5, s6", "fma", "v6 s5 s6", "v6", est(1)),
      row(0x60648L, "s_cbranch_scc1 -19", "-", "scc", "", est(1))
    ),
    "layout_f8_head_a48" -> Vec(
      row(0x62430L, "s_add_i32 s17, s17, -1", "-", "s17", "s17 scc", est(1)),
      row(0x62434L, "s_cmp_lg_u32 s17, 0", "-", "s17", "scc", est(1)),
      row(0x62438L, "v_fma_f32 v3, v3, s5, s6", "fma", "v3 s5 s6", "v3", est(1)),
      row(0x62440L, "v_fma_f32 v4, v4, s5, s6", "fma", "v4 s5 s6", "v4", est(1)),
      row(0x62448L, "v_fma_f32 v5, v5, s5, s6", "fma", "v5 s5 s6", "v5", est(1)),
      row(0x62450L, "v_fma_f32 v10, v10, s5, s6", "fma", "v10 s5 s6", "v10", est(1)),
      row(0x62458L, "v_fma_f32 v9, v9, s5, s6", "fma", "v9 s5 s6", "v9", est(1)),
      row(0x62460L, "v_fma_f32 v8, v8, s5, s6", "fma", "v8 s5 s6", "v8", est(1)),
      row(0x62468L, "v_fma_f32 v7, v7, s5, s6", "fma", "v7 s5 s6", "v7", est(1)),
      row(0x62470L, "v_fma_f32 v6, v6, s5, s6", "fma", "v6 s5 s6", "v6", est(1)),
      row(0x62478L, "s_cbranch_scc1 -19", "-", "scc", "", est(1))
    ),
    "layout_f16_comp_a0" -> Vec(
      row(0x6dac0L, "s_add_i32 s17, s17, -1", "-", "s17", "s17 scc", est(1)),
      row(0x6dac4L, "v_fma_f32 v3, v3, s5, s6", "fma", "v3 s5 s6", "v3", est(1)),
      row(0x6daccL, "s_cmp_lg_u32 s17, 0", "-", "s17", "scc", est(1)),
      row(0x6dad0L, "v_fma_f32 v4, v4, s5, s6", "fma", "v4 s5 s6", "v4", est(1)),
      row(0x6dad8L, "v_fma_f32 v5, v5, s5, s6", "fma", "v5 s5 s6", "v5", est(1)),
      row(0x6dae0L, "v_fma_f32 v6, v6, s5, s6", "fma", "v6 s5 s6", "v6", est(1)),
      row(0x6dae8L, "v_fma_f32 v7, v7, s5, s6", "fma", "v7 s5 s6", "v7", est(1)),
      row(0x6daf0L, "v_fma_f32 v8, v8, s5, s6", "fma", "v8 s5 s6", "v8", est(1)),
      row(0x6daf8L, "v_fma_f32 v9, v9, s5, s6", "fma", "v9 s5 s6", "v9", est(1)),
      row(0x6db00L, "v_fma_f32 v10, v10, s5, s6", "fma", "v10 s5 s6", "v10", est(1)),
      row(0x6db08L, "v_fma_f32 v11, v11, s5, s6", "fma", "v11 s5 s6", "v11", est(1)),
      row(0x6db10L, "v_fma_f32 v12, v12, s5, s6", "fma", "v12 s5 s6", "v12", est(1)),
      row(0x6db18L, "v_fma_f32 v13, v13, s5, s6", "fma", "v13 s5 s6", "v13", est(1)),
      row(0x6db20L, "v_fma_f32 v18, v18, s5, s6", "fma", "v18 s5 s6", "v18", est(1)),
      row(0x6db28L, "v_fma_f32 v17, v17, s5, s6", "fma", "v17 s5 s6", "v17", est(1)),
      row(0x6db30L, "v_fma_f32 v16, v16, s5, s6", "fma", "v16 s5 s6", "v16", est(1)),
      row(0x6db38L, "v_fma_f32 v15, v15, s5, s6", "fma", "v15 s5 s6", "v15", est(1)),
      row(0x6db40L, "v_fma_f32 v14, v14, s5, s6", "fma", "v14 s5 s6", "v14", est(1)),
      row(0x6db48L, "s_cbranch_scc1 -35", "-", "scc", "", est(1))
    ),
    "layout_d4_head_a32" -> Vec(
      row(0x76ce0L, "s_add_i32 s16, s16, -1", "-", "s16", "s16 scc", est(1)),
      row(0x76ce4L, "s_cmp_lg_u32 s16, 0", "-", "s16", "scc", est(1)),
      row(0x76ce8L, "v_fma_f64 v[1:2], v[1:2], v[11:12], v[13:14]", "fp64", "v1 v2 v11 v12 v13 v14", "v1 v2", est(1)),
      row(0x76cf0L, "v_fma_f64 v[3:4], v[3:4], v[11:12], v[13:14]", "fp64", "v3 v4 v11 v12 v13 v14", "v3 v4", est(1)),
      row(0x76cf8L, "v_fma_f64 v[5:6], v[5:6], v[11:12], v[13:14]", "fp64", "v5 v6 v11 v12 v13 v14", "v5 v6", est(1)),
      row(0x76d00L, "v_fma_f64 v[7:8], v[7:8], v[11:12], v[13:14]", "fp64", "v7 v8 v11 v12 v13 v14", "v7 v8", est(1)),
      row(0x76d08L, "s_cbranch_scc1 -11", "-", "scc", "", est(1))
    ),
    "layout_m8_head_a28" -> Vec(
      row(0x8731cL, "s_add_i32 s16, s16, -1", "-", "s16", "s16 scc", est(1)),
      row(0x87320L, "s_cmp_lg_u32 s16, 0", "-", "s16", "scc", est(1)),
      row(0x87324L, "v_rcp_f32 v3, v3", "mufu", "v3", "v3", est(1)),
      row(0x87328L, "v_rcp_f32 v4, v4", "mufu", "v4", "v4", est(1)),
      row(0x8732cL, "v_rcp_f32 v5, v5", "mufu", "v5", "v5", est(1)),
      row(0x87330L, "v_rcp_f32 v10, v10", "mufu", "v10", "v10", est(1)),
      row(0x87334L, "v_rcp_f32 v9, v9", "mufu", "v9", "v9", est(1)),
      row(0x87338L, "v_rcp_f32 v8, v8", "mufu", "v8", "v8", est(1)),
      row(0x8733cL, "v_rcp_f32 v7, v7", "mufu", "v7", "v7", est(1)),
      row(0x87340L, "v_rcp_f32 v6, v6", "mufu", "v6", "v6", est(1)),
      row(0x87344L, "s_cbranch_scc1 -11", "-", "scc", "", est(1))
    ),
    "layout_f8_comp_a20" -> Vec(
      row(0x63a14L, "s_add_i32 s17, s17, -1", "-", "s17", "s17 scc", est(1)),
      row(0x63a18L, "v_fma_f32 v3, v3, s5, s6", "fma", "v3 s5 s6", "v3", est(1)),
      row(0x63a20L, "s_cmp_lg_u32 s17, 0", "-", "s17", "scc", est(1)),
      row(0x63a24L, "v_fma_f32 v4, v4, s5, s6", "fma", "v4 s5 s6", "v4", est(1)),
      row(0x63a2cL, "v_fma_f32 v5, v5, s5, s6", "fma", "v5 s5 s6", "v5", est(1)),
      row(0x63a34L, "v_fma_f32 v10, v10, s5, s6", "fma", "v10 s5 s6", "v10", est(1)),
      row(0x63a3cL, "v_fma_f32 v9, v9, s5, s6", "fma", "v9 s5 s6", "v9", est(1)),
      row(0x63a44L, "v_fma_f32 v8, v8, s5, s6", "fma", "v8 s5 s6", "v8", est(1)),
      row(0x63a4cL, "v_fma_f32 v7, v7, s5, s6", "fma", "v7 s5 s6", "v7", est(1)),
      row(0x63a54L, "v_fma_f32 v6, v6, s5, s6", "fma", "v6 s5 s6", "v6", est(1)),
      row(0x63a5cL, "s_cbranch_scc1 -19", "-", "scc", "", est(1))
    ),
    "layout_f8_tail_a40" -> Vec(
      row(0x5f428L, "v_fma_f32 v3, v3, s5, s6", "fma", "v3 s5 s6", "v3", est(1)),
      row(0x5f430L, "v_fma_f32 v4, v4, s5, s6", "fma", "v4 s5 s6", "v4", est(1)),
      row(0x5f438L, "v_fma_f32 v5, v5, s5, s6", "fma", "v5 s5 s6", "v5", est(1)),
      row(0x5f440L, "v_fma_f32 v10, v10, s5, s6", "fma", "v10 s5 s6", "v10", est(1)),
      row(0x5f448L, "v_fma_f32 v9, v9, s5, s6", "fma", "v9 s5 s6", "v9", est(1)),
      row(0x5f450L, "v_fma_f32 v8, v8, s5, s6", "fma", "v8 s5 s6", "v8", est(1)),
      row(0x5f458L, "v_fma_f32 v7, v7, s5, s6", "fma", "v7 s5 s6", "v7", est(1)),
      row(0x5f460L, "v_fma_f32 v6, v6, s5, s6", "fma", "v6 s5 s6", "v6", est(1)),
      row(0x5f468L, "s_add_i32 s17, s17, -1", "-", "s17", "s17 scc", est(1)),
      row(0x5f46cL, "s_cmp_lg_u32 s17, 0", "-", "s17", "scc", est(1)),
      row(0x5f470L, "s_cbranch_scc1 -19", "-", "scc", "", est(1))
    ),
    "layout_d4v_head_a24" -> Vec(
      row(0x80ed8L, "s_add_i32 s16, s16, -1", "-", "s16", "s16 scc", est(1)),
      row(0x80edcL, "s_cmp_lg_u32 s16, 0", "-", "s16", "scc", est(1)),
      row(0x80ee0L, "v_fma_f64 v[1:2], v[1:2], v[11:12], v[13:14]", "fp64", "v1 v2 v11 v12 v13 v14", "v1 v2", est(1)),
      row(0x80ee8L, "v_fma_f64 v[3:4], v[3:4], v[11:12], v[13:14]", "fp64", "v3 v4 v11 v12 v13 v14", "v3 v4", est(1)),
      row(0x80ef0L, "v_fma_f64 v[5:6], v[5:6], v[11:12], v[13:14]", "fp64", "v5 v6 v11 v12 v13 v14", "v5 v6", est(1)),
      row(0x80ef8L, "v_fma_f64 v[7:8], v[7:8], v[11:12], v[13:14]", "fp64", "v7 v8 v11 v12 v13 v14", "v7 v8", est(1)),
      row(0x80f00L, "s_cbranch_scc1 -11", "-", "scc", "", est(1))
    ),
    "layout_d4v_tail_a8" -> Vec(
      row(0x7e6c8L, "v_fma_f64 v[1:2], v[1:2], v[11:12], v[13:14]", "fp64", "v1 v2 v11 v12 v13 v14", "v1 v2", est(1)),
      row(0x7e6d0L, "v_fma_f64 v[3:4], v[3:4], v[11:12], v[13:14]", "fp64", "v3 v4 v11 v12 v13 v14", "v3 v4", est(1)),
      row(0x7e6d8L, "v_fma_f64 v[5:6], v[5:6], v[11:12], v[13:14]", "fp64", "v5 v6 v11 v12 v13 v14", "v5 v6", est(1)),
      row(0x7e6e0L, "v_fma_f64 v[7:8], v[7:8], v[11:12], v[13:14]", "fp64", "v7 v8 v11 v12 v13 v14", "v7 v8", est(1)),
      row(0x7e6e8L, "s_add_i32 s16, s16, -1", "-", "s16", "s16 scc", est(1)),
      row(0x7e6ecL, "s_cmp_lg_u32 s16, 0", "-", "s16", "scc", est(1)),
      row(0x7e6f0L, "s_cbranch_scc1 -11", "-", "scc", "", est(1))
    ),
    "layout_f16_tail_a60" -> Vec(
      row(0x696fcL, "v_fma_f32 v3, v3, s5, s6", "fma", "v3 s5 s6", "v3", est(1)),
      row(0x69704L, "v_fma_f32 v4, v4, s5, s6", "fma", "v4 s5 s6", "v4", est(1)),
      row(0x6970cL, "v_fma_f32 v5, v5, s5, s6", "fma", "v5 s5 s6", "v5", est(1)),
      row(0x69714L, "v_fma_f32 v6, v6, s5, s6", "fma", "v6 s5 s6", "v6", est(1)),
      row(0x6971cL, "v_fma_f32 v7, v7, s5, s6", "fma", "v7 s5 s6", "v7", est(1)),
      row(0x69724L, "v_fma_f32 v8, v8, s5, s6", "fma", "v8 s5 s6", "v8", est(1)),
      row(0x6972cL, "v_fma_f32 v9, v9, s5, s6", "fma", "v9 s5 s6", "v9", est(1)),
      row(0x69734L, "v_fma_f32 v10, v10, s5, s6", "fma", "v10 s5 s6", "v10", est(1)),
      row(0x6973cL, "v_fma_f32 v11, v11, s5, s6", "fma", "v11 s5 s6", "v11", est(1)),
      row(0x69744L, "v_fma_f32 v12, v12, s5, s6", "fma", "v12 s5 s6", "v12", est(1)),
      row(0x6974cL, "v_fma_f32 v13, v13, s5, s6", "fma", "v13 s5 s6", "v13", est(1)),
      row(0x69754L, "v_fma_f32 v18, v18, s5, s6", "fma", "v18 s5 s6", "v18", est(1)),
      row(0x6975cL, "v_fma_f32 v17, v17, s5, s6", "fma", "v17 s5 s6", "v17", est(1)),
      row(0x69764L, "v_fma_f32 v16, v16, s5, s6", "fma", "v16 s5 s6", "v16", est(1)),
      row(0x6976cL, "v_fma_f32 v15, v15, s5, s6", "fma", "v15 s5 s6", "v15", est(1)),
      row(0x69774L, "v_fma_f32 v14, v14, s5, s6", "fma", "v14 s5 s6", "v14", est(1)),
      row(0x6977cL, "s_add_i32 s17, s17, -1", "-", "s17", "s17 scc", est(1)),
      row(0x69780L, "s_cmp_lg_u32 s17, 0", "-", "s17", "scc", est(1)),
      row(0x69784L, "s_cbranch_scc1 -35", "-", "scc", "", est(1))
    ),
    "layout_m8_tail_a40" -> Vec(
      row(0x85728L, "v_rcp_f32 v3, v3", "mufu", "v3", "v3", est(1)),
      row(0x8572cL, "v_rcp_f32 v4, v4", "mufu", "v4", "v4", est(1)),
      row(0x85730L, "v_rcp_f32 v5, v5", "mufu", "v5", "v5", est(1)),
      row(0x85734L, "v_rcp_f32 v10, v10", "mufu", "v10", "v10", est(1)),
      row(0x85738L, "v_rcp_f32 v9, v9", "mufu", "v9", "v9", est(1)),
      row(0x8573cL, "v_rcp_f32 v8, v8", "mufu", "v8", "v8", est(1)),
      row(0x85740L, "v_rcp_f32 v7, v7", "mufu", "v7", "v7", est(1)),
      row(0x85744L, "v_rcp_f32 v6, v6", "mufu", "v6", "v6", est(1)),
      row(0x85748L, "s_add_i32 s16, s16, -1", "-", "s16", "s16 scc", est(1)),
      row(0x8574cL, "s_cmp_lg_u32 s16, 0", "-", "s16", "scc", est(1)),
      row(0x85750L, "s_cbranch_scc1 -11", "-", "scc", "", est(1))
    )
  )

  private def loadLoop(top: Long, wait: String, reads: String, stride: Int)(load: (Int, Int) => String): Vec[Row] =
    Vec.tabulate(64) { i =>
      val offset = stride * (i % 16)
      row(top + 8L * i, load(8 + i % 16, offset), "-", reads, s"v${8 + i % 16}", est(1)).copy(data = Some(offset))
    } ++ Vec(
      row(top + 0x200L, wait, "-", Vec.tabulate(16)(i => s"v${8 + i}").mkString(" "), "", est(1)),
      row(top + 0x204L, "s_sub_u32 s0, s0, 1", "-", "s0", "s0 scc", est(1)),
      row(top + 0x208L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(top + 0x20cL, "s_cbranch_scc1 -132", "-", "scc", "", est(1))
    )

  /** The 2026-12-24 address pass probe on gfx1036: 64 independent dword loads of 16 offsets, their wait and the loop
    * control. The wait reads the loaded registers, which is what holds the wave.
    */
  val gfx1036Loads: Map[String, Vec[Row]] = Map(
    "global_load_dword" -> loadLoop(0x3180L, "s_waitcnt 16240", "v1 s10 s11", 128)((v, offset) =>
      s"global_load_dword v$v, v1, s[10:11] offset:$offset"
    ),
    "ds_read_b32" -> loadLoop(0x3980L, "s_waitcnt 49279", "v1", 256)((v, offset) =>
      s"ds_read_b32 v$v, v1 offset:$offset"
    )
  )

  val gfx906: Map[String, Vec[Row]]  = HardwareLoopsAmd.gfx906
  val gfx1012: Map[String, Vec[Row]] = HardwareLoopsAmd.gfx1012
  val gfx1150: Map[String, Vec[Row]] = HardwareLoopsGfx1150.rows
}

/** Cycles of the straight-line clock bracket used by the sm_89 pipe-queue probe on the RTX 4060 Ti. Each row holds a
  * fixed number of back-to-back independent ops between two `CS2R.32 SR_CLOCKLO` reads; the cycles are the median of
  * three launches after five warm-ups, taken from the third repetition in the cubin. The slope between rows of the same
  * body is the issue interval, which is what the simulator's pipe rate and queue depth decide.
  */
object HardwareQueue {
  case class Row(name: String, pipe: String, n: Int, warps: Int, cycles: Double)

  val sm89: ArraySeq[Row] = Vec(
    Row("ctl", "-", 8, 1, 31.0),
    Row("mufu", "mufu", 8, 1, 69.0),
    Row("mufu", "mufu", 12, 1, 101.0),
    Row("dmul", "fp64", 8, 1, 101.0),
    Row("dmul", "fp64", 12, 1, 177.0),
    Row("dmul", "fp64", 16, 1, 253.0),
    Row("dadd", "fp64", 8, 1, 101.0),
    Row("dadd", "fp64", 12, 1, 177.0),
    Row("dadd", "fp64", 16, 1, 253.0),
    Row("dmul", "fp64", 8, 2, 254.0),
    Row("dmul", "fp64", 12, 2, 406.0),
    Row("dmul", "fp64", 16, 2, 558.0),
    Row("dadd", "fp64", 8, 2, 254.0),
    Row("dadd", "fp64", 12, 2, 406.0),
    Row("dadd", "fp64", 16, 2, 558.0)
  )

  def slope(name: String, warps: Int): Double = {
    val rows = sm89.filter(row => row.name == name && row.warps == warps).sortBy(_.n)
    val low  = rows.head
    val high = rows.last
    (high.cycles - low.cycles) / (high.n - low.n)
  }
}
