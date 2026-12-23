## Why

Dan needs to verify that his Pixel can reach the private backend and recognise his timesheet before comparing server data with work on the phone.
[24c.6](../archive/2026-12-23-introduce-mobile-authentication/proposal.md) now provides an owner-scoped read through Tailscale Serve.

## What Changes

- Add a Connection screen to the working Android app for the private HTTPS address, a manual connection check and local disconnect.
- Check the current local week using the shared MyWeek operation and show the validated owner and last check result.
- Explain how to recover from network failure, missing identity, denied access or an incompatible response while preserving offline editing.
- Keep week display in 24c.7b, catalogue and activity comparison in 24c.7c and uploads in 24d.

## Capabilities

### New Capabilities

- `android-backend-connection` covers private endpoint configuration, explicit owner-checked reads, status, retry and disconnect.

### Modified Capabilities

None.

## Impact

Activity 24c.7a changes the Android manifest, Compose navigation, local connection settings, HTTP transport and tests.
It consumes the existing [mobile contract](../../../contract/graphql/README.md#private-mobile-read) and shared Kotlin decoder without changing the backend, weekly mapper or timesheet schema.
Live acceptance needs a configured Serve origin, enabled mobile access and an authorised Pixel.
