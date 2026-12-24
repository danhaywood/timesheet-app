## Context

The [proposal](proposal.md) replaces the production Room starter callback for new installations.
Today MainActivity starts WorkingTimeline immediately, BackendConnection stores the verified origin and owner outside Room, and the weekly mapper creates temporary local keys and references for the entire week.
The current [MyWeek selection](../../../../contract/graphql/MyWeek.graphql) already carries the authorised catalogue even on a week with no bookings.

## Goals / Non-Goals

Start a new working store from exactly the records the user reviews and keep subsequent work available offline.
Leave the existing preview read-only and separately requested.
Exclude legacy data reconciliation, catalogue refresh, uploads, dataset UUID negotiation and activity imports.
Full catalogue downloads on future sync remain the policy for 24d.1b onwards.

## Decisions

### Route from durable storage before opening a working day

Read an installation record in Room before starting the working timeline, lifecycle observers or date callbacks.
A read failure shows a local recovery action and cannot start setup against an unknown store.
Use three states covering a fresh store awaiting setup, a confirmed baseline for one owner and a migrated offline store without a baseline.
A saved address, existing owner reference or empty catalogue alone cannot establish which case applies.

```text
Fresh store → Connect → Check connection → Review → Get started → Local today
                 ↑              │              │
                 └──── Retry ───┘              │
                 └──── Change server ──────────┘

Confirmed or migrated store → Local today, even offline
Try sample data → In-memory sample → Back to setup
```

Keep the sample separate from the working store and retain explicit debug sample launch.
Recompute today on successful installation, including when the date changed during review.

### Use one validated read

Reuse the private origin rules, Tailscale identity, typed request and original-byte decoder used by Connection.
Keep the existing verified binding file and owner agreement checks.
Store the binding before offering confirmation and treat it solely as connection configuration.
Retain only the mapped owner and catalogue with their references in the setup ViewModel.
Discard the response bytes, dates, bookings and their references after full validation.
A second download at confirmation could install different records from the reviewed summary.

Present owner name, recording mode, increment and counts derived from the candidate, including retired projects.
Explain that local time capture starts empty and uploads are still unavailable.
Bind the candidate to the verified origin, owner and current request generation.
Invalidate it on cancellation, address change, disconnect or a newer check.
Change server clears the provisional connection through the existing disconnect path.
After process death before commit, show the saved address as unchecked and require another explicit check.
Retain review across rotation, suppress duplicate submissions and serialise confirmation with binding changes.

### Commit the catalogue once

In one Room transaction recheck that setup is pending and the destination contains no user data, references, queued operations or earlier baseline.
Persist the owner, clients, projects, ordered aliases, tickets and catalogue references in dependency order.
Use immutable client and globally unique project codes and normalised ticket numbers for business identity.
Assign local UUIDs once and preserve client ownership through foreign keys.
Use an explicit catalogue projection to exclude day and activity references and bypass the user edit queue.

Persist versioned baseline values in app-private Room storage keyed by owner, record kind and business key.
Keep exact revisions and the agreed values of every synchronised field, including nulls, alias order, palette positions, colours and ticket details.
Use business keys for relationships so generated local UUIDs do not introduce apparent edits.
Revision-only references cannot tell later reconciliation which fields changed independently.
A local edit changes the working row and queue while leaving the baseline unchanged.
Write the completion marker in the same transaction and publish Local only after commit.
If the outcome is uncertain, reread the marker before retrying.
A second submission must never overwrite a committed store.

## Risks / Trade-offs

- A malformed activity can block setup because MyWeek validates the whole response.
  Show the existing actionable error and allow retry without accepting partial data.
- A valid server catalogue may have no active projects or no tickets.
  Preserve that state, keep catalogue maintenance accessible and avoid filling in missing starters.
- A server can be replaced behind the same address.
  Retain owner checks and defer proof of dataset continuity to 24d.1c before uploads.
- Earlier installs may have edits even when the pending count is zero.
  Classify by migration history and protect those stores from automatic bootstrap.

## Migration Plan

Add a forward Room migration from version 14, preserving the existing 12 and 13 upgrade paths.
Mark upgraded databases as legacy offline stores and keep existing connection checks and preview available.
Show that no shared baseline has been established in Connection.
A deliberate fresh installation on a disposable emulator can exercise setup.
Do not clear a phone, change the private server or use destructive migration as recovery.
Use disposable pre-upgrade snapshots with their matching app version for rollback testing.
