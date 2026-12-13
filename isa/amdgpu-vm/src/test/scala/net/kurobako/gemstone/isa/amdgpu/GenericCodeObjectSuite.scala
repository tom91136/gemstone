package net.kurobako.gemstone.isa.amdgpu

import net.kurobako.gemstone.*
import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchGeometry.*

class GenericCodeObjectSuite extends Suite {
  private val families = Vector(
    "gfx9-generic"    -> "gfx900",
    "gfx9-4-generic"  -> "gfx950",
    "gfx10-1-generic" -> "gfx1010",
    "gfx10-3-generic" -> "gfx1036",
    "gfx11-generic"   -> "gfx1150",
    "gfx11-7-generic" -> "gfx1170",
    "gfx12-generic"   -> "gfx1200"
  )

  private def resource(name: String): Vec[Byte] = {
    val absolute = s"/net/kurobako/gemstone/isa/amdgpu/$name"
    Option(getClass.getResourceAsStream(absolute)).fold(fail(s"missing resource $absolute from ${getClass.getName}"))(
      stream =>
        try Vec.unsafeWrapArray(stream.readAllBytes())
        finally stream.close()
    )
  }
  private def codeObject(name: String): CodeObject = CodeObject.decode(resource(name)).value

  private def target(name: String): Target = name.refine[Target].fold(error => fail(error.raw), identity)

  private def run(codeObject: CodeObject): Int = {
    val memory = ArrayMemory()
    val region = memory.allocate(256L)
    memory.write(region, 0L, LittleEndian.toVec(41L, 4)).value
    val device = Device(BackendRegistry(Vec(AMDGPUBackend())), memory)
    device.load(ProgramFormat.HSACodeObject, codeObject.image).flatMap { program =>
      try
        device.launch(
          program,
          KernelTask.validated(
            "add1",
            Dimensions(1, 1, 1),
            Dimensions.One,
            Vec(KernelTask.Argument.Memory(region, 0L))
          ).value
        )
      finally program.close()
    }.fold(fault => fail(fault.message.raw), _ => LittleEndian.decodeInt32(memory.read(region, 0L, 4).value.toArray, 0))
  }

  test("a real code object of each generic family loads as its family target") {
    families.foreach { (generic, _) =>
      val indexed = ELF.index(resource(s"generic/$generic.hsaco")).value
      assertEquals(indexed.target.generic.map(_.raw), Some(generic))
      assert(indexed.kernelNames.map(_.raw).contains("add1"))
    }
  }

  test("a generic code object executes as its member does") {
    families.foreach { (generic, member) =>
      assertEquals(run(codeObject(s"generic/$generic.hsaco")), 42)
      assertEquals(run(codeObject(s"generic/member-$member.hsaco")), 42)
    }
  }

  test("a generic target names only its own family") {
    families.foreach { (generic, member) =>
      val family = target(generic)
      assert(family.compatible(target(member)))
      families.map(_._1).filter(_ != generic).foreach(other => assert(!family.compatible(target(other))))
    }
  }
}
