# Web overlap checks for 24c.7e

## Setup

From the worktree root use Java 21, Maven and a desktop browser.
Run the following command alone so another Maven build cannot replace its test classes.

```bash
mvn -B -f backend/pom.xml -Peditor -Dtest=WebOverlapTest \
  -Dsurefire.failIfNoSpecifiedTests=false -Doverlap.minutes=15 test
```

Wait for the MT-6 line and copy its URL.
Open /wicket/ on that same loopback origin, sign in as `owner` with `local-demo` and then open the copied URL with `?date=2026-12-14` appended.
Use a fresh browser session and restart the command for each independent scenario to reset the disposable H2 database.
The optional wait keeps a test application open for inspection and skips the automated correction during that run.
Omit the minutes property to run the automated persisted reporting checks.
No mobile permissions or production data are needed.

## MT-1 — Inspect the cross-client day

**Given** Dan on Sunday 20 December 2026 has ANDROID DSP TDA1 at 10:00–11:00 and WEB ECP DP-CP-UPGDT at 10:30–11:30.
**When** inspect the Sunday column and select each activity by pointer and through Activities with Tab and Enter.
**Then** the two lanes and list identify the 10:30–11:00 clash with 120 booked, 90 distinct and 30 excess minutes.
The warning explains why affected work cannot be finalised.
Only DSP lacks an allocation.
Check the full UUIDs in the dialogs against the handoff below.

Result:

## MT-2 — Correct the day and reload

**Given** the fresh Dan Sunday fixture.
**When** move ECP to 11:00–12:00, save, refresh the browser and reopen both bookings.
**Then** the overlap clears, both UUIDs and origins survive and DSP still needs a ticket.
The week total remains 2.75 h including Monday and Sunday contributes 2.00 h.
Run WebOverlapTest without the wait to check finalisation rejects ECP during the clash, accepts ECP after correction and accepts the whole day only after DSP receives DEMO-101.

Result:

## MT-3 — Select dense entries and switch owners

**Given** Andi has Sunday WEB Maintenance entries on DP-CP-UPGDT from 10:00–11:00 and twice at 10:15–10:16.
**When** at normal and enlarged browser scale open the second Sunday list item, press Escape, Tab and Enter to inspect the third, and switch to Seb after cancelling.
**Then** the short entries have UUIDs ending in 3 and 4, each distinct from the hour ending in 5.
Andi shows 62 booked, 60 distinct and 2 excess minutes on Sunday.
Seb shows 1.50 hours on Monday with no invented time fields, boundary action or overlap warning.
Return to Andi and inspect Monday's 05:55–09:30 interval.

Result:

## MT-4 — Correct in stages and reject a transferred clash

**Given** the original Dan Sunday fixture, add TDA1 at 11:45–12:00 using Record.
**When** save a notes change on the first entry, move ECP to 10:45–11:45 and then attempt 11:00–12:00.
**Then** the notes change leaves 30 excess minutes and the first move reduces that to 15.
The second move identifies the new 11:45–12:00 intersection and retains the draft.
Cancel and delete ECP with confirmation.
Only ECP disappears and the remaining bookings no longer overlap.

Result:

## MT-5 — Reject ambiguous boundary moves

**Given** the fresh Dan Sunday fixture, move ECP to 11:00–12:00 and reopen DSP.
**When** choose Move boundary and save 11:15.
**Then** DSP ends and ECP begins at 11:15 after reload.
Run ConnectedWeekTest.boundaryChecksBothSidesAndRequiresUniqueParticipants to verify duplicate endpoints, replacement of the neighbour, off-grid moves and new clashes cannot silently change the pair.
Run the backend EditorTest suite to check replay after an intervening correction.

Result:

## Coverage and handoff

MT-1 and MT-3 cover independent selection.
MT-1 through MT-4 cover provisional reporting and ticket readiness.
MT-2, MT-4 and MT-5 cover safe correction in the connected editor.
For [24d.2b MT-6](../../../planned-changes/sync-android-activities/manual-tests.md#mt-6-overlap-readiness-and-reporting) preload the same Dan Sunday pair in fresh copies with zero pending operations.
Use `00000000-0000-4000-8000-000000000001` for DSP Capture without a ticket and `00000000-0000-4000-8000-000000000002` for ECP Correction.
Repeat MT-2 independently in each editor before enabling activity uploads.

Chrome checks covered pointer and keyboard selection, normal and enlarged display scale, the direct correction, reload, UUIDs, separate ticket feedback and all three owners.
Spoken screen reader output, manual MT-4 and MT-5 and the Android rehearsal remain *unverified*.
