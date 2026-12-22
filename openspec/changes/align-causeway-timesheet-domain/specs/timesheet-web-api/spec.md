## MODIFIED Requirements

### Requirement: Scoped weekly reads
The backend SHALL provide authenticated Causeway GraphQL Simple reads for an authorised owner and local week with stable UUIDs, explicit revisions, exact durations, nullable starts, catalogue references and ticket links.
One named GraphQL Simple request with scalar owner UUID and local Monday SHALL return typed fields for a single persisted owner, authorised catalogue, seven dates, bookings, readiness and allocations.
The application SHALL enforce server-side scope before projection and preserve the existing browser Week and Save operations during migration.
Reads SHALL have no creation side effects.

#### Scenario: Read a sparse week
- **WHEN** the operator requests a week containing one booked day and six absent days
- **THEN** seven local dates are represented and no new WorkingDay is persisted
- **AND** the booked day includes its revision, projects, tickets, allocations and readiness without a legacy activity archive field

#### Scenario: Enforce scope through the viewer
- **WHEN** an anonymous caller or an operator outside the requested owner scope attempts a read, mutation or receipt lookup
- **THEN** no protected data is returned and nothing changes
- **AND** direct entity lookups, nested fields and alternative generated actions cannot bypass the restriction

#### Scenario: Read an empty week

- **WHEN** the authorised owner has no persisted days for the requested Monday through Sunday
- **THEN** all seven dates have null IDs, zero revisions and empty activity lists and the authorised catalogue remains available
- **AND** no day or booking is created

#### Scenario: Share a project without sharing bookings

- **WHEN** an operator restricted to one owner and a subset of clients reads a week where another owner uses the same project
- **THEN** the result contains only allowed bookings and catalogue records including unused authorised clients and retired projects
- **AND** requesting the other owner reveals no protected information

#### Scenario: Enforce the approved document

- **WHEN** the caller changes selections, adds an operation, submits invalid or extra variables, requests a non-Monday or omits required browser protections
- **THEN** the real application rejects the request without returning protected data or changing persisted state

#### Scenario: Keep the connected editor working

- **WHEN** the existing editor selects an owner, reads Week and submits Save while the typed operation is enabled
- **THEN** the original command base, conflict checks and durable replay semantics remain usable
- **AND** the typed response excludes the web owner selector
