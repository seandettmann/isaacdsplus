# Isaac DS+

## Current build

[v0.2.0-test.33](https://github.com/seandettmann/isaacdsplus/releases/download/v0.2.0-test.33/isaacdsplus-0.2.0-test.33.apk)
shipped from `097e9c523c10a7a92ddae30e1397149631b159ac`, Android code 225.
[Run 12](https://github.com/seandettmann/isaacdsplus/actions/runs/52193545859)
passed host, release unit, signing, alignment and package checks. APK download and tag verified. GitHub SHA-256 matches the build. Stable remains v0.1.0 (223).

## Development • 0.2.0-dev

Work `adf464a90d28a397e68ab709f8203379a733f4b1` puts read-only Run History
directly in More Options (B). Recording is automatic. No mod browser,
editor or console. [Checks](https://github.com/seandettmann/isaacdsplus/actions/runs/52162352523)
passed assembly, host tests and unsigned Android resources, Java and unit
tests. Thor and live Steam testing remain pending. README still mentions the title gear for Display & Map. Use More Options.

## Compatibility decisions

Launch the configured edition directly. History returns through the intro.
X switches focus. Ignore legacy Basementory, Continuum and console toggles.
Other enabled or forced mods block Steam candidates. Modded resumes stay
excluded until restart. Preserve unknown stats, recovery filenames,
saves/.ds-group rollback and separate character backups. Cloud excludes
slots 230–235. Daily and challenge restores require their engines.
Practice excludes Daily wins.

Preserve signer, art pin, bindings over shortcuts, display retries and upper
HUD fallback for five mods. Keep cross-screen focus, sequential 250 ms fades,
pickup ink padding and two left-aligned rows of six hearts. Save & Exit
requires a cleared room. Default to Back on pause and Continue below Start
when available. Start preserves the slot.

## Pending device verification

On Thor, use touch, stick and D-pad. Check empty and populated history,
X, search, filters, shoulders, Back and same-edition return. Verify neither
screen allows editing, clearing, mods or console access. Suspend, cold
Continue and finish once. Expect one entry. Check Steam eligibility with
legacy toggles and exclusion after modded resumes.

Test both editions, eight photos, focus, wake and disconnect. Cancel Steam
switches at login and mid-download. Verify reinstall, offline selection,
save isolation and unchanged Cloud preferences. Replace only verified
downloads and skip Cloud import on switch.

Follow the [Thor checklist](docs/thor.md) with backups and uploads off.
Cocoon setup confirmed. Scrape Home before choosing art. Verify resume,
overlays, Rebirth routing, Steam filenames and real uploads separately.
