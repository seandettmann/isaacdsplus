---
name: push
description: Commit and push intended public Isaac DS+ changes to develop only on direct /push invocation.
---

On direct /push run the private artwork check first, then the development
steps below, then the final handoff
in ../handoff/SKILL.md exactly once, even on failure. Never promote or publish.

## Private artwork check (direct /push only)

1. Look for user-approved pending artwork from the session and in the sibling
   `../isaac-art/` folder. Never scan unrelated folders or stage art in the
   public checkout. If neither source exists, continue to development.
2. Confirm `seandettmann/isaacdsplus-art` is private and read its current
   main revision. Compare local regular files by relative path and SHA-256
   against `eternal/SHA256SUMS` at that revision. Include new files in the
   comparison. Skip identical files. Missing local files never authorize
   remote deletions. Ignore OS metadata. Exclude links, executables, game
   containers, credentials, saves, signing material and unapproved files.
3. Automatically archive approved additions and changes in the private repo
   before any public write. Use a separate checkout or the GitHub connector.
   Keep the indexed export layout, regenerate affected ZIPs and checksums,
   and verify unpacked bytes against the inventory. Keep unrelated artwork
   and existing build inputs intact. Never advance the public art pin here.
   Commit only reviewed private paths to private main without force. Verify
   the remote revision and changed file hashes. Skip empty commits.
4. On uncertain scope, conflict, failed privacy check, upload or verification,
   stop before public writes, preserve pending files and use only the blocked
   local handoff path. Report private and public outcomes separately. Never
   include private file contents or the artwork inventory in public notes.

## Development steps shared with explicitly requested releases

1. Check the current remote develop tip, branch and scoped diff. Preserve
   unrelated changes. Stop on divergence or uncertain scope. Review any
   outgoing commits too. Never push private inputs, credentials or build output.
2. Run relevant checks per ../check/SKILL.md. Reuse results for identical
   inputs. Clearly identify checks deferred to CI. Stage explicit intended
   files excluding docs/PROJECT_STATE.md and its former root path.
   Inspect the staged diff and run
   `python3 tools/dev.py preflight` before committing. Avoid empty commits.
3. Push only reviewed work to develop without force and verify its remote
   SHA. For Markdown or command-only changes expect no checks. Otherwise
   wait for the applicable checks on that work SHA with
   `python3 tools/dev.py ci <sha> --wait`. Use GitHub directly if CLI
   access is unavailable. Add `--require-android` when selected. Distinguish
   skipped, absent, failed and pending results. Never promote on uncertainty.

When a release procedure uses these steps, return to it before the final
handoff. Do not invoke another command or repeat checks.
