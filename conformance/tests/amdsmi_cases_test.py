import importlib.util
import os
import subprocess
import sys
import tempfile
import textwrap
import unittest
from unittest import mock

SCRIPT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "interpreters", "python", "amdsmi_cases.py")
sys.path.insert(0, os.path.dirname(SCRIPT))

FAKE_WRAPPER = """
import os

AMDSMI_STATUS_NOT_SUPPORTED = 2

class Library:
    _name = "libamd_smi.so"

    def __getattr__(self, name):
        if name not in os.environ.get("FAKE_AMDSMI_EXPORTS", "").split(","):
            raise AttributeError(name)

        def call(*arguments):
            if name in os.environ.get("FAKE_AMDSMI_UNSUPPORTED", "").split(","):
                import amdsmi
                raise amdsmi.AmdSmiLibraryException(AMDSMI_STATUS_NOT_SUPPORTED)
            return 0

        return call

_libraries = {"libamd_smi.so": Library()}

try:
    amdsmi_get_temp_metric = _libraries["libamd_smi.so"].amdsmi_get_temp_metric
except AttributeError:
    amdsmi_get_temp_metric = None
try:
    amdsmi_get_power_info = _libraries["libamd_smi.so"].amdsmi_get_power_info
except AttributeError:
    amdsmi_get_power_info = None
try:
    amdsmi_get_gpu_fan_speed = _libraries["libamd_smi.so"].amdsmi_get_gpu_fan_speed
except AttributeError:
    amdsmi_get_gpu_fan_speed = None
"""

FAKE_INIT = """
import os

from . import amdsmi_wrapper
from .amdsmi_wrapper import _libraries

class AmdSmiLibraryException(Exception):
    def __init__(self, err_code):
        self.err_code = err_code

class AmdSmiTemperatureType:
    EDGE = 0

class AmdSmiTemperatureMetric:
    CURRENT = 0

class AmdSmiClkType:
    SYS = 0
    GFX = 0
    MEM = 4

def amdsmi_init():
    pass

def amdsmi_get_processor_handles():
    return [1]

def amdsmi_get_lib_version():
    return {"major": 7, "minor": 0, "release": 2}

def amdsmi_get_clock_info(handle, kind):
    values = dict(item.split("=") for item in os.environ.get("FAKE_AMDSMI_CLOCKS", "sys=1000,gfx=1000,mem=0").split(","))
    label = {AmdSmiClkType.SYS: "sys", AmdSmiClkType.MEM: "mem"}.get(kind, "gfx")
    value = int(values.get(label, "0"))
    return {"clk": value, "min_clk": 0, "max_clk": value}

def amdsmi_get_temp_metric(handle, sensor, metric):
    return _libraries["libamd_smi.so"].amdsmi_get_temp_metric(handle, sensor, metric)

def amdsmi_get_power_info(handle):
    return _libraries["libamd_smi.so"].amdsmi_get_power_info(handle)

def amdsmi_get_gpu_fan_speed(handle, index):
    return _libraries["libamd_smi.so"].amdsmi_get_gpu_fan_speed(handle, index)
"""

EXPORTS = "amdsmi_get_temp_metric,amdsmi_get_power_info,amdsmi_get_gpu_fan_speed"

UUID = "4748494a-4b4c-4d4e-4f50-515253545556"


class FakeHip:
    def __init__(self, name="Gemstone gfx1030", uuid=UUID, pci="0000:00:01.0", memory=1073741824):
        self.values = {"name": name, "uuid": uuid.replace("-", ""), "pci": pci, "memory": memory}

    def name(self):
        return self.values["name"]

    def uuid(self):
        return self.values["uuid"]

    def pci(self):
        return self.values["pci"]

    def memory(self):
        return self.values["memory"]


class AmdsmiCases(unittest.TestCase):
    def setUp(self):
        self.directory = tempfile.TemporaryDirectory()
        self.addCleanup(self.directory.cleanup)
        package = os.path.join(self.directory.name, "amdsmi")
        os.makedirs(package)
        self.write("amdsmi/__init__.py", FAKE_INIT)
        self.write("amdsmi/amdsmi_wrapper.py", FAKE_WRAPPER)
        self.environment = dict(os.environ, PYTHONPATH=self.directory.name, FAKE_AMDSMI_EXPORTS=EXPORTS)

    def write(self, relative, content):
        path = os.path.join(self.directory.name, relative)
        with open(path, "w") as handle:
            handle.write(textwrap.dedent(content))

    def run_script(self, arguments, **environment):
        completed = subprocess.run(
            [sys.executable, SCRIPT, *arguments],
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            text=True,
            env=dict(self.environment, **environment),
        )
        return completed.returncode, completed.stdout

    def classification(self, output):
        markers = [line for line in output.splitlines() if line.startswith("conformance-classification: ")]
        self.assertLessEqual(len(markers), 1, output)
        return markers[0].split(": ", 1)[1] if markers else None

    def test_listing_names_the_amdsmi_cases(self):
        status, output = self.run_script(["--list"])
        self.assertEqual(status, 0, output)
        self.assertIn("amdsmi/inventory\n", output)
        self.assertIn("amdsmi/device\n", output)
        self.assertIn("amdsmi/sensors\n", output)

    def test_inventory_passes_when_every_bound_entry_point_exists(self):
        status, output = self.run_script(["--case", "amdsmi/inventory"])
        self.assertEqual(status, 0, output)
        self.assertIn("entry points called by amdsmi: 3", output)
        self.assertIn("missing entry points called by amdsmi: 0", output)

    def test_inventory_fails_and_names_a_missing_entry_point(self):
        exports = EXPORTS.replace(",amdsmi_get_power_info", "")
        status, output = self.run_script(["--case", "amdsmi/inventory"], FAKE_AMDSMI_EXPORTS=exports)
        self.assertNotEqual(status, 0, output)
        self.assertEqual(self.classification(output), "missing entry point")
        self.assertIn("amdsmi_get_power_info", output)

    def test_a_not_supported_sensor_is_reported_and_passes(self):
        unsupported = EXPORTS
        status, output = self.run_script(["--case", "amdsmi/sensors"], FAKE_AMDSMI_UNSUPPORTED=unsupported)
        self.assertEqual(status, 0, output)
        self.assertEqual(output.count("not supported"), 3, output)

    def load(self):
        spec = importlib.util.spec_from_file_location("amdsmi_cases", SCRIPT)
        module = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(module)
        return module

    def test_device_identity_requires_equal_memory_totals(self):
        module = self.load()
        asic = {"market_name": "Gemstone gfx1030"}
        module.check_identity(asic, UUID, "0000:00:01.0", 1073741824, FakeHip())
        with self.assertRaises(AssertionError) as caught:
            module.check_identity(asic, UUID, "0000:00:01.0", 8589934592, FakeHip())
        self.assertIn("memory totals differ", str(caught.exception))

    def test_the_hip_runtime_is_the_preloaded_one(self):
        module = self.load()
        hip = "/opt/gemstone/libamdhip64.so.7"
        for preload, expected in ((f"/opt/gemstone/libhsa-runtime64.so.1:{hip}", hip), ("", "libamdhip64.so")):
            with mock.patch.dict(os.environ, {"LD_PRELOAD": preload}), mock.patch.object(module.ctypes, "CDLL") as load:
                module.Hip()
            load.assert_called_once_with(expected)

    def test_a_zero_sys_clock_fails(self):
        status, output = self.run_script(["--case", "amdsmi/clocks"], FAKE_AMDSMI_CLOCKS="sys=0,gfx=0,mem=0")
        self.assertEqual(status, 1, output)
        self.assertIn("sys clock is zero", output)

    def test_a_zero_mem_clock_passes(self):
        status, output = self.run_script(["--case", "amdsmi/clocks"], FAKE_AMDSMI_CLOCKS="sys=1000,gfx=1000,mem=0")
        self.assertEqual(status, 0, output)
        self.assertIn("clock mem: 0 MHz", output)

    def test_an_unknown_case_is_an_argument_error(self):
        status, output = self.run_script(["--case", "amdsmi/none"])
        self.assertEqual(status, 2, output)


if __name__ == "__main__":
    unittest.main()
