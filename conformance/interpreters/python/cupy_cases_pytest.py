"""Pytest plugin for the CuPy conformance cases.

During listing it writes every collected node id and the number of devices its multi_gpu mark asks for (0
without the mark) as one JSON array per line, so an id whose parameter repr embeds a line break survives the
driver's line-oriented protocol.

A requested case is selected by collecting its module and deselecting every item whose node id is not in
the requested set, because pytest cannot resolve a node id whose first `[` sits in an earlier `::` segment.
"""

import json
import os
import re

import pytest

GPU_REQUIREMENT = re.compile(r"(\d+) GPUs required")


def required_devices(item):
    if item.get_closest_marker("multi_gpu") is None:
        return 0
    reasons = (str(mark.kwargs.get("reason", "")) for mark in item.iter_markers("skipif"))
    counts = [int(match[1]) for match in map(GPU_REQUIREMENT.fullmatch, reasons) if match]
    if not counts:
        raise ValueError(f"{item.nodeid}: the multi_gpu mark carries no device count")
    return max(counts)


@pytest.hookimpl(trylast=True)
def pytest_collection_finish(session):
    path = os.environ.get("CONFORMANCE_CUPY_CASES_FILE")
    if not path:
        return
    with open(path, "w") as handle:
        for item in session.items:
            handle.write(json.dumps([item.nodeid, required_devices(item)]) + "\n")


def requested():
    path = os.environ.get("CONFORMANCE_CUPY_SELECTED")
    if not path:
        return None
    with open(path) as handle:
        return {line.rstrip("\n") for line in handle if line.strip()}


class CaseSelector:
    def __init__(self, identities):
        self.identities = set(identities)

    @pytest.hookimpl(trylast=True)
    def pytest_collection_modifyitems(self, config, items):
        kept = [item for item in items if item.nodeid in self.identities]
        dropped = [item for item in items if item.nodeid not in self.identities]
        if dropped:
            config.hook.pytest_deselected(items=dropped)
        items[:] = kept


@pytest.hookimpl(trylast=True)
def pytest_collection_modifyitems(config, items):
    identities = requested()
    if identities is not None:
        CaseSelector(identities).pytest_collection_modifyitems(config, items)
