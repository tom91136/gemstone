import os
import re
import tempfile


class UnsupportedTarget(Exception):
    pass


def unsupported_target(text):
    try:
        import triton

        arch = triton.runtime.driver.active.get_current_target().arch
    except Exception:
        return None
    if not isinstance(arch, str):
        return None
    match = re.search(rf"unsupported target: '{re.escape(arch)}'", text)
    return match.group(0) if match else None


def run_captured(call):
    with tempfile.TemporaryFile() as handle:
        saved = os.dup(2)
        os.dup2(handle.fileno(), 2)
        try:
            call()
            failure = None
        except BaseException as error:
            failure = error
        finally:
            os.dup2(saved, 2)
            os.close(saved)
        handle.seek(0)
        return handle.read().decode(errors="replace"), failure
