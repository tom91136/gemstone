#include <algorithm>
#include <array>
#include <cctype>
#include <cstddef>
#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <mutex>
#include <random>
#include <string>
#include <string_view>
#include <vector>

#include <malloc.h>

#include "gemstone/platform.hpp"
#include "gemstone/windows.hpp"
#include <gemstone/text.hpp>

namespace gemstone::platform {
namespace {

std::wstring wide(std::string_view text) {
  if (text.empty()) return {};
  const int length = MultiByteToWideChar(CP_UTF8, 0, text.data(), static_cast<int>(text.size()), nullptr, 0);
  std::wstring converted(static_cast<size_t>(length), L'\0');
  MultiByteToWideChar(CP_UTF8, 0, text.data(), static_cast<int>(text.size()), converted.data(), length);
  return converted;
}

std::string narrow(std::wstring_view text) {
  if (text.empty()) return {};
  const int length = WideCharToMultiByte(CP_UTF8, 0, text.data(), static_cast<int>(text.size()), nullptr, 0, nullptr, nullptr);
  std::string converted(static_cast<size_t>(length), '\0');
  WideCharToMultiByte(CP_UTF8, 0, text.data(), static_cast<int>(text.size()), converted.data(), length, nullptr, nullptr);
  return converted;
}

std::string win32Message(DWORD code) {
  wchar_t *text = nullptr;
  const DWORD length = FormatMessageW(FORMAT_MESSAGE_ALLOCATE_BUFFER | FORMAT_MESSAGE_FROM_SYSTEM | FORMAT_MESSAGE_IGNORE_INSERTS, nullptr,
                                      code, 0, reinterpret_cast<wchar_t *>(&text), 0, nullptr);
  std::wstring message = length && text ? std::wstring(text, length) : L"error " + std::to_wstring(code);
  if (text) LocalFree(text);
  while (!message.empty() && (message.back() == L'\n' || message.back() == L'\r' || message.back() == L' '))
    message.pop_back();
  return narrow(message);
}

uint16_t socketPort(const SocketAddress &address) {
  uint16_t network = 0;
  if (address.size >= 4) std::memcpy(&network, address.bytes.data() + 2, sizeof(network));
  return ntohs(network);
}

int nativeProtection(Protection protection) {
  switch (protection) {
    case Protection::None: return PAGE_NOACCESS;
    case Protection::Read: return PAGE_READONLY;
    case Protection::Write: return PAGE_READWRITE;
    case Protection::ReadWrite: return PAGE_READWRITE;
    case Protection::Execute: return PAGE_EXECUTE_READ;
  }
  return PAGE_NOACCESS;
}

bool readableProtection(DWORD protection) {
  if (protection & (PAGE_GUARD | PAGE_NOACCESS)) return false;
  switch (protection & 0xff) {
    case PAGE_READONLY:
    case PAGE_READWRITE:
    case PAGE_WRITECOPY:
    case PAGE_EXECUTE_READ:
    case PAGE_EXECUTE_READWRITE:
    case PAGE_EXECUTE_WRITECOPY: return true;
    default: return false;
  }
}

bool writableProtection(DWORD protection) {
  if (protection & (PAGE_GUARD | PAGE_NOACCESS)) return false;
  switch (protection & 0xff) {
    case PAGE_READWRITE:
    case PAGE_WRITECOPY:
    case PAGE_EXECUTE_READWRITE:
    case PAGE_EXECUTE_WRITECOPY: return true;
    default: return false;
  }
}

std::wstring quoteArgument(std::wstring_view argument) {
  if (!argument.empty() && argument.find_first_of(L" \t\n\v\"") == std::wstring_view::npos) return std::wstring(argument);
  std::wstring quoted = L"\"";
  for (auto it = argument.begin();; ++it) {
    size_t backslashes = 0;
    while (it != argument.end() && *it == L'\\') {
      ++it;
      ++backslashes;
    }
    if (it == argument.end()) {
      quoted.append(backslashes * 2, L'\\');
      break;
    }
    if (*it == L'"') {
      quoted.append(backslashes * 2 + 1, L'\\');
      quoted.push_back(L'"');
    } else {
      quoted.append(backslashes, L'\\');
      quoted.push_back(*it);
    }
  }
  quoted.push_back(L'"');
  return quoted;
}

void ensureSockets() {
  static std::once_flag once;
  std::call_once(once, [] {
    WSADATA data{};
    (void)WSAStartup(MAKEWORD(2, 2), &data);
  });
}

} // namespace

size_t pageSize() {
  static const auto page = [] {
    SYSTEM_INFO info{};
    GetSystemInfo(&info);
    return static_cast<size_t>(info.dwPageSize);
  }();
  return page;
}

size_t allocationGranularity() {
  static const auto granularity = [] {
    SYSTEM_INFO info{};
    GetSystemInfo(&info);
    return static_cast<size_t>(info.dwAllocationGranularity);
  }();
  return granularity;
}

uintptr_t reserveAny(size_t size) {
  const auto granularity = allocationGranularity();
  const auto rounded = (size + granularity - 1) / granularity * granularity;
  void *const found = VirtualAlloc(nullptr, rounded, MEM_RESERVE, PAGE_NOACCESS);
  return found ? reinterpret_cast<uintptr_t>(found) : 0;
}

SharedMemory createSharedMemory(std::string_view, size_t size) {
  const HANDLE section = CreateFileMappingW(INVALID_HANDLE_VALUE, nullptr, PAGE_READWRITE, static_cast<DWORD>(size >> 32),
                                            static_cast<DWORD>(size & 0xffffffffU), nullptr);
  return section ? reinterpret_cast<SharedMemory>(section) : InvalidSharedMemory;
}

SharedMemory createNamedSharedMemory(std::string_view name, size_t size) {
  const HANDLE section = CreateFileMappingA(INVALID_HANDLE_VALUE, nullptr, PAGE_READWRITE, static_cast<DWORD>(size >> 32),
                                            static_cast<DWORD>(size & 0xffffffffU), std::string(name).c_str());
  if (section && GetLastError() == ERROR_ALREADY_EXISTS) {
    (void)CloseHandle(section);
    return InvalidSharedMemory;
  }
  return section ? reinterpret_cast<SharedMemory>(section) : InvalidSharedMemory;
}

SharedMemory openNamedSharedMemory(std::string_view name) {
  const HANDLE section = OpenFileMappingA(FILE_MAP_ALL_ACCESS, FALSE, std::string(name).c_str());
  return section ? reinterpret_cast<SharedMemory>(section) : InvalidSharedMemory;
}

void removeNamedSharedMemory(std::string_view) {}

bool mapSharedMemory(SharedMemory memory, uintptr_t address, size_t size, size_t offset, Protection protection) {
  if (memory == InvalidSharedMemory) return false;
  DWORD access = FILE_MAP_READ;
  switch (protection) {
    case Protection::None: access = FILE_MAP_READ; break;
    case Protection::Read: access = FILE_MAP_READ; break;
    case Protection::Write: access = FILE_MAP_WRITE; break;
    case Protection::ReadWrite: access = FILE_MAP_ALL_ACCESS; break;
    case Protection::Execute: access = FILE_MAP_EXECUTE; break;
  }
  void *mapped = MapViewOfFileEx(reinterpret_cast<HANDLE>(memory), access, static_cast<DWORD>(offset >> 32),
                                 static_cast<DWORD>(offset & 0xffffffffU), size, reinterpret_cast<void *>(address));
  if (!mapped && GetLastError() == ERROR_INVALID_ADDRESS) {
    VirtualFree(reinterpret_cast<void *>(address), 0, MEM_RELEASE);
    mapped = MapViewOfFileEx(reinterpret_cast<HANDLE>(memory), access, static_cast<DWORD>(offset >> 32),
                             static_cast<DWORD>(offset & 0xffffffffU), size, reinterpret_cast<void *>(address));
  }
  return mapped && reinterpret_cast<uintptr_t>(mapped) == address;
}

void closeSharedMemory(SharedMemory memory) {
  if (memory != InvalidSharedMemory) (void)CloseHandle(reinterpret_cast<HANDLE>(memory));
}

bool shareableSharedMemory() { return false; }

SharedMemory duplicateSharedMemory(SharedMemory) { return InvalidSharedMemory; }

std::optional<size_t> sharedMemorySize(SharedMemory) { return std::nullopt; }

ReserveResult reserveRange(uint64_t base, uint64_t size) {
  if (base % allocationGranularity() != 0 || size % allocationGranularity() != 0)
    return {.outcome = ReserveOutcome::Failed, .error = "the range is not at the allocation granularity"};
  void *const found = VirtualAlloc(reinterpret_cast<void *>(base), size, MEM_RESERVE, PAGE_NOACCESS);
  if (found) {
    if (reinterpret_cast<uint64_t>(found) == base) return {};
    VirtualFree(found, 0, MEM_RELEASE);
    return {.outcome = ReserveOutcome::Failed, .error = "the allocator ignored the requested base"};
  }
  const DWORD code = GetLastError();
  MEMORY_BASIC_INFORMATION info{};
  for (uint64_t at = base; at < base + size;) {
    if (VirtualQuery(reinterpret_cast<void *>(at), &info, sizeof(info)) == 0) break;
    if (info.State != MEM_FREE)
      return {.outcome = ReserveOutcome::Occupied, .error = {}, .next = reinterpret_cast<uint64_t>(info.BaseAddress) + info.RegionSize};
    at = reinterpret_cast<uint64_t>(info.BaseAddress) + info.RegionSize;
  }
  if (code == ERROR_NOT_ENOUGH_MEMORY || code == ERROR_COMMITMENT_LIMIT)
    return {.outcome = ReserveOutcome::Limited, .error = win32Message(code)};
  void *const probe = VirtualAlloc(nullptr, pageSize(), MEM_RESERVE, PAGE_NOACCESS);
  if (probe) {
    VirtualFree(probe, 0, MEM_RELEASE);
    return {.outcome = ReserveOutcome::Unreachable, .error = {}};
  }
  return {.outcome = ReserveOutcome::Failed, .error = win32Message(code)};
}

bool mapRange(uint64_t base, uint64_t size, Protection protection) {
  if (size == 0 || base % allocationGranularity() != 0 || size % allocationGranularity() != 0) return false;
  for (uint64_t at = base; at < base + size;) {
    MEMORY_BASIC_INFORMATION info{};
    if (VirtualQuery(reinterpret_cast<void *>(at), &info, sizeof(info)) == 0 || info.State != MEM_FREE) return false;
    at = reinterpret_cast<uint64_t>(info.BaseAddress) + info.RegionSize;
  }
  void *const found = VirtualAlloc(reinterpret_cast<void *>(base), size, MEM_RESERVE | MEM_COMMIT, nativeProtection(protection));
  if (!found) return false;
  if (reinterpret_cast<uint64_t>(found) == base) return true;
  VirtualFree(found, 0, MEM_RELEASE);
  return false;
}

bool commitRange(uint64_t base, uint64_t size, Protection protection) {
  void *const found = VirtualAlloc(reinterpret_cast<void *>(base), size, MEM_COMMIT, nativeProtection(protection));
  return found && reinterpret_cast<uint64_t>(found) == base;
}

void unmapRange(uint64_t base, uint64_t size) {
  if (size == 0 || base % allocationGranularity() != 0) return;
  const auto rounded = (size + allocationGranularity() - 1) / allocationGranularity() * allocationGranularity();
  uint64_t extent = 0;
  DWORD type = 0;
  for (uint64_t at = base;;) {
    MEMORY_BASIC_INFORMATION info{};
    if (VirtualQuery(reinterpret_cast<void *>(at), &info, sizeof(info)) == 0) return;
    if (info.State == MEM_FREE || reinterpret_cast<uint64_t>(info.AllocationBase) != base) return;
    if (reinterpret_cast<uint64_t>(info.BaseAddress) != at) return;
    type = info.Type;
    extent = reinterpret_cast<uint64_t>(info.BaseAddress) + info.RegionSize - base;
    at = base + extent;
    if (extent >= rounded) break;
  }
  if (extent != rounded) return;
  MEMORY_BASIC_INFORMATION beyond{};
  if (VirtualQuery(reinterpret_cast<void *>(base + rounded), &beyond, sizeof(beyond)) != 0 && beyond.State != MEM_FREE
      && reinterpret_cast<uint64_t>(beyond.AllocationBase) == base)
    return;
  if (type == MEM_MAPPED || type == MEM_IMAGE) (void)UnmapViewOfFile(reinterpret_cast<void *>(base));
  else VirtualFree(reinterpret_cast<void *>(base), 0, MEM_RELEASE);
}

bool replaceRange(uint64_t base, uint64_t size, Protection protection) {
  unmapRange(base, size);
  return mapRange(base, size, protection);
}

bool rangeMapped(uint64_t base, uint64_t size) {
  const auto end = base + size;
  uint64_t covered = base;
  for (uint64_t at = base; at < end;) {
    MEMORY_BASIC_INFORMATION info{};
    if (VirtualQuery(reinterpret_cast<void *>(at), &info, sizeof(info)) == 0) return false;
    const auto begin = reinterpret_cast<uint64_t>(info.BaseAddress);
    const auto regionEnd = begin + info.RegionSize;
    if (info.State == MEM_FREE) return false;
    if (regionEnd <= covered) {
      at = regionEnd;
      continue;
    }
    if (begin > covered) return false;
    covered = regionEnd;
    at = regionEnd;
  }
  return covered >= end;
}

std::string rangeCoverage(uint64_t base, uint64_t size) {
  const auto end = base + size;
  uint64_t covered = base;
  for (uint64_t at = base; at < end;) {
    MEMORY_BASIC_INFORMATION info{};
    if (VirtualQuery(reinterpret_cast<void *>(at), &info, sizeof(info)) == 0) return "cannot query " + gemstone::hexAddress(at);
    const auto begin = reinterpret_cast<uint64_t>(info.BaseAddress);
    const auto regionEnd = begin + info.RegionSize;
    at = regionEnd;
    if (regionEnd <= base || begin >= end) continue;
    if (info.State == MEM_FREE) continue;
    if (info.State == MEM_COMMIT && info.Protect != PAGE_NOACCESS)
      return gemstone::hexAddress(begin) + "-" + gemstone::hexAddress(regionEnd) + " protection " + std::to_string(info.Protect);
    if (begin > covered) return "a gap before " + gemstone::hexAddress(begin);
    covered = std::max(covered, regionEnd);
  }
  return covered >= end ? "" : "a gap at " + gemstone::hexAddress(covered);
}

uint64_t virtualBytes() {
  uint64_t total = 0;
  for (uint64_t at = 0x10000;;) {
    MEMORY_BASIC_INFORMATION info{};
    if (VirtualQuery(reinterpret_cast<void *>(at), &info, sizeof(info)) == 0) break;
    if (info.State != MEM_FREE) total += info.RegionSize;
    at = reinterpret_cast<uint64_t>(info.BaseAddress) + info.RegionSize;
    if (at == 0) break;
  }
  return total;
}

std::string addressSpaceLimit() {
  JOBOBJECT_EXTENDED_LIMIT_INFORMATION info{};
  if (QueryInformationJobObject(nullptr, JobObjectExtendedLimitInformation, &info, sizeof(info), nullptr)
      && (info.BasicLimitInformation.LimitFlags & JOB_OBJECT_LIMIT_PROCESS_MEMORY))
    return "the job process memory limit is " + std::to_string(info.ProcessMemoryLimit) + " bytes";
  return "the process has no address space limit";
}

uint64_t processIncarnation() {
  FILETIME creation{}, exit{}, kernel{}, user{};
  if (!GetProcessTimes(GetCurrentProcess(), &creation, &exit, &kernel, &user)) return 0;
  ULARGE_INTEGER value{};
  value.LowPart = creation.dwLowDateTime;
  value.HighPart = creation.dwHighDateTime;
  return value.QuadPart;
}

uint32_t processId() { return static_cast<uint32_t>(GetCurrentProcessId()); }
uint32_t currentThreadId() { return static_cast<uint32_t>(GetCurrentThreadId()); }

std::string executablePath() {
  for (DWORD capacity = MAX_PATH;; capacity *= 2) {
    std::wstring path(capacity, L'\0');
    const DWORD length = GetModuleFileNameW(nullptr, path.data(), capacity);
    if (length == 0) return {};
    if (length < capacity) return narrow(std::wstring_view(path.data(), length));
  }
}

size_t readableExtent(uintptr_t address, size_t size) {
  const auto page = static_cast<uintptr_t>(pageSize());
  constexpr size_t batch = 256;
  size_t extent = 0;
  while (extent < size) {
    const auto at = address + extent;
    const auto first = at - (at % page);
    const auto pages = std::min(batch, (size - extent + (at % page) + page - 1) / page);
    size_t index = 0;
    for (; index < pages; ++index) {
      const auto from = index == 0 ? at : first + (index * page);
      MEMORY_BASIC_INFORMATION info{};
      if (VirtualQuery(reinterpret_cast<void *>(from), &info, sizeof(info)) == 0 || info.State != MEM_COMMIT
          || !readableProtection(info.Protect))
        break;
      char probe = 0;
      SIZE_T read = 0;
      if (!ReadProcessMemory(GetCurrentProcess(), reinterpret_cast<void *>(from), &probe, 1, &read) || read != 1) break;
    }
    if (index < pages) return std::min(size, index == 0 ? extent : first + (index * page) - address);
    extent = std::min(size, first + (pages * page) - address);
  }
  return size;
}

std::vector<MemoryRange> writableRanges() {
  std::vector<MemoryRange> ranges;
  uintptr_t at = 0;
  for (;;) {
    MEMORY_BASIC_INFORMATION info{};
    if (VirtualQuery(reinterpret_cast<void *>(at), &info, sizeof(info)) == 0) break;
    const auto begin = reinterpret_cast<uintptr_t>(info.BaseAddress);
    const auto end = begin + info.RegionSize;
    if (info.State == MEM_COMMIT && writableProtection(info.Protect)) {
      if (!ranges.empty() && ranges.back().end == begin) ranges.back().end = end;
      else ranges.push_back({.begin = begin, .end = end});
    }
    if (end <= at) break;
    at = end;
  }
  return ranges;
}

size_t threadCount() {
  const HANDLE snapshot = CreateToolhelp32Snapshot(TH32CS_SNAPTHREAD, 0);
  if (snapshot == INVALID_HANDLE_VALUE) return 0;
  const auto owner = GetCurrentProcessId();
  size_t count = 0;
  THREADENTRY32 entry{};
  entry.dwSize = sizeof(entry);
  if (Thread32First(snapshot, &entry)) {
    do {
      if (entry.th32OwnerProcessID == owner) ++count;
    } while (Thread32Next(snapshot, &entry));
  }
  CloseHandle(snapshot);
  return count;
}

std::vector<std::string> loadedImages() {
  std::vector<std::string> images;
  const HANDLE snapshot = CreateToolhelp32Snapshot(TH32CS_SNAPMODULE | TH32CS_SNAPMODULE32, GetCurrentProcessId());
  if (snapshot == INVALID_HANDLE_VALUE) return images;
  MODULEENTRY32W entry{};
  entry.dwSize = sizeof(entry);
  if (Module32FirstW(snapshot, &entry)) {
    do {
      const int length = WideCharToMultiByte(CP_UTF8, 0, entry.szExePath, -1, nullptr, 0, nullptr, nullptr);
      if (length > 1) {
        std::string path(static_cast<size_t>(length - 1), '\0');
        WideCharToMultiByte(CP_UTF8, 0, entry.szExePath, -1, path.data(), length, nullptr, nullptr);
        images.push_back(std::move(path));
      }
    } while (Module32NextW(snapshot, &entry));
  }
  CloseHandle(snapshot);
  return images;
}

void initialiseSockets() { ensureSockets(); }

int nativeFamily(SocketFamily family) {
  switch (family) {
    case SocketFamily::Unix: return AF_UNIX;
    case SocketFamily::Internet6: return AF_INET6;
    case SocketFamily::Internet: return AF_INET;
  }
  return AF_INET;
}

Socket createStreamSocket(SocketFamily family) {
  ensureSockets();
  const SOCKET created = ::socket(nativeFamily(family), SOCK_STREAM, 0);
  if (created == INVALID_SOCKET) return InvalidSocket;
  (void)SetHandleInformation(reinterpret_cast<HANDLE>(created), HANDLE_FLAG_INHERIT, 0);
  if (!setSocketBlocking(static_cast<Socket>(created), false)) {
    closeSocket(static_cast<Socket>(created));
    return InvalidSocket;
  }
  configureSocket(static_cast<Socket>(created));
  return static_cast<Socket>(created);
}

void configureSocket(Socket) {}

void closeSocket(Socket socket) { (void)closesocket(static_cast<SOCKET>(socket)); }

bool setSocketNoDelay(Socket socket) {
  const int enabled = 1;
  return setsockopt(static_cast<SOCKET>(socket), IPPROTO_TCP, TCP_NODELAY, reinterpret_cast<const char *>(&enabled), sizeof(enabled)) == 0;
}

bool setSocketBlocking(Socket socket, bool blocking) {
  u_long mode = blocking ? 0 : 1;
  return ioctlsocket(static_cast<SOCKET>(socket), FIONBIO, &mode) == 0;
}

std::vector<SocketAddress> internetAddresses(std::string_view host, std::string_view service) {
  ensureSockets();
  addrinfo hints{};
  hints.ai_family = AF_UNSPEC;
  hints.ai_socktype = SOCK_STREAM;
  hints.ai_flags = AI_NUMERICSERV;
  addrinfo *addresses = nullptr;
  if (getaddrinfo(std::string(host).c_str(), std::string(service).c_str(), &hints, &addresses) != 0) return {};
  std::vector<SocketAddress> resolved;
  for (const auto *address = addresses; address; address = address->ai_next) {
    if (address->ai_family != AF_INET && address->ai_family != AF_INET6) continue;
    SocketAddress entry;
    entry.family = address->ai_family == AF_INET6 ? SocketFamily::Internet6 : SocketFamily::Internet;
    entry.size = std::min<size_t>(static_cast<size_t>(address->ai_addrlen), entry.bytes.size());
    std::memcpy(entry.bytes.data(), address->ai_addr, entry.size);
    entry.port = socketPort(entry);
    resolved.push_back(entry);
  }
  freeaddrinfo(addresses);
  return resolved;
}

std::string unixSocketPath(std::string_view endpointPath) {
  std::string path(endpointPath);
  if (path.size() >= 3 && path[0] == '/' && std::isalpha(static_cast<unsigned char>(path[1])) && path[2] == ':') path.erase(0, 1);
  std::replace(path.begin(), path.end(), '/', '\\');
  constexpr size_t limit = 100;
  if (path.size() <= limit) return path;
  const char *user = std::getenv("USER");
  if (!user) user = std::getenv("USERNAME");
  std::string owner = user ? user : "user";
  for (char &character : owner) {
    const auto byte = static_cast<unsigned char>(character);
    if (!(std::isalnum(byte) != 0 || byte == '-' || byte == '.' || byte == '_')) character = '_';
  }
  if (owner.size() > 32) owner.resize(32);
  std::array<char, MAX_PATH> temporary{};
  const DWORD length = GetTempPathA(static_cast<DWORD>(temporary.size()), temporary.data());
  if (length == 0 || length >= temporary.size()) return path;
  std::string directory(temporary.data(), length);
  while (!directory.empty() && (directory.back() == '\\' || directory.back() == '/'))
    directory.pop_back();
  directory += "\\gemstone-" + owner;
  if (directory.size() + 22 > limit) return path;
  if (!CreateDirectoryA(directory.c_str(), nullptr) && GetLastError() != ERROR_ALREADY_EXISTS) return path;
  uint64_t hash = 0xcbf29ce484222325ull;
  for (const char character : path) {
    hash ^= static_cast<unsigned char>(character);
    hash *= 0x100000001b3ull;
  }
  char name[24];
  std::snprintf(name, sizeof(name), "\\%016llx.sock", static_cast<unsigned long long>(hash));
  return directory + name;
}

SocketAddress unixAddress(std::string_view path) {
  SocketAddress address;
  address.family = SocketFamily::Unix;
  sockaddr_un native{};
  native.sun_family = AF_UNIX;
  if (path.size() >= sizeof(native.sun_path)) return address;
  std::memcpy(native.sun_path, path.data(), path.size());
  native.sun_path[path.size()] = '\0';
  address.size = sizeof(native);
  std::memcpy(address.bytes.data(), &native, address.size);
  return address;
}

bool connectSocket(Socket socket, const SocketAddress &address, int timeoutMillis) {
  const SOCKET native = static_cast<SOCKET>(socket);
  if (::connect(native, reinterpret_cast<const sockaddr *>(address.bytes.data()), static_cast<int>(address.size)) == 0) return true;
  const int error = WSAGetLastError();
  if (error != WSAEWOULDBLOCK && error != WSAEINPROGRESS && error != WSAEALREADY && error != WSAEINTR) return false;
  if (!waitSocket(socket, SocketEvent::Write, timeoutMillis)) return false;
  int pending = 0;
  int length = sizeof(pending);
  if (getsockopt(native, SOL_SOCKET, SO_ERROR, reinterpret_cast<char *>(&pending), &length) == SOCKET_ERROR) return false;
  return pending == 0;
}

bool bindSocket(Socket socket, const SocketAddress &address) {
  return ::bind(static_cast<SOCKET>(socket), reinterpret_cast<const sockaddr *>(address.bytes.data()), static_cast<int>(address.size)) == 0;
}

bool listenSocket(Socket socket, int backlog) { return ::listen(static_cast<SOCKET>(socket), backlog) == 0; }

Socket acceptSocket(Socket socket) {
  const SOCKET accepted = ::accept(static_cast<SOCKET>(socket), nullptr, nullptr);
  if (accepted == INVALID_SOCKET) return InvalidSocket;
  (void)setSocketBlocking(static_cast<Socket>(accepted), true);
  return static_cast<Socket>(accepted);
}

bool shutdownSocket(Socket socket) { return ::shutdown(static_cast<SOCKET>(socket), SD_BOTH) == 0; }

std::optional<SocketAddress> localAddress(Socket socket) {
  sockaddr_storage native{};
  int length = sizeof(native);
  if (getsockname(static_cast<SOCKET>(socket), reinterpret_cast<sockaddr *>(&native), &length) == SOCKET_ERROR) return std::nullopt;
  SocketAddress address;
  address.family = native.ss_family == AF_INET6 ? SocketFamily::Internet6 : SocketFamily::Internet;
  address.size = std::min<size_t>(static_cast<size_t>(length), address.bytes.size());
  std::memcpy(address.bytes.data(), &native, address.size);
  address.port = socketPort(address);
  return address;
}

bool waitSocket(Socket socket, SocketEvent event, int timeoutMillis) {
  const auto deadline = std::chrono::steady_clock::now() + std::chrono::milliseconds(timeoutMillis);
  for (;;) {
    const auto remaining = std::chrono::duration_cast<std::chrono::milliseconds>(deadline - std::chrono::steady_clock::now()).count();
    if (remaining <= 0) return false;
    WSAPOLLFD item{};
    item.fd = static_cast<SOCKET>(socket);
    item.events = event == SocketEvent::Write ? POLLOUT : POLLIN;
    const int result = WSAPoll(&item, 1, static_cast<int>(remaining));
    if (result == SOCKET_ERROR) {
      if (WSAGetLastError() == WSAEINTR) continue;
      return false;
    }
    return result > 0 && (item.revents & POLLNVAL) == 0;
  }
}

int lastSocketError() { return WSAGetLastError(); }
bool socketWouldBlock(int error) { return error == WSAEWOULDBLOCK; }
bool socketInterrupted(int error) { return error == WSAEINTR; }
bool socketInProgress(int error) { return error == WSAEWOULDBLOCK || error == WSAEINPROGRESS || error == WSAEALREADY; }

ptrdiff_t sendNoSignal(Socket socket, const void *data, size_t size) {
  return ::send(static_cast<SOCKET>(socket), static_cast<const char *>(data), static_cast<int>(size), 0);
}

ptrdiff_t receiveSocket(Socket socket, void *data, size_t size) {
  return ::recv(static_cast<SOCKET>(socket), static_cast<char *>(data), static_cast<int>(size), 0);
}

void closeDescriptor(int descriptor) { _close(descriptor); }

int abortStatus() { return static_cast<int>(0xC0000409u); }

bool executableFile(std::string_view path) {
  const std::wstring file = wide(path);
  const DWORD attributes = GetFileAttributesW(file.c_str());
  return attributes != INVALID_FILE_ATTRIBUTES && (attributes & FILE_ATTRIBUTE_DIRECTORY) == 0;
}

bool copyFile(std::string_view from, std::string_view to) { return CopyFileW(wide(from).c_str(), wide(to).c_str(), FALSE) != 0; }

char pathListSeparator() { return ';'; }

void *alignedAllocate(size_t alignment, size_t size) { return _aligned_malloc(size, alignment); }

void alignedFree(void *memory) { _aligned_free(memory); }

Library openLibrary(std::string_view name) { return LoadLibraryW(wide(name).c_str()); }

Library ownLibrary() {
  HMODULE module = nullptr;
  return GetModuleHandleExW(GET_MODULE_HANDLE_EX_FLAG_FROM_ADDRESS | GET_MODULE_HANDLE_EX_FLAG_UNCHANGED_REFCOUNT,
                            reinterpret_cast<LPCWSTR>(&ownLibrary), &module)
             ? module
             : InvalidLibrary;
}

void *librarySymbol(Library library, std::string_view name) {
  return library ? reinterpret_cast<void *>(GetProcAddress(static_cast<HMODULE>(library), std::string(name).c_str())) : nullptr;
}

std::string libraryPath(const void *symbol) {
  HMODULE module = nullptr;
  if (!symbol
      || !GetModuleHandleExW(GET_MODULE_HANDLE_EX_FLAG_FROM_ADDRESS | GET_MODULE_HANDLE_EX_FLAG_UNCHANGED_REFCOUNT,
                             reinterpret_cast<LPCWSTR>(symbol), &module))
    return {};
  std::wstring path(MAX_PATH, L'\0');
  for (;;) {
    const DWORD length = GetModuleFileNameW(module, path.data(), static_cast<DWORD>(path.size()));
    if (length == 0) return {};
    if (length < path.size()) {
      path.resize(length);
      return narrow(path);
    }
    path.resize(path.size() * 2);
  }
}

bool addressInLoadedImage(uintptr_t address) {
  HMODULE module = nullptr;
  return GetModuleHandleExW(GET_MODULE_HANDLE_EX_FLAG_FROM_ADDRESS | GET_MODULE_HANDLE_EX_FLAG_UNCHANGED_REFCOUNT,
                            reinterpret_cast<LPCWSTR>(address), &module)
         != 0;
}

std::string libraryError() { return win32Message(GetLastError()); }

void closeLibrary(Library library) {
  if (library) (void)FreeLibrary(static_cast<HMODULE>(library));
}

bool setEnvironment(const char *name, const char *value) {
  const bool crt = _putenv_s(name, value) == 0;
  const bool system = SetEnvironmentVariableW(wide(name).c_str(), *value ? wide(value).c_str() : nullptr) != 0;
  return crt && system;
}
bool unsetEnvironment(const char *name) {
  const bool crt = _putenv_s(name, "") == 0;
  const bool system = SetEnvironmentVariableW(wide(name).c_str(), nullptr) != 0;
  return crt && system;
}

bool writeFile(const std::string &path, const void *bytes, size_t size) {
  const HANDLE file = CreateFileW(wide(path).c_str(), GENERIC_WRITE, 0, nullptr, CREATE_ALWAYS, FILE_ATTRIBUTE_NORMAL, nullptr);
  if (file == INVALID_HANDLE_VALUE) return false;
  const auto *source = static_cast<const uint8_t *>(bytes);
  bool written = true;
  for (size_t offset = 0; offset < size;) {
    const DWORD chunk = static_cast<DWORD>(std::min<size_t>(size - offset, 1U << 30));
    DWORD count = 0;
    if (!WriteFile(file, source + offset, chunk, &count, nullptr) || count == 0) {
      written = false;
      break;
    }
    offset += count;
  }
  CloseHandle(file);
  return written;
}

std::string createTemporaryDirectory(std::string_view name) {
  std::wstring root;
  for (DWORD capacity = MAX_PATH;; capacity *= 2) {
    root.resize(capacity);
    const DWORD length = GetTempPathW(capacity, root.data());
    if (length == 0) {
      root = L".";
      break;
    }
    if (length < capacity) {
      root.resize(length);
      break;
    }
  }
  while (root.size() > 1 && (root.back() == L'\\' || root.back() == L'/'))
    root.pop_back();
  std::random_device device;
  const std::string pattern(name);
  for (int attempt = 0; attempt < 128; ++attempt) {
    std::string candidate = pattern;
    const auto position = candidate.find("XXXXXX");
    if (position == std::string::npos) candidate += "-";
    if (position != std::string::npos) {
      char digits[7];
      std::snprintf(digits, sizeof(digits), "%06x", static_cast<unsigned>(device() & 0xffffff));
      candidate.replace(position, 6, digits);
    } else {
      char digits[9];
      std::snprintf(digits, sizeof(digits), "%08x", static_cast<unsigned>(device()));
      candidate += digits;
    }
    const std::wstring path = root + L"\\" + wide(candidate);
    if (CreateDirectoryW(path.c_str(), nullptr)) return narrow(path);
    if (GetLastError() != ERROR_ALREADY_EXISTS) return {};
  }
  return {};
}

ProcessResult runProcess(std::vector<std::string> arguments) {
  ProcessResult result;
  if (arguments.empty()) return result;
  SECURITY_ATTRIBUTES inheritable{sizeof(SECURITY_ATTRIBUTES), nullptr, TRUE};
  HANDLE readEnd = nullptr, writeEnd = nullptr;
  if (!CreatePipe(&readEnd, &writeEnd, &inheritable, 0)) return result;
  (void)SetHandleInformation(readEnd, HANDLE_FLAG_INHERIT, 0);
  std::wstring commandLine;
  for (const auto &argument : arguments) {
    if (!commandLine.empty()) commandLine.push_back(L' ');
    commandLine += quoteArgument(wide(argument));
  }
  STARTUPINFOW startup{};
  startup.cb = sizeof(startup);
  startup.dwFlags = STARTF_USESTDHANDLES;
  startup.hStdInput = GetStdHandle(STD_INPUT_HANDLE);
  startup.hStdOutput = writeEnd;
  startup.hStdError = writeEnd;
  PROCESS_INFORMATION process{};
  const BOOL started = CreateProcessW(nullptr, commandLine.data(), nullptr, nullptr, TRUE, 0, nullptr, nullptr, &startup, &process);
  CloseHandle(writeEnd);
  if (!started) {
    CloseHandle(readEnd);
    result.status = 127;
    return result;
  }
  std::array<char, 4096> buffer{};
  DWORD count = 0;
  while (ReadFile(readEnd, buffer.data(), static_cast<DWORD>(buffer.size()), &count, nullptr) && count > 0)
    result.output.append(buffer.data(), count);
  CloseHandle(readEnd);
  WaitForSingleObject(process.hProcess, INFINITE);
  DWORD code = 0;
  if (GetExitCodeProcess(process.hProcess, &code)) result.status = static_cast<int>(code);
  CloseHandle(process.hThread);
  CloseHandle(process.hProcess);
  return result;
}

} // namespace gemstone::platform
