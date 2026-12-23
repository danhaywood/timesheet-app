## 1. Simplify the private weekly read

- [ ] 1.1 Update backend HTTP tests for an origin-only deployment, a missing origin and upgrades with obsolete settings, including a false toggle and a restricted or malformed list.
- [ ] 1.2 Remove the toggle and client list from MobileAccess and EditorAccess while retaining the private origin requirement, loopback and identity checks, exact request validation and browser isolation.
- [ ] 1.3 Resolve a single active owner and the complete current catalogue into a non-administrator scope and recheck the owner before projection.
- [ ] 1.4 Test empty catalogues, newly added records, inactive projects, excluded totals, shared projects, owner reassignment, deactivation, immediate revocation and persistent restart.
- [ ] 1.5 Retain negative tests for mixed credentials, invalid identities, other owners’ bookings, writes and receipts, including unchanged browser permissions.

## 2. Keep the mobile contract and Android guidance aligned

- [ ] 2.1 Refresh the captured MyWeek response, executable contract assertions and documentation with all catalogue records and only Dan’s activities.
- [ ] 2.2 Verify empty and expanded responses with the shared JVM and WasmJS decoders and Android connection checks while preserving the generated request and existing owner safeguards.
- [ ] 2.3 Update Android HTTP 403 guidance and tests to cover active owner binding, distinct HTTP 401 advice and successful retry without local data changes.

## 3. Update deployment and recovery

- [ ] 3.1 Remove obsolete settings from installation and update the HTTPS check to explain the expected fresh unbound denial and the separate bound read.
- [ ] 3.2 Revise the runbook and troubleshooting for binding review before upgrade or restore, settings cleanup, revocation and rollback with the saved environment.
- [ ] 3.3 Exercise fresh installation and upgrade with disposable data, proving that new clients appear and revoked access takes effect without a restart.
- [ ] 3.4 Run backend and contract verification, shared JVM and WasmJS tests, Web and Android build checks and deployment script checks.
