## Context

Room version 10 persists local timeline intervals and ticket links.
The editor saves a replacement day, while pending operations retain snapshots and compare them during coalescing and replay.
A visible subset cannot safely stand in for the complete day.
The [shared library](../../../specs/shared-week-dtos/spec.md) already validates the wire representation.

## Goals / Non-Goals

Make a complete day survive Room, local editing and history without losing fields.
Prove the mapping in repository tests using the [weekly samples](../../../../contract/graphql/samples/).
Leave the network, sign-in, preview screen, starter catalogue matching and acceptance of remote changes to later stages.
This change adds no allocation editor or new timeline gestures.

## Decisions

### Validate before projecting

Pass the independently supplied Dan owner UUID, Monday and original response bytes to `WeekRequest(owner, monday).decode(bytes)`.
Accept Android's 900-second grid and report unsupported increments without rounding.
Keep generated types at the adapter boundary and extract ordered aliases with the shared helper.
Return an immutable Android week or a failure without writing Room.
Test persistence in a separate seeded database so fixture inspection cannot become an import path.

### Preserve identity and optional values

Use an additive Room 10 to 11 migration with separate owner-scoped server references keyed by record type and stable local identity.
Retain the server day ID and revision by owner and date, distinguishing an absent day from a known empty day.
Store exact Long revisions as the last observed base, independent of local edit order.
Leave legacy records unmapped even when names match.
Keep nullable source values separate from display defaults so an untouched null survives a form that displays empty text.
Keep existing ticket numbers verbatim and apply prefix suggestions only during new ticket entry.

### Edit a projection of a complete day

Represent placement by nullable start and positive duration in seconds.
Convert existing minute endpoints exactly and project only wholly visible timed entries to editor minutes.
Keep earlier, crossing and unscheduled entries intact on the same local date.
Reserve occupied slots from crossing entries and validate changes against all timed entries before committing.
Include each activity once in applicable totals and exclude isolated previews.
Keep link IDs and optional seconds on retained links and derive readiness from current policy, amounts and duration when known.
Do not infer missing server policy or day status.

### Retain replay semantics

Extend the Android snapshot reader to accept legacy shapes and write enriched snapshots for new edits.
Compare equivalent legacy and enriched values for unsent coalescing while preserving exact dispatched payloads, replay guards and operation order.
Capture complete values for both sides of Undo and Redo.
Commit day, links and queue together after checking the stored baseline.

## Risks / Trade-offs

- Replacing a filtered list could delete hidden work.
  Test edits and overlap rejection against mixed days after reopening Room.
- Rewriting pending JSON during migration could invalidate retries.
  Keep stored payloads intact and exercise legacy replay after upgrade.
- Separate server references require explicit matching later.
  Defer ambiguous matches to 24c.7 rather than assigning remote identities during upgrade.

## Migration Plan

Export schema 11 and exercise the supported upgrade paths including a populated version 10 database.
Verify keys, references, previous edits and pending state after reopening offline.
Use transactional migration without destructive fallback.
On failure retain the prior database and surface the storage failure.
After a successful upgrade use a forward repair for defects because older binaries cannot read schema 11.
