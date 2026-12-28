# Isaac DS+

## Current build

[v0.2.0-test.34](https://github.com/seandettmann/isaacdsplus/releases/download/v0.2.0-test.34/isaacdsplus-0.2.0-test.34.apk)
shipped from `83cd2174ea9193ab1f4ab9f1a4026315c2062994`, Android code 226.
[Run 13](https://github.com/seandettmann/isaacdsplus/actions/runs/52252993205)
passed host, release unit, signing, alignment and package checks. APK download and tag verified. Downloaded APK SHA-256 matches GitHub and the signed build. Stable remains v0.1.0 (223).

## Development • 0.2.0-dev

Prerelease readiness work `6149d935589a23bfe2f53c2d4a562d18a3388ff5`.
[Checks #40](https://github.com/seandettmann/isaacdsplus/actions/runs/52252203646)
passed assembly, host tests, unsigned Android resources, Java compilation
and unit tests. Upgrade fixtures cover v0.1.0 and test.33. Local assembly
lacked Python tarfile filters. Steam transfers and preferences were simulated.
Test.34 published as a prerelease. No Thor results or live Steam writes.

## Compatibility decisions

Fresh private Steam setup requires consent, remembered login and verified
installation. Preserve upgrades and local play. Only **Sync now** sends
saves. Close other clients because concurrent writes can race commit.
Submit only durable pending awards automatically. Review replacements with
suspensions. Keep four copies per side and recover interrupted undo using
both hashes. See [sync audit](docs/steam-sync.md).

Keep direct launch, read-only Run History and native Save & Exit. Leave
old mod selections dormant except for required Continue engines. Preserve
LAQ files without exposing custom playback, editors, console or mods.
Exclude modded resumes from Steam awards until restart. Preserve character
saves, unknown stats, local slots 230–235, Practice exclusions, rollback,
signer, art pin, bindings, HUD fallback and cross-screen navigation.

## Pending device verification

On test.34, start [Thor stage 1](docs/thor.md) offline.
Back up first. Stop between stages. Use disposable data for the upgrade
matrix and later stages. Verify progress, preferences, Continue, legacy
engines, stock play after resume, history, navigation, wake, HUD, edition
switching and Cocoon routing. Test cancellation, account isolation, expired
login, conflicts, offline awards, low storage, interruption and recovery.

Only with separate live-write approval, verify disposable PC and Thor saves,
filenames, batch visibility, concurrent edits, lost replies, exact readback,
unrelated stats and duplicate prevention before rollout.
