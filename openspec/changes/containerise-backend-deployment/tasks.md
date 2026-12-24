## 1. Package the release

- [ ] 1.1 Add a repository-root Docker build context and exclusions for secrets, local outputs, Git metadata, backups and data directories.
- [ ] 1.2 Build the Maven editor profile with the web wrapper and shared inputs in a multi-stage Dockerfile and run the executable in a non-root Java 21 image.
- [ ] 1.3 Adapt build.sh to label and tag the full Git revision, record the image ID and support default verification and --skip-tests.
- [ ] 1.4 Verify editor assets and both packaged Flyway histories for new and reused images, rejecting mismatched revisions and changed released SQL.

## 2. Run the stack privately

- [ ] 2.1 Define a stable Compose project, PostgreSQL 16 service, dedicated bridge, loopback-only port publication and explicitly managed external volume.
- [ ] 2.2 Bootstrap the database and restricted application role on an empty volume and test credential isolation, incomplete setup and repeated starts.
- [ ] 2.3 Configure file-backed secrets, the production profile, host networking and the existing Serve origin for the backend.
- [ ] 2.4 Verify database readiness, application readiness after seeding and automatic restart of a healthy deployment after reboot on Linux.
- [ ] 2.5 Test direct LAN and tailnet denial on both ports, private Wicket sign-in, mobile owner isolation and rejection of untrusted identity headers.

## 3. Install on the mini

- [ ] 3.1 Adapt install-service.sh for fresh Compose provisioning, checking Docker and Compose versions, port conflicts, storage identity and credential permissions.
- [ ] 3.2 Guard the switch from both legacy and Flyway H2 releases with the existing host, path, unit, confirmation and empty destination checks.
- [ ] 3.3 Preserve the Wicket password and Serve route, disable the old unit and test cancellation, unrelated file preservation and failure after disposal.
- [ ] 3.4 Rehearse the seeded catalogue, recording rules, 14 periods and Android reconnection with mismatched owner references.

## 4. Upgrade and recover

- [ ] 4.1 Adapt backup.sh to lock maintenance, verify live settings, pause writes and capture a checked PostgreSQL dump with the exact image archive and deployment configuration.
- [ ] 4.2 Adapt upgrade.sh to retain checkout checks, fast-forward pull, --skip-tests and approval, then activate only the backend after verifying the backup.
- [ ] 4.3 Test competing maintenance, missing storage, corrupt bundles, image mismatch and failed startup with no automatic retry against a possibly migrated store.
- [ ] 4.4 Adapt restore.sh to reload a pruned image and restore into a separate empty database while retaining the failed database.
- [ ] 4.5 Verify restored identities, activity origins, durations, revisions, ticket membership, receipt replay, new IDs and subsequent backups of the selected database.

## 5. Decommission the native installation

- [ ] 5.1 Add decommission-native.sh with read-only inventory, explicit apply mode, typed host confirmation, maintenance locking and service readiness checks.
- [ ] 5.2 Remove only recognised obsolete files, reload systemd and check account and group dependencies before retiring them.
- [ ] 5.3 Test cancellation, failed verification, active units, shared accounts, unexpected symlinks, protected files, partial cleanup and repeat execution in isolation.

## 6. Document and verify

- [ ] 6.1 Replace native deployment instructions and obsolete service files with a single Ubuntu runbook covering fresh setup, H2 replacement, logs, upgrades and recovery.
- [ ] 6.2 Document the separate cleanup preview and confirmation, retained resources and post-cleanup checks for Compose, Wicket and private mobile access.
- [ ] 6.3 Run the existing backend, editor, migration and PostgreSQL checks alongside isolated Compose lifecycle tests and verify the unchanged local H2 workflow.
