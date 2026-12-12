package net.kurobako.gemstone.codegen

import generator.*
import java.nio.file.Files
import net.kurobako.gemstone.testing.*

class GenerateAddressLayoutSuite extends Suite {
  private val TaskSize48: Long = 1L << 48

  /** The lowest address a 48-bit aarch64 kernel can place a PIE at: 2/3 of the task size less generous randomization.
    */
  private val Aarch64PieFloor: Long = (2L * TaskSize48) / 3 - (1L << 33)

  test("every reserved range fits the 48-bit AMDGPU descriptor base") {
    for (reserved <- GenerateAddressLayout.ReservedLayouts)
      assert(reserved.base + GenerateAddressLayout.ReservedSize <= TaskSize48, reserved.name)
  }

  test("the Linux aarch64 reserved range stays below the aarch64 PIE floor") {
    val reserved = GenerateAddressLayout.Aarch64Linux48
    assert(reserved.base + GenerateAddressLayout.ReservedSize <= Aarch64PieFloor, reserved.name)
  }

  test("x86-64 keeps its reserved range above 4-level user space") {
    assertEquals(GenerateAddressLayout.X86_64.base, 1L << 47)
  }

  test("generation is stable and checks every output for drift without rewriting") {
    inDirectory { root =>
      GenerateAddressLayout.generate(root, check = false)
      GenerateAddressLayout.generate(root, check = true)
      val scala  = root.resolve(GenerateAddressLayout.ScalaPath)
      val native = root.resolve(GenerateAddressLayout.NativePath)
      assert(Files.readString(scala).contains("val Aarch64Linux48: ReservedLayout = ReservedLayout(0x100000000000L)"))
      assert(Files.readString(native).contains("#if defined(__aarch64__) || defined(_M_ARM64)"))
      for (path <- List(scala, native)) {
        val original = Files.readString(path)
        val _        = Files.writeString(path, original + "stale\n")
        intercept[IllegalArgumentException](GenerateAddressLayout.generate(root, check = true))
        val _ = Files.writeString(path, original)
      }
    }
  }
}
