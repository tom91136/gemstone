package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.graphics.VulkanDevice
import scala.annotation.tailrec
import scala.collection.mutable

private[spirv] final class VulkanFacts private (
    val facts: ModuleFacts,
    val entryPoints: Vec[VulkanFacts.EntryPoint],
    val executionModes: Map[Int, Vec[VulkanFacts.ExecutionMode]],
    val variables: Vec[VulkanFacts.Variable],
    val functions: Map[Int, VulkanFacts.Function],
    val storageClassOperands: Vec[(Int, Long)],
    val scopes: Vec[VulkanFacts.ScopeUse],
    val semantics: Vec[VulkanFacts.SemanticsUse],
    val device: Option[VulkanDevice]
) {
  val decorationGroups: Set[Int] =
    facts.instructions.collect { case Instruction.DecorationGroup(dest) => Operand.id(dest) }.toSet

  /** Every decoration applied to an id that is not a decoration group: the instruction defining the id, the id, the
    * decoration and its parameters.
    */
  lazy val decorationRows: Vec[(Int, Int, Long, Vec[Long])] =
    decorationApplications.collect {
      case application if !decorationGroups.contains(application.target) =>
        (facts.definitions(application.target), application.target, application.decoration, application.parameters)
    }

  def hasDecoration(id: Int, decoration: Long): Boolean = facts.decorations.has(id, decoration)

  def typeOf(id: Int): SPIRVType = facts.typeOf(id)

  def pointeeType(variable: VulkanFacts.Variable): Int = typeOf(variable.resultType) match {
    case SPIRVType.Pointer(_, pointee) => pointee
    case _                             => -1
  }

  def dataType(variable: VulkanFacts.Variable): Int = variable.dataType.getOrElse(pointeeType(variable))

  def variable(id: Int): Option[VulkanFacts.Variable] = variables.find(_.id == id)

  def entryPointModes(entryPoint: Int): Vec[VulkanFacts.ExecutionMode] =
    executionModes.getOrElse(entryPoint, Vec.empty)

  def reachedFunctions(function: Int): Set[Int] = {
    val reached = mutable.HashSet.empty[Int]
    val pending = mutable.ArrayDeque(function)
    while (pending.nonEmpty) {
      val next = pending.removeLast()
      if (reached.add(next)) functions.get(next).foreach(_.callees.foreach(pending.append(_)))
    }
    reached.toSet
  }

  /** The instructions an entry point reaches through its call graph, and the ids those functions reference, with its
    * interface.
    */
  def reachedOperands(entry: VulkanFacts.EntryPoint): (Set[Int], Set[Int]) = {
    val reached             = reachedFunctions(entry.function)
    val reachedInstructions =
      reached.flatMap(id => functions.getOrElse(id, VulkanFacts.Function.empty).instructions).toSet
    val referenced = reached.flatMap(id => functions.getOrElse(id, VulkanFacts.Function.empty).referenced).toSet ++
      entry.interface
    (reachedInstructions, referenced)
  }

  def entryPointStorageClasses(entry: VulkanFacts.EntryPoint): Vec[(Int, Long)] = {
    val (reachedInstructions, referenced) = reachedOperands(entry)
    val local  = storageClassOperands.filter((instruction, _) => reachedInstructions.contains(instruction))
    val global = variables.collect {
      case variable if referenced.contains(variable.id) => (variable.instruction, variable.storageClass)
    }
    (local ++ global).distinct
  }

  def constant(id: Int): Option[Long] = {
    val value = facts.constant(id)
    if (value == ModuleFacts.NoConstant) None else Some(value)
  }

  def constantValue(operand: Operand): Option[Long] = VulkanFacts.constantValue(facts, operand)

  def decorationParameters(target: Int, decoration: Long): Option[Long] = {
    val value = facts.decorations.parameter(target, decoration)
    if (value < 0) None else Some(value)
  }

  def memberDecorationValue(structure: Int, member: Int, decoration: Long): Option[Long] = {
    val value = facts.decorations.memberParameter(structure, member, decoration)
    if (value < 0) None else Some(value)
  }

  def hasMemberDecoration(structure: Int, member: Int, decoration: Long): Boolean =
    facts.decorations.hasMember(structure, member, decoration)

  lazy val decorationApplications: Vec[VulkanFacts.DecorationApplication] =
    Vec.from((0 until facts.idBound).flatMap(id =>
      facts.decorations.of(id).map(applied =>
        VulkanFacts.DecorationApplication(id, applied.member, applied.decoration, applied.parameters)
      )
    ))

  def entryPointInstructions(entry: VulkanFacts.EntryPoint): Set[Int] =
    reachedFunctions(entry.function).flatMap(id => functions.getOrElse(id, VulkanFacts.Function.empty).instructions)

  def peelArrays(typeId: Int): Int = {
    def step(current: Int): Int = typeOf(current) match {
      case SPIRVType.Array(element, _)     => element
      case SPIRVType.RuntimeArray(element) => element
      case _                               => current
    }
    Iterator
      .iterate(typeId)(step)
      .take(facts.idBound + 1)
      .sliding(2)
      .collectFirst { case Seq(first, second) if first == second => first }
      .getOrElse(typeId)
  }

  private def children(tpe: SPIRVType): List[Int] = tpe match {
    case SPIRVType.Vector(component, _)  => component :: Nil
    case SPIRVType.Matrix(column, _)     => column :: Nil
    case SPIRVType.Array(element, _)     => element :: Nil
    case SPIRVType.RuntimeArray(element) => element :: Nil
    case SPIRVType.Struct(members)       => members.toList
    case SPIRVType.Pointer(_, pointee)   => pointee :: Nil
    case SPIRVType.SampledImage(image)   => image :: Nil
    case _                               => Nil
  }

  def typeContains(typeId: Int, predicate: Int => Boolean): Boolean = {
    val visited = mutable.HashSet.empty[Int]
    @tailrec
    def visit(pending: List[Int]): Boolean = pending match {
      case Nil        => false
      case id :: rest =>
        if (id < 0 || !visited.add(id)) visit(rest)
        else if (predicate(id)) true
        else visit(children(typeOf(id)) ::: rest)
    }
    visit(List(typeId))
  }

  def pointerBase(id: Int): Int = {
    @tailrec
    def trace(current: Int, steps: Int): Int =
      if (steps >= facts.idBound) current
      else
        Option(facts.definition(current)) match {
          case None                                                   => current
          case Some(Instruction.Variable(_, dest, _, _))              => Operand.id(dest)
          case Some(Instruction.UntypedVariableKHR(_, dest, _, _, _)) => Operand.id(dest)
          case Some(other)                                            =>
            other.operands.collectFirst {
              case operand
                  if operand.kind.category == OperandKind.Category.Id && typeOf(Operand.id(operand)).isPointer =>
                Operand.id(operand)
            } match {
              case Some(next) => trace(next, steps + 1)
              case None       => current
            }
        }
    trace(id, 0)
  }

  def typeSize(typeId: Int): Long = typeSize(typeId, 0)

  private val typeSizes = mutable.HashMap.empty[Int, Long]

  private def typeSize(typeId: Int, depth: Int): Long =
    if (depth > 64) -1L
    else
      typeSizes.getOrElseUpdate(
        typeId,
        typeOf(typeId) match {
          case SPIRVType.Bool                     => 4L
          case SPIRVType.Integer(width, _)        => if (width > 0 && width % 8 == 0) width / 8 else -1L
          case SPIRVType.Floating(width, _)       => if (width > 0 && width % 8 == 0) width / 8 else -1L
          case SPIRVType.Vector(component, count) =>
            val element = typeSize(component, depth + 1)
            if (element < 0) -1L else element * count
          case SPIRVType.Matrix(column, count) =>
            val element = typeSize(column, depth + 1)
            if (element < 0) -1L else element * count
          case SPIRVType.Array(element, lengthId) =>
            (constant(lengthId), typeSize(element, depth + 1)) match {
              case (Some(length), size) if size >= 0 => size * length
              case _                                 => -1L
            }
          case SPIRVType.Struct(members) =>
            members.foldLeft(0L) { (total, member) =>
              if (total < 0) -1L
              else {
                val size = typeSize(member, depth + 1)
                if (size < 0) -1L else total + size
              }
            }
          case SPIRVType.Pointer(_, _) => 8L
          case _                       => -1L
        }
      )

  lazy val outputInterfaceVariables: Vec[VulkanFacts.Variable] = {
    val ids = mutable.HashSet.empty[Int]
    entryPoints.foreach(_.interface.foreach(ids += _))
    variables.filter(variable => ids.contains(variable.id) && variable.storageClass == StorageClass.Output.toLong)
  }

  lazy val outputInterfaceTypes: Set[Int] = {
    val visited = mutable.HashSet.empty[Int]
    val pending = mutable.ArrayDeque.empty[Int]
    outputInterfaceVariables.foreach(variable => pending.append(dataType(variable)))
    while (pending.nonEmpty) {
      val id = pending.removeLast()
      if (id >= 0 && visited.add(id)) children(typeOf(id)).foreach(pending.append)
    }
    visited.toSet
  }

  def locationSpan(typeId: Int): Long = locationSpan(typeId, 0)

  private val locationSpans          = mutable.HashMap.empty[Int, Long]
  private val interfaceLocationLimit = 256L

  private def locationSpan(typeId: Int, depth: Int): Long =
    if (depth > 64) -1L
    else
      locationSpans.getOrElseUpdate(
        typeId,
        typeOf(typeId) match {
          case SPIRVType.Bool | SPIRVType.Integer(_, _) | SPIRVType.Floating(_, _) => 1L
          case SPIRVType.Vector(component, count)                                  =>
            val wide = typeOf(component) match {
              case SPIRVType.Integer(64, _) | SPIRVType.Floating(64, _) => true
              case _                                                    => false
            }
            if (wide && count > 2) 2L else 1L
          case SPIRVType.Matrix(column, count) =>
            val span = locationSpan(column, depth + 1)
            if (span < 0) -1L else boundedProduct(span, count)
          case SPIRVType.Array(element, lengthId) =>
            constant(lengthId) match {
              case Some(length) =>
                val span = locationSpan(element, depth + 1)
                if (span < 0 || length < 0) -1L else boundedProduct(span, length)
              case None => -1L
            }
          case SPIRVType.Struct(members) =>
            members.foldLeft(0L) { (total, member) =>
              if (total < 0) -1L
              else {
                val span = locationSpan(member, depth + 1)
                if (span < 0) -1L else math.min(total + span, interfaceLocationLimit + 1)
              }
            }
          case _ => -1L
        }
      )

  private def boundedProduct(span: Long, count: Long): Long =
    if (span == 0 || count == 0) 0L
    else if (count > interfaceLocationLimit / span) interfaceLocationLimit + 1
    else span * count

  /** The Location decorations of a variable and its structure members, with the number of locations each consumes. */
  def locationSpans(variable: VulkanFacts.Variable): Vec[(Long, Long)] = {
    val raw  = dataType(variable)
    val data =
      if (hasDecoration(variable.id, Decoration.PerVertexKHR))
        typeOf(raw) match {
          case SPIRVType.Array(element, _)     => element
          case SPIRVType.RuntimeArray(element) => element
          case _                               => raw
        }
      else raw
    decorationParameters(variable.id, Decoration.Location) match {
      case Some(location) => Vec((location, locationSpan(data)))
      case None           =>
        val structure = peelArrays(data)
        typeOf(structure) match {
          case SPIRVType.Struct(members) =>
            Vec.from(members.indices.flatMap(index =>
              memberDecorationValue(structure, index, Decoration.Location).map(location =>
                (location, locationSpan(members(index)))
              )
            ))
          case _ => Vec.empty[(Long, Long)]
        }
    }
  }

  def interfaceSlots(variable: VulkanFacts.Variable, executionModel: Long): Vec[(Long, Long)] = {
    val slots     = mutable.ArrayBuffer.empty[(Long, Long)]
    val raw       = dataType(variable)
    val perVertex =
      hasDecoration(variable.id, Decoration.PerVertexKHR) ||
        (variable.storageClass == StorageClass.Input.toLong &&
          (executionModel == ExecutionModel.TessellationControl.toLong ||
            executionModel == ExecutionModel.Geometry.toLong)) ||
        (variable.storageClass == StorageClass.Output.toLong &&
          (executionModel == ExecutionModel.TessellationControl.toLong ||
            executionModel == ExecutionModel.MeshEXT.toLong ||
            executionModel == ExecutionModel.MeshNV.toLong))
    val data =
      if (perVertex)
        typeOf(raw) match {
          case SPIRVType.Array(element, _)     => element
          case SPIRVType.RuntimeArray(element) => element
          case _                               => raw
        }
      else raw
    val span = locationSpan(data)
    if (span < 0 || span > interfaceLocationLimit) Vec.empty[(Long, Long)]
    else {
      decorationParameters(variable.id, Decoration.Location) match {
        case Some(location) =>
          val component = decorationParameters(variable.id, Decoration.Component).getOrElse(0L)
          addSlots(data, location, component, slots, facts.idBound)
        case None =>
          val structure = peelArrays(data)
          typeOf(structure) match {
            case SPIRVType.Struct(members) =>
              members.indices.foreach { index =>
                memberDecorationValue(structure, index, Decoration.Location).foreach { location =>
                  val component = memberDecorationValue(structure, index, Decoration.Component).getOrElse(0L)
                  addSlots(members(index), location, component, slots, facts.idBound)
                }
              }
            case _ =>
          }
      }
      Vec.from(slots)
    }
  }

  private def addSlots(
      typeId: Int,
      location: Long,
      component: Long,
      out: mutable.ArrayBuffer[(Long, Long)],
      budget: Int
  ): Unit = {
    def widthOf(id: Int): Long = typeOf(id) match {
      case SPIRVType.Integer(value, _)  => value
      case SPIRVType.Floating(value, _) => value
      case _                            => 32L
    }
    val locations = locationSpan(typeId)
    if (
      budget > 0 && location >= 0 && component >= 0 && component < 4 &&
      locations > 0 && locations <= interfaceLocationLimit
    )
      typeOf(typeId) match {
        case SPIRVType.Bool | SPIRVType.Integer(_, _) | SPIRVType.Floating(_, _) =>
          consecutive(location, component, if (widthOf(typeId) == 64) 2 else 1, out)
        case SPIRVType.Vector(element, count) =>
          consecutive(location, component, count * (if (widthOf(element) == 64) 2 else 1), out)
        case SPIRVType.Matrix(column, count) =>
          val span = locationSpan(column)
          (0L until count).foreach(index => addSlots(column, location + index * span, 0L, out, budget - 1))
        case SPIRVType.Array(element, lengthId) =>
          constant(lengthId).foreach { length =>
            val span = locationSpan(element)
            (0L until length).foreach(index => addSlots(element, location + index * span, component, out, budget - 1))
          }
        case SPIRVType.Struct(members) =>
          val _ = members.foldLeft(location) { (current, member) =>
            addSlots(member, current, 0L, out, budget - 1)
            current + math.max(locationSpan(member), 0L)
          }
        case _ =>
      }
  }

  private def consecutive(
      location: Long,
      component: Long,
      count: Long,
      out: mutable.ArrayBuffer[(Long, Long)]
  ): Unit = (0L until math.min(count, interfaceLocationLimit * 4)).foreach { index =>
    val position = location * 4 + component + index
    out += ((position / 4, position % 4))
  }

  def decorationsInTypeGraph(variable: VulkanFacts.Variable): Vec[VulkanFacts.TypeDecoration] = {
    val builder = Vec.newBuilder[VulkanFacts.TypeDecoration]
    decorationsOf(variable.id, member = false).foreach(decoration => builder += decoration.copy(target = variable.id))
    val visited                  = mutable.HashSet.empty[Int]
    def visit(typeId: Int): Unit =
      if (typeId >= 0 && visited.add(typeId)) {
        decorationsOf(typeId, member = true).foreach(builder += _)
        typeOf(typeId) match {
          case SPIRVType.Struct(members)       => members.foreach(visit)
          case SPIRVType.Array(element, _)     => visit(element)
          case SPIRVType.RuntimeArray(element) => visit(element)
          case _                               =>
        }
      }
    visit(dataType(variable))
    builder.result()
  }

  def builtInsInTypeGraph(variable: VulkanFacts.Variable): Vec[Long] =
    decorationsInTypeGraph(variable).flatMap { decoration =>
      if (decoration.decoration == Decoration.BuiltIn.toLong) decoration.parameters.take(1)
      else Vec.empty[Long]
    }

  private def decorationsOf(id: Int, member: Boolean): Vec[VulkanFacts.TypeDecoration] = {
    val instruction = if (id >= 0 && id < facts.definitions.length) facts.definitions(id) else -1
    facts.decorations.of(id).collect {
      case applied if (applied.member >= 0) == member =>
        VulkanFacts.TypeDecoration(instruction, applied.decoration, applied.parameters, id)
    }
  }
}

private[spirv] object VulkanFacts {
  final case class EntryPoint(instruction: Int, executionModel: Long, function: Int, interface: Vec[Int])
      derives CanEqual
  final case class ExecutionMode(instruction: Int, entryPoint: Int, mode: Long, parameters: Vec[Long]) derives CanEqual
  final case class TypeDecoration(instruction: Int, decoration: Long, parameters: Vec[Long], target: Int)
      derives CanEqual
  final case class DecorationApplication(target: Int, member: Int, decoration: Long, parameters: Vec[Long])
      derives CanEqual
  final case class Variable(
      instruction: Int,
      id: Int,
      resultType: Int,
      storageClass: Long,
      dataType: Option[Int],
      initializer: Option[Int]
  ) derives CanEqual
  final case class Function(instructions: Vec[Int], callees: Vec[Int], referenced: Vec[Int]) derives CanEqual
  object Function {
    val empty: Function = Function(Vec.empty, Vec.empty, Vec.empty)
  }

  enum ScopeRole derives CanEqual {
    case Execution, Memory, Clock, Group, Other

    def covers(actual: ScopeRole): Boolean = this match {
      case Execution => actual == Execution || actual == Group
      case other     => actual == other
    }
  }

  final case class ScopeUse(instruction: Int, role: ScopeRole, value: Long) derives CanEqual

  final case class SemanticsUse(instruction: Int, value: Long) derives CanEqual

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def of(module: Module, facts: ModuleFacts, device: Option[VulkanDevice]): VulkanFacts = {
    val entryPoints     = Vec.newBuilder[EntryPoint]
    val executionModes  = Map.newBuilder[Int, Vec[ExecutionMode]]
    val variables       = Vec.newBuilder[Variable]
    val functions       = Map.newBuilder[Int, Function]
    val storageClasses  = Vec.newBuilder[(Int, Long)]
    val scopeUses       = Vec.newBuilder[(Int, ScopeRole, Operand)]
    val semanticsUses   = Vec.newBuilder[(Int, Operand)]
    val modes           = mutable.HashMap.empty[Int, mutable.ArrayBuffer[ExecutionMode]]
    val functionBodies  = mutable.HashMap.empty[Int, mutable.ArrayBuffer[Int]]
    val functionCalls   = mutable.HashMap.empty[Int, mutable.ArrayBuffer[Int]]
    val functionIds     = mutable.HashMap.empty[Int, mutable.HashSet[Int]]
    var currentFunction = 0

    module.instructions.zipWithIndex.foreach { (instruction, index) =>
      instruction match {
        case Instruction.Function(_, dest, _, _) =>
          currentFunction = Operand.id(dest)
          val _ = functionBodies.getOrElseUpdate(currentFunction, mutable.ArrayBuffer.empty)
        case Instruction.FunctionEnd() =>
          currentFunction = 0
        case Instruction.FunctionCall(_, _, function, _) =>
          functionCalls.getOrElseUpdate(currentFunction, mutable.ArrayBuffer.empty) += Operand.id(function)
        case Instruction.EntryPoint(model, function, _, interface) =>
          entryPoints += EntryPoint(index, Operand.unsigned(model), Operand.id(function), interface.map(Operand.id))
        case Instruction.ExecutionMode(entryPoint, mode) =>
          modes.getOrElseUpdate(Operand.id(entryPoint), mutable.ArrayBuffer.empty) +=
            ExecutionMode(index, Operand.id(entryPoint), Operand.unsigned(mode), trailing(mode))
        case Instruction.ExecutionModeId(entryPoint, mode) =>
          modes.getOrElseUpdate(Operand.id(entryPoint), mutable.ArrayBuffer.empty) +=
            ExecutionMode(index, Operand.id(entryPoint), Operand.unsigned(mode), Vec.empty)
        case Instruction.Variable(resultType, dest, storageClass, initializer) =>
          variables += Variable(
            index,
            Operand.id(dest),
            Operand.id(resultType),
            Operand.unsigned(storageClass),
            None,
            initializer.map(Operand.id)
          )
        case Instruction.UntypedVariableKHR(resultType, dest, storageClass, dataType, initializer) =>
          variables += Variable(
            index,
            Operand.id(dest),
            Operand.id(resultType),
            Operand.unsigned(storageClass),
            dataType.map(Operand.id),
            initializer.map(Operand.id)
          )
        case _ =>
      }
      if (currentFunction != 0) {
        functionBodies.getOrElseUpdate(currentFunction, mutable.ArrayBuffer.empty) += index
        val ids = functionIds.getOrElseUpdate(currentFunction, mutable.HashSet.empty)
        instruction.operands.foreach { operand =>
          if (operand.kind.category == OperandKind.Category.Id && operand.kind != OperandKind.IdResult) ids +=
            Operand.id(operand)
        }
      }
      instruction.operands.foreach { operand =>
        if (operand.kind == OperandKind.StorageClass) storageClasses += ((index, Operand.unsigned(operand)))
      }
      val scopeRoles = scopesOf(instruction)
      var role       = 0
      instruction.operands.foreach { operand =>
        if (operand.kind == OperandKind.IdScope || operand.kind == OperandKind.Scope) {
          scopeUses += ((index, if (role < scopeRoles.length) scopeRoles(role) else ScopeRole.Other, operand))
          role += 1
        }
        if (operand.kind == OperandKind.IdMemorySemantics || operand.kind == OperandKind.MemorySemantics)
          semanticsUses += ((index, operand))
      }
    }
    functionBodies.foreach { (id, instructions) =>
      functions += id -> Function(
        Vec.from(instructions),
        Vec.from(functionCalls.getOrElse(id, mutable.ArrayBuffer.empty)),
        Vec.from(functionIds.getOrElse(id, mutable.HashSet.empty))
      )
    }
    modes.foreach((entryPoint, rows) => executionModes += entryPoint -> Vec.from(rows))
    def resolved(operand: Operand): Long = constantValue(facts, operand).getOrElse(-1L)
    val scopes                           = scopeUses.result().map { (instruction, role, operand) =>
      ScopeUse(instruction, role, resolved(operand))
    }
    val semantics = semanticsUses.result().map { (instruction, operand) =>
      SemanticsUse(instruction, resolved(operand))
    }
    VulkanFacts(
      facts,
      entryPoints.result(),
      executionModes.result(),
      variables.result(),
      functions.result(),
      storageClasses.result(),
      scopes,
      semantics,
      device
    )
  }

  private def constantValue(facts: ModuleFacts, operand: Operand): Option[Long] =
    if (operand.kind.category == OperandKind.Category.Id) {
      val value = facts.constant(Operand.id(operand))
      if (value == ModuleFacts.NoConstant) None else Some(value)
    } else if (operand.words.length == 1) Some(Operand.unsigned(operand))
    else None

  private def scopesOf(instruction: Instruction): Vec[ScopeRole] = {
    val count =
      instruction.operands.count(operand => operand.kind == OperandKind.IdScope || operand.kind == OperandKind.Scope)
    if (count == 0) Vec.empty[ScopeRole]
    else {
      val name = instruction.definition.opcode.raw
      if (name.startsWith("OpControlBarrier"))
        if (count == 1) Vec(ScopeRole.Execution)
        else Vec(ScopeRole.Execution, ScopeRole.Memory)
      else if (
        name.startsWith("OpAtomic") || name.startsWith("OpMemoryBarrier") || name.startsWith("OpMemoryNamedBarrier")
      )
        Vec.from(Vector.fill(count)(ScopeRole.Memory))
      else if (name.startsWith("OpGroup")) Vec.from(Vector.fill(count)(ScopeRole.Group))
      else if (name == "OpReadClockKHR") Vec.from(Vector.fill(count)(ScopeRole.Clock))
      else Vec.from(Vector.fill(count)(ScopeRole.Other))
    }
  }

  private def trailing(operand: Operand): Vec[Long] =
    Vec.from((1 until operand.words.length).map(index => operand.words(index).toUnsigned.toLong))
}
