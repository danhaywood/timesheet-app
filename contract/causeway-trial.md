# Causeway viewer comparison

**Use GraphQL Simple for the next Android read prototype.**
Its generated fields let the client request the day in one call and open ticket details separately.
Use Rich when the UI needs server-provided metadata such as whether an action is disabled.
Keep the v1 operation and receipt rules for writes regardless of the viewer.
This supersedes the [custom adapter recommendation](trial.md) for Causeway integration.

## Reproduce

Run this command from the repository root with JDK 21 and Maven.

```sh
mvn -B -f backend/pom.xml -Pviewer-trial clean verify
```

The [test client](../backend/viewer-trial/src/test/java/com/danhaywood/timesheetapp/ViewerTest.java) boots TimesheetApplication three times with the real WorkingDay, Activity, Project, ActivityTicket and Ticket entities.
Each run uses a fresh EclipseLink session, in-memory H2 database and random loopback port.
The profile adds the built-in viewer modules only to the trial test classpath.
The test sends HTTP Basic credentials for the demo operator and configures the GraphQL fallback identity as owner for these isolated runs.
This setup cannot establish production authentication or owner isolation.

Read the VIEW lines for viewer, step, status, request bytes and response bytes.
TOTAL reports request count and sent and received bytes by group.
Inspect backend/viewer-trial/target/ for the generated schemas, .request files and JSON responses.
Each request file starts with its path followed by the body.
The test omits credentials from traces.
Only uncompressed UTF-8 body bytes are counted.
Paths, headers, setup, schema printing and database assertions are excluded.

## What the caller did

Dan has TDA1 from 10:00 to 11:00 with WI#001 and TDA2 from 11:00 to 12:00 on 2026-12-20.
The caller starts without object IDs, loads activity UUIDs, project names, times, hours and ticket numbers, opens the ticket and requests the day with notes.
The fixture contains one day because the current listDays action returns all days.
A live mobile reader needs an owner-scoped, date-filtered action before deployment.

| Read sequence | HTTP calls | Request bytes | Response bytes |
| --- | ---: | ---: | ---: |
| Restful Objects | 12 | 0 | 61,789 |
| GraphQL Simple | 3 | 385 | 990 |
| GraphQL Rich | 3 | 528 | 1,318 |

| Step | Restful Objects received | Simple received | Rich received |
| --- | ---: | ---: | ---: |
| Cold day | 61,789 | 431 | 580 |
| Ticket details | Already loaded | 95 | 109 |
| Day with notes | Already loaded | 464 | 629 |
| One boundary action | 4,881 | 84 | 84 |

These are sample measurements from Causeway 4.0.0-M2.
Link lengths, generated identifiers and ports can change the totals.
The cold Restful Objects traversal uses the default application/json representations and reads structured properties rather than parsing display titles.
It follows the listDays result, objects collection, day, activities collection, two activities, two projects, two ticket collections, one link and one ticket.
It reuses the notes and ticket details already returned.
Caching project names, using a different representation or providing a dedicated projection could reduce this cost.
The measurements cover one traversal and do not predict mobile latency or database query counts.

Simple uses listDays and ordinary nested fields.
Rich adds invoke/results to the action and get around properties and collections.
Both add notes in the caller alone and use the returned ticket metadata ID for a direct lookup.
No handwritten controllers, resolvers, schemas or changes to domain actions were needed for these reads.
The extra client work for REST is link traversal and assembling records.
Rich needs additional response unwrapping and can expose affordances that the existing Android editor does not use.

## Schema and replay limitations

Generating SIMPLE_ONLY failed on this release with a missing rich__causeway_applib_DomainObjectList__gqlv_input type.
The trial selects the simple root in SIMPLE_AND_RICH and the rich root in RICH_AND_SIMPLE.
Both generated timesheet_Activity__adjustBoundary signatures reference Rich target and return types.
The GraphQL mutation requests the returned day metadata ID and version, which was null for version in this run.
The REST action returns a day representation.
These response shapes explain part of the difference in body size.

Each client sends the same boundary command twice, 33 body bytes per REST request and 118 per GraphQL request.
After the first move to 11:15 the test ignores the reply for retry purposes and makes an intervening domain edit to 11:30.
It replays the byte-identical request without a precondition.
**All three paths overwrote the later edit and returned the boundary to 11:15.**
The test reloads the day after every write and checks both sides, two total hours and the original ticket allocation.
The day revision advanced on every write, including replay.
This test demonstrates the behaviour of today's exposed action with these requests.
It does not test conditional HTTP requests or simulate a network outage.

Before enabling writes, expose a transactional sync action taking an operation UUID, expected day revision and affected identities.
Check the stored receipt before checking the revision and commit the receipt with the edit.
Return conflicts for incompatible stale changes and replay the original receipt without repeating the side effect.
Test that action through the generated viewer before considering a custom controller.
