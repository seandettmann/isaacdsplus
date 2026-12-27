# Isaac DS+

## Current build

[v0.2.0-test.32](https://github.com/seandettmann/isaacdsplus/releases/download/v0.2.0-test.32/isaacdsplus-0.2.0-test.32.apk)
is published from `8d21a6c9851299af611bdfcf7fc8c24589322ae6`, Android code 224.
[Run 11](https://github.com/seandettmann/isaacdsplus/actions/runs/51899336719)
passed host checks, release unit tests, signing, alignment and package checks.
The public APK download matched GitHub’s SHA-256. The tag matches main.
Stable remains v0.1.0 (code 223).

## Development • 0.2.0-dev

Work `6802a6f5f152e4efdb5f0373eecea22def00809f` keeps pickup text and ink on
the same animation frame, reserves the strip ends and uses field bounds
when measurement fails. [CI](https://github.com/seandettmann/isaacdsplus/actions/runs/52042691014)
passed assembly and host tests. Android checks skipped. All 48 local
renderer simulations passed. No APK or device validation.

Welcome uses More Options on two lines with a matching accessibility label.
C2 hearts start at the upper left in two rows of six. The taller strip
enlarges counters and ARROWS/SPACE while keeping the upper crop.
Direct pushes check private artwork first.

Prior startup and Atlas typography checks passed
[CI](https://github.com/seandettmann/isaacdsplus/actions/runs/52003617583).
Lower Atlas includes presets and editor navigation. X switches focus.
Save Management → Mod files handles character recovery and LAQ import
after shutdown. Preserve recovery filenames. Simulated upgrades and
legacy suspensions passed.

Atlas checks directory sync before grouped edits. Keep saves/.ds-group
intact for startup recovery. Partial edits roll back and conflicts block
loading. Cloud rejects mod collection slots 230–235. Ordinary counters
can still sync. Daily practice stays outside Daily wins.

## Compatibility decisions

Android opens the configured edition directly. More Options offers Atlas
even with one game and Switch Edition with several. Atlas uses a clean
restart, then reloads the game through the intro. Flash Seed and Basementory are opt-in.
Keep native Continuum, protected Atlas writes, controller defaults, display
retries, signing and the private art pin. Custom bindings take priority over
mod shortcuts. Five HUD mods use the upper display. Active or forced mods
exclude new Steam achievement candidates. Resuming a modded run keeps that
exclusion until restart. Daily and custom challenge restores require their
respective engines. Missing Steam stats stay unknown.

## Pending device verification

On Thor with the split HUD, record several active and passive pickups,
pills and cards, including short and long names. Check entry, hold and
fade frame by frame for ink beyond both ends of each title, no sliding
between text and strip, and no overlap with an active boss bar.

On Thor, check More Options for clipping and alignment. Verify C2 counter legibility, the seventh heart wrapping, charge
contrast, full inventory, map space, frame times and memory. Check cold launch, edition switching and returning from Atlas
with both screens and controller focus intact. Check handwriting, edition
lettering, arrows and the download percent sign.
Use the [Thor checklist](docs/thor.md) with backed-up 0.1.0 progress
and uploads disabled. Verify the in-place upgrade, physical power loss,
shared storage, playback and display recovery. Thor playtesting confirmed the existing
Cocoon setup. Scrape the Home tile before choosing art. Check resume,
overlay placement and Rebirth routing separately. Test Steam
separately. Filename discovery and real uploads remain unverified.
