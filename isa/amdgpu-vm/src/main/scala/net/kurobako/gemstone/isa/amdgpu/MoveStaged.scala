package net.kurobako.gemstone.isa.amdgpu

import IntegerSemantics.*
import VMIR.*
import net.kurobako.gemstone.semantics.*

/** The staged semantics of register moves and instructions that move values between lanes. */
private object MoveStaged {

  inline def staged[V, R](inline algebra: Algebra[V], instruction: Instruction)(inline sinks: AMDGPUSinks[V, R])(
      otherwise: => R
  ): R = instruction match {
    case swap: Instruction.VSwapHalves =>
      sinks.section(
        sinks.swapHalves(swap)(
          (d, s) => algebra.mergeHalf(d, algebra.halfOf(s, swap.srcHigh), swap.destHigh),
          (s, d) => algebra.mergeHalf(s, algebra.halfOf(d, swap.destHigh), swap.srcHigh)
        )
      )
    case swap: Instruction.VPermlaneSwap => sinks.section(sinks.swapLanes(swap)(a => algebra.truncate(a, 32)))
    case permute @ Instruction.VPermuteLanes(mode = LanePermutation.Row) =>
      sinks.section(
        sinks.permuteLanes(permute)((lane, low, high) =>
          algebra.or(algebra.and(lane, algebra.literal(~15L)), algebra.laneNibble(lane, low, high))
        )(a => algebra.moved(a))
      )
    case permute @ Instruction.VPermuteLanes(mode = LanePermutation.CrossRow) =>
      sinks.section(
        sinks.permuteLanes(permute)((lane, low, high) =>
          algebra.or(
            algebra.xor(algebra.and(lane, algebra.literal(~15L)), algebra.literal(16L)),
            algebra.laneNibble(lane, low, high)
          )
        )(a => algebra.moved(a))
      )
    case permute @ Instruction.VPermuteLanes(mode = LanePermutation.RowVariable) =>
      sinks.section(
        sinks.permuteLanes(permute)((lane, selector, _) =>
          algebra.or(algebra.and(lane, algebra.literal(~15L)), algebra.rowLane(selector))
        )(a => algebra.moved(a))
      )
    case permute @ Instruction.VPermuteLanes(mode = LanePermutation.CrossRowVariable) =>
      sinks.section(
        sinks.permuteLanes(permute)((lane, selector, _) =>
          algebra.or(
            algebra.xor(algebra.and(lane, algebra.literal(~15L)), algebra.literal(16L)),
            algebra.rowLane(selector)
          )
        )(a => algebra.moved(a))
      )
    case permute @ Instruction.VPermuteLanes(mode = LanePermutation.HalfWave) =>
      sinks.section(
        sinks.permuteLanes(permute)((lane, _, _) => algebra.xor(lane, algebra.literal(32L)))(a => algebra.moved(a))
      )
    case permute @ Instruction.VPermuteLanes(mode = LanePermutation.Broadcast) =>
      sinks.section(
        sinks.permuteLanes(permute)((lane, selector, width) =>
          algebra.or(
            algebra.laneGroupBase(lane, width),
            algebra.and(selector, algebra.subtract(width, algebra.literal(1L)))
          )
        )(a => algebra.moved(a))
      )
    case permute @ Instruction.VPermuteLanes(mode = LanePermutation.Up) =>
      sinks.section(
        sinks.permuteLanes(permute)((lane, delta, width) =>
          algebra.let("group", algebra.laneGroupBase(lane, width))(base =>
            algebra.select(
              algebra.lessThan(algebra.subtract(lane, base), delta, signed = false),
              lane,
              algebra.subtract(lane, delta)
            )
          )
        )(a => algebra.moved(a))
      )
    case permute @ Instruction.VPermuteLanes(mode = LanePermutation.Down) =>
      sinks.section(
        sinks.permuteLanes(permute)((lane, delta, width) =>
          algebra.let("group", algebra.laneGroupBase(lane, width))(base =>
            algebra.select(
              algebra.lessThan(algebra.add(algebra.subtract(lane, base), delta), width, signed = false),
              algebra.add(lane, delta),
              lane
            )
          )
        )(a => algebra.moved(a))
      )
    case permute @ Instruction.VPermuteLanes(mode = LanePermutation.Xor) =>
      sinks.section(
        sinks.permuteLanes(permute)((lane, mask, width) =>
          algebra.select(
            algebra.lessOrEqual(algebra.literal(32L), mask, signed = false),
            lane,
            algebra.let("swapped", algebra.xor(lane, algebra.and(mask, algebra.literal(63L))))(swapped =>
              algebra.select(
                algebra.lessOrEqual(
                  algebra.add(algebra.laneGroupBase(lane, width), width),
                  swapped,
                  signed = false
                ),
                lane,
                swapped
              )
            )
          )
        )(a => algebra.moved(a))
      )
    case Instruction.VPermlaneIndexGen(dest, src, width) =>
      sinks.section(
        sinks.permlaneIndexGen(dest, src, width)((lane, index, group) =>
          algebra.shiftLeft(
            algebra.or(
              algebra.and(index, algebra.subtract(group, algebra.literal(1L))),
              algebra.and(lane, algebra.not(algebra.subtract(group, algebra.literal(1L))))
            ),
            algebra.literal(2L)
          )
        )
      )
    case Instruction.VMove64(dest, src) =>
      sinks.section(
        sinks.pairUnary(dest, src, PairRead.Integer, SourceModifiers.Unmodified)(a => algebra.moved64(a))
      )
    case Instruction.VAccumulatorRead(dest, src) =>
      sinks.section(
        sinks.accumulatorMove(RegisterBank.Vector, dest, src)(a => algebra.moved(a))
      )
    case Instruction.VAccumulatorWrite(dest, src) =>
      sinks.section(
        sinks.vectorUnary(RegisterBank.Accumulator, dest, src)(a => algebra.moved(a))
      )
    case Instruction.VAccumulatorMove(dest, src) =>
      sinks.section(
        sinks.accumulatorMove(RegisterBank.Accumulator, dest, src)(a => algebra.moved(a))
      )
    case Instruction.VMoveRelative(dest, src, field) =>
      sinks.section(
        sinks.moveRelative(dest, src, field)(a => algebra.moved(a))
      )
    case Instruction.VMoveRelativeDestination(dest, src, sourceField, field) =>
      sinks.section(
        sinks.moveRelativeDestination(dest, src, sourceField, field)(a => algebra.moved(a))
      )
    case Instruction.VSwapRelative(dest, src) =>
      sinks.section(
        sinks.swapRelative(dest, src)(a => algebra.moved(a))
      )
    case Instruction.VSwap(dest, src) =>
      sinks.section(
        sinks.swap(dest, src)(a => algebra.moved(a))
      )
    case routed: Instruction.VDPP =>
      routed.control match {
        case DPPControl.DPP16(dppControl, rowMask, bankMask, boundControl) =>
          sinks.section(
            sinks.dpp16(routed, rowMask, bankMask, boundControl)(lane => algebra.dppSource(dppControl, lane))(a =>
              algebra.moved(a)
            )
          )
        case DPPControl.DPP8(selectors) =>
          sinks.section(
            sinks.dpp8(routed)(lane => algebra.dpp8Source(algebra.literal(selectors.toLong), lane))(a =>
              algebra.moved(a)
            )
          )
      }
    case Instruction.VReadFirstLane(dest, src) =>
      sinks.section(
        sinks.readFirstLane(dest, src)(a => algebra.moved(a))
      )
    case Instruction.VReadLane(dest, src, lane) =>
      sinks.section(
        sinks.readLane(dest, src, lane)((index, lanes) => algebra.selectedLane(index, lanes))(a => algebra.moved(a))
      )
    case Instruction.VWriteLane(dest, src, lane) =>
      sinks.section(
        sinks.writeLane(dest, src, lane)((index, lanes) => algebra.selectedLane(index, lanes))(a => algebra.moved(a))
      )
    case Instruction.DSPermute(dest, address, src, offset, bank, halves) =>
      sinks.section(
        sinks.permute(dest, address, src, bank)((at, lane, lanes) =>
          algebra.permutedLane(at, algebra.literal(offset.toLong), lane, lanes, halves)
        )(a => algebra.moved(a))
      )
    case Instruction.DSBPermute(dest, address, src, offset, bank, fetchInactive, halves) =>
      sinks.section(
        sinks.backwardPermute(dest, address, src, bank, fetchInactive)((at, lane) =>
          algebra.permutedLane(at, algebra.literal(offset.toLong), lane, algebra.literal(64L), halves)
        )(a => algebra.moved(a))
      )
    case Instruction.DSSwizzle(dest, src, control, bank) =>
      sinks.section(
        sinks.swizzle(dest, src, bank)(lane => algebra.swizzleSource(control, lane))(a =>
          algebra.moved(a)
        )
      )
    case _ => otherwise
  }
}
