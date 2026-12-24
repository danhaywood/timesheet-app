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
   Keep weekly activities in the isolated Server preview until 24d.2.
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

Exercise both overlap editors before enabling uploads.
Compare each full download and local state with the last agreed baseline.
Keep one-sided changes, merge independent edits and prefer web corrections for incompatible changes to the same field.
Surface incompatible ownership for review while permitting unrelated work to proceed.
Publish clients before dependent projects and tickets, including dependencies with no queued creation operation.
Confirm server revisions and agreed values before retiring pending operations.

Demonstrate that an unused project created on Android reaches the web.
Combine an Android colour change with a web description change and verify that competing descriptions favour the web.
Interrupt delivery, retry with the same operation UUID and verify that another sync changes nothing.

## 24d.2 Activities and concurrent edits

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
Determine whether modification provenance beyond revisions and the baseline is needed when designing the protocol.
Keep structural errors such as incompatible permanent ownership visible without blocking unrelated edits.

Preserve distinct activities even if they overlap.
Acknowledge successful replication and flag the overlap for reporting under [24c.7c](../../changes/archive/2026-12-24-define-activity-recording-rules/proposal.md).
Never infer that two activities are the same from matching times or descriptions.

Demonstrate a lost upload reply followed by a web correction and a safe retry.
Merge an Android duration change with a web notes correction and verify competing notes favour the web.
Check both directions of delete versus edit.
Verify that an overlap can coexist with zero pending operations and that another sync changes nothing.
