# Private weekly reads on the Ubuntu Mac mini

Tailscale manages sign-in, device access and expiry.
The server uses the login supplied by [Tailscale Serve](https://tailscale.com/docs/features/tailscale-serve#identity-headers) and checks the current owner and permitted clients on each read.
Anyone signed into the same Tailscale account on an allowed device has the same access.
The application cannot identify the Pixel specifically.

## Prepare the host

1. Use a trusted Ubuntu host and the [production profile and storage setup](README.md#single-server-rehearsal).
   Use a new test database for this release and keep previous files separate.
   Do not enable mobile reads if untrusted users, containers or other proxies can connect to the loopback listener.
   Local callers can supply the same identity headers.
2. Install Tailscale on the Mac mini, Mac and Pixel.
   Sign into the Mac and Pixel with Dan’s user account.
   Restrict tailnet access to Dan and TCP 443 on the mini.
   Check for other grants, broad default rules and machine shares that would also permit access.
   Keep Funnel off, avoid router port forwarding and keep database ports closed.
3. Check existing Serve settings before configuring the private [HTTPS reverse proxy](https://tailscale.com/docs/reference/tailscale-cli/serve).
   Enable tailnet HTTPS when prompted.
   Use the exact HTTPS origin reported by Serve without a path or trailing slash.

```sh
tailscale serve status
tailscale serve --bg http://127.0.0.1:8080
tailscale serve status
```

4. Set the following environment values for the application service, replacing the example hostname and checking codes against Wicket.

```sh
SERVER_ADDRESS=127.0.0.1
TIMESHEET_SERVE_ORIGIN=https://mini.example.ts.net
TIMESHEET_MOBILE_ENABLED=false
TIMESHEET_MOBILE_CLIENTS='["DSP","ECP","HAL","HOME"]'
```

5. Start the service and check `ss -ltn '( sport = :8080 )'` on Ubuntu.
   Only 127.0.0.1 should listen.
   From another device, check that neither the mini’s LAN address nor its Tailscale address accepts direct HTTP on port 8080.
   Check from outside the tailnet that public HTTPS and port 8080 do not reach the application.
   On an allowed device open the private HTTPS URL and verify Wicket sign-in, owner selection, Save and logout.
   The mobile request below must still return 403.

## Authorise and rehearse

Set `TIMESHEET_MOBILE_ENABLED=true` and restart the service.
Set the client list as a JSON array of strings so each code is unambiguous.
An empty, duplicate or unknown client code denies the entire mobile grant.
Every selected client exposes its projects, including inactive ones, and shared ticket details.
The totals preference has no effect on access.
Adding a client requires explicitly updating the list and restarting.

Run from the worktree root on the Mac, substituting the private hostname.
Do not supply browser cookies or an identity header.

```sh
origin=https://mini.example.ts.net
curl -i --header 'Content-Type: application/json' --header 'X-Timesheet-Mobile: 1' \
  --data-binary @contract/graphql/samples/mobile.apollo.json "$origin/graphql"
```

- With no owner bound, expect 403.
  In Wicket open Dan’s owner record and use **Assign Tailscale Login** to enter the exact email from his Tailscale account.
  Keep the browser Login separate and leave Seb and Andi unassigned.
- Repeat the request and verify the [mobile contract](../contract/graphql/README.md#private-mobile-read) for Dan alone.
  Include a project shared with Seb and check that Seb’s work stays private.
  Repeat with an extra curl header `--header 'Tailscale-User-Login: other@example.org'` through Serve.
  Serve must replace the supplied identity and still return only Dan’s week.
- Check a denied device cannot reach the private URL.
  A tagged source lacks a user identity and should receive 401 if it can reach Serve.
  An allowed user with no matching binding receives 403.
  Never widen the production policy to perform these tests.
- Rehearse removing a disposable test device in Tailscale administration and check that subsequent reads cannot connect.
  Remove a lost device there too.
  Clear the binding in Wicket before changing or reassigning the email.
  To roll back all mobile access set `TIMESHEET_MOBILE_ENABLED=false`, restart and repeat the denied request.
  Leave Serve and the configured private origin in place for browser access.

## Android handoff for 24c.7

Use the installed Tailscale app to connect, switching away from any conflicting VPN.
Use the private HTTPS origin with normal certificate verification.
If the connection expires or goes offline, reconnect in Tailscale and retry the read without changing the local queue.
A local disconnect should clear the remote preview and preserve offline work and bound server references.
It does not revoke the device or sign out of Wicket.
