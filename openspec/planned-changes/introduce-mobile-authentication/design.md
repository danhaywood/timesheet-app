## Context

[24c.4](../../changes/archive/2026-12-22-adopt-shared-dtos-in-web/design.md) authenticates the browser through Wicket and checks approved GraphQL documents in EditorAccess.
TimesheetApplication currently supplies an administrative Causeway identity.
[24c.5](../../changes/archive/2026-12-22-align-android-timesheet-domain/design.md) currently supplies an expected owner UUID to the shared decoder before mapping the original response bytes.

## Goals / Non-Goals

Let Dan reach the VPS from his own devices and read his week on the Pixel.
Keep the application off the public Internet and preserve browser administration of all owners.
Exclude public sign-up, application-managed credentials, subcontractor accounts, mobile writes and Android implementation.

## Decisions

### Make the VPS private

Run Tailscale on the VPS, Mac and Pixel.
Use [Tailscale Serve](https://tailscale.com/docs/features/tailscale-serve#identity-headers) for HTTPS on the private tailnet hostname with the application listening only on loopback.
Restrict tailnet grants to Dan and the required HTTPS service, checking for broader existing grants or shares.
Keep Funnel disabled and block direct external access to the application and database, including over the VPS tailnet address.
Keep TLS verification enabled on Android.

Serve strips incoming identity headers and supplies the user identity for requests from user-owned devices.
Use exactly one nonblank `Tailscale-User-Login` value from this trusted path.
Tagged source devices lack a user identity and cannot use mobile access.
A login identifies the user across their devices, so it cannot establish that a request came specifically from the Pixel.

Loopback binding assumes a dedicated VPS with trusted local processes.
Any local process able to reach the listener could supply the same header.
Do not enable this mode behind another ingress that forwards arbitrary headers or on a host with untrusted local workloads.
Forwarded host and address headers alone never establish identity.

### Map the principal to a read-only grant

Disable mobile access by default.
Add a nullable unique `tailscaleLogin` email address to TimesheetOwner and manage it through Wicket.
Set Dan’s value to the exact stable email reported by Serve and leave the other owners blank.
Match the trusted login to exactly one active record on every request.
Use the existing owner record directly without a separate mapping table, configured owner UUID or fallback to the browser preference.
Keep permitted client UUIDs in the deployment configuration.
Deny missing, unknown or ambiguous identities, inactive owners and unresolved client grants.
Recheck it when projecting a week and include authorised unused catalogue items and historical projects.
A shared project never grants access to another owner’s time.
Keep the login mapping separate from the editable Wicket login preference.
Tailscale authentication confers no browser administrator role.

### Keep the browser and mobile paths distinct

Send the named MyWeek operation to `POST /graphql` with `X-Timesheet-Mobile: 1` and only the local Monday.
The Simple action `myWeek(monday)` resolves the authenticated email internally and reuses the TypedWeek projection.
There is no owner discovery round trip or caller-supplied email or UUID.
The marker selects the restricted policy and supplies no authority.
Require JSON, reject browser Origin headers, browser session credentials and mixed browser and mobile markers on mobile requests, and disable cross-origin access to mobile operations.
Reject malformed mobile markers without falling back to browser access.
Use no-store responses and avoid creating an application session.

For the mobile branch, pass a distinct read-only principal into Causeway.
Require the complete approved MyWeek document and exactly one canonical Monday variable.
Reject the browser TypedWeek query, Owners, Save, receipts, introspection and other selections before execution.
Retain the server-side WeekGrants and WeeklyEditor checks even for approved documents.

Ordinary browser requests through Serve also carry the Tailscale identity.
Keep the Wicket session, exact same-origin POST and existing custom header checks on the browser branch.
Verify origin matching against the external HTTPS URL through Serve.
Keep browser logout independent of Tailscale.

### Preserve synchronisation identity

Use the email for access decisions and retain the persisted owner UUID inside the canonical week for existing server references.
Keep the login email out of the projected catalogue and weekly response.
Generate MyWeek alongside TypedWeek and share the complete selection, validation and Android mapping rules.
Keep the existing explicit UUID check for TypedWeek.
For the first mobile read, rely on the authenticated server to select the owner and validate the entire returned week before accepting its internal identity.
For later reads against existing server references, reject an unexpected owner change before publishing the preview or associating any local records.
Keep the live Android connection and UI in 24c.7.

### Recover from loss of access

Android signs in through the Tailscale app and configures the private HTTPS base URL.
It sends neither identity headers nor Wicket credentials.
Use HTTP 401 for missing identity and 403 for an unapproved identity or scope when requests reach the enabled application.
Network denial, device removal, key expiry or a disconnected VPN may prevent any HTTP response.
Treat those cases as unavailable connectivity and never retry through a public URL.
In 24c.7 disconnect clears the remote preview while preserving local work, server references and pending edits.
Disconnect does not revoke device membership.
Use Tailscale administration to remove a lost device and disable the application binding to stop all mobile reads.

## Risks / Trade-offs

- Tailscale on Android occupies the VPN slot.
  Include switching away from another VPN in connection troubleshooting.
- Login changes or reassignment can break the mapping or grant unintended access.
  Disable the binding before account changes and verify the replacement identity explicitly.
- The grant covers every ticket for the selected clients.
  Verify the client list against the deployment database before enabling access.

## Migration Plan

Migrate existing databases with a nullable unique login email column and leave existing UUIDs and Wicket logins unchanged.
Rehearse private HTTPS and browser access first, including a check from outside the tailnet.
Enable the mobile binding only after verifying the proxy boundary and testing denied reads.
Roll back by disabling mobile access while keeping the browser private.
