# Weekly exchange

Use [the week schema](src/test/resources/week.schema.json) with one authenticated owner per response.
[Dan](src/test/resources/dan.json) is the mobile scope.
[Andi](src/test/resources/andi.json) and [Seb](src/test/resources/seb.json) exercise separate web selections.
The server selects authorised clients and bookings before serialising, even when owners share a project.
The reference checks use synthetic access lists.
Run `mvn -B clean verify` from this directory on JDK 21.

## Field mapping

| Weekly JSON | Android / Room | Causeway | Connected Web |
| --- | --- | --- | --- |
| owner | implicit Dan | TimesheetOwner | selected owner and step |
| clients | Client, included and prefix | Client with ticket policy | embedded client fields |
| projects | ProjectRow, ARGB and AliasRow | Project with RGB and comma-separated aliases | Palette |
| tickets | title and description | summary and description | WorkItem summary |
| days | rows grouped by date | WorkingDay | Day |
| activities | Allocation, description and minute bounds | Activity, notes and duration | Entry with seconds |
| ticketNumbers | AllocationRow canonical text | Activity canonical text | List of complete numbers |

All fields are required in a read, including nullable fields.
Reject schema version markers and incomplete references.
Use UUIDs for activities and the browser owner selector and nonnegative revisions for persisted records.
Each Monday through Sunday appears once.
An absent day has persisted=false, zero revision and no activities.
Identify days by owner and local date even when created independently.
Keep unscheduled, off-screen and formerly archived activities without exposing an archive flag.
Retain source data that a local row cannot express until the client supports it.

## Values and identity

Require owner recordsTimes independently of precision.
Dan and Andi require integer local start seconds and Seb requires a null start.
Keep positive durations in owner increments and immutable activity origin (ANDROID, WEB or IMPORT).
Preserve intersecting bookings with distinct UUIDs on reads and replication.
Interactive changes cannot increase any pairwise intersection.
The ready field measures ticket readiness only.
Check overlaps on the full owner day before final reporting.
An exclusive end of 86400 stays on that date.
Whole-minute mode uses 60 seconds and decimal-hour mode uses the configured step.

Include authorised clients without projects and inactive projects with their original position and permanent client.
Use opaque RGB hex, ordered alias strings and a separate nullable project description.
Use immutable clientCode and projectCode values from the [starter catalogue](identity/starters.tsv).
A globally unique ticketNumber belongs to one client.
Store complete, comma-free uppercase numbers once each in selection order.
Expand an optional prefix once on interactive ASCII digits and enforce the 255-character limit after expansion.
Wire numbers are complete, including leading zeros.
Preserve ticket summary and description independently of activity notes.

## Corrections

Omitted patch fields retain their values, explicit null clears notes and an empty ticketNumbers array removes membership.
A supplied list replaces the complete membership and null is invalid.
Reject incompatible clients and duplicate tickets atomically.
A transfer checks both activity revisions and advances the day once without moving time.
Optional work is ready without tickets.
Itemised work needs one number for reporting and can be saved with any number of tickets.
Check references across all server days before deleting a ticket and protect local drafts and undo and redo history separately.
A single week cannot establish global non-use.
