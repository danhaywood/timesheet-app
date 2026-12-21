# Weekly exchange v2

Use [the week schema](src/test/resources/week-v2.schema.json) with one authenticated owner per response.
[Dan](src/test/resources/dan.json) is the mobile scope.
[Andi](src/test/resources/andi.json) and [Seb](src/test/resources/seb.json) exercise separate web selections.
The server selects authorised clients and bookings before serialising, even when owners share a project.
The reference checks use synthetic access lists.
Run `mvn -B clean verify` from this directory on JDK 21.

## Field mapping

| Weekly JSON | Android / Room | Causeway | Connected Web | v1 |
| --- | --- | --- | --- | --- |
| owner | implicit Dan | TimesheetOwner | selected owner and step | owner UUID |
| clients | Client, included and prefix | Client with ticket policy | embedded client fields | itemised flag in examples |
| projects | ProjectRow, ARGB and AliasRow | Project with RGB and comma-separated aliases | Palette | position and active in examples |
| tickets | title and description | summary and description | WorkItem summary | ticket details in catalogue |
| days | rows grouped by date | WorkingDay | Day | dated activities |
| activities | Allocation, description and minute bounds | Activity, notes and duration | Entry with seconds | start minute and decimal hours |
| links | LinkRow without amount | ActivityTicket | Link | ticket UUID and decimal hours |

All fields are required in a read, including nullable fields.
Reject unknown schema versions and incomplete references.
Use canonical UUID strings and independent nonnegative revisions for persisted records.
Each Monday through Sunday appears once.
An absent day has null ID, zero revision and no activities.
Identify days by owner and local date even when created independently.
Keep unscheduled, off-screen and formerly archived activities without exposing an archive flag.
Retain source data that a local row cannot express until the client supports it.

## Values and identity

Use integer wall-clock seconds since local midnight, null for unscheduled starts and positive durations in owner increments.
An exclusive end of 86400 stays on that date.
Whole-minute mode uses 60 seconds and decimal-hour mode uses the configured step.
Convert Dan’s [v1 day](src/test/resources/example.json) starts by multiplying by 60 and exact decimal hours by 3600, including nullable link amounts.
Reverse only exact conversions for Dan, preserving IDs, notes and revisions shared with v1.
The v1 day has no day ID or activity revision, so an authoritative source must supply those for v2.
Keep the v1 day schema and transport trials separate from the new weekly representation.

Include authorised clients without projects and inactive projects with their original position and permanent client.
Use opaque RGB hex, ordered alias strings and a separate nullable project description.
Match independent starter IDs only after confirming unique normalised names and the mapped client.
Block ambiguous or incompatible mappings.
Ticket identity uses client ID and trimmed locale-independent uppercase number.
Expand an optional prefix once on interactive ASCII digits and enforce the 255-character limit after expansion.
Wire numbers are complete, including leading zeros.
Preserve ticket summary and description independently of activity notes.

## Corrections

Omitted patch fields retain their values, explicit null clears notes and an empty link array removes membership.
Retain surviving link IDs and amounts when correcting an activity’s project.
Reject incompatible clients and duplicate tickets atomically.
A transfer within one day retains link identity and amount, advances the day once and rechecks both activities.
Optional work is ready without allocations.
Itemised work needs positive allocations summing to its duration for export, while incomplete work can still be saved.
Check references across all server days before deleting a ticket and protect local drafts and undo and redo history separately.
A single week cannot establish global non-use.
