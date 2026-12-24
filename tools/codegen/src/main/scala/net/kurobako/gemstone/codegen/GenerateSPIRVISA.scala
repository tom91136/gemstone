package net.kurobako.gemstone.codegen

import cats.syntax.all.*
import com.monovore.decline.Command
import com.monovore.decline.Opts
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.string.*
import ujson.Value

object GenerateSPIRVISA {
  private case class Instructions(
      grammar: Path,
      extinst: Path,
      specification: Option[Path],
      sourceRoot: Path,
      nativeRoot: Path,
      validusage: Option[Path],
      vulkanregistry: Option[Path]
  )
  private case class ExtendedInstructionSet(
      name: String,
      objectName: String,
      instructions: Vector[(String, Int)],
      grammar: Vector[(String, Vector[String], Vector[String])]
  )
  private case class Operand(
      kind: NonEmpty[String],
      name: Option[NonEmpty[String]],
      quantifier: Option[NonEmpty[String]]
  )
  private case class Enumerant(
      value: Long,
      name: NonEmpty[String],
      parameters: Vector[NonEmpty[String]],
      aliases: Vector[NonEmpty[String]],
      version: String = "",
      lastVersion: String = "",
      capabilities: Vector[NonEmpty[String]] = Vector.empty,
      extensions: Vector[NonEmpty[String]] = Vector.empty
  )
  private case class OperandKind(
      kind: NonEmpty[String],
      category: NonEmpty[String],
      bases: Vector[NonEmpty[String]],
      enumerants: Vector[Enumerant]
  )
  private case class Entry(
      opcode: Int,
      name: NonEmpty[String],
      operands: Vector[Operand],
      aliases: Vector[NonEmpty[String]],
      grammarClass: String = "",
      version: String = "",
      lastVersion: String = "",
      capabilities: Vector[NonEmpty[String]] = Vector.empty,
      extensions: Vector[NonEmpty[String]] = Vector.empty
  )
  private case class Grammar(
      magic: Long,
      major: Int in 0 ~ 255,
      minor: Int in 0 ~ 255,
      entries: NonEmpty[Vec[Entry]],
      kinds: NonEmpty[Vec[OperandKind]]
  ) {
    private lazy val capabilityEnumerants: Vector[Enumerant] =
      kinds.toVector.find(_.kind.raw == "Capability").toVector.flatMap(_.enumerants)

    /** Every capability name and alias to its value, as the grammar names requirements. */
    lazy val capabilityValues: Map[String, Long] =
      capabilityEnumerants.flatMap(enumerant =>
        (enumerant.name +: enumerant.aliases).map(_.raw -> enumerant.value)
      ).toMap
  }
  private case class Field(name: String, operand: Operand)
  private val PackageRoot = "net/kurobako/gemstone/isa/spirv"

  // operand kinds whose enumerants hand-written code names as constants
  private val EnumerantObjects = Set(
    "AddressingModel",
    "BuiltIn",
    "Capability",
    "Decoration",
    "Dim",
    "ExecutionMode",
    "ExecutionModel",
    "FPRoundingMode",
    "FPEncoding",
    "FunctionControl",
    "FunctionParameterAttribute",
    "ImageFormat",
    "ImageOperands",
    "LinkageType",
    "MemoryAccess",
    "MemoryModel",
    "MemorySemantics",
    "Scope",
    "StorageClass",
    "TensorOperands",
    "TensorAddressingOperands"
  )

  private val ExtendedInstructionGrammars = Vector(
    ("extinst.glsl.std.450.grammar.json", "GLSL.std.450", "GlslStd450"),
    ("extinst.opencl.std.100.grammar.json", "OpenCL.std", "OpenClStd")
  )

  private val command = Command("GenerateSPIRVISA", "Generate SPIR-V ISA sources")(
    Opts.subcommands(
      Command("instructions", "Generate instruction sources")((
        CodegenCommand.path("grammar"),
        CodegenCommand.path("extinst-directory"),
        Opts
          .option[String]("specification", "Directory of the pinned SPIR-V specification documents")
          .map(Path.of(_))
          .orNone,
        CodegenCommand.path("generated-source-root"),
        CodegenCommand.path("generated-native-root"),
        Opts
          .option[String]("validusage", "Vulkan validusage.json for the Vulkan rule quotes")
          .map(Path.of(_))
          .orNone,
        Opts
          .option[String]("vulkanregistry", "Vulkan registry vk.xml for the SPIR-V capability tables")
          .map(Path.of(_))
          .orNone
      ).mapN(Instructions(_, _, _, _, _, _, _)))
    )
  )

  def main(arguments: Array[String]): Unit = CodegenCommand.run(command, arguments) {
    case Instructions(
          grammarPath,
          extinstDirectory,
          specification,
          sourceRoot,
          nativeRoot,
          validusage,
          vulkanregistry
        ) =>
      val grammar   = readGrammar(grammarPath)
      val extended  = readExtendedInstructions(extinstDirectory)
      val documents = specification.fold(Map.empty[SPIRVRules.Document, SPIRVSpecification.DocumentText]) { root =>
        SPIRVRules.Document.values.filter(_ != SPIRVRules.Document.Vulkan).map(document =>
          document -> SPIRVSpecification.read(root.resolve(document.path))
        ).toMap
      }
      val vulkanDocuments = validusage.map(path => SPIRVRules.Document.Vulkan -> VulkanRules.document(path)).toMap
      val base            = sourceRoot.resolve(PackageRoot)
      val enumerants      =
        grammar.kinds.toVector.filter(kind => kind.enumerants.nonEmpty && EnumerantObjects(kind.kind)).map { kind =>
          base.resolve(s"${kind.kind}.scala") -> renderEnumerants(kind)
        }
      val capabilityRegistry =
        vulkanregistry.map(path => VulkanCapabilities.parse(Files.readString(path)))
      syncRoot(
        sourceRoot,
        Map(
          base.resolve("SPIRV.scala")                   -> renderConstants(grammar),
          base.resolve("OperandKind.scala")             -> renderOperandKinds(grammar),
          base.resolve("NarrowEncoding.scala")          -> ImageFormats.narrowEncodingSource,
          base.resolve("ImageFormats.scala")            -> ImageFormats.scalaSource,
          base.resolve("ImageDescriptor.scala")         -> ImageDescriptorABI.scalaSource,
          base.resolve("PipeLayout.scala")              -> PipeABI.scalaSource,
          base.resolve("ExtendedInstruction.scala")     -> renderExtendedInstructions(extended),
          base.resolve("InstructionRequirements.scala") -> renderRequirements(grammar),
          base.resolve("InstructionLayout.scala")       -> renderLayout(grammar),
          base.resolve("ForwardReferences.scala")       -> renderForwardReferences(grammar),
          base.resolve("RuleTable.scala")               -> renderRuleTable(grammar, extended, documents),
          base.resolve("VulkanRuleTable.scala")         ->
            renderVulkanRuleTable(VulkanRules.rules ++ VulkanEnvironmentRules.rules, documents ++ vulkanDocuments),
          base.resolve("Instruction.scala") -> renderInstructions(grammar)
        ) ++ enumerants ++ capabilityRegistry.toVector.flatMap { registry =>
          Vector(
            base.resolve("VulkanCapabilityTable.scala") ->
              VulkanCapabilities.renderScala(registry, grammar.capabilityValues.view.mapValues(_.toInt).toMap)
          )
        }
      )
      capabilityRegistry.foreach(registry =>
        GeneratedFiles.write(
          nativeRoot.resolve("gemstone_vulkan_device_facts.hpp"),
          VulkanCapabilities.renderNative(registry)
        )
      )
      val _ = GeneratedFiles.write(nativeRoot.resolve("gemstone_image_formats.hpp"), ImageFormats.nativeSource)
      val nativeOutput = nativeRoot.resolve("gemstone_spirv_constants.hpp")
      val _            = GeneratedFiles.write(nativeOutput, renderNativeConstants(grammar))
      val _ = GeneratedFiles.write(nativeRoot.resolve("gemstone_image_descriptor.hpp"), ImageDescriptorABI.nativeSource)
      val _ = GeneratedFiles.write(nativeRoot.resolve("gemstone_pipe_layout.hpp"), PipeABI.nativeSource)
      Console.out.println(
        s"generated ${grammar.entries.size} typed SPIR-V core instructions and ${extended.map(_.instructions.size).sum} extended instructions"
      )
  }

  // OpSpecConstantOp's trailing operands depend on the embedded opcode and are
  // not listed in the core grammar, so append a repeated single-word tail. Every
  // permitted operand there (IdRef or LiteralInteger) is one word wide.
  private def grammarOverride(opname: String): Vector[Operand] =
    if (opname == "OpSpecConstantOp")
      Vector(
        Operand(
          "LiteralInteger",
          Some("operands"),
          Some("*")
        )
      )
    else Vector.empty

  // provisional OpenCL 2.1 SPIR-V named BuiltIn 35; later grammars dropped it, but older producers still emit it
  private def legacyEnumerants(kind: String): Vector[Enumerant] =
    if (kind == "BuiltIn") Vector(Enumerant(35L, "WorkgroupLinearId", Vector.empty, Vector.empty))
    else Vector.empty

  private def readGrammar(path: Path): Grammar = {
    val root = ujson.read(Files.readString(path, StandardCharsets.UTF_8)) match {
      case value: ujson.Obj => value
      case _                => throw IllegalArgumentException("SPIR-V grammar root is not an object")
    }
    val entries = arrayField(root, "instructions").map {
      case obj: ujson.Obj =>
        Entry(
          opcode = opcodeField(obj),
          name = stringField(obj, "opname"),
          operands = optionalObjectArray(obj, "operands").map { operand =>
            Operand(
              stringField(operand, "kind"),
              optionalString(operand, "name"),
              optionalString(operand, "quantifier")
            )
          } ++ grammarOverride(stringField(obj, "opname")),
          aliases = optionalStringArray(obj, "aliases"),
          grammarClass = optionalString(obj, "class").fold("")(_.raw),
          version = optionalString(obj, "version").fold("")(_.raw),
          lastVersion = optionalString(obj, "lastVersion").fold("")(_.raw),
          capabilities = optionalStringArray(obj, "capabilities"),
          extensions = optionalStringArray(obj, "extensions")
        )
      case _ => throw IllegalArgumentException("instruction entry is not an object")
    }.sortBy(_.opcode)
    val wrappedEntries = Vec.from(entries).unsafe[NonEmpty[Vec[Entry]]]
    val kinds          = arrayField(root, "operand_kinds").map {
      case obj: ujson.Obj =>
        OperandKind(
          kind = stringField(obj, "kind"),
          category = stringField(obj, "category"),
          bases = optionalStringArray(obj, "bases"),
          enumerants =
            (optionalObjectArray(obj, "enumerants").map { enumerant =>
              Enumerant(
                parseUnsigned(field(enumerant, "value")),
                stringField(enumerant, "enumerant"),
                optionalObjectArray(enumerant, "parameters").map(parameter => stringField(parameter, "kind")),
                optionalStringArray(enumerant, "aliases"),
                version = optionalString(enumerant, "version").fold("")(_.raw),
                lastVersion = optionalString(enumerant, "lastVersion").fold("")(_.raw),
                capabilities = optionalStringArray(enumerant, "capabilities"),
                extensions = optionalStringArray(enumerant, "extensions")
              )
            } ++ legacyEnumerants(stringField(obj, "kind"))).groupBy(_.value).values.map { values =>
              val first = values.head
              first.copy(aliases =
                (first.aliases ++ values.tail.flatMap(value => value.name +: value.aliases)).distinct
              )
            }.toVector.sortBy(_.value)
        )
      case _ => throw IllegalArgumentException("operand kind is not an object")
    }
    Grammar(
      magic = parseUnsigned(field(root, "magic_number")),
      major = versionField(root, "major_version"),
      minor = versionField(root, "minor_version"),
      entries = wrappedEntries,
      kinds = Vec.from(kinds).unsafe[NonEmpty[Vec[OperandKind]]]
    )
  }

  private def renderInstructions(grammar: Grammar): String = {
    val entriesWithFields = grammar.entries.toVector.map(entry => entry -> fields(entry))
    val definitions       = entriesWithFields.map((entry, entryFields) => renderDefinition(entry, entryFields))
    val cases             = entriesWithFields.map((entry, entryFields) => renderCase(entry, entryFields))
    val aliases           = Emission.collection(
      "Map",
      grammar.entries.toVector.flatMap(entry =>
        entry.aliases.map(name =>
          s"${Emission.literal(name)} -> Definition.${normaliseCase(entry.name.stripPrefix("Op"))}"
        )
      )
    )
    val kinds = grammar.kinds.toVector.filter(kind => kind.category == "ValueEnum" || kind.category == "BitEnum")
      .map(renderKind(grammar, _))
    val instruction = GeneratedHeader.scala("from the pinned Khronos SPIR-V core grammar") +
      s"""|package net.kurobako.gemstone.isa.spirv
        |
        |import net.kurobako.gemstone.constraint.*
        |import net.kurobako.gemstone.isa.*
        |import net.kurobako.gemstone.collection.*
        |import net.kurobako.gemstone.collection.Vec.*
        |import net.kurobako.gemstone.isa.spirv.OperandDecoder.*
        |
        |${GeneratedHeader.annotation()}object Instruction {
        |  type Decoder = (RawInstruction, Map[Word, Int]) => Either[InstructionDecodeError, Instruction]
        |
        |  enum Definition(
        |      val opcode: NonEmpty[java.lang.String],
        |      val opcodeNumber: SPIRVOpcodeNumber,
        |      decode: Definition => Decoder,
        |      operands: java.lang.String
        |  ) derives CanEqual {
        |${definitions.mkString("\n")}
        |
        |    val shapes: Vec[OperandShape] = OperandShape.parse(operands)
        |    lazy val decoder: Decoder = decode(this)
        |  }
        |
        |  val version: Version = Version(
        |    ${grammar.major},
        |    ${grammar.minor}
        |  )
        |  val definitions: Vec[Definition] = Definition.values.toVec
        |
        |  val operandKinds: Map[OperandKind, OperandKindInfo] =
        |    ${table(kinds)}.view.map(row => OperandKindInfo.parse(row)).map(value => value.kind -> value).toMap
        |
        |  private val aliases: Map[java.lang.String, Definition] = $aliases
        |  private val byNumber: Map[SPIRVOpcodeNumber, Vec[Definition]] =
        |    definitions.groupMap(_.opcodeNumber)(value => value)
        |  private val byOpcode: Map[NonEmpty[java.lang.String], Vec[Definition]] =
        |    definitions.groupMap(_.opcode)(value => value)
        |
        |  def definitionsFor(opcodeNumber: SPIRVOpcodeNumber): Vec[Definition] =
        |    byNumber.getOrElse(opcodeNumber, Vec.empty[Definition])
        |  def definitionsFor(opcode: NonEmpty[java.lang.String]): Vec[Definition] =
        |    byOpcode.getOrElse(opcode, aliases.get(opcode).toVec)
        |
        |  def decode(raw: RawInstruction, widths: Map[Word, Int]): Either[InstructionDecodeError, Instruction] = {
        |    val candidates = definitionsFor(raw.opcodeNumber)
        |    candidates match {
        |      case Vec() => Left(InstructionDecodeError.UnknownOpcode(raw.opcodeNumber))
        |      case Vec(definition) => definition.decoder(raw, widths)
        |      case _ =>
        |        val matches = candidates.flatMap(definition =>
        |          definition.decoder(raw, widths).toOption.map(instruction => definition -> instruction)
        |        )
        |        matches match {
        |          case Vec((_, instruction)) => Right(instruction)
        |          case Vec() =>
        |            Left(InstructionDecodeError.NoMatchingDefinition(
        |              raw.opcodeNumber,
        |              Vec.nonEmpty(candidates.head.opcode, candidates.tail.map(_.opcode)*)
        |            ))
        |          case values =>
        |            Left(InstructionDecodeError.AmbiguousDefinition(
        |              raw.opcodeNumber,
        |              Vec.nonEmpty(values.head._1.opcode, values.tail.map(_._1.opcode)*)
        |            ))
        |        }
        |    }
        |  }
        |
        |  def encode(instruction: Instruction): RawInstruction =
        |    RawInstruction(instruction.definition.opcodeNumber, instruction.operands.flatMap(_.words))
        |
        |  private def decodeDefinition(
        |      definition: Definition,
        |      raw: RawInstruction,
        |      widths: Map[Word, Int],
        |      construct: DecodedOperands => Instruction
        |  ): Either[InstructionDecodeError, Instruction] =
        |    if (raw.opcodeNumber != definition.opcodeNumber)
        |      Left(InstructionDecodeError.DecoderOpcodeMismatch(definition.opcodeNumber, raw.opcodeNumber))
        |    else
        |      OperandDecoder
        |        .decode(definition.opcode, raw.operandWords, definition.shapes, operandKinds, widths)
        |        .map(construct)
        |}
        |
        |${GeneratedHeader.annotation()}enum Instruction(val definition: Instruction.Definition, operandValues: Operand*) derives CanEqual {
        |${cases.mkString("\n")}
        |
        |  def operands: Vec[Operand] = operandValues.toVec
        |  final def opcode: NonEmpty[java.lang.String] = definition.opcode
        |  final def opcodeNumber: SPIRVOpcodeNumber = definition.opcodeNumber
        |  final def decoder: Instruction.Decoder = definition.decoder
        |}
        |
        |""".stripMargin
    instruction
  }

  private def renderDefinition(entry: Entry, fields: Vector[Field]): String = {
    val caseName  = normaliseCase(entry.name.stripPrefix("Op"))
    val parameter = if (fields.isEmpty) "_" else "values"
    val decoder   =
      "definition => (raw, widths) =>" +
        s" Instruction.decodeDefinition(definition, raw, widths, $parameter => ${construct(entry, fields)})"
    s"    case $caseName extends Definition(\"${Emission.escape(entry.name)}\", " +
      s"SPIRVOpcodeNumber(${entry.opcode}), $decoder, ${Emission.literal(renderShapes(fields))})"
  }

  private def renderCase(entry: Entry, fields: Vector[Field]): String = {
    val caseName = normaliseCase(entry.name.stripPrefix("Op"))
    if (fields.isEmpty) s"  case $caseName() extends Instruction(Instruction.Definition.$caseName)"
    else {
      val parameters = fields.map { field =>
        field.operand.quantifier match {
          case Some("?") => s"${field.name}: Option[Operand]"
          case Some("*") => s"${field.name}: Vec[Operand]"
          case _         => s"${field.name}: Operand"
        }
      }.mkString(", ")
      if (fields.forall(_.operand.quantifier.isEmpty)) {
        val operands = fields.map(_.name).mkString(", ")
        s"  case $caseName($parameters) extends Instruction(Instruction.Definition.$caseName, $operands)"
      } else {
        def flush(parts: Vector[String], required: Vector[String]): Vector[String] =
          if (required.isEmpty) parts else parts :+ required.mkString("Vec(", ", ", ")")
        val (parts, required) = fields.foldLeft((Vector.empty[String], Vector.empty[String])) {
          case ((parts, required), field) =>
            field.operand.quantifier match {
              case Some("?") =>
                (flush(parts, required) :+ s"${field.name}.toVec", Vector.empty)
              case Some("*") =>
                (flush(parts, required) :+ field.name, Vector.empty)
              case _ => (parts, required :+ field.name)
            }
        }
        val operands = flush(parts, required).mkString(" ++ ")
        s"  case $caseName($parameters) extends Instruction(Instruction.Definition.$caseName, ($operands)*)"
      }
    }
  }

  /** The operand shapes `OperandShape.parse` reads. */
  private def renderShapes(fields: Vector[Field]): String =
    fields.map(field => s"${field.operand.kind}${field.operand.quantifier.getOrElse("")}").mkString(" ")

  private def renderOperandKinds(grammar: Grammar): String = {
    val categories = grammar.kinds.map(_.category).distinct.sorted.mkString(", ")
    val cases      = grammar.kinds.map { kind =>
      val bases = Emission.collection("Vector", kind.bases.map(value => s"OperandKind.$value"))
      s"  case ${kind.kind} extends OperandKind(OperandKind.Category.${kind.category}, $bases)"
    }.mkString("\n")
    GeneratedHeader.scala("from the pinned Khronos SPIR-V core grammar") +
      s"""|package net.kurobako.gemstone.isa.spirv
          |
          |object OperandKind {
          |  enum Category derives CanEqual { case $categories }
          |}
          |
          |${GeneratedHeader.annotation()}enum OperandKind(val category: OperandKind.Category, val components: Vector[OperandKind]) derives CanEqual {
          |$cases
          |}
          |""".stripMargin
  }

  /** The table row `OperandKindInfo.parse` reads. */
  private def renderKind(grammar: Grammar, kind: OperandKind): String = {
    def list(values: Vector[NonEmpty[String]]): String           = values.map(_.raw).mkString(",")
    def capabilityList(values: Vector[NonEmpty[String]]): String =
      values.map(value =>
        grammar.capabilityValues.getOrElse(value.raw, throw IllegalArgumentException(s"unknown capability $value"))
      ).mkString(",")
    val enumerants = kind.enumerants.map { enumerant =>
      require(
        (enumerant.name +: (enumerant.parameters ++ enumerant.aliases)).forall(_.forall(!" ,\t\n".contains(_))),
        s"${kind.kind} enumerant ${enumerant.name} does not fit the operand kind table"
      )
      s"${enumerant.name} ${enumerant.value} ${enumerant.version} ${enumerant.lastVersion} " +
        s"${capabilityList(enumerant.capabilities)} ${list(enumerant.extensions)} " +
        s"${list(enumerant.parameters)} ${list(enumerant.aliases)}"
    }
    (kind.kind.raw +: enumerants).mkString("\t")
  }

  private def construct(entry: Entry, fields: Vector[Field]): String = {
    val caseName  = normaliseCase(entry.name.stripPrefix("Op"))
    val arguments = fields.zipWithIndex.map { case (field, index) =>
      val value = field.operand.quantifier match {
        case Some("?") => s"values.optional($index)"
        case Some("*") => s"values.repeated($index)"
        case _         => s"values.required($index)"
      }
      if (fields.size > 4) s"${field.name} = $value" else value
    }
    if (arguments.isEmpty) s"Instruction.$caseName()"
    else s"Instruction.$caseName(${arguments.mkString(", ")})"
  }

  private def fields(entry: Entry): Vector[Field] = {
    val generic = entry.operands.zipWithIndex.collect {
      case (operand, index) if operand.name.exists(_.toLowerCaseRoot.startsWith("operand")) =>
        index
    }
    val letters = generic.zipWithIndex.toMap
    val bases   = entry.operands.zipWithIndex.map { case (operand, index) =>
      val name =
        if (operand.kind == "IdResultType") "resultType"
        else if (operand.kind == "IdResult") "dest"
        else if (operand.kind == "MemoryAccess" || operand.kind == "ImageOperands") "mods"
        else operand.name.map(_.toLowerCaseRoot) match {
          case Some("condition")                          => "pred"
          case Some("predicate")                          => "pred"
          case Some("memory access")                      => "mods"
          case Some("image operands")                     => "mods"
          case Some("object")                             => "src"
          case Some(value) if value.startsWith("operand") =>
            if (operand.quantifier.contains("*")) "srcs"
            else if (generic.size == 1) "src"
            else s"src${letter(letters(index))}"
          case _ => normaliseField(operand.name.getOrElse(operand.kind))
        }
      name
    }
    val counts = bases.groupMapReduce(value => value)(_ => 1)(_ + _)
    entry.operands.zip(bases).foldLeft((Map.empty[String, Int], Vector.empty[Field])) {
      case ((seen, fields), (operand, base)) =>
        val occurrence = seen.getOrElse(base, 0)
        val name       = if (counts(base) == 1) base else s"$base${letter(occurrence)}"
        val next       = (seen.updated(base, occurrence + 1), fields :+ Field(name, operand))
        next
    }._2
  }

  private def normaliseCase(value: String): String = Identifiers.upperCamel(value, "", "Instruction")

  private def normaliseField(value: String): String = {
    val words       = Text.identifierWords(value.replace("~", ""))
    val abbreviated = words.map {
      case word if word.equalsIgnoreCase("source")       => "src"
      case word if word.equalsIgnoreCase("sources")      => "srcs"
      case word if word.equalsIgnoreCase("instruction")  => "inst"
      case word if word.equalsIgnoreCase("instructions") => "insts"
      case word                                          => word
    }
    val raw = abbreviated.headOption.fold("operand")(word => s"${word.head.toLower}${word.tail}") +
      abbreviated.drop(1).map(word => s"${word.head.toUpper}${word.tail}").mkString
    val prefixed = if (raw.headOption.exists(_.isDigit)) s"operand$raw" else raw
    prefixed match {
      case "type"      => "dataType"
      case "match"     => "matchValue"
      case "class"     => "classValue"
      case "object"    => "src"
      case "val"       => "value"
      case "var"       => "variable"
      case "macro"     => "macroValue"
      case "enum"      => "enumValue"
      case "given"     => "givenValue"
      case "extension" => "extensionValue"
      case "opcode"    => "instructionOpcode"
      case "operands"  => "operandList"
      case other       => other
    }
  }

  private def letter(index: Int): String = ('A'.toInt + index).toChar.toString

  private def field(obj: ujson.Obj, name: String): Value =
    obj.value.getOrElse(name, throw IllegalArgumentException(s"missing JSON field $name"))
  private def arrayField(obj: ujson.Obj, name: String): Vector[Value] = field(obj, name) match {
    case ujson.Arr(values) => values.toVector
    case _                 => throw IllegalArgumentException(s"JSON field $name is not an array")
  }
  private def optionalObjectArray(obj: ujson.Obj, name: String): Vector[ujson.Obj] = obj.value.get(name).toVector
    .flatMap {
      case ujson.Arr(values) => values.toVector.map {
          case value: ujson.Obj => value
          case _                => throw IllegalArgumentException(s"JSON field $name contains a non-object")
        }
      case _ => throw IllegalArgumentException(s"JSON field $name is not an array")
    }
  private def optionalStringArray(
      obj: ujson.Obj,
      name: String
  ): Vector[NonEmpty[String]] = obj.value.get(name).toVector
    .flatMap {
      case ujson.Arr(values) => values.toVector.map(string(_, name, "contains a non-string"))
      case _                 => throw IllegalArgumentException(s"JSON field $name is not an array")
    }
  private def string(value: ujson.Value, name: String, problem: String): NonEmpty[String] = value match {
    case ujson.Str(text) => nonEmpty(text, s"JSON field $name")
    case _               => throw IllegalArgumentException(s"JSON field $name $problem")
  }
  private def stringField(obj: ujson.Obj, name: String): NonEmpty[String] =
    string(field(obj, name), name, "is not a string")
  private def optionalString(obj: ujson.Obj, name: String): Option[NonEmpty[String]] =
    obj.value.get(name).map(string(_, name, "is not a string"))
  private def numberField(obj: ujson.Obj, name: String): Int = field(obj, name) match {
    case ujson.Num(value) if value.isValidInt => value.toInt
    case _                                    => throw IllegalArgumentException(s"JSON field $name is not an int")
  }
  private def opcodeField(obj: ujson.Obj): Int = {
    val value = numberField(obj, "opcode")
    if (value >= 0 && value <= 65535) value
    else throw IllegalArgumentException(s"JSON field opcode must be between 0 and 65535: $value")
  }

  private def versionField(obj: ujson.Obj, name: String): Int in 0 ~ 255 =
    numberField(obj, name).refine[Int in 0 ~ 255]
      .fold(error => throw IllegalArgumentException(s"invalid JSON field $name: $error"), identity)

  private def nonEmpty(value: String, description: String): NonEmpty[String] =
    value.refine[NonEmpty[String]]
      .fold(
        error => throw IllegalArgumentException(s"$description must be non-empty: $error"),
        identity
      )
  private def parseUnsigned(value: Value): Long = value match {
    case ujson.Str(text) if text.startsWith("0x") => java.lang.Long.parseUnsignedLong(text.drop(2), 16)
    case ujson.Str(text)                          => java.lang.Long.parseLong(text)
    case ujson.Num(number) if number.isWhole && number >= Long.MinValue && number <= Long.MaxValue => number.toLong
    case _ => throw IllegalArgumentException("enumerant value is not an integer")
  }

  private def readExtendedInstructions(directory: Path): Vector[ExtendedInstructionSet] =
    ExtendedInstructionGrammars.map { case (file, name, objectName) =>
      val root = ujson.read(Files.readString(directory.resolve(file), StandardCharsets.UTF_8)) match {
        case value: ujson.Obj => value
        case _                => throw IllegalArgumentException(s"$file root is not an object")
      }
      val entries = arrayField(root, "instructions").map {
        case obj: ujson.Obj =>
          val opname: String = stringField(obj, "opname")
          val opcode: Int    = opcodeField(obj)
          (
            opname,
            opcode,
            optionalStringArray(obj, "capabilities").map(_.raw),
            optionalObjectArray(obj, "operands").map(operand => stringField(operand, "name").raw)
          )
        case _ => throw IllegalArgumentException(s"$file instruction entry is not an object")
      }
      val instructions = entries.map((name, opcode, _, _) => name -> opcode)
      require(
        instructions.map(_._1).distinct.size == instructions.size,
        s"$file has duplicate extended instruction names"
      )
      require(
        instructions.map(_._2).distinct.size == instructions.size,
        s"$file has duplicate extended instruction opcodes"
      )
      ExtendedInstructionSet(
        name,
        objectName,
        instructions,
        entries.map((name, _, capabilities, operands) => (name, capabilities, operands))
      )
    }

  private def renderExtendedInstructions(sets: Vector[ExtendedInstructionSet]): String = {
    val objects = sets.map { set =>
      val values = set.instructions.map { case (name, opcode) =>
        val safe = Identifiers.upperCamel(name, "Value", "Value")
        s"    final val $safe = $opcode"
      }.mkString("\n")
      s"""|  /** ${Emission.escape(set.name)} */
          |  object ${set.objectName} {
          |$values
          |  }""".stripMargin
    }.mkString("\n\n")
    val names = sets.map { set =>
      val entries =
        set.instructions.map { case (name, opcode) => s"${Emission.literal(name)} -> $opcode" }.mkString(", ")
      s"    ${Emission.literal(set.name)} -> Map($entries)"
    }.mkString(",\n")
    val grammar = sets.flatMap(set =>
      set.grammar.map((name, capabilities, operands) =>
        (Vector(set.name, name, capabilities.mkString(",")) ++ operands).mkString("\t")
      )
    )
    GeneratedHeader.scala("from the pinned Khronos SPIR-V extended instruction grammars") +
      s"""|package net.kurobako.gemstone.isa.spirv
          |
          |import net.kurobako.gemstone.collection.*
          |import net.kurobako.gemstone.collection.Vec.*
          |
          |${GeneratedHeader.annotation()}object ExtendedInstruction {
          |  val names: Map[String, Map[String, Int]] = Map(
          |$names
          |  )
          |
          |  /** The capabilities any one of which enables an instruction, and the grammar's names of its operands after its
          |    * set and opcode, by set and instruction.
          |    */
          |  lazy val grammar: Map[String, Map[String, (capabilities: Vec[String], operands: Vec[String])]] =
          |    ${table(grammar)}.map(_.split('\\t').toVec).groupBy(_.head).map((set, rows) =>
          |      set -> rows.map(row => row(1) -> (Vec.from(row(2).split(',')).filter(_.nonEmpty), row.drop(3))).toMap
          |    )
          |$objects
          |}
          |""".stripMargin
  }

  /** Tab-separated rows as string constants of bounded size, each row ending in a newline, read back as rows. */
  private def table(rows: Vector[String]): String = {
    val chunks = rows.foldLeft(Vector.empty[String]) { (chunks, row) =>
      if (chunks.nonEmpty && chunks.last.length + row.length < 8000) chunks.init :+ (chunks.last + row + "\n")
      else chunks :+ (row + "\n")
    }
    s"Vec(${chunks.map(Emission.literal(_)).mkString(", ")}).flatMap(_.split('\\n').toVec)"
  }

  /** A grammar version ("1.3", "None" or absent) as `major * 256 + minor`, `-1` for extension-only and `absent` when
    * the grammar names none.
    */
  private def versionNumber(version: String, absent: Int): Int =
    if (version.isEmpty) absent
    else if (version == "None") -1
    else {
      val parts = version.split('.')
      require(parts.length == 2 && parts.forall(_.forall(_.isDigit)), s"unexpected version $version")
      parts(0).toInt * 256 + parts(1).toInt
    }

  private def renderRequirements(grammar: Grammar): String = {
    def capabilityValues(values: Vector[NonEmpty[String]]): String =
      values.map(value =>
        grammar.capabilityValues.getOrElse(value.raw, throw IllegalArgumentException(s"unknown capability $value"))
      ).mkString(",")
    val rows = grammar.entries.toVector.map(entry =>
      Vector(
        entry.opcode.toString,
        entry.grammarClass,
        entry.version,
        entry.lastVersion,
        entry.capabilities.map(_.raw).mkString(","),
        entry.extensions.map(_.raw).mkString(","),
        capabilityValues(entry.capabilities),
        versionNumber(entry.version, Int.MaxValue).toString,
        versionNumber(entry.lastVersion, Int.MaxValue).toString
      ).mkString("\t")
    )
    GeneratedHeader.scala("from the pinned Khronos SPIR-V core grammar") +
      s"""|package net.kurobako.gemstone.isa.spirv
          |
          |import net.kurobako.gemstone.collection.*
          |import net.kurobako.gemstone.collection.Vec.*
          |
          |${GeneratedHeader.annotation()}object InstructionRequirements {
          |  private def names(field: String): Vec[String] = Vec.from(field.split(',')).filter(_.nonEmpty)
          |  private def values(field: String): Vec[Int] = Vec.from(field.split(',')).filter(_.nonEmpty).map(_.toInt)
          |
          |  /** By opcode number. */
          |  lazy val all: Map[Int, InstructionRequirements] =
          |    ${table(rows)}.map { row =>
          |      val fields = row.split("\\t", -1)
          |      fields(0).toInt -> InstructionRequirements(
          |        fields(1), fields(2), fields(3), names(fields(4)), names(fields(5)), values(fields(6)),
          |        fields(7).toInt, fields(8).toInt
          |      )
          |    }.toMap
          |}
          |
          |/** What the grammar files an instruction under, the version that made it core ("None" for one only an extension
          |  * adds, "" for none) and the last version that has it, and the capabilities and extensions any one of which
          |  * enables it. Versions are `major * 256 + minor`, `-1` for extension-only and `Int.MaxValue` when the grammar
          |  * names none.
          |  */
          |case class InstructionRequirements(
          |    grammarClass: String,
          |    version: String,
          |    lastVersion: String,
          |    capabilities: Vec[String],
          |    extensions: Vec[String],
          |    capabilityValues: Vec[Int],
          |    minVersion: Int,
          |    lastVersionValue: Int
          |)
          |""".stripMargin
  }

  // These domains are consumed by reflection and execution on both sides of the RPC ABI.
  private val ConstantKinds = Set(
    "BuiltIn",
    "Decoration",
    "ExecutionModel",
    "ExecutionMode",
    "StorageClass",
    "Dim",
    "ImageFormat",
    "ImageOperands",
    "FPRoundingMode",
    "FunctionParameterAttribute",
    "Scope",
    "GroupOperation"
  )

  private def constantGroups(grammar: Grammar): Vector[(String, Vector[(String, Long)])] =
    Vector("Opcode" ->
      grammar.entries.toVector.map(entry => entry.name.raw.stripPrefix("Op") -> entry.opcode.toLong)) ++
      grammar.kinds.toVector.filter(kind => ConstantKinds(kind.kind.raw)).map { kind =>
        kind.kind.raw -> kind.enumerants.map { enumerant =>
          val name = enumerant.name.raw
          (if (name.head.isDigit) s"_$name" else name) -> enumerant.value
        }
      }

  private def renderConstants(grammar: Grammar): String = {
    val groups = constantGroups(grammar).collect {
      case (kind, values) if kind == "Opcode" =>
        val fields = values.map { case (name, value) =>
          val safe = if (ScalaKeywords(name)) s"`$name`" else name
          s"    final val $safe: Int = ${value.toInt}"
        }.mkString("\n")
        s"  object $kind {\n$fields\n  }"
    }.mkString("\n\n")
    GeneratedHeader.scala("from the pinned Khronos SPIR-V core grammar") +
      s"""|package net.kurobako.gemstone.isa.spirv
          |
          |${GeneratedHeader.annotation()}object SPIRV {
          |  final val Magic: Int = ${grammar.magic}
          |$groups
          |}
          |""".stripMargin
  }

  private def renderNativeConstants(grammar: Grammar): String = {
    val groups = constantGroups(grammar).map(Emission.cppConstants(_, _)).mkString("\n\n")
    GeneratedHeader.cpp("from the pinned Khronos SPIR-V core grammar") +
      s"#pragma once\n\n#include <cstdint>\n\nnamespace gemstone::spirv {\ninline constexpr uint32_t Magic = ${grammar.magic}u;\n$groups\n} // namespace gemstone::spirv\n"
  }

  private def renderEnumerants(kind: OperandKind): String = {
    val raw        = kind.kind
    val objectName = if (ScalaKeywords(raw)) s"`$raw`" else raw
    val constants  = kind.enumerants.map { enumerant =>
      val name: String = enumerant.name
      Identifiers.upperCamel(name, "Value", "Value") -> enumerant.value
    }
    val values = constants.map { case (safe, value) => s"    final val $safe: Int = ${value.toInt}" }.mkString("\n")
    GeneratedHeader.scala("from the pinned Khronos SPIR-V core grammar") +
      s"""|package net.kurobako.gemstone.isa.spirv
          |
          |${GeneratedHeader.annotation()}object $objectName {
          |$values
          |}
          |""".stripMargin
  }

  private def renderRuleTable(
      grammar: Grammar,
      extended: Vector[ExtendedInstructionSet],
      documents: Map[SPIRVRules.Document, SPIRVSpecification.DocumentText]
  ): String = {
    val entries   = grammar.entries.toVector.map(entry => entry.name.raw -> entry).toMap
    val kindNames = grammar.kinds.toVector.map(_.kind.raw).toSet
    checkStorageClasses(grammar)
    if (documents.nonEmpty) checkCitations(documents)
    val grammarKinds = grammar.kinds.toVector.map(operandKind => operandKind.kind.raw -> operandKind).toMap
    val enumerants = Vector("Dim", "ImageFormat", "StorageClass").foldLeft(Map.empty[String, Long]) { (values, kind) =>
      grammarKinds.get(kind) match {
        case None              => values
        case Some(operandKind) =>
          operandKind.enumerants.foldLeft(values) { (values, enumerant) =>
            (enumerant.name +: enumerant.aliases).foldLeft(values) { (values, name) =>
              values.get(name.raw).foreach(previous =>
                require(previous == enumerant.value, s"$kind ${name.raw} repeats another enumerant's name")
              )
              values.updated(name.raw, enumerant.value)
            }
          }
      }
    }
    val decorations = grammarKinds.get("Decoration").fold(Map.empty[String, Long])(operandKind =>
      operandKind.enumerants.flatMap(enumerant =>
        (enumerant.name +: enumerant.aliases).map(_.raw -> enumerant.value)
      ).toMap
    )
    val masks =
      Vector(
        "FunctionControl",
        "LoopControl",
        "SelectionControl",
        "MemoryAccess",
        "TensorOperands",
        "TensorAddressingOperands"
      )
        .flatMap { kind =>
          grammarKinds.get(kind).toVector.flatMap(_.enumerants.flatMap(enumerant =>
            (enumerant.name +: enumerant.aliases).map(name => s"$kind.${name.raw}" -> enumerant.value)
          ))
        }.toMap
    val known = enumerants ++ decorations.map((name, value) => s"Decoration.$name" -> value) ++ masks
    val kinds = SPIRVRules.kinds.collect {
      case (id, kind, predicate, citation) if kindNames(kind) =>
        renderRule(
          id,
          s"Rule.Target.Kind(OperandKind.$kind)",
          renderPredicate(predicate, None, known),
          citation.text
        )
    }
    val allFamilies = SPIRVRules.families ++ SPIRVRulesL2CompositeMemory.families ++ SPIRVRulesL5OpenCL.families
    val families    = allFamilies.map { (family, rules) =>
      val rows = rules.map { rule =>
        require(entries.contains(rule.opcode), s"${rule.opcode} is not in the grammar")
        renderOperandRule(entries(rule.opcode), rule, known)
      }
      familyRows(family, rows)
    }
    val extendedFamilies = SPIRVRules.extended.map { (family, rules) =>
      familyRows(family, rules.map(rule => renderExtendedRule(extended, rule, known)))
    }
    val definitions = (families ++ extendedFamilies).flatMap(_._1)
    val rules       = (families ++ extendedFamilies)
      .flatMap(_._2)
      .mkString("kinds ++ ", " ++ ", "")
    GeneratedHeader.scala("from the pinned Khronos SPIR-V core grammar") +
      s"""|package net.kurobako.gemstone.isa.spirv
          |
          |import net.kurobako.gemstone.collection.*
          |
          |${GeneratedHeader.annotation()}object RuleTable {
          |  val rules: Vec[Rule] = $rules
          |
          |  private def kinds: Vec[Rule] = Vec(
          |${kinds.map(row => s"    $row").mkString(",\n")}
          |  )
          |
          |${definitions.mkString("\n\n")}
          |}
          |""".stripMargin
  }

  private val RuleChunk = 16

  private def familyRows(family: String, rows: Vector[String]): (Vector[String], Vector[String]) =
    if (rows.isEmpty) (Vector(s"  private def $family: Vec[Rule] = Vec.empty[Rule]"), Vector(family))
    else {
      val chunks      = rows.grouped(RuleChunk).toVector
      val names       = chunks.indices.map(index => if (chunks.length == 1) family else s"${family}_$index").toVector
      val definitions = names.zip(chunks).map { (name, chunk) =>
        s"  private def $name: Vec[Rule] = Vec(\n${chunk.map(row => s"    $row").mkString(",\n")}\n  )"
      }
      (definitions, names)
    }

  private def renderExtendedRule(
      sets: Vector[ExtendedInstructionSet],
      rule: SPIRVRules.ExtInstRule,
      enumerants: Map[String, Long]
  ): String = {
    val set = sets
      .find(_.name == rule.set)
      .getOrElse(throw IllegalArgumentException(s"${rule.set} is not an extended instruction set"))
    val operands = set.grammar
      .find(_._1 == rule.instruction)
      .map(_._3)
      .getOrElse(throw IllegalArgumentException(s"${rule.set} has no ${rule.instruction}"))
    if (rule.index < 0) {
      require(rule.operand == "Result Type", s"${rule.set} ${rule.instruction} has no ${rule.operand}")
    } else {
      require(
        rule.index < operands.length,
        s"${rule.set} ${rule.instruction} has ${operands.length} operands, not ${rule.index + 1}"
      )
      require(
        operands(rule.index) == rule.operand,
        s"${rule.set} ${rule.instruction} operand ${rule.index} is ${operands(rule.index)}, not ${rule.operand}"
      )
    }
    val positions = OperandPositions(
      if (rule.index < 0) 0 else 4 + rule.index,
      name => {
        val at = operands.indexOf(name)
        require(at >= 0, s"${rule.set} ${rule.instruction} has no operand $name")
        4 + at
      }
    )
    renderRule(
      extendedRuleId(rule),
      s"Rule.Target.ExtInst(${Emission.literal(rule.set)}, ${Emission.literal(rule.instruction)}, " +
        s"${rule.index}, ${Emission.literal(rule.operand)}, OperandQuantifier.${rule.quantifier})",
      renderPredicate(rule.predicate, Some(positions), enumerants),
      rule.citation.text
    )
  }

  private def extendedRuleId(rule: SPIRVRules.ExtInstRule): String =
    s"${rule.set}.${rule.instruction}.${rule.operand.filterNot(_.isWhitespace)}" +
      (if (rule.detail.isEmpty) "" else s".${rule.detail}")

  private[codegen] def renderVulkanRuleTable(
      rules: Vector[VulkanRules.Rule],
      documents: Map[SPIRVRules.Document, SPIRVSpecification.DocumentText]
  ): String = {
    if (documents.contains(SPIRVRules.Document.Vulkan)) {
      val errors = SPIRVSpecification.verify(rules.map(rule => rule.vuid -> rule.citation), documents)
      require(errors.isEmpty, errors.mkString("the specification does not hold these quotes:\n", "\n", ""))
    }
    val rows = rules.map(rule =>
      s"VulkanCheck.VulkanRule(${Emission.literal(rule.vuid)}, ${renderVulkanPredicate(rule.predicate)}, " +
        s"Environments.of(${rule.environments.map(name => s"Validation.Environment.$name").mkString(", ")}), " +
        s"${Emission.literal(rule.citation.text)})"
    )
    // the static initializer has a bytecode size limit, so each chunk of rows is its own method
    val chunks = rows.grouped(32).toVector
    GeneratedHeader.scala("from the pinned Khronos Vulkan registry") +
      s"""|package net.kurobako.gemstone.isa.spirv
          |
          |import net.kurobako.gemstone.collection.*
          |
          |${GeneratedHeader.annotation()}object VulkanRuleTable {
          |${chunks.zipWithIndex.map((chunk, index) =>
           s"  private def chunk$index: Vec[VulkanCheck.VulkanRule] = Vec(\n" +
             chunk.map(row => s"    $row").mkString(",\n") + "\n  )"
         ).mkString("\n\n")}
          |
          |  val rules: Vec[VulkanCheck.VulkanRule] = ${chunks.indices.map(index => s"chunk$index").mkString(" ++ ")}
          |}
          |""".stripMargin
  }

  private def renderVulkanPredicate(predicate: VulkanRules.Predicate): String = {
    import VulkanRules.Predicate as P
    predicate match {
      case P.AddressingModelAllowed(values) =>
        s"VulkanPredicate.AddressingModelAllowed(${longs(values, "AddressingModel")})"
      case P.EntryPointCallGraphAcyclic => "VulkanPredicate.EntryPointCallGraphAcyclic"
      case P.ScopeLimited(role, values) =>
        s"VulkanPredicate.ScopeLimited(VulkanFacts.ScopeRole.$role, ${longs(values, "Scope")})"
      case P.ScopeWorkgroupModels(role, models) =>
        s"VulkanPredicate.ScopeWorkgroupModels(VulkanFacts.ScopeRole.$role, ${longs(models, "ExecutionModel")})"
      case P.MemoryScopeInvocationRelaxed          => "VulkanPredicate.MemoryScopeInvocationRelaxed"
      case P.SubgroupVoteMemoryScope               => "VulkanPredicate.SubgroupVoteMemoryScope"
      case P.BarrierExecutionScopeSubgroup(models) =>
        s"VulkanPredicate.BarrierExecutionScopeSubgroup(${longs(models, "ExecutionModel")})"
      case P.ComputeLocalSizeRequired                        => "VulkanPredicate.ComputeLocalSizeRequired"
      case P.StaticPushConstantUnique                        => "VulkanPredicate.StaticPushConstantUnique"
      case P.MemoryOrderAtMostOne                            => "VulkanPredicate.MemoryOrderAtMostOne"
      case P.NoSequentiallyConsistent                        => "VulkanPredicate.NoSequentiallyConsistent"
      case P.AtomicStoreNoAcquire                            => "VulkanPredicate.AtomicStoreNoAcquire"
      case P.AtomicLoadNoRelease                             => "VulkanPredicate.AtomicLoadNoRelease"
      case P.MemoryBarrierNotRelaxed                         => "VulkanPredicate.MemoryBarrierNotRelaxed"
      case P.OrderRequiresStorageBits                        => "VulkanPredicate.OrderRequiresStorageBits"
      case P.StorageBitsRequireOrder                         => "VulkanPredicate.StorageBitsRequireOrder"
      case P.MakeAvailableRelease                            => "VulkanPredicate.MakeAvailableRelease"
      case P.MakeVisibleAcquire                              => "VulkanPredicate.MakeVisibleAcquire"
      case P.BarrierNoVolatile                               => "VulkanPredicate.BarrierNoVolatile"
      case P.CompareExchangeUnequalNoRelease                 => "VulkanPredicate.CompareExchangeUnequalNoRelease"
      case P.CompareExchangeUnequalStronger                  => "VulkanPredicate.CompareExchangeUnequalStronger"
      case P.CompareExchangeUnequalStorage                   => "VulkanPredicate.CompareExchangeUnequalStorage"
      case P.CompareExchangeUnequalMakeVisible               => "VulkanPredicate.CompareExchangeUnequalMakeVisible"
      case P.CompareExchangeUnequalVolatile                  => "VulkanPredicate.CompareExchangeUnequalVolatile"
      case P.StorageBlockStruct(storageClasses, decorations) =>
        s"VulkanPredicate.StorageBlockStruct(${longs(storageClasses, "StorageClass")}, ${longs(decorations, "Decoration")})"
      case P.DescriptorDecorated(storageClasses) =>
        s"VulkanPredicate.DescriptorDecorated(${longs(storageClasses, "StorageClass")})"
      case P.InputAttachmentStorageClass       => "VulkanPredicate.InputAttachmentStorageClass"
      case P.DescriptorStorageCorrespondence   => "VulkanPredicate.DescriptorStorageCorrespondence"
      case P.BoolInterfaceBuiltIn              => "VulkanPredicate.BoolInterfaceBuiltIn"
      case P.UntypedVariableDataType           => "VulkanPredicate.UntypedVariableDataType"
      case P.UntypedUniformConstantHeap        => "VulkanPredicate.UntypedUniformConstantHeap"
      case P.FloatEncodingInterface(encodings) =>
        s"VulkanPredicate.FloatEncodingInterface(${longs(encodings, "FPEncoding")})"
      case P.LoadDescriptorDecorated(resultClass) =>
        s"VulkanPredicate.LoadDescriptorDecorated(${Emission.literal(resultClass)})"
      case P.UntypedPointerStorage(values) =>
        s"VulkanPredicate.UntypedPointerStorage(${longs(values, "StorageClass")})"
      case P.StoreOpaqueObject            => "VulkanPredicate.StoreOpaqueObject"
      case P.StoreUniformBlock            => "VulkanPredicate.StoreUniformBlock"
      case P.RuntimeArrayInstantiation    => "VulkanPredicate.RuntimeArrayInstantiation"
      case P.ArrayLengthUniformBlock      => "VulkanPredicate.ArrayLengthUniformBlock"
      case P.StructOpaque                 => "VulkanPredicate.StructOpaque"
      case P.AtomicPointerStorage(values) =>
        s"VulkanPredicate.AtomicPointerStorage(${longs(values, "StorageClass")})"
      case P.PtrAccessChainStorage(values) =>
        s"VulkanPredicate.PtrAccessChainStorage(${longs(values, "StorageClass")})"
      case P.PtrAccessChainCapability(storageClass, capabilities) =>
        s"VulkanPredicate.PtrAccessChainCapability(StorageClass.$storageClass.toLong, ${longs(capabilities, "Capability")})"
      case P.ImageSampledType                     => "VulkanPredicate.ImageSampledType"
      case P.SampledImageSampled                  => "VulkanPredicate.SampledImageSampled"
      case P.ImageFormatMatch                     => "VulkanPredicate.ImageFormatMatch"
      case P.TexelPointerAtomicFormat(untyped)    => s"VulkanPredicate.TexelPointerAtomicFormat(untyped = $untyped)"
      case P.ImageQuerySampled                    => "VulkanPredicate.ImageQuerySampled"
      case P.SubpassDataShape                     => "VulkanPredicate.SubpassDataShape"
      case P.SubpassDataCoordinates               => "VulkanPredicate.SubpassDataCoordinates"
      case P.ImageOffsetSampled                   => "VulkanPredicate.ImageOffsetSampled"
      case P.ImageGatherComponentConstant         => "VulkanPredicate.ImageGatherComponentConstant"
      case P.ImageDrefNot3D                       => "VulkanPredicate.ImageDrefNot3D"
      case P.ImageReadResultVector                => "VulkanPredicate.ImageReadResultVector"
      case P.LocationRequiredNonStruct            => "VulkanPredicate.LocationRequiredNonStruct"
      case P.LocationRequiredStruct               => "VulkanPredicate.LocationRequiredStruct"
      case P.MemberLocationForbidden              => "VulkanPredicate.MemberLocationForbidden"
      case P.MemberLocationRequired               => "VulkanPredicate.MemberLocationRequired"
      case P.PerVertexInput                       => "VulkanPredicate.PerVertexInput"
      case P.PerVertexFragmentArray               => "VulkanPredicate.PerVertexFragmentArray"
      case P.ComponentTypeAllowed                 => "VulkanPredicate.ComponentTypeAllowed"
      case P.ComponentFits(doubled)               => s"VulkanPredicate.ComponentFits(doubled = $doubled)"
      case P.ComponentValue64                     => "VulkanPredicate.ComponentValue64"
      case P.ComponentVector64                    => "VulkanPredicate.ComponentVector64"
      case P.ComponentArrayOfArrays(storageClass) =>
        s"VulkanPredicate.ComponentArrayOfArrays(StorageClass.$storageClass.toLong)"
      case P.InterfaceSlotOverlap(storageClass, models, sameIndex) =>
        s"VulkanPredicate.InterfaceSlotOverlap(StorageClass.$storageClass.toLong, ${longs(models, "ExecutionModel")}, sameIndex = $sameIndex)"
      case P.InputInterpolationConflict            => "VulkanPredicate.InputInterpolationConflict"
      case P.GroupBallotBitCountOperation          => "VulkanPredicate.GroupBallotBitCountOperation"
      case P.SpecializationConstantVariable(sized) =>
        s"VulkanPredicate.SpecializationConstantVariable(${Emission.literal(sized)})"
      case P.DynamicIndexing(kind, capability) =>
        s"VulkanPredicate.DynamicIndexing(${Emission.literal(kind)}, Capability.$capability.toLong)"
      case P.OffsetAligned(width)          => s"VulkanPredicate.OffsetAligned(${width}L)"
      case P.OffsetBaseTypes               => "VulkanPredicate.OffsetBaseTypes"
      case P.OffsetBlockSize               => "VulkanPredicate.OffsetBlockSize"
      case P.OffsetFirstMember             => "VulkanPredicate.OffsetFirstMember"
      case P.XfbBufferStride               => "VulkanPredicate.XfbBufferStride"
      case P.XfbBufferStream               => "VulkanPredicate.XfbBufferStream"
      case P.XfbBufferOverlap              => "VulkanPredicate.XfbBufferOverlap"
      case P.XfbBufferMemberConsistent     => "VulkanPredicate.XfbBufferMemberConsistent"
      case P.XfbCapture                    => "VulkanPredicate.XfbCapture"
      case P.BuiltInAllowed(values)        => s"VulkanPredicate.BuiltInAllowed(${longs(values, "BuiltIn")})"
      case P.ExplicitLayout                => "VulkanPredicate.ExplicitLayout"
      case P.FPRoundingModeAllowed(values) =>
        s"VulkanPredicate.FPRoundingModeAllowed(${longs(values, "FPRoundingMode")})"
      case P.InvariantStorage            => "VulkanPredicate.InvariantStorage"
      case P.EntryPointSignature         => "VulkanPredicate.EntryPointSignature"
      case P.StorageClassAllowed(values) =>
        s"VulkanPredicate.StorageClassAllowed(${longs(values, "StorageClass")})"
      case P.StorageClassForbiddenIn(models, values) =>
        s"VulkanPredicate.StorageClassForbiddenIn(${longs(models, "ExecutionModel")}, ${longs(values, "StorageClass")})"
      case P.StorageClassOnlyIn(models, values) =>
        s"VulkanPredicate.StorageClassOnlyIn(${longs(models, "ExecutionModel")}, ${longs(values, "StorageClass")})"
      case P.OriginLowerLeft                => "VulkanPredicate.OriginLowerLeft"
      case P.ExecutionModeForbidden(values) =>
        s"VulkanPredicate.ExecutionModeForbidden(${longs(values, "ExecutionMode")})"
      case P.InitializerStorageClass(values) =>
        s"VulkanPredicate.InitializerStorageClass(${longs(values, "StorageClass")})"
      case P.WorkgroupInitializerNull               => "VulkanPredicate.WorkgroupInitializerNull"
      case P.UniformConstantType                    => "VulkanPredicate.UniformConstantType"
      case P.StructVariable(storageClasses, arrays) =>
        s"VulkanPredicate.StructVariable(${longs(storageClasses, "StorageClass")}, arrays = $arrays)"
      case P.ImageSampled        => "VulkanPredicate.ImageSampled"
      case P.ImageDimNot(values) =>
        s"VulkanPredicate.ImageDimNot(${longs(values, "Dim")})"
      case P.DecorationForbidden(values) =>
        s"VulkanPredicate.DecorationForbidden(${longs(values, "Decoration")})"
      case P.DecorationStorageClass(decorations, storageClasses) =>
        s"VulkanPredicate.DecorationStorageClass(${longs(decorations, "Decoration")}, ${longs(storageClasses, "StorageClass")})"
      case P.DecorationStageForbidden(decorations, model, storageClass) =>
        s"VulkanPredicate.DecorationStageForbidden(${longs(decorations, "Decoration")}, ExecutionModel.$model.toLong, StorageClass.$storageClass.toLong)"
      case P.FragmentIntegerInputFlat             => "VulkanPredicate.FragmentIntegerInputFlat"
      case P.LocationNotBuiltIn                   => "VulkanPredicate.LocationNotBuiltIn"
      case P.ComponentAtMost(limit)               => s"VulkanPredicate.ComponentAtMost(${limit}L)"
      case P.PushConstantInterfaceUnique          => "VulkanPredicate.PushConstantInterfaceUnique"
      case P.BuiltInInterfaceUnique(storageClass) =>
        s"VulkanPredicate.BuiltInInterfaceUnique(StorageClass.$storageClass.toLong)"
      case P.ComputeWorkGroupDimensionLimit(dimension, limit) =>
        s"VulkanPredicate.ComputeWorkGroupDimensionLimit($dimension, ${Emission.literal(limit)})"
      case P.ComputeWorkGroupInvocationsLimit => "VulkanPredicate.ComputeWorkGroupInvocationsLimit"
      case P.ComputeSharedMemoryLimit         => "VulkanPredicate.ComputeSharedMemoryLimit"
      case P.LocalSizeIdMaintenance4          => "VulkanPredicate.LocalSizeIdMaintenance4"
      case P.StorageWidth(storageClasses, width, feature, exception, untypedEscape, block) =>
        s"VulkanPredicate.StorageWidth(${longs(storageClasses, "StorageClass")}, ${width}L, ${Emission.literal(feature)}, ${Emission.literal(exception)}, untypedEscape = $untypedEscape, block = $block)"
      case P.GroupSubgroupExtendedTypes           => "VulkanPredicate.GroupSubgroupExtendedTypes"
      case P.AtomicWidth(storageClasses, feature) =>
        s"VulkanPredicate.AtomicWidth(${longs(storageClasses, "StorageClass")}, ${Emission.literal(feature)})"
      case P.MemoryScopeFeature(scope, enabled, disabled) =>
        s"VulkanPredicate.MemoryScopeFeature(Scope.$scope.toLong, ${Emission.literal(enabled)}, ${Emission.literal(disabled)})"
      case P.ReadClockScopeFeature(scope, feature) =>
        s"VulkanPredicate.ReadClockScopeFeature(Scope.$scope.toLong, ${Emission.literal(feature)})"
      case P.StorageImageFormatDecorated(write) =>
        s"VulkanPredicate.StorageImageFormatDecorated(write = $write)"
      case P.SubpassDataInputAttachmentIndex        => "VulkanPredicate.SubpassDataInputAttachmentIndex"
      case P.SubgroupSupportedStage                 => "VulkanPredicate.SubgroupSupportedStage"
      case P.LocalSizeMultiple(mode, axes, divisor) =>
        s"VulkanPredicate.LocalSizeMultiple(ExecutionMode.$mode.toLong, Vec(${axes.map(axis => s"${axis}L").mkString(", ")}), ${divisor}L)"
      case P.InstructionScopeLimited(opcode, values) =>
        s"VulkanPredicate.InstructionScopeLimited(${Emission.literal(opcode)}, ${longs(values, "Scope")})"
      case P.CooperativeMatrixPointerStorage(values) =>
        s"VulkanPredicate.CooperativeMatrixPointerStorage(${longs(values, "StorageClass")})"
      case P.ExecutionModeRequiresFeature(modes, feature) =>
        s"VulkanPredicate.ExecutionModeRequiresFeature(${longs(modes, "ExecutionMode")}, ${Emission.literal(feature)})"
      case P.RotateClusterSize(feature) =>
        s"VulkanPredicate.RotateClusterSize(${Emission.literal(feature)})"
      case P.InitializerRequiresFeature(storageClass, feature) =>
        s"VulkanPredicate.InitializerRequiresFeature(StorageClass.$storageClass.toLong, ${Emission.literal(feature)})"
      case P.ImageOffsetOperand(feature) =>
        s"VulkanPredicate.ImageOffsetOperand(${Emission.literal(feature)})"
      case P.StorageWidthForbidden(storageClasses, widths) =>
        s"VulkanPredicate.StorageWidthForbidden(${longs(storageClasses, "StorageClass")}, Vec(${widths.map(width =>
            s"${width}L"
          ).mkString(", ")}))"
      case P.VectorComponentCount(feature, limit) =>
        s"VulkanPredicate.VectorComponentCount(${Emission.literal(feature)}, ${limit}L)"
      case P.UniformRuntimeArrayLastMember(feature) =>
        s"VulkanPredicate.UniformRuntimeArrayLastMember(${Emission.literal(feature)})"
      case P.BitOperationBaseWidth(feature) =>
        s"VulkanPredicate.BitOperationBaseWidth(${Emission.literal(feature)})"
      case P.CapabilityStageOnly(capability, models) =>
        s"VulkanPredicate.CapabilityStageOnly(Capability.$capability.toLong, ${longs(models, "ExecutionModel")})"
      case P.ExecutionModeStageOnly(mode, models) =>
        s"VulkanPredicate.ExecutionModeStageOnly(ExecutionMode.$mode.toLong, ${longs(models, "ExecutionModel")})"
      case P.ExecutionModeRequiresCapability(mode, capability) =>
        s"VulkanPredicate.ExecutionModeRequiresCapability(ExecutionMode.$mode.toLong, Capability.$capability.toLong)"
      case P.ExecutionModeExcludesModes(mode, excluded) =>
        s"VulkanPredicate.ExecutionModeExcludesModes(ExecutionMode.$mode.toLong, ${longs(excluded, "ExecutionMode")})"
      case P.StorageClassRequiresCapability(storageClass, capability) =>
        s"VulkanPredicate.StorageClassRequiresCapability(StorageClass.$storageClass.toLong, Capability.$capability.toLong)"
      case P.StorageClassImageDim(storageClass, dim) =>
        s"VulkanPredicate.StorageClassImageDim(StorageClass.$storageClass.toLong, Dim.$dim.toLong)"
      case P.StorageClassImageSampled(storageClass, sampled) =>
        s"VulkanPredicate.StorageClassImageSampled(StorageClass.$storageClass.toLong, Vec(${sampled.map(value =>
            s"${value}L"
          ).mkString(", ")}))"
      case P.StorageClassDecorations(storageClass, required, forbidden) =>
        s"VulkanPredicate.StorageClassDecorations(StorageClass.$storageClass.toLong, ${longs(required, "Decoration")}, ${longs(forbidden, "Decoration")})"
      case P.ImageQueryNotConsumed(storageClass) =>
        s"VulkanPredicate.ImageQueryNotConsumed(StorageClass.$storageClass.toLong)"
      case P.ViewportRelativeDecoration(models) =>
        s"VulkanPredicate.ViewportRelativeDecoration(${longs(models, "ExecutionModel")})"
      case P.ViewportRelativeCompanion(companions) =>
        s"VulkanPredicate.ViewportRelativeCompanion(${longs(companions, "BuiltIn")})"
      case P.InterfaceNoPointerStorage(storageClasses, pointerStorage) =>
        s"VulkanPredicate.InterfaceNoPointerStorage(${longs(storageClasses, "StorageClass")}, ${longs(pointerStorage, "StorageClass")})"
      case P.ForwardPointerStorage(values) =>
        s"VulkanPredicate.ForwardPointerStorage(${longs(values, "StorageClass")})"
      case P.PointerConversionWidth(width) =>
        s"VulkanPredicate.PointerConversionWidth(${width}L)"
      case P.SubpassDataArrayInputAttachmentIndex => "VulkanPredicate.SubpassDataArrayInputAttachmentIndex"
      case P.GroupBroadcastIndexConstant(opcode)  =>
        s"VulkanPredicate.GroupBroadcastIndexConstant(${Emission.literal(opcode)})"
      case P.CopyMemorySizeMultiple            => "VulkanPredicate.CopyMemorySizeMultiple"
      case P.ImageOffsetLimit(gather, minimum) =>
        s"VulkanPredicate.ImageOffsetLimit(gather = $gather, minimum = $minimum)"
      case P.LocationLimit                       => "VulkanPredicate.LocationLimit"
      case P.ImageWriteTexelComponents           => "VulkanPredicate.ImageWriteTexelComponents"
      case P.LongVectorPointerStorage            => "VulkanPredicate.LongVectorPointerStorage"
      case P.StorageNonWritable(feature, models) =>
        s"VulkanPredicate.StorageNonWritable(${Emission.literal(feature)}, ${longs(models, "ExecutionModel")})"
      case P.InterfaceInputDeclared   => "VulkanPredicate.InterfaceInputDeclared"
      case P.InterfaceComponentType   => "VulkanPredicate.InterfaceComponentType"
      case P.InterfaceDecorationMatch => "VulkanPredicate.InterfaceDecorationMatch"
      case P.InterfaceVectorWidening  => "VulkanPredicate.InterfaceVectorWidening"
    }
  }

  private def longs(values: Vector[String], prefix: String): String =
    s"Vec(${values.map(value => s"$prefix.$value.toLong").mkString(", ")})"

  /** The row `RuleTable` holds for `rule`. */
  private def renderOperandRule(
      entry: Entry,
      rule: SPIRVRules.Rule,
      enumerants: Map[String, Long]
  ): String = {
    val index   = operandIndex(entry, rule.operand)
    val operand = entry.operands(index)
    val prior   = entry.operands.take(index)
    require(
      prior.forall(_.quantifier.forall(_.raw != "*")),
      s"${rule.opcode} ${rule.operand} follows a repeated operand"
    )
    val quantifier = operand.quantifier match {
      case Some(value) if value.raw == "*" => "Repeated"
      case Some(_)                         => "Optional"
      case None                            => "One"
    }
    val id      = if (rule.name.nonEmpty) rule.name else ruleId(rule.opcode, rule.operand, rule.detail)
    val display = rule.operand.takeWhile(_ != '#')
    renderRule(
      id,
      s"Rule.Target.Operand(${Emission.literal(rule.opcode)}, $index, ${Emission.literal(display)}, " +
        s"OperandQuantifier.$quantifier)",
      renderPredicate(rule.predicate, Some(OperandPositions(index, name => operandIndex(entry, name))), enumerants),
      rule.citation.text,
      rule.environments
    )
  }

  private def operandIndex(entry: Entry, name: String): Int = {
    val hash       = name.indexOf('#')
    val base       = if (hash < 0) name else name.take(hash)
    val occurrence = if (hash < 0) 0 else name.drop(hash + 1).toInt
    val positions  = entry.operands.zipWithIndex.collect {
      case (operand, index) if operand.name.fold(operand.kind.raw)(_.raw.replace("~", "")) == base => index
    }
    if (hash >= 0) {
      require(positions.size > occurrence, s"${entry.name} has ${positions.size} operands named $base")
      positions(occurrence)
    } else {
      require(positions.size == 1, s"${entry.name} has ${positions.size} operands named $name")
      positions.head
    }
  }

  private def checkCitations(documents: Map[SPIRVRules.Document, SPIRVSpecification.DocumentText]): Unit = {
    val kindRules    = SPIRVRules.kinds.map((id, _, _, citation) => id -> citation)
    val operandRules =
      (SPIRVRules.families ++ SPIRVRulesL2CompositeMemory.families ++ SPIRVRulesL5OpenCL.families).flatMap(_._2).map {
        rule =>
          (if (rule.name.nonEmpty) rule.name else ruleId(rule.opcode, rule.operand, rule.detail)) -> rule.citation
      }
    val extendedRules = SPIRVRules.extended.flatMap(_._2).map(rule => extendedRuleId(rule) -> rule.citation)
    val errors        = SPIRVSpecification.verify(kindRules ++ operandRules ++ extendedRules, documents)
    require(errors.isEmpty, errors.mkString("the specification does not hold these quotes:\n", "\n", ""))
  }

  private def checkStorageClasses(grammar: Grammar): Unit =
    grammar.kinds.toVector.find(_.kind.raw == "StorageClass").foreach { kind =>
      val names    = kind.enumerants.map(_.name.raw).toSet
      val families = SPIRVRules.families ++ SPIRVRulesL2CompositeMemory.families
      families.flatMap(_._2).flatMap(rule => storageClasses(rule.predicate)).foreach { name =>
        if (!names(name)) throw IllegalArgumentException(s"StorageClass.$name is not in the grammar")
      }
    }

  private[codegen] def storageClasses(predicate: SPIRVRules.Predicate): Vector[String] = predicate match {
    case SPIRVRules.Predicate.All(predicates)             => predicates.flatMap(storageClasses)
    case SPIRVRules.Predicate.AnyOf(predicates)           => predicates.flatMap(storageClasses)
    case SPIRVRules.Predicate.PointerStorageClass(values) => values
    case SPIRVRules.Predicate.StorageClassIs(values)      => values
    case SPIRVRules.Predicate.Relation(SPIRVRules.TypeRelation.StorageClassIn(names)) => names
    case SPIRVRules.Predicate.Pointer(storageClasses, _)                              => storageClasses
    case SPIRVRules.Predicate.MaskedPointerStorageClass(_, _, values)                 => values
    case _                                                                            => Vector.empty
  }

  private def ruleId(opcode: String, operand: String, detail: String): String = {
    val suffix =
      if (detail.isEmpty) ""
      else if (detail.startsWith(".")) detail
      else s".$detail"
    s"$opcode.${operand.filterNot(_.isWhitespace)}$suffix"
  }

  private def renderRule(
      id: String,
      target: String,
      predicate: String,
      source: String,
      environments: Vector[String] = Vector.empty
  ): String = {
    val scope =
      if (environments.isEmpty) "Environments.All"
      else environments.map(name => s"Validation.Environment.$name").mkString("Environments.of(", ", ", ")")
    s"Rule(${Emission.literal(id)}, $target, $predicate, $scope, ${Emission.literal(source)})"
  }

  private def renderTypeClass(value: SPIRVRules.TypeClass): String = value match {
    case SPIRVRules.TypeClass.OneOf(classes) =>
      s"TypeClass.OneOf(${Emission.collection("Vec", classes.map(renderTypeClass))})"
    case SPIRVRules.TypeClass.VectorOf(component)     => s"TypeClass.VectorOf(${renderTypeClass(component)})"
    case SPIRVRules.TypeClass.MatrixOf(column)        => s"TypeClass.MatrixOf(${renderTypeClass(column)})"
    case SPIRVRules.TypeClass.StructOf(count, member) => s"TypeClass.StructOf(${count}L, ${renderTypeClass(member)})"
    case SPIRVRules.TypeClass.Opaque(opcode)          => s"""TypeClass.Opaque("$opcode")"""
    case other                                        => s"TypeClass.$other"
  }

  private def renderTypeCheck(check: SPIRVRules.TypeCheck): String = check match {
    case SPIRVRules.TypeCheck.TypeOf(classes) =>
      s"TypeCheck.TypeOf(${Emission.collection("Vec", classes.map(renderTypeClass))})"
    case SPIRVRules.TypeCheck.Shape(classes, components, widths) =>
      s"TypeCheck.Shape(${Emission.collection("Vec", classes.map(renderTypeClass))}, " +
        s"${Emission.collection("Vec", components.map(value => s"${value}L"))}, " +
        s"${Emission.collection("Vec", widths.map(value => s"${value}L"))})"
    case SPIRVRules.TypeCheck.Constant                                    => "TypeCheck.Constant"
    case SPIRVRules.TypeCheck.Scope                                       => "TypeCheck.Scope"
    case SPIRVRules.TypeCheck.ArrayOf(classes, components, count, widths) =>
      s"TypeCheck.ArrayOf(${Emission.collection("Vec", classes.map(renderTypeClass))}, " +
        s"${components}L, ${count}L, ${Emission.collection("Vec", widths.map(value => s"${value}L"))})"
    case SPIRVRules.TypeCheck.Declares(opcodes) =>
      s"TypeCheck.Declares(${Emission.collection("Vec", opcodes.map(Emission.literal))})"
    case SPIRVRules.TypeCheck.AnyOf(checks) =>
      s"TypeCheck.AnyOf(${Emission.collection("Vec", checks.map(renderTypeCheck))})"
  }

  private case class OperandPositions(current: Int, indexOf: String => Int)

  private def renderTypeRef(ref: SPIRVRules.TypeRef, operands: Option[OperandPositions]): String = {
    def position(name: String): Int =
      operands.fold(throw IllegalArgumentException(s"operand $name outside an operand rule"))(_.indexOf(name))
    def target: Int = operands.fold(throw IllegalArgumentException("Target outside an operand rule"))(_.current)
    ref match {
      case SPIRVRules.TypeRef.Result                    => "TypeRef.Result"
      case SPIRVRules.TypeRef.ResultComponent           => "TypeRef.ResultComponent"
      case SPIRVRules.TypeRef.ResultScalar              => "TypeRef.ResultScalar"
      case SPIRVRules.TypeRef.ResultStructMember(index) => s"TypeRef.ResultStructMember($index)"
      case SPIRVRules.TypeRef.ResultPointee             => "TypeRef.ResultPointee"
      case SPIRVRules.TypeRef.Target                    => s"TypeRef.Operand($target)"
      case SPIRVRules.TypeRef.TargetComponent           => s"TypeRef.OperandComponent($target)"
      case SPIRVRules.TypeRef.TargetScalar              => s"TypeRef.OperandScalar($target)"
      case SPIRVRules.TypeRef.TargetPointee             => s"TypeRef.OperandPointee($target)"
      case SPIRVRules.TypeRef.Operand(name)             => s"TypeRef.Operand(${position(name)})"
      case SPIRVRules.TypeRef.OperandComponent(name)    => s"TypeRef.OperandComponent(${position(name)})"
      case SPIRVRules.TypeRef.OperandScalar(name)       => s"TypeRef.OperandScalar(${position(name)})"
      case SPIRVRules.TypeRef.OperandPointee(name)      => s"TypeRef.OperandPointee(${position(name)})"
    }
  }

  private def renderPredicate(
      predicate: SPIRVRules.Predicate,
      operands: Option[OperandPositions],
      enumerants: Map[String, Long]
  ): String =
    predicate match {
      case SPIRVRules.Predicate.IsType            => "Predicate.IsType"
      case SPIRVRules.Predicate.Declares(opcodes) =>
        s"Predicate.Declares(${Emission.collection("Vec", opcodes.map(Emission.literal))})"
      case SPIRVRules.Predicate.ValueOf(classes) =>
        s"Predicate.ValueOf(${Emission.collection("Vec", classes.map(renderTypeClass))})"
      case SPIRVRules.Predicate.TypeOf(classes) =>
        s"Predicate.TypeOf(${Emission.collection("Vec", classes.map(renderTypeClass))})"
      case SPIRVRules.Predicate.Scope           => "Predicate.Scope"
      case SPIRVRules.Predicate.MemorySemantics => "Predicate.MemorySemantics"
      case SPIRVRules.Predicate.SizeT           => "Predicate.SizeT"
      case SPIRVRules.Predicate.ScalarComponent => "Predicate.ScalarComponent"
      case SPIRVRules.Predicate.WholeBytes      => "Predicate.WholeBytes"
      case SPIRVRules.Predicate.OneOf(values)   =>
        s"Predicate.OneOf(${Emission.collection("Vec", values.map(value => s"${value}L"))})"
      case SPIRVRules.Predicate.All(predicates) =>
        s"Predicate.All(${Emission.collection("Vec", predicates.map(renderPredicate(_, operands, enumerants)))})"
      case SPIRVRules.Predicate.AnyOf(predicates) =>
        s"Predicate.AnyOf(${Emission.collection("Vec", predicates.map(renderPredicate(_, operands, enumerants)))})"
      case SPIRVRules.Predicate.HasCapability(name) =>
        s"Predicate.HasCapability(Capability.$name.toLong)"
      case SPIRVRules.Predicate.HasExtension(name) =>
        s"""Predicate.HasExtension("$name")"""
      case SPIRVRules.Predicate.Relates(left, right, aspect, equal) =>
        s"Predicate.Relates(${renderTypeRef(left, operands)}, ${renderTypeRef(right, operands)}, " +
          s"TypeAspect.$aspect, $equal)"
      case SPIRVRules.Predicate.AtLeast(left, right, aspect) =>
        s"Predicate.AtLeast(${renderTypeRef(left, operands)}, ${renderTypeRef(right, operands)}, TypeAspect.$aspect)"
      case SPIRVRules.Predicate.AtLeastValue(left, aspect, value) =>
        s"Predicate.AtLeastValue(${renderTypeRef(left, operands)}, TypeAspect.$aspect, ${value}L)"
      case SPIRVRules.Predicate.PointerStorageClassMatches(operand) =>
        s"Predicate.PointerStorageClassMatches(${operands.fold(throw IllegalArgumentException("Operand reference outside an operand rule"))(_.indexOf(operand))})"
      case SPIRVRules.Predicate.IntegerSignedness(values) =>
        s"Predicate.IntegerSignedness(${Emission.collection("Vec", values.map(value => s"${value}L"))})"
      case SPIRVRules.Predicate.ComponentWidth(values) =>
        s"Predicate.ComponentWidth(${Emission.collection("Vec", values.map(value => s"${value}L"))})"
      case SPIRVRules.Predicate.PointerStorageClass(values) =>
        s"Predicate.PointerStorageClass(${Emission.collection("Vec", values.map(value => s"StorageClass.$value"))})"
      case SPIRVRules.Predicate.StorageClassIs(values) =>
        s"Predicate.StorageClassIs(${Emission.collection("Vec", values.map(value => s"StorageClass.$value"))})"
      case SPIRVRules.Predicate.NotOneOf(values) =>
        s"Predicate.NotOneOf(${Emission.collection("Vec", values.map(value => s"${value}L"))})"
      case SPIRVRules.Predicate.EnumerantNot(kind, names) =>
        s"Predicate.NotOneOf(${Emission.collection("Vec", names.map(name => s"$kind.$name.toLong"))})"
      case SPIRVRules.Predicate.EnumerantParameters(ids) =>
        s"Predicate.EnumerantParameters(ids = $ids)"
      case SPIRVRules.Predicate.EnumerantParameterKinds(kinds, nonEmpty) =>
        s"Predicate.EnumerantParameterKinds(${Emission.collection("Vec", kinds.map(Emission.literal))}, nonEmpty = $nonEmpty)"
      case SPIRVRules.Predicate.Relation(relation)            => s"Predicate.Relation(${renderRelation(relation)})"
      case SPIRVRules.Predicate.Walk(walk)                    => s"Predicate.Walk(${renderWalk(walk)})"
      case SPIRVRules.Predicate.FixedSize                     => "Predicate.FixedSize"
      case SPIRVRules.Predicate.PointeeFixedSize              => "Predicate.PointeeFixedSize"
      case SPIRVRules.Predicate.ComponentRange(first, second) => s"Predicate.ComponentRange($first, $second)"
      case SPIRVRules.Predicate.ComponentCount(resultType, componentsFrom) =>
        s"Predicate.ComponentCount($resultType, $componentsFrom)"
      case SPIRVRules.Predicate.ComponentCountEquals(literal, reference) =>
        s"Predicate.ComponentCountEquals(${operands.fold(throw IllegalArgumentException("Operand reference outside an operand rule"))(_.indexOf(literal))}, ${renderTypeRef(reference, operands)})"
      case SPIRVRules.Predicate.CopySize                       => "Predicate.CopySize"
      case SPIRVRules.Predicate.IntegerType(width, signedness) =>
        s"Predicate.IntegerType(${width}L, ${signedness}L)"
      case SPIRVRules.Predicate.SameAsResult                                   => "Predicate.SameAsResult"
      case SPIRVRules.Predicate.SameShapeAsResult                              => "Predicate.SameShapeAsResult"
      case SPIRVRules.Predicate.Shape(classes, components, widths, signedness) =>
        s"Predicate.Shape(${Emission.collection("Vec", classes.map(renderTypeClass))}, " +
          s"${Emission.collection("Vec", components.map(value => s"${value}L"))}, " +
          s"${Emission.collection("Vec", widths.map(value => s"${value}L"))}, ${signedness}L)"
      case SPIRVRules.Predicate.TypeShape(reference, classes, components, widths, signedness) =>
        s"Predicate.TypeShape(${renderTypeRef(reference, operands)}, " +
          s"${Emission.collection("Vec", classes.map(renderTypeClass))}, " +
          s"${Emission.collection("Vec", components.map(value => s"${value}L"))}, " +
          s"${Emission.collection("Vec", widths.map(value => s"${value}L"))}, ${signedness}L)"
      case SPIRVRules.Predicate.ArrayOf(classes, widths) =>
        s"Predicate.ArrayOf(${Emission.collection("Vec", classes.map(renderTypeClass))}, " +
          s"${Emission.collection("Vec", widths.map(value => s"${value}L"))})"
      case SPIRVRules.Predicate.CooperativeMatrixArrayLength(matrix, extracting) =>
        s"Predicate.CooperativeMatrixArrayLength(${renderTypeRef(matrix, operands)}, $extracting)"
      case SPIRVRules.Predicate.Image(sampledImage, dims, sampled, ms, arrayed, pointer) =>
        val resolved = dims.map(name =>
          enumerants.getOrElse(name, throw IllegalArgumentException(s"Dim has no enumerant $name"))
        )
        s"Predicate.Image($sampledImage, ${Emission.collection("Vec", resolved.map(value => s"${value}L"))}, " +
          s"${Emission.collection("Vec", sampled.map(value => s"${value}L"))}, " +
          s"${Emission.collection("Vec", ms.map(value => s"${value}L"))}, " +
          s"${Emission.collection("Vec", arrayed.map(value => s"${value}L"))}, $pointer)"
      case SPIRVRules.Predicate.ImageCoordinate(imageIndex, integer, extra) =>
        s"Predicate.ImageCoordinate(imageIndex = $imageIndex, integer = $integer, extra = $extra)"
      case SPIRVRules.Predicate.ImageCoordinateAtLeast(imageIndex, extra) =>
        s"Predicate.ImageCoordinateAtLeast(imageIndex = $imageIndex, extra = $extra)"
      case SPIRVRules.Predicate.ImageFormat(values) =>
        s"Predicate.ImageFormat(${Emission.collection("Vec", values.map(value => s"${value}L"))})"
      case SPIRVRules.Predicate.ResultComponentsOfImage(imageIndex) =>
        s"Predicate.ResultComponentsOfImage($imageIndex)"
      case SPIRVRules.Predicate.MaskParameter(bit, parameter, checks) =>
        val mask = if (bit.contains('.')) bit else s"ImageOperands.$bit"
        s"Predicate.MaskParameter($mask, $parameter, " +
          s"${Emission.collection("Vec", checks.map(renderTypeCheck))})"
      case SPIRVRules.Predicate.ResultMember(index, checks) =>
        s"Predicate.ResultMember($index, ${Emission.collection("Vec", checks.map(renderTypeCheck))})"
      case SPIRVRules.Predicate.ComponentOfImage(valueIndex, imageIndex) =>
        s"Predicate.ComponentOfImage(valueIndex = $valueIndex, imageIndex = $imageIndex)"
      case SPIRVRules.Predicate.ImageOfResult(imageIndex)                    => s"Predicate.ImageOfResult($imageIndex)"
      case SPIRVRules.Predicate.ImageTypeMatches(imageIndex, depthMayDiffer) =>
        s"Predicate.ImageTypeMatches(imageIndex = $imageIndex, depthMayDiffer = $depthMayDiffer)"
      case SPIRVRules.Predicate.Pointer(storageClasses, pointeeClasses) =>
        val storage = storageClasses.map(name =>
          enumerants.getOrElse(name, throw IllegalArgumentException(s"StorageClass has no enumerant $name"))
        )
        s"Predicate.Pointer(${Emission.collection("Vec", storage.map(value => s"${value}L"))}, " +
          s"${Emission.collection("Vec", pointeeClasses.map(renderTypeClass))})"
      case SPIRVRules.Predicate.IsConstant            => "Predicate.IsConstant"
      case SPIRVRules.Predicate.IsEntryPoint          => "Predicate.IsEntryPoint"
      case SPIRVRules.Predicate.MemoryModelIs(values) =>
        s"Predicate.MemoryModelIs(${Emission.collection("Vec", values.map(value => s"MemoryModel.$value"))})"
      case SPIRVRules.Predicate.ScopeIs(values) =>
        s"Predicate.ScopeIs(${Emission.collection("Vec", values.map(value => s"Scope.$value"))})"
      case SPIRVRules.Predicate.MemorySemanticsAtMostOne(values) =>
        s"Predicate.MemorySemanticsAtMostOne(${values.map(value => s"MemorySemantics.$value").mkString(" | ")})"
      case SPIRVRules.Predicate.MemorySemanticsExcludes(values) =>
        s"Predicate.MemorySemanticsExcludes(${values.map(value => s"MemorySemantics.$value").mkString(" | ")})"
      case SPIRVRules.Predicate.MemorySemanticsHasAny(values) =>
        s"Predicate.MemorySemanticsHasAny(${values.map(value => s"MemorySemantics.$value").mkString(" | ")})"
      case SPIRVRules.Predicate.MaskImplies(bit, required) =>
        s"Predicate.MaskImplies(${maskReference(bit)}, ${maskReference(required)})"
      case SPIRVRules.Predicate.MaskImpliesNot(bit, excluded) =>
        s"Predicate.MaskImpliesNot(${bit}L, ${excluded}L)"
      case SPIRVRules.Predicate.MaskExcludes(bit)                    => s"Predicate.MaskExcludes(${maskReference(bit)})"
      case SPIRVRules.Predicate.MaskRequires(bit, reference, checks) =>
        s"Predicate.MaskRequires(${bit}L, ${renderTypeRef(reference, operands)}, " +
          s"${Emission.collection("Vec", checks.map(renderTypeCheck))})"
      case SPIRVRules.Predicate.MaskedPointerStorageClass(pointer, bit, classes) =>
        s"Predicate.MaskedPointerStorageClass(${operands.fold(throw IllegalArgumentException("Operand reference outside an operand rule"))(_.indexOf(pointer))}, ${maskReference(bit)}, ${Emission.collection("Vec", classes.map(value => s"StorageClass.$value"))})"
      case SPIRVRules.Predicate.DecorationIs(values) =>
        s"Predicate.DecorationIs(${Emission.collection("Vec", values.map(value => s"Decoration.$value"))})"
      case SPIRVRules.Predicate.Not(predicate) =>
        s"Predicate.Not(${renderPredicate(predicate, operands, enumerants)})"
      case SPIRVRules.Predicate.Implies(condition, consequence) =>
        s"Predicate.Implies(${renderPredicate(condition, operands, enumerants)}, ${renderPredicate(consequence, operands, enumerants)})"
      case SPIRVRules.Predicate.VersionAtLeast(major, minor)     => s"Predicate.VersionAtLeast($major, $minor)"
      case SPIRVRules.Predicate.AcyclicCallGraph                 => "Predicate.AcyclicCallGraph"
      case SPIRVRules.Predicate.DecorationTarget(name, subjects) =>
        s"Predicate.DecorationTarget(${decoration(name, enumerants)}, " +
          s"${Emission.collection("Vec", subjects.map(subject => s"DecorationSubject.$subject"))})"
      case SPIRVRules.Predicate.DecorationExclusive(group) =>
        s"Predicate.DecorationExclusive(${Emission.collection("Vec", group.map(decoration(_, enumerants)))})"
      case SPIRVRules.Predicate.PositiveStride(name) => s"Predicate.PositiveStride(${decoration(name, enumerants)})"
      case SPIRVRules.Predicate.ExplicitMemberDecoration(name) =>
        s"Predicate.ExplicitMemberDecoration(${decoration(name, enumerants)})"
      case SPIRVRules.Predicate.ExplicitArrayStride     => "Predicate.ExplicitArrayStride"
      case SPIRVRules.Predicate.ExplicitMatrixStride    => "Predicate.ExplicitMatrixStride"
      case SPIRVRules.Predicate.ExplicitMatrixMajor     => "Predicate.ExplicitMatrixMajor"
      case SPIRVRules.Predicate.ExplicitLayoutNoOverlap => "Predicate.ExplicitLayoutNoOverlap"
      case SPIRVRules.Predicate.ExplicitDistinctOffsets => "Predicate.ExplicitDistinctOffsets"
      case SPIRVRules.Predicate.BlockPointerArrayStride => "Predicate.BlockPointerArrayStride"
      case SPIRVRules.Predicate.BlockNotNested          => "Predicate.BlockNotNested"
      case SPIRVRules.Predicate.Constituents(aspect)    =>
        s"Predicate.Constituents(ConstituentAspect.${aspectName(aspect)})"
      case SPIRVRules.Predicate.ContinuedConstituents => "Predicate.ContinuedConstituents"
      case SPIRVRules.Predicate.IdClassOf(classes)    =>
        s"Predicate.IdClassOf(${Emission.collection("Vec", classes.map(name => s"IdClass.$name"))})"
      case SPIRVRules.Predicate.Concrete                => "Predicate.Concrete"
      case SPIRVRules.Predicate.ConstantInteger         => "Predicate.ConstantInteger"
      case SPIRVRules.Predicate.ConstantValueIn(values) =>
        s"Predicate.ConstantValueIn(${Emission.collection("Vec", values.map(value => s"${value}L"))})"
      case SPIRVRules.Predicate.Present(operand)              => s"Predicate.Present($operand)"
      case SPIRVRules.Predicate.OperandOneOf(operand, values) =>
        s"Predicate.OperandOneOf($operand, ${Emission.collection("Vec", values.map(value => s"${value}L"))})"
      case SPIRVRules.Predicate.MaskAtMostOne(kind, bits) =>
        s"Predicate.MaskAtMostOne(${maskBits(kind, bits, enumerants)})"
      case SPIRVRules.Predicate.PairDeclares(opcodes) =>
        s"Predicate.PairDeclares(${Emission.collection("Vec", opcodes.map(Emission.literal))})"
      case SPIRVRules.Predicate.PairTypeMatchesResult(pairsFrom) =>
        s"Predicate.PairTypeMatchesResult($pairsFrom)"
      case SPIRVRules.Predicate.SparseResidentCode => "Predicate.SparseResidentCode"
      case SPIRVRules.Predicate.ArgumentMatchesFunction(function, argumentsFrom, parametersFrom) =>
        s"Predicate.ArgumentMatchesFunction(function = $function, argumentsFrom = $argumentsFrom, parametersFrom = $parametersFrom)"
    }

  private def maskReference(name: String): String =
    if (name.contains('.')) name else s"MemoryAccess.$name"

  private def maskBits(kind: String, names: Vector[String], enumerants: Map[String, Long]): String =
    Emission.collection(
      "Vec",
      names.map(name =>
        s"${enumerants.getOrElse(s"$kind.$name", throw IllegalArgumentException(s"no $kind $name in the grammar"))}L"
      )
    )

  private def aspectName(aspect: SPIRVRules.ConstituentAspect): String = aspect match {
    case SPIRVRules.ConstituentAspect.Type(vectorException) =>
      s"Type(vectorException = $vectorException)"
    case SPIRVRules.ConstituentAspect.Count(vectorException) =>
      s"Count(vectorException = $vectorException)"
    case SPIRVRules.ConstituentAspect.ComponentTotal => "ComponentTotal"
    case SPIRVRules.ConstituentAspect.Minimum        => "Minimum"
  }

  private def decoration(name: String, enumerants: Map[String, Long]): String = {
    val _ = enumerants.getOrElse(
      s"Decoration.$name",
      throw IllegalArgumentException(s"no Decoration $name in the grammar")
    )
    s"Decoration.${Identifiers.upperCamel(name, "Value", "Value")}.toLong"
  }

  private def renderRelation(relation: SPIRVRules.TypeRelation): String = relation match {
    case SPIRVRules.TypeRelation.SameAs(position)          => s"TypeRelation.SameAs($position)"
    case SPIRVRules.TypeRelation.PointeeOf(position)       => s"TypeRelation.PointeeOf($position)"
    case SPIRVRules.TypeRelation.PointsToSame(position)    => s"TypeRelation.PointsToSame($position)"
    case SPIRVRules.TypeRelation.ComponentOf(position)     => s"TypeRelation.ComponentOf($position)"
    case SPIRVRules.TypeRelation.SameAsPointeeOf(position) => s"TypeRelation.SameAsPointeeOf($position)"
    case SPIRVRules.TypeRelation.StorageClassIs(position)  => s"TypeRelation.StorageClassIs($position)"
    case SPIRVRules.TypeRelation.StorageClassIn(names)     =>
      s"TypeRelation.StorageClassIn(${Emission.collection("Vec", names.map(name => s"StorageClass.$name.toLong"))})"
    case SPIRVRules.TypeRelation.OneTyped(position)        => s"TypeRelation.OneTyped($position)"
    case SPIRVRules.TypeRelation.SamePointerType(position) => s"TypeRelation.SamePointerType($position)"
  }

  private def renderWalk(walk: SPIRVRules.TypeWalk): String = walk match {
    case SPIRVRules.TypeWalk.Member(base, pointee, indexesFrom, strict) =>
      s"TypeWalk.Member($base, $pointee, $indexesFrom, $strict)"
    case SPIRVRules.TypeWalk.PointerMember(base, pointee, indexesFrom) =>
      s"TypeWalk.PointerMember($base, $pointee, $indexesFrom)"
    case SPIRVRules.TypeWalk.Index(base, pointee, indexesFrom, strict) =>
      s"TypeWalk.Index($base, $pointee, $indexesFrom, $strict)"
    case SPIRVRules.TypeWalk.StructureIndex(base, pointee, indexesFrom) =>
      s"TypeWalk.StructureIndex($base, $pointee, $indexesFrom)"
    case SPIRVRules.TypeWalk.LastMember(base) => s"TypeWalk.LastMember($base)"
  }

  private def renderLayout(grammar: Grammar): String = {
    val byName   = grammar.entries.toVector.flatMap(entry => (entry.name +: entry.aliases).map(_.raw -> entry)).toMap
    val explicit = SPIRVLayout.sections.foldLeft(Map.empty[String, String]) { (placed, section) =>
      section.opcodes.foldLeft(placed) { (placed, name) =>
        byName.get(name) match {
          case None        => placed
          case Some(entry) =>
            placed.get(entry.name.raw).foreach(previous =>
              throw IllegalArgumentException(s"${entry.name} is in both $previous and ${section.caseName}")
            )
            placed.updated(entry.name.raw, section.caseName)
        }
      }
    }
    val typeOrConstant = SPIRVLayout.typeOrConstantOpcodes.foldLeft(Map.empty[String, String]) { (placed, name) =>
      byName.get(name) match {
        case None        => placed
        case Some(entry) =>
          require(
            entry.grammarClass != "Type-Declaration" && entry.grammarClass != "Constant-Creation",
            s"${entry.name} is already placed by its grammar class"
          )
          placed.get(entry.name.raw).foreach(previous =>
            throw IllegalArgumentException(s"${entry.name} is in both $previous and Types")
          )
          placed.updated(entry.name.raw, "Types")
      }
    }
    val inFunction = Set("OpLine", "OpNoLine")
    grammar.entries.toVector.foreach { entry =>
      if ((entry.grammarClass == "Debug" || entry.grammarClass == "Mode-Setting") && !inFunction(entry.name.raw))
        require(explicit.contains(entry.name.raw), s"${entry.name} is not classified in the layout")
    }
    val rows = grammar.entries.toVector.flatMap { entry =>
      explicit.get(entry.name.raw)
        .orElse(SPIRVLayout.sectionByClass.get(entry.grammarClass))
        .orElse(typeOrConstant.get(entry.name.raw))
        .map(section => s"${entry.opcode} -> Section.$section")
    }
    val cases = SPIRVLayout.sections.map(section => s"    case ${section.caseName}").mkString("\n")
    GeneratedHeader.scala("from the SPIR-V specification's logical layout, section 2.4") +
      s"""|package net.kurobako.gemstone.isa.spirv
          |
          |${GeneratedHeader.annotation()}object InstructionLayout {
          |  enum Section derives CanEqual {
          |$cases
          |  }
          |
          |  /** The module-scope section an instruction may appear in, by opcode number. Instructions absent here, and
          |    * those the checker places by context, belong in a function body.
          |    */
          |  val sections: Map[Int, Section] = Map(
          |${rows.map(row => s"    $row").mkString(",\n")}
          |  )
          |}
          |""".stripMargin
  }

  private def renderForwardReferences(grammar: Grammar): String = {
    val byName = grammar.entries.toVector.flatMap(entry => (entry.name +: entry.aliases).map(_.raw -> entry)).toMap
    val rows   = SPIRVForwardReferences.byOpcode.flatMap { (name, allowance) =>
      byName.get(name).map { entry =>
        val written = allowance match {
          case SPIRVForwardReferences.Allowance.AllIds          => "Allowance.AllIds"
          case SPIRVForwardReferences.Allowance.IdsAfter(index) =>
            require(index >= 0 && index < entry.operands.size, s"$name has no operand $index")
            s"Allowance.IdsAfter($index)"
          case SPIRVForwardReferences.Allowance.IdAt(index) =>
            require(index >= 0 && index < entry.operands.size, s"$name has no operand $index")
            s"Allowance.IdAt($index)"
        }
        s"${entry.opcode} -> $written"
      }
    }
    GeneratedHeader.scala("from SPIR-V specification 2.4 and SPIRV-Tools source/operand.cpp") +
      s"""|package net.kurobako.gemstone.isa.spirv
          |
          |${GeneratedHeader.annotation()}object ForwardReferences {
          |  enum Allowance derives CanEqual {
          |    case AllIds
          |    case IdsAfter(index: Int)
          |    case IdAt(index: Int)
          |  }
          |
          |  /** By opcode number. An operand position is the grammar's operand index. */
          |  val byOpcode: Map[Int, Allowance] = Map(
          |${rows.map(row => s"    $row").mkString(",\n")}
          |  )
          |}
          |""".stripMargin
  }

  private def syncRoot(root: Path, outputs: Map[Path, String]): Unit = {
    outputs.foreach { case (path, content) => GeneratedFiles.writeScala(path, content) }
    val include = (path: Path) => path.getFileName.toString.endsWith(".scala")
    GeneratedFiles.removeUnexpected(root, outputs.keySet, include)
  }

}
