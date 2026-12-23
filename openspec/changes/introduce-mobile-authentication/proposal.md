# Introduce owner-scoped mobile authentication with Tailscale

[Activity 24c.6](../../planned-changes/README.md) · [Mobile sync plan](../../planned-changes/synchronise-timesheets/proposal.md) · Active on `backend`

## Why

Dan needs access from his Mac and Pixel away from home while keeping the VPS application private.
Seb and Andi continue sending timesheets for import and need no accounts or network access.
Android needs Dan’s trusted owner UUID to construct the [shared weekly request](../archive/2026-12-22-introduce-shared-kotlin-dtos/proposal.md).

## What Changes

- Use Tailscale on the VPS, Mac and Pixel with private HTTPS through Tailscale Serve.
- Map one explicitly approved Tailscale login to Dan’s active owner UUID and permitted clients on the server.
- Give Android a way to obtain that UUID and run only the existing TypedWeek query.
- Keep Wicket sign-in, browser owner selection, editing and request protections independent of mobile access.
- Delegate device sign-in, expiry and revocation to Tailscale without adding application pairing codes or tokens.

## Capabilities

### New Capabilities

- `mobile-authentication` covers the trusted proxy, identity binding and restricted weekly read.

### Modified Capabilities

- `timesheet-sync-contract` defines owner discovery, weekly requests and loss of private connectivity for Android.

## Impact

Update the Causeway backend, integration tests, VPS deployment guidance and executable examples in `contract/`.
Retain the existing GraphQL schema and generated models.
The [24c.7 Android preview](../../planned-changes/connect-android-read-only/proposal.md) will use the installed Tailscale app for sign-in and offer a local disconnect action.
Mobile uploads remain in 24d.
