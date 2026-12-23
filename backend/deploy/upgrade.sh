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
        if systemctl is-active --quiet timesheet.service &&
           curl --noproxy '*' -fs --max-time 3 "$url/" | grep 'href="/timesheet/index.html"' >/dev/null &&
           [[ $(curl --noproxy '*' -s --max-time 3 -o /dev/null -w '%{http_code}' \
               -H 'Content-Type: application/json' --data '{}' "$url/graphql") == 401 ]]; then
            return 0
        fi
        sleep 2
    done
    return 1
}

rollback() {
    trap - EXIT
    echo "Switch failed. Restoring $old. Check sudo journalctl -u timesheet.service." >&2
    systemctl stop timesheet.service &&
        ln -sfnT "$old" "$current" &&
        systemctl start timesheet.service && ready ||
        die "Rollback failed. Inspect the service before accepting writes. Backup: $snapshot"
    echo "Previous release is responding. Check the stored week before accepting writes." >&2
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
    source backend/deploy/backup.sh
    cold_snapshot "$old"
    echo "Backup: $snapshot"
    sha256sum -c SHA256SUMS
    [[ $(cat revision) == "${old##*/}" ]] || die "Unexpected backup revision."
    trap rollback EXIT
    ln -sfnT "$next" "$current"
    systemctl start timesheet.service
    echo "Waiting up to two minutes for the editor and anonymous GraphQL check."
    ready || die "Startup checks failed."
    trap - EXIT
    printf 'Running %s\nPrevious release: %s\nBackup: %s\n' "$next" "$old" "$snapshot"
}

upgrade() {
    [[ $(git branch --show-current) == main && $(git rev-parse --abbrev-ref '@{upstream}') == origin/main &&
       $(git remote get-url origin) == git@github.com:danhaywood/timesheet-app.git ]] ||
        die "Expected the deployment clone on main tracking GitHub origin/main."
    changes=$(git status --porcelain)
    [[ -z $changes ]] || die "Deployment checkout has local changes. Inspect git status."
    previous=$(readlink -f "$current")
    [[ -L $current && -s $previous/timesheet.jar ]] || die "Install the service using step 5 first."
    git pull --ff-only
    rev=$(git rev-parse HEAD)
    [[ $rev == "$(git rev-parse origin/main)" ]] || die "Local main has unpublished commits."
    if [[ $previous == "$releases/$rev" ]]; then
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
    [[ $(git rev-parse HEAD) == "$rev" ]] || die "Checkout changed during staging."
    printf 'Current: %s\nNew: %s\n' "$previous" "$releases/$rev"
    echo "Pause writes. Continue only if both releases can use the same database without migration."
    echo "Review Tailscale bindings first. Every active bound owner can read the entire catalogue."
    echo "Old mobile switches and client lists have no effect. See runbook step 11."
    read -r -p "Take a cold backup and switch now? [y/N] " answer
    [[ $answer == y || $answer == Y ]] || die "Cancelled. The staged release is available for retry."
    sudo backend/deploy/upgrade.sh --activate-reviewed "${previous##*/}" "$rev"
}

# An older caller may have pulled this file without showing the binding warning.
if (( EUID == 0 )) && [[ ${1:-} == --activate ]]; then
    die "Old upgrade prompt. Review Tailscale bindings in step 11 and rerun upgrade.sh without sudo before switching."
elif (( EUID == 0 )) && [[ $# == 3 && $1 == --activate-reviewed ]]; then
    activate "$2" "$3"
else
    (( EUID != 0 )) || die "Run backend/deploy/upgrade.sh without sudo."
    [[ $# == 0 || ( $# == 1 && $1 == --skip-tests ) ]] || die "Usage: backend/deploy/upgrade.sh [--skip-tests]"
    upgrade "$@"
fi
