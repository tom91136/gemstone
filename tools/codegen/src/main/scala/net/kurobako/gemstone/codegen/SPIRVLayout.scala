package net.kurobako.gemstone.codegen

/** The logical layout of a module: the sections of SPIR-V specification 2.4 in order, and the instructions that belong
  * to each at module scope. The grammar gives an instruction's semantic class, not its section, so this is the spec
  * text transcribed once; `GenerateSPIRVISA` checks that every instruction of a section-bearing grammar class is
  * classified here, and places the declaration classes by default (annotations in the annotation section, types and
  * constants in the types section). Instructions that may appear both at module scope and in a function (`OpVariable`,
  * `OpExtInst`, `OpLine`, `OpNoLine`, `OpUndef`, the `OpFunction` family, graph instructions) are placed by the checker
  * itself.
  */
object SPIRVLayout {
  case class Section(caseName: String, description: String, opcodes: Vector[String])

  /** The sections in layout order. */
  val sections: Vector[Section] = Vector(
    Section(
      "Capabilities",
      "All OpCapability instructions",
      Vector("OpCapability", "OpConditionalCapabilityINTEL")
    ),
    Section(
      "Extensions",
      "All OpExtension instructions",
      Vector("OpExtension", "OpConditionalExtensionINTEL")
    ),
    Section("ExtInstImports", "All OpExtInstImport instructions", Vector("OpExtInstImport")),
    Section("MemoryModel", "A single OpMemoryModel instruction", Vector("OpMemoryModel")),
    Section(
      "SamplerImageAddressingMode",
      "All OpSamplerImageAddressingModeNV instructions",
      Vector("OpSamplerImageAddressingModeNV")
    ),
    Section(
      "EntryPoints",
      "All OpEntryPoint instructions",
      Vector("OpEntryPoint", "OpConditionalEntryPointINTEL")
    ),
    Section(
      "ExecutionModes",
      "All OpExecutionMode or OpExecutionModeId instructions",
      Vector("OpExecutionMode", "OpExecutionModeId")
    ),
    Section(
      "DebugSource",
      "All OpString, OpSourceExtension, OpSource, and OpSourceContinued instructions",
      Vector("OpSourceContinued", "OpSource", "OpSourceExtension", "OpString")
    ),
    Section("DebugNames", "All OpName and OpMemberName instructions", Vector("OpName", "OpMemberName")),
    Section("DebugModuleProcessed", "All OpModuleProcessed instructions", Vector("OpModuleProcessed")),
    Section("Annotations", "All annotation instructions", Vector.empty),
    Section(
      "Types",
      "All type declarations, constants, global variables and OpUndef instructions",
      Vector.empty
    ),
    Section("FunctionDeclarations", "All function declarations", Vector.empty),
    Section(
      "FunctionDefinitions",
      "All function definitions",
      Vector("OpFunction", "OpFunctionParameter", "OpFunctionEnd")
    ),
    Section(
      "GraphDefinitions",
      "Graph definitions (SPV_ARM_graph)",
      Vector("OpGraphEntryPointARM", "OpGraphARM", "OpGraphInputARM", "OpGraphSetOutputARM", "OpGraphEndARM")
    )
  )

  /** The section of a grammar class whose instructions all belong to one module-scope section. */
  val sectionByClass: Map[String, String] = Map(
    "Annotation"        -> "Annotations",
    "Type-Declaration"  -> "Types",
    "Constant-Creation" -> "Types"
  )
}
