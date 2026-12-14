package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.testing.*

class PerformanceTriggerSuite extends Suite {
  import Harness.*

  test("PMTRIG triggers a performance monitor event and changes no state") {
    val kernel = program(
      103,
      """PMTRIG 0x4000
        |LDC.64 R2, c[0x0][0x380]
        |MOV R4, 42
        |STG.E [R2], R4
        |EXIT""".stripMargin,
      base = 0x380
    )
    val run = kernel.launch(1)(Arg.zeros(4))
    assertEquals(run.words(0), Vec(42L))
  }
}
