pinned_dependency(imgui SOURCE_ONLY
  URL https://codeload.github.com/ocornut/imgui/tar.gz/f1cc2ae15e53a861a874c3034aae6798fde194ab
  URL_HASH SHA256=f30be7f3e2136615b1848a9afb72f6dfd8a60820ddf1c1a85997bf3b722e7cfc)
pinned_dependency(llama SOURCE_ONLY
  URL https://codeload.github.com/ggml-org/llama.cpp/tar.gz/e9f824d8c0f011662a742c9d15d4aa18a41e32c0
  URL_HASH SHA256=caf033a18e7edcf9395ad843fc5dccfc85c2310729e4697054ae21eb29b576a5)
pinned_dependency(glaze
  URL https://github.com/stephenberry/glaze/archive/refs/tags/v7.9.1.tar.gz
  URL_HASH SHA256=d6dee391276f5375672c35d06058e4fd8f1f30f62bae163a004b3bd13a4e2ae3)
pinned_dependency(magic_enum
  URL https://github.com/Neargye/magic_enum/archive/refs/tags/v0.9.8.tar.gz
  URL_HASH SHA256=1e54959a3f3cb675938d858603ad69d0f3f7c82439fc2bf86d7232daec2bd10e)
pinned_dependency(fire DOWNLOAD_NO_EXTRACT YES
  URL https://raw.githubusercontent.com/kongaskristjan/fire-hpp/c31b9d6593ee4edfdf9df875d006e26d9a8df879/include/fire-hpp/fire.hpp
  URL_HASH SHA256=f9b82674d0c0a7322043fe837bce895d5798d18585f0e4b1ff105418a8a9e2f8)
pinned_dependency(Catch2 SOURCE_ONLY
  URL https://github.com/catchorg/Catch2/archive/refs/tags/v3.15.3.tar.gz
  URL_HASH SHA256=b0299ae552918220a7a6e21e7de5b714777f4e8c883fb70c4bb23fe01df8c6e3)
pinned_dependency(fmt
  URL https://github.com/fmtlib/fmt/archive/refs/tags/11.2.0.tar.gz
  URL_HASH SHA256=bc23066d87ab3168f27cef3e97d545fa63314f5c79df5ea444d41d56f962c6af)
pinned_dependency(aspartame
  URL https://github.com/tom91136/Aspartame/archive/298876536d4403d9fd3d0d9960a9396aa738f5ac.tar.gz
  URL_HASH SHA256=c5784265a9db9f8dae5414115892ccba0845657b1f57d26aa0d4934c1b0e65bb)
pinned_dependency(opencl_cts SOURCE_ONLY
  URL https://codeload.github.com/KhronosGroup/OpenCL-CTS/tar.gz/726a6d94da0876cf69bf6198d20d42197b0392de
  URL_HASH SHA256=b859bda3045735883848c09b4e794c89058cb17ec54d749b5acc0e361afba8e2)
pinned_dependency(opencl_headers SOURCE_ONLY
  URL https://github.com/KhronosGroup/OpenCL-Headers/archive/refs/tags/v2026.05.29.zip
  URL_HASH SHA256=0bdef6f653c577827a75fac3e3f18b0bf000171e39fa65c2eb84ec804c822cab)
pinned_dependency(opencl_spirv_headers SOURCE_ONLY
  URL https://github.com/KhronosGroup/SPIRV-Headers/archive/refs/tags/vulkan-sdk-1.4.357.0.zip
  URL_HASH SHA256=7d40c8c1983c1aba6f6f2fcbcf7be345d33a5693aeee0cc5b8c579fb8e3f2fea)
include("${CMAKE_CURRENT_LIST_DIR}/cmake/OpenCLToolchain.cmake")
pinned_dependency(spirv_llvm_translator SOURCE_ONLY
  URL "${conformance_spirv_llvm_translator_url}"
  URL_HASH SHA256=${conformance_spirv_llvm_translator_sha256})
pinned_dependency(spirv_headers_translator SOURCE_ONLY
  URL "${conformance_spirv_headers_url}"
  URL_HASH SHA256=${conformance_spirv_headers_sha256})
pinned_dependency(sycl_cts SOURCE_ONLY
  URL https://codeload.github.com/KhronosGroup/SYCL-CTS/tar.gz/5ea625931cdbe608bab67046356722270449c883
  URL_HASH SHA256=d0db51864d7f754f14daf6f5638e52fba50b2b92f19db4b03772c98a6ddcba88)
pinned_dependency(sycl_cts_opencl_headers SOURCE_ONLY
  URL https://codeload.github.com/KhronosGroup/OpenCL-Headers/tar.gz/5e2f8c66476bcf60eb8c2921807e34efb30294ee
  URL_HASH SHA256=a21ebd5e11577ce4013c12743d46fc65240eab7edde0229c81a8f4aefee5eef6)
pinned_dependency(levelzero_cts SOURCE_ONLY
  URL https://codeload.github.com/oneapi-src/level-zero-tests/tar.gz/de9791d7cc678a34d5eeba9f2af1036ad4290c03
  URL_HASH SHA256=04d836acd5518a5c91710f835f44738f8067eaf1887fc9e5765006be852ebb42)
pinned_dependency(googletest SOURCE_ONLY
  URL https://codeload.github.com/google/googletest/tar.gz/15460959cbbfa20e66ef0b5ab497367e47fc0a04
  URL_HASH SHA256=258f33ab1a8ee17adf48ec65e821d0ea9eafcbedeff6110f9eaed78472e73dde)
pinned_dependency(levelzero_headers SOURCE_ONLY
  URL https://codeload.github.com/oneapi-src/level-zero/tar.gz/934714b278f850d164627eeaaa043eee02785a9e
  URL_HASH SHA256=ec16e5f6a21443080494fe9ebeae5ea36de003124211d58ae3e3ae5eccfd1940)
pinned_dependency(babelstream SOURCE_ONLY
  URL https://codeload.github.com/UoB-HPC/BabelStream/tar.gz/a992a272c31505a3f5c190bc96a668afa54102b7
  URL_HASH SHA256=465eebed0068914919b61f6d5c2e3f7ea7783ce44aaceae0e430659498ebeb8d)
pinned_dependency(triton SOURCE_ONLY
  URL https://github.com/triton-lang/triton/archive/refs/tags/v3.9.0.tar.gz
  URL_HASH SHA256=78fc9ff4403a856dce609c8529b6f341a7aaf331c2582ed7167949b40f864cd5)
pinned_dependency(torch_test_cuda DOWNLOAD_NO_EXTRACT
  URL https://raw.githubusercontent.com/pytorch/pytorch/v2.15.0/test/test_cuda.py
  URL_HASH SHA256=60abbbb355d4641fd0e3be1a93ab67bf1961b4891481185166b81ea6f811adeb)
pinned_dependency(torch_test_cuda_amd DOWNLOAD_NO_EXTRACT
  URL https://raw.githubusercontent.com/pytorch/pytorch/v2.13.0/test/test_cuda.py
  URL_HASH SHA256=9807bcd29fc5186ac1b40f1ac94dadd8affd8e01848c4bbc157079e21cfc8507)
pinned_dependency(cupy_tests SOURCE_ONLY
  URL https://files.pythonhosted.org/packages/dc/10/059a92d40b161ea24607c9e41a75098812ca7021f2b565524f87beba15c9/cupy-14.2.0.tar.gz
  URL_HASH SHA256=cfed725e612178cfbdbf62f4a3a598b60edecbbca718c0d4580c21a16ae4a62c)
pinned_dependency(minibude SOURCE_ONLY
  URL https://codeload.github.com/UoB-HPC/miniBUDE/tar.gz/2b23c27e80792f48fdf12a3ed232620160979e4c
  URL_HASH SHA256=5a24663d101873a376fdae03126e7778f361cddd5b65b4bc124414a8839d8543)
set(conformance_cloverleaf_source
  https://codeload.github.com/UoB-HPC/CloverLeaf/tar.gz/e9afc2b0efd8b13210a862c67eb2bb86d4dba599)
pinned_dependency(cloverleaf SOURCE_ONLY
  URL "${conformance_cloverleaf_source}"
  URL_HASH SHA256=2ba78ec28d6204d328adc4ce07c9755f743ae1f98bde0b292d4a0895531031a5)
set(conformance_tealeaf_source
  https://codeload.github.com/UoB-HPC/TeaLeaf/tar.gz/883b811fbd17888c5071e951776ede1ab8783542)
pinned_dependency(tealeaf SOURCE_ONLY
  URL "${conformance_tealeaf_source}"
  URL_HASH SHA256=2df6600eebda0d880fbb65b1e79f92414f2defb32c704c55064233e3b62f3500)
pinned_dependency(kokkos SOURCE_ONLY
  URL https://codeload.github.com/kokkos/kokkos/tar.gz/18a8c050ab3f71afa0376087238b04cc69333f1f
  URL_HASH SHA256=e5521a81b0853231e49a0d9117d5a149d7b58d2450e0608e828e1ba1c29bb81e)
pinned_dependency(vulkan_cts SOURCE_ONLY
  URL https://codeload.github.com/KhronosGroup/VK-GL-CTS/tar.gz/f6a29701220f34dd1407513bfe80d74ca7b392ce
  URL_HASH SHA256=d8741d45c2663193cc43b17d8f4e6fa230fa238f943bb4db3fa538ecb07503f3)
pinned_dependency(vulkan_spirv_tools SOURCE_ONLY
  URL https://codeload.github.com/KhronosGroup/SPIRV-Tools/tar.gz/2d14d2e76aa7de72404b17078eda15c20a6a0389
  URL_HASH SHA256=3c3683ec1b88d51de6e2f178cbab3a8e4d0b6546413db9e55335286820e56264)
pinned_dependency(vulkan_glslang SOURCE_ONLY
  URL https://codeload.github.com/KhronosGroup/glslang/tar.gz/715c8500e7cd67f2eba9e60e98852a1ed49d2f15
  URL_HASH SHA256=85c20114a55296a747b837ad500613f958e958ece214f1c05219b5f4a4073432)
pinned_dependency(vulkan_spirv_headers SOURCE_ONLY
  URL https://codeload.github.com/KhronosGroup/SPIRV-Headers/tar.gz/6dd7ba990830f7c15ac1345ff3b43ef6ffdad216
  URL_HASH SHA256=f1168d541510143dba6def246364c453a0a1c6876bbe98d8ede8c69ee478b50f)
pinned_dependency(vulkan_docs SOURCE_ONLY
  URL https://codeload.github.com/KhronosGroup/Vulkan-Docs/tar.gz/4abe0260bbd8e59930786eed645481808a3fe6f1
  URL_HASH SHA256=5f7ddba72b2cf40b55853539d732a74fd11e60452bd06ac40c786259f54f9a42)
pinned_dependency(vulkan_amber SOURCE_ONLY
  URL https://codeload.github.com/google/amber/tar.gz/53a4c8934bf7335d27c694e9fdac9ae1b180c0d2
  URL_HASH SHA256=48138d03652be8b3590e310427a3037f4f7b320e55fe7c3dd37397d146b4b454)
pinned_dependency(vulkan_jsoncpp SOURCE_ONLY
  URL https://codeload.github.com/open-source-parsers/jsoncpp/tar.gz/9059f5cad030ba11d37818847443a53918c327b1
  URL_HASH SHA256=e7a12f50c2125abc9e4b2a38f399393503b6eebd5b4ab75ebb7df1664e768ce7)
pinned_dependency(rocm_examples SOURCE_ONLY
  URL https://codeload.github.com/ROCm/rocm-examples/tar.gz/refs/tags/rocm-7.1.1
  URL_HASH SHA256=7475c4eaca103395ecae93cc5fa51b77884d06ebe990e71383c53a91bc1b089f)
include("${CMAKE_CURRENT_LIST_DIR}/cmake/RocmLibraries.cmake")
pinned_dependency(rocm_libraries SOURCE_ONLY
  URL "${conformance_rocm_libraries_url}"
  URL_HASH SHA256=${conformance_rocm_libraries_sha256})
pinned_dependency(cuda_samples_11_8 SOURCE_ONLY
  URL https://github.com/NVIDIA/cuda-samples/archive/refs/tags/v11.8.tar.gz
  URL_HASH SHA256=1bc02c0ca42a323f3c7a05b5682eae703681a91e95b135bfe81f848b2d6a2c51)
pinned_dependency(cuda_samples_13_3 SOURCE_ONLY
  URL https://github.com/NVIDIA/cuda-samples/archive/refs/tags/v13.3.tar.gz
  URL_HASH SHA256=fab59f405d6c0b87395ce6fc1d46d3f559c380c9a2704ab14d6dc0d3ce1cff16)
pinned_dependency(cuda_library_samples SOURCE_ONLY
  URL https://codeload.github.com/NVIDIA/CUDALibrarySamples/tar.gz/72f16ae329435bc8cafae2e80a3c655d3153de63
  URL_HASH SHA256=7879a3d0b748515cc3c27823b7ce122662003bb705704bdd340008985bb9eb7b)
pinned_dependency(cccl_2_8 SOURCE_ONLY
  URL https://github.com/NVIDIA/cccl/archive/refs/tags/v2.8.2.tar.gz
  URL_HASH SHA256=141801ddddf5b911f64f97be66a7c75f98374bebca60f275bedec75b8eeab345)
pinned_dependency(cccl_2_7 SOURCE_ONLY
  URL https://github.com/NVIDIA/cccl/archive/refs/tags/v2.7.0.tar.gz
  URL_HASH SHA256=50e9c8bba572a217e7d6748b8c93e76fc42f7c125f6d1da7f117240a14d9a31b)
pinned_dependency(cccl_3_4 SOURCE_ONLY
  URL https://github.com/NVIDIA/cccl/archive/refs/tags/v3.4.3.tar.gz
  URL_HASH SHA256=2b3eee7b044f528408b45ab85535ce6c7430b063d5bc939599a4e038da7cf6fb)
pinned_dependency(oneapi_samples SOURCE_ONLY
  URL https://codeload.github.com/oneapi-src/oneAPI-samples/tar.gz/refs/tags/2025.3.0
  URL_HASH SHA256=5f87cb9a37f618b07a93514a1461ead15a2d32eaf114e18d44999b5ddf75c135)
pinned_dependency(onedpl SOURCE_ONLY
  URL https://codeload.github.com/uxlfoundation/oneDPL/tar.gz/refs/tags/oneDPL-release-2022.13.0
  URL_HASH SHA256=d0524a3c896616335aef42d244cb331b31fec14cf7389cdd0e89c2e5b28ecf77)
pinned_dependency(hecbench SOURCE_ONLY
  URL https://codeload.github.com/zjin-lcf/HeCBench/tar.gz/4426c9fbdbb5e54b3776bf04a72774f8da4973b3
  URL_HASH SHA256=8e22a15f75c2ff55d78dfde51d75ca5510e74d894abbdc8a74e9fc8117143a98)
pinned_dependency(cxxopts SOURCE_ONLY
  URL https://codeload.github.com/jarro2783/cxxopts/tar.gz/refs/tags/v3.3.1
  URL_HASH SHA256=3bfc70542c521d4b55a46429d808178916a579b28d048bd8c727ee76c39e2072)
pinned_dependency(hecbench_fmt SOURCE_ONLY
  URL https://codeload.github.com/fmtlib/fmt/tar.gz/refs/tags/7.1.2
  URL_HASH SHA256=4119a1c34dff91631e1d0a3707428f764f1ea22fe3cd5e70af5b4ccd5513831c)


include("${CMAKE_CURRENT_LIST_DIR}/cmake/Hecbench.cmake")
if(DEPENDENCY_CACHE_MODE STREQUAL "populate" OR DEPENDENCY_CACHE_MODE STREQUAL "list" OR CONFORMANCE_BUILD_HECBENCH)
  if(NOT DEPENDENCY_CACHE_MODE STREQUAL "list")
    if(EXISTS "${DEPENDENCY_CACHE}/hecbench/src/CMakeLists.txt")
      # Every model's archives are staged into the HeCBench tree (a program reads data from
      # another model's directory), so every model's DVC data is a dependency.
      hecbench_dvc_entries("${DEPENDENCY_CACHE}/hecbench" hecbench_dvc)
      foreach(entry IN LISTS hecbench_dvc)
        string(REPLACE "|" ";" fields "${entry}")
        list(GET fields 0 md5)
        list(GET fields 1 size)
        list(GET fields 2 relative)
        get_filename_component(filename "${relative}" NAME)
        hecbench_dvc_url("${md5}" url)
        pinned_dependency("hecbench_dvc_${md5}" DOWNLOAD_NO_EXTRACT YES
          URL "${url}" URL_HASH "MD5=${md5}" SIZE "${size}" FILENAME "${filename}")
      endforeach()
    elseif(DEPENDENCY_CACHE_MODE STREQUAL "populate")
      message(FATAL_ERROR "HeCBench source is missing from ${DEPENDENCY_CACHE}")
    endif()
  endif()
  include("${CMAKE_CURRENT_LIST_DIR}/hecbench/datasets.cmake")
  foreach(entry IN LISTS hecbench_datasets)
    string(REPLACE "|" ";" fields "${entry}")
    list(GET fields 0 name)
    list(GET fields 1 url)
    list(GET fields 2 sha256)
    list(GET fields 3 size)
    list(GET fields 4 filename)
    pinned_dependency("hecbench_data_${name}" DOWNLOAD_NO_EXTRACT YES
      URL "${url}" URL_HASH "SHA256=${sha256}" SIZE "${size}" FILENAME "${filename}")
  endforeach()
endif()
