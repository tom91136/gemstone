package net.kurobako.gemstone.codegen

import NativeAPIs.*

/** The exception boundary of a facade. The hand-written sources define each exported function under the internal symbol
  * `gemstone_impl_<name>`, through the labels in `<prefix>_impl_names.h`. The generated boundary defines the exported
  * name, calls the implementation, and turns an escaping exception into the API's error code.
  */
object NativeBoundary {

  /** A C function signature, with parameter types only. */
  case class Signature(
      name: String,
      returnType: String,
      parameters: Vector[String],
      libc: Boolean = false,
      symbol: Option[String] = None
  ) {
    def exported: String = symbol.getOrElse(name)

    def variadic: Boolean = parameters.lastOption.contains("...")

    private def result: String = if (returnType.endsWith("*")) returnType else s"$returnType "

    def declaration(declared: String, suffix: String = ""): String =
      s"$result$declared(${parameters.mkString(", ")})$suffix"

    def definition(declared: String, suffix: String = ""): String = {
      val named = parameters.zipWithIndex.map((parameter, index) =>
        if (parameter == "...") parameter
        else if (parameter.contains("(*)")) parameter.replace("(*)", s"(*p$index)")
        else s"$parameter p$index"
      )
      s"$result$declared(${named.mkString(", ")})$suffix"
    }

    def arguments: String =
      parameters.indices.filterNot(index => parameters(index) == "...").map(index => s"p$index").mkString(", ")
  }

  private enum Kind derives CanEqual {
    case Status(failure: Failure)
    case Handle(failure: Failure)
    case Pointer
    case Text
    case Terminating
    case Libc
  }

  def implName(name: String): String = s"gemstone_impl_$name"

  def boundaryName(name: String): String = s"gemstone_boundary_$name"

  private def hostGuarded(entries: Vector[(Boolean, String)], separator: String = "\n"): String =
    entries
      .foldLeft(Vector.empty[(Boolean, Vector[String])]) { case (groups, (libc, text)) =>
        groups.lastOption match {
          case Some((last, texts)) if last == libc => groups.init :+ (libc, texts :+ text)
          case _                                   => groups :+ (libc, Vector(text))
        }
      }
      .map { case (libc, texts) =>
        val body = texts.mkString(separator)
        if (libc) s"#if !defined(_WIN32)\n$body\n#endif" else body
      }
      .mkString(separator)

  private def classify(policy: Boundary, signature: Signature): Kind =
    if (signature.libc) Kind.Libc else classifyApi(policy, signature)

  private def classifyApi(policy: Boundary, signature: Signature): Kind = {
    val failures = policy.failures.map(failure => failure.cType -> failure).toMap
    val result   = signature.returnType.trim
    val reported = signature.parameters.lastOption.filter(_.endsWith(" *")).flatMap(last =>
      failures.get(last.stripSuffix(" *"))
    )
    failures.get(result) match {
      case Some(failure) => Kind.Status(failure)
      case None          =>
        if (result == "const char *") Kind.Text
        else if (reported.isDefined && result != "void") Kind.Handle(reported.get)
        else if (result.endsWith("*")) Kind.Pointer
        else Kind.Terminating
    }
  }

  private def code(failure: Failure): String =
    s"gemstone::boundary::failure<${failure.cType}>(${failure.outOfMemory}, ${failure.unknown})"

  // the open family takes its creation mode from the variadic arguments, which the implementation reads again as a fixed one
  private def libcBody(signature: Signature): String = {
    val flags = s"p${signature.parameters.size - 2}"
    val mode  = s"p${signature.parameters.size - 1}"
    val read  =
      if (!signature.variadic) ""
      else
        s"""  mode_t $mode = 0;
           |  bool wantsMode = ($flags & O_CREAT) != 0;
           |#ifdef O_TMPFILE
           |  wantsMode = wantsMode || ($flags & O_TMPFILE) == O_TMPFILE;
           |#endif
           |  if (wantsMode) {
           |    va_list arguments;
           |    va_start(arguments, $flags);
           |    $mode = static_cast<mode_t>(va_arg(arguments, int));
           |    va_end(arguments);
           |  }
           |""".stripMargin
    val arguments = if (signature.variadic) s"${signature.arguments}, $mode" else signature.arguments
    s"""$read  try { return ${signature.name}($arguments); } catch (const std::bad_alloc &) { errno = ENOMEM; return -1; } catch (...) { errno = EIO; return -1; }"""
  }

  private def statusBody(signature: Signature, failure: Failure, recorder: Option[Recorder]): String = {
    val call  = s"${signature.name}(${signature.arguments})"
    val fault = code(failure)
    val plain = s"  try { return $call; } catch (...) { return $fault; }"
    recorder.filter(_.failure == failure.cType) match {
      case None        => plain
      case Some(store) =>
        store.unrecorded.find(_.name == signature.name) match {
          case Some(entry) if entry.statuses.isEmpty => plain
          case Some(entry)                           =>
            val keep = entry.statuses.map(status => s"status != $status").mkString(" && ")
            s"""  try {
               |    const auto status = $call;
               |    if ($keep) ${store.function}(status);
               |    return status;
               |  } catch (...) {
               |    const auto status = $fault;
               |    if ($keep) ${store.function}(status);
               |    return status;
               |  }""".stripMargin
          case None =>
            s"  try { return ${store.function}($call); } catch (...) { return ${store.function}($fault); }"
        }
    }
  }

  private def body(
      signature: Signature,
      kind: Kind,
      instrumentation: Option[GenerateCuptiCallbacks.Instrumentation],
      recorder: Option[Recorder]
  ): String = {
    val call = s"${signature.name}(${signature.arguments})"
    kind match {
      case Kind.Libc            => libcBody(signature)
      case Kind.Status(failure) =>
        instrumentation match {
          case Some(reported) =>
            val parameter = reported.params.fold("") { name =>
              val initialisers = reported.fields.zipWithIndex.map((field, index) => s".$field = p$index").mkString(", ")
              s"  gemstone::cuda::cupti::$name params{$initialisers};\n"
            }
            val argument = reported.params.fold("nullptr")(_ => "&params")
            s"""$parameter  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::${reported.callback}, $argument};
               |  try {
               |    const CUresult status = $call;
               |    call.returned(status);
               |    return status;
               |  } catch (...) {
               |    const CUresult error = ${code(failure)};
               |    call.returned(error);
               |    return error;
               |  }""".stripMargin
          case None => statusBody(signature, failure, recorder)
        }
      case Kind.Handle(failure) =>
        val last = s"p${signature.parameters.size - 1}"
        s"""  try { return $call; } catch (...) {
           |    const auto code = ${code(failure)};
           |    if ($last) *$last = code;
           |    return {};
           |  }""".stripMargin
      case Kind.Pointer     => s"  try { return $call; } catch (...) { return {}; }"
      case Kind.Text        => s"  try { return $call; } catch (...) { return gemstone::boundary::UnknownFailureText; }"
      case Kind.Terminating =>
        val statement = if (signature.returnType.trim == "void") s"$call;" else s"return $call;"
        s"  try { $statement } catch (...) { gemstone::boundary::unreportable(); }"
    }
  }

  private def check(signature: Signature, kind: Kind): String = {
    val name                       = boundaryName(signature.exported)
    val zeros                      = signature.parameters.filterNot(_ == "...").map(parameter => s"zero<$parameter>()")
    def call                       = s"$name(${zeros.mkString(", ")})"
    def expected(failure: Failure) = s"(outOfMemory ? ${failure.outOfMemory} : ${failure.unknown})"
    val (kindName, lambda)         = kind match {
      case Kind.Status(failure) => ("Status", s"[](bool outOfMemory) { return $call == ${expected(failure)}; }")
      case Kind.Handle(failure) =>
        val arguments = (zeros.init :+ "&code").mkString(", ")
        (
          "Handle",
          s"[](bool outOfMemory) { ${failure.cType} code{}; return $name($arguments) == nullptr && code == ${expected(failure)}; }"
        )
      case Kind.Pointer => ("Pointer", s"[](bool) { return $call == nullptr; }")
      case Kind.Text    =>
        ("Text", s"[](bool) { return std::string_view($call) == gemstone::boundary::UnknownFailureText; }")
      case Kind.Terminating => ("Terminating", s"[](bool) { $call; return false; }")
      case Kind.Libc        =>
        (
          "Libc",
          s"[](bool outOfMemory) { errno = 0; return $call == -1 && errno == (outOfMemory ? ENOMEM : EIO); }"
        )
    }
    s"""  Case{.name = "${signature.exported}", .kind = Kind::$kindName, .check = $lambda},"""
  }

  /** Signatures of the functions the hand-written sources define, sorted by exported name. */
  def definitions(
      functions: Vector[GenerateOfficialAPIManifest.Function],
      implemented: Set[String],
      policy: Boundary
  ): Vector[Signature] = {
    val aliasNames = policy.aliases.map(_._1).toSet
    val manifest   = functions.collect {
      case function if implemented(function.name.raw) && !aliasNames(function.name.raw) =>
        val open = function.functionType.indexOf('(')
        Signature(function.name.raw, function.functionType.substring(0, open).trim, function.parameters.map(_.raw))
    }
    val clash =
      policy.extras.map(extra => extra.symbol.getOrElse(extra.name)).toSet.intersect(functions.map(_.name.raw).toSet)
    require(clash.isEmpty, s"extra functions declared by the manifest: ${clash.toVector.sorted}")
    (manifest ++ policy.extras.map(extra =>
      Signature(extra.name, extra.returnType, extra.parameters, extra.libc, extra.symbol)
    )).sortBy(_.exported)
  }

  /** The generated sources of the boundary, keyed by file name. `stubs` are the exported functions that are generated
    * not-supported definitions rather than boundaries, and `windowsStubs` those that only Windows libraries export.
    */
  def render(
      platform: Platform,
      functions: Vector[GenerateOfficialAPIManifest.Function],
      implemented: Set[String],
      stubs: Set[String],
      tables: Vector[GenerateOfficialAPIManifest.DispatchTable],
      policy: Boundary,
      driverCalls: Map[String, GenerateCuptiCallbacks.Instrumentation] = Map.empty,
      windowsStubs: Set[String] = Set.empty
  ): Vector[(String, String)] = {
    val prefix      = s"gemstone_${platform.name}"
    val definitions = this.definitions(functions, implemented, policy)
    val defined     = definitions.map(_.exported).toSet
    require(
      policy.aliases.map(_._1).distinct.size == policy.aliases.size,
      s"${platform.name}: duplicate boundary alias"
    )
    policy.renamed.foreach(name =>
      require(defined(name), s"${platform.name}: renamed $name has no hand-written definition")
    )
    policy.aliases.foreach { (alias, target) =>
      require(defined(target), s"${platform.name}: alias $alias targets $target, which has no hand-written definition")
      require(!defined(alias) && !stubs(alias), s"${platform.name}: alias $alias is also defined or unsupported")
    }
    val kinds      = definitions.map(signature => signature -> classify(policy, signature))
    val reports    = definitions.map(signature => signature.exported -> driverCalls.get(signature.exported)).toMap
    val signatures = definitions.map(signature => signature.exported -> signature).toMap
    val exports    = definitions.map(signature => signature.exported -> (if (signature.libc) "libc" else "boundary")) ++
      policy.aliases.map((alias, _) => alias -> (if (driverCalls.contains(alias)) "boundary" else "alias")) ++
      stubs.toVector.map(_ -> "stub") ++
      windowsStubs.toVector.map(_ -> "windows")
    val macros   = policy.renamed.map(name => s"#define $name ${implName(name)}")
    val includes = (macros ++ policy.leading ++ platform.preamble ++ policy.trailing).mkString("\n")

    val labels = hostGuarded(
      definitions.filterNot(signature => policy.renamed.contains(signature.name)).map(signature =>
        signature.libc -> signature.declaration(
          signature.name,
          " __asm__(GEMSTONE_ASM_PREFIX \"" + implName(signature.exported) + "\");"
        )
      )
    )
    val recording = policy.recorder.map(store =>
      s"${store.failure} ${store.function}(${store.failure} status) noexcept GEMSTONE_INTERNAL_API;"
    )
    val names =
      s"""#pragma once
         |
         |#include <gemstone/export.h>
         |
         |$includes
         |
         |extern "C" {
         |${(labels +: recording.toVector).mkString("\n")}
         |}
         |""".stripMargin

    val libcs        = definitions.exists(_.libc)
    val declarations = hostGuarded(
      definitions.map(signature =>
        signature.libc -> signature.declaration(
          boundaryName(signature.exported),
          " noexcept __asm__(GEMSTONE_ASM_PREFIX " + (if (signature.libc) "GEMSTONE_LIBC_PREFIX " else "") + "\"" +
            signature.exported + "\") GEMSTONE_PUBLIC_API;"
        )
      ) ++ policy.aliases.map { (alias, target) =>
        false ->
          (if (driverCalls.contains(alias))
             signatures(target).declaration(
               boundaryName(alias),
               " noexcept __asm__(GEMSTONE_ASM_PREFIX \"" + alias + "\") GEMSTONE_PUBLIC_API;"
             )
           else
             s"decltype(${boundaryName(target)}) ${boundaryName(alias)} __asm__(GEMSTONE_ASM_PREFIX \"$alias\") GEMSTONE_PUBLIC_API;")
      }
    )
    val libcPrefix =
      if (libcs) "\n\n#ifndef GEMSTONE_LIBC_PREFIX\n#define GEMSTONE_LIBC_PREFIX \"\"\n#endif" else ""
    val guarded =
      policy.tableStatus.flatMap(cType => policy.failures.find(_.cType == cType)).toVector.flatMap(failure =>
        tables.map(table => table -> failure)
      )
    val guards       = guarded.nonEmpty || policy.handedOut.nonEmpty
    val guardInclude = if (!guards) "" else s"\n#include \"${prefix}_guards.hpp\""
    val cuptiInclude = if (driverCalls.isEmpty) "" else "\n#include \"cupti/gemstone_cupti_callbacks.hpp\""
    val boundaries   =
      s"""#pragma once
         |
         |#include <gemstone/export.h>
         |
         |#include "${prefix}_impl_names.h"$guardInclude$cuptiInclude$libcPrefix
         |
         |extern "C" {
         |$declarations
         |}
         |""".stripMargin

    val definitionsSource = hostGuarded(
      kinds.map((signature, kind) =>
        signature.libc ->
          s"${signature.definition(boundaryName(signature.exported), " noexcept")} {\n${body(signature, kind, reports(signature.exported), policy.recorder)}\n}"
      ),
      "\n\n"
    )
    val aliasDefinitions = policy.aliases.flatMap { (alias, target) =>
      Option.when(driverCalls.contains(alias)) {
        val signature = signatures(target)
        s"${signature.definition(boundaryName(alias), " noexcept")} {\n${body(signature, classify(policy, signature), driverCalls.get(alias), policy.recorder)}\n}"
      }
    }.mkString("\n\n")
    val aliasSource = policy.aliases.collect {
      case (alias, target) if !driverCalls.contains(alias) =>
        s"GEMSTONE_BOUNDARY_ALIAS(${boundaryName(target)}, ${boundaryName(alias)}, $alias, $target);"
    }.mkString("\n")
    val libcIncludes =
      if (libcs) "#include <cerrno>\n#include <cstdarg>\n\n#include <fcntl.h>\n\n" else ""
    val boundarySource =
      s"""$libcIncludes#include <gemstone/boundary.hpp>
         |
         |#include "${prefix}_boundaries.h"
         |
         |extern "C" {
         |$definitionsSource
         |
         |$aliasDefinitions
         |
         |$aliasSource
         |}
         |""".stripMargin

    val faultDefinitions = hostGuarded(definitions.map { signature =>
      val fault = s"gemstone_fault_${signature.exported}"
      val label = if (signature.libc) "GEMSTONE_FAULT_LIBC_LABEL" else "GEMSTONE_FAULT_LABEL"
      signature.libc ->
        (signature.declaration(fault, s" __asm__(GEMSTONE_ASM_PREFIX $label \"" + signature.exported + "\");") + "\n" +
          signature.declaration(fault, " { gemstone::fault::raise(); }"))
    })
    val faultLibc =
      if (libcs)
        "\n#ifndef GEMSTONE_FAULT_LIBC_LABEL\n#error \"GEMSTONE_FAULT_LIBC_LABEL selects the symbol prefix the faulting C library functions take\"\n#endif"
      else ""
    val recordingStub = policy.recorder.fold("") { store =>
      s"${store.failure} ${store.function}(${store.failure} status) noexcept { return status; }\n"
    }
    val faultSource =
      s"""#include <boundary_faults.hpp>
         |
         |$includes
         |
         |#ifndef GEMSTONE_FAULT_LABEL
         |#error "GEMSTONE_FAULT_LABEL selects the symbol prefix the faulting functions take"
         |#endif$faultLibc
         |
         |extern "C" {
         |$recordingStub$faultDefinitions
         |}
         |""".stripMargin

    val guardFailures =
      policy.tableStatus.fold(policy.failures)(cType => policy.failures.filter(_.cType == cType))
    val guardFiles = Option.when(guards) {
      def typeName(table: GenerateOfficialAPIManifest.DispatchTable) = table.name.raw.stripPrefix("_")
      def guarding(failure: Failure) = s"guardedFunction<${failure.outOfMemory}, ${failure.unknown}, Function>()"
      val selector                   = guardFailures match {
        case Vector(failure) => s"  return ${guarding(failure)};"
        case failures        =>
          val arms = failures.map(failure =>
            s"if constexpr (std::is_same_v<Result, ${failure.cType}>) return ${guarding(failure)};"
          )
          s"""  using Result = typename ResultOf<decltype(Function)>::type;
             |  ${arms.mkString("\n  else ")}
             |  else static_assert(!std::is_same_v<Result, Result>, "no failure code for this result type");""".stripMargin
      }
      val overloads = guarded.map { (table, failure) =>
        val fields = table.fields.map(field =>
          s"  guardField<${failure.outOfMemory}, ${failure.unknown}, &${typeName(table)}::${field.name.raw}>(table);"
        )
        s"inline void guard(${typeName(table)} *table) noexcept {\n${fields.mkString("\n")}\n}"
      }
      s"${prefix}_guards.hpp" ->
        s"""#pragma once
           |
           |#include <type_traits>
           |
           |#include <gemstone/boundary.hpp>
           |
           |#include "${prefix}_impl_names.h"
           |
           |namespace gemstone::boundary {
           |
           |template <auto Function> constexpr auto guarded() noexcept {
           |$selector
           |}
           |
           |${overloads.mkString("\n\n")}
           |
           |} // namespace gemstone::boundary
           |""".stripMargin
    }.toVector
    val tableCases = guarded.flatMap { (table, failure) =>
      table.fields.map { field =>
        val typeName = table.name.raw.stripPrefix("_")
        s"""  Case{.name = "$typeName.${field.name.raw}", .kind = Kind::Status, .check = [](bool outOfMemory) { return tableReports<${failure.outOfMemory}, ${failure.unknown}, &$typeName::${field.name.raw}, $typeName>(outOfMemory); }},"""
      }
    }
    val handedOutCases = policy.handedOut.map { extra =>
      val result  = extra.returnType.trim
      val failure = policy.failures.find(_.cType == result).getOrElse(
        throw IllegalArgumentException(s"${platform.name}: no failure code for the result $result of ${extra.name}")
      )
      s"""  Case{.name = "${extra.name}", .kind = Kind::Status, .check = [](bool outOfMemory) {
         |    using Pfn = $result (*)(${extra.parameters.mkString(", ")});
         |#ifdef GEMSTONE_FAULT_UNGUARDED
         |    const Pfn function = &Throwing<Pfn>::call;
         |#else
         |    const Pfn function = gemstone::boundary::guarded<&Throwing<Pfn>::call>();
         |#endif
         |    return handedOutReports<${failure.outOfMemory}, ${failure.unknown}>(outOfMemory, function);
         |  }},""".stripMargin
    }
    val calls =
      s"""#pragma once
         |
         |${if (libcs) "#include <cerrno>\n" else ""}#include <string_view>
         |
         |#include <boundary_faults.hpp>
         |#include <gemstone/boundary.hpp>
         |
         |#include "${prefix}_boundaries.h"
         |
         |namespace gemstone::fault {
         |inline const std::vector<Case> ${platform.name}Cases{
         |${hostGuarded(kinds.map((signature, kind) => signature.libc -> check(signature, kind)) ++
          tableCases.map(text => false -> text) ++ handedOutCases.map(text => false -> text))}
         |};
         |} // namespace gemstone::fault
         |""".stripMargin

    Vector(
      s"${prefix}_impl_names.h"    -> names,
      s"${prefix}_boundaries.h"    -> boundaries,
      s"${prefix}_boundaries.cpp"  -> boundarySource,
      s"${prefix}_faults.cpp"      -> faultSource,
      s"${prefix}_fault_cases.hpp" -> calls,
      s"${prefix}_exports.txt"     -> (exports.sortBy(_._1).map((name, kind) => s"$name\t$kind").mkString("\n") + "\n")
    ) ++ guardFiles
  }
}
