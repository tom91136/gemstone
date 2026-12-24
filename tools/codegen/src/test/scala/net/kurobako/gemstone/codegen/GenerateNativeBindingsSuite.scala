package net.kurobako.gemstone.codegen

import NativeAPIs.*
import java.nio.file.Files
import java.nio.file.Path
import manifest.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.files.*

class GenerateNativeBindingsSuite extends Suite {
  private val complete = NativeAPIs.platforms.map(_.copy(coverage = Coverage.Complete, boundary = None))

  private def generate(input: Path, output: Path, platforms: Vector[Platform] = complete): Unit =
    GenerateNativeBindings.generate(output, input, platforms)

  private def partial(coverage: Coverage.Partial, boundary: Option[Boundary] = None): Vector[Platform] =
    complete.map(platform =>
      if (platform.name == "cuda") platform.copy(coverage = coverage, boundary = boundary) else platform
    )

  test("native signatures and dispatch holes follow a small independent manifest") {
    val input = manifest()
    surface(input, "cuda-driver")("functions") = ujson.Arr(
      function("zeta", "int", "int (const char *, void (*)(int, int))", "const char *", "void (*)(int, int)"),
      function("alpha", "void", "void (void)")
    )
    fixture(input) { (manifest, output) =>
      generate(manifest, output)
      val files  = snapshot(output)
      val header = files("cuda/gemstone_cuda_api.h")
      assert(header.contains("extern int zeta(const char *, void (*)(int, int)) GEMSTONE_PUBLIC_API;"), header)
      assert(header.indexOf("alpha(") < header.indexOf("zeta("))
      assertEquals(
        files.keySet.filter(_.startsWith("cuda/")),
        Set("cuda/gemstone_cuda_api.h", "cuda/gemstone_cuda_impl.cpp")
      )
      assert(files(
        "cuda/gemstone_cuda_impl.cpp"
      ).contains("reinterpret_cast<void (*)()>(static_cast<int (*)(const char *, void (*)(int, int))>(&zeta)),"))
      val dispatch = files("opencl/gemstone_opencl_dispatch.hpp")
      assert(dispatch.contains("dispatch.clFixture = &clFixture;"))
      assert(dispatch.contains("dispatch.clAbsent = nullptr;"))
      generate(manifest, output)
      assertEquals(snapshot(output), files)
    }
  }

  test("entry point revisions become a name-sorted history padded to the longest revision list") {
    val input = manifest()
    surface(input, "cuda-driver")("entryPoints") = ujson.Arr(
      ujson.Obj("name" -> "cuZeta", "versions"  -> ujson.Arr(2000, 3020, 11040)),
      ujson.Obj("name" -> "cuAlpha", "versions" -> ujson.Arr(8000))
    )
    fixture(input) { (manifest, output) =>
      generate(manifest, output)
      val history = snapshot(output)("cuda/gemstone_cuda_entry_points.hpp")
      for (
        expected <- Vector(
          "namespace gemstone::cuda {",
          "std::array<int, 3> revisions;",
          "EntryPointHistory{\"cuAlpha\", {8000}},\n    EntryPointHistory{\"cuZeta\", {2000, 3020, 11040}},"
        )
      ) assert(history.contains(expected), history)
      assert(!snapshot(output).keySet.exists(_.startsWith("hip/gemstone_hip_entry_points")))
    }
  }

  test("binding cleanup removes stale owned files while preserving other generators") {
    fixture(manifest()) { (manifest, output) =>
      val stale       = write(output, "cuda/obsolete.hpp", "old binding")
      val rpc         = write(output, "rpc/client.hpp", "RPC generator output")
      val environment = write(output, "environment_keys.hpp", "environment generator output")
      generate(manifest, output)
      assert(!Files.exists(stale))
      assertEquals(Files.readString(rpc), "RPC generator output")
      assertEquals(Files.readString(environment), "environment generator output")
    }
  }

  test("merged surfaces declare identical functions once and reject conflicting ones") {
    val input = manifest()
    surface(input, "cuda-runtime")("functions") = ujson.Arr(function("fixture", "int", "int (void)"))
    fixture(input) { (manifest, output) =>
      generate(manifest, output)
      assertEquals("extern int fixture\\(".r.findAllIn(snapshot(output)("cuda/gemstone_cuda_api.h")).size, 1)
    }
    surface(input, "cuda-runtime")("functions") = ujson.Arr(function("fixture", "void", "void (void)"))
    fixture(input) { (manifest, output) =>
      val error = intercept[IllegalArgumentException](generate(manifest, output))
      assert(error.getMessage.contains("fixture"), error.getMessage)
      assert(!Files.exists(output))
    }
  }

  test("late failures and a missing dispatch table preserve existing output") {
    val input = manifest()
    fixture(input) { (manifest, output) =>
      generate(manifest, output)
      val before = snapshot(output)
      surface(input, "vulkan")("functions") =
        ujson.Arr(function("fixture", "int", "int (void)"), function("fixture", "void", "void (void)"))
      Files.writeString(manifest, input.toString)
      val _ = intercept[IllegalArgumentException](generate(manifest, output))
      assertEquals(snapshot(output), before)
      surface(input, "vulkan")("functions") = ujson.Arr(function("fixture", "int", "int (void)"))
      surface(input, "opencl")("dispatchTable") = ujson.Null
      Files.writeString(manifest, input.toString)
      val error = intercept[IllegalArgumentException](generate(manifest, output))
      assert(error.getMessage.contains("_cl_icd_dispatch"), error.getMessage)
      assertEquals(snapshot(output), before)
    }
  }

  test("unimplemented functions alias a status stub or receive a default body") {
    val input = manifest()
    surface(input, "cuda-driver")("functions") = ujson.Arr(
      function("cuDone", "CUresult", "CUresult (int)", "int"),
      function("cuMissing", "CUresult", "CUresult (int)", "int"),
      function("cuName", "const char *", "const char *(int)", "int"),
      function("cuCreate", "CUhandle", "CUhandle (int, CUresult *)", "int", "CUresult *"),
      function("cuNotify", "void", "void (void *)", "void *")
    )
    surface(input, "cuda-runtime")("functions") =
      ujson.Arr(function("cudaMissing", "cudaError_t", "cudaError_t (void)"))
    val statuses = Vector(Status("CUresult", "DRIVER", "driverStub"), Status("cudaError_t", "RUNTIME", "runtimeStub"))
    fixture(input) { (manifest, output) =>
      generate(
        manifest,
        output,
        partial(Coverage.Partial(statuses, Set("cuDone"), Vector("cuOld" -> "decltype(cuDone)")))
      )
      val source = snapshot(output)("cuda/gemstone_cuda_unsupported.cpp")
      for (
        expected <- Vector(
          "GEMSTONE_INTERNAL_API CUresult driverStub() { return DRIVER; }",
          "GEMSTONE_INTERNAL_API cudaError_t runtimeStub() { return RUNTIME; }",
          "GEMSTONE_UNSUPPORTED(cuMissing, driverStub)",
          "GEMSTONE_UNSUPPORTED(cudaMissing, runtimeStub)",
          "GEMSTONE_UNSUPPORTED_AS(decltype(cuDone), cuOld, driverStub)",
          "const char * cuName(int) { return \"unsupported\"; }",
          "CUhandle cuCreate(int, CUresult *error) { if (error) *error = DRIVER; return {}; }",
          "void cuNotify(void *) { }"
        )
      ) assert(source.contains(expected), source)
      assert(!source.contains("cuDone,"), source)
      generate(manifest, output, partial(Coverage.Partial(statuses, Set("cuDone"), erased = true)))
      assert(snapshot(output)("cuda/gemstone_cuda_unsupported.cpp").contains(
        "GEMSTONE_UNSUPPORTED_AS(CUresult(), cuMissing, driverStub)"
      ))
      val error = intercept[IllegalArgumentException](
        generate(manifest, output, partial(Coverage.Partial(statuses, Set("cuDone", "cuRemoved"))))
      )
      assert(error.getMessage.contains("cuRemoved"), error.getMessage)
    }
  }

  private val boundaryFunctions = ujson.Arr(
    function("cuDone", "CUresult", "CUresult (int)", "int"),
    function("cuStub", "CUresult", "CUresult (int)", "int"),
    function("cuName", "const char *", "const char *(int)", "int"),
    function("cuCreate", "CUhandle", "CUhandle (int, CUresult *)", "int", "CUresult *"),
    function("cuPick", "void *", "void *(int)", "int"),
    function("cuCallback", "CUresult", "CUresult (void (*)(int), int)", "void (*)(int)", "int"),
    function("cuNotify", "void", "void (void *)", "void *"),
    function("cuCount", "unsigned int", "unsigned int (void)")
  )
  private val boundaryStatuses = Vector(Status("CUresult", "DRIVER", "driverStub"))
  private val implemented      =
    Set("cuDone", "cuName", "cuCreate", "cuPick", "cuCallback", "cuNotify", "cuCount")
  private def policy(aliases: Vector[(String, String)] = Vector("cuAlias" -> "cuDone")) = Boundary(
    Vector(Failure("CUresult", "OOM", "UNKNOWN")),
    aliases = aliases,
    extras = Vector(Extra.of("CUresult cuLegacy(unsigned *, CUdevice)")),
    leading = Vector("#define LEGACY 1")
  )

  test("functions only a foreign surface declares are status stubs, on Windows alone for Windows headers") {
    val input                              = manifest()
    def cuda(name: String)                 = function(name, "CUresult", "CUresult (int)", "int")
    def declare(name: String*)(to: String) = surface(input, to)("functions") = ujson.Arr.from(name.map(cuda))
    declare("cuDone")("cuda-driver")
    declare("cuDone", "cuGLInit", "cuLegacy")("cuda-driver-interop")
    declare("cuD3D11GetDevice", "cuGLInit", "cuWGLGetDevice")("cuda-driver-windows")
    fixture(input) { (manifest, output) =>
      val coverage: Coverage.Partial = Coverage.Partial(boundaryStatuses, Set("cuDone"))
      generate(manifest, output, partial(coverage, Some(policy(Vector.empty))))
      val files = snapshot(output)
      val stubs = files("cuda/gemstone_cuda_unsupported.cpp")
      for (
        expected <- Vector(
          "GEMSTONE_UNSUPPORTED_AS(CUresult(), cuGLInit, driverStub)",
          "GEMSTONE_UNSUPPORTED_WINDOWS_AS(CUresult(), cuD3D11GetDevice, driverStub)",
          "GEMSTONE_UNSUPPORTED_WINDOWS_AS(CUresult(), cuWGLGetDevice, driverStub)"
        )
      ) assert(stubs.contains(expected), stubs)
      assert(!stubs.contains("cuLegacy") && !stubs.contains("cuDone"), stubs)
      val exports = files("cuda/gemstone_cuda_exports.txt").linesIterator.toSet
      for (
        expected <- Vector(
          "cuGLInit\tstub",
          "cuD3D11GetDevice\twindows",
          "cuWGLGetDevice\twindows",
          "cuLegacy\tboundary"
        )
      ) assert(exports(expected), exports)
      val header = files("cuda/gemstone_cuda_api.h")
      assert(!header.contains("cuGLInit") && !header.contains("cuD3D11GetDevice"), header)
      assert(!header.contains("cudaGL.h") && !header.contains("_WIN32"), header)
    }
  }

  test("each dispatch table of a bounded facade gets a guard over its function pointers") {
    val input = manifest()
    surface(input, "level-zero-ddi")("dispatchTables") = ujson.Arr(
      ujson.Obj(
        "name"   -> "_ze_probe_dditable_t",
        "fields" -> ujson.Arr(
          ujson.Obj("name" -> "pfnRun", "cType"  -> "x"),
          ujson.Obj("name" -> "pfnStop", "cType" -> "x")
        )
      )
    )
    fixture(input) { (manifest, output) =>
      val platforms = complete.map(platform =>
        if (platform.name == "levelzero")
          platform.copy(boundary = NativeAPIs.platforms.find(_.name == "levelzero").flatMap(_.boundary))
        else platform
      )
      generate(manifest, output, platforms)
      val files  = snapshot(output)
      val guards = files("levelzero/gemstone_levelzero_guards.hpp")
      assert(guards.contains("inline void guard(ze_probe_dditable_t *table) noexcept {"), guards)
      assert(
        guards.contains(
          "guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_probe_dditable_t::pfnRun>(table);"
        ),
        guards
      )
      assert(files("levelzero/gemstone_levelzero_boundaries.h").contains("#include \"gemstone_levelzero_guards.hpp\""))
      assert(
        files("levelzero/gemstone_levelzero_fault_cases.hpp").contains("Case{.name = \"ze_probe_dditable_t.pfnStop\"")
      )
    }
  }

  test("a library function reports failure through errno under its own symbol") {
    val input = manifest()
    surface(input, "cuda-driver")("functions") = boundaryFunctions
    val libc = policy().copy(extras =
      Vector(Extra.libc("int cuOpen(const char *, int, ...)"), Extra.libc("int cuStat(const char *)", Some("stat")))
    )
    fixture(input) { (manifest, output) =>
      generate(manifest, output, partial(Coverage.Partial(boundaryStatuses, implemented), Some(libc)))
      val files   = snapshot(output)
      val names   = files("cuda/gemstone_cuda_impl_names.h")
      val headers = files("cuda/gemstone_cuda_boundaries.h")
      val source  = files("cuda/gemstone_cuda_boundaries.cpp")
      assert(
        names.contains("int cuOpen(const char *, int, ...) __asm__(GEMSTONE_ASM_PREFIX \"gemstone_impl_cuOpen\");"),
        names
      )
      assert(names.contains("int cuStat(const char *) __asm__(GEMSTONE_ASM_PREFIX \"gemstone_impl_stat\");"), names)
      assert(
        headers.contains(
          "gemstone_boundary_cuOpen(const char *, int, ...) noexcept __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_LIBC_PREFIX \"cuOpen\")"
        ),
        headers
      )
      assert(
        headers.contains(
          "gemstone_boundary_stat(const char *) noexcept __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_LIBC_PREFIX \"stat\")"
        ),
        headers
      )
      assert(source.contains("va_start(arguments, p1);"), source)
      assert(
        source.contains(
          "try { return cuOpen(p0, p1, p2); } catch (const std::bad_alloc &) { errno = ENOMEM; return -1; }"
        ),
        source
      )
      assert(
        source.contains("try { return cuStat(p0); } catch (const std::bad_alloc &) { errno = ENOMEM; return -1; }"),
        source
      )
      assert(files("cuda/gemstone_cuda_exports.txt").contains("stat\tlibc"), files("cuda/gemstone_cuda_exports.txt"))
      assert(files(
        "cuda/gemstone_cuda_faults.cpp"
      ).contains("__asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LIBC_LABEL \"stat\")"))
    }
  }

  test("a renamed function takes a macro in place of an asm label") {
    val input = manifest()
    surface(input, "cuda-driver")("functions") = boundaryFunctions
    fixture(input) { (manifest, output) =>
      generate(
        manifest,
        output,
        partial(Coverage.Partial(boundaryStatuses, implemented), Some(policy().copy(renamed = Vector("cuName"))))
      )
      val files  = snapshot(output)
      val names  = files("cuda/gemstone_cuda_impl_names.h")
      val faults = files("cuda/gemstone_cuda_faults.cpp")
      assert(names.contains("#define cuName gemstone_impl_cuName"), names)
      assert(!names.contains("const char *cuName"), names)
      assert(names.contains("CUresult cuDone(int) __asm__(GEMSTONE_ASM_PREFIX \"gemstone_impl_cuDone\");"), names)
      assert(faults.contains("#define cuName gemstone_impl_cuName"), faults)
    }
  }

  test("the boundary defines each exported name over a labelled implementation") {
    val input = manifest()
    surface(input, "cuda-driver")("functions") = boundaryFunctions
    fixture(input) { (manifest, output) =>
      generate(manifest, output, partial(Coverage.Partial(boundaryStatuses, implemented), Some(policy())))
      val files = snapshot(output)
      val names = files("cuda/gemstone_cuda_impl_names.h")
      for (
        expected <- Vector(
          "#define LEGACY 1",
          "CUresult cuDone(int) __asm__(GEMSTONE_ASM_PREFIX \"gemstone_impl_cuDone\");",
          "CUresult cuCallback(void (*)(int), int) __asm__(GEMSTONE_ASM_PREFIX \"gemstone_impl_cuCallback\");",
          "CUresult cuLegacy(unsigned *, CUdevice) __asm__(GEMSTONE_ASM_PREFIX \"gemstone_impl_cuLegacy\");"
        )
      ) assert(names.contains(expected), names)
      assert(!names.contains("cuAlias") && !names.contains("cuStub"), names)
      val declarations = files("cuda/gemstone_cuda_boundaries.h")
      assert(
        declarations.contains(
          "CUresult gemstone_boundary_cuDone(int) noexcept __asm__(GEMSTONE_ASM_PREFIX \"cuDone\") GEMSTONE_PUBLIC_API;"
        ),
        declarations
      )
      assert(
        declarations.contains(
          "decltype(gemstone_boundary_cuDone) gemstone_boundary_cuAlias __asm__(GEMSTONE_ASM_PREFIX \"cuAlias\") GEMSTONE_PUBLIC_API;"
        ),
        declarations
      )
      val source = files("cuda/gemstone_cuda_boundaries.cpp")
      for (
        expected <- Vector(
          "CUresult gemstone_boundary_cuDone(int p0) noexcept {\n  try { return cuDone(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(OOM, UNKNOWN); }",
          "const char *gemstone_boundary_cuName(int p0) noexcept {\n  try { return cuName(p0); } catch (...) { return gemstone::boundary::UnknownFailureText; }",
          "CUhandle gemstone_boundary_cuCreate(int p0, CUresult * p1) noexcept {",
          "if (p1) *p1 = code;",
          "void *gemstone_boundary_cuPick(int p0) noexcept {\n  try { return cuPick(p0); } catch (...) { return {}; }",
          "CUresult gemstone_boundary_cuCallback(void (*p0)(int), int p1) noexcept {",
          "try { cuNotify(p0); } catch (...) { gemstone::boundary::unreportable(); }",
          "try { return cuCount(); } catch (...) { gemstone::boundary::unreportable(); }",
          "GEMSTONE_BOUNDARY_ALIAS(gemstone_boundary_cuDone, gemstone_boundary_cuAlias, cuAlias, cuDone);"
        )
      ) assert(source.contains(expected), source)
      assertEquals(
        files("cuda/gemstone_cuda_exports.txt").linesIterator.filterNot(_.startsWith("#")).toVector,
        Vector(
          "cuAlias\talias",
          "cuCallback\tboundary",
          "cuCount\tboundary",
          "cuCreate\tboundary",
          "cuDone\tboundary",
          "cuLegacy\tboundary",
          "cuName\tboundary",
          "cuNotify\tboundary",
          "cuPick\tboundary",
          "cuStub\tstub",
          "fixture\tstub"
        )
      )
      val cases = files("cuda/gemstone_cuda_fault_cases.hpp")
      for (
        expected <- Vector(
          "Case{.name = \"cuDone\", .kind = Kind::Status, .check = [](bool outOfMemory) { return gemstone_boundary_cuDone(zero<int>()) == (outOfMemory ? OOM : UNKNOWN); }},",
          "Case{.name = \"cuCreate\", .kind = Kind::Handle,",
          "&code",
          "Case{.name = \"cuNotify\", .kind = Kind::Terminating,"
        )
      ) assert(cases.contains(expected), cases)
      val faults = files("cuda/gemstone_cuda_faults.cpp")
      assert(faults.contains("__asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL \"cuDone\");"), faults)
      assert(!faults.contains("cuAlias"), faults)
    }
  }

  test("the dispatch table of a bounded facade takes the boundary and keeps unsupported functions") {
    val input = manifest()
    surface(input, "opencl")("functions") = ujson.Arr(
      function("clFixture", "int", "int (void)"),
      function("clStub", "int", "int (void)")
    )
    surface(input, "opencl")("dispatchTable")("fields") = ujson.Arr(
      ujson.Obj("name" -> "clFixture", "cType" -> "int (*)(void)"),
      ujson.Obj("name" -> "clStub", "cType"    -> "int (*)(void)")
    )
    val platforms = complete.map { platform =>
      if (platform.name == "opencl")
        platform.copy(
          coverage = Coverage.Partial(Vector(Status("int", "NOT_SUPPORTED", "stub")), Set("clFixture")),
          boundary = Some(Boundary(Vector(Failure("int", "OOM", "UNKNOWN"))))
        )
      else platform
    }
    fixture(input) { (manifest, output) =>
      generate(manifest, output, platforms)
      val dispatch = snapshot(output)("opencl/gemstone_opencl_dispatch.hpp")
      assert(dispatch.contains("dispatch.clFixture = &gemstone_boundary_clFixture;"), dispatch)
      assert(dispatch.contains("dispatch.clStub = &clStub;"), dispatch)
      assert(dispatch.contains("#include \"gemstone_opencl_boundaries.h\""), dispatch)
    }
  }

  test("an alias must target a hand-written definition and may not shadow another export") {
    val input = manifest()
    surface(input, "cuda-driver")("functions") = boundaryFunctions
    fixture(input) { (manifest, output) =>
      val coverage: Coverage.Partial = Coverage.Partial(boundaryStatuses, implemented)
      val missing                    = intercept[IllegalArgumentException](
        generate(manifest, output, partial(coverage, Some(policy(Vector("cuAlias" -> "cuAbsent")))))
      )
      assert(missing.getMessage.contains("cuAbsent"), missing.getMessage)
      val shadowing = intercept[IllegalArgumentException](
        generate(manifest, output, partial(coverage, Some(policy(Vector("cuStub" -> "cuDone")))))
      )
      assert(shadowing.getMessage.contains("cuStub"), shadowing.getMessage)
    }
  }

  test("a function handed out by address is guarded with the failure code of its result type") {
    val input = manifest()
    surface(input, "cuda-driver")("functions") = boundaryFunctions
    val handedOut = policy().copy(
      failures = Vector(Failure("CUresult", "OOM", "UNKNOWN"), Failure("cudaError_t", "RT_OOM", "RT_UNKNOWN")),
      handedOut = Vector(Extra.of("CUresult cudartLoad(CUmodule *, const void *, unsigned)"))
    )
    fixture(input) { (manifest, output) =>
      val coverage: Coverage.Partial = Coverage.Partial(boundaryStatuses, implemented)
      generate(manifest, output, partial(coverage, Some(handedOut)))
      val files  = snapshot(output)
      val guards = files("cuda/gemstone_cuda_guards.hpp")
      assert(
        guards.contains(
          "if constexpr (std::is_same_v<Result, CUresult>) return guardedFunction<OOM, UNKNOWN, Function>();"
        ),
        guards
      )
      assert(
        guards.contains(
          "else if constexpr (std::is_same_v<Result, cudaError_t>) return guardedFunction<RT_OOM, RT_UNKNOWN, Function>();"
        ),
        guards
      )
      assert(files("cuda/gemstone_cuda_boundaries.h").contains("#include \"gemstone_cuda_guards.hpp\""))
      assert(!files("cuda/gemstone_cuda_exports.txt").contains("cudartLoad"))
      val cases = files("cuda/gemstone_cuda_fault_cases.hpp")
      for (
        expected <- Vector(
          "Case{.name = \"cudartLoad\", .kind = Kind::Status",
          "using Pfn = CUresult (*)(CUmodule *, const void *, unsigned);",
          "gemstone::boundary::guarded<&Throwing<Pfn>::call>()",
          "handedOutReports<OOM, UNKNOWN>(outOfMemory, function)"
        )
      ) assert(cases.contains(expected), cases)
      val unknown = intercept[IllegalArgumentException](
        generate(
          manifest,
          output,
          partial(coverage, Some(handedOut.copy(handedOut = Vector(Extra.of("int cudartOther(void *)")))))
        )
      )
      assert(unknown.getMessage.contains("cudartOther"), unknown.getMessage)
    }
  }

  test("a void Vulkan wrapper under a status policy returns no value on any failure") {
    import VulkanAdapter.Policy.*
    val function = upickle.default.read[GenerateOfficialAPIManifest.Function](
      ujson.Obj(
        "name"         -> "vkProbe",
        "returnType"   -> "void",
        "functionType" -> "void (VkDevice)",
        "parameters"   -> ujson.Arr("VkDevice")
      )
    )
    for (policy <- Vector(Global, Device, CommandResult)) {
      val wrapper = VulkanAdapter.boundary(function, policy)
      assert(wrapper.contains("catch (const std::bad_alloc &) {  } catch (...) {  }"), wrapper)
      assert(!wrapper.contains("return VK_"), wrapper)
    }
    val status = upickle.default.read[GenerateOfficialAPIManifest.Function](
      ujson.Obj(
        "name"         -> "vkProbeStatus",
        "returnType"   -> "VkResult",
        "functionType" -> "VkResult (VkDevice)",
        "parameters"   -> ujson.Arr("VkDevice")
      )
    )
    val wrapper = VulkanAdapter.boundary(status, Device)
    assert(
      wrapper.contains("return VK_ERROR_OUT_OF_HOST_MEMORY;") && wrapper.contains("return VK_ERROR_UNKNOWN;"),
      wrapper
    )
  }
}
