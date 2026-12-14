package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule

object SPIRVRulesCoreAnnotations {

  private val annotationInstructions = "3.3.3 Annotation Instructions"

  private def cite(opcode: String, quote: String): Citation =
    Citation.core(annotationInstructions, opcode, quote)

  private val decorationGroup = Predicate.Declares(Vector("OpDecorationGroup"))

  val families: Vector[(String, Vector[Rule])] = Vector(
    "coreAnnotation" -> Vector(
      Rule(
        "OpGroupDecorate",
        "Decoration Group",
        decorationGroup,
        cite("OpGroupDecorate", "Decoration Group is the <id> of an OpDecorationGroup instruction.")
      ),
      Rule(
        "OpGroupDecorate",
        "Targets",
        Predicate.Not(decorationGroup),
        cite("OpGroupDecorate", "The Targets list must not include the <id> of any OpDecorationGroup instruction.")
      ),
      Rule(
        "OpGroupMemberDecorate",
        "Decoration Group",
        decorationGroup,
        cite("OpGroupMemberDecorate", "Decoration Group is the <id> of an OpDecorationGroup instruction.")
      ),
      Rule(
        "OpGroupMemberDecorate",
        "Targets",
        Predicate.Declares(Vector("OpTypeStruct")),
        cite("OpGroupMemberDecorate", "Each <id> in the pair must be a target structure type")
      ),
      Rule(
        "OpMemberDecorate",
        "Structure Type",
        Predicate.Declares(Vector("OpTypeStruct")),
        cite("OpMemberDecorate", "Structure type is the <id> of a type from OpTypeStruct.")
      ),
      Rule(
        "OpMemberDecorateString",
        "Struct Type",
        Predicate.Declares(Vector("OpTypeStruct")),
        cite("OpMemberDecorateString", "Structure Type is the <id> of an OpTypeStruct.")
      ),
      Rule(
        "OpDecorateId",
        "Target",
        Predicate.Not(decorationGroup),
        cite("OpDecorateId", "Target must not be an OpDecorationGroup instruction.")
      ),
      Rule(
        "OpDecorateString",
        "Target",
        Predicate.Not(decorationGroup),
        cite(
          "OpDecorateString",
          "It can potentially be any <id> that is a forward reference, except it must not be the <id> of an OpDecorationGroup."
        )
      ),
      Rule(
        "OpDecorate",
        "Decoration",
        Predicate.EnumerantParameters(ids = false),
        cite(
          "OpDecorate",
          "This instruction is only valid if the Decoration operand is a decoration that takes no Extra Operands, or takes Extra Operands that are not <id> operands."
        ),
        name = "OpDecorate.Decoration.ExtraOperands"
      ),
      Rule(
        "OpDecorateId",
        "Decoration",
        Predicate.EnumerantParameters(ids = true),
        cite(
          "OpDecorateId",
          "This instruction is only valid if the Decoration operand is a decoration that takes Extra Operands that are <id> operands."
        ),
        name = "OpDecorateId.Decoration.ExtraOperands"
      ),
      Rule(
        "OpDecorateString",
        "Decoration",
        Predicate.EnumerantParameterKinds(Vector("LiteralString"), nonEmpty = true),
        cite(
          "OpDecorateString",
          "Decoration is a decoration that takes at least one Literal operand, and has only Literal string operands."
        ),
        name = "OpDecorateString.Decoration.Parameters"
      ),
      Rule(
        "OpMemberDecorateString",
        "Decoration",
        Predicate.EnumerantParameterKinds(Vector("LiteralString"), nonEmpty = true),
        cite(
          "OpMemberDecorateString",
          "Decoration is a decoration that takes at least one Literal operand, and has only Literal string operands."
        ),
        name = "OpMemberDecorateString.Decoration.Parameters"
      )
    )
  )
}
