# Isaac DS+

## Current build

[v0.0.17-test.29](https://github.com/seandettmann/isaacdsplus/releases/tag/v0.0.17-test.29)
shipped from `e4ff76f`, Android code 221. Stable remains v0.0.16, code 218.
[Run 8](https://github.com/seandettmann/isaacdsplus/actions/runs/51140556478)
passed host checks, Android release unit tests, ARM64 packaging, signer and
alignment verification. Confirmed prerelease label, tag commit and completed
28.1 MB APK download. Thor and live Steam testing remain open.

## Active objective

Steam achievements landed in `ce44809`. Manual review and per-edition
automatic sync (off by default) share the same account and schema checks.
Automatic attempts run on title visits and app pause. All 99 IDs matched
the supplied schema. Keep the original chapter 11 IDs. Missing stat blocks
stay pending. Offline tests covered first unlock, lost replies and account
isolation.

`896ca1e` fixed the Android fixture compilation failure in run 19.
[Run 20](https://github.com/seandettmann/isaacdsplus/actions/runs/51247945153)
passed workflow helpers, assembly, full host suite and unsigned Android
resources, Java and unit tests. CI covered the missing local javac.
No new APK or release.

## Pending device verification

Follow the [achievement checklist](docs/thor.md) on Thor. Verify Steam
readback, offline retry, sign-out and Cocoon display independently.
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

Cloud pulls remain opt-in, filename discovery unverified. Live achievement
and save uploads are untested. Missing stats stay unknown.
