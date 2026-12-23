# Android client catalogue checks

## Setup

Open `android/` in Android Studio and select the disposable API 37 emulator as described in the [device workflow](../../../docs/android-agent-workflow.md).
Use the normal offline debug app with the starter catalogue unless a scenario specifies its own fixture.
Use an independent database or unused codes for each scenario.
Interactive expectations are *unverified* unless a tester records a result below.

## MT-1 — Create and find projects by code

**Given** a saved HAL client and an unused code BOREALIS, open Projects and choose Add project.
**When** you enter “ borealis ”, select HAL, choose a colour, add the description “North, Aurora” and save, search for “north” and then “bore”.
**Then** both searches find BOREALIS once with the same description.
There is no project name field and the saved code is read-only.
Deactivate it and try creating the same code for DSP.
The inline duplicate warning keeps the draft available.

Result:

## MT-2 — Browse active projects and create from client details

**Given** active DSP project TDA1 and inactive TDA2, open Projects → Clients → DSP.
**When** you type an unsaved client name, choose Add project, enter TDA3 and save using the default colour, inspect the page and then cancel the client edit.
**Then** only TDA1 and TDA3 appear as active projects for DSP.
The form keeps the draft name until cancellation, the saved client stays DSP and the new project remains in the palette after restart.
The directory counts all three projects and blocks removal.

Result:

## MT-3 — Cancel a nested project

**Given** a new project draft with code OUTER and description “Keep”, open the client picker and use Edit on DSP.
**When** you change the client name, start Add project, enter INNER, rotate the emulator and cancel the inner project, inspect the client and back out of the picker.
**Then** the unsaved client name survives until cancelled and OUTER retains its original fields.
INNER is absent and the pending count stays unchanged.

Result:

## MT-4 — Browse recent tickets and protect shared tickets

**Given** the eleven DSP bookings in `ClientDirectoryTest.recentTicketsUseAllProjectsAndExposeOlderTicketsThroughSearch`, pause in the test after opening DSP.
**When** you inspect Recent tickets, open WI#11 and go back to the full list, search for WI#01.
**Then** WI#11 through WI#02 appear in descending order despite the inactive project.
Delete is blocked for the used ticket and WI#01 appears in search.
For repeated uses, ties and unscheduled work compare `TicketsTest.recentClientTicketsIncludeHiddenWorkAndBreakTiesByNumber`.

Result:

## MT-5 — Manage tickets before creating a project

**Given** a saved client with no projects, edit its name without saving and choose View all.
**When** you add ticket TEST-54 with title “Estimate”, return, cancel the client edit and reopen the ticket catalogue, search by title.
**Then** the saved ticket remains available without creating time or changing the client name.
Another client cannot reuse its number.
Deleting the unused ticket removes it after restart.
Project details have no ticket action and the activity editor still offers ticket selection.

Result:

## MT-6 — Preserve version 12 data

**Given** the populated Room fixture in `ProjectStorageTest.version12KeepsLegacyNameWithoutReservingItsCode`, inspect the database before the first Room open.
**When** you run the upgrade and reopen steps, inspect the two projects, saved booking, pending payload and monthly report.
**Then** code ONE retains its legacy name TWO and alias, while creating code TWO succeeds.
The booking retains its ticket, the server revision stays 17, the dispatched payload is unchanged and ONE contributes 60 minutes once.

Result:

## MT-7 — Preserve timeline history and reports

**Given** a saved TDA1 booking this month, edit its notes and use Undo.
**When** you double-tap TDA1 in the palette, change its colour, deactivate it, save and use Redo, inspect the booking and both current-month totals views.
**Then** the notes return, the inactive code and current colour remain visible and each view counts the duration once.
The activity editor can keep this assignment and offers only active alternatives.
Check the full ECP codes in the chooser at default and enlarged text sizes and verify that accessibility announces the project codes.

Result:

## MT-8 — Keep the chosen client while editing another

**Given** an unsaved project with DSP selected, reopen the picker and choose Edit beside HAL.
**When** you change HAL’s name, save the client and go back from the picker, inspect the draft.
**Then** DSP is still selected.
Repeat with DSP itself and check that the updated client name appears without changing the owner.

Result:

## Implementation checks

The Android debug build and all 60 JVM tests passed.
The full API 37 emulator run passed 81 of 83 tests.
A search assertion matched both the input and result, and a Room reopen check timed out.
After changing only the search input to a partial number, all eight client directory tests passed together, including the unchanged reopen check.
Instrumentation targeted the emulator explicitly because the Pixel was also connected.
