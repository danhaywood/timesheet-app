#!/usr/bin/env bash
# Check from the Mac before enabling mobile access.
set -euo pipefail
[[ $# == 1 && $1 =~ ^https://[a-z0-9-]+[.][a-z0-9.-]+[.]ts[.]net$ ]] || {
    echo 'Run backend/deploy/check-https.sh "$ORIGIN" using the private HTTPS origin.' >&2
    exit 2
}
cd "$(dirname "$0")/../.."
request() { curl -sS --connect-timeout 10 --max-time 30 "$@"; }
request -f "$1/" | grep 'href="/timesheet/index.html"' >/dev/null || {
    echo "Editor link unavailable." >&2
    exit 1
}
redirect=$(request -o /dev/null -w '%{redirect_url}' "$1/wicket/")
[[ $redirect == "$1/"* ]] || { echo "Expected a same-origin Wicket redirect." >&2; exit 1; }
status=$(request -o /dev/null -w '%{http_code}' -H 'Content-Type: application/json' \
    -H 'X-Timesheet-Mobile: 1' --data-binary @contract/graphql/samples/mobile.apollo.json "$1/graphql")
[[ $status == 403 ]] || { echo "Expected disabled mobile HTTP 403, got $status." >&2; exit 1; }
echo "Editor link, same-origin Wicket redirect and disabled mobile access verified."
