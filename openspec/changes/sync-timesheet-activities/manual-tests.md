# Manual tests for 24d.2

## Setup

Use the repository root, Java 21, Maven and Docker with the checkout’s Gradle wrappers.
For HTTP inspection on a disposable mini follow [the runbook](../../../backend/runbook-backend-deploy.md) through section 9.
Use only test bookings, a bound active Dan and a verified private origin.
Keep activity writes disabled outside disposable integration tests until 24c.7e is complete and both editors have passed MT-6.
The Wicket placement, live Serve route and Android scenarios are *unverified*.
MT-5 through MT-7 require the future Android integration with 24d.1d.5.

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
**When** run `mvn -B -f backend/pom.xml -Dtest=ActivitySyncTest -Dsurefire.failIfNoSpecifiedTests=false test` and inspect the [captured delta](../../../contract/graphql/samples/activity-changes.response.json).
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

## MT-5 Mixed delivery across upgrade

**Given** a disposable phone on 24d.1d.5 with one offline TDA1 save whose new ticket has already been accepted and whose booking remains pending.
**When** upgrade without resetting, inspect the preview, refresh Server, then use Local **Sync** with only catalogue permission.
**Then** preview and Server refresh leave the queue untouched.
The single pending booking survives restart, the ticket stays associated with its original generation and independent catalogue work can complete.
A simulated acknowledgement cannot clear a real booking.
After authorised activity delivery the count falls to zero without creating a second ticket.

Result:

## MT-6 Overlap readiness and reporting

**Given** a shared preloaded fixture containing two distinct activities at 10:00–11:00 and 10:30–11:30 on one date with no pending edits.
**When** inspect each in both editors and separately move the second to 11:00–12:00 in fresh copies.
**Then** both editors expose each UUID and origin, show a reporting warning independent of the zero count and allow correction without losing either activity.
The correction clears the overlap warning and leaves unrelated ticket issues visible.

Result:

## MT-7 Recovery and history

**Given** a disposable approved installation with a common baseline, activity permission and a TDA1 booking.
**When** edit notes differently on both sides, interrupt delivery, restart and use **Sync** twice.
**Then** the winning web text and displaced phone text remain inspectable with one history decision and unchanged revisions on the second pass.
A later restore requires explicit recovery while retaining frozen requests, drafts and offline edits.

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
MT-5 and MT-7 cover manual exchange and pending feedback including simulated delivery isolation.
MT-6 and MT-7 cover upload readiness and visible outcomes.
MT-1 through MT-4 exercise the backend behaviour change, including preserved weekly and catalogue behaviour in the broader integration suites.
