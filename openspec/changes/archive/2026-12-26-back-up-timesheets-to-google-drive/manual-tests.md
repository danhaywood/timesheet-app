# Google Drive backup acceptance

## Setup

Follow [step 10](../../../../backend/runbook-backend-deploy.md#optional-encrypted-google-drive-copies) using a disposable Ubuntu deployment with the expected mini hostname, a separate Google test account and dedicated test credentials.
Never point acceptance tests at the live mini or production Drive.
Use a test booking for Dan on TDA1 with a known duration and record its receipt.
Capture the baseline with the recovery SQL in the runbook and save the original dataset and restore IDs privately.
Use the installed local scheduler in this test environment to create one verified bundle.
Set `DRIVE=/usr/local/lib/timesheet-drive/backup.pyz`.
Live Drive and real cron checks are *unverified*.

## MT-1 Encrypted scheduled backup export

**Given** the test account and the scheduled fixture above, record the backend start time with `sudo docker inspect -f '{{.State.StartedAt}}' timesheet-backend-1`.

**When** configuring both remotes, initialising once and installing twice, let the next hourly tick run with the checkout unavailable.

**Then** expect one cron entry, unchanged backend start time, a successful status and one completed name from `sudo /usr/bin/python3 -IB "$DRIVE" list`.
Check the Drive web interface for encrypted names and no readable dump or credentials.

Result:

## MT-2 Verified publication and independent export health

**Given** an exported test booking, save its name and create a second local scheduled bundle.

**When** disconnecting the test host from Drive during transfer, inspect the journal and status, reconnect and run the export twice.

**Then** expect visible failure followed by one completed copy per source and no additional local dump.
Incomplete attempts must remain unavailable for recovery.
Run the local status command to confirm its earlier success still holds.

Result:

## MT-3 Independent Drive retention

**Given** fifteen successful disposable exports, an unrelated Drive file and an incomplete attempt.

**When** previewing prune, adding another successful export and submitting the old token, then confirming a new preview.

**Then** the stale token deletes nothing and the current confirmation keeps fourteen newest verified copies, the unrelated file and incomplete attempt.
Verify that local expiry alone left remote copies unchanged.

Result:

## MT-4 Recover on replacement storage

**Given** a second isolated host without the original volume, recover the settings independently from the test password manager.

**When** listing and downloading the first test bundle per step 10, run `sudo sha256sum -c SHA256SUMS` inside the downloaded directory from a private root shell.
Then follow replacement recovery with the source host isolated.

**Then** compare the image ID, migration rows, test booking and receipts against the original baseline.
Check that the dataset ID is preserved, the restore ID changed and both mobile grants are off before activation.
Live Drive recovery is *unverified*.
The disposable equivalent uses `TEST_DRIVE=1 bash backend/deploy/tests/upgrade.sh` on a local Docker test host with rclone and idle ports 5432 and 8080.

Result:

## MT-5 Reject wrong keys

**Given** an isolated replacement host with a disposable copy of the test configuration.

**When** changing only the crypt password in the copy using rclone config, then running list without initialising.

**Then** expect a nonzero result with no recovery or remote writes.
Restore the independently held working credentials and verify that listing succeeds again.

Result:

## MT-6 Recover despite an unrelated damaged copy

**Given** two disposable exports and a private unrelated file in the test settings directory, use the local crypt fixtures to simulate a missing older dump.

**When** running `PYTHONPATH=backend/deploy python3 -B -m unittest discover -s backend/deploy/tests -p test_drive.py` with rclone on PATH.

**Then** the newest intact bundle remains discoverable and downloadable, status and pruning report the damaged older copy, and scratch cleanup preserves the unrelated file.
Actual Drive corruption remains *unverified*.

Result:
