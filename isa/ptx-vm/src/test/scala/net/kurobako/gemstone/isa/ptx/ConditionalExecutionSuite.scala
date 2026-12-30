package net.kurobako.gemstone.isa.ptx

import execution.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.nvidia.VMIR.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*

class ConditionalExecutionSuite extends Suite {
  test("cudaGraphSetConditional stores its value at the handle address") {
    val source = """.version 8.4
      .target sm_89
      .address_size 64
      .extern .func cudaGraphSetConditional
      (
        .param .b64 cudaGraphSetConditional_param_0,
        .param .b32 cudaGraphSetConditional_param_1
      );
      .visible .entry main(.param .u64 handle, .param .u32 value) {
        .reg .b64 %rd<2>;
        .reg .b32 %r<2>;
        ld.param.u64 %rd1, [handle];
        ld.param.u32 %r1, [value];
        {
          .param .b64 param0;
          st.param.b64 [param0+0], %rd1;
          .param .b32 param1;
          st.param.b32 [param1+0], %r1;
          call.uni cudaGraphSetConditional, (param0, param1);
        }
        ret;
      }"""
    val memory = DeviceMemory(16)
    assertEquals(
      execute(
        compileKernel(source),
        1,
        1,
        Map(
          ("handle": NonEmpty[String]) -> Argument.fromLong(memory.start.raw),
          ("value": NonEmpty[String])  -> Argument.fromLong(0x12345678L)
        ),
        memory
      ),
      Right(())
    )
    assertEquals(memory.readInt32(memory.start), Right(0x12345678))
  }
}
