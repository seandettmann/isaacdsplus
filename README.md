# The Binding of Isaac · DS+

DS+ is an independent Android project exploring dual-screen play on the AYN Thor. It focuses on the original Flash game, Wrath of the Lamb and Eternal Edition.

**Current status** — Experimental. The ARM64 test build has passed packaging checks. Gameplay and sustained 60 FPS on the Thor still need device testing.

| Display | Intended layout |
| --- | --- |
| Upper | Gameplay and contextual boss health bars |
| Lower | The original HUD at the top, with a minimap that adapts to the remaining space |

## Install the ARM64 test build

[DS+ 0.0.14 test 1 · Release notes and download](https://github.com/seandettmann/isaacdsplus/releases/tag/v0.0.14-test.1)

DS+ requires Android 7.0 or later, OpenGL ES 3.0 and a separately purchased copy of the [original Flash game](https://store.steampowered.com/app/113200/). Expansion content requires [Wrath of the Lamb](https://store.steampowered.com/app/113204/). This build targets the AYN Thor. It has not been tested on physical hardware.

**Back up the entire active `IsaacFlash` folder first.** Use a fresh test profile. Earlier disposable builds use a different certificate. If Android reports a signature conflict, stop and protect your saves before changing the installation.

1. In [Obtainium](https://github.com/ImranR98/Obtainium), select **Add app**, paste `https://github.com/seandettmann/isaacdsplus` and enable **Include prereleases**. Alternatively, download the APK from [GitHub Releases](https://github.com/seandettmann/isaacdsplus/releases).
2. Copy your own Steam `Isaac.exe` to `/storage/emulated/0/IsaacFlash/` before starting the app. An existing writable custom location in `IsaacFlash/datadir.txt` or an external `IsaacFlash` folder takes precedence.
3. Launch DS+. Android 11 and later prompt for **All files access**. This is a broad permission used to read the game and maintain settings and saves in shared storage. Return to DS+ after granting it.

### Split the HUD across both screens

A fresh install keeps the upper HUD visible and previews it on the lower display. To enable the experimental split with a physical controller, long-press the app icon and choose **Local achievements → Display settings → Split HUD (controller only) → Save for next launch**. Restart DS+ with mods disabled and a single eligible secondary display. Gameplay touch controls are disabled in split mode. Select **Mirror HUD** to restore the preview.

Steam achievement synchronization is unavailable. Avoid posting game files, saves, account details or raw logs in issues.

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
