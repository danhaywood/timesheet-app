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
Mobile authentication comes later.
No capture contains session credentials.

| Persisted example | Request | Response | Checks |
| --- | --- | --- | --- |
| Dan | [Variables and query](samples/dan.request.json) | [Body](samples/dan.response.json) | Inactive project, unused client, ordered aliases, exact allocation and exclusive midnight |
| Seb | [Variables and query](samples/seb.request.json) | [Body](samples/seb.response.json) | Unscheduled time and unallocated link on a project shared with Dan |
| Andi | [Variables and query](samples/andi.request.json) | [Body](samples/andi.response.json) | 09:01 start and 1680 seconds |

## Client checks

For each sample, generate the operation and compare the emitted operation name, parsed GraphQL document and variable object with the request.
Ignore JSON key order and GraphQL whitespace and comments.
Preserve the order of selections and arguments, variable types and the exact variable keys.
The server compares complete documents after GraphQL Java compact printing and limits the document to 4096 characters.
Verify the request still passes the actual policy after changing Apollo settings.

Decode the original response bytes with the Long adapter before JavaScript can round a number.
Reject errors, missing collections, null elements and incomplete references.
Extract `data.simple.timesheet_WeeklyEditor.typedWeek` and map each project's ordered alias rows to their value strings before comparing with the [canonical week](../week.md).
Preserve nullable fields including null IDs for absent dates and independent revisions.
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
