# Steam progress protection

## Test.33 audit

DS+ owns these paths. Atlas, its editor and Continuum are outside the sync
protocol. Setup uses Steam Guard, checks account and ownership, and keeps a
remembered refresh token in a Keystore-backed vault. Launch downloads are
optional. Save Management separately enables uploads and achievement checks.
The game schedules them at title entry and activity stop. A local-only install
needs no Steam enrollment.

The Cloud reader requires a full listing, one supported serial.txt, HTTPS,
matching size and digest, and a reversible edition-specific conversion.
It cannot safely initialize an absent remote file. Downloads compare against
an account, canonical root and edition fingerprint. Uploads compare the Steam
projection, require a matching remote baseline and reject unlock or counter
loss. Existing checks include a pre-PUT read, a local recheck and exact
post-commit readback. The game has three rotating backups and one pre-import
undo. Neither a remote backup nor an atomic remote compare-and-swap existed.

The stock-session observer requires a known locked-to-unlocked transition.
It excludes seeds, mods, console sessions and untrusted starting progress.
The cumulative ledger is local evidence. A separate consent checkpoint filters
prior unlocks. Steam writes use the verified schema, OR existing stat bits,
submit the stats CRC, check the response and read the result back. Confirmed
Steam bits suppress duplicate submissions. Test.33 could lose pending work
when a local flag disappeared, the account was cleared, or the process died
after saving but before recording the transition.

## Local changes and recovery

A confirmed import or undo invalidates old upload ownership before replacement.
Matching progress or a verified transfer establishes a baseline. A divergent
save requires review. Automatic replacement requires the original native
record to equal its Steam projection exactly. Extra native fields force review.
Explicit replacement still replaces the main file. Preserve the full native
backup for fields Steam cannot express. Suspensions, separate character saves,
history and settings outside that file are never transfer targets.

Before uploading or comparing an existing save for replacement, keep exact
local and remote bytes in the save directory under
`.ds-cloud-<edition>-<scope>/`. Each side retains four distinct consecutive
generations. A failed verification stops the operation. The existing undo
remains available. Steam Cloud → Recovery lists verified candidates by side and time. Selecting a snapshot pins its exact name and verifies its digest before preview.
For engineering recovery copy the directory first, match scope and edition,
verify the filename digest with DsCloudRecovery.read and preview with
DsRestore. Convert Steam bytes with verifiedImport first. Require confirmation
and recheck the current target. Never copy a serial over a native save.

A second read after PUT checks identity, bytes, build, platforms and change
number before commit. A lost reply requires a new comparison. A write racing
the final read and commit cannot be ruled out. Keep PC play closed during
sync. Do not assume that a batch is a lock. Retries run after 30, 60 and
120 seconds while the process survives, then on title or activity stop.
Downloads still occur before gameplay. No always-running worker is installed.

Native evidence is staged with the exact serialized save. A mismatch holds
the evidence for investigation and prevents automatic promotion. Never delete
an unresolved journal to unblock syncing. Exhausted storage can still prevent
both evidence writes. A committed checkpoint survives missing local evidence,
sign-out and disabling. Reconsent carries waiting entries only. Corrupt or
incompatible checkpoints require review. Preserve the original schema and
slot order across upgrades. Shared storage cannot prove the provenance of
editable candidate files, so automatic awards are held there. Private storage
does not attest against a compromised device.

Steam achievements can corroborate gaps and help choose among backups.
They are account-wide and do not encode a save edition, counters, collection
order or a suspended run. Never manufacture local flags, counters or runs
from them. Never reset Steam stats. Manual comparison remains available.

## Verification boundary

DsSyncSafetyTest exercises the actual decision, checkpoint and recovery code
with fake Steam stats and synthetic files. The native backup test simulates
interruption by presenting the exact states before and after replacement.
These are host checks. Android preference persistence, process termination,
the real batch protocol, simultaneous PC writes and Thor controls require the
device checklist in PROJECT_STATE.md. No live writes are authorized.
