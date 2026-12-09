import contextlib
import io

import triton
import triton.language as tl
from triton.backends.compiler import GPUTarget
from triton.compiler import ASTSource, compile


@triton.jit
def kernel(pointer):
    tl.store(pointer, 1.0)


for capability in (35, 37, 50, 60, 70, 75, 80, 86, 89, 90):
    try:
        with contextlib.redirect_stdout(io.StringIO()), contextlib.redirect_stderr(io.StringIO()):
            compile(ASTSource(kernel, signature={"pointer": "*fp32"}), target=GPUTarget("cuda", capability, 32))
    except Exception:
        continue
    print(capability)
    break
else:
    raise SystemExit("no compute capability compiles")
