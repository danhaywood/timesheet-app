## Context

[24c.6](../archive/2026-12-23-introduce-mobile-authentication/design.md) checks a service toggle, a JSON array of client codes and a Tailscale login.
A stale setting or missing client produces the same HTTP 403 as an unbound user.
[24c.7a](../archive/2026-12-23-connect-android-to-backend/design.md) now exercises the real request from the Pixel.
The [proposal](proposal.md) makes the active owner binding the operator’s single control for mobile reads on the private deployment.

## Goals / Non-Goals

Make all catalogue records available immediately, keep bookings isolated by owner and remove configuration drift between Wicket and the service environment.
Leave Android storage, sync, write permissions, account provisioning, database layout and network policy unchanged.

## Decisions

### Keep the private deployment boundary

Keep the loopback listener, trusted local host, private HTTPS origin and Serve identity requirements.
Require a valid configured `TIMESHEET_SERVE_ORIGIN` for mobile reads so deployments without a configured private proxy remain closed.
The installer already discovers this value.
The origin supports browser protections and deployment validation, while Serve supplies the trusted identity.
Keep rejecting mixed credentials, missing or duplicate identities, owner selectors and operations outside the approved document.
Automatically binding the first owner would give an unrecognised login access to bookings.

### Resolve one owner and the current catalogue

Remove the two mobile properties, code parser and enablement branch in `MobileAccess` and `EditorAccess`.
Resolve the unique active login at request time and recheck the same owner and login during projection.
Preserve the mobile principal and `WeeklyEditor.myWeek` restrictions.
Populate the existing non-administrator `WeekGrants.Scope` with one owner ID and the current client, project and ticket IDs using unfiltered ID queries.
This avoids an empty SQL membership list and preserves the existing explicit scope semantics for other callers.
An empty set continues to mean no records of that type.
Reusing the browser operator scope would also grant other owners and administrative actions.
Avoid a startup cache or a generated configuration list because either could miss newly created records.

### Make the verification steps reflect the binding

Keep the existing generated query, Monday variable and weekly response shape.
Refresh the captured mobile response and consumer expectations with the full catalogue, including records formerly excluded by the test allowlist.
Check other owners’ activity IDs and notes separately from shared project or ticket metadata.
Keep client totals preferences independent of access.
In Android, update the HTTP 403 guidance in `MobileRead.kt` while retaining the 401 sign-in advice and existing owner checks.

Use an unbound login for the fresh-install 403 in `check-https.sh` and the runbook.
On an already bound deployment verify a successful, scoped read without clearing a working binding for a smoke test.
Separate the deliberate revocation rehearsal from routine upgrades.
Leave the private origin in `access.env` and remove references to disabled mobile access from scripts and troubleshooting.

## Risks / Trade-offs

- A bound owner can read every client’s shared ticket details even if only another owner booked that client.
  Document this before rollout and test that private activities, notes and receipts remain inaccessible.
- The full catalogue increases response size.
  Check the expanded fixture against existing shared and Android validation without relaxing limits.
- A compromised process on the mini can still supply loopback headers.
  Preserve the dedicated-host assumption, port checks and private Serve restrictions.

## Migration Plan

1. Before switching, review all existing Tailscale bindings, including those on installations where mobile was disabled.
   Clear bindings that should not receive full catalogue access, or stop the rollout if narrower access is required.
2. Back up the existing release, database and settings using section 10 of the runbook.
   Preserve the original environment for rollback.
3. Deploy the new release with the private origin.
   Old toggle and list values have no effect, so remove both obsolete lines from existing installations and restored environments.
   Keep restored instances isolated until bindings have been reviewed.
4. Verify unbound denial on a rehearsal instance, then confirm an authorised Mac and Pixel read, automatic inclusion of a new client and immediate revocation.
   To suspend access clear the binding or remove the device from Tailscale.
5. To roll back, restore the previous JAR and its matching environment, restart and repeat the old scoped read checks.
   No database conversion is required.
