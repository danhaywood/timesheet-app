## Context

Room 15 stores an installation marker, a verified owner, server references and agreed catalogue fields with revisions.
ConnectionFile stores the current Serve origin and owner separately and is cleared on disconnect.
Neither store proves dataset continuity or distinguishes two generations of a reused code.
The shared [mobile catalogue protocol](../../../../contract/catalogue.md) provides these checks and a complete snapshot without weekly bookings.

## Goals / Non-Goals

**Goals**

Establish a durable association on fresh and upgraded installations, preserve offline work and retain conservative refresh for verified records.
Let the user see what prevents a safe association or refresh and return to Local without losing work.

**Non-goals**

No mutations, write grants, activity downloads into Local, inferred deletions, baseline replacement or general merge engine.
Full three-way preview belongs to 24d.1d.2 and exceptional recovery that replaces or reconciles data belongs to later steps.

## Decisions

### Read policy and catalogue separately

On a fresh setup check, validate MyWeek first for the owner and recording policy, then read MyCatalogue at the same canonical origin for that owner.
Use the existing private transport and shared MyCatalogueRequest decoder with empty variables.
Use only the second response for catalogue values, counts, revisions, generations and deletion evidence.
This avoids mixing two catalogue snapshots if the web editor changes something between requests.
Keep the reviewed projection in memory through rotation and commit on **Get started** without another request.
Treat this as the explicit first association for a new phone.
Keep ordinary Connection checks and Server preview on MyWeek.

### Separate connection settings from durable history

Add an app-private Room association for canonical origin, ownerId, datasetId and restoreId.
Persist generation alongside each verified catalogue reference, keyed by owner, kind and immutable code or full normalised ticket number.
Keep ordered deletion evidence separate from live references so an old marker cannot remove a replacement.
Preserve local UUIDs, exact revisions, nulls and alias order.
Store unresolved keys and reasons separately from delivery states and pending counts.
Disconnect removes the usable connection and cancels candidates while retaining evidence for comparison after reconnect.

### Compare before asking for confirmation

On **Refresh catalogue**, verify the binding and installed owner, download once and compare every agreed record with the complete authorised result.
Use CatalogueIdentity.compareBaseline for the overall decision and classify individual records separately.
Distinguish absence of database identity on a pre-upgrade baseline from incomplete identity on an already associated store.
A saved connection is evidence of the current endpoint only.
When its historical origin cannot be proven, disclose that limitation and require the user to verify the intended server in review.
Never silently adopt a newly entered origin.

| Observation | Action |
| --- | --- |
| Exact agreed values, revision and ownership with an unambiguous live generation | Offer the generation for association |
| Missing key, inconsistent history, changed values or revision, reused key or unresolved local edit without trustworthy generation | Show the key and reason and retain the previous evidence |
| Server-only addition | Report separately and leave import to a subsequent verified refresh |
| Local creation or pending deletion | Preserve local intent and flag any identity collision |
| Changed associated origin, owner or dataset | Require reconnection and review without replacing stored identity |
| Changed restore ID, regressed revision or contradictory equal revision | Stop automatic application and require fresh comparison |

A first-association review shows the origin, owner, matched count and exceptions with their reasons.
Where exceptions exist, require explicit acknowledgement that they will remain unresolved before offering **Confirm association**.
Confirming the dataset only attaches verified generations to eligible records.
Leave ambiguous records and affected dependants blocked across restarts and show them again on refresh.
For example, BA-M-ESTUIX remains locally available even if the server has no historical deletion marker.
Association alone never applies remote edits, rewrites the agreed fields or acknowledges a queued operation.

### Guard every commit

Fetch outside Room, retain the connection generation and serialize the write with connection changes.
Recheck the candidate, saved binding, installation, compared rows, references and pending targets inside the commit boundary.
Discard a stale review and require another explicit check if the comparison inputs changed.
Keep candidates across rotation only and discard them on cancellation, disconnect, process loss or superseding requests.
Commit all association or refresh metadata atomically with its corresponding local changes.

For a verified dataset, feed only safe records into the existing conservative refresh planner.
An unresolved record blocks its own changes and ambiguous dependencies.
A dataset-wide failure blocks the entire refresh.
Keep the previous snapshot available offline on network failure or an unsupported server.
Never use MyWeek as a fallback to bypass continuity checks.

## Risks / Trade-offs

- A pre-upgrade phone cannot reconstruct the original generation from a code.
  Retain uncertainty explicitly even when the operator confirms the dataset.
- A snapshot may include both an old deletion marker and a live record.
  Match by generation and never reassign historical bookings to a replacement.
- A restore can return to the same visible values.
  Compare restore identifiers independently of revisions and keep uncertain deliveries intact.

## Migration Plan

Add a non-destructive Room migration from version 15 and export the new schema.
Leave pending, legacy and installed markers intact and introduce no synthetic identifiers.
Existing installed stores continue to open offline until the next explicit refresh prompts for association.
A legacy store without an agreed baseline retains its existing guidance.
Test with disposable fixtures before the Pixel rehearsal.
If rollout fails, preserve the database and use a compatible corrective build without destructive downgrade or reset.
