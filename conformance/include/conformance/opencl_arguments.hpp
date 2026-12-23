#pragma once

#include <string>
#include <string_view>
#include <vector>

namespace conformance::opencl {

struct CaseInvocation {
  std::string name;
  bool wimpy = false;
  std::string elementCount;
};

inline bool acceptsElementCount(std::string_view category) { return category != "bruteforce" && category != "conversions"; }

inline std::vector<std::string> caseArguments(std::string_view category, const CaseInvocation &invocation) {
  std::vector<std::string> arguments{invocation.name};
  if (invocation.wimpy) arguments.emplace_back("--wimpy");
  if (!invocation.elementCount.empty() && acceptsElementCount(category)) arguments.emplace_back(invocation.elementCount);
  return arguments;
}

} // namespace conformance::opencl
