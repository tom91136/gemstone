#pragma once

#include <cstddef>
#include <string>
#include <string_view>
#include <vector>

namespace conformance::opencl {

struct CaseInvocation {
  std::string name;
  bool wimpy = false;
  std::string elementCount;
  std::vector<std::string> extraArguments;
};

inline bool acceptsElementCount(std::string_view category) { return category != "bruteforce" && category != "conversions"; }

inline std::vector<std::string> parseArguments(std::string_view arguments) {
  std::vector<std::string> result;
  for (size_t start = 0; start < arguments.size();) {
    start = arguments.find_first_not_of(" \t\n", start);
    if (start == std::string_view::npos) break;
    const auto end = arguments.find_first_of(" \t\n", start);
    result.emplace_back(arguments.substr(start, end == std::string_view::npos ? std::string_view::npos : end - start));
    if (end == std::string_view::npos) break;
    start = end;
  }
  return result;
}

inline std::vector<std::string> caseArguments(std::string_view category, const CaseInvocation &invocation) {
  std::vector<std::string> arguments{invocation.name};
  if (invocation.wimpy) arguments.emplace_back("--wimpy");
  if (!invocation.elementCount.empty() && acceptsElementCount(category)) arguments.emplace_back(invocation.elementCount);
  for (const auto &argument : invocation.extraArguments)
    arguments.push_back(argument);
  return arguments;
}

} // namespace conformance::opencl
