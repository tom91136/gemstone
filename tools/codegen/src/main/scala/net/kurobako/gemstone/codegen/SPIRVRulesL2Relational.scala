package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeAspect
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef

object SPIRVRulesL2Relational {

  private val relational = "3.3.15 Relational and Logical Instructions"

  private def cite(opcode: String, quote: String): SPIRVRules.Citation =
    SPIRVRules.Citation.core(relational, opcode, quote)

  private def typeIs(classes: TypeClass*): Predicate = Predicate.TypeOf(Vector(classes*))

  private def valueIs(classes: TypeClass*): Predicate = Predicate.ValueOf(Vector(classes*))

  private def all(predicates: Predicate*): Predicate = Predicate.All(Vector(predicates*))

  private def sameAsResult: Predicate = Predicate.Relates(TypeRef.Target, TypeRef.Result, TypeAspect.Type, true)

  private def sameCountAsResult: Predicate =
    Predicate.Relates(TypeRef.Target, TypeRef.Result, TypeAspect.ComponentCount, true)

  private def sameTypeAs(operand: String): Predicate =
    Predicate.Relates(TypeRef.Target, TypeRef.Operand(operand), TypeAspect.Type, true)

  private def sameWidthAs(operand: String): Predicate =
    Predicate.Relates(TypeRef.Target, TypeRef.Operand(operand), TypeAspect.ComponentWidth, true)

  private def sameCountAs(operand: String): Predicate =
    Predicate.Relates(TypeRef.Target, TypeRef.Operand(operand), TypeAspect.ComponentCount, true)

  private val boolScalarOrVector       = Vector(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))
  private val integerScalarOrVector    = Vector(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))
  private val floatingScalarOrVector   = Vector(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))
  private val boolResult               = typeIs(boolScalarOrVector*)
  private val integerComparisonOperand = all(valueIs(integerScalarOrVector*), sameCountAsResult)
  private val floatingComparison       = all(valueIs(floatingScalarOrVector*), sameCountAsResult)

  private val boolResultQuote     = "Result Type must be a scalar or vector of Boolean type."
  private val integerCompareQuote =
    "The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same " +
      "component width, and they must have the same number of components as Result Type."
  private val floatCompareQuote =
    "The type of Operand 1 and Operand 2 must be a scalar or vector of floating-point type. They must have the " +
      "same type, and they must have the same number of components as Result Type."
  private val floatOperandQuote =
    "x must be a scalar or vector of floating-point type. It must have the same number of components as Result Type."
  private val operandsSameAsResultQuote = "The types of Object 1 and Object 2 must be the same as Result Type."
  private val conditionQuote            = "Condition must be a scalar or vector of Boolean type."
  private val secondOperandQuote        = "y must have the same type as x."

  private val integerComparisons = Vector(
    "OpIEqual",
    "OpINotEqual",
    "OpUGreaterThan",
    "OpUGreaterThanEqual",
    "OpULessThan",
    "OpULessThanEqual",
    "OpSGreaterThan",
    "OpSGreaterThanEqual",
    "OpSLessThan",
    "OpSLessThanEqual"
  )

  private val floatComparisons = Vector(
    "OpFOrdEqual",
    "OpFUnordEqual",
    "OpFOrdNotEqual",
    "OpFUnordNotEqual",
    "OpFOrdLessThan",
    "OpFUnordLessThan",
    "OpFOrdGreaterThan",
    "OpFUnordGreaterThan",
    "OpFOrdLessThanEqual",
    "OpFUnordLessThanEqual",
    "OpFOrdGreaterThanEqual",
    "OpFUnordGreaterThanEqual"
  )

  private def integerComparison(opcode: String): Vector[Rule] =
    Vector(
      Rule(opcode, "IdResultType", boolResult, cite(opcode, boolResultQuote)),
      Rule(opcode, "Operand 1", integerComparisonOperand, cite(opcode, integerCompareQuote)),
      Rule(
        opcode,
        "Operand 2",
        all(valueIs(integerScalarOrVector*), sameCountAs("Operand 1"), sameWidthAs("Operand 1")),
        cite(opcode, integerCompareQuote)
      )
    )

  private def floatComparison(opcode: String): Vector[Rule] =
    Vector(
      Rule(opcode, "IdResultType", boolResult, cite(opcode, boolResultQuote)),
      Rule(opcode, "Operand 1", floatingComparison, cite(opcode, floatCompareQuote)),
      Rule(
        opcode,
        "Operand 2",
        all(valueIs(floatingScalarOrVector*), sameTypeAs("Operand 1")),
        cite(opcode, floatCompareQuote)
      )
    )

  private def logicalBinary(opcode: String): Vector[Rule] =
    Vector(
      Rule(opcode, "IdResultType", boolResult, cite(opcode, boolResultQuote)),
      Rule(opcode, "Operand 1", sameAsResult, cite(opcode, "The type of Operand 1 must be the same as Result Type.")),
      Rule(opcode, "Operand 2", sameAsResult, cite(opcode, "The type of Operand 2 must be the same as Result Type."))
    )

  val families: Vector[(String, Vector[Rule])] = Vector(
    "l2RelationalInteger"  -> integerComparisons.flatMap(integerComparison),
    "l2RelationalFloating" -> floatComparisons.flatMap(floatComparison),
    "l2RelationalLogical"  -> (
      Vector("OpLogicalEqual", "OpLogicalNotEqual", "OpLogicalOr", "OpLogicalAnd").flatMap(logicalBinary) ++
        Vector(
          Rule(
            "OpLogicalNot",
            "IdResultType",
            boolResult,
            cite("OpLogicalNot", boolResultQuote)
          ),
          Rule(
            "OpLogicalNot",
            "Operand",
            sameAsResult,
            cite("OpLogicalNot", "The type of Operand must be the same as Result Type.")
          ),
          Rule(
            "OpAny",
            "IdResultType",
            typeIs(TypeClass.Bool),
            cite("OpAny", "Result Type must be a Boolean type scalar.")
          ),
          Rule(
            "OpAny",
            "Vector",
            valueIs(TypeClass.VectorOf(TypeClass.Bool)),
            cite("OpAny", "Vector must be a vector of Boolean type.")
          ),
          Rule(
            "OpAll",
            "IdResultType",
            typeIs(TypeClass.Bool),
            cite("OpAll", "Result Type must be a Boolean type scalar.")
          ),
          Rule(
            "OpAll",
            "Vector",
            valueIs(TypeClass.VectorOf(TypeClass.Bool)),
            cite("OpAll", "Vector must be a vector of Boolean type.")
          ),
          Rule("OpIsNan", "IdResultType", boolResult, cite("OpIsNan", boolResultQuote)),
          Rule("OpIsNan", "x", floatingComparison, cite("OpIsNan", floatOperandQuote)),
          Rule("OpIsInf", "IdResultType", boolResult, cite("OpIsInf", boolResultQuote)),
          Rule("OpIsInf", "x", floatingComparison, cite("OpIsInf", floatOperandQuote)),
          Rule("OpIsFinite", "x", floatingComparison, cite("OpIsFinite", floatOperandQuote)),
          Rule("OpIsNormal", "x", floatingComparison, cite("OpIsNormal", floatOperandQuote)),
          Rule("OpSignBitSet", "x", floatingComparison, cite("OpSignBitSet", floatOperandQuote)),
          Rule("OpSelect", "Object 1", sameAsResult, cite("OpSelect", operandsSameAsResultQuote)),
          Rule("OpSelect", "Object 2", sameAsResult, cite("OpSelect", operandsSameAsResultQuote)),
          Rule(
            "OpSelect",
            "Condition",
            all(
              valueIs(boolScalarOrVector*),
              Predicate.Implies(
                valueIs(TypeClass.VectorOf(TypeClass.Bool)),
                Predicate.Relates(TypeRef.Result, TypeRef.Target, TypeAspect.ComponentCount, true)
              )
            ),
            cite("OpSelect", conditionQuote)
          )
        ) ++
        Vector("OpLessOrGreater", "OpOrdered", "OpUnordered").flatMap { opcode =>
          Vector(
            Rule(opcode, "x", floatingComparison, cite(opcode, floatOperandQuote)),
            Rule(opcode, "y", sameTypeAs("x"), cite(opcode, secondOperandQuote))
          )
        }
    )
  )
}
