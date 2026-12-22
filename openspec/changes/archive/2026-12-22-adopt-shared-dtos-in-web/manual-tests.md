# Check the connected weekly editor

## Setup

From the worktree root use JDK 21, Maven, the Web Gradle wrapper and a desktop browser with WasmGC.
Use the disposable H2 demo only.
Restart the application before each browser scenario to restore the [demo bookings](../../../../backend/README.md).
The examples below use the demo fixtures checked on 22 December 2026.

```sh
web/gradlew -p web jvmTest wasmJsBrowserDistribution
mvn -f backend/pom.xml -Pdemo clean verify
TIMESHEET_PASSWORD=local-demo java -jar backend/webapp/target/webapp-*-exec.jar --server.address=127.0.0.1
```

Sign in at [Wicket](http://127.0.0.1:8080/wicket/) as `owner` with `local-demo`.
Open the [demo week](http://127.0.0.1:8080/timesheet/index.html?date=2026-12-14).
Keep the Network panel open and filter for graphql.
Use the Owners query in [GraphiQL](http://127.0.0.1:8080/graphiql) to find fresh owner UUIDs.
Copy one ID to the Week query and set `monday` to `2026-12-14`.
Use the raw network response to compare day revisions, activity and link IDs and allocatedSeconds before and after an edit.

## MT-1 Scoped weekly reads and validated connected reads

**Given** the unmodified demo week, start with Dan.

**When** you select Andi and then Seb, inspect the requests and totals.

**Then** Owners precedes TypedWeek and the latter takes exactly owner and monday.
Dan shows 09:00–09:45 and 0.75 h, Andi shows 05:55–09:30 and 3.58 h and Seb shows 1.50 h under No start.
No owner selector appears inside TypedWeek.

Result:

## MT-2 Project correction and editing intent

**Given** Seb's 1.50 h TDA2 booking with DEMO-102 on 14 December, note the original link and allocation.

**When** you open the list entry, choose TDA1 and save, inspect Save and the refreshed week.

**Then** TDA1 shows 1.50 h without a start and DEMO-102 remains attached.
The command includes the original project and destination and omits unchanged membership.
The activity and link IDs and 5400 seconds survive with one day revision increase.

The wire comparison is *unverified* by hand.

Result:

## MT-3 Transfer and rollback

**Given** Dan's TDA1 booking and DEMO-101 on 14 December, record a second TDA2 booking at 10:00–10:45 without tickets.

**When** you open the original activity, choose Move DEMO-101 to the new booking and confirm, compare both activities after refresh.
For an invalid target, open the original demo week in a fresh instance and run the isolated rollback checks with the command below.

```sh
mvn -f backend/pom.xml -Dtest=EditorTest#correctAndTransfer,AdministrationTest#reloadsAmountsAndRemovesOrphans -Dsurefire.failIfNoSpecifiedTests=false test
```

**Then** only the destination carries the link with the same UUID and 2700 seconds.
The source shows Missing work item, the destination is ready and the day still totals 1.50 h.
The tests reject incompatible clients and stale revisions without changing either booking.

The browser transfer is *unverified*.

Result:

## MT-4 Conflict resolution and explicit correction dependencies

**Given** two tabs showing Dan's 09:00 booking, open it in both before saving.

**When** you enter `Review A` in the first and `Review B` in the second, save B then A.
Inspect the conflict, refresh the draft and save the reviewed correction.

**Then** the original, attempted and current values are visible before refresh.
The corrected Save has a fresh operation ID and updated day base.
Review A survives reload with DEMO-101 and 2700 seconds.
Clearing the notes sends null and leaves ticket membership omitted.

Browser expectations are *unverified*.

Result:

## MT-5 Lost response and restart

**Given** the isolated command fixtures and the file-backed H2 restart fixture, run the following from the root with no demo server required.

**When** you run the retry and codec tests, inspect the original input, operation and returned revision.

```sh
mvn -f backend/pom.xml -Dtest=EditorRestartTest,EditorTest#concurrentFirstWritesAndBoundaryReplay -Dsurefire.failIfNoSpecifiedTests=false test
web/gradlew -p shared jvmTest wasmJsNodeTest
```

**Then** replay after restart or another edit returns the original receipt without another revision increase.
Changed content under the same operation is rejected.
The codecs preserve attempted transfers and omitted fields and reject mismatched success responses.

Result:

## MT-6 Authoritative ticket deletion

**Given** Dan's DEMO-101 booking on 14 December, navigate to the empty week of 21 December.

**When** you try to delete DEMO-101 through Wicket's Delete Ticket action and return to 14 December, inspect the booking.

**Then** the deletion is blocked and the original allocation survives.
The message does not identify any other owner's bookings.

Browser expectations are *unverified*.

Result:

## MT-7 Policy and incomplete reads

**Given** an authenticated demo session, open GraphiQL and replace its query with the retired document below.

```graphql
query Week($input:String!){simple{timesheet_WeeklyEditor{week(request:$input)}}}
```

**When** you supply `{"input":"{}"}` as variables and run it, inspect the HTTP status.
Use browser response overrides on a TypedWeek refresh to omit an activity's notes field or replace the owner ID with another owner's ID.

**Then** Week returns 403 and neither broken response replaces the selected week with partial or sample data.
The browser offers Retry.

Browser expectations are *unverified*.

Result:

## MT-8 Independent preview

**Given** the built distribution and a stopped Causeway server, serve the distribution alone.

```sh
python3 -m http.server 18865 --bind 127.0.0.1 --directory web/build/dist/wasmJs/productionExecutable
```

**When** you open [the sample](http://127.0.0.1:18865/), inspect the network panel.

**Then** the current sample week shows 26 h without authentication or GraphQL requests.

Result:

## MT-9 Resolve a concurrent allocation across clients

**Given** a new unlinked Dan TDA1 booking on 15 December 2026 at 10:00–10:45, open it in two tabs.
In the first choose the ECP project and enter `Review` in Notes.
In the second add DEMO-101 and save.
Allocate 0.75 h to this link in Wicket.

**When** you save the first draft, refresh it after the conflict and choose Restore saved project and tickets, review and save.

**Then** the refresh exposes DEMO-101 and 0.75 h before resolution.
The saved activity retains TDA1, its allocation and the new notes.
A deliberate removal instead allows the ECP correction.

Browser expectations are *unverified*.

Result:

## MT-10 Confirm the saved project before deletion

**Given** Dan's 09:00 TDA1 booking on 14 December, open it and choose TDA2.

**When** you choose Delete before saving and read the prompt, then cancel, check the activity list.

**Then** the prompt names TDA1 and cancellation preserves the saved TDA1 entry.

Browser expectations are *unverified*.

Result:

## Coverage

| Requirement or behaviour commit | Scenarios |
| --- | --- |
| Scoped weekly reads and retirement of Week | MT-1, MT-7 |
| Validated connected reads and Web adoption | MT-1, MT-7, MT-8 |
| Identity-preserving corrections and transactional edits | MT-2, MT-3 |
| Authoritative ticket deletion | MT-6 |
| Explicit correction dependencies and connected editing intent | MT-2 through MT-5, MT-9, MT-10 |
| Unchanged timing, retry, access and preview behaviour | MT-1, MT-5, MT-7, MT-8 |
