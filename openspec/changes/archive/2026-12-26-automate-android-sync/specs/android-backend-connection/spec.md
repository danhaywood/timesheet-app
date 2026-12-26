## MODIFIED Requirements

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
