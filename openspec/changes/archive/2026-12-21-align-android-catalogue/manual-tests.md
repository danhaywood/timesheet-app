# Activity 22a · Android catalogue checks

The user reported a successful Pixel 6 Pro trial on 2026-12-21, including the uppercase input and inline validation follow-up.
Individual manual case results were not reported.

## Setup

Open `android/` in Android Studio with JDK 25 and run the debug app on an Android 17 (API 37) emulator.
Use the normal offline timeline with fresh app storage for each independent example.
The starter catalogue includes DSP, ECP, HAL and Home.
Use a disposable emulator for changes you do not want to keep.
For fixture checks, run the named method from the Android Studio gutter under `app/src/androidTest` on that emulator and inspect the assertions or pause in the debugger.
The fixtures use isolated databases.
Manual results are unverified until recorded below.
MT-1 through MT-8 cover the ownership and uppercase changes in `cf239c0`.
MT-3, MT-5, MT-6 and MT-8 also check existing behaviour.

## MT-1 · Manage projects and select one permanent client

**Given** a new project in Projects → Add project, enter `borealis`, alias `North` and a green swatch.

**When** you try saving without a client, then select HAL, rotate the device, save and reopen the project.

**Then** the form requires a client and explains permanence before saving.
BOREALIS appears once with its colour and alias.
HAL is read-only even before any bookings and after deactivation.

Result:

## MT-2 · Maintain clients and protect references

**Given** a new project `Orbit`, create `Local Studio` inline and cancel the project.

**When** you reopen Add project, select the saved client, save Orbit and deactivate it, then rename the client to `Local Design` in Clients.

**Then** the cancelled project left no duplicate.
ORBIT shows Local Design and the client cannot be removed.
A duplicate name differing only in spacing or case is rejected.

Result:

## MT-3 · Find by alias and reject duplicates

**Given** an inactive STRASSE under HAL with alias `Blue Sky`, try adding `Straße` under DSP.

**When** you change the rejected code to `studio`, try aliases `studio` and `Blue,Sky` individually, then save with `Blue Sky` and search for `blue  sky`.

**Then** each invalid value keeps the form open for correction.
Both projects appear once with their status and the alias keeps its spelling.

Result:

## MT-4 · Complete an unresolved assignment

**Given** the six unresolved projects in `ClientDirectoryTest.resumeLegacyAssignmentsAfterReopeningDatabase`.

**When** the test assigns Domestic to Home and reopens the database.

**Then** five projects still need clients and DOMESTIC shows Home without a picker.

Result:

## MT-5 · Identify and reuse tickets within one client

**Given** a TDA1 activity, add `wi#0012`, give it the title `Estimate Straße` and save.

**When** you edit a TDA2 activity and search by `straße` and then `Wi#0012`, select the ticket and save.

**Then** both searches find WI#0012 and the exact number offers no duplicate creation.
An ECP activity can create its own WI#0012 without seeing the DSP title.

Result:

## MT-6 · Change an activity and restore history

**Given** a 60-minute TDA1 activity with a DSP ticket, note the monthly totals.

**When** you move it to TDA2, save, Undo and Redo, then try changing it to BA-CM (MNT).

**Then** the DSP ticket follows both DSP projects and the DSP total stays constant.
The ECP change requires removing the incompatible ticket.
Cancel and check that TDA2 still has the link.

Result:

## MT-7 · Upgrade a populated catalogue and check direct writes

**Given** the version 6 fixture in `ProjectStorageTest.upgradeVersionSixNormalisesCodesWithoutMergingWork`.

**When** the test opens the database twice and attempts a duplicate project and a 101-character client name.

**Then** the ECP examples read BA-CM (MNT) and BA_CM (ADM), as on a fresh install.
STRASSE and STRASSE-2 remain distinct, as do SS#001 and SS#001-2.
The original link and 60 minutes survive and neither invalid write commits.

Result:

## MT-8 · Commit project and activity changes atomically

**Given** the isolated fixtures in `ProjectStorageTest.atomicAliasChangeIdempotencyAndCompetingUpdates` and `TicketStorageTest.failedLinkInsertRollsBackTicketAndActivity`.

**When** you run each test and inspect the snapshots around the failed writes and retries.

**Then** a stale edit cannot replace the saved project or leave partial aliases.
A failed link insertion leaves no new ticket or partial activity change.
Retrying a committed save does not duplicate records.

Result:

## MT-9 · Uppercase project input and inline feedback

**Given** the fresh ECP catalogue, open Projects → Add project.

**When** you paste `ba-cm (mnt)`, tap Save, replace the name with `demo-01` and tap Save again without selecting a client.

**Then** the field shows BA-CM (MNT) before the first save and DEMO-01 before the second.
The duplicate warning appears under the name and the missing client warning appears beside the picker.
Open Add client and save a blank name to check its warning beside the client name.

Result:

## MT-10 · Locate an invalid alias

**Given** a new project named DEMO-02 with DSP selected, add three aliases North, South and North.

**When** you scroll to the name and tap Save.

**Then** the form scrolls to the duplicate warning at the third alias.
Changing that alias to East clears the warning and the other entries keep their case.

Result:

## MT-11 · Enter uppercase tickets and preserve title search

**Given** a TDA1 activity, open Add ticket.

**When** you type `wi#0012`, move the cursor before the digits, insert `a`, then replace the text with 254 letters followed by ß.

**Then** the input shows WI#0012 and then WI#A0012.
The final input exceeds the limit after conversion, the warning appears beside the input and Create is unavailable.
Repeat MT-5 to check that title search still finds Straße.

Result:
