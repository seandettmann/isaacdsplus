# Isaac DS+ handoff · December 21, 2026

## Where to resume

`ef1853f` centers top banners and boss bars at 6% inset. Separate backgrounds fit measured text up to 80% width. [Host checks](https://github.com/seandettmann/isaacdsplus/actions/runs/50732778635) and local layout, font and transform tests passed. Android and Thor pending. Verify 1+1 FREE, long pickups and stacked boss bars.

`3963274` redesigned the lower HUD. [Host checks](https://github.com/seandettmann/isaacdsplus/actions/runs/50731236610) passed. Fixed strip with adaptive LIFE, horizontal pickups, ARROWS, SPACE and overlapping trinkets. Flash exposes one pocket. Android build and Thor testing pending. Verify golden keys, charge meter, full hearts and inventory transitions across editions.

`616d48f` replaces the gear with the approved OPTIONS note and routes controller input through Settings. [Host checks](https://github.com/seandettmann/isaacdsplus/actions/runs/50712224472) and 14 local axis checks passed. Android compilation and Thor testing remain open. Next, test touch, stick, D-pad, A/B, both submenus and BACK returning control to the top screen.

Use `seandettmann/isaacdsplus` on `develop`. See AGENTS.md for /push, /prerelease and /release.

[Stable v0.0.16](https://github.com/seandettmann/isaacdsplus/releases/tag/v0.0.16) shipped from `d7f1abf`, code 218. [Run 5](https://github.com/seandettmann/isaacdsplus/actions/runs/50698024255) passed host checks, Android unit tests, ARM64 packaging, alignment and signer verification. The anonymous download matched SHA-256 `58360044f173e47b4229a0998bdda096883f05ab61002754acdb42986f0945e3`. Thor testing remains open.

## Next playtest · Suspend Run and Continue

Repeat on Original, Wrath of the Lamb and Eternal. Use disposable runs. Export progression before testing upgrades. Recovery exports and Steam Cloud do not include suspensions.

1. Upgrade from test.25 and check saves and controller bindings. Verify Start pauses and suspension is disabled during combat.
2. Clear a room. Record floor, room, character, health, inventory and pickups. Select **Suspend Run** and wait for the main menu. Close DS+ completely and reopen.
3. Verify **Continue** appears only for that edition. **Start** should leave the occupied slot intact. Try touch and D-pad selection.
4. Continue and compare recorded state. Expect re-entry near the door. Check the split HUD, map, boss bars and pickup framing. Confirm the slot clears after successful restoration.
5. With synthetic fixtures, check backup fallback and retention when both copies fail. Never corrupt player files.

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
