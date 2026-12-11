package net.kurobako.gemstone.benchmarks

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.isa.amdgpu.CodeObject
import net.kurobako.gemstone.isa.sass.Cubin

/** The kernel images embedded in a cubin, a code object, or an executable carrying either: the CUDA ELF images a fatbin
  * holds and the AMDGPU code objects a HIP fat binary holds, found by their ELF header and decoded by the same loaders
  * the VMs use.
  */
object KernelImages {

  enum Image {
    case Cuda(module: Cubin.Module)
    case Amdgpu(codeObject: CodeObject)

    def machine: String = this match {
      case Cuda(module)  => s"sm_${module.sm.raw}"
      case Amdgpu(image) => image.target.fold(error => error.message.raw, _.raw)
    }
  }

  private val CudaMachine   = 190
  private val AmdgpuMachine = 224
  private val ElfHeaderSize = 64
  private val SectionHeader = 64
  private val NoBits        = 8L

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def little(bytes: Vec[Byte], at: Int, size: Int): Long = {
    var value = 0L
    var index = size - 1
    while (index >= 0) {
      value = (value << 8) | (bytes(at + index) & 0xffL)
      index -= 1
    }
    value
  }

  private def elf(bytes: Vec[Byte], at: Int): Boolean =
    at + ElfHeaderSize <= bytes.size &&
      bytes(at) == 0x7f.toByte && bytes(at + 1) == 'E' && bytes(at + 2) == 'L' && bytes(at + 3) == 'F' &&
      bytes(at + 4) == 2 && bytes(at + 5) == 1

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def extent(bytes: Vec[Byte], at: Int): Option[Int] = {
    val tableOffset   = little(bytes, at + 0x28, 8)
    val entrySize     = little(bytes, at + 0x3a, 2)
    val count         = little(bytes, at + 0x3c, 2)
    val programOffset = little(bytes, at + 0x20, 8)
    val programEntry  = little(bytes, at + 0x36, 2)
    val programCount  = little(bytes, at + 0x38, 2)
    if (entrySize < SectionHeader || count <= 0 || tableOffset < 0 || tableOffset > bytes.size - at) None
    else {
      var end   = math.max(ElfHeaderSize.toLong, tableOffset + count * entrySize)
      var index = 0L
      while (index < count) {
        val header = tableOffset + index * entrySize
        if (at + header + SectionHeader <= bytes.size) {
          val kind   = little(bytes, at + header.toInt + 4, 4)
          val offset = little(bytes, at + header.toInt + 24, 8)
          val size   = little(bytes, at + header.toInt + 32, 8)
          if (
            kind != NoBits && offset >= 0 && size >= 0 &&
            offset <= bytes.size - at && size <= bytes.size - at - offset
          )
            end = math.max(end, offset + size)
        }
        index += 1
      }
      if (programCount > 0 && programEntry >= 56 && programOffset >= 0)
        end = math.max(end, programOffset + programEntry * programCount)
      Option.when(end > 0 && end <= bytes.size - at)(at + end.toInt)
    }
  }

  /** Every CUDA cubin and AMDGPU code object embedded in `bytes`, in file order. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def images(bytes: Vec[Byte]): Vec[Image] = {
    val found = Vec.newBuilder[Image]
    var at    = 0
    while (at + ElfHeaderSize <= bytes.size) {
      val decoded = if (!elf(bytes, at)) None
      else {
        val machine = little(bytes, at + 18, 2)
        extent(bytes, at).flatMap { end =>
          val image = bytes.slice(at, end)
          val value = machine match {
            case CudaMachine   => Cubin.decode(image).toOption.map(Image.Cuda(_))
            case AmdgpuMachine => CodeObject.decode(image).toOption.map(Image.Amdgpu(_))
            case _             => None
          }
          value.map((_, end))
        }
      }
      decoded match {
        case Some((image, end)) => found += image; at = end
        case None               => at += 4
      }
    }
    found.result()
  }
}
