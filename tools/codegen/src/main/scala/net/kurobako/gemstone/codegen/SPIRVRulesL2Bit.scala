package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeAspect
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef

object SPIRVRulesL2Bit {

  private val bitInstructions = "3.3.14 Bit Instructions"

  private def cite(opcode: String, quote: String): SPIRVRules.Citation =
    SPIRVRules.Citation.core(bitInstructions, opcode, quote)

  private def all(predicates: Predicate*): Predicate = Predicate.All(predicates.toVector)

  private val integerScalarOrVector = Vector(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))

  private def integerValue: Predicate = Predicate.ValueOf(integerScalarOrVector)

  private def sameAsResult: Predicate =
    Predicate.Relates(TypeRef.Target, TypeRef.Result, TypeAspect.Type, true)

  private def sameCountAsResult: Predicate =
    Predicate.Relates(TypeRef.Target, TypeRef.Result, TypeAspect.ComponentCount, true)

  private def sameWidthAsResult: Predicate =
    Predicate.Relates(TypeRef.Target, TypeRef.Result, TypeAspect.ComponentWidth, true)

  private def sameCountAs(operand: String): Predicate =
    Predicate.Relates(TypeRef.Target, TypeRef.Operand(operand), TypeAspect.ComponentCount, true)

  private def integerOperand: Predicate = all(integerValue, sameCountAsResult, sameWidthAsResult)

  private val binaryQuote =
    "The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same " +
      "number of components as Result Type. They must have the same component width as Result Type."
  private val notQuote =
    "It must have the same number of components as Result Type. The component width must equal the component " +
      "width in Result Type."
  private val shiftQuote =
    "The type of each Base and Shift must be a scalar or vector of integer type. Base and Shift must have the " +
      "same number of components. The number of components and bit width of the type of Base must be the same " +
      "as in Result Type."
  private val countQuote =
    "Base must be a scalar or vector of integer type. It must have the same number of components as Result Type."
  private val reverseQuote          = "The type of Base must be the same as Result Type."
  private val fieldBaseQuote        = "The type of Base and Insert must be the same as Result Type."
  private val fieldExtractBaseQuote = "The type of Base must be the same as Result Type."
  private val fieldCountQuote       = "Count must be an integer type scalar."
  private val unsignedExtractQuote  =
    "The semantics are the same as with OpBitFieldSExtract with the exception that there is no sign extension."
  private val fieldOffsetQuote = "Offset must be an integer type scalar."

  private val scalarInteger = Predicate.ValueOf(Vector(TypeClass.Integer))

  val families: Vector[(String, Vector[Rule])] = Vector(
    "l2Bit" -> (
      Vector("OpBitwiseAnd", "OpBitwiseOr", "OpBitwiseXor").flatMap { opcode =>
        Vector(
          Rule(opcode, "Operand 1", integerOperand, cite(opcode, binaryQuote)),
          Rule(opcode, "Operand 2", integerOperand, cite(opcode, binaryQuote))
        )
      } ++
        Vector("OpShiftLeftLogical", "OpShiftRightLogical", "OpShiftRightArithmetic").flatMap { opcode =>
          Vector(
            Rule(opcode, "Base", integerOperand, cite(opcode, shiftQuote)),
            Rule(
              opcode,
              "Shift",
              all(integerValue, sameCountAs("Base")),
              cite(opcode, shiftQuote)
            )
          )
        } ++
        Vector(
          Rule("OpNot", "Operand", integerOperand, cite("OpNot", notQuote)),
          Rule("OpBitCount", "Base", all(integerValue, sameCountAsResult), cite("OpBitCount", countQuote)),
          Rule("OpBitReverse", "Base", sameAsResult, cite("OpBitReverse", reverseQuote)),
          Rule("OpBitFieldInsert", "Base", sameAsResult, cite("OpBitFieldInsert", fieldBaseQuote)),
          Rule("OpBitFieldInsert", "Insert", sameAsResult, cite("OpBitFieldInsert", fieldBaseQuote)),
          Rule("OpBitFieldInsert", "Offset", scalarInteger, cite("OpBitFieldInsert", fieldOffsetQuote)),
          Rule("OpBitFieldInsert", "Count", scalarInteger, cite("OpBitFieldInsert", fieldCountQuote)),
          Rule("OpBitFieldSExtract", "Base", sameAsResult, cite("OpBitFieldSExtract", fieldExtractBaseQuote)),
          Rule("OpBitFieldSExtract", "Offset", scalarInteger, cite("OpBitFieldSExtract", fieldOffsetQuote)),
          Rule("OpBitFieldSExtract", "Count", scalarInteger, cite("OpBitFieldSExtract", fieldCountQuote)),
          Rule("OpBitFieldUExtract", "Base", sameAsResult, cite("OpBitFieldUExtract", unsignedExtractQuote)),
          Rule("OpBitFieldUExtract", "Offset", scalarInteger, cite("OpBitFieldUExtract", unsignedExtractQuote)),
          Rule("OpBitFieldUExtract", "Count", scalarInteger, cite("OpBitFieldUExtract", unsignedExtractQuote))
        )
    )
  )
}
