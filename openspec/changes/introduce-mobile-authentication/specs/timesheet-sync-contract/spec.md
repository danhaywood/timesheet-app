## ADDED Requirements

### Requirement: Private read-only mobile exchange

The contract SHALL provide executable examples of owner discovery and weekly reads over private HTTPS using Tailscale Serve identity.
The phone SHALL require neither an application-issued credential nor a Wicket session.

#### Scenario: Obtain a scoped week

- **WHEN** the authorised phone requests `GET /mobile/owner`
- **THEN** it receives only the bound owner UUID in the `owner` field
- **AND** posting the shared generated request with that UUID, a local Monday and `X-Timesheet-Mobile: 1` to `/graphql` returns a week decodable from the original response bytes

#### Scenario: Distinguish missing identity from denied scope

- **WHEN** a request reaches an enabled mobile route without a Serve identity
- **THEN** the application returns HTTP 401 without private data
- **AND** an unapproved login or a request for another owner receives HTTP 403 without protected data

#### Scenario: Lose private connectivity

- **WHEN** Tailscale disconnects or a device loses network access before a read completes
- **THEN** the contract examples distinguish transport failure from an empty week and from HTTP denial
- **AND** recovery requires no public endpoint, local data reset or replay of pending edits
