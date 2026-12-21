# Contract checks for 24c.1

## Setup

Use Maven with JDK 21 from [contract/](../../../../contract/).
All inputs are synthetic files in `src/test/resources/`.
Run `mvn -B clean verify` for the complete suite or the individual commands below.
Check the named tests in `target/surefire-reports/` for zero failures and errors.
No device, database or live backend is involved.
Application integration remains unverified until the later 24c stages.

## MT-1 Weekly scope and compatibility

**Given** dan.json, seb.json and andi.json for 14–20 December 2026, inspect the shared DSP project and the absent dates.

**When** running `mvn -B -Dtest=WeekV2Test#scopeAndShape test`, compare the seven dates with the rejected cases in WeekV2Test.kt.

**Then** Dan has six null-ID days with revision zero and no bookings, followed by one persisted Sunday.
Adding Seb’s Sunday booking, changing the version to 3 or duplicating a date must fail validation.

Result:

## MT-2 Exact weekly time values

**Given** example.json and dan.json, find the 23:45 activity and the null-start activity.

**When** running `mvn -B -Dtest=WeekV2Test test`, inspect roundTripDan and timeRules.

**Then** the timed start is 85500 with duration 900 and the unscheduled duration is 2700.
Reversing the conversion restores the complete v1 day.
Andi’s 1680 seconds and Seb’s unscheduled 1800 seconds are valid in their own weeks.
Dan’s overlap, overflow and off-grid examples fail validation.

Result:

## MT-3 Complete catalogue

**Given** dan.json, locate Unused, OLD, WI#001 and 001.

**When** running `mvn -B -Dtest=WeekV2Test#catalogue test`, inspect the round trip with a historical activity on OLD.

**Then** the unused client, retired project, aliases and description survive.
Interactive DSP digits expand once while the complete bare wire number remains distinct.
Ambiguous starter mapping fails without recording a match.

Result:

## MT-4 Corrections and transfers

**Given** the TDA1 and TDA2 bookings and the 2700/900-second split in WeekEditsTest.kt, run `mvn -B -Dtest=WeekEditsTest test`.

**When** reviewing correctProject and preserveMoveAndClear, compare revisions, original link IDs and readiness after each edit.

**Then** the same-client correction advances once and the ECP correction rolls back.
Clearing notes retains both links.
Moving the 2700-second link makes the destination ready and leaves the source incomplete.
Clearing remaining membership keeps the source duration.

Result:

## MT-5 Protected deletion

**Given** a ticket used two weeks before 20 December and an unused ticket numbered 001, inspect protectDeletion.

**When** running `mvn -B -Dtest=WeekEditsTest#protectDeletion test`, check each guard separately.

**Then** an earlier reference, draft, undo or redo state prevents deletion.
The unused ticket can be deleted once all protections are absent.

Result:

## Coverage

MT-1 covers versioned weekly exchange, MT-2 covers exact weekly time values and unchanged v1 data, and MT-3 covers the complete weekly catalogue.
MT-4 and MT-5 cover identity preservation during corrections.
The existing DomainTest, RecoveryTest and TrialTest suites check earlier behaviour.
