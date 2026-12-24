# overlap-reporting Specification

## Purpose

Identify overlapping bookings across an owner’s day, show their effect on totals and prevent final reporting of affected work.

## Requirements

### Requirement: Measure overlaps on the complete owner day

Reporting SHALL identify every activity whose half-open timed interval intersects another for the same owner and local date before client, project or inclusion filters.
It SHALL preserve exact booked durations and calculate excess as total timed seconds minus seconds covered by the union of timed intervals.
Duration-only records SHALL contribute to booked totals without contributing intervals.

#### Scenario: Distinguish adjacency from overlap

- **WHEN** Dan has 09:00–10:00 and 09:30–10:30 on separate projects
- **THEN** provisional day totals show 120 booked minutes, 90 distinct minutes and 30 excess minutes and identify both bookings
- **AND** a booking starting at 10:30, another owner's booking or the same times on a different date create no further clash

#### Scenario: Measure three simultaneous bookings

- **WHEN** three distinct activities each run from 09:00 to 10:00 for the same owner and date
- **THEN** all three are flagged with 180 booked minutes, 60 distinct minutes and 120 excess minutes

#### Scenario: Sum duration-only work

- **WHEN** Seb records two separate one-hour bookings on a date
- **THEN** they contribute two booked hours and no overlap warning or invented placement

### Requirement: Block final reporting only for affected work

Provisional reports SHALL warn on affected activities without redistributing or removing booked time.
The backend SHALL check current owner-day data at finalisation and block any report containing a clashing activity or an unresolved required ticket allocation.
Reporting issues SHALL remain independent of sync delivery status.

#### Scenario: Filter across a hidden clash

- **WHEN** a selected client booking overlaps excluded work outside the caller's visible project scope
- **THEN** the provisional report warns against the visible booking without disclosing protected details and finalisation fails
- **AND** a report containing only unaffected, ticket-ready work can proceed

#### Scenario: Recompute after correction

- **WHEN** a replicated clash is fully acknowledged and the user corrects the times but a DSP booking still lacks a single ticket
- **THEN** zero pending edits are possible while a reporting warning remains
- **AND** correcting the time clears only the overlap warning and finalisation succeeds once ticket readiness also holds
