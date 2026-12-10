package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.collection.*
import scala.collection.mutable

private[spirv] final class FunctionFlow private[spirv] (
    val function: Int,
    val functionEnd: Int,
    val firstBlock: Int,
    val blockCount: Int,
    private val idom: Array[Int],
    private val reachable: Array[Boolean],
    private val postIdom: Array[Int],
    private val structIdom: Array[Int],
    private val structPostIdom: Array[Int],
    private val structReachable: Array[Boolean],
    val backEdgeFrom: Array[Int],
    val backEdgeTo: Array[Int]
) {
  def isReachable(block: Int): Boolean = block >= 0 && block < blockCount && reachable(block)

  def isStructurallyReachable(block: Int): Boolean =
    block >= 0 && block < blockCount && structReachable(block)

  def dominates(dominator: Int, block: Int): Boolean =
    FunctionFlow.climb(idom, blockCount, dominator, block)

  def postDominates(postdominator: Int, block: Int): Boolean =
    FunctionFlow.climb(postIdom, blockCount, postdominator, block)

  def structurallyDominates(dominator: Int, block: Int): Boolean =
    FunctionFlow.climb(structIdom, blockCount, dominator, block)

  def structurallyPostDominates(postdominator: Int, block: Int): Boolean =
    FunctionFlow.climb(structPostIdom, blockCount, postdominator, block)

  def immediateDominator(block: Int): Int =
    if (block >= 0 && block < blockCount) idom(block) else -1

  def structuralParent(block: Int): Int =
    if (block >= 0 && block < blockCount) structIdom(block) else -1

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def backEdgeCount(header: Int): Int = {
    var count = 0
    var index = 0
    while (index < backEdgeTo.length) {
      if (backEdgeTo(index) == header) count += 1
      index += 1
    }
    count
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def backEdgeBlock(header: Int): Int = {
    var block = -1
    var index = 0
    while (block < 0 && index < backEdgeTo.length) {
      if (backEdgeTo(index) == header) block = backEdgeFrom(index)
      index += 1
    }
    block
  }
}

private[spirv] object FunctionFlow {

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private[spirv] def climb(idoms: Array[Int], pseudo: Int, dominator: Int, block: Int): Boolean = {
    var current = block
    var found   = false
    var done    = block < 0 || block >= pseudo || dominator < 0 || dominator >= pseudo
    while (!done && !found)
      if (current == dominator) found = true
      else if (current == pseudo || idoms(current) < 0 || idoms(current) == current) done = true
      else current = idoms(current)
    found
  }
}

private[spirv] final class ControlFlowFacts private[spirv] (
    val functions: Array[FunctionFlow],
    val functionOf: Array[Int],
    val blockOf: Array[Int],
    val blockFunction: Array[Int],
    val blockId: Array[Int],
    val blockLabel: Array[Int],
    val blockEnd: Array[Int],
    val blockTerminator: Array[Int],
    val blockMergeInstruction: Array[Int],
    val blockMerge: Array[Int],
    val blockContinue: Array[Int],
    private val blockOfId: Array[Int],
    private val successorOffsets: Array[Int],
    private val successors: Array[Int],
    private val predecessorOffsets: Array[Int],
    private val predecessors: Array[Int]
) {
  def functionCount: Int = functions.length

  def blockOfLabel(id: Int): Int = if (id >= 0 && id < blockOfId.length) blockOfId(id) else -1

  def successorCount(block: Int): Int = successorOffsets(block + 1) - successorOffsets(block)

  def successor(block: Int, index: Int): Int = successors(successorOffsets(block) + index)

  def predecessorCount(block: Int): Int = predecessorOffsets(block + 1) - predecessorOffsets(block)

  def predecessor(block: Int, index: Int): Int = predecessors(predecessorOffsets(block) + index)

}

private[spirv] object ControlFlowFacts {

  private val terminators: Set[Int] = Set(
    Instruction.Definition.Branch.opcodeNumber.toInt,
    Instruction.Definition.BranchConditional.opcodeNumber.toInt,
    Instruction.Definition.Switch.opcodeNumber.toInt,
    Instruction.Definition.Return.opcodeNumber.toInt,
    Instruction.Definition.ReturnValue.opcodeNumber.toInt,
    Instruction.Definition.Kill.opcodeNumber.toInt,
    Instruction.Definition.Unreachable.opcodeNumber.toInt,
    Instruction.Definition.TerminateInvocation.opcodeNumber.toInt,
    Instruction.Definition.AbortKHR.opcodeNumber.toInt,
    Instruction.Definition.EmitMeshTasksEXT.opcodeNumber.toInt,
    Instruction.Definition.IgnoreIntersectionKHR.opcodeNumber.toInt,
    Instruction.Definition.TerminateRayKHR.opcodeNumber.toInt,
    Instruction.Definition.IgnoreIntersectionNV.opcodeNumber.toInt,
    Instruction.Definition.TerminateRayNV.opcodeNumber.toInt
  )

  def isTerminator(opcode: Int): Boolean = terminators.contains(opcode)

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def of(instructions: Vec[Instruction], bound: Int): ControlFlowFacts = {
    val size       = if (bound > 0) bound else 0
    val functionOf = Array.fill(instructions.length)(-1)
    val blockOf    = Array.fill(instructions.length)(-1)
    val blockOfId  = Array.fill(size)(-1)

    val blockFunction         = mutable.ArrayBuffer.empty[Int]
    val blockId               = mutable.ArrayBuffer.empty[Int]
    val blockLabel            = mutable.ArrayBuffer.empty[Int]
    val blockEnd              = mutable.ArrayBuffer.empty[Int]
    val blockTerminator       = mutable.ArrayBuffer.empty[Int]
    val blockMergeInstruction = mutable.ArrayBuffer.empty[Int]
    val functionStart         = mutable.ArrayBuffer.empty[Int]
    val functionEnd           = mutable.ArrayBuffer.empty[Int]
    val functionFirstBlock    = mutable.ArrayBuffer.empty[Int]
    val functionBlocks        = mutable.ArrayBuffer.empty[Int]

    var index      = 0
    var function   = -1
    var block      = -1
    var open       = false
    var inFunction = false
    while (index < instructions.length) {
      val instruction = instructions(index)
      instruction match {
        case Instruction.Function(_, _, _, _) =>
          function += 1
          inFunction = true
          functionStart += index
          functionEnd += -1
          functionFirstBlock += -1
          functionBlocks += 0
          block = -1
          open = false
          functionOf(index) = function
        case Instruction.FunctionEnd() =>
          if (inFunction && function >= 0) {
            functionEnd(function) = index
            functionOf(index) = function
          }
          inFunction = false
          block = -1
          open = false
        case Instruction.Label(result) =>
          block = blockFunction.length
          blockFunction += (if (inFunction) function else -1)
          if (inFunction) {
            if (functionBlocks(function) == 0) functionFirstBlock(function) = block
            functionBlocks(function) += 1
          }
          blockId += Operand.id(result)
          blockLabel += index
          blockEnd += index
          blockTerminator += -1
          blockMergeInstruction += -1
          if (Operand.id(result) >= 0 && Operand.id(result) < size) blockOfId(Operand.id(result)) = block
          blockOf(index) = block
          functionOf(index) = if (inFunction) function else -1
          open = true
        case _ =>
          if (inFunction) functionOf(index) = function
          if (open && block >= 0) {
            blockOf(index) = block
            blockEnd(block) = index
            if (isTerminator(instruction.opcodeNumber.toInt)) {
              blockTerminator(block) = index
              open = false
            }
          }
      }
      index += 1
    }

    val blockFunctionArray   = blockFunction.toArray
    val blockIdArray         = blockId.toArray
    val blockLabelArray      = blockLabel.toArray
    val blockEndArray        = blockEnd.toArray
    val blockTerminatorArray = blockTerminator.toArray
    val blockMergeArray      = Array.fill(blockFunctionArray.length)(-1)
    val blockContinueArray   = Array.fill(blockFunctionArray.length)(-1)
    val blockMergeInstArray  = blockMergeInstruction.toArray
    val blockTotal           = blockFunctionArray.length

    var b = 0
    while (b < blockTotal) {
      var at  = blockLabelArray(b) + 1
      val end = blockEndArray(b)
      while (at <= end && blockMergeInstArray(b) < 0) {
        instructions(at) match {
          case Instruction.LoopMerge(merge, continue, _) =>
            blockMergeInstArray(b) = at
            blockMergeArray(b) = resolveId(Operand.id(merge), b, blockOfId, blockFunctionArray)
            blockContinueArray(b) = resolveId(Operand.id(continue), b, blockOfId, blockFunctionArray)
          case Instruction.SelectionMerge(merge, _) =>
            blockMergeInstArray(b) = at
            blockMergeArray(b) = resolveId(Operand.id(merge), b, blockOfId, blockFunctionArray)
          case _ =>
        }
        at += 1
      }
      b += 1
    }

    val successorCounts = new Array[Int](blockTotal)
    b = 0
    while (b < blockTotal) {
      val terminator = blockTerminatorArray(b)
      if (terminator >= 0) foreachTarget(instructions(terminator)) { target =>
        if (resolveId(target, b, blockOfId, blockFunctionArray) >= 0) successorCounts(b) += 1
      }
      b += 1
    }
    val successorOffsets = compress(successorCounts)
    val successors       = new Array[Int](successorOffsets(blockTotal))
    b = 0
    while (b < blockTotal) {
      val terminator = blockTerminatorArray(b)
      var cursor     = successorOffsets(b)
      if (terminator >= 0) foreachTarget(instructions(terminator)) { target =>
        val resolved = resolveId(target, b, blockOfId, blockFunctionArray)
        if (resolved >= 0) {
          successors(cursor) = resolved
          cursor += 1
        }
      }
      b += 1
    }

    val predecessorCounts = new Array[Int](blockTotal)
    var edge              = 0
    while (edge < successors.length) {
      predecessorCounts(successors(edge)) += 1
      edge += 1
    }
    val predecessorOffsets = compress(predecessorCounts)
    val predecessors       = new Array[Int](predecessorOffsets(blockTotal))
    val predecessorCursor  = predecessorOffsets.clone()
    b = 0
    while (b < blockTotal) {
      var e = successorOffsets(b)
      while (e < successorOffsets(b + 1)) {
        val target = successors(e)
        predecessors(predecessorCursor(target)) = b
        predecessorCursor(target) += 1
        e += 1
      }
      b += 1
    }

    val structuralCounts = new Array[Int](blockTotal)
    b = 0
    while (b < blockTotal) {
      val terminator = blockTerminatorArray(b)
      var count      = 0
      if (terminator >= 0) foreachTarget(instructions(terminator)) { target =>
        if (resolveId(target, b, blockOfId, blockFunctionArray) >= 0) count += 1
      }
      if (blockMergeArray(b) >= 0) count += 1
      if (blockContinueArray(b) >= 0) count += 1
      structuralCounts(b) = count
      b += 1
    }
    val structuralSuccessorOffsets = compress(structuralCounts)
    val structuralSuccessors       = new Array[Int](structuralSuccessorOffsets(blockTotal))
    b = 0
    while (b < blockTotal) {
      val terminator = blockTerminatorArray(b)
      var cursor     = structuralSuccessorOffsets(b)
      if (terminator >= 0) foreachTarget(instructions(terminator)) { target =>
        val resolved = resolveId(target, b, blockOfId, blockFunctionArray)
        if (resolved >= 0) {
          structuralSuccessors(cursor) = resolved
          cursor += 1
        }
      }
      if (blockMergeArray(b) >= 0) {
        structuralSuccessors(cursor) = blockMergeArray(b)
        cursor += 1
      }
      if (blockContinueArray(b) >= 0) {
        structuralSuccessors(cursor) = blockContinueArray(b)
        cursor += 1
      }
      b += 1
    }
    val structuralPredecessorCounts = new Array[Int](blockTotal)
    edge = 0
    while (edge < structuralSuccessors.length) {
      structuralPredecessorCounts(structuralSuccessors(edge)) += 1
      edge += 1
    }
    val structuralPredecessorOffsets = compress(structuralPredecessorCounts)
    val structuralPredecessors       = new Array[Int](structuralPredecessorOffsets(blockTotal))
    val structuralCursor             = structuralPredecessorOffsets.clone()
    b = 0
    while (b < blockTotal) {
      var e = structuralSuccessorOffsets(b)
      while (e < structuralSuccessorOffsets(b + 1)) {
        val target = structuralSuccessors(e)
        structuralPredecessors(structuralCursor(target)) = b
        structuralCursor(target) += 1
        e += 1
      }
      b += 1
    }

    val functions     = new Array[FunctionFlow](functionStart.length)
    var functionIndex = 0
    while (functionIndex < functionStart.length) {
      val firstBlock    = math.max(functionFirstBlock(functionIndex), 0)
      val count         = functionBlocks(functionIndex)
      val forwardRoots  = if (count > 0) Array(0) else Array.emptyIntArray
      val backwardRoots =
        roots(count, firstBlock, predecessorOffsets, predecessors, successorOffsets)
      val structuralBackwardRoots =
        roots(count, firstBlock, structuralPredecessorOffsets, structuralPredecessors, structuralSuccessorOffsets)
      val forward = dominators(
        count,
        firstBlock,
        successorOffsets,
        successors,
        predecessorOffsets,
        predecessors,
        forwardRoots
      )
      val backward = dominators(
        count,
        firstBlock,
        predecessorOffsets,
        predecessors,
        successorOffsets,
        successors,
        backwardRoots
      )
      val structuralForward = dominators(
        count,
        firstBlock,
        structuralSuccessorOffsets,
        structuralSuccessors,
        structuralPredecessorOffsets,
        structuralPredecessors,
        forwardRoots
      )
      val structuralBackward = dominators(
        count,
        firstBlock,
        structuralPredecessorOffsets,
        structuralPredecessors,
        structuralSuccessorOffsets,
        structuralSuccessors,
        structuralBackwardRoots
      )
      val backEdgeFacts = backEdges(
        count,
        firstBlock,
        structuralSuccessorOffsets,
        structuralSuccessors,
        successorOffsets,
        successors
      )
      functions(functionIndex) = new FunctionFlow(
        functionStart(functionIndex),
        functionEnd(functionIndex),
        firstBlock,
        count,
        forward.idom,
        reachableFrom(0, count, firstBlock, successorOffsets, successors),
        backward.idom,
        structuralForward.idom,
        structuralBackward.idom,
        backEdgeFacts.reachable,
        backEdgeFacts.from,
        backEdgeFacts.to
      )
      functionIndex += 1
    }

    new ControlFlowFacts(
      functions,
      functionOf,
      blockOf,
      blockFunctionArray,
      blockIdArray,
      blockLabelArray,
      blockEndArray,
      blockTerminatorArray,
      blockMergeInstArray,
      blockMergeArray,
      blockContinueArray,
      blockOfId,
      successorOffsets,
      successors,
      predecessorOffsets,
      predecessors
    )
  }

  private final case class Dominators(idom: Array[Int])

  private final case class BackEdges(from: Array[Int], to: Array[Int], reachable: Array[Boolean])

  private def resolveId(id: Int, block: Int, blockOfId: Array[Int], blockFunction: Array[Int]): Int = {
    val resolved = if (id >= 0 && id < blockOfId.length) blockOfId(id) else -1
    if (resolved >= 0 && block >= 0 && blockFunction(resolved) == blockFunction(block)) resolved else -1
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private[spirv] def foreachTarget(instruction: Instruction)(emit: Int => Unit): Unit = instruction match {
    case Instruction.Branch(target)                               => emit(Operand.id(target))
    case Instruction.BranchConditional(_, whenTrue, whenFalse, _) =>
      emit(Operand.id(whenTrue))
      emit(Operand.id(whenFalse))
    case Instruction.Switch(_, default, targets) =>
      emit(Operand.id(default))
      var index = 0
      while (index < targets.length) {
        emit(targets(index).words.last.raw)
        index += 1
      }
    case _ =>
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def compress(counts: Array[Int]): Array[Int] = {
    val offsets = new Array[Int](counts.length + 1)
    var sum     = 0
    var index   = 0
    while (index < counts.length) {
      offsets(index) = sum
      sum += counts(index)
      index += 1
    }
    offsets(counts.length) = sum
    offsets
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def traverse(root: Int, visited: Array[Boolean], base: Int, offsets: Array[Int], edges: Array[Int]): Unit = {
    val stack = mutable.ArrayDeque.empty[Int]
    stack.append(root)
    visited(root) = true
    while (stack.nonEmpty) {
      val node = stack.removeLast()
      var edge = offsets(base + node)
      while (edge < offsets(base + node + 1)) {
        val child = edges(edge) - base
        if (!visited(child)) {
          visited(child) = true
          stack.append(child)
        }
        edge += 1
      }
    }
  }

  private def reachableFrom(
      root: Int,
      count: Int,
      base: Int,
      offsets: Array[Int],
      edges: Array[Int]
  ): Array[Boolean] = {
    val visited = Array.fill(count)(false)
    if (count > 0 && root >= 0 && root < count) traverse(root, visited, base, offsets, edges)
    visited
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def roots(
      count: Int,
      base: Int,
      successorOffsets: Array[Int],
      successors: Array[Int],
      predecessorOffsets: Array[Int]
  ): Array[Int] = {
    val visited = Array.fill(count)(false)
    val result  = mutable.ArrayBuffer.empty[Int]
    var block   = 0
    while (block < count) {
      if (!visited(block) && predecessorOffsets(base + block) == predecessorOffsets(base + block + 1)) {
        result += block
        traverse(block, visited, base, successorOffsets, successors)
      }
      block += 1
    }
    block = 0
    while (block < count) {
      if (!visited(block)) {
        result += block
        traverse(block, visited, base, successorOffsets, successors)
      }
      block += 1
    }
    result.toArray
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def intersect(idom: Array[Int], order: Array[Int], a: Int, b: Int): Int = {
    var x = a
    var y = b
    while (x != y) {
      while (order(x) > order(y)) x = idom(x)
      while (order(y) > order(x)) y = idom(y)
    }
    x
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def dominators(
      count: Int,
      base: Int,
      successorOffsets: Array[Int],
      successors: Array[Int],
      predecessorOffsets: Array[Int],
      predecessors: Array[Int],
      rootList: Array[Int]
  ): Dominators = {
    val pseudo    = count
    val idom      = Array.fill(count + 1)(-1)
    val order     = Array.fill(count + 1)(-1)
    val postorder = mutable.ArrayBuffer.empty[Int]
    if (count > 0) {
      val state    = Array.fill(count + 1)(0)
      val position = Array.fill(count + 1)(0)
      val stack    = mutable.ArrayDeque.empty[Int]
      stack.append(pseudo)
      state(pseudo) = 1
      while (stack.nonEmpty) {
        val node     = stack.last
        val from     = if (node == pseudo) 0 else successorOffsets(base + node)
        val until    = if (node == pseudo) rootList.length else successorOffsets(base + node + 1)
        var advanced = false
        while (!advanced && position(node) < until - from) {
          val child =
            if (node == pseudo) rootList(position(node)) else successors(from + position(node)) - base
          position(node) += 1
          if (state(child) == 0) {
            state(child) = 1
            stack.append(child)
            advanced = true
          }
        }
        if (!advanced) {
          state(node) = 2
          postorder += node
          val _ = stack.removeLast()
        }
      }
      var number = 0
      var at     = postorder.length - 1
      while (at >= 0) {
        val node = postorder(at)
        if (node != pseudo) {
          order(node) = number
          number += 1
        }
        at -= 1
      }
      val visited = number
      val rpo     = Array.fill(visited)(0)
      var block   = 0
      while (block < count) {
        if (order(block) >= 0) rpo(order(block)) = block
        block += 1
      }
      val isRoot = Array.fill(count)(false)
      idom(pseudo) = pseudo
      var root = 0
      while (root < rootList.length) {
        isRoot(rootList(root)) = true
        idom(rootList(root)) = pseudo
        root += 1
      }
      var changed = true
      while (changed) {
        changed = false
        var rank = 0
        while (rank < visited) {
          val block = rpo(rank)
          if (!isRoot(block)) {
            var candidate = -1
            var edge      = predecessorOffsets(base + block)
            while (edge < predecessorOffsets(base + block + 1)) {
              val predecessor = predecessors(edge) - base
              if (predecessor != block && order(predecessor) >= 0 && idom(predecessor) >= 0) {
                candidate = if (candidate < 0) predecessor else intersect(idom, order, predecessor, candidate)
              }
              edge += 1
            }
            if (candidate >= 0 && idom(block) != candidate) {
              idom(block) = candidate
              changed = true
            }
          }
          rank += 1
        }
      }
    }
    Dominators(idom)
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def backEdges(
      count: Int,
      base: Int,
      structuralOffsets: Array[Int],
      structuralEdges: Array[Int],
      successorOffsets: Array[Int],
      successors: Array[Int]
  ): BackEdges = {
    val state    = Array.fill(count)(0)
    val position = Array.fill(count)(0)
    val from     = mutable.ArrayBuffer.empty[Int]
    val to       = mutable.ArrayBuffer.empty[Int]
    if (count > 0) {
      val stack = mutable.ArrayDeque.empty[Int]
      stack.append(0)
      state(0) = 1
      while (stack.nonEmpty) {
        val node     = stack.last
        val start    = structuralOffsets(base + node)
        val end      = structuralOffsets(base + node + 1)
        var advanced = false
        while (!advanced && position(node) < end - start) {
          val child = structuralEdges(start + position(node)) - base
          position(node) += 1
          if (state(child) == 0) {
            state(child) = 1
            stack.append(child)
            advanced = true
          } else if (state(child) == 1 && isBranchEdge(node, child, base, successorOffsets, successors)) {
            var duplicate = false
            var index     = 0
            while (!duplicate && index < from.length) {
              duplicate = from(index) == node && to(index) == child
              index += 1
            }
            if (!duplicate) {
              from += node
              to += child
            }
          }
        }
        if (!advanced) {
          state(node) = 2
          val _ = stack.removeLast()
        }
      }
    }
    BackEdges(from.toArray, to.toArray, Array.tabulate(count)(state(_) != 0))
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def isBranchEdge(
      from: Int,
      to: Int,
      base: Int,
      successorOffsets: Array[Int],
      successors: Array[Int]
  ): Boolean = {
    var edge  = successorOffsets(base + from)
    var found = false
    while (!found && edge < successorOffsets(base + from + 1)) {
      found = successors(edge) - base == to
      edge += 1
    }
    found
  }
}
