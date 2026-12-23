#!/usr/bin/env bash
# Check from the Mac with an unbound Tailscale login.
set -euo pipefail
cd "$(dirname "$0")/../.."
if (( $# == 0 )); then
    origin=$(backend/deploy/tailscale-origin.sh --mini)
elif [[ $# == 1 && $1 =~ ^https://[a-z0-9-]+[.][a-z0-9.-]+[.]ts[.]net$ ]]; then
    origin=$1
else
    echo "Usage: backend/deploy/check-https.sh [https://mini.example.ts.net]" >&2
    exit 2
fi
echo "Checking $origin"
request() { curl -sS --connect-timeout 10 --max-time 30 "$@"; }
request -f "$origin/" | grep 'href="/timesheet/index.html"' >/dev/null || {
    echo "Editor link unavailable." >&2
    exit 1
}
redirect=$(request -o /dev/null -w '%{redirect_url}' "$origin/wicket/")
[[ $redirect == "$origin/"* ]] || { echo "Expected a same-origin Wicket redirect." >&2; exit 1; }
status=$(request -o /dev/null -w '%{http_code}' -H 'Content-Type: application/json' \
    -H 'X-Timesheet-Mobile: 1' --data-binary @contract/graphql/samples/mobile.apollo.json "$origin/graphql")
[[ $status == 403 ]] || { echo "Expected HTTP 403 for an unbound login, got $status. For a bound login verify my_week in step 9." >&2; exit 1; }
echo "Editor link, same-origin Wicket redirect and HTTP 403 for the unbound login verified."
