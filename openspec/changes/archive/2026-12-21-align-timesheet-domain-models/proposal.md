# Align timesheet domain models

[Activity 24c.1 on the roadmap](../../../planned-changes/README.md)

## Why

Android, Causeway, Compose Web and the sync examples disagree on time units, catalogue fields and which identities survive edits.
A common, testable week format will let both Kotlin clients read the same data without losing unscheduled time or ticket allocations.

## What Changes

- Add an executable v2 week schema and synthetic fixtures alongside the existing v1 day examples in [contract/](../../../../contract/).
- Map all four models to one vocabulary for owners, catalogue records, days, activities and ticket links.
- Specify exact local seconds, owner rules, access scope, revisions, absent days and optional fields.
- Exercise project corrections, link transfers, protected deletion and uppercase ticket identity before applications adopt the format.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `timesheet-sync-contract` gains a versioned weekly representation and executable checks for cross-application identity and edit semantics.

## Impact

The implementation changes contract documentation, fixtures and tests only.
The existing GraphQL editor, Room database, pending edits and v1 examples remain usable.
The shared Kotlin library starts in 24c.2 and application changes follow separately.
