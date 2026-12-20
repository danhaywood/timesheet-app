# Activity 8a manual checks

## Setup

Open `android/` in Android Studio, sync and run the debug app normally on an API 37 emulator or Android 17 Pixel.
Use airplane mode after installation for offline checks.
Use a disposable emulator for fresh installations, upgrade simulations and the [representative catalogue](proposal.md#representative-sample-data).
Keep the working phone’s database intact.
The fixed debug sample uses a separate timeline and does not support project management.
Use Projects then Clients for the directory and Projects then Add project for a new assignment.
The normal app provides the catalogue with Include in client totals on except for Home.
For reproducible automated fixtures run ClientDirectoryTest, ProjectStorageTest and MonthlyStoreTest from the Android test sources on the emulator.
Each uses a private test database.
Manual expectations below are unverified on the Pixel.

## MT-1 Starter catalogue and cancellation

Covers initial local records, offline project management and required selection.

**Given** a fresh normal database with the four starter clients, thirteen projects and no time.

**When** you open Add project, start Demo and attempt to save without a client.
Choose client, add Acme, save the client and cancel the project.
Create Demo again, search for “ac”, select Acme and save.
Record time and restart offline.

**Then** saving without a client is blocked and adding Acme keeps the Demo draft.
Cancelling keeps Acme and restarting shows one Demo linked to Acme with the recorded time intact.

Result:

## MT-2 Directory rules and removal

Covers maintaining clients and protecting references.

**Given** a disposable database containing the representative catalogue with Domestic inactive.

**When** you open Clients, add North Star and try to rename it to “ dsp ” or a blank name.
Cancel, inspect Home, then remove the unused North Star.

**Then** names are alphabetical, ECP has eight projects and Home has one.
Both invalid names are rejected and cancellation preserves North Star.
Home explains why removal is disabled and North Star can be removed.

Result:

## MT-3 Preserve existing work

Covers project upgrades, conversion of labels and resumable legacy assignment.

**Given** a disposable Activity 8 installation with TDA1 and inactive TDA2 assigned to DSP, only Domestic, Chores and inactive Admin unassigned, aliases and saved time on two dates.

**When** you install the update in place, check Domestic is already linked to Home, filter Needs client, assign Chores to Home, restart and record more time before assigning Admin.

**Then** DSP appears once with both projects and TDA2 remains inactive.
Existing custom names, aliases, relative order, notes and durations survive the upgrade.
Only Admin remains pending and its earlier time remains visible By project.
Use ProjectStorageTest for the injected migration failure and retry and for versions 1 and 2.

Result:

## MT-4 Exclusions and earlier months

Covers client inclusion, client breakdowns and report consistency.

**Given** the representative catalogue and a day in each of the previous and current months with only TDA1 09:00–10:00, TDA2 10:00–10:45 and Domestic 10:45–11:15.

**When** you rename DSP to DSP Consulting, inspect both months, then enable Home, inspect both months again and rename Home to Household.

**Then** each month initially shows both projects under DSP Consulting for 1h 45m and By project shows 2h 15m.
After the switch Home contributes 30m and both views show 2h 15m.
Changing the name of Home preserves its inclusion setting.

Result:

## MT-5 Reassign and undo an allocation

Covers selection, earlier work, offline edits and report refresh.

**Given** TDA1 and TDA2 under DSP and HAL admin under HAL with only one hour of TDA1 in each reporting month.

**When** you reassign TDA1 to HAL, inspect both months, edit the current allocation to TDA2, inspect totals and use Undo on the timeline.

**Then** the project editor explains the effect on all months.
Both months move to HAL on reassignment and only the current hour moves to DSP on allocation edit.
Undo restores the hour to HAL and each month retains its original duration.

Result:

## MT-6 Upgrade the original palette

Covers starter projects and retirement of unused placeholders.

**Given** a disposable version 4 database with the original six unchanged projects, saved time under Beta and Domestic, and no client assignments.

**When** you install the update, inspect the palette and Clients, rename TDA1 and restart.

**Then** the palette has thirteen active projects with the four specified clients.
Alpha, Gamma, Delta and Admin are gone, Beta is inactive and its recorded time is still available By project.
Domestic retains its recorded time under Home and stays out of client totals.
The renamed project stays renamed without a second TDA1 appearing.

Result:

## MT-7 Try the client example day

Covers the additional isolated debug launch.

**Given** the debug build and an existing working timesheet.

**When** you follow the [client example launch instructions](../../../../docs/android-agent-workflow.md#check-normal-offline-work-on-an-isolated-emulator) with both sample and clients enabled.
Edit the 09:00 TDA1 meeting, exit with Back and launch normally.

**Then** the sample shows eight example activities and a palette of thirteen projects.
The working timeline and monthly reports retain their original records.
Opening the example again restores the original meeting.

Result:

## Coverage

MT-1 through MT-5 exercise the behaviour change requiring linked clients and filtering monthly totals.
MT-3 and MT-5 also check that timeline editing, offline history and Undo still work.

## Pixel trial on 20 December 2026

The user reported that the examples looked fine on the Pixel 6 Pro after eight labelled activities were saved on 30 October 2026.
This feedback covers the trial as a whole and leaves the individual scenario results unreported.
