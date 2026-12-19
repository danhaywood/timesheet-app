# Share timesheet operations with voice

[Roadmap](../README.md) · Outline proposal 10 of 18

## Why

A provider change should leave the timeline, local storage and editing rules intact.

## Proposed scope

Expose active projects, day state, gaps, creation, proposals, corrections, removal, confirmation, discard, undo and summaries through a small tool boundary. Use the same validated operations as touch. Return conflicts and ambiguity to the caller. Handle replayed requests and stale edits. Keep provider details outside the domain.

## Demonstration

Replay scripted calls against a test repository without a live model. Compare the result with equivalent touch edits. Retry a creation, submit a conflicting correction and verify that no duplicate or partial edit survives.
