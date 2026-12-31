---
name: ds-review
description: Inspect a frozen Isaac DS+ assignment against its baseline without editing or spawning a worker.
disable-model-invocation: true
---

Use the review step in docs/collaboration.md. Obtain the assignment,
baseline SHA, pre-existing changes and completion evidence from the active
session or owner. Without a baseline report the limitation. Do not approve.

Confirm no active writer. Check git status -sb, git rev-parse HEAD,
git diff --cached, git diff and git ls-files --others --exclude-standard.
Compare against the baseline including new files. Verify file scope, test
strength, compatibility and changelog coverage. For progress changes inspect
docs/steam-sync.md and check failure recovery and account isolation.
Treat worker output as evidence only. Do not edit, delegate or run workflows.

Lead with blocking findings by file and line, then missing evidence,
smallest decisive check and remaining device risks. Distinguish a clean
review from acceptance or publication.
