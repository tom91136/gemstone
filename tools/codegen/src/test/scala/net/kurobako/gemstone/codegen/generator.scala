package net.kurobako.gemstone.codegen

import java.nio.charset.StandardCharsets.UTF_8
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.GZIPInputStream
import net.kurobako.gemstone.testing.*
import scala.util.Using

private object generator {
  def inDirectory[A](body: Path => A): A = files.temporary(directory => output.onFailure(body(directory)))

  def decorationKind: String =
    """{"kind":"Decoration","category":"ValueEnum","enumerants":[
      |{"enumerant":"Block","value":2},{"enumerant":"BufferBlock","value":3},
      |{"enumerant":"RowMajor","value":4},{"enumerant":"ColMajor","value":5},
      |{"enumerant":"ArrayStride","value":6},{"enumerant":"MatrixStride","value":7},
      |{"enumerant":"Offset","value":35}]}""".stripMargin

  private val ruleEntries: Vector[(String, Vector[SPIRVRules.Rule])] =
    (SPIRVRules.families ++ SPIRVRulesL2CompositeMemory.families ++ SPIRVRulesL5OpenCL.families ++
      SPIRVRulesL4Layout.families)
      .flatMap(_._2)
      .groupBy(_.opcode)
      .toVector
      .sortBy(_._1)

  def storageClasses: Vector[String] =
    ruleEntries.flatMap(_._2).flatMap(rule => GenerateSPIRVISA.storageClasses(rule.predicate)).distinct.sorted

  private def requiredOperands(opcode: String): Int =
    SPIRVForwardReferences.byOpcode.collectFirst {
      case (`opcode`, SPIRVForwardReferences.Allowance.IdAt(index))     => index + 1
      case (`opcode`, SPIRVForwardReferences.Allowance.IdsAfter(index)) => index + 2
    }.getOrElse(0)

  def ruleInstructions(omitted: Set[String] = Set.empty): String =
    ruleEntries.zipWithIndex.filterNot(pair => omitted(pair._1._1)).map { case ((opcode, rules), index) =>
      val named    = rules.map(_.operand).distinct.filterNot(_ == "IdResultType")
      val operands =
        (Vector("""{"kind":"IdResultType"}""", """{"kind":"IdResult"}""") ++
          named.map(name => s"""{"kind":"IdRef","name":"$name"}""") ++
          Vector.fill(math.max(0, requiredOperands(opcode) - named.size - 2))("""{"kind":"IdRef"}""")).mkString(",")
      s"""{"opname":"$opcode","opcode":${index + 20},"class":"Miscellaneous","operands":[$operands]}"""
    }.mkString(",\n")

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
        val operands = rules.filter(_.index >= 0).map(rule => s"""{"kind":"IdRef","name":"${rule.operand}"}""").distinct
        s"""{"opname":"$name","opcode":${index + 1},"operands":[${operands.mkString(",")}]}"""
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
