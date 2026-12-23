# Client ticket prefixes

## Purpose

Allow clients to supply a default for numeric ticket entry across Android, Causeway and the weekly web editor while retaining historical numbers.

## Requirements

### Requirement: Client configuration
Android and Causeway SHALL persist an optional editable default ticket prefix per client.
DSP SHALL start with WI# and clearing or changing a prefix SHALL survive reopening and renaming without rewriting existing tickets.

#### Scenario: Change and clear
- **WHEN** an operator changes DSP to ABC-, creates a ticket using 002, then clears the setting
- **THEN** ABC-002 remains unchanged and a new 003 stays 003

### Requirement: Interactive ticket entry
Android, Causeway and the weekly web editor SHALL show the configured prefix beside or beneath ticket number input and omit the reminder when absent.
Interactive lookup and creation SHALL expand digit-only shorthand before duplicate and length checks, preserve leading zeros and avoid doubling the prefix.
Existing ticket references and imported numbers SHALL retain their identities and numbers.

#### Scenario: Use shorthand
- **WHEN** an operator enters 001 for DSP with WI# configured
- **THEN** the operator sees the prefix reminder and lookup or creation uses WI#001
- **AND** entering wi#001 identifies the same ticket

#### Scenario: Switch clients
- **WHEN** an operator switches to ECP without a prefix
- **THEN** the reminder disappears and 001 resolves as 001

#### Scenario: Retain imported work
- **WHEN** DSP imports an existing bare 001 and WI# is configured
- **THEN** the ticket remains 001 and selecting that existing number preserves the membership without expansion

### Requirement: Catalogue exchange
The shared contract, weekly project catalogue and Android pending client edits SHALL carry the nullable prefix with the client.
A missing field on a legacy patch SHALL preserve the stored prefix.

#### Scenario: Save a cleared default offline
- **WHEN** a user clears a configured prefix and restarts Android
- **THEN** the pending client edit retains the previous prefix and an explicit null replacement
