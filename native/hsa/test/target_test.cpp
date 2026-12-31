#include "gemstone/hsa/target.hpp"

#include <cstring>
#include <utility>

#include <catch2/catch_test_macros.hpp>

#include <gemstone/test_support.hpp>
#include <gemstone/trace.hpp>

#include <environment_keys.hpp>

TEST_CASE("HSA target and trace environment", "[hsa]") {
  {
    const gemstone_test::Environment trace(gemstone::environment::TraceList, nullptr);
    REQUIRE((!gemstone::traceEnabled("hsa", "api")));
  }
  {
    const gemstone_test::Environment trace(gemstone::environment::TraceList, "hsa.api,hsa.packets");
    REQUIRE((gemstone::traceEnabled("hsa", "api")));
    REQUIRE((gemstone::traceEnabled("hsa", "packets")));
    REQUIRE((!gemstone::traceEnabled("hsa", "memory")));
  }
  const gemstone_test::Environment trace(gemstone::environment::TraceList, "all");
  REQUIRE((gemstone::traceEnabled("hsa", "loaders")));
  const gemstone_test::Environment defaultTarget(gemstone::environment::TargetArch, nullptr);
  REQUIRE((std::strcmp(gemstone::hsa::targetArch().c_str(), "gfx900") == 0));
  const auto defaultVersion = gemstone::hsa::targetVersion();
  REQUIRE((defaultVersion.major == 9 && defaultVersion.minor == 0));

  struct Expected {
    const char *name{};
    gemstone::hsa::TargetVersion version;
  };
  constexpr Expected targets[] = {
      {.name = "gfx600", .version = {.major = 6, .minor = 0}},   {.name = "gfx700", .version = {.major = 7, .minor = 0}},
      {.name = "gfx803", .version = {.major = 8, .minor = 0}},   {.name = "gfx900", .version = {.major = 9, .minor = 0}},
      {.name = "gfx1010", .version = {.major = 10, .minor = 1}}, {.name = "gfx1100", .version = {.major = 11, .minor = 0}},
      {.name = "gfx1200", .version = {.major = 12, .minor = 0}},
  };
  for (const auto &expected : targets) {
    const gemstone_test::Environment selected(gemstone::environment::TargetArch, expected.name);
    REQUIRE((std::strcmp(gemstone::hsa::targetArch().c_str(), expected.name) == 0));
    const auto version = gemstone::hsa::targetVersion();
    REQUIRE((version.major == expected.version.major && version.minor == expected.version.minor));
  }
  const gemstone_test::Environment emptyTarget(gemstone::environment::TargetArch, "");
  REQUIRE((std::strcmp(gemstone::hsa::targetArch().c_str(), "gfx900") == 0));
}

TEST_CASE("HSA_OVERRIDE_GFX_VERSION names the processor of the agent", "[hsa]") {
  const gemstone_test::Environment card(gemstone::environment::TargetArch, "gfx1033");
  for (const auto &[version, expected] : {std::pair{"10.3.0", "gfx1030"}, std::pair{"9.0.10", "gfx90a"}, std::pair{"11.0.0", "gfx1100"}}) {
    const gemstone_test::Environment overridden("HSA_OVERRIDE_GFX_VERSION", version);
    CHECK((gemstone::hsa::targetArch() == expected));
    CHECK((!gemstone::hsa::invalidEnvironment().has_value()));
  }
  for (const auto *const malformed : {"10", "10.3", "10.3.0.0", "10.3.x", "10..0", "10.3.0 ", "gfx1030", "0.3.0", "10.16.0", "10.3.16"}) {
    CAPTURE(malformed);
    const gemstone_test::Environment overridden("HSA_OVERRIDE_GFX_VERSION", malformed);
    CHECK((gemstone::hsa::invalidEnvironment().has_value()));
  }
  const gemstone_test::Environment empty("HSA_OVERRIDE_GFX_VERSION", "");
  CHECK((gemstone::hsa::targetArch() == "gfx1033"));
}
