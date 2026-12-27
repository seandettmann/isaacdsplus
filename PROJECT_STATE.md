# Isaac DS+

## Current build

[v0.2.0-test.32](https://github.com/seandettmann/isaacdsplus/releases/download/v0.2.0-test.32/isaacdsplus-0.2.0-test.32.apk)
shipped from `8d21a6c9851299af611bdfcf7fc8c24589322ae6`, Android code 224.
[Run 11](https://github.com/seandettmann/isaacdsplus/actions/runs/51899336719)
passed host, release unit, signing, alignment and package checks. Public APK
checksum and tag verified. Stable remains v0.1.0 (223).

## Development • 0.2.0-dev

Work `bb29f410d26bb9c62fe852a163b29bed578ce09b` adds Save & Exit below
Exit to Main Menu and Continue below Start on the existing parchment.
Back defaults on pause. Continue gets initial controller focus with a
saved run. Center a held left stick before navigating. Cleared rooms only,
one slot per edition. Start preserves it.

[CI](https://github.com/seandettmann/isaacdsplus/actions/runs/52055464583)
passed assembly and the host suite. Android checks skipped. Local Python
lacked tarfile filters, so GitHub ran the full suite.
Local host simulations passed focus, touch, three scales, four stick
directions, save storage and 1,008 daily plans. No APK or device validation.

Pickup ink follows measured text with spare end space. More Options wraps
on Welcome. C2 hearts start upper left in two rows of six. Direct pushes
check private artwork first.

## Compatibility decisions

Launch the configured edition directly. More Options offers Atlas even
with one edition and Switch Edition with several. Atlas restarts through
the intro. X switches focus. Preserve controller defaults, display retries,
signing, art pin and native Continuum. Bindings override shortcuts.
Five HUD mods use the upper display.

Preserve saves/.ds-group and recovery filenames. Atlas verifies directory
sync, rolls back partial edits and blocks conflicting loads. Manage Mod
files after shutdown for character recovery and LAQ import. Cloud rejects
mod slots 230–235 but allows ordinary counters. Active or forced mods exclude
Steam achievement candidates, including restored modded runs until restart.
Unknown stats stay unknown. Flash Seed and Basementory are opt-in. Daily
and challenge restores require their engines. Practice excludes Daily wins.

## Pending device verification

Use the [Thor checklist](docs/thor.md) with backed-up 0.1.0 progress and
uploads disabled. Test both editions with split HUD on/off. Pause while
moving. Check Back, disabled reasons in combat and with a full slot, and
arrow spacing. Save by D-pad and A, cold launch, check Continue focus,
then tap to restore room, inventory and health. Confirm consumption.
Repeat by stick and touch. Drag off to cancel. Check Start preserves the
slot and dialogs hide both labels.

Check short/long pickup banners through fades with a boss bar, More Options,
C2 wrapping, charge, map, inventory, performance and memory. Verify typography,
download percent, edition switching, Atlas return, upgrade, power loss,
shared storage, playback and display recovery. Cocoon setup confirmed.
Scrape Home before choosing art. Verify resume, overlays and Rebirth routing.
Steam filename discovery and real uploads remain untested.
