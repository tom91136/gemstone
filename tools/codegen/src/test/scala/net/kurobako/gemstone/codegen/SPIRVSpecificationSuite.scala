package net.kurobako.gemstone.codegen

import java.nio.file.Files
import java.nio.file.Path
import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.testing.*

class SPIRVSpecificationSuite extends Suite {
  private val html =
    """<html><body>
      |<h2 id="Arithmetic">3.3.13. Arithmetic Instructions</h2>
      |<div class="sect3">
      |<p><a id="OpIAdd"></a><strong>OpIAdd</strong><br>
      |Integer addition of <em>Operand 1</em> and <em>Operand 2</em>.</p>
      |<p><em>Result Type</em> must be a scalar or vector of <a href="#Integer"><em>integer type</em></a>.</p>
      |<p>The type of <em>Operand 1</em> and <em>Operand 2</em> must be a scalar or vector of integer type .</p>
      |</div>
      |<h2 id="Conversion">3.3.11. Conversion Instructions</h2>
      |<div>
      |<p><a id="OpConvert"></a><strong>OpConvert</strong></p>
      |<p><em>Unsigned Value</em> must be an integer.</p>
      |</div>
      |</body></html>""".stripMargin

  private val asciidoc =
    """Fixture Extension
      |=================
      |
      |Version
      |-------
      |
      |[width="40%",cols="25,25"]
      ||========================================
      || Revision | 4
      ||========================================
      |
      |Modifications to the SPIR-V Specification, Version 1.6
      |------------------------------------------------------
      |
      |[cols="7"]
      ||===
      |5+| [[OpFixtureKHR]]*OpFixtureKHR* +
      | +
      |Allocate an object. Similar to *OpVariable*. +
      | +
      |'Result Type' must be an *OpTypeFixtureKHR*. +
      |'Storage Class' is not *Generic*. +
      |It is a <<PointerType,pointer type>>. +
      ||===
      |""".stripMargin

  private def documents(directory: Path, htmlText: String, asciidocText: String) = {
    val htmlPath     = directory.resolve("spec.html")
    val asciidocPath = directory.resolve("extension.asciidoc")
    val _            = Files.writeString(htmlPath, htmlText)
    val _            = Files.writeString(asciidocPath, asciidocText)
    Map(
      Document.SPIRV           -> SPIRVSpecification.read(htmlPath),
      Document.UntypedPointers -> SPIRVSpecification.read(asciidocPath)
    )
  }

  private def verify(documents: Map[Document, SPIRVSpecification.DocumentText], citation: Citation): Vector[String] =
    SPIRVSpecification.verify(Vector("OpFixture.Operand" -> citation), documents)

  test("an exact quote in its section and instruction passes") {
    generator.inDirectory { directory =>
      val docs = documents(directory, html, asciidoc)
      assertEquals(
        verify(
          docs,
          Citation.core(
            "3.3.13 Arithmetic Instructions",
            "OpIAdd",
            "Result Type must be a scalar or vector of integer type."
          )
        ),
        Vector.empty[String]
      )
    }
  }

  test("an altered word fails and the message names the rule, document, section and nearest text") {
    generator.inDirectory { directory =>
      val docs   = documents(directory, html, asciidoc)
      val errors = verify(
        docs,
        Citation.core(
          "3.3.13 Arithmetic Instructions",
          "OpIAdd",
          "Result Type must be a scalar or vector of integer typo."
        )
      )
      assertEquals(errors.size, 1)
      val message = errors.head
      assert(message.contains("OpFixture.Operand"), message)
      assert(message.contains("SPIR-V 1.6 rev 8"), message)
      assert(message.contains("section 3.3.13 Arithmetic Instructions"), message)
      assert(message.contains("nearest:"), message)
      assert(message.contains("Result Type must be a scalar or vector of integer type"), message)
    }
  }

  test("a quote from another section fails") {
    generator.inDirectory { directory =>
      val docs   = documents(directory, html, asciidoc)
      val errors = verify(
        docs,
        Citation.core("3.3.13 Arithmetic Instructions", "OpIAdd", "Unsigned Value must be an integer.")
      )
      assertEquals(errors.size, 1)
      assert(errors.head.contains("the quote is not in the text"), errors.head)
    }
  }

  test("an unknown section fails and names the nearest section") {
    generator.inDirectory { directory =>
      val docs   = documents(directory, html, asciidoc)
      val errors = verify(
        docs,
        Citation.core(
          "9.9.9 Imaginary Instructions",
          "OpIAdd",
          "Result Type must be a scalar or vector of integer type."
        )
      )
      assertEquals(errors.size, 1)
      assert(errors.head.contains("the section does not exist"), errors.head)
      assert(errors.head.contains("nearest section"), errors.head)
    }
  }

  test("an unknown instruction fails") {
    generator.inDirectory { directory =>
      val docs   = documents(directory, html, asciidoc)
      val errors = verify(
        docs,
        Citation.core(
          "3.3.13 Arithmetic Instructions",
          "OpImaginary",
          "Result Type must be a scalar or vector of integer type."
        )
      )
      assertEquals(errors.size, 1)
      assert(errors.head.contains("does not exist"), errors.head)
    }
  }

  test("an unpinned document fails") {
    generator.inDirectory { directory =>
      val docs   = documents(directory, html, asciidoc)
      val errors = verify(
        docs - Document.SPIRV,
        Citation.core(
          "3.3.13 Arithmetic Instructions",
          "OpIAdd",
          "Result Type must be a scalar or vector of integer type."
        )
      )
      assertEquals(errors.size, 1)
      assert(errors.head.contains("the document is not pinned"), errors.head)
    }
  }

  test("whitespace and spaces before punctuation are normalised, words are not") {
    generator.inDirectory { directory =>
      val docs = documents(directory, html, asciidoc)
      assertEquals(
        verify(
          docs,
          Citation.core(
            "3.3.13 Arithmetic Instructions",
            "OpIAdd",
            "The type of Operand 1  and Operand 2 must be a scalar or vector of integer type."
          )
        ),
        Vector.empty[String]
      )
      assertEquals(
        verify(
          docs,
          Citation.core(
            "3.3.13 Arithmetic Instructions",
            "OpIAdd",
            "The type of Operand 1 and Operand 2 must be a scalar or vector of integer types."
          )
        ).size,
        1
      )
    }
  }

  test("an asciidoc extension quote passes once its markup is normalised") {
    generator.inDirectory { directory =>
      val docs = documents(directory, html, asciidoc)
      assertEquals(
        verify(docs, Citation.untyped("", "OpFixtureKHR", "Result Type must be an OpTypeFixtureKHR")),
        Vector.empty[String]
      )
      assertEquals(
        verify(docs, Citation.untyped("", "OpFixtureKHR", "Storage Class is not Generic")),
        Vector.empty[String]
      )
      assertEquals(
        verify(docs, Citation.untyped("", "OpFixtureKHR", "It is a pointer type")),
        Vector.empty[String]
      )
      assertEquals(
        verify(docs, Citation.untyped("", "OpFixtureKHR", "Result Type must be an OpTypeFixtureKHRX")).size,
        1
      )
    }
  }

  test("an instruction at the end of a section is in it under an enclosing heading") {
    generator.inDirectory { directory =>
      val nested =
        """<html><body><h1 id="Spec">Specification</h1>
          |<h2 id="Arithmetic">3.3.13. Arithmetic Instructions</h2>
          |<p><a id="OpIAdd"></a><strong>OpIAdd</strong><br>
          |Integer addition.</p>
          |<p>Result Type must be a scalar or vector of integer type.</p>
          |<h2 id="Conversion">3.3.11. Conversion Instructions</h2>
          |<p><a id="OpConvert"></a><strong>OpConvert</strong></p>
          |</body></html>""".stripMargin
      val docs = documents(directory, nested, asciidoc)
      assertEquals(
        verify(
          docs,
          Citation.core(
            "3.3.13 Arithmetic Instructions",
            "OpIAdd",
            "Result Type must be a scalar or vector of integer type."
          )
        ),
        Vector.empty[String]
      )
    }
  }

  test("a citation names its document, section and instruction as data") {
    assertEquals(
      Citation.core("3.3.13 Arithmetic Instructions", "OpIAdd", "Result Type must be an integer.").text,
      """SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpIAdd: "Result Type must be an integer.""""
    )
    assertEquals(Citation.Reference("SPIRV-Tools validate_type.cpp").text, "SPIRV-Tools validate_type.cpp")
  }
}
