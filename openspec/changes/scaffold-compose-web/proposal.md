## Why

A desktop browser has space to compare seven days side by side.
A small working example will show how well Compose can reproduce the familiar project palette and timeline before the server contract is settled.

## What Changes

- Add an independent Kotlin/Wasm and Material 3 application under `web/`.
- Show an in-memory sample week with a project palette, aligned days and durations.
- Navigate by week and return to today.
- Include an IntelliJ launcher, tests and browser instructions.

## Capabilities

### New Capabilities

- `weekly-web-timeline` covers the standalone sample, week rendering and navigation.

### Modified Capabilities

None.

## Impact

Only the web build and its documentation are added.
Android, Causeway and the sync contract remain independent.
Editing, authentication, persistence and extraction of a shared module are deferred.
