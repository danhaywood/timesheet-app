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
  Leave unscheduled minutes empty, or supply only unscheduled minutes for a duration without clock times.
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
Use **Allocate** on a link to set or clear an amount.
For minute owners use **Add Ticket Minutes** and **Allocate Minutes** with whole minutes, such as 215 for Andi's example.
The export status highlights missing or mismatched amounts for itemised clients such as DSP.
Correcting an activity preserves the existing breakdown.
Moving a ticket within the same day transfers its amount and leaves both activity durations unchanged.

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
For rollback restore the matching previous pair and keep the database including operation receipts.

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
A blank start means unscheduled work.
Use Wicket for catalogue changes and allocating amounts, then refresh the week.
To correct a project, select another active project in the form.
Remove incompatible ticket links explicitly before switching clients.
Open an unchanged activity with a linked ticket and choose **Move … to** for a compatible destination on the same day.
Use **Delete Ticket** in Wicket only for unreferenced tickets.
The database checks references across all weeks and owners.

Keep the tab open after a lost reply and choose Retry to use the same operation ID.
If an edit conflicts, compare the current day with the draft and refresh the draft before submitting a new operation.
Cancel discards the local draft and cannot undo a committed command.

## Upgrade an existing H2 database for typed weeks

Stop the application and copy the closed `bookings.mv.db` file to a separate backup location.
Rehearse on a copy first using the same H2 version, database credentials and `DATABASE_TO_UPPER=false` setting as the application.
Open the existing database in an H2 SQL client with `jdbc:h2:file:/absolute/path/to/bookings;DATABASE_TO_UPPER=false;IFEXISTS=TRUE`.
Run [typed-week.sql](migrations/typed-week.sql) before starting the new executable.
New databases get the project description column directly from EclipseLink.

The script adds a nullable project description and leaves legacy ARCHIVED values in place for rollback.
The application ignores those values and includes historical bookings even on retired projects.
In Wicket use **Describe** on a project to edit its description independently of aliases.
Compare the pre-upgrade and post-upgrade day totals, activity IDs, allocations and receipt count before accepting writes.
If verification fails, stop the instance and restore the closed backup alongside the previous executable before reopening access.
Do not overwrite later writes with an earlier backup.

## Single-server rehearsal

The initial storage choice for activity 18 is file-backed H2.
The [roadmap](../openspec/planned-changes/README.md) tracks PostgreSQL, the longer-term access model and CI/CD separately.
No mobile authentication or public self-registration is included.
The current single operator can administer every configured owner.

1. Build a versioned executable with `mvn -Peditor clean verify` and retain the previous executable.
2. Run one instance under a dedicated OS account with a private, writable directory outside the web root.
   Set `SPRING_PROFILES_ACTIVE=production`, `TIMESHEET_DATABASE=/var/lib/timesheet/bookings` and a unique `TIMESHEET_PASSWORD` through the service secret store.
   Supply the database path without a file extension.
   EclipseLink creates missing tables on first start, including editor receipts.
   This is for a new database and does not migrate an older schema.
   Before upgrading an existing database, back it up and migrate the owner table to include a nullable unique login and a non-null unique nameKey populated with the normalised name.
   Resolve duplicate names before applying the unique constraint.
   For a database predating client prefixes, add nullable `ticket_prefix VARCHAR(254)` to the client table once.
   Initialise only the DSP client to `WI#` during this migration and increment its version.
   Do not reapply the initial value on startup because an operator may have cleared it.
   Check project codes globally and ticket numbers per client for collisions and length limits after uppercasing with Locale.ROOT.
   Resolve collisions before converting stored codes and numbers and rebuilding project name keys from the uppercased names.
   Retain the existing UUIDs and ticket links.
3. Keep the listener on loopback and put a TLS reverse proxy on a dedicated hostname in front of it.
   Redirect HTTP to HTTPS and overwrite incoming forwarding headers at the trusted proxy.
   Forward the original host, HTTPS scheme and public port so same-origin POST checks see the public URL.
   Allow the Wicket application and its resources under /wicket/, the editor under /timesheet/ and POST /graphql.
   Serve the landing page at / and /index.html.
   To expose the authenticated explorer, also allow /graphiql, /graphiql/, /graphiql/schema and the /webjars/ paths for graphiql, react and react-dom.
   Disable proxy caching for these routes and reject other application paths.
   Keep cross-origin access disabled.
4. Check that anonymous requests cannot read days, then sign in, record an activity, restart and confirm its duration and links.
   Test logout and rejection of requests from another origin.
   Rehearse these checks before exposing a live instance.
5. Stop the service before copying the complete data directory to a protected backup alongside the corresponding artifact version.
   Rehearse restoring the copy into an isolated directory and verify activities and receipts before rollout.
   For rollback, disable editor and GraphQL routes, stop writes, retain the current data and restore the matching database and application together.
   Account for edits made since the backup before reopening access.
