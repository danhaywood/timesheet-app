# Typed GraphQL week trial

## Purpose

Evaluate whether Android and Compose Web can share generated Kotlin models for authorised weekly reads and atomic corrections through Causeway GraphQL.

## Requirements

### Requirement: Reproducible schema and operation

The trial SHALL reproduce the isolated viewer comparison and assess Apollo Kotlin generation against the application's actual GraphQL Simple trial schema.

#### Scenario: Regenerate without a running backend

- **WHEN** a developer exports the runtime schema and then stops the server
- **THEN** the documented offline generation command uses the saved schema and named operation with cached dependencies
- **AND** the trial records schema drift, generated types or a reproducible generation failure

### Requirement: Authorised typed read

The trial SHALL test a single-owner week through application access checks and require a complete side-effect-free response for a successful read verdict.

#### Scenario: Read a sparse week

- **WHEN** a permitted session submits the generated query with owner and Monday variables for one booked day
- **THEN** the trial checks for seven local dates, six absent days with null IDs, zero revisions and empty activities, and unchanged persisted state
- **AND** it checks typed owner, clients, projects, tickets, activities and links against authorised fixture data with independent revisions and no schema marker

#### Scenario: Reject unauthorised access

- **WHEN** a request lacks authentication or required request protection, selects an excluded owner, adds an unapproved selection or invokes a raw viewer action
- **THEN** the application returns no protected data and makes no change
- **AND** an allowed response excludes unauthorised catalogue records and other owners' bookings even on shared projects

#### Scenario: Disable the trial

- **WHEN** the ordinary application runs without trial registration
- **THEN** the trial operations are unavailable, no fallback identity grants access and existing authorised Week and Save operations still work

### Requirement: Cross-platform fidelity

The trial SHALL evaluate generated models on JVM, WasmJS and an Android compile target and record limitations per target.

#### Scenario: Decode identical response bytes

- **WHEN** JVM and WasmJS parse the same captured weekly response for each synthetic owner
- **THEN** checks cover absent dates, null starts and allocations, exact seconds, distinct ticket numbers "001" and "WI#001", and revision 9007199254740993 across the sample set
- **AND** the report identifies required scalar adapters and null checks and whether Android compiles against nested generated properties

#### Scenario: Incomplete response

- **WHEN** a required record is null or a partial response has GraphQL errors
- **THEN** the trial checks that the consumer detects the incomplete week and records any validation needed beyond generated decoding

### Requirement: Atomic correction and receipt evidence

The trial SHALL evaluate generated mutation inputs and typed receipts independently of read support and distinguish command controls from generated behaviour.

#### Scenario: Express patch intent

- **WHEN** a correction omits membership, clears notes, empties membership or replaces multiple links in separate cases
- **THEN** the trial records whether each intent reaches the server distinctly and surviving links retain identity and allocation
- **AND** it checks a valid change advances the day once and an invalid link leaves the entire edit unapplied

#### Scenario: Conflict and uncertain delivery

- **WHEN** an affected revision is stale or a committed operation loses its reply and is retried after an intervening edit
- **THEN** checks distinguish a conflict without overwrite from replay of the original receipt without a second change
- **AND** changed content under the same operation UUID is rejected

### Requirement: Decision record

The trial SHALL publish separate read and write recommendations with reproducible commands, observed results and outstanding constraints.

#### Scenario: Partial support

- **WHEN** a viewer, generator or target prevents a check from running
- **THEN** the report identifies the failing step, unverified cases and required hand-written types or adapters
- **AND** it recommends where schema export belongs relative to 24c.2 and 24c.3 without assuming either direction succeeded
