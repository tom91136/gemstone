import contextlib
import importlib.util
import io
import os
import struct
import sys
import tempfile
import types
import unittest
from unittest import mock

SCRIPT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "interpreters", "python", "torch_cases.py")
sys.path.insert(0, os.path.dirname(SCRIPT))


def fake_torch():
    return types.SimpleNamespace(
        __version__="0",
        version=types.SimpleNamespace(hip="7", cuda="13"),
        cuda=types.SimpleNamespace(is_available=lambda: True, init=lambda: None),
    )


class Library:
    def __init__(self, exports):
        for name in exports:
            setattr(self, name, lambda *arguments: 0)


def elf_with_section(name, content):
    names = b"\0.shstrtab\0" + name.encode() + b"\0"
    content_offset = 64
    names_offset = content_offset + len(content)
    table_offset = names_offset + len(names)
    header = bytearray(64)
    header[:6] = b"\x7fELF\x02\x01"
    struct.pack_into("<Q", header, 0x28, table_offset)
    struct.pack_into("<HHH", header, 0x3A, 64, 3, 1)
    section = "<IIQQQQIIQQ"
    table = bytes(64)
    table += struct.pack(section, 1, 3, 0, 0, names_offset, len(names), 0, 0, 1, 0)
    table += struct.pack(section, 11, 1, 2, 0, content_offset, len(content), 0, 0, 4096, 0)
    return bytes(header) + content + names + table


class HipRuntime:
    def __init__(self, status):
        self.status = status
        self.images = []
        self.unloaded = 0

    def hipModuleLoadData(self, module, image):
        self.images.append(bytes(image))
        return self.status

    def hipModuleUnload(self, module):
        self.unloaded += 1
        return 0


class TorchCases(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        spec = importlib.util.spec_from_file_location("torch_cases", SCRIPT)
        cls.cases = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(cls.cases)

    def setUp(self):
        self.directory = tempfile.TemporaryDirectory()
        self.addCleanup(self.directory.cleanup)
        self.opened = []

    def path(self, name, content=""):
        path = os.path.join(self.directory.name, name)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "w") as handle:
            handle.write(content)
        return path

    def library(self, name, *arguments, **keywords):
        self.opened.append(name)
        return Library(["hipRuntimeGetVersion", "hipMalloc", "hipExtLaunchKernel", "cuDriverGetVersion", "cuInit"])

    def inventory(self, backend, referenced, environment):
        output = io.StringIO()
        with mock.patch.dict(sys.modules, {"torch": fake_torch()}), \
             mock.patch.dict(os.environ, environment, clear=True), \
             mock.patch.object(self.cases.ctypes, "CDLL", self.library), \
             mock.patch.object(self.cases, "BACKEND", backend), \
             mock.patch.object(self.cases, "driver_entry_points", lambda: referenced), \
             mock.patch.object(self.cases, "loaded_libraries", lambda: []), \
             contextlib.redirect_stdout(output):
            try:
                self.cases.inventory()
            except SystemExit as exit:
                return exit.code, output.getvalue()
        return 0, output.getvalue()

    def preload(self):
        hsa = self.path("libhsa-runtime64.so.1")
        hip = self.path("libamdhip64.so.7")
        self.path("libamdhip64.so.7.stubs", "hipApiName\nhipExtLaunchKernel\n")
        return hip, {"LD_PRELOAD": f"{hsa}:{hip}"}

    def test_the_inventory_reads_the_preloaded_runtime_and_counts_stubs_as_missing(self):
        hip, environment = self.preload()
        status, output = self.inventory("amd", ["hipExtLaunchKernel", "hipMalloc", "hipNotThere"], environment)
        self.assertEqual(status, 1, output)
        self.assertEqual(self.opened, [hip])
        self.assertIn(f"{hip}: driver API 0", output)
        self.assertIn("missing driver entry points referenced by torch: 2\n  hipExtLaunchKernel\n  hipNotThere\n", output)

    def test_the_inventory_passes_when_the_preloaded_runtime_implements_every_entry_point(self):
        _, environment = self.preload()
        status, output = self.inventory("amd", ["hipMalloc"], environment)
        self.assertEqual(status, 0, output)
        self.assertIn("missing driver entry points referenced by torch: 0", output)

    def test_the_inventory_without_a_preload_checks_the_exports_of_the_installed_runtime(self):
        status, output = self.inventory("amd", ["hipExtLaunchKernel", "hipMalloc"], {})
        self.assertEqual(status, 0, output)
        self.assertEqual(self.opened, ["libamdhip64.so"])

    def test_the_cuda_inventory_opens_the_driver_by_name(self):
        status, output = self.inventory("cuda", ["cuInit"], {"LD_PRELOAD": self.path("libcuda.so.1")})
        self.assertEqual(status, 0, output)
        self.assertEqual(self.opened, ["libcuda.so.1"])

    def test_the_program_leaves_the_hip_runtime_to_the_launcher(self):
        self.path("libhsa-runtime64.so.1")
        self.path("libamdhip64.so.7")
        blas = self.path("support/lib/librocblas.so.5")
        environment = {
            "CONFORMANCE_NATIVE_DIR": self.directory.name,
            "CONFORMANCE_SUPPORT_DIR": os.path.join(self.directory.name, "support"),
        }
        with mock.patch.dict(os.environ, environment, clear=True), \
             mock.patch.object(self.cases.ctypes, "CDLL", self.library), \
             mock.patch.object(self.cases, "BACKEND", "cuda"), \
             mock.patch.object(self.cases, "list_cases", lambda: None), \
             mock.patch.object(sys, "argv", ["torch_cases.py", "amd", "--list"]):
            self.cases.main()
        self.assertEqual(self.opened, [blas])

    def family_run(self, target, built, environment={}):
        self.path("wheel/torch/__init__.py",
                  f"import types\n_C = types.SimpleNamespace(_cuda_getArchFlags=lambda: {built!r})\n")
        wheel = os.path.join(self.directory.name, "wheel")
        blas = self.path("support/lib/librocblas.so.5")
        environment = {
            "PYTHONPATH": wheel,
            "CONFORMANCE_SUPPORT_DIR": os.path.join(self.directory.name, "support"),
            "ROCBLAS_TENSILE_LIBPATH": "tensile",
            **({"CONFORMANCE_TARGET_ARCH": target} if target else {}),
            **environment,
        }
        seen = {}
        self.opened = []
        self.imported_before_preload = []

        def preload(name, *arguments, **keywords):
            self.imported_before_preload.append("torch" in sys.modules)
            return self.library(name, *arguments, **keywords)

        with mock.patch.dict(sys.modules), \
             mock.patch.object(sys, "path", [wheel, *sys.path]), \
             mock.patch.dict(os.environ, environment, clear=True), \
             mock.patch.object(self.cases.ctypes, "CDLL", preload), \
             mock.patch.object(self.cases, "BACKEND", "cuda"), \
             mock.patch.object(self.cases, "list_cases", lambda: seen.update(os.environ)), \
             mock.patch.object(sys, "argv", ["torch_cases.py", "amd", "--list"]):
            sys.modules.pop("torch", None)
            self.cases.main()
        return seen, self.opened == [blas]

    def test_a_processor_without_code_runs_as_the_first_of_its_family(self):
        for target, version in [("gfx1033", "10.3.0"), ("gfx1152", "11.5.0")]:
            with self.subTest(target=target):
                environment, preloaded = self.family_run(target, "gfx900 gfx1030 gfx1150")
                self.assertEqual(environment.get("HSA_OVERRIDE_GFX_VERSION"), version)
                self.assertNotIn("ROCBLAS_TENSILE_LIBPATH", environment)
                self.assertFalse(preloaded)

    def test_other_processors_keep_their_environment(self):
        for target in ["gfx1030", "gfx1012", "gfx90c", "gfx803", None]:
            with self.subTest(target=target):
                environment, preloaded = self.family_run(target, "gfx900 gfx1030")
                self.assertNotIn("HSA_OVERRIDE_GFX_VERSION", environment)
                self.assertEqual(environment["ROCBLAS_TENSILE_LIBPATH"], "tensile")
                self.assertTrue(preloaded)

    def test_the_support_blas_is_loaded_before_torch_loads_its_own(self):
        for target in ["gfx1030", "gfx1151", "gfx1012"]:
            with self.subTest(target=target):
                _, preloaded = self.family_run(target, "gfx900 gfx1030 gfx1150 gfx1151")
                self.assertTrue(preloaded)
                self.assertEqual(self.imported_before_preload, [False])

    def test_an_override_already_in_the_environment_stands(self):
        environment, preloaded = self.family_run("gfx1033", "gfx1030", {"HSA_OVERRIDE_GFX_VERSION": "10.3.1"})
        self.assertEqual(environment["HSA_OVERRIDE_GFX_VERSION"], "10.3.1")
        self.assertEqual(environment["ROCBLAS_TENSILE_LIBPATH"], "tensile")
        self.assertTrue(preloaded)

    def elementwise(self, backend="amd", diagnostic="", failure=None, offset=0.0, arguments=None, current="gfx1030"):
        class Value(float):
            def sum(self):
                return self

            def max(self):
                return self

        def compile(function):
            def run(x):
                os.write(2, diagnostic.encode())
                if failure:
                    raise RuntimeError(failure)
                return function(x) + offset

            return run

        def assert_close(actual, expected, **keywords):
            if actual != expected:
                raise AssertionError("Tensor-likes are not close")

        torch = fake_torch()
        torch.compile = compile
        torch.randn = lambda *shape, **keywords: Value(0.5)
        torch.sin = lambda x: x
        torch.exp = Value
        torch.testing = types.SimpleNamespace(assert_close=assert_close)
        target = types.SimpleNamespace(arch=current)
        driver = types.SimpleNamespace(active=types.SimpleNamespace(get_current_target=lambda: target))
        triton = types.SimpleNamespace(runtime=types.SimpleNamespace(driver=driver))
        output, errors = io.StringIO(), io.StringIO()
        with mock.patch.dict(sys.modules, {"torch": torch, "triton": triton}), \
             mock.patch.dict(os.environ, {}, clear=True), \
             mock.patch.object(self.cases, "BACKEND", "cuda"), \
             mock.patch.object(sys, "argv",
                               ["torch_cases.py", backend, *(arguments or ["--case", "compile/elementwise"])]), \
             contextlib.redirect_stdout(output), contextlib.redirect_stderr(errors):
            try:
                self.cases.main()
                status = 0
            except SystemExit as exit:
                status = exit.code
        return status, output.getvalue(), errors.getvalue()

    UNSUPPORTED = "kernel.py:18:1: error: unsupported target: 'gfx1030'\n"

    def test_a_compiled_case_on_a_target_triton_cannot_build_for_is_a_capability_skip(self):
        status, output, errors = self.elementwise(diagnostic=self.UNSUPPORTED, failure="PassManager::run failed")
        self.assertEqual(status, self.cases.SKIP_STATUS)
        self.assertIn("capability gap: unsupported target: 'gfx1030'", output)
        self.assertIn("conformance-classification: package mismatch", output)
        self.assertIn("conformance-case-end: 4", output)
        self.assertEqual(errors, self.UNSUPPORTED)

    def test_a_batch_goes_on_after_a_compiled_case_triton_cannot_build(self):
        batch = self.path("batch", "compile/elementwise\nkernels/matmul\n")
        with mock.patch.dict(self.cases.OWN_CASES, {"kernels/matmul": lambda: None}):
            _, output, _ = self.elementwise(diagnostic=self.UNSUPPORTED, failure="PassManager::run failed",
                                            arguments=["--batch", batch])
        ends = [line for line in output.splitlines() if line.startswith("conformance-case-end: ")]
        self.assertEqual(ends, ["conformance-case-end: 4", "conformance-case-end: 0"])

    def test_a_compiled_case_triton_builds_passes(self):
        status, output, _ = self.elementwise()
        self.assertEqual(status, 0)
        self.assertIn("conformance-case-end: 0", output)
        self.assertNotIn("capability gap", output)

    def test_other_failures_of_a_compiled_case_stay_failures(self):
        for name, arguments in [
            ("no diagnostic", {"failure": "PassManager::run failed"}),
            ("another target", {"diagnostic": self.UNSUPPORTED, "failure": "failed", "current": "gfx90a"}),
            ("wrong result", {"diagnostic": self.UNSUPPORTED, "offset": 1.0}),
            ("cuda", {"diagnostic": self.UNSUPPORTED, "failure": "failed", "backend": "cuda"}),
        ]:
            with self.subTest(name):
                status, output, _ = self.elementwise(**arguments)
                self.assertEqual(status, 1)
                self.assertIn("conformance-classification: unclassified", output)
                self.assertIn("conformance-case-end: 1", output)
                self.assertNotIn("capability gap", output)

    BUNDLE = b"__CLANG_OFFLOAD_BUNDLE__" + bytes(40)

    def wheel(self, content=BUNDLE, section=".hip_fatbin", target="gfx1010:xnack-"):
        library = os.path.join(self.directory.name, "torch", "lib", "libtorch_hip.so")
        os.makedirs(os.path.dirname(library), exist_ok=True)
        with open(library, "wb") as handle:
            handle.write(elf_with_section(section, content))
        torch = fake_torch()
        torch.__file__ = os.path.join(self.directory.name, "torch", "__init__.py")
        torch.__version__ = "2.13.0+rocm7.1"
        torch.cuda.get_arch_list = lambda: ["gfx900", "gfx1030"]
        torch.cuda.get_device_properties = lambda device: types.SimpleNamespace(gcnArchName=target)
        return torch

    def list_cases(self, backend, torch, status, mapped=("/opt/libamdhip64.so.7",), environment={}):
        runtime = HipRuntime(status)
        output = io.StringIO()

        def open_library(name, *arguments, **keywords):
            self.opened.append(name)
            return runtime

        with mock.patch.dict(sys.modules, {"torch": torch}), \
             mock.patch.dict(os.environ, environment, clear=True), \
             mock.patch.object(self.cases.ctypes, "CDLL", open_library), \
             mock.patch.object(self.cases, "mapped_files", lambda: list(mapped)), \
             mock.patch.object(self.cases, "BACKEND", "cuda"), \
             mock.patch.object(self.cases, "cases", lambda: {"TestCuda.test_streams": None}), \
             mock.patch.object(sys, "argv", ["torch_cases.py", backend, "--list"]), \
             contextlib.redirect_stdout(output):
            try:
                self.cases.main()
            except SystemExit as exit:
                return str(exit.code), output.getvalue().splitlines(), runtime
        return None, output.getvalue().splitlines(), runtime

    def every_case(self):
        own = [f"{identity}\ttorch" for identity in self.cases.OWN_CASES]
        return own + ["TestCuda.test_streams\ttest_cuda"]

    def test_a_target_the_wheel_has_no_code_for_gets_no_case_and_the_listing_says_so(self):
        failure, lines, runtime = self.list_cases("amd", self.wheel(), 200)
        self.assertIsNone(failure)
        self.assertEqual(
            lines,
            [
                "# capability gap: python_torch_amd: torch 2.13.0+rocm7.1 has no code for gfx1010:xnack-; "
                "its targets are gfx900 gfx1030"
            ],
        )
        self.assertEqual(runtime.images, [self.BUNDLE])
        self.assertEqual(self.opened, ["/opt/libamdhip64.so.7"])

    def test_a_target_the_runtime_loads_the_wheels_code_for_gets_every_case(self):
        failure, lines, runtime = self.list_cases("amd", self.wheel(), 0)
        self.assertIsNone(failure)
        self.assertEqual(lines, self.every_case())
        self.assertEqual(runtime.images, [self.BUNDLE])
        self.assertEqual(runtime.unloaded, 1)

    def test_any_other_answer_of_the_runtime_fails_the_listing(self):
        for status in (101, 209, 218):
            failure, lines, _ = self.list_cases("amd", self.wheel(), status)
            self.assertIn("hipModuleLoadData", failure)
            self.assertIn(str(status), failure)
            self.assertEqual(lines, [])

    def test_a_refusal_of_a_target_the_wheel_lists_fails_the_listing(self):
        failure, lines, _ = self.list_cases("amd", self.wheel(target="gfx900:xnack-"), 200)
        self.assertIn("gfx900", failure)
        self.assertEqual(lines, [])

    def test_a_wheel_without_a_code_bundle_fails_the_listing(self):
        for torch in (self.wheel(section=".data"), self.wheel(content=bytes(64))):
            failure, lines, runtime = self.list_cases("amd", torch, 0)
            self.assertIn("libtorch_hip.so", failure)
            self.assertEqual((lines, runtime.images), ([], []))

    def test_a_listing_fails_unless_exactly_one_hip_runtime_is_loaded(self):
        for mapped in ((), ("/a/libamdhip64.so.7", "/b/libamdhip64.so")):
            failure, lines, runtime = self.list_cases("amd", self.wheel(), 0, mapped=mapped)
            self.assertIn("libamdhip64", failure)
            self.assertEqual((lines, runtime.images), ([], []))

    def test_the_preloaded_hip_runtime_is_the_one_asked_beside_the_wheels_own(self):
        failure, lines, _ = self.list_cases(
            "amd",
            self.wheel(),
            0,
            mapped=("/wheel/libamdhip64.so", "/native/libamdhip64.so.7"),
            environment={"LD_PRELOAD": "/native/libhsa-runtime64.so.1:/native/libamdhip64.so.7"},
        )
        self.assertIsNone(failure)
        self.assertEqual(lines, self.every_case())
        self.assertEqual(self.opened, ["/native/libamdhip64.so.7"])

    def test_the_cuda_listing_asks_no_hip_runtime(self):
        failure, lines, runtime = self.list_cases("cuda", self.wheel(), 200)
        self.assertIsNone(failure)
        self.assertEqual(lines, self.every_case())
        self.assertEqual(self.opened, [])


if __name__ == "__main__":
    unittest.main()
