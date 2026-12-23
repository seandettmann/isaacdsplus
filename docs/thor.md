# Thor design and playtest reference

Read only the section needed for the current feature. Track results in PROJECT_STATE.md.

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

Export progression before disposable runs. Upgrade from test.25. Check
settings, bindings, undo, offline launch and edition isolation. Only
**Replace and reload** restarts SDL. Keep Cloud pulls opt-in. Exports
and Cloud exclude suspensions.

In combat verify Start pauses and suspension is blocked. Suspend in a
cleared room, close and reopen. Start retains the slot. Continue restores
character, inventory and room near the door. Test backup fallback and
failed restores with synthetic fixtures. Closing alone creates no checkpoint.

Continuum uses `patches/zz-suspend.patch` and `rt/ds_suspend.h`. Each edition
has one slot. Writes use temporary files, checksums and a backup. Cleanup
waits for playable floor and room agreement. Chosen seeds are excluded.

## Cocoon and Steam

Assign the Steam 113200 export manually. Approved private art uses #33 OLED
launcher/icon, G7468 OLED hero, DS+ white at 100%. Reference routing is
CocoonFE 2691e5e on Windows. Check Thor resume, hero overlay and Rebirth isolation.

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
