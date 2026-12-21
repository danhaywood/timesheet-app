## Context

The [proposal](proposal.md) builds on the [working-day design](../archive/2026-12-20-establish-timesheet-domain/design.md).
ActivityTicket already holds nullable decimal hours and supports manual allocation.
Activity derives export status from the current links, owner increment and client policy.

## Goals / Non-Goals

Provide one reusable operation for timed and duration-only bookings in Causeway.
Keep incomplete capture possible and leave the reconciliation slider, imports, Compose integration and sync for later changes.

## Decisions

### Require an explicit choice

Expose an authenticated Wicket action on Activity for assigning the full duration to one ticket or splitting equally across all tickets.
Make replacement of existing amounts clear in the action description.
Automatic assignment on linking or unlinking would obscure missing data and could overwrite a deliberate partial amount.
Keep ActivityTicket.allocate for individual changes, including clearing with a blank value.

### Divide whole increments

Compute the exact integer quotient of booked decimal hours and the owner's increment.
For N links, divide that count by N and give one extra increment to each of the first remainder links.
Multiply by the increment to recover decimal hours.
Independent rounding of decimal shares could lose time or produce invalid quarter hours.

Sort a copy of the links by the stored ticket number using Java String.compareTo.
Numbers are unique within the activity's client, and textual order handles identifiers with leading zeros or letters.
Insertion order could change after reload and numeric parsing would discard meaningful distinctions.

### Validate and apply together

Share the calculation between Causeway's disable reason and the domain action, rechecking at execution.
Reject zero links before division.
If there are fewer increments than links, report the minimum duration and the additional hours required.
Build all shares before changing any link, then apply them in one transaction through the working day's existing change tracking.
Avoid separate commits per ticket, which could leave a partial split after a stale edit.
Reuse the live export status and existing persistence model.

## Risks / Trade-offs

- Textual order puts 10 before 2.
  Explain the order in Wicket and test it across reloads.
- Replacing a manual breakdown can lose deliberate adjustments.
  Require explicit invocation and leave corrections and link changes independent.
- A concurrent edit can invalidate a previously available action.
  Verify that optimistic locking rolls back the entire split.
