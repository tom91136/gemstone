package net.kurobako.gemstone.isa.spirv

import assembly.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.graphics.VulkanDevice
import net.kurobako.gemstone.graphics.VulkanDeviceValue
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

  private val computeLocalSizeId =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionModeId %main LocalSizeId %uint_1 %uint_1 %uint_1
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%uint_1 = OpConstant %uint 1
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
       |OpExecutionMode %main LocalSize 1 1 1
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
       |OpExecutionMode %main LocalSize 1 1 1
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
       |OpExecutionMode %main LocalSize 1 1 1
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
       |OpExecutionMode %main LocalSize 1 1 1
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
       |OpExecutionMode %main LocalSize 1 1 1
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
       |OpExecutionMode %main LocalSize 1 1 1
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
       |OpExecutionMode %main LocalSize 1 1 1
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
       |OpExecutionMode %main LocalSize 1 1 1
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
       |OpExecutionMode %main LocalSize 1 1 1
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
       |OpExecutionMode %main LocalSize 1 1 1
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
       |OpExecutionMode %main LocalSize 1 1 1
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
       |OpExecutionMode %main LocalSize 1 1 1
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
       |OpDecorate %in Location 0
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

  private val componentThreeScalar =
    s"""$vulkan
       |OpEntryPoint Vertex %main "main" %in
       |OpDecorate %in Location 0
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

  private val twoPushConstants =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main" %a %b
       |OpExecutionMode %main LocalSize 1 1 1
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
       |OpExecutionMode %main LocalSize 1 1 1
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
       |OpExecutionMode %main LocalSize 1 1 1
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
       |OpExecutionMode %main LocalSize 1 1 1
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
       |OpDecorate %in Location 0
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
       |OpDecorate %in Location 0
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

  private def barrierModule(
      model: String,
      execution: Int,
      memory: Int,
      semantics: Int,
      localSize: Boolean = true,
      capabilities: String = ""
  ): String = {
    val mode =
      if (model == "GLCompute" && localSize) "OpExecutionMode %main LocalSize 1 1 1"
      else ""
    s"""${vulkanWith(capabilities)}
       |OpEntryPoint $model %main "main"
       |$mode
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%exec = OpConstant %uint $execution
       |%mem = OpConstant %uint $memory
       |%sem = OpConstant %uint $semantics
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpControlBarrier %exec %mem %sem
       |OpReturn
       |OpFunctionEnd""".stripMargin
  }

  private def groupModule(execution: Int, capabilities: String = ""): String =
    s"""${vulkanWith(capabilities)}
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%exec = OpConstant %uint $execution
       |%zero = OpConstant %uint 0
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%broadcast = OpGroupBroadcast %uint %exec %zero %zero
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val recursiveCall =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%call = OpFunctionCall %void %main
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val nonRecursiveCall =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%fn = OpTypeFunction %void
       |%helper = OpFunction %void None %fn
       |%hentry = OpLabel
       |OpReturn
       |OpFunctionEnd
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%call = OpFunctionCall %void %helper
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val wrongAddressing =
    """OpCapability Shader
       |%glsl = OpExtInstImport "GLSL.std.450"
       |OpMemoryModel Physical32 GLSL450
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val twoPushConstantUses =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |OpDecorate %block Block
       |OpMemberDecorate %block 0 Offset 0
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%block = OpTypeStruct %uint
       |%pc = OpTypePointer PushConstant %block
       |%member = OpTypePointer PushConstant %uint
       |%zero = OpConstant %uint 0
       |%one = OpVariable %pc PushConstant
       |%two = OpVariable %pc PushConstant
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%a = OpAccessChain %member %one %zero
       |%b = OpAccessChain %member %two %zero
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val onePushConstantUse =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |OpDecorate %block Block
       |OpMemberDecorate %block 0 Offset 0
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%block = OpTypeStruct %uint
       |%pc = OpTypePointer PushConstant %block
       |%member = OpTypePointer PushConstant %uint
       |%zero = OpConstant %uint 0
       |%one = OpVariable %pc PushConstant
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%a = OpAccessChain %member %one %zero
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private def atomicModule(constants: String, body: String): String =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%ptr = OpTypePointer Workgroup %uint
       |%var = OpVariable %ptr Workgroup
       |%scopeW = OpConstant %uint 2
       |%zero = OpConstant %uint 0
       |%one = OpConstant %uint 1
       |$constants
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |$body
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val atomicExchangeValid =
    atomicModule("%sem = OpConstant %uint 264", "%x = OpAtomicExchange %uint %ptr %scopeW %sem %one")
  private val atomicStoreValid =
    atomicModule("%sem = OpConstant %uint 260", "OpAtomicStore %ptr %scopeW %sem %one")
  private val atomicLoadValid =
    atomicModule("%sem = OpConstant %uint 258", "%x = OpAtomicLoad %uint %ptr %scopeW %sem")
  private val memoryBarrierValid =
    atomicModule("%sem = OpConstant %uint 264", "OpMemoryBarrier %scopeW %sem")
  private val compareExchangeValid =
    atomicModule(
      "%equal = OpConstant %uint 264\n       |%unequal = OpConstant %uint 258",
      "%x = OpAtomicCompareExchange %uint %ptr %scopeW %equal %unequal %one %zero"
    )

  private val pushConstantNotBlock =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main" %var
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%block = OpTypeStruct %uint
       |%ptr = OpTypePointer PushConstant %block
       |%var = OpVariable %ptr PushConstant
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val uniformNotBlock =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main" %var
       |OpExecutionMode %main LocalSize 1 1 1
       |OpDecorate %var DescriptorSet 0
       |OpDecorate %var Binding 0
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%block = OpTypeStruct %uint
       |%ptr = OpTypePointer Uniform %block
       |%var = OpVariable %ptr Uniform
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val missingDescriptor =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main" %var
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%img = OpTypeImage %float 2D 0 0 0 1 Unknown
       |%ptr = OpTypePointer UniformConstant %img
       |%var = OpVariable %ptr UniformConstant
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val inputAttachmentOnPrivate =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |OpDecorate %var InputAttachmentIndex 0
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%ptr = OpTypePointer Private %uint
       |%var = OpVariable %ptr Private
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val descriptorOnPrivate =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |OpDecorate %var DescriptorSet 0
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%ptr = OpTypePointer Private %uint
       |%var = OpVariable %ptr Private
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val boolInterface =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main" %var
       |OpExecutionMode %main LocalSize 1 1 1
       |OpDecorate %var Location 0
       |%void = OpTypeVoid
       |%bool = OpTypeBool
       |%ptr = OpTypePointer Input %bool
       |%var = OpVariable %ptr Input
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val untypedWorkgroupNoDataType =
    s"""$vulkan
       |OpCapability UntypedPointersKHR
       |OpExtension "SPV_KHR_untyped_pointers"
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%ptr = OpTypeUntypedPointerKHR Workgroup
       |%var = OpUntypedVariableKHR %ptr Workgroup
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val untypedUniformConstantNoDataType =
    s"""$vulkan
       |OpCapability UntypedPointersKHR
       |OpExtension "SPV_KHR_untyped_pointers"
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%ptr = OpTypeUntypedPointerKHR UniformConstant
       |%var = OpUntypedVariableKHR %ptr UniformConstant
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val untypedUniformConstantImage =
    s"""$vulkan
       |OpCapability UntypedPointersKHR
       |OpExtension "SPV_KHR_untyped_pointers"
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |OpDecorate %var DescriptorSet 0
       |OpDecorate %var Binding 0
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%img = OpTypeImage %float 2D 0 0 0 1 Unknown
       |%ptr = OpTypeUntypedPointerKHR UniformConstant
       |%var = OpUntypedVariableKHR %ptr UniformConstant %img
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val untypedWorkgroupWithDataType =
    s"""$vulkan
       |OpCapability UntypedPointersKHR
       |OpExtension "SPV_KHR_untyped_pointers"
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%int = OpTypeInt 32 0
       |%ptr = OpTypeUntypedPointerKHR Workgroup
       |%var = OpUntypedVariableKHR %ptr Workgroup %int
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val bfloat16Interface =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main" %var
       |OpExecutionMode %main LocalSize 1 1 1
       |OpDecorate %var Location 0
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32 BFloat16KHR
       |%ptr = OpTypePointer Input %float
       |%var = OpVariable %ptr Input
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val float8Interface =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main" %var
       |OpExecutionMode %main LocalSize 1 1 1
       |OpDecorate %var Location 0
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32 Float8E4M3EXT
       |%ptr = OpTypePointer Input %float
       |%var = OpVariable %ptr Input
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val samplerLoadFromPrivate =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%sampler = OpTypeSampler
       |%ptr = OpTypePointer Private %sampler
       |%var = OpVariable %ptr Private
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%loaded = OpLoad %sampler %var
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val imageLoadFromPrivate =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%img = OpTypeImage %float 2D 0 0 0 1 Unknown
       |%ptr = OpTypePointer Private %img
       |%var = OpVariable %ptr Private
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%loaded = OpLoad %img %var
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val accelerationStructureLoad =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main" %var
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%accel = OpTypeAccelerationStructureKHR
       |%ptr = OpTypePointer Workgroup %accel
       |%var = OpVariable %ptr Workgroup
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%loaded = OpLoad %accel %var
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val untypedPointerPrivate =
    s"""$vulkan
       |OpCapability UntypedPointersKHR
       |OpExtension "SPV_KHR_untyped_pointers"
       |%ptr = OpTypeUntypedPointerKHR Private""".stripMargin

  private val storeOpaque =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%img = OpTypeImage %float 2D 0 0 0 1 Unknown
       |%ptr = OpTypePointer Function %img
       |%var = OpVariable %ptr Function
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%value = OpUndef %img
       |OpStore %var %value
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val storeUniformBlock =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |OpDecorate %block Block
       |OpMemberDecorate %block 0 Offset 0
       |OpDecorate %var DescriptorSet 0
       |OpDecorate %var Binding 0
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%block = OpTypeStruct %uint
       |%ptr = OpTypePointer Uniform %block
       |%var = OpVariable %ptr Uniform
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%value = OpUndef %block
       |OpStore %var %value
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val privateRuntimeArray =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%rta = OpTypeRuntimeArray %uint
       |%ptr = OpTypePointer Private %rta
       |%var = OpVariable %ptr Private
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val storageBufferRuntimeArray =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main" %var
       |OpExecutionMode %main LocalSize 1 1 1
       |OpDecorate %block Block
       |OpDecorate %rta ArrayStride 4
       |OpMemberDecorate %block 0 Offset 0
       |OpDecorate %var DescriptorSet 0
       |OpDecorate %var Binding 0
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%rta = OpTypeRuntimeArray %uint
       |%block = OpTypeStruct %rta
       |%ptr = OpTypePointer StorageBuffer %block
       |%var = OpVariable %ptr StorageBuffer
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%length = OpArrayLength %uint %var 0
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val arrayLengthUniform =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main" %var
       |OpExecutionMode %main LocalSize 1 1 1
       |OpDecorate %block Block
       |OpDecorate %rta ArrayStride 4
       |OpMemberDecorate %block 0 Offset 0
       |OpMemberDecorate %block 1 Offset 0
       |OpDecorate %var DescriptorSet 0
       |OpDecorate %var Binding 0
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%rta = OpTypeRuntimeArray %uint
       |%block = OpTypeStruct %uint %rta
       |%ptr = OpTypePointer Uniform %block
       |%var = OpVariable %ptr Uniform
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%length = OpArrayLength %uint %var 1
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val structWithOpaque =
    s"""$vulkan
       |%float = OpTypeFloat 32
       |%img = OpTypeImage %float 2D 0 0 0 1 Unknown
       |%block = OpTypeStruct %img""".stripMargin

  private val atomicPrivatePointer =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%scopeW = OpConstant %uint 2
       |%sem = OpConstant %uint 264
       |%one = OpConstant %uint 1
       |%ptr = OpTypePointer Private %uint
       |%var = OpVariable %ptr Private
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%x = OpAtomicExchange %uint %var %scopeW %sem %one
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val ptrAccessChainFunction =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%zero = OpConstant %uint 0
       |%ptr = OpTypePointer Function %uint
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%var = OpVariable %ptr Function
       |%chain = OpPtrAccessChain %ptr %var %zero
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val ptrAccessChainWorkgroup =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%zero = OpConstant %uint 0
       |%ptr = OpTypePointer Workgroup %uint
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%var = OpVariable %ptr Workgroup
       |%chain = OpPtrAccessChain %ptr %var %zero
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val ptrAccessChainStorageBuffer =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main" %var
       |OpExecutionMode %main LocalSize 1 1 1
       |OpDecorate %block Block
       |OpMemberDecorate %block 0 Offset 0
       |OpDecorate %var DescriptorSet 0
       |OpDecorate %var Binding 0
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%zero = OpConstant %uint 0
       |%block = OpTypeStruct %uint
       |%ptr = OpTypePointer StorageBuffer %block
       |%var = OpVariable %ptr StorageBuffer
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%chain = OpPtrAccessChain %ptr %var %zero
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val ptrAccessChainWorkgroupVariablePointers =
    ptrAccessChainWorkgroup.replace(
      "OpCapability Shader",
      "OpCapability Shader\nOpCapability VariablePointers"
    )

  private val ptrAccessChainStorageBufferVariablePointers =
    ptrAccessChainStorageBuffer.replace(
      "OpCapability Shader",
      "OpCapability Shader\nOpCapability VariablePointers"
    )

  private val descriptorLoads =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main" %image %sampler %accelVar
       |OpExecutionMode %main LocalSize 1 1 1
       |OpDecorate %image DescriptorSet 0
       |OpDecorate %image Binding 0
       |OpDecorate %sampler DescriptorSet 0
       |OpDecorate %sampler Binding 1
       |OpDecorate %accelVar DescriptorSet 0
       |OpDecorate %accelVar Binding 2
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%img = OpTypeImage %float 2D 0 0 0 1 Unknown
       |%samplerType = OpTypeSampler
       |%accel = OpTypeAccelerationStructureKHR
       |%imgPtr = OpTypePointer UniformConstant %img
       |%samplerPtr = OpTypePointer UniformConstant %samplerType
       |%accelPtr = OpTypePointer UniformConstant %accel
       |%image = OpVariable %imgPtr UniformConstant
       |%sampler = OpVariable %samplerPtr UniformConstant
       |%accelVar = OpVariable %accelPtr UniformConstant
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%loadedImage = OpLoad %img %image
       |%loadedSampler = OpLoad %samplerType %sampler
       |%loadedAccel = OpLoad %accel %accelVar
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private def imageModule(
      imageType: String = "%img = OpTypeImage %float 2D 0 0 0 1 Unknown",
      extraDecorations: String = "",
      extraTypes: String = "",
      extraVariables: String = "",
      extraConstants: String = "",
      body: String = "",
      capabilities: String = "",
      extensions: String = ""
  ): String =
    s"""${vulkanWith(capabilities, extensions)}
       |OpEntryPoint GLCompute %main "main" %image
       |OpExecutionMode %main LocalSize 1 1 1
       |OpDecorate %image DescriptorSet 0
       |OpDecorate %image Binding 0
       |$extraDecorations
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%uint = OpTypeInt 32 0
       |%int = OpTypeInt 32 1
       |%v2int = OpTypeVector %int 2
       |%v4float = OpTypeVector %float 4
       |$imageType
       |%ptr = OpTypePointer UniformConstant %img
       |%image = OpVariable %ptr UniformConstant
       |$extraTypes
       |$extraVariables
       |%intZero = OpConstant %int 0
       |%zero = OpConstant %uint 0
       |%scopeW = OpConstant %uint 2
       |%one = OpConstant %uint 1
       |%floatOne = OpConstant %float 1
       |%zero2 = OpConstantComposite %v2int %intZero %intZero
       |$extraConstants
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |$body
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val samplerTypes =
    """|%samplerType = OpTypeSampler
       |%samplerPtr = OpTypePointer UniformConstant %samplerType
       |%sampledType = OpTypeSampledImage %img""".stripMargin

  private val samplerDecorations =
    """|OpDecorate %sampler DescriptorSet 0
       |OpDecorate %sampler Binding 1""".stripMargin

  private val samplerVariable = "%sampler = OpVariable %samplerPtr UniformConstant"

  private val sampledValue =
    """|%loadedImage = OpLoad %img %image
       |%loadedSampler = OpLoad %samplerType %sampler
       |%sampledValue = OpSampledImage %sampledType %loadedImage %loadedSampler""".stripMargin

  private def sampledModule(
      imageType: String = "%img = OpTypeImage %float 2D 0 0 0 1 Unknown",
      extraConstants: String = "",
      after: String = ""
  ): String =
    imageModule(
      imageType = imageType,
      extraDecorations = samplerDecorations,
      extraTypes = samplerTypes,
      extraVariables = samplerVariable,
      extraConstants = extraConstants,
      body = if (after.isEmpty) sampledValue else sampledValue + "\n       |" + after
    )

  private val storageImageType = "%img = OpTypeImage %float 2D 0 0 0 2 Unknown"

  private val sampledImageValid = sampledModule()

  private val sampledImageStorage = sampledModule(imageType = storageImageType)

  private val imageFormatMismatch = imageModule(
    imageType = "%img = OpTypeImage %float 2D 0 0 0 1 R32ui"
  )

  private val imageFormatSignExtend = imageModule(
    imageType = "%img = OpTypeImage %uint 2D 0 0 0 1 R32i",
    extraTypes = "%v4uint = OpTypeVector %uint 4",
    body = """|%loaded = OpLoad %img %image
              |%fetched = OpImageFetch %v4uint %loaded %zero2 SignExtend""".stripMargin
  )

  private val imageFormatSignExtendMismatch = imageModule(
    imageType = "%img = OpTypeImage %uint 2D 0 0 0 1 Rgba32ui",
    extraTypes = "%v4uint = OpTypeVector %uint 4",
    body = """|%loaded = OpLoad %img %image
              |%fetched = OpImageFetch %v4uint %loaded %zero2 SignExtend""".stripMargin
  )

  private val texelPointerAtomic = imageModule(
    imageType = "%img = OpTypeImage %float 2D 0 0 0 2 Rgba32f",
    extraTypes = "%imagePtr = OpTypePointer Image %float",
    extraConstants = "%sem = OpConstant %uint 264",
    body = """|%loaded = OpLoad %img %image
              |%texel = OpImageTexelPointer %imagePtr %loaded %zero2 %zero
              |%x = OpAtomicExchange %float %texel %scopeW %sem %floatOne""".stripMargin
  )

  private val texelPointerAtomicValid = imageModule(
    imageType = "%img = OpTypeImage %float 2D 0 0 0 2 R32f",
    extraTypes = "%imagePtr = OpTypePointer Image %float",
    extraConstants = "%sem = OpConstant %uint 264",
    body = """|%loaded = OpLoad %img %image
              |%texel = OpImageTexelPointer %imagePtr %loaded %zero2 %zero
              |%x = OpAtomicExchange %float %texel %scopeW %sem %floatOne""".stripMargin
  )

  private val untypedTexelPointer = imageModule(
    imageType = "%img = OpTypeImage %float 2D 0 0 0 2 Rgba32f",
    extraTypes = "%imagePtr = OpTypePointer Image %float",
    extraConstants = "%sem = OpConstant %uint 264",
    body = """|%loaded = OpLoad %img %image
              |%texel = OpUntypedImageTexelPointerEXT %imagePtr %img %loaded %zero2 %zero
              |%x = OpAtomicExchange %float %texel %scopeW %sem %floatOne""".stripMargin,
    capabilities = "OpCapability UntypedPointersKHR",
    extensions = "OpExtension \"SPV_KHR_untyped_pointers\""
  )

  private val untypedTexelPointerValid = imageModule(
    imageType = "%img = OpTypeImage %float 2D 0 0 0 2 R32f",
    extraTypes = "%imagePtr = OpTypePointer Image %float",
    extraConstants = "%sem = OpConstant %uint 264",
    body = """|%loaded = OpLoad %img %image
              |%texel = OpUntypedImageTexelPointerEXT %imagePtr %img %loaded %zero2 %zero
              |%x = OpAtomicExchange %float %texel %scopeW %sem %floatOne""".stripMargin,
    capabilities = "OpCapability UntypedPointersKHR",
    extensions = "OpExtension \"SPV_KHR_untyped_pointers\""
  )

  private val imageQueryStorage = imageModule(
    imageType = storageImageType,
    body = "%loaded = OpLoad %img %image\n       |%query = OpImageQuerySizeLod %v2int %loaded %zero"
  )

  private val imageQuerySampled = imageModule(
    body = "%loaded = OpLoad %img %image\n       |%query = OpImageQuerySizeLod %v2int %loaded %zero"
  )

  private val subpassImageType = "%img = OpTypeImage %float SubpassData 0 0 0 2 Unknown"

  private val subpassArrayed = imageModule(
    imageType = "%img = OpTypeImage %float SubpassData 0 1 0 2 Unknown"
  )

  private val subpassCoordinates = imageModule(
    imageType = subpassImageType,
    extraConstants = "%intOne = OpConstant %int 1\n       |%one2 = OpConstantComposite %v2int %intOne %intOne",
    body = "%loaded = OpLoad %img %image\n       |%read = OpImageRead %v4float %loaded %one2"
  )

  private val subpassZeroCoordinates = imageModule(
    imageType = subpassImageType,
    body = "%loaded = OpLoad %img %image\n       |%read = OpImageRead %v4float %loaded %zero2"
  )

  private val imageOffsetStorage = sampledModule(
    imageType = storageImageType,
    extraConstants = "%offset = OpConstant %int 1",
    after = "%sample = OpImageSampleImplicitLod %v4float %sampledValue %zero2 Offset %offset"
  )

  private val imageOffsetSampled = sampledModule(
    extraConstants = "%offset = OpConstant %int 1",
    after = "%sample = OpImageSampleImplicitLod %v4float %sampledValue %zero2 Offset %offset"
  )

  private val gatherComponentNotConstant = imageModule(
    extraDecorations = samplerDecorations,
    extraTypes = samplerTypes + "\n       |%componentPtr = OpTypePointer Private %int",
    extraVariables = samplerVariable + "\n       |%componentVar = OpVariable %componentPtr Private",
    body = sampledValue +
      "\n       |%loadedComponent = OpLoad %int %componentVar\n       |%gather = OpImageGather %v4float %sampledValue %zero2 %loadedComponent"
  )

  private val gatherComponentConstant =
    sampledModule(after = "%gather = OpImageGather %v4float %sampledValue %zero2 %intZero")

  private val dref3D = sampledModule(
    imageType = "%img = OpTypeImage %float 3D 1 0 0 1 Unknown",
    after = "%gather = OpImageDrefGather %v4float %sampledValue %zero2 %floatOne"
  )

  private val dref2D = sampledModule(
    imageType = "%img = OpTypeImage %float 2D 1 0 0 1 Unknown",
    after = "%gather = OpImageDrefGather %v4float %sampledValue %zero2 %floatOne"
  )

  private val imageReadNotFour = imageModule(
    imageType = storageImageType,
    body = "%loaded = OpLoad %img %image\n       |%read = OpImageRead %float %loaded %zero2"
  )

  private val imageReadFour = imageModule(
    imageType = storageImageType,
    body = "%loaded = OpLoad %img %image\n       |%read = OpImageRead %v4float %loaded %zero2"
  )

  private def interfaceModule(
      model: String,
      interface: String = "",
      decorations: String = "",
      types: String = "",
      constants: String = "",
      body: String = ""
  ): String =
    s"""$vulkan
       |OpEntryPoint $model %main "main" $interface
       |${if (model == "Fragment") "OpExecutionMode %main OriginUpperLeft" else ""}
       |$decorations
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%uint = OpTypeInt 32 0
       |%v4 = OpTypeVector %float 4
       |%v2 = OpTypeVector %float 2
       |$types
       |$constants
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |$body
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val structTypes =
    """|%struct = OpTypeStruct %v4
       |%inPtr = OpTypePointer Input %struct
       |%in = OpVariable %inPtr Input""".stripMargin

  private val geometryStreamOutputs =
    s"""${vulkanWith("OpCapability Geometry\nOpCapability GeometryStreams")}
       |OpEntryPoint Geometry %main "main" %out0 %out1
       |OpExecutionMode %main Triangles
       |OpExecutionMode %main OutputPoints
       |OpExecutionMode %main OutputVertices 1
       |OpDecorate %out0 Location 1
       |OpDecorate %out0 Stream 0
       |OpDecorate %out1 Location 1
       |OpDecorate %out1 Stream 1
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%outPtr = OpTypePointer Output %float
       |%out0 = OpVariable %outPtr Output
       |%out1 = OpVariable %outPtr Output
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val missingLocationVector = interfaceModule(
    "Vertex",
    interface = "%in",
    types = "%inPtr = OpTypePointer Input %v4\n       |%in = OpVariable %inPtr Input"
  )

  private val missingLocationStruct = interfaceModule("Vertex", interface = "%in", types = structTypes)

  private val memberLocationWithVariableLocation = interfaceModule(
    "Vertex",
    interface = "%in",
    decorations = """|OpDecorate %in Location 0
                     |OpMemberDecorate %struct 0 Location 0""".stripMargin,
    types = structTypes
  )

  private val structWithVariableLocation = interfaceModule(
    "Vertex",
    interface = "%in",
    decorations = "OpDecorate %in Location 0",
    types = structTypes
  )

  private val blockStructWithMemberLocation = interfaceModule(
    "Vertex",
    interface = "%in",
    decorations = """|OpDecorate %struct Block
                     |OpMemberDecorate %struct 0 Location 0""".stripMargin,
    types = structTypes
  )

  private val blockStructWithoutMemberLocation = interfaceModule(
    "Vertex",
    interface = "%in",
    decorations = "OpDecorate %struct Block",
    types = structTypes
  )

  private val componentOnMatrix = interfaceModule(
    "Vertex",
    interface = "%in",
    decorations = """|OpDecorate %in Location 0
                     |OpDecorate %in Component 0""".stripMargin,
    types = """|%matrix = OpTypeMatrix %v4 2
               |%inPtr = OpTypePointer Input %matrix
               |%in = OpVariable %inPtr Input""".stripMargin
  )

  private val componentTooWide = interfaceModule(
    "Vertex",
    interface = "%in",
    decorations = """|OpDecorate %in Location 0
                     |OpDecorate %in Component 1""".stripMargin,
    types = "%inPtr = OpTypePointer Input %v4\n       |%in = OpVariable %inPtr Input"
  )

  private val floatVectorInput =
    "%inPtr = OpTypePointer Input %v2\n       |%in = OpVariable %inPtr Input"

  private val componentValid = interfaceModule(
    "Vertex",
    interface = "%in",
    decorations = """|OpDecorate %in Location 0
                     |OpDecorate %in Component 0""".stripMargin,
    types = floatVectorInput
  )

  private val doubleScalarInput =
    """|%double = OpTypeFloat 64
       |%inPtr = OpTypePointer Input %double
       |%in = OpVariable %inPtr Input""".stripMargin

  private val doubleVectorInput =
    """|%double = OpTypeFloat 64
       |%dv2 = OpTypeVector %double 2
       |%inPtr = OpTypePointer Input %dv2
       |%in = OpVariable %inPtr Input""".stripMargin

  private val component64TooWide = interfaceModule(
    "Vertex",
    interface = "%in",
    decorations = """|OpDecorate %in Location 0
                     |OpDecorate %in Component 2""".stripMargin,
    types = doubleVectorInput
  )

  private val component64Value = interfaceModule(
    "Vertex",
    interface = "%in",
    decorations = """|OpDecorate %in Location 0
                     |OpDecorate %in Component 1""".stripMargin,
    types = doubleScalarInput
  )

  private val component64Vector = interfaceModule(
    "Vertex",
    interface = "%in",
    decorations = """|OpDecorate %in Location 0
                     |OpDecorate %in Component 0""".stripMargin,
    types = """|%double = OpTypeFloat 64
               |%dv3 = OpTypeVector %double 3
               |%inPtr = OpTypePointer Input %dv3
               |%in = OpVariable %inPtr Input""".stripMargin
  )

  private val component64VectorValid = interfaceModule(
    "Vertex",
    interface = "%in",
    decorations = """|OpDecorate %in Location 0
                     |OpDecorate %in Component 0""".stripMargin,
    types = doubleVectorInput
  )

  private val componentArrayOfArraysInput = interfaceModule(
    "Vertex",
    interface = "%in",
    decorations = """|OpDecorate %in Location 0
                     |OpDecorate %in Component 0""".stripMargin,
    types = """|%len = OpConstant %uint 2
               |%arr = OpTypeArray %v4 %len
               |%arr2 = OpTypeArray %arr %len
               |%inPtr = OpTypePointer Input %arr2
               |%in = OpVariable %inPtr Input""".stripMargin
  )

  private val componentArrayOfArraysOutput = interfaceModule(
    "Vertex",
    interface = "%out",
    decorations = """|OpDecorate %out Location 0
                     |OpDecorate %out Component 0""".stripMargin,
    types = """|%len = OpConstant %uint 2
               |%arr = OpTypeArray %v4 %len
               |%arr2 = OpTypeArray %arr %len
               |%outPtr = OpTypePointer Output %arr2
               |%out = OpVariable %outPtr Output""".stripMargin
  )

  private val overlappingVertexInputs = interfaceModule(
    "Vertex",
    interface = "%a %b",
    decorations = """|OpDecorate %a Location 0
                     |OpDecorate %b Location 0
                     |OpDecorate %b Component 2""".stripMargin,
    types = """|%aPtr = OpTypePointer Input %v4
               |%bPtr = OpTypePointer Input %v2
               |%a = OpVariable %aPtr Input
               |%b = OpVariable %bPtr Input""".stripMargin
  )

  private val overlappingVertexOutputs = interfaceModule(
    "Vertex",
    interface = "%a %b",
    decorations = """|OpDecorate %a Location 0
                     |OpDecorate %b Location 0
                     |OpDecorate %b Component 2""".stripMargin,
    types = """|%aPtr = OpTypePointer Output %v4
               |%bPtr = OpTypePointer Output %v2
               |%a = OpVariable %aPtr Output
               |%b = OpVariable %bPtr Output""".stripMargin
  )

  private val overlappingFragmentInputs = interfaceModule(
    "Fragment",
    interface = "%a %b",
    decorations = """|OpDecorate %a Location 0
                     |OpDecorate %b Location 0
                     |OpDecorate %b Component 2""".stripMargin,
    types = """|%aPtr = OpTypePointer Input %v4
               |%bPtr = OpTypePointer Input %v2
               |%a = OpVariable %aPtr Input
               |%b = OpVariable %bPtr Input""".stripMargin
  )

  private val overlappingFragmentOutputs = interfaceModule(
    "Fragment",
    interface = "%a %b",
    decorations = """|OpDecorate %a Location 0
                     |OpDecorate %a Index 0
                     |OpDecorate %b Location 0
                     |OpDecorate %b Index 0
                     |OpDecorate %b Component 2""".stripMargin,
    types = """|%aPtr = OpTypePointer Output %v4
               |%bPtr = OpTypePointer Output %v2
               |%a = OpVariable %aPtr Output
               |%b = OpVariable %bPtr Output""".stripMargin
  )

  private val dualSourceFragmentOutputs = interfaceModule(
    "Fragment",
    interface = "%a %b",
    decorations = """|OpDecorate %a Location 0
                     |OpDecorate %a Index 0
                     |OpDecorate %b Location 0
                     |OpDecorate %b Index 1""".stripMargin,
    types = """|%aPtr = OpTypePointer Output %v4
               |%bPtr = OpTypePointer Output %v4
               |%a = OpVariable %aPtr Output
               |%b = OpVariable %bPtr Output""".stripMargin
  )

  private val meshPerVertexOutputs =
    """OpCapability MeshShadingEXT
      |OpExtension "SPV_EXT_mesh_shader"
      |OpMemoryModel Logical GLSL450
      |OpEntryPoint MeshEXT %1 "main" %2 %3
      |OpExecutionModeId %1 LocalSizeId %uint_1 %uint_1 %uint_1
      |OpExecutionMode %1 OutputVertices 3
      |OpExecutionMode %1 OutputPrimitivesEXT 1
      |OpExecutionMode %1 OutputTrianglesEXT
      |OpDecorate %2 Location 1
      |OpDecorate %3 Location 0
      |%void = OpTypeVoid
      |%6 = OpTypeFunction %void
      |%uint = OpTypeInt 32 0
      |%uint_1 = OpConstant %uint 1
      |%uint_3 = OpConstant %uint 3
      |%_arr_uint_uint_3 = OpTypeArray %uint %uint_3
      |%_ptr_Output__arr_uint_uint_3 = OpTypePointer Output %_arr_uint_uint_3
      |%2 = OpVariable %_ptr_Output__arr_uint_uint_3 Output
      |%int = OpTypeInt 32 1
      |%int_0 = OpConstant %int 0
      |%_ptr_Output_uint = OpTypePointer Output %uint
      |%float = OpTypeFloat 32
      |%v4float = OpTypeVector %float 4
      |%_arr_v4float_uint_3 = OpTypeArray %v4float %uint_3
      |%_ptr_Output__arr_v4float_uint_3 = OpTypePointer Output %_arr_v4float_uint_3
      |%3 = OpVariable %_ptr_Output__arr_v4float_uint_3 Output
      |%float_0 = OpConstant %float 0
      |%19 = OpConstantComposite %v4float %float_0 %float_0 %float_0 %float_0
      |%_ptr_Output_v4float = OpTypePointer Output %v4float
      |%1 = OpFunction %void None %6
      |%21 = OpLabel
      |%22 = OpAccessChain %_ptr_Output_uint %2 %int_0
      |OpStore %22 %uint_1
      |%23 = OpAccessChain %_ptr_Output_v4float %3 %int_0
      |OpStore %23 %19
      |OpSetMeshOutputsEXT %uint_3 %uint_1
      |OpReturn
      |OpFunctionEnd""".stripMargin

  private val patchAndNonPatchOutputs =
    s"""${vulkanWith("OpCapability Tessellation")}
       |OpEntryPoint TessellationControl %main "main" %a %b
       |OpExecutionMode %main OutputVertices 4
       |OpDecorate %a Location 0
       |OpDecorate %b Patch
       |OpDecorate %b Location 0
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%uint = OpTypeInt 32 0
       |%uint4 = OpConstant %uint 4
       |%arr = OpTypeArray %float %uint4
       |%aPtr = OpTypePointer Output %arr
       |%bPtr = OpTypePointer Output %float
       |%a = OpVariable %aPtr Output
       |%b = OpVariable %bPtr Output
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val interpolationConflict = interfaceModule(
    "Fragment",
    interface = "%a %b",
    decorations = """|OpDecorate %a Location 0
                     |OpDecorate %b Location 0
                     |OpDecorate %b Component 2
                     |OpDecorate %b Flat""".stripMargin,
    types = """|%aPtr = OpTypePointer Input %v2
               |%bPtr = OpTypePointer Input %v2
               |%a = OpVariable %aPtr Input
               |%b = OpVariable %bPtr Input""".stripMargin
  )

  private val perVertexVertexInput = interfaceModule(
    "Vertex",
    interface = "%in",
    decorations = """|OpDecorate %in Location 0
                     |OpDecorate %in PerVertexKHR""".stripMargin,
    types = "%inPtr = OpTypePointer Input %v4\n       |%in = OpVariable %inPtr Input"
  )

  private val perVertexFragmentInputNonArray = interfaceModule(
    "Fragment",
    interface = "%in",
    decorations = """|OpDecorate %in Location 0
                     |OpDecorate %in PerVertexKHR""".stripMargin,
    types = "%inPtr = OpTypePointer Input %v4\n       |%in = OpVariable %inPtr Input"
  )

  private val perVertexFragmentInputArray = interfaceModule(
    "Fragment",
    interface = "%in",
    decorations = """|OpDecorate %in Location 0
                     |OpDecorate %in PerVertexKHR""".stripMargin,
    types = """|%len = OpConstant %uint 3
               |%arr = OpTypeArray %v4 %len
               |%inPtr = OpTypePointer Input %arr
               |%in = OpVariable %inPtr Input""".stripMargin
  )

  private def groupBallotModule(operation: String): String =
    s"""${vulkanWith("OpCapability GroupNonUniformBallot")}
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%exec = OpConstant %uint 3
       |%value = OpConstant %uint 0
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%x = OpGroupNonUniformBallotBitCount %uint %exec $operation %value
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private def specConstantArrayModule(storageClass: String): String =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main" %var
       |OpExecutionMode %main LocalSize 1 1 1
       |OpDecorate %block Block
       |OpMemberDecorate %block 0 Offset 0
       |${if (storageClass == "Function") "" else "OpDecorate %var DescriptorSet 0\n       |OpDecorate %var Binding 0"}
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%length = OpSpecConstant %uint 4
       |%arr = OpTypeArray %uint %length
       |OpDecorate %arr ArrayStride 4
       |%block = OpTypeStruct %arr
       |%ptr = OpTypePointer $storageClass %block
       |%var = OpVariable %ptr $storageClass
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private def specConstantVectorModule(storageClass: String): String =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main" %var
       |OpExecutionMode %main LocalSize 1 1 1
       |OpDecorate %block Block
       |OpMemberDecorate %block 0 Offset 0
       |${if (storageClass == "Function") "" else "OpDecorate %var DescriptorSet 0\n       |OpDecorate %var Binding 0"}
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%float = OpTypeFloat 32
       |%length = OpSpecConstant %uint 4
       |%vec = OpTypeVectorIdEXT %float %length
       |%block = OpTypeStruct %vec
       |%ptr = OpTypePointer $storageClass %block
       |%var = OpVariable %ptr $storageClass
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private def descriptorArrayModule(
      storageClass: String,
      prelude: String,
      globalIndex: String,
      bodyIndex: String
  ): String =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main" %var
       |OpExecutionMode %main LocalSize 1 1 1
       |OpDecorate %var DescriptorSet 0
       |OpDecorate %var Binding 0
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%float = OpTypeFloat 32
       |%indexPtr = OpTypePointer Private %uint
       |%indexVar = OpVariable %indexPtr Private
       |$prelude
       |%len = OpConstant %uint 4
       |%arr = OpTypeArray %element %len
       |%ptr = OpTypePointer $storageClass %arr
       |%var = OpVariable %ptr $storageClass
       |$globalIndex
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |$bodyIndex
       |%chain = OpAccessChain %elementPtr %var %index
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val uniformBufferArrayPrelude =
    """|OpDecorate %element Block
       |OpMemberDecorate %element 0 Offset 0
       |%element = OpTypeStruct %uint
       |%elementPtr = OpTypePointer Uniform %uint""".stripMargin

  private val sampledImageArrayPrelude =
    """|%img = OpTypeImage %float 2D 0 0 0 1 Unknown
       |%element = OpTypeSampledImage %img
       |%elementPtr = OpTypePointer UniformConstant %element""".stripMargin

  private val storageImageArrayPrelude =
    """|%element = OpTypeImage %float 2D 0 0 0 2 Unknown
       |%elementPtr = OpTypePointer UniformConstant %element""".stripMargin

  private val inputAttachmentArrayPrelude =
    """|OpDecorate %var InputAttachmentIndex 0
       |%element = OpTypeImage %float SubpassData 0 0 0 2 Unknown
       |%elementPtr = OpTypePointer UniformConstant %element""".stripMargin

  private val uniformTexelArrayPrelude =
    """|%element = OpTypeImage %float Buffer 0 0 0 1 Unknown
       |%elementPtr = OpTypePointer UniformConstant %element""".stripMargin

  private val storageTexelArrayPrelude =
    """|%element = OpTypeImage %float Buffer 0 0 0 2 Unknown
       |%elementPtr = OpTypePointer UniformConstant %element""".stripMargin

  private val storageBufferArrayPrelude =
    """|OpDecorate %element Block
       |OpMemberDecorate %element 0 Offset 0
       |%element = OpTypeStruct %uint
       |%elementPtr = OpTypePointer StorageBuffer %uint""".stripMargin

  private val dynamicIndex  = ("", "%index = OpLoad %uint %indexVar")
  private val constantIndex = ("%index = OpConstant %uint 0", "")

  private def outputBlockModule(memberDecorations: String, members: String): String =
    s"""$vulkan
       |OpEntryPoint Vertex %main "main" %var
       |OpDecorate %block Block
       |$memberDecorations
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%double = OpTypeFloat 64
       |%short = OpTypeInt 16 0
       |%block = OpTypeStruct $members
       |%ptr = OpTypePointer Output %block
       |%var = OpVariable %ptr Output
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val offset64Misaligned = outputBlockModule(
    """|OpMemberDecorate %block 0 Offset 0
       |OpMemberDecorate %block 0 Location 0
       |OpMemberDecorate %block 1 Offset 4
       |OpMemberDecorate %block 1 Location 1
       |OpMemberDecorate %block 2 Offset 12
       |OpMemberDecorate %block 2 Location 2""".stripMargin,
    "%float %double %float"
  )

  private val offset32Misaligned = outputBlockModule(
    """|OpMemberDecorate %block 0 Offset 2
       |OpMemberDecorate %block 0 Location 0""".stripMargin,
    "%float"
  )

  private val offset16BitMember = outputBlockModule(
    """|OpMemberDecorate %block 0 Offset 0
       |OpMemberDecorate %block 0 Location 0""".stripMargin,
    "%short"
  )

  private val offsetBlockSizeOdd = outputBlockModule(
    """|OpMemberDecorate %block 0 Offset 0
       |OpMemberDecorate %block 0 Location 0
       |OpMemberDecorate %block 1 Offset 8
       |OpMemberDecorate %block 1 Location 1""".stripMargin,
    "%double %float"
  )

  private val offsetFirstMemberMisaligned = outputBlockModule(
    """|OpMemberDecorate %block 0 Offset 4
       |OpMemberDecorate %block 0 Location 0
       |OpMemberDecorate %block 1 Offset 8
       |OpMemberDecorate %block 1 Location 1""".stripMargin,
    "%float %double"
  )

  private val offsetValid = outputBlockModule(
    """|OpMemberDecorate %block 0 Offset 0
       |OpMemberDecorate %block 0 Location 0
       |OpMemberDecorate %block 1 Offset 8
       |OpMemberDecorate %block 1 Location 1
       |OpMemberDecorate %block 2 Offset 12
       |OpMemberDecorate %block 2 Location 2""".stripMargin,
    "%double %float %float"
  )

  private val xfbValid = outputBlockModule(
    """|OpMemberDecorate %block 0 Offset 0
       |OpMemberDecorate %block 0 Location 0
       |OpMemberDecorate %block 0 XfbBuffer 0
       |OpMemberDecorate %block 0 XfbStride 16
       |OpMemberDecorate %block 1 Offset 4
       |OpMemberDecorate %block 1 Location 1
       |OpMemberDecorate %block 1 XfbBuffer 0
       |OpMemberDecorate %block 1 XfbStride 16""".stripMargin,
    "%float %float"
  )

  private val xfbMissingOffset = outputBlockModule(
    """|OpMemberDecorate %block 0 Location 0
       |OpMemberDecorate %block 0 XfbBuffer 0
       |OpMemberDecorate %block 0 XfbStride 16""".stripMargin,
    "%float"
  )

  private val xfbStrideMismatch = outputBlockModule(
    """|OpMemberDecorate %block 0 Offset 0
       |OpMemberDecorate %block 0 Location 0
       |OpMemberDecorate %block 0 XfbBuffer 0
       |OpMemberDecorate %block 0 XfbStride 16
       |OpMemberDecorate %block 1 Offset 4
       |OpMemberDecorate %block 1 Location 1
       |OpMemberDecorate %block 1 XfbBuffer 0
       |OpMemberDecorate %block 1 XfbStride 8""".stripMargin,
    "%float %float"
  )

  private val xfbStreamMismatch = outputBlockModule(
    """|OpMemberDecorate %block 0 Offset 0
       |OpMemberDecorate %block 0 Location 0
       |OpMemberDecorate %block 0 XfbBuffer 0
       |OpMemberDecorate %block 0 XfbStride 16
       |OpMemberDecorate %block 0 Stream 0
       |OpMemberDecorate %block 1 Offset 4
       |OpMemberDecorate %block 1 Location 1
       |OpMemberDecorate %block 1 XfbBuffer 0
       |OpMemberDecorate %block 1 XfbStride 16
       |OpMemberDecorate %block 1 Stream 1""".stripMargin,
    "%float %float"
  )

  private val xfbOverlap = outputBlockModule(
    """|OpMemberDecorate %block 0 Offset 0
       |OpMemberDecorate %block 0 Location 0
       |OpMemberDecorate %block 0 XfbBuffer 0
       |OpMemberDecorate %block 0 XfbStride 16
       |OpMemberDecorate %block 1 Offset 0
       |OpMemberDecorate %block 1 Location 1
       |OpMemberDecorate %block 1 XfbBuffer 0
       |OpMemberDecorate %block 1 XfbStride 16""".stripMargin,
    "%float %float"
  )

  private val xfbMemberInconsistent =
    s"""$vulkan
       |OpEntryPoint Vertex %main "main" %var
       |OpDecorate %block Block
       |OpDecorate %var XfbBuffer 0
       |OpDecorate %var XfbStride 16
       |OpMemberDecorate %block 0 Offset 0
       |OpMemberDecorate %block 0 Location 0
       |OpMemberDecorate %block 1 Offset 4
       |OpMemberDecorate %block 1 Location 1
       |OpMemberDecorate %block 1 XfbBuffer 1
       |OpMemberDecorate %block 1 XfbStride 16
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%block = OpTypeStruct %float %float
       |%ptr = OpTypePointer Output %block
       |%var = OpVariable %ptr Output
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val blockMemberWithoutOffset =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main" %var
       |OpExecutionMode %main LocalSize 1 1 1
       |OpDecorate %block Block
       |OpDecorate %var DescriptorSet 0
       |OpDecorate %var Binding 0
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%block = OpTypeStruct %float
       |%ptr = OpTypePointer Uniform %block
       |%var = OpVariable %ptr Uniform
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val badRoundingMode =
    s"""$vulkan
       |OpDecorate %value FPRoundingMode RTN
       |%float = OpTypeFloat 32
       |%value = OpConstant %float 1
       |%void = OpTypeVoid
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val invariantPrivate =
    s"""$vulkan
       |OpDecorate %var Invariant
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%ptr = OpTypePointer Private %uint
       |%var = OpVariable %ptr Private
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val invariantInput =
    s"""$vulkan
       |OpEntryPoint Vertex %main "main" %var
       |OpDecorate %var Invariant
       |OpDecorate %var Location 0
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%v4 = OpTypeVector %float 4
       |%ptr = OpTypePointer Input %v4
       |%var = OpVariable %ptr Input
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val unknownBuiltIn =
    s"""$vulkan
       |OpEntryPoint Vertex %main "main" %in
       |OpDecorate %in BuiltIn VertexId
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%inPtr = OpTypePointer Input %uint
       |%in = OpVariable %inPtr Input
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val deviceFeatures: Vector[String] = Vector(
    "storageBuffer16BitAccess",
    "uniformAndStorageBuffer16BitAccess",
    "storagePushConstant16",
    "storageInputOutput16",
    "storageBuffer8BitAccess",
    "uniformAndStorageBuffer8BitAccess",
    "storagePushConstant8",
    "shaderSubgroupExtendedTypes",
    "shaderBufferInt64Atomics",
    "shaderSharedInt64Atomics",
    "vulkanMemoryModel",
    "vulkanMemoryModelDeviceScope",
    "shaderSubgroupClock",
    "shaderDeviceClock",
    "maintenance4",
    "dynamicRenderingLocalRead"
  )

  private def vulkanDevice(
      features: Vector[String] = deviceFeatures,
      apiVersion: Int = VulkanCapabilityTable.versions("VK_VERSION_1_2"),
      stages: Long = 0x20L,
      invocations: Long = 1024L
  ): VulkanDevice =
    VulkanDevice(
      apiVersion,
      Vec("VK_KHR_16bit_storage", "VK_KHR_8bit_storage"),
      Vec.from(features),
      Vec(
        VulkanDeviceValue("subgroupSupportedStages", stages),
        VulkanDeviceValue("subgroupSupportedOperations", 0x3fL)
      ),
      Vec(
        VulkanDeviceValue("maxComputeWorkGroupSize[0]", 1024L),
        VulkanDeviceValue("maxComputeWorkGroupSize[1]", 1024L),
        VulkanDeviceValue("maxComputeWorkGroupSize[2]", 64L),
        VulkanDeviceValue("maxComputeWorkGroupInvocations", invocations),
        VulkanDeviceValue("maxComputeSharedMemorySize", 65536L),
        VulkanDeviceValue("maxVertexInputAttributes", 16L),
        VulkanDeviceValue("maxVertexOutputComponents", 64L),
        VulkanDeviceValue("maxFragmentInputComponents", 64L),
        VulkanDeviceValue("maxFragmentOutputAttachments", 8L),
        VulkanDeviceValue("minTexelOffset", -8L),
        VulkanDeviceValue("maxTexelOffset", 7L),
        VulkanDeviceValue("minTexelGatherOffset", -8L),
        VulkanDeviceValue("maxTexelGatherOffset", 7L)
      )
    )

  private def withoutFeature(features: String*): VulkanDevice =
    vulkanDevice(features = deviceFeatures.filterNot(features.contains))

  private def computeWith(
      mode: String = "LocalSize 1 1 1",
      capabilities: String = "",
      decorations: String = "",
      types: String = "",
      body: String = "",
      interface: String = ""
  ): String =
    s"""${vulkanWith(capabilities)}
       |OpEntryPoint GLCompute %main "main"$interface
       |OpExecutionMode %main $mode
       |$decorations
       |%void = OpTypeVoid
       |$types
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |$body
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private def workgroupMemory(elements: Int): String =
    computeWith(
      types =
        s"""|%uint = OpTypeInt 32 0
            |%count = OpConstant %uint $elements
            |%array = OpTypeArray %uint %count
            |%ptr = OpTypePointer Workgroup %array
            |%var = OpVariable %ptr Workgroup""".stripMargin,
      interface = " %var"
    )

  private def storageElement(
      storageClass: String,
      width: Int,
      extra: String = "",
      blockDecoration: String = "Block"
  ): String = {
    val scalar                           = if (width == 16) "OpTypeInt 16 0" else "OpTypeInt 8 0"
    val name                             = if (width == 16) "short" else "char"
    val (pointer, variable, decorations) = storageClass match {
      case "Uniform" =>
        (
          "%ptr = OpTypePointer Uniform %block",
          "%var = OpVariable %ptr Uniform",
          s"OpDecorate %block $blockDecoration\nOpMemberDecorate %block 0 Offset 0\nOpDecorate %var DescriptorSet 0\nOpDecorate %var Binding 0"
        )
      case "StorageBuffer" =>
        (
          "%ptr = OpTypePointer StorageBuffer %block",
          "%var = OpVariable %ptr StorageBuffer",
          "OpDecorate %block Block\nOpMemberDecorate %block 0 Offset 0\nOpDecorate %var DescriptorSet 0\nOpDecorate %var Binding 0"
        )
      case "PushConstant" =>
        (
          "%ptr = OpTypePointer PushConstant %block",
          "%var = OpVariable %ptr PushConstant",
          "OpDecorate %block Block\nOpMemberDecorate %block 0 Offset 0"
        )
      case _ =>
        (
          s"%ptr = OpTypePointer $storageClass %$name",
          s"%var = OpVariable %ptr $storageClass",
          if (storageClass == "Input") "OpDecorate %var Location 0" else ""
        )
    }
    val struct =
      if (storageClass == "Input" || storageClass == "Output") ""
      else s"%block = OpTypeStruct %$name"
    s"""${vulkanWith(extra)}
       |OpEntryPoint GLCompute %main "main" %var
       |OpExecutionMode %main LocalSize 1 1 1
       |$decorations
       |%void = OpTypeVoid
       |%$name = $scalar
       |$struct
       |$pointer
       |$variable
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin
  }

  private def memoryBarrier(scope: Long): String =
    computeWith(
      types = s"%uint = OpTypeInt 32 0\n%scope = OpConstant %uint $scope\n%sem = OpConstant %uint 66",
      body = "OpMemoryBarrier %scope %sem"
    )

  private def readClock(scope: Long): String =
    computeWith(
      capabilities = "OpCapability ShaderClockKHR",
      types = s"%uint = OpTypeInt 32 0\n%scope = OpConstant %uint $scope",
      body = "%now = OpReadClockKHR %uint %scope"
    )

  private def atomic64(storageClass: String): String =
    if (storageClass == "StorageBuffer")
      computeWith(
        capabilities = "OpCapability Int64",
        decorations =
          "OpDecorate %block Block\nOpMemberDecorate %block 0 Offset 0\nOpDecorate %var DescriptorSet 0\nOpDecorate %var Binding 0",
        types =
          """|%uint = OpTypeInt 32 0
             |%ulong = OpTypeInt 64 0
             |%block = OpTypeStruct %ulong
             |%ptr = OpTypePointer StorageBuffer %block
             |%ptr64 = OpTypePointer StorageBuffer %ulong
             |%var = OpVariable %ptr StorageBuffer
             |%zero = OpConstant %uint 0
             |%scope = OpConstant %uint 1
             |%sem = OpConstant %uint 0
             |%value = OpConstant %ulong 1""".stripMargin,
        body = "%element = OpAccessChain %ptr64 %var %zero\nOpAtomicStore %element %scope %sem %value"
      )
    else
      computeWith(
        capabilities = "OpCapability Int64",
        types =
          """|%uint = OpTypeInt 32 0
             |%ulong = OpTypeInt 64 0
             |%ptr = OpTypePointer Workgroup %ulong
             |%var = OpVariable %ptr Workgroup
             |%scope = OpConstant %uint 1
             |%sem = OpConstant %uint 0""".stripMargin,
        body = "%value = OpAtomicLoad %ulong %var %scope %sem"
      )

  private def derivativeCompute(mode: String, capability: String, localSize: String): String =
    s"""${vulkanWith(s"OpCapability $capability")}
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main $localSize
       |OpExecutionMode %main $mode
       |%void = OpTypeVoid
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private def fragmentMode(mode: String, modes: String*): String =
    s"""$vulkan
       |OpEntryPoint Fragment %main "main"
       |OpExecutionMode %main OriginUpperLeft
       |${(mode +: modes).map(mode => s"OpExecutionMode %main $mode").mkString("\n")}
       |%void = OpTypeVoid
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val enqueueVertex =
    s"""${vulkanWith("OpCapability ShaderEnqueueAMDX")}
       |OpEntryPoint Vertex %main "main"
       |%void = OpTypeVoid
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val enqueueCompute =
    s"""${vulkanWith("OpCapability ShaderEnqueueAMDX")}
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val graphCapabilityCompute =
    s"""${vulkanWith("OpCapability GraphARM")}
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private def subpassArrayImage(decorate: Boolean): String =
    s"""${vulkanWith()}
       |OpEntryPoint Fragment %main "main"
       |OpExecutionMode %main OriginUpperLeft
       |OpDecorate %var DescriptorSet 0
       |OpDecorate %var Binding 0
       |OpDecorate %var NonWritable
       |OpDecorate %var NonReadable
       |${if (decorate) "OpDecorate %var InputAttachmentIndex 0" else ""}
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%uint = OpTypeInt 32 0
       |%two = OpConstant %uint 2
       |%img = OpTypeImage %float SubpassData 0 0 0 2 Unknown
       |%arr = OpTypeArray %img %two
       |%ptr = OpTypePointer UniformConstant %arr
       |%var = OpVariable %ptr UniformConstant
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private def groupBroadcast(capability: String, opcode: String, index: String): String =
    s"""${vulkanWith(s"OpCapability $capability")}
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%subgroup = OpConstant %uint 3
       |%one = OpConstant %uint 1
       |%two = OpConstant %uint 2
       |%value = OpConstant %uint 7
       |%index = $index
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%result = $opcode %uint %subgroup %value %index
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private def copyMemorySized(size: Int): String =
    computeWith(
      types =
        s"""|%uint = OpTypeInt 32 0
            |%size = OpConstant %uint $size
            |%ptr = OpTypePointer Function %uint""".stripMargin,
      body =
        """|%target = OpVariable %ptr Function
           |%source = OpVariable %ptr Function
           |OpCopyMemorySized %target %source %size""".stripMargin
    )

  private def imageOffset(gather: Boolean, x: Int, y: Int): String = {
    val operation = if (gather) "OpImageGather %v4 %image %coord %component"
    else
      "OpImageSampleImplicitLod %v4 %image %coord"
    s"""${vulkanWith()}
       |OpEntryPoint GLCompute %main "main" %var
       |OpExecutionMode %main LocalSize 1 1 1
       |OpDecorate %var DescriptorSet 0
       |OpDecorate %var Binding 0
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%int = OpTypeInt 32 1
       |%uint = OpTypeInt 32 0
       |%v2 = OpTypeVector %float 2
       |%v4 = OpTypeVector %float 4
       |%iv2 = OpTypeVector %int 2
       |%img = OpTypeImage %float 2D 0 0 0 1 Unknown
       |%sampled = OpTypeSampledImage %img
       |%ptr = OpTypePointer UniformConstant %sampled
       |%var = OpVariable %ptr UniformConstant
       |%f0 = OpConstant %float 0
       |%i0 = OpConstant %int 0
       |%coord = OpConstantComposite %v2 %f0 %f0
       |%component = OpConstant %uint 0
       |%ix = OpConstant %int $x
       |%iy = OpConstant %int $y
       |%offset = OpConstantComposite %iv2 %ix %iy
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%image = OpLoad %sampled %var
       |%result = $operation ConstOffset %offset
       |OpReturn
       |OpFunctionEnd""".stripMargin
  }

  private def cooperativeMatrix(scope: Long): String =
    s"""${vulkanWith("OpCapability CooperativeMatrixKHR")}
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%float = OpTypeFloat 32
       |%scope = OpConstant %uint $scope
       |%one = OpConstant %uint 1
       |%zero = OpConstant %uint 0
       |%mat = OpTypeCooperativeMatrixKHR %float %scope %one %one %zero
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val cooperativeMatrixPrelude =
    s"""${vulkanWith("OpCapability CooperativeMatrixKHR")}
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%float = OpTypeFloat 32
       |%scope = OpConstant %uint 3
       |%one = OpConstant %uint 1
       |%zero = OpConstant %uint 0
       |%layout = OpConstant %uint 0
       |%mat = OpTypeCooperativeMatrixKHR %float %scope %one %one %zero""".stripMargin

  private val cooperativeMatrixLoadFunction =
    s"""$cooperativeMatrixPrelude
       |%ptrMat = OpTypePointer Function %mat
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%ptr = OpVariable %ptrMat Function
       |%loaded = OpCooperativeMatrixLoadKHR %mat %ptr %layout
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val cooperativeMatrixLoadWorkgroup =
    s"""$cooperativeMatrixPrelude
       |%ptrMat = OpTypePointer Workgroup %mat
       |%ptr = OpVariable %ptrMat Workgroup
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%loaded = OpCooperativeMatrixLoadKHR %mat %ptr %layout
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val rotateCluster =
    s"""${vulkanWith(
        "OpCapability GroupNonUniform\nOpCapability GroupNonUniformRotateKHR",
        "OpExtension \"SPV_KHR_subgroup_rotate\""
      )}
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%subgroup = OpConstant %uint 3
       |%one = OpConstant %uint 1
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%r = OpGroupNonUniformRotateKHR %uint %subgroup %one %one %one
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val workgroupZeroInitializer = computeWith(
    types = """|%uint = OpTypeInt 32 0
               |%null = OpConstantNull %uint
               |%ptr = OpTypePointer Workgroup %uint
               |%var = OpVariable %ptr Workgroup %null""".stripMargin,
    interface = " %var"
  )

  private val uniformUnsizedArray =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main" %var
       |OpExecutionMode %main LocalSize 1 1 1
       |OpDecorate %block Block
       |OpDecorate %rta ArrayStride 4
       |OpMemberDecorate %block 0 Offset 0
       |OpDecorate %var DescriptorSet 0
       |OpDecorate %var Binding 0
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%rta = OpTypeRuntimeArray %uint
       |%block = OpTypeStruct %rta
       |%ptr = OpTypePointer Uniform %block
       |%var = OpVariable %ptr Uniform
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val bitCount64 = computeWith(
    capabilities = "OpCapability Int64",
    types = "%ulong = OpTypeInt 64 0\n%value = OpConstant %ulong 1",
    body = "%count = OpBitCount %ulong %value"
  )

  private val longVector = computeWith(types = "%float = OpTypeFloat 32\n%v8 = OpTypeVector %float 8")

  private def tileStage(
      model: String,
      capability: String = "",
      modes: String = "",
      localSize: String = "LocalSize 1 1 1",
      decorations: String = "",
      types: String = "",
      body: String = "",
      interface: String = ""
  ): String =
    s"""${vulkanWith(capability)}
       |OpEntryPoint $model %main "main"$interface
       |${if (localSize.isEmpty) "" else s"OpExecutionMode %main $localSize"}
       |$modes
       |$decorations
       |%void = OpTypeVoid
       |$types
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |$body
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val tileCapabilityVertex = tileStage("Vertex", capability = "OpCapability TileShadingQCOM")

  private val tileCapabilityCompute = tileStage("GLCompute", capability = "OpCapability TileShadingQCOM")

  private val tileModeComputeCoherent =
    tileStage(
      "GLCompute",
      capability = "OpCapability TileShadingQCOM",
      modes = "OpExecutionMode %main NonCoherentTileAttachmentReadQCOM"
    )

  private val tileModeFragmentCoherent =
    tileStage(
      "Fragment",
      capability = "OpCapability TileShadingQCOM",
      localSize = "",
      modes = "OpExecutionMode %main OriginUpperLeft\nOpExecutionMode %main NonCoherentTileAttachmentReadQCOM"
    )

  private val tileModeFragmentNoCapability =
    tileStage(
      "Fragment",
      localSize = "",
      modes = "OpExecutionMode %main OriginUpperLeft\nOpExecutionMode %main NonCoherentTileAttachmentReadQCOM"
    )

  private val tileRateFragment =
    tileStage(
      "Fragment",
      capability = "OpCapability TileShadingQCOM",
      localSize = "",
      modes = "OpExecutionMode %main OriginUpperLeft\nOpExecutionMode %main TileShadingRateQCOM 1 1 1"
    )

  private val tileRateFragmentNoCapability =
    tileStage(
      "Fragment",
      localSize = "",
      modes = "OpExecutionMode %main OriginUpperLeft\nOpExecutionMode %main TileShadingRateQCOM 1 1 1"
    )

  private val tileRateCompute =
    tileStage(
      "GLCompute",
      capability = "OpCapability TileShadingQCOM",
      modes = "OpExecutionMode %main TileShadingRateQCOM 1 1 1"
    )

  private def tileAttachment(
      imageType: String = "%img = OpTypeImage %float 2D 0 0 0 2 Rgba32f",
      decorations: String = "",
      capability: Boolean = true,
      binding: Boolean = true,
      extraTypes: String = "",
      body: String = ""
  ): String =
    tileStage(
      "GLCompute",
      capability = if (capability) "OpCapability TileShadingQCOM" else "",
      decorations =
        (if (binding) "OpDecorate %var DescriptorSet 0\nOpDecorate %var Binding 0" else "") + "\n" + decorations,
      types = s"""|%float = OpTypeFloat 32
                  |%int = OpTypeInt 32 1
                  |$imageType
                  |%ptr = OpTypePointer TileAttachmentQCOM %img
                  |%var = OpVariable %ptr TileAttachmentQCOM
                  |$extraTypes""".stripMargin,
      body = body,
      interface = " %var"
    )

  private val tileAttachment3D = tileAttachment(imageType = "%img = OpTypeImage %float 3D 0 0 0 2 Rgba32f")

  private val tileAttachmentSampledZero = tileAttachment(imageType = "%img = OpTypeImage %float 2D 0 0 0 0 Rgba32f")

  private val tileAttachmentComponent = tileAttachment(decorations = "OpDecorate %var Component 0")

  private val tileAttachmentQuery =
    tileAttachment(body = "%loaded = OpLoad %img %var\n       |%levels = OpImageQueryLevels %int %loaded")

  private def viewportRelative(stage: String, companion: Boolean, layer: Boolean = true): String =
    s"""$vulkan
       |OpEntryPoint $stage %main "main" %relative${if (companion) " %companion" else ""}
       |${if (stage == "Fragment") "OpExecutionMode %main OriginUpperLeft" else ""}
       |OpDecorate %relative BuiltIn ${if (layer) "Layer" else "ViewportIndex"}
       |OpDecorate %relative ViewportRelativeNV
       |${if (companion) "OpDecorate %companion BuiltIn ViewportIndex" else ""}
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%ptr = OpTypePointer Output %uint
       |%relative = OpVariable %ptr Output
       |${if (companion) "%companion = OpVariable %ptr Output" else ""}
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val interfacePhysicalPointer =
    s"""${vulkanWith("OpCapability PhysicalStorageBufferAddresses", "OpExtension \"SPV_EXT_physical_storage_buffer\"")}
       |OpEntryPoint Vertex %main "main" %in
       |OpDecorate %in Location 0
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%psb = OpTypePointer PhysicalStorageBuffer %uint
       |%inPtr = OpTypePointer Input %psb
       |%in = OpVariable %inPtr Input
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val forwardPointerWorkgroup =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |OpTypeForwardPointer %ptr Workgroup
       |%ptr = OpTypePointer Workgroup %uint
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val convertUToPtr32 =
    s"""$vulkanCapabilities
       |OpCapability PhysicalStorageBufferAddresses
       |OpExtension "SPV_EXT_physical_storage_buffer"
       |OpMemoryModel PhysicalStorageBuffer64 GLSL450
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%value = OpConstant %uint 1
       |%psb = OpTypePointer PhysicalStorageBuffer %uint
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%ptr = OpConvertUToPtr %psb %value
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private def tileImage(model: String, dim: String = "TileImageDataEXT"): String =
    tileStage(
      model,
      localSize = "",
      modes = if (model == "Fragment") "OpExecutionMode %main OriginUpperLeft" else "",
      types = s"""|%float = OpTypeFloat 32
                  |%img = OpTypeImage %float $dim 0 0 0 1 Rgba32f
                  |%ptr = OpTypePointer TileImageEXT %img
                  |%var = OpVariable %ptr TileImageEXT""".stripMargin,
      interface = " %var"
    )

  private val groupOperation =
    s"""${vulkanWith("OpCapability GroupNonUniform")}
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%long = OpTypeInt 64 0
       |%bool = OpTypeBool
       |%subgroup = OpConstant %uint 3
       |%zero = OpConstant %uint 0
       |%one = OpConstant %long 1
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%result = OpGroupNonUniformBroadcast %long %subgroup %one %zero
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val vertexGroupOperation =
    s"""${vulkanWith("OpCapability GroupNonUniform")}
       |OpEntryPoint Vertex %main "main"
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%bool = OpTypeBool
       |%subgroup = OpConstant %uint 3
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%result = OpGroupNonUniformElect %bool %subgroup
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val storageImage =
    s"""${vulkanWith()}
       |OpEntryPoint GLCompute %main "main" %var
       |OpExecutionMode %main LocalSize 1 1 1
       |OpDecorate %var DescriptorSet 0
       |OpDecorate %var Binding 0
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%image = OpTypeImage %float 2D 0 0 0 2 Unknown
       |%ptr = OpTypePointer UniformConstant %image
       |%var = OpVariable %ptr UniformConstant
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val subpassImage =
    s"""${vulkanWith()}
       |OpEntryPoint Fragment %main "main" %var
       |OpExecutionMode %main OriginUpperLeft
       |OpDecorate %var DescriptorSet 0
       |OpDecorate %var Binding 0
       |OpDecorate %var NonWritable
       |OpDecorate %var NonReadable
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%image = OpTypeImage %float SubpassData 0 0 0 2 Unknown
       |%ptr = OpTypePointer UniformConstant %image
       |%var = OpVariable %ptr UniformConstant
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private def violations(
      source: String,
      environment: Validation.Environment,
      device: Option[VulkanDevice] = None
  ): Vector[String] = {
    val module = assemble(source)
    VulkanCheck
      .violations(module, ModuleFacts.of(module), environment, device)
      .map(_.rule)
      .distinct
      .toVector
  }

  private case class Broken(
      name: String,
      source: String,
      expected: Vector[String],
      environment: Validation.Environment,
      device: Option[VulkanDevice] = None
  )
  private case class Accepted(
      rule: String,
      name: String,
      source: String,
      environment: Validation.Environment,
      device: Option[VulkanDevice] = None
  )

  private def accepted(
      rule: String,
      name: String,
      source: String,
      environment: Validation.Environment = Validation.Environment.VulkanCompute,
      device: Option[VulkanDevice] = None
  ): Accepted =
    Accepted(rule, name, source, environment, device)

  private val graphicsEnvironment = Validation.Environment.VulkanGraphics

  private def vertexLocation(location: Int): String =
    s"""$vulkan
       |OpEntryPoint Vertex %main "main" %var
       |OpDecorate %var Location $location
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%v4 = OpTypeVector %float 4
       |%m4 = OpTypeMatrix %v4 4
       |%ptr = OpTypePointer Input %m4
       |%var = OpVariable %ptr Input
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private def imageWrite(texel: String): String =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main" %var
       |OpExecutionMode %main LocalSize 1 1 1
       |OpDecorate %var DescriptorSet 0
       |OpDecorate %var Binding 0
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%uint = OpTypeInt 32 0
       |%v2u = OpTypeVector %uint 2
       |%v2f = OpTypeVector %float 2
       |%v4f = OpTypeVector %float 4
       |%img = OpTypeImage %float 2D 0 0 0 2 Rgba32f
       |%ptr = OpTypePointer UniformConstant %img
       |%var = OpVariable %ptr UniformConstant
       |%u0 = OpConstant %uint 0
       |%f0 = OpConstant %float 0
       |%coord = OpConstantComposite %v2u %u0 %u0
       |%texel2 = OpConstantComposite %v2f %f0 %f0
       |%texel4 = OpConstantComposite %v4f %f0 %f0 %f0 %f0
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%image = OpLoad %img %var
       |OpImageWrite %image %coord $texel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val perVertexArrayInput =
    s"""$vulkan
       |OpEntryPoint Fragment %main "main" %var
       |OpExecutionMode %main OriginUpperLeft
       |OpDecorate %var Location 15
       |OpDecorate %var PerVertexKHR
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%v4 = OpTypeVector %float 4
       |%uint = OpTypeInt 32 0
       |%len = OpConstant %uint 3
       |%arr = OpTypeArray %v4 %len
       |%ptr = OpTypePointer Input %arr
       |%var = OpVariable %ptr Input
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private def longVectorPointer(storageClass: String): String =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%v8 = OpTypeVector %float 8
       |%ptr = OpTypePointer $storageClass %v8
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private def storageBuffer(model: String, decorations: String = ""): String =
    s"""$vulkan
       |OpEntryPoint $model %main "main" %var
       |${if (model == "Fragment") "OpExecutionMode %main OriginUpperLeft" else ""}
       |OpDecorate %var DescriptorSet 0
       |OpDecorate %var Binding 0
       |OpDecorate %block Block
       |OpMemberDecorate %block 0 Offset 0
       |OpMemberDecorate %block 1 Offset 4
       |$decorations
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%block = OpTypeStruct %uint %uint
       |%ptr = OpTypePointer StorageBuffer %block
       |%var = OpVariable %ptr StorageBuffer
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private val memberNonWritable: String =
    "OpMemberDecorate %block 0 NonWritable\nOpMemberDecorate %block 1 NonWritable"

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
      Vector(
        "VUID-StandaloneSpirv-UniformConstant-04655",
        "VUID-StandaloneSpirv-UniformConstant-06677"
      ),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an untyped UniformConstant variable that is not an opaque type breaks 04655",
      untypedUniformConstantNotOpaque,
      Vector(
        "VUID-StandaloneSpirv-UniformConstant-04655",
        "VUID-StandaloneSpirv-UniformConstant-06677"
      ),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a Uniform variable that is not a structure breaks 06807",
      uniformNotStruct,
      Vector(
        "VUID-StandaloneSpirv-Uniform-06807",
        "VUID-StandaloneSpirv-Uniform-06676",
        "VUID-StandaloneSpirv-UniformConstant-06677"
      ),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a PushConstant variable that is not a structure breaks 06808",
      pushConstantNotStruct,
      Vector(
        "VUID-StandaloneSpirv-PushConstant-06808",
        "VUID-StandaloneSpirv-PushConstant-06675"
      ),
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
      Vector(
        "VUID-StandaloneSpirv-Component-04920",
        "VUID-StandaloneSpirv-Component-04921"
      ),
      graphicsEnvironment
    ),
    Broken(
      "two PushConstant variables in one interface break 06673",
      twoPushConstants,
      Vector(
        "VUID-StandaloneSpirv-OpVariable-06673",
        "VUID-StandaloneSpirv-OpEntryPoint-06674",
        "VUID-StandaloneSpirv-PushConstant-06675"
      ),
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
      Vector("VUID-StandaloneSpirv-None-04643", "VUID-StandaloneSpirv-OpTypeForwardPointer-04711"),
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
      Vector(
        "VUID-StandaloneSpirv-Component-04920",
        "VUID-StandaloneSpirv-Component-04921"
      ),
      graphicsEnvironment
    ),
    Broken(
      "a GLSLShared decoration group breaks 04669",
      groupGlslShared,
      Vector("VUID-StandaloneSpirv-GLSLShared-04669"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a recursive call breaks 04634",
      recursiveCall,
      Vector("VUID-StandaloneSpirv-None-04634"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a Physical32 addressing model breaks 04635",
      wrongAddressing,
      Vector("VUID-StandaloneSpirv-None-04635"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a barrier execution scope of Device breaks 04636",
      barrierModule("GLCompute", 1, 2, 264),
      Vector("VUID-StandaloneSpirv-None-04636"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a barrier memory scope of CrossDevice breaks 04638",
      barrierModule("GLCompute", 2, 0, 0),
      Vector("VUID-StandaloneSpirv-None-04638"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a Workgroup execution scope in a vertex barrier breaks 04637 and 04682",
      barrierModule("Vertex", 2, 1, 0),
      Vector(
        "VUID-StandaloneSpirv-None-04637",
        "VUID-StandaloneSpirv-OpControlBarrier-04682"
      ),
      graphicsEnvironment
    ),
    Broken(
      "a Workgroup memory scope in a vertex barrier breaks 07321",
      barrierModule("Vertex", 3, 2, 0),
      Vector("VUID-StandaloneSpirv-None-07321"),
      graphicsEnvironment
    ),
    Broken(
      "an Invocation memory scope with Acquire breaks 04641",
      barrierModule("GLCompute", 2, 4, 258),
      Vector("VUID-StandaloneSpirv-None-04641"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a Workgroup scope on a group operation breaks 04642",
      groupModule(2),
      Vector("VUID-StandaloneSpirv-None-04642"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a Subgroup memory scope without subgroup capabilities breaks 07951",
      barrierModule("GLCompute", 2, 3, 0),
      Vector("VUID-StandaloneSpirv-SubgroupVoteKHR-07951"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a compute entry point without a local size breaks 10685",
      barrierModule("GLCompute", 2, 2, 0, localSize = false),
      Vector("VUID-StandaloneSpirv-None-10685"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "two statically used PushConstant variables break 06674",
      twoPushConstantUses,
      Vector("VUID-StandaloneSpirv-OpEntryPoint-06674"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a two-bit memory order breaks 10865",
      atomicModule("%sem = OpConstant %uint 262", "%x = OpAtomicExchange %uint %ptr %scopeW %sem %one"),
      Vector("VUID-StandaloneSpirv-MemorySemantics-10865"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "SequentiallyConsistent breaks 10866",
      atomicModule("%sem = OpConstant %uint 272", "%x = OpAtomicExchange %uint %ptr %scopeW %sem %one"),
      Vector("VUID-StandaloneSpirv-MemorySemantics-10866"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "Acquire on OpAtomicStore breaks 10867",
      atomicModule("%sem = OpConstant %uint 258", "OpAtomicStore %ptr %scopeW %sem %one"),
      Vector("VUID-StandaloneSpirv-MemorySemantics-10867"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "Release on OpAtomicLoad breaks 10868",
      atomicModule("%sem = OpConstant %uint 260", "%x = OpAtomicLoad %uint %ptr %scopeW %sem"),
      Vector("VUID-StandaloneSpirv-MemorySemantics-10868"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "Relaxed on OpMemoryBarrier breaks 10869",
      atomicModule("%sem = OpConstant %uint 0", "OpMemoryBarrier %scopeW %sem"),
      Vector("VUID-StandaloneSpirv-MemorySemantics-10869"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a non-relaxed order without a storage bit breaks 10870",
      atomicModule("%sem = OpConstant %uint 2", "%x = OpAtomicExchange %uint %ptr %scopeW %sem %one"),
      Vector("VUID-StandaloneSpirv-MemorySemantics-10870"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a storage bit with Relaxed order breaks 10871",
      atomicModule("%sem = OpConstant %uint 256", "%x = OpAtomicExchange %uint %ptr %scopeW %sem %one"),
      Vector("VUID-StandaloneSpirv-MemorySemantics-10871"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "MakeAvailable with Acquire breaks 10872",
      atomicModule("%sem = OpConstant %uint 8450", "%x = OpAtomicExchange %uint %ptr %scopeW %sem %one"),
      Vector("VUID-StandaloneSpirv-MemorySemantics-10872"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "MakeVisible with Release breaks 10873",
      atomicModule("%sem = OpConstant %uint 16644", "%x = OpAtomicExchange %uint %ptr %scopeW %sem %one"),
      Vector("VUID-StandaloneSpirv-MemorySemantics-10873"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "Volatile on a barrier breaks 10874",
      atomicModule("%sem = OpConstant %uint 33032", "OpMemoryBarrier %scopeW %sem"),
      Vector("VUID-StandaloneSpirv-MemorySemantics-10874"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "Release on UnequalMemorySemantics breaks 10875",
      atomicModule(
        "%equal = OpConstant %uint 258\n       |%unequal = OpConstant %uint 260",
        "%x = OpAtomicCompareExchange %uint %ptr %scopeW %equal %unequal %one %zero"
      ),
      Vector("VUID-StandaloneSpirv-UnequalMemorySemantics-10875"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "Acquire on UnequalMemorySemantics over Relaxed breaks 10876",
      atomicModule(
        "%equal = OpConstant %uint 0\n       |%unequal = OpConstant %uint 2",
        "%x = OpAtomicCompareExchange %uint %ptr %scopeW %equal %unequal %one %zero"
      ),
      Vector(
        "VUID-StandaloneSpirv-MemorySemantics-10870",
        "VUID-StandaloneSpirv-UnequalMemorySemantics-10876"
      ),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a storage bit only on UnequalMemorySemantics breaks 10877",
      atomicModule(
        "%equal = OpConstant %uint 66\n       |%unequal = OpConstant %uint 258",
        "%x = OpAtomicCompareExchange %uint %ptr %scopeW %equal %unequal %one %zero"
      ),
      Vector("VUID-StandaloneSpirv-UnequalMemorySemantics-10877"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "MakeVisible only on UnequalMemorySemantics breaks 10878",
      atomicModule(
        "%equal = OpConstant %uint 258\n       |%unequal = OpConstant %uint 16642",
        "%x = OpAtomicCompareExchange %uint %ptr %scopeW %equal %unequal %one %zero"
      ),
      Vector("VUID-StandaloneSpirv-UnequalMemorySemantics-10878"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "Volatile only on UnequalMemorySemantics breaks 10879",
      atomicModule(
        "%equal = OpConstant %uint 258\n       |%unequal = OpConstant %uint 33026",
        "%x = OpAtomicCompareExchange %uint %ptr %scopeW %equal %unequal %one %zero"
      ),
      Vector("VUID-StandaloneSpirv-UnequalMemorySemantics-10879"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a PushConstant variable to a non-Block structure breaks 06675",
      pushConstantNotBlock,
      Vector("VUID-StandaloneSpirv-PushConstant-06675"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a Uniform variable to a structure without Block or BufferBlock breaks 06676",
      uniformNotBlock,
      Vector("VUID-StandaloneSpirv-Uniform-06676"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a UniformConstant variable without DescriptorSet or Binding breaks 06677",
      missingDescriptor,
      Vector("VUID-StandaloneSpirv-UniformConstant-06677"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "InputAttachmentIndex on a Private variable breaks 06678",
      inputAttachmentOnPrivate,
      Vector("VUID-StandaloneSpirv-InputAttachmentIndex-06678"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "DescriptorSet on a Private variable breaks 06491",
      descriptorOnPrivate,
      Vector("VUID-StandaloneSpirv-DescriptorSet-06491"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a Bool Input variable without BuiltIn breaks 07290",
      boolInterface,
      Vector("VUID-StandaloneSpirv-Input-07290"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an untyped Workgroup variable without Data Type breaks 11167",
      untypedWorkgroupNoDataType,
      Vector("VUID-StandaloneSpirv-OpUntypedVariableKHR-11167"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an untyped UniformConstant variable without Data Type breaks 04655 and 11347",
      untypedUniformConstantNoDataType,
      Vector(
        "VUID-StandaloneSpirv-UniformConstant-04655",
        "VUID-StandaloneSpirv-UniformConstant-06677",
        "VUID-StandaloneSpirv-OpUntypedVariableKHR-11347"
      ),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a BFloat16 Input variable breaks 10370",
      bfloat16Interface,
      Vector("VUID-StandaloneSpirv-OpTypeFloat-10370"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a Float8E4M3 Input variable breaks 10823",
      float8Interface,
      Vector("VUID-StandaloneSpirv-OpTypeFloat-10823"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an OpLoad of a sampler from a Private pointer breaks 11336",
      samplerLoadFromPrivate,
      Vector("VUID-StandaloneSpirv-Result-11336"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an OpLoad of an image from a Private pointer breaks 11337",
      imageLoadFromPrivate,
      Vector("VUID-StandaloneSpirv-Result-11337"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an OpLoad of an acceleration structure from a Workgroup pointer breaks 11339",
      accelerationStructureLoad,
      Vector("VUID-StandaloneSpirv-Result-11339"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an OpTypeUntypedPointerKHR in Private breaks 11417",
      untypedPointerPrivate,
      Vector("VUID-StandaloneSpirv-OpTypeUntypedPointerKHR-11417"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "storing an opaque object breaks 06924",
      storeOpaque,
      Vector("VUID-StandaloneSpirv-OpTypeImage-06924"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "storing to a Uniform Block breaks 06925",
      storeUniformBlock,
      Vector("VUID-StandaloneSpirv-Uniform-06925"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a runtime array in a Private variable breaks 04680",
      privateRuntimeArray,
      Vector("VUID-StandaloneSpirv-OpTypeRuntimeArray-04680"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "OpArrayLength on a Uniform Block runtime array breaks 11805",
      arrayLengthUniform,
      Vector("VUID-StandaloneSpirv-OpArrayLength-11805"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a structure containing an opaque type breaks 04667",
      structWithOpaque,
      Vector("VUID-StandaloneSpirv-None-04667"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an atomic on a Private pointer breaks 04686",
      atomicPrivatePointer,
      Vector("VUID-StandaloneSpirv-None-04686"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an OpPtrAccessChain on a Function base breaks 07650",
      ptrAccessChainFunction,
      Vector("VUID-StandaloneSpirv-Base-07650"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an OpPtrAccessChain on a Workgroup base without VariablePointers breaks 07651",
      ptrAccessChainWorkgroup,
      Vector("VUID-StandaloneSpirv-Base-07651"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an OpPtrAccessChain on a StorageBuffer base without VariablePointers breaks 07652",
      ptrAccessChainStorageBuffer,
      Vector("VUID-StandaloneSpirv-Base-07652"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a non-scalar Sampled Type breaks 04656",
      imageModule(imageType = "%img = OpTypeImage %v2int 2D 0 0 0 1 Unknown"),
      Vector("VUID-StandaloneSpirv-OpTypeImage-04656"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an OpTypeSampledImage of a storage image breaks 06671",
      sampledImageStorage,
      Vector("VUID-StandaloneSpirv-OpTypeSampledImage-06671"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an Image Format that does not match the Sampled Type breaks 04965",
      imageFormatMismatch,
      Vector("VUID-StandaloneSpirv-Image-04965"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a SignExtend access of an unsigned Image Format breaks 04965",
      imageFormatSignExtendMismatch,
      Vector("VUID-StandaloneSpirv-Image-04965"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an atomic texel pointer with format Rgba32f breaks 04658",
      texelPointerAtomic,
      Vector("VUID-StandaloneSpirv-OpImageTexelPointer-04658"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an atomic untyped texel pointer with format Rgba32f breaks 11416",
      untypedTexelPointer,
      Vector("VUID-StandaloneSpirv-OpUntypedImageTexelPointerEXT-11416"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an OpImageQuerySizeLod on a storage image breaks 04659",
      imageQueryStorage,
      Vector("VUID-StandaloneSpirv-OpImageQuerySizeLod-04659"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an arrayed SubpassData image breaks 06214",
      subpassArrayed,
      Vector("VUID-StandaloneSpirv-OpTypeImage-06214"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "non-zero SubpassData coordinates break 04660",
      subpassCoordinates,
      Vector("VUID-StandaloneSpirv-SubpassData-04660"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an Offset on a storage image sampled image breaks 06671 and 04865",
      imageOffsetStorage,
      Vector(
        "VUID-StandaloneSpirv-OpTypeSampledImage-06671",
        "VUID-StandaloneSpirv-Offset-04865"
      ),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a non-constant gather Component breaks 04664",
      gatherComponentNotConstant,
      Vector("VUID-StandaloneSpirv-OpImageGather-04664"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an OpImageDrefGather on a 3D image breaks 04777",
      dref3D,
      Vector("VUID-StandaloneSpirv-OpImage-04777"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an OpImageRead result that is not a four-component vector breaks 04780",
      imageReadNotFour,
      Vector("VUID-StandaloneSpirv-Result-04780"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "Location on a Private variable breaks 06672",
      interfaceModule(
        "Vertex",
        decorations = "OpDecorate %priv Location 0",
        types = "%privPtr = OpTypePointer Private %v4\n       |%priv = OpVariable %privPtr Private"
      ),
      Vector("VUID-StandaloneSpirv-Location-06672"),
      graphicsEnvironment
    ),
    Broken(
      "a non-struct Input without Location breaks 04916",
      missingLocationVector,
      Vector("VUID-StandaloneSpirv-Location-04916"),
      graphicsEnvironment
    ),
    Broken(
      "a struct Input without Location breaks 04917",
      missingLocationStruct,
      Vector("VUID-StandaloneSpirv-Location-04917"),
      graphicsEnvironment
    ),
    Broken(
      "member Location with a variable Location breaks 04918",
      memberLocationWithVariableLocation,
      Vector("VUID-StandaloneSpirv-Location-04918"),
      graphicsEnvironment
    ),
    Broken(
      "a Block struct without member Location breaks 04919",
      blockStructWithoutMemberLocation,
      Vector("VUID-StandaloneSpirv-Location-04919"),
      graphicsEnvironment
    ),
    Broken(
      "Component on a matrix breaks 10583",
      componentOnMatrix,
      Vector("VUID-StandaloneSpirv-Component-10583"),
      graphicsEnvironment
    ),
    Broken(
      "Component 1 on a vec4 breaks 04921",
      componentTooWide,
      Vector("VUID-StandaloneSpirv-Component-04921"),
      graphicsEnvironment
    ),
    Broken(
      "Component 2 on a two-component double vector breaks 04922",
      component64TooWide,
      Vector("VUID-StandaloneSpirv-Component-04922"),
      graphicsEnvironment
    ),
    Broken(
      "Component 1 on a double scalar breaks 04923",
      component64Value,
      Vector("VUID-StandaloneSpirv-Component-04923"),
      graphicsEnvironment
    ),
    Broken(
      "Component on a three-component double vector breaks 04922 and 07703",
      component64Vector,
      Vector("VUID-StandaloneSpirv-Component-04922", "VUID-StandaloneSpirv-Component-07703"),
      graphicsEnvironment
    ),
    Broken(
      "Component on an array of arrays Input breaks 10584",
      componentArrayOfArraysInput,
      Vector("VUID-StandaloneSpirv-Execution-10584"),
      graphicsEnvironment
    ),
    Broken(
      "Component on an array of arrays Output breaks 10585",
      componentArrayOfArraysOutput,
      Vector("VUID-StandaloneSpirv-Execution-10585"),
      graphicsEnvironment
    ),
    Broken(
      "overlapping vertex Inputs break 08721",
      overlappingVertexInputs,
      Vector("VUID-StandaloneSpirv-OpEntryPoint-08721"),
      graphicsEnvironment
    ),
    Broken(
      "overlapping vertex Outputs break 10586 and 08722",
      overlappingVertexOutputs,
      Vector(
        "VUID-StandaloneSpirv-Output-10586",
        "VUID-StandaloneSpirv-OpEntryPoint-08722"
      ),
      graphicsEnvironment
    ),
    Broken(
      "overlapping fragment Inputs break 10588 and 08721",
      overlappingFragmentInputs,
      Vector(
        "VUID-StandaloneSpirv-Input-10588",
        "VUID-StandaloneSpirv-OpEntryPoint-08721"
      ),
      graphicsEnvironment
    ),
    Broken(
      "overlapping fragment Outputs with one Index break 10587 and 08722",
      overlappingFragmentOutputs,
      Vector(
        "VUID-StandaloneSpirv-Output-10587",
        "VUID-StandaloneSpirv-OpEntryPoint-08722"
      ),
      graphicsEnvironment
    ),
    Broken(
      "Interpolation decorations differ for one Location breaks 10604",
      interpolationConflict,
      Vector("VUID-StandaloneSpirv-Input-10604"),
      graphicsEnvironment
    ),
    Broken(
      "PerVertexKHR on a vertex Input breaks 06777",
      perVertexVertexInput,
      Vector("VUID-StandaloneSpirv-PerVertexKHR-06777"),
      graphicsEnvironment
    ),
    Broken(
      "PerVertexKHR on a non-array fragment Input breaks 06778",
      perVertexFragmentInputNonArray,
      Vector("VUID-StandaloneSpirv-Input-06778"),
      graphicsEnvironment
    ),
    Broken(
      "a ClusteredReduce ballot bit count breaks 04685",
      groupBallotModule("ClusteredReduce"),
      Vector("VUID-StandaloneSpirv-OpGroupNonUniformBallotBitCount-04685"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a Uniform variable containing a spec-constant-sized array breaks 04681",
      specConstantArrayModule("Uniform"),
      Vector("VUID-StandaloneSpirv-Function-04681"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a Uniform variable containing a spec-constant-sized vector breaks 12294",
      specConstantVectorModule("Uniform"),
      Vector("VUID-StandaloneSpirv-Function-12294"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a dynamically indexed a uniform buffer array breaks 10127",
      descriptorArrayModule("Uniform", uniformBufferArrayPrelude, dynamicIndex._1, dynamicIndex._2),
      Vector("VUID-StandaloneSpirv-UniformBufferArrayDynamicIndexing-10127"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a dynamically indexed a sampled image array breaks 10128",
      descriptorArrayModule("UniformConstant", sampledImageArrayPrelude, dynamicIndex._1, dynamicIndex._2),
      Vector("VUID-StandaloneSpirv-SampledImageArrayDynamicIndexing-10128"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a dynamically indexed a storage buffer array breaks 10129",
      descriptorArrayModule("StorageBuffer", storageBufferArrayPrelude, dynamicIndex._1, dynamicIndex._2),
      Vector("VUID-StandaloneSpirv-StorageBufferArrayDynamicIndexing-10129"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a dynamically indexed a storage image array breaks 10130",
      descriptorArrayModule("UniformConstant", storageImageArrayPrelude, dynamicIndex._1, dynamicIndex._2),
      Vector("VUID-StandaloneSpirv-StorageImageArrayDynamicIndexing-10130"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a dynamically indexed an input attachment array breaks 10131",
      descriptorArrayModule("UniformConstant", inputAttachmentArrayPrelude, dynamicIndex._1, dynamicIndex._2),
      Vector("VUID-StandaloneSpirv-InputAttachmentArrayDynamicIndexing-10131"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a dynamically indexed a uniform texel buffer array breaks 10132",
      descriptorArrayModule("UniformConstant", uniformTexelArrayPrelude, dynamicIndex._1, dynamicIndex._2),
      Vector("VUID-StandaloneSpirv-UniformTexelBufferArrayDynamicIndexing-10132"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a dynamically indexed a storage texel buffer array breaks 10133",
      descriptorArrayModule("UniformConstant", storageTexelArrayPrelude, dynamicIndex._1, dynamicIndex._2),
      Vector("VUID-StandaloneSpirv-StorageTexelBufferArrayDynamicIndexing-10133"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a misaligned 64-bit Offset breaks 04687",
      offset64Misaligned,
      Vector("VUID-StandaloneSpirv-Offset-04687"),
      graphicsEnvironment
    ),
    Broken(
      "a misaligned 32-bit Offset breaks 04691",
      offset32Misaligned,
      Vector("VUID-StandaloneSpirv-Offset-04691"),
      graphicsEnvironment
    ),
    Broken(
      "a 16-bit member with Offset breaks 04692",
      offset16BitMember,
      Vector("VUID-StandaloneSpirv-Offset-04692"),
      graphicsEnvironment
    ),
    Broken(
      "an output block whose size is not a multiple of 8 breaks 04689",
      offsetBlockSizeOdd,
      Vector("VUID-StandaloneSpirv-Offset-04689"),
      graphicsEnvironment
    ),
    Broken(
      "a first member at Offset 4 with a 64-bit member breaks 04690",
      offsetFirstMemberMisaligned,
      Vector("VUID-StandaloneSpirv-Offset-04690"),
      graphicsEnvironment
    ),
    Broken(
      "XfbBuffer without Offset breaks 04716",
      xfbMissingOffset,
      Vector("VUID-StandaloneSpirv-Offset-04716"),
      graphicsEnvironment
    ),
    Broken(
      "different XfbStride in one XfbBuffer breaks 04693",
      xfbStrideMismatch,
      Vector("VUID-StandaloneSpirv-XfbBuffer-04693"),
      graphicsEnvironment
    ),
    Broken(
      "different Stream in one XfbBuffer breaks 04694",
      xfbStreamMismatch,
      Vector("VUID-StandaloneSpirv-Stream-04694"),
      graphicsEnvironment
    ),
    Broken(
      "overlapping XfbBuffer ranges break 04696",
      xfbOverlap,
      Vector("VUID-StandaloneSpirv-XfbBuffer-04696"),
      graphicsEnvironment
    ),
    Broken(
      "block members with different XfbBuffer values break 04697",
      xfbMemberInconsistent,
      Vector("VUID-StandaloneSpirv-XfbBuffer-04697"),
      graphicsEnvironment
    ),
    Broken(
      "a Block member without Offset breaks 10684",
      blockMemberWithoutOffset,
      Vector("VUID-StandaloneSpirv-None-10684"),
      graphicsEnvironment
    ),
    Broken(
      "an RTN rounding mode breaks 04675",
      badRoundingMode,
      Vector("VUID-StandaloneSpirv-FPRoundingMode-04675"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "Invariant on a Private variable breaks 04677",
      invariantPrivate,
      Vector("VUID-StandaloneSpirv-Invariant-04677"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a BuiltIn that Vulkan does not list breaks 04668",
      unknownBuiltIn,
      Vector("VUID-StandaloneSpirv-BuiltIn-04668"),
      graphicsEnvironment
    ),
    Broken(
      "a Workgroup clock scope breaks 04652",
      readClock(2L),
      Vector("VUID-StandaloneSpirv-OpReadClockKHR-04652"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a Quad derivative mode with an odd local size breaks 10151",
      derivativeCompute("DerivativeGroupQuadsKHR", "ComputeDerivativeGroupQuadsKHR", "LocalSize 1 2 1"),
      Vector("VUID-StandaloneSpirv-DerivativeGroupQuadsKHR-10151"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a Linear derivative mode with a local size not divisible by four breaks 10152",
      derivativeCompute("DerivativeGroupLinearKHR", "ComputeDerivativeGroupLinearKHR", "LocalSize 3 1 1"),
      Vector("VUID-StandaloneSpirv-DerivativeGroupLinearKHR-10152"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a Device scope in OpTypeCooperativeMatrixKHR breaks 12243",
      cooperativeMatrix(1L),
      Vector("VUID-StandaloneSpirv-Scope-12243"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a Function pointer to OpCooperativeMatrixLoadKHR breaks 08973",
      cooperativeMatrixLoadFunction,
      Vector("VUID-StandaloneSpirv-Pointer-08973"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an 8-bit Input element breaks 10980",
      storageElement("Input", 8, extra = "OpCapability Int8"),
      Vector("VUID-RuntimeSpirv-None-10980"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "TileImageEXT in the vertex stage breaks 08720",
      tileImage("Vertex"),
      Vector("VUID-StandaloneSpirv-None-08720"),
      graphicsEnvironment
    ),
    Broken(
      "a TileImageEXT variable without TileImageDataEXT breaks 08724",
      tileImage("Fragment", dim = "2D"),
      Vector("VUID-StandaloneSpirv-None-08724"),
      graphicsEnvironment
    ),
    Broken(
      "TileShadingQCOM in the vertex stage breaks 10686",
      tileCapabilityVertex,
      Vector("VUID-StandaloneSpirv-TileShadingQCOM-10686"),
      graphicsEnvironment
    ),
    Broken(
      "NonCoherentTileAttachmentReadQCOM in compute breaks 10687",
      tileModeComputeCoherent,
      Vector("VUID-StandaloneSpirv-Execution-10687"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "TileShadingRateQCOM in fragment breaks 10688",
      tileRateFragment,
      Vector("VUID-StandaloneSpirv-Execution-10688"),
      graphicsEnvironment
    ),
    Broken(
      "TileAttachmentQCOM without the capability breaks 10689",
      tileAttachment(capability = false),
      Vector(
        "VUID-StandaloneSpirv-None-04643",
        "VUID-StandaloneSpirv-DescriptorSet-06491",
        "VUID-StandaloneSpirv-TileAttachmentQCOM-10689"
      ),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "NonCoherentTileAttachmentReadQCOM without the capability breaks 10690",
      tileModeFragmentNoCapability,
      Vector("VUID-StandaloneSpirv-NonCoherentTileAttachmentReadQCOM-10690"),
      graphicsEnvironment
    ),
    Broken(
      "TileShadingRateQCOM without the capability breaks 10691",
      tileRateFragmentNoCapability,
      Vector(
        "VUID-StandaloneSpirv-Execution-10688",
        "VUID-StandaloneSpirv-TileShadingRateQCOM-10691"
      ),
      graphicsEnvironment
    ),
    Broken(
      "TileShadingRateQCOM with LocalSize breaks 10692",
      tileRateCompute,
      Vector("VUID-StandaloneSpirv-TileShadingRateQCOM-10692"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a 3D TileAttachmentQCOM image breaks 10693",
      tileAttachment3D,
      Vector(
        "VUID-StandaloneSpirv-None-04643",
        "VUID-StandaloneSpirv-DescriptorSet-06491",
        "VUID-StandaloneSpirv-OpTypeImage-10693"
      ),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a TileAttachmentQCOM image without Sampled breaks 10694",
      tileAttachmentSampledZero,
      Vector(
        "VUID-StandaloneSpirv-None-04643",
        "VUID-StandaloneSpirv-OpTypeImage-04657",
        "VUID-StandaloneSpirv-DescriptorSet-06491",
        "VUID-StandaloneSpirv-OpTypeImage-10694"
      ),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a TileAttachmentQCOM variable without DescriptorSet or Binding breaks 10695",
      tileAttachment(binding = false),
      Vector(
        "VUID-StandaloneSpirv-None-04643",
        "VUID-StandaloneSpirv-TileAttachmentQCOM-10695"
      ),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a Component on a TileAttachmentQCOM variable breaks 10696",
      tileAttachmentComponent,
      Vector(
        "VUID-StandaloneSpirv-None-04643",
        "VUID-StandaloneSpirv-DescriptorSet-06491",
        "VUID-StandaloneSpirv-Location-06672",
        "VUID-StandaloneSpirv-Component-10583",
        "VUID-StandaloneSpirv-TileAttachmentQCOM-10696"
      ),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an image query on a TileAttachmentQCOM image breaks 10697",
      tileAttachmentQuery,
      Vector(
        "VUID-StandaloneSpirv-None-04643",
        "VUID-StandaloneSpirv-DescriptorSet-06491",
        "VUID-StandaloneSpirv-OpImageQuerySizeLod-04659",
        "VUID-StandaloneSpirv-TileAttachmentQCOM-10697"
      ),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "ViewportRelativeNV in a fragment shader breaks 04672",
      viewportRelative("Fragment", companion = true),
      Vector("VUID-StandaloneSpirv-ViewportRelativeNV-04672"),
      graphicsEnvironment
    ),
    Broken(
      "ViewportRelativeNV without a companion breaks 04673",
      viewportRelative("Vertex", companion = false),
      Vector("VUID-StandaloneSpirv-ViewportRelativeNV-04673"),
      graphicsEnvironment
    ),
    Broken(
      "an Input interface variable containing a PhysicalStorageBuffer pointer breaks 09557",
      interfacePhysicalPointer,
      Vector("VUID-StandaloneSpirv-Input-09557"),
      graphicsEnvironment
    ),
    Broken(
      "a forward pointer to Workgroup breaks 04711",
      forwardPointerWorkgroup,
      Vector("VUID-StandaloneSpirv-OpTypeForwardPointer-04711"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "a 32-bit OpConvertUToPtr under PhysicalStorageBuffer64 breaks 04710",
      convertUToPtr32,
      Vector("VUID-StandaloneSpirv-PhysicalStorageBuffer64-04710"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "ShaderEnqueueAMDX in a vertex shader breaks 09191",
      enqueueVertex,
      Vector("VUID-RuntimeSpirv-ShaderEnqueueAMDX-09191"),
      graphicsEnvironment
    ),
    Broken(
      "GraphARM in a shader module breaks 09922",
      graphCapabilityCompute,
      Vector("VUID-RuntimeSpirv-GraphARM-09922"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an arrayed SubpassData image without InputAttachmentIndex breaks 09644",
      subpassArrayImage(decorate = false),
      Vector("VUID-RuntimeSpirv-OpTypeImage-09644"),
      graphicsEnvironment,
      Some(vulkanDevice())
    ),
    Broken(
      "a non-constant QuadBroadcast index breaks 06276",
      groupBroadcast("GroupNonUniformQuad", "OpGroupNonUniformQuadBroadcast", "OpIAdd %uint %one %two"),
      Vector("VUID-RuntimeSpirv-subgroupBroadcastDynamicId-06276"),
      Validation.Environment.VulkanCompute,
      Some(vulkanDevice())
    ),
    Broken(
      "a non-constant Broadcast id breaks 06277",
      groupBroadcast("GroupNonUniform", "OpGroupNonUniformBroadcast", "OpIAdd %uint %one %two"),
      Vector("VUID-RuntimeSpirv-subgroupBroadcastDynamicId-06277"),
      Validation.Environment.VulkanCompute,
      Some(vulkanDevice())
    ),
    Broken(
      "an OpCopyMemorySized Size that is not a multiple of 4 breaks 11165",
      copyMemorySized(2),
      Vector("VUID-RuntimeSpirv-Size-11165"),
      Validation.Environment.VulkanCompute,
      Some(vulkanDevice())
    ),
    Broken(
      "a gather offset below minTexelGatherOffset breaks 06376",
      imageOffset(gather = true, -9, 0),
      Vector("VUID-RuntimeSpirv-OpImage-06376"),
      Validation.Environment.VulkanCompute,
      Some(vulkanDevice())
    ),
    Broken(
      "a gather offset above maxTexelGatherOffset breaks 06377",
      imageOffset(gather = true, 8, 0),
      Vector("VUID-RuntimeSpirv-OpImage-06377"),
      Validation.Environment.VulkanCompute,
      Some(vulkanDevice())
    ),
    Broken(
      "a sample offset below minTexelOffset breaks 06435",
      imageOffset(gather = false, -9, 0),
      Vector("VUID-RuntimeSpirv-OpImageSample-06435"),
      Validation.Environment.VulkanCompute,
      Some(vulkanDevice())
    ),
    Broken(
      "a sample offset above maxTexelOffset breaks 06436",
      imageOffset(gather = false, 8, 0),
      Vector("VUID-RuntimeSpirv-OpImageSample-06436"),
      Validation.Environment.VulkanCompute,
      Some(vulkanDevice())
    ),
    Broken(
      "an Input pointer to an eight-component vector breaks 12297",
      longVectorPointer("Input"),
      Vector("VUID-RuntimeSpirv-Type-12297"),
      Validation.Environment.VulkanCompute
    ),
    Broken(
      "an OpImageWrite texel with fewer components than the image format breaks 07112",
      imageWrite("%texel2"),
      Vector("VUID-RuntimeSpirv-OpImageWrite-07112"),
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
    accepted(
      "VUID-StandaloneSpirv-Component-04920",
      "Component 3 is accepted",
      componentThreeScalar,
      graphicsEnvironment
    ),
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
    ),
    accepted("VUID-StandaloneSpirv-None-04634", "a non-recursive call is accepted", nonRecursiveCall),
    accepted("VUID-StandaloneSpirv-None-04635", "Logical addressing is accepted", compute),
    accepted(
      "VUID-StandaloneSpirv-None-04636",
      "a Workgroup execution scope in compute is accepted",
      barrierModule("GLCompute", 2, 2, 0)
    ),
    accepted(
      "VUID-StandaloneSpirv-None-04637",
      "a Workgroup execution scope in compute is accepted",
      barrierModule("GLCompute", 2, 2, 0)
    ),
    accepted(
      "VUID-StandaloneSpirv-None-04638",
      "a Subgroup memory scope is accepted",
      barrierModule("GLCompute", 2, 3, 0, capabilities = "OpCapability GroupNonUniform")
    ),
    accepted(
      "VUID-StandaloneSpirv-None-07321",
      "a Workgroup memory scope in compute is accepted",
      barrierModule("GLCompute", 2, 2, 0)
    ),
    accepted(
      "VUID-StandaloneSpirv-None-04641",
      "an Invocation memory scope with Relaxed is accepted",
      barrierModule("GLCompute", 2, 4, 0)
    ),
    accepted(
      "VUID-StandaloneSpirv-None-04642",
      "a Subgroup scope on a group operation is accepted",
      groupModule(3, "OpCapability GroupNonUniform")
    ),
    accepted(
      "VUID-StandaloneSpirv-SubgroupVoteKHR-07951",
      "a Subgroup memory scope with GroupNonUniform is accepted",
      barrierModule("GLCompute", 2, 3, 0, capabilities = "OpCapability GroupNonUniform")
    ),
    accepted(
      "VUID-StandaloneSpirv-OpControlBarrier-04682",
      "a Subgroup execution scope in a vertex barrier is accepted",
      barrierModule("Vertex", 3, 1, 0),
      graphicsEnvironment
    ),
    accepted("VUID-StandaloneSpirv-None-10685", "a compute entry point with a local size is accepted", compute),
    accepted(
      "VUID-StandaloneSpirv-None-10685",
      "a compute entry point with a local size id is accepted",
      computeLocalSizeId
    ),
    accepted(
      "VUID-StandaloneSpirv-OpEntryPoint-06674",
      "one statically used PushConstant variable is accepted",
      onePushConstantUse
    ),
    accepted(
      "VUID-StandaloneSpirv-MemorySemantics-10865",
      "a single memory order bit is accepted",
      atomicExchangeValid
    ),
    accepted(
      "VUID-StandaloneSpirv-MemorySemantics-10866",
      "no SequentiallyConsistent is accepted",
      atomicExchangeValid
    ),
    accepted("VUID-StandaloneSpirv-MemorySemantics-10867", "Release on OpAtomicStore is accepted", atomicStoreValid),
    accepted("VUID-StandaloneSpirv-MemorySemantics-10868", "Acquire on OpAtomicLoad is accepted", atomicLoadValid),
    accepted("VUID-StandaloneSpirv-MemorySemantics-10869", "a non-Relaxed barrier is accepted", memoryBarrierValid),
    accepted(
      "VUID-StandaloneSpirv-MemorySemantics-10870",
      "an order with a storage bit is accepted",
      atomicExchangeValid
    ),
    accepted(
      "VUID-StandaloneSpirv-MemorySemantics-10871",
      "a storage bit with an order is accepted",
      atomicExchangeValid
    ),
    accepted(
      "VUID-StandaloneSpirv-MemorySemantics-10872",
      "MakeAvailable with Release is accepted",
      atomicModule("%sem = OpConstant %uint 8452", "%x = OpAtomicExchange %uint %ptr %scopeW %sem %one")
    ),
    accepted(
      "VUID-StandaloneSpirv-MemorySemantics-10873",
      "MakeVisible with Acquire is accepted",
      atomicModule("%sem = OpConstant %uint 16642", "%x = OpAtomicExchange %uint %ptr %scopeW %sem %one")
    ),
    accepted(
      "VUID-StandaloneSpirv-MemorySemantics-10874",
      "a barrier without Volatile is accepted",
      memoryBarrierValid
    ),
    accepted(
      "VUID-StandaloneSpirv-UnequalMemorySemantics-10875",
      "matching compare-exchange semantics are accepted",
      compareExchangeValid
    ),
    accepted(
      "VUID-StandaloneSpirv-UnequalMemorySemantics-10876",
      "matching compare-exchange semantics are accepted",
      compareExchangeValid
    ),
    accepted(
      "VUID-StandaloneSpirv-UnequalMemorySemantics-10877",
      "matching compare-exchange semantics are accepted",
      compareExchangeValid
    ),
    accepted(
      "VUID-StandaloneSpirv-UnequalMemorySemantics-10878",
      "matching compare-exchange semantics are accepted",
      compareExchangeValid
    ),
    accepted(
      "VUID-StandaloneSpirv-UnequalMemorySemantics-10879",
      "matching compare-exchange semantics are accepted",
      compareExchangeValid
    ),
    accepted(
      "VUID-StandaloneSpirv-PushConstant-06675",
      "a PushConstant Block is accepted",
      richGraphics,
      graphicsEnvironment
    ),
    accepted("VUID-StandaloneSpirv-Uniform-06676", "a Uniform Block is accepted", richGraphics, graphicsEnvironment),
    accepted(
      "VUID-StandaloneSpirv-UniformConstant-06677",
      "descriptor decorations are accepted",
      richGraphics,
      graphicsEnvironment
    ),
    accepted("VUID-StandaloneSpirv-InputAttachmentIndex-06678", "no InputAttachmentIndex is accepted", compute),
    accepted(
      "VUID-StandaloneSpirv-DescriptorSet-06491",
      "descriptor storage classes are accepted",
      richGraphics,
      graphicsEnvironment
    ),
    accepted("VUID-StandaloneSpirv-Input-07290", "no Bool interface variable is accepted", compute),
    accepted(
      "VUID-StandaloneSpirv-OpUntypedVariableKHR-11167",
      "an untyped Workgroup variable with Data Type is accepted",
      untypedWorkgroupWithDataType
    ),
    accepted(
      "VUID-StandaloneSpirv-OpUntypedVariableKHR-11347",
      "an untyped UniformConstant image variable with Data Type is accepted",
      untypedUniformConstantImage
    ),
    accepted("VUID-StandaloneSpirv-OpTypeFloat-10370", "no BFloat16 interface is accepted", compute),
    accepted("VUID-StandaloneSpirv-OpTypeFloat-10823", "no Float8 interface is accepted", compute),
    accepted("VUID-StandaloneSpirv-Result-11336", "a sampler load from a descriptor is accepted", descriptorLoads),
    accepted("VUID-StandaloneSpirv-Result-11337", "an image load from a descriptor is accepted", descriptorLoads),
    accepted(
      "VUID-StandaloneSpirv-Result-11339",
      "an acceleration structure load from a descriptor is accepted",
      descriptorLoads
    ),
    accepted(
      "VUID-StandaloneSpirv-OpTypeUntypedPointerKHR-11417",
      "an untyped Workgroup pointer is accepted",
      untypedWorkgroupWithDataType
    ),
    accepted("VUID-StandaloneSpirv-OpTypeImage-06924", "no opaque store is accepted", compute),
    accepted(
      "VUID-StandaloneSpirv-Uniform-06925",
      "no Uniform Block store is accepted",
      richGraphics,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-OpTypeRuntimeArray-04680",
      "a runtime array in a StorageBuffer Block is accepted",
      storageBufferRuntimeArray
    ),
    accepted(
      "VUID-StandaloneSpirv-OpArrayLength-11805",
      "OpArrayLength on a StorageBuffer runtime array is accepted",
      storageBufferRuntimeArray
    ),
    accepted("VUID-StandaloneSpirv-None-04667", "no structure contains an opaque type", compute),
    accepted("VUID-StandaloneSpirv-None-04686", "an atomic on a Workgroup pointer is accepted", atomicExchangeValid),
    accepted(
      "VUID-StandaloneSpirv-Base-07650",
      "an OpPtrAccessChain on a StorageBuffer base is accepted",
      ptrAccessChainStorageBufferVariablePointers
    ),
    accepted(
      "VUID-StandaloneSpirv-Base-07651",
      "an OpPtrAccessChain on a Workgroup base with VariablePointers is accepted",
      ptrAccessChainWorkgroupVariablePointers
    ),
    accepted(
      "VUID-StandaloneSpirv-Base-07652",
      "an OpPtrAccessChain on a StorageBuffer base with VariablePointers is accepted",
      ptrAccessChainStorageBufferVariablePointers
    ),
    accepted("VUID-StandaloneSpirv-OpTypeImage-04656", "a 32-bit float Sampled Type is accepted", sampledImageValid),
    accepted(
      "VUID-StandaloneSpirv-OpTypeSampledImage-06671",
      "an OpTypeSampledImage of a sampled image is accepted",
      sampledImageValid
    ),
    accepted("VUID-StandaloneSpirv-Image-04965", "an Unknown Image Format is accepted", sampledImageValid),
    accepted(
      "VUID-StandaloneSpirv-Image-04965",
      "a SignExtend access of a signed Image Format is accepted",
      imageFormatSignExtend
    ),
    accepted(
      "VUID-StandaloneSpirv-OpImageTexelPointer-04658",
      "an atomic texel pointer with format R32f is accepted",
      texelPointerAtomicValid
    ),
    accepted(
      "VUID-StandaloneSpirv-OpUntypedImageTexelPointerEXT-11416",
      "an atomic untyped texel pointer with format R32f is accepted",
      untypedTexelPointerValid
    ),
    accepted(
      "VUID-StandaloneSpirv-OpImageQuerySizeLod-04659",
      "an OpImageQuerySizeLod on a sampled image is accepted",
      imageQuerySampled
    ),
    accepted(
      "VUID-StandaloneSpirv-OpTypeImage-06214",
      "a non-arrayed SubpassData storage image is accepted",
      subpassZeroCoordinates
    ),
    accepted(
      "VUID-StandaloneSpirv-SubpassData-04660",
      "zero SubpassData coordinates are accepted",
      subpassZeroCoordinates
    ),
    accepted(
      "VUID-StandaloneSpirv-Offset-04865",
      "an Offset on a sampled image is accepted",
      imageOffsetSampled
    ),
    accepted(
      "VUID-StandaloneSpirv-OpImageGather-04664",
      "a constant gather Component is accepted",
      gatherComponentConstant
    ),
    accepted("VUID-StandaloneSpirv-OpImage-04777", "an OpImageDrefGather on a 2D image is accepted", dref2D),
    accepted(
      "VUID-StandaloneSpirv-Result-04780",
      "a four-component OpImageRead result is accepted",
      imageReadFour
    ),
    accepted(
      "VUID-StandaloneSpirv-Location-06672",
      "Location on interface variables is accepted",
      graphics,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-Location-04916",
      "a vector Input with Location is accepted",
      graphics,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-Location-04917",
      "a vector Input with Location is accepted",
      graphics,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-Location-04918",
      "a struct with a variable Location and no member Location is accepted",
      structWithVariableLocation,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-Location-04919",
      "a Block struct with member Locations is accepted",
      blockStructWithMemberLocation,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-Component-10583",
      "Component on a vector is accepted",
      componentValid,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-Component-04921",
      "Component 0 on a vec2 is accepted",
      componentValid,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-Component-04922",
      "Component 0 on a two-component double vector is accepted",
      component64VectorValid,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-Component-04923",
      "Component 0 on a double scalar is accepted",
      interfaceModule(
        "Vertex",
        interface = "%in",
        decorations = """|OpDecorate %in Location 0
                         |OpDecorate %in Component 0""".stripMargin,
        types = doubleScalarInput
      ),
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-Component-07703",
      "Component on a two-component double vector is accepted",
      component64VectorValid,
      graphicsEnvironment
    ),
    accepted("VUID-StandaloneSpirv-Execution-10584", "no array of arrays is accepted", graphics, graphicsEnvironment),
    accepted("VUID-StandaloneSpirv-Execution-10585", "no array of arrays is accepted", graphics, graphicsEnvironment),
    accepted(
      "VUID-StandaloneSpirv-Output-10586",
      "distinct vertex Outputs are accepted",
      graphics,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-Output-10586",
      "Outputs at the same location in different streams are accepted",
      geometryStreamOutputs,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-Output-10586",
      "a Patch and a non-Patch Output at one location are accepted",
      patchAndNonPatchOutputs,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-Output-10587",
      "distinct fragment Outputs are accepted",
      graphics,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-Input-10588",
      "distinct fragment Inputs are accepted",
      graphics,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-Input-10604",
      "one interpolation for a Location is accepted",
      graphics,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-PerVertexKHR-06777",
      "PerVertexKHR on a fragment Input array is accepted",
      perVertexFragmentInputArray,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-Input-06778",
      "PerVertexKHR on a fragment Input array is accepted",
      perVertexFragmentInputArray,
      graphicsEnvironment
    ),
    accepted("VUID-StandaloneSpirv-OpEntryPoint-08721", "distinct Inputs are accepted", graphics, graphicsEnvironment),
    accepted("VUID-StandaloneSpirv-OpEntryPoint-08722", "distinct Outputs are accepted", graphics, graphicsEnvironment),
    accepted(
      "VUID-StandaloneSpirv-OpEntryPoint-08722",
      "Fragment Outputs at one location with different Index values are accepted",
      dualSourceFragmentOutputs,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-OpEntryPoint-08722",
      "mesh shader per-vertex Output arrays are accepted",
      meshPerVertexOutputs,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-OpGroupNonUniformBallotBitCount-04685",
      "a Reduce ballot bit count is accepted",
      groupBallotModule("Reduce")
    ),
    accepted(
      "VUID-StandaloneSpirv-Function-04681",
      "a Function variable containing a spec-constant-sized array is accepted",
      specConstantArrayModule("Function")
    ),
    accepted(
      "VUID-StandaloneSpirv-Function-12294",
      "a Function variable containing a spec-constant-sized vector is accepted",
      specConstantVectorModule("Function")
    ),
    accepted(
      "VUID-StandaloneSpirv-UniformBufferArrayDynamicIndexing-10127",
      "a constant index into a uniform buffer array is accepted",
      descriptorArrayModule("Uniform", uniformBufferArrayPrelude, constantIndex._1, constantIndex._2)
    ),
    accepted(
      "VUID-StandaloneSpirv-SampledImageArrayDynamicIndexing-10128",
      "a constant index into a sampled image array is accepted",
      descriptorArrayModule("UniformConstant", sampledImageArrayPrelude, constantIndex._1, constantIndex._2)
    ),
    accepted(
      "VUID-StandaloneSpirv-StorageBufferArrayDynamicIndexing-10129",
      "a constant index into a storage buffer array is accepted",
      descriptorArrayModule("StorageBuffer", storageBufferArrayPrelude, constantIndex._1, constantIndex._2)
    ),
    accepted(
      "VUID-StandaloneSpirv-StorageImageArrayDynamicIndexing-10130",
      "a constant index into a storage image array is accepted",
      descriptorArrayModule("UniformConstant", storageImageArrayPrelude, constantIndex._1, constantIndex._2)
    ),
    accepted(
      "VUID-StandaloneSpirv-InputAttachmentArrayDynamicIndexing-10131",
      "a constant index into an input attachment array is accepted",
      descriptorArrayModule("UniformConstant", inputAttachmentArrayPrelude, constantIndex._1, constantIndex._2)
    ),
    accepted(
      "VUID-StandaloneSpirv-UniformTexelBufferArrayDynamicIndexing-10132",
      "a constant index into a uniform texel buffer array is accepted",
      descriptorArrayModule("UniformConstant", uniformTexelArrayPrelude, constantIndex._1, constantIndex._2)
    ),
    accepted(
      "VUID-StandaloneSpirv-StorageTexelBufferArrayDynamicIndexing-10133",
      "a constant index into a storage texel buffer array is accepted",
      descriptorArrayModule("UniformConstant", storageTexelArrayPrelude, constantIndex._1, constantIndex._2)
    ),
    accepted("VUID-StandaloneSpirv-Offset-04687", "an aligned 64-bit Offset is accepted", offsetValid),
    accepted("VUID-StandaloneSpirv-Offset-04691", "an aligned 32-bit Offset is accepted", offsetValid),
    accepted("VUID-StandaloneSpirv-Offset-04692", "32-bit and 64-bit members are accepted", offsetValid),
    accepted("VUID-StandaloneSpirv-Offset-04689", "an 8-byte multiple block is accepted", offsetValid),
    accepted("VUID-StandaloneSpirv-Offset-04690", "an 8-byte aligned first member is accepted", offsetValid),
    accepted("VUID-StandaloneSpirv-Offset-04716", "Offset with XfbBuffer and XfbStride is accepted", xfbValid),
    accepted("VUID-StandaloneSpirv-XfbBuffer-04693", "identical XfbStride values are accepted", xfbValid),
    accepted("VUID-StandaloneSpirv-Stream-04694", "a single Stream value is accepted", xfbValid),
    accepted("VUID-StandaloneSpirv-XfbBuffer-04696", "non-overlapping XfbBuffer ranges are accepted", xfbValid),
    accepted("VUID-StandaloneSpirv-XfbBuffer-04697", "one inherited XfbBuffer is accepted", xfbValid),
    accepted("VUID-StandaloneSpirv-BuiltIn-04668", "listed BuiltIns are accepted", richGraphics, graphicsEnvironment),
    accepted("VUID-StandaloneSpirv-None-10684", "a laid out Block is accepted", offsetValid),
    accepted("VUID-StandaloneSpirv-FPRoundingMode-04675", "an RTE rounding mode is accepted", compute),
    accepted(
      "VUID-StandaloneSpirv-Invariant-04677",
      "Invariant on an Input is accepted",
      invariantInput,
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-OpReadClockKHR-04652",
      "a Subgroup clock scope is accepted",
      readClock(3L)
    ),
    accepted(
      "VUID-StandaloneSpirv-DerivativeGroupQuadsKHR-10151",
      "a Quad derivative mode with an even local size is accepted",
      derivativeCompute("DerivativeGroupQuadsKHR", "ComputeDerivativeGroupQuadsKHR", "LocalSize 2 2 1")
    ),
    accepted(
      "VUID-StandaloneSpirv-DerivativeGroupLinearKHR-10152",
      "a Linear derivative mode with a local size divisible by four is accepted",
      derivativeCompute("DerivativeGroupLinearKHR", "ComputeDerivativeGroupLinearKHR", "LocalSize 2 2 1")
    ),
    accepted(
      "VUID-StandaloneSpirv-Scope-12243",
      "a Subgroup scope in OpTypeCooperativeMatrixKHR is accepted",
      cooperativeMatrix(3L)
    ),
    accepted(
      "VUID-StandaloneSpirv-Pointer-08973",
      "a Workgroup pointer to OpCooperativeMatrixLoadKHR is accepted",
      cooperativeMatrixLoadWorkgroup
    ),
    accepted("VUID-RuntimeSpirv-None-10980", "no 8-bit Input element is accepted", compute),
    accepted(
      "VUID-StandaloneSpirv-None-08720",
      "TileImageEXT in fragment is accepted",
      tileImage("Fragment"),
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-None-08724",
      "a TileImageDataEXT tile image is accepted",
      tileImage("Fragment"),
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-TileShadingQCOM-10686",
      "TileShadingQCOM in the compute stage is accepted",
      tileCapabilityCompute
    ),
    accepted(
      "VUID-StandaloneSpirv-Execution-10687",
      "NonCoherentTileAttachmentReadQCOM in fragment is accepted",
      tileModeFragmentCoherent,
      graphicsEnvironment
    ),
    accepted("VUID-StandaloneSpirv-Execution-10688", "no tile shading rate is accepted", compute),
    accepted("VUID-StandaloneSpirv-TileAttachmentQCOM-10689", "no tile attachment is accepted", compute),
    accepted("VUID-StandaloneSpirv-NonCoherentTileAttachmentReadQCOM-10690", "no tile mode is accepted", compute),
    accepted("VUID-StandaloneSpirv-TileShadingRateQCOM-10691", "no tile shading rate is accepted", compute),
    accepted("VUID-StandaloneSpirv-TileShadingRateQCOM-10692", "no tile shading rate is accepted", compute),
    accepted("VUID-StandaloneSpirv-OpTypeImage-10693", "no tile attachment is accepted", compute),
    accepted("VUID-StandaloneSpirv-OpTypeImage-10694", "no tile attachment is accepted", compute),
    accepted("VUID-StandaloneSpirv-TileAttachmentQCOM-10695", "no tile attachment is accepted", compute),
    accepted("VUID-StandaloneSpirv-TileAttachmentQCOM-10696", "no tile attachment is accepted", compute),
    accepted("VUID-StandaloneSpirv-TileAttachmentQCOM-10697", "no tile attachment is accepted", compute),
    accepted(
      "VUID-StandaloneSpirv-ViewportRelativeNV-04672",
      "ViewportRelativeNV on a Layer output in the vertex stage is accepted",
      viewportRelative("Vertex", companion = true),
      graphicsEnvironment
    ),
    accepted(
      "VUID-StandaloneSpirv-ViewportRelativeNV-04673",
      "ViewportRelativeNV with a companion is accepted",
      viewportRelative("Vertex", companion = true),
      graphicsEnvironment
    ),
    accepted("VUID-StandaloneSpirv-Input-09557", "no interface pointer is accepted", compute),
    accepted("VUID-StandaloneSpirv-OpTypeForwardPointer-04711", "no forward pointer is accepted", compute),
    accepted("VUID-StandaloneSpirv-PhysicalStorageBuffer64-04710", "no pointer conversion is accepted", compute),
    accepted("VUID-RuntimeSpirv-ShaderEnqueueAMDX-09191", "ShaderEnqueueAMDX in compute is accepted", enqueueCompute),
    accepted("VUID-RuntimeSpirv-GraphARM-09922", "no GraphARM capability is accepted", compute),
    accepted(
      "VUID-RuntimeSpirv-OpTypeImage-09644",
      "an arrayed SubpassData image with InputAttachmentIndex is accepted",
      subpassArrayImage(decorate = true),
      graphicsEnvironment
    ),
    accepted(
      "VUID-RuntimeSpirv-subgroupBroadcastDynamicId-06276",
      "a constant QuadBroadcast index is accepted",
      groupBroadcast("GroupNonUniformQuad", "OpGroupNonUniformQuadBroadcast", "OpConstant %uint 0")
    ),
    accepted(
      "VUID-RuntimeSpirv-subgroupBroadcastDynamicId-06277",
      "a constant Broadcast id is accepted",
      groupBroadcast("GroupNonUniform", "OpGroupNonUniformBroadcast", "OpConstant %uint 0")
    ),
    accepted("VUID-RuntimeSpirv-Size-11165", "a Size that is a multiple of 4 is accepted", copyMemorySized(4)),
    accepted(
      "VUID-RuntimeSpirv-OpImage-06376",
      "a gather offset within the device range is accepted",
      imageOffset(gather = true, 0, 0),
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-OpImage-06377",
      "a gather offset within the device range is accepted",
      imageOffset(gather = true, 0, 0),
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-OpImageSample-06435",
      "a sample offset within the device range is accepted",
      imageOffset(gather = false, 0, 0),
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-OpImageSample-06436",
      "a sample offset within the device range is accepted",
      imageOffset(gather = false, 0, 0),
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-Type-12297",
      "a Function pointer to an eight-component vector is accepted",
      longVectorPointer("Function")
    ),
    accepted(
      "VUID-RuntimeSpirv-OpImageWrite-07112",
      "an OpImageWrite texel with as many components as the image format is accepted",
      imageWrite("%texel4")
    )
  )

  private val deviceBrokenCases: Vector[Broken] = Vector(
    Broken(
      "a LocalSize x above maxComputeWorkGroupSize[0] breaks 06429",
      computeWith(mode = "LocalSize 2048 1 1"),
      Vector("VUID-RuntimeSpirv-x-06429"),
      Validation.Environment.VulkanCompute,
      Some(vulkanDevice(invocations = 4096L))
    ),
    Broken(
      "a LocalSize y above maxComputeWorkGroupSize[1] breaks 06430",
      computeWith(mode = "LocalSize 1 2048 1"),
      Vector("VUID-RuntimeSpirv-y-06430"),
      Validation.Environment.VulkanCompute,
      Some(vulkanDevice(invocations = 4096L))
    ),
    Broken(
      "a LocalSize z above maxComputeWorkGroupSize[2] breaks 06431",
      computeWith(mode = "LocalSize 1 1 128"),
      Vector("VUID-RuntimeSpirv-z-06431"),
      Validation.Environment.VulkanCompute,
      Some(vulkanDevice())
    ),
    Broken(
      "a LocalSize product above maxComputeWorkGroupInvocations breaks 06432",
      computeWith(mode = "LocalSize 64 32 1"),
      Vector("VUID-RuntimeSpirv-x-06432"),
      Validation.Environment.VulkanCompute,
      Some(vulkanDevice())
    ),
    Broken(
      "a Workgroup variable above maxComputeSharedMemorySize breaks 06530",
      workgroupMemory(16385),
      Vector("VUID-RuntimeSpirv-Workgroup-06530"),
      Validation.Environment.VulkanCompute,
      Some(vulkanDevice())
    ),
    Broken(
      "LocalSizeId without maintenance4 breaks 06434",
      computeWith(
        mode = "LocalSizeId %uint_1 %uint_1 %uint_1",
        types = "%uint = OpTypeInt 32 0\n%uint_1 = OpConstant %uint 1"
      ),
      Vector("VUID-RuntimeSpirv-LocalSizeId-06434"),
      Validation.Environment.VulkanCompute,
      Some(withoutFeature("maintenance4"))
    ),
    Broken(
      "a 64-bit group operation without extended types breaks 06275",
      groupOperation,
      Vector("VUID-RuntimeSpirv-None-06275"),
      Validation.Environment.VulkanCompute,
      Some(withoutFeature("shaderSubgroupExtendedTypes"))
    ),
    Broken(
      "a 64-bit storage buffer atomic without the feature breaks 06278",
      atomic64("StorageBuffer"),
      Vector("VUID-RuntimeSpirv-None-06278"),
      Validation.Environment.VulkanCompute,
      Some(withoutFeature("shaderBufferInt64Atomics"))
    ),
    Broken(
      "a 64-bit Workgroup atomic without the feature breaks 06279",
      atomic64("Workgroup"),
      Vector("VUID-RuntimeSpirv-None-06279"),
      Validation.Environment.VulkanCompute,
      Some(withoutFeature("shaderSharedInt64Atomics"))
    ),
    Broken(
      "a 16-bit storage buffer element without the feature breaks 11161",
      storageElement("StorageBuffer", 16),
      Vector("VUID-RuntimeSpirv-storageBuffer16BitAccess-11161"),
      Validation.Environment.VulkanCompute,
      Some(withoutFeature("storageBuffer16BitAccess", "storageBuffer8BitAccess"))
    ),
    Broken(
      "a 16-bit uniform member without the feature breaks 06332",
      storageElement("Uniform", 16),
      Vector("VUID-RuntimeSpirv-uniformAndStorageBuffer16BitAccess-06332"),
      Validation.Environment.VulkanCompute,
      Some(withoutFeature("uniformAndStorageBuffer16BitAccess", "uniformAndStorageBuffer8BitAccess"))
    ),
    Broken(
      "a 16-bit push constant element without the feature breaks 06333",
      storageElement("PushConstant", 16),
      Vector("VUID-RuntimeSpirv-storagePushConstant16-06333"),
      Validation.Environment.VulkanCompute,
      Some(withoutFeature("storagePushConstant16", "storagePushConstant8"))
    ),
    Broken(
      "a 16-bit input element without the feature breaks 11162",
      storageElement("Input", 16),
      Vector("VUID-RuntimeSpirv-storageInputOutput16-11162"),
      Validation.Environment.VulkanCompute,
      Some(withoutFeature("storageInputOutput16"))
    ),
    Broken(
      "an 8-bit storage buffer element without the feature breaks 06328",
      storageElement("StorageBuffer", 8),
      Vector("VUID-RuntimeSpirv-storageBuffer8BitAccess-06328"),
      Validation.Environment.VulkanCompute,
      Some(withoutFeature("storageBuffer8BitAccess"))
    ),
    Broken(
      "an 8-bit uniform member without the feature breaks 06329",
      storageElement("Uniform", 8),
      Vector("VUID-RuntimeSpirv-uniformAndStorageBuffer8BitAccess-06329"),
      Validation.Environment.VulkanCompute,
      Some(withoutFeature("uniformAndStorageBuffer8BitAccess"))
    ),
    Broken(
      "an 8-bit push constant element without the feature breaks 06330",
      storageElement("PushConstant", 8),
      Vector("VUID-RuntimeSpirv-storagePushConstant8-06330"),
      Validation.Environment.VulkanCompute,
      Some(withoutFeature("storagePushConstant8"))
    ),
    Broken(
      "a Subgroup group operation in a stage the device does not support breaks 06343",
      vertexGroupOperation,
      Vector("VUID-RuntimeSpirv-None-06343"),
      graphicsEnvironment,
      Some(vulkanDevice())
    ),
    Broken(
      "a Device memory scope without device scope breaks 06265",
      memoryBarrier(1L),
      Vector("VUID-RuntimeSpirv-vulkanMemoryModel-06265"),
      Validation.Environment.VulkanCompute,
      Some(withoutFeature("vulkanMemoryModelDeviceScope"))
    ),
    Broken(
      "a QueueFamily memory scope without the memory model breaks 06266",
      memoryBarrier(5L),
      Vector("VUID-RuntimeSpirv-vulkanMemoryModel-06266"),
      Validation.Environment.VulkanCompute,
      Some(withoutFeature("vulkanMemoryModel"))
    ),
    Broken(
      "a Subgroup clock scope without the feature breaks 06267",
      readClock(3L),
      Vector("VUID-RuntimeSpirv-shaderSubgroupClock-06267"),
      Validation.Environment.VulkanCompute,
      Some(withoutFeature("shaderSubgroupClock"))
    ),
    Broken(
      "a Device clock scope without the feature breaks 06268",
      readClock(1L),
      Vector("VUID-RuntimeSpirv-shaderDeviceClock-06268"),
      Validation.Environment.VulkanCompute,
      Some(withoutFeature("shaderDeviceClock"))
    ),
    Broken(
      "a storage image without NonWritable breaks 07954",
      storageImage + "\nOpDecorate %var NonReadable",
      Vector("VUID-RuntimeSpirv-apiVersion-07954"),
      Validation.Environment.VulkanCompute,
      Some(vulkanDevice())
    ),
    Broken(
      "a storage image without NonReadable breaks 07955",
      storageImage + "\nOpDecorate %var NonWritable",
      Vector("VUID-RuntimeSpirv-apiVersion-07955"),
      Validation.Environment.VulkanCompute,
      Some(vulkanDevice())
    ),
    Broken(
      "a SubpassData image without InputAttachmentIndex breaks 09558",
      subpassImage,
      Vector("VUID-RuntimeSpirv-None-09558"),
      graphicsEnvironment,
      Some(withoutFeature("dynamicRenderingLocalRead"))
    ),
    Broken(
      "early and late fragment test modes without the feature break 06767 to 06773",
      fragmentMode(
        "EarlyAndLateFragmentTestsAMD",
        "StencilRefUnchangedFrontAMD",
        "StencilRefUnchangedBackAMD",
        "StencilRefGreaterFrontAMD",
        "StencilRefGreaterBackAMD",
        "StencilRefLessFrontAMD",
        "StencilRefLessBackAMD"
      ),
      Vector(
        "VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06767",
        "VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06768",
        "VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06769",
        "VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06770",
        "VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06771",
        "VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06772",
        "VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06773"
      ),
      graphicsEnvironment,
      Some(vulkanDevice())
    ),
    Broken(
      "a ClusterSize without the feature breaks 09566",
      rotateCluster,
      Vector("VUID-RuntimeSpirv-shaderSubgroupRotateClustered-09566"),
      Validation.Environment.VulkanCompute,
      Some(vulkanDevice())
    ),
    Broken(
      "a Workgroup initializer without the feature breaks 06372",
      workgroupZeroInitializer,
      Vector("VUID-RuntimeSpirv-shaderZeroInitializeWorkgroupMemory-06372"),
      Validation.Environment.VulkanCompute,
      Some(vulkanDevice())
    ),
    Broken(
      "an Offset on a non-gather image instruction without maintenance8 breaks 10213",
      imageOffsetSampled,
      Vector("VUID-RuntimeSpirv-Offset-10213"),
      Validation.Environment.VulkanCompute,
      Some(vulkanDevice())
    ),
    Broken(
      "an eight-component vector without longVector breaks 12295",
      longVector,
      Vector("VUID-RuntimeSpirv-None-12295"),
      Validation.Environment.VulkanCompute,
      Some(vulkanDevice())
    ),
    Broken(
      "an unsized array as the last Uniform Block member without the feature breaks 11806",
      uniformUnsizedArray,
      Vector("VUID-RuntimeSpirv-shaderUniformBufferUnsizedArray-11806"),
      Validation.Environment.VulkanCompute,
      Some(vulkanDevice())
    ),
    Broken(
      "a 64-bit bit count without maintenance9 breaks 10824",
      bitCount64,
      Vector("VUID-RuntimeSpirv-None-10824"),
      Validation.Environment.VulkanCompute,
      Some(vulkanDevice())
    ),
    Broken(
      "a vertex input matrix past maxVertexInputAttributes breaks 06272",
      vertexLocation(14),
      Vector("VUID-RuntimeSpirv-Location-06272"),
      graphicsEnvironment,
      Some(vulkanDevice())
    ),
    Broken(
      "a fragment storage buffer that is not NonWritable breaks 06340",
      storageBuffer("Fragment"),
      Vector("VUID-RuntimeSpirv-NonWritable-06340"),
      graphicsEnvironment,
      Some(vulkanDevice())
    ),
    Broken(
      "a vertex storage buffer that is not NonWritable breaks 06341",
      storageBuffer("Vertex"),
      Vector("VUID-RuntimeSpirv-NonWritable-06341"),
      graphicsEnvironment,
      Some(vulkanDevice())
    ),
    Broken(
      "a fragment storage buffer with one member not NonWritable breaks 06340",
      storageBuffer("Fragment", "OpMemberDecorate %block 0 NonWritable"),
      Vector("VUID-RuntimeSpirv-NonWritable-06340"),
      graphicsEnvironment,
      Some(vulkanDevice())
    )
  )

  private val deviceAcceptedCases: Vector[Accepted] = Vector(
    accepted(
      "VUID-RuntimeSpirv-x-06429",
      "a LocalSize within maxComputeWorkGroupSize[0] is accepted",
      computeWith(mode = "LocalSize 2 1 1"),
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-y-06430",
      "a LocalSize within maxComputeWorkGroupSize[1] is accepted",
      computeWith(mode = "LocalSize 1 2 1"),
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-z-06431",
      "a LocalSize within maxComputeWorkGroupSize[2] is accepted",
      computeWith(mode = "LocalSize 1 1 2"),
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-x-06432",
      "a LocalSize product within maxComputeWorkGroupInvocations is accepted",
      computeWith(mode = "LocalSize 16 16 4"),
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-Workgroup-06530",
      "Workgroup storage exactly at maxComputeSharedMemorySize is accepted",
      workgroupMemory(16384),
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-LocalSizeId-06434",
      "LocalSizeId with maintenance4 is accepted",
      computeWith(
        mode = "LocalSizeId %uint_1 %uint_1 %uint_1",
        types = "%uint = OpTypeInt 32 0\n%uint_1 = OpConstant %uint 1"
      ),
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-None-06275",
      "a 64-bit group operation with extended types is accepted",
      groupOperation,
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-None-06278",
      "a 64-bit storage buffer atomic with the feature is accepted",
      atomic64("StorageBuffer"),
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-None-06279",
      "a 64-bit Workgroup atomic with the feature is accepted",
      atomic64("Workgroup"),
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-storageBuffer16BitAccess-11161",
      "a 16-bit storage buffer element with the feature is accepted",
      storageElement("StorageBuffer", 16),
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-uniformAndStorageBuffer16BitAccess-06332",
      "a 16-bit uniform member with the feature is accepted",
      storageElement("Uniform", 16),
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-storagePushConstant16-06333",
      "a 16-bit push constant element with the feature is accepted",
      storageElement("PushConstant", 16),
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-storageInputOutput16-11162",
      "a 16-bit input element with the feature is accepted",
      storageElement("Input", 16),
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-storageBuffer8BitAccess-06328",
      "an 8-bit storage buffer element with the feature is accepted",
      storageElement("StorageBuffer", 8),
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-uniformAndStorageBuffer8BitAccess-06329",
      "an 8-bit uniform member with the feature is accepted",
      storageElement("Uniform", 8),
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-storagePushConstant8-06330",
      "an 8-bit push constant element with the feature is accepted",
      storageElement("PushConstant", 8),
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-uniformAndStorageBuffer16BitAccess-06332",
      "a 16-bit BufferBlock member without the feature is accepted",
      storageElement("Uniform", 16, blockDecoration = "BufferBlock"),
      device = Some(withoutFeature("uniformAndStorageBuffer16BitAccess", "uniformAndStorageBuffer8BitAccess"))
    ),
    accepted(
      "VUID-RuntimeSpirv-uniformAndStorageBuffer8BitAccess-06329",
      "an 8-bit BufferBlock member without the feature is accepted",
      storageElement("Uniform", 8, blockDecoration = "BufferBlock"),
      device = Some(withoutFeature("uniformAndStorageBuffer8BitAccess"))
    ),
    accepted(
      "VUID-RuntimeSpirv-None-06343",
      "a Subgroup group operation in a supported stage is accepted",
      groupOperation,
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-vulkanMemoryModel-06265",
      "a Device memory scope with device scope is accepted",
      memoryBarrier(1L),
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-vulkanMemoryModel-06266",
      "a QueueFamily memory scope with the memory model is accepted",
      memoryBarrier(5L),
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-shaderSubgroupClock-06267",
      "a Subgroup clock scope with the feature is accepted",
      readClock(3L),
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-shaderDeviceClock-06268",
      "a Device clock scope with the feature is accepted",
      readClock(1L),
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-apiVersion-07954",
      "a NonWritable storage image is accepted",
      storageImage + "\nOpDecorate %var NonWritable\nOpDecorate %var NonReadable",
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-apiVersion-07955",
      "a NonReadable storage image is accepted",
      storageImage + "\nOpDecorate %var NonWritable\nOpDecorate %var NonReadable",
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-None-09558",
      "a SubpassData image with InputAttachmentIndex is accepted",
      subpassImage + "\nOpDecorate %var InputAttachmentIndex 0",
      graphicsEnvironment,
      device = Some(withoutFeature("dynamicRenderingLocalRead"))
    ),
    accepted(
      "VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06767",
      "early and late fragment test modes with the feature are accepted",
      fragmentMode(
        "EarlyAndLateFragmentTestsAMD",
        "StencilRefUnchangedFrontAMD",
        "StencilRefUnchangedBackAMD",
        "StencilRefGreaterFrontAMD",
        "StencilRefGreaterBackAMD",
        "StencilRefLessFrontAMD",
        "StencilRefLessBackAMD"
      ),
      graphicsEnvironment,
      device = Some(vulkanDevice(features = deviceFeatures :+ "shaderEarlyAndLateFragmentTests"))
    ),
    accepted(
      "VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06768",
      "early and late fragment test modes with the feature are accepted",
      fragmentMode(
        "EarlyAndLateFragmentTestsAMD",
        "StencilRefUnchangedFrontAMD",
        "StencilRefUnchangedBackAMD",
        "StencilRefGreaterFrontAMD",
        "StencilRefGreaterBackAMD",
        "StencilRefLessFrontAMD",
        "StencilRefLessBackAMD"
      ),
      graphicsEnvironment,
      device = Some(vulkanDevice(features = deviceFeatures :+ "shaderEarlyAndLateFragmentTests"))
    ),
    accepted(
      "VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06769",
      "early and late fragment test modes with the feature are accepted",
      fragmentMode(
        "EarlyAndLateFragmentTestsAMD",
        "StencilRefUnchangedFrontAMD",
        "StencilRefUnchangedBackAMD",
        "StencilRefGreaterFrontAMD",
        "StencilRefGreaterBackAMD",
        "StencilRefLessFrontAMD",
        "StencilRefLessBackAMD"
      ),
      graphicsEnvironment,
      device = Some(vulkanDevice(features = deviceFeatures :+ "shaderEarlyAndLateFragmentTests"))
    ),
    accepted(
      "VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06770",
      "early and late fragment test modes with the feature are accepted",
      fragmentMode(
        "EarlyAndLateFragmentTestsAMD",
        "StencilRefUnchangedFrontAMD",
        "StencilRefUnchangedBackAMD",
        "StencilRefGreaterFrontAMD",
        "StencilRefGreaterBackAMD",
        "StencilRefLessFrontAMD",
        "StencilRefLessBackAMD"
      ),
      graphicsEnvironment,
      device = Some(vulkanDevice(features = deviceFeatures :+ "shaderEarlyAndLateFragmentTests"))
    ),
    accepted(
      "VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06771",
      "early and late fragment test modes with the feature are accepted",
      fragmentMode(
        "EarlyAndLateFragmentTestsAMD",
        "StencilRefUnchangedFrontAMD",
        "StencilRefUnchangedBackAMD",
        "StencilRefGreaterFrontAMD",
        "StencilRefGreaterBackAMD",
        "StencilRefLessFrontAMD",
        "StencilRefLessBackAMD"
      ),
      graphicsEnvironment,
      device = Some(vulkanDevice(features = deviceFeatures :+ "shaderEarlyAndLateFragmentTests"))
    ),
    accepted(
      "VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06772",
      "early and late fragment test modes with the feature are accepted",
      fragmentMode(
        "EarlyAndLateFragmentTestsAMD",
        "StencilRefUnchangedFrontAMD",
        "StencilRefUnchangedBackAMD",
        "StencilRefGreaterFrontAMD",
        "StencilRefGreaterBackAMD",
        "StencilRefLessFrontAMD",
        "StencilRefLessBackAMD"
      ),
      graphicsEnvironment,
      device = Some(vulkanDevice(features = deviceFeatures :+ "shaderEarlyAndLateFragmentTests"))
    ),
    accepted(
      "VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06773",
      "early and late fragment test modes with the feature are accepted",
      fragmentMode(
        "EarlyAndLateFragmentTestsAMD",
        "StencilRefUnchangedFrontAMD",
        "StencilRefUnchangedBackAMD",
        "StencilRefGreaterFrontAMD",
        "StencilRefGreaterBackAMD",
        "StencilRefLessFrontAMD",
        "StencilRefLessBackAMD"
      ),
      graphicsEnvironment,
      device = Some(vulkanDevice(features = deviceFeatures :+ "shaderEarlyAndLateFragmentTests"))
    ),
    accepted(
      "VUID-RuntimeSpirv-shaderSubgroupRotateClustered-09566",
      "a ClusterSize with the feature is accepted",
      rotateCluster,
      device = Some(vulkanDevice(features = deviceFeatures :+ "shaderSubgroupRotateClustered"))
    ),
    accepted(
      "VUID-RuntimeSpirv-shaderZeroInitializeWorkgroupMemory-06372",
      "a Workgroup initializer with the feature is accepted",
      workgroupZeroInitializer,
      device = Some(vulkanDevice(features = deviceFeatures :+ "shaderZeroInitializeWorkgroupMemory"))
    ),
    accepted(
      "VUID-RuntimeSpirv-Offset-10213",
      "an Offset on a non-gather instruction with maintenance8 is accepted",
      imageOffsetSampled,
      device = Some(vulkanDevice(features = deviceFeatures :+ "maintenance8"))
    ),
    accepted(
      "VUID-RuntimeSpirv-None-12295",
      "an eight-component vector with longVector is accepted",
      longVector,
      device = Some(vulkanDevice(features = deviceFeatures :+ "longVector"))
    ),
    accepted(
      "VUID-RuntimeSpirv-shaderUniformBufferUnsizedArray-11806",
      "an unsized array as the last Uniform Block member with the feature is accepted",
      uniformUnsizedArray,
      device = Some(vulkanDevice(features = deviceFeatures :+ "shaderUniformBufferUnsizedArray"))
    ),
    accepted(
      "VUID-RuntimeSpirv-None-10824",
      "a 64-bit bit count with maintenance9 is accepted",
      bitCount64,
      device = Some(vulkanDevice(features = deviceFeatures :+ "maintenance9"))
    ),
    accepted(
      "VUID-RuntimeSpirv-Location-06272",
      "a vertex input matrix within maxVertexInputAttributes is accepted",
      vertexLocation(12),
      graphicsEnvironment,
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-Location-06272",
      "a PerVertexKHR fragment input array counts one location",
      perVertexArrayInput,
      graphicsEnvironment,
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-NonWritable-06340",
      "a fragment storage buffer with fragmentStoresAndAtomics is accepted",
      storageBuffer("Fragment"),
      graphicsEnvironment,
      device = Some(vulkanDevice(features = deviceFeatures :+ "fragmentStoresAndAtomics"))
    ),
    accepted(
      "VUID-RuntimeSpirv-NonWritable-06341",
      "a vertex storage buffer with vertexPipelineStoresAndAtomics is accepted",
      storageBuffer("Vertex"),
      graphicsEnvironment,
      device = Some(vulkanDevice(features = deviceFeatures :+ "vertexPipelineStoresAndAtomics"))
    ),
    accepted(
      "VUID-RuntimeSpirv-NonWritable-06340",
      "a fragment storage buffer whose members are all NonWritable is accepted",
      storageBuffer("Fragment", memberNonWritable),
      graphicsEnvironment,
      device = Some(vulkanDevice())
    ),
    accepted(
      "VUID-RuntimeSpirv-NonWritable-06341",
      "a vertex storage buffer whose members are all NonWritable is accepted",
      storageBuffer("Vertex", memberNonWritable),
      graphicsEnvironment,
      device = Some(vulkanDevice())
    )
  )

  private def vertexInterface(decorations: String = "", types: String = "", dataType: String = "%v4"): String =
    s"""$vulkan
       |OpEntryPoint Vertex %main "main" %out
       |OpDecorate %out Location 0
       |$decorations
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%v4 = OpTypeVector %float 4
       |$types
       |%outPtr = OpTypePointer Output $dataType
       |%out = OpVariable %outPtr Output
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private def fragmentInterface(
      location: Int = 0,
      decorations: String = "",
      types: String = "",
      dataType: String = "%v4"
  ): String =
    s"""$vulkan
       |OpEntryPoint Fragment %main "main" %in
       |OpExecutionMode %main OriginUpperLeft
       |OpDecorate %in Location $location
       |$decorations
       |%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%v4 = OpTypeVector %float 4
       |$types
       |%inPtr = OpTypePointer Input $dataType
       |%in = OpVariable %inPtr Input
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private case class BrokenPair(
      name: String,
      preceding: String,
      source: String,
      expected: Vector[String],
      device: Option[VulkanDevice] = None
  )
  private case class AcceptedPair(
      rule: String,
      name: String,
      preceding: String,
      source: String,
      device: Option[VulkanDevice] = None
  )

  private def pipelineViolations(
      preceding: String,
      source: String,
      device: Option[VulkanDevice] = None
  ): Vector[String] = {
    val module = assemble(source)
    VulkanCheck
      .violations(module, ModuleFacts.of(module), graphicsEnvironment, device, Vec(assemble(preceding)))
      .map(_.rule)
      .distinct
      .toVector
  }

  private val brokenPairs: Vector[BrokenPair] = Vector(
    BrokenPair(
      "an input Location with no output in the preceding stage breaks 08743",
      vertexInterface(),
      fragmentInterface(location = 1),
      Vector("VUID-RuntimeSpirv-OpEntryPoint-08743")
    ),
    BrokenPair(
      "a float output and an int input at one slot break 07754",
      vertexInterface(dataType = "%float"),
      fragmentInterface(
        decorations = "OpDecorate %in Flat",
        types = "%int = OpTypeInt 32 0",
        dataType = "%int"
      ),
      Vector("VUID-RuntimeSpirv-OpEntryPoint-07754")
    ),
    BrokenPair(
      "a vec4 output and a vec2 input without maintenance4 break 06817",
      vertexInterface(),
      fragmentInterface(types = "%v2 = OpTypeVector %float 2", dataType = "%v2"),
      Vector("VUID-RuntimeSpirv-maintenance4-06817"),
      Some(withoutFeature("maintenance4"))
    ),
    BrokenPair(
      "an Invariant output and a plain input break 08746",
      vertexInterface(decorations = "OpDecorate %out Invariant"),
      fragmentInterface(),
      Vector("VUID-RuntimeSpirv-OpVariable-08746")
    )
  )

  private val acceptedPairs: Vector[AcceptedPair] = Vector(
    AcceptedPair(
      "VUID-RuntimeSpirv-OpEntryPoint-08743",
      "a matching vertex output and fragment input are accepted",
      vertexInterface(),
      fragmentInterface()
    ),
    AcceptedPair(
      "VUID-RuntimeSpirv-OpEntryPoint-07754",
      "an output and input with the same type and width are accepted",
      vertexInterface(),
      fragmentInterface()
    ),
    AcceptedPair(
      "VUID-RuntimeSpirv-maintenance4-06817",
      "a vec4 output and a vec2 input with maintenance4 are accepted",
      vertexInterface(),
      fragmentInterface(types = "%v2 = OpTypeVector %float 2", dataType = "%v2"),
      Some(vulkanDevice())
    ),
    AcceptedPair(
      "VUID-RuntimeSpirv-OpVariable-08746",
      "an Invariant output and Invariant input are accepted",
      vertexInterface(decorations = "OpDecorate %out Invariant"),
      fragmentInterface(decorations = "OpDecorate %in Invariant")
    )
  )

  (brokenCases ++ deviceBrokenCases).foreach(broken =>
    test(broken.name) {
      assertEquals(violations(broken.source, broken.environment, broken.device), broken.expected)
    }
  )

  (acceptedCases ++ deviceAcceptedCases).foreach(accepted =>
    test(accepted.name) {
      assertEquals(violations(accepted.source, accepted.environment, accepted.device), Vector.empty)
    }
  )

  brokenPairs.foreach(broken =>
    test(broken.name) {
      assertEquals(pipelineViolations(broken.preceding, broken.source, broken.device), broken.expected)
    }
  )

  acceptedPairs.foreach(accepted =>
    test(accepted.name) {
      assertEquals(pipelineViolations(accepted.preceding, accepted.source, accepted.device), Vector.empty)
    }
  )

  test("every Vulkan rule has a broken and an accepted case") {
    val brokenRules   = (brokenCases ++ deviceBrokenCases).flatMap(_.expected).toSet ++ brokenPairs.flatMap(_.expected)
    val acceptedRules = (acceptedCases ++ deviceAcceptedCases).map(_.rule).toSet ++ acceptedPairs.map(_.rule)
    val missingBroken = VulkanRuleTable.rules.map(_.id).filterNot(brokenRules).toVector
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
    assertEquals(
      found,
      Vector(
        "VUID-StandaloneSpirv-UniformConstant-04655",
        "VUID-StandaloneSpirv-Uniform-06676",
        "VUID-StandaloneSpirv-UniformConstant-06677",
        "VUID-StandaloneSpirv-Location-04916"
      )
    )
  }

  private def hugeInterface(declaration: String): String =
    s"""$vulkan
       |OpEntryPoint Vertex %main "main" %in
       |OpDecorate %in Location 0
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%float = OpTypeFloat 32
       |%empty = OpTypeStruct
       |%len31 = OpConstant %uint 2147483648
       |%len30 = OpConstant %uint 1073741824
       |$declaration
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  test("a huge interface array or vector does not make the location check enumerate every slot") {
    val array31 = hugeInterface(
      """%arr = OpTypeArray %empty %len31
        |%ptr = OpTypePointer Input %arr
        |%in = OpVariable %ptr Input""".stripMargin
    )
    val vector31 = hugeInterface(
      """%vec = OpTypeVector %float 2147483648
        |%ptr = OpTypePointer Input %vec
        |%in = OpVariable %ptr Input""".stripMargin
    )
    val vector30 = hugeInterface(
      """%vec = OpTypeVector %float 1073741824
        |%ptr = OpTypePointer Input %vec
        |%in = OpVariable %ptr Input""".stripMargin
    )
    assertEquals(violations(array31, graphicsEnvironment), Vector.empty)
    assertEquals(violations(vector31, graphicsEnvironment), Vector("VUID-RuntimeSpirv-Type-12297"))
    assertEquals(violations(vector30, graphicsEnvironment), Vector("VUID-RuntimeSpirv-Type-12297"))
  }

  test("deeply shared empty or overflowing interface types do not make the location check visit every path") {
    def nested(leaf: String): String =
      hugeInterface(
        s"""%s0 = OpTypeStruct $leaf
           |${(1 to 48).map(level => s"%s$level = OpTypeStruct %s${level - 1} %s${level - 1}").mkString("\n")}
           |%ptr = OpTypePointer Input %s48
           |%in = OpVariable %ptr Input""".stripMargin
      )
    val overflowing = hugeInterface(
      """%inner = OpTypeArray %float %len31
        |%middle = OpTypeArray %inner %len31
        |%outer = OpTypeArray %middle %len30
        |%ptr = OpTypePointer Input %outer
        |%in = OpVariable %ptr Input""".stripMargin
    )
    val zeroLength = hugeInterface(
      """%huge = OpTypeArray %float %len31
        |%block = OpTypeStruct %huge
        |%none = OpConstant %uint 0
        |%arr = OpTypeArray %block %none
        |%ptr = OpTypePointer Input %arr
        |%in = OpVariable %ptr Input""".stripMargin
    ).replace("OpDecorate %in Location 0", "OpMemberDecorate %block 0 Location 0")
    assertEquals(violations(nested(""), graphicsEnvironment), Vector.empty)
    assertEquals(violations(nested("%float"), graphicsEnvironment), Vector.empty)
    assertEquals(violations(overflowing, graphicsEnvironment), Vector.empty)
    val _ = violations(zeroLength, graphicsEnvironment)
  }
}
