import os


def preloaded_runtime(library):
    entries = os.environ.get("LD_PRELOAD", "").split(":")
    return next((path for path in entries if os.path.basename(path).startswith(library)), None)


def unimplemented_entry_points(library):
    with open(library + ".stubs") as handle:
        return set(handle.read().split())
