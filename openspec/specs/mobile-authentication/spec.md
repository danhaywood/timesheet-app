# Mobile authentication

## Purpose

Define how Tailscale Serve identifies a mobile user and limits weekly reads to the bound timesheet owner and permitted clients.

## Requirements

### Requirement: Private mobile identity

The deployment SHALL expose the application only through private Tailscale Serve HTTPS with the backend restricted to trusted local access.
The application SHALL resolve the trusted Serve email against a unique optional Tailscale login on an active timesheet owner and enforce the permitted catalogue.

#### Scenario: Identify Dan by email

- **WHEN** Dan’s record alone has the authenticated email and Seb and Andi have no Tailscale login
- **THEN** the application selects Dan without a configured owner UUID or a caller-supplied owner
- **AND** assigning the same email to a second owner is rejected without changing the original assignment

#### Scenario: Reject direct access

- **WHEN** a caller outside the tailnet attempts to reach the application or a device tries the backend port directly on the Mac mini’s LAN or Tailscale address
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

### Requirement: Explicit owner and catalogue permissions

Mobile reads SHALL be disabled by default.
The backend SHALL check the current active owner binding and a nonempty set of permitted client codes on every read.
The binding SHALL be independent of the browser login preference.
The server SHALL derive project and ticket access from each permitted client.

#### Scenario: Start with a fresh test store

- **WHEN** a fresh schema is created and the operator later assigns Dan’s Tailscale email and restarts the persistent instance
- **THEN** the initial store has no mobile bindings and the deliberate assignment survives restart without changing Dan’s owner UUID or Wicket login
- **AND** clearing the assignment denies the next read even if Tailscale remains connected

#### Scenario: Enforce the configured client codes

- **WHEN** only DSP is permitted and its display name changes
- **THEN** the response still includes DSP projects, historical bookings for Dan and DSP ticket details by number
- **AND** no ECP records or newly created clients are implicitly authorised

#### Scenario: Reject invalid scope

- **WHEN** the enabled configuration contains no client codes, a blank entry, a duplicate after normalisation or an unknown client code
- **THEN** no mobile week is served and the server never falls back to administrator access

### Requirement: Isolate the mobile request

The server SHALL accept only the approved JSON POST with one mobile marker and one trusted Serve login on the mobile path.
Mobile responses SHALL use no-store caching and SHALL NOT create browser sessions.

#### Scenario: Reject mixed credentials

- **WHEN** a request has a repeated or invalid mobile marker, a browser Origin, browser session cookie or browser marker alongside the mobile marker
- **THEN** the request fails without executing either policy or returning any timesheet data

#### Scenario: Keep browser privileges separate

- **WHEN** a request through Serve has an identity header but no mobile marker and no authenticated Wicket session
- **THEN** the server does not grant browser access
- **AND** a forged forwarded host cannot make a cross-origin browser write pass the origin check
