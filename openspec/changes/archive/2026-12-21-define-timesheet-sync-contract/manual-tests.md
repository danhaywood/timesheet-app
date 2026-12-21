# Activity 13 manual checks

Run each command from contract/ with Maven and JDK 21.
Every test creates fresh synthetic data and should finish with BUILD SUCCESS.
Inspect the named test in src/test/kotlin for its exact assertions.
The trial needs local loopback access.
Checks 1–5 also verify existing booking and catalogue rules in the reference model.
Live Android and Causeway integration remains unverified and outside this trial.

## MT-1 Versioned mobile scope

**Given** Dan’s 23:45 quarter hour and 0.75 unscheduled hours.

**When** running `mvn -B '-Dtest=DomainTest#scope' test`.

Inspect target/day.json for start 1425, hours 0.25 and a separate null start, with no archive field.

**Then** Other owners are rejected and the day remains 2026-12-20.

Result:

## MT-2 Stable catalogue identity

**Given** DSP, TDA1 and a newly created unused project.

**When** running `mvn -B '-Dtest=DomainTest#catalogue' test`.

Check the mapping and palette assertions.

**Then** An unconfirmed match and replacement client fail and TDA1 returns first after reactivation.

Result:

## MT-3 Atomic day edits

**Given** TDA1 at 10:00 and TDA2 starting at 10:30.

**When** running `mvn -B '-Dtest=DomainTest#overlap' test`.

Check the conflict and resubmission assertions.

**Then** The 11:00 retry succeeds and stale deletion preserves the web note.

Result:

## MT-4 Client tickets and reconciliation

**Given** DSP and ECP both using WI#001.

**When** running `mvn -B '-Dtest=DomainTest#tickets' test`.

Check the canonical IDs, notes and empty link assertions.

**Then** The clients remain distinct and explicit removal leaves one hour needing itemisation.

Result:

## MT-5 Atomic day edits and reconciliation

**Given** A one-hour DSP link on TDA1 and TDA2 as destination.

**When** running `mvn -B '-Dtest=DomainTest#transfer' test`.

Check the resulting link and readiness assertions.

**Then** The same link carries four ticks and concurrent correction prevents a stale move.

Result:

## MT-6 Durable pending operations and receipts

**Given** One shared boundary change and tomorrow’s deletion.

**When** running `mvn -B '-Dtest=RecoveryTest#receipts' test`.

Check the queue counts after reopening and duplicate receipt delivery.

**Then** Two operations become one and then zero after resolving and acknowledging the deletion.

Result:

## MT-7 Durable pending operations and receipts

**Given** Two offline note changes from Design to X to Y.

**When** running `mvn -B '-Dtest=RecoveryTest#history' test`.

Check the count after Undo, Redo and compensation.

**Then** Undo reaches zero and replaying the compensation restores Design.

Result:

## MT-8 Incremental recovery

**Given** Two bookings, a deletion and a later insert.

**When** running `mvn -B '-Dtest=RecoveryTest#pages' test`.

Check the interrupted page, next pass and snapshot assertions.

**Then** The first pass leaves only TDA2 and expiry recovery keeps the pending deletion.

Result:

## MT-9 Comparable transport trial

**Given** Two adjacent bookings and WI#001.

**When** running `mvn -B '-Dtest=TrialTest#compare' test`.

Compare both target/*.jsonl traces with contract/trial.md.

**Then** Eight requests per adapter yield matching data and retries confirm revisions 1 and 2.

Result:

## MT-10 Durable pending operations and receipts after conflict resolution

**Given** a dispatched deletion, a subsequent offline edit on another date and a conflicting web correction.

**When** running `mvn -B '-Dtest=RecoveryTest#resolutionInvalidatesOldHistory' test`.

**Then** the conflicting operation replays its original result even after the web correction is reversed.
Reusing the ID with changed content fails.
Explicit resolution invalidates old Undo snapshots and leaves both pending operations intact.

Result:

## MT-11 Built-in Causeway viewers

**Given** Maven and JDK 21, use the backend trial profile from the repository root.
It seeds Dan’s adjacent TDA1 and TDA2 bookings on 2026-12-20 with WI#001 on TDA1.

**When** running `mvn -B -f backend/pom.xml -Pviewer-trial clean verify`, inspect TOTAL and REVISIONS and the files in backend/viewer-trial/target/.

**Then** all three viewers return the expected projects, ticket details and notes.
Expect 12 REST reads and three reads per GraphQL style.
Inspect the simple and rich day responses for their respective roots and compare the generated boundary signatures in the two .graphqls files.
The move and replay requests must match within each viewer.
All three day revisions advance after the first move, intervening edit and replay.
The replay currently returns the boundary to 11:15, demonstrating the need for receipts.
The ordinary backend tests must still pass.

Result:
