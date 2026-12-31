---
name: release
description: Publish a stable Isaac DS+ APK only on direct /release invocation.
---

For /release finalize the approved stable version and changelog. Use channel
`stable` in the procedure below. Only /prerelease selects `test`.

## Shared publication procedure

1. Stop publication on unclear version, channel or scope.
   On every stable and test release read the entire README, including all
   collapsed sections. Compare with the shipping code, the last stable and
   latest test, release notes, images, Cocoon guide and open device reports.
   Update all affected instructions, setup, controls, saves, Steam consent,
   recovery, limitations, support, credits, licenses and development details.
   Preserve historical upgrade references. Keep prereleases distinct from
   stable and link to All builds until a test tag exists.
   Start stable changelog notes with one line of player highlights. Run
   `python3 tools/ds_release.py --update-readme --channel stable` (use
   `test` for prereleases). Review all changes and include them in the
   candidate before promotion. For stable, show version, notes, README
   changes, delta from last test and outstanding Thor checks after CI.
   Wait for explicit approval before promoting. After publication check
   the rendered README and its release links against the published APK.
   Run the development
   steps in ../push/SKILL.md once without invoking /push or writing a handoff.
2. Verify applicable develop checks, including the last code changes behind
   any documentation-only commits. Review the complete promotion diff.
   Confirm the target tag is unused and Android version code advances.
3. Fast-forward main only to that reviewed SHA. Recheck main and dispatch
   android.yml once on main with the requested channel. Wait for the full
   checks, signed build and publication. Verify the channel, tag, commit
   and downloadable APK. Never rerun a published build or create duplicates.
4. Stop promotion or publication on failure or uncertainty. Always finish
   with the final write in ../handoff/SKILL.md exactly once after the last
   attempt, including on failure.
