package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.collection.Vec.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.nvidia.*
import net.kurobako.gemstone.isa.nvidia.VMIR.*
import net.kurobako.gemstone.isa.sass.Instruction as SASSInstruction
import net.kurobako.gemstone.isa.sass.asm.*
import net.kurobako.gemstone.profile.Architecture
import net.kurobako.gemstone.vm.*
import scala.collection.mutable

private[sass] object SASSBenchmarkKernel {
  val ParameterBase: Int >= 0 = 0x160

  def apply(
      architecture: Option[Architecture],
      name: NonEmpty[String],
      source: String,
      parameters: Vec[Cubin.Parameter],
      parameterSize: Int >= 0
  ): VMIR.Kernel = {
    val target = architecture match {
      case None => throw IllegalArgumentException(s"the SASS $name kernel needs a SASS target from --architecture")
      case Some(value) =>
        Target.parse(value.name).fold(
          error =>
            throw IllegalArgumentException(s"the SASS $name kernel cannot build for ${value.name}: $error"),
          identity
        )
    }
    val program = Parser.parseProgram(source).fold(error => throw IllegalArgumentException(error.toString), identity)
    val bytes   =
      Assembler(target).encode(program).fold(error => throw IllegalArgumentException(error.toString), identity)
    val entry = Cubin.Kernel(
      name = name,
      section = 0,
      parameterBase = ParameterBase,
      parameterSize = parameterSize,
      parameters = parameters
    )
    // ELF PROGBITS text; all execution metadata is constructed alongside the encoded instructions.
    val section = Cubin.Section(
      index = 0,
      name = s".text.$name",
      kind = 1,
      flags = 0L,
      size = bytes.nonNegativeSize,
      link = 0,
      info = 0,
      bytes = bytes
    )
    val constantBytes = Vec.fill(entry.parameterBase + entry.parameterSize)(0.toByte)
    val constants     = Cubin.Section(
      index = 1,
      name = s".nv.constant0.$name",
      kind = 1,
      flags = 2L,
      size = constantBytes.nonNegativeSize,
      link = 0,
      info = 0,
      bytes = constantBytes
    )
    val module =
      Cubin.Module(sm = target.sm, sections = Vec(section, constants), kernels = Vec(entry), globals = Vec.empty)
    val text: SASSInstruction => Option[String] = instruction => Printer.print(instruction).toOption
    VMCompiler.compile(module, entry, Vec(DecodedFunction(name, scheduled(module, entry, text))), text = text)
      .map(_.kernel)
      .fold(error => throw IllegalArgumentException(error), identity)
  }

  private def scheduled(
      module: Cubin.Module,
      entry: Cubin.Kernel,
      text: SASSInstruction => Option[String]
  ): Vec[DecodedInstruction] = {
    val loaded = LoadedProgram(module, Map.empty, Workgroups.Sequential, text)
    try {
      val (graph, uses, instructions) =
        loaded.staticCode(entry.name).fold(error => throw IllegalArgumentException(error.message.raw), identity)
      val table = ControlWords.tables.getOrElse(
        s"sm_${module.sm}",
        throw IllegalArgumentException(s"no control word table for sm_${module.sm}")
      )
      val schedules = mutable.HashMap.empty[Int, Scheduling]
      ControlWords.paths(graph, uses, instructions).foreach { path =>
        val words = ControlWords.regenerate(table, path).fold(
          error => throw IllegalArgumentException(error),
          identity
        )
        words.zipWithIndex.foreach((scheduling, index) => schedules(path.first + index) = scheduling)
      }
      instructions.zipWithIndex.map((instruction, index) =>
        instruction.copy(scheduling = schedules.get(index).orElse(instruction.scheduling))
      )
    } finally loaded.close()
  }
}
