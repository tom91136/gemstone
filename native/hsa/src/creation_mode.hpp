#pragma once

#include <cstdarg>

#include <fcntl.h>

#include <sys/types.h>

namespace gemstone::hsa {

/** The mode argument of `open`, which the caller passes only when the flags can create a file. */
inline mode_t creationMode(int flags, va_list &arguments) { // NOLINT(misc-const-correctness)
  const bool creating = (flags & O_CREAT) != 0 || (flags & O_TMPFILE) == O_TMPFILE;
  return creating ? static_cast<mode_t>(va_arg(arguments, int)) : 0;
}

} // namespace gemstone::hsa
