#include <filesystem>
#include <fstream>
#include <string>

#include <CL/cl.h>
#include <catch2/catch_test_macros.hpp>

#include <gemstone/platform.hpp>
#include <gemstone/test_support.hpp>

#include "../../rpc/test/rpc_fixture.hpp"

namespace {
gemstone_test::RpcFixture fixture;
gemstone_test::RpcEnvironment environment{fixture};
} // namespace

TEST_CASE("the ICD vendor file names the OpenCL provider", "[opencl][icd]") {
  const auto vendorFile = gemstone_test::dataPath(std::filesystem::path(GEMSTONE_OPENCL_VENDORS_DIRECTORY) / "gemstone.icd");
  std::ifstream file(vendorFile);
  INFO("reading " << vendorFile);
  REQUIRE(file.good());
  std::string name;
  std::getline(file, name);
  REQUIRE((!name.empty()));

  gemstone::platform::Library library = gemstone::platform::openLibrary(name);
  INFO("loading " << name << ": " << gemstone::platform::libraryError());
  REQUIRE((library != gemstone::platform::InvalidLibrary));

  auto *getPlatforms = reinterpret_cast<cl_int (*)(cl_uint, cl_platform_id *, cl_uint *)>(
      gemstone::platform::librarySymbol(library, "clIcdGetPlatformIDsKHR"));
  REQUIRE((getPlatforms != nullptr));
  cl_platform_id platform = nullptr;
  REQUIRE((getPlatforms(1, &platform, nullptr) == CL_SUCCESS));
  REQUIRE((platform != nullptr));
}
