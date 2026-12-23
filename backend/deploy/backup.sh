#!/usr/bin/env bash
# Cold snapshot of this installation. Passwords are kept separately.
set -euo pipefail
umask 077

if (( EUID != 0 || $# != 0 )); then
    echo "Run sudo /usr/local/sbin/timesheet-backup with no arguments" >&2
    exit 2
fi

exec 9>/run/timesheet-maintenance.lock
flock -n 9 || { echo "Another backup or reset is running." >&2; exit 1; }
cd /
if [[ -e etc/systemd/system/timesheet.service.d/rehearsal.conf ]]; then
    echo "Finish the restore rehearsal before backing up production" >&2
    exit 1
fi
systemctl is-active --quiet timesheet.service || {
    echo "Expected a running timesheet.service" >&2
    exit 1
}
test -s var/lib/timesheet/bookings.mv.db || {
    echo "No production database found" >&2
    exit 1
}
release=$(readlink -f opt/timesheet/current)
[[ $release =~ ^/opt/timesheet/releases/[0-9a-f]{40}([0-9a-f]{24})?$ ]] || {
    echo "Unexpected release directory" >&2
    exit 1
}
test -s "$release/timesheet.jar"
install -d -m 0700 /var/backups/timesheet
snapshot=$(mktemp -d "/var/backups/timesheet/$(date -u +%Y%m%dT%H%M%SZ)-XXXXXX")
printf '%s\n' "${release##*/}" > "$snapshot/revision"

# Restart on an archive error too. Never publish a partial snapshot.
systemctl stop timesheet.service
trap 'systemctl start timesheet.service' EXIT
tar -cf "$snapshot/partial" var/lib/timesheet "${release#/}" \
    etc/timesheet/access.env etc/systemd/system/timesheet.service
systemctl start timesheet.service
trap - EXIT
cd "$snapshot"
tar -tf partial >/dev/null
mv partial backup.tar
sha256sum backup.tar > SHA256SUMS
echo "$snapshot"
