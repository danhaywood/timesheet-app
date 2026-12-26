# Scheduled backup checks

## Setup

Use a disposable Ubuntu test host configured like the mini with its own Compose installation and test credentials.
Keep all disruptive checks off the live mini.
Start in the repository root and follow [step 10](../../../../backend/runbook-backend-deploy.md#10-back-up-and-prove-you-can-recover).
Use `JOB=/usr/local/lib/timesheet-backup/backup.pyz`.
Use `sudo /usr/bin/python3 -IB "$JOB" status` for read-only status.
The run action interrupts the test backend.
Real cron timing and host installation remain *unverified*.

## MT-1 Managed nightly PostgreSQL backup

**Given** a healthy disposable deployment with active cron and a record of unrelated jobs from `sudo ls -l /etc/cron.d`.

**When** running the installer twice, inspecting the cron file and letting cron run overnight with the checkout moved aside.

**Then** expect one 03:15 job, a verified bundle, a healthy backend and a successful status after 04:15.
Return the checkout and run the removal command twice.
Confirm unrelated jobs, bundles and history remain.

Result:

## MT-2 Managed nightly PostgreSQL backup during maintenance

**Given** an installed schedule and a healthy test backend, record `sudo docker inspect -f '{{.State.StartedAt}}' timesheet-backend-1`.

**When** running `sudo flock /run/timesheet-maintenance.lock /usr/bin/python3 -IB "$JOB" run`.

**Then** expect nonzero status, a lock failure and unchanged start time and bundle count.
This end-to-end lock check is *unverified*.

Result:

## MT-3 Managed nightly PostgreSQL backup after stop failure

**Given** the deployment test suite and a simulated Compose stop that raises after a partial stop.

**When** running `PYTHONPATH=backend/deploy python3 -B -m unittest discover -s backend/deploy/tests`.

**Then** expect the partial-stop test to confirm the restart attempt and the timeout and changed-release cases to produce no success marker.
Real service failure injection remains *unverified*.

Result:

## MT-4 Retain verified scheduled recovery points

**Given** a disposable scheduled deployment with a manual backup and a pre-upgrade bundle recorded using `sudo ls -la /var/backups/timesheet`.

**When** running `sudo /usr/bin/python3 -IB "$JOB" run` eight times successfully.

**Then** expect seven markers from `sudo find /var/backups/timesheet -name .scheduled.json` and both original unrelated bundles intact.
Eight real dumps remain *unverified*.

Result:

## MT-5 Local backup health

**Given** an installed test schedule with a previous verified run, disable cron only on the isolated test host for one night.

**When** checking status after 04:15, then restarting cron and performing the step 10 retry.

**Then** expect a nonzero missed-run result with the previous path followed by a healthy status with the new path.
This overnight check remains *unverified*.

Result:

## MT-6 Retain verified scheduled recovery points after a database switch

**Given** a disposable Docker development host with ports 5432 and 8080 unused.

**When** running `bash backend/deploy/tests/upgrade.sh` with the embedded activity and catalogue write fixtures.

**Then** expect the isolated restore confirmation from step 10 and unchanged source selection after all six table comparisons.

Result:

## MT-7 Local backup health after interrupted rotation

**Given** the temporary eight-bundle fixture in `test_partial_deletion_is_retried_on_next_success`.

**When** running `PYTHONPATH=backend/deploy python3 -B -m unittest discover -s backend/deploy/tests -p test_scheduled.py -k partial_deletion`.

**Then** expect the forced second unlink failure to report a cleanup error, followed by successful completion of the pending deletion on the next run.
The test should report OK with seven remaining bundles.
An actual host filesystem failure remains *unverified*.

Result:

MT-2 and MT-4 also check preservation of the existing maintenance lock and standalone backup behaviour.
MT-6 checks the existing restore and upgrade paths alongside scheduled recovery.
