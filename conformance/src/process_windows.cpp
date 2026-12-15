#include "conformance/platform.hpp"

#ifndef NOMINMAX
  #define NOMINMAX
#endif
#include <algorithm>
#include <csignal>
#include <cstring>
#include <cwchar>
#include <memory>
#include <string>
#include <string_view>
#include <vector>

#include <windows.h>

namespace conformance::process {
namespace {

std::wstring wide(std::string_view text) {
  if (text.empty()) return {};
  const auto size = MultiByteToWideChar(CP_ACP, 0, text.data(), static_cast<int>(text.size()), nullptr, 0);
  std::wstring result(static_cast<size_t>(size), L'\0');
  MultiByteToWideChar(CP_ACP, 0, text.data(), static_cast<int>(text.size()), result.data(), size);
  return result;
}

std::string errorText(DWORD code) {
  char buffer[512] = {};
  const auto size = FormatMessageA(FORMAT_MESSAGE_FROM_SYSTEM | FORMAT_MESSAGE_IGNORE_INSERTS, nullptr, code, 0, buffer,
                                   static_cast<DWORD>(sizeof(buffer)), nullptr);
  std::string text(buffer, size);
  while (!text.empty() && (text.back() == '\n' || text.back() == '\r' || text.back() == ' '))
    text.pop_back();
  return text.empty() ? "error " + std::to_string(code) : text;
}

std::string commandLine(const std::vector<std::string> &arguments) {
  std::string result;
  for (const auto &argument : arguments) {
    if (!result.empty()) result.push_back(' ');
    const bool plain = !argument.empty() && argument.find_first_of(" \t\"") == std::string::npos;
    if (plain) {
      result += argument;
      continue;
    }
    result.push_back('"');
    size_t backslashes = 0;
    for (const char character : argument) {
      if (character == '\\') {
        ++backslashes;
      } else if (character == '"') {
        result.append(backslashes * 2 + 1, '\\');
        result.push_back('"');
        backslashes = 0;
      } else {
        result.append(backslashes, '\\');
        result.push_back(character);
        backslashes = 0;
      }
    }
    result.append(backslashes * 2, '\\');
    result.push_back('"');
  }
  return result;
}

std::vector<wchar_t> environmentBlock(const std::map<std::string, std::string> &environment) {
  std::vector<std::wstring> entries;
  entries.reserve(environment.size() + 1);
  for (const auto &[key, value] : environment)
    entries.push_back(wide(key + "=" + value));
  if (!environment.contains("SystemRoot")) {
    wchar_t root[MAX_PATH] = {};
    if (GetEnvironmentVariableW(L"SystemRoot", root, MAX_PATH) > 0) entries.push_back(std::wstring(L"SystemRoot=") + root);
  }
  std::sort(entries.begin(), entries.end(),
            [](const std::wstring &left, const std::wstring &right) { return _wcsicmp(left.c_str(), right.c_str()) < 0; });
  std::vector<wchar_t> block;
  for (const auto &entry : entries) {
    block.insert(block.end(), entry.begin(), entry.end());
    block.push_back(L'\0');
  }
  block.push_back(L'\0');
  return block;
}

ExitStatus decode(DWORD code) {
  if (code >= 0x80000000u) {
    int32_t signal = 6;
    switch (code) {
      case EXCEPTION_ACCESS_VIOLATION:
      case EXCEPTION_IN_PAGE_ERROR:
      case EXCEPTION_STACK_OVERFLOW: signal = 11; break;
      case EXCEPTION_ILLEGAL_INSTRUCTION:
      case EXCEPTION_PRIV_INSTRUCTION: signal = 4; break;
      case EXCEPTION_INT_DIVIDE_BY_ZERO:
      case EXCEPTION_INT_OVERFLOW:
      case EXCEPTION_FLT_DIVIDE_BY_ZERO:
      case EXCEPTION_FLT_OVERFLOW:
      case EXCEPTION_FLT_INVALID_OPERATION: signal = 8; break;
      case EXCEPTION_DATATYPE_MISALIGNMENT: signal = 7; break;
      case 0xC000013Au: signal = 2; break;
      default: break;
    }
    return ExitStatus{.status = 128 + signal};
  }
  return ExitStatus{.status = static_cast<int32_t>(code)};
}

void (*forwardHandler)(int32_t) = nullptr;

void forwardSignal(int signal) {
  if (forwardHandler) forwardHandler(signal == SIGBREAK ? 15 : signal);
}

} // namespace

struct Child::State {
  HANDLE process = nullptr;
  HANDLE job = nullptr;
  HANDLE streams[2] = {nullptr, nullptr};
  DWORD id = 0;
  std::optional<ExitStatus> exit;
};

Child::~Child() {
  if (!state) return;
  if (state->job) {
    TerminateJobObject(state->job, 137);
    if (state->process) {
      if (WaitForSingleObject(state->process, 5000) == WAIT_TIMEOUT) {
        TerminateProcess(state->process, 137);
        WaitForSingleObject(state->process, 5000);
      }
    }
  }
  for (HANDLE &stream : state->streams)
    if (stream) {
      CloseHandle(stream);
      stream = nullptr;
    }
  if (state->process) CloseHandle(state->process);
  if (state->job) CloseHandle(state->job);
}

Child::Child(Child &&other) noexcept = default;
Child &Child::operator=(Child &&other) noexcept = default;

Child Child::spawn(const std::vector<std::string> &command, const std::filesystem::path &directory,
                   const std::map<std::string, std::string> &environment, uint64_t memoryLimitBytes, bool traceable, std::string &error) {
  (void)traceable;
  Child child;
  if (command.empty()) {
    error = "empty command";
    return child;
  }
  child.state = std::make_unique<State>();
  auto &state = *child.state;

  SECURITY_ATTRIBUTES inheritable{sizeof(SECURITY_ATTRIBUTES), nullptr, TRUE};
  HANDLE outputRead = nullptr, outputWrite = nullptr, errorRead = nullptr, errorWrite = nullptr;
  const auto closeHandles = [&] {
    for (HANDLE *handle : {&outputRead, &outputWrite, &errorRead, &errorWrite})
      if (*handle) {
        CloseHandle(*handle);
        *handle = nullptr;
      }
  };
  if (!CreatePipe(&outputRead, &outputWrite, &inheritable, 0) || !CreatePipe(&errorRead, &errorWrite, &inheritable, 0)) {
    error = errorText(GetLastError());
    closeHandles();
    return Child{};
  }
  SetHandleInformation(outputRead, HANDLE_FLAG_INHERIT, 0);
  SetHandleInformation(errorRead, HANDLE_FLAG_INHERIT, 0);
  HANDLE input = CreateFileW(L"NUL", GENERIC_READ, FILE_SHARE_READ | FILE_SHARE_WRITE, &inheritable, OPEN_EXISTING, 0, nullptr);
  if (input == INVALID_HANDLE_VALUE) {
    error = errorText(GetLastError());
    closeHandles();
    return Child{};
  }

  HANDLE job = CreateJobObjectW(nullptr, nullptr);
  if (!job) {
    error = errorText(GetLastError());
    CloseHandle(input);
    closeHandles();
    return Child{};
  }
  JOBOBJECT_EXTENDED_LIMIT_INFORMATION limits{};
  limits.BasicLimitInformation.LimitFlags = JOB_OBJECT_LIMIT_KILL_ON_JOB_CLOSE;
  if (memoryLimitBytes != 0) {
    limits.BasicLimitInformation.LimitFlags |= JOB_OBJECT_LIMIT_PROCESS_MEMORY;
    limits.ProcessMemoryLimit = static_cast<SIZE_T>(memoryLimitBytes);
  }
  if (!SetInformationJobObject(job, JobObjectExtendedLimitInformation, &limits, sizeof(limits))) {
    error = errorText(GetLastError());
    CloseHandle(job);
    CloseHandle(input);
    closeHandles();
    return Child{};
  }

  HANDLE inheritedList[3] = {input, outputWrite, errorWrite};
  SIZE_T attributeSize = 0;
  InitializeProcThreadAttributeList(nullptr, 1, 0, &attributeSize);
  std::unique_ptr<char[]> attributeStorage(new char[attributeSize]);
  auto *attributes = reinterpret_cast<LPPROC_THREAD_ATTRIBUTE_LIST>(attributeStorage.get());
  bool attributesReady = InitializeProcThreadAttributeList(attributes, 1, 0, &attributeSize)
                         && UpdateProcThreadAttribute(attributes, 0, PROC_THREAD_ATTRIBUTE_HANDLE_LIST, inheritedList,
                                                      sizeof(inheritedList), nullptr, nullptr);

  STARTUPINFOEXW startup{};
  startup.StartupInfo.cb = sizeof(startup);
  startup.StartupInfo.dwFlags = STARTF_USESTDHANDLES;
  startup.StartupInfo.hStdInput = input;
  startup.StartupInfo.hStdOutput = outputWrite;
  startup.StartupInfo.hStdError = errorWrite;
  if (attributesReady) {
    startup.lpAttributeList = attributes;
    startup.StartupInfo.cb = sizeof(startup);
  }

  auto line = wide(commandLine(command));
  auto block = environmentBlock(environment);
  auto working = directory.wstring();
  PROCESS_INFORMATION process{};
  const DWORD flags =
      CREATE_SUSPENDED | CREATE_NEW_PROCESS_GROUP | CREATE_UNICODE_ENVIRONMENT | (attributesReady ? EXTENDED_STARTUPINFO_PRESENT : 0);
  const BOOL started = CreateProcessW(nullptr, line.data(), nullptr, nullptr, TRUE, flags, block.data(),
                                      working.empty() ? nullptr : working.c_str(), &startup.StartupInfo, &process);
  const DWORD created = started ? 0 : GetLastError();
  if (attributesReady) DeleteProcThreadAttributeList(attributes);
  CloseHandle(input);
  CloseHandle(outputWrite);
  CloseHandle(errorWrite);
  if (!started) {
    error = errorText(created);
    CloseHandle(outputRead);
    CloseHandle(errorRead);
    CloseHandle(job);
    state.exit = ExitStatus{.status = 127};
    return child;
  }
  if (!AssignProcessToJobObject(job, process.hProcess)) {
    error = errorText(GetLastError());
    TerminateProcess(process.hProcess, 1);
    WaitForSingleObject(process.hProcess, INFINITE);
    CloseHandle(process.hThread);
    CloseHandle(process.hProcess);
    CloseHandle(outputRead);
    CloseHandle(errorRead);
    CloseHandle(job);
    return Child{};
  }
  ResumeThread(process.hThread);
  CloseHandle(process.hThread);
  state.process = process.hProcess;
  state.job = job;
  state.id = process.dwProcessId;
  state.streams[0] = outputRead;
  state.streams[1] = errorRead;
  return child;
}

bool Child::valid() const { return state != nullptr; }

int32_t Child::id() const { return state ? static_cast<int32_t>(state->id) : 0; }

Child::Ready Child::wait(int timeoutMillis) {
  Ready ready;
  if (!state) return ready;
  HANDLE handles[2];
  int indices[2];
  int count = 0;
  for (int stream = 0; stream < 2; ++stream) {
    if (!state->streams[stream]) {
      (stream == 0 ? ready.output : ready.error) = true;
      continue;
    }
    handles[count] = state->streams[stream];
    indices[count] = stream;
    ++count;
  }
  if (count == 0) return ready;
  const auto result =
      WaitForMultipleObjects(static_cast<DWORD>(count), handles, FALSE, timeoutMillis < 0 ? INFINITE : static_cast<DWORD>(timeoutMillis));
  if (result == WAIT_FAILED) {
    ready.failed = true;
    return ready;
  }
  if (result == WAIT_TIMEOUT) return ready;
  const auto slot = result - WAIT_OBJECT_0;
  if (slot >= static_cast<DWORD>(count)) {
    ready.failed = true;
    return ready;
  }
  (indices[slot] == 0 ? ready.output : ready.error) = true;
  return ready;
}

ptrdiff_t Child::read(Stream stream, void *data, size_t size) {
  if (!state) return 0;
  const HANDLE handle = state->streams[static_cast<int>(stream)];
  if (!handle) return 0;
  DWORD available = 0;
  if (!PeekNamedPipe(handle, nullptr, 0, nullptr, &available, nullptr)) {
    const auto code = GetLastError();
    if (code == ERROR_BROKEN_PIPE || code == ERROR_PIPE_NOT_CONNECTED) return 0;
    return -1;
  }
  if (available == 0) return -1;
  DWORD count = 0;
  if (!ReadFile(handle, data, static_cast<DWORD>(std::min<size_t>(size, available)), &count, nullptr)) return 0;
  return static_cast<ptrdiff_t>(count);
}

void Child::closeStream(Stream stream) {
  if (!state) return;
  HANDLE &handle = state->streams[static_cast<int>(stream)];
  if (handle) {
    CloseHandle(handle);
    handle = nullptr;
  }
}

std::optional<ExitStatus> Child::pollExit() {
  if (!state) return std::nullopt;
  if (state->exit) return state->exit;
  if (!state->process) return std::nullopt;
  if (WaitForSingleObject(state->process, 0) != WAIT_OBJECT_0) return std::nullopt;
  DWORD code = 0;
  if (!GetExitCodeProcess(state->process, &code)) return std::nullopt;
  state->exit = decode(code);
  return state->exit;
}

void Child::terminate() {
  if (!state || !state->job) return;
  GenerateConsoleCtrlEvent(CTRL_BREAK_EVENT, state->id);
}

void Child::kill() {
  if (!state || !state->job) return;
  TerminateJobObject(state->job, 137);
}

bool processAlive(int32_t id) {
  if (id <= 0) return false;
  const HANDLE handle = OpenProcess(SYNCHRONIZE | PROCESS_QUERY_LIMITED_INFORMATION, FALSE, static_cast<DWORD>(id));
  if (!handle) return false;
  DWORD code = 0;
  const bool alive = GetExitCodeProcess(handle, &code) && code == STILL_ACTIVE;
  CloseHandle(handle);
  return alive;
}

struct InterruptionScope::State {
  void (*interrupt)(int) = SIG_DFL;
  void (*term)(int) = SIG_DFL;
  void (*brk)(int) = SIG_DFL;
  void (*previous)(int32_t) = nullptr;
};

InterruptionScope::InterruptionScope(void (*forward)(int32_t)) : state(std::make_unique<State>()) {
  state->previous = forwardHandler;
  forwardHandler = forward;
  state->interrupt = std::signal(SIGINT, forwardSignal);
  state->term = std::signal(SIGTERM, forwardSignal);
  state->brk = std::signal(SIGBREAK, forwardSignal);
}

InterruptionScope::~InterruptionScope() {
  if (!state) return;
  if (state->brk != SIG_ERR) std::signal(SIGBREAK, state->brk);
  if (state->term != SIG_ERR) std::signal(SIGTERM, state->term);
  if (state->interrupt != SIG_ERR) std::signal(SIGINT, state->interrupt);
  forwardHandler = state->previous;
}

} // namespace conformance::process
