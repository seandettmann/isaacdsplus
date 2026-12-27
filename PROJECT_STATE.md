# Isaac DS+

## Current build

[v0.2.0-test.32](https://github.com/seandettmann/isaacdsplus/releases/download/v0.2.0-test.32/isaacdsplus-0.2.0-test.32.apk)
shipped from `8d21a6c9851299af611bdfcf7fc8c24589322ae6`, Android code 224.
[Run 11](https://github.com/seandettmann/isaacdsplus/actions/runs/51899336719)
passed host, release unit, signing, alignment and package checks. Public APK
checksum and tag verified. Stable remains v0.1.0 (223).

## Development • 0.2.0-dev

Work `bb7dc6549cd866f35811c69a2739ebdb78e4d046` implements centered
Mods & Extras (A). Five tools open directly. Save Editor defaults to Back.
Android ignores the legacy Continuum switch without deleting settings.

[Checks](https://github.com/seandettmann/isaacdsplus/actions/runs/52142628486)
passed assembly, host tests, unsigned Android resources, Java and unit tests.
Local assembly lacked tarfile filters and GitHub DNS. No APK, Thor or Steam test.

Keep the cross-screen arrow and 250 ms each for photo then lettering.
Save & Exit requires a cleared room. Back defaults on pause. Continue
defaults below Start with a saved run. Start preserves the edition slot.
Keep pickup ink padding and upper-left hearts in two rows of six.

## Compatibility decisions

Launch the configured edition directly. More Options offers Mods & Extras
and Switch Edition. With multiple editions, the local picker also offers
Download from Steam. Only the internal switch flow replaces a working Steam
file after verification. It skips Cloud import. Tools open directly and return through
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

With only Eternal, cancel Switch Edition at login and mid-download.
Check progress and Continue. Install Wrath, cold start, reinstall, switch
back and verify save isolation and Cloud preferences. With multiple editions
test offline selection and Download from Steam.

Test both editions with and without Continue. From Options use Down, A,
B and Up across screens. Check one arrow, held stick, D-pad, dialogs,
wake and disconnect. Check borders, pin, touch and fade reversal on all
eight photos.

On Thor, try More Options → Mods & Extras by touch, D-pad and stick.
Check all five routes, X focus, unsaved prompts, B parent focus and same
edition return without the Atlas room. With disposable saves and uploads off,
check warning text ignores taps, Back defaults and only Open Editor proceeds.
Check both screens and presets hide Continuum. Test Save & Exit, Continue
and Steam eligibility with only the old Continuum switch enabled.

Follow the [Thor checklist](docs/thor.md) with backups and uploads off.
Cover HUD, banners, suspension recovery, setup, upgrades, storage,
power loss and playback. Cocoon setup confirmed. Scrape Home before
choosing art. Verify resume, overlays, Rebirth routing, Steam filenames
and real uploads separately.
