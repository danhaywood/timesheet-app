# Shared timesheet client

Android and Web include this independent Kotlin Multiplatform build using Gradle composite substitution.
The library generates `TypedWeekQuery` from the [application schema and operation](../contract/graphql/README.md).
It uses Apollo Kotlin 4.3.3, Kotlin 2.3.21, JVM 11 bytecode, kotlinx.serialization JSON 1.8.1 and kotlinx.datetime 0.7.1.
Both consumers use Gradle 9.6.0 and Android uses AGP 9.5.3.
Each consuming build writes its own generated files and incremental caches under its own `build/timesheet-shared/`.

## Build and test

Run from the worktree root with JDK 21.
The shared and Web builds use the Web wrapper and require no Android SDK or running server.
Warm the dependency and Node caches once before using offline mode.

```sh
web/gradlew -p shared jvmTest wasmJsNodeTest
web/gradlew -p shared --offline clean generateWeekApolloSources jvmTest wasmJsNodeTest
(cd web && unset ANDROID_HOME ANDROID_SDK_ROOT && ./gradlew jvmTest wasmJsBrowserDevelopmentWebpack compileTestDevelopmentExecutableKotlinWasmJs)
(cd web && ./gradlew wasmJsBrowserDistribution)
(cd android && ./gradlew :app:assembleDebug :app:testDebugUnitTest)
```

Android needs SDK 37.
Keep the Web development and distribution tasks in separate invocations.
The common tests embed only the checked-in requests, responses and canonical fixtures as test sources.
Check the shared JVM jar and debug APK with `unzip -Z1` for sample JSON or SamplesKt and search the Web distribution for `dan.response.json`.
None should be present.

## Use and update

Create a `WeekRequest` with the canonical owner UUID and ISO Monday.
Send its `body()` through the application's authenticated transport and pass the original UTF-8 response bytes to `decode`.
A failed decode leaves the previous local state untouched because the library returns a complete validated week or throws.
Use `Project.aliasValues` for the ordered aliases.
The application owns authorisation, storage and delivery.

For the existing Save operation construct a `DayCommand` from the exact DayEdits base snapshot.
A generated week and a Save snapshot have different fields, including export status.
Omit unchanged patch fields, use `Field.Set(null)` for clearing notes and `Field.Set(emptyList())` for removing all tickets.
Deliver `DaySave.body` and persist `DaySave.input` for `DaySave.restore`.
Only `SaveResult.Accepted` acknowledges an operation.
Retain unconfirmed commands on transport or decoding errors and surface conflicts and invalid results separately.

Follow the [backend refresh procedure](../contract/graphql/README.md#verify-and-refresh) for intentional schema changes.
Review the schema, operation and all six samples together.
Run the shared tests again and check both consumers.
Keep the original trial captures separate and leave generated Apollo sources under the build directory.

## Catalogue handoff for 24d.1d

Use MyCatalogueRequest for a complete [catalogue snapshot](../contract/catalogue.md).
Compare CatalogueIdentity with the saved origin and owner and pass unresolved records or revision regressions to compareBaseline.
Require explicit confirmation before first association and review any change of restore history.
Keep pending work and the previous baseline on an incomplete read.
Create dependencies first and persist the frozen CatalogueWriteRequest body before dispatch.
Only a matching accepted receipt permits retiring that operation.
Keep the current baseline when a delayed receipt predates it.
This library performs no uploads or local data changes.
