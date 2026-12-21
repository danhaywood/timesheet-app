# Align Android catalogue rules with Causeway

[Activity 22a on the roadmap](../../../planned-changes/README.md) · [Mobile sync plan](../../../planned-changes/synchronise-timesheets/proposal.md)

## Why

Android can move an unused project between clients while [Causeway fixes its client at creation](../../../specs/timesheet-domain/spec.md).
A second problem arises when distinct local codes become identical after Causeway converts them to uppercase.

## What Changes

- **Breaking behaviour change** — choose a client when creating a project or completing a missing legacy assignment.
  Once saved, show the client as read-only even for unused or inactive projects.
- Explain how to create another project for a different client and retire the old project without losing time.
  Changing the project on an individual activity remains available.
- Check new and changed client names, project codes, aliases and ticket numbers against the backend’s naming, length and uniqueness rules in airplane mode.
  Store project codes and ticket numbers in uppercase and rename BA-CM (maint) to BA-CM (MNT) and BA-CM (admin) to BA_CM (ADM).
- Display uppercase project and ticket codes during typing and paste and show validation beside the affected control.
- Preserve existing UUIDs, client assignments, ticket links, history behaviour and totals.
  Disambiguate collisions with numeric suffixes without merging records.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `project-management` fixes client ownership after the first assignment and validates project codes and aliases.
- `client-management` validates client names and corrects removal guidance.
- `activity-tickets` checks client-scoped ticket numbers against Causeway’s uppercase representation.
- `local-timesheet-storage` enforces the rules transactionally and protects existing records.

## Impact

This is an offline Android change to the editors, shared validation, sample and Room stores and their tests.
Keep Dan’s quarter-hour timeline, optional tickets, shared ticket details and export policies unchanged.
The [pending edit counter](../../../planned-changes/track-pending-edits/proposal.md) follows in 22b.
Authentication, server identity mapping, data transfer and conflict handling follow in 22c–22e.
