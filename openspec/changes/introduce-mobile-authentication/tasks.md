## 1. Establish the private deployment boundary

- [ ] 1.1 Document private Serve HTTPS, loopback binding, trusted local processes, restrictive tailnet grants and checks for public or direct backend exposure.
- [ ] 1.2 Add disabled-by-default mobile configuration for the approved login, persistent owner UUID and permitted client UUIDs.
- [ ] 1.3 Resolve a single trusted Serve login into read-only WeekGrants and test missing, duplicate, unknown and changed identities, invalid configuration and inactive owners.

## 2. Provide owner discovery and weekly reads

- [ ] 2.1 Implement no-store GET /mobile/owner returning only the configured active owner UUID without creating a browser session.
- [ ] 2.2 Separate mobile and browser policies in EditorAccess and propagate the read-only principal through the Causeway GraphQL context.
- [ ] 2.3 Enforce the approved TypedWeek document, exact variables and bound owner before execution and recheck grants during projection.
- [ ] 2.4 Exercise the generated request over HTTP for Dan, an empty week, a project shared with Seb, unused authorised records and excluded clients.
- [ ] 2.5 Reject malformed or mixed requests, alternate owners, modified documents, discovery of other owners, writes and receipt access without side effects.
- [ ] 2.6 Verify Wicket, GraphiQL, browser selection, Save, logout and same-origin checks with Serve headers present and mobile access enabled or disabled.

## 3. Prepare the Android handoff

- [ ] 3.1 Publish executable contract examples for owner discovery, the mobile marker, original response bytes, HTTP denial and transport failure.
- [ ] 3.2 Document Tailscale sign-in, private URL configuration, VPN conflicts, local disconnect, device removal and recovery for 24c.7.
- [ ] 3.3 Provide a deployment rehearsal for allowed and denied devices, spoofed headers through Serve, device revocation, browser access and rollback.
- [ ] 3.4 Run backend, contract, shared JVM and WasmJS, Web and Android consumer checks and confirm the existing generated query remains compatible.
