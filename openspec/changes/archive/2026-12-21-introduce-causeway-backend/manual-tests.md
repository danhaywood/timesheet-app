# Manual tests for introduce-causeway-backend

## Setup

Use Java 21, a WebAssembly GC capable browser and the Maven and Gradle prerequisites in the backend and web READMEs.
From the worktree root run the following commands.

```sh
cd backend
mvn -Pdemo,editor clean verify
TIMESHEET_PASSWORD=local-demo java -jar webapp/target/webapp-*-exec.jar --spring.profiles.active=demo
```

Restart this disposable in-memory demo between scenarios.
Sign in at http://127.0.0.1:8080/wicket/ as owner with local-demo and select Europe/London.
Open the weekly timesheet or http://127.0.0.1:8080/timesheet/index.html and navigate to Monday 14 December 2026.
Use Wicket List Days to locate seeded records by date and owner.
Use browser developer tools to inspect POST /graphql, decoding variables.input and the week or submit result as JSON.
Use only disposable sessions for request replay and discard any copied credentials afterwards.
The examples use fixed demo fixtures checked on 21 December 2026.
Blank results are for the next tester.

## MT-1 — Scoped weekly reads and connected weekly view

**Given** the demo week, note the Wicket day count.

**When** switching between Dan, Seb and Andi, inspect each week response and refresh Wicket.

**Then** each response has seven dates and one booked day with revision, activity UUID, project, ticket and allocation.
Dan has TDA1 from 09:00 to 09:45, Seb has 1.50 hours of unscheduled TDA2 and Andi has BA-CM (MAINT) from 05:55 to 09:30.
The count stays unchanged.

Result:

## MT-2 — Edit a working day through both views

**Given** Andi's Monday activity, use Wicket Correct Minutes to change the notes to WicketCheck.

**When** refreshing Compose, check the notes, try an invalid start of 25, then restore 05:55 and save notes of ComposeCheck.

**Then** the invalid input remains editable and Wicket shows ComposeCheck on the same activity with 215 minutes and DEMO-103 unchanged.

Result:

## MT-3 — Edit a working day with owner rules

**Given** Seb's Monday activity, use the keyboard to open the activity and replace 1.50 with 1.25.

**When** attempting to save, check the half-hour validation message and cancel.

**Then** the draft retained 1.25 until cancellation and refresh shows 1.50 hours without a start time.

Result:

## MT-4 — Create and delete on an empty day

**Given** Dan's empty Tuesday, add TDA1 from 23:45 to 24:00.

**When** reloading, cancel a correction, check both views, then delete and confirm.

**Then** the quarter hour counts on Tuesday until deletion and the week returns to 0.75 hours.

Result:

## MT-5 — Atomic day commands

**Given** two adjacent Andi activities on Tuesday at 09:01–09:29 and 09:29–09:53, open the first shared boundary.

**When** attempting 09:54 and then 09:30, compare the day after each attempt.

**Then** the first attempt changes nothing and the second advances the revision once with 29 and 23 minutes respectively.

Result:

## MT-6 — Client ticket capture

**Given** Dan's empty Tuesday, create an hour of TDA2 and select DEMO-101 plus a new DSP number DEMO-201.

**When** saving, inspect both links and readiness, change only notes, then explicitly clear all links and save.

**Then** ECP tickets were unavailable, both links survived the notes edit and missing allocations were flagged.
Clearing both leaves one hour with missing work item status.

Result:

## MT-7 — Durable operation receipts

**Given** Andi's Monday entry, use a browser interception tool to forward the next save and add a top-level errors array containing one object with message "partial" to the successful JSON response.

**When** saving notes of ReceiptCheck, remove the interception after the first reply and choose Retry in the same tab.

**Then** no success appears on the partial response, both requests have identical input and the accepted operation and revision are identical.
Refresh shows ReceiptCheck once.

Result:

## MT-8 — Conflict recovery and concurrent first activities

**Given** Dan's empty Tuesday in two tabs, draft TDA1 at 10:30–11:30 in one and save 10:00–11:00 in the other.

**When** submitting the stale draft, compare the two intervals, refresh the draft and save 11:00–11:30.

**Then** the conflict preserves the draft and the correction uses a new operation ID.
Wicket shows one Tuesday with two activities totalling 1.50 hours.

Result:

## MT-9 — Protected hosting and scoped reads

**Given** a signed-in demo tab, copy an activity POST in developer tools.

**When** replaying it with a different Origin, then signing out and reopening the editor and replaying the original POST with the expired session, inspect the responses.

**Then** neither replay returns activity data or changes time and the browser requires sign-in.

Result:

## MT-10 — Protected hosting and durable receipts after restart

**Given** the isolated HTTPS rehearsal in backend/README.md with fresh file storage, check that demo owners are absent and create an owner, client and project in Wicket.

**When** saving an activity, retain the operation input, restart with the same data directory, sign in again and resend that input with the new session.

**Then** the original receipt returns and the single activity and revision survive.
Check the secure session cookie and verify that a fresh browser requires sign-in.

Result:

## MT-11 — Independent preview

**Given** the backend is stopped, run `cd web && ./gradlew wasmJsBrowserDevelopmentRun` from the worktree root.

**When** opening the development URL, inspect the network panel.

**Then** the sample week shows 26 hours without a GraphQL request.

Result:

## MT-12 — Viewer comparison

**Given** Java 21 and a stopped demo, run `mvn -f backend/pom.xml -Pviewer-trial -pl viewer-trial -am -Dtest=ViewerTest -Dsurefire.failIfNoSpecifiedTests=false test` from the worktree root.

**When** the loopback comparison completes, inspect the Maven summary.

**Then** ViewerTest passes for the three original viewer modes and the normal application still requires a session as in MT-9.

Result:

## MT-13 — Preserve concurrent ticket allocations

**Given** Dan's Monday TDA1 activity with DEMO-101, create a further DSP ticket C in Wicket, refresh Compose and tick DEMO-102 without saving.

**When** linking C with 0.25 hours in Wicket, then saving Compose, refresh the conflicted draft, check the selection and save again.

**Then** DEMO-101, DEMO-102 and C remain linked and C retains its 0.25 hours.

Result:

## MT-14 — Protect corrections before moving a boundary

**Given** two adjacent Andi activities on Tuesday at 09:01–09:29 and 09:29–09:53, edit the first activity's notes.

**When** looking at Move boundary, check its state, cancel and reopen the same activity.

**Then** the action is disabled while the notes are unsaved and available again after cancellation.

Result:

## MT-15 — Retry an incomplete conflict

**Given** two tabs editing the notes on Seb's Monday activity, save the first tab and intercept the second tab's save response.

**When** removing current from the JSON string inside data.timesheet_WeeklyEditor__submit, forward the incomplete response, disable interception and choose Retry.

**Then** the second tab resends identical input and displays the original conflict with 1.50 hours and both sets of notes.

Result:

## MT-16 — Home page and GraphiQL

**Given** a fresh browser session, open http://127.0.0.1:8080/index.html and choose GraphiQL before signing in.

**When** Wicket prompts for credentials, sign in, return to the home page at / and open GraphiQL.
Run the supplied Week query, clear Expand JSON on run and execute it again.
Inspect the documentation and the Save template without submitting a write.

**Then** the first result shows the demo week with Dan's 45-minute activity and the second shows the same data in a JSON string.
Only the weekly editor operations appear in the schema.
The home page also opens Wicket and the packaged weekly view.
A build without editor assets explains how to include them.

Result:

## MT-17 — Record Activity and stage labels

**Given** a new demo session as owner, open the weekly view for 14 December 2026 and verify Dan is selected.

**When** choosing Record Activity, select Tuesday and TDA1 and enter one hour.
Enter two lines of notes, select DEMO-101 and stage two new ticket labels with Add ticket.
Click outside the dialog and verify that the draft stays open.
Cancel, then repeat and choose Record.

**Then** the first attempt closes the dialog without writing any activities or tickets.
The second saves one activity with all three labels and multiline notes survive an edit.
The owner selector can still show Andi and Seb.

Result:

## MT-18 — Owner identity and deletion

**Given** a fresh demo, create Joe with a blank hour increment and try to create a decimal owner named JOE.
Open Joe in Wicket and check Identity, Metadata, the person icon and Toggle Active below Active.

**When** selecting Joe in the weekly view and opening a day for Joe in Wicket, record an activity under Activities against a new DSP project and link DEMO-101.
Try deleting the project without checking Remove related data also, then opt in and delete.
Inspect Joe's day and then delete Joe, opting into removal of related data.

**Then** Wicket rejects the duplicate owner and the unchecked deletion.
Deleting the project leaves an empty day, and deleting Joe removes that day.
Dan's activity and the shared ticket remain.
Refresh the weekly view and choose Load default owner to return to Dan.
A newly created owner with no days has no cascade checkbox.

Result:

## MT-19 — Working day navigation and administration

**Given** a signed-in demo session, check Me and Configuration under the login and open Timesheets → Open Day.

**When** checking the defaults, expect Dan and today in the selected time zone.
Open 14 December 2026, choose Next Day and Previous Day, then Change Owner to Seb.
Use Change Day to return to the 15th.

**Then** Dan still has 0.75 hours and Seb has 1.50 hours on the 14th.
The 15th opens without activities for each owner.
The Identity tab has navigation actions below the owner and date, and Metadata contains the UUID.
Week and Submit are absent from Wicket, while MT-16 still works.

Result:

## MT-20 — Catalogue presentation

**Given** a demo session, use Projects to create a DSP project with code `abc-1` and colour `#4772E8`.

**When** opening the project, inspect its tabs and create a DSP ticket numbered `wi#001` from Tickets.

**Then** the project is ABC-1 with a blue swatch and the ticket is WI#001.
Delete appears on the project's Identity fieldset, Edit below Name and Toggle Active below Active.
The Owners menu has one Create Owner action.
Trying to create WI#001 again for DSP is rejected, while ECP can use the same number.

Result:

## Coverage

| Requirement or behaviour commit | Scenarios |
| --- | --- |
| Scoped weekly reads | MT-1, MT-9 |
| Atomic day commands | MT-2, MT-5, MT-6, MT-8 |
| Durable operation receipts | MT-7, MT-8, MT-10 |
| Protected hosting | MT-9, MT-10, MT-16 |
| Connected weekly view | MT-1, MT-11 |
| Edit a working day | MT-2 to MT-5, MT-8 |
| Client ticket capture | MT-6 |
| 3bb7cce connects Compose | MT-1 to MT-8, MT-11 |
| 407af39 hosts the editor | MT-9, MT-10 |
| d133541 isolates the comparison | MT-12 |
| b618660 protects pending edits | MT-13 to MT-15 |
| fc4f4c1 adds the home page and GraphiQL | MT-16 |
| 241fed0 maps logins and groups Wicket actions | MT-1, MT-16, MT-18 |
| 9cb84bb records activities with ticket labels | MT-2, MT-6, MT-13, MT-17 |
| b697e49 refines navigation, catalogue codes and Wicket layouts | MT-16, MT-18 to MT-20 |

MT-1 to MT-3, MT-11 and MT-12 also check existing fixtures, Wicket, precision rules, standalone preview and viewer comparison behaviour.
