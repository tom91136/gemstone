package net.kurobako.gemstone.isa.spirv

import fixtures.*
import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.testing.*

class VariableAlignmentSuite extends Suite {
  private def alignmentModule(storage: String, untyped: Boolean, alignment: Long): Module = {
    val header = openCLWith(
      if (untyped) "OpCapability UntypedPointersKHR" else "",
      if (untyped) """OpExtension "SPV_KHR_untyped_pointers"""" else ""
    )
    val pointer =
      if (untyped) s"%variable_ptr = OpTypeUntypedPointerKHR $storage"
      else s"%variable_ptr = OpTypePointer $storage %uint"
    val interface = if (storage == "Function") "" else "%20 %21"
    val variables =
      if (storage == "Function") ""
      else if (untyped)
        s"""%20 = OpUntypedVariableKHR %variable_ptr $storage %uint
           |%21 = OpUntypedVariableKHR %variable_ptr $storage %uint""".stripMargin
      else
        s"""%20 = OpVariable %variable_ptr $storage
           |%21 = OpVariable %variable_ptr $storage""".stripMargin
    val locals =
      if (storage != "Function") ""
      else if (untyped)
        """%20 = OpUntypedVariableKHR %variable_ptr Function %uint
          |%21 = OpUntypedVariableKHR %variable_ptr Function %uint""".stripMargin
      else
        """%20 = OpVariable %variable_ptr Function
          |%21 = OpVariable %variable_ptr Function""".stripMargin

    spv"""
      $header
      OpEntryPoint Kernel %main "align" $interface
      OpDecorate %21 Alignment $alignment
      %void = OpTypeVoid
      %uint = OpTypeInt 32 0
      %ulong = OpTypeInt 64 0
      %out_ptr = OpTypePointer CrossWorkgroup %ulong
      $pointer
      %fn = OpTypeFunction %void %out_ptr
      $variables
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %out_ptr
      %entry = OpLabel
      $locals
      %address = OpConvertPtrToU %ulong %21
      OpStore %out %address
      OpReturn
      OpFunctionEnd
    """
  }

  private def checkAddress(storage: String, untyped: Boolean, alignment: Long): Unit = {
    val memory = RegionMemory()
    val out    = memory.allocate(8L)
    assertEquals(
      run(alignmentModule(storage, untyped, alignment), "align", memory, Vec(buffer(out))),
      Right(())
    )
    val address = LittleEndian.decode(memory.bytes(out), 0, 8)
    assertEquals(address % alignment, 0L, s"$storage untyped=$untyped address $address")
  }

  private def checkExceeds(storage: String, alignment: Long): Unit = {
    val memory = RegionMemory()
    val out    = memory.allocate(8L)
    val result = run(alignmentModule(storage, untyped = false, alignment), "align", memory, Vec(buffer(out)))
    assert(
      result.left.exists(fault =>
        fault.message.raw.contains("exceeds its aperture") &&
          fault.message.raw.contains(s"alignment $alignment") &&
          fault.message.raw.contains(s"needs offset $alignment")
      ),
      result
    )
  }

  for (storage <- Seq("Function", "Private", "Workgroup", "CrossWorkgroup", "UniformConstant"))
    test(s"a $storage variable decorated Alignment places its address at that alignment") {
      checkAddress(storage, untyped = false, alignment = if (storage == "Private") 64L else 32L)
    }

  for (storage <- Seq("Function", "Private", "Workgroup", "CrossWorkgroup", "UniformConstant"))
    test(s"an untyped $storage variable decorated Alignment places its address at that alignment") {
      checkAddress(storage, untyped = true, alignment = if (storage == "Private") 64L else 32L)
    }

  test("a variable decorated with a non-power-of-two alignment is placed at that alignment") {
    checkAddress("Private", untyped = false, alignment = 40L)
  }

  test("a function variable decorated with a non-power-of-two alignment is placed at that alignment") {
    checkAddress("Function", untyped = false, alignment = 40L)
  }

  test("a function variable alignment beyond the aperture offset range faults clearly") {
    checkExceeds("Function", alignment = 2147483648L)
  }

  test("a module-scope variable alignment beyond the aperture offset range faults clearly") {
    checkExceeds("Private", alignment = 2147483648L)
  }
}
