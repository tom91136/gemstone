package net.kurobako.gemstone.isa.sass

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.collection.Vec.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.sass.Harness.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*

class CubinInputSuite extends Suite {
  private val sm = 89

  private def instructions(text: String): Vec[DecodedInstruction] =
    Listing.program(text, "relocated").value.instructions.zipWithIndex.map((instruction, index) =>
      instruction.copy(address = (index * 16).unsafe[Int >= 0])
    )

  private def symbolTable(entries: Vec[(Int, Int, Int, Long, Int)], index: Int, strings: Int): Cubin.Section = {
    val buffer = ByteBuffer.allocate((entries.size + 1) * 24).order(ByteOrder.LITTLE_ENDIAN)
    entries.zipWithIndex.foreach { case ((name, kind, shndx, value, size), at) =>
      val start = (at + 1) * 24
      buffer.putInt(start, name).put(start + 4, kind.toByte).putShort(start + 6, shndx.toShort)
        .putLong(start + 8, value).putLong(start + 16, size)
    }
    Cubin.Section(
      index.unsafe[Int >= 0],
      ".symtab",
      2,
      0L,
      buffer.capacity().unsafe[Int >= 0],
      strings.unsafe[Int >= 0],
      0,
      Vec.unsafeWrapArray(buffer.array())
    )
  }

  private def image(
      text: String,
      shared: Int = 0,
      extra: Vec[(String, Int, Vec[Byte])] = Vec.empty,
      symbols: Vec[(String, Int, String, Long, Int)] = Vec.empty,
      relocations: Vec[(Long, Long, Int)] = Vec.empty,
      addend: Option[Long] = None
  ): (Cubin.Module, DecodedFunction) = {
    val listing     = instructions(text)
    val base        = Harness.module(sm, Vec(Entry("relocated", 0x160, Vec(8), shared = shared.unsafe[Int >= 0])))
    val size        = listing.map(_.address.raw).maxOption.getOrElse(0) + 16
    val textSection = base.sections.head.copy(size = size.unsafe[Int >= 0], bytes = Vec.fill(size)(0.toByte))
    val first       = base.sections.size
    val extraSecs   = extra.zipWithIndex.map { case ((name, kind, contents), at) =>
      Cubin.Section(
        (first + at).unsafe[Int >= 0],
        name,
        kind,
        3L,
        contents.nonNegativeSize,
        0,
        0,
        contents
      )
    }
    val laid                     = base.sections.updated(textSection.index.raw, textSection) ++ extraSecs
    def shndx(name: String): Int = if (name.isEmpty) 0 else laid.indexWhere(_.name == name)
    val names                    = Vec.from(
      ("\u0000" ++ symbols.map(_._1).mkString("\u0000", "\u0000", "\u0000")).getBytes(StandardCharsets.UTF_8)
    )
    val offsets = symbols.foldLeft((1, Map.empty[String, Int])) { case ((next, found), (name, _, _, _, _)) =>
      (next + name.length + 1, found.updated(name, next))
    }._2
    val stringsIndex = first + extra.size
    val strings    = Cubin.Section(stringsIndex.unsafe[Int >= 0], ".strtab", 3, 0L, names.nonNegativeSize, 0, 0, names)
    val tableIndex = stringsIndex + 1
    val table      = symbolTable(
      symbols.map((name, kind, section, value, size) => (offsets(name), kind, shndx(section), value, size)),
      tableIndex,
      strings.index.raw
    )
    val entries = relocations.flatMap { (offset, kind, symbol) =>
      LittleEndian.toVec(offset, 8) ++ LittleEndian.toVec((symbol.toLong << 32) | kind, 8) ++
        addend.fold(Vec.empty[Byte])(LittleEndian.toVec(_, 8))
    }
    val tableSection = Cubin.Section(
      (tableIndex + 1).unsafe[Int >= 0],
      ".rel.text.relocated",
      if (addend.isDefined) 4 else 9,
      0L,
      entries.nonNegativeSize,
      table.index.raw.unsafe[Int >= 0],
      textSection.index.raw,
      entries
    )
    (base.copy(sections = laid ++ Vec(strings, table, tableSection)), DecodedFunction("relocated", listing))
  }

  private def resolve(
      module: Cubin.Module,
      function: DecodedFunction
  ): Either[NonEmpty[String], Cubin.TextRelocation] =
    Cubin.TextRelocation.resolve(module, module.kernels.head, function, Set.empty)
      .flatMap(_.get(0.unsafe[Int >= 0]).toRight[NonEmpty[String]]("no relocation at 0"))

  private def resolved(
      text: String,
      kind: Long,
      section: String,
      value: Long,
      addend: Option[Long] = None,
      shared: Int = 0
  ): Either[NonEmpty[String], Cubin.TextRelocation] = {
    val extra = if (section == ".nv.constant3") Vec((".nv.constant3", 1, Vec.fill(0x900)(0.toByte)))
    else Vec.empty[(String, Int, Vec[Byte])]
    val (module, function) = image(
      text,
      shared,
      extra,
      symbols = Vec(("target", 1, section, value, 0x20)),
      relocations = Vec((0L, kind, 1)),
      addend = addend
    )
    resolve(module, function)
  }

  test("an extern shared symbol starts after the kernel's static shared allocation") {
    val (module, function) = image(
      "MOV R6, 0",
      shared = 0x100,
      symbols = Vec(("extern", 1, "", 0L, 0x20)),
      relocations = Vec((0L, 0x37L, 1))
    )
    assertEquals(resolve(module, function).value.value, Some(0x100L))
  }

  test("address and immediate relocations require a shared or constant target") {
    val (module, function) = image(
      "LDS R2, [R1]",
      extra = Vec((".nv.global", 0x70000007, Vec.fill(0x40)(0.toByte))),
      symbols = Vec(("unrelated", 1, ".nv.global", 0L, 0x20)),
      relocations = Vec((0L, 0x4aL, 1))
    )
    assert(resolve(module, function).left.exists(_.raw.contains("not shared")))
  }

  test("every text relocation resolves to the symbol offset plus its addend") {
    val cases = Vec(
      ("MOV R6, 0", 0x37L, ".nv.shared.relocated", 0x30L, None)                 -> 0x30L,
      ("MOV R6, 0", 0x37L, ".nv.shared.relocated", 0x30L, Some(0x10L))          -> 0x40L,
      ("UMOV UR6, 0", 0x3bL, ".nv.constant3", 0x800L, None)                     -> 0x800L,
      ("UMOV UR6, 0", 0x3bL, ".nv.constant3", 0x800L, Some(8L))                 -> 0x808L,
      ("LDC R4, c[0x3][0x8]", 0x40L, ".nv.constant3", 0x80L, None)              -> 0x80L,
      ("LDC R4, c[0x3][0x8]", 0x40L, ".nv.constant3", 0x80L, Some(4L))          -> 0x84L,
      ("LDC R4, c[0x3][R0+0x8]", 0x42L, ".nv.constant3", 0x80L, Some(-0x8000L)) -> (0x80L - 0x8000L),
      ("LDS R2, [R1]", 0x4aL, ".nv.shared.relocated", 0x30L, None)              -> 0x30L,
      ("LDS R2, [R1]", 0x4aL, ".nv.shared.relocated", 0x30L, Some(0x10L))       -> 0x40L,
      ("LDS R2, [R1]", 0x64L, ".nv.shared.relocated", 0x30L, None)              -> 0x30L
    )
    cases.foreach { entry =>
      val ((text, kind, section, value, addend), expected) = entry
      val relocation = resolved(text, kind, section, value, addend, shared = 0x100)
        .fold(error => fail(error.raw), identity)
      assertEquals(
        relocation.value.orElse(relocation.constant).orElse(relocation.displacement),
        Some(expected),
        s"0x${kind.toHexString} addend $addend"
      )
    }
  }

  test("a resolved shared displacement reaches the address operand") {
    val (module, function) = image(
      "LDS R2, [R1]",
      shared = 0x100,
      symbols = Vec(("extern", 1, "", 0x20L, 0x20)),
      relocations = Vec((0L, 0x4aL, 1))
    )
    val kernel  = module.kernels.head
    val program =
      new LoadedProgram(module, Map(kernel.name -> Vec(function)), Workgroups.Sequential, _ => None)
    try {
      val code  = program.staticCode(kernel.name).fold(error => fail(error.message.raw), identity)
      val load  = code._3.find(_.address.raw == 0).getOrElse(fail("missing LDS"))
      val found = load.operands.collectFirst { case address: Operand.Address => address.displacement }
      assertEquals(found, Some(BigInt(0x120)))
    } finally program.close()
  }
}
