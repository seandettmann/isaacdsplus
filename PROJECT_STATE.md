# Isaac DS+

## Current build

[v0.2.0-test.32](https://github.com/seandettmann/isaacdsplus/releases/download/v0.2.0-test.32/isaacdsplus-0.2.0-test.32.apk)
is published from `8d21a6c9851299af611bdfcf7fc8c24589322ae6`, Android code 224.
[Run 11](https://github.com/seandettmann/isaacdsplus/actions/runs/51899336719)
passed host checks, release unit tests, signing, alignment and package checks.
The public APK download matched GitHub’s SHA-256. The tag matches main.
Stable remains v0.1.0 (code 223).

## Development • 0.2.0-dev

Work 8834ab5 documents Cocoon extraction, scraping and artwork selection.
[CI](https://github.com/seandettmann/isaacdsplus/actions/runs/51984049167)
passed host tests and unsigned Android resources, Java and unit tests.
Local assembly was unavailable in the partial checkout. No APK published.

Work `ed4c8b8dc6b5c2741fff08319e645f776089e156` prepares IsaacRecomp 1.9.0
for DS+ prerelease testing. Lower Atlas adds presets and editor navigation.
X switches focus. Save Management → Mod files handles character recovery
and LAQ import after game shutdown. Preserve recovery filenames.

[Run 26](https://github.com/seandettmann/isaacdsplus/actions/runs/51898142909)
passed workflow tests, assembly, host tests, unsigned Android resources,
Java compilation and unit tests. CI covered the local Gradle download failure.
Simulated 0.1.0 upgrade and legacy suspensions passed. Linux tests covered
Bumba, The Gone, Daily resume, failed suspension, 145k ticks, 43 additional
deaths and 500 Atlas visits. Confirm frame times and memory on Thor.

Atlas checks directory sync before grouped edits. Keep saves/.ds-group
intact for startup recovery. Partial edits roll back and conflicts block
loading. Cloud rejects mod collection slots 230–235. Ordinary counters
can still sync. Daily practice stays outside Daily wins.

## Compatibility decisions

Atlas appears even with one game. Flash Seed and Basementory are opt-in.
Keep native Continuum, protected Atlas writes, controller defaults, display
retries, signing and the private art pin. Custom bindings take priority over
mod shortcuts. Five HUD mods use the upper display. Active or forced mods
exclude new Steam achievement candidates. Resuming a modded run keeps that
exclusion until restart. Daily and custom challenge restores require their
respective engines. Missing Steam stats stay unknown.

## Pending device verification

Use the [Thor checklist](docs/thor.md) with backed-up 0.1.0 progress
and uploads disabled. Verify the in-place upgrade, physical power loss,
shared storage, playback and display recovery. Thor playtesting confirmed the existing
Cocoon setup. Scrape the Home tile before choosing art. Check resume,
overlay placement and Rebirth routing separately. Test Steam
separately. Filename discovery and real uploads remain unverified.
