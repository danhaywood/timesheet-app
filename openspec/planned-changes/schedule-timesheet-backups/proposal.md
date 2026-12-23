# Schedule regular backups with crontab

[Deployment roadmap](../README.md#deployment-on-the-ubuntu-mac-mini) · Outline proposal

## Scope

Use a root crontab on the Ubuntu mini to run the [backup procedure](../../../backend/runbook-backend-deploy.md#10-back-up-and-prove-you-can-recover) for the installed database.
Choose a documented cadence, quiet window and retention period.
Account for downtime while H2 needs a cold snapshot and use the PostgreSQL backup helper after cutover.

Use absolute paths, prevent overlapping maintenance and check the backup checksum before marking a run successful.
Report failed or missed runs and keep the last verified backup if a new run fails.
Demonstrate unattended execution with cron’s environment and restore a scheduled backup to an isolated store.
