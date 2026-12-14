package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.testing.*

class DynamicConstantSuite extends Suite {
  import Harness.*

  test("a dynamic constant load with a base below the parameter block reads the parameter") {
    val kernel = program(
      100,
      """LDC.64 R2, c[0x0][0x380]
        |IMAD R27, RZ, RZ, 0x380
        |LDC.64 R4, c[0x0][R27+8]
        |STG.E.64 [R2.64], R4
        |EXIT""".stripMargin,
      base = 0x380
    )
    val run = kernel.launch(1)(Arg.zeros(8), Arg.u64(0x1122334455667788L))
    assertEquals(run.words(0, 8), Vec(0x1122334455667788L))
  }

  test("a dynamic constant load outside the parameter block and cluster table traps") {
    val kernel = program(
      100,
      """IMAD R27, RZ, RZ, 0x100
        |LDC.64 R4, c[0x0][R27+8]
        |EXIT""".stripMargin,
      base = 0x380
    )
    val result = kernel.run(1)(Arg.zeros(8))
    assertEquals(result.left.map(_.getClass.getSimpleName), Left("Trap"))
  }
}
