## MODIFIED Requirements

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
