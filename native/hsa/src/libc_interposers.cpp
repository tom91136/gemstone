#include <cerrno>
#include <cstdarg>
#include <cstddef>

#include <dlfcn.h>
#include <fcntl.h>
#include <unistd.h>

#include <host/darwin_libc.hpp>
#include <sys/stat.h>

namespace {

using OpenFunction = int (*)(const char *, int, ...);
using OpenAtFunction = int (*)(int, const char *, int, ...);

OpenFunction hostOpen() {
  static const auto function = reinterpret_cast<OpenFunction>(dlsym(RTLD_NEXT, "open"));
  return function;
}

OpenAtFunction hostOpenAt() {
  static const auto function = reinterpret_cast<OpenAtFunction>(dlsym(RTLD_NEXT, "openat"));
  return function;
}

mode_t creationMode(int flags, va_list &arguments) { // NOLINT(misc-const-correctness)
  if ((flags & O_CREAT) == 0) return 0;
  return static_cast<mode_t>(va_arg(arguments, int));
}

} // namespace

extern "C" {

int gemstone_impl_open(const char *path, int flags, ...) __asm__("_gemstone_impl_open");
int gemstone_impl_open(const char *path, int flags, ...) {
  va_list arguments;
  va_start(arguments, flags);
  const mode_t mode = creationMode(flags, arguments);
  va_end(arguments);
  const auto function = hostOpen();
  if (!function) {
    errno = ENOSYS;
    return -1;
  }
  return function(path, flags, mode);
}

int gemstone_impl_open64(const char *path, int flags, ...) __asm__("_gemstone_impl_open64");
int gemstone_impl_open64(const char *path, int flags, ...) {
  va_list arguments;
  va_start(arguments, flags);
  const mode_t mode = creationMode(flags, arguments);
  va_end(arguments);
  const auto function = hostOpen();
  if (!function) {
    errno = ENOSYS;
    return -1;
  }
  return function(path, flags, mode);
}

int gemstone_impl_openat(int directory, const char *path, int flags, ...) __asm__("_gemstone_impl_openat");
int gemstone_impl_openat(int directory, const char *path, int flags, ...) {
  va_list arguments;
  va_start(arguments, flags);
  const mode_t mode = creationMode(flags, arguments);
  va_end(arguments);
  const auto function = hostOpenAt();
  if (!function) {
    errno = ENOSYS;
    return -1;
  }
  return function(directory, path, flags, mode);
}

int gemstone_impl_openat64(int directory, const char *path, int flags, ...) __asm__("_gemstone_impl_openat64");
int gemstone_impl_openat64(int directory, const char *path, int flags, ...) {
  va_list arguments;
  va_start(arguments, flags);
  const mode_t mode = creationMode(flags, arguments);
  va_end(arguments);
  const auto function = hostOpenAt();
  if (!function) {
    errno = ENOSYS;
    return -1;
  }
  return function(directory, path, flags, mode);
}

int gemstone_impl_stat(const char *path, struct stat *status) __asm__("_gemstone_impl_stat");
int gemstone_impl_stat(const char *path, struct stat *status) { return ::stat(path, status); }

int gemstone_impl_stat64(const char *path, struct stat64 *status) __asm__("_gemstone_impl_stat64");
int gemstone_impl_stat64(const char *path, struct stat64 *status) { return ::stat(path, reinterpret_cast<struct stat *>(status)); }

int gemstone_impl_lstat(const char *path, struct stat *status) __asm__("_gemstone_impl_lstat");
int gemstone_impl_lstat(const char *path, struct stat *status) { return ::lstat(path, status); }

int gemstone_impl_lstat64(const char *path, struct stat64 *status) __asm__("_gemstone_impl_lstat64");
int gemstone_impl_lstat64(const char *path, struct stat64 *status) { return ::lstat(path, reinterpret_cast<struct stat *>(status)); }

int gemstone_impl_fstatat(int directory, const char *path, struct stat *status, int flags) __asm__("_gemstone_impl_fstatat");
int gemstone_impl_fstatat(int directory, const char *path, struct stat *status, int flags) {
  return ::fstatat(directory, path, status, flags);
}

int gemstone_impl_fstatat64(int directory, const char *path, struct stat64 *status, int flags) __asm__("_gemstone_impl_fstatat64");
int gemstone_impl_fstatat64(int directory, const char *path, struct stat64 *status, int flags) {
  return ::fstatat(directory, path, reinterpret_cast<struct stat *>(status), flags);
}

int gemstone_impl_access(const char *path, int mode) __asm__("_gemstone_impl_access");
int gemstone_impl_access(const char *path, int mode) { return ::access(path, mode); }

int gemstone_impl_faccessat(int directory, const char *path, int mode, int flags) __asm__("_gemstone_impl_faccessat");
int gemstone_impl_faccessat(int directory, const char *path, int mode, int flags) { return ::faccessat(directory, path, mode, flags); }

} // extern "C"
