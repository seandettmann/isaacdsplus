# Isaac DS+ development

Work on develop. Promote reviewed changes to main only when a signed prerelease is requested. Every push to main triggers a prerelease. Stable releases require a finalized version in DS_UPSTREAM.json, matching changelog heading and a manual stable run on main. GitHub Releases is the distribution record. 

## Release handoff

Stable v0.0.16 follows test.25 (code 217). Assembly and host checks passed on 3e307ce. Keep the signing identity, package, offset 21 and art pin. Do not distribute the obsolete private build.

Android uses Continuum via patches/zz-suspend.patch and rt/ds_suspend.h. Cleared rooms only, no chosen seeds. Start preserves the one local slot per edition. Restore checks the backup if needed and consumes files after playable floor and room match. No new artwork. Test cold restart, touch, controller, room, inventory, failed restore and split HUD on Thor across all editions.

## Current work

Opt-in Steam downloads use Keystore-backed login, account/edition/storage baselines and a seven-second launch fallback. No uploads. Cloud discovery accepts %GameInstall%serial.txt. Live filename remains unconfirmed. Last check reports stage, counts and HTTP status without remote paths.

B1 lower title menu uses SWF Upheaval and chest artwork. Steam Guard and checks use a private :setup service. Import/export use Android documents. Browsing, backups and cancellation keep SDL running. Only Replace and reload stages a private copy, waits for process death, rechecks storage and both hashes, saves undo and relaunches the original edition.


Thor setup uses a 10 fps fly. The intro picks one of eight photos, reveals the gear at title and crossfades to the HUD over 300 ms. Thor defaults to controller-only split unless configured. A connected controller hides the upper HUD from the first gameplay frame. Disconnect restores it.

Cocoon launches automatically. Android defaults and reset use X/B/Y/A shooting (up/down/left/right), L1 bomb, L2 item, R1 card, Start pause. Saved rebinds take precedence. Host tests passed.

Manual imports support Android documents and app 113200 Steam Cloud via QR, ownership and SHA-1 verification. Review before replacing. No Cloud uploads or Steam achievement writes. Export recovery, native, Flash so.sol or Steam serial.txt copies. Keep recovery for exact local state. Steam layouts are Original 200 digits/16 fields, Wrath 200/18, Eternal 400/18. Wrath cannot represent unlock indices 95–98. Validate with bash tools/check-cloud.sh og|wotl|eternal serial.txt [recovery].

Upper room framing is independent of overlay bounds. Host crop tests passed. Verify pausing during a boss and pickups on Thor. HUD A scales to 1.8× with six hearts per row, two rows maximum.

## Build inputs

From a clean checkout run

```sh
python3 tools/assemble.py .work/build
bash .work/build/tests/run_ds_tests.sh
```

Assembly verifies pinned IsaacRecomp, applies patches and adds DS+ sources. Android edits use zero-based half-open ranges. Never commit the assembled tree. See IsaacRecomp-LICENSE.txt and third-party notices for upstream terms.

For packaging, add `--art PATH` to assembly with the pinned resource checkout. The release job verifies both PNGs. The main-only android-release environment needs a read-only DS_ART_TOKEN and the existing four Android signing secrets. Keep secrets and PNGs private.
