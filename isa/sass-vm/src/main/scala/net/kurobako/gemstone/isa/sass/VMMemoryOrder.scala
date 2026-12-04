package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.isa.nvidia.*
import net.kurobako.gemstone.isa.sass.Instruction.*
import net.kurobako.gemstone.vm.GlobalRaceShadow

/** The [[MemoryOrder]] of a SASS instruction. SASS has no acquire or release forms of loads and stores: those are a
  * strong access with a `MEMBAR` before a release and a `CCTL.IVALL` after an acquire, so the fences carry the edges.
  */
private[sass] object VMMemoryOrder {

  def of(instruction: DecodedInstruction): Int = {
    def has(modifier: Modifier): Boolean = instruction.modifiers.contains(modifier)
    val scope                            =
      if (has(Modifier.`CTA`) || has(Modifier.`SM`)) GlobalRaceShadow.Workgroup else GlobalRaceShadow.Device
    instruction.mnemonic.toUpperCase match {
      case "LD" | "ST" | "LDG" | "STG" =>
        if (has(Modifier.`STRONG`)) MemoryOrder.code(strong = true, scope = scope) else 0
      case "ATOM" | "ATOMG" | "RED" | "REDG" => MemoryOrder.code(strong = true, scope = scope)
      case "MEMBAR"                          =>
        val ordering = has(Modifier.`ALL`) && !has(Modifier.`SC`)
        MemoryOrder.code(acquire = true, release = true, sequential = !ordering, fence = true, scope = scope)
      case "CCTL" if has(Modifier.`IVALL`) => MemoryOrder.code(acquire = true, fence = true)
      case _                               => 0
    }
  }
}
