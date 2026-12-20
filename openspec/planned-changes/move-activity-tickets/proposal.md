# Move tickets between activities in a working day

[Roadmap](../README.md) · Outline proposal

## Why

Dan may remember that work on a ticket occurred later in the day and need to correct its association without moving booked time.

## Proposed scope

Let Dan drag a ticket chip to another activity in the same owner's working day in Compose for Web.
Offer an equivalent action without dragging.
Highlight eligible destinations and reject a different client or a duplicate ticket link.
Perform the move atomically through WorkingDay and leave activity times, durations and notes intact.
Recheck both activities for export readiness and allow incomplete results to be saved.

## Demonstration

Move WI#123456 from a 30-minute TDA1 activity with three tickets to a later TDA2 activity.
Verify that the original now has room for two 15-minute allocations and the day total is unchanged.
Reject a drop on an ECP activity without modifying either side.

## Questions before implementation

Should a separate copy action retain the source link?
How should a move handle existing allocated hours on either side?
