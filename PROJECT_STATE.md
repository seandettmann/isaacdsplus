# Isaac DS+

## Current build

[v0.2.0-test.33](https://github.com/seandettmann/isaacdsplus/releases/download/v0.2.0-test.33/isaacdsplus-0.2.0-test.33.apk)
shipped from `097e9c523c10a7a92ddae30e1397149631b159ac`, Android code 225.
[Run 12](https://github.com/seandettmann/isaacdsplus/actions/runs/52193545859)
passed host, release unit, signing, alignment and package checks. APK download and tag verified. GitHub SHA-256 matches the build. Stable remains v0.1.0 (223).

## Development • 0.2.0-dev

Work `f0f4b53ec09f62fef0cfd44e3e6d0b3a5824a7f6` hardens Steam sync and recovery (B).
[Checks #39](https://github.com/seandettmann/isaacdsplus/actions/runs/52247352496)
passed assembly, host tests, unsigned Android resources, Java compilation
and unit tests. Local tests used simulated Steam transfers and preferences.
No new APK, Thor verification or live Steam writes.

Fresh private setup requires confirmation, remembered login and verified
installation. Preserve upgrades and local play. Background checks hold
uploads for **Sync now** because a concurrent PC write can still race
commit. Close other clients. Only durable pending awards qualify for
automatic submission. Review replacements with suspended runs. Keep four
copies per side and recover interrupted undo using both save hashes.
See the [sync audit](docs/steam-sync.md).

## Compatibility decisions

Keep DS+ independent of Atlas. More Options has automatic read-only Run
History, no editors, console or mod browser. Ignore legacy toggles.
Exclude other mods and modded resumes from awards. Preserve unknown stats,
slots 230–235 locally, recovery names, group rollback, character saves,
suspensions, engine requirements and Practice exclusions.

Keep signer, art pin, direct launch, intro return, bindings, display retries,
HUD fallback, cross-screen focus, sequential 250 ms fades, pickup padding
and left-aligned hearts. Save & Exit requires a cleared room. Default to
Back on pause and Continue below Start. Start preserves the slot.

## Pending device verification

After the next authorized prerelease, start [Thor stage 1](docs/thor.md)
offline. Stop between stages. Use disposable data after stage 1.
Simulate fresh consent, cancellation, test.33 upgrades, both editions,
account changes, expired login, offline restart, interrupted transfers,
low storage, pending unlocks and recovery with a suspension. Check touch,
stick, D-pad, masked ID, settings shortcut, conflicts and default Cancel.

Test history filters, X, Back, cold Continue and single recording. Verify
switch cancellation, reinstall, isolation, photos, wake, disconnect and
overlays. Cocoon setup confirmed. Scrape Home before artwork. Check Rebirth routing.

Only with separate live-write approval, verify disposable PC and Thor saves,
filenames, batch visibility, concurrent edits, lost replies, exact readback,
unrelated stats and duplicate prevention before rollout.
