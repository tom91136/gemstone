package net.kurobako.gemstone.codegen

import GenerateCuptiCallbacks.Instrumentation
import GenerateOfficialAPIManifest.Function
import NativeAPIs.*
import net.kurobako.gemstone.testing.*

class NativeBoundarySuite extends Suite {

  private val functions = Vector(
    Function("cuFirst", "CUresult", "CUresult (int)", Vector("int")),
    Function("cuSecond", "CUresult", "CUresult (CUstream, int)", Vector("CUstream", "int"))
  )

  private val policy = Boundary(
    Vector(Failure("CUresult", "OOM", "UNKNOWN")),
    aliases = Vector("cuAlias" -> "cuFirst", "cuPlain" -> "cuSecond")
  )

  private val platform = Platform("cuda", Vector.empty, Coverage.Complete, Some(policy))

  private val driverCalls = Map(
    "cuFirst" -> Instrumentation("Callback_cuFirst", Some("cuFirst_params"), Vector("value")),
    "cuAlias" -> Instrumentation("Callback_cuAlias", Some("cuAlias_params"), Vector("value"))
  )

  private def render: Map[String, String] =
    NativeBoundary
      .render(platform, functions, Set("cuFirst", "cuSecond"), Set.empty, Vector.empty, policy, driverCalls)
      .toMap

  test("a wrapped entry point reports both phases and the status the implementation returned") {
    val source = render("gemstone_cuda_boundaries.cpp")
    assert(
      source.contains(
        "gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuFirst, &params};"
      ),
      source
    )
    assert(source.contains("call.returned(status);"), source)
  }

  test("a throwing implementation reports its failure code on the exit phase") {
    val source = render("gemstone_cuda_boundaries.cpp")
    assert(
      source.contains("""  } catch (...) {
                          |    const CUresult error = gemstone::boundary::failure<CUresult>(OOM, UNKNOWN);
                          |    call.returned(error);
                          |    return error;""".stripMargin),
      source
    )
  }

  test("a wrapped alias defines its own entry point that calls the target implementation") {
    val files = render
    assert(
      files("gemstone_cuda_boundaries.h").contains(
        "CUresult gemstone_boundary_cuAlias(int) noexcept __asm__(GEMSTONE_ASM_PREFIX \"cuAlias\") GEMSTONE_PUBLIC_API;"
      ),
      files("gemstone_cuda_boundaries.h")
    )
    val source = files("gemstone_cuda_boundaries.cpp")
    assert(source.contains("CUresult gemstone_boundary_cuAlias(int p0) noexcept {"), source)
    assert(
      source.contains("cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuAlias, &params}"),
      source
    )
    assert(source.contains("const CUresult status = cuFirst(p0);"), source)
    assert(files("gemstone_cuda_exports.txt").contains("cuAlias\tboundary"), files("gemstone_cuda_exports.txt"))
  }

  test("an alias without a callback stays a symbol alias") {
    val files = render
    assert(
      files("gemstone_cuda_boundaries.h").contains(
        "decltype(gemstone_boundary_cuSecond) gemstone_boundary_cuPlain __asm__(GEMSTONE_ASM_PREFIX \"cuPlain\") GEMSTONE_PUBLIC_API;"
      ),
      files("gemstone_cuda_boundaries.h")
    )
    assert(
      files("gemstone_cuda_boundaries.cpp").contains(
        "decltype(gemstone_boundary_cuSecond) gemstone_boundary_cuPlain __attribute__((alias(\"cuSecond\")));"
      ),
      files("gemstone_cuda_boundaries.cpp")
    )
    assert(files("gemstone_cuda_exports.txt").contains("cuPlain\talias"), files("gemstone_cuda_exports.txt"))
  }
}
