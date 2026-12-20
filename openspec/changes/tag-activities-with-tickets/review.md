# Activity 12 review — tag-activities-with-tickets

The comparison starts at proposal `bcb005e` above `9718b03`.
It covers the model, Room migration and history changes through `b92b45d` and the editor and timeline changes in `80bd45c`, ticket field, checklist and tests.

## Regressions introduced by this change

No open regressions remain.

### Resolved P2 — Exclude other dates’ rankings from write verification

At `android/app/src/main/java/com/danhaywood/timesheetapp/TimesheetDatabase.kt:142–147` and `android/app/src/main/java/com/danhaywood/timesheetapp/WorkingTimeline.kt:260–266`, day comparisons initially depended on the last ticket use and tagged projects on unrelated dates.
Before this change a committed edit could be verified even if another date’s activities changed.
If a write commits, its acknowledgement is lost and a different day then adds a link, reconciliation could reload the saved day as a conflict and drop the Undo step.
The revised comparison at lines 69–73 checks the intended day and ticket writes independently of derived rankings.
The fake-store test now changes other dates’ rankings during acknowledgement loss.

### Resolved P2 — Preserve pending details across a ticket conflict

At `android/app/src/main/java/com/danhaywood/timesheetapp/AllocationDraft.kt:79–88`, concurrent creation of the same number or an edit to shared details initially rebound the draft to the saved record and removed locally typed title and description.
Activity drafts previously contained no shared ticket fields.
The revised draft at lines 88–103 retains the typed fields against the refreshed identity.
`android/app/src/main/java/com/danhaywood/timesheetapp/TicketField.kt:137–162` provides explicit review before replacing either version.

### Resolved P2 — Distinguish same-number removal actions

At `android/app/src/main/java/com/danhaywood/timesheetapp/TicketField.kt:49–58`, a switch from DSP to ECP can leave two PF-123 chips until the user removes the incompatible one.
The initial controls had identical removal labels, so a screen reader could not distinguish the wrong-client link.
The revised controls at lines 41–58 identify the incompatible choice by client scope.

## Pre-existing defects

No pre-existing defects identified in the reviewed paths.

## Verification and open questions

Strict OpenSpec validation and the diff whitespace check against the proposal passed.
The review traced migration, identity, selection, history restoration, project and client protection, reporting and recovery through source and tests.
Build and device execution belong to the implementation checks.
Physical Pixel behaviour and spoken accessibility feedback were outside this review.
