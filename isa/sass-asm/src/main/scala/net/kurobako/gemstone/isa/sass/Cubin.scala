package net.kurobako.gemstone.isa.sass

import cats.syntax.all.*
import net.kurobako.gemstone.*
import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.elf.*
import net.kurobako.gemstone.isa.catalogue.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.profile.Architecture
import net.kurobako.gemstone.vm.*
import scala.annotation.tailrec
import scala.collection.mutable
import scala.reflect.ClassTag

/** Bounds-checked CUDA ELF metadata. Instruction decoding is deliberately separate from module loading. */
object Cubin {
  case class Section(
      index: Int >= 0,
      name: String,
      kind: Int,
      flags: Long,
      size: Int >= 0,
      link: Int >= 0,
      info: Int,
      bytes: Vec[Byte]
  ) {
    def isRelocation: Boolean = kind == SectionType.RelocationWithAddend || kind == SectionType.Relocation
  }
  case class Parameter(ordinal: Int >= 0, offset: Int >= 0, size: Int > 0, pointer: Boolean = false)
  case class Kernel(
      name: NonEmpty[String],
      section: Int >= 0,
      parameterBase: Int >= 0,
      parameterSize: Int >= 0,
      parameters: Vec[Parameter],
      requiredCluster: LaunchGeometry.Dimensions = LaunchGeometry.Dimensions.One,
      explicitCluster: Boolean = false,
      registerCount: Int >= 0 = 0,
      sharedSizeBytes: Int >= 0 = 0,
      localSizeBytes: Int >= 0 = 0,
      maxThreadsPerBlock: Option[Int > 0] = None
  ) {
    // constant loads are word-sized, so a trailing narrow parameter is readable up to the next word boundary
    def parameterExtent: Int = (parameterSize + 3) / 4 * 4
  }
  case class Global(
      name: NonEmpty[String],
      bytes: Vec[Byte],
      constantSection: Option[Int >= 0] = None,
      offset: Int >= 0 = 0,
      section: Int >= 0 = 0,
      declared: Option[NonEmpty[String]] = None,
      size: Option[Long >= 0] = None
  ) {
    def symbol: NonEmpty[String] = declared.getOrElse(name)

    def extent: Long >= 0 = size.getOrElse(bytes.size.toLong.unsafe[Long >= 0])
  }
  case class Module(sm: Int >= 35, sections: Vec[Section], kernels: Vec[Kernel], globals: Vec[Global])

  case class ConstantRelocation(section: Int >= 0, offset: Int >= 0, target: NonEmpty[String], addend: Long)

  /** A data pointer stored in an initialised global, resolved to the address of `target` once both are bound. */
  case class GlobalRelocation(destination: NonEmpty[String], offset: Int >= 0, target: NonEmpty[String], addend: Long)

  private object RelocationKind {
    val Address64                = 2L
    val GenericAddress64         = 4L
    val FunctionDescriptor64     = 0x23L
    val KeplerImmediateLow32     = 0x0dL
    val KeplerImmediateHigh32    = 0x0eL
    val VoltaImmediateLow32      = 0x38L
    val VoltaImmediateHigh32     = 0x39L
    val ImmediateLow32           = 0x2bL
    val ImmediateHigh32          = 0x2cL
    val KeplerCall               = 0x0cL
    val MaxwellCall              = 0x2aL
    val VoltaCall                = 0x3aL
    val HopperCall               = 0x4bL
    val SharedDisplacement       = 0x4aL
    val SharedCopyDisplacement   = 0x64L
    val ConstantOffset           = 0x40L
    val ConstantDisplacement     = 0x42L
    val MovSharedImmediate       = 0x37L
    val UMovConstantImmediate    = 0x3bL
    val RelocatorLow             = 0x44L
    val RelocatorHigh            = 0x45L
    val FunctionDescriptorLow32  = 0x3eL
    val FunctionDescriptorHigh32 = 0x3fL

    def isFunctionDescriptor(kind: Long): Boolean = kind == FunctionDescriptorLow32 || kind == FunctionDescriptorHigh32
  }

  /** CUDA device-runtime functions the driver links into a module, by the address the VM binds each to: an address no
    * allocation reaches, which calls through it recognise.
    */
  val DriverFunctions: Map[NonEmpty[String], Long] =
    Vec[NonEmpty[String]](
      "vprintf",
      "malloc",
      "free",
      "__assertfail",
      "__cuda_syscall_CGS_get_intrinsic_handle",
      "__cuda_syscall_CGS_sync",
      "cnpGetParameterBufferV2",
      "cnpLaunchDeviceV2",
      "cnpSetLastError",
      "cnpStreamCreate",
      "cnpStreamDestroy",
      "cnpCtxSynchronize"
    ).zipWithIndex
      .map((name, index) => name -> (0xffffff0000000000L | ((index + 1).toLong << 4))).toMap

  private val MaximumImageSize = 64 * 1024 * 1024

  private def check(condition: Boolean, detail: => NonEmpty[String]): Either[NonEmpty[String], Unit] =
    Either.cond(condition, (), detail)

  def relocationEntries(section: Section): Either[NonEmpty[String], Vec[elf.Relocation]] =
    if (!section.isRelocation || section.bytes.size != section.size.raw) Left("invalid cubin relocation table")
    else elf.relocations(section.bytes, section.kind == SectionType.RelocationWithAddend, 0)

  private def relocationSymbols(module: Module, table: Section): Either[NonEmpty[String], Vec[elf.Symbol]] = for {
    symbols <- module.sections.lift(table.link).filter(_.kind == SectionType.SymbolTable)
      .toRight[NonEmpty[String]]("invalid cubin relocation symbol table")
    strings <- module.sections.lift(symbols.link).filter(_.kind == SectionType.StringTable)
      .toRight[NonEmpty[String]]("invalid cubin relocation string table")
    entries <- elf.symbols(symbols.bytes, strings.bytes, 0)
  } yield entries

  private def relocationGlobals(
      module: Module,
      table: Section
  ): Either[NonEmpty[String], (Long >= 0) => Either[NonEmpty[String], Global]] = for {
    entries <- relocationSymbols(module, table)
  } yield symbolIndex =>
    for {
      symbol <- Option.when(symbolIndex < entries.size.toLong)(entries(symbolIndex.toInt))
        .toRight[NonEmpty[String]]("invalid cubin relocation symbol")
      name <- symbol.name.toRight[NonEmpty[String]]("invalid cubin relocation symbol")
      _    <- check(
        (symbol.kind.raw == SymbolKind.Object || symbol.kind.raw >= SymbolKind.LoProc) && symbol.section > 0 &&
          module.sections.lift(symbol.section).exists(section =>
            section.name.startsWith(".nv.global") || section.name.startsWith(".nv.constant")
          ),
        s"unsupported cubin relocation target '$name'"
      )
      global <- module.globals.find(global =>
        global.symbol == name && global.offset.toLong == symbol.value &&
          (global.section.raw == 0 || global.section.raw == symbol.section.raw)
      ).toRight[NonEmpty[String]](s"unsupported cubin relocation target '$name'")
    } yield global

  private def resolvedRelocations[A: ClassTag](module: Module, table: Section)(
      resolve: (elf.Relocation, (Long >= 0) => Either[NonEmpty[String], Global]) => Either[NonEmpty[String], A]
  ): Either[NonEmpty[String], Vec[A]] =
    relocationEntries(table).flatMap { entries =>
      if (entries.isEmpty) Right(Vec.empty)
      else relocationGlobals(module, table).flatMap(globals => entries.traverse(resolve(_, globals)))
    }

  /** A kernel's code followed by that of the functions it references, and their callees in turn, each at its offset in
    * the combined image.
    */
  case class Linked(sections: Vec[Section]) {
    val bases: Map[Int, Int] = sections.map(_.index.raw).zip(sections.scanLeft(0)(_ + _.bytes.size)).toMap
    def text: Vec[Byte]      = sections.flatMap(_.bytes)
  }

  private def referencedFunctions(module: Module, section: Int): Either[NonEmpty[String], Vec[Int]] =
    module.sections.filter(table => table.isRelocation && table.info == section).flatTraverse { table =>
      relocationEntries(table).flatMap { entries =>
        if (entries.isEmpty) Right(Vec.empty[Int])
        else
          relocationSymbols(module, table).map(symbols =>
            entries.filterNot(entry => RelocationKind.isFunctionDescriptor(entry.kind))
              .flatMap(entry => Option.when(entry.symbol < symbols.size.toLong)(symbols(entry.symbol.toInt)))
              .filter(symbol =>
                symbol.kind.raw == SymbolKind.Function && symbol.section > 0 &&
                  module.sections.lift(symbol.section).exists(_.name.startsWith(".text."))
              ).map(_.section.raw)
          )
      }
    }

  def link(module: Module, kernel: Kernel): Either[NonEmpty[String], Linked] = {
    def visit(order: Vec[Int], pending: Vec[Int]): Either[NonEmpty[String], Vec[Int]] = pending.headOption match {
      case None          => Right(order)
      case Some(section) =>
        referencedFunctions(module, section).flatMap { found =>
          val seen  = order.toSet
          val fresh = found.distinct.filterNot(seen)
          visit(order ++ fresh, pending.tail ++ fresh)
        }
    }
    visit(Vec(kernel.section.raw), Vec(kernel.section.raw)).map(order => Linked(order.map(module.sections(_))))
  }

  /** Symbolic CUDA address halves attached to immediate moves, and calls to the driver's device runtime or to linked
    * code, before VM register lowering. An address half of linked code is a code address, an offset in the combined
    * image.
    */
  object TextRelocation {
    def resolve(
        module: Cubin.Module,
        kernel: Cubin.Kernel,
        function: DecodedFunction,
        boundSymbols: Set[NonEmpty[String]]
    ): Either[NonEmpty[String], Map[Int >= 0, TextRelocation]] = {
      val generation       = Generation.of(module.sm)
      val instructionBytes = generation.instructionBytes
      val instructions     = function.instructions.map(instruction => instruction.address -> instruction).toMap
      def high(kind: Long): Either[NonEmpty[String], Boolean] = kind match {
        case RelocationKind.KeplerImmediateLow32 if generation == Generation.Kepler  => Right(false)
        case RelocationKind.KeplerImmediateHigh32 if generation == Generation.Kepler => Right(true)
        case RelocationKind.VoltaImmediateLow32 if generation == Generation.Modern   => Right(false)
        case RelocationKind.VoltaImmediateHigh32 if generation == Generation.Modern  => Right(true)
        case RelocationKind.ImmediateLow32 if generation == Generation.Maxwell       => Right(false)
        case RelocationKind.ImmediateHigh32 if generation == Generation.Maxwell      => Right(true)
        case kind => Left(s"unsupported cubin text relocation kind 0x${kind.toHexString}")
      }
      def call(kind: Long): Boolean = kind match {
        case RelocationKind.KeplerCall  => generation == Generation.Kepler
        case RelocationKind.MaxwellCall => generation == Generation.Maxwell
        case RelocationKind.VoltaCall   => generation == Generation.Modern
        case RelocationKind.HopperCall  => module.sm >= 90
        case _                          => false
      }
      def move(instruction: DecodedInstruction): Boolean =
        instruction.modifiers.isEmpty && instruction.operands.size == 2 &&
          ((instruction.operation.form, instruction.operands.head) match {
            case (_: Form.Mov | _: Form.Mov32i, Operand.Register(RegisterBank.R, _)) => true
            case (_: Form.Umov, Operand.Register(RegisterBank.UR, _))                => true
            case _                                                                   => false
          })
      def calling(instruction: DecodedInstruction): Boolean = instruction.operation.form match {
        case _: Form.Cal | _: Form.Jcal | _: Form.Call => true
        case _                                         => false
      }
      link(module, kernel).flatMap { linked =>
        module.sections.filter(section => section.isRelocation && linked.bases.contains(section.info)).flatTraverse {
          table =>
            val text = module.sections(table.info)
            val base = linked.bases(table.info)
            for {
              entries <- relocationEntries(table)
              symbols <- if (entries.isEmpty) Right(Vec.empty[elf.Symbol]) else relocationSymbols(module, table)
              globals <- if (entries.isEmpty) Right((_: Long >= 0) => Left[NonEmpty[String], Global]("no symbols"))
              else relocationGlobals(module, table)
              resolved <- entries.traverse { relocation =>
                val entry =
                  Option.when(relocation.symbol < symbols.size.toLong)(symbols(relocation.symbol.toInt))
                val symbol                              = entry.filter(_.kind.raw == SymbolKind.Function)
                def inImage(found: elf.Symbol): Boolean = found.section > 0 && linked.bases.contains(found.section)
                def address(found: elf.Symbol): Long    =
                  linked.bases(found.section) + found.value + relocation.addend.getOrElse(0L)
                for {
                  _ <- check(
                    relocation.offset >= 0 && relocation.offset <= text.bytes.size.toLong - instructionBytes &&
                      relocation.offset % instructionBytes == 0,
                    "cubin text relocation exceeds or misaligns its instruction"
                  )
                  offset      <- (base + relocation.offset).toInt.refine[Int >= 0]
                  instruction <- instructions.get(offset)
                    .toRight[NonEmpty[String]]("cubin text relocation has no decoded instruction")
                  found <- symbol.flatMap(found => found.name.map(found -> _)) match {
                    case _
                        if relocation.kind.raw == RelocationKind.SharedDisplacement ||
                          relocation.kind.raw == RelocationKind.SharedCopyDisplacement =>
                      for {
                        shared <- entry.toRight[NonEmpty[String]]("invalid cubin relocation symbol")
                        _      <- check(
                          holds(instruction.operands) {
                            case _: Operand.Address => true
                            case _                  => false
                          },
                          "cubin address relocation requires an address operand"
                        )
                        displacement <- sharedOffset(module, kernel, shared, relocation.addend.getOrElse(0L))
                      } yield TextRelocation(
                        kernel.name,
                        0L,
                        high = false,
                        displacement = Some(displacement),
                        replace = relocation.addend.nonEmpty,
                        operand = Option.when(relocation.kind.raw == RelocationKind.SharedCopyDisplacement)(0)
                      )
                    case _
                        if relocation.kind.raw == RelocationKind.RelocatorLow ||
                          relocation.kind.raw == RelocationKind.RelocatorHigh =>
                      for {
                        _ <- check(
                          instruction.mnemonic.raw == "NOP" || instruction.mnemonic.raw == "YIELD",
                          s"cubin relocator slot holds ${instruction.mnemonic.raw}, not a NOP or YIELD"
                        )
                      } yield TextRelocation(kernel.name, 0L, high = false, relocator = true)
                    case _
                        if relocation.kind.raw == RelocationKind.ConstantOffset ||
                          relocation.kind.raw == RelocationKind.ConstantDisplacement =>
                      for {
                        target <- entry.toRight[NonEmpty[String]]("invalid cubin relocation symbol")
                        _      <- module.sections.lift(target.section)
                          .filter(section => isConstantSection(section.name))
                          .toRight[NonEmpty[String]]("cubin constant relocation requires a constant target")
                        _ <- check(
                          holds(instruction.operands) {
                            case _: Operand.ConstantBank => true
                            case _                       => false
                          },
                          "cubin constant relocation requires a constant operand"
                        )
                      } yield TextRelocation(
                        kernel.name,
                        0L,
                        high = false,
                        constant = Some(target.value + relocation.addend.getOrElse(0L)),
                        replace = relocation.addend.nonEmpty
                      )
                    case _
                        if (relocation.kind.raw == RelocationKind.MovSharedImmediate ||
                          relocation.kind.raw == RelocationKind.UMovConstantImmediate) && move(instruction) =>
                      for {
                        target  <- entry.toRight[NonEmpty[String]]("invalid cubin relocation symbol")
                        section <- module.sections.lift(target.section)
                          .toRight[NonEmpty[String]]("invalid cubin relocation section")
                        immediate <- OperandQueries.integer(instruction.operands(1))
                          .toRight[NonEmpty[String]]("cubin text relocation requires an immediate move source")
                        _ <- check(
                          relocation.addend.nonEmpty || immediate == 0,
                          "nonzero implicit cubin text relocation addend is not implemented"
                        )
                        addend = relocation.addend.getOrElse(0L)
                        resolved <-
                          if (isConstantSection(section.name)) Right(target.value + addend)
                          else sharedOffset(module, kernel, target, addend)
                      } yield TextRelocation(
                        target.name.getOrElse(kernel.name),
                        0L,
                        high = false,
                        value = Some(resolved)
                      )
                    case Some((found, _)) if call(relocation.kind) && inImage(found) =>
                      check(calling(instruction), "cubin call relocation requires a call instruction")
                        .map(_ => TextRelocation(kernel.name, address(found), high = false, call = true))
                    case Some((_, name)) if call(relocation.kind) =>
                      check(
                        DriverFunctions.contains(name) && calling(instruction),
                        s"calls to device function '$name' outside the kernel are not linked"
                      ).map(_ => TextRelocation(name, 0L, high = false, call = true))
                    case Some((_, name))
                        if RelocationKind.isFunctionDescriptor(relocation.kind) && generation == Generation.Modern =>
                      for {
                        _ <- check(
                          module.kernels.exists(_.name == name) && move(instruction),
                          s"cubin function descriptor of '$name' requires a kernel and an immediate 32-bit move"
                        )
                      } yield TextRelocation(
                        name,
                        0L,
                        relocation.kind.raw == RelocationKind.FunctionDescriptorHigh32,
                        descriptor = true
                      )
                    case Some((found, _)) if inImage(found) =>
                      for {
                        upper <- high(relocation.kind)
                        _     <- check(move(instruction), "cubin text relocation requires an immediate 32-bit MOV")
                      } yield TextRelocation(kernel.name, address(found), upper)
                    case _ =>
                      for {
                        upper <- high(relocation.kind)
                        _     <- check(
                          move(instruction),
                          "cubin text relocation requires an immediate 32-bit MOV, MOV32I or UMOV"
                        )
                        immediate <- OperandQueries.integer(instruction.operands(1))
                          .toRight[NonEmpty[String]]("cubin text relocation requires an immediate move source")
                        _ <- check(
                          relocation.addend.nonEmpty || immediate == 0,
                          "nonzero implicit cubin text relocation addend is not implemented"
                        )
                        global <- globals(relocation.symbol)
                        _ <- check(boundSymbols(global.name), s"unbound cubin text relocation target '${global.name}'")
                      } yield TextRelocation(global.name, relocation.addend.getOrElse(0L), upper)
                  }
                } yield offset -> found
              }
            } yield resolved
        }.flatMap { entries =>
          val shared = entries.groupBy(_._1).filter(_._2.size > 1)
          check(shared.values.forall(_.forall(_._2.relocator)), "overlapping cubin text relocations")
            .map(_ => entries.toMap)
        }
      }
    }
  }

  /** An address half of `symbol` plus `addend`, or with `call`, a call to the driver function `symbol`. A relocation of
    * the kernel's own name names linked code, the combined image offset `addend`. A `descriptor` half is of the kernel
    * `symbol`'s function descriptor, which a device-side launch names its child by.
    */
  case class TextRelocation(
      symbol: NonEmpty[String],
      addend: Long,
      high: Boolean,
      call: Boolean = false,
      descriptor: Boolean = false,
      displacement: Option[Long] = None,
      constant: Option[Long] = None,
      value: Option[Long] = None,
      replace: Boolean = false,
      operand: Option[Int] = None,
      relocator: Boolean = false
  )

  private val ConstantSection = "\\.nv\\.constant[1-9][0-9]*(?:\\..*)?".r

  private def isSharedSection(name: String): Boolean =
    name.startsWith(".nv.shared") || name.startsWith(".nv_debug.shared")

  private def sharedOffset(
      module: Module,
      kernel: Kernel,
      symbol: elf.Symbol,
      addend: Long
  ): Either[NonEmpty[String], Long] = {
    val name = symbol.name.fold("?")(_.raw)
    if (symbol.section == 0) {
      for {
        _ <- check(
          symbol.kind.raw == SymbolKind.Object || symbol.kind.raw >= SymbolKind.LoProc,
          s"cubin shared relocation target '$name' is not a data object"
        )
        fixed = module.sections.find(_.name == s".nv.shared.${kernel.name}").fold(0L)(_.size.raw.toLong)
      } yield fixed + symbol.value + addend
    } else
      module.sections.lift(symbol.section).filter(section => isSharedSection(section.name))
        .toRight[NonEmpty[String]](s"cubin shared relocation target '$name' is not shared")
        .map(_ => symbol.value + addend)
  }

  private def holds(operands: Vec[Operand])(selected: Operand => Boolean): Boolean = {
    def loop(operand: Operand): Boolean =
      selected(operand) ||
        (operand match {
          case Operand.Qualified(inner, _)   => loop(inner)
          case Operand.Group(values)         => values.exists(loop)
          case Operand.Unary(inner, _, _, _) => loop(inner)
          case _                             => false
        })
    operands.exists(loop)
  }

  /** CUDA ELF R_CUDA_64 data pointers stored in constant banks. */
  def constantRelocations(module: Module): Either[NonEmpty[String], Vec[ConstantRelocation]] =
    module.sections.filter(section =>
      section.isRelocation &&
        module.sections.lift(section.info).exists(target =>
          ConstantSection.matches(target.name)
        )
    ).flatTraverse { table =>
      val bank = module.sections(table.info)
      // ptxas binds driver system calls, such as sm_120's copies into other cluster CTAs, through bank 4; the VM
      // provides none beyond the driver functions, and reaching a call through one traps.
      val symbols  = relocationSymbols(module, table).getOrElse(Vec.empty[elf.Symbol])
      val syscalls =
        symbols.indices.filter(index =>
          symbols(index).name.exists(name => name.raw.startsWith("__cuda_syscall_") && !DriverFunctions.contains(name))
        ).map(_.toLong).toSet
      val drivers = symbols.indices.flatMap(index =>
        symbols(index).name.filter(name =>
          DriverFunctions.contains(name) && symbols(index).kind.raw == SymbolKind.Function &&
            symbols(index).section == 0
        ).map(index.toLong -> _)
      ).toMap
      resolvedRelocations(module, table) { (entry, globals) =>
        if (syscalls(entry.symbol)) Right(Option.empty[ConstantRelocation])
        else if (drivers.contains(entry.symbol))
          for {
            _ <- check(entry.kind.raw == RelocationKind.Address64, "unsupported constant relocation kind")
            _ <- check(
              entry.offset >= 0 && entry.offset <= bank.bytes.size.toLong - 8L,
              "constant relocation exceeds bank"
            )
            offset <- entry.offset.toInt.refine[Int >= 0]
          } yield Some(ConstantRelocation(bank.index, offset, drivers(entry.symbol), 0L))
        else
          for {
            _ <- check(entry.kind.raw == RelocationKind.Address64, "unsupported constant relocation kind")
            _ <-
              check(
                entry.offset >= 0 && entry.offset <= bank.bytes.size.toLong - 8L,
                "constant relocation exceeds bank"
              )
            offset <- entry.offset.toInt.refine[Int >= 0]
            global <- globals(entry.symbol)
          } yield Some(ConstantRelocation(
            bank.index,
            offset,
            global.name,
            entry.addend.getOrElse(LittleEndian.decodeInt64(bank.bytes, offset))
          ))
      }.map(_.flatten)
    }.flatMap { result =>
      check(
        result.groupBy(_.section).values.forall { entries =>
          entries.sortBy(_.offset).sliding(2).forall(pair =>
            pair.size < 2 || pair(0).offset.raw + 8 <= pair(1).offset
          )
        },
        "overlapping constant relocations"
      ).map(_ => result)
    }

  private def initialisedGlobalTable(module: Module, table: Section): Boolean =
    table.isRelocation && table.size != 0 && module.sections.lift(table.info).exists(_.name.startsWith(".nv.global"))

  /** Data pointers in initialised globals, which resolve once the globals they name are bound. */
  def globalRelocations(module: Module): Either[NonEmpty[String], Vec[GlobalRelocation]] =
    module.sections.filter(initialisedGlobalTable(module, _)).flatTraverse { table =>
      resolvedRelocations(module, table) { (entry, globals) =>
        if (entry.kind.raw == RelocationKind.FunctionDescriptor64) Right(Option.empty[GlobalRelocation])
        else
          for {
            _ <- check(
              entry.kind.raw == RelocationKind.Address64 || entry.kind.raw == RelocationKind.GenericAddress64,
              "unsupported global relocation kind"
            )
            offset <-
              entry.offset.toInt.refine[Int >= 0].left.map(_ => "invalid global relocation offset": NonEmpty[String])
            destination <- module.globals.find(global =>
              global.section.raw == table.info && global.offset.raw <= offset.raw &&
                offset.raw + 8L <= global.offset.raw.toLong + global.extent.raw
            ).toRight[NonEmpty[String]]("global relocation lies outside every global")
            target <- globals(entry.symbol)
            within = (offset.raw - destination.offset.raw).unsafe[Int >= 0]
            base   = entry.addend.getOrElse(
              if (within.raw + 8 <= destination.bytes.size) LittleEndian.decodeInt64(destination.bytes, within)
              else 0L
            )
          } yield Some(
            target.constantSection.fold(GlobalRelocation(destination.name, within, target.name, base))(section =>
              GlobalRelocation(destination.name, within, constantSymbol(section), base + target.offset.raw)
            )
          )
      }.map(_.flatten)
    }

  def relocateConstants(
      module: Module,
      addresses: Map[NonEmpty[String], GuestAddress]
  ): Either[NonEmpty[String], Module] =
    constantRelocations(module).flatMap { relocations =>
      def address(target: NonEmpty[String]): Option[Long] =
        addresses.get(target).map(_.raw).orElse(DriverFunctions.get(target))
      relocations.find(relocation => address(relocation.target).isEmpty) match {
        case Some(relocation) => Left(s"unbound constant relocation target '${relocation.target}'")
        case None             =>
          val banks = relocations.groupBy(_.section)
          Right(module.copy(sections = module.sections.map { section =>
            banks.get(section.index) match {
              case Some(entries) =>
                val data = Vec.toArray(section.bytes)
                entries.foreach(entry =>
                  address(entry.target).foreach(found =>
                    LittleEndian.write(found + entry.addend, data, entry.offset, 8)
                  )
                )
                section.copy(bytes = Vec.unsafeWrapArray(data))
              case None if section.isRelocation && section.info.refine[Int >= 0].toOption.exists(banks.contains(_)) =>
                section.copy(size = 0, bytes = Vec.empty)
              case None => section
            }
          }))
      }
    }

  private def validName(name: String): Boolean = {
    def initial(c: Char): Boolean =
      (c >= 'A' && c <= 'Z') ||
        (c >= 'a' && c <= 'z') || c == '_' || c == '$'
    name.headOption.exists(initial(_)) && name.tail.forall(c => initial(c) || (c >= '0' && c <= '9') || c == '.')
  }

  /** User constant banks are `.nv.constant<bank>` or kernel-scoped `.nv.constant<bank>.<kernel>`; bank 0 holds kernel
    * parameters.
    */
  def isConstantSection(name: String): Boolean = name match {
    case s".nv.constant$suffix" =>
      val bank = suffix.takeWhile(c => c >= '0' && c <= '9')
      bank.headOption.exists(_ != '0') && (bank.length == suffix.length || suffix(bank.length) == '.')
    case _ => false
  }

  def constantSections(module: Module): Vec[Section] =
    module.sections.filter(section => isConstantSection(section.name))

  /** The driver reports the module-wide user constant bank as every kernel's constant size. */
  def constSizeBytes(module: Module): Int >= 0 =
    module.sections.find(_.name == ".nv.constant3").fold(0: Int >= 0)(_.size)

  /** The program-global name under which a constant bank section is bound. */
  def constantSymbol(section: Int >= 0): NonEmpty[String] = s"__sass_const$section"

  private def attributes(info: Vec[Byte]): Either[NonEmpty[String], Vec[(Int, Vec[Byte])]] = {
    @annotation.tailrec
    def loop(offset: Int, result: Vec[(Int, Vec[Byte])]): Either[NonEmpty[String], Vec[(Int, Vec[Byte])]] =
      if (offset == info.size) Right(result)
      else if (offset + 4 > info.size) Left("truncated cubin attribute")
      else {
        val format    = info(offset) & 255
        val attribute = info(offset + 1) & 255
        val size      = LittleEndian.decodeUInt16(info, offset + 2)
        if (format < 1 || format > 4 || (format == 4 && size > info.size - offset - 4)) Left("invalid cubin attribute")
        else {
          val value = if (format == 4) info.slice(offset + 4, offset + 4 + size) else info.slice(offset + 2, offset + 4)
          loop(offset + 4 + (if (format == 4) size.raw else 0), result :+ (attribute -> value))
        }
      }
    loop(0, Vec.empty)
  }

  /** `image` with `kernel`'s code replaced by `text` of the same size. Code offsets that `.nv.info` records, such as
    * exits and barriers, must still hold.
    */
  def patchKernel(image: Vec[Byte], kernel: NonEmpty[String], text: Vec[Byte]): Either[NonEmpty[String], Vec[Byte]] =
    for {
      module  <- decode(image)
      target  <- module.kernels.find(_.name == kernel).toRight(s"kernel $kernel is not in the cubin": NonEmpty[String])
      parsed  <- Image.parse(image)
      section <- parsed.sections.lift(target.section)
        .toRight(s"kernel $kernel names a missing section": NonEmpty[String])
      patched <- parsed.patched(section, text)
    } yield patched.bytes

  // EIATTR_EXIT_INSTR_OFFSETS and EIATTR_S2RCTAID_INSTR_OFFSETS, which follow from the code itself.
  private val ExitOffsets  = 0x1c
  private val CtaidOffsets = 0x1d
  // Other EIATTR lists of instruction offsets, which only the code's author can carry across an edit.
  private val AuthoredOffsets = Set(0x25, 0x27, 0x28, 0x2d, 0x31, 0x34, 0x39, 0x3a)
  private val Ctaids          = Set(SpecialRegister.SR_CTAID_X, SpecialRegister.SR_CTAID_Y, SpecialRegister.SR_CTAID_Z)
  private def registerBudget(kernel: Kernel, code: CodeSection): Either[NonEmpty[String], Unit] = {
    import ConditionExpression.*
    import net.kurobako.gemstone.collection.Vec.toVec

    def references(expression: ConditionExpression): Set[String] = expression match {
      case Field(name, _)         => Set(name)
      case Unary(_, value)        => references(value)
      case Binary(_, left, right) => references(left) ++ references(right)
      case Call(_, arguments)     =>
        arguments.foldLeft(Set.empty[String])((names, argument) => names ++ references(argument))
      case Conditional(condition, whenTrue, whenFalse) =>
        references(condition) ++ references(whenTrue) ++ references(whenFalse)
      case _ => Set.empty
    }

    def modulus(expression: ConditionExpression): Option[Int] = expression match {
      case Binary(BinaryOperator.Remainder, _, Number(value)) if value > 0 && value <= 128 => Some(value.toInt)
      case Unary(_, value)                                                                 => modulus(value)
      case Binary(_, left, right)                      => modulus(left).orElse(modulus(right))
      case Call(_, arguments)                          => arguments.flatMap(modulus).headOption
      case Conditional(condition, whenTrue, whenFalse) =>
        modulus(condition).orElse(modulus(whenTrue)).orElse(modulus(whenFalse))
      case _ => None
    }

    def units(
        database: NVDisasm.Database,
        form: NVDisasm.Form,
        binding: String,
        bindings: Map[String, BigInt]
    ): Int = {
      val widths = form.conditions.filter(condition =>
        condition.message.contains("align") && references(condition.expression).contains(binding)
      ).flatMap { condition =>
        condition.expression match {
          case Binary(BinaryOperator.Implies, premise, consequent) =>
            if (Legality.evaluate(database, premise, bindings).toOption.forall(_ != 0)) modulus(consequent).toVec
            else Vec.empty[Int]
          case expression => modulus(expression).toVec
        }
      }
      widths.maxOption.getOrElse(1)
    }

    val limit    = kernel.registerCount.raw - 3
    val exceeded = code.instructions.flatMap { instruction =>
      instruction.machine.fold(Vec.empty[String]) { machine =>
        machine.target.database.byForm.get(machine.form).fold(Vec.empty[String]) { form =>
          val bindings = Legality.completeBindings(form, machine.bindings)
          form.declared.distinct.flatMap { field =>
            for {
              domain <- SassDomains.field(machine.target.database, form, field.binding)
              bank   <- domain.bank
              if bank == "R"
              value      <- bindings.get(field.binding)
              (_, index) <- domain.register(value)
              span = units(machine.target.database, form, field.binding, bindings)
              if index + span - 1 > limit
            } yield s"R${index + span - 1}"
          }.distinct
        }
      }
    }.distinct
    exceeded.headOption.fold[Either[NonEmpty[String], Unit]](Right(()))(register =>
      Left(s"register $register exceeds the ${kernel.registerCount.raw}-register budget of ${kernel.name}": NonEmpty[
        String
      ])
    )
  }

  private case class Record(format: Int, attribute: Int, payload: Vec[Byte]) {
    def bytes: Vec[Byte] =
      if (format == 4) Vec(4.toByte, attribute.toByte) ++ LittleEndian.toVec(payload.size.toLong, 2) ++ payload
      else Vec(format.toByte, attribute.toByte) ++ payload
  }

  private def records(info: Vec[Byte]): Either[NonEmpty[String], Vec[Record]] = {
    @annotation.tailrec
    def loop(offset: Int, result: Vec[Record]): Either[NonEmpty[String], Vec[Record]] =
      if (offset == info.size) Right(result)
      else if (offset + 4 > info.size) Left("truncated cubin attribute")
      else {
        val format = info(offset) & 255
        val size   = LittleEndian.decodeUInt16(info, offset + 2)
        if (format < 1 || format > 4 || (format == 4 && size > info.size - offset - 4)) Left("invalid cubin attribute")
        else if (format == 4) loop(
          offset + 4 + size,
          result :+ Record(4, info(offset + 1) & 255, info.slice(offset + 4, offset + 4 + size))
        )
        else loop(offset + 4, result :+ Record(format, info(offset + 1) & 255, info.slice(offset + 2, offset + 4)))
      }
    loop(0, Vec.empty)
  }

  private def offsets(code: CodeSection)(selected: DecodedInstruction => Boolean): Vec[Byte] =
    code.instructions.filter(selected).flatMap(instruction => LittleEndian.toVec(instruction.address.toLong, 4))

  private def encode(relocations: Vec[Relocation], explicitAddend: Boolean): Vec[Byte] = relocations.flatMap {
    relocation =>
      LittleEndian.toVec(relocation.offset, 8) ++
        LittleEndian.toVec((relocation.symbol << 32) | relocation.kind, 8) ++
        (if (explicitAddend) LittleEndian.toVec(relocation.addend.getOrElse(0L), 8) else Vec.empty)
  }

  /** `image` with `kernel`'s code replaced by `text` of any size. Later sections move; the kernel symbol's size, its
    * `.debug_frame` range and the exit and CTA-ID read offsets in its `.nv.info` follow the new code. A kernel with
    * text relocations needs `relocations` for the new code; one whose `.nv.info` lists other instruction offsets is
    * rejected, since only the code's author knows where those instructions went.
    */
  def replaceKernel(
      image: Vec[Byte],
      kernel: NonEmpty[String],
      text: Vec[Byte],
      relocations: Option[Vec[Relocation]] = None
  ): Either[NonEmpty[String], Vec[Byte]] = {
    def named(image: Image, name: String): Either[NonEmpty[String], elf.Section] =
      image.section(name).toRight(s"cubin has no section $name": NonEmpty[String])
    for {
      module <- decode(image)
      target <- module.kernels.find(_.name == kernel).toRight(s"kernel $kernel is not in the cubin": NonEmpty[String])
      code   <-
        Target.of(module.sm).flatMap(CodeSection.decode(Vec.toArray(text), _)).left.map(_.unsafe[NonEmpty[String]])
      _      <- registerBudget(target, code)
      parsed <- Image.parse(image)
      info   <- parsed.section(s".nv.info.$kernel").traverse(section => records(parsed.contents(section)))
      _      <- info.getOrElse(Vec.empty[Record]).find(record => AuthoredOffsets(record.attribute)).toLeft(()).left.map(
        record =>
          s"kernel $kernel lists instruction offsets in EIATTR 0x${record.attribute.toHexString}": NonEmpty[String]
      )
      textSection <-
        parsed.sections.lift(target.section).toRight(s"kernel $kernel names a missing section": NonEmpty[String])
      grown   <- parsed.resized(textSection, text)
      symbols <- grown.sections.find(
        _.sectionType == SectionType.SymbolTable
      ).toRight("cubin has no symbol table": NonEmpty[String])
      index <- grown.symbolTables(symbols.index).indexWhere(symbol =>
        symbol.name.contains(kernel) && symbol.kind.raw == SymbolKind.Function
      ).refine[Int >= 0].left.map(_ => s"kernel $kernel has no function symbol": NonEmpty[String])
      symbol = grown.symbolTables(symbols.index)(index)
      sized <- grown.withSymbol(symbols, index, symbol.value, text.size.toLong)
      noted <- info.fold[Either[NonEmpty[String], Image]](Right(sized)) { records =>
        val updated = records.map {
          case record if record.attribute == ExitOffsets =>
            record.copy(payload = offsets(code)(_.mnemonic.raw == "EXIT"))
          case record if record.attribute == CtaidOffsets =>
            record.copy(payload =
              offsets(code)(instruction =>
                instruction.mnemonic.raw == "S2R" && instruction.operands.exists(operand =>
                  OperandQueries.base(operand) match {
                    case Operand.SpecialRegister(name) => Ctaids(name)
                    case _                             => false
                  }
                )
              )
            )
          case record => record
        }
        named(sized, s".nv.info.$kernel").flatMap(section => sized.resized(section, updated.flatMap(_.bytes)))
      }
      relocated <-
        (noted.section(s".rela.text.$kernel").orElse(noted.section(s".rel.text.$kernel")), relocations) match {
          case (None, None)                  => Right[NonEmpty[String], Image](noted)
          case (Some(section), Some(values)) =>
            noted.resized(section, encode(values, section.sectionType == SectionType.RelocationWithAddend))
          case (Some(_), None) =>
            Left(s"kernel $kernel has text relocations; supply them for the new code": NonEmpty[String])
          case (None, Some(_)) => Left(s"kernel $kernel has no text relocation section": NonEmpty[String])
        }
      framed <- relocated.sections.find(section =>
        section.isRelocation && relocated.sections.lift(section.info).exists(_.name == ".debug_frame")
      ).fold[Either[NonEmpty[String], Image]](Right(relocated)) { table =>
        for {
          frame   <- named(relocated, ".debug_frame")
          entries <- relocated.relocations(table)
          ranges = entries.filter(_.symbol.raw == index.toLong).map(_.offset.toInt + 8)
          bytes  = ranges.foldLeft(relocated.contents(frame))((contents, at) =>
            if (at + 8 <= contents.size) contents.patch(at, LittleEndian.toVec(text.size.toLong, 8), 8) else contents
          )
          image <- relocated.patched(frame, bytes)
        } yield image
      }
      _ <- decode(framed.bytes)
    } yield framed.bytes
  }

  def function(module: Module, kernel: Kernel): Either[String, DecodedFunction] = for {
    target  <- Target.of(module.sm)
    section <- CodeSection.decode(Vec.toArray(module.sections(kernel.section).bytes), target)
  } yield DecodedFunction(kernel.name.raw, section.instructions)

  def decode(image: Vec[Byte]): Either[NonEmpty[String], Module] = for {
    _      <- check(image.size <= MaximumImageSize, "cubin image exceeds 64 MiB")
    parsed <- elf.Image.parse(image)
    header = parsed.header
    _ <- check(header.machine == 190, "expected little-endian ELF64 CUDA cubin")
    _ <- check(Set(1, 2)(header.imageType.raw), "unsupported CUDA ELF image type")
    _ <- check(Set(7, 8)(header.abiVersion.raw), "unsupported CUDA ELF ABI version")
    architecture = if (header.abiVersion >= 8) (header.flags >>> 8) & 255 else header.flags & 255
    sm <- architecture.refine[Int in 35 ~ 121]
      .leftMap[NonEmpty[String]](_ => s"unsupported cubin metadata architecture sm_$architecture")
    count = parsed.sections.size
    _ <- check(count > 0 && header.names > 0, "invalid cubin section table")
    _ <- check(parsed.sections.forall(_.size <= MaximumImageSize), "cubin section is too large")
    sections = parsed.sections.map(section =>
      Section(
        section.index,
        section.name,
        section.sectionType,
        section.flags,
        section.size,
        section.link,
        section.info,
        parsed.contents(section)
      )
    )
    registerCounts <- sections.filter(_.name == ".nv.info").flatTraverse { section =>
      attributes(section.bytes).flatMap(_.collect {
        case (0x2f, value) => // EIATTR_REGCOUNT: symbol index, register count.
          for {
            _ <- check(value.size == 8, "invalid cubin register count record")
            symbol = LittleEndian.decodeInt32(value, 0)
            registers <- LittleEndian.decodeInt32(value, 4).refine[Int >= 0]
            // Some cuBLAS images retain a stale symbol-table link in both metadata and text.
            // Resolve it only when the table and matching function are unambiguous.
            entries <- parsed.symbolTables.get(section.link).orElse {
              Option.when(section.link > 0 && parsed.symbolTables.size == 1)(parsed.symbolTables.head._2)
            }.toRight[NonEmpty[String]]("invalid cubin metadata symbol table")
            _ <- check(symbol > 0 && symbol < entries.size, "invalid cubin register count")
            entry = entries(symbol)
            _ <- check(
              entry.kind.raw == SymbolKind.Function && entry.section > 0 && entry.section < count,
              "invalid cubin kernel symbol"
            )
            text = sections(entry.section)
            _ <- check(
              entry.name.exists(name => text.name == s".text.$name") && text.link == section.link &&
                (text.info & 0x00ffffff) == symbol,
              "cubin register count does not match its kernel"
            )
          } yield (section.link.raw -> symbol) -> registers
      }.sequence)
    }.map(_.toMap)
    localSizes <- sections.filter(_.name == ".nv.info").flatTraverse { section =>
      attributes(section.bytes).map(_.flatMap {
        case (0x12, value) if value.size == 8 =>
          LittleEndian.decodeInt32(value, 4).refine[Int >= 0].toOption
            .map(bytes => (section.link.raw -> LittleEndian.decodeInt32(value, 0)) -> bytes)
        case _ => None
      })
    }.map(_.toMap)
    callees  = deviceFunctions(parsed, sections)
    names    = sections.map(_.name).toSet
    reserved = reservedSharedByKernel(parsed, sections, sm.raw)
    kernels <- sections.filter(section =>
      section.name.startsWith(".text.") && !callees(section.name.stripPrefix(".text.")) &&
        names(s".nv.info.${section.name.stripPrefix(".text.")}")
    ).traverse(section =>
      kernel(section, sections, registerCounts, localSizes, reserved.getOrElse(section.name.stripPrefix(".text."), 0))
    )
    globals <- sections.filter(_.kind == SectionType.SymbolTable)
      .flatMap(table => parsed.symbolTables.getOrElse(table.index, Vec.empty[elf.Symbol]))
      .traverse(global(_, sections))
      .map(found => uniqueNames(found.flatten))
  } yield Module(sm.widen[Int >= 35], sections, kernels, globals)

  private val EntryPoint = 0x10

  /** Names of the functions that are not kernel entry points: those whose symbol lacks `STO_CUDA_ENTRY`. */
  private def deviceFunctions(parsed: Image, sections: Vec[Section]): Set[String] =
    sections.filter(_.kind == SectionType.SymbolTable).flatMap { table =>
      parsed.symbolTables.getOrElse(table.index, Vec.empty[elf.Symbol]).filter(symbol =>
        symbol.kind.raw == SymbolKind.Function && symbol.section > 0 && (symbol.other & EntryPoint) == 0
      ).flatMap(_.name.map(_.raw))
    }.toSet

  private def uniqueNames(globals: Vec[Global]): Vec[Global] = {
    val seen   = mutable.Set.empty[NonEmpty[String]]
    val result = Vec.newBuilder[Global]
    globals.foreach { global =>
      if (seen.add(global.name)) result += global
      else {
        val base                                           = s"${global.name}.${global.section}.${global.offset}"
        @tailrec def fresh(attempt: Int): NonEmpty[String] = {
          val candidate = (if (attempt == 0) base else s"$base.$attempt").unsafe[NonEmpty[String]]
          if (seen.add(candidate)) candidate else fresh(attempt + 1)
        }
        val unique = fresh(0)
        result += global.copy(name = unique, declared = Some(global.name))
      }
    }
    result.result()
  }

  private def global(symbol: elf.Symbol, sections: Vec[Section]): Either[NonEmpty[String], Option[Global]] = {
    val target  = symbol.section
    val size    = symbol.size
    val section = sections.lift(target)
    if (
      (symbol.kind.raw == SymbolKind.Object || symbol.kind.raw >= SymbolKind.LoProc) && target > 0 &&
      section.exists(found => found.name.startsWith(".nv.global") || isConstantSection(found.name)) &&
      size > 0
    ) {
      val start = symbol.value
      for {
        found <- section.toRight[NonEmpty[String]]("invalid cubin global section")
        _     <- check(
          start >= 0 && start <= found.size.raw.toLong && size.raw.toLong <= found.size.raw.toLong - start,
          "invalid cubin global range"
        )
        name   <- symbol.name.filter(validName(_)).toRight[NonEmpty[String]]("invalid cubin global name")
        offset <- start.toInt.refine[Int >= 0]
        available = math.max(0L, found.bytes.size.toLong - offset.raw.toLong)
        initial   =
          if (found.kind == SectionType.NoBits) Vec.fill(size)(0.toByte)
          else found.bytes.slice(offset.raw, offset.raw + math.min(size.raw.toLong, available).toInt)
        _ <- check(initial.size <= 1024 * 1024, "cubin global exceeds supported initialiser size")
      } yield Some(Global(
        name,
        initial,
        Option.when(isConstantSection(found.name))(symbol.section.widen[Int >= 0]),
        offset,
        target.widen[Int >= 0],
        size = Option.when(initial.size.toLong != size.raw.toLong)(size.widen[Long >= 0])
      ))
    } else Right(None)
  }

  /** The reserve ptxas folds into a kernel's `.nv.shared.<name>` section. The undefined `.nv.reservedSmem.offset*`
    * symbol marks that it did; `.nv.reservedSmem.cap`, where present, states the size in bytes. Where the cubin has no
    * cap symbol, the architecture of the cubin supplies the same reserved size the native target table reports.
    */
  private def reservedSharedByKernel(parsed: Image, sections: Vec[Section], sm: Int): Map[String, Int] = {
    val fallback = Architecture.named(s"sm_$sm").fold(0)(_.limits.reservedShared.value)
    sections.filter(_.name.startsWith(".text.")).map { section =>
      val symbols            = parsed.symbolTables.getOrElse(section.link.raw, Vec.empty[elf.Symbol])
      val referencesReserved =
        symbols.exists(symbol => symbol.name.exists(_.raw.startsWith(".nv.reservedSmem.offset")))
      val cap = symbols.collectFirst {
        case symbol
            if symbol.name.exists(_.raw == ".nv.reservedSmem.cap") && symbol.value >= 0 &&
              symbol.value <= Int.MaxValue =>
          symbol.value.toInt
      }
      section.name.stripPrefix(".text.") -> (if (referencesReserved) cap.getOrElse(fallback) else 0)
    }.toMap
  }

  private def kernel(
      section: Section,
      sections: Vec[Section],
      registerCounts: Map[(Int, Int), Int >= 0],
      localSizes: Map[(Int, Int), Int >= 0],
      reservedShared: Int
  ): Either[NonEmpty[String], Kernel] = {
    val name                                                          = section.name.stripPrefix(".text.")
    def record(value: Vec[Byte], size: Int, detail: NonEmpty[String]) = check(value.size == size, detail)
    for {
      _          <- check(validName(name), "invalid cubin kernel name")
      attrs      <- attributes(sections.find(_.name == s".nv.info.$name").fold(Vec.empty[Byte])(_.bytes))
      parameters <- attrs.collect { case (0x17, value) =>
        for {
          _    <- record(value, 12, "invalid cubin kernel parameter record")
          size <- (LittleEndian.decodeInt32(value, 8) >>> 18).refine[Int > 0]
        } yield Parameter(
          LittleEndian.decodeUInt16(value, 4).widen[Int >= 0],
          LittleEndian.decodeUInt16(value, 6).widen[Int >= 0],
          size,
          ((LittleEndian.decodeInt32(value, 8) >>> 8) & 0xf) != 0
        )
      }.sequence.map(_.sortBy(_.ordinal))
      bank <- attrs.collectFirst { case (0x0a, value) =>
        record(value, 8, "invalid cubin parameter constant bank")
          .map(_ => LittleEndian.decodeUInt16(value, 4) -> LittleEndian.decodeUInt16(value, 6))
      }.getOrElse(Right((0x160: Int in 0 ~ 65535) -> (0: Int in 0 ~ 65535)))
      _ <- check(
        parameters.zipWithIndex.forall((p, i) => p.ordinal.raw == i && p.offset.raw + p.size <= bank._2),
        "invalid cubin parameter layout"
      )
      requiredCluster <- attrs.collectFirst { case (0x3d, value) =>
        for {
          _ <- record(value, 12, "invalid cubin cluster dimensions")
          x <- LittleEndian.decodeInt32(value, 0).refine[Int > 0]
          y <- LittleEndian.decodeInt32(value, 4).refine[Int > 0]
          z <- LittleEndian.decodeInt32(value, 8).refine[Int > 0]
        } yield LaunchGeometry.Dimensions(x, y, z)
      }.getOrElse(Right(LaunchGeometry.Dimensions.One))
      maxThreads <- attrs.collectFirst { case (0x05, value) =>
        for {
          _ <- record(value, 12, "invalid cubin maximum thread dimensions")
          x <- LittleEndian.decodeInt32(value, 0).refine[Int > 0]
          y <- LittleEndian.decodeInt32(value, 4).refine[Int > 0]
          z <- LittleEndian.decodeInt32(value, 8).refine[Int > 0]
          xy = x.raw.toLong * y.raw
          _       <- check(xy <= Int.MaxValue && xy * z.raw <= Int.MaxValue, "invalid cubin maximum thread dimensions")
          product <- (xy * z.raw).toInt.refine[Int > 0]
        } yield product
      }.sequence
      registers <- registerCounts.get(section.link.raw -> (section.info & 0x00ffffff))
        .fold((section.info >>> 24).refine[Int >= 0])(Right(_))
      localSize  = localSizes.getOrElse(section.link.raw -> (section.info & 0x00ffffff), 0: Int >= 0)
      declared   = sections.find(_.name == s".nv.shared.$name").fold(0: Int >= 0)(_.size)
      sharedSize = (declared.raw - reservedShared).refine[Int >= 0].toOption.getOrElse(0: Int >= 0)
      kernelName <- name.refine[NonEmpty[String]]
    } yield Kernel(
      kernelName,
      section.index,
      bank._1.widen[Int >= 0],
      bank._2.widen[Int >= 0],
      parameters,
      requiredCluster,
      attrs.exists(_._1 == 0x3e),
      registerCount = registers,
      sharedSizeBytes = sharedSize,
      localSizeBytes = localSize,
      maxThreadsPerBlock = maxThreads
    )
  }
}
