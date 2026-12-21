---
name: push
description: Commit and push intended public Isaac DS+ changes to develop only on direct /push invocation.
---

On direct /push run the development steps below, then the final handoff
in ../handoff/SKILL.md exactly once, even on failure. Never promote or publish.

## Development steps shared with explicitly requested releases

1. Check the current remote develop tip, branch and scoped diff. Preserve
   unrelated changes. Stop on divergence or uncertain scope. Review any
   outgoing commits too. Never push private inputs, credentials or build output.
2. Run relevant checks per ../check/SKILL.md. Reuse results for identical
   inputs. Clearly identify checks deferred to CI. Stage explicit intended
   files excluding PROJECT_STATE.md. Inspect the staged diff and run
   `python3 tools/dev.py preflight` before committing. Avoid empty commits.
3. Push only reviewed work to develop without force and verify its remote
   SHA. For Markdown or command-only changes expect no checks. Otherwise
   wait for the applicable checks on that work SHA with
   `python3 tools/dev.py ci <sha> --wait`. Use GitHub directly if CLI
   access is unavailable. Add `--require-android` when selected. Distinguish
   skipped, absent, failed and pending results. Never promote on uncertainty.

When a release procedure uses these steps, return to it before the final
handoff. Do not invoke another command or repeat checks.
