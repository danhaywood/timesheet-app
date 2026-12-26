# Manual tests for 24d.2b

## Setup

Open android/ with JDK 25 and the API 37 emulator using the [Android workflow](../../../../docs/android-agent-workflow.md).
Use Java 21 and Maven with a disposable Spring backend and H2 or PostgreSQL.
Launch the debug application and use Connection to select the disposable Serve origin.
Use Android Studio Database Inspector on the debug process for Room checks.
Use a fresh database for each scenario and grant only the permissions specified for the test owner.
The automated rehearsal used main's WeekExamples data on 26 December 2026 and a test-only loopback transport.
Inspect the latest deliveries and logical saves with these Room queries.

```sql
SELECT sequence, operation, delivery FROM pending_edits ORDER BY sequence;
SELECT operation, parts, outcome FROM activity_attempt ORDER BY rowid DESC LIMIT 5;
SELECT scope, cursor FROM activity_feed;
SELECT date, id, origin, start, "end", description FROM allocations ORDER BY date, start;
SELECT record, field, local, web FROM catalogue_correction ORDER BY id DESC LIMIT 5;
```
For HTTP inspection on a disposable mini follow [the runbook](../../../../backend/runbook-backend-deploy.md) through section 9.
Use only test bookings, a bound active Dan and a verified private origin.
Keep activity writes disabled outside disposable integration tests until both editors have passed MT-6.
On 26 December 2026 the Pixel 6 Pro upgraded from Room 17 to 18 and synced a temporary DOMESTIC booking through Serve on the mini.
The repeat pass kept one booking at revision 1 and deletion left zero bookings at revision 2.
Both grants were off at the end and Local showed zero pending edits.
Other physical device scenarios remain *unverified*.
Automated checks used the API 37 emulator and disposable data.

## MT-1 Request an authorised catalogue from Local and inspect partial results

**Given** Dan has an associated installation and catalogue permission only.
Create a local TDA1 booking for 14 December 2026 at 09:00 and edit the description of TDA2.
**When** select Local → More options → Sync, repeat while busy and rotate the emulator.
**Then** one catalogue upload completes and the read-only activities section explains the remaining booking.
Local shows one pending save.
Refreshing Server leaves that count, the selected date and the local booking unchanged.
Disconnect and retry Sync to check the Connection route without losing local data.

Result:

## MT-2 Transactional activity downloads and recovery

**Given** a verified Dan installation with a cursor and two bookings on different dates changed on the web.
**When** interrupt a page before commit and compare the cursor and allocations with the saved state.
Retry, expire the cursor in the disposable service and repeat Sync.
**Then** an interrupted transaction changes neither booking nor the cursor.
The retry imports both changes once and a replacement snapshot retains pending work.
A missing booking without a deletion marker remains unresolved.
Use ActivityStorageTest.interruptedSnapshotAndDeletionRaces for deterministic interruption.

Result:

## MT-3 Reconcile by UUID and preserve paired edits

**Given** three synced TDA1 bookings from 10:00 to 13:00 on 20 December 2026, each one hour.
**When** move both internal boundaries 15 minutes later offline and press Sync.
**Then** the day has boundaries at 11:15 and 12:15 and two accepted commands against successive revisions.
Repeat on a fresh copy with a competing web edit shortening the third booking by 15 minutes before sync.
Both original boundaries survive and Local status retains the displaced intervals.

Result:

## MT-4 Merge independent fields and preserve membership intent

**Given** a synced TDA1 booking linked to WI#001 on 14 December 2026 at 10:00–11:00.
**When** extend its end to 11:15 locally, change its notes on the web and sync.
Then remove the last ticket and sync again.
**Then** the first sync retains both edits and the ticket.
The first command omits ticketNumbers in its patch and the second sends an empty array.
Check the envelope column of activity_attempt for the two requests.

Result:

## MT-5 Mixed delivery across upgrade

**Given** a disposable phone on 24d.1d.2 with one offline TDA1 save whose new ticket has already been accepted and whose booking remains pending.
**When** upgrade without resetting, refresh Server, then use Local **Sync** with only catalogue permission.
**Then** Server refresh leaves the queue untouched.
The single pending booking survives restart, the ticket stays associated with its original generation and independent catalogue work can complete.
A simulated acknowledgement cannot clear a real booking.
After authorised activity delivery the count falls to zero without creating a second ticket.

Result:

## MT-6 Overlap readiness and reporting

**Given** the 24c.7e WebOverlapTest fixture from main for Dan on Sunday 20 December 2026 with zero pending edits.
Use ANDROID DSP TDA1 Capture at 10:00–11:00 without a ticket (`00000000-0000-4000-8000-000000000001`) and WEB ECP DP-CP-UPGDT Correction at 10:30–11:30 (`00000000-0000-4000-8000-000000000002`).
Expect 120 booked minutes, 90 distinct minutes and 30 excess minutes.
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

## MT-8 Interrupted exchange and deletion races

**Given** a disposable WeekExamples installation for Dan with both write permissions and the original Design and Build bookings on 20 December 2026.
**When** create a ticket WI#993 and a linked Monday booking offline, then a second Tuesday booking.
Drop the first accepted activity reply, reopen the database and sync.
Delete Design on Android and change Build notes, then change Design notes on the web and delete Build.
Sync twice.
**Then** the ticket is created once and the replay uses the original operation.
Design has the web notes and Build remains deleted.
Two corrections survive and the last pass sends no mutations.

Result:

## MT-9 Restore and review

**Given** two agreed hour bookings for Dan on a disposable server.
**When** rotate its restore ID, change one booking on the restored copy and choose Sync.
Review the new history, confirm the association and sync again.
**Then** confirming sends no writes.
Only the identical booking can resume ordinary delivery.
The changed booking remains held and any prior uncertain requests stay protected.

Result:

## Coverage

MT-1 and MT-2 cover the Local request and safe partial results, including the change that extends Local Sync to activities.
MT-1 and MT-5 check existing Server isolation and independent catalogue delivery.
MT-2 and MT-9 cover transactional downloads and association continuity.
MT-3 and MT-4 cover UUID reconciliation, intervals and membership.
MT-5, MT-7 and MT-8 cover manual exchange and pending feedback including simulated delivery isolation and extension to activity parts.
MT-6 and MT-7 cover upload readiness and visible outcomes.
