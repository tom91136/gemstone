package net.kurobako.gemstone.codegen

import java.nio.charset.StandardCharsets.UTF_8
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.GZIPInputStream
import net.kurobako.gemstone.testing.*
import scala.util.Using

private object generator {
  def inDirectory[A](body: Path => A): A = files.temporary(directory => output.onFailure(body(directory)))

  private def jsonString(value: String): String =
    value.flatMap {
      case '"'   => "\\\""
      case '\\'  => "\\\\"
      case '\n'  => "\\n"
      case '\r'  => "\\r"
      case '\t'  => "\\t"
      case other => other.toString
    }

  def decorationKind: String =
    """{"kind":"Decoration","category":"ValueEnum","enumerants":[
      |{"enumerant":"Block","value":2},{"enumerant":"BufferBlock","value":3},
      |{"enumerant":"RowMajor","value":4},{"enumerant":"ColMajor","value":5},
      |{"enumerant":"ArrayStride","value":6},{"enumerant":"MatrixStride","value":7},
      |{"enumerant":"Offset","value":35},{"enumerant":"OffsetIdEXT","value":5125}]}""".stripMargin

  private val ruleEntries: Vector[(String, Vector[SPIRVRules.Rule])] =
    (SPIRVRules.families ++ SPIRVRulesL2CompositeMemory.families ++ SPIRVRulesL5OpenCL.families ++
      SPIRVRulesL4Layout.families)
      .flatMap(_._2)
      .groupBy(_.opcode)
      .toVector
      .sortBy(_._1)

  def storageClasses: Vector[String] =
    (ruleEntries.flatMap(_._2).map(_.predicate) ++ SPIRVRules.extended.flatMap(_._2).map(_.predicate))
      .flatMap(GenerateSPIRVISA.storageClasses)
      .distinct
      .sorted

  private def requiredOperands(opcode: String): Int =
    SPIRVForwardReferences.byOpcode.collectFirst {
      case (`opcode`, SPIRVForwardReferences.Allowance.IdAt(index))     => index + 1
      case (`opcode`, SPIRVForwardReferences.Allowance.IdsAfter(index)) => index + 2
    }.getOrElse(0)

  def ruleInstructions(
      omitted: Set[String] = Set.empty,
      omittedOperands: Set[String] = Set.empty,
      duplicatedOperands: Set[String] = Set.empty
  ): String =
    ruleEntries.zipWithIndex.filterNot(pair => omitted(pair._1._1)).map { case ((opcode, rules), index) =>
      val selectors = rules.map(_.operand).filterNot(_ == "IdResultType").map { selector =>
        val hash = selector.indexOf('#')
        if (hash < 0) (selector, 0) else (selector.take(hash), selector.drop(hash + 1).toInt)
      }
      val names  = selectors.map(_._1).distinct.filterNot(omittedOperands)
      val counts = selectors.groupBy(_._1).map { case (name, at) =>
        name -> (at.foldLeft(0)((highest, entry) => math.max(highest, entry._2)) + 1)
      }
      val named = names.flatMap(name => Vector.fill(counts(name) + (if (duplicatedOperands(name)) 1 else 0))(name))
      val lastPresent = rules.flatMap(rule => presentOperands(rule.predicate)).maxOption.getOrElse(-1)
      val operands    =
        (Vector("""{"kind":"IdResultType"}""", """{"kind":"IdResult"}""") ++
          named.map(name => s"""{"kind":"IdRef","name":"${jsonString(name)}"}""") ++
          Vector.fill(math.max(0, math.max(requiredOperands(opcode), lastPresent + 1) - named.size - 2))(
            """{"kind":"IdRef"}"""
          )).mkString(",")
      s"""{"opname":"$opcode","opcode":${index + 20},"class":"Miscellaneous","operands":[$operands]}"""
    }.mkString(",\n")

  private def presentOperands(predicate: SPIRVRules.Predicate): Vector[Int] = predicate match {
    case SPIRVRules.Predicate.Present(operand)                => Vector(operand)
    case SPIRVRules.Predicate.All(predicates)                 => predicates.toVector.flatMap(presentOperands)
    case SPIRVRules.Predicate.AnyOf(predicates)               => predicates.toVector.flatMap(presentOperands)
    case SPIRVRules.Predicate.Not(inner)                      => presentOperands(inner)
    case SPIRVRules.Predicate.Implies(condition, consequence) => presentOperands(condition) ++
        presentOperands(consequence)
    case _ => Vector.empty
  }

  def loopControlKind: String =
    """{"kind":"LoopControl","category":"BitEnum","enumerants":[
      |{"enumerant":"Unroll","value":1},{"enumerant":"DontUnroll","value":2},
      |{"enumerant":"PeelCount","value":128},{"enumerant":"PartialCount","value":256}]}""".stripMargin

  def dimensions: String = {
    val values = Vector(
      "1D"          -> 0,
      "2D"          -> 1,
      "3D"          -> 2,
      "Cube"        -> 3,
      "Rect"        -> 4,
      "Buffer"      -> 5,
      "SubpassData" -> 6
    )
    values.map { case (name, value) => s"""{"enumerant":"$name","value":$value}""" }.mkString(",")
  }

  def extendedInstructions(set: String): String = {
    val rows         = SPIRVRules.extended.flatMap(_._2).filter(_.set == set)
    val instructions = rows.groupBy(_.instruction).toVector.sortBy(_._1).zipWithIndex.map {
      case ((name, rules), index) =>
        val byIndex  = rules.filter(_.index >= 0).groupBy(_.index).toVector.sortBy(_._1)
        val last     = byIndex.lastOption.fold(-1)(_._1)
        val operands = (0 to last).map { at =>
          byIndex.find(_._1 == at) match {
            case Some((_, atRules)) => s"""{"kind":"IdRef","name":"${jsonString(atRules.head.operand)}"}"""
            case None               => s"""{"kind":"IdRef","name":"gap$at"}"""
          }
        }
        s"""{"opname":"$name","opcode":${index + 100},"operands":[${operands.mkString(",")}]}"""
    }
    s"""{"instructions":[${instructions.mkString(",")}]}"""
  }

  private lazy val sassRoot = sys.props.get("gemstone.codegen.sassReferences").map(Path.of(_))
    .filter(root => Files.isRegularFile(root.resolve("manifest.json")))
  private lazy val sassBundle = sassRoot.map(GenerateSASSISA.read)

  private def requireSASSReferences()(using munit.Location): Unit =
    munit.Assertions.assume(sassRoot.nonEmpty, "missing recovered SASS descriptions; run sbt codegen")

  /** The bundle `sbt codegen` recovers; tests reading it are skipped until it has run. Parsing every description takes
    * tens of seconds, so suites reading it raise their timeout.
    */
  def sassReferences(using munit.Location): GenerateSASSISA.Bundle = {
    requireSASSReferences()
    sassBundle.get
  }

  def sassTable(digest: String)(using munit.Location): String = {
    requireSASSReferences()
    Using.resource(GZIPInputStream(Files.newInputStream(sassRoot.get.resolve(s"tables/$digest.txt.gz"))))(input =>
      String(input.readAllBytes(), UTF_8)
    )
  }
}
