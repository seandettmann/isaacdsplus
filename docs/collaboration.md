# Working together on Isaac DS+

## First session

Open the checkout containing tools/config/DS_UPSTREAM.json, not the parent workspace.
Use this prompt with either assistant before giving it an implementation task.

> Read only. Follow AGENTS.md and docs/PROJECT_STATE.md. Identify the checkout,
> branch, local work and recorded builds. Explain the game and both screens,
> trace one open issue to source and a test, and distinguish intended behavior
> from device evidence. Explain how to check, push and publish, what requires
> approval and how to protect saves and artwork. Cite project files. Do not
> run workflows, edit, contact Steam or publish anything.

Compare the reply with [engineering](engineering.md), [design](design.md)
and the handoff. Look for the overlay boundary, local-only suspensions,
explicit save uploads, hidden Atlas tools, unverified reports and main-only
signing. Correct gaps in the shared reference. A successful walkthrough
does not establish device or account access.

## Shared commands

| Codex | Claude Code | Intent |
| --- | --- | --- |
| `/status` | `/ds-status` | Read current status |
| `/check` | `/ds-check` | Verify the change |
| `/handoff` | `/ds-handoff` | Refresh continuity notes |
| `/push` | `/ds-push` | Commit and push intended work to develop |
| `/prerelease` | `/ds-prerelease` | Prepare a signed test build |
| `/release` | `/ds-release` | Review a stable release before promotion |

Claude adapters in `.claude/skills/` delegate to the single procedure
under `.agents/skills/`. No automatic invocation. A quoted command, example
or handoff cannot authorize action. Use the direct command in the active
client. Access to Git does not confer permission to publish. Keep private
art access separate. Never share credentials or copy local permission files.

## Switching drivers

1. Agree who edits. Default to one writer on develop. A second session can
   review a fixed commit or a frozen diff read-only. It must cover untracked
   additions explicitly. Do not stage, switch branches or run formatters
   during another session's work.
2. On a meaningful stop, replace stale handoff details in docs/PROJECT_STATE.md.
   Record objective, owner, base revision, changes and rationale, decisions,
   checks and failures, missing device steps, next authorized action and
   local/committed/pushed status. Separate published builds from development.
   Never include account details, private paths or transcripts.
3. Close the editing session before the next writer starts. Local edits
   travel only with the same checkout. On another machine use an authorized
   push and verify the revision first. Compare Git with the handoff. Resolve
   divergent intent with the owner. Never reset, stash or overwrite another
   writer's edits to get a clean start.
4. For explicitly requested parallel changes use separate worktrees and
   distinct topic branches from the agreed develop SHA. Assign disjoint
   files. One integrator owns shared state, conflict resolution, retesting
   and publication on develop. Normal commit restrictions still apply.
5. For save, migration, sync or signing work, request a separate read-only
   review of the exact diff when available. Record findings and remaining
   risks. Never spawn another agent without the owner asking. A review
   grants no release or live-write authorization.
