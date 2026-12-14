# Interpreter-hosted packages. An environment is keyed by its lock file and shared by every route with a matching
# backend; a package contributes one `cases` test program per entry in its program list.
set(conformance_interpreter_packages numba nvml triton triton-amd cupy amdsmi julia-cuda julia-amdgpu julia-oneapi julia-ka torch)

set(conformance_interpreter_package_numba_language python)
set(conformance_interpreter_package_numba_backend cuda)
set(conformance_interpreter_package_numba_environment python/requirements-numba.txt)
set(conformance_interpreter_package_numba_python_directory "cpython-${conformance_python_release}")
set(conformance_interpreter_package_numba_programs python_numba)
set(conformance_interpreter_package_numba_minimum_capability 75)
set(conformance_interpreter_package_numba_capability_script python/nvrtc_lowest_capability.py)

set(conformance_interpreter_package_nvml_language python)
set(conformance_interpreter_package_nvml_backend cuda)
set(conformance_interpreter_package_nvml_environment python/requirements-nvml.txt)
set(conformance_interpreter_package_nvml_python_directory "cpython-${conformance_python_release}")
set(conformance_interpreter_package_nvml_programs python_nvml)

set(conformance_interpreter_package_triton_language python)
set(conformance_interpreter_package_triton_backend cuda)
set(conformance_interpreter_package_triton_environment python/requirements-triton.txt)
set(conformance_interpreter_package_triton_python_directory "cpython-${conformance_python_release}")
set(conformance_interpreter_package_triton_programs python_triton)
set(conformance_interpreter_package_triton_minimum_capability 50)
set(conformance_interpreter_package_triton_capability_script python/triton_lowest_capability.py)
set(conformance_interpreter_package_triton_tests
  language/test_compile_only.py
  language/test_frontend.py
  language/test_module.py
  runtime/test_interpreter.py
  test_filecheck.py
  test_utils.py
  tools/test_linear_layout.py
  tools/test_stable_toposort.py)
set(conformance_interpreter_package_triton-amd_language python)
set(conformance_interpreter_package_triton-amd_backend hip)
set(conformance_interpreter_package_triton-amd_environment python/requirements-triton-amd.txt)
set(conformance_interpreter_package_triton-amd_python_directory "cpython-${conformance_python_release}")
set(conformance_interpreter_package_triton-amd_programs python_triton_amd python_torch_amd)
set(conformance_interpreter_package_triton-amd_no_dependencies 1)
set(conformance_interpreter_package_triton-amd_tests ${conformance_interpreter_package_triton_tests})
set(conformance_interpreter_package_amdsmi_language python)
set(conformance_interpreter_package_amdsmi_backend hip)
set(conformance_interpreter_package_amdsmi_environment python/requirements-amdsmi.txt)
set(conformance_interpreter_package_amdsmi_python_directory "cpython-${conformance_python_release}")
set(conformance_interpreter_package_amdsmi_programs python_amdsmi)

set(conformance_interpreter_package_cupy_language python)
set(conformance_interpreter_package_cupy_backend cuda)
set(conformance_interpreter_package_cupy_environment python/requirements-cupy.txt)
set(conformance_interpreter_package_cupy_programs python_cupy)
set(conformance_interpreter_package_cupy_minimum_capability 75)
set(conformance_interpreter_package_cupy_capability_script python/cupy_lowest_capability.py)

set(conformance_interpreter_package_julia-cuda_language julia)
set(conformance_interpreter_package_julia-cuda_backend cuda)
set(conformance_interpreter_package_julia-cuda_environment julia/cuda)
set(conformance_interpreter_package_julia-cuda_programs julia_babelstream_cuda julia_tests_cuda)
set(conformance_interpreter_package_julia-cuda_minimum_capability 75)
set(conformance_interpreter_package_julia-cuda_capability_script julia/ptxas_lowest_capability.jl)

set(conformance_interpreter_package_julia-amdgpu_language julia)
set(conformance_interpreter_package_julia-amdgpu_backend hip)
set(conformance_interpreter_package_julia-amdgpu_environment julia/amdgpu)
set(conformance_interpreter_package_julia-amdgpu_programs julia_babelstream_amdgpu julia_tests_amdgpu)

set(conformance_interpreter_package_julia-oneapi_language julia)
set(conformance_interpreter_package_julia-oneapi_backend levelzero)
set(conformance_interpreter_package_julia-oneapi_environment julia/oneapi)
set(conformance_interpreter_package_julia-oneapi_programs julia_babelstream_oneapi julia_tests_oneapi)

set(conformance_interpreter_package_julia-ka_language julia)
set(conformance_interpreter_package_julia-ka_backend hip)
set(conformance_interpreter_package_julia-ka_environment julia/ka)
set(conformance_interpreter_package_julia-ka_programs julia_babelstream_ka)

set(conformance_interpreter_package_torch_language python)
set(conformance_interpreter_package_torch_backend cuda)
set(conformance_interpreter_package_torch_environment python/requirements-torch.txt)
set(conformance_interpreter_package_torch_python_directory "cpython-${conformance_python_release}")
set(conformance_interpreter_package_torch_programs python_torch)
set(conformance_interpreter_package_torch_minimum_capability 75)
set(conformance_interpreter_package_torch_capability_script python/torch_lowest_capability.py)

set(conformance_julia_tests_timeout 1200)

set(conformance_interpreter_program_python_numba_script python/numba_cases.py)
set(conformance_interpreter_program_python_numba_timeout 900)

set(conformance_interpreter_program_python_nvml_script python/management_cases.py)
set(conformance_interpreter_program_python_nvml_timeout 300)

set(conformance_interpreter_program_python_triton_script python/triton_cases.py)
set(conformance_interpreter_program_python_triton_timeout 1800)
set(conformance_interpreter_program_python_triton_amd_script python/triton_cases.py)
set(conformance_interpreter_program_python_triton_amd_arguments amd)
set(conformance_interpreter_program_python_triton_amd_timeout 1800)
set(conformance_interpreter_program_python_amdsmi_script python/amdsmi_cases.py)
set(conformance_interpreter_program_python_amdsmi_timeout 300)

set(conformance_interpreter_program_python_cupy_script python/cupy_cases.py)
set(conformance_interpreter_program_python_cupy_timeout 900)

set(conformance_interpreter_program_julia_babelstream_cuda_script julia/babelstream.jl)
set(conformance_interpreter_program_julia_babelstream_cuda_project babelstream)
set(conformance_interpreter_program_julia_babelstream_cuda_arguments cuda)
set(conformance_interpreter_program_julia_babelstream_cuda_timeout 900)
set(conformance_interpreter_program_julia_tests_cuda_script julia/package_tests.jl)
set(conformance_interpreter_program_julia_tests_cuda_project tests)
set(conformance_interpreter_program_julia_tests_cuda_arguments CUDA)
set(conformance_interpreter_program_julia_tests_cuda_timeout 3800)

set(conformance_interpreter_program_julia_babelstream_amdgpu_script julia/babelstream.jl)
set(conformance_interpreter_program_julia_babelstream_amdgpu_project babelstream)
set(conformance_interpreter_program_julia_babelstream_amdgpu_arguments amdgpu)
set(conformance_interpreter_program_julia_babelstream_amdgpu_timeout 900)
set(conformance_interpreter_program_julia_tests_amdgpu_script julia/package_tests.jl)
set(conformance_interpreter_program_julia_tests_amdgpu_project tests)
set(conformance_interpreter_program_julia_tests_amdgpu_arguments AMDGPU)
set(conformance_interpreter_program_julia_tests_amdgpu_timeout ${conformance_julia_tests_timeout})

set(conformance_interpreter_program_julia_babelstream_oneapi_script julia/babelstream.jl)
set(conformance_interpreter_program_julia_babelstream_oneapi_project babelstream)
set(conformance_interpreter_program_julia_babelstream_oneapi_arguments oneapi)
set(conformance_interpreter_program_julia_babelstream_oneapi_timeout 900)
set(conformance_interpreter_program_julia_tests_oneapi_script julia/package_tests.jl)
set(conformance_interpreter_program_julia_tests_oneapi_project tests)
set(conformance_interpreter_program_julia_tests_oneapi_arguments oneAPI)
set(conformance_interpreter_program_julia_tests_oneapi_timeout ${conformance_julia_tests_timeout})

set(conformance_interpreter_program_julia_babelstream_ka_script julia/babelstream.jl)
set(conformance_interpreter_program_julia_babelstream_ka_project babelstream)
set(conformance_interpreter_program_julia_babelstream_ka_arguments ka)
set(conformance_interpreter_program_julia_babelstream_ka_timeout 900)

set(conformance_interpreter_program_python_torch_script python/torch_cases.py)
set(conformance_interpreter_program_python_torch_timeout 1800)
set(conformance_interpreter_program_python_torch_amd_script python/torch_cases.py)
set(conformance_interpreter_program_python_torch_amd_arguments amd)
set(conformance_interpreter_program_python_torch_amd_timeout 1800)

# Programs are listed in the order their cases run: an inventory first, then the benchmark, then package suites.
set(conformance_interpreter_programs
  python_numba python_nvml python_triton python_triton_amd python_cupy python_amdsmi
  julia_babelstream_cuda julia_tests_cuda
  julia_babelstream_amdgpu julia_tests_amdgpu
  julia_babelstream_oneapi julia_tests_oneapi
  julia_babelstream_ka
  python_torch python_torch_amd)

function(conformance_interpreter_package_of_program program output)
  foreach(package IN LISTS conformance_interpreter_packages)
    if(program IN_LIST conformance_interpreter_package_${package}_programs)
      set(${output} "${package}" PARENT_SCOPE)
      return()
    endif()
  endforeach()
  message(FATAL_ERROR "Unknown interpreter program: ${program}")
endfunction()

function(conformance_interpreter_packages_for_route backend architecture compiler output)
  set(packages)
  if(compiler STREQUAL "vendor" AND NOT "${architecture}" MATCHES "^sm_[0-9]+[af]$")
    set(capability)
    if(architecture MATCHES "^sm_([0-9]+)$")
      set(capability "${CMAKE_MATCH_1}")
    endif()
    foreach(package IN LISTS conformance_interpreter_packages)
      if(NOT backend STREQUAL conformance_interpreter_package_${package}_backend)
        continue()
      endif()
      set(minimum "${conformance_interpreter_package_${package}_minimum_capability}")
      if(NOT "${capability}" STREQUAL "" AND NOT "${minimum}" STREQUAL "" AND minimum GREATER capability)
        continue()
      endif()
      list(APPEND packages "${package}")
    endforeach()
  endif()
  set(${output} "${packages}" PARENT_SCOPE)
endfunction()
