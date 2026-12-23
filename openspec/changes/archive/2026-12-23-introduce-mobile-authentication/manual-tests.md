# 24c.6 private mobile access checks

## Setup

Run commands from the worktree root with JDK 21.
For local fixture checks use `mvn -o -f backend/pom.xml -Dtest=MobileAccessTest,EditorTest,EditorRestartTest -Dsurefire.failIfNoSpecifiedTests=false verify` after warming dependencies.
For network checks use a disposable instance and the [Ubuntu Mac mini guide](../../../../backend/runbook-backend-deploy.md).
Use the curl request in that guide with the [Apollo body](../../../../contract/graphql/samples/mobile.apollo.json).
The example Monday is 14 December 2026.
Use a user-owned Mac and Pixel and a disposable test device for removal.
The Android preview is deferred to 24c.7.
Live device, Wicket UI and network expectations are *unverified*.

## MT-1 Private mobile identity

**Given** the Mac mini running Serve with mobile reads disabled and the application on 127.0.0.1 port 8080.

**When** you inspect the listener, try direct access on its LAN and Tailscale addresses, try public access from outside the tailnet and send MyWeek through the private origin.

**Then** only the private HTTPS endpoint is reachable remotely and MyWeek returns 403.
The browser still requires Wicket sign-in.

Result:

## MT-2 Explicit owner and catalogue permissions

**Given** a fresh persistent test store containing Dan, Seb, DSP and ECP with only DSP permitted and mobile enabled.

**When** you assign Dan’s exact Serve email, try assigning it to Seb, rename DSP, restart, read the week and finally clear Dan’s binding.

**Then** the duplicate assignment fails, the original binding and browser login survive restart and the response shows renamed DSP under its original code without ECP.
The next read after clearing returns 403.

Result:

## MT-3 Restricted mobile GraphQL access

**Given** the MobileAccessTest fixture in which Dan and Seb share TDA2 on Sunday 20 December and only DSP and UNUSED are granted.

**When** you run the local fixture checks and compare the accepted result with the [captured week](../../../../contract/graphql/samples/mobile.response.json).

**Then** the week includes Dan, an unused client, inactive OLD and WI#001 but excludes Seb’s half hour, ECP and PRIVATE.
The following week has seven absent dates.
No read creates a day or receipt.

Result:

## MT-4 Isolate the mobile request

**Given** the local fixture checks and a browser session signed into Wicket through the private origin.

**When** you run the mixed-header and denied-operation tests and exercise owner switching, GraphiQL, Save and logout in the browser.

**Then** mobile requests with cookies, browser markers, extra email or owner inputs, altered documents, Owners, Save or receipt access are denied.
The private browser origin allows authorised edits and a forged forwarded host cannot authorise a cross-origin write.
Logging out ends browser access while the authorised mobile read remains available.

Result:

## MT-5 Generated owner-bound weekly read

**Given** the shared samples for Dan and Seb and the two-ticket precision example in MyWeekTest.

**When** you run `web/gradlew -p shared --offline jvmTest wasmJsNodeTest`.

**Then** the approved MyWeek request contains only monday as a variable.
Both runtimes retain revision 9007199254740993 and one 3600-second activity with two ordered numbers.
Partial data, a wrong Monday and a new owner after binding fail validation.
The browser TypedWeek fixtures still pass.

Result:

## MT-6 Private read-only mobile exchange and revocation

**Given** the private rehearsal host, a bound owner and a disposable device signed into the authorised account.

**When** you repeat the request with a different login header through Serve, then disconnect Tailscale and remove the disposable device from the tailnet.

**Then** the supplied header cannot change the owner.
Loss of connectivity prevents a response and cannot be confused with an empty week.
An enabled application receiving no Serve identity returns 401 and a valid unbound identity receives 403.
No retry uses a public URL.

Result:

## MT-7 Catalogue configuration and rollback

**Given** the local test clients DSP, UNUSED and a third client whose single code is DSP,UNUSED.

**When** you run MobileAccessTest with the combined-code case, invalid allowlists and a withdrawn owner and rehearse disabling mobile access on the test host.

**Then** `["DSP,UNUSED"]` grants just the third client.
Empty, duplicate and unknown values deny access.
An inactive owner or disabled service cannot read a week and the browser remains private.

Result:
