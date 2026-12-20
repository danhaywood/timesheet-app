# Timesheet backend

This standalone Java 21 application uses Apache Causeway 4.0.0-M2, Wicket and EclipseLink.
The in-memory H2 database resets when the application stops.

## Try it in IntelliJ IDEA

Open the worktree root to keep `openspec/` visible and import `backend/pom.xml` as a Maven project.
Use **Find Action** (⇧⌘A on macOS) to open **Load/Unload Modules**.
Keep both `backend` (worktree files) and the four Maven modules (including `webapp`) loaded.
If IntelliJ highlights `TimesheetApplication` in red, check that `webapp` is loaded and reload the Maven project if needed.
Select the **Timesheet Backend (standalone)** Spring Boot configuration and click **Run** or **Debug**.
It launches `TimesheetApplication` directly with the `temurin-21` SDK and a local demo password.
To test a breakpoint, set one in `Projects.create` and create a project while debugging.

Open [Timesheet](http://127.0.0.1:8080/wicket/) and sign in as `owner` with `local-demo`.
Select your timezone if prompted.
Use **Catalogue → Create Client** before **Projects → Create**.
A project keeps its original client permanently, even when inactive.
Enter a hex colour such as `#4772E8` and optional comma-separated aliases.
Use **Projects → List All** to check the saved project.
For the starter catalogue enable the `demo` Spring profile locally.
The default is an empty database and either `prod` or `production` disables seeding.

## Record and review a working day

Use **Catalogue → Create Owner** to set the booking increment in hours.
The demo uses 0.25 for Dan and 0.01 for Seb and Andi.
Select **Timesheets → Open Day** with an owner and date to open or create the day.
Choose **Record** and enter decimal hours, leaving the start time empty for an unscheduled booking.
Use **Adjust Boundary** on the earlier of two adjacent activities to change their shared endpoint.
The day totals count each activity once, including activities without tickets.

Create work items under **Catalogue → Create Ticket** and use **Add Ticket** on an activity of the same client.
Use **Allocate** on a link to set or clear an amount.
The export status highlights missing or mismatched amounts for itemised clients such as DSP.
Correcting a booking preserves the existing breakdown.
Moving a ticket within the same day transfers its amount and leaves both activity durations unchanged.

## Build and run from a terminal

From this directory with Maven and JDK 21, run the following commands.

```sh
mvn clean verify
TIMESHEET_PASSWORD=local-demo java -jar webapp/target/webapp-*-exec.jar
```

The server binds to loopback for development.
Use the demo password only for local testing.
Assisted allocation, deployment and synchronization are future [roadmap work](../openspec/planned-changes/README.md).
The [shared contract](../contract/) will define synchronization independently of the web domain.
