package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.collection.*

/** A SPIR-V type, read from the declaration that defines its id. `Unknown` is not a type: either the id is not
  * declared, or its declaration does not declare a type.
  */
enum SPIRVType derives CanEqual {
  case Unknown
  case Void
  case Bool
  case Integer(width: Long, signedness: Long)
  case Floating(width: Long)
  case Vector(component: Int, count: Long)
  case Matrix(column: Int, count: Long)
  case Pointer(storageClass: Long, pointee: Int)
  case UntypedPointer(storageClass: Long)
  case Array(element: Int, length: Int)
  case RuntimeArray(element: Int)
  case Struct(members: Vec[Int])
  case Image(sampledType: Int, dim: Long, depth: Long, arrayed: Long, ms: Long, sampled: Long, format: Long)
  case SampledImage(image: Int)
  case Sampler
  case Function(result: Int, parameters: Vec[Int])
  case Opaque(opcode: String)

  def isScalar: Boolean = this match {
    case Bool | Integer(_, _) | Floating(_) => true
    case _                                  => false
  }

  def isPointer: Boolean = this match {
    case Pointer(_, _) | UntypedPointer(_) => true
    case _                                 => false
  }
}

/** The shapes a type can take, named by a rule rather than by the opcode that declares it. */
enum TypeClass derives CanEqual {
  case Void
  case Bool
  case Integer
  case Floating
  case Scalar
  case Vector
  case Matrix
  case Pointer
  case Function

  def matches(tpe: SPIRVType): Boolean = this match {
    case Void     => tpe == SPIRVType.Void
    case Bool     => tpe == SPIRVType.Bool
    case Integer  => tpe match { case SPIRVType.Integer(_, _) => true; case _ => false }
    case Floating => tpe match { case SPIRVType.Floating(_) => true; case _ => false }
    case Scalar   => tpe.isScalar
    case Vector   => tpe match { case SPIRVType.Vector(_, _) => true; case _ => false }
    case Matrix   => tpe match { case SPIRVType.Matrix(_, _) => true; case _ => false }
    case Pointer  => tpe.isPointer
    case Function => tpe match { case SPIRVType.Function(_, _) => true; case _ => false }
  }

  def typeDescription: String = this match {
    case Void     => "void"
    case Bool     => "boolean"
    case Integer  => "integer"
    case Floating => "floating-point"
    case Scalar   => "scalar"
    case Vector   => "vector"
    case Matrix   => "matrix"
    case Pointer  => "pointer"
    case Function => "function"
  }

  def valueDescription: String = this match {
    case Bool    => "boolean scalar"
    case Integer => "scalar integer"
    case Scalar  => "scalar"
    case Vector  => "vector"
    case Pointer => "pointer"
    case other   => other.typeDescription
  }
}
