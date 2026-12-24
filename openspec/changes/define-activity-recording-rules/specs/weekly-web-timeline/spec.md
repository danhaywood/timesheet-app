## MODIFIED Requirements

### Requirement: Validated connected reads

The connected editor SHALL obtain owner choices independently and display only a complete shared Apollo week for the current request.
It SHALL preserve owner placement policy, creation origin and every distinct overlapping booking.

#### Scenario: Select a week

- **WHEN** the editor opens with an authorised preference or the operator switches owners
- **THEN** it loads the chosen owner's Monday through Sunday including duration-only work where permitted and empty dates
- **AND** an empty owner list clears private data and prevents a weekly request

#### Scenario: Reject unusable results

- **WHEN** a reply contains GraphQL errors, omits a selected field or differs from the requested owner or Monday
- **THEN** the editor offers retry without publishing any part of that result
- **AND** a delayed discovery or week reply cannot override a later selection

#### Scenario: Preserve an exact revision

- **WHEN** a valid response contains day revision 9007199254740993
- **THEN** the draft and encoded Save retain that exact integer

#### Scenario: Read coincident activities

- **WHEN** an authorised week contains two valid activities with identical intervals and different UUIDs
- **THEN** the editor retains both identities and origins in its day model with the requested owner policy
