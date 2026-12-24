# Independent review of containerise-backend-deployment

Reviewed the proposal, design, delta specifications, implementation, tests and runbook from baseline `f560253` through `25c5859`, including the local task checklist edits.

## Regressions introduced by this change

No findings remain open.

### P2 · Allow a guarded retry after a failed first activation — resolved

The original Compose installer could remove the disposable H2 database, commit the initial PostgreSQL fixtures and then stop the candidate after a transient readiness failure.
At that point the replacement path needed the missing H2 file, fresh installation rejected the populated database and upgrade needed a running backend.
The previous installer had already installed a restartable systemd unit before removing H2 (`backend/deploy/install-service.sh` at `f560253`, lines 76–82).

Rechecked the fix in `822c50b` and its wiring in `25c5859`.
The installer records a pending activation and accepts `--resume` only after checking the release, origin, credentials, volume, host state and database (`backend/deploy/install.py`, lines 45–55, 79–92 and 113–146).
A retry can reuse valid seeded data without repeating H2 removal, while a partially initialised schema without the expected marker requires inspection.
The regression tests cover recovery in `backend/deploy/tests/test_deployment.py`, lines 84–105, and the operator instructions appear in `backend/runbook-backend-deploy.md`, lines 318–321.

## Pre-existing defects

None identified in the reviewed scope.

## Verification and open questions

All 15 offline deployment tests passed with `PYTHONPATH=backend/deploy python3 -B -m unittest discover -s backend/deploy/tests`.
Shell syntax checks and `git diff --check f560253` passed.
This review did not run Docker, Maven or a live deployment.
The local manual test pack includes the guarded retry and refusal of a second resume in MT-5.
Tasks 2.4, 2.5 and 3.4 remain open for Linux readiness and reboot, LAN and tailnet isolation, private sign-in, mobile identity checks, seeded records and Android reconnection.
