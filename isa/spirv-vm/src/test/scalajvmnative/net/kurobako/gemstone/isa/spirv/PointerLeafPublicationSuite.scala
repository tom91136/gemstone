package net.kurobako.gemstone.isa.spirv

import fixtures.*
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*

class PointerLeafPublicationSuite extends Suite {
  private val structs = 64

  private val module = spv"""
    $openCL
    OpEntryPoint Kernel %main "race"
    %void = OpTypeVoid
    %uint = OpTypeInt 32 0
    %self0 = OpTypeStruct %self0
    %self1 = OpTypeStruct %self1
    %self2 = OpTypeStruct %self2
    %self3 = OpTypeStruct %self3
    %self4 = OpTypeStruct %self4
    %self5 = OpTypeStruct %self5
    %self6 = OpTypeStruct %self6
    %self7 = OpTypeStruct %self7
    %self8 = OpTypeStruct %self8
    %self9 = OpTypeStruct %self9
    %self10 = OpTypeStruct %self10
    %self11 = OpTypeStruct %self11
    %self12 = OpTypeStruct %self12
    %self13 = OpTypeStruct %self13
    %self14 = OpTypeStruct %self14
    %self15 = OpTypeStruct %self15
    %self16 = OpTypeStruct %self16
    %self17 = OpTypeStruct %self17
    %self18 = OpTypeStruct %self18
    %self19 = OpTypeStruct %self19
    %self20 = OpTypeStruct %self20
    %self21 = OpTypeStruct %self21
    %self22 = OpTypeStruct %self22
    %self23 = OpTypeStruct %self23
    %self24 = OpTypeStruct %self24
    %self25 = OpTypeStruct %self25
    %self26 = OpTypeStruct %self26
    %self27 = OpTypeStruct %self27
    %self28 = OpTypeStruct %self28
    %self29 = OpTypeStruct %self29
    %self30 = OpTypeStruct %self30
    %self31 = OpTypeStruct %self31
    %self32 = OpTypeStruct %self32
    %self33 = OpTypeStruct %self33
    %self34 = OpTypeStruct %self34
    %self35 = OpTypeStruct %self35
    %self36 = OpTypeStruct %self36
    %self37 = OpTypeStruct %self37
    %self38 = OpTypeStruct %self38
    %self39 = OpTypeStruct %self39
    %self40 = OpTypeStruct %self40
    %self41 = OpTypeStruct %self41
    %self42 = OpTypeStruct %self42
    %self43 = OpTypeStruct %self43
    %self44 = OpTypeStruct %self44
    %self45 = OpTypeStruct %self45
    %self46 = OpTypeStruct %self46
    %self47 = OpTypeStruct %self47
    %self48 = OpTypeStruct %self48
    %self49 = OpTypeStruct %self49
    %self50 = OpTypeStruct %self50
    %self51 = OpTypeStruct %self51
    %self52 = OpTypeStruct %self52
    %self53 = OpTypeStruct %self53
    %self54 = OpTypeStruct %self54
    %self55 = OpTypeStruct %self55
    %self56 = OpTypeStruct %self56
    %self57 = OpTypeStruct %self57
    %self58 = OpTypeStruct %self58
    %self59 = OpTypeStruct %self59
    %self60 = OpTypeStruct %self60
    %self61 = OpTypeStruct %self61
    %self62 = OpTypeStruct %self62
    %self63 = OpTypeStruct %self63
    %fn = OpTypeFunction %void
    %main = OpFunction %void None %fn
    %entry = OpLabel
    OpReturn
    OpFunctionEnd
  """

  test("a reader of a cached pointer leaf table never sees it half built") {
    val threads    = 8
    val iterations = 2000
    val failures   = AtomicInteger(0)
    val first      = AtomicReference("")
    val pool       = Executors.newFixedThreadPool(threads)
    try
      for (_ <- 0 until iterations) {
        val program = loadUnchecked(module).value
        val ids     = program.types.keys.filter(id =>
          program.runtimeType(id).exists {
            case VMProgram.RuntimeType.Structure(members) => members.contains(id)
            case _                                        => false
          }
        ).toVector.sorted
        assertEquals(ids.size, structs)
        val start = CountDownLatch(1)
        val done  = CountDownLatch(threads)
        for (thread <- 0 until threads)
          pool.execute { () =>
            val _ = start.await()
            try {
              (0 until 2).foreach { _ =>
                ids.zipWithIndex.foreach { (_, index) =>
                  val at = ids((index + thread) % ids.size)
                  program.pointerLeafOffsets(at, 0L) match {
                    case Left(Fault.InvalidRequest(message))
                        if Option(message).exists(_.contains("contains itself")) => ()
                    case other =>
                      val _ = failures.incrementAndGet()
                      val _ = first.compareAndSet("", String.valueOf(other))
                  }
                }
              }
            } catch {
              case error: Throwable =>
                val _ = failures.incrementAndGet()
                val _ = first.compareAndSet("", String.valueOf(error))
            } finally done.countDown()
          }
        start.countDown()
        assert(done.await(60, TimeUnit.SECONDS), "a pointer leaf table reader did not finish")
      }
    finally {
      pool.shutdownNow()
      ()
    }
    assertEquals(failures.get, 0, first.get)
  }
}
