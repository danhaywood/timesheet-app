## Why

Reconstructing yesterday starts with recognising when work happened and where the gaps were. A read-only sample day lets us compare how much of the day fits on a phone with how easily someone can distinguish a single quarter-hour before we add editing gestures.

## What Changes

- Replace the starter greeting with a dated, vertically scrollable working day on a quarter-hour grid.
- Show six named sample projects in a fixed right-hand palette. Match their colours and names to individual allocations, including a meeting and a short entry beside a blank coffee break.
- Compare Overview and Detail scales on the same day. Record which makes short entries legible and leaves room for later editing.
- Update the real-activity test and emulator guide to verify the timeline through Compose semantics and fresh screenshots.

## Capabilities

### New Capabilities

- `daily-timeline` covers the read-only sample day, allocation placement, project identification, gaps and scale comparison.

### Modified Capabilities

- `android-agent-workflow` replaces the greeting-specific screen checks with assertions and visual inspection of the sample timeline.

## Impact

Affects the Compose start screen, test fixtures, JVM and connected tests in `:app`, and `docs/android-agent-workflow.md`. Use the existing Kotlin, Compose and Material 3 stack. Editing, day navigation, totals, persistence, voice and synchronization remain separate roadmap changes.
