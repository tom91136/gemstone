package net.kurobako.gemstone.isa.spirv

import OpBuilder.*
import VMProgram.*
import net.kurobako.gemstone.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.vm.*
import scala.annotation.tailrec
import scala.util.control.NonFatal

/** Lowers every instruction of a program into its per-pc op table. */
private object VMLowering {

  def lower(
      program: VMProgram,
      forwardReferences: Vec[Validation.ForwardReference] = Vec.empty,
      strict: Boolean = false
  ): Array[Op] = {
    val functions = Array.fill[Option[Function]](program.module.instructions.size)(None)
    program.functions.values.foreach(function =>
      (function.start to function.end).foreach(functions(_) = Some(function))
    )
    val ops = Array.tabulate(program.module.instructions.size) { pc =>
      val site        = Site(program, pc, functions(pc), strict)
      val instruction = program.module.instructions(pc)
      try lower(site, instruction)
      catch {
        case NonFatal(error) =>
          Op.Fail(Fault.InvalidRequest(s"malformed SPIR-V execution state: ${throwables.detail(error)}"))
      }
    }
    // a run of instructions without an execution effect, such as debug information, passes in one step from any of them
    val _ = ops.indices.reverse.foldLeft(0) { (following, pc) =>
      if (ops(pc) ne Op.Next) 0
      else {
        val run = if (pc + 1 < ops.length && functions(pc + 1) == functions(pc)) following + 1 else 1
        if (run > 1) ops(pc) = Op.Skip(run)
        run
      }
    }
    fuse(program, ForwardChecks.wrap(program, ops, forwardReferences), functions)
  }

  /** Fuses adjacent pairs that share their dispatch bookkeeping: an access chain with the load that reads its result,
    * and a comparison with the conditional branch that tests it. The pair's second op stays in the table at its own pc.
    */
  private def fuse(program: VMProgram, ops: Array[Op], functions: Array[Option[Function]]): Array[Op] = {
    val instructions                    = program.module.instructions
    val fused                           = new Array[Op](ops.length)
    @tailrec def advance(pc: Int): Unit =
      if (pc < ops.length) {
        val next = pc + 1
        if (
          next < ops.length && functions(pc) == functions(next) && pair(instructions(pc), instructions(next)) &&
          ops(pc).failure.isEmpty && ops(next).failure.isEmpty
        ) {
          fused(pc) = Op.Fused(ops(pc), ops(next), next)
          fused(next) = ops(next)
          advance(pc + 2)
        } else {
          fused(pc) = ops(pc)
          advance(next)
        }
      }
    advance(0)
    fused
  }

  private val comparisons: Set[String] = Set(
    "OpIEqual",
    "OpINotEqual",
    "OpUGreaterThan",
    "OpSGreaterThan",
    "OpUGreaterThanEqual",
    "OpSGreaterThanEqual",
    "OpULessThan",
    "OpSLessThan",
    "OpULessThanEqual",
    "OpSLessThanEqual",
    "OpFOrdEqual",
    "OpFUnordEqual",
    "OpFOrdNotEqual",
    "OpFUnordNotEqual",
    "OpFOrdLessThan",
    "OpFUnordLessThan",
    "OpFOrdGreaterThan",
    "OpFUnordGreaterThan",
    "OpFOrdLessThanEqual",
    "OpFUnordLessThanEqual",
    "OpFOrdGreaterThanEqual",
    "OpFUnordGreaterThanEqual",
    "OpLogicalEqual",
    "OpLogicalNotEqual",
    "OpLogicalOr",
    "OpLogicalAnd",
    "OpLogicalNot",
    "OpIsNan",
    "OpIsInf",
    "OpIsFinite",
    "OpIsNormal",
    "OpSignBitSet",
    "OpLessOrGreater",
    "OpOrdered",
    "OpUnordered",
    "OpAny",
    "OpAll"
  )

  private def pair(first: Instruction, second: Instruction): Boolean = second match {
    case Instruction.Load(_, _, pointer, _) =>
      chain(first).contains(Operand.id(pointer))
    case Instruction.BranchConditional(predicate, _, _, _) =>
      comparisons.contains(first.opcode.raw) && result(first).contains(Operand.id(predicate))
    case _ => false
  }

  private def result(instruction: Instruction): Option[Int] =
    instruction.operands.collectFirst { case operand if operand.kind == OperandKind.IdResult => Operand.id(operand) }

  private def chain(instruction: Instruction): Option[Int] = instruction match {
    case _: Instruction.AccessChain | _: Instruction.InBoundsAccessChain | _: Instruction.PtrAccessChain |
        _: Instruction.InBoundsPtrAccessChain | _: Instruction.UntypedAccessChainKHR |
        _: Instruction.UntypedInBoundsAccessChainKHR | _: Instruction.UntypedPtrAccessChainKHR |
        _: Instruction.UntypedInBoundsPtrAccessChainKHR => result(instruction)
    case _ => None
  }

  /** The pcs at which a seeded schedule may switch to another invocation: instructions that access or order memory. */
  def memoryPoints(program: VMProgram): Array[Boolean] =
    Array.tabulate(program.module.instructions.size)(pc => isMemoryPoint(program.module.instructions(pc).opcode))

  def everyPoint(program: VMProgram): Array[Boolean] = Array.fill(program.module.instructions.size)(true)

  private val memoryPrefixes = Seq(
    "OpAtomic",
    "OpImageSample",
    "OpImageFetch",
    "OpImageRead",
    "OpImageWrite",
    "OpImageGather",
    "OpImageDrefGather",
    "OpImageSparseSample",
    "OpImageSparseFetch",
    "OpImageSparseRead",
    "OpImageSparseGather",
    "OpImageSparseDrefGather",
    "OpCooperativeMatrixLoad",
    "OpCooperativeMatrixStore",
    "OpCooperativeVectorLoad",
    "OpCooperativeVectorStore",
    "OpCooperativeVectorOuterProductAccumulate",
    "OpCooperativeVectorReduceSumAccumulate",
    "OpGroupAsyncCopy",
    "OpReadPipe",
    "OpWritePipe",
    "OpReservedReadPipe",
    "OpReservedWritePipe",
    "OpReadPipeBlocking",
    "OpWritePipeBlocking",
    "OpTaskSequenceAsync",
    "OpTaskSequenceGet",
    "OpTaskSequenceRelease",
    "OpPredicatedLoad",
    "OpPredicatedStore",
    "OpSubgroupBlockRead",
    "OpSubgroupBlockWrite",
    "OpSubgroupImageBlock",
    "OpSubgroupImageMediaBlock",
    "OpTensorRead",
    "OpTensorWrite"
  )

  def isMemoryPoint(opcode: String): Boolean =
    opcode == "OpLoad" || opcode == "OpStore" || opcode == "OpCopyMemory" || opcode == "OpCopyMemorySized" ||
      opcode == "OpMemoryBarrier" || memoryPrefixes.exists(opcode.startsWith)

  /** The op families in the order lowering tries them, each with what its ops run. */
  def families(site: Site): Vec[(String, PartialFunction[Instruction, Op])] = Vec(
    "labels, branches, calls and returns"                   -> ControlOps.lower(site),
    "integer, floating-point and matrix arithmetic"         -> ArithmeticOps.lower(using site),
    "comparisons and selection"                             -> ComparisonOps.lower(using site),
    "conversions and value copies"                          -> ConversionOps.lower(using site),
    "variables, loads, stores and pointer operations"       -> MemoryOps.lower(using site),
    "atomic memory operations and memory barriers"          -> AtomicOps.lower(using site),
    "composite construction, extraction and permutation"    -> CompositeOps.lower(using site),
    "workgroup and subgroup collectives and barriers"       -> CollectiveOps.lower(site),
    "extended instructions"                                 -> ExtendedOps.lower(using site),
    "image access and sampling"                             -> ImageLowering.lower,
    "OpenCL pipes"                                          -> PipeLowering.lower,
    "task sequences"                                        -> TaskSequenceLowering.lower,
    "device-side enqueue"                                   -> DeviceEnqueueLowering.lower,
    "work graph node payloads"                              -> WorkGraphLowering.lower,
    "integer dot products"                                  -> IntegerDotOps.lower(site),
    "Intel and VALVE vendor arithmetic"                     -> IntelArithmeticOps.lower(using site),
    "cooperative matrix loads, stores and products"         -> CooperativeMatrixOps.lower(using site),
    "cooperative vector loads, stores and products"         -> CooperativeVectorLowering.lower(site),
    "tensor layouts, views, and tensor loads and stores"    -> TensorAddressingLowering.lower,
    "tensor element reads, writes and size queries"         -> TensorArmOps.lower,
    "vendor gathers, scatters, predicated and raw accesses" -> VendorMemoryOps.lower(site),
    "Intel subgroup block reads and writes"                 -> IntelBlockOps.lower(site),
    "clock reads"                                           -> ClockOps.lower(site),
    "module-scope declarations the loader reads"            -> constants,
    "composite continuations the loader folds"              -> continuations
  )

  // SPV_INTEL_long_composites continuations fold into what they continue as the module loads; one left here follows
  // nothing it can continue
  private val continuations: PartialFunction[Instruction, Op] = {
    case instruction @ (_: Instruction.TypeStructContinuedINTEL | _: Instruction.ConstantCompositeContinuedINTEL |
        _: Instruction.SpecConstantCompositeContinuedINTEL | _: Instruction.CompositeConstructContinuedINTEL) =>
      Op.Fail(Fault.InvalidRequest(s"${instruction.opcode} does not follow the instruction it continues"))
  }

  // declarations outside the core grammar's declaration classes, whose ops never run; aliasing scopes only permit
  // optimisations
  private val constants: PartialFunction[Instruction, Op] = {
    case Instruction.ConstantFunctionPointerINTEL(_, _, _) | Instruction.AliasDomainDeclINTEL(_, _) |
        Instruction.AliasScopeDeclINTEL(_, _, _) | Instruction.AliasScopeListDeclINTEL(_, _) => Op.Next
    // SPV_INTEL_function_variants' conditional declarations, which the loader reads, or ignores where they only declare
    // what a module may use
    case Instruction.ConditionalCapabilityINTEL(_, _) | Instruction.ConditionalExtensionINTEL(_, _) |
        Instruction.ConditionalEntryPointINTEL(_, _, _, _, _) => Op.Next
    case Instruction.ConstantPipeStorage(_, _, _, _, _) => Op.Next
    case Instruction.SamplerImageAddressingModeNV(_)    => Op.Next
  }

  def unsupported(instruction: Instruction): Fault =
    Fault.Unsupported(s"${instruction.opcode} execution is not implemented")

  private def laneMoving(instruction: Instruction): Boolean = instruction match {
    case _: Instruction.Bitcast | _: Instruction.CompositeExtract | _: Instruction.CompositeInsert |
        _: Instruction.Load | _: Instruction.Store | _: Instruction.Phi | _: Instruction.Select => true
    case _ => false
  }

  private def usesWideInteger(program: VMProgram, instruction: Instruction): Boolean =
    instruction.operands.exists { operand =>
      operand.kind.category == OperandKind.Category.Id && {
        val typeId =
          if (operand.kind == OperandKind.IdResultType) Operand.id(operand)
          else program.valueType(Operand.id(operand))
        program.wideInteger(typeId)
      }
    }

  private def lower(site: Site, instruction: Instruction): Op = {
    val op = families(site).view.map(_._2.applyOrElse(instruction, _ => unmatched)).find(_ ne unmatched)
      .getOrElse(Op.Fail(unsupported(instruction)))
    if (laneMoving(instruction) || !usesWideInteger(site.program, instruction)) op
    else Op.Fail(Fault.Unsupported(s"${instruction.opcode} on a 128-bit integer is unsupported"))
  }
}
