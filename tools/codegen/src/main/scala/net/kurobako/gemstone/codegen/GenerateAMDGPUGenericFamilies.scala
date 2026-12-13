package net.kurobako.gemstone.codegen

import java.nio.file.Path
import net.kurobako.gemstone.profile.AmdgpuGeneric

/** Renders the AMDGPU generic processor families for the native runtimes. */
object GenerateAMDGPUGenericFamilies {

  def render(families: Vector[(String, Vector[String])]): String = {
    val entries = families.flatMap { case (generic, members) =>
      members.map(member => s"""    {"$generic", "$member"},""")
    }
    GeneratedHeader.cpp("from the AMDGPU generic processor table") +
      s"""#pragma once
         |#include <array>
         |#include <string_view>
         |
         |namespace gemstone::amdgpu {
         |
         |struct GenericMember {
         |  std::string_view generic;
         |  std::string_view member;
         |};
         |
         |inline constexpr std::array<GenericMember, ${entries.size}> genericMembers{{
         |${entries.mkString("\n")}
         |}};
         |
         |inline std::string_view genericName(std::string_view target) noexcept {
         |  const auto base = target.substr(0, target.find(':'));
         |  for (const auto &entry : genericMembers)
         |    if (entry.member == base) return entry.generic;
         |  return {};
         |}
         |
         |inline bool isGenericMember(std::string_view generic, std::string_view target) noexcept {
         |  return !generic.empty() && genericName(target) == generic;
         |}
         |
         |} // namespace gemstone::amdgpu
         |""".stripMargin
  }

  def main(arguments: Array[String]): Unit =
    GeneratedFiles.write(
      Path.of(arguments(0)).resolve("amdgpu_generic_families.hpp"),
      render(AmdgpuGeneric.table)
    )
}
