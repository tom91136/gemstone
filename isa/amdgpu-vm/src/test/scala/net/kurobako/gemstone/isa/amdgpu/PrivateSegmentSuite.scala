package net.kurobako.gemstone.isa.amdgpu

import net.kurobako.gemstone.memory.AddressLayout
import net.kurobako.gemstone.semantics.prelude.*
import net.kurobako.gemstone.testing.*

class PrivateSegmentSuite extends Suite {

  private val gfx803  = ResourceGeneration.GFX8
  private val gfx906  = ResourceGeneration.GFX9
  private val gfx1100 = ResourceGeneration.GFX11

  test("a negative private offset names the dword rows before the wave") {
    assertEquals(PrivateSegment.placed(64, lane = 1L, offset = -8L), -508L)
    assertEquals(PrivateSegment.placed(64, lane = 2L, offset = -16L), -1016L)
    // the last dword row of wave 0 and the second row before wave 1 are the same bytes
    assertEquals(
      PrivateSegment.placed(64, lane = 0L, offset = 4088L),
      4096L * 64 - 512L
    )
  }

  test("each wave size interleaves a lane's dwords across its wave") {
    // wave64: dword n of lane l is at n * 64 * 4 + l * 4
    assertEquals(PrivateSegment.placed(64, lane = 3L, offset = 20L), 1292L)
    // wave32: dword n of lane l is at n * 32 * 4 + l * 4
    assertEquals(PrivateSegment.placed(32, lane = 3L, offset = 20L), 652L)
    assertEquals(PrivateSegment.placed(32, lane = 31L, offset = 4L), 252L)
  }

  test("each family rounds a lane's segment and names its wave's index stride") {
    // ROCr aligns each lane to 16 bytes before GFX11 and 4 from GFX11 on
    assertEquals(PrivateSegment.laneBytes(gfx803, privateSegmentSize = 4104), 4112)
    assertEquals(PrivateSegment.laneBytes(gfx906, privateSegmentSize = 4104), 4112)
    assertEquals(PrivateSegment.laneBytes(gfx1100, privateSegmentSize = 4106), 4108)
    assertEquals(
      (PrivateSegment.descriptor(AddressLayout.Host, Target("gfx803").isa, ringBytes = 263168, waveSize = 64)(3) >>>
        21) & 3L,
      3L
    )
    assertEquals(
      (PrivateSegment.descriptor(AddressLayout.Host, Target("gfx1100").isa, ringBytes = 131584, waveSize = 32)(3) >>>
        21) & 3L,
      2L
    )
  }

  test("a wave slot holds its lanes' bytes interleaved dword by dword") {
    val waveBytes = PrivateSegment.waveBytes(gfx803, privateSegmentSize = 128, waveSize = 64)
    assertEquals(waveBytes, 64 * 4096)
    val ringBytes  = waveBytes * 2
    val waveOffset = waveBytes
    assertEquals(
      waveOffset + PrivateSegment.placed(64, lane = 0L, offset = -8L),
      PrivateSegment.placed(64, lane = 0L, offset = 4088L)
    )
    assert(waveOffset + PrivateSegment.placed(64, lane = 0L, offset = -8L) < ringBytes)
  }

  test("the wavefront offset SGPR exists only before architected flat scratch") {
    assert(PrivateSegment.wavefrontOffset(Target("gfx803").isa))
    assert(PrivateSegment.wavefrontOffset(Target("gfx906").isa))
    assert(PrivateSegment.wavefrontOffset(Target("gfx1030").isa))
    assert(!PrivateSegment.wavefrontOffset(Target("gfx942").isa))
    assert(!PrivateSegment.wavefrontOffset(Target("gfx950").isa))
    assert(!PrivateSegment.wavefrontOffset(Target("gfx1100").isa))
  }

  test("the scratch window covers every representable ring") {
    assert(AddressLayout.Host.amdgpuScratch + Int.MaxValue.toLong <= AddressLayout.Host.amdgpuScratchLimit)
  }

  test("a session's private window is its layout's, not the host's") {
    val foreign = AddressLayout.all.find(_.base != AddressLayout.Host.base).get
    val segment = PrivateSegment(foreign)
    assertEquals(segment.base, foreign.amdgpuScratch)
    assertEquals(segment.limit, foreign.amdgpuScratchLimit)
    assert(segment.isPrivate(foreign.amdgpuScratch))
    assert(segment.isPrivate(foreign.amdgpuScratchLimit - 1L))
    assert(!segment.isPrivate(foreign.amdgpuScratchLimit))
    assert(!segment.isPrivate(AddressLayout.Host.amdgpuScratch))
    val descriptor = segment.descriptor(Target("gfx803").isa, ringBytes = 64 * 4096, waveSize = 64)
    assertEquals(descriptor(0), foreign.amdgpuScratch & 0xffffffffL)
    assertEquals(descriptor(1), (foreign.amdgpuScratch >>> 32) | 0x80000000L)
  }

  test("a descriptor in the scratch window names the private segment") {
    def selected(base: Long): Long =
      toRaw[UInt[32]](
        PrivateSegment.select(
          fromRaw[UInt[64]](base),
          global = fromRaw[UInt[32]](1L),
          scratch = fromRaw[UInt[32]](2L)
        )
      )
    assertEquals(selected(0L), 2L)
    assertEquals(selected(AddressLayout.Host.amdgpuScratch), 2L)
    assertEquals(selected(AddressLayout.Host.amdgpuScratch + 0x100000L), 2L)
    assertEquals(selected(AddressLayout.AmdgpuScratchLimit - 1L), 2L)
    assertEquals(selected(AddressLayout.AmdgpuScratchLimit), 1L)
    assertEquals(selected(AddressLayout.Host.amdgpuScratch - 1L), 1L)
    assertEquals(selected(0x40000000L), 1L)
  }

  test("the descriptor names the ring and each access is checked against its records") {
    val descriptor =
      PrivateSegment.descriptor(AddressLayout.Host, Target("gfx803").isa, ringBytes = 64 * 4096, waveSize = 64)
    assertEquals(descriptor(0), AddressLayout.Host.amdgpuScratch & 0xffffffffL)
    assertEquals(descriptor(1), (AddressLayout.Host.amdgpuScratch >>> 32) | 0x80000000L)
    assertEquals(descriptor(2), 64L * 4096L)
    // ADD_TID, ELEMENT_SIZE 1 and INDEX_STRIDE 3 (64 elements)
    assert((descriptor(3) & (1L << 23)) != 0L)
    assertEquals((descriptor(3) >>> 21) & 3L, 3L)
    assertEquals(PrivateSegment.inRange(descriptor(2), offset = -8L, bytes = 4, component = 4), 4)
    assertEquals(PrivateSegment.inRange(descriptor(2), offset = 64L * 4096L - 2L, bytes = 4, component = 4), 0)
    assertEquals(PrivateSegment.inRange(word2 = 0L, offset = 0L, bytes = 4, component = 4), 0)
  }
}
