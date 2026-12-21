# Review of introduce-causeway-backend

I compared proposal baseline `6fedad0` (parent `66f7a15`) with `c9c6483` on backend, including the manual pack and the subsequent local ticket scope test in EditorTest.java.
I also rechecked the local fixes in ConnectedWeek.kt, Editor.kt and ConnectedWeekTest.kt.
I excluded the unrelated roadmap planning changes in `97100bc`.

## Regressions introduced by this change

The baseline provided Wicket editing and a read-only Compose sample.
The three findings below refer to line numbers at c9c6483 and are resolved in the reviewed working tree.
No open regressions remain.

### P1 Preserve concurrent ticket links when refreshing a draft

`web/src/wasmJsMain/kotlin/Editor.kt:95` keeps the entire draft ticket set when the user changed any ticket.
For example, start with A, tick B in Compose and add C with an allocation in Wicket before saving Compose.
After the conflict, refreshing the draft and saving sends A and B as the complete membership against the new revision.
This unlinks C and loses its allocation without the user deselecting C.
Resolved in `web/src/commonMain/kotlin/ConnectedWeek.kt:81-82` by applying just the local additions and removals to the latest membership.
The new common test checks that C and its amount survive.

### P2 Protect unsaved corrections before moving a boundary

`web/src/wasmJsMain/kotlin/Editor.kt:389-391` allows switching to Move boundary after editing notes or tickets.
`web/src/commonMain/kotlin/ConnectedWeek.kt:86-90` then sends only the boundary change and success closes the draft.
Resolved in `web/src/wasmJsMain/kotlin/Editor.kt:390-393` by disabling the action on a dirty draft.
The common test covers changed notes and tickets.

### P2 Retain the operation until a complete conflict arrives

`web/src/wasmJsMain/kotlin/Editor.kt:121-129` clears the pending command before reading the current day.
A conflict reply with a matching operation and revision but missing current passes `web/src/commonMain/kotlin/ConnectedWeek.kt:130-133` and then fails in the editor.
The message recommends retry but the next submit generates another UUID.
Resolved in `web/src/commonMain/kotlin/ConnectedWeek.kt:148` by requiring current and its entries before the command is cleared.

## Pre-existing defects

No pre-existing defects identified in the reviewed paths.

## Verification and open questions

I read the proposal, design, delta specs, task list, manual scenarios, existing timeline and sync requirements, and the previous owner booking proposal.
I traced the affected controls through command construction, server checks, link removal and receipt handling.
I reviewed the HTTP and Kotlin tests and ran `git diff --check 6fedad0..c9c6483` successfully.
I did not run builds, browser scenarios or a live HTTPS deployment independently.
