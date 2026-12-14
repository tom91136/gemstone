# What a route costs a CI run shard, in case seconds: the sum of the wall time of its cases, as the emulated run
# measures it at the two concurrent cases of a 4-core runner. Each value is the worst of the recorded samples, so a
# cold runner does not outrun its shard. A shard of n cases in flight takes cost / n seconds.
#
# A program has an entry here when its cases take long enough to size a shard: the interpreter programs and the HeCBench
# programs of hecbench-bounded.toml. Every other case of a route is the base cost of its backend.
#
# conformance_memory_<program> is the resident memory in megabytes of one running case of a program, summed over its process
# tree, as the CI memory samples of a cuda shard show it. The emulated run admits cases while their needs fit the memory the
# server and the reserve leave; a program without an entry takes an even share. A Julia package test is a driver and a worker
# process, and the CUDA.jl figure is the larger of two cases sampled together (2863 + 1927 MB); AMDGPU.jl runs
# the same package test runner and takes it unmeasured, while oneAPI.jl's is the measured peak of the whole process
# tree of a case (the test-running Julia process and its worker), 2413 MB on the emulated levelzero route, recorded
# as 2688 MB with a margin.
set(conformance_shard_jobs 2)
set(conformance_shard_wall_seconds 14400)

set(conformance_cost_programs
  python_numba python_nvml python_triton python_triton_amd python_cupy python_amdsmi python_torch python_torch_amd julia_babelstream_cuda julia_tests_cuda julia_babelstream_amdgpu julia_tests_amdgpu
  julia_babelstream_oneapi julia_tests_oneapi julia_babelstream_ka hecbench_abacus hecbench_bitpacking hecbench_fsm hecbench_laplace
  hecbench_minimod hecbench_overlap hecbench_sdma hecbench_streamcluster)
set(conformance_cost_python_numba 10824)
set(conformance_cost_python_nvml 60)
set(conformance_cost_python_triton 18)
set(conformance_cost_python_triton_amd 60)
set(conformance_cost_python_cupy 250)
set(conformance_cost_python_amdsmi 60)
set(conformance_cost_python_torch 3600)
set(conformance_cost_python_torch_amd 160)
set(conformance_cost_julia_babelstream_cuda 33)
set(conformance_cost_julia_tests_cuda 30841)
set(conformance_cost_julia_babelstream_amdgpu 109)
set(conformance_cost_julia_tests_amdgpu 9782)
set(conformance_cost_julia_babelstream_oneapi 45)
set(conformance_cost_julia_babelstream_ka 40)
set(conformance_cost_julia_tests_oneapi 14351)
set(conformance_cost_hecbench_abacus 9)
set(conformance_cost_hecbench_bitpacking 2341)
set(conformance_cost_hecbench_fsm 892)
set(conformance_cost_hecbench_laplace 347)
set(conformance_cost_hecbench_minimod 29)
set(conformance_cost_hecbench_overlap 289)
set(conformance_cost_hecbench_sdma 103)
set(conformance_cost_hecbench_streamcluster 202)

set(conformance_memory_python_numba 2048)
set(conformance_memory_python_nvml 512)
set(conformance_memory_python_triton 1024)
set(conformance_memory_python_triton_amd 3072)
set(conformance_memory_python_cupy 1024)
set(conformance_memory_python_amdsmi 512)
set(conformance_memory_python_torch 3072)
set(conformance_memory_python_torch_amd 3072)
set(conformance_memory_julia_tests_cuda 4800)
set(conformance_memory_julia_tests_amdgpu 4800)
set(conformance_memory_julia_tests_oneapi 2688)

set(conformance_cost_base_cuda 1766)
set(conformance_cost_base_openacc 125)
set(conformance_cost_base_hip 1941)
set(conformance_cost_base_hsa 236)
set(conformance_cost_base_levelzero 21480)
set(conformance_cost_base_sycl 3245)
