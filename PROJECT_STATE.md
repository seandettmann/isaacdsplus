# Isaac DS+ development

Work on develop. Promote reviewed changes to main only when a signed prerelease is requested. Every push to main triggers a prerelease. Stable releases require a finalized version in DS_UPSTREAM.json, matching changelog heading and a manual stable run on main. GitHub Releases is the distribution record. The legacy release.json describes test.7 only.

Thor test.21 confirmed Steam sign-in, download and Wrath gameplay. Pending device checks include edition availability, built-in A/B and X/Y correction, and the hidden touch pause button. Check Start and Back, external controllers, offline relaunch and edition-specific saves. Keep the package and signer pinned. The first new release run starts at test.22, code 214.

## Current work

Local work against develop b8fb22e. Thor setup uses a 10 fps fly. Eight title photos shuffle and crossfade to the HUD over 300 ms. Thor defaults to controller-only split unless configured. A connected controller hides the upper HUD from the first gameplay frame. Disconnect restores it.

Cocoon launch remains automatic. Lower title gear opens Save Management or Display & Map. Labels use the loaded SWF’s Upheaval outlines with a platform fallback. A private :restart activity waits for game process death before starting saves. Back relaunches the original edition.

Manual imports support Android documents and app 113200 Steam Cloud via QR, ownership and SHA-1 verification. Review before replacing. No sync, Cloud uploads or Steam achievement writes. Export recovery, native, Flash so.sol or Steam serial.txt copies. Keep recovery for exact local state. Steam layouts are Original 200 digits/16 fields, Wrath 200/18, Eternal 400/18. Wrath cannot represent unlock indices 95–98. Validate with bash tools/check-cloud.sh og|wotl|eternal serial.txt [recovery].

Host tests passed for all three editions, sparse native slots, incompatible conversions, real Eternal offline round trips, isolated byte-exact undo and upstream Flash readback. Rendered Eternal menu labels. Simulated gear and handoff passed. Lower HUD A centers the original row at up to 1.8× with adaptive bounds. Hearts use two rows of six at most. One to three use 2×, four 1.5×, five 1.2×. Eternal shape bounds passed. Gradle download blocked. Android compilation, lint, live Cloud, PC loading and Thor verification pending. On Android 13 check Cocoon entry, lower touch, save shutdown, import, undo, Back, controller disconnect, map and boss health.

## Build inputs

Use Python 3.12+, Git, curl, C++17 and JDK 17 on Linux. From a clean checkout run

```sh
python3 tools/assemble.py .work/build
bash .work/build/tests/run_ds_tests.sh
```

Use a fresh output directory each time. Assembly verifies pinned IsaacRecomp, applies patches and adds DS+ sources. Android edits use zero-based half-open ranges. Never commit the assembled tree. See IsaacRecomp-LICENSE.txt and third-party notices for upstream terms.

For packaging, add `--art PATH` to assembly with the pinned resource checkout. The release job verifies both PNGs. The main-only android-release environment needs a read-only DS_ART_TOKEN and the existing four Android signing secrets. Configure once on the signing Mac with `bash tools/configure-release.sh`. Keep all keys, tokens and private resources out of public history. Validate the first signed upgrade before retiring the previous build environment.
