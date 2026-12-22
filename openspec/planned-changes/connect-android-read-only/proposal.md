# Connect Android and download a read-only week

[Activity 24c.7 on the roadmap](../README.md) · [Mobile sync plan](../synchronise-timesheets/proposal.md) · Outline proposal

## Scope

Execute the 24c.2 query with the shared Apollo models from 24c.3 and Android mappings from 24c.5.
Validate the complete response before displaying a week and reject partial GraphQL results.
Provide connection settings, sign-in and logout using the owner-scoped authentication agreed in 24c.6.
Fetch Dan’s selected week and catalogue into an isolated read-only preview, preserving exact values, unscheduled time and all local work.
Include the nullable [default ticket prefix](../../specs/client-ticket-prefix/spec.md) for each client and preserve existing ticket numbers exactly.
Keep subcontractor time out of the preview.
Map stable identities, reconcile starter UUIDs and identify ambiguous matches or unsupported records before enabling uploads.
Review existing local records separately from the edits tracked since 24b to prevent duplicate uploads.
Apply the identity and deletion rules retained in 24c.2 when reporting incompatible records.

## Demonstration

Sign in, inspect a week containing booked and empty days, then go offline.
Verify that local edits and the queue survive a failed read or expired session and that no server writes occurred.
