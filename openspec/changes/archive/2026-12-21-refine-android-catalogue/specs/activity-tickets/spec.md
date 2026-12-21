## MODIFIED Requirements

### Requirement: Maintain optional shared ticket details

The user SHALL be able to edit a ticket’s optional title and description from its chip and see that those fields are shared within the client.
Details SHALL remain separate from activity notes and project descriptions.
Saving shared details alone SHALL preserve both activity history stacks.

#### Scenario: Update a shared title
- **WHEN** TDA1 and TDA2 share WI#123456 and the user saves a title and description through TDA1
- **THEN** TDA2 shows the same details while both activity notes and another client’s same-number ticket remain unchanged
- **AND** cancelling a later title change preserves the saved title

## ADDED Requirements

### Requirement: Manage client tickets from project details

Saved active and inactive projects SHALL expose the full ticket catalogue of their committed client by name, including unused tickets.
New and unresolved projects SHALL explain that the project needs a saved client before accessing tickets.
The user SHALL be able to search by number or title, inspect details and create a ticket by number alone or with optional title and description.
The editor SHALL apply the activity picker's uppercase input, inline validation and client-scoped uniqueness rules.
Ticket actions SHALL preserve the project draft and remain committed independently of project cancellation.

#### Scenario: Prepare a ticket without a booking
- **WHEN** the user opens TDA1, edits its description, saves wi#0012 with title “Estimate Straße” under DSP tickets and returns
- **THEN** the unsaved project description is still present and no activity or link was created
- **AND** after cancelling the project, TDA2 and its activity picker find WI#0012 by title while ECP cannot see the DSP ticket

#### Scenario: Reuse a number
- **WHEN** the user tries to create an existing DSP number through another DSP project
- **THEN** the editor identifies the existing ticket beside the number and prevents duplicate creation

### Requirement: Protect shared tickets during explicit deletion

Delete SHALL be available only for a ticket unused across all dates and projects of its client and absent from open drafts and all Undo and Redo steps.
The interface SHALL explain blocked deletion beside the action.
Removing a tag or deleting an activity SHALL continue to retain the ticket.

#### Scenario: Protect historical work
- **WHEN** an inactive TDA2 has an activity last month linked to a ticket viewed from TDA1
- **THEN** Delete is unavailable and the activity and its link are unchanged

#### Scenario: Protect transient references
- **WHEN** only an open draft, an older Undo step or a Redo step still references a ticket
- **THEN** deletion is blocked and the draft or relevant history step remains usable

#### Scenario: Delete an unused ticket
- **WHEN** an unused DSP ticket is deleted through TDA1
- **THEN** it disappears from TDA2 and the activity picker after restart
- **AND** an ECP ticket with the same number and all activity history remain intact
