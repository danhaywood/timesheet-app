## MODIFIED Requirements

### Requirement: Identify tickets within a client

Each ticket SHALL belong permanently to exactly one client code and use its globally unique immutable number as identity.
The number SHALL be nonblank text after trimming and exclude commas.
Matching SHALL preserve internal characters, punctuation and leading zeros and numbers SHALL be stored and displayed in locale-independent uppercase.
Numbers SHALL fit 255 UTF-16 units after conversion.
Search and creation SHALL respect client visibility and reject ambiguous matches.
All projects of that client SHALL share the ticket catalogue.

#### Scenario: Reuse a work item across projects
- **WHEN** TDA1 uses WI#001234 and the user enters “ wi#001234 ” on TDA2
- **THEN** the picker offers the same DSP ticket with uppercase spelling and prevents duplicate creation
- **AND** WI#1234 remains a distinct number

#### Scenario: Keep client identities independent
- **WHEN** a DSP ticket called PF-123 exists and a user searches for PF-123 on ECP’s BA_CM (ADM)
- **THEN** no DSP ticket or detail appears and creating another PF-123 fails
- **AND** renaming ECP retains its ticket numbers and memberships

#### Scenario: Reuse a canonical match
- **WHEN** DSP has straße-001 and the user enters STRASSE-001 for another DSP project
- **THEN** the existing ticket is offered with its uppercase spelling and creating a duplicate is unavailable
- **AND** another client cannot register STRASSE-001

#### Scenario: Reject expansion beyond the backend limit
- **WHEN** a new number has 254 ASCII letters followed by ß
- **THEN** its uppercase length of 256 prevents creation and leaves the activity draft intact

### Requirement: Maintain optional shared ticket details

The user SHALL be able to edit a ticket’s optional title and description from its chip and see that those fields are shared within the client.
Details SHALL remain separate from activity notes and project descriptions.
Saving shared details alone SHALL preserve both activity history stacks.

#### Scenario: Update a shared title
- **WHEN** TDA1 and TDA2 share WI#123456 and the user saves a title and description through TDA1
- **THEN** TDA2 shows the same details while both activity notes and unrelated tickets remain unchanged
- **AND** cancelling a later title change preserves the saved title

### Requirement: Manage client tickets from project details

Saved active and inactive projects SHALL expose the full ticket catalogue of their committed client by name, including unused tickets.
New and unresolved projects SHALL explain that the project needs a saved client before accessing tickets.
The user SHALL be able to search by number or title, inspect details and create a ticket by number alone or with optional title and description.
The editor SHALL apply the activity picker's uppercase input, inline validation and global uniqueness rules.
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
- **AND** unrelated tickets and all activity history remain intact

## REMOVED Requirements

### Requirement: Preserve retained ticket allocations

**Reason** Activity duration supplies all booked time.
**Migration** Convert legacy amounts using the identity migration checks before retiring link records.

## ADDED Requirements

### Requirement: Canonical activity membership

Causeway and Android SHALL store distinct ticket numbers directly on the activity as comma-separated text in selection order without separator padding, using empty text for no selections.
They SHALL reject missing, duplicate, blank, comma-containing or incompatible input numbers and retain membership across unrelated edits without link IDs or per-ticket seconds.

#### Scenario: Reopen a shortened booking
- **WHEN** an hour tagged with " wi#001 " and "001" is shortened to 30 minutes and reopened
- **THEN** the stored value is "WI#001,001" and the total is 30 minutes

#### Scenario: Reject invalid tokens
- **WHEN** one supplied number contains a comma or two supplied numbers normalise to the same value
- **THEN** the entire save fails without altering previously stored details or membership
