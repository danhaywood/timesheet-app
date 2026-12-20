# Test live voice independently

## Why

Can someone talk through a day on a phone for 20 minutes, interrupt a reply and correct an entry without a reconnect losing or duplicating work?
Test that question with synthetic data before choosing a provider or coupling voice to persistent timesheets.

## What Changes

- Add an opt-in, screen-on Android experiment for a two-way spoken conversation, starting with Gemini Live through Firebase AI Logic.
- Give the experiment a disposable sample day, one project alias and a small tool for reading, creating and correcting entries.
- Make the microphone state, connection state and committed edits visible so the tester can check what actually happened.
- Interrupt playback, interrupt the connection after a tool commits and check the day after recovery.
- Compare response delay, tool outcomes, lost context, cost and data handling against explicit acceptance criteria.
- Recommend proceeding, trying an alternative or deferring live voice based on the recorded trial.

## Capabilities

### New Capabilities

- `live-voice-experiment` covers the isolated experiment, audio lifecycle, validated tool requests, reconnect behaviour and evaluation record.

### Modified Capabilities

None.

## Impact

Use the existing Android `:app` module with the live integration isolated from ordinary builds.
The [manual timeline](../../specs/daily-timeline/spec.md) stays offline and independent of voice setup.
No real timesheets, new backend service, Room, production tools or locked-screen support are needed.
The [roadmap](../README.md) keeps [offline storage](../../changes/archive/2026-12-20-persist-timesheet-locally/proposal.md) independent of the provider decision.

## Trial materials

- [Design and 20-minute script](design.md)
- [Requirements and scenarios](specs/live-voice-experiment/spec.md)
- [Implementation and evaluation checklist](tasks.md)
