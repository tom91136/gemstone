#!/bin/sh
# Applies each <Package>.patch to that package's installed copy in a Julia depot. The diff is rooted at the package
# directory and applied without fuzz, so a changed upstream file stops the build.
set -eu

depot=$1
patches=$2

for patch in "$patches"/*.patch; do
  [ -f "$patch" ] || continue
  package=$(basename "$patch" .patch)
  directory=
  for candidate in "$depot/packages/$package"/*/; do
    [ -d "$candidate" ] || continue
    if [ -n "$directory" ]; then
      echo "multiple installed copies of package $package in $depot" >&2
      exit 1
    fi
    directory=$candidate
  done
  if [ -z "$directory" ]; then
    echo "package $package is not installed in $depot" >&2
    exit 1
  fi
  patch --batch --forward --fuzz=0 -d "$directory" -p1 <"$patch"
done
