## ADDED Requirements

### Requirement: Manual activity exchange

When activity sync becomes available, Android SHALL extend **Sync catalogue** in Local into one **Sync** action across all dates for the verified installation.
It SHALL use the full catalogue reconciliation pass and require confirmed origin, owner, dataset, restore identity and compatible booking policy.
It SHALL preserve drafts, local changes, immutable activity UUID and creation origin while keeping Server preview read-only.

#### Scenario: Extend the catalogue action

- **WHEN** a verified user taps **Sync** with catalogue write permission alone
- **THEN** safe catalogue deliveries and activity downloads proceed while booking uploads remain pending
- **AND** the existing summary distinguishes catalogue and activity outcomes from the logical pending count

#### Scenario: Preserve read-only paths

- **WHEN** the user previews a comparison or refreshes the Server timeline
- **THEN** neither action uploads changes, modifies Local records or acknowledges outstanding work

#### Scenario: First activity association

- **WHEN** the first complete snapshot encounters a web booking and a queued offline creation with identical time and notes but distinct UUIDs
- **THEN** both survive with WEB and ANDROID origins and the offline creation is delivered once
- **AND** an ambiguous UUID collision without a proven common state requires review

#### Scenario: Restore at the same host

- **WHEN** the owner or dataset changes, the restore UUID rotates or the saved connection changes during a pass
- **THEN** stale responses cannot update Local and old commands cannot change the replacement database
- **AND** recovery preserves offline work, comparison values and outstanding identities

#### Scenario: Wait for compatible references

- **WHEN** a project or ticket is pending creation, missing, recreated under the same key or owned by another client
- **THEN** only verified compatible references can be used after required catalogue deliveries succeed
- **AND** unrelated activity edits proceed while unresolved work remains visible

### Requirement: Resumable owner history

The backend SHALL provide a consistent complete snapshot with an aligned cursor and ordered, bounded pages of changed days and explicit deletions from all write paths.
Each page SHALL respect a fixed upper bound and preserve atomic adjustments.
Android SHALL validate and commit a complete page, its remote records, pending comparisons and successor cursor together.

#### Scenario: Concurrent changes across pages

- **WHEN** a browser correction, Wicket deletion of the last activity on a day and an import commit before the bound and a mobile write commits afterwards
- **THEN** the current pass includes the first three effects including the deleted UUID and the next pass includes the mobile write
- **AND** no other owner's bookings appear

#### Scenario: Interrupted page

- **WHEN** applying a page fails after the first of two related changes
- **THEN** neither local change nor cursor advances and retry applies the complete result once
- **AND** duplicate or delayed pages cannot rewind newer state

#### Scenario: Expired cursor

- **WHEN** the server requires a new snapshot
- **THEN** Android replaces only the verified downloaded state and reconciles surviving edits against their preserved baselines
- **AND** absence alone cannot confirm deletion or acknowledge a dispatched operation

### Requirement: Guarded replication and receipts

The server SHALL commit a logical day command, changed rows, one day revision advance, journal effects and durable accepted receipt atomically.
It SHALL validate current owner rules, immutable identity and origin, affected revisions and dependency generations while allowing distinct replicated overlaps.
It SHALL freeze deterministic conflicts and rejections and replay the original outcome only for identical content in the authorised scope.

#### Scenario: Lost reply followed by correction

- **WHEN** an upload commits, its reply is lost, a web operator edits the same booking and the phone retries after restart
- **THEN** the server returns the original receipt without another write and the phone retains the later correction
- **AND** changed content under the same operation UUID fails

#### Scenario: Concurrent or failed delivery

- **WHEN** identical requests race or receipt storage fails during a paired adjustment
- **THEN** at most one result commits and a failed transaction leaves neither half, journal entry nor receipt
- **AND** a corrected frozen conflict requires a new operation identity

#### Scenario: Preserve domain constraints

- **WHEN** an edit changes origin, violates owner increments or placement, crosses a day boundary or transfers a ticket to an incompatible destination
- **THEN** the whole command fails without altering the day
- **AND** normal manual editing continues to reject newly introduced or increased clashes

### Requirement: Activity upload readiness

The deployment SHALL enable activity uploads only after completing web overlap editing in 24c.7e and exercising both editors against shared overlapping fixtures.
Catalogue uploads SHALL remain independent of this prerequisite.

#### Scenario: Verify readiness before granting activity writes

- **WHEN** the operator prepares to enable activity uploads
- **THEN** both editors must have demonstrated that the same overlapping bookings can be inspected and corrected independently while preserving identity and origin
- **AND** an existing catalogue grant alone cannot enable activity uploads

### Requirement: Visible reconciliation outcomes

Android SHALL retain inspectable durable history of overridden phone edits with date, affected identities, operation, reason and competing values including deletion.
It SHALL distinguish unresolved work from reporting warnings and avoid duplicate history or edits on repeated sync.

#### Scenario: Inspect a web decision

- **WHEN** competing notes are resolved and the app restarts
- **THEN** Local shows the winning text and the displaced phone text remains available in history
- **AND** repeating sync leaves the history, pending count and server revisions unchanged

#### Scenario: Report an overlap after successful sync

- **WHEN** distinct valid bookings overlap after all deliveries are acknowledged
- **THEN** both activities remain individually accessible with zero pending operations and a reporting warning
- **AND** correcting the overlap and syncing clears that warning without hiding an independent ticket issue
