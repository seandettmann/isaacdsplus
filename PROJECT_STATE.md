# Isaac DS+

## Current build

[Stable v0.1.0](https://github.com/seandettmann/isaacdsplus/releases/tag/v0.1.0)
shipped from `3128cc3`, Android code 223, up from test.30 code 222.
[Run 10](https://github.com/seandettmann/isaacdsplus/actions/runs/51261305652)
passed host checks, release unit tests, ARM64 packaging, signer and
alignment verification. Confirmed latest stable status, tag and main SHA.
The public APK matched GitHub’s size (29,445,385 bytes) and SHA-256.

## Active objective

Steam achievements landed in `ce44809`. Manual review and per-edition
automatic sync (off by default) share the same account and schema checks.
Automatic attempts run on title visits and app pause. All 99 IDs matched
the supplied schema. Keep the original chapter 11 IDs. Missing stat blocks
stay pending. Offline tests covered first unlock, lost replies and account
isolation.

The stable release keeps test.30 gameplay and settings. Only metadata
and documentation changed. [Run 21](https://github.com/seandettmann/isaacdsplus/actions/runs/51260867480)
passed the assembled host suite and unsigned Android resources, Java
and unit tests. CI covered the missing local javac.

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
