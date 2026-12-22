# Independent review of adopt-shared-dtos-in-web

Reviewed the final local implementation on `backend` against baseline `4cf2872`, including proposal `3921e05`, local Web fixes, task ticks and the completed manual pack.

## Regressions introduced by this change

Both P2 findings are resolved in the reviewed tree.

### P2 Keep incompatible concurrent links visible during conflict resolution — resolved

Previously existing bookings had a fixed project.
The initial cross-client correction could merge a concurrent DSP ticket into an ECP draft while hiding the ticket and preventing a switch back.
The revised form at `web/src/wasmJsMain/kotlin/Editor.kt:444–455` exposes the incompatible ticket with its allocation and offers removal or restoration.
The restoration at `web/src/commonMain/kotlin/ConnectedWeek.kt:129–136` uses the refreshed source project and membership while retaining drafted notes.
The test at `web/src/commonTest/kotlin/ConnectedWeekTest.kt:113–128` checks preservation of 900 seconds and explicit removal.
MT-9 covers the same operator decision with a 0.75 h allocation.

### P2 Identify the persisted project when confirming deletion — resolved

Enabling project changes on existing activities initially allowed a tentative TDA2 choice to appear in the deletion prompt for a TDA1 booking.
The Delete handler at `web/src/wasmJsMain/kotlin/Editor.kt:500` now restores the saved project before displaying the confirmation at line 409.
The test at `web/src/commonTest/kotlin/ConnectedWeekTest.kt:129–139` verifies agreement with the delete command.
MT-10 checks the prompt and cancellation.

## Pre-existing defects

No independent findings.

## Verification and open questions

Checked the proposal, design, deltas, tasks, related synced specs, prior shared-client design, Git history, manual pack and affected code and tests.
Ran `git diff --check 4cf2872` successfully.
Rechecked both fixes by static tracing without independently running builds or browser scenarios.
No additional requirement gaps identified.
