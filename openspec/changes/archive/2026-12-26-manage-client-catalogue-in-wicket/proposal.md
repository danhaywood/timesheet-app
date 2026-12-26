## Why

Operators currently leave the Client page to manage its catalogue, and deleting a project can also erase bookings across owners and dates.
Managing records in context and protecting every referenced project keeps historical work intact as catalogue changes synchronise.

## What Changes

- Add Projects and Tickets tabs alongside Invoicing Periods on Client, with scoped creation, confirmed deletion and refreshed collections.
- **BREAKING** Remove cascading project deletion from the domain and every administration action, including the existing Project page.
  Deleting a referenced project always fails and the operator can deactivate it instead.
- Preserve linked tickets, project code reservations and transactional deletion records used by sync.
- Place Delete Ticket with the existing ticket actions and remove the resulting empty Other menu.
- Show the read-only Code once in Identity on Client and Project and keep technical identifiers in Metadata.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `timesheet-domain` adds client-scoped Wicket catalogue management and requires safe deletion across project and ticket actions.

## Impact

This [administration change](../../../planned-changes/README.md#causeway-wicket-administration) affects Causeway domain actions, Wicket layouts, backend tests and the backend guide.
Removing the project action parameter breaks direct callers of the old signature and requires refreshed application and trial GraphQL schemas.
Owner deletion remains separate and unchanged.
No changes are planned to stored data, database schemas, mobile grants, approved sync operations, Android or the weekly editor.
