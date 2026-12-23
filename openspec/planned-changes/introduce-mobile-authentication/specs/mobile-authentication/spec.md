## ADDED Requirements

### Requirement: Private mobile identity

The deployment SHALL expose the application only through private Tailscale Serve HTTPS with the backend restricted to trusted local access.
The application SHALL resolve the trusted Serve email against a unique optional Tailscale login on an active timesheet owner and enforce the permitted catalogue.

#### Scenario: Identify Dan by email

- **WHEN** Dan’s record alone has the authenticated email and Seb and Andi have no Tailscale login
- **THEN** the application selects Dan without a configured owner UUID or a caller-supplied owner
- **AND** assigning the same email to a second owner is rejected without changing the original assignment

#### Scenario: Reject direct access

- **WHEN** a caller outside the tailnet attempts to reach the application or a remote device bypasses Serve and calls the backend port
- **THEN** the application is unreachable even if the caller supplies identity headers

#### Scenario: Reject an untrusted identity

- **WHEN** an enabled mobile request arrives without a single valid Serve identity or with an unapproved login
- **THEN** it returns no owner or timesheet data
- **AND** a caller-supplied login sent through Serve cannot override the authenticated identity

#### Scenario: Withdraw access

- **WHEN** mobile access is disabled, the binding no longer matches, Dan becomes inactive or a permitted client cannot be resolved
- **THEN** subsequent weekly reads fail without selecting another owner

### Requirement: Restricted mobile GraphQL access

The backend SHALL allow the mapped mobile principal only the approved MyWeek request for its bound owner and permitted catalogue.
It SHALL enforce the grant independently of the request marker and preserve browser authentication and request protections.

#### Scenario: Shared project

- **WHEN** Dan and Seb book the same project and the mapped user requests Dan’s week
- **THEN** only Dan’s authorised activities and permitted catalogue appear, including unused permitted records
- **AND** excluded clients and their projects and tickets remain absent

#### Scenario: Reject broader operations

- **WHEN** a mobile request supplies an email or owner UUID, invokes TypedWeek, changes the document or variable shape, requests owner choices, attempts Save or requests a receipt
- **THEN** it receives no protected data and creates no bookings or receipts

#### Scenario: Separate browser access

- **WHEN** the same Tailscale user opens the browser editor through Serve
- **THEN** Wicket sign-in is still required and the authenticated operator can switch owners and save with valid protections
- **AND** cross-origin, mixed-policy and unauthenticated browser requests cannot use mobile privileges as a fallback
