# Independent review of enable-mobile-catalogue-writes

Reviewed baseline `50f308a` through `baa3076`, including proposal `80f89f9`, backend implementation `0420afe` and shared contract commit `baa3076`.
I also reviewed the local task checklist and manual test pack.

## Regressions introduced by this change

Two findings were resolved during review.
No findings remain open.

### P2 · Preserve retired project codes when removing a client — resolved

At baseline the Wicket project deletion path preserved a retired code in the client's collection and there was no mobile client deletion path.
The initial implementation before the correction in `0420afe` let a phone delete an otherwise empty client after deleting its final project, taking the reservations with it.
A different client could then reuse the retired code in Wicket or through a mobile create acknowledging the marker.
The revised dependency check at `backend/webapp/src/main/java/com/danhaywood/timesheetapp/CatalogueChanges.java:128–135` blocks removal when the client still holds reservations.
The test at `backend/webapp-tests/src/test/java/com/danhaywood/timesheetapp/MobileAccessTest.java:325–336` submits a fresh operation at the refreshed parent revision and then attempts reuse under ECP.

### P3 · Prevent the next Wicket project position overflowing — resolved

The baseline allocated sequential palette positions internally.
The new mobile create and update paths at `backend/webapp/src/main/java/com/danhaywood/timesheetapp/CatalogueChanges.java:151–164` allow an explicit position of 2147483647.
Adding one during a subsequent Wicket create would save a negative value and break both shared decoders at `shared/src/commonMain/kotlin/WeekValidation.kt:49` and `shared/src/commonMain/kotlin/CatalogueExchange.kt:65`.
The revised allocator at `backend/module-timesheet/src/main/java/com/danhaywood/timesheetapp/Projects.java:63–66` caps the position at the maximum and retains UUID ordering for ties.
The mixed mobile and Wicket case is covered at `backend/webapp-tests/src/test/java/com/danhaywood/timesheetapp/MobileAccessTest.java:306–316` in `0420afe`.

## Pre-existing defects

None identified in the reviewed scope.

## Verification and open questions

I traced the mobile allowlist, binding and grant checks, snapshot projection, transactional receipts, deletion paths, recovery metadata and shared Kotlin validation.
The revised lookup at `backend/webapp/src/main/java/com/danhaywood/timesheetapp/MobileAccess.java:29–42` reads the active owner's UUID and grant directly from the database.
At `backend/webapp/src/main/java/com/danhaywood/timesheetapp/CatalogueChanges.java:39–58` the transaction locks the dataset and matching active, write-enabled owner and checks the exact login before receipt lookup.
The revoke and replay checks at `backend/deploy/tests/lifecycle.py:52–60` exercise denial while preserving weekly reads and replay after reauthorisation.
I also checked the competing create and stale parent cases at `backend/webapp-tests/src/test/java/com/danhaywood/timesheetapp/MobileAccessTest.java:346–381`.
`git diff --check 50f308a` passed.
I parsed the deployment Python sources, checked the catalogue operations in the separate application and trial schemas, matched both sample requests to their GraphQL documents and verified the sample receipt against its command.
I reviewed the regression tests statically and left build, integration and Docker execution to the implementing agent.
I did not verify live Tailscale access, Wicket action placement or physical Android behaviour.
