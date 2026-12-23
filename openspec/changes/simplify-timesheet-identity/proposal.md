# Simplify timesheet identity and ticket capture

[Roadmap](../../planned-changes/README.md) · [Mobile sync plan](../../planned-changes/synchronise-timesheets/proposal.md) · Activity 24c.5a

## Why

Android and Causeway need to recognise the same catalogue entries even when created independently.
Dan needs to record an hour against several possible tickets without deciding the split during capture or inflating the day’s total.

## What Changes

- **BREAKING** Use immutable client and globally unique project codes, globally unique ticket numbers, owner and local date for days, and client code and start date for invoicing periods.
- Keep UUIDs for activities and pending operations and reserve stable email for the mobile owner.
- **BREAKING** Replace ActivityTicket records and amounts with distinct comma-separated ticket numbers on each activity and a list in the typed exchange.
- Allow any number of compatible tickets at capture and mark DSP activities ready only with exactly one.
- Migrate existing bookings, details and offline work safely, stopping for review wherever conversion would lose information.

## Capabilities

### New Capabilities

- `timesheet-identity-migration` covers preflight, lossless conversion and recovery across both stores.

### Modified Capabilities

- `timesheet-domain` defines business keys, ownership and readiness.
- `invoicing-periods` supports changes to the composite key.
- `activity-tickets` defines global numbers and activity membership.
- `client-management` separates immutable codes from editable names.
- `project-management` fixes codes at creation.
- `client-ticket-prefix` distinguishes entry shorthand from stored keys.
- `timesheet-sync-contract` defines references, revisions and membership patches.
- `timesheet-web-api` updates weekly reads, atomic corrections and deletion checks.
- `shared-week-dtos` validates typed reads and writes on both targets.
- `weekly-web-timeline` captures multiple numbers and shows readiness.
- `android-week-mapping` maps business references offline.
- `local-timesheet-storage` stores codes and membership transactionally.
- `pending-edits` preserves operation identity and history.
- `daily-timeline` restores membership and project codes through edits.
- `monthly-totals` groups time by stable codes.
- `seb-dsp-timesheet-import` preserves each supplied duration as a separate booking.
- `andi-ecp-timesheet-import` preserves untagged bookings.

## Impact

Coordinate Causeway persistence and Wicket, the GraphQL schema and fixtures, shared Kotlin, Compose Web and Android Room in one release.
[Mobile authentication](../../planned-changes/introduce-mobile-authentication/proposal.md), network sync and [reporting reconciliation](../../planned-changes/reconcile-activity-tickets/proposal.md) remain separate changes.
