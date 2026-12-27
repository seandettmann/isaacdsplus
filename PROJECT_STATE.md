# Isaac DS+

## Current build

[v0.2.0-test.32](https://github.com/seandettmann/isaacdsplus/releases/download/v0.2.0-test.32/isaacdsplus-0.2.0-test.32.apk)
shipped from `8d21a6c9851299af611bdfcf7fc8c24589322ae6`, Android code 224.
[Run 11](https://github.com/seandettmann/isaacdsplus/actions/runs/51899336719)
passed host, release unit, signing, alignment and package checks. Public APK
checksum and tag verified. Stable remains v0.1.0 (223).

## Development • 0.2.0-dev

Work `c8e9a1c15b73acac67a5907de3532c57d9f4882e` connects Options to
More Options on the lower display. The foreground photo fades to paper
for 250 ms, then centered handwriting appears over 250 ms. Back reverses
the transition. The arrow moves between displays.

[Checks](https://github.com/seandettmann/isaacdsplus/actions/runs/52060412769)
passed assembly, host tests and unsigned Android resources, Java and unit
tests. Local Python lacked tarfile filters. Host simulations covered photo
geometry, focus, input and fades. No new APK, Thor or Steam verification.

Save & Exit requires a cleared room. Back defaults on pause. Continue
defaults below Start with a saved run. Start preserves the edition slot.
Keep pickup ink padding and upper-left hearts in two rows of six.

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

On Thor, test both editions with and without Continue. Highlight Options.
Down selects More Options, A opens, B returns to the note, Up restores
Options. Confirm one arrow and no double moves with slow or held stick
and D-pad. Test dialogs, wake and display disconnect. Check all eight
photos for border and pin alignment, touch every row and reverse mid-fade.
Confirm submenu return focus, edition switching and Atlas return.

Follow the [Thor checklist](docs/thor.md) with backed-up progress and
uploads off. Test split HUD on/off, pause while moving, disabled saves,
slot preservation, cold Continue, inventory, health and slot consumption.
Check touch cancellation, banners during boss fights, HUD spacing,
typography, download progress, memory, performance, upgrades, power loss,
shared storage and playback. Cocoon setup confirmed. Scrape Home before
choosing art. Verify resume, overlays, Rebirth routing, Steam filename
discovery and real uploads.
