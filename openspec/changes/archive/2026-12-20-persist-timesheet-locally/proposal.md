# Save and navigate days offline

## Why

The [timeline editor](../2026-12-20-streamline-timeline-editing/proposal.md) currently forgets every edit when the process ends.
Users need to record real work on their phone in airplane mode and trust that a completed correction will still be there after a restart.

## What Changes

- Open the current local date with the existing six projects and an empty grid until the user records work.
- Move one calendar day at a time with Previous and Next, jump to Today or tap the date to choose another day offline.
- Review and edit any selected day, including an empty one, without mixing entries across dates.
- Save each completed edit automatically on the device, including both entries in a shared boundary move.
- Show when a save is pending or fails and allow recovery without losing the previous committed day.
- Preserve project and allocation identities across restarts, including after a change of time zone.
- Keep one level of Undo during a session and persist the result of using it.
- Retain the labelled, disposable sample day through a separate debug launch for demonstrations and regression tests.

## Capabilities

### New Capabilities

- `local-timesheet-storage` defines offline initialisation, date and interval representation, stable identity, transactional writes and recovery.

### Modified Capabilities

- `daily-timeline` opens today by default, supports offline day navigation and distinguishes durable work from temporary sample edits.
- `android-agent-workflow` verifies offline day switching, a real restart and a repeatable sample launch.

## Impact

The proposed implementation uses Room and Kotlin Flow inside Android’s `:app` module.
It affects the project model, timeline state, editor callbacks, build configuration, backup rules, tests and [emulator guide](../../../../docs/android-agent-workflow.md).
The existing prototype has no saved allocations to migrate.
The [roadmap](../../../planned-changes/README.md) keeps project management, [daily and project totals](../../../planned-changes/navigate-and-summarise-days/proposal.md), voice and network synchronisation separate.

## Demonstration

In airplane mode, choose yesterday with Previous, create Alpha at 09:00, extend it to 10:00, add Beta until 11:00 and move their shared boundary to 10:15.
After saving, tap Today and verify that yesterday’s work is absent.
Use the date picker to return to yesterday and check both entries.
Restart, verify the app opens today and tap Previous to check both saved identities and intervals.
Delete Beta, tap Next, restart and revisit yesterday to verify that only Alpha remains.
Repeat the boundary edit in a controlled failure test and verify that both original entries survive.
