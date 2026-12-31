---
name: status
description: Summarize Isaac DS+ progress only on direct /status invocation.
---

Read docs/PROJECT_STATE.md and run `python3 tools/dev.py status` in the development
checkout. Report the current build, relevant local changes, blockers and
pending playtests. Use `ci` with the work SHA only if check results are
missing or requested. Label local and remote evidence separately.
Do not modify files, run builds or begin outstanding work.
