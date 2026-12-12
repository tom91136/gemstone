package net.kurobako.gemstone.server.recording

import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import net.kurobako.gemstone.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.rpc.*
import net.kurobako.gemstone.server.Transport.*
import net.kurobako.gemstone.server.protocol.*
import net.kurobako.gemstone.testing.*
import scala.util.Using

class JournalSuite extends Suite {
  import journals.*
  test("an archive from an older format version is refused by version, not by a missing field") {
    temporary { file =>
      Using.resource(Journal.Writer(file, Journal.Header(profile)))(_.close())
      val original                    = Files.readAllBytes(file)
      val size                        = java.nio.ByteBuffer.wrap(original).getInt
      val payload                     = original.slice(4, 4 + size)
      val value                       = upickle.default.readBinary[ujson.Value](payload)
      def visit(v: ujson.Value): Unit = v match {
        case obj: ujson.Obj =>
          if (obj.value.contains("version")) obj.value("version") = ujson.Num(5)
          obj.value.values.foreach(visit)
        case arr: ujson.Arr => arr.value.foreach(visit)
        case _              => ()
      }
      visit(value)
      val rewritten = upickle.default.writeBinary(value)
      val archive   = java.io.ByteArrayOutputStream()
      val output    = java.io.DataOutputStream(archive)
      output.writeInt(rewritten.length)
      output.write(rewritten)
      val crc = java.util.zip.CRC32()
      crc.update(rewritten)
      output.writeInt(crc.getValue.toInt)
      output.write(original.drop(4 + size))
      output.close()
      Files.write(file, archive.toByteArray)
      val error = intercept[IOException](Journal.open(file))
      assert(error.getMessage.contains("version 5"), error.getMessage)
      assert(error.getMessage.contains("version 6"), error.getMessage)
    }
  }
  test("an archive of another guest layout opens and keeps its hello base") {
    temporary { file =>
      val other = AddressLayout.all.find(_.base != AddressLayout.Host.base).get
      capture(file) { writer =>
        Using.resource(helloed(writer, client, other.base)) { connection =>
          connection.request(execution())
          connection.response(response())
        }
      }
      Using.resource(Journal.open(file)) { reader =>
        assert(reader.summary.replayable)
        val hello = reader.events.find(_.kind == Journal.Kind.Hello).get
        assertEquals(ByteBuffer.wrap(reader.frame(hello)).getLong, other.base)
      }
    }
  }
  test("a connection starts with exactly one hello") {
    temporary { file =>
      Using.resource(Journal.Writer(file, Journal.Header(profile))) { writer =>
        val connection = writer.connection(client)
        val _          = intercept[IOException](connection.request(execution()))
        connection.hello(AddressLayout.Host.reservedBase)
        val _ = intercept[IOException](connection.hello(AddressLayout.Host.reservedBase))
      }
      assert(!Journal.inspect(file).replayable)
    }
  }
  test("archive preserves sequenced frames and normalises client identities") {
    temporary { file =>
      capture(file) { writer =>
        Using.resource(helloed(writer, client)) { generic =>
          for (_ <- 0 until 2) { generic.request(execution()); generic.response(response()) }
        }
        writer.clientClosed(client)
      }
      Using.resource(Journal.open(file)) { reader =>
        assert(reader.summary.replayable)
        assertEquals(reader.events.size, 7)
        assertEquals(reader.summary.frames.raw, 5)
        assertEquals(
          reader.events.filter(_.kind == Journal.Kind.Request).map(_.client).toSet,
          Set(Journal.RecordedClientId(1L))
        )
        val request = reader.events.find(_.kind == Journal.Kind.Request).get
        val first   = reader.frame(request)
        assertEquals(
          first.toSeq,
          Journal.Frames.normalised(
            Journal.Kind.Request,
            execution(),
            Journal.FrameByteSize(4096)
          ).toSeq
        )
        first(0) = 0
        assertEquals(Frame.magic(reader.frame(request)), ExecutionRPC.RequestMagic)
      }
      val _ = intercept[IOException](Journal.Writer(file, Journal.Header(profile)))
    }
  }
  test("distinct clients get distinct recorded ids and a reconnecting client keeps its id") {
    temporary { file =>
      val other = ClientId(9L)
      capture(file) { writer =>
        writer.clientClosed(ClientId(7L))
        for (owner <- List(client, client, other))
          Using.resource(helloed(writer, owner)) { connection =>
            connection.request(execution())
            connection.response(response())
          }
        writer.clientClosed(client)
        writer.clientClosed(other)
      }
      Using.resource(Journal.open(file)) { reader =>
        assert(reader.summary.replayable)
        assertEquals(
          reader.events.filter(_.kind == Journal.Kind.Request).map(_.client.raw).toList,
          List(1L, 1L, 2L)
        )
        assertEquals(reader.events.filter(_.kind == Journal.Kind.ClientClose).map(_.client.raw).toList, List(1L, 2L))
      }
    }
  }

  test("execution profile survives the archive and reaches the fresh endpoint factory") {
    temporary { file =>
      val profile = Journal.ExecutionProfile(2000000000L, 8)
      val writer  = Journal.Writer(file, Journal.Header(profile))
      writer.close()
      val observed = AtomicReference(Option.empty[Journal.ExecutionProfile])
      val closed   = AtomicBoolean(false)
      assertEquals(
        Replay.run(
          Replay.Options(file),
          header => {
            observed.set(Some(header.executionProfile))
            Replay.Target(Endpoint.Tcp("127.0.0.1", Port(1)), () => closed.set(true))
          }
        ).events.raw,
        0
      )
      assertEquals(observed.get(), Some(profile)); assert(closed.get())
    }
  }

  test("truncated and corrupt archives fail instead of replaying a prefix") {
    temporary { file =>
      capture(file) { w =>
        Using.resource(helloed(w, client)) { c =>
          c.request(execution())
          c.response(response())
        }
      }
      val original = Files.readAllBytes(file)
      Using.resource(RandomAccessFile(file.toFile, "rw"))(_.setLength(original.length - 1L))
      val _ = intercept[IOException](Journal.open(file))
      Files.write(file, original)
      val corrupt = original.clone()
      corrupt(corrupt.length / 2) = (corrupt(corrupt.length / 2) ^ 1).toByte
      Files.write(file, corrupt)
      val _ = intercept[IOException](Journal.open(file))
    }
  }
  test("unfinished exchanges and capture limits are explicitly unreplayable") {
    temporary { file =>
      capture(file) { w =>
        Using.resource(helloed(w, client)) { c =>
          c.request(execution())
        }
      }
      val summary = Journal.inspect(file)
      assert(!summary.replayable)
      assert(summary.reason.exists(_.raw.contains("incomplete")))
      val started = AtomicBoolean(false)
      val _       = intercept[IOException](Replay.run(
        Replay.Options(file),
        _ => { started.set(true); Replay.Target(Endpoint.Tcp("127.0.0.1", Port(1)), () => ()) }
      ))
      assert(!started.get())
    }
    temporary { file =>
      val frame   = execution("Ping", Array.ofDim[Byte](5))
      val maximum = (frame.length - 1).refine[Journal.FrameByteSize]
        .fold(message => fail(message), value => value)
      Using.resource(Journal.Writer(file, Journal.Header(profile, Journal.Limits(maxFrameBytes = maximum)))) {
        writer =>
          val connection = helloed(writer, client)
          val _          = intercept[IOException](connection.request(frame))
      }
      assert(!Journal.inspect(file).replayable)
    }
  }
  test("frame bounds include headers and lifecycle ordering is validated") {
    temporary { file =>
      Using.resource(Journal.Writer(file, Journal.Header(profile, Journal.Limits(maxEvents = 3)))) { writer =>
        val c = helloed(writer, client)
        c.request(execution()); c.response(response())
        val _ = intercept[IOException](c.close())
      }
      assert(!Journal.inspect(file).replayable)
    }
    temporary { file =>
      capture(file) { writer =>
        val _ = intercept[IOException](helloed(writer, client).response(response()))
      }
      assert(!Journal.inspect(file).replayable)
    }
  }
  test("replay rejects a different stored schema before starting a server") {
    temporary { file =>
      Using.resource(Journal.Writer(file, Journal.Header(profile, schema = ExecutionRPC.Schema.canonical + "changed")))(
        _ => ()
      )
      val started = AtomicBoolean(false)
      val _       = intercept[IOException] {
        Replay.run(
          Replay.Options(file),
          _ => {
            started.set(true)
            throw IllegalStateException("must not start")
          }
        )
      }
      assert(!started.get())
    }
  }

  test("the full schema counts against the archive byte budget before a file is published") {
    temporary { file =>
      val header = Journal.Header(profile, Journal.Limits(maxArchiveBytes = Journal.ArchiveByteSize(5000L)))
      val _      = intercept[IOException](Journal.Writer(file, header))
      assert(!Files.exists(file))
    }
  }

  test("stored requests must carry a normalised client field") {
    val maximum = Journal.Limits().maxFrameBytes
    val frame   = Journal.Frames.normalised(Journal.Kind.Request, execution(), maximum)
    Journal.Frames.validateNormalised(kind = Journal.Kind.Request, bytes = frame, maximum = maximum)
    val _ = intercept[IOException] {
      Journal.Frames.validateNormalised(kind = Journal.Kind.Response, bytes = frame, maximum = maximum)
    }
    frame(ExecutionRPC.RequestClientOffset) = 1
    Journal.Frames.validate(kind = Journal.Kind.Request, bytes = frame, maximum = maximum)
    val _ = intercept[IOException] {
      Journal.Frames.validateNormalised(kind = Journal.Kind.Request, bytes = frame, maximum = maximum)
    }
  }
}
