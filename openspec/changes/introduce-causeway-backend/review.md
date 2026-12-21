# Review of introduce-causeway-backend

I compared proposal baseline `6fedad0` (parent `66f7a15`) with `c9c6483` on backend, including the manual pack and the subsequent local ticket scope test in EditorTest.java.
I also rechecked the local fixes in ConnectedWeek.kt, Editor.kt and ConnectedWeekTest.kt.
The follow-up covers `fc4f4c1` through `7f72579` and local changes to login preference, owner uniqueness, deletion, layouts, editor, tests and documentation.
I excluded the unrelated roadmap planning changes in `97100bc`.

## Regressions introduced by this change

The baseline provided Wicket editing and a read-only Compose sample.
All six findings are resolved in the reviewed working tree.
Original locations refer to c9c6483 for the first three findings and the initial follow-up edits for the last three.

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

### P2 Prevent accidental dismissal of an uncertain save

`web/src/wasmJsMain/kotlin/Editor.kt:352` now calls cancel when a click lands outside the dialog.
Previously the outside click left the dialog intact.
After a lost reply, this discards the only pending operation ID and prevents Retry.
Resolved in `web/src/wasmJsMain/kotlin/Editor.kt:356-362` by disabling outside-click dismissal and guarding dismissal during recovery.

### P2 Reconcile staged numbers with newly linked tickets

`web/src/commonMain/kotlin/ConnectedWeek.kt:97-102` refreshes the selected IDs but keeps staged numbers unchanged.
Stage X, create and allocate X on the same activity in Wicket, then refresh the conflicting draft.
The next Save sends both the new server link and the staged number at lines 142–144, which triggers duplicate rejection.
The former editor had no list of staged labels.
Resolved in `web/src/commonMain/kotlin/ConnectedWeek.kt:97-106` by resolving staged numbers against the refreshed catalogue and retaining the latest link.
The common test covers the existing ticket and remaining draft numbers.

### P2 Recover after another view deletes the selected owner

Owner deletion is newly available in Wicket.
After deleting the selected owner while others remain, Refresh clears the week and owner selector at `web/src/wasmJsMain/kotlin/Editor.kt:85,151`.
The server correctly rejects the unknown UUID and Retry at line 174 always resends it.
Resolved in `web/src/wasmJsMain/kotlin/Editor.kt:176-178` by offering a reload of the displayed week without the stale UUID.

## Pre-existing defects

No pre-existing defects identified in the reviewed paths.

## Verification and open questions

I read the proposal, design, delta specs, task list, manual scenarios, existing timeline and sync requirements, and the previous owner booking proposal.
I traced the affected controls through command construction, server checks, link removal and receipt handling.
I reviewed the HTTP and Kotlin tests and ran `git diff --check 6fedad0..c9c6483` successfully.
For the follow-up I traced owner resolution, cascade guards, the GraphiQL request filter and activity form state.
I parsed all seven layout XML files and ran `git diff --check fc4f4c1^` successfully.
I rechecked the three follow-up fixes by tracing the updated code and reading the ticket regression test.
I did not run builds, browser scenarios or a live HTTPS deployment independently.
