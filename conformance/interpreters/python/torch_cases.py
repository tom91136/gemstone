"""PyTorch conformance cases for gemstone.

The program speaks the conformance `cases` protocol: --list prints one case per line, --case runs one of them.
Cases are a driver entry-point inventory, small forward/backward, torch.compile and kernel programs, and the
CUDA test module of the same PyTorch release. The backend argument selects the driver library, the test module
release and the entry points it inventories: a ROCm build of PyTorch calls its HIP device `cuda`, so the same
programs run on both. Every failure prints a conformance-classification marker derived from its output.
Upstream test cases list `test_cuda` as their batch group, and --batch runs the cases named in a file in one
process, bracketing each with conformance-case-begin and conformance-case-end markers.
"""

import argparse
import ctypes
import importlib.util
import mmap
import os
import re
import struct
import subprocess
import sys
import traceback
import unittest

from hip_runtime import preloaded_runtime
from hip_runtime import unimplemented_entry_points
from triton_target import UnsupportedTarget
from triton_target import run_captured
from triton_target import unsupported_target

HERE = os.path.dirname(os.path.abspath(__file__))
TEST_MODULE = "test_cuda"
BACKENDS = {
    "cuda": {"library": "libcuda.so.1", "prefix": "cu", "runtime": "cuda", "test_directory": "torch-tests"},
    "amd": {"library": "libamdhip64.so", "prefix": "hip", "runtime": "hip", "test_directory": "torch-amd-tests"},
}
BACKEND = "cuda"
SKIP_STATUS = 4
HIP_SUCCESS = 0
HIP_ERROR_INVALID_IMAGE = 200

EMULATOR_ERRORS = (
    re.compile(r"CUDA error: [^\n]*\(code \d+"),
    re.compile(r"CUDA_ERROR_[A-Z_]+"),
    re.compile(r"HIP error: [^\n]*\(code \d+"),
    re.compile(r"ZE_RESULT_ERROR_[A-Z_]+"),
)
MISSING_CODE = (
    re.compile(r"no kernel image is available"),
    re.compile(r"invalid device function"),
    re.compile(r"no kernel image was found"),
)
MISSING_ENTRY = (
    re.compile(r"CUDA_ERROR_NOT_FOUND"),
    re.compile(r"SYMBOL_NOT_FOUND"),
    re.compile(r"undefined symbol: cu"),
    re.compile(r"undefined symbol: hip"),
)
PACKAGE_MISMATCH = (
    re.compile(r"Torch not compiled with CUDA enabled"),
    re.compile(r"NVIDIA driver on your system is too old"),
    re.compile(r"requires? (?:CUDA|cuDNN) (?:version|>=)"),
    re.compile(r"CUDA driver version is insufficient"),
)


def classify(text):
    if any(pattern.search(text) for pattern in MISSING_CODE):
        return "missing code for the target"
    if any(pattern.search(text) for pattern in MISSING_ENTRY):
        return "missing entry point"
    if any(pattern.search(text) for pattern in EMULATOR_ERRORS):
        return "emulator defect"
    if any(pattern.search(text) for pattern in PACKAGE_MISMATCH):
        return "package mismatch"
    return "unclassified"


def report(kind):
    print(f"conformance-classification: {kind}", flush=True)


def elf_dynamic_symbols(path):
    with open(path, "rb") as handle:
        header = handle.read(64)
        if header[:4] != b"\x7fELF" or header[4] != 2:
            return []
        endian = "<" if header[5] == 1 else ">"
        (shoff,) = struct.unpack_from(endian + "Q", header, 0x28)
        (shentsize,) = struct.unpack_from(endian + "H", header, 0x3A)
        (shnum,) = struct.unpack_from(endian + "H", header, 0x3C)
        handle.seek(shoff)
        table = handle.read(shentsize * shnum)
        sections = []
        for index in range(shnum):
            offset = index * shentsize
            name, kind, _, _, section_offset, size, link, _, _, entry_size = struct.unpack_from(
                endian + "IIQQQQIIQQ", table, offset
            )
            sections.append((name, kind, section_offset, size, link, entry_size))
        names = []
        for name, kind, section_offset, size, link, entry_size in sections:
            if kind != 11 or entry_size == 0:
                continue
            handle.seek(section_offset)
            symbols = handle.read(size)
            strings = sections[link]
            handle.seek(strings[2])
            string_table = handle.read(strings[3])
            for offset in range(0, size, entry_size):
                (symbol_name, _, _, shndx) = struct.unpack_from(endian + "IBBH", symbols, offset)
                if shndx != 0 or symbol_name == 0:
                    continue
                end = string_table.find(b"\0", symbol_name)
                names.append(string_table[symbol_name:end].decode("ascii", "replace"))
        return names


def driver_entry_points():
    import torch

    prefix = BACKENDS[BACKEND]["prefix"]
    library_directory = os.path.join(os.path.dirname(torch.__file__), "lib")
    referenced = set()
    for name in sorted(os.listdir(library_directory)):
        if ".so" not in name:
            continue
        for symbol in elf_dynamic_symbols(os.path.join(library_directory, name)):
            if re.match(rf"^{prefix}[A-Z]", symbol):
                referenced.add(symbol)
    return sorted(referenced)


def library_pattern():
    shared = ["/torch/lib/libtorch", "/torch/lib/libc10"]
    libraries = {
        "cuda": [
            r"libcuda\.so", "libnvidia", "libcublas", "libcudnn", "libnvrtc", "libcufft", "libcurand",
            "libcusparse", "libcusolver", "libnccl", "libnvJitLink", "libcupti", "/torch/lib/libtorch_cuda",
        ],
        "amd": [
            "libamdhip64", "libamd_smi", "libhsa-runtime64", "librocblas", "libhipblas", "libhipfft", "libhiprand",
            "libhipsparse", "libhipsolver", "libmiopen", "librocsparse", "librocsolver", "librccl", "librocm_smi",
        ],
    }[BACKEND] + shared
    return re.compile("(" + "|".join(libraries) + ")")


def mapped_files():
    with open("/proc/self/maps") as handle:
        lines = [line.split() for line in handle]
    return sorted({fields[5] for fields in lines if len(fields) >= 6 and fields[5].startswith("/")})


def loaded_libraries():
    patterns = library_pattern()
    return sorted({os.path.basename(path) for path in mapped_files() if patterns.search(path)})


def built_processors():
    query = "import torch; print(torch._C._cuda_getArchFlags())"
    return subprocess.check_output([sys.executable, "-c", query], text=True).split()


def override_for_family():
    target = os.environ.get("CONFORMANCE_TARGET_ARCH", "")
    if "HSA_OVERRIDE_GFX_VERSION" in os.environ or not re.fullmatch(r"gfx1\d\d[1-9a-f]", target):
        return False
    built = built_processors()
    family = target[:-1] + "0"
    if target in built or family not in built:
        return False
    os.environ["HSA_OVERRIDE_GFX_VERSION"] = f"{family[3:5]}.{family[5]}.0"
    os.environ.pop("ROCBLAS_TENSILE_LIBPATH", None)
    return True


def first_code_bundle(path):
    with open(path, "rb") as handle:
        image = mmap.mmap(handle.fileno(), 0, access=mmap.ACCESS_COPY)
    (table,) = struct.unpack_from("<Q", image, 0x28)
    entry_size, count, names_index = struct.unpack_from("<HHH", image, 0x3A)
    sections = [struct.unpack_from("<IIQQQQIIQQ", image, table + index * entry_size) for index in range(count)]
    names = sections[names_index][4]
    for name, _, _, _, offset, size, *_ in sections:
        if image[names + name:image.find(b"\0", names + name)] != b".hip_fatbin":
            continue
        if image[offset:offset + 24].startswith((b"__CLANG_OFFLOAD_BUNDLE__", b"CCOB")):
            return (ctypes.c_char * size).from_buffer(image, offset)
    raise SystemExit(f"{path} holds no code bundle")


def code_gap():
    import torch

    library = BACKENDS["amd"]["library"]
    preloaded = preloaded_runtime(library)
    runtimes = [preloaded] if preloaded else [path for path in mapped_files() if os.path.basename(path).startswith(library)]
    if len(runtimes) != 1:
        raise SystemExit(f"expected torch to have loaded one {library}, found {runtimes}")
    runtime = ctypes.CDLL(runtimes[0])
    kernels = os.path.join(os.path.dirname(torch.__file__), "lib", "libtorch_hip.so")
    module = ctypes.c_void_p()
    status = runtime.hipModuleLoadData(ctypes.byref(module), first_code_bundle(kernels))
    if status == HIP_ERROR_INVALID_IMAGE:
        target = torch.cuda.get_device_properties(0).gcnArchName
        targets = torch.cuda.get_arch_list()
        if target.split(":")[0] in {listed.split(":")[0] for listed in targets}:
            raise SystemExit(f"torch lists {target}, but the runtime loads no code for it from {kernels}")
        return f"torch {torch.__version__} has no code for {target}; its targets are {' '.join(targets)}"
    if status != HIP_SUCCESS:
        raise SystemExit(f"hipModuleLoadData on the first code bundle of {kernels} failed: {status}")
    runtime.hipModuleUnload(module)
    return None


def preload_support_blas():
    support = os.environ.get("CONFORMANCE_SUPPORT_DIR")
    if support:
        path = os.path.join(support, "lib", "librocblas.so.5")
        if os.path.exists(path):
            ctypes.CDLL(path, mode=ctypes.RTLD_GLOBAL)


def inventory():
    import torch

    backend = BACKENDS[BACKEND]
    toolkit = torch.version.hip if BACKEND == "amd" else torch.version.cuda
    print(f"torch: {torch.__version__}, {backend['runtime']} {toolkit}")
    if not torch.cuda.is_available():
        report("package mismatch")
        raise SystemExit("torch.cuda.is_available() is false")
    torch.cuda.init()
    preloaded = preloaded_runtime(backend["library"]) if BACKEND == "amd" else None
    library_name = preloaded or backend["library"]
    library = ctypes.CDLL(library_name)
    version = ctypes.c_int()
    query_name = "hipRuntimeGetVersion" if BACKEND == "amd" else "cuDriverGetVersion"
    status = getattr(library, query_name)(ctypes.byref(version))
    if status != 0:
        report("emulator defect")
        raise SystemExit(f"{query_name} failed: {status}")
    print(f"{library_name}: driver API {version.value}")
    for name in loaded_libraries():
        print(f"loaded: {name}")
    referenced = driver_entry_points()
    driver = referenced
    cufile = []
    if BACKEND == "cuda":
        driver = [name for name in referenced if not name.startswith("cuFile")]
        cufile = [name for name in referenced if name.startswith("cuFile")]
    stubs = unimplemented_entry_points(preloaded) if preloaded else set()
    missing = [name for name in driver if name in stubs or not hasattr(library, name)]
    print(f"driver entry points referenced by torch: {len(driver)}")
    if cufile:
        print(f"cuFile entry points referenced by torch: {len(cufile)}")
    print(f"missing driver entry points referenced by torch: {len(missing)}")
    for name in missing:
        print(f"  {name}")
    if missing:
        report("missing entry point")
        raise SystemExit(1)


def compare(name, actual, expected, atol=1e-4, rtol=1e-4):
    import torch

    torch.testing.assert_close(actual, expected, atol=atol, rtol=rtol, check_device=False)
    print(f"{name}: ok")


def small_model_forward_backward():
    import torch
    from torch import nn

    torch.manual_seed(0)
    model = nn.Sequential(
        nn.Conv2d(3, 8, 3, padding=1),
        nn.BatchNorm2d(8),
        nn.ReLU(),
        nn.MaxPool2d(2),
        nn.Flatten(),
        nn.Linear(8 * 8 * 8, 32),
        nn.LayerNorm(32),
        nn.GELU(),
        nn.Linear(32, 10),
    )
    import copy

    cpu = copy.deepcopy(model)
    gpu = copy.deepcopy(model).cuda()
    inputs = torch.randn(4, 3, 16, 16)
    targets = torch.randint(0, 10, (4,))
    loss = nn.CrossEntropyLoss()
    cpu_logits = cpu(inputs)
    gpu_logits = gpu(inputs.cuda())
    compare("forward", gpu_logits.cpu(), cpu_logits)
    cpu_loss = loss(cpu_logits, targets)
    gpu_loss = loss(gpu_logits, targets.cuda())
    compare("loss", gpu_loss.cpu(), cpu_loss)
    cpu_loss.backward()
    gpu_loss.backward()
    for (cpu_name, cpu_parameter), (gpu_name, gpu_parameter) in zip(
        cpu.named_parameters(), gpu.named_parameters()
    ):
        assert cpu_name == gpu_name
        compare(f"grad {gpu_name}", gpu_parameter.grad.cpu(), cpu_parameter.grad)


def run_compiled(call):
    if BACKEND != "amd":
        return call()
    results = []
    errors, failure = run_captured(lambda: results.append(call()))
    sys.stderr.write(errors)
    if failure is None:
        return results[0]
    gap = unsupported_target(errors)
    if gap:
        raise UnsupportedTarget(gap) from failure
    raise failure


def compiled_elementwise():
    import torch

    def function(x):
        return torch.sin(x) * x + x.sum() - torch.exp(-x).max()

    compiled = torch.compile(function)
    x = torch.randn(4096, device="cuda")
    compare("torch.compile", run_compiled(lambda: compiled(x)), function(x), atol=1e-5, rtol=1e-5)


def kernel_matmul():
    import torch

    for dtype, tolerance in ((torch.float32, 1e-4), (torch.float16, 1e-2), (torch.bfloat16, 1e-2)):
        a = torch.randn(256, 512, device="cuda", dtype=dtype)
        b = torch.randn(512, 256, device="cuda", dtype=dtype)
        compare(f"mm {dtype}", torch.mm(a, b), (a.cpu().to(torch.float32) @ b.cpu().to(torch.float32)).to(dtype), atol=tolerance, rtol=tolerance)
        batched = torch.randn(8, 64, 64, device="cuda", dtype=dtype)
        compare(f"bmm {dtype}", torch.bmm(batched, batched), torch.bmm(batched.cpu(), batched.cpu()), atol=tolerance, rtol=tolerance)


def kernel_conv():
    import copy

    import torch

    torch.backends.cudnn.allow_tf32 = False
    torch.manual_seed(0)
    convolution = torch.nn.Conv2d(4, 8, 3, padding=1)
    gpu = copy.deepcopy(convolution).cuda()
    inputs_cpu = torch.randn(2, 4, 32, 32, requires_grad=True)
    inputs_gpu = inputs_cpu.detach().clone().cuda().requires_grad_(True)
    output = gpu(inputs_gpu)
    output.sum().backward()
    expected = convolution(inputs_cpu)
    expected.sum().backward()
    compare("conv2d", output.cpu(), expected.detach())
    compare("conv2d grad input", inputs_gpu.grad.cpu(), inputs_cpu.grad)
    scale = torch.nn.grad.conv2d_weight(
        inputs_cpu.detach().double().abs(), convolution.weight.shape, torch.ones_like(expected, dtype=torch.float64), padding=1
    )
    error = (gpu.weight.grad.cpu().double() - convolution.weight.grad) / scale
    compare("conv2d grad weight", error, torch.zeros_like(error), atol=16 * torch.finfo(torch.float32).eps, rtol=0)
    compare("conv2d grad bias", gpu.bias.grad.cpu(), convolution.bias.grad)


def kernel_softmax_norm():
    import torch
    import torch.nn.functional as F

    x = torch.randn(32, 64, 128, device="cuda")
    compare("softmax", F.softmax(x, dim=-1), F.softmax(x.cpu(), dim=-1))
    compare("log_softmax", F.log_softmax(x, dim=1), F.log_softmax(x.cpu(), dim=1))
    compare("layer_norm", F.layer_norm(x, (128,)), F.layer_norm(x.cpu(), (128,)))
    compare("batch_norm", F.batch_norm(x, None, None, training=True), F.batch_norm(x.cpu(), None, None, training=True))
    compare("group_norm", F.group_norm(x, 8), F.group_norm(x.cpu(), 8))


def kernel_reduction():
    import torch

    x = torch.randn(64, 128, device="cuda")
    compare("sum", x.sum(), x.cpu().sum())
    compare("mean dim", x.mean(dim=1), x.cpu().mean(dim=1))
    compare("max", x.max(), x.cpu().max())
    compare("argmax", x.argmax(), x.cpu().argmax())
    compare("cumsum", x.cumsum(dim=1), x.cpu().cumsum(dim=1))


def kernel_attention():
    import torch
    import torch.nn.functional as F

    query = torch.randn(2, 4, 16, 32, device="cuda")
    key = torch.randn(2, 4, 16, 32, device="cuda")
    value = torch.randn(2, 4, 16, 32, device="cuda")
    compare(
        "scaled_dot_product_attention",
        F.scaled_dot_product_attention(query, key, value),
        F.scaled_dot_product_attention(query.cpu(), key.cpu(), value.cpu()),
        atol=1e-4,
        rtol=1e-4,
    )


def kernel_streams():
    import torch

    stream = torch.cuda.Stream()
    with torch.cuda.stream(stream):
        x = torch.randn(1024, device="cuda")
        y = x * 2
    event = torch.cuda.Event()
    event.record(stream)
    event.synchronize()
    compare("stream", y, x.cpu() * 2)
    pinned = torch.empty(1024, pin_memory=True)
    pinned.copy_(y)
    compare("pinned copy", pinned.cuda(), y)
    torch.cuda.synchronize()
    print("streams and events: ok")


def kernel_memory():
    import torch

    x = torch.randn(1024, 1024, device="cuda")
    y = x.to("cpu")
    compare("device to host", y, x.cpu())
    z = y.to("cuda", non_blocking=True)
    compare("host to device", z, x)
    del x, y, z
    torch.cuda.empty_cache()
    print("allocator: ok")


def kernel_autograd():
    import torch

    x = torch.randn(64, 64, device="cuda", requires_grad=True)
    weights = torch.randn(64, 64, device="cuda", requires_grad=True)
    loss = (torch.tanh(x @ weights) ** 2).sum()
    loss.backward()
    reference = x.detach().cpu().clone().requires_grad_(True)
    reference_weights = weights.detach().cpu().clone().requires_grad_(True)
    reference_loss = (torch.tanh(reference @ reference_weights) ** 2).sum()
    reference_loss.backward()
    compare("autograd loss", loss.cpu(), reference_loss)
    compare("autograd grad x", x.grad.cpu(), reference.grad)
    compare("autograd grad weight", weights.grad.cpu(), reference_weights.grad)


OWN_CASES = {
    "inventory": inventory,
    "smoke/forward_backward": small_model_forward_backward,
    "compile/elementwise": compiled_elementwise,
    "kernels/matmul": kernel_matmul,
    "kernels/conv": kernel_conv,
    "kernels/softmax_norm": kernel_softmax_norm,
    "kernels/reduction": kernel_reduction,
    "kernels/attention": kernel_attention,
    "kernels/streams": kernel_streams,
    "kernels/memory": kernel_memory,
    "kernels/autograd": kernel_autograd,
}


def load_test_module():
    test_file = os.path.join(HERE, BACKENDS[BACKEND]["test_directory"], TEST_MODULE + ".py")
    directory = os.path.dirname(test_file)
    if directory not in sys.path:
        sys.path.insert(0, directory)
    specification = importlib.util.spec_from_file_location(TEST_MODULE, test_file)
    module = importlib.util.module_from_spec(specification)
    specification.loader.exec_module(module)
    return module


def iter_tests(suite):
    for test in suite:
        if isinstance(test, unittest.TestSuite):
            yield from iter_tests(test)
        else:
            yield test


def upstream_tests(module):
    loader = unittest.TestLoader()
    tests = {}
    for name in dir(module):
        value = getattr(module, name)
        if isinstance(value, type) and issubclass(value, unittest.TestCase):
            for test in iter_tests(loader.loadTestsFromTestCase(value)):
                tests[normalise(test.id())] = test
    return tests


def normalise(identity):
    return identity.removeprefix(TEST_MODULE + ".")


class Result(unittest.TextTestResult):
    def __init__(self, stream):
        super().__init__(unittest.runner._WritelnDecorator(stream), descriptions=True, verbosity=2)
        self.failed = False
        self.skipped_all = True

    def addFailure(self, test, err):
        super().addFailure(test, err)
        self.failed = True
        self.skipped_all = False

    def addError(self, test, err):
        super().addError(test, err)
        self.failed = True
        self.skipped_all = False

    def addSuccess(self, test):
        super().addSuccess(test)
        self.skipped_all = False

    def addExpectedFailure(self, test, err):
        super().addExpectedFailure(test, err)
        self.skipped_all = False

    def addUnexpectedSuccess(self, test):
        super().addUnexpectedSuccess(test)
        self.failed = True

    def flat(self):
        entries = self.failures + self.errors
        return "\n".join(text for _, text in entries)


def emit_case(identity, run):
    print(f"conformance-case-begin: {identity}", flush=True)
    stream = sys.stdout
    try:
        status = run(stream)
    except BaseException:
        text = traceback.format_exc()
        sys.stdout.write(text)
        sys.stdout.flush()
        report(classify(text))
        print("conformance-case-end: 1", flush=True)
        return 1
    print(f"conformance-case-end: {status}", flush=True)
    return status


def own_case(identity):
    def run(stream):
        try:
            OWN_CASES[identity]()
        except SystemExit as exit:
            return exit.code if isinstance(exit.code, int) else 1
        except UnsupportedTarget as gap:
            stream.write(f"capability gap: {gap}\n")
            report("package mismatch")
            return SKIP_STATUS
        except BaseException:
            text = traceback.format_exc()
            stream.write(text)
            report(classify(text))
            return 1
        return 0

    return run


def upstream_case(test):
    def run(stream):
        result = Result(stream)
        unittest.TestSuite([test]).run(result)
        if result.failed:
            report(classify(result.flat()))
            return 1
        if result.skipped_all and result.skipped:
            return SKIP_STATUS
        return 0

    return run


def cases():
    module = load_test_module()
    return upstream_tests(module)


DISCOVERY = TEST_MODULE + "/discovery"


def run_discovery(stream):
    try:
        cases()
    except BaseException:
        text = traceback.format_exc()
        stream.write(text)
        report(classify(text))
        return 1
    return 0


def list_cases():
    if BACKEND == "amd":
        gap = code_gap()
        if gap:
            print(f"# capability gap: python_torch_amd: {gap}")
            return
    for identity in OWN_CASES:
        print(f"{identity}\ttorch")
    try:
        upstream = cases()
    except BaseException:
        print(f"{DISCOVERY}\t{TEST_MODULE}")
        return
    for identity in upstream:
        print(f"{identity}\t{TEST_MODULE}")


def run_one(identity):
    if identity in OWN_CASES:
        status = emit_case(identity, own_case(identity))
        raise SystemExit(status if status in (0, SKIP_STATUS) else 1)
    if identity == DISCOVERY:
        status = emit_case(identity, run_discovery)
        raise SystemExit(0 if status == 0 else 1)
    upstream = cases()
    if identity not in upstream:
        print(f"unknown case: {identity}", file=sys.stderr)
        raise SystemExit(2)
    status = emit_case(identity, upstream_case(upstream[identity]))
    raise SystemExit(0 if status in (0, SKIP_STATUS) else 1)


def run_batch(path):
    with open(path) as handle:
        identities = [line.rstrip("\n") for line in handle if line.strip()]
    own = [identity for identity in identities if identity in OWN_CASES]
    upstream_names = [identity for identity in identities if identity not in OWN_CASES]
    for identity in own:
        if emit_case(identity, own_case(identity)) not in (0, SKIP_STATUS):
            return
    if upstream_names:
        if DISCOVERY in upstream_names:
            if emit_case(DISCOVERY, run_discovery) != 0:
                return
            upstream_names.remove(DISCOVERY)
        if not upstream_names:
            return
        upstream = cases()
        for identity in upstream_names:
            if identity not in upstream:
                print(f"conformance-case-begin: {identity}")
                print(f"unknown case: {identity}")
                print("conformance-case-end: 2", flush=True)
                return
            if emit_case(identity, upstream_case(upstream[identity])) not in (0, SKIP_STATUS):
                return


def main():
    global BACKEND

    parser = argparse.ArgumentParser()
    parser.add_argument("backend", nargs="?", default="cuda", choices=sorted(BACKENDS))
    parser.add_argument("--list", action="store_true")
    parser.add_argument("--case")
    parser.add_argument("--batch")
    arguments = parser.parse_args()
    BACKEND = arguments.backend
    if BACKEND == "amd" and not override_for_family():
        preload_support_blas()
    try:
        if arguments.list:
            list_cases()
        elif arguments.batch is not None:
            run_batch(arguments.batch)
        elif arguments.case is not None:
            run_one(arguments.case)
        else:
            parser.error("--case is required unless --list or --batch is given")
    except BrokenPipeError:
        devnull = os.open(os.devnull, os.O_WRONLY)
        os.dup2(devnull, sys.stdout.fileno())
        raise SystemExit(0)


if __name__ == "__main__":
    main()
