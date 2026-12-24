#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <cwchar>
#include <exception>
#include <string>
#include <thread>
#include <vector>

#include <gemstone/windows.hpp>

extern "C" __declspec(dllimport) const char *gemstone_vendor_origin();

namespace {

HANDLE interrupted;

struct Thrown : std::exception {};

std::string narrow(const std::wstring &text) {
  const auto size = WideCharToMultiByte(CP_UTF8, 0, text.data(), static_cast<int>(text.size()), nullptr, 0, nullptr, nullptr);
  std::string result(static_cast<size_t>(size), '\0');
  WideCharToMultiByte(CP_UTF8, 0, text.data(), static_cast<int>(text.size()), result.data(), size, nullptr, nullptr);
  return result;
}

void report(const std::wstring &operation, HMODULE module) {
  if (!module) {
    std::printf("%ls failed %lu\n", operation.c_str(), GetLastError());
    return;
  }
  wchar_t path[MAX_PATH] = {};
  GetModuleFileNameW(module, path, MAX_PATH);
  const auto address = GetProcAddress(module, "gemstone_vendor_origin");
  const char *(*origin)() = nullptr;
  std::memcpy(&origin, &address, sizeof(origin));
  std::printf("%ls %s %s\n", operation.c_str(), origin ? origin() : "other", narrow(path).c_str());
}

int spawn(const std::wstring &arguments, bool await = true) {
  wchar_t self[MAX_PATH] = {};
  GetModuleFileNameW(nullptr, self, MAX_PATH);
  std::wstring command = L"\"" + std::wstring(self) + L"\" " + arguments;
  STARTUPINFOW startup{};
  startup.cb = sizeof(startup);
  PROCESS_INFORMATION process{};
  std::fflush(stdout);
  if (!CreateProcessW(nullptr, command.data(), nullptr, nullptr, TRUE, 0, nullptr, nullptr, &startup, &process)) return -1;
  DWORD status = 0;
  if (await) WaitForSingleObject(process.hProcess, INFINITE);
  GetExitCodeProcess(process.hProcess, &status);
  CloseHandle(process.hThread);
  CloseHandle(process.hProcess);
  return static_cast<int>(status);
}

void write(const std::wstring &file) {
  const auto staged = file + L".part";
  if (FILE *output = _wfopen(staged.c_str(), L"w")) {
    std::fprintf(output, "%lu\n", GetCurrentProcessId());
    std::fclose(output);
    MoveFileW(staged.c_str(), file.c_str());
  }
}

BOOL WINAPI interrupt(DWORD) { return SetEvent(interrupted); }

LONG WINAPI filtered(EXCEPTION_POINTERS *) {
  std::printf("filtered\n");
  std::fflush(stdout);
  ExitProcess(3);
}

} // namespace

int wmain(int argc, wchar_t **argv) {
  const std::vector<std::wstring> arguments(argv + 1, argv + argc);
  for (size_t index = 0; index < arguments.size(); ++index) {
    const auto &operation = arguments[index];
    const auto next = [&] { return arguments[++index]; };
    const auto rest = [&] {
      std::wstring joined;
      while (index + 1 < arguments.size())
        joined += L"\"" + arguments[++index] + L"\" ";
      return joined;
    };
    if (operation == L"import") {
      std::printf("import %s\n", gemstone_vendor_origin());
    } else if (operation == L"load" || operation == L"loada") {
      const auto flags = static_cast<DWORD>(std::wcstoul(next().c_str(), nullptr, 16));
      const auto name = next();
      const auto label = operation + L" " + std::to_wstring(flags);
      report(label,
             operation == L"load" ? LoadLibraryExW(name.c_str(), nullptr, flags) : LoadLibraryExA(narrow(name).c_str(), nullptr, flags));
    } else if (operation == L"child") {
      return spawn(rest());
    } else if (operation == L"echo") {
      std::printf("command %s\n", narrow(rest()).c_str());
      const auto *value = _wgetenv(L"GEMSTONE_PROBE");
      std::printf("environment %s\n", value ? narrow(value).c_str() : "unset");
      wchar_t directory[MAX_PATH] = {};
      GetCurrentDirectoryW(MAX_PATH, directory);
      std::printf("directory %s\n", narrow(directory).c_str());
      std::string input;
      for (int character = std::getchar(); character != EOF; character = std::getchar())
        input += static_cast<char>(character);
      std::printf("input %s\n", input.c_str());
      std::fprintf(stderr, "error stream\n");
    } else if (operation == L"raw") {
      std::printf("raw %s\n", narrow(GetCommandLineW()).c_str());
      return 0;
    } else if (operation == L"exit") {
      return static_cast<int>(std::wcstoul(next().c_str(), nullptr, 0));
    } else if (operation == L"pid") {
      write(next());
    } else if (operation == L"leave") {
      const auto file = next();
      if (spawn(L"wait \"" + file + L"\"", false) < 0) return 1;
      while (GetFileAttributesW(file.c_str()) == INVALID_FILE_ATTRIBUTES)
        Sleep(10);
    } else if (operation == L"wait") {
      write(next());
      Sleep(INFINITE);
    } else if (operation == L"interrupted") {
      interrupted = CreateEventW(nullptr, TRUE, FALSE, nullptr);
      SetConsoleCtrlHandler(nullptr, FALSE);
      SetConsoleCtrlHandler(interrupt, TRUE);
      write(next());
      return WaitForSingleObject(interrupted, 30000) == WAIT_OBJECT_0 ? 42 : 1;
    } else if (operation == L"interrupt") {
      const auto target = static_cast<DWORD>(std::wcstoul(next().c_str(), nullptr, 10));
      FreeConsole();
      if (!AttachConsole(target)) return 2;
      SetConsoleCtrlHandler(nullptr, TRUE);
      return GenerateConsoleCtrlEvent(CTRL_C_EVENT, 0) ? 0 : 3;
    } else if (operation == L"debugger") {
      std::printf("debugger %d\n", IsDebuggerPresent() ? 1 : 0);
    } else if (operation == L"throw") {
      const auto count = std::wcstoul(next().c_str(), nullptr, 10);
      unsigned long caught = 0;
      for (unsigned long iteration = 0; iteration < count; ++iteration) {
        try {
          throw Thrown{};
        } catch (const Thrown &) {
          ++caught;
        }
      }
      std::printf("caught %lu\n", caught);
    } else if (operation == L"spawn") {
      const auto count = std::wcstoul(next().c_str(), nullptr, 10);
      for (unsigned long iteration = 0; iteration < count; ++iteration)
        if (spawn(L"exit 0") != 0) return 1;
      std::printf("spawned %lu\n", count);
    } else if (operation == L"threads") {
      const auto count = std::wcstoul(next().c_str(), nullptr, 10);
      for (unsigned long iteration = 0; iteration < count; ++iteration)
        std::thread([] {}).join();
      std::printf("threads %lu\n", count);
    } else if (operation == L"filter") {
      SetUnhandledExceptionFilter(filtered);
      std::fflush(stdout);
      RaiseException(0xE0000001, 0, 0, nullptr);
    } else if (operation == L"badhandle") {
      const auto closed = CloseHandle(reinterpret_cast<HANDLE>(uintptr_t{0x12344}));
      std::printf("badhandle %d\n", closed ? 1 : 0);
    } else {
      return 64;
    }
    std::fflush(stdout);
  }
  return 0;
}
