package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.collection.*

enum SPIRVType derives CanEqual {
  case Unknown
  case Void
  case Bool
  case Integer(width: Long, signedness: Long)
  case Floating(width: Long, encoding: Option[Long])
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
    case Bool | Integer(_, _) | Floating(_, _) => true
    case _                                     => false
  }

  def isPointer: Boolean = this match {
    case Pointer(_, _) | UntypedPointer(_) => true
    case _                                 => false
  }

  def isStruct: Boolean = this match {
    case Struct(_) => true
    case _         => false
  }

  def isArray: Boolean = this match {
    case Array(_, _) | RuntimeArray(_) => true
    case _                             => false
  }
}

enum TypeClass derives CanEqual {
  case Void
  case Bool
  case Integer
  case Floating
  case FloatingWithoutEncoding
  case Scalar
  case Vector
  case Matrix
  case Pointer
  case TypedPointer
  case UntypedPointer
  case Composite
  case NonPointer
  case Function
  case Image
  case SampledImage
  case Sampler
  case Opaque(opcode: String)
  case OneOf(classes: Vec[TypeClass])
  case VectorOf(component: TypeClass)
  case MatrixOf(column: TypeClass)
  case StructOf(count: Long, member: TypeClass)

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def matches(tpe: SPIRVType, typeOf: Int => SPIRVType, budget: Int): Boolean =
    if (budget <= 0) true
    else
      tpe match {
        case SPIRVType.Opaque(actual) =>
          this match {
            case Opaque(opcode) => opcode == actual
            case Composite      => actual != "OpTypeOpaque"
            case Void           => false
            case _              => true
          }
        case _ =>
          this match {
            case Void                    => tpe == SPIRVType.Void
            case Bool                    => tpe == SPIRVType.Bool
            case Integer                 => tpe match { case SPIRVType.Integer(_, _) => true; case _ => false }
            case Floating                => tpe match { case SPIRVType.Floating(_, _) => true; case _ => false }
            case FloatingWithoutEncoding => tpe match {
                case SPIRVType.Floating(_, None) => true
                case _                           => false
              }
            case Scalar         => tpe.isScalar
            case Vector         => tpe match { case SPIRVType.Vector(_, _) => true; case _ => false }
            case Matrix         => tpe match { case SPIRVType.Matrix(_, _) => true; case _ => false }
            case Pointer        => tpe.isPointer
            case TypedPointer   => tpe match { case SPIRVType.Pointer(_, _) => true; case _ => false }
            case UntypedPointer => tpe match { case SPIRVType.UntypedPointer(_) => true; case _ => false }
            case Composite      =>
              tpe match {
                case SPIRVType.Vector(_, _) | SPIRVType.Matrix(_, _) | SPIRVType.Array(_, _) |
                    SPIRVType.RuntimeArray(_) | SPIRVType.Struct(_) =>
                  true
                case _ => false
              }
            case NonPointer => tpe match {
                case SPIRVType.Pointer(_, _) | SPIRVType.UntypedPointer(_) | SPIRVType.Unknown => false
                case _                                                                         => true
              }
            case Function       => tpe match { case SPIRVType.Function(_, _) => true; case _ => false }
            case Image          => tpe match { case SPIRVType.Image(_, _, _, _, _, _, _) => true; case _ => false }
            case SampledImage   => tpe match { case SPIRVType.SampledImage(_) => true; case _ => false }
            case Sampler        => tpe == SPIRVType.Sampler
            case Opaque(_)      => false
            case OneOf(classes) =>
              var index = 0
              var found = false
              while (index < classes.length && !found) {
                found = classes(index).matches(tpe, typeOf, budget)
                index += 1
              }
              found
            case VectorOf(component) => tpe match {
                case SPIRVType.Vector(element, _) => component.matches(typeOf(element), typeOf, budget - 1)
                case _                            => false
              }
            case MatrixOf(column) => tpe match {
                case SPIRVType.Matrix(element, _) => column.matches(typeOf(element), typeOf, budget - 1)
                case _                            => false
              }
            case StructOf(count, member) => tpe match {
                case SPIRVType.Struct(members) =>
                  var index = 0
                  var held  = members.length.toLong == count
                  while (index < members.length && held) {
                    held = member.matches(typeOf(members(index)), typeOf, budget - 1)
                    index += 1
                  }
                  held
                case _ => false
              }
          }
      }

  def typeDescription: String = this match {
    case Void                    => "void"
    case Bool                    => "boolean"
    case Integer                 => "integer"
    case Floating                => "floating-point"
    case FloatingWithoutEncoding => "floating-point without an encoding"
    case Scalar                  => "scalar"
    case Vector                  => "vector"
    case Matrix                  => "matrix"
    case Pointer                 => "pointer"
    case TypedPointer            => "typed pointer"
    case UntypedPointer          => "untyped pointer"
    case Composite               => "composite"
    case NonPointer              => "non-pointer"
    case Function                => "function"
    case Image                   => "image"
    case SampledImage            => "sampled image"
    case Sampler                 => "sampler"
    case Opaque(opcode)          => s"an $opcode type"
    case OneOf(classes)          => classes.map(_.typeDescription).mkString(" or ")
    case VectorOf(component)     => s"vector of ${component.typeDescription}"
    case MatrixOf(column)        => s"matrix of ${column.typeDescription}"
    case StructOf(count, member) => s"struct of $count ${member.typeDescription}"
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
