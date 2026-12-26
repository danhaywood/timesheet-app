# Android catalogue association

## Purpose

Link an existing Android catalogue to a verified server dataset while preserving offline work and unresolved records.
## Requirements
### Requirement: Associate a previously installed catalogue explicitly

Android SHALL preserve existing Room data across upgrade and require explicit confirmation before associating a previously installed baseline with a dataset.
It SHALL compare the complete agreed values, revisions, ownership and available generation evidence against a verified ALL_CATALOGUE snapshot.
Association SHALL persist the origin, owner, dataset, restore identity, eligible generations and outstanding exceptions atomically without changing working records, agreed field values or queued operations.

#### Scenario: Upgrade the Pixel in place

- **WHEN** an installed 24d.1b phone starts offline and later requests Sync with a verified connection
- **THEN** Local opens immediately and only the explicit sync starts a download
- **AND** review shows the origin, owner, match count, discrepancies and any uncertainty about the historical address
- **AND** confirmation associates verified references without automatically applying edits or uploading

#### Scenario: Review an absent project

- **WHEN** BA-M-ESTUIX is in the installed baseline but absent from the download
- **THEN** the review identifies the missing project and requires acknowledgement before confirming the remaining matches
- **AND** the project, bookings and prior baseline survive confirmation, restart and repeated refresh with no invented generation or deletion

#### Scenario: Discard a stale review

- **WHEN** the user cancels, disconnects, rebinds, restarts the process or changes compared local data before confirmation
- **THEN** the stale candidate cannot commit and a new explicit check is required
- **AND** rotation alone preserves the review and confirmation requires no further request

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

### Requirement: Preserve record generations through refresh

Android SHALL distinguish a live generation from prior generations and retain ordered deletion evidence separately.
It SHALL preserve unresolved references and block ambiguous dependants while allowing independent safe refreshes on a verified dataset.

#### Scenario: Reuse a ticket number

- **WHEN** a previously agreed ticket has a matching deletion marker and the same number now identifies another generation at revision zero
- **THEN** existing links and pending work remain attached to the original local ticket
- **AND** Android reports the replacement for review and can still import an unrelated new project

#### Scenario: Protect an offline edit during first comparison

- **WHEN** an edited project lacks trustworthy generation evidence or a pending deletion collides with a live record
- **THEN** confirmation retains the original reference, local intent and operation identity as unresolved
- **AND** matching field values alone cannot count as a delivery receipt
