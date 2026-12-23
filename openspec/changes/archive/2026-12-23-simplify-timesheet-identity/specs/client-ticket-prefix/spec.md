## MODIFIED Requirements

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
