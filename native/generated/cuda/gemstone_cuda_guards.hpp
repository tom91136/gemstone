/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#pragma once

#include <type_traits>

#include <gemstone/boundary.hpp>

#include "gemstone_cuda_impl_names.h"

namespace gemstone::boundary {

template <auto Function> constexpr auto guarded() noexcept {
  using Result = typename ResultOf<decltype(Function)>::type;
  if constexpr (std::is_same_v<Result, CUresult>) return guardedFunction<CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN, Function>();
  else if constexpr (std::is_same_v<Result, cudaError_t>) return guardedFunction<cudaErrorMemoryAllocation, cudaErrorUnknown, Function>();
  else static_assert(!std::is_same_v<Result, Result>, "no failure code for this result type");
}



} // namespace gemstone::boundary
