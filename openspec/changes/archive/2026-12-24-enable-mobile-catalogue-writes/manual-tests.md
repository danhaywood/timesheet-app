# Manual testing for 24d.1c

## Setup

Use a clean checkout with Java 21, Maven, Docker and Python 3.
Run commands from the repository root.
Use a disposable installation of the [Ubuntu stack](../../../../backend/runbook-backend-deploy.md) with private Serve access, Wicket credentials and test data only.
The examples use the 24 December 2026 PostgreSQL fixture in database `timesheet` with Dan bound and client DSP.
Use the actual database selected in step 6 of the runbook after a restore.
For Android compatibility use `android/` on an API 37 emulator or the Tailscale-connected Pixel with disposable local data.
No upload UI is included.
Live Serve, Wicket action placement and physical device checks are *unverified*.

On the mini inspect the current values without exposing credentials.

```bash
DB=$(sudo python3 -c 'import json; print(json.load(open("/etc/timesheet-compose/release.json"))["DATABASE"])')
sudo docker exec -i -u postgres timesheet-db-1 psql -X "$DB" <<'SQL'
TABLE catalogue_identity;
SELECT name,uuid,catalogue_writes FROM timesheetowner;
SELECT code,uuid,version FROM client ORDER BY code;
SELECT ticket_number,uuid,version FROM ticket ORDER BY ticket_number;
SELECT kind,business_key,generation FROM catalogue_deletion ORDER BY ordinal_id;
SELECT operation_id,owner_id FROM catalogue_receipt;
SQL
```

On the Mac use a private temporary directory and the approved envelopes.
Run the following once per independent test that needs an unused ticket.
Keep the resulting payload unchanged for retries.

```bash
origin=$(backend/deploy/tailscale-origin.sh --mini)
tmp=$(mktemp -d)
post_catalogue() {
  curl -sS -w '\nHTTP %{http_code}\n' -H 'Content-Type: application/json' -H 'X-Timesheet-Mobile: 1' \
    --data-binary "@$1" "$origin/graphql" -o "$tmp/result.json"
  cat "$tmp/result.json"
}
post_catalogue contract/graphql/samples/catalogue.request.json
python3 - "$tmp" <<'PY'
import json, pathlib, sys, uuid
folder = pathlib.Path(sys.argv[1])
snapshot = json.loads((folder/'result.json').read_text())['data']['simple']['timesheet_WeeklyEditor']['myCatalogue']
assert snapshot['complete'] and snapshot['scope']=='ALL_CATALOGUE'
client = next(c for c in snapshot['clients'] if c['clientCode']=='DSP')
request = json.loads(pathlib.Path('contract/graphql/samples/catalogue-write.request.json').read_text())
cmd = json.loads(request['variables']['input'])
cmd.update({k:snapshot[k] for k in ('datasetId','restoreId','ownerId')})
cmd.update(operation=str(uuid.uuid4()), key='WI#TEST-'+uuid.uuid4().hex[:10].upper(),
           parent={k:client[k] for k in ('clientCode','generation','revision')})
print(cmd['key'],cmd['operation'])
request['variables']['input']=json.dumps(cmd)
(folder/'write.json').write_text(json.dumps(request))
PY
```

## MT-1 Private scope and permission

**Given** a fresh bound owner without write permission and the prepared request.
**When** run `post_catalogue "$tmp/write.json"`, grant catalogue writes to Dan in Wicket, repeat, revoke and repeat again.
**Then** expect 403, one ACCEPTED receipt, then 403 without receipt disclosure.
Without restarting, query the catalogue again and check that reads still succeed.
Grant access again and replay the unchanged file to recover the original receipt, then revoke access to leave the owner read-only.
The snapshot includes inactive projects and unused clients without activities.
A request carrying an Origin alongside the mobile marker fails.
Wicket still requires browser sign-in and the existing HTTPS check passes.

Result:

## MT-2 Replay after a web correction

**Given** an authorised Dan and a fresh prepared request.
**When** submit the file, edit the new ticket description in Wicket, restart the backend and submit the same file again.
**Then** both receipts match including the original revision and the correction survives.
Check one receipt by operation UUID and one ticket by number using the setup queries.
Modifying the ticket number under the same operation UUID must fail.

Result:

## MT-3 Conditional writes and complete deletions

**Given** Java 21 and disposable H2 test data including DSP, WI#001 linked to a booking and an offline project TDA3.
**When** run `mvn -B -f backend/pom.xml -Dtest=MobileAccessTest,AdministrationTest -Dsurefire.failIfNoSpecifiedTests=false test`.
**Then** check successful concurrent delivery, rejection of linked ticket and parent deletion, explicit clearing and preservation of conflicts.
Check that deleting TDA3 keeps its retired code reserved, prevents deletion of its client and leaves the next Wicket palette position nonnegative even at the maximum.
Verify the tests distinguish a new generation under the same number and roll back a change if its receipt cannot be inserted.

Result:

## MT-4 Recovery and continuity

**Given** Docker with idle ports 5432 and 8080 on an isolated test host.
**When** run `bash backend/deploy/tests/upgrade.sh`.
**Then** expect the original command to replay after restart, a different restore UUID on the recovered database and rejection of the earlier command after restore.
The dataset UUID and original receipt survive, the source remains unchanged and the new backup matches the recovered identity.

Result:

## MT-5 Upgrade existing data

**Given** a development machine with Docker and Maven.
**When** run `bash backend/deploy/tests/postgresql.sh`.
**Then** the populated pre-feature copy acquires fresh identifiers and no write grants.
The existing store keeps its identifiers, modified fixture rows, bookings and replayable receipts.
Concurrent startup creates one fixture.

Result:

## MT-6 Existing phones and shared decoding

**Given** a 24d.1a installation with offline work and an existing owner reference.
**When** refresh Server preview against the upgrade and run `web/gradlew -p shared jvmTest wasmJsNodeTest` on the development machine.
**Then** the existing MyWeek preview works and offline work remains local.
The shared tests require first-association confirmation, reject partial snapshots and mismatched acknowledgements and signal review on a changed restore or regressed revision.
No new Android upload action appears.

Result:

## Coverage

MT-1 covers restricted GraphQL access and explicit permission.
MT-1 to MT-3 cover the snapshot, conditional commands and durable receipts.
MT-4 to MT-6 cover continuity and the reviewed exchange.
All scenarios exercise the backend behaviour change, with MT-1, MT-5 and MT-6 also checking preserved behaviour.
