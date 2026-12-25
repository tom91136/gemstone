#include <charconv>
#include <cstddef>
#include <cstdint>
#include <cstdlib>
#include <fstream>
#include <ios>
#include <iterator>
#include <string>
#include <string_view>
#include <system_error>
#include <utility>
#include <vector>

namespace {

struct Link {
  int arch = 0;
  bool emptyModule = false;
  std::vector<std::string> inputs;
  std::string log;
};

constexpr int Success = 0;
constexpr int PtxCompile = 4;
constexpr int Internal = 6;
constexpr int IncorrectInputType = 12;
constexpr int UnsupportedArch = 17;
constexpr int InputPtx = 2;

std::string cubinBytes() {
  const char *path = std::getenv("FAKE_NVJITLINK_CUBIN");
  std::ifstream file(path ? path : "", std::ios::binary);
  return {std::istreambuf_iterator<char>(file), std::istreambuf_iterator<char>()};
}

int numberAfter(std::string_view text, std::string_view prefix) {
  int number = 0;
  if (const auto at = text.find(prefix); at != std::string_view::npos)
    std::from_chars(text.data() + at + prefix.size(), text.data() + text.size(), number);
  return number;
}

bool knownArch(int arch) {
  const char *newest = std::getenv("FAKE_NVJITLINK_NEWEST");
  return newest ? arch > 0 && arch <= std::stoi(newest) : arch == 89;
}

} // namespace

extern "C" {

int nvJitLinkCreate(Link **handle, uint32_t count, const char **options) {
  const int arch = count == 1 ? numberAfter(options[0], "-arch=sm_") : 0;
  if (!knownArch(arch)) return UnsupportedArch;
  *handle = new Link;
  (*handle)->arch = arch;
  return Success;
}

int nvJitLinkDestroy(Link **handle) {
  delete *handle;
  *handle = nullptr;
  return Success;
}

int nvJitLinkAddData(Link *handle, int type, const void *data, size_t, const char *) {
  if (type != InputPtx) return IncorrectInputType;
  std::string text(static_cast<const char *>(data));
  if (text.contains(".version 99")) {
    handle->log = "ptxas fatal   : Unsupported .version 99.0; current version is '9.3'\n";
    return PtxCompile;
  }
  if (const auto at = text.find(".version"); at != std::string::npos) {
    const auto digits = text.find_first_not_of(" \t", at + std::string_view(".version").size());
    const char *const end = text.data() + text.size();
    int major = 0;
    int minor = 0;
    const auto [dot, majorError] = std::from_chars(text.data() + digits, end, major);
    const bool parsed = majorError == std::errc{} && dot != end && *dot == '.' && std::from_chars(dot + 1, end, minor).ec == std::errc{};
    if (parsed && (major < 3 || (major == 3 && minor < 1))) {
      handle->log = "ptxas fatal   : 'Compile only(-c)' requires PTX ISA .version 3.1 or later\n";
      return PtxCompile;
    }
  }
  if (numberAfter(text, ".target sm_") > handle->arch) {
    handle->log = "ptxas fatal   : SM version specified by .target is higher than default SM version assumed\n";
    return PtxCompile;
  }
  if (!text.contains("{")) {
    handle->emptyModule = true;
    return Success;
  }
  if (!text.contains(".entry")) {
    handle->log = "ptxas fatal   : Parsing error\n";
    return PtxCompile;
  }
  handle->inputs.push_back(std::move(text));
  return Success;
}

int nvJitLinkComplete(Link *handle) {
  if (handle->emptyModule && handle->inputs.empty()) return Success;
  const char *expected = std::getenv("FAKE_NVJITLINK_INPUTS");
  return expected && handle->inputs.size() == std::stoul(expected) ? Success : Internal;
}

int nvJitLinkGetLinkedCubinSize(Link *, size_t *size) {
  *size = cubinBytes().size();
  return Success;
}

int nvJitLinkGetLinkedCubin(Link *, void *cubin) {
  const auto bytes = cubinBytes();
  bytes.copy(static_cast<char *>(cubin), bytes.size());
  return Success;
}

int nvJitLinkGetErrorLogSize(Link *handle, size_t *size) {
  *size = handle->log.empty() ? 0 : handle->log.size() + 1;
  return Success;
}

int nvJitLinkGetErrorLog(Link *handle, char *log) {
  handle->log.copy(log, handle->log.size());
  log[handle->log.size()] = '\0';
  return Success;
}
}
