## 1. Configure the mobile grant

- [ ] 1.1 Resolve the configured active owner UUID and permitted clients into a read-only WeekGrants scope with no browser preference fallback.
- [ ] 1.2 Test disabled configuration, inactive or missing owner, invalid grants, unused authorised records and shared projects across owners.

## 2. Pair and manage sessions

- [ ] 2.1 Implement bounded in-memory pairing and session storage with secure random credentials, digest lookup and an injectable clock.
- [ ] 2.2 Test atomic redemption, replacement, expiry boundaries, logout isolation, operator revocation, binding changes and restart.
- [ ] 2.3 Provide protected browser controls to issue a pairing credential once and revoke all mobile access.
- [ ] 2.4 Implement the mobile session and logout endpoints with strict request validation, attempt limits, no-store responses and secret redaction.

## 3. Enforce read-only GraphQL access

- [ ] 3.1 Separate bearer and browser authentication in EditorAccess and propagate a distinct mobile identity into Causeway.
- [ ] 3.2 Enforce the approved TypedWeek document, exact variables and owner binding before execution and recheck grants at projection.
- [ ] 3.3 Exercise the generated request over HTTP with Dan, Seb, shared projects, excluded clients and an empty week.
- [ ] 3.4 Reject anonymous, expired, revoked, mixed and wrong-owner requests, altered operations, discovery, writes and receipt access without side effects.
- [ ] 3.5 Verify Wicket, GraphiQL, browser selection, Save, logout and same-origin protections with mobile access enabled and disabled.

## 4. Prepare the Android handoff

- [ ] 4.1 Publish executable contract examples for pairing, owner discovery through the session response, authenticated reads, logout and error handling without live secrets.
- [ ] 4.2 Document TLS deployment, grant configuration, redaction, operator revocation, restart behaviour and recovery after offline logout.
- [ ] 4.3 Run backend, contract, shared JVM and WasmJS, Web and Android consumer checks and confirm the existing generated week still decodes.
