package net.kurobako.gemstone.isa.amdgpu

import VMIR.*

/** The instructions at which a seeded schedule may switch to another wave: those that read, write, or order memory. */
private object MemoryPoints {

  def of(instruction: Instruction): Boolean = instruction match {
    case Instruction.CacheInvalidate | Instruction.CacheInvalidateLocal | Instruction.CacheWritebackInvalidate |
        Instruction.Hostcall => true
    case _: (Instruction.Load | Instruction.Store | Instruction.Atomic | Instruction.LocalSource2 |
          Instruction.CompareSwap | Instruction.AtomicExtended | Instruction.LocalCounter | Instruction.ExchangePair |
          Instruction.LoadTranspose | Instruction.LoadPair | Instruction.StorePair | Instruction.FormatLoad |
          Instruction.FormatStore | Instruction.LoadLocal | Instruction.StoreLocal | Instruction.SLoad |
          Instruction.SBufferLoad | Instruction.SStore | Instruction.SAtomic | Instruction.SCompareSwap |
          Instruction.Image | Instruction.WithStatus) => true
    case _ => false
  }
}
