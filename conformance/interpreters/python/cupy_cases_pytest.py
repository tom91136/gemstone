"""Pytest plugin for the CuPy conformance cases.

During listing it writes every collected node id as one JSON string per line, so an id whose parameter
repr embeds a line break survives the driver's line-oriented protocol.

A requested case is selected by collecting its module and deselecting every item whose node id is not in
the requested set, because pytest cannot resolve a node id whose first `[` sits in an earlier `::` segment.
"""

import json
import os

import pytest


@pytest.hookimpl(trylast=True)
def pytest_collection_finish(session):
    path = os.environ.get("CONFORMANCE_CUPY_CASES_FILE")
    if not path:
        return
    with open(path, "w") as handle:
        for item in session.items:
            handle.write(json.dumps(item.nodeid) + "\n")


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
