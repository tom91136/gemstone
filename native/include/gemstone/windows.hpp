#pragma once

#ifdef _WIN32

  #ifndef WIN32_LEAN_AND_MEAN
    #define WIN32_LEAN_AND_MEAN
  #endif
  #ifndef NOMINMAX
    #define NOMINMAX
  #endif

// winsock2.h must precede windows.h, which clang-format would otherwise sort after it.
// clang-format off
#include <winsock2.h>
#include <windows.h>
#include <afunix.h>
#include <io.h>
#include <psapi.h>
#include <tlhelp32.h>
#include <ws2tcpip.h>
// clang-format on

#endif
