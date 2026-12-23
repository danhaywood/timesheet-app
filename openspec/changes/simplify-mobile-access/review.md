# Independent review of simplify-mobile-access

Reviewed `5e7b5eb..a950bf3`, including proposal `2d9bcea`, implementation `16aa16c` and `7d7e4eb`, and the manual test pack.
The working tree was clean before this report.

## Regressions introduced by this change

No open findings.

### P2 · Require the updated upgrade prompt before activation — resolved

The old function at `backend/deploy/upgrade.sh:64-84` in `5e7b5eb` pulls the new release while retaining its original confirmation prompt.
The initial implementation accepted that caller, so an operator could switch to full catalogue access without seeing the new binding warning.
In `7d7e4eb`, `backend/deploy/upgrade.sh:82-93` rejects the old activation argument before shutdown and accepts the updated caller after confirmation.
The first upgrade instructions at `backend/runbook-backend-deploy.md:645-649` and the rehearsal at `openspec/changes/simplify-mobile-access/manual-tests.md:68-71` now load the new prompt before switching.

## Pre-existing defects

None identified in the reviewed paths.

## Verification and open questions

Traced the private request policy, binding recheck, single-owner projection, catalogue filters, Android failure handling and deployment recovery against the baseline and delta specs.
Reviewed the HTTP and restart tests, shared examples and connection retry checks.
Ran `git diff --check 5e7b5eb` and `bash -n backend/deploy/upgrade.sh` successfully.
This was a static review without an independent application build, live Serve request, device test or service switch.
No unresolved requirement gaps identified.
