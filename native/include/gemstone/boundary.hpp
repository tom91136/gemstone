#pragma once

#include <atomic>
#include <exception>
#include <new>
#include <type_traits>

#include <gemstone/export.h>

namespace gemstone::boundary {

#ifdef __APPLE__
  #define GEMSTONE_BOUNDARY_ALIAS(target, name, symbol, legacy)
#elifdef _WIN32
  #define GEMSTONE_BOUNDARY_ALIAS(target, name, symbol, legacy) __asm__(".globl " #symbol "\n.set " #symbol ", " #legacy);
#else
  // NOLINTNEXTLINE(bugprone-macro-parentheses)
  #define GEMSTONE_BOUNDARY_ALIAS(target, name, symbol, legacy) decltype(target) name __attribute__((alias(#legacy)));
#endif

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

// A dispatch entry that returns a handle has no code to report, so a null handle stands for the failure
template <auto OutOfMemory, auto Unknown, typename R> R reported() noexcept {
  if constexpr (std::is_same_v<R, decltype(OutOfMemory)>) return failure<R>(OutOfMemory, Unknown);
  else if constexpr (std::is_pointer_v<R>) return R{};
  else unreportable();
}

template <typename Pfn> struct ResultOf;

template <typename R, typename... A> struct ResultOf<R (*)(A...)> {
  using type = R;
};

template <auto OutOfMemory, auto Unknown, auto Function, typename Pfn> struct Guarded;

template <auto OutOfMemory, auto Unknown, auto Function, typename R, typename... A>
struct Guarded<OutOfMemory, Unknown, Function, R (*)(A...)> {
  static R call(A... arguments) noexcept {
    try {
      return Function(arguments...);
    } catch (...) {
      return reported<OutOfMemory, Unknown, R>();
    }
  }
};

// Entry points the implementation hands out by address, rather than exports
template <auto OutOfMemory, auto Unknown, auto Function> constexpr auto guardedFunction() noexcept {
  return &Guarded<OutOfMemory, Unknown, Function, decltype(Function)>::call;
}

template <auto OutOfMemory, auto Unknown, auto Field, typename Pfn> struct Slotted;

template <auto OutOfMemory, auto Unknown, auto Field, typename R, typename... A> struct Slotted<OutOfMemory, Unknown, Field, R (*)(A...)> {
  static inline std::atomic<R (*)(A...)> target{};

  static R call(A... arguments) noexcept {
    try {
      return target.load(std::memory_order_acquire)(arguments...);
    } catch (...) {
      return reported<OutOfMemory, Unknown, R>();
    }
  }
};

// Replaces each function a table of dispatch entries holds with one that reports an escaping exception
template <auto OutOfMemory, auto Unknown, auto Field, typename Table> void guardField(Table *table) noexcept {
  using Pfn = std::remove_cvref_t<decltype(table->*Field)>;
  if (!(table->*Field)) return;
  Slotted<OutOfMemory, Unknown, Field, Pfn>::target.store(table->*Field, std::memory_order_release);
  table->*Field = &Slotted<OutOfMemory, Unknown, Field, Pfn>::call;
}

} // namespace gemstone::boundary
