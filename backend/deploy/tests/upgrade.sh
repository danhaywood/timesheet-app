#!/usr/bin/env bash
# Exercise privileged helper paths only inside a fresh, offline container.
set -euo pipefail
cd "$(dirname "$0")/../../.."
POSTGRES_PASSWORD=$(openssl rand -hex 24)
export POSTGRES_PASSWORD
db=$(docker run -d --rm --network none -e POSTGRES_PASSWORD postgres:16)
trap 'docker rm -f "$db" >/dev/null' EXIT
COPYFILE_DISABLE=1 tar -cf - backend/deploy | docker exec -i "$db" bash -ec '
    mkdir /checkout
    cd /checkout
    tar -xf -
    bash backend/deploy/tests/activation.bash
'
