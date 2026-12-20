# Backend manual checks

## Setup

From `backend/` use JDK 21 and run `mvn clean verify`.
Set a temporary TIMESHEET_PASSWORD and run `java -jar webapp/target/webapp-*-exec.jar --spring.profiles.active=demo`.
Use http://127.0.0.1:8080/wicket/ with username `owner`, the chosen password and Europe/London.
Restart for a fresh in-memory database before each scenario.

## MT-1 Authenticated administration

- **Given** a fresh private browser session.
- **When** opening the application before and after signing in.
- **Then** the visitor must sign in before seeing Catalogue and Projects.
  Verify three owners, four clients and thirteen projects.
  Restart without the demo profile and confirm the catalogue is empty.
- **Result:**

## MT-2 Catalogue identity and permanent ownership

- **Given** TDA1 on DSP with no activities.
- **When** editing its name and aliases, deactivating and reactivating it.
- **Then** the client cannot be changed, the UUID is preserved and the two ECP BA-CM projects remain distinct.
- **Result:**

## MT-3 Persistent working days

- **Given** Dan and Seb on 21 December 2026.
- **When** recording two adjacent one-hour TDA1 activities at 22:00 and 23:00 for Dan and 2.20 unscheduled hours for Seb.
- **Then** moving the shared boundary to 22:45 leaves Dan with 0.75 and 1.25 hours ending at midnight.
  Verify that adding overlapping time fails and Seb's time stays unplaced when reopening the days.
- **Result:**

## MT-4 Deferred work item checks

- **Given** Dan has a 0.50 hour TDA1 booking with three distinct DSP tickets and Andi has 1.35 untagged ECP hours.
- **When** unlinking one DSP ticket, allocating 0.25 hours each to the others and correcting the booking to 1.00 hour.
- **Then** DSP goes from needing 0.75 hours to ready to underallocated with the original amounts.
  ECP stays ready throughout.
- **Result:**

## MT-5 Transfer a ticket

- **Given** two one-hour DSP bookings and one ECP booking for Dan on the same day, with WI#001 allocated to the first DSP booking.
- **When** moving the link to the other DSP booking.
- **Then** the ECP booking is unavailable, the amount follows the link, the source needs a ticket and the day still totals three hours.
- **Result:**

## Coverage

MT-1 covers the assembly and authentication changes.
MT-2 covers the catalogue change and permanent ownership.
MT-3 through MT-5 cover daily administration and deferred checks.
The automated HTTP test checks sign-in and menu visibility.
Full interactive form sequences and the IntelliJ run configuration are unverified.
