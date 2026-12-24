# Independent review of sync-timesheet-activities

Reviewed `af97073` through `dc5fff4`, including proposal `84ccff4` and the working tree's tracked and untracked implementation, tests, fixtures, runbook and manual pack.
Scope covers backend, contract and shared code in tasks 1–3 and 5.3.

## Regressions introduced by this change

Both findings were resolved during review.
No open regressions remain in scope.

### P2 · Guard the second project on a cross-project boundary — resolved

The baseline browser path allowed an omitted target and the new mobile path initially inherited that behaviour.
A TDA1 and TDA2 boundary could therefore commit against an outdated TDA2 revision when its generation still matched.
The revised `backend/webapp/src/main/java/com/danhaywood/timesheetapp/ActivityChanges.java:104–117` requires the paired base project to match the guarded target, using the first project only when both codes match.
`backend/webapp-tests/src/test/java/com/danhaywood/timesheetapp/ActivitySyncTest.java:187–216` covers missing and stale targets before accepting the guarded pair.

### P2 · Check original ticket dependencies before freezing a command — resolved

The new mobile codec initially checked only supplied versions and proposed membership.
A notes edit on a booking linked to WI#001 could freeze without that ticket's version or generation and then fail on the server.
`shared/src/commonMain/kotlin/ActivityExchange.kt:73–89` now checks the affected base rows and their original references, including a paired destination.
`shared/src/commonTest/kotlin/ActivityExchangeTest.kt:50–61` exercises the missing dependencies.

## Pre-existing defects

None identified in the reviewed scope.

## Verification and open questions

Static review covered grants, replay, day validation, journal triggers, paging, recovery and comparison.
`git diff --check af97073` passed.
I parsed deployment test Python sources and checked the three sample requests against their documents, cursor continuity and receipt identifiers.
I did not run builds, databases, deployment rehearsals or device checks.
