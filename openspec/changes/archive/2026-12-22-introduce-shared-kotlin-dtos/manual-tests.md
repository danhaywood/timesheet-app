# Manual checks for 24c.3

## Setup

Start at the worktree root on JDK 21 with Maven and Android SDK 37 available.
Open `android/` in Android Studio and `web/` separately in IntelliJ.
These are library and local build checks with no device or server required.
API 37 is suitable for an optional Android launch, which remains unverified.
Use the [build commands](../../../../shared/README.md) to warm caches and the [application samples](../../../../contract/graphql/samples/) as captured inputs.

## MT-1 Generate the authorised operation offline

**Given** the schema, TypedWeek.graphql and three requests in contract/graphql/, stop any local Causeway process.

**When** running `web/gradlew -p shared --offline clean generateWeekApolloSources jvmTest wasmJsNodeTest`, inspect RequestsTest in shared/build/test-results/jvmTest.

**Then** all three requests agree with the approved documents and owner and Monday strings.
A modified selection, variable type, extra variable or oversized document fails the comparison.

Result:

## MT-2 Read complete and incomplete weeks

**Given** Dan, Seb and Andi responses for 14 December 2026, compare them with contract/src/test/resources/{dan,seb,andi}.json.

**When** running `web/gradlew -p shared jvmTest wasmJsNodeTest`, inspect WeekTest in both test result directories.

**Then** both runtimes preserve ordered aliases, the 86400 end boundary, Seb’s null allocation, Andi’s 1680 seconds and the injected revision 9007199254740993.
Partial data, wrong dates or owner, incompatible links, overlap and invalid readiness are rejected.

Result:

## MT-3 Save and retry

**Given** the TDA1 snapshot in DaySaveTest with day revision 5 and a 3600-second link at version 4, run `web/gradlew -p shared jvmTest wasmJsNodeTest`.

**When** inspecting patchPresence, saveSnapshot, retryAfterRestart and the conflict and error cases, check the encoded inner command and restored body.

**Then** omitted tickets preserve membership, a null note clears it and an empty list requests detachment.
Only a matching accepted reply confirms the save.
The retry preserves the request body and the conflict keeps both versions.

Result:

## MT-4 Independent consumers

**Given** a checkout with warm caches, the Android SDK configured for Android and no running server, use the independent Android and Web commands in the setup guide.

**When** building both consumers and the Web distribution, check SharedWeekTest in each JVM suite and inspect the shared jar, APK and distribution as described in the guide.

**Then** Android reads the retired OLD aliases and first allocation from Dan’s response.
Web reads an empty week spanning December 2026 and January 2027 and the WasmJS test executable links.
The builds write separate caches under each root and the packages exclude test samples.
The existing application suites still pass.

Result:

## Coverage

MT-1 and MT-2 cover typed exchange and common validation.
MT-3 covers explicit write representations.
MT-4 covers independent application roots, consumer wiring and unchanged application tests.
Live browser adoption and Android synchronisation are outside this change.
