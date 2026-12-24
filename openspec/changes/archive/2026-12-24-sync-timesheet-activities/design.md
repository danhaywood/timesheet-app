## Context

24d.2a provides the [day exchange](../../../../contract/README.md) for the verified owner alongside the [private catalogue](../../../../contract/catalogue.md).
A weekly absence cannot establish deletion, and a lost reply may outlive a later correction.

## Goals / Non-Goals

Provide consistent reads, safe retries and a shared comparison that preserves independent edits.
[24d.2b](../../../planned-changes/sync-android-activities/design.md) owns Room, the manual sync pass, history and recovery UI.

## Decisions

### Use three approved operations

Add MyActivitySnapshot, MyActivityChanges and ApplyActivityChange to the exact GraphQL Simple document and variable allowlist.
Reuse the private POST checks and deny browser credentials, unexpected selectors and unapproved documents.
Resolve the active Serve binding on each request and recheck in the transaction before reading protected data or replaying receipts.
Owner UUID in a command is an assertion only.
Add a separate Wicket activity write grant, initially off and cleared on rebinding, so catalogue access cannot silently authorise editing time.
Keep MyWeek, MyCatalogue and browser Save unchanged.

Scope cursors, stored baselines and operations to the verified origin, owner, dataset and restore UUIDs.
Abort on changed association, unsupported booking rules or stale connection generation.
Require reviewed recovery before reusing offline work after replacement or restore, even on the same host.

### Replicate committed days

Return an initial complete snapshot of the owner's persisted days, deleted UUIDs and cursor in one consistent read.
For this single-owner deployment one snapshot is simpler than paging a changing initial dataset.
Use the existing exact local seconds, date, day revision, activity version, UUID, origin, project, notes and ordered membership, plus dependency generations.
Preserve explicit empty days and derive readiness and overlap warnings locally.

Use an owner counter locked until commit and an append-only journal of complete changed days and explicit activity tombstones.
Allocate positions transactionally and include final flushed versions in the same transaction as each domain change.
Cover Wicket, weekly editor, imports and mobile including indirect removals and the last entry on a date.
A database sequence allocated before commit alone can miss a late commit.
Seed existing records through the initial snapshot and retain tombstones independently of page expiry.
Bind opaque cursors to the verified scope, last position and fixed upper bound.
Never split an atomic change across pages.
Return later commits on the next pass and force a fresh snapshot for expired positions.
Use the catalogue pass for reference metadata instead of rewriting activity history when a project is renamed.

### Merge in shared Kotlin and check again at commit

Use a pure three-way comparison of agreed base B, current phone L and current server S for each UUID.
The server checks the proposed patch against the supplied guarded day and live revisions, so concurrent edits after download cannot silently overwrite a correction.
A changed revision prompts comparison and carries no precedence by itself.
Immutable origin identifies creation only.
For one phone, resolving its frozen requests first distinguishes its own writes from subsequent server corrections without a last-writer column or timestamp tie-break.

| Compared values | Outcome |
| --- | --- |
| L equals B | Adopt S, including a confirmed deletion |
| S equals B | Keep the phone edit or deletion for delivery |
| Both reach the same value | Converge once and still resolve outstanding delivery explicitly |
| Independent changes | Combine the changed units and validate the combined result |
| Incompatible changes to one unit | Keep S for that unit and record the displaced phone value |
| Phone deletes and web edits, or web deletes and phone edits | Keep the web state and record the displaced intent |
| Missing base, incompatible identity or unsafe reference | Hold affected work for review and continue independent work |

Compare four units independently — notes, the interval (placement and duration together), project assignment and the ordered ticket list.
Treat both sides of a boundary or transfer as one dependent adjustment.
Merge unaffected notes independently.
If a project switch and a changed ticket list no longer fit together, block the dependent operation instead of dropping links.
A retained tombstone prevents resurrection.
First sync adopts server-only rows and queues proven local creations once, preserving their UUIDs.
Require review for same-UUID collisions without a common base or local rows without trustworthy creation evidence.
Never match by schedule or text.

### Commit and acknowledge one logical edit

Reuse DaySave patch semantics and extract domain validation from DayEdits behind a distinct trusted replication entry point.
Include operation UUID, continuity, base day, affected UUIDs and revisions, original and destination reference generations, explicit kind and desired changes.
Create with the phone UUID and server-assigned ANDROID origin.
Reject changed origin or ownership, stale dependencies, invalid time placement, duplicate or incompatible membership and invalid paired operations.
Omitted ticketNumbers preserves membership, null fails and [] clears it.
Permit independently captured overlapping UUIDs through replication while retaining manual clash checks.
Lock or compare the owner-day through commit, handle concurrent first creation, and advance its revision once per actual change.

Look up a durable activity receipt by dataset, owner and operation UUID after authorisation and continuity checks but before mutable preconditions.
Compare canonical payloads and reject different content.
Commit changes, journal and accepted receipt together, including resulting revisions and authoritative affected values.
Freeze deterministic conflicts with attempted and current values, and preserve rejections without partial writes.
Roll back transient failures for identical retry.
Return the original receipt on replay even after subsequent corrections.

## Risks / Trade-offs

- Full-day history grows with edits.
  Measure snapshot size and page latency using representative history and allow cursor expiry without discarding deletion evidence or receipts.
- Catalogue changes can race activity delivery.
  Recheck generations and ownership at commit and refresh blocked references without silently linking a recreated key.
## Migration Plan

Apply paired timestamped H2 and PostgreSQL Flyway migrations and verify populated databases, existing receipts and disabled grants.
After 24c.7e, rehearse the shared overlap fixture in both editors with disposable data before granting activity writes explicitly.
Revoke activity writes to stop booking uploads while retaining local work, reads and separately authorised catalogue delivery.
Restore a compatible backup using the existing restore identity rotation if database rollback is necessary.

## Open Questions

No blocking decisions remain.
The proposal assumes a single phone and treats committed server corrections from Wicket, the web editor and imports alike.
