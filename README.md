# The Binding of Isaac · DS+

Play the original 2011 **The Binding of Isaac** on the AYN Thor. DS+ keeps the action on the upper display and puts health, pickups, items and a larger map within a glance on the lower one. It supports the base game, Wrath of the Lamb and Eternal Edition.

[Browse APKs](https://github.com/seandettmann/isaacdsplus/releases) · [What changed](CHANGELOG.md) · [Back up before upgrading](#upgrades-and-saves) · [Cocoon setup](#launch-from-cocoon)

## Choose a build

| Channel | Build documented here | Who it's for |
| --- | --- | --- |
| Stable | [v0.1.0](https://github.com/seandettmann/isaacdsplus/releases/tag/v0.1.0) | Start here for regular play. |
| Prerelease | [v0.2.0-test.34](https://github.com/seandettmann/isaacdsplus/releases/tag/v0.2.0-test.34) | Test direct launch, the larger HUD, Run History, edition switching and Steam recovery. |

This guide covers **test.34**. Stable menus and sync defaults differ. Test.34 passed automated build and signing checks. Device upgrades and live Steam transfers still need verification. Use disposable progress for sync testing.

> **Before upgrading** export your main save and any character files separately. Finish any irreplaceable suspended run first. Never uninstall or clear app storage to resolve a signing conflict.

## Install the ARM64 build

[Browse DS+ releases](https://github.com/seandettmann/isaacdsplus/releases)

DS+ requires Android 7.0 or later, OpenGL ES 3.0 and a separately purchased copy of the [original 2011 game](https://store.steampowered.com/app/113200/). Expansion content requires [Wrath of the Lamb](https://store.steampowered.com/app/113204/). Rebirth is a separate game.

1. In [Obtainium](https://github.com/ImranR98/Obtainium), select **Add app**, paste `https://github.com/seandettmann/isaacdsplus`. Enable **Include prereleases** only for test builds. You can also install the APK directly from [GitHub Releases](https://github.com/seandettmann/isaacdsplus/releases).
2. Open DS+. If it finds a compatible game, it opens directly. A remembered account may check Steam first. Otherwise, choose **Sign in with Steam**. On a separate phone, open Steam Guard in Steam Mobile, scan the QR code and review the request. Approve only a sign-in you started for **Isaac DS+ on Android**.
3. Choose an edition. On test.34, first-time private Steam setup shows the account ID ending and edition. **Remember me here**, **Sync saves both ways** and **Sync new achievements** start checked. Clear any option before choosing **Agree and continue**. Clearing Remember Me turns off both automatic features. Steam achievements are permanent.
4. DS+ downloads and verifies `Isaac.exe` before saving your choices. You can play offline. Upgrades, local-only installs and edition switches skip automatic enrollment.

Steam setup uses the unofficial JavaSteam client. Approve the QR code with Steam Guard. DS+ never asks for your password. Remembering the account is optional. DS+ protects saved session credentials with Android Keystore.

## Play on Thor

Tap **More Options** on the lower Welcome screen. Choose **Switch Edition** to change games or reinstall an edition. Each edition keeps its own progress and suspended run.

| Action | Controls |
| --- | --- |
| Move from the upper menu to the lower screen | Highlight **Options**, then press Down with the D-pad or left stick. |
| Open or leave the panel | A opens it. B returns to the note. Up returns to the upper menu. |
| Pause | Press Start with the default bindings. |
| Save a run | Clear the room, pause and select **Save & Exit**. |

**Reported on test.34** — Down can fail to reach **More Options**. Tap the lower note if that happens. **Continue** can overlap other title text, and some menu actions lead to unexpected screens. These reports still need independent verification.

### Run History

Choose **More Options → Run History** to browse local runs, search by item or character, filter by edition or result, and view statistics. Use **X** to switch screens and **B** to go back. Opening history restarts the game. Closing it takes you through the intro to the same edition.

DS+ records wins, deaths and quits automatically. **Save & Exit** leaves a run unfinished. After **Continue**, the final result counts once. History stays on this device, separate from Steam Cloud. You can read existing records but cannot edit or clear them in the viewer.

Run History and Continue alone do not block Steam achievements. New games ignore old mod selections. DS+ keeps your settings and files, including any LAQ tracks. The Android menu has no mod browser or soundtrack importer. The game uses its original music.

**Continuing an older modded run** can temporarily activate the character, timer, seed or challenge features it needs. If a required feature is missing or disabled, DS+ keeps the suspension. After a modded Continue, fully restart DS+ before playing for new Steam achievements.

**Save Management** still handles progress, backups and Cloud sync. Under **Character recovery → Open recovery**, choose the edition to export or restore The Gone or Bumba (expansions only). Keep the suggested filename. Character backups are separate from your main recovery copy and Steam exports.

If an older build closed during a save edit, reopen DS+ on the same storage for automatic recovery. If recovery stops, preserve the entire saves folder including hidden files and check storage access and free space.

### Suspend a run

Clear the room, pause and choose **Save & Exit** below **Exit to Main Menu**. Wait for the main menu before closing DS+. Choose **Continue** below **Start** to return to the saved room. Use the left stick, D-pad or touch. Each edition has one local slot. Starting another run leaves the slot occupied until you resume the saved run. Chosen seeds are excluded. Suspension is separate from Steam Cloud and save exports.

## Upgrades and saves

**Upgrading from v0.1.0 or test.33** — Install over the existing app. Export your main save and any separate character files first. A recovery export excludes suspended runs. Finish an irreplaceable run before upgrading. Older releases such as test.7 require a separate save backup before reinstalling. Back up any existing saves first. Earlier disposable builds have a different certificate. If Android reports a signature conflict, stop and protect your saves before changing the installation.

- A new Steam installation keeps game data and saves in private app storage. Uninstalling DS+ or clearing storage deletes private data. On Thor choose **More Options → Save Management → Export save** and keep the suggested filename. Recovery copies preserve local data. IsaacRecomp, Flash and Steam exports are for transfer. Follow the displayed filename instructions on the destination device.
- If you already use shared storage and DS+ cannot see it, choose **Use local files** before signing in. Only shared storage requires a storage grant, including **All files access** on Android 11 or later. An accessible shared `IsaacFlash` folder keeps its save and settings locations. Custom paths in `IsaacFlash/datadir.txt` and external `IsaacFlash` folders still take precedence over `/storage/emulated/0/IsaacFlash/`.

## Steam Cloud

On Thor, open **More Options → Save Management** at the title screen. Check the displayed edition and export a recovery copy. Choose **Steam Cloud** to sign in, check now, change automatic downloads or sign out. Back from the regular save menu returns without restarting. **Replace and reload** rechecks the files and reopens the edition. **Character recovery → Open recovery** also closes the game until you go back. The launcher shortcut **Local achievements → Save management** also works.

### Downloads and recovery

Automatic downloads use the installation session and check again on later launches of a Steam-installed game. Launch checks allow up to seven seconds before continuing offline. A compatible save can fill an empty slot or update an unchanged previous import. If a suspended run is present, a different incoming save requires review. If both copies changed, choose **Keep local** or **Review Steam save**. Replacements keep an undo copy.

Open **Steam Cloud → Recovery** to review up to four local and four Steam snapshots for the current account, storage and edition. Select **Local copies** or **Steam copies**, review the change, then cancel or choose **Restore local copy**. This changes only the local save. To undo a replacement, choose **Recovery → Game backups → Before import**. Keep the account remembered to access its copies offline. You can also use **Import save** for a downloaded serial.txt.

### Send progress to Steam

Experimental two-way sync transfers only progress represented in `serial.txt`. Export a recovery copy and close Isaac on the other device. Start with matching saves or a previous Steam import. With a remembered account, open **Steam Cloud → Sync settings → Sync saves** and choose **Enable both ways**. Only one edition and storage location can upload at a time. Existing download settings never enable uploads on their own.

**Only Sync now sends a save on test.34.** With two-way sync enabled, title visits and leaving the app check for changes. Close Isaac on every other device and wait for Steam to finish syncing. Choose **Sync settings → Sync saves → Sync now** and wait for a verified result before switching devices. If the result is uncertain, use **Check Steam** to compare both copies before trying again.

A missing or incompatible remote file, divergent changes, lost unlocks or lower counters block uploads. Use **Check Steam** to review differences. Keeping local does not overwrite Steam. Avoid simultaneous play because Steam changes during a transfer may still race.

Cloud save sync excludes suspended rooms and achievements. Steam conversion rejects populated mod-only collection slots 230–235. A modded run can still affect standard save counters. Review them before sending a save.

## Steam achievements

**Automatic achievements on Thor** require private storage. Close the PC game. At the title screen, open **More Options → Save Management → Steam Cloud → Achievements** with a remembered account. Choose **Enable auto sync** for the displayed edition. This is independent of Steam Cloud save transfers. It excludes existing progress and permanently unlocks eligible new achievements on Steam. Signing out stops automatic transfers. Pending achievements wait for the same account and renewed consent.

DS+ checks at the title screen and when the app pauses. Android may interrupt background work. Use **Check again** on the same page for status or **Turn off** to stop. After an interrupted attempt DS+ checks Steam before sending again. If a Steam stat block is absent, the unlock stays pending until Steam reports it.

**Manual review** is available from the launcher’s **Local achievements** shortcut. Select the edition and use **Check Steam** before playing to establish a baseline. After earning and saving an unlock in stock gameplay, check again with the same account. Close the PC game and choose **Send earned achievements to Steam**. Review the account and awards before confirming. Unlocks are permanent.

Only new, locally observed unlocks with matching Steam data qualify. Importing progress alone cannot earn Steam achievements. A pending unlock waits if its local evidence is missing. If confirmation fails, check Steam again before retrying. Missing stats or a changed schema can prevent sending. Live Steam writes still need device testing.

## Split the HUD across both screens

Thor defaults to controller-only split during gameplay unless you saved a display choice. The regular HUD stays off the upper screen from the first game frame, even during the title fade or a stalled lower draw. Disconnecting the lower display restores the standard layout. Contextual boss health stays on top. To enable split manually, choose **More Options → Display and Map → Split HUD (controller only) → Save for next launch**. Restart DS+ with a single eligible secondary display. Gameplay touch controls are disabled in split mode. Select **Mirror HUD** to restore the preview.

## Launch from Cocoon

Choose **More Options → Cocoon Integration** to export the ZIP and save it in Downloads. On Thor, open the ZIP and long-press a file **inside** it to select all and extract. Follow the [per-game setup guide](android/app/src/main/assets/cocoon/README.txt) to route Steam game 113200 to DS+. Add the scanned game to Home and scrape it before choosing artwork. Keep your default Steam player for other games.

## Build and updates

The package ID is `io.github.isaacrecomp.thorpreview`. Test releases use a dedicated DS+ signing certificate. Its SHA-256 fingerprint is

```
4d60669c4cc16ea15c72d4e10a8e1e48a0941577f7d9485eaaf195eb8fecbc25
```

DS+ builds on [IsaacRecomp v1.9.0](https://github.com/whylurking/IsaacRecomp/tree/fb611815bed706a7d11072a5e524e70cb90c482f) by whylurking. The APK includes compiled game logic and achievement identifiers. The original executable, music and in-game graphics come from your own copy. Engine and third-party notices are under `assets/licenses/` in the APK. The [development branch](https://github.com/seandettmann/isaacdsplus/tree/develop) contains DS+ sources and patches. See [current project state](PROJECT_STATE.md) and the [Thor playtest reference](docs/thor.md).

## Rights and takedowns

DS+ is an unofficial fan project. It is unaffiliated with and has no endorsement from the game's creators, publishers, Valve or AYN. The Binding of Isaac and its associated content and marks belong to their respective rights holders.

**We will acknowledge and review takedown requests promptly, act on substantiated concerns by correcting, restricting or removing affected material, and respond with the outcome.** This notice does not grant anyone permission to redistribute protected material.

[Report a rights concern](https://github.com/seandettmann/isaacdsplus/issues/new?template=rights.yml) · [Read the takedown process](TAKEDOWN.md)

GitHub issues are public. Keep QR codes, account details, personal information, confidential documents, game files, saves and raw logs out of reports.

## Development checks

Start with [project state](PROJECT_STATE.md) and the [engineering map](docs/engineering.md). See [design decisions](docs/design.md), [Steam safety](docs/steam-sync.md) or [working across assistants](docs/collaboration.md) as needed.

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
