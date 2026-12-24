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
