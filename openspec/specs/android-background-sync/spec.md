# android-background-sync Specification

## Purpose

Define when Android synchronises catalogue and activity changes, how manual and scheduled requests share an exchange, and how interrupted work resumes safely.

## Requirements

### Requirement: Schedule eligible Android sync

Android SHALL schedule automatic exchange for a connected, associated working installation while preserving unrestricted offline use.
It SHALL never initiate automatic setup, association, recovery or sample data exchange.

#### Scenario: Consolidate committed edits

- **WHEN** Dan commits edits at 09:00:00, 09:00:08 and 09:00:22 while working in Local
- **THEN** the edit trigger schedules one pass due at 09:00:52, subject to connectivity and safe execution
- **AND** committed Undo and Redo restart the same 30-second delay while drafts, failed saves and incoming changes do not

#### Scenario: Leave the app and reconnect

- **WHEN** the app goes into the background with eligible pending work during the delay
- **THEN** Android schedules prompt delivery without requiring the remaining quiet time
- **WHEN** the device restarts offline and connectivity returns
- **THEN** outstanding eligible work resumes without requiring another edit

#### Scenario: Pick up web corrections

- **WHEN** Local opens or resumes with pending work, no successful exchange or a last success over five minutes ago
- **THEN** Android requests sync after Local is available without waiting for a network response to open the timeline
- **AND** a fresh resume with no pending work adds no immediate request
- **AND** approximately hourly background checks remain scheduled even with no pending work

### Requirement: Coordinate manual and automatic delivery

Android SHALL serialize all sync triggers and reuse the verified manual exchange across dates.
It SHALL preserve newer local work, open drafts, navigation and the separate Server preview.

#### Scenario: Manual request and later save

- **WHEN** Dan requests Sync now during the quiet period
- **THEN** an eligible pass starts immediately and a concurrent worker cannot start a second exchange
- **WHEN** another edit commits during delivery
- **THEN** the earlier receipt covers only its frozen parts and any outstanding later edit remains scheduled

#### Scenario: Editor opens during a download

- **WHEN** the selected day is being edited, manipulated, saved or recovered when the response arrives
- **THEN** sync defers any unsafe application without replacing the draft or acknowledging unapplied work
- **AND** after save, cancellation or recovery it reconciles against the latest committed state

### Requirement: Recover interrupted work durably

Android SHALL retain scoped outcomes across restart, fetch the full authorised catalogue and use incremental activity pages after the initial snapshot.
It SHALL preserve the existing comparison, receipt and independent permission rules.

#### Scenario: Recover a lost reply

- **WHEN** a booking upload commits on the server but the reply is lost and the app restarts
- **THEN** transient failures back off and an authorised retry replays the same frozen request before comparing later web corrections
- **AND** no duplicate booking, receipt acknowledgement or pending save is created

#### Scenario: Expired cursor after partial success

- **WHEN** a ticket succeeds but the activity cursor expires and downloading its replacement fails
- **THEN** the catalogue outcome survives without claiming a complete exchange or losing the pending booking
- **AND** a subsequent snapshot preserves pending values and does not resend the accepted ticket

#### Scenario: Independent grants

- **WHEN** activity writes are disabled while catalogue writes remain authorised
- **THEN** safe reads and catalogue uploads continue and pending bookings wait without repeated mutation attempts
- **AND** a subsequent verified grant permits eligible delivery
- **AND** an expired binding suspends affected work and offers reconnection without blocking offline saves
