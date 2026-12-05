package net.kurobako.gemstone.vm

import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.GlobalRaceShadow.*
import net.kurobako.gemstone.vm.LaunchGeometry.*

class ShadowThreadSuite extends Suite {

  private val origin = Coordinates(0, 0, 0)

  private def onOtherThread(body: => Unit): Unit = {
    val other = Thread(() => body)
    other.start()
    other.join()
  }

  test("workgroups on several threads report each pair once and lose no race") {
    val allocation             = AllocationId(1L)
    val monitor                = RaceMonitor(_ => Right(()))
    val memory                 = ArrayMemory(allocation -> (1 << 16))
    val shadow                 = GlobalRaceShadow(monitor, "k", memory, 16)
    def at(offset: Long): Long = memory.address(allocation, offset.unsafe[Long >= 0]).toOption.get.raw
    val writers                = (0 until 8).map(i => shadow.group(8 + i, Coordinates(i.unsafe[Int >= 0], 0, 0), -1))
    val threads                = writers.zipWithIndex.map((group, i) =>
      Thread(() =>
        for (n <- 0 until 200)
          group.access(
            i,
            0x100L + i,
            at(n * 4L % 4096L),
            4,
            write = true,
            strong = false,
            Workgroup,
            acquire = false,
            release = false
          )
      )
    )
    threads.foreach(_.start())
    threads.foreach(_.join())
    assert(monitor.detected > 0L)
    assert(monitor.reports.size <= 64)
  }

  test("a shared race shadow another thread builds does not move the count the calling thread reads") {
    def build(): Unit = { SharedRaceShadow(RaceMonitor(_ => Right(())), "k", origin, 1 << 22, 1, 2048, false); () }
    val before        = SharedRaceShadow.created
    onOtherThread(build())
    assertEquals(SharedRaceShadow.created, before)
    build()
    assertEquals(SharedRaceShadow.created, before + 1L)
  }

  test("concurrent writers to one global init page lose no byte") {
    val shadow  = GlobalInitShadow(4096L)
    val workers = (0 until 8).map(worker =>
      Thread(() => (worker until 4096 by 8).foreach(at => shadow.write(at.toLong, 1L)))
    )
    workers.foreach(_.start())
    workers.foreach(_.join())
    assertEquals(shadow.firstUnwritten(0L, 4096L), -1L)
  }

  test("the global init shadow count is the calling thread's") {
    val before = GlobalInitShadow.created
    onOtherThread { GlobalInitShadow(8L); () }
    assertEquals(GlobalInitShadow.created, before)
    GlobalInitShadow(8L)
    assertEquals(GlobalInitShadow.created, before + 1L)
  }

  test("the init shadow count is the calling thread's, whatever else runs in the process") {
    val monitor = StrictMonitor(_ => Right(()))
    val before  = InitShadow.created
    onOtherThread { InitShadow(monitor, "k", origin, "shared", 8); () }
    assertEquals(InitShadow.created, before)
    InitShadow(monitor, "k", origin, "shared", 8)
    assertEquals(InitShadow.created, before + 1L)
  }
}
