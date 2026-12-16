package net.kurobako.gemstone.isa.spirv

import fixtures.*
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*

class DenseLeafPublicationSuite extends Suite {
  private val module = spv"""
    $openCL
    OpEntryPoint Kernel %main "race"
    %void = OpTypeVoid
    %uint = OpTypeInt 32 0
    %v4 = OpTypeVector %uint 4
    %fn = OpTypeFunction %void
    %main = OpFunction %void None %fn
    %entry = OpLabel
    OpReturn
    OpFunctionEnd
  """

  private val leaves = 4

  test("a reader of a cached leaf table never sees it half built") {
    val threads    = 8
    val iterations = 20000
    val failures   = AtomicInteger(0)
    val first      = AtomicReference("")
    val lanes      = Array.fill(leaves)(1L)
    val output     = new Array[Byte](leaves * 4)
    val pool       = Executors.newFixedThreadPool(threads)
    try
      for (_ <- 0 until iterations) {
        val program = load(module).value
        val typeId  = (1 until 64)
          .find(id =>
            program.runtimeType(id).exists {
              case VMProgram.RuntimeType.VectorType(_, count) => count.raw == leaves
              case _                                          => false
            }
          )
          .getOrElse(fail("the module has no 4-component vector type"))
        val start = CountDownLatch(1)
        val done  = CountDownLatch(threads)
        for (_ <- 0 until threads)
          pool.execute { () =>
            val _ = start.await()
            try program.writeLeaves(typeId, lanes, output, 0L)
            catch {
              case error: IllegalArgumentException =>
                val _ = failures.incrementAndGet()
                val _ = first.compareAndSet("", error.getMessage)
            } finally done.countDown()
          }
        start.countDown()
        assert(done.await(60, TimeUnit.SECONDS), "a leaf table reader did not finish")
      }
    finally {
      pool.shutdownNow()
      ()
    }
    assertEquals(failures.get, 0, first.get)
  }
}
