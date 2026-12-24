package net.kurobako.gemstone.isa.check

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.amdgpu
import net.kurobako.gemstone.isa.amdgpu.AMDGPUReference
import net.kurobako.gemstone.isa.check.Equivalence.*
import net.kurobako.gemstone.isa.check.Proof.Result
import net.kurobako.gemstone.isa.check.Proof.Source
import net.kurobako.gemstone.isa.sass
import net.kurobako.gemstone.semantics.Space
import net.kurobako.gemstone.semantics.render.*
import net.kurobako.gemstone.testing.*
import scala.reflect.ClassTag

/** Proofs over loads and stores of global memory as decoded: memory is an input both sequences share and is live out,
  * with the bytes each sequence loads and stores.
  */
class MemoryProofSuite extends Suite {
  private val gfx906 = "gfx906".refine[amdgpu.Target].toOption.get

  private def installed(): Unit =
    assume(Bitwuzla.executable.isDefined, "no bitwuzla binary on GEMSTONE_BITWUZLA_EXE or PATH")

  private def parse(line: String) = sass.asm.Parser.parseProgram(s"$line;").toOption.flatMap(_.statements.collectFirst {
    case sass.asm.Program.Statement.Operation(operation, _, _) => operation
  }).getOrElse(fail(s"$line does not parse"))

  private def nvidia(lines: String*): Vec[Step] =
    Vec.from(lines).map(line => SASSForms.of("sm_89", parse(line)).fold(fail(_), identity))

  private def amd(lines: String*): Vec[Step] = Vec.from(lines).map(AMDGPUForms.of(gfx906, _).fold(fail(_), identity))

  private def prove[H, L <: Lookup: ClassTag](
      reference: Reference[H, L],
      left: Vec[Step],
      right: Vec[Step],
      live: String*
  ): Result = Proof.prove(
    reference,
    Equivalence.vm(reference),
    (left ++ right).flatMap(_.lane.cases),
    left,
    right,
    LiveOut(Vec.from(live), memory = true)
  )

  private def proved(result: Result, mnemonic: String): Unit = result match {
    case Result.Proved(report) =>
      assert(report.filtered > 0)
      val covers = report.instructions.filter(_.instance.startsWith(mnemonic))
      assert(covers.nonEmpty, report)
      covers.foreach(cover => assert(cover.checked.exists(_.startsWith(mnemonic)), cover))
    case other => fail(s"expected a proof, got $other")
  }

  private def rejected(result: Result): Unit = result match {
    case Result.Rejected(_, _) => ()
    case other                 => fail(s"expected a refutation, got $other")
  }

  private def byWidth(result: Result, stored: Boolean): Unit = result match {
    case Result.Rejected(Equivalence.Counterexample(Equivalence.Difference.Width(found), _), Source.Solver) =>
      assertEquals((found.stored, found.left, found.right), (stored, Set(4), Set(2)))
    case other => fail(s"expected the widths to differ, got $other")
  }

  private def bySolver(result: Result): Unit = result match {
    case Result.Rejected(_, Source.Solver) => ()
    case other                             => fail(s"expected a refutation by the solver, got $other")
  }

  private def byFilter(result: Result): Unit = result match {
    case Result.Rejected(Counterexample(Difference.Memory(_, _), _), Source.Filter) => ()
    case other => fail(s"expected a memory difference from the filter, got $other")
  }

  private val low   = "global_store_dword v[2:3], v1, off"
  private val high  = "global_store_dword v[2:3], v4, off offset:4"
  private val other = "global_store_dword v[4:5], v6, off"

  test("AMDGPU stores at offsets of one base that cannot overlap are proved equal in either order") {
    installed()
    proved(prove(AMDGPUReference, amd(low, high), amd(high, low)), "global_store_dword")
  }

  test("AMDGPU stores whose addresses may alias are told apart in either order") {
    installed()
    rejected(prove(AMDGPUReference, amd(low, other), amd(other, low)))
  }

  test("AMDGPU stores at offsets of one base that overlap in part are told apart in either order") {
    val near = "global_store_dword v[2:3], v4, off offset:2"
    prove(AMDGPUReference, amd(low, near), amd(near, low)) match {
      case Result.Rejected(Counterexample(Difference.Memory(_, _), _), _) => ()
      case result                                                         => fail(s"expected a refutation, got $result")
    }
  }

  test("deleting an AMDGPU store is rejected") {
    val sum = "v_add_u32 v7, v1, v4"
    byFilter(prove(AMDGPUReference, amd(sum, "global_store_dword v[2:3], v7, off"), amd(sum), "v7"))
  }

  test("an AMDGPU load moved across a store that may alias is rejected") {
    installed()
    val load = "global_load_dword v6, v[4:5], off"
    rejected(prove(AMDGPUReference, amd(low, load), amd(load, low), "v6"))
  }

  test("an AMDGPU load moved across a store it cannot overlap is proved equal") {
    installed()
    val load = "global_load_dword v6, v[2:3], off offset:4"
    proved(prove(AMDGPUReference, amd(low, load), amd(load, low), "v6"), "global_load_dword")
  }

  test("a dword store is rejected against the stores of its halves, which may fault where it does not") {
    installed()
    val halves = amd(
      "global_store_short v[2:3], v1, off",
      "v_lshrrev_b32 v7, 16, v1",
      "global_store_short v[2:3], v7, off offset:2"
    )
    byWidth(prove(AMDGPUReference, amd(low), halves), stored = true)
  }

  test("a dword load is rejected against the loads of its halves, which may fault where it does not") {
    installed()
    val halves = amd(
      "global_load_ushort v6, v[2:3], off",
      "global_load_ushort v7, v[2:3], off offset:2",
      "v_lshl_or_b32 v6, v7, 16, v6"
    )
    byWidth(prove(AMDGPUReference, amd("global_load_dword v6, v[2:3], off"), halves, "v6"), stored = false)
  }

  test("an AMDGPU replay starts from the memory it is given") {
    val load   = "global_load_dword v6, v[2:3], off"
    val left   = amd(load, "v_mov_b32 v7, v6")
    val right  = amd(load, "v_cmp_eq_u32 vcc, 7, v6", "v_cndmask_b32 v7, v6, v8, vcc")
    val inputs = Map("v2" -> 0x1000L, "v8" -> 9L)
    val word   =
      Map(Space.Global -> Map(0x1000L -> 7.toByte, 0x1001L -> 0.toByte, 0x1002L -> 0.toByte, 0x1003L -> 0.toByte))
    def replay(memory: Map[Space, Map[Long, Byte]]) = Equivalence.replay(
      AMDGPUReference,
      Equivalence.vm(AMDGPUReference),
      left,
      right,
      LiveOut(Vec("v7"), memory = true),
      inputs,
      memory
    )
    replay(Map.empty) match {
      case Equivalence.Verdict.NotRejected(_) => ()
      case other                              => fail(s"expected the sequences to agree on zeroed memory, got $other")
    }
    replay(word) match {
      case Equivalence.Verdict.Rejected(_) => ()
      case other                           => fail(s"expected the seeded memory to tell them apart, got $other")
    }
  }

  test("SASS sequences that differ only where memory holds one value are told apart by the solver's memory") {
    installed()
    val load = "LDG.E R7, [R2.64]"
    val pick = nvidia(load, "ISETP.EQ.U32.AND P0, PT, R7, 0xdeadbeef, PT", "SEL R8, R9, R7, P0")
    bySolver(prove(SASSReference, nvidia(load, "MOV R8, R7"), pick, "R8"))
  }

  test("a load whose result is dead is not deleted: it reads bytes the other sequence does not") {
    val move = "v_mov_b32 v6, v1"
    byFilter(prove(AMDGPUReference, amd("global_load_dword v6, v[2:3], off", move), amd(move), "v6"))
  }

  test("a load moved across a store to its address reads other bytes, though its result is overwritten") {
    installed()
    val clear = "v_mov_b32 v6, 0"
    val load  = "global_load_dword v6, v[2:3], off"
    byFilter(prove(AMDGPUReference, amd(low, load, clear), amd(load, clear, low), "v6"))
  }

  test("a SASS load moved across a store to its address reads other bytes, though its result is overwritten") {
    installed()
    val clear = "MOV R7, RZ"
    val load  = "LDG.E R7, [R2.64]"
    byFilter(prove(SASSReference, nvidia(first, load, clear), nvidia(load, clear, first), "R7"))
  }

  test("a store of what was just loaded is not the absence of both: it writes bytes the other does not") {
    val move = "v_mov_b32 v7, v1"
    val back = amd("global_load_dword v6, v[2:3], off", "global_store_dword v[2:3], v6, off", move)
    byFilter(prove(AMDGPUReference, amd(move), back, "v7"))
  }

  test("accesses of LDS, flat and scratch memory, and atomics, stay refused") {
    Vec("flat_load_dword v1, v[2:3]", "ds_add_u32 v4, v3").foreach(text =>
      assert(AMDGPUForms.of(gfx906, text).left.exists(_.contains("is not a plain memory access")), text)
    )
    val atomics = AMDGPUGenerator.cases(Set("global_atomic_add", "global_atomic_cmpswap").contains, _ == "gfx906")
    assert(atomics.nonEmpty)
    atomics.foreach { kase =>
      val form = AMDGPUForms.of(gfx906, kase.instance)
      assert(form.left.exists(_.contains("is refused")), form.fold(identity, _ => s"${kase.instance} is admitted"))
    }
  }

  private val near   = "ds_write_b32 v0, v1"
  private val beside = "ds_write_b32 v0, v2 offset:4"

  test("AMDGPU LDS stores at offsets of one base that cannot overlap are proved equal in either order") {
    installed()
    proved(prove(AMDGPUReference, amd(near, beside), amd(beside, near)), "ds_write_b32")
  }

  test("AMDGPU LDS stores whose addresses may alias are told apart in either order") {
    installed()
    val apart = "ds_write_b32 v3, v2"
    rejected(prove(AMDGPUReference, amd(near, apart), amd(apart, near)))
  }

  test("an AMDGPU LDS load moved across a store is proved equal where it cannot overlap, rejected where it may") {
    installed()
    val load = "ds_read_b32 v6, v0 offset:4"
    proved(prove(AMDGPUReference, amd(near, load), amd(load, near), "v6"), "ds_read_b32")
    val alias = "ds_read_b32 v6, v3"
    rejected(prove(AMDGPUReference, amd(near, alias), amd(alias, near), "v6"))
  }

  test("an AMDGPU LDS read of what was just stored is not the stored register, where the allocation ends before it") {
    installed()
    val within = "v_and_b32 v3, 63, v0"
    val store  = "ds_write_b32 v3, v1"
    val read   = "ds_read_b32 v2, v3"
    bySolver(prove(AMDGPUReference, amd(within, store, read), amd(within, store, read, "v_mov_b32 v2, v1"), "v2"))
  }

  test("AMDGPU sequences that differ only where LDS holds non-zero bytes are told apart by the solver's memory") {
    installed()
    val load = "ds_read_b32 v6, v0"
    bySolver(prove(AMDGPUReference, amd(load, "v_mov_b32 v7, v6"), amd(load, "v_and_b32 v7, v6, 1"), "v7"))
  }

  test("an AMDGPU replay runs the lane the solver's counterexample names") {
    installed()
    val load  = "ds_read_b32 v6, v0"
    val left  = amd(load, "v_mov_b32 v7, v6")
    val right = amd(load, "v_cmp_eq_u32 vcc, 7, v6", "v_cndmask_b32 v7, v6, v8, vcc")
    bySolver(prove(AMDGPUReference, left, right, "v7"))
  }

  private val first  = "STG.E [R2.64], R5"
  private val second = "STG.E [R2.64+0x4], R6"

  test("SASS stores at offsets of one base that cannot overlap are proved equal in either order") {
    installed()
    proved(prove(SASSReference, nvidia(first, second), nvidia(second, first)), "STG")
  }

  test("SASS stores whose addresses may alias are told apart in either order") {
    installed()
    val apart = "STG.E [R8.64], R6"
    rejected(prove(SASSReference, nvidia(first, apart), nvidia(apart, first)))
  }

  test("deleting a SASS store is rejected") {
    val sum = "IADD3 R4, R5, R6, RZ"
    prove(SASSReference, nvidia(sum, "STG.E [R2.64], R4"), nvidia(sum), "R4") match {
      case Result.Rejected(_, Source.Filter) => ()
      case other                             => fail(s"expected a refutation by the filter, got $other")
    }
  }

  test("a SASS load moved across a store that may alias is rejected") {
    installed()
    val load = "LDG.E R7, [R8.64]"
    rejected(prove(SASSReference, nvidia(first, load), nvidia(load, first), "R7"))
  }

  test("a SASS load moved across a store it cannot overlap is proved equal") {
    installed()
    val load = "LDG.E R7, [R2.64+0x4]"
    proved(prove(SASSReference, nvidia(first, load), nvidia(load, first), "R7"), "LDG")
  }

  test("a guarded SASS store is not its unguarded form, and stores under complementary guards are one store") {
    installed()
    rejected(prove(SASSReference, nvidia("@P0 STG.E [R2.64], R5"), nvidia(first)))
    proved(prove(SASSReference, nvidia("@P0 STG.E [R2.64], R5", "@!P0 STG.E [R2.64], R5"), nvidia(first)), "@P")
    rejected(prove(SASSReference, nvidia("@P0 STG.E [R2.64], R5", "@!P0 STG.E [R2.64], R6"), nvidia(first)))
  }

  test("a guarded SASS load reads nothing where its guard fails") {
    installed()
    val load = "LDG.E R7, [R2.64]"
    rejected(prove(SASSReference, nvidia(s"@P0 $load"), nvidia(load), "R7"))
    proved(prove(SASSReference, nvidia(s"@P0 $load", s"@!P0 $load"), nvidia(load), "R7"), "@!P")
    val fails = "ISETP.NE.U32.AND P0, PT, R1, R1, PT"
    proved(prove(SASSReference, nvidia(fails, s"@P0 $load"), nvidia(fails), "R7", "P0"), "@P")
    rejected(prove(SASSReference, nvidia(fails, s"@!P0 $load"), nvidia(fails), "R7", "P0"))
  }

  private def refusal(text: String): String =
    SASSForms.of("sm_89", parse(text)).fold(identity, _ => fail(s"$text is admitted"))

  test("SASS atomics stay refused, shared atomics among them") {
    Vec("ATOMG.E.AND P0, R0, desc[UR4][R8.64], R12", "ATOMS.AND RZ, [R5], R0").foreach(text =>
      assert(refusal(text).nonEmpty, text)
    )
  }

  private val atomic = "ATOM.E.ADD.STRONG.GPU PT, R5, [R2.64], R4"
  private val summed = "IADD3 R7, R8, R9, RZ"

  private def unproved(result: Result): Unit = result match {
    case Result.Rejected(_, _) | Result.Undecided(_, _) => ()
    case other                                          => fail(s"expected no proof, got $other")
  }

  private def refused(result: Result, reason: String): Unit = result match {
    case Result.Refused(found) => assert(found.contains(reason), found)
    case other                 => fail(s"expected a refusal, got $other")
  }

  test("a SASS generic atomic moved across register work is proved equal") {
    installed()
    proved(prove(SASSReference, nvidia(atomic, summed), nvidia(summed, atomic), "R5", "R7"), "ATOM")
    val reduced = "RED.E.ADD.STRONG.GPU [R2.64], R4"
    proved(prove(SASSReference, nvidia(reduced, summed), nvidia(summed, reduced), "R7"), "RED")
  }

  test("SASS generic atomics swapped, or with another operand or address, are not proved equal") {
    installed()
    val other = "ATOM.E.ADD.STRONG.GPU PT, R7, [R8.64], R6"
    unproved(prove(SASSReference, nvidia(atomic, other), nvidia(other, atomic), "R5", "R7"))
    unproved(prove(SASSReference, nvidia(atomic), nvidia("ATOM.E.ADD.STRONG.GPU PT, R5, [R2.64], R6"), "R5"))
    unproved(prove(SASSReference, nvidia(atomic), nvidia("ATOM.E.ADD.STRONG.GPU PT, R5, [R2.64+0x4], R4"), "R5"))
    val wider = nvidia("ATOM.E.ADD.STRONG.SYS PT, R5, [R2.64], R4")
    refused(prove(SASSReference, nvidia(atomic), wider, "R5"), "make other atomics")
  }

  test("a SASS generic atomic is not proved equal to a load, an add and a store") {
    installed()
    val parts = nvidia("LD.E R5, [R2.64]", "IADD3 R0, R5, R4, RZ", "ST.E [R2.64], R0")
    refused(prove(SASSReference, nvidia(atomic), parts, "R5"), "accesses memory otherwise")
  }

  test("a SASS generic atomic is not moved across a read of the predicate it writes") {
    installed()
    val flagged = "ATOM.E.ADD.STRONG.GPU P0, R5, [R2.64], R4"
    val read    = "SEL R7, R8, R9, P0"
    unproved(prove(SASSReference, nvidia(flagged, read), nvidia(read, flagged), "R5", "R7"))
  }

  test("a SASS window with a generic atomic and another memory access is refused") {
    Vec("LD.E R7, [R8.64]", "ST.E [R8.64], R6", "LDS R7, [R10]", "STG.E [R8.64], R6").foreach { access =>
      val window = nvidia(atomic, access)
      refused(prove(SASSReference, window, window, "R5"), "accesses memory otherwise")
    }
  }

  test("the SASS lane checks generic atomics, and no global or shared one") {
    val cases = SASSGenerator.describe("sm_86", Set("ATOM", "RED", "ATOMG", "ATOMS").contains).map(_.instance)
    assert(cases.exists(_.startsWith("ATOM.")) && cases.exists(_.startsWith("RED.")), cases)
    assertEquals(cases.filter(found => found.startsWith("ATOMG") || found.startsWith("ATOMS")), Vec.empty[String])
  }

  test("SASS loads and stores of shared memory are admitted") {
    Vec("LDS R7, [R5]", "LDS.64 R6, [R5+0x8]", "STS [R5+0x4], R0", "STS.128 [R5], R4").foreach(text =>
      assert(SASSForms.of("sm_89", parse(text)).isRight, SASSForms.of("sm_89", parse(text)))
    )
  }

  private val shared   = "STS [R5], R6"
  private val adjacent = "STS [R5+0x4], R7"

  test("SASS shared stores at offsets of one base that cannot overlap are proved equal in either order") {
    installed()
    proved(prove(SASSReference, nvidia(shared, adjacent), nvidia(adjacent, shared)), "STS")
  }

  test("SASS shared stores whose addresses may alias are told apart in either order") {
    installed()
    val apart = "STS [R8], R7"
    rejected(prove(SASSReference, nvidia(shared, apart), nvidia(apart, shared)))
  }

  test("a SASS shared load moved across a store is proved equal where it cannot overlap, rejected where it may") {
    installed()
    val load = "LDS R9, [R5+0x4]"
    proved(prove(SASSReference, nvidia(shared, load), nvidia(load, shared), "R9"), "LDS")
    val alias = "LDS R9, [R8]"
    rejected(prove(SASSReference, nvidia(shared, alias), nvidia(alias, shared), "R9"))
  }

  test("a SASS shared read of what was just stored is not the stored register, where the allocation ends before it") {
    installed()
    val within = "LOP3.LUT R5, R5, 0x3c, RZ, 0xc0, !PT"
    val read   = "LDS R9, [R5]"
    bySolver(prove(SASSReference, nvidia(within, shared, read), nvidia(within, shared, read, "MOV R9, R6"), "R9"))
  }

  test("a SASS shared load moved across a store to its address reads other bytes, though its result is overwritten") {
    installed()
    val clear = "MOV R9, RZ"
    val load  = "LDS R9, [R5]"
    byFilter(prove(SASSReference, nvidia(shared, load, clear), nvidia(load, clear, shared), "R9"))
  }

  test("wide SASS loads and stores are admitted") {
    Vec("LDG.E.64 R4, [R2.64]", "LDG.E.128 R4, [R2.64]", "STG.E.64 [R4.64], R2", "STG.E.128 [R4.64], R8").foreach(
      text =>
        assert(SASSForms.of("sm_89", parse(text)).isRight, SASSForms.of("sm_89", parse(text)))
    )
  }

  test("a wide SASS load is not the loads of its parts, which fault where it does not") {
    installed()
    val halves = nvidia("LDG.E R4, [R2.64]", "LDG.E R5, [R2.64+0x4]")
    val pairs  = nvidia("LDG.E.64 R4, [R2.64]", "LDG.E.64 R6, [R2.64+0x8]")
    rejected(prove(SASSReference, nvidia("LDG.E.64 R4, [R2.64]"), halves, "R4", "R5"))
    rejected(prove(SASSReference, nvidia("LDG.E.128 R4, [R2.64]"), pairs, "R4", "R5", "R6", "R7"))
  }

  test("a wide SASS store is not the stores of its parts, which fault where it does not") {
    installed()
    val halves = nvidia("STG.E [R2.64], R4", "STG.E [R2.64+0x4], R5")
    val pairs  = nvidia("STG.E.64 [R2.64], R4", "STG.E.64 [R2.64+0x8], R6")
    rejected(prove(SASSReference, nvidia("STG.E.64 [R2.64], R4"), halves))
    rejected(prove(SASSReference, nvidia("STG.E.128 [R2.64], R4"), pairs))
  }

  test("a wide SASS load moved across a store it cannot overlap is proved equal, across one it may overlap rejected") {
    installed()
    val store = "STG.E [R2.64+0x8], R9"
    val live  = Vec("R4", "R5", "R6", "R7")
    val apart = "LDG.E.128 R4, [R2.64+0x10]"
    val near  = "LDG.E.128 R4, [R2.64]"
    proved(prove(SASSReference, nvidia(store, apart), nvidia(apart, store), live*), "LDG")
    rejected(prove(SASSReference, nvidia(store, near), nvidia(near, store), live*))
  }

  test(
    "a wide SASS store moved across a load it cannot overlap is proved equal, across one it overlaps in part rejected"
  ) {
    installed()
    val store = "STG.E.64 [R2.64], R4"
    val apart = "LDG.E R9, [R2.64+0x8]"
    val part  = "LDG.E R9, [R2.64+0x4]"
    proved(prove(SASSReference, nvidia(store, apart), nvidia(apart, store), "R9"), "STG")
    rejected(prove(SASSReference, nvidia(store, part), nvidia(part, store), "R9"))
  }

  test("two wide SASS stores at the same address are told apart by their widths") {
    installed()
    rejected(prove(SASSReference, nvidia("STG.E.64 [R2.64], R4"), nvidia("STG.E.128 [R2.64], R4")))
  }

  test("a constant read at an offset a register holds stays refused, though it lowers to a load") {
    assert(refusal("LDC.U8 R0, c[0x3][R4]").contains("at an offset a register holds"))
  }

  test("the SASS lane checks plain global loads and stores, wide ones among them, and no atomic") {
    val cases = SASSGenerator.describe("sm_86", Set("LDG", "STG", "ATOMG").contains).map(_.instance)
    assert(cases.exists(_.startsWith("LDG")) && cases.exists(_.startsWith("STG")), cases)
    for {
      mnemonic <- Vec("LDG", "STG")
      width    <- Vec("64", "128")
    }
      assert(
        cases.exists(instance => instance.startsWith(mnemonic) && instance.matches(raw".*\.$width .*")),
        (mnemonic, width)
      )
    assertEquals(cases.filter(_.startsWith("ATOMG")), Vec.empty[String])
  }

  private val localStore    = "STL [R5], R6"
  private val localAdjacent = "STL [R5+0x4], R7"

  test("SASS local stores at offsets of one base that cannot overlap are proved equal in either order") {
    installed()
    proved(prove(SASSReference, nvidia(localStore, localAdjacent), nvidia(localAdjacent, localStore)), "STL")
  }

  test("a SASS local load moved across a store is proved equal where it cannot overlap, rejected where it may") {
    installed()
    val load = "LDL R9, [R5+0x4]"
    proved(prove(SASSReference, nvidia(localStore, load), nvidia(load, localStore), "R9"), "LDL")
    val alias = "LDL R9, [R8]"
    rejected(prove(SASSReference, nvidia(localStore, alias), nvidia(alias, localStore), "R9"))
  }

  test("SASS sequences that differ only where local memory holds some bytes are told apart by the solver's memory") {
    installed()
    val load    = "LDL R9, [R5]"
    val equal   = "ISETP.EQ.U32.AND P0, PT, R9, 0x1234567, PT"
    val nothing = "ISETP.NE.U32.AND P0, PT, RZ, RZ, PT"
    bySolver(prove(SASSReference, nvidia(load, equal), nvidia(load, nothing), "R9", "P0"))
  }

  test("a SASS local store is not a shared one") {
    installed()
    rejected(prove(SASSReference, nvidia(localStore), nvidia("STS [R5], R6")))
  }

  test("a wide SASS local store is not the stores of its parts, which fault where it does not") {
    installed()
    val halves = nvidia("STL [R2], R4", "STL [R2+0x4], R5")
    rejected(prove(SASSReference, nvidia("STL.64 [R2], R4"), halves))
  }

  test("the SASS lane checks local loads and stores, wide ones among them") {
    val cases = SASSGenerator.describe("sm_86", Set("LDL", "STL").contains).map(_.instance)
    for {
      mnemonic <- Vec("LDL", "STL")
      width    <- Vec("64", "128")
    }
      assert(
        cases.exists(instance => instance.startsWith(mnemonic) && instance.matches(raw".*\.$width .*")),
        (mnemonic, width)
      )
  }

  test("the SASS lane checks shared loads and stores, wide ones among them, and no atomic") {
    val cases = SASSGenerator.describe("sm_86", Set("LDS", "STS", "ATOMS").contains).map(_.instance)
    for {
      mnemonic <- Vec("LDS", "STS")
      width    <- Vec("64", "128")
    }
      assert(
        cases.exists(instance => instance.startsWith(mnemonic) && instance.matches(raw".*\.$width .*")),
        (mnemonic, width)
      )
    assert(cases.exists(_.startsWith("LDS")) && cases.exists(_.startsWith("STS")), cases)
    assertEquals(cases.filter(_.startsWith("ATOMS")), Vec.empty[String])
  }

  private val generic = "LD.E R7, [R2.64]"

  test("SASS generic loads are proved equal in either order") {
    installed()
    val other = "LD.E R9, [R4.64]"
    proved(prove(SASSReference, nvidia(generic, other), nvidia(other, generic), "R7", "R9"), "LD")
  }

  test("a SASS generic load is not the global load of its address, which reaches no window") {
    installed()
    rejected(prove(SASSReference, nvidia(generic), nvidia("LDG.E R7, [R2.64]"), "R7"))
  }

  test("a SASS generic load moved across a shared store is rejected: its address may lie in the shared window") {
    installed()
    bySolver(prove(SASSReference, nvidia(shared, generic), nvidia(generic, shared), "R7"))
  }

  test("a SASS generic load moved across a local store is rejected: its address may lie in the local window") {
    installed()
    bySolver(prove(SASSReference, nvidia(localStore, generic), nvidia(generic, localStore), "R7"))
  }

  test("a SASS generic load moved across shared and local stores it cannot overlap is proved equal") {
    installed()
    Vec("STS", "STL").foreach { mnemonic =>
      val apart = s"$mnemonic [R2+0x4], R6"
      proved(prove(SASSReference, nvidia(apart, generic), nvidia(generic, apart), "R7"), mnemonic)
    }
  }

  test("a wide SASS generic load is not the loads of its parts, which fault where it does not") {
    installed()
    val halves = nvidia("LD.E R4, [R2.64]", "LD.E R5, [R2.64+0x4]")
    rejected(prove(SASSReference, nvidia("LD.E.64 R4, [R2.64]"), halves, "R4", "R5"))
  }

  test("the SASS lane checks generic loads of each width and operand form it checks global ones in") {
    val cases                   = SASSGenerator.describe("sm_86", Set("LD", "LDG").contains).map(_.instance)
    def forms(mnemonic: String) = cases.flatMap(SASSForms.parsed(_)).filter(_.mnemonic.raw == mnemonic)
      .map(SASSForms.kinds(_)).toSet
    assert(forms("LD").nonEmpty)
    assertEquals(forms("LDG") -- forms("LD"), Set.empty)
    Vec("U8", "S8", "U16", "S16", "64", "128").foreach(width =>
      assert(cases.exists(_.matches(raw"LD(\.\w+)*\.$width(\.\w+)* .*")), width)
    )
  }

  private val genericStore = "ST.E [R2.64], R4"

  test("a SASS generic store moved over a shared, local or global store that may reach its bytes is rejected") {
    installed()
    Vec("STS [R5], R6", "STL [R5], R6", "STG.E [R8.64], R6").foreach(store =>
      bySolver(prove(SASSReference, nvidia(store, genericStore), nvidia(genericStore, store)))
    )
  }

  test("a SASS generic store moved over a shared, local or global store it cannot overlap is proved equal") {
    installed()
    Vec("STS" -> "STS [R2+0x4], R6", "STL" -> "STL [R2+0x4], R6", "STG" -> "STG.E [R2.64+0x4], R6").foreach {
      (mnemonic, store) =>
        proved(prove(SASSReference, nvidia(store, genericStore), nvidia(genericStore, store)), mnemonic)
    }
  }

  test("a SASS generic load moved across a generic store is proved equal where apart, rejected where it may alias") {
    installed()
    val apart = "LD.E R7, [R2.64+0x4]"
    proved(prove(SASSReference, nvidia(genericStore, apart), nvidia(apart, genericStore), "R7"), "ST")
    val alias = "LD.E R7, [R8.64]"
    rejected(prove(SASSReference, nvidia(genericStore, alias), nvidia(alias, genericStore), "R7"))
  }

  test("a SASS generic store is not the global store of its address, which reaches no window") {
    installed()
    rejected(prove(SASSReference, nvidia(genericStore), nvidia("STG.E [R2.64], R4")))
  }

  test("a wide SASS generic store is not the stores of its parts, which fault where it does not") {
    installed()
    val halves = nvidia("ST.E [R2.64], R4", "ST.E [R2.64+0x4], R5")
    rejected(prove(SASSReference, nvidia("ST.E.64 [R2.64], R4"), halves))
  }

  test("SASS generic accesses at a uniform offset are proved apart, and told apart by their uniform register") {
    installed()
    val store = "ST.E [R2.64+UR4], R6"
    val apart = "LD.E R7, [R2.64+UR4+0x4]"
    proved(prove(SASSReference, nvidia(store, apart), nvidia(apart, store), "R7"), "ST")
    rejected(prove(SASSReference, nvidia("LD.E R7, [R2.64+UR4]"), nvidia("LD.E R7, [R2.64+UR5]"), "R7"))
  }

  test("the SASS lane checks generic stores of each width and operand form it checks global ones in") {
    val cases                   = SASSGenerator.describe("sm_86", Set("ST", "STG").contains).map(_.instance)
    def forms(mnemonic: String) = cases.flatMap(SASSForms.parsed(_)).filter(_.mnemonic.raw == mnemonic)
      .map(SASSForms.kinds(_)).toSet
    assert(forms("ST").nonEmpty)
    assertEquals(forms("STG") -- forms("ST"), Set.empty[Vec[String]])
    def widths(mnemonic: String) = Vec("U8", "S8", "U16", "S16", "64", "128")
      .filter(width => cases.exists(_.matches(raw"$mnemonic(\.\w+)*\.$width(\.\w+)* .*"))).toSet
    assert(widths("STG").nonEmpty)
    assertEquals(widths("ST"), widths("STG"))
  }
}
