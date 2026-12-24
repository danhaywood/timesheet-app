#!/usr/bin/env bash
# Restore only trusted, root-owned snapshots. Leave private access paused during verification.
set -euo pipefail
die() { echo "$*" >&2; exit 1; }
[[ $EUID == 0 && $# == 2 && $2 =~ ^timesheet_restore_[a-z0-9]{1,40}$ ]] ||
    die "Usage: sudo backend/deploy/restore.sh /var/backups/timesheet/SNAPSHOT timesheet_restore_NAME"
source "$(dirname "$0")/backup.sh"
maintenance_lock
[[ $(realpath "$1") =~ ^/var/backups/timesheet/[A-Za-z0-9-]+$ && $(stat -Lc %u:%a "$1") == 0:700 ]] ||
    die "Expected a private root-owned Timesheet backup."
cd "$1"
verify_bundle
target=$2
[[ $target != "$(database_name /etc/timesheet/access.env)" && $target != "$(database_name access.env)" ]]
[[ -s /etc/timesheet/owner-password && -s /etc/timesheet-postgresql.password ]]
release=/opt/timesheet/releases/$(cat revision)
if [[ -e $release ]]; then
    cmp timesheet.jar "$release/timesheet.jar"
else
    install -d -m 0755 "$release"
    install -m 0644 timesheet.jar "$release/"
fi
systemctl stop timesheet.service
# createdb refuses reuse, even if the requested database is empty.
runuser -u postgres -- createdb -h /var/run/postgresql -p 5432 -T template0 "$target"
runuser -u postgres -- psql -X -v ON_ERROR_STOP=1 -p 5432 -d postgres \
    -c "REVOKE ALL ON DATABASE $target FROM PUBLIC" -c "GRANT CONNECT ON DATABASE $target TO timesheet"
runuser -u postgres -- pg_restore -h /var/run/postgresql -p 5432 -e -1 -d "$target" < database.dump
check_store "$target"
install -m 0644 timesheet.service /etc/systemd/system/
sed "s/^TIMESHEET_PG_DATABASE=.*/TIMESHEET_PG_DATABASE=$target/" access.env > /etc/timesheet/access.env
ln -sfnT "$release" /opt/timesheet/current
systemctl daemon-reload
echo "Selected $target and $release. Service stopped. Verify using runbook step 10."
