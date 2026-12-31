---
name: handoff
description: Update local Isaac DS+ state without publishing, only on direct /handoff invocation.
---

Update only docs/PROJECT_STATE.md on develop, only for material changes. Preserve
unresolved work and decisions. Keep the four sections, aim for 200–300 words
and stay under 500. Include the work SHA when available, verified results,
pending checks, failures, release outcome if applicable and the active objective.
Separate automation from Thor and Steam evidence. Never invent a next task.
Review the diff. Standalone /handoff ends here without a commit or push.

## Final write for an authorized push or publication

After the last check or publication attempt, including failures, apply the
update above once. Skip empty commits. If blocked or diverged, preserve
local work and report the blocker. Never publish stale state.
Otherwise stage only docs/PROJECT_STATE.md (include the old root deletion
when moving that file), run
`python3 tools/dev.py preflight --handoff`, commit it separately with
`[skip ci]`, push develop without force and verify the remote handoff SHA.
This is the last write. Report both work and handoff SHAs.
