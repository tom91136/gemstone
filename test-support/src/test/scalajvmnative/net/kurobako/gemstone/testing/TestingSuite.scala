package net.kurobako.gemstone.testing

import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.atomic.AtomicReference
import scala.concurrent.duration.*

class TestingSuite extends Suite {
  private def shellExecutable: String = if (host.windows) "powershell" else "/bin/sh"

  private def shell(script: String): Seq[String] =
    if (host.windows)
      Seq(
        shellExecutable,
        "-NoProfile",
        "-NonInteractive",
        "-EncodedCommand",
        java.util.Base64.getEncoder.encodeToString(
          script.getBytes(java.nio.charset.StandardCharsets.UTF_16LE)
        )
      )
    else Seq(shellExecutable, "-c", script)

  test("processes keep exit status, both streams, environment changes and working directory") {
    files.temporary { root =>
      val script =
        if (host.windows)
          "[Console]::Out.Write(\"${env:SET}:$($PWD.Path):<$env:HOME>\"); " +
            "[Console]::Error.Write('diagnostic'); exit 7"
        else "printf '%s:%s:<%s>' \"$SET\" \"$PWD\" \"$HOME\"; printf 'diagnostic' >&2; exit 7"
      val result = process.run(shell(script), root, Map("SET" -> "hello"), Set("HOME"), 5.seconds)
      assertEquals((result.exit, result.stdout, result.stderr), (7, s"hello:$root:<>", "diagnostic"))
    }
  }

  test("timeouts terminate the process and NUL arguments are rejected before starting one") {
    files.temporary { root =>
      val script =
        if (host.windows) "[Console]::Out.Write('started'); [Console]::Out.Flush(); Start-Sleep -Seconds 30"
        else "printf 'started'; exec sleep 30"
      val result = process.run(shell(script), root, Map.empty, Set.empty, 1.second)
      assertEquals((result.exit, result.stdout), (-1, "started"))
      assert(result.stderr.contains("timed out"), result.stderr)
      val _ = intercept[IllegalArgumentException](
        process.run(Seq(shellExecutable, "bad\u0000argument"), root, Map.empty, Set.empty, 5.seconds)
      )
    }
  }

  test("temporary directories are removed with nested files after a failing body") {
    val path    = AtomicReference(Option.empty[Path])
    val failure = IllegalStateException("fixture failed")
    assertEquals(
      intercept[IllegalStateException](files.temporary { root =>
        path.set(Some(root))
        val _ = files.write(root, "nested/example.txt", "value")
        assertEquals(files.snapshot(root), Map("nested/example.txt" -> "value"))
        throw failure
      }),
      failure
    )
    assert(path.get().exists(!Files.exists(_)))
  }
}
