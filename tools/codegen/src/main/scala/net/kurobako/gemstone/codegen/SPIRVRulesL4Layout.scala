package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.DecorationSubject
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule

object SPIRVRulesL4Layout {
  private val decorationTable  = "3.2.19 Decoration"
  private val explicitLayout   = "2.2.2 Types"
  private val shaderValidation = "2.16.2 Validation Rules for Shader Capabilities"
  private val member           = "Member 0 type, member 1 type, ..."

  private val arrayStrideQuote =
    "Each array type must have an ArrayStride decoration, unless it is an array that contains a structure decorated with Block or BufferBlock, in which case it must not have an ArrayStride decoration."
  private val matrixTargetQuote =
    "Applies only to a member of a structure type. Only valid on a matrix or array whose most basic element is a matrix."
  private val stridePositiveQuote = "Each ArrayStride and MatrixStride must be greater than zero."

  private def core(section: String, quote: String): Citation = Citation.core(section, "", quote)

  val kinds: Vector[(String, String, Predicate, Citation)] = Vector(
    (
      "Decoration.Block.Target",
      "Decoration",
      Predicate.DecorationTarget("Block", Vector(DecorationSubject.StructType)),
      core(decorationTable, "Apply only to a structure type to establish it is a memory interface block.")
    ),
    (
      "Decoration.BufferBlock.Target",
      "Decoration",
      Predicate.DecorationTarget("BufferBlock", Vector(DecorationSubject.StructType)),
      core(decorationTable, "Apply only to a structure type to establish it is a memory interface block.")
    ),
    (
      "Decoration.Offset.Target",
      "Decoration",
      Predicate.DecorationTarget("Offset", Vector(DecorationSubject.Member)),
      core(decorationTable, "Apply only to a structure-type member.")
    ),
    (
      "Decoration.ArrayStride.Target",
      "Decoration",
      Predicate.DecorationTarget("ArrayStride", Vector(DecorationSubject.ArrayType, DecorationSubject.PointerType)),
      core(
        decorationTable,
        "Apply to an array type to specify the stride, in bytes, of the array\u2019s elements. Can also apply to a pointer type to an array element."
      )
    ),
    (
      "Decoration.MatrixStride.Target",
      "Decoration",
      Predicate.DecorationTarget("MatrixStride", Vector(DecorationSubject.MatrixMember)),
      core(decorationTable, matrixTargetQuote)
    ),
    (
      "Decoration.RowMajor.Target",
      "Decoration",
      Predicate.DecorationTarget("RowMajor", Vector(DecorationSubject.MatrixMember)),
      core(decorationTable, matrixTargetQuote)
    ),
    (
      "Decoration.ColMajor.Target",
      "Decoration",
      Predicate.DecorationTarget("ColMajor", Vector(DecorationSubject.MatrixMember)),
      core(decorationTable, matrixTargetQuote)
    ),
    (
      "Decoration.Block.BufferBlock.Exclusive",
      "Decoration",
      Predicate.DecorationExclusive(Vector("Block", "BufferBlock")),
      core(
        shaderValidation,
        "It is invalid to apply more than one of Block and BufferBlock decorations to a structure type."
      )
    ),
    (
      "Decoration.RowMajor.ColMajor.Exclusive",
      "Decoration",
      Predicate.DecorationExclusive(Vector("RowMajor", "ColMajor")),
      core(decorationTable, "Must not be used with ColMajor on the same matrix or matrix aggregate.")
    ),
    (
      "Decoration.Block.Nested",
      "Decoration",
      Predicate.BlockNotNested,
      core(
        shaderValidation,
        "Block and BufferBlock decorations must not decorate a structure type that is nested at any level inside another structure type decorated with Block or BufferBlock."
      )
    ),
    (
      "Decoration.ArrayStride.Positive",
      "Decoration",
      Predicate.PositiveStride("ArrayStride"),
      core(explicitLayout, stridePositiveQuote)
    ),
    (
      "Decoration.MatrixStride.Positive",
      "Decoration",
      Predicate.PositiveStride("MatrixStride"),
      core(explicitLayout, stridePositiveQuote)
    )
  )

  val families: Vector[(String, Vector[Rule])] = Vector(
    "explicitLayout" -> Vector(
      Rule(
        "OpTypeStruct",
        member,
        Predicate.AnyOf(Vector(
          Predicate.ExplicitMemberDecoration("Offset"),
          Predicate.ExplicitMemberDecoration("OffsetIdEXT")
        )),
        core(explicitLayout, "Each structure-type member must have an Offset decoration."),
        name = "OpTypeStruct.MemberOffset"
      ),
      Rule(
        "OpTypeArray",
        "Element Type",
        Predicate.ExplicitArrayStride,
        core(explicitLayout, arrayStrideQuote),
        name = "OpTypeArray.ArrayStride"
      ),
      Rule(
        "OpTypeRuntimeArray",
        "Element Type",
        Predicate.ExplicitArrayStride,
        core(explicitLayout, arrayStrideQuote),
        name = "OpTypeRuntimeArray.ArrayStride"
      ),
      Rule(
        "OpTypeStruct",
        member,
        Predicate.ExplicitMatrixStride,
        core(
          explicitLayout,
          "Each structure-type member that is a matrix or array-of-matrices must be decorated with a MatrixStride decoration"
        ),
        name = "OpTypeStruct.MemberMatrixStride"
      ),
      Rule(
        "OpTypeStruct",
        member,
        Predicate.ExplicitMatrixMajor,
        core(explicitLayout, "and one of the RowMajor or ColMajor decorations."),
        name = "OpTypeStruct.MemberMatrixMajor"
      ),
      Rule(
        "OpTypeStruct",
        member,
        Predicate.ExplicitLayoutNoOverlap,
        core(
          explicitLayout,
          "ArrayStride, MatrixStride, and Offset decorations must not cause overlap between elements or with other members."
        ),
        name = "OpTypeStruct.MemberOverlap"
      ),
      Rule(
        "OpTypeStruct",
        member,
        Predicate.ExplicitDistinctOffsets,
        core(explicitLayout, "All members of a given structure must have distinct Offset decorations."),
        name = "OpTypeStruct.MemberDistinctOffset"
      ),
      Rule(
        "OpTypePointer",
        "Type",
        Predicate.BlockPointerArrayStride,
        core(
          explicitLayout,
          "A pointer to a structure decorated with Block or BufferBlock must not have an ArrayStride decoration"
        ),
        name = "OpTypePointer.BlockArrayStride"
      )
    )
  )
}
