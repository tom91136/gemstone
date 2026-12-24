package net.kurobako.gemstone.isa.amdgpu

import net.kurobako.gemstone.collection.*

/** Lane-crossing instructions under partial EXEC, as the hardware ran them (`llvm-objdump -d` of the probes' code
  * objects), ROCm 7.1.1 on amdgpu of Linux 7.3.8-300.fc45. Each lane starts with v2 = 1000 + lane (2000 + lane when v2
  * is also the source), v3 = 2000 + lane, v4 = (lane ^ 16) * 4, s20 = 0x76543210 and s21 = 0xfedcba98. A row is v2 of
  * every lane of one wave under one EXEC mask: `.` keeps the initial value, `-` is zero, and any other character is the
  * position in `digits` of the lane whose v3 it holds.
  */
object hardwareLaneTables {
  case class LaneOp(op: String, code: String, tied: Boolean, rows: String)

  val digits = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ+/"

  val masks: Vec[Long] =
    Vec(0xffffffffL, 0x000001ffL, 0x0000ffffL, 0xffff0000L, 0x55555555L, 0x80000001L, 0x00010000L, 0xfffffffeL)

  val swizzleMasks: Vec[Long] =
    Vec(
      0xffffffffffffffffL, 0x00000000000001ffL, 0x00000000ffffffffL, 0xffffffff00000000L, 0x5555555555555555L,
      0x8000000180000001L, 0x0001000000010000L, 0xfffffffffffffffeL
    )

  // RX 6550M gfx1034 run as gfx1030: h_lanes
  val lanesGfx1034: Vec[LaneOp] = Vec(
    LaneOp(
      op = "v_permlane16_b32 v2, v3, s20, s21",
      code = "D7770002 00542903",
      tied = false,
      rows = """
        |0123456789abcdefghijklmnopqrstuv
        |012345678.......................
        |0123456789abcdef................
        |................ghijklmnopqrstuv
        |0.2.4.6.8.a.c.e.g.i.k.m.o.q.s.u.
        |0..............................v
        |................g...............
        |.123456789abcdefghijklmnopqrstuv
        |"""
    ),
    LaneOp(
      op = "v_permlane16_b32 v2, v2, s20, s21",
      code = "D7770002 00542902",
      tied = true,
      rows = """
        |................................
        |................................
        |................................
        |................................
        |................................
        |................................
        |................................
        |................................
        |"""
    ),
    LaneOp(
      op = "v_permlane16_b32 v2, v3, s20, s21 op_sel:[0,1]",
      code = "D7771002 00542903",
      tied = false,
      rows = """
        |0123456789abcdefghijklmnopqrstuv
        |012345678.......................
        |0123456789abcdef................
        |................ghijklmnopqrstuv
        |0.2.4.6.8.a.c.e.g.i.k.m.o.q.s.u.
        |0..............................v
        |................g...............
        |.123456789abcdefghijklmnopqrstuv
        |"""
    ),
    LaneOp(
      op = "v_permlane16_b32 v2, v2, s20, s21 op_sel:[0,1]",
      code = "D7771002 00542902",
      tied = true,
      rows = """
        |................................
        |................................
        |................................
        |................................
        |................................
        |................................
        |................................
        |................................
        |"""
    ),
    LaneOp(
      op = "v_permlane16_b32 v2, v3, s20, s21 op_sel:[1,0]",
      code = "D7770802 00542903",
      tied = false,
      rows = """
        |0123456789abcdefghijklmnopqrstuv
        |012345678.......................
        |0123456789abcdef................
        |................ghijklmnopqrstuv
        |0.2.4.6.8.a.c.e.g.i.k.m.o.q.s.u.
        |0..............................v
        |................g...............
        |.123456789abcdefghijklmnopqrstuv
        |"""
    ),
    LaneOp(
      op = "v_permlane16_b32 v2, v2, s20, s21 op_sel:[1,0]",
      code = "D7770802 00542902",
      tied = true,
      rows = """
        |................................
        |................................
        |................................
        |................................
        |................................
        |................................
        |................................
        |................................
        |"""
    ),
    LaneOp(
      op = "v_permlane16_b32 v2, v3, s20, s21 op_sel:[1,1]",
      code = "D7771802 00542903",
      tied = false,
      rows = """
        |0123456789abcdefghijklmnopqrstuv
        |012345678.......................
        |0123456789abcdef................
        |................ghijklmnopqrstuv
        |0.2.4.6.8.a.c.e.g.i.k.m.o.q.s.u.
        |0..............................v
        |................g...............
        |.123456789abcdefghijklmnopqrstuv
        |"""
    ),
    LaneOp(
      op = "v_permlane16_b32 v2, v2, s20, s21 op_sel:[1,1]",
      code = "D7771802 00542902",
      tied = true,
      rows = """
        |................................
        |................................
        |................................
        |................................
        |................................
        |................................
        |................................
        |................................
        |"""
    ),
    LaneOp(
      op = "v_permlanex16_b32 v2, v3, s20, s21",
      code = "D7780002 00542903",
      tied = false,
      rows = """
        |ghijklmnopqrstuv0123456789abcdef
        |................................
        |................................
        |................................
        |g.i.k.m.o.q.s.u.0.2.4.6.8.a.c.e.
        |................................
        |................................
        |.hijklmnopqrstuv.123456789abcdef
        |"""
    ),
    LaneOp(
      op = "v_permlanex16_b32 v2, v2, s20, s21",
      code = "D7780002 00542902",
      tied = true,
      rows = """
        |ghijklmnopqrstuv0123456789abcdef
        |................................
        |................................
        |................................
        |g.i.k.m.o.q.s.u.0.2.4.6.8.a.c.e.
        |................................
        |................................
        |.hijklmnopqrstuv.123456789abcdef
        |"""
    ),
    LaneOp(
      op = "v_permlanex16_b32 v2, v3, s20, s21 op_sel:[0,1]",
      code = "D7781002 00542903",
      tied = false,
      rows = """
        |ghijklmnopqrstuv0123456789abcdef
        |---------.......................
        |----------------................
        |................----------------
        |g.i.k.m.o.q.s.u.0.2.4.6.8.a.c.e.
        |-..............................-
        |................-...............
        |.hijklmnopqrstuv-123456789abcdef
        |"""
    ),
    LaneOp(
      op = "v_permlanex16_b32 v2, v2, s20, s21 op_sel:[0,1]",
      code = "D7781002 00542902",
      tied = true,
      rows = """
        |ghijklmnopqrstuv0123456789abcdef
        |---------.......................
        |----------------................
        |................----------------
        |g.i.k.m.o.q.s.u.0.2.4.6.8.a.c.e.
        |-..............................-
        |................-...............
        |.hijklmnopqrstuv-123456789abcdef
        |"""
    ),
    LaneOp(
      op = "v_permlanex16_b32 v2, v3, s20, s21 op_sel:[1,0]",
      code = "D7780802 00542903",
      tied = false,
      rows = """
        |ghijklmnopqrstuv0123456789abcdef
        |ghijklmno.......................
        |ghijklmnopqrstuv................
        |................0123456789abcdef
        |g.i.k.m.o.q.s.u.0.2.4.6.8.a.c.e.
        |g..............................f
        |................0...............
        |.hijklmnopqrstuv0123456789abcdef
        |"""
    ),
    LaneOp(
      op = "v_permlanex16_b32 v2, v2, s20, s21 op_sel:[1,0]",
      code = "D7780802 00542902",
      tied = true,
      rows = """
        |ghijklmnopqrstuv0123456789abcdef
        |ghijklmno.......................
        |ghijklmnopqrstuv................
        |................0123456789abcdef
        |g.i.k.m.o.q.s.u.0.2.4.6.8.a.c.e.
        |g..............................f
        |................0...............
        |.hijklmnopqrstuv0123456789abcdef
        |"""
    ),
    LaneOp(
      op = "v_permlanex16_b32 v2, v3, s20, s21 op_sel:[1,1]",
      code = "D7781802 00542903",
      tied = false,
      rows = """
        |ghijklmnopqrstuv0123456789abcdef
        |ghijklmno.......................
        |ghijklmnopqrstuv................
        |................0123456789abcdef
        |g.i.k.m.o.q.s.u.0.2.4.6.8.a.c.e.
        |g..............................f
        |................0...............
        |.hijklmnopqrstuv0123456789abcdef
        |"""
    ),
    LaneOp(
      op = "v_permlanex16_b32 v2, v2, s20, s21 op_sel:[1,1]",
      code = "D7781802 00542902",
      tied = true,
      rows = """
        |ghijklmnopqrstuv0123456789abcdef
        |ghijklmno.......................
        |ghijklmnopqrstuv................
        |................0123456789abcdef
        |g.i.k.m.o.q.s.u.0.2.4.6.8.a.c.e.
        |g..............................f
        |................0...............
        |.hijklmnopqrstuv0123456789abcdef
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 row_xmask:1 row_mask:0xf bank_mask:0xf",
      code = "7E0402FA FF016103",
      tied = false,
      rows = """
        |1032547698badcfehgjilknmporqtsvu
        |10325476........................
        |1032547698badcfe................
        |................hgjilknmporqtsvu
        |................................
        |................................
        |................................
        |..32547698badcfehgjilknmporqtsvu
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 row_xmask:1 row_mask:0xf bank_mask:0xf bound_ctrl:1",
      code = "7E0402FA FF096103",
      tied = false,
      rows = """
        |1032547698badcfehgjilknmporqtsvu
        |10325476-.......................
        |1032547698badcfe................
        |................hgjilknmporqtsvu
        |-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.
        |-..............................-
        |................-...............
        |.-32547698badcfehgjilknmporqtsvu
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 row_xmask:1 row_mask:0xf bank_mask:0xf fi:1",
      code = "7E0402FA FF056103",
      tied = false,
      rows = """
        |1032547698badcfehgjilknmporqtsvu
        |103254769.......................
        |1032547698badcfe................
        |................hgjilknmporqtsvu
        |1.3.5.7.9.b.d.f.h.j.l.n.p.r.t.v.
        |1..............................u
        |................h...............
        |.032547698badcfehgjilknmporqtsvu
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 row_xmask:1 row_mask:0xf bank_mask:0xf bound_ctrl:1 fi:1",
      code = "7E0402FA FF0D6103",
      tied = false,
      rows = """
        |1032547698badcfehgjilknmporqtsvu
        |103254769.......................
        |1032547698badcfe................
        |................hgjilknmporqtsvu
        |1.3.5.7.9.b.d.f.h.j.l.n.p.r.t.v.
        |1..............................u
        |................h...............
        |.032547698badcfehgjilknmporqtsvu
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 row_xmask:4 row_mask:0xf bank_mask:0xf",
      code = "7E0402FA FF016403",
      tied = false,
      rows = """
        |45670123cdef89abklmnghijstuvopqr
        |45670123........................
        |45670123cdef89ab................
        |................klmnghijstuvopqr
        |4.6.0.2.c.e.8.a.k.m.g.i.s.u.o.q.
        |................................
        |................................
        |.567.123cdef89abklmnghijstuvopqr
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 row_xmask:4 row_mask:0xf bank_mask:0xf bound_ctrl:1",
      code = "7E0402FA FF096403",
      tied = false,
      rows = """
        |45670123cdef89abklmnghijstuvopqr
        |45670123-.......................
        |45670123cdef89ab................
        |................klmnghijstuvopqr
        |4.6.0.2.c.e.8.a.k.m.g.i.s.u.o.q.
        |-..............................-
        |................-...............
        |.567-123cdef89abklmnghijstuvopqr
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 row_xmask:4 row_mask:0xf bank_mask:0xf fi:1",
      code = "7E0402FA FF056403",
      tied = false,
      rows = """
        |45670123cdef89abklmnghijstuvopqr
        |45670123c.......................
        |45670123cdef89ab................
        |................klmnghijstuvopqr
        |4.6.0.2.c.e.8.a.k.m.g.i.s.u.o.q.
        |4..............................r
        |................k...............
        |.5670123cdef89abklmnghijstuvopqr
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 row_xmask:4 row_mask:0xf bank_mask:0xf bound_ctrl:1 fi:1",
      code = "7E0402FA FF0D6403",
      tied = false,
      rows = """
        |45670123cdef89abklmnghijstuvopqr
        |45670123c.......................
        |45670123cdef89ab................
        |................klmnghijstuvopqr
        |4.6.0.2.c.e.8.a.k.m.g.i.s.u.o.q.
        |4..............................r
        |................k...............
        |.5670123cdef89abklmnghijstuvopqr
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 row_xmask:8 row_mask:0xf bank_mask:0xf",
      code = "7E0402FA FF016803",
      tied = false,
      rows = """
        |89abcdef01234567opqrstuvghijklmn
        |8.......0.......................
        |89abcdef01234567................
        |................opqrstuvghijklmn
        |8.a.c.e.0.2.4.6.o.q.s.u.g.i.k.m.
        |................................
        |................................
        |.9abcdef.1234567opqrstuvghijklmn
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 row_xmask:8 row_mask:0xf bank_mask:0xf bound_ctrl:1",
      code = "7E0402FA FF096803",
      tied = false,
      rows = """
        |89abcdef01234567opqrstuvghijklmn
        |8-------0.......................
        |89abcdef01234567................
        |................opqrstuvghijklmn
        |8.a.c.e.0.2.4.6.o.q.s.u.g.i.k.m.
        |-..............................-
        |................-...............
        |.9abcdef-1234567opqrstuvghijklmn
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 row_xmask:8 row_mask:0xf bank_mask:0xf fi:1",
      code = "7E0402FA FF056803",
      tied = false,
      rows = """
        |89abcdef01234567opqrstuvghijklmn
        |89abcdef0.......................
        |89abcdef01234567................
        |................opqrstuvghijklmn
        |8.a.c.e.0.2.4.6.o.q.s.u.g.i.k.m.
        |8..............................n
        |................o...............
        |.9abcdef01234567opqrstuvghijklmn
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 row_xmask:8 row_mask:0xf bank_mask:0xf bound_ctrl:1 fi:1",
      code = "7E0402FA FF0D6803",
      tied = false,
      rows = """
        |89abcdef01234567opqrstuvghijklmn
        |89abcdef0.......................
        |89abcdef01234567................
        |................opqrstuvghijklmn
        |8.a.c.e.0.2.4.6.o.q.s.u.g.i.k.m.
        |8..............................n
        |................o...............
        |.9abcdef01234567opqrstuvghijklmn
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 quad_perm:[1,0,3,2] row_mask:0xf bank_mask:0xf",
      code = "7E0402FA FF00B103",
      tied = false,
      rows = """
        |1032547698badcfehgjilknmporqtsvu
        |10325476........................
        |1032547698badcfe................
        |................hgjilknmporqtsvu
        |................................
        |................................
        |................................
        |..32547698badcfehgjilknmporqtsvu
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 quad_perm:[1,0,3,2] row_mask:0xf bank_mask:0xf bound_ctrl:1",
      code = "7E0402FA FF08B103",
      tied = false,
      rows = """
        |1032547698badcfehgjilknmporqtsvu
        |10325476-.......................
        |1032547698badcfe................
        |................hgjilknmporqtsvu
        |-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.
        |-..............................-
        |................-...............
        |.-32547698badcfehgjilknmporqtsvu
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 quad_perm:[1,0,3,2] row_mask:0xf bank_mask:0xf fi:1",
      code = "7E0402FA FF04B103",
      tied = false,
      rows = """
        |1032547698badcfehgjilknmporqtsvu
        |103254769.......................
        |1032547698badcfe................
        |................hgjilknmporqtsvu
        |1.3.5.7.9.b.d.f.h.j.l.n.p.r.t.v.
        |1..............................u
        |................h...............
        |.032547698badcfehgjilknmporqtsvu
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 quad_perm:[1,0,3,2] row_mask:0xf bank_mask:0xf bound_ctrl:1 fi:1",
      code = "7E0402FA FF0CB103",
      tied = false,
      rows = """
        |1032547698badcfehgjilknmporqtsvu
        |103254769.......................
        |1032547698badcfe................
        |................hgjilknmporqtsvu
        |1.3.5.7.9.b.d.f.h.j.l.n.p.r.t.v.
        |1..............................u
        |................h...............
        |.032547698badcfehgjilknmporqtsvu
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 row_ror:4 row_mask:0xf bank_mask:0xf",
      code = "7E0402FA FF012403",
      tied = false,
      rows = """
        |cdef0123456789abstuvghijklmnopqr
        |....01234.......................
        |cdef0123456789ab................
        |................stuvghijklmnopqr
        |c.e.0.2.4.6.8.a.s.u.g.i.k.m.o.q.
        |................................
        |................................
        |.def.123456789abstuvghijklmnopqr
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 row_ror:4 row_mask:0xf bank_mask:0xf bound_ctrl:1",
      code = "7E0402FA FF092403",
      tied = false,
      rows = """
        |cdef0123456789abstuvghijklmnopqr
        |----01234.......................
        |cdef0123456789ab................
        |................stuvghijklmnopqr
        |c.e.0.2.4.6.8.a.s.u.g.i.k.m.o.q.
        |-..............................-
        |................-...............
        |.def-123456789abstuvghijklmnopqr
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 row_ror:4 row_mask:0xf bank_mask:0xf fi:1",
      code = "7E0402FA FF052403",
      tied = false,
      rows = """
        |cdef0123456789abstuvghijklmnopqr
        |cdef01234.......................
        |cdef0123456789ab................
        |................stuvghijklmnopqr
        |c.e.0.2.4.6.8.a.s.u.g.i.k.m.o.q.
        |c..............................r
        |................s...............
        |.def0123456789abstuvghijklmnopqr
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 row_ror:4 row_mask:0xf bank_mask:0xf bound_ctrl:1 fi:1",
      code = "7E0402FA FF0D2403",
      tied = false,
      rows = """
        |cdef0123456789abstuvghijklmnopqr
        |cdef01234.......................
        |cdef0123456789ab................
        |................stuvghijklmnopqr
        |c.e.0.2.4.6.8.a.s.u.g.i.k.m.o.q.
        |c..............................r
        |................s...............
        |.def0123456789abstuvghijklmnopqr
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 row_shl:1 row_mask:0xf bank_mask:0xf",
      code = "7E0402FA FF010103",
      tied = false,
      rows = """
        |123456789abcdef.hijklmnopqrstuv.
        |12345678........................
        |123456789abcdef.................
        |................hijklmnopqrstuv.
        |................................
        |................................
        |................................
        |.23456789abcdef.hijklmnopqrstuv.
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 row_shl:1 row_mask:0xf bank_mask:0xf bound_ctrl:1",
      code = "7E0402FA FF090103",
      tied = false,
      rows = """
        |123456789abcdef-hijklmnopqrstuv-
        |12345678-.......................
        |123456789abcdef-................
        |................hijklmnopqrstuv-
        |-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.
        |-..............................-
        |................-...............
        |.23456789abcdef-hijklmnopqrstuv-
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 row_shl:1 row_mask:0xf bank_mask:0xf fi:1",
      code = "7E0402FA FF050103",
      tied = false,
      rows = """
        |123456789abcdef.hijklmnopqrstuv.
        |123456789.......................
        |123456789abcdef.................
        |................hijklmnopqrstuv.
        |1.3.5.7.9.b.d.f.h.j.l.n.p.r.t.v.
        |1...............................
        |................h...............
        |.23456789abcdef.hijklmnopqrstuv.
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 row_shl:1 row_mask:0xf bank_mask:0xf bound_ctrl:1 fi:1",
      code = "7E0402FA FF0D0103",
      tied = false,
      rows = """
        |123456789abcdef-hijklmnopqrstuv-
        |123456789.......................
        |123456789abcdef-................
        |................hijklmnopqrstuv-
        |1.3.5.7.9.b.d.f.h.j.l.n.p.r.t.v.
        |1..............................-
        |................h...............
        |.23456789abcdef-hijklmnopqrstuv-
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 row_mirror row_mask:0xf bank_mask:0xf",
      code = "7E0402FA FF014003",
      tied = false,
      rows = """
        |fedcba9876543210vutsrqponmlkjihg
        |.......87.......................
        |fedcba9876543210................
        |................vutsrqponmlkjihg
        |................................
        |................................
        |................................
        |.edcba987654321.vutsrqponmlkjihg
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 row_mirror row_mask:0xf bank_mask:0xf bound_ctrl:1",
      code = "7E0402FA FF094003",
      tied = false,
      rows = """
        |fedcba9876543210vutsrqponmlkjihg
        |-------87.......................
        |fedcba9876543210................
        |................vutsrqponmlkjihg
        |-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.
        |-..............................-
        |................-...............
        |.edcba987654321-vutsrqponmlkjihg
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 row_mirror row_mask:0xf bank_mask:0xf fi:1",
      code = "7E0402FA FF054003",
      tied = false,
      rows = """
        |fedcba9876543210vutsrqponmlkjihg
        |fedcba987.......................
        |fedcba9876543210................
        |................vutsrqponmlkjihg
        |f.d.b.9.7.5.3.1.v.t.r.p.n.l.j.h.
        |f..............................g
        |................v...............
        |.edcba9876543210vutsrqponmlkjihg
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 row_mirror row_mask:0xf bank_mask:0xf bound_ctrl:1 fi:1",
      code = "7E0402FA FF0D4003",
      tied = false,
      rows = """
        |fedcba9876543210vutsrqponmlkjihg
        |fedcba987.......................
        |fedcba9876543210................
        |................vutsrqponmlkjihg
        |f.d.b.9.7.5.3.1.v.t.r.p.n.l.j.h.
        |f..............................g
        |................v...............
        |.edcba9876543210vutsrqponmlkjihg
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 dpp8:[7,6,5,4,3,2,1,0]",
      code = "7E0402E9 05397703",
      tied = false,
      rows = """
        |76543210fedcba98nmlkjihgvutsrqpo
        |76543210-.......................
        |76543210fedcba98................
        |................nmlkjihgvutsrqpo
        |-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.
        |-..............................-
        |................-...............
        |.654321-fedcba98nmlkjihgvutsrqpo
        |"""
    ),
    LaneOp(
      op = "v_mov_b32_dpp v2, v3 dpp8:[7,6,5,4,3,2,1,0] fi:1",
      code = "7E0402EA 05397703",
      tied = false,
      rows = """
        |76543210fedcba98nmlkjihgvutsrqpo
        |76543210f.......................
        |76543210fedcba98................
        |................nmlkjihgvutsrqpo
        |7.5.3.1.f.d.b.9.n.l.j.h.v.t.r.p.
        |7..............................o
        |................n...............
        |.6543210fedcba98nmlkjihgvutsrqpo
        |"""
    ),
    LaneOp(
      op = "ds_swizzle_b32 v2, v3 offset:swizzle(BROADCAST,32,15)",
      code = "D8D401E0 02000003",
      tied = false,
      rows = """
        |ffffffffffffffffffffffffffffffff
        |---------.......................
        |ffffffffffffffff................
        |................----------------
        |-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.
        |-..............................-
        |................-...............
        |.fffffffffffffffffffffffffffffff
        |"""
    ),
    LaneOp(
      op = "ds_swizzle_b32 v2, v3 offset:swizzle(SWAP,16)",
      code = "D8D4401F 02000003",
      tied = false,
      rows = """
        |ghijklmnopqrstuv0123456789abcdef
        |---------.......................
        |----------------................
        |................----------------
        |g.i.k.m.o.q.s.u.0.2.4.6.8.a.c.e.
        |-..............................-
        |................-...............
        |.hijklmnopqrstuv-123456789abcdef
        |"""
    ),
    LaneOp(
      op = "ds_bpermute_b32 v2, v4, v3",
      code = "DACC0000 02000304",
      tied = false,
      rows = """
        |ghijklmnopqrstuv0123456789abcdef
        |---------.......................
        |----------------................
        |................----------------
        |g.i.k.m.o.q.s.u.0.2.4.6.8.a.c.e.
        |-..............................-
        |................-...............
        |.hijklmnopqrstuv-123456789abcdef
        |"""
    ),
    LaneOp(
      op = "v_readlane_b32 s22, v3, 20; v_mov_b32_e32 v2, s22",
      code = "D7600016 00012903 7E040216",
      tied = false,
      rows = """
        |kkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkk
        |kkkkkkkkk.......................
        |kkkkkkkkkkkkkkkk................
        |................kkkkkkkkkkkkkkkk
        |k.k.k.k.k.k.k.k.k.k.k.k.k.k.k.k.
        |k..............................k
        |................k...............
        |.kkkkkkkkkkkkkkkkkkkkkkkkkkkkkkk
        |"""
    ),
    LaneOp(
      op = "v_readfirstlane_b32 s22, v3; v_mov_b32_e32 v2, s22",
      code = "7E2C0503 7E040216",
      tied = false,
      rows = """
        |00000000000000000000000000000000
        |000000000.......................
        |0000000000000000................
        |................gggggggggggggggg
        |0.0.0.0.0.0.0.0.0.0.0.0.0.0.0.0.
        |0..............................0
        |................g...............
        |.1111111111111111111111111111111
        |"""
    )
  )

  // Radeon 780M gfx1103: h_swizzle_exec
  val swizzleGfx1103: Vec[LaneOp] = Vec(
    LaneOp(
      op = "ds_swizzle_b32 v2, v3 offset:swizzle(BROADCAST,32,15)",
      code = "D8D401E0 02000003",
      tied = false,
      rows = """
        |ffffffffffffffffffffffffffffffff
        |---------.......................
        |ffffffffffffffffffffffffffffffff
        |................................
        |-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.
        |-..............................-
        |................-...............
        |.fffffffffffffffffffffffffffffff
        |"""
    ),
    LaneOp(
      op = "ds_swizzle_b32 v2, v3 offset:swizzle(SWAP,16)",
      code = "D8D4401F 02000003",
      tied = false,
      rows = """
        |ghijklmnopqrstuv0123456789abcdef
        |---------.......................
        |ghijklmnopqrstuv0123456789abcdef
        |................................
        |g.i.k.m.o.q.s.u.0.2.4.6.8.a.c.e.
        |-..............................-
        |................-...............
        |.hijklmnopqrstuv-123456789abcdef
        |"""
    ),
    LaneOp(
      op = "ds_swizzle_b32 v2, v3 offset:swizzle(QUAD_PERM,1,0,3,2)",
      code = "D8D480B1 02000003",
      tied = false,
      rows = """
        |1032547698badcfehgjilknmporqtsvu
        |10325476-.......................
        |1032547698badcfehgjilknmporqtsvu
        |................................
        |-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.
        |-..............................-
        |................-...............
        |.-32547698badcfehgjilknmporqtsvu
        |"""
    ),
    LaneOp(
      op = "ds_bpermute_b32 v2, v4, v3",
      code = "DACC0000 02000304",
      tied = false,
      rows = """
        |ghijklmnopqrstuv0123456789abcdef
        |---------.......................
        |ghijklmnopqrstuv0123456789abcdef
        |................................
        |g.i.k.m.o.q.s.u.0.2.4.6.8.a.c.e.
        |-..............................-
        |................-...............
        |.hijklmnopqrstuv-123456789abcdef
        |"""
    )
  )

  // Radeon VII gfx906: h_swizzle_exec
  val swizzleGfx906: Vec[LaneOp] = Vec(
    LaneOp(
      op = "ds_swizzle_b32 v2, v3 offset:swizzle(BROADCAST,32,15)",
      code = "D87A01E0 02000003",
      tied = false,
      rows = """
        |ffffffffffffffffffffffffffffffffLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLL
        |---------.......................................................
        |ffffffffffffffffffffffffffffffff................................
        |................................LLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLL
        |-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.
        |-..............................--..............................-
        |................-...............................-...............
        |.fffffffffffffffffffffffffffffffLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLL
        |"""
    ),
    LaneOp(
      op = "ds_swizzle_b32 v2, v3 offset:swizzle(SWAP,16)",
      code = "D87A401F 02000003",
      tied = false,
      rows = """
        |ghijklmnopqrstuv0123456789abcdefMNOPQRSTUVWXYZ+/wxyzABCDEFGHIJKL
        |---------.......................................................
        |ghijklmnopqrstuv0123456789abcdef................................
        |................................MNOPQRSTUVWXYZ+/wxyzABCDEFGHIJKL
        |g.i.k.m.o.q.s.u.0.2.4.6.8.a.c.e.M.O.Q.S.U.W.Y.+.w.y.A.C.E.G.I.K.
        |-..............................--..............................-
        |................-...............................-...............
        |.hijklmnopqrstuv-123456789abcdefMNOPQRSTUVWXYZ+/wxyzABCDEFGHIJKL
        |"""
    ),
    LaneOp(
      op = "ds_swizzle_b32 v2, v3 offset:swizzle(QUAD_PERM,1,0,3,2)",
      code = "D87A80B1 02000003",
      tied = false,
      rows = """
        |1032547698badcfehgjilknmporqtsvuxwzyBADCFEHGJILKNMPORQTSVUXWZY/+
        |10325476-.......................................................
        |1032547698badcfehgjilknmporqtsvu................................
        |................................xwzyBADCFEHGJILKNMPORQTSVUXWZY/+
        |-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.-.
        |-..............................--..............................-
        |................-...............................-...............
        |.-32547698badcfehgjilknmporqtsvuxwzyBADCFEHGJILKNMPORQTSVUXWZY/+
        |"""
    ),
    LaneOp(
      op = "ds_bpermute_b32 v2, v4, v3",
      code = "D87E0000 02000304",
      tied = false,
      rows = """
        |ghijklmnopqrstuv0123456789abcdefMNOPQRSTUVWXYZ+/wxyzABCDEFGHIJKL
        |---------.......................................................
        |ghijklmnopqrstuv0123456789abcdef................................
        |................................MNOPQRSTUVWXYZ+/wxyzABCDEFGHIJKL
        |g.i.k.m.o.q.s.u.0.2.4.6.8.a.c.e.M.O.Q.S.U.W.Y.+.w.y.A.C.E.G.I.K.
        |-..............................--..............................-
        |................-...............................-...............
        |.hijklmnopqrstuv-123456789abcdefMNOPQRSTUVWXYZ+/wxyzABCDEFGHIJKL
        |"""
    )
  )
}
