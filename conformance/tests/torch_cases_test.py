import importlib.util
import os
import sys
import tempfile
import unittest
from unittest import mock

SCRIPT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "interpreters", "python", "torch_cases.py")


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
