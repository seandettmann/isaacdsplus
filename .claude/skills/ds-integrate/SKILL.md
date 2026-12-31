---
name: ds-integrate
description: Verify reviewed Isaac DS+ work locally and report acceptance without merging or publishing.
disable-model-invocation: true
---

Use docs/collaboration.md. Require a completed assignment and review of
this exact checkout and diff, including new files. Stop on active jobs,
scope drift, unresolved findings or missing review. Do not apply patches,
merge, stage, switch branches, dispatch workers or publish.

Run python3 tools/dev.py check --dry-run and inspect docs/engineering.md.
Reproduce the smallest check covering the acceptance condition. For docs,
validate links and instructions. Announce costly work and a stopping point
first. Stop on failures and preserve the exact relevant errors.

Compare HEAD, index, worktree and new files again. If inputs changed,
invalidate acceptance. Separate host, Android, Thor and live Steam evidence.
Report accepted or blocked, residual risks and local Git status. Only for
meaningful authorized edits refresh docs/PROJECT_STATE.md last. A read-only
assignment must remain read-only.
