# Manage projects and tickets from the Android client page

[Activity 24c.5b](../README.md#android-and-web-synchronisation) · Outline proposal

## Why

A project code is enough to identify a project.
Tickets belong to a client and can be used across its projects.

## Proposed scope

- Use the project code wherever Android displays or selects a project and remove the separate project name field.
  Keep the optional description, colour and existing rules for unique, permanent codes.
- List the client’s active projects by code on the client page.
  Keep archived projects available in historical bookings and reports.
- Add an **Add project** button on the client page that opens project creation with that client selected.
  Return to the client page after saving or cancelling and show newly saved projects immediately.
- Show the client’s ten most recently used tickets, most recent first, with **View all** for the full searchable list including unused tickets.
  Move ticket management off the project page and retain the activity editor’s ticket picker.

## Compatibility

The current Room schema and weekly exchange carry a separate project name.
Plan how to preserve existing records and supply the code for new projects wherever a name is still required.
The Android changes can proceed independently of mobile authentication.

## Demonstration

Open DSP with active and archived projects and more than ten tickets.
Check that only active DSP projects appear and that older and unused tickets are reachable through **View all**.
Create a project from DSP using only a code and verify that it appears under DSP and in the palette.
Open the project and confirm there is no separate name field or ticket list.
