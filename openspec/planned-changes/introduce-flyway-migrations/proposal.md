# Introduce Flyway migrations for the timesheet backend

[Deployment roadmap](../README.md#deployment-on-the-ubuntu-mac-mini) · Outline proposal

## Why

Complete this change before saving or importing real timesheets on the Ubuntu mini.
The [backend configuration](../../../backend/webapp/src/main/resources/application.properties) currently disables Flyway and lets EclipseLink create tables.
Once we depend on saved bookings, each schema change needs a repeatable upgrade that preserves the data.

## Scope

- Keep embedded H2 and the existing production database path at `/var/lib/timesheet/bookings.mv.db`.
  Android storage and database engine changes are outside this work.
- Capture the current schema in a reviewed initial SQL migration, including constraints, indexes and sequences.
  Run Flyway before JPA initialisation and disable EclipseLink schema generation.
  Exercise the same migrations in the in-memory demo, integration tests and file-backed production profile.
- Start the first live store empty.
  Existing rehearsal fixtures can be recreated in a fresh store.
  Stop on an unexpected populated database without migration history and leave it intact for inspection.
- Name the initial migration and every subsequent versioned migration `Vyyyymmdd_hhMM__xxxx.sql`.
  Use the calendar date in year, month, day order and the 24-hour time in hours and minutes, followed by two underscores and a short description.
  For example, `V20261223_1435__create_timesheet_schema.sql` represents 23 December 2026 at 14:35.
  Give each migration a unique timestamp later than the preceding version.
- Add new versioned migrations for subsequent changes and keep applied migrations immutable.
  Fail startup on validation or migration errors before accepting requests.
- Update the [deployment runbook](../../../backend/runbook-backend-deploy.md#11-upgrade-or-roll-back) to cover the first live installation, migration checks, cold backups and recovery with the matching JAR and database.

## Demonstration

1. Create a fresh file-backed database, verify migration history and restart without reapplying changes.
2. Populate the initial schema with representative bookings, ticket numbers, owner bindings and a saved operation receipt.
   Apply a subsequent migration in a test fixture and verify identities, durations, revisions and login bindings survive.
   Retry the saved operation and confirm it returns the original receipt without duplicating a booking.
3. Verify that a checksum mismatch, failed migration or unrecognised existing schema stops startup.
   Rehearse restoring the pre-upgrade backup with its original release and confirm the saved week and receipt are readable before resuming writes.
