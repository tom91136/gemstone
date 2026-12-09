import importlib.util
import json
import os
import subprocess
import sys
import tempfile
import textwrap
import unittest

SCRIPT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "interpreters", "python", "cupy_cases.py")
CONFIG = os.path.abspath(os.path.join(os.path.dirname(SCRIPT), "cupy.ini"))
SKIP_STATUS = 4

FAKE_PYTEST = """
import json
import os
import sys

with open(os.environ["FAKE_PYTEST_ARGV"], "w") as handle:
    json.dump(sys.argv[1:], handle)
if os.environ.get("CONFORMANCE_CUPY_CASES_FILE"):
    with open(os.environ["CONFORMANCE_CUPY_CASES_FILE"], "w") as handle:
        for case in json.loads(os.environ.get("FAKE_PYTEST_CASES", "[]")):
            handle.write(json.dumps(case) + "\\n")
sys.stdout.write(os.environ["FAKE_PYTEST_OUTPUT"] + "\\n")
sys.exit(int(os.environ["FAKE_PYTEST_STATUS"]))
"""

FAKE_PYTEST_PACKAGE = """
import json
import os
import sys
import types


def main(args, plugins=()):
    with open(os.environ["FAKE_PYTEST_ARGV"], "w") as handle:
        json.dump(list(args), handle)
    if "no:terminal" in args and ("-q" in args or "--no-header" in args):
        sys.stderr.write("ERROR: usage: unrecognized arguments: -q --no-header\\n")
        return 4
    session = types.SimpleNamespace(shouldstop=False)
    for plugin in plugins:
        if hasattr(plugin, "pytest_sessionstart"):
            plugin.pytest_sessionstart(session)
    for event in json.loads(os.environ.get("FAKE_PYTEST_EVENTS", "[]")):
        for plugin in plugins:
            if event["event"] == "start":
                plugin.pytest_runtest_logstart(event["nodeid"], None)
            else:
                report = types.SimpleNamespace(
                    when=event["when"],
                    passed=event["outcome"] == "passed",
                    failed=event["outcome"] == "failed",
                    skipped=event["outcome"] == "skipped",
                    longreprtext=event.get("text", ""),
                    sections=[tuple(section) for section in event.get("sections", [])],
                )
                if event.get("xfail"):
                    report.wasxfail = ""
                plugin.pytest_runtest_logreport(report)
        if session.shouldstop:
            break
    with open(os.environ["FAKE_PYTEST_ARGV"] + ".stop", "w") as handle:
        handle.write(str(session.shouldstop))
    return int(os.environ.get("FAKE_PYTEST_STATUS", "0"))
"""


def load_script():
    spec = importlib.util.spec_from_file_location("cupy_cases", SCRIPT)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


class CupyCases(unittest.TestCase):
    def setUp(self):
        self.directory = tempfile.TemporaryDirectory()
        self.addCleanup(self.directory.cleanup)
        root = self.directory.name
        self.write("pytest/__init__.py", FAKE_PYTEST_PACKAGE)
        self.write("pytest/__main__.py", FAKE_PYTEST)
        self.write("tests-root/conftest.py", "")
        self.write("tests-root/cupy_tests/__init__.py", "")
        self.environment = dict(
            os.environ,
            PYTHONPATH=root,
            PYTHONNOUSERSITE="1",
            PYTHONDONTWRITEBYTECODE="1",
            CONFORMANCE_CUPY_TEST_ROOT=os.path.join(root, "tests-root"),
            FAKE_PYTEST_ARGV=os.path.join(root, "argv.json"),
        )

    def write(self, relative, content):
        path = os.path.join(self.directory.name, relative)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "w") as handle:
            handle.write(textwrap.dedent(content))

    def run_script(self, arguments, pytest_output="", pytest_status=0, cases=()):
        environment = dict(
            self.environment,
            FAKE_PYTEST_OUTPUT=pytest_output,
            FAKE_PYTEST_STATUS=str(pytest_status),
            FAKE_PYTEST_CASES=json.dumps(list(cases)),
        )
        completed = subprocess.run(
            [sys.executable, SCRIPT, *arguments],
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            text=True,
            env=environment,
        )
        return completed.returncode, completed.stdout

    def run_case(self, case, pytest_output="", pytest_status=0):
        return self.run_script(["--case", case], pytest_output, pytest_status)

    def pytest_arguments(self):
        with open(os.path.join(self.directory.name, "argv.json")) as handle:
            return json.load(handle)

    def assertUsesShippedConfiguration(self, arguments):
        self.assertIn("-c", arguments)
        self.assertEqual(arguments[arguments.index("-c") + 1], CONFIG)
        self.assertIn("--rootdir", arguments)
        self.assertEqual(
            arguments[arguments.index("--rootdir") + 1], os.path.join(self.directory.name, "tests-root")
        )

    def classification(self, output):
        markers = [line for line in output.splitlines() if line.startswith("conformance-classification: ")]
        self.assertLessEqual(len(markers), 1, output)
        return markers[0].split(": ", 1)[1] if markers else None

    def test_passing_test_exits_zero(self):
        status, output = self.run_case("cupy_tests/test_x.py::T::test", "1 passed in 0.01s")
        self.assertEqual(status, 0, output)
        self.assertIsNone(self.classification(output))

    def test_cases_run_pytest_with_the_shipped_configuration(self):
        status, output = self.run_case("cupy_tests/test_x.py::T::test", "1 passed in 0.01s")
        self.assertEqual(status, 0, output)
        arguments = self.pytest_arguments()
        self.assertUsesShippedConfiguration(arguments)
        self.assertEqual(arguments[-1], "cupy_tests/test_x.py::T::test")

    def test_listing_collects_with_the_shipped_configuration(self):
        status, output = self.run_script(["--list"], cases=["cupy_tests/test_x.py::T::test"])
        self.assertEqual(status, 0, output)
        self.assertIn("cupy_tests/test_x.py::T::test\tcupy_tests/test_x.py\n", output)
        self.assertIn("inventory/cupy\n", output)
        self.assertIn("smoke/cupy_vector_add\n", output)
        arguments = self.pytest_arguments()
        self.assertIn("--collect-only", arguments)
        self.assertUsesShippedConfiguration(arguments)

    def test_listing_escapes_control_characters_in_identities(self):
        status, output = self.run_script(["--list"], cases=["cupy_tests/test_x.py::T::test[value=array([[1.,\n 2.]])]"])
        self.assertEqual(status, 0, output)
        self.assertIn("cupy_tests/test_x.py::T::test[value=array([[1.,\\n 2.]])]\tcupy_tests/test_x.py\n", output)

    def test_identity_escaping_round_trips(self):
        module = load_script()
        identity = "cupy_tests/test_x.py::T::test[value=array([[1.,\n 2.]]), path='a\\b']"
        encoded = module.encode(identity)
        self.assertNotIn("\n", encoded)
        self.assertEqual(module.decode(encoded), identity)

    def test_skipped_test_reports_the_skip_status(self):
        status, output = self.run_case(
            "cupy_tests/test_x.py::T::test", "SKIPPED [1] x.py:3: needs a device\n1 skipped in 0.01s"
        )
        self.assertEqual(status, SKIP_STATUS, output)
        self.assertIsNone(self.classification(output))

    def test_pytest_usage_error_is_a_failure_not_a_skip(self):
        status, output = self.run_case(
            "cupy_tests/test_x.py::T::test", "ERROR: file or directory not found", pytest_status=4
        )
        self.assertEqual(status, 1, output)

    def test_no_tests_collected_is_a_failure(self):
        status, output = self.run_case("cupy_tests/test_x.py::T::test", "no tests ran in 0.01s", pytest_status=5)
        self.assertEqual(status, 1, output)

    def test_gemstone_error_code_is_an_emulator_defect(self):
        status, output = self.run_case(
            "cupy_tests/test_x.py::T::test",
            "cupy_backends.cuda.api.runtime.CUDARuntimeError: cudaErrorNotSupported: operation not supported\n"
            "CUDA_ERROR_NOT_SUPPORTED\n1 failed",
            1,
        )
        self.assertEqual(status, 1, output)
        self.assertEqual(self.classification(output), "emulator defect")

    def test_missing_symbol_is_a_missing_entry_point(self):
        status, output = self.run_case("cupy_tests/test_x.py::T::test", "CUDA_ERROR_NOT_FOUND\n1 failed", 1)
        self.assertEqual(self.classification(output), "missing entry point")

    def test_missing_kernel_image_is_missing_code(self):
        status, output = self.run_case(
            "cupy_tests/test_x.py::T::test", "CUDA_ERROR_NO_BINARY_FOR_GPU: no kernel image is available\n1 failed", 1
        )
        self.assertEqual(self.classification(output), "missing code for the target")

    def test_known_package_mismatches_are_not_emulator_defects(self):
        status, output = self.run_case(
            "cupy_tests/test_x.py::T::test",
            "TypeError: sum() takes no keyword arguments\n1 failed",
            1,
        )
        self.assertEqual(status, 1, output)
        self.assertEqual(self.classification(output), "package mismatch")

    def test_unexplained_failure_is_unclassified(self):
        status, output = self.run_case("cupy_tests/test_x.py::T::test", "AssertionError: 3 != 4\n1 failed", 1)
        self.assertEqual(status, 1, output)
        self.assertEqual(self.classification(output), "unclassified")

    def run_batch(self, cases, events):
        path = os.path.join(self.directory.name, "cases.txt")
        with open(path, "w") as handle:
            handle.write("".join(case + "\n" for case in cases))
        environment = dict(self.environment, FAKE_PYTEST_EVENTS=json.dumps(events))
        completed = subprocess.run(
            [sys.executable, SCRIPT, "--batch", path],
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            text=True,
            env=environment,
        )
        return completed.returncode, completed.stdout

    def batch_records(self, output):
        records = []
        for line in output.splitlines():
            if line.startswith("conformance-case-begin: "):
                records.append([line.split(": ", 1)[1], [], None])
            elif line.startswith("conformance-case-end: "):
                records[-1][2] = int(line.split(": ", 1)[1])
            elif records and records[-1][2] is None:
                records[-1][1].append(line)
        return records

    @staticmethod
    def phases(nodeid, call="passed", setup="passed", text="", sections=(), xfail=False):
        events = [{"event": "start", "nodeid": nodeid}]
        events.append({"event": "report", "when": "setup", "outcome": setup})
        if setup == "passed":
            events.append(
                {"event": "report", "when": "call", "outcome": call, "text": text, "sections": list(sections), "xfail": xfail}
            )
        events.append({"event": "report", "when": "teardown", "outcome": "passed"})
        return events

    def test_batch_runs_every_case_in_one_pytest_with_the_shipped_configuration(self):
        cases = ["cupy_tests/test_x.py::T::a", "cupy_tests/test_x.py::T::b[1]"]
        events = self.phases(cases[0]) + self.phases(cases[1])
        status, output = self.run_batch(cases, events)
        self.assertEqual(status, 0, output)
        arguments = self.pytest_arguments()
        self.assertUsesShippedConfiguration(arguments)
        self.assertEqual(arguments[-2:], cases)
        self.assertIn("no:terminal", arguments)
        self.assertEqual(
            [(name, code) for name, _, code in self.batch_records(output)], [(cases[0], 0), (cases[1], 0)]
        )

    def test_batch_failure_prints_its_text_and_classification_before_its_end_marker(self):
        cases = ["cupy_tests/test_x.py::T::a", "cupy_tests/test_x.py::T::b"]
        events = self.phases(cases[0]) + self.phases(
            cases[1], call="failed", text="cupy_backends.cuda.api.runtime.CUDARuntimeError: CUDA_ERROR_NOT_SUPPORTED"
        )
        status, output = self.run_batch(cases, events)
        self.assertEqual(status, 0, output)
        first, second = self.batch_records(output)
        self.assertEqual(first, [cases[0], [], 0])
        self.assertEqual(second[2], 1)
        self.assertIn("CUDA_ERROR_NOT_SUPPORTED", "\n".join(second[1]))
        self.assertEqual(self.classification("\n".join(second[1])), "emulator defect")

    def test_batch_stops_after_a_failed_case_and_not_after_a_skip(self):
        cases = ["cupy_tests/test_x.py::T::a", "cupy_tests/test_x.py::T::b", "cupy_tests/test_x.py::T::c"]
        events = (
            self.phases(cases[0], call="skipped")
            + self.phases(cases[1], call="failed", text="AssertionError")
            + self.phases(cases[2])
        )
        status, output = self.run_batch(cases, events)
        self.assertEqual(status, 0, output)
        self.assertEqual(
            [(name, code) for name, _, code in self.batch_records(output)], [(cases[0], SKIP_STATUS), (cases[1], 1)]
        )
        self.assertTrue(self.stopped())

    def stopped(self):
        with open(os.path.join(self.directory.name, "argv.json.stop")) as handle:
            return handle.read() != "False"

    def test_inventory_log_parses_libcuda_entry_points(self):
        module = load_script()
        text = textwrap.dedent(
            """\
            [CUPY_DEBUG_LIBRARY_LOAD] Library "libcuda.so.1" loaded
            [CUPY_DEBUG_LIBRARY_LOAD] Library "libcublas.so.13" loaded
            [CUPY_DEBUG_LIBRARY_LOAD] libcuda.so.1 (cuInit): function loaded
            [CUPY_DEBUG_LIBRARY_LOAD] libcuda.so.1 (cuLaunchKernel): function loaded
            [CUPY_DEBUG_LIBRARY_LOAD] libcuda.so.1 (cuGraphMemTrim): function not found
            [CUPY_DEBUG_LIBRARY_LOAD] libcublas.so.13 (cublasCreate): function loaded
            """
        )
        resolved, missing = module.parse_load_log(text)
        self.assertEqual(resolved, ["cuInit", "cuLaunchKernel"])
        self.assertEqual(missing, ["cuGraphMemTrim"])


if __name__ == "__main__":
    unittest.main()
