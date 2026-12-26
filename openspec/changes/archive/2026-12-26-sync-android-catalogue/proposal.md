## Why

Android captures offline work but its catalogue refresh cannot publish a new project or reconcile an edit with a web correction.
[24d.1d.2](../../../planned-changes/sync-android-edits/proposal.md#24d1d2-complete-bidirectional-catalogue-sync) delivers a usable manual catalogue sync in one release so that Dan can work on either device without reviewing every difference.

## What Changes

- Replace **Refresh catalogue** with **Sync** in Local overflow and clearly identify the catalogue-only scope.
- Download the complete catalogue on each pass and deliver authorised client, project and ticket changes, including unused records.
- Keep independent edits, prefer the web correction when the same field conflicts and retain displaced phone values in local history.
- Preserve ambiguous records and their bookings, report the reason and continue unrelated work.
- Retry interrupted deliveries safely and distinguish pending logical edits from corrections and unresolved records.
- Show a brief result with optional details and keep confirmation for first association and exceptional recovery.
  Omit a comparison preview and routine conflict prompts.

## Capabilities

### New Capabilities

- `android-catalogue-sync` covers three-way reconciliation, conditional delivery, recovery and correction history.

### Modified Capabilities

- `android-catalogue-refresh` extends the full download into one manual pass with safe application and result feedback.
- `android-catalogue-association` limits mutations to verified routine sync and preserves read-only association and recovery.
- `android-week-preview` changes the Local menu label and keeps Server refresh independent.
- `pending-edits` accounts for real catalogue receipts, partial delivery and automatic resolutions.

## Impact

Extend Android Room, the pending queue, private transport and Compose UI using the existing [catalogue protocol](../../../../contract/catalogue.md) and shared Kotlin codecs.
Enable writes only with the explicit Wicket catalogue grant.
No backend, web editor or wire changes are required.
[24d.2b](../../../planned-changes/sync-android-activities/proposal.md) extends Sync to activities, with uploads gated on 24c.7e and the two-editor rehearsal.
Background scheduling remains in 24e.
