# Timesheet identity migration

## Purpose

Start the business key release with fresh fixture stores and retain edits and retry state on subsequent launches.

## Requirements

### Requirement: Isolate disposable test stores

The coordinated release SHALL start from fresh fixture databases and SHALL retain all new edits, references, membership, receipts and pending operations across ordinary restarts of persistent stores.

#### Scenario: First launch
- **WHEN** an installation has only the previous test schema
- **THEN** the new installation uses a fresh store without importing old links or pending edits

#### Scenario: Reopen
- **WHEN** an operator saves a tagged booking and reopens the same persistent store
- **THEN** the booking and its retry state survive without duplicate starters
