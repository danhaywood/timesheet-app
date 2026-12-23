#!/usr/bin/env bash
# First installation only. Never replace an existing service or credentials.
set -euo pipefail
die() { echo "$*" >&2; exit 1; }
(( EUID == 0 && $# == 2 )) || die 'Run sudo backend/deploy/install-service.sh "$REV" "$ORIGIN"'
[[ $1 =~ ^[0-9a-f]{40}([0-9a-f]{24})?$ ]] || die "Expected a full Git commit ID."
[[ $2 =~ ^https://[a-z0-9-]+[.][a-z0-9.-]+[.]ts[.]net$ ]] || die "Expected the private HTTPS origin from step 3."
cd "$(dirname "$0")"
release="/opt/timesheet/releases/$1"
unit=/etc/systemd/system/timesheet.service
[[ -f $release/timesheet.jar && -s $release/timesheet.jar ]] ||
    die "Missing or empty $release/timesheet.jar. Check the Staged revision from step 4."
for file in backup.sh timesheet.service; do
    [[ -f $file && -s $file ]] || die "Missing or empty $PWD/$file. Check the deployment checkout."
done
for path in /opt/timesheet/current /etc/timesheet /var/lib/timesheet "$unit" "$unit.d" /usr/local/sbin/timesheet-backup; do
    [[ ! -e $path && ! -L $path ]] || die "Already exists: $path. Inspect the installation before continuing."
done
if getent passwd timesheet || getent group timesheet; then
    die "The timesheet account or group already exists."
fi
systemd-analyze verify "$PWD/timesheet.service"
useradd --system --user-group --home-dir /var/lib/timesheet --no-create-home --shell /usr/sbin/nologin timesheet
runuser -u timesheet -- /opt/timesheet/java/bin/java -version
ln -s "$release" /opt/timesheet/current
install -m 0644 timesheet.service "$unit"
install -m 0755 backup.sh /usr/local/sbin/timesheet-backup
install -d -m 0700 /etc/timesheet
umask 077
set -C
openssl rand -hex 24 | tr -d '\n' > /etc/timesheet/owner-password
cat > /etc/timesheet/access.env <<CONFIG
TIMESHEET_SERVE_ORIGIN=$2
TIMESHEET_MOBILE_ENABLED=false
TIMESHEET_MOBILE_CLIENTS='["DSP"]'
CONFIG
systemctl daemon-reload
systemctl enable --now timesheet.service
echo "Startup requested. Check the journal and save the owner password as described in step 5."
