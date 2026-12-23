## ADDED Requirements

### Requirement: Private read-only mobile exchange

The contract SHALL provide executable examples of a single authenticated weekly read over private HTTPS using Tailscale Serve identity.
The phone SHALL require neither an application-issued credential nor a Wicket session.

#### Scenario: Obtain a scoped week

- **WHEN** the authorised phone posts the generated MyWeek request with only a local Monday and the `X-Timesheet-Mobile: 1` header to `/graphql`
- **THEN** it receives the canonical week for the owner identified by the trusted Serve email in one round trip
- **AND** the shared decoder validates the original response bytes and preserves the internal owner UUID for synchronisation

#### Scenario: Protect existing server references

- **WHEN** a subsequent mobile response identifies a different owner from the existing server references
- **THEN** validation rejects the result without replacing the preview or reassigning local work

#### Scenario: Distinguish missing identity from denied scope

- **WHEN** a request reaches an enabled mobile route without a Serve identity
- **THEN** the application returns HTTP 401 without private data
- **AND** an unapproved login or a request for another owner receives HTTP 403 without protected data

#### Scenario: Lose private connectivity

- **WHEN** Tailscale disconnects or a device loses network access before a read completes
- **THEN** the contract examples distinguish transport failure from an empty week and from HTTP denial
- **AND** recovery requires no public endpoint, local data reset or replay of pending edits
