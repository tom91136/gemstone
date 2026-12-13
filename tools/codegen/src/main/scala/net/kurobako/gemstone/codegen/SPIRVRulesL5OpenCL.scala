package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass

object SPIRVRulesL5OpenCL {

  private val rules = "Validation Rules"
  private val types = "Basic Scalar and Vector Types"

  private def cite(section: String, quote: String): Citation =
    Citation.quoted(Document.OpenCLEnvironment, section, "", quote)

  private val OpenCL = Vector("OpenCLCompute", "OpenCLLibrary")

  private def rule(
      opcode: String,
      operand: String,
      predicate: Predicate,
      citation: Citation,
      suffix: String = ".OpenCL"
  ): Rule =
    Rule(opcode, operand, predicate, citation, suffix, OpenCL)

  private val atomicPointerPredicate = Predicate.AnyOf(
    Vector(
      Predicate.PointerStorageClass(Vector("Function", "Workgroup", "CrossWorkgroup")),
      Predicate.All(
        Vector(Predicate.HasCapability("GenericPointer"), Predicate.PointerStorageClass(Vector("Generic")))
      )
    )
  )

  private val kernelEntryQuote = "The Execution Model declared in OpEntryPoint must be Kernel."
  private val recursionQuote   =
    "Recursion is not supported. The static function call graph for an entry point must not contain cycles."
  private val signednessQuote = "Signedness must be 0, indicating no signedness semantics."
  private val intWidthQuote   =
    "OpTypeInt, with Width equal to 8, 16, 32, or 64, and with Signedness equal to zero, indicating no signedness semantics."
  private val floatWidthQuote  = "OpTypeFloat, with Width equal to 16, 32, or 64."
  private val sampledTypeQuote = "Sampled Type must be OpTypeVoid."
  private val sampledQuote     =
    "Sampled must be 0, indicating that the image usage will be known at run time, not at compile time."
  private val msQuote     = "MS must be 0, indicating single-sampled content."
  private val formatQuote =
    "Image Format must be Unknown, indicating that the image does not have a specified format."
  private val atomicPointerQuote =
    "The Pointer operand must be a pointer to the Function, Workgroup, or CrossWorkgroup Storage Classes. Note that " +
      "an Atomic Instruction on a pointer to the Function Storage Class is valid, but does not have defined behavior. " +
      "For OpenCL environments that support and declare the GenericPointer capability, the Pointer operand may be a " +
      "pointer to the Generic Storage Class, however behavior is still undefined if the Generic pointer represents a " +
      "pointer to the Function Storage Class."
  private val atomicWidthQuote =
    "Only 32-bit integer types are supported for the Result Type and/or type of Value."
  private val int64AtomicsQuote =
    "When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions."

  private val int64Atomics = "cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics"

  private val atomicOpcodes: Vector[(String, Boolean, Boolean)] = Vector(
    ("OpAtomicLoad", true, false),
    ("OpAtomicStore", false, true),
    ("OpAtomicExchange", true, true),
    ("OpAtomicCompareExchange", true, true),
    ("OpAtomicCompareExchangeWeak", true, true),
    ("OpAtomicIIncrement", true, false),
    ("OpAtomicIDecrement", true, false),
    ("OpAtomicIAdd", true, true),
    ("OpAtomicISub", true, true),
    ("OpAtomicSMin", true, true),
    ("OpAtomicUMin", true, true),
    ("OpAtomicSMax", true, true),
    ("OpAtomicUMax", true, true),
    ("OpAtomicAnd", true, true),
    ("OpAtomicOr", true, true),
    ("OpAtomicXor", true, true),
    ("OpAtomicFlagTestAndSet", false, false),
    ("OpAtomicFlagClear", false, false),
    ("OpAtomicFMinEXT", false, false),
    ("OpAtomicFMaxEXT", false, false),
    ("OpAtomicFAddEXT", false, false)
  )

  private def atomicPointer(opcode: String): Rule =
    rule(opcode, "Pointer", atomicPointerPredicate, cite(rules, atomicPointerQuote))

  private def baseWidth(is: Predicate): Predicate =
    Predicate.Implies(
      is,
      Predicate.AnyOf(Vector(Predicate.ComponentWidth(Vector(32L)), Predicate.HasCapability("Int64Atomics")))
    )

  private def int64Width(is: Predicate): Predicate =
    Predicate.Implies(
      Predicate.HasCapability("Int64Atomics"),
      Predicate.Implies(
        is,
        Predicate.AnyOf(Vector(Predicate.ComponentWidth(Vector(32L)), Predicate.ComponentWidth(Vector(64L))))
      )
    )

  private def atomicResult(opcode: String): Vector[Rule] = {
    val integer = Predicate.TypeOf(Vector(TypeClass.Integer))
    Vector(
      rule(opcode, "IdResultType", baseWidth(integer), cite(rules, atomicWidthQuote)),
      rule(
        opcode,
        "IdResultType",
        int64Width(integer),
        cite(int64Atomics, int64AtomicsQuote),
        ".OpenCL.Int64"
      )
    )
  }

  private def atomicValue(opcode: String): Vector[Rule] = {
    val integer = Predicate.ValueOf(Vector(TypeClass.Integer))
    Vector(
      rule(opcode, "Value", baseWidth(integer), cite(rules, atomicWidthQuote)),
      rule(
        opcode,
        "Value",
        int64Width(integer),
        cite(int64Atomics, int64AtomicsQuote),
        ".OpenCL.Int64"
      )
    )
  }

  val families: Vector[(String, Vector[Rule])] = Vector(
    "l5OpenCLTypes" -> Vector(
      rule("OpEntryPoint", "ExecutionModel", Predicate.OneOf(Vector(6L)), cite(rules, kernelEntryQuote)),
      rule("OpEntryPoint", "Entry Point", Predicate.AcyclicCallGraph, cite(rules, recursionQuote)),
      rule(
        "OpTypeInt",
        "Width",
        Predicate.AnyOf(
          Vector(
            Predicate.OneOf(Vector(8L, 16L, 32L, 64L)),
            Predicate.All(
              Vector(
                Predicate.HasCapability("ArbitraryPrecisionIntegersALTERA"),
                Predicate.NotOneOf(Vector(0L))
              )
            ),
            Predicate.All(
              Vector(Predicate.HasCapability("Int4TypeINTEL"), Predicate.OneOf(Vector(4L)))
            )
          )
        ),
        cite(types, intWidthQuote)
      ),
      rule("OpTypeInt", "Signedness", Predicate.OneOf(Vector(0L)), cite(rules, signednessQuote)),
      rule("OpTypeFloat", "Width", Predicate.OneOf(Vector(16L, 32L, 64L)), cite(types, floatWidthQuote)),
      rule("OpTypeImage", "Sampled Type", Predicate.TypeOf(Vector(TypeClass.Void)), cite(rules, sampledTypeQuote)),
      rule("OpTypeImage", "MS", Predicate.OneOf(Vector(0L)), cite(rules, msQuote)),
      rule("OpTypeImage", "Sampled", Predicate.OneOf(Vector(0L)), cite(rules, sampledQuote)),
      rule("OpTypeImage", "ImageFormat", Predicate.OneOf(Vector(0L)), cite(rules, formatQuote))
    ),
    "l5OpenCLAtomicPointers" -> atomicOpcodes.map((opcode, _, _) => atomicPointer(opcode)),
    "l5OpenCLAtomicResults"  -> atomicOpcodes.collect { case (opcode, true, _) => atomicResult(opcode) }.flatten,
    "l5OpenCLAtomicValues"   -> atomicOpcodes.collect { case (opcode, _, true) => atomicValue(opcode) }.flatten
  )
}
