package net.kurobako.gemstone.codegen

import GenerateOfficialAPIManifest.Function
import NativeAPIs.*
import net.kurobako.gemstone.testing.*

class GenerateCuptiCallbacksSuite extends Suite {

  private val driverHeader =
    """typedef enum {
      |    CUPTI_DRIVER_TRACE_CBID_cuFirst                                          = 0,
      |    CUPTI_DRIVER_TRACE_CBID_cuSecond                                         = 1,
      |    CUPTI_DRIVER_TRACE_CBID_cuLaunchKernel                                   = 307,
      |    CUPTI_DRIVER_TRACE_CBID_SIZE                                             = 860,
      |    CUPTI_DRIVER_TRACE_CBID_FORCE_INT                                        = 0x7fffffff
      |} CUpti_driver_api_trace_cbid;""".stripMargin

  private val metaHeader =
    """typedef struct cuLaunchKernel_params_st {
      |    CUfunction f;
      |    unsigned int gridDimX;
      |    CUstream hStream;
      |} cuLaunchKernel_params;
      |
      |typedef struct cuSecond_params_st {
      |    int value;
      |} cuSecond_params;""".stripMargin

  private val launch = GenerateCuptiCallbacks.Instrumentation(
    "Callback_cuLaunchKernel",
    Some("cuLaunchKernel_params"),
    Vector("f", "gridDimX", "hStream")
  )

  private val functions = Vector(
    Function("cuFirst", "CUresult", "CUresult (int)", Vector("int")),
    Function("cuSecond", "CUresult", "CUresult (CUstream, int)", Vector("CUstream", "int"))
  )

  private def platform(
      aliases: Vector[(String, String)] = Vector.empty,
      extras: Vector[Extra] = Vector.empty,
      implemented: Set[String] = Set("cuFirst", "cuSecond")
  ): Platform = Platform(
    "cuda",
    Vector.empty,
    Coverage.Partial(Vector.empty, implemented),
    Some(Boundary(Vector(Failure("CUresult", "OOM", "UNKNOWN")), aliases = aliases, extras = extras))
  )

  test("driver callback ids come from the CUPTI header without its sentinels") {
    assertEquals(
      GenerateCuptiCallbacks.driverCallbacks(driverHeader),
      Vector("cuFirst" -> 0, "cuSecond" -> 1, "cuLaunchKernel" -> 307)
    )
  }

  test("the name table is indexed by callback id") {
    val rendered = GenerateCuptiCallbacks.render(driverHeader, metaHeader, Map("cuLaunchKernel" -> launch))
    assert(rendered.contains("inline constexpr uint32_t DriverCallbackCount = 308;"))
    assert(rendered.contains("  Callback_cuLaunchKernel = 307,"))
    assert(rendered.contains("inline constexpr std::array<const char *, DriverCallbackCount> DriverCallbackNames{"))
    assert(rendered.contains("\"cuFirst\","))
    assert(rendered.contains("\"cuSecond\","))
  }

  test("the callback name lookup is bounded by the table") {
    val rendered = GenerateCuptiCallbacks.render(driverHeader, metaHeader, Map.empty)
    assert(rendered.contains("inline constexpr const char *driverCallbackName(uint32_t callback) {"))
    assert(rendered.contains("return callback < DriverCallbackCount ? DriverCallbackNames[callback] : \"\";"))
  }

  test("only the wrapped entry points get a parameter structure") {
    val rendered = GenerateCuptiCallbacks.render(driverHeader, metaHeader, Map("cuLaunchKernel" -> launch))
    assert(rendered.contains("struct cuLaunchKernel_params {"))
    assert(rendered.contains("CUfunction f;"))
    assert(!rendered.contains("struct cuSecond_params {"))
  }

  test("the driver call guard reports both phases through the runtime hook") {
    val rendered = GenerateCuptiCallbacks.render(driverHeader, metaHeader, Map("cuLaunchKernel" -> launch))
    assert(rendered.contains("class ToolsDriverCall {"))
    assert(rendered.contains("gemstone_cupti_driver_phase(this->callback, 0, params, &result);"))
    assert(rendered.contains("gemstone_cupti_driver_phase(callback, 1, params, &result);"))
    assert(rendered.contains("__attribute__((weak))"))
  }

  test("parameter structure members are read in declaration order") {
    assertEquals(
      GenerateCuptiCallbacks.fieldNames("  CUfunction f;\n  unsigned int gridDimX;\n  CUstream hStream;\n"),
      Vector("f", "gridDimX", "hStream")
    )
    assertEquals(GenerateCuptiCallbacks.fieldNames("int values[4];"), Vector("values"))
  }

  test("coverage is the boundary definitions and the aliases CUPTI names, not the unsupported functions") {
    val calls = GenerateCuptiCallbacks.instrumented(
      platform(aliases = Vector("cuAlias" -> "cuFirst"), implemented = Set("cuFirst")),
      functions,
      Map("cuFirst" -> 0, "cuSecond"            -> 1, "cuAlias" -> 2),
      Map("cuFirst" -> "int value;", "cuSecond" -> "int value;")
    )
    assertEquals(
      calls,
      Map(
        "cuFirst" ->
          GenerateCuptiCallbacks.Instrumentation("Callback_cuFirst", Some("cuFirst_params"), Vector("value")),
        "cuAlias" -> GenerateCuptiCallbacks.Instrumentation("Callback_cuAlias", Some("cuFirst_params"), Vector("value"))
      )
    )
  }

  test("an alias takes its own parameter structure, or the target's when CUPTI declares none") {
    val own = GenerateCuptiCallbacks.instrumented(
      platform(aliases = Vector("cuAlias" -> "cuFirst")),
      functions,
      Map("cuFirst" -> 0, "cuAlias"             -> 2),
      Map("cuFirst" -> "int target;", "cuAlias" -> "int alias;")
    )
    assertEquals(
      own("cuAlias"),
      GenerateCuptiCallbacks.Instrumentation("Callback_cuAlias", Some("cuAlias_params"), Vector("alias"))
    )
    val inherited = GenerateCuptiCallbacks.instrumented(
      platform(aliases = Vector("cuAlias" -> "cuFirst")),
      functions,
      Map("cuFirst" -> 0, "cuAlias" -> 2),
      Map("cuFirst" -> "int target;")
    )
    assertEquals(
      inherited("cuAlias"),
      GenerateCuptiCallbacks.Instrumentation("Callback_cuAlias", Some("cuFirst_params"), Vector("target"))
    )
  }

  test("an alias structure may model fewer arguments than the exported signature") {
    val calls = GenerateCuptiCallbacks.instrumented(
      platform(aliases = Vector("cuCapture" -> "cuSecond")),
      functions,
      Map("cuSecond" -> 1, "cuCapture"                            -> 3),
      Map("cuSecond" -> "CUstream stream; int mode;", "cuCapture" -> "CUstream stream;")
    )
    assertEquals(
      calls("cuCapture"),
      GenerateCuptiCallbacks.Instrumentation("Callback_cuCapture", Some("cuCapture_params"), Vector("stream"))
    )
  }

  private val moreFieldsPlatform = Platform(
    "cuda",
    Vector.empty,
    Coverage.Partial(Vector.empty, Set("cuFirst")),
    Some(Boundary(Vector.empty))
  )

  test("a parameter structure with more fields than arguments is rejected") {
    val error = intercept[IllegalArgumentException](
      GenerateCuptiCallbacks.instrumented(
        moreFieldsPlatform,
        Vector(Function("cuFirst", "CUresult", "CUresult (int)", Vector("int"))),
        Map("cuFirst" -> 0),
        Map("cuFirst" -> "int first;\nint second;")
      )
    )
    assert(error.getMessage.contains("more fields"), error.getMessage)
  }

  test("a parameter structure using the internal ABI types is guarded and cuda.h is included in its mode") {
    val rendered = GenerateCuptiCallbacks.render(
      driverHeader,
      "typedef struct cuSecond_params_st {\n    CUdeviceptr_v1 pointer;\n} cuSecond_params;",
      Map("cuSecond" ->
        GenerateCuptiCallbacks.Instrumentation("Callback_cuSecond", Some("cuSecond_params"), Vector("pointer")))
    )
    assert(
      rendered.contains(
        "#if !defined(__cuda_cuda_h__) && !defined(__CUDA_API_VERSION_INTERNAL)\n#define __CUDA_API_VERSION_INTERNAL 1"
      ),
      rendered
    )
    assert(rendered.contains("#if defined(__CUDA_API_VERSION_INTERNAL)\nstruct cuSecond_params {"), rendered)
  }
}
