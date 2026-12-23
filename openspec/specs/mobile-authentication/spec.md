# Mobile authentication

## Purpose

Define how Tailscale Serve identifies a mobile user and limits weekly reads to the bound timesheet owner and permitted clients.

## Requirements

### Requirement: Private mobile identity

The deployment SHALL expose the application only through private Tailscale Serve HTTPS with the backend restricted to trusted local access.
The application SHALL resolve the trusted Serve email against a unique optional Tailscale login on an active timesheet owner on every read.

#### Scenario: Identify Dan by email

- **WHEN** Dan’s record alone has the authenticated email and Seb and Andi have no Tailscale login
- **THEN** the application selects Dan without a configured owner UUID or a caller-supplied owner
- **AND** assigning the same email to a second owner is rejected without changing the original assignment

#### Scenario: Reject direct access

- **WHEN** a caller outside the tailnet attempts to reach the application or a device tries the backend port directly on the Mac mini’s LAN or Tailscale address
- **THEN** the application is unreachable even if the caller supplies identity headers

#### Scenario: Reject an untrusted identity

- **WHEN** a mobile request arrives without a single valid Serve identity or with an unapproved login
- **THEN** it returns no owner or timesheet data
- **AND** a caller-supplied login sent through Serve cannot override the authenticated identity

#### Scenario: No private deployment configured

- **WHEN** a mobile request reaches a deployment without a configured private Serve origin
- **THEN** the backend refuses the read even when supplied with a login header

#### Scenario: Withdraw access

- **WHEN** the binding is cleared, no longer matches or Dan becomes inactive
- **THEN** subsequent weekly reads fail without selecting another owner

### Requirement: Restricted mobile GraphQL access

The backend SHALL allow the mapped mobile principal only the approved MyWeek request for its bound owner with the complete catalogue.
It SHALL enforce the grant independently of the request marker and preserve browser authentication and request protections.

#### Scenario: Shared project

- **WHEN** Dan and Seb book the same project and the mapped user requests Dan’s week
- **THEN** the response includes Dan’s activities and all clients, projects and tickets, including unused records
- **AND** Seb’s bookings and private activity notes remain absent

#### Scenario: Reject broader operations

- **WHEN** a mobile request supplies an email or owner UUID, invokes TypedWeek, changes the document or variable shape, requests owner choices, attempts Save or requests a receipt
- **THEN** it receives no protected data and creates no bookings or receipts

#### Scenario: Separate browser access

- **WHEN** the same Tailscale user opens the browser editor through Serve
- **THEN** Wicket sign-in is still required and the authenticated operator can switch owners and save with valid protections
- **AND** cross-origin, mixed-policy and unauthenticated browser requests cannot use mobile privileges as a fallback

### Requirement: Explicit owner and catalogue permissions

On the private deployment the backend SHALL allow a valid MyWeek request for an active bound owner without a mobile enable flag or client list.
It SHALL check the active binding independently of the browser login preference on each request and recheck the same owner before projection.
It SHALL expose every client, project and ticket regardless of booking history, activity status or totals preferences.
The installer SHALL configure the private origin without writing either retired mobile setting.

#### Scenario: Start with a fresh test store

- **WHEN** the operator assigns Dan’s Tailscale email in a fresh store without mobile settings
- **THEN** the previously unbound login gains access on the next request and the binding survives restart without changing Dan’s owner UUID or Wicket login
- **AND** clearing the assignment denies the next read even if Tailscale remains connected

#### Scenario: Include a newly created client

- **WHEN** the operator adds a client excluded from totals, a project and a ticket in Wicket
- **THEN** the next authorised read includes all three without configuration changes or a restart
- **AND** renaming that client or deactivating the project keeps its code, historical bookings for Dan and ticket details available

#### Scenario: Empty catalogue

- **WHEN** the bound owner requests a week before the first client exists
- **THEN** the response contains seven empty dates and empty catalogue collections without granting administrator access

#### Scenario: Upgrade with obsolete settings

- **WHEN** the service starts with an active binding, `TIMESHEET_MOBILE_ENABLED=false` and a legacy DSP-only `TIMESHEET_MOBILE_CLIENTS` list
- **THEN** the bound owner receives the full catalogue including ECP
- **AND** removing those settings leaves the result unchanged and unbound logins remain denied

#### Scenario: Binding changes during a read

- **WHEN** the authenticated login is reassigned to another owner between authentication and projection
- **THEN** the original request returns neither owner’s week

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
