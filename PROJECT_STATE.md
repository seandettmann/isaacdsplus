# Isaac DS+

## Current build

Stable v0.0.16 shipped from `d7f1abf`, code 218. Develop includes
intro fly → title welcome (`1e8a5e4`, host run 50877028583 passed, Android
skipped). Cocoon export and read-only achievements (`5d75b18`) passed host
and unsigned Android checks in 50871576306 with placeholder drawables.
Neither run produced an APK.

## Active objective

Develop `2f2893d` adds a candidate fix for face-button fire stopping at
doorways on Thor. Android reasserts a still-held shoot direction once on
a same-floor room change, without sending a release. Right stick unchanged.
A local C++ harness covered four buttons, releases, duplicate bindings and
run/floor changes. Local host checks stopped at missing javac.
[GitHub Actions 50917823634](https://github.com/seandettmann/isaacdsplus/actions/runs/50917823634)
passed workflow tests, pinned assembly and the full host suite. Android
verification skipped. No APK, release, Thor retest or live Steam test.

## Pending device verification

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
opt-in, filename discovery unverified. No uploads or achievement writes.
