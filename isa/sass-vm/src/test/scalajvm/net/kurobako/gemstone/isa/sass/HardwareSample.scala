package net.kurobako.gemstone.isa.sass

import java.nio.file.Files
import java.nio.file.Path
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.collection.Vec.toVec
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.sass.asm.*
import net.kurobako.gemstone.profile.*
import net.kurobako.gemstone.vm.*
import scala.util.Try

object HardwareSample {

  private val Shared: Long >= 0 = 65536L.unsafe[Long >= 0]

  private val Usage =
    """usage: HardwareSample list <corpus dir> <candidates.tsv>
      |       HardwareSample assemble <sass lines file>
      |       HardwareSample build <cubin> <kernel> <loop address> <trips> <warps> <output cubin>
      |       HardwareSample batch <corpus dir> <selection.tsv> <output dir>
      |       HardwareSample synth <spec.tsv> <output dir>
      |       HardwareSample check <sample.tsv> <loops dir>
      |       HardwareSample checkprobe <probes.tsv> <probes dir>
      |""".stripMargin

  def main(arguments: Array[String]): Unit = {
    val status = arguments.toSeq match {
      case Seq("list", corpus, candidates) =>
        listed(Path.of(corpus), Path.of(candidates)).foreach(Console.out.println)
        0
      case Seq("assemble", path) =>
        Files.readString(Path.of(path)).linesIterator.filter(_.trim.nonEmpty).foreach { line =>
          val result = for {
            parsed <- Parser.parseProgram(line.trim).left.map(_.toString)
            target <- Target.parse("sm_89")
            bytes  <- new Assembler(target).encode(parsed).left.map(_.toString)
          } yield bytes.map(byte => f"${byte & 0xff}%02x").mkString
          Console.out.println(s"${line.trim}\t${result.fold("error " + _, identity)}")
        }
        0
      case Seq("build", cubin, kernel, address, trips, warps, output) =>
        Try(probe(
          Path.of(cubin),
          kernel.unsafe[NonEmpty[String]],
          HardwareSample.address(address),
          trips.toInt,
          warps.toInt
        )).fold(
          { error => Console.err.println(s"$cubin: $error"); 1 },
          { result =>
            Files.createDirectories(Path.of(output).toAbsolutePath.getParent)
            Files.write(Path.of(output), result.cubin.toArray)
            Console.out.println(result.summary)
            0
          }
        )
      case Seq("detail", cubin, kernel, address) =>
        val module = Cubin
          .decode(Vec.unsafeWrapArray(Files.readAllBytes(Path.of(cubin))))
          .fold(error => sys.error(error.raw), identity)
        val program = new LoadedProgram(module, Map.empty, Workgroups.Sequential, _ => None)
        val loop    = loopOf(program, kernel.unsafe[NonEmpty[String]], HardwareSample.address(address))
          .fold(sys.error, identity)
        loop.body.zip(loop.uses).foreach { (instruction, use) =>
          Console.out.println(
            s"${Printer.print(instruction.operation).fold(sys.error, identity)}\t${use.reads.mkString(",")}\t${use.writes.mkString(",")}"
          )
        }
        0
      case Seq("batch", corpus, selection, output) =>
        val rows = selections(Path.of(selection))
        Files.createDirectories(Path.of(output))
        val failed = rows.filter { row =>
          Try(probe(
            Path.of(corpus).resolve(row.file),
            row.kernel.unsafe[NonEmpty[String]],
            row.address,
            row.trips,
            row.warps,
            row.filter
          ))
            .fold(
              { error => Console.err.println(s"${row.name}\t${row.file}\t${row.kernel}\t$error"); true },
              { result =>
                Files.write(Path.of(output).resolve(s"${row.name}.cubin"), result.cubin.toArray)
                Files.writeString(Path.of(output).resolve(s"${row.name}.sass"), result.program)
                Files.writeString(Path.of(output).resolve(s"${row.name}.body"), result.body)
                Console.out.println(s"${row.name}\t${result.cycles.fold("")(_.toString)}\t${result.binding}")
                false
              }
            )
        }
        if (failed.isEmpty) 0 else 1
      case Seq("check", table, loops) =>
        val rows = Vec.from(Files.readString(Path.of(table)).linesIterator.toVector)
          .filter(line => line.nonEmpty && !line.startsWith("#"))
        val failures = rows.filter { line =>
          line.split('\t') match {
            case Array(name, _, _, predicted, measured, body) =>
              rebuild(Files.readString(Path.of(loops).resolve(s"$name.sass")), body).fold(
                error => {
                  Console.err.println(s"$name\terror $error")
                  true
                },
                result => {
                  val cycles = result.cycles.getOrElse(Double.NaN)
                  val error  = math.abs(cycles - measured.toDouble) / measured.toDouble
                  Console.out.println(
                    f"$name%s\tcommitted ${predicted.toDouble}%.4f\trecomputed $cycles%.4f\tmeasured ${measured.toDouble}%.4f\terror ${error *
                        100}%.1f%%"
                  )
                  false
                }
              )
            case other =>
              Console.err.println(s"malformed row ${other.mkString("\t")}")
              true
          }
        }
        if (failures.isEmpty) 0 else 1
      case Seq("checkprobe", table, programs) =>
        val rows = Vec.from(Files.readString(Path.of(table)).linesIterator.toVector)
          .filter(line => line.nonEmpty && !line.startsWith("#"))
        val failures = rows.filter { line =>
          line.split('\t') match {
            case Array(name, _, blockWarps, _, predicted, measured) =>
              rebuild(Files.readString(Path.of(programs).resolve(s"$name.sass")), "", blockWarps.toInt * 32).fold(
                error => {
                  Console.err.println(s"$name\terror $error")
                  true
                },
                result => {
                  val cycles = result.cycles.getOrElse(Double.NaN)
                  Console.out.println(f"$name%s\t${predicted.toDouble}%.4f\t$cycles%.4f\t${measured.toDouble}%.4f")
                  false
                }
              )
            case other =>
              Console.err.println(s"malformed row ${other.mkString("\t")}")
              true
          }
        }
        if (failures.isEmpty) 0 else 1
      case Seq("synth", spec, output) =>
        synthesised(Path.of(spec), Path.of(output))
      case _ =>
        Console.err.println(Usage)
        2
    }
    if (status != 0) sys.exit(status)
  }

  private def address(text: String): Long = java.lang.Long.parseUnsignedLong(text.stripPrefix("0x"), 16)

  private case class Candidate(file: String, kernel: String, address: Long, cycles: Double)

  private def candidates(path: Path): Vec[Candidate] =
    Vec.from(Files.readString(path).linesIterator.toVector).filter(_.trim.nonEmpty).map { line =>
      line.split('\t') match {
        case Array(file, kernel, address, cycles) =>
          Candidate(file, kernel, HardwareSample.address(address), cycles.toDouble)
        case other => sys.error(s"malformed candidate line ${other.mkString("\t")}")
      }
    }

  private case class Selection(
      name: String,
      file: String,
      kernel: String,
      address: Long,
      trips: Int,
      warps: Int,
      filter: String
  )

  private def selections(path: Path): Vec[Selection] =
    Vec.from(Files.readString(path).linesIterator.toVector).filter(_.trim.nonEmpty).map { line =>
      line.split('\t') match {
        case Array(name, file, kernel, address, trips, warps) =>
          Selection(name, file, kernel, HardwareSample.address(address), trips.toInt, warps.toInt, "")
        case Array(name, file, kernel, address, trips, warps, filter) =>
          Selection(name, file, kernel, HardwareSample.address(address), trips.toInt, warps.toInt, filter)
        case other => sys.error(s"malformed selection line ${other.mkString("\t")}")
      }
    }

  private def keeps(instruction: DecodedInstruction, filter: String): Boolean =
    filter match {
      case ""                           => true
      case text if text.startsWith("-") => !instruction.mnemonic.raw.startsWith(text.drop(1))
      case text                         => instruction.mnemonic.raw.startsWith(text)
    }

  private def listed(corpus: Path, path: Path): Vec[String] = {
    val programs = scala.collection.mutable.HashMap.empty[String, Either[String, LoadedProgram]]
    candidates(path).map { candidate =>
      val program = programs.getOrElseUpdate(
        candidate.file,
        Try(Files.readAllBytes(corpus.resolve(candidate.file))).toEither.left
          .map(error => s"cannot read ${candidate.file}: ${error.getMessage}")
          .flatMap(bytes => Cubin.decode(Vec.unsafeWrapArray(bytes)).left.map(_.raw))
          .map(module => new LoadedProgram(module, Map.empty, Workgroups.Sequential, _ => None))
      )
      val fields = program.flatMap(loopOf(_, candidate.kernel.unsafe[NonEmpty[String]], candidate.address)) match {
        case Left(reason) => Vec("", "", "", "", reason.replace('\t', ' '))
        case Right(loop)  =>
          val mnemonics = loop.body.map(_.mnemonic.raw).groupBy(identity).view.mapValues(_.size).toSeq
            .sortBy((name, count) => (-count, name)).take(8).map((name, count) => s"$name:$count").mkString(" ")
          Vec(loop.regions, loop.body.size.toString, loop.highestRegister.toString, loop.memory.toString, mnemonics)
      }
      (Vec(
        candidate.file,
        candidate.kernel,
        s"0x${java.lang.Long.toHexString(candidate.address)}",
        candidate.cycles.toString
      ) ++ fields).mkString("\t")
    }
  }

  private case class Loop(
      body: Vec[DecodedInstruction],
      uses: Vec[RegisterUse],
      regions: String,
      highestRegister: Int,
      memory: Int,
      control: Int
  )

  private def loopOf(program: LoadedProgram, kernel: NonEmpty[String], address: Long): Either[String, Loop] =
    for {
      code <- program.staticCode(kernel).left.map(_.message.raw)
      (graph, uses, instructions) = code
      header <- graph.loops.indexWhere(loop =>
        instructions(graph.blocks(loop.header).first).address.raw.toLong == address
      ) match {
        case -1     => Left(s"no loop at 0x${java.lang.Long.toHexString(address)}")
        case header => Right(header)
      }
      loop   = graph.loops(header)
      blocks = loop.body.map(graph.blocks)
      first  = blocks.map(_.first).min
      last   = blocks.map(_.last).max
      _ <- Either.cond(
        loop.body.distinct.size == 1 && (blocks.head.first to blocks.head.last) == (first to last),
        (),
        "loop is not one straight block"
      )
      all      = instructions.slice(first, last + 1)
      bodyUses = uses.slice(first, last)
      _ <- Either.cond(all.lastOption.exists(i => isBranch(i.mnemonic.raw)), (), "loop does not end in a branch")
      body = all.dropRight(1)
      _ <- Either.cond(
        !body.exists(i => isControl(i.mnemonic.raw)),
        (),
        s"body has control flow: ${body.filter(i => isControl(i.mnemonic.raw)).map(_.mnemonic.raw).distinct.mkString(",")}"
      )
    } yield Loop(
      body,
      bodyUses,
      loop.body.mkString(","),
      body.flatMap(i => i.operands.flatMap(registers)).maxOption.getOrElse(0),
      body.count(i => memory(i.mnemonic.raw)),
      all.count(i => isControl(i.mnemonic.raw))
    )

  private def isBranch(mnemonic: String): Boolean = mnemonic.startsWith("BRA") || mnemonic.startsWith("JMP")

  private def isControl(mnemonic: String): Boolean =
    isBranch(mnemonic) || mnemonic.startsWith("BSSY") || mnemonic.startsWith("BSYNC") || mnemonic.startsWith("EXIT") ||
      mnemonic.startsWith("RET") || mnemonic.startsWith("CALL") || mnemonic.startsWith("BRX") ||
      mnemonic.startsWith("PBK") || mnemonic.startsWith("PLONGJMP") || mnemonic.startsWith("CONT") ||
      mnemonic.startsWith("BRK") || mnemonic.startsWith("KIL")

  private def memory(mnemonic: String): Boolean =
    mnemonic.startsWith("LD") || mnemonic.startsWith("ST") || mnemonic.startsWith("ATOM") || mnemonic.startsWith("RED")

  private def registers(operand: Operand): Vec[Int] = operand match {
    case Operand.Register(RegisterBank.R, index) if index.raw != 255 => Vec(index.raw)
    case Operand.Address(base, index, _, _, mode, _)                 =>
      val span = if (mode.contains(AddressMode.`64`)) 2 else 1
      (base.toVec ++ index.toVec).filter(_.bank == RegisterBank.R).flatMap(register =>
        Vec.tabulate(span)(offset => register.index.raw + offset).filter(_ != 255)
      )
    case Operand.Group(values)           => values.flatMap(registers)
    case Operand.Unary(value, _, _, _)   => registers(value)
    case Operand.Qualified(value, _)     => registers(value)
    case Operand.ConstantBank(_, offset) => registers(offset)
    case _                               => Vec.empty[Int]
  }

  private def shared(mnemonic: String): Boolean =
    mnemonic.startsWith("LDS") || mnemonic.startsWith("STS") || mnemonic.startsWith("ATOMS") ||
      mnemonic.startsWith("REDS") || mnemonic.startsWith("LDL") || mnemonic.startsWith("STL")

  private def addressRegisters(operand: Operand, global: Boolean): Vec[(String, Int)] = operand match {
    case Operand.Address(base, index, _, _, mode, _) =>
      val width = if (mode.contains(AddressMode.`64`)) 2 else 1
      base.toVec.flatMap { register =>
        if (register.bank != RegisterBank.R) Vec((s"UR${register.index.raw}", 2))
        else if (!global) Vec((s"R${register.index.raw}", 2))
        else if (width == 1) Vec((s"R${register.index.raw}", 3))
        else Vec.tabulate(width)(offset => (s"R${register.index.raw + offset}", offset))
      } ++ index.toVec.map { register =>
        (if (register.bank == RegisterBank.R) s"R${register.index.raw}" else s"UR${register.index.raw}") -> 2
      }
    case Operand.Group(values)           => values.flatMap(addressRegisters(_, global))
    case Operand.Unary(value, _, _, _)   => addressRegisters(value, global)
    case Operand.Qualified(value, _)     => addressRegisters(value, global)
    case Operand.ConstantBank(_, offset) => addressRegisters(offset, global)
    case _                               => Vec.empty[(String, Int)]
  }

  private def predicates(operand: Operand): Vec[Int] = operand match {
    case Operand.Predicate(Some(index), _, _) => Vec(index.raw)
    case Operand.Group(values)                => values.flatMap(predicates)
    case Operand.Unary(value, _, _, _)        => predicates(value)
    case Operand.Qualified(value, _)          => predicates(value)
    case Operand.ConstantBank(_, offset)      => predicates(offset)
    case _                                    => Vec.empty[Int]
  }

  private def number(name: String, prefix: Char): Option[Int] =
    Option.when(name.length > 1 && name.head == prefix && name.tail.forall(_.isDigit))(name.tail.toInt)

  private val Special = Set("RZ", "PT", "!PT", "URZ", "UPT")

  private lazy val carrierImage: Vec[Byte] = Vec.unsafeWrapArray(
    getClass.getResourceAsStream("/net/kurobako/gemstone/isa/sass/controlwords/branches.sm_89.cubin").readAllBytes()
  )

  private lazy val carrier: Cubin.Module =
    Cubin.decode(carrierImage).fold(error => sys.error(error.raw), identity)

  private[sass] case class Probe(
      cubin: Vec[Byte],
      program: String,
      body: String,
      cycles: Option[Double],
      binding: String,
      summary: String
  )

  private def probe(
      cubin: Path,
      kernel: NonEmpty[String],
      address: Long,
      trips: Int,
      warps: Int,
      filter: String = ""
  ): Probe = {
    val image                       = Vec.unsafeWrapArray(Files.readAllBytes(cubin))
    val module                      = Cubin.decode(image).fold(error => sys.error(error.raw), identity)
    val program                     = new LoadedProgram(module, Map.empty, Workgroups.Sequential, _ => None)
    val (graph, uses, instructions) =
      program.staticCode(kernel).fold(error => sys.error(error.message.raw), identity)
    val header = graph.loops.indexWhere(loop =>
      instructions(graph.blocks(loop.header).first).address.raw.toLong == address
    )
    if (header < 0) sys.error(s"no loop at 0x${java.lang.Long.toHexString(address)}")
    val block    = graph.blocks(graph.loops(header).header)
    val all      = instructions.slice(block.first, block.last + 1)
    val kept     = all.dropRight(1).indices.filter(index => keeps(all(index), filter))
    val selected = uses.slice(block.first, block.last)
    val body     = kept.map(index => all(index))
    val bodyUses = kept.map(index => selected(index))
    val touched  = bodyUses.flatMap(use => use.reads ++ use.writes).flatMap(name => number(name, 'R')).toSet ++
      body.flatMap(i => i.operands.flatMap(registers))
    val name   = "sumloop".unsafe[NonEmpty[String]]
    val budget = carrier.kernels.find(_.name == name).get.registerCount.raw - 3
    val over   = touched.filter(_ > budget)
    if (over.nonEmpty)
      sys.error(s"registers ${over.toVector.sorted.mkString(",")} exceed the $budget-register carrier budget")

    def free(index: Int): Boolean                 = index >= 0 && index < budget && !touched(index)
    def pair(index: Int, skip: Set[Int]): Boolean =
      free(index) && free(index + 1) && !skip(index) && !skip(index + 1)

    val pointer = (0 until budget).find(index => index % 2 == 0 && pair(index, Set.empty))
    val counter = pointer.flatMap(p => (0 until budget).find(c => pair(c, Set(p, p + 1))))
    val clock   = for {
      p <- pointer
      c <- counter
      r <- (0 until budget).find(r => pair(r, Set(p, p + 1, c, c + 1)))
    } yield r
    if (pointer.isEmpty || counter.isEmpty || clock.isEmpty) sys.error("no free register set for the probe")
    val ptr   = pointer.get
    val count = counter.get
    val start = clock.get

    val guardPredicates = body.flatMap(i => i.operands.flatMap(predicates)).toSet ++
      bodyUses.flatMap(use => use.reads ++ use.writes).flatMap(name => number(name, 'P'))
    val guard = (0 to 6).reverse.find(index => !guardPredicates(index))
    if (guard.isEmpty) sys.error("every predicate is used by the loop body")
    val p = guard.get

    val writtenSoFar = scala.collection.mutable.LinkedHashSet.empty[String]
    val initialised  = scala.collection.mutable.LinkedHashSet.empty[String]
    bodyUses.foreach { use =>
      use.reads.foreach(read => if (!writtenSoFar(read)) initialised += read)
      writtenSoFar ++= use.writes
    }
    val addresses = scala.collection.mutable.LinkedHashMap.empty[String, Int]
    body.foreach { instruction =>
      val global = !shared(instruction.mnemonic.raw)
      instruction.operands.foreach(addressRegisters(_, global).foreach { (register, part) =>
        if (!addresses.contains(register)) addresses(register) = part
      })
    }
    val covered = scala.collection.mutable.LinkedHashSet.empty[Int]
    val initial = Vec.from(initialised.toVector.filterNot(Special).flatMap { register =>
      if (register.startsWith("UR")) {
        val index = register.drop(2).toIntOption.getOrElse(sys.error(s"bad uniform $register"))
        addresses.get(register) match {
          case Some(0) | Some(1) =>
            val base = index & ~1
            if (covered(base)) Vec.empty[String]
            else {
              covered ++= Set(base, base + 1)
              Vec(s"ULDC.64 UR$base, c[0x0][0x160]")
            }
          case _ =>
            if (covered(index)) Vec.empty[String]
            else {
              covered += index
              Vec(s"USHF.L.U32 UR$index, URZ, 0x0, URZ")
            }
        }
      } else
        addresses.get(register) match {
          case Some(0) => Vec(s"MOV $register, c[0x0][0x160]")
          case Some(1) => Vec(s"MOV $register, c[0x0][0x164]")
          case Some(2) => Vec(s"MOV $register, RZ")
          case Some(_) => sys.error(s"32-bit global address in $register")
          case None    =>
            register match {
              case index if number(index, 'R').nonEmpty => Vec(s"MOV $index, RZ")
              case guard if number(guard, 'P').nonEmpty => Vec(s"PLOP3.LUT $guard, PT, PT, PT, PT, 0x80, 0x0")
              case other                                => sys.error(s"cannot initialise $other")
            }
        }
    })

    val linked = Cubin
      .link(module, module.kernels.find(_.name == kernel).getOrElse(sys.error(s"no kernel $kernel")))
      .fold(error => sys.error(error.raw), identity)
    val bodyWords =
      body.flatMap(instruction => linked.text.slice(instruction.address.raw, instruction.address.raw + 16))
    val bodyHex      = bodyWords.map(byte => f"${byte & 0xff}%02x").mkString
    val placeholders = body.map(_ => "NOP").mkString("\n")
    val text         = scaffold(
      ptr,
      count,
      start,
      p,
      initial,
      placeholders,
      Vec(s"S2R R${count + 1}, SR_CTAID.X")
    )

    val rebuilt = rebuild(text, bodyHex).fold(reason => sys.error(reason), identity)
    rebuilt.copy(summary =
      s"loop 0x${java.lang.Long.toHexString(address)} body ${body.size} ops, trips $trips, warps $warps\n" +
        s"registers pointer R$ptr, counter R$count, clock R$start, predicate P$p\n" +
        initial.mkString("\n") + "\n" +
        s"predicted ${rebuilt.cycles.fold("")(_.toString)} cycles per iteration, ${rebuilt.binding}"
    )
  }

  private def scaffold(
      ptr: Int,
      count: Int,
      start: Int,
      guard: Int,
      initial: Vec[String],
      body: String,
      row: Vec[String],
      head: Boolean = false
  ): String = {
    val counter = s"IADD3 R$count, R$count, -0x1, RZ\nISETP.NE.AND P$guard, PT, R$count, RZ, PT"
    s"""|.target sm_89
        |MOV R$ptr, c[0x0][0x160]
        |MOV R${ptr + 1}, c[0x0][0x164]
        |MOV R$count, c[0x0][0x168]
        |S2R R$start, SR_CLOCKLO
        |${initial.mkString("\n")}
        |.L_loop:
        |${if (head) s"$counter\n$body" else s"$body\n$counter"}
        |@P$guard BRA .L_loop
        |S2R R$count, SR_CLOCKLO
        |MOV R$ptr, c[0x0][0x160]
        |MOV R${ptr + 1}, c[0x0][0x164]
        |${row.mkString("\n")}
        |IMAD.WIDE R$ptr, R${count + 1}, 0x10, R$ptr
        |STG.E [R$ptr.64], R$count
        |STG.E [R$ptr.64+0x4], R$start
        |MOV R$count, c[0x0][0x168]
        |STG.E [R$ptr.64+0x8], R$count
        |EXIT
        |""".stripMargin
  }

  private def synthesised(spec: Path, output: Path): Int = {
    Files.createDirectories(output)
    val rows = Vec.from(Files.readString(spec).linesIterator.toVector).filter(_.trim.nonEmpty).map { line =>
      line.split('\t') match {
        case Array(name, warps, trips, body)            => (name, warps.toInt, trips.toInt, Path.of(body), "tail")
        case Array(name, warps, trips, body, placement) =>
          (name, warps.toInt, trips.toInt, Path.of(body), placement)
        case other => sys.error(s"malformed spec line ${other.mkString("\t")}")
      }
    }
    val failures = rows.filter { (name, warps, _, body, placement) =>
      Try {
        val lines = Files.readString(body).linesIterator
          .filter(line => line.trim.nonEmpty && !line.trim.startsWith("//"))
          .mkString("\n")
        val text = scaffold(
          0,
          4,
          7,
          6,
          Vec.empty,
          lines,
          Vec("S2R R5, SR_TID.X", "SHF.R.U32.HI R5, RZ, 0x5, R5"),
          head = placement == "head"
        )
        val probe = rebuild(text, "", warps * 32).fold(reason => sys.error(reason), identity)
        Files.write(output.resolve(s"$name.cubin"), probe.cubin.toArray)
        Files.writeString(output.resolve(s"$name.sass"), text)
        Console.out.println(s"$name\t${probe.cycles.fold("")(_.toString)}\t${probe.binding}")
      }.fold(
        error => {
          Console.err.println(s"$name\t$error")
          true
        },
        _ => false
      )
    }
    if (failures.isEmpty) 0 else 1
  }

  private[sass] def rebuild(source: String, bodyHex: String, threads: Int = 32): Either[String, Probe] = {
    val name     = "sumloop".unsafe[NonEmpty[String]]
    def numbered = source.linesIterator.zipWithIndex.map((line, index) => s"${index + 1}: $line").mkString("\n")
    for {
      parsed <- Parser.parseProgram(source).left.map(error => s"$error\n$numbered")
      model  <- Target.parse("sm_89").left.map(identity)
      bytes  <- new Assembler(model).encode(parsed).left.map(error => s"$error\n$numbered")
      index  <-
        if (bodyHex.isEmpty) Right(-1)
        else
          parsed.statements.collect { case Program.Statement.Operation(instruction, _, _) => instruction.mnemonic.raw }
            .indexWhere(_ == "NOP") match {
            case -1 => Left("no placeholder in the scaffold")
            case at => Right(at)
          }
      body <- Either.cond(
        bodyHex.length % 32 == 0,
        Vec.from(bodyHex.grouped(2).map(Integer.parseInt(_, 16).toByte)),
        s"body of ${bodyHex.length} hex digits is not whole instructions"
      )
      spliced = if (index < 0) bytes else bytes.take(index * 16) ++ body ++ bytes.drop(index * 16 + body.size)
      replaced    <- Cubin.replaceKernel(carrierImage, name, spliced).left.map(_.raw)
      table       <- ControlWords.tables.get("sm_89").toRight("no sm_89 control-word table")
      regenerated <- RegeneratedCubin(replaced, table).left.map(_.raw)
      regions     <- predicted(regenerated, name, threads)
      loops = regions.filter((label, cycles, _) => label.startsWith(s"${name.raw}/") && cycles.nonEmpty)
      _ <- Either.cond(loops.size == 1, (), s"expected one loop region, found ${loops.map(_._1).mkString(",")}")
    } yield Probe(regenerated, source, bodyHex, loops.head._2, loops.head._3, "")
  }

  private def predicted(
      image: Vec[Byte],
      kernel: NonEmpty[String],
      threads: Int
  ): Either[String, Vec[(String, Option[Double], String)]] = {
    val module    = Cubin.decode(image).left.map(_.raw)
    val model     = Architecture.named("sm_89").toRight("no sm_89 architecture")
    val resources = for {
      decoded <- module
      program = new LoadedProgram(decoded, Map.empty, Workgroups.Sequential, _ => None)
      code     <- program.staticCode(kernel).left.map(_.message.raw)
      timing   <- program.staticTiming(kernel).left.map(_.message.raw)
      resource <- program.staticResources(kernel, threads.unsafe[Int > 0], Shared).left.map(_.message.raw)
    } yield (code, timing, resource)
    for {
      found <- resources
      (code, timing, resource) = found
      architecture <- model
      rows = Vec.tabulate(code._3.size) { index =>
        StaticProfile.Row(
          timing(index).offset,
          Printer.print(code._3(index).operation).getOrElse(code._3(index).mnemonic.raw),
          timing(index).pipe,
          timing(index).schedule,
          code._2(index)
        )
      }
      stream   <- StaticProfile.stream(kernel, code._1, rows, rows.indices.toVec, resource)
      analysis <- BlockAnalysis.of(stream, architecture)
    } yield analysis.regions.map { region =>
      region.status match {
        case BlockAnalysis.Status.Executed(timing) =>
          (region.label, Some(timing.block.cyclesPerIteration), BlockAnalysisReport.bottleneck(timing.block))
        case BlockAnalysis.Status.Withheld(reason) => (region.label, None, s"withheld: $reason")
        case BlockAnalysis.Status.NotExecuted      => (region.label, None, "not executed")
      }
    }
  }
}
