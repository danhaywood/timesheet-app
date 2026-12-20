# Edit the timesheet on the web

[Roadmap](../README.md) · Outline proposal

## Why

The same working day should be available through the future Java web application.

## Proposed scope

Build an authenticated Apache Causeway application on the VPS for projects and timesheet entries. Enforce the agreed interval rules and expose the synchronization contract. Keep the Android interaction model independent of the server's domain objects.

Maintain [clients](../../changes/archive/2026-12-20-manage-clients/proposal.md) separately in Causeway and require each project to reference one client in the web UI and API.
Extend the Causeway Project with the [ticket sharing flag](../tag-activities-with-tickets/proposal.md) and support zero or more ticket tags per activity.
Allow for optional ticket details when exporting timesheets.
Enforce ticket scope when suggesting, creating and assigning tickets through the web UI and API.

## Demonstration

Create a project and allocation through the web UI. Retrieve the change through the contract, update it and check the web view. Demonstrate rejection of overlapping work and unauthorised access.
