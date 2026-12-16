package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef

object SPIRVRulesExtBindlessImages {

  private def rule(opcode: String, predicate: Predicate, quote: String, detail: String): Rule =
    Rule(opcode, "Operand", predicate, Citation.quoted(Document.IntelBindlessImages, "", "", quote), detail)

  private val pointer: Predicate = Predicate.ValueOf(Vector(TypeClass.Pointer))
  private val handle: Predicate  =
    Predicate.TypeShape(
      TypeRef.OperandPointee("Operand"),
      Vector(TypeClass.Integer),
      Vector(1L),
      Vector(32L, 64L),
      0L
    )

  private val pointerQuote =
    "Converts an unsigned integer pointed by Operand to image type."
  private val widthQuote =
    "Unsigned integer is either a 32 or 64 bit unsigned integer."

  private def handles(opcode: String): Vector[Rule] = Vector(
    rule(opcode, pointer, pointerQuote, "Pointer"),
    rule(opcode, handle, widthQuote, "Pointee")
  )

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extBindlessImages" ->
      (handles("OpConvertHandleToImageINTEL") ++ handles("OpConvertHandleToSamplerINTEL") ++
        handles("OpConvertHandleToSampledImageINTEL"))
  )
}
