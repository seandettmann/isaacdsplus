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

## Development audit after test.33

A new private setup checks the verified ID and selected edition, requires
Agree and continue with Remember enabled, and stores preferences only after
the verified install. A returning account, existing storage choice, existing
preferences or different install/update times prevent fresh defaults.
The launcher checks the pull scope again after login. Legacy explicit
downloads without a scope retain their old behavior. They grant no upload
permission. Moving downloads to another scope clears the old upload setting.

The [Cloud message definitions](https://docs.rs/crate/steam-vent-proto-steam/0.5.2/source/protos/steammessages_cloud.steamclient.proto)
show that BeginAppUploadBatch returns a change number. ClientBeginFileUpload
takes the batch ID. ClientCommitFileUpload supplies the new digest, filename,
application and transfer result. Neither commit nor batch completion specifies
the required previous digest or revision. This is evidence about the client
contract only. Server locking, visibility and abort behavior are unverified.

A PC can write after the last read. A subsequent successful DS+ readback
could hide that lost update. No local backup can contain bytes DS+ never saw.
For this reason background comparisons hold eligible uploads. Enabling both
ways alone never sends a save. Only **Sync now** requests a write. Keep other
clients closed until readback. Do not reinstate unattended uploads without
a verified server guarantee. A lost commit reply can mean success even if
batch cleanup reports failure. Always compare again.

## Local changes and recovery

A confirmed import or undo invalidates old upload ownership before replacement.
Matching progress or a verified transfer establishes a baseline. A divergent
save requires review. Automatic replacement requires the original native
record to equal its Steam projection exactly. Extra native fields or an existing suspension force review before replacement.
Explicit replacement still replaces the main file. A corrupt active file or unresolved journal blocks replacement. Preserve the directory for offline recovery. Preserve the full native
backup for fields Steam cannot express. Suspensions, separate character saves,
history and settings outside that file are never transfer targets.

Before uploading or comparing an existing save for replacement, keep exact
local and remote bytes in the save directory under
`.ds-cloud-<edition>-<scope>/`. Each side retains four distinct consecutive
generations. A failed verification stops the operation. The previous undo survives staging. The new backup filename
pins both save hashes. On startup or preview, if the active file matches the
original, discard only its staged duplicate. If it matches the replacement,
publish the verified backup. Otherwise preserve everything and stop. Steam Cloud → Recovery groups candidates by side and time. Selecting a snapshot pins its exact name and verifies its digest before preview.
For engineering recovery copy the directory first, match scope and edition,
verify the filename digest with DsCloudRecovery.read and preview with
DsRestore. Convert Steam bytes with verifiedImport first. Require confirmation
and recheck the current target. Never copy a serial over a native save.

A second read after PUT checks identity, bytes, build, platforms and change
number before commit. A lost reply requires a new comparison. A write racing
the final read and commit cannot be ruled out. Keep PC play closed during
sync. Do not assume that a batch is a lock. Failed background checks retry after 30, 60 and
120 seconds while the process survives, then on title or activity stop.
Downloads still occur before gameplay. No always-running worker is installed.

Native evidence is staged with the exact serialized save. A mismatch holds
the evidence for investigation and prevents automatic promotion. Never delete
an unresolved journal to unblock syncing. Exhausted storage can still prevent
both evidence writes. Only entries already waiting in the committed checkpoint may be sent
automatically. Unlocks first observed during authentication wait for a later
check. A committed checkpoint survives missing local evidence,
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

The B reference uses OLED setup and lower-screen parchment. The implementation
masks the account ID, groups recovery by side, and adds check and sign-out
actions. Setup now describes manual sending. Host geometry and glyph tests
do not establish real rendering or input behavior.

DsEnrollmentTest uses simulated Android preferences and credentials.
DsSyncSafetyTest exercises the actual decision, checkpoint and recovery code
with fake Steam stats and synthetic files. Transfer tests inject failed PUT,
lost commit reply, a changed revision and a local edit. Recovery tests pass
through the restart ticket, simulate no usable space, and reconstruct files
on either side of the primary rename. The native backup test simulates
interruption by presenting the exact states before and after replacement.
These are host checks. Android preference persistence, process termination,
the real batch protocol, simultaneous PC writes and Thor controls require the
device checklist in docs/PROJECT_STATE.md. No live writes are authorized.
