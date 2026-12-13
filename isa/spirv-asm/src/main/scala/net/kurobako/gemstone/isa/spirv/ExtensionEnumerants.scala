package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*

/** Enumerants that extension specifications define outside the core grammar and that their producers emit: the
  * component flags SPV_INTEL_joint_matrix adds to the cooperative matrix operands, which Intel's compilers set for
  * bfloat16 and TF32 matrices, and the global-variable decorations of the retired SPV_INTEL_global_variable_decorations
  * extension, which DPC++ still emits.
  */
object ExtensionEnumerants {
  private def flag(name: NonEmpty[String], value: Long): OperandEnumerant =
    OperandEnumerant(name, value, Vec.empty, Vec.empty)

  private def extensionEnumerant(name: NonEmpty[String], value: Long, parameters: Vec[OperandKind] = Vec.empty)
      : OperandEnumerant =
    OperandEnumerant(
      name,
      value,
      parameters,
      Vec.empty,
      version = "None",
      extensions = Vec("SPV_INTEL_global_variable_decorations")
    )

  val legacyHostAccess: OperandEnumerant =
    extensionEnumerant("HostAccessINTEL", 6147, Vec(OperandKind.HostAccessQualifier, OperandKind.LiteralString))

  private val GlobalVariableDecorations: Vec[OperandEnumerant] = Vec(
    extensionEnumerant("GlobalVariableDecorationsINTEL", 6146),
    legacyHostAccess,
    extensionEnumerant("InitModeINTEL", 6148, Vec(OperandKind.InitializationModeQualifier)),
    extensionEnumerant("ImplementInCSRINTEL", 6149, Vec(OperandKind.LiteralInteger))
  )

  private val extensions: Map[OperandKind, Vec[OperandEnumerant]] = Map(
    OperandKind.Capability -> Vec(GlobalVariableDecorations(0)),
    OperandKind.Decoration ->
      Vec(GlobalVariableDecorations(1), GlobalVariableDecorations(2), GlobalVariableDecorations(3)),
    OperandKind.CooperativeMatrixOperands -> Vec(
      flag("MatrixAAndBTF32ComponentsINTEL", 0x20L),
      flag("MatrixAAndBBFloat16ComponentsINTEL", 0x40L),
      flag("MatrixCBFloat16ComponentsINTEL", 0x80L),
      flag("MatrixResultBFloat16ComponentsINTEL", 0x100L)
    )
  )

  /** The grammar's enumerants of `info`, then the extensions'. */
  def of(info: OperandKindInfo): Vec[OperandEnumerant] = info.enumerants ++ extensions.getOrElse(info.kind, Vec.empty)

  def find(info: OperandKindInfo, value: Long): Option[OperandEnumerant] =
    info.enumerants.find(_.value == value)
      .orElse(extensions.getOrElse(info.kind, Vec.empty[OperandEnumerant]).find(_.value == value))

  def selected(info: OperandKindInfo, value: Long): Vec[OperandEnumerant] = of(info).filter(enumerant =>
    if (info.kind.category == OperandKind.Category.ValueEnum || enumerant.value == 0) enumerant.value == value
    else (value & enumerant.value) == enumerant.value
  )
}
