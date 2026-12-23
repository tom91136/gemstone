#include "conformance/opencl_arguments.hpp"

#include <string>
#include <vector>

#include <catch2/catch_test_macros.hpp>

TEST_CASE("OpenCL CTS case arguments give programs with their own number parser no element count") {
  using conformance::opencl::caseArguments;
  CHECK(caseArguments("bruteforce", {.name = "acos", .wimpy = true, .elementCount = "256", .extraArguments = {}})
        == std::vector<std::string>{"acos", "--wimpy"});
  CHECK(caseArguments("conversions", {.name = "char_uchar", .wimpy = true, .elementCount = "256", .extraArguments = {}})
        == std::vector<std::string>{"char_uchar", "--wimpy"});
  CHECK(caseArguments("select", {.name = "select_int_int", .wimpy = true, .elementCount = "256", .extraArguments = {}})
        == std::vector<std::string>{"select_int_int", "--wimpy", "256"});
  CHECK(caseArguments("bruteforce", {.name = "acos", .wimpy = false, .elementCount = "", .extraArguments = {}})
        == std::vector<std::string>{"acos"});
}

TEST_CASE("OpenCL CTS case arguments append forwarded CTS options") {
  using conformance::opencl::caseArguments;
  CHECK(caseArguments("bruteforce", {.name = "half_log", .wimpy = false, .elementCount = "", .extraArguments = {"-f", "-2"}})
        == std::vector<std::string>{"half_log", "-f", "-2"});
  CHECK(caseArguments("select", {.name = "select_int_int", .wimpy = false, .elementCount = "256", .extraArguments = {"-d"}})
        == std::vector<std::string>{"select_int_int", "256", "-d"});
}

TEST_CASE("OpenCL CTS forwarded arguments are split on whitespace") {
  using conformance::opencl::parseArguments;
  CHECK(parseArguments("").empty());
  CHECK(parseArguments("  -f -2\n-d\t") == std::vector<std::string>{"-f", "-2", "-d"});
  CHECK(parseArguments("-16") == std::vector<std::string>{"-16"});
}
