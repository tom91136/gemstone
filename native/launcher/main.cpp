#include <algorithm>
#include <cstddef>
#include <cstdint>
#include <cstdio>
#include <cstring>
#include <cwchar>
#include <cwctype>
#include <exception>
#include <filesystem>
#include <map>
#include <optional>
#include <set>
#include <string>
#include <string_view>
#include <utility>
#include <vector>

#include <gemstone/windows.hpp>

#include "pe_imports.hpp"
#include <tlhelp32.h>

namespace {

namespace launcher = gemstone::launcher;

constexpr DWORD Refused = 86;
constexpr size_t PageSize = 0x1000;
constexpr uint64_t BlockSize = 0x10000;
constexpr uint64_t ReachableFromImage = 0xffff0000;

std::string utf8(std::wstring_view text) {
  const auto size = WideCharToMultiByte(CP_UTF8, 0, text.data(), static_cast<int>(text.size()), nullptr, 0, nullptr, nullptr);
  std::string result(static_cast<size_t>(size), '\0');
  WideCharToMultiByte(CP_UTF8, 0, text.data(), static_cast<int>(text.size()), result.data(), size, nullptr, nullptr);
  return result;
}

void report(std::wstring_view message) {
  const auto line = "gemstone: " + utf8(message) + "\n";
  DWORD written = 0;
  WriteFile(GetStdHandle(STD_ERROR_HANDLE), line.data(), static_cast<DWORD>(line.size()), &written, nullptr);
}

struct Refusal : std::exception {
  explicit Refusal(std::wstring text) : message(std::move(text)) {}
  std::wstring message;
};

[[noreturn]] void fail(std::wstring message) { throw Refusal{std::move(message)}; }

std::wstring widen(const std::string &text) { return {text.begin(), text.end()}; }

[[noreturn]] void failWithError(const std::wstring &message) {
  const auto code = GetLastError();
  wchar_t *text = nullptr;
  const auto size = FormatMessageW(FORMAT_MESSAGE_ALLOCATE_BUFFER | FORMAT_MESSAGE_FROM_SYSTEM | FORMAT_MESSAGE_IGNORE_INSERTS, nullptr,
                                   code, 0, reinterpret_cast<wchar_t *>(&text), 0, nullptr);
  std::wstring reason(text ? text : L"", size);
  while (!reason.empty() && std::iswspace(reason.back()))
    reason.pop_back();
  fail(message + L": " + (reason.empty() ? L"error " + std::to_wstring(code) : reason));
}

struct FileIdentity {
  DWORD volume;
  DWORD high;
  DWORD low;
  bool operator==(const FileIdentity &) const = default;
};

FileIdentity identity(HANDLE file, const std::wstring &path) {
  BY_HANDLE_FILE_INFORMATION information{};
  if (!GetFileInformationByHandle(file, &information)) failWithError(L"cannot identify " + path);
  return {.volume = information.dwVolumeSerialNumber, .high = information.nFileIndexHigh, .low = information.nFileIndexLow};
}

std::wstring finalPath(HANDLE file) {
  std::wstring path(32768, L'\0');
  path.resize(GetFinalPathNameByHandleW(file, path.data(), static_cast<DWORD>(path.size()), FILE_NAME_NORMALIZED));
  if (path.empty()) failWithError(L"cannot name a loaded file");
  if (path.starts_with(LR"(\\?\UNC\)")) return LR"(\\)" + path.substr(8);
  return path.starts_with(LR"(\\?\)") ? path.substr(4) : path;
}

std::wstring baseName(const std::wstring &path) {
  auto name = std::filesystem::path(path).filename().wstring();
  std::transform(name.begin(), name.end(), name.begin(), [](wchar_t character) { return static_cast<wchar_t>(std::towlower(character)); });
  return name;
}

struct Library {
  std::wstring path;
  std::wstring name;
  std::string import;
  FileIdentity file;
};

bool ascii(const std::wstring &text) {
  return std::all_of(text.begin(), text.end(), [](wchar_t character) { return character < 128; });
}

Library library(const std::wstring &path) {
  auto *const file = CreateFileW(path.c_str(), 0, FILE_SHARE_READ | FILE_SHARE_WRITE | FILE_SHARE_DELETE, nullptr, OPEN_EXISTING,
                                 FILE_ATTRIBUTE_NORMAL, nullptr);
  if (file == INVALID_HANDLE_VALUE) failWithError(L"cannot open " + path);
  const auto found = identity(file, path);
  CloseHandle(file);
  auto imported = path;
  if (!ascii(imported)) {
    imported.resize(32768);
    imported.resize(GetShortPathNameW(path.c_str(), imported.data(), static_cast<DWORD>(imported.size())));
  }
  if (imported.empty() || !ascii(imported)) fail(path + L" has no ASCII name, so a program cannot import it");
  return {.path = path, .name = baseName(path), .import = utf8(imported), .file = found};
}

struct Process {
  HANDLE handle = nullptr;
  std::wstring path;
  std::set<size_t> loaded;
  bool started = false;
};

void read(const Process &process, const std::byte *address, void *target, size_t size) {
  if (!ReadProcessMemory(process.handle, address, target, size, nullptr)) failWithError(L"cannot read " + process.path);
}

void write(const Process &process, std::byte *address, const std::vector<std::byte> &bytes) {
  if (!WriteProcessMemory(process.handle, address, bytes.data(), bytes.size(), nullptr)) failWithError(L"cannot change " + process.path);
}

std::byte *allocateAfter(const Process &process, const std::byte *base, uint64_t imageSize) {
  const auto start = reinterpret_cast<uint64_t>(base);
  const auto aligned = [](uint64_t value) { return (value + BlockSize - 1) / BlockSize * BlockSize; };
  MEMORY_BASIC_INFORMATION region{};
  for (auto at = aligned(start + imageSize); at - start < ReachableFromImage;) {
    if (!VirtualQueryEx(process.handle, reinterpret_cast<void *>(at), &region, sizeof(region))) break;
    const auto end = reinterpret_cast<uint64_t>(region.BaseAddress) + region.RegionSize;
    if (region.State == MEM_FREE && end - at >= BlockSize)
      if (auto *block = VirtualAllocEx(process.handle, reinterpret_cast<void *>(at), BlockSize, MEM_RESERVE | MEM_COMMIT, PAGE_READWRITE))
        return static_cast<std::byte *>(block);
    at = std::max(aligned(end), at + BlockSize);
  }
  fail(L"cannot treat " + process.path + L": there is no free memory after its image");
}

void addImports(const Process &process, std::byte *base, const std::vector<std::string> &imports) {
  std::vector<std::byte> headers(PageSize);
  read(process, base, headers.data(), headers.size());
  const auto image = launcher::readImage(headers);
  if (!image) fail(L"cannot treat " + process.path + L": " + widen(image.error()));
  if (image->headerSize > headers.size()) {
    headers.resize(image->headerSize);
    read(process, base, headers.data(), headers.size());
  }
  std::vector<std::byte> descriptors;
  for (size_t offset = 0; image->importRva != 0; offset += launcher::ImportDescriptorSize) {
    std::byte descriptor[launcher::ImportDescriptorSize];
    read(process, base + image->importRva + offset, descriptor, sizeof(descriptor));
    uint32_t name = 0;
    uint32_t address = 0;
    std::memcpy(&name, descriptor + 12, sizeof(name));
    std::memcpy(&address, descriptor + 16, sizeof(address));
    if (name == 0 || address == 0) break;
    descriptors.insert(descriptors.end(), std::begin(descriptor), std::end(descriptor));
  }
  auto *block = allocateAfter(process, base, image->imageSize);
  const auto rewrite = launcher::addImports(headers, descriptors, static_cast<uint32_t>(block - base), imports);
  if (!rewrite) fail(L"cannot treat " + process.path + L": " + widen(rewrite.error()));
  if (rewrite->block.size() > BlockSize) fail(L"cannot treat " + process.path + L": it imports too many libraries");
  write(process, block, rewrite->block);
  DWORD previous = 0;
  if (!VirtualProtectEx(process.handle, base, rewrite->headers.size(), PAGE_READWRITE, &previous))
    failWithError(L"cannot change " + process.path);
  write(process, base, rewrite->headers);
  VirtualProtectEx(process.handle, base, rewrite->headers.size(), previous, &previous);
}

void checkLoad(Process &process, HANDLE file, const std::vector<Library> &libraries) {
  if (!file) fail(L"cannot check a library that " + process.path + L" loaded");
  const auto path = finalPath(file);
  const auto name = baseName(path);
  const auto loaded = identity(file, path);
  bool expected = false;
  size_t other = libraries.size();
  for (size_t index = 0; index < libraries.size(); ++index) {
    if (libraries[index].name != name) continue;
    if (libraries[index].file == loaded) {
      process.loaded.insert(index);
      expected = true;
    } else {
      other = index;
    }
  }
  if (!expected && other < libraries.size()) fail(process.path + L" loaded " + path + L" instead of Gemstone's " + libraries[other].path);
}

std::wstring hexadecimal(DWORD value) {
  wchar_t text[11];
  std::swprintf(text, 11, L"0x%08lX", value);
  return text;
}

BOOL WINAPI leaveInterruptsToTheProgram(DWORD event) { return event == CTRL_C_EVENT || event == CTRL_BREAK_EVENT; }

void end(HANDLE process, std::vector<HANDLE> &ending) {
  HANDLE kept = nullptr;
  if (DuplicateHandle(GetCurrentProcess(), process, GetCurrentProcess(), &kept, SYNCHRONIZE, FALSE, 0)) ending.push_back(kept);
  TerminateProcess(process, Refused);
}

DWORD supervise(const PROCESS_INFORMATION &root, const std::vector<Library> &libraries) {
  std::vector<std::string> imports;
  imports.reserve(libraries.size());
  for (const auto &entry : libraries)
    imports.push_back(entry.import);
  std::map<DWORD, Process> processes;
  std::vector<HANDLE> ending{root.hProcess};
  std::optional<DWORD> status;
  const auto finish = [&](DWORD result) {
    status = result;
    for (const auto &[_, running] : processes)
      end(running.handle, ending);
  };
  for (DEBUG_EVENT event{}; !status || !processes.empty();) {
    if (!WaitForDebugEvent(&event, INFINITE)) failWithError(L"cannot follow the program");
    DWORD continuation = DBG_CONTINUE;
    try {
      switch (event.dwDebugEventCode) {
        case CREATE_PROCESS_DEBUG_EVENT: {
          const auto &created = event.u.CreateProcessInfo;
          auto &process = processes[event.dwProcessId] = {.handle = created.hProcess, .path = {}, .loaded = {}};
          process.path = finalPath(created.hFile);
          CloseHandle(created.hFile);
          if (status) end(created.hProcess, ending);
          else addImports(process, static_cast<std::byte *>(created.lpBaseOfImage), imports);
          break;
        }
        case LOAD_DLL_DEBUG_EVENT:
          if (!status) checkLoad(processes.at(event.dwProcessId), event.u.LoadDll.hFile, libraries);
          CloseHandle(event.u.LoadDll.hFile);
          break;
        case EXCEPTION_DEBUG_EVENT: {
          auto &process = processes.at(event.dwProcessId);
          const auto code = event.u.Exception.ExceptionRecord.ExceptionCode;
          if (!process.started && code == EXCEPTION_BREAKPOINT) {
            process.started = true;
            if (!status && process.loaded.size() != libraries.size()) fail(process.path + L" started without Gemstone's libraries");
          } else if (code != EXCEPTION_INVALID_HANDLE || !event.u.Exception.dwFirstChance) {
            continuation = DBG_EXCEPTION_NOT_HANDLED;
          }
          break;
        }
        case EXIT_PROCESS_DEBUG_EVENT: {
          const auto &process = processes.at(event.dwProcessId);
          const auto code = event.u.ExitProcess.dwExitCode;
          if (!status && !process.started) report(process.path + L" ended while it was loading, with status " + hexadecimal(code));
          processes.erase(event.dwProcessId);
          if (!status && event.dwProcessId == root.dwProcessId) finish(code);
          break;
        }
        default: break;
      }
    } catch (const Refusal &refusal) {
      report(refusal.message);
      finish(Refused);
    }
    ContinueDebugEvent(event.dwProcessId, event.dwThreadId, continuation);
  }
  for (auto *const process : ending)
    WaitForSingleObject(process, INFINITE);
  return *status;
}

void endWithStarter() {
  auto *const snapshot = CreateToolhelp32Snapshot(TH32CS_SNAPPROCESS, 0);
  if (snapshot == INVALID_HANDLE_VALUE) failWithError(L"cannot find the process that started the launcher");
  PROCESSENTRY32W entry{};
  entry.dwSize = sizeof(entry);
  DWORD starter = 0;
  for (auto more = Process32FirstW(snapshot, &entry); more; more = Process32NextW(snapshot, &entry))
    if (entry.th32ProcessID == GetCurrentProcessId()) starter = entry.th32ParentProcessID;
  CloseHandle(snapshot);
  auto *const handle = OpenProcess(SYNCHRONIZE | PROCESS_QUERY_LIMITED_INFORMATION, FALSE, starter);
  if (!handle) return;
  const auto created = [](HANDLE process) {
    FILETIME creation{};
    FILETIME exit{};
    FILETIME kernel{};
    FILETIME user{};
    GetProcessTimes(process, &creation, &exit, &kernel, &user);
    return creation;
  };
  const auto theirs = created(handle);
  const auto ours = created(GetCurrentProcess());
  if (CompareFileTime(&theirs, &ours) > 0) return;
  HANDLE waiting = nullptr;
  if (!RegisterWaitForSingleObject(&waiting, handle, [](void *, BOOLEAN) { ExitProcess(Refused); }, nullptr, INFINITE, WT_EXECUTEONLYONCE))
    failWithError(L"cannot follow the process that started the launcher");
}

} // namespace

int main() {
  try {
    const auto invocation = launcher::readInvocation(GetCommandLineW());
    if (!invocation) fail(widen(invocation.error()));
    std::vector<Library> libraries;
    for (const auto &path : invocation->libraries)
      libraries.push_back(library(path));

    endWithStarter();
    if (GetEnvironmentVariableW(L"_NO_DEBUG_HEAP", nullptr, 0) == 0) SetEnvironmentVariableW(L"_NO_DEBUG_HEAP", L"1");
    SetConsoleCtrlHandler(leaveInterruptsToTheProgram, TRUE);
    STARTUPINFOW startup{};
    GetStartupInfoW(&startup);
    PROCESS_INFORMATION program{};
    auto command = invocation->command;
    if (!CreateProcessW(nullptr, command.data(), nullptr, nullptr, TRUE, DEBUG_PROCESS, nullptr, nullptr, &startup, &program))
      failWithError(L"cannot start " + invocation->command);
    CloseHandle(program.hThread);
    ExitProcess(supervise(program, libraries));
  } catch (const Refusal &refusal) {
    report(refusal.message);
    return Refused;
  } catch (const std::exception &error) {
    report(widen(error.what()));
    return Refused;
  } catch (...) {
    return Refused;
  }
}
