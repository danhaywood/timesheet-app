# Check the persisted typed week

## Setup

Run commands from the checkout root on JDK 21 with Maven.
Tests use disposable databases and synthetic examples.
The backend integration tests start their own loopback server and use the Wicket sign-in form.

## MT-1 Canonical exchange

**Given** the three checked-in weeks for 14 December 2026 under `contract/src/test/resources`, check the canonical contract and retained comparisons.

**When** you run `mvn -B -f contract/pom.xml clean verify`, inspect WeekTest, TrialTest and the generated HTTP traces.

**Then** the suite rejects version markers, duplicate dates and unresolved references.
Dan's last scheduled booking ends at second 86400 and his unscheduled booking retains 2700 seconds.
Ticket lookup normalises case while preserving bare 001 separately from WI#001.
The REST and GraphQL comparisons agree and the recovery tests pass.

Result:

## MT-2 Historical bookings and descriptions

**Given** EditorRestartTest creates a 900-second booking on 1 January 2027, assigns ticket 001 and retires the project, check the upgrade and rollback.

**When** you run `mvn -B -f backend/pom.xml -Dtest=EditorRestartTest,WorkingDayTest -Dsurefire.failIfNoSpecifiedTests=false test`, inspect the assertions around the upgrade script and database restarts.

**Then** the flagged activity retains its UUID, revisions and allocation, replay returns the same receipt and the total remains 0.25 hours.
The project description survives restart independently of Legacy and Historic aliases and can be cleared.
The backup restores the original flag and column layout.

Result:

## MT-3 Import regression

**Given** the repository's Seb and Andi spreadsheet examples, check repeat imports after removal of the archive flag.

**When** you run `mvn -B -f backend/pom.xml -Dtest=SebImportTest,AndiImportTest -Dsurefire.failIfNoSpecifiedTests=false test`, inspect both test summaries.

**Then** matching days remain recognised, repeated imports avoid duplicated work and conflicting existing bookings remain protected.

Result:

## MT-4 Read a persisted week and an empty week

**Given** the synthetic Dan, Seb and Andi bookings for the week of 14 December 2026 and no bookings for the following week, check typed weekly reads and catalogue identity.

**When** you run the HTTP tests below, compare the [application samples](../../../../contract/graphql/samples/) with the corresponding weeks in `contract/src/test/resources`.

```sh
mvn -B -f backend/pom.xml -pl webapp-tests -am -Dtest=PersistedWeekTest -Dsurefire.failIfNoSpecifiedTests=false test
```

**Then** the three responses match after extracting typedWeek and mapping alias rows to strings.
Dan has an unused client and retired OLD project with description Legacy work and aliases Old and Historic.
Seb's start and allocation are null and Andi starts at second 32460 and works for 1680 seconds.
All seven dates starting on 21 December have null IDs, zero revisions and no activities.
The persisted day count stays unchanged.

Result:

## MT-5 Check server grants and request validation

**Given** the restricted Dan grant and the shared TDA2 project, check scope and operation enforcement.

**When** you run the following tests, inspect restrictEvenWithinOneOwner, rejectOutsideScope and protectOperation.

```sh
mvn -B -f backend/pom.xml -pl webapp-tests -am -Dtest=PersistedWeekTest -Dsurefire.failIfNoSpecifiedTests=false test
```

**Then** the narrower project grant returns only TDA1 and two activities.
Seb's request and the legacy read fail under Dan's restricted scope.
A missing ticket grant prevents a partial booking response.
Missing login returns 401, a bad origin or missing header returns 403 and GET fails.
Invalid dates, extra variables and altered selections are rejected and a reformatted approved document works.

Result:

## MT-6 Keep browser editing and trials operational

**Given** the existing demo editor, the isolated viewer comparison and cached trial dependencies, check backwards compatibility.

**When** you run the following commands with ANDROID_HOME set to an SDK with platform 37, inspect EditorTest, TypedWeekTest, ViewerTest and the Gradle summaries.

```sh
mvn -B -f backend/pom.xml -Pviewer-trial clean verify
web/gradlew -p contract/graphql-trial --offline clean generateWeekApolloSources jvmTest wasmJsNodeTest :consumer:compileDebugKotlin
(cd android && ./gradlew :app:assembleDebug :app:testDebugUnitTest)
```

**Then** the operator can use Week and TypedWeek to read Dan's 45-minute booking on 14 December.
Save, stale edits and receipt replay still work.
Raw viewer comparisons remain isolated and both trial decoders and Android builds pass.

Result:

## MT-7 Reproduce the generation inputs

**Given** the [approved operation](../../../../contract/graphql/TypedWeek.graphql) and the checked-in application snapshots, check reproducibility without a client.

**When** you follow the [refresh guide](../../../../contract/graphql/README.md) through the three diff commands on an unchanged checkout, leave the checked-in files in place.

**Then** all three diffs are empty.
The schema includes typedWeek and excludes trial_Weeks and the retired archive field.
Each request includes the named query and exactly the owner and monday variables without cookies or credentials.

Result:

## Coverage

MT-1 covers the canonical weekly exchange, authorised scope, exact times and reference comparisons in 7e03968.
MT-2 and MT-3 cover the domain and import changes in 02fa129.
MT-4 and MT-5 cover scoped reads, catalogue completeness and operation restrictions.
MT-6 covers compatibility and MT-7 covers reviewed generation inputs.
MT-4 through MT-7 cover the persisted query and export in 32970d0.
Interactive Wicket presentation and upgrading a real deployment remain unverified.
