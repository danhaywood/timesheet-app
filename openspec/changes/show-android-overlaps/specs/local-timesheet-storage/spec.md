## MODIFIED Requirements

### Requirement: Save a complete edit atomically
Every successful creation, range assignment, gap fill, move, resize, shared adjustment, detail change, immediate deletion and individual Undo or Redo step SHALL be committed locally as one transaction.
The app SHALL validate the resulting day against current stored data, preserve identities of surviving entries and reject stale or invalid changes.
Reading a stored day SHALL accept individually valid overlapping bookings with distinct UUIDs and preserve their origins, revisions, tickets and recorded times.
Manual writes SHALL recheck each pair against the current complete day and reject new or increased intersections, including with protected off-grid records.
Only Undo and Redo of retained committed states for the current history SHALL restore a prior clash through local editing.
A process interruption SHALL leave either the old or new complete day.

#### Scenario: Move a shared boundary successfully
- **WHEN** the user changes Alpha 09:00–10:00 and Beta 10:00–11:00 to meet at 10:15 and restarts after saving
- **THEN** the original entries occupy 09:00–10:15 and 10:15–11:00 with no gap, overlap or duplicate

#### Scenario: Roll back a partial write
- **WHEN** a storage error is injected after writing the first side of the boundary move and before writing the second
- **THEN** the displayed and reopened day both show the two original intervals meeting at 10:00
- **AND** the failed change has not replaced any earlier Undo steps

#### Scenario: Reject an outdated edit
- **WHEN** another completed edit changes a neighbour after a preview was calculated
- **THEN** the stale edit cannot overwrite that change and the timeline reloads the committed state

#### Scenario: Ignore unfinished actions
- **WHEN** the user selects a range, cancels a drag, dismisses a draft or attempts an overlap and then restarts
- **THEN** storage contains only previously committed work

#### Scenario: Save several editor fields
- **WHEN** one save changes both endpoints, project and notes and the process restarts
- **THEN** all four changes are present on the same allocation or all four original fields remain if the transaction rolled back

#### Scenario: Recover a lost acknowledgement
- **WHEN** a deletion, Undo or Redo commits but the acknowledgement fails and a subsequent read verifies the intended day
- **THEN** the app publishes the verified history transition exactly once

#### Scenario: Recover a failed Redo
- **WHEN** Redo of a shared adjustment rolls back and verification cannot read the day
- **THEN** both history controls remain disabled until the result is known
- **AND** retrying the read and confirming rollback leaves the original boundary and both stacks intact
- **AND** a successful retry commits both sides once and a restart shows the redone boundary

#### Scenario: Refresh after a conflicting write
- **WHEN** another writer changes the day before Redo can commit
- **THEN** the app preserves the newer work, refreshes the displayed day and clears incompatible history

#### Scenario: Reopen a replicated day

- **WHEN** a stored WEB booking from 04:45–05:30 overlaps an ANDROID booking from 05:00–06:00
- **THEN** loading the day exposes the clash without creating pending work
- **AND** correcting the visible start to 05:15 and restarting retains both UUIDs and origins, the original WEB interval and the reduced overlap

#### Scenario: Restore a committed correction

- **WHEN** the user resolves an overlap, undoes the fix and redoes it
- **THEN** the original intersection and its warning return on Undo and clear on Redo
- **AND** ticket links, origin and pending changes follow the corresponding committed states

#### Scenario: Reject an invalid transaction

- **WHEN** a stale draft or a direct save would increase a pair intersection while changing tickets
- **THEN** the transaction leaves the stored day, tickets, history and pending operations intact
