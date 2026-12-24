# Mobile activity sync

## Purpose

Define how the backend shares a bound owner’s activity history, applies day edits safely and handles retries after a lost reply.

## Requirements

### Requirement: Resumable owner history

The backend SHALL provide a consistent complete snapshot with an aligned cursor and ordered, bounded pages of changed days and explicit deletions from all write paths.
Each page SHALL respect a fixed upper bound and preserve atomic adjustments.

#### Scenario: Concurrent changes across pages

- **WHEN** a browser correction, Wicket deletion of the last activity on a day and an import commit before the bound and a mobile write commits afterwards
- **THEN** the current pass includes the first three effects including the deleted UUID and the next pass includes the mobile write
- **AND** no other owner's bookings appear

### Requirement: Guarded replication and receipts

The server SHALL commit a logical day command, changed rows, one day revision advance, journal effects and durable accepted receipt atomically.
It SHALL validate current owner rules, immutable identity and origin, affected revisions and dependency generations while allowing distinct replicated overlaps.
It SHALL freeze deterministic conflicts and rejections and replay the original outcome only for identical content in the authorised scope.

#### Scenario: Lost reply followed by correction

- **WHEN** an upload commits, its reply is lost, a web operator edits the same booking and the phone retries after restart
- **THEN** the server returns the original receipt without another write and preserves the later correction
- **AND** changed content under the same operation UUID fails

#### Scenario: Concurrent or failed delivery

- **WHEN** identical requests race or receipt storage fails during a paired adjustment
- **THEN** at most one result commits and a failed transaction leaves neither half, journal entry nor receipt
- **AND** a corrected frozen conflict requires a new operation identity

#### Scenario: Preserve domain constraints

- **WHEN** an edit changes origin, violates owner increments or placement, crosses a day boundary or transfers a ticket to an incompatible destination
- **THEN** the whole command fails without altering the day
- **AND** normal manual editing continues to reject newly introduced or increased clashes

### Requirement: Activity upload readiness

The deployment SHALL enable activity uploads only after completing web overlap editing in 24c.7e and exercising both editors against shared overlapping fixtures.
Catalogue uploads SHALL remain independent of this prerequisite.

#### Scenario: Verify readiness before granting activity writes

- **WHEN** the operator prepares to enable activity uploads
- **THEN** both editors must have demonstrated that the same overlapping bookings can be inspected and corrected independently while preserving identity and origin
- **AND** an existing catalogue grant alone cannot enable activity uploads
