# Save the day offline

[Roadmap](../README.md) · Outline proposal 6 of 17

## Why

The user must be able to close the app or lose connectivity without losing completed edits.

## Proposed scope

Persist projects and allocations with stable client-generated IDs. Use local data for display and save each completed edit atomically. Evaluate Room and Flow behind the operations already exercised by the timeline. Decide how local dates, midnight and travel affect interval storage. Defer network sync.

## Demonstration

In airplane mode, create and resize an entry, restart the app and verify its identity and times. Repeat after deleting it. Verify that a failed shared-boundary edit leaves both entries intact.
