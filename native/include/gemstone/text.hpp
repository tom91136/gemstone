#pragma once

#include <cstdint>
#include <cstdio>
#include <string>

namespace gemstone {

inline std::string hexAddress(uint64_t value) {
  char buffer[24];
  std::snprintf(buffer, sizeof(buffer), "0x%llx", static_cast<unsigned long long>(value));
  return buffer;
}

} // namespace gemstone
