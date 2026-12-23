## ADDED Requirements

### Requirement: Validated connected reads

The connected editor SHALL obtain owner choices independently and display only a complete shared Apollo week for the current request.

#### Scenario: Select a week

- **WHEN** the editor opens with an authorised preference or the operator switches owners
- **THEN** it loads the chosen owner's Monday through Sunday including unscheduled work and empty dates
- **AND** an empty owner list clears private data and prevents a weekly request

#### Scenario: Reject unusable results

- **WHEN** a reply contains GraphQL errors, omits a selected field or differs from the requested owner or Monday
- **THEN** the editor offers retry without publishing any part of that result
- **AND** a delayed discovery or week reply cannot override a later selection

#### Scenario: Preserve an exact revision

- **WHEN** a valid response contains day revision 9007199254740993
- **THEN** the draft and encoded Save retain that exact integer

### Requirement: Connected editing intent

The editor SHALL retain the original comparison data and use explicit commands and results for corrections, transfers, retries and conflict resolution.

#### Scenario: Correct a project or transfer a link

- **WHEN** the operator selects a replacement project or explicitly moves a link to another activity on the same day
- **THEN** the editor submits one command with the affected original dependencies and reloads both affected views after acceptance
- **AND** a rejected change retains the draft for correction

#### Scenario: Retry and resolve

- **WHEN** a save reply is lost or incomplete
- **THEN** retry resends the identical command and operation UUID
- **AND** a conflict shows base, attempted and current values and preserves the draft until discard or correction against refreshed data with a new UUID
