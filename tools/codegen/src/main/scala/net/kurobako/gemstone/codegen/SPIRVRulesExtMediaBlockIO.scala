package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass

object SPIRVRulesExtMediaBlockIO {

  private def cite(opcode: String, quote: String): Citation =
    Citation.quoted(Document.IntelMediaBlockIO, "", opcode, quote)

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String): Rule =
    Rule(opcode, operand, predicate, cite(opcode, quote))

  private val sampledImage =
    Predicate.Image(false, Vector.empty, Vector(0L, 2L), Vector.empty, Vector.empty, false)

  private val scalarOrVector =
    Predicate.TypeOf(Vector(TypeClass.Scalar, TypeClass.Vector))

  private val integerVector =
    Predicate.ValueOf(Vector(TypeClass.VectorOf(TypeClass.Integer)))

  private def mediaBlock(opcode: String): Vector[Rule] = Vector(
    rule(
      opcode,
      "Image",
      sampledImage,
      "Image must be an object whose type is OpTypeImage with a Sampled operand of 0 or 2."
    ),
    rule(opcode, "Coordinate", integerVector, "must be a vector of integer type.")
  )

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extMediaBlockIO" ->
      (mediaBlock("OpSubgroupImageMediaBlockReadINTEL") ++
        Vector(rule(
          "OpSubgroupImageMediaBlockReadINTEL",
          "IdResultType",
          scalarOrVector,
          "may be a scalar or a vector type."
        )) ++
        mediaBlock("OpSubgroupImageMediaBlockWriteINTEL") ++
        Vector(rule(
          "OpSubgroupImageMediaBlockWriteINTEL",
          "Data",
          Predicate.ValueOf(Vector(TypeClass.Scalar, TypeClass.Vector)),
          "The type of Data is used to compute the maximum size of the 2D region that may be written, and may be a scalar or a vector type."
        )))
  )
}
