# 24c.7b Android server preview rehearsal

## Setup

Open `android/` in Android Studio and run `./gradlew :app:assembleDebug` there.
Use the [device selection guide](../../../docs/android-agent-workflow.md) for the API 37 Medium Phone emulator or a user-owned Pixel 6 Pro on API 36 or later.
Install in place with `adb -s "$serial" install -r app/build/outputs/apk/debug/app-debug.apk` from `android/` and launch normally.
Use More options → Connection to verify the private Serve address on the Pixel as described in the [connection rehearsal](../archive/2026-12-23-connect-android-to-backend/manual-tests.md).
Use a disposable test account and store for edits, failure simulations and disconnection.
Keep the private address and response data out of the repository.

For live data on the Mac, run this read-only query from the repository root with Tailscale active.
Replace the Monday with a week containing known bookings if necessary.

```sh
origin=$(backend/deploy/tailscale-origin.sh --mini)
monday=2026-12-14
sed "s/2026-12-14/$monday/" contract/graphql/samples/mobile.apollo.json |
  curl -fsS -H 'Content-Type: application/json' -H 'X-Timesheet-Mobile: 1' \
    --data-binary @- "$origin/graphql" |
  python3 -c 'import json,sys
week=json.load(sys.stdin)["data"]["simple"]["timesheet_WeeklyEditor"]["typedWeek"]
print(week["owner"]["name"])
for day in week["days"]:
 print(day["date"],len(day["activities"]))
 for row in day["activities"][:5]:
  print(row["projectCode"],row["startSecond"],row["durationSeconds"],row["ticketNumbers"])'
```

The repository fixture `contract/graphql/samples/mobile.response.json` used on 2026-12-23 has Dan's TDA1 booking at 10:00 on Sunday 20 December 2026 with WI#001 and notes Design.
It also has a 23:45–24:00 activity and 45 minutes of unscheduled work.
These are examples from the automated tests.
Use the query to identify equivalent live entries and verify notes in the web editor.
Only the steps recorded in the live Pixel verification below have been confirmed on the device.

## MT-1 — Compare the same hour repeatedly

**Given** a verified phone with a known server booking, open its date in Local and note the pending count.
Use an editable test day with an Undo step, for example a local 09:00–10:00 TDA1 entry.
**When** you set 150% zoom, scroll to 09:00 and alternate Server and Local three times, watch the time labels.
**Then** one tap changes the selected source without moving the visible time or changing the date or zoom.
Server shows Read-only and the original fetch time.
Tap status to confirm Dan and the complete fetch timestamp.
Local keeps the pending count, palette and Undo step.
Undo, switch twice and check Redo still works.

Result:

## MT-2 — Share navigation and restore the viewport

**Given** a verified phone showing Sunday 20 December in Server, increase system font size.
**When** you select Previous, zoom out to 25%, rotate and tap Local, inspect the header.
**Then** Saturday 19 December and 25% remain selected and the compact button announces its current source and destination or wider layouts identify the selected segment.
Return to Server, pick Sunday and step to Monday 21 December.
The new week loads without showing Sunday under Monday.
Today returns to the current local date.
Restore the previous font setting.

Result:

## MT-3 — Inspect read-only activities

**Given** a server day with timed and unscheduled work from the query, use the example Sunday where available.
**When** you tap the 10:00 entry, the final quarter-hour and More options → Off grid, inspect the details and close each dialog.
**Then** the code, time span, duration, notes and tickets match the server, including WI#001 and the midnight endpoint in the example.
The unscheduled item shows 45m without a fabricated start time.
At low zoom nearby activities can be chosen individually.
Try tapping gaps, long pressing and dragging.
The preview offers no editor, resize, Undo, palette, Projects or Totals.

Result:

## MT-4 — Refresh a web change

**Given** a disposable server booking visible on the phone, note its current text and fetch time.
**When** you change its notes in the web editor to "Preview rehearsal", save, switch to Local and back within the week, then press Refresh, compare the results.
**Then** the original snapshot remains until Refresh and the revised notes appear after the validated download.
Local work stays unchanged.
Restore the original server notes through the web editor.

Result:

## MT-5 — Return offline and recover

**Given** a verified cached week and a pending local edit, turn off Tailscale on the test device.
**When** you toggle Local and Server within the week, then request Refresh, tap Local during the request and try Server again, wait for the failure.
**Then** the first toggles reuse the week and Local remains immediately reachable during the download.
The failed request offers guidance and Retry without reporting an empty day.
Reconnect Tailscale and retry.
A validated day with zero activities in the query shows No activities.

Result:

## MT-6 — Disconnect and reconnect

**Given** a verified test device with downloaded activities, note the Serve origin for reconnection.
**When** you start a refresh, open More options → Connection, disconnect, close the dialogs and tap Server again, wait for any late reply.
**Then** the old activities remain cleared and connection setup appears.
Back leaves Local selected.
Reconnect through the existing check and tap Server to obtain a fresh week.
Force-stop and reopen the app to verify startup on Local today.

Result:

## MT-7 — Protect ongoing edits and the sample

**Given** a working local day with a free quarter-hour, tap that gap.
**When** you inspect the pending selection and then cancel it, compare the status area.
**Then** the source selector remains visible and disabled while selection controls replace row two until cancellation.
A failed save retains Retry and Discard before switching is possible.
Use WorkingTimelineUiTest.recoverSaveAndKeepViewAcrossDates for the controlled write failure.
A separate debug sample launch retains its temporary editor without the source selector.

Result:

## MT-8 — Compare the compact header in both sources

**Given** a connected Pixel 6 Pro in portrait at 1440 px and 560 dpi with default text, select Monday 14 December 2026.
Record the pending count and the location of a visible hour label.
**When** you tap the phone icon, then the cloud icon, compare the positions of the controls.
**Then** both sources use exactly two rows.
The first row contains Previous, date, Next, calendar Today, history or centred Refresh, the current source icon and More options.
The second row contains minus, the zoom slider, plus and the percentage reset in approximately three quarters of the width with two lines of status at right.
The source, menu and visible hour stay aligned.
Long press each icon to confirm its tooltip and check the current source and switch destination with TalkBack.
Open status and check the pending count in Local and owner and fetch time in Server.
On a wider screen check the two individually selectable source icons and the selection indicator.

Result:

## MT-9 — Inspect menus and contextual editing

**Given** a verified test installation on a day with a free slot and a server day containing unscheduled work, open More options in both sources.
**When** you inspect each menu, try Connection directly and through About, then return to Local and select an empty slot.
**Then** Projects and Totals appear only in Local and Off grid with the correct count appears in Server.
Connection and About appear in both menus.
The second row temporarily shows the selection and Cancel, and cancelling restores zoom and status without changing the pending count.
Enlarge text on a test device, repeat navigation and verify wrapping preserves touch targets and status details.
Restore the original font setting.

Result:

## Coverage

MT-1, MT-2 and MT-7 cover switching, navigation, accessibility and existing editing behaviour.
MT-3 covers inspection and read-only gestures.
MT-4 through MT-6 cover week reuse, refresh, failures, isolation and disconnection.
MT-1 through MT-7 cover the original Android timeline integration.
MT-8 and MT-9 cover the two-row header revision and the daily timeline accessibility requirement.

## Automated verification on 2026-12-23

The Android debug build, 71 JVM tests and all 88 API 37 emulator tests passed at `ec25a99`.
The emulator ran with animations temporarily disabled and the original settings were restored.
ConnectionDialogTest used a fake mobile transport and a real Room database.
Its state restoration test covers Compose recreation with large text.
Physical rotation during a live request, touch disambiguation on the Pixel and live web changes after Refresh remain unverified.

## Live Pixel verification on 2026-12-23

The Pixel 6 Pro received the debug APK in place and its installed SHA-256 matched the local build at `f0d4dcd`.
The live MyWeek response for 14–20 December contained one TDA1 booking on Monday from 09:00 to 10:00 for Dan.
Server showed that booking and the Read-only label.
After Refresh the fetched time advanced from 17:46 to 17:47.
One automated switch initially left Local visible.
Two subsequent Local and Server round trips preserved 14 December, 100% zoom, the vertical position of the 07:00 label and the 17:47 fetch time.
Both Local views showed three pending edits.
This verifies part of MT-1 and the refresh action in MT-4 without modifying the web booking.
The remaining live scenarios are **unverified**.

## Two-row header rehearsal on 23–24 December 2026

The Pixel 6 Pro received the revised debug APK in place.
The installed APK matched the local SHA-256 checksum `784a127857ef958db7b96d42c9d692c9a6717c97a95bf641a1f5088bb5b7b963`.
The debug build and all 71 JVM tests passed at `f7d8d80`.
The API 37 emulator passed all 90 instrumentation tests after the About test waited for the reopened dialog before pressing Back.
The emulator's original animation settings were restored.
MT-8 has automated coverage for compact control bounds and alignment, both status dialogs and the wider selected source.
MT-9 has automated coverage for off-grid inspection with fixture data, large text at 140%, edit recovery and unchanged local records.

On 24 December the unlocked Pixel showed exactly two rows in Local and Server.
On 14 December both views kept 100% zoom, the 06:00 label centred at y=562 px and the source and menu buttons at identical bounds.
Refresh was centred at x=909 px between the Local history controls.
The live 09:00 TDA1 booking was visible before and after Refresh.
Server details showed the owner and fetch time and Local details showed three pending edits.
Local offered Projects, Totals, Connection and About.
Server offered Connection and About on this day with no off-grid work.
Both direct Connection and About → Connection opened successfully.
On returning to Today, selecting a free slot disabled switching and replaced the second row with selection controls.
Cancel restored zoom and status with three edits pending.
No edits were saved.
Off-grid data and enlarged text were exercised on the emulator only.
TalkBack and long-press tooltips remain unverified on the Pixel.
