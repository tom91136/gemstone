package net.kurobako.gemstone.isa.sass

import java.nio.file.Files
import java.nio.file.Path
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.sass.asm.*
import net.kurobako.gemstone.vm.*

/** Prints one loop of a kept sm_89 cubin as `HardwareLoops.Row` constructor calls, with the address and encoded
  * schedule read from the binary.
  *
  * {{{
  * sassVm/Test/runMain net.kurobako.gemstone.isa.sass.Sm89SweepRows <cubin> <kernel> <loop head address in hex>
  * }}}
  */
object Sm89SweepRows {
  def main(arguments: Array[String]): Unit = arguments match {
    case Array(cubin, kernel, head) =>
      val image                       = Vec.unsafeWrapArray(Files.readAllBytes(Path.of(cubin)))
      val name                        = kernel.unsafe[NonEmpty[String]]
      val at                          = java.lang.Long.parseUnsignedLong(head.stripPrefix("0x"), 16)
      val module                      = Cubin.decode(image).fold(error => sys.error(error.raw), identity)
      val program                     = new LoadedProgram(module, Map.empty, Workgroups.Sequential, _ => None)
      val (graph, uses, instructions) =
        program.staticCode(name).fold(error => sys.error(error.message.raw), identity)
      val timing = program.staticTiming(name).fold(error => sys.error(error.message.raw), identity)
      val header = graph.loops.indexWhere(loop =>
        instructions(graph.blocks(loop.header).first).address.raw.toLong == at
      )
      if (header < 0) sys.error(s"no loop at 0x${java.lang.Long.toHexString(at)}")
      val loop   = graph.loops(header)
      val blocks = loop.body.map(graph.blocks)
      val first  = blocks.map(_.first).min
      val last   = blocks.map(_.last).max
      if (loop.body.distinct.size != 1 || (blocks.head.first to blocks.head.last) != (first to last))
        sys.error("loop is not one straight block")
      for (index <- first to last) {
        val instruction = instructions(index)
        val text        = Printer.print(instruction.operation).getOrElse(instruction.mnemonic.raw)
        val pipe        = timing(index).pipe.fold("-")(_.toString.toLowerCase)
        val use         = uses(index)
        val schedule    = timing(index).schedule match {
          case Some(Schedule.Encoded(stall, write, _, _)) =>
            s"enc(${stall.raw}, ${write.isDefined})"
          case Some(other) => s"est(${other.plannedCycles})"
          case None        => "est(1)"
        }
        println(
          s"""row(0x${java.lang.Long.toHexString(instruction.address.raw.toLong)}L, "$text", "$pipe", """ +
            s""""${use.reads.mkString(" ")}", "${use.writes.mkString(" ")}", $schedule),"""
        )
      }
    case _ => sys.error("usage: Sm89SweepRows <cubin> <kernel> <loop head address in hex>")
  }
}
