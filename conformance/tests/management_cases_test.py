import os
import subprocess
import sys
import tempfile
import textwrap
import unittest

SCRIPT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "interpreters", "python", "management_cases.py")

FAKE_PYNVML = """
import os

class Library:
    _name = "libnvidia-ml.so.1"

    def __init__(self, exports):
        self.exports = exports

    def __getattr__(self, name):
        if name not in self.exports:
            raise AttributeError(name)

        def call(*arguments):
            if name in os.environ.get("FAKE_NVML_UNSUPPORTED", "").split(","):
                raise NotSupported(name)
            return 0

        return call

class NotSupported(Exception):
    pass

nvmlLib = None
NVML_TEMPERATURE_GPU = 0

def nvmlInit():
    global nvmlLib
    nvmlLib = Library(set(filter(None, os.environ.get("FAKE_NVML_EXPORTS", "").split(","))))

def nvmlSystemGetCudaDriverVersion():
    return 13030

def nvmlSystemGetDriverVersion():
    return "580.65.06"

def nvmlDeviceGetCount():
    _nvmlGetFunctionPointer("nvmlDeviceGetCount")()
    return 1

def nvmlDeviceGetHandleByIndex(index):
    return index + 1

def nvmlDeviceGetTemperature(handle, sensor):
    return _nvmlGetFunctionPointer("nvmlDeviceGetTemperature")(handle, sensor)

def nvmlDeviceGetPowerUsage(handle):
    return _nvmlGetFunctionPointer("nvmlDeviceGetPowerUsage")(handle)

def nvmlDeviceGetFanSpeed(handle):
    return _nvmlGetFunctionPointer("nvmlDeviceGetFanSpeed")(handle)

def _nvmlGetFunctionPointer(name):
    return getattr(nvmlLib, name)
"""

EXPORTS = "nvmlDeviceGetCount,nvmlDeviceGetTemperature,nvmlDeviceGetPowerUsage,nvmlDeviceGetFanSpeed"


class ManagementCases(unittest.TestCase):
    def setUp(self):
        self.directory = tempfile.TemporaryDirectory()
        self.addCleanup(self.directory.cleanup)
        with open(os.path.join(self.directory.name, "pynvml.py"), "w") as handle:
            handle.write(textwrap.dedent(FAKE_PYNVML))
        self.environment = dict(os.environ, PYTHONPATH=self.directory.name, FAKE_NVML_EXPORTS=EXPORTS)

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

    def test_listing_names_the_nvml_cases(self):
        status, output = self.run_script(["--list"])
        self.assertEqual(status, 0, output)
        self.assertIn("nvml/inventory\n", output)
        self.assertIn("nvml/device\n", output)
        self.assertIn("nvml/sensors\n", output)

    def test_inventory_passes_when_every_referenced_entry_point_exists(self):
        status, output = self.run_script(["--case", "nvml/inventory"])
        self.assertEqual(status, 0, output)
        self.assertIn("entry points called by pynvml: 4", output)
        self.assertIn("missing entry points called by pynvml: 0", output)

    def test_inventory_fails_and_names_a_missing_entry_point(self):
        exports = EXPORTS.replace(",nvmlDeviceGetTemperature", "")
        status, output = self.run_script(["--case", "nvml/inventory"], FAKE_NVML_EXPORTS=exports)
        self.assertNotEqual(status, 0, output)
        self.assertEqual(self.classification(output), "missing entry point")
        self.assertIn("nvmlDeviceGetTemperature", output)

    def test_a_not_supported_sensor_is_reported_and_passes(self):
        unsupported = "nvmlDeviceGetTemperature,nvmlDeviceGetPowerUsage,nvmlDeviceGetFanSpeed"
        status, output = self.run_script(["--case", "nvml/sensors"], FAKE_NVML_UNSUPPORTED=unsupported)
        self.assertEqual(status, 0, output)
        self.assertEqual(output.count("not supported"), 3, output)

    def test_an_unknown_case_is_an_argument_error(self):
        status, output = self.run_script(["--case", "nvml/none"])
        self.assertEqual(status, 2, output)


if __name__ == "__main__":
    unittest.main()
