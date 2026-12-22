# Isaac DS+

## Current build

Stable v0.0.16 shipped from `d7f1abf`, code 218. Develop includes intro fly
and title welcome (`1e8a5e4`), Cocoon export and read-only achievements
(`5d75b18`), and two-way Steam Cloud (`e8a658e`, checks passed).

## Active objective

Setup artwork `e6ce0d6` implements the final [23 screen choices](docs/thor.md).
Private art pin `ed34ee7` adds five two-frame loops. Matching screens share
a 230 ms clock. Steam Guard keeps its QR code. Native dialogs use side
art in landscape and animated icons in compact windows.

Local checks verified mappings, timing, seven layouts, private frames,
six asset checksums and rejection of altered art. Local full assembly lacked
`rt/`. [GitHub Actions 51130019882](https://github.com/seandettmann/isaacdsplus/actions/runs/51130019882)
passed workflow, assembly, full host and unsigned Android resource, Java
and unit checks. No APK, release, Thor or live Steam test.

## Pending device verification

Check setup continuity, QR readability, account paths, dialog controls,
pause and reduced motion on Thor. Test Cloud opt-in through Save Management
with backed-up disposable saves and PC game closed. Uploads require an
existing compatible serial.txt and matching baseline. Verify conflicts,
offline recovery and both directions. Use Sync now before switching devices.

Check held face buttons through doors (`2f2893d`), charge, release and
remaps. Right stick unchanged. Verify normal and skipped intros, adaptive
banners, lower HUD, Options, controller routing, Cocoon resume, overlay
and Rebirth isolation. Export progress before testing suspension, upgrade
from test.25, edition isolation and failed restores.

## Known blockers

Steam chapter 11 mappings conflict. Verify FlashAchievements.exe and live
stat bits before enabling any writer. Allowlist empty. Cloud pulls remain
opt-in, filename discovery unverified. No live uploads tested. Steam achievement writes disabled.
