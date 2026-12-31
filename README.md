![The Binding of Isaac DS+ — The original Isaac on two screens, for AYN Thor](docs/images/isaac-ds-plus.jpg)

[**Download stable v0.2.0**](https://github.com/seandettmann/isaacdsplus/releases/tag/v0.2.0) · [All builds](https://github.com/seandettmann/isaacdsplus/releases) · [Getting started](#getting-started) · [Changelog](docs/CHANGELOG.md)

You’ll need a Steam copy of [The Binding of Isaac](https://store.steampowered.com/app/113200/). [Wrath of the Lamb](https://store.steampowered.com/app/113204/) is required for the expansion and Eternal Edition. Rebirth is a separate game.

## Your run at a glance

Play the original 2011 game on your AYN Thor. Dodge on the upper screen while the lower one shows your health, pickups, items and map. Boss health and pickup banners stay with the action.

![Lower HUD with five red hearts, one soul heart, pickups and items](docs/images/hud.jpg)

*The handheld and HUD are mockups. The upper screen uses a [Wrath of the Lamb v1.48 title image](https://vidkidz.tistory.com/6014).*

**New in v0.2.0** — Launch directly into Isaac, see more on the larger lower HUD, browse Run History and switch editions without mixing saves.

## Getting started

1. Download the **ARM64 APK** from [Releases](https://github.com/seandettmann/isaacdsplus/releases) and install it on your Thor.
2. Open DS+ and choose **Sign in with Steam**. Scan the QR code with Steam Guard on your phone. Approve only a sign-in you started for **Isaac DS+ on Android**.
3. Choose your edition, review the sync options and let DS+ verify the download. Once installed, you can play offline.

> **Upgrading?** Export your main save and character files separately. Finish any run you can’t afford to lose. Backups exclude suspended runs. Install over the existing app. If Android reports a signing conflict, stop before uninstalling or clearing storage.

> **Steam sync** — On a new private Steam installation, save and achievement sync start checked. Review both before agreeing. Upgrades keep your preferences. Uncheck both for local play. Only **Sync now** uploads saves. Steam unlocks are permanent. Back up your progress before upgrading or testing live sync.

## Player guide

These instructions cover **v0.2.0**.

<details>
<summary><strong>Install with Obtainium, use local files or switch editions</strong></summary>

DS+ requires ARM64 Android 7.0 or later and OpenGL ES 3.0.

- **Obtainium** — In [Obtainium](https://github.com/ImranR98/Obtainium), choose **Add app** and paste `https://github.com/seandettmann/isaacdsplus`. Enable **Include prereleases** only for test builds.
- **Steam** — DS+ uses the unofficial JavaSteam client and never asks for your password. Check the account ID ending and edition before choosing **Agree and continue**. DS+ saves your choices after verifying `Isaac.exe`. Android Keystore protects remembered session credentials.
- **Local files** — If DS+ misses an existing shared installation, choose **Use local files** before signing in. Only shared storage needs a storage grant, including **All files access** on Android 11 or later. DS+ keeps accessible shared saves and settings. External `IsaacFlash` folders and custom paths in `IsaacFlash/datadir.txt` take precedence over `/storage/emulated/0/IsaacFlash/`.
- **Change editions** — Tap **More Options → Switch Edition** on the lower title screen to download or reinstall an edition. Upgrades, local installs and edition switches skip automatic enrollment.

</details>

<details>
<summary><strong>Use the controller and set up the lower screen</strong></summary>

| Action | How |
| --- | --- |
| Open More Options | Tap the lower note in any edition. In Wrath of the Lamb and Eternal Edition, highlight **Options** above, press Down with the D-pad or left stick, then A. |
| Go back | B returns to the note. Up returns to the upper menu. |
| Pause | Press Start with default bindings. |
| Split the HUD | Choose **More Options → Display and Map → Split HUD (controller only) → Save for next launch**, then restart with one secondary display. |

Thor defaults to split mode unless you saved another choice. Split mode disables touch controls during gameplay. Disconnecting the lower display restores the standard HUD. Choose **Mirror HUD** to restore the preview.

**Thor testing still needed** — This version adjusts Continue spacing and Down navigation after reports from test.34. Some menu choices may still open unexpected screens. Tap the lower note if controller navigation stalls.

</details>

<details>
<summary><strong>Save a run, continue later and browse Run History</strong></summary>

Clear the room, pause and choose **Save & Exit** below **Exit to Main Menu**. Wait for the main menu before closing DS+. With a suspended run, **Continue** appears below **Start** in all three editions and gets controller focus first. Choose it to return to the saved room.

Each edition has one local slot. Starting another run leaves that slot occupied until you resume the saved run. Chosen seeds are excluded. Suspended rooms stay on this device.

Open **More Options → Run History** to search by item or character, filter by edition or result and view statistics. Press **X** to switch screens and **B** to return. Opening history restarts the game. Closing it takes you through the intro to the same edition.

History is read-only and local. DS+ records wins, deaths and quits. A suspended run counts once when you finish it. History and Continue alone don’t block Steam achievements.

**Older modded runs** may temporarily need their original character, timer, seed or challenge features. If a required feature is unavailable, DS+ keeps the suspended run. Restart DS+ after a modded Continue before playing for new Steam achievements. New games ignore old mod selections. Custom music files and settings are preserved, but DS+ plays the original music and has no mod browser or soundtrack importer.

</details>

<details>
<summary><strong>Back up, upgrade or recover a save</strong></summary>

1. Open **More Options → Save Management → Export save**. Choose a recovery copy and keep the suggested filename outside app storage. IsaacRecomp, Flash and Steam exports are for transfers.
2. For The Gone or Bumba, use **Character recovery → Open recovery** and choose the expansion edition. Export each character separately. Opening character recovery closes the game until you return.
3. Install over your current build. Back up before upgrading from v0.1.0, test.33 or test.34. New Steam installations use private app storage. Uninstalling or clearing storage deletes that data. Older builds such as test.7 may use a different certificate. Protect all saves before reinstalling.

**Undo a Steam import** under **Steam Cloud → Recovery → Game backups → Before import**. For earlier snapshots, open **Recovery → Local copies** or **Steam copies**. Review the change before selecting **Restore local copy**. This changes only your local save.

Recovery keeps up to four copies per side for the current account, storage location and edition. Keep the account remembered for offline access. Use **Import save** for a downloaded `serial.txt`.

If an older build closed during a save edit, reopen it on the same storage. If recovery stalls, preserve the entire saves folder including hidden files. Check storage access and free space.

</details>

<details>
<summary><strong>Sync saves with Steam and resolve conflicts</strong></summary>

Open **More Options → Save Management → Steam Cloud** or use the launcher’s **Local achievements → Save management** shortcut. Check the account and edition. Back up both saves and close Isaac on other devices. Wait for Steam to finish syncing. Simultaneous changes can still conflict during a transfer.

**Downloads** can fill an empty slot or update an unchanged previous import. Launch checks wait up to seven seconds before continuing offline. If both copies changed or a suspended run needs protection, choose **Keep local** or **Review Steam save**. Keeping local leaves Steam untouched. **Replace and reload** rechecks both files, keeps an undo copy and reopens the edition.

**Uploads** require matching saves or a previous Steam import and a remembered account. Choose **Sync settings → Sync saves → Enable both ways**. Only one edition and storage location can upload at a time. Enabling downloads alone won’t enable uploads.

Returning to the title or leaving the app checks for changes. To send progress, choose **Sync settings → Sync saves → Sync now** and wait for verification before switching devices. If the result is uncertain, use **Check Steam** before retrying.

Missing or incompatible Steam files, conflicting changes, lost unlocks or lower counters block uploads. Only progress represented in `serial.txt` transfers. Suspended runs, Run History and achievements are separate. Populated mod-only collection slots 230–235 prevent conversion. Review standard counters after modded play.

</details>

<details>
<summary><strong>Choose which achievements go to Steam</strong></summary>

Achievement sync is independent of save transfers. Clearing **Remember me here** during setup disables both automatic features. Signing out stops automatic transfers. Pending awards wait for the same account and renewed consent.

**Automatic** — Close the PC game. With private storage and a remembered account, choose **More Options → Save Management → Steam Cloud → Achievements → Enable auto sync** for the displayed edition.

DS+ checks at the title screen and when the app pauses. Android can interrupt background work. Use **Check again** to see status or **Turn off** to stop. DS+ checks Steam before retrying an interrupted submission.

**Manual** — Open the launcher’s **Local achievements** shortcut, select the edition and choose **Check Steam** before playing. Earn and save an unlock in stock gameplay, then check again with the same account. Close the PC game, choose **Send earned achievements to Steam** and review the account and awards before confirming.

Only newly observed local unlocks with matching Steam data qualify. Importing a save doesn’t earn awards. Missing local evidence, unavailable Steam stats or a changed schema can leave awards pending. Check Steam before retrying.

</details>

<details>
<summary><strong>Launch from Cocoon</strong></summary>

1. Choose **More Options → Cocoon Integration** and save the ZIP in Downloads.
2. On Thor, open the ZIP, long-press a file **inside** it, select all and extract.
3. Follow the [per-game setup guide](src/android/app/src/main/assets/cocoon/README.txt) to route Steam game **113200** to DS+. Keep your default Steam player for other games.
4. Add the scanned game to Home and let Cocoon scrape it before choosing artwork.

</details>

## About DS+

DS+ is an unofficial fan project built on [IsaacRecomp v1.9.0](https://github.com/whylurking/IsaacRecomp/tree/fb611815bed706a7d11072a5e524e70cb90c482f) by whylurking. The original executable, music and in-game graphics come from your copy.

[Report a bug](https://github.com/seandettmann/isaacdsplus/issues/new) · [All releases](https://github.com/seandettmann/isaacdsplus/releases) · [Development branch](https://github.com/seandettmann/isaacdsplus/tree/develop)

Issues are public. Leave out personal information, QR codes, account details, confidential documents, game files, saves and raw logs.

<details>
<summary><strong>Package identity, signing and licenses</strong></summary>

The Android package is `io.github.isaacrecomp.thorpreview`. DS+ releases use a dedicated DS+ signing certificate with this SHA-256 fingerprint.

```
4d60669c4cc16ea15c72d4e10a8e1e48a0941577f7d9485eaaf195eb8fecbc25
```

The APK includes compiled game logic and achievement identifiers. See the [IsaacRecomp license](docs/licenses/IsaacRecomp-LICENSE.txt) and [third-party notices](docs/licenses/THIRD-PARTY-LICENSES.txt). Packaged notices are in `assets/licenses/` in the APK.

</details>

<details>
<summary><strong>Rights and takedowns</strong></summary>

DS+ is unaffiliated with and has no endorsement from the game’s creators, publishers, Valve or AYN. The Binding of Isaac and its associated content and marks belong to their respective rights holders.

We will acknowledge and review takedown requests promptly, act on substantiated concerns by correcting, restricting or removing affected material, and respond with the outcome. This notice does not grant anyone permission to redistribute protected material.

[Report a rights concern](https://github.com/seandettmann/isaacdsplus/issues/new?template=rights.yml) · [Read the takedown process](docs/TAKEDOWN.md)

</details>

<a name="development-checks"></a>
<details>
<summary><strong>Development checks and build instructions</strong></summary>


Start with [project state](docs/PROJECT_STATE.md) and the [engineering map](docs/engineering.md). See [design decisions](docs/design.md), [Steam safety](docs/steam-sync.md) or [working across assistants](docs/collaboration.md) as needed.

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
main-only signing workflow. Each release includes a full guide review. Release preparation refreshes version details and checks local links, images and the signing fingerprint.

</details>
