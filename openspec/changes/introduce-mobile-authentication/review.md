# Independent review of introduce-mobile-authentication

Reviewed the local implementation against `7e8b256` on `backend`, including the untracked mobile policy, authorizor, tests, MyWeek document and samples.
The proposal starts at `233d689`.
The follow-up review included the deployment guide and contract documentation.

## Regressions introduced by this change

### P2 Encode permitted client codes without delimiter ambiguity — resolved

The original implementation split every comma even though client codes can contain commas.
The revised `backend/webapp/src/main/java/com/danhaywood/timesheetapp/MobileAccess.java:35–48` requires a JSON array of strings and validates each code independently.
`backend/webapp-tests/src/test/java/com/danhaywood/timesheetapp/MobileAccessTest.java:107–123` checks that a combined code selects only its own client and that invalid, duplicate or unresolved entries deny access.
The environment example in `backend/runbook-backend-deploy.md` uses the matching array syntax.

## Pre-existing defects

No independent findings.

## Verification and open questions

Traced the two policy branches in `backend/webapp/src/main/java/com/danhaywood/timesheetapp/EditorAccess.java:87–120,220–243` through the Causeway role mapping, binding recheck and scoped projection.
The mobile principal is distinct from the browser operator.
The recheck compares the resolved owner and login with the initial principal and the existing projection restricts projects and tickets by client.
Inspected the denial tests, browser session checks, restart test, query adapter and generated request assertions.
The mobile filter captures the request body and the operation interceptor checks the exact JSON envelope before resolving the grant.
`backend/webapp-tests/src/test/java/com/danhaywood/timesheetapp/MobileAccessTest.java:81–100` covers extra owner and email fields both at the top level and inside variables.
The deployment notes and mobile contract distinguish loss of connectivity from identity denial and a valid empty week.
No findings remain open after static recheck.

Ran `git diff --check 7e8b256` and inspected both request fixtures and the response using a JSON parser.
Both requests carry only the Monday variable and their documents are below 4096 characters.
The response shows Dan, seven days and the DSP and UNUSED clients.
No builds, live HTTP tests, device checks or Tailscale deployment rehearsals were run independently.
The real proxy boundary, private reachability and device revocation still require deployment verification.
