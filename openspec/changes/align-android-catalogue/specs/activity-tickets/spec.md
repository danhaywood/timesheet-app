## MODIFIED Requirements

### Requirement: Identify tickets within a client

Each ticket SHALL have a stable UUID and exactly one client UUID.
Its number SHALL be nonblank after trimming, stored as text and unique per client after trimming and locale-independent lowercasing.
Matching SHALL preserve internal characters, punctuation and leading zeros and numbers SHALL be stored and displayed in locale-independent uppercase.
New numbers SHALL also be unique within the client after trimming and locale-independent uppercasing and SHALL fit 255 UTF-16 units after conversion.
Search and creation SHALL apply both checks without silently choosing among ambiguous existing tickets.
All projects of that client SHALL share the ticket catalogue.

#### Scenario: Reuse a work item across projects
- **WHEN** TDA1 uses WI#001234 and the user enters “ wi#001234 ” on TDA2
- **THEN** the picker offers the same DSP ticket with uppercase spelling and prevents duplicate creation
- **AND** WI#1234 remains a distinct number

#### Scenario: Keep client identities independent
- **WHEN** a DSP ticket called PF-123 exists and a user searches for PF-123 on ECP’s BA-CM (admin)
- **THEN** no DSP ticket or detail appears and the user can create an independent ECP ticket
- **AND** renaming ECP retains its ticket UUIDs and links

#### Scenario: Reuse a canonical match
- **WHEN** DSP has straße-001 and the user enters STRASSE-001 for another DSP project
- **THEN** the existing ticket is offered with its uppercase spelling and creating a duplicate is unavailable
- **AND** another client can use STRASSE-001 independently

#### Scenario: Reject expansion beyond the backend limit
- **WHEN** a new number has 254 ASCII letters followed by ß
- **THEN** its uppercase length of 256 prevents creation and leaves the activity draft intact

### Requirement: Reuse or create a ticket from the editor

The editor SHALL offer up to three distinct unselected tickets from the draft client in descending order of latest linked date and start time, breaking ties by matching key.
The user SHALL be able to add a suggestion in one tap without opening the keyboard.
The editor SHALL display uppercase input while typing or pasting a ticket number and show length errors beside the input.
Search SHALL match number or title substrings without regard to case across the entire eligible catalogue.
The user SHALL be able to create a ticket from a valid number alone, select several without leaving the editor and remove each chip independently.

#### Scenario: Choose recent and older tickets
- **WHEN** four DSP tickets have been used on successive days and the user opens a new TDA2 activity
- **THEN** the most recent three appear first and tapping one adds it once without focusing text input
- **AND** searching by part of the fourth ticket’s title finds it and allows adding it alongside the first

#### Scenario: Create inline without duplicate links
- **WHEN** the user enters spaces, then a new WI#1234567, then the same number again
- **THEN** blank creation is unavailable and only one WI#1234567 chip can be attached
- **AND** removing it before saving creates no ticket
