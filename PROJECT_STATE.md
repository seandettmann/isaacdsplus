# Isaac DS+

## Current build

[Stable v0.1.0](https://github.com/seandettmann/isaacdsplus/releases/tag/v0.1.0)
shipped from `3128cc3`, Android code 223. The signed ARM64 APK passed signer,
alignment and public download checks. This development push published no APK.

## Development • 0.2.0-dev

Atlas editor work `a6f5751` adjusts mod options, Challenge Lab rules and run filters,
and opens GenesisConsole categories and Save Editor tabs. X switches focus.
Text, confirmations and progress writes stay above. Host Atlas tests passed
on assembled 1.9.0, including draft cancellation and protected writes.
Local full checks stopped at missing javac.
[Run 25](https://github.com/seandettmann/isaacdsplus/actions/runs/51867498922)
passed workflow helpers, assembly and the full host suite. CI skipped
unsigned Android checks. Android compilation, packaging and Thor testing
remain pending for these editor changes.

## Compatibility decisions

Atlas appears even with one game. Flash Seed and Basementory are opt-in.
Keep native Continuum, protected Atlas writes, controller defaults, display
retries, signing and the private art pin. Custom bindings take priority over
mod shortcuts. Five HUD mods use the upper display. Active or forced mods
exclude new Steam achievement candidates. Resuming a modded run keeps that
exclusion until restart. Daily and custom challenge restores require their
respective engines. Missing Steam stats stay unknown.

## Pending device verification

Follow [Thor checks](docs/thor.md). Verify Atlas focus, paging, save
confirmation, touch and display reconnection. Export progress before upgrading from
0.1.0. Test setup, QR and account paths, motion settings, intro, overlays,
HUD fallback, wake, Options, held fire, charge, remaps and Cocoon resume
and Rebirth isolation. Check suspension, edition isolation and failed restores.

Live Steam uploads and filename discovery remain unverified. Check achievement
readback, retries, sign-out and Cocoon separately. Test opt-in Cloud sync with
disposable backed-up saves and PC game closed. Verify an existing compatible
serial.txt, matching baseline, conflicts and offline recovery in both
directions. Use Sync now before switching devices.
