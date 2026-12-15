#!/bin/sh
# rebuilds every cubin in manifest.tsv and manifest-sm86.tsv; reference compiler: nvcc and ptxas 13.3.73 (cuda_13.3.r13.3/compiler.38244171_0)
cd "$(dirname "$0")" || exit 1
tab=$(printf '\t')
for manifest in manifest.tsv manifest-sm86.tsv; do
  while IFS=$tab read -r source target; do
    nvcc -ccbin /usr/bin/g++-11 -cubin -arch="$target" -o "$source.$target.cubin" "$source.cu" || exit 1
  done < "$manifest"
done
