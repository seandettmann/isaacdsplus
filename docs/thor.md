# Thor design and playtest reference

Read only the section needed for the current feature. Track results in PROJECT_STATE.md.

## 0.2.0 prerelease checklist

Use disposable progress and turn off automatic Cloud and achievement uploads. Record the build, edition, storage location, enabled mods and any failed step. Stop on unexpected save changes and keep the recovery copies.

### Upgrade and displays

- [ ] On a disposable 0.1.0 installation, suspend in a cleared room before upgrading. Compare edition, floor, room, character, pickups and items after Continue. Close and reopen to confirm successful consumption.
- [ ] Export progress on 0.1.0. Install over it without uninstalling. Launch offline and check each installed edition, backups, undo, suspended rooms, controller remaps, display settings and map preferences.
- [ ] Cold start with one edition and then several. Expect the intro and title without a chooser. With multiple editions use Options → Switch Edition, then verify the choice survives a cold start.
- [ ] From More Options open Mods & Extras. Select a tool, close it and check that the same edition loads with any approved changes. Repeat with no changes. Verify no title shortcut during a run.
- [ ] Check Options, save details, Display & Map, Cocoon, achievements and setup dialogs for clipped handwriting, legible counts and arrow focus. Test long filenames and non-Latin account names.
- [ ] Verify Mods & Extras is available with one edition. Visit all five tools with the D-pad and touch. Check the chevron, shoulder paging, X focus and B back. Confirm dialogs block lower input and the upper screen receives each press once.
- [ ] Detach and reconnect the lower display in a tool and during a run. Verify single-screen access, return to split mode, title controls and wake from sleep.
- [ ] Compare the same room with split HUD, upper HUD and several mods enabled. Record FPS, p95/p99 frame times and visible stalls. Repeat after wake.

### Mods & Extras and recovery

- [ ] **Mods** — apply a preset, adjust StatOn opacity, cancel replacing the custom draft, save and reopen. Verify toggles, ranges, choices and paging.
- [ ] **Challenge Lab** — create a slot, change goal, character, treasure and hard mode. Edit name, items and rules on top. Cancel leaving and check the draft. Test forced Bumba and The Gone activation, then verify the mods turn off when the challenge ends.
- [ ] **Basementory** — check empty history, filters, reset, search, statistics and file actions. Change retention limits only on disposable history.
- [ ] **GenesisConsole** — visit each category and Settings. Confirm switching categories clears the previous search.
- [ ] **Save Editor** — visit all seven tabs. Change both characters in Wrath, cancel Another save, export Flash and confirm character changes remain pending. Save for IsaacRecomp, reopen and check both characters with their mods disabled.
- [ ] **Save Editor recovery** — on disposable private and shared storage, verify a combined save survives relaunch. With a partially committed test fixture, check that the main save and both characters revert together before Cloud preview. Keep all files if recovery stops.
- [ ] **Title → Save Management → Mod files** — export both characters. Change a flag, review a backup, cancel, then restore the matching copy. Verify wrong-edition rejection, an unchanged main save, no Bumba in Original and Back reopening the original edition.
- [ ] **LAQ** — cancel the picker, select multiple tracks, repeat for duplicates and check counts. Test private and shared storage separately. Enable LAQ, save, relaunch and verify matching and fallback audio.

### Gameplay

- [ ] With disposable unlocked characters, run Bumba and The Gone separately with Basementory, Continuum, StatOn, BaseTime, PillLog and Itemnomicon. Confirm character, items and timer after Continue. A failed save must keep tracking the same run.
- [ ] While paging through Mods, sleep and wake the device, then disconnect and reconnect the lower display. A tap started before disconnect must never select an item after wake. Check the arrow and both page controls.
- [ ] Enable Flash Seed and Basementory. Start a Daily Run by controller and by touch. Check the countdown, Stats, first-attempt streak and practice replay. Suspend and continue in a cleared room. Verify one entry per attempt, Daily Practice on replay, one streak decision and unchanged stock unlocks. A practice win must leave Daily wins unchanged.
- [ ] Disable Flash Seed or Challenge Lab after suspending the corresponding run. Verify the file survives a failed restore. Re-enable and resume. Check character inventory for duplicated starting items.
- [ ] In Rebind Controls capture Back, left stick, X and Y with GenesisConsole, WideSaac and Flash Seed enabled. Check simultaneous buttons and releases. The seed panel and Daily Run must never launch together.
- [ ] Check left/right wrap on Secrets, button icons, remaps, pause and held fire through doors, floor changes and boss intros. Check released charges and touch shooting. Bind Pause to Back and left-stick click against GenesisConsole and Minimap+.
- [ ] Test RainbowVision and verify upper HUD fallback individually with WideSaac, StatOn, BaseTime, PillLog and Itemnomicon. Disable them and check split HUD returns.
- [ ] Finish setup, controls, suspension and launcher checks below before testing live Steam.

## Setup and Options

Setup picker selections (screen IDs): Warning 01, 03–05 and 07–10;
Curled up 02; QR only 06; Drawing 11–14 and 23; Dazed 15–20 and 22;
Light 21. Check both account paths, manual Cloud and retry dialogs.
Verify uninterrupted 230 ms frames across matching screens, QR readability,
pause and reduced motion, and portrait dialog icons. Source-only builds
without ds_setup_loops.png retain legacy illustrations.

The selected OLED #3 direction puts white art left, handwriting right and
hints below. Use Options for Settings. Options uses #21 Gamekid, Saves
#6 floppy disk and Display + Map #10 compass. Alternate original chevrons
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

Keep Cloud pulls opt-in. Exports and Cloud exclude suspensions.

In combat verify Start pauses and suspension is blocked. Suspend in a
cleared room, close and reopen. Start retains the slot. Continue restores
character, inventory and room near the door. Test backup fallback and
failed restores with synthetic fixtures. Closing alone creates no checkpoint.

Continuum uses `patches/zz-suspend.patch` and `rt/ds_suspend.h`. Each edition
has one slot. Writes use temporary files, checksums and a backup. Cleanup
waits for playable floor and room agreement. Chosen seeds are excluded.

## Cocoon and Steam

Follow the [export instructions](../android/app/src/main/assets/cocoon/README.txt)
for Steam 113200. On Thor, select the files inside the ZIP to extract them.
Add the scanned game to Home, scrape it, then choose the supplied artwork
or a connected source. Check the selection after relaunching Cocoon.

Approved private art uses #33 OLED
launcher/icon, G7468 OLED hero, DS+ white at 100%. Reference routing is
CocoonFE 2691e5e on Windows. Check Thor resume, hero overlay and Rebirth isolation.

For Cloud checks, close the PC game and back up disposable saves on both devices. Verify filename discovery, an existing compatible serial.txt, matching baseline, local and remote changes, conflicts, offline retry and both transfer directions. Use Sync now before switching devices. Confirm no mod files or suspensions transfer.

Launcher → Local achievements → Check Steam sets a baseline per account,
storage root and edition. Check again after a stock unlock. Compare the
proposed Steam title and ID before confirming a permanent send. Verify
readback in Steam and ensure a second check offers no duplicate. Test
offline recovery, account changes and imported saves without sending.

App 113200 uses 52 / 84 / 99 IDs. The Windows helper forwards arguments
unchanged. Preserve original chapter 11 IDs even when titles disagree.
The schema uses numeric child keys and skips stat 3 bit 20. Never infer
unreported stat values or map by title.

On Thor, keep the PC game closed. With a remembered account and save sync
off, open Steam Cloud → Sync settings → Achievements. Confirm it defaults
off. Enable it before playing, earn one new unlock offline, then reconnect
and return to title or pause the app. Check now should confirm it once.
Verify the unlock independently in Steam. Try again with save sync enabled.
Check that turning achievements off leaves save sync alone and that signing
out clears achievement consent. Never test with disposable unlocks on an
account where permanent awards are unwanted.
