# Isaac DS+

## Current build

Stable v0.0.16 shipped from `d7f1abf`, code 218. Develop includes
intro fly → title welcome (`1e8a5e4`, host run 50877028583 passed, Android
skipped). Cocoon export and read-only achievements (`5d75b18`) passed host
and unsigned Android checks in 50871576306 with placeholder drawables.
Neither run produced an APK.

## Active objective

Two-way Steam Cloud candidate `e8a658e`. Opt in from Thor Save
Management → Steam Cloud → Sync settings with downloads enabled. Uploads
require an existing compatible serial.txt and a matching prior baseline.
Title visits and background pauses are best effort. Use Sync now before
switching devices. Five focused suites passed locally. The full local
check stopped at missing javac. [GitHub Actions 50930188121](https://github.com/seandettmann/isaacdsplus/actions/runs/50930188121)
passed workflow, assembly, full host and unsigned Android resource, Java
and unit checks. No APK, release, Thor or live Steam test.

## Pending device verification

Test sync on disposable backed-up saves with the PC game closed. Verify
both directions, conflicts, offline recovery and upload readback. Avoid
simultaneous saves. The held-fire fix (`2f2893d`, host passed, Android
skipped in 50917823634) reasserts held face buttons on same-floor room
changes. Right stick unchanged.

On Thor, hold each face button through doors with normal and charged shots.
Check release during transition, custom bindings and right-stick behavior.
Use the [Thor reference](docs/thor.md) for test details and provisional
setup art choices. Verify normal and skipped intros, adaptive banners
(`ef1853f`), lower HUD (`3963274`), Options and controller routing
(`616d48f`). Check Cocoon resume, overlay and Rebirth isolation. Mobile
picker review pending. Export progression before testing suspension,
upgrade from test.25, edition isolation and failed restores on disposable runs.

## Known blockers

Steam chapter 11 mappings conflict. Verify FlashAchievements.exe and live
stat bits before enabling any writer. Allowlist empty. Cloud pulls remain
opt-in, filename discovery unverified. No live uploads tested. Steam achievement writes disabled.
