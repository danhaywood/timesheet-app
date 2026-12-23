#!/usr/bin/env bash
# Shared with upgrade.sh. Keep the maintenance lock and service stopped
# until the caller starts the chosen release. Passwords are kept separately.
cold_snapshot() {
    umask 077
    exec 9>/run/timesheet-maintenance.lock
    flock -n 9 || { echo "Another maintenance operation is running." >&2; exit 1; }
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
    if [[ $# == 1 && $release != "$1" ]]; then
        echo "The running release changed during the build." >&2
        exit 1
    fi
    test -s "$release/timesheet.jar"
    install -d -m 0700 /var/backups/timesheet
    snapshot=$(mktemp -d "/var/backups/timesheet/$(date -u +%Y%m%dT%H%M%SZ)-XXXXXX")
    printf '%s\n' "${release##*/}" > "$snapshot/revision"

    systemctl stop timesheet.service
    trap 'systemctl start timesheet.service' EXIT
    tar -cf "$snapshot/partial" var/lib/timesheet "${release#/}" \
        etc/timesheet/access.env etc/systemd/system/timesheet.service
    cd "$snapshot"
    tar -tf partial >/dev/null
    mv partial backup.tar
    sha256sum backup.tar > SHA256SUMS
}

if [[ ${BASH_SOURCE[0]} == "$0" ]]; then
    set -euo pipefail
    if (( EUID != 0 || $# != 0 )); then
        echo "Run sudo /usr/local/sbin/timesheet-backup with no arguments" >&2
        exit 2
    fi
    cold_snapshot
    systemctl start timesheet.service
    trap - EXIT
    echo "$snapshot"
fi
