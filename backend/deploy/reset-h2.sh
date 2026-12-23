#!/usr/bin/env bash
# Remove only the live H2 database. Keep a recoverable copy and leave the service stopped.
set -euo pipefail
die() { echo "$*" >&2; exit 1; }
(( EUID == 0 && $# == 0 )) || die "Run sudo backend/deploy/reset-h2.sh with no arguments."
[[ -t 0 && -t 1 ]] || die "An interactive terminal is required."
db=/var/lib/timesheet/bookings.mv.db
unit=timesheet.service
command -v fuser >/dev/null || die "Install psmisc to check for open database files."
exec 9>/run/timesheet-maintenance.lock
flock -n 9 || die "Another backup or reset is running."
[[ ! -e /etc/systemd/system/timesheet.service.d/rehearsal.conf ]] || die "Finish the restore rehearsal first."
systemctl show "$unit" -p Environment --value | tr ' ' '\n' |
    grep -Fx 'TIMESHEET_DATABASE=/var/lib/timesheet/bookings' >/dev/null ||
    die "Unexpected database configuration."
[[ -f $db && -s $db && $(realpath "$db") == "$db" ]] || die "Expected a regular database at $db."
echo "Host: $(hostname)"
ls -lh "$db"
echo "This stops Timesheet and removes ALL owners, bookings, bindings and receipts from the live database."
echo "The next start creates an empty database. Keep a verified backup before proceeding."
read -r -p "Stop the service and reset this database? [y/N] " answer
[[ $answer == y || $answer == Y ]] || die "Cancelled."
read -r -p "Type RESET bookings.mv.db to confirm: " answer
[[ $answer == 'RESET bookings.mv.db' ]] || die "Cancelled."

systemctl stop "$unit"
[[ $(systemctl show "$unit" -p ActiveState --value) == inactive ]] || die "Service did not stop."
if fuser -s "$db"; then
    die "The database is still open. Leaving the service stopped."
fi
[[ -f $db && -s $db && $(realpath "$db") == "$db" ]] || die "Database path changed."
install -d -m 0700 /var/backups/timesheet
saved=$(mktemp -d /var/backups/timesheet/reset.XXXXXXXX)
mv "$db" "$saved/bookings.mv.db"
echo "Saved the previous database in $saved. Service remains stopped."
echo "For a fresh database run sudo systemctl start timesheet.service"
