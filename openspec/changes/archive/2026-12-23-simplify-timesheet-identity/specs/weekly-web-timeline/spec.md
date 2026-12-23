## MODIFIED Requirements

### Requirement: Client ticket capture
The editor SHALL offer tickets from all projects of the activity's client, allow new globally unique ticket numbers, explicit removal and incomplete DSP capture, and show DSP readiness only for exactly one number.

#### Scenario: Share a ticket across projects
- **WHEN** the operator selects a DSP ticket used on TDA1 for a TDA2 booking and adds a new DSP number
- **THEN** both numbers persist after reload and ECP tickets are excluded
- **AND** the editor flags multiple tickets without blocking the save or duplicating time

#### Scenario: Remove the last ticket
- **WHEN** the operator explicitly clears all links from a DSP activity
- **THEN** its time remains and the editor shows the missing work item

### Requirement: Connected editing intent

The editor SHALL retain original comparison data and use explicit commands and results for corrections, transfers, retries and conflict resolution, identifying membership by number and activity revision.

#### Scenario: Correct a project or transfer a link

- **WHEN** the operator selects a replacement project or explicitly moves a link to another activity on the same day
- **THEN** the editor submits one command with affected original dependencies including both activity revisions for transfers and reloads both affected views after acceptance
- **AND** a rejected change retains the draft for correction

#### Scenario: Retry and resolve

- **WHEN** a save reply is lost or incomplete
- **THEN** retry resends the identical command and operation UUID
- **AND** a conflict shows base, attempted and current values and preserves the draft until discard or correction against refreshed data with a new UUID
