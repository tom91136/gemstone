#pragma once

#include <algorithm>
#include <array>
#include <cstdint>
#include <limits>
#include <map>
#include <optional>
#include <string>
#include <string_view>
#include <utility>
#include <vector>

#include <gemstone/environment.hpp>

#ifdef __linux__
  #include <atomic>
  #include <cerrno>
  #include <cstddef>
  #include <cstdio>
  #include <cstdlib>
  #include <memory>
  #include <mutex>

  #include <dirent.h>
  #include <fcntl.h>
  #include <pthread.h>
  #include <unistd.h>

  #include <sys/file.h>
  #include <sys/mman.h>
  #include <sys/stat.h>
#endif

namespace gemstone::session_memory {

using Usage = std::array<uint64_t, environment::DeviceCountMaximum>;

inline constexpr std::string_view FolderName = "gemstone-memory";
inline constexpr std::array<char, 8> Magic{'G', 'M', 'S', 'T', 'M', 'E', 'M', '\0'};
inline constexpr uint32_t Version = 2;

struct Record {
  std::array<char, 8> magic;
  uint32_t version;
  uint32_t pid;
  uint64_t sequence;
  Usage used;
  uint64_t contexts;
};

struct DeviceProcess {
  uint32_t pid;
  uint64_t bytes;
};

class Publication;

#ifdef __linux__
namespace detail {

class Descriptor {
  int value;

public:
  explicit Descriptor(int value) noexcept : value(value) {}
  Descriptor(const Descriptor &) = delete;
  Descriptor &operator=(const Descriptor &) = delete;
  ~Descriptor() {
    if (value >= 0) close(value);
  }
  [[nodiscard]] int get() const noexcept { return value; }
  int release() noexcept { return std::exchange(value, -1); }
};

inline std::mutex publicationLock;
inline std::vector<Publication *> publications;

inline int openFolder(bool create) {
  const auto runtime = environment::value("XDG_RUNTIME_DIR");
  if (!runtime || !runtime->starts_with('/')) return -1;
  const std::string path = *runtime + "/" + std::string(FolderName);
  if (create && mkdir(path.c_str(), 0700) != 0 && errno != EEXIST) return -1;
  Descriptor folder(open(path.c_str(), O_RDONLY | O_DIRECTORY | O_NOFOLLOW | O_CLOEXEC));
  struct stat status{};
  if (folder.get() < 0 || fstat(folder.get(), &status) != 0) return -1;
  if (status.st_uid != geteuid() || (status.st_mode & 0077) != 0) return -1;
  return folder.release();
}

inline int openRecord(int folder, const char *name) {
  Descriptor file(openat(folder, name, O_RDONLY | O_NOFOLLOW | O_NONBLOCK | O_CLOEXEC));
  struct stat status{};
  if (file.get() < 0 || fstat(file.get(), &status) != 0) return -1;
  if (!S_ISREG(status.st_mode) || status.st_uid != geteuid() || status.st_size != sizeof(Record)) return -1;
  Record record{};
  if (pread(file.get(), &record, sizeof(record), 0) != sizeof(record)) return -1;
  if (record.magic != Magic || record.version != Version) return -1;
  return file.release();
}

template <class Visit> void forEachFile(int folder, Visit visit) {
  const int listing = openat(folder, ".", O_RDONLY | O_DIRECTORY | O_CLOEXEC);
  if (listing < 0) return;
  const auto closer = [](DIR *directory) { closedir(directory); };
  const std::unique_ptr<DIR, decltype(closer)> directory(fdopendir(listing), closer);
  if (!directory) {
    close(listing);
    return;
  }
  while (const dirent *entry = readdir(directory.get()))
    if (entry->d_name[0] != '.') visit(static_cast<const char *>(entry->d_name));
}

inline std::optional<Record> readLive(int folder, const char *name) {
  const Descriptor file(openRecord(folder, name));
  if (file.get() < 0) return std::nullopt;
  if (flock(file.get(), LOCK_SH | LOCK_NB) == 0 || errno != EWOULDBLOCK) return std::nullopt;
  constexpr int attempts = 1000;
  for (int attempt = 0; attempt < attempts; ++attempt) {
    uint64_t before = 0;
    uint64_t after = 0;
    Record record{};
    if (pread(file.get(), &before, sizeof(before), offsetof(Record, sequence)) != sizeof(before)) return std::nullopt;
    std::atomic_thread_fence(std::memory_order_acquire);
    if (pread(file.get(), &record, sizeof(record), 0) != sizeof(record)) return std::nullopt;
    std::atomic_thread_fence(std::memory_order_acquire);
    if (pread(file.get(), &after, sizeof(after), offsetof(Record, sequence)) != sizeof(after)) return std::nullopt;
    if (before % 2 == 0 && before == after) return record.pid != 0 ? std::optional{record} : std::nullopt;
    sched_yield();
  }
  return std::nullopt;
}

inline void removeDeadFiles(int folder) {
  forEachFile(folder, [folder](const char *name) {
    const Descriptor file(openRecord(folder, name));
    if (file.get() >= 0 && flock(file.get(), LOCK_EX | LOCK_NB) == 0) unlinkat(folder, name, 0);
  });
}

} // namespace detail
#endif

class Publication {
public:
  Publication() = default;
  Publication(const Publication &) = delete;
  Publication &operator=(const Publication &) = delete;

#ifdef __linux__
  ~Publication() {
    std::scoped_lock const lock(detail::publicationLock);
    if (record) unlink(path.c_str());
    abandon();
    std::erase(detail::publications, this);
  }

  void publish(const Usage &used, uint64_t contexts = 0) {
    if (!record && (unavailable || (used == Usage{} && contexts == 0) || !create())) return;
    const std::atomic_ref sequence(record->sequence);
    const auto next = sequence.load(std::memory_order_relaxed) + 1;
    sequence.store(next, std::memory_order_relaxed);
    std::atomic_thread_fence(std::memory_order_release);
    for (size_t device = 0; device < used.size(); ++device)
      std::atomic_ref(record->used[device]).store(used[device], std::memory_order_relaxed);
    std::atomic_ref(record->contexts).store(contexts, std::memory_order_relaxed);
    sequence.store(next + 1, std::memory_order_release);
  }

private:
  int descriptor = -1;
  Record *record = nullptr;
  bool unavailable = false;
  std::string path;

  void abandon() noexcept {
    if (record) munmap(record, sizeof(Record));
    if (descriptor >= 0) close(descriptor);
    record = nullptr;
    descriptor = -1;
    unavailable = true;
  }

  static void beforeFork() { detail::publicationLock.lock(); }
  static void afterForkInParent() { detail::publicationLock.unlock(); }
  static void afterForkInChild() {
    for (auto *publication : detail::publications)
      publication->abandon();
    detail::publications.clear();
    detail::publicationLock.unlock();
  }

  bool create() {
    static const int registered = pthread_atfork(beforeFork, afterForkInParent, afterForkInChild);
    std::scoped_lock const lock(detail::publicationLock);
    unavailable = true;
    const detail::Descriptor folder(registered == 0 ? detail::openFolder(true) : -1);
    if (folder.get() < 0) return false;
    detail::removeDeadFiles(folder.get());
    const std::string directory = environment::value("XDG_RUNTIME_DIR").value_or("") + "/" + std::string(FolderName) + "/";
    std::string temporary = directory + ".new-XXXXXX";
    detail::Descriptor file(mkostemp(temporary.data(), O_CLOEXEC));
    if (file.get() < 0) return false;
    const Record initial{
        .magic = Magic, .version = Version, .pid = static_cast<uint32_t>(getpid()), .sequence = 0, .used = {}, .contexts = 0};
    void *mapped = MAP_FAILED;
    if (flock(file.get(), LOCK_EX | LOCK_NB) == 0 && pwrite(file.get(), &initial, sizeof(initial), 0) == sizeof(initial))
      mapped = mmap(nullptr, sizeof(Record), PROT_READ | PROT_WRITE, MAP_SHARED, file.get(), 0);
    path = directory + std::to_string(initial.pid) + temporary.substr(temporary.size() - 7);
    if (mapped == MAP_FAILED || std::rename(temporary.c_str(), path.c_str()) != 0) {
      if (mapped != MAP_FAILED) munmap(mapped, sizeof(Record));
      unlink(temporary.c_str());
      return false;
    }
    record = static_cast<Record *>(mapped);
    descriptor = file.release();
    unavailable = false;
    detail::publications.push_back(this);
    return true;
  }
#else
  void publish(const Usage &, uint64_t = 0) {}
#endif
};

namespace detail {
template <class Visit> void forEachLive([[maybe_unused]] Visit visit) {
#ifdef __linux__
  const Descriptor folder(openFolder(false));
  if (folder.get() < 0) return;
  forEachFile(folder.get(), [&](const char *name) {
    if (const auto record = readLive(folder.get(), name)) visit(*record);
  });
#endif
}
} // namespace detail

inline std::map<uint32_t, Usage> snapshot() {
  std::map<uint32_t, Usage> processes;
  detail::forEachLive([&](const Record &record) {
    auto &used = processes[record.pid];
    for (size_t device = 0; device < used.size(); ++device)
      used[device] += record.used[device];
  });
  return processes;
}

/** `own` is the caller's count, which holds even where it cannot be published. */
inline std::vector<DeviceProcess> deviceProcesses(uint32_t device, DeviceProcess own = {}) {
  std::vector<DeviceProcess> processes;
  if (device >= environment::DeviceCountMaximum) return processes;
  auto recorded = snapshot();
  if (own.bytes != 0) recorded[own.pid][device] = std::max(recorded[own.pid][device], own.bytes);
  for (const auto &[pid, used] : recorded)
    if (used[device] != 0) processes.push_back({.pid = pid, .bytes = used[device]});
  return processes;
}

inline std::vector<DeviceProcess> contextProcesses(uint32_t device) {
  std::vector<DeviceProcess> processes;
  if (device >= environment::DeviceCountMaximum) return processes;
  std::map<uint32_t, uint64_t> recorded;
  detail::forEachLive([&](const Record &record) {
    if (record.used[device] != 0 || (record.contexts >> device & 1U) != 0) recorded[record.pid] += record.used[device];
  });
  for (const auto &[pid, bytes] : recorded)
    processes.push_back({.pid = pid, .bytes = bytes});
  return processes;
}

inline uint64_t deviceUsed(uint32_t device, uint64_t capacity = std::numeric_limits<uint64_t>::max(), DeviceProcess own = {}) {
  uint64_t total = 0;
  for (const auto &process : deviceProcesses(device, own))
    total += process.bytes;
  return std::min(total, capacity);
}

inline std::optional<std::string> processName([[maybe_unused]] uint32_t pid) {
#ifdef __linux__
  const std::string path = "/proc/" + std::to_string(pid) + "/cmdline";
  const detail::Descriptor file(open(path.c_str(), O_RDONLY | O_CLOEXEC));
  std::array<char, 4096> text{};
  if (file.get() >= 0 && read(file.get(), text.data(), text.size() - 1) > 0 && text[0] != '\0') return std::string(text.data());
#endif
  return std::nullopt;
}

} // namespace gemstone::session_memory
