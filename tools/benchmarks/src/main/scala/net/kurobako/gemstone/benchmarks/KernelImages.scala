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

  /** The end of the ELF image starting at `at`, from its section header table, or `None` when the headers do not fit.
    */
  private def extent(bytes: Vec[Byte], at: Int): Option[Int] = {
    val tableOffset = little(bytes, at + 0x28, 8)
    val entrySize   = little(bytes, at + 0x3a, 2)
    val count       = little(bytes, at + 0x3c, 2)
    if (entrySize < SectionHeader || count <= 0 || tableOffset < 0 || tableOffset > bytes.size) None
    else {
      var end   = tableOffset + count * entrySize
      var index = 0L
      while (index < count) {
        val header = tableOffset + index * entrySize
        if (header + SectionHeader <= bytes.size) {
          val kind   = little(bytes, header.toInt + 4, 4)
          val offset = little(bytes, header.toInt + 24, 8)
          val size   = little(bytes, header.toInt + 32, 8)
          if (kind != NoBits && offset >= 0 && size >= 0 && offset <= bytes.size && size <= bytes.size - offset)
            end = math.max(end, offset + size)
        }
        index += 1
      }
      Option.when(end > at && end <= bytes.size)(end.toInt)
    }
  }

  /** Every CUDA cubin and AMDGPU code object embedded in `bytes`, in file order. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def images(bytes: Vec[Byte]): Vec[Image] = {
    val found = Vec.newBuilder[Image]
    var at    = 0
    while (at + ElfHeaderSize <= bytes.size) {
      if (elf(bytes, at)) {
        val machine = little(bytes, at + 18, 2)
        extent(bytes, at).foreach { end =>
          val image                  = bytes.slice(at, end)
          val decoded: Option[Image] = machine match {
            case CudaMachine   => Cubin.decode(image).toOption.map(Image.Cuda(_))
            case AmdgpuMachine => CodeObject.decode(image).toOption.map(Image.Amdgpu(_))
            case _             => None
          }
          decoded.foreach(found += _)
        }
      }
      at += 4
    }
    found.result()
  }
}
