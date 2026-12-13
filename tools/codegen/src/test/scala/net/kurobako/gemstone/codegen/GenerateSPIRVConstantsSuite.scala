package net.kurobako.gemstone.codegen

import java.nio.file.Files
import net.kurobako.gemstone.testing.*

class GenerateSPIRVConstantsSuite extends Suite {
  test("grammar constants preserve wire bits and regenerate both languages deterministically") {
    generator.inDirectory { root =>
      val grammar        = root.resolve("grammar.json")
      val storageClasses = generator.storageClasses.zipWithIndex
        .map { case (name, index) => s"""{"enumerant":"$name","value":${index + 1}}""" }
        .mkString(",")
      val _ = Files.writeString(
        grammar,
        s"""{
        "magic_number": "0x07230203", "major_version": 1, "minor_version": 6, "revision": 1,
        "instructions": [{"opname":"OpNop", "opcode":0, "class":"Miscellaneous"},
          ${generator.ruleInstructions()}],
        "operand_kinds": [
          {"kind":"IdResult", "category":"Id"},
          {"kind":"IdRef", "category":"Id"},
          {"kind":"IdScope", "category":"Id"},
          {"kind":"IdMemorySemantics", "category":"Id"},
          {"kind":"BuiltIn", "category":"ValueEnum", "enumerants":[{"enumerant":"Position","value":0}]},
          {"kind":"Dim", "category":"ValueEnum", "enumerants":[${generator.dimensions}]},
          {"kind":"StorageClass", "category":"ValueEnum", "enumerants":[$storageClasses]},
          {"kind":"ImageOperands", "category":"BitEnum", "enumerants":[{"enumerant":"HighBit","value":"0x80000000"}]},
          ${generator.loopControlKind},
          ${generator.decorationKind}
        ]
      }"""
      )
      Files.writeString(
        root.resolve("extinst.glsl.std.450.grammar.json"),
        generator.extendedInstructions("GLSL.std.450")
      )
      Files.writeString(
        root.resolve("extinst.opencl.std.100.grammar.json"),
        """{"instructions":[{"opname":"Abs","opcode":1}]}"""
      )
      val scalaRoot  = root.resolve("scala")
      val nativeRoot = root.resolve("native")
      val arguments  =
        Array("instructions", grammar.toString, root.toString, scalaRoot.toString, nativeRoot.toString)
      GenerateSPIRVISA.main(arguments)
      val scalaFile   = scalaRoot.resolve("net/kurobako/gemstone/isa/spirv/SPIRV.scala")
      val nativeFile  = nativeRoot.resolve("gemstone_spirv_constants.hpp")
      val scalaSource = Files.readString(scalaRoot.resolve("net/kurobako/gemstone/isa/spirv/Dim.scala")) +
        Files.readString(scalaRoot.resolve("net/kurobako/gemstone/isa/spirv/ImageOperands.scala"))
      val nativeSource = Files.readString(nativeFile)
      assert(scalaSource.linesIterator.exists(_.trim.replaceAll("\\s+", " ") == "final val Value2D: Int = 1"))
      assert(scalaSource.contains("final val HighBit: Int = -2147483648"))
      assert(nativeSource.contains("uint32_t _2D = 1u"))
      assert(nativeSource.contains("uint32_t HighBit = 2147483648u"))
      val outputs = Vector(
        scalaFile,
        nativeFile,
        nativeRoot.resolve("gemstone_image_descriptor.hpp"),
        scalaRoot.resolve("net/kurobako/gemstone/isa/spirv/ImageDescriptor.scala")
      )
      val before = outputs.map(path => Files.readString(path) -> Files.getLastModifiedTime(path))
      GenerateSPIRVISA.main(arguments)
      assertEquals(outputs.map(path => Files.readString(path) -> Files.getLastModifiedTime(path)), before)
    }
  }
}
