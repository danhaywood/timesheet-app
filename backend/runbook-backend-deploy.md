# Run Timesheet on the Ubuntu Mac mini

Start here with an SSH login and sudo on the mini.
You will build from a copy of this repository, run a single systemd service and reach it from your Mac and Pixel over private HTTPS.
The mini builds the latest commit on GitHub’s `main` branch using your existing GitHub SSH credentials.
Make sure the intended release has been merged into `main` and pushed to GitHub before installing or upgrading.
Allow outbound Internet access for Ubuntu packages, build dependencies and Tailscale.
You will need a browser and permission to administer your Tailscale network (tailnet).
If starting from scratch, create your own tailnet during step 2.

| Where | What runs there |
| --- | --- |
| Mac | Repository checkout, SSH client, Tailscale and browser |
| Ubuntu Mac mini | Tailscale Serve on private HTTPS port 443 → Spring Boot on 127.0.0.1 port 8080 → local H2 file |
| Pixel | Tailscale and a browser for the rehearsal, with native Android preview planned for 24c.7 |

**Stop before enabling mobile reads if the mini runs untrusted local software.**
Any process able to call the loopback listener can supply an identity header.
Only use the mobile feature on a trusted machine with Serve as its sole ingress.
You can finish through [browser verification](#8-create-the-first-week) and leave mobile access off.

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

Install the Ubuntu utilities, including the tools SDKMAN needs.

```bash
sudo apt-get update
sudo apt-get install -y git ca-certificates curl less openssl python3 zip unzip
```

Use [SDKMAN](https://sdkman.io/install/) as your SSH user.
If `sdk version` already works, skip the installer.

```bash
curl -fsSL https://get.sdkman.io | bash
source "$HOME/.sdkman/bin/sdkman-init.sh"
sdk version
```

Use [SDKMAN’s version lists](https://sdkman.io/usage/) to choose a current Temurin JDK 21 identifier ending in `-tem` and a stable Maven 3.9.x version.
Press `q` to leave each list.
If both are already your defaults, skip to the version checks.

```bash
sdk list java
sdk list maven
```

Enter the two identifiers when prompted.
Skip the corresponding install command for a version you already have.

```bash
read -rp 'Temurin JDK 21 identifier> ' JDK
read -rp 'Maven 3.9.x version> ' MVN
sdk install java "$JDK"
sdk install maven "$MVN"
sdk default java "$JDK"
sdk default maven "$MVN"
sdk use java "$JDK"
sdk use maven "$MVN"
```

Verify that both Java and Maven report Java 21.
SDKMAN loads the defaults in subsequent SSH sessions.

```bash
java -version
mvn -version
```

### Prepare the service runtime

The systemd service runs as `timesheet` with `ProtectHome=yes`, so it cannot use the JDK inside your home directory.
Copy the selected SDKMAN JDK once into a root-owned directory and point the service at it.
Maven stays in your SSH account.

```bash
JDK_DIR=$(readlink -f "$SDKMAN_DIR/candidates/java/current")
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
```

Repeat this runtime step when you update Java through SDKMAN.
Restart an existing service during a maintenance window to pick up the new JDK.
Application upgrades reuse this runtime.
On a replacement host, prepare it again before restoring a backup.

### Clone main from GitHub once

Clone as your SSH user so Git uses your existing credentials.

If `~/repos/github/danhaywood/timesheet-app` is already your deployment clone, skip the clone command and use the [upgrade commands](#11-upgrade-or-roll-back) to bring it up to date.
Keep this checkout dedicated to deployment.

```bash
mkdir -p "$HOME/repos/github/danhaywood"
git clone --branch main git@github.com:danhaywood/timesheet-app.git "$HOME/repos/github/danhaywood/timesheet-app"
```

Check the repository and release before continuing.

```bash
cd "$HOME/repos/github/danhaywood/timesheet-app"
git remote get-url origin
git status -sb
git log -1 --oneline
ls backend/deploy web/gradlew
```

Expect `git@github.com:danhaywood/timesheet-app.git`, a clean `main...origin/main` and the intended release commit.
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

**Mini** — obtain the exact origin for the browser protection check.

```bash
FQDN=$(tailscale status --json | python3 -c 'import json,sys; print(json.load(sys.stdin)["Self"]["DNSName"].rstrip("."))')
ORIGIN="https://$FQDN"
printf 'ORIGIN=%s\n' "$ORIGIN"
```

Expect a full name like `https://mini.example.ts.net` without a path or trailing slash.
Keep the printed assignment for the Mac.
If the name is empty, check MagicDNS and enrolment before continuing.

## 4. Build and stage the release

**Mini** — build as your SSH user, never with sudo.
The first build downloads Maven, Gradle and Kotlin dependencies.
The web wrapper downloads Gradle automatically.
The Kotlin build uses a Gradle heap of up to 3 GiB, so check available memory if the build is killed.

```bash
SRC="$HOME/repos/github/danhaywood/timesheet-app"
cd "$SRC"
REV=$(git rev-parse HEAD)
git status -sb
git log -1 --oneline
```

Confirm the checkout is clean and on `main` at the intended `origin/main` commit before building.
The full commit ID in `$REV` names the installed release directory.

```bash
mvn -B -f backend/pom.xml -Peditor clean verify
```

Wait for Maven to print `BUILD SUCCESS`.
The `editor` profile includes the Compose Web distribution in the executable.
Use the executable ending in `-exec.jar`.
Do not select the demo profile.

```bash
stage_release() {
    local jars=("$SRC"/backend/webapp/target/*-exec.jar)
    [[ $REV =~ ^[0-9a-f]{40}([0-9a-f]{24})?$ && ${#jars[@]} == 1 && -s ${jars[0]} ]] || return 1
    [[ $(git -C "$SRC" rev-parse HEAD) == "$REV" ]] || return 1
    unzip -tq "${jars[0]}" || return 1
    unzip -p "${jars[0]}" BOOT-INF/classes/static/timesheet/index.html >/dev/null || return 1
    sudo install -d -m 0755 /opt/timesheet/releases || return 1
    sudo mkdir -m 0755 "/opt/timesheet/releases/$REV" || return 1
    sudo install -m 0644 "${jars[0]}" "/opt/timesheet/releases/$REV/timesheet.jar" || return 1
    sha256sum "${jars[0]}" "/opt/timesheet/releases/$REV/timesheet.jar"
}
stage_release
```

The two hashes must match.
Staging refuses to reuse a release directory.
For an upgrade, return to [step 11](#11-upgrade-or-roll-back) now.

## 5. Install the service and set its password

**Mini, first installation only** — check that `getent passwd timesheet` and `getent group timesheet` return no existing identities.
Create a dedicated account and point the service at this release.

```bash
sudo useradd --system --user-group --home-dir /var/lib/timesheet --no-create-home --shell /usr/sbin/nologin timesheet
sudo -u timesheet /opt/timesheet/java/bin/java -version
sudo ln -s "/opt/timesheet/releases/$REV" /opt/timesheet/current
sudo install -d -m 0700 /etc/timesheet
sudo install -m 0644 "$SRC/backend/deploy/timesheet.service" /etc/systemd/system/timesheet.service
sudo install -m 0755 "$SRC/backend/deploy/backup.sh" /usr/local/sbin/timesheet-backup
sudo systemd-analyze verify /etc/systemd/system/timesheet.service
```

The [unit](deploy/timesheet.service) lets systemd create the private writable data directory.
It runs the production profile with an embedded H2 database at `/var/lib/timesheet/bookings.mv.db`.
The configured path omits the file extension.
Use a fresh database for this version.
An older fixture database needs its matching executable and schema.

Generate a random Wicket password once.
The command refuses to overwrite an existing credential.
Run the display command in a private terminal, save the value as user `owner` in your password manager and protect the terminal scrollback.

```bash
sudo bash -c 'set -euo pipefail; set -C; umask 077; openssl rand -hex 24 | tr -d "\n" > /etc/timesheet/owner-password'
sudo cat /etc/timesheet/owner-password
printf '\n'
```

[systemd credentials](https://manpages.ubuntu.com/manpages/noble/man5/systemd.exec.5.html) deliver the file to [Spring’s configuration tree](https://docs.spring.io/spring-boot/reference/features/external-config.html) as `timesheet.password`.
The password stays out of command arguments and the service environment.
Keep a separate recoverable copy because backups omit the password.

Check `printf '%s\n' "$ORIGIN"` still displays the full private URL from step 3.
Set up browser-only access first.

```bash
sudo tee /etc/timesheet/access.env >/dev/null <<EOF_CONFIG
TIMESHEET_SERVE_ORIGIN=$ORIGIN
TIMESHEET_MOBILE_ENABLED=false
TIMESHEET_MOBILE_CLIENTS='["DSP"]'
EOF_CONFIG
sudo chmod 0600 /etc/timesheet/access.env
sudo systemctl daemon-reload
sudo systemctl enable --now timesheet.service
sudo journalctl -u timesheet.service -n 40 -f
```

Wait for `Started TimesheetApplication` and use Ctrl+C to leave the log view.
The service remains running.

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

Expect an active service, only `127.0.0.1:8080`, a nonempty database file, an editor link and HTTP 401.
If the listener shows `0.0.0.0`, `*` or `[::]`, stop the service and investigate overrides before continuing.

**Mac** — replace the example LAN address with the mini’s actual LAN address.
Both connections must fail without an HTTP response, even a 401.
Also check the router for port forwarding and public IPv6 exposure.
From outside the LAN with Tailscale disconnected verify the application cannot be reached on the mini’s public route on ports 443 or 8080.

```sh
curl --connect-timeout 4 http://192.168.1.25:8080/
curl --connect-timeout 4 http://100.69.13.119:8080/
```

## 7. Publish private HTTPS and verify the boundary

**Mini** — check again that the private HTTPS root is free.
Use [Serve](https://tailscale.com/docs/reference/tailscale-cli/serve) in background mode so the route survives terminal closure and reboot.

```bash
sudo tailscale serve status
sudo tailscale serve --bg http://127.0.0.1:8080
sudo tailscale serve status
sudo tailscale funnel status
```

Follow the approval link if prompted.
Confirm that the private HTTPS URL matches `$ORIGIN` exactly and proxies the root path to `http://127.0.0.1:8080`.
There must be no public Funnel route.
Allow time for the first certificate to issue.

**Mac** — paste the real `ORIGIN=...` from step 3.
Keep this shell for step 9.
The helper uses the repository’s [generated request](../contract/graphql/samples/mobile.apollo.json) for Monday 14 December 2026.

```sh
curl -fsS "$ORIGIN/" | grep 'href="/timesheet/index.html"'
curl -sS -D - -o /dev/null "$ORIGIN/wicket/"
my_week() {
    curl -sS -i --connect-timeout 10 \
      -H 'Content-Type: application/json' -H 'X-Timesheet-Mobile: 1' \
      --data-binary @contract/graphql/samples/mobile.apollo.json "$@" "$ORIGIN/graphql"
}
my_week
```

Expect the editor link, a Wicket sign-in redirect on the same private HTTPS hostname and HTTP 403 for mobile.
Never use `curl -k`.
Both the MacBook and Pixel have HTTPS access.
If another tailnet device is available, verify it cannot open the site.

## 8. Create the first week

**Mac browser** — open the private origin, choose **Wicket administration** and sign in as `owner` with the saved password.
Choose Europe/London if prompted.
A fresh production instance contains no owners, clients or activities.
Use disposable rehearsal data until you are satisfied with the recovery test.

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

## 9. Enable the private weekly read

**Mini** — edit the existing file with `sudoedit /etc/timesheet/access.env`.
Keep the private origin unchanged.
Set the following two lines only after the browser and isolation checks pass.

```sh
TIMESHEET_MOBILE_ENABLED=true
TIMESHEET_MOBILE_CLIENTS='["DSP"]'
```

The client setting is a JSON array of immutable codes.
For example, use `'["DSP","ECP","HAL","HOME"]'` only if all four exist and you want all four catalogues.
Each permitted client includes inactive projects and shared ticket details.
Changing the totals preference has no effect on permissions.
An empty list, duplicate or unknown code denies the entire read.
Restart after editing this file.

```bash
sudo systemctl restart timesheet.service
sudo journalctl -u timesheet.service -n 30 -f
```

**Mac** — wait for startup, then use the helper from step 7.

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
5. Clear Dan’s Tailscale login, verify 403, then restore it.
   Signing out of Wicket leaves this mobile grant unchanged.

**Pixel** — turn off Wi-Fi, leave Tailscale connected and open the private URL over cellular.
Expect Wicket sign-in for browser access.
Disconnect Tailscale and verify that refreshing a private page cannot reach the service, then reconnect.
The native Android preview is separate work.
The eventual Android client should send only the private HTTPS request with the mobile marker, without Wicket cookies or identity headers.
A local disconnect should clear the preview and preserve offline work and bound server references.

**If a device is lost**, remove it in the Tailscale admin console.
Remove its host alias and corresponding grants and tests from the policy before reusing the address.
Both the Pixel and MacBook can request the same mobile week because both have HTTPS access and present the same Tailscale login.
Clear the owner binding before changing or reassigning the email.
To suspend mobile access for everyone, set `TIMESHEET_MOBILE_ENABLED=false` and restart the service.
Keep Serve and the private origin for browser access.

## 10. Back up and prove you can recover

**Mini** — close editor tabs and arrange a brief pause in writes.
The [backup helper](deploy/backup.sh) requires a running service and the verified directory layout.
It stops the service, copies the entire closed H2 directory, release, unit and settings, then starts the service again.
It leaves the password and Tailscale credentials out.
Run it before each upgrade and regularly while recording real work.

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

## 11. Upgrade or roll back

**Mini** — keep the existing SSH session and a maintenance window until checks pass.

Check the deployment clone before pulling.

```bash
cd "$HOME/repos/github/danhaywood/timesheet-app"
git status -sb
git remote get-url origin
```

Expect a clean `main` tracking `origin/main` from `git@github.com:danhaywood/timesheet-app.git`.
Stop if you see local changes, local commits or a different branch.

```bash
git pull --ff-only
git log -1 --oneline
readlink -f /opt/timesheet/current
```

If Git refuses to fast-forward, stop and investigate the divergence before deploying.
The running service still uses the previously installed JAR.
If the current release directory already ends in the full ID from `git rev-parse HEAD`, that commit is already deployed.

1. Build and stage the updated checkout using [step 4](#4-build-and-stage-the-release).
   Leave the old service running during the build.
2. Review schema changes, the unit, the backup helper and the configuration before switching.
   If the installed unit still uses `/usr/bin/java`, complete the [SDKMAN prerequisites](#prerequisites-on-the-mini) and [service runtime setup](#prepare-the-service-runtime) before switching.
   After taking the backup in step 3 below, install the reviewed unit with `sudo install -m 0644 "$SRC/backend/deploy/timesheet.service" /etc/systemd/system/timesheet.service` and run `sudo systemctl daemon-reload`.
   If you installed the earlier backup helper that accepts only 40-character IDs, update it before switching to a 64-character release.
   Run `sudo install -m 0755 "$SRC/backend/deploy/backup.sh" /usr/local/sbin/timesheet-backup` after reviewing the script.
   The following switch assumes a compatible database and a working service configuration.
   Table creation does not migrate old columns.
   Stop here if a release requires a migration without a tested migration and recovery plan.
3. Pause writes, take and verify a cold backup as in step 10 and set `SNAP` to its directory.
   Run the switch only when `REV` identifies the staged release.

```bash
OLD=$(sudo cat "$SNAP/revision")
printf 'Previous %s, next %s\n' "$OLD" "$REV"
readlink -f /opt/timesheet/current
switch_release() {
    [[ $1 =~ ^[0-9a-f]{40}([0-9a-f]{24})?$ && -s /opt/timesheet/releases/$1/timesheet.jar ]] || return 1
    sudo systemctl stop timesheet.service &&
    sudo ln -sfnT "/opt/timesheet/releases/$1" /opt/timesheet/current &&
    sudo systemctl start timesheet.service
}
switch_release "$REV"
sudo journalctl -u timesheet.service -n 40 -f
```

Repeat steps 6–9 with an existing booking before accepting writes.
Refresh cached editor tabs.
For a failed binary-only update with a compatible, unchanged database, run `switch_release "$OLD"` and verify again.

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
Confirm the current private origin and disable mobile reads until you recheck restored owner bindings and client codes.
Run `sudo systemctl enable --now timesheet.service`, then repeat steps 6–9.
Retain displaced files securely until the recovered bookings and any later edits have been reconciled.

## Troubleshooting

| Symptom | Checks |
| --- | --- |
| Build stops or SSH drops | Check `free -h`, `df -h` and `sudo journalctl -k -g 'Out of memory'`. Reconnect and repeat [step 4](#4-build-and-stage-the-release) from the start to restore `SRC` and `REV` before staging. |
| Service restart loop | Inspect `sudo journalctl -u timesheet.service -b -n 100 --no-pager`. Check Java 21, the release link, credential file and origin. After fixing the cause run `sudo systemctl reset-failed timesheet.service` and restart. |
| Database appears empty | Stop writes. Check the production profile, data path, file size and any systemd overrides before creating new records. |
| Database locked | Look for a second Java process using the same file. Do not delete lock files while another process may be running. |
| Editor link missing | Check the executable includes `BOOT-INF/classes/static/timesheet/index.html` and was built with `-Peditor`. |
| Sign-in redirects repeatedly or Save returns 403 | Use the full private HTTPS origin. Compare it with Serve status and the configured origin. Clear stale cookies and sign in again. |
| No connection or certificate error | Check `tailscale status`, machine approval, key expiry, grants, DNS, Serve status and the Pixel’s active VPN. Never fall back to a public URL. |
| MyWeek returns 401 | Check the source device belongs to a user and the request goes through Serve. |
| MyWeek returns 403 | Check the enable flag, exact login, active owner, client codes and request body. Remove browser cookies and the browser Origin header. |
| Emergency isolation | Run `sudo systemctl stop timesheet.service` to stop the application. To withdraw only this dedicated Serve listener use `sudo tailscale serve --https=443 off` after checking for other routes. Leave SSH available. |
