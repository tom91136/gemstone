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

  test("the host selects the layout of its architecture") {
    val expected =
      if (PlatformArchitecture.darwin && PlatformArchitecture.aarch64) AddressLayout.DarwinArm64
      else if (PlatformArchitecture.aarch64) AddressLayout.Aarch64Linux48
      else AddressLayout.X86_64
    assertEquals(AddressLayout.ReservedBase, expected.reservedBase)
    assertEquals(AddressLayout.ReservedLimit, expected.reservedLimit)
  }
}
