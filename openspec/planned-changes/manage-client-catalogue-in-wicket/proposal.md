# Manage projects and tickets from a client in Wicket

[Causeway Wicket administration](../README.md#causeway-wicket-administration) · Outline proposal

## Scope

- In the [Wicket menu layout](../../../backend/webapp/src/main/resources/menubars.layout.xml), place **Delete Ticket** alongside **Tickets** and **Create Ticket** under **Clients, Projects & Tickets**.
  The action should appear once and the empty **Other** menu should disappear.
- Add **Projects** and **Tickets** collections to the Client page alongside the existing invoicing periods.
  Each collection lists only records belonging to the open client.
  Provide create and delete actions on each collection, using the open client automatically.
  Refresh the relevant collection after each change.
- Ask for confirmation before deletion and reject attempts to delete another client’s records.
  Preserve the existing safeguard for tickets linked to bookings.
  Allow deletion of unused projects and retain the option to deactivate projects with booking history.
- Place the immutable **Code** property in the **Identity** fieldset of both [Client](../../../backend/module-timesheet/src/main/resources/com/danhaywood/timesheetapp/Client.layout.xml) and [Project](../../../backend/module-timesheet/src/main/resources/com/danhaywood/timesheetapp/Project.layout.xml).
  Keep each code read-only and show it only once.

## Demonstration

Open DSP, create a project and a ticket from their respective collections and verify neither appears on ECP.
Check the identity fields on DSP and the new project.
Cancel a deletion, then confirm deletion of unused records and verify the lists after reopening DSP.
Attempt to delete a project and ticket used by an existing booking and verify that the booking and both references survive.
Check that **Delete Ticket** appears with the other ticket actions and **Other** has disappeared.
