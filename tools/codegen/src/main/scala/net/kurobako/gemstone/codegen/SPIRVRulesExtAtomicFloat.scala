package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeAspect
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef

object SPIRVRulesExtAtomicFloat {

  private val modifications = "Modifications to the SPIR-V Specification, Version 1.5"

  private def cite(document: Document, opcode: String, quote: String): Citation =
    Citation.quoted(document, modifications, opcode, quote)

  private val nvWidening =
    "Modify each of the instructions OpAtomicFAddEXT, OpAtomicFMinEXT, OpAtomicFMaxEXT, and OpAtomicExchange to allow the Result Type to be a vector of float16 with two or four components."

  private def nvException(base: Citation): Citation =
    Citation.WithException(base, Citation.quoted(Document.NVAtomicFloat16Vector, modifications, "", nvWidening))

  private val sameAsResult = Predicate.SameAsResult

  private val pointeeSameAsResult =
    Predicate.Relates(TypeRef.Result, TypeRef.TargetPointee, TypeAspect.Type, true)

  private val float16Vector = Predicate.All(
    Vector(
      Predicate.HasCapability("AtomicFloat16VectorNV"),
      Predicate.Shape(Vector(TypeClass.Floating), Vector(2L, 4L), Vector(16L), -1L)
    )
  )

  private val floatScalar =
    Predicate.Shape(Vector(TypeClass.Floating), Vector(1L), Vector.empty[Long], -1L)

  private val intOrFloatScalar = Predicate.Shape(
    Vector(TypeClass.OneOf(Vector(TypeClass.Integer, TypeClass.Floating))),
    Vector(1L),
    Vector.empty[Long],
    -1L
  )

  private def widened(scalar: Predicate): Predicate =
    Predicate.AnyOf(Vector(scalar, float16Vector))

  private def atomic(document: Document, opcode: String, resultType: Predicate, resultQuote: String): Vector[Rule] =
    Vector(
      Rule(opcode, "IdResultType", widened(resultType), nvException(cite(document, opcode, resultQuote))),
      Rule(
        opcode,
        "Value",
        sameAsResult,
        cite(document, opcode, "The type of Value must be the same as Result Type.")
      ),
      Rule(
        opcode,
        "Pointer",
        pointeeSameAsResult,
        cite(document, opcode, "The type of the value pointed to by Pointer must be the same as Result Type.")
      )
    )

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extAtomicFloatAdd" -> atomic(
      Document.AtomicFloatAdd,
      "OpAtomicFAddEXT",
      floatScalar,
      "Result Type must be a floating-point type scalar."
    ),
    "extAtomicFloatMinMax" ->
      (atomic(
        Document.AtomicFloatMinMax,
        "OpAtomicFMinEXT",
        floatScalar,
        "Result Type must be a floating-point type."
      ) ++
        atomic(
          Document.AtomicFloatMinMax,
          "OpAtomicFMaxEXT",
          floatScalar,
          "Result Type must be a floating-point type."
        )),
    "extAtomicFloatExchange" -> Vector(
      Rule(
        "OpAtomicExchange",
        "IdResultType",
        widened(intOrFloatScalar),
        nvException(
          Citation.core(
            "3.3.18 Atomic Instructions",
            "OpAtomicExchange",
            "Result Type must be a scalar of integer type or floating-point type."
          )
        )
      )
    )
  )
}
