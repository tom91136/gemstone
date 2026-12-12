#pragma once

#include <charconv>
#include <cstdint>
#include <string_view>
#include <system_error>

#include <gemstone/platform.hpp>

namespace gemstone::execution {
namespace detail {

inline uint64_t processStartTime(std::string_view stat) {
  const auto commandEnd = stat.rfind(')');
  if (commandEnd == std::string_view::npos || commandEnd + 2 >= stat.size()) return 0;

  auto cursor = commandEnd + 2;
  for (int field = 3; field < 22; ++field) {
    cursor = stat.find(' ', cursor);
    if (cursor == std::string_view::npos) return 0;
    ++cursor;
  }

  const auto end = stat.find(' ', cursor);
  const auto value = stat.substr(cursor, end == std::string_view::npos ? stat.size() - cursor : end - cursor);
  uint64_t result = 0;
  const auto parsed = std::from_chars(value.data(), value.data() + value.size(), result);
  return parsed.ec == std::errc{} && parsed.ptr == value.data() + value.size() ? result : 0;
}

} // namespace detail

// PID plus the process start time is stable across DSOs and changes after PID reuse.
inline uint64_t processIncarnation() { return gemstone::platform::processIncarnation(); }

} // namespace gemstone::execution
