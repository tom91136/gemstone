package net.kurobako.gemstone.explorer

import munit.Location
import net.kurobako.gemstone.collection.*

def hexBytes(text: String): Vec[Byte] = Hex.parse(text).toOption.get

def entry(model: Model, target: Option[String], mnemonic: String)(using Location): View.Entry =
  model.entries(target).find(_.mnemonic == mnemonic).getOrElse(munit.Assertions.fail(s"missing $mnemonic"))

def sandbox(program: SandboxProgram)(using Location): SandboxRun =
  SandboxRunner.run(program).fold(
    failure => munit.Assertions.fail(s"${failure.programPage}: ${failure.detail}"),
    identity
  )

extension (model: Model) {

  /** The definitions of `form`'s instances; empty where it has none. */
  def describe(entry: View.Entry, form: View.Form): Vec[Described] = model.semantics(entry, form).getOrElse(Vec.empty)

  /** Why `form` has no definition; the form must have none. */
  def unavailable(entry: View.Entry, form: View.Form): Unavailable =
    model.semantics(
      entry,
      form
    ).swap.getOrElse(throw IllegalStateException(s"${entry.mnemonic} ${form.name} is described"))
}
