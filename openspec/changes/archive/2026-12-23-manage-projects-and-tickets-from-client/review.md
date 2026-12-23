# Review of manage-projects-and-tickets-from-client

The baseline is proposal `4d29d27` after planning commit `7988e53`.
I reviewed Android commits `ea91bf0` and `707aa36`, the task updates and the manual testing pack.

## Regressions introduced by this change

### P2 — Resolved — Editing another client changed the project’s owner

Before the amendment, the new Edit button in `ClientDirectory.kt:59–66` made it possible to edit an existing client from the project picker.
In `WorkingTimeline.kt:217–220`, saving any client while a project draft existed selected that client and closed the picker.
Selecting DSP for a new project, reopening the picker and editing HAL would silently switch the project to HAL, a permanent assignment once saved.

I rechecked the fix in `WorkingTimeline.kt:220–223` at `707aa36`.
Only inline creation automatically selects the saved client.
Editing another client preserves the draft’s owner, while editing or removing the selected client refreshes or clears that choice by ID.
The new `ClientDirectoryTest.editingADifferentClientDoesNotSelectItForTheDraftProject` covers both an unrelated edit and a rename of the selected client.
No further regressions found.

## Pre-existing defects

No independent findings.

## Verification and open questions

I checked OpenSpec status, the change artifacts, current project and ticket requirements, the archived identity design, Room schema migration, draft navigation, ticket recency and changed tests.
The amended ticket search test enters `01` so the assertion for `WI#01` identifies the result row unambiguously.
`git diff --check 4d29d27 707aa36` passed.
This review was static.
Builds, emulator tests and interactive rotation checks were outside the independent review.
