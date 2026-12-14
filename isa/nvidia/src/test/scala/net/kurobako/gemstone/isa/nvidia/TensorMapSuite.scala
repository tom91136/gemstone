package net.kurobako.gemstone.isa.nvidia

import TensorMap.Element.*
import TensorMap.Reduction.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.isa.nvidia.fixtures.TensorMaps
import net.kurobako.gemstone.testing.*

/** Tensor reductions on bfloat16 elements. The PTX ISA leaves the NaN of a `.min` or `.max` between two NaNs open. */
class TensorMapSuite extends Suite {
  private val one      = 0x3f80L
  private val negative = 0xbf80L
  private val quiet    = 0x7fc1L
  private val signal   = 0xff81L

  private def nan(bits: Option[Long]): Boolean =
    bits.exists(value => (value & 0x7f80L) == 0x7f80L && (value & 0x7fL) != 0L)

  test("a tile copy reads the 64-byte descriptor and not the next descriptor's words") {
    val first  = TensorMaps.tiled(0x1000L, F16, Vec(256L, 512L), Vec(1024L), Vec(64, 64))
    val second = TensorMaps.tiled(0x2000L, F16, Vec(8L, 8L), Vec(16L), Vec(8, 8))
    val bytes  = first.clone()
    Array.copy(second, 0, bytes, 64, 64)
    val tile = TensorMap.decode(bytes, im2col = false).toOption.get
    assertEquals(
      (tile.address, tile.rank.raw, tile.dimensions, tile.box),
      (0x1000L, 2, Vec(256L, 512L), Vec(64, 64))
    )
    assert(TensorMap.decode(bytes).isLeft, "an im2col copy reads the driver fields past the descriptor")
  }

  test("bf16 minimum and maximum keep the number against a NaN, either side") {
    assertEquals(Minimum(BF16, quiet, one), Some(one))
    assertEquals(Minimum(BF16, one, signal), Some(one))
    assertEquals(Maximum(BF16, signal, negative), Some(negative))
    assertEquals(Maximum(BF16, negative, quiet), Some(negative))
  }

  test("bf16 minimum and maximum order -0 below +0") {
    assertEquals(Minimum(BF16, old = 0x0000L, operand = 0x8000L), Some(0x8000L))
    assertEquals(Maximum(BF16, old = 0x8000L, operand = 0x0000L), Some(0x0000L))
    assertEquals(Minimum(BF16, one, negative), Some(negative))
  }

  test("bf16 minimum and maximum of two NaNs are a NaN") {
    assert(nan(Minimum(BF16, quiet, signal)))
    assert(nan(Maximum(BF16, signal, quiet)))
  }
}
