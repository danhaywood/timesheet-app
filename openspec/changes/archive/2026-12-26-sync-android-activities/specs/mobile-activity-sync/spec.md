## ADDED Requirements

### Requirement: Manual activity exchange

When activity sync becomes available, Android SHALL extend the existing Local **Sync** action to activities across all dates for the verified installation.
It SHALL use the full catalogue reconciliation pass and require confirmed origin, owner, dataset, restore identity and compatible booking policy.
It SHALL preserve drafts, local changes, immutable activity UUID and creation origin while keeping Server preview read-only.

#### Scenario: Extend the catalogue action

- **WHEN** a verified user taps **Sync** with catalogue write permission alone
- **THEN** safe catalogue deliveries and activity downloads proceed while booking uploads remain pending
- **AND** the existing summary distinguishes catalogue and activity outcomes from the logical pending count

#### Scenario: Preserve read-only paths

- **WHEN** the user refreshes the Server timeline
- **THEN** Server refresh never uploads changes, modifies Local records or acknowledges outstanding work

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

### Requirement: Transactional activity downloads

Android SHALL validate and commit a complete page, its remote records, pending comparisons and successor cursor together.

#### Scenario: Interrupted page

- **WHEN** applying a page fails after the first of two related changes
- **THEN** neither local change nor cursor advances and retry applies the complete result once
- **AND** duplicate or delayed pages cannot rewind newer state

#### Scenario: Expired cursor

- **WHEN** the server requires a new snapshot
- **THEN** Android replaces only the verified downloaded state and reconciles surviving edits against their preserved baselines
- **AND** absence alone cannot confirm deletion or acknowledge a dispatched operation

#### Scenario: Replay after a later web correction

- **WHEN** a lost reply is recovered after a subsequent web correction
- **THEN** the phone uses the original receipt to acknowledge the upload without rewinding the newer downloaded state

### Requirement: Visible reconciliation outcomes

Android SHALL retain inspectable durable history of overridden phone edits with date, affected identities, operation, reason and competing values including deletion.
It SHALL distinguish unresolved work from reporting warnings and avoid duplicate history or edits on repeated sync.

#### Scenario: Record both deletion races

- **WHEN** a web correction supersedes a phone deletion or a web deletion supersedes a phone edit
- **THEN** Android records the displaced change as resolved in history and preserves the server result without resurrecting a deleted activity

#### Scenario: Inspect a web decision

- **WHEN** competing notes are resolved and the app restarts
- **THEN** Local shows the winning text and the displaced phone text remains available in history
- **AND** repeating sync leaves the history, pending count and server revisions unchanged

#### Scenario: Report an overlap after successful sync

- **WHEN** distinct valid bookings overlap after all deliveries are acknowledged
- **THEN** both activities remain individually accessible with zero pending operations and a reporting warning
- **AND** correcting the overlap and syncing clears that warning without hiding an independent ticket issue

### Requirement: Reconcile bookings by UUID and preserve paired edits

Android SHALL compare each booking with its last agreed values, preserve independent changes and prefer web corrections for incompatible edits to the same unit.
It SHALL freeze guarded requests before sending, replay uncertain deliveries unchanged within verified continuity and require a fresh operation UUID for a corrected conflict.
It SHALL preserve a boundary adjustment or ticket transfer as one atomic operation.

#### Scenario: Merge independent changes

- **WHEN** Android revises the interval and the web changes the notes for the same booking
- **THEN** both changes survive without changing the UUID or origin
- **AND** a later web correction to the same interval wins as a unit with the displaced interval recorded

#### Scenario: Correct one side of a boundary

- **WHEN** the web changes one endpoint affected by a queued shared boundary move
- **THEN** neither half of the phone move is applied independently and unrelated notes survive
- **AND** a failed ticket transfer likewise leaves no half-applied membership change

#### Scenario: Preserve membership intent

- **WHEN** a booking has linked tickets and Android sends an edit without membership
- **THEN** existing membership survives and only an explicit empty list clears the final ticket
- **AND** null membership cannot be sent as a clearing operation

#### Scenario: Correct a frozen conflict

- **WHEN** a command receives a definitive stale revision conflict after another web edit
- **THEN** Android compares the newest day against the agreed baseline before retrying any surviving change with a fresh operation UUID
- **AND** a mismatched receipt cannot acknowledge the new command
