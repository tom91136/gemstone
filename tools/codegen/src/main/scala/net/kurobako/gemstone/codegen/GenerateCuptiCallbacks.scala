package net.kurobako.gemstone.codegen

import GenerateOfficialAPIManifest.*
import NativeAPIs.*
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import scala.util.matching.Regex
import upickle.default.read

object GenerateCuptiCallbacks {
  private val DriverCallback: Regex = raw"CUPTI_DRIVER_TRACE_CBID_(\w+)\s*=\s*(\d+),".r
  private val MetaStruct: Regex     = raw"(?s)typedef struct (\w+)_params_st \{(.*?)\} \1_params;".r
  private val Ignored: Set[String]  = Set("SIZE", "FORCE_INT")

  case class Instrumentation(callback: String, params: Option[String], fields: Vector[String])

  def driverCallbacks(header: String): Vector[(String, Int)] =
    DriverCallback
      .findAllMatchIn(header)
      .collect { case matched if !Ignored(matched.group(1)) => (matched.group(1), matched.group(2).toInt) }
      .toVector

  def metaStructs(header: String): Map[String, String] =
    MetaStruct.findAllMatchIn(header).map(matched => matched.group(1) -> matched.group(2).trim).toMap

  def fieldNames(fields: String): Vector[String] =
    fields.linesIterator.map(_.trim).filter(_.nonEmpty).map { line =>
      val declaration = line.stripSuffix(";").trim
      require(!declaration.contains('('), s"unsupported parameter field $declaration")
      declaration.takeWhile(_ != '[').split("[^A-Za-z0-9_]").filter(_.nonEmpty).last
    }.toVector

  def instrumented(
      platform: Platform,
      functions: Vector[Function],
      callbackIds: Map[String, Int],
      structs: Map[String, String]
  ): Map[String, Instrumentation] = platform.boundary.fold(Map.empty[String, Instrumentation]) { policy =>
    val implemented = platform.coverage match {
      case partial: Coverage.Partial => partial.implemented
      case Coverage.Complete         => functions.map(_.name.raw).toSet
      case Coverage.Vulkan           => Set.empty[String]
    }
    val definitions = NativeBoundary.definitions(functions, implemented, policy)
    val byExport    = definitions.map(signature => signature.exported -> signature).toMap
    def structure(name: String, arity: Int, fallback: Option[String] = None): Option[Instrumentation] =
      callbackIds.get(name).map { _ =>
        val params = structs
          .get(name)
          .map(fields => (s"${name}_params", fieldNames(fields)))
          .orElse(fallback.flatMap(other => structs.get(other).map(fields => (s"${other}_params", fieldNames(fields)))))
        require(
          params.forall((_, fields) => fields.size <= arity),
          s"$name: CUPTI parameter structure has more fields than the $arity arguments"
        )
        require(arity == 0 || params.isDefined, s"$name: no CUPTI parameter structure for $arity arguments")
        Instrumentation(s"Callback_$name", params.map(_._1), params.fold(Vector.empty)(_._2))
      }
    val calls =
      definitions.flatMap(signature =>
        structure(signature.exported, signature.parameters.size).map(signature.exported -> _)
      ) ++
        policy.aliases.flatMap { (alias, target) =>
          byExport.get(target).flatMap(signature =>
            structure(alias, signature.parameters.size, Some(target)).map(alias -> _)
          )
        }
    calls.toMap
  }

  def render(driverHeader: String, metaHeader: String, instrumented: Map[String, Instrumentation]): String = {
    val callbacks = driverCallbacks(driverHeader)
    val ids       = callbacks.toMap
    val count     = ids.values.max + 1
    val names     = Vector.tabulate(count)(id => ids.collectFirst { case (name, `id`) => name }.getOrElse(""))
    val structs   = metaStructs(metaHeader)
    val wrapped = instrumented.values.flatMap(_.params).toVector.distinct.sorted.map(_.stripSuffix("_params")).flatMap {
      name =>
        structs.get(name).map { fields =>
          val lines    = fields.linesIterator.map(_.trim).filter(_.nonEmpty).map(line => s"  $line").mkString("\n")
          val rendered = s"struct ${name}_params {\n$lines\n};"
          if (fields.contains("_v1")) s"#if defined(__CUDA_API_VERSION_INTERNAL)\n$rendered\n#endif" else rendered
        }
    }
    GeneratedHeader.cpp("from the CUPTI callback headers") +
      s"""#pragma once
         |#include <array>
         |#include <cstdint>
         |
         |#if !defined(__cuda_cuda_h__) && !defined(__CUDA_API_VERSION_INTERNAL)
         |#define __CUDA_API_VERSION_INTERNAL 1
         |#endif
         |#include <cuda.h>
         |
         |namespace gemstone::cuda::cupti {
         |
         |enum class DriverCallback : uint32_t {
         |${callbacks.map((name, id) => s"  Callback_$name = $id,").mkString("\n")}
         |};
         |
         |inline constexpr uint32_t DriverCallbackCount = $count;
         |
         |inline constexpr std::array<const char *, DriverCallbackCount> DriverCallbackNames{
         |${names.map(name => s"""  "$name",""").mkString("\n")}
         |};
         |
         |inline constexpr const char *driverCallbackName(uint32_t callback) {
         |  return callback < DriverCallbackCount ? DriverCallbackNames[callback] : "";
         |}
         |
         |${wrapped.mkString("\n\n")}
         |
         |extern "C" void gemstone_cupti_driver_phase(uint32_t callback, uint32_t phase, const void *params, void *returnValue)
         |    __attribute__((weak));
         |
         |class ToolsDriverCall {
         |public:
         |  explicit ToolsDriverCall(DriverCallback callback, const void *params = nullptr)
         |      : callback(static_cast<uint32_t>(callback)), params(params) {
         |    if (gemstone_cupti_driver_phase) gemstone_cupti_driver_phase(this->callback, 0, params, &result);
         |  }
         |  ToolsDriverCall(const ToolsDriverCall &) = delete;
         |  ToolsDriverCall &operator=(const ToolsDriverCall &) = delete;
         |  ~ToolsDriverCall() {
         |    if (gemstone_cupti_driver_phase) gemstone_cupti_driver_phase(callback, 1, params, &result);
         |  }
         |  void returned(CUresult status) { result = status; }
         |
         |private:
         |  uint32_t callback;
         |  const void *params;
         |  CUresult result = CUDA_SUCCESS;
         |};
         |
         |} // namespace gemstone::cuda::cupti
         |""".stripMargin
  }

  private def functionsOf(manifest: Path, platform: Platform): Vector[Function] = {
    val parsed   = read[Manifest](Files.readString(manifest, StandardCharsets.UTF_8))
    val byName   = parsed.surfaces.map(surface => surface.name.raw -> surface).toMap
    val surfaces = platform.surfaces.filter(_.foreign.isEmpty).map { surface =>
      byName.getOrElse(
        surface.name,
        throw IllegalArgumentException(s"official API manifest is missing ${surface.name}")
      )
    }
    Function.merge(surfaces.flatMap(_.functions))
  }

  def main(arguments: Array[String]): Unit = {
    val include  = Path.of(arguments(0))
    val manifest = Path.of(arguments(1))
    val output   = Path.of(arguments(2))
    val driver   = Files.readString(include.resolve("cupti_driver_cbid.h"))
    val meta     = Files.readString(include.resolve("generated_cuda_meta.h"))
    val cuda = NativeAPIs.platforms.find(_.name == "cuda").getOrElse(throw IllegalArgumentException("no cuda platform"))
    val functions    = functionsOf(manifest, cuda)
    val callbackIds  = driverCallbacks(driver).toMap
    val instrumented = this.instrumented(cuda, functions, callbackIds, metaStructs(meta))
    GeneratedFiles.write(output.resolve("gemstone_cupti_callbacks.hpp"), render(driver, meta, instrumented))
  }
}
