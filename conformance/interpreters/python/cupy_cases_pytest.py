"""Pytest plugin for the CuPy conformance cases.

During listing it writes every collected node id as one JSON string per line, so an id whose parameter
repr embeds a line break survives the driver's line-oriented protocol.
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
