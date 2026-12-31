# Design and decisions

The Thor should feel like one game across two displays. These are design
targets. Check [open reports](PROJECT_STATE.md) before describing them
as verified behavior.

## Visual review

Before changing layout, art, lettering, animation or color, show two
labelled options in chat, three only if materially different. Use real art
at native Thor sizes for each affected display. Describe each difference
in one sentence, label approximations and wait for the owner's choice.
Show a new mockup for tweaks. Pure bug fixes and exactly specified changes
are exempt. When uncertain, mock it up.

Keep every mockup, still, GIF, rendering script and selection note in
the private seandettmann/isaacdsplus-art repo under
`mockups/<topic>-<date>/`. Record pending until chosen. Use the owner's
private mockup authorization only for those files. Leave eternal/ and the
build pin alone. Never put artwork in the public repository.

## Player experience

- Launch directly when installed. The lower display goes from the black
  fly loop during intro to the Welcome photo stack at title to HUD and map
  during play. Keep OLED black, white art and game lettering in setup and
  options. Use parchment for in-game menus and Steam recovery. See
  [Thor reference](thor.md) for art selections, controls and Cocoon.
- Highlight Options above, then Down selects More Options below. A or tap
  opens the handwritten panel inside the photo. B returns to the note and
  Up restores upper focus. Test D-pad and left stick independently. Track
  focus, touch bounds and the destination activity together. Run History
  currently restarts the game. A report of inconsistent routing needs the
  exact action and return path before changing that behavior.
- Continue belongs below Start and Save & Exit below Exit to Main Menu on
  their respective sheets. A1 was chosen after Continue overlapped existing
  content. Check Vanilla, Wrath and Eternal separately with and without a
  suspension. Preserve full-size Start when no slot exists. Use local
  outlines where available and marker lettering for unknown outlines.
  Preserve room-clear gating. Starting a new run
  keeps the suspended slot. A failed save stays paused and a failed restore
  keeps the slot. Never assume a recovery export includes a suspended run.
- Fill hearts left to right from the top left, six per row for two rows.
  Keep pickups, arrows and active item legible. Leave room for trinkets,
  pocket and map. Pickup ink must cover the title. Boss bars stay above.
  Restore standard HUD if the second display disappears.

## Why older code remains

| Evidence in Git | Decision |
| --- | --- |
| 6689592, 7ada711, adf464a, 6149d93 | Keep IsaacRecomp compatibility while hiding Atlas editors, console and mods. Expose read-only history. Preserve old settings and files so older runs can resume without affecting new games. |
| bb29f41, c8e9a1c | Put run actions on familiar menu sheets and treat both displays as a single controller path. |
| 1f7e071, 6802a6f | Improve lower HUD readability and size pickup banners around the lettering. |
| d56268b, f0f4b53 | Protect offline progress. Consent and verified installation precede enrollment. Only Sync now sends saves because Steam can change during a transfer. Achievement consent is independent. |

Preserve both copies and request review when progress is uncertain. Keep
account, edition and storage scopes separate. Never infer awards from an
import. See [Steam safety](steam-sync.md) before changing these rules.
