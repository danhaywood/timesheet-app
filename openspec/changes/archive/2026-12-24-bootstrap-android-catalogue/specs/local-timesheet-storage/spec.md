## MODIFIED Requirements

### Requirement: Initialise durable local records
After setup or migration the app SHALL store clients, projects and allocations offline without requiring continued connectivity or authentication.
Clients and projects SHALL use immutable codes and each allocation SHALL retain its client-generated activity UUID independent of display name, position and time.
An allocation SHALL reference an existing project and retain its description.
Local creation SHALL record ANDROID origin and retain it with the activity UUID across edits, Undo, Redo and restarts.

#### Scenario: Install the verified catalogue

- **WHEN** the user confirms a valid server catalogue with no active projects
- **THEN** Android preserves the supplied catalogue without inserting default projects or sample allocations
- **AND** local catalogue maintenance is available offline

#### Scenario: Reopen an edited entry
- **WHEN** the user has Alpha and Beta assigned to DSP and creates an Alpha entry at 09:00, extends it to 10:00, changes its project to Beta and description to Review, waits for save and restarts on the same date
- **THEN** the same allocation UUID appears once at 09:00–10:00 with description Review and the original Beta project code
- **AND** both project codes remain unchanged

#### Scenario: Reopen an intentionally empty day
- **WHEN** the only entry is deleted and the user restarts after the deletion is saved
- **THEN** the day remains empty and the projects remain available

### Requirement: Upgrade existing project records
Android SHALL preserve pre-bootstrap installations as usable offline stores without claiming a verified baseline or inserting missing starter records.
Connection SHALL indicate that these stores have no shared baseline.
The app SHALL preserve existing names, codes, positions, assignments and settings across restarts of the current schema.

#### Scenario: Protect an existing installation

- **WHEN** an existing version 14 store upgrades with a saved binding and pending edits
- **THEN** offline working data and pending identities survive without a new baseline or automatic connection request

#### Scenario: Reopen a populated installation
- **WHEN** a version 12 installation with different project names and codes upgrades and restarts
- **THEN** codes, stored names, bookings, ticket numbers, server references and pending payloads survive without duplicate starters

### Requirement: Preserve existing catalogue data during alignment

The sample and durable stores SHALL enforce the same client ownership and catalogue checks against current records before committing a write.
The app SHALL preserve existing identifiers, assignments, client names, aliases, inactive status, palette order, settings, details, links, bookings and totals when opening existing data.
Fresh installations SHALL preserve supplied business codes exactly, including BA-CM (MNT) and BA_CM (ADM) when present.

#### Scenario: Reject an invalid direct write
- **WHEN** a caller bypasses the form and submits a duplicate canonical project code or an overlong new client name
- **THEN** the store rejects the write without publishing partial state
