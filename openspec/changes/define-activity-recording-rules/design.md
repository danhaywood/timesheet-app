## Context

The [proposal](proposal.md) extends the [business-key model](../archive/2026-12-23-simplify-timesheet-identity/design.md) and [read-only preview](../archive/2026-12-24-preview-android-server-week/design.md).
Existing weekly validators reject clashes and the Dan fixture mixes timed and unplaced work.
The current mobile endpoint only reads, while the browser can submit interactive commands.
An owner-specific policy and a durable creation channel must survive both paths.

## Goals / Non-Goals

Make independent recordings representable, keep ordinary entry safe and distinguish reporting problems from delivery failures.
Provide the shared data and reporting checks needed by later clients.
Leave lane rendering, new conflict controls, real mobile writes, catalogue bootstrap, automatic reconciliation and client-specific export formats to subsequent activities.

## Decisions

### Store policy independently of precision

| Owner | recordsTimes | Start | Precision |
| --- | --- | --- | --- |
| Dan | true | Required | 900 seconds |
| Andi | true | Required | 60 seconds |
| Seb | false | Absent | 1800 seconds |

Persist a required boolean and use the existing precision configuration for duration and endpoint validation.
Use explicit policy when provisioning owners, avoiding inference from names or increments.
Once activities exist, changing the policy requires a deliberate data migration.
Keep Andi's source interval checks and Seb's separate duration rows.
No overlap resolution may remove a required start.

### Assign provenance once

Create a closed origin value at the trusted entry point.
Room capture uses ANDROID, browser and Wicket creation use WEB and both spreadsheet importers use IMPORT.
A replacement creating a new UUID gets its own creation channel.
Edits to an existing UUID preserve origin across project changes, retries, Undo, Redo and re-downloads.
Reject attempts to change origin on correction.
Creation channel cannot authorise a write or determine which edit wins.
24d.2 uses the common baseline and revisions for web-wins decisions.
The Local lane preference in 24c.7d can therefore survive a web correction.

### Separate recording from interactive validation

Validate identity, membership, ownership, precision and day limits for all writes.
Allow trusted replication to retain distinct UUIDs even when their intervals intersect.
Exercise this through the domain and contract fixtures without exposing a new mutation or caller-selectable bypass.
For interactive commands compare the original and proposed day inside one revision-checked transaction.
For each unordered pair of activity UUIDs compare intersection lengths in seconds, treating absent pairs as zero.
Reject any increase, including a new pair hidden by an equal decrease elsewhere.
Allow unchanged clashes during notes edits, partial reductions and deletion.
Keep both sides of a boundary change atomic and preserve import-specific checks.
Use the same rule when checking against retained off-grid work.

### Compute reporting eligibility over the complete day

Group by owner and local date, ignoring duration-only rows for interval analysis.
Sweep half-open intervals in start order, expiring ends before equal starts, to identify every affected UUID and measure the union.
Sum each activity once and subtract union seconds from summed timed seconds for excess.
Pairwise summation would overcount a triple clash.
Compute before applying project, client and totals filters.
Only expose authorised details, with a generic warning for an affected visible booking whose counterpart is restricted.
Keep weekly `ready` as the existing ticket predicate so a client can validate it within its scope.
Combine independent ticket and overlap issues at the authoritative report boundary.
Expose provisional results and a reusable finalisation check in the backend reporting service for later exports.
Re-evaluate on current data at finalisation to avoid stale approval.
An affected report cannot finalise, but unrelated reports and acknowledgement of replicated data can proceed.

### Exchange and compatibility

Update the canonical schema, reference checks, TypedWeek projection, approved browser and MyWeek documents, generated models and examples together.
Preserve exact revision decoding, scope filters and complete-response validation.
Require policy and origin on both readers and retain every booking even when starts coincide.
Android rejects a duration-only policy for Dan and keeps early timed work inspectable outside its visible grid.
24c.7d owns relaxing local day storage for replicated overlaps alongside safe selection and rendering.
Until then the Android server preview remains isolated from the local ledger.

## Risks / Trade-offs

- A permissive domain could allow a browser command to bypass overlap checks.
  Test Wicket, GraphQL, import and local entry independently with conflicting intervals.
- Existing editors may obscure coincident cards until 24c.7d and 24c.7e.
  Prove data preservation with fixtures and defer production replication until both editors support clashes.
- A scoped weekly projection cannot prove that no excluded activity overlaps.
  Keep the final decision on the backend and test restricted visibility.

## Migration Plan

Coordinate server and reader rollout because the approved operation selections change.
Rehearse with disposable databases and keep the old application and matching store snapshot for rollback.
Preserve current local UUIDs, ticket links and pending operations when upgrading Room.
Classify known pre-sync locally created rows as ANDROID only where their creation path is established.
Check existing backend origins and owner policies before enabling constraints.
For ambiguous history or incompatible rows require an explicit migration mapping or a separately chosen fresh test baseline.
Never silently invent origins, assign times, clear queues or reset a live store.
The planned clean start in 24d.1 remains separate.
