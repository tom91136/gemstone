#!/usr/bin/env python3
# usage: python3 -I sample.py <work dir> <manifest.tsv>
# manifest.tsv: name<TAB>cubin<TAB>kernel<TAB>warps<TAB>trips, one row per generated probe
# builds launch.cpp beside this script, runs every probe on the card and writes <work>/measured.tsv with
# name<TAB>warps<TAB>cycles per trip (median over warps of the per-warp minimum over repeats)
import os
import statistics
import subprocess
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
REPEATS, SHARED = 8, 65536
CUDA_INCLUDE = os.environ.get("CUDA_INCLUDE", os.path.join(os.environ.get("CUDA_HOME", "/usr/local/cuda"), "include"))


def busy():
    apps = subprocess.run(["nvidia-smi", "--query-compute-apps=pid,name", "--format=csv,noheader"],
                          capture_output=True, text=True, check=True).stdout
    return [line for line in apps.splitlines() if line.strip() and "kwin_wayland" not in line]


def compile_launcher(work):
    binary = os.path.join(work, "launch")
    subprocess.run(["clang++-19", "-std=c++17", "-O1", f"-I{CUDA_INCLUDE}", os.path.join(HERE, "launch.cpp"),
                    "-o", binary, "-lcuda"], check=True)
    return binary


def timed(binary, cubin, kernel, warps, trips, block_warps=1):
    output = subprocess.run([binary, cubin, kernel, str(warps), str(trips), str(SHARED), str(REPEATS),
                             str(block_warps)], capture_output=True, text=True, timeout=600, check=True).stdout
    rows = {}
    for line in output.splitlines():
        parts = line.split()
        if parts[0] != "warp":
            raise SystemExit(f"{cubin}: {line}")
        warp, end, start, trips_read = int(parts[1]), int(parts[5]), int(parts[7]), int(parts[9])
        if trips_read != trips:
            raise SystemExit(f"{cubin}: warp {warp} read trips {trips_read}, expected {trips}")
        cycles = ((end - start) & 0xFFFFFFFF) / trips
        rows[warp] = min(rows.get(warp, cycles), cycles)
    return rows


def main():
    work, manifest = sys.argv[1], sys.argv[2]
    binary = compile_launcher(work)
    measured = []
    for line in open(manifest):
        if not line.strip():
            continue
        fields = line.rstrip("\n").split("\t")
        name, cubin, kernel, warps, trips = fields[:5]
        block_warps = int(fields[5]) if len(fields) > 5 else 1
        warps, trips = int(warps), int(trips)
        while busy():
            print("waiting for", busy(), flush=True)
            subprocess.run(["sleep", "5"])
        try:
            rows = timed(binary, cubin, kernel, warps, trips, block_warps)
        except subprocess.CalledProcessError as error:
            print(f"{name}\tfailed\t{error.returncode}", flush=True)
            continue
        if len(rows) != warps:
            print(f"{name}\tfailed\t{len(rows)} warps reported, expected {warps}", flush=True)
            continue
        for warp in sorted(rows):
            print(f"{name}\twarp {warp}\t{rows[warp]:.4f}", flush=True)
        measured.append((name, warps, statistics.median(rows.values())))
    with open(os.path.join(work, "measured.tsv"), "w") as handle:
        for name, warps, cycles in measured:
            handle.write(f"{name}\t{warps}\t{cycles:.4f}\n")


if __name__ == "__main__":
    main()
