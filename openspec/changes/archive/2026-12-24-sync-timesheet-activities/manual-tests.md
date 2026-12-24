# Manual tests for 24d.2a

## Setup

Use the repository root, Java 21, Maven and Docker with the checkout’s Gradle wrappers.
For HTTP inspection on a disposable mini follow [the runbook](../../../../backend/runbook-backend-deploy.md) through section 9.
Use only test bookings, a bound active Dan and a verified private origin.
Keep activity writes disabled outside disposable integration tests until 24c.7e is complete and both editors have passed [MT-6 in 24d.2b](../../../planned-changes/sync-android-activities/manual-tests.md).
The Wicket placement and live Serve route are *unverified*.

## MT-1 Private scope and grants

**Given** an upgraded test store with Dan bound, DSP project TDA1, and activity writes disabled.
**When** issue the activity snapshot command from section 9 on the Mac and compare it with MyCatalogue.
Run the following on the development machine to exercise the guarded mutation and revoked retry on a separate test store.

```bash
mvn -B -f backend/pom.xml -Dtest=ActivitySyncTest -Dsurefire.failIfNoSpecifiedTests=false test
```

**Then** the private read reports Dan’s owner, dataset and restore identifiers and writable false.
The automated exchange returns 403 before grant, accepts an authorised change and denies a revoked retry.
No other owner’s notes appear, and changing the binding clears the grant.

Result:

## MT-2 Atomic day updates, snapshots and cursors

**Given** the ActivitySyncTest fixture with Dan’s TDA1 at 10:00 and TDA2 at 11:00 on 20 December 2026.
**When** run `mvn -B -f backend/pom.xml -Dtest=ActivitySyncTest -Dsurefire.failIfNoSpecifiedTests=false test` and inspect the [captured delta](../../../../contract/graphql/samples/activity-changes.response.json).
**Then** the phone booking at 10:15 retains ANDROID origin alongside the existing WEB entry.
The 10:45 boundary moves both sides in one revision and a stale attempt cannot overwrite them.
A missing TDA2 reference or a stale TDA2 revision leaves both intervals untouched.
The next pass uses the successor cursor even after an empty page.
Omitted membership survives, null fails and an empty list clears the last ticket.
The pinned second page still shows a booking removed after the bound and the following pass reports the deleted UUID on an empty day.
Receipt failure rolls back all changes, and a retry after a web correction returns the original result without overwriting that correction.

Result:

## MT-3 Upgrade, restart and restore

**Given** a disposable Docker test host with idle ports 5432 and 8080.
**When** run the following separately from the development checkout.

```bash
bash backend/deploy/tests/postgresql.sh
bash backend/deploy/tests/upgrade.sh
```

**Then** a populated database upgrades with its original day, disabled activity grants and usable history.
After restart the same command returns the same receipt.
The recovered copy has one booking and one activity receipt, rejects the pre-restore cursor and command and retains its changed restore UUID in the next backup.

Result:

## MT-4 Merge and transport

**Given** the checked-in activity HTTP fixtures and shared comparison examples.
**When** run the contract and shared tests.

```bash
mvn -B -f contract/pom.xml verify
web/gradlew -p shared jvmTest wasmJsNodeTest
```

**Then** request documents and variables match, and partial pages and mismatched receipts cannot advance state.
An offline duration and a web notes correction survive together.
Competing notes and both deletion races preserve the web decision.
A paired adjustment cannot leave one side applied and an incompatible project and ticket combination requires review.

Result:

## Verification on the development host

The isolated Compose rehearsal used the deployment runtime stage with the Maven-built executable JAR.
PostgreSQL exercised the upgrade, restart, rollback and recovery paths on disposable storage.
The activity suite additionally ran on both H2 and PostgreSQL after the paired dependency checks changed.
No permission or database on the live mini changed.

## Coverage

MT-1 covers restricted mobile GraphQL access and bound activity delivery.
MT-2 and MT-3 cover guarded replication, durable receipts and resumable history.
MT-4 covers atomic day edits and the activity comparison and exchange contract.
MT-1 through MT-4 exercise the backend behaviour change, including preserved weekly and catalogue behaviour in the broader integration suites.
