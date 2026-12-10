// Generated from the SPIR-V specification's logical layout, section 2.4. Regenerate with: sbt codegen
package net.kurobako.gemstone.isa.spirv

import javax.annotation.processing.Generated

@Generated(Array("sbt codegen"))
object InstructionLayout {
  enum Section derives CanEqual {
    case Capabilities
    case Extensions
    case ExtInstImports
    case MemoryModel
    case SamplerImageAddressingMode
    case EntryPoints
    case ExecutionModes
    case DebugSource
    case DebugNames
    case DebugModuleProcessed
    case Annotations
    case Types
    case FunctionDeclarations
    case FunctionDefinitions
    case GraphDefinitions
  }

  /** The module-scope section an instruction may appear in, by opcode number. Instructions absent here, and those the
    * checker places by context, belong in a function body.
    */
  val sections: Map[Int, Section] = Map(
    2 -> Section.DebugSource,
    3 -> Section.DebugSource,
    4 -> Section.DebugSource,
    5 -> Section.DebugNames,
    6 -> Section.DebugNames,
    7 -> Section.DebugSource,
    10 -> Section.Extensions,
    11 -> Section.ExtInstImports,
    14 -> Section.MemoryModel,
    15 -> Section.EntryPoints,
    16 -> Section.ExecutionModes,
    17 -> Section.Capabilities,
    19 -> Section.Types,
    20 -> Section.Types,
    21 -> Section.Types,
    22 -> Section.Types,
    23 -> Section.Types,
    24 -> Section.Types,
    25 -> Section.Types,
    26 -> Section.Types,
    27 -> Section.Types,
    28 -> Section.Types,
    29 -> Section.Types,
    30 -> Section.Types,
    31 -> Section.Types,
    32 -> Section.Types,
    33 -> Section.Types,
    34 -> Section.Types,
    35 -> Section.Types,
    36 -> Section.Types,
    37 -> Section.Types,
    38 -> Section.Types,
    39 -> Section.Types,
    41 -> Section.Types,
    42 -> Section.Types,
    43 -> Section.Types,
    44 -> Section.Types,
    45 -> Section.Types,
    46 -> Section.Types,
    48 -> Section.Types,
    49 -> Section.Types,
    50 -> Section.Types,
    51 -> Section.Types,
    52 -> Section.Types,
    54 -> Section.FunctionDefinitions,
    55 -> Section.FunctionDefinitions,
    56 -> Section.FunctionDefinitions,
    71 -> Section.Annotations,
    72 -> Section.Annotations,
    73 -> Section.Annotations,
    74 -> Section.Annotations,
    75 -> Section.Annotations,
    322 -> Section.Types,
    323 -> Section.Types,
    327 -> Section.Types,
    330 -> Section.DebugModuleProcessed,
    331 -> Section.ExecutionModes,
    332 -> Section.Annotations,
    4163 -> Section.Types,
    4182 -> Section.GraphDefinitions,
    4183 -> Section.GraphDefinitions,
    4184 -> Section.GraphDefinitions,
    4185 -> Section.GraphDefinitions,
    4186 -> Section.GraphDefinitions,
    4190 -> Section.Types,
    4417 -> Section.Types,
    4456 -> Section.Types,
    4461 -> Section.Types,
    4462 -> Section.Types,
    4472 -> Section.Types,
    5076 -> Section.Types,
    5103 -> Section.Types,
    5104 -> Section.Types,
    5115 -> Section.Types,
    5127 -> Section.Annotations,
    5129 -> Section.Types,
    5147 -> Section.Types,
    5148 -> Section.Types,
    5281 -> Section.Types,
    5288 -> Section.Types,
    5313 -> Section.Types,
    5341 -> Section.Types,
    5358 -> Section.Types,
    5370 -> Section.Types,
    5371 -> Section.Types,
    5397 -> Section.SamplerImageAddressingMode,
    5600 -> Section.Types,
    5632 -> Section.Annotations,
    5633 -> Section.Annotations,
    5700 -> Section.Types,
    5701 -> Section.Types,
    5702 -> Section.Types,
    5703 -> Section.Types,
    5704 -> Section.Types,
    5705 -> Section.Types,
    5706 -> Section.Types,
    5707 -> Section.Types,
    5708 -> Section.Types,
    5709 -> Section.Types,
    5710 -> Section.Types,
    5711 -> Section.Types,
    5712 -> Section.Types,
    6086 -> Section.Types,
    6090 -> Section.Types,
    6091 -> Section.Types,
    6092 -> Section.Types,
    6199 -> Section.Types,
    6248 -> Section.Extensions,
    6249 -> Section.EntryPoints,
    6250 -> Section.Capabilities,
    6251 -> Section.Types,
    6252 -> Section.Types,
    6253 -> Section.Types
  )
}
