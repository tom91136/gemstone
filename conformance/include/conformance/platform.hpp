#pragma once

#include <unistd.h>

#ifdef __APPLE__
  #include <crt_externs.h>
#endif

namespace conformance {
inline void setEnvironment(char **environment) {
#ifdef __APPLE__
  *_NSGetEnviron() = environment;
#else
  environ = environment;
#endif
}
} // namespace conformance
