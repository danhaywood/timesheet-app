## Context

The [scheduled helper](../../../../backend/deploy/scheduled.py) marks a successful private directory after checking the release, dump and backend restart.
Each contains five payloads, SHA256SUMS and .scheduled.json.
The [restore helper](../../../../backend/deploy/maintenance.py) deliberately checks the original storage identity, bootstrap and origin.
A lost disk needs a separate recovery procedure.

## Goals / Non-Goals

- Recover a recent verified week and operation receipts after losing the mini.
- Keep local backups and maintenance independent of network availability.
- Exclude continuous replication, new app authentication, remote notifications and automatic production failover.

## Decisions

### Run a separate opt-in job

Install a root-controlled helper and a dedicated cron entry at minute 45 each hour, starting with the next tick after enablement.
This gives a normal first opportunity at 03:45 after the 03:15 local job.
Use absolute paths, a private umask and a separate nonblocking lock shared with remote pruning.
Never call the local backup command, stop services or hold the maintenance lock.
Select the newest eligible bundle first and catch up on older outstanding bundles still retained locally.
Record verified exports by source name and manifest digest so idle ticks can exit locally.
Do not export arbitrary directories, manual backups or upgrade snapshots.

Copy only the seven expected regular files to one private temporary directory outside local rotation.
Recheck the source marker, staged checksums, manifest binding and file set before upload.
If rotation wins the race, discard staging and report the missing source.
Avoid hard links because the local scheduler rejects multiply linked files.
Clean up staging after attempts and recover abandoned staging safely on restart.

### Encrypt through rclone

Configure a dedicated [Google Drive remote](https://rclone.org/drive/) using [headless authorisation](https://rclone.org/remote_setup/) and a named [crypt remote](https://rclone.org/crypt/) with standard file and directory name encryption.
Prefer drive.file scope and retain the OAuth client identity needed to see files after recovery.
Validate the crypt wrapper and its dedicated Drive destination before any write, refusing plain destinations and unexpected configuration.
Keep the writable token configuration and crypt secrets in a private root-only location outside the checkout and bundle.
Store the crypt password, secondary password, remote settings, account recovery details and deployment credentials independently in the operator’s password manager.
Never emit secrets or raw configuration into logs or command arguments.

### Publish only verified bundles

Use the source UTC date and unique directory name under a dedicated versioned prefix.
Copy into a unique attempt directory and compare the exact decrypted file set and bytes using [rclone check --download](https://rclone.org/commands/rclone_check/).
Publish an encrypted completion record last binding the source name and SHA-256 digests of all seven files, then read it back.
Discovery accepts only complete, unambiguous sets and works without local history.
After interruption, reconcile any matching completion before retrying and never overwrite a conflicting copy.
Ignore partial attempts during recovery and list them for separate operator inspection.
Bound transfer duration and retries per invocation so the next hourly run can try again.

### Keep local and remote health separate

Log sanitised outcomes and persist last attempt, last verified source, completion time and pending or lost exports.
An independent read-only check compares local history against completion records on Drive.
Return nonzero on access failure, conflicting evidence, failed transfer or a scheduled success still missing remotely two hours after local completion.
Report the absence of a new local backup separately using the existing local health check.
A later successful upload must leave any expired unexported source visible for acknowledgement.

### Keep fourteen remote recovery points

Offer a read-only preview and explicitly confirmed prune of older verified copies, ordered by source completion time.
Recheck the candidate set and newest retained copy before removal and abort on ambiguity, changes or verification failure.
Leave unknown entries, incomplete attempts and unrelated Drive data alone.
Local cleanup never triggers a remote deletion.
Budget for fourteen full images plus dumps, incoming transfers, partial copies and Drive trash.
Storage grows until the operator prunes it.

### Recover without the original volume

On an isolated compatible replacement host reconstruct access from separately held settings and select a completed export directly from Drive.
Download into a fresh private directory and check paths, completeness, digests, dump catalogue and release metadata before loading the saved image.
Use fresh PostgreSQL 16 storage and roles with the saved bootstrap and separately provisioned credentials.
Verify the PostgreSQL image against the recorded identity and fail clearly if unavailable.
Restore into a new database and compare Flyway history, catalogue IDs, bookings and receipts before starting the matched application privately.
Preserve dataset identity and rotate restore identity for replacement, keeping mobile writes disabled pending baseline review.
Use a fresh dataset identity for a disposable independent clone.
Leave the existing same-host restore safeguards intact.

## Risks / Trade-offs

- Full read-back doubles transfer traffic but checks the actual decrypted copy.
- Lost crypt secrets can make all copies unusable, so rehearse recovery without the mini’s configuration.
- Drive access permits deletion and offers no guarantee against account compromise.
- A prolonged outage can exceed seven local successes, so report gaps explicitly.

## Migration Plan

Install and configure separately after a verified local run.
Rehearse with test data and a disposable destination before enabling production uploads.
Disable by removing just the managed export schedule and helper while retaining both backup sets and recovery material.

## Open Questions

Does the target Drive account have space for fourteen full bundles plus growth and trash?
