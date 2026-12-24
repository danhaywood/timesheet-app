#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
die() { echo "$*" >&2; exit 1; }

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

(( EUID != 0 )) || die "Run upgrade.sh without sudo. For H2 use step 5."
[[ $# == 0 || ( $# == 1 && $1 == --skip-tests ) ]] || die "Usage: upgrade.sh [--skip-tests]"
check_checkout
git pull --ff-only
check_checkout
rev=$(git rev-parse HEAD)
[[ $rev == "$(git rev-parse origin/main)" ]] || die "Expected main at origin/main."
previous=$(sudo python3 -B backend/deploy/maintenance.py status)
if [[ $previous == "$rev" ]]; then
    echo "Already deployed: $rev"
    exit 0
fi
if ! sudo docker image inspect "timesheet-backend:$rev" >/dev/null 2>&1; then
    backend/deploy/build.sh "$@"
else
    echo "Reusing staged image. Maven tests will not run again."
fi
image=$(sudo docker image inspect -f '{{.Id}}' "timesheet-backend:$rev")
printf 'Current: %s\nCandidate: %s (%s)\n' "$previous" "$rev" "$image"
echo "Pause writes. Flyway recovery requires the matching image and database dump."
read -r -p "Back up PostgreSQL and switch now? [y/N] " answer
[[ $answer == y || $answer == Y ]] || die "Cancelled."
sudo python3 -B backend/deploy/maintenance.py activate "$rev" "$image" "$previous"
