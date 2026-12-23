# Introduce owner-scoped mobile authentication

[Activity 24c.6](../../planned-changes/README.md) · [Mobile sync plan](../../planned-changes/synchronise-timesheets/proposal.md) · Active on `backend`

## Why

The browser operator can administer every owner, while Android needs only Dan’s week and permitted reference data.
The phone needs a trusted owner UUID before it can construct the [shared weekly request](../archive/2026-12-22-introduce-shared-kotlin-dtos/proposal.md).

## What Changes

- Let the signed-in operator issue a single-use pairing secret and revoke mobile sessions.
- Exchange the secret for a time-limited read-only session and the server-bound owner UUID.
- Allow only the approved TypedWeek read for Dan and enforce the permitted catalogue during projection.
- Define sign-in, expiry, logout and revocation examples for Android and keep Wicket and Compose Web protections intact.

## Capabilities

### New Capabilities

- `mobile-authentication` covers pairing, server-side session management and restricted GraphQL access.

### Modified Capabilities

- `timesheet-sync-contract` adds the mobile session exchange and executable examples for the read-only stage.

## Impact

Change the Causeway backend, integration tests, deployment guidance and Android handoff in `contract/`.
Retain the existing GraphQL query and generated models.
Leave the Android UI and live preview to [24c.7](../../planned-changes/connect-android-read-only/proposal.md) and uploads to 24d.
