# Timesheet backend

This standalone Java 21 application uses Apache Causeway 4.0.0-M2, Wicket and EclipseLink.
The in-memory H2 database resets when the application stops.

## Try it in IntelliJ IDEA

Open the worktree root to keep `openspec/` visible and import `backend/pom.xml` as a Maven project.
Use **Find Action** (⇧⌘A on macOS) to open **Load/Unload Modules**.
Keep both `backend` (worktree files) and the four Maven modules (including `webapp`) loaded.
If IntelliJ highlights `TimesheetApplication` in red, check that `webapp` is loaded and reload the Maven project if needed.
Select the **Timesheet Backend (standalone)** Spring Boot configuration and click **Run** or **Debug**.
It launches `TimesheetApplication` directly with the `temurin-21` SDK, the `demo` Spring profile and a local demo password.
To test a breakpoint, set one in `Projects.create` and create a project while debugging.

Open the [Timesheet home page](http://127.0.0.1:8080/index.html) and choose **Wicket administration**.
Sign in as `owner` with `local-demo`.
Select your timezone if prompted.
Under **Clients, Projects & Tickets**, choose **Create Client** before **Create Project**.
A project keeps its original client permanently, even when inactive.
Leave the code blank to use the normalised name or supply a unique code when creating a client or project.
The code stays fixed when the name changes.
Enter a hex colour such as `#4772E8` and optional comma-separated aliases.
Use **Clients, Projects & Tickets → Projects** to check the saved project.

## Demo data

Open **Activities → List Days** to see three examples for 14 December 2026.
The [demo scenario](webapp/src/main/java/com/danhaywood/timesheetapp/TimesheetDemo.java) composes [Causeway persona builders](module-timesheet/src/main/java/com/danhaywood/timesheetapp/fixture) for three owners, four clients, thirteen projects and the following activities.

| Owner | Project | Ticket | Activity |
| --- | --- | --- | --- |
| Dan | TDA1 | DEMO-101 | 09:00–09:45 |
| Seb | TDA2 | DEMO-102 | 1.50 h without start or end |
| Andi | BA-CM (MAINT) | DEMO-103 | 05:55–09:30 |

The scenario skips databases that already contain clients or owners.
Either `prod` or `production` disables seeding even if `demo` is also active.

## Record and review a working day

Use **Owners → Create Owner** and enter an hour increment such as 0.25 or 0.50.
Leave the increment blank for whole minutes.
Select **Records Times** for Dan and Andi and clear it for Seb.
This creation setting is independent of precision and cannot be edited in place.
Owner names must be unique across both kinds after trimming, collapsing whitespace and ignoring case.
Use **Assign Login** beside Login to set the default owner for a login or clear the field to release the mapping.
The demo maps `owner` to Dan.
Both the weekly editor and Open Day prefer the linked active owner and allow switching to another owner.
Without an active mapping the first active owner in name order is selected when available.
This preference does not change access rights.

Select **Activities → Open Day** to open or create a day.
The date defaults to today in the signed-in user's time zone.
**Previous Day**, **Change Day** and **Next Day** open the selected owner's day.
**Change Owner** opens the same date for another owner.
Navigation creates a missing day and leaves all existing activities in place.
When one invoicing period covers the day's work, **Invoicing Period** under Identity links to it.
For several matching clients, **Invoicing Periods** under Time lists each matching period once.
These links follow the activity clients and date, so an empty day or a day without a matching period has no link.

- Dan uses **Record** with a 0.25 h increment.
  Enter 0.75 h starting at 09:00 for an activity ending at 09:45.
- Seb uses **Record** with a 0.50 h increment.
  Enter 1.50 h and leave the start blank for a duration-only DSP row.
  Keep separate rows even when they share a date and ticket.
- Andi uses **Record Minutes** with a start and end such as 05:55 and 09:30.
  Leave unscheduled minutes empty because Andi requires both endpoints.
  An end of 00:00 means 24:00 on that day.
  **Correct Minutes** restores the exact interval, so changing notes preserves all 215 minutes.

The example for Andi displays 3.58 h.
Day, project and client totals sum exact durations before rounding to two decimal places.
For example, 88, 81, 52 and 28 minutes together give 4.15 h.

Use **Adjust Boundary** on the earlier of two adjacent activities to change their shared endpoint.
The day totals count each activity once, including activities without tickets.

Use **Change Ticket Prefix** on a client to set or clear its optional default.
DSP starts with `WI#`.
In **Create Ticket** and the weekly editor, entering `001` for DSP uses `WI#001`.
Existing numbers and spreadsheet imports stay as recorded.
Create work items under **Clients, Projects & Tickets → Create Ticket** and use **Add Ticket** on an activity of the same client.
Ticket numbers are globally unique and belong permanently to one client.
Use **Remove Ticket** to detach a number or **Move Ticket** to transfer it within the same day and client.
Neither action changes the duration of either activity.
DSP activities can be saved with zero or several numbers during capture.
Exactly one number makes the whole activity ready for reporting.
Other clients allow untagged work.

## Invoicing periods

Open a client and choose **Create Invoicing Period** on its **Invoicing Periods** collection.
Alternatively, choose **Activities → Create Invoicing Period** and select the client.
Start Date defaults to the first day of the current month.
Choose a start date to fill in End Date and Label automatically.
For example, 14 February 2028 gives 29 February 2028 and **February 2028**.
You can edit both values before saving a split or custom period.
Both dates count as working dates in the period, regardless of when the invoice is issued.
Periods for one client cannot share a date.
Different clients can cover the same dates.

Use **Activities → Invoicing Periods** or open a client to see its periods.
Under **Label**, use **Previous Period**, **Change Period** or **Next Period** to open another period for the same client.
Existing periods take priority, even across gaps.
If the earliest period starts on the first of a month, **Previous Period** creates and opens the preceding calendar month.
If the latest period ends on the last day of a month, **Next Period** creates and opens the following calendar month.
For example, **Next Period** on a final December period ending 31 December 2026 creates January 2027 for the same client.
Under **Client**, use **Previous Client**, **Change Client** or **Next Client** to visit clients with periods in alphabetical order.
Switching clients opens the period covering the original start date or the closest range, preferring the earlier period on a tie.
Switching clients and selecting **Change Period** only open existing records.
To split December, use **Amend** on the existing DSP period to end it on 11 December and create a second period starting on 12 December.
Changing a period changes which activities appear in it and leaves the bookings themselves intact.
The **Working Days** tab on the right opens in FullCalendar with a daily activity count per owner for this client.
The calendar opens on the period’s start date, even when there are no activities yet.
Dates outside the inclusive period are disabled and the arrows move between months or weeks within the period.
Select an event to open the complete working day or choose **Table** in the view selector for a list.
The **Activities** tab shows each matching activity on a separate row.
The demo already has these two DSP periods for December 2026 and a full December ECP period.
On an empty installation create the client and its first period before importing.
For an existing persistent database, ensure the schema includes the new InvoicingPeriod table and client reference before use.

## Import Andi's ECP timesheet

Open **Activities → Invoicing Periods**, choose the ECP period and select **Import Andi**.
The active owner Andi must use whole minutes and ECP must allow entries without tickets.
The import records timed activities on the active ECP project **BA-CM (MAINT)** without creating or assigning tickets.

1. Copy the displayed Excel cells from **A through P** with or without the header.
   Columns A–D contain Date (YYYY-MM-DD), From, To and Duration (HH:mm).
   Column P becomes the activity notes, including any ticket references as plain text.
   You can extend the selection past P.
   The import ignores columns E–O and all columns after P.
   Copy only A–D to omit notes.
   Exclude subtotals and keep each paste within 500 data rows and 100,000 characters.
2. Click **Spreadsheet cells**, paste and choose **OK** to review.
   Dates outside the period are listed separately and ignored.
   Correct errors in the cells and choose **OK** again to start a fresh review.
   A Duration mismatch produces a warning and uses elapsed time.
   A one-minute overlap between successive pasted intervals with increasing starts and ends shortens the earlier interval.
   Duplicates, contained intervals and larger overlaps need correction.
3. Use **Resolve Conflict** for each differing day.
   **Replace** removes unmatched timed, unticketed BA-CM (MAINT) work on that date and adds missing intervals.
   Check the proposed removals carefully when pasting a partial day.
   **Append** adds missing intervals only.
   **Skip** leaves the whole day unchanged.
   The choices exclude any option that overlaps retained work.
   Matching times keep their original notes even if column P changes.
4. Choose **Confirm** within 15 minutes to save the reviewed changes together.
   Inline **Cancel** restores the previous review and the separate **Cancel** discards it.
   If the period or bookings change, start a new review.
   Follow **Invoicing Period** back to **Working Days** and check the imported days.
   To see the same entries in the weekly editor, open **Dan's Timesheet** and select Andi.

For April 2026, use Sheet1 A1:P58 of `ahuber-apr2026.xlsx`, leaving out subtotal row 59.
Expect 57 intervals across 23 dates and 5,827 supplied minutes (97.12 h).
The earlier intervals on 2 and 8 April end at 09:57 and 09:59 after trimming, giving 5,825 minutes (97.08 h).
On 29 April, 05:55–09:30 and 09:50–11:59 give 344 minutes (5.73 h) with a 20-minute gap.

## Import Seb's DSP timesheet

Open a DSP period under **Activities → Invoicing Periods** and choose **Import Seb**.
Select the **Invoicing Period** link at the top of the import view to return to that period.
In the demo use December 2026 Part 1 for the sample below.
Opening another import replaces the current review and its decisions.
If the period changes, reopen it and preview again.
The destination is always Seb, DSP and TDA2, even when your default owner is Dan.
Copy complete DSP days from Excel without any total rows.
Click **Spreadsheet cells** on the import page to edit it inline.
Paste columns A–F to retain activity notes, or A–D to use WI Description as notes.
The matching header is optional.

The following example uses tabs between cells.

```text
Date	Work Item ID	WI Description	Hours	Days	Description
07/12/2026	00123	Development	2	0.25	Planning
07/12/2026	00123	Development	6	0.75	Implementation
```

Use day/month/year, a decimal point and positive multiples of 0.50 hours.
Days is ignored.
Format work item IDs as text in Excel to preserve leading zeros.
Keep each cell on one line without embedded tabs.
Split pastes over 500 data rows or 100,000 characters between dates.

Choose **OK** and check the days, totals and proposed tickets alongside any existing DSP work.
Check **Ignored outside period** for excluded line numbers, dates and hours.
An unreadable date blocks confirmation because its period is unknown.
A row with a known date outside the period cannot create a ticket or cause a conflict, even if its hours are unreadable.
You can paste the full [December example](../openspec/changes/archive/2026-12-21-import-seb-dsp-timesheets/seb-dec-2026-part-1.xlsx) into both parts.
Part 1 includes 31 rows and 64 hours and ignores the three rows on 14 December.
Part 2 includes those three rows and 4 hours and ignores the first 31 rows.
Each included row creates a separate unscheduled activity with all its hours allocated to that ticket.
The import creates missing DSP tickets from WI Description on confirmation and leaves existing tickets unchanged.
Matching days are skipped, including when rows are reordered.
While editing, choose **OK** or **Cancel** to return to the review actions.
The summary explains what blocks **Confirm** during review.
For each differing date, choose **Resolve Conflict**, select a date and choose how to handle Seb's DSP work.

- **Replace** removes all of Seb's DSP activities on that date, including other DSP projects, and records the supplied rows under TDA2.
- **Append** keeps the existing activities and adds every supplied row, including any overlap.
- **Skip** ignores the supplied rows for that date and creates no tickets solely for them.

For example, the demo has 1.50 hours on DEMO-102 on 14 December 2026.
If the paste has 4 hours for that date, Replace gives 4 hours, Append gives 5.50 hours and Skip keeps 1.50 hours.
Use **Resolve Conflict** again to revise a decision.
The choices take effect together only when you choose **Confirm**.
Confirm within 15 minutes of preview in the same session.
A fresh preview clears all decisions.
To correct the paste, click **Spreadsheet cells** again, edit the cells and choose **OK**.
Each submitted preview replaces the previous one in that session.
**Cancel** beside the inline editor leaves the previous preview intact.
**Cancel** on the import view discards the preview without saving.
Open the day for Seb or refresh his week in the weekly editor to check the result.

## Manage related activities

On the working day, use **Record** or **Record Minutes** on the Activities collection.
The activity's Tickets collection offers **Add Ticket** or **Add Ticket Minutes**.
Property actions such as **Toggle Active** appear below the value.
The **Identity** tab groups the business key and removal actions, and **Metadata** contains technical identifiers.
Project codes and ticket numbers use uppercase, with summaries, descriptions and aliases retaining their original case.
The project colour includes a swatch alongside its hex code.
The signed-in user menu contains **Me**, **Configuration** and **Logout**.

Deleting a project or owner with children requires explicitly checking **Remove related data also?**.
The option is hidden when there are no children.
Removing an owner also removes their days, activities and ticket links.
Removing a project removes its activities and links, preserving the working days and other projects.
Both operations retain shared client tickets.
Use **Toggle Active** to keep historical activities.

## Build and run from a terminal

From this directory with Maven and JDK 21, run the following commands.

```sh
mvn -Pdemo clean verify
TIMESHEET_PASSWORD=local-demo java -jar webapp/target/webapp-*-exec.jar
```

The Maven profile packages the application with `demo` as its default Spring profile.
For an empty database build with `mvn clean verify` or pass `--spring.profiles.active=default` at startup.
You can also pass `--spring.profiles.active=demo` to a normal build.
The server binds to loopback for development.
Use the demo password only for local testing.
Deployment and synchronization are future [roadmap work](../openspec/planned-changes/README.md).
The [shared contract](../contract/) will define synchronization independently of the web domain.

## Explore the editor API

Open the [home page](http://127.0.0.1:8080/) and sign in through Wicket using the same hostname.
Choose [GraphiQL](http://127.0.0.1:8080/graphiql) and run Owners with Ctrl+Enter or Cmd+Enter.
Copy an authorised ID into the Week query's `owner` variable and set `monday` to a local Monday.
The demo opens on 14 December 2026 and other profiles use the current Monday.
Clear **Expand JSON on run** to inspect the original selector or Save string.
The Save template writes to the active database when supplied with a valid editor command.
Inspect a save in the weekly editor's network panel for the command structure.

GraphiQL uses the Wicket session and supplies the required header for same-origin POST requests to `/graphql`.
Its documentation at `/graphiql/schema` covers the current browser editor's Owners, TypedWeek and Save templates.
The [TypedWeek operation](../contract/graphql/README.md) also accepts an explicit owner UUID and Monday and returns typed fields for one persisted week.
Use the documented request shape and an owner from the current database when testing it.
The API checks their names, variables and selections even when reformatted.
The full generated Causeway schema remains private.
The backend serves GraphiQL and React from packaged WebJars.

## Connected weekly editor

From backend/ with JAVA_HOME pointing to JDK 21, build and start the application.

```sh
mvn -Pdemo,editor clean verify
TIMESHEET_PASSWORD=local-demo java -jar webapp/target/webapp-*-exec.jar
```

Deploy the new bundle and backend together and refresh cached tabs because the string Week operation is disabled.
For rollback restore the matching previous builds and their original test stores.

The editor profile invokes the web Gradle wrapper before Maven packages the executable.
Deploy the connected editor at the site root with the editor under `/timesheet/`, Wicket under `/wicket/` and GraphQL at `/graphql`.
A prefix such as `/app/timesheet/` opens the standalone preview and ignores the selected period date.
A normal build also copies an existing web distribution when available.
Sign in through [Wicket](http://127.0.0.1:8080/wicket/) and open [the editor](http://127.0.0.1:8080/timesheet/).
On any invoicing period, **Dan's Timesheet** opens the current week if today is in the period, otherwise the week containing the start date.
The editor still shows the full week across clients and uses the usual owner selection.
Choose the week of 14 December 2026 for the demo.
Choose **Record Activity** and pick the day and project, or use **Record** beneath a specific date.
Select an activity on the timeline or in the list to edit it.
Click ticket labels to toggle them and use **+ Add ticket** to stage as many new numbers as needed.
Record or Save submits all changes together.
Cancel discards staged labels and other draft changes.
Timed owners must supply a start and end, while duration-only owners enter an amount.
Use Wicket for catalogue changes and allocating amounts, then refresh the week.
To correct a project, select another active project in the form.
Remove incompatible ticket links explicitly before switching clients.
Open an unchanged activity with a linked ticket and choose **Move … to** for a compatible destination on the same day.
Use **Delete Ticket** in Wicket only for unreferenced tickets.
The database checks references across all weeks and owners.

Keep the tab open after a lost reply and choose Retry to use the same operation ID.
If an edit conflicts, compare the current day with the draft and refresh the draft before submitting a new operation.
Cancel discards the local draft and cannot undo a committed command.
## Backend schema migrations

Flyway runs the [versioned SQL](webapp/src/main/resources/db/migration/) on the configured H2 datasource before EclipseLink starts.
Demo fixtures run afterwards and stay out of production.
Keep `DATABASE_TO_UPPER=false` because the mappings use mixed-case identifiers.
The initial SQL preserves the EclipseLink table generator and its SEQ_GEN row.
An empty schema can start directly.
For an existing rehearsal database follow the [first switch](runbook-backend-deploy.md#first-switch-to-flyway) before starting this JAR.

Use `Vyyyymmdd_hhMM__xxxx.sql` with a real UTC calendar date, a 24-hour time to the minute and a short description using letters, digits and underscores.
For example, `V20261224_0657__create_timesheet_schema.sql` is the initial migration.
Choose a unique minute later than the last released version and recheck after merging branches.
Never edit, rename or remove released files.
Correct a released change in a later migration.
Verify the upgrade on a closed disposable copy and check that the previous snapshot restores with its matching release.
Keep additional test migrations outside the production resource directory.

From the repository root run these checks with Java 21 and Python 3.

```bash
mvn -B -f backend/pom.xml -Peditor clean verify
python3 backend/deploy/check_migrations.py backend/webapp/target/*-exec.jar
PYTHONPATH=backend/deploy python3 -B -m unittest discover -s backend/deploy/tests
```

Pass the previous Flyway JAR as the second argument to compare released SQL byte for byte and reject earlier additions.
The deployment scripts check packaged SQL even when Maven tests are skipped.
With Docker available run `bash backend/deploy/tests/upgrade.sh` to exercise activation against simulated services in an isolated Linux container.
The file-backed EditorRestartTest checks a later migration, restart, full database copy recovery and receipt replay.
MigrationTest checks rejection of unmanaged schemas, invalid history and failing SQL.
Flyway 11.14.1 reports that H2 2.4.240 is newer than its verified range.
Keep the H2 upgrade and recovery tests in the release checks.

## Upgrade recording rules for 24c.7c

The approved browser and mobile weekly queries now require recordsTimes and creation origin.
Stage matching backend, editor and Android builds together.
Flyway creates the recording columns automatically on an empty store.
For unmanaged stores follow the [first switch](runbook-backend-deploy.md#first-switch-to-flyway).
For an existing Flyway store with owners or bookings, rehearse the following mapping on a disposable copy before the first recording rules upgrade.
Repeat the verified steps on the stopped target with a fresh closed backup before starting the new release.
Flyway checks the prepared columns and refuses unresolved rows.

1. Stop the H2 service and take a closed copy of the database and its matching application release.
   Open only the rehearsal copy with H2 and `DATABASE_TO_UPPER=false;IFEXISTS=TRUE`.
2. Run [recording-prepare.sql](migrations/recording-prepare.sql) on that copy.
   Inventory the rows with the following queries.

   ```sql
   SELECT UUID, NAME, records_times FROM TIMESHEETOWNER;
   SELECT UUID, DAY_ID, STARTTIME, creation_origin FROM ACTIVITY;
   ```

3. Map each owner and each existing booking by UUID from verified configuration and creation history.
   Set `records_times` to TRUE for Dan and Andi and FALSE for Seb.
   Set `creation_origin` only when the original channel is established as ANDROID, WEB or IMPORT.
   Never infer origin from the last correction, ticket number or presence of a time.
   Leave uncertain rows unmapped and stop for explicit reconciliation.
4. Run [recording-check.sql](migrations/recording-check.sql) with stop-on-error enabled.
   A failed assertion means the mapping is incomplete or contradictory.
   Check placement, revisions and receipt replay after restarting with the new binary.
   In the event of a failure, close the copy and restore the original closed database and matching application together.
5. Room 14 upgrades pre-sync local captures to ANDROID and preserves queued edits.
   Unplaced legacy work needs separate review before migration.
   Never reset a device to bypass a migration failure.

Use the period working-day reporting status to inspect outstanding issues.
The backend checks intersections across clients before filtering.
Provisional totals retain each booked duration and final report generation must use the current period's `finalReports()` check in the export transaction.
The weekly `ready` flag still describes ticket eligibility only.

## Start with fresh test stores for 24c.5a

Deploy the backend, web editor and Android builds together and close older editor tabs.
Restart the in-memory demo or set `TIMESHEET_DATABASE` to a new empty file path for persistent H2.
Keep the previous database closed and separate.
Android opens `timesheet-identity.db` and leaves the earlier test file alone.
Previous test records, pending edits and receipts are outside this release.
Reopen the same new store after saving a tagged booking and check that the booking occurs once.
To roll back, use the previous builds with their original stores and keep the new stores separate for inspection.

## Single-server rehearsal

Follow the [Ubuntu Mac mini installation and recovery runbook](runbook-backend-deploy.md) from a fresh SSH login through the first private weekly read.
It covers the editor build, systemd, persistent H2, Tailscale Serve, Wicket setup, backups and rollback.
