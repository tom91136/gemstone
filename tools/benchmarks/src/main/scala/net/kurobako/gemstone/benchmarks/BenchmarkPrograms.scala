package net.kurobako.gemstone.benchmarks

import net.kurobako.gemstone.isa.spirv.*
import net.kurobako.gemstone.vm.*

private[benchmarks] object BenchmarkPrograms {
  def assembly(source: String): Module =
    asm.Parser.parse(source).fold(error => throw IllegalArgumentException(error.toString), identity)

  def program(
      module: Module,
      environment: Validation.Environment,
      workgroups: Workgroups = Workgroups.Sequential
  ): Backend.Program =
    ISA.encode(module).left.map(error => Fault.InvalidRequest(error.message))
      .flatMap(SPIRVBackend(environment, workgroups = workgroups).load(_))
      .fold(error => throw IllegalArgumentException(error.message), identity)
}
