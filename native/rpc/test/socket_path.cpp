#include <string>

#include <catch2/catch_test_macros.hpp>

#include <gemstone/platform.hpp>

TEST_CASE("a unix socket path over the host limit moves to a short per-user directory", "[rpc]") {
  const std::string requested = "/tmp/" + std::string(120, 'x') + "/rpc.sock";
  const std::string path = gemstone::platform::unixSocketPath(requested);
  REQUIRE(path != requested);
  REQUIRE(path.size() <= 100);
  REQUIRE(gemstone::platform::unixAddress(path).size != 0);
}

TEST_CASE("a short unix socket path is kept as it is", "[rpc]") {
  const std::string requested = "gemstone-rpc.sock";
  REQUIRE(gemstone::platform::unixSocketPath(requested) == requested);
}
