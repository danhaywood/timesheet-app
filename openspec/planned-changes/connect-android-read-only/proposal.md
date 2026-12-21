# Connect Android and download a read-only week

[Activity 24c on the roadmap](../README.md) · [Mobile sync plan](../synchronise-timesheets/proposal.md) · Outline proposal

## Scope

Connect to the [Activity 18 API](../../specs/timesheet-web-api/spec.md) with authenticated owner-scoped GraphQL Simple reads.
Agree mobile authentication, expiry, logout and connection settings with the backend.
Fetch Dan’s selected week and catalogue into an isolated read-only preview, preserving exact values, unscheduled time and all local work.
Include the nullable [default ticket prefix](../../specs/client-ticket-prefix/spec.md) for each client and preserve existing ticket numbers exactly.
Keep subcontractor time out of the preview.
Map stable identities, reconcile starter UUIDs and identify ambiguous matches or unsupported records before enabling uploads.
Review existing local records separately from the edits tracked since 24b to prevent duplicate uploads.
Before first connection, agree how Causeway and the shared contract will exchange [project descriptions and protected ticket deletions](../../changes/archive/2026-12-21-refine-android-catalogue/proposal.md).
Align ticket identity examples in the shared contract with Causeway’s uppercase rules.

## Demonstration

Sign in, inspect a week containing booked and empty days, then go offline.
Verify that local edits and the queue survive a failed read or expired session and that no server writes occurred.
