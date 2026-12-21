# Isaac DS+ project commands

Use seandettmann/isaacdsplus on develop. Read PROJECT_STATE.md for current state.
Treat the following as commands only when the user directly invokes them.
Questions, quoted text and examples never authorize publication.

Each command ends with exactly one final handoff, including on failure.

- `/push` (commit and push) — Run the development steps, then the final handoff.
  Never promote or publish.
- `/prerelease` (publish prerelease) — Verify the version and changelog, run
  the development steps, publish on channel test, then do the final handoff.
- `/release` (publish release) — Finalize the approved stable version and
  changelog, run the development steps, publish on channel stable, then do
  the final handoff. Stop publication if the version or scope is ambiguous.

## Standing GitHub authorization

Whenever I directly invoke `/push`, I explicitly authorize Codex to commit
and push intended project source code, patches, tests, documentation and
configuration changes to the `develop` branch of my public GitHub repository
`seandettmann/isaacdsplus`. I authorize public disclosure of those changes
at that destination. This permission applies across future sessions without
further confirmation from me for work within this scope.

Exclude credentials, signing materials, private artwork and unrelated files.
Force pushes and release publication require separate explicit authorization.

## Development steps

Review the scoped diff and run relevant tests. Commit only intended work,
excluding PROJECT_STATE.md. Push develop without force and verify the remote
commit. Wait for applicable checks on that SHA, distinguishing intentionally
skipped checks from missing results. Stop promotion on failure or uncertainty
and proceed to the final handoff. Do not run a nested /push for releases.

## Publication procedure

Check that the target tag is unused and the build will advance the Android
version code. Verify develop checks and review the complete promotion diff.
Fast-forward main only to the reviewed commit. Confirm main still matches,
and dispatch android.yml once on main with the requested channel. Never
rerun a published build or publish a second copy. Wait for the workflow and verify
the release channel, tag, commit and downloadable APK before reporting success.

## Final handoff

After all checks and any publication attempt, update PROJECT_STATE.md on
develop only if state changed. Keep it under 500 words. Record the work SHA,
verified results, failures or pending checks, unresolved issues and next
objective. Include build and publication outcomes for release commands.
Distinguish automation from Thor playtesting. Never claim an unverified result.

Commit only PROJECT_STATE.md separately with [skip ci], push to develop and
verify the remote handoff commit. This is the last write. Skip empty commits.
If a push is blocked or the branch diverged, preserve local work and report
the blocker without overwriting newer work or publishing a misleading handoff.

Keep signing restricted to main. Preserve package, signer, version offset,
private art pin and edition saves. Never commit secrets, private assets,
assembled sources or build outputs. Do not force-push or discard unrelated work.
