# Synchronise the catalogue and activities manually

[Roadmap](../README.md#android-and-web-synchronisation) · 24d · [Mobile sync plan](../synchronise-timesheets/proposal.md) · Outline proposal

## 24d.1 Baseline and catalogue

Require a successful connection before the first real booking on a new installation.
After setup, allow unrestricted offline work.
Download the complete authorised catalogue on every sync, including unused clients, inactive projects, clients excluded from totals and all authorised tickets.
All catalogue records are intended to replicate in both directions.

### 24d.1a First launch and baseline

Use the [PostgreSQL starter catalogue](../../changes/archive/2026-12-24-migrate-backend-to-postgresql/reference-data.md) as the initial source for working installations.
Keep sample data available separately without a connection.
An explicit one-off reset of disposable Android rehearsal data can prepare a clean installation.
Never automatically reset an existing store during upgrade, setup or reconnection.

1. On first launch show the private Serve address field, Tailscale guidance and **Check connection**.
2. Use the existing authenticated [MyWeek](../../../contract/graphql/MyWeek.graphql) read to verify the owner, recording policy and complete response.
   Show the verified owner, time increment and actual client, project and ticket counts with **Get started** and **Change server**.
3. On **Get started**, use the same validated snapshot to save the owner, catalogue, server references, common baseline and initialisation marker in one Room transaction.
   Retain each record's business identity, server revision and last agreed field values for later three-way comparisons.
   Keep weekly activities in the isolated Server preview until 24d.2b.
   Bootstrap creates no pending edits or server writes.
4. Open today's Local timeline.
   On subsequent launches open Local directly, including when offline, disconnected or awaiting renewed authorisation.

Use the committed Room marker to distinguish completed setup from a saved connection or a successful preview.
Demonstrate cancellation, interrupted setup and safe retry without duplicate records or partial data.
Restart offline and verify that catalogue maintenance and time capture both work.

### 24d.1b Manual catalogue refresh

Fetch a complete snapshot on explicit sync and apply only the necessary changes locally.
Match immutable client and project codes and normalised ticket numbers while preserving local references and permanent client ownership.
Compare revisions and agreed values before applying remote changes.
Preserve unsent local edits, their original comparison baseline and pending operation identities when both sides changed.
Treat a missing record as unresolved until the server can distinguish deletion from restricted visibility.
Keep the existing catalogue usable if validation, access or connectivity fails.

Demonstrate that an unused project created on the web reaches Android and a second refresh changes nothing.
Retire and restore a project without losing historical bookings or duplicating the project.
Verify an unrelated offline edit survives both refreshes.

### 24d.1c Catalogue writes and dataset identity

Extend the backend and shared contract with authorised client, project and ticket commands, revision checks and durable receipts for retry.
Define how a complete snapshot conveys its scope and how clients confirm deletions.
Distinguish the configured address, authenticated owner UUID and persistent dataset UUID.
Preserve dataset identity through backup and restore and issue a new identity for a newly initialised database.
Define how a phone initialised in 24d.1a verifies its first dataset UUID before uploading.

Demonstrate that replacing the database at the same address blocks automatic reconciliation and uploads while preserving offline work.
Require explicit recovery for an owner or dataset mismatch and handle a restored older baseline without discarding pending edits.

### 24d.1d Bidirectional catalogue sync

Use the [24d.1c catalogue protocol](../../../contract/catalogue.md) and shared Kotlin checks on Android.
The [completed association](../../changes/archive/2026-12-24-associate-android-catalogue/proposal.md) is read-only on the server.
Catalogue uploads can proceed independently of 24c.7e because they leave activities untouched.

#### 24d.1d.1 Identity and association

Use MyCatalogue for complete catalogue downloads and keep MyWeek for connection checks, recording policy and the independent Server timeline.
Persist the private origin, owner, dataset and restore identifiers together with each record’s generation, revision and agreed values.
Capture those identifiers during fresh setup and upgrade existing installations without a reset.
For an existing baseline, verify the saved origin and owner, compare the full snapshot and require explicit confirmation before first association.
Keep unexplained differences available for review and never upload during association.

Require reconnection and review if the origin, owner or dataset changes.
On a changed restore identifier or regressed revision, suspend writes and compare again, preserving pending and uncertain deliveries.
Keep offline work available if the server lacks the new protocol or returns an incomplete snapshot.
Rehearse the Pixel upgrade with BA-M-ESTUIX missing from the download and verify that absence alone never removes it.

#### 24d.1d.2 Complete bidirectional catalogue sync

Deliver comparison, reliable uploads, reconciliation and the manual Sync action together.
Default to retaining information and let web corrections win only where edits conflict.
Keep the comparison internal and show the outcome after sync.

**Comparison**

Compare the last agreed baseline, current Android values and verified server snapshot by business key and generation.
Produce a deterministic plan of unchanged records, downloads, uploads, merges, web corrections and cases requiring review.
Exercise the decisions with automated tests without requiring a preview screen.
Demonstrate that a local colour change and web description change on TDA1 combine, while competing descriptions select the web correction.
Show why a missing record, a reused key and a confirmed deletion require different decisions.

**Durable delivery**

Start with straightforward Android changes when MyCatalogue reports write permission.
Require an explicit Wicket grant for live uploads and keep read-only refresh available without one.
Default new Android clients to OPTIONAL unless explicitly configured otherwise and resolve missing ticket policies before sending a command.
Preserve existing explicit policies.

Track each single-record command separately from the logical edit that generated it.
Publish clients before dependent projects and tickets, including dependencies with no queued creation operation.
Use the accepted parent generation and revision for dependent commands.
Allow unrelated catalogue work past queued activities and count a combined ticket and booking edit once until both parts are resolved.
Keep the booking pending for 24d.2b after the ticket succeeds.

Persist the exact command and operation UUID before sending.
Retry uncertain delivery unchanged only while continuity holds and give corrected commands fresh UUIDs.
Require a complete matching accepted receipt before acknowledging delivery and never regress a newer baseline on replay.
Verify an unused project created on Android reaches the web once even if the reply is lost and Android restarts.

**Reconciliation**

Apply the comparison plan, preserving one-sided changes and merging independent field edits.
Automatically prefer web corrections for incompatible edits to the same field and retain an inspectable history of displaced Android values.
Preserve local identities, permanent client ownership, ticket links and historical bookings through retirement and restoration.
Require a matching deletion marker before applying a remote deletion and protect local dependencies.
Hold incompatible ownership, changed generations and unsafe deletions for review while allowing unrelated work to proceed.
Verify a deleted and recreated ticket number cannot receive an edit intended for the earlier generation.

**Sync experience and recovery**

Replace **Refresh catalogue** in Local overflow with **Sync**.
A single tap applies safe changes automatically and presents a summary with optional details and access to correction history.
Label the result as catalogue only until 24d.2b and distinguish pending bookings from unresolved catalogue records.
Use a brief success message for routine sync and offer details for corrections, blocked work or unresolved records.
Require explicit confirmation for first association and exceptional recovery.
Show uploads, downloads, merges, web corrections and unresolved items separately from the count of pending logical edits.
Keep Server week refresh independent and leave background scheduling to 24e.

Rehearse interrupted delivery, permission loss, database replacement and restoration with offline edits.
Verify a second sync after convergence makes no changes and leaves no pending catalogue work even when activities still await upload.

## 24d.2 Activities and concurrent edits

[24d.2a](../../changes/archive/2026-12-24-sync-timesheet-activities/proposal.md) supplies the backend and shared comparison.
[24d.2b](../sync-android-activities/proposal.md) integrates Android after 24d.1d.2 and owns the following end-to-end checks.

Complete [24c.7e web overlap editing](../../changes/archive/2026-12-26-show-web-overlaps/proposal.md) and exercise both Android and web editors with overlapping fixtures before enabling activity uploads.

Synchronise Dan's activities, ticket membership and deletion markers using the 24b queue and 24c.3 command codecs.
Preserve owner scope, activity UUID and immutable origin.
Distinguish omitted ticket membership from explicitly clearing the final ticket.
Apply incremental pages atomically with their cursors and support snapshot recovery.
Retain the same operation UUID on retries and require durable receipts.

Compare both versions with their last common state.
Keep one-sided changes and merge independent changes to the same activity.
Treat an interval as a unit and preserve both sides of an atomic boundary adjustment.
When changes to the same unit are incompatible, the web correction wins, including concurrent delete versus edit in either direction.
Retain an inspectable history of overridden Android edits.
An unchanged server value has no priority over an offline edit.
Resolve outstanding receipts before comparison so the single phone can distinguish its own writes from later corrections.
Keep structural errors such as incompatible permanent ownership visible without blocking unrelated edits.

Preserve distinct activities even if they overlap.
Acknowledge successful replication and flag the overlap for reporting under [24c.7c](../../changes/archive/2026-12-24-define-activity-recording-rules/proposal.md).
Never infer that two activities are the same from matching times or descriptions.

Demonstrate a lost upload reply followed by a web correction and a safe retry.
Merge an Android duration change with a web notes correction and verify competing notes favour the web.
Check both directions of delete versus edit.
Verify that an overlap can coexist with zero pending operations and that another sync changes nothing.
