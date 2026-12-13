package net.kurobako.gemstone.codegen

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.regex.Matcher
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import org.jsoup.select.NodeTraversor
import org.jsoup.select.NodeVisitor
import scala.collection.mutable
import scala.jdk.CollectionConverters.*

object SPIRVSpecification {
  final case class Span(start: Int, end: Int) {
    def contains(offset: Int): Boolean = start <= offset && offset <= end
    def contains(other: Span): Boolean = start <= other.start && other.end <= end
  }

  final case class Section(heading: String, span: Span)

  final case class DocumentText(text: String, sections: Vector[Section], instructions: Vector[(String, Span)]) {
    def section(name: String): Option[Section] = {
      val wanted = SPIRVSpecification.normalise(name)
      sections.find(candidate => matches(wanted, candidate.heading))
    }

    def instruction(name: String): Option[Span] =
      instructions.collectFirst { case (`name`, span) => span }

    def nearestSection(name: String): Option[String] = {
      val wanted = SPIRVSpecification.normalise(name)
      sections.minByOption(candidate => -overlap(wanted, SPIRVSpecification.normalise(candidate.heading)))
        .map(_.heading)
    }
  }

  def read(path: Path): DocumentText = {
    val name = path.getFileName.toString
    if (name.endsWith(".html")) html(path)
    else if (name.endsWith(".asciidoc")) asciiDoc(path)
    else throw IllegalArgumentException(s"unsupported specification document: $path")
  }

  def normalise(value: String): String = {
    val collapsed = Text.normaliseWhitespace(value.replace('\u00a0', ' '))
    SpaceBeforePunctuation.replaceAllIn(collapsed, "$1")
  }

  def verify(
      rules: Vector[(String, SPIRVRules.Citation)],
      documents: Map[SPIRVRules.Document, DocumentText]
  ): Vector[String] =
    rules.flatMap { (id, citation) =>
      citation match {
        case SPIRVRules.Citation.Reference(_)                             => None
        case SPIRVRules.Citation.Quoted(document, section, opcode, quote) =>
          documents.get(document) match {
            case None       => Some(s"$id: ${document.title}: the document is not pinned")
            case Some(text) => verifyOne(id, document, text, section, opcode, quote)
          }
        case SPIRVRules.Citation.WithException(base, exception) =>
          verify(Vector(id -> base, id -> exception), documents).headOption
      }
    }

  private def verifyOne(
      id: String,
      document: SPIRVRules.Document,
      text: DocumentText,
      section: String,
      instruction: String,
      quote: String
  ): Option[String] = {
    val where   = s"$id: ${document.title}${if (section.isEmpty) "" else s", section $section"}"
    val located = (if (section.isEmpty) Right(Span(0, text.text.length))
                   else
                     text.section(section).toRight(
                       s"$where: the section does not exist" +
                         text.nearestSection(section).fold("")(nearest => s"; nearest section: $nearest")
                     ).map(_.span)).flatMap { span =>
      if (instruction.isEmpty) Right(span)
      else
        text.instruction(instruction) match {
          case Some(instructionSpan) if span.contains(instructionSpan) => Right(instructionSpan)
          case Some(_) => Left(s"$where: $instruction is not in the section")
          case None    => Left(s"$where: $instruction does not exist")
        }
    }
    located match {
      case Left(error) => Some(error)
      case Right(span) =>
        val wanted = normalise(quote)
        if (text.text.substring(span.start, span.end).contains(wanted)) None
        else
          Some(
            s"$where${if (instruction.isEmpty) "" else s", $instruction"}: the quote is not in the text: \"$quote\" " +
              s"nearest: \"${nearest(text.text.substring(span.start, span.end), wanted)}\""
          )
    }
  }

  private def nearest(text: String, quote: String): String = {
    val words      = text.split(' ').filter(_.nonEmpty).toVector
    val quoteWords = quote.split(' ').filter(_.nonEmpty)
    val target     = quoteWords.length
    if (words.isEmpty || quoteWords.isEmpty) text.take(200)
    else if (words.length <= target) text.take(300)
    else {
      val wanted = mutable.HashMap.empty[String, Int]
      quoteWords.foreach(word => wanted.update(word, wanted.getOrElse(word, 0) + 1))
      def score(window: Vector[String]): Int = {
        val seen = mutable.HashMap.empty[String, Int]
        window.foreach(word => seen.update(word, seen.getOrElse(word, 0) + 1))
        wanted.toVector.map((word, count) => math.min(count, seen.getOrElse(word, 0))).sum
      }
      val best = words.sliding(target).map(score).zipWithIndex.maxByOption(_._1).fold(0)(_._2)
      words.slice(math.max(0, best - 2), math.min(words.length, best + target + 2)).mkString(" ").take(300)
    }
  }

  private def overlap(left: String, right: String): Int = {
    val rightWords = right.split(' ').toSet
    left.split(' ').count(rightWords)
  }

  private def matches(cited: String, heading: String): Boolean = {
    val canonical = canonicalHeading(heading)
    val title     = canonical.dropWhile(character => character.isDigit || character == '.' || character == ' ')
    canonical == cited || canonical.startsWith(cited + " ") || title == cited
  }

  private def canonicalHeading(heading: String): String = {
    val normalised = normalise(heading)
    val prefix     = normalised.takeWhile(character => character.isDigit || character == '.')
    if (prefix.isEmpty) normalised
    else {
      val rest = normalised.drop(prefix.length).stripPrefix(".").trim
      prefix.stripSuffix(".") + (if (rest.isEmpty) "" else s" $rest")
    }
  }

  private def html(path: Path): DocumentText = {
    val parsed   = Jsoup.parse(path.toFile, StandardCharsets.UTF_8.name())
    val raw      = new StringBuilder
    val marks    = mutable.ArrayBuffer.empty[(Int, String)]
    val anchored = parsed.select("a[id]").asScala.exists(_.id().startsWith("Op"))
    val named    = mutable.HashSet.empty[Element]
    NodeTraversor.traverse(
      new NodeVisitor {
        override def head(node: Node, depth: Int): Unit =
          node match {
            case element: Element =>
              val id  = element.id()
              val tag = element.normalName()
              if (id.nonEmpty) {
                if (tag == "a" && id.startsWith("Op")) marks += raw.length -> s"A:$id"
                else if (tag.matches("h[1-6]")) marks += raw.length -> s"H${tag.charAt(1)}:${element.text()}"
              }
              if (tag == "strong" && !anchored) {
                element.parents().asScala.find(_.normalName() == "table").foreach { table =>
                  if (named.add(table)) marks += raw.length -> s"A:${element.text()}"
                }
              }
              raw.append(' ')
            case text: TextNode => raw.append(text.getWholeText)
            case _              =>
          }

        override def tail(node: Node, depth: Int): Unit = raw.append(' ')
      },
      parsed.body()
    )
    assemble(marked(raw.toString, marks.toVector))
  }

  private val Anchor = raw"\[\[([^\]]+)\]\]".r

  private def asciiDoc(path: Path): DocumentText = {
    val lines                          = Files.readAllLines(path, StandardCharsets.UTF_8).asScala.toVector
    val raw                            = new StringBuilder
    val marks                          = mutable.ArrayBuffer.empty[(Int, String)]
    def appendLine(line: String): Unit = {
      val anchors = Anchor.findAllMatchIn(line).toVector
      anchors.zipWithIndex.foreach { (found, index) =>
        raw.append(clean(line.substring(anchors.lift(index - 1).fold(0)(_.end), found.start)))
        if (found.group(1).startsWith("Op")) marks += raw.length -> s"A:${found.group(1)}"
      }
      val _ = raw.append(clean(line.substring(anchors.lastOption.fold(0)(_.end)))).append('\n')
    }
    def consume(remaining: Vector[String]): Unit = remaining match {
      case line +: underlined +: rest =>
        underline(underlined) match {
          case Some(level) if line.trim.nonEmpty =>
            marks += raw.length -> s"H$level:${line.trim}"
            val _ = raw.append(clean(line)).append('\n')
            consume(rest)
          case _ =>
            appendLine(line)
            consume(underlined +: rest)
        }
      case line +: rest =>
        appendLine(line)
        consume(rest)
      case _ =>
    }
    consume(lines)
    assemble(marked(raw.toString, marks.toVector))
  }

  private def underline(line: String): Option[Int] = {
    val trimmed = line.trim
    if (trimmed.length < 3) None
    else
      trimmed.head match {
        case '=' if trimmed.forall(_ == '=') => Some(1)
        case '-' if trimmed.forall(_ == '-') => Some(2)
        case '~' if trimmed.forall(_ == '~') => Some(3)
        case '^' if trimmed.forall(_ == '^') => Some(4)
        case _                               => None
      }
  }

  private val CrossReference = "<<([^>,]+),([^>]*)>>".r
  private val AnchorOnly     = "<<([^>]+)>>".r
  private val Strong         = raw"\*([^*\n]+)\*".r
  private val Emphasis       = raw"'([^'\n]+)'".r
  private val Monospace      = raw"`([^`\n]+)`".r
  private val Underline      = raw"(?<![A-Za-z0-9])_([^_\n]+)_(?![A-Za-z0-9])".r
  private val TableCell      = raw"(^|\s)\d*\+?\|".r
  private val Continuation   = raw"\s\+\s*$$".r

  private def clean(line: String): String = {
    val trimmed = line.trim
    if (
      trimmed.isEmpty || trimmed.startsWith("//") || trimmed.startsWith("|===") ||
      (trimmed.startsWith("[") && trimmed.endsWith("]"))
    ) ""
    else {
      val crossReferenced = CrossReference.replaceAllIn(
        line,
        found => Matcher.quoteReplacement(Option(found.group(2)).getOrElse(found.group(1)))
      )
      val anchored = AnchorOnly.replaceAllIn(crossReferenced, found => Matcher.quoteReplacement(found.group(1)))
      val markup   = Vector(Strong, Emphasis, Monospace, Underline)
        .foldLeft(anchored)((value, pattern) => pattern.replaceAllIn(value, "$1"))
      Continuation.replaceAllIn(TableCell.replaceAllIn(markup, " "), "")
    }
  }

  private def marked(raw: String, marks: Vector[(Int, String)]): String = {
    val result = new StringBuilder
    val starts = marks.map(_._1) :+ raw.length
    result.append(raw.slice(0, marks.headOption.fold(raw.length)(_._1)))
    marks.zip(starts.tail).foreach { case ((offset, mark), next) =>
      val _ = result.append('\u0001').append(mark.replace('\u0001', ' ').replace('\u0002', ' ')).append('\u0002')
      result.append(raw.slice(offset, next))
    }
    result.toString
  }

  private val Marker = raw"\u0001([^\u0002]+)\u0002".r

  private def assemble(markedText: String): DocumentText = {
    val normalised = normalise(markedText)
    val text       = new StringBuilder
    val placed     = mutable.ArrayBuffer.empty[(Int, String)]
    val matches    = Marker.findAllMatchIn(normalised).toVector
    text.append(normalised.slice(0, matches.headOption.fold(normalised.length)(_.start)))
    matches.zipWithIndex.foreach { (found, index) =>
      placed += text.length -> found.group(1)
      text.append(normalised.slice(found.end, matches.lift(index + 1).fold(normalised.length)(_.start)))
    }
    val content  = text.toString
    val headings = placed.toVector.collect {
      case (offset, mark) if mark.startsWith("H") =>
        (offset, mark.charAt(1) - '0', mark.drop(3))
    }
    val sections = headings.zipWithIndex.map { case ((offset, level, heading), index) =>
      val end = headings.drop(index + 1).find(_._2 <= level).map(_._1).getOrElse(content.length)
      Section(heading, Span(offset, end))
    }
    val anchors = placed.toVector.collect {
      case (offset, mark) if mark.startsWith("A:") =>
        (offset, mark.drop(2))
    }
    val instructions = anchors.zipWithIndex.map { case ((offset, name), index) =>
      val end        = anchors.drop(index + 1).headOption.map(_._1).getOrElse(content.length)
      val sectionEnd = sections.filter(_.span.contains(offset)).minByOption(_.span.end).fold(end)(_.span.end)
      name -> Span(offset, math.min(end, sectionEnd))
    }
    DocumentText(content, sections, instructions)
  }

  private val SpaceBeforePunctuation = raw"\s+([.,;:!?)\]])".r
}
