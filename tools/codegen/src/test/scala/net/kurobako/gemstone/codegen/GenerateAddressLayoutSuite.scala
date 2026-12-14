package net.kurobako.gemstone.codegen

import generator.*
import java.nio.file.Files
import net.kurobako.gemstone.testing.*

class GenerateAddressLayoutSuite extends Suite {
  private val TaskSize48: Long = 1L << 48

  /** The kernel's default randomization: 28 bits of 4 KiB pages. */
  private val PieRandomisation: Long = 1L << (28 + 12)

  /** The lowest address a 48-bit aarch64 kernel can place a PIE at by default. */
  private val Aarch64PieFloor: Long = (2L * TaskSize48) / 3 - PieRandomisation

  test("every reserved range fits the 48-bit AMDGPU descriptor base") {
    for (reserved <- GenerateAddressLayout.ReservedLayouts)
      assert(reserved.base + GenerateAddressLayout.ReservedSize <= TaskSize48, reserved.name)
  }

  test("the Darwin arm64 reserved range stays inside the 47-bit address space") {
    val DarwinTaskSize: Long = 1L << 47
    val candidates           = GenerateAddressLayout.ReservedLayouts.filter(_.name.startsWith("Darwin"))
    assertEquals(candidates.size, 1)
    val darwin = candidates.head
    assert(darwin.base + GenerateAddressLayout.ReservedSize <= DarwinTaskSize, darwin.name)
  }

  test("the Windows x86-64 reserved range stays inside the 47-bit address space and its 64 KiB granularity") {
    val WindowsTaskSize: Long = 1L << 47
    val reserved              = GenerateAddressLayout.WindowsX86_64
    assert(reserved.base + GenerateAddressLayout.ReservedSize <= WindowsTaskSize, reserved.name)
    assertEquals(reserved.base % 0x10000L, 0L)
  }

  test("every reserved range has a distinct base") {
    assertEquals(
      GenerateAddressLayout.ReservedLayouts.map(_.base).distinct.size,
      GenerateAddressLayout.ReservedLayouts.size
    )
  }

  test("the Linux aarch64 reserved range stays below the aarch64 PIE floor") {
    val reserved = GenerateAddressLayout.Aarch64Linux48
    assert(reserved.base + GenerateAddressLayout.ReservedSize <= Aarch64PieFloor, reserved.name)
  }

  test("x86-64 keeps its reserved range above 4-level user space") {
    assertEquals(GenerateAddressLayout.X86_64.base, 1L << 47)
  }

  test("the ppc64le reserved range stays above the 128 TiB default map window") {
    val reserved = GenerateAddressLayout.Ppc64leLinux
    assert(reserved.base >= (128L << 40), reserved.name)
    assert(reserved.base + GenerateAddressLayout.ReservedSize <= TaskSize48, reserved.name)
  }

  test("generation is stable and checks every output for drift without rewriting") {
    inDirectory { root =>
      GenerateAddressLayout.generate(root, check = false)
      GenerateAddressLayout.generate(root, check = true)
      val scala  = root.resolve(GenerateAddressLayout.ScalaPath)
      val native = root.resolve(GenerateAddressLayout.NativePath)
      assert(Files.readString(scala).contains("val Aarch64Linux48: ReservedLayout = ReservedLayout(0x210000000000L)"))
      assert(Files.readString(scala).contains("val DarwinArm64: ReservedLayout = ReservedLayout(0x200000000000L)"))
      assert(Files.readString(scala).contains("val Host: ReservedLayout"))
      assert(Files.readString(
        scala
      ).contains(
        "val all: Vector[ReservedLayout] = Vector(X86_64, Aarch64Linux48, DarwinArm64, WindowsX86_64, Ppc64leLinux)"
      ))
      assert(Files.readString(scala).contains("def of(base: Long): Option[ReservedLayout] = all.find(_.base == base)"))
      assert(Files.readString(scala).contains("val Windows: List[(String, Long, Long)] = Host.windows"))
      assert(
        Files.readString(native)
          .contains("#if defined(__APPLE__) && (defined(__aarch64__) || defined(__arm64__) || defined(_M_ARM64))")
      )
      assert(Files.readString(native).contains("#elif defined(__aarch64__) || defined(_M_ARM64)"))
      assert(
        Files.readString(native).contains("#elif defined(__powerpc64__) && __BYTE_ORDER__ == __ORDER_LITTLE_ENDIAN__")
      )
      for (path <- List(scala, native)) {
        val original = Files.readString(path)
        val _        = Files.writeString(path, original + "stale\n")
        intercept[IllegalArgumentException](GenerateAddressLayout.generate(root, check = true))
        val _ = Files.writeString(path, original)
      }
    }
  }
}
