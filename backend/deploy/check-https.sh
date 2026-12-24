#!/usr/bin/env bash
# Check from the Mac with Dan’s seeded Tailscale login.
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
body=$(mktemp)
trap 'rm -f "$body"' EXIT
status=$(request -o "$body" -w '%{http_code}' -H 'Content-Type: application/json' \
    -H 'X-Timesheet-Mobile: 1' --data-binary @contract/graphql/samples/mobile.apollo.json "$origin/graphql")
[[ $status == 200 ]] || { echo "Expected HTTP 200 for Dan, got $status. Check the binding in step 9." >&2; exit 1; }
python3 - "$body" "${EXPECTED_OWNER_ID:-}" <<'PYTHON'
import json, sys
with open(sys.argv[1]) as response:
    result = json.load(response)
week = result["data"]["simple"]["timesheet_WeeklyEditor"]["typedWeek"]
owner = week["owner"]
matches = owner["id"] == sys.argv[2] if sys.argv[2] else owner["name"] == "Dan"
if result.get("errors") or not matches or len(week["days"]) != 7:
    sys.exit("Unexpected mobile week. Inspect the owner and response in step 9.")
PYTHON
echo "Verified editor link, same-origin Wicket redirect and Dan's private week."
