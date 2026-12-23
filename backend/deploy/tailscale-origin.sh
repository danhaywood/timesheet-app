#!/usr/bin/env bash
# Use the local node on the mini, or find the mini among the Mac’s peers.
set -euo pipefail
[[ $# == 0 || ( $# == 1 && $1 == --mini ) ]] || { echo "Usage: $0 [--mini]" >&2; exit 2; }
cli=tailscale
if ! command -v tailscale >/dev/null; then
    cli=/Applications/Tailscale.app/Contents/MacOS/Tailscale
    [[ -x $cli ]] || { echo "Cannot find the Tailscale CLI. Check step 2." >&2; exit 1; }
fi
"$cli" status --json | python3 -c '
import json, re, sys
try:
    status = json.load(sys.stdin)
    if status["BackendState"] != "Running":
        sys.exit("Tailscale is not running. Check tailscale status and sign in.")
    if sys.argv[1:] == ["--mini"]:
        peers = (status.get("Peer") or {}).values()
        matches = [p for p in peers if "100.69.13.119" in (p.get("TailscaleIPs") or [])]
        if len(matches) != 1:
            sys.exit("Cannot identify the mini at 100.69.13.119. Check tailscale status and step 3.")
        node = matches[0]
    else:
        node = status["Self"]
    name = node["DNSName"].removesuffix(".").lower()
except (ValueError, KeyError, TypeError, AttributeError):
    sys.exit("Cannot read the DNS name from tailscale status --json. Check step 2.")
label = r"[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?"
if not re.fullmatch(rf"{label}(?:[.]{label})+[.]ts[.]net", name):
    sys.exit("Expected the mini’s full .ts.net hostname. Check MagicDNS and enrolment in step 2.")
print("https://" + name)' "$@"
