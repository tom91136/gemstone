package net.kurobako.gemstone.server

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import net.kurobako.gemstone.memory.AddressLayout
import net.kurobako.gemstone.rpc.*
import net.kurobako.gemstone.server.protocol.*
import net.kurobako.gemstone.testing.*
import scala.util.Using

class ClientsSuite extends Suite {
  test("released clients revoke existing leases and reject delayed acquisition") {
    Using.resource(Clients(_ => ExecutionSession(Nil, layout = AddressLayout.Host))) { clients =>
      val id = clients.register()
      Using.resource(clients.acquire(id, SessionId(process = 1, incarnation = 1), AddressLayout.Host).toOption.get) {
        existing =>
          assert(existing.service.isRight)
          clients.release(id)
          assert(existing.service.isLeft)
          assert(clients.acquire(id, SessionId(process = 2, incarnation = 1), AddressLayout.Host).isLeft)
      }
    }
  }

  test("an orphaned client keeps its sessions until the last lease closes") {
    val closed = AtomicInteger()
    Using.resource(Clients(
      _ => ExecutionSession(Nil, layout = AddressLayout.Host),
      _ => { val _ = closed.incrementAndGet() }
    )) { clients =>
      val id    = clients.register()
      val first =
        clients.acquire(id, SessionId(process = 1, incarnation = 1), AddressLayout.Host).toOption.get
      clients.orphan(id)
      assert(first.service.isRight)
      val second =
        clients.acquire(id, SessionId(process = 2, incarnation = 1), AddressLayout.Host).toOption.get
      first.close()
      assert(second.service.isRight)
      assertEquals(closed.get(), 0)
      second.close()
      assertEquals(closed.get(), 1)
      assert(clients.accept(id).isLeft)
    }
  }

  test("a client is closed once however often it is released or orphaned") {
    val closed = AtomicInteger()
    Using.resource(Clients(
      _ => ExecutionSession(Nil, layout = AddressLayout.Host),
      _ => { val _ = closed.incrementAndGet() }
    )) { clients =>
      val idle = clients.register()
      clients.orphan(idle)
      assert(clients.accept(idle).isLeft)
      clients.release(idle)
      clients.orphan(idle)
      assertEquals(closed.get(), 1)
      val busy  = clients.register()
      val lease =
        clients.acquire(busy, SessionId(process = 1, incarnation = 1), AddressLayout.Host).toOption.get
      clients.release(busy)
      clients.orphan(busy)
      lease.close()
      assertEquals(closed.get(), 2)
      clients.orphan(Clients.Root)
      assert(clients.accept(Clients.Root).isRight)
    }
  }

  test("connections share a process session until its last lease closes") {
    Using.resource(Clients(_ => ExecutionSession(Nil, layout = AddressLayout.Host))) { clients =>
      val first =
        clients.acquire(Clients.Root, SessionId(process = 1, incarnation = 1), AddressLayout.Host).toOption.get
      val service = first.service.toOption.get
      Using.resource(clients.acquire(
        Clients.Root,
        SessionId(process = 1, incarnation = 1),
        AddressLayout.Host
      ).toOption.get) { second =>
        assert(second.service.toOption.get eq service)
        Using.resource(first)(_.close())
        assert(first.service.isLeft)
        assert(second.service.toOption.get eq service)
      }
      Using.resource(clients.acquire(
        Clients.Root,
        SessionId(process = 1, incarnation = 1),
        AddressLayout.Host
      ).toOption.get) { next =>
        assert(!(next.service.toOption.get eq service))
      }
    }
  }

  test("failure notifying one closed client does not skip other clients or leave leases live") {
    val notifications = AtomicInteger()
    val clients       = Clients(
      _ => ExecutionSession(Nil, layout = AddressLayout.Host),
      _ => {
        notifications.incrementAndGet()
        throw IllegalStateException("notification failed")
      }
    )
    val ids    = List(Clients.Root, clients.register(), clients.register())
    val leases =
      ids.map(id => clients.acquire(id, SessionId(process = 1, incarnation = 1), AddressLayout.Host).toOption.get)
    val failure = intercept[IllegalStateException](clients.close())
    assertEquals(notifications.get(), 3)
    assertEquals(failure.getSuppressed.length, 2)
    assert(leases.forall(_.service.isLeft))
    assert(ids.forall(id => clients.acquire(id, SessionId(process = 2, incarnation = 1), AddressLayout.Host).isLeft))
    leases.foreach(_.close())
    clients.close()
  }

  test("a slow client cleanup does not hold the registry lock") {
    val entered = CountDownLatch(1)
    val finish  = CountDownLatch(1)
    val clients = Clients(
      _ => ExecutionSession(Nil, layout = AddressLayout.Host),
      _ => {
        entered.countDown()
        if (!finish.await(5, TimeUnit.SECONDS)) throw IllegalStateException("cleanup was not released")
      }
    )
    val id      = clients.register()
    val cleanup = Thread(() => clients.release(id))
    cleanup.start()
    try {
      assert(entered.await(2, TimeUnit.SECONDS))
      val acquired = AtomicBoolean()
      val other    = Thread { () =>
        val _ = clients.register(); acquired.set(true)
      }
      other.start()
      other.join(1000)
      assert(acquired.get(), "registry access waited for resource cleanup")
    } finally {
      finish.countDown()
      cleanup.join(5000)
      clients.close()
    }
  }

  test("sessions of different layouts coexist and one session keeps its layout") {
    Using.resource(Clients(layout => ExecutionSession(Nil, layout = layout))) { clients =>
      val foreign = AddressLayout.all.find(_.base != AddressLayout.Host.base).get
      val id      = clients.register()
      Using.resource(clients.acquire(id, SessionId(process = 1, incarnation = 1), AddressLayout.Host).toOption.get) {
        host =>
          Using.resource(clients.acquire(id, SessionId(process = 1, incarnation = 1), AddressLayout.Host).toOption.get) {
            again =>
              assert(again.service.toOption.get eq host.service.toOption.get)
          }
          assert(clients.acquire(id, SessionId(process = 1, incarnation = 1), foreign).isLeft)
          Using.resource(clients.acquire(id, SessionId(process = 2, incarnation = 1), foreign).toOption.get) { other =>
            assert(!(other.service.toOption.get eq host.service.toOption.get))
          }
      }
    }
  }
}
