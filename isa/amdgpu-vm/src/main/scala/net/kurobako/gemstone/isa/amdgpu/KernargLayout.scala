package net.kurobako.gemstone.isa.amdgpu

import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.vm.*

/** Where a kernel's explicit arguments sit in its kernarg segment and which hidden arguments follow them, as the code
  * object's metadata declares. Hidden arguments the dispatch describes are filled in as the HSA runtime would; the rest
  * stay zero.
  */
private case class KernargLayout(
    parameters: Vec[KernelMetadata.Parameter],
    hidden: Vec[CodeObjectMetadata.HiddenArgument],
    argumentBlockSize: Int >= 0 = 0
) {
  def hiddenValue(kind: String, geometry: LaunchGeometry): Long = kind match {
    case "hidden_block_count_x"   => geometry.groupCount.x.toLong
    case "hidden_block_count_y"   => geometry.groupCount.y.toLong
    case "hidden_block_count_z"   => geometry.groupCount.z.toLong
    case "hidden_group_size_x"    => geometry.groupSize.x.toLong
    case "hidden_group_size_y"    => geometry.groupSize.y.toLong
    case "hidden_group_size_z"    => geometry.groupSize.z.toLong
    case "hidden_remainder_x"     => geometry.globalExtent.x % geometry.groupSize.x
    case "hidden_remainder_y"     => geometry.globalExtent.y % geometry.groupSize.y
    case "hidden_remainder_z"     => geometry.globalExtent.z % geometry.groupSize.z
    case "hidden_global_offset_x" => geometry.globalOffset.x.toLong
    case "hidden_global_offset_y" => geometry.globalOffset.y.toLong
    case "hidden_global_offset_z" => geometry.globalOffset.z.toLong
    case "hidden_grid_dims"       => geometry.workDim.toLong
    case "hidden_private_base"    => VMAddressSpace.PrivateBase >>> 32
    case "hidden_shared_base"     => VMAddressSpace.LocalBase >>> 32
    case _                        => 0L
  }

  /** The segment apertures written into a kernarg buffer the host laid out, which leaves them zero. */
  def stampApertures(
      memory: AddressSpace,
      buffer: KernelTask.ArgumentBuffer,
      geometry: LaunchGeometry
  ): Either[Fault, Unit] = {
    val apertures =
      hidden.filter(argument =>
        argument.valueKind == "hidden_private_base" || argument.valueKind == "hidden_shared_base"
      )
    apertures.foldLeft[Either[Fault, Unit]](Right(())) { (result, argument) =>
      result.flatMap(_ =>
        memory.writeValue(
          buffer.region,
          (buffer.offset.raw + argument.offset).unsafe[Long >= 0],
          hiddenValue(argument.valueKind, geometry),
          math.min(argument.width, 4).unsafe[Int in 1 ~ 8]
        )
      )
    }.flatMap { _ =>
      // Code objects may leave the COV5 aperture fields out of their metadata, but the backend still reads them from
      // fixed offsets in the implicit block (LLVM ImplicitArg::Offset_COV5).
      val declared    = hidden.map(_.valueKind)
      val start       = alignUp(argumentBlockSize, ImplicitAlignment)
      val privateBase =
        if (declared.contains("hidden_private_base")) Right(())
        else stampOptional(memory, buffer, start + PrivateBaseOffset, VMAddressSpace.PrivateBase >>> 32)
      privateBase.flatMap(_ =>
        if (declared.contains("hidden_shared_base")) Right(())
        else stampOptional(memory, buffer, start + SharedBaseOffset, VMAddressSpace.LocalBase >>> 32)
      )
    }
  }

  private def stampOptional(
      memory: AddressSpace,
      buffer: KernelTask.ArgumentBuffer,
      offset: Int,
      value: Long
  ): Either[Fault, Unit] = {
    val at = buffer.offset.raw + offset.toLong
    if (at < 0L) Right(())
    else
      memory.address(buffer.region, at.unsafe[Long >= 0]) match {
        case Left(_)        => Right(())
        case Right(address) =>
          memory.locate(address, 4) match {
            case Right(_) => memory.writeValue(buffer.region, at.unsafe[Long >= 0], value, 4)
            case Left(_)  => Right(())
          }
      }
  }

  private inline val PrivateBaseOffset = 192
  private inline val SharedBaseOffset  = 196
  private inline val ImplicitAlignment = 8

  private def alignUp(value: Int, alignment: Int): Int = (value + alignment - 1) / alignment * alignment

  /** `explicit` placed at their declared offsets, followed by the hidden arguments, in `size` bytes. */
  def pack(explicit: Vec[Vec[Byte]], geometry: LaunchGeometry, size: Int): Either[Fault, Array[Byte]] = {
    val packed                                 = Array.ofDim[Byte](size)
    def fits(offset: Int, width: Int): Boolean = offset >= 0 && width >= 0 && offset <= size - width
    for {
      _ <- Either.cond(
        explicit.size == parameters.size,
        (),
        Fault.InvalidRequest(s"kernel declares ${parameters.size} arguments, received ${explicit.size}")
      )
      _ <- explicit.zip(parameters).zipWithIndex.foldLeft[Either[Fault, Unit]](Right(())) {
        case (result, ((bytes, parameter), index)) => result.flatMap { _ =>
            Either.cond(
              bytes.size <= parameter.width && fits(parameter.offset, parameter.width),
              (),
              Fault.InvalidRequest(
                s"argument $index takes ${bytes.size} bytes, but its parameter holds ${parameter.width} at ${parameter.offset}"
              )
            ).map(_ => bytes.copyToArray(packed, parameter.offset)).map(_ => ())
          }
      }
      _ <- hidden.foldLeft[Either[Fault, Unit]](Right(())) { (result, argument) =>
        result.flatMap { _ =>
          Either.cond(
            fits(argument.offset, argument.width),
            LittleEndian.write(
              hiddenValue(argument.valueKind, geometry),
              packed,
              argument.offset,
              math.min(argument.width, 8).unsafe[Int in 0 ~ 8]
            ),
            Fault.InvalidRequest(s"hidden argument ${argument.valueKind} lies outside the $size-byte kernarg segment")
          )
        }
      }
    } yield packed
  }
}
