include_guard(GLOBAL)

function(gemstone_add_level_zero_loader)
  if(TARGET ze_loader)
    return()
  endif()
  if(NOT EXISTS "${LEVEL_ZERO_SOURCE_DIR}/CMakeLists.txt")
    message(FATAL_ERROR "LEVEL_ZERO_SOURCE_DIR must point at the pinned Level Zero loader source")
  endif()
  set(source "${LEVEL_ZERO_SOURCE_DIR}")
  set(build "${CMAKE_BINARY_DIR}/level-zero-loader")
  set(loader_source "${source}")
  if(APPLE)
    set(loader_source "${build}/source")
    set(loader_patch "${CMAKE_CURRENT_FUNCTION_LIST_DIR}/../patches/level-zero-darwin.patch")
    set(loader_patch_depends "${loader_patch}")
    set(loader_directory "${build}/lib")
    set(loader_name "libze_loader.1.dylib")
    set(tracing_name "libze_tracing_layer.1.dylib")
  elseif(WIN32)
    set(loader_source "${build}/source")
    set(loader_patch "${CMAKE_CURRENT_FUNCTION_LIST_DIR}/../patches/level-zero-windows.patch")
    set(loader_patch_depends "${loader_patch}")
    set(loader_directory "${build}/bin")
    set(loader_name "libze_loader.dll")
    set(tracing_source_name "libze_tracing_layer.dll")
    set(tracing_name "ze_tracing_layer.dll")
    set(loader_import "${build}/lib/libze_loader.dll.a")
  else()
    set(loader_directory "${build}/lib")
    set(loader_name "libze_loader.so.1")
    set(tracing_name "libze_tracing_layer.so.1")
  endif()
  if(NOT DEFINED tracing_source_name)
    set(tracing_source_name "${tracing_name}")
  endif()
  set(loader "${CMAKE_BINARY_DIR}/${loader_name}")
  set(tracing "${CMAKE_BINARY_DIR}/${tracing_name}")
  set(loader_outputs "${loader}" "${tracing}")
  if(WIN32)
    list(APPEND loader_outputs "${loader_import}")
  endif()
  set(loader_prepare)
  if(APPLE OR WIN32)
    set(loader_prepare
      COMMAND "${CMAKE_COMMAND}" -E copy_directory "${source}" "${loader_source}"
      COMMAND patch -p1 -d "${loader_source}" -i "${loader_patch}")
  endif()
  set(toolchain_args "")
  set(toolchain_depends "")
  if(CMAKE_TOOLCHAIN_FILE)
    set(toolchain_args "-DCMAKE_TOOLCHAIN_FILE=${CMAKE_TOOLCHAIN_FILE}")
    set(toolchain_depends "${CMAKE_TOOLCHAIN_FILE}")
    if(WIN32)
      list(APPEND toolchain_args "-DGEMSTONE_LLVM_MINGW_ROOT=${GEMSTONE_LLVM_MINGW_ROOT}")
    endif()
  endif()
  add_custom_command(
    OUTPUT ${loader_outputs}
    COMMAND "${CMAKE_COMMAND}" -E rm -rf "${build}"
    ${loader_prepare}
    COMMAND "${CMAKE_COMMAND}" -S "${loader_source}" -B "${build}" -G Ninja -DCMAKE_MESSAGE_LOG_LEVEL=WARNING
      "-DCMAKE_MAKE_PROGRAM=${CMAKE_MAKE_PROGRAM}"
      "-DCMAKE_BUILD_TYPE=Release"
      "-DBUILD_STATIC=OFF"
      "-DBUILD_L0_LOADER_TESTS=OFF"
      "-DCMAKE_BUILD_RPATH=$ORIGIN"
      "-DCMAKE_C_COMPILER=${CMAKE_C_COMPILER}"
      "-DCMAKE_CXX_COMPILER=${CMAKE_CXX_COMPILER}"
      ${toolchain_args}
    COMMAND "${CMAKE_COMMAND}" --build "${build}" --target ze_loader ze_tracing_layer --parallel -- --quiet
    COMMAND "${CMAKE_COMMAND}" -E copy_if_different "${loader_directory}/${loader_name}" "${loader}"
    COMMAND "${CMAKE_COMMAND}" -E copy_if_different "${loader_directory}/${tracing_source_name}" "${tracing}"
    DEPENDS "${source}/CMakeLists.txt" "${CMAKE_CURRENT_FUNCTION_LIST_FILE}" ${loader_patch_depends} ${toolchain_depends}
    COMMENT "Building the pinned oneAPI Level Zero loader"
    VERBATIM)
  add_custom_target(level_zero_loader DEPENDS ${loader_outputs})

  add_library(ze_loader SHARED IMPORTED GLOBAL)
  if(WIN32)
    set_target_properties(ze_loader PROPERTIES
      IMPORTED_LOCATION "${loader}"
      IMPORTED_IMPLIB "${loader_import}"
      INTERFACE_INCLUDE_DIRECTORIES "${source}/include")
  else()
    set_target_properties(ze_loader PROPERTIES
      IMPORTED_LOCATION "${loader}"
      INTERFACE_INCLUDE_DIRECTORIES "${source}/include")
  endif()
endfunction()
