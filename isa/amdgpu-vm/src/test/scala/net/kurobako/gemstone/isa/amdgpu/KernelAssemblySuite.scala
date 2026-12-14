package net.kurobako.gemstone.isa.amdgpu

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*

class KernelAssemblySuite extends Suite {
  private val undecodable = bytes.words(0x5a0a0aff, 0xbf810000, 0xbf810000)

  private def loaded: LoadedProgram =
    LoadedProgram.load(
      CodeObject
        .decode(Vec.unsafeWrapArray(elfImage.amdgpu(
          undecodable,
          kernargSize = 0,
          kernelCodeProperties = 0x0a | EncodingConstants.KernelCodeProperty.ENABLE_WAVEFRONT_SIZE32,
          architecture = "gfx1030"
        )))
        .value
    )

  test("static code reports an instruction whose text does not decode and keeps the others") {
    val program = loaded
    try {
      val (_, _, assembly) = program.staticCode("kernel").value
      assertEquals(assembly.size, 2)
      assembly(0) match {
        case Left(detail) => assert(detail.raw.startsWith("byte 0: "), detail)
        case Right(text)  => fail(s"expected the first instruction to be undecodable, got $text")
      }
      assert(assembly(1).toOption.exists(_.startsWith("s_endpgm")), assembly(1))
    } finally program.close()
  }
}
