#!/usr/bin/env bash
# Run from the deployment clone as the SDKMAN user.
set -euo pipefail
die() { echo "$*" >&2; exit 1; }
(( EUID != 0 )) || die "Run backend/deploy/build.sh without sudo."
if (( $# )); then
    [[ $# == 1 && $1 == --skip-tests ]] || die "Usage: backend/deploy/build.sh [--skip-tests]"
    echo "Skipping Maven test execution for this build."
    set -- -DskipTests
fi
cd "$(dirname "$0")/../.."
rev=$(git rev-parse HEAD)
release="/opt/timesheet/releases/$rev"

check_checkout() {
    [[ $(git branch --show-current) == main && $(git rev-parse origin/main) == "$rev" &&
       $(git rev-parse HEAD) == "$rev" ]] || die "Expected main at the selected origin/main commit."
    local changes
    changes=$(git status --porcelain)
    [[ -z $changes ]] || die "Deployment checkout has changes. Inspect git status before building."
}
check_checkout
[[ ! -e $release && ! -L $release ]] || die "Release already exists: $release"
mvn -B -f backend/pom.xml -Peditor "$@" clean verify
check_checkout
jars=(backend/webapp/target/*-exec.jar)
[[ ${#jars[@]} == 1 && -s ${jars[0]} ]] || die "Expected exactly one executable JAR."
jar=${jars[0]}
python3 backend/deploy/check_migrations.py "$jar"
unzip -tq "$jar"
unzip -p "$jar" BOOT-INF/classes/static/timesheet/index.html >/dev/null

sudo install -d -m 0755 /opt/timesheet/releases
sudo mkdir -m 0755 "$release"
sudo install -m 0644 "$jar" "$release/timesheet.jar.part"
cmp "$jar" "$release/timesheet.jar.part"
sudo mv "$release/timesheet.jar.part" "$release/timesheet.jar"
sha256sum "$release/timesheet.jar"
echo "Staged $rev. The running release is unchanged."
