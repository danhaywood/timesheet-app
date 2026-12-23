# Simplify mobile access

[Activity 24c.6a](../../../planned-changes/README.md#android-and-web-synchronisation) · [Mobile sync plan](../../../planned-changes/synchronise-timesheets/proposal.md)

## Why

During the mini rehearsal, Dan’s correct Tailscale login still produced HTTP 403 because access also depended on service configuration.
Binding an active owner should be enough to read that owner’s week across every client on the private deployment.

## What Changes

- **BREAKING** Retire `TIMESHEET_MOBILE_ENABLED` and `TIMESHEET_MOBILE_CLIENTS` for both fresh installations and upgrades.
  Even a previous disable flag or restricted list will no longer limit a bound owner’s read.
- Include all clients, projects and tickets on the next read, including unused records and inactive projects.
  Allow a valid empty catalogue without configuration or restart.
- Keep private Tailscale Serve identity, active owner checks, read-only `MyWeek` and separate Wicket permissions.
  Clearing the binding or deactivating the owner revokes the next read.
- Update setup, upgrade and restore instructions, verification scripts, executable examples and Android denial guidance.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `mobile-authentication` grants the whole catalogue to one authenticated owner without a toggle or client list.
- `timesheet-sync-contract` demonstrates full catalogue reads, booking isolation and denial with the existing wire format.
- `android-backend-connection` directs users receiving HTTP 403 to check their active owner and Tailscale binding.

## Impact

The change affects the Causeway backend, deployment helpers, [runbook](../../../../backend/runbook-backend-deploy.md), contract fixtures and Android connection message.
Existing installations must review bindings before switching releases because previously hidden client and ticket details become readable.
No schema migration, GraphQL shape change, new credential, write access or Android preview is planned.
