# Typed GraphQL week trial

**Adopt generated Kotlin read models once Causeway supplies the real projection.**
One GraphQL Simple request returned the complete synthetic week.
The same Apollo models decoded it on JVM and WasmJS and compiled in an Android library.

**Keep explicit command and patch types for writes.**
The generated mutation returned a typed receipt, but its input carried only an object reference or opaque memento.
Generating a Kotlin class for that input leaves the application responsible for every patch field.

## Reproduce

Run from the worktree root with JDK 21, Maven, Android SDK 37 and ANDROID_HOME set to the SDK directory.
The trial uses Causeway 4.0.0-M2, the Web Gradle 9.6.0 wrapper, Kotlin 2.3.21, Apollo Kotlin 4.3.3 and Android Gradle Plugin 9.5.3.
The first run downloads dependencies including the Node test tooling.

```sh
mvn -B -f backend/pom.xml -Pviewer-trial clean verify
mvn -B -f contract/pom.xml clean verify
web/gradlew -p contract/graphql-trial jvmTest wasmJsNodeTest :consumer:compileDebugKotlin
(cd android && ./gradlew :app:assembleDebug :app:testDebugUnitTest)
```

After warming the caches, stop any application server and regenerate from the [saved schema](src/main/graphql/schema.graphqls) and [named operations](src/main/graphql/Week.graphql).

```sh
web/gradlew -p contract/graphql-trial --offline clean generateWeekApolloSources jvmTest wasmJsNodeTest :consumer:compileDebugKotlin
```

Generated sources live under `contract/graphql-trial/build/generated/source/apollo/week/trial`.
The Android library consumes the JVM artefact and accesses nested activity and allocation properties.
The root build declares the Android plugin with `apply false` so Gradle loads compatible Kotlin and Android plugin classes together.
Declaring the version only in the consumer produced a missing BaseVariant error here.

### Refresh evidence after an intentional change

[TypedWeekTest](../../backend/webapp-tests/src/test/java/com/danhaywood/timesheetapp/TypedWeekTest.java) exports GraphQlSource before checking for drift.
An unexpected difference fails the test.
Review the diff before replacing the snapshot.
The following commands assume an intentional schema update and overwrite the corresponding trial files.

```sh
mvn -B -f backend/pom.xml -pl webapp-tests -am '-Dtest=TypedWeekTest#schema' -Dsurefire.failIfNoSpecifiedTests=false test
diff -u contract/graphql-trial/src/main/graphql/schema.graphqls backend/webapp-tests/target/trial.graphqls
cp backend/webapp-tests/target/trial.graphqls contract/graphql-trial/src/main/graphql/schema.graphqls
UPDATE_TRIAL_REQUESTS=true web/gradlew -p contract/graphql-trial jvmTest --tests trial.Requests --rerun-tasks
mvn -B -f backend/pom.xml -pl webapp-tests -am -Dtest=TypedWeekTest -Dsurefire.failIfNoSpecifiedTests=false -DupdateTrialResponses=true test
```

Review changes to [samples](samples/) and run the offline check again.
The saved schema includes Rich, administrative and raw viewer operations.
It documents the test context and grants no permission to execute those operations.

## Observations on 2026-12-22

The restored [comparison](../causeway-trial.md) took 12 REST requests and three each for Simple and Rich to read its original day and ticket details.
That test uses a separate loopback application and fallback identity.
The weekly test signs in through Wicket and uses the actual EditorAccess filter and GraphQL interceptor.
A Mockito spy substitutes the operation allowlist for that test alone.
The generated document, variables and response are checked independently for drift.

| Check | Observed result |
| --- | --- |
| Single-owner projection | Dan, Seb and Andi each matched their [weekly fixture](../week.md) in one POST, including catalogue, UUIDs, revisions and readiness. |
| Shape differences | The schema marker is excluded and ordered project aliases become rows with a single value field. |
| Isolation | Dan's scope rejected Seb despite shared project IDs, and a permitted read left the persisted day count unchanged. |
| Request checks | Missing login, bad origin, missing header, GET, malformed variables, added selections and direct actions were blocked. |
| Ordinary editor | The trial documents were denied and existing Week and Save tests passed. |
| JVM and WasmJS under Node | Both decoded the saved responses, including six absent dates, null starts and allocations, 32460 start seconds, 1680 duration seconds, and distinct 001 and WI#001 numbers. |
| Precision | An additional Dan response with owner revision 9007199254740993 survived on both targets using Apollo's built-in Long adapter. |
| Android | The separate consumer compiled and the existing app assembled and passed its unit tests. |

[TrialWeeks](../../backend/webapp-tests/src/test/java/com/danhaywood/timesheetapp/TrialWeeks.java) supplies the read values from server-side fixtures with test owner and client restrictions.
The precision value is injected only for the additional response.
This proves transport fidelity for the supplied data.
It leaves real database projection, mobile authentication, live networking and browser UI integration unverified.
The existing WeekView embeds clients in projects and lacks independent unused clients, full catalogue details and some record revisions.
The backend must source those fields and enforce catalogue and booking scope before projection.

Use explicit Causeway optionality for absent day IDs, descriptions, ticket prefixes, notes, starts and allocations.
The initial schema declared even nullable start seconds as `Int!`.
The generated Kotlin models allow nullable collections and elements.
Reject missing rows, wrong owners, missing dates and partial responses with GraphQL errors before accepting a week.
Preserve the original bytes for Apollo decoding to avoid an intermediate JavaScript number conversion.

## Correction experiment

The [generated mutation request](samples/correct.request.json) contains a placeholder for the server-generated bookmark identifier.
The input exposes only `id`, `logicalTypeName` and `ref`.
Raw JSON in the ID failed with `Illegal base64 character 7b`.
The test used BookmarkService to encode the existing DayEdits command and inserted the identifier into the Apollo request.
The Rich mutation returned a [typed receipt](samples/correct.response.json) decoded on JVM and WasmJS.
The service used the existing transaction and durable receipt implementation against demo H2 data.

- Replacing membership with DEMO-101 and DSP-TRIAL preserved the first link UUID and 2700 seconds and advanced the day once.
- Duplicate tickets rejected the whole patch including its notes change.
- Explicit null cleared notes while omitted membership preserved both links.
  An empty list detached both.
- A stale correction conflicted.
  Retrying the original operation after clearing notes returned the original receipt without changing the day.
  Reusing its UUID with different content failed.

The trial simulates losing the reply by ignoring it until replay.
The existing command implementation supplies these semantics inside an opaque input.
The trial does not demonstrate native generated patch fields, a mobile memento codec or a complete typed conflict payload.

## Handoff

1. [24c.2](../../openspec/planned-changes/align-causeway-timesheet-domain/proposal.md) exposes the database-backed weekly projection and exports its schema.
   Publish a reviewed schema snapshot from a backend integration test and fail on drift.
2. [24c.3](../../openspec/changes/archive/2026-12-22-introduce-shared-kotlin-dtos/proposal.md) generates shared operation models offline, maps aliases and validates required data and references.
   Keep explicit command, conflict and patch codecs that distinguish omission, null and empty lists.
3. Use the same read models for [Compose Web adoption](../../openspec/changes/archive/2026-12-22-adopt-shared-dtos-in-web/proposal.md) in 24c.4 and [Android alignment](../../openspec/changes/archive/2026-12-22-align-android-timesheet-domain/proposal.md) in 24c.5.
   Keep Room rows, identity mappings, pending commands and retry state internal to Android.
   Revisit generated writes when the backend can expose structured inputs and full conflict receipts.
