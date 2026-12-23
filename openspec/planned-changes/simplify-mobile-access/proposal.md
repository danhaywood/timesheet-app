# Make all clients available to authenticated mobile reads by default

[Activity 24c.6a on the roadmap](../README.md#android-and-web-synchronisation) · [Mobile sync plan](../synchronise-timesheets/proposal.md) · Outline proposal

## Why

[Section 9 of the deployment runbook](../../../backend/runbook-backend-deploy.md#9-enable-the-private-weekly-read) currently requires editing the service environment, listing client codes and restarting the backend.
Dan should be able to read his week as soon as his Tailscale login is bound to his active owner record.

## Scope

- Remove the need for `TIMESHEET_MOBILE_ENABLED` and `TIMESHEET_MOBILE_CLIENTS` on new and existing installations.
  Document how upgrades retire the old settings, including the change in access for existing bindings.
- Include every client, its projects and its tickets in the next authenticated weekly read, including newly created clients and clients with no bookings that week.
  No configuration change or restart is required.
  An empty catalogue is valid.
- Preserve [Tailscale authentication](../../specs/mobile-authentication/spec.md), the active owner binding and the read-only `MyWeek` operation.
  Only the bound owner’s bookings are visible, even for shared projects.
  Clearing the login or deactivating the owner revokes access on the next request.
- Update the installer, HTTPS check, runbook, mobile contract examples and automated tests.
  Verify denial using an unbound login and document how to revoke access without a feature flag.

## Demonstration

Start the backend without either mobile setting and verify that an unbound Tailscale user is denied.
Bind Dan’s login and verify his week includes DSP and ECP but excludes Seb’s and Andi’s bookings.
Create another client, project and ticket in Wicket and confirm that all three appear on the next read without restarting.
Clear Dan’s binding and confirm that the next request returns HTTP 403.
