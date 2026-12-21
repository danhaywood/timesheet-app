# Weekly preview

Open this directory as a standalone Gradle project in IntelliJ IDEA with JDK 21 as the Gradle JVM.
Run **Weekly preview** or run the following command here with JDK 21.

```sh
./gradlew wasmJsBrowserDevelopmentRun
```

Allow time for the first Gradle, Kotlin and JavaScript dependency downloads.
After webpack finishes, open [the preview](http://127.0.0.1:8123/) in a modern desktop browser with WebAssembly GC support.
The server binds to loopback and leaves port 8080 free for Causeway.
Stop it with Ctrl+C or IntelliJ's Stop action.

The read-only sample starts on the local Monday–Sunday week and spans 08:00 to 18:00.
It shows 26 hours across six projects with Sunday empty.
Use Previous and Next to compare weeks and Today to return.
Scroll the grid vertically on shorter screens or horizontally on narrow screens.
Reloading creates a fresh sample for the current week.
No sign-in, server data or Android SDK is needed.

## Verify

```sh
./gradlew jvmTest wasmJsBrowserDevelopmentWebpack
```

The JVM tests cover the common calendar and interval data.
Check the browser separately for alignment and navigation.
The day column and activity block use Android's sample palette and minute offsets.
The sample provider has no editing or networking dependencies.

## Connected week

Use the [backend instructions](../backend/README.md#connected-weekly-editor) for the signed-in editor.
The same Wasm bundle uses the sample calendar at the preview root and real data only under /timesheet/.
Build development and production separately because the Kotlin webpack tasks share a staging directory.

```sh
./gradlew jvmTest wasmJsBrowserDevelopmentWebpack
./gradlew wasmJsBrowserDistribution
```

The connected client sends only two fixed GraphQL documents with input variables.
An uncertain save retains its command in the open tab for Retry.
Keep that tab open until the outcome is known.
Use Refresh after edits from another session.
