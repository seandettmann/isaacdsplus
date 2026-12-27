# The Binding of Isaac · DS+

DS+ is an independent Android project exploring dual-screen play on the AYN Thor. It focuses on the original Flash game, Wrath of the Lamb and Eternal Edition.

**Current status** — Experimental. Steam sign-in, automatic download and Wrath of the Lamb gameplay were confirmed on Thor in test.21.

| Display | Intended layout |
| --- | --- |
| Upper | Gameplay and contextual boss health bars |
| Lower | The original HUD at the top, with a minimap that adapts to the remaining space |

## Install the ARM64 build

[Browse DS+ releases](https://github.com/seandettmann/isaacdsplus/releases)

DS+ requires Android 7.0 or later, OpenGL ES 3.0 and a separately purchased copy of the [original 2011 game](https://store.steampowered.com/app/113200/). Expansion content requires [Wrath of the Lamb](https://store.steampowered.com/app/113204/). Rebirth is a separate game.

1. In [Obtainium](https://github.com/ImranR98/Obtainium), select **Add app**, paste `https://github.com/seandettmann/isaacdsplus`. Enable **Include prereleases** only for test builds. You can also install the APK directly from [GitHub Releases](https://github.com/seandettmann/isaacdsplus/releases).
2. Open DS+. If it finds a compatible game, it starts offline. Otherwise, choose **Sign in with Steam**. On a separate phone, open Steam Guard in Steam Mobile, scan the QR code and review the request. Approve only a sign-in you started for **Isaac DS+ on Android**.
3. DS+ checks ownership, downloads and verifies `Isaac.exe` and starts the game. After setup you can play offline.

Steam setup uses the unofficial JavaSteam client. Approve the QR code with Steam Guard. DS+ never asks for your password. **Remember me on this device** is optional. It encrypts the session credentials using Android Keystore. **Download Steam progress automatically** also enables remembering the account.

### Mods & Extras in the 0.2.0 development build

At the title, choose **More Options → Mods & Extras** on the lower screen. Select **Mods**, **Run History**, **Custom Challenges**, **Practice** or **Save Editor** to open that tool directly. The game restarts to open a tool safely. Closing it loads the same edition through the intro.

Tap a row or use the D-pad or left stick and **A**. In a tool, press **X** to switch screens and **B** to go back. Text entry and tool confirmations stay on top. Save & Exit and Continue work without enabling a mod. DS+ ignores the old Continuum switch.

Open **Mods** and page with the shoulders. Tap a setting or press left/right to adjust it. Use **A Save** to write your mod changes. Advanced options open on the upper screen.

- **Flash Seed** adds Daily Runs at character selection. The first attempt counts toward the streak. Repeats and dates earlier than your last attempt are practice. The countdown follows local midnight. Continue keeps the original run date. Daily Runs do not award regular unlocks.
- **Basementory** records completed runs locally. Browse them in **Run History**. New **Daily Practice** entries stay out of the Daily win total. Daily records and history stay separate from Steam progress.
- **RainbowVision** offers flash and blink controls. **LAQ** uses files you select in **Save Management → Mod files → Import LAQ soundtrack**. Select one or more FLAC, WAV, Ogg Vorbis or MP3 tracks (up to 512 MiB each). DS+ skips existing filenames and copies tracks to `mods/LAQ/` for all editions. Save LAQ as enabled in **Mods** and relaunch. Unmatched tracks use the game audio.
- **Custom Challenges** opens Challenge Lab. **Practice** opens GenesisConsole. **Save Editor** warns that edits can sync to Steam and selects **Back** by default. Export a recovery copy in DS+ and turn off automatic sync before experimenting with edits. Choose **Open Editor** to continue.

On the lower screen, **Mods & Extras → Mods → Presets** applies a preset to the current draft. Confirm replacement of custom settings above. Choose **Save changes** to persist it. Back keeps the draft open for individual adjustments.

If DS+ closes during a multi-file save edit, reopen it on the same storage. DS+ keeps a completed edit or restores the previous files together. If recovery stops, preserve the entire saves folder, including hidden files, and check free space and storage access before retrying.

**Character recovery** is separate from your main recovery copy. At the title, open **Save Management → Mod files → Open mod files**. The game closes while you manage files. Choose the edition, then **The Gone recovery** or **Bumba recovery** (expansions only) to export current progress or review the previous backup. Keep the filename. Choose **Import character recovery** to preview and confirm a restore. Back reopens the original edition. Steam and Flash exports exclude these files. After a Flash export, save pending character edits in **Save Editor** using the IsaacRecomp format.

**Mod compatibility in 0.2.0** — WideSaac, StatOn, BaseTime, PillLog and Itemnomicon use the full upper HUD because their overlays or layout do not fit the lower strip. Your display setting stays saved. Custom bindings take priority over the GenesisConsole Back and Minimap+ left-stick shortcuts.

For Steam achievements, play with mods off. All enabled mods count, including cosmetic ones. Save edits alone cannot earn an achievement. Continuing a modded suspension excludes new Steam achievement candidates for the rest of that app session. Previously queued awards can still sync. Steam Cloud saves have separate controls.

If Continue fails after a mod change, re-enable the original mods and relaunch. Daily Runs require Flash Seed and custom challenges require Challenge Lab. DS+ keeps the suspended run when a required mod is missing.

### Suspend a run

Clear the room, pause and choose **Save & Exit** below **Exit to Main Menu**. Wait for the main menu before closing DS+. Choose **Continue** below **Start** to return to the saved room. Use the left stick, D-pad or touch. Each edition has one local slot. Starting another run leaves the slot occupied until you resume the saved run. Chosen seeds are excluded. Suspension is separate from Steam Cloud and save exports.

### Steam Cloud

On Thor, open **⚙ → Save Management** at the title screen. Check the displayed edition and export a recovery copy. Choose **Steam Cloud** to sign in, check now, change automatic downloads or sign out. Back from the regular save menu returns without restarting. **Replace and reload** rechecks the files and reopens the edition. **Open mod files** also closes the game until you go back. The launcher shortcut **Local achievements → Save management** also works.

Automatic downloads use the installation session and check again on later launches of a Steam-installed game. Launch checks allow up to seven seconds before continuing offline. A compatible save can fill an empty slot or update an unchanged previous import. If both copies changed, choose **Keep local** or **Review Steam save**. Replacements preserve one previous copy. You can also use **Import Save → Choose file** for a downloaded serial.txt.

**Experimental two-way sync on Thor** transfers only progress represented in serial.txt. Export a recovery copy and close Isaac on the other device. Start with matching saves or a previous Steam import. With a remembered account, open **Steam Cloud → Sync settings**, enable downloads, then choose **Enable two-way**. Only one edition and storage location can upload at a time. Existing download settings never enable uploads on their own.

DS+ tries to upload when enabled, on title visits and when the game pauses in the background. Android can interrupt these attempts. Before switching devices, use **Sync settings → Sync now** and wait for confirmation. A missing or incompatible remote file, divergent changes, lost unlocks or lower counters block automatic uploads. Use **Check Steam** to review differences. Keeping local does not overwrite Steam. Avoid simultaneous play because Steam changes during a transfer may still race. Cloud save sync excludes suspended rooms and achievements. Steam conversion rejects populated mod-only collection slots 230–235. Standard counters can still sync from ordinary runs with mods enabled. Keep QR codes, game files, saves, account details and raw logs out of public issues.

### Steam achievements

**Automatic sync on Thor** is off by default. Close the PC game. At the title screen, open **Save Management → Steam Cloud → Sync settings → Achievements** with a remembered account. Choose **Enable auto sync** for the displayed edition. This is independent of Steam Cloud save transfers. It excludes existing progress and permanently unlocks eligible new achievements on Steam. Sign out to clear automatic consent for all editions.

DS+ checks at the title screen and when the app pauses. Android may interrupt background work. Use **Check now** on the same page for status or **Turn off** to stop. After an interrupted attempt DS+ checks Steam before sending again. If a Steam stat block is absent, the unlock stays pending until Steam reports it.

**Manual review** is available from the launcher’s **Local achievements** shortcut. Select the edition and use **Check Steam** before playing to establish a baseline. After earning and saving an unlock in stock gameplay, check again with the same account. Close the PC game and choose **Send earned achievements to Steam**. Review the account and awards before confirming. Unlocks are permanent.

Only new, locally observed unlocks with matching Steam data qualify. Imported progress alone stays review-only. If confirmation fails, check Steam again before retrying. Missing stats or a changed schema can prevent sending. Live Steam writes still need device testing.

### Upgrades and saves

**Test.18 and test.21 share the current signer.** Older releases such as test.7 require a separate save backup before reinstalling. Back up any existing saves first. Earlier disposable builds have a different certificate. If Android reports a signature conflict, stop and protect your saves before changing the installation.

- A new Steam installation keeps game data and saves in private app storage. Uninstalling DS+ or clearing storage deletes private data. Choose **Export active save** and keep the suggested filename. Recovery copies preserve local data. IsaacRecomp, Flash and Steam exports are for transfer. Follow the displayed filename instructions on the destination device.
- If you already use shared storage and DS+ cannot see it, choose **Use local files** before signing in. Only shared storage requires a storage grant, including **All files access** on Android 11 or later. An accessible shared `IsaacFlash` folder keeps its save and settings locations. Custom paths in `IsaacFlash/datadir.txt` and external `IsaacFlash` folders still take precedence over `/storage/emulated/0/IsaacFlash/`.

### Split the HUD across both screens

Thor defaults to controller-only split during gameplay unless you saved a display choice. The regular HUD stays off the upper screen from the first game frame, even during the title fade or a stalled lower draw. Disconnecting the lower display restores the standard layout. Contextual boss health stays on top. To enable split manually, use the title gear and choose **Display & Map → Split HUD (controller only) → Save for next launch**. Restart DS+ with mods disabled and a single eligible secondary display. Gameplay touch controls are disabled in split mode. Select **Mirror HUD** to restore the preview.

### Build and updates

The package ID is `io.github.isaacrecomp.thorpreview`. Test releases use a dedicated DS+ signing certificate. Its SHA-256 fingerprint is

```
4d60669c4cc16ea15c72d4e10a8e1e48a0941577f7d9485eaaf195eb8fecbc25
```

DS+ builds on [IsaacRecomp v1.9.0](https://github.com/whylurking/IsaacRecomp/tree/fb611815bed706a7d11072a5e524e70cb90c482f) by whylurking. The APK includes compiled game logic and achievement identifiers. The original executable, music and in-game graphics come from your own copy. Engine and third-party notices are under `assets/licenses/` in the APK. The [development branch](https://github.com/seandettmann/isaacdsplus/tree/develop) contains DS+ sources and patches. See [current project state](PROJECT_STATE.md) and the [Thor playtest reference](docs/thor.md).

## Rights and takedowns

DS+ is an unofficial fan project. It is unaffiliated with and has no endorsement from the game's creators, publishers, Valve or AYN. The Binding of Isaac and its associated content and marks belong to their respective rights holders.

**We will acknowledge and review takedown requests promptly, act on substantiated concerns by correcting, restricting or removing affected material, and respond with the outcome.** This notice does not grant anyone permission to redistribute protected material.

[Report a rights concern](https://github.com/seandettmann/isaacdsplus/issues/new?template=rights.yml) · [Read the takedown process](TAKEDOWN.md)

GitHub issues are public. Please keep personal details, confidential documents and game files out of reports.

## Development checks

From the `develop` checkout run `python3 tools/dev.py` with one subcommand.

| Command | Use |
| --- | --- |
| `status` | Show the local branch, commit and changed paths. |
| `check --dry-run` | Preview checks for staged, unstaged and untracked changes. |
| `check` | Run the selection. Add `--base REV` to include commits or `--full` for all checks. |
| `preflight` | Inspect the staged public diff and destination. Use `--handoff` for the separate state commit. Always review scope manually. |
| `ci SHA --wait` | Follow the exact develop push with authenticated GitHub CLI. Omit `--wait` for a single query. |

Use Python 3.9+ for local helpers and a C++17 compiler for native policies.
Assembly needs Python with tar extraction filters (3.12+ recommended), Git,
curl and JDK 17 for the host suite. Pass `check --archive PATH` to reuse
a local upstream tarball. The assembler verifies its contents. Unsigned
Android checks also require an Android SDK and Gradle dependencies.
They use disposable placeholder art. No command signs, publishes or pushes.

Code changes retain the full host suite in CI. Develop pushes and pull
requests also verify Android when relevant inputs change. The optional
`[verify-android]` marker forces this step on a develop code push.
Markdown and command-only changes skip CI. Releases use the separate
main-only signing workflow.
