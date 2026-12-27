## MODIFIED Requirements

### Requirement: Apply clean records by stable identity

Android SHALL verify dataset continuity and record generations, match client and project codes and normalised ticket numbers, preserve existing local IDs and permanent ownership and apply accepted changes with their references and baseline in one transaction.
It SHALL advance verified generations and retain deletion evidence atomically with accepted changes.
It SHALL preserve ordered aliases, nullable fields, visibility, stored catalogue positions and exact server revisions.

#### Scenario: Download a new unused project twice

- **WHEN** a refresh returns a new excluded client, its unused project with aliases and two tickets numbered 001 and WI#001 while the independent Server preview contains bookings
- **THEN** all new catalogue records are linked once to the correct local identities without importing bookings, day references or queue entries
- **AND** repeating the same refresh produces no durable changes

#### Scenario: Retire and restore a project

- **WHEN** the web retires TDA1 and later restores it and Dan refreshes after each change
- **THEN** the palette hides and restores the same project in its local favourites-first alphabetical order
- **AND** the supplied catalogue position and the local favourite flag are both preserved
- **AND** historical allocations, ticket links and recorded time survive both refreshes

#### Scenario: Receive a position or colour change
- **WHEN** the server changes the colour and position of a starred project and Android syncs
- **THEN** the stored catalogue reflects the changes and the project keeps its local star and code-based place among favourites
- **AND** a repeat sync sends no preference changes

#### Scenario: Replace a favourite
- **WHEN** a verified deletion removes an unused favourite and a different project arrives with the same display name
- **THEN** the removed favourite disappears and the new identity starts unstarred
