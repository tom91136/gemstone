#pragma once

#include "gemstone/platform.hpp"

#include <sys/mman.h>

namespace gemstone::platform {

inline int nativeProtection(Protection protection) {
  switch (protection) {
    case Protection::None: return PROT_NONE;
    case Protection::Read: return PROT_READ;
    case Protection::Write: return PROT_WRITE;
    case Protection::ReadWrite: return PROT_READ | PROT_WRITE;
    case Protection::Execute: return PROT_EXEC;
  }
  return PROT_NONE;
}

} // namespace gemstone::platform
