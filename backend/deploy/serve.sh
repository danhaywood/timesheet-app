#!/usr/bin/env bash
# Publish only the verified loopback service, on a dedicated mini.
set -euo pipefail
die() { echo "$*" >&2; exit 1; }
(( EUID == 0 && $# == 0 )) || die "Run sudo backend/deploy/serve.sh with no arguments."
python3 -B -c 'import sys; sys.path.insert(0,sys.argv[1]); import stack; stack.verify_live()' "$(dirname "$0")"
listener=$(ss -H -ltn 'sport = :8080' | awk '{print $4}')
[[ $listener == 127.0.0.1:8080 || $listener == '[::ffff:127.0.0.1]:8080' ]] ||
    die "Expected a single IPv4 loopback listener on 8080. Found: ${listener:-none}. Check step 6."
curl --noproxy '*' -fsS --max-time 10 http://127.0.0.1:8080/ | grep 'href="/timesheet/index.html"' >/dev/null ||
    die "The editor is unavailable. Check the backend container logs."
origin=$("$(dirname "$0")/tailscale-origin.sh")
[[ $(python3 -c 'import json; print(json.load(open("/etc/timesheet-compose/release.json"))["ORIGIN"])') == "$origin" ]] ||
    die "Configured origin differs from $origin. Review /etc/timesheet-compose/release.json and restart the service after correcting the origin."
tailscale serve status --json | python3 -c '
import json, sys
if json.load(sys.stdin) not in ({}, None):
    sys.exit("Existing Serve or Funnel configuration. Inspect sudo tailscale serve status before proceeding.")'
tailscale serve --bg http://127.0.0.1:8080
tailscale serve status
tailscale funnel status
echo "Private origin: $origin. On the Mac run backend/deploy/check-https.sh"
