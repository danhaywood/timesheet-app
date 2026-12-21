## Why

Android saves work offline but cannot yet distinguish edits awaiting acknowledgement from existing data.
Activity 24b prepares a durable history for the first connection.

## What Changes

- Record committed edits transactionally with stable identities and reversible coalescing.
- Show the global pending count separately from device save status.
- Exercise dispatch, conflicts and receipts locally without network access.

## Capabilities

### New Capabilities

- `pending-edits` covers Android operation tracking and feedback.

### Modified Capabilities

None.

## Impact

Android Room schema, working timeline and tests change.
Mobile connection, server revisions, identity mapping and invoicing remain outside this step.
