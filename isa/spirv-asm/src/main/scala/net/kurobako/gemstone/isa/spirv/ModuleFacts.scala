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
    Instruction.operandKinds.get(OperandKind.Capability).fold(Vec.empty[OperandEnumerant])(
      ExtensionEnumerants.of
    )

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

private[spirv] final class StructLayout(
    private val overlaps: Array[Boolean],
    private val duplicates: Array[Boolean],
    private val decided: Array[Boolean]
) {
  def overlapsMember(member: Int): Boolean = member >= 0 && member < overlaps.length && overlaps(member)

  def duplicatesOffset(member: Int): Boolean = member >= 0 && member < duplicates.length && duplicates(member)

  def memberDecided(member: Int): Boolean = member >= 0 && member < decided.length && decided(member)
}

private[spirv] object StructLayout {
  val Empty: StructLayout = StructLayout(Array.empty[Boolean], Array.empty[Boolean], Array.empty[Boolean])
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
    val addressingModel: Int,
    val decorations: DecorationIndex,
    private val explicitTypes: Array[Boolean],
    private val nestedBlockTypes: Array[Boolean],
    private val blockContainingTypes: Array[Boolean],
    private val unsafeType: Array[Boolean]
) {
  def hasAnyExtension(names: Vec[String]): Boolean = names.exists(extensions.contains)

  def hasExtension(name: String): Boolean = extensions.contains(name)

  def hasCapability(capability: Long): Boolean =
    capability >= 0 && capability <= Int.MaxValue && capabilities.contains(capability.toInt)

  def isDefined(id: Int): Boolean = id >= 0 && id < definitions.length && definitions(id) >= 0

  def isGlobalScope(id: Int): Boolean = {
    val at = if (id >= 0 && id < definitions.length) definitions(id) else -1
    at >= 0 && at < firstFunction
  }

  private lazy val firstFunction: Int = {
    val index = instructions.indexWhere {
      case Instruction.Function(_, _, _, _) => true
      case _                                => false
    }
    if (index < 0) instructions.length else index
  }

  lazy val entryPoints: Set[Int] =
    instructions.collect { case Instruction.EntryPoint(_, entryPoint, _, _) => Operand.id(entryPoint) }.toSet

  def isEntryPoint(id: Int): Boolean = entryPoints.contains(id)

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
  def isExplicit(id: Int): Boolean = id >= 0 && id < explicitTypes.length && explicitTypes(id)

  def isNestedBlock(id: Int): Boolean = id >= 0 && id < nestedBlockTypes.length && nestedBlockTypes(id)

  def containsBlock(id: Int): Boolean = id >= 0 && id < blockContainingTypes.length && blockContainingTypes(id)

  def memberOverlaps(structId: Int, member: Int): Boolean = layout(structId).overlapsMember(member)

  def duplicateOffset(structId: Int, member: Int): Boolean = layout(structId).duplicatesOffset(member)

  def memberLayoutDecided(structId: Int, member: Int): Boolean = layout(structId).memberDecided(member)

  private def layout(structId: Int): StructLayout =
    if (structId >= 0 && structId < structLayouts.length) structLayouts(structId) else StructLayout.Empty

  private lazy val structLayouts: Array[StructLayout] = {
    val computed = Array.fill(types.length)(StructLayout.Empty)
    types.indices.foreach { id =>
      types(id) match {
        case SPIRVType.Struct(members) => computed(id) = structLayout(id, members)
        case _                         =>
      }
    }
    computed
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def structLayout(structId: Int, members: Vec[Int]): StructLayout = {
    val count      = members.length
    val overlaps   = Array.fill(count)(false)
    val duplicates = Array.fill(count)(false)
    val decided    = Array.fill(count)(false)
    val starts     = Array.fill(count)(-1L)
    val ends       = Array.fill(count)(-1L)
    var member     = 0
    while (member < count) {
      starts(member) = memberOffset(structId, member)
      if (starts(member) >= 0) ends(member) = memberEnd(structId, member, members(member))
      member += 1
    }
    member = 0
    while (member < count) {
      if (starts(member) >= 0) {
        if (!memberStrideFits(structId, member, members(member))) overlaps(member) = true
        var earlier = 0
        var known   = ends(member) >= 0
        while (earlier < member) {
          if (starts(earlier) == starts(member)) duplicates(member) = true
          else if (
            ends(member) >= 0 && ends(earlier) >= 0 && starts(member) < ends(earlier) &&
            starts(earlier) < ends(member)
          ) overlaps(member) = true
          if (starts(earlier) < 0 || ends(earlier) < 0) known = false
          earlier += 1
        }
        decided(member) = known
      }
      member += 1
    }
    StructLayout(overlaps, duplicates, decided)
  }

  private def memberEnd(structId: Int, member: Int, memberTypeId: Int): Long = {
    val offset = memberOffset(structId, member)
    if (offset < 0) -1L
    else {
      val extent = memberExtent(structId, member, memberTypeId)
      if (extent == Long.MaxValue) Long.MaxValue
      else if (extent < 0) -1L
      else add(offset, extent)
    }
  }

  private def memberExtent(structId: Int, member: Int, typeId: Int): Long =
    if (typeId < 0 || typeId >= types.length || unsafeType(typeId)) -1L
    else
      types(typeId) match {
        case SPIRVType.RuntimeArray(_)        => Long.MaxValue
        case SPIRVType.Array(element, length) =>
          val count       = constantValue(length)
          val elementSize = memberExtent(structId, member, element)
          val stride      = arrayStride(typeId)
          if (count < 0 || elementSize < 0) -1L
          else if (elementSize == Long.MaxValue) Long.MaxValue
          else if (stride >= 0) if (count > 1) add(multiply(stride, count - 1), elementSize) else elementSize
          else multiply(elementSize, count)
        case SPIRVType.Matrix(column, count) =>
          val columnSize = typeSize(column)
          val stride     = decorations.memberParameter(structId, member, Decoration.MatrixStride)
          if (columnSize < 0) -1L
          else if (stride >= 0) {
            if (decorations.hasMember(structId, member, Decoration.ColMajor))
              add(multiply(count - 1, stride), columnSize)
            else if (decorations.hasMember(structId, member, Decoration.RowMajor))
              types(column) match {
                case SPIRVType.Vector(component, rows) =>
                  val componentSize = typeSize(component)
                  if (componentSize < 0) -1L
                  else add(multiply(rows - 1, stride), multiply(count, componentSize))
                case _ => -1L
              }
            else multiply(columnSize, count)
          } else multiply(columnSize, count)
        case _ => typeSize(typeId)
      }

  private val typeSizes: Array[Long] = Array.fill(types.length)(-2L)

  private def typeSize(id: Int): Long =
    if (id < 0 || id >= types.length || unsafeType(id)) -1L
    else if (typeSizes(id) != -2L) typeSizes(id)
    else {
      val size = computeTypeSize(id)
      typeSizes(id) = size
      size
    }

  private def computeTypeSize(id: Int): Long =
    types(id) match {
      case SPIRVType.Integer(width, _) if width > 0 && width  % 8 == 0 => width / 8
      case SPIRVType.Floating(width, _) if width > 0 && width % 8 == 0 => width / 8
      case SPIRVType.Vector(component, count) =>
        val size = typeSize(component)
        if (size < 0) -1L else multiply(size, count)
      case SPIRVType.Matrix(column, count) =>
        val size = typeSize(column)
        if (size < 0) -1L else multiply(size, count)
      case SPIRVType.Array(element, length) =>
        val count       = constantValue(length)
        val elementSize = typeSize(element)
        if (count < 0 || elementSize < 0) -1L
        else {
          val stride = arrayStride(id)
          if (stride >= 0 && count > 1) add(multiply(stride, count - 1), elementSize)
          else multiply(elementSize, count)
        }
      case SPIRVType.Struct(members) =>
        (0 until members.length).foldLeft(0L) { (total, member) =>
          val end = memberEnd(id, member, members(member))
          if (total < 0 || end < 0) -1L else math.max(total, end)
        }
      case _ => -1L
    }

  private def constantValue(id: Int): Long = definition(id) match {
    case Instruction.Constant(_, _, value)     => literal(value)
    case Instruction.SpecConstant(_, _, value) => literal(value)
    case _                                     => -1L
  }

  private def memberOffset(structId: Int, member: Int): Long = {
    val direct = decorations.memberParameter(structId, member, Decoration.Offset)
    if (direct >= 0) direct
    else {
      val named = decorations.memberParameter(structId, member, Decoration.OffsetIdEXT)
      if (named < 0) -1L else constantValue(named.toInt)
    }
  }

  private def arrayStride(typeId: Int): Long = {
    val direct = decorations.parameter(typeId, Decoration.ArrayStride)
    if (direct >= 0) direct
    else {
      val named = decorations.parameter(typeId, Decoration.ArrayStrideIdEXT)
      if (named < 0) -1L else constantValue(named.toInt)
    }
  }

  private def literal(value: Operand): Long = {
    val words = value.words
    if (words.length > 1) words(0).toUnsigned.toLong | (words(1).toUnsigned.toLong << 32)
    else words(0).toUnsigned.toLong
  }

  private def memberStrideFits(structId: Int, member: Int, memberTypeId: Int): Boolean =
    arrayStrideFits(structId, member, memberTypeId) && matrixStrideFits(structId, member, memberTypeId)

  private def arrayStrideFits(structId: Int, member: Int, typeId: Int): Boolean =
    if (typeId < 0 || typeId >= types.length || unsafeType(typeId)) true
    else
      types(typeId) match {
        case SPIRVType.Array(element, _) =>
          elementStrideFits(structId, member, typeId, element) && arrayStrideFits(structId, member, element)
        case SPIRVType.RuntimeArray(element) => elementStrideFits(structId, member, typeId, element)
        case _                               => true
      }

  private def elementStrideFits(structId: Int, member: Int, typeId: Int, elementTypeId: Int): Boolean = {
    val stride      = arrayStride(typeId)
    val elementSize = memberExtent(structId, member, elementTypeId)
    stride <= 0 || elementSize < 0 || elementSize == Long.MaxValue || stride >= elementSize
  }

  private def matrixStrideFits(structId: Int, member: Int, memberTypeId: Int): Boolean =
    basicType(memberTypeId) match {
      case SPIRVType.Matrix(column, count) =>
        val stride = decorations.memberParameter(structId, member, Decoration.MatrixStride)
        val needed =
          if (decorations.hasMember(structId, member, Decoration.ColMajor)) typeSize(column)
          else if (decorations.hasMember(structId, member, Decoration.RowMajor))
            types(column) match {
              case SPIRVType.Vector(component, _) =>
                val componentSize = typeSize(component)
                if (componentSize < 0) -1L else multiply(componentSize, count)
              case _ => -1L
            }
          else -1L
        stride <= 0 || needed < 0 || stride >= needed
      case _ => true
    }

  def isMatrixMember(memberTypeId: Int): Boolean = basicType(memberTypeId) match {
    case SPIRVType.Matrix(_, _) => true
    case _                      => false
  }

  private def basicType(id: Int): SPIRVType =
    if (id < 0 || id >= types.length || unsafeType(id)) SPIRVType.Unknown
    else
      types(id) match {
        case SPIRVType.Array(element, _)     => basicType(element)
        case SPIRVType.RuntimeArray(element) => basicType(element)
        case other                           => other
      }

  private def add(left: Long, right: Long): Long =
    if (left < 0 || right < 0) -1L
    else if (left > Long.MaxValue - right) Long.MaxValue
    else left + right

  private def multiply(left: Long, right: Long): Long =
    if (left < 0 || right < 0) -1L
    else if (left == 0 || right == 0) 0L
    else if (left > Long.MaxValue / right) Long.MaxValue
    else left * right
}

private[spirv] object ModuleFacts {

  val NoConstant: Long = Long.MinValue

  private val explicitLayoutStorageClasses: Set[Long] = Set(
    StorageClass.Uniform.toLong,
    StorageClass.PushConstant.toLong,
    StorageClass.StorageBuffer.toLong,
    StorageClass.PhysicalStorageBuffer.toLong
  )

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

    val decorations     = DecorationIndex.of(module.instructions, size)
    val unsafe          = unsafeTypes(types)
    val explicit        = explicitTypes(types, module.instructions, unsafe)
    val nestedBlock     = nestedBlockTypes(types, decorations, unsafe)
    val blockContaining = blockContainingTypes(types, decorations, unsafe)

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
      addressingModel,
      decorations,
      explicit,
      nestedBlock,
      blockContaining,
      unsafe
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

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def unsafeTypes(types: Array[SPIRVType]): Array[Boolean] = {
    val size   = types.length
    val state  = Array.fill(size)(0)
    val unsafe = Array.fill(size)(false)
    val stack  = Array.fill(size)(0)
    val next   = Array.fill(size)(0)
    var root   = 0
    while (root < size) {
      if (state(root) == 0) {
        stack(0) = root
        next(root) = 0
        state(root) = 1
        var top = 1
        while (top > 0) {
          val node = stack(top - 1)
          val tpe  = types(node)
          if (next(node) >= childCount(tpe)) {
            if (reachesUnsafe(tpe, unsafe, size)) unsafe(node) = true
            state(node) = 2
            top -= 1
          } else {
            val child = childAt(tpe, next(node))
            next(node) += 1
            if (child >= 0 && child < size) {
              if (state(child) == 1) {
                var index   = top - 1
                var marking = true
                while (index >= 0 && marking) {
                  unsafe(stack(index)) = true
                  if (stack(index) == child) marking = false
                  index -= 1
                }
              } else if (state(child) == 0) {
                state(child) = 1
                next(child) = 0
                stack(top) = child
                top += 1
              }
            }
          }
        }
      }
      root += 1
    }
    unsafe
  }

  private def childCount(tpe: SPIRVType): Int = tpe match {
    case SPIRVType.Struct(members) => members.length
    case SPIRVType.Array(_, _)     => 1
    case SPIRVType.RuntimeArray(_) => 1
    case SPIRVType.Matrix(_, _)    => 1
    case SPIRVType.Vector(_, _)    => 1
    case _                         => 0
  }

  private def childAt(tpe: SPIRVType, index: Int): Int = tpe match {
    case SPIRVType.Struct(members)       => if (index < members.length) members(index) else -1
    case SPIRVType.Array(element, _)     => if (index == 0) element else -1
    case SPIRVType.RuntimeArray(element) => if (index == 0) element else -1
    case SPIRVType.Matrix(column, _)     => if (index == 0) column else -1
    case SPIRVType.Vector(component, _)  => if (index == 0) component else -1
    case _                               => -1
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def reachesUnsafe(tpe: SPIRVType, unsafe: Array[Boolean], size: Int): Boolean = {
    var index = 0
    var found = false
    val count = childCount(tpe)
    while (index < count) {
      val child = childAt(tpe, index)
      if (child >= 0 && child < size && unsafe(child)) found = true
      index += 1
    }
    found
  }

  private def explicitTypes(
      types: Array[SPIRVType],
      instructions: Vec[Instruction],
      unsafe: Array[Boolean]
  ): Array[Boolean] = {
    val explicit            = Array.fill(types.length)(false)
    def mark(id: Int): Unit =
      if (id >= 0 && id < types.length && !unsafe(id) && !explicit(id)) {
        explicit(id) = true
        types(id) match {
          case SPIRVType.Struct(members)       => members.foreach(mark)
          case SPIRVType.Array(element, _)     => mark(element)
          case SPIRVType.RuntimeArray(element) => mark(element)
          case SPIRVType.Matrix(column, _)     => mark(column)
          case _                               => ()
        }
      }
    instructions.foreach {
      case Instruction.Variable(resultType, _, storageClass, _)
          if explicitLayoutStorageClasses(Operand.unsigned(storageClass)) =>
        val typeId = Operand.id(resultType)
        if (typeId >= 0 && typeId < types.length) {
          types(typeId) match {
            case SPIRVType.Pointer(_, pointee) => mark(pointee)
            case _                             => ()
          }
        }
      case _ =>
    }
    explicit
  }

  private def nestedBlockTypes(
      types: Array[SPIRVType],
      decorations: DecorationIndex,
      unsafe: Array[Boolean]
  ): Array[Boolean] = {
    val nested              = Array.fill(types.length)(false)
    val walked              = Array.fill(types.length)(false)
    def mark(id: Int): Unit =
      if (id >= 0 && id < types.length && !unsafe(id) && !walked(id)) {
        walked(id) = true
        types(id) match {
          case SPIRVType.Struct(members) =>
            if (decorations.has(id, Decoration.Block) || decorations.has(id, Decoration.BufferBlock)) nested(id) = true
            members.foreach(mark)
          case SPIRVType.Array(element, _)     => mark(element)
          case SPIRVType.RuntimeArray(element) => mark(element)
          case _                               => ()
        }
      }
    types.indices.foreach { id =>
      if (decorations.has(id, Decoration.Block) || decorations.has(id, Decoration.BufferBlock)) {
        types(id) match {
          case SPIRVType.Struct(members) => members.foreach(mark)
          case _                         => ()
        }
      }
    }
    nested
  }

  private def blockContainingTypes(
      types: Array[SPIRVType],
      decorations: DecorationIndex,
      unsafe: Array[Boolean]
  ): Array[Boolean] = {
    val containing              = Array.fill(types.length)(false)
    val state                   = Array.fill(types.length)(0)
    def visit(id: Int): Boolean =
      if (id < 0 || id >= types.length || unsafe(id)) false
      else if (state(id) == 2) containing(id)
      else if (state(id) == 1) false
      else {
        state(id) = 1
        val found = types(id) match {
          case SPIRVType.Struct(members) =>
            decorations.has(id, Decoration.Block) || decorations.has(id, Decoration.BufferBlock) ||
            members.exists(visit)
          case SPIRVType.Array(element, _)     => visit(element)
          case SPIRVType.RuntimeArray(element) => visit(element)
          case _                               => false
        }
        containing(id) = found
        state(id) = 2
        found
      }
    types.indices.foreach { id =>
      val _ = visit(id)
    }
    containing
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
        other.definition.opcode.raw.startsWith("OpType") ||
          InstructionRequirements.all.get(other.definition.opcodeNumber.toInt).exists(_.grammarClass ==
            "Type-Declaration")
      if (declares) SPIRVType.Opaque(other.definition.opcode.raw) else SPIRVType.Unknown
  }
}
