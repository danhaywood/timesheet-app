## 1. Configure production PostgreSQL

- [x] 1.1 Add the PostgreSQL JDBC and Flyway modules, configure both production profiles for PostgreSQL and test missing credentials, wrong engine and unavailable service without H2 fallback.
- [x] 1.2 Separate engine migration locations, preserve the released H2 SQL and create the initial timestamped PostgreSQL schema with generator, keys, relationships, indexes and receipt storage.
- [x] 1.3 Extend packaged migration checks to validate both histories independently, including the first release with PostgreSQL, malformed timestamps, removals, edits and out-of-order additions.
- [x] 1.4 Provide a repeatable integration command against a disposable PostgreSQL instance matching the documented Ubuntu major version and keep fast H2 tests separate.

## 2. Seed and verify reference data

- [x] 2.1 Implement the reviewed reference data through domain services, separating production starters from demo transactions and keeping immutable project codes distinct from display names.
- [x] 2.2 Invoke the fixture after Flyway and JPA startup, gate business access until completion and commit its durable marker and records atomically.
- [x] 2.3 Verify Dan’s initial Tailscale binding, the two unbound owners, Wicket preferences, client rules, project codes, names and palette without creating demo credentials or transactions.
- [x] 2.4 Seed and test exactly 14 whole-month periods for DSP and ECP from December 2026 through June 2027, including February boundaries, English labels and no periods for HAL or Home.
- [x] 2.5 Test repeated starts, amended and deleted periods, retired records, revoked access, failed and concurrent initialization, unexpected unmarked data and restore without reseeding.

## 3. Prove persistence and safe upgrades

- [x] 3.1 Exercise the packaged production application on PostgreSQL through Wicket and GraphQL, including owner isolation, imports, long ticket lists, receipt bodies, unique constraints and concurrent edits.
- [x] 3.2 Rehearse a subsequent migration and restart with a populated week, checking bindings, codes, periods, durations, revisions, new IDs and replay of a previously accepted operation.
- [x] 3.3 Verify startup refusal for unmanaged schemas, incompatible histories and failing SQL on PostgreSQL while retaining H2 demo coverage.

## 4. Switch and recover the mini

- [x] 4.1 Update provisioning, installation and systemd configuration for a local application database, restricted role, separate credentials and database readiness checks.
- [x] 4.2 Replace the H2 reset and first-switch procedure with a guarded direct switch from both legacy and Flyway-managed rehearsal installations, checking destination emptiness and disposal boundaries.
- [x] 4.3 Update backup, activation and recovery helpers to use the configured PostgreSQL database, maintenance lock, verified dump and matching release bundle.
- [x] 4.4 Test invalid backup rejection, failed activation and restore into a separate empty database, including receipt replay, restored fixture marker and retained failed store.
- [x] 4.5 Update the backend guide and Ubuntu runbook and rehearse private access, Wicket and Pixel reconnection, including rejection of mismatched existing Android references.
- [x] 4.6 Run backend and editor verification, real PostgreSQL integration checks, packaged migration checks and isolated deployment tests.

Rehearsal scope for 4.5 was local.
The packaged Wicket and GraphQL checks, simulated HTTPS checks and Android connection tests cover reconnection and mismatched references.
The physical Pixel and private Serve checks in [MT-5](manual-tests.md#mt-5-private-access-and-unchanged-android-isolation) remain operator checks during deployment.
