# The Binding of Isaac · DS+

DS+ is an independent Android project exploring dual-screen play on the AYN Thor. It focuses on the original Flash game, Wrath of the Lamb and Eternal Edition.

**Current status** — Experimental. The signed ARM64 build has passed packaging checks. Live Steam login, automatic installation, gameplay and sustained 60 FPS still need testing on the Thor.

| Display | Intended layout |
| --- | --- |
| Upper | Gameplay and contextual boss health bars |
| Lower | The original HUD at the top, with a minimap that adapts to the remaining space |

## Install the ARM64 test build

[DS+ 0.0.15 test 2 · Release notes and download](https://github.com/seandettmann/isaacdsplus/releases/tag/v0.0.15-test.2)

DS+ requires Android 7.0 or later, OpenGL ES 3.0 and a separately purchased copy of the [original 2011 game](https://store.steampowered.com/app/113200/). Expansion content requires [Wrath of the Lamb](https://store.steampowered.com/app/113204/). Rebirth is a separate game.

1. In [Obtainium](https://github.com/ImranR98/Obtainium), select **Add app**, paste `https://github.com/seandettmann/isaacdsplus` and enable **Include prereleases**. You can also install the APK directly from [GitHub Releases](https://github.com/seandettmann/isaacdsplus/releases).
2. Open DS+. If it finds a compatible game, it starts offline. Otherwise, choose **Sign in with Steam**. On a separate phone, open Steam Guard in Steam Mobile, scan the QR code and review the request. Approve only a sign-in you started for **Isaac DS+ on Android**.
3. DS+ checks ownership, downloads and verifies `Isaac.exe` and starts the game. After setup you can play offline.

Steam setup uses the unofficial JavaSteam client and requires Internet access. DS+ keeps session tokens in memory during setup. It never asks for your Steam password. Steam Cloud save import and achievement sync are disabled. Keep QR codes, game files, saves, account details and raw logs out of public issues.

### Upgrades and saves

**Update 0.0.14-test.1 in place.** Back up any existing saves first. Earlier disposable builds have a different certificate. If Android reports a signature conflict, stop and protect your saves before changing the installation.

- A new Steam installation keeps game data and saves in private app storage. Uninstalling DS+ or clearing storage deletes private data. To export a save, long-press the app icon and choose **Local achievements → Save management**.
- If you already use shared storage and DS+ cannot see it, choose **Use existing IsaacFlash folder** before signing in. Only shared storage requires a storage grant, including **All files access** on Android 11 or later. An accessible shared `IsaacFlash` folder keeps its save and settings locations. Custom paths in `IsaacFlash/datadir.txt` and external `IsaacFlash` folders still take precedence over `/storage/emulated/0/IsaacFlash/`.

### Split the HUD across both screens

A fresh install keeps the upper HUD visible and previews it on the lower display. To enable the experimental split with a physical controller, long-press the app icon and choose **Local achievements → Display settings → Split HUD (controller only) → Save for next launch**. Restart DS+ with mods disabled and a single eligible secondary display. Gameplay touch controls are disabled in split mode. Select **Mirror HUD** to restore the preview.

### Build and updates

The package ID is `io.github.isaacrecomp.thorpreview`. Test releases use a dedicated DS+ signing certificate. Its SHA-256 fingerprint is

```
f284482db51b5943bb17edd924521957434cc56ceaac23d876721137b913ffe5
```

DS+ builds on [IsaacRecomp v1.8.0](https://github.com/whylurking/IsaacRecomp/tree/40fa1534bf1f83e9546dbabfc5245782c8056db8) by whylurking. The APK includes compiled game logic and achievement identifiers. The original executable, music and in-game graphics come from your own copy. Engine and third-party notices are under `assets/licenses/` in the APK. This repository hosts documentation and releases only.

## Rights and takedowns

DS+ is an unofficial fan project. It is unaffiliated with and has no endorsement from the game's creators, publishers, Valve or AYN. The Binding of Isaac and its associated content and marks belong to their respective rights holders.

**We will acknowledge and review takedown requests promptly, act on substantiated concerns by correcting, restricting or removing affected material, and respond with the outcome.** This notice does not grant anyone permission to redistribute protected material.

[Report a rights concern](https://github.com/seandettmann/isaacdsplus/issues/new?template=rights.yml) · [Read the takedown process](TAKEDOWN.md)

GitHub issues are public. Please keep personal details, confidential documents and game files out of reports.
