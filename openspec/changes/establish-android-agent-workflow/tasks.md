## 1. Document the terminal baseline

- [x] 1.1 Add a guide under `docs/` and link it from `AGENTS.md`. Include JDK and SDK discovery, locating ADB and the emulator outside PATH, listing AVDs and checking boot readiness.
- [x] 1.2 Document target identification, handling multiple devices, the repository Gradle commands and installing and launching the debug APK on the selected emulator.

## 2. Verify the starter screen

- [x] 2.1 Add a Compose instrumentation test that launches MainActivity and asserts that the exact greeting “Hello Android!” is displayed.
- [x] 2.2 Run the debug build, JVM tests and connected tests on the Medium Phone API 37 emulator. Confirm the new test ran and document where the reports appear.
- [x] 2.3 Launch the debug app independently, check the foreground activity, capture a fresh PNG with ADB and inspect greeting legibility. Document the commands and observed result.

## 3. Exercise troubleshooting and optional tools

- [x] 3.1 Demonstrate a failing assertion with a temporary mismatched expectation. Inspect the report, semantics tree and focused Logcat output, restore the correct expectation and verify a passing rerun. Document the diagnostic steps.
- [x] 3.2 Evaluate Android Studio agent tools, the Android CLI plugin and Journeys against the greeting check. Record attempted steps, observed benefits and any unavailable or unverified features.
- [x] 3.3 Repeat the documented baseline from a fresh terminal without IDE assistance and correct any missing prerequisites or commands.
