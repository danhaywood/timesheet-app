## Context

The [proposal](proposal.md) connects the 24b Room queue to the [day exchange](../../../contract/README.md) and [private catalogue](../../../contract/catalogue.md).
Today MyWeek is a preview, DaySave.kt models browser commands and DayEdits owns browser transactions.
PendingEdit stores before and after maps including mixed activity and ticket saves.
A weekly absence cannot establish deletion, and a later web edit can arrive before a phone learns that its earlier upload committed.

## Goals / Non-Goals

Deliver repeatable manual sync for the verified owner across all dates, including existing offline bookings, without changing the meaning of Server preview or normal editing.
Keep reporting warnings, unresolved work and local persistence status separate.
Leave scheduling, general multi-device collaboration, cross-owner moves and overlap editor layout outside this change.

## Decisions

### Separate the two worktrees

1. Implement contract fixtures, server persistence, GraphQL operations and standalone shared activity types on backend first.
   Consume the reviewed catalogue identities and generations from 24d.1c.
   Keep the catalogue planner, Room schema version, queue changes and Android controls with 24d.1d until integration.
2. Integrate through 24d.1d.5 before changing Android, reconcile schema exports and use the next available Room migration.
3. Complete 24c.7e and exercise the same overlapping day in both editors before enabling activity uploads.
   This prerequisite applies only to activity uploads and leaves catalogue delivery independent.

### Reuse the five catalogue stages

| Frontend stage | How 24d.2 extends it |
| --- | --- |
| 24d.1d.1 Identity and association | Use the confirmed origin, owner, dataset and restore identifiers from MyCatalogue and check recording policy through MyWeek. |
| 24d.1d.2 Read-only comparison | Reuse the comparison and preview flow with activity UUIDs, intervals and paired adjustments as activity-specific inputs. |
| 24d.1d.3 Durable delivery | Register activity commands in the existing tracker with their own request codec and receipt checks, retaining logical edit IDs and completed catalogue parts. |
| 24d.1d.4 Bidirectional reconciliation | Reuse dependency checks, review outcomes and correction history while comparing activity values against their own agreed baseline. |
| 24d.1d.5 Sync experience and recovery | Rename **Sync catalogue** to **Sync** when activity sync becomes available and extend the existing summary, optional preview and recovery flow. |

One tap runs the full catalogue pass and eligible activity work.
Keep **Sync catalogue** available until the activity protocol is supported.
With activity writes disabled, permit activity reads, retain outstanding bookings and continue authorised catalogue work.
The optional preview performs no writes and Server refresh remains independent.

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

Validate each page before advancing Room.
Stage remote day values, markers, unresolved dependencies and successor cursor atomically, keeping the agreed comparison base separate from the newest download.
Ignore duplicates, reject gaps and never regress a newer receipt or apply a page to another connection.
On snapshot replacement preserve pending payloads, before images, history and unconfirmed rows.
Resolve missing references against the latest catalogue before exposing a day and treat unexplained absence as unresolved.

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

### Manual pass and recovery

1. Verify continuity through 24d.1d.1 before any dispatch.
   During first association or exceptional recovery, preserve outstanding deliveries and finish the review without uploading.
   During routine sync retry authorised frozen requests through 24d.1d.3 before interpreting later activity downloads.
   Recover the accepted result as the base for any later dependent edit without rewinding a newer downloaded state.
2. Pull the snapshot or bounded pages and compare with local state inside a guarded Room transaction.
   Preserve edits made during network calls and defer replacing an open draft.
   Prevent stale Undo or Redo from overwriting downloaded corrections.
3. Publish needed clients, projects and tickets through 24d.1d before dependent activities.
   Defer catalogue deletions until references have been released.
   Extend the existing logical edit in the 24d.1d.3 tracker with a stable command ID for each outstanding activity part.
   If the ticket succeeded before upgrade, retain its accepted generation and revision and resume only the booking.
   Use the same retry, dependency and counting rules across both command types.
   A catalogue receipt alone cannot retire the activity.
4. Freeze exact requests before sending.
   Only a complete matching accepted receipt acknowledges delivery.
   Record automatic web decisions durably as resolutions, separate from acknowledgements.
   Preserve original and winning values, UUID, date, operation, reason and affected units in inspectable Local history.
   On a frozen conflict recompare and give any surviving replacement a fresh operation UUID linked to the original.
   Keep unresolved structural failures counted and skip only dependent work.
5. Pull a final bounded pass and show delivered, overridden, unresolved and reporting outcomes separately.
   An unchanged repeat creates no operations, history, day revisions or duplicates.

## Risks / Trade-offs

- Full-day history grows with edits.
  Measure snapshot size and page latency using representative history and allow cursor expiry without discarding deletion evidence or receipts.
- Catalogue changes can race activity delivery.
  Recheck generations and ownership at commit and refresh blocked references without silently linking a recreated key.
- Automatic precedence can hide phone input.
  Keep the before and after values accessible after restart and require a deliberate fresh edit to reapply a correction.

## Migration Plan

Apply paired timestamped H2 and PostgreSQL Flyway migrations and verify populated databases, existing receipts and disabled grants.
Upgrade Android additively after 24d.1d.5, preserving unsent edits and isolating legacy simulated deliveries for review.
After 24c.7e, rehearse the shared overlap fixture in both editors with disposable data before granting activity writes explicitly.
Revoke activity writes to stop booking uploads while retaining local work, reads and separately authorised catalogue delivery.
Restore a compatible backup using the existing restore identity rotation if database rollback is necessary.

## Open Questions

No blocking decisions remain.
The proposal assumes a single phone and treats committed server corrections from Wicket, the web editor and imports alike.
