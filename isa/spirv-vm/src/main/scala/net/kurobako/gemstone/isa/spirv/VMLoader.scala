package net.kurobako.gemstone.isa.spirv

import VMProgram.*
import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.binary.Widths.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.vm.*
import scala.collection.immutable.SeqMap
import scala.collection.mutable

/** Builds the module tables of a [[VMProgram]] in one pass over the instruction stream. */
private object VMLoader {
  import Operand.*

  private object Decorated {
    def unapply(instruction: Instruction): Option[(Operand, Operand)] = instruction match {
      case Instruction.Decorate(target, decoration)   => Some((target, decoration))
      case Instruction.DecorateId(target, decoration) => Some((target, decoration))
      case _                                          => None
    }
  }

  /** The SPIR-V universal limit on the result id bound. */
  private val IdLimit: Int = 4194303

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private final class PayloadDeclaration {
    var element: Int                  = -1
    var nodeName: Option[Int]         = None
    var maxPayloads: Option[Int]      = None
    var baseIndex: Option[Int]        = None
    var arraySize: Option[Int]        = None
    var sparse: Boolean               = false
    var sharesLimitsWith: Option[Int] = None
  }

  private val nodeExecutionModes: Set[Long] = Set(
    ExecutionMode.IsApiEntryAMDX.toLong,
    ExecutionMode.MaxNodeRecursionAMDX.toLong,
    ExecutionMode.StaticNumWorkgroupsAMDX.toLong,
    ExecutionMode.MaxNumWorkgroupsAMDX.toLong,
    ExecutionMode.ShaderIndexAMDX.toLong,
    ExecutionMode.SharesInputWithAMDX.toLong
  )

  // The tables stay locals: held as fields of a per-call object, they crash the Scala Native tests in HashMap lookups.
  @SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.return"))
  def tables(module: Module): Either[Fault, Tables] = {
    val types                   = mutable.HashMap.empty[Int, RuntimeType]
    val constants               = mutable.HashMap.empty[Int, Constant]
    val globals                 = mutable.HashMap.empty[Int, Global]
    val descriptorSets          = mutable.HashMap.empty[Int, Int >= 0]
    val descriptorSlots         = mutable.HashMap.empty[Int, Int >= 0]
    val builtins                = mutable.HashMap.empty[Int, Int]
    val alignmentDecorations    = mutable.HashMap.empty[Int, Long]
    val arrayStrides            = mutable.HashMap.empty[Int, Int > 0]
    val memberOffsets           = mutable.HashMap.empty[(Int, Int), Int >= 0]
    val matrixStrides           = mutable.HashMap.empty[(Int, Int), Int > 0]
    val rowMajorMatrices        = mutable.HashSet.empty[(Int, Int)]
    val packedStructures        = mutable.HashSet.empty[Int]
    val byValueParameters       = mutable.HashSet.empty[Int]
    val saturatedConversions    = mutable.HashSet.empty[Int]
    val roundingModes           = mutable.HashMap.empty[Int, Int]
    val extendedInstructionSets = mutable.HashMap.empty[Int, NonEmpty[String]]
    val entryPoints             = mutable.LinkedHashMap.empty[NonEmpty[String], Int]
    val entryPointInterfaces    = mutable.HashMap.empty[NonEmpty[String], Set[Int]]
    val strings                 = mutable.HashMap.empty[Int, String]
    val payloadDecls            = mutable.HashMap.empty[Int, PayloadDeclaration]
    val nodeModes               = mutable.ArrayBuffer.empty[(Int, Operand)]
    val dispatchIndirect        = mutable.HashMap.empty[Int, Int]
    val trackFinishWriting      = mutable.HashSet.empty[Int]
    val vulkanEntries           = mutable.HashSet.empty[NonEmpty[String]]
    val graphicsEntries         = mutable.HashSet.empty[NonEmpty[String]]
    val subgroupSizes           = mutable.HashMap.empty[Int, Int > 0]
    val cooperativeMatrices     = mutable.HashMap.empty[Int, CooperativeMatrix]
    val tensorLayouts           = mutable.HashMap.empty[Int, TensorLayout]
    val tensorViews             = mutable.HashMap.empty[Int, TensorView]
    val descriptorSizes         = mutable.HashMap.empty[Int, Long]
    val pendingMemberOffsets    = mutable.ArrayBuffer.empty[(Int, Int, Int)]
    val pendingArrayStrides     = mutable.ArrayBuffer.empty[(Int, Int)]
    val workGroupSizes          = mutable.HashMap.empty[Int, LaunchGeometry.Dimensions]
    val workGroupSizeHints      = mutable.HashMap.empty[Int, LaunchGeometry.Dimensions]
    val localSizeIds            = mutable.ArrayBuffer.empty[(Int, Operand)]
    val functions               = mutable.HashMap.empty[Int, Function]
    val names                   = mutable.HashMap.empty[Int, String]
    val valueTypes              = mutable.HashMap.empty[Int, Int]
    var largestId               = 0

    def define(dest: Operand): Either[Fault, Int] = {
      val value = id(dest)
      largestId = math.max(largestId, value)
      Either.cond(
        value > 0 && value <= IdLimit,
        value,
        Fault.InvalidRequest(s"SPIR-V result id ${unsigned(dest)} exceeds the supported bound $IdLimit")
      )
    }

    // Result ids follow the grammar's operand shapes; hand-built operands may carry any kind.
    def record(instruction: Instruction): Either[Fault, Unit] = {
      val shapes = instruction.definition.shapes
      if (shapes.size >= 2 && shapes(0).kind == OperandKind.IdResultType && shapes(1).kind == OperandKind.IdResult)
        define(instruction.operands(1)).map { value =>
          if (instruction.definition != Instruction.Definition.Function)
            valueTypes.update(value, id(instruction.operands(0)))
        }
      else if (shapes.nonEmpty && shapes(0).kind == OperandKind.IdResult) define(instruction.operands(0)).map(_ => ())
      else Right(())
    }

    // Types, constants and module-scope variables.
    def declare(instruction: Instruction): Either[Fault, Unit] = {
      var zeroFailure = Option.empty[Fault]
      instruction match {
        case Instruction.TypeVoid(dest)                   => types.update(id(dest), RuntimeType.Void)
        case Instruction.TypeBool(dest)                   => types.update(id(dest), RuntimeType.Bool)
        case Instruction.TypeInt(dest, width, signedness) =>
          if (id(width) == 128)
            types.update(id(dest), RuntimeType.WideInteger(2, unsigned(signedness) != 0L))
          else id(width).refine[ScalarBitWidth] match {
            case Left(_)     => return Left(Fault.Unsupported(s"SPIR-V integer width ${id(width)} is unsupported"))
            case Right(bits) => types.update(id(dest), RuntimeType.Integer(bits, unsigned(signedness) != 0L))
          }
        case Instruction.TypeFloat(dest, width, Some(encoding))
            if id(width) == 8 && float8(unsigned(encoding)).nonEmpty =>
          float8(unsigned(encoding)).foreach(format => types.update(id(dest), RuntimeType.Float8(format)))
        case Instruction.TypeFloat(_, _, Some(encoding)) =>
          return Left(Fault.Unsupported(s"SPIR-V floating-point encoding ${unsigned(encoding)} is unsupported"))
        case Instruction.TypeFloat(dest, width, _) =>
          id(width).refine[Int in (16, 32, 64)] match {
            case Left(_) => return Left(Fault.Unsupported(s"SPIR-V floating-point width ${id(width)} is unsupported"))
            case Right(bits) => types.update(id(dest), RuntimeType.Floating(bits))
          }
        case Instruction.TypeVector(dest, component, count) =>
          id(count).refine[Int > 0] match {
            case Left(_) =>
              return Left(Fault.InvalidRequest(s"SPIR-V vector component count ${unsigned(count)} is invalid"))
            case Right(lanes) => types.update(id(dest), RuntimeType.VectorType(id(component), lanes))
          }
        case Instruction.TypeMatrix(dest, column, count) =>
          val validColumn = types.get(id(column)).exists {
            case RuntimeType.VectorType(component, rows) =>
              rows >= 2 && rows <= 4 && types.get(component).exists {
                case RuntimeType.Floating(_) => true
                case _                       => false
              }
            case _ => false
          }
          id(count).refine[Int in 2 ~ 4] match {
            case Right(columns) if validColumn => types.update(id(dest), RuntimeType.MatrixType(id(column), columns))
            case _ => return Left(Fault.InvalidRequest("SPIR-V matrix requires two to four floating columns and rows"))
          }
        case Instruction.TypeTensorARM(dest, element, Some(rank), _) =>
          constants.get(id(rank)).flatMap(scalarBits(_)) match {
            case Some(dimensions) if dimensions >= 1L && dimensions <= Int.MaxValue =>
              types.update(id(dest), RuntimeType.Tensor(dimensions.toInt, id(element)))
              descriptorSizes.update(id(dest), TensorLayout.Lanes.toLong * 4L)
            case _ =>
              return Left(Fault.InvalidRequest(s"SPIR-V tensor rank %${id(rank)} is not a positive scalar constant"))
          }
        case Instruction.TypeArray(dest, element, length) =>
          constants.get(id(length)).flatMap(scalarBits(_)) match {
            case None =>
              return Left(Fault.InvalidRequest(s"SPIR-V array length %${id(length)} is not a scalar constant"))
            case Some(count) => count.refine[Long >= 0] match {
                case Right(size) => types.update(id(dest), RuntimeType.Array(id(element), size))
                case Left(_)     => return Left(Fault.InvalidRequest(s"SPIR-V array length $count is invalid"))
              }
          }
        // A zero count marks an unsized descriptor array; accesses use the external allocation's bounds.
        case Instruction.TypeRuntimeArray(dest, element) => types.update(id(dest), RuntimeType.Array(id(element), 0L))
        case Instruction.TypeNodePayloadArrayAMDX(dest, payload) =>
          types.update(id(dest), RuntimeType.Array(id(payload), 0L))
          payloadDeclaration(id(dest)).element = id(payload)
        case Instruction.ConstantStringAMDX(dest, string)     => strings.update(id(dest), LiteralString.decode(string))
        case Instruction.SpecConstantStringAMDX(dest, string) => strings.update(id(dest), LiteralString.decode(string))
        case Instruction.TypeStruct(dest, members) => types.update(id(dest), RuntimeType.Structure(members.map(id(_))))
        case Instruction.TypePointer(dest, storageClass, dataType) =>
          types.update(id(dest), RuntimeType.Pointer(id(storageClass), id(dataType)))
        case Instruction.TypeFunction(dest, _, _) => types.update(id(dest), RuntimeType.Function)
        case Instruction.TypeSampler(dest)        =>
          types.update(id(dest), RuntimeType.Sampler)
          descriptorSizes.update(id(dest), ImageDescriptor.SamplerWord.Count.toLong * 4L)
        case Instruction.TypeSampledImage(dest, imageType) =>
          // SPIR-V 1.6 forbids sampled buffer images; older GLSL toolchains still emit them for samplerBuffer
          val bufferImage = types.get(id(imageType)).exists {
            case RuntimeType.Texture(texelBuffer = true) => true
            case _                                       => false
          }
          if (bufferImage && module.header.version >= Version(1, 6))
            return Left(Fault.InvalidRequest("OpTypeSampledImage cannot wrap a Buffer image in SPIR-V 1.6"))
          types.update(id(dest), RuntimeType.SampledImage(id(imageType)))
        case instruction: Instruction.TypeImage =>
          image(types, instruction) match {
            case Left(error)  => return Left(error)
            case Right(value) =>
              types.update(id(instruction.dest), value)
              descriptorSizes.update(id(instruction.dest), VMMemory.MaxImageDescriptorBytes)
          }
        case Instruction.TypeEvent(dest)                => types.update(id(dest), RuntimeType.Event)
        case Instruction.TypePipe(dest, _)              => types.update(id(dest), RuntimeType.Pipe)
        case Instruction.ConstantTrue(resultType, dest) =>
          constants.update(id(dest), Constant.Bits(id(resultType), Vec(1L)))
        case Instruction.SpecConstantTrue(resultType, dest) =>
          constants.update(id(dest), Constant.Bits(id(resultType), Vec(1L)))
        case Instruction.ConstantFalse(resultType, dest) =>
          constants.update(id(dest), Constant.Bits(id(resultType), Vec(0L)))
        case Instruction.SpecConstantFalse(resultType, dest) =>
          constants.update(id(dest), Constant.Bits(id(resultType), Vec(0L)))
        case ScalarConstant(resultType, dest, value) =>
          types.get(id(resultType)) match {
            case Some(RuntimeType.WideInteger(_, _)) =>
              return Left(Fault.Unsupported(s"SPIR-V 128-bit integer constant %${id(dest)} is unsupported"))
            case _ =>
              constants.update(id(dest), Constant.Bits(id(resultType), Vec(literalBits(types, id(resultType), value))))
          }
        case CompositeConstant(resultType, dest, constituents) =>
          constantComposite(types, constants, globals, resultType, dest, constituents) match {
            case Left(error)  => return Left(error)
            case Right(value) => constants.update(id(dest), value)
          }
        case Instruction.SpecConstantOp(resultType, dest, opcode, operands)
            if addressing(unsigned(opcode).toInt) && operands.nonEmpty &&
              (globals.contains(id(operands.head)) || isAddress(constants.get(id(operands.head)))) =>
          globalAddress(constants, id(resultType), unsigned(opcode).toInt, operands.map(id(_))) match {
            case Some(value) => constants.update(id(dest), value)
            case None        => return Left(Fault.Unsupported(
                s"SPIR-V specialization constant operation ${unsigned(opcode)} on a global address has non-constant operands"
              ))
          }
        case Instruction.SpecConstantOp(resultType, dest, opcode, Vec(operand))
            if unsigned(opcode) == SPIRV.Opcode.ConvertPtrToU &&
              (globals.contains(id(operand)) || isAddress(constants.get(id(operand)))) &&
              (types.get(id(resultType)) match {
                case Some(RuntimeType.Integer(width, _)) => width.raw == 64
                case _                                   => false
              }) =>
          constants.update(id(dest), Constant.Composite(id(resultType), Vec(0L), Vec(0 -> id(operand))))
        case Instruction.SpecConstantOp(resultType, dest, opcode, Vec(operand))
            if pointerCasts(unsigned(opcode).toInt) &&
              (constants.get(id(operand)) match {
                case Some(Constant.NullPointer(_, _, _)) => true
                case _                                   => false
              }) =>
          zeroFailure = zero(ResultIds(resultType, dest), "OpSpecConstantOp")
        case Instruction.SpecConstantOp(resultType, dest, opcode, operands) =>
          SpecializationOperation.evaluate(
            types,
            constants,
            id(resultType),
            unsigned(opcode),
            operands.map(unsigned)
          ) match {
            case Some(value) => constants.update(id(dest), value)
            case None        => return Left(Fault.Unsupported(
                s"SPIR-V specialization constant operation ${unsigned(opcode)} is unsupported or has invalid operands"
              ))
          }
        case Instruction.ConstantSampler(resultType, dest, addressingMode, normalised, filter) =>
          constants.update(
            id(dest),
            literalSampler(id(resultType), unsigned(addressingMode), unsigned(normalised), unsigned(filter))
          )
        case Instruction.ConstantFunctionPointerINTEL(resultType, dest, function) =>
          constants.update(id(dest), Constant.FunctionPointer(id(resultType), id(function)))
        case Instruction.ConstantNull(resultType, dest) =>
          zeroFailure = zero(ResultIds(resultType, dest), "OpConstantNull")
        case Instruction.Undef(resultType, dest) =>
          zeroFailure = zero(ResultIds(resultType, dest), "OpUndef")
        case Instruction.Variable(resultType, dest, storageClass, initialiser) =>
          global(resultType, dest, storageClass, initialiser)
        case _ => ()
      }
      zeroFailure.toLeft(())
    }

    // Extension types, constants and variables, before the core declarations; false where none applies.
    def declareExtension(instruction: Instruction): Either[Fault, Boolean] = {
      var zeroFailure = Option.empty[Fault]
      instruction match {
        // the pointee is the module's untyped byte, which only exists once every id is known
        // Gemstone is in no device registry, so it matches no target or architecture of SPV_INTEL_function_variants
        case Instruction.SpecConstantTargetINTEL(resultType, dest, _, _) =>
          constants.update(id(dest), Constant.Bits(id(resultType), Vec(0L)))
        case Instruction.SpecConstantArchitectureINTEL(resultType = resultType, dest = dest) =>
          constants.update(id(dest), Constant.Bits(id(resultType), Vec(0L)))
        case Instruction.SpecConstantCapabilitiesINTEL(resultType, dest, required) =>
          val supported = required.forall(capability => SupportedCapabilities(unsigned(capability).toInt))
          constants.update(id(dest), Constant.Bits(id(resultType), Vec(if (supported) 1L else 0L)))
        // a pipe storage reads and writes, as a ReadWrite (2) pipe does
        case Instruction.TypePipeStorage(dest)                     => types.update(id(dest), RuntimeType.Pipe)
        case Instruction.TypeUntypedPointerKHR(dest, storageClass) =>
          types.update(id(dest), RuntimeType.Pointer(id(storageClass), -1))
        // a structure whose members a kernel never declares; pointers to it carry addresses only
        case Instruction.TypeOpaque(dest, _)    => types.update(id(dest), RuntimeType.Structure(Vec.empty))
        case Instruction.TypeBufferEXT(dest, _) =>
          types.update(id(dest), RuntimeType.Structure(Vec.empty))
          descriptorSizes.update(id(dest), VMMemory.BufferDescriptorBytes)
        case Instruction.ConstantSizeOfEXT(resultType, dest, descriptorType) =>
          descriptorSizes.get(id(descriptorType)) match {
            case Some(size) => constants.update(id(dest), Constant.Bits(id(resultType), Vec(size)))
            case None       =>
              return Left(
                Fault.InvalidRequest(s"SPIR-V descriptor size query %${id(dest)} names no descriptor type")
              )
          }
        case CooperativeMatrixType(dest, component, rows, columns, use, nv) =>
          val dimensions = Vec(rows, columns).map(operand => constants.get(id(operand)).flatMap(scalarBits(_)))
          val usage      = use.fold(Option(2L))(operand => constants.get(id(operand)).flatMap(scalarBits(_)))
          (dimensions, usage) match {
            case (Vec(Some(height), Some(width)), Some(kind))
                if height > 0 && width > 0 && height * width <= 65536 =>
              types.update(id(dest), RuntimeType.VectorType(id(component), (height * width).toInt.unsafe[Int > 0]))
              cooperativeMatrices.update(
                id(dest),
                CooperativeMatrix(
                  component = id(component),
                  rows = height.toInt,
                  columns = width.toInt,
                  use = kind,
                  nv = nv
                )
              )
            case _ => return Left(Fault.Unsupported(
                s"SPIR-V cooperative matrix %${id(dest)} needs constant rows, columns and use of at most 65536 components"
              ))
          }
        case Instruction.TypeVectorIdEXT(dest, component, count) =>
          constants.get(id(count)).flatMap(scalarBits(_)).flatMap(_.refine[Long in 1L ~ 2147483647L].toOption) match {
            case Some(lanes) =>
              types.update(id(dest), RuntimeType.VectorType(id(component), lanes.toIntExact.widen[Int > 0]))
            case None =>
              return Left(
                Fault.InvalidRequest(s"SPIR-V vector component count %${id(count)} is not a positive constant")
              )
          }
        case Instruction.TypeNamedBarrier(dest)       => types.update(id(dest), RuntimeType.NamedBarrier)
        case Instruction.TypeReserveId(dest)          => types.update(id(dest), RuntimeType.ReserveId)
        case Instruction.TypeDeviceEvent(dest)        => types.update(id(dest), RuntimeType.DeviceEvent)
        case Instruction.TypeQueue(dest)              => types.update(id(dest), RuntimeType.Queue)
        case Instruction.TypeTaskSequenceALTERA(dest) => types.update(id(dest), RuntimeType.TaskSequence)
        // a cooperative matrix constant has one constituent, which fills it
        case CompositeConstant(resultType, dest, Vec(constituent)) if cooperativeMatrices.contains(id(resultType)) =>
          val shape = cooperativeMatrices(id(resultType))
          constantComposite(
            types,
            constants,
            globals,
            resultType,
            dest,
            Vec.fill(shape.rows * shape.columns)(constituent)
          ) match {
            case Left(error)  => return Left(error)
            case Right(value) => constants.update(id(dest), value)
          }
        case Instruction.SpecConstantOp(resultType, dest, opcode, Vec(matrix))
            if (unsigned(opcode) == SPIRV.Opcode.CooperativeMatrixLengthKHR ||
              unsigned(opcode) == SPIRV.Opcode.CooperativeMatrixLengthNV) && cooperativeMatrices.contains(id(matrix)) =>
          val shape = cooperativeMatrices(id(matrix))
          constants.update(id(dest), Constant.Bits(id(resultType), Vec((shape.rows * shape.columns).toLong)))
        case DataConstant(resultType, dest, data) =>
          constantData(types, resultType, dest, data) match {
            case Left(error)  => return Left(error)
            case Right(value) => constants.update(id(dest), value)
          }
        case ReplicatedConstant(resultType, dest, constituent) =>
          constituentCount(types, id(resultType))
            .toRight(Fault.InvalidRequest(s"SPIR-V replicated constant %${id(dest)} has no constituents"))
            .flatMap(count =>
              constantComposite(types, constants, globals, resultType, dest, Vec.fill(count)(constituent))
            ) match {
            case Left(error)  => return Left(error)
            case Right(value) => constants.update(id(dest), value)
          }
        // the VM gives poison, as it gives undefined values, the zero of their type
        case Instruction.PoisonKHR(resultType, dest) =>
          zeroFailure = zero(ResultIds(resultType, dest), "OpPoisonKHR")
        case Instruction.UntypedVariableKHR(resultType, dest, storageClass, _, initialiser) =>
          global(resultType, dest, storageClass, initialiser)
        case Instruction.SamplerImageAddressingModeNV(width) =>
          id(width).refine[Int in (32, 64)] match {
            case Left(_) => return Left(
                Fault.InvalidRequest(s"SPIR-V sampler/image addressing mode ${id(width)} is not 32 or 64")
              )
            case Right(_) => ()
          }
        case _ => return Right(false)
      }
      zeroFailure.toLeft(true)
    }

    // Tensor layouts and views hold their state in 32-bit words, whose type only exists once every id is known.
    def declareTensor(instruction: Instruction): Either[Fault, Boolean] = {
      def constant(operand: Operand) = constants.get(id(operand)).flatMap(scalarBits(_))
      instruction match {
        case Instruction.TypeTensorLayoutNV(dest, dim, clampMode) =>
          (constant(dim).flatMap(_.refine[Long in 1 ~ 5].toOption), constant(clampMode)) match {
            case (Some(dimensions), Some(mode)) if mode >= 0 && mode <= 4 =>
              types.update(id(dest), RuntimeType.VectorType(-1, TensorLayout.Lanes.unsafe[Int > 0]))
              tensorLayouts.update(id(dest), TensorLayout(dimensions.toIntExact, mode))
            case _ => return Left(Fault.InvalidRequest(
                s"SPIR-V tensor layout %${id(dest)} needs a constant 1 to 5 dimensions and clamp mode"
              ))
          }
        case Instruction.TypeTensorViewNV(dest, dim, hasDimensions, permutation) =>
          (
            constant(dim).flatMap(_.refine[Long in 1 ~ 5].toOption),
            constant(hasDimensions),
            permutation.map(constant(_))
          ) match {
            case (Some(dimensions), Some(own), order)
                if order.flatten.map(_.toInt).sorted == Vec.tabulate(dimensions.toIntExact)(identity) =>
              types.update(id(dest), RuntimeType.VectorType(-1, TensorView.Lanes.unsafe[Int > 0]))
              tensorViews.update(id(dest), TensorView(dimensions.toIntExact, own != 0L, order.flatten.map(_.toInt)))
            case _ => return Left(Fault.InvalidRequest(
                s"SPIR-V tensor view %${id(dest)} needs a constant 1 to 5 dimensions and a permutation of them"
              ))
          }
        case _ => return Right(false)
      }
      Right(true)
    }

    def global(resultType: Operand, dest: Operand, storageClass: Operand, initialiser: Option[Operand]): Unit =
      globals.update(id(dest), Global(id(resultType), id(storageClass), initialiser.map(id(_))))

    def payloadDeclaration(typeId: Int): PayloadDeclaration =
      payloadDecls.getOrElseUpdate(typeId, PayloadDeclaration())

    def zero(ids: ResultIds, opcode: String): Option[Fault] =
      zeroValue(types, ids.resultType, ids.dest, opcode) match {
        case Left(error)  => Some(error)
        case Right(value) =>
          constants.update(ids.dest, value)
          None
      }

    def descriptorIndex(argument: Word, kind: String): Either[Fault, Int >= 0] =
      argument.raw.refine[Int >= 0].left.map(_ =>
        Fault.Unsupported(
          s"SPIR-V descriptor $kind ${argument.toUnsigned.toLong} exceeds the supported index range"
        )
      )

    // Decorations that the tables record per id or structure member.
    def decorate(instruction: Instruction): Either[Fault, Unit] = {
      instruction match {
        case Decorated(target, decoration) if decoration.words.length >= 2 =>
          val argument = decoration.words(1)
          unsigned(decoration) match {
            case Decoration.BuiltIn   => builtins.update(id(target), argument.raw)
            case Decoration.Alignment =>
              alignmentDecorations.update(id(target), argument.toUnsigned.toLong)
            case index @ (Decoration.Binding | Decoration.DescriptorSet) =>
              val (kind, table) =
                if (index == Decoration.Binding) ("binding", descriptorSlots) else ("set", descriptorSets)
              descriptorIndex(argument, kind) match {
                case Left(error)  => return Left(error)
                case Right(value) => table.update(id(target), value)
              }
            case Decoration.ArrayStride =>
              argument.raw.refine[Int > 0] match {
                case Right(stride) => arrayStrides.update(id(target), stride)
                case Left(_)       =>
                  return Left(Fault.InvalidRequest("SPIR-V array stride must be a positive supported byte size"))
              }
            case Decoration.CPacked          => val _ = packedStructures.add(id(target))
            case Decoration.ArrayStrideIdEXT =>
              pendingArrayStrides += ((id(target), argument.raw))
            case Decoration.FuncParamAttr if argument.toUnsigned.toLong == FunctionParameterAttribute.ByVal =>
              val _ = byValueParameters.add(id(target))
            case Decoration.SaturatedConversion => val _ = saturatedConversions.add(id(target))
            case Decoration.FPRoundingMode      =>
              if (decoration.words.length != 2 || argument.toUnsigned.raw > FPRoundingMode.RTN)
                return Left(Fault.InvalidRequest("FPRoundingMode requires RTE, RTZ, RTP or RTN"))
              roundingModes.update(id(target), argument.raw)
            case value if hostAccessDecorations.contains(value) && decoration.words.length >= 3 =>
              names.update(id(target), LiteralString.decode(decoration.words.drop(2)))
            case Decoration.NodeMaxPayloadsAMDX =>
              payloadDeclaration(id(target)).maxPayloads = Some(argument.raw)
            case Decoration.PayloadNodeNameAMDX =>
              payloadDeclaration(id(target)).nodeName = Some(argument.raw)
            case Decoration.PayloadNodeBaseIndexAMDX =>
              payloadDeclaration(id(target)).baseIndex = Some(argument.raw)
            case Decoration.PayloadNodeArraySizeAMDX =>
              payloadDeclaration(id(target)).arraySize = Some(argument.raw)
            case Decoration.NodeSharesPayloadLimitsWithAMDX =>
              payloadDeclaration(id(target)).sharesLimitsWith = Some(argument.raw)
            case _ => ()
          }
        case Decorated(target, decoration) =>
          unsigned(decoration) match {
            case Decoration.CPacked                    => val _ = packedStructures.add(id(target))
            case Decoration.SaturatedConversion        => val _ = saturatedConversions.add(id(target))
            case Decoration.PayloadNodeSparseArrayAMDX => payloadDeclaration(id(target)).sparse = true
            case Decoration.TrackFinishWritingAMDX     => val _ = trackFinishWriting.add(id(target))
            case Decoration.FPRoundingMode             =>
              return Left(Fault.InvalidRequest("FPRoundingMode requires RTE, RTZ, RTP or RTN"))
            case _ => ()
          }
        case Instruction.MemberDecorate(structureType, member, decoration) =>
          val key = id(structureType) -> id(member)
          unsigned(decoration) match {
            case Decoration.PayloadDispatchIndirectAMDX =>
              dispatchIndirect.update(id(structureType), id(member))
            case Decoration.MatrixStride if decoration.words.length >= 2 =>
              decoration.words(1).raw.refine[Int > 0] match {
                case Right(stride) => matrixStrides.update(key, stride)
                case Left(_)       =>
                  return Left(Fault.InvalidRequest("SPIR-V matrix stride must be a positive supported byte size"))
              }
            case Decoration.RowMajor                               => val _ = rowMajorMatrices.add(key)
            case Decoration.Offset if decoration.words.length >= 2 =>
              decoration.words(1).raw.refine[Int >= 0] match {
                case Right(offset) => memberOffsets.update(key, offset)
                case Left(_)       => return Left(Fault.InvalidRequest(
                    s"SPIR-V member offset ${decoration.words(1).toUnsigned.toLong} exceeds the supported range"
                  ))
              }
            case _ => ()
          }
        case Instruction.MemberDecorateIdEXT(structureType, member, decoration) =>
          unsigned(decoration) match {
            case Decoration.OffsetIdEXT if decoration.words.length >= 2 =>
              pendingMemberOffsets += ((id(structureType), id(member), decoration.words(1).raw))
            case _ =>
              return Left(Fault.InvalidRequest("OpMemberDecorateIdEXT requires OffsetIdEXT with an offset id"))
          }
        case _ => ()
      }
      Right(())
    }

    // Extended instruction sets, entry points and their execution modes.
    def entry(instruction: Instruction): Either[Fault, Unit] = {
      instruction match {
        case Instruction.ExtInstImport(dest, name) =>
          LiteralString.decode(name).refine[NonEmpty[String]] match {
            case Left(_) => return Left(Fault.InvalidRequest("SPIR-V extended instruction-set name is empty"))
            case Right(instructionSetName) => extendedInstructionSets.update(id(dest), instructionSetName)
          }
        case Instruction.EntryPoint(executionModel, entryPoint, name, interfaces) =>
          val decodedName = LiteralString.decode(name)
          decodedName.refine[NonEmpty[String]] match {
            case Left(_) => return Left(Fault.InvalidRequest(s"invalid SPIR-V entry-point name '$decodedName'"))
            case Right(kernelName) =>
              entryPoints.update(kernelName, id(entryPoint))
              entryPointInterfaces.update(kernelName, interfaces.view.map(id).toSet)
              unsigned(executionModel) match {
                case ExecutionModel.GLCompute                        => val _ = vulkanEntries.add(kernelName)
                case ExecutionModel.Vertex | ExecutionModel.Fragment =>
                  val _ = vulkanEntries.add(kernelName)
                  val _ = graphicsEntries.add(kernelName)
                case _ => ()
              }
          }
        case Instruction.ExecutionMode(entryPoint, mode) =>
          unsigned(mode) match {
            case ExecutionMode.SubgroupSize if mode.words.length >= 2 =>
              val size = mode.words(1).toUnsigned.raw
              size.refine[Long in 1L ~ 2147483647L] match {
                case Left(_)      => return Left(Fault.InvalidRequest(s"SPIR-V SubgroupSize $size is invalid"))
                case Right(value) => subgroupSizes.update(id(entryPoint), value.toIntExact.widen[Int > 0])
              }
            case size @ (ExecutionMode.LocalSize | ExecutionMode.LocalSizeHint) if mode.words.length >= 4 =>
              val table = if (size == ExecutionMode.LocalSize) workGroupSizes else workGroupSizeHints
              localSize(mode.words(1), mode.words(2), mode.words(3)).foreach(table.update(id(entryPoint), _))
            case ExecutionMode.CoalescingAMDX => nodeModes += id(entryPoint)    -> mode
            case _                            => localSizeIds += id(entryPoint) -> mode
          }
        case Instruction.ExecutionModeId(entryPoint, mode) =>
          if (nodeExecutionModes.contains(unsigned(mode))) nodeModes += id(entryPoint) -> mode
          else localSizeIds += id(entryPoint)                                          -> mode
        case _ => ()
      }
      Right(())
    }

    /** Records the function starting at `start` and returns the index of its OpFunctionEnd. */
    def function(dest: Operand, start: Int): Either[Fault, Int] = {
      val functionId = id(dest)
      val parameters = mutable.ArrayBuilder.make[(Int, Int)]
      val labels     = mutable.HashMap.empty[Int, Int]
      var index      = start + 1
      while (index < module.instructions.size && module.instructions(index) != Instruction.FunctionEnd()) {
        module.instructions(index) match {
          case Instruction.FunctionParameter(resultType, parameter) =>
            parameters += ((id(parameter), id(resultType)))
            valueTypes.update(id(parameter), id(resultType))
          case Instruction.Label(label) => labels.update(id(label), index)
          case _                        => ()
        }
        record(module.instructions(index)) match {
          case Left(error) => return Left(error)
          case Right(())   => ()
        }
        index += 1
      }
      if (index >= module.instructions.size)
        return Left(Fault.InvalidRequest(s"SPIR-V function %$functionId has no OpFunctionEnd"))
      functions.update(functionId, Function(functionId, Vec.from(parameters.result()), start, index, labels.toMap))
      Right(index)
    }

    module.instructions.foreach {
      case Instruction.Name(target, name) => names.update(id(target), LiteralString.decode(name))
      // Optimised and linked modules may omit OpName for imported builtins but keep LinkageAttributes.
      case Instruction.Decorate(target, decoration)
          if decoration.words.length >= 2 && unsigned(decoration) == Decoration.LinkageAttributes =>
        names.update(id(target), LiteralString.decode(decoration.words.drop(1)))
      case _ => ()
    }

    var index = 0
    while (index < module.instructions.size) {
      val instruction = module.instructions(index)
      record(instruction) match {
        case Left(error) => return Left(error)
        case Right(())   => ()
      }
      instruction match {
        case Instruction.Function(dest = dest) =>
          function(dest, index) match {
            case Left(error) => return Left(error)
            case Right(end)  => index = end
          }
        case _ =>
          declareExtension(instruction).flatMap(handled => if (handled) Right(true) else declareTensor(instruction))
            .flatMap(handled => if (handled) Right(()) else declare(instruction))
            .flatMap(_ => decorate(instruction)).flatMap(_ => entry(instruction)) match {
            case Left(error) => return Left(error)
            case Right(())   => ()
          }
      }
      index += 1
    }
    pendingMemberOffsets.foreach { case (structure, member, source) =>
      constants.get(source) match {
        case Some(Constant.Bits(_, lanes)) if lanes.length == 1 =>
          lanes(0).toInt.refine[Int >= 0] match {
            case Right(offset) => memberOffsets.update(structure -> member, offset)
            case Left(_)       =>
              return Left(Fault.InvalidRequest(s"SPIR-V OffsetIdEXT %$source is not a non-negative 32-bit integer"))
          }
        case _ =>
          return Left(Fault.InvalidRequest(s"SPIR-V OffsetIdEXT %$source is not a scalar integer constant"))
      }
    }
    pendingArrayStrides.foreach { case (array, source) =>
      constants.get(source) match {
        case Some(Constant.Bits(_, lanes)) if lanes.length == 1 =>
          lanes(0).toInt.refine[Int > 0] match {
            case Right(stride) => arrayStrides.update(array, stride)
            case Left(_)       =>
              return Left(Fault.InvalidRequest(s"SPIR-V ArrayStrideIdEXT %$source is not a positive 32-bit integer"))
          }
        case _ =>
          return Left(Fault.InvalidRequest(s"SPIR-V ArrayStrideIdEXT %$source is not a scalar integer constant"))
      }
    }
    // Untyped pointer types address a byte of their own; untyped variables and variable-length arrays take a typed
    // pointer to their data type, which the module never declares, so their storage has a layout.
    val untypedTypes   = types.collect { case (typeId, RuntimeType.Pointer(storage, -1)) => typeId -> storage }
    val untypedPointee =
      if (untypedTypes.isEmpty) -1
      else {
        largestId += 1
        types.update(largestId, RuntimeType.Integer(8, false))
        untypedTypes.foreach((typeId, storage) => types.update(typeId, RuntimeType.Pointer(storage, largestId)))
        largestId
      }
    if (tensorLayouts.nonEmpty || tensorViews.nonEmpty) {
      largestId += 1
      types.update(largestId, RuntimeType.Integer(32, false))
      (tensorLayouts.keys ++ tensorViews.keys).foreach(typeId =>
        types.update(
          typeId,
          RuntimeType.VectorType(
            largestId,
            (if (tensorLayouts.contains(typeId)) TensorLayout.Lanes else TensorView.Lanes).unsafe[Int > 0]
          )
        )
      )
    }
    def typedPointer(dest: Operand, storageClass: Int, data: Operand): Unit = {
      largestId += 1
      types.update(largestId, RuntimeType.Pointer(storageClass, id(data)))
      valueTypes.update(id(dest), largestId)
      globals.get(id(dest)).foreach(global => globals.update(id(dest), global.copy(pointerType = largestId)))
    }
    module.instructions.foreach {
      case Instruction.UntypedVariableKHR(_, dest, storageClass, Some(data), _) =>
        typedPointer(dest, id(storageClass), data)
      case Instruction.UntypedVariableLengthArrayINTEL(_, dest, element, _) =>
        typedPointer(dest, StorageClass.Function, element)
      case _ => ()
    }
    // A pipe storage is a program-scope variable holding an empty pipe in the PipeLayout ABI, whose address
    // OpCreatePipeFromPipeStorage takes.
    val pipeStorages = module.instructions.collect {
      case Instruction.ConstantPipeStorage(_, dest, packetSize, _, capacity) =>
        (dest, unsigned(packetSize), unsigned(capacity))
    }
    if (pipeStorages.nonEmpty) {
      largestId += 1
      val byte = largestId
      types.update(byte, RuntimeType.Integer(8, false))
      var pipe = 0
      while (pipe < pipeStorages.size) {
        val (dest, packetSize, capacity) = pipeStorages(pipe)
        pipe += 1
        val header =
          Vec(0L, 0L, capacity, packetSize).flatMap(word => Vec.tabulate(4)(at => (word >>> (at * 8)) & 0xffL))
        val bytes = PipeLayout.Packets + packetSize * capacity
        if (packetSize <= 0L || capacity <= 0L || bytes > Int.MaxValue)
          return Left(Fault.InvalidRequest(s"SPIR-V pipe storage %${id(dest)} of $capacity $packetSize-byte packets"))
        val array   = largestId + 1
        val pointer = largestId + 2
        val image   = largestId + 3
        largestId += 3
        types.update(array, RuntimeType.Array(byte, bytes.unsafe[Long >= 0]))
        types.update(pointer, RuntimeType.Pointer(StorageClass.CrossWorkgroup, array))
        constants.update(image, Constant.Bits(array, header ++ Vec.fill((bytes - header.size).toInt)(0L)))
        globals.update(id(dest), Global(pointer, StorageClass.CrossWorkgroup, Some(image)))
        valueTypes.update(id(dest), pointer)
      }
    }
    // Conditional entry points take forward references to their conditions.
    var conditional = 0
    while (conditional < module.instructions.size) {
      module.instructions(conditional) match {
        case Instruction.ConditionalEntryPointINTEL(condition, executionModel, entryPoint, name, interfaces)
            if constants.get(id(condition)).flatMap(scalarBits(_)).exists(_ != 0L) =>
          entry(Instruction.EntryPoint(executionModel, entryPoint, name, interfaces)) match {
            case Left(error) => return Left(error)
            case Right(())   => ()
          }
        case _ => ()
      }
      conditional += 1
    }
    // Constant builtins resolve after the complete stream, including forward declarations.
    // OpenCL also uses WorkgroupSize on input variables; the dispatch supplies those.
    val builtinSize = builtins.toSeq.collect {
      case (variable, BuiltIn.WorkgroupSize) if constants.contains(variable) => variable
    }.sorted.foldLeft[Either[Fault, Option[LaunchGeometry.Dimensions]]](Right(None)) { (result, variable) =>
      result.flatMap { previous =>
        constants(variable) match {
          case Constant.Bits(_, lanes) if lanes.size == 3 =>
            positiveTriple(lanes(0), lanes(1), lanes(2))
              .toRight(
                Fault.InvalidRequest(
                  s"SPIR-V WorkgroupSize %$variable has invalid dimensions: ${lanes.mkString(", ")}"
                )
              )
              .flatMap { size =>
                if (previous.exists(_ != size)) Left(Fault.InvalidRequest("SPIR-V WorkgroupSize constants disagree"))
                else Right(Some(size))
              }
          case _ => Left(Fault.InvalidRequest(s"SPIR-V WorkgroupSize %$variable must have three integer components"))
        }
      }
    } match {
      case Left(error)  => return Left(error)
      case Right(value) => value
    }

    localSizeIds.foreach { case (entryPoint, mode) =>
      localSizeId(constants, mode, entryPoint, workGroupSizes, workGroupSizeHints)
    }
    val invalidDescriptorArray = vulkanEntries.nonEmpty && descriptorSlots.keys.view.exists { variable =>
      globals.get(variable).exists { global =>
        types.get(global.pointerType) match {
          case Some(RuntimeType.Pointer(_, pointee)) => types.get(pointee) match {
              case Some(RuntimeType.Array(element, count)) =>
                count <= 0 || count > 4096 || types.get(element).exists {
                  case RuntimeType.Array(_, _) => true
                  case _                       => false
                }
              case _ => false
            }
          case _ => false
        }
      }
    }
    if (invalidDescriptorArray)
      return Left(Fault.Unsupported("descriptor arrays require one fixed dimension of at most 4096 elements"))
    def payloadConstant(id: Option[Int]): Option[Long]             = id.flatMap(constants.get).flatMap(scalarBits)
    val resolvedPayloadTypes: Map[Int, WorkGraph.PayloadArrayType] = payloadDecls.toMap.map { case (typeId, decl) =>
      typeId -> WorkGraph.PayloadArrayType(
        element = decl.element,
        nodeName = decl.nodeName,
        node = decl.nodeName.flatMap(strings.get).flatMap(_.refine[NonEmpty[String]].toOption),
        maxPayloads = payloadConstant(decl.maxPayloads).getOrElse(0L),
        baseIndex = payloadConstant(decl.baseIndex).getOrElse(0L),
        arraySize = payloadConstant(decl.arraySize),
        sparse = decl.sparse,
        sharesLimitsWith = decl.sharesLimitsWith
      )
    }
    val modesByFunction = nodeModes.toSeq.groupBy(_._1).view.mapValues(_.map(_._2)).toMap
    val declaresEnqueue = module.instructions.exists {
      case Instruction.Capability(capability) => unsigned(capability) == Capability.ShaderEnqueueAMDX
      case _                                  => false
    }
    def modeIds(mode: Operand): Seq[Int]                   = mode.words.toSeq.drop(1).map(_.raw)
    def modeConstant(mode: Operand, at: Int): Option[Long] =
      modeIds(mode).lift(at).flatMap(constants.get).flatMap(scalarBits)
    def modeTriple(mode: Operand): Option[(Long, Long, Long)] =
      for {
        x <- modeConstant(mode, 0)
        y <- modeConstant(mode, 1)
        z <- modeConstant(mode, 2)
      } yield (x, y, z)
    val nodes: Map[NonEmpty[String], WorkGraph.Node] =
      if (!declaresEnqueue && modesByFunction.isEmpty) Map.empty
      else entryPoints.toSeq.map { case (name, function) =>
        val node = modesByFunction.getOrElse(function, Seq.empty).foldLeft(WorkGraph.Node(name, function)) {
          (node, mode) =>
            unsigned(mode) match {
              case ExecutionMode.CoalescingAMDX       => node.copy(coalescing = true)
              case ExecutionMode.IsApiEntryAMDX       => node.copy(apiEntry = modeConstant(mode, 0).forall(_ != 0L))
              case ExecutionMode.MaxNodeRecursionAMDX => node.copy(maxRecursion = modeConstant(mode, 0).getOrElse(0L))
              case ExecutionMode.StaticNumWorkgroupsAMDX => node.copy(staticWorkgroups = modeTriple(mode))
              case ExecutionMode.MaxNumWorkgroupsAMDX    => node.copy(maxWorkgroups = modeTriple(mode))
              case ExecutionMode.ShaderIndexAMDX     => node.copy(shaderIndex = modeConstant(mode, 0).getOrElse(-1L))
              case ExecutionMode.SharesInputWithAMDX => node.copy(sharesInputWith = modeIds(mode).headOption)
              case _                                 => node
            }
        }
        name -> node
      }.toMap
    val nodesByIndex = nodes.toSeq
      .collect { case (name, node) if node.shaderIndex >= 0 => (node.shaderIndex, name) }
      .foldLeft[Map[Long, NonEmpty[String]]](Map.empty) { case (byIndex, (index, name)) =>
        byIndex.get(index) match {
          case Some(other) =>
            return Left(Fault.InvalidRequest(s"SPIR-V nodes '$other' and '$name' share ShaderIndexAMDX $index"))
          case None => byIndex.updated(index, name)
        }
      }
    val workGraph = WorkGraph.Module(
      nodes = nodes,
      byIndex = nodesByIndex,
      payloadTypes = resolvedPayloadTypes,
      strings = strings.toMap,
      dispatchIndirect = dispatchIndirect.toMap,
      trackFinishWriting = trackFinishWriting.toSet
    )
    val definedNames     = names.toMap
    val recursive        = recursiveFunctions(module, functions.toMap)
    val definedFunctions = functions.toMap.view.mapValues { function =>
      function.copy(recursive = recursive.contains(function.id))
    }.toMap
    val collectives = collectiveFunctions(module, definedFunctions, definedNames)
    Right(Tables(
      module = module,
      types = types.toMap,
      constantData = constants.toMap,
      globals = globals.toMap,
      descriptorBindings = descriptorSlots.view.flatMap { case (variable, slot) =>
        descriptorSets.get(variable).map(set => variable -> (set -> slot))
      }.toMap,
      builtins = builtins.toMap,
      alignmentDecorations = alignmentDecorations.toMap,
      arrayStrides = arrayStrides.toMap,
      memberOffsets = memberOffsets.toMap,
      memberMatrixLayouts = matrixStrides.map { case (key, stride) =>
        key -> VMMemory.MatrixLayout(stride, rowMajorMatrices.contains(key))
      }.toMap,
      packedStructures = packedStructures.toSet,
      byValueParameters = byValueParameters.toSet,
      saturatedConversions = saturatedConversions.toSet,
      roundingModes = roundingModes.toMap,
      extendedInstructionSets = extendedInstructionSets.toMap,
      entryPoints = SeqMap.from(entryPoints),
      entryPointInterfaces = entryPointInterfaces.toMap,
      vulkanEntries = vulkanEntries.toSet,
      graphicsEntries = graphicsEntries.toSet,
      subgroupSizes = subgroupSizes.toMap,
      cooperativeMatrices = cooperativeMatrices.toMap,
      tensorLayouts = tensorLayouts.toMap,
      tensorViews = tensorViews.toMap,
      workGroupSizes = workGroupSizes.toMap,
      builtinWorkGroupSize = builtinSize,
      workGroupSizeHints = workGroupSizeHints.toMap,
      functions = definedFunctions,
      names = definedNames,
      collectiveFunctions = collectives,
      laneObservingFunctions = laneObservingFunctions(module, definedFunctions, collectives, types, valueTypes),
      valueTypes = valueTypes.toMap,
      untypedPointee = untypedPointee,
      workGraph = workGraph,
      idBound = largestId + 1
    ))
  }

  private def image(
      types: scala.collection.Map[Int, RuntimeType],
      instruction: Instruction.TypeImage
  ): Either[Fault, RuntimeType] = {
    val sampledType  = id(instruction.sampledType)
    val dim          = unsigned(instruction.dim)
    val depth        = unsigned(instruction.depth)
    val arrayed      = unsigned(instruction.arrayed)
    val multisampled = unsigned(instruction.mS)
    val sampled      = unsigned(instruction.sampled)
    val format       = unsigned(instruction.imageFormat)
    if (sampled == 1L && multisampled == 1L)
      Either.cond(
        dim == Dim.Value2D && arrayed <= 1L,
        RuntimeType.MultisampledTexture(arrayed == 1L),
        Fault.Unsupported("multisampled textures require 2D views")
      )
    else if (dim == Dim.SubpassData)
      Either.cond(
        arrayed == 0L && sampled == 2L && format == ImageFormat.Unknown && multisampled <= 1L,
        RuntimeType.InputAttachment(sampledType, multisampled == 1L),
        Fault.Unsupported("input attachments require non-arrayed SubpassData images")
      )
    else if (sampled == 1L && dim == Dim.Cube)
      Either.cond(
        arrayed <= 1L && multisampled == 0L,
        RuntimeType.CubeTexture(arrayed == 1L),
        Fault.Unsupported("cube textures require single-sample views")
      )
    else if (sampled == 1L)
      Either.cond(
        Set[Long](Dim.Value1D, Dim.Value2D, Dim.Value3D, Dim.Buffer).contains(dim) && arrayed <= 1L &&
          !((dim == Dim.Buffer || dim == Dim.Value3D) && arrayed != 0L) && multisampled == 0L,
        RuntimeType.Texture(
          if (dim == Dim.Value3D) 3 else if (dim == Dim.Value2D) 2 else 1,
          dim == Dim.Buffer,
          arrayed == 1L
        ),
        Fault.Unsupported("sampled images currently require single-sample 1D/2D/3D or texel-buffer views")
      )
    else if (sampled == 0L && format == ImageFormat.Unknown)
      // OpenCL images take their format from the bound image, and the kernel decides how to access them.
      Either.cond(
        Set[Long](Dim.Value1D, Dim.Value2D, Dim.Value3D, Dim.Buffer).contains(dim) && depth <= 1L && arrayed <= 1L &&
          !((dim == Dim.Buffer || dim == Dim.Value3D) && arrayed != 0L) && multisampled == 0L,
        RuntimeType.StorageImage(
          sampledType,
          ImageFormat.Unknown,
          if (dim == Dim.Value3D) 3 else if (dim == Dim.Value2D) 2 else 1,
          dim == Dim.Buffer,
          arrayed == 1L
        ),
        Fault.Unsupported("OpenCL images require single-sample 1D, 2D, 3D or buffer views")
      )
    else {
      val floating = ImageFormats.floatingStorage(format.toInt)
      Either.cond(
        Set[Long](Dim.Value1D, Dim.Value2D, Dim.Value3D, Dim.Cube, Dim.Buffer).contains(dim) && depth <= 2L &&
          arrayed <= 1L &&
          !((dim == Dim.Buffer || dim == Dim.Value3D) && arrayed != 0L) && multisampled == 0L &&
          sampled == 2L &&
          (floating || ImageFormats.integer(format.toInt).isDefined) &&
          (if (floating) types.get(sampledType).contains(RuntimeType.Floating(32))
           else types.get(sampledType).exists {
             case RuntimeType.Integer(width, _) => width == 32
             case _                             => false
           }),
        RuntimeType.StorageImage(
          sampledType,
          format.toInt,
          if (dim == Dim.Value3D) 3 else if (dim == Dim.Value2D || dim == Dim.Cube) 2 else 1,
          dim == Dim.Buffer,
          arrayed == 1L,
          dim == Dim.Cube
        ),
        Fault.Unsupported(
          "SPIR-V storage images require supported 1D/2D/3D/cube or texel-buffer formats with matching scalar type and no multisampling"
        )
      )
    }
  }

  private def body(module: Module, function: Function): Iterator[Instruction] =
    Iterator.range(function.start + 1, function.end).map(module.instructions(_))

  private def collectiveFunctions(module: Module, functions: Map[Int, Function], names: Map[Int, String]): Set[Int] =
    reaching(module, functions)(collective(_, names))

  /** Functions whose invocations can see what another invocation wrote or wait for one: the collectives, and every
    * function that reads or orders memory shared beyond one invocation, or hands such a pointer to a call.
    */
  private def laneObservingFunctions(
      module: Module,
      functions: Map[Int, Function],
      collectives: Set[Int],
      types: scala.collection.Map[Int, RuntimeType],
      valueTypes: scala.collection.Map[Int, Int]
  ): Set[Int] = {
    def pointerClass(value: Int): Option[Int] = valueTypes.get(value).flatMap(types.get).collect {
      case RuntimeType.Pointer(storageClass, _) => storageClass
    }
    def sharedClass(storageClass: Int): Boolean = storageClass match {
      case StorageClass.Function | StorageClass.Private | StorageClass.Input | StorageClass.Output |
          StorageClass.UniformConstant | StorageClass.PushConstant => false
      case _ => true
    }
    def read(pointer: Operand): Boolean             = pointerClass(id(pointer)).forall(sharedClass)
    def observes(instruction: Instruction): Boolean = instruction match {
      case Instruction.Load(_, _, pointer, _)                                            => read(pointer)
      case Instruction.CopyMemory(_, source, _, _)                                       => read(source)
      case Instruction.CopyMemorySized(_, source, _, _, _)                               => read(source)
      case Instruction.Store(_, _, _)                                                    => false
      case Instruction.FunctionCall(function = called) if functions.contains(id(called)) => false
      case other                                                                         =>
        val opcode = other.opcode
        VMLowering.isMemoryPoint(opcode) || opcode == "OpControlBarrier" || opcode.contains("FunctionPointerCall") ||
        opcode.contains("Enqueue") || opcode.startsWith("OpGroup") || opcode.startsWith("OpSubgroup") ||
        ((opcode == "OpFunctionCall" || opcode == "OpExtInst") &&
          other.operands.exists(operand => operand.words.nonEmpty && pointerClass(id(operand)).exists(sharedClass)))
    }
    reaching(module, functions)(instruction => observes(instruction)) ++ collectives
  }

  // Fixed-point reachability uses mutable work sets to avoid rebuilding the call graph on each iteration.
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def reaching(module: Module, functions: Map[Int, Function])(direct: Instruction => Boolean): Set[Int] = {
    val result = mutable.HashSet.from(functions.values.collect {
      case function if body(module, function).exists(direct) => function.id
    })
    var changed = true
    while (changed) {
      changed = false
      functions.values.foreach { function =>
        if (
          !result.contains(function.id) && body(module, function).exists {
            case Instruction.FunctionCall(function = called) => result.contains(id(called))
            case _                                           => false
          }
        ) { result += function.id; changed = true }
      }
    }
    result.toSet
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def recursiveFunctions(module: Module, functions: Map[Int, Function]): Set[Int] = {
    val all    = functions.keySet
    val direct = functions.values.map { function =>
      function.id -> body(module, function).collect { case Instruction.FunctionCall(function = called) =>
        id(called)
      }.toSet
    }.toMap
    val indirect = functions.values.collect {
      case function
          if body(module, function).exists {
            case Instruction.FunctionPointerCallINTEL(_, _, sources) => sources.nonEmpty
            case _                                                   => false
          } =>
        function.id
    }.toSet
    def successors(function: Int): Iterator[Int] =
      direct.getOrElse(function, Set.empty).iterator ++
        (if (indirect.contains(function)) all.iterator
         else Iterator.empty)
    val index     = mutable.HashMap.empty[Int, Int]
    val low       = mutable.HashMap.empty[Int, Int]
    val onStack   = mutable.HashSet.empty[Int]
    val stack     = mutable.ArrayBuffer.empty[Int]
    val frames    = mutable.ArrayBuffer.empty[(Int, Iterator[Int])]
    val members   = mutable.ArrayBuffer.empty[Int]
    val recursive = mutable.HashSet.empty[Int]
    var next      = 0
    functions.keysIterator.foreach { root =>
      if (!index.contains(root)) {
        index(root) = next
        low(root) = next
        next += 1
        stack += root
        onStack += root
        frames += ((root, successors(root)))
        while (frames.nonEmpty) {
          val (function, edges) = frames.last
          if (edges.hasNext) {
            val called = edges.next()
            if (!index.contains(called)) {
              index(called) = next
              low(called) = next
              next += 1
              stack += called
              onStack += called
              frames += ((called, successors(called)))
            } else if (onStack.contains(called)) low(function) = math.min(low(function), index(called))
          } else {
            frames.remove(frames.size - 1)
            if (low(function) == index(function)) {
              members.clear()
              var member = -1
              while (member != function) {
                member = stack.remove(stack.size - 1)
                onStack -= member
                members += member
              }
              if (members.size > 1 || successors(function).contains(function)) recursive ++= members
            }
            if (frames.nonEmpty) {
              val caller = frames.last._1
              low(caller) = math.min(low(caller), low(function))
            }
          }
        }
      }
    }
    recursive.toSet
  }

  private def collective(instruction: Instruction, names: Map[Int, String]): Boolean = instruction match {
    case value if VMCollectives.isNonUniform(value) => true
    case Instruction.DPdx(
          _,
          _,
          _
        ) | Instruction.DPdy(_, _, _) | Instruction.Fwidth(_, _, _) | Instruction.DPdxFine(_, _, _) |
        Instruction.DPdyFine(
          _,
          _,
          _
        ) | Instruction.FwidthFine(_, _, _) | Instruction.DPdxCoarse(_, _, _) | Instruction.DPdyCoarse(_, _, _) |
        Instruction.FwidthCoarse(_, _, _) | Instruction.ImageSampleImplicitLod(
          _,
          _,
          _,
          _,
          _
        ) | Instruction.ImageSampleDrefImplicitLod(_, _, _, _, _, _) |
        Instruction.ImageSampleProjImplicitLod(
          _,
          _,
          _,
          _,
          _
        ) | Instruction.ImageSampleProjDrefImplicitLod(_, _, _, _, _, _) |
        Instruction.ImageQueryLod(_, _, _, _) => true
    case Instruction.GroupAny(_, _, _, _) | Instruction.GroupAll(
          _,
          _,
          _,
          _
        ) | Instruction.GroupUMin(_, _, _, _, _) | Instruction.GroupUMax(_, _, _, _, _) |
        Instruction.GroupSMin(_, _, _, _, _) | Instruction.GroupSMax(
          _,
          _,
          _,
          _,
          _
        ) | Instruction.GroupIAdd(_, _, _, _, _) | Instruction.GroupIMulKHR(_, _, _, _, _) |
        Instruction.GroupBitwiseAndKHR(
          _,
          _,
          _,
          _,
          _
        ) | Instruction.GroupBitwiseOrKHR(_, _, _, _, _) | Instruction.GroupBitwiseXorKHR(_, _, _, _, _) |
        Instruction.GroupLogicalAndKHR(
          _,
          _,
          _,
          _,
          _
        ) | Instruction.GroupLogicalOrKHR(_, _, _, _, _) | Instruction.GroupLogicalXorKHR(_, _, _, _, _) |
        Instruction.GroupFAdd(_, _, _, _, _) | Instruction.GroupFMin(
          _,
          _,
          _,
          _,
          _
        ) | Instruction.GroupFMax(_, _, _, _, _) | Instruction.GroupFMulKHR(_, _, _, _, _) |
        Instruction.SubgroupShuffleINTEL(_, _, _, _) | Instruction.SubgroupShuffleXorINTEL(_, _, _, _) |
        Instruction.SubgroupShuffleUpINTEL(_, _, _, _, _) | Instruction.SubgroupShuffleDownINTEL(_, _, _, _, _) |
        Instruction.GroupBroadcast(_, _, _, _, _) | Instruction.ControlBarrier(
          _,
          _,
          _
        ) | Instruction.ControlBarrierWaitEXT(_, _, _) | Instruction.GroupWaitEvents(_, _, _) |
        Instruction.MemoryNamedBarrier(
          _,
          _,
          _
        ) | Instruction.SubgroupMatrixMultiplyAccumulateINTEL(_, _, _, _, _, _, _) |
        Instruction.GroupReserveReadPipePackets(_, _, _, _, _, _, _) |
        Instruction.GroupReserveWritePipePackets(_, _, _, _, _, _, _) |
        Instruction.ReadPipeBlockingALTERA(_, _, _, _) | Instruction.WritePipeBlockingALTERA(_, _, _, _) => true
    case Instruction.FunctionCall(function = called) => names.get(id(called)).exists(OpenCLBuiltins.collective)
    case _                                           => false
  }

  // Composite decoding walks constituents directly and exits on the first undefined one.
  private val addressing = Set(
    SPIRV.Opcode.AccessChain,
    SPIRV.Opcode.InBoundsAccessChain,
    SPIRV.Opcode.PtrAccessChain,
    SPIRV.Opcode.InBoundsPtrAccessChain,
    SPIRV.Opcode.PtrCastToGeneric,
    SPIRV.Opcode.GenericCastToPtr,
    SPIRV.Opcode.Bitcast
  )

  private def literalSampler(typeId: Int, addressing: Long, normalised: Long, filter: Long): Constant = {
    import ImageDescriptor.*
    val mode = addressing match {
      case 2L => AddressMode.ClampToBorder
      case 3L => AddressMode.Repeat
      case 4L => AddressMode.MirroredRepeat
      case _  => AddressMode.ClampToEdge
    }
    val filtering = if (filter == 1L) Filter.Linear else Filter.Nearest
    val words     = Array.fill(SamplerWord.Count)(0L)
    words(SamplerWord.MinFilter) = filtering
    words(SamplerWord.MagFilter) = filtering
    words(SamplerWord.AddressU) = mode
    words(SamplerWord.AddressV) = mode
    words(SamplerWord.AddressW) = mode
    words(SamplerWord.Unnormalized) = if (normalised == 0L) 1L else 0L
    words(SamplerWord.BorderColour) = BorderColour.FloatTransparentBlack
    words(SamplerWord.MaxLod) = java.lang.Float.floatToRawIntBits(1000f).toLong
    words(SamplerWord.MipmapMode) = MipmapMode.Nearest
    Constant.Sampler(typeId, Vec.from(words))
  }

  private val pointerCasts = Set(SPIRV.Opcode.PtrCastToGeneric, SPIRV.Opcode.GenericCastToPtr, SPIRV.Opcode.Bitcast)

  private val hostAccessDecorations =
    Set(Decoration.HostAccessINTEL.toLong, ExtensionEnumerants.legacyHostAccess.value)

  private def isAddress(constant: Option[Constant]): Boolean = constant.exists {
    case Constant.GlobalAddress(_, _, _, _) => true
    case _                                  => false
  }

  private def globalAddress(
      constants: scala.collection.Map[Int, Constant],
      resultType: Int,
      opcode: Int,
      operands: Vec[Int]
  ): Option[Constant] = {
    val indexes = operands.tail.map(operand =>
      constants.get(operand).collect { case Constant.Bits(_, lanes) if lanes.size == 1 => lanes.head }
    )
    if (indexes.exists(_.isEmpty)) None
    else {
      val values = indexes.flatten
      opcode match {
        case SPIRV.Opcode.PtrAccessChain | SPIRV.Opcode.InBoundsPtrAccessChain if values.nonEmpty =>
          Some(Constant.GlobalAddress(resultType, operands.head, Some(values.head), values.tail))
        case SPIRV.Opcode.AccessChain | SPIRV.Opcode.InBoundsAccessChain =>
          Some(Constant.GlobalAddress(resultType, operands.head, None, values))
        case _ if values.isEmpty => Some(Constant.GlobalAddress(resultType, operands.head, None, Vec.empty))
        case _                   => None
      }
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.return", "scalafix:DisableSyntax.var"))
  private def constantComposite(
      types: scala.collection.Map[Int, RuntimeType],
      constants: scala.collection.Map[Int, Constant],
      globals: scala.collection.Map[Int, Global],
      resultType: Operand,
      destination: Operand,
      constituents: Vec[Operand]
  ): Either[Fault, Constant] = {
    val lanes    = Array.newBuilder[Long]
    val pointers = Vec.newBuilder[(Int, Int)]
    var count    = 0
    var index    = 0
    while (index < constituents.size) {
      val constituent = id(constituents(index))
      constants.get(constituent) match {
        case Some(Constant.Bits(_, values)) =>
          lanes ++= values
          count += values.size
        // Composite leaves use the same zero pointer representation as OpConstantNull aggregates.
        case Some(Constant.NullPointer(_, _, _)) =>
          lanes += 0L
          count += 1
        case Some(Constant.GlobalAddress(_, _, _, _)) =>
          lanes += 0L
          pointers += count -> constituent
          count += 1
        case Some(Constant.Composite(_, values, nested)) =>
          lanes ++= values
          pointers ++= nested.map((lane, target) => (count + lane) -> target)
          count += values.size
        case Some(Constant.Sampler(_, _)) =>
          return Left(Fault.Unsupported(s"SPIR-V composite constant %${id(destination)} contains a sampler"))
        case Some(Constant.FunctionPointer(_, _)) =>
          return Left(Fault.Unsupported(s"SPIR-V composite constant %${id(destination)} contains a function pointer"))
        case None if globals.contains(constituent) =>
          lanes += 0L
          pointers += count -> constituent
          count += 1
        case None => return Left(Fault.InvalidRequest(s"SPIR-V value %$constituent is undefined"))
      }
      index += 1
    }
    val result    = Vec.from(lanes.result())
    val addresses = pointers.result()
    scalarLeafCount(types, id(resultType)).flatMap(expected =>
      Either.cond(
        result.size == expected.raw,
        if (addresses.isEmpty) Constant.Bits(id(resultType), result)
        else Constant.Composite(id(resultType), result, addresses),
        Fault.InvalidRequest(
          s"SPIR-V composite constant %${id(destination)} has ${result.size} scalar leaves, expected $expected"
        )
      )
    )
  }

  private def positiveTriple(x: Long, y: Long, z: Long): Option[LaunchGeometry.Dimensions] =
    for {
      width  <- x.refine[Long in 1L ~ 2147483647L].toOption
      height <- y.refine[Long in 1L ~ 2147483647L].toOption
      depth  <- z.refine[Long in 1L ~ 2147483647L].toOption
    } yield LaunchGeometry.Dimensions(width.toIntExact.widen, height.toIntExact.widen, depth.toIntExact.widen)

  /** A literal constant; specialisation constants declare their default value. */
  private object ScalarConstant {
    def unapply(instruction: Instruction): Option[(Operand, Operand, Operand)] = instruction match {
      case Instruction.Constant(resultType, dest, value)     => Some((resultType, dest, value))
      case Instruction.SpecConstant(resultType, dest, value) => Some((resultType, dest, value))
      case _                                                 => None
    }
  }

  /** A composite constant; specialisation constants declare their default constituents. */
  private object CompositeConstant {
    def unapply(instruction: Instruction): Option[(Operand, Operand, Vec[Operand])] = instruction match {
      case Instruction.ConstantComposite(resultType, dest, constituents)     => Some((resultType, dest, constituents))
      case Instruction.SpecConstantComposite(resultType, dest, constituents) => Some((resultType, dest, constituents))
      case _                                                                 => None
    }
  }

  /** The capabilities the VM executes, which OpSpecConstantCapabilitiesINTEL tests modules against: the OpenCL kernel
    * capabilities the OpenCL driver reports.
    */
  private val SupportedCapabilities: Set[Int] = Set(
    Capability.Addresses,
    Capability.Linkage,
    Capability.Kernel,
    Capability.Vector16,
    Capability.Float16Buffer,
    Capability.Float16,
    Capability.Float64,
    Capability.Int64,
    Capability.Int64Atomics,
    Capability.ImageBasic,
    Capability.ImageReadWrite,
    Capability.Pipes,
    Capability.Groups,
    Capability.DeviceEnqueue,
    Capability.LiteralSampler,
    Capability.Int16,
    Capability.GenericPointer,
    Capability.Int8,
    Capability.Sampled1D,
    Capability.Image1D,
    Capability.SampledBuffer,
    Capability.ImageBuffer,
    Capability.SubgroupDispatch,
    Capability.GroupNonUniform,
    Capability.GroupNonUniformVote,
    Capability.GroupNonUniformArithmetic,
    Capability.GroupNonUniformBallot,
    Capability.GroupNonUniformShuffle,
    Capability.GroupNonUniformShuffleRelative,
    Capability.GroupNonUniformClustered,
    Capability.UniformDecoration,
    Capability.SubgroupShuffleINTEL,
    Capability.SubgroupBufferBlockIOINTEL,
    Capability.SubgroupImageBlockIOINTEL,
    Capability.ExpectAssumeKHR,
    Capability.DotProductInput4x8Bit,
    Capability.DotProductInput4x8BitPacked,
    Capability.DotProduct,
    Capability.BitInstructions,
    Capability.GroupNonUniformRotateKHR,
    Capability.ShaderClockKHR,
    Capability.SubgroupImageMediaBlockIOINTEL,
    Capability.BFloat16ConversionINTEL,
    Capability.SplitBarrierEXT,
    Capability.SubgroupMatrixMultiplyAccumulateINTEL,
    Capability.TaskSequenceALTERA,
    Capability.BlockingPipesALTERA
  )

  /** The cooperative matrix types of SPV_KHR_cooperative_matrix and SPV_NV_cooperative_matrix, whose matrices are
    * accumulators unless a use says otherwise.
    */
  private object CooperativeMatrixType {
    def unapply(instruction: Instruction): Option[(Operand, Operand, Operand, Operand, Option[Operand], Boolean)] =
      instruction match {
        case Instruction.TypeCooperativeMatrixKHR(dest, component, _, rows, columns, use) =>
          Some((dest, component, rows, columns, Some(use), false))
        case Instruction.TypeCooperativeMatrixNV(dest, component, _, rows, columns) =>
          Some((dest, component, rows, columns, None, true))
        case _ => None
      }
  }

  /** SPV_KHR_constant_data's array constants, specialisation constants declaring their defaults. */
  private object DataConstant {
    def unapply(instruction: Instruction): Option[(Operand, Operand, Vec[Operand])] = instruction match {
      case Instruction.ConstantDataKHR(resultType, dest, data)     => Some((resultType, dest, data))
      case Instruction.SpecConstantDataKHR(resultType, dest, data) => Some((resultType, dest, data))
      case _                                                       => None
    }
  }

  /** SPV_EXT_replicated_composites' constants, every constituent of which is one value. */
  private object ReplicatedConstant {
    def unapply(instruction: Instruction): Option[(Operand, Operand, Operand)] = instruction match {
      case Instruction.ConstantCompositeReplicateEXT(resultType, dest, value)     => Some((resultType, dest, value))
      case Instruction.SpecConstantCompositeReplicateEXT(resultType, dest, value) => Some((resultType, dest, value))
      case _                                                                      => None
    }
  }

  /** The number of constituents a composite of `typeId` is built from. */
  def constituentCount(types: scala.collection.Map[Int, RuntimeType], typeId: Int): Option[Int] =
    types.get(typeId).collect {
      case RuntimeType.VectorType(_, count)                     => count
      case RuntimeType.MatrixType(_, count)                     => count
      case RuntimeType.Array(_, count) if count <= Int.MaxValue => count.toInt
      case RuntimeType.Structure(members)                       => members.size
    }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def constantBits(words: Vec[Long], index: Int, bits: Int): Long = {
    var value = 0L
    var bit   = 0
    while (bit < bits) {
      val at = index.toLong * bits + bit
      value |= ((words((at / 32).toInt) >>> (at % 32)) & 1L) << bit
      bit += 1
    }
    value
  }

  /** An array of integers whose bits pack, without padding and lowest first, into `data`'s words. */
  private def constantData(
      types: scala.collection.Map[Int, RuntimeType],
      resultType: Operand,
      destination: Operand,
      data: Vec[Operand]
  ): Either[Fault, Constant] = {
    val words = data.flatMap(operand => Vec.from(operand.words.map(_.toUnsigned.toLong)))
    types.get(id(resultType)) match {
      case Some(RuntimeType.Array(element, count)) =>
        types.get(element) match {
          case Some(RuntimeType.Integer(width, _)) if count.raw * width.raw <= words.size * 32L =>
            val bits = width
            Right(Constant.Bits(
              id(resultType),
              Vec.tabulate(count.toInt)(constantBits(words, _, bits))
            ))
          case _ =>
            Left(Fault.InvalidRequest(s"SPIR-V constant data %${id(destination)} does not fill an integer array"))
        }
      case _ => Left(Fault.InvalidRequest(s"SPIR-V constant data %${id(destination)} is not an array"))
    }
  }

  private def localSize(x: Word, y: Word, z: Word): Option[LaunchGeometry.Dimensions] =
    positiveTriple(x.toUnsigned.toLong, y.toUnsigned.toLong, z.toUnsigned.toLong)

  private def localSizeId(
      constants: scala.collection.Map[Int, Constant],
      mode: Operand,
      entryPoint: Int,
      sizes: mutable.Map[Int, LaunchGeometry.Dimensions],
      hints: mutable.Map[Int, LaunchGeometry.Dimensions]
  ): Unit =
    if (mode.words.length >= 4) {
      val target = unsigned(mode) match {
        case ExecutionMode.LocalSizeId     => Some(sizes)
        case ExecutionMode.LocalSizeHintId => Some(hints)
        case _                             => None
      }
      for {
        table <- target
        x     <- constants.get(mode.words(1).raw).flatMap(scalarBits(_))
        y     <- constants.get(mode.words(2).raw).flatMap(scalarBits(_))
        z     <- constants.get(mode.words(3).raw).flatMap(scalarBits(_))
        size  <- positiveTriple(x, y, z)
      } table.update(entryPoint, size)
    }

  def scalarBits(value: Constant): Option[Long] = value match {
    case Constant.Bits(_, values) if values.size == 1 => Some(values.head)
    case _                                            => None
  }

  /** The SPV_EXT_float8 encodings of `OpTypeFloat` with a width of 8. */
  private def float8(encoding: Long): Option[Minifloat] = encoding match {
    case 4214L => Some(Minifloat.E4M3)
    case 4215L => Some(Minifloat.E5M2)
    case _     => None
  }

  // Narrow signed literals arrive sign-extended, but every runtime producer holds scalars masked to their width.
  private def literalBits(types: collection.Map[Int, RuntimeType], resultType: Int, operand: Operand): Long = {
    def word(index: Int): Long = if (index < operand.words.size) operand.words(index).toUnsigned.toLong else 0L
    val bits                   = word(0) | (word(1) << 32)
    types.get(resultType) match {
      case Some(RuntimeType.Integer(width, _)) => bits & Bits.mask(width.widen)
      case Some(RuntimeType.Floating(width))   => bits & Bits.mask(width.widen)
      case Some(RuntimeType.Float8(_))         => bits & 0xffL
      case _                                   => bits
    }
  }
}
