# Tag Android activities with client tickets

[Activity 12 on the roadmap](../../../planned-changes/README.md)

## Why

Dan needs to record time quickly on his phone and connect it to one or more work items as he remembers them.
The [Causeway domain](../../../planned-changes/establish-timesheet-domain/proposal.md) shares ticket numbers across a client’s projects and leaves incomplete DSP breakdowns for reconciliation before export.

## What Changes

- Keep every ticket optional, including on DSP activities, with no extra step during tap, range or drag entry.
- Add a compact Tickets field below Project in the activity editor with removable chips, one-tap recent suggestions, search by number or title and inline creation by number alone.
- Share tickets across projects of one client automatically.
  Preserve punctuation, leading zeros and original spelling while matching trimmed numbers without regard to case.
- Allow an optional shared title and description on a ticket, separate from the activity note.
- Show ticket numbers on timeline cards when space permits and expose all tags to accessibility services.
- Save time, project, note and links together offline and restore them together with Undo and Redo.
  Count each activity once regardless of ticket count.
- Keep compatible tags on project changes and require explicit removal of incompatible tags before saving.
  Protect existing links when maintaining the project and client catalogue.

## Capabilities

### New Capabilities

- `activity-tickets` defines client-scoped identity, optional details, discovery and assignment.

### Modified Capabilities

- `daily-timeline` adds the picker, card labels and ticket-aware editing and history.
- `local-timesheet-storage` adds durable tickets, atomic link changes and a data-preserving upgrade.
- `project-management` protects tagged work when changing a project’s client.
- `client-management` protects clients referenced by reusable tickets.

## Impact

This change covers Android Compose, session history, Room, isolated examples and tests.
Monthly reporting keeps its existing calculation and gains regression coverage.
No backend, web, contract or network changes are required.
[Ticket hours](../../../planned-changes/allocate-ticket-hours/proposal.md), [pre-export reconciliation](../../../planned-changes/reconcile-activity-tickets/proposal.md) and [ticket transfers](../../../planned-changes/move-activity-tickets/proposal.md) remain separate backend activities.

## Pixel trial

1. Record 09:00–09:30 on DSP’s TDA1 without a ticket.
2. Add WI#123456, WI#123457 and WI#123458 and save all three despite having only two quarter-hours.
3. On a later TDA2 activity, reuse WI#123456 in one tap without opening the keyboard.
4. On ECP’s BA-CM (maint), create an independent WI#123456 and check that no DSP details appear.
5. Remove all tags from TDA1, undo, redo and reopen offline.
   TDA2 retains its link and TDA1 still contributes 30 minutes.
