include_guard(GLOBAL)

# Clang takes --gcc-toolchain to find the C++ headers and startfiles inside the sysroot; GCC rejects the option and
# must be pointed at the toolset itself instead.
function(conformance_sysroot_flags output sysroot)
  cmake_parse_arguments(PARSE_ARGV 2 ARG "GCC" "" "")
  set(flags "--sysroot=${sysroot}")
  if(NOT ARG_GCC)
    file(GLOB toolchains LIST_DIRECTORIES true "${sysroot}/opt/rh/gcc-toolset-*/root/usr")
    foreach(toolchain IN LISTS toolchains)
      string(APPEND flags " --gcc-toolchain=${toolchain}")
    endforeach()
  endif()
  set(${output} "${flags}" PARENT_SCOPE)
endfunction()

# nvcc forwards options for the host compiler through -Xcompiler.
function(conformance_sysroot_nvcc_flags output sysroot)
  set(${output} "-Xcompiler=--sysroot=${sysroot}" PARENT_SCOPE)
endfunction()
