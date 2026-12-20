# Allocate booked hours to tickets

[Roadmap](../README.md) · Outline proposal

## Why

DSP needs hours per work item while capture can leave ticket amounts open.
Build on the [domain model](../../changes/archive/2026-12-20-establish-timesheet-domain/proposal.md) so Wicket and Compose apply the same rules.

## Proposed scope

Offer a full allocation to a sole ticket and an explicit equal split for several tickets.
Calculate in whole owner increments and distribute any remainder deterministically.
Allow direct adjustments and clearing allocations while retaining links.
Disable splitting when the ticket count exceeds the available increments and explain the shortfall.
Keep the activity duration unchanged.
Treat existing figures as user input when the duration or links change and surface any mismatch before export.

## Demonstration

Split Dan's 1.00 h across three DSP work items into 0.50, 0.25 and 0.25 h.
Split Seb's 1.00 h into 0.34, 0.33 and 0.33 h.
For Dan's 0.50 h with three tickets, preserve the draft and explain that 0.75 h is required.

## Questions before implementation

Confirm when single-ticket assignment should be automatic and how to order remainder distribution.
