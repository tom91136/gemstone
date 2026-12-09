"""Management-query conformance cases for gemstone, through the NVML Python bindings.

The program speaks the conformance `cases` protocol: --list prints one case per line, --case runs one of them.
Cases query the device through pynvml and cross-check the identity against the CUDA driver bindings.
Every failure prints a conformance-classification marker derived from its output.
"""

import argparse
import ast
import sys
import traceback


CASES = [
    "nvml/inventory",
    "nvml/device",
    "nvml/memory",
    "nvml/utilization",
    "nvml/clocks",
    "nvml/processes",
    "nvml/sensors",
]

SENSOR_FUNCTIONS = [
    ("temperature", lambda nvml, handle: nvml.nvmlDeviceGetTemperature(handle, nvml.NVML_TEMPERATURE_GPU)),
    ("power", lambda nvml, handle: nvml.nvmlDeviceGetPowerUsage(handle)),
    ("fan", lambda nvml, handle: nvml.nvmlDeviceGetFanSpeed(handle)),
]


def classify(error=None, text=""):
    detail = f"{type(error).__name__ if error is not None else ''}: {text}"
    if "FunctionNotFound" in detail or "SYMBOL_NOT_FOUND" in detail:
        return "missing entry point"
    if "LibraryNotFound" in detail:
        return "missing library"
    if "NotSupported" in detail or "NOT_SUPPORTED" in detail:
        return "emulator defect"
    if "NVML_ERROR_" in detail or "CUDA_ERROR_" in detail:
        return "emulator defect"
    return "unclassified"


def report(kind):
    print(f"conformance-classification: {kind}")


def not_supported(error):
    return "NotSupported" in type(error).__name__


def start():
    import pynvml

    pynvml.nvmlInit()
    return pynvml


def handle(nvml, index=0):
    count = nvml.nvmlDeviceGetCount()
    if count <= index:
        raise AssertionError(f"NVML reports {count} devices, expected more than {index}")
    return nvml.nvmlDeviceGetHandleByIndex(index)


def referenced_entry_points(module):
    """The NVML C functions the shipped pynvml source asks for, read from its own calls."""
    with open(module.__file__) as source:
        tree = ast.parse(source.read())
    names = set()
    for node in ast.walk(tree):
        if not isinstance(node, ast.Call) or not node.args:
            continue
        function = node.func
        if not isinstance(function, ast.Name) or function.id != "_nvmlGetFunctionPointer":
            continue
        argument = node.args[0]
        if isinstance(argument, ast.Constant) and isinstance(argument.value, str):
            names.add(argument.value)
    return sorted(names)


def loaded_libraries():
    libraries = set()
    with open("/proc/self/maps") as maps:
        for line in maps:
            fields = line.rstrip("\n").split(None, 5)
            if len(fields) < 6 or not fields[5].startswith("/"):
                continue
            path = fields[5]
            if any(part in path for part in ("nvidia", "cuda", "nvml")):
                libraries.add(path)
    return sorted(libraries)


def inventory():
    import pynvml

    nvml = start()
    names = referenced_entry_points(pynvml)
    missing = []
    for name in names:
        try:
            getattr(nvml.nvmlLib, name)
        except AttributeError:
            missing.append(name)
    print(f"libnvidia-ml: {nvml.nvmlLib._name}")
    for library in loaded_libraries():
        print(f"loaded: {library}")
    print(f"driver API {nvml.nvmlSystemGetCudaDriverVersion()}")
    print(f"driver version {nvml.nvmlSystemGetDriverVersion()}")
    print(f"entry points called by pynvml: {len(names)}")
    print(f"missing entry points called by pynvml: {len(missing)}")
    for name in missing:
        print(f"  {name}")
    if missing:
        report("missing entry point")
        raise SystemExit(1)


def cuda_identity():
    from cuda.bindings import driver as cuda

    def check(result):
        status = result[0]
        if status != cuda.CUresult.CUDA_SUCCESS:
            raise AssertionError(f"CUDA driver call failed: {status}")
        return result[1] if len(result) > 1 else None

    def text(value):
        return value.split(b"\0", 1)[0].decode() if isinstance(value, bytes) else value

    check(cuda.cuInit(0))
    device = check(cuda.cuDeviceGet(0))
    name = text(check(cuda.cuDeviceGetName(256, device)))
    uuid = check(cuda.cuDeviceGetUuid(device)).bytes
    pci = text(check(cuda.cuDeviceGetPCIBusId(32, device)))
    total = check(cuda.cuDeviceTotalMem(device))
    formatted = "-".join(
        [
            uuid.hex()[0:8],
            uuid.hex()[8:12],
            uuid.hex()[12:16],
            uuid.hex()[16:20],
            uuid.hex()[20:32],
        ]
    )
    return {"name": name, "uuid": f"GPU-{formatted}", "pci": pci, "total": total}


def normalise_pci(bus_id):
    domain, rest = bus_id.split(":", 1)
    return f"{int(domain, 16):04x}:{rest}"


def device():
    nvml = start()
    handle_ = handle(nvml)
    index = nvml.nvmlDeviceGetIndex(handle_)
    name = nvml.nvmlDeviceGetName(handle_)
    uuid = nvml.nvmlDeviceGetUUID(handle_)
    pci = nvml.nvmlDeviceGetPciInfo(handle_).busId
    memory = nvml.nvmlDeviceGetMemoryInfo(handle_)
    major, minor = nvml.nvmlDeviceGetCudaComputeCapability(handle_)
    print(f"nvml: index {index}, name {name!r}, uuid {uuid}, pci {pci}, compute {major}.{minor}, total {memory.total}")
    try:
        by_uuid = nvml.nvmlDeviceGetHandleByUUID(uuid)
        by_pci = nvml.nvmlDeviceGetHandleByPciBusId(pci)
        assert nvml.nvmlDeviceGetIndex(by_uuid) == index
        assert nvml.nvmlDeviceGetIndex(by_pci) == index
        print("handle lookup by uuid and pci bus id: same device")
    except Exception as error:
        raise AssertionError(f"handle lookup failed: {error}") from error
    cuda = cuda_identity()
    print(f"cuda: name {cuda['name']!r}, uuid {cuda['uuid']}, pci {cuda['pci']}, total {cuda['total']}")
    assert name == cuda["name"], f"names differ: NVML {name!r}, CUDA {cuda['name']!r}"
    assert uuid == cuda["uuid"], f"UUIDs differ: NVML {uuid}, CUDA {cuda['uuid']}"
    assert normalise_pci(pci) == normalise_pci(cuda["pci"]), f"PCI addresses differ: NVML {pci}, CUDA {cuda['pci']}"
    assert abs(memory.total - cuda["total"]) <= cuda["total"] * 0.05, f"memory totals differ: NVML {memory.total}, CUDA {cuda['total']}"


def memory():
    nvml = start()
    handle_ = handle(nvml)
    info = nvml.nvmlDeviceGetMemoryInfo(handle_)
    print(f"memory: total {info.total}, used {info.used}, free {info.free}")
    assert info.total > 0, "total memory is zero"
    assert info.used >= 0 and info.free >= 0, "negative memory figure"
    assert info.used + info.free == info.total, f"used {info.used} + free {info.free} != total {info.total}"
    assert info.free <= info.total, "free memory exceeds total"


def utilization():
    nvml = start()
    handle_ = handle(nvml)
    rates = nvml.nvmlDeviceGetUtilizationRates(handle_)
    print(f"utilization: gpu {rates.gpu} %, memory {rates.memory} %")
    assert 0 <= rates.gpu <= 100, f"gpu utilization out of range: {rates.gpu}"
    assert 0 <= rates.memory <= 100, f"memory utilization out of range: {rates.memory}"


def clocks():
    nvml = start()
    handle_ = handle(nvml)
    for label, kind in [
        ("graphics", nvml.NVML_CLOCK_GRAPHICS),
        ("sm", nvml.NVML_CLOCK_SM),
        ("memory", nvml.NVML_CLOCK_MEM),
    ]:
        current = nvml.nvmlDeviceGetClockInfo(handle_, kind)
        maximum = nvml.nvmlDeviceGetMaxClockInfo(handle_, kind)
        print(f"clock {label}: {current} MHz, max {maximum} MHz")
        assert current > 0, f"{label} clock is zero"
        assert maximum >= current, f"{label} max clock {maximum} below current {current}"


def processes():
    nvml = start()
    handle_ = handle(nvml)
    for label, query in [
        ("compute", nvml.nvmlDeviceGetComputeRunningProcesses),
        ("graphics", nvml.nvmlDeviceGetGraphicsRunningProcesses),
    ]:
        entries = query(handle_)
        print(f"{label} processes: {len(entries)}")
        for entry in entries:
            print(f"  pid {entry.pid}, memory {entry.usedGpuMemory}")


def sensors():
    nvml = start()
    handle_ = handle(nvml)
    for label, query in SENSOR_FUNCTIONS:
        try:
            value = query(nvml, handle_)
        except Exception as error:
            if not_supported(error):
                print(f"sensor {label}: not supported")
                continue
            raise
        print(f"sensor {label}: {value}")


HANDLERS = {
    "nvml/inventory": inventory,
    "nvml/device": device,
    "nvml/memory": memory,
    "nvml/utilization": utilization,
    "nvml/clocks": clocks,
    "nvml/processes": processes,
    "nvml/sensors": sensors,
}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--list", action="store_true")
    parser.add_argument("--case")
    arguments = parser.parse_args()
    if arguments.list:
        for case in CASES:
            print(case)
        return
    if arguments.case is None:
        parser.error("--case is required unless --list is given")
    if arguments.case not in HANDLERS:
        parser.error(f"unknown case: {arguments.case}")
    try:
        HANDLERS[arguments.case]()
    except SystemExit:
        raise
    except Exception as error:
        text = traceback.format_exc()
        sys.stderr.write(text)
        report(classify(error, text))
        raise SystemExit(1)


if __name__ == "__main__":
    main()
