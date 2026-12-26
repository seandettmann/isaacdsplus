ISAAC DS+  /  COCOON ON AYN THOR
The Binding of Isaac (2011)  /  Steam 113200

Install Isaac DS+ normally through Obtainium. Keep GameNative as the
default Steam player. This package is for one game only. No Steam login,
game executable, saves or app updates are included.

1   EXTRACT THE ZIP ON THOR

Save Isaac-DS-Plus-Cocoon.zip to Internal storage > Downloads.
In the built-in Files app, follow these steps in order.

  1. Tap the ZIP to open it.
  2. Long-press a file INSIDE the ZIP, such as README.txt.
  3. Tap ⋮ > Select all.
  4. Tap ⋮ > Extract to (or Copy to) and choose Downloads.
  5. Open the extracted folder. Check for steam, artwork, DS-Plus.yaml
     and README.txt before continuing.

2   ADD THE GAME

Copy only the file named
The Binding of Isaac.steamappid into the steam folder in your scanned
games directory. If it already exists, check its contents first. The
expected line is [steamappid] 113200. Avoid adding a second copy.

In Cocoon, choose Settings > Library & Data > Rescan Games. If needed,
add the steam folder to the Windows platform first. Select the scanned
game, not the Android app tile. Leave the rest of this ZIP outside the
scanned folders.

3   SELECT ISAAC DS+ FOR THIS GAME ONLY

Cocoon 3.12 or later: Settings > Library & Data > Platforms > Custom players.
Press Select to import DS-Plus.yaml as a custom player.
Cancel if asked to replace the Windows platform or change its defaults.

Manual alternative: press Y under Custom players. Choose Windows, then
Isaac DS+. Choose a normal app launch without passing a ROM if available.
For advanced configuration use the following values.

  Name       Isaac DS+
  Package    io.github.isaacrecomp.thorpreview
  Activity   io.github.isaacrecomp.DsSetupActivity
  Action     android.intent.action.MAIN
  Extension  steamappid

Highlight the scanned Isaac game. Press Y > Edit > Player and choose
Isaac DS+. Choose the upper display for launch. Do not use this player
for Rebirth or any other game. If the player does not appear, keep using
the normal DS+ app. Check for platform updates before trying again.

4   ADD TO HOME, SCRAPE, THEN CHOOSE ARTWORK

Add the scanned The Binding of Isaac (2011) entry to the Cocoon home
screen. Highlight that tile and run Scrape for the game. Wait for the
scrape to finish. Rescan Games alone does not complete this step.

Press Y > Edit > Edit Game Artwork. Choose artwork from any source
you have connected to Cocoon or use the supplied files in artwork/.

  Icon    Icon.png   320 x 320    33, OLED black
  Hero    Hero.png   1280 x 720   G7468, OLED black
  Logo    Logo.png   660 x 312    DS+, white on transparency

For the supplied images, use the 100% picker setting. Keep the logo separate from the
hero. The left side is open for the logo and achievement overlay. If
Cocoon offers to replace existing images during a rescan, keep these
custom choices. Assigning artwork here does not update Android itself.

5   CHECK THE RESULT

In Settings > Integrations > Steam, connect Steam if needed. Check the
game info and achievements for The Binding of Isaac (2011). The existing
Steam account provides the displayed progress. This tag never unlocks
achievements. Cocoon controls where or whether it displays the overlay.

Launch Isaac DS+ from the new tile with no active run. Confirm Rebirth
still opens with its usual player. Do not remove your original tile until
both checks pass.

6   UNDO

Move only the new .steamappid file out of the scanned folder and rescan.
Remove the Isaac DS+ custom player if you added it. No reinstall or save
change is necessary.

References
https://cocoon-shell.com/wiki/tags/
https://cocoon-shell.com/wiki/emulator-setup/
https://cocoon-shell.com/wiki/retroachievements/
https://cocoon-shell.com/news/cocoon-3-12/
