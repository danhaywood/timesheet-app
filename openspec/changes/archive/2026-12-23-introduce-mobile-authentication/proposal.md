# Introduce owner-scoped mobile authentication with Tailscale

[Activity 24c.6](../../../planned-changes/README.md) · [Mobile sync plan](../../../planned-changes/synchronise-timesheets/proposal.md) · Proposed on `backend`

## Why

Dan will host the backend on his own Mac mini running Ubuntu.
He needs private access from his Mac and Pixel while away from home.
Seb and Andi continue sending timesheets for import and need no accounts or network access.
Dan’s stable Tailscale email address identifies his timesheet without requiring an owner UUID in deployment settings or in the mobile request.

## What Changes

- Use Tailscale on the Ubuntu Mac mini, Dan’s Mac and his Pixel with private HTTPS through Tailscale Serve.
- Set Dan’s Tailscale email on his existing owner record in Wicket and leave Seb and Andi unassigned.
- Let Android request `myWeek(monday)` in one call and resolve the owner and permitted catalogue on the server.
- Select the permitted catalogue by immutable client codes from [24c.5a](../2026-12-23-simplify-timesheet-identity/design.md).
- Keep Wicket sign-in, browser owner selection, editing and request protections independent of mobile access.
- Delegate device sign-in, expiry and revocation to Tailscale without adding application pairing codes or tokens.

## Capabilities

### New Capabilities

- `mobile-authentication` covers the trusted proxy, identity binding and restricted weekly read.

### Modified Capabilities

- `timesheet-sync-contract` defines the authenticated weekly request and loss of private connectivity for Android.
- `shared-week-dtos` generates the mobile read and validates it against the same weekly model as the browser.

## Impact

Update the Causeway backend, integration tests, deployment guidance for the Ubuntu Mac mini and executable examples in `contract/`.
Add a generated MyWeek operation to the shared Kotlin library and retain the existing TypedWeek operation for browsers.
The deferred [24c.7 Android preview](../../../planned-changes/connect-android-read-only/proposal.md) will use the installed Tailscale app for sign-in and offer a local disconnect action.
This change supplies a deployment rehearsal and a tested contract without changing the Android UI or deploying to the Mac mini.
Mobile uploads remain in 24d.
