package net.kurobako.gemstone.isa.spirv

import fixtures.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*

class EntryPointSuite extends Suite {
  test("kernel names keep the module's entry-point order") {
    val module = spv"""
      $openCL
      OpEntryPoint Kernel %kernel2 "kernel2"
      OpEntryPoint Kernel %kernel1 "kernel1"
      %void = OpTypeVoid
      %fn = OpTypeFunction %void
      %kernel2 = OpFunction %void None %fn
      %kernel2_entry = OpLabel
      OpReturn
      OpFunctionEnd
      %kernel1 = OpFunction %void None %fn
      %kernel1_entry = OpLabel
      OpReturn
      OpFunctionEnd
    """
    assertEquals(load(module).value.kernelNames, Vec("kernel2", "kernel1"))
  }

  test("an OpenCL module with Linkage and no entry point loads") {
    val module = spv"""
      OpCapability Addresses
      OpCapability Kernel
      OpCapability Linkage
      %opencl = OpExtInstImport "OpenCL.std"
      OpMemoryModel Physical64 OpenCL
    """
    assert(LoadedProgram.load(module, Validation.Environment.OpenCLCompute).isRight)
  }

  test("an OpenCL module without Linkage and no entry point warns by default and is rejected in strict mode") {
    val module = spv"""
      $openCL
    """
    assert(LoadedProgram.load(module, Validation.Environment.OpenCLCompute).isRight)
    val result = LoadedProgram.load(module, Validation.Environment.OpenCLCompute, strict = true)
    assert(result.isLeft)
    assert(result.left.exists(_.toString.contains("an OpEntryPoint Kernel is required")))
  }
}
