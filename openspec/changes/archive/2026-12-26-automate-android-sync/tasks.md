## 1. Shared coordinator and durable status

- [x] 1.1 Add a Room 18 upgrade test and additive migration for scoped scheduling state, exchange outcomes, permissions and outstanding reasons while preserving attempts, baselines and cursors.
- [x] 1.2 Extract the manual exchange from BackendConnection into a shared coordinator and test simultaneous worker, manual and rotation requests against one running exchange.
- [x] 1.3 Guard dispatch and commit against stale connections, changed identity and unsafe editing, including disconnect and reconnect to the same address.
- [x] 1.4 Persist partial progress, complete success times and interrupted runs without clearing later saves or reporting false success.

## 2. Scheduling and retries

- [x] 2.1 Add WorkManager and an injectable clock and scheduler, with eligibility checks for setup, association, disconnected stores and the isolated sample.
- [x] 2.2 Record committed changes and implement the restartable 30-second delay, including Undo and Redo, with tests excluding drafts and incoming writes.
- [x] 2.3 Coordinate backgrounding, five-minute resume freshness, reconnect, hourly polling and immediate manual requests without cancelling active deliveries.
- [x] 2.4 Recover unqueued work after process death, back off transient failures and resume eligible frozen attempts while respecting separate grants and definitive rejections.

## 3. Timeline and dashboard

- [x] 3.1 Present compact Local freshness, progress, pending counts and actionable failures with local save recovery taking priority.
- [x] 3.2 Extend the status dialog with durable per-channel outcomes, permissions, Sync now, outstanding work, correction history and reporting warnings.
- [x] 3.3 Verify the two-row Pixel header, accessible labels, enlarged text, quiet background operation and independent read-only Server refresh.

## 4. Outstanding work and corrective actions

- [x] 4.1 Group waiting saves, blocked edits and catalogue discrepancies across dates with durable reasons and attempted values, counting mixed and paired saves once.
- [x] 4.2 Route users to the appropriate existing booking, project, connection or recovery screen with stale selection checks and safe return navigation.
- [x] 4.3 Recompare after a correction, permission or dependency change, retaining original attempts and issuing fresh commands only for eligible replacements.
- [x] 4.4 Verify an unused missing project stays informational, a dependent edit becomes actionable and correcting that booking preserves unrelated work and catalogue identities.

## 5. Recovery and acceptance

- [x] 5.1 Rehearse interrupted mixed delivery, offline restart, concurrent web correction, cursor expiry and unchanged repeat passes against disposable data.
- [x] 5.2 Exercise foreground and background handover during editing, rotation, delayed responses and failed local saves on the emulator.
- [x] 5.3 Verify the Pixel upgrade and live read-only status against the mini, using separately authorised test data for any live writes and restoring prior grants afterwards.
