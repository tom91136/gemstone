#pragma once

#include <string>
#include <vector>

namespace conformance::process {

inline std::vector<char *> cStrings(std::vector<std::string> &storage) {
  std::vector<char *> result;
  result.reserve(storage.size() + 1);
  for (auto &entry : storage)
    result.push_back(entry.data());
  result.push_back(nullptr);
  return result;
}

} // namespace conformance::process
