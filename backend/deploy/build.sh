#!/usr/bin/env bash
# Run from the deployment clone as the checkout owner.
set -euo pipefail
die() { echo "$*" >&2; exit 1; }
(( EUID != 0 )) || die "Run backend/deploy/build.sh without sudo."
if (( $# )); then
    [[ $# == 1 && $1 == --skip-tests ]] || die "Usage: backend/deploy/build.sh [--skip-tests]"
    echo "Skipping Maven test execution for this build."
fi
cd "$(dirname "$0")/../.."
rev=$(git rev-parse HEAD)

check_checkout() {
    [[ $(git branch --show-current) == main && $(git rev-parse origin/main) == "$rev" &&
       $(git rev-parse HEAD) == "$rev" ]] || die "Expected main at the selected origin/main commit."
    local changes
    changes=$(git status --porcelain)
    [[ -z $changes ]] || die "Deployment checkout has changes. Inspect git status before building."
}
check_checkout
sudo python3 -B backend/deploy/release.py "$rev" "$@"
check_checkout
