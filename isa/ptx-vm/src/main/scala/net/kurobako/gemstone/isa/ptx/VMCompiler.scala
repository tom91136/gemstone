package net.kurobako.gemstone.isa.ptx

import Program.*
import cats.syntax.all.*
import net.kurobako.gemstone.binary.Widths.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.collection.Vec.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.nvidia.*
import net.kurobako.gemstone.isa.nvidia.VMIR.{Instruction as _, Parameter as _, *}
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.text.{SourceError as SyntaxError, *}
import net.kurobako.gemstone.vm.LaunchGeometry.*
import scala.collection.mutable

private object VMCompiler {
  private val VectorComponentAliases = Vec(Vec("x", "r"), Vec("y", "g"), Vec("z", "b"), Vec("w", "a"))

  /** The architecture a module without `.target` is lowered for, where an instruction's arithmetic depends on it. */
  private val DefaultArchitecture: Int = 89

  import Lowering.*

  enum SourceError derives CanEqual {
    case Syntax(error: SyntaxError)
    case MissingEntry
    case Compilation(error: Error)

    def message: NonEmpty[String] = this match {
      case Syntax(error)      => error.diagnostic
      case MissingEntry       => "missing .entry declaration"
      case Compilation(error) => error.message
    }
  }

  /** Shared storage of one kernel: the address of each variable by declaring routine (`None` for module scope), and the
    * bytes before any dynamic launch allocation.
    */
  case class KernelShared(addresses: Map[Option[NonEmpty[String]], Map[NonEmpty[String], Long]], extent: Long)

  /** Program-wide facts shared by every kernel compiled from one linked module. Each entry has its own shared layout
    * from the base of the shared window, holding the variables of the routines it reaches and the module-scope
    * variables they name, with dynamic shared storage after every sized variable.
    */
  case class Module(
      entries: Map[NonEmpty[String], Statement.Entry],
      functions: Map[NonEmpty[String], Statement.Function],
      functionTable: FunctionTable,
      sharedLayouts: Map[NonEmpty[String], KernelShared],
      constExtent: Long,
      initialisedFunctions: Vec[NonEmpty[String]],
      architecture: Int,
      text: Instruction => Option[String]
  )

  /** The architecture the first `.target` names; some arithmetic differs between architectures. */
  private def architecture(program: Program): Int = program.statements.collectFirst {
    case Statement.Directive(path, arguments, _, _) if path.raw == Vec("target") =>
      Target.declared(arguments.map(_.operand))
  }.flatten.fold(DefaultArchitecture)(_.raw)

  def module(program: Program, text: Instruction => Option[String] = _ => None): Either[Error, Module] = {
    val entries = program.statements.collect { case entry: Statement.Entry => entry }
      .groupMapReduce(_.name)(identity)(Linker.preferDefinition(_, _))
    val functions = program.statements.collect { case function: Statement.Function => function }
      .groupMapReduce(_.name)(identity)(Linker.preferDefinition(_, _))
    val table  = FunctionTable(functions.keySet ++ entries.keySet)
    val module = program.statements.collect {
      case value: Statement.Data if value.addressSpace == DataAddressSpace.Shared => value
    }.groupMapReduce(_.name)(identity)(Linker.preferDefinition(_, _)).values.toVec.sortBy(_.name.raw)
    val routines = (entries.view.mapValues(_.body) ++ functions.view.mapValues(_.body)).map((name, body) =>
      name -> RoutineShared(
        body.fold(Vec.empty[Statement.Data])(sharedDeclarations(_)),
        body.fold(Set.empty[NonEmpty[String]])(referencedSymbols(_).toSet)
      )
    ).toMap
    val initialised = program.statements.collect {
      case value: Statement.Data if value.addressSpace != DataAddressSpace.Shared => value.initialiser
    }.flatten.flatMap(expressionSymbols(_)).filter(table.address(_).nonEmpty).distinct
    entries.keys.toVec.traverse(entry =>
      SharedLayout(entry, initialised.toSet, module, routines).map(entry -> _)
    ).map(layouts =>
      Module(entries, functions, table, layouts.toMap, constExtent(program), initialised, architecture(program), text)
    )
  }

  private case class RoutineShared(declarations: Vec[Statement.Data], references: Set[NonEmpty[String]])

  /** Every symbol an instruction operand names, including memory operands. */
  private def operandSymbols(operand: Operand): Vec[NonEmpty[String]] = operand match {
    case Operand.Symbol(name)               => Vec(name)
    case Operand.GenericAddress(symbol)     => operandSymbols(symbol)
    case Operand.Add(left, right)           => operandSymbols(left) ++ operandSymbols(right)
    case Operand.Subtract(left, right)      => operandSymbols(left) ++ operandSymbols(right)
    case Operand.Index(base, index)         => operandSymbols(base) ++ operandSymbols(index)
    case Operand.WithPredicate(base, guard) => operandSymbols(base) ++ operandSymbols(guard)
    case Operand.Qualified(base, _)         => operandSymbols(base)
    case Operand.Negate(value)              => operandSymbols(value)
    case Operand.Not(value)                 => operandSymbols(value)
    case Operand.VectorLiteral(items)       => items.flatMap(operandSymbols(_))
    case Operand.Parenthesized(items)       => items.flatMap(operandSymbols(_))
    case Operand.Address(items)             => items.flatMap(operandSymbols(_))
    case _                                  => Vec.empty[NonEmpty[String]]
  }

  private def referencedSymbols(body: Vec[Statement]): Vec[NonEmpty[String]] = body.flatMap {
    case Statement.Block(nested)            => referencedSymbols(nested)
    case Statement.Instruction(instruction) => instruction.operands.flatMap(operandSymbols(_))
    case _                                  => Vec.empty[NonEmpty[String]]
  }

  /** Symbols used as values in an expression. Memory operands and call argument lists name storage rather than use its
    * address, so they are not descended.
    */
  private def expressionSymbols(operand: Operand): Vec[NonEmpty[String]] = operand match {
    case Operand.Symbol(name)           => Vec(name)
    case Operand.GenericAddress(symbol) => expressionSymbols(symbol)
    case Operand.Add(left, right)       => expressionSymbols(left) ++ expressionSymbols(right)
    case Operand.Subtract(left, right)  => expressionSymbols(left) ++ expressionSymbols(right)
    case Operand.Qualified(base, _)     => expressionSymbols(base)
    case Operand.VectorLiteral(items)   => items.flatMap(expressionSymbols(_))
    case _                              => Vec.empty[NonEmpty[String]]
  }

  /** Names introduced by the arguments of a declaration directive such as `.reg` or `.param`. */
  private def declaredOperandNames(operand: Operand): Vec[NonEmpty[String]] = operand match {
    case Operand.Register(name, _)    => Vec(name)
    case Operand.Symbol(name)         => Vec(name)
    case Operand.Index(base, _)       => declaredOperandNames(base)
    case Operand.Qualified(base, _)   => declaredOperandNames(base)
    case Operand.VectorLiteral(items) => items.flatMap(declaredOperandNames(_))
    case Operand.Parenthesized(items) => items.flatMap(declaredOperandNames(_))
    case _                            => Vec.empty[NonEmpty[String]]
  }

  private def sharedDeclarations(body: Vec[Statement]): Vec[Statement.Data] = body.flatMap {
    case Statement.Block(nested)                                                => sharedDeclarations(nested)
    case value: Statement.Data if value.addressSpace == DataAddressSpace.Shared => Vec(value)
    case _                                                                      => Vec.empty[Statement.Data]
  }.distinctBy(_.name)

  private def alignment(declaration: Statement.Data): Long =
    declaration.qualifiers.collectFirst { case DeclarationQualifier.Alignment(bytes) => bytes.toLong }
      .getOrElse(declaration.elementType.widthBits.toLong / 8L)

  private def elementCount(declaration: Statement.Data): Long = declaration.extent match {
    case Extent.Scalar          => 1L
    case Extent.Sized(elements) => elements.toLong
    case Extent.Unsized         => declaration.initialiser.size.max(1).toLong
  }

  private def extentBytes(declaration: Statement.Data): Long =
    elementCount(declaration) * declaration.elementType.byteCount

  private def constExtent(program: Program): Long = {
    val declarations = program.statements.collect {
      case value: Statement.Data if value.addressSpace == DataAddressSpace.Const => value
    }
    val winners = declarations.groupMapReduce(_.name)(identity)(Linker.preferDefinition(_, _))
    declarations.map(_.name).distinct.foldLeft(0L) { (end, name) =>
      val declaration = winners(name)
      end.alignUp(alignment(declaration)) + extentBytes(declaration)
    }
  }

  private object SharedLayout {
    private val DynamicAlignment = 16L

    def apply(
        entry: NonEmpty[String],
        roots: Set[NonEmpty[String]],
        module: Vec[Statement.Data],
        routines: Map[NonEmpty[String], RoutineShared]
    ): Either[Error, KernelShared] = {
      val reachable = Iterator.iterate((Set.empty[NonEmpty[String]], Vec(entry) ++ roots.toVec)) { (seen, pending) =>
        val fresh = pending.filter(name => routines.contains(name) && !seen(name)).distinct
        (seen ++ fresh, fresh.flatMap(routines(_).references.toVec))
      }.dropWhile(_._2.nonEmpty).next()._1
      val referenced = reachable.flatMap(routines(_).references)
      val owners     = (entry +: reachable.excl(entry).toVec.sortBy(_.raw)).map(name =>
        Some(name) -> routines(name).declarations
      ) :+
        (None -> module.filter(value => referenced(value.name)))
      val sized   = owners.flatMap((owner, values) => values.filter(_.extent != Extent.Unsized).map(owner -> _))
      val dynamic = owners.flatMap((owner, values) => values.filter(_.extent == Extent.Unsized).map(owner -> _))
      sized.foldLeft[Either[Error, (Long, Vec[(Option[NonEmpty[String]], NonEmpty[String], Long)])]](
        Right((VMAddressSpace.SharedBase, Vec.empty))
      ) { case (layout, (owner, declaration)) =>
        layout.flatMap { (next, placed) =>
          val address = next.alignUp(alignment(declaration))
          val end     = address + extentBytes(declaration)
          Either.cond(
            end <= VMAddressSpace.SharedBase + VMAddressSpace.WindowBytes,
            (end, placed :+ (owner, declaration.name, address)),
            Error.Invalid(s"shared declaration '${declaration.name}' exceeds the shared address aperture")
          )
        }
      }.flatMap { (next, placed) =>
        val base = next.alignUp(dynamic.map((_, value) => alignment(value)).maxOption.fold(1L)(_.max(DynamicAlignment)))
        Either.cond(
          dynamic.isEmpty || base < VMAddressSpace.SharedBase + VMAddressSpace.WindowBytes,
          KernelShared(
            (placed ++ dynamic.map((owner, declaration) => (owner, declaration.name, base)))
              .groupMap(_._1)(placement => placement._2 -> placement._3).view.mapValues(_.toMap).toMap,
            (if (dynamic.isEmpty) next else base) - VMAddressSpace.SharedBase
          ),
          Error.Invalid("dynamic shared storage exceeds the shared address aperture")
        )
      }
    }
  }

  def compile(source: String, text: Instruction => Option[String] = _ => None): Either[SourceError, Kernel] =
    Parser.parse(source).leftMap(SourceError.Syntax(_)).flatMap { program =>
      program.statements.collectFirst { case entry: Statement.Entry if entry.body.nonEmpty => entry.name }
        .toRight(SourceError.MissingEntry)
        .flatMap(entry =>
          module(program, text).flatMap(compile(_, entry, Map.empty)).leftMap(SourceError.Compilation(_))
        )
    }

  /** Kernel parameters in declaration order with their ABI offsets in the parameter block. */
  def parameterLayout(parameters: Vec[Parameter]): Either[Error, Vec[KernelParameter]] =
    parameters.foldLeft[Either[Error, (Long, Vec[KernelParameter])]](Right(0L -> Vec.empty)) {
      case (layout, parameter) =>
        for {
          (offset, placed) <- layout
          width            <- parameterWidth(parameter)
          alignment = parameter.qualifiers.collectFirst { case DeclarationQualifier.Alignment(bytes) => bytes }
            .getOrElse(width).toLong
          start = offset.alignUp(alignment)
          end   = start + width.toLong
          _ <- Either.cond(
            end <= Int.MaxValue.toLong,
            (),
            Error.Invalid(s"kernel parameter ${parameter.name} layout exceeds the supported range")
          )
          pointer = parameter.qualifiers.contains(DeclarationQualifier.Attribute("ptr"))
        } yield end -> (placed :+ KernelParameter(parameter.name, start.toInt.unsafe[Int >= 0], width, pointer))
    }.map(_._2)

  private def parameterWidth(parameter: Parameter): Either[Error, Int > 0] =
    parameter.dimensions.foldLeft[Either[Error, Long]](Right(parameter.elementType.byteCount.toLong)) {
      (width, dimension) =>
        for {
          current  <- width
          elements <- dimension.toRight(Error.Invalid(s"kernel parameter ${parameter.name} has an unsized dimension"))
            .flatMap(operand => NumericLiteral.immediate(operand).toRight(Error.Invalid(s"invalid dimension $operand")))
          _ <- Either.cond(
            elements > 0 && current <= Int.MaxValue.toLong / elements,
            (),
            Error.Invalid(s"kernel parameter ${parameter.name} has an invalid array dimension: $elements")
          )
        } yield current * elements
    }.flatMap(_.toInt.refine[Int > 0].left.map(_ => Error.Invalid(s"kernel parameter ${parameter.name} is too wide")))

  private def directiveArguments(directives: Vec[Statement.Directive], name: String) =
    directives.collectFirst {
      case Statement.Directive(path, arguments, _, _) if path.raw == Vec(name) => arguments
    }

  /** The cluster shape `.reqnctapercluster` requires; `.explicitcluster` alone leaves the shape to the launch. */
  private def clusterDirectives(directives: Vec[Statement.Directive]): Either[Error, Option[Dimensions]] =
    directiveArguments(directives, "reqnctapercluster").traverse { arguments =>
      arguments.traverse(argument => NumericLiteral.immediate(argument.operand)).flatMap {
        case Vec(x, y, z) if x > 0 && y > 0 && z > 0 && x * y * z <= VMInterpreter.ClusterLimit =>
          Some(Dimensions(x.toInt.unsafe[Int > 0], y.toInt.unsafe[Int > 0], z.toInt.unsafe[Int > 0]))
        case _ => None
      }.toRight(Error.Invalid("invalid .reqnctapercluster cluster shape"))
    }

  /** The thread count `.maxntid` bounds a launch to: the product of its one to three dimensions. */
  def maxThreadsDirective(directives: Vec[Statement.Directive]): Either[Error, Option[Int > 0]] =
    directiveArguments(directives, "maxntid").traverse { arguments =>
      arguments.traverse(argument => NumericLiteral.immediate(argument.operand)).flatMap { dimensions =>
        Option.when(dimensions.nonEmpty && dimensions.size <= 3 && dimensions.forall(_ > 0)) {
          dimensions.foldLeft(Option(1L))((product, dimension) =>
            product.filter(_ <= Int.MaxValue).map(_ * Math.min(dimension, Int.MaxValue.toLong + 1))
          )
        }.flatten.filter(_ <= Int.MaxValue).map(_.toInt.unsafe[Int > 0])
      }.toRight(Error.Invalid("invalid .maxntid thread bound"))
    }

  private case class CallNode(
      staticBytes: Long,
      directCalls: Set[NonEmpty[String]],
      indirectCall: Boolean,
      addressTaken: Set[NonEmpty[String]]
  )

  private val IndirectTargetBytes = 8L

  /** One kernel compilation: lowers the entry and every routine it can reach. */
  class KernelCompilation(
      val module: Module,
      val shared: KernelShared,
      val globals: Map[NonEmpty[String], GuestAddress]
  ) {
    private val pending   = mutable.Queue.empty[NonEmpty[String]]
    private val seen      = mutable.Set.empty[NonEmpty[String]]
    private val functions = mutable.LinkedHashMap.empty[NonEmpty[String], DeviceFunction]
    private val entries   = mutable.LinkedHashMap.empty[NonEmpty[String], Entry]
    private val nodes     = mutable.LinkedHashMap.empty[NonEmpty[String], CallNode]

    def reference(name: NonEmpty[String]): Unit = if (seen.add(name)) pending.enqueue(name)

    def record(routine: Routine, scope: Scope): Unit =
      nodes(routine.name) = CallNode(
        routine.staticBytes,
        scope.directCalls.toSet,
        scope.hasIndirectCall,
        scope.addressTaken.toSet
      )

    def calleeBytes(root: NonEmpty[String]): Option[Long >= 0] = {
      val targets = nodes.values.flatMap(_.addressTaken).filter(target => nodes.contains(target)).toList
      val memo    = mutable.HashMap.empty[NonEmpty[String], Option[Long]]

      def reach(name: NonEmpty[String], active: Set[NonEmpty[String]]): Option[Long] =
        if (active.contains(name)) None
        else
          memo.getOrElseUpdate(
            name, {
              val node    = nodes(name)
              val callees = node.directCalls.toList.map(_ -> 0L) ++
                (if (node.indirectCall) targets.map(_ -> IndirectTargetBytes) else Nil)
              val deepest = callees.foldLeft(Option(0L)) { case (best, (callee, overhead)) =>
                for {
                  b <- best
                  c <- reach(callee, active + name)
                } yield b.max(c + overhead)
              }
              deepest.map(_ + node.staticBytes)
            }
          )

      reach(root, Set.empty).map(total => (total - nodes(root).staticBytes).unsafe[Long >= 0])
    }

    // Fail on the first invalid callee while draining the reachable call graph.
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    def lowerReachable(): Either[Error, (Map[NonEmpty[String], DeviceFunction], Map[NonEmpty[String], Entry])] = {
      var failure: Option[Error] = None
      while (pending.nonEmpty && failure.isEmpty) {
        val name    = pending.dequeue()
        val lowered = module.functions.get(name) match {
          case Some(function) if function.body.nonEmpty => lowerFunction(function, this).map(functions(name) = _)
          case Some(_)                                  => Right(())
          case None                                     =>
            module.entries.get(name).filter(_.body.nonEmpty).traverse_(entry =>
              lowerEntry(entry, this).map(entries(name) = _)
            )
        }
        failure = lowered.left.toOption
      }
      failure.toLeft(functions.toMap -> entries.toMap)
    }
  }

  def compile(module: Module, entry: NonEmpty[String], globals: Map[NonEmpty[String], GuestAddress])
      : Either[Error, Kernel] =
    for {
      declaration <- module.entries.get(entry).toRight(Error.Invalid(s"missing entry $entry"))
      shared      <- module.sharedLayouts.get(entry).toRight(Error.Invalid(s"missing entry $entry"))
      compilation = KernelCompilation(module, shared, globals)
      _           = module.initialisedFunctions.foreach(compilation.reference(_))
      root                 <- lowerEntry(declaration, compilation)
      cluster              <- clusterDirectives(declaration.directives)
      (functions, entries) <- compilation.lowerReachable()
    } yield Kernel(
      root.copy(routine = root.routine.copy(calleeBytes = compilation.calleeBytes(root.routine.name))),
      "PTX",
      functions,
      entries,
      module.functionTable,
      cluster,
      staticSharedBytes = shared.extent.unsafe[Long >= 0],
      independentThreads = module.architecture >= 70
    )

  private def lowerEntry(entry: Statement.Entry, compilation: KernelCompilation): Either[Error, Entry] =
    for {
      _          <- clusterDirectives(entry.directives)
      body       <- entry.body.toRight(Error.Invalid(s"entry ${entry.name} has no body"))
      parameters <- parameterLayout(entry.parameters)
      routine    <- lowerRoutine(
        entry.name,
        body,
        parameters.map(parameter => parameter.name -> (VMAddressSpace.ParameterBase + parameter.offset)).toMap,
        Vec.empty,
        Vec.empty,
        compilation
      )
    } yield Entry(routine._1, parameters)

  private def lowerFunction(
      function: Statement.Function,
      compilation: KernelCompilation
  ): Either[Error, DeviceFunction] =
    for {
      body    <- function.body.toRight(Error.Invalid(s"function ${function.name} has no body"))
      _       <- (function.parameters ++ function.returnParameters).traverse_(parameterWidth(_))
      lowered <- lowerRoutine(
        function.name,
        body,
        Map.empty,
        function.parameters,
        function.returnParameters,
        compilation
      )
      (routine, scope) = lowered
      parameters <- function.parameters.traverse(parameter => scope.parameter(parameter.name))
      returns    <- function.returnParameters.traverse(parameter => scope.parameter(parameter.name))
    } yield DeviceFunction(routine, parameters, returns)

  /** Frame-local offsets of `.local` variables followed by the parameters whose address is taken. */
  private def frameLocals(statements: Vec[Statement], spilled: Vec[Parameter])
      : Either[Error, (Map[NonEmpty[String], Long], Int >= 0)] =
    spilled.traverse { parameter =>
      parameterWidth(parameter).map { width =>
        val alignment = parameter.qualifiers.collectFirst { case DeclarationQualifier.Alignment(bytes) => bytes.raw }
          .getOrElse(parameter.elementType.byteCount.raw)
        (parameter.name, alignment.toLong, width.toLong)
      }
    }.flatMap { spills =>
      val data = statements.collect {
        case value: Statement.Data if value.addressSpace == DataAddressSpace.Local =>
          (value.name, alignment(value), extentBytes(value))
      }
      val (offsets, end) = (data ++ spills).foldLeft(Map.empty[NonEmpty[String], Long] -> 0L) {
        case ((offsets, next), (name, alignment, size)) =>
          val address = next.alignUp(alignment)
          (offsets.updated(name, address), address + size)
      }
      Option.when(end <= Int.MaxValue.toLong)(end.toInt).flatMap(_.refine[Int >= 0].toOption)
        .toRight(Error.Invalid("local storage exceeds the supported range")).map(offsets -> _)
    }

  /** Function parameters used as a value rather than through `[name]`: PTX copies these to the stack and their address
    * is a `.local` address.
    */
  private def addressTaken(statements: Vec[Statement], parameters: Vec[Parameter]): Vec[Parameter] = {
    val names = statements.flatMap {
      case Statement.Instruction(instruction) => instruction.operands.flatMap(expressionSymbols(_))
      case _                                  => Vec.empty[NonEmpty[String]]
    }.toSet
    parameters.filter(parameter => names(parameter.name))
  }

  /** Copies between a spilled parameter and its stack slot in at most 8-byte parts. */
  private enum Spill derives CanEqual { case ToStack, FromStack }

  private def spillCopy(parameter: Parameter, direction: Spill)(using
      scope: Scope
  )
      : Either[Error, Vec[VMIR.Instruction]] =
    for {
      width     <- parameterWidth(parameter)
      slot      <- scope.parameter(parameter.name)
      temporary <- scope.register(Operand.Register("spill temporary", None))
      local     <- scope.spilledParameter(parameter.name).toRight(Error.Invalid(s"${parameter.name} is not spilled"))
    } yield {
      val parts = Vec.from(Iterator.unfold(0) { offset =>
        Vec[ScalarBitWidth](64, 32, 16, 8).find(_.raw / 8 <= width - offset).map(part =>
          (offset.unsafe[Int >= 0], part) -> (offset + part / 8)
        )
      })
      parts.flatMap { (offset, part) =>
        val stack = Value.Address(Value.FrameBase, local + offset)
        if (direction == Spill.ToStack)
          Vec(
            VMIR.Instruction.LoadParameter(Vec(temporary), slot, offset, part, false),
            VMIR.Instruction.Store(stack, Value.Register(temporary), part, MemoryAccess.Local)
          )
        else
          Vec(
            VMIR.Instruction.Load(temporary, stack, part, signed = false, MemoryAccess.Local),
            VMIR.Instruction.StoreParameter(slot, offset, Value.Register(temporary), part)
          )
      }
    }

  /** The labels each `.branchtargets` list names. */
  def branchTargets(statements: Vec[Statement]): Map[NonEmpty[String], Vec[NonEmpty[String]]] =
    statements.zip(statements.drop(1)).collect {
      case (Statement.Label(name), Statement.Directive(path, arguments, _, _)) if path.raw == Vec("branchtargets") =>
        name -> arguments.collect { case DirectiveArgument(_, Operand.Symbol(label)) => label }
    }.toMap

  /** `brx.idx` as one jump: each lane takes the label its index selects, and an index outside the list, whose behaviour
    * PTX leaves undefined, falls through.
    */
  private def indexedBranch(
      index: Operand,
      table: NonEmpty[String],
      guard: Option[Predication],
      tables: Map[NonEmpty[String], Vec[NonEmpty[String]]]
  )(using scope: Scope): Either[Error, VMAssembler.Statement] =
    for {
      labels    <- tables.get(table).toRight(Error.Invalid(s"brx.idx names no .branchtargets list $table"))
      selector  <- scope.value(index)
      predicate <- guard.traverse(value => scope.predicate(value.operand).map(ExecutionPredicate(_, value.negated)))
    } yield VMAssembler.Statement.BranchTable(selector, labels, predicate)

  private def lowerRoutine(
      name: NonEmpty[String],
      body: Vec[Statement],
      kernelParameters: Map[NonEmpty[String], Long],
      inputs: Vec[Parameter],
      returns: Vec[Parameter],
      compilation: KernelCompilation
  ): Either[Error, (Routine, Scope)] = {
    val names = (inputs ++ returns).map(_.name)
    for {
      scoped <- flattenScoped(body, kernelParameters.keySet ++ names)
      tables = branchTargets(scoped)
      flat   = scoped.filter {
        case Statement.Directive(path = path) => path.raw != Vec("branchtargets")
        case _                                => true
      }
      spilled = addressTaken(flat, inputs ++ returns)
      (locals, bytes) <- frameLocals(flat, spilled)
      _ <- flat.collectFirst { case Statement.UnsupportedInstruction(opcode, operands, modifiers, predication) =>
        val qualified = (opcode +: modifiers.map(_.name.raw)).mkString(".")
        val rendered  = predication.fold("")(value => s"$value ") + qualified +
          (if (operands.isEmpty) "" else operands.mkString(" ", ", ", "")) + ";"
        Error.Unsupported(rendered.unsafe[NonEmpty[String]], "instruction is not implemented")
      }.toLeft(())
      scope = Scope(
        compilation.module.functionTable,
        compilation.module.functions.filter(_._2.body.nonEmpty).keySet,
        compilation.globals,
        kernelParameters,
        (names ++ declaredParameters(flat)).toSet,
        spilled.map(_.name).toSet,
        locals,
        compilation.shared.addresses.getOrElse(None, Map.empty) ++
          compilation.shared.addresses.getOrElse(Some(name), Map.empty),
        declaredRegisters(flat),
        compilation.module.architecture
      )
      ordinals = flat.scanLeft(0L) {
        case (count, Statement.Instruction(_)) => count + 1
        case (count, _)                        => count
      }.dropRight(1)
      schedule = Reconvergence.schedule(flat, tables)
      lowered <- flat.zip(ordinals).zipWithIndex.traverse { case ((statement, ordinal), index) =>
        lowerStatement(statement, ordinal, tables, compilation.module.text)(using scope).map(retarget(
          _,
          schedule.retargets.get(index)
        ))
      }
      added <- convergence(schedule)(using scope)
      statements = lowered.zipWithIndex.flatMap((statements, index) =>
        added.getOrElse(index, Vec.empty[VMAssembler.Statement]) ++ statements
      ) ++ added.getOrElse(lowered.size, Vec.empty[VMAssembler.Statement])
      spillIn  <- inputs.intersect(spilled).flatTraverse(spillCopy(_, Spill.ToStack)(using scope))
      spillOut <- returns.intersect(spilled).flatTraverse(spillCopy(_, Spill.FromStack)(using scope))
      program  <- VMAssembler.assemble(spillIn.map(VMAssembler.Statement.Execute(_)) ++ statements.flatMap {
        case VMAssembler.Statement.Execute(VMIR.Instruction.Return, predication) =>
          spillOut.map(VMAssembler.Statement.Execute(_, predication)) :+
            VMAssembler.Statement.Execute(VMIR.Instruction.Return, predication)
        case statement => Vec(statement)
      }).leftMap(Error.Invalid(_))
    } yield {
      scope.directCalls.foreach(compilation.reference(_))
      scope.addressTaken.foreach(compilation.reference(_))
      val routine = Routine(
        name = name,
        program = program,
        registerCount = scope.registerCount,
        predicateCount = scope.predicateCount,
        localBytes = bytes,
        predicateNames = scope.predicateNames,
        registerNames = scope.registerNames,
        registerUnits = scope.registerUnits
      )
      compilation.record(routine, scope)
      routine -> scope
    }
  }

  private def lowerStatement(
      statement: Statement,
      ordinal: Long,
      tables: Map[NonEmpty[String], Vec[NonEmpty[String]]],
      text: Instruction => Option[String]
  )(using Scope): Either[Error, Vec[VMAssembler.Statement]] = {
    def source(instruction: Instruction): VMAssembler.Statement =
      VMAssembler.Statement.Source(ordinal.unsafe[Long >= 0], text(instruction), order = VMMemoryOrder.of(instruction))
    statement match {
      case Statement.Label(label) => Right(Vec(VMAssembler.Statement.Label(label)))
      case Statement.Instruction(instruction @ Instruction(Form.BrxIdx(index, Operand.Symbol(table)), _, guard)) =>
        indexedBranch(index, table, guard, tables).map(branch => Vec(source(instruction), branch))
      case Statement.Instruction(instruction) =>
        lowerInstruction(instruction).map(source(instruction) +: _).leftMap {
          case Error.Invalid(detail)        => Error.Invalid(s"${instruction.qualifiedOpcode}: $detail")
          case Error.Unsupported(_, detail) => Error.Unsupported(instruction.qualifiedOpcode, detail)
        }
      case _ => Right(Vec.empty[VMAssembler.Statement])
    }
  }

  private def retarget(
      statements: Vec[VMAssembler.Statement],
      replacements: Option[Map[NonEmpty[String], NonEmpty[String]]]
  ): Vec[VMAssembler.Statement] = replacements.fold(statements) { replaced =>
    statements.map {
      case VMAssembler.Statement.Branch(target, predication) =>
        VMAssembler.Statement.Branch(replaced.getOrElse(target, target), predication)
      case VMAssembler.Statement.BranchTable(index, targets, predication) =>
        VMAssembler.Statement.BranchTable(index, targets.map(target => replaced.getOrElse(target, target)), predication)
      case other => other
    }
  }

  /** The convergence barrier instructions a schedule adds, by the index of the statement they precede. They carry no
    * source instruction, so a profile does not count them as issued by the hardware.
    */
  private def convergence(schedule: Reconvergence.Schedule)(using
      Scope
  ): Either[Error, Map[Int, Vec[VMAssembler.Statement]]] =
    Vec.from(schedule.before).traverse { (index, actions) =>
      actions.traverse {
        case Reconvergence.Action.Label(name)       => Right(VMAssembler.Statement.Label(name))
        case Reconvergence.Action.Setup(slot)       => converge(slot, ConvergenceAction.Setup)
        case Reconvergence.Action.Synchronise(slot) => converge(slot, ConvergenceAction.Synchronise)
        case Reconvergence.Action.Yield             => Right(VMAssembler.Statement.Execute(VMIR.Instruction.Yield))
        case Reconvergence.Action.Spin              => Right(VMAssembler.Statement.Execute(VMIR.Instruction.Spin))
        case Reconvergence.Action.Jump(target)      => Right(VMAssembler.Statement.Branch(target))
      }.map { statements =>
        val (labels, instructions) = statements.span {
          case VMAssembler.Statement.Label(_) => true
          case _                              => false
        }
        index -> (labels ++ (VMAssembler.Statement.Unsourced +: instructions))
      }
    }.map(_.toMap)

  private def token(slot: Int)(using scope: Scope): Either[Error, Register] =
    scope.register(Operand.Register(s"convergence token $slot".unsafe[NonEmpty[String]], None))

  private def converge(slot: Int, action: ConvergenceAction)(using Scope): Either[Error, VMAssembler.Statement] =
    token(slot).map(token => VMAssembler.Statement.Execute(VMIR.Instruction.Convergence(token, action)))

  private def lowerInstruction(instruction: Instruction)(using
      scope: Scope
  ): Either[Error, Vec[VMAssembler.Statement]] = {
    val modifiers = instruction.signature.modifiers
    for {
      _ <- modifiers.collectFirst {
        case Modifier.Unrecognised(spelling) if !VMTensorMemoryCompiler.Spellings(spelling.raw) => spelling
      }
        .toLeft(()).leftMap(spelling =>
          Error.Unsupported(instruction.qualifiedOpcode, s"unknown modifier: ${spelling.raw}")
        )
      _         <- VMInstructionCompiler.validateFloating(instruction)
      predicate <- instruction.pred.traverse(value =>
        scope.predicate(value.operand).map(ExecutionPredicate(_, value.negated))
      )
      lowered <- instruction.form match {
        case Form.Bra(target) if modifiers.isEmpty || modifiers == Vec(Modifier.Uni) =>
          target match {
            case Operand.Symbol(label) => Right(Vec(VMAssembler.Statement.Branch(label, predicate)))
            case other                 => invalid(s"expected branch label, found $other")
          }
        case _ =>
          VMSequenceCompiler.lower(instruction, modifiers)
            .getOrElse(VMInstructionCompiler.lowerOperation(instruction, modifiers).map(Vec(_)))
            .map(_.map(VMAssembler.Statement.Execute(_, predicate)))
      }
    } yield lowered
  }

  private def declaredParameters(statements: Vec[Statement]): Vec[NonEmpty[String]] = statements.flatMap {
    case Statement.Directive(path, arguments, _, _) if path.head.raw == "param" =>
      arguments.flatMap(argument => declaredOperandNames(argument.operand))
    case _ => Vec.empty[NonEmpty[String]]
  }

  private val WideType = "([busf])(\\d+)".r

  /** The 32-bit units a register of the declared `.type` takes; a predicate takes none, and a vector or alignment
    * qualifier is not a type.
    */
  private def typeUnits(mnemonic: String): Option[Int] = mnemonic match {
    case "pred"                              => Some(0)
    case WideType(_, bits)                   => Some(((bits.toInt + 31) / 32).max(1))
    case "align" | "attribute"               => None
    case vector if vector.matches("v[0-9]+") => None
    case _                                   => Some(1)
  }

  private def declaredRegisters(statements: Vec[Statement]): Map[NonEmpty[String], Int] = statements.flatMap {
    case Statement.Directive(path, arguments, _, _) if path.head.raw == "reg" =>
      val units = arguments.view.map(_.operand).flatMap {
        case Operand.Qualifier(parts) if parts.size == 1 => typeUnits(parts.head.raw)
        case _                                           => None
      }.headOption.getOrElse(1)
      arguments.flatMap(argument => declaredOperandNames(argument.operand).flatMap(RegisterTypes.expand(_))).map(_ ->
        units)
    case _ => Vec.empty[(NonEmpty[String], Int)]
  }.toMap

  /** Resolves declared parameter names and alpha-renames block-local storage before flattening PTX scopes. */
  // The nested visitor shares one monotonically increasing scope identity.
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def flattenScoped(
      statements: Vec[Statement],
      parameters: Set[NonEmpty[String]]
  ): Either[Error, Vec[Statement]] = {
    var nextScope = 0

    def declaredNames(body: Vec[Statement], kind: String): Vec[NonEmpty[String]] = body.flatMap {
      case Statement.Directive(path, arguments, _, _) if path.head.raw == kind =>
        arguments.flatMap(argument => declaredOperandNames(argument.operand))
      case _ => Vec.empty[NonEmpty[String]]
    }.flatMap(RegisterTypes.expand(_)).distinct

    def registerBindings(body: Vec[Statement], scope: Option[Int]): Map[NonEmpty[String], Operand] =
      body.collect { case value: Statement.Directive if value.path.head.raw == "reg" => value }.flatMap { declaration =>
        val qualifiers = declaration.path.raw ++ declaration.arguments.flatMap {
          case DirectiveArgument(_, Operand.Qualifier(path)) => path.raw
          case _                                             => Vec.empty[NonEmpty[String]]
        }
        val components =
          if (qualifiers.contains("v2") || qualifiers.contains("b128")) 2 else if (qualifiers.contains("v4")) 4 else 1
        declaredNames(Vec(declaration), "reg").flatMap { name =>
          val scoped: NonEmpty[String] = scope.fold(name)(index => s"$name$$scope$index")
          if (components == 1) Vec(name -> Operand.Register(scoped, None))
          else {
            val aliases   = VectorComponentAliases.take(components)
            val registers = aliases.map(fields => Operand.Register(s"$scoped.${fields.head}", None))
            Vec(name -> Operand.VectorLiteral(registers)) ++ aliases.zip(registers).flatMap { (fields, register) =>
              fields.map(field => (s"$name.$field": NonEmpty[String]) -> register)
            }
          }
        }
      }.toMap

    def rename(operand: Operand, names: Map[NonEmpty[String], Operand]): Operand = operand match {
      case Operand.Register(name, part) =>
        part.flatMap(part => names.get(s"$name.${part.spelling}")).getOrElse(names.get(name) match {
          case Some(Operand.Register(renamed, _)) => Operand.Register(renamed, part)
          case Some(value) if part.isEmpty        => value
          case _                                  => operand
        })
      case Operand.Symbol(name) => names.getOrElse(name, operand)
      case other                => other.mapChildren(rename(_, names))
    }

    def visit(body: Vec[Statement], names: Map[NonEmpty[String], Operand]): Either[Error, Vec[Statement]] =
      body.flatTraverse {
        case Statement.Block(nested) =>
          val scope = nextScope
          nextScope += 1
          val scoped = declaredNames(nested, "param").foldLeft(names ++ registerBindings(nested, Some(scope))) {
            (current, name) => current.updated(name, Operand.Symbol(s"$name$$scope$scope"))
          }
          visit(nested, scoped)
        case directive: Statement.Directive if directive.path.head.raw == "param" =>
          Right(Vec(directive.copy(arguments =
            directive.arguments.map(argument =>
              argument.copy(operand = argument.operand match {
                case register @ Operand.Register(name, None) =>
                  val parts = RegisterTypes.expand(name)
                  if (parts.size > 1) Operand.VectorLiteral(parts.map(part =>
                    rename(Operand.Register(part, None), names)
                  ))
                  else rename(register, names)
                case value => rename(value, names)
              })
            )
          )))
        case Statement.Instruction(instruction) =>
          instruction.decoder(instruction.operands.map(rename(_, names)), instruction.mods).bimap(
            error => Error.Invalid(s"failed to preserve scoped instruction ${instruction.qualifiedOpcode}: $error"),
            form =>
              Vec(Statement.Instruction(instruction.copy(
                form = form,
                pred = instruction.pred.map(value => value.copy(operand = rename(value.operand, names)))
              )))
          )
        case Statement.UnsupportedInstruction(opcode, operands, modifiers, predication) =>
          Right(Vec(Statement.UnsupportedInstruction(
            opcode,
            operands.map(rename(_, names)),
            modifiers,
            predication.map(value => value.copy(operand = rename(value.operand, names)))
          )))
        case value => Right(Vec(value))
      }

    val parameterNames = parameters ++ declaredNames(statements, "param")
    visit(statements, registerBindings(statements, None) ++ parameterNames.map(name => name -> Operand.Symbol(name)))
  }
}
