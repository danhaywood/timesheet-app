# Mobile authentication

## Purpose

Define how the backend uses Tailscale Serve identity to restrict reads to the bound owner and authorise catalogue and activity writes independently.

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

The backend SHALL allow the mapped mobile principal only the approved MyWeek, MyCatalogue, MyActivitySnapshot and MyActivityChanges reads for its bound owner and separately authorised ApplyCatalogueChange and ApplyActivityChange mutations.
It SHALL enforce the grant independently of the request marker and preserve browser authentication and request protections.

#### Scenario: Shared project

- **WHEN** Dan and Seb book the same project and the mapped user requests Dan’s week
- **THEN** the response includes Dan’s activities and all clients, projects and tickets, including unused records
- **AND** Seb’s bookings and private activity notes remain absent

#### Scenario: Reject broader operations

- **WHEN** a mobile request supplies an email or owner selector, invokes TypedWeek, changes the document or variable shape, requests owner choices, attempts browser Save or requests a standalone receipt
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

### Requirement: Explicit catalogue write permission

The server SHALL require a unique active Serve binding and explicit catalogue write permission on that owner for each mutation including retries.
Only Wicket administration SHALL grant or revoke this permission for an active binding.
The permission SHALL default to false on upgrade and creation and clear on login removal or replacement.
The server SHALL enforce the mobile request protections before dispatch and recheck authorisation inside the transaction before accessing receipts.

#### Scenario: Keep existing readers read-only

- **WHEN** a bound owner without write permission reads MyWeek and MyCatalogue and then submits a valid change
- **THEN** both reads succeed and the mutation returns 403 without modifying data or recording a receipt

#### Scenario: Withdraw a grant before retry

- **WHEN** the operator revokes permission or changes the binding after a successful write and the original phone retries
- **THEN** the retry cannot read the receipt or alter the catalogue and the new binding inherits no write permission

#### Scenario: Reject invalid request contexts

- **WHEN** a mutation lacks a trusted login, carries browser credentials or an Origin, duplicates a marker or alters the approved document or variable shape
- **THEN** it executes no action and discloses no catalogue or receipt
- **AND** a missing identity on the configured private route returns 401

#### Scenario: Reject another owner's precondition

- **WHEN** Dan has permission and submits a command expecting Seb’s owner UUID
- **THEN** the server rejects the command before looking up any receipt and cannot switch to Seb

### Requirement: Bound activity delivery

Activity writes SHALL require an explicit Wicket grant on the active Serve binding independent of catalogue permission.
The grant SHALL default to false at creation and upgrade and clear when the login is removed or replaced.
The server SHALL recheck the binding, owner, dataset, restore identity and required permission before reading activity data or receipts in the transaction.

#### Scenario: Separate permissions

- **WHEN** an owner with only catalogue write permission downloads activities and tries to change a day
- **THEN** the read succeeds and the write returns 403 without storing a receipt
- **AND** granting only activity writes cannot authorise catalogue changes

#### Scenario: Withdraw access before replay

- **WHEN** the binding is replaced or activity permission revoked between initial dispatch and transaction or retry
- **THEN** the caller cannot obtain the stored result or change the day

#### Scenario: Reject wider access

- **WHEN** a request includes another owner’s cursor, a mismatched expected owner, a browser credential or an altered document
- **THEN** no private rows or receipts are disclosed and no changes commit
