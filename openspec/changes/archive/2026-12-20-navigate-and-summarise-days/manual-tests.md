# Check monthly reporting on Android

## Setup

Open `android/` in Android Studio and follow the [Android guide](../../../../docs/android-agent-workflow.md) to build and launch the normal debug app on an isolated Medium Phone API 37 emulator.
Keep the emulator in airplane mode for the offline cases and restore its original settings afterwards.
Use disposable data and start each example with empty reporting months.
The dates assume 20 December 2026 on the device.
Substitute the previous and current local months when running later.
The examples create their own records in the emulator’s private `timesheet.db`.
Use the guide’s force-stop and normal launch commands to restart without clearing storage.
Use in-place upgrades on a personal phone and keep instrumentation on the emulator.

## MT-1 — Assign clients and preserve earlier work

**Given** an Activity 7 installation with Alpha and Beta each holding an hour last month and Alpha having the alias North, upgrade in place.
**When** you open Projects, assign North Star to Alpha, use the suggestion for Beta and save both, restart.
**Then** the previous month’s client view lists North Star once with 2h and both projects.
Clear Beta’s Client, cancel and check it still contributes.
Clear it again and save to reduce the client total to 1h while the project view retains 2h.
Check that North and both original allocations remain.
The upgrade and rollback cases are covered by ProjectStorageTest and ProjectManagerTest and are *unverified manually* on a populated personal phone.

Result:

## MT-2 — Reconcile client and project totals

**Given** Alpha 06:00–09:00, Beta 09:15–10:45, Gamma 11:00–13:00 and Domestic 13:00–13:45 on 12 November, assign Alpha and Beta to Acme and Gamma to Northwind.
Leave Domestic unassigned.
Add Alpha 07:00–07:30 on 20 December and restart.
**When** you open Totals, compare both views and switch to Current month.
**Then** November defaults to By client with Acme 4h 30m and Northwind 2h for 6h 30m combined.
By project includes Domestic for 7h 15m with neither gap counted.
December shows only 30m.
The isolated database demonstration runs in MonthlyReportUiTest.offlineTwoMonthBreakdown.

Result:

## MT-3 — Preserve timeline and report state

**Given** an entry created at 07:00 today with Undo available, select 150% zoom and the bottom palette.
**When** you open Totals, select By project and Current month, then recreate the activity, verify both choices remain selected.
Close and reopen to check that the defaults return.
**Then** reviewing the report preserves the timeline date and Undo.
Without recreating the activity, compare the visible time, palette and zoom before opening and after closing.
This regression check also covers the existing date controls.
Verify the isolated debug sample still has its six projects and no Totals action.

Result:

## MT-4 — Update reports after corrections

**Given** one 30m entry for Alpha under Acme this month and Beta assigned to Northwind, reassign the entry to Beta.
**When** you review Totals, close, undo and reopen, compare both client views.
**Then** Northwind initially shows 30m and Acme shows 30m after Undo.
The project view always totals 30m.
Use MonthlyStoreTest for the failed write and leap day boundary cases and MonthlyReportUiTest for a delayed read followed by retry.
Injected failures are *unverified manually*.

Result:

## MT-5 — Read long and empty reports

**Given** an empty previous month and a current month with recorded time only on unassigned projects, open Totals.
**When** you switch months and select By project, compare the messages and recorded durations.
**Then** the empty month shows zero with no rows and the unassigned month explains where to add Client.
At enlarged font size use TalkBack to navigate month controls and project durations.
Use the twenty-project fixture in MonthlyReportUiTest.retryAndLargeText to check scrolling to the last inactive project.
Spoken audio quality is *unverified manually*.

Result:

## Pixel trial

On 20 December 2026 the user reported that Activity 8 worked well on the Pixel 6 Pro.
The request for separate client maintenance and mandatory project assignments is follow-up roadmap work.
