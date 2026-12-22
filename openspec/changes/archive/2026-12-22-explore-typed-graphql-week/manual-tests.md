# Manual checks for the typed week trial

## Setup

Use the worktree root, JDK 21, Maven and an Android SDK with platform 37.
Set ANDROID_HOME to the SDK directory.
Use [the trial guide](../../../../contract/graphql-trial/README.md) for dependency versions, cache preparation and snapshot refresh.
The Android check compiles the isolated library in `contract/graphql-trial/consumer`.
No device or emulator is required.
Use the synthetic fixtures in `contract/src/test/resources` and disposable H2 data seeded by the tests.
The HTTP tests start a random loopback port and sign into Wicket themselves.

Run a named HTTP test by substituting its method in this command.

```sh
mvn -B -f backend/pom.xml -pl webapp-tests -am '-Dtest=TypedWeekTest#authorisedWeeks' -Dsurefire.failIfNoSpecifiedTests=false test
```

## MT-1 Viewer baseline and schema

**Given** the ordinary Maven build and viewer-trial profile, check reproducible schema and operation generation.

**When** you run `mvn -B -f backend/pom.xml -Pviewer-trial clean verify`, inspect the TOTAL lines and compare the exports.

```sh
diff -u contract/graphql-trial/src/main/graphql/schema.graphqls backend/webapp-tests/target/trial.graphqls
```

**Then** all viewers start, the REST, Simple and Rich reads take 12, 3 and 3 calls respectively, and the diff is empty.

Result:

## MT-2 Scoped read

**Given** Dan and Seb share TDA1 and TDA2 during the week of 2026-12-14, check the authorised typed read.

**When** you run `authorisedWeeks`, compare `contract/graphql-trial/samples/dan.response.json` with `contract/src/test/resources/dan.json`.

**Then** six dates have null IDs and zero revisions, Sunday has four activities and the day count check passes.
Dan's unused client remains present and Seb's activity ending in 0033 is absent.
Aliases appear as value rows and schemaVersion is absent.

Result:

## MT-3 Access and editor regression

**Given** the demo operator restricted to the Dan fixture, check denial and ordinary editor compatibility.

**When** you run `denyUnapprovedReads` and then the same command with `-Dtest=EditorTest`, inspect both test summaries.

**Then** anonymous calls fail with 401, wrong origin, missing header, bad variables and altered documents fail with 403 and GET fails.
Seb's request returns errors without his bookings.
The ordinary editor accepts Week and Save and denies the trial documents.

Result:

## MT-4 Generated models and fidelity

**Given** cached dependencies and the saved samples, check offline generation and cross-platform fidelity.

**When** you run the following with no server running, inspect the generated TypedWeekQuery and both targets' test reports under `contract/graphql-trial/build`.

```sh
web/gradlew -p contract/graphql-trial --offline clean generateWeekApolloSources jvmTest wasmJsNodeTest :consumer:compileDebugKotlin
```

**Then** both targets pass weeklyValues, exactLong, typedReceipt and rejectPartialData.
The precision revision equals 9007199254740993, Seb's start and allocation are null and Andi's duration is 1680 seconds.
The Android compile succeeds and the JVM requests match the snapshots.

Result:

## MT-5 Correction and replay

**Given** the demo Dan activity on 2026-12-14 with DEMO-101 allocated 2700 seconds, check the atomic correction and receipt evidence.

**When** you run `correctAndReplay`, inspect `contract/graphql-trial/samples/correct.response.json` and the assertions after the second submission of REPLACE.

**Then** the first correction retains the allocation and returns revision 3.
Duplicate links roll back, stale edits conflict and null notes preserve both links.
Replay returns the same receipt without undoing the later change.
Changed content under the same ID fails and explicit empty membership clears both links.

Result:

## MT-6 Decision record

**Given** the saved schema and named operations, check the decision record.

**When** you compare the trial guide with `simple__trial_Week` and `rich__trial_Correction__gqlv_input` in the schema, inspect the documented build order.

**Then** the guide recommends exporting the backend schema before generating shared reads and explains why the ID, logical type and reference fields still require a patch codec.

Result:

## Coverage

MT-1 covers the viewer configuration change and schema drift.
MT-2 and MT-3 cover the read and existing access behaviour.
MT-4 covers generation, both decoders and Android compilation.
MT-5 covers writes and unchanged transaction and replay rules.
MT-6 covers the handoff.
Live mobile authentication, actual mobile networking and a production database projection remain unverified and outside this trial.
