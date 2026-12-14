package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.isa.sass.Instruction.*
import net.kurobako.gemstone.vm.MemoryOrder
import net.kurobako.gemstone.vm.MemoryScope

/** The [[MemoryOrder]] of a SASS instruction. SASS has no acquire or release forms of loads and stores: those are a
  * strong access with a `MEMBAR` before a release and a `CCTL.IVALL` after an acquire, so the fences carry the edges.
  */
private[sass] object VMMemoryOrder {

  def of(instruction: DecodedInstruction): Int = {
    def has(modifier: Modifier): Boolean = instruction.modifiers.contains(modifier)
    val scope                            =
      if (has(Modifier.`CTA`) || has(Modifier.`SM`)) MemoryScope.Workgroup else MemoryScope.Device
    instruction.mnemonic.toUpperCase match {
      case "LD" | "ST" | "LDG" | "STG" =>
        if (has(Modifier.`STRONG`)) MemoryOrder.code(strong = true, scope = scope) else 0
      case "ATOM" | "ATOMG" | "RED" | "REDG" => MemoryOrder.code(strong = true, scope = scope)
      case "MEMBAR"                          =>
        val ordering = has(Modifier.`ALL`) && !has(Modifier.`SC`)
        MemoryOrder.code(acquire = true, release = true, sequential = !ordering, fence = true, scope = scope)
      case "CCTL" if has(Modifier.`IVALL`) =>
        MemoryOrder.code(acquire = true, fence = true, scope = MemoryScope.Device)
      case _ => 0
    }
  }
}
