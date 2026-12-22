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

Authenticate first and bind the session to Dan’s owner UUID for mobile.
Reject any other owner before returning data, applying commands or looking up receipts and cursors.
Exclude subcontractor time, drafts and voice estimates.
Expose only authorised catalogue data.
Keep one day per owner and ISO local date, even for competing first writes.
Use UUIDs for all record, link and operation IDs and nonnegative optimistic revisions starting at zero for an empty day.
Keep versions of clients, projects, tickets and links independent of the day revision.
Use integer seconds for weekly starts, durations and allocated time.
Dan books multiples of 0.25 and starts on quarter-hour wall-clock minutes, or null for unscheduled work.
An exclusive end of 86400 belongs to the recorded day.
Preserve unscheduled and off-screen entries and never convert through UTC.
Omit the legacy backend activity archive flag and retain the booking.

## Operations

| Operation | Inputs and effects |
| --- | --- |
| Snapshot | Return the complete authorised base and a cursor from the same consistent read. |
| Changes | Take the opaque session cursor and page size and return ordered upserts and deletion markers with a successor cursor. |
| Save client | Supply UUID, base revision, name, nullable ticketPrefix and totals preference and preserve identity through renames. |
| Save project | Supply UUID, revision, permanent client UUID, name, aliases, description, colour, palette position and active flag. |
| Save ticket | Supply UUID, revision, client, textual number, optional title and description. |
| Edit day | Supply operation UUID, date, base day revision and affected activity IDs with patches or explicit deletions. |
| Boundary | Supply operation UUID, date, base revision, adjacent left and right IDs and new boundary in local seconds. |
| Transfer | Supply operation UUID, date, base revision, link UUID, source and destination activity IDs. |

Send every write with a fresh operation UUID and expected revisions of affected dependencies.
Include `ticketPrefix` on client reads and changes, including the first Android catalogue download in 24c.
Omission on a patch preserves the setting, explicit null clears it and nonblank prefixes use trimmed uppercase text up to 254 characters.
DSP starts with `WI#`.
Expand unprefixed ASCII digits at interactive entry before lookup and submission, preserving leading zeros and enforcing 255 characters after expansion.
Treat wire numbers as complete, including imported bare numbers and retries after configuration changes.

Resolve clients before projects and tickets and resolve both before attaching links.
Persist starter aliases using trusted fixture keys or confirm legacy candidates using globally unique names after trimming, collapsing whitespace and ignoring case.
Check permanent client identity before binding a project.
Block ambiguous matches and incompatible attributes for explicit resolution.
Retiring a project hides it from the palette and preserves its position, links and totals.
Reject client replacement even for unused projects.
Match ticket numbers by canonical client and trimmed locale-independent uppercase text, preserving leading zeros and punctuation.
Return the canonical UUID on compatible concurrent creation and report conflicting details or multiple existing matches.
Map title to Causeway summary independently of notes.
Omitted patch fields preserve values, explicit null clears a nullable field and a supplied links array replaces membership.
An empty list detaches all tickets while retaining time.
New links start unallocated and retained links keep their UUID and amount.
Create new tickets and attach them within the same logical save.
A transfer preserves link identity and amount and requires the same day and client and a distinct destination without that ticket.
Recompute readiness on both sides.
DSP requires positive quarter-hour amounts summing exactly to Dan’s duration for export only.

## Commit and recovery

Validate changed rows against retained base values and recheck dependencies and the entire resulting day at commit.
Reapply a stale command only when touched inputs are unchanged and all invariants still hold.
Allow touching intervals and reject overlaps, duplicate links, cross-client references and nonpositive durations.
Commit all affected rows, a single day revision advance and the receipt atomically.
A conflict returns the attempted edit, base and current state including blocking intervals for resolution.
Freeze the conflict receipt just like an acknowledgement and require a new operation UUID for corrections.
Keep it pending until explicit acceptance of the server version or replacement with a corrected operation against current revisions.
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

## Before enabling live sync

Android must retain the original client on existing projects.
Causeway must retire its activity archive action and resolve any ambiguous case variants in its ticket catalogue.
The current WorkingDay transfer calls Activity.attach and creates a fresh link UUID.
Preserve the source link UUID during transfer or provide a stable external identity before exposing this operation to mobile clients.

## Limits

The Kotlin examples model transactions with in-memory state and simulate restart by reopening saved operations.
They exercise selected exchanges and use fixed authorised fixtures.
Production authorisation, transaction isolation, storage durability, retention policy, migrations and network scheduling still need integration tests.
