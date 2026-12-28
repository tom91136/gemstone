package net.kurobako.gemstone.isa.ptx

import execution.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.nvidia.VMIR.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*

class LocalMemorySuite extends Suite {
  private def run(access: String, stack: Int >= 0 = 0): Either[Fault, Unit] = launch(access, stack).map(_ => ())

  private def launch(access: String, stack: Int >= 0 = 0): Either[Fault, Long] = {
    val source = s""".version 8.0
      |.target sm_89
      |.address_size 64
      |.global .align 1 .b8 table[4] = {1, 2, 3, 4};
      |.visible .entry access(.param .u64 buffer) {
      |  .local .align 16 .b8 depot[64];
      |  .reg .u64 %p, %g, %out;
      |  .reg .u16 %h;
      |  ld.param.u64 %out, [buffer];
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
    ).map(_ => memory.word(0))
  }

  private def illegal(result: Either[Fault, Unit]): Boolean =
    result.left.exists { case Fault.Memory(_) => true; case _ => false }

  private val local = Vec("ld.local.u8 %h, [%p+OFFSET];", "st.local.u8 [%p+OFFSET], 1;")

  private val generic =
    Vec("cvta.local.u64 %g, %p; ld.u8 %h, [%g+OFFSET];", "cvta.local.u64 %g, %p; st.u8 [%g+OFFSET], 1;")

  for (access <- local ++ generic)
    test(s"$access runs at offsets -960, -16, 63 and 639 from the frame") {
      Vec(-960, -16, 63, 639).foreach { offset =>
        assertEquals(run(access.replace("OFFSET", offset.toString)), Right(()), offset)
      }
    }

  test("a frame is at the top of the local window, as on an RTX 4060 Ti") {
    assertEquals(launch("st.global.u64 [%out], %p;"), Right(0xfffd80L))
  }

  private def atLiteral(address: Long): Either[Fault, Unit] = run(s"mov.u64 %g, $address; ld.local.u8 %h, [%g];")

  test("a literal local address runs where an RTX 4060 Ti runs it") {
    Vec(0xfff9c0L, 0xfffd80L, 0xfffdc0L, 0xffffffL).foreach(address => assertEquals(atLiteral(address), Right(())))
  }

  test("a literal local address faults where an RTX 4060 Ti faults it") {
    Vec(0L, 16L, 0x3f0L, 0xfff9bfL, 0x1000000L).foreach { address =>
      val result = atLiteral(address)
      assert(illegal(result), s"$address: $result")
    }
  }

  test("recursion without end runs out of the local window") {
    val source = """.version 8.0
      |.target sm_89
      |.address_size 64
      |.func recurse() {
      |  call recurse;
      |  ret;
      |}
      |.visible .entry access() {
      |  call recurse;
      |  ret;
      |}""".stripMargin
    val result = execute(compileKernel(source), 1, 1, Map.empty, DeviceMemory(8))
    assert(result.left.exists { case Fault.OutOfResources(_) => true; case _ => false }, result)
  }

  private def recursive(depth: Int, stack: Int >= 0 = 0): Either[Fault, Unit] = {
    val source = s""".version 8.0
      |.target sm_89
      |.address_size 64
      |.global .align 4 .b8 counter[4] = {0, 0, 0, 0};
      |.func rec() {
      |  .local .align 16 .b8 depot[512];
      |  .reg .u64 %p, %g;
      |  .reg .u32 %d;
      |  .reg .u16 %h;
      |  .reg .pred %q;
      |  mov.u64 %p, depot;
      |  mov.u64 %g, counter;
      |  ld.global.u32 %d, [%g];
      |  setp.eq.u32 %q, %d, 0;
      |  @%q bra LEAF;
      |  sub.u32 %d, %d, 1;
      |  st.global.u32 [%g], %d;
      |  call rec;
      |  ret;
      |LEAF:
      |  ld.local.u8 %h, [%p];
      |  ret;
      |}
      |.visible .entry access() {
      |  .local .align 16 .b8 depot[512];
      |  .reg .u64 %g;
      |  .reg .u32 %d;
      |  mov.u64 %g, counter;
      |  mov.u32 %d, $depth;
      |  st.global.u32 [%g], %d;
      |  call rec;
      |  ret;
      |}""".stripMargin
    val memory = DeviceMemory(8)
    val kernel = compileKernel(source, Map(("counter": NonEmpty[String]) -> memory.start))
    execute(kernel, 1, 1, Map.empty, memory, stackBytes = stack).map(_ => ())
  }

  private def sized(bytes: Int, body: String): Either[Fault, Unit] = {
    val source = s""".version 8.0
      |.target sm_89
      |.address_size 64
      |.visible .entry access() {
      |  .local .align 16 .b8 depot[$bytes];
      |  .reg .u64 %p, %a;
      |  .reg .u16 %h;
      |  mov.u64 %p, depot;
      |  $body
      |  ret;
      |}""".stripMargin
    execute(compileKernel(source), 1, 1, Map.empty, DeviceMemory(8)).map(_ => ())
  }

  test("a leaf of a recursive call chain faults below the default stack limit, as on an RTX 4060 Ti") {
    assert(illegal(recursive(1)))
    assert(illegal(recursive(8)))
  }

  test("a raised stack limit reaches the leaf of a recursive call chain, as on an RTX 4060 Ti") {
    assertEquals(recursive(8, 6144), Right(()))
  }

  test("a static frame above the default stack limit is reachable, as on an RTX 4060 Ti") {
    assertEquals(sized(1040, "ld.local.u8 %h, [%p];"), Right(()))
  }

  test("an alloca in the same kernel keeps a static frame above the default stack limit reachable") {
    assertEquals(sized(1040, "alloca.u64 %a, 8; ld.local.u8 %h, [%p];"), Right(()))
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

  private def function(name: String, bytes: Int, body: String): String =
    s".func $name() {\n  .local .align 16 .b8 depot[$bytes];\n  .reg .u64 %g;\n  .reg .u16 %h;\n  $body\n  ret;\n}"

  private def entry(body: String): String =
    s".visible .entry access() {\n  .local .align 16 .b8 depot[512];\n  .reg .u64 %g;\n  .reg .u16 %h;\n  $body\n  ret;\n}"

  private def graph(functions: List[String], stack: Int >= 0 = 0): Either[Fault, Unit] = {
    val source = (".version 8.0\n.target sm_89\n.address_size 64" :: functions).mkString("\n")
    execute(compileKernel(source), 1, 1, Map.empty, DeviceMemory(8), stackBytes = stack).map(_ => ())
  }

  private def chain(address: Long): List[String] = List(
    function("f4", 512, s"mov.u64 %g, $address; ld.local.u8 %h, [%g];"),
    function("f3", 512, "call f4;"),
    function("f2", 512, "call f3;"),
    function("f1", 512, "call f2;"),
    entry("call f1;")
  )

  private def branch(address: Long): List[String] = List(
    function("small", 1024, ""),
    function("big", 2048, s"mov.u64 %g, $address; ld.local.u8 %h, [%g];"),
    entry("call small; call big;")
  )

  private def entryCalls(address: Long): List[String] = List(
    function("big", 2048, ""),
    entry(s"mov.u64 %g, $address; ld.local.u8 %h, [%g]; call big;")
  )

  private def indirect(address: Long, functions: List[String]): List[String] =
    functions :+ entry(s"mov.u64 %g, callee; call %g; mov.u64 %g, $address; ld.local.u8 %h, [%g];")

  test("a call chain's local window is the total of its frames, as on an RTX 4060 Ti") {
    assertEquals(graph(chain(0xfff3c0L)), Right(()))
    assert(illegal(graph(chain(0xfff3bfL))))
    assertEquals(graph(chain(0xfff3c0L), 512), Right(()))
    assert(illegal(graph(chain(0xfff3bfL), 512)))
  }

  test("a raised stack limit above a call chain sets its local window, as on an RTX 4060 Ti") {
    assertEquals(graph(chain(0xffedc0L), 4096), Right(()))
    assert(illegal(graph(chain(0xffedbfL), 4096)))
  }

  test("sibling callees share local memory, so the window follows the deepest path, as on an RTX 4060 Ti") {
    assertEquals(graph(branch(0xfff3c0L)), Right(()))
    assert(illegal(graph(branch(0xfff3bfL))))
  }

  test("an entry's local window includes the frames of the calls it makes, as on an RTX 4060 Ti") {
    assertEquals(graph(entryCalls(0xfff3c0L)), Right(()))
    assert(illegal(graph(entryCalls(0xfff3bfL))))
  }

  test("an indirect call adds its eight-byte target to the largest address-taken callee, as on an RTX 4060 Ti") {
    val functions = List(function("callee", 2048, ""))
    assertEquals(graph(indirect(0xfff3b0L, functions)), Right(()))
    assert(illegal(graph(indirect(0xfff3afL, functions))))
  }

  test("an indirect call's callees are the address-taken functions only, as on an RTX 4060 Ti") {
    val functions = List(function("unused", 2048, ""), function("callee", 64, ""))
    assertEquals(graph(indirect(0xfff9c0L, functions)), Right(()))
    assert(illegal(graph(indirect(0xfff9bfL, functions))))
  }

  test("a local load of a global variable's address faults as illegal") {
    val result = run("mov.u64 %g, table; ld.local.u8 %h, [%g];")
    assert(illegal(result), result)
  }

  private def percentLocal(access: String): Either[Fault, Unit] = {
    val source = s""".version 8.0
      |.target sm_89
      |.address_size 64
      |.visible .entry access(.param .u64 buffer) {
      |  .local .align 8 .b8 %stack[16];
      |  .reg .u64 %g, %out;
      |  ld.param.u64 %out, [buffer];
      |  $access
      |  ret;
      |}""".stripMargin
    val memory = DeviceMemory(64)
    execute(
      compileKernel(source),
      1,
      1,
      Map(("buffer": NonEmpty[String]) -> Argument.fromLong(memory.start.raw)),
      memory
    ).map(_ => ())
  }

  test("a local array named with a percent sign is addressed as its symbol") {
    Vec("cvta.local.u64 %g, %stack + 8; st.u64 [%g + -8], %out;", "st.local.u64 [%stack + 8], %out;").foreach { access =>
      assertEquals(percentLocal(access), Right(()), access)
    }
  }
}
