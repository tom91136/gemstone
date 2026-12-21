package net.kurobako.gemstone.server.recording

import java.io.DataOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.locks.ReentrantLock
import java.util.zip.CRC32
import net.kurobako.gemstone.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.concurrent.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.rpc.*
import net.kurobako.gemstone.server.*
import net.kurobako.gemstone.server.protocol.*
import scala.collection.mutable
import scala.util.Using
import scala.util.control.NonFatal
import upickle.default.ReadWriter
import upickle.default.readBinary
import upickle.default.writeBinary
import upickle.implicits.key

/** Bounded MessagePack RPC archives. Client identities are normalised; application payloads remain sensitive data.
  * Record checksums detect accidental corruption; they are not security boundaries.
  */
object Journal {
  private val Format                 = "gemstone-rpc-journal"
  private val Version                = 6
  private val RecordFramingBytes     = 8L
  private val RecordOverheadBytes    = 4096
  private val FrameOverheadBytes     = 4096
  private val MetadataRecordLimit    = 4096
  private val HeaderRecordLimit      = ExecutionRPC.MaximumSchemaBytes.raw + MetadataRecordLimit
  private val FooterReserve          = MetadataRecordLimit.toLong + RecordFramingBytes
  private val FailureReasonMaxLength = 512

  inline val MaximumFrameBytes   = 2147479551
  inline val MinimumArchiveBytes = 4104L

  type RecordedClientId = RecordedClientId.Type
  object RecordedClientId extends PositiveId

  type RecordedConnectionId = RecordedConnectionId.Type
  object RecordedConnectionId extends PositiveId

  type EventId = EventId.Type
  object EventId extends Newtype[Long >= 0] {
    extension (id: EventId) def next: EventId = apply(id.unwrap + 1L)
  }

  type FailureReason = FailureReason.Type
  object FailureReason extends Newtype[String] {
    override protected def violation(value: String): Option[NonEmpty[String]] =
      Option.unless[NonEmpty[String]](
        value.nonEmpty && value.length <= FailureReasonMaxLength && !value.contains('\u0000')
      )("failure reason must be nonempty, NUL-free and at most 512 characters")
  }

  type FrameByteSize = FrameByteSize.Type
  object FrameByteSize extends Newtype[Int in 1 ~ MaximumFrameBytes.type]

  type ArchiveByteSize = ArchiveByteSize.Type
  object ArchiveByteSize extends Newtype[Long > MinimumArchiveBytes.type]

  case class Limits(
      maxFrameBytes: FrameByteSize = (ExecutionRPC.MaximumPayload.raw + FrameOverheadBytes).unsafe[FrameByteSize],
      maxArchiveBytes: ArchiveByteSize = ArchiveByteSize(8589934592L),
      maxEvents: Int > 0 = 1000000
  )
  case class ExecutionProfile(
      maxInstructions: Long > 0,
      parallelism: Int > 0
  )
  case class Header(
      executionProfile: ExecutionProfile,
      limits: Limits = Limits(),
      schema: String = ExecutionRPC.Schema.canonical
  )
  enum Kind(val code: Int, val hasFrame: Boolean) derives CanEqual {
    case Request         extends Kind(1, hasFrame = true)
    case Response        extends Kind(2, hasFrame = true)
    case ConnectionClose extends Kind(3, hasFrame = false)
    case ClientClose     extends Kind(4, hasFrame = false)
    case Hello           extends Kind(5, hasFrame = true)
  }
  case class Event(
      sequence: EventId,
      kind: Kind,
      client: RecordedClientId,
      connection: Option[RecordedConnectionId]
  )
  case class Summary(
      header: Header,
      events: Int >= 0,
      frames: Int >= 0,
      storedBytes: Long > 0,
      replayable: Boolean,
      reason: Option[FailureReason]
  )

  object Frames {
    def normalised(
        kind: Kind,
        bytes: Array[Byte],
        maximum: FrameByteSize
    ): Array[Byte] = {
      validate(kind = kind, bytes = bytes, maximum = maximum)
      if (kind != Kind.Request) bytes
      else {
        val result = bytes.clone()
        ByteBuffer.wrap(result).putLong(ExecutionRPC.RequestClientOffset, 0L)
        result
      }
    }

    def validate(kind: Kind, bytes: Array[Byte], maximum: FrameByteSize): Unit = {
      if (bytes.length > maximum.raw) throw IOException("RPC journal: frame exceeds archive bounds")
      kind match {
        case Kind.Hello =>
          if (bytes.length != java.lang.Long.BYTES) throw IOException("RPC journal: hello frame is not a reserved base")
        case Kind.Request | Kind.Response =>
          Frame.validatePrefix(bytes, bytes.length.toLong)
          val expectedMagic = if (kind == Kind.Request) ExecutionRPC.RequestMagic else ExecutionRPC.ResponseMagic
          if (Frame.magic(bytes) != expectedMagic) throw IOException("RPC journal: frame kind/magic differ")
        case Kind.ConnectionClose | Kind.ClientClose =>
          throw IOException("RPC journal: event has no frame")
      }
    }

    def validateNormalised(kind: Kind, bytes: Array[Byte], maximum: FrameByteSize): Unit = {
      validate(kind = kind, bytes = bytes, maximum = maximum)
      if (kind == Kind.Request && ByteBuffer.wrap(bytes).getLong(ExecutionRPC.RequestClientOffset) != 0L)
        throw IOException("RPC journal: request client is not normalised")
    }
  }

  private sealed trait Record derives ReadWriter
  @key("header")
  private case class HeaderRecord(
      format: String,
      version: Int,
      schema: String,
      maxFrameBytes: Int,
      maxArchiveBytes: Long,
      maxEvents: Int,
      executionProfile: ExecutionProfileRecord
  ) extends Record derives ReadWriter
  private case class HeaderVersion(format: String, version: Int) derives ReadWriter
  private case class ExecutionProfileRecord(maxInstructions: Long, parallelism: Int) derives ReadWriter
  @key("event")
  private case class EventRecord(
      sequence: Long,
      kind: Int,
      client: Long,
      connection: Long,
      frame: Option[Array[Byte]]
  ) extends Record derives ReadWriter
  @key("footer")
  private case class FooterRecord(
      events: Int,
      frames: Int,
      replayable: Boolean,
      reason: Option[String]
  ) extends Record derives ReadWriter

  private case class RecordLocation(
      offset: Long,
      payloadBytes: Int
  )
  private case class ConnectionState(
      client: RecordedClientId,
      requestPending: Boolean = false,
      closed: Boolean = false,
      hello: Boolean = false
  )

  private def failureReason(raw: String): FailureReason =
    raw.refine[FailureReason].fold(message => invalid(s"invalid failure reason: $message"), value => value)

  private def invalid(message: String): Nothing                 = throw IOException(s"RPC journal: $message")
  private def ensure(condition: Boolean, message: String): Unit = if (!condition) invalid(message)
  private def crc32(bytes: Array[Byte]): Long                   = {
    val checksum = CRC32()
    checksum.update(bytes)
    checksum.getValue
  }
  private def encode(record: Record): Array[Byte] = writeBinary(record)
  private def decode(bytes: Array[Byte]): Record  =
    try readBinary[Record](bytes)
    catch { case NonFatal(error) => throw IOException("RPC journal: invalid MessagePack record", error) }

  private def writeRecord(output: DataOutputStream, bytes: Array[Byte]): Long = {
    output.writeInt(bytes.length)
    output.write(bytes)
    output.writeInt(crc32(bytes).toInt)
    bytes.length.toLong + RecordFramingBytes
  }

  private def readRecordBytes(
      input: RandomAccessFile,
      maximumPayloadBytes: Int
  ): Option[(RecordLocation, Array[Byte])] = {
    val offset    = input.getFilePointer
    val remaining = input.length() - offset
    if (remaining == 0L) None
    else {
      ensure(remaining >= RecordFramingBytes, "incomplete record framing")
      val size = input.readInt()
      ensure(size > 0 && size <= maximumPayloadBytes, "record exceeds its byte limit")
      ensure(size.toLong + 4L <= input.length() - input.getFilePointer, "incomplete record payload")
      val bytes = Array.ofDim[Byte](size)
      input.readFully(bytes)
      val expected = Integer.toUnsignedLong(input.readInt())
      ensure(crc32(bytes) == expected, "record checksum differs")
      Some(RecordLocation(offset, size) -> bytes)
    }
  }

  private def readRecord(
      input: RandomAccessFile,
      maximumPayloadBytes: Int
  ): Option[(RecordLocation, Record)] =
    readRecordBytes(input, maximumPayloadBytes).map((location, bytes) => location -> decode(bytes))

  object Writer {
    def apply(file: Path, header: Header): Writer = {
      Option(file.getParent).foreach(Files.createDirectories(_))
      try Files.createFile(file)
      catch { case _: FileAlreadyExistsException => invalid(s"capture already exists: ${file.getFileName}") }
      // Ownership transfers to Writer on success, so a lexical Using scope cannot close this stream here.
      val output = try {
        PrivateFile.restrict(file)
        DataOutputStream(Files.newOutputStream(file))
      } catch {
        case NonFatal(error) =>
          try { val _ = Files.deleteIfExists(file) }
          catch { case NonFatal(deleteError) => error.addSuppressed(deleteError) }
          throw error
      }
      try new Writer(header, output)
      catch {
        case NonFatal(error) =>
          try output.close()
          catch { case NonFatal(closeError) => error.addSuppressed(closeError) }
          try { val _ = Files.deleteIfExists(file) }
          catch { case NonFatal(deleteError) => error.addSuppressed(deleteError) }
          throw error
      }
    }
  }

  /** Tracks protocol exchange shape, not backend thread scheduling or instruction-level execution. */
  private class Order {
    private val connections        = mutable.Map.empty[RecordedConnectionId, ConnectionState]
    private val closedClients      = mutable.Set.empty[RecordedClientId]
    def accept(event: Event): Unit =
      if (event.kind == Kind.ClientClose) {
        ensure(event.connection.isEmpty && !closedClients(event.client), "duplicate or malformed client close")
        closedClients += event.client
      } else {
        val connection = event.connection.getOrElse(invalid("event has no connection identity"))
        val previous   = connections.getOrElse(connection, ConnectionState(event.client))
        ensure(previous.client == event.client && !previous.closed, "connection changed client or was already closed")
        val next = event.kind match {
          case Kind.Hello =>
            ensure(
              !closedClients(event.client) && !previous.hello && !previous.requestPending,
              "hello is not the first event of its connection"
            )
            previous.copy(hello = true)
          case Kind.Request =>
            ensure(
              !closedClients(event.client) && previous.hello && !previous.requestPending,
              "request before hello or while another request is pending"
            )
            previous.copy(requestPending = true)
          case Kind.Response =>
            ensure(previous.requestPending, "response has no request")
            previous.copy(requestPending = false)
          case Kind.ConnectionClose => previous.copy(closed = true)
          case Kind.ClientClose     => previous
        }
        connections.update(connection, next)
      }
    def complete: Boolean =
      connections.values.view.forall(state => state.closed && state.hello && !state.requestPending)
  }

  // Archive state advances monotonically behind Writer's lock.
  class Writer private (val header: Header, output: DataOutputStream) extends AutoCloseable {
    private val lock    = ReentrantLock()
    private val clients = mutable.Map.empty[ClientId, RecordedClientId]
    private val order   = Order()
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    private var nextClient = RecordedClientId(1L)
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    private var nextConnection = RecordedConnectionId(1L)
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    private var sequence = EventId(0L)
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    private var frames: Int >= 0 = 0
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    private var written = 0L
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    private var closed = false
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    private var failure = Option.empty[FailureReason]

    private val encodedHeader = encode(HeaderRecord(
      Format,
      Version,
      header.schema,
      header.limits.maxFrameBytes.raw,
      header.limits.maxArchiveBytes.raw,
      header.limits.maxEvents,
      ExecutionProfileRecord(header.executionProfile.maxInstructions, header.executionProfile.parallelism)
    ))
    ensure(encodedHeader.length <= HeaderRecordLimit, "archive header exceeds its byte limit")
    ensure(
      encodedHeader.length.toLong + RecordFramingBytes + FooterReserve <= header.limits.maxArchiveBytes.raw,
      "archive byte limit cannot hold its header and footer"
    )
    written = Math.addExact(written, writeRecord(output, encodedHeader))

    private def recorded(client: ClientId): RecordedClientId = clients.getOrElseUpdate(
      client, {
        val id = nextClient
        nextClient = nextClient.next
        id
      }
    )
    def connection(client: ClientId): Connection = lock.withLock {
      ensure(!closed, "capture is closed")
      val id = nextConnection
      nextConnection = nextConnection.next
      Connection(this, recorded(client), id)
    }
    def clientClosed(client: ClientId): Unit = lock.withLock {
      clients.get(client).foreach(append(Kind.ClientClose, _, None, Array.emptyByteArray))
    }
    def markUnreplayable(reason: String): Unit = lock.withLock {
      if (failure.isEmpty) {
        val sanitised = reason.filterNot(_ == '\u0000').take(FailureReasonMaxLength)
        val detail    = Option.when(sanitised.nonEmpty)(sanitised).getOrElse("unspecified recording failure")
        failure = Some(failureReason(detail))
      }
    }
    private[Journal] def append(
        kind: Kind,
        client: RecordedClientId,
        connection: Option[RecordedConnectionId],
        bytes: Array[Byte]
    ): Unit =
      lock.withLock {
        ensure(!closed, "capture is closed")
        try {
          ensure(sequence.raw < header.limits.maxEvents, "event limit exceeded")
          val frame   = Option.when(kind.hasFrame)(Journal.Frames.normalised(kind, bytes, header.limits.maxFrameBytes))
          val eventId = sequence
          val record  = encode(EventRecord(
            eventId.raw,
            kind.code,
            client.raw,
            connection.fold(0L)(_.raw),
            frame
          ))
          val encodedBytes = record.length.toLong + RecordFramingBytes
          ensure(
            encodedBytes <= header.limits.maxArchiveBytes.raw - written - FooterReserve,
            "archive byte limit exceeded"
          )
          val event = Event(eventId, kind, client, connection)
          order.accept(event)
          written = Math.addExact(written, writeRecord(output, record))
          if (kind.hasFrame) frames += 1
          sequence = sequence.next
        } catch {
          case error: Exception =>
            markUnreplayable("capture failed before all events could be written")
            throw error
        }
      }
    override def close(): Unit = lock.withLock {
      if (!closed) {
        closed = true
        if (!order.complete && failure.isEmpty)
          failure = Some(FailureReason("capture ended with an open or incomplete exchange"))
        Using.resource(output) { output =>
          val footer =
            encode(FooterRecord(Math.toIntExact(sequence.raw), frames, failure.isEmpty, failure.map(_.raw)))
          ensure(footer.length <= MetadataRecordLimit, "archive footer exceeds its byte limit")
          ensure(
            footer.length.toLong + RecordFramingBytes <= header.limits.maxArchiveBytes.raw - written,
            "archive byte limit exceeded by footer"
          )
          written = Math.addExact(written, writeRecord(output, footer))
          output.flush()
        }
      }
    }
  }

  object Connection {
    def apply(writer: Writer, client: RecordedClientId, id: RecordedConnectionId): Connection =
      new Connection(writer, client, id)
  }

  /** One connection's request/response/close lifecycle, driven by its connection thread. */
  class Connection private (
      writer: Writer,
      val client: RecordedClientId,
      val id: RecordedConnectionId
  ) extends AutoCloseable {
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    private var started = false
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    private var closed          = false
    def hello(base: Long): Unit = {
      writer.append(Kind.Hello, client, Some(id), ByteBuffer.allocate(java.lang.Long.BYTES).putLong(base).array())
      started = true
    }
    def request(frame: Array[Byte]): Unit  = { writer.append(Kind.Request, client, Some(id), frame); started = true }
    def response(frame: Array[Byte]): Unit = writer.append(Kind.Response, client, Some(id), frame)
    override def close(): Unit             =
      if (!closed) {
        closed = true
        if (started) writer.append(Kind.ConnectionClose, client, Some(id), Array.emptyByteArray)
      }
  }

  // a companion factory would expose the private RecordLocation its constructor takes
  @SuppressWarnings(Array("scalafix:QualifiedPrivate.companion-factory"))
  class Reader private[Journal] (
      input: RandomAccessFile,
      val summary: Summary,
      val events: Vec[Event],
      locations: Map[EventId, RecordLocation]
  ) extends AutoCloseable {
    private val lock = ReentrantLock()
    // each call decodes a fresh copy from the archive
    @SuppressWarnings(Array("scalafix:MutableExposure"))
    def frame(event: Event): Array[Byte] = lock.withLock {
      ensure(event.kind.hasFrame, "event has no frame")
      val location = locations.getOrElse(event.sequence, invalid("missing frame record"))
      input.seek(location.offset)
      readRecord(
        input,
        summary.header.limits.maxFrameBytes.raw + RecordOverheadBytes
      ) match {
        case Some((_, EventRecord(sequence, kind, client, connection, Some(frame)))) =>
          ensure(
            sequence == event.sequence.raw && kind == event.kind.code && client == event.client.raw &&
              connection == event.connection.fold(0L)(_.raw),
            "event changed after archive verification"
          )
          Journal.Frames.validateNormalised(
            kind = event.kind,
            bytes = frame,
            maximum = summary.header.limits.maxFrameBytes
          )
          frame
        case _ => invalid("frame record changed after archive verification")
      }
    }
    override def close(): Unit = input.close()
  }

  // Parse one bounded MessagePack record at a time and retain only event metadata and file locations.
  def open(file: Path, limits: Limits = Limits()): Reader = {
    val input = RandomAccessFile(file.toFile, "r")
    // Ownership transfers to Reader after validation; failures close the untransferred handle below.
    try {
      ensure(input.length() <= limits.maxArchiveBytes.raw, "archive exceeds reader byte limit")
      val header                       = readHeader(input, limits)
      val (events, locations, summary) = readEvents(input, header)
      Reader(input, summary, events, locations)
    } catch {
      case error: IOException              => closeAfterFailure(input, error)
      case error: IllegalArgumentException =>
        closeAfterFailure(input, IOException("RPC journal: invalid archive header", error))
      case error: ArithmeticException =>
        closeAfterFailure(input, IOException("RPC journal: invalid archive limits", error))
      case NonFatal(error) => closeAfterFailure(input, error)
    }
  }

  private def readHeader(input: RandomAccessFile, limits: Limits): Header = {
    val (_, bytes) =
      readRecordBytes(input, HeaderRecordLimit).getOrElse(invalid("archive does not start with a header"))
    val versioned =
      try readBinary[HeaderVersion](bytes)
      catch { case NonFatal(_) => invalid("archive does not start with a header") }
    ensure(
      versioned.format == Format && versioned.version == Version,
      s"unknown archive format/version: archive ${versioned.format} version ${versioned.version}, supported $Format version $Version"
    )
    val headerRecord = decode(bytes) match {
      case value: HeaderRecord => value
      case _                   => invalid("archive does not start with a header")
    }
    val maxFrameBytes = headerRecord.maxFrameBytes.refine[FrameByteSize]
      .fold(message => invalid(s"invalid frame byte limit: $message"), value => value)
    val maxArchiveBytes = headerRecord.maxArchiveBytes.refine[ArchiveByteSize]
      .fold(message => invalid(s"invalid archive byte limit: $message"), value => value)
    val maxEvents = headerRecord.maxEvents.refine[Int > 0]
      .fold(message => invalid(s"invalid event limit: $message"), value => value)
    val declared = Limits(maxFrameBytes, maxArchiveBytes, maxEvents)
    ensure(
      declared.maxFrameBytes.raw <= limits.maxFrameBytes.raw &&
        declared.maxArchiveBytes.raw <= limits.maxArchiveBytes.raw &&
        declared.maxEvents <= limits.maxEvents,
      "archive limits exceed reader limits"
    )
    ensure(input.length() <= declared.maxArchiveBytes.raw, "archive exceeds its declared byte limit")
    val maxInstructions = headerRecord.executionProfile.maxInstructions.refine[Long > 0]
      .fold(message => invalid(s"invalid maximum instruction count: $message"), value => value)
    val parallelism = headerRecord.executionProfile.parallelism.refine[Int > 0]
      .fold(message => invalid(s"invalid execution parallelism: $message"), value => value)
    Header(ExecutionProfile(maxInstructions, parallelism), declared, headerRecord.schema)
  }

  private def readEvents(
      input: RandomAccessFile,
      header: Header
  ): (Vec[Event], Map[EventId, RecordLocation], Summary) = {
    val events      = Vec.newBuilder[Event]
    val locations   = mutable.Map.empty[EventId, RecordLocation]
    val order       = Order()
    val declared    = header.limits
    val recordLimit = declared.maxFrameBytes.raw + RecordOverheadBytes
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    var count: Int >= 0 = 0
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    var frames: Int >= 0 = 0
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    var summary = Option.empty[Summary]
    while (summary.isEmpty)
      readRecord(input, math.max(recordLimit, MetadataRecordLimit)) match {
        case Some((location, EventRecord(sequence, code, client, connection, frame))) =>
          ensure(count < declared.maxEvents, "too many events")
          val kind = Kind.values.find(_.code == code).getOrElse(invalid("unknown event kind"))
          ensure(sequence == count.toLong, "event sequence is not contiguous")
          ensure(frame.nonEmpty == kind.hasFrame, "event frame does not match its kind")
          frame.foreach(bytes =>
            Journal.Frames.validateNormalised(kind = kind, bytes = bytes, maximum = declared.maxFrameBytes)
          )
          val eventId = sequence.refine[EventId]
            .fold(message => invalid(s"invalid event identity: $message"), value => value)
          val clientId = client.refine[RecordedClientId]
            .fold(message => invalid(s"invalid client identity: $message"), value => value)
          val connectionId = if (kind == Kind.ClientClose) {
            ensure(connection == 0L, "client close has a connection identity")
            None
          } else Some(connection.refine[RecordedConnectionId]
            .fold(message => invalid(s"invalid connection identity: $message"), value => value))
          val event = Event(eventId, kind, clientId, connectionId)
          order.accept(event)
          if (kind.hasFrame) { frames += 1; locations.update(eventId, location) }
          events += event
          count += 1
        case Some((location, FooterRecord(expectedEvents, expectedFrames, replayable, reason))) =>
          ensure(location.payloadBytes <= MetadataRecordLimit, "archive footer exceeds its byte limit")
          ensure(expectedEvents == count.raw && expectedFrames == frames.raw, "footer totals differ")
          val failure: Option[FailureReason] = reason.map(failureReason(_))
          ensure(replayable == failure.isEmpty, "footer status and reason differ")
          ensure(input.getFilePointer == input.length(), "bytes follow archive footer")
          ensure(
            !replayable || (order.complete && failure.isEmpty),
            "replayable footer describes incomplete exchanges"
          )
          val storedBytes = input.length().refine[Long > 0]
            .fold(message => invalid(s"invalid archive size: $message"), value => value)
          summary = Some(Summary(
            header,
            count,
            frames,
            storedBytes,
            replayable,
            failure
          ))
        case Some((_, HeaderRecord(_, _, _, _, _, _, _))) => invalid("duplicate archive header")
        case None                                         => invalid("incomplete archive/footer")
      }
    (events.result(), locations.toMap, summary.getOrElse(invalid("archive footer is absent")))
  }

  private def closeAfterFailure(input: RandomAccessFile, error: Throwable): Nothing =
    Using.resource(input)(_ => throw error)

  def inspect(file: Path, limits: Limits = Limits()): Summary =
    Using.resource(open(file, limits))(_.summary)
}
