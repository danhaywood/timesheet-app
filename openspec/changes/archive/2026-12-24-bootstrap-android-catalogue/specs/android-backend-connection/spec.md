## MODIFIED Requirements

### Requirement: Recover from a failed check

The app SHALL replace stale success with an actionable failure and allow an explicit retry.
It SHALL keep local editing available on established stores and withhold confirmation during failed first-launch setup.
It SHALL exclude response bodies and credentials from diagnostics.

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

### Requirement: Disconnect locally and preserve offline work

Android SHALL discard weekly payloads after checking and leave local days, catalogue, totals, history, server references and pending operations untouched by the check itself.
Only first-launch setup MAY retain a validated owner and catalogue projection in memory for explicit confirmation.
Disconnect SHALL invalidate any uncommitted candidate while preserving an installed baseline.
Disconnect SHALL clear the local connection settings and displayed identity, invalidate outstanding results and leave Tailscale membership unchanged.

#### Scenario: Disconnect during a recheck

- **WHEN** Dan disconnects with pending offline edits and a successful response arrives late
- **THEN** the screen stays disconnected and the next launch has no saved address
- **AND** the edits remain available and no upload occurs

#### Scenario: Connect again with stored references

- **WHEN** Dan configures a new origin after disconnecting and Room still references his owner ID
- **THEN** the connection check still requires that ID before reporting success
