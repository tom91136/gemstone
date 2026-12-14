# Optional cross build of the native tree for Windows x86_64 with llvm-mingw.
# Set GEMSTONE_LLVM_MINGW_ROOT to an unpacked llvm-mingw release (pinned in plans/platform-support.md).

set(CMAKE_SYSTEM_NAME Windows)
set(CMAKE_SYSTEM_PROCESSOR x86_64)

if(NOT GEMSTONE_LLVM_MINGW_ROOT)
  if(DEFINED ENV{GEMSTONE_LLVM_MINGW_ROOT})
    set(GEMSTONE_LLVM_MINGW_ROOT "$ENV{GEMSTONE_LLVM_MINGW_ROOT}")
  else()
    message(FATAL_ERROR "set GEMSTONE_LLVM_MINGW_ROOT to an unpacked llvm-mingw release")
  endif()
endif()

set(CMAKE_C_COMPILER "${GEMSTONE_LLVM_MINGW_ROOT}/bin/x86_64-w64-mingw32-clang")
set(CMAKE_CXX_COMPILER "${GEMSTONE_LLVM_MINGW_ROOT}/bin/x86_64-w64-mingw32-clang++")
set(CMAKE_RC_COMPILER "${GEMSTONE_LLVM_MINGW_ROOT}/bin/x86_64-w64-mingw32-windres")
set(CMAKE_AR "${GEMSTONE_LLVM_MINGW_ROOT}/bin/llvm-ar")
set(CMAKE_RANLIB "${GEMSTONE_LLVM_MINGW_ROOT}/bin/llvm-ranlib")

set(CMAKE_FIND_ROOT_PATH "${GEMSTONE_LLVM_MINGW_ROOT}/x86_64-w64-mingw32")
set(CMAKE_FIND_ROOT_PATH_MODE_PROGRAM NEVER)
set(CMAKE_FIND_ROOT_PATH_MODE_LIBRARY ONLY)
set(CMAKE_FIND_ROOT_PATH_MODE_INCLUDE ONLY)
set(CMAKE_FIND_ROOT_PATH_MODE_PACKAGE ONLY)

set(CMAKE_CXX_FLAGS_INIT "-static")
set(CMAKE_C_FLAGS_INIT "-static")
set(CMAKE_EXE_LINKER_FLAGS_INIT "-static")
