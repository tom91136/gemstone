import importlib.util
import json
import os
import subprocess
import sys
import tempfile
import textwrap
import types
import unittest
import unittest.mock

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
if os.environ.get("CONFORMANCE_CUPY_SELECTED"):
    with open(os.environ["CONFORMANCE_CUPY_SELECTED"]) as handle:
        selected = handle.read()
    with open(os.environ["FAKE_PYTEST_ARGV"] + ".selected", "w") as handle:
        handle.write(selected)
sys.stdout.write(os.environ["FAKE_PYTEST_OUTPUT"] + "\\n")
sys.exit(int(os.environ["FAKE_PYTEST_STATUS"]))
"""

FAKE_PYTEST_PACKAGE = """
import json
import os
import sys
import types


def hookimpl(*args, **kwargs):
    if args and callable(args[0]) and not kwargs:
        return args[0]
    return lambda function: function


def main(args, plugins=()):
    with open(os.environ["FAKE_PYTEST_ARGV"], "w") as handle:
        json.dump(list(args), handle)
    if "no:terminal" in args and ("-q" in args or "--no-header" in args):
        sys.stderr.write("ERROR: usage: unrecognized arguments: -q --no-header\\n")
        return 4
    items = [types.SimpleNamespace(nodeid=case) for case in json.loads(os.environ.get("FAKE_PYTEST_ITEMS", "[]"))]
    deselected = []
    for plugin in plugins:
        if hasattr(plugin, "pytest_collection_modifyitems"):
            config = types.SimpleNamespace(
                hook=types.SimpleNamespace(pytest_deselected=lambda items: deselected.extend(items))
            )
            plugin.pytest_collection_modifyitems(config, items)
    with open(os.environ["FAKE_PYTEST_ARGV"] + ".kept", "w") as handle:
        json.dump([item.nodeid for item in items], handle)
    with open(os.environ["FAKE_PYTEST_ARGV"] + ".dropped", "w") as handle:
        json.dump([item.nodeid for item in deselected], handle)
    session = types.SimpleNamespace(shouldstop=False)
    for plugin in plugins:
        if hasattr(plugin, "pytest_sessionstart"):
            plugin.pytest_sessionstart(session)
    for event in json.loads(os.environ.get("FAKE_PYTEST_EVENTS", "[]")):
        for plugin in plugins:
            if event["event"] == "start" and hasattr(plugin, "pytest_runtest_logstart"):
                plugin.pytest_runtest_logstart(event["nodeid"], None)
            elif event["event"] == "report" and hasattr(plugin, "pytest_runtest_logreport"):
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


def load_pytest_plugin():
    path = os.path.join(os.path.dirname(SCRIPT), "cupy_cases_pytest.py")
    spec = importlib.util.spec_from_file_location("cupy_cases_pytest", path)
    module = importlib.util.module_from_spec(spec)
    saved = sys.modules.get("pytest")
    sys.modules["pytest"] = types.SimpleNamespace(
        hookimpl=lambda *args, **kwargs: args[0] if args and callable(args[0]) and not kwargs else (lambda function: function)
    )
    try:
        spec.loader.exec_module(module)
    finally:
        if saved is None:
            del sys.modules["pytest"]
        else:
            sys.modules["pytest"] = saved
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

    def run_script(self, arguments, pytest_output="", pytest_status=0, cases=(), devices={}):
        environment = dict(
            self.environment,
            FAKE_PYTEST_OUTPUT=pytest_output,
            FAKE_PYTEST_STATUS=str(pytest_status),
            FAKE_PYTEST_CASES=json.dumps([[case, devices.get(case.rsplit("::", 1)[-1], 0)] for case in cases]),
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
        self.assertEqual(arguments[-1], "cupy_tests/test_x.py")

    def test_single_case_selects_by_node_id_through_the_plugin(self):
        identity = "cupy_tests/test_x.py::TestNdarrayTakeWithInt_param_1_{axis=None, indices=[0, 1]}::test_take"
        status, output = self.run_case(identity, "1 passed in 0.01s")
        self.assertEqual(status, 0, output)
        arguments = self.pytest_arguments()
        self.assertIn("cupy_cases_pytest", arguments)
        self.assertEqual(arguments[-1], "cupy_tests/test_x.py")
        self.assertNotIn(identity, arguments)
        with open(os.path.join(self.directory.name, "argv.json.selected")) as handle:
            self.assertEqual(handle.read(), identity + "\n")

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

    def test_listing_gives_the_device_count_a_case_requires(self):
        status, output = self.run_script(
            ["--list"], cases=["cupy_tests/test_x.py::T::two", "cupy_tests/test_x.py::T::one"], devices={"two": 2}
        )
        self.assertEqual(status, 0, output)
        self.assertIn("cupy_tests/test_x.py::T::two\tcupy_tests/test_x.py\t2\n", output)
        self.assertIn("cupy_tests/test_x.py::T::one\tcupy_tests/test_x.py\n", output)

    def collected(self, *items):
        plugin = load_pytest_plugin()
        path = os.path.join(self.directory.name, "collected.jsonl")
        with unittest.mock.patch.dict(os.environ, CONFORMANCE_CUPY_CASES_FILE=path):
            plugin.pytest_collection_finish(types.SimpleNamespace(items=list(items)))
        with open(path) as handle:
            return [json.loads(line) for line in handle]

    @staticmethod
    def item(nodeid, *marks):
        return types.SimpleNamespace(
            nodeid=nodeid,
            iter_markers=lambda name: [mark for mark in marks if mark.name == name],
            get_closest_marker=lambda name: next((mark for mark in marks if mark.name == name), None),
        )

    @staticmethod
    def mark(name, **kwargs):
        return types.SimpleNamespace(name=name, args=(), kwargs=kwargs)

    def test_collection_reads_the_device_count_from_the_multi_gpu_mark(self):
        multi_gpu = self.mark("multi_gpu")
        records = self.collected(
            self.item("plain"),
            self.item("other skip", self.mark("skipif", reason="2 GPUs required")),
            self.item("two", multi_gpu, self.mark("skipif", reason="2 GPUs required")),
            self.item(
                "class and method",
                multi_gpu,
                self.mark("skipif", reason="6 GPUs required"),
                self.mark("skipif", reason="needs SciPy"),
                self.mark("skipif", reason="2 GPUs required"),
            ),
        )
        self.assertEqual(records, [["plain", 0], ["other skip", 0], ["two", 2], ["class and method", 6]])

    def test_collection_rejects_a_multi_gpu_mark_without_a_count(self):
        with self.assertRaisesRegex(ValueError, "multi"):
            self.collected(self.item("multi", self.mark("multi_gpu")))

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

    def test_both_error_name_spellings_classify_the_same(self):
        module = load_script()
        self.assertEqual(module.error_name("CUDA_ERROR_NOT_SUPPORTED"), module.error_name("cudaErrorNotSupported"))
        self.assertEqual(module.error_name("cudaErrorNotSupported"), "NOT_SUPPORTED")
        self.assertIsNone(module.error_name("cudaError_t status"))
        for text in (
            "cupy_backends.cuda.api.runtime.CUDARuntimeError: cudaErrorInvalidValue: invalid argument",
            "CUDA_ERROR_INVALID_VALUE",
        ):
            with self.subTest(text=text):
                self.assertEqual(module.classify(text), "emulator defect")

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

    def run_batch(self, cases, events, items=None):
        path = os.path.join(self.directory.name, "cases.txt")
        module = load_script()
        with open(path, "w") as handle:
            handle.write("".join(module.encode(case) + "\n" for case in cases))
        environment = dict(
            self.environment,
            FAKE_PYTEST_EVENTS=json.dumps(events),
            FAKE_PYTEST_ITEMS=json.dumps(cases if items is None else items),
        )
        completed = subprocess.run(
            [sys.executable, SCRIPT, "--batch", path],
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            text=True,
            env=environment,
        )
        return completed.returncode, completed.stdout

    def kept(self):
        with open(os.path.join(self.directory.name, "argv.json.kept")) as handle:
            return json.load(handle)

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
        self.assertEqual(arguments[-1], "cupy_tests/test_x.py")
        self.assertIn("no:terminal", arguments)
        self.assertEqual(self.kept(), cases)
        self.assertEqual(
            [(name, code) for name, _, code in self.batch_records(output)], [(cases[0], 0), (cases[1], 0)]
        )

    def test_batch_escapes_begin_markers_and_decodes_the_case_list(self):
        case = "cupy_tests/test_x.py::T::test[value=array([[1.,\n 2.]]), path='a\\b']"
        events = self.phases(case)
        status, output = self.run_batch([case], events, items=[case])
        self.assertEqual(status, 0, output)
        module = load_script()
        encoded = module.encode(case)
        self.assertNotIn("\n", encoded)
        record = self.batch_records(output)[0]
        self.assertEqual(record[0], encoded)
        self.assertEqual(record[2], 0)
        self.assertEqual(self.kept(), [case])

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

    def test_batch_failure_includes_captured_sections_without_other_cases_text(self):
        case = "cupy_tests/test_x.py::T::c"
        events = self.phases(case, call="failed", text="AssertionError: 3 != 4", sections=[("Captured stdout call", "noise")])
        status, output = self.run_batch([case], events)
        self.assertEqual(status, 0, output)
        (record,) = self.batch_records(output)
        self.assertEqual(record[2], 1)
        self.assertIn("noise", "\n".join(record[1]))
        self.assertNotIn("CUDA_ERROR", "\n".join(record[1]))
        self.assertEqual(self.classification("\n".join(record[1])), "unclassified")

    def test_batch_skips_report_the_skip_status_and_xfails_pass(self):
        cases = ["cupy_tests/test_x.py::T::a", "cupy_tests/test_x.py::T::b", "cupy_tests/test_x.py::T::c"]
        events = (
            self.phases(cases[0], setup="skipped")
            + self.phases(cases[1], call="skipped", xfail=True)
            + self.phases(cases[2], call="skipped")
        )
        status, output = self.run_batch(cases, events)
        self.assertEqual(status, 0, output)
        self.assertEqual([code for _, _, code in self.batch_records(output)], [SKIP_STATUS, 0, SKIP_STATUS])

    def test_batch_failure_in_teardown_fails_the_case(self):
        case = "cupy_tests/test_x.py::T::a"
        events = [
            {"event": "start", "nodeid": case},
            {"event": "report", "when": "setup", "outcome": "passed"},
            {"event": "report", "when": "call", "outcome": "passed"},
            {"event": "report", "when": "teardown", "outcome": "failed", "text": "RuntimeError: teardown"},
        ]
        status, output = self.run_batch([case], events)
        self.assertEqual(status, 0, output)
        self.assertEqual(self.batch_records(output)[0][2], 1)

    def stopped(self):
        with open(os.path.join(self.directory.name, "argv.json.stop")) as handle:
            return handle.read() != "False"

    def test_selector_keeps_ids_pytest_cannot_resolve(self):
        plugin = load_pytest_plugin()
        identities = [
            "cupy_tests/core_tests/test_ndarray.py::TestNdarrayTakeWithInt_param_1_{axis=None, indices=[0, 1]}::test_take",
            "cupy_tests/logic_tests/test_type_test.py::TestIsFortran_param_0_{value=array([[1., 1.],\n       [1., 1.]])}::test",
            "cupy_tests/core_tests/test_ndarray.py::TestSize::test_size_with_axis",
        ]
        selector = plugin.CaseSelector(identities[:2])
        items = [types.SimpleNamespace(nodeid=identity) for identity in identities]
        dropped = []
        config = types.SimpleNamespace(hook=types.SimpleNamespace(pytest_deselected=lambda items: dropped.extend(items)))
        selector.pytest_collection_modifyitems(config, items)
        self.assertEqual([item.nodeid for item in items], identities[:2])
        self.assertEqual([item.nodeid for item in dropped], identities[2:])

    def test_unreported_entry_points_names_the_api_gap(self):
        module = load_script()
        absent, unreported = module.unreported_entry_points(
            ["cuCtxCreate", "cuGraphMemTrim", "cuLaunchKernel"],
            ["cuCtxCreate_v2", "cuLaunchKernel"],
            ["cuGraphMemTrim"],
        )
        self.assertEqual(absent, ["cuGraphMemTrim"])
        self.assertEqual(unreported, [])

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
