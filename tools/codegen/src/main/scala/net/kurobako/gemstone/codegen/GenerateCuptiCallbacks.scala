package net.kurobako.gemstone.codegen

import java.nio.file.Files
import java.nio.file.Path
import scala.util.matching.Regex

/** Renders the CUPTI driver callback ids and the parameter structures of the wrapped entry points. */
object GenerateCuptiCallbacks {
  private val DriverCallback: Regex = raw"CUPTI_DRIVER_TRACE_CBID_(\w+)\s*=\s*(\d+),".r
  private val MetaStruct: Regex     = raw"(?s)typedef struct (\w+)_params_st \{(.*?)\} \1_params;".r
  private val Ignored: Set[String]  = Set("SIZE", "FORCE_INT")

  /** Driver entry points the CUDA shim reports to the tools subscriber, by CUPTI's own spelling. */
  val Wrapped: Vector[String] = Vector("cuLaunchKernel")

  def driverCallbacks(header: String): Vector[(String, Int)] =
    DriverCallback
      .findAllMatchIn(header)
      .collect { case matched if !Ignored(matched.group(1)) => (matched.group(1), matched.group(2).toInt) }
      .toVector

  def metaStructs(header: String): Map[String, String] =
    MetaStruct.findAllMatchIn(header).map(matched => matched.group(1) -> matched.group(2).trim).toMap

  def render(driverHeader: String, metaHeader: String): String = {
    val callbacks = driverCallbacks(driverHeader)
    val ids       = callbacks.toMap
    val count     = ids.values.max + 1
    val names     = Vector.tabulate(count)(id => ids.collectFirst { case (name, `id`) => name }.getOrElse(""))
    val structs   = metaStructs(metaHeader)
    val wrapped   = Wrapped.flatMap { name =>
      structs.get(name).map { fields =>
        val lines = fields.linesIterator.map(_.trim).filter(_.nonEmpty).map(line => s"  $line").mkString("\n")
        s"struct ${name}_params {\n$lines\n};"
      }
    }
    GeneratedHeader.cpp("from the CUPTI callback headers") +
      s"""#pragma once
         |#include <array>
         |#include <cstdint>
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
         |} // namespace gemstone::cuda::cupti
         |""".stripMargin
  }

  def main(arguments: Array[String]): Unit = {
    val include = Path.of(arguments(0))
    val output  = Path.of(arguments(1))
    val driver  = Files.readString(include.resolve("cupti_driver_cbid.h"))
    val meta    = Files.readString(include.resolve("generated_cuda_meta.h"))
    GeneratedFiles.write(output.resolve("gemstone_cupti_callbacks.hpp"), render(driver, meta))
  }
}
