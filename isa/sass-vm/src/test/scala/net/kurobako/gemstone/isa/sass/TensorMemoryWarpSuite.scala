package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.isa.sass.Harness.*
import net.kurobako.gemstone.testing.*

class TensorMemoryWarpSuite extends Suite {
  test("two warps reach the same tensor memory address in their own lane quarters") {
    val text =
      """S2R R0, SR_TID.X;
        |MOV R1, 32;
        |ISETP.GE.U32.AND P0, PT, R0, R1, PT;
        |MOV R2, 11;
        |@P0 MOV R2, 22;
        |STTM [URZ], R2;
        |BAR.SYNC 0;
        |LDTM R16, [URZ];
        |LDC.64 R2, c[0x0][0x160];
        |IMAD.WIDE.U32 R2, R0, 4, R2;
        |STG.E [R2], R16;
        |EXIT""".stripMargin
    val expected = Vec.tabulate(64)(index => if (index < 32) 11 else 22)
    check(100, text, expected)
  }
}
