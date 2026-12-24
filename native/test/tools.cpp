#include <array>
#include <cstdint>
#include <cstdio>
#include <stdexcept>
#include <string>
#include <string_view>
#include <utility>
#include <vector>

#include <catch2/catch_test_macros.hpp>
#include <catch2/generators/catch_generators.hpp>
#include <catch2/matchers/catch_matchers_string.hpp>

#include <gemstone/devices.hpp>
#include <gemstone/environment.hpp>
#include <gemstone/process.hpp>
#include <gemstone/test_support.hpp>
#include <gemstone_device_presets.hpp>

#include "../rpc/test/rpc_fixture.hpp"
#include <environment_keys.hpp>

#ifdef __linux__
  #include "gemstone/session_holder.hpp"
#endif

namespace {

using Catch::Matchers::ContainsSubstring;

constexpr std::string_view RadeonPreset = "Radeon RX 9070 XT";
constexpr std::string_view RadeonSecondaryPreset = "Radeon RX 6800";

gemstone::ProcessResult runTool(const std::string &program, const std::vector<std::string> &arguments) {
  std::vector<std::string> argv{program};
  argv.insert(argv.end(), arguments.begin(), arguments.end());
  return gemstone::runProcess(std::move(argv));
}

gemstone::DevicePreset radeon(std::string_view name = RadeonPreset) {
  const auto preset = gemstone::devicePreset(name);
  if (preset) return *preset;
  throw std::runtime_error("unknown preset");
}

std::string amdPresetName() { return GENERATE(std::string(RadeonSecondaryPreset), std::string(RadeonPreset)); }

gemstone::DevicePreset nvidiaPreset() {
  const auto preset = gemstone::devicePreset("GeForce GTX 1080");
  if (preset) return *preset;
  throw std::runtime_error("unknown preset");
}

const gemstone::PciIdentity &pci(const gemstone::DevicePreset &preset) {
  if (!preset.pci) throw std::runtime_error("preset has no PCI identity");
  return *preset.pci;
}

uint16_t revision(const gemstone::DevicePreset &preset) {
  const auto &identity = pci(preset);
  if (!identity.revision) throw std::runtime_error("preset has no revision");
  return *identity.revision;
}

const gemstone::PcieLink &pcie(const gemstone::DevicePreset &preset) {
  if (!preset.pcie) throw std::runtime_error("preset has no PCIe link");
  return *preset.pcie;
}

std::string uniqueIdHex(uint32_t ordinal) {
  const auto bytes = gemstone::deviceUuid(ordinal);
  uint64_t unique = 0;
  for (size_t index = 8; index < 16; ++index)
    unique = (unique << 8U) | bytes[index];
  char buffer[17];
  std::snprintf(buffer, sizeof(buffer), "%016llx", static_cast<unsigned long long>(unique));
  return buffer;
}

std::string uniqueIdText(uint32_t ordinal) { return "Unique ID: 0x" + uniqueIdHex(ordinal); }

std::string hexText(uint32_t value) {
  char buffer[16];
  std::snprintf(buffer, sizeof(buffer), "0x%x", value);
  return buffer;
}

std::string upperHex(std::string text) {
  for (char &character : text)
    if (character >= 'a' && character <= 'f') character = static_cast<char>(character - 'a' + 'A');
  return text;
}

std::string reversedUuidText(uint32_t ordinal) {
  const auto bytes = gemstone::deviceUuid(ordinal);
  char buffer[40];
  std::snprintf(buffer, sizeof(buffer), "%02x%02x%02x%02x-%02x%02x-%02x%02x-%02x%02x-%02x%02x%02x%02x%02x%02x", bytes[15], bytes[14],
                bytes[13], bytes[12], bytes[11], bytes[10], bytes[9], bytes[8], bytes[7], bytes[6], bytes[5], bytes[4], bytes[3], bytes[2],
                bytes[1], bytes[0]);
  return buffer;
}

std::string pciBusIdLong(uint32_t ordinal) {
  const auto address = gemstone::devicePciAddress(ordinal);
  char buffer[32];
  std::snprintf(buffer, sizeof(buffer), "%08x:%02x:%02x.%u", address.domain, address.bus, address.device, address.function);
  return buffer;
}

std::string toolLibraryPath() {
  std::string path(GEMSTONE_TOOL_LIBRARY_PATH);
  if (const auto inherited = gemstone::environment::text("LD_LIBRARY_PATH"); inherited && !inherited->empty())
    path.append(":").append(*inherited);
  return path;
}

std::string toolPreload() {
  std::string preload;
  if (const auto *sanitizer = GEMSTONE_SANITIZER_PRELOAD; sanitizer[0] != '\0') preload = sanitizer;
  if (!preload.empty()) preload.append(":");
  preload.append(GEMSTONE_HSA_LIBRARY);
  if (const auto inherited = gemstone::environment::text("LD_PRELOAD"); inherited && !inherited->empty()) {
    if (!preload.empty()) preload.append(":");
    preload.append(*inherited);
  }
  return preload;
}

gemstone_test::RpcFixture fixture;
gemstone_test::RpcEnvironment rpc(fixture);

class ToolEnvironment {
  gemstone::TemporaryDirectory runtime{"gemstone-runtime-XXXXXX"};
  std::string runtimePath = runtime.file("");
  gemstone_test::Environment runtimeDirectory{"XDG_RUNTIME_DIR", runtimePath.c_str()};
  gemstone_test::Environment device;
  gemstone_test::Environment target;
  gemstone_test::Environment libraryPath;
  gemstone_test::Environment preload;
  gemstone_test::Environment opencl;
  gemstone_test::Environment openclVendors;
  gemstone_test::Environment levelZero;
  gemstone_test::Environment dtif;
  gemstone_test::Environment rocmSmiLib;

public:
  explicit ToolEnvironment(const gemstone::DevicePreset &preset)
      : device(gemstone::environment::Device, std::string(preset.name).c_str()),
        target(gemstone::environment::TargetArch, std::string(preset.target).c_str()),
        libraryPath("LD_LIBRARY_PATH", toolLibraryPath().c_str()), preload("LD_PRELOAD", toolPreload().c_str()),
        opencl("OCL_ICD_FILENAMES", GEMSTONE_OPENCL_LIBRARY), openclVendors("OCL_ICD_VENDORS", GEMSTONE_OPENCL_LIBRARY),
        levelZero("ZE_ENABLE_ALT_DRIVERS", GEMSTONE_LEVEL_ZERO_LIBRARY), dtif("HSA_ENABLE_DTIF", "1"),
        rocmSmiLib("ROCM_SMI_LIB_PATH", GEMSTONE_TOOL_ROCM_SMI_LIB) {}
};

void requireVendorTool(const char *path) {
  if (path[0] != '\0') return;
  if (GEMSTONE_VENDOR_TOOLS_SUPPORTED) FAIL("vendor discovery tool is not configured");
  SKIP("the vendor discovery tools are x86_64 only");
}

std::string memoryKilobytes(const gemstone::DevicePreset &preset) { return std::to_string(preset.memoryBytes / 1024); }

std::string memoryMegabytes(const gemstone::DevicePreset &preset) { return std::to_string(preset.memoryBytes / (1024ULL * 1024ULL)); }

} // namespace

TEST_CASE("rocminfo reports the preset identity and capacity", "[tools][rocminfo]") {
  requireVendorTool(GEMSTONE_TOOL_ROCMINFO);
  const auto preset = radeon(amdPresetName());
  const ToolEnvironment environment(preset);
  const auto result = runTool(GEMSTONE_TOOL_ROCMINFO, {});
  INFO(result.output);
  REQUIRE((result.status == 0));
  REQUIRE_THAT(result.output, ContainsSubstring(std::string(preset.name)));
  REQUIRE_THAT(result.output, ContainsSubstring(gemstone::deviceHsaUuid(0)));
  REQUIRE_THAT(result.output, ContainsSubstring("Compute Unit:            " + std::to_string(preset.multiprocessors)));
  REQUIRE_THAT(result.output, ContainsSubstring("Max Clock Freq. (MHz):   " + std::to_string(preset.boostMhz)));
  REQUIRE_THAT(result.output, ContainsSubstring("Size:                    " + memoryKilobytes(preset)));
  REQUIRE_THAT(result.output, ContainsSubstring("Chip ID"));
  REQUIRE_THAT(result.output, ContainsSubstring(std::to_string(pci(preset).deviceId) + "(" + hexText(pci(preset).deviceId) + ")"));
}

TEST_CASE("clinfo reports the preset identity and capacity", "[tools][clinfo]") {
  requireVendorTool(GEMSTONE_TOOL_CLINFO);
  const auto preset = radeon();
  const ToolEnvironment environment(preset);
  const auto result = runTool(GEMSTONE_TOOL_CLINFO, {});
  INFO(result.output);
  REQUIRE((result.status == 0));
  REQUIRE_THAT(result.output, ContainsSubstring("Device Name                                     " + std::string(preset.name)));
  REQUIRE_THAT(result.output, ContainsSubstring("Device UUID                                     " + gemstone::deviceUuidText(0)));
  REQUIRE_THAT(result.output, ContainsSubstring("Device PCI bus info (KHR)                       PCI-E, " + gemstone::devicePciBusId(0)));
  REQUIRE_THAT(result.output,
               ContainsSubstring("Max compute units                               " + std::to_string(preset.multiprocessors)));
  REQUIRE_THAT(result.output,
               ContainsSubstring("Max clock frequency                             " + std::to_string(preset.boostMhz) + "MHz"));
  REQUIRE_THAT(result.output, ContainsSubstring("Global memory size                              " + std::to_string(preset.memoryBytes)));
}

TEST_CASE("vulkaninfo reports the preset identity and memory", "[tools][vulkaninfo]") {
  requireVendorTool(GEMSTONE_TOOL_VULKANINFO);
  const auto preset = radeon();
  const ToolEnvironment environment(preset);
  const auto summary = runTool(GEMSTONE_TOOL_VULKANINFO, {"--summary"});
  INFO(summary.output);
  REQUIRE((summary.status == 0));
  REQUIRE_THAT(summary.output, ContainsSubstring("deviceName         = " + std::string(preset.name)));
  REQUIRE_THAT(summary.output, ContainsSubstring("deviceUUID         = " + gemstone::deviceUuidText(0)));

  const auto full = runTool(GEMSTONE_TOOL_VULKANINFO, {});
  INFO(full.output);
  REQUIRE((full.status == 0));
  REQUIRE_THAT(full.output, ContainsSubstring("memoryHeaps[0]:"));
  REQUIRE_THAT(full.output, ContainsSubstring("size   = " + std::to_string(preset.memoryBytes)));
}

TEST_CASE("sycl-ls reports the preset identity", "[tools][sycl-ls]") {
  const char *const syclLs = GEMSTONE_TOOL_SYCL_LS;
  if (syclLs[0] == '\0') SKIP("sycl-ls is not configured");
  const auto preset = radeon();
  const ToolEnvironment environment(preset);
  // the Intel loader allocates with new and frees with free when ASan is preloaded
  const gemstone_test::Environment asanOptions("ASAN_OPTIONS", "detect_leaks=0:alloc_dealloc_mismatch=0");
  const auto result = runTool(syclLs, {"--verbose"});
  INFO(result.output);
  REQUIRE((result.status == 0));
  REQUIRE_THAT(result.output, ContainsSubstring("[level_zero:gpu][level_zero:0]"));
  REQUIRE_THAT(result.output, ContainsSubstring(std::string(preset.name)));
  REQUIRE_THAT(result.output, ContainsSubstring("UUID              : " + gemstone::deviceUuidText(0)));
}

TEST_CASE("nvidia-smi reports the preset identity and capacity", "[tools][nvidia-smi]") {
  requireVendorTool(GEMSTONE_TOOL_NVIDIA_SMI);
  const auto preset = nvidiaPreset();
  const ToolEnvironment environment(preset);
  const auto result = runTool(GEMSTONE_TOOL_NVIDIA_SMI, {});
  INFO(result.output);
  REQUIRE(result.status == 0);
  REQUIRE_THAT(result.output, ContainsSubstring(std::string(preset.name)));
  REQUIRE_THAT(result.output, ContainsSubstring(pciBusIdLong(0)));
  REQUIRE_THAT(result.output, ContainsSubstring(memoryMegabytes(preset) + "MiB"));
}

TEST_CASE("nvidia-smi -q reports product name, memory, and UUID", "[tools][nvidia-smi]") {
  requireVendorTool(GEMSTONE_TOOL_NVIDIA_SMI);
  const auto preset = nvidiaPreset();
  const ToolEnvironment environment(preset);
  const auto result = runTool(GEMSTONE_TOOL_NVIDIA_SMI, {"-q"});
  INFO(result.output);
  REQUIRE(result.status == 0);
  REQUIRE_THAT(result.output, ContainsSubstring("Product Name                          : " + std::string(preset.name)));
  REQUIRE_THAT(result.output, ContainsSubstring("Total                             : " + memoryMegabytes(preset) + " MiB"));
  REQUIRE_THAT(result.output, ContainsSubstring("GPU UUID                              : " + gemstone::deviceUuidText(0, "GPU-")));
  REQUIRE_THAT(result.output, ContainsSubstring("Bus Id                            : " + pciBusIdLong(0)));
}

TEST_CASE("nvidia-smi --query-gpu formats identity as CSV", "[tools][nvidia-smi]") {
  requireVendorTool(GEMSTONE_TOOL_NVIDIA_SMI);
  const auto preset = nvidiaPreset();
  const ToolEnvironment environment(preset);
  const auto result = runTool(GEMSTONE_TOOL_NVIDIA_SMI, {"--query-gpu=name,uuid,pci.bus_id,memory.total", "--format=csv,noheader,nounits"});
  INFO(result.output);
  REQUIRE(result.status == 0);
  REQUIRE_THAT(result.output, ContainsSubstring(std::string(preset.name)));
  REQUIRE_THAT(result.output, ContainsSubstring(gemstone::deviceUuidText(0, "GPU-")));
  REQUIRE_THAT(result.output, ContainsSubstring(pciBusIdLong(0)));
  REQUIRE_THAT(result.output, ContainsSubstring(memoryMegabytes(preset)));
}

TEST_CASE("nvtop draws the preset identity", "[tools][nvtop]") {
  requireVendorTool(GEMSTONE_TOOL_NVTOP);
  const auto preset = nvidiaPreset();
  const ToolEnvironment environment(preset);
  char memory[32];
  std::snprintf(memory, sizeof(memory), "%.3fGi", static_cast<double>(preset.memoryBytes) / (1024.0 * 1024.0 * 1024.0));
  const auto result =
      runTool("/bin/sh", {"-c", "TERM=xterm COLUMNS=200 LINES=50 timeout -s KILL 3 \"$0\" -C </dev/null 2>&1", GEMSTONE_TOOL_NVTOP});
  INFO(result.output);
  REQUIRE_THAT(result.output, ContainsSubstring("Device 0 [" + std::string(preset.name) + "]"));
  REQUIRE_THAT(result.output, ContainsSubstring(std::to_string(preset.boostMhz) + "MHz"));
  REQUIRE_THAT(result.output, ContainsSubstring(std::to_string(preset.memoryMTps / 2) + "MHz"));
  REQUIRE_THAT(result.output, ContainsSubstring("0.000Gi/" + std::string(memory) + "]"));
}

TEST_CASE("rocm-smi reports the preset identity and capacity", "[tools][rocm-smi]") {
  requireVendorTool(GEMSTONE_TOOL_ROCM_SMI);
  const auto preset = radeon(amdPresetName());
  const ToolEnvironment environment(preset);
  const auto result = runTool(GEMSTONE_TOOL_ROCM_SMI, {});
  INFO(result.output);
  REQUIRE(result.status == 0);
  REQUIRE_THAT(result.output, ContainsSubstring("0%"));
}

TEST_CASE("rocm-smi --showproductname --showbus --showuniqueid reports preset details", "[tools][rocm-smi]") {
  requireVendorTool(GEMSTONE_TOOL_ROCM_SMI);
  const auto preset = radeon(amdPresetName());
  const ToolEnvironment environment(preset);
  const auto result = runTool(GEMSTONE_TOOL_ROCM_SMI, {"--showproductname", "--showbus", "--showuniqueid"});
  INFO(result.output);
  REQUIRE(result.status == 0);
  REQUIRE_THAT(result.output, ContainsSubstring(std::string(preset.name)));
  REQUIRE_THAT(result.output, ContainsSubstring(gemstone::devicePciBusId(0)));
  REQUIRE_THAT(result.output, ContainsSubstring(std::string(preset.target)));
  REQUIRE_THAT(result.output, ContainsSubstring(uniqueIdText(0)));
  REQUIRE_THAT(result.output, ContainsSubstring("Card Model: \t\t" + hexText(pci(preset).deviceId)));
  REQUIRE_THAT(result.output, ContainsSubstring("Device Rev: \t\t" + hexText(revision(preset))));
  REQUIRE_THAT(result.output, ContainsSubstring("Card Vendor: \t\t" + std::string(pci(preset).vendorName)));
  REQUIRE_THAT(result.output, ContainsSubstring("Subsystem ID: \tN/A"));
}

TEST_CASE("rocm-smi --showclocks reports the preset PCIe link", "[tools][rocm-smi]") {
  requireVendorTool(GEMSTONE_TOOL_ROCM_SMI);
  const auto preset = radeon(amdPresetName());
  const ToolEnvironment environment(preset);
  const auto result = runTool(GEMSTONE_TOOL_ROCM_SMI, {"--showclocks"});
  INFO(result.output);
  REQUIRE(result.status == 0);
  char link[32];
  std::snprintf(link, sizeof(link), "%.1fGT/s x%d", static_cast<double>(gemstone::pcieSpeedMTs(pcie(preset).generation)) / 1000.0,
                pcie(preset).width);
  REQUIRE_THAT(result.output, ContainsSubstring(link));
}

TEST_CASE("amd-smi list reports the preset identity", "[tools][amd-smi]") {
  requireVendorTool(GEMSTONE_TOOL_AMD_SMI);
  const auto preset = radeon(amdPresetName());
  const ToolEnvironment environment(preset);
  const auto result = runTool(GEMSTONE_TOOL_AMD_SMI, {"list"});
  INFO(result.output);
  REQUIRE(result.status == 0);
  REQUIRE_THAT(result.output, ContainsSubstring(gemstone::devicePciBusId(0)));
  REQUIRE_THAT(result.output, ContainsSubstring(gemstone::deviceUuidText(0)));
}

TEST_CASE("amd-smi static reports market name and capacity", "[tools][amd-smi]") {
  requireVendorTool(GEMSTONE_TOOL_AMD_SMI);
  const auto preset = radeon(amdPresetName());
  const ToolEnvironment environment(preset);
  const auto result = runTool(GEMSTONE_TOOL_AMD_SMI, {"static"});
  INFO(result.output);
  REQUIRE(result.status == 0);
  REQUIRE_THAT(result.output, ContainsSubstring(std::string(preset.name)));
  REQUIRE_THAT(result.output, ContainsSubstring(std::to_string(preset.multiprocessors)));
  REQUIRE_THAT(result.output, ContainsSubstring(std::string(preset.target)));
  REQUIRE_THAT(result.output, ContainsSubstring(memoryMegabytes(preset) + " MB"));
  REQUIRE_THAT(result.output, ContainsSubstring("BIT_WIDTH: " + std::to_string(preset.busWidthBits)));
  REQUIRE_THAT(result.output, ContainsSubstring("MARKET_NAME: " + std::string(preset.name)));
  REQUIRE_THAT(result.output, ContainsSubstring("VENDOR_ID: 0x1002"));
  REQUIRE_THAT(result.output, ContainsSubstring("DEVICE_ID: " + hexText(pci(preset).deviceId)));
  REQUIRE_THAT(result.output, ContainsSubstring("REV_ID: " + hexText(revision(preset))));
  REQUIRE_THAT(result.output, ContainsSubstring("SUBSYSTEM_ID: N/A"));
  REQUIRE_THAT(result.output, ContainsSubstring("TYPE: GDDR6"));
  REQUIRE_THAT(result.output, ContainsSubstring("MAX_PCIE_WIDTH: " + std::to_string(pcie(preset).width)));
  REQUIRE_THAT(result.output,
               ContainsSubstring("MAX_PCIE_SPEED: " + std::to_string(gemstone::pcieSpeedMTs(pcie(preset).generation) / 1000) + " GT/s"));
  REQUIRE_THAT(result.output, ContainsSubstring("PCIE_INTERFACE_VERSION: Gen " + std::to_string(pcie(preset).generation)));
}

TEST_CASE("xpu-smi discovery reports the preset identity and capacity", "[tools][xpu-smi]") {
  requireVendorTool(GEMSTONE_TOOL_XPU_SMI);
  const auto preset = radeon();
  const ToolEnvironment environment(preset);
  const auto result = runTool(GEMSTONE_TOOL_XPU_SMI, {"discovery", "-d", "0"});
  INFO(result.output);
  REQUIRE(result.status == 0);
  REQUIRE_THAT(result.output, ContainsSubstring(std::string(preset.name)));
  REQUIRE_THAT(result.output, ContainsSubstring("PCI BDF Address: " + gemstone::devicePciBusId(0)));
  REQUIRE_THAT(result.output, ContainsSubstring("SOC UUID: " + reversedUuidText(0)));
  REQUIRE_THAT(result.output, ContainsSubstring("Serial Number: " + gemstone::deviceUuidText(0)));
  REQUIRE_THAT(result.output, ContainsSubstring("Core Clock Rate: " + std::to_string(preset.boostMhz) + " MHz"));
  REQUIRE_THAT(result.output, ContainsSubstring("Memory Physical Size: " + memoryMegabytes(preset)));
  REQUIRE_THAT(result.output, ContainsSubstring("Memory Bus Width: " + std::to_string(preset.busWidthBits)));
}

#ifdef __linux__
TEST_CASE("xpu-smi lists the process that holds Level Zero memory", "[tools][xpu-smi]") {
  requireVendorTool(GEMSTONE_TOOL_XPU_SMI);
  const auto preset = radeon();
  const ToolEnvironment environment(preset);
  const gemstone_test::Holder holder(GEMSTONE_SESSION_HOLDER, "hold Level Zero memory");
  const auto processes = runTool(GEMSTONE_TOOL_XPU_SMI, {"ps"});
  INFO(processes.output);
  REQUIRE(processes.status == 0);
  REQUIRE_THAT(processes.output, ContainsSubstring(std::to_string(holder.pid())));
  REQUIRE_THAT(processes.output, ContainsSubstring(" " + std::to_string(holder.held() >> 10)));
  const auto statistics = runTool(GEMSTONE_TOOL_XPU_SMI, {"stats", "-d", "0"});
  INFO(statistics.output);
  REQUIRE(statistics.status == 0);
  REQUIRE_THAT(statistics.output, ContainsSubstring("avg: " + std::to_string(holder.held() >> 20)));
}

TEST_CASE("nvidia-smi lists the process that holds device memory", "[tools][nvidia-smi]") {
  requireVendorTool(GEMSTONE_TOOL_NVIDIA_SMI);
  const auto preset = nvidiaPreset();
  const ToolEnvironment environment(preset);
  const std::vector<std::string> used{"--query-gpu=memory.used", "--format=csv,noheader,nounits"};
  const std::vector<std::string> apps{"--query-compute-apps=pid,used_memory,name", "--format=csv,noheader"};
  {
    const gemstone_test::Holder holder(GEMSTONE_SESSION_HOLDER, "hold CUDA memory");
    const auto megabytes = std::to_string(holder.held() >> 20);
    const auto pid = std::to_string(holder.pid());
    const auto table = runTool(GEMSTONE_TOOL_NVIDIA_SMI, {});
    INFO(table.output);
    REQUIRE(table.status == 0);
    REQUIRE_THAT(table.output, ContainsSubstring(" " + megabytes + "MiB /"));
    REQUIRE_THAT(table.output, ContainsSubstring(" " + memoryMegabytes(preset) + "MiB"));
    REQUIRE_THAT(table.output, ContainsSubstring(" " + pid + " "));
    const auto listed = runTool(GEMSTONE_TOOL_NVIDIA_SMI, apps);
    INFO(listed.output);
    REQUIRE(listed.status == 0);
    REQUIRE_THAT(listed.output, ContainsSubstring(std::string(pid).append(", ").append(megabytes).append(" MiB, ")));
    REQUIRE_THAT(listed.output, ContainsSubstring("gemstone_session_memory_test"));
    const auto detailed = runTool(GEMSTONE_TOOL_NVIDIA_SMI, {"-q", "-d", "PIDS"});
    INFO(detailed.output);
    REQUIRE(detailed.status == 0);
    REQUIRE_THAT(detailed.output, ContainsSubstring("Process ID                        : " + pid));
    REQUIRE_THAT(detailed.output, ContainsSubstring("Used GPU Memory               : " + megabytes + " MiB"));
  }
  const auto empty = runTool(GEMSTONE_TOOL_NVIDIA_SMI, {});
  INFO(empty.output);
  REQUIRE_THAT(empty.output, ContainsSubstring("No running processes found"));
  const auto idle = runTool(GEMSTONE_TOOL_NVIDIA_SMI, used);
  INFO(idle.output);
  REQUIRE(idle.status == 0);
  REQUIRE(idle.output == "0\n");
  const auto listed = runTool(GEMSTONE_TOOL_NVIDIA_SMI, apps);
  INFO(listed.output);
  REQUIRE(listed.status == 0);
  REQUIRE(listed.output.empty());
}

TEST_CASE("rocm-smi lists the process that holds device memory", "[tools][rocm-smi]") {
  requireVendorTool(GEMSTONE_TOOL_ROCM_SMI);
  const auto preset = radeon();
  const ToolEnvironment environment(preset);
  const std::vector<std::string> arguments{"--showmeminfo", "vram", "--showpids"};
  {
    const gemstone_test::Holder holder(GEMSTONE_SESSION_HOLDER, "hold HIP memory");
    const auto result = runTool(GEMSTONE_TOOL_ROCM_SMI, arguments);
    INFO(result.output);
    REQUIRE(result.status == 0);
    REQUIRE_THAT(result.output, ContainsSubstring("VRAM Total Used Memory (B): " + std::to_string(holder.held())));
    REQUIRE_THAT(result.output, ContainsSubstring("\n" + std::to_string(holder.pid())));
  }
  const auto idle = runTool(GEMSTONE_TOOL_ROCM_SMI, arguments);
  INFO(idle.output);
  REQUIRE(idle.status == 0);
  REQUIRE_THAT(idle.output, ContainsSubstring("VRAM Total Used Memory (B): 0"));
  REQUIRE_THAT(idle.output, ContainsSubstring("No KFD PIDs currently running"));
}

TEST_CASE("amd-smi lists the process that holds device memory", "[tools][amd-smi]") {
  requireVendorTool(GEMSTONE_TOOL_AMD_SMI);
  const auto preset = radeon();
  const ToolEnvironment environment(preset);
  const gemstone_test::Holder holder(GEMSTONE_SESSION_HOLDER, "hold HIP memory");
  const auto result = runTool(GEMSTONE_TOOL_AMD_SMI, {"process"});
  INFO(result.output);
  REQUIRE(result.status == 0);
  REQUIRE_THAT(result.output, ContainsSubstring("PID: " + std::to_string(holder.pid())));
  REQUIRE_THAT(result.output, ContainsSubstring("gemstone_session_memory_test"));
}
#endif

TEST_CASE("AMD tools agree on the device unique ID", "[tools][rocminfo][rocm-smi][amd-smi]") {
  requireVendorTool(GEMSTONE_TOOL_ROCMINFO);
  requireVendorTool(GEMSTONE_TOOL_ROCM_SMI);
  requireVendorTool(GEMSTONE_TOOL_AMD_SMI);
  const auto preset = radeon(amdPresetName());
  const ToolEnvironment environment(preset);
  const auto rocminfo = runTool(GEMSTONE_TOOL_ROCMINFO, {});
  INFO(rocminfo.output);
  REQUIRE(rocminfo.status == 0);
  const auto rocmSmi = runTool(GEMSTONE_TOOL_ROCM_SMI, {"--showuniqueid"});
  INFO(rocmSmi.output);
  REQUIRE(rocmSmi.status == 0);
  const auto amdSmi = runTool(GEMSTONE_TOOL_AMD_SMI, {"static"});
  INFO(amdSmi.output);
  REQUIRE(amdSmi.status == 0);
  const auto expected = uniqueIdHex(0);
  REQUIRE_THAT(rocminfo.output, ContainsSubstring("GPU-" + expected));
  REQUIRE_THAT(rocmSmi.output, ContainsSubstring("Unique ID: 0x" + expected));
  REQUIRE_THAT(amdSmi.output, ContainsSubstring("ASIC_SERIAL: 0x" + upperHex(expected)));
}
