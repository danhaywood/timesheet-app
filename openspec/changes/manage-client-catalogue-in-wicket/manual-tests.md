# Wicket client catalogue checks

## Setup

Run from the worktree root with JDK 21 and Maven.

```sh
mvn -B -f backend/pom.xml -pl webapp -am -DskipTests package
TIMESHEET_PASSWORD=local-demo java -jar backend/webapp/target/webapp-*-exec.jar \
  --spring.profiles.active=demo --server.address=127.0.0.1 --server.port=8080 \
  '--spring.datasource.url=jdbc:h2:mem:catalogueDemo;DATABASE_TO_UPPER=false'
```

Use a free local port and sign in at [Wicket](http://127.0.0.1:8080/wicket/) as `owner` with `local-demo`.
Use **Clients, Projects & Tickets → Clients** to open a client.
Restart the application for fresh data before each scenario because deleted project codes stay reserved.
Use only the disposable demo for these checks.

## MT-1 — Navigation and identity

**Given** the signed-in operator and the DSP starter client.
**When** inspect the catalogue menu, open DSP, open Invoicing Periods and then follow TDA1 from Projects.
**Then** Delete Ticket appears once after Create Ticket and there is no empty Other menu.
DSP's December 2026 periods remain accessible.
Each Identity panel shows one read-only Code, DSP or TDA1 respectively, and Metadata retains the UUID.

Result:

## MT-2 — Create records in context

**Given** DSP with prefix WI# and no WK26 project or WI#1234567 ticket.
**When** use Create Project in Projects with name Wicket Check, code WK26 and the default colour.
Use Create Ticket in Tickets with number 1234567.
Inspect ECP and reopen DSP.
**Then** each action returns to DSP and the relevant collection refreshes without client selection.
DSP alone shows WICKET CHECK with code WK26 and the ticket WI#1234567.

Result:

## MT-3 — Cancel and confirm

**Given** unused DSP records created as in MT-2 on a fresh database.
**When** use Delete Project for WICKET CHECK and Delete Ticket for WI#1234567, cancelling each action before confirming.
Reopen DSP, repeat each deletion and confirm.
**Then** cancellation leaves each record present and confirmation removes it from the list immediately and on reopening.
Creating another project with code WK26 remains prohibited.

Result:

## MT-4 — Protect a referenced project and ticket

**Given** Dan's DSP booking on 14 December 2026 uses TDA1 and DEMO-101.
**When** attempt to delete TDA1 from DSP, then inspect Delete on TDA1 itself.
Attempt to delete DEMO-101 from DSP and the global menu.
**Then** the project actions direct the operator to deactivation and offer no related-data option.
The ticket is protected by its booking link.
Deactivating TDA1 preserves the entry and its ticket, leaves TDA1 in the client list and still prevents deletion.

Result:

## MT-5 — Verify stale choices and sync evidence

**Given** a stopped demo and an isolated test database created by AdministrationTest.
**When** run the following command from the root.

```sh
mvn -B -f backend/pom.xml -pl webapp-tests -am -Dtest=AdministrationTest -Dsurefire.failIfNoSpecifiedTests=false test
```

**Then** clientActionsCheckOwnershipAndGeneration rejects ECP requests for DSP records and protects the replacement ticket.
bookingAfterSelectionPreventsBothClientDeletions preserves Seb's historical activity and ticket and produces no false deletion markers.
onlyOwnerDeletionCanRemoveRelatedBookings independently exercises owner deletion, inactive project protection and direct unused project deletion.

Result:

## Coverage and verification

MT-1 covers catalogue navigation and identity layout.
MT-2, MT-3 and MT-5 cover scoped collection actions.
MT-3 through MT-5 cover non-cascading removal and the changed action signature.
Chrome checks on the local demo covered the menu, identity fields, periods, both creations, ECP project isolation, cancellation, confirmed deletion, TDA1 protection on both pages and linked ticket refusal on DSP.
Chrome also verified both Metadata tabs, ECP ticket isolation, global linked-ticket refusal, the inactive project listing and reserved-code rejection.
Real simultaneous browser submissions remain *unverified*.
The automated tests cover the deletion rules and code reservation.
