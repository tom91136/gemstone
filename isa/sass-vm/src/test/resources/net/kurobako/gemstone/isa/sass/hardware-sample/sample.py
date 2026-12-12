#!/usr/bin/env python3
import os
import statistics
import subprocess
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
REPEATS, SHARED = 40, 65536
CUDA_INCLUDE = os.environ.get("CUDA_INCLUDE", os.path.join(os.environ.get("CUDA_HOME", "/usr/local/cuda"), "include"))
CONTROLS = {"mixbench_ffma16": 88.00, "bar2_w1": 58.00}
TOLERANCE = 0.005


def launcher(work):
    binary = os.path.join(work, "launch")
    if not os.path.exists(binary):
        subprocess.run(["clang++-19", "-std=c++17", "-O1", f"-I{CUDA_INCLUDE}", os.path.join(HERE, "launch.cpp"),
                        "-o", binary, "-lcuda"], check=True)
    return binary


def timed(binary, cubin, kernel, warps, trips, block_warps):
    output = subprocess.run([binary, cubin, kernel, str(warps), str(trips), str(SHARED), str(REPEATS),
                             str(block_warps)], capture_output=True, text=True, timeout=600, check=True).stdout
    samples = {}
    for line in output.splitlines():
        parts = line.split()
        if parts[0] != "warp":
            raise SystemExit(f"{cubin}: {line}")
        warp, end, start, trips_read = int(parts[1]), int(parts[5]), int(parts[7]), int(parts[9])
        if trips_read != trips:
            raise SystemExit(f"{cubin}: warp {warp} read trips {trips_read}, expected {trips}")
        samples.setdefault(warp, []).append(((end - start) & 0xFFFFFFFF) / trips)
    return samples


def main():
    work, manifest = sys.argv[1], sys.argv[2]
    binary = launcher(work)
    measured = []
    controls = {}
    for line in open(manifest):
        if not line.strip():
            continue
        fields = line.rstrip("\n").split("\t")
        name, cubin, kernel, warps, trips = fields[:5]
        block_warps = int(fields[5]) if len(fields) > 5 else 1
        warps, trips = int(warps), int(trips)
        try:
            samples = timed(binary, cubin, kernel, warps, trips, block_warps)
        except subprocess.CalledProcessError as error:
            print(f"{name}\tfailed\t{error.returncode}", flush=True)
            continue
        if len(samples) != warps:
            print(f"{name}\tfailed\t{len(samples)} warps reported, expected {warps}", flush=True)
            continue
        minima = {}
        hits = {}
        for warp in sorted(samples):
            values = samples[warp]
            low = min(values)
            minima[warp] = low
            hits[warp] = sum(1 for value in values if value <= low * (1 + TOLERANCE / 10))
            print(f"{name}\twarp {warp}\tmin {low:.4f}\tmax {max(values):.4f}\thits {hits[warp]}/{len(values)}",
                  flush=True)
        median = statistics.median(minima.values())
        measured.append((name, warps, median))
        if name in CONTROLS:
            controls.setdefault(name, []).append((median, min(hits.values())))
    with open(os.path.join(work, "measured.tsv"), "w") as handle:
        for name, warps, cycles in measured:
            handle.write(f"{name}\t{warps}\t{cycles:.4f}\n")
    failed = False
    for name, expected in CONTROLS.items():
        if name not in controls:
            print(f"control {name}\tmissing", flush=True)
            failed = True
            continue
        for median, least_hits in controls[name]:
            error = abs(median - expected) / expected
            ok = error <= TOLERANCE and least_hits >= 2
            print(f"control {name}\texpected {expected:.2f}\tgot {median:.4f}\terror {error * 100:.2f}% "
                  f"hits {least_hits}\t{'ok' if ok else 'FAILED'}", flush=True)
            failed = failed or not ok
    sys.exit(1 if failed else 0)


if __name__ == "__main__":
    main()
