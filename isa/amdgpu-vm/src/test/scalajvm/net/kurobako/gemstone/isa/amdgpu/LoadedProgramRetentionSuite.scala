package net.kurobako.gemstone.isa.amdgpu

import java.lang.ref.WeakReference
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*

class LoadedProgramRetentionSuite extends Suite {
  private def resource(name: String): Vec[Byte] = {
    val absolute = s"/net/kurobako/gemstone/isa/amdgpu/$name"
    Option(getClass.getResourceAsStream(absolute)).fold(fail(s"missing resource $absolute from ${getClass.getName}"))(
      stream =>
        try Vec.unsafeWrapArray(stream.readAllBytes())
        finally stream.close()
    )
  }

  private def collected(reference: WeakReference[?]): Boolean = {
    val deadline = System.nanoTime() + 10_000_000_000L
    while (Option(reference.get()).isDefined && System.nanoTime() < deadline) {
      System.gc()
      Thread.sleep(10L)
    }
    Option(reference.get()).isEmpty
  }

  // The image and code object stay local, so only the program can keep the image reachable.
  private def loaded(): (LoadedProgram, WeakReference[Array[Byte]]) = {
    val image     = resource("generic/gfx12-generic.hsaco")
    val reference = WeakReference(Vec.unsafeByteArray(image).get)
    val program   = LoadedProgram.load(CodeObject.decode(image).value)
    assert(program.kernel("add1").isRight, "the fixture kernel does not load")
    (program, reference)
  }

  test("a loaded program does not keep the whole code object image") {
    val (program, reference) = loaded()
    try {
      val retained = !collected(reference)
      assertEquals(program.kernel("add1").isRight, true)
      assert(!retained, "the loaded program still retains the code object image")
    } finally program.close()
  }
}
