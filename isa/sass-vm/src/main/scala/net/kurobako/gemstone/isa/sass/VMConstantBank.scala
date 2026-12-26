package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.binary.Widths.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.constraint.auto.*
import net.kurobako.gemstone.isa.nvidia.*
import net.kurobako.gemstone.isa.nvidia.VMIR.*
import net.kurobako.gemstone.isa.nvidia.VMIR.Instruction.*
import net.kurobako.gemstone.vm.*

/** Constant-bank reads: kernel parameters, the driver-owned launch fields of bank 0, and bound or initialised user
  * banks.
  */
private object VMConstantBank {
  private val Axes = Vec(LaunchGeometry.Axis.X, LaunchGeometry.Axis.Y, LaunchGeometry.Axis.Z)
  private def section(bank: Int)(using context: VMCompilationContext): Option[Cubin.Section] =
    context.module.sections.find(section =>
      section.name == s".nv.constant$bank.${context.kernel.name}" || section.name == s".nv.constant$bank"
    )

  private def index(bank: BigInt)(using context: VMCompilationContext): Int =
    if (!bank.isValidInt || bank < 0) context.unsupported("invalid constant bank") else bank.toInt

  /** The driver's cluster table SR_CgaSize selects; the VM keeps one, at the table's own offsets. */
  val ClusterTable: Long = 0L

  /** The c0 field ptxas reads the generic address of constant bank 3 from: [0x50] before Hopper, [0xd0] on Hopper and
    * [0x120] from Blackwell.
    */
  private def constantWindowC0(sm: Int): Int =
    if (sm >= 100) 0x120 else if (sm >= 90) 0xd0 else 0x50

  /** The base of a thread's 16 MiB local window, which generic local addresses reach at the local offsets the stack
    * pointer counts down from the window's end. A legacy window is the one its top byte tags. The base is non-zero, as
    * the null address is global.
    */
  def localWindow(sm: Int): Long = if (sm < 70) 0xff000000L else VMAddressSpace.LocalWindowBase

  /** ptxas reads `%dynamic_smem_size` from this driver field; from sm_100 the cluster table carries it. */
  private def dynamicShared(sm: Int): Int =
    if (sm < 50) 0x114 else if (sm < 70) 0xfc else if (sm >= 100) 0x2ac else 0x2c

  /** The cluster launch field of c0 at `offset`: the cluster shape, the dynamic shared memory size that follows it, the
    * shape's float reciprocals for dividing block indices, the grid of clusters and the blocks per cluster, from 0x144
    * on sm_90 and in the table at 0x2a0 from sm_100.
    */
  private def clusterField(offset: Int)(using context: VMCompilationContext): Option[Value] = {
    import context.*
    val table                                         = if (sm >= 100) 0x2a0 else 0x144
    val count                                         = if (sm >= 100) 0x2cc else 0x188
    def axis(start: Int): Option[LaunchGeometry.Axis] =
      Option.when(offset >= start && offset < start + 12 && (offset - start) % 4 == 0)(Axes((offset - start) / 4))
    axis(table).map(Value.ClusterShape(_))
      .orElse(Option.when(sm >= 100 && offset == dynamicShared(sm))(Value.DynamicSharedBytes))
      .orElse(axis(table + (if (sm >= 100) 0x10 else 0xc)).map { dimension =>
        val shape = convert(
          Value.ClusterShape(dimension),
          NumericFormat.Unsigned(32),
          NumericFormat.IEEE(32),
          Some(ConversionRounding.RN)
        )
        val result = temp()
        emit(FloatUnary(FloatUnaryOperation.Reciprocal, result.slot, shape, 32))
        result
      })
      .orElse(axis(table + (if (sm >= 100) 0x20 else 0x18)).map(Value.ClusterCount(_)))
      .orElse(Option.when(offset == count)(Value.ClusterCtaCount))
      .orElse(gridWorkspace(offset))
  }

  private def gridWorkspaceBase(sm: Int): Int =
    if (sm >= 100) 0x254 else if (sm >= 90) 0x44 else if (sm >= 70) 0x8c else 0x34

  private def gridWorkspace(offset: Int)(using context: VMCompilationContext): Option[Value] =
    Option.when(context.sm >= 60)(offset - gridWorkspaceBase(context.sm)).collect {
      case 0 => Value.GridWorkspace(CounterPart.High)
      case 4 => Value.GridWorkspace(CounterPart.Low)
    }

  private def clusterOffset(offset: Int): Boolean =
    offset >= 0x144 && offset < 0x168 || offset == 0x188

  /** Base of the c0 launch dimensions (block, then grid); Blackwell inserts a word between them. */
  private def dimensions(sm: Int): Int =
    if (sm < 50) 0x28 else if (sm < 70) 8 else if (sm >= 100) 0x360 else 0

  def dynamic(bankValue: BigInt, offset: Operand.Address, bits: ScalarBitWidth)(using
      context: VMCompilationContext
  ): Value = {
    import context.*
    val bank        = index(bankValue)
    val bankSection = section(bank).getOrElse(unsupported("unknown dynamic constant bank"))
    val relocated   = module.sections.exists(s => s.isRelocation && s.info == bankSection.index.raw && s.size != 0)
    if (relocated && bank == 0) unsupported("dynamic access to relocated constants")
    if (offset.index.nonEmpty || offset.mode.nonEmpty || offset.scale != 1 || offset.descriptor.nonEmpty)
      unsupported("unsupported dynamic constant offset")
    // ptxas indexes the relocated function table of bank 4 only on paths to driver helpers the VM does not provide,
    // such as sm_120 copies into another cluster CTA. Without a binding the table has no storage to index.
    if (relocated && !boundSymbols.contains(Cubin.constantSymbol(bankSection.index))) {
      emit(Trap)
      Value.Immediate(0L)
    } else if (bank == 0 && sm >= 100 && offset.index.isEmpty && offset.displacement < kernel.parameterBase.raw) {
      val index = source(offset.base.getOrElse(unsupported("missing dynamic constant index")))
      clusterField(offset.displacement.toInt) match {
        case Some(field) =>
          guarded(Trap, compare(Comparison.NotEqual, NumericFormat.Unsigned(32), index, Value.Immediate(ClusterTable)))
          field
        case None if kernel.parameterSize > 0 =>
          val effective =
            binary(IntegerOperation.Add, widen(index), Value.Immediate(offset.displacement.toLong), 64)
          val below = compare(
            Comparison.LessThan,
            NumericFormat.Unsigned(64),
            effective,
            Value.Immediate(kernel.parameterBase.raw.toLong)
          )
          val above = compare(
            Comparison.GreaterThanOrEqual,
            NumericFormat.Unsigned(64),
            effective,
            Value.Immediate((kernel.parameterBase.raw + kernel.parameterExtent).toLong)
          )
          val inside = invert(combine(PredicateOperation.Or, below, above))
          val result = temp()
          guarded(
            VMMemoryCompiler.loadOf(
              Vec(result),
              binary(
                IntegerOperation.Add,
                effective,
                Value.Immediate(VMAddressSpace.ParameterBase - kernel.parameterBase.raw.toLong),
                64
              ),
              bits,
              false,
              MemoryAccess.Parameter
            ),
            inside
          )
          guarded(Trap, invert(inside))
          result
        case None => unsupported("unknown dynamic driver constant")
      }
    } else {
      val parameters   = bank == 0 && kernel.parameterSize > 0
      val displacement = offset.displacement - (if (parameters) kernel.parameterBase.raw else 0)
      val wideOffset   = widen(source(offset.base.getOrElse(unsupported("missing dynamic constant index"))))
      if (displacement != 0)
        emit(IntegerBinary(
          IntegerOperation.Add,
          wideOffset.slot,
          wideOffset,
          literal(Operand.Integer(displacement)),
          64
        ))
      val base = Value.Immediate(
        if (parameters) VMAddressSpace.ParameterBase
        else boundSymbols.get(Cubin.constantSymbol(bankSection.index)).fold(0L)(_.raw)
      )
      val result = temp()
      emit(VMMemoryCompiler.loadOf(
        Vec(result),
        binary(IntegerOperation.Add, base, wideOffset, 64),
        bits,
        false,
        if (parameters) MemoryAccess.Parameter else MemoryAccess.Global(false)
      ))
      result
    }
  }

  def static(bankValue: BigInt, wideOffset: Long, bits: ScalarBitWidth)(using context: VMCompilationContext): Value = {
    import context.*
    val bank = index(bankValue)
    if (wideOffset < 0 || wideOffset > Int.MaxValue) unsupported("constant offset out of range")
    val offset                                                   = wideOffset.toInt
    val bytes                                                    = bits.toScalarByteWidth
    val result                                                   = temp()
    val launch                                                   = dimensions(sm)
    val grid                                                     = launch + (if (sm >= 100) 16 else 12)
    val c0                                                       = bank == 0
    val verified                                                 = verifiedLegacy
    lazy val workspace                                           = gridWorkspace(offset)
    def constant(value: Long, width: ScalarBitWidth = 32): Value = {
      emit(Move(result.slot, Value.Immediate(value), width))
      result
    }

    def driverOffset(older: Int, newer: Int): Int = if (sm >= 100) newer else older

    /** Whether the offset is the field the aperture's base is read from: the architectures from `from` read it at
      * `newer` from sm_100, and at `older` before.
      */
    def apertureBase(from: Int, older: Int, newer: Int, offset: Int): Boolean =
      c0 && sm >= from && offset == driverOffset(older, newer) &&
        PartialFunction.cond(bits.raw) { case 32 | 64 => true }
    lazy val constantWindow: Option[Long] =
      section(3).flatMap(bank => boundSymbols.get(Cubin.constantSymbol(bank.index))).map(_.raw)
    def isDimension(at: Int): Boolean =
      c0 &&
        (at - launch) % 4 == 0 &&
        ((at >= launch && at < launch + 12) || (at >= grid && at < grid + 12))
    def dimension(at: Int): Value = {
      val word = (at - launch) / 4 - (if (sm >= 100 && at >= launch + 16) 1 else 0)
      if (word < 3) Value.BlockDim(Axes(word)) else Value.GridDim(Axes(word - 3))
    }
    if (c0 && offset >= kernel.parameterBase && offset + bytes <= kernel.parameterBase.raw + kernel.parameterExtent) {
      emit(Load(
        result.slot,
        Value.Immediate(VMAddressSpace.ParameterBase + offset - kernel.parameterBase),
        bits,
        false,
        MemoryAccess.Parameter
      ))
      result
    } else if (PartialFunction.cond(bits.raw) { case 8 | 16 | 32 => true } && isDimension(offset)) {
      emit(Move(result.slot, dimension(offset), bits))
      result
    }
    // ULDC.64 reads two dimensions at once, as ptxas multiplies %ntid.x by %ntid.y from sm_75
    else if (bits == 64 && isDimension(offset) && isDimension(offset + 4)) {
      emit(MoveCombine(result.slot, Vec(dimension(offset), dimension(offset + 4)), 32))
      result
    }
    // Legacy cvta.shared.to.generic uses this c0 field as the shared-space tag, and cvta.local this one as the local.
    else if (c0 && sm < 50 && bits == 32 && offset == 0x20) constant(VMAddressSpace.SharedBase)
    else if (c0 && sm < 50 && bits == 32 && offset == 0x24) constant(localWindow(sm))
    // CUDA 11.8 cvta.shared uses c0[0] for the low shared-aperture word and cvta.local c0[4] for the local.
    else if (c0 && verified && bits == 32 && offset == 0) constant(VMAddressSpace.SharedBase)
    else if (c0 && verified && bits == 32 && offset == 4) constant(localWindow(sm))
    // Pascal additionally reads the high aperture words for shared and local cvta.
    else if (c0 && verified && bits == 32 && sm == 60 && Set(0x100, 0x104)(offset)) constant(0L)
    // Modern cvta.shared.to.generic adds the shared aperture base from c0[0x18:0x20].
    else if (c0 && sm >= 70 && sm < 90 && offset == 0x18 && PartialFunction.cond(bits.raw) { case 32 | 64 => true })
      constant(VMAddressSpace.SharedBase, bits)
    else if (c0 && sm >= 70 && sm < 90 && offset == 0x1c && bits == 32) constant(0L)
    // Modern cvta.local adds the local window base from c0[0x20:0x28], or from c0[0x2f8:0x300] from sm_100.
    else if (apertureBase(from = 70, older = 0x20, newer = 0x2f8, offset))
      constant(localWindow(sm), bits)
    else if (c0 && sm >= 70 && offset == driverOffset(0x24, 0x2fc) && bits == 32) constant(0L)
    // cvta.const adds the generic address of constant bank 3 to an offset within it.
    else if (
      c0 && sm >= 70 && offset == constantWindowC0(sm) &&
      PartialFunction.cond(bits.raw) { case 32 | 64 => true } && constantWindow.isDefined
    )
      constant(if (bits == 64) constantWindow.get else constantWindow.get & 0xffffffffL, bits)
    else if (c0 && sm >= 70 && sm < 90 && offset == 0x54 && bits == 32 && constantWindow.isDefined)
      constant(constantWindow.get >>> 32)
    // The generic address of the parameter block, from which ptxas addresses __grid_constant__ tensor maps.
    else if (apertureBase(from = 90, older = 0x198, newer = 0x348, offset))
      constant(VMAddressSpace.ParameterBase, bits)
    else if (c0 && sm >= 90 && offset == driverOffset(0x19c, 0x34c) && bits == 32)
      constant(VMAddressSpace.ParameterBase >>> 32)
    else if (c0 && sm >= 70 && sm < 90 && offset == 0x40 && PartialFunction.cond(bits.raw) { case 32 | 64 => true })
      constant(VMAddressSpace.ParameterBase - kernel.parameterBase.raw, bits)
    else if (c0 && sm >= 70 && sm < 90 && offset == 0x44 && bits == 32)
      constant((VMAddressSpace.ParameterBase - kernel.parameterBase.raw) >>> 32)
    else if (c0 && sm == 90 && offset == 0xc0 && PartialFunction.cond(bits.raw) { case 32 | 64 => true })
      constant(VMAddressSpace.ParameterBase - kernel.parameterBase.raw, bits)
    else if (c0 && sm == 90 && offset == 0xc4 && bits == 32)
      constant((VMAddressSpace.ParameterBase - kernel.parameterBase.raw) >>> 32)
    else if (c0 && sm >= 100 && offset == 0x110 && PartialFunction.cond(bits.raw) { case 32 | 64 => true })
      constant(VMAddressSpace.ParameterBase - kernel.parameterBase.raw, bits)
    else if (c0 && sm >= 100 && offset == 0x114 && bits == 32)
      constant((VMAddressSpace.ParameterBase - kernel.parameterBase.raw) >>> 32)
    else if (c0 && sm >= 90 && bits == 32 && offset == driverOffset(0x140, 0x36c)) {
      emit(Move(result.slot, Value.ExplicitCluster, 32))
      result
    } else if (c0 && sm >= 90 && sm < 100 && bits == 32 && clusterOffset(offset)) clusterField(offset).get
    else if (bits == 32 && c0 && workspace.isDefined) {
      emit(Move(result.slot, workspace.get, 32))
      result
    }
    // ptxas reads %nsmid from this driver field.
    else if (c0 && sm >= 70 && bits == 32 && offset == driverOffset(0x10c, 0x2d0))
      constant(EmulatedDevice.Multiprocessors.toLong)
    // ptxas reads %dynamic_smem_size from this driver field.
    else if (c0 && bits == 32 && offset == dynamicShared(sm)) {
      emit(Move(result.slot, Value.DynamicSharedBytes, 32))
      result
    }
    // Stack origin.
    else if (c0 && offset == (if (sm < 50) 0x44 else if (sm < 70) 0x20 else driverOffset(0x28, 0x37c)))
      constant(VMAddressSpace.StackTop, if (bits == 64) 64 else 32)
    // Opaque global-memory descriptor. Global accesses use checked VM addresses.
    else if (c0 && offset == (if (sm >= 90) driverOffset(0x208, 0x358) else 0x118))
      constant(0L, if (bits == 64) 64 else 32)
    else if (bank == 2 && section(bank).isEmpty) constant(0L, if (bits == 64) 64 else 32)
    else {
      val bankSection = section(bank).getOrElse(unsupported(s"unknown constant bank $bank offset $offset"))
      if (offset + bytes > bankSection.size) unsupported("constant load outside bank")
      module.sections.filter(s => s.isRelocation && s.info == bankSection.index.raw).foreach { table =>
        Cubin.relocationEntries(table).fold(_ => unsupported("invalid constant relocation table"), identity).foreach {
          entry =>
            if (entry.offset < offset + bytes && entry.offset + 8 > offset)
              unsupported("relocated constant address is not implemented")
        }
      }
      boundSymbols.get(Cubin.constantSymbol(bankSection.index)) match {
        case Some(base) =>
          emit(VMMemoryCompiler.loadOf(
            Vec(result),
            Value.Immediate(base.raw + offset.toLong),
            bits,
            false,
            MemoryAccess.Global(false)
          ))
          result
        // Without a runtime binding, the cubin initialiser is the bank's only storage.
        case None => constant(
            LittleEndian.decode(bits.toScalarByteWidth)(index => bankSection.bytes(offset + index)),
            if (bits == 64) 64 else 32
          )
      }
    }
  }
}
