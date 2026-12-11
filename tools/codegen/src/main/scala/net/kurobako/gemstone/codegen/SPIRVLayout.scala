package net.kurobako.gemstone.codegen

/** The logical layout of a module: the sections of SPIR-V specification 2.4 in order, and the instructions that belong
  * to each at module scope. The grammar gives an instruction's semantic class, not its section, so this is the spec
  * text transcribed once; `GenerateSPIRVISA` checks that every instruction of a section-bearing grammar class is
  * classified here, and places the declaration classes by default (annotations in the annotation section, types and
  * constants in the types section). Instructions that may appear both at module scope and in a function (`OpVariable`,
  * `OpExtInst`, `OpLine`, `OpNoLine`, `OpUndef`, the `OpFunction` family) are placed by the checker itself.
  */
object SPIRVLayout {
  case class Section(caseName: String, opcodes: Vector[String])

  /** The sections in layout order. */
  val sections: Vector[Section] = Vector(
    Section("Capabilities", Vector("OpCapability", "OpConditionalCapabilityINTEL")),
    Section("Extensions", Vector("OpExtension", "OpConditionalExtensionINTEL")),
    Section("ExtInstImports", Vector("OpExtInstImport")),
    Section("MemoryModel", Vector("OpMemoryModel")),
    Section("SamplerImageAddressingMode", Vector("OpSamplerImageAddressingModeNV")),
    Section("EntryPoints", Vector("OpEntryPoint", "OpConditionalEntryPointINTEL")),
    Section("ExecutionModes", Vector("OpExecutionMode", "OpExecutionModeId")),
    Section(
      "DebugSource",
      Vector("OpSourceContinued", "OpSource", "OpSourceExtension", "OpString")
    ),
    Section("DebugNames", Vector("OpName", "OpMemberName")),
    Section("DebugModuleProcessed", Vector("OpModuleProcessed")),
    Section(
      "Annotations",
      Vector(
        "OpAliasDomainDeclINTEL",
        "OpAliasScopeDeclINTEL",
        "OpAliasScopeListDeclINTEL"
      )
    ),
    Section("Types", Vector.empty),
    Section("FunctionDeclarations", Vector.empty),
    Section("FunctionDefinitions", Vector("OpFunction", "OpFunctionParameter", "OpFunctionEnd")),
    Section(
      "GraphDefinitions",
      Vector("OpGraphEntryPointARM", "OpGraphARM", "OpGraphInputARM", "OpGraphSetOutputARM", "OpGraphEndARM")
    )
  )

  /** The section of a grammar class whose instructions all belong to one module-scope section. */
  val sectionByClass: Map[String, String] = Map(
    "Annotation"        -> "Annotations",
    "Type-Declaration"  -> "Types",
    "Constant-Creation" -> "Types"
  )

  /** Instructions SPIRV-Tools places in the types section as types or constants although the grammar files them under
    * another class (`spvOpcodeGeneratesType` and `spvOpcodeIsConstant` in `source/opcode.cpp`), and
    * `OpConstantPipeStorage`, which the specification files under constant creation but SPIRV-Tools' layout switch
    * misses.
    */
  val typeOrConstantOpcodes: Vector[String] = Vector(
    "OpTypeNodePayloadArrayAMDX",
    "OpAsmTargetINTEL",
    "OpAsmINTEL",
    "OpConstantFunctionPointerINTEL",
    "OpConstantPipeStorage",
    "OpConstantStringAMDX",
    "OpGraphConstantARM",
    "OpSpecConstantStringAMDX"
  )
}
