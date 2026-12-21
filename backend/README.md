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

Open [Timesheet](http://127.0.0.1:8080/wicket/) and sign in as `owner` with `local-demo`.
Select your timezone if prompted.
Use **Clients → Create Client** before **Projects → Create**.
A project keeps its original client permanently, even when inactive.
Enter a hex colour such as `#4772E8` and optional comma-separated aliases.
Use **Projects → List All** to check the saved project.

## Demo data

Open **Timesheets → List Days** to see three examples for 14 December 2026.
The [demo scenario](webapp/src/main/java/com/danhaywood/timesheetapp/TimesheetDemo.java) composes [Causeway persona builders](module-timesheet/src/main/java/com/danhaywood/timesheetapp/fixture) for three owners, four clients, thirteen projects and the following activities.

| Owner | Project | Ticket | Booking |
| --- | --- | --- | --- |
| Dan | TDA1 | DEMO-101 | 09:00–09:45 |
| Seb | TDA2 | DEMO-102 | 1.50 h without start or end |
| Andi | BA-CM (maint) | DEMO-103 | 05:55–09:30 |

The scenario skips databases that already contain clients or owners.
Either `prod` or `production` disables seeding even if `demo` is also active.

## Record and review a working day

Use **Owners → Create Owner** for decimal hour increments or **Create Minute Owner** for whole minutes.
Select **Timesheets → Open Day** with an owner and date to open or create the day.

- Dan uses **Record** with a 0.25 h increment.
  Enter 0.75 h starting at 09:00 for a booking ending at 09:45.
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

Create work items under **Tickets → Create Ticket** and use **Add Ticket** on an activity of the same client.
Use **Allocate** on a link to set or clear an amount.
For minute owners use **Add Ticket Minutes** and **Allocate Minutes** with whole minutes, such as 215 for Andi's example.
The export status highlights missing or mismatched amounts for itemised clients such as DSP.
Correcting a booking preserves the existing breakdown.
Moving a ticket within the same day transfers its amount and leaves both activity durations unchanged.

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
