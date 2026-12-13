package net.kurobako.gemstone.isa.spirv

import assembly.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.testing.*

class StructureSuite extends Suite {
  import InstructionLayout.Section

  private def violations(module: Module): Vec[Validation.RuleViolation] =
    StructureCheck.check(module, ModuleFacts.of(module)).violations

  private def rules(module: Module): Seq[String] = violations(module).map(_.rule).toVector

  private def moduleOf(lines: Seq[String]): Module = assemble(lines.mkString("\n"))

  private def accepted(module: Module): Unit = assertEquals(violations(module), Vec.empty[Validation.RuleViolation])

  /** One module-scope instruction per layout section, in order. */
  private val prelude: Seq[(Section, String)] = Seq(
    Section.Capabilities         -> "OpCapability Shader",
    Section.ExtInstImports       -> """%glsl = OpExtInstImport "GLSL.std.450"""",
    Section.MemoryModel          -> "OpMemoryModel Logical GLSL450",
    Section.EntryPoints          -> """OpEntryPoint GLCompute %main "main"""",
    Section.ExecutionModes       -> "OpExecutionMode %main LocalSize 1 1 1",
    Section.DebugSource          -> """%file = OpString "file"""",
    Section.DebugNames           -> """OpName %main "main"""",
    Section.DebugModuleProcessed -> """OpModuleProcessed "processed"""",
    Section.Annotations          -> "OpDecorate %void RelaxedPrecision",
    Section.Types                -> "%void = OpTypeVoid\n%fn = OpTypeFunction %void"
  )

  private val function: Seq[String] = Seq(
    "%main = OpFunction %void None %fn",
    "%entry = OpLabel",
    "OpReturn",
    "OpFunctionEnd"
  )

  test("the layout accepts every module-scope section in order") {
    accepted(moduleOf(prelude.map(_._2) ++ function))
  }

  test("alias scope declarations share the annotations section") {
    val lines = Seq(
      "OpCapability Shader",
      "OpMemoryModel Logical GLSL450",
      "%domain = OpAliasDomainDeclINTEL",
      "%scope = OpAliasScopeDeclINTEL %domain",
      "%scopes = OpAliasScopeListDeclINTEL %scope",
      "OpDecorate %domain RelaxedPrecision",
      "%void = OpTypeVoid",
      "%fn = OpTypeFunction %void"
    )
    accepted(moduleOf(lines ++ function))
  }

  prelude.sliding(2).foreach {
    case Seq((before, _), (after, _)) if before != after =>
      test(s"$after before $before is rejected") {
        val index = prelude.indexWhere(_._1 == before)
        val lines = prelude.patch(index, Seq(prelude(index + 1), prelude(index)), 2).map(_._2)
        assert(rules(moduleOf(lines ++ function)).contains("L0.layout.section"))
      }
    case _ =>
  }

  test("a capability after a function is rejected") {
    val lines = (prelude.tail.map(_._2) ++ function) :+ "OpCapability Shader"
    assert(rules(moduleOf(lines)).contains("L0.layout.section"))
  }

  test("a module has a single memory model") {
    val module = moduleOf(Seq("OpCapability Shader", "OpMemoryModel Logical GLSL450", "OpMemoryModel Logical GLSL450"))
    assertEquals(rules(module).count(_ == "L0.layout.section"), 1)
  }

  test("a function parameter must precede the first label") {
    val module = moduleOf(
      Seq(
        "OpCapability Shader",
        "OpMemoryModel Logical GLSL450",
        "%void = OpTypeVoid",
        "%fn = OpTypeFunction %void",
        "%main = OpFunction %void None %fn",
        "%entry = OpLabel",
        "%parameter = OpFunctionParameter %void",
        "OpReturn",
        "OpFunctionEnd"
      )
    )
    assert(rules(module).contains("L0.layout.function"))
  }

  test("a function cannot be declared inside a function") {
    val module = moduleOf(
      Seq(
        "OpCapability Shader",
        "OpMemoryModel Logical GLSL450",
        "%void = OpTypeVoid",
        "%fn = OpTypeFunction %void",
        "%main = OpFunction %void None %fn",
        "%nested = OpFunction %void None %fn",
        "%entry = OpLabel",
        "OpReturn",
        "OpFunctionEnd"
      )
    )
    assert(rules(module).contains("L0.layout.function"))
  }

  test("a function declaration after a definition is rejected") {
    val module = moduleOf(
      Seq(
        "OpCapability Shader",
        "OpMemoryModel Logical GLSL450",
        "%void = OpTypeVoid",
        "%fn = OpTypeFunction %void",
        "%first = OpFunction %void None %fn",
        "%entry = OpLabel",
        "OpReturn",
        "OpFunctionEnd",
        "%later = OpFunction %void None %fn",
        "OpFunctionEnd"
      )
    )
    assert(rules(module).contains("L0.layout.function"))
  }

  test("an unclosed function is rejected") {
    val module = moduleOf(
      Seq(
        "OpCapability Shader",
        "OpMemoryModel Logical GLSL450",
        "%void = OpTypeVoid",
        "%fn = OpTypeFunction %void",
        "%main = OpFunction %void None %fn",
        "%entry = OpLabel",
        "OpReturn"
      )
    )
    assert(rules(module).contains("L0.layout.function"))
  }

  private def header(bound: Int): Header = Header(ISA.version, Word(0), Word(bound), Word(0))

  test("a result id must be unique") {
    val module = Module(
      header(2),
      Vec(
        Instruction.TypeVoid(operand(OperandKind.IdResult, 1)),
        Instruction.TypeBool(operand(OperandKind.IdResult, 1))
      ),
      Endianness.Little
    )
    assert(rules(module).contains("L0.id.unique"))
  }

  test("a result id must be below the bound") {
    val module = Module(
      header(2),
      Vec(Instruction.TypeVoid(operand(OperandKind.IdResult, 2))),
      Endianness.Little
    )
    assert(rules(module).contains("L0.id.bound"))
    val negative = Module(
      header(2),
      Vec(Instruction.TypeVoid(operand(OperandKind.IdResult, Int.MinValue))),
      Endianness.Little
    )
    assert(rules(negative).contains("L0.id.bound"))
  }

  test("a line instruction between functions is accepted") {
    accepted(
      moduleOf(
        Seq(
          "OpCapability Shader",
          "OpMemoryModel Logical GLSL450",
          """%file = OpString "file"""",
          "%void = OpTypeVoid",
          "%fn = OpTypeFunction %void",
          "%first = OpFunction %void None %fn",
          "%first_entry = OpLabel",
          "OpReturn",
          "OpFunctionEnd",
          "OpLine %file 0 0",
          "%second = OpFunction %void None %fn",
          "%second_entry = OpLabel",
          "OpReturn",
          "OpFunctionEnd"
        )
      )
    )
  }

  test("a graph constant may appear in the types section") {
    accepted(
      moduleOf(
        Seq(
          "OpCapability GraphARM",
          "OpExtension \"SPV_ARM_graph\"",
          "OpMemoryModel Logical GLSL450",
          "%int = OpTypeInt 32 0",
          "%constant = OpGraphConstantARM %int 7"
        )
      )
    )
  }

  test("an id must be defined somewhere in the module") {
    val module = moduleOf(Seq("OpCapability Shader", "OpMemoryModel Logical GLSL450", """OpName %missing "x""""))
    assert(rules(module).contains("L0.id.defined"))
  }

  test("branches, phi values and entry points may forward reference") {
    accepted(
      moduleOf(
        Seq(
          "OpCapability Shader",
          "OpMemoryModel Logical GLSL450",
          """OpEntryPoint GLCompute %main "main"""",
          "%void = OpTypeVoid",
          "%fn = OpTypeFunction %void",
          "%int = OpTypeInt 32 0",
          "%one = OpConstant %int 1",
          "%main = OpFunction %void None %fn",
          "%entry = OpLabel",
          "OpBranch %next",
          "%next = OpLabel",
          "%phi = OpPhi %int %later %entry %one %entry",
          "%later = OpIAdd %int %one %one",
          "OpReturn",
          "OpFunctionEnd"
        )
      )
    )
  }

  test("an ordinary use must follow its definition") {
    val module = moduleOf(
      Seq(
        "OpCapability Shader",
        "OpMemoryModel Logical GLSL450",
        "%void = OpTypeVoid",
        "%fn = OpTypeFunction %void",
        "%int = OpTypeInt 32 0",
        "%one = OpConstant %int 1",
        "%main = OpFunction %void None %fn",
        "%entry = OpLabel",
        "%sum = OpIAdd %int %later %later",
        "OpBranch %next",
        "%next = OpLabel",
        "%later = OpIAdd %int %one %one",
        "OpReturn",
        "OpFunctionEnd"
      )
    )
    assert(rules(module).contains("L0.id.forward"))
  }

  test("a type may forward reference only an id declared by OpTypeForwardPointer") {
    val undeclared = moduleOf(Seq("%vector = OpTypeVector %element 4", "%element = OpTypeFloat 32"))
    assert(rules(undeclared).contains("L0.id.forward"))
    accepted(
      moduleOf(
        Seq(
          "OpTypeForwardPointer %pointer Function",
          "%vector = OpTypeVector %pointer 4",
          "%int = OpTypeInt 32 0",
          "%pointer = OpTypePointer Function %int"
        )
      )
    )
  }

  test("function calls, switches, names, decorations and execution modes may forward reference") {
    accepted(
      moduleOf(
        Seq(
          "OpCapability Shader",
          "OpMemoryModel Logical GLSL450",
          "OpExecutionMode %main LocalSize 1 1 1",
          """OpName %main "main"""",
          "OpDecorate %constant RelaxedPrecision",
          "%void = OpTypeVoid",
          "%int = OpTypeInt 32 0",
          "%fn = OpTypeFunction %void",
          "%constant = OpConstant %int 1",
          "%main = OpFunction %void None %fn",
          "%entry = OpLabel",
          "%called = OpFunctionCall %void %helper",
          "OpSelectionMerge %merge None",
          "OpSwitch %constant %merge 1 %later",
          "%merge = OpLabel",
          "OpReturn",
          "%later = OpLabel",
          "OpReturn",
          "OpFunctionEnd",
          "%helper = OpFunction %void None %fn",
          "%helper_entry = OpLabel",
          "OpReturn",
          "OpFunctionEnd"
        )
      )
    )
  }

  test("a function operand nested in a composite may forward reference") {
    accepted(
      moduleOf(
        Seq(
          "OpCapability Shader",
          "OpCapability CooperativeMatrixKHR",
          "OpCapability TensorAddressingNV",
          "OpCapability CooperativeMatrixTensorAddressingNV",
          """OpExtension "SPV_KHR_cooperative_matrix"""",
          """OpExtension "SPV_NV_tensor_addressing"""",
          """OpExtension "SPV_NV_cooperative_matrix2"""",
          "OpMemoryModel Logical GLSL450",
          """OpEntryPoint GLCompute %main "main"""",
          "OpExecutionMode %main LocalSize 1 1 1",
          "%void = OpTypeVoid",
          "%float = OpTypeFloat 32",
          "%uint = OpTypeInt 32 0",
          "%two = OpConstant %uint 2",
          "%eight = OpConstant %uint 8",
          "%zero = OpConstant %uint 0",
          "%fn = OpTypeFunction %void",
          "%layout = OpTypeTensorLayoutNV %two %zero",
          "%matrix = OpTypeCooperativeMatrixKHR %float %two %eight %eight %zero",
          "%ptr = OpTypePointer Workgroup %float",
          "%var = OpVariable %ptr Workgroup",
          "%object = OpUndef %matrix",
          "%main = OpFunction %void None %fn",
          "%entry = OpLabel",
          "%created = OpCreateTensorLayoutNV %layout",
          "%loaded = OpCooperativeMatrixLoadTensorNV %matrix %var %object %created None DecodeFunc %later",
          "OpReturn",
          "OpFunctionEnd",
          "%later = OpFunction %void None %fn",
          "%laterEntry = OpLabel",
          "OpReturn",
          "OpFunctionEnd"
        )
      )
    )
  }

  test("a decoration group's member pairs may forward reference their target") {
    accepted(
      moduleOf(
        Seq(
          "OpCapability Shader",
          "OpCapability Linkage",
          "OpMemoryModel Logical GLSL450",
          "%group = OpDecorationGroup",
          "OpGroupMemberDecorate %group %later 0",
          "%int = OpTypeInt 32 0",
          "%struct = OpTypeStruct %int",
          "%later = OpTypeStruct %struct"
        )
      )
    )
  }

  test("a non-semantic extended instruction may follow the functions") {
    accepted(
      moduleOf(
        Seq(
          "OpCapability Shader",
          """OpExtension "SPV_KHR_non_semantic_info"""",
          """%nonsem = OpExtInstImport "NonSemantic.Testing.Set"""",
          "OpMemoryModel Logical GLSL450",
          """OpEntryPoint GLCompute %main "main"""",
          "OpExecutionMode %main LocalSize 1 1 1",
          "%void = OpTypeVoid",
          "%fn = OpTypeFunction %void",
          "%main = OpFunction %void None %fn",
          "%entry = OpLabel",
          "OpReturn",
          "OpFunctionEnd",
          "%info = OpExtInst %void %nonsem 1"
        )
      )
    )
  }
}
