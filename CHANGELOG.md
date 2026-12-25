## 0.2.0-dev

- Controller bindings take priority over conflicting mod shortcuts. Five HUD mods use the upper screen to keep their overlays visible.
- Modded suspensions stay excluded from new Steam achievement candidates. Re-enable Flash Seed for suspended Daily Runs or Challenge Lab for custom challenges before continuing.

- The launch list now includes **Atlas**, even with one game installed. Manage mods, browse runs, build challenges, practice GenesisConsole commands or edit a save.
- In **Atlas → Mods**, enable **Flash Seed** for Daily Runs and streaks, **Basementory** for run history, **RainbowVision** for flash and blink controls, or **LAQ** for your own soundtrack files. Save your choices before launching the game.
- Controller rebinding shows button icons. Existing DS+ bindings remain supported. Both touch shooting through transitions and held face buttons through doorways have dedicated fixes.
- Suspend/Continue preserves run history when enabled. Save recovery protects older backups and rejects malformed spawn coordinates. Atlas stops if a pending save or failed backup prevents replacement.
- The lower display retries attachment after wake. Export progress before testing, especially before editing or syncing saves.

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
