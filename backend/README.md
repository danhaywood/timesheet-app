# Timesheet backend

This standalone Java 21 application uses Apache Causeway 4.0.0-M2, Wicket and EclipseLink.
The in-memory H2 database resets when the application stops.

## Try it in IntelliJ IDEA

Open the worktree root to keep `openspec/` visible and import `backend/pom.xml` as a Maven project.
Use **Find Action** (⇧⌘A on macOS) to open **Load/Unload Modules**.
Keep both `backend` (worktree files) and `timesheet-backend` (Java sources and Maven dependencies) loaded.
If IntelliJ highlights `TimesheetApplication` in red, check that `timesheet-backend` is loaded and reload the Maven project if needed.
Select the **Timesheet Backend (standalone)** Spring Boot configuration and click **Run** or **Debug**.
It launches `TimesheetApplication` directly with the `temurin-21` SDK and a local demo password.
To test a breakpoint, set one in `Projects.create` and create a project while debugging.

Open [Timesheet](http://127.0.0.1:8080/wicket/) and sign in as `owner` with `local-demo`.
Select your timezone if prompted.
Use **Projects → Create** and then **Projects → List All** to check the saved project.

## Build and run from a terminal

From this directory with Maven and JDK 21, run the following commands.

```sh
mvn clean verify
TIMESHEET_PASSWORD=local-demo mvn spring-boot:run
```

The server binds to loopback for development.
Use the demo password only for local testing.
Allocations, deployment and synchronization are future [roadmap work](../openspec/planned-changes/README.md).
The [shared contract](../contract/) will define synchronization independently of the web domain.
