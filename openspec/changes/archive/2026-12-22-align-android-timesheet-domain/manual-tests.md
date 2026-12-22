# Android domain alignment checks

## Setup

Open `android/` in Android Studio with JDK 25 and the API 37 emulator.
Follow the [target selection instructions](../../../../docs/android-agent-workflow.md) before running device tests.
Run the named test methods individually in Android Studio and use breakpoints at their assertions to inspect the values below.
The tests use the [Dan response](../../../../contract/graphql/samples/dan.response.json) and disposable Room databases.
There is no connection screen or upload step in this change.

## MT-1 — Isolated weekly mapping

**Given** Dan's week beginning 14 December 2026, inspect `AndroidWeekTest.isolatedWeek` in the JVM suite.
**When** the preview returns, inspect the Sunday rows and then run `rejectEntireResponse`.
**Then** six days lack server IDs, the final slot ends at minute 1440 and unscheduled work lasts 2700 seconds.
The numbers `001` and `WI#001` are distinct and the alias order is Old, Historic.
Foreign owners, a different Monday, missing notes, errors and a 300-second increment all reject the entire response.

Result:

## MT-2 — Preserve local and server identities offline and preserve pending snapshots

**Given** the version 10 database created by `ProjectStorageTest.upgradeTenPreservesLinksAndQueue`, inspect the entry, ticket and link IDs before opening Room.
**When** the test upgrades and reopens the database twice, inspect the ordered pending rows.
**Then** the edited project description, ticket number, local keys and pending payloads survive with no server identity or allocated seconds.
After mapping an unrelated day, the inverse of the isolated waiting edit still removes it.

Result:

## MT-3 — Preserve nullable data and known empty days

**Given** the modified fixture in `WeekStorageTest.roundTrip` with an empty Monday and absent Tuesday, run the test on the emulator.
**When** the seeded database reopens, inspect the references and ticket rows.
**Then** Monday retains revision 9007199254740993 and Tuesday has no reference.
The first ticket retains a null title and an explicitly empty description.
The local and server keys match the initial mapping and the queue stays empty.

Result:

## MT-4 — Keep each interval on its recorded date and preserve retained ticket allocations

**Given** the mixed Sunday in `WeekStorageTest.protectHiddenTimeAndRetainedLinks`, inspect the 04:45–05:15 booking, earlier interval and unscheduled entry.
**When** the test attempts a 05:00 booking, edits only the notes, previews a fixture while the edit is pending and performs Undo and Redo, inspect the queue and reopened day.
**Then** the overlap fails, the total stays at 225 minutes and all three hidden entries survive.
The pending edit is unchanged by preview, disappears on Undo and returns on Redo.
Both links retain their IDs and their respective 3600-second and unspecified amounts.

Result:

## MT-5 — Preserve pending snapshots and update readiness

**Given** the fully allocated 10:00 booking in `WeekStorageTest.rollbackThenResize`, run the test with its queue failure trigger.
**When** the test shortens the booking by 15 minutes and retries after removing the trigger, inspect both outcomes.
**Then** the failed transaction leaves the original day and empty queue intact.
The successful edit keeps 3600 allocated seconds, changes readiness to false and queues the edit.

Result:

## MT-6 — Timeline history across midnight and travel

**Given** an offline emulator with a free final slot on 20 December, create a 23:45–24:00 booking with a ticket and open its notes.
**When** the device zone changes across midnight, finish the edit, use Undo and Redo and navigate to 21 December.
**Then** the booking belongs only to 20 December, the notes follow the history actions and Undo does not cross dates.
This interactive check is *unverified*.

Result:

## Implementation verification

The debug build and all 55 JVM tests passed.
The full suite passed 90 tests on the API 37 emulator before the review fix.
The corrected APK passed all 32 tests across the six storage and pending-edit classes, including the mixed legacy queue case.
The Pixel was attached, so the runner targeted only the emulator using the documented ADB commands.
