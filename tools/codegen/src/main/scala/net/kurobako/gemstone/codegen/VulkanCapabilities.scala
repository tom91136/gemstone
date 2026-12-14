package net.kurobako.gemstone.codegen

import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element
import org.w3c.dom.Node
import org.xml.sax.InputSource
import scala.annotation.tailrec
import scala.collection.mutable

object VulkanCapabilities {
  case class Property(struct: String, member: String, value: String)

  case class Enable(
      requires: Vector[String] = Vector.empty,
      feature: Option[(String, String)] = None,
      property: Option[Property] = None
  )

  case class Entry(name: String, enables: Vector[Enable])

  case class Member(name: String, kind: String, array: Option[String])

  case class Limit(fact: String, member: String, index: Option[Int])

  case class Registry(
      capabilities: Vector[Entry],
      extensions: Vector[Entry],
      structs: Map[String, Vector[Member]],
      structureTypes: Map[String, String],
      enums: Map[String, Long]
  ) {
    def enables: Vector[Enable] = (capabilities ++ extensions).flatMap(_.enables)

    def membersOf(struct: String): Vector[Member] = structs.getOrElse(struct, Vector.empty)

    def arrayLength(member: Member): Option[Int] = member.array.map { size =>
      size.toIntOption.getOrElse(
        enums.getOrElse(size, throw IllegalArgumentException(s"the Vulkan registry has no enum $size")).toInt
      )
    }

    private val integerKinds = Set(
      "uint8_t",
      "uint16_t",
      "uint32_t",
      "uint64_t",
      "int8_t",
      "int16_t",
      "int32_t",
      "int64_t",
      "size_t",
      "VkBool32",
      "VkDeviceSize",
      "VkDeviceAddress",
      "VkFlags"
    )

    def integerMembers(struct: String): Vector[Member] =
      membersOf(struct).filter(member =>
        member.name != "sType" && member.name != "pNext" &&
          (integerKinds.contains(member.kind) || member.kind.endsWith("Flags"))
      )

    def featureMembers: Vector[(String, String)] = {
      val seen = mutable.LinkedHashMap.empty[String, String]
      enables.flatMap(_.feature).foreach((struct, member) => seen.getOrElseUpdate(member, struct))
      seen.toVector
    }

    def propertyStructs: Vector[String] = enables.flatMap(_.property).map(_.struct).distinct

    def featureStructs: Vector[String] = featureMembers.map(_._2).filter(_ != "VkPhysicalDeviceFeatures").distinct
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.asInstanceOf"))
  def parse(xml: String): Registry = {
    val root = document(xml)

    @SuppressWarnings(Array(
      "scalafix:DisableSyntax.var",
      "scalafix:DisableSyntax.null",
      "scalafix:DisableSyntax.asInstanceOf"
    ))
    def children(parent: Element, tag: String): Vector[Element] = {
      val builder = Vector.newBuilder[Element]
      var node    = parent.getFirstChild
      while (node != null) {
        if (node.getNodeType == Node.ELEMENT_NODE && node.getNodeName == tag)
          builder += node.asInstanceOf[Element]
        node = node.getNextSibling
      }
      builder.result()
    }

    def entries(parent: Element, tag: String): Vector[Entry] =
      children(parent, tag).map { entry =>
        Entry(
          entry.getAttribute("name"),
          children(entry, "enable").map { enable =>
            def attribute(name: String): Option[String] = Option(enable.getAttribute(name)).filter(_.nonEmpty)
            val requires                                =
              attribute("requires").map(_.split(',').map(_.trim).filter(_.nonEmpty).toVector).getOrElse(Vector.empty) ++
                attribute("version").toVector ++ attribute("extension").toVector
            Enable(
              requires,
              for {
                struct  <- attribute("struct")
                feature <- attribute("feature")
              } yield struct -> feature,
              for {
                property <- attribute("property")
                member   <- attribute("member")
                value    <- attribute("value")
              } yield Property(property, member, value)
            )
          }
        )
      }

    val capabilities = root.getElementsByTagName("spirvcapabilities")
    val extensions   = root.getElementsByTagName("spirvextensions")
    require(capabilities.getLength == 1, "the Vulkan registry has no SPIR-V capabilities table")
    require(extensions.getLength == 1, "the Vulkan registry has no SPIR-V extensions table")

    val structureTypes = mutable.LinkedHashMap.empty[String, String]
    val structs        = mutable.LinkedHashMap.empty[String, Vector[Member]]
    val provisional    = mutable.HashSet.empty[String]
    val extensionKinds = root.getElementsByTagName("extension")
    (0 until extensionKinds.getLength).foreach { position =>
      val extension = extensionKinds.item(position).asInstanceOf[Element]
      if (extension.getAttribute("provisional") == "true")
        children(extension, "require").foreach(require =>
          children(require, "type").foreach(kind => provisional += kind.getAttribute("name"))
        )
    }
    val types = root.getElementsByTagName("type")
    (0 until types.getLength).foreach { position =>
      val element = types.item(position).asInstanceOf[Element]
      val name    = element.getAttribute("name")
      if (element.getAttribute("category") == "struct" && !provisional.contains(name)) {
        val members = children(element, "member").flatMap { member =>
          val memberName  = children(member, "name").headOption.map(_.getTextContent.trim)
          val kind        = children(member, "type").headOption.map(_.getTextContent.trim)
          val nameElement = children(member, "name").headOption
          val tail        = nameElement.map { name =>
            val builder                         = StringBuilder()
            @tailrec def walk(node: Node): Unit = Option(node) match {
              case Some(current) =>
                current.getNodeType match {
                  case Node.TEXT_NODE                                     => builder.append(current.getTextContent)
                  case Node.ELEMENT_NODE if current.getNodeName == "enum" => builder.append(current.getTextContent)
                  case _                                                  =>
                }
                walk(current.getNextSibling)
              case None => ()
            }
            walk(name.getNextSibling)
            builder.toString
          }.getOrElse("")
          val array = "\\[([A-Za-z0-9_]+)\\]".r.findFirstMatchIn(tail).map(_.group(1))
          for {
            field <- memberName
            value <- kind
          } yield Member(field, value, array)
        }
        structs.update(name, members)
        val values = children(element, "member")
          .collectFirst {
            case member
                if children(member, "name").headOption.map(_.getTextContent.trim).contains("sType") &&
                  member.getAttribute("values").nonEmpty =>
              member.getAttribute("values")
          }
        values.foreach(structureTypes.getOrElseUpdate(name, _))
      }
    }

    val capabilityEntries = entries(capabilities.item(0).asInstanceOf[Element], "spirvcapability")
    val extensionEntries  = entries(extensions.item(0).asInstanceOf[Element], "spirvextension")
    val arrayNames        = structs.values.flatten.flatMap(_.array).filterNot(_.forall(_.isDigit)).toSet
    val neededEnums       = (capabilityEntries ++ extensionEntries).flatMap(
      _.enables
    ).flatMap(_.property).map(_.value).toSet ++ arrayNames

    Registry(
      capabilityEntries,
      extensionEntries,
      structs.toMap,
      structureTypes.toMap,
      enums(root, neededEnums)
    )
  }

  private def document(xml: String): Element = {
    val factory = DocumentBuilderFactory.newInstance()
    factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
    try factory.newDocumentBuilder().parse(InputSource(StringReader(xml))).getDocumentElement
    catch {
      case error: Exception => throw IllegalArgumentException(s"cannot parse the Vulkan registry: ${error.getMessage}")
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.asInstanceOf"))
  private def enums(root: Element, needed: Set[String]): Map[String, Long] = {
    val declared = mutable.LinkedHashMap.empty[String, String]
    val elements = root.getElementsByTagName("enum")
    (0 until elements.getLength).foreach { position =>
      val element = elements.item(position).asInstanceOf[Element]
      val name    = element.getAttribute("name")
      if (name.nonEmpty) {
        if (element.getAttribute("value").nonEmpty) declared.getOrElseUpdate(name, element.getAttribute("value"))
        else if (element.getAttribute("bitpos").nonEmpty)
          declared.getOrElseUpdate(name, s"1 << ${element.getAttribute("bitpos")}")
        else if (element.getAttribute("alias").nonEmpty) declared.getOrElseUpdate(name, element.getAttribute("alias"))
      }
    }
    @tailrec
    def resolve(name: String, seen: Set[String]): Long = {
      require(!seen.contains(name), s"the Vulkan registry enum $name is cyclic")
      val raw = declared.getOrElse(name, throw IllegalArgumentException(s"the Vulkan registry has no enum $name"))
      if (raw.startsWith("1 << ")) 1L << raw.stripPrefix("1 << ").toInt
      else if (raw.headOption.exists(_.isDigit) && raw.forall(c => c.isDigit || "xXabcdefABCDEF".contains(c)))
        if (raw.startsWith("0x") || raw.startsWith("0X"))
          raw.drop(2).foldLeft(0L)((value, digit) => value * 16L + Character.digit(digit, 16))
        else raw.toLong
      else resolve(raw, seen + name)
    }
    needed.map(name => name -> resolve(name, Set.empty)).toMap
  }

  private def versionCode(name: String): Int = {
    val pattern = "VK_VERSION_([0-9]+)_([0-9]+)".r
    name match {
      case pattern(major, minor) => (major.toInt << 22) | (minor.toInt << 12)
      case _                     => throw IllegalArgumentException(s"unknown Vulkan version $name")
    }
  }

  private val RegistryVersions: Vector[String] =
    Vector("VK_VERSION_1_0", "VK_VERSION_1_1", "VK_VERSION_1_2", "VK_VERSION_1_3", "VK_VERSION_1_4")

  def renderScala(registry: Registry, capabilityValues: Map[String, Int]): String = {
    def enable(value: Enable): String = {
      val requires = value.requires match {
        case Vector() => "Vec.empty"
        case values   => s"Vec(${values.map(Emission.literal).mkString(", ")})"
      }
      val property = value.property.toVector.flatMap { property =>
        val resolved = registry.enums.getOrElse(
          property.value,
          throw IllegalArgumentException(s"the Vulkan registry has no value ${property.value}")
        )
        Vector(s"property = ${Emission.literal(property.member)}", s"propertyValue = ${resolved}L")
      }
      val arguments = Vector(s"requires = $requires") ++
        value.feature.toVector.map((_, feature) => s"feature = ${Emission.literal(feature)}") ++
        property
      s"Enable(${arguments.mkString(", ")})"
    }

    def rows(values: Vector[String], name: String, kind: String): String = {
      val groups = values.grouped(16).toVector
      val defs   = groups.zipWithIndex.map { (group, index) =>
        s"  private def $name$index: $kind =\n    Map(\n${group.mkString(",\n")}\n    )"
      }.mkString("\n\n")
      s"$defs\n\n  private val $name: $kind =\n    ${groups.indices.map(index => s"$name$index").mkString(" ++ ")}"
    }

    def entries(values: Vector[Entry], key: Entry => Option[String]): Vector[String] =
      values.sortBy(_.name).flatMap { entry =>
        key(entry).map(value => s"    $value -> Vec(${entry.enables.map(enable).mkString(", ")})")
      }

    def capabilityValue(entry: Entry): Option[String] = capabilityValues.get(entry.name).map(_.toString)

    val nameRows = capabilityValues.toVector.sortBy(_._1).distinctBy(_._2).sortBy(_._2)
      .map((name, value) => s"    $value -> ${Emission.literal(name)}")
    val capabilityRows = entries(registry.capabilities, capabilityValue)
    val extensionRows  = entries(registry.extensions, entry => Some(Emission.literal(entry.name)))

    GeneratedHeader.scala("from the pinned Khronos Vulkan registry") +
      s"""|package net.kurobako.gemstone.isa.spirv
          |
          |import javax.annotation.processing.Generated
          |
          |import net.kurobako.gemstone.collection.*
          |
          |@Generated(Array("sbt codegen"))
          |object VulkanCapabilityTable {
          |  case class Enable(
          |      requires: Vec[String] = Vec.empty,
          |      feature: String = "",
          |      property: String = "",
          |      propertyValue: Long = 0L
          |  )
          |
          |  val versions: Map[String, Int] = Map(
          |${RegistryVersions.map(version => s"    ${Emission.literal(version)} -> ${versionCode(version)}").mkString(
           ",\n"
         )}
          |  )
          |
          |  def capability(value: Int): Option[Vec[Enable]] = capabilities.get(value)
          |
          |  def extension(name: String): Option[Vec[Enable]] = extensions.get(name)
          |
          |${rows(nameRows, "capabilityNameValues", "Map[Int, String]")}
          |
          |  val capabilityNames: Map[Int, String] = capabilityNameValues
          |
          |${rows(capabilityRows, "capabilityValues", "Map[Int, Vec[Enable]]")}
          |
          |${rows(extensionRows, "extensionValues", "Map[String, Vec[Enable]]")}
          |
          |  private val capabilities: Map[Int, Vec[Enable]] = capabilityValues
          |
          |  private val extensions: Map[String, Vec[Enable]] = extensionValues
          |}
          |""".stripMargin
  }

  def renderNative(registry: Registry): String = {
    val featureStructs  = registry.featureStructs.filter(registry.structureTypes.contains)
    val propertyStructs = registry.propertyStructs.filter(registry.structureTypes.contains)

    def sType(struct: String): String =
      registry.structureTypes.getOrElse(
        struct,
        throw IllegalArgumentException(s"the Vulkan registry has no sType for $struct")
      )

    def fields(structs: Vector[String]): String =
      structs.zipWithIndex.map((struct, index) => s"  $struct s$index{};").mkString("\n")

    def chain(structs: Vector[String]): String =
      structs.zipWithIndex.map { (struct, index) =>
        val next = if (index + 1 < structs.length) s"&s${index + 1}" else "nullptr"
        s"    s$index.sType = ${sType(struct)};\n    s$index.pNext = $next;"
      }.mkString("\n")

    def accesses(member: Member): Vector[String] = registry.arrayLength(member) match {
      case Some(count) => (0 until count).toVector.map(index => s"${member.name}[$index]")
      case None        => Vector(member.name)
    }

    val featureLines =
      registry.integerMembers("VkPhysicalDeviceFeatures").flatMap(member =>
        accesses(member).map(name => s"  if (chain.core.$name) facts.emplace_back(${Emission.literal(name)});")
      ) ++
        featureStructs.zipWithIndex.flatMap { (struct, index) =>
          registry.integerMembers(struct).flatMap(member =>
            accesses(member).map(name => s"  if (chain.s$index.$name) facts.emplace_back(${Emission.literal(name)});")
          )
        }

    val propertyLines = propertyStructs.zipWithIndex.flatMap { (struct, index) =>
      registry.integerMembers(struct).flatMap(member =>
        accesses(member).map(name => s"    {${Emission.literal(name)}, static_cast<uint64_t>(chain.s$index.$name)},")
      )
    }
    val limitLines = registry.integerMembers("VkPhysicalDeviceLimits").flatMap { member =>
      accesses(member).map(name => s"    {${Emission.literal(name)}, static_cast<uint64_t>(limits.$name)},")
    }

    val featureHead  = if (featureStructs.isEmpty) "nullptr" else "reinterpret_cast<VkBaseOutStructure *>(&s0)"
    val propertyHead = if (propertyStructs.isEmpty) "nullptr" else "reinterpret_cast<VkBaseOutStructure *>(&s0)"

    GeneratedHeader.cpp("from the pinned Khronos Vulkan registry") +
      s"""|#pragma once
          |
          |#include <cstdint>
          |#include <string>
          |#include <utility>
          |#include <vector>
          |
          |#include <vulkan/vulkan.h>
          |
          |namespace gemstone::vulkan::device_facts {
          |
          |struct FeatureChain {
          |  VkPhysicalDeviceFeatures core{};
          |${fields(featureStructs)}
          |  FeatureChain() {
          |${chain(featureStructs)}
          |  }
          |  VkBaseOutStructure *head() { return $featureHead; }
          |};
          |
          |inline std::vector<std::string> featureFacts(const FeatureChain &chain) {
          |  std::vector<std::string> facts;
          |${featureLines.mkString("\n")}
          |  return facts;
          |}
          |
          |struct PropertyChain {
          |${fields(propertyStructs)}
          |  PropertyChain() {
          |${chain(propertyStructs)}
          |  }
          |  VkBaseOutStructure *head() { return $propertyHead; }
          |};
          |
          |inline std::vector<std::pair<const char *, uint64_t>> propertyFacts(const PropertyChain &chain) {
          |  return {
          |${propertyLines.mkString("\n")}
          |  };
          |}
          |
          |inline std::vector<std::pair<const char *, uint64_t>> limitFacts(const VkPhysicalDeviceLimits &limits) {
          |  return {
          |${limitLines.mkString("\n")}
          |  };
          |}
          |
          |} // namespace gemstone::vulkan::device_facts
          |""".stripMargin
  }
}
