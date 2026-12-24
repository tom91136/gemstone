#include <chrono>
#include <cstddef>
#include <filesystem>
#include <fstream>
#include <ios>
#include <iterator>
#include <string>
#include <thread>

#include <catch2/catch_test_macros.hpp>

#include <gemstone/windows.hpp>

namespace fs = std::filesystem;

namespace {

constexpr DWORD Refused = 86;

fs::path buildDirectory() {
  wchar_t self[MAX_PATH] = {};
  GetModuleFileNameW(nullptr, self, MAX_PATH);
  return fs::path(self).parent_path();
}

std::wstring quoted(const fs::path &path) { return L"\"" + path.wstring() + L"\""; }

fs::path shim() { return buildDirectory() / "launch" / "shim" / "gemstone_vendor.dll"; }
fs::path application() { return buildDirectory() / "launch" / "app"; }
std::wstring probe() { return quoted(application() / "gemstone_launch_probe.exe"); }

std::wstring launched(const std::wstring &command) {
  return quoted(buildDirectory() / "gemstone_launch.exe") + L" " + quoted(shim()) + L" -- " + command;
}

struct Result {
  DWORD status = 0;
  std::string output;
  std::string errors;
};

fs::path scratch(const std::string &name) {
  const auto directory = buildDirectory() / "launch" / "scratch" / name;
  fs::remove_all(directory);
  fs::create_directories(directory);
  return directory;
}

std::string content(const fs::path &file) {
  std::ifstream input(file, std::ios::binary);
  std::string text{std::istreambuf_iterator<char>(input), std::istreambuf_iterator<char>()};
  std::erase(text, '\r');
  return text;
}

HANDLE redirected(const fs::path &file, DWORD access, DWORD disposition) {
  SECURITY_ATTRIBUTES inherit{.nLength = sizeof(inherit), .lpSecurityDescriptor = nullptr, .bInheritHandle = TRUE};
  auto *const handle = CreateFileW(file.c_str(), access, FILE_SHARE_READ, &inherit, disposition, FILE_ATTRIBUTE_NORMAL, nullptr);
  REQUIRE((handle != INVALID_HANDLE_VALUE));
  return handle;
}

PROCESS_INFORMATION start(std::wstring command, const fs::path &directory, DWORD flags, const std::string &input) {
  std::ofstream(directory / "input", std::ios::binary) << input;
  STARTUPINFOW startup{};
  startup.cb = sizeof(startup);
  startup.dwFlags = STARTF_USESTDHANDLES;
  startup.hStdInput = redirected(directory / "input", GENERIC_READ, OPEN_EXISTING);
  startup.hStdOutput = redirected(directory / "output", GENERIC_WRITE, CREATE_ALWAYS);
  startup.hStdError = redirected(directory / "errors", GENERIC_WRITE, CREATE_ALWAYS);
  PROCESS_INFORMATION process{};
  const auto created =
      CreateProcessW(nullptr, command.data(), nullptr, nullptr, TRUE, flags, nullptr, directory.c_str(), &startup, &process);
  CloseHandle(startup.hStdInput);
  CloseHandle(startup.hStdOutput);
  CloseHandle(startup.hStdError);
  REQUIRE((created != 0));
  return process;
}

DWORD finish(const PROCESS_INFORMATION &process) {
  if (WaitForSingleObject(process.hProcess, 60000) != WAIT_OBJECT_0) {
    TerminateProcess(process.hProcess, 1);
    WaitForSingleObject(process.hProcess, 10000);
    FAIL("the process did not end");
  }
  DWORD status = 0;
  GetExitCodeProcess(process.hProcess, &status);
  CloseHandle(process.hThread);
  CloseHandle(process.hProcess);
  return status;
}

Result run(const std::wstring &command, const std::string &input = "") {
  const auto directory = scratch("run");
  const auto status = finish(start(command, directory, 0, input));
  return {.status = status, .output = content(directory / "output"), .errors = content(directory / "errors")};
}

bool contains(const std::string &text, const std::string &part) { return text.contains(part); }

size_t occurrences(const std::string &text, const std::string &part) {
  size_t count = 0;
  for (auto at = text.find(part); at != std::string::npos; at = text.find(part, at + part.size()))
    ++count;
  return count;
}

DWORD written(const fs::path &file) {
  for (int attempt = 0; attempt < 600 && !fs::exists(file); ++attempt)
    std::this_thread::sleep_for(std::chrono::milliseconds(50));
  DWORD identifier = 0;
  std::ifstream(file) >> identifier;
  return identifier;
}

} // namespace

TEST_CASE("without the launcher the program takes its own copy", "[launch]") {
  const auto result = run(probe() + L" import");
  CHECK((result.status == 0));
  CHECK((contains(result.output, "import application")));
}

TEST_CASE("the launcher's library answers every load by name", "[launch]") {
  const auto result = run(launched(probe()
                                   + L" import load 0 gemstone_vendor.dll load 800 gemstone_vendor.dll loada 800 gemstone_vendor"
                                     L" load 1000 GEMSTONE_VENDOR.DLL"));
  INFO(result.output << result.errors);
  CHECK((result.status == 0));
  CHECK((contains(result.output, "import gemstone")));
  CHECK((contains(result.output, "load 0 gemstone ")));
  CHECK((occurrences(result.output, "load 2048 gemstone ") == 1));
  CHECK((occurrences(result.output, "loada 2048 gemstone ") == 1));
  CHECK((contains(result.output, "load 4096 gemstone ")));
}

TEST_CASE("a delay-loaded import takes the launcher's library", "[launch]") {
  const auto result = run(launched(quoted(application() / "gemstone_launch_delayed.exe") + L" import"));
  INFO(result.output << result.errors);
  CHECK((result.status == 0));
  CHECK((contains(result.output, "import gemstone")));
}

TEST_CASE("the launcher's library wins over the program's own copy every time", "[launch]") {
  for (int attempt = 0; attempt < 50; ++attempt) {
    const auto result = run(launched(probe() + L" import"));
    REQUIRE((contains(result.output, "import gemstone")));
  }
}

TEST_CASE("children, grandchildren, and batch files get the libraries", "[launch]") {
  const auto child = run(launched(probe() + L" child child import"));
  INFO(child.output << child.errors);
  CHECK((child.status == 0));
  CHECK((contains(child.output, "import gemstone")));

  const auto directory = scratch("batch files");
  const auto script = directory / "run.bat";
  std::ofstream(script) << "@echo off\r\n\"" << (application() / "gemstone_launch_probe.exe").string() << "\" import\r\nexit /b 5\r\n";
  for (const auto &command : {L"cmd /c " + quoted(script), quoted(script)}) {
    const auto result = run(launched(command));
    INFO(result.output << result.errors);
    CHECK((result.status == 5));
    CHECK((contains(result.output, "import gemstone")));
  }
}

TEST_CASE("a load of another copy ends the run and names the file", "[launch]") {
  const auto other = application() / "gemstone_vendor.dll";
  for (const auto &prefix : {std::wstring(), std::wstring(L"child ")}) {
    const auto result = run(launched(probe() + L" " + prefix + L"load 0 " + quoted(other) + L" exit 0"));
    INFO(result.output << result.errors);
    CHECK((result.status == Refused));
    CHECK((contains(result.errors, "gemstone: ")));
    CHECK((contains(result.errors, other.string())));
    CHECK((contains(result.errors, "gemstone_launch_probe.exe")));
    CHECK((!contains(result.output, "load 0 ")));
  }
}

TEST_CASE("the command line, environment, directory, handles, and status pass through", "[launch]") {
  const auto arguments = std::wstring(LR"(  raw  "two  words" "say \"hi\"" "" a^b %PATH% tail\ )");
  const auto raw = run(launched(probe() + arguments));
  CHECK((raw.status == 0));
  CHECK((contains(raw.output, "raw " + (application() / "gemstone_launch_probe.exe").string().insert(0, "\"") + "\"")));
  CHECK((contains(raw.output, R"(  raw  "two  words" "say \"hi\"" "" a^b %PATH% tail\ )")));

  SetEnvironmentVariableW(L"GEMSTONE_PROBE", L"carried over");
  const auto directory = scratch("working directory");
  const auto status = finish(start(launched(probe() + L" echo one"), directory, 0, "typed input"));
  SetEnvironmentVariableW(L"GEMSTONE_PROBE", nullptr);
  const auto output = content(directory / "output");
  INFO(output);
  CHECK((status == 0));
  CHECK((contains(output, "environment carried over")));
  CHECK((contains(output, "directory " + directory.string())));
  CHECK((contains(output, "input typed input")));
  CHECK((contains(content(directory / "errors"), "error stream")));

  CHECK((run(launched(probe() + L" exit 7")).status == 7));
  CHECK((run(launched(probe() + L" exit 0xC0000005")).status == 0xC0000005));
  CHECK((run(launched(probe() + L" child exit 9")).status == 9));
}

TEST_CASE("a program that cannot be treated is an error and does not run", "[launch]") {
  const std::wstring narrow = LR"(C:\Windows\SysWOW64\cmd.exe /c echo ran)";
  for (const auto &command : {narrow, L"cmd /c " + narrow}) {
    const auto result = run(launched(command));
    INFO(result.output << result.errors);
    CHECK((result.status == Refused));
    CHECK((contains(result.errors, "is not a 64-bit x86 program")));
    CHECK((!contains(result.output, "ran")));
  }
  const auto missing = run(launched(L"gemstone-no-such-program"));
  CHECK((missing.status == Refused));
  CHECK((contains(missing.errors, "cannot start")));

  const auto unfound = run(quoted(buildDirectory() / "gemstone_launch.exe") + LR"( C:\no\such\library.dll -- )" + probe() + L" import");
  CHECK((unfound.status == Refused));
  CHECK((contains(unfound.errors, R"(C:\no\such\library.dll)")));
  CHECK((!contains(unfound.output, "import")));
}

TEST_CASE("every process is gone when the launcher reports the status", "[launch]") {
  const auto other = application() / "gemstone_vendor.dll";
  const auto running = [](const fs::path &file) {
    const auto identifier = written(file);
    REQUIRE((identifier != 0));
    auto *const process = OpenProcess(SYNCHRONIZE, FALSE, identifier);
    if (!process) return false;
    const auto state = WaitForSingleObject(process, 0);
    CloseHandle(process);
    return state != WAIT_OBJECT_0;
  };
  for (int attempt = 0; attempt < 20; ++attempt) {
    const auto directory = scratch("gone");
    const auto record = quoted(directory / "pid");
    CHECK((run(launched(probe() + L" pid " + record + L" exit 3")).status == 3));
    CHECK((!running(directory / "pid")));
    fs::remove(directory / "pid");
    CHECK((run(launched(probe() + L" leave " + record + L" exit 4")).status == 4));
    CHECK((!running(directory / "pid")));
    fs::remove(directory / "pid");
    CHECK((run(launched(probe() + L" pid " + record + L" load 0 " + quoted(other))).status == Refused));
    CHECK((!running(directory / "pid")));
  }
}

TEST_CASE("ending the launcher ends the program and its children", "[launch]") {
  for (const auto &prefix : {std::wstring(), std::wstring(L"child ")}) {
    const auto directory = scratch("ended");
    const auto launcher = start(launched(probe() + L" " + prefix + L"wait " + quoted(directory / "pid")), directory, 0, "");
    const auto identifier = written(directory / "pid");
    REQUIRE((identifier != 0));
    auto *const program = OpenProcess(SYNCHRONIZE | PROCESS_TERMINATE, FALSE, identifier);
    REQUIRE((program != nullptr));
    TerminateProcess(launcher.hProcess, 1);
    finish(launcher);
    const auto ended = WaitForSingleObject(program, 10000);
    if (ended != WAIT_OBJECT_0) TerminateProcess(program, 1);
    CloseHandle(program);
    CHECK((ended == WAIT_OBJECT_0));
  }
}

TEST_CASE("ending the process that started the launcher ends the program and its children", "[launch]") {
  for (const auto &prefix : {std::wstring(), std::wstring(L"child ")}) {
    const auto directory = scratch("starter ended");
    const auto command = launched(probe() + L" " + prefix + L"wait " + quoted(directory / "pid"));
    const auto starter = start(L"cmd /s /c \"" + command + L"\"", directory, 0, "");
    const auto identifier = written(directory / "pid");
    REQUIRE((identifier != 0));
    auto *const program = OpenProcess(SYNCHRONIZE | PROCESS_TERMINATE, FALSE, identifier);
    REQUIRE((program != nullptr));
    TerminateProcess(starter.hProcess, 1);
    finish(starter);
    const auto ended = WaitForSingleObject(program, 10000);
    if (ended != WAIT_OBJECT_0) TerminateProcess(program, 1);
    CloseHandle(program);
    CHECK((ended == WAIT_OBJECT_0));
  }
}

TEST_CASE("a program that redirects loads to its own folder is refused its own copy", "[launch]") {
  const auto directory = scratch("redirected");
  const auto program = directory / "redirected.exe";
  fs::copy_file(application() / "gemstone_launch_probe.exe", program);
  fs::copy_file(application() / "gemstone_vendor.dll", directory / "gemstone_vendor.dll");
  std::ofstream(directory / "redirected.exe.local").close();
  const auto result = run(launched(quoted(program) + L" import"));
  INFO(result.output << result.errors);
  CHECK((result.status == Refused));
  CHECK((contains(result.errors, (directory / "gemstone_vendor.dll").string())));
  CHECK((!contains(result.output, "import")));
}

TEST_CASE("Ctrl-C reaches the program, and its status is reported", "[launch]") {
  const auto directory = scratch("interrupted");
  const auto launcher = start(launched(probe() + L" interrupted " + quoted(directory / "ready")), directory, CREATE_NEW_CONSOLE, "");
  REQUIRE((written(directory / "ready") != 0));
  CHECK((run(probe() + L" interrupt " + std::to_wstring(launcher.dwProcessId)).status == 0));
  CHECK((finish(launcher) == 42));
}
