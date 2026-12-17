#include "handles.hpp"

#include <cstddef>
#include <cstdint>
#include <mutex>
#include <unordered_map>

namespace gemstone::vulkan {
namespace {
struct Handle {
  host::Arena *arena{};
};
std::mutex &handleMutex() {
  static auto *const mutex = [] {
    host::Scope const scope(nullptr);
    return new std::mutex();
  }();
  return *mutex;
}
std::unordered_map<uintptr_t, Handle *> &handleRegistry() {
  static auto *const registry = [] {
    host::Scope const scope(nullptr);
    return new std::unordered_map<uintptr_t, Handle *>();
  }();
  return *registry;
}
} // namespace
host::Arena *findHandleArena(uintptr_t address) {
  if (!address) return nullptr;
  std::scoped_lock const lock(handleMutex());
  const auto found = handleRegistry().find(address);
  return found == handleRegistry().end() ? nullptr : found->second->arena;
}
uintptr_t createHandle() {
  auto *handle = new Handle{.arena = host::current};
  const auto address = reinterpret_cast<uintptr_t>(handle);
  std::scoped_lock const lock(handleMutex());
  host::Scope const scope(nullptr);
  handleRegistry().emplace(address, handle);
  return address;
}
void destroyHandle(uintptr_t address) {
  if (!address) return;
  auto *handle = reinterpret_cast<Handle *>(address);
  {
    std::scoped_lock const lock(handleMutex());
    host::Scope const scope(nullptr);
    handleRegistry().erase(address);
  }
  delete handle;
}
} // namespace gemstone::vulkan
