#pragma once

#include <cstdio>
#include <cstdlib>
#include <filesystem>
#include <string>
#include <string_view>
#include <system_error>
#include <utility>
#include <vector>

#include <gemstone/platform.hpp>

namespace gemstone {

/** Creates or truncates `path` and writes all of `bytes`. */
inline bool writeFile(const std::string &path, const void *bytes, size_t size) { return platform::writeFile(path, bytes, size); }

/** Owns a unique temporary directory and removes it on destruction. */
class TemporaryDirectory {
public:
  explicit TemporaryDirectory(std::string_view name) : path(platform::createTemporaryDirectory(name)) {}

  ~TemporaryDirectory() {
    std::error_code error;
    std::filesystem::remove_all(path, error);
  }

  TemporaryDirectory(const TemporaryDirectory &) = delete;
  TemporaryDirectory &operator=(const TemporaryDirectory &) = delete;

  [[nodiscard]] explicit operator bool() const noexcept { return !path.empty(); }
  [[nodiscard]] std::string file(const std::string &name) const { return (path / name).string(); }

private:
  std::filesystem::path path;
};

using platform::ProcessResult;

/** Runs `arguments[0]` with `arguments[1..]`, capturing combined stdout and stderr. A status of 127 means the program
 * could not be executed.
 */
inline ProcessResult runProcess(std::vector<std::string> arguments) { return platform::runProcess(std::move(arguments)); }

} // namespace gemstone
