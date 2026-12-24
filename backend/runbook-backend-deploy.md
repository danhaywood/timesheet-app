# Run Timesheet on the Ubuntu Mac mini

You need SSH access and sudo on the mini.
This guide assumes your SSH user already has JDK 21 and Maven installed through [SDKMAN](https://sdkman.io/) and active in Bash.
You will build from a copy of this repository, run a single systemd service and reach it from your Mac and Pixel over private HTTPS.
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
For an existing H2 mini, update the checkout in step 1, keep the existing private route and follow steps 4–9 including [Replace disposable H2](#replace-disposable-h2).
Restrict access to the operator and pause writes throughout the switch.

Commands marked **Mac** start at the worktree root.
Commands marked **Mini** run as your usual SSH user in Bash.
Keep both terminals open.
Run blocks in order and stop at the first unexpected result.
Examples target Ubuntu Server 24.04 LTS with systemd and Java 21.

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
For an existing PostgreSQL installation use [upgrades](#11-upgrade-or-roll-back).
Investigate existing listeners before proceeding.
Leave the current SSH route available and verify a second SSH login before changing any network policy.
No router port forwarding, inbound firewall opening or Tailscale SSH configuration is needed.

### Prerequisites on the mini

Check the versions in your SSH session.

```bash
sdk version
java -version
mvn -version
```

Confirm that Java reports version 21 and Maven reports its own version and Java 21.

Install the remaining Ubuntu utilities.

```bash
sudo apt-get update
sudo apt-get install -y git ca-certificates curl less openssl psmisc python3 unzip
```

### Prepare the service runtime

The systemd service runs as `timesheet` with `ProtectHome=yes`, so it cannot use the JDK inside your home directory.
Copy the selected SDKMAN JDK once into a root-owned directory and point the service at it.
Maven stays in your SSH account.

```bash
JAVA_BIN=$(readlink -f "$(command -v java)")
JDK_DIR=${JAVA_BIN%/bin/java}
printf 'Selected JDK: %s\n' "$JDK_DIR"
```

Check the path points to the selected SDKMAN Java 21 installation.
For a new version, run the following block once.
The commands reuse an existing copy of the same version.

```bash
RUNTIME="/opt/timesheet/jdks/${JDK_DIR##*/}"
sudo install -d -m 0755 /opt/timesheet/jdks
if [[ ! -d "$RUNTIME" ]]; then
    sudo cp -RT "$JDK_DIR" "$RUNTIME"
fi
"$RUNTIME/bin/java" -version
sudo ln -sfnT "$RUNTIME" /opt/timesheet/java
sudo -u nobody /opt/timesheet/java/bin/java -version
```

The last command should report Java 21 for an unprivileged account.
Repeat this runtime step when you update Java through SDKMAN.
Restart an existing service during a maintenance window to pick up the new JDK.
Application upgrades reuse this runtime.
On a replacement host, prepare it again before restoring a backup.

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
The listing should include `backup.sh`, `timesheet.service` and `gradlew`.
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

**Mini** — run the [build script](deploy/build.sh) as your SSH user so it uses SDKMAN.

```bash
SRC="$HOME/repos/github/danhaywood/timesheet-app"
cd "$SRC"
git log -1 --oneline
backend/deploy/build.sh
```

Tests run by default.
To skip Maven test execution for this build, use the following command in place of the last line above.

```bash
backend/deploy/build.sh --skip-tests
```

The flag passes `-DskipTests` to Maven.
Test compilation, editor packaging and JAR checks still run.

The script checks for a clean `main` at the local `origin/main` revision before and after running `mvn -B -f backend/pom.xml -Peditor clean verify`.
The first build downloads dependencies, including Gradle through the web wrapper.
The Kotlin build can use up to 3 GiB of heap.
After Maven succeeds, the script checks the executable JAR, migration filenames and embedded editor, then uses sudo to stage and compare the copy under `/opt/timesheet/releases/<commit>`.
Wait for the checksum and the `Staged` message.
An existing release directory is never overwritten.
If staging was interrupted, inspect the release directory for a partial copy before retrying.

For later upgrades, use [step 11](#11-upgrade-or-roll-back) instead of running the build separately.

## 5. Install the service and set its password

### Provision the local database

On the mini use PostgreSQL 16 and its matching client tools.
Use the dedicated local cluster on port 5432.
If that cluster, role or database already exists, inspect it before making changes.
Never reuse a database with data or change another application's credentials.

```bash
sudo apt-get install -y postgresql-16 postgresql-client-16
sudo systemctl enable --now postgresql
pg_lsclusters
sudo -u postgres psql -X -p 5432 -c 'SHOW listen_addresses' -c 'SHOW hba_file'
sudo -u postgres psql -X -p 5432 -c 'SELECT type,database,user_name,address,auth_method,error FROM pg_hba_file_rules'
sudo ss -ltnp '( sport = :5432 )'
```

Expect `localhost`, only loopback listeners and local socket peer authentication for the administrator.
Require `scram-sha-256` for application TCP connections from `127.0.0.1/32` and no remote rules.
If needed use `sudoedit` on the cluster's `postgresql.conf` and `pg_hba.conf`, restart `postgresql@16-main` and repeat these checks.
Do not open a firewall port or expose the database through Serve.

Use a new random alphanumeric password from your password manager for the `timesheet` role.
Keep it separate from the Wicket password.
Enter it twice for `createuser` and once more for the private systemd credential.
The database stays owned by the administrator.
Only the application schema needs [schema creation privileges](https://www.postgresql.org/docs/16/ddl-schemas.html).

```bash
sudo -u postgres createuser -p 5432 --login --no-superuser --no-createdb --no-createrole --pwprompt timesheet
sudo -u postgres createdb -p 5432 -T template0 timesheet
sudo -u postgres psql -X -p 5432 -v ON_ERROR_STOP=1 timesheet \
    -c 'REVOKE ALL ON DATABASE timesheet FROM PUBLIC' \
    -c 'GRANT CONNECT ON DATABASE timesheet TO timesheet' \
    -c 'GRANT CREATE, USAGE ON SCHEMA public TO timesheet'
sudo bash -ec 'umask 077; set -C; read -rs -p "Database password: " pw; echo; test -n "$pw"; printf %s "$pw" > /etc/timesheet-postgresql.password'
```

The unit delivers this file as `spring.datasource.password` through the configuration tree.
The installer tests the application connection and requires an empty public schema.
Choose exactly one installation path below.

### Replace disposable H2

Use this path for either the original EclipseLink installation or the later Flyway H2 installation.
Confirm that the mini holds disposable test data only.
The installer checks the hostname, service settings, file path and destination, requests a typed confirmation, stops Timesheet and repeats the database check.
It removes only `/var/lib/timesheet/bookings.mv.db` and keeps the Wicket password and Serve origin.
There is no H2 backup, conversion or intermediate upgrade.
On failure keep writes paused, stop the service, inspect the journal and PostgreSQL, and correct the cause before continuing.
Never force another initial installation over a populated store.

```bash
cd "$HOME/repos/github/danhaywood/timesheet-app"
sudo backend/deploy/install-service.sh --replace-h2 &&
    sudo journalctl -u timesheet.service -n 40 -f
```

After startup skip the fresh installation and continue with step 6.
Keep the existing Serve configuration in step 7 and repeat its checks.

### Fresh installation

**Mini, first installation only** — use the same checkout you built in step 4.
The [installer](deploy/install-service.sh) selects the staged JAR for the checked-out Git commit.
It reads the mini’s DNS name from `tailscale status --json` and prints the private HTTPS origin.
You can run it in a fresh SSH session without setting any variables.

```bash
cd "$HOME/repos/github/danhaywood/timesheet-app"
sudo backend/deploy/install-service.sh &&
    sudo journalctl -u timesheet.service -n 40 -f
```

Once the installer prints `Startup requested`, wait for `Started TimesheetApplication` and use Ctrl+C to leave the log view.
To check progress from another SSH session, run `sudo systemctl status timesheet.service --no-pager` and `sudo journalctl -u timesheet.service -n 40 --no-pager`.
Closing the log view leaves the service running.

If the [origin lookup](deploy/tailscale-origin.sh) fails, check Tailscale sign-in and MagicDNS in [step 2](#2-join-the-private-network).
Run `sudo backend/deploy/tailscale-origin.sh` to verify the result before retrying installation.
Expect a URL like `https://mini.example.ts.net` without a path or trailing slash.

If `/opt/timesheet/java/bin/java` is missing or inaccessible, repeat [Prepare the service runtime](#prepare-the-service-runtime) and retry step 5.
This check runs before account creation and does not require a rebuild.

If the installer reports a missing JAR or deployment file, check the checkout and staged releases.

```bash
git rev-parse HEAD
ls -lh "/opt/timesheet/releases/$(git rev-parse HEAD)/timesheet.jar" backend/deploy/{backup.sh,timesheet.service}
ls -l /opt/timesheet/releases/
```

If the checkout has advanced since the build, stage the new commit using step 4.
If you have only a Maven build under `backend/webapp/target`, complete step 4 to stage the intended release.
If installation stops partway through, inspect the reported path or account before retrying.
The installer refuses to overwrite an existing installation, service account, database directory or credentials.

The installer creates the `timesheet` account, selects the staged release, installs the [unit](deploy/timesheet.service) and [backup helper](deploy/backup.sh), then enables and starts the service.
The installer writes the private origin and `TIMESHEET_PG_DATABASE=timesheet` to `/etc/timesheet/access.env`.

Save the randomly generated Wicket password for user `owner` in your password manager.
Display it only in a private terminal and protect the terminal scrollback.

```bash
sudo cat /etc/timesheet/owner-password
printf '\n'
```

[systemd credentials](https://manpages.ubuntu.com/manpages/noble/man5/systemd.exec.5.html) deliver the file to [Spring’s configuration tree](https://docs.spring.io/spring-boot/reference/features/external-config.html) as `timesheet.password`.
Keep a separate recoverable copy because backups omit the password.

## 6. Check the mini before enabling Serve

**Mini** — check the migration log for the current service invocation first.

```bash
sudo journalctl "_SYSTEMD_INVOCATION_ID=$(systemctl show timesheet.service -p InvocationID --value)" --no-pager |
    grep -Ei 'flyway|migrat|version of schema|up to date|started TimesheetApplication'
```

On a new store expect Flyway to apply the packaged SQL before application startup.
The first version is `20261224.0743` and the starter fixture runs after migration.
On a subsequent restart expect validation and an up-to-date schema without repeating applied migrations.
Compare the version with `python3 backend/deploy/check_migrations.py /opt/timesheet/current/timesheet.jar` (the filename uses an underscore in place of the dot).
Check the selected store and record the owner UUIDs for comparison after restart.

```bash
DB=$(sudo sed -n 's/^TIMESHEET_PG_DATABASE=//p' /etc/timesheet/access.env)
sudo -u postgres psql -X -p 5432 -v ON_ERROR_STOP=1 "$DB" \
    -c 'SELECT current_database(),current_schema()' \
    -c 'SELECT version,script,success FROM flyway_schema_history ORDER BY installed_rank' \
    -c 'TABLE startup_fixture' \
    -c 'SELECT name,uuid,records_times,login,tailscale_login FROM timesheetowner' \
    -c 'SELECT code,period_start,enddate,label FROM invoicingperiod JOIN client ON client.id=client_id ORDER BY code,period_start'
```

Expect `reference-v1` and seven whole months each for DSP and ECP from December 2026 through June 2027 on first start.
Later starts preserve edits, deletions and revoked bindings.
Stop on a failed migration or validation error and follow step 11.
Never baseline, repair or delete history to bypass an error.

These checks use plain HTTP only on loopback.
Do not enter the password over plain HTTP.

```bash
sudo systemctl status timesheet.service --no-pager
sudo ss -ltnp '( sport = :8080 )'
curl -fsS http://127.0.0.1:8080/ | grep 'href="/timesheet/index.html"'
curl -sS -o /dev/null -w '%{http_code}\n' -H 'Content-Type: application/json' \
  --data '{}' http://127.0.0.1:8080/graphql
```

Expect an active service, an editor link and HTTP 401.
Check the **Local Address:Port** column for exactly one listener, either `127.0.0.1:8080` or its IPv4-mapped IPv6 form `[::ffff:127.0.0.1]:8080`.
A wildcard in the **Peer Address:Port** column is normal for a listening socket.
If the local address is anything else or additional listeners appear on port 8080, stop the service and investigate before continuing.

**MacBook** — with the MacBook on the same LAN as the mini and Tailscale connected, check both [mini addresses from step 3](#3-restrict-who-can-connect).
The first command uses the LAN and the second uses Tailscale.

```sh
curl --noproxy '*' --connect-timeout 4 http://192.168.68.53:8080/
curl --noproxy '*' --connect-timeout 4 http://100.69.13.119:8080/
```

Expect a refused connection or timeout for each command.
If either returns any HTTP response, including 401, stop and investigate before enabling Serve.
Also check the router for port forwarding and public IPv6 exposure.
From outside the LAN with Tailscale disconnected verify the application cannot be reached on the mini’s public route on ports 443 or 8080.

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

**Mac browser** — open the private origin, choose **Wicket administration** and sign in as `owner` with the saved password.
Choose Europe/London if prompted.
Use only disposable work until the step 10 restore succeeds.

1. Verify Dan has a 15-minute increment, records times, defaults to `owner` and has the exact Tailscale login from the Tailscale console.
   Seb records durations in 30-minute increments and Andi records times in whole minutes.
   Both have blank logins.
2. Check DSP, ECP, HAL and Home, the 13 projects and 14 periods.
   DSP uses itemised tickets and prefix `WI#`.
   Home is excluded from totals.
   There should be no tickets or working days yet.
3. Return to the home page and open the weekly editor.
   Select Dan and the week beginning 14 December 2026.
   Record 09:00–10:00 on Monday for TDA1, enter notes `Mini rehearsal`, add ticket `001` and save.
   Check that one hour and `WI#001` survive a refresh.
   To check separation, add an activity for Seb on the same project with notes `Seb only`.
4. On the mini run `sudo systemctl restart timesheet.service` and wait for the new startup message.
   Sign back in and check the same week, ticket, duration and notes.
   Sign out, then verify the editor requires sign-in again.
   The browser operator can manage every owner.

**Mac** — optionally run the repository’s repeatable HTTP tests from a checkout with Java 21 and Maven, or run this from `$SRC` on the mini.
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

## 10. Back up and prove you can recover

Keep both passwords in the password manager.
The root-only backup directory contains personal data and no credential files.
Keep an encrypted copy off the mini.
Pause writes before backup and leave them paused throughout a restore rehearsal.
On the mini record the path printed on the final line.

```bash
sudo /usr/local/sbin/timesheet-backup
```

The helper locks maintenance, checks the live database name and fixture, stops Timesheet and takes a PostgreSQL custom dump.
It checks the catalogue, SHA-256 checksums, JAR and revision before restarting the same release.
Keep the entire directory together, including `timesheet.service` and `access.env`.
A verified catalogue alone cannot prove recovery.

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
sudo cat /etc/timesheet/access.env
readlink -f /opt/timesheet/current
sudo cat "$SNAP/revision"
```

The helper verifies the backup, stops the service, creates a separate database and runs [pg_restore](https://www.postgresql.org/docs/16/app-pgrestore.html) in one transaction with exit on error.
It checks table ownership, Flyway history and the fixture marker before selecting the matching release, unit and settings with the new database name.
It leaves Timesheet stopped and preserves the previous database for inspection.
If any command fails, keep writes closed and inspect the reported error before retrying with another fresh name.

```bash
sudo systemctl start timesheet.service
sudo journalctl -u timesheet.service -n 40 --no-pager
```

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
Run as your SDKMAN user from the clean deployment clone on `main` tracking `origin/main`.

```bash
cd "$HOME/repos/github/danhaywood/timesheet-app"
backend/deploy/upgrade.sh
```

Use `backend/deploy/upgrade.sh --skip-tests` only for a previously tested revision.
The script pulls with `--ff-only`, stages or reuses the JAR and prompts before switching.
Check the old and new revisions.
It verifies both packaged migration histories, checks the installed unit and takes the step 10 backup under the maintenance lock.
Keep the printed backup path.
If backup verification fails, the candidate never starts.
After a switch failure the helper stops the service.
Keep writes closed and use [full recovery](#full-recovery) with the pre-upgrade bundle.
Never point an older JAR at a potentially migrated store.
After success repeat the checks in steps 6–9, preserving the existing data and bindings.

## Troubleshooting

| Symptom | Checks |
| --- | --- |
| Upgrade reports Branch, Upstream, Origin or Checkout | Compare the expected and actual values with [step 1](#clone-main-from-github-once). Check `git status -sb`, `git branch -vv` and `git remote get-url origin` on the mini. If only tracking is missing and `origin/main` exists, run `git branch --set-upstream-to=origin/main main`. |
| Build stops or SSH drops | Check `free -h`, `df -h` and `sudo journalctl -k -g 'Out of memory'`. Reconnect and check the service and current release. For upgrades rerun [step 11](#11-upgrade-or-roll-back). For a first build resume [step 4](#4-build-and-stage-the-release). |
| Service restart loop | Inspect `sudo journalctl -u timesheet.service -b -n 100 --no-pager`. Check Java 21, the release link, credential file and origin. After fixing the cause run `sudo systemctl reset-failed timesheet.service` and restart. |
| Database appears empty | Stop writes. Check the production profile, database name, migration history and any systemd overrides before creating new records. |
| PostgreSQL unavailable | Check `pg_lsclusters`, loopback listeners, role credentials and the PostgreSQL journal. |
| Editor link missing | Check the executable includes `BOOT-INF/classes/static/timesheet/index.html` and was built with `-Peditor`. |
| Sign-in redirects repeatedly or Save returns 403 | Use the full private HTTPS origin. Compare it with Serve status and the configured origin. Clear stale cookies and sign in again. |
| No connection or certificate error | Check `tailscale status`, machine approval, key expiry, grants, DNS, Serve status and the Pixel’s active VPN. Never fall back to a public URL. |
| MyWeek returns 401 | Check the source device belongs to a user and the request goes through Serve. |
| MyWeek returns 403 | Check the private origin, exact Tailscale login on one active owner and the approved request without browser cookies or the Origin header. |
| Emergency isolation | Run `sudo systemctl stop timesheet.service` to stop the application. To withdraw only this dedicated Serve listener use `sudo tailscale serve --https=443 off` after checking for other routes. Leave SSH available. |
