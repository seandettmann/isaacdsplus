# Isaac DS+

## Current build

Stable v0.0.16 shipped from `d7f1abf`, code 218. Develop includes
intro fly → title welcome (`1e8a5e4`, host run 50877028583 passed, Android
skipped). Cocoon export and read-only achievements (`5d75b18`) passed host
and unsigned Android checks in 50871576306 with placeholder drawables.
Neither run produced an APK.

## Active objective

Workflow update complete on develop at `5abb27d`. Added `/status`, `/check`
and `/handoff`, shortened project instructions and moved command procedures
out of the default context. The 15 workflow tests passed locally on Python
3.9 and 3.12. GitHub Actions run [50901137649](https://github.com/seandettmann/isaacdsplus/actions/runs/50901137649)
passed pinned assembly, the host suite and automatically selected unsigned
Android resource checks, Java compilation and unit tests using placeholder
drawables. No APK, release or gameplay changes. No new Thor or Steam testing.

## Pending device verification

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
