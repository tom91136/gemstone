package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeAspect
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef

object SPIRVRulesExtPredicatedIO {

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String): Rule =
    Rule(opcode, operand, predicate, Citation.quoted(Document.IntelPredicatedIO, "", "", quote))

  private val pointer: Predicate       = Predicate.ValueOf(Vector(TypeClass.Pointer))
  private val booleanScalar: Predicate =
    Predicate.Shape(Vector(TypeClass.Bool), Vector(1L), Vector.empty[Long], -1L)
  private val numerical: Predicate =
    Predicate.Shape(Vector(TypeClass.Integer, TypeClass.Floating), Vector.empty[Long], Vector.empty[Long], -1L)

  private val pointerQuote   = "Its type must be a pointer."
  private val predicateQuote = "must be a Scalar Boolean type."
  private val volatileQuote  = "Volatile is not allowed."

  private def memoryOperands(opcode: String): Rule =
    rule(opcode, "MemoryAccess", Predicate.MaskExcludes("Volatile"), volatileQuote)

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extPredicatedIO" -> (
      Vector(
        rule("OpPredicatedLoadINTEL", "Pointer", pointer, pointerQuote),
        rule("OpPredicatedLoadINTEL", "Predicate", booleanScalar, predicateQuote),
        rule(
          "OpPredicatedLoadINTEL",
          "Default Value",
          Predicate.Relates(TypeRef.Operand("Default Value"), TypeRef.Result, TypeAspect.Type, true),
          "The type of Default Value must be the same as Result Type."
        ),
        memoryOperands("OpPredicatedLoadINTEL")
      ) ++ Vector(
        rule("OpPredicatedStoreINTEL", "Pointer", pointer, pointerQuote),
        rule(
          "OpPredicatedStoreINTEL",
          "Object",
          numerical,
          "It's type must be a scalar or vector of numerical-type."
        ),
        rule("OpPredicatedStoreINTEL", "Predicate", booleanScalar, predicateQuote),
        memoryOperands("OpPredicatedStoreINTEL")
      )
    )
  )
}
