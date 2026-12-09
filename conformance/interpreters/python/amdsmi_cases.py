"""AMD SMI management-query conformance cases for gemstone.

The program speaks the conformance `cases` protocol: --list prints one case per line, --case runs one of them.
Cases query the device through the amdsmi Python interface and cross-check the identity against HIP.
Every failure prints a conformance-classification marker derived from its output.
"""

import argparse
import ast
import ctypes
import os
import sys
import traceback


CASES = [
    "amdsmi/inventory",
    "amdsmi/device",
    "amdsmi/memory",
    "amdsmi/utilization",
    "amdsmi/clocks",
    "amdsmi/processes",
    "amdsmi/sensors",
]


def classify(error=None, text=""):
    detail = f"{type(error).__name__ if error is not None else ''}: {text}"
    if "FAIL_LOAD_SYMBOL" in detail or ("AttributeError" in detail and "amdsmi_" in detail):
        return "missing entry point"
    if "FAIL_LOAD_MODULE" in detail:
        return "missing library"
    if "names differ" in detail or "PCI addresses differ" in detail or "UUIDs differ" in detail:
        return "emulator defect"
    if "NOT_SUPPORTED" in detail:
        return "emulator defect"
    if "AMDSMI_STATUS_" in detail:
        return "emulator defect"
    return "unclassified"


def report(kind):
    print(f"conformance-classification: {kind}")


def not_supported(error):
    import amdsmi

    return isinstance(error, amdsmi.AmdSmiLibraryException) and error.err_code == amdsmi.amdsmi_wrapper.AMDSMI_STATUS_NOT_SUPPORTED


def start():
    import amdsmi

    amdsmi.amdsmi_init()
    return amdsmi


def handle(amdsmi, index=0):
    handles = amdsmi.amdsmi_get_processor_handles()
    if len(handles) <= index:
        raise AssertionError(f"AMD SMI reports {len(handles)} processors, expected more than {index}")
    return handles[index]


def loaded_libraries():
    libraries = set()
    with open("/proc/self/maps") as maps:
        for line in maps:
            fields = line.rstrip("\n").split(None, 5)
            if len(fields) < 6 or not fields[5].startswith("/"):
                continue
            path = fields[5]
            if any(part in path for part in ("amd_smi", "amdhip", "hsa-runtime", "libdrm")):
                libraries.add(path)
    return sorted(libraries)


def referenced_entry_points():
    """The AMD SMI C functions the shipped package binds, read from its own wrapper source."""
    import amdsmi

    names = set()
    path = os.path.join(amdsmi.__path__[0], "amdsmi_wrapper.py")
    with open(path) as source:
        tree = ast.parse(source.read())
    for node in ast.walk(tree):
        if not isinstance(node, ast.Assign) or not isinstance(node.value, ast.Attribute):
            continue
        attribute = node.value
        if not attribute.attr.startswith("amdsmi_"):
            continue
        target = attribute.value
        if isinstance(target, ast.Subscript) and isinstance(target.value, ast.Name) and target.value.id == "_libraries":
            names.add(attribute.attr)
    return sorted(names)


def inventory():
    import amdsmi

    start()
    names = referenced_entry_points()
    library = amdsmi.amdsmi_wrapper._libraries["libamd_smi.so"]
    missing = [name for name in names if not hasattr(library, name)]
    version = amdsmi.amdsmi_get_lib_version()
    print(f"libamd_smi: {library._name}")
    for loaded in loaded_libraries():
        print(f"loaded: {loaded}")
    print(f"library version {version}")
    print(f"entry points called by amdsmi: {len(names)}")
    print(f"missing entry points called by amdsmi: {len(missing)}")
    for name in missing:
        print(f"  {name}")
    if missing:
        report("missing entry point")
        raise SystemExit(1)


class Hip:
    def __init__(self):
        self.library = ctypes.CDLL("libamdhip64.so")

    def check(self, status, what):
        if status != 0:
            raise AssertionError(f"{what} failed with HIP status {status}")
        return status

    def name(self):
        buffer = ctypes.create_string_buffer(256)
        self.check(self.library.hipDeviceGetName(buffer, 256, 0), "hipDeviceGetName")
        return buffer.value.decode()

    def pci(self):
        buffer = ctypes.create_string_buffer(32)
        self.check(self.library.hipDeviceGetPCIBusId(buffer, 32, 0), "hipDeviceGetPCIBusId")
        return buffer.value.decode()

    def uuid(self):
        buffer = ctypes.create_string_buffer(16)
        self.check(self.library.hipDeviceGetUuid(buffer, 0), "hipDeviceGetUuid")
        return buffer.raw.hex()

    def memory(self):
        total = ctypes.c_size_t()
        self.check(self.library.hipDeviceTotalMem(ctypes.byref(total), 0), "hipDeviceTotalMem")
        return total.value


def normalise_pci(bus_id):
    domain, rest = bus_id.split(":", 1)
    return f"{int(domain, 16):04x}:{rest}"


def compatible(amdsmi_name, hip_name):
    first = amdsmi_name.removeprefix("AMD ").strip()
    second = hip_name.removeprefix("AMD ").strip()
    return first == second or first in second or second in first


def device():
    amdsmi = start()
    handle_ = handle(amdsmi)
    asic = amdsmi.amdsmi_get_gpu_asic_info(handle_)
    uuid = amdsmi.amdsmi_get_gpu_device_uuid(handle_)
    pci = amdsmi.amdsmi_get_gpu_device_bdf(handle_)
    memory = amdsmi.amdsmi_get_gpu_memory_total(handle_, amdsmi.AmdSmiMemoryType.VRAM)
    print(f"amdsmi: name {asic['market_name']!r}, uuid {uuid}, pci {pci}, target {asic['target_graphics_version']}, memory {memory}")
    hip = Hip()
    hip_name, hip_uuid, hip_pci, hip_memory = hip.name(), hip.uuid(), hip.pci(), hip.memory()
    print(f"hip: name {hip_name!r}, uuid {hip_uuid}, pci {hip_pci}, memory {hip_memory}")
    assert compatible(asic["market_name"], hip_name), f"names differ: AMD SMI {asic['market_name']!r}, HIP {hip_name!r}"
    assert normalise_pci(pci) == normalise_pci(hip_pci), f"PCI addresses differ: AMD SMI {pci}, HIP {hip_pci}"
    assert uuid.replace("-", "").lower() == hip_uuid.lower(), f"UUIDs differ: AMD SMI {uuid}, HIP {hip_uuid}"


def memory():
    amdsmi = start()
    handle_ = handle(amdsmi)
    total = amdsmi.amdsmi_get_gpu_memory_total(handle_, amdsmi.AmdSmiMemoryType.VRAM)
    used = amdsmi.amdsmi_get_gpu_memory_usage(handle_, amdsmi.AmdSmiMemoryType.VRAM)
    print(f"memory: total {total}, used {used}")
    assert total > 0, "total memory is zero"
    assert 0 <= used <= total, f"used {used} outside 0..{total}"


def utilization():
    import amdsmi

    start()
    handle_ = handle(amdsmi)
    busy = ctypes.c_uint32()
    status = amdsmi.amdsmi_wrapper.amdsmi_get_gpu_busy_percent(handle_, ctypes.byref(busy))
    if status != amdsmi.amdsmi_wrapper.AMDSMI_STATUS_SUCCESS:
        raise amdsmi.AmdSmiLibraryException(status)
    print(f"utilization: gpu {busy.value} %")
    assert 0 <= busy.value <= 100, f"gpu utilization out of range: {busy.value}"


def clocks():
    amdsmi = start()
    handle_ = handle(amdsmi)
    for label, kind in [
        ("sys", amdsmi.AmdSmiClkType.SYS),
        ("gfx", amdsmi.AmdSmiClkType.GFX),
        ("mem", amdsmi.AmdSmiClkType.MEM),
    ]:
        try:
            info = amdsmi.amdsmi_get_clock_info(handle_, kind)
        except Exception as error:
            if not not_supported(error):
                raise
            print(f"clock {label}: not supported")
            continue
        print(f"clock {label}: {info['clk']} MHz, min {info['min_clk']}, max {info['max_clk']}")
        assert info["clk"] >= 0, f"{label} clock is negative"
        assert info["max_clk"] >= info["min_clk"], f"{label} max clock below min clock"


def processes():
    amdsmi = start()
    handle_ = handle(amdsmi)
    entries = amdsmi.amdsmi_get_gpu_process_list(handle_)
    print(f"processes: {len(entries)}")
    for entry in entries:
        print(f"  pid {entry['pid']}, name {entry['name']!r}, vram {entry['memory_usage']['vram_mem']}")


def sensors():
    amdsmi = start()
    handle_ = handle(amdsmi)
    queries = [
        ("temperature", lambda: amdsmi.amdsmi_get_temp_metric(handle_, amdsmi.AmdSmiTemperatureType.EDGE, amdsmi.AmdSmiTemperatureMetric.CURRENT)),
        ("power", lambda: amdsmi.amdsmi_get_power_info(handle_)),
        ("fan", lambda: amdsmi.amdsmi_get_gpu_fan_speed(handle_, 0)),
    ]
    for label, query in queries:
        try:
            value = query()
        except Exception as error:
            if not not_supported(error):
                raise
            print(f"sensor {label}: not supported")
            continue
        print(f"sensor {label}: {value}")


HANDLERS = {
    "amdsmi/inventory": inventory,
    "amdsmi/device": device,
    "amdsmi/memory": memory,
    "amdsmi/utilization": utilization,
    "amdsmi/clocks": clocks,
    "amdsmi/processes": processes,
    "amdsmi/sensors": sensors,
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
