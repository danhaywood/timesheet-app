#!/usr/bin/env bash
# Derive the same browser origin during installation and publication.
set -euo pipefail
tailscale status --json | python3 -c '
import json, re, sys
try:
    status = json.load(sys.stdin)
    if status["BackendState"] != "Running":
        sys.exit("Tailscale is not running. Check tailscale status and sign in on the mini.")
    name = status["Self"]["DNSName"].removesuffix(".").lower()
except (ValueError, KeyError, TypeError, AttributeError):
    sys.exit("Cannot read the local DNS name from tailscale status --json. Check step 2.")
label = r"[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?"
if not re.fullmatch(rf"{label}(?:[.]{label})+[.]ts[.]net", name):
    sys.exit("Expected the mini’s full .ts.net hostname. Check MagicDNS and enrolment in step 2.")
print("https://" + name)'
