package net.kurobako.gemstone.isa.amdgpu

import VMDispatchMemory.*
import java.util.concurrent.ConcurrentHashMap
import net.kurobako.gemstone.vm.*

/** A dispatch's code: the dispatched program, and the functions its waves have called into. */
@SuppressWarnings(Array("scalafix:DisableSyntax.null"))
private class CodeSlices(
    val origin: CodeSlice,
    peers: PeerCode,
    mappings: Array[GlobalMapping],
    val globalRaces: GlobalRaceShadow | Null = null,
    local: VMCompiler = VMCompiler()
) {
  private val localSlices = ConcurrentHashMap[Int, Either[Fault, CodeSlice]]()
  private val peerSlices  = ConcurrentHashMap[(Long, Int), CodeSlice]()

  private def localAt(address: Long): Either[Fault, Option[CodeSlice]] =
    if (origin.indexOf(address).isDefined) Right(Some(origin))
    else local.functionRange(origin.program.source, address) match {
      case None                     => Right(None)
      case Some(range @ (start, _)) =>
        if (origin.program.instructionIndices.contains(start)) Right(None)
        else
          localSlices
            .computeIfAbsent(
              start,
              _ =>
                local.compileRange(origin.program.source, range)
                  .map(compiled => CodeSlice(compiled, compiled.jumpTable, origin.memory))
            )
            .map(Some(_))
    }

  private def peerAt(window: ProgramWindow, address: Long): Either[Fault, Option[CodeSlice]] =
    peers.resolve(window, address, origin.program.source).map(_.map { peer =>
      peerSlices.computeIfAbsent(
        (window.raw, peer.start),
        _ =>
          CodeSlice(
            peer.kernel,
            peer.kernel.jumpTable,
            origin.memory.inCode(peer.kernel.source, peer.mappings ++ mappings)
          )
      )
    })

  /** The code holding `address`. */
  def at(address: Long): Either[Fault, Option[CodeSlice]] =
    if (origin.contains(address)) localAt(address)
    else origin.memory.codeWindows.program(address) match {
      case None         => Right(None)
      case Some(window) => peerAt(window, address).map(_.filter(_.contains(address)))
    }
}
