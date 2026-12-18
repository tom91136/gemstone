package net.kurobako.gemstone.isa.spirv

import VMInvocation.*
import VMMemory.*
import VMProgram.*
import VMShaderInterface.*
import cats.syntax.all.*
import net.kurobako.gemstone.*
import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.binary.Bits.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.constraint.auto.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.isa.spirv.asm.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.profile.*
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchGeometry.*
import scala.annotation.tailrec
import scala.collection.mutable
import scala.util.control.NonFatal

/** Typed SPIR-V kernel execution. Guest memory is accessed through the address space; unbound program globals,
  * Workgroup and private storage use dispatch-, group- and invocation-owned apertures.
  */
// runRound takes an explicit order and mutates executions in place; runWorkgroup passes none; the two rounds share state but not the order parameter
@SuppressWarnings(Array("bonsai:data-clump", "bonsai:duplicate-code"))
private object VMInterpreter {
  import Operand.*

  private inline val LocalArgumentAlignment = 128

  def execute(
      program: VMProgram,
      ops: Array[Op],
      launch: KernelLaunch
  ): Either[Fault, Unit] = {
    val dispatch = launch.task
    try
      if (dispatch.argumentBuffer.nonEmpty)
        Left(Fault.Unsupported("SPIR-V does not support allocation-backed argument buffers"))
      else
        program.entryPoints.get(dispatch.kernelName)
          .toRight(Fault.NotFound(s"SPIR-V entry point ${dispatch.kernelName} does not exist"))
          .flatMap(functionId =>
            program.functions.get(functionId)
              .toRight(Fault.InvalidRequest(s"SPIR-V entry point ${dispatch.kernelName} has no function body"))
          )
          .flatMap(executeDispatch(program, ops, _, launch))
    catch {
      case NonFatal(error) =>
        Left(Fault.InvalidRequest(s"malformed SPIR-V execution state: ${throwables.detail(error)}"))
    }
  }

  /** Per-dispatch reuse of invocation machines: one for independent lanes, one per lane for collective groups. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.null", "scalafix:DisableSyntax.var"))
  private class Reuse(lanes: Int) {
    var execution: InvocationState | Null          = null
    val lanesStates: Array[InvocationState | Null] = Array.ofDim(lanes)
  }

  /** Places the non-builtin globals of the selected storage classes: bound globals at their allocation, the rest in
    * `layout`.
    */
  private def placeGlobals(
      program: VMProgram,
      memory: AddressSpace,
      layout: Layout,
      include: Int => Boolean
  ): Either[Fault, Map[Int, VMValue]] =
    program.globalImages(include).flatMap { images =>
      images.foldLeft[Either[Fault, Map[Int, VMValue]]](Right(Map.empty)) { (result, image) =>
        result.flatMap { values =>
          val global  = image.global
          val pointee = program.pointerPointee(global.pointerType)
          val pointer = program.globalBinding(image.variable) match {
            case Some(binding) =>
              memory.address(binding.region, binding.offset).map(address =>
                Pointer(address.raw, pointee, global.storageClass)
              )
            case None => layout.append(image.bytes, program.typeAlignment(pointee)).map { address =>
                if (global.storageClass == StorageClass.Private && global.initialiser.isEmpty)
                  layout.uninitialised(address, image.bytes.length)
                if (global.storageClass == StorageClass.Workgroup && global.initialiser.isDefined)
                  layout.initialised(address, image.bytes.length)
                val bounded = program.vulkan && global.storageClass == StorageClass.Private
                Pointer(
                  address,
                  pointee,
                  global.storageClass,
                  Option.when(bounded)(address -> (address + image.bytes.length))
                )
              }
          }
          pointer.map(value => values.updated(image.variable, VMValue.Address(global.pointerType, value)))
        }
      }.map { values =>
        // Bound globals received their pointer words when bound.
        for {
          image <- images if program.globalBinding(image.variable).isEmpty
          fixup <- image.fixups
          case VMValue.Address(_, holder) <- values.get(image.variable)
          case VMValue.Address(_, target) <- values.get(fixup.target)
        } layout.patch(holder.address + fixup.offset, LittleEndian.toArray(target.address + fixup.addend, 8))
        values
      }
    }

  private def placeSamplers(program: VMProgram, layout: Layout): Either[Fault, Map[Int, VMValue]] =
    program.samplerConstants.traverse { (id, typeId, words) =>
      val bytes = Array.ofDim[Byte](words.size * 4)
      words.indices.foreach(index => LittleEndian.write(words(index), bytes, index * 4, 4))
      layout.append(Vec.unsafeWrapArray(bytes), 4).map(address =>
        id -> VMValue.Address(
          typeId,
          Pointer(address, typeId, StorageClass.UniformConstant, Some(address -> (address + bytes.length)))
        )
      )
    }.map(_.toMap)

  /** A builtin variable written into private storage at the start of each invocation. */
  private case class PrivateBuiltin(offset: Long >= 0, typeId: Int, builtin: Int)

  private def executeDispatch(
      program: VMProgram,
      ops: Array[Op],
      function: Function,
      launch: KernelLaunch
  ): Either[Fault, Unit] = {
    val KernelLaunch(dispatch, context, _) = launch
    val memory                             = context.memory
    val shader                             = program.vulkanEntries.contains(dispatch.kernelName)
    val arguments    = if (shader) argumentVariables(program, dispatch.kernelName) else Vec.empty[Int]
    val expected     = if (shader) arguments.size else function.parameters.size
    val globalLayout = Layout(GlobalAperture)
    for {
      _ <- Either.cond(
        expected == dispatch.arguments.size,
        (),
        Fault.InvalidRequest(
          s"SPIR-V entry point ${dispatch.kernelName} expects $expected arguments, received ${dispatch.arguments.size}"
        )
      )
      placed <- placeGlobals(
        program,
        memory,
        globalLayout,
        storageClass => storageClass != StorageClass.Workgroup && storageClass != StorageClass.Private
      )
      addressConstants <- program.addressConstants(placed)
      samplers         <- placeSamplers(program, globalLayout)
      initialGlobals = placed ++ addressConstants ++ samplers
      storage        = Storage(
        memory,
        globalLayout.result(),
        context.handler,
        if (program.workGraph.isEmpty) 0 else WorkGraph.Capacity
      )
      payloadVariables = if (shader) nodePayloadVariables(program, dispatch.kernelName) else Vec.empty[Int]
      descriptors      = arguments.take(arguments.size - payloadVariables.size)
      globalValues <-
        if (!shader) Right(initialGlobals)
        else descriptorValues(program, memory, descriptors.zip(dispatch.arguments), initialGlobals)
      payloadValues <-
        if (payloadVariables.isEmpty) Right(Map.empty[Int, VMValue])
        else nodePayloadArguments(
          program,
          dispatch,
          memory,
          storage,
          payloadVariables.zip(dispatch.arguments.drop(descriptors.size))
        )
      launcher = Launcher(program, ops, launch, globalValues, storage)
      _        = storage.taskRunner = launcher.taskRunner
      rootNode = program.workGraph.nodes.get(dispatch.kernelName)
      _ <- rootNode.filterNot(_.apiEntry).fold[Either[Fault, Unit]](Right(()))(_ =>
        Left(Fault.InvalidRequest(s"SPIR-V node ${dispatch.kernelName} cannot be dispatched from the API"))
      )
      _ = rootNode.foreach(node => storage.payloads.begin(node, 0L))
      rootTask <- rootNode.fold[Either[Fault, KernelTask]](Right(dispatch))(node =>
        launcher.rootTask(node, dispatch, payloadValues)
      )
      _ <- launcher.launch(function, rootTask, shader, payloadValues) { (workgroupLayout, privateLayout) =>
        if (shader) Right(Map.empty[Int, VMValue])
        else bindParameters(program, function, rootTask, memory, workgroupLayout, privateLayout)
      }
      _ = rootNode.foreach(_ => storage.payloads.end())
      _ <- if (shader) launcher.drainWorkGraph() else launcher.drain().flatMap(_ => launcher.drainWorkGraph())
    } yield ()
  }

  /** Launches kernels that share a dispatch's placed globals and storage: the dispatch itself, then the kernels its
    * work-items enqueue.
    */
  private class Launcher(
      program: VMProgram,
      ops: Array[Op],
      root: KernelLaunch,
      globalValues: Map[Int, VMValue],
      storage: Storage
  ) {
    private val memory       = root.context.memory
    private lazy val entries = program.entryPoints.map(_.swap)

    def launch(
        function: Function,
        dispatch: KernelTask,
        shader: Boolean,
        payload: Map[Int, VMValue] = Map.empty
    )(
        parameters: (Layout, Layout) => Either[Fault, Map[Int, VMValue]]
    ): Either[Fault, Unit] = {
      val workgroupLayout = Layout(WorkgroupAperture)
      val privateLayout   = Layout(PrivateAperture)
      for {
        privateGlobals   <- placeGlobals(program, memory, privateLayout, _ == StorageClass.Private)
        workgroupGlobals <- placeGlobals(program, memory, workgroupLayout, _ == StorageClass.Workgroup)
        privateBuiltins  <- privateBuiltins(program, dispatch.kernelName, shader, globalValues, privateLayout)
        bound            <- parameters(workgroupLayout, privateLayout)
        template = InvocationValues.registers(
          program,
          globalValues ++ privateGlobals ++ workgroupGlobals ++ privateBuiltins.map(_._1) ++ bound ++ payload
        )
        _ <- run(
          program,
          ops,
          function,
          root.copy(task = dispatch),
          globalValues,
          template,
          privateBuiltins.map(_._2),
          privateLayout.result(),
          privateLayout.uninitialisedRanges(),
          workgroupLayout.result(),
          workgroupLayout.initialisedRanges(),
          storage
        )
      } yield ()
    }

    val taskRunner: TaskSequenceOps.Runner = runTask

    private def runTask(functionId: Int, arguments: Array[VMValue]): Either[Fault, Option[VMValue]] =
      program.functions.get(functionId) match {
        case None           => Left(Fault.InvalidRequest(s"task sequence function %$functionId has no body"))
        case Some(function) =>
          if (arguments.length != function.parameters.size)
            Left(Fault.InvalidRequest(
              s"task sequence function %$functionId takes ${function.parameters.size} arguments, ${arguments.length} given"
            ))
          else
            KernelTask.validated(
              "task sequence thread".unsafe[NonEmpty[String]],
              Dimensions.One,
              Dimensions.One,
              Vec.empty,
              globalSize = Some(GlobalDimensions(1L, 1L, 1L)),
              workDim = 1
            ).left.map(detail => Fault.InvalidRequest(detail)).flatMap { task =>
              val capture = TaskCapture()
              val outer   = storage.capture
              storage.capture = Some(capture)
              try
                launch(function, task, shader = false) { (_, _) =>
                  Right(function.parameters.toVector.zip(arguments.toVector).map {
                    case ((parameter, parameterType), value) =>
                      parameter -> Op.retag(value, parameterType)
                  }.toMap)
                }.map(_ => capture.value)
              finally storage.capture = outer
            }
      }

    /** Runs enqueued commands as their wait lists complete, until none remain. */
    @tailrec final def drain(): Either[Fault, Unit] = {
      val queue = storage.deviceQueue
      val state = MemoryState(storage)
      queue.next(state.write) match {
        case Left(error)                  => Left(error)
        case Right(None) if queue.isEmpty => Right(())
        case Right(None)                  =>
          Left(Fault.InvalidRequest("enqueued commands wait on events that never complete"))
        case Right(Some(command)) =>
          queue.begin(command)
          val ran = command.action match {
            case kernel: DeviceQueue.Action.Kernel => enqueued(kernel)
            case DeviceQueue.Action.Marker         => Right(())
          }
          ran.flatMap(_ => queue.finish(command, state.write)) match {
            case Left(error) => Left(error)
            case Right(())   => drain()
          }
      }
    }

    private def enqueued(kernel: DeviceQueue.Action.Kernel): Either[Fault, Unit] =
      for {
        function <- program.functions.get(kernel.function)
          .toRight(Fault.InvalidRequest(s"enqueued block %${kernel.function} has no function body"))
        name <- entries.get(kernel.function)
          .toRight(Fault.InvalidRequest(s"enqueued block %${kernel.function} is not a kernel"))
        _ <- Either.cond(
          function.parameters.size == kernel.locals.size + 1,
          (),
          Fault.InvalidRequest(s"enqueued block $name expects ${function.parameters.size - 1} local sizes")
        )
        task <- enqueuedTask(name, kernel.range)
        _    <- launch(function, task, shader = false) { (workgroupLayout, privateLayout) =>
          for {
            literal <- privateLayout.append(Vec.unsafeWrapArray(kernel.literal), math.max(1, kernel.literalAlignment))
            locals  <- kernel.locals.traverse(size => workgroupLayout.reserve(size, LocalArgumentAlignment))
          } yield (literal +: locals).zip(function.parameters.toVector).map { case (address, (parameter, typeId)) =>
            val storageClass = program.runtimeType(typeId) match {
              case Some(RuntimeType.Pointer(storageClass, _)) => storageClass
              case _                                          => StorageClass.Generic
            }
            parameter -> VMValue.Address(typeId, Pointer(address, program.pointerPointee(typeId), storageClass))
          }.toMap
        }
      } yield ()

    private def enqueuedTask(name: NonEmpty[String], range: DeviceQueue.NDRange): Either[Fault, KernelTask] = {
      val dimensions                                     = range.dimensions
      val group                                          = DeviceEnqueueOps.groupShape(range)
      def extent(values: Vector[Long], index: Int): Long = if (index < dimensions) values(index) else 1L
      def positive(value: Long): Either[Fault, Int > 0]  =
        value.toInt.refine[Int > 0].leftMap(_ => Fault.InvalidRequest(s"enqueued ND-range extent $value is invalid"))
      def coordinate(value: Long): Either[Fault, Int >= 0] =
        value.toInt.refine[Int >= 0].leftMap(_ => Fault.InvalidRequest(s"enqueued ND-range offset $value is invalid"))
      for {
        size  <- (0 until 3).toVector.traverse(i => positive(extent(group, i)))
        count <- (0 until 3).toVector.traverse(i =>
          positive((extent(range.global, i) + extent(group, i) - 1L) / extent(group, i))
        )
        global <- (0 until 3).toVector.traverse(i =>
          extent(range.global, i).refine[Long > 0].leftMap(_ => Fault.InvalidRequest("enqueued ND-range is empty"))
        )
        offset  <- (0 until 3).toVector.traverse(i => coordinate(if (i < dimensions) range.offset(i) else 0L))
        workDim <-
          dimensions.refine[Int in 1 ~ 3].leftMap(_ => Fault.InvalidRequest("enqueued ND-range has no dimensions"))
        task <- KernelTask.validated(
          name,
          Dimensions(size(0), size(1), size(2)),
          Dimensions(count(0), count(1), count(2)),
          Vec.empty,
          globalSize = Some(GlobalDimensions(global(0), global(1), global(2))),
          workDim = workDim,
          globalOffset = Coordinates(offset(0), offset(1), offset(2))
        ).leftMap(detail => Fault.InvalidRequest(detail))
      } yield task
    }

    @tailrec final def drainWorkGraph(): Either[Fault, Unit] =
      storage.payloads.next() match {
        case None         => Right(())
        case Some(queued) =>
          program.workGraph.nodes.get(queued.node) match {
            case None       => Left(Fault.InvalidRequest(s"node '${queued.node}' is not declared"))
            case Some(node) =>
              storage.payloads.begin(node, queued.depth)
              val ran = dispatchNode(node, queued)
              storage.payloads.end()
              ran.flatMap(_ => drain()) match {
                case Left(error) => Left(error)
                case Right(())   => drainWorkGraph()
              }
          }
      }

    private def dispatchNode(node: WorkGraph.Node, queued: WorkGraph.Dispatch): Either[Fault, Unit] =
      for {
        function <- program.functions.get(node.function).toRight(
          Fault.InvalidRequest(s"node '${node.name}' has no function body")
        )
        local = program.workGroupSizes.getOrElse(node.function, LaunchGeometry.Dimensions.One)
        groups <- nodeGroups(node, queued)
        task   <- KernelTask.validated(node.name, local, groups, Vec.empty)
          .leftMap(detail => Fault.InvalidRequest(detail))
        payload <- inputPayload(node, queued, groups)
        _       <- launch(function, task, shader = true, payload)((_, _) => Right(Map.empty[Int, VMValue]))
      } yield ()

    private def nodeGroups(
        node: WorkGraph.Node,
        queued: WorkGraph.Dispatch
    ): Either[Fault, LaunchGeometry.Dimensions] = {
      def dimensions(counts: (Long, Long, Long)): Either[Fault, LaunchGeometry.Dimensions] = {
        val (x, y, z) = counts
        for {
          dx <- x.refine[Long in 1L ~ 2147483647L].left.map(_ =>
            Fault.InvalidRequest(s"node '${node.name}' workgroup count $x is invalid")
          )
          dy <- y.refine[Long in 1L ~ 2147483647L].left.map(_ =>
            Fault.InvalidRequest(s"node '${node.name}' workgroup count $y is invalid")
          )
          dz <- z.refine[Long in 1L ~ 2147483647L].left.map(_ =>
            Fault.InvalidRequest(s"node '${node.name}' workgroup count $z is invalid")
          )
        } yield LaunchGeometry.Dimensions(
          dx.toIntExact.widen[Int > 0],
          dy.toIntExact.widen[Int > 0],
          dz.toIntExact.widen[Int > 0]
        )
      }
      val requested = node.staticWorkgroups match {
        case Some(counts) => dimensions(counts)
        case None         => payloadWorkgroups(node, queued).flatMap(_.fold[Either[Fault, LaunchGeometry.Dimensions]](
            Right(LaunchGeometry.Dimensions.One)
          )(dimensions))
      }
      requested.flatMap(size =>
        node.maxWorkgroups match {
          case Some((x, y, z)) if size.x.toLong > x || size.y.toLong > y || size.z.toLong > z =>
            Left(Fault.InvalidRequest(
              s"node '${node.name}' dispatches ${size.x}x${size.y}x${size.z} workgroups, past " +
                s"MaxNumWorkgroupsAMDX $x x $y x $z"
            ))
          case _ => Right(size)
        }
      )
    }

    def rootTask(node: WorkGraph.Node, dispatch: KernelTask, payload: Map[Int, VMValue]): Either[Fault, KernelTask] =
      for {
        groups <- nodeGroups(node, rootPayload(node, payload))
        task   <- KernelTask.validated(
          dispatch.kernelName,
          dispatch.geometry.groupSize,
          groups,
          dispatch.arguments,
          privateSegmentBytes = dispatch.privateSegmentBytes,
          groupSegmentBytes = dispatch.groupSegmentBytes,
          workDim = dispatch.geometry.workDim,
          globalOffset = dispatch.geometry.globalOffset,
          argumentBuffer = dispatch.argumentBuffer,
          cluster = dispatch.cluster,
          cooperative = dispatch.cooperative,
          deviceHeap = dispatch.deviceHeap
        ).leftMap(detail => Fault.InvalidRequest(detail))
      } yield task

    private def rootPayload(node: WorkGraph.Node, payload: Map[Int, VMValue]): WorkGraph.Dispatch =
      payloadVariable(node)
        .flatMap((variable, _, _) => payload.get(variable).collect { case VMValue.Address(_, pointer) => pointer })
        .flatMap { pointer =>
          val offset = offsetOf(pointer.address).raw - storage.payloads.base
          storage.payloads.info(offset).map { info =>
            val size = info.length * info.elementBytes
            WorkGraph.Dispatch(
              node.name,
              java.util.Arrays.copyOfRange(storage.globals, offset.toInt, offset.toInt + size),
              info.length,
              0L
            )
          }
        }
        .getOrElse(WorkGraph.Dispatch(node.name, Array.emptyByteArray, 0, 0L))

    private def payloadWorkgroups(
        node: WorkGraph.Node,
        queued: WorkGraph.Dispatch
    ): Either[Fault, Option[(Long, Long, Long)]] =
      payloadVariable(node) match {
        case None                  => Right(None)
        case Some((_, _, element)) =>
          program.workGraph.dispatchIndirect.get(element) match {
            case None        => Right(None)
            case Some(index) =>
              program.runtimeType(element) match {
                case Some(RuntimeType.Structure(members)) if index >= 0 && index < members.size =>
                  val member = members(index)
                  val offset = program.structMemberOffset(element, members, index)
                  val size   = program.typeSize(member)
                  if (offset + size > queued.payloads.length)
                    Left(Fault.InvalidRequest("PayloadDispatchIndirectAMDX member is outside the payload"))
                  else
                    program.decode(member, java.util.Arrays.copyOfRange(queued.payloads, offset, offset + size))
                      .map {
                        case VMValue.Bits(_, lanes) if lanes.nonEmpty =>
                          Some((lanes(0), lanes.lift(1).getOrElse(1L), lanes.lift(2).getOrElse(1L)))
                        case _ => None
                      }
                case _ =>
                  Left(Fault.InvalidRequest(
                    s"PayloadDispatchIndirectAMDX decorates member $index of %$element, which is not a structure member"
                  ))
              }
          }
      }

    private def payloadVariable(node: WorkGraph.Node): Option[(Int, Int, Int)] = {
      val interface = program.entryPointInterfaces.getOrElse(node.name, Set.empty)
      program.globals.collectFirst {
        case (variable, global)
            if global.storageClass == StorageClass.NodePayloadAMDX && interface.contains(variable) =>
          (variable, global.pointerType, program.pointerPointee(global.pointerType))
      }.flatMap { case (variable, pointerType, arrayType) =>
        program.runtimeType(arrayType).collect { case RuntimeType.Array(element, _) =>
          (variable, pointerType, element)
        }
      }
    }

    private def inputPayload(
        node: WorkGraph.Node,
        queued: WorkGraph.Dispatch,
        groups: LaunchGeometry.Dimensions
    ): Either[Fault, Map[Int, VMValue]] =
      payloadVariable(node) match {
        case None                                   => Right(Map.empty)
        case Some((variable, pointerType, element)) =>
          for {
            elementBytes <- program.typeSize(element).refine[Int > 0].left.map(_ =>
              Fault.InvalidRequest(s"SPIR-V payload type %$element has no size")
            )
            total <- (elementBytes.raw.toLong * queued.count).refine[Long in 0L ~ 2147483647L].left.map(_ =>
              Fault.InvalidRequest(s"SPIR-V payload array of ${queued.count} elements is too large")
            )
            writers <- groups.volume.leftMap(detail => Fault.InvalidRequest(detail))
            info = WorkGraph.ArrayInfo(queued.count, elementBytes.raw, Some(node.name))
            _    =
              if (program.workGraph.trackFinishWriting.contains(element)) info.expectedWriters = writers.toInt
            offset <- storage.payloads.allocate(total.toIntExact, program.typeAlignment(element), info)
          } yield {
            val start = apertureAddress(GlobalAperture, storage.payloads.base + offset)
            Array.copy(queued.payloads, 0, storage.globals, storage.payloads.base + offset, total.toIntExact)
            Map(variable -> VMValue.Address(
              pointerType,
              Pointer(
                start,
                program.pointerPointee(pointerType),
                StorageClass.NodePayloadAMDX,
                Some(start -> (start + total.toIntExact))
              )
            ))
          }
      }
  }

  /** Vulkan descriptor variables address their bound ranges; arrayed bindings collect one element per argument. */
  private def descriptorValues(
      program: VMProgram,
      memory: AddressSpace,
      bindings: Vec[(Int, KernelTask.Argument)],
      initial: Map[Int, VMValue]
  ): Either[Fault, Map[Int, VMValue]] =
    bindings.foldLeft[Either[Fault, Map[Int, VMValue]]](Right(initial)) {
      case (result, (variable, KernelTask.Argument.Memory(allocation, offset, range))) =>
        for {
          values <- result
          global <-
            program.globals.get(variable).toRight(Fault.InvalidRequest(s"SPIR-V descriptor %$variable has no variable"))
          address <- memory.address(allocation, offset).map(_.raw)
        } yield {
          val pointee = program.pointerPointee(global.pointerType)
          val leaf    = Pointer(address, pointee, global.storageClass, range.map(size => address -> (address + size)))
          val pointer = program.runtimeType(pointee) match {
            case Some(RuntimeType.Array(member, _)) if program.descriptorBindings.contains(variable) =>
              val previous = values.get(variable).collect {
                case VMValue.Address(_, pointer) => pointer.descriptors.getOrElse(Vector.empty)
              }.getOrElse(Vector.empty)
              leaf.copy(descriptors = Some(previous :+ leaf.copy(pointee = member)))
            case _ => leaf
          }
          values.updated(variable, VMValue.Address(global.pointerType, pointer))
        }
      case (_, (variable, _)) => Left(Fault.InvalidRequest(s"SPIR-V descriptor %$variable requires a memory argument"))
    }

  private def nodePayloadArguments(
      program: VMProgram,
      dispatch: KernelTask,
      memory: AddressSpace,
      storage: Storage,
      variables: Vec[(Int, KernelTask.Argument)]
  ): Either[Fault, Map[Int, VMValue]] =
    variables.foldLeft[Either[Fault, Map[Int, VMValue]]](Right(Map.empty)) {
      case (result, (variable, argument)) =>
        result.flatMap { values =>
          for {
            global <- program.globals.get(variable).toRight(
              Fault.InvalidRequest(s"SPIR-V payload variable %$variable has no declaration")
            )
            arrayType <- program.runtimeType(global.pointerType).collect {
              case RuntimeType.Pointer(_, pointee) => pointee
            }.toRight(Fault.InvalidRequest(s"SPIR-V payload variable %$variable is not a pointer"))
            element <- program.runtimeType(arrayType).collect { case RuntimeType.Array(element, _) => element }
              .toRight(Fault.InvalidRequest(s"SPIR-V payload variable %$variable does not address a payload array"))
            elementBytes <- program.typeSize(element).refine[Int > 0].left.map(_ =>
              Fault.InvalidRequest(s"SPIR-V payload type %$element has no size")
            )
            located <- argument match {
              case KernelTask.Argument.Memory(region, offset, Some(range)) => Right((region, offset, range))
              case KernelTask.Argument.Memory(_, _, None)                  =>
                Left(Fault.InvalidRequest(s"SPIR-V payload argument for %$variable needs an explicit size"))
              case other => Left(Fault.InvalidRequest(s"SPIR-V payload variable %$variable cannot bind $other"))
            }
            (region, offset, range) = located
            total <- range.refine[Long in 0L ~ 2147483647L].map(_.toIntExact).left.map(_ =>
              Fault.InvalidRequest(s"SPIR-V payload argument of $range bytes is too large")
            )
            bytes <- memory.read(region, offset, total)
            _     <- Either.cond(
              total.raw % elementBytes.raw == 0,
              (),
              Fault.InvalidRequest(s"SPIR-V payload argument of $total bytes is not whole $elementBytes-byte payloads")
            )
            info = WorkGraph.ArrayInfo(
              total.raw / elementBytes.raw,
              elementBytes.raw,
              program.workGraph.payloadTypes.get(arrayType).flatMap(_.node)
            )
            start <- storage.payloads.allocate(total, program.typeAlignment(element), info)
            at = apertureAddress(GlobalAperture, storage.payloads.base + start)
            _  = Array.copy(Vec.toArray(bytes), 0, storage.globals, storage.payloads.base + start, total)
          } yield values.updated(
            variable,
            VMValue.Address(
              global.pointerType,
              Pointer(at, arrayType, StorageClass.NodePayloadAMDX, Some(at -> (at + total)))
            )
          )
        }
    }

  /** Builtins visible to the entry that no stage record backs; each invocation writes them into private storage. */
  private def privateBuiltins(
      program: VMProgram,
      entry: NonEmpty[String],
      shader: Boolean,
      globalValues: Map[Int, VMValue],
      layout: Layout
  ): Either[Fault, Vector[((Int, VMValue), PrivateBuiltin)]] = {
    val interfaces = program.entryPointInterfaces.getOrElse(entry, Set.empty)
    program.globals.toVector.filter { case (variable, global) =>
      program.builtins.contains(variable) && !globalValues.contains(variable) &&
      (!shader || (global.storageClass != StorageClass.Input && global.storageClass != StorageClass.Output) ||
        interfaces.contains(variable))
    }.traverse { case (variable, global) =>
      val pointee = program.pointerPointee(global.pointerType)
      layout.reserve(program.typeSize(pointee).toLong, program.typeAlignment(pointee)).map(address =>
        (
          variable -> VMValue.Address(global.pointerType, Pointer(address, pointee, global.storageClass)),
          PrivateBuiltin(offsetOf(address), pointee, program.builtins(variable))
        )
      )
    }
  }

  private def bindParameters(
      program: VMProgram,
      function: Function,
      dispatch: KernelTask,
      memory: AddressSpace,
      workgroupLayout: Layout,
      privateLayout: Layout
  ): Either[Fault, Map[Int, VMValue]] =
    KernelArguments.resolve(dispatch, memory).flatMap(resolved =>
      function.parameters.zipWithIndex.toVector.traverse { case ((parameterId, parameterType), index) =>
        val bound = resolved(index) match {
          case KernelArguments.Resolved.Local(size) =>
            workgroupLayout.reserve(size, LocalArgumentAlignment).map(address =>
              Array.emptyByteArray -> Some(address)
            )
          case KernelArguments.Resolved.Bytes(bytes) => Right(Vec.toArray(bytes.raw) -> None)
        }
        bound.flatMap { case (bytes, local) =>
          MemoryOps.bindArgument(
            program,
            parameterType,
            program.byValueParameters.contains(parameterId),
            dispatch.arguments(index),
            bytes,
            local,
            privateLayout
          ).map(parameterId -> _)
        }
      }.map(_.toMap)
    )

  // Work-item scheduling reuses invocation machines and mutable loop state to keep the dispatch hot path lean.
  @SuppressWarnings(Array(
    "scalafix:DisableSyntax.null",
    "scalafix:DisableSyntax.var",
    "scalafix:DisableSyntax.return"
  ))
  private def run(
      program: VMProgram,
      programOps: Array[Op],
      function: Function,
      launch: KernelLaunch,
      globalValues: Map[Int, VMValue],
      template: InvocationValues,
      builtins: Vector[PrivateBuiltin],
      privateImage: Array[Byte],
      privateUninitialised: Vector[(Int, Int)],
      workgroupImage: Array[Byte],
      workgroupInitialised: Vector[(Int, Int)],
      storage: Storage
  ): Either[Fault, Unit] = {
    val KernelLaunch(dispatch, context, workgroups) = launch
    val memory                                      = context.memory
    val control                                     = context.control
    val geometry                                    = dispatch.geometry
    val stageInterfaces                             = stageInterfaceVariables(program, dispatch.kernelName).toSet
    val stageInitialisers                           = stageInterfaces.toVector.flatMap { variable =>
      program.globals.get(variable).filter(_.storageClass == StorageClass.Output).flatMap(_.initialiser).map {
        initialiser => variable -> program.encode(program.constants(initialiser))
      }
    }
    val fragment = program.module.instructions.exists {
      case Instruction.EntryPoint(model, entry, _, _) =>
        unsigned(model) == ExecutionModel.Fragment && id(entry) == function.id
      case _ => false
    }
    val helperVariable =
      stageInterfaces.find(variable => program.builtins.get(variable).contains(BuiltIn.HelperInvocation))
    val maskVariable = stageInterfaces.find(variable =>
      program.builtins.get(variable).contains(BuiltIn.SampleMask) &&
        program.globals.get(variable).exists(_.storageClass == StorageClass.Output)
    )
    val globalRaces: GlobalRaceShadow | Null =
      control.races.map(GlobalRaceShadow(
        _,
        dispatch.kernelName,
        memory,
        math.min(geometry.groupTotal, Int.MaxValue.toLong).toInt
      )).orNull
    val groupSize  = geometry.groupSize
    val totalLocal = geometry.groupVolume.raw
    val subgroup   = program.subgroupSizes.get(function.id).fold(
      if (program.vulkan) 32 else math.max(1, math.min(32, totalLocal))
    )(_.raw)
    val enqueuedSubgroups = (totalLocal.toLong + subgroup.toLong - 1L) / subgroup.toLong
    val inStep            =
      program.subgroupSizes.contains(function.id) && subgroup > 1 && totalLocal > 1 && !context.schedule.seeded
    val hasStaticCollectives = program.collectiveFunctions.contains(function.id)
    val hasCollectives       = hasStaticCollectives || memory.defersHostReads
    val parallel             = workgroups.shouldParallel(geometry.groupTotal, geometry.groupVolume.widen[Long >= 0])
    val timeline             = VMTimeline(dispatch.kernelName, control)
    val state                = MemoryState(storage, timeline.observer.orNull)
    val sequential           = Reuse(totalLocal)
    val ops                  = instrumented(programOps, timeline)

    def retire(groupState: MemoryState): Unit = groupState.global match {
      case null                             => ()
      case race: GlobalRaceShadow.GroupRace => race.retire()
    }

    // A seeded workgroup's invocations and state persist between slices so launches can interleave groups.
    class GroupRun(group: Coordinates, groupState: MemoryState, reuse: Reuse, inStep: Boolean = false) {
      private var executions               = mutable.ArrayBuffer.empty[InvocationState]
      private val schedule                 = context.schedule.forWorkgroup(group)
      private val switchPoints             = if (inStep) VMLowering.everyPoint(program) else program.memoryPoints
      private val stepping                 = if (inStep) new Stepping else null
      private var started                  = false
      private var complete                 = false
      private var order: Array[Int] | Null = null

      def start(): Either[Fault, Unit] =
        if (started) Right(())
        else {
          started = true
          prepareGroup(group, groupState, reuse, deferExecution = true).map { prepared =>
            executions = prepared
            if (stepping ne null) stepping.nn.prepare(executions)
            if (!(schedule eq ConcurrencySchedule.Fixed)) order = Array.ofDim[Int](executions.size)
            if (!executions.exists(!_.completed)) {
              complete = true
              retire(groupState)
            }
          }
        }

      def finished: Boolean = complete || (started && !executions.exists(!_.completed))

      def step(): Either[Fault, Boolean] =
        if (!started) start().map(_ => true)
        else if (finished) Right(false)
        else
          runRound(
            program,
            timeline,
            ops,
            executions,
            groupState,
            control,
            schedule,
            order,
            switchPoints,
            stepping
          ).map { progressed =>
            if (!executions.exists(!_.completed)) {
              complete = true
              retire(groupState)
            }
            progressed
          }
    }

    def prepareGroup(
        group: Coordinates,
        groupState: MemoryState,
        reuse: Reuse,
        deferExecution: Boolean
    ): Either[Fault, mutable.ArrayBuffer[InvocationState]] = {
      val activeGroupSize = geometry.activeGroupSize(group) match {
        case Left(message) => return Left(Fault.InvalidRequest(message))
        case Right(value)  => value
      }
      val activeLocalCount = activeGroupSize.volumeInt match {
        case Left(message) => return Left(Fault.InvalidRequest(message))
        case Right(value)  => value
      }
      groupState.workgroup = if (workgroupImage.isEmpty) workgroupImage else workgroupImage.clone()
      groupState.races =
        control.races.map(SharedRaceShadow(
          _,
          dispatch.kernelName,
          group,
          workgroupImage.length,
          1,
          activeLocalCount
        )).orNull
      groupState.global = globalRaces match {
        case null                      => null
        case checked: GlobalRaceShadow =>
          val count = geometry.groupCount
          checked.group(group.x.raw + count.x.raw * (group.y.raw + count.y.raw * group.z.raw), group, -1)
      }
      groupState.init = control.strict.map { monitor =>
        val shadow = InitShadow(monitor, dispatch.kernelName, group, "workgroup", workgroupImage.length)
        workgroupInitialised.foreach((at, length) => shadow.write(at.toLong, length))
        shadow
      }.orNull
      groupState.globalInit = GlobalInitCheck(control.strict, memory, dispatch.kernelName, group)
      groupState.strict = control.strict.orNull
      groupState.kernel = dispatch.kernelName
      groupState.group = group
      val executions   = mutable.ArrayBuffer.empty[InvocationState]
      val numSubgroups = (activeLocalCount.toLong + subgroup.toLong - 1L) / subgroup.toLong
      var linearLocal  = 0
      while (linearLocal < activeLocalCount) {
        // The loop lower bound proves the linear local index is non-negative.
        val local  = activeGroupSize.coordinates(linearLocal.toLong.unsafe[Long >= 0])
        val global = geometry.globalCoordinates(group, local)
        if (geometry.containsGlobal(global)) {
          val subgroupIndex = linearLocal / subgroup
          val invocation    = Invocation(
            group,
            local,
            global,
            geometry,
            activeGroupSize,
            if (program.vulkan) subgroup else math.min(subgroup, activeLocalCount.raw - subgroupIndex * subgroup),
            subgroup,
            numSubgroups,
            enqueuedSubgroups,
            subgroupIndex,
            linearLocal % subgroup
          )
          // Stage arguments are arrays of invocation records: each invocation addresses its own slice.
          val stageValues =
            if (stageInterfaces.isEmpty) Map.empty[Int, VMValue]
            else
              stageInterfaces.view.flatMap { variable =>
                globalValues.get(variable).collect { case VMValue.Address(pointerType, pointer) =>
                  variable -> VMValue.Address(
                    pointerType,
                    pointer.copy(address = pointer.address + global.x.raw * program.typeSize(pointer.pointee))
                  )
                }
              }.toMap
          // Output initialisers apply to every record, including those never explicitly stored.
          var initialiser = 0
          while (initialiser < stageInitialisers.size) {
            val (variable, bytes) = stageInitialisers(initialiser)
            initialiser += 1
            stageValues.get(variable) match {
              case Some(VMValue.Address(_, pointer)) => bytes.flatMap(groupState.write(pointer, _)) match {
                  case Left(error) => return Left(error)
                  case Right(())   => ()
                }
              case _ => return Left(Fault.InvalidRequest(s"SPIR-V output %$variable has no invocation record"))
            }
          }
          val reused    = if (hasStaticCollectives) reuse.lanesStates(linearLocal) else reuse.execution
          val execution = prepareInvocation(
            program,
            function,
            builtins,
            invocation,
            stageValues,
            reused,
            template,
            privateImage,
            timeline,
            groupState
          ) match {
            case Left(error)  => return Left(error)
            case Right(value) => value
          }
          execution.storage.init = control.strict.map { monitor =>
            val shadow = SparseInitShadow(monitor, dispatch.kernelName, group, "private", Int.MaxValue.toLong)
            shadow.write(0L, privateImage.length)
            privateUninitialised.foreach((at, length) => shadow.clear(at.toLong, length))
            shadow
          }.orNull
          execution.fragmentInvocation = fragment
          execution.sampleMask = maskVariable.flatMap(stageValues.get).collect { case VMValue.Address(_, pointer) =>
            pointer
          }
          execution.fragmentQuad = fragment && groupSize.x == 4 && groupSize.y == 1 && groupSize.z == 1
          execution.subgroupReconvergence = program.usesNonUniformCollectives && !fragment
          execution.helperInvocation = helperVariable.flatMap(stageValues.get) match {
            case Some(VMValue.Address(_, pointer)) => memory.awaitRead(_ => groupState.readScalar(pointer, 1)) match {
                case Left(error)  => return Left(error)
                case Right(value) => value != 0
              }
            case _ => false
          }
          if (hasStaticCollectives) { reuse.lanesStates(linearLocal) = execution; executions += execution }
          else if (deferExecution) executions += execution
          else
            // Deferred host reads retain a frame only when the lane actually suspends.
            resumeInvocation(program, ops, execution, control) match {
              case Left(error)                      => return Left(located(error, timeline, execution))
              case Right(()) if execution.completed => reuse.execution = execution
              case Right(()) if (hasCollectives && execution.memoryPending) || execution.preempted =>
                executions += execution
                reuse.execution = null
              case Right(()) =>
                return Left(
                  Fault.InvalidRequest(
                    "SPIR-V program suspended at a collective absent from its static instruction set"
                  )
                )
            }
        }
        linearLocal += 1
      }
      Right(executions)
    }

    def runGroup(group: Coordinates, groupState: MemoryState, reuse: Reuse): Either[Fault, Unit] =
      prepareGroup(group, groupState, reuse, deferExecution = false).flatMap { executions =>
        val result =
          if (hasCollectives || executions.nonEmpty)
            runWorkgroup(
              program,
              timeline,
              ops,
              executions,
              groupState,
              control,
              context.schedule.forWorkgroup(group)
            )
          else Right(())
        retire(groupState)
        result
      }

    def runSeeded(): Either[Fault, Unit] =
      geometry.groupTotal.refine[Long in 1L ~ 2147483647L] match {
        case Left(_) =>
          Left(Fault.InvalidRequest(s"${geometry.groupTotal} workgroups cannot run on one thread"))
        case Right(total) =>
          Residents.interleave[GroupRun](total.toInt, Residents.Window, context.schedule.forLaunch)(
            index => {
              val run = GroupRun(
                geometry.groupCoordinates(index.toLong.unsafe[Long >= 0]),
                MemoryState(storage, timeline.observer.orNull),
                Reuse(totalLocal)
              )
              run.start().map(_ => run)
            },
            (_, run) => run.step(),
            _.finished,
            (_, _) => (),
            _ => Fault.Hang("SPIR-V workgroups wait on one another")
          )
      }

    control.observer.foreach(_.launched(KernelResources(
      workgroupLanes = geometry.groupVolume,
      subgroupSize = subgroup.unsafe[Int > 0],
      registersPerLane = None,
      sharedBytes = workgroupImage.length.toLong.unsafe[Long >= 0]
    )))
    val result =
      if (context.schedule.seeded) runSeeded()
      else if (inStep)
        Dispatch.forEachGroup(geometry, workgroups) { (_, group, _) =>
          val stepped =
            GroupRun(group, MemoryState(storage, timeline.observer.orNull), Reuse(totalLocal), inStep = true)
          stepped.start().flatMap { _ =>
            var outcome: Either[Fault, Unit] = Right(())
            while (outcome.isRight && !stepped.finished) outcome = stepped.step().map(_ => ())
            outcome
          }
        }
      else
        Dispatch.forEachGroup(geometry, workgroups) { (_, group, _) =>
          if (parallel) runGroup(group, MemoryState(storage, timeline.observer.orNull), Reuse(totalLocal))
          else runGroup(group, state, sequential)
        }
    globalRaces match {
      case null                     => ()
      case shadow: GlobalRaceShadow => shadow.close()
    }
    result
  }

  // Invocation setup fills the machine frame sequentially and fails fast on invalid builtins.
  @SuppressWarnings(Array("scalafix:DisableSyntax.return", "scalafix:DisableSyntax.null", "scalafix:DisableSyntax.var"))
  private def prepareInvocation(
      program: VMProgram,
      function: Function,
      builtins: Vector[PrivateBuiltin],
      invocation: Invocation,
      bindings: Map[Int, VMValue],
      reused: InvocationState | Null,
      template: InvocationValues,
      privateImage: Array[Byte],
      timeline: VMTimeline,
      memory: MemoryState
  ): Either[Fault, InvocationState] = {
    val execution =
      if (reused == null)
        InvocationState(
          invocation,
          template.copy(),
          function,
          function.start + 1,
          -1,
          -1,
          mutable.ArrayDeque.empty[CallFrame],
          timeline,
          memory
        )
      else { reused.reset(invocation, function, memory); reused }
    execution.tracksInstances = program.collectiveFunctions.nonEmpty
    bindings.foreach { case (variable, value) => execution.values.update(variable, value) }
    execution.storage.reset(privateImage)
    var builtin = 0
    while (builtin < builtins.size) {
      val PrivateBuiltin(offset, typeId, kind) = builtins(builtin)
      builtin += 1
      builtinValue(program, typeId, kind, invocation, memory.payloads) match {
        case Left(error)                   => return Left(error)
        case Right(VMValue.Bits(_, lanes)) => program.writeLeaves(typeId, lanes, execution.storage.bytes, offset)
        case Right(VMValue.Address(_, _))  => return Left(Fault.InvalidRequest("SPIR-V builtin is not numeric"))
      }
    }
    Right(execution)
  }

  private val InstructionCompleted: Either[Fault, Unit] = Right(())

  /** Instructions run between budget charges; the shared allowance is charged after they execute. */
  private val ChargeInterval = 1024

  /** Charges one slice may spend, taken alone by a fixed-order invocation and shared by a seeded workgroup. */
  private val SliceCharges = 64

  // The instruction loop exits as soon as the invocation completes, suspends, or faults. Executed instructions are
  // charged in batches so lanes do not contend on the shared allowance; a charge precedes every exit, so an exhausted
  // budget still wins over the outcome of the instructions it no longer covered.
  // ops are polymorphic by design, and the loops run per dispatch or per instruction of one kind
  @SuppressWarnings(Array(
    "scalafix:DisableSyntax.return",
    "scalafix:DisableSyntax.var",
    "scalafix:DisableSyntax.null",
    "bonsai:megamorphic-call"
  ))
  private def resumeInvocation(
      program: VMProgram,
      ops: Array[Op],
      execution: InvocationState,
      control: TaskControl,
      sliceCharges: Int = SliceCharges,
      switching: Array[Boolean] = Array.emptyBooleanArray
  ): Either[Fault, Unit] = {
    val memory = execution.memory
    memory.helperInvocation = execution.helperInvocation
    memory.lane = execution.ordinal
    memory.invocation = execution.storage
    memory.since = execution.readsSince
    execution.preempted = false
    var charged                       = execution.issued
    var slices                        = 0
    val trackPc                       = memory.races != null || memory.init != null || memory.globalInit != null
    val hasSwitching                  = switching.length != 0
    def charge(): Either[Fault, Unit] = {
      val cost = execution.issued - charged
      charged = execution.issued
      if (cost == 0L) InstructionCompleted else control.checkpoint(cost.unsafe[Long > 0])
    }
    while (execution.pc < execution.currentFunction.end) {
      val at = execution.pc
      if (trackPc) memory.pc = at
      val op = ops(at)
      // A fused pair is split where the charge boundary or a possible preemption falls between its halves.
      val split =
        execution.issued - charged == ChargeInterval - 1L ||
          (hasSwitching && (switching(at) || (at + 1 < switching.length && switching(at + 1))))
      val result = if (split) op.firstHalf(execution, memory) else op.run(execution, memory)
      execution.issued += 1L
      result match {
        case Left(_: AddressSpace.Pending.type) =>
          execution.awaitMemory(memory.readStamp)
          return charge()
        case Left(error: Fault) => return charge().flatMap(_ => Left(error))
        case Right(_)           =>
          if (memory.since != AddressSpace.Now) {
            execution.readsSince = AddressSpace.Now
            memory.since = AddressSpace.Now
          }
      }
      if (execution.yielded) return charge()
      if (hasSwitching && switching(at)) { execution.preempted = true; return charge() }
      if (execution.issued - charged == ChargeInterval.toLong) {
        charged += ChargeInterval
        control.checkpoint(ChargeInterval.toLong.unsafe[Long > 0]) match {
          case Left(fault) => return Left(fault)
          case Right(())   =>
            slices += 1
            // Lanes that run on, such as spin-waits, yield so other subgroups make independent forward progress.
            if (slices == sliceCharges) { execution.preempted = true; return Right(()) }
        }
      }
    }
    charge().flatMap(_ =>
      Left(Fault.InvalidRequest(
        s"SPIR-V function %${execution.currentFunction.id} " +
          s"(${program.names.getOrElse(execution.currentFunction.id, "unnamed")}) reached OpFunctionEnd without OpReturn"
      ))
    )
  }

  private def located(fault: Fault, timeline: VMTimeline, execution: InvocationState): Fault =
    fault.at(timeline.location(execution.pc, execution.invocation.groupId, execution.ordinal))

  /** The program's ops, each preceded by a call to `observer` when one is attached; a fused pair reports both halves.
    */
  private def instrumented(ops: Array[Op], timeline: VMTimeline): Array[Op] =
    timeline.observer.fold(ops)(observer => ops.map(instrument(_, timeline, observer)))

  private def instrument(op: Op, timeline: VMTimeline, observer: LaunchObserver): Op = op match {
    case fused: Op.Fused =>
      Op.Fused(
        instrument(fused.first, timeline, observer),
        instrument(fused.second, timeline, observer),
        fused.secondPc
      )
    case single => Observed(single, timeline, observer)
  }

  private class Observed(op: Op, timeline: VMTimeline, observer: LaunchObserver) extends Op {
    def run(execution: InvocationState, memory: MemoryState): AddressSpace.ReadResult[Unit] = {
      // The launch's issue ordinal is its timeline's time axis; only an observed launch needs one.
      val issue = timeline.issue()
      observer
        .instruction(
          timeline.location(execution.pc, execution.invocation.groupId, execution.ordinal),
          View(execution, issue, op.structural)
        )
        .flatMap(_ => op.run(execution, memory))
    }
  }

  private class View(execution: InvocationState, issue: Long, structuralIssue: Boolean) extends InvocationView {
    def function: Int                = execution.currentFunction.id
    def unit: MachineUnit            = execution.unit(MachineUnit.State.Running)
    def issued: Long                 = issue
    def begins: Boolean              = true
    override def pc: Int             = execution.pc
    override def label: Int          = execution.currentLabel
    override def predecessor: Int    = execution.predecessor
    override def callDepth: Int      = execution.calls.size
    override def structural: Boolean = structuralIssue

    override def pipe: Option[Pipe] = {
      val program = execution.values.program
      InstructionPipes.of(
        program.module.instructions(execution.pc),
        program.valueType,
        typeId => program.floatingShape(typeId).map(_._1.raw).orElse(program.matrixShape(typeId).map(_._1.raw)),
        typeId => program.integerShape(typeId).isDefined,
        setId => program.extendedInstructionSets.get(setId).flatMap(name => ExtendedSet.of(name))
      )
    }

    def subgroupSize: Int > 0                    = execution.invocation.subgroupSize.unsafe[Int > 0]
    def eachLane(each: (Int >= 0) => Unit): Unit = each(execution.ordinal)
    def text: String                             = {
      val module = execution.values.program.module
      Printer.render(module, module.instructions(execution.pc))
    }

    def value(id: Int): Option[InvocationView.Value] = execution.values.get(id).map {
      case VMValue.Bits(_, lanes)      => InvocationView.Value.Bits(Vec.from(lanes))
      case VMValue.Address(_, pointer) => InvocationView.Value.Address(pointer.address)
    }
  }

  private def runnable(execution: InvocationState): Boolean =
    !execution.completed && execution.suspended.isEmpty && execution.quadRequest.isEmpty &&
      execution.reconvergenceJoin.isEmpty

  private def waiting(program: VMProgram, executions: mutable.ArrayBuffer[InvocationState]): String =
    executions.view
      .filter(!_.completed)
      .map { execution =>
        val local = execution.invocation.vector(execution.invocation.local(_)).mkString("(", ",", ")")
        execution.suspended match {
          case Some(request) =>
            s"local=$local:${program.module.instructions(request.pc).opcode}@%${request.function}:${request.pc}" +
              s"/scope=${request.scope}"
          case None => s"local=$local:running"
        }
      }
      .take(8)
      .mkString(", ")

  private def noProgress(program: VMProgram, executions: mutable.ArrayBuffer[InvocationState]): Fault = {
    val operations = waiting(program, executions)
    if (executions.exists(_.suspended.exists(_.kind == VMCollectives.Kind.PipeWait)))
      Fault.Hang(s"SPIR-V workgroup deadlocked, waiting on: $operations")
    else Fault.InvalidRequest(s"SPIR-V collective participation diverged within a workgroup: $operations")
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private final class Stepping {
    var starts: Array[Int]    = Array.emptyIntArray
    var uniformPc: Array[Int] = Array.emptyIntArray

    def prepare(executions: mutable.ArrayBuffer[InvocationState]): Unit = {
      val subgroups = if (executions.isEmpty) 0 else executions(executions.size - 1).invocation.subgroupIndex + 1
      starts = new Array[Int](subgroups + 1)
      uniformPc = Array.fill(subgroups)(-1)
      var subgroup = 0
      var index    = 0
      while (subgroup < subgroups) {
        starts(subgroup) = index
        while (index < executions.size && executions(index).invocation.subgroupIndex == subgroup) index += 1
        subgroup += 1
      }
      starts(subgroups) = executions.size
    }
  }

  // One round of workgroup progress, resuming runnable invocations in the schedule's order until the workgroup's
  // slice charges run out; GroupRun calls it per scheduling slice.
  @SuppressWarnings(
    Array(
      "scalafix:DisableSyntax.var",
      "scalafix:DisableSyntax.return",
      "scalafix:DisableSyntax.null"
    )
  )
  private def runRound(
      program: VMProgram,
      timeline: VMTimeline,
      ops: Array[Op],
      executions: mutable.ArrayBuffer[InvocationState],
      memory: MemoryState,
      control: TaskControl,
      schedule: ConcurrencySchedule,
      order: Array[Int] | Null,
      switching: Array[Boolean],
      stepping: Stepping | Null
  ): Either[Fault, Boolean] = {
    var progressed = false
    var budget     = SliceCharges
    if ((order eq null) && (stepping eq null)) {
      var index = 0
      while (index < executions.size && budget > 0) {
        val execution = executions(index)
        if (runnable(execution)) {
          progressed = true
          val before = execution.issued
          resumeInvocation(program, ops, execution, control, budget) match {
            case Left(error) => return Left(located(error, timeline, execution))
            case Right(())   => ()
          }
          budget -= ((execution.issued - before + ChargeInterval - 1) / ChargeInterval).toInt
        }
        index += 1
      }
    } else {
      var picks   = 0
      var stepped = 0L
      while (picks < executions.size && budget > 0)
        if (stepping ne null) {
          val state    = stepping.nn
          var advanced = false
          var subgroup = 0
          while (subgroup < state.uniformPc.length) {
            val start = state.starts(subgroup)
            val end   = state.starts(subgroup + 1)
            var index = start
            if (state.uniformPc(subgroup) >= 0) {
              val shared = state.uniformPc(subgroup)
              var next   = -1
              var same   = true
              while (index < end) {
                val execution = executions(index)
                if (runnable(execution)) {
                  if (execution.pc == shared) {
                    advanced = true
                    val before = execution.issued
                    resumeInvocation(program, ops, execution, control, budget, switching) match {
                      case Left(error) => return Left(located(error, timeline, execution))
                      case Right(())   => ()
                    }
                    stepped += execution.issued - before
                    if (stepped >= ChargeInterval) {
                      budget -= (stepped / ChargeInterval).toInt
                      stepped %= ChargeInterval
                    }
                    picks += 1
                    if (runnable(execution)) {
                      if (next < 0) next = execution.pc
                      else if (execution.pc != next) same = false
                    }
                  } else same = false
                }
                index += 1
              }
              state.uniformPc(subgroup) = if (same) next else -1
            } else {
              var lowest = Int.MaxValue
              while (index < end) {
                val execution = executions(index)
                if (runnable(execution) && execution.pc < lowest) lowest = execution.pc
                index += 1
              }
              index = start
              while (index < end) {
                val execution = executions(index)
                if (runnable(execution) && execution.pc == lowest) {
                  advanced = true
                  val before = execution.issued
                  resumeInvocation(program, ops, execution, control, budget, switching) match {
                    case Left(error) => return Left(located(error, timeline, execution))
                    case Right(())   => ()
                  }
                  stepped += execution.issued - before
                  if (stepped >= ChargeInterval) {
                    budget -= (stepped / ChargeInterval).toInt
                    stepped %= ChargeInterval
                  }
                  picks += 1
                }
                index += 1
              }
              index = start
              var shared = -1
              var same   = true
              while (index < end) {
                val execution = executions(index)
                if (runnable(execution)) {
                  if (shared < 0) shared = execution.pc
                  else if (execution.pc != shared) same = false
                }
                index += 1
              }
              state.uniformPc(subgroup) = if (same) shared else -1
            }
            subgroup += 1
          }
          if (advanced) { progressed = true; picks = 0 }
          else picks = executions.size
        } else {
          val ordering = order.nn
          var count    = 0
          var index    = 0
          while (index < executions.size) {
            val candidate = executions(index)
            if (runnable(candidate)) { ordering(count) = index; count += 1 }
            index += 1
          }
          if (count == 0) picks = executions.size
          else {
            val chosen    = ordering(schedule.pick(ordering, count))
            val execution = executions(chosen)
            progressed = true
            val before = execution.issued
            resumeInvocation(program, ops, execution, control, budget, switching) match {
              case Left(error) => return Left(located(error, timeline, execution))
              case Right(())   => ()
            }
            budget -= ((execution.issued - before + ChargeInterval - 1) / ChargeInterval).toInt
            picks += 1
          }
        }
    }
    if (budget == 0 || (order ne null) || (stepping ne null)) {
      // Lanes the slice did not reach have not reached their next convergence point.
      var index = 0
      while (index < executions.size) {
        val execution = executions(index)
        if (runnable(execution)) execution.preempted = true
        index += 1
      }
    }
    val hadPendingMemory = executions.exists(_.memoryPending)
    if (hadPendingMemory) {
      memory.flushHostReads() match {
        case Left(error) => return Left(error)
        case Right(())   => executions.foreach(_.memoryReady()); progressed = true
      }
    }
    // A deferred read is a transport suspension, not subgroup divergence.
    // Resume those lanes before choosing the active set at a collective.
    val collectivePending =
      executions.exists(execution =>
        execution.suspended.nonEmpty || execution.quadRequest.nonEmpty || execution.reconvergenceJoin.nonEmpty
      )
    if (!hadPendingMemory)
      (if (collectivePending) CollectiveOps.resolve(program, executions, memory) else Right(0)) match {
        case Left(error) => return Left(error)
        case Right(0)
            if executions.exists(!_.completed) && !executions.exists(_.preempted) &&
              !(schedule.seeded && executions.exists(_.suspended.exists(_.kind == VMCollectives.Kind.PipeWait))) =>
          return Left(noProgress(program, executions))
        case Right(resolved) => if (resolved > 0) progressed = true
      }
    Right(progressed)
  }

  // Fixed-path workgroup progress mutates invocation machines in place without allocating per round.
  @SuppressWarnings(
    Array(
      "scalafix:DisableSyntax.var",
      "scalafix:DisableSyntax.return",
      "scalafix:DisableSyntax.null"
    )
  )
  private def runWorkgroup(
      program: VMProgram,
      timeline: VMTimeline,
      ops: Array[Op],
      executions: mutable.ArrayBuffer[InvocationState],
      memory: MemoryState,
      control: TaskControl,
      schedule: ConcurrencySchedule
  ): Either[Fault, Unit] = {
    val order = if (schedule eq ConcurrencySchedule.Fixed) null else Array.ofDim[Int](executions.size)
    while (executions.exists(!_.completed)) {
      if (order eq null) {
        var index = 0
        while (index < executions.size) {
          val execution = executions(index)
          if (runnable(execution))
            resumeInvocation(program, ops, execution, control) match {
              case Left(error) => return Left(located(error, timeline, execution))
              case Right(())   => ()
            }
          index += 1
        }
      } else {
        val ordering = order.nn
        var count    = 0
        while (count < order.length) { ordering(count) = count; count += 1 }
        var i = count - 1
        while (i > 0) {
          val j   = schedule.choose(i + 1)
          val tmp = ordering(i)
          ordering(i) = ordering(j)
          ordering(j) = tmp
          i -= 1
        }
        var step = 0
        while (step < count) {
          val execution = executions(ordering(step))
          if (runnable(execution))
            resumeInvocation(program, ops, execution, control) match {
              case Left(error) => return Left(located(error, timeline, execution))
              case Right(())   => ()
            }
          step += 1
        }
      }
      val hadPendingMemory = executions.exists(_.memoryPending)
      if (hadPendingMemory) {
        memory.flushHostReads() match {
          case Left(error) => return Left(error)
          case Right(())   => executions.foreach(_.memoryReady())
        }
      }
      // A deferred read is a transport suspension, not subgroup divergence.
      // Resume those lanes before choosing the active set at a collective.
      if (!hadPendingMemory) CollectiveOps.resolve(program, executions, memory) match {
        case Left(error)                                                                    => return Left(error)
        case Right(0) if executions.exists(!_.completed) && !executions.exists(_.preempted) =>
          return Left(noProgress(program, executions))
        case Right(_) => ()
      }
    }
    Right(())
  }

  private def builtinValue(
      program: VMProgram,
      typeId: Int,
      builtin: Int,
      invocation: Invocation,
      payloads: WorkGraph.Runtime
  ): Either[Fault, VMValue] = {
    val lanes: Either[Fault, Array[Long]] = builtin match {
      case BuiltIn.NumWorkgroups                 => Right(invocation.vector(invocation.numWorkgroups(_)))
      case BuiltIn.WorkgroupSize                 => Right(invocation.vector(invocation.workgroupSize(_)))
      case BuiltIn.WorkgroupId if program.vulkan =>
        Right(Array(
          invocation.group(0) + invocation.globalOffset(0) / invocation.enqueuedWorkgroupSize(0),
          invocation.group(1) + invocation.globalOffset(1) / invocation.enqueuedWorkgroupSize(1),
          invocation.group(2) + invocation.globalOffset(2) / invocation.enqueuedWorkgroupSize(2)
        ))
      case BuiltIn.WorkgroupId           => Right(invocation.vector(invocation.group(_)))
      case BuiltIn.LocalInvocationId     => Right(invocation.vector(invocation.local(_)))
      case BuiltIn.GlobalInvocationId    => Right(invocation.vector(invocation.global(_)))
      case BuiltIn.LocalInvocationIndex  => Right(Array(invocation.linearLocal))
      case BuiltIn.WorkDim               => Right(Array(invocation.workDim.toLong))
      case BuiltIn.GlobalSize            => Right(invocation.vector(invocation.globalSize(_)))
      case BuiltIn.EnqueuedWorkgroupSize => Right(invocation.vector(invocation.enqueuedWorkgroupSize(_)))
      case BuiltIn.GlobalOffset          => Right(invocation.vector(invocation.globalOffset(_)))
      case BuiltIn.GlobalLinearId        => Right(
          Array(
            (invocation.global(0) - invocation.globalOffset(0)) + invocation.globalSize(0) *
              ((invocation.global(1) - invocation.globalOffset(1)) +
                invocation.globalSize(1) * (invocation.global(2) - invocation.globalOffset(2)))
          )
        )
      case BuiltIn.WorkgroupLinearId => Right(
          Array(
            invocation.group(0) + invocation.numWorkgroups(0) *
              (invocation.group(1) + invocation.numWorkgroups(1) * invocation.group(2))
          )
        )
      case maskKind @ (BuiltIn.SubgroupEqMask | BuiltIn.SubgroupGeMask | BuiltIn.SubgroupGtMask | BuiltIn.SubgroupLeMask | BuiltIn.SubgroupLtMask) =>
        val local         = invocation.subgroupLocal
        val (from, until) = maskKind match {
          case BuiltIn.SubgroupEqMask => (local, local + 1)
          case BuiltIn.SubgroupGeMask => (local, invocation.maxSubgroupSize)
          case BuiltIn.SubgroupGtMask => (local + 1, invocation.maxSubgroupSize)
          case BuiltIn.SubgroupLeMask => (0, local + 1)
          case _                      => (0, local)
        }
        Right(Array.tabulate(4)(Collective.ballotLanes(from, Math.min(until, invocation.maxSubgroupSize), _)))
      // The Vulkan runtime exposes one physical device in each device group.
      case BuiltIn.DeviceIndex if program.vulkan => Right(Array(0L))
      case BuiltIn.SubgroupSize                  => Right(Array(invocation.subgroupSize.toLong))
      case BuiltIn.SubgroupMaxSize               => Right(Array(invocation.maxSubgroupSize.toLong))
      case BuiltIn.NumSubgroups                  => Right(Array(invocation.numSubgroups))
      case BuiltIn.NumEnqueuedSubgroups          => Right(Array(invocation.enqueuedSubgroups))
      case BuiltIn.SubgroupId                    => Right(Array(invocation.subgroupIndex.toLong))
      case BuiltIn.SubgroupLocalInvocationId     => Right(Array(invocation.subgroupLocal.toLong))
      case BuiltIn.RemainingRecursionLevelsAMDX  => Right(Array(payloads.remainingRecursion))
      case BuiltIn.ShaderIndexAMDX               => Right(Array(payloads.shaderIndex))
      case value                                 => Left(Fault.Unsupported(s"SPIR-V BuiltIn $value is not implemented"))
    }
    lanes.flatMap(values =>
      program.integerShape(typeId) match {
        case Some((width, count)) if count == values.length =>
          values.mapInPlace(_ & mask(width))
          Right(VMValue.Bits(typeId, values))
        case Some((_, count)) =>
          Left(
            Fault.InvalidRequest(
              s"SPIR-V BuiltIn $builtin requires ${values.length} integer lanes, result type %$typeId has $count"
            )
          )
        case None =>
          Left(
            Fault.InvalidRequest(
              s"SPIR-V BuiltIn $builtin result type %$typeId is not an integer scalar or vector"
            )
          )
      }
    )
  }

}
