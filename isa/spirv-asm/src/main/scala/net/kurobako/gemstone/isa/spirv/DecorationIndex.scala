package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.collection.*
import scala.collection.mutable

private[spirv] final case class AppliedDecoration(member: Int, decoration: Long, parameters: Vec[Long])

private[spirv] final class DecorationIndex private (private val byId: Array[Vec[AppliedDecoration]]) {
  private val none = Vec.empty[AppliedDecoration]

  def of(id: Int): Vec[AppliedDecoration] = if (id >= 0 && id < byId.length) byId(id) else none

  def has(id: Int, decoration: Long): Boolean = exists(of(id), -1, decoration)

  def hasMember(typeId: Int, member: Int, decoration: Long): Boolean = exists(of(typeId), member, decoration)

  def parameter(id: Int, decoration: Long): Long = parameterOf(of(id), -1, decoration)

  def memberParameter(typeId: Int, member: Int, decoration: Long): Long = parameterOf(of(typeId), member, decoration)

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def exists(applied: Vec[AppliedDecoration], member: Int, decoration: Long): Boolean = {
    var index = 0
    var found = false
    while (index < applied.length && !found) {
      val entry = applied(index)
      found = entry.member == member && entry.decoration == decoration
      index += 1
    }
    found
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def parameterOf(applied: Vec[AppliedDecoration], member: Int, decoration: Long): Long = {
    var index  = 0
    var result = -1L
    while (index < applied.length && result < 0) {
      val entry = applied(index)
      if (entry.member == member && entry.decoration == decoration && entry.parameters.length > 0)
        result = entry.parameters(0)
      index += 1
    }
    result
  }
}

private[spirv] object DecorationIndex {

  def of(instructions: Vec[Instruction], bound: Int): DecorationIndex = {
    val size  = if (bound > 0) bound else 0
    val lists = Array.fill(size)(mutable.ArrayBuffer.empty[AppliedDecoration])

    def parameters(decoration: Operand): Vec[Long] = {
      val words = decoration.words
      Vec.tabulate(math.max(0, words.length - 1))(index => words(index + 1).toUnsigned.toLong)
    }

    def add(target: Int, member: Int, decoration: Operand): Unit =
      if (target >= 0 && target < size)
        lists(target) += AppliedDecoration(member, Operand.unsigned(decoration), parameters(decoration))

    instructions.foreach {
      case Instruction.Decorate(target, decoration)                  => add(Operand.id(target), -1, decoration)
      case Instruction.DecorateId(target, decoration)                => add(Operand.id(target), -1, decoration)
      case Instruction.DecorateString(target, decoration)            => add(Operand.id(target), -1, decoration)
      case Instruction.MemberDecorate(structure, member, decoration) =>
        add(Operand.id(structure), Operand.unsigned(member).toInt, decoration)
      case Instruction.MemberDecorateIdEXT(structure, member, decoration) =>
        add(Operand.id(structure), Operand.unsigned(member).toInt, decoration)
      case Instruction.MemberDecorateString(structure, member, decoration) =>
        add(Operand.id(structure), Operand.unsigned(member).toInt, decoration)
      case _ =>
    }

    instructions.foreach {
      case Instruction.GroupDecorate(group, targets) =>
        val groupId     = Operand.id(group)
        val decorations = if (groupId >= 0 && groupId < size) lists(groupId).toVector else Vector.empty
        targets.foreach { target =>
          val id = Operand.id(target)
          if (id >= 0 && id < size) lists(id) ++= decorations
        }
      case Instruction.GroupMemberDecorate(group, targets) =>
        val groupId     = Operand.id(group)
        val decorations = if (groupId >= 0 && groupId < size) lists(groupId).toVector else Vector.empty
        targets.foreach { pair =>
          val words = pair.words
          if (words.length >= 2) {
            val target = words(0).raw
            val member = words(1).toUnsigned.toInt
            if (target >= 0 && target < size)
              lists(target) ++= decorations.map(applied => applied.copy(member = member))
          }
        }
      case _ =>
    }

    DecorationIndex(Array.tabulate(size)(id => Vec.from(lists(id))))
  }
}
