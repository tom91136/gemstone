package net.kurobako.gemstone.profile

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.vm.*

object HardwareLoopsAmdZ16 {
  import HardwareLoops.Row

  private def est(cycles: Int): Schedule = Schedule.Estimated(cycles.unsafe[Int >= 0])

  private def row(address: Long, text: String, pipe: String, reads: String, writes: String, schedule: Schedule): Row =
    Row(
      text,
      Pipe.values.find(_.toString.equalsIgnoreCase(pipe)),
      Vec.from(reads.split(' ').filter(_.nonEmpty)),
      Vec.from(writes.split(' ').filter(_.nonEmpty)),
      schedule,
      Some(address)
    )

  val gfx1103: Map[String, Vec[Row]] = Map(
    "ctl_dfma1_tail" -> Vec(
      row(
        0x9940L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(0x9948L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x994cL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x9950L, "s_cbranch_scc1 65531", "-", "scc", "", est(1))
    ),
    "ctl_dfma2_tail" -> Vec(
      row(
        0x9a40L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0x9a48L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(0x9a50L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x9a54L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x9a58L, "s_cbranch_scc1 65529", "-", "scc", "", est(1))
    ),
    "ctl_dfma3_tail" -> Vec(
      row(
        0x9b40L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0x9b48L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(
        0x9b50L,
        "v_fma_f64 v[8:9], v[8:9], v[20:21], v[22:23]",
        "fp64",
        "v[8:9] v[20:21] v[22:23]",
        "v[8:9]",
        est(1)
      ),
      row(0x9b58L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x9b5cL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x9b60L, "s_cbranch_scc1 65527", "-", "scc", "", est(1))
    ),
    "ctl_dfma4_extra4" -> Vec(
      row(
        0x9740L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0x9748L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(
        0x9750L,
        "v_fma_f64 v[8:9], v[8:9], v[20:21], v[22:23]",
        "fp64",
        "v[8:9] v[20:21] v[22:23]",
        "v[8:9]",
        est(1)
      ),
      row(
        0x9758L,
        "v_fma_f64 v[10:11], v[10:11], v[20:21], v[22:23]",
        "fp64",
        "v[10:11] v[20:21] v[22:23]",
        "v[10:11]",
        est(1)
      ),
      row(0x9760L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x9764L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x9768L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x976cL, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x9770L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x9774L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x9778L, "s_cbranch_scc1 65521", "-", "scc", "", est(1))
    ),
    "ctl_dfma4_extra8" -> Vec(
      row(
        0x9840L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0x9848L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(
        0x9850L,
        "v_fma_f64 v[8:9], v[8:9], v[20:21], v[22:23]",
        "fp64",
        "v[8:9] v[20:21] v[22:23]",
        "v[8:9]",
        est(1)
      ),
      row(
        0x9858L,
        "v_fma_f64 v[10:11], v[10:11], v[20:21], v[22:23]",
        "fp64",
        "v[10:11] v[20:21] v[22:23]",
        "v[10:11]",
        est(1)
      ),
      row(0x9860L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x9864L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x9868L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x986cL, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x9870L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x9874L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x9878L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x987cL, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x9880L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x9884L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x9888L, "s_cbranch_scc1 65517", "-", "scc", "", est(1))
    ),
    "ctl_dfma4_head" -> Vec(
      row(0x9640L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x9644L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(
        0x9648L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0x9650L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(
        0x9658L,
        "v_fma_f64 v[8:9], v[8:9], v[20:21], v[22:23]",
        "fp64",
        "v[8:9] v[20:21] v[22:23]",
        "v[8:9]",
        est(1)
      ),
      row(
        0x9660L,
        "v_fma_f64 v[10:11], v[10:11], v[20:21], v[22:23]",
        "fp64",
        "v[10:11] v[20:21] v[22:23]",
        "v[10:11]",
        est(1)
      ),
      row(0x9668L, "s_cbranch_scc1 65525", "-", "scc", "", est(1))
    ),
    "ctl_dfma4_tail" -> Vec(
      row(
        0x9540L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0x9548L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(
        0x9550L,
        "v_fma_f64 v[8:9], v[8:9], v[20:21], v[22:23]",
        "fp64",
        "v[8:9] v[20:21] v[22:23]",
        "v[8:9]",
        est(1)
      ),
      row(
        0x9558L,
        "v_fma_f64 v[10:11], v[10:11], v[20:21], v[22:23]",
        "fp64",
        "v[10:11] v[20:21] v[22:23]",
        "v[10:11]",
        est(1)
      ),
      row(0x9560L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x9564L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x9568L, "s_cbranch_scc1 65525", "-", "scc", "", est(1))
    ),
    "ctl_dfma4_unroll2" -> Vec(
      row(
        0x9d40L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0x9d48L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(
        0x9d50L,
        "v_fma_f64 v[8:9], v[8:9], v[20:21], v[22:23]",
        "fp64",
        "v[8:9] v[20:21] v[22:23]",
        "v[8:9]",
        est(1)
      ),
      row(
        0x9d58L,
        "v_fma_f64 v[10:11], v[10:11], v[20:21], v[22:23]",
        "fp64",
        "v[10:11] v[20:21] v[22:23]",
        "v[10:11]",
        est(1)
      ),
      row(
        0x9d60L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0x9d68L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(
        0x9d70L,
        "v_fma_f64 v[8:9], v[8:9], v[20:21], v[22:23]",
        "fp64",
        "v[8:9] v[20:21] v[22:23]",
        "v[8:9]",
        est(1)
      ),
      row(
        0x9d78L,
        "v_fma_f64 v[10:11], v[10:11], v[20:21], v[22:23]",
        "fp64",
        "v[10:11] v[20:21] v[22:23]",
        "v[10:11]",
        est(1)
      ),
      row(0x9d80L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x9d84L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x9d88L, "s_cbranch_scc1 65517", "-", "scc", "", est(1))
    ),
    "ctl_dfma6_tail" -> Vec(
      row(
        0x9c40L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0x9c48L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(
        0x9c50L,
        "v_fma_f64 v[8:9], v[8:9], v[20:21], v[22:23]",
        "fp64",
        "v[8:9] v[20:21] v[22:23]",
        "v[8:9]",
        est(1)
      ),
      row(
        0x9c58L,
        "v_fma_f64 v[10:11], v[10:11], v[20:21], v[22:23]",
        "fp64",
        "v[10:11] v[20:21] v[22:23]",
        "v[10:11]",
        est(1)
      ),
      row(
        0x9c60L,
        "v_fma_f64 v[12:13], v[12:13], v[20:21], v[22:23]",
        "fp64",
        "v[12:13] v[20:21] v[22:23]",
        "v[12:13]",
        est(1)
      ),
      row(
        0x9c68L,
        "v_fma_f64 v[14:15], v[14:15], v[20:21], v[22:23]",
        "fp64",
        "v[14:15] v[20:21] v[22:23]",
        "v[14:15]",
        est(1)
      ),
      row(0x9c70L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x9c74L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x9c78L, "s_cbranch_scc1 65521", "-", "scc", "", est(1))
    ),
    "ctl_f16_extra2" -> Vec(
      row(0x8140L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x8148L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x8150L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x8158L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x8160L, "v_fma_f32 v7, v7, v20, v21", "fma", "v7 v20 v21", "v7", est(1)),
      row(0x8168L, "v_fma_f32 v8, v8, v20, v21", "fma", "v8 v20 v21", "v8", est(1)),
      row(0x8170L, "v_fma_f32 v9, v9, v20, v21", "fma", "v9 v20 v21", "v9", est(1)),
      row(0x8178L, "v_fma_f32 v10, v10, v20, v21", "fma", "v10 v20 v21", "v10", est(1)),
      row(0x8180L, "v_fma_f32 v11, v11, v20, v21", "fma", "v11 v20 v21", "v11", est(1)),
      row(0x8188L, "v_fma_f32 v12, v12, v20, v21", "fma", "v12 v20 v21", "v12", est(1)),
      row(0x8190L, "v_fma_f32 v13, v13, v20, v21", "fma", "v13 v20 v21", "v13", est(1)),
      row(0x8198L, "v_fma_f32 v14, v14, v20, v21", "fma", "v14 v20 v21", "v14", est(1)),
      row(0x81a0L, "v_fma_f32 v15, v15, v20, v21", "fma", "v15 v20 v21", "v15", est(1)),
      row(0x81a8L, "v_fma_f32 v16, v16, v20, v21", "fma", "v16 v20 v21", "v16", est(1)),
      row(0x81b0L, "v_fma_f32 v17, v17, v20, v21", "fma", "v17 v20 v21", "v17", est(1)),
      row(0x81b8L, "v_fma_f32 v18, v18, v20, v21", "fma", "v18 v20 v21", "v18", est(1)),
      row(0x81c0L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x81c4L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x81c8L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x81ccL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x81d0L, "s_cbranch_scc1 65499", "-", "scc", "", est(1))
    ),
    "ctl_f16_extra2_head" -> Vec(
      row(0x8640L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x8644L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x8648L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x864cL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x8650L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x8658L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x8660L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x8668L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x8670L, "v_fma_f32 v7, v7, v20, v21", "fma", "v7 v20 v21", "v7", est(1)),
      row(0x8678L, "v_fma_f32 v8, v8, v20, v21", "fma", "v8 v20 v21", "v8", est(1)),
      row(0x8680L, "v_fma_f32 v9, v9, v20, v21", "fma", "v9 v20 v21", "v9", est(1)),
      row(0x8688L, "v_fma_f32 v10, v10, v20, v21", "fma", "v10 v20 v21", "v10", est(1)),
      row(0x8690L, "v_fma_f32 v11, v11, v20, v21", "fma", "v11 v20 v21", "v11", est(1)),
      row(0x8698L, "v_fma_f32 v12, v12, v20, v21", "fma", "v12 v20 v21", "v12", est(1)),
      row(0x86a0L, "v_fma_f32 v13, v13, v20, v21", "fma", "v13 v20 v21", "v13", est(1)),
      row(0x86a8L, "v_fma_f32 v14, v14, v20, v21", "fma", "v14 v20 v21", "v14", est(1)),
      row(0x86b0L, "v_fma_f32 v15, v15, v20, v21", "fma", "v15 v20 v21", "v15", est(1)),
      row(0x86b8L, "v_fma_f32 v16, v16, v20, v21", "fma", "v16 v20 v21", "v16", est(1)),
      row(0x86c0L, "v_fma_f32 v17, v17, v20, v21", "fma", "v17 v20 v21", "v17", est(1)),
      row(0x86c8L, "v_fma_f32 v18, v18, v20, v21", "fma", "v18 v20 v21", "v18", est(1)),
      row(0x86d0L, "s_cbranch_scc1 65499", "-", "scc", "", est(1))
    ),
    "ctl_f16_extra4" -> Vec(
      row(0x8240L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x8248L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x8250L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x8258L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x8260L, "v_fma_f32 v7, v7, v20, v21", "fma", "v7 v20 v21", "v7", est(1)),
      row(0x8268L, "v_fma_f32 v8, v8, v20, v21", "fma", "v8 v20 v21", "v8", est(1)),
      row(0x8270L, "v_fma_f32 v9, v9, v20, v21", "fma", "v9 v20 v21", "v9", est(1)),
      row(0x8278L, "v_fma_f32 v10, v10, v20, v21", "fma", "v10 v20 v21", "v10", est(1)),
      row(0x8280L, "v_fma_f32 v11, v11, v20, v21", "fma", "v11 v20 v21", "v11", est(1)),
      row(0x8288L, "v_fma_f32 v12, v12, v20, v21", "fma", "v12 v20 v21", "v12", est(1)),
      row(0x8290L, "v_fma_f32 v13, v13, v20, v21", "fma", "v13 v20 v21", "v13", est(1)),
      row(0x8298L, "v_fma_f32 v14, v14, v20, v21", "fma", "v14 v20 v21", "v14", est(1)),
      row(0x82a0L, "v_fma_f32 v15, v15, v20, v21", "fma", "v15 v20 v21", "v15", est(1)),
      row(0x82a8L, "v_fma_f32 v16, v16, v20, v21", "fma", "v16 v20 v21", "v16", est(1)),
      row(0x82b0L, "v_fma_f32 v17, v17, v20, v21", "fma", "v17 v20 v21", "v17", est(1)),
      row(0x82b8L, "v_fma_f32 v18, v18, v20, v21", "fma", "v18 v20 v21", "v18", est(1)),
      row(0x82c0L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x82c4L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x82c8L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x82ccL, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x82d0L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x82d4L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x82d8L, "s_cbranch_scc1 65497", "-", "scc", "", est(1))
    ),
    "ctl_f16_extra8" -> Vec(
      row(0x8440L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x8448L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x8450L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x8458L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x8460L, "v_fma_f32 v7, v7, v20, v21", "fma", "v7 v20 v21", "v7", est(1)),
      row(0x8468L, "v_fma_f32 v8, v8, v20, v21", "fma", "v8 v20 v21", "v8", est(1)),
      row(0x8470L, "v_fma_f32 v9, v9, v20, v21", "fma", "v9 v20 v21", "v9", est(1)),
      row(0x8478L, "v_fma_f32 v10, v10, v20, v21", "fma", "v10 v20 v21", "v10", est(1)),
      row(0x8480L, "v_fma_f32 v11, v11, v20, v21", "fma", "v11 v20 v21", "v11", est(1)),
      row(0x8488L, "v_fma_f32 v12, v12, v20, v21", "fma", "v12 v20 v21", "v12", est(1)),
      row(0x8490L, "v_fma_f32 v13, v13, v20, v21", "fma", "v13 v20 v21", "v13", est(1)),
      row(0x8498L, "v_fma_f32 v14, v14, v20, v21", "fma", "v14 v20 v21", "v14", est(1)),
      row(0x84a0L, "v_fma_f32 v15, v15, v20, v21", "fma", "v15 v20 v21", "v15", est(1)),
      row(0x84a8L, "v_fma_f32 v16, v16, v20, v21", "fma", "v16 v20 v21", "v16", est(1)),
      row(0x84b0L, "v_fma_f32 v17, v17, v20, v21", "fma", "v17 v20 v21", "v17", est(1)),
      row(0x84b8L, "v_fma_f32 v18, v18, v20, v21", "fma", "v18 v20 v21", "v18", est(1)),
      row(0x84c0L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x84c4L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x84c8L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x84ccL, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x84d0L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x84d4L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x84d8L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x84dcL, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x84e0L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x84e4L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x84e8L, "s_cbranch_scc1 65493", "-", "scc", "", est(1))
    ),
    "ctl_f16_head" -> Vec(
      row(0x8040L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x8044L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x8048L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x8050L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x8058L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x8060L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x8068L, "v_fma_f32 v7, v7, v20, v21", "fma", "v7 v20 v21", "v7", est(1)),
      row(0x8070L, "v_fma_f32 v8, v8, v20, v21", "fma", "v8 v20 v21", "v8", est(1)),
      row(0x8078L, "v_fma_f32 v9, v9, v20, v21", "fma", "v9 v20 v21", "v9", est(1)),
      row(0x8080L, "v_fma_f32 v10, v10, v20, v21", "fma", "v10 v20 v21", "v10", est(1)),
      row(0x8088L, "v_fma_f32 v11, v11, v20, v21", "fma", "v11 v20 v21", "v11", est(1)),
      row(0x8090L, "v_fma_f32 v12, v12, v20, v21", "fma", "v12 v20 v21", "v12", est(1)),
      row(0x8098L, "v_fma_f32 v13, v13, v20, v21", "fma", "v13 v20 v21", "v13", est(1)),
      row(0x80a0L, "v_fma_f32 v14, v14, v20, v21", "fma", "v14 v20 v21", "v14", est(1)),
      row(0x80a8L, "v_fma_f32 v15, v15, v20, v21", "fma", "v15 v20 v21", "v15", est(1)),
      row(0x80b0L, "v_fma_f32 v16, v16, v20, v21", "fma", "v16 v20 v21", "v16", est(1)),
      row(0x80b8L, "v_fma_f32 v17, v17, v20, v21", "fma", "v17 v20 v21", "v17", est(1)),
      row(0x80c0L, "v_fma_f32 v18, v18, v20, v21", "fma", "v18 v20 v21", "v18", est(1)),
      row(0x80c8L, "s_cbranch_scc1 65501", "-", "scc", "", est(1))
    ),
    "ctl_f16_tail" -> Vec(
      row(0x7f40L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x7f48L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x7f50L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x7f58L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x7f60L, "v_fma_f32 v7, v7, v20, v21", "fma", "v7 v20 v21", "v7", est(1)),
      row(0x7f68L, "v_fma_f32 v8, v8, v20, v21", "fma", "v8 v20 v21", "v8", est(1)),
      row(0x7f70L, "v_fma_f32 v9, v9, v20, v21", "fma", "v9 v20 v21", "v9", est(1)),
      row(0x7f78L, "v_fma_f32 v10, v10, v20, v21", "fma", "v10 v20 v21", "v10", est(1)),
      row(0x7f80L, "v_fma_f32 v11, v11, v20, v21", "fma", "v11 v20 v21", "v11", est(1)),
      row(0x7f88L, "v_fma_f32 v12, v12, v20, v21", "fma", "v12 v20 v21", "v12", est(1)),
      row(0x7f90L, "v_fma_f32 v13, v13, v20, v21", "fma", "v13 v20 v21", "v13", est(1)),
      row(0x7f98L, "v_fma_f32 v14, v14, v20, v21", "fma", "v14 v20 v21", "v14", est(1)),
      row(0x7fa0L, "v_fma_f32 v15, v15, v20, v21", "fma", "v15 v20 v21", "v15", est(1)),
      row(0x7fa8L, "v_fma_f32 v16, v16, v20, v21", "fma", "v16 v20 v21", "v16", est(1)),
      row(0x7fb0L, "v_fma_f32 v17, v17, v20, v21", "fma", "v17 v20 v21", "v17", est(1)),
      row(0x7fb8L, "v_fma_f32 v18, v18, v20, v21", "fma", "v18 v20 v21", "v18", est(1)),
      row(0x7fc0L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x7fc4L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x7fc8L, "s_cbranch_scc1 65501", "-", "scc", "", est(1))
    ),
    "ctl_f16_through" -> Vec(
      row(0x8740L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x8748L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x8750L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x8758L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x8760L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x8764L, "v_fma_f32 v7, v7, v20, v21", "fma", "v7 v20 v21", "v7", est(1)),
      row(0x876cL, "v_fma_f32 v8, v8, v20, v21", "fma", "v8 v20 v21", "v8", est(1)),
      row(0x8774L, "v_fma_f32 v9, v9, v20, v21", "fma", "v9 v20 v21", "v9", est(1)),
      row(0x877cL, "v_fma_f32 v10, v10, v20, v21", "fma", "v10 v20 v21", "v10", est(1)),
      row(0x8784L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x8788L, "v_fma_f32 v11, v11, v20, v21", "fma", "v11 v20 v21", "v11", est(1)),
      row(0x8790L, "v_fma_f32 v12, v12, v20, v21", "fma", "v12 v20 v21", "v12", est(1)),
      row(0x8798L, "v_fma_f32 v13, v13, v20, v21", "fma", "v13 v20 v21", "v13", est(1)),
      row(0x87a0L, "v_fma_f32 v14, v14, v20, v21", "fma", "v14 v20 v21", "v14", est(1)),
      row(0x87a8L, "v_fma_f32 v15, v15, v20, v21", "fma", "v15 v20 v21", "v15", est(1)),
      row(0x87b0L, "v_fma_f32 v16, v16, v20, v21", "fma", "v16 v20 v21", "v16", est(1)),
      row(0x87b8L, "v_fma_f32 v17, v17, v20, v21", "fma", "v17 v20 v21", "v17", est(1)),
      row(0x87c0L, "v_fma_f32 v18, v18, v20, v21", "fma", "v18 v20 v21", "v18", est(1)),
      row(0x87c8L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x87ccL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x87d0L, "s_cbranch_scc1 65499", "-", "scc", "", est(1))
    ),
    "ctl_f16_unroll2" -> Vec(
      row(0x8840L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x8848L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x8850L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x8858L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x8860L, "v_fma_f32 v7, v7, v20, v21", "fma", "v7 v20 v21", "v7", est(1)),
      row(0x8868L, "v_fma_f32 v8, v8, v20, v21", "fma", "v8 v20 v21", "v8", est(1)),
      row(0x8870L, "v_fma_f32 v9, v9, v20, v21", "fma", "v9 v20 v21", "v9", est(1)),
      row(0x8878L, "v_fma_f32 v10, v10, v20, v21", "fma", "v10 v20 v21", "v10", est(1)),
      row(0x8880L, "v_fma_f32 v11, v11, v20, v21", "fma", "v11 v20 v21", "v11", est(1)),
      row(0x8888L, "v_fma_f32 v12, v12, v20, v21", "fma", "v12 v20 v21", "v12", est(1)),
      row(0x8890L, "v_fma_f32 v13, v13, v20, v21", "fma", "v13 v20 v21", "v13", est(1)),
      row(0x8898L, "v_fma_f32 v14, v14, v20, v21", "fma", "v14 v20 v21", "v14", est(1)),
      row(0x88a0L, "v_fma_f32 v15, v15, v20, v21", "fma", "v15 v20 v21", "v15", est(1)),
      row(0x88a8L, "v_fma_f32 v16, v16, v20, v21", "fma", "v16 v20 v21", "v16", est(1)),
      row(0x88b0L, "v_fma_f32 v17, v17, v20, v21", "fma", "v17 v20 v21", "v17", est(1)),
      row(0x88b8L, "v_fma_f32 v18, v18, v20, v21", "fma", "v18 v20 v21", "v18", est(1)),
      row(0x88c0L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x88c8L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x88d0L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x88d8L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x88e0L, "v_fma_f32 v7, v7, v20, v21", "fma", "v7 v20 v21", "v7", est(1)),
      row(0x88e8L, "v_fma_f32 v8, v8, v20, v21", "fma", "v8 v20 v21", "v8", est(1)),
      row(0x88f0L, "v_fma_f32 v9, v9, v20, v21", "fma", "v9 v20 v21", "v9", est(1)),
      row(0x88f8L, "v_fma_f32 v10, v10, v20, v21", "fma", "v10 v20 v21", "v10", est(1)),
      row(0x8900L, "v_fma_f32 v11, v11, v20, v21", "fma", "v11 v20 v21", "v11", est(1)),
      row(0x8908L, "v_fma_f32 v12, v12, v20, v21", "fma", "v12 v20 v21", "v12", est(1)),
      row(0x8910L, "v_fma_f32 v13, v13, v20, v21", "fma", "v13 v20 v21", "v13", est(1)),
      row(0x8918L, "v_fma_f32 v14, v14, v20, v21", "fma", "v14 v20 v21", "v14", est(1)),
      row(0x8920L, "v_fma_f32 v15, v15, v20, v21", "fma", "v15 v20 v21", "v15", est(1)),
      row(0x8928L, "v_fma_f32 v16, v16, v20, v21", "fma", "v16 v20 v21", "v16", est(1)),
      row(0x8930L, "v_fma_f32 v17, v17, v20, v21", "fma", "v17 v20 v21", "v17", est(1)),
      row(0x8938L, "v_fma_f32 v18, v18, v20, v21", "fma", "v18 v20 v21", "v18", est(1)),
      row(0x8940L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x8944L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x8948L, "s_cbranch_scc1 65469", "-", "scc", "", est(1))
    ),
    "ctl_f16_unroll4" -> Vec(
      row(0x8a40L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x8a48L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x8a50L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x8a58L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x8a60L, "v_fma_f32 v7, v7, v20, v21", "fma", "v7 v20 v21", "v7", est(1)),
      row(0x8a68L, "v_fma_f32 v8, v8, v20, v21", "fma", "v8 v20 v21", "v8", est(1)),
      row(0x8a70L, "v_fma_f32 v9, v9, v20, v21", "fma", "v9 v20 v21", "v9", est(1)),
      row(0x8a78L, "v_fma_f32 v10, v10, v20, v21", "fma", "v10 v20 v21", "v10", est(1)),
      row(0x8a80L, "v_fma_f32 v11, v11, v20, v21", "fma", "v11 v20 v21", "v11", est(1)),
      row(0x8a88L, "v_fma_f32 v12, v12, v20, v21", "fma", "v12 v20 v21", "v12", est(1)),
      row(0x8a90L, "v_fma_f32 v13, v13, v20, v21", "fma", "v13 v20 v21", "v13", est(1)),
      row(0x8a98L, "v_fma_f32 v14, v14, v20, v21", "fma", "v14 v20 v21", "v14", est(1)),
      row(0x8aa0L, "v_fma_f32 v15, v15, v20, v21", "fma", "v15 v20 v21", "v15", est(1)),
      row(0x8aa8L, "v_fma_f32 v16, v16, v20, v21", "fma", "v16 v20 v21", "v16", est(1)),
      row(0x8ab0L, "v_fma_f32 v17, v17, v20, v21", "fma", "v17 v20 v21", "v17", est(1)),
      row(0x8ab8L, "v_fma_f32 v18, v18, v20, v21", "fma", "v18 v20 v21", "v18", est(1)),
      row(0x8ac0L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x8ac8L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x8ad0L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x8ad8L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x8ae0L, "v_fma_f32 v7, v7, v20, v21", "fma", "v7 v20 v21", "v7", est(1)),
      row(0x8ae8L, "v_fma_f32 v8, v8, v20, v21", "fma", "v8 v20 v21", "v8", est(1)),
      row(0x8af0L, "v_fma_f32 v9, v9, v20, v21", "fma", "v9 v20 v21", "v9", est(1)),
      row(0x8af8L, "v_fma_f32 v10, v10, v20, v21", "fma", "v10 v20 v21", "v10", est(1)),
      row(0x8b00L, "v_fma_f32 v11, v11, v20, v21", "fma", "v11 v20 v21", "v11", est(1)),
      row(0x8b08L, "v_fma_f32 v12, v12, v20, v21", "fma", "v12 v20 v21", "v12", est(1)),
      row(0x8b10L, "v_fma_f32 v13, v13, v20, v21", "fma", "v13 v20 v21", "v13", est(1)),
      row(0x8b18L, "v_fma_f32 v14, v14, v20, v21", "fma", "v14 v20 v21", "v14", est(1)),
      row(0x8b20L, "v_fma_f32 v15, v15, v20, v21", "fma", "v15 v20 v21", "v15", est(1)),
      row(0x8b28L, "v_fma_f32 v16, v16, v20, v21", "fma", "v16 v20 v21", "v16", est(1)),
      row(0x8b30L, "v_fma_f32 v17, v17, v20, v21", "fma", "v17 v20 v21", "v17", est(1)),
      row(0x8b38L, "v_fma_f32 v18, v18, v20, v21", "fma", "v18 v20 v21", "v18", est(1)),
      row(0x8b40L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x8b48L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x8b50L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x8b58L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x8b60L, "v_fma_f32 v7, v7, v20, v21", "fma", "v7 v20 v21", "v7", est(1)),
      row(0x8b68L, "v_fma_f32 v8, v8, v20, v21", "fma", "v8 v20 v21", "v8", est(1)),
      row(0x8b70L, "v_fma_f32 v9, v9, v20, v21", "fma", "v9 v20 v21", "v9", est(1)),
      row(0x8b78L, "v_fma_f32 v10, v10, v20, v21", "fma", "v10 v20 v21", "v10", est(1)),
      row(0x8b80L, "v_fma_f32 v11, v11, v20, v21", "fma", "v11 v20 v21", "v11", est(1)),
      row(0x8b88L, "v_fma_f32 v12, v12, v20, v21", "fma", "v12 v20 v21", "v12", est(1)),
      row(0x8b90L, "v_fma_f32 v13, v13, v20, v21", "fma", "v13 v20 v21", "v13", est(1)),
      row(0x8b98L, "v_fma_f32 v14, v14, v20, v21", "fma", "v14 v20 v21", "v14", est(1)),
      row(0x8ba0L, "v_fma_f32 v15, v15, v20, v21", "fma", "v15 v20 v21", "v15", est(1)),
      row(0x8ba8L, "v_fma_f32 v16, v16, v20, v21", "fma", "v16 v20 v21", "v16", est(1)),
      row(0x8bb0L, "v_fma_f32 v17, v17, v20, v21", "fma", "v17 v20 v21", "v17", est(1)),
      row(0x8bb8L, "v_fma_f32 v18, v18, v20, v21", "fma", "v18 v20 v21", "v18", est(1)),
      row(0x8bc0L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x8bc8L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x8bd0L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x8bd8L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x8be0L, "v_fma_f32 v7, v7, v20, v21", "fma", "v7 v20 v21", "v7", est(1)),
      row(0x8be8L, "v_fma_f32 v8, v8, v20, v21", "fma", "v8 v20 v21", "v8", est(1)),
      row(0x8bf0L, "v_fma_f32 v9, v9, v20, v21", "fma", "v9 v20 v21", "v9", est(1)),
      row(0x8bf8L, "v_fma_f32 v10, v10, v20, v21", "fma", "v10 v20 v21", "v10", est(1)),
      row(0x8c00L, "v_fma_f32 v11, v11, v20, v21", "fma", "v11 v20 v21", "v11", est(1)),
      row(0x8c08L, "v_fma_f32 v12, v12, v20, v21", "fma", "v12 v20 v21", "v12", est(1)),
      row(0x8c10L, "v_fma_f32 v13, v13, v20, v21", "fma", "v13 v20 v21", "v13", est(1)),
      row(0x8c18L, "v_fma_f32 v14, v14, v20, v21", "fma", "v14 v20 v21", "v14", est(1)),
      row(0x8c20L, "v_fma_f32 v15, v15, v20, v21", "fma", "v15 v20 v21", "v15", est(1)),
      row(0x8c28L, "v_fma_f32 v16, v16, v20, v21", "fma", "v16 v20 v21", "v16", est(1)),
      row(0x8c30L, "v_fma_f32 v17, v17, v20, v21", "fma", "v17 v20 v21", "v17", est(1)),
      row(0x8c38L, "v_fma_f32 v18, v18, v20, v21", "fma", "v18 v20 v21", "v18", est(1)),
      row(0x8c40L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x8c44L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x8c48L, "s_cbranch_scc1 65405", "-", "scc", "", est(1))
    ),
    "ctl_mufu8_head" -> Vec(
      row(0xa740L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xa744L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xa748L, "v_rcp_f32_e32 v3, v3", "mufu", "v3", "v3", est(1)),
      row(0xa74cL, "v_rcp_f32_e32 v4, v4", "mufu", "v4", "v4", est(1)),
      row(0xa750L, "v_rcp_f32_e32 v5, v5", "mufu", "v5", "v5", est(1)),
      row(0xa754L, "v_rcp_f32_e32 v6, v6", "mufu", "v6", "v6", est(1)),
      row(0xa758L, "v_rcp_f32_e32 v7, v7", "mufu", "v7", "v7", est(1)),
      row(0xa75cL, "v_rcp_f32_e32 v8, v8", "mufu", "v8", "v8", est(1)),
      row(0xa760L, "v_rcp_f32_e32 v9, v9", "mufu", "v9", "v9", est(1)),
      row(0xa764L, "v_rcp_f32_e32 v10, v10", "mufu", "v10", "v10", est(1)),
      row(0xa768L, "s_cbranch_scc1 65525", "-", "scc", "", est(1))
    ),
    "ctl_mufu8_tail" -> Vec(
      row(0xa640L, "v_rcp_f32_e32 v3, v3", "mufu", "v3", "v3", est(1)),
      row(0xa644L, "v_rcp_f32_e32 v4, v4", "mufu", "v4", "v4", est(1)),
      row(0xa648L, "v_rcp_f32_e32 v5, v5", "mufu", "v5", "v5", est(1)),
      row(0xa64cL, "v_rcp_f32_e32 v6, v6", "mufu", "v6", "v6", est(1)),
      row(0xa650L, "v_rcp_f32_e32 v7, v7", "mufu", "v7", "v7", est(1)),
      row(0xa654L, "v_rcp_f32_e32 v8, v8", "mufu", "v8", "v8", est(1)),
      row(0xa658L, "v_rcp_f32_e32 v9, v9", "mufu", "v9", "v9", est(1)),
      row(0xa65cL, "v_rcp_f32_e32 v10, v10", "mufu", "v10", "v10", est(1)),
      row(0xa660L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xa664L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xa668L, "s_cbranch_scc1 65525", "-", "scc", "", est(1))
    ),
    "ctl_mufu8_unroll2" -> Vec(
      row(0xa840L, "v_rcp_f32_e32 v3, v3", "mufu", "v3", "v3", est(1)),
      row(0xa844L, "v_rcp_f32_e32 v4, v4", "mufu", "v4", "v4", est(1)),
      row(0xa848L, "v_rcp_f32_e32 v5, v5", "mufu", "v5", "v5", est(1)),
      row(0xa84cL, "v_rcp_f32_e32 v6, v6", "mufu", "v6", "v6", est(1)),
      row(0xa850L, "v_rcp_f32_e32 v7, v7", "mufu", "v7", "v7", est(1)),
      row(0xa854L, "v_rcp_f32_e32 v8, v8", "mufu", "v8", "v8", est(1)),
      row(0xa858L, "v_rcp_f32_e32 v9, v9", "mufu", "v9", "v9", est(1)),
      row(0xa85cL, "v_rcp_f32_e32 v10, v10", "mufu", "v10", "v10", est(1)),
      row(0xa860L, "v_rcp_f32_e32 v3, v3", "mufu", "v3", "v3", est(1)),
      row(0xa864L, "v_rcp_f32_e32 v4, v4", "mufu", "v4", "v4", est(1)),
      row(0xa868L, "v_rcp_f32_e32 v5, v5", "mufu", "v5", "v5", est(1)),
      row(0xa86cL, "v_rcp_f32_e32 v6, v6", "mufu", "v6", "v6", est(1)),
      row(0xa870L, "v_rcp_f32_e32 v7, v7", "mufu", "v7", "v7", est(1)),
      row(0xa874L, "v_rcp_f32_e32 v8, v8", "mufu", "v8", "v8", est(1)),
      row(0xa878L, "v_rcp_f32_e32 v9, v9", "mufu", "v9", "v9", est(1)),
      row(0xa87cL, "v_rcp_f32_e32 v10, v10", "mufu", "v10", "v10", est(1)),
      row(0xa880L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xa884L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xa888L, "s_cbranch_scc1 65517", "-", "scc", "", est(1))
    ),
    "layout_d2_a0" -> Vec(
      row(
        0x9e40L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0x9e48L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(0x9e50L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x9e54L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x9e58L, "s_cbranch_scc1 65529", "-", "scc", "", est(1))
    ),
    "layout_d2_a16" -> Vec(
      row(
        0xa050L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0xa058L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(0xa060L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xa064L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xa068L, "s_cbranch_scc1 65529", "-", "scc", "", est(1))
    ),
    "layout_d2_a24" -> Vec(
      row(
        0xa158L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0xa160L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(0xa168L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xa16cL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xa170L, "s_cbranch_scc1 65529", "-", "scc", "", est(1))
    ),
    "layout_d2_a32" -> Vec(
      row(
        0xa260L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0xa268L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(0xa270L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xa274L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xa278L, "s_cbranch_scc1 65529", "-", "scc", "", est(1))
    ),
    "layout_d2_a40" -> Vec(
      row(
        0xa368L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0xa370L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(0xa378L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xa37cL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xa380L, "s_cbranch_scc1 65529", "-", "scc", "", est(1))
    ),
    "layout_d2_a48" -> Vec(
      row(
        0xa470L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0xa478L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(0xa480L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xa484L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xa488L, "s_cbranch_scc1 65529", "-", "scc", "", est(1))
    ),
    "layout_d2_a56" -> Vec(
      row(
        0xa578L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0xa580L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(0xa588L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xa58cL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xa590L, "s_cbranch_scc1 65529", "-", "scc", "", est(1))
    ),
    "layout_d2_a8" -> Vec(
      row(
        0x9f48L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0x9f50L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(0x9f58L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x9f5cL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x9f60L, "s_cbranch_scc1 65529", "-", "scc", "", est(1))
    ),
    "layout_f4_a0" -> Vec(
      row(0x8d40L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x8d48L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x8d50L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x8d58L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x8d60L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x8d64L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x8d68L, "s_cbranch_scc1 65525", "-", "scc", "", est(1))
    ),
    "layout_f4_a16" -> Vec(
      row(0x8f50L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x8f58L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x8f60L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x8f68L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x8f70L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x8f74L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x8f78L, "s_cbranch_scc1 65525", "-", "scc", "", est(1))
    ),
    "layout_f4_a24" -> Vec(
      row(0x9058L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x9060L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x9068L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x9070L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x9078L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x907cL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x9080L, "s_cbranch_scc1 65525", "-", "scc", "", est(1))
    ),
    "layout_f4_a32" -> Vec(
      row(0x9160L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x9168L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x9170L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x9178L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x9180L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x9184L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x9188L, "s_cbranch_scc1 65525", "-", "scc", "", est(1))
    ),
    "layout_f4_a40" -> Vec(
      row(0x9268L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x9270L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x9278L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x9280L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x9288L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x928cL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x9290L, "s_cbranch_scc1 65525", "-", "scc", "", est(1))
    ),
    "layout_f4_a48" -> Vec(
      row(0x9370L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x9378L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x9380L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x9388L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x9390L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x9394L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x9398L, "s_cbranch_scc1 65525", "-", "scc", "", est(1))
    ),
    "layout_f4_a56" -> Vec(
      row(0x9478L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x9480L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x9488L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x9490L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x9498L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x949cL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x94a0L, "s_cbranch_scc1 65525", "-", "scc", "", est(1))
    ),
    "layout_f4_a8" -> Vec(
      row(0x8e48L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x8e50L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x8e58L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x8e60L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x8e68L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x8e6cL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x8e70L, "s_cbranch_scc1 65525", "-", "scc", "", est(1))
    ),
    "layout_m4_a0" -> Vec(
      row(0xa940L, "v_rcp_f32_e32 v3, v3", "mufu", "v3", "v3", est(1)),
      row(0xa944L, "v_rcp_f32_e32 v4, v4", "mufu", "v4", "v4", est(1)),
      row(0xa948L, "v_rcp_f32_e32 v5, v5", "mufu", "v5", "v5", est(1)),
      row(0xa94cL, "v_rcp_f32_e32 v6, v6", "mufu", "v6", "v6", est(1)),
      row(0xa950L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xa954L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xa958L, "s_cbranch_scc1 65529", "-", "scc", "", est(1))
    ),
    "layout_m4_a40" -> Vec(
      row(0xaa68L, "v_rcp_f32_e32 v3, v3", "mufu", "v3", "v3", est(1)),
      row(0xaa6cL, "v_rcp_f32_e32 v4, v4", "mufu", "v4", "v4", est(1)),
      row(0xaa70L, "v_rcp_f32_e32 v5, v5", "mufu", "v5", "v5", est(1)),
      row(0xaa74L, "v_rcp_f32_e32 v6, v6", "mufu", "v6", "v6", est(1)),
      row(0xaa78L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xaa7cL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xaa80L, "s_cbranch_scc1 65529", "-", "scc", "", est(1))
    )
  )

  val gfx1034: Map[String, Vec[Row]] = Map(
    "ctl_dfma1_tail" -> Vec(
      row(
        0x9c40L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(0x9c48L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x9c4cL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x9c50L, "s_cbranch_scc1 65531", "-", "scc", "", est(1))
    ),
    "ctl_dfma2_tail" -> Vec(
      row(
        0x9d40L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0x9d48L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(0x9d50L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x9d54L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x9d58L, "s_cbranch_scc1 65529", "-", "scc", "", est(1))
    ),
    "ctl_dfma3_tail" -> Vec(
      row(
        0x9e40L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0x9e48L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(
        0x9e50L,
        "v_fma_f64 v[8:9], v[8:9], v[20:21], v[22:23]",
        "fp64",
        "v[8:9] v[20:21] v[22:23]",
        "v[8:9]",
        est(1)
      ),
      row(0x9e58L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x9e5cL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x9e60L, "s_cbranch_scc1 65527", "-", "scc", "", est(1))
    ),
    "ctl_dfma4_extra4" -> Vec(
      row(
        0x9a40L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0x9a48L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(
        0x9a50L,
        "v_fma_f64 v[8:9], v[8:9], v[20:21], v[22:23]",
        "fp64",
        "v[8:9] v[20:21] v[22:23]",
        "v[8:9]",
        est(1)
      ),
      row(
        0x9a58L,
        "v_fma_f64 v[10:11], v[10:11], v[20:21], v[22:23]",
        "fp64",
        "v[10:11] v[20:21] v[22:23]",
        "v[10:11]",
        est(1)
      ),
      row(0x9a60L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x9a64L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x9a68L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x9a6cL, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x9a70L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x9a74L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x9a78L, "s_cbranch_scc1 65521", "-", "scc", "", est(1))
    ),
    "ctl_dfma4_extra8" -> Vec(
      row(
        0x9b40L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0x9b48L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(
        0x9b50L,
        "v_fma_f64 v[8:9], v[8:9], v[20:21], v[22:23]",
        "fp64",
        "v[8:9] v[20:21] v[22:23]",
        "v[8:9]",
        est(1)
      ),
      row(
        0x9b58L,
        "v_fma_f64 v[10:11], v[10:11], v[20:21], v[22:23]",
        "fp64",
        "v[10:11] v[20:21] v[22:23]",
        "v[10:11]",
        est(1)
      ),
      row(0x9b60L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x9b64L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x9b68L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x9b6cL, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x9b70L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x9b74L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x9b78L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x9b7cL, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x9b80L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x9b84L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x9b88L, "s_cbranch_scc1 65517", "-", "scc", "", est(1))
    ),
    "ctl_dfma4_head" -> Vec(
      row(0x9940L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x9944L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(
        0x9948L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0x9950L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(
        0x9958L,
        "v_fma_f64 v[8:9], v[8:9], v[20:21], v[22:23]",
        "fp64",
        "v[8:9] v[20:21] v[22:23]",
        "v[8:9]",
        est(1)
      ),
      row(
        0x9960L,
        "v_fma_f64 v[10:11], v[10:11], v[20:21], v[22:23]",
        "fp64",
        "v[10:11] v[20:21] v[22:23]",
        "v[10:11]",
        est(1)
      ),
      row(0x9968L, "s_cbranch_scc1 65525", "-", "scc", "", est(1))
    ),
    "ctl_dfma4_tail" -> Vec(
      row(
        0x9840L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0x9848L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(
        0x9850L,
        "v_fma_f64 v[8:9], v[8:9], v[20:21], v[22:23]",
        "fp64",
        "v[8:9] v[20:21] v[22:23]",
        "v[8:9]",
        est(1)
      ),
      row(
        0x9858L,
        "v_fma_f64 v[10:11], v[10:11], v[20:21], v[22:23]",
        "fp64",
        "v[10:11] v[20:21] v[22:23]",
        "v[10:11]",
        est(1)
      ),
      row(0x9860L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x9864L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x9868L, "s_cbranch_scc1 65525", "-", "scc", "", est(1))
    ),
    "ctl_dfma4_unroll2" -> Vec(
      row(
        0xa040L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0xa048L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(
        0xa050L,
        "v_fma_f64 v[8:9], v[8:9], v[20:21], v[22:23]",
        "fp64",
        "v[8:9] v[20:21] v[22:23]",
        "v[8:9]",
        est(1)
      ),
      row(
        0xa058L,
        "v_fma_f64 v[10:11], v[10:11], v[20:21], v[22:23]",
        "fp64",
        "v[10:11] v[20:21] v[22:23]",
        "v[10:11]",
        est(1)
      ),
      row(
        0xa060L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0xa068L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(
        0xa070L,
        "v_fma_f64 v[8:9], v[8:9], v[20:21], v[22:23]",
        "fp64",
        "v[8:9] v[20:21] v[22:23]",
        "v[8:9]",
        est(1)
      ),
      row(
        0xa078L,
        "v_fma_f64 v[10:11], v[10:11], v[20:21], v[22:23]",
        "fp64",
        "v[10:11] v[20:21] v[22:23]",
        "v[10:11]",
        est(1)
      ),
      row(0xa080L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xa084L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xa088L, "s_cbranch_scc1 65517", "-", "scc", "", est(1))
    ),
    "ctl_dfma6_tail" -> Vec(
      row(
        0x9f40L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0x9f48L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(
        0x9f50L,
        "v_fma_f64 v[8:9], v[8:9], v[20:21], v[22:23]",
        "fp64",
        "v[8:9] v[20:21] v[22:23]",
        "v[8:9]",
        est(1)
      ),
      row(
        0x9f58L,
        "v_fma_f64 v[10:11], v[10:11], v[20:21], v[22:23]",
        "fp64",
        "v[10:11] v[20:21] v[22:23]",
        "v[10:11]",
        est(1)
      ),
      row(
        0x9f60L,
        "v_fma_f64 v[12:13], v[12:13], v[20:21], v[22:23]",
        "fp64",
        "v[12:13] v[20:21] v[22:23]",
        "v[12:13]",
        est(1)
      ),
      row(
        0x9f68L,
        "v_fma_f64 v[14:15], v[14:15], v[20:21], v[22:23]",
        "fp64",
        "v[14:15] v[20:21] v[22:23]",
        "v[14:15]",
        est(1)
      ),
      row(0x9f70L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x9f74L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x9f78L, "s_cbranch_scc1 65521", "-", "scc", "", est(1))
    ),
    "ctl_f16_extra2" -> Vec(
      row(0x8140L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x8148L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x8150L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x8158L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x8160L, "v_fma_f32 v7, v7, v20, v21", "fma", "v7 v20 v21", "v7", est(1)),
      row(0x8168L, "v_fma_f32 v8, v8, v20, v21", "fma", "v8 v20 v21", "v8", est(1)),
      row(0x8170L, "v_fma_f32 v9, v9, v20, v21", "fma", "v9 v20 v21", "v9", est(1)),
      row(0x8178L, "v_fma_f32 v10, v10, v20, v21", "fma", "v10 v20 v21", "v10", est(1)),
      row(0x8180L, "v_fma_f32 v11, v11, v20, v21", "fma", "v11 v20 v21", "v11", est(1)),
      row(0x8188L, "v_fma_f32 v12, v12, v20, v21", "fma", "v12 v20 v21", "v12", est(1)),
      row(0x8190L, "v_fma_f32 v13, v13, v20, v21", "fma", "v13 v20 v21", "v13", est(1)),
      row(0x8198L, "v_fma_f32 v14, v14, v20, v21", "fma", "v14 v20 v21", "v14", est(1)),
      row(0x81a0L, "v_fma_f32 v15, v15, v20, v21", "fma", "v15 v20 v21", "v15", est(1)),
      row(0x81a8L, "v_fma_f32 v16, v16, v20, v21", "fma", "v16 v20 v21", "v16", est(1)),
      row(0x81b0L, "v_fma_f32 v17, v17, v20, v21", "fma", "v17 v20 v21", "v17", est(1)),
      row(0x81b8L, "v_fma_f32 v18, v18, v20, v21", "fma", "v18 v20 v21", "v18", est(1)),
      row(0x81c0L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x81c4L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x81c8L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x81ccL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x81d0L, "s_cbranch_scc1 65499", "-", "scc", "", est(1))
    ),
    "ctl_f16_extra2_head" -> Vec(
      row(0x8740L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x8744L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x8748L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x874cL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x8750L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x8758L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x8760L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x8768L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x8770L, "v_fma_f32 v7, v7, v20, v21", "fma", "v7 v20 v21", "v7", est(1)),
      row(0x8778L, "v_fma_f32 v8, v8, v20, v21", "fma", "v8 v20 v21", "v8", est(1)),
      row(0x8780L, "v_fma_f32 v9, v9, v20, v21", "fma", "v9 v20 v21", "v9", est(1)),
      row(0x8788L, "v_fma_f32 v10, v10, v20, v21", "fma", "v10 v20 v21", "v10", est(1)),
      row(0x8790L, "v_fma_f32 v11, v11, v20, v21", "fma", "v11 v20 v21", "v11", est(1)),
      row(0x8798L, "v_fma_f32 v12, v12, v20, v21", "fma", "v12 v20 v21", "v12", est(1)),
      row(0x87a0L, "v_fma_f32 v13, v13, v20, v21", "fma", "v13 v20 v21", "v13", est(1)),
      row(0x87a8L, "v_fma_f32 v14, v14, v20, v21", "fma", "v14 v20 v21", "v14", est(1)),
      row(0x87b0L, "v_fma_f32 v15, v15, v20, v21", "fma", "v15 v20 v21", "v15", est(1)),
      row(0x87b8L, "v_fma_f32 v16, v16, v20, v21", "fma", "v16 v20 v21", "v16", est(1)),
      row(0x87c0L, "v_fma_f32 v17, v17, v20, v21", "fma", "v17 v20 v21", "v17", est(1)),
      row(0x87c8L, "v_fma_f32 v18, v18, v20, v21", "fma", "v18 v20 v21", "v18", est(1)),
      row(0x87d0L, "s_cbranch_scc1 65499", "-", "scc", "", est(1))
    ),
    "ctl_f16_extra4" -> Vec(
      row(0x8340L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x8348L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x8350L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x8358L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x8360L, "v_fma_f32 v7, v7, v20, v21", "fma", "v7 v20 v21", "v7", est(1)),
      row(0x8368L, "v_fma_f32 v8, v8, v20, v21", "fma", "v8 v20 v21", "v8", est(1)),
      row(0x8370L, "v_fma_f32 v9, v9, v20, v21", "fma", "v9 v20 v21", "v9", est(1)),
      row(0x8378L, "v_fma_f32 v10, v10, v20, v21", "fma", "v10 v20 v21", "v10", est(1)),
      row(0x8380L, "v_fma_f32 v11, v11, v20, v21", "fma", "v11 v20 v21", "v11", est(1)),
      row(0x8388L, "v_fma_f32 v12, v12, v20, v21", "fma", "v12 v20 v21", "v12", est(1)),
      row(0x8390L, "v_fma_f32 v13, v13, v20, v21", "fma", "v13 v20 v21", "v13", est(1)),
      row(0x8398L, "v_fma_f32 v14, v14, v20, v21", "fma", "v14 v20 v21", "v14", est(1)),
      row(0x83a0L, "v_fma_f32 v15, v15, v20, v21", "fma", "v15 v20 v21", "v15", est(1)),
      row(0x83a8L, "v_fma_f32 v16, v16, v20, v21", "fma", "v16 v20 v21", "v16", est(1)),
      row(0x83b0L, "v_fma_f32 v17, v17, v20, v21", "fma", "v17 v20 v21", "v17", est(1)),
      row(0x83b8L, "v_fma_f32 v18, v18, v20, v21", "fma", "v18 v20 v21", "v18", est(1)),
      row(0x83c0L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x83c4L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x83c8L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x83ccL, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x83d0L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x83d4L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x83d8L, "s_cbranch_scc1 65497", "-", "scc", "", est(1))
    ),
    "ctl_f16_extra8" -> Vec(
      row(0x8540L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x8548L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x8550L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x8558L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x8560L, "v_fma_f32 v7, v7, v20, v21", "fma", "v7 v20 v21", "v7", est(1)),
      row(0x8568L, "v_fma_f32 v8, v8, v20, v21", "fma", "v8 v20 v21", "v8", est(1)),
      row(0x8570L, "v_fma_f32 v9, v9, v20, v21", "fma", "v9 v20 v21", "v9", est(1)),
      row(0x8578L, "v_fma_f32 v10, v10, v20, v21", "fma", "v10 v20 v21", "v10", est(1)),
      row(0x8580L, "v_fma_f32 v11, v11, v20, v21", "fma", "v11 v20 v21", "v11", est(1)),
      row(0x8588L, "v_fma_f32 v12, v12, v20, v21", "fma", "v12 v20 v21", "v12", est(1)),
      row(0x8590L, "v_fma_f32 v13, v13, v20, v21", "fma", "v13 v20 v21", "v13", est(1)),
      row(0x8598L, "v_fma_f32 v14, v14, v20, v21", "fma", "v14 v20 v21", "v14", est(1)),
      row(0x85a0L, "v_fma_f32 v15, v15, v20, v21", "fma", "v15 v20 v21", "v15", est(1)),
      row(0x85a8L, "v_fma_f32 v16, v16, v20, v21", "fma", "v16 v20 v21", "v16", est(1)),
      row(0x85b0L, "v_fma_f32 v17, v17, v20, v21", "fma", "v17 v20 v21", "v17", est(1)),
      row(0x85b8L, "v_fma_f32 v18, v18, v20, v21", "fma", "v18 v20 v21", "v18", est(1)),
      row(0x85c0L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x85c4L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x85c8L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x85ccL, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x85d0L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x85d4L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x85d8L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x85dcL, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x85e0L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x85e4L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x85e8L, "s_cbranch_scc1 65493", "-", "scc", "", est(1))
    ),
    "ctl_f16_head" -> Vec(
      row(0x8040L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x8044L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x8048L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x8050L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x8058L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x8060L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x8068L, "v_fma_f32 v7, v7, v20, v21", "fma", "v7 v20 v21", "v7", est(1)),
      row(0x8070L, "v_fma_f32 v8, v8, v20, v21", "fma", "v8 v20 v21", "v8", est(1)),
      row(0x8078L, "v_fma_f32 v9, v9, v20, v21", "fma", "v9 v20 v21", "v9", est(1)),
      row(0x8080L, "v_fma_f32 v10, v10, v20, v21", "fma", "v10 v20 v21", "v10", est(1)),
      row(0x8088L, "v_fma_f32 v11, v11, v20, v21", "fma", "v11 v20 v21", "v11", est(1)),
      row(0x8090L, "v_fma_f32 v12, v12, v20, v21", "fma", "v12 v20 v21", "v12", est(1)),
      row(0x8098L, "v_fma_f32 v13, v13, v20, v21", "fma", "v13 v20 v21", "v13", est(1)),
      row(0x80a0L, "v_fma_f32 v14, v14, v20, v21", "fma", "v14 v20 v21", "v14", est(1)),
      row(0x80a8L, "v_fma_f32 v15, v15, v20, v21", "fma", "v15 v20 v21", "v15", est(1)),
      row(0x80b0L, "v_fma_f32 v16, v16, v20, v21", "fma", "v16 v20 v21", "v16", est(1)),
      row(0x80b8L, "v_fma_f32 v17, v17, v20, v21", "fma", "v17 v20 v21", "v17", est(1)),
      row(0x80c0L, "v_fma_f32 v18, v18, v20, v21", "fma", "v18 v20 v21", "v18", est(1)),
      row(0x80c8L, "s_cbranch_scc1 65501", "-", "scc", "", est(1))
    ),
    "ctl_f16_tail" -> Vec(
      row(0x7f40L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x7f48L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x7f50L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x7f58L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x7f60L, "v_fma_f32 v7, v7, v20, v21", "fma", "v7 v20 v21", "v7", est(1)),
      row(0x7f68L, "v_fma_f32 v8, v8, v20, v21", "fma", "v8 v20 v21", "v8", est(1)),
      row(0x7f70L, "v_fma_f32 v9, v9, v20, v21", "fma", "v9 v20 v21", "v9", est(1)),
      row(0x7f78L, "v_fma_f32 v10, v10, v20, v21", "fma", "v10 v20 v21", "v10", est(1)),
      row(0x7f80L, "v_fma_f32 v11, v11, v20, v21", "fma", "v11 v20 v21", "v11", est(1)),
      row(0x7f88L, "v_fma_f32 v12, v12, v20, v21", "fma", "v12 v20 v21", "v12", est(1)),
      row(0x7f90L, "v_fma_f32 v13, v13, v20, v21", "fma", "v13 v20 v21", "v13", est(1)),
      row(0x7f98L, "v_fma_f32 v14, v14, v20, v21", "fma", "v14 v20 v21", "v14", est(1)),
      row(0x7fa0L, "v_fma_f32 v15, v15, v20, v21", "fma", "v15 v20 v21", "v15", est(1)),
      row(0x7fa8L, "v_fma_f32 v16, v16, v20, v21", "fma", "v16 v20 v21", "v16", est(1)),
      row(0x7fb0L, "v_fma_f32 v17, v17, v20, v21", "fma", "v17 v20 v21", "v17", est(1)),
      row(0x7fb8L, "v_fma_f32 v18, v18, v20, v21", "fma", "v18 v20 v21", "v18", est(1)),
      row(0x7fc0L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x7fc4L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x7fc8L, "s_cbranch_scc1 65501", "-", "scc", "", est(1))
    ),
    "ctl_f16_through" -> Vec(
      row(0x8940L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x8948L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x8950L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x8958L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x8960L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x8964L, "v_fma_f32 v7, v7, v20, v21", "fma", "v7 v20 v21", "v7", est(1)),
      row(0x896cL, "v_fma_f32 v8, v8, v20, v21", "fma", "v8 v20 v21", "v8", est(1)),
      row(0x8974L, "v_fma_f32 v9, v9, v20, v21", "fma", "v9 v20 v21", "v9", est(1)),
      row(0x897cL, "v_fma_f32 v10, v10, v20, v21", "fma", "v10 v20 v21", "v10", est(1)),
      row(0x8984L, "s_add_i32 s2, s2, 1", "-", "s2", "s2 scc", est(1)),
      row(0x8988L, "v_fma_f32 v11, v11, v20, v21", "fma", "v11 v20 v21", "v11", est(1)),
      row(0x8990L, "v_fma_f32 v12, v12, v20, v21", "fma", "v12 v20 v21", "v12", est(1)),
      row(0x8998L, "v_fma_f32 v13, v13, v20, v21", "fma", "v13 v20 v21", "v13", est(1)),
      row(0x89a0L, "v_fma_f32 v14, v14, v20, v21", "fma", "v14 v20 v21", "v14", est(1)),
      row(0x89a8L, "v_fma_f32 v15, v15, v20, v21", "fma", "v15 v20 v21", "v15", est(1)),
      row(0x89b0L, "v_fma_f32 v16, v16, v20, v21", "fma", "v16 v20 v21", "v16", est(1)),
      row(0x89b8L, "v_fma_f32 v17, v17, v20, v21", "fma", "v17 v20 v21", "v17", est(1)),
      row(0x89c0L, "v_fma_f32 v18, v18, v20, v21", "fma", "v18 v20 v21", "v18", est(1)),
      row(0x89c8L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x89ccL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x89d0L, "s_cbranch_scc1 65499", "-", "scc", "", est(1))
    ),
    "ctl_f16_unroll2" -> Vec(
      row(0x8b40L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x8b48L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x8b50L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x8b58L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x8b60L, "v_fma_f32 v7, v7, v20, v21", "fma", "v7 v20 v21", "v7", est(1)),
      row(0x8b68L, "v_fma_f32 v8, v8, v20, v21", "fma", "v8 v20 v21", "v8", est(1)),
      row(0x8b70L, "v_fma_f32 v9, v9, v20, v21", "fma", "v9 v20 v21", "v9", est(1)),
      row(0x8b78L, "v_fma_f32 v10, v10, v20, v21", "fma", "v10 v20 v21", "v10", est(1)),
      row(0x8b80L, "v_fma_f32 v11, v11, v20, v21", "fma", "v11 v20 v21", "v11", est(1)),
      row(0x8b88L, "v_fma_f32 v12, v12, v20, v21", "fma", "v12 v20 v21", "v12", est(1)),
      row(0x8b90L, "v_fma_f32 v13, v13, v20, v21", "fma", "v13 v20 v21", "v13", est(1)),
      row(0x8b98L, "v_fma_f32 v14, v14, v20, v21", "fma", "v14 v20 v21", "v14", est(1)),
      row(0x8ba0L, "v_fma_f32 v15, v15, v20, v21", "fma", "v15 v20 v21", "v15", est(1)),
      row(0x8ba8L, "v_fma_f32 v16, v16, v20, v21", "fma", "v16 v20 v21", "v16", est(1)),
      row(0x8bb0L, "v_fma_f32 v17, v17, v20, v21", "fma", "v17 v20 v21", "v17", est(1)),
      row(0x8bb8L, "v_fma_f32 v18, v18, v20, v21", "fma", "v18 v20 v21", "v18", est(1)),
      row(0x8bc0L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x8bc8L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x8bd0L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x8bd8L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x8be0L, "v_fma_f32 v7, v7, v20, v21", "fma", "v7 v20 v21", "v7", est(1)),
      row(0x8be8L, "v_fma_f32 v8, v8, v20, v21", "fma", "v8 v20 v21", "v8", est(1)),
      row(0x8bf0L, "v_fma_f32 v9, v9, v20, v21", "fma", "v9 v20 v21", "v9", est(1)),
      row(0x8bf8L, "v_fma_f32 v10, v10, v20, v21", "fma", "v10 v20 v21", "v10", est(1)),
      row(0x8c00L, "v_fma_f32 v11, v11, v20, v21", "fma", "v11 v20 v21", "v11", est(1)),
      row(0x8c08L, "v_fma_f32 v12, v12, v20, v21", "fma", "v12 v20 v21", "v12", est(1)),
      row(0x8c10L, "v_fma_f32 v13, v13, v20, v21", "fma", "v13 v20 v21", "v13", est(1)),
      row(0x8c18L, "v_fma_f32 v14, v14, v20, v21", "fma", "v14 v20 v21", "v14", est(1)),
      row(0x8c20L, "v_fma_f32 v15, v15, v20, v21", "fma", "v15 v20 v21", "v15", est(1)),
      row(0x8c28L, "v_fma_f32 v16, v16, v20, v21", "fma", "v16 v20 v21", "v16", est(1)),
      row(0x8c30L, "v_fma_f32 v17, v17, v20, v21", "fma", "v17 v20 v21", "v17", est(1)),
      row(0x8c38L, "v_fma_f32 v18, v18, v20, v21", "fma", "v18 v20 v21", "v18", est(1)),
      row(0x8c40L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x8c44L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x8c48L, "s_cbranch_scc1 65469", "-", "scc", "", est(1))
    ),
    "ctl_f16_unroll4" -> Vec(
      row(0x8d40L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x8d48L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x8d50L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x8d58L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x8d60L, "v_fma_f32 v7, v7, v20, v21", "fma", "v7 v20 v21", "v7", est(1)),
      row(0x8d68L, "v_fma_f32 v8, v8, v20, v21", "fma", "v8 v20 v21", "v8", est(1)),
      row(0x8d70L, "v_fma_f32 v9, v9, v20, v21", "fma", "v9 v20 v21", "v9", est(1)),
      row(0x8d78L, "v_fma_f32 v10, v10, v20, v21", "fma", "v10 v20 v21", "v10", est(1)),
      row(0x8d80L, "v_fma_f32 v11, v11, v20, v21", "fma", "v11 v20 v21", "v11", est(1)),
      row(0x8d88L, "v_fma_f32 v12, v12, v20, v21", "fma", "v12 v20 v21", "v12", est(1)),
      row(0x8d90L, "v_fma_f32 v13, v13, v20, v21", "fma", "v13 v20 v21", "v13", est(1)),
      row(0x8d98L, "v_fma_f32 v14, v14, v20, v21", "fma", "v14 v20 v21", "v14", est(1)),
      row(0x8da0L, "v_fma_f32 v15, v15, v20, v21", "fma", "v15 v20 v21", "v15", est(1)),
      row(0x8da8L, "v_fma_f32 v16, v16, v20, v21", "fma", "v16 v20 v21", "v16", est(1)),
      row(0x8db0L, "v_fma_f32 v17, v17, v20, v21", "fma", "v17 v20 v21", "v17", est(1)),
      row(0x8db8L, "v_fma_f32 v18, v18, v20, v21", "fma", "v18 v20 v21", "v18", est(1)),
      row(0x8dc0L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x8dc8L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x8dd0L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x8dd8L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x8de0L, "v_fma_f32 v7, v7, v20, v21", "fma", "v7 v20 v21", "v7", est(1)),
      row(0x8de8L, "v_fma_f32 v8, v8, v20, v21", "fma", "v8 v20 v21", "v8", est(1)),
      row(0x8df0L, "v_fma_f32 v9, v9, v20, v21", "fma", "v9 v20 v21", "v9", est(1)),
      row(0x8df8L, "v_fma_f32 v10, v10, v20, v21", "fma", "v10 v20 v21", "v10", est(1)),
      row(0x8e00L, "v_fma_f32 v11, v11, v20, v21", "fma", "v11 v20 v21", "v11", est(1)),
      row(0x8e08L, "v_fma_f32 v12, v12, v20, v21", "fma", "v12 v20 v21", "v12", est(1)),
      row(0x8e10L, "v_fma_f32 v13, v13, v20, v21", "fma", "v13 v20 v21", "v13", est(1)),
      row(0x8e18L, "v_fma_f32 v14, v14, v20, v21", "fma", "v14 v20 v21", "v14", est(1)),
      row(0x8e20L, "v_fma_f32 v15, v15, v20, v21", "fma", "v15 v20 v21", "v15", est(1)),
      row(0x8e28L, "v_fma_f32 v16, v16, v20, v21", "fma", "v16 v20 v21", "v16", est(1)),
      row(0x8e30L, "v_fma_f32 v17, v17, v20, v21", "fma", "v17 v20 v21", "v17", est(1)),
      row(0x8e38L, "v_fma_f32 v18, v18, v20, v21", "fma", "v18 v20 v21", "v18", est(1)),
      row(0x8e40L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x8e48L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x8e50L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x8e58L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x8e60L, "v_fma_f32 v7, v7, v20, v21", "fma", "v7 v20 v21", "v7", est(1)),
      row(0x8e68L, "v_fma_f32 v8, v8, v20, v21", "fma", "v8 v20 v21", "v8", est(1)),
      row(0x8e70L, "v_fma_f32 v9, v9, v20, v21", "fma", "v9 v20 v21", "v9", est(1)),
      row(0x8e78L, "v_fma_f32 v10, v10, v20, v21", "fma", "v10 v20 v21", "v10", est(1)),
      row(0x8e80L, "v_fma_f32 v11, v11, v20, v21", "fma", "v11 v20 v21", "v11", est(1)),
      row(0x8e88L, "v_fma_f32 v12, v12, v20, v21", "fma", "v12 v20 v21", "v12", est(1)),
      row(0x8e90L, "v_fma_f32 v13, v13, v20, v21", "fma", "v13 v20 v21", "v13", est(1)),
      row(0x8e98L, "v_fma_f32 v14, v14, v20, v21", "fma", "v14 v20 v21", "v14", est(1)),
      row(0x8ea0L, "v_fma_f32 v15, v15, v20, v21", "fma", "v15 v20 v21", "v15", est(1)),
      row(0x8ea8L, "v_fma_f32 v16, v16, v20, v21", "fma", "v16 v20 v21", "v16", est(1)),
      row(0x8eb0L, "v_fma_f32 v17, v17, v20, v21", "fma", "v17 v20 v21", "v17", est(1)),
      row(0x8eb8L, "v_fma_f32 v18, v18, v20, v21", "fma", "v18 v20 v21", "v18", est(1)),
      row(0x8ec0L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x8ec8L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x8ed0L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x8ed8L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x8ee0L, "v_fma_f32 v7, v7, v20, v21", "fma", "v7 v20 v21", "v7", est(1)),
      row(0x8ee8L, "v_fma_f32 v8, v8, v20, v21", "fma", "v8 v20 v21", "v8", est(1)),
      row(0x8ef0L, "v_fma_f32 v9, v9, v20, v21", "fma", "v9 v20 v21", "v9", est(1)),
      row(0x8ef8L, "v_fma_f32 v10, v10, v20, v21", "fma", "v10 v20 v21", "v10", est(1)),
      row(0x8f00L, "v_fma_f32 v11, v11, v20, v21", "fma", "v11 v20 v21", "v11", est(1)),
      row(0x8f08L, "v_fma_f32 v12, v12, v20, v21", "fma", "v12 v20 v21", "v12", est(1)),
      row(0x8f10L, "v_fma_f32 v13, v13, v20, v21", "fma", "v13 v20 v21", "v13", est(1)),
      row(0x8f18L, "v_fma_f32 v14, v14, v20, v21", "fma", "v14 v20 v21", "v14", est(1)),
      row(0x8f20L, "v_fma_f32 v15, v15, v20, v21", "fma", "v15 v20 v21", "v15", est(1)),
      row(0x8f28L, "v_fma_f32 v16, v16, v20, v21", "fma", "v16 v20 v21", "v16", est(1)),
      row(0x8f30L, "v_fma_f32 v17, v17, v20, v21", "fma", "v17 v20 v21", "v17", est(1)),
      row(0x8f38L, "v_fma_f32 v18, v18, v20, v21", "fma", "v18 v20 v21", "v18", est(1)),
      row(0x8f40L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x8f44L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x8f48L, "s_cbranch_scc1 65405", "-", "scc", "", est(1))
    ),
    "ctl_mufu8_head" -> Vec(
      row(0xaa40L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xaa44L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xaa48L, "v_rcp_f32_e32 v3, v3", "mufu", "v3", "v3", est(1)),
      row(0xaa4cL, "v_rcp_f32_e32 v4, v4", "mufu", "v4", "v4", est(1)),
      row(0xaa50L, "v_rcp_f32_e32 v5, v5", "mufu", "v5", "v5", est(1)),
      row(0xaa54L, "v_rcp_f32_e32 v6, v6", "mufu", "v6", "v6", est(1)),
      row(0xaa58L, "v_rcp_f32_e32 v7, v7", "mufu", "v7", "v7", est(1)),
      row(0xaa5cL, "v_rcp_f32_e32 v8, v8", "mufu", "v8", "v8", est(1)),
      row(0xaa60L, "v_rcp_f32_e32 v9, v9", "mufu", "v9", "v9", est(1)),
      row(0xaa64L, "v_rcp_f32_e32 v10, v10", "mufu", "v10", "v10", est(1)),
      row(0xaa68L, "s_cbranch_scc1 65525", "-", "scc", "", est(1))
    ),
    "ctl_mufu8_tail" -> Vec(
      row(0xa940L, "v_rcp_f32_e32 v3, v3", "mufu", "v3", "v3", est(1)),
      row(0xa944L, "v_rcp_f32_e32 v4, v4", "mufu", "v4", "v4", est(1)),
      row(0xa948L, "v_rcp_f32_e32 v5, v5", "mufu", "v5", "v5", est(1)),
      row(0xa94cL, "v_rcp_f32_e32 v6, v6", "mufu", "v6", "v6", est(1)),
      row(0xa950L, "v_rcp_f32_e32 v7, v7", "mufu", "v7", "v7", est(1)),
      row(0xa954L, "v_rcp_f32_e32 v8, v8", "mufu", "v8", "v8", est(1)),
      row(0xa958L, "v_rcp_f32_e32 v9, v9", "mufu", "v9", "v9", est(1)),
      row(0xa95cL, "v_rcp_f32_e32 v10, v10", "mufu", "v10", "v10", est(1)),
      row(0xa960L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xa964L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xa968L, "s_cbranch_scc1 65525", "-", "scc", "", est(1))
    ),
    "ctl_mufu8_unroll2" -> Vec(
      row(0xab40L, "v_rcp_f32_e32 v3, v3", "mufu", "v3", "v3", est(1)),
      row(0xab44L, "v_rcp_f32_e32 v4, v4", "mufu", "v4", "v4", est(1)),
      row(0xab48L, "v_rcp_f32_e32 v5, v5", "mufu", "v5", "v5", est(1)),
      row(0xab4cL, "v_rcp_f32_e32 v6, v6", "mufu", "v6", "v6", est(1)),
      row(0xab50L, "v_rcp_f32_e32 v7, v7", "mufu", "v7", "v7", est(1)),
      row(0xab54L, "v_rcp_f32_e32 v8, v8", "mufu", "v8", "v8", est(1)),
      row(0xab58L, "v_rcp_f32_e32 v9, v9", "mufu", "v9", "v9", est(1)),
      row(0xab5cL, "v_rcp_f32_e32 v10, v10", "mufu", "v10", "v10", est(1)),
      row(0xab60L, "v_rcp_f32_e32 v3, v3", "mufu", "v3", "v3", est(1)),
      row(0xab64L, "v_rcp_f32_e32 v4, v4", "mufu", "v4", "v4", est(1)),
      row(0xab68L, "v_rcp_f32_e32 v5, v5", "mufu", "v5", "v5", est(1)),
      row(0xab6cL, "v_rcp_f32_e32 v6, v6", "mufu", "v6", "v6", est(1)),
      row(0xab70L, "v_rcp_f32_e32 v7, v7", "mufu", "v7", "v7", est(1)),
      row(0xab74L, "v_rcp_f32_e32 v8, v8", "mufu", "v8", "v8", est(1)),
      row(0xab78L, "v_rcp_f32_e32 v9, v9", "mufu", "v9", "v9", est(1)),
      row(0xab7cL, "v_rcp_f32_e32 v10, v10", "mufu", "v10", "v10", est(1)),
      row(0xab80L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xab84L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xab88L, "s_cbranch_scc1 65517", "-", "scc", "", est(1))
    ),
    "layout_d2_a0" -> Vec(
      row(
        0xa140L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0xa148L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(0xa150L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xa154L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xa158L, "s_cbranch_scc1 65529", "-", "scc", "", est(1))
    ),
    "layout_d2_a16" -> Vec(
      row(
        0xa350L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0xa358L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(0xa360L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xa364L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xa368L, "s_cbranch_scc1 65529", "-", "scc", "", est(1))
    ),
    "layout_d2_a24" -> Vec(
      row(
        0xa458L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0xa460L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(0xa468L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xa46cL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xa470L, "s_cbranch_scc1 65529", "-", "scc", "", est(1))
    ),
    "layout_d2_a32" -> Vec(
      row(
        0xa560L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0xa568L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(0xa570L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xa574L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xa578L, "s_cbranch_scc1 65529", "-", "scc", "", est(1))
    ),
    "layout_d2_a40" -> Vec(
      row(
        0xa668L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0xa670L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(0xa678L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xa67cL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xa680L, "s_cbranch_scc1 65529", "-", "scc", "", est(1))
    ),
    "layout_d2_a48" -> Vec(
      row(
        0xa770L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0xa778L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(0xa780L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xa784L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xa788L, "s_cbranch_scc1 65529", "-", "scc", "", est(1))
    ),
    "layout_d2_a56" -> Vec(
      row(
        0xa878L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0xa880L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(0xa888L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xa88cL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xa890L, "s_cbranch_scc1 65529", "-", "scc", "", est(1))
    ),
    "layout_d2_a8" -> Vec(
      row(
        0xa248L,
        "v_fma_f64 v[4:5], v[4:5], v[20:21], v[22:23]",
        "fp64",
        "v[4:5] v[20:21] v[22:23]",
        "v[4:5]",
        est(1)
      ),
      row(
        0xa250L,
        "v_fma_f64 v[6:7], v[6:7], v[20:21], v[22:23]",
        "fp64",
        "v[6:7] v[20:21] v[22:23]",
        "v[6:7]",
        est(1)
      ),
      row(0xa258L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xa25cL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xa260L, "s_cbranch_scc1 65529", "-", "scc", "", est(1))
    ),
    "layout_f4_a0" -> Vec(
      row(0x9040L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x9048L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x9050L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x9058L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x9060L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x9064L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x9068L, "s_cbranch_scc1 65525", "-", "scc", "", est(1))
    ),
    "layout_f4_a16" -> Vec(
      row(0x9250L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x9258L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x9260L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x9268L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x9270L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x9274L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x9278L, "s_cbranch_scc1 65525", "-", "scc", "", est(1))
    ),
    "layout_f4_a24" -> Vec(
      row(0x9358L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x9360L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x9368L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x9370L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x9378L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x937cL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x9380L, "s_cbranch_scc1 65525", "-", "scc", "", est(1))
    ),
    "layout_f4_a32" -> Vec(
      row(0x9460L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x9468L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x9470L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x9478L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x9480L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x9484L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x9488L, "s_cbranch_scc1 65525", "-", "scc", "", est(1))
    ),
    "layout_f4_a40" -> Vec(
      row(0x9568L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x9570L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x9578L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x9580L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x9588L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x958cL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x9590L, "s_cbranch_scc1 65525", "-", "scc", "", est(1))
    ),
    "layout_f4_a48" -> Vec(
      row(0x9670L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x9678L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x9680L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x9688L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x9690L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x9694L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x9698L, "s_cbranch_scc1 65525", "-", "scc", "", est(1))
    ),
    "layout_f4_a56" -> Vec(
      row(0x9778L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x9780L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x9788L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x9790L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x9798L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x979cL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x97a0L, "s_cbranch_scc1 65525", "-", "scc", "", est(1))
    ),
    "layout_f4_a8" -> Vec(
      row(0x9148L, "v_fma_f32 v3, v3, v20, v21", "fma", "v3 v20 v21", "v3", est(1)),
      row(0x9150L, "v_fma_f32 v4, v4, v20, v21", "fma", "v4 v20 v21", "v4", est(1)),
      row(0x9158L, "v_fma_f32 v5, v5, v20, v21", "fma", "v5 v20 v21", "v5", est(1)),
      row(0x9160L, "v_fma_f32 v6, v6, v20, v21", "fma", "v6 v20 v21", "v6", est(1)),
      row(0x9168L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0x916cL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0x9170L, "s_cbranch_scc1 65525", "-", "scc", "", est(1))
    ),
    "layout_m4_a0" -> Vec(
      row(0xac40L, "v_rcp_f32_e32 v3, v3", "mufu", "v3", "v3", est(1)),
      row(0xac44L, "v_rcp_f32_e32 v4, v4", "mufu", "v4", "v4", est(1)),
      row(0xac48L, "v_rcp_f32_e32 v5, v5", "mufu", "v5", "v5", est(1)),
      row(0xac4cL, "v_rcp_f32_e32 v6, v6", "mufu", "v6", "v6", est(1)),
      row(0xac50L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xac54L, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xac58L, "s_cbranch_scc1 65529", "-", "scc", "", est(1))
    ),
    "layout_m4_a40" -> Vec(
      row(0xad68L, "v_rcp_f32_e32 v3, v3", "mufu", "v3", "v3", est(1)),
      row(0xad6cL, "v_rcp_f32_e32 v4, v4", "mufu", "v4", "v4", est(1)),
      row(0xad70L, "v_rcp_f32_e32 v5, v5", "mufu", "v5", "v5", est(1)),
      row(0xad74L, "v_rcp_f32_e32 v6, v6", "mufu", "v6", "v6", est(1)),
      row(0xad78L, "s_add_i32 s0, s0, -1", "-", "s0", "s0 scc", est(1)),
      row(0xad7cL, "s_cmp_lg_u32 s0, 0", "-", "s0", "scc", est(1)),
      row(0xad80L, "s_cbranch_scc1 65529", "-", "scc", "", est(1))
    )
  )

  val gfx1103Cases: Map[String, Double] = Map(
    "ctl_dfma1_tail"      -> 38.34,
    "ctl_dfma2_tail"      -> 64.34,
    "ctl_dfma3_tail"      -> 96.35,
    "ctl_dfma4_extra4"    -> 128.35,
    "ctl_dfma4_extra8"    -> 148.33,
    "ctl_dfma4_head"      -> 128.35,
    "ctl_dfma4_tail"      -> 128.35,
    "ctl_dfma4_unroll2"   -> 263.35,
    "ctl_dfma6_tail"      -> 192.34,
    "ctl_f16_extra2"      -> 55.30,
    "ctl_f16_extra2_head" -> 48.32,
    "ctl_f16_extra4"      -> 59.31,
    "ctl_f16_extra8"      -> 67.30,
    "ctl_f16_head"        -> 47.31,
    "ctl_f16_tail"        -> 53.30,
    "ctl_f16_through"     -> 55.31,
    "ctl_f16_unroll2"     -> 69.31,
    "ctl_f16_unroll4"     -> 101.30,
    "ctl_mufu8_head"      -> 41.41,
    "ctl_mufu8_tail"      -> 50.39,
    "ctl_mufu8_unroll2"   -> 99.39,
    "layout_d2_a0"        -> 64.33,
    "layout_d2_a16"       -> 64.35,
    "layout_d2_a24"       -> 64.37,
    "layout_d2_a32"       -> 64.38,
    "layout_d2_a40"       -> 74.38,
    "layout_d2_a48"       -> 72.39,
    "layout_d2_a56"       -> 71.42,
    "layout_d2_a8"        -> 64.34,
    "layout_f4_a0"        -> 25.32,
    "layout_f4_a16"       -> 25.32,
    "layout_f4_a24"       -> 44.31,
    "layout_f4_a32"       -> 43.32,
    "layout_f4_a40"       -> 42.31,
    "layout_f4_a48"       -> 42.32,
    "layout_f4_a56"       -> 42.31,
    "layout_f4_a8"        -> 25.32,
    "layout_m4_a0"        -> 34.43,
    "layout_m4_a40"       -> 54.40
  )

  val gfx1034Cases: Map[String, Double] = Map(
    "ctl_dfma1_tail"      -> 23.89,
    "ctl_dfma2_tail"      -> 38.93,
    "ctl_dfma3_tail"      -> 53.93,
    "ctl_dfma4_extra4"    -> 74.83,
    "ctl_dfma4_extra8"    -> 93.86,
    "ctl_dfma4_head"      -> 65.72,
    "ctl_dfma4_tail"      -> 68.74,
    "ctl_dfma4_unroll2"   -> 139.99,
    "ctl_dfma6_tail"      -> 98.98,
    "ctl_f16_extra2"      -> 50.75,
    "ctl_f16_extra2_head" -> 42.77,
    "ctl_f16_extra4"      -> 54.75,
    "ctl_f16_extra8"      -> 62.75,
    "ctl_f16_head"        -> 40.74,
    "ctl_f16_tail"        -> 48.75,
    "ctl_f16_through"     -> 50.98,
    "ctl_f16_unroll2"     -> 65.11,
    "ctl_f16_unroll4"     -> 97.29,
    "ctl_mufu8_head"      -> 43.13,
    "ctl_mufu8_tail"      -> 52.11,
    "ctl_mufu8_unroll2"   -> 95.14,
    "layout_d2_a0"        -> 39.02,
    "layout_d2_a16"       -> 39.07,
    "layout_d2_a24"       -> 39.10,
    "layout_d2_a32"       -> 39.09,
    "layout_d2_a40"       -> 52.07,
    "layout_d2_a48"       -> 51.12,
    "layout_d2_a56"       -> 51.11,
    "layout_d2_a8"        -> 39.04,
    "layout_f4_a0"        -> 26.42,
    "layout_f4_a16"       -> 26.47,
    "layout_f4_a24"       -> 38.50,
    "layout_f4_a32"       -> 38.86,
    "layout_f4_a40"       -> 39.20,
    "layout_f4_a48"       -> 39.77,
    "layout_f4_a56"       -> 40.36,
    "layout_f4_a8"        -> 26.43,
    "layout_m4_a0"        -> 36.15,
    "layout_m4_a40"       -> 49.17
  )
}
