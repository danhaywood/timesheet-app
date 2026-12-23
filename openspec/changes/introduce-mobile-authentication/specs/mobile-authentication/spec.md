## ADDED Requirements

### Requirement: Operator-controlled pairing

The server SHALL issue single-use, expiring pairing credentials only to the authenticated browser operator with valid request protections and an explicit mobile binding for Dan.

#### Scenario: Pair once

- **WHEN** two devices concurrently redeem the same valid pairing credential
- **THEN** exactly one receives a session for the configured owner and the other receives no protected data

#### Scenario: Reject unavailable pairing

- **WHEN** the configured owner is absent or inactive, the permitted catalogue is unresolved or the operator request lacks browser protections
- **THEN** the server issues no pairing credential and grants no alternative owner

#### Scenario: Replace or expire a code

- **WHEN** a pairing credential is superseded or reaches its expiry instant
- **THEN** redemption fails without creating a session

### Requirement: Mobile session lifecycle

The server SHALL enforce absolute expiry, individual logout and operator revocation independently of Android state.
It SHALL keep credentials out of URLs, logs and cacheable responses.

#### Scenario: End one session

- **WHEN** one of two valid sessions logs out
- **THEN** replaying its token fails immediately while the other session remains valid until its own expiry or revocation

#### Scenario: Revoke access

- **WHEN** the operator revokes mobile access, the binding changes or the server restarts
- **THEN** subsequent attempts to use earlier sessions or outstanding pairing secrets fail

### Requirement: Restricted mobile GraphQL access

The backend SHALL allow a mobile session to execute only the approved TypedWeek request for its bound owner and permitted catalogue.
Browser sessions SHALL retain existing permissions and request protections.

#### Scenario: Shared project

- **WHEN** Dan and Seb book the same project and a mobile session requests Dan’s week
- **THEN** only Dan’s authorised activities and permitted catalogue appear, including unused permitted records
- **AND** excluded clients and their projects and tickets remain absent

#### Scenario: Reject broader operations

- **WHEN** a mobile request selects another owner, changes the document or variables, requests owner choices, attempts Save or accesses administrative operations
- **THEN** it receives no protected data and creates no bookings or receipts

#### Scenario: Separate browser access

- **WHEN** a request combines browser and bearer credentials
- **THEN** the server rejects it without privilege fallback
- **AND** a separately authenticated browser can still switch owners and save with valid protections while cross-origin requests remain blocked
