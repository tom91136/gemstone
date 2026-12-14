#include <cstdio>
#include <string>

#include "gemstone_execution_rpc.hpp"
#include <gemstone/platform.hpp>

#include "../completion.hpp"
#include "../guest_window.hpp"
#include "../process_identity.hpp"

int main(int argc, char **argv) {
  if (argc < 2) return 2;
  const std::string mode = argv[1];
  if (mode == "process-incarnation") {
    const auto incarnation = gemstone::execution::processIncarnation();
    std::printf("%u %llu\n", gemstone::platform::processId(), static_cast<unsigned long long>(incarnation));
    return incarnation == 0 ? 1 : 0;
  }
  if (mode == "guest-window") return gemstone::guest_window::reserveLayout() ? 0 : 1;
  if (mode == "launch-client") {
    auto *const client = gemstone::execution::launchClient();
    return client && client->call(gemstone::execution::Ping{}) ? 0 : 1;
  }
  return 2;
}
