# Independent review of migrate-backend-to-postgresql

Reviewed `f6186ff..8479533`, including proposal `67ff56f`, implementation commits `e9044f1`, `d1fc7bf` and `004037d`, and the seven manual scenarios.
The working tree was clean before writing this report.

## Regressions introduced by this change

No open findings.

### P2 · Allow an empty override directory after H2 rehearsal — resolved

The baseline runbook at `backend/runbook-backend-deploy.md:564,608` creates the systemd drop-in directory and moves the rehearsal override out on completion.
The initial PostgreSQL maintenance guard rejected the remaining empty directory, blocking the documented H2 switch.
In `004037d`, `backend/deploy/backup.sh:7-10` permits an empty directory and rejects overrides.
The regression scenario at `backend/deploy/tests/activation.bash:71-78` checks both states.

### P3 · Check the original mobile owner after a rename — resolved

The initial seeded-owner check relied on the display name Dan, which can change after installation.
At `backend/deploy/check-https.sh:26-34` the operator can now verify the original owner UUID during upgrades and restores as documented in `backend/runbook-backend-deploy.md:483-484`.
The test at `backend/deploy/tests/test_https.py:8-30` accepts a renamed owner and rejects the wrong UUID.

## Pre-existing defects

None identified in the reviewed paths.

## Verification and open questions

Reviewed production startup, fixture isolation and concurrency, separate Flyway histories, H2 disposal, dump verification, activation and recovery against the baseline and delta specs.
Ran `git diff --check f6186ff`, Bash syntax checks for deployment and test scripts and all four Python deployment unit tests successfully.
I did not independently run Maven, Docker, a live PostgreSQL instance, the physical mini or Pixel checks.
No unresolved requirement gaps identified.
