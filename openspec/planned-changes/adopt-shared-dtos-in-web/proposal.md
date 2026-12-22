# Adopt generated read models in Compose Web

[Activity 24c.4 on the roadmap](../README.md) · [Mobile sync plan](../synchronise-timesheets/proposal.md) · Planned for IntelliJ on `backend`

## Scope

Use the [24c.3 Apollo library](../../changes/archive/2026-12-22-introduce-shared-kotlin-dtos/proposal.md) to consume the [24c.2 typed week](../../changes/archive/2026-12-22-align-causeway-timesheet-domain/proposal.md) in ConnectedWeek and the connected editor.
Preserve authorised owner selection separately from the selected week and keep the standalone sample independent.
Replace the old string-based weekly read and update the operation policy, GraphiQL examples and schema checks together.
Check the generated request against the real policy and pass response bytes directly to Apollo.
Reject partial or mismatched responses before changing the displayed week.

Use explicit write commands and conflict codecs.
Update browser commands and DayEdits comparisons together to preserve original base day, project and ticket revisions, operation identity and omitted versus cleared fields.
Support atomic activity project corrections, stable ticket link transfers and authoritative ticket reference checks.
Preserve existing transaction and receipt guarantees.

## Demonstration

Read all three owners’ weeks, including empty and unscheduled time.
Correct a booking, retry a lost reply and resolve a concurrent edit without losing ticket allocations.
Check that a failed project change rolls back, a transfer retains its link UUID and amount and a ticket referenced outside the week cannot be deleted.
Verify that the superseded read is disabled and the sample still runs without Causeway.
