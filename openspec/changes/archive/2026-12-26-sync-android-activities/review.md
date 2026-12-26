# Review of sync-android-activities

Compared baseline `44fdabf`, the parent of proposal `3d47403`, through the final implementation `05ea6f5` with manual checks and task updates at `831c83b`.
Excluded the temporary disposable rehearsal harness.

## Regressions introduced by this change

No open regressions remain after static recheck.

### P1 · Propagate web decisions across connected pairs · Resolved

Previously, shifting both shared boundaries of three synced bookings and shortening the third on the web could leave the first booking extended alone.
The catalogue-only baseline had kept both edits together locally.
At `android/app/src/main/java/com/danhaywood/timesheetapp/ActivityStorage.kt:177–193` the comparison now propagates web decisions, holds and staging across connected pairs before writing any row.
Reviewed `lastWebChangeCannotLeaveHalfOfEarlierPair` and traced the staged creation path.

### P1 · Preserve offline creation across a paired web conflict · Resolved

At `android/app/src/main/java/com/danhaywood/timesheetapp/ActivityStorage.kt:156–175` the sender stages a missing creation before comparing the pair.
The original implementation passed an absent server side to paired comparison when an offline booking was created next to a synced booking and their boundary moved.
A competing web interval on the synced side could erase the new booking and resolve its creation, whereas catalogue-only sync left both intact.
Reviewed the new `createBeforeBoundaryThenApplyWebOverride` case.

### P2 · Dispatch adjacent boundary moves in order · Resolved

The initial sender compared both outside endpoints with the final state, holding two valid consecutive moves indefinitely.
At `android/app/src/main/java/com/danhaywood/timesheetapp/ActivityDelivery.kt:43–52` and `:138–147`, the sender now projects the earlier queued boundary and preserves later work.
Reviewed `adjacentBoundariesUseSuccessiveDayRevisions` for the ordinary case without a competing web change.

### P2 · Re-establish proven agreement after reviewed recovery · Resolved

Rotating the restore UUID previously left the new scope empty and put even unchanged matched bookings into permanent identity review.
At `android/app/src/main/java/com/danhaywood/timesheetapp/AssociationStorage.kt:135–140` the recovery copies evidence from the confirmed predecessor.
At `android/app/src/main/java/com/danhaywood/timesheetapp/ActivityStorage.kt:129–137` a fresh snapshot must verify date, identity, values and generations.
Reviewed `reviewedRestoreRequiresMatchingActivityEvidence`.

## Pre-existing defects

No independent pre-existing defects identified.

## Verification and open questions

Inspected the proposal and deltas, manual pack, shared comparison and command codecs, the prior catalogue and pending workflows, Room operations, UI and test changes.
Rechecked readable correction values including deletions in `android/app/src/main/java/com/danhaywood/timesheetapp/ActivityStorage.kt:13–19` and `:217–222`.
Verified that activity page decoding runs on the default dispatcher in `android/app/src/main/java/com/danhaywood/timesheetapp/ActivitySync.kt:33–36`.
This was a static review only.
No tests were run by the reviewer.
