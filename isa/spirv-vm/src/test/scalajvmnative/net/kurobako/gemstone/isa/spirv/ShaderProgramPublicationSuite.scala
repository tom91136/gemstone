package net.kurobako.gemstone.isa.spirv

import fixtures.*
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.isa.spirv.graphics.ShaderPrograms
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*

@SuppressWarnings(Array("scalafix:DisableSyntax.null"))
class ShaderProgramPublicationSuite extends Suite {
  private val image: Vec[Byte] = ISA.encode(assemble(s"""
    ${vulkanWith()}
    OpEntryPoint Fragment %main "main"
    OpExecutionMode %main OriginUpperLeft
    %void = OpTypeVoid
    %fn = OpTypeFunction %void
    %main = OpFunction %void None %fn
    %entry = OpLabel
    OpReturn
    OpFunctionEnd
  """)).value

  test("concurrent loads of one shader image return the one program") {
    val threads  = 8
    val programs = ShaderPrograms(strict = false)
    val pool     = Executors.newFixedThreadPool(threads)
    val start    = CountDownLatch(1)
    val done     = CountDownLatch(threads)
    val loaded   = Array.fill[VMProgram | Null](threads)(null)
    val failed   = Array.fill[String | Null](threads)(null)
    try {
      for (index <- 0 until threads)
        pool.execute { () =>
          val _ = start.await()
          try
            programs.load(image, Workgroups.Sequential) match {
              case Right(program) => loaded(index) = program
              case Left(fault)    => failed(index) = fault.toString
            }
          catch {
            case error: Throwable => failed(index) = String.valueOf(error)
          } finally done.countDown()
        }
      start.countDown()
      assert(done.await(120, TimeUnit.SECONDS), "a shader load did not finish")
    } finally {
      pool.shutdownNow()
      ()
    }
    assertEquals(failed.toList.filter(_ != null).map(_.nn), List.empty[String])
    assertEquals(loaded.toList.map(_.nn).distinct.size, 1, "concurrent loads returned different programs")
  }
}
