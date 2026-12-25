package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*

// outcomes of an RTX 4060 Ti, driver 620.85.02
class LocalMemorySuite extends Suite {
  import Harness.*

  private enum Outcome derives CanEqual {
    case Runs, Illegal, Misaligned
  }
  import Outcome.*

  private val byte       = Vec("LDL.U8 R4, [R5]", "STL.U8 [R5], R4")
  private val word       = Vec("LDL R4, [R5]", "STL [R5], R4")
  private val quad       = Vec("LDL.128 R8, [R5]", "STL.128 [R5], R8")
  private val genericly  = "IADD3 R6, P0, R5, c[0x0][0x20], RZ; IADD3.X R7, RZ, c[0x0][0x24], RZ, P0, !PT; "
  private val viaGeneric = Vec("LD.E.U8 R4, [R6.64]", "ST.E.U8 [R6.64], R4").map(genericly + _)

  private def outcome(frame: Int, stack: Int, access: String, address: Int): Outcome = {
    val kernel = program(89, s"MOV R5, 0x${address.toHexString}; $access; EXIT")
      .copy(localBytes = frame.refine[Int >= 0].value)
    val task = KernelTask.validated(
      kernel.name,
      LaunchGeometry.Dimensions.One,
      LaunchGeometry.Dimensions.One,
      Vec.empty,
      privateSegmentBytes = stack.refine[Int >= 0].value
    ).value
    Memory().run(kernel.compile().value, task) match {
      case Right(())                 => Runs
      case Left(Fault.Memory(_))     => Illegal
      case Left(Fault.Misaligned(_)) => Misaligned
      case Left(other)               => fail(other.message)
    }
  }

  private def agrees(accesses: Vec[String], frame: Int, stack: Int, expected: (Int, Outcome)*)(using
      munit.Location
  ): Unit =
    accesses.foreach { access =>
      val found = Vec.from(expected).map((address, _) => address.toHexString -> outcome(frame, stack, access, address))
      assertEquals(found, Vec.from(expected).map((address, result) => address.toHexString -> result), access)
    }

  test("the stack pointer starts 576 bytes below the end of the 16 MiB local window") {
    check(89, "MOV R1, c[0x0][0x28]; LDC.64 R2, c[0x0][0x160]; STG.E [R2.64], R1; EXIT", Vec(0xfffdc0))
  }

  test("a byte access runs from the thread's stack limit below the stack top to the end of the window") {
    agrees(
      byte,
      1008,
      0,
      0xfff9c0  -> Runs,
      0xfff9bf  -> Illegal,
      0xfffdc0  -> Runs,
      0xffffff  -> Runs,
      0x1000000 -> Illegal,
      0x1fff9d0 -> Illegal,
      0xfff9d0  -> Runs,
      0x0       -> Illegal,
      0xf9d0    -> Illegal
    )
  }

  test("a word access faults outside the local memory as illegal and inside it as misaligned") {
    agrees(
      word,
      1008,
      0,
      0xfff9c0  -> Runs,
      0xfff9bc  -> Illegal,
      0xfff9be  -> Illegal,
      0xfff9d2  -> Misaligned,
      0xfffffc  -> Runs,
      0xfffffe  -> Misaligned,
      0x1000000 -> Illegal,
      0x1000002 -> Illegal,
      0x2       -> Illegal
    )
  }

  test("a sixteen byte access has the same bounds") {
    agrees(
      quad,
      1008,
      0,
      0xfff9c0  -> Runs,
      0xfff9b0  -> Illegal,
      0xfff9c8  -> Misaligned,
      0xfffff0  -> Runs,
      0xfffff8  -> Misaligned,
      0x1000000 -> Illegal
    )
  }

  test("a generic access to the local window has the bounds of a local one") {
    agrees(viaGeneric, 1008, 0, 0xfff9c0 -> Runs, 0xfff9bf -> Illegal, 0xffffff -> Runs)
  }

  test("the local memory below the stack top is the larger of the stack limit and the frame, to 16 bytes") {
    val lowest = Vec(
      (64, 1, 0xfffd80),
      (64, 100, 0xfffd50),
      (64, 0, 0xfff9c0),
      (64, 1040, 0xfff9b0),
      (64, 1048, 0xfff9a0),
      (64, 4100, 0xffedb0),
      (64, 65536, 0xfefdc0),
      (1008, 64, 0xfff9d0),
      (1008, 4096, 0xffedc0),
      (0, 4096, 0xffedc0)
    )
    lowest.foreach((frame, stack, address) => agrees(byte, frame, stack, address -> Runs, (address - 1) -> Illegal))
  }
}
