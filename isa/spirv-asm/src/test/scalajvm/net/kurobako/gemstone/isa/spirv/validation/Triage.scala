package net.kurobako.gemstone.isa.spirv.validation

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.isa.spirv.validation.Differential.Row
import net.kurobako.gemstone.isa.spirv.validation.Differential.Verdict

object Triage {

  val Columns: Vec[String] = Vec(
    "id",
    "source",
    "module",
    "mutation",
    "environment",
    "target",
    "gemstone",
    "spirvVal",
    "verdict",
    "gemstoneDetail",
    "spirvValDetail",
    "reduced"
  )

  private val MaxDetail = 400

  private def cell(value: String): String =
    value.map(character => if (character == '\t' || character == '\n' || character == '\r') ' ' else character)
      .mkString
      .trim

  def detail(value: String): String = {
    val clean = Differential.normalise(cell(value))
    if (clean.length <= MaxDetail) clean else clean.take(MaxDetail - 3) + "..."
  }

  def line(row: Row): String = Vector(
    row.id,
    row.source,
    row.module,
    row.mutation,
    row.environment,
    row.target,
    row.gemstone,
    row.spirvVal,
    row.verdict.label,
    detail(row.gemstoneDetail),
    detail(row.spirvValDetail),
    row.reduced
  ).map(cell).mkString("\t")

  def parse(text: String): Option[Row] =
    text.split("\t", -1).toVector match {
      case fields if fields.length >= Columns.length =>
        val values = fields.padTo(Columns.length, "")
        Verdict.parse(values(8)).map(verdict =>
          Row(
            id = values(0),
            source = values(1),
            module = values(2),
            mutation = values(3),
            environment = values(4),
            target = values(5),
            gemstone = values(6),
            spirvVal = values(7),
            verdict = verdict,
            gemstoneDetail = values(9),
            spirvValDetail = values(10),
            reduced = values(11)
          )
        )
      case _ => None
    }

  def render(metadata: Vec[String], rows: Vec[Row]): String =
    (metadata.map(entry => s"# $entry") ++
      Vec(Columns.mkString("\t")) ++
      rows.map(line)).mkString("", "\n", "\n")

  def rows(text: String): Either[String, Vec[Row]] = {
    val header = Columns.mkString("\t")
    text
      .split("\n")
      .iterator
      .map(_.stripSuffix("\r"))
      .filter(line => line.nonEmpty && !line.startsWith("#") && line != header)
      .foldLeft[Either[String, Vector[Row]]](Right(Vector.empty)) {
        case (Left(error), _)   => Left(error)
        case (Right(acc), line) =>
          parse(line).toRight(s"malformed triage row: $line").map(acc :+ _)
      }
      .map(rows => Vec.from(rows))
  }
}
