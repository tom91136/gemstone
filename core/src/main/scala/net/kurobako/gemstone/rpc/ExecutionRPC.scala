package net.kurobako.gemstone.rpc

import java.nio.charset.StandardCharsets
import net.kurobako.gemstone.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.graphics.GraphicsProtocol.*
import net.kurobako.gemstone.graphics.ShaderMetadata.*
import net.kurobako.gemstone.graphics.VulkanDevice
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.rpc.Wire.*
import net.kurobako.gemstone.vm.*
import scala.collection.mutable

object ExecutionRPC {
  val Name: NonEmpty[String]            = "gemstone.execution"
  val RequestMagic: Int                 = 0x474d4533
  val ResponseMagic: Int                = 0x474d4633
  val HelloMagic: Int                   = 0x474d4834
  val HelloResponseMagic: Int           = 0x474d4934
  val HeartbeatMagic: Int               = 0x474d4a33
  val MaximumSchemaBytes: Int > 0       = 1048576
  val MaximumHelloMessageBytes: Int > 0 = 4096
  val MaximumTagBytes: Int > 0          = 256
  val MaximumPayload: Int > 0           = 134217728
  val MaximumElements: Int > 0          = (MaximumPayload / 64).unsafe[Int > 0]
  val PageElements: Int > 0             = 16384
  val MaximumTextBytes: Int > 0         = 8192
  val MaximumPrintTextBytes: Int > 0    = 1048576
  val Limits: msgpack.Limits            = msgpack.Limits(MaximumElements, MaximumPayload, MaximumTextBytes)

  // A bare four-byte frame the server writes ahead of a response while a request executes. Consecutive frames are at
  // most 1.5 times this apart, so any liveness window of a second or more spans several.
  val HeartbeatMillis: Int > 0 = 200

  // The emulator executes any work-group size but only at interpreter throughput, and the OpenCL CTS scales its total
  // work with the advertised bound. Larger sizes make whole conformance tests exceed their per-test budget.
  val OpenclMaxWorkGroupSize: Int > 0 = 128

  // Fixed prefix, followed by the UTF-8 operation tag and then the MessagePack payload.
  val RequestClientOffset: Int > 0       = 4
  val RequestSessionHighOffset: Int > 0  = 12
  val RequestSessionLowOffset: Int > 0   = 20
  val RequestTagSizeOffset: Int > 0      = 28
  val RequestPayloadSizeOffset: Int > 0  = 32
  val RequestHeaderBytes: Int > 0        = 36
  val ResponseStatusOffset: Int > 0      = 4
  val ResponsePayloadSizeOffset: Int > 0 = 8
  val ResponseHeaderBytes: Int > 0       = 12

  // Refined text in this protocol names native symbols. Keep the C-string restriction
  // here; ordinary nonempty strings and their codecs permit embedded NUL characters.
  @SuppressWarnings(Array("scalafix:GivenPlacement"))
  given nativeName: Codec[NonEmpty[String]] = Codec.domain(
    "String",
    Codec[String],
    Vector(Wire.Constraint.MinimumLength(1), Wire.Constraint.NotContains("\u0000"))
  )(
    value =>
      value.refine[NonEmpty[String]]
        .filterOrElse(!_.contains('\u0000'), "native symbol name must not contain a NUL character"),
    identity
  )

  case class PrintText(value: String)

  @SuppressWarnings(Array("scalafix:GivenPlacement"))
  given printText: Codec[PrintText] =
    Codec.boundedText("PrintText", MaximumPrintTextBytes)(value => Right(PrintText(value)), _.value)

  case class LinkInput(image: Vec[Byte]) derives Codec

  case class HostMemoryRange(address: GuestAddress, size: Long > 0) derives Codec
  case class HostMemoryBytes(address: GuestAddress, bytes: Vec[Byte], atomicWidth: Int in (0, 1, 2, 4, 8) = 0)
      derives Codec
  enum HostMemoryAtomicOperation derives Codec, CanEqual {
    case CompareExchange
    case Load
    case Store
  }
  case class HostMemoryAtomic(
      address: GuestAddress,
      size: Int in (1, 2, 4, 8),
      expected: Long,
      desired: Long,
      operation: HostMemoryAtomicOperation = HostMemoryAtomicOperation.CompareExchange
  ) derives Codec
  case class HostMemorySync(
      ticket: Long,
      atomic: Option[HostMemoryAtomic],
      publish: Vec[HostMemoryRange] = Vec.empty,
      atomicStores: Vec[HostMemoryAtomic] = Vec.empty,
      relaxed: Boolean = false
  ) derives Codec
  case class HostMemoryBatch(
      reads: Vec[HostMemoryRange],
      writes: Vec[HostMemoryBytes],
      completed: Boolean,
      sync: Option[HostMemorySync] = None
  ) derives Codec

  object ExecutionFailure {
    // Encoding fits every detail to the wire, so failures nested in replies cannot make a response unencodable.
    given Codec[ExecutionFailure] = {
      val derived = Codec.derived[ExecutionFailure]
      Codec.mapped(derived.shape, derived)(Right(_), bounded(_))
    }
  }

  /** Details name no native symbols, but the client reads them as bounded C strings. */
  enum ExecutionFailure(val message: NonEmpty[String]) {
    case InvalidRequest(detail: NonEmpty[String])       extends ExecutionFailure(detail)
    case NotFound(detail: NonEmpty[String])             extends ExecutionFailure(detail)
    case Unsupported(detail: NonEmpty[String])          extends ExecutionFailure(detail)
    case Failed(detail: NonEmpty[String])               extends ExecutionFailure(detail)
    case InvalidProgram(detail: NonEmpty[String])       extends ExecutionFailure(detail)
    case InvalidConfiguration(detail: NonEmpty[String]) extends ExecutionFailure(detail)
    case OutOfResources(detail: NonEmpty[String])       extends ExecutionFailure(detail)
    case IllegalAddress(detail: NonEmpty[String])       extends ExecutionFailure(detail)
    case MisalignedAddress(detail: NonEmpty[String])    extends ExecutionFailure(detail)
    case IllegalInstruction(detail: NonEmpty[String])   extends ExecutionFailure(detail)
    case Trapped(detail: NonEmpty[String])              extends ExecutionFailure(detail)
    case AssertionFailed(detail: NonEmpty[String])      extends ExecutionFailure(detail)
    case TimedOut(detail: NonEmpty[String])             extends ExecutionFailure(detail)
  }

  private def bounded(error: ExecutionFailure): ExecutionFailure = {
    val detail = truncateUtf8(error.message.replace('\u0000', '?'), MaximumTextBytes)
      .refine[NonEmpty[String]].getOrElse[NonEmpty[String]]("execution failed")
    error match {
      case ExecutionFailure.InvalidRequest(_)       => ExecutionFailure.InvalidRequest(detail)
      case ExecutionFailure.NotFound(_)             => ExecutionFailure.NotFound(detail)
      case ExecutionFailure.Unsupported(_)          => ExecutionFailure.Unsupported(detail)
      case ExecutionFailure.Failed(_)               => ExecutionFailure.Failed(detail)
      case ExecutionFailure.InvalidProgram(_)       => ExecutionFailure.InvalidProgram(detail)
      case ExecutionFailure.InvalidConfiguration(_) => ExecutionFailure.InvalidConfiguration(detail)
      case ExecutionFailure.OutOfResources(_)       => ExecutionFailure.OutOfResources(detail)
      case ExecutionFailure.IllegalAddress(_)       => ExecutionFailure.IllegalAddress(detail)
      case ExecutionFailure.MisalignedAddress(_)    => ExecutionFailure.MisalignedAddress(detail)
      case ExecutionFailure.IllegalInstruction(_)   => ExecutionFailure.IllegalInstruction(detail)
      case ExecutionFailure.Trapped(_)              => ExecutionFailure.Trapped(detail)
      case ExecutionFailure.AssertionFailed(_)      => ExecutionFailure.AssertionFailed(detail)
      case ExecutionFailure.TimedOut(_)             => ExecutionFailure.TimedOut(detail)
    }
  }

  private def truncateUtf8(value: String, maximumBytes: Int): String =
    if (value.getBytes(StandardCharsets.UTF_8).length <= maximumBytes) value
    else {
      val result = mutable.StringBuilder()
      @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
      var index = 0
      @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
      var bytes = 0
      while (index < value.length) {
        val codePoint = value.codePointAt(index)
        val width     =
          if (codePoint <= 0x7f) 1
          else if (codePoint <= 0x7ff) 2
          else if (codePoint <= 0xffff) 3
          else 4
        if (bytes + width > maximumBytes) index = value.length
        else {
          result.appendAll(Character.toChars(codePoint))
          bytes += width
          index += Character.charCount(codePoint)
        }
      }
      result.result()
    }

  enum CompletionStatus derives Codec, CanEqual {
    case Pending
    case Succeeded
    case Failed(error: ExecutionFailure)
  }

  case class DirtyRange(
      allocation: AllocationId,
      offset: Long >= 0,
      size: Int > 0
  ) derives Codec

  case class ImportedAllocation(allocation: AllocationId, size: Long > 0) derives Codec

  case class AllocationRange(allocation: AllocationId, offset: Long >= 0, size: Int >= 0)
  case class AllocationScalar(allocation: AllocationId, offset: Long >= 0, size: Int in 1 ~ 8)

  // Symbol codecs stay with the protocol so that their names derive through nativeName.
  @SuppressWarnings(Array("scalafix:GivenPlacement"))
  given Codec[KernelSymbol] = Codec.derived

  @SuppressWarnings(Array("scalafix:GivenPlacement"))
  given Codec[GlobalSymbol] = Codec.validated(Codec.derived[GlobalSymbol])(value =>
    GlobalSymbol.validated(value.name, value.virtualAddress, value.size, value.pointerOffsets)
  )

  @SuppressWarnings(Array("scalafix:GivenPlacement"))
  given Codec[ProgramSymbols] = Codec.derived

  @SuppressWarnings(Array("scalafix:GivenPlacement"))
  given Codec[Backend.LinkedKernel] = Codec.derived

  @SuppressWarnings(Array("scalafix:GivenPlacement"))
  given Codec[Backend.LinkedImage] = Codec.derived

  @SuppressWarnings(Array("scalafix:GivenPlacement"))
  given Codec[ProgramGlobalAlias] = Codec.derived

  @SuppressWarnings(Array("scalafix:GivenPlacement"))
  given Codec[ProgramGlobal] = Codec.validated(Codec.derived[ProgramGlobal])(value =>
    ProgramGlobal.validated(value.size, value.initial, value.alias)
  )

  object Operation {
    given CanEqual[Operation[?], Operation[?]] = CanEqual.derived
  }

  enum Operation[Reply](using val replyCodec: Codec[Reply]) derives Wire.Protocol {
    case Ping                                                                     extends Operation[Unit]
    case EnableHostMemory                                                         extends Operation[Unit]
    case PollHostMemory(completion: CompletionId)                                 extends Operation[HostMemoryBatch]
    case SupplyHostMemory(completion: CompletionId, ranges: Vec[HostMemoryBytes]) extends Operation[Unit]
    case RegisterAllocation(size: Long > 0)                                       extends Operation[AllocationId]
    case SupplyHostSync(completion: CompletionId, ticket: Long, observed: Long)   extends Operation[Unit]
    case RegisterAllocationAddress(
        allocation: AllocationId,
        nativeBase: GuestAddress,
        hostBacked: Boolean = false,
        devices: Int = -1
    ) extends Operation[Unit]
    // Bit set of the device ordinals whose dispatches may access the allocation.
    case SetAllocationDevices(allocation: AllocationId, devices: Int) extends Operation[Unit]
    case ReleaseAllocation(allocation: AllocationId)
        extends Operation[Unit]
    case ExportAllocation(allocation: AllocationId)        extends Operation[Vec[Byte]]
    case ImportAllocation(handle: Vec[Byte])               extends Operation[ImportedAllocation]
    case CloseImportedAllocation(allocation: AllocationId) extends Operation[Unit]
    case WriteAllocation(allocation: AllocationId, offset: Long >= 0, bytes: Vec[Byte])
        extends Operation[Unit]
    case ReadAllocation(allocation: AllocationId, offset: Long >= 0, size: Int >= 0)
        extends Operation[Vec[Byte]]
    case WriteAllocationRectangle(
        allocation: AllocationId,
        offset: Long >= 0,
        rowBytes: Int > 0,
        rowCount: Int > 0,
        sliceCount: Int > 0,
        rowPitch: Int > 0,
        slicePitch: Int > 0,
        bytes: Vec[Byte]
    ) extends Operation[Unit]
    case ReadAllocationRectangle(
        allocation: AllocationId,
        offset: Long >= 0,
        rowBytes: Int > 0,
        rowCount: Int > 0,
        sliceCount: Int > 0,
        rowPitch: Int > 0,
        slicePitch: Int > 0
    ) extends Operation[Vec[Byte]]
    case LoadProgram(encoding: ProgramEncoding, image: Vec[Byte], source: Option[String] = None)
        extends Operation[ProgramId]
    case DescribeSpecialization(image: Vec[Byte])
        extends Operation[Vec[SpecializationInfo]]
    case SpecializeImage(image: Vec[Byte], constants: Vec[SpecializationConstant])
        extends Operation[Vec[Byte]]
    case LinkImages(images: Vec[LinkInput])
        extends Operation[Backend.LinkedImage]
    case PrepareShader(
        image: Vec[Byte],
        entry: NonEmpty[String],
        stage: ShaderStageKind,
        constants: Vec[SpecializationConstant],
        device: Option[VulkanDevice] = None
    )                                                                          extends Operation[PreparedShader]
    case ConfigureVulkanDevice(device: VulkanDevice)                           extends Operation[Unit]
    case SubmitGraphics(submission: GraphicsSubmission, device: Int in 0 ~ 15) extends Operation[CompletionId]
    case ReadGraphicsStatistics(completion: CompletionId)                      extends Operation[GraphicsStatistics]
    case UnloadProgram(program: ProgramId)
        extends Operation[Unit]
    case DescribeProgram(program: ProgramId)
        extends Operation[ProgramSymbols]
    case DescribeKernel(program: ProgramId, name: NonEmpty[String])
        extends Operation[KernelMetadata]
    case DescribeImage(encoding: ProgramEncoding, image: Vec[Byte], name: NonEmpty[String])
        extends Operation[KernelMetadata]
    case DescribeGlobal(program: ProgramId, name: NonEmpty[String])
        extends Operation[ProgramGlobal]
    case BindProgramGlobal(
        program: ProgramId,
        name: NonEmpty[String],
        allocation: AllocationId,
        offset: Long >= 0
    ) extends Operation[Unit]
    case WriteProgramGlobal(program: ProgramId, name: NonEmpty[String], offset: Long >= 0, bytes: Vec[Byte])
        extends Operation[Unit]
    // Compiles the kernel ahead of its launches, so a program that cannot be built fails here rather than in a completion.
    case BuildKernel(program: ProgramId, kernelName: NonEmpty[String])
        extends Operation[Unit]
    case Launch(
        program: ProgramId,
        kernelName: NonEmpty[String],
        groupSize: LaunchGeometry.Dimensions,
        groupCount: LaunchGeometry.Dimensions,
        globalSize: LaunchGeometry.GlobalDimensions,
        workDim: Int in 1 ~ 3,
        globalOffset: LaunchGeometry.Coordinates,
        privateSegmentBytes: Int >= 0,
        groupSegmentBytes: Int >= 0,
        arguments: Vec[KernelTask.Argument],
        pointerRelocations: Vec[KernelTask.PointerRelocation],
        discoverArgumentRelocations: Boolean = false,
        descriptorBindings: Vec[DescriptorBinding] = Vec.empty,
        argumentBuffer: Option[KernelTask.ArgumentBuffer] = None,
        clusterSize: Option[LaunchGeometry.Dimensions] = None,
        cooperative: Boolean = false,
        deviceHeap: Option[KernelTask.DeviceHeap] = None,
        device: Int in 0 ~ 15 = 0
    ) extends Operation[CompletionId]
    case QueryCompletion(completion: CompletionId)
        extends Operation[CompletionStatus]
    // Stable pages of at most MaximumElements records; a short page ends the result.
    case CompletionDirtyRanges(completion: CompletionId, offset: Int >= 0)
        extends Operation[Vec[DirtyRange]]
    case CompletionPointerRelocations(completion: CompletionId, offset: Int >= 0)
        extends Operation[Vec[KernelTask.PointerRelocation]]
    case CompletionPrints(completion: CompletionId)
        extends Operation[PrintText]
    case CompletionErrorPrints(completion: CompletionId)
        extends Operation[PrintText]
    case ReleaseCompletion(completion: CompletionId)
        extends Operation[Unit]
  }

  lazy val Schema: Wire.ProtocolShape = Wire.Protocol[Operation].schema[ExecutionFailure](Name)
}
