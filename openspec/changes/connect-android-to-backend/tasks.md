## 1. Build the private weekly read

- [ ] 1.1 Validate and normalise Serve origins and derive the local Monday with tests for invalid URLs, Sunday and Monday boundaries.
- [ ] 1.2 Add Android Internet permission and an injectable HTTPS transport with timeouts, cancellation, platform TLS checks and no redirects, cookies, caches or sensitive logging.
- [ ] 1.3 POST the shared MyWeekRequest body with the mobile marker, verify the outgoing request against the mobile example and test transport errors, 401, 403 and unexpected HTTP results.

## 2. Verify and remember the connection

- [ ] 2.1 Read distinct owner IDs from Room owners and references and app-private settings, rejecting disagreement before network access.
- [ ] 2.2 Decode the original bytes with the expected owner and Monday, check the Android increment and retain only the validated identity and connection result.
- [ ] 2.3 Test a valid fixture, empty week, malformed or partial result, GraphQL errors, changed owner, wrong Monday and incompatible increment.
- [ ] 2.4 Save the verified origin and ID together, handle storage failures and test restart, disconnect and reconnect with existing references.

## 3. Expose the connection check in Compose

- [ ] 3.1 Add Connection to About in working mode with Serve address guidance, Check connection, progress, last result, owner name, retry and Disconnect.
- [ ] 3.2 Preserve the check through rotation, prevent duplicate reads and invalidate late completions after disconnect, including pending settings writes.
- [ ] 3.3 Cover success, actionable failures, retry and offline editing with a fake transport in Compose tests and verify local records, history, totals and pending edits remain unchanged.

## 4. Verify the Android integration

- [ ] 4.1 Run the Android debug build, unit tests and targeted emulator suite following the Android agent workflow.
- [ ] 4.2 Document a Pixel rehearsal covering the authorised owner, unavailable Tailscale, denied access, retry and local disconnect with existing edits in manual-tests.md.
- [ ] 4.3 Exercise the live check when the private deployment is available and record any unverified scenarios separately from fixture results.
