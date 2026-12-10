package net.kurobako.gemstone.isa.spirv.validation

import java.nio.file.Files
import java.nio.file.Path
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.isa.spirv.*
import net.kurobako.gemstone.isa.spirv.validation.Differential.Gemstone
import net.kurobako.gemstone.isa.spirv.validation.Differential.Outcome
import net.kurobako.gemstone.isa.spirv.validation.Differential.Row
import net.kurobako.gemstone.isa.spirv.validation.Differential.Verdict
import scala.jdk.CollectionConverters.*
import scala.util.Using

object Campaign {

  case class Options(
      corpora: Vec[Path],
      baseLimit: Int,
      mutationLimit: Int,
      idAlternatives: Int,
      reduceLimit: Int,
      stepLimit: Int,
      reducedDirectory: Option[Path],
      policy: Validation.Policy = Validation.Policy.Strict
  )

  case class Result(metadata: Vec[String], rows: Vec[Row])

  private val MaxReductionCandidates = 4

  private case class CorpusModule(source: String, relative: String, bytes: Vec[Byte], decoded: Either[String, Module])

  private case class Entry(
      source: String,
      relative: String,
      bytes: Vec[Byte],
      module: Module,
      environment: Validation.Environment,
      target: String,
      gemstone: Gemstone,
      reference: Outcome
  )

  private case class Observation(
      source: String,
      module: String,
      mutation: String,
      environment: Option[Validation.Environment],
      target: String,
      gemstone: Outcome,
      reference: Outcome,
      verdict: Verdict,
      candidate: Option[Module],
      warnings: Vec[Validation.Issue] = Vec.empty
  )

  def discover(root: Path): Vec[Path] =
    if (!Files.isDirectory(root)) Vec.empty
    else Using.resource(Files.walk(root)) { paths =>
      Vec.from(
        paths
          .iterator
          .asScala
          .filter(path => Files.isRegularFile(path) && path.getFileName.toString.endsWith(".spv"))
          .toVector
          .sorted
      )
    }

  def run(options: Options, tools: SpirvTools): Result = {
    val modules = options.corpora.flatMap(root => discover(root).map(path => load(root, path)))
    val entries = modules.collect { case CorpusModule(source, relative, bytes, Right(module)) =>
      entry(source, relative, bytes, module, tools, options.policy)
    }
    val failed = modules.collect { case CorpusModule(source, relative, bytes, Left(error)) =>
      undecodable(source, relative, bytes, error, tools)
    }
    val corpus  = entries.flatMap(observe) ++ failed
    val bases   = baseModules(entries, options.baseLimit)
    val mutants = bases.flatMap(base =>
      Mutations.of(base.module, options.mutationLimit, options.idAlternatives).map(mutant => (base, mutant))
    )
    val mutated  = mutants.flatMap((base, mutant) => observeMutant(base, mutant, tools, options.policy))
    val observed = corpus ++ mutated
    val reduced  = reduceRepresentatives(observed, tools, options)
    val sorted   = observed.sortBy(observation => (observation.source, observation.module, observation.mutation))
    val rows     = sorted.zipWithIndex.map((observation, index) => row(observation, index, reduced))
    Result(describe(options, tools, modules, entries, bases, mutants, rows), rows)
  }

  private def load(root: Path, path: Path): CorpusModule = {
    val source   = Option(root.getFileName).fold(root.toString)(_.toString)
    val relative = root.relativize(path).toString
    val bytes    = Vec.unsafeWrapArray(Files.readAllBytes(path))
    CorpusModule(source, relative, bytes, ISA.decode(bytes).left.map(error => error.message: String))
  }

  private def entry(
      source: String,
      relative: String,
      bytes: Vec[Byte],
      module: Module,
      tools: SpirvTools,
      policy: Validation.Policy
  ): Entry = {
    val environment = Differential.environment(module)
    val target      = Differential.target(module, environment)
    Entry(
      source,
      relative,
      bytes,
      module,
      environment,
      target,
      Differential.gemstone(module, environment, policy),
      tools.validate(bytes, target)
    )
  }

  private def undecodable(
      source: String,
      relative: String,
      bytes: Vec[Byte],
      error: String,
      tools: SpirvTools
  ): Observation = {
    val target    = Binary.decode(bytes).toOption.fold("spv1.0")(raw => Differential.universal(raw.header.version))
    val reference = tools.validate(bytes, target)
    Observation(
      source,
      relative,
      "-",
      None,
      target,
      Outcome.Undecodable(error),
      reference,
      Verdict.GemstoneWrong,
      None
    )
  }

  private def observe(entry: Entry): Option[Observation] =
    Differential
      .verdict(entry.module, entry.gemstone, entry.reference)
      .orElse(Option.when(flagged(entry.gemstone) && rejected(entry.reference))(Verdict.Invalid))
      .map(verdict =>
        Observation(
          entry.source,
          entry.relative,
          "-",
          Some(entry.environment),
          entry.target,
          entry.gemstone.outcome,
          entry.reference,
          verdict,
          None,
          entry.gemstone.warnings
        )
      )

  private def flagged(gemstone: Differential.Gemstone): Boolean =
    !gemstone.outcome.accepted || gemstone.warnings.nonEmpty

  private def rejected(reference: Outcome): Boolean = reference match {
    case Outcome.Rejected(_) => true
    case _                   => false
  }

  private def observeMutant(
      base: Entry,
      mutant: Mutations.Mutant,
      tools: SpirvTools,
      policy: Validation.Policy
  ): Option[Observation] =
    ISA.encode(mutant.module).toOption.flatMap { bytes =>
      val environment = Differential.environment(mutant.module)
      val target      = Differential.target(mutant.module, environment)
      val gemstone    = Differential.gemstone(mutant.module, environment, policy)
      val reference   = tools.validate(bytes, target)
      Differential
        .verdict(mutant.module, gemstone, reference)
        .map(verdict =>
          Observation(
            base.source,
            base.relative,
            mutant.description,
            Some(environment),
            target,
            gemstone.outcome,
            reference,
            verdict,
            Some(mutant.module),
            gemstone.warnings
          )
        )
    }

  private def baseModules(entries: Vec[Entry], limit: Int): Vec[Entry] =
    Vec.from(
      entries
        .filter(entry => entry.gemstone.outcome.accepted && entry.reference.accepted)
        .groupBy(_.environment.toString)
        .toVector
        .sortBy((environment, _) => environment)
        .flatMap((_, group) =>
          group.sortBy(entry => (entry.module.instructions.size, entry.relative)).take(math.max(limit, 0))
        )
    )

  private def reduceRepresentatives(
      observations: Vec[Observation],
      tools: SpirvTools,
      options: Options
  ): Map[String, String] =
    options.reducedDirectory.fold(Map.empty[String, String]) { reducedDirectory =>
      val _ = Files.createDirectories(reducedDirectory)
      observations
        .filter(observation => observation.verdict == Verdict.GemstoneWrong && observation.candidate.nonEmpty)
        .groupBy(observation => Differential.ruleClass(Differential.signature(observation.reference.detail)))
        .toVector
        .filter((rule, _) => rule.nonEmpty)
        .sortBy((rule, _) => rule)
        .iterator
        .flatMap((rule, group) => reduceClass(rule, group, tools, options.stepLimit))
        .take(math.max(options.reduceLimit, 0))
        .zipWithIndex
        .map { (entry, index) =>
          val (rule, text) = entry
          val name         = f"R$index%03d.spvasm"
          val _            = Files.writeString(reducedDirectory.resolve(name), text)
          rule -> name
        }
        .toMap
    }

  private def reduceClass(
      rule: String,
      group: Vec[Observation],
      tools: SpirvTools,
      stepLimit: Int
  ): Option[(String, String)] =
    group
      .sortBy(observation => (observation.module, observation.mutation))
      .iterator
      .take(MaxReductionCandidates)
      .flatMap(observation =>
        observation.candidate
          .flatMap(candidate => reduced(candidate, observation, rule, tools, stepLimit))
          .flatMap(candidate => ISA.encode(candidate).toOption.flatMap(tools.disassemble))
      )
      .nextOption()
      .map(text => (rule, text))

  private def reduced(
      module: Module,
      observation: Observation,
      rule: String,
      tools: SpirvTools,
      stepLimit: Int
  ): Option[Module] =
    tools
      .reduce(module, observation.target, Differential.signature(observation.reference.detail), stepLimit)
      .flatMap { candidate =>
        verified(candidate, rule, tools).orElse(verified(repair(candidate, module), rule, tools))
      }

  private def verified(candidate: Module, rule: String, tools: SpirvTools): Option[Module] = {
    val environment = Differential.environment(candidate)
    val target      = Differential.target(candidate, environment)
    val reference   = ISA.encode(candidate).toOption.map(tools.validate(_, target))
    val gemstone    = Differential.gemstone(candidate, environment).outcome.accepted
    Option.when(
      gemstone && reference.exists(result => Differential.ruleClass(Differential.signature(result.detail)) == rule)
    )(candidate)
  }

  private def repair(reduced: Module, original: Module): Module = {
    val (leading, rest) = reduced.instructions.span {
      case Instruction.Capability(_) | Instruction.Extension(_) | Instruction.ExtInstImport(_, _) => true
      case _                                                                                      => false
    }
    val capabilities = leading.collect { case instruction: Instruction.Capability => instruction }
    val extensions   = leading.collect { case instruction: Instruction.Extension => instruction }
    val imports      = leading.collect { case instruction: Instruction.ExtInstImport => instruction }
    val present      = capabilities.map(instruction => Operand.unsigned(instruction.capability).toInt)
    val missing      = original.instructions.collect {
      case instruction: Instruction.Capability if !present.contains(Operand.unsigned(instruction.capability).toInt) =>
        instruction
    }
    val hasMemoryModel = reduced.instructions.exists {
      case Instruction.MemoryModel(_, _) => true
      case _                             => false
    }
    val memoryModel = if (hasMemoryModel) Vector.empty
    else original.instructions.collect { case instruction: Instruction.MemoryModel => instruction }
    val hasEntryPoint = reduced.instructions.exists {
      case Instruction.EntryPoint(_, _, _, _) => true
      case _                                  => false
    }
    val entryPoints = if (hasEntryPoint) Vector.empty
    else original.instructions.collect { case instruction @ Instruction.EntryPoint(_, _, _, _) => instruction }
    val executionModes = if (hasEntryPoint) Vector.empty
    else original.instructions.collect { case instruction @ Instruction.ExecutionMode(_, _) => instruction }
    reduced.copy(instructions =
      capabilities ++ missing ++ extensions ++ imports ++ memoryModel ++ entryPoints ++ executionModes ++ rest
    )
  }

  private def row(observation: Observation, index: Int, reduced: Map[String, String]): Row =
    Row(
      id = f"D${index + 1}%04d",
      source = observation.source,
      module = observation.module,
      mutation = observation.mutation,
      environment = observation.environment.fold("unknown")(_.toString),
      target = observation.target,
      gemstone = observation.gemstone.label,
      spirvVal = observation.reference.label,
      verdict = observation.verdict,
      gemstoneDetail = if (observation.gemstone.detail.nonEmpty) observation.gemstone.detail
      else observation.warnings.map(_.message).mkString("; "),
      spirvValDetail = observation.reference.detail,
      reduced = reduced.getOrElse(Differential.ruleClass(Differential.signature(observation.reference.detail)), "-")
    )

  private def describe(
      options: Options,
      tools: SpirvTools,
      modules: Vec[CorpusModule],
      entries: Vec[Entry],
      bases: Vec[Entry],
      mutants: Vec[(Entry, Mutations.Mutant)],
      rows: Vec[Row]
  ): Vec[String] = {
    val counts = Verdict.values.toVector.map(verdict => s"${verdict.label} ${rows.count(_.verdict == verdict)}")
    val corpus = options.corpora.map(root =>
      s"${Option(root.getFileName).fold(root.toString)(_.toString)} ${modules.count(_.source == Option(root.getFileName).fold(root.toString)(_.toString))}"
    )
    Vec.from(Vector(
      "gemstone SPIR-V validation differential triage",
      s"spirv-val: ${tools.version}",
      s"corpus: ${corpus.mkString(", ")} (${modules.size} modules, ${entries.count(_.gemstone.outcome.accepted)} accepted by Gemstone, ${entries.count(_.gemstone.warnings.nonEmpty)} with warnings)",
      s"mutations: ${mutants.size} from ${bases.size} base modules",
      s"limits: base-limit ${options.baseLimit}, mutation-limit ${options.mutationLimit}, id-alternatives ${options.idAlternatives}, reduce-limit ${options.reduceLimit}, step-limit ${options.stepLimit}",
      s"validation: ${options.policy.toString.toLowerCase}",
      "targets: OpenCL 2.2 for Kernel modules up to SPIR-V 1.2, the universal environment for newer ones, otherwise the oldest Vulkan release for the module's SPIR-V version",
      "verdicts: gemstone-wrong = Gemstone accepted a module spirv-val rejects, or rejected one spirv-val accepts without grammar backing; spirv-val-misses = Gemstone reported a finding spirv-val accepts and the grammar or specification backs it; specification-ambiguous = no evidence decides it, or the version is unsupported; invalid = Gemstone reported a finding (an error, or a tolerated warning) and spirv-val rejects a corpus module",
      s"rows: ${rows.size} (${counts.mkString(", ")})"
    ))
  }
}
