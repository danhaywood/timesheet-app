#!/usr/bin/env bash
# First PostgreSQL installation, including a disposable H2 rehearsal.
set -euo pipefail
die() { echo "$*" >&2; exit 1; }
[[ $EUID == 0 && ( $# == 0 || ( $# == 1 && $1 == --replace-h2 ) ) ]] ||
    die "Usage: sudo backend/deploy/install-service.sh [--replace-h2]"
cd "$(dirname "$0")"
# Read the checkout as its owner, without relying on sudo's Git ownership rules.
rev=$(runuser -u "${SUDO_USER:-root}" -- git rev-parse --verify 'HEAD^{commit}') ||
    die "Cannot determine the checked-out release. Run the installer from the deployment clone."
[[ $rev =~ ^[0-9a-f]{40}([0-9a-f]{24})?$ ]] || die "Unexpected Git commit ID."
release="/opt/timesheet/releases/$rev"
echo "Installing checkout $rev"
unit=/etc/systemd/system/timesheet.service
[[ -f $release/timesheet.jar && -s $release/timesheet.jar ]] ||
    die "Missing or empty $release/timesheet.jar. Check the Staged revision from step 4."
for file in backup.sh timesheet.service; do
    [[ -f $file && -s $file ]] || die "Missing or empty $PWD/$file. Check the deployment checkout."
done
source ./backup.sh
maintenance_lock
python3 check_migrations.py "$release/timesheet.jar"
[[ -s /etc/timesheet-postgresql.password && $(stat -c %u:%a /etc/timesheet-postgresql.password) == 0:600 ]] ||
    die "Expected the private PostgreSQL credential from step 5."
empty_target() {
    [[ $(app_sql timesheet "SELECT current_database() FROM pg_roles WHERE rolname=current_user
        AND current_schema()='public' AND NOT rolsuper AND NOT rolcreatedb AND NOT rolcreaterole
        AND has_schema_privilege('public','CREATE')
        AND NOT EXISTS (SELECT FROM pg_class WHERE relnamespace='public'::regnamespace)
        AND NOT EXISTS (SELECT FROM pg_proc WHERE pronamespace='public'::regnamespace)
        AND NOT EXISTS (SELECT FROM pg_type WHERE typnamespace='public'::regnamespace)") == timesheet ]] ||
        die "Inspect the PostgreSQL destination. Expected an empty public schema and restricted login."
}
empty_target
if (( $# == 0 )); then
    for path in /opt/timesheet/current /etc/timesheet /var/lib/timesheet "$unit" /usr/local/sbin/timesheet-backup; do
        [[ ! -e $path && ! -L $path ]] || die "Already exists: $path. Inspect the installation before continuing."
    done
    if getent passwd timesheet || getent group timesheet; then
        die "The timesheet account or group already exists."
    fi
fi
java=/opt/timesheet/java/bin/java
[[ -x $java ]] || die "Missing or non-executable $java. Complete 'Prepare the service runtime' in step 1, then retry step 5."
if ! (cd / && runuser -u nobody -- "$java" -version 2>&1) | grep -E 'version "21[."]' >/dev/null; then
    die "Expected Java 21 accessible to the service at $java. Check the runtime and directory permissions in step 1."
fi
origin=$(./tailscale-origin.sh)
echo "Private origin: $origin"
systemd-analyze verify "$PWD/timesheet.service"
if (( $# )); then
    db=/var/lib/timesheet/bookings.mv.db
    [[ -t 0 && $(hostname) == dans-mac-mini-ubuntu && -s /etc/timesheet/owner-password &&
       -L /opt/timesheet/current && -f $db && -s $db && $(realpath "$db") == "$db" ]] ||
        die "Expected the mini's installed H2 rehearsal and an interactive terminal."
    systemctl show timesheet.service -p Environment --value | tr ' ' '\n' |
        grep -Fx 'TIMESHEET_DATABASE=/var/lib/timesheet/bookings' >/dev/null || die "Unexpected service database."
    grep -Fxq "TIMESHEET_SERVE_ORIGIN=$origin" /etc/timesheet/access.env || die "Unexpected Serve origin."
    command -v fuser >/dev/null || die "Install psmisc first."
    echo "This permanently discards all rehearsal data. No H2 backup or conversion."
    confirm="DISCARD $(hostname) $db"
    read -r -p "Type $confirm to continue: " answer
    [[ $answer == "$confirm" ]] || die "Cancelled."
    systemctl stop timesheet.service
    [[ $(systemctl show timesheet.service -p ActiveState --value) == inactive ]] || die "Service still running."
    empty_target
    if fuser -s "$db"; then die "H2 file still open."; fi
    [[ -f $db && -s $db && $(realpath "$db") == "$db" ]] || die "H2 path changed."
    systemctl disable timesheet.service
else
    useradd --system --user-group --home-dir /var/lib/timesheet --no-create-home --shell /usr/sbin/nologin timesheet
    install -d -m 0700 /etc/timesheet
    (set -C; openssl rand -hex 24 | tr -d '\n' > /etc/timesheet/owner-password)
fi
runuser -u timesheet -- "$java" -version
ln -sfnT "$release" /opt/timesheet/current
install -m 0644 timesheet.service "$unit"
install -m 0755 backup.sh /usr/local/sbin/timesheet-backup
printf 'TIMESHEET_SERVE_ORIGIN=%s\nTIMESHEET_PG_DATABASE=timesheet\n' "$origin" > /etc/timesheet/access.env
systemctl daemon-reload
if (( $# )); then rm -- "$db"; fi
systemctl enable --now timesheet.service
echo "Startup requested. Check the journal and verify the fixture in step 6."
