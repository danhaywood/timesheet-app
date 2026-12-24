## Context

The [proposal](proposal.md) replaces the operational parts of the [PostgreSQL design](../2026-12-24-migrate-backend-to-postgresql/design.md).
The mini still runs a disposable H2 service.
The existing [mobile access filter](../../../../backend/webapp/src/main/java/com/danhaywood/timesheetapp/EditorAccess.java) checks the actual peer before accepting Serve identity headers.
The [production configuration](../../../../backend/webapp/src/main/java/com/danhaywood/timesheetapp/ProductionDatabase.java) requires PostgreSQL on IPv4 loopback.

## Goals / Non-Goals

Provide one documented Compose installation and upgrade path for the trusted Ubuntu mini.
Keep the operator’s GitHub clone at `~/repos/github/danhaywood/timesheet-app`, existing HTTPS address, Wicket account and backup guarantees.
Keep local H2 development and the PostgreSQL fixture unchanged.
Exclude migration of live native PostgreSQL data, containerising Tailscale, registry publishing, scheduled backups and cloud replication.

## Decisions

### Build from the checkout

Use the repository root as the build context because the Maven editor profile invokes the web Gradle wrapper and uses shared code and contract examples.
Use a multi-stage Dockerfile with Java 21, Maven and the web build prerequisites in the builder, and a non-root Java 21 runtime containing the executable JAR.
Exclude local build output, Git metadata, credentials, database files and backups from the context.
Use build caches for dependencies and run verification by default.
Keep `--skip-tests` on build and upgrade, always validating the embedded editor and both migration histories against the actual release image.
Record the full Git revision as a label and tag, plus the immutable image ID for verification.
Building on the mini avoids a registry dependency and keeps the deployment clone as the source of releases.

### Preserve the existing trust boundary

| Service | Network | Access |
| --- | --- | --- |
| Tailscale Serve | Ubuntu host | Private HTTPS to `127.0.0.1:8080` |
| Backend | Linux host | Bind only `127.0.0.1:8080`, no published ports |
| PostgreSQL 16 | Dedicated Compose bridge | Publish only `127.0.0.1:5432:5432` |

[Host networking](https://docs.docker.com/engine/network/drivers/host/) preserves the loopback peer from Serve.
Bridging the backend would change the peer seen by the filter and require revisiting which callers can assert identity.
Keep the existing filter and origin checks, run no untrusted workloads on the host and grant neither service Docker socket access.
Require Docker Engine 28 or newer because [older releases can expose localhost publications to LAN peers](https://docs.docker.com/engine/network/port-publishing/).
Check the effective bindings and probe both ports from the LAN and tailnet even when local checks pass.

### Keep state independent of the checkout

Use a fixed Compose project name and an explicitly named external data volume mounted at the PostgreSQL 16 data directory.
Only first installation may create the volume.
Record its identity, database name and Serve origin in operator-owned settings outside Git.
Reject missing or unexpected storage on upgrade instead of silently initialising another catalogue.
Use the [official PostgreSQL image](https://github.com/docker-library/docs/blob/master/postgres/README.md) with an empty-volume bootstrap that creates the administrator-owned database and restricted application login.
Check the actual login, database, schema and privileges after [database health checks](https://docs.docker.com/compose/how-tos/startup-order/).
Treat incomplete initialisation as an operator error and preserve the volume for inspection.

Use [file-backed Compose secrets](https://docs.docker.com/compose/how-tos/use-secrets/) from protected host paths outside the clone.
Give the backend only the Wicket and application database passwords through Spring’s configuration tree.
Give PostgreSQL its separate administrator password and access to the application password for bootstrap.
Test file permissions under the actual container UIDs and keep all credentials separately recoverable.
Keep schema creation with Flyway and business data with the existing startup runner.

### Upgrade and recover as one release

Keep the existing [upgrade entry point](../../../../backend/deploy/upgrade.sh), repository checks, fast-forward pull and maintenance lock.
Build and verify the candidate while the previous service runs.
Check the running image, database and volume against saved settings before stopping the backend.
Keep PostgreSQL running and use its matching client tools to dump the selected database.
Save the dump, exact backend image archive, image ID, revision, Compose definition, PostgreSQL image identity and nonsecret settings together.
Verify the dump catalogue, checksums and release correspondence before activation.
This costs extra disk space but permits recovery even after local image pruning.

Start only the candidate backend against the existing database with automatic restart disabled during activation.
Require successful migration, fixture completion, the editor and the anonymous GraphQL denial before enabling normal [restart behaviour](https://docs.docker.com/engine/containers/start-containers-automatically/).
Verify normal recovery after host reboot separately from initial Compose startup.
If backup fails before activation, the unchanged release can resume.
After a possible migration, stop the failed candidate and leave writes closed across restarts.
Restore the saved image and configuration against a separately named empty database, retaining the failed database.
Check the owner identities, history, fixture marker, saved week, receipt replay and new ID allocation before reopening access.

### Retire the native installation separately

Stopping the old unit during cutover frees port 8080.
Keep removal of the remaining native installation separate from installation, upgrade and recovery.
The runbook first verifies the deployed image, database, Wicket login and private mobile access.
Run `sudo backend/deploy/decommission-native.sh` to preview the exact removal list and retained paths without printing secrets.
Require `--apply`, the maintenance lock and typed confirmation naming the mini before making changes.
Recheck the host, Compose release, database readiness, mounts and inactive, disabled or absent native unit immediately before removal.

- Remove the recognised native `/etc/systemd/system/timesheet.service` and reload systemd.
  Remove `/usr/local/sbin/timesheet-backup` only if it is the obsolete native helper.
- Remove known staged JARs, copied service JDKs and service symlinks under `/opt/timesheet/` without following links.
  Preserve the operator’s SDKMAN runtimes and deployment clone.
- Remove only recognised obsolete configuration under `/etc/timesheet/` and residual H2 sidecars under `/var/lib/timesheet/`.
  Leave credentials, active Compose inputs, Tailscale state, PostgreSQL storage and `/var/backups/timesheet/` intact.
  Treat a remaining database file as a reason to inspect the cutover.
- Remove the dedicated `timesheet` user and group only after ruling out other memberships, processes, retained file ownership and Compose UID or GID dependencies.
  Report ambiguous resources for inspection and remove directories only when empty.

After cleanup verify Compose and private access again.
A repeated run reports what remains and tolerates already removed items.

## Risks / Trade-offs

- Host networking shares the mini’s network namespace.
  Enforce loopback binding and treat unexpected direct access as a failed deployment.
- A changed project name or empty replacement volume can appear to be a successful first start.
  Require the recorded volume and completed marker for routine upgrades.
- Docker image builds and release archives consume space.
  Check available capacity before downtime and retain the last verified recovery bundle.

## Migration Plan

1. Install Docker Engine and the Compose plugin, check the existing Serve origin and ports, and build the release.
2. Provision PostgreSQL alone and verify an empty application schema.
   On a fresh installation generate the Wicket password and configure the private origin.
3. For either H2 release preserve the existing Wicket credential and origin, confirm the exact host and disposable file, stop and disable the old unit, then recheck the target before removing only that file.
   Abort on cancellation, unexpected paths, active overrides or a populated destination.
4. Start the containerised backend and verify the unchanged fixture, Wicket, mobile access and Pixel owner-reference checks.
   After disposal keep the old unit disabled even if startup fails.
5. Rehearse dump, upgrade failure and separate-database recovery with disposable bookings before entering real work.
6. After a verified H2 cutover, preview and confirm native cleanup using the runbook, then repeat the service and access checks.
   Skip this step on fresh installations.
