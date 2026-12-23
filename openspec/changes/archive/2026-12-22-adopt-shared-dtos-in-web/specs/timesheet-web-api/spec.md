## MODIFIED Requirements

### Requirement: Scoped weekly reads
The backend SHALL provide authenticated Causeway GraphQL Simple reads for an authorised owner and local week with stable UUIDs, explicit revisions, exact durations, nullable starts, catalogue references and ticket links.
One named GraphQL Simple request with scalar owner UUID and local Monday SHALL return typed fields for a single persisted owner, authorised catalogue, seven dates, bookings, readiness and allocations.
The application SHALL enforce server-side scope before projection and provide authorised owner discovery separately from TypedWeek while retaining Save.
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

#### Scenario: Discover permitted owners

- **WHEN** a restricted operator requests owner choices
- **THEN** only permitted IDs and names are returned with an authorised preference if available
- **AND** no choices or preferred ID are disclosed when the operator has no grants

#### Scenario: Replace the legacy read

- **WHEN** the browser submits the generated TypedWeek request through the production operation policy
- **THEN** the authorised week excludes the selector and supplies the inputs for Save and conflict checks
- **AND** the old Week document is rejected even for an authenticated operator

## ADDED Requirements

### Requirement: Identity-preserving corrections

Save SHALL check affected day records, projects, clients, tickets and links against original dependencies and commit a valid correction and its receipt atomically.

#### Scenario: Change project

- **WHEN** a booking moves to an active project of the same client with membership omitted
- **THEN** the activity UUID, link UUIDs and amounts survive and the day revision advances once
- **AND** replay returns the original receipt without another change

#### Scenario: Reject an unsafe correction

- **WHEN** a target project has been retired, a referenced ticket revision changed or retained links would cross clients
- **THEN** the entire correction fails without changing bookings, revisions or allocations or creating tickets

#### Scenario: Transfer a link

- **WHEN** a 900-second allocation moves to another compatible activity on the same day
- **THEN** the same link UUID and amount appear only at the destination and readiness updates on both activities with one day revision advance
- **AND** a stale source or destination, duplicate ticket or invalid target leaves both activities unchanged

### Requirement: Authoritative ticket deletion

The backend SHALL prevent deletion of a ticket with any persisted activity reference.

#### Scenario: Protect another week

- **WHEN** the operator attempts to delete a ticket whose only link is outside the selected week
- **THEN** the ticket and link survive without disclosing the other week's bookings
