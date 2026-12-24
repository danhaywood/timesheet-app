## 1. Package the release

- [x] 1.1 Add a repository-root Docker build context and exclusions for secrets, local outputs, Git metadata, backups and data directories.
- [x] 1.2 Build the Maven editor profile with the web wrapper and shared inputs in a multi-stage Dockerfile and run the executable in a non-root Java 21 image.
- [x] 1.3 Adapt build.sh to label and tag the full Git revision, record the image ID and support default verification and --skip-tests.
- [x] 1.4 Verify editor assets and both packaged Flyway histories for new and reused images, rejecting mismatched revisions and changed released SQL.

## 2. Run the stack privately

- [x] 2.1 Define a stable Compose project, PostgreSQL 16 service, dedicated bridge, loopback-only port publication and explicitly managed external volume.
- [x] 2.2 Bootstrap the database and restricted application role on an empty volume and test credential isolation, incomplete setup and repeated starts.
- [x] 2.3 Configure file-backed secrets, the production profile, host networking and the existing Serve origin for the backend.
- [x] 2.4 Verify database readiness, application readiness after seeding and automatic restart of a healthy deployment after reboot on Linux.
- [x] 2.5 Test direct LAN and tailnet denial on both ports, private Wicket sign-in, mobile owner isolation and rejection of untrusted identity headers.

## 3. Install on the mini

- [x] 3.1 Adapt install-service.sh for fresh Compose provisioning, checking Docker and Compose versions, port conflicts, storage identity and credential permissions.
- [x] 3.2 Guard the switch from both legacy and Flyway H2 releases with the existing host, path, unit, confirmation and empty destination checks.
- [x] 3.3 Preserve the Wicket password and Serve route, disable the old unit and test cancellation, unrelated file preservation and failure after disposal.
- [x] 3.4 Rehearse the seeded catalogue, recording rules, 14 periods and Android reconnection with mismatched owner references.

## 4. Upgrade and recover

- [x] 4.1 Adapt backup.sh to lock maintenance, verify live settings, pause writes and capture a checked PostgreSQL dump with the exact image archive and deployment configuration.
- [x] 4.2 Adapt upgrade.sh to retain checkout checks, fast-forward pull, --skip-tests and approval, then activate only the backend after verifying the backup.
- [x] 4.3 Test competing maintenance, missing storage, corrupt bundles, image mismatch and failed startup with no automatic retry against a possibly migrated store.
- [x] 4.4 Adapt restore.sh to reload a pruned image and restore into a separate empty database while retaining the failed database.
- [x] 4.5 Verify restored identities, activity origins, durations, revisions, ticket membership, receipt replay, new IDs and subsequent backups of the selected database.

## 5. Decommission the native installation

- [x] 5.1 Add decommission-native.sh with read-only inventory, explicit apply mode, typed host confirmation, maintenance locking and service readiness checks.
- [x] 5.2 Remove only recognised obsolete files, reload systemd and check account and group dependencies before retiring them.
- [x] 5.3 Test cancellation, failed verification, active units, shared accounts, unexpected symlinks, protected files, partial cleanup and repeat execution in isolation.

## 6. Document and verify

- [x] 6.1 Replace native deployment instructions and obsolete service files with a single Ubuntu runbook covering fresh setup, H2 replacement, logs, upgrades and recovery.
- [x] 6.2 Document the separate cleanup preview and confirmation, retained resources and post-cleanup checks for Compose, Wicket and private mobile access.
- [x] 6.3 Run the existing backend, editor, migration and PostgreSQL checks alongside isolated Compose lifecycle tests and verify the unchanged local H2 workflow.

## Verification scope

The local Compose rehearsal exercised PostgreSQL 16, restart policies and a restart of both Linux containers, a backend-only upgrade, failed activation, image removal, separate-database recovery and a further backup.
The PostgreSQL suite exercised Wicket, mobile isolation and fixture data.
The Android build and unit tests passed.
On 24 December 2026 the operator reported that all tests passed, completing the [manual checks](manual-tests.md) for reboot, network access and Android reconnection (MT-2 to MT-4).
During the H2 switch, systemd reported exit status 143 after the Java process stopped.
After confirming the file was free and port 8080 unused, the operator cleared the failed unit state with `sudo systemctl reset-failed timesheet.service` and successfully retried the installer.
