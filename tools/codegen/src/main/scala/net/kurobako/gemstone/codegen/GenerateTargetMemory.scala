package net.kurobako.gemstone.codegen

import java.nio.file.Path
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.profile.Architecture

/** Renders the device memory and silicon identity of [[Architecture]] for the native runtimes to report. */
object GenerateTargetMemory {

  def render(architectures: Vec[Architecture]): String = {
    val sorted     = architectures.sortBy(_.name)
    val memories   = sorted.flatMap(a => a.memory.map(memory => row(a.name, "TargetMemory", initializers(memory))))
    val identities =
      sorted.flatMap(a => a.identity.map(identity => row(a.name, "ChipIdentity", initializers(identity))))
    GeneratedHeader.cpp("from the Architecture table") +
      s"""#pragma once
         |#include <cstdint>
         |#include <optional>
         |#include <string_view>
         |
         |namespace gemstone {
         |struct TargetMemory {
         |  int32_t busWidthBits;
         |  int32_t l2Bytes;
         |  std::optional<int32_t> persistingL2Bytes = std::nullopt;
         |  std::optional<int32_t> persistingL2DefaultBytes = std::nullopt;
         |  std::optional<int32_t> l2FetchBytes = std::nullopt;
         |};
         |
         |struct ChipIdentity {
         |  int32_t architectureId;
         |  int32_t implementation;
         |  int32_t revision;
         |};
         |
         |inline std::optional<TargetMemory> targetMemory(std::string_view target) noexcept {
         |${memories.mkString("\n")}
         |  return std::nullopt;
         |}
         |
         |inline std::optional<ChipIdentity> chipIdentity(std::string_view target) noexcept {
         |${identities.mkString("\n")}
         |  return std::nullopt;
         |}
         |} // namespace gemstone
         |""".stripMargin
  }

  private def row(target: String, struct: String, initializers: Vec[String]): String =
    s"""  if (target == "$target") return $struct{${initializers.mkString(", ")}};"""

  private def initializers(memory: Architecture.Memory): Vec[String] = {
    val base    = Vec(s".busWidthBits = ${memory.busWidthBits.value}", s".l2Bytes = ${memory.l2Bytes.value}")
    val control = memory.l2Control.fold(Vec.empty[String]) { control =>
      Vec(
        s".persistingL2Bytes = ${control.persistingBytes.value}",
        s".persistingL2DefaultBytes = ${control.persistingDefaultBytes.value}",
        s".l2FetchBytes = ${control.fetchBytes.value}"
      )
    }
    base ++ control
  }

  private def initializers(identity: Architecture.Identity): Vec[String] = Vec(
    s".architectureId = ${identity.architectureId.value}",
    s".implementation = ${identity.implementation.value}",
    s".revision = ${identity.revision.value}"
  )

  def main(arguments: Array[String]): Unit =
    GeneratedFiles.write(Path.of(arguments(0)).resolve("gemstone_target_memory.hpp"), render(Architecture.all))
}
