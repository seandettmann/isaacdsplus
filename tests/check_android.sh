#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../android"
[[ -f gradlew ]] || { echo 'Run only in an assembled build tree' >&2; exit 1; }
# Only this disposable compile tree uses placeholders for private drawables.
res=app/src/main/res
mkdir -p "$res/drawable-nodpi" "$res/drawable-xxxhdpi"
for path in nodpi/ds_setup_ink nodpi/ds_isaac_oled xxxhdpi/ds_mom_portrait; do
  if [[ -e "$res/drawable-$path.png" || -L "$res/drawable-$path.png" ]]; then
    echo "Expected a disposable build without private artwork" >&2
    exit 1
  fi
  echo 'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=' | openssl base64 -d -A > "$res/drawable-$path.png"
done
bash gradlew :app:processReleaseResources :app:compileReleaseJavaWithJavac :app:testReleaseUnitTest --no-daemon --console=plain
