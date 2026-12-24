# Enable mobile catalogue writes and identify the dataset

## Why

[24d.1c](../../planned-changes/sync-android-edits/proposal.md#24d1c-catalogue-writes-and-dataset-identity) lets a phone safely submit offline catalogue changes even if a reply is lost or someone edits the same record in Wicket.
The mini can serve a replacement or restored database at the same address, so a successful connection alone cannot establish continuity.

## What Changes

- Add a complete, consistent catalogue query alongside the existing read-only `MyWeek`.
  Include dataset and owner identity, a restore identifier, explicit scope, revisions and confirmed deletions.
- Add one restricted GraphQL command for each submitted client, project or ticket change.
  Reject stale edits, protect dependencies and commit the result with a durable operation receipt.
- Keep current Tailscale bindings read-only by default.
  Let the operator grant catalogue writes explicitly in Wicket because these records are shared by all owners.
- Preserve dataset identity on restore and distinguish restored history from uninterrupted operation.
  Specify first binding and recovery for phones with an existing [24d.1a baseline](../archive/2026-12-24-bootstrap-android-catalogue/design.md).
- Supply executable contract examples and shared Kotlin request and response support.
  Leave Room changes, reconciliation and upload controls to 24d.1d and activity sync to 24d.2.

## Capabilities

### New Capabilities

- `mobile-catalogue-sync` covers consistent snapshots, guarded catalogue operations and durable results.

### Modified Capabilities

- `mobile-authentication` extends the mobile allowlist while separating read and write permission.
- `timesheet-sync-contract` defines continuity, recovery and acknowledgement rules for catalogue clients.

## Impact

Changes affect the Causeway GraphQL endpoint, Wicket owner administration, both Flyway histories, backup and restore, contract fixtures, shared Kotlin and deployment guidance.
Existing Android setup and week preview, browser saves and their receipts keep their current wire formats.
No Android uploads are enabled by this change.
