package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef

object SPIRVRulesExt2DBlockIO {

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String, detail: String = ""): Rule =
    Rule(opcode, operand, predicate, Citation.quoted(Document.Intel2DBlockIO, "", "", quote), detail)

  private def all(predicates: Predicate*): Predicate = Predicate.All(predicates.toVector)

  private val constantInteger32Scalar: Predicate =
    all(
      Predicate.IsConstant,
      Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L), -1L)
    )
  private val integerScalar: Predicate =
    Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector.empty[Long], -1L)
  private val coordinate: Predicate =
    Predicate.Shape(Vector(TypeClass.Integer), Vector(2L), Vector.empty[Long], -1L)
  private val crossWorkgroup: Predicate = Predicate.Pointer(Vector("CrossWorkgroup"), Vector.empty)
  private val function: Predicate       = Predicate.Pointer(Vector("Function"), Vector.empty)

  private val elementSizeQuote =
    "The Element Size must be 1, 2, 4, or 8 bytes."
  private val blockOperandsQuote =
    "These operands must be constant instructions with scalar 32-bit integer type."
  private val memoryOperandsQuote =
    "These operands must be integer type scalars."
  private val coordinateQuote =
    "It must be a vector of two integer type components."
  private val sourceQuote =
    "It must be a pointer to the CrossWorkgroup storage class."
  private val destinationQuote =
    "It must be a pointer to the Function storage class."

  private def common(opcode: String): Vector[Rule] = Vector(
    rule(
      opcode,
      "Element Size",
      Predicate.ConstantValueIn(Vector(1L, 2L, 4L, 8L)),
      elementSizeQuote
    ),
    rule(opcode, "Block Width", constantInteger32Scalar, blockOperandsQuote),
    rule(opcode, "Block Height", constantInteger32Scalar, blockOperandsQuote),
    rule(opcode, "Block Count", constantInteger32Scalar, blockOperandsQuote),
    rule(opcode, "Memory Width", integerScalar, memoryOperandsQuote),
    rule(opcode, "Memory Height", integerScalar, memoryOperandsQuote),
    rule(opcode, "Memory Pitch", integerScalar, memoryOperandsQuote),
    rule(opcode, "Coordinate", coordinate, coordinateQuote)
  )

  private def load(opcode: String): Vector[Rule] =
    common(opcode) ++ Vector(
      rule(opcode, "Src Base Pointer", crossWorkgroup, sourceQuote),
      rule(opcode, "Dst Pointer", function, destinationQuote)
    )

  private val transformPointeeQuote =
    "If it is an OpTypePointer pointer, it must point to a scalar 32-bit integer type."

  val families: Vector[(String, Vector[Rule])] = Vector(
    "ext2DBlockIO" ->
      (load("OpSubgroup2DBlockLoadINTEL") ++
        load("OpSubgroup2DBlockLoadTransposeINTEL") ++
        (load("OpSubgroup2DBlockLoadTransformINTEL") ++ Vector(
          rule(
            "OpSubgroup2DBlockLoadTransformINTEL",
            "Dst Pointer",
            Predicate.Implies(
              Predicate.ValueOf(Vector(TypeClass.TypedPointer)),
              Predicate.TypeShape(
                TypeRef.OperandPointee("Dst Pointer"),
                Vector(TypeClass.Integer),
                Vector(1L),
                Vector(32L),
                -1L
              )
            ),
            transformPointeeQuote,
            detail = "Pointee"
          )
        )) ++
        Vector(
          rule("OpSubgroup2DBlockPrefetchINTEL", "Src Base Pointer", crossWorkgroup, sourceQuote)
        ) ++ common("OpSubgroup2DBlockPrefetchINTEL") ++
        Vector(
          rule("OpSubgroup2DBlockStoreINTEL", "Src Pointer", function, destinationQuote),
          rule("OpSubgroup2DBlockStoreINTEL", "Dst Base Pointer", crossWorkgroup, sourceQuote)
        ) ++ common("OpSubgroup2DBlockStoreINTEL"))
  )
}
