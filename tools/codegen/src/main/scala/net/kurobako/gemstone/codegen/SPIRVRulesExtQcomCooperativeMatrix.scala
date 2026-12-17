package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass

object SPIRVRulesExtQcomCooperativeMatrix {

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String): Rule =
    Rule(
      opcode,
      operand,
      predicate,
      Citation.quoted(Document.QcomCooperativeMatrixConversion, "", "", quote)
    )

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
        "Source Array must be a one-dimensional array whose element type is either a 32-bit OpTypeInt " +
          "(unsigned/signed) or an OpTypeFloat with the default IEEE 754 encoding (32-bit or 16-bit)."
      ),
      rule(
        "OpBitCastArrayQCOM",
        "Source Array",
        Predicate.ArrayOf(Vector(TypeClass.Integer, TypeClass.FloatingWithoutEncoding), Vector(16L, 32L)),
        "Source Array must be a one-dimensional array whose element type is either a 32-bit OpTypeInt " +
          "(unsigned/signed) or an OpTypeFloat with the default IEEE 754 encoding (32-bit or 16-bit)."
      )
    )
  )
}
