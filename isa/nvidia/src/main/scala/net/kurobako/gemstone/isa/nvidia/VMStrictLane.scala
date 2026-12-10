package net.kurobako.gemstone.isa.nvidia

import VMIR.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.vm.*

private object VMStrictLane {
  private val NoBits = Array.emptyLongArray
  private val built  = ThreadCount()

  /** How many defined-bit arrays the calling thread allocated, so a run without `strict` can show it kept none. */
  def created: Long = built.get

  private def count(): Unit = built.increment()
}

/** A lane that keeps a defined bit per register slot and reports a read of a slot no write defined to its frame's
  * checker. It is an observed lane as well, so one launch may both record register use and check it strictly.
  */
@SuppressWarnings(Array("scalafix:DisableSyntax.null", "scalafix:DisableSyntax.var"))
private class VMStrictLane(registerCount: Int >= 0, predicateCount: Int >= 0)
    extends VMObservedLane(registerCount, predicateCount) {
  private var defined: Array[Long] = VMStrictLane.NoBits
  private var written              = 0
  private var at: WorkgroupLane    = WorkgroupLane.fromIndex(0)

  def takenAt(lane: WorkgroupLane): Unit = at = lane

  override def register(register: Register): Long = {
    if (!definedAt(register)) {
      val lanes = owner
      if (lanes != null) lanes.undefined(at, register)
    }
    super.register(register)
  }

  override def setRegister(register: Register, value: Long): Unit = {
    define(register)
    super.setRegister(register, value)
  }

  private def definedAt(register: Register): Boolean = {
    val word = register.raw >>> 6
    word < defined.length && (defined(word) & (1L << (register.raw & 63))) != 0L
  }

  private def define(register: Register): Unit = {
    val index = register.raw
    val word  = index >>> 6
    if (word >= defined.length) {
      defined = java.util.Arrays.copyOf(defined, math.max(word + 1, defined.length * 2))
      VMStrictLane.count()
    }
    defined(word) |= 1L << (index & 63)
    if (index >= written) written = index + 1
  }

  override def clear(): Unit = {
    java.util.Arrays.fill(defined, 0, (written + 63) >>> 6, 0L)
    written = 0
    super.clear()
  }
}
