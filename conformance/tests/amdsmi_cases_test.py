import os
import subprocess
import sys
import tempfile
import textwrap
import unittest

SCRIPT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "interpreters", "python", "amdsmi_cases.py")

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
from . import amdsmi_wrapper
from .amdsmi_wrapper import _libraries

class AmdSmiLibraryException(Exception):
    def __init__(self, err_code):
        self.err_code = err_code

class AmdSmiTemperatureType:
    EDGE = 0

class AmdSmiTemperatureMetric:
    CURRENT = 0

def amdsmi_init():
    pass

def amdsmi_get_processor_handles():
    return [1]

def amdsmi_get_lib_version():
    return {"major": 7, "minor": 0, "release": 2}

def amdsmi_get_temp_metric(handle, sensor, metric):
    return _libraries["libamd_smi.so"].amdsmi_get_temp_metric(handle, sensor, metric)

def amdsmi_get_power_info(handle):
    return _libraries["libamd_smi.so"].amdsmi_get_power_info(handle)

def amdsmi_get_gpu_fan_speed(handle, index):
    return _libraries["libamd_smi.so"].amdsmi_get_gpu_fan_speed(handle, index)
"""

EXPORTS = "amdsmi_get_temp_metric,amdsmi_get_power_info,amdsmi_get_gpu_fan_speed"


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

    def test_an_unknown_case_is_an_argument_error(self):
        status, output = self.run_script(["--case", "amdsmi/none"])
        self.assertEqual(status, 2, output)


if __name__ == "__main__":
    unittest.main()
