## MODIFIED Requirements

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
