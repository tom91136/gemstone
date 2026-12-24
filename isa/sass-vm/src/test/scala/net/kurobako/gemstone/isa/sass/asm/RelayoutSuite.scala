package net.kurobako.gemstone.isa.sass.asm

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.sass.*
import net.kurobako.gemstone.isa.sass.Harness.Arg
import net.kurobako.gemstone.testing.*

class RelayoutSuite extends Suite {
  private val Lanes = 32

  private val target: Target = Target.parse("SM89").fold(fail(_), identity)

  private enum Line {
    case Code(text: String)
    case Formatted(form: String, opcode: String, text: String)
    case Mark(name: String)
    case Address(line: String => Line, label: String)
  }
  import Line.*

  private def address(label: String, line: String => Line): Line = Address(line, label)

  private def mov(register: String, value: String): Line =
    Formatted("mov__RI", "MOV", s"MOV $register, $value, 0xf")

  private def ret(register: String): Line = Formatted("ret__REL", "RET", s"RET.REL.NODEC,$register 0x0")

  private def brx(register: String, offset: String): Line = {
    val form = target.database.byForm.get("brx_").getOrElse(fail("no brx_ form"))
    val text = FormatParser.render(
      form,
      "BRX",
      field =>
        field.binding match {
          case "Ra"        => Some(register)
          case "Ra_offset" => Some(offset)
          case _           => None
        }
    ).fold(error => fail(error), identity)
    Formatted("brx_", "BRX", text)
  }

  private def encoded(line: Line, at: Int, labels: Map[String, Int]): Vec[Byte] = line match {
    case Code(text) =>
      Vec.from(Parser.parse(text).flatMap(Assembler.encode(_, target, at.unsafe[Int >= 0])).fold(fail(_), identity))
    case Formatted(name, opcode, text) =>
      val form     = target.database.byForm.get(name).getOrElse(fail(s"no $name form"))
      val bindings = FormatParser.parse(target.database, form, at, text).fold(error => fail(error), identity)
      Vec.from(Encoder.encode(NVDisasm.Encoding(target.database, form), opcode, bindings)
        .fold(error => fail(error), identity))
    case Address(made, label) => encoded(made("0x" + labels(label).toHexString), at, labels)
    case Mark(name)           => fail(s"$name is not an instruction")
  }

  private def assembled(lines: Vec[Line]): Vec[Byte] = {
    val (labels, instructions) = lines.foldLeft(Map.empty[String, Int] -> Vec.empty[Line]) {
      case ((found, held), Mark(name)) => found.updated(name, held.size * 16) -> held
      case ((found, held), line)       => found                               -> (held :+ line)
    }
    instructions.zipWithIndex.flatMap((line, index) => encoded(line, index * 16, labels))
  }

  private def disassembled(bytes: Vec[Byte]): Program =
    Disassembler(target).decode(bytes).fold(error => fail(error.message), identity(_))

  private def relaid(program: Program): Either[String, Vec[Byte]] =
    Assembler(target).relaid(program).flatMap(Assembler(target).encode(_)).left.map(_.message)

  private def operationAt(program: Program, index: Int): Int =
    program.statements.indices.filter(at =>
      program.statements(at) match {
        case Program.Statement.Operation(_, _, _) => true
        case _                                    => false
      }
    )(index)

  private def inserted(index: Int, text: String = "NOP")(program: Program): Program = {
    val extra = Parser.parse(text).fold(fail(_), identity(_))
    program.copy(statements =
      program.statements.patch(operationAt(program, index), Vec(Program.Statement.Operation(extra)), 0)
    )
  }

  private def deleted(index: Int)(program: Program): Program =
    program.copy(statements = program.statements.patch(operationAt(program, index), Vec.empty[Program.Statement], 1))

  private def run(bytes: Vec[Byte]): Vec[Long] = {
    val code = CodeSection.decode(Vec.toArray(bytes), target).fold(fail(_), identity(_))
    Harness.Kernel(89, "relaid", Vec(DecodedFunction("relaid", code.instructions)))
      .launch(block = Lanes)(Arg.zeros(Lanes * 8)).words(0)
  }

  private val prologue = Vec[Line](
    Code("S2R R0, SR_TID.X"),
    Code("LDC.64 R2, c[0x0][0x160]"),
    Code("IMAD.WIDE.U32 R2, R0, 0x8, R2"),
    Code("MOV R4, R0"),
    mov("R5", "0x0")
  )

  private val epilogue = Vec[Line](Code("STG.E [R2.64], R4"), Code("STG.E [R2.64+0x4], R6"), Code("EXIT"))

  private val guard = Code("ISETP.LT.U32.AND P0, PT, R5, 0x4, PT")
  private val call  = address("routine", at => Code(s"@P0 CALL.REL.NOINC $at"))

  private val routine = Vec[Line](
    Mark("routine"),
    Code("IADD3 R5, R5, 0x1, RZ"),
    Code("ISETP.LT.U32.AND P0, PT, R5, 0x4, PT"),
    Code("IADD3 R4, R4, R4, RZ"),
    ret("R16")
  )

  private def returning(label: String): Line = address(label, mov("R16", _))

  private val integer = mov("R6", "0xb0")

  private def once(load: Vec[Line]): Vec[Line] =
    prologue ++ Vec(integer, Code("NOP")) ++ load ++ Vec(Code("NOP"), guard, call) ++
      Vec(Mark("first"), Code("IADD3 R4, R4, 0x100, RZ"), Code("NOP")) ++ epilogue ++ routine

  private val oneCall = once(Vec(returning("first")))

  private val twoCalls =
    prologue ++ Vec(integer, Code("NOP"), returning("first"), Code("NOP"), guard, call) ++
      Vec(Mark("first"), Code("IADD3 R4, R4, 0x100, RZ"), Code("NOP")) ++
      Vec(returning("second"), Code("NOP"), guard, call) ++
      Vec(Mark("second"), Code("IADD3 R4, R4, 0x1000, RZ"), Code("NOP")) ++ epilogue ++ routine

  private def expected(tail: Vec[Long => Long]): Vec[Long] =
    Vec.tabulate(Lanes)(lane => Vec(tail.foldLeft(lane.toLong)((value, step) => step(value)), 0xb0L)).flatten

  private val once1: Vec[Long => Long] = Vec(_ * 2 + 0x100)
  private val twice: Vec[Long => Long] = Vec(_ * 2 + 0x100, _ * 2 + 0x1000)

  private def edited(lines: Vec[Line], index: Int, insert: Boolean): Vec[Line] = {
    val at = lines.indices.filter(at =>
      lines(at) match {
        case Mark(_) => false
        case _       => true
      }
    )(index)
    if (insert) lines.patch(at, Vec(Code("NOP")), 0) else lines.patch(at, Vec.empty[Line], 1)
  }

  private def checkEdit(lines: Vec[Line], values: Vec[Long => Long], index: Int, insert: Boolean): Unit = {
    val original = assembled(lines)
    assertEquals(run(original), expected(values))
    val edit  = if (insert) inserted(index)(disassembled(original)) else deleted(index)(disassembled(original))
    val bytes = relaid(edit).fold(fail(_), identity(_))
    assertEquals(run(bytes), expected(values))
    assertEquals(bytes, assembled(edited(lines, index, insert)))
  }

  private val oneCallEdits = Vec(
    ("a deletion before the call", 6, false),
    ("a deletion between the immediate and the call", 8, false),
    ("a deletion after the call", 12, false),
    ("an insertion before the call", 7, true),
    ("an insertion between the immediate and the call", 9, true),
    ("an insertion at the return point", 11, true),
    ("an insertion after the call", 13, true)
  )

  private val twoCallEdits = Vec(
    ("a deletion before both calls", 6, false),
    ("a deletion between the first immediate and its call", 8, false),
    ("a deletion between the calls", 12, false),
    ("a deletion between the second immediate and its call", 14, false),
    ("a deletion after both calls", 18, false),
    ("an insertion before both calls", 7, true),
    ("an insertion between the first immediate and its call", 9, true),
    ("an insertion at the first return point", 11, true),
    ("an insertion between the calls", 13, true),
    ("an insertion between the second immediate and its call", 15, true),
    ("an insertion at the second return point", 17, true)
  )

  oneCallEdits.foreach { (name, index, insert) =>
    test(s"one call returns after it across $name") {
      checkEdit(oneCall, once1, index, insert)
    }
  }

  twoCallEdits.foreach { (name, index, insert) =>
    test(s"two calls to one routine each return after themselves across $name") {
      checkEdit(twoCalls, twice, index, insert)
    }
  }

  test("a return address copied through a uniform register and IMAD.MOV moves") {
    val lines = once(Vec(
      address("first", at => Code(s"UMOV UR4, $at")),
      Code("MOV R8, UR4"),
      Code("IMAD.U32 R16, RZ, RZ, R8")
    ))
    checkEdit(lines, once1, 6, insert = false)
    checkEdit(lines, once1, 6, insert = true)
  }

  test("a return address that a routine keeps across its own call moves with both") {
    val lines = prologue ++ Vec(integer, Code("NOP"), returning("first"), Code("NOP"), guard, call) ++
      Vec(Mark("first"), Code("IADD3 R4, R4, 0x100, RZ"), Code("NOP")) ++ epilogue ++ Vec[Line](
        Mark("routine"),
        Code("IADD3 R5, R5, 0x1, RZ"),
        address("inner", mov("R18", _)),
        address("leaf", at => Code(s"CALL.REL.NOINC $at")),
        Mark("inner"),
        Code("ISETP.LT.U32.AND P0, PT, R5, 0x4, PT"),
        ret("R16"),
        Mark("leaf"),
        Code("IADD3 R4, R4, R4, RZ"),
        ret("R18")
      )
    checkEdit(lines, once1, 6, insert = false)
    checkEdit(lines, once1, 6, insert = true)
  }

  private def indirect(load: Line): Vec[Line] = Vec(
    Code("LDC.64 R2, c[0x0][0x160]"),
    load,
    brx("R6", "-0x20"),
    Code("EXIT"),
    mov("R4", "0x13"),
    Code("STG.E [R2.64], R4"),
    Code("EXIT")
  )

  Vec(0, 3).foreach { index =>
    test(s"a branch through a register that holds an immediate reaches its target past an insertion at $index") {
      val original = assembled(indirect(mov("R6", "0x30")))
      assertEquals(run(original).head, 0x13L)
      val bytes = relaid(inserted(index)(disassembled(original))).fold(fail(_), identity(_))
      assertEquals(run(bytes).head, 0x13L)
    }
  }

  private def refused(lines: Vec[Line], instruction: String): Unit = {
    val program = disassembled(assembled(lines))
    assertEquals(relaid(program), Right(assembled(lines)))
    val result = relaid(inserted(0)(program))
    assert(result.left.exists(_.contains(instruction)), result)
  }

  test("a return address read from a constant refuses the layout") {
    refused(once(Vec(Code("MOV R16, c[0x0][0x168]"))), "MOV R16, c[0][0x168]")
  }

  test("a return address reloaded from memory refuses the layout") {
    refused(
      once(Vec(returning("first"), Code("STG.E [R2.64], R16"), Code("LDG.E R16, [R2.64]"))),
      "LDG.E R16, [R2.64]"
    )
  }

  test("a computed return address refuses the layout") {
    refused(once(Vec(address("first", at => Code(s"IADD3 R16, RZ, $at, RZ")))), "IADD3 R16, RZ, 0x")
  }

  test("a return address that a guarded instruction may overwrite refuses the layout") {
    refused(
      once(Vec(returning("first"), Code("ISETP.EQ.U32.AND P1, PT, R0, 0x40, PT"), Code("@P1 MOV R16, R0"))),
      "S2R R0, SR_TID.X"
    )
  }

  test("a returned-to address that follows no call refuses the layout") {
    refused(once(Vec(mov("R16", "0x20"))), "MOV R16, 0x20")
  }

  test("a branch through a register loaded from a constant table refuses the layout") {
    refused(indirect(Code("LDC R6, c[0x2][R7]")), "LDC R6, c[2][R7]")
  }

  test("a 64-bit source below the return address register does not define it") {
    val lines = once(Vec(
      returning("first"),
      Code("SHF.L.U64.HI R15, RZ, 0x1, R0"),
      Code("I2F.U64.RP R15, R0")
    ))
    checkEdit(lines, once1, 7, true)
  }

  test("a layout that changes the distance from LEPC to its call is refused") {
    val program = disassembled(assembled(
      Vec(Code("S2R R0, SR_TID.X"), Code("LEPC R8"), Code("NOP"), Code("CALL.ABS.NOINC 0x0"), Code("EXIT"))
    ))
    val between = relaid(inserted(2)(program))
    assert(between.left.exists(_.contains("LEPC R8")), between)
    assert(relaid(inserted(1)(program)).isRight)
    assert(relaid(inserted(4)(program)).isRight)
  }
}
