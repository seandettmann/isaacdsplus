# Isaac DS+ handoff · December 21, 2026

Intro fly → title welcome. Native transition tests passed. Thor pending.

## Cocoon and Steam · develop 5d75b18

Run 50871576306 passed host tests, unsigned Android resources, Java and unit tests (placeholder drawables). No APK. Settings → Cocoon Integration exports Steam 113200 tag, player and approved private e8ec8e1 art (33 OLED launcher/icon, G7468 OLED hero, DS+ white, 100%). Assign manually. ZIP checked against CocoonFE 2691e5e Windows routing. Thor resume, hero overlay and Rebirth isolation untested.

Save Management → Achievements → Check Steam. Review excludes baseline history. All 99 IDs match archived Steam datasets (Nemirtingas 1e421eb, GaBoron a7bb209). Token-based simulations passed 27,522 slot checks. Public listings conflict. Eternal chapter 11 base slots 91,92,96,93,97,94,95 differ from several Steam titles. Never infer translation from names.

Next verify FlashAchievements.exe and live stat bits. Writer disabled, allowlist empty.

## Setup artwork selection

Private picker `470689e` deployed. Mobile testing pending.

Provisional picks (10/23). Preserve other art including Steam Guard QR.

- 01 handheld #12, 02 G6877
- 03–04 U1270 Hairball
- 05 and 07–09 U1259 Polaroid
- 11 and 14 U1284 Eternal Mom

Approved OLED layout #3 uses white illustrations left, setup handwriting right and controller hints below. Rename Settings to Options to match the sticky note. Options uses #21 Gamekid, Saves #6 floppy disk, Display + Map #10 compass. Alternate both original setup chevrons every 240 ms with fixed tips and no sliding. Apply styling to setup and dialogs while preserving logo.

## Develop



- `ef1853f` centers banners and boss bars at 6% inset with adaptive backgrounds up to 80% width. Layout, font and transform tests passed. Verify 1+1 FREE, long pickups and stacked bars.
- `3963274` lower HUD strip, adaptive LIFE, horizontal pickups, ARROWS, SPACE and overlapping trinkets. Flash exposes one pocket. Verify golden keys, charge, hearts and inventory across editions.
- `616d48f` OPTIONS note and Settings controller routing. 14 axis checks passed. Test touch, stick, D-pad, A/B, submenus and Back returning control to the top screen.

Stable v0.0.16 shipped from d7f1abf, code 218.

## Suspend and Continue

Export progression before disposable runs. Recovery exports and Cloud exclude suspensions. Upgrade from test.25, verify saves, bindings, Start pause and combat restriction. Suspend in a cleared room, close and reopen. Check edition isolation, Start retaining the slot and Continue restoring character, inventory and room near the door. Test backup fallback and failed restores with synthetic fixtures.

Continuum integration lives in `patches/zz-suspend.patch` and `rt/ds_suspend.h`. Each edition has one local slot. Writes use temporary files, checksums and a backup. Cleanup waits for playable floor and room agreement. Chosen seeds are excluded. Closing without suspending creates no checkpoint.

## Preserve

- Up/down/left/right X/B/Y/A. L1 bomb, L2 item, R1 card, Start pause. Saved bindings win. Disconnect restores HUD.
- Only **Replace and reload** restarts SDL. Preserve edition checks, undo, offline launch. Cloud pulls opt-in, filename discovery unverified. No uploads or achievement writes.

## Build

Preserve package, signer, offset 21 and private art pin. Develop pushes run host checks. Include [verify-android] for unsigned Android checks. Signing restricted to main.
