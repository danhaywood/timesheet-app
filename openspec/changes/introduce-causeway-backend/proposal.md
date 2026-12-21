## Why

The Compose week currently shows invented projects and intervals while Wicket holds the actual bookings.
[Activity 18](../../planned-changes/README.md) lets the operator edit the same working days in either view without losing time, ticket allocations or intervening edits.

## What Changes

- Add a signed-in weekly editor alongside the independent read-only [preview](../archive/2026-12-20-scaffold-compose-web/proposal.md).
- Select an authorised owner and week, navigate dates and show exact daily, weekly and project totals.
  Place timed work on the clock and list unscheduled work separately.
- Create, correct and delete activities, adjust a shared boundary and edit notes and client-scoped ticket links.
  Allow incomplete DSP breakdowns and preserve amounts on retained links.
- Expose scoped Causeway GraphQL Simple reads and transactional mutations using the [sync rules](../../specs/timesheet-sync-contract/spec.md).
  Show validation errors and concurrent changes without discarding drafts or replaying a successful edit twice.
- Protect the editor, Wicket and API on a VPS and retain bookings and operation receipts across production restarts.

## Capabilities

### New Capabilities

- `timesheet-web-api` covers authorised weekly reads, atomic edits, replay and protected hosting.

### Modified Capabilities

- `weekly-web-timeline` gains a connected editing mode while preserving the existing standalone sample.

## Impact

Changes span the Kotlin/Wasm app in web/, the Causeway domain and webapp in backend/, their tests and deployment instructions.
Reuse Wicket for catalogue administration and manual allocation amounts.
Activities 19–22 retain imports, reconciliation controls, ticket transfers and Android synchronisation.
No change to the mobile wire format or deployment to a live VPS is proposed.

## Demonstration

Create a DSP project and Dan's morning booking in Wicket, refresh Compose and change its notes and ticket links.
Refresh Wicket to verify the same activity and totals, then demonstrate an overlap rejection, a lost acknowledgement and denied anonymous access.
Switch to Seb and Andi during the demo week of 14 December 2026 to check duration-only and minute-accurate work.
