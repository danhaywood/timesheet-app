#!/usr/bin/env bash
# Shared by the installer, upgrade and recovery commands. Run under set -euo pipefail.
maintenance_lock() {
    umask 077
    exec 9>/run/timesheet-maintenance.lock
    flock -n 9 || { echo "Another maintenance operation is running." >&2; exit 1; }
    local overrides=/etc/systemd/system/timesheet.service.d
    [[ ! -L $overrides && ( ! -e $overrides || -z $(find "$overrides" -mindepth 1 -print -quit) ) ]] || {
        echo "Inspect service overrides before maintenance." >&2; exit 1;
    }
}

database_name() {
    # Never evaluate the environment file as shell code.
    [[ $(wc -l < "$1") == 2 ]] &&
        grep -Eq '^TIMESHEET_SERVE_ORIGIN=https://[a-z0-9.-]+\.ts\.net$' "$1" &&
        grep -Ex 'TIMESHEET_PG_DATABASE=timesheet(_[a-z0-9]+)*' "$1" | cut -d= -f2
}

app_sql() {
    PGPASSWORD=$(cat /etc/timesheet-postgresql.password) \
        psql -XAtqw -v ON_ERROR_STOP=1 -h 127.0.0.1 -p 5432 -U timesheet -d "$1" -c "$2"
}

check_store() {
    [[ $(app_sql "$1" "SELECT current_database() FROM public.startup_fixture
        WHERE name='reference-v1' AND current_schema()='public'
        AND EXISTS (SELECT FROM public.flyway_schema_history WHERE success AND version IS NOT NULL)
        AND NOT EXISTS (SELECT FROM public.flyway_schema_history WHERE NOT success)
        AND NOT EXISTS (SELECT FROM pg_tables WHERE schemaname='public' AND tableowner <> 'timesheet')") == "$1" ]] ||
        { echo "Check PostgreSQL database, history, ownership and fixture." >&2; exit 1; }
}

bundle=(database.dump timesheet.jar revision timesheet.service access.env)
verify_bundle() {
    sha256sum -c --strict SHA256SUMS
    sha256sum "${bundle[@]}" | cmp - SHA256SUMS
    pg_restore --list < database.dump | grep 'TABLE DATA public startup_fixture ' >/dev/null
    [[ $(cat revision) =~ ^[0-9a-f]{40}([0-9a-f]{24})?$ ]]
    database_name access.env >/dev/null
}

cold_snapshot() {
    maintenance_lock
    systemctl is-active --quiet timesheet.service
    release=$(readlink -f /opt/timesheet/current)
    [[ $release =~ ^/opt/timesheet/releases/[0-9a-f]{40}([0-9a-f]{24})?$ && -s $release/timesheet.jar ]]
    if [[ $# == 1 && $release != "$1" ]]; then
        echo "The running release changed during the build." >&2
        exit 1
    fi
    database=$(database_name /etc/timesheet/access.env)
    # Refuse a changed EnvironmentFile until the running service agrees with it.
    pid=$(systemctl show timesheet.service -p MainPID --value)
    grep -zxF "TIMESHEET_PG_DATABASE=$database" "/proc/$pid/environ" >/dev/null
    check_store "$database"
    install -d -m 0700 /var/backups/timesheet
    snapshot=$(mktemp -d "/var/backups/timesheet/$(date -u +%Y%m%dT%H%M%SZ)-XXXXXX")
    cd "$snapshot"
    printf '%s\n' "${release##*/}" > revision
    cp "$release/timesheet.jar" /etc/timesheet/access.env /etc/systemd/system/timesheet.service .
    systemctl stop timesheet.service
    trap 'systemctl start timesheet.service' EXIT
    runuser -u postgres -- pg_dump -h /var/run/postgresql -p 5432 -Fc "$database" > database.dump
    sha256sum "${bundle[@]}" > SHA256SUMS
    verify_bundle
    cmp timesheet.jar "$release/timesheet.jar"
    [[ $(cat revision) == "${release##*/}" ]]
}

if [[ ${BASH_SOURCE[0]} == "$0" ]]; then
    set -euo pipefail
    (( EUID == 0 && $# == 0 )) || { echo "Run sudo /usr/local/sbin/timesheet-backup" >&2; exit 2; }
    cold_snapshot
    systemctl start timesheet.service
    trap - EXIT
    echo "$snapshot"
fi
