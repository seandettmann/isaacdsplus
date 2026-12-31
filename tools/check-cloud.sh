#!/usr/bin/env bash
# Offline only. Input paths are relative to the caller, never copied into the repo.
set -eu
tools=$(cd "$(dirname "$0")" && pwd)
base="$tools/.."
if [[ -d "$base/src/android" ]]; then base="$base/src"; fi
src="$base/android/app/src/main/java/io/github/isaacrecomp"
bin=$(mktemp -d)
trap 'rm -rf "$bin"' EXIT
javac --release 17 -d "$bin" "$src"/{DsProgress,DsCatalog,DsCloudSave}.java "$tools/DsCloudCheck.java"
java -cp "$bin" io.github.isaacrecomp.DsCloudCheck "$@"
