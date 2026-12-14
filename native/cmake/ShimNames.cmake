function(gemstone_shim_output_name target platform)
  if(NOT WIN32)
    return()
  endif()
  set(names
    cuda:nvcuda
    hip:amdhip64_7
    hsa:hsa-runtime64
    hsakmt:hsakmt
    opencl:OpenCL
    vulkan:vulkan-1
    levelzero:ze_gemstone
    nvml:nvml
    rocm_smi:rocm_smi64
    amd_smi:amd_smi)
  foreach(entry IN LISTS names)
    string(REPLACE ":" ";" pair "${entry}")
    list(GET pair 0 key)
    list(GET pair 1 value)
    if(key STREQUAL platform)
      set_target_properties("${target}" PROPERTIES OUTPUT_NAME "${value}" PREFIX "" SUFFIX ".dll")
      return()
    endif()
  endforeach()
  message(FATAL_ERROR "unknown shim platform '${platform}'")
endfunction()
