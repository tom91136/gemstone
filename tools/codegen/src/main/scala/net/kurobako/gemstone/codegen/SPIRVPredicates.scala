package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.TypeAspect
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef

private[codegen] object SPIRVPredicates {
  def all(predicates: Predicate*): Predicate = Predicate.All(predicates.toVector)

  def relates(left: TypeRef, right: TypeRef, aspect: TypeAspect = TypeAspect.ComponentCount): Predicate =
    Predicate.Relates(left, right, aspect, equal = true)

  def typeIs(classes: TypeClass*): Predicate = Predicate.TypeOf(classes.toVector)

  def valueIs(classes: TypeClass*): Predicate = Predicate.ValueOf(classes.toVector)

  def sameAsResult: Predicate = Predicate.Relates(TypeRef.Target, TypeRef.Result, TypeAspect.Type, true)

  def sameCountAsResult: Predicate = Predicate.Relates(TypeRef.Target, TypeRef.Result, TypeAspect.ComponentCount, true)

  def sameWidthAsResult: Predicate = Predicate.Relates(TypeRef.Target, TypeRef.Result, TypeAspect.ComponentWidth, true)

  def sameTypeAs(operand: String): Predicate =
    Predicate.Relates(TypeRef.Target, TypeRef.Operand(operand), TypeAspect.Type, true)

  def sameCountAs(operand: String): Predicate =
    Predicate.Relates(TypeRef.Target, TypeRef.Operand(operand), TypeAspect.ComponentCount, true)

  def sameWidthAs(operand: String): Predicate =
    Predicate.Relates(TypeRef.Target, TypeRef.Operand(operand), TypeAspect.ComponentWidth, true)
}
