## ADDED Requirements

### Requirement: Client catalogue administration in Wicket

Wicket SHALL show Projects, Tickets and Invoicing Periods on the Client page in separate tabs.
The project and ticket collections SHALL list only the open client's records, include inactive projects and support creation and confirmed deletion without requiring the operator to reselect the client.
The backend SHALL reject cross-client or stale targets and refresh the affected collection after successful changes.

#### Scenario: Create and reopen client records

- **WHEN** an operator opens DSP with prefix WI#, creates an unused project and enters a new numeric ticket number 1234567
- **THEN** the project and WI#1234567 appear under DSP immediately and after reopening
- **AND** neither appears under ECP and invoicing periods remain accessible

#### Scenario: Enforce ownership and generation

- **WHEN** an action on DSP receives an ECP record or a stale reference to a ticket since recreated under the same number
- **THEN** the request fails without modifying either catalogue or recording a deletion

#### Scenario: Cancel or confirm removal

- **WHEN** an operator cancels deletion of an unused project or ticket and then repeats the action and confirms
- **THEN** cancellation preserves the record and confirmation removes it from the refreshed list
- **AND** the next catalogue snapshot contains deletion evidence for the correct generation and a deleted project code remains reserved

### Requirement: Non-cascading project and ticket deletion

Every backend project deletion path SHALL reject a project referenced by any activity across owners and dates, even if the project is inactive.
No project deletion action SHALL offer or accept an option to remove related data.
The operator SHALL be able to deactivate a referenced project while preserving all bookings and links.
Ticket deletion SHALL reject any ticket linked to a booking.
Rejected deletions SHALL preserve the catalogue, bookings, working days, ticket links and sync evidence.

#### Scenario: Protect history from either Wicket page

- **WHEN** an operator tries to delete a project used by another owner in a past period from Client or Project
- **THEN** deletion is blocked and the operator is directed to deactivation
- **AND** deactivating the project preserves the history and cannot make the project deletable

#### Scenario: Remove the former cascade route

- **WHEN** a caller inspects project deletion in Wicket or the generated action schema
- **THEN** no remove-related-data argument is available and the previous destructive invocation cannot remove bookings
- **AND** a confirmed deletion of an unused project still succeeds from the Project page

#### Scenario: Protect a newly referenced record

- **WHEN** a booking or ticket link commits after the deletion choices were shown but before removal
- **THEN** deletion fails without losing the new reference or publishing a deletion marker

#### Scenario: Reject a linked ticket

- **WHEN** a ticket linked on another date is selected for deletion from Client or the global menu
- **THEN** the ticket and its booking remain and the operator sees why deletion was refused

### Requirement: Catalogue menu and identity layout

Wicket SHALL display Delete Ticket exactly once alongside Tickets and Create Ticket under Clients, Projects & Tickets.
Client and Project SHALL each display their immutable Code once in Identity and retain UUID in Metadata.

#### Scenario: Inspect navigation and business keys

- **WHEN** the operator opens the catalogue menu and visits a client and its project
- **THEN** the ticket actions are grouped together and no empty Other menu remains
- **AND** each Identity fieldset shows the read-only code beside the editable business details
