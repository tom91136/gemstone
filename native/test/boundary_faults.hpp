#pragma once

#include <atomic>
#include <new>
#include <type_traits>
#include <utility>
#include <vector>

#include <gemstone/boundary.hpp>

namespace gemstone::fault {

enum class Kind { Status, Handle, Pointer, Text, Terminating, Libc };

struct Case {
  const char *name;
  Kind kind;
  bool (*check)(bool outOfMemory);
};

inline std::atomic<bool> throwBadAlloc{true};

struct Injected {};

[[noreturn]] inline void raise() {
  if (throwBadAlloc) throw std::bad_alloc();
  throw Injected{}; // NOLINT(bugprone-std-exception-baseclass)
}

template <typename T> T zero() { return T{}; }

template <typename Pfn> struct Throwing;

template <typename R, typename... A> struct Throwing<R (*)(A...)> {
  [[noreturn]] static R call(A...) { raise(); }

  static R invokeWithZeros(R (*function)(A...)) { return function(zero<A>()...); }
};

// A function the implementation hands out by address, which only its caller's guard stands in front of
template <auto OutOfMemory, auto Unknown, typename Pfn> bool handedOutReports(bool outOfMemory, Pfn function) {
  return Throwing<Pfn>::invokeWithZeros(function) == (outOfMemory ? OutOfMemory : Unknown);
}

// The control build leaves the table as the implementation filled it
template <auto OutOfMemory, auto Unknown, auto Field, typename Table> bool tableReports(bool outOfMemory) {
  using Pfn = std::remove_cvref_t<decltype(std::declval<Table &>().*Field)>;
  Table table{};
  table.*Field = &Throwing<Pfn>::call;
#ifndef GEMSTONE_FAULT_UNGUARDED
  gemstone::boundary::guardField<OutOfMemory, Unknown, Field>(&table);
#endif
  const auto result = Throwing<Pfn>::invokeWithZeros(table.*Field);
  if constexpr (std::is_pointer_v<std::remove_cvref_t<decltype(result)>>) return result == nullptr;
  else return result == (outOfMemory ? OutOfMemory : Unknown);
}

} // namespace gemstone::fault
