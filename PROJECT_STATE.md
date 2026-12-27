# Isaac DS+

## Current build

[v0.2.0-test.32](https://github.com/seandettmann/isaacdsplus/releases/download/v0.2.0-test.32/isaacdsplus-0.2.0-test.32.apk)
shipped from `8d21a6c9851299af611bdfcf7fc8c24589322ae6`, Android code 224.
[Run 11](https://github.com/seandettmann/isaacdsplus/actions/runs/51899336719)
passed host, release unit, signing, alignment and package checks. Public APK
checksum and tag verified. Stable remains v0.1.0 (223).

## Development • 0.2.0-dev

Work `fc2b0242b11c88b68f12db15fe467c2b789f5f16` enables Switch Edition
and Steam reinstalls with one edition. Keep the centered Welcome menu,
250 ms photo fade followed by 250 ms lettering fade and cross-screen arrow.

[Checks](https://github.com/seandettmann/isaacdsplus/actions/runs/52132666805)
passed assembly, host tests and unsigned Android resources, Java and unit
tests. Local Python lacked tarfile filters. Synthetic tests covered failed
and cancelled downloads, replacement and save isolation. No APK or live
Thor or Steam verification.

Save & Exit requires a cleared room. Back defaults on pause. Continue
defaults below Start with a saved run. Start preserves the edition slot.
Keep pickup ink padding and upper-left hearts in two rows of six.

## Compatibility decisions

Launch the configured edition directly. More Options always offers Atlas
and Switch Edition. With multiple editions, the local picker also offers
Download from Steam. Only the internal switch flow replaces a working Steam
file after verification. It skips Cloud import. Atlas restarts through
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

On Thor with only Eternal, open More Options → Switch Edition. Cancel at
sign-in, then during download. Reopen Eternal and confirm Continue and
progress. Download Wrath, cold start, reinstall Wrath, then switch back to
Eternal. Verify separate saves, Continue and unchanged Cloud preferences.
With another local edition, check offline selection and Download from Steam.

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
