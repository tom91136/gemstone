import contextlib
import importlib.util
import io
import os
import subprocess
import sys
import tempfile
import textwrap
import types
import unittest
from unittest import mock

SCRIPT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "interpreters", "python", "triton_cases.py")
sys.path.insert(0, os.path.dirname(SCRIPT))

FAKE_TRITON = """
import types


def jit(function):
    return function


def next_power_of_2(value):
    return 1 << (value - 1).bit_length()


knobs = types.SimpleNamespace(cache=types.SimpleNamespace(dir="/nonexistent"))
runtime = types.SimpleNamespace(
    driver=types.SimpleNamespace(
        active=types.SimpleNamespace(
            get_current_target=lambda: types.SimpleNamespace(arch="gfx1012"),
            utils=types.SimpleNamespace(__file__="/cache/hip_utils.so"))))
"""


class TritonCases(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.directory = tempfile.TemporaryDirectory()
        root = cls.directory.name
        for relative, content in (
            ("triton/__init__.py", FAKE_TRITON),
            ("triton/language/__init__.py", "constexpr = object()\n"),
            ("triton/runtime/__init__.py", ""),
            ("numpy/__init__.py", "dtype = object\nbool_ = bool\n"),
        ):
            path = os.path.join(root, relative)
            os.makedirs(os.path.dirname(path), exist_ok=True)
            with open(path, "w") as handle:
                handle.write(textwrap.dedent(content))
        spec = importlib.util.spec_from_file_location("triton_cases", SCRIPT)
        cls.cases = importlib.util.module_from_spec(spec)
        sys.path.insert(0, root)
        try:
            spec.loader.exec_module(cls.cases)
        finally:
            sys.path.remove(root)

    @classmethod
    def tearDownClass(cls):
        cls.directory.cleanup()

    def amd_inventory(self, names, preload):
        library = types.SimpleNamespace(
            hipInit=lambda flags: 0,
            hipGetDevice=lambda device: 0,
            hipRuntimeGetVersion=lambda version: 0,
            hipGetProcAddress=lambda *arguments: 0,
        )
        opened = []
        output = io.StringIO()
        status = 0
        with (
            mock.patch.dict(os.environ, {"LD_PRELOAD": preload}),
            mock.patch.object(self.cases.ctypes, "CDLL", lambda name: opened.append(name) or library),
            mock.patch.object(self.cases, "driver_entry_points", lambda backend: names),
            contextlib.redirect_stdout(output),
        ):
            try:
                self.cases.inventory("amd")
            except SystemExit as exit:
                status = exit.code
        return status, opened, output.getvalue()

    def test_the_inventory_reads_the_preloaded_runtime_and_counts_stubs_as_missing(self):
        hip = os.path.join(self.directory.name, "libamdhip64.so.7")
        with open(hip + ".stubs", "w") as handle:
            handle.write("hipApiName\nhipExtLaunchKernel\n")
        preload = f"/opt/libhsa-runtime64.so.1:{hip}"
        status, opened, output = self.amd_inventory(["hipExtLaunchKernel", "hipMalloc"], preload)
        self.assertEqual(status, 1, output)
        self.assertEqual(opened, [hip])
        self.assertIn("missing entry points called by triton: 1\n  hipExtLaunchKernel\n", output)

    def test_the_inventory_without_a_preload_opens_the_runtime_by_name(self):
        status, opened, output = self.amd_inventory(["hipExtLaunchKernel"], "")
        self.assertEqual(status, 0, output)
        self.assertEqual(opened, ["libamdhip64.so"])

    def test_the_launcher_is_the_library_the_utils_module_loaded(self):
        self.assertEqual(self.cases.launcher_path(), "/cache/hip_utils.so")

    def test_the_launcher_is_found_through_the_function_that_defines_it(self):
        active = self.cases.triton.runtime.driver.active
        utils = active.utils
        active.utils = types.SimpleNamespace(
            load_binary=types.SimpleNamespace(__self__=types.SimpleNamespace(__file__="/cache/cuda_utils.so")))
        try:
            self.assertEqual(self.cases.launcher_path(), "/cache/cuda_utils.so")
        finally:
            active.utils = utils

    def test_a_missing_launcher_is_named(self):
        active = self.cases.triton.runtime.driver.active
        utils = active.utils
        active.utils = None
        try:
            with self.assertRaises(RuntimeError):
                self.cases.launcher_path()
        finally:
            active.utils = utils

    def test_the_packages_own_verdict_on_the_current_target_is_the_capability_gap(self):
        self.assertEqual(self.cases.unsupported_target("error: unsupported target: 'gfx1012'\n"),
                         "unsupported target: 'gfx1012'")
        self.assertIsNone(self.cases.unsupported_target("error: unsupported target: 'gfx90a'\n"))
        self.assertIsNone(self.cases.unsupported_target("RuntimeError: PassManager::run failed\n"))

    def test_a_numeric_target_arch_is_not_matched(self):
        active = self.cases.triton.runtime.driver.active
        target = active.get_current_target
        active.get_current_target = lambda: types.SimpleNamespace(arch=50)
        try:
            self.assertIsNone(self.cases.unsupported_target("error: unsupported target: '50'\n"))
            with mock.patch.dict(self.cases.TUTORIALS, {"tutorial/probe": lambda backend: None}):
                self.cases.run_tutorial("tutorial/probe", "cuda")
        finally:
            active.get_current_target = target

    def test_captured_errors_are_returned_and_the_stderr_is_restored(self):
        def call():
            os.write(2, b"error: unsupported target: 'gfx1012'\n")
            raise RuntimeError("PassManager::run failed")

        before = os.readlink("/proc/self/fd/2")
        errors, failure = self.cases.run_captured(call)
        self.assertEqual(errors, "error: unsupported target: 'gfx1012'\n")
        self.assertIsInstance(failure, RuntimeError)
        self.assertEqual(os.readlink("/proc/self/fd/2"), before)

    def test_a_pytest_case_the_package_cannot_build_is_a_capability_skip(self):
        completed = subprocess.CompletedProcess(args=[], returncode=1,
                                               stdout="error: unsupported target: 'gfx1012'\n")
        with mock.patch.object(self.cases.subprocess, "run", return_value=completed):
            with self.assertRaises(SystemExit) as exit:
                self.cases.run_pytest("unit/language/test_compile_only.py::test_signature_ordering")
        self.assertEqual(exit.exception.code, self.cases.SKIP_STATUS)

    def test_a_pytest_case_that_fails_otherwise_stays_a_failure(self):
        completed = subprocess.CompletedProcess(args=[], returncode=1, stdout="E   assert 1 == 2\n")
        with mock.patch.object(self.cases.subprocess, "run", return_value=completed):
            with self.assertRaises(SystemExit) as exit:
                self.cases.run_pytest("unit/language/test_compile_only.py::test_signature_ordering")
        self.assertEqual(exit.exception.code, 1)

    def batch(self, longreprtext):
        import io

        stream = io.StringIO()
        plugin = self.cases.CaseMarkers(stream)
        plugin.pytest_sessionstart(types.SimpleNamespace(shouldstop=False))
        plugin.pytest_runtest_logstart("unit/language/test_compile_only.py::test_signature_ordering", None)
        plugin.pytest_runtest_logreport(types.SimpleNamespace(when="call", failed=True, skipped=False, passed=False,
                                                             longreprtext=longreprtext, sections=[]))
        plugin.pytest_runtest_logreport(types.SimpleNamespace(when="teardown", failed=False, skipped=False,
                                                             passed=False, longreprtext="", sections=[]))
        return stream.getvalue(), plugin.session.shouldstop

    def test_a_batched_case_the_package_cannot_build_is_a_capability_skip(self):
        output, shouldstop = self.batch("error: unsupported target: 'gfx1012'")
        self.assertIn("conformance-case-end: 4", output)
        self.assertFalse(shouldstop)

    def test_a_batched_case_that_fails_otherwise_stays_a_failure(self):
        output, shouldstop = self.batch("E   assert 1 == 2")
        self.assertIn("conformance-case-end: 1", output)
        self.assertTrue(shouldstop)

    def test_a_tutorial_the_package_cannot_build_is_a_capability_skip(self):
        def tutorial(backend):
            os.write(2, b"error: unsupported target: 'gfx1012'\n")
            raise RuntimeError("PassManager::run failed")

        with mock.patch.dict(self.cases.TUTORIALS, {"tutorial/probe": tutorial}):
            with self.assertRaises(self.cases.UnsupportedTarget):
                self.cases.run_tutorial("tutorial/probe", "amd")

    def test_a_tutorial_that_fails_otherwise_stays_a_failure(self):
        def tutorial(backend):
            raise RuntimeError("emulator defect")

        with mock.patch.dict(self.cases.TUTORIALS, {"tutorial/probe": tutorial}):
            with self.assertRaises(RuntimeError):
                self.cases.run_tutorial("tutorial/probe", "amd")

    def test_a_tutorial_that_passes_returns(self):
        def tutorial(backend):
            return None

        with mock.patch.dict(self.cases.TUTORIALS, {"tutorial/probe": tutorial}):
            self.cases.run_tutorial("tutorial/probe", "amd")


if __name__ == "__main__":
    unittest.main()
