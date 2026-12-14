package net.kurobako.gemstone.vm

import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import scala.annotation.tailrec

object KernelArguments {
  enum Resolved {
    case Bytes(bytes: NonEmpty[Vec[Byte]])
    case Local(size: Long > 0)
  }

  def resolve(task: KernelTask, addresses: AddressSpace): Either[Fault, Vec[Resolved]] =
    resolve(task, (region, offset) => addresses.address(region, offset))

  /** Each argument as little-endian bytes: memory arguments become eight-byte addresses. `address` resolves every
    * allocation offset, so an ISA can redirect bound program globals.
    */
  def resolve(
      task: KernelTask,
      address: (AllocationId, Long >= 0) => Either[Fault, GuestAddress]
  ): Either[Fault, Vec[Resolved]] = {
    val resolved = Vec.newBuilder[Resolved]
    @tailrec
    def loop(index: Int): Either[Fault, Vec[Resolved]] =
      if (index == task.arguments.length) Right(resolved.result())
      else
        resolveArgument(task, index, address) match {
          case Left(fault)  => Left(fault)
          case Right(value) =>
            val _ = resolved += value
            loop(index + 1)
        }
    loop(0)
  }

  private def resolveArgument(
      task: KernelTask,
      index: Int,
      address: (AllocationId, Long >= 0) => Either[Fault, GuestAddress]
  ): Either[Fault, Resolved] =
    task.arguments(index) match {
      case KernelTask.Argument.Scalar(bytes)             => Right(Resolved.Bytes(bytes))
      case KernelTask.Argument.Memory(region, offset, _) =>
        address(region, offset).map(target =>
          Resolved.Bytes(Vec.unsafeWrapArray(LittleEndian.toArray(target.raw, 8)).unsafe[NonEmpty[Vec[Byte]]])
        )
      case KernelTask.Argument.Local(size) => Right(Resolved.Local(size))
      case KernelTask.Argument.Descriptor  =>
        Left(Fault.InvalidRequest(s"kernel argument $index has no descriptor binding"))
    }
}
