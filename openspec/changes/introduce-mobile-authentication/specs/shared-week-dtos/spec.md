## ADDED Requirements

### Requirement: Generated owner-bound weekly read

The shared library SHALL generate MyWeek from the reviewed schema and provide a validated read for a local Monday without requiring an owner selector.
MyWeek and TypedWeek SHALL expose the same validated weekly values on JVM and WasmJS.
The browser SHALL retain its explicit owner check.

#### Scenario: Match the approved mobile request

- **WHEN** the library requests the week beginning 2026-12-14
- **THEN** the generated MyWeek document and variable types match the approved fixture and only monday is sent as a variable
- **AND** the operation fits the existing 4096 character document limit

#### Scenario: Decode a first week

- **WHEN** the approved endpoint returns Dan’s valid week without any previously known owner
- **THEN** both runtimes accept the same owner UUID, seven local dates, persistence flags, client and project codes, activity UUIDs and ordered ticket numbers as the equivalent TypedWeek response
- **AND** the revision 9007199254740993 and a two-ticket hour of 3600 seconds survive exactly

#### Scenario: Fail without publishing a partial week

- **WHEN** either runtime receives GraphQL errors, missing selected fields, invalid references, a different Monday or an owner inconsistent with previously bound references
- **THEN** decoding fails without publishing a week or substituting an empty result
- **AND** the existing TypedWeek decoder still rejects a different owner even on the first browser read
