## 1. Protect project history

- [x] 1.1 Replace the boolean project deletion action with confirmed unused-only deletion and remove the cascade implementation and parameter hooks.
- [x] 1.2 Update AdministrationTest and callers to cover unused deletion, cross-owner historical references, deactivation, reactivation and unchanged owner deletion.
- [x] 1.3 Verify atomic deletion evidence, reserved codes and rollback when a booking is added between selection and deletion.

## 2. Manage each client's catalogue

- [x] 2.1 Add scoped project and ticket queries including inactive projects and verify DSP and ECP isolation.
- [x] 2.2 Add contextual creation using existing validation, project defaults, permanent ownership and ticket prefix handling.
- [x] 2.3 Add confirmed contextual deletion with ownership and generation checks, reusing the guarded project and ticket paths.
- [x] 2.4 Test cancellation, cross-client requests, recreated tickets, linked tickets, concurrent attachment and refreshed catalogue snapshots.

## 3. Wicket layout and compatibility

- [x] 3.1 Place the scoped collections and actions on Client tabs alongside Invoicing Periods and show Code once in Identity on Client and Project.
- [x] 3.2 Group Delete Ticket with the global ticket actions and verify the empty Other menu disappears.
- [x] 3.3 Export and review application and trial GraphQL schemas, checking the former project cascade argument is absent and approved mobile and browser operations remain compatible.
- [x] 3.4 Verify backend, viewer trial, contract, shared JVM and WasmJS, web and Android builds and tests against the updated schemas.
- [x] 3.5 Exercise the DSP and ECP scenarios in a signed-in demo browser, check collection refresh and period navigation and update backend guidance on deletion and deactivation.
