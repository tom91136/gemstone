"""CuPy conformance cases for gemstone.

The program speaks the conformance `cases` protocol: --list prints one case per line, --case runs one of them.
Cases are the package's own pytest node identifiers (paths relative to the installed CuPy test tree) plus a driver
entry-point inventory and a kernel smoke case. Every failure prints a conformance-classification marker derived from
its output. A pytest case lists its test module as its batch group, and --batch runs the cases named in a file in one
pytest process, bracketing each with conformance-case-begin and conformance-case-end markers.
"""

import argparse
import contextlib
import io
import json
import os
import re
import subprocess
import sys
import tempfile
import traceback


SKIP_STATUS = 4
HERE = os.path.dirname(os.path.abspath(__file__))
TEST_ROOT = os.environ.get("CONFORMANCE_CUPY_TEST_ROOT") or os.path.join(HERE, "cupy-tests")
PYTEST_CONFIG = os.path.join(HERE, "cupy.ini")

PACKAGE_MISMATCHES = (
    re.compile(r"TypeError: .*takes no keyword arguments"),
    re.compile(r"AttributeError: module 'numpy' has no attribute"),
)


ERROR_NAME = re.compile(r"(?:CUDA_ERROR_|cudaError(?=[A-Z]))([A-Za-z0-9_]+)")


def error_name(text):
    match = ERROR_NAME.search(text)
    if not match:
        return None
    name = match.group(1)
    if name.isupper() or "_" in name:
        return name.upper()
    return re.sub(r"(?<=[a-z0-9])(?=[A-Z])", "_", name).upper()


def classify(text):
    if "no kernel image is available" in text or "invalid device function" in text:
        return "missing code for the target"
    if "CUDA_ERROR_NOT_FOUND" in text or "SYMBOL_NOT_FOUND" in text:
        return "missing entry point"
    if error_name(text):
        return "emulator defect"
    if any(pattern.search(text) for pattern in PACKAGE_MISMATCHES):
        return "package mismatch"
    return "unclassified"


ESCAPES = {"\\": "\\\\", "\n": "\\n", "\r": "\\r", "\t": "\\t"}
UNESCAPES = {"\\": "\\", "n": "\n", "r": "\r", "t": "\t"}


def encode(identity):
    return "".join(ESCAPES.get(character, character) for character in identity)


def decode(identity):
    result = []
    characters = iter(identity)
    for character in characters:
        if character == "\\":
            result.append(UNESCAPES[next(characters)])
        else:
            result.append(character)
    return "".join(result)


def report(kind):
    print(f"conformance-classification: {kind}")


def tests_root():
    return TEST_ROOT


def pytest_command(root, *arguments):
    return [sys.executable, "-m", "pytest", "-c", PYTEST_CONFIG, "--rootdir", root, "-p", "no:cacheprovider", *arguments]


def pytest_environment(**updates):
    paths = filter(None, [HERE, os.environ.get("PYTHONPATH")])
    return dict(os.environ, PYTHONPATH=os.pathsep.join(paths), **updates)


def list_pytest_cases(root):
    descriptor, path = tempfile.mkstemp(prefix="cupy-cases-", suffix=".jsonl")
    os.close(descriptor)
    try:
        completed = subprocess.run(
            pytest_command(root, "--collect-only", "-q", "--no-header", "-p", "cupy_cases_pytest", "."),
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            text=True,
            env=pytest_environment(CONFORMANCE_CUPY_CASES_FILE=path),
            cwd=root,
        )
        if completed.returncode != 0:
            sys.stderr.write(completed.stdout)
            raise SystemExit(f"pytest collection failed with status {completed.returncode}")
        with open(path) as handle:
            return [(encode(identity), devices) for identity, devices in map(json.loads, filter(str.strip, handle))]
    finally:
        os.unlink(path)


def inventory_steps():
    import cupy
    import cupyx.scipy.sparse

    def raw_kernel():
        source = """
extern "C" __global__ void add(const float* x, const float* y, float* out, int n) {
  int i = blockDim.x * blockIdx.x + threadIdx.x;
  if (i < n) out[i] = x[i] + y[i];
}
"""
        kernel = cupy.RawKernel(source, "add")
        size = 1024
        x = cupy.arange(size, dtype=cupy.float32)
        y = x * 2
        out = cupy.zeros_like(x)
        kernel(((size + 127) // 128,), (128,), (x, y, out, cupy.int32(size)))
        cupy.testing.assert_allclose(out, x + y)

    def cublas():
        a = cupy.arange(64, dtype=cupy.float32).reshape(8, 8)
        cupy.matmul(a, a)

    def cufft():
        cupy.fft.fft(cupy.arange(64, dtype=cupy.float32).reshape(8, 8))

    def curand():
        cupy.random.rand(16)

    def cusparse():
        a = cupyx.scipy.sparse.random(16, 16, density=0.2, format="csr")
        a @ a

    def cusolver():
        a = cupy.eye(8, dtype=cupy.float32) * 3
        cupy.linalg.solve(a, cupy.ones(8, dtype=cupy.float32))

    from cupy_backends.cuda.api import driver

    return [
        ("array", lambda: cupy.arange(16).reshape(4, 4).sum()),
        ("raw kernel", raw_kernel),
        ("driver", driver.ctxGetCurrent),
        ("cublas", cublas),
        ("cufft", cufft),
        ("curand", curand),
        ("cusparse", cusparse),
        ("cusolver", cusolver),
    ]


def parse_load_log(text):
    resolved = {}
    missing = {}
    for library, name, state in re.findall(r"(\S+) \((cu\w+)\): function (loaded|not found)", text):
        if library != "libcuda.so.1":
            continue
        target = resolved if state == "loaded" else missing
        target[name] = True
    return sorted(resolved), sorted(missing)


def driver_entry_points():
    from cupy_backends.cuda.api import driver

    helpers = {"check_status", "get_build_version"}
    functions = [
        name
        for name in dir(driver)
        if not name.startswith("_")
        and name not in helpers
        and callable(getattr(driver, name))
        and not isinstance(getattr(driver, name), type)
    ]
    return sorted(f"cu{name[0].upper()}{name[1:]}" for name in functions)


def unreported_entry_points(expected, resolved, missing):
    def base(name):
        return re.sub(r"_v[0-9]+$", "", name)

    resolved = {base(name) for name in resolved}
    missing = {base(name) for name in missing}
    absent = sorted(set(expected) & missing)
    unreported = sorted(set(expected) - resolved - missing)
    return absent, unreported


def loaded_libraries():
    pattern = re.compile(r"^lib(cuda|cudart|nvrtc|nvJitLink|cublas|cufft|curand|cusparse|cusolver|nvml)\b")
    names = set()
    with open("/proc/self/maps") as handle:
        for line in handle:
            fields = line.split()
            if fields and pattern.match(os.path.basename(fields[-1])):
                names.add(os.path.basename(fields[-1]))
    return sorted(names)


def inventory():
    os.environ["CUPY_DEBUG_LIBRARY_LOAD"] = "1"
    log = io.StringIO()
    with contextlib.redirect_stderr(log):
        import cupy

        print(f"cupy: {cupy.__version__}")
        print(f"libcuda: driver API {cupy.cuda.runtime.driverGetVersion()}")
        print(f"libcudart: runtime API {cupy.cuda.runtime.runtimeGetVersion()}")
        print(f"device: {cupy.cuda.runtime.getDeviceProperties(0)['name'].decode()!r}")
        for name, step in inventory_steps():
            try:
                step()
                outcome = "ok"
            except Exception as error:
                outcome = f"{type(error).__name__}: {error}"
            print(f"{name}: {outcome}")

    resolved, missing = parse_load_log(log.getvalue())
    expected = driver_entry_points()
    absent, unreported = unreported_entry_points(expected, resolved, missing)
    libraries = loaded_libraries()
    print(f"driver libraries loaded: {', '.join(libraries) if libraries else 'none'}")
    print(f"entry points resolved by libcuda: {len(resolved)}")
    print(f"missing entry points resolved by libcuda: {len(missing)}")
    for name in missing:
        print(f"  {name}")
    print(f"driver entry points of the cupy API: {len(expected)}")
    print(f"missing entry points of the cupy API: {len(absent)}")
    for name in absent:
        print(f"  {name}")
    if unreported:
        print(f"entry points of the cupy API that libcuda did not report: {len(unreported)}")
        for name in unreported:
            print(f"  {name}")
    if absent:
        report("missing entry point")
        raise SystemExit(1)


def smoke_vector_add():
    import numpy
    import cupy

    source = """
extern "C" __global__ void add(const float* x, const float* y, float* out, int n) {
  int i = blockDim.x * blockIdx.x + threadIdx.x;
  if (i < n) out[i] = x[i] + y[i];
}
"""
    kernel = cupy.RawKernel(source, "add")
    size = 4096
    x = cupy.arange(size, dtype=cupy.float32)
    y = x * 2
    expected = x + y
    out = cupy.zeros_like(expected)
    print(f"device: {cupy.cuda.runtime.getDeviceProperties(0)['name'].decode()!r}")
    kernel(((size + 127) // 128,), (128,), (x, y, out, numpy.int32(size)))
    cupy.testing.assert_allclose(out, expected)
    print(f"vector add: {size} elements, sum {float(out.sum()):.1f}")


def pytest_outcomes(output):
    lines = [line for line in output.splitlines() if line.strip()]
    summary = lines[-1] if lines else ""
    return {
        outcome: int(count)
        for count, outcome in re.findall(r"(\d+) (passed|failed|skipped|xfailed|xpassed|errors?)", summary)
    }


class CaseMarkers:
    def __init__(self, stream):
        self.stream = stream
        self.text = []

    def emit(self, text):
        self.stream.write(text + "\n")
        self.stream.flush()

    def pytest_sessionstart(self, session):
        self.session = session

    def pytest_runtest_logstart(self, nodeid, location):
        self.text = []
        self.failed = self.skipped = self.passed = False
        self.emit(f"conformance-case-begin: {encode(nodeid)}")

    def pytest_runtest_logreport(self, report):
        if report.failed:
            self.failed = True
            sections = "".join(f"\n----- {name} -----\n{content}" for name, content in report.sections)
            self.text.append(report.longreprtext + sections)
            self.emit(self.text[-1])
        elif report.skipped and not hasattr(report, "wasxfail"):
            self.skipped = True
        elif report.passed and report.when == "call":
            self.passed = True
        if report.when == "teardown":
            if self.failed:
                self.emit(f"conformance-classification: {classify(chr(10).join(self.text))}")
            status = 1 if self.failed else SKIP_STATUS if self.skipped and not self.passed else 0
            if self.failed:
                self.session.shouldstop = "a failed case can leave the device context unusable"
            self.emit(f"conformance-case-end: {status}")


def module_of(identity):
    return identity.split("::", 1)[0]


def selected_identities(path):
    with open(path) as handle:
        return [decode(line.rstrip("\n")) for line in handle if line.strip()]


def run_batch(root, cases_path):
    import pytest

    from cupy_cases_pytest import CaseSelector

    identities = selected_identities(cases_path)
    stream = os.fdopen(os.dup(sys.stdout.fileno()), "w")
    os.chdir(root)
    plugins = ["-p", "no:cacheprovider", "-p", "no:terminal"]
    modules = sorted({module_of(identity) for identity in identities})
    pytest.main(
        ["-c", PYTEST_CONFIG, "--rootdir", root, *plugins, *modules],
        plugins=[CaseMarkers(stream), CaseSelector(identities)],
    )


def run_pytest(root, identity):
    identity = decode(identity)
    descriptor, path = tempfile.mkstemp(prefix="cupy-selected-", suffix=".txt")
    with os.fdopen(descriptor, "w") as handle:
        handle.write(identity + "\n")
    try:
        completed = subprocess.run(
            pytest_command(root, "-q", "--no-header", "-p", "cupy_cases_pytest", module_of(identity)),
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            text=True,
            env=pytest_environment(CONFORMANCE_CUPY_SELECTED=path),
            cwd=root,
        )
    finally:
        os.unlink(path)
    sys.stdout.write(completed.stdout)
    if completed.returncode == 0:
        outcomes = pytest_outcomes(completed.stdout)
        if outcomes.get("skipped", 0) > 0 and outcomes.get("passed", 0) == 0:
            raise SystemExit(SKIP_STATUS)
        raise SystemExit(0)
    report(classify(completed.stdout))
    raise SystemExit(1)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--list", action="store_true")
    parser.add_argument("--case")
    parser.add_argument("--batch")
    arguments = parser.parse_args()
    root = tests_root()
    if arguments.list:
        try:
            print("inventory/cupy")
            print("smoke/cupy_vector_add")
            for case, devices in list_pytest_cases(root):
                fields = [case, module_of(case), *([str(devices)] if devices else [])]
                print("\t".join(fields))
        except BrokenPipeError:
            devnull = os.open(os.devnull, os.O_WRONLY)
            os.dup2(devnull, sys.stdout.fileno())
            sys.exit(0)
        return
    if arguments.batch is not None:
        run_batch(root, arguments.batch)
        return
    if arguments.case is None:
        parser.error("--case is required unless --list or --batch is given")
    try:
        if arguments.case == "inventory/cupy":
            inventory()
        elif arguments.case == "smoke/cupy_vector_add":
            smoke_vector_add()
        else:
            run_pytest(root, arguments.case)
    except SystemExit:
        raise
    except Exception:
        text = traceback.format_exc()
        sys.stderr.write(text)
        report(classify(text))
        raise SystemExit(1)


if __name__ == "__main__":
    main()
