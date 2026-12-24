package net.kurobako.gemstone.isa.amdgpu

import CodeKernels.*
import EncodingConstants.*
import IntegerSemantics.*
import VMIR.*
import fixtures.*
import laneRuns.*
import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.semantics.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*

class AMDGPUMemorySuite extends Suite {
  // Machine bytes are fixed ISA fixtures: deriving them from our encoder would hide decoder errors.

  for (
    (name, target, bytes, expected) <- Seq[(String, Target, Vec[Int], Instruction)](
      // ROCm's atomic probe emits buffer_inv sc0 sc1 and buffer_wbl2 sc0 sc1.
      (
        "cache invalidation with scope flags",
        Target("gfx942"),
        Vec(0, 0xc0, 0xa4, 0xe0, 0, 0, 0, 0),
        Instruction.CacheInvalidate(MemoryOrder.acquire(MemoryScope.System))
      ),
      ("cache writeback with scope flags", Target("gfx942"), Vec(0, 0xc0, 0xa0, 0xe0, 0, 0, 0, 0), Instruction.Wait),
      // llvm-mc buffer_inv sc1, buffer_inv sc0, buffer_gl0_inv, buffer_gl1_inv.
      (
        "an invalidate with the device scope flag",
        Target("gfx942"),
        Vec(0, 0x80, 0xa4, 0xe0, 0, 0, 0, 0),
        Instruction.CacheInvalidate(MemoryOrder.acquire(MemoryScope.Device))
      ),
      (
        "an invalidate with the workgroup scope flag",
        Target("gfx942"),
        Vec(0, 0x40, 0xa4, 0xe0, 0, 0, 0, 0),
        Instruction.CacheInvalidate(MemoryOrder.acquire(MemoryScope.Workgroup))
      ),
      (
        "a GL0 invalidate",
        Target("gfx1030"),
        Vec(0, 0, 0xc4, 0xe1, 0, 0, 0, 0),
        Instruction.CacheInvalidate(MemoryOrder.acquire(MemoryScope.Workgroup))
      ),
      (
        "a GL1 invalidate",
        Target("gfx1030"),
        Vec(0, 0, 0xc8, 0xe1, 0, 0, 0, 0),
        Instruction.CacheInvalidate(MemoryOrder.acquire(MemoryScope.Device))
      ),
      // llvm-mc global_inv scope:SCOPE_SE and global_inv scope:SCOPE_DEV.
      (
        "a global invalidate at shader engine scope",
        Target("gfx1200"),
        Vec(0x7c, 0xc0, 0x0a, 0xee, 0, 0, 0x04, 0, 0, 0, 0, 0),
        Instruction.CacheInvalidate(MemoryOrder.acquire(MemoryScope.Workgroup))
      ),
      (
        "a global invalidate at device scope",
        Target("gfx1200"),
        Vec(0x7c, 0xc0, 0x0a, 0xee, 0, 0, 0x08, 0, 0, 0, 0, 0),
        Instruction.CacheInvalidate(MemoryOrder.acquire(MemoryScope.Device))
      ),
      // llvm-mc global_store_dword v[2:3], v1, off on gfx906, which has no scope bits in a store.
      (
        "a global store of a target with no scope bits",
        Target("gfx906"),
        Vec(0x00, 0x80, 0x70, 0xdc, 0x02, 0x01, 0x7f, 0x00),
        Instruction.Store(
          1,
          MemoryAddress.Global(2, None, 0),
          4,
          false,
          order = MemoryOrder.relaxed(MemoryScope.Device)
        )
      ),
      // llvm-mc global_store_dword v[2:3], v1, off sc1 and sc0 on gfx942.
      (
        "a global store with the device scope flag",
        Target("gfx942"),
        Vec(0x00, 0x80, 0x70, 0xde, 0x02, 0x01, 0x7f, 0x00),
        Instruction.Store(1, MemoryAddress.Global(2, None, 0), 4, false, order = MemoryOrder.strong(MemoryScope.Device))
      ),
      (
        "a global store with the workgroup scope flag",
        Target("gfx942"),
        Vec(0x00, 0x80, 0x71, 0xdc, 0x02, 0x01, 0x7f, 0x00),
        Instruction.Store(
          1,
          MemoryAddress.Global(2, None, 0),
          4,
          false,
          order = MemoryOrder.strong(MemoryScope.Workgroup)
        )
      ),
      // llvm-mc global_load_dword v4, v[2:3], off sc1 and sc0 on gfx942.
      (
        "a global load with the device scope flag",
        Target("gfx942"),
        Vec(0x00, 0x80, 0x50, 0xde, 0x02, 0x00, 0x7f, 0x04),
        Instruction.Load(
          4,
          MemoryAddress.Global(2, None, 0),
          4,
          false,
          LoadPlacement.Full,
          order = MemoryOrder.strong(MemoryScope.Device)
        )
      ),
      (
        "a global load with the workgroup scope flag",
        Target("gfx942"),
        Vec(0x00, 0x80, 0x51, 0xdc, 0x02, 0x00, 0x7f, 0x04),
        Instruction.Load(
          4,
          MemoryAddress.Global(2, None, 0),
          4,
          false,
          LoadPlacement.Full,
          order = MemoryOrder.strong(MemoryScope.Workgroup)
        )
      ),
      // llvm-mc global_store_b32 v[2:3], v1, off and the same with scope:SCOPE_DEV on gfx1200.
      (
        "a global store with no scope at the wide encoding",
        Target("gfx1200"),
        Vec(0x7c, 0x80, 0x06, 0xee, 0x00, 0x00, 0x80, 0x00, 0x02, 0x00, 0x00, 0x00),
        Instruction.Store(1, MemoryAddress.Global(2, None, 0), 4, false)
      ),
      (
        "a global store with device scope at the wide encoding",
        Target("gfx1200"),
        Vec(0x7c, 0x80, 0x06, 0xee, 0x00, 0x00, 0x88, 0x00, 0x02, 0x00, 0x00, 0x00),
        Instruction.Store(1, MemoryAddress.Global(2, None, 0), 4, false, order = MemoryOrder.strong(MemoryScope.Device))
      ),
      (
        "MUBUF byte store",
        Target("gfx1030"),
        Vec(0x07, 0x00, 0x60, 0xe0, 0x00, 0x02, 0x00, 0x80),
        Instruction.Store(
          2,
          MemoryAddress.Buffer(None, 0, None, 7),
          1,
          false,
          order = MemoryOrder.relaxed(MemoryScope.Device)
        )
      ),
      (
        "MUBUF coherent load",
        Target("gfx1100"),
        Vec(0x0c, 0x70, 0x50, 0xe0, 1, 7, 0x45, 3),
        Instruction.Load(
          7,
          MemoryAddress.Buffer(Some(1), 20, Some(3), 12),
          4,
          false,
          LoadPlacement.Full,
          order = MemoryOrder.strong(MemoryScope.Device)
        )
      ),
      (
        "MUBUF plain load",
        Target("gfx1100"),
        Vec(0x0c, 0x00, 0x50, 0xe0, 1, 7, 0x45, 3),
        Instruction.Load(7, MemoryAddress.Buffer(Some(1), 20, Some(3), 12), 4, false, LoadPlacement.Full)
      ),
      (
        "MUBUF unsigned byte load",
        Target("gfx1030"),
        Vec(0x07, 0x00, 0x20, 0xe0, 0x00, 0x02, 0x00, 0x80),
        Instruction.Load(2, MemoryAddress.Buffer(None, 0, None, 7), 1, false, LoadPlacement.Full)
      ),
      (
        "MUBUF offen load",
        Target("gfx900"),
        Vec(0x00, 0x10, 0x50, 0xe0, 0x01, 0x07, 0x00, 0x80),
        Instruction.Load(7, MemoryAddress.Buffer(Some(1), 0, None, 0), 4, false, LoadPlacement.Full)
      ),
      (
        "MUBUF load with a scalar resource descriptor",
        Target("gfx900"),
        Vec(0x00, 0x10, 0x50, 0xe0, 0x12, 0x13, 0x05, 0x80),
        Instruction.Load(19, MemoryAddress.Buffer(Some(18), 20, None, 0), 4, false, LoadPlacement.Full)
      ),
      (
        "MUBUF short D16 low half",
        Target("gfx900"),
        Vec(0x10, 0x10, 0x90, 0xe0, 0x03, 0x07, 0x05, 0x80),
        Instruction.Load(7, MemoryAddress.Buffer(Some(3), 20, None, 16), 2, false, LoadPlacement.Low)
      ),
      (
        "MUBUF short D16 high half",
        Target("gfx900"),
        Vec(0x10, 0x10, 0x94, 0xe0, 0x03, 0x07, 0x05, 0x80),
        Instruction.Load(7, MemoryAddress.Buffer(Some(3), 20, None, 16), 2, false, LoadPlacement.High)
      ),
      (
        "DS load with an offset above the opcode bits",
        Target("gfx900"),
        Vec(0x00, 0x90, 0x6c, 0xd8, 0x00, 0x00, 0x00, 0x00),
        Instruction.Load(0, MemoryAddress.Local(0, 36864), 4, false, LoadPlacement.Full)
      ),
      (
        "DS store with the full 16-bit offset",
        Target("gfx900"),
        Vec(0xff, 0xff, 0xbe, 0xd9, 0x00, 0x01, 0x00, 0x00),
        Instruction.Store(1, MemoryAddress.Local(0, 65535), 16, false)
      ),
      // LLVM: scratch_load_dword v0, v1, off and scratch_load_dword v0, off, s2. A scalar address replaces the
      // vector one (CDNA3 ISA 10.1, SADDR).
      (
        "scratch load from a vector address",
        Target("gfx900"),
        Vec(0x00, 0x40, 0x50, 0xdc, 0x01, 0x00, 0x7f, 0x00),
        Instruction.Load(0, MemoryAddress.Scratch(Some(1), None, 0), 4, false, LoadPlacement.Full)
      ),
      (
        "scratch load from a scalar address",
        Target("gfx900"),
        Vec(0x00, 0x40, 0x50, 0xdc, 0x00, 0x00, 0x02, 0x00),
        Instruction.Load(0, MemoryAddress.Scratch(None, Some(2), 0), 4, false, LoadPlacement.Full)
      ),
      (
        "scratch load from a vector address",
        Target("gfx1030"),
        Vec(0x00, 0x40, 0x30, 0xdc, 0x01, 0x00, 0x7d, 0x00),
        Instruction.Load(0, MemoryAddress.Scratch(Some(1), None, 0), 4, false, LoadPlacement.Full)
      ),
      (
        "scratch load from a scalar address",
        Target("gfx1030"),
        Vec(0x00, 0x40, 0x30, 0xdc, 0x00, 0x00, 0x02, 0x00),
        Instruction.Load(0, MemoryAddress.Scratch(None, Some(2), 0), 4, false, LoadPlacement.Full)
      ),
      // llvm-mc -mcpu=gfx90a; Tensile's gfx90a DGEMM (Cijk_Alik_Bjlk_DB_MT64x16x8_MI16x16x4x1, rocBLAS 7.1.1) zeroes
      // its accumulators with ds_read_b32 a0, v29 through a15 from an address past the LDS
      (
        "DS read into an accumulator register",
        Target("gfx90a"),
        Vec(0x00, 0x00, 0x6c, 0xda, 0x1d, 0x00, 0x00, 0x0e),
        Instruction.Load(14, MemoryAddress.Local(29, 0), 4, false, LoadPlacement.Full, RegisterBank.Accumulator)
      ),
      (
        "DS write from accumulator registers",
        Target("gfx90a"),
        Vec(0x00, 0x00, 0x9a, 0xda, 0x01, 0x02, 0x00, 0x00),
        Instruction.Store(2, MemoryAddress.Local(1, 0), 8, false, RegisterBank.Accumulator)
      ),
      (
        "DS permute",
        Target("gfx1036"),
        Vec(0x00, 0x00, 0xc8, 0xda, 0x01, 0x02, 0x00, 0x05),
        Instruction.DSPermute(5, 1, 2, 0, halves = true)
      )
    )
  ) test(s"$target decodes $name") {
    assertEquals(VMCompiler.decodeInstruction(bytes.map(_.toByte), target), Right(expected))
  }

  for (
    (name, bytes) <- Seq(
      "MUBUF cache invalidation" -> Vec(0x00, 0x00, 0xfc, 0xe0, 0x00, 0x00, 0x00, 0x00),
      "stride-64 DS pairs"       -> Vec(0x00, 0x14, 0x1e, 0xd8, 0x05, 0x02, 0x01, 0x00),
      "DS bpermute"              -> Vec(0x00, 0x00, 0x7e, 0xd8, 0x04, 0x05, 0x00, 0x06)
    )
  ) test(s"gfx900 accepts $name") {
    assert(VMCompiler.decodeInstruction(bytes.map(_.toByte), Target("gfx900")).isRight)
  }

  test("DS lane permutes select lanes from byte addresses") {
    def source(address: Long, offset: Long): Long      = Execute.addressedLane(address, offset, 64L)
    def destination(address: Long, offset: Long): Long = Execute.addressedLane(address, offset, 32L)
    assertEquals(source(address = 0L, offset = 0L), 0L)
    assertEquals(source(4L * 37L, 0L), 37L)
    assertEquals(source(4L * 69L, 0L), 5L)
    assertEquals(source(address = 0L, offset = 124L), 31L)
    assertEquals(source(4L * 37L, 124L), 4L)
    assertEquals(destination(address = 0L, offset = 0L), 0L)
    assertEquals(destination(4L * 29L, 0L), 29L)
    assertEquals(destination(address = 0L, offset = 124L), 31L)
    assertEquals(destination(4L * 37L, 124L), 4L)
  }

  test("DS_PERMUTE_B32 zeroes active lanes that receive no source and leaves inactive lanes alone") {
    val target = Target("gfx1036")
    val code   = Vec(0x00, 0x00, 0xc8, 0xda, 0x02, 0x03, 0x00, 0x05)
    val inputs = Vec.tabulate(32)(lane =>
      if (lane < 8) Vec(4L * (lane + 8), 1000L + lane, 0L, 0xdeadL)
      else if (lane == 8) Vec(80L, 1008L, 0L, 0xdeadL)
      else Vec(0L, 0L, 0L, 0xdeadL)
    )
    assertEquals(
      laneResults(target, inputs, program(target, octets(code*)), 5, exec = 0xffffL).take(32),
      Vec.tabulate(32)(lane => if (lane < 8) 0L else if (lane < 16) 1000L + lane - 8 else 0xdeadL)
    )
  }

  test("DS addresses are 32-bit byte offsets into the LDS") {
    assertEquals(VMInterpreter.ldsOffset(0x00000018L), 0x18L)
    assertEquals(VMInterpreter.ldsOffset(0x00010018L), 0x10018L)
    assertEquals(VMInterpreter.ldsOffset(0x100000018L), 0x18L)
  }

  // CDNA3 ISA 3.6.1: an LDS address at or past the allocation reads zero and drops writes. Tensile's gfx942 DGEMM
  // (Cijk_Ailk_Bljk_DB_MT64x32x16_MI16x16x4x1, rocBLAS 7.1.1) zeroes its accumulators so: s_mov_b32 m0, 0x1400;
  // v_mov_b32_e32 v62, 0xf00000; ds_read_b64 v[14:15], v62
  test("gfx942 LDS reads past the allocation return zero") {
    // ds_write_b64 v1, v[2:3] then the Tensile sequence, from llvm-objdump --mcpu=gfx942
    val code = octets(0x00, 0x00, 0x9a, 0xd8, 0x01, 0x02, 0x00, 0x00) ++
      octets(0xff, 0x00, 0xfc, 0xbe, 0x00, 0x14, 0x00, 0x00) ++
      octets(0xff, 0x02, 0x7c, 0x7e, 0x00, 0x00, 0xf0, 0x00) ++
      octets(0x00, 0x00, 0xec, 0xd8, 0x3e, 0x00, 0x00, 0x0e)
    val lanes = Vec(Vec(0L, 0x3ff00000L))
    Vec(14, 15).foreach(result =>
      assertEquals(
        laneResults(
          Target("gfx942"),
          lanes,
          program(Target("gfx942"), code),
          result.unsafe[VectorRegisterIndex],
          groupSegmentSize = 0x1400
        ),
        Vec(0L)
      )
    )
  }

  test("gfx942 LDS writes past the allocation are dropped") {
    // llvm-mc -mcpu=gfx942: ds_write_b32 v1, v2 offset:65532; ds_read_b32 v6, v1 offset:65532; ds_read_b64 v[4:5], v1
    val code = octets(0xfc, 0xff, 0x1a, 0xd8, 0x01, 0x02, 0x00, 0x00) ++
      octets(0xfc, 0xff, 0x6c, 0xd8, 0x01, 0x00, 0x00, 0x06) ++
      octets(0x00, 0x00, 0xec, 0xd8, 0x01, 0x00, 0x00, 0x04)
    assertEquals(
      laneResults(Target("gfx942"), Vec(Vec(7L)), program(Target("gfx942"), code), 6, groupSegmentSize = 64),
      Vec(0L)
    )
  }

  // with SRAM ECC (CDNA3 ISA 9.1.6; gfx906 as measured on a Radeon VII) a 16-bit load writes the whole VGPR, the other
  // half zero. LLVM relies on it only for sramecc+; Tensile's kernels for these parts always do, merging a d16 and a
  // d16_hi load with v_or_b32 (Cijk_Ailk_Bljk_HB_MT128x64x8 gfx906 and MT16x16x16 gfx942, rocBLAS 7.1.1).
  private val halves = Vec(0x12345678L, 0xdeadbeefL)

  // llvm-mc: global_load_short_d16 v2, v1, s[6:7] offset:4; global_load_short_d16_hi v3, v1, s[6:7]
  private val gfx9HalfLoads = octets(0x04, 0x80, 0x90, 0xdc, 0x01, 0x00, 0x06, 0x02) ++
    octets(0x00, 0x80, 0x94, 0xdc, 0x01, 0x00, 0x06, 0x03)

  // llvm-mc gfx1250: global_load_d16_b16 v2, v1, s[6:7] offset:4; global_load_d16_hi_b16 v3, v1, s[6:7]
  private val gfx1250HalfLoads = octets(0x06, 0x00, 0x08, 0xee, 0x02, 0x00, 0x00, 0x00, 0x01, 0x04, 0x00, 0x00) ++
    octets(0x06, 0xc0, 0x08, 0xee, 0x03, 0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00)

  for (
    (target, code, low, high) <- Seq(
      (Target("gfx906"), gfx9HalfLoads, 0x0000beefL, 0x56780000L),
      (Target("gfx942"), gfx9HalfLoads, 0x0000beefL, 0x56780000L),
      (Target("gfx1250"), gfx1250HalfLoads, 0x0000beefL, 0x56780000L),
      (Target("gfx900"), gfx9HalfLoads, 0x1234beefL, 0x5678beefL),
      (Target("gfx1030"), gfx9HalfLoads, 0x1234beefL, 0x5678beefL)
    )
  )
    test(s"$target 16-bit global loads ${if (low >>> 16 == 0L) "zero" else "keep"} the other half") {
      assertEquals(laneResults(target, Vec(halves), program(target, code), 2), Vec(low))
      assertEquals(laneResults(target, Vec(halves), program(target, code), 3), Vec(high))
    }

  for (target <- Seq(Target("gfx906"), Target("gfx942"))) {
    test(s"$target 16-bit LDS loads zero the other half") {
      // llvm-mc: ds_write_b64 v1, v[2:3]; ds_read_u16_d16 v2, v1 offset:4; ds_read_u16_d16_hi v3, v1
      val code = octets(0x00, 0x00, 0x9a, 0xd8, 0x01, 0x02, 0x00, 0x00) ++
        octets(0x04, 0x00, 0xb4, 0xd8, 0x01, 0x00, 0x00, 0x02) ++
        octets(0x00, 0x00, 0xb6, 0xd8, 0x01, 0x00, 0x00, 0x03)
      assertEquals(laneResults(target, Vec(halves), program(target, code), 2, groupSegmentSize = 64), Vec(0x0000beefL))
      assertEquals(laneResults(target, Vec(halves), program(target, code), 3, groupSegmentSize = 64), Vec(0x56780000L))
    }

    test(s"$target Tensile merges 16-bit buffer loads of the halves of a dword") {
      // a raw buffer over the lanes' memory in s[12:15], v9 its offset and v17 a stale value, then from the kernel:
      // buffer_load_short_d16 v12, v9, s[12:15], 0 offen; buffer_load_short_d16_hi v17, v9, s[12:15], 0 offen offset:2;
      // v_or_b32_e32 v12, v12, v17
      val code = octets(0x06, 0x01, 0x8c, 0xbe) ++ octets(0xff, 0x00, 0x8e, 0xbe, 0x00, 0x10, 0x00, 0x00) ++
        octets(0xff, 0x00, 0x8f, 0xbe, 0x00, 0x00, 0x02, 0x00) ++ octets(0x01, 0x03, 0x12, 0x7e) ++
        octets(0x03, 0x03, 0x22, 0x7e) ++ octets(0x00, 0x10, 0x90, 0xe0, 0x09, 0x0c, 0x03, 0x80) ++
        octets(0x02, 0x10, 0x94, 0xe0, 0x09, 0x11, 0x03, 0x80) ++ octets(0x0c, 0x23, 0x18, 0x28)
      assertEquals(laneResults(target, Vec(Vec(0x3c00bc00L, 0xdeadbeefL)), program(target, code), 12), Vec(0x3c00bc00L))
    }
  }

  // Tensile's gfx942 SGEMM (Cijk_Ailk_Bjlk_SB_MT32x64x32_MI16x16x4x1, rocBLAS 7.1.1 XPU) reaches the columns of a
  // global read through scalar offsets and leaves K's tail to the range check, so columns past K read as zero only when
  // the check counts the scalar offset, which the ISA documents leave out.
  test("gfx942 raw buffers check the scalar offset against NUM_RECORDS") {
    val gfx942 = Target("gfx942")
    // a raw buffer of 8 bytes over the lanes' memory in s[12:15], v9 its offset, then
    // buffer_load_dword v12, v9, s[12:15], s16 offen with a scalar offset of 4 or 8
    def load(scalar: Int): Vec[Long] = laneResults(
      gfx942,
      Vec(Vec(0x11111111L, 0x22222222L, 0x33333333L)),
      program(
        gfx942,
        octets(0x06, 0x01, 0x8c, 0xbe) ++ octets(0x88, 0x00, 0x8e, 0xbe) ++
          octets(0xff, 0x00, 0x8f, 0xbe, 0x00, 0x00, 0x02, 0x00) ++ octets(0x01, 0x03, 0x12, 0x7e) ++
          octets(0x80 + scalar, 0x00, 0x90, 0xbe) ++ octets(0x00, 0x10, 0x50, 0xe0, 0x09, 0x0c, 0x03, 0x10)
      ),
      12
    )
    assertEquals(load(4), Vec(0x22222222L))
    assertEquals(load(8), Vec(0L))
  }

  test("gfx1201 atomic scope comes from SCOPE") {
    val cases = Seq(
      ("global", Vec(0x04, 0x40, 0x0d, 0xee, 0x00, 0x00, 0x80, 0x00, 0x03, 0x00, 0x00, 0x00), MemoryScope.Workgroup),
      ("global", Vec(0x04, 0x40, 0x0d, 0xee, 0x00, 0x00, 0x84, 0x00, 0x03, 0x00, 0x00, 0x00), MemoryScope.Workgroup),
      ("global", Vec(0x04, 0x40, 0x0d, 0xee, 0x00, 0x00, 0x88, 0x00, 0x03, 0x00, 0x00, 0x00), MemoryScope.Device),
      ("global", Vec(0x04, 0x40, 0x0d, 0xee, 0x00, 0x00, 0x8c, 0x00, 0x03, 0x00, 0x00, 0x00), MemoryScope.System),
      ("flat", Vec(0x7c, 0x40, 0x0d, 0xec, 0x00, 0x00, 0x00, 0x02, 0x02, 0x00, 0x00, 0x00), MemoryScope.Workgroup),
      ("flat", Vec(0x7c, 0x40, 0x0d, 0xec, 0x00, 0x00, 0x04, 0x02, 0x02, 0x00, 0x00, 0x00), MemoryScope.Workgroup),
      ("flat", Vec(0x7c, 0x40, 0x0d, 0xec, 0x00, 0x00, 0x08, 0x02, 0x02, 0x00, 0x00, 0x00), MemoryScope.Device),
      ("flat", Vec(0x7c, 0x40, 0x0d, 0xec, 0x00, 0x00, 0x0c, 0x02, 0x02, 0x00, 0x00, 0x00), MemoryScope.System),
      ("buffer", Vec(0x7c, 0x40, 0x0d, 0xc4, 0x05, 0x08, 0x80, 0x40, 0x04, 0x00, 0x00, 0x00), MemoryScope.Workgroup),
      ("buffer", Vec(0x7c, 0x40, 0x0d, 0xc4, 0x05, 0x08, 0x84, 0x40, 0x04, 0x00, 0x00, 0x00), MemoryScope.Workgroup),
      ("buffer", Vec(0x7c, 0x40, 0x0d, 0xc4, 0x05, 0x08, 0x88, 0x40, 0x04, 0x00, 0x00, 0x00), MemoryScope.Device),
      ("buffer", Vec(0x7c, 0x40, 0x0d, 0xc4, 0x05, 0x08, 0x8c, 0x40, 0x04, 0x00, 0x00, 0x00), MemoryScope.System)
    )
    for ((form, bytes, expected) <- cases) {
      val decoded = VMCompiler.decodeInstruction(bytes.map(_.toByte), Target("gfx1201"))
      assertEquals(
        decoded.map {
          case atomic: Instruction.Atomic => MemoryOrder.scope(atomic.order)
          case other                      => fail(s"expected a $form atomic, found $other")
        },
        Right(expected),
        form
      )
    }
  }

  test("legacy flat memory uses unsigned offsets through the top encoded bit") {
    // Fixed LLVM MC encodings. GFX9/11 have 12-bit flat offsets; GFX10 has 11-bit offsets.
    for {
      (target, opcode, scalar, offsets) <- Vec(
        (Target("gfx90a"), 0x50, 0x00, Vec(2047, 2048, 4095)),
        (Target("gfx1036"), 0x30, 0x7d, Vec(1023, 1024, 2047)),
        (Target("gfx1100"), 0x50, 0x7c, Vec(2047, 2048, 4095))
      )
      offset <- offsets
    } {
      val bytes = Vec(offset & 255, offset >>> 8, opcode, 0xdc, 0, 0, scalar, 6).map(_.toByte)
      assertEquals(
        VMCompiler.decodeInstruction(bytes, target),
        Right(Instruction.Load(6, MemoryAddress.Flat(0, offset), 4, false, LoadPlacement.Full)),
        clues(target, offset)
      )
    }
    assertEquals(
      VMCompiler.decodeInstruction(Vec(0xff, 0x0f, 0x70, 0xdc, 0, 6, 0, 0).map(_.toByte), Target("gfx90a")),
      Right(Instruction.Store(
        6,
        MemoryAddress.Flat(0, 4095),
        4,
        false,
        order = MemoryOrder.relaxed(MemoryScope.Device)
      ))
    )
    assertEquals(
      VMCompiler.decodeInstruction(Vec(0xff, 0x0f, 0x09, 0xdd, 0, 6, 0, 2).map(_.toByte), Target("gfx90a")),
      Right(Instruction.Atomic(
        AtomicOperation.Add,
        2,
        MemoryAddress.Flat(0, 4095),
        6,
        4,
        true,
        order = MemoryOrder.strong(MemoryScope.Device)
      ))
    )
  }

  test("global scratch and RDNA4 flat offsets retain their signed interpretation") {
    assertEquals(
      VMCompiler.decodeInstruction(Vec(0xff, 0x9f, 0x50, 0xdc, 0, 0, 0x7f, 6).map(_.toByte), Target("gfx90a")),
      Right(Instruction.Load(6, MemoryAddress.Global(0, None, -1), 4, false, LoadPlacement.Full))
    )
    val scratch = VMCompiler.decodeInstruction(
      Vec(0xff, 0x5f, 0x50, 0xdc, 0, 0, 0x7f, 6).map(_.toByte),
      Target("gfx90a")
    )
    assertEquals(
      scratch.map {
        case Instruction.Load(_, MemoryAddress.Scratch(_, _, offset, _), _, _, _, _, _) => offset
        case other => fail(s"expected scratch load, found $other")
      },
      Right(-1)
    )
    assertEquals(
      VMCompiler.decodeInstruction(
        Vec(0x7c, 0, 5, 0xec, 1, 0, 0, 0, 0, 0xc0, 0xff, 0xff).map(_.toByte),
        Target("gfx1200")
      ),
      Right(Instruction.Load(1, MemoryAddress.Flat(0, -64), 4, false, LoadPlacement.Full))
    )
  }

  test("gfx1250 flat takes a null scalar address as 124 and offsets a scalar base by a 32-bit VGPR") {
    val gfx1250 = Target("gfx1250")
    // llvm-mc 22 -mcpu=gfx1250: flat_load_b32 v0, v[2:3]; flat_load_b32 v0, v2, s[0:1] offset:-16
    assertEquals(
      VMCompiler.decodeInstruction(octets(0x7c, 0, 5, 0xec, 0, 0, 0, 0, 2, 0, 0, 0), gfx1250),
      Right(Instruction.Load(0, MemoryAddress.Flat(2, 0), 4, false, LoadPlacement.Full))
    )
    val signed = MemoryAddress.Flat(2, -16, Some(0), OffsetIndex(1, signed = true))
    assertEquals(
      VMCompiler.decodeInstruction(octets(0, 0, 5, 0xec, 0, 0, 0, 0, 2, 0xf0, 0xff, 0xff), gfx1250),
      Right(Instruction.Load(0, signed, 4, false, LoadPlacement.Full))
    )
    // flat_load_b32 v3, v1, s[6:7] offset:4
    val code = octets(0x06, 0, 5, 0xec, 3, 0, 0, 0, 1, 4, 0, 0)
    assertEquals(
      laneResults(gfx1250, Vec(Vec(1L, 0x11L), Vec(2L, 0x22L)), program(gfx1250, code), 3),
      Vec(0x11L, 0x22L)
    )
  }

  test("RDNA4 cache maintenance retains its invalidation and writeback semantics") {
    val trailer = Vec[Byte](0, 0, 12, 0, 0, 0, 0, 0)
    for (
      (opcode, expected) <- Seq(
        43 -> Instruction.CacheInvalidate(MemoryOrder.acquire(MemoryScope.System)),
        44 -> Instruction.Wait,
        79 -> Instruction.CacheWritebackInvalidate(
          MemoryOrder.fence(acquire = true, release = true, sequential = false, MemoryScope.System)
        )
      )
    ) {
      val word  = 0xee00007cL | (opcode.toLong << 14)
      val bytes = LittleEndian.toVec(word, 4) ++ trailer
      assertEquals(VMCompiler.decodeInstruction(bytes, Target("gfx1200")), Right(expected))
    }
  }

  test("RDNA4 memory instructions retain their third dword, signed offset, and atomic return bit") {
    val target = Target("gfx1200")
    val load   = Vec[Byte](0x7c, 0, 5, 0xee.toByte, 1, 0, 0, 0, 0, 0xc0.toByte, 0xff.toByte, 0xff.toByte)
    assertEquals(
      VMCompiler.decodeInstruction(load, target),
      Right(
        Instruction.Load(1, MemoryAddress.Global(0, None, -64), 4, false, LoadPlacement.Full)
      )
    )
    val scalar = Vec[Byte](2, 0, 5, 0xee.toByte, 1, 0, 0, 0, 3, 0xff.toByte, 7, 0)
    assertEquals(
      VMCompiler.decodeInstruction(scalar, target),
      Right(
        Instruction.Load(1, MemoryAddress.Global(3, Some(2), 2047), 4, false, LoadPlacement.Full)
      )
    )
    val atomic = Vec[Byte](0x7c, 0x40, 0x0d, 0xee.toByte, 1, 0, 0x10, 1, 0, 0xc0.toByte, 0xff.toByte, 0xff.toByte)
    assertEquals(
      VMCompiler.decodeInstruction(atomic, target),
      Right(
        Instruction.Atomic(AtomicOperation.Add, 1, MemoryAddress.Global(0, None, -64), 2, 4, true)
      )
    )
    assert(VMCompiler.decodeInstruction(load.take(8), target).left.exists(_.raw.contains("truncated")))
  }

  test("RDNA single LDS loads and stores preserve byte offsets") {
    val store = Instruction.Store(2, MemoryAddress.Local(1, 1795), 4, false)
    val load  = Instruction.Load(8, MemoryAddress.Local(1, 1795), 4, false, LoadPlacement.Full)
    for (target <- Seq(Target("gfx1100"), Target("gfx1200"))) {
      assertEquals(
        VMCompiler.decodeInstruction(Vec[Byte](3, 7, 0x34, 0xd8.toByte, 1, 2, 0, 0), target),
        Right(store)
      )
      assertEquals(
        VMCompiler.decodeInstruction(Vec[Byte](3, 7, 0xd8.toByte, 0xd8.toByte, 1, 0, 0, 8), target),
        Right(load)
      )
    }

  }

  test("RDNA paired LDS loads and stores preserve register pairs and scaled offsets") {
    // LLVM fixtures: ds_{load,store}_2addr[_stride64]_b{32,64}, with offset0:3 offset1:7.
    val widths = Seq[(Int, Int in (4, 8))]((0xd8, 4), (0xd9, 8))
    for {
      (opcode, stride) <- Seq((0x38, 1), (0x3c, 64))
      (high, width)    <- widths
    } {
      assertEquals(
        VMCompiler.decodeInstruction(
          Vec[Byte](3, 7, opcode.toByte, high.toByte, 1, 2, 4, 0),
          Target("gfx1100")
        ),
        Right(Instruction.StorePair(1, 2, 4, width, 3 * stride * width, 7 * stride * width))
      )
      assertEquals(
        VMCompiler.decodeInstruction(
          Vec[Byte](3, 7, (opcode + 0xa4).toByte, high.toByte, 1, 0, 0, 8),
          Target("gfx1100")
        ),
        Right(Instruction.LoadPair(8, 1, width, 3 * stride * width, 7 * stride * width))
      )
    }
  }

  test("VMEM uses generation-specific segment, null address and coherence fields") {
    // Fixed llvm-mc encodings for the same flat/global operations across generations.
    val flat = Instruction.Load(2, MemoryAddress.Flat(0, 0), 4, false, LoadPlacement.Full)
    for (
      (target, opcode, segment, absent) <- Seq(
        (Target("gfx900"), 0x50, 0x80, 0x7f),
        (Target("gfx1010"), 0x30, 0x80, 0x7d),
        (Target("gfx1100"), 0x50, 0x00, 0x7c)
      )
    ) {
      val globalOpcode = if (target == Target("gfx1100")) opcode + 2 else opcode
      for (scalar <- Seq(absent, 4))
        assertEquals(
          VMCompiler.decodeInstruction(
            Vec[Byte](
              0,
              segment.toByte,
              globalOpcode.toByte,
              0xdc.toByte,
              0,
              0,
              scalar.toByte,
              2
            ),
            target
          ),
          Right(Instruction.Load(
            2,
            MemoryAddress.Global(0, Option.when(scalar == 4)(4), 0),
            4,
            false,
            LoadPlacement.Full
          ))
        )
      assertEquals(
        VMCompiler.decodeInstruction(
          Vec[Byte](
            0,
            0,
            opcode.toByte,
            0xdc.toByte,
            0,
            0,
            (if (target == Target("gfx900")) 0 else absent).toByte,
            2
          ),
          target
        ),
        Right(flat)
      )
    }
    assertEquals(
      VMCompiler.decodeInstruction(Vec[Byte](0x10, 0x40, 0x52, 0xdc.toByte, 0, 0, 0x7c, 2), Target("gfx1100")),
      Right(Instruction.Load(
        2,
        MemoryAddress.Global(0, None, 16),
        4,
        false,
        LoadPlacement.Full,
        order = MemoryOrder.strong(MemoryScope.Device)
      ))
    )
    assertEquals(
      VMCompiler.decodeInstruction(Vec[Byte](0x10, 0, 0x6a, 0xdc.toByte, 0, 2, 0x7c, 0), Target("gfx1100")),
      Right(Instruction.Store(
        2,
        MemoryAddress.Global(0, None, 16),
        4,
        false,
        order = MemoryOrder.relaxed(MemoryScope.Device)
      ))
    )
    assertEquals(
      VMCompiler.decodeInstruction(Vec[Byte](0x10, 0, 0x68, 0xdc.toByte, 0, 2, 0x7c, 0), Target("gfx1100")),
      Right(Instruction.Store(2, MemoryAddress.Flat(0, 16), 4, false, order = MemoryOrder.relaxed(MemoryScope.Device)))
    )
  }

  test("RDNA dependency waits decode to the synchronous wait, GFX12 kmcnt to its counter") {
    // Fixed llvm-mc encodings: dependency counter, ALU dependency, scalar-memory counter.
    for (
      (
        target,
        low,
        opcode
      ) <- Seq((Target("gfx1010"), 0, 0xa3), (Target("gfx1100"), 1, 0x87))
    )
      assertEquals(
        VMCompiler.decodeInstruction(Vec[Byte](low.toByte, 0, opcode.toByte, 0xbf.toByte), target),
        Right(Instruction.Wait)
      )
    assertEquals(
      VMCompiler.decodeInstruction(Vec[Byte](0, 0, 0xc7.toByte, 0xbf.toByte), Target("gfx1200")),
      Right(Instruction.WaitCounts(Vec(WaitCount(WaitCounter.Km, 0, None))))
    )
  }

  test("RDNA scalar loads decode bit-width names with their register count and byte offset") {
    // Fixed llvm-mc gfx1100/gfx1200 encodings for s_load_b32 through s_load_b512.
    for {
      (target, encodings) <- Seq(
        Target("gfx1100") -> Seq((0x02, 0x00, 1), (0x02, 0x04, 2), (0x02, 0x08, 4), (0x02, 0x0c, 8), (0x02, 0x10, 16)),
        Target("gfx1200") ->
          Seq((0x02, 0x00, 1), (0x22, 0x00, 2), (0xa2, 0x00, 3), (0x42, 0x00, 4), (0x62, 0x00, 8), (0x82, 0x00, 16))
      )
      (second, third, count) <- encodings
      (last, scalarOffset)   <- Seq(0xf8 -> None, 0x0c -> Some(6))
    }
      decoded(target, 0x02, second, third, 0xf4, 0x10, 0x00, 0x00, last) match {
        case Instruction.SLoad(destination, words, base, offset, registerOffset, _, _, _) =>
          assertEquals(
            (destination.raw, words.raw, base.raw, offset, registerOffset.map(_.raw)),
            (8, count, 4, 16L, scalarOffset)
          )
        case other => fail(s"unexpected instruction: $other")
      }
  }

  test("RDNA3 buffer offsets use the generated OFFEN field independently of cache policy") {
    for (cacheBits <- Seq(0, 0x70)) {
      // LLVM buffer_load_b32 v7,v1,s[20:23],s3 offen offset:12, optionally glc/slc/dlc.
      val bytes = Vec(0x0c, cacheBits, 0x50, 0xe0, 1, 7, 0x45, 3).map(_.toByte)
      assertEquals(
        VMCompiler.decodeInstruction(bytes, Target("gfx1100")),
        Right(
          Instruction.Load(
            7,
            MemoryAddress.Buffer(Some(1), 20, Some(3), 12),
            4,
            false,
            LoadPlacement.Full,
            order = if (cacheBits == 0) MemoryOrder.None else MemoryOrder.strong(MemoryScope.Device)
          )
        )
      )
    }
    // buffer_load_b32 v7, v1, s[20:23], s3 idxen indexes by v1
    val indexed = Vec(0, 0, 0x50, 0xe0, 1, 7, 0x85, 3).map(_.toByte)
    assertEquals(
      VMCompiler.decodeInstruction(indexed, Target("gfx1100")),
      Right(Instruction.Load(7, MemoryAddress.Buffer(None, 20, Some(3), 0, Some(1)), 4, false, LoadPlacement.Full))
    )
  }

  test("global store resolves a vcc scalar base through the carried register pair") {
    import InstructionSource.*
    val memory     = RegionMemory()
    val allocation = AllocationId(1L)
    memory.allocate(allocation, 64)
    val address    = memory.address(allocation, 0L).value.raw
    val operations = Vec(
      Instruction.SMove64(Fixed.VccLo, Constant(address)),
      Instruction.VMove(0, Constant(0L)),
      Instruction.VMove(1, Constant(0x12345678L)),
      Instruction.Store(1, MemoryAddress.Global(0, Some(Fixed.VccLo), 8), 4, false),
      Instruction.End
    )
    assertEquals(runIR(operations, memory, codeKernel(target = Target("gfx1151"))), Right(()))
    assertEquals(memory.getInt(allocation, 8), 0x12345678)
  }

}
