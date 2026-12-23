## Context

The [typed operation](../../../../contract/graphql/TypedWeek.graphql) returns one owner.
The old Week string also supplies owner choices, embeds clients in projects and supplies WeekView records for DayEdits comparisons.
The [shared library](../../../../shared/src/commonMain/kotlin/) already handles validation, exact integers and delivery outcomes.

## Goals / Non-Goals

Replace the connected read and preserve safe edits from draft creation through receipt replay.
Keep the standalone preview, canonical fixtures and Android mappings independent.
Exclude mobile credentials, offline queues and generated mutations.

## Decisions

### Discover owners before loading a week

Add a small named GraphQL Simple operation for authorised IDs, labels and the preferred ID using the same WeekGrants scope as TypedWeek.
Embedding choices in TypedWeek would require an owner before discovery and change both consumers.
Retain a still-authorised selection on refresh and otherwise use the authorised preference or first permitted owner.
Clear inaccessible data and skip the week query when scope is empty.
Recheck grants on every read, Save and replay including affected clients.

### Validate before publishing

Send WeekRequest.body() through the existing authenticated same-origin transport.
Pass the browser response buffer as bytes to the originating WeekRequest.decode so JavaScript cannot round Long values.
Gate both discovery and week results, including failures, by load sequence and selection.
Publish the complete generated model to ConnectedWeek in one step.
Keep any previous valid view labelled with its actual selection during retry and clear private state on authentication failure.
Index references by UUID and total activity seconds once, preserving null starts and historical projects.

### Freeze the original comparison data

At draft creation capture DayBase, project and client versions and referenced ticket snapshots from that validated week.
Join clients by ID and map activity and link revisions to their Save versions.
Compare persisted inputs by identity and revision in DayEdits, excluding derived display status from equality because TypedWeek carries only readiness.
Test equivalence against WeekView including incomplete allocations and ordering.
Capture destination dependencies from the same snapshot when selected.
Never rebuild a stale command from refreshed catalogue values.

Extend DaySave with optional destination project and transfer data and affected ticket revisions, omitted by default for existing commands.
A transfer identifies the source activity, link and destination activity on the base day.
Use an explicit move because removal followed by addition loses link identity.
Keep untouched patch fields absent, cleared notes null and cleared membership empty.
Save the encoded input until a matching complete acceptance or explicit resolution.
Display conflicts with original, attempted and current values and require a fresh operation for revised intent.

### Validate the complete edit in one transaction

Check original and target dependencies before mutation, allowing unrelated changes when the resulting day remains valid.
Check target availability, client compatibility, duplicate membership and allocation rules across both activities.
Move the existing link, recompute readiness and advance the day once alongside the receipt.
Protect ticket deletion using a database-wide reference check and referential integrity under concurrent attachment.
A filtered weekly catalogue cannot establish that a ticket is unused.

## Risks / Trade-offs

- An Apollo request can differ from a saved example.
  Submit actual generated bodies to the real EditorAccess policy with positive and negative controls.
- Old clients can retain cached bundles.
  Deploy versioned assets with the matching policy and show a reload prompt on incompatibility.
- Parallel 24c.5 depends on the shared library.
  Preserve existing Kotlin call sites and encoded requests and verify JVM and Wasm plus Android consumption.

## Migration Plan

Introduce discovery and compatible Save extensions first, switch the editor, then remove Week from the viewer and policy.
Refresh affected application and trial snapshots and GraphiQL examples together.
Release the server and bundle as a pair and roll back both together if needed, retaining stored receipts and verifying replay before resuming edits.
