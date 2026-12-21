package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.isa.spirv.VMInvocation.InvocationState.Status

class InvocationStatusSuite extends munit.FunSuite {
  private val collective = Status.WaitingCollective(
    VMCollectives.Request(VMCollectives.Kind.Elect, 0, 0, 0, VMCollectives.Payload.Barrier(0, 0L))
  )
  private val statuses = Seq[Status](Status.Running, Status.WaitingMemory, collective, Status.Completed)

  test("identity predicates agree with equality for every state") {
    for (status <- statuses) {
      assertEquals(status.completed, status == Status.Completed, s"$status completed")
      assertEquals(status.memoryPending, status == Status.WaitingMemory, s"$status memory pending")
      assertEquals(status.yielded, status != Status.Running, s"$status yielded")
    }
  }

  test("a collective wait yields but is neither completed nor memory pending") {
    assert(collective.yielded)
    assert(!collective.completed)
    assert(!collective.memoryPending)
  }
}
