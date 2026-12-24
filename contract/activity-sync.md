# Private activity exchange

Send the exact named GraphQL documents in graphql over the same private mobile POST as MyCatalogue.
MyActivitySnapshot takes no selector and returns all persisted days for the active binding.
MyActivityChanges accepts one opaque cursor and returns at most 50 changed dates in last-change order through a pinned upper bound.
The scalar in each response is a JSON string.
Both return datasetId, restoreId, ownerId, writable, previous (null for snapshot), cursor, more and days.
A day contains date, revision, entries and deleted UUIDs including deletions before this pass.
Each entry contains id, version, origin, project, projectGeneration, nullable start in local seconds, positive seconds, nullable notes, ordered ticketNumbers and matching ticketGenerations.
Resolve these against the associated catalogue and MyWeek booking policy.
Commit each complete page and successor together, retaining the prior cursor on interruption.
An expired cursor requires a new snapshot while a changed identity suspends writes for review.
Never infer a deletion from absence.

ApplyActivityChange takes one JSON string with datasetId, restoreId, ownerId, activityId, generations and edit.
The edit uses DayCommand with the guarded day base, operation UUID, project and ticket revisions.
Supply activityId even for create, where edit.activity is absent.
The backend assigns ANDROID origin only on creation.
Generations maps project codes prefixed with P/ and full ticket numbers prefixed with T/ to their catalogue UUIDs.
Include original and destination references for both sides of a paired change.
Omitted ticketNumbers preserves membership, [] clears it and null fails.
The result repeats datasetId, restoreId, ownerId, operation, activityId and kind with status, revision and current day.
Freeze the request before delivery and retry identical content after an ambiguous reply.
Only accepted with matching identity, target and operation acknowledges delivery.
A conflict or invalid result requires comparison and a new operation UUID for any replacement.

For example, after a lost duration update reply, replay the original receipt before comparing a later web notes correction.
Keep both changes and never replace newer local values with a delayed receipt.
Compare notes, interval, project and ordered membership against the last agreed values independently.
Resolve incompatible changes to the same unit in favour of the changed web value, including deletion against edit in either direction.
Record displaced phone values and preserve unrelated work.
Treat each boundary or transfer as a unit and hold incompatible references for review.
