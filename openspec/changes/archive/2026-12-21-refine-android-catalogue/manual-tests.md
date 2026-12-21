# Android project and ticket refinements

## Pixel trial

The user reported that the refinements worked well on a Pixel 6 Pro on 2026-12-21.
The final trial build was version 1.0 (1), debug, APK ID `e0cca4695bef`.
Individual manual case results were not reported.

## Setup

Open `android/` in Android Studio and run the debug app on a Pixel or phone emulator running Android 17 (API 37).
Use the working timeline and its Projects button, with DSP’s TDA1 and TDA2 and ECP’s BA_CM (ADM).
Choose unused test numbers if examples already exist.
Use a disposable emulator for cases that change saved work or require fresh fixtures.
These manual checks are unverified until recorded below.
MT-1 and MT-2 cover descriptions, MT-3 and MT-4 cover colours and MT-5 through MT-8 cover tickets.
MT-2, MT-6 and MT-7 also check existing work, totals and history.

## MT-1 · Describe and find a project

**Given** TDA1 and TDA2 in Projects, set both descriptions to “DSP, Support” and save each.

**When** you restart, search for “dsp,  support”, open TDA1, clear its description and save.

**Then** both projects initially match once and only TDA2 matches after clearing.
The description keeps its punctuation and case and the editor has no alias fields.

Result:

## MT-2 · Upgrade and edit a legacy project

**Given** the version 7 fixture in `ProjectStorageTest.upgradeVersionSevenAndPreserveHiddenAliases` under `app/src/androidTest`.

**When** you run the test from Android Studio on the emulator and inspect the project after reopening.

**Then** NORTH keeps its hidden North alias, description “Mixed, Case”, colour #123ABC and the original activity note.
Legacy aliases are absent from the search results unless the code or description also matches.

Result:

## MT-3 · Preview and cancel a colour

**Given** BA_CM (ADM) with an unsaved description, open Colour and note the initial hex value.

**When** you drag on the wheel, adjust brightness, rotate the phone and cancel the picker.

**Then** the preview follows the selection with legible text and retains the chosen value through rotation.
Cancelling restores the original colour and keeps the unsaved description.

Result:

## MT-4 · Set a precise colour without dragging

**Given** Projects → Add project, enter a unique code and open Colour.

**When** you enter #GG0000, correct it to #123ABC, choose Use colour, create a client inline and save the project.

**Then** invalid input has an inline warning and blocks acceptance.
The accepted colour survives client creation and restart.
Check black and white in both themes for contrasting preview and palette text.

Result:

## MT-5 · Create and reuse a shared ticket

**Given** a draft description on TDA1, open Tickets · DSP and add wi#0012 with title “Estimate Straße” and description “Review next week”.

**When** you save the ticket, go Back, cancel the project and search for “straße” from TDA2.

**Then** the draft survived Back but was discarded by Cancel.
WI#0012 remains available with its details on both DSP projects and in the activity picker.
A duplicate number is rejected and ECP cannot see this DSP ticket.

Result:

## MT-6 · Protect saved time

**Given** a TDA2 booking of 60 minutes last month tagged WI#0020, deactivate TDA2.

**When** you open WI#0020 from TDA1 and check the monthly totals.

**Then** Delete ticket is disabled with an explanation and DSP retains the same time.
The inactive project's details also offer access to the DSP ticket list.

Result:

## MT-7 · Protect Undo and Redo

**Given** an untagged TDA1 activity, attach a new ticket WI#0030, save and Undo.

**When** you inspect WI#0030 in Projects, return to the same day, Redo, remove the tag and save.

**Then** the Redo step prevents deletion during the first inspection.
After unlinking, Undo protects the ticket and restores the same link without changing minutes.

Result:

## MT-8 · Delete an unused ticket

**Given** separate unlinked DSP and ECP tickets numbered PF-90210, open the DSP ticket through TDA2.

**When** you select Delete ticket and restart.

**Then** the ticket is absent from DSP search and the activity picker.
ECP retains its ticket and no bookings were created or deleted.

Result:

## MT-9 · Edit directly from the palette

**Given** a free slot on the working timeline, tap it to select a pending range.

**When** you hold TDA2 still in the palette, change the description and cancel.

**Then** the TDA2 editor opens directly and Cancel returns to the timeline without creating an activity or changing the description.
Repeat the hold and save a description, then reopen TDA2 to verify it.
Check that a short tap assigns a fresh selection and that a vertical swipe scrolls a long palette while dragging left onto the grid still creates an activity.

Result:

## MT-10 · Identify the installed build offline

**Given** the working timeline at 125% zoom with a pending time range, tap the information icon beside Redo.

**When** About opens, compare the version and variant to the installed build and check the local installation time.
For an APK installed directly from this workspace, compare the APK ID to the first 12 digits of `shasum -a 256 android/app/build/outputs/apk/debug/app-debug.apk` from the repository root.

**Then** About shows the matching details without network access.
Close and Android Back both return to the same day, zoom and pending range without changing Undo or Redo.

Result:
