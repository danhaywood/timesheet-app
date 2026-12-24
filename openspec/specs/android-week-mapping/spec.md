# Android weekly mapping

## Purpose

Map validated weekly responses into isolated Android records while protecting local work.
## Requirements
### Requirement: Isolated weekly mapping

Android SHALL validate original response bytes through the shared week request for the expected Dan identity and Monday before exposing any mapped data.
Mapping SHALL preserve all selected values, persistence flags, client and project codes, recordsTimes, activity UUIDs, immutable origins, intersecting intervals and ticket number lists without modifying the local catalogue, days, history or pending operations.

#### Scenario: Inspect Dan's week offline

- **WHEN** the repository maps the Dan fixture with pending local edits
- **THEN** it returns seven dates with six absent days and the complete Sunday including a timed 04:00 booking and the final slot
- **AND** ordered aliases, nullable prefixes and descriptions, exact revisions, project codes and the distinct ticket numbers "001" and "WI#001" survive
- **AND** no local edit, total or queue entry changes and no network call occurs

#### Scenario: Reject incompatible input

- **WHEN** a response includes GraphQL errors, missing fields, another owner, a different week, an unsupported time increment, a false recordsTimes value for Dan, a missing start or an unknown origin
- **THEN** Android returns a failure without exposing a partial preview or changing local state

#### Scenario: Map both sides of a clash

- **WHEN** the authorised week contains intersecting WEB and ANDROID bookings
- **THEN** the mapped day preserves both UUIDs, origins and exact intervals without touching local work
