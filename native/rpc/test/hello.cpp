#include <string>

#include <catch2/catch_test_macros.hpp>

#include "gemstone_execution_rpc.hpp"

#include "rpc_fixture.hpp"
#include <address_layout.hpp>

using namespace gemstone::execution;

TEST_CASE("the client sends the generated reserved base in its hello", "[rpc][hello]") {
  const gemstone_test::RpcFixture fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  auto client = Client::fromEnvironment();
  REQUIRE((client));
  INFO(client->error());
  REQUIRE((client->call(Ping{})));
  CHECK(fixture.helloReservedBase() == gemstone::address::ReservedBase);
}

TEST_CASE("an IPv6 endpoint connects and carries the hello", "[rpc][hello]") {
  if (!gemstone_test::RpcFixture::supportsIpv6Loopback()) SKIP("the host has no IPv6 loopback");
  const gemstone_test::RpcFixture fixture(false, "::1");
  const gemstone_test::RpcEnvironment environment(fixture);
  auto client = Client::fromEnvironment();
  REQUIRE((client));
  INFO(client->error());
  REQUIRE((client->call(Ping{})));
  CHECK(fixture.helloReservedBase() == gemstone::address::ReservedBase);
}

TEST_CASE("a refused hello shows the server's message", "[rpc][hello]") {
  gemstone_test::RpcFixture fixture;
  const std::string message = "guest address layout differs: client reserved base 0x0, server 0x1";
  fixture.rejectHelloWith(message);
  const gemstone_test::RpcEnvironment environment(fixture);
  auto client = Client::fromEnvironment();
  REQUIRE((client));
  CHECK_FALSE(static_cast<bool>(client->call(Ping{})));
  CHECK(client->error().contains(message));
}
