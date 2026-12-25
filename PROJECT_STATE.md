# Isaac DS+

## Current build

[Stable v0.1.0](https://github.com/seandettmann/isaacdsplus/releases/tag/v0.1.0)
shipped from `3128cc3`, Android code 223. The signed ARM64 APK passed signer,
alignment and public download checks. This development push published no APK.

## Development • 0.2.0-dev

Work commit `6689592a3729a6c0a2674d26e913835c4d895eeb` integrates IsaacRecomp
1.9.0 at `fb611815`. [GitHub checks](https://github.com/seandettmann/isaacdsplus/actions/runs/51698070228)
passed workflow helpers, assembly, host tests, unsigned Android resources,
Java compilation and unit tests. Local checks covered Android native syntax,
all Atlas pages, 1,008 daily plans and synthetic upgrades from tagged 0.1.0
across three editions. Packaging and device behavior remain unverified.

## Compatibility decisions

Atlas appears even with one game. Flash Seed and Basementory are opt-in.
Keep native Continuum, protected Atlas writes, controller defaults, display
retries, signing and the private art pin. Custom bindings take priority over
mod shortcuts. Five HUD mods use the upper display. Active or forced mods
exclude new Steam achievement candidates. Resuming a modded run keeps that
exclusion until restart. Daily and custom challenge restores require their
respective engines. Missing Steam stats stay unknown.

## Pending device verification

Follow [Thor checks](docs/thor.md). Export progress before upgrading from
0.1.0. Test setup, QR and account paths, motion settings, intro, overlays,
HUD fallback, wake, Options, held fire, charge, remaps and Cocoon resume
and Rebirth isolation. Check suspension, edition isolation and failed restores.

Live Steam uploads and filename discovery remain unverified. Check achievement
readback, retries, sign-out and Cocoon separately. Test opt-in Cloud sync with
disposable backed-up saves and PC game closed. Verify an existing compatible
serial.txt, matching baseline, conflicts and offline recovery in both
directions. Use Sync now before switching devices.
