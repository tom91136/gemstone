package net.kurobako.gemstone.isa.check

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.amdgpu.GlobalMemory
import net.kurobako.gemstone.isa.amdgpu.LocalMemory
import net.kurobako.gemstone.isa.nvidia.Machine as NvidiaMachine
import net.kurobako.gemstone.isa.nvidia.VMAddressSpace
import net.kurobako.gemstone.semantics.Space
import net.kurobako.gemstone.semantics.render.*

/** Each ISA's loads and stores of global memory as the machine's plain accesses of [[Space.Global]]: whole bytes by
  * 64-bit address, little-endian, which [[Rejection]] admits and a solver encodes as one array both sequences of a
  * proof share. AMDGPU LDS and SASS shared memory are the same as [[Space.Shared]], by 32-bit offset within an
  * allocation, and SASS local memory is [[Space.Local]], by the address the definition computes. A SASS generic access
  * reaches one of the three by its address: the shared window, the lane's local window, or else global memory, where
  * the two windows are 16 MiB from the bases [[SharedWindow]] and [[LocalWindow]] name. Every other access of memory
  * stays as its ISA renders it, and so stays refused, as does a definition that both loads and stores, an update in
  * place that other lanes may race with, and a SASS definition of more than one access, which execution aligns as one
  * where the definition renders one per element.
  */
object GlobalAccess {
  private val amdgpu  = classOf[GlobalMemory].getName
  private val lds     = classOf[LocalMemory].getName
  private val nvidia  = NvidiaMachine.memoryContext._1
  private val Sized   = "(load|store)(8|16|32|64)".r
  private val Aligned = "(alignLoad|alignStore)(Global|Shared|Local)".r
  private val global  = RenderMachine.space(Space.Global)
  private val shared  = RenderMachine.space(Space.Shared)
  private val local   = RenderMachine.space(Space.Local)

  /** The generic addresses of the shared and local windows' first bytes, multiples of [[WindowBytes]]. */
  val SharedWindow = "shared_window"
  val LocalWindow  = "local_window"

  /** The address the local window's first byte has among those local definitions compute, which the target fixes. */
  val LocalOrigin = "local_origin"

  val WindowBytes: Long = 1L << 24

  private def displaced(address: Term, window: String): Term = Term.Binary("-", address, Term.Variable(window))

  private def within(address: Term, window: String): Term = Term.Binary(
    "==",
    Term.Binary("&", displaced(address, window), Term.Literal(-WindowBytes)),
    Term.Literal(0L)
  )

  private def offset(address: Term, window: String): Term =
    Term.Binary("&", displaced(address, window), Term.Literal(WindowBytes - 1))

  /** `access` of the space and address there that generic `address` reaches, in each case of its window tests. */
  private def split(address: Term)(access: (Term, Term) => Term)(choose: (Term, Term, Term) => Term): Term = choose(
    within(address, SharedWindow),
    access(shared, offset(address, SharedWindow)),
    choose(
      within(address, LocalWindow),
      access(local, Term.Binary("+", Term.Variable(LocalOrigin), offset(address, LocalWindow))),
      access(global, address)
    )
  )

  private def bytes(tpe: Type): Boolean = tpe match {
    case Type.Integer(width, false) => width % 8 == 0
    case _                          => false
  }

  private def load(space: Term, tpe: Type, address: Term): Term = Term.context(
    RenderMachine.Machine,
    MachineCall("load", Vec(tpe), Vec((space, None), (plain(address), Some(RenderMachine.Word)))),
    Some(tpe)
  )

  private def store(space: Term, tpe: Type, address: Term, value: Term): Term = Term.context(
    RenderMachine.Machine,
    MachineCall(
      "store",
      Vec(tpe),
      Vec((space, None), (plain(address), Some(RenderMachine.Word)), (plain(value), Some(tpe)))
    ),
    None,
    effect = true
  )

  private def window(address: Term): Term = Term.Binary("-", address, Term.Literal(VMAddressSpace.SharedBase))

  private def space(owner: String): Term = if (owner == lds) shared else global

  private def width(bytes: Term): Term = bytes match {
    case Term.Call(_, Vec(literal @ Term.Literal(_))) => literal
    case other                                        => other
  }

  private def aligned(check: String, space: Term, address: Term, bytes: Term): Term = Term.context(
    RenderMachine.Machine,
    MachineCall(check, Vec.empty, Vec((space, None), (plain(address), Some(RenderMachine.Word)), (width(bytes), None))),
    None,
    effect = true
  )

  private def guarded(condition: Term, taken: Term, otherwise: Term): Term = Term.When(
    Term.Literal(1L),
    Vec(
      Term.Step("", Term.When(condition, Vec(Term.Step("", taken)))),
      Term.Step("", Term.When(Term.Unary("!", condition), Vec(Term.Step("", otherwise))))
    )
  )

  private def plain(term: Term): Term = term match {
    case Term.Context(contextType = `nvidia`, method = "load", typeArguments = Vec(tpe), arguments = Vec(address))
        if bytes(tpe) => split(address)(load(_, tpe, _))(Term.Select(_, _, _))
    case Term.Context(
          contextType = `nvidia`,
          method = "store",
          typeArguments = Vec(tpe),
          arguments = Vec(address, value)
        ) if bytes(tpe) => split(address)(store(_, tpe, _, value))(guarded)
    case Term.Context(
          contextType = `nvidia`,
          method = check @ ("alignLoad" | "alignStore"),
          arguments = Vec(address, bytes)
        ) => split(address)(aligned(check, _, _, bytes))(guarded)
    case Term.Context(
          contextType = owner @ (`amdgpu` | `lds`),
          method = Sized("load", width),
          arguments = Vec(address)
        ) =>
      load(space(owner), Type.unsigned(width.toInt.unsafe[Int in 1 ~ 64]), address)
    case Term.Context(
          contextType = owner @ (`amdgpu` | `lds`),
          method = Sized("store", width),
          arguments = Vec(address, value)
        ) => store(space(owner), Type.unsigned(width.toInt.unsafe[Int in 1 ~ 64]), address, value)
    case Term.Context(contextType = `nvidia`, method = "loadGlobal", typeArguments = Vec(tpe), arguments = Vec(address))
        if bytes(tpe) => load(global, tpe, address)
    case Term.Context(
          contextType = `nvidia`,
          method = "storeGlobal",
          typeArguments = Vec(tpe),
          arguments = Vec(address, value)
        ) if bytes(tpe) => store(global, tpe, address, value)
    case Term.Context(contextType = `nvidia`, method = "loadShared", typeArguments = Vec(tpe), arguments = Vec(address))
        if bytes(tpe) => load(shared, tpe, window(address))
    case Term.Context(
          contextType = `nvidia`,
          method = "storeShared",
          typeArguments = Vec(tpe),
          arguments = Vec(address, value)
        ) if bytes(tpe) => store(shared, tpe, window(address), value)
    case Term.Context(contextType = `nvidia`, method = "loadLocal", typeArguments = Vec(tpe), arguments = Vec(address))
        if bytes(tpe) => load(local, tpe, address)
    case Term.Context(
          contextType = `nvidia`,
          method = "storeLocal",
          typeArguments = Vec(tpe),
          arguments = Vec(address, value)
        ) if bytes(tpe) => store(local, tpe, address, value)
    case Term.Context(contextType = `nvidia`, method = Aligned(check, suffix), arguments = Vec(address, bytes)) =>
      val (memory, offset) = suffix match {
        case "Shared" => (shared, window(address))
        case "Local"  => (local, address)
        case _        => (global, address)
      }
      aligned(check, memory, offset, bytes)
    case other => other.mapChildren(plain(_))
  }

  private def terms(definition: Definition): Vec[Term] = Rejection.roots(definition).flatMap(Rejection.terms(_))

  private def machine(method: String)(term: Term): Boolean = term match {
    case Term.Context(contextType = owner, method = called) =>
      owner == RenderMachine.Machine.contextType && called == method
    case _ => false
  }

  /** `definition` with its global accesses plain, and the contexts it then reaches, or as it is where they are not
    * accesses a proof can take.
    */
  def plain(definition: Definition): Definition = {
    val requirements = definition.requirements.map(plain(_))
    val body         = definition.body.map(statement => statement.copy(term = plain(statement.term)))
    val results      = definition.results.map((name, tpe, value) => (name, tpe, plain(value)))
    val reached      = (requirements ++ body.map(_.term) ++ results.map(_._3)).flatMap(_.contexts).distinct
    val memories     = Set(amdgpu, lds, nvidia, RenderMachine.Machine.contextType)
    val known        = definition.contexts.map(context => (context.name, context.tpe))
    val made         = definition.copy(
      contexts = known.filter(context => !memories(context._2) || reached.contains(context)) ++
        reached.filter(context => memories(context._2) && !known.contains(context)),
      requirements = requirements,
      body = body,
      results = results
    )
    if (!(loads(made) && terms(made).exists(machine("store")))) made else definition
  }

  /** Whether `definition` loads or stores memory through the machine's plain accesses. */
  def accesses(definition: Definition): Boolean =
    definition.contexts.exists(_.tpe == RenderMachine.Machine.contextType)

  /** Whether `definition` accesses [[Space.Shared]] through the machine's plain accesses. */
  def shares(definition: Definition): Boolean = terms(definition).exists {
    case Term.Context(contextType = owner, arguments = arguments) =>
      owner == RenderMachine.Machine.contextType && arguments.headOption.contains(shared)
    case _ => false
  }

  /** Whether `definition` accesses memory by generic address. */
  def splits(definition: Definition): Boolean = generics(definition).nonEmpty

  /** The generic addresses `definition` tests against the windows. */
  def generics(definition: Definition): Vec[Term] = terms(definition).collect {
    case Term.Binary("==", Term.Binary("&", Term.Binary("-", address, Term.Variable(`SharedWindow`)), _), _) => address
  }.distinct

  /** Whether `definition` loads memory. */
  def loads(definition: Definition): Boolean = terms(definition).exists(machine("load"))
}
