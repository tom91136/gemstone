package net.kurobako.gemstone.isa.spirv

import FusedPrograms.*
import fixtures.*
import net.kurobako.gemstone.testing.*

/** Pins the lowering of the instruction pairs the VM fuses; the behaviour they must keep is in FusedOpsSuite. */
class FusedPairSuite extends Suite {
  test("an access chain and the load after it are lowered to one fused op") {
    val chain = pcs(
      pairs,
      {
        case _: Instruction.PtrAccessChain => true
        case _                             => false
      }
    ).head
    val ops = loaded(pairs).ops
    assertEquals(className(ops(chain)), "Fused")
    // the load stays in the table so a suspension between the halves resumes at it
    assertNotEquals(className(ops(chain + 1)), "Fused")
  }

  test("a comparison and the conditional branch that tests it are lowered to one fused op") {
    val compare = pcs(
      pairs,
      {
        case _: Instruction.IEqual => true
        case _                     => false
      }
    ).head
    val ops = loaded(pairs).ops
    assertEquals(className(ops(compare)), "Fused")
  }
}
