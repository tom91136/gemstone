package net.kurobako.gemstone.isa.ptx

import net.kurobako.gemstone.isa.nvidia.*
import net.kurobako.gemstone.vm.GlobalRaceShadow

/** The [[MemoryOrder]] of a PTX instruction: the strength, order, and scope its qualifiers name. */
private[ptx] object VMMemoryOrder {

  def of(instruction: Instruction): Int = {
    def has(modifier: Modifier): Boolean = instruction.mods.contains(modifier)
    val scope                            =
      if (has(Modifier.Cta)) GlobalRaceShadow.Workgroup
      else if (has(Modifier.Cluster)) GlobalRaceShadow.Cluster
      else GlobalRaceShadow.Device
    val acquires = has(Modifier.Acquire) || has(Modifier.AcqRel)
    val releases = has(Modifier.Release) || has(Modifier.AcqRel)
    instruction.form match {
      case _: Form.Ld | _: Form.St =>
        if (has(Modifier.Relaxed) || has(Modifier.Acquire) || has(Modifier.Release) || has(Modifier.Volatile))
          MemoryOrder.code(
            strong = true,
            acquire = has(Modifier.Acquire),
            release = has(Modifier.Release),
            scope = scope
          )
        else 0
      case _: Form.Atom | _: Form.Red =>
        MemoryOrder.code(strong = true, acquire = acquires, release = releases, scope = scope)
      case _: Form.Membar =>
        MemoryOrder.code(acquire = true, release = true, sequential = true, fence = true, scope = scope)
      case _: Form.Fence if has(Modifier.Proxy) || has(Modifier.MbarrierInit) => 0
      case _: Form.Fence                                                      =>
        val sequential = has(Modifier.Sc) || !(has(Modifier.AcqRel) || has(Modifier.Acquire) || has(Modifier.Release))
        MemoryOrder.code(
          acquire = sequential || acquires,
          release = sequential || releases,
          sequential = sequential,
          fence = true,
          scope = scope
        )
      case _ => 0
    }
  }
}
