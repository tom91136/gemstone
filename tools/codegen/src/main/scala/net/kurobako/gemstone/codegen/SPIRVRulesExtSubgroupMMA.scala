package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass

object SPIRVRulesExtSubgroupMMA {

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String): Rule =
    Rule(opcode, operand, predicate, Citation.quoted(Document.IntelSubgroupMMA, "", "", quote))

  private val integerOrFloating =
    Predicate.Shape(Vector(TypeClass.Integer, TypeClass.Floating), Vector.empty[Long], Vector.empty[Long], -1L)

  private val constantInteger32Scalar =
    Predicate.All(
      Vector(
        Predicate.IsConstant,
        Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L), -1L)
      )
    )

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extSubgroupMMA" -> Vector(
      rule(
        "OpSubgroupMatrixMultiplyAccumulateINTEL",
        "K Dim",
        constantInteger32Scalar,
        "It must come from a constant instruction with scalar 32-bit integer type."
      ),
      rule(
        "OpSubgroupMatrixMultiplyAccumulateINTEL",
        "Matrix A",
        integerOrFloating,
        "The type of Matrix A must be a scalar or vector of floating-point or integer type."
      ),
      rule(
        "OpSubgroupMatrixMultiplyAccumulateINTEL",
        "Matrix B",
        integerOrFloating,
        "It must be a scalar or vector of floating-point or integer type."
      ),
      rule(
        "OpSubgroupMatrixMultiplyAccumulateINTEL",
        "Matrix C",
        integerOrFloating,
        "It must be a scalar or vector of floating-point or integer type."
      )
    )
  )
}
