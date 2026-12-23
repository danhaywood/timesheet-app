# Connect Android and download a read-only week

[Activity 24c.7](../README.md#android-and-web-synchronisation) · [Mobile sync plan](../synchronise-timesheets/proposal.md) · Deferred on 2026-12-23

## Before resuming

Implementation has not started.
The proposal, design, specification and tasks below reflect the earlier identity and authentication assumptions.
Revisit UUID matching and ticket allocations using the business keys and ticket membership defined in [24c.5a](../../changes/archive/2026-12-23-simplify-timesheet-identity/proposal.md).
Check the agreed 24c.6 contract against the current plan for Tailscale access, `myWeek(monday)` and local disconnect.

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
