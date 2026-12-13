package net.kurobako.gemstone.isa.amdgpu

import java.util.concurrent.Executors
import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.rpc.*
import net.kurobako.gemstone.rpc.ExecutionRPC.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchGeometry.*

class SessionLayoutSuite extends Suite {
  private val target = Target("gfx900")

  private val properties = EncodingConstants.KernelCodeProperty.ENABLE_SGPR_PRIVATE_SEGMENT_BUFFER |
    EncodingConstants.KernelCodeProperty.ENABLE_SGPR_DISPATCH_PTR |
    EncodingConstants.KernelCodeProperty.ENABLE_SGPR_QUEUE_PTR |
    EncodingConstants.KernelCodeProperty.ENABLE_SGPR_KERNARG_SEGMENT_PTR

  private def assembled(text: String): Vec[Byte] =
    asm.Assembler.encode(asm.Parser.parse(text).value, TargetMode(target, 64)).value

  private def hex(value: Long): String = java.lang.Long.toHexString(value)

  private def caller(callee: Long): Vec[Byte] = {
    val stores = (0 until 10).map { index =>
      s"""v_mov_b32 v3, s$index
         |global_store_dword v6, v3, s[10:11] offset:${index * 4}""".stripMargin
    }.mkString("\n")
    assembled(
      s"""s_load_dwordx2 s[10:11], s[8:9], 0x0
         |v_mov_b32 v6, 0
         |$stores
         |s_mov_b32 s12, 0x${hex(callee & 0xffffffffL)}
         |s_mov_b32 s13, 0x${hex(callee >>> 32)}
         |s_swappc_b64 s[2:3], s[12:13]
         |s_trap 2
         |s_endpgm
         |""".stripMargin
    )
  }

  private def callee: Vec[Byte] = assembled(
    """s_trap 1
      |s_endpgm
      |""".stripMargin
  )

  private def image(code: Vec[Byte], kernargSize: Int = 0): Vec[Byte] =
    Vec.unsafeWrapArray(
      elfImage.amdgpu(Vec.toArray(code), kernargSize = kernargSize, kernelCodeProperties = properties)
    )

  private case class Observed(bytes: Vec[Byte]) {
    def dword(index: Int): Long = LittleEndian.decode(bytes.toArray, index * 4, 4)
  }

  private def start(session: ExecutionSession, layout: AddressLayout.ReservedLayout): (AllocationId, CompletionId) = {
    val calleeAddress = layout.programBase + 2L * AddressLayout.ProgramStride + 0x1000L
    val callerId      =
      session.load(ProgramEncoding.HSACodeObject, image(caller(calleeAddress), kernargSize = 8)).toOption.get
    val _      = session.load(ProgramEncoding.HSACodeObject, image(this.callee)).toOption.get
    val output = session.registerAllocation(64L).toOption.get
    val task   = KernelTask.validated(
      "kernel",
      Dimensions.One,
      Dimensions.One,
      Vec(KernelTask.Argument.Memory(output, 0L, Some(8)))
    ).value
    (output, session.launch(callerId, task).toOption.get)
  }

  private def finish(session: ExecutionSession, output: AllocationId, completion: CompletionId)
      : (Observed, ExecutionFailure) = {
    val failure = session.awaitCompletion(completion) match {
      case Left(error) => error
      case Right(_)    => fail("the callee's trap did not fail the launch")
    }
    (Observed(session.read(AllocationRange(output, 0L, 40)).toOption.get), failure)
  }

  test("a session of a foreign layout sees its own windows, beside a session of the host layout") {
    val foreign = AddressLayout.all.find(_.base != AddressLayout.Host.base).get
    val backend = AMDGPUBackend()
    val pool    = Executors.newFixedThreadPool(2)
    val context = scala.concurrent.ExecutionContext.fromExecutorService(pool)
    try {
      val foreignSession = ExecutionSession(List(backend), executionContext = context, layout = foreign)
      val hostSession    = ExecutionSession(List(backend), executionContext = context, layout = AddressLayout.Host)
      try {
        val (foreignOutput, foreignCompletion) = start(foreignSession, foreign)
        val (hostOutput, hostCompletion)       = start(hostSession, AddressLayout.Host)
        val (foreignObserved, foreignFailure)  = finish(foreignSession, foreignOutput, foreignCompletion)
        val (hostObserved, hostFailure)        = finish(hostSession, hostOutput, hostCompletion)
        assertEquals(foreignObserved.dword(0), foreign.amdgpuScratch & 0xffffffffL)
        assertEquals(foreignObserved.dword(1), ((foreign.amdgpuScratch >>> 32) | 0x80000000L) & 0xffffffffL)
        assertEquals(foreignObserved.dword(4), foreign.amdgpuDispatch & 0xffffffffL)
        assertEquals(foreignObserved.dword(5), foreign.amdgpuDispatch >>> 32)
        assertEquals(foreignObserved.dword(6), foreign.amdgpuQueue & 0xffffffffL)
        assertEquals(foreignObserved.dword(7), foreign.amdgpuQueue >>> 32)
        assertEquals(foreignObserved.dword(8), foreign.amdgpuKernarg & 0xffffffffL)
        assertEquals(foreignObserved.dword(9), foreign.amdgpuKernarg >>> 32)
        assertEquals(hostObserved.dword(0), AddressLayout.Host.amdgpuScratch & 0xffffffffL)
        assertEquals(hostObserved.dword(4), AddressLayout.Host.amdgpuDispatch & 0xffffffffL)
        assertEquals(hostObserved.dword(8), AddressLayout.Host.amdgpuKernarg & 0xffffffffL)
        val foreignTrap = foreign.programBase + 2L * AddressLayout.ProgramStride + 0x1000L
        val hostTrap    = AddressLayout.Host.programBase + 2L * AddressLayout.ProgramStride + 0x1000L
        assert(foreignFailure.message.raw.contains(s"pc 0x${hex(foreignTrap)}"), foreignFailure.message.raw)
        assert(hostFailure.message.raw.contains(s"pc 0x${hex(hostTrap)}"), hostFailure.message.raw)
      } finally {
        foreignSession.close()
        hostSession.close()
      }
    } finally pool.shutdown()
  }
}
