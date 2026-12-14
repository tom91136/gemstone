package net.kurobako.gemstone.explorer

import java.util.concurrent.ConcurrentHashMap
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.collection.Vec.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.flow.ControlFlowGraph
import net.kurobako.gemstone.isa.catalogue.*
import net.kurobako.gemstone.isa.sass.*
import net.kurobako.gemstone.isa.sass.asm.*
import net.kurobako.gemstone.semantics.render.*
import net.kurobako.gemstone.vm.*
import scala.annotation.tailrec
import scala.collection.mutable

/** SASS forms, fields and register vocabularies come from the recovered NVIDIA disassembler tables of each target. */
object SASSModel extends Model {
  lazy val targets: Vec[String] =
    Vec.from((35 to 130).flatMap(sm => Target.parse(s"sm_$sm").toOption.map(target => s"sm_${target.sm}")))
  val anyTarget: Boolean            = false
  def defaultTarget: Option[String] = targets.find(_ == "sm_90").orElse(targets.lastOption)

  private def target(name: Option[String]): Either[String, Target] =
    name.orElse(defaultTarget).toRight("no SASS target selected").flatMap(Target.parse)

  private val cache = mutable.Map.empty[String, Vec[View.Entry]]

  def entries(name: Option[String]): Vec[View.Entry] = target(name).fold(
    _ => Vec.empty,
    target =>
      cache.getOrElseUpdate(
        target.name, {
          val database = target.database
          database.forms
            .flatMap(form => form.opcodes.map(_.name.takeWhile(_ != '.')).distinct.map(_ -> form))
            .groupMap(_._1)(_._2).toVec.sortBy(_._1)
            .map { (mnemonic, forms) =>
              val sorted = forms.sortBy(_.name)
              View.Entry(
                Language.SASS,
                mnemonic,
                sorted.map(_.name),
                () => sorted.map(this.form(database, _)),
                Some(s"sm_${target.sm}")
              )
            }
        }
      )
  )

  /** An instance's target, its text, the operand each register or predicate spelling the text uses binds, the bindings
    * of its operands in operand order, the offset field of each constant operand with the offset it reads and how it
    * writes its form.
    */
  type Instance = (
      sm: Int,
      text: String,
      operands: Map[String, String],
      order: Vec[String],
      constants: Vec[(binding: String, offset: Long)],
      written: Written
  )

  /** The target, form, opcode and the text of each of the form's declared fields, in order, that an instance writes its
    * form with.
    */
  case class Written(sm: Int, form: String, opcode: String, texts: Vec[String])

  private object Spelling {

    /** Where a constant operand's text has reached: its bank number or register, its offset, or a register indexing it.
      */
    enum Bank derives CanEqual {
      case Outside, Number, Register, Offset, Indexed
    }
  }

  /** How an instance spells its operands: the text of each operand field, the operand each register or predicate
    * spelling binds, the operands' bindings in order and its constant operands' offset fields.
    */
  private case class Spelling(
      text: Map[NVDisasm.Syntax.Field, String],
      names: Map[String, String],
      order: Vec[String],
      constants: Vec[(binding: String, offset: Long)],
      count: Int,
      predicates: Int,
      bank: Spelling.Bank,
      zero: Boolean = false
  ) derives CanEqual {
    def spell(field: NVDisasm.Syntax.Field, value: String): Spelling = copy(text = text.updated(field, value))

    def register(field: NVDisasm.Syntax.Field, prefix: String): Spelling = {
      val base = count * 4
      spell(field, s"$prefix$base").copy(
        names = names ++ (0 until 4).map(offset =>
          s"$prefix${base + offset}" -> (if (offset == 0) field.binding else s"${field.binding}+$offset")
        ),
        order = order :+ field.binding,
        count = count + 1,
        bank = bank match {
          case Spelling.Bank.Register => Spelling.Bank.Offset
          case Spelling.Bank.Offset   => Spelling.Bank.Indexed
          case other                  => other
        }
      )
    }

    /** `field` moved past every register spelt so far, to the first multiple of `count`. */
    def aligned(field: NVDisasm.Syntax.Field, count: Int): Option[Spelling] = text.get(field).collect {
      case Numbered(prefix, index) if index.toInt % count != 0 =>
        val used = names.keys.collect { case Numbered(`prefix`, other) => other.toInt + 1 }.maxOption.getOrElse(0)
        val base = used.alignUp(count)
        copy(
          text = text.updated(field, s"$prefix$base"),
          names = names.filterNot((_, binding) => binding.takeWhile(_ != '+') == field.binding) ++ (0 until count).map(
            offset => s"$prefix${base + offset}" -> (if (offset == 0) field.binding else s"${field.binding}+$offset")
          )
        )
    }
  }

  private val Variants  = 32
  private val Same      = "(?s).*\\b(\\w+) and (\\w+) must be the same.*".r
  private val Matching  = "(?s).*\\b(\\w+) needs to be equal to (\\w+)\\b.*".r
  private val Pair      = "(?s).*\\b(\\w+) should be 2n and (\\w+) should be \\w+\\+1\\b.*".r
  private val Adjacent  = "(?s).*requires (\\w+) and (\\w+) to be vector-consecutive.*".r
  private val Odd       = "(?s).*requires (\\w+) to be \\S+ vector-aligned \\(odd\\).*".r
  private val Combined  = "(?s).*Invalid combination of (\\w+), (\\w+)\\b(?!,).*".r
  private val Ignored   = "(?s).*requires that (\\w+)==RZ.*".r
  private val Aligned   = "(?s).*\\b(\\w+) and (\\w+) need to be vector-aligned.*".r
  private val Ambiguous = "(?s)ambiguous .*".r
  private val Predicate = "U?P(\\d+)".r
  private val Unicast   = "(?s).*: Invalid instruction combination".r
  private val Negative  = "(?s).*if (\\w+) is non negative.*".r
  private val Zero      = "(?s).*if (\\w+) is not RZ.*".r
  private val TiedLast  = "(?s).*register must be the same as last input register.*".r
  private val Tied      = "(?s).*register must be the same as input register (\\d+).*".r
  private val Numbered  = "(U?R)(\\d+)".r

  /** Mnemonics whose plain immediate is an absolute code address. */
  private val AbsoluteTargets = Set("JMP", "JCAL", "CALL")

  /** Indirect transfers whose register and offset the disassembler separates with a space, and whose offset, written
    * out, tells the encodings with and without one apart.
    */
  private val Indirect = Set("RET", "CALL", "BRX", "BRXU", "JMX", "JMXU")

  /** `text` with the space between an indirect transfer's operands written as the comma assembly text expects. */
  private def separated(text: String): String = text.split(" ", 2) match {
    case Array(opcode, operands) if Indirect(opcode.takeWhile(_ != '.')) && !operands.contains(',') =>
      s"$opcode ${operands.trim.split("\\s+").mkString(", ")}"
    case _ => text
  }

  /** The operand text of a form's instances: registers four apart so no pair or quad overlaps the next, predicates
    * numbered in order, `0x1` immediates and constants of bank 3 at offsets `0x10`, `0x110` and on in operand order.
    * Operands with a default keep it, but for the first `predicates` predicates among them. Code addresses are `0x20`,
    * the final instruction of the function an instance lowers in.
    */
  private def spelling(
      database: NVDisasm.Database,
      form: NVDisasm.Form,
      fields: Vec[NVDisasm.Syntax.Field],
      mnemonic: String,
      predicates: Int
  ): Either[String, Spelling] = {
    val counters  = form.opcodes.exists(_.name.startsWith("CS2"))
    val defaulted = fields.filter(field => field.category.isPredicateOperand && field.default.nonEmpty)
    fields.foldLeft[Either[String, Spelling]](
      Right(Spelling(Map.empty, Map.empty, Vec.empty, Vec.empty, 0, 0, Spelling.Bank.Outside))
    ) { (spelt, field) =>
      spelt.flatMap { state =>
        def symbol(preferred: String*): Either[String, Spelling] = {
          val names = database.vocabulary(field).map(_.name)
          val known = names.toSet
          preferred.find(known.contains).orElse(names.headOption)
            .toRight(s"no spelling for operand ${field.kind}:${field.binding}").map(state.spell(field, _))
        }
        field.category match {
          case _ if field.binding == "Pg" || field.binding == "UPg" => Right(state)
          case _ if field.kind.startsWith("CBU_STATE")              => symbol("B1")
          case NVDisasm.FieldKind.ConstantBank                      =>
            symbol("c").map(_.copy(bank = Spelling.Bank.Number))
          case _ if field.kind == "CX"               => symbol("cx").map(_.copy(bank = Spelling.Bank.Register))
          case NVDisasm.FieldKind.DescriptorRegister => symbol("desc")
          case _ if field.kind == "TMA"              => symbol("desc")
          case kind if !kind.isOperand               => Right(state)
          case NVDisasm.FieldKind.ZeroRegister | NVDisasm.FieldKind.ZeroUniformRegister =>
            symbol("RZ", "URZ").map(_.copy(zero = true))
          case NVDisasm.FieldKind.UniformRegister | NVDisasm.FieldKind.NonZeroUniformRegister =>
            Right(state.register(field, "UR"))
          case kind if kind.isRegister => Right(state.register(field, "R"))
          case kind if kind.isPredicateOperand && field.default.nonEmpty && defaulted.indexOf(field) >= predicates =>
            Right(state)
          case kind if kind.isPredicateOperand =>
            val prefix = if (kind == NVDisasm.FieldKind.UniformPredicate) "UP" else "P"
            val name   = s"$prefix${state.predicates}"
            Right(state.spell(field, name).copy(
              names = state.names.updated(name, field.binding),
              order = state.order :+ field.binding,
              predicates = state.predicates + 1
            ))
          case NVDisasm.FieldKind.Immediate | NVDisasm.FieldKind.SignedImmediate
              if state.bank == Spelling.Bank.Number =>
            Right(state.spell(field, s"0x${InstructionSemantics.ConstantBank}").copy(bank = Spelling.Bank.Offset))
          case NVDisasm.FieldKind.Immediate | NVDisasm.FieldKind.SignedImmediate
              if state.bank == Spelling.Bank.Offset =>
            val binding = form.encodedBinding(field)
            val offset  = 0x10L + 0x100L * state.constants.size
            Right(state.spell(field, s"0x${offset.toHexString}").copy(
              order = state.order :+ binding,
              constants = state.constants :+ (binding, offset),
              bank = Spelling.Bank.Outside
            ))
          case NVDisasm.FieldKind.Immediate | NVDisasm.FieldKind.SignedImmediate
              if (field.default.nonEmpty && Indirect(mnemonic) && mnemonic.endsWith("U")) || mnemonic == "RET" =>
            Right(state.spell(field, "0x0").copy(bank = Spelling.Bank.Outside))
          // an address of a zero register alone still spells its offset: `[RZ+0x10]`
          case NVDisasm.FieldKind.Immediate | NVDisasm.FieldKind.SignedImmediate
              if field.default.nonEmpty && state.zero =>
            Right(state.spell(field, "0x10").copy(bank = Spelling.Bank.Outside, zero = false))
          case NVDisasm.FieldKind.Immediate | NVDisasm.FieldKind.SignedImmediate if field.default.nonEmpty =>
            Right(state.copy(bank = Spelling.Bank.Outside))
          case NVDisasm.FieldKind.Immediate | NVDisasm.FieldKind.SignedImmediate =>
            Right(state.spell(field, if (AbsoluteTargets(mnemonic)) "0x20" else "0x1").copy(bank =
              Spelling.Bank.Outside
            ))
          case NVDisasm.FieldKind.RelativeImmediate                       => Right(state.spell(field, "0x20"))
          case kind if kind.isFloatingImmediate && field.default.nonEmpty => Right(state)
          case kind if kind.isFloatingImmediate                           => Right(state.spell(field, "1"))
          // CS2R and CS2UR read the counters, as a pair unless `.32`
          case NVDisasm.FieldKind.SpecialRegister if counters =>
            symbol("SR_CLOCKLO", "SR_LANEID")
          case NVDisasm.FieldKind.SpecialRegister               => symbol("SR_LANEID")
          case NVDisasm.FieldKind.PredicateRegister             => symbol("PR")
          case kind if kind.isOperand && field.default.nonEmpty => Right(state)
          case _                                                => symbol()
        }
      }.map(next =>
        if (
          next.zero && field.category.isOperand &&
          !PartialFunction.cond(field.category) {
            case NVDisasm.FieldKind.ZeroRegister | NVDisasm.FieldKind.ZeroUniformRegister => true
          }
        )
          next.copy(zero = false)
        else next
      )
    }
  }

  /** The bindings `text` of `form` reads as. Text that reads as several, as a predicate written alone where two
    * predicate operands default, takes the reading that binds each predicate `spelt` names to its number.
    */
  def decode(
      database: NVDisasm.Database,
      form: NVDisasm.Form,
      text: String,
      spelt: Map[NVDisasm.Syntax.Field, String]
  ): Either[String, Map[String, BigInt]] = FormatParser.parse(database, form, 0, text).left.flatMap { failure =>
    val wanted = spelt.toVec.collect {
      case (field, Predicate(number)) if field.category.isPredicateOperand => field.binding -> BigInt(number)
    }
    Option.when(Ambiguous.matches(failure) && wanted.nonEmpty)(()).flatMap(_ =>
      FormatParser.candidates(database, form, 0, text).toOption.map(_._1.filter(bound =>
        wanted.forall((binding, value) => bound.get(binding).contains(value))
      ))
    ).collect { case Vec(bindings) => bindings }.toRight(failure)
  }

  def immediate(field: NVDisasm.Syntax.Field): Boolean =
    field.category == NVDisasm.FieldKind.Immediate || field.category == NVDisasm.FieldKind.SignedImmediate

  /** The immediate operand a failed condition sets, and the value it requires, where the condition equates one with a
    * number, as `.16864 with 8-bit data requires id2 == 0` does.
    */
  // the syntax fields of one instruction form
  @SuppressWarnings(Array("bonsai:keyed-lookup-in-loop"))
  private def forced(form: NVDisasm.Form, fields: Vec[NVDisasm.Syntax.Field], failure: String)
      : Option[(NVDisasm.Syntax.Field, String)] = {
    import ConditionExpression.*
    @tailrec
    def equated(expression: ConditionExpression): Option[(String, BigInt)] = expression match {
      case Binary(BinaryOperator.Equal, Field(name, None), Number(value)) => Some((name, value))
      case Binary(BinaryOperator.Implies, _, consequence)                 => equated(consequence)
      case _                                                              => None
    }
    form.conditions.filter(condition => failure.endsWith(condition.message)).flatMap(condition =>
      equated(condition.expression)
    ).flatMap((name, value) =>
      fields.find(field => field.binding == name && immediate(field)).map(_ -> s"0x${value.toString(16)}")
    ).headOption
  }

  /** Every instance of a form, under `mnemonic`: every opcode spelling and value of each required modifier together,
    * with one optional modifier where the encoding accepts none of those alone, then each value of each optional
    * modifier alone, as far as the encoding accepts them and up to a bound, then the first of them again with the first
    * predicate that has a default written out, and with every one. With `pairs`, instances also hold each pair of
    * opcode and modifier values together, up to a bound. Or why none can be written.
    */
  def instances(
      name: Option[String],
      mnemonic: String,
      formName: String
  ): Either[String, Vec[Instance]] = report(name, mnemonic, formName, pairs = false).map(_.instances)

  /** The [[instances]], the further rows written with a predicate that has a default, which stand in for an instance of
    * the same opcode that does not lower, and the reason of each row the encoding refused.
    */
  def report(
      name: Option[String],
      mnemonic: String,
      formName: String,
      pairs: Boolean
  ): Either[String, (instances: Vec[Instance], alternates: Vec[Instance], dropped: Vec[String])] = for {
    target <- target(name)
    database = target.database
    form <- database.byForm.get(formName).toRight(s"no form $formName")
    fields = NVDisasm.Syntax.fields(form.syntax)
    spelt <- spelling(database, form, fields, mnemonic, predicates = 0)
    defaulted = fields.count(field => field.category.isPredicateOperand && field.default.nonEmpty)
    writing   =
      Vec.tabulate(defaulted)(index => spelling(database, form, fields, mnemonic, index + 1)).flatMap(_.toOption)
    opcodes  = form.opcodes.map(_.name).filter(_.takeWhile(_ != '.') == mnemonic).distinct
    choices  = SASSModifiers.of(database, fields)
    required = choices.filter(_.required)
    found <- {
      def attempt(operands: Spelling): Either[Vec[String], (Vec[(String, Written)], Vec[String])] = {
        val failures = mutable.LinkedHashSet.empty[String]
        val dropped  = mutable.ArrayBuffer.empty[String]
        val written  = mutable.HashMap.empty[(String, Map[NVDisasm.Syntax.Field, String]), Option[(String, Written)]]
        // a combination whose encoding forces an immediate, such as a sparsity selector of zero, takes that value
        def render(
            opcode: String,
            chosen: Map[NVDisasm.Syntax.Field, String],
            operands: Spelling
        ): Either[String, (String, Written)] = {
          // a condition-code test is written on the CC operand, which otherwise keeps its default
          def spell(field: NVDisasm.Syntax.Field) = operands.text.get(field).orElse(chosen.get(field)).orElse(
            Option.when(field.kind == "CC" && field.default.nonEmpty && chosen.keys.exists(_.kind == "Test"))("CC")
          )
          val spelt = fields.flatMap(field => spell(field).map(field -> _)).toMap
          FormatParser.render(form, opcode, spell(_)).flatMap(decode(database, form, _, spelt))
            .flatMap(_ => FormatParser.render(form, opcode, spell(_), braced = false))
            .fold(
              failure =>
                forced(form, fields, failure).filterNot((field, value) => operands.text.get(field).contains(value))
                  .map((field, value) => render(opcode, chosen, operands.spell(field, value)))
                  .collectFirst { case found @ Right(_) => found }
                  .getOrElse {
                    failures += failure
                    Left(failure)
                  },
              found =>
                Right((found, Written(target.sm, formName, opcode, fields.map(spell(_).getOrElse("")))))
            )
        }
        def text(opcode: String, chosen: Map[NVDisasm.Syntax.Field, String]): Option[(String, Written)] =
          written.getOrElseUpdate(
            (opcode, chosen),
            render(opcode, chosen, operands).fold(
              failure => {
                dropped += failure
                None
              },
              Some(_)
            )
          )
        val combinations = required.foldLeft(LazyList(Map.empty[NVDisasm.Syntax.Field, String]))((partial, choice) =>
          partial.flatMap(chosen => choice.values.map(value => chosen.updated(choice.field, value)))
        )
        val product = LazyList.from(opcodes).flatMap(opcode => combinations.map(opcode -> _))
        // where no combination of the required modifiers is legal alone, each takes one optional modifier as well
        val optional = choices.filterNot(_.required)
        val combined = product.take(SASSModifiers.Attempts)
          .flatMap((opcode, chosen) => text(opcode, chosen).map(found => (opcode, chosen, found))).take(
            Variants
          ).toVec match {
          case Vec() =>
            product.take(SASSModifiers.Attempts).flatMap((opcode, chosen) =>
              optional.view.flatMap(choice =>
                choice.values.view.map(chosen.updated(choice.field, _))
                  .flatMap(extended => text(opcode, extended).map(found => (opcode, extended, found)))
              ).headOption
            ).take(Variants).toVec
          case found => found
        }
        val alone = combined.headOption.toVec.flatMap { (opcode, chosen, _) =>
          opcodes.flatMap(other => text(other, chosen)) ++ choices.flatMap(choice =>
            choice.values.flatMap(value => text(opcode, chosen.updated(choice.field, value)))
          )
        }
        val single = (alone ++ combined.map(_._3)).distinctBy(_._1).take(Variants * 2)
        // rows that between them hold every pair of opcode and modifier values the encoding accepts together
        def covering(opcode: String, base: Map[NVDisasm.Syntax.Field, String]): Vec[(String, Written)] = {
          type Pair = ((Int, String), (Int, String))
          val slots  = None +: choices.map(choice => Option(choice.field))
          val values = opcodes +: choices.map(_.values)
          val fixed  = slots.zipWithIndex.flatMap((field, slot) =>
            field.fold(Option(slot -> opcode))(base.get(_).map(slot -> _))
          ).toMap
          def within(picks: Map[Int, String]): Set[Pair] =
            Vec.from(picks).sortBy(_._1).combinations(2).map(pair => (pair(0), pair(1))).toSet
          val wanted = for {
            first  <- slots.indices.iterator
            second <- ((first + 1) until slots.size).iterator
            low    <- values(first).iterator
            high   <- values(second).iterator
          } yield ((first, low), (second, high))
          wanted.foldLeft((Set.empty[Pair], Vec.empty[(String, Written)])) { case (state @ (covered, rows), pair) =>
            if (covered(pair) || rows.size >= Variants * 2) state
            else {
              val ((first, low), (second, high)) = pair
              val start                          = fixed.updated(first, low).updated(second, high)
              val grown = slots.indices.filterNot(start.contains).foldLeft(start)((picks, slot) =>
                values(slot).map(value =>
                  value -> (within(picks.updated(slot, value)) -- covered -- within(picks)).size
                )
                  .maxByOption(_._2).filter(_._2 > 0).fold(picks)((value, _) => picks.updated(slot, value))
              )
              Vec(grown, start).iterator.flatMap(picks =>
                text(picks(0), picks.flatMap((slot, value) => slots(slot).map(_ -> value))).map(picks -> _)
              ).nextOption().fold((covered + pair, rows))((picks, row) => (covered ++ within(picks), rows :+ row))
            }
          }._2
        }
        val paired = Option.when(pairs)(combined).flatMap(_.headOption)
          .fold(Vec.empty[(String, Written)])((opcode, chosen, _) => covering(opcode, chosen))
          .filterNot(found => single.exists(_._1 == found._1)).distinctBy(_._1)
        val found = single ++ paired
        Either.cond(found.nonEmpty, (found, Vec.from(dropped)), Vec.from(failures))
      }
      // An accumulating form writes the register one of its inputs reads.
      // Inputs count every written operand after the destination, immediates included.
      def tie(
          current: Spelling,
          input: Vec[NVDisasm.Syntax.Field] => Option[NVDisasm.Syntax.Field]
      ): Option[Spelling] = {
        val written = fields.filter(field => field.category.isOperand && current.text.contains(field))
        for {
          destination <- written.find(_.category.isRegister)
          tied        <- input(written.dropWhile(_ != destination).drop(1)).filter(_.category.isRegister)
          text        <- current.text.get(destination)
        } yield current.spell(tied, text)
      }
      // Some encodings constrain operands: two must be the same register, or one must be negated or zero.
      def adjusted(current: Spelling, failures: Vec[String]): Vec[Spelling] = {
        def respell(binding: String)(change: String => String) =
          fields.find(_.binding == binding).flatMap(field => current.text.get(field).map(text => (field, change(text))))
        def same(first: String, second: String) = fields.find(_.binding == first).flatMap(current.text.get).map(text =>
          fields.filter(_.binding == second).foldLeft(current)(_.spell(_, text))
        )
        // the register after `binding`'s, for operands that must form a pair
        def next(binding: String, target: String) =
          fields.find(_.binding == binding).flatMap(current.text.get).collect {
            case Numbered(bank, index) => s"$bank${index.toInt + 1}"
          }.flatMap(text => fields.find(_.binding == target).map(current.spell(_, text)))
        lazy val unspelt =
          fields.filter(field => immediate(field) && field.default.nonEmpty && !current.text.contains(field))
        failures.collectFirst {
          case Same(first, second)     => same(first, second).toVec
          case Matching(first, second) => same(first, second).toVec
          // the tcgen05 products take the instruction descriptor in the register after the metadata address
          case Combined("URe", "URh")  => next("URe", "URh").toVec
          case Combined(first, second) => tabled(current, first, second) ++ next(second, first).toVec
          // UTCBAR names a multicast mask only under .MULTICAST
          case Unicast() if mnemonic == "UTCBAR" => respell("URc")(_ => "URZ").map(current.spell(_, _)).toVec
          case Pair(first, second)               => next(first, second).toVec
          case Adjacent(first, second)           => next(first, second).toVec
          case Odd(binding)                      => next("Rb", binding).orElse(next(binding, binding)).toVec
          case Aligned(first, second)            => next(first, second).toVec
          // an operand left at its default can read as either of two encodings: spell its immediates out
          case Ambiguous() =>
            Vec(unspelt.foldLeft(current)(_.spell(_, "0x1"))).filter(_ != current)
          case Negative(binding) => respell(binding)(text => s"-$text").map(current.spell(_, _)).toVec
          case Zero(binding)     =>
            respell(binding)(text => s"${text.takeWhile(_ == '-')}RZ").map(current.spell(_, _)).toVec
          case Ignored(binding) => respell(binding)(_ => "RZ").map(current.spell(_, _)).toVec
          case TiedLast()       => tie(current, inputs => inputs.findLast(_.category.isRegister)).toVec
          case Tied(index)      => tie(current, _.lift(index.toInt - 1)).toVec
          // a register group the encoding aligns, such as the eight-register lane mask of a 2CTA product
          case failure if alignment(failure).nonEmpty =>
            alignment(failure).flatMap((binding, count) =>
              fields.find(_.binding == binding).flatMap(current.aligned(_, count))
            ).toVec
        }.getOrElse(Vec.empty)
      }
      def alignment(failure: String): Option[(String, Int)] =
        form.conditions.filter(condition => failure.endsWith(condition.message)).flatMap(condition =>
          modulus(condition.expression)
        ).headOption
      // a register pair the encoding takes from a table of legal combinations: the row for either register
      def tabled(current: Spelling, first: String, second: String): Vec[Spelling] = {
        val rows = form.conditions.map(_.expression).collectFirst {
          case ConditionExpression.Call(
                BuiltinCall.Defined,
                Vec(
                  ConditionExpression.Call(
                    BuiltinCall.Table(table),
                    Vec(
                      ConditionExpression.Field(`first`, None),
                      ConditionExpression.Field(`second`, None)
                    )
                  )
                )
              ) => table
        }.flatMap(database.byTable.get).fold(Vec.empty[NVDisasm.Row])(_.rows)
        val pair                                    = Vec(first, second)
        def anchored(anchor: Int): Option[Spelling] = for {
          bound         <- fields.find(_.binding == pair(anchor)).flatMap(current.text.get)
          (bank, index) <- bound match {
            case Numbered(bank, index) => Some((bank, BigInt(index)))
            case _                     => None
          }
          row   <- rows.find(_.inputs.lift(anchor).contains(index))
          other <- row.inputs.lift(1 - anchor)
          field <- fields.find(_.binding == pair(1 - anchor))
        } yield current.spell(field, s"$bank$other")
        Vec(anchored(0), anchored(1)).flatten
      }
      // the first adjustment that leads to instances, or the failures of the deepest spelling the first one leads to
      def search(
          current: Spelling,
          rounds: Int
      ): Either[Vec[String], (Spelling, Vec[(String, Written)], Vec[String])] =
        attempt(current).map((found, dropped) => (current, found, dropped)).left.flatMap { failures =>
          val tried = LazyList.from(if (rounds > 0) adjusted(current, failures) else Vec.empty[Spelling])
            .map(search(_, rounds - 1))
          tried.collectFirst { case found @ Right(_) => found }.orElse(tried.headOption).getOrElse(Left(failures))
        }
      search(spelt, 3).left.map(_.headOption.getOrElse(s"$formName has no opcode under $mnemonic")).map { base =>
        writing.flatMap(search(
          _,
          3
        ).toOption).foldLeft(Vec((base._1, base._2, Vec.empty[(String, Written)], base._3))) {
          (done, next) =>
            def fresh(rows: Vec[(String, Written)]) =
              rows.filterNot(found => done.exists(_._2.exists(_._1 == found._1)))
            done :+ (next._1, fresh(next._2.take(1)), fresh(next._2.drop(1)), next._3)
        }
      }
    }
  } yield {
    def instance(operands: Spelling)(found: (String, Written)): Instance =
      (target.sm, found._1, operands.names, operands.order, operands.constants, found._2)
    (
      instances = found.flatMap((operands, rows, _, _) => rows.map(instance(operands))),
      alternates = found.flatMap((operands, _, rows, _) => rows.map(instance(operands))),
      dropped = found.flatMap(_._4)
    )
  }

  /** The register and count of a condition that the register's index, URZ counting as one past it, is a multiple of the
    * count.
    */
  @tailrec
  private def modulus(expression: ConditionExpression): Option[(String, Int)] = {
    import BinaryOperator.*
    import ConditionExpression.*
    expression match {
      case Binary(Equal, Binary(Remainder, Binary(Add, Field(name, None), _), Number(count)), Number(zero))
          if zero == 0 && count > 1 =>
        Some(name -> count.toInt)
      case Binary(Implies, _, consequence) => modulus(consequence)
      case _                               => None
    }
  }

  private def render(expression: Expression): String = expression match {
    case Expression.Constant(value, _)                               => value.toString
    case Expression.Reference(name, attribute, _)                    => NVDisasm.bindingKey(name, attribute)
    case Expression.Scale(value, factor)                             => s"scale(${render(value)}, $factor)"
    case Expression.Multiply(value, factor)                          => s"${render(value)} * $factor"
    case Expression.Identity(first, second)                          => s"identity(${render(first)}, ${render(second)})"
    case Expression.FixedFloat(value, format)                        => s"${render(value)} as $format"
    case Expression.Relaxed(value)                                   => render(value)
    case Expression.FloatConvert(value = value, selector = selector) => s"float(${render(value)}, $selector)"
    case Expression.Lookup(name, arguments) => s"$name(${arguments.map(render(_)).mkString(", ")})"
  }

  @tailrec
  private def label(expression: Expression): String = expression match {
    case Expression.Constant(_, _)                => "const"
    case Expression.Reference(name, attribute, _) => NVDisasm.bindingKey(name, attribute)
    case Expression.Relaxed(value)                => label(value)
    case Expression.Scale(value, _)               => label(value)
    case Expression.Multiply(value, _)            => label(value)
    case Expression.FixedFloat(value, _)          => label(value)
    case Expression.FloatConvert(value = value)   => label(value)
    case Expression.Identity(first, _)            => label(first)
    case Expression.Lookup(name, _)               => name
  }

  private val Whitespace = "\\s+".r

  private def tokens(nodes: Vec[NVDisasm.Syntax]): Vec[View.Token] = nodes.flatMap {
    case NVDisasm.Syntax.Text(raw)    => Vec(View.Token.Text(Whitespace.replaceAllIn(raw, " ")))
    case NVDisasm.Syntax.Literal(raw) => Vec(View.Token.Text(raw))
    case field: NVDisasm.Syntax.Field =>
      val default = field.default.fold("")(value => s"($value)")
      Vec(View.Token.Slot(s"${field.kind}$default:${field.binding}", field.category.toString))
    case NVDisasm.Syntax.Group(open, close, children) => (View.Token.Text(open) +: tokens(children)) :+
        View.Token.Text(close)
    case NVDisasm.Syntax.Optional(marker, children) =>
      (View.Token.Text(s"[${marker.getOrElse("")}") +: tokens(children)) :+ View.Token.Text("]")
  }

  private def form(database: NVDisasm.Database, form: NVDisasm.Form): View.Form = {
    val fields   = NVDisasm.Syntax.fields(form.syntax, includeMarkedOptionals = true)
    val domains  = SassDomains.fields(database, form).toMap
    val operands = fields.filter(_.category.isOperand).map(field =>
      View.OperandSlot(
        field.binding,
        field.kind,
        Vec(field.default.map(value => s"default $value"), domains.get(field.binding).map(_.describe)).flatten
          .mkString("; ")
      )
    )
    val encoded = fields.flatMap(field =>
      domains.get(field.binding).toVec.flatMap(domain =>
        Vec(field.binding -> domain, form.encodedBinding(field) -> domain)
      )
    ).toMap
    val choices = fields.filterNot(_.category.isOperand).flatMap(field =>
      Option.when(database.vocabulary(field).nonEmpty)(
        View.Choice(s"${field.kind}:${field.binding}", database.vocabulary(field).map(_.name).distinct)
      )
    )
    val opcodes = form.opcodes.map(opcode => s"${opcode.name} = 0x${opcode.value.toString(16)}").distinct
    val opcode  = form.opcodes.map(_.value).distinct match {
      case Vec(value) =>
        form.opcodeFields.map(field => View.deposit(field.positions, value)).foldLeft(Map.empty[Int, Boolean])(_ ++ _)
      case _ => Map.empty[Int, Boolean]
    }
    val constants = form.fields.collect {
      case NVDisasm.Assignment(_, positions, Expression.Constant(value, _)) =>
        View.deposit(positions, value)
    }.foldLeft(Map.empty[Int, Boolean])(_ ++ _)
    View.Form(
      form.name,
      tokens(form.syntax),
      operands,
      choices,
      Vec("Opcode" -> opcodes.mkString(", ")) ++ Option.when(form.alternate)("Alternate" -> "yes").toVec,
      form.conditions.map(_.message).distinct,
      Some(View.Encoding(
        database.width,
        form.fields.map(field =>
          View.Field(
            label(field.expression),
            field.positions,
            s"${field.name} = ${render(field.expression)}" +
              encoded.get(label(field.expression)).fold("")(domain => s"; ${domain.describe}")
          )
        ),
        constants ++ opcode
      ))
    )
  }

  private val files = Vec(
    "Register"         -> "General purpose registers (R), 32 bits per thread; RZ reads as zero.",
    "UniformRegister"  -> "Uniform registers (UR), one value per warp; URZ reads as zero.",
    "Predicate"        -> "Predicate registers; PT is constant true.",
    "UniformPredicate" -> "Uniform predicate registers; UPT is constant true.",
    "BD"               -> "Convergence barrier registers (B).",
    "SpecialRegister"  -> "Special registers read with S2R and CS2R."
  )

  def registers(name: Option[String]): Vec[View.RegisterFile] = target(name).fold(
    _ => Vec.empty,
    target => {
      val database = target.database
      files.flatMap { (vocabulary, description) =>
        database.byVocabulary.get(vocabulary).map { symbols =>
          val named = symbols.values.filterNot(symbol =>
            vocabulary == "SpecialRegister" && symbol.name.startsWith("SR") && symbol.name.drop(2).forall(_.isDigit)
          )
          View.RegisterFile(
            vocabulary,
            description,
            named.sortBy(symbol => (symbol.value, symbol.name)).map(symbol =>
              View.Register(symbol.name, Some(symbol.value))
            )
          )
        }
      }
    }
  )

  val binary: Boolean = true

  def assemble(source: String, name: Option[String]): Either[String, String] = for {
    target  <- target(name)
    program <- Parser.parseProgram(source).left.map(_.message)
    bytes   <- Assembler(target).encode(program).left.map(_.message)
  } yield Hex.render(bytes)

  def disassemble(bytes: Vec[Byte], name: Option[String]): Either[String, String] = for {
    target  <- target(name)
    program <- Disassembler(target).decode(bytes).left.map(_.message)
    text    <- Printer.print(program).left.map(_.message)
  } yield text

  def controlFlow(image: Vec[Byte], function: String): Either[String, ControlFlow] = for {
    module  <- Cubin.decode(image).left.map(_.raw)
    kernel  <- module.kernels.find(_.name.raw == function).toRight(s"no SASS kernel '$function'")
    decoded <- Cubin.function(module, kernel)
  } yield ControlFlow.of(
    SASSControlFlowGraph.of(module.sm, decoded),
    index => decoded.instructions(index).address.raw.toLong
  )

  /** The kernel `function` of `image` as control flow, per-instruction register use, and decoded instructions. */
  def staticCode(
      image: Vec[Byte],
      function: String
  ): Either[String, (ControlFlowGraph, Vec[RegisterUse], Vec[DecodedInstruction])] = for {
    module <- Cubin.decode(image).left.map(_.raw)
    name   <- function.refine[NonEmpty[String]].left.map(_ => s"no SASS kernel '$function'")
    found  <- {
      val program = LoadedProgram(
        module,
        Map.empty,
        Workgroups.Sequential,
        instruction => Printer.print(instruction).toOption
      )
      try program.staticCode(name).left.map(_.message.raw)
      finally program.close()
    }
  } yield found

  val assemblyExample: String = "IADD3 R7, R7, 0x1, RZ;\nEXIT;\n"
  val binaryExample: String   = "/* 0x000000000000794d */ /* 0x000fea0003800000 */\n"

  /** A field's value as the instance encodes it, or a term over the offset fields, which are parameters. */
  private enum Partial {
    case Known(value: BigInt)
    case Symbolic(term: Term, boolean: Boolean)
  }

  /** `expression` with every reference but those to `parameters` evaluated under `bindings`, or why it cannot be. */
  private def partial(
      database: NVDisasm.Database,
      bindings: Map[String, BigInt],
      parameters: Set[String],
      expression: ConditionExpression
  ): Either[String, Partial] = {
    import BinaryOperator.*
    import ConditionExpression.*
    def references(expression: ConditionExpression): Boolean = expression match {
      case Field(name, attribute)          => parameters(NVDisasm.bindingKey(name, attribute))
      case Unary(_, value)                 => references(value)
      case Binary(_, left, right)          => references(left) || references(right)
      case Call(_, arguments)              => arguments.exists(references(_))
      case Conditional(condition, yes, no) => references(condition) || references(yes) || references(no)
      case _                               => false
    }
    def term(value: Partial): Term = value match {
      case Partial.Known(known)       => Term.Literal(known.toLong)
      case Partial.Symbolic(found, _) => found
    }
    def truth(value: Partial): Term = value match {
      case Partial.Symbolic(found, false) => Term.Binary("!=", found, Term.Literal(0L))
      case other                          => term(other)
    }
    def go(expression: ConditionExpression): Either[String, Partial] =
      if (!references(expression)) Legality.evaluate(database, expression, bindings).map(Partial.Known(_))
      else expression match {
        case Field(name, attribute) =>
          Right(Partial.Symbolic(Term.Variable(NVDisasm.bindingKey(name, attribute)), false))
        case Unary(UnaryOperator.LogicalNot, value) =>
          go(value).map(found => Partial.Symbolic(Term.Unary("~", truth(found)), true))
        case Binary(operator @ (LogicalAnd | LogicalOr | Implies), left, right) =>
          go(left).flatMap {
            case Partial.Known(known) =>
              operator match {
                case LogicalAnd if known == 0 => Right(Partial.Known(0))
                case LogicalOr if known != 0  => Right(Partial.Known(1))
                case Implies if known == 0    => Right(Partial.Known(1))
                case _                        => go(right)
              }
            case symbolic =>
              go(right).map {
                case Partial.Known(known) =>
                  operator match {
                    case LogicalAnd => if (known == 0) Partial.Known(0) else symbolic
                    case LogicalOr  => if (known != 0) Partial.Known(1) else symbolic
                    case _          =>
                      if (known != 0) Partial.Known(1) else Partial.Symbolic(Term.Unary("~", truth(symbolic)), true)
                  }
                case other =>
                  operator match {
                    case LogicalAnd => Partial.Symbolic(Term.Binary("&", truth(symbolic), truth(other)), true)
                    case LogicalOr  => Partial.Symbolic(Term.Binary("|", truth(symbolic), truth(other)), true)
                    case _          =>
                      Partial.Symbolic(Term.Binary("|", Term.Unary("~", truth(symbolic)), truth(other)), true)
                  }
              }
          }
        case Binary(operator, left, right) =>
          for {
            l     <- go(left)
            r     <- go(right)
            found <- operator match {
              case Equal        => Right(Term.Binary("==", term(l), term(r)) -> true)
              case NotEqual     => Right(Term.Binary("!=", term(l), term(r)) -> true)
              case Less         => Right(Term.Binary("<s", term(l), term(r)) -> true)
              case LessEqual    => Right(Term.Binary("<=s", term(l), term(r)) -> true)
              case Greater      => Right(Term.Binary("<s", term(r), term(l)) -> true)
              case GreaterEqual => Right(Term.Binary("<=s", term(r), term(l)) -> true)
              case Add          => Right(Term.Binary("+", term(l), term(r)) -> false)
              case Subtract     => Right(Term.Binary("-", term(l), term(r)) -> false)
              case Multiply     => Right(Term.Binary("*", term(l), term(r)) -> false)
              case BitwiseAnd   => Right(Term.Binary("&", term(l), term(r)) -> false)
              case BitwiseOr    => Right(Term.Binary("|", term(l), term(r)) -> false)
              case BitwiseXor   => Right(Term.Binary("^", term(l), term(r)) -> false)
              case Remainder    => Right(Term.Binary("%s", term(l), term(r)) -> false)
              case Divide       => Right(Term.Binary("/s", term(l), term(r)) -> false)
              case ShiftLeft    => Right(Term.Binary("<<", term(l), term(r)) -> false)
              case ShiftRight   => Right(Term.Binary(">>s", term(l), term(r)) -> false)
              case other        => Left(s"unsupported condition operator $other")
            }
          } yield Partial.Symbolic(found._1, found._2)
        case Conditional(condition, whenTrue, whenFalse) =>
          go(condition).flatMap {
            case Partial.Known(known) => go(if (known != 0) whenTrue else whenFalse)
            case _                    => Left("unsupported condition on an operand field")
          }
        case other => Left(s"unsupported condition $other")
      }
    go(expression)
  }

  /** The values `field` holds where `requirement` holds of it alone: a union of intervals within `low` to `high`. */
  private def intervals(requirement: Term, field: String, low: Long, high: Long): Option[Vec[(Long, Long)]] = {
    def complement(found: Vec[(Long, Long)]): Vec[(Long, Long)] = {
      val bounded = found :+ (high + 1, high + 1)
      val starts  = bounded.scanLeft(low)((next, interval) => math.max(next, interval._2 + 1))
      bounded.zip(starts).collect { case ((from, _), next) if from > next => (next, from - 1) }
    }
    def union(
        left: Vec[(Long, Long)],
        right: Vec[(Long, Long)]
    ): Vec[(Long, Long)] = {
      val merged = mutable.ArrayBuffer.empty[(Long, Long)]
      (left ++ right).sortBy(_._1).foreach { interval =>
        merged.lastOption match {
          case Some((from, to)) if interval._1 <= to + 1 =>
            merged(merged.length - 1) = (from, math.max(to, interval._2))
          case _ => merged.append(interval)
        }
      }
      Vec.from(merged)
    }
    def clip(from: Long, to: Long): Vec[(Long, Long)] =
      Option.when(math.max(from, low) <= math.min(to, high))((math.max(from, low), math.min(to, high))).toVec
    requirement match {
      case Term.Binary("<s", Term.Variable(`field`), Term.Literal(bound))  => Some(clip(low, bound - 1))
      case Term.Binary("<s", Term.Literal(bound), Term.Variable(`field`))  => Some(clip(bound + 1, high))
      case Term.Binary("<=s", Term.Variable(`field`), Term.Literal(bound)) => Some(clip(low, bound))
      case Term.Binary("<=s", Term.Literal(bound), Term.Variable(`field`)) => Some(clip(bound, high))
      case Term.Binary("==", Term.Variable(`field`), Term.Literal(value))  => Some(clip(value, value))
      case Term.Binary("!=", Term.Variable(`field`), Term.Literal(value))  => Some(complement(clip(value, value)))
      case Term.Binary("&", left, right)                                   =>
        for {
          l <- intervals(left, field, low, high)
          r <- intervals(right, field, low, high)
        } yield complement(union(complement(l), complement(r)))
      case Term.Binary("|", left, right) =>
        for {
          l <- intervals(left, field, low, high)
          r <- intervals(right, field, low, high)
        } yield union(l, r)
      case Term.Unary("~", value) => intervals(value, field, low, high).map(complement(_))
      case _                      => None
    }
  }

  /** The type of an offset field: an integer of its syntax width, narrowed to the values its encoding holds. */
  private def fieldType(form: NVDisasm.Form, binding: String): Option[(base: Type, low: Long, high: Long)] =
    form.declared.find(field => form.encodedBinding(field) == binding).flatMap { field =>
      field.arguments.flatMap(_.takeWhile(_.isDigit).toIntOption).filter(width => width > 0 && width <= 64).map {
        width =>
          val signed      = field.category == NVDisasm.FieldKind.SignedImmediate
          val (low, high) =
            if (signed) (-(1L << (width - 1)), (1L << (width - 1)) - 1L)
            else (0L, if (width == 64) Long.MaxValue else (1L << width) - 1L)
          val encoded = form.fields.collect {
            case NVDisasm.Assignment(_, positions, Expression.Reference(`binding`, None, _)) =>
              (0L, (1L << positions.size) - 1L)
            case NVDisasm.Assignment(
                  _,
                  positions,
                  Expression.Scale(Expression.Reference(`binding`, None, _), factor)
                ) =>
              (0L, ((1L << positions.size) - 1L) * factor.toLong)
          }
          (
            Type.Integer(width.unsafe[Int in 1 ~ 64], signed),
            encoded.map(_._1).foldLeft(low)(math.max),
            encoded.map(_._2).foldLeft(high)(math.min)
          )
      }
    }

  /** The type of each of an instance's offset fields and the requirements its encoding places on them: a condition that
    * bounds one field alone narrows its type, and the others, evaluated for every other field the instance fixes, must
    * hold. Conditions on the fixed fields alone hold for the instance, such as each register's range. An instance the
    * encoding tables do not parse reads its constants at fixed offsets.
    */
  // the conditions and domains of one instruction form
  @SuppressWarnings(Array("bonsai:linear-in-loop"))
  private def encoding(
      database: NVDisasm.Database,
      form: NVDisasm.Form,
      text: String,
      spelt: Map[NVDisasm.Syntax.Field, String],
      fields: Vec[String]
  ): (types: Map[String, Type], requirements: Vec[Term]) =
    if (fields.isEmpty) (Map.empty, Vec.empty)
    else decode(database, form, text, spelt).map(Legality.completeBindings(form, _)).fold(
      _ => (Map.empty, Vec.empty),
      { bindings =>
        val parameters = fields.toSet
        val domains    = fields.flatMap(field => fieldType(form, field).map(field -> _)).toMap
        val conditions = form.conditions.flatMap(condition =>
          partial(database, bindings -- parameters, parameters, condition.expression).toOption.collect {
            case Partial.Symbolic(term, _) => term
          }
        )
        val (bounds, requirements) = conditions.partition(condition =>
          domains.exists((field, domain) => intervals(condition, field, domain.low, domain.high).nonEmpty)
        )
        val types = domains.map { (field, domain) =>
          val allowed = bounds.flatMap(intervals(_, field, domain.low, domain.high)).foldLeft(
            Vec((domain.low, domain.high))
          )((current, bound) =>
            current.flatMap((from, to) =>
              bound.flatMap((low, high) =>
                Option.when(math.max(from, low) <= math.min(to, high))((math.max(from, low), math.min(to, high)))
              )
            )
          )
          field -> Type.Ranged(domain.base, allowed.map((low, high) => (low, high)))
        }
        (types, requirements)
      }
    )

  /** What `InstructionSemantics` lowers an instance with: its target, parsed instruction, the types of its constant
    * operands by offset, and the requirements its encoding gives.
    */
  private case class Lowering(
      target: Int >= 35,
      instruction: Instruction,
      constants: Map[Long, (name: String, tpe: Type)],
      requirements: Vec[Term]
  )

  private def lowering(instance: Instance, formName: String): Either[Unrendered, Lowering] = {
    val (sm, text, _, _, constants, _) = instance
    for {
      found <- (for {
        target   <- sm.refine[Int >= 35].left.map(_ => s"no SASS target sm_$sm")
        selected <- Target.parse(s"sm_$sm")
        form     <- selected.database.byForm.get(formName).toRight(s"no form $formName")
        program  <- Parser.parseProgram(s"${separated(text)};").left.map(_.message)
        parsed   <- program.statements.collectFirst { case Program.Statement.Operation(operation, _, _) => operation }
          .toRight(s"$text is not an instruction")
      } yield (target, selected, form, parsed)).left.map(Unrendered.Rejected(_))
      (target, selected, form, parsed) = found
      fields                           = encoding(
        selected.database,
        form,
        text,
        form.declared.zip(instance.written.texts).toMap,
        constants.map(_.binding)
      )
    } yield Lowering(
      target,
      parsed,
      constants.flatMap((binding, offset) => fields.types.get(binding).map(tpe => offset -> (binding, tpe))).toMap,
      fields.requirements
    )
  }

  /** The definition `instruction` lowers to on the target `name`, each register and predicate under its own spelling
    * and each constant operand at its own offset.
    */
  def definition(name: String, instruction: Instruction): Either[Unrendered, Definition] =
    target(Some(name)).left.map(Unrendered.Rejected(_)).flatMap(selected =>
      InstructionSemantics.describe(
        instruction.mnemonic.raw,
        selected.sm,
        instruction,
        Map.empty,
        Map.empty,
        Vec.empty,
        Vec.empty
      )
    )

  /** The definition an instance lowers to, under the operand table's names in its operand order, with its constant
    * operands' offsets as parameters.
    */
  def definition(instance: Instance, mnemonic: String, formName: String): Either[Unrendered, Definition] = {
    val (_, _, operands, order, _, _) = instance
    for {
      lowered    <- lowering(instance, formName)
      definition <- InstructionSemantics.describe(
        mnemonic,
        lowered.target,
        lowered.instruction,
        operands,
        lowered.constants,
        order,
        lowered.requirements
      )
    } yield {
      // an offset the definition does not read, as where a comparison ignores its sources, constrains nothing
      val parameters = definition.parameters.map(_.name).toSet
      definition.copy(requirements = definition.requirements.filter(mentions(_).subsetOf(parameters)))
    }
  }

  private def machine(instance: Instance, mnemonic: String, formName: String)
      : Vec[Either[Unrendered, Definition]] = {
    val (_, _, operands, order, _, _) = instance
    lowering(instance, formName).fold(
      failure => Vec(Left(failure)),
      lowered =>
        InstructionSemantics.machine(
          mnemonic,
          lowered.target,
          lowered.instruction,
          operands,
          lowered.constants,
          order,
          lowered.requirements
        )
    )
  }

  private def mentions(term: Term): Set[String] = term match {
    case Term.Variable(name)                         => Set(name)
    case Term.Unary(_, value)                        => mentions(value)
    case Term.Binary(_, left, right)                 => mentions(left) ++ mentions(right)
    case Term.Call(_, arguments)                     => arguments.toSet.flatMap(mentions(_))
    case Term.Select(condition, whenTrue, whenFalse) =>
      mentions(condition) ++ mentions(whenTrue) ++ mentions(whenFalse)
    case _ => Set.empty
  }

  private val machined =
    ConcurrentHashMap[(View.Entry, View.Form), Vec[(instance: Instance, outcome: Either[Unrendered, Definition])]]()

  private val instanced = ConcurrentHashMap[(View.Entry, View.Form), Either[String, Vec[Instance]]]()

  override protected def clearOutcomes(): Unit = {
    machined.clear()
    instanced.clear()
  }

  private def instances(entry: View.Entry, form: View.Form): Either[String, Vec[Instance]] =
    instanced.computeIfAbsent((entry, form), _ => instances(entry.target, entry.mnemonic, form.name))

  private val orderingOnly: OrderingOnly = OrderingOnly(
    ("PREEXIT", ".*", "dependent launches wait for kernel completion, so there is no early launch to release."),
    ("ENDCOLLECTIVE", ".*", "the VM checks the warp synchronisation it closes at load, so it runs nothing."),
    (
      "USETMAXREG",
      "usetmaxreg(Alloc)?__(Ib|URb)_dealloc",
      "the VM does not bound a warp's registers, so register-count hints have no effect."
    ),
    ("UTMACCTL", ".*", "the VM reads tensor maps when used, so there is no tensor-map cache to control."),
    (
      "WARPGROUP",
      "warpgroup_(arrive|depbar)_",
      "warpgroup matrix products complete when issued, so no group is pending."
    )
  )

  override def semanticsOf(entry: View.Entry, form: View.Form): Semantics =
    orderingOnly.semantics(entry.mnemonic, form.name).getOrElse(machineSemantics(entry, form))

  private def machineSemantics(entry: View.Entry, form: View.Form): Semantics = {
    val outcomes = machined.computeIfAbsent(
      (entry, form),
      _ =>
        instances(entry, form).toOption.toVec.flatten.flatMap(instance =>
          machine(instance, entry.mnemonic, form.name).map((instance, _))
        )
    )
    val defined = machineDefinitions(entry, form)(
      outcomes.flatMap((instance, outcome) => outcome.toOption.map(Described(instance.text, _)))
    )
    val reasons = outcomes.collect { case (_, Left(Unrendered.Undefined(reason))) => reason }.distinct
    withMachineDefinitions(entry, form, defined, reasons)
  }

  protected def render(entry: View.Entry, form: View.Form): Either[Unavailable, Vec[Described]] = {
    val results = instances(entry, form).map(
      _.map(instance => instance -> definition(instance, entry.mnemonic, form.name))
    )
    val defined = results.toOption.toVec.flatten.flatMap((instance, result) =>
      result.toOption.map(Described(instance.text, _))
    )
    Either.cond(
      defined.nonEmpty,
      defined,
      SASSReasons.unavailable(
        entry,
        form,
        target(entry.target).toOption.map(_.database),
        results.map(_.flatMap(_._2.left.toOption))
      )
    )
  }
}
