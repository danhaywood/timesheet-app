## 4. Android integration after 24d.1d.2

- [x] 4.1 Extend the 24d.1d.1 association and migrate Room 17 additively, preserving confirmed identity, offline bookings, drafts, pending states and completed catalogue deliveries.
- [x] 4.2 Extend the 24d.1d.2 comparison and correction history with agreed and downloaded activity values, scoped cursors and tombstones, verifying Server preview remains read-only.
- [x] 4.3 Implement first activity association and ActivityComparison, transactional page application and snapshot recovery with tests for interruption, expired cursors, connection changes, missing bases and local edits during download.
- [x] 4.4 Extend the 24d.1d.2 tracker with frozen activity commands, mixed dependencies and deferred catalogue deletions, allowing independent work past unresolved references.
- [x] 4.5 Test upgrade with an accepted ticket and pending booking, preserving one logical edit and retrying only its outstanding part while keeping simulated deliveries isolated.
- [x] 4.6 Resume frozen deliveries before comparison, apply matching receipts and explicit resolutions atomically and retain newer edits, dependent Undo and Redo across restart.
- [x] 4.7 Extend the 24d.1d.2 **Sync** action to activities with one summary, correction history and separate reporting warnings while preserving independent Server refresh.
- [x] 4.8 Verify catalogue sync still works before activity support and with activity writes disabled, including pending bookings and independently authorised catalogue uploads.
- [x] 4.9 Test ActivityComparison with independent fields, conflicting intervals, omitted and cleared ticket membership, paired adjustments and durable history for web overrides.

## 5. End-to-end acceptance

- [x] 5.1 Use the archived 24c.7e editor from main and exercise the same overlapping day in both editors before enabling activity uploads and verify that independent clashes remain visible, individually correctable and separate from delivery status.
- [x] 5.2 Rehearse offline changes across dates, interrupted mixed delivery, lost replies, concurrent web corrections, both deletion races, overlapping bookings and an unchanged repeat pass against a disposable deployment.
