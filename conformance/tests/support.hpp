#pragma once

#include <chrono>
#include <cstdlib>
#include <filesystem>
#include <string>
#include <string_view>

#include <fmt/format.h>

#ifndef _WIN32
  #include <unistd.h>
#endif

namespace conformance_test {

// A directory under the system temporary directory, removed with everything in it when it goes.
struct TemporaryDirectory {
  std::filesystem::path path;

  explicit TemporaryDirectory(std::string_view prefix = "conformance-test")
      : path(std::filesystem::temp_directory_path()
             / fmt::format("{}-{}", prefix, std::chrono::steady_clock::now().time_since_epoch().count())) {
    std::filesystem::create_directories(path);
    path = std::filesystem::canonical(path);
  }
  TemporaryDirectory(const TemporaryDirectory &) = delete;
  TemporaryDirectory &operator=(const TemporaryDirectory &) = delete;
  ~TemporaryDirectory() {
    std::error_code error;
    std::filesystem::remove_all(path, error);
  }
};

inline bool executableOnPath(const char *name) {
#ifdef _WIN32
  (void)name;
  return false;
#else
  const char *value = std::getenv("PATH");
  if (!value) return false;
  const std::string_view path(value);
  for (size_t begin = 0; begin <= path.size();) {
    const auto end = path.find(':', begin);
    const auto directory = std::string(path.substr(begin, end == std::string_view::npos ? path.size() - begin : end - begin));
    if (::access((directory + "/" + name).c_str(), X_OK) == 0) return true;
    if (end == std::string_view::npos) break;
    begin = end + 1;
  }
  return false;
#endif
}

} // namespace conformance_test
