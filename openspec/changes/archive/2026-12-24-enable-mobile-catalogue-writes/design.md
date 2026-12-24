## Context

The [proposal](proposal.md) builds on the [private mobile read](../../../../contract/graphql/README.md#private-mobile-read) and [existing sync contract](../../../../contract/README.md).
Android already holds agreed field values and revisions separately from local edits.
A phone may have checked the address and owner successfully before the mini was rebuilt or restored.
A request may also commit just before the phone loses connectivity.

## Goals / Non-Goals

Provide an authenticated, retryable way to change one shared catalogue record and to verify the database against which it was edited.
Keep the existing first launch, manual refresh and server preview usable throughout rollout.
Exclude activity mutations, incremental day feeds, automatic field merging, background jobs and Android UI or Room changes.

## Decisions

### Preserve the existing read and add two reviewed operations

Keep MyWeek and TypedWeek byte-compatible, including the approved Apollo requests.
Add a zero-selector MyCatalogue query under the Causeway Simple root and a generated ApplyCatalogueChange mutation with a single command.
Use the existing GraphQL POST, mobile marker and exact document and variable checks.
Use generated read models and a strict command codec following the existing Save pattern.
Reject duplicate fields, unsupported kinds, unknown properties, missing required values and ambiguous nulls before execution.
Publish reviewed documents, generated schema and real request and response samples alongside the existing fixtures.

Reuse EditorAccess and MobileAccess to derive the owner exclusively from Serve and recheck it inside the transaction.
A new Wicket permission on the owner defaults to false, requires an active binding and clears when the login changes or is removed.
Only an authorised browser administrator can grant it.
This prevents an existing weekly reader from silently acquiring authority over everyone’s catalogue.
Reject revoked access before receipt lookup and preserve the existing anonymous, denied and mixed-credential behaviour.
No browser operation or general receipt lookup becomes available to mobile.

### Give a snapshot a verifiable scope

Read one consistent database snapshot across metadata, owner, all catalogue tables and deletion markers.
Return datasetId, restoreId, ownerId, scope ALL_CATALOGUE, complete=true, write permission and deterministic lists of clients, projects, tickets and deletions.
Include every catalogue field from MyWeek with the same ordering, nulls, exact revisions and full ticket numbers.
Use immutable business keys for matching and the existing internal row UUID as an opaque generation guard against deletion and reuse of the same key at revision zero.
A marker records kind, key, removed generation and permanent parent where applicable.
Record it transactionally on every deletion path including Wicket and indirect removals.
A later generation may coexist with the old marker.
Reject partial GraphQL results, duplicate live keys, inconsistent generations, incomplete scope or broken references before exposing a usable snapshot.
A missing key alone never proves deletion.

### Distinguish replacement from restoration

Add a singleton metadata row via new timestamped Flyway migrations on both engines.
Generate random dataset and restore UUIDs once per database including existing populated installations independently of the reference fixture.
Keep them stable across restarts, deployments and ordinary edits.
Record their values in new backup metadata and verify them against the recovered database before activation.
The supported restore helper rotates only restoreId in the restored copy before accepting requests.
This catches a rewind even if the restored data later reaches the same revision numbers.
Document equivalent rotation for manual recovery and rehearse upgrading a restored pre-feature database through its first identity migration.
Treat a copied store intended as an independent deployment as a new dataset.

| Observed state | Contract for the Android consumer |
| --- | --- |
| Existing 24d.1a baseline without identifiers | Verify the configured private origin and stored owner, compare the full agreed baseline with MyCatalogue and require operator confirmation of first association before upload. |
| Unexplained differences or missing generation on an edited row | Keep both versions and require reconciliation before adopting the affected reference. |
| Changed address, owner or dataset | Suspend automatic reconciliation and uploads, retain local data and require explicit reconnection and review. |
| Same dataset with changed restoreId or regressed revisions | Suspend writes and compare a fresh snapshot with the saved base and pending work, including uncertain deliveries. |
| Older server or incomplete result | Keep offline edits and existing setup intact and leave uploads disabled. |

A matching address or owner alone cannot prove continuity retrospectively.
24d.1c supplies shared decision tests and fixtures, while 24d.1d persists the confirmed identifiers and implements the review flow.
24d.1b can keep using MyWeek and must preserve unresolved absences and pending baselines.

### Guard each write and freeze its result

Each command carries an operation UUID, expected datasetId, restoreId and ownerId, record kind, business key, action, preconditions and complete desired values for saves.
The expected owner is an equality guard after authentication and never selects a principal.
For example, creating project TDA3 requires an absent project and the agreed DSP generation and revision.
Editing TDA1 requires its current generation and revision even when that revision is zero.
A create after a known deletion must acknowledge the latest deletion marker to avoid resurrecting an offline record inadvertently.
Use explicit CREATE, UPDATE and DELETE actions with no blind upsert.
Preserve client policy and prefix, ordered aliases, colours, positions, inactive projects and nullable ticket details.
Use domain validation and full wire numbers without adding a prefix.
Only unused records can be removed through mobile.
Never invoke cascading administration actions or change parentage, bookings, periods or owner settings.

Within one transaction verify the grant and identity guards, then look up a receipt by dataset, authenticated owner and operation UUID before checking mutable revisions.
Compare the full canonical command including restore identity and reject different content under a reused UUID.
Lock the affected rows and dependencies consistently, enforce uniqueness at commit and handle concurrent first inserts by re-reading the winning receipt or returning a conflict in a fresh transaction.
Coordinate with Wicket, imports and editor writes using the same domain checks and transactional guards, including ticket references stored on activities.
Persist the accepted revision and generation or deletion marker with the mutation.
Freeze deterministic conflicts and domain rejections too, returning only authorised catalogue details and a reason.
Unexpected failures roll back all changes and leave no receipt.
An identical retry returns the original outcome even after a later edit.
After restore, identity checks take precedence over replay and an uncertain old command requires review.
Only a complete matching acceptance clears the corresponding pending operation.
A corrected command requires a fresh UUID.

## Risks / Trade-offs

- Full snapshots and retained markers grow with the catalogue.
  Measure the fixture size and keep history until a safe retention protocol exists.
- A manual restore bypassing the helper can conceal a rewind.
  Keep access closed until metadata rotation and verification are complete.
- Downgrading after migration can bypass deletion recording.
  Recover the matching pre-upgrade image and database together and rehearse continuity before reopening writes.
- Deploy the backend with write permission off, verify old clients and new contract examples, then grant access on a disposable installation.
  Keep ordinary Android uploads gated on 24d.1d and the overlap editor checks.
