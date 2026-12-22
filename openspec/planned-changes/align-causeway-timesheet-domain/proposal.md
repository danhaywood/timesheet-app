# Align Causeway and Compose Web with the shared week contract

[Activity 24c.3 on the roadmap](../README.md) · [Mobile sync plan](../synchronise-timesheets/proposal.md) · Outline proposal

## Scope

Evolve the existing Java WeekView and its Compose Web consumer together using the single weekly contract from 24c.2.
Decode the weekly response with the shared Kotlin DTOs in ConnectedWeek and the connected editor.
Keep authorised web owner selection separate from each single-owner week.
Update browser commands and DayEdits comparisons together, preserving the original base day, project and ticket revisions and the distinction between omitted and explicitly cleared fields.
Expose independent clients, full project and ticket details and exact bookings.
Add project descriptions, remove independent activity archiving without losing bookings and update affected imports and domain requirements.
Support atomic activity project corrections, stable link transfers and remote ticket reference checks.

## Demonstration

Compare authorised weekly responses for Dan, Seb and Andi with the shared fixtures and decode them in Compose Web.
Correct a booking, retry a lost reply and resolve a concurrent edit without losing ticket allocations.
Verify historical bookings survive the migration and that stale edits still trigger the expected conflicts.
