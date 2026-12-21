## Context

The [existing model](../archive/2026-12-20-establish-timesheet-domain/design.md) derives time alignment and activity endpoints from decimal hours.
One minute cannot be represented exactly as a two-decimal hour value.
WorkingDay also sums Activity.getHours() and divides boundary adjustments by 3600, so changing only the starter data would still lose precision or fail for a one-minute adjustment.

## Goals / Non-Goals

Preserve exact inputs through editing, persistence and aggregation while keeping Dan's existing workflow.
Leave spreadsheet parsing, automatic mapping, reconciliation controls and file generation to later activities.

## Decisions

### Configure the owner

Store the booking rule on TimesheetOwner and expose it through owner creation.
Retain decimal increments for Dan (0.25 h) and Seb (0.50 h) and support whole-minute entry for Andi.
Select by configuration so renaming an owner cannot change validation.
Keep duration-only capture available and never infer a clock time from Seb's hours.

### Preserve the interval

Use integer seconds for exact elapsed time because the existing two-decimal increments are also whole seconds.
Store the start where supplied and derive the exclusive end from the exact duration, including 24:00.
Accept start and end directly in Wicket for minute-based bookings and corrections.
Check same-day bounds, alignment and overlaps before mutating a day.
Use the same exact units for shared boundaries and explicit ticket amounts so a full-duration link can represent 215 minutes exactly.
Keep optional ECP links independent of DSP readiness.

### Round only the requested total

Sum exact durations for each requested day, project, client or reporting group and divide by 3600 once for decimal display.
Never feed rounded activity or day values back into a larger total or an edit.
For Andi on 28 April, 28 + 52 + 81 + 88 minutes gives 249 minutes or 4.15 h.
Adding the four individually rounded values would give 4.16 h.

## Risks / Trade-offs

- Existing decimal APIs can silently change a time when a displayed value is saved again.
  Test reloading and editing an unchanged interval through Wicket.
- Changing persistence affects existing records.
  The current application uses disposable in-memory H2, so recreate the development schema and fixtures on restart.
  Any future persistent installation would need a separate migration before changing storage.
