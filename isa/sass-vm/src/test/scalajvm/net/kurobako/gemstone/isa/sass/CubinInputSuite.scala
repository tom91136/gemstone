package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*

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

  test("a shared-address text relocation resolves to the symbol's shared offset") {
    val module  = Cubin.decode(cubin("hecbench_reverse.0.sm_89.cubin")).value
    val program = new LoadedProgram(module, Map.empty, Workgroups.Sequential, _ => None)
    try
      module.kernels.foreach(kernel =>
        program.staticCode(kernel.name).fold(error => fail(error.message.raw), identity)
      )
    finally program.close()
  }

  test("constant-bank and uniform-immediate text relocations resolve") {
    for (
      name <- Vector(
        "hecbench_divergence.0.sm_89.cubin",
        "hecbench_popcount.0.sm_89.cubin",
        "hecbench_jenkins-hash.0.sm_89.cubin",
        "hecbench_rowwiseMoments.0.sm_89.cubin",
        "hecbench_gabor.0.sm_89.cubin",
        "hecbench_scatterThrust.0.sm_89.cubin"
      )
    ) {
      val module  = Cubin.decode(cubin(name)).value
      val program = new LoadedProgram(module, Map.empty, Workgroups.Sequential, _ => None)
      try
        module.kernels.foreach(kernel =>
          program.staticCode(kernel.name).fold(error => fail(s"$name: ${error.message.raw}"), identity)
        )
      finally program.close()
    }
  }

  test("byte-selected I2F sources resolve") {
    for (name <- Vector("hecbench_boxfilter.1.sm_89.cubin", "hecbench_gemv.2.sm_89.cubin")) {
      val module  = Cubin.decode(cubin(name)).value
      val program = new LoadedProgram(module, Map.empty, Workgroups.Sequential, _ => None)
      try
        module.kernels.foreach(kernel =>
          program.staticCode(kernel.name).fold(error => fail(s"$name: ${error.message.raw}"), identity)
        )
      finally program.close()
    }
  }
}
