#pragma once

#include <gemstone_execution_rpc.hpp>

namespace gemstone {

struct KernelParameterMetadata {
  bool pointerAggregate = false;
  bool local = false;
  bool containsPointer = false;
};

inline KernelParameterMetadata parameterMetadata(const execution::Parameter &parameter) {
  const bool directPointer = parameter.kind == execution::ParameterKind::Allocation;
  return {.pointerAggregate = parameter.kind == execution::ParameterKind::Scalar && parameter.containsPointers,
          .local = parameter.kind == execution::ParameterKind::Local,
          .containsPointer = directPointer || parameter.containsPointers};
}

} // namespace gemstone
