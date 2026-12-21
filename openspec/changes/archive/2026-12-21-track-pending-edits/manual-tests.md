# Pending edits manual checks

## Setup

Open Android Studio at `android/` with JDK 25 and a disposable API 37 emulator.
Use a fresh debug installation for each scenario and launch the working timeline without the sample flag.
Use Android Studio Database Inspector on timesheet.db to check the queue with the following query.
Examples use the Android starter catalogue as of 2026-12-21.
Manual UI expectations are unverified unless recorded below.

```sql
SELECT sequence, operation, delivery, original, replacement FROM pending_edits ORDER BY sequence;
```

## MT-1 Atomic local operations and pending feedback

**Given** an empty 20 December 2026 with zero pending edits and airplane mode enabled.

**When** saving TDA1 at 09:00–10:00, reopening it to add and save a new WI#001 tag, saving TDA2 on 21 December at 10:00–11:00, then restarting.

**Then** check three pending edits, a separate local save message and three ordered rows with distinct UUIDs.
The second row contains the entry, ticket and link together.
Check TalkBack reads the count on both dates and the original times remain unchanged.

Result:

## MT-2 Reversible pending work

**Given** a blank 20 December 2026.

**When** adding TDA1 at 09:00–10:00, editing its notes to Review and tapping Undo twice followed by Redo.

**Then** expect counts of 1, 1, 1, 0 and 1 respectively.
Verify existing Undo behaviour restores the entry without the later notes.

Result:

## MT-3 Catalogue operations

**Given** the starter DSP client and TDA1.

**When** changing the project description to Review and colour to blue in one save, creating standalone ticket WI#777 and deleting that unused ticket.

**Then** check counts of 1, 2 and 1 and verify that the project row retains the client UUID, description and colour.

Result:

## MT-4 Simulated delivery and compensation

**Given** the private test databases created by PendingStorageTest.

**When** running boundaryAndDeletionSurviveRestartAndDuplicateDelivery and rollbackAndRestoreAcrossDispatch from Android Studio on the emulator.

**Then** verify both pass, including two pending after restart, one after duplicate delivery and conflict, zero after replacement acknowledgement and a separate compensation after dispatch.
The simulator has no production controls.

Result:

## MT-5 Redo a tagged activity

**Given** a saved TDA1 entry from 09:00 to 10:00 on 20 December 2026 with one pending creation.
Reopen it, add a new DSP ticket WI#888 and save the edit.

**When** noting the second operation UUID, tapping Undo and then tapping Redo.

**Then** check Undo leaves just the new ticket in the second row and Redo restores the original second row with its UUID, ticket, activity and link.
The first row stays unchanged and the count remains two throughout.
Verify the restored activity still shows WI#888.

Result:
