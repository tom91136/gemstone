#pragma once

#include <atomic>
#include <new>
#include <stdexcept>
#include <vector>

namespace gemstone::fault {

enum class Kind { Status, Handle, Pointer, Text, Terminating, Libc };

struct Case {
  const char *name;
  Kind kind;
  bool (*check)(bool outOfMemory);
};

inline std::atomic<bool> throwBadAlloc{true};

[[noreturn]] inline void raise() {
  if (throwBadAlloc) throw std::bad_alloc();
  throw std::runtime_error("injected");
}

template <typename T> T zero() { return T{}; }

} // namespace gemstone::fault
