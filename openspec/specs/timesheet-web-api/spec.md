# Timesheet web API

## Purpose

Provide authenticated weekly reads and transactional edits through Causeway GraphQL, with durable receipts for safe retries.
## Requirements
### Requirement: Scoped weekly reads
The backend SHALL provide authenticated Causeway GraphQL Simple reads for an authorised owner and local week with explicit revisions, exact durations, nullable starts, client and project codes, activity UUIDs and ticket numbers.
One named GraphQL Simple request with scalar browser owner UUID and local Monday SHALL return typed fields for a single persisted owner, authorised catalogue, seven dates with persistence flags, owner recordsTimes, bookings with immutable origin, ticket readiness and ticketNumbers lists.
The application SHALL enforce server-side scope before projection and provide authorised owner discovery separately from TypedWeek while retaining Save.
The approved browser and mobile reads SHALL preserve both fields and all authorised intersecting activities without creating records.

#### Scenario: Read a sparse week
- **WHEN** the operator requests a week containing one booked day and six absent days
- **THEN** seven local dates are represented and no new WorkingDay is persisted
- **AND** the response includes recordsTimes, activity origins, day revision, projects, tickets, membership and readiness without a legacy activity archive field

#### Scenario: Enforce scope through the viewer
- **WHEN** an anonymous caller or an operator outside the requested owner scope attempts a read, mutation or receipt lookup
- **THEN** no protected data is returned and nothing changes
- **AND** direct entity lookups, nested fields and alternative generated actions cannot bypass the restriction

#### Scenario: Read an empty week

- **WHEN** the authorised owner has no persisted days for the requested Monday through Sunday
- **THEN** all seven dates have persisted false, zero revisions and empty activity lists and the authorised catalogue remains available
- **AND** no day or booking is created

#### Scenario: Share a project without sharing bookings

- **WHEN** an operator restricted to one owner and a subset of clients reads a week where another owner uses the same project
- **THEN** the result contains only allowed bookings and catalogue records including unused authorised clients and retired projects
- **AND** requesting the other owner reveals no protected information

#### Scenario: Enforce the approved document

- **WHEN** the caller changes selections, adds an operation, submits invalid or extra variables, requests a non-Monday or omits required browser protections
- **THEN** the real application rejects the request without returning protected data or changing persisted state

#### Scenario: Discover permitted owners

- **WHEN** a restricted operator requests owner choices
- **THEN** only permitted IDs and names are returned with an authorised preference if available
- **AND** no choices or preferred ID are disclosed when the operator has no grants

#### Scenario: Replace the legacy read

- **WHEN** the browser submits the generated TypedWeek request through the production operation policy
- **THEN** the authorised week excludes the selector and supplies the inputs for Save and conflict checks
- **AND** the old Week document is rejected even for an authenticated operator

### Requirement: Atomic day commands
Interactive commands SHALL enforce owner placement and prevent new or increased pairwise overlaps even on a previously overlapping day.
Generated GraphQL mutations SHALL use the same domain rules as Wicket and commit all changes for a logical operation in one transaction.
The server SHALL validate affected dependencies including original activity revisions for membership edits, check the whole resulting day and advance its revision once per accepted change.

#### Scenario: Adjust both sides
- **WHEN** the common boundary of Andi's 09:01–09:29 and 09:29–09:53 activities moves to 09:30
- **THEN** both intervals change together to 29 and 23 minutes
- **AND** an invalid boundary leaves both intervals and the revision unchanged

#### Scenario: Concurrent first bookings
- **WHEN** two sessions submit overlapping bookings against the same absent owner and date
- **THEN** only one day and one booking persist and the other operation reports a conflict

#### Scenario: Recheck stale inputs
- **WHEN** Wicket changes morning notes before a stale afternoon edit with unchanged inputs arrives
- **THEN** both changes survive if the resulting day is valid
- **AND** a competing edit or deletion targeting the changed notes returns the base, attempted and current values without overwriting them

#### Scenario: Save ticket membership atomically
- **WHEN** a save includes a new ticket and a retained link
- **THEN** a compatible global number resolves to one ticket and both numbers are saved on the activity
- **AND** ambiguous matches, cross-client references or stale membership prevent the complete edit including new ticket creation

#### Scenario: Distinguish omission and removal
- **WHEN** a notes-only patch omits ticket membership
- **THEN** all ticket numbers and durations remain unchanged
- **AND** an explicit empty list detaches links and recomputes readiness without deleting time

#### Scenario: Correct a replicated clash through the browser

- **WHEN** an operator changes only the notes of an overlapping ANDROID booking
- **THEN** the correction succeeds with the original UUID, origin and interval
- **AND** a later attempt to enlarge the overlap fails without a partial write or day revision advance

### Requirement: Durable operation receipts
The server SHALL bind each operation UUID to its owner and request content and store the receipt atomically with the result.
The editor SHALL acknowledge only a matching complete success and retry uncertain saves using the original command.

#### Scenario: Lose the response
- **WHEN** an accepted boundary move to 11:15 loses its reply, Wicket moves it to 11:30 and the original command is retried after server restart
- **THEN** the original receipt returns without moving the boundary back or advancing the revision
- **AND** changed content under that UUID is rejected

#### Scenario: Handle a partial response or conflict
- **WHEN** a response contains GraphQL errors or lacks the matching receipt
- **THEN** the editor keeps the command available for retry without claiming success
- **AND** replaying a conflict returns the same conflict while a corrected request uses a fresh UUID

### Requirement: Protected hosting
The deployed configuration SHALL protect Wicket, the connected editor and GraphQL with authenticated access over HTTPS, prevent cross-site mutations, exclude demo data and credentials and preserve stored data across restarts.

#### Scenario: Session expiry
- **WHEN** a session expires or the operator signs out
- **THEN** private views are cleared on logout or authentication failure and subsequent protected requests require sign-in
- **AND** a cross-site mutation without valid request protection cannot change a booking

#### Scenario: Restart the deployed configuration
- **WHEN** a production-like instance restarts with the same persistent database
- **THEN** saved entries and receipts remain available and no demo fixtures are installed

### Requirement: Identity-preserving corrections

Save SHALL check affected days, activities, projects, clients and tickets against original dependencies and commit a valid correction and its receipt atomically.

#### Scenario: Change project

- **WHEN** a booking moves to an active project of the same client with membership omitted
- **THEN** the activity UUID, ticket numbers and duration survive and the day revision advances once
- **AND** replay returns the original receipt without another change

#### Scenario: Reject an unsafe correction

- **WHEN** a target project has been retired, a referenced ticket revision changed or retained links would cross clients
- **THEN** the entire correction fails without changing bookings, revisions or membership or creating tickets

#### Scenario: Transfer a link

- **WHEN** a ticket moves from a 900-second activity to another compatible activity on the same day
- **THEN** only the destination retains that number, both durations survive and both activity revisions and the day revision advance once with updated readiness
- **AND** a stale source or destination, duplicate ticket or invalid target leaves both activities unchanged

### Requirement: Authoritative ticket deletion

The backend SHALL prevent deletion of a ticket with any persisted activity reference by checking exact tokens across all dates in the write transaction.

#### Scenario: Protect another week

- **WHEN** the operator attempts to delete a ticket whose only link is outside the selected week
- **THEN** the ticket and membership survive without disclosing the other week's bookings

#### Scenario: Delete a shorter unused number
- **WHEN** only WI#123 is referenced and the operator deletes unused WI#12
- **THEN** WI#12 is removed without changing WI#123 or its memberships
