## Context

[24c.4](../archive/2026-12-22-adopt-shared-dtos-in-web/design.md) checks browser sessions and approved documents in EditorAccess.
TimesheetApplication supplies the operator identity and administrative WeekGrants.
[24c.5](../archive/2026-12-22-align-android-timesheet-domain/design.md) expects an independently supplied owner UUID and original response bytes.

## Goals / Non-Goals

Provide revocable access to Dan’s persisted week and approved catalogue on the existing single-server deployment.
Keep account registration, mobile writes, background refresh and Android implementation outside this stage.

## Decisions

### Bind access explicitly

Enable mobile access only with a configured persistent owner UUID for Dan and explicit permitted client UUIDs.
Document how the operator verifies these IDs against the target database before enabling pairing.
Reject missing, inactive or unresolved owners and invalid grants without falling back to the preferred browser owner.
Derive project and ticket grants from those clients, including historical projects and unused catalogue records.
Recheck scope on every read and invalidate sessions when the binding changes.
Never resolve Dan by display name or infer permission from shared projects.

### Pair through the existing browser session

Add issue and revoke-all controls under the protected editor origin with the existing signed-in, same-origin POST and custom header checks.
Display the secret once for transfer to the phone and keep it out of URLs, browser storage and logs.
Avoid sending the Wicket administrator password to Android.
An external identity provider would require deployment infrastructure beyond the current single-operator setup.

Use separate opaque 256-bit random values for pairing and access, with server-side digest lookup and an injectable clock.
Follow [OWASP session guidance](https://cheatsheetseries.owasp.org/cheatsheets/Session_Management_Cheat_Sheet.html) for generation, expiry and invalidation.
Propose a five-minute pairing window and a fixed eight-hour access lifetime with no refresh token.
A new pairing secret supersedes any unused one.
Consume it atomically and bound attempts, active sessions and expired entries.
Keep state in memory on this single instance so restart invalidates all outstanding credentials.
Logout invalidates one session and operator revocation invalidates every session and outstanding pairing secret.

### Define the Android exchange

Send JSON containing only `pairingCode` to `POST /mobile/session`.
Return HTTP 200 with `accessToken`, `owner` as a canonical UUID and `expiresAt` as a UTC instant.
Send the token only in the Authorization header using the [Bearer convention](https://www.rfc-editor.org/rfc/rfc6750#section-2.1) over HTTPS.
Require a trusted TLS termination boundary, no-store responses and redacted request and response logs.
Use `POST /mobile/logout` with that header and return 204 on success.
Return 401 for missing or invalid credentials and 403 for authenticated requests outside scope without disclosing protected values.
Android discards local credentials on logout even if offline and reports when server invalidation could not be confirmed.
After expiry or revocation pair again without touching pending edits.

### Keep the approved read narrow

Use the existing `POST /graphql` endpoint and `WeekRequest.body()`.
Classify requests before resolving the Causeway identity.
Reject mixed browser sessions and bearer credentials and never fall back to a browser login after bearer failure.
Keep the browser checks unchanged for requests without mobile credentials.
Allow a mobile principal only the complete approved TypedWeek document and exact owner and Monday variables.
Reject Owners, Save, introspection and alternative actions before execution.
Pass a distinct read-only identity through the GraphQL context and enforce the binding again in WeekGrants and WeeklyEditor.
Keep administrative privileges out of mobile sessions even if the operation policy changes.
Reuse TypedWeek projection and return the original GraphQL envelope.

## Risks / Trade-offs

- Anyone holding a live bearer token can exercise its grant.
  Limit lifetime, redact secrets, support immediate revocation and test replay after revocation.
- Concurrent redemption could create duplicate sessions.
  Test competing requests and expiry at the exact clock boundary.
- Restart requires new pairing.
  Document this for 24c.7 and revisit persistent sessions before background sync.
- A client grant covers all its tickets.
  Verify the intended client list with the operator and test excluded clients alongside shared projects.

## Migration Plan

Ship with mobile access disabled until the deployment binding is configured.
Verify browser access before pairing and run the negative scope checks before connecting Android.
To roll back, disable mobile access and restart the instance to invalidate credentials.
