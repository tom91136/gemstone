package net.kurobako.gemstone.vm

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.rpc.Wire.*

object KernelTask {
  enum Argument derives Codec, CanEqual {
    case Scalar(bytes: NonEmpty[Vec[Byte]])
    case Memory(region: AllocationId, offset: Long >= 0, range: Option[Long > 0] = None)
    case Local(size: Long > 0)

    /** A slot that a descriptor binding replaces before execution. */
    case Descriptor
  }

  def zeroExtended(bytes: Vec[Byte], width: Int): Vec[Byte] = bytes ++ Vec.fill(width - bytes.size)(0.toByte)

  case class ArgumentBuffer(region: AllocationId, offset: Long >= 0) derives Codec

  /** The memory a launch's device-side `malloc` allocates from, which the context owns and so outlives the launch. */
  case class DeviceHeap(region: AllocationId, offset: Long >= 0, size: Long > 0) derives Codec

  def validated(
      kernelName: NonEmpty[String],
      groupSize: LaunchGeometry.Dimensions,
      groupCount: LaunchGeometry.Dimensions,
      arguments: Vec[Argument],
      globalSize: Option[LaunchGeometry.GlobalDimensions] = None,
      privateSegmentBytes: Int >= 0 = 0,
      groupSegmentBytes: Int >= 0 = 0,
      workDim: Int in 1 ~ 3 = 3,
      globalOffset: LaunchGeometry.Coordinates = LaunchGeometry.Coordinates.origin,
      argumentBuffer: Option[ArgumentBuffer] = None,
      cluster: Option[LaunchGeometry.Dimensions] = None,
      cooperative: Boolean = false,
      deviceHeap: Option[DeviceHeap] = None
  ): Either[NonEmpty[String], KernelTask] =
    for {
      geometry <- LaunchGeometry.forLaunch(groupSize, groupCount, globalSize, workDim, globalOffset)
      _        <- Either.cond[NonEmpty[String], Unit](
        argumentBuffer.isEmpty || arguments.isEmpty,
        (),
        "an argument buffer cannot be combined with structured arguments"
      )
    } yield KernelTask(
      kernelName,
      geometry,
      privateSegmentBytes,
      groupSegmentBytes,
      arguments,
      argumentBuffer,
      cluster,
      cooperative,
      deviceHeap
    )

}

case class KernelTask private (
    kernelName: NonEmpty[String],
    geometry: LaunchGeometry,
    privateSegmentBytes: Int >= 0,
    groupSegmentBytes: Int >= 0,
    arguments: Vec[KernelTask.Argument],
    argumentBuffer: Option[KernelTask.ArgumentBuffer],
    // The thread-block cluster shape a launch names; workgroups of one cluster run together.
    cluster: Option[LaunchGeometry.Dimensions],
    // Every workgroup of a cooperative launch is resident at once, so workgroups can wait on each other.
    cooperative: Boolean,
    deviceHeap: Option[KernelTask.DeviceHeap]
) {
  def withArguments(arguments: Vec[KernelTask.Argument]): Either[NonEmpty[String], KernelTask] =
    Either.cond(arguments.size == this.arguments.size, copy(arguments = arguments), "argument count cannot change")
}
