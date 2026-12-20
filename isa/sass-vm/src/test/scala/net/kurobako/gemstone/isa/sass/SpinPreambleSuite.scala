package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.isa.sass.fixtures.Fixture
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*

class SpinPreambleSuite extends Suite {

  private val integersKernel =
    "_ZN40_GLOBAL__N__abd92d82_11_integers_cu_main8integersEPjPyS0_S1_S0_"

  private def preambles(text: String): Set[Int] = SpinPreamble.of(Listing.program(text).value)

  test("every compare-and-store spin of the sm_86 integers kernel is recognised") {
    val function = Listing.function(Fixture.listing("integersSm86"), integersKernel, 86).value
    assertEquals(
      SpinPreamble.of(function),
      Set(0xbd0, 0xd40, 0xdc0, 0xf10, 0xfc0, 0x1120, 0x11f0, 0x1280, 0x1330, 0x13c0)
    )
  }

  test("the expected-value read of a spin is a preamble") {
    assertEquals(
      preambles(
        "retry: LDS R4, [RZ]; IADD3 R6, R4, 0x1, RZ; ATOMS.CAST.SPIN R7, [RZ], R4, R6; " +
          "ISETP.EQ.U32.AND P0, PT, R7, 0x1, PT; @!P0 BRA `(retry)"
      ),
      Set(0)
    )
  }

  test("a spin that first tests the expected value against the operand is a preamble") {
    assertEquals(
      preambles(
        "retry: LDS R4, [RZ]; ISETP.GE.AND P0, PT, R5, R4, PT; @P0 BRA `(done); " +
          "ATOMS.CAST.SPIN R4, [RZ], R4, R6; ISETP.EQ.AND P0, PT, R4, 0x1, PT; @!P0 BRA `(retry); done: EXIT"
      ),
      Set(0)
    )
  }

  test("a spin whose success flag is a lone predicate is a preamble") {
    assertEquals(
      preambles(
        "retry: LDS R13, [0x4]; IADD3 R14, R13, 0x1, RZ; ATOMS.CAST.SPIN P3, [0x4], R13, R14; @!P3 BRA `(retry)"
      ),
      Set(0)
    )
  }

  test("a CAS loop that takes its next expected value from the CAS result is a preamble") {
    assertEquals(
      preambles(
        "LDS.U.64 R4, [0x70]; loop: IADD3 R10, P0, R4, 0x1, RZ; IMAD.MOV.U32 R8, RZ, RZ, R4; " +
          "IMAD.MOV.U32 R9, RZ, RZ, R5; IADD3.X R11, R5, 0x1, RZ, P0, !PT; ATOMS.CAS.64 R8, [0x70], R8, R10; " +
          "ISETP.NE.U32.AND P0, PT, R8, R4, PT; ISETP.NE.AND.EX P0, PT, R9, R5, PT, P0; @!P0 BRA `(done); " +
          "IMAD.MOV.U32 R4, RZ, RZ, R8; IMAD.MOV.U32 R5, RZ, RZ, R9; LOP3.LUT P0, RZ, R8, R9, RZ, 0xc, !PT; " +
          "@!P0 BRA `(loop); done: EXIT"
      ),
      Set(0)
    )
  }

  test("a load of the CAS address that is used elsewhere is not a preamble") {
    assertEquals(
      preambles(
        "retry: LDS R4, [RZ]; STS [0x8], R4; IADD3 R6, R4, 0x1, RZ; ATOMS.CAST.SPIN R7, [RZ], R4, R6; " +
          "ISETP.EQ.U32.AND P0, PT, R7, 0x1, PT; @!P0 BRA `(retry)"
      ),
      Set.empty[Int]
    )
  }

  test("a retry that does not depend on the CAS result is not a preamble") {
    assertEquals(
      preambles(
        "retry: LDS R4, [RZ]; IADD3 R6, R4, 0x1, RZ; ATOMS.CAST.SPIN R7, [RZ], R4, R6; " +
          "ISETP.EQ.U32.AND P0, PT, R8, 0x1, PT; @!P0 BRA `(retry)"
      ),
      Set.empty[Int]
    )
  }

  test("a load of another address than the CAS is not a preamble") {
    assertEquals(
      preambles("retry: LDS R4, [RZ]; IADD3 R6, R4, 0x1, RZ; ATOMS.CAST.SPIN R7, [0x8], R4, R6; @!P0 BRA `(retry)"),
      Set.empty[Int]
    )
  }

  test("a Maxwell ATOMS.CAS.U64 spin with condition-code compare and SYNC is a preamble") {
    assertEquals(
      preambles(
        "LDS.U.64 R16, [0x70]; SSY `(done); MOV R10, R16; MOV R11, R17; retry: MOV R8, R16; MOV R9, R17; " +
          "ATOMS.CAS.U64 R10, [0x70], R8, R10; IADD RZ.CC, -R10, R16; ISETP.EQ.U32.X.AND P2, PT, R17, R11, PT; " +
          "@!P2 MOV R16, R10; @!P2 MOV R17, R11; @!P2 BRA `(retry); SYNC; done: MOV R0, R10; MOV R13, R11; EXIT"
      ),
      Set(0)
    )
  }

  test("a Maxwell 64-bit min spin with RZ.CC compare and predicated SYNC early exit is a preamble") {
    assertEquals(
      preambles(
        "SSY `(done); LDS.U.64 R18, [0x40]; retry: IADD RZ.CC, -R18, R0; " +
          "ISETP.GE.U32.X.AND P2, PT, R5, R19, PT; @P2 SYNC; MOV R8, R18; MOV R9, R19; " +
          "STG.E [R2], RZ; ATOMS.CAS.U64 R2, [0x40], R8, R10; IADD RZ.CC, R2, -R18; MOV R18, R2; " +
          "ISETP.NE.U32.X.AND P2, PT, R3, R19, PT; MOV R19, R3; @P2 BRA `(retry); SYNC; done: EXIT"
      ),
      Set(0x10)
    )
  }

  test("a Maxwell preamble load whose value is stored before the CAS is not a preamble") {
    assertEquals(
      preambles(
        "SSY `(done); LDS.U.64 R16, [0x38]; STS.64 [0x80], R16; retry: MOV R8, R16; MOV R9, R17; " +
          "ATOMS.CAS.U64 R10, [0x38], R8, R10; IADD RZ.CC, -R10, R16; ISETP.EQ.U32.X.AND P2, PT, R17, R11, PT; " +
          "@!P2 BRA `(retry); SYNC; done: EXIT"
      ),
      Set.empty[Int]
    )
  }
}
