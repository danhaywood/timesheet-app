## Context

The single `:app` module already includes Compose UI test support. MainActivity renders “Hello Android!” while the example instrumented test checks only the package name. The SDK contains ADB and the emulator but the current shell does not resolve them by name. See the [proposal](proposal.md) and [workflow requirements](specs/android-agent-workflow/spec.md).

## Goals / Non-Goals

An agent starting at the repository root should be able to reproduce a passing run, inspect the actual screen and explain a failure. Keep the procedure useful across IDE and terminal agents. Leave timeline interaction tests, golden image comparisons and hosted device infrastructure to later work.

## Decisions

1. **Start with a runbook.** Link a durable guide under `docs/` from `AGENTS.md`. Include SDK discovery via local configuration or environment, JDK checks, AVD discovery, boot readiness and target identification. Explicit commands expose individual failure points. Consider a wrapper script if repeated use reveals friction.
2. **Separate instrumentation and visual inspection.** Run repository build and test commands with the intended emulator as the sole connected target for the baseline. Gradle connected tests can involve multiple devices. Check targets first and leave unrelated devices alone. Explicitly install and launch the debug APK for the screenshot after testing because the test runner may remove it or close the activity. Address ADB commands to the selected serial.
3. **Exercise the actual activity.** Use the existing Compose test APIs to assert exact displayed text and expose the semantics tree for diagnosis. Rendering Greeting in isolation would miss a broken activity. Inspect a fresh PNG independently for clipping or obscured content. Store screenshots and logs locally outside version control.
4. **Treat integrations as optional.** Record availability, steps attempted, observations and limitations for Android Studio agent tools, the Android CLI plugin and Journeys. Retain the terminal procedure for agents without those integrations.

## Risks / Trade-offs

- A stale image or launcher screen can look like a successful capture → verify the foreground activity and inspect the new image before reporting success.
- A failed launch can resemble a missing UI node → check test reports, inspect semantics when available and collect focused Logcat output around the launch.
- The greeting is temporary → replace its assertion and visual expectation when the timeline becomes the start screen.
- Local tool availability varies → distinguish tested paths from unavailable or unverified options.
