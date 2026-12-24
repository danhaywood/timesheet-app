#!/usr/bin/env bash
# Run the privileged activation branch only inside a disposable container.
set -euo pipefail
cd "$(dirname "$0")/../../.."
COPYFILE_DISABLE=1 tar -cf - backend/deploy | docker run --rm -i --network none \
    maven:3.9-eclipse-temurin-21 bash -ec '
    mkdir /checkout
    cd /checkout
    tar -xf -
    bash backend/deploy/tests/activation.bash
'
