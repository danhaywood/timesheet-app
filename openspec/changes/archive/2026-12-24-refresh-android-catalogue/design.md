## Context

The bootstrap transaction in `Installation.kt` accepts an empty pending store and saves a versioned baseline per owner and business key.
`AndroidWeek.kt` generates new local catalogue UUIDs on every read.
Replaying installation or replacing a table would break existing relationships.
The pending queue can group multiple targets in one operation, including tickets created while booking time.

## Goals / Non-Goals

**Goals**

Bring clean server changes into Local on demand while keeping unsent work, owner identity and historical links intact.
A second identical download should perform no durable writes.

**Non-goals**

Exclude automatic sync, activity import, deletions inferred from absence, acknowledgements and all field merging.
Leave existing legacy stores usable offline without silently establishing a baseline.

## Decisions

### Keep refresh explicit and local

Place **Refresh catalogue** after Totals in Local overflow.
The Server toolbar already refreshes a displayed week and Connection verifies access without changing local work.
Reusing either action would give a read-only interaction unexpected side effects.
Use the existing safe navigation checks and keep recovery controls available.
Show progress without replacing save status or pending count.
Summarise additions, updates and deferred records, with details by kind, business key and reason for deferred changes.

### Reuse the verified catalogue projection

Capture the connection generation, origin and installed owner for one explicit read of the current device week.
Use the existing mobile validation and `SetupCatalogue` projection, including unused and inactive records.
Discard all weekly data and leave the Server preview cache independent.
Fetch outside Room, coalesce repeated taps and serialize commit with connection invalidation.
A stale result after disconnect or rebind must lose eligibility even if the same address is restored.
On recreation retain in-flight state in the ViewModel.
After process death a new request requires another tap.

### Compare whole records inside the write transaction

Read current rows, baseline, references, reserved identities and every pending target again at commit time.
Use client and project codes and the existing normalised ticket key.
Resolve local client UUIDs to codes when comparing tickets because queue snapshots use client IDs while agreed values use codes.
Compare typed fields including nullable values, ordered aliases, positions and exact revisions.
Treat unknown baseline formats and inconsistent references as validation failures.

| Local state | Incoming record | Decision |
| --- | --- | --- |
| No local row, baseline, reservation or pending target | New | Insert once with a fresh local identity |
| Clean row matching its baseline | Same revision and values | Skip |
| Clean row matching its baseline | Newer revision | Apply values in place and advance reference and baseline together |
| Pending target, local divergence, local creation or deletion | Any | Preserve the entire local state and original baseline |
| Previously agreed record | Absent | Keep and report unresolved |
| Dependent record | Requires an unavailable or ambiguous parent | Defer with its dependency |

A pending operation protects its target even if the working values happen to equal the server response.
An activity that merely references a project does not make that project dirty.
Report distinct protected records separately from actual remote differences deferred for later review.
Field-level merging now would require reconciling pending payloads and receipts ahead of 24d.1d.

### Update the catalogue atomically

Validate the snapshot against agreed revisions and permanent ownership before writing.
Reject regressions, conflicting values at the same revision, contradictory ownership and invalid references.
For local creations that collide with incoming keys, defer the collision and affected dependants.
Process clients before projects and tickets, remapping every relationship to the existing or newly allocated local ID.
Update aliases with their project and bypass local edit recording.
Commit accepted rows, references and agreed values together or roll back on any failure.
Refresh visible data through Room observation while preserving the selected day, zoom and scroll.

## Risks / Trade-offs

- A different database may present the same owner at the same address.
  Revision checks catch some replacements, but reliable dataset verification requires 24d.1c.
- A complete download can still omit a record after an access change.
  Keep missing agreed records unresolved until the contract distinguishes deletion from visibility.
- A download can race a local save.
  Recompute eligibility from committed state and abandon application if an unfinished edit would be disrupted.

## Migration Plan

Use the existing Room 15 baseline and queue with no reset or backend deployment.
A rollback to the bootstrap build can continue using those rows.
