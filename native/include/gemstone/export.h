#pragma once

#if defined(__GNUC__) || defined(__clang__)
  #define GEMSTONE_PUBLIC_API __attribute__((visibility("default")))
  #define GEMSTONE_INTERNAL_API __attribute__((visibility("hidden")))
#else
  #define GEMSTONE_PUBLIC_API
  #define GEMSTONE_INTERNAL_API
#endif

#if defined(__APPLE__)
  #define GEMSTONE_ASM_LABEL(name) "_" name
#else
  #define GEMSTONE_ASM_LABEL(name) name
#endif
