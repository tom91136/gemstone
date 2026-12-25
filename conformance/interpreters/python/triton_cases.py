"""Triton conformance cases for gemstone.

The program speaks the conformance `cases` protocol: --list prints one case per line, --case runs one of them.
Cases are a driver entry-point inventory, the tutorial kernels (vector add, softmax, matrix multiply), and the
package's own pytest node identifiers. Every failure prints a conformance-classification marker derived from its
output. A pytest case lists its test module as its batch group, and --batch runs the cases named in a file in one
pytest process, bracketing each with conformance-case-begin and conformance-case-end markers.
"""

import argparse
import ctypes
import os
import re
import subprocess
import sys
import tempfile
import traceback

import numpy as np
import triton
import triton.language as tl
from hip_runtime import preloaded_runtime
from hip_runtime import unimplemented_entry_points

SKIP_STATUS = 4
HERE = os.path.dirname(os.path.abspath(__file__))
PYTEST_CONFIG = os.path.join(HERE, "pytest-triton.ini")
TESTS_DIRECTORY = os.environ.get("TRITON_TESTS_DIRECTORY", os.path.join(HERE, "triton-tests"))

PACKAGE_MISMATCHES = (
    re.compile(r"requires (a )?(CUDA|HIP|AMD|NVIDIA)", re.IGNORECASE),
    re.compile(r"Unsupported (architecture|target|platform)", re.IGNORECASE),
    re.compile(r"not supported on this (platform|device|architecture)", re.IGNORECASE),
)


def classify(text):
    if "no kernel image is available" in text or "invalid device function" in text:
        return "missing code for the target"
    if "CUDA_ERROR_NOT_FOUND" in text or "SYMBOL_NOT_FOUND" in text or "Failed to retrieve" in text:
        return "missing entry point"
    if re.search(r"(CUDA|HIP|HSA)_ERROR_[A-Z_]+", text) or re.search(r"hipError[A-Za-z]+", text):
        return "emulator defect"
    if any(pattern.search(text) for pattern in PACKAGE_MISMATCHES):
        return "package mismatch"
    return "unclassified"


def report(kind):
    print(f"conformance-classification: {kind}")


class UnsupportedTarget(Exception):
    pass


def unsupported_target(text):
    try:
        arch = triton.runtime.driver.active.get_current_target().arch
    except Exception:
        return None
    if not isinstance(arch, str):
        return None
    match = re.search(rf"unsupported target: '{re.escape(arch)}'", text)
    return match.group(0) if match else None


def run_captured(call):
    with tempfile.TemporaryFile() as handle:
        saved = os.dup(2)
        os.dup2(handle.fileno(), 2)
        try:
            call()
            failure = None
        except BaseException as error:
            failure = error
        finally:
            os.dup2(saved, 2)
            os.close(saved)
        handle.seek(0)
        return handle.read().decode(errors="replace"), failure


def run_tutorial(name, backend):
    errors, failure = run_captured(lambda: TUTORIALS[name](backend))
    sys.stderr.write(errors)
    gap = unsupported_target(errors)
    if gap:
        raise UnsupportedTarget(gap)
    if failure is not None:
        raise failure


def triton_dtype(dtype):
    dtype = np.dtype(dtype)
    if dtype == np.bool_:
        return tl.int1
    return getattr(tl, dtype.name)


class Driver:
    """Device memory through the loaded driver, without a tensor framework."""

    def __init__(self, backend="cuda"):
        self.backend = backend
        self.preloaded = preloaded_runtime("libamdhip64.so") if backend == "amd" else None
        self.name = self.preloaded or ("libamdhip64.so" if backend == "amd" else "libcuda.so.1")
        self.lib = ctypes.CDLL(self.name)

    def symbol(self, name):
        function = getattr(self.lib, name, None)
        if function is None:
            raise RuntimeError(f"{name} is missing from {self.name}")
        return function

    def check(self, status, what):
        if status != 0:
            runtime = "HIP" if self.backend == "amd" else "CUDA"
            raise RuntimeError(f"{what} failed: {runtime}_ERROR {status}")

    def init(self):
        if self.backend == "amd":
            self.check(self.symbol("hipInit")(0), "hipInit")
            device = ctypes.c_int()
            self.check(self.symbol("hipGetDevice")(ctypes.byref(device)), "hipGetDevice")
            self.device = device.value
            return
        self.symbol("cuInit")(0)
        device = ctypes.c_int()
        self.symbol("cuDeviceGet")(ctypes.byref(device), 0)
        current = ctypes.c_void_p()
        self.symbol("cuCtxGetCurrent")(ctypes.byref(current))
        if not current:
            context = ctypes.c_void_p()
            self.symbol("cuDevicePrimaryCtxRetain")(ctypes.byref(context), device)
            self.symbol("cuCtxSetCurrent")(context)
        self.device = device.value

    def malloc(self, size):
        pointer = ctypes.c_void_p()
        if self.backend == "amd":
            self.check(self.symbol("hipMalloc")(ctypes.byref(pointer), ctypes.c_size_t(size)), f"hipMalloc({size})")
            return pointer
        status = self.symbol("cuMemAlloc_v2")(ctypes.byref(pointer), ctypes.c_size_t(size))
        if status != 0:
            raise RuntimeError(f"cuMemAlloc({size}) failed: CUDA_ERROR {status}")
        return pointer

    def free(self, pointer):
        if self.backend == "amd":
            self.symbol("hipFree")(pointer)
        else:
            self.symbol("cuMemFree_v2")(pointer)

    def copy_to(self, pointer, array):
        if self.backend == "amd":
            self.check(
                self.symbol("hipMemcpy")(pointer, array.ctypes.data_as(ctypes.c_void_p),
                                        ctypes.c_size_t(array.nbytes), 1), "hipMemcpy(host to device)")
            return
        status = self.symbol("cuMemcpyHtoD_v2")(pointer, array.ctypes.data_as(ctypes.c_void_p),
                                               ctypes.c_size_t(array.nbytes))
        if status != 0:
            raise RuntimeError(f"cuMemcpyHtoD failed: CUDA_ERROR {status}")

    def copy_from(self, array, pointer):
        if self.backend == "amd":
            self.check(
                self.symbol("hipMemcpy")(array.ctypes.data_as(ctypes.c_void_p), pointer,
                                        ctypes.c_size_t(array.nbytes), 2), "hipMemcpy(device to host)")
            return
        status = self.symbol("cuMemcpyDtoH_v2")(array.ctypes.data_as(ctypes.c_void_p), pointer,
                                               ctypes.c_size_t(array.nbytes))
        if status != 0:
            raise RuntimeError(f"cuMemcpyDtoH failed: CUDA_ERROR {status}")


class Buffer:
    def __init__(self, driver, array):
        self.driver = driver
        self.array = np.ascontiguousarray(array)
        self.dtype = triton_dtype(self.array.dtype)
        self.pointer = driver.malloc(self.array.nbytes)
        if self.array.nbytes:
            driver.copy_to(self.pointer, self.array)

    def data_ptr(self):
        return self.pointer.value

    def read(self):
        result = np.empty_like(self.array)
        if result.nbytes:
            self.driver.copy_from(result, self.pointer)
        return result

    def __del__(self):
        if getattr(self, "pointer", None):
            self.driver.free(self.pointer)


def launcher_path():
    utils = getattr(triton.runtime.driver.active, "utils", None)
    module = getattr(getattr(utils, "load_binary", None), "__self__", None)
    path = getattr(utils, "__file__", None) or getattr(module, "__file__", None)
    if not path:
        raise RuntimeError("no Triton launcher library is loaded")
    return path


def driver_entry_points(backend):
    directory = os.path.join(os.path.dirname(triton.__file__), "backends", "amd" if backend == "amd" else "nvidia")
    with open(os.path.join(directory, "driver.c")) as handle:
        source = handle.read()
    if backend == "amd":
        resolved = set(re.findall(r"FOR_EACH_(?:ERR|STR)_FN\(\s*(\w+)", source))
        prefix = "hip"
    else:
        resolved = set(re.findall(r"defineGetFunctionHandle\(\s*get\w+\s*,\s*(\w+)\s*\)", source))
        prefix = "cu"
    completed = subprocess.run(["nm", "-D", "--undefined-only", launcher_path()], stdout=subprocess.PIPE,
                               stderr=subprocess.STDOUT, text=True)
    if completed.returncode != 0:
        raise RuntimeError(f"nm failed: {completed.stdout}")
    linked = {line.split()[-1] for line in completed.stdout.splitlines() if line.split()[-1].startswith(prefix)}
    return sorted(resolved | linked)


def inventory(backend):
    driver = Driver(backend)
    driver.init()
    triton.runtime.driver.active.get_current_target()
    names = driver_entry_points(backend)
    version = ctypes.c_int()
    missing = []
    if backend == "amd":
        driver.symbol("hipRuntimeGetVersion")(ctypes.byref(version))
        query = driver.symbol("hipGetProcAddress")
        stubs = unimplemented_entry_points(driver.preloaded) if driver.preloaded else set()
        for name in names:
            status = query(name.encode(), ctypes.byref(ctypes.c_void_p()), version.value, 0, None)
            if status != 0 or name in stubs:
                missing.append(name)
        print(f"libamdhip64: driver API {version.value}")
    else:
        driver.symbol("cuDriverGetVersion")(ctypes.byref(version))
        query = driver.symbol("cuGetProcAddress")
        for name in names:
            result = ctypes.c_int()
            status = query(name.encode(), ctypes.byref(ctypes.c_void_p()), version.value, 0, ctypes.byref(result))
            if status != 0 or result.value != 0:
                missing.append(name)
        print(f"libcuda: driver API {version.value}")
    print(f"entry points called by triton: {len(names)}")
    print(f"missing entry points called by triton: {len(missing)}")
    for name in missing:
        print(f"  {name}")
    if missing:
        report("missing entry point")
        raise SystemExit(1)


@triton.jit
def vector_add_kernel(x_ptr, y_ptr, output_ptr, n_elements, BLOCK_SIZE: tl.constexpr):
    pid = tl.program_id(axis=0)
    block_start = pid * BLOCK_SIZE
    offsets = block_start + tl.arange(0, BLOCK_SIZE)
    mask = offsets < n_elements
    x = tl.load(x_ptr + offsets, mask=mask)
    y = tl.load(y_ptr + offsets, mask=mask)
    tl.store(output_ptr + offsets, x + y, mask=mask)


def tutorial_vector_add(backend):
    driver = Driver(backend)
    driver.init()
    size = 4096
    x = np.arange(size, dtype=np.float32)
    y = x * 2
    expected = x + y
    out = np.zeros_like(expected)
    x_buffer, y_buffer, out_buffer = Buffer(driver, x), Buffer(driver, y), Buffer(driver, out)
    block = 256
    vector_add_kernel[(size // block,)](x_buffer, y_buffer, out_buffer, size, BLOCK_SIZE=block)
    np.testing.assert_allclose(out_buffer.read(), expected)
    print(f"vector add: {size} elements, sum {out_buffer.read().sum():.1f}")


@triton.jit
def softmax_kernel(output_ptr, input_ptr, input_row_stride, output_row_stride, n_rows, n_cols,
                   BLOCK_SIZE: tl.constexpr):
    row_start = tl.program_id(0)
    row_step = tl.num_programs(0)
    for row_idx in tl.range(row_start, n_rows, row_step):
        row_start_ptr = input_ptr + row_idx * input_row_stride
        col_offsets = tl.arange(0, BLOCK_SIZE)
        input_ptrs = row_start_ptr + col_offsets
        mask = col_offsets < n_cols
        row = tl.load(input_ptrs, mask=mask, other=-float("inf"))
        row_minus_max = row - tl.max(row, axis=0)
        numerator = tl.exp(row_minus_max)
        denominator = tl.sum(numerator, axis=0)
        softmax_output = numerator / denominator
        output_row_start_ptr = output_ptr + row_idx * output_row_stride
        output_ptrs = output_row_start_ptr + col_offsets
        tl.store(output_ptrs, softmax_output, mask=mask)


def tutorial_softmax(backend):
    driver = Driver(backend)
    driver.init()
    rows, columns = 182, 781
    rng = np.random.default_rng(0)
    x = rng.standard_normal((rows, columns), dtype=np.float32)
    expected = np.exp(x - x.max(axis=1, keepdims=True))
    expected /= expected.sum(axis=1, keepdims=True)
    out = np.zeros_like(x)
    x_buffer, out_buffer = Buffer(driver, x), Buffer(driver, out)
    block = triton.next_power_of_2(columns)
    softmax_kernel[(rows,)](out_buffer, x_buffer, x.shape[1], out.shape[1], rows, columns, BLOCK_SIZE=block)
    np.testing.assert_allclose(out_buffer.read(), expected, rtol=1e-5, atol=1e-5)
    print(f"softmax: {rows} rows, {columns} columns")


@triton.jit
def matmul_kernel(a_ptr, b_ptr, c_ptr, M, N, K, stride_am, stride_ak, stride_bk, stride_bn, stride_cm, stride_cn,
                  BLOCK_SIZE_M: tl.constexpr, BLOCK_SIZE_N: tl.constexpr, BLOCK_SIZE_K: tl.constexpr,
                  GROUP_SIZE_M: tl.constexpr):
    pid = tl.program_id(axis=0)
    num_pid_m = tl.cdiv(M, BLOCK_SIZE_M)
    num_pid_n = tl.cdiv(N, BLOCK_SIZE_N)
    num_pid_in_group = GROUP_SIZE_M * num_pid_n
    group_id = pid // num_pid_in_group
    first_pid_m = group_id * GROUP_SIZE_M
    group_size_m = min(num_pid_m - first_pid_m, GROUP_SIZE_M)
    pid_m = first_pid_m + ((pid % num_pid_in_group) % group_size_m)
    pid_n = (pid % num_pid_in_group) // group_size_m
    offs_am = (pid_m * BLOCK_SIZE_M + tl.arange(0, BLOCK_SIZE_M)) % M
    offs_bn = (pid_n * BLOCK_SIZE_N + tl.arange(0, BLOCK_SIZE_N)) % N
    offs_k = tl.arange(0, BLOCK_SIZE_K)
    a_ptrs = a_ptr + (offs_am[:, None] * stride_am + offs_k[None, :] * stride_ak)
    b_ptrs = b_ptr + (offs_k[:, None] * stride_bk + offs_bn[None, :] * stride_bn)
    accumulator = tl.zeros((BLOCK_SIZE_M, BLOCK_SIZE_N), dtype=tl.float32)
    for _ in range(0, tl.cdiv(K, BLOCK_SIZE_K)):
        a = tl.load(a_ptrs)
        b = tl.load(b_ptrs)
        accumulator = tl.dot(a, b, accumulator)
        a_ptrs += BLOCK_SIZE_K * stride_ak
        b_ptrs += BLOCK_SIZE_K * stride_bk
    c = accumulator.to(tl.float16)
    offs_cm = pid_m * BLOCK_SIZE_M + tl.arange(0, BLOCK_SIZE_M)
    offs_cn = pid_n * BLOCK_SIZE_N + tl.arange(0, BLOCK_SIZE_N)
    c_ptrs = c_ptr + stride_cm * offs_cm[:, None] + stride_cn * offs_cn[None, :]
    c_mask = (offs_cm[:, None] < M) & (offs_cn[None, :] < N)
    tl.store(c_ptrs, c, mask=c_mask)


def tutorial_matmul(backend):
    driver = Driver(backend)
    driver.init()
    size, block_m, block_n, block_k, group = 128, 32, 32, 32, 8
    rng = np.random.default_rng(0)
    a = rng.standard_normal((size, size)).astype(np.float16)
    b = rng.standard_normal((size, size)).astype(np.float16)
    expected = np.matmul(a.astype(np.float32), b.astype(np.float32)).astype(np.float16)
    c = np.zeros((size, size), dtype=np.float16)
    a_buffer, b_buffer, c_buffer = Buffer(driver, a), Buffer(driver, b), Buffer(driver, c)
    grid = lambda meta: (triton.cdiv(size, meta["BLOCK_SIZE_M"]) * triton.cdiv(size, meta["BLOCK_SIZE_N"]), )
    matmul_kernel[grid](a_buffer, b_buffer, c_buffer, size, size, size, a.strides[0] // a.itemsize,
                        a.strides[1] // a.itemsize, b.strides[0] // b.itemsize, b.strides[1] // b.itemsize,
                        c.strides[0] // c.itemsize, c.strides[1] // c.itemsize, BLOCK_SIZE_M=block_m, BLOCK_SIZE_N=block_n,
                        BLOCK_SIZE_K=block_k, GROUP_SIZE_M=group)
    np.testing.assert_allclose(c_buffer.read(), expected, rtol=1e-2, atol=1e-2)
    print(f"matmul: {size}x{size}x{size} fp16")


TUTORIALS = {
    "tutorial/vector_add": tutorial_vector_add,
    "tutorial/softmax": tutorial_softmax,
    "tutorial/matmul": tutorial_matmul,
}


def pytest_modules():
    modules = []
    for root, _, files in os.walk(TESTS_DIRECTORY):
        for name in sorted(files):
            if name.startswith("test_") and name.endswith(".py"):
                modules.append(os.path.relpath(os.path.join(root, name), TESTS_DIRECTORY))
    return sorted(modules)


def pytest_command(*arguments):
    return [sys.executable, "-m", "pytest", "-c", PYTEST_CONFIG, "--rootdir", TESTS_DIRECTORY, "-p", "no:cacheprovider",
            *arguments]


def pytest_environment():
    return dict(os.environ, PYTHONPATH=os.pathsep.join(filter(None, [TESTS_DIRECTORY,
                                                                     os.environ.get("PYTHONPATH")])))


def list_pytest_cases():
    completed = subprocess.run(pytest_command("--collect-only", "-q", "--no-header", *pytest_modules()),
                               stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True,
                               env=pytest_environment(), cwd=TESTS_DIRECTORY)
    if completed.returncode != 0:
        sys.stderr.write(completed.stdout)
        raise SystemExit(f"pytest collection failed with status {completed.returncode}")
    cases = []
    for line in completed.stdout.splitlines():
        line = line.strip()
        if "::" not in line:
            continue
        path, name = line.split("::", 1)
        if os.path.isabs(path):
            path = os.path.relpath(path, TESTS_DIRECTORY)
        cases.append(f"{path}::{name}")
    return cases


def pytest_outcomes(output):
    lines = [line for line in output.splitlines() if line.strip()]
    summary = lines[-1] if lines else ""
    return {outcome: int(count) for count, outcome in re.findall(r"(\d+) (passed|failed|skipped|xfailed|xpassed|errors?)",
                                                                 summary)}


def run_pytest(identity):
    completed = subprocess.run(pytest_command("-q", "--no-header", identity), stdout=subprocess.PIPE,
                               stderr=subprocess.STDOUT, text=True, env=pytest_environment(), cwd=TESTS_DIRECTORY)
    sys.stdout.write(completed.stdout)
    if completed.returncode == 0:
        outcomes = pytest_outcomes(completed.stdout)
        if outcomes.get("skipped", 0) > 0 and outcomes.get("passed", 0) == 0:
            raise SystemExit(SKIP_STATUS)
        raise SystemExit(0)
    if unsupported_target(completed.stdout):
        report("package mismatch")
        raise SystemExit(SKIP_STATUS)
    report(classify(completed.stdout))
    raise SystemExit(1)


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
        self.emit(f"conformance-case-begin: {nodeid}")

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
            message = chr(10).join(self.text)
            gap = unsupported_target(message) if self.failed else None
            if self.failed:
                kind = "package mismatch" if gap else classify(message)
                self.emit(f"conformance-classification: {kind}")
            status = 1 if self.failed else SKIP_STATUS if self.skipped and not self.passed else 0
            if gap:
                self.emit(f"capability gap: {gap}")
                status = SKIP_STATUS
            elif self.failed:
                self.session.shouldstop = "a failed case can leave the device context unusable"
            self.emit(f"conformance-case-end: {status}")


def run_batch(cases_path):
    import pytest

    with open(cases_path) as handle:
        identities = [line.rstrip("\n") for line in handle if line.strip()]
    stream = os.fdopen(os.dup(sys.stdout.fileno()), "w")
    os.chdir(TESTS_DIRECTORY)
    pytest.main(["-c", PYTEST_CONFIG, "--rootdir", TESTS_DIRECTORY, "-p", "no:cacheprovider", "-p", "no:terminal",
                 *identities], plugins=[CaseMarkers(stream)])


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("backend", nargs="?", default="cuda", choices=["cuda", "amd"])
    parser.add_argument("--list", action="store_true")
    parser.add_argument("--case")
    parser.add_argument("--batch")
    arguments = parser.parse_args()
    if arguments.list:
        try:
            print("inventory")
            for name in TUTORIALS:
                print(name)
            for case in list_pytest_cases():
                print(f"{case}\t{case.split('::', 1)[0]}")
        except BrokenPipeError:
            devnull = os.open(os.devnull, os.O_WRONLY)
            os.dup2(devnull, sys.stdout.fileno())
            sys.exit(0)
        return
    if arguments.batch is not None:
        run_batch(arguments.batch)
        return
    if arguments.case is None:
        parser.error("--case is required unless --list or --batch is given")
    try:
        if arguments.case == "inventory":
            inventory(arguments.backend)
        elif arguments.case in TUTORIALS:
            run_tutorial(arguments.case, arguments.backend)
        else:
            run_pytest(arguments.case)
    except UnsupportedTarget as gap:
        print(f"capability gap: {gap}")
        report("package mismatch")
        raise SystemExit(SKIP_STATUS)
    except SystemExit:
        raise
    except Exception:
        text = traceback.format_exc()
        sys.stderr.write(text)
        report(classify(text))
        raise SystemExit(1)


if __name__ == "__main__":
    main()
