# Define owner time rules, activity origin and overlap reporting

[Roadmap](../README.md#android-and-web-synchronisation) · 24c.7c · Outline proposal

## Owner policy and provenance

Add `TimesheetOwner.recordsTimes` independently of booking precision.

| Owner | recordsTimes | Required input | Precision |
| --- | --- | --- | --- |
| Dan | true | Start and duration | 15 minutes |
| Andi | true | Start and duration | Whole minutes |
| Seb | false | Duration without a start | 30 minutes |

Enforce this rule on every write, including imports and sync.
Never displace Dan's work into unscheduled time to resolve a clash.
Preserve Andi's exact imported times and Seb's duration-only imports.
Require a deliberate migration to change the policy once bookings exist.

Assign immutable `Activity.origin` at creation using `ANDROID`, `WEB` or `IMPORT`.
Preserve the original channel and activity UUID through corrections, retries, downloads and device replacement.
An Android booking corrected on the web remains Android-originated.
Use revisions and the common baseline for reconciliation.
24d.2a uses agreed values, revisions and receipts without separate last-modification metadata.

## Recording and reporting

Revise the [domain](../../specs/timesheet-domain/spec.md) and [sync contract](../../specs/timesheet-sync-contract/spec.md) to accept individually valid activities that overlap after replication.
Carry owner policy and origin through persistence, the weekly exchange, generated models and both readers.
Preserve positive durations, owner increments, valid day bounds and atomic boundary edits.
Keep existing import checks and prevent manual edits from introducing or worsening clashes.
Permit unrelated corrections, reduction in stages, deletion and full resolution.

Detect intersecting half-open intervals per owner and date across all clients and projects, including work excluded from ordinary totals.
Adjacent intervals do not clash.
Derive overlap warnings independently of ticket readiness and clear them when the clash disappears.
Show affected bookings in provisional reports and block finalisation for affected work, even when the other booking lies outside the report filter.
Keep exact project and client durations without automatic trimming or redistribution.
Calculate excess booked time as summed timed durations minus the duration of their union, including for three-way overlaps.

## Demonstration

Synchronise two distinct bookings for 09:00–10:00 and 09:30–10:30.
Show two booked hours, 90 distinct minutes and 30 excess minutes with no pending sync operation.
Correct their boundary and verify that any outstanding DSP ticket issue remains visible.
Reject an unplaced booking for Dan or Andi and a timed booking for Seb.
