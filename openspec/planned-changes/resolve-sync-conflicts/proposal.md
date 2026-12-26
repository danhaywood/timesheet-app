# Run background sync and recover interrupted work

[Roadmap](../README.md#android-and-web-synchronisation) · 24e · [Mobile sync plan](../synchronise-timesheets/proposal.md) · [Combined proposal](../../changes/automate-android-sync/proposal.md)

Dan primarily records time on Android and occasionally corrects it on the web.
Save every edit locally first and keep the timeline usable offline.
Reuse the [catalogue](../../changes/archive/2026-12-26-sync-android-catalogue/proposal.md) and [activity](../../changes/archive/2026-12-26-sync-android-activities/proposal.md) exchanges from manual **Sync**.

## Automatic sync and timeline status

### Hybrid scheduling (option C)

| Trigger | Behaviour |
|---|---|
| Successful local edit, including Undo or Redo | Schedule sync 30 seconds after the last committed edit and restart the timer on each further save. |
| App moves into the background | Schedule outstanding work promptly, even during the 30-second delay. |
| App opens or resumes | Sync if work is pending, no successful exchange is recorded or the last success was over five minutes ago. |
| Connectivity returns | Resume eligible pending work. |
| Otherwise | Schedule an approximately hourly pass to pick up web corrections even with zero pending edits. |
| Local **Sync** or **Sync now** | Bypass the delay and start immediately when safe, joining an existing pass if one is running. |

WorkManager is the proposed choice for durable background scheduling, connectivity constraints and retry backoff.
Treat background timings as targets subject to Android scheduling.
Coordinate all triggers through one exchange at a time and retain work saved during a pass for follow-up.
Protect open drafts and gestures, deferring changes that would displace an editor until save or cancel.
Keep Server week refresh independent and read-only.

Fetch the complete authorised catalogue and incremental activity pages, using a snapshot on first sync or cursor expiry.
Retry transient failures with increasing delays and replay uncertain uploads with their original frozen operation and payload.
Preserve web precedence, independent edits and correction history.
Persist sync progress, last successful exchange times and outstanding reasons for the outstanding work screen.
Respect the separate catalogue and activity grants from the first automatic pass.
Pause affected writes when permission is absent and continue authorised reads and independent deliveries.
Require review before resuming against changed installation identity.

### Compact timeline feedback (option B)

Keep the two-row header and use the existing tappable status area beside the zoom control.
Give local save failures and unsaved edits priority over sync feedback.
Keep routine background work quiet and reserve the results dialog for manual requests.

| Local state | First line | Second line |
|---|---|---|
| Successful exchange with no outstanding edits | Synced | 14:32 |
| Waiting after a save | Saved locally | 3 pending |
| Exchange in progress | Syncing… | 3 pending |
| Known offline with queued work | Offline | 3 pending |
| A booking needs intervention | Needs attention | 2 pending |
| Connection requires intervention | Reconnect | 3 pending |

Use the last successful exchange time for freshness and never infer success from an empty queue.
Retain the accessible pending count across all dates, counting each logical save once.
Keep Server’s read-only label and fetch time.
Tapping Local status shows local persistence, sync freshness, pending work, permissions, correction history, reporting warnings and **Sync now**.
Keep **Sync** in Local overflow.

### Automatic sync demonstration

Make several edits to one booking and verify one scheduled pass after 30 quiet seconds.
Interrupt an upload, restart offline, edit another day and reconnect.
Verify convergence without duplicate writes or loss of a later web correction.
Recover from an expired cursor with pending work intact.
Check that manual Sync during a background pass cannot start a competing delivery and that a web correction cannot displace an active draft.

## Outstanding work and recovery

Open **Outstanding work** from Local status to inspect blocked edits, ordinary waiting edits and catalogue discrepancies separately.
Show the affected date, time, project, attempted values and reason where applicable.
Offer relevant actions such as opening the booking or project, checking Connection and retrying after correction.
Reuse the normal editors and give a corrected replacement a fresh operation UUID and current revisions.
Retain the original attempt and keep the logical edit pending until all parts are acknowledged or explicitly resolved.

| Situation | Response |
|---|---|
| Temporary outage or lost reply | Recover automatically with backoff. |
| Missing permission | Explain which grant is needed and recheck it on subsequent reads. |
| Missing, replaced or incompatible reference | Hold dependent work and let unrelated edits proceed. |
| Changed owner, dataset or restore identity | Suspend the affected exchange and guide the user through verification or recovery. |
| Web override | Retain the displaced phone values in correction history. |
| Overlap or ticket reporting issue | Show a reporting warning separately and avoid triggering repeated uploads. |

Keep an unused missing project such as BA-M-ESTUIX visible in details without a permanent timeline warning.
If a booking depends on it, surface the blocked booking on the timeline.
Reconsider structural failures when the relevant data, permission or identity changes.
Leave the exact remedies for an unmatched catalogue record open for the outstanding work screen, including when publishing, explicit reassociation or removal would be safe.

### Recovery demonstration

Start with an unused missing project and zero pending edits.
Create a dependent booking and an unrelated booking on another date.
Verify that only the dependent booking remains pending after sync and that its attempted values and reason survive restart.
Correct its project through the booking editor and verify delivery once.
Confirm an independent reporting overlap remains visible with zero pending edits.
