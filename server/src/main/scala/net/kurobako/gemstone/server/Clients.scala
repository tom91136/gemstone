package net.kurobako.gemstone.server

import java.util.concurrent.locks.ReentrantLock
import net.kurobako.gemstone.*
import net.kurobako.gemstone.concurrent.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.AddressLayout
import net.kurobako.gemstone.rpc.*
import net.kurobako.gemstone.rpc.ExecutionRPC.*
import net.kurobako.gemstone.server.protocol.*
import scala.collection.mutable

object Clients {
  val Root: ClientId = ClientId(1L)
}

/** A single lock protects registration, session membership and leases. Cleanup always runs outside it. */
class Clients(
    createSession: AddressLayout.ReservedLayout => ExecutionSession,
    clientClosed: ClientId => Unit = _ => ()
) extends AutoCloseable {
  private class Entry(val service: ExecutionSession, val layout: AddressLayout.ReservedLayout) {
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    var references: Int >= 0 = 1
  }
  private class Client {
    val sessions: mutable.Map[SessionId, Entry] = mutable.Map.empty
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    var orphaned = false
  }
  private val lock    = ReentrantLock()
  private val clients = mutable.Map(Clients.Root -> Client())
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private var next = ClientId(2L)
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private var closed = false

  // a companion factory would expose the private Entry its constructor takes
  @SuppressWarnings(Array("scalafix:QualifiedPrivate.companion-factory"))
  class Lease private[Clients] (id: ClientId, session: SessionId, client: Client, entry: Entry) extends AutoCloseable {
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    private var released = false

    def service: Either[ExecutionFailure, ExecutionSession] = lock.withLock {
      if (released || !clients.get(id).contains(client) || !client.sessions.get(session).contains(entry))
        Left(ExecutionFailure.NotFound("process session was closed"))
      else Right(entry.service)
    }

    override def close(): Unit = {
      val actions = lock.withLock {
        if (released) Nil
        else {
          released = true
          if (!client.sessions.get(session).contains(entry)) Nil
          else {
            entry.references -= 1
            if (entry.references == 0) {
              val _ = client.sessions.remove(session)
              (() => entry.service.close()) :: retire(id, client)
            } else Nil
          }
        }
      }
      throwables.closeAll(actions)
    }
  }

  def register(): ClientId = lock.withLock {
    checkOpen()
    val id = next
    next = next.next
    clients.update(id, Client())
    id
  }

  def acquire(
      id: ClientId,
      session: SessionId,
      layout: AddressLayout.ReservedLayout
  ): Either[ExecutionFailure, Lease] = lock.withLock {
    clients.get(id).toRight(ExecutionFailure.NotFound("client session was closed")).flatMap { client =>
      def lease(entry: Entry): Either[ExecutionFailure, Lease] = Right(Lease(id, session, client, entry))
      client.sessions.get(session) match {
        case Some(entry) if entry.layout.base != layout.base =>
          Left(ExecutionFailure.InvalidRequest("a process session cannot change its guest address layout"))
        case Some(entry) => entry.references = entry.references + 1; lease(entry)
        case None        =>
          val entry = Entry(createSession(layout), layout)
          client.sessions.update(session, entry)
          lease(entry)
      }
    }
  }

  def accept(id: ClientId): Either[ExecutionFailure, Unit] = lock.withLock {
    Either.cond(clients.contains(id), (), ExecutionFailure.NotFound("client session was closed"))
  }

  private def checkOpen(): Unit = require(!closed, "server clients are closed")

  // Detach every session before attempting cleanup. Include the client notification even if a session fails.
  private def detach(id: ClientId, client: Client): List[() => Unit] = {
    val sessions = client.sessions.values.toList
    client.sessions.clear()
    sessions.map(entry => () => entry.service.close()) :+ (() => clientClosed(id))
  }

  private def retire(id: ClientId, client: Client): List[() => Unit] =
    if (client.orphaned && client.sessions.isEmpty) {
      val _ = clients.remove(id)
      List(() => clientClosed(id))
    } else Nil

  def orphan(id: ClientId): Unit = {
    val actions = lock.withLock {
      clients.get(id).filter(_ => id != Clients.Root).toList.flatMap { client =>
        client.orphaned = true
        retire(id, client)
      }
    }
    throwables.closeAll(actions)
  }

  def release(id: ClientId): Unit = {
    val actions = lock.withLock {
      if (id == Clients.Root) Nil else clients.remove(id).toList.flatMap(detach(id, _))
    }
    throwables.closeAll(actions)
  }

  override def close(): Unit = {
    val actions = lock.withLock {
      closed = true
      val actions = clients.toList.flatMap(detach(_, _))
      clients.clear()
      actions
    }
    throwables.closeAll(actions)
  }
}
