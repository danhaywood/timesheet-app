# Independent review of define-timesheet-sync-contract

Baseline `f9a186c` follows the backend merge at `1b5043c`.
Rechecked the revised implementation at `759c95c` and the manual pack through `11f0af3` with only this report untracked.
The baseline reserved contract/ for future use, so the findings concern new executable examples only.

## Regressions introduced by this change

No open findings.

### Resolved P1 — Preserve corrected operations across unrelated Undo

`contract/src/test/kotlin/RecoveryTest.kt:67–73`

Previously, undoing an unrelated unsent edit after conflict resolution could restore an obsolete queue snapshot and silently discard the corrected operation.
Resolution now invalidates both history stacks and requires a fresh replacement ID.
The new test verifies that both pending operations survive an attempted Undo.

### Resolved P2 — Freeze the outcome of a conflicting operation

`contract/src/test/kotlin/Domain.kt:127–143`

Previously, replay could apply a rejected edit after its blocker disappeared.
The server now retains conflicts alongside successful receipts.
The test checks identical replay after the web edit is reversed and rejects modified content under the original ID.

## Pre-existing defects

No findings in scope.

## Verification and open questions

Reviewed the implementation, specifications, archived domain context and manual scenarios.
Strict change validation and `git diff --check f9a186c` passed.
Rechecked both fixes against MT-10 and its regression test in `contract/src/test/kotlin/RecoveryTest.kt:140–157`.
I did not independently run Maven, Android or live services.

### Causeway viewer extension

Reviewed the clean worktree at `5fa3e04` against `22a358e`, including the viewer profile, implementation `3160bed`, revised artifacts and MT-11.
No new regressions or additional pre-existing defects were found in the comparison.
I checked the successful Maven reactor log and independently counted the generated read traces.
Restful Objects took 12 requests and returned 61,789 body bytes.
Simple and Rich each took three requests and returned 990 and 1,318 bytes respectively.
Both schemas use Rich boundary mutation types and both responses returned a null metadata version.
Each viewer sent byte-identical move and replay requests and the log recorded day revisions 2, 3, 4 and 5.
The observed overwrite demonstrates the existing unguarded action’s replay limitation, which the report discloses and the trial intentionally exercises.
Strict change validation and `git diff --check 22a358e 5fa3e04` passed.
I did not independently rerun the reactor or reproduce the SIMPLE_ONLY startup failure.
The single-day demo and fallback identity cannot verify production owner isolation.
