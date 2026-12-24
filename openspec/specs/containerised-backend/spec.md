# Containerised backend deployment

## Purpose

Define how to build, run and upgrade the private Timesheet service with Docker Compose and retire the previous native installation.

## Requirements

### Requirement: Build a self-contained release

The deployment SHALL build the Java 21 backend and web editor from one clean Git revision using Docker without requiring host Java, Maven, Gradle or PostgreSQL tooling.
The runtime SHALL run as a non-root user and exclude build credentials and deployment secrets.

#### Scenario: Build the deployment checkout

- **WHEN** the operator builds a clean deployment checkout on main
- **THEN** the build runs tests by default and produces an image identified by the full Git revision and immutable image ID
- **AND** the executable contains the editor and the verified H2 and PostgreSQL migration histories

#### Scenario: Skip tests or reuse an image

- **WHEN** build or upgrade uses `--skip-tests` or reuses a previously built image
- **THEN** release identity, editor assets and both migration histories are still verified
- **AND** an invalid candidate leaves the running release unchanged

### Requirement: Operate the private service with Compose

The Ubuntu deployment SHALL use Docker Compose for the application and PostgreSQL, retain Tailscale Serve on the host and preserve the existing loopback identity check.
Normal operation SHALL survive a host reboot without requiring a login.

#### Scenario: Start the private stack

- **WHEN** the stack starts with a healthy database and valid credentials
- **THEN** the backend listens only on 127.0.0.1 port 8080 and receives Serve requests from loopback
- **AND** the private origin supports Wicket login and authorised mobile reads while an unbound login is denied
- **AND** neither port 8080 nor 5432 is directly reachable on the LAN or tailnet

#### Scenario: Restart a healthy installation

- **WHEN** the host reboots after a successful deployment
- **THEN** the selected release returns to service against the recorded database after PostgreSQL is available
- **AND** existing owner identities, bindings, bookings and receipts survive

### Requirement: Activate a verified release

The upgrade helper SHALL preserve the clean main checkout and approved GitHub remote checks, pull fast-forward only and verify the candidate before interrupting service.
Activation SHALL use the maintenance lock and leave the database container in place.

#### Scenario: Upgrade the backend

- **WHEN** the operator approves the displayed release change and the verified backup succeeds
- **THEN** only the backend is replaced and the selected image matches the approved revision
- **AND** normal restart behaviour is enabled only after migration, fixture completion, editor readiness and an HTTP 401 for anonymous GraphQL

#### Scenario: Reject competing maintenance

- **WHEN** an upgrade, backup or restore already holds the maintenance lock
- **THEN** another maintenance command fails before stopping services or changing persistent state

### Requirement: Decommission the previous native installation

The operator SHALL be able to retire the native installation separately after verifying the Compose deployment.
The cleanup command SHALL default to a read-only preview and require explicit confirmation under the maintenance lock before removal.

#### Scenario: Block unsafe cleanup

- **WHEN** the host is unexpected, the native service is running or enabled, the Compose deployment cannot be verified, the lock is unavailable or the operator cancels
- **THEN** cleanup removes nothing and explains why it stopped

#### Scenario: Retire only obsolete resources

- **WHEN** the operator confirms cleanup after a successful cutover
- **THEN** the command removes only verified obsolete native unit files, helper, releases, service runtimes, links, H2 remnants and configuration
- **AND** it removes the dedicated service account and group only when unused
- **AND** credentials, Compose resources, Tailscale, backups, Git checkout, personal SDKMAN installations and unrelated files remain intact

#### Scenario: Repeat cleanup safely

- **WHEN** cleanup encounters already removed items, unexpected links or resources still in use
- **THEN** it tolerates missing items, preserves and reports uncertain resources and never follows links to delete their targets
- **AND** the running Compose services remain available
