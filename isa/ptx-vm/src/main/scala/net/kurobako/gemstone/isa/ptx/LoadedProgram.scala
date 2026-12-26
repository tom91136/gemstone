package net.kurobako.gemstone.isa.ptx

import Program.*
import cats.syntax.all.*
import java.util.concurrent.atomic.AtomicReference
import java.util.concurrent.locks.ReentrantLock
import net.kurobako.gemstone.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.collection.Vec.*
import net.kurobako.gemstone.concurrent.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.constraint.auto.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.isa.nvidia.*
import net.kurobako.gemstone.isa.nvidia.VMIR.*
import net.kurobako.gemstone.isa.ptx.Instruction as PTXInstruction
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.vm.*
import scala.annotation.tailrec

object LoadedProgram {
  case class Relocation(offset: Int >= 0, width: Int where Between[1, 8], symbol: NonEmpty[String], addend: Long)
  case class GlobalDefinition(size: Int > 0, initial: NonEmpty[Vec[Byte]], relocations: Vec[Relocation])

  /** The immutable product of linking a program. Kernels compiled before any global is bound do not depend on the
    * loading session, so every load of the same image shares them.
    */
  class Prepared(
      val module: VMCompiler.Module,
      val globals: Map[NonEmpty[String], GlobalDefinition]
  ) {
    val kernels: Memo[NonEmpty[String], Either[Fault, Kernel]] = Memo()
    val localSizes: Memo[NonEmpty[String], Option[Long]]       = Memo()
  }

  def load(
      program: Program,
      workgroups: Workgroups = Workgroups.Sequential,
      release: () => Unit = () => (),
      text: PTXInstruction => Option[String]
  ): Either[Fault, LoadedProgram] = prepare(program, text).map(from(_, workgroups, release))

  def from(prepared: Prepared, workgroups: Workgroups, release: () => Unit): LoadedProgram =
    LoadedProgram(prepared, workgroups, release)

  def prepare(program: Program, text: PTXInstruction => Option[String]): Either[Fault, Prepared] =
    Linker.link(program).flatMap(prepareLinked(_, text))

  private def prepareLinked(program: Program, text: PTXInstruction => Option[String]): Either[Fault, Prepared] =
    for {
      module  <- VMCompiler.module(program, text).leftMap(error => Fault.Unsupported(error.message))
      globals <- globalDefinitions(program.statements)
      _       <- globals.values.toVec.flatMap(_.relocations).traverse_ { relocation =>
        Either.cond(
          globals.contains(relocation.symbol) || module.functionTable.address(relocation.symbol).nonEmpty,
          (),
          Fault.InvalidRequest(s"PTX initialiser references unknown symbol '${relocation.symbol}'")
        )
      }
    } yield Prepared(module, globals)

  private def globalDefinitions(
      statements: Vec[Statement]
  ): Either[Fault, Map[NonEmpty[String], GlobalDefinition]] =
    statements.collect {
      case value: Statement.Data
          if value.addressSpace == DataAddressSpace.Global || value.addressSpace == DataAddressSpace.Const => value
    }.groupMapReduce(_.name)(identity)(Linker.preferDefinition(_, _)).values.toVec.traverse { declaration =>
      val Statement.Data(_, _, elementType, name, extent, initialiser) = declaration
      val count                                                        = extent match {
        case Extent.Scalar          => Right[Fault, Int > 0](1)
        case Extent.Sized(elements) => Right(elements)
        case Extent.Unsized         => initialiser.size.refine[Int > 0].left.map(_ =>
            Fault.Unsupported(s"PTX global '$name' has no defined extent")
          )
      }
      count.flatMap(globalDefinition(name, elementType, _, initialiser)).map(name -> _)
    }.map(_.toMap)

  // Initialiser decoding is a parser boundary and fails on the first malformed or unrepresentable scalar.
  @SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.return"))
  private def globalDefinition(
      name: NonEmpty[String],
      elementType: DataType,
      count: Int > 0,
      initialiser: Vec[Operand]
  ): Either[Fault, GlobalDefinition] = {
    val elementBytes = elementType.byteCount
    if (count > Int.MaxValue / elementBytes)
      return Left(Fault.InvalidRequest(
        s"PTX global '$name' exceeds the supported size"
      ))
    if (elementBytes > 8 && initialiser.nonEmpty)
      return Left(Fault.Unsupported(
        s"PTX global '$name' has an initialiser wider than 64 bits"
      ))

    if (initialiser.size > count)
      return Left(Fault.InvalidRequest(s"too many initialisers for PTX global '$name'"))
    val size  = elementBytes * count
    val bytes = Array.ofDim[Byte](size)
    if (initialiser.isEmpty) return Right(GlobalDefinition(size, Vec.from(bytes).unsafe, Vec.empty))
    val scalarWidth     = elementBytes.unsafe[Int in 1 ~ 8]
    val relocations     = Vec.newBuilder[Relocation]
    var index: Int >= 0 = 0
    while (index < initialiser.size) {
      val operand = initialiser(index)
      val offset  = index * elementBytes
      val bits    = operand match {
        case Operand.Immediate(raw)                 => initialiserBits(raw, elementType)
        case Operand.Negate(Operand.Immediate(raw)) =>
          initialiserBits(s"-$raw", elementType)
        case _ => None
      }
      bits match {
        case Some(value) =>
          var byte = 0
          while (byte < elementBytes) {
            bytes(offset.raw + byte) = (value >>> (byte * 8)).toByte
            byte += 1
          }
        case None =>
          initialiserAddress(operand) match {
            case Some((symbol, addend)) if elementType.kind != 'f' =>
              relocations += Relocation(
                offset = offset,
                width = scalarWidth,
                symbol = symbol,
                addend = addend
              )
            case _ => return Left(Fault.InvalidRequest(s"invalid initialiser '$operand' for PTX global '$name'"))
          }
      }
      index += 1
    }
    Right(GlobalDefinition(size, Vec.from(bytes).unsafe, relocations.result()))
  }

  private def initialiserAddress(operand: Operand): Option[(NonEmpty[String], Long)] = operand match {
    case Operand.Symbol(name)                         => Some((name, 0L))
    case Operand.GenericAddress(symbol)               => initialiserAddress(symbol)
    case Operand.Add(base, Operand.Immediate(offset)) =>
      for {
        address <- initialiserAddress(base)
        value   <- initialiserBits(offset, DataType.U64)
      } yield (address._1, address._2 + value)
    case Operand.Subtract(base, Operand.Immediate(offset)) =>
      for {
        address <- initialiserAddress(base)
        value   <- initialiserBits(offset, DataType.U64)
      } yield (address._1, address._2 - value)
    case _ => None
  }

  private def initialiserBits(raw: NonEmpty[String], elementType: DataType): Option[Long] =
    NumericLiteral.initialiser(raw, elementType.kind, elementType.widthBits)
}

class LoadedProgram private (prepared: LoadedProgram.Prepared, workgroups: Workgroups, release: () => Unit)
    extends Backend.Program {
  private val module  = prepared.module
  private val globals = prepared.globals

  private case class CompilationState(
      globalAddresses: Map[NonEmpty[String], GuestAddress],
      kernels: Map[NonEmpty[String], Either[Fault, Kernel]]
  )

  private val bindingLock      = ReentrantLock()
  private val compilationState = AtomicReference(CompilationState(Map.empty, Map.empty))

  override val symbols: Either[Fault, ProgramSymbols] =
    globals.toVec.sortBy(_._1).traverse((name, definition) =>
      GlobalSymbol.validated(name, None, definition.size.widen[Long >= 0], Vec.empty).leftMap(Fault.InvalidRequest(_))
    ).map(globalMetadata =>
      ProgramSymbols(module.entries.keys.toVec.sorted.map(name => KernelSymbol(name, name)), globalMetadata)
    )

  override def kernel(name: NonEmpty[String]): Either[Fault, KernelMetadata] =
    module.entries.get(name).toRight(Fault.NotFound(s"PTX kernel '$name' is not present"))
      .flatMap(entry =>
        VMCompiler.parameterLayout(entry.parameters).map(entry -> _)
          .leftMap(error => Fault.InvalidProgram(error.message))
      )
      .flatMap { (entry, layout) =>
        val parameters = layout.map(parameter =>
          KernelMetadata.Parameter(
            parameter.widthBytes,
            parameter.offset,
            if (parameter.pointer) KernelMetadata.ParameterKind.Allocation else KernelMetadata.ParameterKind.Scalar,
            containsPointers = false
          )
        )
        val blockSize = layout.lastOption.fold(0L)(parameter => parameter.offset.toLong + parameter.widthBytes)
        for {
          size   <- boundedSize(blockSize, "argument block size")
          shared <- module.sharedLayouts.get(name).traverse(kernelShared =>
            boundedSize(kernelShared.extent, "shared size")
          )
          constant   <- boundedSize(module.constExtent, "const size")
          local      <- prepared.localSizes.get(name)(localSize(name)).traverse(boundedSize(_, "local size"))
          maxThreads <- VMCompiler.maxThreadsDirective(entry.directives).leftMap(error =>
            Fault.InvalidProgram(error.message)
          )
          metadata <- KernelMetadata.validated(
            size,
            parameters.nonNegativeSize,
            parameters,
            sharedSizeBytes = shared,
            constSizeBytes = Some(constant),
            localSizeBytes = local,
            maxThreadsPerWorkGroup = maxThreads
          ).leftMap(Fault.InvalidRequest(_))
        } yield metadata
      }

  private def boundedSize(bytes: Long, what: String): Either[Fault, Int >= 0] =
    Either.cond(
      bytes <= Int.MaxValue.toLong,
      bytes.toInt.unsafe[Int >= 0],
      Fault.InvalidRequest(s"PTX $what exceeds the supported range: $bytes")
    )

  private def localSize(name: NonEmpty[String]): Option[Long] = {
    val placeholders = globals.keys.map(_ -> GuestAddress(0L)).toMap
    VMCompiler.compile(module, name, placeholders).toOption.flatMap { kernel =>
      val routine = kernel.entry.routine
      routine.calleeBytes.map(routine.staticBytes + _)
    }
  }

  override def global(
      name: NonEmpty[String]
  ): Either[Fault, ProgramGlobal] =
    globals.get(name).toRight(Fault.NotFound(
      s"PTX global '$name' is not present"
    )).flatMap { definition =>
      ProgramGlobal.validated(
        definition.size.widen[Long >= 0],
        definition.initial.toVec
      ).left.map(Fault.InvalidRequest(_))
    }

  override def bindGlobal(
      name: NonEmpty[String],
      binding: GlobalBinding,
      addresses: AddressSpace
  ): Either[Fault, Unit] =
    bindingLock.withLock {
      for {
        _       <- globals.get(name).toRight(Fault.NotFound(s"PTX global '$name' is not present"))
        address <- addresses.address(binding.region, binding.offset)
        previous = compilationState.get().globalAddresses
        first <- GlobalBinding.rebind(name, previous.get(name), address)
        _     <- if (!first) Right(())
        else {
          val bound = previous.updated(name, address)
          globals.toVec.traverse_ { case (source, value) =>
            value.relocations.traverse_ { relocation =>
              val target =
                bound.get(relocation.symbol).map(_.raw).orElse(module.functionTable.address(relocation.symbol))
              (bound.get(source), target) match {
                case (Some(destination), Some(targetAddress)) if source == name || relocation.symbol == name =>
                  addresses.writeValue(
                    destination.offset(relocation.offset.toLong),
                    targetAddress + relocation.addend,
                    relocation.width
                  )
                case _ => Right(())
              }
            }
          }.map { _ =>
            compilationState.updateAndGet(state => state.copy(globalAddresses = bound, kernels = Map.empty))
            ()
          }
        }
      } yield ()
    }

  override def build(name: NonEmpty[String]): Either[Fault, Unit] = compiled(name).map(_ => ())

  override def execute(task: KernelTask, context: TaskContext): Either[Fault, Unit] =
    compiled(task.kernelName).flatMap(VMKernelLaunch.execute(_, KernelLaunch(task, context, workgroups)))

  override def close(): Unit = release()

  @tailrec
  private def compiled(name: NonEmpty[String]): Either[Fault, Kernel] = {
    val state = compilationState.get()
    state.kernels.get(name) match {
      case Some(kernel) => kernel
      case None         =>
        def lower(addresses: Map[NonEmpty[String], GuestAddress]) =
          VMCompiler.compile(module, name, addresses).leftMap(error => Fault.InvalidProgram(error.message))
        val kernel = module.entries.get(name).toRight(Fault.NotFound(s"PTX kernel '$name' is not present")).flatMap(_ =>
          if (state.globalAddresses.isEmpty) prepared.kernels.get(name)(lower(Map.empty))
          else lower(state.globalAddresses)
        )
        val updated = state.copy(kernels = state.kernels.updated(name, kernel))
        if (compilationState.compareAndSet(state, updated)) kernel else compiled(name)
    }
  }
}
