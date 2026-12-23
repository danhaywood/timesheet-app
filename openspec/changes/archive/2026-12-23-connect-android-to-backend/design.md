## Context

The working app maps offline fixtures with an explicit owner through `previewWeek`.
The [mobile operation](../../../../shared/src/commonMain/kotlin/WeekRequest.kt) can establish the owner on the first read and validate that owner on subsequent reads.
The [deployment runbook](../../../../backend/runbook-backend-deploy.md) supplies the Serve origin and independent checks for the Pixel.

## Goals / Non-Goals

Prove that an explicit read can reach the intended service, validate a complete week and identify the owner while local editing remains available.
Leave Tailscale sign-in to the installed Tailscale app.
Exclude browser sessions, automatic polling, preview rendering, identity reconciliation, imports and uploads.

## Decisions

### Check the real operation

Open Connection from About on the working timeline and explain how to copy the private Serve address.
Accept a parsed HTTPS origin on the default port with a machine and tailnet under `.ts.net`, allowing a trailing slash.
This targets the documented deployment and prevents accidental use of a pasted browser path.
The hostname format alone cannot establish the server's identity, so show the exact destination before the user checks it.

Use the phone's local date at each tap and the previous or same Monday.
A health check alone cannot verify owner access or response compatibility.
Use an injectable transport off the main thread with platform TLS verification, bounded timeouts, no redirects, cookies, response cache or automatic fallback.
POST the shared request body as JSON with the mobile marker.
Keep raw bodies, private headers and server error text out of logs and UI.

### Bind only after validation

Read the distinct owner IDs from Room owners and server references and combine them with the previously verified ID in app-private connection settings.
Block conflicting IDs before sending a request.
Pass the sole ID, or null for a fresh installation, to `MyWeekRequest` and decode the original bytes once.
Check Android's 900-second increment before accepting the result.
Discard the week after extracting the owner name and ID.
This keeps the existing offline mapper and Room schema unchanged.

Atomically save the origin and owner ID on success.
Require Disconnect before replacing a verified origin to prevent silently carrying a result across servers.
Keep the display name and check result in memory, showing an unchecked state after process restart.
Disconnect forgets the connection settings and result while Room identities continue to constrain future checks.

### Keep checks independent of local editing

Use a lifecycle-aware state holder with a single in-flight check, a cancellable job and a generation counter.
Serialise publication and settings writes with disconnect so a late result cannot restore cleared state.
Rotation preserves the current check.
A failed recheck replaces the success indication and retains the verified binding for retry.
Report settings write failures explicitly and never claim success before durable storage completes.

## Risks / Trade-offs

- A real check transfers a complete week, including the permitted catalogue, so it runs only on demand and retains no payload.
- A previous success can outlive network access, so label it as the last check and provide a fresh check.
- Fixture tests cannot prove live Serve configuration, so record the separate Pixel rehearsal and any unavailable prerequisites.
