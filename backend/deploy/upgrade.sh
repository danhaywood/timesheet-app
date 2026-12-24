#!/usr/bin/env bash
# Run as the SDKMAN user. Only the final switch needs root.
set -euo pipefail
cd "$(dirname "$0")/../.."
current=/opt/timesheet/current
releases=/opt/timesheet/releases
die() { echo "$*" >&2; exit 1; }

ready() {
    local url=http://127.0.0.1:8080 deadline=$((SECONDS + 120))
    while (( SECONDS < deadline )); do
        # Type=exec has already started. Stop failed units before the restart timer fires.
        systemctl is-active --quiet timesheet.service || return 1
        if curl --noproxy '*' -fs --max-time 3 "$url/" | grep 'href="/timesheet/index.html"' >/dev/null &&
           [[ $(curl --noproxy '*' -s --max-time 3 -o /dev/null -w '%{http_code}' \
               -H 'Content-Type: application/json' --data '{}' "$url/graphql") == 401 ]]; then
            return 0
        fi
        sleep 2
    done
    return 1
}

stop_failed_release() {
    trap - EXIT
    echo "Upgrade failed. Keep writes paused. Restore the complete snapshot from $snapshot (step 11)." >&2
    systemctl stop timesheet.service || echo "Stop failed. Check timesheet.service immediately." >&2
    exit 1
}

activate() {
    [[ $1 =~ ^[0-9a-f]{40}([0-9a-f]{24})?$ && $2 =~ ^[0-9a-f]{40}([0-9a-f]{24})?$ ]] ||
        die "Expected full release IDs."
    old="$releases/$1"
    next="$releases/$2"
    [[ -L $current && -s $next/timesheet.jar && $old != "$next" ]] || die "Check the release paths."
    cmp backend/deploy/timesheet.service /etc/systemd/system/timesheet.service ||
        die "Review the installed unit against the new release before upgrading."
    python3 backend/deploy/check_migrations.py "$next/timesheet.jar" "$old/timesheet.jar"
    source backend/deploy/backup.sh
    cold_snapshot "$old"
    echo "Backup: $snapshot"
    verify_bundle
    [[ $(cat revision) == "${old##*/}" ]] || die "Unexpected backup revision."
    # Replace cold_snapshot's restart trap before the new JAR can touch PostgreSQL.
    trap stop_failed_release EXIT
    ln -sfnT "$next" "$current"
    systemctl start timesheet.service
    echo "Waiting up to two minutes for the editor and anonymous GraphQL check."
    ready || die "Startup checks failed."
    trap - EXIT
    printf 'Running %s\nPrevious release: %s\nBackup: %s\n' "$next" "$old" "$snapshot"
}

check_checkout() {
    local branch upstream origin changes
    branch=$(git branch --show-current)
    [[ $branch == main ]] || die "Branch: expected main, got ${branch:-detached HEAD}."
    upstream=$(git rev-parse --abbrev-ref '@{upstream}' 2>/dev/null) || upstream=
    [[ $upstream == origin/main ]] || die "Upstream: expected origin/main, got ${upstream:-none or unresolved}."
    origin=$(git remote get-url origin 2>/dev/null) || origin=
    case ${origin%.git} in
        https://github.com/danhaywood/timesheet-app|git@github.com:danhaywood/timesheet-app|ssh://git@github.com/danhaywood/timesheet-app) ;;
        *)
            # Keep embedded credentials and query parameters out of diagnostics.
            origin=$(printf '%s' "$origin" | sed -E 's/[?#].*$//; s|^([[:alnum:]+.-]+://)[^/]*@|\1[redacted]@|')
            die "Origin: expected https://github.com/danhaywood/timesheet-app.git or git@github.com:danhaywood/timesheet-app.git (SSH URI also accepted, .git optional), got ${origin:-none}."
            ;;
    esac
    changes=$(git status --porcelain)
    [[ -z $changes ]] || die "Checkout: expected a clean tree, got local changes:
$changes"
}

upgrade() {
    local expected actual
    check_checkout
    previous=$(readlink -f "$current")
    [[ -L $current && -s $previous/timesheet.jar ]] || die "Install the service using step 5 first."
    git pull --ff-only
    rev=$(git rev-parse HEAD)
    expected=$(git rev-parse origin/main)
    [[ $rev == "$expected" ]] || die "Revision: expected origin/main at $expected, got main at $rev."
    if [[ $previous == "$releases/$rev" ]]; then
        ready || die "Release $rev is selected but unhealthy. Inspect the journal and follow step 11 recovery."
        echo "Already deployed: $rev"
        return
    fi
    git log -1 --oneline
    if [[ -s $releases/$rev/timesheet.jar ]]; then
        echo "Reusing previously staged release $rev. Maven tests will not run again."
        unzip -tq "$releases/$rev/timesheet.jar"
        unzip -p "$releases/$rev/timesheet.jar" BOOT-INF/classes/static/timesheet/index.html >/dev/null
    else
        backend/deploy/build.sh "$@"
    fi
    actual=$(git rev-parse HEAD)
    [[ $actual == "$rev" ]] || die "Checkout changed during staging: expected $rev, got $actual."
    printf 'Current: %s\nNew: %s\n' "$previous" "$releases/$rev"
    echo "Pause writes. Flyway may change the database. Recovery requires restoring the complete backup."
    echo "Review Tailscale bindings first. Every active bound owner can read the entire catalogue."
    echo "Old mobile switches and client lists have no effect. See runbook step 11."
    read -r -p "Take a PostgreSQL backup and switch now? [y/N] " answer
    [[ $answer == y || $answer == Y ]] || die "Cancelled. The staged release is available for retry."
    sudo backend/deploy/upgrade.sh --activate-postgresql "${previous##*/}" "$rev"
}

# An older caller may have pulled this file without showing the migration warning.
if (( EUID == 0 )) && [[ ${1:-} == --activate || ${1:-} == --activate-reviewed || ${1:-} == --activate-migrations ]]; then
    die "Old upgrade prompt. Use step 5 for the first PostgreSQL switch."
elif (( EUID == 0 )) && [[ $# == 3 && $1 == --activate-postgresql ]]; then
    activate "$2" "$3"
else
    (( EUID != 0 )) || die "Run backend/deploy/upgrade.sh without sudo."
    [[ $# == 0 || ( $# == 1 && $1 == --skip-tests ) ]] || die "Usage: backend/deploy/upgrade.sh [--skip-tests]"
    upgrade "$@"
fi
