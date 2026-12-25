#!/usr/bin/env bash
# Run only from a disposable, assembled checkout. All writes stay in the test directory.
set -euo pipefail
cd "$(dirname "$0")/.."
bin=$(mktemp -d)
trap 'rm -rf "$bin"' EXIT
mkdir "$bin/mods" "$bin/saves"
cp mods/*.mod "$bin/mods/"
gc_sections=-Wl,--gc-sections
if [[ $(uname -s) == Darwin ]]; then gc_sections=-Wl,-dead_strip; fi
flags=(-Ithird_party/plutovg/include -DPLUTOVG_BUILD_STATIC)
for src in third_party/plutovg/source/*.c; do
    "${CC:-cc}" "${flags[@]}" -c "$src" -o "$bin/$(basename "$src").o"
done
"${CXX:-c++}" -std=c++17 -ffunction-sections -fdata-sections "$gc_sections" -Irt "${flags[@]}" tests/atlas_save_test.cpp \
    rt/atlas/{atlas,gfx,html,saveconv,sec_challenges,sec_genesis,sec_mods,sec_runs,ui,widgets}.cpp \
    rt/platform.cpp rt/core.cpp "$bin"/*.o -pthread -o "$bin/check"
(cd "$bin" && ./check)
