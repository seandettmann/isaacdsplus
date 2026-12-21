---
name: check
description: Verify Isaac DS+ changes without committing, only on direct /check invocation.
---

Run `python3 tools/dev.py check` for the working changes. For committed
work, pass `--base <revision>` using the known starting revision.
Use `--full` for requested full verification or cross-cutting risk.
Review any relevant behavior the selected checks cannot exercise.
Report scope, failures and untested areas. Never turn a missing prerequisite
or an empty selection into a pass. Do not commit, push or publish.
