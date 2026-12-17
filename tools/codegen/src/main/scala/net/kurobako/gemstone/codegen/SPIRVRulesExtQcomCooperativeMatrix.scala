package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef

object SPIRVRulesExtQcomCooperativeMatrix {

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String): Rule =
    Rule(
      opcode,
      operand,
      predicate,
      Citation.quoted(Document.QcomCooperativeMatrixConversion, "", "", quote)
    )

  private val arrayElementQuote =
    "Source Array must be a one-dimensional array whose element type is either a 32-bit OpTypeInt " +
      "(unsigned/signed) or an OpTypeFloat with the default IEEE 754 encoding (32-bit or 16-bit)."

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extQcomCooperativeMatrix" -> Vector(
      rule(
        "OpExtractSubArrayQCOM",
        "index",
        Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L), 1L),
        "Start Index is a signed 32-bit OpTypeInt value."
      ),
      rule(
        "OpExtractSubArrayQCOM",
        "Source Array",
        Predicate.ArrayOf(Vector(TypeClass.Integer, TypeClass.FloatingWithoutEncoding), Vector(16L, 32L)),
        arrayElementQuote
      ),
      rule(
        "OpBitCastArrayQCOM",
        "Source Array",
        Predicate.ArrayOf(Vector(TypeClass.Integer, TypeClass.FloatingWithoutEncoding), Vector(16L, 32L)),
        arrayElementQuote
      ),
      rule(
        "OpCompositeConstructCoopMatQCOM",
        "Source Array",
        Predicate.CooperativeMatrixArrayLength(TypeRef.Result, extracting = false),
        "The Source Array's Length must be 8 if its Element Type is unsigned 32-bit OpTypeInt " +
          "and must match the Result Type's Columns otherwise."
      ),
      rule(
        "OpCompositeExtractCoopMatQCOM",
        "Source Cooperative Matrix",
        Predicate.ValueOf(Vector(TypeClass.Opaque("OpTypeCooperativeMatrixKHR"))),
        "Source CoopMat is a cooperative matrix from which arrays for invocations in a subgroup are extracted."
      ),
      rule(
        "OpCompositeExtractCoopMatQCOM",
        "IdResultType",
        Predicate.CooperativeMatrixArrayLength(TypeRef.Operand("Source Cooperative Matrix"), extracting = true),
        "Either Result Type's Element Type must be the same as _Source CoopMat_s Component Type " +
          "and its Length must be _Source CoopMat_s Columns, or the Element Type must be unsigned 32-bit " +
          "OpTypeInt and the Length must be 8."
      )
    )
  )
}
