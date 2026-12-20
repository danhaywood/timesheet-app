# Activity 12 manual checks

## Setup

For a quick trial on your Pixel 6 Pro running Android 17, open an activity on TDA1 and try MT-1 through MT-4.
Use an empty test date if you want to save examples.
Saved tickets stay in the client catalogue even when the last chip is removed or an activity is undone.
Use Cancel if you only want to explore the picker.
For repeatable checks, open `android/` in Android Studio with a disposable API 37 emulator.
Use the [Android guide](../../../../docs/android-agent-workflow.md) to launch the isolated client sample for MT-1 through MT-4 or the original sample for MT-5.
The client sample has both TDA projects and an unused 07:00–08:00 hour.
Relaunch the sample before each scenario.
Use a disposable working database for MT-6 through MT-8.
Manual expectations remain *unverified* unless listed under implementation checks.

## MT-1 Add three tickets to half an hour

Covers optional capture, number matching, drafts and shared details.

**Given** a free half hour at 07:00.

**When** you select 07:00 and 07:15, tap TDA1 and open the resulting activity.

**Then** creation needs no ticket.
Use **+ Add ticket** to create WI#001, WI#002 and WI#003, then tap **Done (3)**.
Tap WI#001, enter the title Design and a description, rotate the phone and tap Apply.
Add the activity note Review and save.
All three numbers belong to the same 30 minutes and reopening shows the saved note and details.
Searching for “ wi#001 ” cannot create a duplicate.

Result:

## MT-2 Reuse and remove a ticket

Covers one-tap suggestions, title search and independent activity links.

**Given** a saved TDA1 activity with WI#001 titled Design and a separate TDA2 activity.

**When** you open TDA2 and tap the recent WI#001 suggestion without opening search.

**Then** the chip appears without the keyboard.
Save, reopen TDA1 and remove its final chip with ×.
Save and verify TDA2 still has WI#001.
Remove it there too and search for “sign” on TDA1.
Design remains available under the original number.

Result:

## MT-3 Switch clients

Covers same-client reuse, independent identities and cancellation.

**Given** TDA1 with PF-123 and its title DSP review.

**When** you change the project to TDA2 and then to BA-CM (maint).

**Then** TDA2 keeps the tag and BA-CM (maint) marks the DSP chip as belonging to another client.
Save remains disabled until you return to DSP or remove the incompatible link.
Create an ECP PF-123 and verify it has no DSP title.
Remove the incompatible chip, save, then Undo and Redo to check the exact project and ticket pair.

Result:

## MT-4 Protect drafts and inspect a compressed card

Covers accessibility, cancellation, quick entry and history.

**Given** an untagged 15-minute TDA1 entry with a note.

**When** you add PROPER-786, open the details, press Back and cancel the activity.

**Then** neither the ticket nor a history step was created.
Repeat and save, then zoom to 25%.
Check the spoken project, time, note and ticket number and use the chooser to reopen it.
At large text sizes check that the chip actions and editor buttons are reachable with the keyboard open.
Delete with another ticket still in draft and Undo.
Only the saved ticket returns.

Result:

## MT-5 Legacy projects

Covers missing client references.

**Given** the original isolated sample with the Alpha architecture meeting.

**When** you open the meeting and edit its note.

**Then** the editor explains how to enable tickets and the note saves without a client or ticket.

Result:

## MT-6 Verify monthly totals offline

Covers persistence, duration, reporting and history.

**Given** a fresh working month with only 30 minutes of TDA1 tagged with three work items, 30 minutes of untagged BA-CM (admin) and 15 minutes of Domestic.

**When** you restart offline and inspect Current month in Totals.

**Then** DSP and ECP each show 30 minutes, Home is excluded and By project totals 1h 15m.
Shorten TDA1 to 15 minutes and verify all three tags remain and the client total falls to 45 minutes.
Undo restores the hour and Redo returns to 45 minutes.

Result:

## MT-7 Protect clients and history

Covers project maintenance across all dates and retained tickets.

**Given** a disposable client Test with only one project Trial and one tagged Trial activity.

**When** you try to move Trial to HAL on another day.

**Then** the editor explains why saved tags prevent moving the project.
Remove the link and try again on the activity date.
Undo history still protects it.
Change date and reassign the project.
The client cannot be removed because it owns a reusable ticket.

Result:

## MT-8 Upgrade existing data

Covers the Room migration.

**Given** a disposable version 5 database with an inactive project, a legacy project without a client and a note containing PF-123.

**When** you run ProjectStorageTest.upgradeVersionFivePreservesUnresolvedAndInactiveTime on the emulator.

**Then** the version 6 store retains the original IDs, note, time, client exclusion and project states with zero tickets.

Result:

## Coverage

MT-1 through MT-4 exercise ticket identity, search, editor actions and timeline labels.
MT-5 through MT-8 check the local schema and catalogue protections.
MT-2, MT-4 and MT-6 also verify existing quick entry, history and monthly reporting.
TicketHistoryTest covers conflicting edits, lost acknowledgements and failure recovery.
TicketStorageTest injects a failed link insert and checks transaction rollback.

## Implementation checks

All 43 local unit tests and 62 emulator tests passed.
A further check at twice the default system font scale passed for chip access, Back and compressed card labels.
The isolated client sample showed PF-123 in the editor after keyboard entry.
The normal build installed and launched on the Pixel 6 Pro.
The user reported on 2026-12-20 that Activity 12 worked well on the Pixel.
Spoken TalkBack feedback was not reported.
