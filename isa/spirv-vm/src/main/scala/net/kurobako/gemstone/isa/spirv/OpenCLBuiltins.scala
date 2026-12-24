package net.kurobako.gemstone.isa.spirv

import ExtendedInstruction.OpenClStd as OpenCL
import Op.*
import VMCollectives.Kind as CollectiveKind
import VMCollectives.Payload as CollectivePayload
import VMCollectives.Request as CollectiveRequest
import VMInvocation.*
import VMProgram.*
import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.binary.Bits.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.constraint.auto.*
import net.kurobako.gemstone.semantics.*
import net.kurobako.gemstone.vm.*

/** OpenCL C builtins and LLVM intrinsics that compilers leave as calls to bodiless functions. They resolve when the
  * call site lowers.
  */
private object OpenCLBuiltins {
  def broadcastScope(name: String): Option[Int] =
    if (name.startsWith("_Z19sub_group_broadcast")) Some(Scope.Subgroup)
    else if (name.startsWith("_Z20work_group_broadcast")) Some(Scope.Workgroup)
    else None

  def collective(name: String): Boolean = name match {
    case "_Z7barrierj" | "_Z17sub_group_barrierj" | "_Z29work_group_scan_exclusive_addi" | "_Z29work_group_scan_exclusive_addl" |
        "_Z28sub_group_scan_exclusive_addi" => true
    case value => broadcastScope(value).isDefined || value.startsWith("_Z26intel_sub_group_shuffle_up")
  }

  /** Builtins indexed by a work dimension, and the label their faults use. */
  private val dimensioned: Map[String, (String, (Invocation, Int) => Long)] = Map(
    "_Z12get_local_idj"            -> ("get_local_id", _.local(_)),
    "_Z12get_group_idj"            -> ("_Z12get_group_idj", _.group(_)),
    "_Z14get_local_sizej"          -> ("_Z14get_local_sizej", _.workgroupSize(_)),
    "_Z23get_enqueued_local_sizej" -> ("_Z23get_enqueued_local_sizej", _.enqueuedWorkgroupSize(_)),
    "_Z13get_global_idj"           -> ("get_global_id", _.global(_)),
    "_Z15get_global_sizej"         -> ("_Z15get_global_sizej", _.globalSize(_)),
    "_Z17get_global_offsetj"       -> ("_Z17get_global_offsetj", _.globalOffset(_)),
    "_Z14get_num_groupsj"          -> ("_Z14get_num_groupsj", _.numWorkgroups(_))
  )

  private val subgroup: Map[String, Invocation => Long] = Map(
    "_Z18get_sub_group_sizev"     -> (_.subgroupSize.toLong),
    "_Z22get_sub_group_local_idv" -> (_.subgroupLocal.toLong),
    "_Z16get_sub_group_idv"       -> (_.subgroupIndex.toLong),
    "_Z18get_num_sub_groupsv"     -> (_.numSubgroups)
  )

  private val AtomicName =
    """_Z(8atom_inc|8atom_dec|8atom_max|8atom_min|9atom_xchg|10atomic_inc|10atomic_dec|10atomic_max|10atomic_min|11atomic_xchg)PU3AS[13]V([ijlmf])([ijlmf]?)""".r

  private val atomicOperations: Map[String, AtomicOperation] = Map(
    "8atom_inc"     -> AtomicOperation.Increment,
    "10atomic_inc"  -> AtomicOperation.Increment,
    "10atomic_dec"  -> AtomicOperation.Decrement,
    "8atom_dec"     -> AtomicOperation.Decrement,
    "8atom_max"     -> AtomicOperation.Maximum,
    "10atomic_max"  -> AtomicOperation.Maximum,
    "8atom_min"     -> AtomicOperation.Minimum,
    "10atomic_min"  -> AtomicOperation.Minimum,
    "9atom_xchg"    -> AtomicOperation.Exchange,
    "11atomic_xchg" -> AtomicOperation.Exchange
  )

  private val ConvertDoubleName = """_Z[0-9]+convert_double(?:([ijlmf])|[0-9]+Dv[0-9]+_([ijlmf]))""".r

  private val SaturatingName = """llvm\.([su])(add|sub)\.sat\.(?:v[0-9]+)?i[0-9]+""".r

  private enum ConvertSource derives CanEqual {
    case Signed32
    case Unsigned32
    case Signed64
    case Unsigned64
    case Float32
  }

  private enum AtomicOperation derives CanEqual {
    case Increment
    case Decrement
    case Maximum
    case Minimum
    case Exchange
  }

  private enum Builtin derives CanEqual {
    case Dimensioned(label: String, select: (Invocation, Int) => Long)
    case Subgroup(label: String, select: Invocation => Long)
    case Minimum
    case TrailingZeros
    case Shuffle(label: String)
    case ConvertToBf16
    case ConvertFromBf16
    case ToStorage
    case GetFence
    case IsNaN
    case IsFpClass
    case Saturating(opcode: Int)
    case ChannelOrder
    case Atomic(operation: AtomicOperation, signed: Boolean)
    case ConvertDouble(source: ConvertSource)
    case Refused(message: NonEmpty[String])
    case Barrier(scope: Int)
    case Scan(scope: Int, label: String)
    case Broadcast(scope: Int)
  }

  private def builtin(name: String): Option[Builtin] =
    dimensioned.get(name).map((label, select) => Builtin.Dimensioned(label, select))
      .orElse(subgroup.get(name).map(Builtin.Subgroup(name, _)))
      .orElse(name match {
        case "_Z3minmm"                                                      => Some(Builtin.Minimum)
        case "_Z3ctzi"                                                       => Some(Builtin.TrailingZeros)
        case shuffle if shuffle.startsWith("_Z26intel_sub_group_shuffle_up") => Some(Builtin.Shuffle(shuffle))
        case "__devicelib_ConvertFToBF16INTEL"                               => Some(Builtin.ConvertToBf16)
        case "__devicelib_ConvertBF16ToFINTEL"                               => Some(Builtin.ConvertFromBf16)
        case "__to_global" | "__to_local" | "__to_private"                   => Some(Builtin.ToStorage)
        case "_Z9get_fencePU3AS4Kv"                                          => Some(Builtin.GetFence)
        case "_Z5isnanf"                                                     => Some(Builtin.IsNaN)
        case "llvm.is.fpclass.f32"                                           => Some(Builtin.IsFpClass)
        case SaturatingName(sign, operation)                                 =>
          Some(Builtin.Saturating((sign, operation) match {
            case ("s", "add") => OpenCL.SAddSat
            case ("u", "add") => OpenCL.UAddSat
            case ("s", _)     => OpenCL.SSubSat
            case _            => OpenCL.USubSat
          }))
        case order if order.startsWith("_Z23get_image_channel_order") => Some(Builtin.ChannelOrder)
        case ConvertDoubleName(single, vector)                        =>
          Some(Builtin.ConvertDouble(Option(single).orElse(Option(vector)).getOrElse("f") match {
            case "i" => ConvertSource.Signed32
            case "j" => ConvertSource.Unsigned32
            case "l" => ConvertSource.Signed64
            case "m" => ConvertSource.Unsigned64
            case _   => ConvertSource.Float32
          }))
        case AtomicName(operation, pointee, value) =>
          atomicOperations.get(operation).map { kind =>
            if ((pointee == "f" || value == "f") && kind != AtomicOperation.Exchange)
              Builtin.Refused("only the exchange atomic has a floating-point overload")
            else Builtin.Atomic(kind, signed = pointee == "i" || pointee == "l")
          }
        case "_Z7barrierj"                        => Some(Builtin.Barrier(Scope.Workgroup))
        case "_Z17sub_group_barrierj"             => Some(Builtin.Barrier(Scope.Subgroup))
        case "_Z29work_group_scan_exclusive_addi" =>
          Some(Builtin.Scan(Scope.Workgroup, "work_group_scan_exclusive_add"))
        case "_Z29work_group_scan_exclusive_addl" => Some(Builtin.Scan(Scope.Workgroup, "scan"))
        case "_Z28sub_group_scan_exclusive_addi"  => Some(Builtin.Scan(Scope.Subgroup, "scan"))
        case broadcast                            => broadcastScope(broadcast).map(Builtin.Broadcast(_))
      })

  private def fpClassMatches(bits: Long, classes: Long): Boolean = {
    val negative = (bits & 0x80000000L) != 0L
    val exponent = (bits >>> 23) & 0xffL
    val fraction = bits & 0x7fffffL
    val index    =
      if (exponent == 0xffL)
        if (fraction == 0L) { if (negative) 2 else 9 }
        else if ((fraction & 0x400000L) == 0L) 0
        else 1
      else if (exponent == 0L)
        if (fraction == 0L) { if (negative) 5 else 6 }
        else if (negative) 4
        else 7
      else if (negative) 3
      else 8
    ((classes >>> index) & 1L) != 0L
  }

  private[spirv] def openClChannelOrder(order: Int): Int = order + 0x10b0

  private def atomicUpdate(
      operation: AtomicOperation,
      previous: Long,
      operand: Long,
      width: Int in 1 ~ 64,
      signed: Boolean
  ): Long = {
    val bits                        = mask(width)
    val shift                       = 64 - width.raw
    def extended(value: Long): Long = (value << shift) >> shift
    operation match {
      case AtomicOperation.Increment => (previous + 1) & bits
      case AtomicOperation.Decrement => (previous - 1) & bits
      case AtomicOperation.Exchange  => operand & bits
      case AtomicOperation.Maximum   =>
        val keep = if (signed) extended(previous) >= extended(operand)
        else java.lang.Long.compareUnsigned(previous, operand) >= 0
        if (keep) previous & bits else operand & bits
      case AtomicOperation.Minimum =>
        val keep = if (signed) extended(previous) <= extended(operand)
        else java.lang.Long.compareUnsigned(previous, operand) <= 0
        if (keep) previous & bits else operand & bits
    }
  }

  def supplies(name: String): Boolean = builtin(name).isDefined

  def lower(site: Site, name: String, ids: ResultIds, arguments: Vec[Int]): Option[Op] = builtin(name).map { kind =>
    val program                              = site.program
    val resultType                           = ids.resultType
    val dest                                 = ids.dest
    def integerScalar: Option[Int in 1 ~ 64] = program.integerShape(resultType).collect { case (width, 1) => width }
    inline def scalarResult(label: String)(inline value: Invocation => Long): Op = integerScalar match {
      case None        => Fail(Fault.InvalidRequest(s"OpenCL $label result type %$resultType is not an integer scalar"))
      case Some(width) =>
        step((execution, _) =>
          Right(execution.values.updateScalar(dest, resultType, value(execution.invocation) & mask(width)))
        )
    }
    def pointerArgument(label: String, bytes: Int in 1 ~ 8)(convert: Long => Long): Op =
      if (arguments.size != 1)
        Fail(Fault.InvalidRequest(s"$label expects one pointer argument, received ${arguments.size}"))
      else
        step { (execution, memory) =>
          execution.values.get(arguments.head) match {
            case Some(VMValue.Address(_, pointer)) =>
              memory.readScalar(pointer, bytes).map(raw =>
                execution.values.updateScalar(dest, resultType, convert(raw))
              )
            case Some(_) => Left(Fault.InvalidRequest(s"$label argument is not a pointer"))
            case None    => Left(undefined(arguments.head))
          }
        }
    def scan(scope: Int, label: String): Op = Dynamic { (execution, _) =>
      execution.values.get(arguments.head) match {
        case Some(value @ VMValue.Bits(sourceType, lanes))
            if lanes.length == 1 && program.integerShape(sourceType).isDefined &&
              program.integerShape(sourceType) == program.integerShape(resultType) =>
          suspend(
            execution,
            CollectiveRequest(
              CollectiveKind.IntegerAdd,
              _,
              _,
              scope,
              CollectivePayload.Value(resultType, dest, value),
              2
            )
          )
        case Some(_) => Left(Fault.InvalidRequest(s"OpenCL $label requires matching integer scalar types"))
        case None    => Left(undefined(arguments.head))
      }
    }
    def atomic(operation: AtomicOperation, signed: Boolean): Op =
      program.numericShape(resultType) match {
        case Some((width, 1)) if width == 32 || width == 64 =>
          if (
            operation != AtomicOperation.Exchange && program.runtimeType(resultType).forall {
              case RuntimeType.Integer(_, _) => false
              case _                         => true
            }
          )
            Fail(Fault.InvalidRequest("OpenCL atomic builtin requires an integer result"))
          else
            step { (execution, memory) =>
              for {
                pointer <- address(execution.values, arguments.head)
                operand <- if (operation == AtomicOperation.Increment || operation == AtomicOperation.Decrement)
                  Right(0L)
                else scalar(execution.values, arguments(1))
                previous <- memory.atomicModifyScalar(
                  pointer,
                  (width / 8).unsafe[Int in 1 ~ 8],
                  dispatchLocal = VMMemory.storageClassOf(pointer.address) == StorageClass.Workgroup,
                  overwrites = operation == AtomicOperation.Exchange
                )(value =>
                  atomicUpdate(operation, value, operand, width, signed)
                )
              } yield execution.values.updateScalar(dest, resultType, previous & mask(width))
            }
        case _ => Fail(Fault.InvalidRequest("OpenCL atomic builtin requires a 32- or 64-bit scalar result"))
      }
    def convertDouble(source: ConvertSource): Op =
      program.floatingShape(resultType) match {
        case Some((64, lanes)) =>
          step { (execution, _) =>
            execution.values.get(arguments.head) match {
              case Some(VMValue.Bits(_, raw)) if raw.length == lanes =>
                val converted = raw.map { bits =>
                  val value = source match {
                    case ConvertSource.Signed32   => bits.toInt.toDouble
                    case ConvertSource.Unsigned32 => Integer.toUnsignedLong(bits.toInt).toDouble
                    case ConvertSource.Signed64   => bits.toDouble
                    case ConvertSource.Unsigned64 => java.lang.Double.parseDouble(java.lang.Long.toUnsignedString(bits))
                    case ConvertSource.Float32    => IEEE754.toDouble(bits & 0xffffffffL, 32)
                  }
                  java.lang.Double.doubleToRawLongBits(value)
                }
                if (lanes == 1) Right(execution.values.updateScalar(dest, resultType, converted(0)))
                else Right(execution.values.update(dest, VMValue.Bits(resultType, converted)))
              case Some(_) => Left(Fault.InvalidRequest("OpenCL convert_double source does not match the result lanes"))
              case None    => Left(undefined(arguments.head))
            }
          }
        case _ => Fail(Fault.InvalidRequest("OpenCL convert_double result is not a 64-bit float"))
      }
    kind match {
      case Builtin.Dimensioned(label, select) =>
        integerScalar match {
          case None => Fail(Fault.InvalidRequest(s"OpenCL $label result type %$resultType is not an integer scalar"))
          case Some(width) =>
            step { (execution, _) =>
              scalar(execution.values, arguments.head).flatMap { dimension =>
                if (dimension < 0L || dimension >= 3L)
                  Left(Fault.InvalidRequest(s"OpenCL $label dimension $dimension is invalid"))
                else
                  Right(execution.values.updateScalar(
                    dest,
                    resultType,
                    select(execution.invocation, dimension.toInt) & mask(width)
                  ))
              }
            }
        }
      case Builtin.Subgroup(label, select) => scalarResult(label)(select)
      case Builtin.Minimum                 => step { (execution, _) =>
          for {
            left  <- scalar(execution.values, arguments(0))
            right <- scalar(execution.values, arguments(1))
            width <-
              integerScalar.toRight(Fault.InvalidRequest("OpenCL min requires integer scalar arguments and result"))
          } yield execution.values.updateScalar(
            dest,
            resultType,
            Execute.minimum(left, right, signed = false) & mask(width)
          )
        }
      case Builtin.TrailingZeros =>
        val sourceWidth = program.integerShape(program.valueType(arguments.head)).collect { case (width, 1) => width }
        step { (execution, _) =>
          scalar(execution.values, arguments.head).flatMap { value =>
            (sourceWidth.filter(_ => program.scalarSlot(arguments.head)), integerScalar) match {
              case (Some(source), Some(width)) =>
                Right(execution.values.updateScalar(
                  dest,
                  resultType,
                  Execute.trailingZeros(value, source) & mask(width)
                ))
              case _ => Left(Fault.InvalidRequest("OpenCL ctz requires integer scalar arguments and result"))
            }
          }
        }
      case Builtin.Shuffle(label) =>
        if (arguments.size != 3) Fail(Fault.InvalidRequest(s"OpenCL $label expects current, next, and delta arguments"))
        else CollectiveOps.intelShift(
          ids,
          arguments(0),
          arguments(1),
          arguments(2),
          Collective.ShuffleDirection.Up,
          "OpenCL subgroup shuffle-up"
        )
      case Builtin.ConvertToBf16 =>
        pointerArgument("__devicelib_ConvertFToBF16INTEL", 4)(raw =>
          IEEE754.binary32ToBfloat16(Binary32.low(raw)).toLong
        )
      case Builtin.ConvertFromBf16 =>
        pointerArgument("__devicelib_ConvertBF16ToFINTEL", 2)(raw => (raw & 0xffffL) << 16)
      case Builtin.ToStorage => step { (execution, _) =>
          (execution.values.get(arguments.head), program.runtimeType(resultType)) match {
            case (Some(VMValue.Address(_, pointer)), Some(RuntimeType.Pointer(storageClass, pointee))) =>
              val address = if (VMMemory.storageClassOf(pointer.address) == storageClass) pointer.address else 0L
              Right(execution.values.update(
                dest,
                VMValue.Address(
                  resultType,
                  pointer.copy(address = address, pointee = pointee, storageClass = storageClass)
                )
              ))
            case (Some(VMValue.Address(_, _)), _) =>
              Left(Fault.InvalidRequest("OpenCL address-space cast result is not a pointer"))
            case (Some(_), _) => Left(Fault.InvalidRequest("OpenCL address-space cast source is not a pointer"))
            case (None, _)    => Left(undefined(arguments.head))
          }
        }
      case Builtin.GetFence => step { (execution, _) =>
          execution.values.get(arguments.head) match {
            case Some(VMValue.Address(_, pointer)) =>
              val flags = VMMemory.storageClassOf(pointer.address) match {
                case StorageClass.Workgroup      => 1L
                case StorageClass.CrossWorkgroup => 2L
                case _                           => 0L
              }
              Right(execution.values.updateScalar(dest, resultType, flags))
            case Some(_) => Left(Fault.InvalidRequest("OpenCL get_fence argument is not a pointer"))
            case None    => Left(undefined(arguments.head))
          }
        }
      case Builtin.IsNaN => step { (execution, _) =>
          execution.values.get(arguments.head) match {
            case Some(VMValue.Bits(sourceType, Array(raw))) =>
              (program.floatingShape(sourceType), program.integerShape(resultType)) match {
                case (Some((width, 1)), Some((resultWidth, 1))) =>
                  val nan = IEEE754.isNaN(raw & mask(width), width)
                  Right(execution.values.updateScalar(dest, resultType, (if (nan) 1L else 0L) & mask(resultWidth)))
                case (None, _) => Left(Fault.InvalidRequest("OpenCL isnan source is not a floating-point scalar"))
                case (_, None) => Left(Fault.InvalidRequest("OpenCL isnan result is not an integer scalar"))
                case _         => Left(Fault.InvalidRequest("OpenCL isnan requires scalar source and result types"))
              }
            case Some(_) => Left(Fault.InvalidRequest("OpenCL isnan source is not numeric"))
            case None    => Left(undefined(arguments.head))
          }
        }
      case Builtin.IsFpClass => step { (execution, _) =>
          (
            execution.values.get(arguments(0)),
            scalar(execution.values, arguments(1)),
            program.booleanLanes(resultType)
          ) match {
            case (Some(VMValue.Bits(sourceType, Array(raw))), Right(classes), Some(1))
                if program.floatingShape(sourceType).contains((32, 1)) =>
              Right(execution.values.updateScalar(
                dest,
                resultType,
                if (fpClassMatches(raw & 0xffffffffL, classes)) 1L else 0L
              ))
            case (None, _, _)        => Left(undefined(arguments(0)))
            case (_, Left(error), _) => Left(error)
            case _                   =>
              Left(Fault.InvalidRequest("llvm.is.fpclass.f32 requires a float scalar and a boolean scalar result"))
          }
        }
      case Builtin.Saturating(opcode) =>
        def shape(value: Int) = program.integerShape(program.valueType(value))
        program.integerShape(resultType) match {
          case Some((width, lanes)) if arguments.size == 2 && arguments.forall(shape(_).contains((width, lanes))) =>
            OpenCLSemantics.integerBinary(Execute, OpBuilder(site, name), opcode, width, width)(
              OperandIds(resultType, dest, arguments)
            )(Fail(Fault.Backend(s"$name has no semantics")))
          case _ => Fail(Fault.InvalidRequest(s"$name requires integer operands matching its result"))
        }
      case Builtin.ChannelOrder => Dynamic { (execution, _) =>
          ImageOps.channelQuery(execution, ids.resultType, ids.dest, arguments.head, "order")(channels =>
            openClChannelOrder(channels._1)
          )
        }
      case Builtin.Atomic(operation, signed) => atomic(operation, signed)
      case Builtin.Refused(message)          => Fail(Fault.Unsupported(message))
      case Builtin.ConvertDouble(source)     => convertDouble(source)
      case Builtin.Barrier(barrierScope)     => Dynamic { (execution, _) =>
          scalar(execution.values, arguments.head).flatMap { flags =>
            suspend(
              execution,
              CollectiveRequest(
                CollectiveKind.Barrier,
                _,
                _,
                barrierScope,
                CollectivePayload.Barrier(barrierScope, flags)
              )
            )
          }
        }
      case Builtin.Scan(scope, label) => scan(scope, label)
      case Builtin.Broadcast(scope)   => Dynamic { (execution, _) =>
          val values = execution.values
          (values.get(arguments(0)), scalar(values, arguments(1)), program.integerShape(resultType)) match {
            case (Some(value @ VMValue.Bits(sourceType, lanes)), Right(localId), Some((width, count)))
                if lanes.length == count && program.integerShape(sourceType).contains((width, count)) =>
              suspend(
                execution,
                CollectiveRequest(
                  CollectiveKind.Broadcast,
                  _,
                  _,
                  scope,
                  CollectivePayload.Value(resultType, dest, value),
                  selector = Vec(localId & mask(width))
                )
              )
            case (None, _, _)        => Left(undefined(arguments(0)))
            case (_, Left(error), _) => Left(error)
            case _                   =>
              Left(Fault.InvalidRequest("OpenCL broadcast requires matching integer scalar arguments and result"))
          }
        }
    }
  }
}
