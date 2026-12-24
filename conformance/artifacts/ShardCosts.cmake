# What a route costs a CI run shard, in case seconds: the sum of the wall time of its cases, as the emulated run
# measures it at the two concurrent cases of a 4-core runner. Each value is the worst of the recorded samples, so a
# cold runner does not outrun its shard. A shard of n cases in flight takes cost / n seconds.
#
# A program has an entry here when its cases take long enough to size a shard: the interpreter programs and the HeCBench
# programs of hecbench-bounded.toml. Every other case of a route is the base cost of its backend.
#
# conformance_memory_<program> is the memory in megabytes of one running case of a program: the anonymous, shared and
# swapped memory of its process tree. The entries for oneAPI, julia_tests_cuda, python_triton, cupy, numba and nvml date
# from the earlier measure, resident memory with file pages, until a run's reports replace them. The emulated run admits
# cases while their entries fit the memory the server and the reserve leave; a program without an entry takes an even
# share. A case also waits for the free memory: the largest peak its program's finished cases measured, else the entry.
# DeriveShardMemory.cmake sets an entry to the worst peak a run's reports record, so no figure here is edited by hand.
set(conformance_shard_jobs 2)
set(conformance_shard_wall_seconds 12000)

set(conformance_cost_programs
  python_numba python_nvml python_triton python_triton_amd python_cupy python_amdsmi python_torch python_torch_amd julia_babelstream_cuda julia_tests_cuda julia_babelstream_amdgpu julia_tests_amdgpu
  julia_babelstream_oneapi julia_tests_oneapi julia_babelstream_ka hecbench_abacus hecbench_bitpacking hecbench_fsm hecbench_laplace
  hecbench_minimod hecbench_overlap hecbench_sdma hecbench_streamcluster)
set(conformance_cost_python_numba 11822)
set(conformance_cost_python_nvml 60)
set(conformance_cost_python_triton 112)
set(conformance_cost_python_triton_amd 306)
set(conformance_cost_python_cupy 4247)
set(conformance_cost_python_amdsmi 60)
set(conformance_cost_python_torch 57874)
set(conformance_cost_python_torch_amd 160)
set(conformance_cost_julia_babelstream_cuda 34)
set(conformance_cost_julia_tests_cuda 30841)
set(conformance_cost_julia_babelstream_amdgpu 251)
set(conformance_cost_julia_tests_amdgpu 15262)
set(conformance_cost_julia_babelstream_oneapi 45)
set(conformance_cost_julia_babelstream_ka 40)
set(conformance_cost_julia_tests_oneapi 46019)
set(conformance_cost_hecbench_abacus 9)
set(conformance_cost_hecbench_bitpacking 2341)
set(conformance_cost_hecbench_fsm 1622)
set(conformance_cost_hecbench_laplace 347)
set(conformance_cost_hecbench_minimod 44)
set(conformance_cost_hecbench_overlap 387)
set(conformance_cost_hecbench_sdma 148)
set(conformance_cost_hecbench_streamcluster 1117)

set(conformance_memory_python_numba 1987)
set(conformance_memory_python_nvml 103)
set(conformance_memory_python_triton 221)
set(conformance_memory_python_triton_amd 2842)
set(conformance_memory_python_cupy 779)
set(conformance_memory_python_amdsmi 58)
set(conformance_memory_python_torch 6728)
set(conformance_memory_python_torch_amd 4628)
set(conformance_memory_julia_tests_cuda 3241)
set(conformance_memory_julia_tests_amdgpu 5092)
set(conformance_memory_julia_tests_oneapi 2688)

set(conformance_cost_base_cuda 2415)
set(conformance_cost_base_openacc 298)
set(conformance_cost_base_hip 4229)
set(conformance_cost_base_hsa 944)
set(conformance_cost_base_levelzero 25778)
set(conformance_cost_base_sycl 5010)
