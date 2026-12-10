package net.kurobako.gemstone.isa.spirv

import assembly.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.testing.*

class TypeGraphSuite extends Suite {

  test("a cyclic type graph is reported without being followed forever") {
    val module = spv"""
      $openCL
      %v = OpTypeVector %v 4
      %m = OpTypeMatrix %v 4
      %f = OpTypeFloat 32
      %fv = OpConstant %f 1.0
      %u = OpUndef %m
      %fn = OpTypeFunction %void
      %main = OpFunction %void None %fn
      %entry = OpLabel
      %r = OpMatrixTimesScalar %m %u %fv
      OpReturn
      OpFunctionEnd
    """
    val forward: Validation.Issue => Boolean = {
      case Validation.Issue.InvalidRule(violation) => violation.rule == "L0.id.forward"
      case _                                       => false
    }
    Validation.check(module, Validation.Environment.OpenCLLibrary, Validation.Policy.Strict).outcome match {
      case ValidationOutcome.Rejected(issues) => assert(issues.exists(forward), issues.map(_.message).mkString("; "))
      case other                              => fail(s"expected rejection, found $other")
    }
    val compatible = Validation.check(module, Validation.Environment.OpenCLLibrary, Validation.Policy.Compatible)
    assert(compatible.warnings.exists(forward), compatible.warnings.map(_.message).mkString("; "))
  }
}
