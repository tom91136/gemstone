package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*

class CubinInputSuite extends Suite {
  private def cubin(name: String): Vec[Byte] = Vec.unsafeWrapArray(
    getClass.getResourceAsStream(s"/net/kurobako/gemstone/isa/sass/corpus/$name").readAllBytes()
  )

  test("a CUDA shared section with no file contents still decodes with its declared size") {
    val image  = cubin("hecbench_blockexchange.0.sm_89.cubin")
    val module = Cubin.decode(image).value
    val shared = module.sections.filter(_.name == ".nv_debug.shared")
    assertEquals(shared.size, 1)
    assertEquals(shared.head.size.raw, 0x1002)
    assert(shared.head.bytes.size < shared.head.size.raw)
    assert(module.kernels.nonEmpty)
  }

  test("a global whose extent runs past the image keeps its size and its file-backed prefix") {
    val module = Cubin.decode(cubin("hecbench_daphne.0.sm_89.cubin")).value
    val global = module.globals.find(_.name == "result_buffer").getOrElse(fail("missing result_buffer"))
    assertEquals(global.extent.raw, 0x753000L)
    assert(global.bytes.size < global.extent.raw)
  }
}
