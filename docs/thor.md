# Thor design and playtest reference

Read only the section needed for the current feature. Track results in docs/PROJECT_STATE.md.

## Steam verification on the Ayn Thor

Identify the installed build and approved signed target from
[project state](PROJECT_STATE.md) before testing. The former test.33 upgrade
scenario is a historical fixture for a disposable installation. Never
downgrade a current device to recreate it. On a current device use the
installed build for the offline baseline and skip the upgrade step until
a newer authorized build exists. Record both versions, edition,
storage, step and result. Stop at each stage for review. Keep QR codes,
tokens, account details and save files private.

### Stage 1 — Existing progress, offline only

1. Close Isaac on PC. Put the Thor in airplane mode before opening the installed build
   from Cocoon. At title, choose More Options → Save Management → Export save.
   Save a verified recovery copy outside app storage and keep its filename.
   Record the edition, unlock count, Continue availability and sync settings.
   Export characters separately if used. A recovery export excludes the suspended run.
2. Install the newer build over the baseline offline. Never uninstall or clear data. Skip this
   upgrade on an irreplaceable suspension. Open from Cocoon. Expect no new
   enrollment, unchanged progress, Continue and settings. Do not resume.
3. Check Steam Cloud and Back with touch, D-pad, left stick and B. For a
   remembered account, inspect Recovery and cancel any preview. Expect no
   save change. Stay offline if either automatic feature is enabled.

**Stop** on export failure, signing conflict, missing progress, changed settings,
an unexpected prompt or a missing Continue. Keep both copies and record the screen.

### Stage 2 — Disposable installation and saves, no Steam writes

4. Use an isolated test installation and disposable licensed account. Never
   clear your primary installation. Cancel setup after edition selection.
   Retry and uncheck Remember. Both sync options should clear. On a separate
   clean setup check the masked ID, edition and defaults, then disable both
   sync options before agreeing. Interrupt the download. Expect no enrollment.
5. With achievements off, use Check Steam on disposable saves with a compatible
   existing serial. Change local progress offline. Compare, Keep local, then
   review a replacement and press B. Expect both copies unchanged.
6. Suspend in a cleared room. In Recovery select an earlier local or Steam
   copy. Expect Cancel first. Confirm once, check the reloaded edition and
   counters, then use Game backups → Before import to undo. Verify Continue
   still resumes the original room and inventory. Check the other edition
   separately. Repeat offline with the account remembered.
7. With achievements still off, enable both ways and return to title with
   newer disposable local progress. Expect a waiting result under Last check.
   Never select Sync now. Test offline restart, expired login and switching
   accounts. Each account should see only its own recovery history.

**Stop** if any write is offered as complete without Sync now, account or
edition differs, Cancel changes progress, or undo or the suspension disappears.

### Stage 3 — Separate live-write approval required

8. Only after explicit approval, back up disposable PC and Thor copies. With
   the PC game closed, verify Sync now, exact PC readback and a second
   matching check. Repeat in reverse. Test a dropped reply, then compare
   before retrying. Reserve concurrent edits for an isolated destructive test.
9. With a disposable achievement account and private storage, enable only
   achievements. Earn one stock unlock offline. Restart and sign out offline.
   Reconnect with the same account and re-enable. Check Steam independently
   for one award, unchanged unrelated stats and no duplicate. Test an import,
   a modded resume and a different account separately. Expect no new awards.

**Stop** on uncertain readback, missing unrelated progress, wrong identity,
unexpected awards or an unexpected remote change. Disconnect and preserve
both devices before any retry.

## 0.2.0 prerelease checklist

Use disposable progress and turn off automatic Cloud and achievement uploads. Record the build, edition, storage location, enabled mods and any failed step. Stop on unexpected save changes and keep the recovery copies.

### Offline upgrade matrix

Use two independent disposable installations. Repeat per installed edition. Keep the primary installation offline and separate. Stop on signing errors, missing progress, a changed account or a missing Continue.

| Starting build | Prepare before installing the candidate over it | Verify offline after a cold start |
| --- | --- | --- |
| v0.1.0 | Use Suspend Run in a cleared room. Export a recovery copy and record remaps, map settings, unlocks and sync choices. | No enrollment. Check edition, backups, undo, controls and Steam preferences. Continue once and compare floor, room, character, pickups and items. |
| test.33 | Use Save & Exit. Record history count and settings. Include a copy with downloads only and a separate fixture with pending awards. | No enrollment or new upload permission. Check history, Continue, backups, pending queue and account. Finish the disposable run and check history increments once. |

For both, relaunch after Continue and verify the slot was consumed. Check a different edition and return. Verify the untouched edition retains its own save and suspension. Keep Steam offline throughout.

### Normal startup and displays

- [ ] Cold start with one edition and then several. Expect the intro and title without a chooser. With multiple editions use More Options → Switch Edition, then verify the choice survives a cold start.
- [ ] Choose More Options → Run History by touch, D-pad and left stick. Verify row three goes straight to history and B returns through the intro to the same edition. Check every other row and its return focus.
- [ ] Check More Options, save details, Display and Map, Cocoon, achievements and setup dialogs for clipped handwriting, legible counts and arrow focus. Test long filenames and non-Latin account names.
- [ ] With empty and populated logs, verify neither screen offers Mods, Save Editor, Practice, setup, clearing, retention or file actions. Cycle shoulders, switch focus with X, check filters, reset, search, statistics and Back. Confirm viewing leaves the file unchanged.
- [ ] Detach and reconnect the lower display in Run History and during a run. Verify single-screen access, return to split mode, title controls and wake from sleep.
- [ ] Compare the same room with split HUD and upper HUD. Record FPS, p95/p99 frame times and visible stalls. Repeat after wake.

### Run History and recovery

- [ ] Test a win, death, quit, failed suspension and Save & Exit followed by a cold Continue. Verify no entry on suspension and one on completion. Reopen with both editions and confirm prior records remain.
- [ ] **Interrupted edit recovery from older builds** — on disposable private and shared storage, verify a combined save survives relaunch. With a partially committed test fixture, check that the main save and both characters revert together before Cloud preview. Keep all files if recovery stops.
- [ ] **More Options → Save Management → Character recovery** — export both characters. Change a flag, review a backup, cancel, then restore the matching copy. Verify wrong-edition rejection, an unchanged main save, no Bumba in Original and Back reopening the original edition.

### Normal gameplay

- [ ] Check left/right wrap on Secrets, button icons, remaps, pause and held fire through doors, floor changes and boss intros. Check released charges and touch shooting.
- [ ] While paging through Run History, sleep and wake the device, then reconnect the lower display. A tap started before disconnect must never select an item after wake.
- [ ] Finish setup, controls, suspension and launcher checks below before testing live Steam.

### Legacy compatibility only

Use preconfigured disposable fixtures, never the primary installation. Keep Steam offline. These are upgrade tests. DS+ has no mod browser.

- [ ] Start a new game with old HUD mods, Flash Seed, GenesisConsole, Continuum, Basementory and LAQ selected. Expect split HUD, original music, no console or seed shortcuts and one history entry. Check that a stock unlock creates a local candidate. Compare original settings, character files and LAQ files before and after.
- [ ] Continue The Gone and Bumba separately. Check items, character, timer and no duplicate starting items. For Daily and Challenge Lab fixtures, verify original date, practice exclusion and no stock progress changes. Check Save & Exit and a second Continue.
- [ ] Disable a required engine in a fixture with a valid primary and older backup. Continue must fail without consuming either. Restore the fixture selection and retry.
- [ ] Return to title after a modded Continue. Start a regular game and check for leftover timers, seeded floors, challenge rules or save locks. No new Steam candidates until a full restart. Restart and verify a new stock unlock is eligible again.

## Setup and Options

Setup picker selections (screen IDs): Warning 01, 03–05 and 07–10;
Curled up 02; QR only 06; Drawing 11–14 and 23; Dazed 15–20 and 22;
Light 21. Check both account paths, manual Cloud and retry dialogs.
Verify uninterrupted 230 ms frames across matching screens, QR readability,
pause and reduced motion, and portrait dialog icons. Source-only builds
without ds_setup_loops.png retain legacy illustrations.

The selected OLED #3 direction puts white art left, handwriting right and
hints below. Use More Options for Settings. More Options uses #21 Gamekid, Saves
#6 floppy disk and Display and Map #10 compass. Alternate original chevrons
every 240 ms with fixed tips. Apply to setup and dialogs.

## Controls and display

Saved bindings win. Default up/down/left/right to X/B/Y/A, bomb to L1, item
to L2, card to R1 and pause to Start. Verify touch, stick, D-pad, A/B,
submenus and Back restoring top-screen control. Disconnect restores the HUD.
Check normal and skipped intros. Fly gives way to welcome art only at title.

Test 1+1 FREE, long pickups and stacked boss bars at 6% inset and up to
80% width. Check hearts, golden keys, charges, ARROWS, SPACE, trinkets and
the one Flash pocket across editions.

## Saves and runs

Only confirm Cloud pulls on disposable progress during testing. Exports and Cloud exclude suspensions.

In combat verify Start pauses and suspension is blocked. Suspend in a
cleared room, close and reopen. Start retains the slot. Continue restores
character, inventory and room near the door. Test backup fallback and
failed restores with synthetic fixtures. Closing alone creates no checkpoint.

Continuum uses `src/patches/zz-suspend.patch` and `src/rt/ds_suspend.h`. Each edition
has one slot. Writes use temporary files, checksums and a backup. Cleanup
waits for playable floor and room agreement. Chosen seeds are excluded.

## Cocoon and Steam

Follow the [export instructions](../src/android/app/src/main/assets/cocoon/README.txt)
for Steam 113200. On Thor, select the files inside the ZIP to extract them.
Add the scanned game to Home, scrape it, then choose the supplied artwork
or a connected source. Check the selection after relaunching Cocoon.

Approved private art uses #33 OLED
launcher/icon, G7468 OLED hero, DS+ white at 100%. Reference routing is
CocoonFE 2691e5e on Windows. Check Thor resume, hero overlay and Rebirth isolation.

Use the staged Steam checklist above. Manual achievement review is available
from the Local achievements shortcut. Never confirm a permanent send without
separate approval.

App 113200 uses 52 / 84 / 99 IDs. The Windows helper forwards arguments
unchanged. Preserve original chapter 11 IDs even when titles disagree.
The schema uses numeric child keys and skips stat 3 bit 20. Never infer
unreported stat values or map by title.
