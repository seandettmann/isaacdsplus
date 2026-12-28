## 0.2.0-dev

### Before upgrading

Export your main save and keep the suggested filename. Turn off save and achievement sync before testing with disposable progress. Install over 0.1.0 to keep private storage. If Android reports a signing conflict, stop before uninstalling.

### New in this build

- On a new private Steam setup, choose your edition, then review save and achievement sync. Both start checked. Clear either one before continuing. Existing preferences stay in place.
- **More Options → Save Management → Steam Cloud → Recovery** lets you review earlier local and Steam copies before restoring one on your device.

- Save uploads now wait for **Sync now**. Close Isaac on other devices first. Automatic downloads and achievement sync still follow your choices.
- DS+ asks before replacing progress when a suspended run or its backup is present.
- If a restore is interrupted, DS+ checks which save was installed before updating your undo copy.
- Steam sync keeps up to four earlier copies of each side for recovery and checks again for changes before committing an upload. Imports and undo require a fresh comparison.
- Pending Steam achievements survive a local rollback. Turning sync off or signing out pauses the queue. Sign back into the same account and enable achievements to resume. Automatic awards require private game storage.

- **More Options → Switch Edition** now works with just one edition installed. Download another edition from Steam or reinstall the current one. Each edition keeps its own saves and suspended run.

- On the title screen, press Down from **Options** with the D-pad or left stick to reach **More Options**. Press A to open it, B to return to the note and Up to go back to **Options**.
- On the Welcome screen, **More Options** fades the photo into a handwritten menu. Tap **Back** or press B to bring the same photo back.
- **Save & Exit** now sits below **Exit to Main Menu** on the pause sheet. When a run is saved, **Continue** appears below **Start** and gets controller focus first.
- Pickup titles stay centered on the ink strip as it moves, with more room at the ends for long names.
- **More Options → Run History** opens your local results and statistics directly. Search and filter past runs without changing them. DS+ records runs automatically, including runs finished after Continue.
- Run History and Save & Exit work without enabling mods and do not block Steam achievements on their own.
- The mod browser, custom challenge tools, practice console and save editor are no longer available from DS+. Character backups remain under **Save Management → Character recovery**.
- Controller settings show button icons. Existing bindings take priority over conflicting shortcuts. Held fire and touch input have separate transition fixes. The lower display retries after wake.

### Save protection and compatibility

- Daily countdowns follow local midnight through daylight-saving changes. Earlier dates and repeat attempts count as practice. Continue preserves the suspended attempt's date.
- Seed and Daily shortcuts defer to controller rebinding. Only one shortcut queues per input batch.
- Continue keeps a readable suspension when its mod is disabled. Steam conversion rejects mod-only collection flags.

- Run history keeps tracking after a failed suspension and identifies Bumba and The Gone correctly.
- Smaller Android garbage collection batches reduce peak memory in host simulations. Display reconnection discards stale taps and resets retries for a newly added panel.
- DS+ recovers interrupted multi-file edits on launch. Partial edits roll back together. Completed edits stay in place. Interrupted staging files no longer block a normal retry. Legacy migration preserves the original on a failed read or write.
- Back up The Gone and Bumba separately. Steam and main-save recovery files exclude character files and suspensions.
- Resume Daily Runs with Flash Seed enabled and custom challenges with Challenge Lab enabled. A modded resume stops new Steam achievement candidates until restart.
- WideSaac, StatOn, BaseTime, PillLog and Itemnomicon temporarily move the HUD to the upper screen.

### Known limitations

- If recovery finds conflicting changes, DS+ stops before loading saves. Preserve the whole saves folder. Recovery requires storage that supports directory sync.
- LAQ checks file structure during import. Playback depends on decoding and matching the recording. Unmatched music uses the game's audio.
- Device upgrade, display reconnection, soundtrack playback and live Steam transfers still require [Thor testing](docs/thor.md).

## 0.1.0

Install over your existing DS+ app to keep local progress. Export a recovery copy in **Save Management** before importing or syncing saves.

- **Steam achievements** — Review newly earned achievements and send them to Steam. For automatic uploads, use **Steam Cloud → Sync settings → Achievements** with a remembered account. This is off by default and excludes existing progress. Steam unlocks are permanent.
- **Two-way Steam Cloud** — Opt in separately for save transfers. Back up both saves and close Isaac on PC first. Use **Sync now** before switching devices. Suspended runs stay local.
- **Dual screens** — Setup has animated artwork. The lower screen shows a fly during the intro and a welcome screen at the title. Pickup banners fit their text, and the lower HUD groups pickups, trinkets and pocket items.
- **Controls** — Hold a fire button through doorways to keep shooting. Options has revised controller navigation. Start still pauses the game.
- **Cocoon** — The launcher integration targets the original 2011 Isaac and supports resuming DS+.

Live Steam uploads, achievement unlocks and Cocoon behavior on Thor still need device testing. Leave uploads off if you prefer to keep progress local.

## 0.0.16

- Clear a room, pause and choose **Suspend Run**. Use **Continue** on the main menu to return to the room. **Start** keeps the suspended run. Each edition has one local slot. Chosen-seed runs and mid-combat suspension are unsupported.
- Wait for the main menu before closing DS+. Suspension is manual and separate from Steam Cloud and progression backups. Cold restart and controller navigation still need Thor testing.
- Install over test.25 to keep app data. Export a DS+ recovery copy before testing imports.
- On Thor, open the lower title-screen gear and choose Save Management. Check Steam Cloud, import, export and browse backups without closing the game. Only Replace and reload restarts the game. Review the edition and progress first.
- Steam Cloud downloads are read-only. Opt in to remember your login and check automatically. Last check shows diagnostics if discovery or download fails. Live Cloud compatibility still needs testing.
- The lower photo stack appears during the intro and stays through the title screen. Boss bars, pickup banners and the pause menu no longer control the upper room crop.
- Controller defaults use L1 for bombs, L2 for the active item, R1 for cards or pills, and Start for pause. Shoot with the right stick or X/B/Y/A for up/down/left/right. Custom layouts are preserved. Choose Reset to Defaults in controller settings to adopt the new layout.

### Earlier test builds

- Steam setup now offers the Windows editions available to your account before downloading game files. Existing installations still launch offline.
- On the Thor, the built-in controller swaps A/B and X/Y. Start and Android Back still pause the game. The upper-right touch pause icon and its tap target are gone.
- Steam sign-in on Android initializes the security provider before connecting. The QR sign-in, download and Wrath of the Lamb launch worked on Thor in test.21.
- Upgrading from test.18 or newer keeps the same Android signing identity. Back up and verify saves outside the app before reinstalling any earlier build.

- The first-run menu now uses the monochrome Mom drawing and handwritten options. Tap the title to pause the moving outlines.
