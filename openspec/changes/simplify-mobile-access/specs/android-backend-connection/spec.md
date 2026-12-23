## MODIFIED Requirements

### Requirement: Recover from a failed check

The app SHALL replace stale success with an actionable failure and allow an explicit retry.
It SHALL keep local editing available and exclude response bodies and credentials from diagnostics.

#### Scenario: Distinguish access failures

- **WHEN** the server returns HTTP 401
- **THEN** the app directs Dan to check his Tailscale sign-in
- **AND** HTTP 403 instead directs him to check that his Tailscale login is assigned to an active owner in Wicket

#### Scenario: Retry after binding

- **WHEN** the owner binding is corrected after HTTP 403 and Dan retries with the same private origin
- **THEN** a valid response for the expected owner succeeds without changing local bookings or requiring client configuration

#### Scenario: Recover connectivity

- **WHEN** the connection times out, TLS fails, the server redirects or the service is unavailable
- **THEN** the app reports the connection problem without treating it as an empty week
- **AND** a manual retry after recovery can succeed with the original owner
