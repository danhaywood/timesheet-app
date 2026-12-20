## ADDED Requirements

### Requirement: Edit tickets with the activity draft

Quick entry by palette, range or gap fill SHALL save untagged time immediately without opening the editor.
The activity editor SHALL place optional Tickets below Project and preserve time, project, note, selected links and pending details through recreation.
Save SHALL commit the full draft as one operation and Cancel or Back from the editor SHALL discard it.
One-tap Delete SHALL apply to the saved activity alone and discard pending edits.

#### Scenario: Preserve quick entry and cancel a draft
- **WHEN** the user assigns a free hour to TDA1, opens it, adds a new ticket, changes both endpoints and notes, and rotates
- **THEN** the whole draft remains available and Cancel leaves the original untagged hour and history intact

#### Scenario: Restore links through history
- **WHEN** the user changes the project, times, notes and tags together and deletes the activity with a further ticket still in draft
- **THEN** one Undo restores the saved fields and link IDs without the unsaved ticket
- **AND** another Undo restores all original fields and two Redo steps reapply the edit and deletion without duplicating tickets

### Requirement: Resolve project eligibility explicitly

Changing project SHALL retain eligible tags, refresh suggestions and identify incompatible tags without silently removing or transferring them.
The editor SHALL prevent Save until incompatible links are removed or the user returns to a compatible project.
An activity with an unresolved legacy client SHALL remain editable without tickets.

#### Scenario: Switch clients without losing the draft
- **WHEN** the user switches a tagged TDA1 draft to TDA2 and then to BA-CP-EINVFR
- **THEN** TDA2 retains the links and the ECP selection flags them and blocks Save
- **AND** returning to DSP restores eligibility or explicitly removing the incompatible tags permits an untagged ECP save

#### Scenario: Maintain historical entries
- **WHEN** the user opens a legacy activity whose project has no client
- **THEN** the editor explains how to enable tickets and allows time and note corrections
- **AND** after a client is assigned, ticket editing works even if the original project is inactive

### Requirement: Keep ticket labels accessible

Cards SHALL show numbers where space permits without obscuring existing information or changing interval geometry.
The editor and accessibility description SHALL expose all selected numbers even on compressed cards.
Each chip SHALL have separately labelled detail and removal actions.

#### Scenario: Inspect a short tagged activity
- **WHEN** a 15-minute activity has three tags at 25% zoom
- **THEN** the accessible entry lists all three and the editor exposes them without clipping at enlarged text sizes
- **AND** the user can reach Save, Delete and Cancel with the keyboard open
