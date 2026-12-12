#!/bin/sh
# Builds one Python environment into the interpreter cache. The interpreter itself is the pinned standalone build in the cache.
set -eu

cache=$1
environment=$2
key=$3
requirements=$4
python_directory=$5
offline=$6
no_dependencies=${7:-0}

interpreter="$cache/$python_directory/bin/python3"
if [ ! -x "$interpreter" ]; then
  echo "missing pinned interpreter: $interpreter" >&2
  exit 1
fi
target="$cache/$environment-$key"
wheels="$cache/wheels-$key"

if [ ! -f "$wheels/.complete" ]; then
  if [ "$offline" = "1" ]; then
    echo "offline environment build has no wheel cache: $wheels" >&2
    exit 1
  fi
  rm -rf "$wheels"
  mkdir -p "$wheels"
  dependency_option=
  [ "$no_dependencies" = "1" ] && dependency_option=--no-deps
  PIP_DISABLE_PIP_VERSION_CHECK=1 "$interpreter" -m pip download --only-binary=:all: --require-hashes $dependency_option \
    --no-cache-dir --dest "$wheels" -r "$requirements"
  touch "$wheels/.complete"
fi

rm -rf "$target"
"$interpreter" -m venv "$target"
PIP_DISABLE_PIP_VERSION_CHECK=1 "$target/bin/python" -m pip install --no-index --find-links "$wheels" --no-deps \
  --no-compile -r "$requirements"

home=$(sed -n 's/^home = //p' "$target/pyvenv.cfg")
executable=$(sed -n 's/^executable = //p' "$target/pyvenv.cfg")
ln -sfn "$(realpath --relative-to="$target/bin" "$cache/$python_directory/bin/python3")" "$target/bin/python3"
sed -i "s|^home = .*|home = $(realpath --relative-to="$target/bin" "$home")|; \
s|^executable = .*|executable = $(realpath --relative-to="$target/bin" "$executable")|; \
/^command = /d" "$target/pyvenv.cfg"

site_packages=$("$target/bin/python" -c 'import sysconfig; print(sysconfig.get_path("purelib"))')
site_packages=${site_packages#"$target"/}
if [ -d "$target/$site_packages/nvidia/cu13/nvvm" ]; then
  mkdir -p "$target/cuda/nvvm/lib64" "$target/cuda/nvvm/libdevice" "$target/cuda/lib64"
  ln -s "../../../$site_packages/nvidia/cu13/lib/libnvvm.so.4" "$target/cuda/nvvm/lib64/libnvvm.so.4"
  ln -s libnvvm.so.4 "$target/cuda/nvvm/lib64/libnvvm.so"
  ln -s "../../../$site_packages/nvidia/cu13/nvvm/libdevice/libdevice.10.bc" "$target/cuda/nvvm/libdevice/libdevice.10.bc"
  ln -s "../../$site_packages/nvidia/cu13/lib/libnvvm.so.4" "$target/cuda/lib64/libnvvm.so.4"
fi

printf '%s\n' "$key" >"$target/.key"
touch "$target/.complete"
du -sh "$target"
