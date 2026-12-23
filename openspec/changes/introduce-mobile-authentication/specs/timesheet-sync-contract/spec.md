## ADDED Requirements

### Requirement: Read-only mobile session exchange

The contract SHALL provide executable examples of pairing, authenticated weekly reads, expiry, logout and revocation for the read-only Android preview.
The server SHALL supply the owner UUID independently of the weekly response.

#### Scenario: Obtain a scoped week

- **WHEN** Android exchanges a valid pairing credential over HTTPS
- **THEN** it receives an opaque bearer token, the bound owner UUID and an absolute expiry instant
- **AND** the shared generated request using that UUID and a local Monday returns a week decodable from the original response bytes without a browser cookie

#### Scenario: Distinguish session failure from scope denial

- **WHEN** a weekly request is anonymous or its token is invalid, expired, logged out or revoked
- **THEN** the server returns HTTP 401 without weekly data
- **AND** a valid session requesting a different owner receives HTTP 403 without exposing that owner's identity or bookings
