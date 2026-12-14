package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*

class CubinSymbolTableSuite extends Suite {
  private val image: Vec[Byte] = Vec.unsafeWrapArray(
    getClass.getResourceAsStream("/net/kurobako/gemstone/isa/sass/controlwords/branches.sm_89.cubin").readAllBytes()
  )

  private def withHeaderField(bytes: Vec[Byte], index: Int, field: Int, value: Long, width: Int in 0 ~ 8): Vec[Byte] = {
    val table = LittleEndian.decodeInt64(bytes, 40).toInt
    val entry = LittleEndian.decodeUInt16(bytes, 58)
    bytes.patch(table + index * entry + field, LittleEndian.toVec(value, width), width)
  }

  test("a register count record resolves its kernel through a stale symbol-table link") {
    val parsed                = net.kurobako.gemstone.elf.Image.parse(image).value
    def section(name: String) = parsed.section(name).getOrElse(fail(s"missing $name"))
    val info                  = section(".nv.info")
    val strings               = section(".strtab")
    val spare                 = section(".debug_frame")
    val stale                 = section(".shstrtab").index.raw
    val text                  = parsed.sections.filter(_.name.startsWith(".text.")).map(_.index.raw)

    val withTable = withHeaderField(
      withHeaderField(
        withHeaderField(withHeaderField(image, spare.index.raw, 4, 2L, 4), spare.index.raw, 32, 0L, 8),
        spare.index.raw,
        40,
        strings.index.raw.toLong,
        4
      ),
      spare.index.raw,
      56,
      24L,
      8
    )
    val withoutSymbolIndex =
      text.foldLeft(withTable)((bytes, index) => withHeaderField(bytes, index, 44, 0xff000000L, 4))
    val staleLinks = (info.index.raw +: text).foldLeft(withoutSymbolIndex)((bytes, index) =>
      withHeaderField(bytes, index, 40, stale.toLong, 4)
    )
    assertEquals(Cubin.decode(staleLinks).isRight, true)
  }
}
