package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.profile.Architecture
import net.kurobako.gemstone.testing.*

class GenerateTargetMemorySuite extends Suite {

  test("only targets with a reference card get a row, carrying its bus width and L2 bytes") {
    val rendered = GenerateTargetMemory.render(Architecture.all)
    assert(
      rendered.contains(
        """if (target == "sm_89") return TargetMemory{.busWidthBits = 128, .l2Bytes = 33554432, """ +
          """.persistingL2Bytes = 23068672, .persistingL2DefaultBytes = 6291456, .l2FetchBytes = 64};"""
      )
    )
    assert(
      rendered.contains("""if (target == "gfx1036") return TargetMemory{.busWidthBits = 128, .l2Bytes = 262144};""")
    )
    assert(!rendered.contains("gfx900"))
    assert(rendered.contains("return std::nullopt;"))
  }

  test("the silicon identity is rendered for every target that carries one, with or without a reference card") {
    val rendered = GenerateTargetMemory.render(Architecture.all)
    assert(
      rendered.contains(
        """if (target == "sm_87") return ChipIdentity{.architectureId = 368, .implementation = 11, .revision = 161};"""
      )
    )
    assert(
      rendered.contains(
        """if (target == "sm_89") return ChipIdentity{.architectureId = 400, .implementation = 6, .revision = 161};"""
      )
    )
    assertEquals(
      rendered.split("return ChipIdentity\\{", -1).length - 1,
      Architecture.all.count(_.identity.isDefined)
    )
  }

  test("L2 controls are rendered only for the targets that carry them") {
    val rendered = GenerateTargetMemory.render(Architecture.all)
    assert(
      rendered.contains("""if (target == "sm_75") return TargetMemory{.busWidthBits = 256, .l2Bytes = 4194304};""")
    )
  }

  test("L2 fields default to unset, so rows without a control block still compile") {
    val rendered = GenerateTargetMemory.render(Architecture.all)
    assert(rendered.contains("std::optional<int32_t> persistingL2Bytes = std::nullopt;"))
    assert(rendered.contains("std::optional<int32_t> persistingL2DefaultBytes = std::nullopt;"))
    assert(rendered.contains("std::optional<int32_t> l2FetchBytes = std::nullopt;"))
  }

  test("every target with memory values is rendered exactly once") {
    val rendered = GenerateTargetMemory.render(Architecture.all)
    val carded   = Architecture.all.filter(_.memory.isDefined).map(_.name)
    val rows     = rendered.linesIterator.filter(_.contains("return TargetMemory{")).mkString("\n")
    assertEquals(Vec.from(carded.map(name => rows.split(s"\"$name\"", -1).length - 1).distinct), Vec(1))
  }
}
