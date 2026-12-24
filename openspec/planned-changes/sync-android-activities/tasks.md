## 4. Android integration after 24d.1d.5

- [ ] 4.1 Extend the 24d.1d.1 association and migrate Room after 24d.1d.5, preserving confirmed identity, offline bookings, drafts, pending states and completed catalogue deliveries.
- [ ] 4.2 Extend the 24d.1d.2 comparison preview and 24d.1d.4 reconciliation history with agreed and downloaded activity values, scoped cursors and tombstones, verifying preview remains read-only.
- [ ] 4.3 Implement first association, transactional page application and snapshot recovery with tests for interruption, expired cursors, connection changes, missing bases and local edits during download.
- [ ] 4.4 Extend the 24d.1d.3 tracker with frozen activity commands, mixed dependencies and deferred catalogue deletions, allowing independent work past unresolved references.
- [ ] 4.5 Test upgrade with an accepted ticket and pending booking, preserving one logical edit and retrying only its outstanding part while keeping simulated deliveries isolated.
- [ ] 4.6 Resume frozen deliveries before comparison, apply matching receipts and explicit resolutions atomically and retain newer edits, dependent Undo and Redo across restart.
- [ ] 4.7 Extend the 24d.1d.5 **Sync catalogue** action to **Sync** with one summary, optional preview, correction history and separate reporting warnings while preserving independent Server refresh.
- [ ] 4.8 Verify catalogue sync still works before activity support and with activity writes disabled, including pending bookings and independently authorised catalogue uploads.

## 5. End-to-end acceptance

- [ ] 5.1 Require completion of 24c.7e and exercise the same overlapping day in both editors before enabling activity uploads and verify that independent clashes remain visible, individually correctable and separate from delivery status.
- [ ] 5.2 Rehearse offline changes across dates, interrupted mixed delivery, lost replies, concurrent web corrections, both deletion races, overlapping bookings and an unchanged repeat pass against a disposable deployment.
