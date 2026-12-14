package net.kurobako.gemstone.isa.sass

import java.nio.file.Files
import java.nio.file.Path
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.sass.asm.*

object Sm89RateBuild {
  private val carrierImage: Vec[Byte] = Vec.unsafeWrapArray(
    getClass.getResourceAsStream("/net/kurobako/gemstone/isa/sass/controlwords/branches.sm_89.cubin").readAllBytes()
  )

  private def ops(mode: String): Seq[String] = {
    def fma(n: Int)               = s"FFMA R${n % 16}, R${n % 16}, R30, R28"
    def fadd(n: Int)              = s"FADD R${n % 16}, R${n % 16}, R30"
    def iadd(n: Int)              = s"IADD3 R${16 + n % 12}, R${16 + n % 12}, R30, R28"
    def shf(n: Int)               = s"SHF.L.U32 R${n % 16}, R${n % 16}, R30, RZ"
    def dmul(n: Int)              = s"DMUL R${(n % 8) * 2}, R${(n % 8) * 2}, R30"
    def dadd(n: Int)              = s"DADD R${(n % 8) * 2}, R${(n % 8) * 2}, R30"
    def dfma(n: Int)              = s"DFMA R${(n % 8) * 2}, R${(n % 8) * 2}, R30, R28"
    val group: Seq[Int => String] = mode match {
      case "ffma"       => Seq(fma)
      case "fadd"       => Seq(fadd)
      case "iadd3"      => Seq(iadd)
      case "shf"        => Seq(shf)
      case "dmul"       => Seq(dmul)
      case "dadd"       => Seq(dadd)
      case "dfma"       => Seq(dfma)
      case "mix_1_1"    => Seq(fma, iadd)
      case "mix_3_1"    => Seq(fma, fma, fma, iadd)
      case "ffma_even"  => Seq(n => s"FFMA R${(n % 8) * 2}, R${(n % 8) * 2}, R30, R28")
      case "ffma_odd"   => Seq(n => s"FFMA R${(n % 8) * 2 + 1}, R${(n % 8) * 2 + 1}, R30, R28")
      case "ffma_f29"   => Seq(n => s"FFMA R${n % 16}, R${n % 16}, R30, R29")
      case "ffma_cb"    => Seq(n => s"FFMA R${n % 16}, R${n % 16}, R30, c[0x0][0x170]")
      case "ffma_cb2"   => Seq(n => s"FFMA R${n % 16}, R${n % 16}, c[0x0][0x160], R28")
      case "ffma_reuse" => Seq(n => s"FFMA R${n % 16}, R${n % 16}, R30.reuse, R28.reuse")
      case "fadd_cross" =>
        Seq(n => if (n % 2 == 0) s"FADD R${n % 16}, R${n % 16}, R31" else s"FADD R${n % 16}, R${n % 16}, R30")
      case "shf_cross" => Seq(n =>
          if (n % 2 == 0) s"SHF.L.U32 R${n % 16}, R${n % 16}, R31, RZ" else s"SHF.L.U32 R${n % 16}, R${n % 16}, R30, RZ"
        )
      case "iadd3_cross" =>
        Seq(n => if (n % 2 == 0) s"IADD3 R${n % 16}, R${n % 16}, R31, RZ" else s"IADD3 R${n % 16}, R${n % 16}, R30, RZ")
      case "sd_m2_even"   => Seq((_: Int) => "FFMA R0, R2, R6, R10")
      case "sd_m2_odd"    => Seq((_: Int) => "FFMA R0, R3, R7, R11")
      case "sd_m2_mix"    => Seq((_: Int) => "FFMA R0, R2, R6, R7")
      case "sd_m4_0"      => Seq((_: Int) => "FFMA R0, R4, R8, R12")
      case "sd_m4_1"      => Seq((_: Int) => "FFMA R0, R5, R9, R13")
      case "sd_m8_012"    => Seq((_: Int) => "FFMA R0, R8, R9, R10")
      case "sd_same3"     => Seq((_: Int) => "FFMA R0, R8, R8, R8")
      case "sd_dst_src"   => Seq((_: Int) => "FFMA R0, R0, R8, R12")
      case "sd_perm_a"    => Seq((_: Int) => "FFMA R0, R2, R6, R10")
      case "sd_perm_b"    => Seq((_: Int) => "FFMA R0, R10, R6, R2")
      case "iadd_reuse"   => Seq((_: Int) => "IADD3 R16, R16, R30.reuse, RZ")
      case "iadd_noreuse" => Seq((_: Int) => "IADD3 R16, R16, R30, RZ")
      case other          => sys.error(s"unknown mode $other")
    }
    Vector.tabulate(128)(n => group(n % group.size)(n))
  }

  private def program(mode: String): String = {
    val body = ops(mode).grouped(16).map(_.mkString("\n")).mkString("\n")
    s"""|.target sm_89
        |MOV R28, c[0x0][0x160]
        |MOV R29, c[0x0][0x168]
        |MOV R30, c[0x0][0x170]
        |MOV R31, c[0x0][0x168]
        |S2R R34, SR_TID.X
        |SHF.R.U32.HI R34, RZ, 0x5, R34
        |S2R R35, SR_CLOCKLO
        |$body
        |S2R R33, SR_CLOCKLO
        |MOV R30, c[0x0][0x160]
        |MOV R31, c[0x0][0x164]
        |IMAD.WIDE R30, R34, 0x10, R30
        |STG.E [R30.64], R33
        |STG.E [R30.64+0x4], R35
        |EXIT
        |""".stripMargin
  }

  def main(arguments: Array[String]): Unit = {
    val output = Path.of(arguments.headOption.getOrElse(sys.error("usage: Sm89RateBuild <output dir>")))
    Files.createDirectories(output)
    val name  = "sumloop".unsafe[NonEmpty[String]]
    val model = Target.parse("sm_89").fold(error => sys.error(error), identity)
    val table = ControlWords.tables.get("sm_89").getOrElse(sys.error("no sm_89 control-word table"))
    for (
      mode <- Seq(
        "ffma",
        "fadd",
        "iadd3",
        "shf",
        "dmul",
        "dadd",
        "dfma",
        "mix_1_1",
        "mix_3_1",
        "ffma_even",
        "ffma_odd",
        "ffma_f29",
        "ffma_cb",
        "ffma_cb2",
        "fadd_cross",
        "shf_cross",
        "iadd3_cross",
        "sd_m2_even",
        "sd_m2_odd",
        "sd_m2_mix",
        "sd_m4_0",
        "sd_m4_1",
        "sd_m8_012",
        "sd_same3",
        "sd_dst_src",
        "sd_perm_a",
        "sd_perm_b"
      )
    ) {
      val source   = program(mode)
      val parsed   = Parser.parseProgram(source).fold(error => sys.error(s"$mode: $error\n$source"), identity)
      val bytes    = new Assembler(model).encode(parsed).fold(error => sys.error(s"$mode: $error\n$source"), identity)
      val replaced = Cubin.replaceKernel(carrierImage, name, bytes).fold(error => sys.error(error.raw), identity)
      val regenerated = RegeneratedCubin(replaced, table).fold(error => sys.error(error.raw), identity)
      Files.write(output.resolve(s"rate-$mode.cubin"), regenerated.toArray)
      Files.writeString(output.resolve(s"rate-$mode.sass"), source)
      println(s"$mode\t128")
    }
  }
}
