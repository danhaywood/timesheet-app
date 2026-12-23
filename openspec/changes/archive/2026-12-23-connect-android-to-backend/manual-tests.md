# 24c.7a Android connection rehearsal

## Setup

Open `android/` in Android Studio and build the debug app with `./gradlew :app:assembleDebug` there.
Use the API 37 Medium Phone emulator for local checks and a user-owned Pixel 6 Pro on API 36 or later for Serve.
Use the [device selection procedure](../../../../docs/android-agent-workflow.md) and install the debug APK with `adb -s "$serial" install -r app/build/outputs/apk/debug/app-debug.apk` from `android/`.
Launch normally in working mode and open **About → Connection**.
Keep the working database intact.
Use a test installation for any scenario that requires changing the saved origin or creating disposable entries.

For live checks follow the [deployment runbook](../../../../backend/runbook-backend-deploy.md) through mobile enablement.
Copy the exact HTTPS origin from the mini's `tailscale serve status` output, omitting the path.
The address `https://mini.example.ts.net` below illustrates the format only.
On the Mac use the runbook's `my_week` helper to verify the binding and check the owner name under `data.simple.timesheet_WeeklyEditor.typedWeek.owner.name`.
The phone requests the Monday of the current local week, which may differ from the rehearsal fixture.
For a deterministic comparison the repository's `contract/graphql/samples/mobile.response.json` contains Dan's week beginning 2026-12-14 with a 900-second increment.
The automated connection dialog tests use this fixture with a fake transport.
See the verification record below for the subset exercised on the Pixel.

## MT-1 — Configure the private address

**Given** a disconnected working installation on the emulator, open Connection.
**When** you enter `http://mini.example.ts.net`, then `https://mini.example.ts.net/graphql`, then `https://mini.example.ts.net/`, inspect the button after each change.
**Then** the first two values show guidance and disable Check connection.
The last enables it and shows the exact HTTPS destination ending in one `/graphql`.
No check runs until you tap the button.
In a separate debug sample launch, About retains the build information and has no Connection button.

Result:

## MT-2 — Verify the owner and restart

**Given** the authorised Pixel, the verified Serve origin and Dan's active owner with DSP permitted, use a week with no bookings if available.
**When** you tap Check connection, rotate while checking and wait for the result, inspect the owner.
**Then** one check succeeds and shows Dan even for an empty week.
No remote activities or catalogue appear.
**When** you force-stop the app through Android settings and reopen Connection, the verified address is retained and the status reads Not checked.
The address remains locked until Disconnect.

Result:

## MT-3 — Lose connectivity and retry

**Given** a successful check against the private service, disconnect the Pixel's Tailscale VPN.
**When** you check again, wait for the network timeout.
**Then** the previous success is replaced by guidance to check Tailscale and HTTPS.
The address remains available and the working timeline is usable offline.
Reconnect Tailscale and tap Check connection again to verify Dan.

Result:

## MT-4 — Recover from denied access

**Given** a disposable deployment with the runbook's enabled mobile configuration and DSP permitted, use its unbound Dan rehearsal stage where `my_week` returns 403.
**When** you check that origin on the Pixel, inspect the error.
**Then** the message identifies mobile access, owner binding and permitted clients without showing server data.
Assign Dan's login through Wicket as described in the runbook and retry.
The check now succeeds.
A missing Serve identity returning 401 should instead prompt a Tailscale sign-in check, covered independently by ConnectionDialogTest.

Result:

## MT-5 — Preserve work and disconnect locally

**Given** an authorised test installation with an available TDA1 project, save a 09:00–10:00 entry on an empty day and record the pending edit count and monthly totals.
**When** you check successfully, start another check and tap Disconnect while it runs, wait for any late response.
**Then** the address and owner stay cleared and Tailscale remains connected.
Return to the day and verify the same booking, totals and pending count.
Undo and Redo still remove and restore the entry.
After a restart the address remains empty and the booking survives.

Result:

## MT-6 — Reject inconsistent identities and invalid weeks

**Given** the debug JVM tests and the captured mobile response for Dan with owner ID `00000000-0000-0000-0000-000000000001`, use the test cases with an expected ID ending in 2.
**When** you run the following in `android/`, inspect the test report.

```sh
./gradlew :app:testDebugUnitTest --tests '*MobileReadTest' --tests '*BackendConnectionTest'
```

**Then** conflicting stored IDs prevent a request and an unexpected response owner fails validation even after disconnect when a local reference remains.
Partial, malformed, inactive, wrong-week and unsupported-increment responses fail without saving a new binding.
The pending-write test verifies that disconnect wins a concurrent save.

Result:

## Coverage

MT-1 and MT-2 cover private configuration and explicit reads.
MT-2 and MT-6 cover owner and week validation.
MT-3 and MT-4 cover recovery.
MT-5 and MT-6 cover disconnect and local isolation.
MT-1 through MT-5 exercise the Android About integration in `c85969f`.
MT-1 and MT-5 also check existing sample and offline editing behaviour.

## Verification on 2026-12-23

The Android debug build, 68 JVM tests and 85 API 37 emulator tests passed at `c85969f`.
The emulator ran with animations temporarily disabled and the original settings were restored.
The Mac ran all eight backend MobileAccessTest cases successfully.
The emulator tests used a fake transport and the Mac had no Tailscale Serve configuration.

### Live Ubuntu service and Pixel

The Mac sent the generated MyWeek request for Monday 2026-12-21 to the deployed private Serve origin.
HTTP 200 returned Dan as active with a 900-second increment, seven dates through 2026-12-27 and no GraphQL errors.
The Pixel 6 Pro on API 37 received an in-place debug update and its installed APK SHA-256 matched the tested build.
In About → Connection the authorised read showed **Last check succeeded · Dan** and the verified address became read-only.
The timeline showed three edits pending sync both before and after the check.
The connection was left configured.

This covers the live success path of MT-2 and the pending count in MT-5.
Other live device scenarios remain **unverified**, including rotation, restart, empty weeks, network loss, denied access, retry, disconnect, totals and Undo or Redo.
