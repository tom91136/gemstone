package net.kurobako.gemstone.isa.amdgpu

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.Fault

class KernelAssemblySuite extends Suite {
  private val undecodable = bytes.words(0x5a0a0aff, 0xbf810000)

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

  test("static code reports an instruction whose text does not decode") {
    val program = loaded
    try
      program.staticCode("kernel") match {
        case Left(Fault.InvalidProgram(detail)) => assert(detail.raw.startsWith("byte 0: "), detail)
        case other                              => fail(s"expected an invalid program, got $other")
      }
    finally program.close()
  }
}
