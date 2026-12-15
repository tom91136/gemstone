package net.kurobako.gemstone.isa.sass

import java.nio.file.Files
import java.nio.file.Path
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.sass.asm.*

object Sm86LatencyBuild {

  private val carrierImage: Vec[Byte] = Vec.unsafeWrapArray(
    getClass.getResourceAsStream("/net/kurobako/gemstone/isa/sass/controlwords/branches.sm_86.cubin").readAllBytes()
  )

  private val operations: Seq[(String, String)] = Seq(
    "mov"          -> "MOV R10, RZ",
    "s2r_tid"      -> "S2R R10, SR_TID.X",
    "s2r_ctaid"    -> "S2R R10, SR_CTAID.X",
    "s2ur_ctaid"   -> "S2UR UR4, SR_CTAID.X",
    "dmul"         -> "DMUL R10, R10, R10",
    "dadd"         -> "DADD R10, R10, R10",
    "mufu_rcp"     -> "MUFU.RCP R10, R10",
    "mufu_rcp64h"  -> "MUFU.RCP64H R10, R10",
    "f2i"          -> "F2I.FTZ.U32.TRUNC.NTZ R10, R10",
    "brev"         -> "BREV R10, R10",
    "flo"          -> "FLO.U32 R10, R10",
    "popc"         -> "POPC R10, R10",
    "shfl_down"    -> "SHFL.DOWN PT, R10, R10, RZ, 0x1f",
    "ldg_constant" -> "LDG.E.CONSTANT R10, [R2.64]",
    "mufu_ex2"     -> "MUFU.EX2 R10, R10",
    "mufu_sqrt"    -> "MUFU.SQRT R10, R10",
    "mufu_rsq"     -> "MUFU.RSQ R10, R10",
    "mufu_lg2"     -> "MUFU.LG2 R10, R10",
    "mufu_sin"     -> "MUFU.SIN R10, R10",
    "shfl_idx"     -> "SHFL.IDX PT, R10, R10, RZ, 0x1f",
    "shfl_up"      -> "SHFL.UP PT, R10, R10, RZ, 0x1f",
    "shfl_bfly"    -> "SHFL.BFLY PT, R10, R10, RZ, 0x1f",
    "f2f_f64_f32"  -> "F2F.F64.F32 R10, R10",
    "f2f_f32_f16"  -> "F2F.F32.F16 R10, R10",
    "dfma"         -> "DFMA R10, R10, R10, R10",
    "dsetp"        -> "DSETP.GEU.AND P0, PT, R10, R10, PT",
    "fchk"         -> "FCHK P0, R10, R10",
    "lds"          -> "LDS R10, [R10+0x4]",
    "mov_const"    -> "MOV R10, c[0x0][0x160]\nIMAD R10, R10, 0x1, RZ",
    "mov_chain"    -> "MOV R10, RZ\nIMAD R10, R10, 0x1, RZ"
  )

  private val repeats = Seq(8, 16)

  private val bodies: Seq[(String, String)] =
    operations.flatMap((label, operation) =>
      repeats.map(count => s"$label-$count" -> Seq.fill(count)(operation).mkString("\n"))
    )

  private def scaffold(body: String): String =
    s"""|.target sm_86
        |MOV R2, c[0x0][0x160]
        |MOV R3, c[0x0][0x164]
        |MOV R4, c[0x0][0x168]
        |MOV R8, R4
        |MOV R10, c[0x0][0x168]
        |MOV R11, c[0x0][0x16c]
        |MOV R12, RZ
        |MOV R10, RZ
        |STS [R12+0x4], RZ
        |S2R R7, SR_CLOCKLO
        |.L_loop:
        |$body
        |IADD3 R4, R4, -0x1, RZ
        |ISETP.NE.AND P6, PT, R4, RZ, PT
        |@P6 BRA .L_loop
        |S2R R5, SR_CLOCKLO
        |MOV R2, c[0x0][0x160]
        |MOV R3, c[0x0][0x164]
        |STG.E [R2.64], R5
        |STG.E [R2.64+0x4], R7
        |STG.E [R2.64+0x8], R8
        |EXIT
        |""".stripMargin

  def main(arguments: Array[String]): Unit = {
    val output = Path.of(arguments.headOption.getOrElse(sys.error("usage: Sm86LatencyBuild <output dir>")))
    Files.createDirectories(output)
    val name  = "sumloop".unsafe[NonEmpty[String]]
    val model = Target.parse("sm_86").fold(error => sys.error(error), identity)
    val table = ControlWords.tables.get("sm_86").getOrElse(sys.error("no sm_86 control-word table"))
    bodies.foreach { (label, body) =>
      val source   = scaffold(body)
      val parsed   = Parser.parseProgram(source).fold(error => sys.error(s"$label: $error\n$source"), identity)
      val bytes    = new Assembler(model).encode(parsed).fold(error => sys.error(s"$label: $error\n$source"), identity)
      val replaced = Cubin.replaceKernel(carrierImage, name, bytes).fold(error => sys.error(error.raw), identity)
      val regenerated = RegeneratedCubin(replaced, table).fold(error => sys.error(error.raw), identity)
      Files.write(output.resolve(s"latency-$label.cubin"), regenerated.toArray)
      Files.writeString(output.resolve(s"latency-$label.sass"), source)
      Console.out.println(s"latency-$label\t${output.resolve(s"latency-$label.cubin")}\tsumloop\t1\t4096")
    }
  }
}
