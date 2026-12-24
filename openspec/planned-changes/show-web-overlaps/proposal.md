# Display and correct overlaps in the web editor

[Roadmap](../README.md#android-and-web-synchronisation) · 24c.7e · Outline proposal

## Scope

Complete this change and exercise both editors before enabling [activity uploads in 24d.2](../sync-android-edits/proposal.md#24d2-activities-and-concurrent-edits).
Catalogue uploads in 24d.1d can proceed independently.

Apply [owner policy and provenance](../define-activity-recording-rules/proposal.md) in the editable weekly web timeline.
Show timed lanes for Dan and Andi and duration-only entries for Seb.
Make all overlapping bookings visible and individually accessible, including by keyboard.
Show affected intervals and their reporting impact.
Allow corrections without changing creation origin or inventing placement.
Prevent new manual clashes while allowing existing clashes to be reduced in stages.
Keep shared boundary changes atomic and available only for unambiguous pairs.

## Demonstration

Use a shared fixture to open a day with overlapping bookings from different clients in both editors.
Show a provisional report with warnings and prevent finalisation.
Correct the clash on the web and verify both activities retain their UUIDs and origins.
Confirm the overlap warning clears and any independent ticket issue remains.
