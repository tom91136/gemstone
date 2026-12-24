package net.kurobako.gemstone.isa.amdgpu

import VMIR.*

/** The instructions at which a seeded schedule may switch to another wave: those that read, write, or order memory. */
private object MemoryPoints {

  def of(instruction: Instruction): Boolean = instruction match {
    case _: (Instruction.CacheInvalidate | Instruction.CacheWritebackInvalidate) | Instruction.Hostcall => true
    case _: (Instruction.Load | Instruction.Store | Instruction.Atomic | Instruction.LocalSource2 |
          Instruction.CompareSwap | Instruction.AtomicExtended | Instruction.LocalCounter | Instruction.ExchangePair |
          Instruction.LoadTranspose | Instruction.LoadPair | Instruction.StorePair | Instruction.FormatLoad |
          Instruction.FormatStore | Instruction.LoadLocal | Instruction.StoreLocal | Instruction.SLoad |
          Instruction.SBufferLoad | Instruction.SStore | Instruction.SAtomic | Instruction.SCompareSwap |
          Instruction.Image | Instruction.WithStatus | Instruction.LoadBlock | Instruction.StoreBlock |
          Instruction.CopyToLocal |
          Instruction.CopyFromLocal | Instruction.LoadMonitor) => true
    case _ => false
  }

  /** The instructions that write memory, hand control to other code, or wait for other waves. */
  def mutates(instruction: Instruction): Boolean = instruction match {
    case Instruction.Hostcall | Instruction.Barrier | Instruction.End => true
    case _: (Instruction.Store | Instruction.Atomic | Instruction.LocalSource2 | Instruction.CompareSwap |
          Instruction.AtomicExtended | Instruction.LocalCounter | Instruction.ExchangePair | Instruction.StorePair |
          Instruction.FormatStore | Instruction.StoreLocal | Instruction.SStore | Instruction.SAtomic |
          Instruction.SCompareSwap | Instruction.Image | Instruction.WithStatus | Instruction.GlobalWaveSync |
          Instruction.Call | Instruction.CallRelative | Instruction.SSetPc | Instruction.SSwapPc |
          Instruction.StoreBlock | Instruction.CopyToLocal | Instruction.CopyFromLocal) => true
    case _ => false
  }
}
