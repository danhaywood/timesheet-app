# Shared weekly Kotlin models

## Purpose

Share generated Apollo weekly reads, validation and explicit Save codecs between Android and Compose Web.
## Requirements
### Requirement: Typed weekly exchange

The shared library SHALL generate Apollo Kotlin models offline from the reviewed application schema and named week query.
It SHALL decode GraphQL responses on JVM and WasmJS with identical semantics for nullable values, ordering, catalogue codes, persisted flags, activity UUIDs, ticket number lists and exact integers.

#### Scenario: Generate without a running backend

- **WHEN** a clean build uses the checked-in schema and operation with cached dependencies
- **THEN** both targets compile generated models and the emitted requests match the application-approved operation name, parsed document and typed variables for each owner
- **AND** a changed selection, extra variable, changed variable type or document exceeding 4096 characters fails verification even when the generated code compiles

#### Scenario: Decode each owner

- **WHEN** both runtimes decode the checked-in Dan, Seb and Andi responses
- **THEN** the resulting weeks agree with the canonical fixtures including ordered project alias values
- **AND** bare "001" stays distinct from "WI#001" and null starts and empty ticket lists remain explicit

#### Scenario: Preserve precision

- **WHEN** a valid response carries a revision of 9007199254740993
- **THEN** both runtimes decode exactly that revision from the original bytes

#### Scenario: Reject partial reads

- **WHEN** a response contains GraphQL errors alongside data, an omitted selected field, a missing required collection, a null row or an invalid duration
- **THEN** validation returns no partial week

### Requirement: Common weekly validation

The library SHALL check a requested owner and Monday, seven consecutive local dates, absent day rules, catalogue identities, references, compatible clients, revisions, recordsTimes, activity origin, time placement and ticket readiness against the weekly contract.
Validation SHALL run consistently across targets without application storage, network access or hard-coded fixture identities.

#### Scenario: Reject a mismatched week

- **WHEN** the requested owner or Monday differs from the response, a date repeats or an absent day contains activities
- **THEN** validation rejects the week

#### Scenario: Reject inconsistent identities

- **WHEN** an activity UUID, catalogue key or membership repeats, a project reference is unresolved, a revision is negative or a ticket belongs to another client
- **THEN** validation rejects the week without discarding individual records

#### Scenario: Preserve valid time and incomplete membership

- **WHEN** Dan’s final interval ends at 86400, Andi has 1680 seconds of timed work or Seb has an unscheduled half hour with two DSP tickets
- **THEN** the respective weeks remain valid and Seb’s activity remains incomplete for export
- **AND** midnight overflow, invalid increment or inconsistent readiness flag fails validation

#### Scenario: Validate placement and origin before returning a week

- **WHEN** two distinct bookings share a start with different origins in a timed week
- **THEN** both Kotlin targets retain both bookings and their exact origins
- **AND** either target rejects the full week for a missing policy, missing or unknown origin, unplaced timed activity or placed duration-only activity

### Requirement: Explicit write representations

The library SHALL provide explicit DayEdits Save command, patch, conflict and receipt codecs preserving operation identity and distinguishing omitted ticketNumbers from an explicit replacement list.

#### Scenario: Preserve editing intent

- **WHEN** the client clears notes with null and omits ticket membership
- **THEN** the command retains the base revisions and leaves membership untouched
- **AND** explicitly sending an empty list requests removal of all links

#### Scenario: Verify an acknowledgement

- **WHEN** a command is retried after losing the reply
- **THEN** the original command and UUID are reused and only a complete accepted result with a matching operation UUID and nonnegative revision acknowledges it
- **AND** a conflict preserves the attempted and current values for resolution
- **AND** invalid results, partial replies and GraphQL errors leave the operation unacknowledged

### Requirement: Explicit correction dependencies

The shared Save codec SHALL preserve original project and ticket dependencies, destination project code, both activity UUIDs and revisions and the transferred ticket number in commands and attempted conflict values on JVM and WasmJS.

#### Scenario: Restore a transfer

- **WHEN** a saved transfer command is restored and its conflict decoded
- **THEN** the operation, source and destination activities, ticket number and original revisions survive unchanged

#### Scenario: Retain existing commands

- **WHEN** a previously encoded notes correction with null notes and omitted membership is restored
- **THEN** retry preserves the original input without adding project changes, transfers or membership changes

### Requirement: Generated owner-bound weekly read

The shared library SHALL generate MyWeek from the reviewed schema and provide a validated read for a local Monday without requiring an owner selector.
MyWeek and TypedWeek SHALL expose the same validated weekly values on JVM and WasmJS.
The browser SHALL retain its explicit owner check.

#### Scenario: Match the approved mobile request

- **WHEN** the library requests the week beginning 2026-12-14
- **THEN** the generated MyWeek document and variable types match the approved fixture and only monday is sent as a variable
- **AND** the operation fits the existing 4096 character document limit

#### Scenario: Decode a first week

- **WHEN** the approved endpoint returns Dan’s valid week without any previously known owner
- **THEN** both runtimes accept the same owner UUID, seven local dates, persistence flags, client and project codes, activity UUIDs and ordered ticket numbers as the equivalent TypedWeek response
- **AND** the revision 9007199254740993 and a two-ticket hour of 3600 seconds survive exactly

#### Scenario: Fail without publishing a partial week

- **WHEN** either runtime receives GraphQL errors, missing selected fields, invalid references, a different Monday or an owner inconsistent with previously bound references
- **THEN** decoding fails without publishing a week or substituting an empty result
- **AND** the existing TypedWeek decoder still rejects a different owner even on the first browser read
