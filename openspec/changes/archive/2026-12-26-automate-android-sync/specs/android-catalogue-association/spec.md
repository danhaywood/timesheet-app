## MODIFIED Requirements

### Requirement: Protect dataset continuity

Android SHALL distinguish reconnection, first confirmation, review and safe refresh using the shared continuity checks.
It SHALL preserve offline access, prior association, baseline and pending operations on any failed continuity check.
Setup, connection checks, association and recovery SHALL issue no mutations even when write permission is granted.
Only a subsequent manual or automatic sync with verified continuity and current permission for the relevant channel SHALL be eligible to send commands.

#### Scenario: Replace or restore the mini

- **WHEN** the origin, owner or dataset changes even with identical business keys
- **THEN** Android requires reconnection and review and refuses automatic application
- **WHEN** the restore identifier changes or a revision regresses
- **THEN** Android requires fresh comparison and explicit recovery without silently advancing the identity or acknowledging uncertain operations

#### Scenario: Reject unsupported or incomplete catalogue reads

- **WHEN** MyWeek succeeds but MyCatalogue is unavailable, returns errors or omits complete scope
- **THEN** Android offers retry without installing or refreshing from weekly data
- **AND** established offline use and independent week preview remain available

#### Scenario: Resume after a restore

- **WHEN** a changed restore UUID requires explicit review of a new complete snapshot
- **THEN** confirming recovery alone sends nothing and preserves offline edits and uncertain operations
- **AND** commands scoped to the old restore UUID cannot be replayed against the new history

#### Scenario: Background work encounters a changed restore identity

- **WHEN** an automatic pass discovers a changed restore identifier with an uncertain upload
- **THEN** it suspends exchange for review and retains the old operation and offline work
- **AND** no worker confirms recovery or replays that operation under the replacement identity
