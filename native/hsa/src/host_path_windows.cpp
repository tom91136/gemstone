#include <filesystem>
#include <optional>
#include <string>
#include <string_view>

#if defined(_WIN32)
  #include <io.h>
  #include <windows.h>
#endif

#include <gemstone/hsa/host_path.hpp>

namespace gemstone::hsa {

std::optional<std::string> hostFilePath(int file) {
#if defined(_WIN32)
  const auto handle = reinterpret_cast<HANDLE>(_get_osfhandle(file));
  if (handle == INVALID_HANDLE_VALUE) return std::nullopt;
  std::wstring path(MAX_PATH, L'\0');
  for (;;) {
    const DWORD length = GetFinalPathNameByHandleW(handle, path.data(), static_cast<DWORD>(path.size()), FILE_NAME_NORMALIZED);
    if (length == 0) return std::nullopt;
    if (length < path.size()) {
      path.resize(length);
      break;
    }
    path.resize(static_cast<size_t>(length) + 1);
  }
  if (std::wstring_view(path).starts_with(L"\\\\?\\UNC\\")) path = L"\\\\" + path.substr(8);
  else if (std::wstring_view(path).starts_with(L"\\\\?\\")) path.erase(0, 4);
  const std::u8string utf8 = std::filesystem::path(path).u8string();
  return std::string(utf8.begin(), utf8.end());
#else
  (void)file;
  return std::nullopt;
#endif
}

} // namespace gemstone::hsa
