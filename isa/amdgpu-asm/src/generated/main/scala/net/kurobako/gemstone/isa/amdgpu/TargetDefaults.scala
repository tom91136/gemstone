// Generated from LLVM processor defaults. Regenerate with: sbt codegen
package net.kurobako.gemstone.isa.amdgpu

import javax.annotation.processing.Generated

import net.kurobako.gemstone.constraint.*

@Generated(Array("sbt codegen"))
object TargetDefaults {
  def waveSize(target: Target): Int in (32, 64) = target.name.raw match {
    case "gfx10-1-generic" | "gfx10-3-generic" | "gfx1010" | "gfx1011" | "gfx1012" | "gfx1013" | "gfx1030" | "gfx1031" | "gfx1032" | "gfx1033" | "gfx1034" | "gfx1035" | "gfx1036" | "gfx11-7-generic" | "gfx11-generic" | "gfx1100" | "gfx1101" | "gfx1102" | "gfx1103" | "gfx1150" | "gfx1151" | "gfx1152" | "gfx1153" | "gfx1154" | "gfx1170" | "gfx1171" | "gfx1172" | "gfx12" | "gfx12-5-generic" | "gfx12-generic" | "gfx1200" | "gfx1201" | "gfx1250" | "gfx1251" | "gfx13-generic" | "gfx1310" =>
      32
    case _ => 64
  }

  private val supportsXnackTargets: Set[String] = Set(
    "carrizo",
    "gfx10-1-generic",
    "gfx1010",
    "gfx1011",
    "gfx1012",
    "gfx1013",
    "gfx12-5-generic",
    "gfx1250",
    "gfx1251",
    "gfx801",
    "gfx810",
    "gfx9-4-generic",
    "gfx9-generic",
    "gfx900",
    "gfx902",
    "gfx904",
    "gfx906",
    "gfx908",
    "gfx909",
    "gfx90a",
    "gfx90c",
    "gfx942",
    "gfx950",
    "stoney"
  )
  def supportsXnack(target: Target): Boolean = supportsXnackTargets(target.name.raw)

  private val supportsSrameccTargets: Set[String] =
    Set("gfx12-5-generic", "gfx1250", "gfx1251", "gfx9-4-generic", "gfx906", "gfx908", "gfx90a", "gfx942", "gfx950")
  def supportsSramecc(target: Target): Boolean = supportsSrameccTargets(target.name.raw)
}
