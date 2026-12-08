package net.kurobako.gemstone.codegen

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

  test("driver callback ids come from the CUPTI header without its sentinels") {
    assertEquals(
      GenerateCuptiCallbacks.driverCallbacks(driverHeader),
      Vector("cuFirst" -> 0, "cuSecond" -> 1, "cuLaunchKernel" -> 307)
    )
  }

  test("the name table is indexed by callback id") {
    val rendered = GenerateCuptiCallbacks.render(driverHeader, metaHeader)
    assert(rendered.contains("inline constexpr uint32_t DriverCallbackCount = 308;"))
    assert(rendered.contains("  Callback_cuLaunchKernel = 307,"))
    assert(rendered.contains("inline constexpr std::array<const char *, DriverCallbackCount> DriverCallbackNames{"))
    assert(rendered.contains("\"cuFirst\","))
    assert(rendered.contains("\"cuSecond\","))
  }

  test("the callback name lookup is bounded by the table") {
    val rendered = GenerateCuptiCallbacks.render(driverHeader, metaHeader)
    assert(rendered.contains("inline constexpr const char *driverCallbackName(uint32_t callback) {"))
    assert(rendered.contains("return callback < DriverCallbackCount ? DriverCallbackNames[callback] : \"\";"))
  }

  test("only the wrapped entry points get a parameter structure") {
    val rendered = GenerateCuptiCallbacks.render(driverHeader, metaHeader)
    assert(rendered.contains("struct cuLaunchKernel_params {"))
    assert(rendered.contains("CUfunction f;"))
    assert(!rendered.contains("struct cuSecond_params {"))
  }
}
