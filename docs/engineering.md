# Engineering map

## Where changes belong

DS+ adapts the original Flash game for two Android displays. It tracks
IsaacRecomp as a pinned upstream. [DS_UPSTREAM.json](../tools/config/DS_UPSTREAM.json)
records upstream, checksums, version inputs and private art revision.
[assemble.py](../tools/assemble.py) combines upstream, patches and local
sources in a disposable directory. Edit the overlay and rebuild, never
commit the assembled tree. Keep the installed package, signer, version
offset, storage paths and art revision stable.

Java names below live in [the Android package](../src/android/app/src/main/java/io/github/isaacrecomp/).
Start at the boundary implicated by the report.

| Area | Trace | First evidence |
| --- | --- | --- |
| Installation | DsSetupActivity, DsSetupMenu, DsSteamContent, DsSyncConsent | Interrupted install and preserved upgrade preferences |
| Title input | src/patches/controls.cpp.patch, src/patches/IsaacActivity.java56.json, ThorPresentationController, DsTitleMenu, DsTitleFocus, DsMenuAxis | src/tests/DsTitleFocusTest.java plus Thor focus transfer |
| Parchment | src/patches/menuui.cpp.patch, src/rt/ds_run_menu.inc | src/tests/ds_run_menu_test.cpp plus actual sheet bounds |
| Split HUD | src/rt/thor_split_policy.h, src/rt/thor_hud_policy.h, src/rt/thor_map_layout.h, ThorPresentationController | src/tests/thor_split_policy_test.cpp plus disconnect and wake |
| Suspension | src/patches/zz-suspend.patch, src/rt/ds_suspend.h | src/tests/ds_suspend_test.cpp plus failed restore |
| Progress | DsSaveActivity, DsCloudSync, DsAchievementSync, src/rt/ds_achievement_observer.h | src/tests/DsSyncSafetyTest.java and staged Steam checks |

## Controller regression lessons

Check native Options detection in `ds_run_menu.inc` (expansion sheet
geometry in `1a9135d`) separately from Android focus handling (`c8e9a1c`).
In
`DsTitleFocus.step`, a mostly vertical Down can be claimed before SDL's
threshold. In `motion`, returning Up consumes the remaining deflection
until neutral so the upper menu does not move twice. Check both paths
before changing thresholds. The [focused Java exercise](onboarding.md)
isolates that state machine. For an unexpected destination record input,
focused row, activity, restart and return path, then compare touch with
D-pad and stick on the same edition. Do not infer routing from focus alone.

## Verification

From the root, inspect `git status -sb` and `python3 tools/dev.py check --dry-run`.
The selector includes untracked files. Inspect unexpected selections before
starting costly work. Markdown needs a link, scope and consistency check.
For code use [development checks](../README.md#development-checks).
The native policy subset alone misses the run menu and Java focus tests.
Use the assembled host suite for both and unsigned Android checks for
integration. A synthetic focus transition proves neither SDL delivery nor
what is visible on the device.

For progress work use [the sync audit](steam-sync.md) and
[staged Thor checks](thor.md). Separate host simulations, Android compilation,
unit tests, signed artifact checks, Thor observation and live Steam results.
Record build, edition, storage and exact reproduction steps. Keep evidence
private when it contains accounts or save data.

## Delivery

- [Checks](../.github/workflows/checks.yml) covers code pushes and pull
  requests. Verify the work SHA, which can precede the handoff commit.
- [Signed Android release](../.github/workflows/android.yml) runs from main
  by explicit dispatch. A develop push produces no player build.
- [Draft attachment](../.github/workflows/attach-apk.yml) still references
  release.json. That file describes a historical draft. Do not use it to
  identify the current build or edit it during routine updates.
