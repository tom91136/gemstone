package net.kurobako.gemstone.isa.amdgpu

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.amdgpu.asm.*
import net.kurobako.gemstone.isa.amdgpu.asm.Program.*
import net.kurobako.gemstone.testing.*

class ObservedDecodeSuite extends Suite {

  private def retains(definition: Opcode, target: Target, expected: (EncodingFormat, Int), clue: String)(using
      munit.Location
  ): Unit =
    assert(
      definition.encodings(target).exists(value => value.format == expected._1 && value.opcode == expected._2),
      s"$clue: decoded ${definition.mnemonic.raw}, the plain decode expects ${expected._1} opcode ${expected._2}"
    )

  test("the observed and plain decodes agree on the golden rows of every AMDGPU generation") {
    assert(oracle.cases.nonEmpty)
    assertEquals(oracle.cases.map(_.target.isa).toSet, ISA.values.toSet)
    oracle.cases.foreach { golden =>
      val clue     = s"${golden.source}: ${golden.target.name}, wave${golden.waveSize}: ${golden.assembly}"
      val mode     = TargetMode(golden.target, golden.waveSize)
      val stream   = CodeStream(Vec.toArray(golden.bytes), mode)
      val observed = Binary.decodeStatementAt(golden.bytes, 0, mode)
        .fold(error => fail(s"$clue: observed decode: $error"), identity)
      assertEquals(observed.size.raw, golden.bytes.size, clue)
      assertEquals(Binary.encodeStatement(observed.statement, mode), Right(golden.bytes), clue)
      observed.statement match {
        case Statement.Instruction(found) =>
          val plain = InstructionDecoder.decode(stream, 0)
            .fold(error => fail(s"$clue: plain decode: ${error.raw}"), identity)
          retains(found.definition, golden.target, (plain.encoding.format, plain.encoding.opcode), clue)
        case Statement.InstructionPair(left, right) =>
          val dual = InstructionDecoder.dual(stream, 0).flatMap(_.toOption)
            .getOrElse(fail(s"$clue: no plain dual decode"))
          val x = dual.x.headOption.getOrElse(fail(s"$clue: no plain X half"))._2
          val y = dual.y.headOption.getOrElse(fail(s"$clue: no plain Y half"))._2
          retains(left.definition, golden.target, (x.format, x.opcode), clue)
          retains(right.definition, golden.target, (y.format, y.opcode), clue)
        case other => fail(s"$clue: unexpected statement $other")
      }
    }
  }
}
