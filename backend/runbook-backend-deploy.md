# Run Timesheet on the Ubuntu Mac mini

You need SSH access and sudo on the mini.
Docker Compose runs the Java 21 backend with the web editor and a persistent PostgreSQL 16 database.
Tailscale Serve continues to run directly on Ubuntu.
Docker supplies Java, Maven, Gradle prerequisites and database clients.
Use your existing SSH account and sudo without joining the Docker group.

The mini builds the latest commit on GitHub’s `main` branch using your existing GitHub HTTPS or SSH credentials.
Make sure the intended release has been merged into `main` and pushed to GitHub before installing or upgrading.
Allow outbound Internet access for Ubuntu packages, build dependencies and Tailscale.
You will need a browser and permission to administer your Tailscale network (tailnet).
If starting from scratch, create your own tailnet during step 2.

| Where | What runs there |
| --- | --- |
| Mac | Repository checkout, SSH client, Tailscale and browser |
| Ubuntu Mac mini | Tailscale Serve on private HTTPS port 443 → Spring Boot on 127.0.0.1 port 8080 → local PostgreSQL 16 |
| Pixel | Tailscale and a browser for the rehearsal, and the Android app |

**Stop before installing if the mini runs untrusted local software.**
Any process able to call the loopback listener can supply an identity header.
Only use the mobile feature on a trusted machine with Serve as its sole ingress.
Initial setup grants `dan@haywood-associates.co.uk` mobile access automatically.
For an existing H2 mini, update the checkout in step 1, keep the existing private route and follow steps 4–10 and 12 including [Replace disposable H2](#replace-disposable-h2).
Restrict access to the operator and pause writes throughout the switch.

Commands marked **Mac** start at the worktree root.
Commands marked **Mini** run as your usual SSH user in Bash.
Keep both terminals open.
Run blocks in order and stop at the first unexpected result.
Examples target Ubuntu Server 24.04 LTS with Docker Engine 28 or newer.

## 1. Check the host and clone the repository

**Mac** — connect to the mini using your existing SSH login.

```sh
MINI=danhaywood@dans-mac-mini-ubuntu
ssh "$MINI"
```

**Mini** — verify sudo, OS, disk, memory and listeners.

```bash
sudo -v
cat /etc/os-release
uname -m
ps -p 1 -o comm=
df -h "$HOME" /var
free -h
sudo ss -ltnp '( sport = :443 or sport = :8080 )'
systemctl list-unit-files timesheet.service
sudo ls -ld /opt/timesheet /etc/timesheet /var/lib/timesheet
```

Missing Timesheet paths are expected on first installation.
For an existing H2 installation use [the first switch](#replace-disposable-h2).
For an existing Compose installation use [upgrades](#11-upgrade-or-roll-back).
Stop if the mini already holds native PostgreSQL data or real H2 bookings because this procedure does not migrate them.
Investigate existing listeners before proceeding.
Leave the current SSH route available and verify a second SSH login before changing any network policy.
No router port forwarding, inbound firewall opening or Tailscale SSH configuration is needed.

### Prerequisites on the mini

Use the [official Ubuntu packages](https://docs.docker.com/engine/install/ubuntu/).
If Docker is already installed, check its versions first and skip repository setup when appropriate.
Resolve any package conflicts using Docker’s instructions before continuing.
Keep existing SDKMAN installations for your own use.

```bash
sudo apt-get update
sudo apt-get install -y ca-certificates curl git python3 psmisc procps util-linux diffutils
sudo install -m 0755 -d /etc/apt/keyrings
sudo curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
sudo chmod a+r /etc/apt/keyrings/docker.asc
sudo tee /etc/apt/sources.list.d/docker.sources >/dev/null <<EOF
Types: deb
URIs: https://download.docker.com/linux/ubuntu
Suites: $(. /etc/os-release && echo "$VERSION_CODENAME")
Components: stable
Architectures: $(dpkg --print-architecture)
Signed-By: /etc/apt/keyrings/docker.asc
EOF
sudo apt-get update
sudo apt-get install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
sudo systemctl enable --now docker
sudo docker version
sudo docker compose version
sudo docker system df
sudo ss -ltnp 'sport = :5432'
```

Check the server version is at least 28, the Compose plugin at least 2.20 and port 5432 unused.
[Older engines can expose localhost publications to LAN peers](https://docs.docker.com/engine/network/port-publishing/).
Use the local rootful engine throughout.
Leave enough free space for build caches, the current and next images, a saved image archive, the database dump and a separate restored database.

### Clone main from GitHub once

Clone as your SSH user so Git uses your existing credentials.

If `~/repos/github/danhaywood/timesheet-app` is already your deployment clone, skip the clone command and run `git pull --ff-only` in the clean checkout before the first installation.
Keep this checkout dedicated to deployment.

```bash
mkdir -p "$HOME/repos/github/danhaywood"
git clone --branch main https://github.com/danhaywood/timesheet-app.git "$HOME/repos/github/danhaywood/timesheet-app"
```

For SSH, substitute `git@github.com:danhaywood/timesheet-app.git` or `ssh://git@github.com/danhaywood/timesheet-app.git` for the HTTPS URL.
All three forms work with or without the final `.git`.
Use your Git credential helper for HTTPS and keep credentials out of the URL.

Check the repository and release before continuing.

```bash
cd "$HOME/repos/github/danhaywood/timesheet-app"
git remote get-url origin
git status -sb
git log -1 --oneline
ls backend/deploy web/gradlew
```

Expect the HTTPS or SSH URL for `danhaywood/timesheet-app` on GitHub, a clean `main...origin/main` and the intended release commit.
The listing should include `backup.sh`, `compose.yaml` and `gradlew`.
If the release is missing, check what has been pushed to GitHub before continuing.

## 2. Join the private network

**Mac** — install [Tailscale for macOS](https://tailscale.com/docs/install/mac), sign in and open the [Machines page](https://login.tailscale.com/admin/machines).
Use the same personal account on the [Pixel](https://tailscale.com/docs/install/android) and accept Android’s VPN prompt.
Check that both devices appear in your tailnet.
Keep the Mac and Pixel user-owned because tagged source devices do not provide a user login to Serve.

**Mini** — skip installation and enrolment if this host already belongs to the correct tailnet.
Inspect the [official Linux installer](https://tailscale.com/docs/install/linux) before running it.

```bash
curl -fsSL https://tailscale.com/install.sh -o "$HOME/install-tailscale.sh"
less "$HOME/install-tailscale.sh"
```

```bash
sudo sh "$HOME/install-tailscale.sh"
sudo systemctl enable --now tailscaled
sudo tailscale up
```

Open the URL printed by `tailscale up` in the Mac browser and authorise the mini in the same tailnet.
Approve the machine in the admin console if required.

```bash
tailscale status
tailscale ip -4
sudo tailscale serve status
sudo tailscale funnel status
```

Do not replace existing Serve routes or expose the site through Funnel.
Choose a machine name you are comfortable publishing before enabling HTTPS.
[Tailscale HTTPS certificates](https://tailscale.com/docs/how-to/set-up-https-certificates) disclose the certified hostname in public certificate transparency logs.
On the [DNS page](https://login.tailscale.com/admin/dns), enable MagicDNS and HTTPS Certificates.

## 3. Restrict who can connect

All three devices use the same Tailscale login.
Use device addresses to distinguish the Pixel from the MacBook.

| Source | Destination | New connections allowed over Tailscale |
| --- | --- | --- |
| Pixel 6 Pro | Ubuntu mini | HTTPS on TCP 443 |
| MacBook Pro | Ubuntu mini | SSH on TCP 22 and HTTPS on TCP 443 |
| All other pairs | | None |

The mini can reply to requests but cannot initiate connections to the Pixel or MacBook over Tailscale.
These rules apply to the tailnet only.
They leave ordinary LAN access and the mini’s outbound Internet access unchanged.
The MacBook’s `/etc/hosts` maps `dans-mac-mini-ubuntu` to the mini’s LAN address `192.168.68.53`.
Use the mini’s Tailscale address `100.69.13.119` in the policy below.

**Mac browser** — check the addresses below against the [Machines page](https://login.tailscale.com/admin/machines) and confirm the mini is unshared.
Keep a working LAN SSH session open while you change the policy.
Open [Access controls](https://login.tailscale.com/admin/acls) and save a copy of the current policy.

Use the following sections in the policy editor.
Replace the default allow-all grant and remove any overlapping broad grants or legacy ACLs.
[Tailscale combines matching permissions](https://tailscale.com/docs/reference/syntax/grants), so adding these rules alongside an allow-all rule would leave every device connected.
Preserve unrelated settings and merge entries into existing sections without duplicating keys.
The [policy tests](https://tailscale.com/docs/reference/syntax/policy-file#tests) check representative allowed and denied connections whenever the policy changes.

```json
{
  "hosts": {
    "mini": "100.69.13.119",
    "macbook": "100.70.39.118",
    "pixel": "100.124.200.120"
  },
  "grants": [
    { "src": ["pixel"], "dst": ["mini"], "ip": ["tcp:443"] },
    { "src": ["macbook"], "dst": ["mini"], "ip": ["tcp:22", "tcp:443"] }
  ],
  "tests": [
    {
      "src": "pixel",
      "proto": "tcp",
      "accept": ["mini:443"],
      "deny": ["mini:22", "mini:8080", "macbook:22", "macbook:443"]
    },
    {
      "src": "macbook",
      "proto": "tcp",
      "accept": ["mini:22", "mini:443"],
      "deny": ["mini:8080", "pixel:443"]
    },
    {
      "src": "mini",
      "proto": "tcp",
      "deny": ["macbook:22", "macbook:443", "pixel:443"]
    }
  ]
}
```

Review the policy preview, resolve any failing tests and save.
If a device is replaced or re-enrolled, verify its address and update the corresponding alias.

**Mac, second terminal** — verify ordinary SSH over the mini’s Tailscale address before closing your LAN session.
Check the host key against the mini’s known fingerprint if prompted.

```sh
ssh danhaywood@100.69.13.119 hostname
```

Expect `dans-mac-mini-ubuntu`.
If the connection fails, use the open LAN session to check SSH and restore the saved policy if needed.
Step 7 checks MacBook HTTPS after enabling Serve and step 9 checks the Pixel over cellular.

## 4. Build and stage the release

**Mini** — build from a clean checkout as the SSH user.
The [build helper](deploy/build.sh) uses sudo for Docker.
The first build downloads Maven and Kotlin dependencies and can take several minutes.
The existing service continues to run during the build.

```bash
cd "$HOME/repos/github/danhaywood/timesheet-app"
git status -sb
git log -1 --oneline
backend/deploy/build.sh
sudo docker image inspect "timesheet-backend:$(git rev-parse HEAD)" --format '{{.Id}}'
```

Use `backend/deploy/build.sh --skip-tests` only for a previously tested revision.
The image must still contain the editor and valid migration histories for both engines.
Compare the printed revision and image ID with the staged release.
For routine deployments use [step 11](#11-upgrade-or-roll-back).

## 5. Install the service and set its password

Use one of the following installation paths.
The [installer](deploy/install-service.sh) discovers the commit and private origin, creates the root-only `/etc/timesheet-compose` directory and provisions the PostgreSQL container.
The external Docker volume `timesheet-postgres16` survives container replacement.
The installer checks its identity, the database login, schema privileges and destination emptiness.
Never delete, prune or recreate a volume to bypass a failed check.
Use the deployment helpers for changes so the selected release, database and restart policy stay consistent.

### Replace disposable H2

Use this option for either native H2 rehearsal release on `dans-mac-mini-ubuntu`.
Keep the route private, pause writes and verify the file contains disposable test data only.
This preserves the Wicket password and Serve origin but permanently discards all old owners, bindings, receipts and bookings.
There is no H2 conversion, backup or automatic rollback.

```bash
cd "$HOME/repos/github/danhaywood/timesheet-app"
hostname
sudo ls -lh /var/lib/timesheet/bookings.mv.db
sudo backend/deploy/install-service.sh --replace-h2
```

Check the requested host and file before typing the confirmation.
Cancellation leaves H2 intact and may leave a prepared empty Compose database.
The helper stops and disables the old unit and removes only the confirmed database file after rechecking the destination.
Keep the remaining native installation until [step 12](#12-decommission-the-native-installation).
Skip fresh installation and continue with credentials below.

### Fresh installation

Only on a host without an existing Timesheet installation, run the installer without arguments.

```bash
cd "$HOME/repos/github/danhaywood/timesheet-app"
sudo backend/deploy/install-service.sh
```

### Credentials and readiness

The application receives the Wicket and restricted database passwords through Spring’s configuration tree.
Only PostgreSQL receives the administrator password.
Save all three separately in a password manager from a private terminal.
Keep the secrets directory and its parent root-only because file-backed secrets must also be readable inside their assigned containers.
Protect your terminal scrollback.

```bash
for key in owner database admin; do
    echo "$key"
    sudo cat "/etc/timesheet-compose/secrets/$key"
    echo
done
```

Sign into Wicket as `owner`.
The installer enables normal automatic restart after the backend passes its readiness checks.
If the switch fails, leave access restricted, keep the old service disabled after disposal and inspect step 6 before taking further action.
Never initialise a new store over a partial installation.
If the first backend activation failed after provisioning, correct the cause and keep the same checkout, image and running database.
Run `sudo backend/deploy/install-service.sh --resume` only after inspecting the logs and confirming the backend port is free.
This retries the recorded release against an empty or successfully migrated and seeded database.
It refuses an incomplete migration or fixture, an active native service or a completed installation.
If you cancelled before H2 disposal, repeat the original switch command instead.

## 6. Check the mini before enabling Serve

The project name is `timesheet`.
These commands check the running image, database and private route configuration without exposing passwords.

```bash
cd "$HOME/repos/github/danhaywood/timesheet-app"
sudo docker ps -a --filter label=com.docker.compose.project=timesheet
sudo docker logs --tail 60 timesheet-backend-1
sudo docker logs --tail 30 timesheet-db-1
sudo python3 -B backend/deploy/maintenance.py status
sudo docker port timesheet-db-1 5432
sudo ss -ltnp '( sport = :8080 or sport = :5432 )'
curl -fsS http://127.0.0.1:8080/ | grep 'href="/timesheet/index.html"'
curl -sS -o /dev/null -w '%{http_code}\n' -H 'Content-Type: application/json' --data '{}' http://127.0.0.1:8080/graphql
```

Expect a healthy database, the deployed revision, `127.0.0.1:5432`, a loopback listener at `127.0.0.1:8080` or `[::ffff:127.0.0.1]:8080`, the editor link and HTTP 401.
Inspect the local address column and investigate any wildcard listener.
Never send passwords over plain HTTP.
Do not open firewall ports or configure router forwarding.

```bash
DB=$(sudo python3 -c 'import json; print(json.load(open("/etc/timesheet-compose/release.json"))["DATABASE"])')
sudo docker exec -i -u postgres timesheet-db-1 psql -X -v ON_ERROR_STOP=1 "$DB" <<'SQL'
SELECT current_database(),current_schema();
SELECT version,script,success FROM flyway_schema_history ORDER BY installed_rank;
TABLE startup_fixture;
SELECT name,uuid,records_times,login,tailscale_login FROM timesheetowner;
SELECT code,period_start,enddate,label FROM invoicingperiod JOIN client ON client.id=client_id ORDER BY code,period_start;
SQL
```

Expect a successful PostgreSQL migration, marker `reference-v1` and initially seven whole months each for DSP and ECP from December 2026 through June 2027.
Record Dan’s UUID before upgrades.
Restarts must preserve later operator changes.
Never baseline or repair the history to bypass an error.

**MacBook** — with the MacBook on the same LAN as the mini and Tailscale connected, check both [mini addresses from step 3](#3-restrict-who-can-connect).
Test both the LAN and Tailscale addresses for each port.

```sh
curl --noproxy '*' --connect-timeout 4 http://192.168.68.53:8080/
curl --noproxy '*' --connect-timeout 4 http://100.69.13.119:8080/
nc -vz -G 4 192.168.68.53 5432
nc -vz -G 4 100.69.13.119 5432
```

Expect a refused connection or timeout for each command.
If any connection succeeds, including an HTTP 401, stop and investigate before enabling Serve.
Also check the router for port forwarding and public IPv6 exposure.
From outside the LAN with Tailscale disconnected verify the application cannot be reached on the mini’s public route on ports 443, 8080 or 5432.

## 7. Publish private HTTPS and verify the boundary

**Mini** — once the checks in step 6 pass, run the [Serve script](deploy/serve.sh) from the repository root.
It checks the loopback listener, editor link and Tailscale origin, then starts [Serve](https://tailscale.com/docs/reference/tailscale-cli/serve) in the background.
It refuses an existing Serve configuration.
On an upgrade with the route already configured, skip publication and inspect the existing route with `sudo tailscale serve status` and `sudo tailscale funnel status`.

```bash
sudo backend/deploy/serve.sh
```

Follow the approval link if prompted.
Confirm that the private HTTPS URL matches the private origin printed by the installer and proxies the root path to `http://127.0.0.1:8080`.
There must be no public Funnel route.
Allow time for the first certificate to issue.

**Mac** — as Dan with Python 3 installed, run the [HTTPS check](deploy/check-https.sh) from the Mac checkout with Tailscale connected.

```sh
backend/deploy/check-https.sh
```

The [origin helper](deploy/tailscale-origin.sh) uses the Tailscale CLI on your path or the copy inside `/Applications/Tailscale.app`.
It reads the private DNS name of the peer at `100.69.13.119`, the mini’s Tailscale address from step 3.
If the mini’s address changes, update the peer lookup and the policy in step 3.
Check that the printed URL matches the Serve URL on the mini.
The check expects the editor link, a Wicket redirect on the same HTTPS origin and HTTP 200 for Dan’s seven-day mobile week.
For upgrades and restores compare the original UUID recorded before maintenance with step 6.
Run `EXPECTED_OWNER_ID=the-recorded-uuid backend/deploy/check-https.sh` with that UUID to check identity even after a rename.
For a deliberately unbound account use `my_week` in step 9 and expect HTTP 403.

Never use `curl -k`.
Both the MacBook and Pixel have HTTPS access.
If another tailnet device is available, verify it cannot open the site.

## 8. Create the first week

On the MacBook, connect to Tailscale and open the [home page](https://dans-mac-mini-ubuntu.tail480ec.ts.net/).
Choose [Wicket administration](https://dans-mac-mini-ubuntu.tail480ec.ts.net/wicket/) and sign in as `owner` with the saved password.
Choose Europe/London if prompted.
Use only disposable work until the step 10 restore succeeds.

1. Verify Dan has a 15-minute increment, records times, defaults to `owner` and has the exact Tailscale login from the Tailscale console.
   Seb records durations in 30-minute increments and Andi records times in whole minutes.
   Both have blank logins.
2. Check DSP, ECP, HAL and Home, the 13 projects and 14 periods.
   DSP uses itemised tickets and prefix `WI#`.
   Home is excluded from totals.
   There should be no tickets or working days yet.
3. Open the [weekly editor](https://dans-mac-mini-ubuntu.tail480ec.ts.net/timesheet/index.html).
   Select Dan and the week beginning 14 December 2026.
   Record 09:00–10:00 on Monday for TDA1, enter notes `Mini rehearsal`, add ticket `001` and save.
   Check that one hour and `WI#001` survive a refresh.
   To check separation, add an activity for Seb on the same project with notes `Seb only`.
4. On the mini run `sudo docker restart timesheet-backend-1` and wait for the new startup message.
   Sign back in and check the same week, ticket, duration and notes.
   Sign out, then verify the editor requires sign-in again.
   The browser operator can manage every owner.

**Mac** — optionally run the repository’s repeatable HTTP tests from a checkout with Java 21 and Maven.
They use separate test databases and check origin rejection, Save, logout, retry receipts, owner isolation and restart.

```sh
mvn -f backend/pom.xml -Dtest=MobileAccessTest,EditorTest,EditorRestartTest -Dsurefire.failIfNoSpecifiedTests=false verify
```

## 9. Bind and verify the private weekly read

An active owner with a matching Tailscale login can immediately read their own bookings and **every** client, project and ticket.
This includes shared ticket details, inactive projects, unused clients and clients excluded from totals.
An empty catalogue is valid.
Leave the login blank if this access is inappropriate.
No service edit or restart is needed.

**Mac** — define this helper from the repository root.
It looks up the mini on each call and uses the [generated request](../contract/graphql/samples/mobile.apollo.json) for Monday 14 December 2026.

```sh
my_week() {
    local origin
    origin=$(backend/deploy/tailscale-origin.sh --mini) || return 1
    curl -sS -i --connect-timeout 10 \
      -H 'Content-Type: application/json' -H 'X-Timesheet-Mobile: 1' \
      --data-binary @contract/graphql/samples/mobile.apollo.json "$@" "$origin/graphql"
}
```

For an existing binding, run `my_week` and verify HTTP 200, the correct owner, seven dates, the full catalogue and only that owner’s bookings for the requested week.
Keep working bindings intact during routine upgrades.

For the fresh rehearsal with step 8 data, follow these steps.

1. In Wicket open Dan and use **Assign Tailscale Login** only if you need to correct the exact email reported for your user in the Tailscale admin console.
   This binding takes effect on the next request.
2. Run `my_week`.
   Expect HTTP 200, no GraphQL errors, seven dates under `data.simple.timesheet_WeeklyEditor.typedWeek`, Dan’s 3600-second booking and no `Seb only`.
   Inspect the [contract](../contract/graphql/README.md#private-mobile-read) for the precise response.
3. Run `my_week -H 'Tailscale-User-Login: other@example.org'` through the same HTTPS origin.
   [Serve replaces incoming identity headers](https://tailscale.com/docs/features/tailscale-serve#identity-headers).
   You should still receive Dan’s result.
   Never supply a real login header directly to the loopback listener as proof of authentication.
4. Find ECP in the catalogue.
   Repeat `my_week` and check ECP appears immediately without adding a booking.
5. Clear Dan’s Tailscale login, verify 403, then restore it.
   Signing out of Wicket leaves this mobile grant unchanged.

**Pixel** — turn off Wi-Fi, leave Tailscale connected and open the private URL over cellular.
Expect Wicket sign-in for browser access.
Disconnect Tailscale and verify that refreshing a private page cannot reach the service, then reconnect.
In the Android app enter the private HTTPS origin in the backend connection dialog and tap **Check connection**.
Verify Dan appears and compare his UUID with step 6 where available.
After replacing H2 disconnect the old backend connection, reconnect to the private origin and check the owner again.
An existing Android reference to the previous Dan UUID must remain a visible mismatch.
Stop if you see a mismatch and preserve the local work and pending edits for reconciliation.
Do not clear app data or automatically reassign bookings.
On a rehearsal instance clear his Tailscale login, check for active owner guidance, then reassign it and retry.
Local entries should remain unchanged.

**If a device is lost**, remove it in the Tailscale admin console.
Remove its host alias and corresponding grants and tests from the policy before reusing the address.
Both the Pixel and MacBook can request the same mobile week because both have HTTPS access and present the same Tailscale login.
Clear the owner binding before changing or reassigning the email.
To suspend mobile access for everyone, clear every Tailscale login in Wicket.
Keep Serve and the private origin for browser access.

### Catalogue access for synchronisation

Existing and newly bound owners start with read-only mobile access to the shared catalogue.
Android setup, refresh and preview need no write permission.
This release supplies the [catalogue protocol](../contract/catalogue.md) for 24d.1d and leaves Android uploads disabled.
From the Mac with Tailscale connected, inspect the new read on the upgraded server.

```bash
origin=$(backend/deploy/tailscale-origin.sh --mini)
curl -fsS -H 'Content-Type: application/json' -H 'X-Timesheet-Mobile: 1' \
  --data-binary @contract/graphql/samples/catalogue.request.json "$origin/graphql" |
  python3 -m json.tool
```

Expect no GraphQL errors, scope ALL_CATALOGUE, complete true and writable false before granting access.
Record ownerId, datasetId and restoreId privately alongside the Serve origin.
On first association compare the original Android owner and agreed catalogue values, resolve unexplained differences and explicitly confirm the association before any upload.
Stop if the address, owner or dataset changes or the history goes backwards.
Preserve offline changes and pending operations until the new baseline has been reviewed.

For a rehearsal only, open Dan in Wicket and choose **Grant Catalogue Writes** after checking his binding.
This allows every device using that identity through Serve to change shared records for all owners.
Repeat the query and verify writable true.
Use **Revoke Catalogue Writes** to return to read-only access and verify the next query.
Removing or replacing the binding or deactivating the owner also clears this permission.
Catalogue uploads depend on Android catalogue reconciliation and their own grant.
The overlap checks below apply to activity uploads only.

### Activity replication

Keep **Grant Activity Writes** off until 24c.7e is complete and both editors can inspect and correct the same overlapping fixtures.
After 24d.1d.5 and Android activity integration, verify the binding, then use this separate Wicket action on Dan to allow booking changes from authorised devices.
**Revoke Activity Writes** stops new writes and receipt retries while preserving local work and separately authorised catalogue access.
Changing the login or deactivating the owner clears both grants.

From the Mac with the checkout and private origin from this section, check the read and permission without printing bookings.

```bash
curl -fsS -H 'Content-Type: application/json' -H 'X-Timesheet-Mobile: 1' \
  --data-binary @contract/graphql/samples/activity-snapshot.request.json "$origin/graphql" |
  python3 -c 'import json,sys; p=json.loads(json.load(sys.stdin)["data"]["simple"]["timesheet_WeeklyEditor"]["myActivitySnapshot"]); print(p["ownerId"],p["datasetId"],p["restoreId"],p["writable"],len(p["days"]))'
```

Compare the three identifiers with MyCatalogue and check writable against the activity grant.
For 403 check the active binding and the relevant grant before retrying.
For an expired cursor request a complete snapshot, retaining the comparison baseline and frozen commands.
For a changed dataset, restore identifier or owner, suspend uploads and review the association before resuming.
Check project and ticket generations for blocked bookings and resolve incompatible references explicitly.
Never clear pending edits or resubmit an uncertain command with a fresh UUID.
To roll back, revoke activity writes and keep the working database intact while restoring the compatible release and its backup to a separate target using step 10.

## 10. Back up and prove you can recover

Keep the three step 5 passwords in the password manager.
The root-only backup directory contains personal data and no credential files.
Keep an encrypted copy off the mini.
Pause writes before backup and leave them paused throughout a restore rehearsal.
On the mini record the path printed after `Verified backup`.

```bash
sudo backend/deploy/backup.sh
```

The helper locks maintenance, checks the live database name and fixture, stops Timesheet and takes a PostgreSQL custom dump.
It checks the catalogue, SHA-256 checksums, image and revision before restarting the same release.
Keep the entire directory together, including `backend.tar`, `compose.yaml`, `bootstrap.sh`, `release.json`, `database.dump` and `SHA256SUMS`.
A verified catalogue alone cannot prove recovery.

### Nightly local backups

Install only when ready for a brief daily outage at **03:15 mini local time**.
Every scheduled run saves the image, stops the backend for the dump and verification, then starts it and checks readiness.
PostgreSQL stays up.
Expect web and mobile requests to fail during the pause.
Avoid scheduling deployments or other maintenance in this window.
A lock conflict fails the job without interrupting the other operation.
There is no daytime catch-up.

From the repository root on the mini, check the clock, cron service and space available.

```bash
timedatectl
sudo systemctl is-active cron.service
sudo df -h /var/backups
sudo du -sh /var/backups/timesheet
sudo docker image inspect "$(sudo docker inspect -f '{{.Image}}' timesheet-backend-1)" -f '{{.Size}}'
```

Expect Europe/London and active cron.
If cron is missing, run `sudo apt-get install cron` and `sudo systemctl enable --now cron.service`.
The backup directory appears after the first backup.
Allow at least eight times a full bundle’s size including the uncompressed image archive, plus separate space for manual, incomplete and pre-upgrade backups and application growth.
The mini retains seven successful scheduled bundles and prunes only recognised scheduled sets after a new verified success.
Keep the hidden `.scheduled.json` marker with each bundle.
A disk failure can destroy all local copies.

Install from the reviewed checkout with a healthy backend.
Repeat after changes to deployment helpers to refresh the installed copy.
Installation checks the live release and schedules future work without starting a backup.

```bash
sudo /usr/bin/python3 -B backend/deploy/backup_schedule.py install
sudo cat /etc/cron.d/timesheet-backup
sudo /usr/bin/python3 -IB /usr/local/lib/timesheet-backup/backup.pyz status
```

The job runs as root independently of the checkout.
Expect one entry beginning with `15 3 * * * root`.
Before the first deadline, status can report that it is awaiting the first backup.

### Check the first night and subsequent runs

After 04:15, run these read-only checks regularly and before upgrades.

```bash
sudo /usr/bin/python3 -IB /usr/local/lib/timesheet-backup/backup.pyz status
echo "Status exit code $?"
sudo journalctl -t timesheet-backup --since yesterday --no-pager
sudo docker logs --tail 40 timesheet-backend-1
```

Expect exit code zero, the latest success and a checksum-verified directory for the last scheduled window.
Compare the start and completion timestamps and use the backend log to measure the interruption.
The status check works even when cron is down.
It returns nonzero for a failed or unfinished attempt, damaged latest bundle, cleanup error or a missing run after the one-hour grace period.
A manual backup cannot clear a missed schedule.
No external alert is sent.
Inspect the clock, cron service, disk space, lock contention and step 6 health checks before retrying.
For a recovery failure check the backend immediately.
A cleanup warning leaves the new verified bundle available and cleanup retries after the next success.
Inspect incomplete sets separately and preserve the last known good backup.

**Only in an agreed quiet window**, retry or rehearse the actual scheduled job with a minimal environment.
This interrupts users and counts towards retention.

```bash
sudo env -i PATH=/usr/sbin:/usr/bin:/sbin:/bin /bin/sh -c 'cd / && umask 077 && /usr/bin/python3 -IB /usr/local/lib/timesheet-backup/backup.pyz run'
sudo /usr/bin/python3 -IB /usr/local/lib/timesheet-backup/backup.pyz status
```

To remove the job and installed helper while preserving logs, backup history and bundles, run the following from the checkout outside maintenance.

```bash
sudo /usr/bin/python3 -B backend/deploy/backup_schedule.py remove
```

### Isolated scheduled recovery rehearsal

On a **disposable development Docker host** with ports 5432 and 8080 free, run `bash backend/deploy/tests/upgrade.sh` from the checkout.
Keep this test off the mini.
It builds a temporary installation with example data, runs the scheduled backup after a database switch and restores its dump into another PostgreSQL 16 container without network access.
Look for `Verified scheduled restore in isolated PostgreSQL 16 and unchanged source.`
It compares catalogue identity, migration history, activities and editor, catalogue and activity receipts and checks the source database and backend selection.
For an actual nightly bundle, verify its files on an isolated trusted host with `sha256sum -c SHA256SUMS` from the copied folder.
Restore `database.dump` into a fresh disposable PostgreSQL 16 container with matching roles and compare the same records with the expected week before discarding the test storage.
The full recovery command below switches the active database.

### Optional encrypted Google Drive copies

Start after the local status check reports a verified scheduled bundle.
The independent export job runs at minute 45 every hour and never stops Timesheet.
It uploads the newest outstanding bundle first and catches up with older local successes.
It does not export manual or upgrade backups.
Budget for fourteen full bundles on Drive plus partial uploads, new copies and trash.
Allow one extra full bundle locally for staging and at least twice the bundle size in network traffic for each upload and read-back.
There is no automatic remote deletion.

#### Authorise rclone from the Mac

Use a dedicated Google account or destination for this installation.
Rehearse with a separate test account and disposable data first.
Use compatible [rclone releases](https://rclone.org/downloads/) on both machines.
The local crypt rehearsal used 1.73.2.
On Ubuntu install the matching architecture package providing `/usr/bin/rclone`.
Check that these paths are unused before first setup and leave an existing configuration intact.

```bash
/usr/bin/rclone version
sudo install -d -m 0700 /etc/timesheet-drive
sudo /usr/bin/rclone --config /etc/timesheet-drive/rclone.conf config
```

Create only these two remotes in the dedicated configuration.

1. Name the [Google Drive remote](https://rclone.org/drive/) `drive`, choose scope `drive.file`, leave the root folder default and decline Shared Drive.
   For a headless mini, decline local browser authentication and run the [authorisation command](https://rclone.org/remote_setup/) that rclone displays on the Mac using the intended account.
   Paste the resulting token into the private SSH prompt.
   Keep the same OAuth client ID for recovery because this scope limits access to files created through that client.
2. Name the [crypt remote](https://rclone.org/crypt/) `vault` and set its destination to exactly `drive:TimesheetBackups`.
   Choose standard filename encryption, encrypted directory names and two independent strong passwords.
   Leave advanced options at defaults.
   Keep both original passwords, account recovery details, any custom client credentials, the exact destination and an independent protected copy of the config in the password manager.
   Rclone obscures passwords in its config and needs to update tokens unattended.
   Protect the file as a secret and leave interactive config encryption off.
   Never put it in Git, a bundle, shell arguments, tickets or logs.

From the repository root run the following on first setup only.
The init command writes a small encrypted identity file.
Never initialise a replacement host or retry init to work around failed access.

```bash
sudo chmod 0600 /etc/timesheet-drive/rclone.conf
sudo /usr/bin/python3 -B backend/deploy/drive.py init
sudo /usr/bin/python3 -B backend/deploy/drive.py install
sudo cat /etc/cron.d/timesheet-drive
```

Repeat only install to refresh the helper after a deployment change.
Expect a single root entry at minute 45.
Registration uses the installed local backup history.
The remote path inside vault is `v1/<UTC bundle name>/<attempt ID>/`.
The complete.json record appears only after a decrypted byte comparison.
Keep the Google account secure because anyone with sufficient access can still delete ciphertext.

#### Verify, retry and prune

Use these commands on the mini after the first export and during routine maintenance.

```bash
DRIVE=/usr/local/lib/timesheet-drive/backup.pyz
sudo /usr/bin/python3 -IB "$DRIVE" status
echo "Export status $?"
sudo /usr/bin/python3 -IB "$DRIVE" list
sudo journalctl -t timesheet-drive --since yesterday --no-pager
```

Look for a recent verified source matching the local job and a zero exit code.
Status compares completion records and inventory without downloading all payloads.
Check local health separately even when no export is pending.
A failed transfer, missing remote evidence, unreachable Drive or pending source older than two hours needs investigation.
Check space, authorisation, credentials and connectivity before retrying.
The next hourly invocation retries automatically with a 50-minute transfer budget.
Run `sudo /usr/bin/python3 -IB "$DRIVE" run` for an immediate retry without a new database dump.
Overlapping Drive commands fail fast.
Incomplete attempts remain outside recovery and need separate inspection.
If local rotation overtook an export, investigate the gap and check Drive before explicitly accepting that loss with `sudo /usr/bin/python3 -IB "$DRIVE" acknowledge BUNDLE_NAME`.
No external notifications are sent.

Run `sudo /usr/bin/python3 -IB "$DRIVE" prune` to preview older copies.
Review every proposed expiry and check quota and trash before confirming with `sudo /usr/bin/python3 -IB "$DRIVE" prune --confirm TOKEN` using the displayed token.
Confirmation downloads and verifies the sets before deletion, so budget for the whole collection and one staged bundle at a time.
A changed preview or verification error blocks removal.
The fourteen newest verified copies are protected.
Remove only the export job and helper with `sudo /usr/bin/python3 -B backend/deploy/drive.py remove`.
Credentials, history, remote data and local scheduling remain intact.
Revoke account access separately when decommissioning.

#### Recover after losing the mini

Use an empty, isolated Ubuntu host with matching architecture, Docker and the reviewed checkout.
Keep Serve and Funnel off, isolate the old host and allow no client traffic.
Use steps 1–3 for host prerequisites and private identity only.
Skip the normal service installation.
Recover the dedicated config and crypt credentials from independent storage with the ownership and modes above.
Use the same account and client ID and renew OAuth credentials if required.
Do not run init.

```bash
sudo /usr/bin/python3 -B backend/deploy/drive.py list
sudo install -d -m 0700 /var/lib/timesheet-recovery
read -r -p 'Verified bundle name from list: ' SNAP
sudo /usr/bin/python3 -B backend/deploy/drive.py download "$SNAP" /var/lib/timesheet-recovery
```

Choose an unambiguous completed bundle and a fresh download directory.
Stop on any failure and preserve the evidence.
The following command provisions a new database volume and new credentials and loads the checked application image.
For an independent rehearsal append `--clone` to generate a separate dataset identity.
The saved Compose and bootstrap files must match the reviewed scripts.
The exact recorded PostgreSQL image must still be available.

```bash
sudo /usr/bin/python3 -B backend/deploy/recover_drive.py "/var/lib/timesheet-recovery/$SNAP"
```

At the START prompt inspect the restored data from another SSH terminal.

```bash
sudo docker exec -i -u postgres timesheet-db-1 psql -X -v ON_ERROR_STOP=1 -d timesheet <<'SQL'
SELECT version,success FROM flyway_schema_history ORDER BY installed_rank;
SELECT dataset_id,restore_id FROM catalogue_identity;
SELECT count(*) FROM timesheetowner WHERE activity_writes OR catalogue_writes;
SELECT count(*) FROM activity;
SELECT count(*) FROM editorreceipt;
SELECT count(*) FROM catalogue_receipt;
SELECT count(*) FROM activity_receipt;
SQL
```

Compare the expected week, receipt counts, migration history and original CATALOGUE pair in the downloaded release.json with the restored database.
Expect the original dataset ID for replacement, a changed restore ID and zero write grants.
Record the new owner, database and admin secrets from step 5 in the password manager.
Type START only after checks pass.
Cancellation leaves the application offline and a partial installation for inspection.
Use a fresh host for another attempt.
Verify steps 6–9 with restricted access, review phone baselines before restoring grants and re-enable both schedules explicitly.
The ordinary full recovery procedure below still requires the original installation.

### Full recovery

Use a trusted snapshot from the mini and the matching credentials.
Restrict private access to the operator first.
For a rehearsal save a disposable week and keep its Save request and response from the browser network panel before taking the backup.
Keep only the JSON body locally, without cookies or headers.
Use a new destination name for every attempt.
Replace the example directory below with the actual backup path.

```bash
cd "$HOME/repos/github/danhaywood/timesheet-app"
SNAP=/var/backups/timesheet/20261224T090000Z-abcdef
sudo backend/deploy/restore.sh "$SNAP" "timesheet_restore_$(date -u +%Y%m%d%H%M%S)"
sudo cat /etc/timesheet-compose/release.json
sudo docker logs --tail 40 timesheet-backend-1
```

Recovery requires the original healthy database container and volume, unchanged bootstrap and origin, and separately held credentials.
The helper verifies checksums and the dump catalogue, loads the saved image, stops the backend and restores into a new database with [pg_restore](https://www.postgresql.org/docs/16/app-pgrestore.html) in one transaction.
It checks table ownership, Flyway history and the marker before starting the saved release against the new database.
The previous database remains available for inspection.
For catalogue-aware backups, the helper compares the saved dataset and restore UUIDs with the recovered database and changes only the recovered restore UUID before activation.
Repeat the step 9 catalogue query and expect the same datasetId and a different restoreId.
Treat any earlier phone baseline as requiring explicit review before uploads resume.
A backup from before this migration receives its first identifiers on upgrade.
For manual PostgreSQL recovery keep the backend stopped, check both UUIDs against the CATALOGUE pair in the verified backup release.json and run the following SQL only in the verified restored copy.

```sql
UPDATE catalogue_identity SET restore_id=gen_random_uuid()::text WHERE singleton=1
RETURNING dataset_id,restore_id;
```

Require one returned row and verify the new identifier before starting the backend.
For an independent clone generate a fresh dataset UUID as well and revoke both catalogue and activity write grants before allowing access.
If recovery fails, keep writes closed, inspect the logs and use a fresh name for any retry.

Repeat steps 6–9 against the restored data without recreating it.
Compare owner UUIDs, bindings, recording rules, project codes, periods, ticket membership, notes and durations with your saved week.
In a signed-in editor tab on the same origin, replay the exact saved GraphQL body once with `Content-Type: application/json` and `X-Timesheet: 1`.
Check the operation ID and revision are unchanged and no duplicate activity appears.
Save a second disposable activity and check it receives a different ID.
The automated equivalent is `bash backend/deploy/tests/postgresql.sh` on the development machine.
Resume writes only after these checks pass.
The restored database stays selected for subsequent backups and upgrades.

## 11. Upgrade or roll back

Use this procedure only after the PostgreSQL installation.
For either H2 release use [step 5](#replace-disposable-h2).
Pause writes and review the new release and Tailscale bindings.
Run as your SSH user from the clean deployment clone on `main` tracking `origin/main`.

```bash
cd "$HOME/repos/github/danhaywood/timesheet-app"
backend/deploy/upgrade.sh
```

Use `backend/deploy/upgrade.sh --skip-tests` only for a previously tested revision.
The script pulls with `--ff-only`, builds or reuses the image and prompts before switching.
Check the old and new revisions.
It verifies both packaged migration histories, checks the selected database and volume and takes the step 10 backup under the maintenance lock.
Keep the printed backup path.
If backup verification fails, the candidate never starts.
After a switch failure the helper stops the service.
Keep writes closed and use [full recovery](#full-recovery) with the pre-upgrade bundle.
Never point an older image at a potentially migrated store.
After success repeat the checks in steps 6–9, preserving the existing data and bindings.

## 12. Decommission the native installation

Skip this on fresh installations.
Only after a successful H2 switch, complete steps 6–10 and check that the backend and database return after a controlled reboot.
Verify Wicket, the private mobile week, owner UUID and a saved booking again.
Keep your SSH session available and review the old unit and the read-only preview.

```bash
cd "$HOME/repos/github/danhaywood/timesheet-app"
systemctl show timesheet.service -p ActiveState -p UnitFileState
sudo backend/deploy/decommission-native.sh
```

Expect the old unit to be inactive and disabled or absent.
The [cleanup helper](deploy/decommission-native.sh) lists known unit and backup helper versions, staged JARs, service symlinks, matching JDK copies, obsolete settings and H2 sidecars.
It keeps unknown files, shared accounts, credentials, Compose resources, Tailscale, backups, the Git checkout and SDKMAN installations.
Review any retained paths and stop if the inventory is unexpected.
Only then run the following command and type the requested host-specific confirmation.

```bash
sudo backend/deploy/decommission-native.sh --apply
sudo backend/deploy/decommission-native.sh
sudo python3 -B backend/deploy/maintenance.py status
sudo tailscale serve status
```

The second preview should show no further known files to remove.
Repeat the private checks in steps 7–9, including Wicket login and comparison with Dan’s recorded UUID.
Never recursively erase service directories to clear a warning.

## Troubleshooting

| Symptom | Checks |
| --- | --- |
| Upgrade reports Branch, Upstream, Origin or Checkout | Compare the expected and actual values with [step 1](#clone-main-from-github-once). Check `git status -sb`, `git branch -vv` and `git remote get-url origin` on the mini. If only tracking is missing and `origin/main` exists, run `git branch --set-upstream-to=origin/main main`. |
| Build stops or SSH drops | Check `free -h`, `df -h` and `sudo journalctl -k -g 'Out of memory'`. Reconnect and check the service and current release. For upgrades rerun [step 11](#11-upgrade-or-roll-back). For a first build resume [step 4](#4-build-and-stage-the-release). |
| Service stopped | Inspect `sudo docker logs --tail 100 timesheet-backend-1` and verify settings, credentials and PostgreSQL health before recovery. |
| Database appears empty | Pause writes and check the selected database, volume identity and migration history in step 6. |
| PostgreSQL unavailable | Inspect `sudo docker logs --tail 100 timesheet-db-1` and the published loopback port. |
| Editor link missing | Check the executable includes `BOOT-INF/classes/static/timesheet/index.html` and was built with `-Peditor`. |
| Sign-in redirects repeatedly or Save returns 403 | Use the full private HTTPS origin. Compare it with Serve status and the configured origin. Clear stale cookies and sign in again. |
| No connection or certificate error | Check `tailscale status`, machine approval, key expiry, grants, DNS, Serve status and the Pixel’s active VPN. Never fall back to a public URL. |
| MyWeek returns 401 | Check the source device belongs to a user and the request goes through Serve. |
| MyWeek returns 403 | Check the private origin, exact Tailscale login on one active owner and the approved request without browser cookies or the Origin header. |
| Emergency isolation | Run `sudo docker stop timesheet-backend-1` to stop the application. To withdraw only this dedicated Serve listener use `sudo tailscale serve --https=443 off` after checking for other routes. Leave SSH available. |
