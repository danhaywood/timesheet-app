## MODIFIED Requirements

### Requirement: Private read-only mobile exchange

The contract SHALL provide executable examples of a single authenticated weekly read over private HTTPS using Tailscale Serve identity.
The response SHALL include the complete current catalogue while limiting activities to the authenticated owner.
The phone SHALL require neither an application-issued credential nor a Wicket session.

#### Scenario: Obtain a scoped week

- **WHEN** the authorised phone posts the generated MyWeek request with only a local Monday and the `X-Timesheet-Mobile: 1` header to `/graphql`
- **THEN** it receives the canonical week for the owner identified by the trusted Serve email in one round trip
- **AND** the shared decoder validates the original response bytes and preserves the internal owner UUID for synchronisation

#### Scenario: Decode the complete catalogue

- **WHEN** Dan requests a week with DSP bookings while ECP has only another owner’s bookings
- **THEN** the executable example includes DSP, ECP, unused clients, inactive projects and shared ticket details
- **AND** the mobile decoder accepts the original response with only Dan’s bookings and no other owner’s notes

#### Scenario: Protect existing server references

- **WHEN** a subsequent mobile response identifies a different owner from the existing server references
- **THEN** validation rejects the result without replacing the preview or reassigning local work

#### Scenario: Distinguish missing identity from denied scope

- **WHEN** a request reaches the configured private mobile route without a Serve identity
- **THEN** the application returns HTTP 401 without private data
- **AND** an unapproved login or a request for another owner receives HTTP 403 without protected data

#### Scenario: Lose private connectivity

- **WHEN** Tailscale disconnects or a device loses network access before a read completes
- **THEN** the contract examples distinguish transport failure from an empty week and from HTTP denial
- **AND** recovery requires no public endpoint, local data reset or replay of pending edits
