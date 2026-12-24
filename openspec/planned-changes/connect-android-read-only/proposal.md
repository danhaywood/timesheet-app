# Connect Android and download a read-only week

[Activity 24c.7](../README.md#android-and-web-synchronisation) · [Mobile sync plan](../synchronise-timesheets/proposal.md) · Superseded on 2026-12-24

## Historical scope

24c.7a and 24c.7b delivered connection and preview separately.
The [revised roadmap](../README.md#android-and-web-synchronisation) replaces first-sync comparison with a coordinated clean baseline in 24d.1.
The original draft below is retained for context.

## Why

[24c.5](../../changes/archive/2026-12-22-align-android-timesheet-domain/proposal.md) can map a validated response offline.
Dan needs to inspect the server week and compare identities with existing phone data before trusting a first sync.

## What Changes

- Add connection settings, sign-in, logout and recovery from expiry or revocation under the 24c.6 mobile contract.
- Request Dan’s selected week and catalogue through the shared typed query and show a separate read-only preview.
- Compare starter identities, existing local work and pending changes, highlighting uncertain matches and unsupported records.
- Save explicitly confirmed identity associations separately for later reconciliation without importing server data or sending edits.

## Capabilities

### New Capabilities

- `android-week-preview` covers the mobile session, selection and display of a complete week, failure handling and first-sync identity review.

### Modified Capabilities

None.
The [weekly mapper](../../specs/android-week-mapping/spec.md) and [pending edits](../../specs/pending-edits/spec.md) retain their current guarantees.

## Impact

Android UI, networking, app-private association storage and tests change on `main`.
Live integration requires the agreed authentication contract and a running implementation for acceptance testing.
Uploads, application of server changes and deletion propagation remain in [24d](../sync-android-edits/proposal.md).
