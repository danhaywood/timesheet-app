## MODIFIED Requirements

### Requirement: Protect shared tickets during explicit deletion

Delete SHALL be available only for a ticket unused across all dates and projects of its client and absent from open drafts and all Undo and Redo steps.
The interface SHALL explain blocked deletion beside the action.
Removing a tag or deleting an activity SHALL continue to retain the ticket.

#### Scenario: Protect historical work
- **WHEN** an inactive TDA2 has an activity last month linked to a ticket viewed from DSP client details
- **THEN** Delete is unavailable and the activity and its link are unchanged

#### Scenario: Protect transient references
- **WHEN** only an open draft, an older Undo step or a Redo step still references a ticket
- **THEN** deletion is blocked and the draft or relevant history step remains usable

#### Scenario: Delete an unused ticket
- **WHEN** an unused DSP ticket is deleted through DSP client details
- **THEN** it disappears from the DSP catalogue and the activity picker after restart
- **AND** unrelated tickets and all activity history remain intact

## REMOVED Requirements

### Requirement: Manage client tickets from project details

**Reason**: Tickets belong to a client independently of any project.
**Migration**: Open the saved client and choose View all.

## ADDED Requirements

### Requirement: Manage tickets from client details

A saved client SHALL show up to ten distinct tickets most recently used on its saved activities across all dates and projects.
Order SHALL be descending by latest local date and start time, with unscheduled uses last on their date and ties by ascending ticket number.
View all SHALL open the full client catalogue with search by number or title, inspection and creation by number with optional title and description.
The editor SHALL enforce existing prefix, uppercase, inline validation and global uniqueness rules.
Project details SHALL omit ticket management and activity editing SHALL retain its ticket picker.

#### Scenario: Browse recent and older work
- **WHEN** DSP has twelve used tickets, repeated uses of one ticket, an unused ticket and a newer booking for another client
- **THEN** the DSP page shows its ten most recently used tickets once each and View all includes all thirteen DSP tickets

#### Scenario: Prepare a ticket before the first project
- **WHEN** a user edits a saved client with no projects, opens View all and saves an unused ticket
- **THEN** the client draft survives and cancelling that draft leaves the ticket committed without creating a booking
- **AND** attempting the same number for a different client shows a duplicate warning

#### Scenario: Open a project
- **WHEN** the user opens a new, active or inactive project
- **THEN** the editor has no ticket list or ticket management action
