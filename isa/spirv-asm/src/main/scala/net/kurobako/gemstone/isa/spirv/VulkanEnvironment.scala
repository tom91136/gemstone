package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.collection.*
import scala.collection.mutable

private[spirv] final class VulkanFacts private (
    val facts: ModuleFacts,
    val entryPoints: Vec[VulkanFacts.EntryPoint],
    val executionModes: Map[Int, Vec[VulkanFacts.ExecutionMode]],
    val variables: Vec[VulkanFacts.Variable],
    val functions: Map[Int, VulkanFacts.Function],
    val storageClassOperands: Vec[(Int, Long)]
) {
  val decorationGroups: Set[Int] =
    facts.instructions.collect { case Instruction.DecorationGroup(dest) => Operand.id(dest) }.toSet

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

  def entryPointStorageClasses(entry: VulkanFacts.EntryPoint): Vec[(Int, Long)] = {
    val reached             = reachedFunctions(entry.function)
    val reachedInstructions =
      reached.flatMap(id => functions.getOrElse(id, VulkanFacts.Function.empty).instructions).toSet
    val referenced = reached.flatMap(id => functions.getOrElse(id, VulkanFacts.Function.empty).referenced).toSet ++
      entry.interface
    val local  = storageClassOperands.filter((instruction, _) => reachedInstructions.contains(instruction))
    val global = variables.collect {
      case variable if referenced.contains(variable.id) => (variable.instruction, variable.storageClass)
    }
    (local ++ global).distinct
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

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def of(module: Module, facts: ModuleFacts): VulkanFacts = {
    val entryPoints     = Vec.newBuilder[EntryPoint]
    val executionModes  = Map.newBuilder[Int, Vec[ExecutionMode]]
    val variables       = Vec.newBuilder[Variable]
    val functions       = Map.newBuilder[Int, Function]
    val storageClasses  = Vec.newBuilder[(Int, Long)]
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
    }
    functionBodies.foreach { (id, instructions) =>
      functions += id -> Function(
        Vec.from(instructions),
        Vec.from(functionCalls.getOrElse(id, mutable.ArrayBuffer.empty)),
        Vec.from(functionIds.getOrElse(id, mutable.HashSet.empty))
      )
    }
    modes.foreach((entryPoint, rows) => executionModes += entryPoint -> Vec.from(rows))
    VulkanFacts(
      facts,
      entryPoints.result(),
      executionModes.result(),
      variables.result(),
      functions.result(),
      storageClasses.result()
    )
  }

  private def trailing(operand: Operand): Vec[Long] =
    Vec.from((1 until operand.words.length).map(index => operand.words(index).toUnsigned.toLong))
}
