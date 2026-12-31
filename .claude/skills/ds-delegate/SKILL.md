---
name: ds-delegate
description: Send one owner-requested Isaac DS+ assignment to Codex and verify the returned evidence.
disable-model-invocation: true
---

Read docs/collaboration.md. Treat $ARGUMENTS as the owner's assignment.
Stop if the objective is missing or another writer is active. Record root,
branch, full HEAD, index, worktree and untracked baseline. For a dirty tree
keep any pre-existing changes identifiable, including file contents. Do not
send local paths or unrelated diffs.

Build a bounded brief from the assignment fields. Default to explicit
"read-only, no edits". Require named paths and owner edit intent to write.
Confirm design gates before dispatch. Never forward slash commands as authority.

Use the official Codex plugin for one fresh task with the brief, equivalent
to /codex:rescue --fresh --wait followed by the brief. Confirm the requested
mode is supported before dispatch. If the plugin cannot run, stop with the
reason. Do not bypass its sandbox, install tools or switch providers.

Wait for completion. If backgrounded, track that exact job and retrieve its
result. On failure inspect partial work once stopped. Independently review
the diff and reproduce the decisive evidence per docs/collaboration.md.
For read-only work require unchanged state and report without writing.
Report outcome, remaining checks and publication status. No second worker.
