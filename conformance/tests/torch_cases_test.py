import contextlib
import importlib.util
import io
import os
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


if __name__ == "__main__":
    unittest.main()
