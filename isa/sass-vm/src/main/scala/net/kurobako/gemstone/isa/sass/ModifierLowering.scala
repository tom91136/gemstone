package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.isa.nvidia.VMIR.*
import net.kurobako.gemstone.isa.sass.Instruction.*
import net.kurobako.gemstone.vm.*

/** Interpret modifier tokens only after the instruction family has validated its ordered form. */
private object ModifierLowering {
  private def unsupported(detail: String): Nothing = throw IllegalArgumentException(detail)

  private val comparisonCodes: Map[Modifier, Comparison] = Map(
    Modifier.EQ  -> Comparison.Equal,
    Modifier.NE  -> Comparison.NotEqual,
    Modifier.LT  -> Comparison.LessThan,
    Modifier.LE  -> Comparison.LessThanOrEqual,
    Modifier.GT  -> Comparison.GreaterThan,
    Modifier.GE  -> Comparison.GreaterThanOrEqual,
    Modifier.EQU -> Comparison.EqualUnordered,
    Modifier.NEU -> Comparison.NotEqualUnordered,
    Modifier.LTU -> Comparison.LessThanUnordered,
    Modifier.LEU -> Comparison.LessThanOrEqualUnordered,
    Modifier.GTU -> Comparison.GreaterThanUnordered,
    Modifier.GEU -> Comparison.GreaterThanOrEqualUnordered
  )

  /** The ordered and unordered relations a floating comparison selects with one modifier. */
  val comparisons: Set[Modifier] = comparisonCodes.keySet

  private val roundingModes: Map[Modifier, ConversionRounding] = Map(
    Modifier.RN -> ConversionRounding.RN,
    Modifier.RZ -> ConversionRounding.RZ,
    Modifier.RM -> ConversionRounding.RM,
    Modifier.RP -> ConversionRounding.RP
  )
  val roundings: Set[Modifier] = roundingModes.keySet

  val floatRelations: Set[Modifier] = comparisons ++ Set(Modifier.NUM, Modifier.NAN)

  /** Legacy encodings name the unsigned relations; the encoding's own signedness field still applies. */
  val unsignedAliases: Map[Modifier, Modifier] =
    Map(Modifier.LO -> Modifier.LT, Modifier.LS -> Modifier.LE, Modifier.HI -> Modifier.GT, Modifier.HS -> Modifier.GE)

  extension (modifiers: Vec[Modifier]) {
    def rounding: ConversionRounding = modifiers.find(roundings).getOrElse(Modifier.RN).conversionRounding
  }

  extension (raw: Modifier) {
    def predicateOperation: PredicateOperation = raw match {
      case Modifier.`AND` => PredicateOperation.And
      case Modifier.`OR`  => PredicateOperation.Or
      case Modifier.`XOR` => PredicateOperation.Xor
      case _              => unsupported(s"unsupported SASS predicate operation $raw")
    }
    def integerOperation(signed: Boolean = false): IntegerOperation = raw match {
      case Modifier.`ADD` | Modifier.`SUM` | Modifier.`ACC` => IntegerOperation.Add
      case Modifier.`AND`                                   => IntegerOperation.BitwiseAnd
      case Modifier.`OR`                                    => IntegerOperation.BitwiseOr
      case Modifier.`XOR`                                   => IntegerOperation.BitwiseXor
      case Modifier.`MIN`                                   => IntegerOperation.Minimum(signed)
      case Modifier.`MAX`                                   => IntegerOperation.Maximum(signed)
      case _                                                => unsupported(s"unsupported SASS integer operation $raw")
    }
    def atomicOperation(signed: Boolean): AtomicOperation = raw match {
      case Modifier.`ADD`  => AtomicOperation.Add
      case Modifier.`EXCH` => AtomicOperation.Exchange
      case Modifier.`AND`  => AtomicOperation.And
      case Modifier.`OR`   => AtomicOperation.Or
      case Modifier.`XOR`  => AtomicOperation.Xor
      case Modifier.`MIN`  => if (signed) AtomicOperation.MinimumSigned else AtomicOperation.MinimumUnsigned
      case Modifier.`MAX`  => if (signed) AtomicOperation.MaximumSigned else AtomicOperation.MaximumUnsigned
      case Modifier.`INC`  => AtomicOperation.IncrementWrap
      case Modifier.`DEC`  => AtomicOperation.DecrementWrap
      case _               => unsupported(s"unsupported SASS atomic operation $raw")
    }

    def comparisonCode: Comparison = raw match {
      case Modifier.`NUM` => Comparison.Ordered
      case Modifier.`NAN` => Comparison.Unordered
      case other          => comparisonCodes.getOrElse(other, unsupported(s"unsupported SASS comparison $other"))
    }
    def integerConversion: NumericFormat = raw match {
      case Modifier.`S8`  => NumericFormat.Signed(8)
      case Modifier.`U8`  => NumericFormat.Unsigned(8)
      case Modifier.`S16` => NumericFormat.Signed(16)
      case Modifier.`U16` => NumericFormat.Unsigned(16)
      case Modifier.`S32` => NumericFormat.Signed(32)
      case Modifier.`U32` => NumericFormat.Unsigned(32)
      case Modifier.`S64` => NumericFormat.Signed(64)
      case Modifier.`U64` => NumericFormat.Unsigned(64)
      case _              => unsupported(s"unsupported SASS integer conversion $raw")
    }
    def conversionRounding: ConversionRounding =
      roundingModes.getOrElse(raw, unsupported(s"unsupported SASS rounding mode $raw"))
  }
}
