#pragma once

#include <array>
#include <cstddef>
#include <cstdint>
#include <optional>
#include <string>
#include <string_view>
#include <vector>

namespace gemstone::platform {

enum class ReserveOutcome { Reserved, Occupied, Unreachable, Limited, Failed };

struct ReserveResult {
  ReserveOutcome outcome = ReserveOutcome::Reserved;
  std::string error;
  uint64_t next = 0;
};

enum class Protection { None, Read, Write, ReadWrite, Execute };

using Socket = intptr_t;
inline constexpr Socket InvalidSocket = -1;

using Library = void *;
inline constexpr void *InvalidLibrary = nullptr;

enum class SocketFamily { Unix, Internet, Internet6 };
enum class SocketEvent { Read, Write };

struct SocketAddress {
  SocketFamily family = SocketFamily::Internet;
  std::array<uint8_t, 128> bytes{};
  size_t size = 0;
  uint16_t port = 0;
};

struct ProcessResult {
  int status = -1;
  std::string output;
};

size_t pageSize();
size_t allocationGranularity();
ReserveResult reserveRange(uint64_t base, uint64_t size);
bool mapRange(uint64_t base, uint64_t size, Protection protection);
bool commitRange(uint64_t base, uint64_t size, Protection protection);
bool replaceRange(uint64_t base, uint64_t size, Protection protection);
void unmapRange(uint64_t base, uint64_t size);
bool rangeMapped(uint64_t base, uint64_t size);
std::string rangeCoverage(uint64_t base, uint64_t size);

uintptr_t reserveAny(size_t size);

using SharedMemory = intptr_t;
inline constexpr SharedMemory InvalidSharedMemory = -1;

SharedMemory createSharedMemory(std::string_view name, size_t size);
bool mapSharedMemory(SharedMemory memory, uintptr_t address, size_t size, size_t offset, Protection protection);
void closeSharedMemory(SharedMemory memory);
bool shareableSharedMemory();
SharedMemory duplicateSharedMemory(SharedMemory memory);
std::optional<size_t> sharedMemorySize(SharedMemory memory);
SharedMemory createNamedSharedMemory(std::string_view name, size_t size);
SharedMemory openNamedSharedMemory(std::string_view name);
void removeNamedSharedMemory(std::string_view name);

uint64_t virtualBytes();
std::string addressSpaceLimit();
uint64_t processIncarnation();
uint32_t processId();
uint32_t currentThreadId();
std::string executablePath();
size_t readableExtent(uintptr_t address, size_t size);
bool addressInLoadedImage(uintptr_t address);

struct MemoryRange {
  uintptr_t begin;
  uintptr_t end;
};
std::vector<MemoryRange> writableRanges();

size_t threadCount();
std::vector<std::string> loadedImages();

void initialiseSockets();
Socket createStreamSocket(SocketFamily family);
void configureSocket(Socket socket);
void closeSocket(Socket socket);
bool setSocketNoDelay(Socket socket);
bool setSocketBlocking(Socket socket, bool blocking);
std::vector<SocketAddress> internetAddresses(std::string_view host, std::string_view service);
SocketAddress unixAddress(std::string_view path);
std::string unixSocketPath(std::string_view endpointPath);
bool connectSocket(Socket socket, const SocketAddress &address, int timeoutMillis);
bool bindSocket(Socket socket, const SocketAddress &address);
bool listenSocket(Socket socket, int backlog);
Socket acceptSocket(Socket socket);
bool shutdownSocket(Socket socket);
std::optional<SocketAddress> localAddress(Socket socket);
bool waitSocket(Socket socket, SocketEvent event, int timeoutMillis);
int lastSocketError();
bool socketWouldBlock(int error);
bool socketInterrupted(int error);
bool socketInProgress(int error);
ptrdiff_t sendNoSignal(Socket socket, const void *data, size_t size);
ptrdiff_t receiveSocket(Socket socket, void *data, size_t size);

void closeDescriptor(int descriptor);
int abortStatus();

bool executableFile(std::string_view path);
bool copyFile(std::string_view from, std::string_view to);
char pathListSeparator();
void *alignedAllocate(size_t alignment, size_t size);
void alignedFree(void *memory);

Library openLibrary(std::string_view name);
Library ownLibrary();
void *librarySymbol(Library library, std::string_view name);
std::string libraryPath(const void *symbol);
std::string libraryError();
void closeLibrary(Library library);

bool setEnvironment(const char *name, const char *value);
bool unsetEnvironment(const char *name);

bool writeFile(const std::string &path, const void *bytes, size_t size);
std::string createTemporaryDirectory(std::string_view name);
ProcessResult runProcess(std::vector<std::string> arguments);

} // namespace gemstone::platform
