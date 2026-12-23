## Context

The [proposal](proposal.md) follows the connected Web editor and Android’s offline weekly mapping.
Independent installations currently assign unrelated UUIDs to the same starter records.
A ticket association also carries identity, revision and optional seconds, even when Dan just wants to remember two likely tickets for an hour of work.

## Goals / Non-Goals

Give the stores common keys, retain offline editing and make the activity the only source of booked seconds.
Allow capture to precede reconciliation.
Leave Tailscale binding and mobile reads to 24c.6, connected Android sync to later stages and user-driven splitting and export enforcement to activity 22.

## Decisions

### Separate durable keys from presentation

| Record | Key | Behaviour |
| --- | --- | --- |
| Mobile owner | Stable email in 24c.6 | Keep the existing browser owner selector and internal owner reference for Dan, Seb and Andi |
| Client | clientCode | Preserve editable unique name, prefix, policy and totals preference |
| Project | projectCode, globally unique | Fix client at assignment and keep name, aliases, description, colour, order and status independent |
| Ticket | ticketNumber, globally unique | Fix client at creation and share editable details across its projects |
| WorkingDay | owner and local date | Retain separate revisions and distinguish absent dates from persisted empty days |
| InvoicingPeriod | clientCode and startDate | Preserve references during a validated start change and invalidate old previews |
| Activity | UUID | Keep across moves, corrections and history |
| PendingOperation | UUID | Reuse only with identical content on retry |

Allow internal persistence keys and legacy references where needed for joins, old receipts and history.
The existing browser owner UUID remains a selector for authorised operators.
Seb and Andi need no email, and Android requires no owner lookup or login here.
Use a persisted flag for weekly dates so existence is independent of a day UUID.

Clean whitespace and uppercase codes with locale-independent rules, validating the result against the existing 100 UTF-16 unit project limit for both code types.
Reserve codes through retirement or removal.
Offer the normalised name as a creation default and show the code read-only after save.
Use one reviewed starter table across fixtures and Android, including DSP, ECP, HAL and HOME.
Map the known ECP names BA-CM (MAINT) and BA-CM (ADMIN) to Android’s BA-CM (MNT) and BA_CM (ADM) respectively.
Use the code in Andi’s import and retain the existing backend labels.
Require confirmation for uncertain legacy matches because names can change.

### Store membership on the activity

Use a single text column on Activity and Android’s AllocationRow, with the empty string for no tickets.
Trim and uppercase each number without changing internal punctuation, spaces or leading zeroes.
Reject blank tokens, commas, duplicates after normalisation and numbers exceeding 255 UTF-16 units.
Preserve selection order and join with a single comma and no padding.
Use one parser and formatter per runtime with common conformance examples.
Apply numeric prefix expansion only during interactive entry.
A literal imported 001 remains distinct from WI#001.

Keep Ticket for shared details and revisions.
A join entity would provide foreign keys but would also require a second representation of membership in storage and edit history.
For this small catalogue, validate every number and its client on write and serialize deletion with membership changes using the same ticket lock or local write transaction.
Check parsed tokens across all activities, including other weeks and retired projects.
Protect draft and history references locally.
A search for WI#12 must never treat WI#123 as a reference.

### Exchange numbers and revise activities

Change the contract, exported schema, TypedWeek query, fixtures, generated Apollo consumers and Save codecs together.
Expose clientCode, projectCode and ticketNumber references and a non-null ticketNumbers list on each activity.
Omission on a patch preserves membership, an empty list clears it and a supplied list replaces it.
Reject null membership and invalid lists as a whole.
Compare the original activity revision for membership, the day revision for the transaction and catalogue revisions for affected dependencies.
Transfer a number using both activity UUIDs and original revisions in one command.
Advance affected activities and the day once and recompute readiness without moving seconds.
Keep old request bytes and receipts for retries and reject incompatible new writes before applying any part of them.

### Defer precision until reporting

A DSP hour tagged WI#1234567 and WI#1234568 contributes 3600 seconds once and needs review.
With exactly one number the entire duration belongs to it.
ECP, Home and HAL allow untagged work.
Seb’s two rows of two and six hours for one ticket remain two unscheduled activities.
Later reporting can split the hour at a user-selected boundary without inventing an allocation during capture.

## Risks / Trade-offs

- Global collisions or delimiter ambiguity → report the affected records for explicit correction without exposing another client’s details to a scoped editor.
- Lost referential integrity in text → test deletion races and exact membership in every write path.
- Mixed schema versions → deploy matching builds together and retain historical trial evidence separately from current schema tests.
- Uncertain retries → keep original payloads and block unsupported replay pending resolution.

## Migration Plan

1. Run read-only preflight on copies of both stores, recording keys, catalogue ownership, day totals, activity IDs, history, operation counts and receipts.
2. Resolve collisions, missing references and ambiguous mappings before writing, including conflicting starter assignments and period keys.
3. Convert unallocated tags directly and a single full amount into one tag on the original activity.
4. For an exact unscheduled split with positive owner increments, retain the original UUID on the first ticket in stable number order and issue UUIDs for the remaining activities, preserving notes, project, owner, date and total seconds.
5. Stop for review on partial amounts, incompatible increments, timed splits without known boundaries or unresolved history and queue references, keeping all original data available.
6. Commit each store transactionally after checking totals, references, versions, history and retry data, then repeat the checks after reopening.
7. Rehearse failure and retry on disposable databases before rollout and retain backups until verification succeeds.

Roll back failed transactions in place.
For release rollback, stop writes and restore matching builds and verified pre-upgrade snapshots, preserving any newer edits separately for reconciliation.
Never reset or reseed a populated device.
