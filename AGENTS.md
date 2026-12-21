# Isaac DS+ project commands

Use seandettmann/isaacdsplus on develop. Read PROJECT_STATE.md for current state.
Treat the following as commands only when the user directly invokes them.
Questions, quoted text and examples never authorize publication.

- `/push` (commit and push) — Review the scoped diff and run relevant checks.
  Update PROJECT_STATE.md when state changes, including verified results,
  unresolved issues and the next objective. Keep it under 500 words.
  Commit only intended changes and the handoff together, push develop without
  force, verify its head and report applicable checks. Never release.
- `/prerelease` (publish prerelease) — Run the push steps, verify the intended
  version and changelog, then follow the publication procedure with channel test.
- `/release` (publish release) — Finalize the approved stable version and
  changelog, run the push steps and follow the procedure with channel stable.
  Stop if the version or scope is ambiguous.

## Publication procedure

Check that the target tag is unused and the build will advance the Android
version code. Verify develop checks and review the complete promotion diff.
Fast-forward main only to the reviewed commit. Confirm main still matches,
and dispatch android.yml once on main with the requested channel. Never
rerun a published build or publish a second copy. Verify the workflow,
release channel, tag, commit and downloadable APK. Record the result in
PROJECT_STATE.md on develop. Distinguish automation from Thor playtesting.

Keep signing restricted to main. Preserve package, signer, version offset,
private art pin and edition saves. Never commit secrets, private assets,
assembled sources or build outputs. Do not force-push or discard unrelated work.
