# Android backend connection

## Purpose

Let Android users verify their private backend connection and timesheet owner through a read-only weekly request while preserving offline work.
## Requirements
### Requirement: Configure and check a private connection

The working Android app SHALL expose Connection from About and initiate a connection check only on explicit user action.
Automatic sync SHALL use only a previously verified saved binding and a confirmed installation association.
It SHALL accept only a private Serve HTTPS origin under `.ts.net` on port 443 with no credentials, non-root path, query or fragment.
It SHALL verify TLS, refuse redirects and never fall back to another destination.

#### Scenario: Check the current week

- **WHEN** Dan checks `https://mini.example.ts.net/` on local Sunday 27 December 2026
- **THEN** the app posts the generated MyWeek JSON to `https://mini.example.ts.net/graphql` with only Monday `2026-12-21` as a variable and one `X-Timesheet-Mobile: 1` header
- **AND** it sends no owner selector, identity headers, browser cookies or application credentials

#### Scenario: Reject an unsuitable destination

- **WHEN** the address uses HTTP, contains a login or path like `/graphql`, or uses a host such as `mini.example.ts.net.invalid`
- **THEN** the app explains the expected Serve address without making a request

#### Scenario: Avoid duplicate reads

- **WHEN** Dan rotates the phone or taps again during a check
- **THEN** the app shows a check in progress and sends no second request

#### Scenario: Disconnect during automatic exchange

- **WHEN** Dan disconnects during a scheduled request and reconnects to the same address
- **THEN** the old run cannot dispatch further commands or commit its late response under the new connection
- **AND** its pending work survives and the new connection check sends no mutations

### Requirement: Verify the owner and week

Android SHALL validate the original response bytes with the shared mobile decoder for the requested Monday and require a 900-second increment.
It SHALL require agreement with every existing owner ID from connection settings, stored owners and server references.
Only a fully validated result SHALL establish a durable connection binding.

#### Scenario: Connect for the first time

- **WHEN** an unbound installation receives a complete valid week with seven empty dates
- **THEN** it shows the returned owner's name and a successful last check and remembers the origin and owner ID
- **AND** reopening after process restart shows the saved address as unchecked without making a request

#### Scenario: Protect the established owner

- **WHEN** a subsequent response identifies another owner or existing local owner IDs disagree
- **THEN** the app reports that it could not verify the owner or week without replacing the binding or displaying the unexpected owner
- **AND** conflicting local IDs prevent the request entirely

#### Scenario: Reject an invalid week

- **WHEN** HTTP 200 contains GraphQL errors, missing data, the wrong week, an inactive owner or an unsupported increment
- **THEN** the check fails without accepting any partial result or changing the saved binding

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
First-launch setup and explicit catalogue association MAY retain a verified review candidate in memory for confirmation.
Ordinary connection checks SHALL never establish or change a catalogue association.
Disconnect SHALL invalidate any uncommitted candidate while preserving the installed baseline and its durable association evidence.
Disconnect SHALL clear the local connection settings and displayed identity, invalidate outstanding results and leave Tailscale membership unchanged.

#### Scenario: Disconnect during a recheck

- **WHEN** Dan disconnects with pending offline edits and a successful response arrives late
- **THEN** the screen stays disconnected and the next launch has no saved address
- **AND** the edits remain available and no upload occurs

#### Scenario: Connect again with stored references

- **WHEN** Dan configures a new origin after disconnecting and Room still references his owner ID
- **THEN** the connection check still requires that ID before reporting success
- **AND** a successful check cannot replace the associated origin or authorise refresh against another dataset
