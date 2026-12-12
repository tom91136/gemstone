package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.collection.*
import scala.collection.mutable

/** The capabilities a module declares, closed over the capabilities the grammar says they implicitly declare. */
private[spirv] final class CapabilitySet private (private val present: Array[Boolean]) {
  def contains(value: Int): Boolean = value >= 0 && value < present.length && present(value)

  /** Whether any of `values` is present. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def any(values: Vec[Int]): Boolean = {
    var index = 0
    var found = false
    while (index < values.length && !found) {
      found = contains(values(index))
      index += 1
    }
    found
  }
}

private[spirv] object CapabilitySet {
  private val capabilityEnumerants: Vec[OperandEnumerant] =
    Instruction.operandKinds.get(OperandKind.Capability).fold(Vec.empty[OperandEnumerant])(_.enumerants)

  private val maxValue: Int =
    capabilityEnumerants.foldLeft(0)((maximum, enumerant) => math.max(maximum, enumerant.value.toInt))

  /** Direct prerequisites by capability value, from the grammar's `Capability` kind. */
  private val prerequisites: Map[Int, Vec[Int]] =
    capabilityEnumerants.map(enumerant => enumerant.value.toInt -> enumerant.capabilities).toMap

  def of(declared: Iterable[Int]): CapabilitySet = {
    val present = Array.fill(maxValue + 1)(false)
    val pending = mutable.ArrayDeque.empty[Int]
    declared.foreach(pending.append(_))
    while (pending.nonEmpty) {
      val value = pending.removeLast()
      if (value >= 0 && value <= maxValue && !present(value)) {
        present(value) = true
        prerequisites.getOrElse(value, Vec.empty[Int]).foreach(pending.append(_))
      }
    }
    CapabilitySet(present)
  }
}

/** What the checks of one module consult, built once: its version, declared capabilities and extensions, the
  * instruction that defines each id, the ids declared by `OpTypeForwardPointer`, and the integer widths the decoder
  * needs to split operands.
  */
private[spirv] final class ModuleFacts private (
    val version: Int,
    val capabilities: CapabilitySet,
    val extensions: Set[String],
    val definitions: Array[Int],
    val forwardPointers: Map[Int, Int],
    val widths: Map[Word, Int],
    val instructions: Vec[Instruction],
    private val types: Array[SPIRVType],
    val scopes: Long,
    val memorySemanticsBits: Long,
    val memoryModel: Int,
    val addressingModel: Int
) {
  def hasAnyExtension(names: Vec[String]): Boolean = names.exists(extensions.contains)

  def hasExtension(name: String): Boolean = extensions.contains(name)

  def hasCapability(capability: Long): Boolean =
    capability >= 0 && capability <= Int.MaxValue && capabilities.contains(capability.toInt)

  def isDefined(id: Int): Boolean = id >= 0 && id < definitions.length && definitions(id) >= 0

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  def definition(id: Int): Instruction = {
    val at = if (id >= 0 && id < definitions.length) definitions(id) else -1
    if (at < 0) null else instructions(at)
  }

  def typeOf(id: Int): SPIRVType =
    if (id >= 0 && id < types.length) types(id) else SPIRVType.Unknown

  /** The number of ids the module header allows; a type reference chain can be no longer than this. */
  def idBound: Int = definitions.length

  def isType(id: Int): Boolean = typeOf(id) != SPIRVType.Unknown

  lazy val controlFlow: ControlFlowFacts = ControlFlowFacts.of(instructions, definitions.length)

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  lazy val callGraph: Map[Int, Vec[Int]] = {
    val graph  = mutable.HashMap.empty[Int, mutable.ArrayBuffer[Int]]
    var caller = -1
    var index  = 0
    while (index < instructions.length) {
      instructions(index) match {
        case Instruction.Function(_, dest, _, _)         => caller = Operand.id(dest)
        case Instruction.FunctionCall(_, _, function, _) =>
          if (caller >= 0) graph.getOrElseUpdate(caller, mutable.ArrayBuffer.empty) += Operand.id(function)
        case _ =>
      }
      index += 1
    }
    graph.map((id, callees) => id -> Vec.from(callees)).toMap
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def recursion(entry: Int): Option[Int] = {
    val onPath  = mutable.HashSet.empty[Int]
    val visited = mutable.HashSet.empty[Int]
    val stack   = mutable.ArrayDeque.empty[(Int, Int)]
    onPath += entry
    stack.append((entry, 0))
    var found = Option.empty[Int]
    while (stack.nonEmpty && found.isEmpty) {
      val (function, next) = stack.removeLast()
      val callees          = callGraph.getOrElse(function, Vec.empty[Int])
      if (next >= callees.length) {
        onPath -= function
        visited += function
      } else {
        stack.append((function, next + 1))
        val callee = callees(next)
        if (onPath.contains(callee)) found = Some(callee)
        else if (!visited.contains(callee)) {
          onPath += callee
          stack.append((callee, 0))
        }
      }
    }
    found
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  def constant(id: Int): Long = {
    val instruction = definition(id)
    if (instruction == null) ModuleFacts.NoConstant
    else
      instruction match {
        case Instruction.Constant(resultType, _, value) if isInteger32(resultType) => Operand.unsigned(value)
        case Instruction.ConstantNull(resultType, _) if isInteger32(resultType)    => 0L
        case _                                                                     => ModuleFacts.NoConstant
      }
  }

  def hasConstant(id: Int): Boolean = constant(id) != ModuleFacts.NoConstant

  private def isInteger32(typeOperand: Operand): Boolean = typeOf(Operand.id(typeOperand)) match {
    case SPIRVType.Integer(32, _) => true
    case _                        => false
  }
}

private[spirv] object ModuleFacts {

  val NoConstant: Long = Long.MinValue

  private lazy val scopes: Long = mask(
    Instruction.operandKinds.get(OperandKind.Scope).fold(Vec.empty[Long])(_.enumerants.map(_.value))
  )

  private lazy val memorySemanticsBits: Long =
    Instruction.operandKinds.get(OperandKind.MemorySemantics).fold(0L)(info =>
      ExtensionEnumerants.of(info).foldLeft(0L)(_ | _.value)
    )

  private def mask(values: IterableOnce[Long]): Long = values.iterator.foldLeft(0L) { (bits, value) =>
    require(value >= 0 && value < 64, s"enumerant value $value does not fit a 64-bit mask")
    bits | (1L << value)
  }

  def version(module: Module): Int = module.header.version.major * 256 + module.header.version.minor

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def of(module: Module): ModuleFacts = {
    val declaredCapabilities   = mutable.ArrayBuffer.empty[Int]
    val extensions             = mutable.HashSet.empty[String]
    val bound                  = module.header.bound.raw
    val size                   = if (bound > 0) bound else 0
    val definitions            = Array.fill(size)(-1)
    val forwardPointers        = mutable.HashMap.empty[Int, Int]
    var widths: Map[Word, Int] = Map.empty
    var memoryModel            = -1
    var addressingModel        = -1
    var index                  = 0
    while (index < module.instructions.length) {
      val instruction = module.instructions(index)
      instruction match {
        case Instruction.Capability(capability)          => declaredCapabilities += Operand.unsigned(capability).toInt
        case Instruction.Extension(name)                 => extensions += LiteralString.decode(name.words)
        case Instruction.MemoryModel(addressing, memory) =>
          addressingModel = Operand.unsigned(addressing).toInt
          memoryModel = Operand.unsigned(memory).toInt
        case _ =>
      }
      val operands = instruction.operands
      var position = 0
      while (position < operands.length) {
        val operand = operands(position)
        if (operand.kind == OperandKind.IdResult) {
          val id = Operand.id(operand)
          if (id >= 0 && id < size && definitions(id) < 0) definitions(id) = index
        }
        if (
          operand.kind.category == OperandKind.Category.Id && instruction.definition ==
            Instruction.Definition.TypeForwardPointer
        ) {
          val _ = forwardPointers.getOrElseUpdate(Operand.id(operand), index)
        }
        position += 1
      }
      widths = ISA.recordWidths(widths, instruction)
      index += 1
    }

    val types = new Array[SPIRVType](size)
    var id    = 0
    while (id < size) {
      types(id) = if (definitions(id) < 0) SPIRVType.Unknown else resolve(module.instructions(definitions(id)))
      id += 1
    }

    var lastType = 0
    index = 0
    while (index < module.instructions.length) {
      val instruction = module.instructions(index)
      instruction match {
        case Instruction.TypeStructContinuedINTEL(members) if lastType > 0 =>
          types(lastType) match {
            case SPIRVType.Struct(existing) =>
              types(lastType) = SPIRVType.Struct(existing ++ members.map(Operand.id))
            case _ =>
          }
        case _ =>
      }
      if (
        InstructionRequirements.all.get(instruction.definition.opcodeNumber.toInt).exists(_.grammarClass ==
          "Type-Declaration")
      ) {
        val result = resultId(instruction)
        if (result > 0) lastType = result
      }
      index += 1
    }

    ModuleFacts(
      version(module),
      CapabilitySet.of(declaredCapabilities),
      extensions.toSet,
      definitions,
      forwardPointers.toMap,
      widths,
      module.instructions,
      types,
      scopes,
      memorySemanticsBits,
      memoryModel,
      addressingModel
    )
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def resultId(instruction: Instruction): Int = {
    val operands = instruction.operands
    var index    = 0
    var result   = 0
    while (index < operands.length && result == 0) {
      val operand = operands(index)
      if (operand.kind == OperandKind.IdResult) result = Operand.id(operand)
      index += 1
    }
    result
  }

  private def resolve(instruction: Instruction): SPIRVType = instruction match {
    case Instruction.TypeVoid(_)                   => SPIRVType.Void
    case Instruction.TypeBool(_)                   => SPIRVType.Bool
    case Instruction.TypeInt(_, width, signedness) =>
      SPIRVType.Integer(Operand.unsigned(width), Operand.unsigned(signedness))
    case Instruction.TypeFloat(_, width, encoding) =>
      SPIRVType.Floating(Operand.unsigned(width), encoding.map(Operand.unsigned))
    case Instruction.TypeVector(_, component, count) =>
      SPIRVType.Vector(Operand.id(component), Operand.unsigned(count))
    case Instruction.TypeMatrix(_, column, count)     => SPIRVType.Matrix(Operand.id(column), Operand.unsigned(count))
    case Instruction.TypePointer(_, storage, pointee) =>
      SPIRVType.Pointer(Operand.unsigned(storage), Operand.id(pointee))
    case Instruction.TypeUntypedPointerKHR(_, storage) => SPIRVType.UntypedPointer(Operand.unsigned(storage))
    case Instruction.TypeArray(_, element, length)     => SPIRVType.Array(Operand.id(element), Operand.id(length))
    case Instruction.TypeRuntimeArray(_, element)      => SPIRVType.RuntimeArray(Operand.id(element))
    case Instruction.TypeStruct(_, members)            => SPIRVType.Struct(members.map(Operand.id))
    case Instruction.TypeImage(_, sampled, dim, depth, arrayed, ms, sampledFlag, format, _) =>
      SPIRVType.Image(
        Operand.id(sampled),
        Operand.unsigned(dim),
        Operand.unsigned(depth),
        Operand.unsigned(arrayed),
        Operand.unsigned(ms),
        Operand.unsigned(sampledFlag),
        Operand.unsigned(format)
      )
    case Instruction.TypeSampledImage(_, image)          => SPIRVType.SampledImage(Operand.id(image))
    case Instruction.TypeSampler(_)                      => SPIRVType.Sampler
    case Instruction.TypeFunction(_, result, parameters) =>
      SPIRVType.Function(Operand.id(result), parameters.map(Operand.id))
    case other =>
      val declares =
        InstructionRequirements.all.get(other.definition.opcodeNumber.toInt).exists(_.grammarClass ==
          "Type-Declaration")
      if (declares) SPIRVType.Opaque(other.definition.opcode.raw) else SPIRVType.Unknown
  }
}
