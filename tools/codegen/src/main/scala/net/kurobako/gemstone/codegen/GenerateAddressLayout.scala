package net.kurobako.gemstone.codegen

import java.nio.file.Files
import java.nio.file.Path

/** The guest address layout shared by the session, the machines and the native shims. A host user-space pointer is
  * below `HostUserLimit` (2^56 covers x86-64 with 5-level paging and aarch64 with 52-bit addresses). An AMDGPU buffer
  * descriptor must address every window inside `[ReservedBase, ReservedLimit)`, inside its 48-bit base, so each host
  * architecture gets a reserved range where its own user address space leaves room: x86-64 4-level user space ends at
  * 2^47, a 48-bit aarch64 kernel puts a PIE at 2/3 of 2^48, and arm64 macOS has 47 bits. The native shims reserve the
  * range where a host process could map it. Every other window starts at or above `HostUserLimit`. Windows are disjoint
  * by construction.
  */
object GenerateAddressLayout {
  case class Constant(name: String, value: Long, doc: String)

  /** A mapped range `[base, limit)`; `limit` names a constant. */
  case class Window(name: String, base: String, limit: String)

  /** One host architecture's reserved range: every window inside it is an offset from the base, so the architectures
    * differ only in where the range starts.
    */
  final case class Reserved(name: String, base: Long, doc: String)

  val HostUserLimit: Long    = 0x0100000000000000L
  val TextureTableBase: Long = 0x3800000000000000L

  /** The width of every reserved range. */
  val ReservedSize: Long = 0x400000000000L

  /** x86-64 with 4-level paging: user space ends at 2^47, so the range starts where the host cannot map it. */
  val X86_64: Reserved =
    Reserved("X86_64", 0x800000000000L, "x86-64 with 4-level paging, whose user space ends at 2^47")

  /** aarch64 with a 48-bit address space: the kernel puts a PIE at 2/3 of 2^48, so the range ends far below it. */
  val Aarch64Linux48: Reserved =
    Reserved(
      "Aarch64Linux48",
      0x210000000000L,
      "aarch64 on Linux with a 48-bit address space, whose PIE floor is 2/3 of 2^48"
    )

  val DarwinArm64: Reserved =
    Reserved("DarwinArm64", 0x200000000000L, "arm64 macOS, whose user address space is 47 bits")

  val WindowsX86_64: Reserved =
    Reserved("WindowsX86_64", 0x180000000000L, "x86-64 Windows, whose user address space is 47 bits")

  val Ppc64leLinux: Reserved =
    Reserved(
      "Ppc64leLinux",
      0xa00000000000L,
      "ppc64le on Linux with 64 KiB pages, whose default map window and stack top are 128 TiB"
    )

  /** The reserved range of each host architecture. */
  val ReservedLayouts: Vector[Reserved] =
    Vector(X86_64, Aarch64Linux48, DarwinArm64, WindowsX86_64, Ppc64leLinux)

  /** Constants inside a reserved range, as name, offset from its base and doc. */
  val reservedConstants: Vector[(String, Long, String)] = {
    val programLimit = ReservedSize / 8
    val dispatch     = ReservedSize / 4
    val queue        = 3 * ReservedSize / 8
    val scratch      = ReservedSize / 2 - (1L << 40)
    Vector(
      ("ReservedBase", 0L, "start of the range the native shims reserve in the host process"),
      ("ReservedLimit", ReservedSize, "end of the reserved range"),
      ("AllocationBase", ReservedSize / 2, "allocation id n starts at AllocationBase + (n - 1) * AllocationStride"),
      ("AllocationLimit", ReservedSize, "end of the allocation windows"),
      ("ProgramBase", 0L, "program id n loads at ProgramBase + n * ProgramStride"),
      ("ProgramLimit", programLimit, "end of the program code windows"),
      ("AmdgpuKernarg", programLimit, "AMDGPU dispatch kernarg window"),
      ("AmdgpuDispatch", dispatch, "AMDGPU dispatch packet window"),
      ("AmdgpuQueue", queue, "AMDGPU queue window"),
      ("AmdgpuDispatchLimit", scratch, "end of the AMDGPU dispatch windows"),
      ("AmdgpuScratch", scratch, "AMDGPU private segment window"),
      ("AmdgpuScratchLimit", scratch + (1L << 31), "end of the AMDGPU private segment window")
    )
  }

  /** Constants outside every reserved range. */
  val hostConstants: Vector[Constant] = Vector(
    Constant("HostUserLimit", HostUserLimit, "exclusive upper bound of any host user-space pointer"),
    Constant("AllocationStride", 0x80000000L, "address span reserved per allocation id"),
    Constant("ProgramStride", 0x40000000L, "address span of one program's code window"),
    Constant("TextureTableBase", TextureTableBase, "device texture and surface descriptor table"),
    Constant("TextureTableLimit", 0x3800000000800000L, "end of the descriptor table"),
    Constant("NvidiaSharedWindowBase", 0x4000000000000000L, "SASS generic shared window, selected by SR_SWINHI"),
    Constant("NvidiaSharedWindowLimit", 0x4000000100000000L, "end of the shared window"),
    Constant("NvidiaParameterBase", 0x5000000000000000L, "kernel parameter buffers"),
    Constant("NvidiaParameterLimit", 0x5000000100000000L, "end of the parameter window"),
    Constant("SassConstantBase", 0x5100000000000000L, "SASS constant bank 2"),
    Constant("SassConstantLimit", 0x5100000000010000L, "end of the constant bank window"),
    Constant("SpirvApertureShift", 56L, "bit position of a SPIR-V aperture tag"),
    Constant("SpirvGlobalAperture", 0x81L, "tag of the global aperture"),
    Constant("SpirvWorkgroupAperture", 0x82L, "tag of the workgroup aperture"),
    Constant("SpirvPrivateAperture", 0x83L, "tag of the private aperture"),
    Constant("GraphicsScratchBase", 0xc000000000000000L, "graphics shader scratch, 4 GiB per invocation"),
    Constant("GraphicsScratchLimit", 0xfffe000000000000L, "end of the graphics scratch windows"),
    Constant("AmdgpuLocalBase", 0xffff000000000000L, "AMDGPU flat local aperture"),
    Constant("AmdgpuLocalLimit", 0xffff000100000000L, "end of the local aperture"),
    Constant("AmdgpuPrivateBase", 0xfffe000000000000L, "AMDGPU flat private aperture"),
    Constant("AmdgpuPrivateLimit", 0xfffe000100000000L, "end of the private aperture")
  )

  def constants(reserved: Reserved): Vector[Constant] =
    hostConstants ++ reservedConstants.map { case (name, offset, doc) =>
      Constant(name, reserved.base + offset, doc)
    }

  val windows: Vector[Window] = Vector(
    Window("Allocation", "AllocationBase", "AllocationLimit"),
    Window("Program", "ProgramBase", "ProgramLimit"),
    Window("AmdgpuDispatch", "AmdgpuKernarg", "AmdgpuDispatchLimit"),
    Window("AmdgpuScratch", "AmdgpuScratch", "AmdgpuScratchLimit"),
    Window("TextureTable", "TextureTableBase", "TextureTableLimit"),
    Window("NvidiaSharedWindow", "NvidiaSharedWindowBase", "NvidiaSharedWindowLimit"),
    Window("NvidiaParameter", "NvidiaParameterBase", "NvidiaParameterLimit"),
    Window("SassConstant", "SassConstantBase", "SassConstantLimit"),
    Window("GraphicsScratch", "GraphicsScratchBase", "GraphicsScratchLimit"),
    Window("AmdgpuLocal", "AmdgpuLocalBase", "AmdgpuLocalLimit"),
    Window("AmdgpuPrivate", "AmdgpuPrivateBase", "AmdgpuPrivateLimit")
  )

  private def hex(value: Long): String = s"0x${java.lang.Long.toHexString(value)}"

  private def lowerFirst(name: String): String = s"${name.head.toLower}${name.tail}"

  private def validate(reserved: Reserved): Unit = {
    val constants = this.constants(reserved)
    require(constants.map(_.name).distinct.size == constants.size, "duplicate layout constant")
    val known  = constants.map(_.name).toSet
    val byName = constants.map(c => c.name -> c.value).toMap
    windows.foreach { window =>
      val (base, limit) = (byName(window.base), byName(window.limit))
      val inside        = java.lang.Long.compareUnsigned(base, byName("ReservedBase")) >= 0 &&
        java.lang.Long.compareUnsigned(limit, byName("ReservedLimit")) <= 0
      val high = java.lang.Long.compareUnsigned(base, HostUserLimit) >= 0
      require(inside || high, s"window ${window.name} is neither reserved nor above the host user limit")
      require(java.lang.Long.compareUnsigned(base, limit) < 0, s"window ${window.name} is empty")
    }
    windows.sortWith((a, b) => java.lang.Long.compareUnsigned(byName(a.base), byName(b.base)) < 0).sliding(2).foreach {
      case Vector(a, b) => require(
          java.lang.Long.compareUnsigned(byName(a.limit), byName(b.base)) <= 0,
          s"windows ${a.name} and ${b.name} overlap"
        )
      case _ => ()
    }
    windows.foreach(window => require(known(window.base) && known(window.limit), s"unknown bound of ${window.name}"))
  }

  ReservedLayouts.foreach(validate)

  def scalaSource: String = {
    val hostFields = hostConstants.map(c =>
      s"  /** ${c.doc.capitalize}. */\n  inline val ${c.name} = ${hex(c.value)}L"
    ).mkString("\n")
    val layoutFields = reservedConstants.map { case (name, offset, doc) =>
      val value = if (offset == 0L) "base" else s"base + ${hex(offset)}L"
      s"    /** ${doc.capitalize}. */\n    val ${lowerFirst(name)}: Long = $value"
    }.mkString("\n")
    val reservedNames = reservedConstants.map(_._1).toSet
    val layoutWindows = windows.map { window =>
      def reference(name: String): String = if (reservedNames(name)) lowerFirst(name) else name
      s"""    ("${window.name}", ${reference(window.base)}, ${reference(window.limit)})"""
    }.mkString(",\n")
    val layouts = ReservedLayouts.map(r =>
      s"  /** ${r.doc}. */\n  val ${r.name}: ReservedLayout = ReservedLayout(${hex(r.base)}L)"
    ).mkString("\n")
    val every   = ReservedLayouts.map(_.name).mkString(", ")
    val aliases = reservedConstants.map { case (name, _, doc) =>
      s"  /** ${doc.capitalize}. */\n  val $name = Host.${lowerFirst(name)}"
    }.mkString("\n")
    GeneratedHeader.scala("by GenerateAddressLayout") +
      s"""package net.kurobako.gemstone.memory
         |
         |import javax.annotation.processing.Generated
         |import net.kurobako.gemstone.PlatformArchitecture
         |
         |${GeneratedHeader.annotation()}object AddressLayout {
         |
         |$hostFields
         |
         |  /** One host architecture's reserved range: every guest window inside it is an offset from [[base]]. */
         |  final case class ReservedLayout(base: Long) {
         |$layoutFields
         |
         |    /** Every mapped window of this layout as name, base and exclusive limit; compare unsigned. */
         |    val windows: List[(String, Long, Long)] = List(
         |$layoutWindows
         |    )
         |  }
         |
         |$layouts
         |
         |  val Host: ReservedLayout =
         |    if (PlatformArchitecture.windows) WindowsX86_64
         |    else if (PlatformArchitecture.darwin && PlatformArchitecture.aarch64) DarwinArm64
         |    else if (PlatformArchitecture.aarch64) Aarch64Linux48
         |    else if (PlatformArchitecture.ppc64le) Ppc64leLinux
         |    else X86_64
         |
         |  val all: Vector[ReservedLayout] = Vector($every)
         |
         |  def of(base: Long): Option[ReservedLayout] = all.find(_.base == base)
         |
         |$aliases
         |
         |  /** Every mapped window of the host layout as name, base and exclusive limit; compare unsigned. */
         |  val Windows: List[(String, Long, Long)] = Host.windows
         |}
         |""".stripMargin
  }

  def nativeSource: String = {
    val base = reservedConstants.head
    require(base._1 == "ReservedBase" && base._2 == 0L, "the reserved layout starts with its base")
    val reservedFields = reservedConstants.tail.map { case (name, offset, doc) =>
      s"// ${doc.capitalize}\ninline constexpr uint64_t $name = ReservedBase + ${hex(offset)}ull;"
    }.mkString("\n")
    val hostFields = hostConstants.map(c =>
      s"// ${c.doc.capitalize}\ninline constexpr uint64_t ${c.name} = ${hex(c.value)}ull;"
    ).mkString("\n")
    val checks = windows.map(w =>
      s"static_assert((${w.base} >= ReservedBase && ${w.limit} <= ReservedLimit) || ${w.base} >= HostUserLimit);"
    ).mkString("\n")
    GeneratedHeader.cpp("by GenerateAddressLayout") +
      s"""#pragma once
         |
         |#include <cstdint>
         |
         |namespace gemstone::address {
         |
         |#if defined(__APPLE__) && (defined(__aarch64__) || defined(__arm64__) || defined(_M_ARM64))
         |// ${DarwinArm64.doc}
         |inline constexpr uint64_t ReservedBase = ${hex(DarwinArm64.base)}ull;
         |#elif defined(_WIN32)
         |// ${WindowsX86_64.doc}
         |inline constexpr uint64_t ReservedBase = ${hex(WindowsX86_64.base)}ull;
         |#elif defined(__aarch64__) || defined(_M_ARM64)
         |// ${Aarch64Linux48.doc}
         |inline constexpr uint64_t ReservedBase = ${hex(Aarch64Linux48.base)}ull;
         |#elif defined(__powerpc64__) && __BYTE_ORDER__ == __ORDER_LITTLE_ENDIAN__
         |// ${Ppc64leLinux.doc}
         |inline constexpr uint64_t ReservedBase = ${hex(Ppc64leLinux.base)}ull;
         |#else
         |// ${X86_64.doc}
         |inline constexpr uint64_t ReservedBase = ${hex(X86_64.base)}ull;
         |#endif
         |$reservedFields
         |
         |$hostFields
         |
         |$checks
         |} // namespace gemstone::address
         |""".stripMargin
  }

  val ScalaPath: String  = "core/src/generated/main/scala/net/kurobako/gemstone/memory/AddressLayout.scala"
  val NativePath: String = "native/generated/address_layout.hpp"

  def generate(root: Path, check: Boolean): Unit = {
    val scala  = root.resolve(ScalaPath)
    val native = root.resolve(NativePath)
    val files  = Vector(scala -> GeneratedScalaFormatter(scala, scalaSource), native -> nativeSource)
    if (check) files.foreach { (path, expected) =>
      require(
        Files.isRegularFile(path) && Files.readString(path) == expected,
        s"stale address layout output: $path; run codegen"
      )
    }
    else files.foreach(GeneratedFiles.write(_, _))
  }

  def main(arguments: Array[String]): Unit =
    generate(Path.of(arguments(0)).toAbsolutePath.normalize, arguments.contains("--check"))
}
