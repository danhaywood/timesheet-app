## ADDED Requirements

### Requirement: Owner-scoped mobile connection

Android SHALL support connection settings, sign-in and logout through the 24c.6 mobile contract.
It SHALL allow only Dan’s approved weekly read and catalogue during an authenticated session and SHALL keep offline editing available without sign-in.

#### Scenario: Connect and select a week

- **WHEN** Dan signs in and selects a date
- **THEN** Android requests the week beginning on the corresponding Monday using Dan’s independently authenticated identity
- **AND** the preview offers no owner switch, timesheet mutation or upload

#### Scenario: End a session

- **WHEN** the user signs out, changes servers or receives an expiry or revocation response
- **THEN** local session access and displayed remote data are cleared and late replies cannot restore them
- **AND** a failed remote logout is reported without blocking local work

### Requirement: Complete read-only server preview

Android SHALL present only a validated complete response for the current selection in a separate read-only view.
Reads SHALL leave the local catalogue, timeline, totals, drafts, history and pending operations unchanged.

#### Scenario: Inspect booked and empty dates

- **WHEN** the selected week contains absent days, a known empty day, timed and unscheduled work
- **THEN** the view accounts for all seven dates and distinguishes absent and empty dates
- **AND** it preserves exact durations, early bookings, the original date for a midnight end, notes, readiness, link amounts, ordered aliases and nullable client ticket prefixes
- **AND** existing ticket numbers such as 001 and WI#001 remain distinct

#### Scenario: Reject a failed or incompatible read

- **WHEN** the network fails or a response is partial, malformed, for another owner or week, or unsupported by Android
- **THEN** no part of that response appears and the user can retry or return to offline work
- **AND** the existing local changes and pending count survive

#### Scenario: Switch weeks during loading

- **WHEN** a previous request completes after a newer week has been selected
- **THEN** its success or error cannot replace the current request state

### Requirement: Explicit identity review

Android SHALL distinguish confirmed associations, candidates, ambiguous matches, unsupported records and unmatched local work.
It SHALL keep confirmed associations separate from live server bases and queue payloads until reconciliation.

#### Scenario: Confirm starter records

- **WHEN** Dan confirms compatible DSP and TDA1 starter records with different phone and server UUIDs
- **THEN** a subsequent preview for the same server and owner recognises those stable identities even after restart
- **AND** no local records are replaced, duplicated or queued and the decisions do not apply to another server or owner

#### Scenario: Review conflicting or stale matches

- **WHEN** a proposed match is ambiguous, has incompatible client ownership, is already assigned elsewhere or changes during review
- **THEN** Android explains the issue and prevents automatic association or stale confirmation

#### Scenario: Review existing work alongside pending edits

- **WHEN** a phone contains work predating edit tracking, queued edits and a pending deletion
- **THEN** the comparison separates existing records from pending effects without duplicating proposed work
- **AND** a missing remote record or retired project alone causes no inferred deletion, acknowledgement or upload
