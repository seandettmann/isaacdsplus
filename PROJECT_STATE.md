# Isaac DS+

## Current build

[v0.2.0-test.32](https://github.com/seandettmann/isaacdsplus/releases/download/v0.2.0-test.32/isaacdsplus-0.2.0-test.32.apk)
is published from `8d21a6c9851299af611bdfcf7fc8c24589322ae6`, Android code 224.
[Run 11](https://github.com/seandettmann/isaacdsplus/actions/runs/51899336719)
passed host checks, release unit tests, signing, alignment and package checks.
The public APK download matched GitHub’s SHA-256. The tag matches main.
Stable remains v0.1.0 (code 223).

## Development • 0.2.0-dev

Lower HUD mockups remain pending. Keep the current layout and compare
three, six and twelve hearts with larger pickups and more top padding.
Only draft geometry passed overlap checks across 1–12 hearts. The game
data is encrypted, so no authentic HUD assets were extracted. No runtime
changes, Android build, Thor or Steam tests for this design.

Work `7ada7113edf6f65ebe071707cf8642748d815243` moves Atlas into title
Options, skips the startup chooser and reuses Atlas Kalam on Android.
[CI](https://github.com/seandettmann/isaacdsplus/actions/runs/52003617583)
passed assembly, host tests, unsigned Android resource processing, Java
compilation and unit tests. Local checks covered eight startup cases,
Options navigation and font loading. No new APK or device testing.

Work `ed4c8b8dc6b5c2741fff08319e645f776089e156` prepares IsaacRecomp 1.9.0
for DS+ prerelease testing. Lower Atlas adds presets and editor navigation.
X switches focus. Save Management → Mod files handles character recovery
and LAQ import after game shutdown. Preserve recovery filenames.

Simulated upgrades and legacy suspensions passed. Confirm frame times
and memory on Thor.

Atlas checks directory sync before grouped edits. Keep saves/.ds-group
intact for startup recovery. Partial edits roll back and conflicts block
loading. Cloud rejects mod collection slots 230–235. Ordinary counters
can still sync. Daily practice stays outside Daily wins.

## Compatibility decisions

Android opens the configured edition directly. Title Options offers Atlas
even with one game and Switch Edition with several. Atlas uses a clean
restart, then reloads the game through the intro. Flash Seed and Basementory are opt-in.
Keep native Continuum, protected Atlas writes, controller defaults, display
retries, signing and the private art pin. Custom bindings take priority over
mod shortcuts. Five HUD mods use the upper display. Active or forced mods
exclude new Steam achievement candidates. Resuming a modded run keeps that
exclusion until restart. Daily and custom challenge restores require their
respective engines. Missing Steam stats stay unknown.

## Pending device verification

On Thor, verify cold launch, edition switching and returning from Atlas
with both screens and controller focus intact. Check handwriting, edition
lettering, arrows and the download percent sign.
Use the [Thor checklist](docs/thor.md) with backed-up 0.1.0 progress
and uploads disabled. Verify the in-place upgrade, physical power loss,
shared storage, playback and display recovery. Thor playtesting confirmed the existing
Cocoon setup. Scrape the Home tile before choosing art. Check resume,
overlay placement and Rebirth routing separately. Test Steam
separately. Filename discovery and real uploads remain unverified.
