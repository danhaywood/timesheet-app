## MODIFIED Requirements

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

## ADDED Requirements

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
