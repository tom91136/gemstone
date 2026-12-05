#pragma once

#include <exception>
#include <new>

namespace gemstone::boundary {

// Call only from a catch handler of the generated exception boundary of an exported entry point
template <typename Status> Status failure(Status outOfMemory, Status unknown) noexcept {
  try {
    throw;
  } catch (const std::bad_alloc &) {
    return outOfMemory;
  } catch (...) {
    return unknown;
  }
}

inline constexpr const char *UnknownFailureText = "internal error";

// For entry points whose result type has no value meaning failure
[[noreturn]] inline void unreportable() noexcept { std::terminate(); }

} // namespace gemstone::boundary
