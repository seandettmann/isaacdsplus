# Isaac DS+

## Current build

[Stable v0.2.0](https://github.com/seandettmann/isaacdsplus/releases/download/v0.2.0/isaacdsplus-0.2.0.apk)
shipped from main `4cd8a41d03cc06dd1ed4186828e27811c76eb0ea`, Android code 227.
[Run 14](https://github.com/seandettmann/isaacdsplus/actions/runs/52897959472)
passed host, release unit, signing, alignment and package checks. Verified
Latest, tag, README download path and APK SHA-256 against GitHub and the
signed build. Last prerelease was test.34 (226).

## Development • 0.2.0 released

4cd8a41 adds the full README review and automated release metadata and
guide checks. [Checks #44](https://github.com/seandettmann/isaacdsplus/actions/runs/52897377282)
passed workflow and host tests. Menu changes 1a9135d passed host and unsigned
Android [checks #43](https://github.com/seandettmann/isaacdsplus/actions/runs/52897022786).
Main and the stable tag match 4cd8a41. Keep only the two approved B3
images public. Claude [onboarding](onboarding.md), [templates](project-instructions.md)
and owner-only delegation, review and acceptance procedures pushed to
develop at cae6cb5. Markdown only, no build selected. 20 helper tests,
Java focus, command metadata and local links passed. A disposable test
caught a missing held-stick reset. Next, the owner runs the solo exercise,
local plugin setup and read-only trial. Platform settings, real delegation
and the edit trial remain unverified. No standing delegation or new
publication authority.

## Compatibility decisions

Fresh private Steam setup requires consent, remembered login and verified
installation. Preserve upgrades and local play. Only **Sync now** sends
saves. Close other clients because concurrent writes can race commit.
Submit only durable pending awards automatically. Review replacements with
suspensions. Keep four copies per side and recover interrupted undo using
both hashes. See [sync audit](steam-sync.md).

Keep direct launch, read-only Run History and native Save & Exit. Leave
old mod selections dormant except for required Continue engines. Preserve
LAQ files without exposing custom playback, editors, console or mods.
Exclude modded resumes from Steam awards until restart. Preserve character
saves, unknown stats, local slots 230–235, Practice exclusions, rollback,
signer, art pin, bindings, HUD fallback and cross-screen navigation.

## Pending device verification

A1 shipped. Host tests passed for all three layouts, local outlines and
controller focus. Unknown outlines use marker lettering.

Back up offline. In each edition, use a disposable suspension to check
Continue spacing, lettering and focus. Confirm full-size Start without it.
On Wrath and Eternal, highlight Options and press Down to reach More Options.
Test D-pad and left stick separately, A to open, B and Up to return.
Unexpected destinations remain unresolved. Compare controller and touch
routes, recording screen, focus and any restart.

For the sync audit, start [Thor stage 1](thor.md) offline.
Back up first. Stop between stages. Use disposable data for the upgrade
matrix and later stages. Verify progress, preferences, Continue, legacy
engines, stock play after resume, history, navigation, wake, HUD, edition
switching and Cocoon routing. Test cancellation, account isolation, expired
login, conflicts, offline awards, low storage, interruption and recovery.

Only with separate live-write approval, verify disposable PC and Thor saves,
filenames, batch visibility, concurrent edits, lost replies, exact readback,
unrelated stats and duplicate prevention before rollout.
