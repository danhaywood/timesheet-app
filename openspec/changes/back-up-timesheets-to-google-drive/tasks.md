## 1. Configuration and installation

- [ ] 1.1 Validate rclone availability, private configuration, encrypted names and contents, and the dedicated Drive destination without logging secrets.
- [ ] 1.2 Install, refresh and remove the root-owned export helper and hourly cron entry independently of local scheduling and the checkout.

## 2. Export and verification

- [ ] 2.1 Select the newest pending scheduled success first, stage only expected files privately and verify the marker and checksums while handling concurrent local rotation.
- [ ] 2.2 Copy under unique dated paths through crypt, check the full decrypted file set by download and publish the completion record last.
- [ ] 2.3 Serialize export and pruning separately from maintenance, bound retries and reconcile missing acknowledgements without overwriting conflicting or partial sets.
- [ ] 2.4 Record sanitised outcomes and provide independent status for failed, overdue and lost exports with explicit gap acknowledgement.
- [ ] 2.5 Implement retention preview and confirmation with a fresh verification check protecting the latest fourteen copies and unrecognised entries.

## 3. Recovery and operator guidance

- [ ] 3.1 Discover completed copies without local history and verify downloaded contents and release identity in a fresh private directory.
- [ ] 3.2 Provide a replacement-host procedure using fresh PostgreSQL storage, matching images and independent credentials with identity and mobile write safeguards.
- [ ] 3.3 Extend runbook step 10 with headless authorisation, key custody, quota estimates, setup, health checks, retry, pruning, removal and recovery.

## 4. Verification

- [ ] 4.1 Test repeat installation, minimal cron execution, unsafe configuration, exclusion of manual and incomplete bundles, staging races and local independence.
- [ ] 4.2 Exercise real rclone crypt against disposable local storage with simulated Drive failures, interrupted publication, duplicate attempts, corruption, stale status and retention guards.
- [ ] 4.3 Rehearse recovery with separately held settings on isolated PostgreSQL 16, comparing release, history, bookings, operation receipts and identity transitions.
- [ ] 4.4 Document a live Drive acceptance check using disposable fixtures and a dedicated test destination, including independent read-back and wrong-key rejection.
