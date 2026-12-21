# Isaac DS+ handoff · December 21, 2026

## Resume setup artwork selection

Design only. No Android changes. Private DS+ picker `470689e` deployed separately. Verified browser reload persistence, 23 screens and five selected IDs. iPhone and Thor untested.

Provisional picks by screen (10/23). Review remaining screens next. Preserve existing artwork unless replaced, including Steam Guard QR.

- 01 handheld #12, 02 G6877
- 03–04 U1270 Hairball
- 05 and 07–09 U1259 Polaroid
- 11 and 14 U1284 Eternal Mom

Approved OLED layout #3 uses white illustrations left, setup handwriting right and controller hints below. Rename Settings to Options to match the sticky note. Options uses #21 Gamekid, Saves #6 floppy disk, Display + Map #10 compass. Alternate both original setup chevrons every 240 ms with fixed tips and no sliding. Apply styling to setup and dialogs while preserving logo.

## Develop

Host checks passed for all three. Android and Thor pending.

- `ef1853f` centers banners and boss bars at 6% inset with adaptive backgrounds up to 80% width. Layout, font and transform tests passed. Verify 1+1 FREE, long pickups and stacked bars.
- `3963274` lower HUD strip, adaptive LIFE, horizontal pickups, ARROWS, SPACE and overlapping trinkets. Flash exposes one pocket. Verify golden keys, charge, hearts and inventory across editions.
- `616d48f` OPTIONS note and Settings controller routing. 14 axis checks passed. Test touch, stick, D-pad, A/B, submenus and Back returning control to the top screen.

[Stable v0.0.16](https://github.com/seandettmann/isaacdsplus/releases/tag/v0.0.16) shipped from `d7f1abf`, code 218. [Run 5](https://github.com/seandettmann/isaacdsplus/actions/runs/50698024255) passed host checks, Android unit tests, ARM64 packaging, alignment and signer verification. The anonymous download matched SHA-256 `58360044f173e47b4229a0998bdda096883f05ab61002754acdb42986f0945e3`. Thor testing remains open.

## Suspend and Continue

Test all editions on disposable runs after exporting progression. Recovery exports and Cloud exclude suspensions. Upgrade from test.25, verify saves, bindings, Start pause and combat restriction. Suspend in a cleared room, close and reopen. Check edition isolation, Start retaining the slot and Continue restoring character, inventory and room near the door. Test backup fallback and failed restores with synthetic fixtures.

Continuum integration lives in `patches/zz-suspend.patch` and `rt/ds_suspend.h`. Each edition has one local slot. Writes use temporary files, checksums and a backup. Cleanup waits for playable floor and room agreement. Chosen seeds are excluded. Closing without suspending creates no checkpoint.

## Preserve

- Controller defaults are X/B/Y/A for up/down/left/right, L1 bomb, L2 item, R1 card and Start pause. Saved bindings win. Controller disconnect restores the upper HUD.
- OPTIONS opens Settings. Only **Replace and reload** restarts SDL. Preserve edition checks, undo and offline launch. Steam Cloud downloads are opt-in. Live filename discovery remains unverified. Keep Cloud uploads and achievement writes disabled.

## Build and release

```sh
python3 tools/assemble.py .work/build
bash .work/build/tests/run_ds_tests.sh
```

Never commit assembled sources. Keep package, signer, offset 21 and private art pin. Push runs host checks only, excluding documentation. Dispatch android.yml on main for verify (no upload), test or stable. Host checks and signing run concurrently. Both gate publication. Gradle and compiler outputs use encrypted caching. Token rotation causes a cold build.
