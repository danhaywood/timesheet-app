#!/usr/bin/env bash
# The disposable project uses Linux host networking and the deployment ports.
set -euo pipefail
cd "$(dirname "$0")/../../.."
rev=$(git rev-parse HEAD)
image=${1:-timesheet-test:$rev}
if (( $# == 0 )); then
    docker build -f backend/deploy/Dockerfile --build-arg "REVISION=$rev" -t "$image" .
fi
PYTHONPATH=backend/deploy python3 -B backend/deploy/tests/lifecycle.py "$image" "$rev"
