#include "conformance/opencl_arguments.hpp"

#include <string>
#include <vector>

#include <catch2/catch_test_macros.hpp>

TEST_CASE("OpenCL CTS case arguments give programs with their own number parser no element count") {
  using conformance::opencl::caseArguments;
  CHECK(caseArguments("bruteforce", {.name = "acos", .wimpy = true, .elementCount = "256"}) == std::vector<std::string>{"acos", "--wimpy"});
  CHECK(caseArguments("conversions", {.name = "char_uchar", .wimpy = true, .elementCount = "256"})
        == std::vector<std::string>{"char_uchar", "--wimpy"});
  CHECK(caseArguments("select", {.name = "select_int_int", .wimpy = true, .elementCount = "256"})
        == std::vector<std::string>{"select_int_int", "--wimpy", "256"});
  CHECK(caseArguments("bruteforce", {.name = "acos", .wimpy = false, .elementCount = ""}) == std::vector<std::string>{"acos"});
}
