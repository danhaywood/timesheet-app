# Client management

## Purpose

Maintain clients offline and control which clients contribute to monthly client totals.
## Requirements
### Requirement: Maintain clients offline

The user SHALL be able to open Clients from Projects, create a client before creating any projects and rename a client offline.
The list SHALL display clients alphabetically with project counts including inactive projects.
Names SHALL be nonblank and unique after trimming, collapsing whitespace and ignoring case.
A rename SHALL retain the client UUID and update linked projects and reports across all months.
A failed save SHALL retain the draft for correction and cancellation SHALL discard unsaved edits.

#### Scenario: Create and rename a client
- **WHEN** the user opens the starter catalogue in airplane mode and renames DSP to DSP Consulting
- **THEN** the list shows DSP Consulting once with two projects after restart
- **AND** both projects refer to the same original client ID

#### Scenario: Reject invalid names
- **WHEN** DSP Consulting exists and the user tries to rename HAL to “ dsp  CONSULTING ” or a blank name
- **THEN** the editor explains the problem and retains the draft
- **AND** cancelling leaves HAL and DSP Consulting unchanged

### Requirement: Protect client references

The app SHALL allow removal of unused clients and prevent deletion while any project or retained ticket references the client.

#### Scenario: Retain a client with only inactive projects
- **WHEN** Domestic is inactive and still assigned to Home
- **THEN** Clients explains why Home cannot be removed
- **AND** after the last project is reassigned and no tickets remain the user can remove Home

#### Scenario: Handle concurrent assignment
- **WHEN** a project links to a previously unused client before a pending deletion commits
- **THEN** the deletion fails and both records remain linked

#### Scenario: Retain a ticket catalogue
- **WHEN** the last project has moved away from a client with a reusable unlinked ticket
- **THEN** the client list explains why deletion is blocked and preserves the ticket and client IDs

### Requirement: Choose whether a client contributes to client totals

The client editor SHALL offer Include in client totals, enabled by default for new and migrated clients except the preconfigured Home client.
Saving this choice SHALL affect all months without changing project totals.

#### Scenario: Persist an exclusion independently of the name
- **WHEN** the user disables inclusion for Home, renames it Household and restarts offline
- **THEN** Household still has inclusion disabled and a newly created client defaults to included
