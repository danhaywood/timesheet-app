# Check project management offline

## Setup

Open `android/` in Android Studio and use the Medium Phone API 37 emulator from the [Android guide](../../../../docs/android-agent-workflow.md).
Use a disposable installation with the six starter projects and free slots for each independent scenario.
Run the normal debug app in airplane mode unless a scenario specifies the debug sample.
Use the guide’s normal force-stop and launch command to restart without deleting data.
The examples create their own records in the private `timesheet.db`.
Use in-place upgrades on personal phones and reserve all database fixtures and fault injection for the emulator.

## MT-1 — Upgrade existing records

**Given** an Activity 6 installation with Alpha yesterday from 09:00 to 10:00 labelled Review and Beta today from 23:45 to 24:00, install the Activity 7 debug APK in place.
**When** you open each date offline and tap Projects, inspect both allocations and the active list.
**Then** all six projects retain their colours and order and both entries retain their original fields.
Rename Alpha to Atlas and restart to check that a second Alpha does not appear.
The populated upgrade and failed migration retry are covered by ProjectStorageTest and *unverified manually* on a populated installation.

Result:

## MT-2 — Manage names, aliases and activation

**Given** a new Alpha allocation yesterday at 07:00, open Projects and edit Alpha.
**When** you rename it Atlas, choose Purple, add North as an alias and save, then create Borealis with the same alias, search for north.
**Then** the search lists both projects once.
Deactivate Atlas using its Active switch and Save.
Check that yesterday’s purple Atlas remains readable while the palette excludes it.
Record Borealis at 07:00 today and Domestic from 07:30 to 08:00, leaving 07:15–07:30 blank.
Restart and verify both dates, then reactivate Atlas and verify it precedes Beta while Borealis stays last.

Result:

## MT-3 — Check validation, cancellation and recovery

**Given** the starter projects, open Add project and enter “ beta ”.
**When** you save, correct the invalid name, enter a duplicate alias and try to save again, check both errors.
Cancel and reopen the list.
**Then** no new project appears and Beta is unchanged.
Run ProjectManagerTest, ProjectSaveTest and ProjectStorageTest for draft recovery, failed confirmation reads, stale writes and atomic rollback.
Fault injection and validation are *unverified manually*.

Result:

## MT-4 — Preserve corrections and Undo

**Given** an Alpha entry yesterday at 09:00, switch to the bottom palette at 150% and reassign the entry to Beta.
**When** you deactivate Alpha, return to the day and tap Undo, check the allocation and palette.
**Then** Alpha returns on the entry only, with the same date, visible time, zoom and palette placement.
Edit the note and resize the entry, then reassign it to Beta.
Deactivate all projects and check that the empty palette opens the manager to reactivate Alpha.
These cases are covered by automated tests and *unverified manually*.

Result:

## MT-5 — Check palette access and sample isolation

**Given** twenty projects with long names and enlarged text, scroll the right palette to the last project and tap it after selecting a slot.
**When** you undo and drag the last project from the bottom palette to 07:00, check the resulting assignment.
**Then** only that project occupies one slot.
With TalkBack enabled, check focus on Projects, search, the edit form and labelled colour choices.
Launch with `--ez sample true` and verify the original six projects and no management action.
Long lists and enlarged text were exercised through Compose tests.
Spoken output is *unverified manually*.

Result:

## Pixel trial

On 20 December 2026 the user reported that Activity 7 worked well on the Pixel 6 Pro.
The request for multi-step Undo is recorded separately in the [timeline ergonomics roadmap](../../../planned-changes/improve-timeline-ergonomics/proposal.md).
