# Manual acceptance for containerise-backend-deployment

## Setup

Use the [Ubuntu runbook](../../../../backend/runbook-backend-deploy.md) from the root of a clean deployment clone on main.
Each scenario assumes an independent disposable installation or restorable VM snapshot.
Never use real bookings for failure injection or H2 disposal.
Use steps 1–5 to build and install, steps 6–9 for the network and login checks and step 10 for backup and recovery.
Run the SQL block in step 6 against the selected PostgreSQL database to find current owner UUIDs, recording rules, fixture history and periods.
Examples use the reference fixture in the disposable PostgreSQL 16 database `timesheet` on 24 December 2026.
For a saved week use step 8 to enter Dan’s Monday 14 December 2026 TDA1 activity from 09:00 to 10:00 with ticket 001 and notes `Mini rehearsal`.
Add Seb’s separate duration with notes `Seb only`.
Retain the original Save request body and response privately for replay.
The private origin is `https://dans-mac-mini-ubuntu.tail480ec.ts.net`.
For mobile acceptance open `android/` in Android Studio and use a Tailscale-connected Pixel or API 37 test device with disposable local data.

## MT-1 Build a self-contained release

**Given** a clean checkout on an Ubuntu test host with Docker and no Java or Maven on the host.
**When** run step 4 normally and repeat with `--skip-tests`.
**Then** both builds report the checkout revision, image ID and both migration histories.
Check the runtime with `sudo docker image inspect --format '{{.Config.User}}' "timesheet-backend:$(git rev-parse HEAD)"` and expect `10001:10001`.
Expect the weekly editor to load after step 5.

Result:

## MT-2 Run PostgreSQL privately and restart the service

**Given** a fresh installation without native H2, using step 5.
**When** inspect the two containers and step 6 queries, save the sample week and perform a controlled Ubuntu reboot.
**Then** without an interactive application start both services return with the same owner UUID, week and fixture marker.
Expect 13 projects and seven months each for DSP and ECP, none for Home and HAL.
Check that the backend cannot read the admin secret with `sudo docker exec timesheet-backend-1 test ! -e /run/secrets/admin`.
Expect anonymous GraphQL to return 401.

Result:

## MT-3 Verify private access and unchanged mobile isolation

**Given** the saved week, private route and Dan’s seeded login.
**When** run the four MacBook probes in step 6, sign into Wicket through Serve and run the step 9 requests including the false login header.
**Then** direct connections to ports 5432 and 8080 fail on both addresses.
Only Dan’s 3600 seconds appear on mobile even with the false header.
Clearing his binding yields 403 and restoring it yields 200.
The Pixel loses access when disconnected from Tailscale over cellular.

Result:

## MT-4 Switch directly from disposable H2

**Given** a rehearsal mini with an old owner UUID saved on Android, an existing Wicket password and private route.
Repeat separately for pre-Flyway and Flyway H2.
**When** cancel step 5 at the confirmation, check H2 is intact, then repeat and confirm disposal.
Reconnect the Android test device as described in step 9.
**Then** only the selected H2 file is discarded, the unit is disabled and the previous password still works at the same URL.
The new database has Dan, Seb and Andi with the rules in step 8 and no old bookings.
A cached mismatched UUID remains visible and local work is preserved.

Result:

## MT-5 Reject unsafe initialization and resume a failed first activation

**Given** a disposable staged first installation cancelled before H2 disposal.
**When** add a test table to the destination public schema and repeat step 5.
**Then** installation refuses the occupied schema before discarding H2.
On a separate empty installation interrupt readiness after seeding by stopping the new backend before the installer enables automatic restart.
Record Dan’s UUID, inspect the failure and run the step 5 resume command.
Expect the same identity and a single reference marker, with the old service still disabled.
A second resume after success must fail.

Result:

## MT-6 Activate a verified release and reject competing maintenance

**Given** a healthy installation with a saved week and a newer main revision.
**When** note the database container ID, run step 11, decline once and then repeat with approval.
Attempt a second backup during the first dump.
**Then** cancellation leaves the original backend serving the week.
The competing backup fails before changing state.
Activation prints a verified snapshot path, uses the approved release and leaves the database container ID unchanged.
The original week and owner remain available.

Result:

## MT-7 Recover a matching release after a failed switch

**Given** Docker with idle deployment ports on a dedicated development host.
**When** run `bash backend/deploy/tests/upgrade.sh` from the checkout root.
**Then** the disposable test rejects a corrupt bundle, stops a failed candidate, reloads the removed image and preserves both original and restored receipt values.
Check the final success message and removal of the disposable volume.
Run `bash backend/deploy/tests/postgresql.sh` for the migration failure, Wicket and replay checks.

Result:

## MT-8 Verify unchanged saved week and receipt behaviour

**Given** a saved week, recorded UUID and original request on a disposable installation.
**When** perform step 10 including restore into a new database, replay the same request and add another booking.
**Then** expect the same revision, ticket, duration, creation origin and owner after replay, no duplicate and a distinct ID on the next save.
The next backup identifies the new database and the previous database remains available.

Result:

## MT-9 Retire only obsolete native resources

**Given** a verified post-H2 installation with a known unrelated file in the old release directory and a backup outside it.
**When** preview step 12, decline the confirmation once, then approve the reviewed inventory and repeat the preview.
**Then** preview and cancellation leave all files unchanged.
Only known inactive resources disappear after approval.
Credentials, backup, unknown file, SDKMAN, checkout, Serve and Compose remain intact.
Check the same UUID, week and Wicket password again.
The repeat preview lists no further recognised files for removal.

Result:

## Coverage

MT-1 through MT-9 cover the Compose deployment switch.
MT-2 through MT-5 cover private production storage and first installation.
MT-5 through MT-8 cover migration refusal, activation and recovery.
MT-9 covers decommissioning.
MT-2, MT-3, MT-4 and MT-8 also check existing identity, access and editor behaviour.
