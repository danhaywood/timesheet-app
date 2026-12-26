## Why

[24d.2b](../archive/2026-12-26-sync-android-activities/proposal.md) lets Dan exchange offline bookings and web corrections, but he must remember to run Sync and inspect its result.
[24e](../../planned-changes/resolve-sync-conflicts/proposal.md) brings automatic delivery and recovery together so a problem discovered in the background remains actionable when he returns.

## What Changes

- Schedule sync 30 seconds after the last committed edit, promptly on backgrounding with work, on eligible resume and reconnect, and approximately hourly.
- Coordinate automatic delivery with **Sync** and **Sync now**, preserving offline launch, active drafts and independent Server preview.
- Show freshness or pending work within the existing two-row header and open a durable sync dashboard from Local status.
- Show waiting and blocked edits alongside catalogue discrepancies in **Outstanding work**, with reasons, attempted values and routes to the existing editors.
- Keep unrelated work moving and retain correction history and reporting warnings separately.
- Defer explicit catalogue reassociation.
  Correcting one booking can change its project without relinking the missing catalogue record or rewriting other bookings.

## Capabilities

### New Capabilities

- `android-background-sync` covers scheduling, coordination, durable outcomes and safe retries.

### Modified Capabilities

- `android-backend-connection` permits automatic exchange through a verified saved binding while keeping connection checks explicit.
- `android-catalogue-association` permits subsequent authorised automatic delivery after confirmed association.
- `android-catalogue-refresh` shares the complete catalogue pass and progress across manual and automatic requests.
- `android-week-preview` updates compact Local status and its dashboard while preserving Server isolation.
- `pending-edits` adds durable outstanding work review and correction of blocked saves.
- `local-timesheet-storage` distinguishes private device persistence from verified sync status.

## Impact

Extend Android Room 18, the connection and sync services, lifecycle handling, timeline header and existing editors.
Add AndroidX WorkManager for durable scheduling.
Reuse the existing private mobile operations, independent grants and shared comparison rules without backend or wire format changes.
