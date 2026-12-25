package net.kurobako.gemstone.isa.ptx

import execution.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.nvidia.VMIR.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*

class LocalMemorySuite extends Suite {
  private def run(access: String, stack: Int >= 0 = 0): Either[Fault, Unit] = {
    val source = s""".version 8.0
      |.target sm_89
      |.address_size 64
      |.global .align 1 .b8 table[4] = {1, 2, 3, 4};
      |.visible .entry access(.param .u64 buffer) {
      |  .local .align 16 .b8 depot[64];
      |  .reg .u64 %p, %g;
      |  .reg .u16 %h;
      |  mov.u64 %p, depot;
      |  st.local.u8 [%p], 1;
      |  $access
      |  ret;
      |}""".stripMargin
    val memory = DeviceMemory(64)
    execute(
      compileKernel(source, Map(("table": NonEmpty[String]) -> memory.start)),
      1,
      1,
      Map(("buffer": NonEmpty[String]) -> Argument.fromLong(memory.start.raw)),
      memory,
      stackBytes = stack
    )
  }

  private def illegal(result: Either[Fault, Unit]): Boolean =
    result.left.exists { case Fault.Memory(_) => true; case _ => false }

  private val local = Vec("ld.local.u8 %h, [%p+OFFSET];", "st.local.u8 [%p+OFFSET], 1;")

  private val generic =
    Vec("cvta.local.u64 %g, %p; ld.u8 %h, [%g+OFFSET];", "cvta.local.u64 %g, %p; st.u8 [%g+OFFSET], 1;")

  for ((access, offsets) <- local.map(_ -> Vec(-960, -16, 63, 639)) ++ generic.map(_ -> Vec(-16, 63, 639)))
    test(s"$access runs at offsets ${offsets.mkString(", ")} from the frame") {
      offsets.foreach(offset => assertEquals(run(access.replace("OFFSET", offset.toString)), Right(()), offset))
    }

  for (access <- local ++ generic)
    test(s"$access outside the thread's local memory faults as illegal") {
      Vec(-961, 640, 0x10000).foreach { offset =>
        val result = run(access.replace("OFFSET", offset.toString))
        assert(illegal(result), s"$offset: $result")
      }
    }

  test("a raised stack limit lowers the local memory, as on an RTX 4060 Ti") {
    assertEquals(run("ld.local.u8 %h, [%p+-4032];", 4096), Right(()))
    assert(illegal(run("ld.local.u8 %h, [%p+-4033];", 4096)))
  }

  test("a local load of a global variable's address faults as illegal") {
    val result = run("mov.u64 %g, table; ld.local.u8 %h, [%g];")
    assert(illegal(result), result)
  }
}
