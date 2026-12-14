set(CMAKE_SYSTEM_NAME Linux)
set(CMAKE_SYSTEM_PROCESSOR x86_64)

set(CMAKE_C_COMPILER /opt/llvm/bin/clang)
set(CMAKE_CXX_COMPILER /opt/llvm/bin/clang++)
set(CMAKE_AR /opt/llvm/bin/llvm-ar)
set(CMAKE_RANLIB /opt/llvm/bin/llvm-ranlib)

set(GEMSTONE_SYSROOT /opt/sysroot)
if(NOT DEFINED GEMSTONE_LIBCXX_DIR)
  set(GEMSTONE_LIBCXX_DIR /opt/libcxx)
endif()

set(CMAKE_C_FLAGS_INIT "--target=x86_64-linux-gnu --sysroot=${GEMSTONE_SYSROOT}")
set(CMAKE_CXX_FLAGS_INIT "${CMAKE_C_FLAGS_INIT} -nostdinc++ -isystem ${GEMSTONE_LIBCXX_DIR}/include/c++/v1")

set(CMAKE_EXE_LINKER_FLAGS_INIT "-fuse-ld=lld -nostdlib++ -static-libgcc -Wl,-Bsymbolic -Wl,--exclude-libs,ALL")
set(CMAKE_SHARED_LINKER_FLAGS_INIT "${CMAKE_EXE_LINKER_FLAGS_INIT}")
set(CMAKE_CXX_STANDARD_LIBRARIES_INIT
  "${GEMSTONE_LIBCXX_DIR}/lib/libc++.a ${GEMSTONE_LIBCXX_DIR}/lib/libc++abi.a ${GEMSTONE_LIBCXX_DIR}/lib/libunwind.a")
