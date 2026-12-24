## Why

[24d.1a](../../../planned-changes/sync-android-edits/proposal.md#24d1a-first-launch-and-baseline) gives a new phone the same starting catalogue as the web editor, including any changes made since PostgreSQL was seeded.
The last agreed values will let later sync distinguish an offline change from a web correction.

## What Changes

- **BREAKING** Require a verified private connection and explicit setup before using a fresh working installation.
  Keep an isolated sample available offline.
- Check the current week once, show the verified owner, recording rules and catalogue counts, then let the user choose **Get started** or **Change server**.
- Commit the complete authorised catalogue, owner, references, common baseline and setup marker together using the checked response.
  Leave bookings in the separate Server preview and create no pending edits.
- Open Local today immediately after setup and on every subsequent launch, even when disconnected.
- Preserve pre-existing Android installations offline without automatically replacing data or claiming a common baseline.

## Capabilities

### New Capabilities

- `android-catalogue-bootstrap` defines first-launch setup, confirmation, atomic installation and recovery.

### Modified Capabilities

- `android-backend-connection` distinguishes the setup check from later connection checks and preserves the existing owner safeguards.
- `local-timesheet-storage` replaces fresh working starters with a durable server baseline and protects upgraded installations.
- `daily-timeline` scopes normal offline launch to phones with an existing working store.
- `android-week-preview` scopes automatic Local startup to the working timeline after the setup decision.
- `android-agent-workflow` makes fresh setup and subsequent offline launch reproducible on a disposable emulator.

## Impact

Android Compose, the connection controller, Room migration, test fixtures and the emulator guide change.
Reuse the existing authenticated MyWeek operation and shared decoder without backend, GraphQL or PostgreSQL changes.
Catalogue refresh, dataset identity, uploads, conflict resolution and activity replication remain in 24d.1b onwards.
No deployment or device reset is part of this change.
