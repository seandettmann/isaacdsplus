# Isaac DS+

## Current build

[v0.0.17-test.29](https://github.com/seandettmann/isaacdsplus/releases/tag/v0.0.17-test.29)
shipped from `e4ff76f`, Android code 221. Stable remains v0.0.16, code 218.
[Run 8](https://github.com/seandettmann/isaacdsplus/actions/runs/51140556478)
passed host checks, Android release unit tests, ARM64 packaging, signer and
alignment verification. Confirmed prerelease label, tag commit and completed
28.1 MB APK download. Thor and live Steam testing remain open.

## Active objective

Setup artwork `e6ce0d6` implements the final [23 screen choices](docs/thor.md).
Private art pin `ed34ee7` adds five two-frame loops. Matching screens share
a 230 ms clock. Steam Guard keeps its QR code. Native dialogs use side
art in landscape and animated icons in compact windows.

Test 29 includes held fire, intro and title changes, Options, HUD and
banners, Cocoon export, read-only achievements and opt-in two-way Cloud.
Setup mapping, timing, layouts and private frame checks passed before release.
A partial local checkout lacked the signer checksum for assembly. GitHub
completed full assembly and signed verification.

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
