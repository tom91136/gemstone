package net.kurobako.gemstone.isa.spirv

import assembly.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.testing.*

class VulkanRuleSuite extends Suite {

  private val compute =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val graphics =
    s"""$vulkan
       |OpEntryPoint Vertex %main "main" %in
       |OpEntryPoint Fragment %frag "frag" %out
       |OpExecutionMode %frag OriginUpperLeft
       |OpDecorate %out Location 0
       |OpDecorate %in Location 1
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%v4 = OpTypeVector %float 4
       |%outptr = OpTypePointer Output %v4
       |%inptr = OpTypePointer Input %v4
       |%out = OpVariable %outptr Output
       |%in = OpVariable %inptr Input
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%mentry = OpLabel
       |OpReturn
       |OpFunctionEnd
       |%frag = OpFunction %void None %fn
       |%fentry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val richGraphics =
    s"""$vulkan
       |OpEntryPoint Vertex %vert "vert" %vin %vout %builtinIn %builtinOut
       |OpEntryPoint Fragment %frag "frag" %fin %fout
       |OpExecutionMode %frag OriginUpperLeft
       |OpDecorate %vin Location 0
       |OpDecorate %vout Location 1
       |OpDecorate %fin Location 2
       |OpDecorate %fin Flat
       |OpDecorate %fout Location 3
       |OpDecorate %fout Component 3
       |OpDecorate %builtinIn BuiltIn VertexIndex
       |OpDecorate %builtinOut BuiltIn Position
       |OpDecorate %block Block
       |OpMemberDecorate %block 0 Offset 0
       |OpDecorate %uboVar DescriptorSet 0
       |OpDecorate %uboVar Binding 0
       |OpDecorate %imgVar DescriptorSet 0
       |OpDecorate %imgVar Binding 1
       |OpDecorate %pcStruct Block
       |OpMemberDecorate %pcStruct 0 Offset 0
       |OpDecorate %pcVar DescriptorSet 0
       |OpDecorate %pcVar Binding 2
       |%void = OpTypeVoid
       |%int = OpTypeInt 32 1
       |%float = OpTypeFloat 32
       |%v4 = OpTypeVector %float 4
       |%img = OpTypeImage %float 2D 0 0 0 1 Unknown
       |%block = OpTypeStruct %v4
       |%pcStruct = OpTypeStruct %int
       |%ptrInVec = OpTypePointer Input %v4
       |%ptrInInt = OpTypePointer Input %int
       |%ptrOutVec = OpTypePointer Output %v4
       |%ptrUC = OpTypePointer UniformConstant %img
       |%ptrU = OpTypePointer Uniform %block
       |%ptrPC = OpTypePointer PushConstant %pcStruct
       |%ptrPriv = OpTypePointer Private %int
       |%one = OpConstant %int 1
       |%vin = OpVariable %ptrInVec Input
       |%vout = OpVariable %ptrOutVec Output
       |%fin = OpVariable %ptrInInt Input
       |%fout = OpVariable %ptrOutVec Output
       |%imgVar = OpVariable %ptrUC UniformConstant
       |%uboVar = OpVariable %ptrU Uniform
       |%pcVar = OpVariable %ptrPC PushConstant
       |%builtinIn = OpVariable %ptrInVec Input
       |%builtinOut = OpVariable %ptrOutVec Output
       |%privVar = OpVariable %ptrPriv Private %one
       |%fn = OpTypeFunction %void
       |%vert = OpFunction %void None %fn
       |%ventry = OpLabel
       |%vload = OpLoad %v4 %vin
       |OpStore %vout %vload
       |OpReturn
       |OpFunctionEnd
       |%frag = OpFunction %void None %fn
       |%fentry = OpLabel
       |%fload = OpLoad %int %fin
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val outputInCompute =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main" %out
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%outptr = OpTypePointer Output %float
       |%out = OpVariable %outptr Output
       |%zero = OpConstant %float 0
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpStore %out %zero
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val workgroupInCompute =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |%void = OpTypeVoid
       |%int = OpTypeInt 32 0
       |%ptr = OpTypePointer Workgroup %int
       |%var = OpVariable %ptr Workgroup
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val workgroupInitializer =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main" %var
       |%void = OpTypeVoid
       |%int = OpTypeInt 32 0
       |%one = OpConstant %int 1
       |%null = OpConstantNull %int
       |%ptr = OpTypePointer Workgroup %int
       |%var = OpVariable %ptr Workgroup %one
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val workgroupNullInitializer = workgroupInitializer.replace("%ptr Workgroup %one", "%ptr Workgroup %null")

  private val entryPointArgument =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |%void = OpTypeVoid
       |%fn = OpTypeFunction %void
       |%param = OpTypeInt 32 0
       |%fnparam = OpTypeFunction %void %param
       |%main = OpFunction %void None %fnparam
       |%p = OpFunctionParameter %param
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val notAllowedStorageClass =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |%void = OpTypeVoid
       |%int = OpTypeInt 32 0
       |%ptr = OpTypePointer CrossWorkgroup %int
       |%var = OpVariable %ptr CrossWorkgroup
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val originLowerLeft =
    s"""$vulkan
       |OpEntryPoint Fragment %main "main"
       |OpExecutionMode %main OriginUpperLeft
       |OpExecutionMode %main OriginLowerLeft
       |%void = OpTypeVoid
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val noOrigin =
    s"""$vulkan
       |OpEntryPoint Fragment %main "main"
       |%void = OpTypeVoid
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val pixelCenterInteger =
    s"""$vulkan
       |OpEntryPoint Fragment %main "main"
       |OpExecutionMode %main OriginUpperLeft
       |OpExecutionMode %main PixelCenterInteger
       |%void = OpTypeVoid
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val initializerOnInput =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main" %var
       |%void = OpTypeVoid
       |%int = OpTypeInt 32 0
       |%one = OpConstant %int 1
       |%ptr = OpTypePointer Input %int
       |%var = OpVariable %ptr Input %one
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val uniformConstantNotOpaque =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main" %var
       |%void = OpTypeVoid
       |%int = OpTypeInt 32 0
       |%ptr = OpTypePointer UniformConstant %int
       |%var = OpVariable %ptr UniformConstant
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val uniformNotStruct =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main" %var
       |%void = OpTypeVoid
       |%int = OpTypeInt 32 0
       |%ptr = OpTypePointer Uniform %int
       |%var = OpVariable %ptr Uniform
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val pushConstantNotStruct =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main" %var
       |%void = OpTypeVoid
       |%int = OpTypeInt 32 0
       |%ptr = OpTypePointer PushConstant %int
       |%var = OpVariable %ptr PushConstant
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val imageUnknownSampled =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%img = OpTypeImage %float 2D 0 0 0 0 Unknown
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val imageRect =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%img = OpTypeImage %float Rect 0 0 0 1 Unknown
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val glslShared =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |OpDecorate %int GLSLShared
       |%void = OpTypeVoid
       |%int = OpTypeInt 32 0
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val flatOnConstant =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |OpDecorate %one Flat
       |%void = OpTypeVoid
       |%int = OpTypeInt 32 0
       |%one = OpConstant %int 1
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val integerFragmentInput =
    s"""$vulkan
       |OpEntryPoint Fragment %main "main" %in
       |OpExecutionMode %main OriginUpperLeft
       |%void = OpTypeVoid
       |%int = OpTypeInt 32 1
       |%inptr = OpTypePointer Input %int
       |%in = OpVariable %inptr Input
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val flatIntegerFragmentInput =
    integerFragmentInput.replace("%in = OpVariable", "OpDecorate %in Flat\n%in = OpVariable")

  private val noPerspectiveIntegerFragmentInput =
    integerFragmentInput.replace("%in = OpVariable", "OpDecorate %in NoPerspective\n%in = OpVariable")

  private val componentTooLarge =
    s"""$vulkan
       |OpEntryPoint Vertex %main "main" %in
       |OpDecorate %in Location 0
       |OpDecorate %in Component 4
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%inptr = OpTypePointer Input %float
       |%in = OpVariable %inptr Input
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val twoPushConstants =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main" %a %b
       |%void = OpTypeVoid
       |%int = OpTypeInt 32 0
       |%struct = OpTypeStruct %int
       |%ptr = OpTypePointer PushConstant %struct
       |%a = OpVariable %ptr PushConstant
       |%b = OpVariable %ptr PushConstant
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val duplicateInputBuiltIn =
    s"""$vulkan
       |OpEntryPoint Vertex %main "main" %a %b
       |OpDecorate %a BuiltIn Position
       |OpDecorate %b BuiltIn Position
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%v4 = OpTypeVector %float 4
       |%ptr = OpTypePointer Input %v4
       |%a = OpVariable %ptr Input
       |%b = OpVariable %ptr Input
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val duplicateOutputBuiltIn =
    s"""$vulkan
       |OpEntryPoint Fragment %main "main" %a %b
       |OpExecutionMode %main OriginUpperLeft
       |OpDecorate %a BuiltIn FragStencilRefEXT
       |OpDecorate %b BuiltIn FragStencilRefEXT
       |%void = OpTypeVoid
       |%int = OpTypeInt 32 0
       |%ptr = OpTypePointer Output %int
       |%a = OpVariable %ptr Output
       |%b = OpVariable %ptr Output
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val nestedBuiltInDuplicate =
    s"""$vulkan
       |OpEntryPoint Fragment %main "main" %in
       |OpExecutionMode %main OriginUpperLeft
       |OpDecorate %outer Block
       |OpMemberDecorate %inner 0 BuiltIn Position
       |OpMemberDecorate %inner 1 BuiltIn Position
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%int = OpTypeInt 32 0
       |%v4 = OpTypeVector %float 4
       |%two = OpConstant %int 2
       |%inner = OpTypeStruct %v4 %v4
       |%array = OpTypeArray %inner %two
       |%outer = OpTypeStruct %array
       |%ptr = OpTypePointer Input %outer
       |%in = OpVariable %ptr Input
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val forwardPointerStorageClass =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |OpTypeForwardPointer %ptr CrossWorkgroup
       |%void = OpTypeVoid
       |%int = OpTypeInt 32 0
       |%ptr = OpTypePointer CrossWorkgroup %int
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val untypedWorkgroupInitializer =
    s"""$vulkan
       |OpCapability UntypedPointersKHR
       |OpExtension "SPV_KHR_untyped_pointers"
       |OpEntryPoint GLCompute %main "main"
       |%void = OpTypeVoid
       |%int = OpTypeInt 32 0
       |%one = OpConstant %int 1
       |%ptr = OpTypeUntypedPointerKHR Workgroup
       |%var = OpUntypedVariableKHR %ptr Workgroup %int %one
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val untypedUniformConstantNotOpaque =
    s"""$vulkan
       |OpCapability UntypedPointersKHR
       |OpExtension "SPV_KHR_untyped_pointers"
       |OpEntryPoint GLCompute %main "main"
       |%void = OpTypeVoid
       |%int = OpTypeInt 32 0
       |%ptr = OpTypeUntypedPointerKHR UniformConstant
       |%var = OpUntypedVariableKHR %ptr UniformConstant %int
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val repeatedBuiltIn =
    s"""$vulkan
       |OpEntryPoint Vertex %main "main" %in
       |%group = OpDecorationGroup
       |OpDecorate %group BuiltIn Position
       |OpGroupDecorate %group %in
       |OpDecorate %in BuiltIn Position
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%v4 = OpTypeVector %float 4
       |%ptr = OpTypePointer Input %v4
       |%in = OpVariable %ptr Input
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val repeatedComponent =
    s"""$vulkan
       |OpEntryPoint Vertex %main "main" %in
       |%group = OpDecorationGroup
       |OpDecorate %group Component 4
       |OpGroupDecorate %group %in
       |OpDecorate %in Component 3
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%inptr = OpTypePointer Input %float
       |%in = OpVariable %inptr Input
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val doublingStructs = {
    val declarations = (1 to 30).foldLeft(Vector("%s0 = OpTypeStruct %int")) { (lines, level) =>
      lines :+ s"%s$level = OpTypeStruct %s${level - 1} %s${level - 1}"
    }
    s"""$vulkan
       |OpEntryPoint Fragment %main "main" %in
       |OpExecutionMode %main OriginUpperLeft
       |%void = OpTypeVoid
       |%int = OpTypeInt 32 0
       |${declarations.mkString("\n       |")}
       |%ptr = OpTypePointer Input %s30
       |%in = OpVariable %ptr Input
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin
  }

  private val m1OutputInVertex =
    """OpCapability Shader
      |OpMemoryModel Logical GLSL450
      |OpEntryPoint Vertex %vert "vert" %out
      |OpEntryPoint GLCompute %comp "comp"
      |OpExecutionMode %comp LocalSize 1 1 1
      |OpDecorate %out Location 0
      |%void = OpTypeVoid
      |%float = OpTypeFloat 32
      |%v4 = OpTypeVector %float 4
      |%outptr = OpTypePointer Output %v4
      |%out = OpVariable %outptr Output
      |%zero = OpConstantNull %v4
      |%fn = OpTypeFunction %void
      |%vert = OpFunction %void None %fn
      |%l1 = OpLabel
      |OpStore %out %zero
      |OpReturn
      |OpFunctionEnd
      |%comp = OpFunction %void None %fn
      |%l2 = OpLabel
      |OpReturn
      |OpFunctionEnd""".stripMargin

  private val workgroupInGraphics =
    s"""$vulkan
       |OpEntryPoint Vertex %main "main" %var
       |OpEntryPoint GLCompute %comp "comp"
       |OpExecutionMode %comp LocalSize 1 1 1
       |%void = OpTypeVoid
       |%int = OpTypeInt 32 0
       |%ptr = OpTypePointer Workgroup %int
       |%var = OpVariable %ptr Workgroup
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%value = OpLoad %int %var
       |OpReturn
       |OpFunctionEnd
       |%comp = OpFunction %void None %fn
       |%centry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val locationWithBuiltIn =
    s"""$vulkan
       |OpEntryPoint Fragment %main "main" %in
       |OpExecutionMode %main OriginUpperLeft
       |OpDecorate %in Location 0
       |OpDecorate %in BuiltIn Position
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%v4 = OpTypeVector %float 4
       |%inptr = OpTypePointer Input %v4
       |%in = OpVariable %inptr Input
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val groupFlatOnFragmentOutput =
    s"""$vulkan
       |OpEntryPoint Fragment %main "main" %out
       |OpExecutionMode %main OriginUpperLeft
       |%group = OpDecorationGroup
       |OpDecorate %group Flat
       |OpGroupDecorate %group %out
       |OpDecorate %out Location 0
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%v4 = OpTypeVector %float 4
       |%ptr = OpTypePointer Output %v4
       |%out = OpVariable %ptr Output
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val groupFlatOnVertexInput =
    s"""$vulkan
       |OpEntryPoint Vertex %main "main" %in
       |%group = OpDecorationGroup
       |OpDecorate %group Flat
       |OpGroupDecorate %group %in
       |OpDecorate %in Location 0
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%v4 = OpTypeVector %float 4
       |%ptr = OpTypePointer Input %v4
       |%in = OpVariable %ptr Input
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val groupFlatOnFragmentInput =
    s"""$vulkan
       |OpEntryPoint Fragment %main "main" %in
       |OpExecutionMode %main OriginUpperLeft
       |%group = OpDecorationGroup
       |OpDecorate %group Flat
       |OpGroupDecorate %group %in
       |OpDecorate %in Location 0
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%v4 = OpTypeVector %float 4
       |%ptr = OpTypePointer Input %v4
       |%in = OpVariable %ptr Input
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val groupFlatOnIntegerInput =
    s"""$vulkan
       |OpEntryPoint Fragment %main "main" %in
       |OpExecutionMode %main OriginUpperLeft
       |%group = OpDecorationGroup
       |OpDecorate %group Flat
       |OpGroupDecorate %group %in
       |OpDecorate %in Location 0
       |%void = OpTypeVoid
       |%int = OpTypeInt 32 1
       |%ptr = OpTypePointer Input %int
       |%in = OpVariable %ptr Input
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val groupBuiltInWithLocation =
    s"""$vulkan
       |OpEntryPoint Fragment %main "main" %in
       |OpExecutionMode %main OriginUpperLeft
       |%group = OpDecorationGroup
       |OpDecorate %group BuiltIn Position
       |OpGroupDecorate %group %in
       |OpDecorate %in Location 0
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%v4 = OpTypeVector %float 4
       |%ptr = OpTypePointer Input %v4
       |%in = OpVariable %ptr Input
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val groupDuplicateBuiltIn =
    s"""$vulkan
       |OpEntryPoint Vertex %main "main" %a %b
       |%group = OpDecorationGroup
       |OpDecorate %group BuiltIn Position
       |OpGroupDecorate %group %a %b
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%v4 = OpTypeVector %float 4
       |%ptr = OpTypePointer Input %v4
       |%a = OpVariable %ptr Input
       |%b = OpVariable %ptr Input
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val groupGlslShared =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%group = OpDecorationGroup
       |OpDecorate %group GLSLShared
       |OpGroupDecorate %group %struct
       |%void = OpTypeVoid
       |%int = OpTypeInt 32 0
       |%struct = OpTypeStruct %int
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val flatUnusedOutput =
    s"""$vulkan
       |OpEntryPoint Fragment %main "main" %in
       |OpExecutionMode %main OriginUpperLeft
       |OpDecorate %in Location 0
       |OpDecorate %out Location 1
       |OpDecorate %out Flat
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%v4 = OpTypeVector %float 4
       |%inptr = OpTypePointer Input %v4
       |%outptr = OpTypePointer Output %v4
       |%in = OpVariable %inptr Input
       |%out = OpVariable %outptr Output
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val unusedOutputPointer =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%v4 = OpTypeVector %float 4
       |%outptr = OpTypePointer Output %v4
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private def violations(source: String, environment: Validation.Environment): Vector[String] = {
    val module = assemble(source)
    VulkanCheck.violations(module, ModuleFacts.of(module), environment).map(_.rule).distinct.toVector
  }

  private case class Broken(name: String, source: String, expected: Vector[String], environment: Validation.Environment)
  private case class Accepted(rule: String, name: String, source: String, environment: Validation.Environment)

  private def accepted(
      rule: String,
      name: String,
      source: String,
      environment: Validation.Environment = Validation.Environment.VulkanCompute
  ): Accepted =
    Accepted(rule, name, source, environment)

  private val graphicsEnvironment = Validation.Environment.VulkanGraphics

  private val brokenCases: Vector[Broken] = Vector(
    Broken(
      "an entry point with arguments breaks 04633",
      entryPointArgument,
      Vector("VUID-StandaloneSpirv-None-04633"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a storage class outside the Vulkan list breaks 04643",
      notAllowedStorageClass,
      Vector("VUID-StandaloneSpirv-None-04643"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a Workgroup variable used by a Vertex entry point breaks 04645",
      workgroupInGraphics,
      Vector("VUID-StandaloneSpirv-None-04645"),
      graphicsEnvironment
    ),
    Broken(
      "an Output variable used by a compute entry point breaks 04644",
      outputInCompute,
      Vector("VUID-StandaloneSpirv-None-04644"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "OriginLowerLeft breaks 04653",
      originLowerLeft,
      Vector("VUID-StandaloneSpirv-OriginLowerLeft-04653"),
      graphicsEnvironment
    ),
    Broken(
      "a fragment entry point without an origin mode breaks 04653",
      noOrigin,
      Vector("VUID-StandaloneSpirv-OriginLowerLeft-04653"),
      graphicsEnvironment
    ),
    Broken(
      "PixelCenterInteger breaks 04654",
      pixelCenterInteger,
      Vector("VUID-StandaloneSpirv-PixelCenterInteger-04654"),
      graphicsEnvironment
    ),
    Broken(
      "an initializer on an Input variable breaks 04651",
      initializerOnInput,
      Vector("VUID-StandaloneSpirv-OpVariable-04651"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a Workgroup initializer that is not OpConstantNull breaks 04734",
      workgroupInitializer,
      Vector("VUID-StandaloneSpirv-OpVariable-04734"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an untyped Workgroup initializer that is not OpConstantNull breaks 04734",
      untypedWorkgroupInitializer,
      Vector("VUID-StandaloneSpirv-OpVariable-04734"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a UniformConstant variable that is not an opaque type breaks 04655",
      uniformConstantNotOpaque,
      Vector("VUID-StandaloneSpirv-UniformConstant-04655"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an untyped UniformConstant variable that is not an opaque type breaks 04655",
      untypedUniformConstantNotOpaque,
      Vector("VUID-StandaloneSpirv-UniformConstant-04655"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a Uniform variable that is not a structure breaks 06807",
      uniformNotStruct,
      Vector("VUID-StandaloneSpirv-Uniform-06807"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a PushConstant variable that is not a structure breaks 06808",
      pushConstantNotStruct,
      Vector("VUID-StandaloneSpirv-PushConstant-06808"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an OpTypeImage with Sampled 0 breaks 04657",
      imageUnknownSampled,
      Vector("VUID-StandaloneSpirv-OpTypeImage-04657"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an OpTypeImage with Dim Rect breaks 09638",
      imageRect,
      Vector("VUID-StandaloneSpirv-OpTypeImage-09638"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "GLSLShared breaks 04669",
      glslShared,
      Vector("VUID-StandaloneSpirv-GLSLShared-04669"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "Flat on a constant breaks 04670",
      flatOnConstant,
      Vector("VUID-StandaloneSpirv-Flat-04670"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an integer fragment Input without Flat breaks 04744",
      integerFragmentInput,
      Vector("VUID-StandaloneSpirv-Flat-04744"),
      graphicsEnvironment
    ),
    Broken(
      "an integer fragment Input with NoPerspective but not Flat breaks 04744",
      noPerspectiveIntegerFragmentInput,
      Vector("VUID-StandaloneSpirv-Flat-04744"),
      graphicsEnvironment
    ),
    Broken(
      "Location together with BuiltIn breaks 04915",
      locationWithBuiltIn,
      Vector("VUID-StandaloneSpirv-Location-04915"),
      graphicsEnvironment
    ),
    Broken(
      "a Component greater than 3 breaks 04920",
      componentTooLarge,
      Vector("VUID-StandaloneSpirv-Component-04920"),
      graphicsEnvironment
    ),
    Broken(
      "two PushConstant variables in one interface break 06673",
      twoPushConstants,
      Vector("VUID-StandaloneSpirv-OpVariable-06673"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a duplicate Input BuiltIn breaks 09658",
      duplicateInputBuiltIn,
      Vector("VUID-StandaloneSpirv-OpEntryPoint-09658"),
      graphicsEnvironment
    ),
    Broken(
      "a duplicate Output BuiltIn breaks 09659",
      duplicateOutputBuiltIn,
      Vector("VUID-StandaloneSpirv-OpEntryPoint-09659"),
      graphicsEnvironment
    ),
    Broken(
      "a duplicate BuiltIn through a nested array of structures breaks 09658",
      nestedBuiltInDuplicate,
      Vector("VUID-StandaloneSpirv-OpEntryPoint-09658"),
      graphicsEnvironment
    ),
    Broken(
      "a forward pointer storage class outside the list breaks 04643",
      forwardPointerStorageClass,
      Vector("VUID-StandaloneSpirv-None-04643"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a Flat decoration group on a fragment Output breaks 06201",
      groupFlatOnFragmentOutput,
      Vector("VUID-StandaloneSpirv-Flat-06201"),
      graphicsEnvironment
    ),
    Broken(
      "a Flat decoration group on a vertex Input breaks 06202",
      groupFlatOnVertexInput,
      Vector("VUID-StandaloneSpirv-Flat-06202"),
      graphicsEnvironment
    ),
    Broken(
      "a BuiltIn decoration group with Location breaks 04915",
      groupBuiltInWithLocation,
      Vector("VUID-StandaloneSpirv-Location-04915"),
      graphicsEnvironment
    ),
    Broken(
      "a duplicate BuiltIn decoration group breaks 09658",
      groupDuplicateBuiltIn,
      Vector("VUID-StandaloneSpirv-OpEntryPoint-09658"),
      graphicsEnvironment
    ),
    Broken(
      "a BuiltIn applied twice to one id breaks 09658",
      repeatedBuiltIn,
      Vector("VUID-StandaloneSpirv-OpEntryPoint-09658"),
      graphicsEnvironment
    ),
    Broken(
      "a Component applied twice with a value above 3 breaks 04920",
      repeatedComponent,
      Vector("VUID-StandaloneSpirv-Component-04920"),
      graphicsEnvironment
    ),
    Broken(
      "a GLSLShared decoration group breaks 04669",
      groupGlslShared,
      Vector("VUID-StandaloneSpirv-GLSLShared-04669"),
      Validation.Environment.VulkanCompute
    )
  )

  private val acceptedCases: Vector[Accepted] = Vector(
    accepted("VUID-StandaloneSpirv-None-04633", "a void entry point with no arguments is accepted", compute),
    accepted("VUID-StandaloneSpirv-None-04643", "allowed storage classes are accepted", graphics, graphicsEnvironment),
    accepted(
      "VUID-StandaloneSpirv-None-04644",
      "an Output variable used only by a Vertex entry point is accepted in a module that also has a compute entry point",
      m1OutputInVertex,
      Validation.Environment.VulkanGraphics
    ),
    accepted(
      "VUID-StandaloneSpirv-None-04645",
      "a Workgroup variable in a compute module is accepted",
      workgroupInCompute
    ),
    accepted(
      "VUID-StandaloneSpirv-OriginLowerLeft-04653",
      "OriginUpperLeft on a fragment entry point is accepted",
      graphics,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-PixelCenterInteger-04654",
      "a fragment entry point without PixelCenterInteger is accepted",
      graphics,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-OpVariable-04651",
      "a Private variable with an initializer is accepted",
      richGraphics,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-OpVariable-04734",
      "a Workgroup OpConstantNull initializer is accepted",
      workgroupNullInitializer
    ),
    accepted(
      "VUID-StandaloneSpirv-UniformConstant-04655",
      "a UniformConstant image variable is accepted",
      richGraphics,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-Uniform-06807",
      "a Uniform structure variable is accepted",
      richGraphics,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-PushConstant-06808",
      "a PushConstant structure variable is accepted",
      richGraphics,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-OpTypeImage-04657",
      "an image with Sampled 1 is accepted",
      richGraphics,
      graphicsEnvironment
    ),
    accepted("VUID-StandaloneSpirv-OpTypeImage-09638", "a 2D image is accepted", richGraphics, graphicsEnvironment),
    accepted(
      "VUID-StandaloneSpirv-GLSLShared-04669",
      "a module without GLSLShared is accepted",
      graphics,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-Flat-04670",
      "Flat on a fragment Input is accepted",
      richGraphics,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-Flat-04670",
      "a Flat decoration group on a fragment Input is accepted",
      groupFlatOnFragmentInput,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-Flat-06201",
      "a Flat Output not listed in the fragment interface is accepted",
      flatUnusedOutput,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-Flat-06202",
      "a vertex Input without Flat is accepted",
      richGraphics,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-Flat-04744",
      "an integer fragment Input with Flat is accepted",
      flatIntegerFragmentInput,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-Flat-04744",
      "a Flat decoration group on an integer fragment Input is accepted",
      groupFlatOnIntegerInput,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-Location-04915",
      "Location on variables without BuiltIn is accepted",
      richGraphics,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-Location-04915",
      "30 doubling shared struct types are walked once",
      doublingStructs,
      graphicsEnvironment
    ),
    accepted("VUID-StandaloneSpirv-Component-04920", "Component 3 is accepted", richGraphics, graphicsEnvironment),
    accepted(
      "VUID-StandaloneSpirv-OpVariable-06673",
      "a single PushConstant variable is accepted",
      richGraphics,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-OpEntryPoint-09658",
      "one Input BuiltIn is accepted",
      richGraphics,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-OpEntryPoint-09659",
      "one Output BuiltIn is accepted",
      richGraphics,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-None-04644",
      "an unused Output pointer type in a compute module is accepted",
      unusedOutputPointer,
      Validation.Environment.VulkanCompute
    )
  )

  brokenCases.foreach(broken =>
    test(broken.name) {
      assertEquals(violations(broken.source, broken.environment), broken.expected)
    }
  )

  acceptedCases.foreach(accepted =>
    test(accepted.name) {
      assertEquals(violations(accepted.source, accepted.environment), Vector.empty)
    }
  )

  test("every Vulkan rule has a broken and an accepted case") {
    val brokenRules     = brokenCases.flatMap(_.expected).toSet
    val acceptedRules   = acceptedCases.map(_.rule).toSet
    val missingBroken   = VulkanRuleTable.rules.map(_.id).filterNot(brokenRules).toVector
    val missingAccepted = VulkanRuleTable.rules.map(_.id).filterNot(acceptedRules).toVector
    assertEquals(missingBroken, Vector.empty[String])
    assertEquals(missingAccepted, Vector.empty[String])
  }

  test("walks survive self-containing types and ids above 0x7fffffff") {
    val huge   = Int.MinValue
    val name   = LiteralString.encode("main")
    val module = Module(
      Header(ISA.version, Word(0), Word(16), Word(0)),
      Vec(
        Instruction.MemoryModel(
          operand(OperandKind.AddressingModel, AddressingModel.Logical),
          operand(OperandKind.MemoryModel, MemoryModel.GLSL450)
        ),
        Instruction.EntryPoint(
          operand(OperandKind.ExecutionModel, ExecutionModel.Fragment),
          operand(OperandKind.IdRef, 12),
          Operand(OperandKind.LiteralString, Vec.nonEmpty(name.head, name.tail*)),
          Vec(operand(OperandKind.IdRef, 7))
        ),
        Instruction.ExecutionMode(
          operand(OperandKind.IdRef, 12),
          operand(OperandKind.ExecutionMode, ExecutionMode.OriginUpperLeft)
        ),
        Instruction.MemberDecorate(
          operand(OperandKind.IdRef, 2),
          operand(OperandKind.LiteralInteger, 0),
          operand(OperandKind.Decoration, Decoration.Flat)
        ),
        Instruction.TypeVoid(operand(OperandKind.IdResult, 10)),
        Instruction.TypeInt(
          operand(OperandKind.IdResult, 1),
          operand(OperandKind.LiteralInteger, 32),
          operand(OperandKind.LiteralInteger, 0)
        ),
        Instruction.TypeStruct(
          operand(OperandKind.IdResult, 2),
          Vec(operand(OperandKind.IdRef, 2), operand(OperandKind.IdRef, 1))
        ),
        Instruction.TypeArray(
          operand(OperandKind.IdResult, 3),
          operand(OperandKind.IdRef, 2),
          operand(OperandKind.IdRef, 1)
        ),
        Instruction.TypePointer(
          operand(OperandKind.IdResult, 4),
          operand(OperandKind.StorageClass, StorageClass.Input),
          operand(OperandKind.IdRef, 3)
        ),
        Instruction.TypePointer(
          operand(OperandKind.IdResult, 5),
          operand(OperandKind.StorageClass, StorageClass.UniformConstant),
          operand(OperandKind.IdRef, 3)
        ),
        Instruction.TypePointer(
          operand(OperandKind.IdResult, 6),
          operand(OperandKind.StorageClass, StorageClass.Uniform),
          operand(OperandKind.IdRef, 3)
        ),
        Instruction.TypeStruct(
          operand(OperandKind.IdResult, huge),
          Vec(operand(OperandKind.IdRef, 2), operand(OperandKind.IdRef, 1))
        ),
        Instruction.Variable(
          operand(OperandKind.IdResultType, 4),
          operand(OperandKind.IdResult, 7),
          operand(OperandKind.StorageClass, StorageClass.Input),
          None
        ),
        Instruction.Variable(
          operand(OperandKind.IdResultType, 5),
          operand(OperandKind.IdResult, 8),
          operand(OperandKind.StorageClass, StorageClass.UniformConstant),
          None
        ),
        Instruction.Variable(
          operand(OperandKind.IdResultType, 6),
          operand(OperandKind.IdResult, 9),
          operand(OperandKind.StorageClass, StorageClass.Uniform),
          None
        ),
        Instruction.TypeFunction(operand(OperandKind.IdResult, 11), operand(OperandKind.IdRef, 10), Vec.empty),
        Instruction.Function(
          operand(OperandKind.IdResultType, 10),
          operand(OperandKind.IdResult, 12),
          operand(OperandKind.FunctionControl, FunctionControl.None),
          operand(OperandKind.IdRef, 11)
        ),
        Instruction.Label(operand(OperandKind.IdResult, 13)),
        Instruction.Return(),
        Instruction.FunctionEnd()
      ),
      Endianness.Little
    )
    val found = VulkanCheck
      .violations(module, ModuleFacts.of(module), Validation.Environment.VulkanGraphics)
      .map(_.rule)
      .distinct
      .toVector
    assertEquals(found, Vector("VUID-StandaloneSpirv-UniformConstant-04655"))
  }
}
