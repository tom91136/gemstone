package net.kurobako.gemstone.isa.check

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.collection.Vec.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.explorer.Language
import net.kurobako.gemstone.isa.amdgpu.CodeObject
import net.kurobako.gemstone.isa.amdgpu.LoadedProgram as AMDGPUProgram
import net.kurobako.gemstone.isa.sass.Cubin
import net.kurobako.gemstone.isa.sass.LoadedProgram as SASSProgram
import net.kurobako.gemstone.isa.sass.asm.Printer
import net.kurobako.gemstone.profile.*
import net.kurobako.gemstone.testing.Suite
import net.kurobako.gemstone.vm.*

class SettleEqualitySuite extends Suite {

  private val Warp                = 32.unsafe[Int > 0]
  private val Wave                = 64.unsafe[Int > 0]
  private val NoShared: Long >= 0 = 0L.unsafe[Long >= 0]

  private def render(value: Double): String =
    java.lang.Long.toHexString(java.lang.Double.doubleToRawLongBits(value))

  private def status(region: BlockAnalysis.Region): String = region.status match {
    case BlockAnalysis.Status.Executed(timing) =>
      val block = timing.block
      s"executed|cycles=${render(block.cyclesPerIteration)}|binding=${block.binding}|noise=${render(block.noise)}|" +
        s"entries=${block.entries.size}|steady=${block.steady}|source=${block.source}"
    case BlockAnalysis.Status.Withheld(reason) => s"withheld|$reason"
    case BlockAnalysis.Status.NotExecuted      => "not executed"
  }

  private def analysis(prefix: String, stream: ProfileStream, architecture: Architecture): Vector[String] =
    BlockAnalysis.of(stream, architecture) match {
      case Left(reason) => Vector(s"$prefix|refused|$reason")
      case Right(found) =>
        found.regions.map(region =>
          s"$prefix|${region.label}|${region.kind.name}|members=${region.members.size}|${status(region)}"
        ).toVector
    }

  private def sassImage(prefix: String, bytes: Vec[Byte]): Vector[String] =
    Cubin.decode(bytes) match {
      case Left(fault)   => Vector(s"$prefix|refused|${fault.raw}")
      case Right(module) =>
        val program = SASSProgram(
          module,
          Map.empty,
          Workgroups.Sequential,
          instruction => Printer.print(instruction).toOption
        )
        try
          program.symbols.fold(
            fault => Vector(s"$prefix|refused|${fault.message.raw}"),
            symbols =>
              symbols.kernels.map(_.name).flatMap { kernel =>
                (for {
                  code      <- program.staticCode(kernel).left.map(_.message.raw)
                  timing    <- program.staticTiming(kernel).left.map(_.message.raw)
                  resources <- program.staticResources(kernel, Warp, NoShared).left.map(_.message.raw)
                  rows = Vec.tabulate(code._3.size) { index =>
                    StaticProfile.Row(
                      timing(index).offset,
                      Printer.print(code._3(index).operation).getOrElse(code._3(index).mnemonic.raw),
                      timing(index).pipe,
                      timing(index).schedule,
                      code._2(index),
                      space = timing(index).space
                    )
                  }
                  stream <- StaticProfile.stream(kernel, code._1, rows, rows.indices.toVec, resources)
                  found  <- BlockAnalysis.of(stream, Architecture.sm89)
                } yield found.regions.map(region =>
                  s"$prefix|${kernel.raw}|${region.label}|${region.kind.name}|members=${region.members.size}|${status(region)}"
                ).toVector).fold(reason => Vector(s"$prefix|${kernel.raw}|refused|$reason"), identity)
              }.toVector
          )
        finally program.close()
    }

  private def amdgpuImage(prefix: String, bytes: Vec[Byte]): Vector[String] =
    CodeObject.decode(bytes) match {
      case Left(fault)       => Vector(s"$prefix|refused|${fault.message.raw}")
      case Right(codeObject) =>
        val program = AMDGPUProgram.load(codeObject)
        try
          program.symbols.fold(
            fault => Vector(s"$prefix|refused|${fault.message.raw}"),
            symbols =>
              symbols.kernels.map(_.name).flatMap { kernel =>
                (for {
                  code      <- program.staticCode(kernel).left.map(_.message.raw)
                  timing    <- program.staticTiming(kernel).left.map(_.message.raw)
                  resources <- program.staticResources(kernel, Wave, NoShared).left.map(_.message.raw)
                  rows = Vec.tabulate(code._3.size) { index =>
                    StaticProfile.Row(
                      timing(index).offset.toLong,
                      code._3(index).fold(error => s"undecodable: $error", identity),
                      timing(index).pipe,
                      timing(index).schedule,
                      code._2(index)
                    )
                  }
                  stream <- StaticProfile.stream(kernel, code._1, rows, rows.indices.toVec, resources)
                  found  <- BlockAnalysis.of(stream, Architecture.gfx1036)
                } yield found.regions.map(region =>
                  s"$prefix|${kernel.raw}|${region.label}|${region.kind.name}|members=${region.members.size}|${status(region)}"
                ).toVector).fold(reason => Vector(s"$prefix|${kernel.raw}|refused|$reason"), identity)
              }.toVector
          )
        finally program.close()
    }

  def lines: Vector[String] = {
    val out = Vector.newBuilder[String]

    val typedArguments =
      LaunchArgument.parse("buffer:16384,buffer:16384:fill=f32:1.0,buffer:16:fill=i32:256,f64:0.5").fold(fail, identity)
    val typed = LaunchRecording
      .record(Language.SASS, SASSFixtures.typed, "scale", 128.unsafe[Int > 0], 2.unsafe[Int > 0], typedArguments)
      .fold(fail, identity)
    out ++= analysis("typed", typed, Architecture.sm89)

    Vec(
      "branches",
      "loads",
      "stores",
      "convert",
      "shared",
      "intchain",
      "predicated",
      "floatchain",
      "mufu",
      "calls",
      "mixed"
    )
      .foreach(name => out ++= sassImage(s"sass-$name", SASSFixtures.cubin(s"$name.sm_89.cubin")))

    out ++= amdgpuImage("amdgpu-compiled", WindowFixtures.compiled)
    out ++= amdgpuImage("amdgpu-hidden", WindowFixtures.hidden)
    out ++= amdgpuImage("amdgpu-flux", WindowFixtures.flux)

    Vec("sm89", "gfx1036").foreach { target =>
      val rows         = if (target == "sm89") HardwareLoops.sm89 else HardwareLoops.gfx1036
      val architecture = if (target == "sm89") Architecture.sm89 else Architecture.gfx1036
      rows.keys.toVector.sorted.take(4).foreach { name =>
        HardwareLoops.stream(rows(name), warps = 2, shared = 0L, branchBytes = 4L) match {
          case Left(reason)  => out += s"loop-$target-$name|refused|$reason"
          case Right(stream) => out ++= analysis(s"loop-$target-$name", stream, architecture)
        }
      }
    }
    out.result()
  }

  private def fail(reason: String): Nothing = throw IllegalStateException(reason)

  test("every region keeps its pinned cost and withheld reason") {
    val stream = getClass.getResourceAsStream("settle-golden.txt")
    val golden = try
      Vec.from(String(stream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).linesIterator.toVector)
    finally stream.close()
    assertEquals(Vec.from(lines), golden)
  }
}
