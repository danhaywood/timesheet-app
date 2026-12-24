# Timesheet sync

The [weekly exchange](week.md) defines the common representation for Android and Compose Web.
The [application query and schema](graphql/README.md) provide the reviewed inputs for generated read models.
The [typed GraphQL trial](graphql-trial/README.md) evaluates generated Kotlin reads and mutation receipts.

## Weekly reference checks and transport trials

Run `mvn -B clean verify` here with Maven and JDK 21.
The test suite uses synthetic data and temporary loopback HTTP servers.
It needs neither a phone nor a running backend.
Inspect [a sample week](src/test/resources/dan.json), its [JSON Schema](src/test/resources/week.schema.json), the [GraphQL schema](src/test/resources/trial.graphqls) and the [trial results](trial.md).
The tests regenerate both HTTP traces in target/.

## Transport decision

Use Causeway GraphQL Simple for Android sync, following the [built-in viewer comparison](causeway-trial.md).
On Causeway 4.0.0-M2 use the simple query root in SIMPLE_AND_RICH and the generated mutation types.
Expose a transactional sync action with revision checks and operation receipts before enabling mobile writes.

## Scope and wire values

The [private mobile read](graphql/README.md#private-mobile-read) uses Dan’s stable Tailscale email address.
Reject any other owner before returning data, applying commands or looking up receipts and cursors.
Exclude subcontractor time, drafts and voice estimates.
Expose only authorised catalogue data.
Keep one day per owner and ISO local date, even for competing first writes.
Keep UUIDs for activities, operations and the browser owner selector.
Identify days by owner and local date and track persisted state separately from revision.
Keep independent catalogue and activity revisions and count duration once in integer seconds.
Dan books multiples of 0.25 and starts on quarter-hour wall-clock minutes.
Dan and Andi always record times and Seb always records duration only.
An exclusive end of 86400 belongs to the recorded day.
Preserve unscheduled and off-screen entries and never convert through UTC.
Omit the legacy backend activity archive flag and retain the booking.

## Operations

| Operation | Inputs and effects |
| --- | --- |
| Snapshot | Return the complete authorised base and a cursor from the same consistent read. |
| Changes | Take the opaque session cursor and page size and return ordered upserts and deletion markers with a successor cursor. |
| Save client | Supply clientCode, revision, name, nullable ticketPrefix and totals preference. |
| Save project | Supply projectCode, revision, permanent clientCode, name, aliases, description, colour, palette position and active flag. |
| Save ticket | Supply ticketNumber, revision, permanent clientCode, optional title and description. |
| Edit day | Supply operation UUID, date, base day revision and affected activity IDs with patches or explicit deletions. |
| Boundary | Supply operation UUID, date, base revision, adjacent left and right IDs and new boundary in local seconds. |
| Transfer | Supply operation UUID, date, base revision, ticketNumber and both activity UUIDs and revisions. |

Send every write with a fresh operation UUID and expected revisions of affected dependencies.
Include `ticketPrefix` on client reads and changes, including the first Android catalogue download in 24c.
Omission on a patch preserves the setting, explicit null clears it and nonblank prefixes use trimmed uppercase text up to 254 characters.
DSP starts with `WI#`.
Expand unprefixed ASCII digits at interactive entry before lookup and submission, preserving leading zeros and enforcing 255 characters after expansion.
Treat wire numbers as complete, including imported bare numbers and retries after configuration changes.

Resolve clients before projects and tickets and use immutable codes even after renames or retirement.
Use the [starter catalogue](identity/starters.tsv) on fresh installations.
Keep the original client of every project and ticket.
Ticket numbers are globally unique after trimming and locale-independent uppercasing.
Preserve leading zeros and reject commas.
Map title to Causeway summary independently of notes.
Omit ticketNumbers to keep existing membership, supply an empty list to clear it or supply the complete replacement.
A transfer requires the same day and client and a distinct destination without that ticket.
Recompute readiness on both sides without moving time.
DSP requires exactly one number for reporting and permits several during capture.

## Commit and recovery

Validate changed rows against retained base values and recheck dependencies and the entire resulting day at commit.
Reapply a stale command only when touched inputs are unchanged and all invariants still hold.
Allow touching intervals and retain intersecting activities from independent sources during replication.
Reject new or increased clashes during manual editing.
Reject duplicate ticket numbers, cross-client references and nonpositive durations on all paths.
Commit all affected rows, a single day revision advance and the receipt atomically.
A conflict returns the attempted edit, base and current state including blocking intervals for resolution.
Freeze the conflict receipt just like an acknowledgement and require a new operation UUID for corrections.
The browser keeps it pending until explicit acceptance or replacement against current revisions.
For [mobile activity sync](activity-sync.md), record automatic web precedence for incompatible concurrent corrections, including delete versus edit in either direction.
Keep structurally unsafe edits pending for review.
The HTTP trial projects only the status and revision for conflicts.
Reject invalid input, unauthorised scope and operation ID reuse with changed content without applying any part.

Store the edit in the same durable local transaction as its effects.
Count surviving operations across dates, including deletions and conflicts, once per user action.
Coalesce consecutive unsent replacements on the same targets with no intervening dependency.
Cancel an unsent create followed by its inverse.
Undo restores the previous unsent state and Redo reapplies it.
After dispatch, queue compensation behind the frozen original.
Retry the identical request until a complete matching ACK arrives.
Check the owner-scoped receipt before stale revisions and return the original receipt on replay.
Neither partial data, HTTP success, a matching download nor a repeated acknowledgement clears another operation.

Pin a high-water mark before the first page and store each complete page and successor cursor together.
On interruption replay from the last committed cursor.
Start a new pass for later writes.
On expiry replace only the downloaded base from a fresh snapshot and replay outstanding edits with their original identities.
Retain receipts across snapshot resets and never roll a newer base back on delayed acknowledgement.

## Limits

The Kotlin examples model transactions with in-memory state and simulate restart by reopening saved operations.
They exercise selected exchanges and use fixed authorised fixtures.
Production authorisation, transaction isolation, storage durability, retention policy, migrations and network scheduling still need integration tests.

See the [mobile catalogue protocol](catalogue.md) for conditional catalogue writes, dataset continuity and recovery.
