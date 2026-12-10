package net.kurobako.gemstone.isa.spirv

import assembly.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.testing.*

class RuleCoverageSuite extends Suite {

  private case class Witness(prefix: String, opcode: String, operands: Vector[String], suffix: String) {

    def text(values: Vector[String]): String = {
      val name          = opcode.refine[NonEmpty[String]].fold(_ => fail(s"unknown opcode $opcode"), identity)
      val shapes        = Instruction.definitionsFor(name).head.shapes
      val hasResultType = shapes.headOption.exists(_.kind == OperandKind.IdResultType)
      val hasResult     = shapes.lift(if (hasResultType) 1 else 0).exists(_.kind == OperandKind.IdResult)
      val instruction   =
        if (hasResultType && hasResult) s"${values(1)} = $opcode ${values(0)} ${values.drop(2).mkString(" ")}"
        else if (hasResult) s"${values(0)} = $opcode ${values.drop(1).mkString(" ")}"
        else s"$opcode ${values.mkString(" ")}"
      s"$prefix$instruction$suffix"
    }
  }

  private case class Case(opcode: String, changes: Vector[(Int, String)], expected: Vector[String])

  private val base =
    """%void = OpTypeVoid
      |%bool = OpTypeBool
      |%int = OpTypeInt 32 0
      |%long = OpTypeInt 64 0
      |%float = OpTypeFloat 32
      |%ptr = OpTypePointer Function %int
      |%fn = OpTypeFunction %void
      |%one = OpConstant %int 1
      |%fval = OpConstant %float 1.0
      |%yes = OpConstantTrue %bool
      |%scope = OpConstant %int 2
      |%scope64 = OpConstant %long 2
      |%notscope = OpConstant %int 9
      |%sem = OpConstant %int 264
      |%unknown_sem = OpConstant %int 65536
      |""".stripMargin

  private val vector             = "%vec4 = OpTypeVector %float 4\n"
  private val functionHead       = s"$base%main = OpFunction %void None %fn\n%entry = OpLabel\n"
  private val functionTail       = "\nOpReturn\nOpFunctionEnd\n"
  private val variableHead       = s"$functionHead%var = OpVariable %ptr Function\n"
  private val vectorHead         = s"$base$vector%main = OpFunction %void None %fn\n%entry = OpLabel\n"
  private val vectorVariableHead = s"$vectorHead%var = OpVariable %ptr Function\n%vu = OpUndef %vec4\n"

  private val l2Types =
    """%sint = OpTypeInt 32 1
      |%double = OpTypeFloat 64
      |%bf32 = OpTypeFloat 32 BFloat16KHR
      |%genptr = OpTypePointer Generic %int
      |%ptrPrivate = OpTypePointer Private %int
      |%ivec4 = OpTypeVector %int 4
      |%ivec2 = OpTypeVector %int 2
      |%lvec4 = OpTypeVector %long 4
      |%vec3 = OpTypeVector %float 3
      |%mat4 = OpTypeMatrix %vec4 4
      |%mat4i = OpTypeMatrix %ivec4 4
      |%mat3 = OpTypeMatrix %vec3 3
      |%struct2 = OpTypeStruct %int %int
      |%struct2f = OpTypeStruct %float %float
      |%lone = OpConstant %long 1
      |%sone = OpConstant %sint 1
      |%dval = OpConstant %double 1.0
      |%bf32val = OpConstant %bf32 !0x3f800000
      |""".stripMargin

  private val l2Head =
    s"""$base$vector$l2Types%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%var = OpVariable %ptr Function
       |%genval = OpUndef %genptr
       |%vec = OpUndef %vec4
       |%vec3val = OpUndef %vec3
       |%ivec = OpUndef %ivec4
       |%ivec2val = OpUndef %ivec2
       |%lvec4val = OpUndef %lvec4
       |%mat = OpUndef %mat4
       |%mat3val = OpUndef %mat3
       |""".stripMargin

  private val witnesses: Map[String, Witness] = Map(
    "OpTypeVector"   -> Witness(base, "OpTypeVector", Vector("%v", "%float", "4"), ""),
    "OpTypeMatrix"   -> Witness(s"$base$vector", "OpTypeMatrix", Vector("%m", "%vec4", "3"), ""),
    "OpTypeInt"      -> Witness(base, "OpTypeInt", Vector("%i", "32", "0"), ""),
    "OpTypeFloat"    -> Witness(base, "OpTypeFloat", Vector("%f", "32"), ""),
    "OpTypePointer"  -> Witness(base, "OpTypePointer", Vector("%p", "Function", "%int"), ""),
    "OpTypeArray"    -> Witness(base, "OpTypeArray", Vector("%a", "%int", "%one"), ""),
    "OpTypeFunction" -> Witness(base, "OpTypeFunction", Vector("%fn2", "%void"), ""),
    "OpTypeImage"    -> Witness(
      base,
      "OpTypeImage",
      Vector("%img", "%float", "2D", "0", "0", "0", "1", "Unknown"),
      ""
    ),
    "OpFunction" ->
      Witness(
        base,
        "OpFunction",
        Vector("%void", "%main", "None", "%fn"),
        "\n%entry = OpLabel\nOpReturn\nOpFunctionEnd\n"
      ),
    "OpFunctionCall"      -> Witness(functionHead, "OpFunctionCall", Vector("%void", "%call", "%main"), functionTail),
    "OpBranch"            -> Witness(functionHead, "OpBranch", Vector("%entry"), functionTail),
    "OpBranchConditional" ->
      Witness(functionHead, "OpBranchConditional", Vector("%yes", "%entry", "%entry"), functionTail),
    "OpSwitch"         -> Witness(functionHead, "OpSwitch", Vector("%one", "%entry"), functionTail),
    "OpSelectionMerge" -> Witness(functionHead, "OpSelectionMerge", Vector("%entry", "None"), functionTail),
    "OpLoopMerge"      -> Witness(functionHead, "OpLoopMerge", Vector("%entry", "%entry", "None"), functionTail),
    "OpLoad"           -> Witness(variableHead, "OpLoad", Vector("%int", "%v", "%var"), functionTail),
    "OpStore"          -> Witness(variableHead, "OpStore", Vector("%var", "%one"), functionTail),
    "OpCopyMemory"     -> Witness(variableHead, "OpCopyMemory", Vector("%var", "%var"), functionTail),
    "OpVariable"       -> Witness(functionHead, "OpVariable", Vector("%ptr", "%var", "Function"), functionTail),
    "OpAccessChain"    ->
      Witness(variableHead, "OpAccessChain", Vector("%ptr", "%ac", "%var", "%one"), functionTail),
    "OpInBoundsAccessChain" ->
      Witness(variableHead, "OpInBoundsAccessChain", Vector("%ptr", "%ac", "%var", "%one"), functionTail),
    "OpPtrAccessChain" ->
      Witness(variableHead, "OpPtrAccessChain", Vector("%ptr", "%ac", "%var", "%one", "%one"), functionTail),
    "OpAtomicLoad" ->
      Witness(variableHead, "OpAtomicLoad", Vector("%int", "%v", "%var", "%scope", "%sem"), functionTail),
    "OpAtomicStore" ->
      Witness(variableHead, "OpAtomicStore", Vector("%var", "%scope", "%sem", "%one"), functionTail),
    "OpAtomicExchange" ->
      Witness(variableHead, "OpAtomicExchange", Vector("%int", "%v", "%var", "%scope", "%sem", "%one"), functionTail),
    "OpAtomicIAdd" ->
      Witness(variableHead, "OpAtomicIAdd", Vector("%int", "%v", "%var", "%scope", "%sem", "%one"), functionTail),
    "OpAtomicCompareExchange" ->
      Witness(
        variableHead,
        "OpAtomicCompareExchange",
        Vector("%int", "%v", "%var", "%scope", "%sem", "%sem", "%one", "%one"),
        functionTail
      ),
    "OpVectorExtractDynamic" ->
      Witness(vectorVariableHead, "OpVectorExtractDynamic", Vector("%float", "%v", "%vu", "%one"), functionTail),
    "OpGroupAll"       -> Witness(functionHead, "OpGroupAll", Vector("%bool", "%g", "%scope", "%yes"), functionTail),
    "OpIAdd"           -> Witness(functionHead, "OpIAdd", Vector("%int", "%sum", "%one", "%one"), functionTail),
    "OpControlBarrier" ->
      Witness(functionHead, "OpControlBarrier", Vector("%scope", "%scope", "%sem"), functionTail),
    "OpMemoryBarrier"     -> Witness(functionHead, "OpMemoryBarrier", Vector("%scope", "%sem"), functionTail),
    "OpSNegate"           -> Witness(l2Head, "OpSNegate", Vector("%int", "%neg", "%one"), functionTail),
    "OpFNegate"           -> Witness(l2Head, "OpFNegate", Vector("%float", "%neg", "%fval"), functionTail),
    "OpISub"              -> Witness(l2Head, "OpISub", Vector("%int", "%r", "%one", "%one"), functionTail),
    "OpIMul"              -> Witness(l2Head, "OpIMul", Vector("%int", "%r", "%one", "%one"), functionTail),
    "OpSDiv"              -> Witness(l2Head, "OpSDiv", Vector("%int", "%r", "%one", "%one"), functionTail),
    "OpSRem"              -> Witness(l2Head, "OpSRem", Vector("%int", "%r", "%one", "%one"), functionTail),
    "OpSMod"              -> Witness(l2Head, "OpSMod", Vector("%int", "%r", "%one", "%one"), functionTail),
    "OpUDiv"              -> Witness(l2Head, "OpUDiv", Vector("%int", "%r", "%one", "%one"), functionTail),
    "OpUMod"              -> Witness(l2Head, "OpUMod", Vector("%int", "%r", "%one", "%one"), functionTail),
    "OpFAdd"              -> Witness(l2Head, "OpFAdd", Vector("%float", "%r", "%fval", "%fval"), functionTail),
    "OpFSub"              -> Witness(l2Head, "OpFSub", Vector("%float", "%r", "%fval", "%fval"), functionTail),
    "OpFMul"              -> Witness(l2Head, "OpFMul", Vector("%float", "%r", "%fval", "%fval"), functionTail),
    "OpFDiv"              -> Witness(l2Head, "OpFDiv", Vector("%float", "%r", "%fval", "%fval"), functionTail),
    "OpFRem"              -> Witness(l2Head, "OpFRem", Vector("%float", "%r", "%fval", "%fval"), functionTail),
    "OpFMod"              -> Witness(l2Head, "OpFMod", Vector("%float", "%r", "%fval", "%fval"), functionTail),
    "OpVectorTimesScalar" ->
      Witness(l2Head, "OpVectorTimesScalar", Vector("%vec4", "%r", "%vec", "%fval"), functionTail),
    "OpMatrixTimesScalar" ->
      Witness(l2Head, "OpMatrixTimesScalar", Vector("%mat4", "%r", "%mat", "%fval"), functionTail),
    "OpVectorTimesMatrix" ->
      Witness(l2Head, "OpVectorTimesMatrix", Vector("%vec4", "%r", "%vec", "%mat"), functionTail),
    "OpMatrixTimesVector" ->
      Witness(l2Head, "OpMatrixTimesVector", Vector("%vec4", "%r", "%mat", "%vec"), functionTail),
    "OpMatrixTimesMatrix" ->
      Witness(l2Head, "OpMatrixTimesMatrix", Vector("%mat4", "%r", "%mat", "%mat"), functionTail),
    "OpOuterProduct" -> Witness(l2Head, "OpOuterProduct", Vector("%mat4", "%r", "%vec", "%vec"), functionTail),
    "OpDot"          -> Witness(l2Head, "OpDot", Vector("%float", "%r", "%vec", "%vec"), functionTail),
    "OpIAddCarry"    -> Witness(l2Head, "OpIAddCarry", Vector("%struct2", "%r", "%one", "%one"), functionTail),
    "OpISubBorrow"   -> Witness(l2Head, "OpISubBorrow", Vector("%struct2", "%r", "%one", "%one"), functionTail),
    "OpUMulExtended" -> Witness(l2Head, "OpUMulExtended", Vector("%struct2", "%r", "%one", "%one"), functionTail),
    "OpSMulExtended" -> Witness(l2Head, "OpSMulExtended", Vector("%struct2", "%r", "%one", "%one"), functionTail),
    "OpSDot"         -> Witness(l2Head, "OpSDot", Vector("%int", "%r", "%ivec", "%ivec"), functionTail),
    "OpUDot"         -> Witness(l2Head, "OpUDot", Vector("%int", "%r", "%ivec", "%ivec"), functionTail),
    "OpSUDot"        -> Witness(l2Head, "OpSUDot", Vector("%int", "%r", "%ivec", "%ivec"), functionTail),
    "OpSDotAccSat"   ->
      Witness(l2Head, "OpSDotAccSat", Vector("%int", "%r", "%ivec", "%ivec", "%one"), functionTail),
    "OpUDotAccSat" ->
      Witness(l2Head, "OpUDotAccSat", Vector("%int", "%r", "%ivec", "%ivec", "%one"), functionTail),
    "OpSUDotAccSat" ->
      Witness(l2Head, "OpSUDotAccSat", Vector("%int", "%r", "%ivec", "%ivec", "%one"), functionTail),
    "OpConvertFToU"      -> Witness(l2Head, "OpConvertFToU", Vector("%int", "%r", "%fval"), functionTail),
    "OpConvertFToS"      -> Witness(l2Head, "OpConvertFToS", Vector("%int", "%r", "%fval"), functionTail),
    "OpConvertSToF"      -> Witness(l2Head, "OpConvertSToF", Vector("%float", "%r", "%one"), functionTail),
    "OpConvertUToF"      -> Witness(l2Head, "OpConvertUToF", Vector("%float", "%r", "%one"), functionTail),
    "OpUConvert"         -> Witness(l2Head, "OpUConvert", Vector("%int", "%r", "%lone"), functionTail),
    "OpSConvert"         -> Witness(l2Head, "OpSConvert", Vector("%int", "%r", "%lone"), functionTail),
    "OpFConvert"         -> Witness(l2Head, "OpFConvert", Vector("%float", "%r", "%dval"), functionTail),
    "OpQuantizeToF16"    -> Witness(l2Head, "OpQuantizeToF16", Vector("%float", "%r", "%fval"), functionTail),
    "OpConvertPtrToU"    -> Witness(l2Head, "OpConvertPtrToU", Vector("%int", "%r", "%var"), functionTail),
    "OpSatConvertSToU"   -> Witness(l2Head, "OpSatConvertSToU", Vector("%int", "%r", "%one"), functionTail),
    "OpSatConvertUToS"   -> Witness(l2Head, "OpSatConvertUToS", Vector("%int", "%r", "%one"), functionTail),
    "OpConvertUToPtr"    -> Witness(l2Head, "OpConvertUToPtr", Vector("%ptr", "%r", "%one"), functionTail),
    "OpPtrCastToGeneric" ->
      Witness(l2Head, "OpPtrCastToGeneric", Vector("%genptr", "%r", "%var"), functionTail),
    "OpGenericCastToPtr" ->
      Witness(l2Head, "OpGenericCastToPtr", Vector("%ptr", "%r", "%genval"), functionTail),
    "OpGenericCastToPtrExplicit" ->
      Witness(l2Head, "OpGenericCastToPtrExplicit", Vector("%ptr", "%r", "%genval", "Function"), functionTail),
    "OpBitcast" -> Witness(l2Head, "OpBitcast", Vector("%int", "%r", "%fval"), functionTail)
  )

  private val cases: Vector[Case] = Vector(
    Case("OpIAdd", Vector(0 -> "%one"), Vector("IdResultType", "OpIAdd.IdResultType")),
    Case("OpControlBarrier", Vector(0 -> "%notscope"), Vector("IdScope")),
    Case("OpMemoryBarrier", Vector(1 -> "%unknown_sem"), Vector("IdMemorySemantics")),
    Case("OpTypeVector", Vector(1 -> "%ptr"), Vector("OpTypeVector.ComponentType")),
    Case("OpTypeVector", Vector(2 -> "17"), Vector("OpTypeVector.ComponentCount")),
    Case("OpTypeMatrix", Vector(1 -> "%void"), Vector("OpTypeMatrix.ColumnType")),
    Case("OpTypeMatrix", Vector(2 -> "5"), Vector("OpTypeMatrix.ColumnCount")),
    Case("OpTypeInt", Vector(1 -> "7"), Vector("OpTypeInt.Width")),
    Case("OpTypeInt", Vector(2 -> "2"), Vector("OpTypeInt.Signedness")),
    Case("OpTypeFloat", Vector(1 -> "65"), Vector("OpTypeFloat.Width")),
    Case("OpTypePointer", Vector(2 -> "%one"), Vector("OpTypePointer.Type")),
    Case("OpTypeArray", Vector(1 -> "%one"), Vector("OpTypeArray.ElementType")),
    Case("OpTypeFunction", Vector(1 -> "%one"), Vector("OpTypeFunction.ReturnType")),
    Case("OpTypeImage", Vector(1 -> "%bool"), Vector("OpTypeImage.SampledType")),
    Case("OpTypeImage", Vector(3 -> "3"), Vector("OpTypeImage.Depth")),
    Case("OpTypeImage", Vector(4 -> "2"), Vector("OpTypeImage.Arrayed")),
    Case("OpTypeImage", Vector(5 -> "2"), Vector("OpTypeImage.MS")),
    Case("OpTypeImage", Vector(6 -> "3"), Vector("OpTypeImage.Sampled")),
    Case("OpFunction", Vector(3 -> "%int"), Vector("OpFunction.FunctionType")),
    Case("OpFunctionCall", Vector(2 -> "%one"), Vector("OpFunctionCall.Function")),
    Case("OpBranch", Vector(0 -> "%one"), Vector("OpBranch.TargetLabel")),
    Case("OpBranchConditional", Vector(0 -> "%one"), Vector("OpBranchConditional.Condition")),
    Case("OpBranchConditional", Vector(1 -> "%one"), Vector("OpBranchConditional.TrueLabel")),
    Case("OpBranchConditional", Vector(2 -> "%one"), Vector("OpBranchConditional.FalseLabel")),
    Case("OpSwitch", Vector(0 -> "%fval"), Vector("OpSwitch.Selector")),
    Case("OpSwitch", Vector(1 -> "%one"), Vector("OpSwitch.Default")),
    Case("OpSelectionMerge", Vector(0 -> "%one"), Vector("OpSelectionMerge.MergeBlock")),
    Case("OpLoopMerge", Vector(0 -> "%one"), Vector("OpLoopMerge.MergeBlock")),
    Case("OpLoopMerge", Vector(1 -> "%one"), Vector("OpLoopMerge.ContinueTarget")),
    Case("OpLoad", Vector(2 -> "%one"), Vector("OpLoad.Pointer")),
    Case("OpStore", Vector(0 -> "%one"), Vector("OpStore.Pointer")),
    Case("OpCopyMemory", Vector(0 -> "%one"), Vector("OpCopyMemory.Target")),
    Case("OpCopyMemory", Vector(1 -> "%one"), Vector("OpCopyMemory.Source")),
    Case("OpVariable", Vector(0 -> "%int"), Vector("OpVariable.IdResultType")),
    Case("OpAccessChain", Vector(2 -> "%one"), Vector("OpAccessChain.Base")),
    Case("OpAccessChain", Vector(3 -> "%fval"), Vector("OpAccessChain.Indexes")),
    Case("OpInBoundsAccessChain", Vector(2 -> "%one"), Vector("OpInBoundsAccessChain.Base")),
    Case("OpInBoundsAccessChain", Vector(3 -> "%fval"), Vector("OpInBoundsAccessChain.Indexes")),
    Case("OpPtrAccessChain", Vector(2 -> "%one"), Vector("OpPtrAccessChain.Base")),
    Case("OpPtrAccessChain", Vector(3 -> "%fval"), Vector("OpPtrAccessChain.Element")),
    Case("OpPtrAccessChain", Vector(4 -> "%fval"), Vector("OpPtrAccessChain.Indexes")),
    Case("OpAtomicLoad", Vector(2 -> "%one"), Vector("OpAtomicLoad.Pointer")),
    Case("OpAtomicStore", Vector(0 -> "%one"), Vector("OpAtomicStore.Pointer")),
    Case("OpAtomicExchange", Vector(2 -> "%one"), Vector("OpAtomicExchange.Pointer")),
    Case("OpAtomicIAdd", Vector(2 -> "%one"), Vector("OpAtomicIAdd.Pointer")),
    Case("OpAtomicCompareExchange", Vector(2 -> "%one"), Vector("OpAtomicCompareExchange.Pointer")),
    Case("OpVectorExtractDynamic", Vector(2 -> "%one"), Vector("OpVectorExtractDynamic.Vector")),
    Case("OpVectorExtractDynamic", Vector(3 -> "%fval"), Vector("OpVectorExtractDynamic.Index")),
    Case("OpGroupAll", Vector(3 -> "%one"), Vector("OpGroupAll.Predicate")),
    Case("OpSNegate", Vector(0 -> "%float"), Vector("OpSNegate.IdResultType")),
    Case("OpSNegate", Vector(2 -> "%fval"), Vector("OpSNegate.Operand")),
    Case("OpIAdd", Vector(0 -> "%float"), Vector("OpIAdd.IdResultType")),
    Case("OpIAdd", Vector(2 -> "%fval"), Vector("OpIAdd.Operand1")),
    Case("OpIAdd", Vector(3 -> "%fval"), Vector("OpIAdd.Operand2")),
    Case("OpISub", Vector(0 -> "%float"), Vector("OpISub.IdResultType")),
    Case("OpISub", Vector(2 -> "%fval"), Vector("OpISub.Operand1")),
    Case("OpISub", Vector(3 -> "%fval"), Vector("OpISub.Operand2")),
    Case("OpIMul", Vector(0 -> "%float"), Vector("OpIMul.IdResultType")),
    Case("OpIMul", Vector(2 -> "%fval"), Vector("OpIMul.Operand1")),
    Case("OpIMul", Vector(3 -> "%fval"), Vector("OpIMul.Operand2")),
    Case("OpSDiv", Vector(0 -> "%float"), Vector("OpSDiv.IdResultType")),
    Case("OpSDiv", Vector(2 -> "%fval"), Vector("OpSDiv.Operand1")),
    Case("OpSDiv", Vector(3 -> "%fval"), Vector("OpSDiv.Operand2")),
    Case("OpSRem", Vector(0 -> "%float"), Vector("OpSRem.IdResultType")),
    Case("OpSRem", Vector(2 -> "%fval"), Vector("OpSRem.Operand1")),
    Case("OpSRem", Vector(3 -> "%fval"), Vector("OpSRem.Operand2")),
    Case("OpSMod", Vector(0 -> "%float"), Vector("OpSMod.IdResultType")),
    Case("OpSMod", Vector(2 -> "%fval"), Vector("OpSMod.Operand1")),
    Case("OpSMod", Vector(3 -> "%fval"), Vector("OpSMod.Operand2")),
    Case("OpUDiv", Vector(0 -> "%sint", 2 -> "%sone", 3 -> "%sone"), Vector("OpUDiv.IdResultType")),
    Case("OpUDiv", Vector(2 -> "%fval"), Vector("OpUDiv.Operand1")),
    Case("OpUDiv", Vector(3 -> "%fval"), Vector("OpUDiv.Operand2")),
    Case("OpUMod", Vector(0 -> "%sint", 2 -> "%sone", 3 -> "%sone"), Vector("OpUMod.IdResultType")),
    Case("OpUMod", Vector(2 -> "%fval"), Vector("OpUMod.Operand1")),
    Case("OpUMod", Vector(3 -> "%fval"), Vector("OpUMod.Operand2")),
    Case("OpFNegate", Vector(0 -> "%int", 2 -> "%one"), Vector("OpFNegate.IdResultType")),
    Case("OpFNegate", Vector(2 -> "%one"), Vector("OpFNegate.Operand")),
    Case("OpFAdd", Vector(0 -> "%int", 2 -> "%one", 3 -> "%one"), Vector("OpFAdd.IdResultType")),
    Case("OpFAdd", Vector(2 -> "%one"), Vector("OpFAdd.Operand1")),
    Case("OpFAdd", Vector(3 -> "%one"), Vector("OpFAdd.Operand2")),
    Case("OpFSub", Vector(0 -> "%int", 2 -> "%one", 3 -> "%one"), Vector("OpFSub.IdResultType")),
    Case("OpFSub", Vector(2 -> "%one"), Vector("OpFSub.Operand1")),
    Case("OpFSub", Vector(3 -> "%one"), Vector("OpFSub.Operand2")),
    Case("OpFMul", Vector(0 -> "%int", 2 -> "%one", 3 -> "%one"), Vector("OpFMul.IdResultType")),
    Case("OpFMul", Vector(2 -> "%one"), Vector("OpFMul.Operand1")),
    Case("OpFMul", Vector(3 -> "%one"), Vector("OpFMul.Operand2")),
    Case("OpFDiv", Vector(0 -> "%int", 2 -> "%one", 3 -> "%one"), Vector("OpFDiv.IdResultType")),
    Case("OpFDiv", Vector(2 -> "%one"), Vector("OpFDiv.Operand1")),
    Case("OpFDiv", Vector(3 -> "%one"), Vector("OpFDiv.Operand2")),
    Case("OpFRem", Vector(0 -> "%int", 2 -> "%one", 3 -> "%one"), Vector("OpFRem.IdResultType")),
    Case("OpFRem", Vector(2 -> "%one"), Vector("OpFRem.Operand1")),
    Case("OpFRem", Vector(3 -> "%one"), Vector("OpFRem.Operand2")),
    Case("OpFMod", Vector(0 -> "%int", 2 -> "%one", 3 -> "%one"), Vector("OpFMod.IdResultType")),
    Case("OpFMod", Vector(2 -> "%one"), Vector("OpFMod.Operand1")),
    Case("OpFMod", Vector(3 -> "%one"), Vector("OpFMod.Operand2")),
    Case("OpConvertFToU", Vector(0 -> "%sint"), Vector("OpConvertFToU.IdResultType")),
    Case("OpConvertFToU", Vector(2 -> "%one"), Vector("OpConvertFToU.FloatValue")),
    Case("OpConvertFToS", Vector(0 -> "%float"), Vector("OpConvertFToS.IdResultType")),
    Case("OpConvertFToS", Vector(2 -> "%one"), Vector("OpConvertFToS.FloatValue")),
    Case("OpConvertSToF", Vector(0 -> "%int"), Vector("OpConvertSToF.IdResultType")),
    Case("OpConvertSToF", Vector(2 -> "%fval"), Vector("OpConvertSToF.SignedValue")),
    Case("OpConvertUToF", Vector(0 -> "%int"), Vector("OpConvertUToF.IdResultType")),
    Case("OpConvertUToF", Vector(2 -> "%fval"), Vector("OpConvertUToF.UnsignedValue")),
    Case("OpSatConvertSToU", Vector(0 -> "%float"), Vector("OpSatConvertSToU.IdResultType")),
    Case("OpSatConvertSToU", Vector(2 -> "%fval"), Vector("OpSatConvertSToU.SignedValue")),
    Case("OpSatConvertUToS", Vector(0 -> "%float"), Vector("OpSatConvertUToS.IdResultType")),
    Case("OpSatConvertUToS", Vector(2 -> "%fval"), Vector("OpSatConvertUToS.UnsignedValue")),
    Case("OpUConvert", Vector(0 -> "%sint"), Vector("OpUConvert.IdResultType")),
    Case("OpUConvert", Vector(2 -> "%one"), Vector("OpUConvert.UnsignedValue")),
    Case("OpSConvert", Vector(0 -> "%float"), Vector("OpSConvert.IdResultType")),
    Case("OpSConvert", Vector(2 -> "%one"), Vector("OpSConvert.SignedValue")),
    Case("OpFConvert", Vector(0 -> "%int"), Vector("OpFConvert.IdResultType")),
    Case("OpFConvert", Vector(2 -> "%fval"), Vector("OpFConvert.FloatValue")),
    Case("OpQuantizeToF16", Vector(0 -> "%double", 2 -> "%dval"), Vector("OpQuantizeToF16.IdResultType")),
    Case("OpQuantizeToF16", Vector(2 -> "%one"), Vector("OpQuantizeToF16.Value")),
    Case("OpQuantizeToF16", Vector(0 -> "%bf32", 2 -> "%bf32val"), Vector("OpQuantizeToF16.IdResultType")),
    Case(
      "OpVectorTimesScalar",
      Vector(0 -> "%ivec4", 2 -> "%ivec", 3 -> "%one"),
      Vector("OpVectorTimesScalar.IdResultType")
    ),
    Case("OpVectorTimesScalar", Vector(2 -> "%ivec"), Vector("OpVectorTimesScalar.Vector")),
    Case("OpVectorTimesScalar", Vector(3 -> "%one"), Vector("OpVectorTimesScalar.Scalar")),
    Case("OpMatrixTimesScalar", Vector(0 -> "%vec4", 2 -> "%vec"), Vector("OpMatrixTimesScalar.IdResultType")),
    Case("OpMatrixTimesScalar", Vector(2 -> "%vec"), Vector("OpMatrixTimesScalar.Matrix")),
    Case("OpMatrixTimesScalar", Vector(3 -> "%one"), Vector("OpMatrixTimesScalar.Scalar")),
    Case("OpVectorTimesMatrix", Vector(0 -> "%struct2"), Vector("OpVectorTimesMatrix.IdResultType")),
    Case("OpVectorTimesMatrix", Vector(2 -> "%one"), Vector("OpVectorTimesMatrix.Vector")),
    Case(
      "OpVectorTimesMatrix",
      Vector(3 -> "%vec"),
      Vector("OpVectorTimesMatrix.Matrix", "OpVectorTimesMatrix.Vector")
    ),
    Case("OpVectorTimesMatrix", Vector(3 -> "%mat4i"), Vector("OpVectorTimesMatrix.Matrix")),
    Case(
      "OpMatrixTimesVector",
      Vector(0 -> "%float"),
      Vector("OpMatrixTimesVector.IdResultType", "OpMatrixTimesVector.Matrix")
    ),
    Case("OpMatrixTimesVector", Vector(2 -> "%mat3val", 3 -> "%vec3val"), Vector("OpMatrixTimesVector.Matrix")),
    Case("OpMatrixTimesVector", Vector(3 -> "%vec3val"), Vector("OpMatrixTimesVector.Vector")),
    Case("OpMatrixTimesMatrix", Vector(0 -> "%struct2"), Vector("OpMatrixTimesMatrix.IdResultType")),
    Case("OpMatrixTimesMatrix", Vector(2 -> "%vec"), Vector("OpMatrixTimesMatrix.LeftMatrix")),
    Case("OpMatrixTimesMatrix", Vector(3 -> "%vec"), Vector("OpMatrixTimesMatrix.RightMatrix")),
    Case("OpOuterProduct", Vector(0 -> "%struct2", 2 -> "%one"), Vector("OpOuterProduct.IdResultType")),
    Case("OpOuterProduct", Vector(2 -> "%ivec"), Vector("OpOuterProduct.Vector1")),
    Case("OpOuterProduct", Vector(3 -> "%ivec"), Vector("OpOuterProduct.Vector2")),
    Case("OpDot", Vector(0 -> "%int"), Vector("OpDot.IdResultType", "OpDot.Vector1")),
    Case("OpDot", Vector(2 -> "%ivec"), Vector("OpDot.Vector1")),
    Case("OpDot", Vector(3 -> "%ivec"), Vector("OpDot.Vector1", "OpDot.Vector2")),
    Case("OpIAddCarry", Vector(0 -> "%struct2f", 2 -> "%fval", 3 -> "%fval"), Vector("OpIAddCarry.IdResultType")),
    Case("OpIAddCarry", Vector(2 -> "%fval"), Vector("OpIAddCarry.Operand1")),
    Case("OpIAddCarry", Vector(3 -> "%fval"), Vector("OpIAddCarry.Operand2")),
    Case("OpISubBorrow", Vector(0 -> "%struct2f", 2 -> "%fval", 3 -> "%fval"), Vector("OpISubBorrow.IdResultType")),
    Case("OpISubBorrow", Vector(2 -> "%fval"), Vector("OpISubBorrow.Operand1")),
    Case("OpISubBorrow", Vector(3 -> "%fval"), Vector("OpISubBorrow.Operand2")),
    Case("OpUMulExtended", Vector(0 -> "%struct2f", 2 -> "%fval", 3 -> "%fval"), Vector("OpUMulExtended.IdResultType")),
    Case("OpUMulExtended", Vector(2 -> "%fval"), Vector("OpUMulExtended.Operand1")),
    Case("OpUMulExtended", Vector(3 -> "%fval"), Vector("OpUMulExtended.Operand2")),
    Case("OpSMulExtended", Vector(0 -> "%struct2f", 2 -> "%fval", 3 -> "%fval"), Vector("OpSMulExtended.IdResultType")),
    Case("OpSMulExtended", Vector(2 -> "%fval"), Vector("OpSMulExtended.Operand1")),
    Case("OpSMulExtended", Vector(3 -> "%fval"), Vector("OpSMulExtended.Operand2")),
    Case("OpSDot", Vector(0 -> "%ivec4"), Vector("OpSDot.IdResultType")),
    Case("OpSDot", Vector(2 -> "%vec"), Vector("OpSDot.Vector1")),
    Case("OpSDot", Vector(3 -> "%vec"), Vector("OpSDot.Vector1", "OpSDot.Vector2")),
    Case("OpSDot", Vector(2 -> "%lvec4val", 3 -> "%lvec4val"), Vector("OpSDot.IdResultType")),
    Case("OpUDot", Vector(0 -> "%sint"), Vector("OpUDot.IdResultType")),
    Case("OpUDot", Vector(2 -> "%vec"), Vector("OpUDot.Vector1")),
    Case("OpUDot", Vector(3 -> "%vec"), Vector("OpUDot.Vector1", "OpUDot.Vector2")),
    Case("OpUDot", Vector(2 -> "%lvec4val", 3 -> "%lvec4val"), Vector("OpUDot.IdResultType")),
    Case("OpSUDot", Vector(0 -> "%ivec4"), Vector("OpSUDot.IdResultType")),
    Case("OpSUDot", Vector(2 -> "%ivec2val"), Vector("OpSUDot.Vector1")),
    Case("OpSUDot", Vector(0 -> "%long", 2 -> "%lvec4val"), Vector("OpSUDot.Vector1")),
    Case("OpSUDot", Vector(3 -> "%vec"), Vector("OpSUDot.Vector2")),
    Case("OpSUDot", Vector(2 -> "%lvec4val", 3 -> "%lvec4val"), Vector("OpSUDot.IdResultType")),
    Case("OpSDotAccSat", Vector(0 -> "%ivec4", 4 -> "%ivec"), Vector("OpSDotAccSat.IdResultType")),
    Case("OpSDotAccSat", Vector(2 -> "%vec"), Vector("OpSDotAccSat.Vector1")),
    Case("OpSDotAccSat", Vector(3 -> "%vec"), Vector("OpSDotAccSat.Vector1", "OpSDotAccSat.Vector2")),
    Case("OpSDotAccSat", Vector(4 -> "%fval"), Vector("OpSDotAccSat.Accumulator")),
    Case("OpSDotAccSat", Vector(2 -> "%lvec4val", 3 -> "%lvec4val"), Vector("OpSDotAccSat.IdResultType")),
    Case("OpUDotAccSat", Vector(0 -> "%sint", 4 -> "%sone"), Vector("OpUDotAccSat.IdResultType")),
    Case("OpUDotAccSat", Vector(2 -> "%vec"), Vector("OpUDotAccSat.Vector1")),
    Case("OpUDotAccSat", Vector(3 -> "%vec"), Vector("OpUDotAccSat.Vector1", "OpUDotAccSat.Vector2")),
    Case("OpUDotAccSat", Vector(4 -> "%fval"), Vector("OpUDotAccSat.Accumulator")),
    Case("OpUDotAccSat", Vector(2 -> "%lvec4val", 3 -> "%lvec4val"), Vector("OpUDotAccSat.IdResultType")),
    Case("OpSUDotAccSat", Vector(0 -> "%ivec4", 4 -> "%ivec"), Vector("OpSUDotAccSat.IdResultType")),
    Case("OpSUDotAccSat", Vector(2 -> "%ivec2val"), Vector("OpSUDotAccSat.Vector1")),
    Case("OpSUDotAccSat", Vector(3 -> "%vec"), Vector("OpSUDotAccSat.Vector2")),
    Case("OpSUDotAccSat", Vector(4 -> "%fval"), Vector("OpSUDotAccSat.Accumulator")),
    Case("OpSUDotAccSat", Vector(2 -> "%lvec4val", 3 -> "%lvec4val"), Vector("OpSUDotAccSat.IdResultType")),
    Case("OpConvertPtrToU", Vector(0 -> "%sint"), Vector("OpConvertPtrToU.IdResultType")),
    Case("OpConvertPtrToU", Vector(0 -> "%ivec4"), Vector("OpConvertPtrToU.IdResultType")),
    Case("OpConvertPtrToU", Vector(2 -> "%one"), Vector("OpConvertPtrToU.Pointer")),
    Case("OpConvertUToPtr", Vector(0 -> "%int"), Vector("OpConvertUToPtr.IdResultType")),
    Case("OpConvertUToPtr", Vector(2 -> "%sone"), Vector("OpConvertUToPtr.IntegerValue")),
    Case("OpConvertUToPtr", Vector(2 -> "%ivec4"), Vector("OpConvertUToPtr.IntegerValue")),
    Case("OpPtrCastToGeneric", Vector(0 -> "%ptr"), Vector("OpPtrCastToGeneric.IdResultType")),
    Case("OpPtrCastToGeneric", Vector(2 -> "%genval"), Vector("OpPtrCastToGeneric.Pointer")),
    Case("OpGenericCastToPtr", Vector(0 -> "%genptr"), Vector("OpGenericCastToPtr.IdResultType")),
    Case("OpGenericCastToPtr", Vector(2 -> "%var"), Vector("OpGenericCastToPtr.Pointer")),
    Case("OpGenericCastToPtrExplicit", Vector(0 -> "%void"), Vector("OpGenericCastToPtrExplicit.IdResultType")),
    Case("OpGenericCastToPtrExplicit", Vector(2 -> "%var"), Vector("OpGenericCastToPtrExplicit.Pointer")),
    Case(
      "OpGenericCastToPtrExplicit",
      Vector(0 -> "%ptrPrivate", 3 -> "Private"),
      Vector("OpGenericCastToPtrExplicit.Storage")
    ),
    Case(
      "OpGenericCastToPtrExplicit",
      Vector(3 -> "Workgroup"),
      Vector("OpGenericCastToPtrExplicit.IdResultType")
    ),
    Case("OpBitcast", Vector(0 -> "%void"), Vector("OpBitcast.IdResultType")),
    Case("OpBitcast", Vector(2 -> "%dval"), Vector("OpBitcast.Operand")),
    Case("OpBitcast", Vector(2 -> "%one"), Vector("OpBitcast.Operand"))
  )

  test("every rule has a valid module and a module that breaks it") {
    val environment = Validation.Environment.OpenCLLibrary
    val failures    = Vector.newBuilder[String]
    val ids         = RuleTable.rules.map(_.id)
    if (ids.distinct.size != ids.size) failures += s"duplicate rule ids ${ids.diff(ids.distinct)}"
    val live    = RuleTable.rules.map(rule => rule.id -> rule).toMap
    val covered = cases.flatMap(_.expected).toSet

    live.keys.foreach(id => if (!covered.contains(id)) failures += s"$id: no test case")
    covered.foreach(id => if (!live.contains(id)) failures += s"$id: not a rule of the table")

    cases.foreach { testCase =>
      witnesses.get(testCase.opcode) match {
        case None          => failures += s"${testCase.opcode}: no witness"
        case Some(witness) =>
          val validViolations = RuleCheck.violations(assemble(witness.text(witness.operands)), environment)
          if (validViolations.nonEmpty) failures +=
            s"${testCase.opcode}: valid witness reports ${validViolations.map(_.rule)}"
          val changed = testCase.changes.foldLeft(witness.operands) { case (values, (index, value)) =>
            values.updated(index, value)
          }
          val reported = RuleCheck.violations(assemble(witness.text(changed)), environment).map(_.rule).distinct
          if (reported.toSet != testCase.expected.toSet)
            failures += s"${testCase.opcode} ${testCase.changes}: expected ${testCase.expected.sorted}, " +
              s"reported ${reported.sorted}"
      }
    }

    assertEquals(failures.result(), Vector.empty[String])
  }
}
