# Android catalogue sync

## Purpose

Reconcile the complete catalogue on demand while preserving offline edits and recording web corrections.

## Requirements

### Requirement: Reconcile catalogue values automatically

Android SHALL compare the last agreed baseline, current working values and verified full catalogue by kind, immutable business key and generation.
It SHALL combine independent edits, keep one-sided changes and prefer the web for incompatible changes to the same field.
It SHALL retain displaced values in durable Local correction history, separate from acknowledgements.

#### Scenario: Merge independent fields

- **WHEN** Android changes TDA1's colour and the web changes its description from the same baseline
- **THEN** an authorised sync converges both replicas on the phone colour and web description without asking for a choice
- **AND** repeating sync produces no further command, working change or duplicate history

#### Scenario: Web corrects the same field

- **WHEN** both sides change a description differently and Android also changes the ordered aliases
- **THEN** the web description wins and the independent alias order survives
- **AND** offline history after restart shows the record, field, prior phone value, winning value and time
- **AND** the displaced intent is explicitly resolved without claiming an upload

#### Scenario: Preserve a phone-only change

- **WHEN** the server has left a ticket summary unchanged and the phone explicitly clears it
- **THEN** the cleared value is eligible for upload with its verified references even if the server revised another field

### Requirement: Retain ambiguous information

Android SHALL require matching deletion evidence for a remote removal and explicit local intent for an outgoing deletion.
It SHALL preserve historical links, hold unsafe ownership, identity or dependency changes and allow unrelated eligible work to continue.

#### Scenario: Missing project versus deletion

- **WHEN** BA-M-ESTUIX disappears without a matching marker and another unused unmodified ticket has a matching deletion marker
- **THEN** sync keeps the project and its bookings without recreating it remotely and applies the safe ticket removal
- **AND** a removal that would orphan a booking is held with its reason

#### Scenario: Reused ticket number

- **WHEN** a new generation at revision zero reuses a deleted ticket number with outstanding local edits
- **THEN** those edits and existing links remain attached to the original identity for review and unrelated projects can sync

#### Scenario: Concurrent deletion and correction

- **WHEN** a verified web change conflicts with a local deletion or a verified web deletion conflicts with a phone edit
- **THEN** the web outcome wins where references remain safe and the displaced phone intent is recorded
- **AND** unsafe outcomes remain pending for review

### Requirement: Deliver authorised catalogue commands reliably

Android SHALL send only verified, authorised client, project and ticket commands using ApplyCatalogueChange.
It SHALL persist the exact command, operation UUID and covered edit parts before dispatch and require a complete matching accepted receipt to acknowledge delivery.
It SHALL preserve newer edits and baselines and isolate definitive rejections from uncertain replies.

#### Scenario: Publish an unused project and its parent

- **WHEN** a phone-created client has no queued create command and an unused project and ticket depend on it
- **THEN** sync publishes the proven local client first and uses its accepted generation and revision for the children
- **AND** new clients default to OPTIONAL unless explicitly configured and missing ticket policy is resolved before sending
- **AND** existing explicit policies and full ticket numbers survive

#### Scenario: Read without write access

- **WHEN** MyCatalogue reports no write permission or permission is withdrawn during delivery
- **THEN** no further commands are sent after denial and the app explains outstanding uploads
- **AND** safe reads remain available and pending edits survive restart

#### Scenario: Lose a reply and restart

- **WHEN** the mini accepts a project creation but the reply is lost and the phone restarts
- **THEN** the next authorised pass verifies continuity and retries the identical command with its original UUID before reconciling that project
- **AND** a matching acceptance delivers it once without regressing a newer revision or discarding a subsequent edit
- **AND** a malformed or mismatched response or matching downloaded values cannot acknowledge it

#### Scenario: Correct a rejected request

- **WHEN** a command receives a definitive conflict or rejection
- **THEN** the failed outcome remains recorded and the affected intent is reviewed against fresh evidence
- **AND** any corrected request uses a fresh UUID and unrelated eligible changes can proceed
