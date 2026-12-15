package sbt

import java.nio.file.Path
import sbt.Keys.*

final class StablePathFile(id0: String, path0: Path)
    extends xsbti.BasicVirtualFileRef(id0) with xsbti.PathBasedFile {
  def toPath: Path                 = path0
  def contentHash: Long            = 0L
  def contentHashStr: String       = "0"
  def sizeBytes: Long              = 0L
  def input(): java.io.InputStream = java.nio.file.Files.newInputStream(path0)
}

object StableSemanticdb {
  private def stable(root: Path, target: Path): xsbti.VirtualFile = {
    val absolute = if (target.isAbsolute) target.normalize else root.resolve(target).normalize
    new StablePathFile(root.relativize(absolute).toString, absolute)
  }

  val settings: Seq[Setting[?]] = Seq(
    Compile / semanticdbTargetRootVF :=
      Def.uncached(
        stable((LocalRootProject / baseDirectory).value.toPath, (Compile / semanticdbTargetRoot).value.toPath)
      ),
    Test / semanticdbTargetRootVF :=
      Def.uncached(
        stable((LocalRootProject / baseDirectory).value.toPath, (Test / semanticdbTargetRoot).value.toPath)
      )
  )
}
