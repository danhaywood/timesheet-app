## MODIFIED Requirements

### Requirement: Restricted mobile GraphQL access

The backend SHALL allow the mapped mobile principal only the approved MyWeek read for its bound owner, MyCatalogue read and separately authorised ApplyCatalogueChange mutation.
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

## ADDED Requirements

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
