package net.kurobako.gemstone.memory

import net.kurobako.gemstone.PlatformArchitecture
import net.kurobako.gemstone.testing.*

class AddressLayoutSuite extends Suite {
  private def below(a: Long, b: Long): Boolean = java.lang.Long.compareUnsigned(a, b) < 0

  private val TaskSize48: Long = 1L << 48

  /** The kernel's default randomization: 28 bits of 4 KiB pages. */
  private val PieRandomisation: Long = 1L << (28 + 12)

  test("every window is out of the host's reach and no two overlap") {
    for ((name, base, limit) <- AddressLayout.Windows) {
      assert(below(base, limit), name)
      assert(HostAddresses.guestOnly(base) && HostAddresses.guestOnly(limit - 1L), name)
    }
    val sorted = AddressLayout.Windows.sortWith((a, b) => below(a._2, b._2))
    for (List(first, second) <- sorted.sliding(2))
      assert(!below(second._2, first._3), s"${first._1} overlaps ${second._1}")
  }

  test("the reserved range fits the 48-bit AMDGPU descriptor base and holds every window the AMDGPU route addresses") {
    assert(AddressLayout.ReservedLimit <= TaskSize48)
    for (name <- List("Allocation", "Program", "AmdgpuDispatch"))
      for ((_, base, limit) <- AddressLayout.Windows.filter(_._1 == name))
        assert(base >= AddressLayout.ReservedBase && limit <= AddressLayout.ReservedLimit, name)
  }

  test("the Linux aarch64 reserved layout stays below the aarch64 PIE floor") {
    val pieFloor = (2L * TaskSize48) / 3 - PieRandomisation
    assert(AddressLayout.Aarch64Linux48.reservedLimit <= pieFloor)
  }

  test("the Darwin arm64 reserved layout stays inside the 47-bit address space") {
    val DarwinTaskSize: Long = 1L << 47
    assert(AddressLayout.DarwinArm64.reservedLimit <= DarwinTaskSize)
  }

  test("the Windows x86-64 reserved layout stays inside the 47-bit address space and its granularity") {
    val WindowsTaskSize: Long = 1L << 47
    assert(AddressLayout.WindowsX86_64.reservedLimit <= WindowsTaskSize)
    assertEquals(AddressLayout.WindowsX86_64.base % 0x10000L, 0L)
  }

  test("the ppc64le reserved layout stays above the 128 TiB default map window") {
    assert(AddressLayout.Ppc64leLinux.reservedBase >= (128L << 40))
  }

  test("the host selects the layout of its architecture") {
    val expected =
      if (PlatformArchitecture.windows) AddressLayout.WindowsX86_64
      else if (PlatformArchitecture.darwin && PlatformArchitecture.aarch64) AddressLayout.DarwinArm64
      else if (PlatformArchitecture.aarch64) AddressLayout.Aarch64Linux48
      else if (PlatformArchitecture.ppc64le) AddressLayout.Ppc64leLinux
      else AddressLayout.X86_64
    assertEquals(AddressLayout.Host, expected)
    assertEquals(AddressLayout.ReservedBase, expected.reservedBase)
    assertEquals(AddressLayout.ReservedLimit, expected.reservedLimit)
  }

  test("every generated layout is listed and identified by its base") {
    assertEquals(
      AddressLayout.all,
      Vector(
        AddressLayout.X86_64,
        AddressLayout.Aarch64Linux48,
        AddressLayout.DarwinArm64,
        AddressLayout.WindowsX86_64,
        AddressLayout.Ppc64leLinux
      )
    )
    for (layout <- AddressLayout.all) assertEquals(AddressLayout.of(layout.base), Some(layout))
    assertEquals(AddressLayout.of(AddressLayout.X86_64.base ^ 0x1000L), None)
    assertEquals(AddressLayout.of(0L), None)
  }

  test("each layout's windows are disjoint, inside its range or above the host limit") {
    for (layout <- AddressLayout.all) {
      for ((name, base, limit) <- layout.windows) {
        assert(below(base, limit), s"${layout.base}: $name")
        val reserved = java.lang.Long.compareUnsigned(base, layout.reservedBase) >= 0 &&
          java.lang.Long.compareUnsigned(limit, layout.reservedLimit) <= 0
        val high = java.lang.Long.compareUnsigned(base, AddressLayout.HostUserLimit) >= 0
        assert(reserved || high, s"${layout.base}: $name")
      }
      val sorted = layout.windows.sortWith((a, b) => below(a._2, b._2))
      for (List(first, second) <- sorted.sliding(2))
        assert(!below(second._2, first._3), s"${layout.base}: ${first._1} overlaps ${second._1}")
    }
  }
}
