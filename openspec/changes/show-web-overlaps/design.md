## Context

The [proposal](proposal.md) builds on the [Android overlap design](../archive/2026-12-24-show-android-overlaps/design.md) and the [backend replication contract](../archive/2026-12-24-sync-timesheet-activities/design.md).
ConnectedWeek already retains origins by UUID and finds a unique ending and starting activity for a boundary.
Editor.kt draws each timed row at full width inside a day and provides a separate Activities list.
WorkingDay enforces pairwise intersection limits and DayReport already supports provisional results and finalisation.

## Goals / Non-Goals

Make every saved activity inspectable and correctable in the connected week while explaining the reporting consequences of a clash.
Keep the standalone sample, Android changes, new reporting endpoints, export workflow and mobile grants outside this change.

## Decisions

### Derive layout from a complete owner day

Build a pure web common Kotlin projection keyed by UUID from each validated day.
Use exact local seconds and half-open intervals, ending at most at 24:00.
Keep duration-only entries in the list and totals with no clock position.
Use recordsTimes and the owner increment for input rather than inferring policy from names or the presence of a clash.

Sort timed rows by start then UUID and split groups when the next start reaches the furthest end so far.
Within each group follow Android's lane preference for ANDROID entries, then WEB and IMPORT together, using start and UUID within each tier.
Reserve lane zero for mutually compatible entries in that order and place remaining rows chronologically in the first free secondary lane.
Keep widths constant within a group and restore full width after it.
This can cost an extra lane but keeps independently captured bookings in familiar positions.
Origin never decides which edit wins.

### Keep a complete selection path

Use the existing Activities list as the keyboard equivalent of the timeline.
Give each item an accessible label including date, interval or duration, project, origin and warning state, distinguishing identical entries by an ordinal and exposing the full UUID in details.
Tab to each item, use Enter or Space to edit, and return focus to the originating entry or its day if deleted.
Keep the selected UUID stable when the lane order changes.
Use compact markers for short bars, clip labels within their lanes and allow horizontal scrolling with aligned day headers when lanes would become unusably narrow.
Expanding the underlying time rectangle for hit testing could make neighbouring entries unreachable.
Show warning text alongside colour and provide the full details through the list.

### Explain provisional totals

Sweep sorted endpoints with ends before starts and track active UUIDs to mark segments with at least two bookings.
Merge contiguous warning segments for display while retaining each booking's actual affected spans.
Count each duration once in existing booked totals and compute distinct timed seconds from the union.
Excess is timed seconds booked minus that union, keeping duration-only work out of both operands.
Calculate clashes across clients before any project selection.
Keep ordinary inclusion rules for displayed totals and identify the scope of the complete-day figures.
Use saved data for provisional figures and label draft feedback separately.
Recompute on accepted refresh, correction or deletion and clear old results on owner or week changes.
Use DayReport.preview and DayReport.finalise on current data in integration tests to verify parity and blocking.
The browser shows provisional information only and cannot authorise finalisation.

### Validate the proposed day

For each pair touched by an edit compare intersection seconds before and after, using zero for an absent pair.
An increase blocks the edit even when overall excess falls.
Name the affected intervals, retain the draft and allow notes-only edits, reductions or deletion.
Use the existing adjacent lookup and one boundary command for a unique pair, evaluating both changed rows against the same day.
Keep the original revision guards, operation identity on retry and conflict recovery if the day changed concurrently.
The backend remains authoritative for every Save.

## Risks / Trade-offs

- Browser and Java calculations can diverge → compare shared fixture expectations for exact seconds, three-way clashes and hidden excluded work.
- Dense lanes can obscure text → exercise keyboard selection, enlarged text and minute-long entries in a real browser.
- A successful Save can leave reporting blocked → show ticket and overlap warnings separately from delivery and save status.

## Migration Plan

Use a disposable fixture matching [24d.2b MT-6](../../planned-changes/sync-android-activities/manual-tests.md#mt-6-overlap-readiness-and-reporting) on 20 December 2026 for Dan.
Seed stable distinct UUIDs for ANDROID DSP TDA1 at 10:00–11:00 without a ticket and WEB ECP DP-CP-UPGDT at 10:30–11:30 using a test-only trusted path.
Provide fresh copies for a staged correction and the direct move to 11:00–12:00.
Verify the web flow and backend reporting here and record the reusable data and steps for the later Android rehearsal.
Deploy or roll back the bundled editor with the backend release without migrating data.
Keep activity uploads disabled pending the two-editor check in 24d.2b.

## Open Questions

No blocking decisions remain.
