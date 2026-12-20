## Context

Android uses Java time and UUID types, a gesture owner for a single day and local Room data.
The browser experiment needs seven aligned columns without coupling the mobile build to a new target.

## Goals / Non-Goals

Prove the desktop layout, local calendar navigation and browser launch with a small sample.
Leave production identities, storage, editing, login, endpoints and shared library extraction for later changes.

## Decisions

Use a separate Gradle wrapper with Kotlin Multiplatform, Compose Material 3 and a Wasm browser executable.
Keep date arithmetic and sample intervals in common Kotlin with JVM tests, reading today's date at the browser boundary.
Reuse Android's sample names, colours and wall-clock minute convention in a stateless day column and activity block.
Use one vertical scroll area for the time axis and all seven days, and allow horizontal scrolling below desktop width.
Anchor the fixtures to the initial local week so other weeks can show a genuine empty state.
Derive durations from the intervals.

## Risks / Trade-offs

First launch downloads compiler and browser tooling and needs a browser supporting Wasm GC.
Exercise the actual browser bundle to catch missing fonts, asset paths and sizing problems that unit tests cannot detect.
The independent implementation temporarily duplicates a small palette until component sharing is justified.
