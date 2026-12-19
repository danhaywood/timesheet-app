# Synchronize mobile and web edits

[Roadmap](../README.md) · Outline proposal 18 of 18

## Why

Offline edits need to reach the server reliably while the phone remains usable.

## Proposed scope

Implement incremental project and allocation synchronization, including deletions and safe retries. Evaluate WorkManager for background reconciliation. Surface conflicts for explicit resolution while keeping local editing available.

## Demonstration

Edit offline on the phone and independently on the web. Reconnect, interrupt and retry sync. Resolve an overlap, verify both views converge, then repeat sync and check that nothing changes.
