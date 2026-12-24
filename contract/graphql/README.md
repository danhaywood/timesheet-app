# Application week query

Use [TypedWeek.graphql](TypedWeek.graphql) and [schema.graphqls](schema.graphqls) for offline Apollo generation in 24c.3.
This schema comes from GraphQlSource in the application integration test.
The server accepts a fixed set of documents even though the snapshot includes other Causeway operations.
The [experimental build](../graphql-trial/README.md) has a different schema and a test-only operation policy.

## Read one week

The current Wicket operator signs in before issuing a same-origin POST to `/graphql` with `Content-Type: application/json` and `X-Timesheet: 1`.
Use operation name TypedWeek and supply exactly two variables, a canonical lowercase owner UUID and a local Monday in YYYY-MM-DD form.
The present operator administers all owners.
Restricted server grants are exercised with synthetic data in [PersistedWeekTest](../../backend/webapp-tests/src/test/java/com/danhaywood/timesheetapp/PersistedWeekTest.java).
See the separate [mobile operation](#private-mobile-read) for Tailscale access.
No capture contains session credentials.

| Persisted example | Request | Response | Checks |
| --- | --- | --- | --- |
| Dan | [Variables and query](samples/dan.request.json) | [Body](samples/dan.response.json) | Inactive project, unused client, ordered aliases, ticket membership and exclusive midnight |
| Seb | [Variables and query](samples/seb.request.json) | [Body](samples/seb.response.json) | Unscheduled time and ticket number on a project shared with Dan |
| Andi | [Variables and query](samples/andi.request.json) | [Body](samples/andi.response.json) | 09:01 start and 1680 seconds |

## Client checks

For each sample, generate the operation and compare the emitted operation name, parsed GraphQL document and variable object with the request.
Ignore JSON key order and GraphQL whitespace and comments.
Preserve the order of selections and arguments, variable types and the exact variable keys.
The server compares complete documents after GraphQL Java compact printing and limits the document to 4096 characters.
Verify the request still passes the actual policy after changing Apollo settings.

Decode the original response bytes with the Long adapter before JavaScript can round a number.
Reject errors, missing collections, null elements and incomplete references.
Extract `data.simple.timesheet_WeeklyEditor.typedWeek` and unwrap the value strings in project aliases and activity ticketNumbers before comparing with the [canonical week](../week.md).
Preserve independent revisions and the persisted flag even for empty days.
Run `query Owners { simple { timesheet_WeeklyEditor { ownerChoices } } }` with no variables for the separate browser selector.
The browser uses TypedWeek and the explicit Save command.
The string Week operation is disabled.
The JVM test compares Apollo output with `samples/*.apollo.json` and PersistedWeekTest posts each captured request through EditorAccess.
Review any change to these bodies alongside the approved operation before updating the captures.
The generated input types in this schema do not supply a structured patch codec.

## Verify and refresh

Run from the worktree root on JDK 21.
Maven starts the application on a random loopback port and uses a disposable H2 database.
The fixture builder creates persistent entities independently of the expected JSON.
The tests compare the canonical values, check restricted access and write candidates under `backend/webapp-tests/target/graphql/`.

```sh
mvn -B -f contract/pom.xml clean verify
mvn -B -f backend/pom.xml -Pviewer-trial clean verify
```

For an intentional change, regenerate candidates without comparing them to the checked-in snapshots.
The approved selection lives in [EditorAccess](../../backend/webapp/src/main/java/com/danhaywood/timesheetapp/EditorAccess.java).
The export still exercises that policy and checks each returned week against the independent examples.

```sh
mvn -B -f backend/pom.xml -pl webapp-tests -am -Dtest=PersistedWeekTest -Dsurefire.failIfNoSpecifiedTests=false -DexportWeek=true clean test
diff -u contract/graphql/TypedWeek.graphql backend/webapp-tests/target/graphql/TypedWeek.graphql
diff -u contract/graphql/schema.graphqls backend/webapp-tests/target/graphql/schema.graphqls
diff -ru contract/graphql/samples backend/webapp-tests/target/graphql/samples
```

After reviewing intentional differences, replace the inputs together and verify again without the export flag.
Review any associated [trial snapshot changes](../graphql-trial/README.md) separately.

```sh
cp backend/webapp-tests/target/graphql/TypedWeek.graphql backend/webapp-tests/target/graphql/schema.graphqls contract/graphql/
cp backend/webapp-tests/target/graphql/samples/*.json contract/graphql/samples/
mvn -B -f backend/pom.xml -Pviewer-trial clean verify
```

## Private mobile read

Use [MyWeek](MyWeek.graphql) with only the local Monday variable.
The [approved request](samples/mobile.request.json) and [generated Apollo body](samples/mobile.apollo.json) select the same fields.
POST the generated body to the private HTTPS origin at `/graphql` as JSON with `X-Timesheet-Mobile: 1`.
[Setup and curl rehearsal](../../backend/runbook-backend-deploy.md) cover Tailscale sign-in and revocation.
The marker selects a request policy and supplies no credentials.

[MobileAccessTest](../../backend/webapp-tests/src/test/java/com/danhaywood/timesheetapp/MobileAccessTest.java) exercises the [captured result](samples/mobile.response.json) and denials against the application.
Run `mvn -f backend/pom.xml -Dtest=MobileAccessTest -Dsurefire.failIfNoSpecifiedTests=false verify` from the root with JDK 21.

| Outcome | Client handling |
| --- | --- |
| HTTP 200 with a complete week | Validate the original bytes with `MyWeekRequest(monday, expectedOwner).decode(bytes)` and retain the owner ID for subsequent reads. |
| HTTP 200 with GraphQL errors or partial data | Reject the response and retain local work. |
| HTTP 401 | Check the Tailscale connection and user identity on the source device. |
| HTTP 403 | Check the private origin, active owner’s exact Tailscale login and approved request without browser credentials. |
| No HTTP response | Check connectivity or device expiry and never fall back to a public endpoint. |

Only the first read without an existing binding may omit expectedOwner.
The owner binding grants read access to every client, project and ticket, including inactive projects and clients excluded from totals.
The capture includes ECP and EXCLUDED, their tickets PF-001 and PRIVATE, and only Dan’s four activities, even where other owners use the same project.
An [empty catalogue](samples/mobile-empty.response.json) is valid and still returns seven dates.
EditorRestartTest verifies that example after normalising the generated owner ID.
The fixed response alias keeps the browser adapter compatible while the server authorises the two operations independently.

## Catalogue operations

The [catalogue protocol](../catalogue.md) adds MyCatalogue and ApplyCatalogueChange.
The HTTP examples use the same mobile headers and private endpoint as MyWeek.
The write fixture is bound to a disposable test dataset and cannot be reused on the mini.
MobileAccessTest normalises the newly allocated ticket generation when recording its receipt.
Use `-DexportCatalogue=true` with MobileAccessTest on the default H2 test database to refresh the fixtures after reviewing the expected changes.
Verify the production and trial schema snapshots separately and run the shared JVM and WasmJS checks before publishing changes.
