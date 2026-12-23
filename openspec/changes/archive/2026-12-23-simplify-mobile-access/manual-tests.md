# Simplify mobile access · 24c.6a

## Setup

Use an isolated Ubuntu test host, a trusted Mac and a test Tailscale account with private Serve access.
Follow the [runbook](../../../../backend/runbook-backend-deploy.md) through step 7 using Java 21 and Maven.
Use disposable H2 data created for these scenarios on 23 December 2026, never production bookings.
Use Wicket’s Owners list to find Dan and Seb, and the weekly editor to inspect their entries for Monday 14 December 2026.
For populated cases create the step 8 data, then assign the exact test Tailscale email to active Dan in Wicket.
Define the step 9 Mac helper once and use `my_week` to inspect the status and `data.simple.timesheet_WeeklyEditor.typedWeek`.
Reset to the stated starting data before each scenario.
For phone checks open `android/` in Android Studio, run the debug app on a Tailscale-connected API 37 test device and enter the private HTTPS origin.
Use a separate test profile with a local 30-minute entry.

## MT-1 Fresh installation and empty catalogue

Covers explicit owner and catalogue permissions and the installer change.

**Given** a new installation without owners or clients, inspect `sudo cat /etc/timesheet/access.env`.
**When** you run `backend/deploy/check-https.sh` on the Mac, then create Dan with increment 0.25, assign the login and run `my_week`.
**Then** the file has only TIMESHEET_SERVE_ORIGIN, the initial check reports 403 and the bound request returns 200 with seven dates and empty client, project and ticket lists.

Result:

## MT-2 Live catalogue and owner isolation

Covers restricted mobile GraphQL access and private read-only mobile exchange, including unchanged activity privacy.

**Given** the populated week with Dan and Seb sharing TDA1, run `my_week`.
**When** you add client ECP with totals off, its project WORK and ticket PF-001, retire WORK and add an unused client UNUSED, repeat the request without restarting.
**Then** ECP, WORK, PF-001 and UNUSED appear alongside DSP and WI#001.
Dan’s 3600 seconds and Mini rehearsal appear without Seb only or any other owner’s bookings.
Compare the broader [contract example](../../../../contract/graphql/samples/mobile.response.json) with four Dan activities and shared ticket PRIVATE.

Result:

## MT-3 Withdrawal and separate browser permissions

Covers private mobile identity and unchanged browser and request protections.

**Given** the populated week and an authenticated Wicket session, verify a successful read.
**When** you run `my_week -H 'Cookie: test=1'`, then deactivate Dan and run plain `my_week`, expect 403 on both requests.
Reactivate Dan, clear the Tailscale login and repeat the plain request.
**Then** access remains denied until reassignment, while the authenticated operator can still view Seb’s week.
A private browser window without a session requires Wicket sign-in.
Run the step 8 Maven checks for missing identity (401), missing origin, reassignment during projection, owner selectors, writes and receipt denials.

Result:

## MT-4 Android retry and owner continuity

Covers recovery from a failed check and unchanged local editing and owner safeguards.

**Given** the populated week and a successful Check connection for Dan, clear the binding in Wicket.
**When** you check again, restore the login and retry, then disconnect Tailscale and repeat the check.
**Then** denial gives active owner guidance, retry identifies Dan and loss of connectivity reports a network problem.
Reconnect Tailscale and move the test login from Dan to Seb.
A check rejects the unexpected owner and the local 30-minute entry remains intact.
Restore the login to Dan and retry successfully.
Run `./gradlew :app:testDebugUnitTest --tests '*BackendConnectionTest'` from `android/` for the simulated 401 sign-in advice.

Result:

## MT-5 Upgrade and recovery

Covers explicit owner and catalogue permissions and the deployment changes.

**Given** the previous release with the populated week, ECP and DSP, set TIMESHEET_MOBILE_ENABLED=false and TIMESHEET_MOBILE_CLIENTS='["DSP"]' in the disposable environment and restart.
**When** you review bindings, verify a clean main checkout and run `git pull --ff-only` before launching the step 11 upgrade.
Check the binding warning before confirming and save the backup path.
**Then** Dan receives both clients immediately despite the old settings.
Remove the obsolete lines, restart and repeat the read.
Rehearse manual rollback using that backup and confirm the old environment and disabled behaviour return.

Result:
