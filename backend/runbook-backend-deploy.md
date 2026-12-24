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
| Ubuntu Mac mini | Tailscale Serve on private HTTPS port 443 → Spring Boot on 127.0.0.1 port 8080 → local H2 file |
| Pixel | Tailscale and a browser for the rehearsal, with native Android preview planned for 24c.7 |

**Stop before assigning any Tailscale login if the mini runs untrusted local software.**
Any process able to call the loopback listener can supply an identity header.
Only use the mobile feature on a trusted machine with Serve as its sole ingress.
You can finish through [browser verification](#8-create-the-first-week) and leave all Tailscale logins blank.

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
If Timesheet is already installed, use [upgrades](#11-upgrade-or-roll-back).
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
After Maven succeeds, the script checks the executable JAR and embedded editor, then uses sudo to stage and compare the copy under `/opt/timesheet/releases/<commit>`.
Wait for the checksum and the `Staged` message.
An existing release directory is never overwritten.
If staging was interrupted, inspect the release directory for a partial copy before retrying.

For later upgrades, use [step 11](#11-upgrade-or-roll-back) instead of running the build separately.

## 5. Install the service and set its password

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
The production profile uses embedded H2 at `/var/lib/timesheet/bookings.mv.db`.
The installer writes only the private origin to `/etc/timesheet/access.env`.
Step 9 covers assigning a Tailscale login.

Save the randomly generated Wicket password for user `owner` in your password manager.
Display it only in a private terminal and protect the terminal scrollback.

```bash
sudo cat /etc/timesheet/owner-password
printf '\n'
```

[systemd credentials](https://manpages.ubuntu.com/manpages/noble/man5/systemd.exec.5.html) deliver the file to [Spring’s configuration tree](https://docs.spring.io/spring-boot/reference/features/external-config.html) as `timesheet.password`.
Keep a separate recoverable copy because backups omit the password.

## 6. Check the mini before enabling Serve

**Mini** — these checks use plain HTTP only on loopback.
Do not enter the password over plain HTTP.

```bash
sudo systemctl status timesheet.service --no-pager
sudo ss -ltnp '( sport = :8080 )'
sudo ls -lh /var/lib/timesheet/bookings.mv.db
curl -fsS http://127.0.0.1:8080/ | grep 'href="/timesheet/index.html"'
curl -sS -o /dev/null -w '%{http_code}\n' -H 'Content-Type: application/json' \
  --data '{}' http://127.0.0.1:8080/graphql
```

Expect an active service, a nonempty database file, an editor link and HTTP 401.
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

**Mac** — with an unbound Tailscale login, run the [HTTPS check](deploy/check-https.sh) from the Mac checkout with Tailscale connected.

```sh
backend/deploy/check-https.sh
```

The [origin helper](deploy/tailscale-origin.sh) uses the Tailscale CLI on your path or the copy inside `/Applications/Tailscale.app`.
It reads the private DNS name of the peer at `100.69.13.119`, the mini’s Tailscale address from step 3.
If the mini’s address changes, update the peer lookup and the policy in step 3.
Check that the printed URL matches the Serve URL on the mini.
The check expects the editor link, a Wicket redirect on the same HTTPS origin and HTTP 403 for mobile.
If the login already belongs to an active owner, skip this check and use the authorised `my_week` request in step 9 instead.

Never use `curl -k`.
Both the MacBook and Pixel have HTTPS access.
If another tailnet device is available, verify it cannot open the site.

## 8. Create the first week

**Mac browser** — open the private origin, choose **Wicket administration** and sign in as `owner` with the saved password.
Choose Europe/London if prompted.
A fresh production instance contains no owners, clients or activities.
Use disposable rehearsal data only.
Complete [Flyway migrations](../openspec/planned-changes/introduce-flyway-migrations/proposal.md) and the recovery rehearsal in step 10 before recording or importing real timesheets.

1. Under **Owners → Create Owner**, create Dan with an hour increment of `0.25`.
   On Dan choose **Assign Login** and enter `owner` to make him the default in the editor.
   Leave **Tailscale Login** blank for now.
2. Create Seb with `0.50` for the isolation check.
   Optionally create Andi with the increment blank for whole minutes.
   Leave both login fields blank for them.
   These are timesheet records and need no Tailscale accounts.
3. Under **Clients, Projects & Tickets → Create Client**, create DSP with code `DSP`, client totals enabled and itemised ticket policy.
   Check the default ticket prefix is `WI#`.
   Create project TDA1 for DSP with code `TDA1` and colour `#4772E8`.
4. Return to the home page and open the weekly editor.
   Select Dan and the week beginning 14 December 2026.
   Record 09:00–10:00 on Monday for TDA1, enter notes `Mini rehearsal`, add ticket `001` and save.
   Check that one hour and `WI#001` survive a refresh.
   To check separation, add an activity for Seb on the same project with notes `Seb only`.
5. On the mini run `sudo systemctl restart timesheet.service` and wait for the new startup message.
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

1. Run `my_week` while Dan has no binding and confirm 403.
2. In Wicket open Dan and use **Assign Tailscale Login** to set the exact email reported for your user in the Tailscale admin console.
   This binding takes effect on the next request.
3. Run `my_week` again.
   Expect HTTP 200, no GraphQL errors, seven dates under `data.simple.timesheet_WeeklyEditor.typedWeek`, Dan’s 3600-second booking and no `Seb only`.
   Inspect the [contract](../contract/graphql/README.md#private-mobile-read) for the precise response.
4. Run `my_week -H 'Tailscale-User-Login: other@example.org'` through the same HTTPS origin.
   [Serve replaces incoming identity headers](https://tailscale.com/docs/features/tailscale-serve#identity-headers).
   You should still receive Dan’s result.
   Never supply a real login header directly to the loopback listener as proof of authentication.
5. Create client ECP with code `ECP` and totals off.
   Repeat `my_week` and check ECP appears immediately without adding a booking.
6. Clear Dan’s Tailscale login, verify 403, then restore it.
   Signing out of Wicket leaves this mobile grant unchanged.

**Pixel** — turn off Wi-Fi, leave Tailscale connected and open the private URL over cellular.
Expect Wicket sign-in for browser access.
Disconnect Tailscale and verify that refreshing a private page cannot reach the service, then reconnect.
In the Android app enter the private HTTPS origin in the backend connection dialog and tap **Check connection**.
Verify Dan appears.
On a rehearsal instance clear his Tailscale login, check for active owner guidance, then reassign it and retry.
Local entries should remain unchanged.

**If a device is lost**, remove it in the Tailscale admin console.
Remove its host alias and corresponding grants and tests from the policy before reusing the address.
Both the Pixel and MacBook can request the same mobile week because both have HTTPS access and present the same Tailscale login.
Clear the owner binding before changing or reassigning the email.
To suspend mobile access for everyone, clear every Tailscale login in Wicket.
Keep Serve and the private origin for browser access.

## 10. Back up and prove you can recover

**Mini** — close editor tabs and arrange a brief pause in writes.
The [backup helper](deploy/backup.sh) requires a running service and the verified directory layout.
It stops the service, copies the entire closed H2 directory, release, unit and settings, then starts the service again.
It leaves the password and Tailscale credentials out.
Schedule or run it regularly while recording real work.
The [upgrade script](deploy/upgrade.sh) takes its own verified snapshot before switching releases.

```bash
sudo /usr/local/sbin/timesheet-backup
```

Copy the printed directory into `SNAP` and verify it.
A directory with no checksum file is incomplete.

```bash
SNAP=/var/backups/timesheet/REPLACE_WITH_PRINTED_DIRECTORY_NAME
sudo bash -c 'cd "$1" && sha256sum -c SHA256SUMS && cat revision' _ "$SNAP"
sudo systemctl status timesheet.service --no-pager
```

Expect `backup.tar: OK` and the release revision.
Keep an off-machine copy on encrypted storage.
For example, on the mini stage a private copy for your SSH user.

```bash
EXPORT=$(mktemp -d "$HOME/timesheet-export.XXXXXXXX")
sudo tar -C "$SNAP" -cf - backup.tar SHA256SUMS revision | tar -C "$EXPORT" -xf -
printf '%s\n' "$EXPORT"
```

**Mac** — from an encrypted backup location, replace the remote path with the one printed above.
Use a new directory per backup.

```sh
umask 077
DEST=$(mktemp -d ./timesheet-backup.XXXXXXXX)
REMOTE=/home/danhaywood/timesheet-export.REPLACE
for file in backup.tar SHA256SUMS revision; do
    scp "$MINI:$REMOTE/$file" "$DEST/" || break
done
(cd "$DEST" && shasum -a 256 -c SHA256SUMS)
```

Protect or remove the temporary export on the mini after verifying the copy.
Keep a separate record of the password and private origin.

**Mini** — rehearse restoration with disposable records before taking real bookings.
Use the exact backup just verified and stop if its checksum or contents differ.
This exercise runs the saved JAR against a separate copy of H2 while the original data stays intact.
Keep traffic paused.

```bash
RESTORE=$(sudo mktemp -d /var/backups/timesheet/rehearsal.XXXXXXXX)
sudo tar -xf "$SNAP/backup.tar" -C "$RESTORE"
OLD=$(sudo cat "$SNAP/revision")
sudo test -s "$RESTORE/opt/timesheet/releases/$OLD/timesheet.jar"
sudo test -s "$RESTORE/var/lib/timesheet/bookings.mv.db"
sudo install -d -m 0700 /etc/systemd/system/timesheet.service.d
```

For a same-release rehearsal, first check that `readlink -f /opt/timesheet/current` ends in `$OLD` and the two JAR hashes match.
The running release and its configuration must match the backup.
If they differ, follow step 11 instead.

```bash
sudo sha256sum /opt/timesheet/current/timesheet.jar "$RESTORE/opt/timesheet/releases/$OLD/timesheet.jar"
sudo diff /etc/timesheet/access.env "$RESTORE/etc/timesheet/access.env"
sudo diff /etc/systemd/system/timesheet.service "$RESTORE/etc/systemd/system/timesheet.service"
```

Before starting a restored copy, restrict HTTPS access in step 3 to the trusted operator’s Mac alone.
Check the restored Tailscale logins in Wicket before allowing any other devices to connect.
Keep the restriction until you return to the reviewed live database.

Use a temporary systemd override to select the restored copy.
Check there is no previous rehearsal directory or override before continuing.

```bash
sudo test ! -e /var/lib/timesheet-rehearsal &&
sudo test ! -e /etc/systemd/system/timesheet.service.d/rehearsal.conf &&
sudo systemctl stop timesheet.service &&
sudo cp -aT "$RESTORE/var/lib/timesheet" /var/lib/timesheet-rehearsal &&
sudo chown -R timesheet:timesheet /var/lib/timesheet-rehearsal &&
sudo tee /etc/systemd/system/timesheet.service.d/rehearsal.conf >/dev/null <<'UNIT'
[Service]
Environment=TIMESHEET_DATABASE=/var/lib/timesheet-rehearsal/bookings
StateDirectory=
StateDirectory=timesheet-rehearsal
ReadOnlyPaths=/var/lib/timesheet
UNIT
sudo systemctl daemon-reload
sudo systemctl start timesheet.service
```

Verify the saved week, owner login, ticket and notes through Wicket.
Changes made during this check belong only to the rehearsal copy.
Never run the backup helper during this exercise.
Return to the normal database even if the test fails.

```bash
sudo systemctl stop timesheet.service
sudo mv /etc/systemd/system/timesheet.service.d/rehearsal.conf "$RESTORE/"
sudo systemctl daemon-reload
sudo systemctl start timesheet.service
sudo systemctl show timesheet.service -p Environment
```

Confirm the database path is back to `/var/lib/timesheet/bookings` and repeat the browser check.
Move the rehearsal copy into the protected backup area once the live path is confirmed.

```bash
sudo mv -T /var/lib/timesheet-rehearsal "$RESTORE/tested-data"
```

### Optional reset of the live H2 database

**Mini** — only do this when you intend to discard all live timesheet data, for example after a disposable rehearsal.
This is separate from normal upgrades and restores.
First finish any restore rehearsal, pause edits and verify a full backup as described above.
If you installed the backup helper before the reset script was added, update it first so both commands use the same lock.
Run `sudo install -m 0755 backend/deploy/backup.sh /usr/local/sbin/timesheet-backup` from the repository root.
Install `psmisc` with `sudo apt-get install -y psmisc` if this host predates the updated prerequisites.

```bash
cd "$HOME/repos/github/danhaywood/timesheet-app"
sudo backend/deploy/reset-h2.sh
```

The [reset script](deploy/reset-h2.sh) displays the host and database path.
Press Enter to cancel or answer `y` and then type `RESET bookings.mv.db` exactly.
After both confirmations it stops the service, checks that the database is closed and moves only `bookings.mv.db` into a private `/var/backups/timesheet/reset.*` directory.
It leaves the service stopped and preserves credentials, configuration and existing backups.
The saved database alone is not a full release backup.

If you change your mind before restarting, move the saved file back to its original location while the service is stopped, after checking the destination is absent.
Otherwise start the service to create an empty database.

```bash
sudo systemctl start timesheet.service
sudo journalctl -u timesheet.service -n 40 -f
```

Recreate the owners, catalogue and login bindings using steps 8 and 9.
For recovery after restarting, follow the full restore procedure in step 11.

## 11. Upgrade or roll back

**Mini** — use the [upgrade script](deploy/upgrade.sh) for releases that can share the same H2 database and service configuration.
Review schema and configuration changes before proceeding.
If either release needs a migration or cannot read the other release’s data, stop and prepare a tested migration and recovery plan.
The script can switch back to the previous JAR but cannot undo database changes.

**Before switching**, review every owner’s Tailscale login in Wicket, including inactive owners who might be reactivated.
Even if `TIMESHEET_MOBILE_ENABLED=false` or `TIMESHEET_MOBILE_CLIENTS` restricted the catalogue, both settings are ignored by this release.
Clear any login that should lack full catalogue access or stop the upgrade if narrower access is essential.
Keep the original environment intact for the cold backup and automatic rollback.

Run as your SSH user from the deployment clone on `main`.
For the first upgrade to this release, check that `git status -sb` shows a clean `main` tracking `origin/main` and run `git pull --ff-only` before launching the script.
This loads the new confirmation prompt and the HTTPS support.
If the old script stops with “Expected the deployment clone on main tracking GitHub origin/main”, it stopped before pulling.
Once the fix is on GitHub, keep your existing HTTPS remote and run these commands from the clean deployment clone.

```bash
cd "$HOME/repos/github/danhaywood/timesheet-app"
git pull --ff-only && backend/deploy/upgrade.sh
```

If an older script pulls this release itself, activation stops before service shutdown with “Old upgrade prompt”.
Review bindings and rerun the command without sudo to reuse the staged release.

For subsequent upgrades the script pulls automatically.

```bash
cd "$HOME/repos/github/danhaywood/timesheet-app"
backend/deploy/upgrade.sh
```

To skip Maven test execution when building a new release, use this alternative.

```bash
backend/deploy/upgrade.sh --skip-tests
```

The flag applies only to the build.
The confirmation, cold backup, checksum verification, startup checks and automatic rollback still apply.
When reusing a staged JAR, neither command runs Maven, even if the original build skipped tests.

1. The script checks for a clean `main` tracking GitHub’s `origin/main`, runs `git pull --ff-only` and exits early if the release is already selected.
   If the pull fails, inspect the local branch and upstream before retrying.
2. It calls the [build script](deploy/build.sh) while the old service runs, or checks and reuses a previously staged JAR for the same commit.
   It uses sudo for staging and activation.
3. At the prompt, check the current and new release IDs, close editor tabs and pause writes.
   Press Enter to cancel without switching or answer `y` to proceed.
   Rerun the same command to resume after cancellation.
4. The script checks the installed unit, takes a cold backup under the maintenance lock, verifies the checksum and revision, then switches `/opt/timesheet/current` and starts the new release.
   Keep the printed backup path for recovery.
5. It waits up to two minutes for the editor link and HTTP 401 on anonymous GraphQL requests.
   A backup failure prevents the switch.
   If the new release fails to start or pass those checks, the script attempts to restart and check the previous release and exits with an error.

Inspect the service after any error.
If automatic rollback fails, keep writes paused and use the recovery instructions below.

```bash
readlink -f /opt/timesheet/current
sudo systemctl status timesheet.service --no-pager
sudo journalctl -u timesheet.service -n 60 --no-pager
```

Before resuming writes, check the loopback binding and private HTTPS route in steps 6 and 7.
Refresh cached editor tabs, sign in and verify an existing week and the expected mobile permissions.
After successful verification, use `sudoedit /etc/timesheet/access.env` to remove both obsolete mobile lines if present.
Keep `TIMESHEET_SERVE_ORIGIN` and retain the original backup for rollback.

### Updating older installations

If the installed unit differs, the script stops before taking the service down.
Review the differences and take a [manual backup](#10-back-up-and-prove-you-can-recover) before changing service files.
For a unit using `/usr/bin/java`, first complete the [SDKMAN prerequisites](#prerequisites-on-the-mini) and [service runtime setup](#prepare-the-service-runtime).
If the repository unit matches your installation requirements, install it and the current backup helper, then retry the upgrade.
The standalone helper shares a maintenance lock with upgrades and H2 resets.

```bash
sudo install -m 0644 backend/deploy/timesheet.service /etc/systemd/system/timesheet.service
sudo install -m 0755 backend/deploy/backup.sh /usr/local/sbin/timesheet-backup
sudo systemctl daemon-reload
```

### Manual rollback

For a later rollback with a compatible database, pause writes and set `SNAP` to the verified backup directory printed by the upgrade.
Check that the saved revision names the intended previous release and that no backup or reset is in progress.

```bash
SNAP=/var/backups/timesheet/REPLACE_WITH_PRINTED_DIRECTORY_NAME
OLD=$(sudo cat "$SNAP/revision")
printf 'Previous release %s\n' "$OLD"
```

```bash
[[ $OLD =~ ^[0-9a-f]{40}([0-9a-f]{24})?$ && -s /opt/timesheet/releases/$OLD/timesheet.jar ]] &&
    sudo systemctl stop timesheet.service &&
    sudo tar -xf "$SNAP/backup.tar" -C / etc/timesheet/access.env &&
    sudo ln -sfnT "/opt/timesheet/releases/$OLD" /opt/timesheet/current &&
    sudo systemctl start timesheet.service
```

Verify startup, the saved week and the previous release’s mobile restrictions again.

**Full recovery** replaces the active data with an earlier copy.
Any later edits need reconciliation.
Preserve the failed state first and use only a trusted, verified archive.
On a replacement mini, first complete steps 1–6 with a fresh database to recreate the service account, paths, unit and settings.
Leave Serve off until recovery is complete.
Copy the three saved files back to a private directory on the mini with scp and install them under a new root-only directory in `/var/backups/timesheet`.
Restore the saved password separately or generate a new one.
Adjust the saved private origin if the hostname has changed.

**Mini** — set `SNAP` to the directory containing `backup.tar`, `revision` and `SHA256SUMS`.
Use a fresh recovery directory and verify before stopping the service.

```bash
sudo bash -c 'cd "$1" && sha256sum -c SHA256SUMS' _ "$SNAP"
REC=$(sudo mktemp -d /var/backups/timesheet/recovery.XXXXXXXX)
sudo tar -xf "$SNAP/backup.tar" -C "$REC"
OLD=$(sudo cat "$SNAP/revision")
sudo ls -lh "$REC/opt/timesheet/releases/$OLD/timesheet.jar" "$REC/var/lib/timesheet/bookings.mv.db"
```

Stop if either file is absent or empty, or if a rehearsal override is still active.
Run the following function only when you are ready to restore.
It keeps the displaced data, release, service file and settings under `$REC`.
If any command fails, leave the service stopped and inspect the saved paths before proceeding.

```bash
recover_timesheet() (
    set -euo pipefail
    [[ $REC =~ ^/var/backups/timesheet/recovery[.][[:alnum:]]{8}$ ]]
    [[ $OLD =~ ^[0-9a-f]{40}([0-9a-f]{24})?$ ]]
    sudo test -s "$REC/var/lib/timesheet/bookings.mv.db"
    sudo test -s "$REC/opt/timesheet/releases/$OLD/timesheet.jar"
    sudo test ! -e /etc/systemd/system/timesheet.service.d/rehearsal.conf
    sudo systemctl stop timesheet.service
    sudo mkdir "$REC/displaced"
    sudo cp -a /etc/timesheet/access.env /etc/systemd/system/timesheet.service "$REC/displaced/"
    readlink -f /opt/timesheet/current | sudo tee "$REC/displaced/previous-release"
    if sudo test -d /var/lib/timesheet; then
        sudo mv /var/lib/timesheet "$REC/displaced/data"
    fi
    sudo cp -a "$REC/var/lib/timesheet" /var/lib/timesheet
    sudo chown -R timesheet:timesheet /var/lib/timesheet
    if sudo test -d "/opt/timesheet/releases/$OLD"; then
        sudo mv "/opt/timesheet/releases/$OLD" "$REC/displaced/release"
    fi
    sudo cp -a "$REC/opt/timesheet/releases/$OLD" /opt/timesheet/releases/
    sudo ln -sfnT "/opt/timesheet/releases/$OLD" /opt/timesheet/current
    sudo install -m 0644 "$REC/etc/systemd/system/timesheet.service" /etc/systemd/system/timesheet.service
    sudo install -m 0600 "$REC/etc/timesheet/access.env" /etc/timesheet/access.env
    sudo systemctl daemon-reload
)
recover_timesheet
```

Check the restored unit’s `ExecStart` path before starting.
If an older backup references `/usr/bin/java`, change that path to `/opt/timesheet/java/bin/java` with `sudoedit /etc/systemd/system/timesheet.service` and run `sudo systemctl daemon-reload`.
Review `sudoedit /etc/timesheet/access.env` before starting.
Confirm the current private origin and restrict HTTPS grants to the trusted operator’s Mac before starting.
For this release remove both retired mobile lines from the working copy.
For an older release keep its matching settings.
Run `sudo systemctl enable --now timesheet.service` and repeat steps 6 and 7 from the Mac.
Review all restored bindings in Wicket and clear unintended grants before reopening access to other devices.
Verify the saved week and permissions using steps 8 and 9.
Retain displaced files securely until the recovered bookings and any later edits have been reconciled.

## Troubleshooting

| Symptom | Checks |
| --- | --- |
| Upgrade reports Branch, Upstream, Origin or Checkout | Compare the expected and actual values with [step 1](#clone-main-from-github-once). Check `git status -sb`, `git branch -vv` and `git remote get-url origin` on the mini. If only tracking is missing and `origin/main` exists, run `git branch --set-upstream-to=origin/main main`. |
| Build stops or SSH drops | Check `free -h`, `df -h` and `sudo journalctl -k -g 'Out of memory'`. Reconnect and check the service and current release. For upgrades rerun [step 11](#11-upgrade-or-roll-back). For a first build resume [step 4](#4-build-and-stage-the-release). |
| Service restart loop | Inspect `sudo journalctl -u timesheet.service -b -n 100 --no-pager`. Check Java 21, the release link, credential file and origin. After fixing the cause run `sudo systemctl reset-failed timesheet.service` and restart. |
| Database appears empty | Stop writes. Check the production profile, data path, file size and any systemd overrides before creating new records. |
| Database locked | Look for a second Java process using the same file. Do not delete lock files while another process may be running. |
| Editor link missing | Check the executable includes `BOOT-INF/classes/static/timesheet/index.html` and was built with `-Peditor`. |
| Sign-in redirects repeatedly or Save returns 403 | Use the full private HTTPS origin. Compare it with Serve status and the configured origin. Clear stale cookies and sign in again. |
| No connection or certificate error | Check `tailscale status`, machine approval, key expiry, grants, DNS, Serve status and the Pixel’s active VPN. Never fall back to a public URL. |
| MyWeek returns 401 | Check the source device belongs to a user and the request goes through Serve. |
| MyWeek returns 403 | Check the private origin, exact Tailscale login on one active owner and the approved request without browser cookies or the Origin header. |
| Emergency isolation | Run `sudo systemctl stop timesheet.service` to stop the application. To withdraw only this dedicated Serve listener use `sudo tailscale serve --https=443 off` after checking for other routes. Leave SSH available. |
